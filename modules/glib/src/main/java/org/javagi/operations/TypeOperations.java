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
import org.gnome.glib.Type;
import org.javagi.interop.Interop;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.util.Objects.requireNonNull;

public class TypeOperations implements NativeOperations<Type> {
    final static TypeOperations INSTANCE = new TypeOperations();

    public @Nullable Type read(@Nullable MemorySegment address) {
        return address == null ? null : new Type(address.address()); // GPOINTER_TO_TYPE
    }

    public MemorySegment write(@Nullable Type type) {
        return type == null ? MemorySegment.NULL : MemorySegment.ofAddress(type.getValue()); // GTYPE_TO_POINTER
    }

    public MemorySegment copy(MemorySegment address) {
        MemorySegment mem = requireNonNull(GLib.malloc0(JAVA_LONG.byteSize()));
        Type type = read(address);
        if (type != null)
            mem.set(JAVA_LONG, 0, type.getValue());
        return mem;
    }

    public void free(@Nullable MemorySegment address) {
        GLib.free(address);
    }
}
