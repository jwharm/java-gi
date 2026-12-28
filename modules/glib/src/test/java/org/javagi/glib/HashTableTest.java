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

import org.gnome.glib.*;
import org.javagi.base.GErrorException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test GHashTable wrapper class
 */
public class HashTableTest {

    @Test
    void testStringHashTable() {
        try {
            Map<String, String> hashTable = Uri.parseParams("name=john&age=41", -1, "&");
            assertEquals(2, hashTable.size());
            assertTrue(hashTable.containsKey("name"));
            assertTrue(hashTable.containsKey("age"));
            assertEquals("john", hashTable.get("name"));
            assertEquals("41", hashTable.get("age"));
        } catch (GErrorException e) {
            fail(e);
        }
    }
}
