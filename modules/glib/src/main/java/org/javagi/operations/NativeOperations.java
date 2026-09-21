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
import org.javagi.gobject.annotations.Flags;
import org.javagi.base.TypeReference;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;
import java.lang.reflect.ParameterizedType;
import java.util.Objects;
import java.util.Set;

/// This interface defines operations to perform on a datatype that Java-GI can
/// marshal between Java and native code:
///
/// - [read] a Java object from native memory
/// - [write] a Java object to native memory
/// - [copy] the native memory (or increase reference count) for a Java object
/// - [free] the native memory (or decrease reference count) for a Java object
///
/// @param <A> The Java class of the datatype
public interface NativeOperations<A> {
    @Nullable A read(@Nullable MemorySegment address);
    MemorySegment write(@Nullable A value);
    MemorySegment copy(MemorySegment address);
    void free(@Nullable MemorySegment address);

    default int hashCode(@Nullable MemorySegment address) {
        return Objects.hash(read(address));
    }

    default boolean equals(@Nullable MemorySegment address1, @Nullable MemorySegment address2) {
        return Objects.equals(read(address1), read(address2));
    }

    /// Create a NativeOperations instance for the requested type.
    /// The [TypeReference] is required to specify generic type parameters.
    ///
    /// @throws IllegalArgumentException when [E] is not a supported type.
    static <E> NativeOperations<E> createFor(TypeReference<E> typeRef) {
        return createFor(typeRef.getType());
    }

    /// Create a NativeOperations instance for the requested type.
    /// Use [#createFor(TypeReference)] when [E] is a generic type.
    ///
    /// @throws IllegalArgumentException when [E] is not a supported type.
    @SuppressWarnings("unchecked") // Checked with cls.equals(), isAssignableFrom() etc
    static <E> NativeOperations<E> createFor(java.lang.reflect.Type type) {
        return switch (type) {
            case Class<?> cls when MemorySegment.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) PointerOperations.INSTANCE;
            case Class<?> cls when cls.equals(Boolean.class) || cls.equals(boolean.class) ->
                    (NativeOperations<E>) BooleanOperations.INSTANCE;
            case Class<?> cls when cls.equals(Byte.class) || cls.equals(byte.class) ->
                    (NativeOperations<E>) ByteOperations.INSTANCE;
            case Class<?> cls when cls.equals(Character.class) || cls.equals(char.class) ->
                    (NativeOperations<E>) CharacterOperations.INSTANCE;
            case Class<?> cls when cls.equals(Double.class) || cls.equals(double.class) ->
                    (NativeOperations<E>) DoubleOperations.INSTANCE;
            case Class<?> cls when cls.equals(Float.class) || cls.equals(float.class) ->
                    (NativeOperations<E>) FloatOperations.INSTANCE;
            case Class<?> cls when cls.equals(Integer.class) || cls.equals(int.class) ->
                    (NativeOperations<E>) IntegerOperations.INSTANCE;
            case Class<?> cls when cls.equals(Long.class) || cls.equals(long.class) ->
                    (NativeOperations<E>) LongOperations.INSTANCE;
            case Class<?> cls when cls.equals(Short.class) || cls.equals(short.class) ->
                    (NativeOperations<E>) ShortOperations.INSTANCE;
            case Class<?> cls when cls.equals(String.class) ->
                    (NativeOperations<E>) StringOperations.INSTANCE;
            case Class<?> cls when cls.equals(Filename.class) ->
                    (NativeOperations<E>) FilenameOperations.INSTANCE;
            case Class<?> cls when GObject.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new GObjectOperations<>();
            case Class<?> cls when Proxy.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new BoxedOperations<>(cls);
            case Class<?> cls when Enum.class.isAssignableFrom(cls) && cls.isAnnotationPresent(Flags.class) ->
                    (NativeOperations<E>) new FlagsOperations<>(cls);
            case Class<?> cls when Enum.class.isAssignableFrom(cls) ->
                    (NativeOperations<E>) new EnumOperations<>(cls);
            case Class<?> cls when cls.equals(Type.class) ->
                    (NativeOperations<E>) TypeOperations.INSTANCE;
            case Class<?> cls when cls.equals(Byte[].class) || cls.equals(byte[].class) ->
                    (NativeOperations<E>) GByteArrayOperations.INSTANCE;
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
            case null, default ->
                    throw new IllegalArgumentException("Unsupported type: " + type.getTypeName());
        };
    }
}
