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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SequenceJavaListTest {
    private SequenceJavaList<String> list;

    @BeforeEach
    void prepare() {
        this.list = new SequenceJavaList<>(String.class, List.of("a", "b", "c", "d", "e"));
    }

    @Test
    void asSList() {
        assertEquals(list, list.asSequence().asJavaList());
    }

    @Test
    void size() {
        assertEquals(5, list.size());
    }

    @Test
    void listIterator() {
        var iter = list.listIterator();

        assertEquals("a", iter.next());
        assertEquals("b", iter.next());
        assertEquals("c", iter.next());
        assertEquals("d", iter.next());
        assertEquals("e", iter.next());
        assertTrue(iter.hasPrevious());
        assertFalse(iter.hasNext());
        assertEquals("e", iter.previous());
        assertEquals("d", iter.previous());
        assertEquals("c", iter.previous());
        assertEquals("b", iter.previous());
        assertEquals("a", iter.previous());
        assertFalse(iter.hasPrevious());
        assertTrue(iter.hasNext());

        assertEquals("a", iter.next());
        assertEquals("b", iter.next());
        iter.remove();
        assertEquals(4, list.size());

        assertEquals("c", iter.next());
        assertEquals("d", iter.next());

        assertEquals(2, iter.previousIndex());
        assertEquals(3, iter.nextIndex());

        assertEquals("d", iter.previous());
        assertEquals("c", iter.previous());
        assertEquals("a", iter.previous());
        iter.remove();
        assertEquals(List.of("c", "d", "e"), list);
    }

    @Test
    void isEmpty() {
        assertFalse(list.isEmpty());
        assertTrue(new SListJavaList<String>(String.class).isEmpty());
    }

    @Test
    void contains() {
        assertTrue(list.contains("c"));
        assertFalse(list.contains("f"));
    }

    @Test
    void add() {
        list.add("f");
        assertEquals("f", list.getLast());

        list.add(2, "f");
        assertEquals("f", list.get(2));
        assertEquals("c", list.get(3));
    }

    @Test
    void remove() {
        list.remove(2);
        assertFalse(list.contains("c"));

        list.remove("d");
        assertFalse(list.contains("d"));
        assertEquals(3, list.size());

        list.removeFirst();
        assertEquals("b", list.getFirst());
        assertEquals(2, list.size());
    }

    @Test
    void clear() {
        list.clear();
        assertNotNull(list.asSequence());
        assertTrue(list.isEmpty());
    }

    @Test
    void get() {
        assertEquals("d", list.get(3));
    }

    @Test
    void set() {
        list.set(1, "B");
        assertEquals("B", list.get(1));
    }

    @Test
    void indexOf() {
        assertEquals(4, list.indexOf("e"));
    }
}