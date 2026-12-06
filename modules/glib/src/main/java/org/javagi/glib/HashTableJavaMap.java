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

import org.gnome.glib.HashTable;
import org.gnome.glib.HashTableIter;
import org.javagi.base.Out;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * Use a GHashTable as a Java Map.
 */
public class HashTableJavaMap<T, U> extends AbstractMap<T, U> {
    private final HashTable<T, U> hashTable;

    public HashTableJavaMap(HashTable<T, U> hashTable) {
        this.hashTable = hashTable;
    }

    @Override
    public @Nullable U put(@Nullable T key, @Nullable U value) {
        U old = hashTable.lookup(key);
        if (hashTable.insert(key, value))
            return null;
        else
            return old;
    }

    @Override
    public int size() {
        return hashTable.size();
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean containsKey(@Nullable Object key) {
        try {
            return hashTable.contains((T) key);
        } catch (ClassCastException _) {
            return false;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable U get(@Nullable Object key) {
        try {
            return hashTable.lookup((T) key);
        } catch (ClassCastException _) {
            return null;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable U remove(@Nullable Object key) {
        try {
            U old = hashTable.lookup((T) key);
            if (hashTable.remove((T) key))
                return old;
        } catch (ClassCastException _) {
        }
        return null;
    }

    @Override
    public void clear() {
        hashTable.removeAll();
    }

    @Override
    public Set<Entry<T, U>> entrySet() {
        return new GHashTableEntrySet();
    }

    private class GHashTableEntrySet extends AbstractSet<Entry<T, U>> {
        @Override
        public Iterator<Entry<T, U>> iterator() {
            return new GHashTableIterator();
        }

        @Override
        public int size() {
            return hashTable.size();
        }
    }

    private class GHashTableIterator implements Iterator<Entry<T, U>> {
        private final HashTableIter<T, U> iter;

        public GHashTableIterator() {
            iter = new HashTableIter<>();
            iter.setNativeOperations(hashTable.getNativeOperationsT(), hashTable.getNativeOperationsU());
            iter.init(hashTable);
        }

        @Override
        public boolean hasNext() {
            // Let's not talk about this
            return iter.readDummy4() < hashTable.size();
        }

        @Override
        public Entry<T, U> next() {
            Out<T> key = new Out<>();
            Out<U> val = new Out<>();
            iter.next(key, val);
            return new OutValueEntry<>(key, val);
        }

        @Override
        public void remove() {
            iter.remove();
        }
    }

    record OutValueEntry<T, U>(Out<T> key, Out<U> val) implements Entry<T, U> {
        @Override
        public @Nullable T getKey() {
            return key.get();
        }

        @Override
        public @Nullable U getValue() {
            return val.get();
        }

        @Override
        public @Nullable U setValue(@Nullable U value) {
            U old = val.get();
            val.set(value);
            return old;
        }
    }
}
