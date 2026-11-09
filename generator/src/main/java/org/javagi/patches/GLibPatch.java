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

import org.javagi.configuration.ClassNames;
import org.javagi.gir.*;
import org.javagi.gir.Record;
import org.javagi.util.Patch;

import java.util.List;
import java.util.Map;

import static org.javagi.util.CollectionUtils.listOfNonNull;
import static java.util.Collections.emptyList;
import static org.javagi.util.CollectionUtils.mapOf;

public class GLibPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        Namespace ns = repository.namespace();
        if (!"GLib".equals(ns.name()))
            return;

        // Add missing generic type parameters
        for (var type : ns.select("TraverseNodeFunc#callback", "node", "*#type")) {
            if (type instanceof Type t) {
                t.withChildren(
                        new Type(Map.of("java-gi-type-variable", "T"), emptyList()),
                        new Type(Map.of("java-gi-type-variable", "U"), emptyList())
                );
            }
        }

        // Add missing generic type parameters
        for (var type : ns.select("HashTable", "{new_similar,ref}", "*#return-value", "*#type")) {
            if (type instanceof Type t) {
                t.withChildren(
                        new Type(Map.of("java-gi-type-variable", "T"), emptyList()),
                        new Type(Map.of("java-gi-type-variable", "U"), emptyList())
                );
            }
        }

        // Add missing generic type parameters
        for (var type : ns.select("Scanner", "scope_foreach_symbol", "func", "*#type")) {
            if (type instanceof Type t) {
                t.withChildren(
                        new Type(Map.of("gpointer", "gpointer"), emptyList()),
                        new Type(Map.of("gpointer", "gpointer"), emptyList())
                );
            }
        }

        /*
         * GType was removed from GLib, but is still used
         * by `g_strv_get_type`
         */
        var gtype = new Alias(
                Map.of("name", "Type", "c:type", "GType"),
                List.of(new Type(Map.of("name", "gsize", "c:type", "gsize"), emptyList())));
        add(ns, gtype);

        // Inject methods in GVariant class
        var variant = (Record) ns.select("Variant#record").getFirst();
        inject(variant, """
            ///
            /// Get the GType of the GVariant class
            ///
            /// @return the GType
            ///
            public static $T getType() {
                return $T.VARIANT;
            }
            """, ClassNames.G_TYPE, ClassNames.TYPES);

        inject(variant, """
            ///
            /// Create a GVariant from a Java Object.
            ///
            /// @param object the Java Object to pack into a GVariant
            /// @return the GVariant with the packed Object
            /// @see $1T#pack
            ///
            public static $2T pack(Object object) {
                return $1T.pack(object);
            }
            """, ClassNames.VARIANTS, ClassNames.G_VARIANT);

        inject(variant, """
            ///
            /// Unpack a GVariant into a Java Object.
            ///
            /// @return the unpacked Java Object
            /// @see $1T#unpack
            ///
            public Object unpack() {
                return $1T.unpack(this, false);
            }
            """, ClassNames.VARIANTS);

        inject(variant, """
            ///
            /// Unpack a GVariant into a Java Object. Nested GVariants are
            /// recursively unpacked.
            ///
            /// @return the unpacked Java Object
            /// @see $1T#unpack
            ///
            public Object unpackRecursive() {
                return $1T.unpack(this, true);
            }
            """, ClassNames.VARIANTS);
    }

    @Override
    public GirElement patchElement(GirElement element, String namespace) {
        // GPtrArray is an <array> in GIR, but in Java-GI it's an ordinary class.
        if (element instanceof Array array && "GPtrArray*".equals(array.cType()))
            return new Type(array.attributes(), array.children());

        if (!"GLib".equals(namespace))
            return element;

        // These are defined as functions, but we can treat them as constructors
        Map<String, String> functions = mapOf(
                "g_async_queue_new", "new",
                "g_async_queue_new_full", "new_full",
                "g_hash_table_new", "new",
                "g_hash_table_new_full", "new_full",
                "g_list_alloc", "new",
                "g_node_new", "new",
                "g_slist_alloc", "new",
                "g_ptr_array_new", "new",
                "g_ptr_array_new_from_array", "from_array",
                "g_ptr_array_new_from_null_terminated_array", "from_null_terminated_array",
                "g_ptr_array_new_full", "full",
                "g_ptr_array_new_full_null_terminated", "full_null_terminated",
                "g_ptr_array_new_take", "take",
                "g_ptr_array_new_take_null_terminated", "take_null_terminated",
                "g_ptr_array_new_with_free_func", "new_with_free_func",
                "g_queue_new", "new",
                "g_sequence_new", "new",
                "g_thread_pool_new", "new",
                "g_thread_pool_new_full", "new_full"
        );
        if (element instanceof Function f && functions.containsKey(f.callableAttrs().cIdentifier()))
            return new Constructor(f.attributes(), f.children())
                    .withAttribute("name", functions.get(f.callableAttrs().cIdentifier()));

        /*
         * g_strfreev is nicely specified in the Gir file to take an array
         * of Strings. However, this makes Java-GI generate code to allocate
         * a new memory segment from a Java String[] parameter. So we patch
         * it to expect a pointer (a MemorySegment parameter in Java).
         */
        if (element instanceof Function f && "g_strfreev".equals(f.callableAttrs().cIdentifier())) {
            Parameter current = f.parameters().parameters().getFirst();
            Parameter replacement = current.withChildren(
                    current.infoElements().doc(),
                    new Type(Map.of("name", "gpointer", "c:type", "gpointer"), emptyList()));
            return f.withChildren(
                    f.infoElements().doc(),
                    f.infoElements().sourcePosition(),
                    f.returnValue(),
                    f.parameters().withChildren(replacement));
        }

        /*
         * GLib.Strv is an alias for a String[], but it is defined as a type
         * with name="utf8" (though the c-type is "gchar**"). We change it to an
         * array.
         */
        if (element instanceof Alias a && "Strv".equals(a.name())) {
            return new Alias(a.attributes(), listOfNonNull(
                    a.infoElements().doc(),
                    a.infoElements().sourcePosition(),
                    new Array(Map.of("zero-terminated", "1"),
                              List.of(new Type(Map.of("name", "utf8"), emptyList())))));
        }

        return element;
    }
}
