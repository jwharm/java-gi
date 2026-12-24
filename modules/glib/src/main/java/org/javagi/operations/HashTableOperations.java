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

import org.gnome.glib.HashTable;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

import static java.lang.foreign.MemorySegment.NULL;
import static org.javagi.base.TransferOwnership.FULL;
import static org.javagi.base.TransferOwnership.NONE;

public class HashTableOperations<T, U> implements NativeOperations<HashTable<T, U>> {
    private final NativeOperations<T> operationsT;
    private final NativeOperations<U> operationsU;

    public HashTableOperations(NativeOperations<T> operationsT, NativeOperations<U> operationsU) {
        this.operationsT = operationsT;
        this.operationsU = operationsU;
    }

    @Override
    public @Nullable HashTable<T, U> read(@Nullable MemorySegment address) {
        if (address == null)
            return null;
        return new HashTable<>(address, operationsT, operationsU, NONE);
    }

    @Override
    public MemorySegment write(@Nullable HashTable<T, U> value) {
        return value == null ? NULL : value.allocate(operationsT, operationsU, NONE);
    }

    @Override
    public MemorySegment copy(@Nullable HashTable<T, U> value) {
        return value == null ? NULL : value.allocate(operationsT, operationsU, FULL);
    }

    @Override
    public void free(@Nullable MemorySegment address) {
        if (address != null)
            new HashTable<>(address, operationsT, operationsU, FULL);
    }
}
