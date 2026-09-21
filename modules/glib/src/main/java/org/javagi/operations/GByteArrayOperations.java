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

import org.gnome.glib.ByteArray;
import org.gnome.gobject.GObjects;
import org.javagi.base.TransferOwnership;
import org.javagi.gobject.types.Types;
import org.javagi.interop.Interop;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

public class GByteArrayOperations implements NativeOperations<byte[]> {
    final static GByteArrayOperations INSTANCE = new GByteArrayOperations();

    public byte @Nullable [] read(@Nullable MemorySegment address) {
        if (address == null)
            return null;
        int length = new ByteArray(address).readLen();
        return Interop.getByteArray(address, length, TransferOwnership.NONE);
    }

    public MemorySegment write(byte @Nullable [] data) {
        return ByteArray.takeUnowned(data).handle();
    }

    public MemorySegment copy(MemorySegment address) {
        return GObjects.boxedCopy(Types.BYTE_ARRAY, address);
    }

    public void free(@Nullable MemorySegment address) {
        if (address != null)
            new ByteArray(address).unref();
    }
}
