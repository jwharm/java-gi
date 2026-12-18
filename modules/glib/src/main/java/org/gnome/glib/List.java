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

/// Use a GList as a Java List.
public class List<T> extends AbstractList<@Nullable T> {
    static {
        GLib.javagi$ensureInitialized();
    }

    private record ListCleaner<T> (MemorySegment list) implements Runnable {
        public void run() {
            ListNode<T> node = new ListNode<>(list);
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

    /// Create a List proxy instance for the provided memory address.
    ///
    /// @param address    the memory address of the native object
    /// @param operations native operations for the keys
    /// @param ownership  specifies how ownership is transferred to us
    public List(MemorySegment address, NativeOperations<T> operations, TransferOwnership ownership) {
        MemorySegment list = Interop.reinterpret(address, ListNode.getMemoryLayout().byteSize());

        if (list.equals(NULL))
            return;

        ListNode<T> node = new ListNode<>(list);
        while (node != null) {
            arrayList.add(node.readData(operations));
            node.freeData(operations, ownership);
            node = node.readNext();
        }

        if (ownership == FULL || ownership == CONTAINER) {
            node = new ListNode<>(list);
            node.free();
        }
    }

    /// Create a new empty List.
    public List() {
    }

    /// Create a new List and copy the elements from `other` into it.
    ///
    /// @param other a Collection to copy into the new List
    public List(Collection<T> other) {
        addAll(other);
    }

    /// Allocate and return a native GList.
    ///
    /// @param  operations native operations for the keys
    /// @param  ownership  specifies how ownership is transferred
    /// @return the memory address of the first GList node, or
    ///         [MemorySegment#NULL] when the list is empty.
    public MemorySegment allocate(NativeOperations<T> operations, TransferOwnership ownership) {
        if (arrayList.isEmpty())
            return NULL;

        MemorySegment address = NULL;
        ListNode<T> node = null;
        ListNode<T> prev;

        for (T t : arrayList) {
            prev = node;
            node = ListNode.alloc(operations);
            node.writeData(t, operations, ownership);
            node.writePrev(prev);
            if (prev == null)
                address = node.handle();
            else
                prev.writeNext(node);
        }

        if (ownership == NONE || ownership == ELEMENTS)
            CLEANER.register(this, new ListCleaner<>(address));

        return address;
    }

    /// Allocate and return a native GList, assuming that no ownership
    /// is transferred.
    ///
    /// @return the memory address of the first GList node, or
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
    /// The `GList` struct is used for each element in a doubly-linked list.
    ///
    @Generated("org.javagi.JavaGI")
    private static class ListNode<T> extends ProxyInstance {
        ///
        /// Create a List proxy instance for the provided memory address.
        ///
        /// @param address the memory address of the native object
        ///
        public ListNode(MemorySegment address) {
            super(Interop.reinterpret(address, getMemoryLayout().byteSize()));
        }

        ///
        /// Allocate a new List.
        ///
        /// @param arena to control the memory allocation scope
        ///
        public ListNode(Arena arena) {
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
                        ValueLayout.ADDRESS.withName("next"),
                        ValueLayout.ADDRESS.withName("prev")
                    ).withName("GList");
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
        public @Nullable ListNode<T> readNext() {
            MemorySegment _result = (MemorySegment) NativeHandles.next.get(handle(), 0);
            ListNode<T> _returnValue = NULL.equals(_result) ? null : new ListNode(_result);
            return _returnValue;
        }

        ///
        /// Write a value in the field `next`.
        ///
        /// @param next The new value for the field `next`
        ///
        public void writeNext(@Nullable ListNode<T> next) {
            NativeHandles.next.set(handle(), 0, (next == null ? NULL : next.handle()));
        }

        ///
        /// Read the value of the field `prev`.
        ///
        /// @return The value of the field `prev`
        ///
        public @Nullable ListNode<T> readPrev() {
            MemorySegment _result = (MemorySegment) NativeHandles.prev.get(handle(), 0);
            ListNode<T> _returnValue = NULL.equals(_result) ? null : new ListNode(_result);
            return _returnValue;
        }

        ///
        /// Write a value in the field `prev`.
        ///
        /// @param prev The new value for the field `prev`
        ///
        public void writePrev(@Nullable ListNode<T> prev) {
            NativeHandles.prev.set(handle(), 0, (prev == null ? NULL : prev.handle()));
        }

        ///
        /// Allocates space for one `GList` element. It is called by
        /// g_list_append(), g_list_prepend(), g_list_insert() and
        /// g_list_insert_sorted() and so is rarely used on its own.
        ///
        /// @return a pointer to the newly-allocated `GList` element
        ///
        public static <T> ListNode<T> alloc(NativeOperations<T> operations) {
            MemorySegment _result;
            try {
                _result = (MemorySegment) NativeHandles.g_list_alloc.invokeExact();
            } catch (Throwable _err) {
                throw new AssertionError(_err);
            }
            ExceptionHandler.propagateExceptions();
            if (_result == null || _result.equals(NULL)) {
                return null;
            }
            ListNode<T> _returnValue = new ListNode(_result);
            return _returnValue;
        }

        ///
        /// Frees all of the memory used by a `GList`.
        /// The freed elements are returned to the slice allocator.
        ///
        /// If list elements contain dynamically-allocated memory, you should
        /// either use g_list_free_full() or free them manually first.
        ///
        /// It can be combined with g_steal_pointer() to ensure the list head pointer
        /// is not left dangling:
        /// ```C
        /// GList *list_of_borrowed_things = …;  /<!-- -->* (transfer container) *<!-- -->/
        /// g_list_free (g_steal_pointer (&list_of_borrowed_things));
        /// ```
        ///
        public void free() {
            try {
                NativeHandles.g_list_free.invokeExact(handle());
            } catch (Throwable _err) {
                throw new AssertionError(_err);
            }
            ExceptionHandler.propagateExceptions();
        }

        private static final class NativeHandles {
            static final MethodHandle g_list_alloc = Interop.downcallHandle("g_list_alloc",
                    FunctionDescriptor.of(ValueLayout.ADDRESS), false);

            static final MethodHandle g_list_free = Interop.downcallHandle("g_list_free",
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), false);

            static final VarHandle data = getMemoryLayout().varHandle(
                    MemoryLayout.PathElement.groupElement("data"));

            static final VarHandle next = getMemoryLayout().varHandle(
                    MemoryLayout.PathElement.groupElement("next"));

            static final VarHandle prev = getMemoryLayout().varHandle(
                    MemoryLayout.PathElement.groupElement("prev"));
        }
    }
}
