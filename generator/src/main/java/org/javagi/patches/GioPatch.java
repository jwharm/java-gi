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

import org.javagi.gir.*;
import org.javagi.gir.Class;
import org.javagi.util.Patch;

import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;

public class GioPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        var ns = repository.namespace();
        if (!"Gio".equals(ns.name()))
            return;

        /*
         * SettingsBackend has several functions with a Tree<String, Variant> parameter.
         * We add the generic type arguments to the parameter's type node.
         */
        List<Node> genericType = List.of(
                new Type(Map.of("name", "utf8", "c:type", "gchar*"), emptyList()),
                new Type(Map.of("name", "GLib.Variant", "c:type", "GVariant*"), emptyList())
        );
        var settingsBackend = (Class) ns.select("SettingsBackend#class").getFirst();
        for (String selector : List.of(
                "flatten_tree#function",
                "changed_tree#method",
                "write_tree#virtual-method")) {
            for (var func : settingsBackend.select(selector)) {
                if (func instanceof Callable)
                    ((Callable) func).parameters().parameters().getFirst().anyType().withChildren(genericType);
            }
        }
        // write_tree is a virtual method. Patch the callback in the typeclass field too.
        var type = (Type) ns.select(
                "SettingsBackendClass#record",
                "write_tree#field",
                "*#callback",
                "tree",
                "*#type").getFirst();
        type.withChildren(genericType);
    }
}
