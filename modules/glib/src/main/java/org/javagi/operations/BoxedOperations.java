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

import org.gnome.glib.Type;
import org.javagi.base.Proxy;
import org.javagi.gobject.BoxedUtil;
import org.javagi.gobject.types.TypeCache;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.util.function.Function;

import static java.lang.foreign.MemorySegment.NULL;
import static java.util.Objects.requireNonNull;
import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public final class BoxedOperations<B extends Proxy> extends NativeOperations<B> {
    private final Type type;

    public BoxedOperations(Class<?> cls) {
        this.type = TypeCache.getType(cls);
        if (!BoxedUtil.isBoxed(type))
            throw new IllegalArgumentException("Not a boxed type: " + type);
    }

    public B read(@Nullable MemorySegment address) {
        @SuppressWarnings("unchecked")
        var constructor = (Function<MemorySegment, B>) requireNonNull(TypeCache.getConstructor(type, null));
        return constructor.apply(address);
    }

    public MemorySegment write(@Nullable B value) {
        return value == null ? NULL : value.handle();
    }

    public MemorySegment copy(@Nullable B value) {
        return value == null ? NULL : requireNonNull(BoxedUtil.copy(type, read(value.handle()), 0));
    }

    public void free(@Nullable MemorySegment address) {
        if (ownership == FULL || ownership == ELEMENTS)
            BoxedUtil.free(type, read(address), null);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + type.hashCode();
    }

    @Override
    public boolean equals(@Nullable Object o) {
        return super.equals(o) && o instanceof BoxedOperations<?> bo && type.equals(bo.type);
    }
}
