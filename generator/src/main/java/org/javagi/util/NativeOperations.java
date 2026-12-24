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

package org.javagi.util;

import org.javagi.configuration.ClassNames;
import org.javagi.gir.*;
import org.javagi.javapoet.ClassName;
import org.javagi.javapoet.CodeBlock;
import org.javagi.javapoet.ParameterizedTypeName;
import org.javagi.javapoet.TypeVariableName;
import org.jspecify.annotations.Nullable;

import static org.javagi.util.CollectionUtils.getOrNull;
import static org.javagi.util.CollectionUtils.listOfNonNull;
import static org.javagi.util.Conversions.primitiveClassName;

public class NativeOperations {
    public static CodeBlock getNativeOperationsConstructor(@Nullable AnyType anyType) {
        return switch (anyType) {
            case Array a -> getNativeOperationsConstructor(a);
            case Type t -> getNativeOperationsConstructor(t);
            case null -> CodeBlock.of("new $T()", className("PointerOperations")); // unspecified type
        };
    }

    public static CodeBlock getNativeOperationsConstructor(Array array) {
        if ("GLib.ByteArray".equals(array.name()))
            return CodeBlock.of("new $T()", className("GByteArrayOperations"));
        throw new UnsupportedOperationException(array.toString());
    }

    public static CodeBlock getNativeOperationsConstructor(Type type) {
        if (type.typeVariable() instanceof String tv)
            return CodeBlock.of("_operations$L", tv);
        if (type.isPrimitive())
            return CodeBlock.of("new $T()", className(primitiveClassName(type.javaType()) + "Operations"));
        if (type.isString())
            return CodeBlock.of("new $T()", className("StringOperations"));
        if (type.isFilename())
            return CodeBlock.of("new $T()", className("FilenameOperations"));
        if (type.isMemorySegment())
            return CodeBlock.of("new $T()", className("PointerOperations"));
        if ("GLib.Type".equals(type.name()))
            return CodeBlock.of("new $T()", className("TypeOperations"));
        if (listOfNonNull("GLib.List", "GLib.SList", "GLib.PtrArray").contains(type.name()))
            return CodeBlock.of("new $T<>($L, $L)",
                    className(type.name().substring(5) + "Operations"),
                    getNativeOperationsConstructor(getOrNull(type.anyTypes(), 0)));
        if ("GLib.HashTable".equals(type.name()))
            return CodeBlock.of("new $T<>($L, $L)",
                    className("HashTableOperations"),
                    getNativeOperationsConstructor(getOrNull(type.anyTypes(), 0)),
                    getNativeOperationsConstructor(getOrNull(type.anyTypes(), 0)));

        RegisteredType target = type.lookup();
        if (target instanceof Enumeration)
            return CodeBlock.of("new $T($T.class)", className("EnumOperations"), target.typeName());
        if (target instanceof Bitfield)
            return CodeBlock.of("new $T($T.class)", className("FlagsOperations"), target.typeName());
        if (target instanceof Interface && target.checkIsGObject())
            return CodeBlock.of("new $T()", ParameterizedTypeName.get(className("GObjectOperations"), TypeVariableName.get("M")));
        if (target.checkIsGObject())
            return CodeBlock.of("new $T()", ParameterizedTypeName.get(className("GObjectOperations"), target.typeName()));
        if (target.getTypeFunc() != null)
            return CodeBlock.of("new $T<>($T.class)", className("BoxedOperations"), target.typeName());
        if (target instanceof FieldContainer fc && fc.opaque())
            return CodeBlock.of("new $T<>($T::new, 0)", className("StructOperations"), target.typeName());
        if (target instanceof FieldContainer)
            return CodeBlock.of("new $1T<>($2T::new, $2T.getMemoryLayout().byteSize())", className("StructOperations"), target.typeName());

        throw new UnsupportedOperationException("Unsupported type for native operations: " + type);
    }

    private static ClassName className(String nativeOperationsClass) {
        return ClassName.get(ClassNames.PKG_OPERATIONS, nativeOperationsClass);
    }
}
