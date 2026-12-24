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

import org.javagi.base.*;
import org.javagi.interop.Interop;
import org.javagi.operations.NativeOperations;
import org.javagi.operations.NullOperations;
import org.jspecify.annotations.Nullable;

import javax.annotation.processing.Generated;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.VarHandle;
import java.lang.ref.Cleaner;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;

import static java.lang.foreign.MemorySegment.NULL;
import static org.javagi.base.TransferOwnership.*;

/// Use a GSList as a Java List.
public class SList<T> extends AbstractList<@Nullable T> {
    static {
        GLib.javagi$ensureInitialized();
    }

    private record SListCleaner<T> (MemorySegment slist) implements Runnable {
        public void run() {
            SListNode<T> node = new SListNode<>(slist);
            node.free();
        }
    }

    private record ElementCleaner<T> (MemorySegment data, NativeOperations<T> operations) implements Runnable {
        public void run() {
            operations.free(data);
        }
    }

    private final static Cleaner CLEANER = Cleaner.create();
    private final ArrayList<@Nullable T> arrayList = new ArrayList<>();

    /// Create a SList proxy instance for the provided memory address.
    ///
    /// @param address the memory address of the native object
    /// @param operations native operations for the keys
    /// @param ownership  specifies how ownership is transferred to us
    public SList(MemorySegment address, NativeOperations<T> operations, TransferOwnership ownership) {
        MemorySegment slist = Interop.reinterpret(address, SListNode.getMemoryLayout().byteSize());

        if (slist.equals(NULL))
            return;

        SListNode<T> node = new SListNode<>(slist);
        while (node != null) {
            arrayList.add(node.readData(operations));
            node.freeData(operations, ownership);
            node = node.readNext();
        }

        if (ownership == FULL || ownership == CONTAINER)
            new SListNode<>(slist).free();
    }

    /// Create a new empty SList.
    public SList() {
    }

    /// Create a new SList and copy the elements from `other` into it.
    ///
    /// @param other a Collection to copy into the new SList
    public SList(Collection<T> other) {
        addAll(other);
    }

    /// Allocate and return a native GSList.
    ///
    /// @param  operations native operations for the keys
    /// @param  ownership  specifies how ownership is transferred
    /// @return the memory address of the first GSList node, or
    ///         [MemorySegment#NULL] when the list is empty.
    public MemorySegment allocate(NativeOperations<T> operations, TransferOwnership ownership) {
        if (arrayList.isEmpty())
            return NULL;

        MemorySegment address = NULL;
        SListNode<T> node = null;
        SListNode<T> prev;

        for (T t : arrayList) {
            prev = node;
            node = SListNode.alloc(operations);
            node.writeData(t, operations, ownership);
            if (prev == null)
                address = node.handle();
            else
                prev.writeNext(node);
        }

        if (ownership == NONE || ownership == ELEMENTS)
            CLEANER.register(this, new SListCleaner<>(address));

        return address;
    }

    /// Allocate and return a native GSList, assuming that no ownership
    /// is transferred.
    ///
    /// @return the memory address of the first GSList node, or
    ///         [MemorySegment#NULL] when the list is empty.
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

    ///
    /// The `GSList` struct is used for each element in the singly-linked
    /// list.
    ///
    @Generated("org.javagi.JavaGI")
    private static class SListNode<T> extends ProxyInstance {
        ///
        /// Create a SList proxy instance for the provided memory address.
        ///
        /// @param address the memory address of the native object
        ///
        public SListNode(MemorySegment address) {
            super(Interop.reinterpret(address, getMemoryLayout().byteSize()));
        }

        ///
        /// Allocate a new SList.
        ///
        /// @param arena to control the memory allocation scope
        ///
        public SListNode(Arena arena) {
            super(arena.allocate(getMemoryLayout()));
        }

        ///
        /// The memory layout of the native struct.
        ///
        /// @return the memory layout
        ///
        public static MemoryLayout getMemoryLayout() {
            return MemoryLayout.structLayout(
                    ValueLayout.ADDRESS.withName("data"),
                    ValueLayout.ADDRESS.withName("next")
            ).withName("GSList");
        }

