/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2026 Jan-Willem Harmannij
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

package org.javagi.base;

import org.javagi.operations.NativeOperations;

public interface GenericBiType<S extends GenericBiType<S, T, U>, T, U> {
    void setNativeOperations(NativeOperations<T> operationsT, NativeOperations<U> operationsU);

    default S setGenericType(Class<T> t, Class<U> u) {
        setNativeOperations(NativeOperations.createFor(t), NativeOperations.createFor(u));
        return (S) this;
    }

    default S setGenericType(TypeReference<T> t, TypeReference<U> u) {
        setNativeOperations(NativeOperations.createFor(t), NativeOperations.createFor(u));
        return (S) this;
    }
}
