/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2026 Jan-Willem Harmannij
 *
 * SPDX-License-Identifier: LGPL-2.1-or-later
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, see <http://www.gnu.org/licenses/>.
 */

package org.javagi.glib;

import org.gnome.glib.List;
import org.javagi.operations.NativeOperations;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Type;
import java.util.AbstractSequentialList;
import java.util.Collection;
import java.util.ListIterator;

/**
 * Use a GList as a Java List.
 */
public class ListJavaList<T> extends AbstractSequentialList<T> {
    private @Nullable List<T> glist;
    private final NativeOperations<T> operations;

    /**
     * Create a new ListJavaList for the provided GList.
     *
     * @param glist the GList to use as a Java List
     */
    public ListJavaList(List<T> glist) {
        this.glist = glist;
        this.operations = glist.getNativeOperationsT();
    }

    /**
     * Create a new empty ListJavaList.
     *
     * @param type the type of the elements, for example `String.class`
     */
    public ListJavaList(java.lang.reflect.Type type) {
        this.glist = null;
        this.operations = NativeOperations.createFor(type);
    }

    /**
     * Create a new ListJavaList and copy the elements from {@code other}
     * into it.
     *
     * @param type the type of the elements, for example `String.class`
     * @param other a Collection to copy into the new GList
     */
    public ListJavaList(java.lang.reflect.Type type, Collection<T> other) {
        this(type);
        addAll(other);
    }

    /**
     * Return the wrapped GList.
     *
     * @return the first GList node, or {@code null} when the list is empty.
     */
    public @Nullable List<T> asList() {
        return glist;
    }

    @Override
    public int size() {
        return glist == null ? 0 : glist.length();
    }

    @Override
    public boolean addAll(Collection<? extends T> other) {
        List<T> node = glist == null ? null : glist.last();
        for (T elem : other) {
            if (node == null) {
                add(elem);
                node = glist;
            } else {
                node.append(elem);
                node = node.readNext();
            }
        }
        return !other.isEmpty();
    }

    @Override
    public ListIterator<T> listIterator(int index) {
        var iter = new GListIterator();
        for (int i = 0; i < index; i++) {
            iter.next();
        }
        return iter;
    }

    private void freeData(List<T> node) {
        MemorySegment data = (MemorySegment) NativeHandles.data.get(node.handle(), 0);
        operations.free(data);
    }

    private class GListIterator implements ListIterator<T> {
        /*
         * The iterator tracks the previous and next list nodes:
         *
         * {earlier elements <-> } prev <-> next <-> {later elements}
         *
         * `last` is the element that was last returned to the user.
         * `next` initially points to the list head.
         */
        @Nullable List<T> prev = null;
        @Nullable List<T> next = glist;
        @Nullable List<T> last = null;
        int index = -1;

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public @Nullable T next() {
            if (next == null)
                throw new IndexOutOfBoundsException();
            index++;
            prev = last = next;
            next = next.readNext();
            return last.readData();
            // `last` now points to `prev`
        }

        @Override
        public boolean hasPrevious() {
            return prev != null;
        }

        @Override
        public @Nullable T previous() {
            if (prev == null)
                throw new IndexOutOfBoundsException();
            index--;
            next = last = prev;
            prev = prev.readPrev();
            return last.readData();
            // `last` now points to `next`
        }

        @Override
        public int nextIndex() {
            return index + 1;
        }

        @Override
        public int previousIndex() {
            return index;
        }

        @Override
        public void remove() {
            if (last == null)
                throw new IllegalStateException();

            if (last.equals(next)) {
                next = next.readNext();
            } else if (last.equals(prev)) {
                prev = prev.readPrev();
                index--;
            } else {
                throw new IllegalStateException();
            }

            if (last.equals(glist))
                glist = next;

            freeData(last);
            last.deleteLink(last);
            last = null;
        }

        @Override
        public void set(T t) {
            if (last == null)
                throw new IllegalStateException();

            freeData(last);
            last.writeData(t);
        }

        @Override
        public void add(T t) {
            if (next != null) {
                // insert in existing list
                next.insertBefore(next, t);
                prev = next.readPrev();
                if (next == glist)
                    // list head changed
                    glist = prev;
            } else if (prev != null) {
                // append to tail
                prev.append(t);
                if (next == glist)
                    // list head changed
                    glist = prev;
            } else {
                // create new list
                glist = next = new List<>((Type) null);
                glist.setNativeOperations(operations);
                glist.writeData(t);
            }
            last = null;
        }
    }

    private static final class NativeHandles {
        static final VarHandle data = List.getMemoryLayout().varHandle(
                MemoryLayout.PathElement.groupElement("data"));
    }
}
