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
        List<T> node = glist;
        for (T elem : other) {
            if (node == null) {
                glist = node = new List<>(type);
                node.writeData(elem);
            } else {
                node.append(elem);
                node = node.readNext();
            }
        }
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
    public ListIterator<T> listIterator(int index) {
        var iter = new GListIterator();

        // Skip to the position before the requested index
        for (int i = 0; i < index; i++) {
            if (iter.hasNext())
                iter.next();
            else
                throw new IndexOutOfBoundsException();
        }
        return iter;
    }

    private class GListIterator implements ListIterator<T> {
        /*
         * The iterator tracks the previous, current and next list nodes:
         *
         * {earlier elements <-> } prev <-> curr <-> next <-> {later elements}
         *
         * `curr` is the element that was last returned to the user.
         * `next` initially points to the list head.
         */
        @Nullable List<T> prev = null;
        @Nullable List<T> curr = null;
        @Nullable List<T> next = glist;
        int index = -1;

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public T next() {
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
            return prev != null;
        }

        @Override
        public T previous() {
            if (prev == null)
                throw new IndexOutOfBoundsException();

            index--;
            next = curr;
            curr = prev;
            prev = prev.readPrev();
            return curr.readData();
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

            if (prev != null) {
                /*
                 * Remove `curr` from between `prev` and `next`.
                 * Before: prev[A] -> curr[B] -> next[C]
                 * After:  prev[?] -> curr[A] -> next[C]
                 */
                prev.removeLink(curr);
                curr = prev;
                prev = null;
            } else if (curr.equals(glist)) {
                /*
                 * `curr` is the first element.
                 * Before: prev[null] -> curr[A]    -> next[B]
                 *                       ^-- head
                 * After:  prev[null] -> curr[null] -> next[B]
                 *                                     ^-- head
                 */
                curr.writeNext(null);
                if (next != null)
                    next.writePrev(null);
                curr = null;
                glist = next;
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
        public void set(T t) {
            if (curr == null)
                throw new IllegalStateException();

            curr.writeData(t);
        }

        @Override
        public void add(T t) {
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
                curr = new List<>((Type) null);
                curr.setNativeOperations(operations);
                curr.writeData(t);
                if (glist != null)
                    curr.writeNext(glist);

                /*
                 * We inserted a new element before the head of the list.
                 * The outer List has a pointer to the list head, so it must
                 * be updated.
                 */
                glist = curr;
            }
        }
    }
}
