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

package org.javagi.operations;

import org.javagi.glib.PtrArray;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.util.List;

import static java.lang.foreign.MemorySegment.NULL;
import static org.javagi.base.TransferOwnership.FULL;
import static org.javagi.base.TransferOwnership.NONE;

public class PtrArrayOperations<T> implements NativeOperations<List<@Nullable T>> {
    private final NativeOperations<T> operations;

    public PtrArrayOperations(NativeOperations<T> operations) {
        this.operations = operations;
    }

    @Override
    public @Nullable List<@Nullable T> read(@Nullable MemorySegment address) {
        if (address == null)
            return null;
        return PtrArray.read(address, operations, NONE);
    }

    @Override
    public MemorySegment write(@Nullable List<@Nullable T> value) {
        return value == null ? NULL : PtrArray.allocate(value, operations, NONE);
    }

    @Override
    public MemorySegment copy(@Nullable List<@Nullable T> value) {
        return value == null ? NULL : PtrArray.allocate(value, operations, FULL);
    }

    @Override
    public void free(@Nullable MemorySegment address) {
        if (address != null)
            PtrArray.unref(address);
    }
}
