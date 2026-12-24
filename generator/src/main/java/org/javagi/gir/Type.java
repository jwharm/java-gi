/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2026 the Java-GI developers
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

package org.javagi.gir;

import org.javagi.configuration.ClassNames;
import org.javagi.javapoet.ArrayTypeName;
import org.javagi.javapoet.ParameterizedTypeName;
import org.javagi.javapoet.TypeName;
import org.javagi.javapoet.TypeVariableName;

import static org.javagi.javapoet.TypeName.*;
import static org.javagi.util.CollectionUtils.*;
import static org.javagi.util.Conversions.*;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Type extends GirElement implements AnyType, TypeReference {

    public Type(Map<String, String> attributes, List<Node> children) {
        super(attributes, children);
    }

    @Override
    public String name() {
        String name = attr("name");
        return "GType".equals(name) ? "GLib.Type" : name;
    }

    public boolean introspectable() {
        return attrBool("introspectable", true);
    }

    public InfoElements infoElements() {
        return super.infoElements();
    }

    public List<AnyType> anyTypes() {
        return filter(children(), AnyType.class);
    }

    @Override
    public int generic() {
        if (!anyTypes().isEmpty())
            return anyTypes().size();

        if (typeVariable() != null || genericActual() != null)
            return 1;

        if (lookup() instanceof RegisteredType rt)
            return rt.generic();

        return 0;
    }

    public String typeVariable() {
        return attr("java-gi-type-variable");
    }

    public RegisteredType genericActual() {
        String actualGenericName = attr("java-gi-generic-actual");
        if (actualGenericName == null)
            return null;
        return TypeReference.lookup(namespace(), actualGenericName);
    }

    @Override
    public TypeName typeName() {
        if (!anyTypes().isEmpty() || genericActual() != null)
            return genericTypeName();

        if (typeVariable() instanceof String tv)
            return TypeVariableName.get(tv);

        return rawTypeName();
    }

    public TypeName rawTypeName() {
        String javaBaseType = toJavaBaseType(name());
        return switch(javaBaseType) {
            case "void" -> TypeName.VOID;
            case "boolean", "byte", "char", "double", "float",
                 "int", "long", "short" -> primitiveTypeName(javaBaseType);
            case "String" -> TypeName.get(String.class);
            case "org.javagi.base.Filename" -> ClassNames.FILENAME;
            case "java.lang.foreign.MemorySegment" -> TypeName.get(MemorySegment.class);
            default -> TypeReference.super.typeName();
        };
    }

    private TypeName genericTypeName() {
        var target = lookup();
        var rawType = toJavaQualifiedType(target.name(), target.namespace());

        // Metadata specifies the generic type
        if (genericActual() instanceof RegisteredType actual) {
            // The <M> TypeVariable is defined as <M extends GObject & {InterfaceName}>
            if (actual instanceof Interface)
                return ParameterizedTypeName.get(rawType, TypeVariableName.get("M"));
            else
                return ParameterizedTypeName.get(rawType, actual.typeName());
        }

        var elements = new TypeName[anyTypes().size()];
        int i = 0;
        for (var anyType : anyTypes()) {
            if (anyType instanceof Type t) {
                if (t.lookup() instanceof Interface)
                    // Use <M> TypeVariable
                    elements[i++] = TypeVariableName.get("M");
                else
                    elements[i++] = t.typeName().box();
            } else if (anyType instanceof Array a && "GLib.ByteArray".equals(a.name())) {
                // A list of GByteArray is a List<byte[]>
                TypeName byteArray = ArrayTypeName.of(byte.class);
                return ParameterizedTypeName.get(rawType, byteArray);
            } else {
                // Fallback to pointer for any other list of arrays
                TypeName pointer = TypeName.get(MemorySegment.class);
                return ParameterizedTypeName.get(rawType, pointer);
            }
        }
        return ParameterizedTypeName.get(rawType, elements);
    }

    public int genericTypeVariables() {
        if (typeVariable() != null)
            return 1;

        int i = 0;
        for (var anyType : anyTypes()) {
            if (anyType instanceof Type t && t.typeVariable() != null)
                i++;
        }
        return i;
    }

    public boolean requiresTypeVariableForInterface() {
        if (genericActual() instanceof Interface)
            return true;
        for (AnyType anyType : anyTypes()) {
            if (anyType instanceof Type elemType && elemType.lookup() instanceof Interface)
                return true;
        }
        return false;
    }

    @Override
    public TypeName nullableAnnotatedTypeName() {
        return nullable(typeName());
    }

    public boolean isPrimitive() {
        String type = toJavaBaseType(name());
        return List.of("boolean", "byte", "char", "double", "float", "int", "long", "short")
                .contains(type);
    }

    public boolean isString() {
        String type = toJavaBaseType(name());
        return "String".equals(type);
    }

    @Override
    public boolean isFilename() {
        String type = toJavaBaseType(name());
        return "org.javagi.base.Filename".equals(type);
    }

    public boolean isMemorySegment() {
        String type;
        if (name() instanceof String name)
            type = toJavaBaseType(name);
        else
            type = toJavaBaseType(cType());
        return "java.lang.foreign.MemorySegment".equals(type);
    }

    public boolean isBoolean() {
        return "gboolean".equals(name());
    }

    public boolean isLong() {
        return name() != null && List.of("glong", "gulong", "long", "unsigned long").contains(name());
    }

    public boolean isPointer() {
        String cType = cType();
        return cType != null
                && (cType.endsWith("*") || cType.endsWith("gpointer") || cType.endsWith("gconstpointer"));
    }

    public boolean isProxy() {
        if (cType() != null && cType().endsWith("**")) // A pointer to a proxy is not a proxy
            return false;

        return switch(lookup()) {
            case Alias a -> a.isProxy();
            case Record r when r.checkIsGString() -> false; // GString (Java String) is not a proxy
            case Class _, Interface _, Record _, Union _ -> true;
            case null, default -> false;
        };
    }

    public boolean checkIsGObject() {
        RegisteredType target = lookup();
        return target != null && target.checkIsGObject();
    }

    public boolean isActuallyAnArray() {
        return cType() != null && cType().endsWith("**")
                && (! (parent() instanceof Parameter p && p.isOutParameter()));
    }

    /**
     * Sometimes a type is not annotated as out-parameter or array, but the
     * `c:type` attribute is a reference, like `int*'. In that case we
     * shouldn't try to guess what it is, but fallback to a raw MemorySegment
     * parameter so the user can decide what to do with it.
     *
     * @return true iff this is NOT annotated as an out parameter or array, but
     *         it is a reference (pointer), and it is a primitive type, a
     *         typedef (alias) for a primitive type, or an enum (i.e. an int).
     */
    public boolean isUnannotatedReference() {
        boolean isOutParameter = parent() instanceof Parameter p && p.isOutParameter();
        if (isPointer() && !isOutParameter && !isActuallyAnArray()) {
            if (isPrimitive())
                return true;

            var target = lookup();
            return target instanceof EnumType || (target instanceof Alias a && a.isValueWrapper());
        }

        return false;
    }

    public int allocatedSize(boolean longAsInt) {
        if (lookup() instanceof Alias alias)
            return alias.anyType().allocatedSize(longAsInt);

        var typeName = typeName();
        if (List.of(BYTE, CHAR).contains(typeName))
            return 1;
        if (SHORT.equals(typeName))
            return 2;
        if (List.of(BOOLEAN, INT, FLOAT).contains(typeName))
            return 4;
        if (lookup() instanceof EnumType)
            return 4;
        if (isLong() && longAsInt)
            return 4;
        else
            return 8;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;

        if (o == null || getClass() != o.getClass())
            return false;

        Type that = (Type) o;

        // Booleans can have different c types (such as "bool" and "_Bool")
        if (this.isBoolean() && that.isBoolean())
            return true;

        if (this.cType() != null && that.cType() != null)
            return this.cType().equals(that.cType());
        else
            return super.equals(o);
    }

    @Override
    public int hashCode() {
        if (isBoolean())
            return Objects.hash(name());
        if (cType() != null)
            return Objects.hash(cType());
        else
            return super.hashCode();
    }
}
