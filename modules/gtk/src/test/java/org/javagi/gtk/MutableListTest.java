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

package org.javagi.gtk;

import org.gnome.gtk.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MutableListTest {
    @Test
    public void testMutableList() {
        Gtk.init();

        AnyFilter list = new AnyFilter();
        assertEquals(0, list.size());

        list.add(StringFilter.builder().setSearch("a").build());
        list.add(StringFilter.builder().setSearch("b").build());
        list.add(StringFilter.builder().setSearch("c").build());

        assertEquals(3, list.size());

        list.set(0, StringFilter.builder().setSearch("d").build());

        assertEquals(3, list.size());
        assertEquals("d", list.get(0).toString());

        list.add(1, StringFilter.builder().setSearch("e").build());

        assertEquals(4, list.size());
        assertEquals("d", list.get(0).toString());
        assertEquals("e", list.get(1).toString());
        assertEquals("b", list.get(2).toString());

        list.remove(1);

        assertEquals(3, list.size());
        assertEquals("d", list.get(0).toString());
        assertEquals("b", list.get(1).toString());

        list.clear();

        assertEquals(0, list.size());
    }
}
