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

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.VarHandle;
import java.lang.ref.Cleaner;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;

import org.javagi.base.*;
import org.javagi.base.TransferOwnership;
import org.javagi.interop.Interop;
import org.javagi.operations.NativeOperations;
import org.javagi.operations.NullOperations;
import org.jspecify.annotations.Nullable;

import static java.lang.foreign.MemorySegment.NULL;
import static java.util.Objects.requireNonNull;
import static org.javagi.base.TransferOwnership.*;

/// Use a GPtrArray as a Java List.
public class PtrArray<T> extends AbstractList<T> {
    static {
        GLib.javagi$ensureInitialized();
    }

    private record PtrArrayCleaner(MemorySegment address) implements Runnable {
        public void run() {
            unref(address);
        }
    }

    private final static Cleaner CLEANER = Cleaner.create();
    private final ArrayList<@Nullable T> arrayList = new ArrayList<>();

    /// Create a PtrArray proxy instance for the provided memory address.
    ///
    /// @param address the memory address of the native object
    /// @param operations native operations for the keys
    public PtrArray(MemorySegment address, NativeOperations<T> operations, TransferOwnership ownership) {
        if (address.equals(NULL))
            throw new NullPointerException("Cannot construct PtrArray for NULL pointer");

        MemorySegment gPtrArray = Interop.reinterpret(address, getMemoryLayout().byteSize());
        MemorySegment pdata = readPdata(gPtrArray);
        int len = readLen(gPtrArray);
        @Nullable T[] elements = Interop.getGenericArray(operations, pdata, len, NONE);
        requireNonNull(elements);
        arrayList.ensureCapacity(len);
        Collections.addAll(arrayList, elements);

        if (ownership == FULL || ownership == CONTAINER)
            unref(gPtrArray);
    }

    /// Create a new empty PtrArray.
    public PtrArray() {
    }

    /// Create a new PtrArray and copy the elements from `other` into it.
    ///
    /// @param other a Collection to copy into the new PtrArray
    public PtrArray(Collection<T> other) {
        addAll(other);
    }

    /// Get the GType of the PtrArray class.
    ///
    /// @return the GType
    public static @Nullable Type getType() {
        return Interop.getType("g_ptr_array_get_type");
    }

    /// The memory layout of the native PtrArray struct.
    ///
    /// @return the memory layout
    public static MemoryLayout getMemoryLayout() {
        return MemoryLayout.structLayout(
                    ValueLayout.ADDRESS.withName("pdata"),
                    ValueLayout.JAVA_INT.withName("len"),
                    MemoryLayout.paddingLayout(4)
                ).withName("GPtrArray");
    }

    /// Allocate and return a native GPtrArray.
    ///
    /// @param operations native operations for the pointers
    /// @param ownership  specifies how ownership is transferred
    /// @return the memory address of the GPtrArray
    public MemorySegment allocate(NativeOperations<T> operations, TransferOwnership ownership) {
        MemorySegment gPtrArray = newWithFreeFunc(Interop.getFreeFunc(operations));
        for (T element : arrayList)
            add(gPtrArray, element, operations, ownership);

        if (ownership != FULL)
            CLEANER.register(this, new PtrArrayCleaner(gPtrArray));

        return gPtrArray;
    }

    /// Allocate and return a native GPtrArray, assuming that no ownership
    /// is transferred.
    ///
    /// @return the memory address of the GPtrArray
    public MemorySegment allocate() {
        // Create a NativeOperations instance by looking at the class of the
        // list elements.
        NativeOperations<T> operations = new NullOperations<>();
        for (T t : arrayList) {
            if (t != null) {
                operations = NativeOperations.createFor(t.getClass());
                break;
            }
        }
        return allocate(operations, NONE);
    }

    @Override
    public @Nullable T get(int index) {
        return arrayList.get(index);
    }

    @Override
    public int size() {
        return arrayList.size();
    }

    @Override
    public @Nullable T set(int index, @Nullable T element) {
        return arrayList.set(index, element);
    }

    @Override
    public void add(int index, @Nullable T element) {
        arrayList.add(index, element);
    }

    @Override
    public @Nullable T remove(int index) {
        return arrayList.remove(index);
    }

    @Override
    public boolean add(@Nullable T t) {
        return arrayList.add(t);
    }

    @Override
    public void clear() {
        arrayList.clear();
    }

    // read the pdata field
    private static MemorySegment readPdata(MemorySegment address) {
        return (MemorySegment) NativeHandles.pdata.get(address, 0);
    }

    // read the len field
    private static int readLen(MemorySegment address) {
        return (int) NativeHandles.len.get(address, 0);
    }

    // g_ptr_array_new_with_free_func
    private static MemorySegment newWithFreeFunc(MemorySegment elementFreeFunc) {
        try {
            return (MemorySegment) NativeHandles.g_ptr_array_new_with_free_func.invokeExact(elementFreeFunc);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    // g_ptr_array_add
    private void add(MemorySegment address, @Nullable T data, NativeOperations<T> operations, TransferOwnership ownership) {
        try {
            if (data == null)
                NativeHandles.g_ptr_array_add.invokeExact(address, NULL);
            else if (ownership == NONE || ownership == CONTAINER)
                NativeHandles.g_ptr_array_add.invokeExact(address, operations.write(data));
            else
                NativeHandles.g_ptr_array_add.invokeExact(address, operations.copy(data));
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        } finally {
            ExceptionHandler.propagateExceptions();
        }
    }

    // g_ptr_array_unref
    private static void unref(MemorySegment address) {
        try {
            NativeHandles.g_ptr_array_unref.invokeExact(address);
        } catch (Throwable _err) {
            throw new AssertionError(_err);
        }
        ExceptionHandler.propagateExceptions();
    }

    private static final class NativeHandles {
        static final MethodHandle g_ptr_array_add = Interop.downcallHandle("g_ptr_array_add",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS), false);

        static final MethodHandle g_ptr_array_new_with_free_func = Interop.downcallHandle(
                "g_ptr_array_new_with_free_func", FunctionDescriptor.of(ValueLayout.ADDRESS,
                ValueLayout.ADDRESS), false);

        static final MethodHandle g_ptr_array_unref = Interop.downcallHandle("g_ptr_array_unref",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), false);

        static final VarHandle pdata = getMemoryLayout().varHandle(
                MemoryLayout.PathElement.groupElement("pdata"));

        static final VarHandle len = getMemoryLayout().varHandle(
                MemoryLayout.PathElement.groupElement("len"));
    }
}
