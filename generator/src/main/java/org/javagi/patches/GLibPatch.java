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
import org.javagi.javapoet.ClassName;
import org.javagi.util.Patch;

import java.lang.foreign.MemorySegment;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import static org.javagi.util.CollectionUtils.listOfNonNull;
import static java.util.Collections.emptyList;
import static org.javagi.util.CollectionUtils.mapOf;
import static org.javagi.util.Conversions.nullable;

public class GLibPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        Namespace ns = repository.namespace();
        if (!"GLib".equals(ns.name()))
            return;

        // Add missing generic type parameters
        for (var type : ns.select("TraverseNodeFunc#callback", "node", "*#type")) {
            addTypeVariablesTU(type);
        }
        for (var type : ns.select("HashTable", "{new_similar,ref}", "*#return-value", "*#type")) {
            addTypeVariablesTU(type);
        }
        for (var type : ns.select("HashTableIter", "init", "hash_table", "*#type")) {
            addTypeVariablesTU(type);
        }
        for (var type : ns.select("HashTableIter", "get_hash_table", "*#return-value", "*#type")) {
            addTypeVariablesTU(type);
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
         * GType was removed from GLib, but is still used by `g_strv_get_type`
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

        // Inject constructor in GHashTable class
        var hashTable = (Record) ns.select("HashTable#record").getFirst();
        inject(hashTable, """
            private static final MethodHandle g_hash_table_new_full = Interop.downcallHandle(
                    "g_hash_table_new_full",
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                                          ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    false);

            ///
            /// Creates a new `GHashTable` with a reference count of 1.
            ///
            /// For the type parameters, use Java class (such as `String.class`). For
            /// generic types, in which case it can be useful to use a [$1T].
            ///
            /// For example, to construct a `GHashTable` with String keys and values:
            /// ```java
            /// new HashTable<>(String.class, String.class);
            /// ```
            ///
            /// And to construct a `GHashTable` with integer keys and flags values:
            /// ```java
            /// new HashTable<>(
            ///     int.class,
            ///     new TypeReference<Set<ApplicationFlags>() {}.getType()
            /// );
            /// ```
            ///
            /// @param genericTypeT the Java type of the keys `<T>`
            /// @param genericTypeU the Java type of the values `<U>`
            ///
            public HashTable($6T genericTypeT, $6T genericTypeU) {
                $2T<T> _operationsT = $2T.createFor(genericTypeT);
                $2T<U> _operationsU = $2T.createFor(genericTypeU);
        
                $3T _result;
                try {
                    _result = (MemorySegment) g_hash_table_new_full.invokeExact(
                            Interop.getHashFunc(_operationsT),
                            Interop.getEqualFunc(_operationsT),
                            Interop.getFreeFunc(_operationsT),
                            Interop.getFreeFunc(_operationsU));
                } catch (Throwable _err) {
                    throw new AssertionError(_err);
                }
                $4T.propagateExceptions();
        
                super(_result);
        
                this._operationsT = _operationsT;
                this._operationsU = _operationsU;
                $5T.takeOwnership(this);
                $5T.setFreeFunc(this, "g_hash_table_unref");
            }
            """, ClassNames.TYPE_REFERENCE, ClassNames.NATIVE_OPERATIONS, MemorySegment.class,
                 ClassNames.EXCEPTION_HANDLER, ClassNames.MEMORY_CLEANER, nullable(java.lang.reflect.Type.class));

        var sequence = (Record) ns.select("Sequence#record").getFirst();
        inject(sequence, """
            private static final MethodHandle g_sequence_new = Interop.downcallHandle(
                    "g_sequence_new",
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    false);
        
            ///
            /// Creates a new GSequence.
            ///
            /// For the type parameters, use Java class (such as `String.class`). For
            /// generic types, in which case it can be useful to use a [$1T].
            ///
            /// @param genericTypeT the Java type of the keys `<T>`
            /// @since 2.14
            ///
            public Sequence($6T genericType) {
                $2T<T> operations = $2T.createFor(genericType);
                $3T _result;
                $3T freeFunc = Interop.getFreeFunc(operations);
                try {
                    _result = ($3T) g_sequence_new.invokeExact(freeFunc);
                } catch (Throwable _err) {
                    throw new AssertionError(_err);
                }
                $4T.propagateExceptions();
                this(_result);
                this._operationsT = operations;
                $5T.takeOwnership(this);
                $5T.setFreeFunc(this, "g_sequence_free");
            }
            """, ClassNames.TYPE_REFERENCE, ClassNames.NATIVE_OPERATIONS, MemorySegment.class,
                ClassNames.EXCEPTION_HANDLER, ClassNames.MEMORY_CLEANER, nullable(java.lang.reflect.Type.class));

        // Inject "asJavaList()" method in list/array classes
        String asJavaList = """
            ///
            /// Wrap this $1L in a Java $2T.
            ///
            /// @return a Java $2T that operates on the data in this $1L
            ///
            public $2T<T> asJavaList() {
                return new $3T<T>(this);
            }
            """;

        inject(sequence, asJavaList, sequence.cType(), List.class, ClassName.get("org.javagi.glib", "SequenceJavaList"));

        var ptrArray = (Record) ns.select("PtrArray#record").getFirst();
        inject(ptrArray, asJavaList, ptrArray.cType(), List.class, ClassName.get("org.javagi.glib", "PtrArrayJavaList"));

        var slist = (Record) ns.select("SList#record").getFirst();
        inject(slist, asJavaList, slist.cType(), List.class, ClassName.get("org.javagi.glib", "SListJavaList"));

        var list = (Record) ns.select("List#record").getFirst();
        inject(list, asJavaList, list.cType(), List.class, ClassName.get("org.javagi.glib", "ListJavaList"));

        var queue = (Record) ns.select("Queue#record").getFirst();
        inject(queue, asJavaList, queue.cType(), Deque.class, ClassName.get("org.javagi.glib", "QueueJavaDeque"));

        // Inject "asJavaMap()" method in collection classes
        String asJavaMap = """
            ///
            /// Wrap this $1L in a Java Map.
            ///
            /// @return a Java Map that operates on the data in this $1L
            ///
            public $2T<T, U> asJavaMap() {
                return new $3T<T, U>(this);
            }
            """;

        inject(hashTable, asJavaMap,hashTable.cType(), Map.class, ClassName.get("org.javagi.glib", "HashTableJavaMap"));

        var tree = (Record) ns.select("Tree#record").getFirst();
        inject(tree, asJavaMap, tree.cType(), Map.class, ClassName.get("org.javagi.glib", "TreeJavaMap"));
    }

    private static void addTypeVariablesTU(Node type) {
        if (type instanceof Type t) {
            t.withChildren(
                    new Type(Map.of("java-gi-type-variable", "T"), emptyList()),
                    new Type(Map.of("java-gi-type-variable", "U"), emptyList())
            );
        }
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
                "g_list_alloc", "new",
                "g_node_new", "new",
                "g_slist_alloc", "new",
                "g_ptr_array_new", "new",
                "g_queue_new", "new",
                "g_sequence_new", "new",
                "g_thread_pool_new", "new",
                "g_thread_pool_new_full", "new_full"
        );
        if (element instanceof Function f && functions.containsKey(f.callableAttrs().cIdentifier()))
            return new Constructor(f.attributes(), f.children())
                    .withAttribute("name", functions.get(f.callableAttrs().cIdentifier()));


        /*
         * Several functions in the Sequence class actually operate on SequenceIter.
         * They are reparented to the SequenceIter class with metadata rules, and here
         * we change them from functions to methods.
         */
        if (element instanceof Function f && List.of(
                "g_sequence_foreach_range",
                "g_sequence_get",
                "g_sequence_insert_before",
                "g_sequence_move",
                "g_sequence_move_range",
                "g_sequence_range_get_midpoint",
                "g_sequence_remove",
                "g_sequence_remove_range",
                "g_sequence_set",
                "g_sequence_sort_changed",
                "g_sequence_sort_changed_iter",
                "g_sequence_swap").contains(f.callableAttrs().cIdentifier())) {
            return BasePatch.functionToMethod(f);
        }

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
