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

import org.javagi.base.TransferOwnership;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public class ManagedOperations<A> implements NativeOperations<A> {
    private NativeOperations<A> operations;
    private TransferOwnership ownership;

    public ManagedOperations(NativeOperations<A> operations, TransferOwnership ownership) {
        this.operations = operations;
        this.ownership = ownership;
    }

    public NativeOperations<A> getOperations() {
        return operations;
    }

    public void setOperations(NativeOperations<A> operations) {
        this.operations = operations;
    }

    public TransferOwnership getOwnership() {
        return ownership;
    }

    public void setOwnership(TransferOwnership ownership) {
        this.ownership = ownership;
    }

    @Override
    public @Nullable A read(@Nullable MemorySegment address) {
        return operations.read(address);
    }

    @Override
    public MemorySegment write(@Nullable A value) {
        if (ownership == ELEMENTS || ownership == FULL)
            return operations.copy(value);
        else
            return operations.write(value);
    }

    @Override
    public void free(@Nullable MemorySegment address) {
        if (ownership == ELEMENTS || ownership == FULL)
            operations.free(address);
    }
}
