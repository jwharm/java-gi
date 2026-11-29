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
import org.javagi.base.Enumeration;
import org.javagi.gobject.types.TypeCache;
import org.javagi.interop.Interop;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.util.function.Function;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.util.Objects.requireNonNull;
import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public final class EnumOperations<B extends Enum<B>> extends NativeOperations<B> {
    private final Function<Integer, B> constructor;

    @SuppressWarnings("unchecked")
    public EnumOperations(Class<?> cls) {
        this.constructor = (Function<Integer, B>) requireNonNull(
                TypeCache.getEnumConstructor(TypeCache.getType(cls)));
    }

    public @Nullable B read(@Nullable MemorySegment address) {
        if (address == null)
            return null;
        return constructor.apply(Interop.getInteger(address));
    }

    public MemorySegment write(@Nullable B value) {
        MemorySegment mem = requireNonNull(GLib.malloc0(JAVA_INT.byteSize()));
        if (value instanceof Enumeration e)
            mem.set(JAVA_INT, 0, e.getValue());
        else
            mem.set(JAVA_INT, 0, value == null ? 0 : value.ordinal());
        return mem;
    }

    public void free(@Nullable MemorySegment address) {
        if (ownership == FULL || ownership == ELEMENTS)
            GLib.free(address);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + constructor.hashCode();
    }

    @Override
    public boolean equals(@Nullable Object o) {
        return super.equals(o) && o instanceof EnumOperations<?> eo && constructor.equals(eo.constructor);
    }
}
