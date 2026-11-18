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

import org.gnome.gio.ApplicationFlags;
import org.gnome.glib.*;
import org.javagi.base.GErrorException;
import org.javagi.base.TypeReference;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test GHashTable wrapper class
 */
public class HashTableTest {

    @Test
    void testStringHashTable() {
        try {
            HashTable<String, String> hashTable = Uri.parseParams("name=john&age=41", -1, "&");
            assertEquals(2, hashTable.size());
            assertTrue(hashTable.contains("name"));
            assertTrue(hashTable.contains("age"));
            assertEquals("john", hashTable.lookup("name"));
            assertEquals("41", hashTable.lookup("age"));
        } catch (GErrorException e) {
            fail(e);
        }
    }

    @Test
    void testEnumHashTable() {
        var table = new HashTable<>(String.class, ChecksumType.class);
        table.insert("foo", ChecksumType.SHA256);
        assertEquals(ChecksumType.SHA256, table.lookup("foo"));
        table.remove("foo");
        assertFalse(table.contains("foo"));
    }

    @Test
    void testFlagsHashTable() {
        var flags = Set.of(ApplicationFlags.HANDLES_OPEN, ApplicationFlags.HANDLES_COMMAND_LINE);
        var table2 = new HashTable<>(String.class, new TypeReference<Set<ApplicationFlags>>() {}.getType());
        table2.insert("app flags", flags);
        assertEquals(flags, table2.lookup("app flags"));
    }
}
