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

package org.javagi.operations;

import org.gnome.glib.Type;
import org.gnome.gobject.GObject;
import org.javagi.base.Filename;
import org.javagi.base.Proxy;
import org.javagi.base.TransferOwnership;
import org.javagi.gobject.BoxedUtil;
import org.javagi.gobject.annotations.Flags;
import org.javagi.gobject.types.TypeCache;
import org.javagi.base.TypeReference;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.lang.reflect.ParameterizedType;
import java.util.Set;

/// This class defines operations to perform on a generic datatype (usually the
/// elements in a collection) that Java-GI can marshal between Java and native
/// code.
///
/// ### Available operations
/// The following operations are available:
/// - [read] a Java object from native memory
/// - [write] a Java object to native memory (increasing the reference count)
/// - [copy] the native memory (or increase reference count) for a Java object
/// - [free] the native memory (or decrease reference count) for a Java object
///
/// ### Ownership
/// A NativeOperations object manages the ownership state of the instance,
/// which (in case of collections) can be the container, elements, both (i.e.
/// full ownership) or none. Full ownership is the default. As a result, a
/// generic collection that is constructed by Java code will free the elements
/// after removal. When the instance is passed from and to native code, the
/// ownership is updated according to the GObject-Introspection annotations.
///
/// The ownership status can be overridden with [setOwnership].
///
/// @param <A> The Java type of the elements
public abstract class NativeOperations<A> {
    protected TransferOwnership ownership = TransferOwnership.FULL;

    public void setOwnership(TransferOwnership ownership) {
        this.ownership = ownership;
    }

    /** Read a Java object from native memory */
    public abstract @Nullable A read(@Nullable MemorySegment address);

    /// Write a Java object to native memory (not copying or increasing the
    /// reference count).
    /// For primitive values, strings and byte arrays, a `copy` call is
    /// identical to a `write` call.
    public abstract MemorySegment write(@Nullable A value);

    /// Copy the native memory (or increase reference count) for a Java object.
    /// For primitive values, strings and byte arrays, a `copy` call is
    /// identical to a `write` call.
    public MemorySegment copy(@Nullable A value) {
        return write(value);
    }

    /// Free the native memory (or decrease reference count) for a Java object
    public abstract void free(@Nullable MemorySegment address);

    /// Create a NativeOperations instance for the requested type.
    /// The [TypeReference] can be used to specify generic type parameters.
    ///
    /// @param typeRef the type to use as generic type, for example
    ///                `new TypeRef<Set<ApplicationFlags>>() {}`
    /// @param <E> the generic type of the returned NativeOperations for `type`
    /// @return a NativeOperations instance for the requested type
    /// @throws IllegalArgumentException when [E] is not a supported type.
    /// @throws IllegalArgumentException when [E] is not a supported type.
    public static <E> NativeOperations<E> createFor(TypeReference<E> typeRef) {
        return createFor(typeRef.getType());
    }

    /// Create a NativeOperations instance for the requested type.
    /// Use [#createFor(TypeReference)] when [E] is a generic type.
    ///
    /// @param type the type to use as generic type, for example
    ///             `String.class`, `int.class` or `Widget.class`
    /// @param <E> the generic type of the returned NativeOperations for `type`
    /// @return a NativeOperations instance for the requested type
    /// @throws IllegalArgumentException when [E] is not a supported type.
    @SuppressWarnings("unchecked") // Checked with cls.equals(), isAssignableFrom() etc
    public static <E> NativeOperations<E> createFor(java.lang.reflect.@Nullable Type type) {
        return switch (type) {
            case null ->
                    new NullOperations<>();
            case Class<?> cls when MemorySegment.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new PointerOperations();
            case Class<?> cls when cls.equals(Boolean.class) || cls.equals(boolean.class) ->
                    (NativeOperations<E>) new BooleanOperations();
            case Class<?> cls when cls.equals(Byte.class) || cls.equals(byte.class) ->
                    (NativeOperations<E>) new ByteOperations();
            case Class<?> cls when cls.equals(Character.class) || cls.equals(char.class) ->
                    (NativeOperations<E>) new CharacterOperations();
            case Class<?> cls when cls.equals(Double.class) || cls.equals(double.class) ->
                    (NativeOperations<E>) new DoubleOperations();
            case Class<?> cls when cls.equals(Float.class) || cls.equals(float.class) ->
                    (NativeOperations<E>) new FloatOperations();
            case Class<?> cls when cls.equals(Integer.class) || cls.equals(int.class) ->
                    (NativeOperations<E>) new IntegerOperations();
            case Class<?> cls when cls.equals(Long.class) || cls.equals(long.class) ->
                    (NativeOperations<E>) new LongOperations();
            case Class<?> cls when cls.equals(Short.class) || cls.equals(short.class) ->
                    (NativeOperations<E>) new ShortOperations();
            case Class<?> cls when cls.equals(String.class) ->
                    (NativeOperations<E>) new StringOperations();
            case Class<?> cls when cls.equals(Filename.class) ->
                    (NativeOperations<E>) new FilenameOperations();
            case Class<?> cls when GObject.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new GObjectOperations<>();
            case Class<?> cls when Proxy.class.isAssignableFrom(cls) && BoxedUtil.isBoxed(TypeCache.getType(cls)) ->
                    (NativeOperations<E>) new BoxedOperations<>(cls);
            case Class<?> cls when Proxy.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new StructOperations<>(cls);
            case Class<?> cls when Enum.class.isAssignableFrom(cls) && cls.isAnnotationPresent(Flags.class) ->
                    (NativeOperations<E>) new FlagsOperations<>(cls);
            case Class<?> cls when Enum.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new EnumOperations<>(cls);
            case Class<?> cls when cls.equals(Type.class) ->
                    (NativeOperations<E>) new TypeOperations();
            case Class<?> cls when cls.equals(Byte[].class) || cls.equals(byte[].class) ->
                    (NativeOperations<E>) new GByteArrayOperations();
            // Set<Flags>
            case ParameterizedType pt when pt.getRawType() instanceof Class<?> cls
                            && Set.class.isAssignableFrom(cls)
                            && pt.getActualTypeArguments()[0] instanceof Class<?> flagsType ->
                    (NativeOperations<E>) new FlagsOperations<>(flagsType);
            // Other generic types: GList, GSList, GHashTable: treat as boxed types.
            // This discards the type information of the contents.
            // TODO: Construct NativeOperations that return a fully generic
            //       GList/GSList/GHashTable from the ParameterizedType here.
            case ParameterizedType pt when pt.getRawType() instanceof Class<?> cls
                            && Proxy.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new BoxedOperations<>(cls);
            default ->
                    throw new IllegalArgumentException("Unsupported type: " + type.getTypeName());
        };
    }

    @Override
    public int hashCode() {
        return 31 * getClass().hashCode() + ownership.hashCode();
    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (this == o) return true;
        if (o == null || !getClass().equals(o.getClass())) return false;
        NativeOperations<?> no = (NativeOperations<?>) o;
        return ownership.equals(no.ownership);
    }
}
