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
import org.javagi.gobject.types.TypeCache;
import org.javagi.interop.Interop;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.util.Set;
import java.util.function.Function;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.util.Objects.requireNonNull;
import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public final class FlagsOperations<B extends Enum<B>> extends NativeOperations<Set<B>> {
    private final Function<Integer, Set<B>> constructor;

    @SuppressWarnings("unchecked")
    public FlagsOperations(Class<?> cls) throws ClassCastException {
        this.constructor = (Function<Integer, Set<B>>) requireNonNull(
                TypeCache.getEnumConstructor(TypeCache.getType(cls)));
    }

    public @Nullable Set<B> read(@Nullable MemorySegment address) {
        if (address == null)
            return constructor.apply(0);
        return constructor.apply(Interop.getInteger(address));
    }

    public MemorySegment write(@Nullable Set<@Nullable B> flags) {
        MemorySegment mem = requireNonNull(GLib.malloc0(JAVA_INT.byteSize()));
        if (flags != null && !flags.isEmpty())
            mem.set(JAVA_INT, 0, Interop.enumSetToInt(flags));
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
        return super.equals(o) && o instanceof FlagsOperations<?> fo && constructor.equals(fo.constructor);
    }
}