        ///
        /// Read the value of the field `data`.
        ///
        /// @return The value of the field `data`
        ///
        public T readData(NativeOperations<T> operations) {
            MemorySegment _result = (MemorySegment) NativeHandles.data.get(handle(), 0);
            T _returnValue = operations.read(_result);
            return _returnValue;
        }

        ///
        /// Write a value in the field `data`.
        ///
        /// @param data The new value for the field `data`
        ///
        public void writeData(@Nullable T data, NativeOperations<T> operations, TransferOwnership ownership) {
            if (data == null) {
                NativeHandles.data.set(handle(), 0, NULL);
            } else if (ownership == FULL || ownership == ELEMENTS) {
                NativeHandles.data.set(handle(), 0, operations.copy(data));
            } else {
                MemorySegment pointer = operations.write(data);
                NativeHandles.data.set(handle(), 0, pointer);
                CLEANER.register(this, new ElementCleaner<>(pointer, operations));
            }
        }

        ///
        /// Run the free-func that is applicable for the datatype of this list,
        /// according to ownership settings.
        ///
        public void freeData(NativeOperations<T> operations, TransferOwnership ownership) {
            if (ownership == FULL || ownership == ELEMENTS)
                operations.free((MemorySegment) NativeHandles.data.get(handle(), 0));
        }

        ///
        /// Read the value of the field `next`.
        ///
        /// @return The value of the field `next`
        ///
        public @Nullable SListNode<T> readNext() {
            MemorySegment _result = (MemorySegment) NativeHandles.next.get(handle(), 0);
            SListNode<T> _returnValue = NULL.equals(_result) ? null : new SListNode(_result);
            return _returnValue;
        }

        ///
        /// Write a value in the field `next`.
        ///
        /// @param next The new value for the field `next`
        ///
        public void writeNext(@Nullable SListNode<T> next) {
            NativeHandles.next.set(handle(), 0, (next == null ? NULL : next.handle()));
        }

        ///
        /// Allocates space for one `GSList` element. It is called by the
        /// g_slist_append(), g_slist_prepend(), g_slist_insert() and
        /// g_slist_insert_sorted() functions and so is rarely used on its own.
        ///
        /// @return a pointer to the newly-allocated `GSList` element.
        ///
        public static <T> SListNode<T> alloc(NativeOperations<T> operations) {
            MemorySegment _result;
            try {
                _result = (MemorySegment) NativeHandles.g_slist_alloc.invokeExact();
            } catch (Throwable _err) {
                throw new AssertionError(_err);
            }
            ExceptionHandler.propagateExceptions();
            if (_result == null || _result.equals(NULL)) {
                return null;
            }
            SListNode<T> _returnValue = new SListNode(_result);
            return _returnValue;
        }

        ///
        /// Frees all of the memory used by a `GSList`.
        /// The freed elements are returned to the slice allocator.
        ///
        /// If list elements contain dynamically-allocated memory,
        /// you should either use g_slist_free_full() or free them manually
        /// first.
        ///
        /// It can be combined with g_steal_pointer() to ensure the list head pointer
        /// is not left dangling:
        /// ```C
        /// GSList *list_of_borrowed_things = …;  /<!-- -->* (transfer container) *<!-- -->/
        /// g_slist_free (g_steal_pointer (&list_of_borrowed_things));
        /// ```
        ///
        public void free() {
            try {
                NativeHandles.g_slist_free.invokeExact(handle());
            } catch (Throwable _err) {
                throw new AssertionError(_err);
            }
            ExceptionHandler.propagateExceptions();
        }

        private static final class NativeHandles {
            static final MethodHandle g_slist_alloc = Interop.downcallHandle("g_slist_alloc",
                    FunctionDescriptor.of(ValueLayout.ADDRESS), false);

            static final MethodHandle g_slist_free = Interop.downcallHandle("g_slist_free",
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), false);

            static final VarHandle data = getMemoryLayout().varHandle(
                    MemoryLayout.PathElement.groupElement("data"));

            static final VarHandle next = getMemoryLayout().varHandle(
                    MemoryLayout.PathElement.groupElement("next"));
        }
    }
}
