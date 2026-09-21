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

import org.gnome.glib.GLib;
import org.javagi.base.Filename;
import org.javagi.interop.Interop;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

import static java.lang.foreign.MemorySegment.NULL;
import static java.util.Objects.requireNonNull;

public class FilenameOperations implements NativeOperations<Filename> {
    final static FilenameOperations INSTANCE = new FilenameOperations();

    public @Nullable Filename read(@Nullable MemorySegment address) {
        if (address == null)
            return null;
        String value = Interop.getString(address);
        return value == null ? null : new Filename(value);
    }

    public MemorySegment write(@Nullable Filename value) {
        return value == null ? NULL : Interop.allocate(value.toString(), Interop.mallocAllocator());
    }

    public MemorySegment copy(MemorySegment address) {
        Filename filename = requireNonNull(read(address));
        return Interop.mallocAllocator().allocateFrom(filename.toString());
    }

    public void free(@Nullable MemorySegment address) {
        GLib.free(address);
    }
}
