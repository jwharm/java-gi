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

package org.javagi.glib;

import org.gnome.glib.Tree;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TreeJavaMapTest {
    private Tree<String, String> tree;
    private TreeJavaMap<String, String> map;

    @BeforeEach
    void prepare() {
        tree = new Tree<>(String.class, String.class,
                (s1, s2) -> {
                    if (s1 == null && s2 == null) return 0;
                    if (s1 == null) return -1;
                    if (s2 == null) return 1;
                    return s1.compareTo(s2);
                });
        tree.insert("a", "aa");
        tree.insert("b", "bb");
        tree.insert("c", "cc");
        tree.insert("d", "dd");
        tree.insert("e", "ee");
        map = new TreeJavaMap<>(tree);
    }

    @Test
    void put() {
        map.put("f", "ff");
        assertNotNull(tree.lookup("f"));
    }

    @Test
    void size() {
        assertEquals(5, map.size());
    }

    @Test
    void containsKey() {
        assertTrue(map.containsKey("a"));
        assertFalse(map.containsKey("f"));
    }

    @Test
    void get() {
        assertEquals("cc", map.get("c"));
    }

    @Test
    void remove() {
        map.remove("a");
        assertFalse(map.containsKey("a"));
        assertEquals(4, map.size());
    }

    @Test
    void clear() {
        map.clear();
        assertEquals(0, tree.nnodes());
    }

    @Test
    void isEmpty() {
        assertFalse(map.isEmpty());
        tree.removeAll();
        assertTrue(map.isEmpty());
    }

    @Test
    void containsValue() {
        assertTrue(map.containsValue("aa"));
        assertFalse(map.containsValue("ff"));
    }
}