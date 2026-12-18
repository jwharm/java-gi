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

package org.gnome.glib;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.ref.Cleaner;
import java.util.*;
import org.javagi.base.ExceptionHandler;
import org.javagi.base.Out;
import org.javagi.base.TransferOwnership;
import org.javagi.interop.Interop;
import org.javagi.operations.NativeOperations;
import org.javagi.operations.NullOperations;
import org.jspecify.annotations.Nullable;

import static java.lang.foreign.MemorySegment.NULL;
import static org.javagi.base.TransferOwnership.*;

/// Use a GHashTable as a Java Map.
public class HashTable<T, U> extends AbstractMap<@Nullable T, @Nullable U> {
    static {
        GLib.javagi$ensureInitialized();
    }

    private record HashTableCleaner(MemorySegment address) implements Runnable {
        public void run() {
            unref(address);
        }
    }

    private final static Cleaner CLEANER = Cleaner.create();
    private final HashMap<@Nullable T, @Nullable U> hashMap = new HashMap<>();

    /// Create a Java Map for the provided GHashTable memory address.
    ///
    /// @param address     the memory address of the native object
    /// @param operationsT native operations for the keys
    /// @param operationsU native operations for the values
    /// @param ownership   specifies how ownership is transferred to us
    public HashTable(MemorySegment address, NativeOperations<T> operationsT, NativeOperations<U> operationsU, TransferOwnership ownership) {
        if (address.equals(NULL))
            return;

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment iter = arena.allocate(getHashTableIterMemoryLayout());
            iterInit(iter, address);
            Out<T> key = new Out<>();
            Out<U> value = new Out<>();
            while (iterNext(iter, arena, operationsT, operationsU, key, value))
                hashMap.put(key.get(), value.get());
        }

