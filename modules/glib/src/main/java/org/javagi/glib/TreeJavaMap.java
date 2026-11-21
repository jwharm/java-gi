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

import org.gnome.glib.Tree;
import org.gnome.glib.TreeNode;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * Use a GTree as a Java Map.
 */
public class TreeJavaMap<T, U> extends AbstractMap<T, U> {
    private final Tree<T, U> gtree;

    public TreeJavaMap(Tree<T, U> gtree) {
        this.gtree = gtree;
    }

    @Override
    public @Nullable U put(T key, U value) {
        U old = gtree.lookup(key);
        gtree.insert(key, value);
        return old;
    }

    @Override
    public int size() {
        return gtree.nnodes();
    }

    @Override
    @SuppressWarnings("unchecked") // it's checked
    public @Nullable U get(Object key) {
        try {
            return gtree.lookup((T) key);
        } catch (ClassCastException cce) {
            return null;
        }
    }

    @Override
    @SuppressWarnings("unchecked") // it's checked
    public @Nullable U remove(Object key) {
        try {
            U old = gtree.lookup((T) key);
            if (gtree.remove((T) key))
                return old;
            else
                return null;
        } catch (ClassCastException cce) {
            return null;
        }
    }

    @Override
    public void clear() {
        gtree.removeAll();
    }

    @Override
    public Set<Entry<T, U>> entrySet() {
        return new GTreeEntrySet();
    }

    private class GTreeEntrySet extends AbstractSet<Entry<T, U>> {
        @Override
        public Iterator<Entry<T, U>> iterator() {
            return new GTreeIterator();
        }

        @Override
        public int size() {
            return gtree.nnodes();
        }
    }

    private class GTreeIterator implements Iterator<Entry<T, U>> {
        /*
         * The iterator tracks the previous, current and next tree nodes:
         *
         * {earlier nodes -> } prev -> curr -> next -> {later nodes}
         *
         * `curr` is the node that was last returned to the user.
         * `next` initially points to the first node.
         */
        @Nullable TreeNode<T, U> prev;
        @Nullable TreeNode<T, U> curr;
        @Nullable TreeNode<T, U> next;

        public GTreeIterator() {
            next = gtree.nodeFirst();
        }

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public Entry<T, U> next() {
            if (next == null)
                throw new IndexOutOfBoundsException();

            prev = curr;
            curr = next;
            next = next.next();
            return Map.entry(curr.key(), curr.value());
        }

        @Override
        public void remove() {
            /*
             * This removes `curr` from between `prev` and `next`.
             * Before: prev[A] -> curr[B] -> next[C]
             * After:  prev[?] -> curr[A] -> next[C]
             */
            if (prev == null || curr == null)
                throw new IllegalStateException();

            gtree.remove(curr.key());
            curr = prev;
            prev = null;
        }
    }
}
