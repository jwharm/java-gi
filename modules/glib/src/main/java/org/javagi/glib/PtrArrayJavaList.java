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

import org.gnome.glib.PtrArray;
import org.javagi.base.Out;
import org.javagi.operations.NativeOperations;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.AbstractList;
import java.util.Objects;

/**
 * Use a GPtrArray as a Java List.
 */
public class PtrArrayJavaList<T> extends AbstractList<T> {
    private static final long SIZE_T = ValueLayout.ADDRESS.byteSize();
    private final PtrArray<T> ptrArray;
    private final NativeOperations<T> operations;

    public PtrArrayJavaList(PtrArray<T> ptrArray, NativeOperations<T> operations) {
        this.ptrArray = ptrArray;
        this.operations = operations;
    }

    @Override
    public int size() {
        return ptrArray.readLen();
    }

    @Override
    @SuppressWarnings("unchecked") // it's checked
    public boolean contains(Object element) {
        try {
            return ptrArray.findWithEqualFunc((T) element, Objects::equals, null);
        } catch (ClassCastException cce) {
            return false;
        }
    }

    @Override
    @SuppressWarnings("unchecked") // it's checked
    public int indexOf(Object element) {
        try {
            Out<Integer> index = new Out<>();
            if (ptrArray.findWithEqualFunc((T) element, Objects::equals, index))
                return index.get();
        } catch (ClassCastException _) {
        }
        return -1;
    }

    @Override
    public @Nullable T get(int index) {
        MemorySegment seg = ptrArray.readPdata().reinterpret(SIZE_T * size());
        MemorySegment ptr = seg.getAtIndex(ValueLayout.ADDRESS, index);
        return operations.read(ptr);
    }

    @Override
    public @Nullable T set(int index, T element) {
        MemorySegment seg = ptrArray.readPdata().reinterpret(SIZE_T * size());
        MemorySegment ptr = seg.getAtIndex(ValueLayout.ADDRESS, index);
        T prev = operations.read(ptr);
        seg.setAtIndex(ValueLayout.ADDRESS, index, operations.write(element));
        return prev;
    }

    @Override
    public boolean add(T t) {
        ptrArray.add(t);
        return true;
    }

    @Override
    public void add(int index, T element) {
        if (index == size())
            ptrArray.insert(-1, element);
        else
            ptrArray.insert(index, element);
    }

    @Override
    public T remove(int index) {
        return ptrArray.removeIndex(index);
    }

    @Override
    protected void removeRange(int fromIndex, int toIndex) {
        ptrArray.removeRange(fromIndex, toIndex - fromIndex);
    }

    @Override
    public void clear() {
        ptrArray.removeRange(0, size());
    }
}