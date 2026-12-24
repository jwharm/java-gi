/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2025 Jan-Willem Harmannij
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

package org.javagi.regress;

import org.gnome.glib.PtrArray;
import org.gnome.gobject.Value;
import org.javagi.gobject.types.Types;
import org.junit.jupiter.api.Test;

import static org.gnome.gi.regress.Regress.*;

public class TestGPtrArray {
    @Test
    void nullGValuePtrArray() {
        annotationPtrArray(null);
    }

    @Test
    void emptyGValuePtrArray() {
        annotationPtrArray(new PtrArray<>());
    }

    @Test
    void nonEmptyGValuePtrArray() {
        var values = new PtrArray<Value>();

        var a = new Value();
        a.init(Types.INT);
        a.setInt(1);
        values.add(a);

        var b = new Value();
        b.init(Types.INT);
        b.setInt(2);
        values.add(b);

        annotationPtrArray(values);
    }
}