        if (ownership == FULL || ownership == CONTAINER)
            unref(address);
    }

    public HashTable() {
    }

    public HashTable(Map<T, U> other) {
        putAll(other);
    }

    /// Get the GType of the HashTable class.
    ///
    /// @return the GType
    public static @Nullable Type getType() {
        return Interop.getType("g_hash_table_get_type");
    }

    /// The memory layout of the native GHashTable struct.
    ///
    /// @return the memory layout
    private static MemoryLayout getHashTableIterMemoryLayout() {
        return MemoryLayout.structLayout(
                ValueLayout.ADDRESS.withName("dummy1"),
                ValueLayout.ADDRESS.withName("dummy2"),
                ValueLayout.ADDRESS.withName("dummy3"),
                ValueLayout.JAVA_INT.withName("dummy4"),
                ValueLayout.JAVA_INT.withName("dummy5"),
                ValueLayout.ADDRESS.withName("dummy6")
        ).withName("GHashTableIter");
    }

    @Override
    public Set<Entry<@Nullable T, @Nullable U>> entrySet() {
        return hashMap.entrySet();
    }

    @Override
    public @Nullable U put(@Nullable T key, @Nullable U value) {
        return hashMap.put(key, value);
    }

    @Override
    public boolean isEmpty() {
        return hashMap.isEmpty();
    }

    @Override
    public boolean containsValue(Object value) {
        return hashMap.containsValue(value);
    }

    @Override
    public boolean containsKey(Object key) {
        return hashMap.containsKey(key);
    }

    @Override
    public @Nullable U get(Object key) {
        return hashMap.get(key);
    }

    @Override
    public void putAll(Map<? extends @Nullable T, ? extends @Nullable U> m) {
        hashMap.putAll(m);
    }

    @Override
    public void clear() {
        hashMap.clear();
    }

    @Override
    public Set<@Nullable T> keySet() {
        return hashMap.keySet();
    }

    @Override
    public Collection<@Nullable U> values() {
        return hashMap.values();
    }

    /// Allocate a new GHashTable with the contents of this Map
    ///
    /// @param operationsT native operations for the keys
    /// @param operationsU native operations for the values
    /// @param ownership   specifies how ownership is transferred
    /// @return the memory address of the GHashTable
    public MemorySegment allocate(NativeOperations<T> operationsT, NativeOperations<U> operationsU, TransferOwnership ownership) {
        MemorySegment hashTable = newFull(operationsT, operationsU);
        for (Map.Entry<T, U> entry : hashMap.entrySet())
            insert(hashTable, operationsT, operationsU, ownership, entry.getKey(), entry.getValue());

        if (ownership != FULL)
            CLEANER.register(this, new HashTableCleaner(hashTable));

        return hashTable;
    }

    /// Allocate and return a native GHashTable, assuming that no ownership
    /// is transferred.
    ///
    /// @return the memory address of the GHashTable
    public MemorySegment allocate() {
        // Create NativeOperations instances by looking at the classes of the
        // map keys and values.
        NativeOperations<T> operationsT = new NullOperations<>();
        NativeOperations<U> operationsU = new NullOperations<>();
        for (var entry : hashMap.entrySet()) {
            var key = entry.getKey();
            var value = entry.getValue();
            if (key != null) {
                operationsT = NativeOperations.createFor(key.getClass());
                if (value != null) {
                    operationsU = NativeOperations.createFor(value.getClass());
                    break;
                }
            }
        }
        return allocate(operationsT, operationsU, NONE);
    }

    // g_hash_table_iter_init
    private static void iterInit(MemorySegment iter, MemorySegment hashTable) {
        try {
            NativeHandles.g_hash_table_iter_init.invokeExact(iter, hashTable);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    // g_hash_table_iter_next
    private static <T, U> boolean iterNext(MemorySegment iter,
                                           Arena arena,
                                           NativeOperations<T> operationsT, NativeOperations<U> operationsU,
                                           Out<T> key, Out<U> value) {
        int result;
        MemorySegment keyPointer = arena.allocate(ValueLayout.ADDRESS);
        MemorySegment valuePointer = arena.allocate(ValueLayout.ADDRESS);
        try {
            result = (int) NativeHandles.g_hash_table_iter_next.invokeExact(iter, keyPointer, valuePointer);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
        key.set(operationsT.read(keyPointer.get(ValueLayout.ADDRESS, 0)));
        value.set(operationsU.read(valuePointer.get(ValueLayout.ADDRESS, 0)));
        return result != 0;
    }

    // g_hash_table_new_full
    private static <T, U> MemorySegment newFull(NativeOperations<T> operationsT, NativeOperations<U> operationsU) {
        try {
            return (MemorySegment) NativeHandles.g_hash_table_new_full.invokeExact(
                    Interop.getHashFunc(operationsT),
                    Interop.getEqualFunc(operationsT),
                    Interop.getFreeFunc(operationsT),
                    Interop.getFreeFunc(operationsU));
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    // g_hash_table_insert
    private static <T, U> void insert(MemorySegment hashTable,
                                      NativeOperations<T> operationsT, NativeOperations<U> operationsU,
                                      TransferOwnership ownership,
                                      @Nullable T key, @Nullable U value) {
        MemorySegment k;
        if (key == null)
            k = NULL;
        else if (ownership == NONE || ownership == CONTAINER)
            k = operationsT.write(key);
        else
            k = operationsT.copy(key);

        MemorySegment v;
        if (value == null)
            v = NULL;
        else if (ownership == NONE || ownership == CONTAINER)
            v = operationsU.write(value);
        else
            v = operationsU.copy(value);

        try {
            int ignored = (int) NativeHandles.g_hash_table_insert.invokeExact(hashTable, k, v);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    // g_hash_table_unref
    private static void unref(MemorySegment address) {
        try {
            NativeHandles.g_hash_table_unref.invokeExact(address);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    private static final class NativeHandles {
        static final MethodHandle g_hash_table_iter_init = Interop.downcallHandle(
                "g_hash_table_iter_init", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS), false);

        static final MethodHandle g_hash_table_iter_next = Interop.downcallHandle(
                "g_hash_table_iter_next", FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS), false);

        private static final MethodHandle g_hash_table_new_full = Interop.downcallHandle(
                "g_hash_table_new_full", FunctionDescriptor.of(ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS), false);

        static final MethodHandle g_hash_table_insert = Interop.downcallHandle(
                "g_hash_table_insert", FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS), false);

        static final MethodHandle g_hash_table_unref = Interop.downcallHandle("g_hash_table_unref",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), false);
    }
}
