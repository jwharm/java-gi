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

import org.gnome.glib.SList;
import org.gnome.gtk.Gtk;
import org.gnome.gtk.Label;
import org.gnome.pango.Context;
import org.gnome.pango.Layout;
import org.gnome.pango.LayoutLine;
import org.gnome.pango.LayoutRun;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test reading an {@link SList} from a field.
 */
public class PangoLayoutLineTest {

    @Test
    public void testPangoLayoutLine() {
        Gtk.init();

        String TEST_STR = "test";
        int TEST_LENGTH = TEST_STR.length();

        Label label = new Label();
        Context context = label.getPangoContext();
        Layout layout = new Layout(context);
        layout.setText(TEST_STR, TEST_LENGTH);

        SList<LayoutLine> lines = layout.getLinesReadonly();
        LayoutLine line = lines.getFirst();
        assertNotNull(line);

        SList<LayoutRun> runs = line.readRuns();
        LayoutRun run = runs.getFirst();
        assertNotNull(run);
        assertEquals(TEST_LENGTH, run.readItem().readNumChars());
    }
}
