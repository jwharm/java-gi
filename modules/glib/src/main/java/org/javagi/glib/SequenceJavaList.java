/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2026 Jan-Willem Harmannij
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

import org.gnome.glib.Sequence;
import org.gnome.glib.SequenceIter;
import org.jspecify.annotations.Nullable;

import java.util.AbstractSequentialList;
import java.util.Collection;
import java.util.ListIterator;

/**
 * Use a GSequence as a Java List.
 */
public class SequenceJavaList<T> extends AbstractSequentialList<T> {
    private final Sequence<T> gsequence;

    /**
     * Create a new SequenceJavaList for the provided GSequence.
     *
     * @param gsequence the GSequence to use as a Java List
     */
    public SequenceJavaList(Sequence<T> gsequence) {
        this.gsequence = gsequence;
    }

    /**
     * Create a new empty SequenceJavaList.
     *
     * @param type the type of the elements, for example `String.class`
     */
    public SequenceJavaList(java.lang.reflect.Type type) {
        this.gsequence = new Sequence<>(type);
    }

    /**
     * Create a new SequenceJavaList and copy the elements from {@code other}
     * into it.
     *
     * @param type the type of the elements, for example `String.class`
     * @param other a Collection to copy into the new GSequence
     */
    public SequenceJavaList(java.lang.reflect.Type type, Collection<T> other) {
        this.gsequence = new Sequence<>(type);
        addAll(other);
    }

    @Override
    public boolean isEmpty() {
        return gsequence.isEmpty();
    }

    @Override
    public int size() {
        return gsequence.getLength();
    }

    /**
     * Return the wrapped GSequence.
     *
     * @return the GSequence
     */
    public Sequence<T> asSequence() {
        return gsequence;
    }

    @Override
    public ListIterator<T> listIterator(int index) {
        return new GSequenceIterator(index);
    }

    private class GSequenceIterator implements ListIterator<T> {
        /*
         * `iter` always points to the next element. It starts at position 0,
         * and the first call to next() returns element 0 and moves `iter` to
         * position 1. At the tail end of the sequence, `iter` points to the
         * sentinel element.
         */
        private SequenceIter<T> iter;

        public GSequenceIterator(int index) {
            iter = gsequence.getIterAtPos(index);
        }

        @Override
        public boolean hasNext() {
                return !iter.isEnd();
        }

        @Override
        public @Nullable T next() {
            if (iter.isEnd())
                throw new IndexOutOfBoundsException();

            T value = iter.get();
            iter = iter.next();
            return value;
        }

        @Override
        public boolean hasPrevious() {
            return !iter.isBegin();
        }

        @Override
        public @Nullable T previous() {
            iter = iter.prev();
            return iter.get();
        }

        @Override
        public int nextIndex() {
            return iter.getPosition();
        }

        @Override
        public int previousIndex() {
            return iter.getPosition() - 1;
        }

        @Override
        public void remove() {
            iter.prev().remove();
        }

        @Override
        public void set(@Nullable T t) {
            iter.prev().set(t);
        }

        @Override
        public void add(@Nullable T t) {
            iter.insertBefore(t);
        }
    }
}
