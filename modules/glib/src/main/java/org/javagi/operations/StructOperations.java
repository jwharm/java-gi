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

import org.javagi.base.Proxy;
import org.gnome.glib.GLib;
import org.javagi.gobject.types.Types;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.reflect.Constructor;
import java.util.function.Function;

import static java.lang.foreign.MemorySegment.NULL;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.util.Objects.requireNonNull;
import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public final class StructOperations<B extends Proxy> extends NativeOperations<B> {
    private final Function<MemorySegment, B> constructor;
    private final long instanceSize;

    public StructOperations(Class<?> cls) {
        if (!Proxy.class.isAssignableFrom(cls))
            throw new IllegalArgumentException("Not a Proxy class: " + cls);

        try {
            @SuppressWarnings("unchecked") // checked with Proxy.class.isAssignableFrom(cls)
            var ctor = (Constructor<B>) cls.getConstructor(MemorySegment.class);
            this.constructor = address -> {
                try {
                    return ctor.newInstance(address);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            };
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        long size = 0;
        try {
            if (Types.getLayout(cls) instanceof MemoryLayout memoryLayout)
                size = memoryLayout.byteSize();
        } catch (Exception ignored) {
        }
        this.instanceSize = size;
    }

    public StructOperations(Function<MemorySegment, B> constructor, long instanceSize) {
        this.constructor = constructor;
        this.instanceSize = instanceSize;
    }

    public @Nullable B read(@Nullable MemorySegment address) {
        return address == null ? null : constructor.apply(address.get(ADDRESS, 0));
    }

    public MemorySegment write(@Nullable B value) {
        return value == null ? NULL : value.handle();
    }

    public MemorySegment copy(@Nullable B value) {
        if (value == null)
            return NULL;
        if (instanceSize <= 0)
            throw new UnsupportedOperationException("Cannot copy " + value.getClass().getName() + " with unknown size");
        return requireNonNull(GLib.malloc(instanceSize)).copyFrom(value.handle().reinterpret(instanceSize));
    }

    public void free(@Nullable MemorySegment address) {
        if (ownership == FULL || ownership == ELEMENTS)
            GLib.free(address);
    }
}
