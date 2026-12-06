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

import org.gnome.glib.SList;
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
 * Use a GSList as a Java List.
 */
public class SListJavaList<T> extends AbstractSequentialList<T> {
    private @Nullable SList<T> gslist;
    private final NativeOperations<T> operations;

    /**
     * Create a new SListJavaList for the provided GSList.
     *
     * @param gslist the GSList to use as a Java List
     */
    public SListJavaList(SList<T> gslist) {
        this.gslist = gslist;
        this.operations = gslist.getNativeOperationsT();
    }

    /**
     * Create a new empty SListJavaList.
     *
     * @param type the type of the elements, for example `String.class`
     */
    public SListJavaList(java.lang.reflect.Type type) {
        this.gslist = null;
        this.operations = NativeOperations.createFor(type);
    }

    /**
     * Create a new SListJavaList and copy the elements from {@code other}
     * into it.
     *
     * @param type the type of the elements, for example `String.class`
     * @param other a Collection to copy into the new GSList
     */
    public SListJavaList(java.lang.reflect.Type type, Collection<T> other) {
        this(type);
        addAll(other);
    }

    /**
     * Return the wrapped GSList.
     *
     * @return the first GSList node, or {@code null} when the list is empty.
     */
    public @Nullable SList<T> asSList() {
        return gslist;
    }

    @Override
    public int size() {
        return gslist == null ? 0 : gslist.length();
    }

    @Override
    public boolean addAll(Collection<? extends T> other) {
        SList<T> node = gslist == null ? null : gslist.last();
        for (T elem : other) {
            if (node == null) {
                add(elem);
            } else {
                node.append(elem);
                node = node.readNext();
            }
        }
        return !other.isEmpty();
    }

    @Override
    public ListIterator<T> listIterator(int index) {
        var iter = new GSListIterator();
        for (int i = 0; i < index; i++) {
            iter.next();
        }
        return iter;
    }

    private void freeData(SList<T> node) {
        MemorySegment data = (MemorySegment) NativeHandles.data.get(node.handle(), 0);
        operations.free(data);
    }

    private class GSListIterator implements ListIterator<T> {
        /*
         * The iterator tracks the previous, current and next list nodes:
         *
         * {earlier elements -> } prev -> curr -> next -> {later elements}
         *
         * `curr` is the element that was last returned to the user.
         * `next` initially points to the list head.
         */
        @Nullable SList<T> prev = null;
        @Nullable SList<T> curr = null;
        @Nullable SList<T> next = gslist;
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
            prev = curr;
            curr = next;
            next = next.readNext();
            return curr.readData();
        }

        @Override
        public boolean hasPrevious() {
            throw new UnsupportedOperationException();
        }

        @Override
        public @Nullable T previous() {
            throw new UnsupportedOperationException();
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
            if (curr == null)
                throw new IllegalStateException();

            freeData(curr);

            if (prev != null) {
                /*
                 * Remove `curr` from between `prev` and `next`.
                 * Before: prev[A] -> curr[B] -> next[C]
                 * After:  prev[?] -> curr[A] -> next[C]
                 */
                prev.deleteLink(curr);
                curr = prev;
                prev = null;
            } else if (curr == gslist) {
                /*
                 * `curr` is the first element.
                 * Before: prev[null] -> curr[A]    -> next[B]
                 *                       ^-- head
                 * After:  prev[null] -> curr[null] -> next[B]
                 *                                     ^-- head
                 */
                curr.writeNext(null);
                curr = null;
                gslist = next;
            } else {
                throw new IllegalStateException();
            }
            index--;
        }

        /*
         * According to the docs of ListIterator, `set()` cannot be called
         * directly after `add()` or `remove()`. In our case, it's fine.
         */
        @Override
        public void set(@Nullable T t) {
            if (curr == null)
                throw new IllegalStateException();

            freeData(curr);
            curr.writeData(t);
        }

        @Override
        public void add(@Nullable T t) {
            /*
             * Inserts a new element between `curr` and `next`.
             * Before: prev[A] -> curr[B]   -> next[C]
             * After:  prev[B] -> curr[new] -> next[C]
             */
            if (curr != null) {
                curr.insert(t, 1);
                next = curr.readNext();
                next();
            } else {
                curr = new SList<>((Type) null);
                curr.setNativeOperations(operations);
                curr.writeData(t);
                if (gslist != null)
                    curr.writeNext(gslist);

                /*
                 * We inserted a new element before the head of the list.
                 * The outer List has a pointer to the list head, so it must
                 * be updated.
                 */
                gslist = curr;
            }
        }
    }

    private static final class NativeHandles {
        static final VarHandle data = SList.getMemoryLayout().varHandle(
                MemoryLayout.PathElement.groupElement("data"));
    }
}
