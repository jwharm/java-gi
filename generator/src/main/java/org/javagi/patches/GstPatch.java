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

package org.javagi.patches;

import org.javagi.gir.Record;
import org.javagi.util.Patch;
import org.javagi.gir.*;

import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;

/**
 * GstMapFlags is an "extendable" bitfield type. Flags values are added
 * in other namespaces. Java doesn't allow extending an enum, so we
 * generate integer constants instead.
 */
public class GstPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        Namespace ns = repository.namespace();
        if ("Gst".equals(ns.name())) {
            // Add integer constants for all GstMapFlags members
            add(ns, new Constant(
                    Map.of("name", "MAP_READ", "value", "1"),
                    List.of(new Doc("map for read access"), gintType())));
            add(ns, new Constant(
                    Map.of("name", "MAP_WRITE", "value", "2"),
                    List.of(new Doc("map for write access"), gintType())));
            add(ns, new Constant(
                    Map.of("name", "MAP_FLAG_LAST", "value", "65536"),
                    List.of(new Doc("first flag that can be used for custom purposes"), gintType())));

            // Remove GstMapFlags
            remove(ns, Bitfield.class, "name", "MapFlags");

            // Different in GStreamer 1.28 between Linux and Windows/macOS
            remove(ns, Record.class, "name", "ParamSpecArray");
            remove(ns, Record.class, "name", "ParamSpecFraction");
        }
    }

    @Override
    public GirElement patchElement(GirElement element, String namespace) {
        // Replace all references to GstMapFlags with integers
        if (element instanceof Type t && "GstMapFlags".equals(t.cType()))
            return gintType();

        // gst_vec_deque_new and gst_vec_deque_new_for_struct are constructors
        if (element instanceof Function f
                && List.of("gst_vec_deque_new", "gst_vec_deque_new_for_struct").contains(f.callableAttrs().cIdentifier()))
            return new Constructor(f.attributes(), f.children());

        return element;
    }

    // Utility function to quickly create a <type name="gint" c:type="gint"/>
    private static Type gintType() {
        return new Type(Map.of("name", "gint", "c:type", "gint"), emptyList());
    }
}
