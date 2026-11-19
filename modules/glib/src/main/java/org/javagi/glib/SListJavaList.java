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

import org.gnome.glib.SList;
import org.javagi.base.TypeReference;
import org.javagi.operations.NativeOperations;
import org.jspecify.annotations.Nullable;

import java.util.AbstractSequentialList;
import java.util.ListIterator;

/**
 * Use a GSList as a Java List.
 */
public class SListJavaList<T> extends AbstractSequentialList<T> {
    private @Nullable SList<T> slist;
    private final NativeOperations<T> operations;

    public SListJavaList(SList<T> slist, NativeOperations<T> operations) {
        this.slist = slist;
        this.operations = operations;
    }

    @Override
    public ListIterator<T> listIterator(int index) {
        var iter = new ListIterator<T>() {
            @Nullable SList<T> prev = null;
            @Nullable SList<T> last = null;
            int index = -1;

            @Override
            public boolean hasNext() {
                return last.readNext() != null;
            }

            @Override
            public T next() {
                index++;
                prev = last;
                last = slist.readNext();
                return last.readData();
            }

            @Override
            public boolean hasPrevious() {
                return false;
            }

            @Override
            public T previous() {
                throw new UnsupportedOperationException();
            }

            @Override
            public int nextIndex() {
                return index + 1;
            }

            @Override
            public int previousIndex() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void remove() {
                if (prev == null || last == null)
                    throw new IllegalStateException();
                prev.removeLink(last);
                last = prev;
                prev = null;
            }

            @Override
            public void set(T t) {
                if (last == null)
                    throw new IllegalStateException();
                last.writeData(t);
            }

            @Override
            public void add(T t) {
                if (last == null) {
                    last = slist = new SList<>((TypeReference<T>) null);
                    slist.setNativeOperations(operations);
                    slist.writeData(t);
                } else {
                    last.insert(t, 0);
                    next();
                }
            }
        };
        for (int i = 0; i < index - 1; i++) {
            if (iter.hasNext())
                iter.next();
            else
                throw new IndexOutOfBoundsException();
        }
        return iter;
    }

    @Override
    public int size() {
        return slist == null ? 0 : slist.length();
    }
}
