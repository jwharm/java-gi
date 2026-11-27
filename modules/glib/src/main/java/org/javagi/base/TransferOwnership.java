/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2025 Jan-Willem Harmannij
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

/**
 * Types of ownership that Java-GI can have over a container and its elements.
 */
public enum TransferOwnership {
    /**
     * We do not own the container nor the elements
     */
    NONE,

    /**
     * We own the container but not the elements
     */
    CONTAINER,

    /**
     * We own the elements but not the container
     */
    ELEMENTS,

    /**
     * We own the container and the elements
     */
    FULL
}
