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

import org.gnome.gtk.Gtk;
import org.gnome.gtk.Window;
import org.gnome.gtk.WindowGroup;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test GList wrapper class (ListJavaList)
 */
public class ListTest {

    @Test
    public void testListJavaList() {
        Gtk.init();

        // Generate a glist with 10 elements
        ArrayList<Window> input = new ArrayList<>();
        for (int i = 0; i < 10; i++)
            input.add(new Window());

        WindowGroup group = new WindowGroup();
        for (Window win : input)
            group.addWindow(win);

        // Check glist size
        List<Window> glist = group.listWindows().asJavaList();
        assertEquals(10, glist.size());

        // Check all elements are in the glist
        for (Window win : glist)
            assertTrue(input.contains(win));

        // Add and remove element at head
        Window newElem = new Window();
        ListIterator<Window> iter = glist.listIterator();
        iter.add(newElem);

        assertEquals(11, glist.size());
        assertEquals(newElem, glist.getFirst());

        iter.next();
        iter.previous();
        iter.remove();

        assertEquals(10, glist.size());

        // Add element in between
        iter.next();
        iter.next();
        iter.add(newElem);
        iter.next();
        assertEquals(newElem, iter.previous());

        // Empty list
        List<Window> emptyList = new WindowGroup().listWindows().asJavaList();
        assertEquals(0, emptyList.size());
        assertTrue(emptyList.isEmpty());
    }
}
