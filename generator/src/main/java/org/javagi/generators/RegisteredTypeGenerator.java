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

package org.javagi.generators;

import org.javagi.javapoet.*;
import org.javagi.configuration.ClassNames;
import org.javagi.gir.*;
import org.javagi.util.Conversions;
import org.javagi.util.GeneratedAnnotationBuilder;
import org.javagi.gir.Class;
import org.javagi.gir.Record;

import javax.lang.model.element.Modifier;

import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import static java.util.Collections.emptyList;
import static org.javagi.util.CollectionUtils.filter;
import static java.util.function.Predicate.not;
import static org.javagi.util.Conversions.nullable;

public class RegisteredTypeGenerator {

    private final RegisteredType rt;

    public RegisteredTypeGenerator(RegisteredType rt) {
        this.rt = rt;
    }

    protected String name() {
        return Conversions.toJavaSimpleType(rt.name(), rt.namespace());
    }

    protected CodeBlock staticBlock() {
        return CodeBlock.of("$T.javagi$$ensureInitialized();\n",
                rt.namespace().typeName());
    }

    protected boolean hasTypeMethod() {
        String typeFunc = rt.getTypeFunc();
        return typeFunc != null && !"intern".equals(typeFunc);
    }

    protected MethodSpec getTypeMethod() {
        return MethodSpec.methodBuilder("getType")
                .addJavadoc("""
                    Get the GType of the $L class.
                    
                    @return the GType
                    """, name())
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                .returns(nullable(ClassNames.G_TYPE))
                .addStatement("return $T.getType($S)", ClassNames.INTEROP, rt.getTypeFunc())
                .build();
    }

    protected void addFunctions(TypeSpec.Builder builder) {
        for (Function f : filter(rt.children(), Function.class)) {
            if (!f.skip()) {
                builder.addMethod(new MethodGenerator(f).generate());
                if (f.hasBitfieldParameters() || f.hasFilenameParameters())
                    builder.addMethod(new CallableGenerator(f).generateOverload());
            }
        }
    }

    protected void addConstructors(TypeSpec.Builder builder) {
        for (Constructor c : filter(rt.children(), Constructor.class)) {
            if (!c.skip()) {
                builder.addMethod(new MethodGenerator(c).generate());
                if (c.hasBitfieldParameters() || c.hasFilenameParameters())
                    builder.addMethod(new CallableGenerator(c).generateOverload());
            }
        }
    }

    protected void addMethods(TypeSpec.Builder builder) {
        for (Method m : filter(rt.children(), Method.class)) {
            if (!m.skip()) {
                builder.addMethod(new MethodGenerator(m).generate());
                if (m.hasBitfieldParameters() || m.hasFilenameParameters())
                    builder.addMethod(new CallableGenerator(m).generateOverload());
            }
        }
    }

    protected void addVirtualMethods(TypeSpec.Builder builder) {
        for (VirtualMethod vm : filter(rt.children(), VirtualMethod.class))
            if (!vm.skip())
                builder.addMethod(new MethodGenerator(vm).generate());
    }

    protected void addSignals(TypeSpec.Builder builder) {
        for (Signal s : filter(rt.children(), Signal.class)) {
            if (!s.skip()) {
                var generator = new SignalGenerator(s);
                builder.addType(generator.generateFunctionalInterface());
                builder.addMethod(generator.generateConnectMethod());
                if (!generator.emitMethodExists())
                    builder.addMethod(generator.generateEmitMethod());
            }
        }
    }

    protected void addFreeTextCodeblocks(TypeSpec.Builder builder) {
        for (var block : rt.freeTextBlocks())
            builder.addFreeTextBlock(block);
    }

    protected MethodSpec memoryAddressConstructor() {
        MethodSpec.Builder builder = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PUBLIC)
                .addJavadoc("""
                    Create a $L proxy instance for the provided memory address.
                    
                    @param address the memory address of the native object
                    """, name())
                .addParameter(MemorySegment.class, "address");

        if (rt.generic() == 1 && rt.genericExtendsGObject())
            builder.addStatement("this(new $T(), address)",
                    ClassNames.G_OBJECT_OPERATIONS);
        else if (rt.generic() == 1)
            builder.addStatement("this(($T<T>) new $T(), address)",
                    ClassNames.NATIVE_OPERATIONS, ClassNames.POINTER_OPERATIONS);
        else if (rt.generic() == 2)
            builder.addStatement("this(($1T<T>) new $2T(), ($1T<U>) new $2T(), address)",
                    ClassNames.NATIVE_OPERATIONS, ClassNames.POINTER_OPERATIONS);
        else if (rt instanceof Alias
                || rt instanceof Boxed
                || (rt instanceof FieldContainer fc && (fc.opaque() || fc.hasOpaqueStructFields())))
            builder.addStatement("super(address)");
        else
            builder.addStatement("super($T.reinterpret(address, getMemoryLayout().byteSize()))", ClassNames.INTEROP);

        if (rt instanceof Class cls) {
            if (!cls.isInstanceOf("GObject", "Object")) {
                /*
                 * Register a free-function for this class. If the class has a method
                 * named unref(), use that one. If not, the MemoryCleaner will fallback
                 * to g_free().
                 */
                var m = cls.unrefFunc();
                if (m != null)
                    builder.addStatement("$T.setFreeFunc(this, $S)",
                            ClassNames.MEMORY_CLEANER,
                            m.callableAttrs().cIdentifier());
            }
        }
        return builder.build();
    }

    protected FieldSpec operationsTField() {
        return FieldSpec.builder(
                        ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T),
                        "_operationsT",
                        Modifier.PRIVATE, Modifier.FINAL)
                .build();
    }

    protected MethodSpec operationsTMethod() {
        return MethodSpec.methodBuilder("getNativeOperationsT")
                .addModifiers(Modifier.PUBLIC)
                .returns(ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T))
                .addStatement("return _operationsT")
                .build();
    }

    protected FieldSpec operationsUField() {
        return FieldSpec.builder(
                        ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_U),
                        "_operationsU",
                        Modifier.PRIVATE, Modifier.FINAL)
                .build();
    }

    protected MethodSpec operationsUMethod() {
        return MethodSpec.methodBuilder("getNativeOperationsU")
                .addModifiers(Modifier.PUBLIC)
                .returns(ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_U))
                .addStatement("return _operationsU")
                .build();
    }

    protected MethodSpec operationsConstructor() {
        MethodSpec.Builder builder = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PUBLIC);

        builder.addParameter(
                ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T),
                "_operationsT");
        if (rt.generic() == 2)
            builder.addParameter(
                    ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_U),
                    "_operationsU");
        builder.addParameter(MemorySegment.class, "address");

        if (rt instanceof Boxed || (rt instanceof FieldContainer fc && (fc.opaque() || fc.hasOpaqueStructFields())))
            builder.addStatement("super(address)");
        else
            builder.addStatement("super($T.reinterpret(address, getMemoryLayout().byteSize()))", ClassNames.INTEROP);

        builder.addStatement(("this._operationsT = _operationsT"));
        if (rt.generic() == 2)
            builder.addStatement(("this._operationsU = _operationsU"));
        return builder.build();
    }

    protected MethodSpec classOperationsConstructor() {
        MethodSpec.Builder builder = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PUBLIC);

        builder.addParameter(
                ParameterizedTypeName.get(ClassName.get(java.lang.Class.class), ClassNames.GENERIC_T),
                "t");
        if (rt.generic() == 2)
            builder.addParameter(
                    ParameterizedTypeName.get(ClassName.get(java.lang.Class.class), ClassNames.GENERIC_U),
                    "u");
        builder.addParameter(MemorySegment.class, "address");

        if (rt.generic() == 1)
            builder.addStatement("this($T.createFor(t), address)", ClassNames.NATIVE_OPERATIONS);
        else
            builder.addStatement("this($1T.createFor(t), $1T.createFor(u), address)", ClassNames.NATIVE_OPERATIONS);
        return builder.build();
    }

    protected MethodSpec typeReferenceOperationsConstructor() {
        MethodSpec.Builder builder = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PUBLIC);

        builder.addParameter(
                ParameterizedTypeName.get(ClassNames.TYPE_REFERENCE, ClassNames.GENERIC_T),
                "t");
        if (rt.generic() == 2)
            builder.addParameter(
                    ParameterizedTypeName.get(ClassNames.TYPE_REFERENCE, ClassNames.GENERIC_U),
                    "u");
        builder.addParameter(MemorySegment.class, "address");

        if (rt.generic() == 1)
            builder.addStatement("this($T.createFor(t), address)", ClassNames.NATIVE_OPERATIONS);
        else
            builder.addStatement("this($1T.createFor(t), $1T.createFor(u), address)", ClassNames.NATIVE_OPERATIONS);
        return builder.build();
    }

    protected MethodSpec toStringRedirect() {
        String target = rt.toStringTarget();
        return MethodSpec.methodBuilder("toString")
                .addJavadoc("""
                        Returns a string representation of the object.
                        
                        @return a string representation of the object
                        """)
                .addAnnotation(Override.class)
                .addModifiers(Modifier.PUBLIC)
                .returns(String.class)
                .addStatement("return $T.toString($L)", Objects.class, target)
                .build();
    }

    protected TypeSpec implClass() {
        ClassName nested = rt.typeName().nestedClass(rt.name() + "$Impl");
        TypeSpec.Builder spec = TypeSpec.classBuilder(nested)
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC);

        TypeName base = rt.generic() > 0
                ? ParameterizedTypeName.get(rt.typeName(), ClassNames.G_OBJECT)
                : rt.typeName();

        if (rt instanceof Interface i) {
            spec.addJavadoc("The $T type represents a native instance of the $T interface.",
                            nested, rt.typeName())
                    .superclass(getInterfaceSuperclass(i))
                    .addSuperinterface(base)
                    .addStaticBlock(staticBlock());
        }

        if (rt instanceof Class)
            spec.addJavadoc("The $T type represents a native instance of the abstract $T class.",
                            nested, rt.typeName())
                    .superclass(base);

        // Is this class a generic class or does it implement a generic interface?
        boolean isGeneric = rt.generic() > 0;
        if (!isGeneric && rt instanceof Class cls) {
            for (var impl : cls.implements_()) {
                var iface = impl.lookup();
                if (iface.generic() > 0) {
                    isGeneric = true;
                    break;
                }
            }
        }

        if (isGeneric) {
            TypeName genericType = ClassNames.G_OBJECT;
            if (rt instanceof Class cls && cls.genericActual() instanceof RegisteredType actualGeneric)
                genericType = actualGeneric.typeName();
            spec.addMethod(MethodSpec.methodBuilder("getNativeOperationsT")
                    .addModifiers(Modifier.PUBLIC)
                    .returns(ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, genericType))
                    .addStatement("return new $T()", ClassNames.G_OBJECT_OPERATIONS)
                    .build());
        }

        return spec.addMethod(MethodSpec.constructorBuilder()
                        .addJavadoc("""
                            Create a $T instance for the provided memory address.

                            @param address the memory address of the native object
                            """, rt.typeName())
                        .addModifiers(Modifier.PUBLIC)
                        .addParameter(MemorySegment.class, "address")
                        .addStatement("super(address)")
                        .build())
                .build();
    }

    private TypeName getInterfaceSuperclass(Interface i) {
        Class c = i.prerequisiteBaseClass();
        ClassName className = c.typeName();
        if (c.abstract_())
            className = className.nestedClass(c.name() + "$Impl");
        return c.generic() > 0
                ? ParameterizedTypeName.get(className, ClassNames.G_OBJECT)
                : className;
    }

    public boolean hasNativeHandles() {
        if (! listNamedFunctions().isEmpty())
            return true;

        return listFields().stream()
                .anyMatch(f -> new FieldGenerator(f).canGenerateVarHandle());
    }

    public TypeSpec nativeHandlesClass() {
        TypeSpec.Builder builder = TypeSpec.classBuilder(rt.helperClass())
                .addModifiers(Modifier.FINAL);

        if (rt instanceof Interface)
            builder.addAnnotation(GeneratedAnnotationBuilder.generate());
        else
            builder.addModifiers(Modifier.PRIVATE, Modifier.STATIC);

        for (Callable c : listNamedFunctions()) {
            var gen = new MethodGenerator(c);
            var spec = gen.generateNamedDowncallHandle(Modifier.STATIC, Modifier.FINAL);
            builder.addField(spec);
        }

        if (rt instanceof StandardLayoutType) {
            for (Field f : listFields()) {
                var gen = new FieldGenerator(f);
                if (gen.canGenerateVarHandle()) {
                    var spec = gen.generateVarHandle(Modifier.STATIC, Modifier.FINAL);
                    builder.addField(spec);
                }
            }
        }

        return builder.build();
    }

    private List<Callable> listNamedFunctions() {
        return rt.children().stream()
                .filter(c -> c instanceof Constructor || c instanceof Function || c instanceof Method)
                .map(Callable.class::cast)
                .filter(not(Callable::skip))
                .toList();
    }

    private List<Field> listFields() {
        List<Field> fields = new ArrayList<>();
        if (rt instanceof Record r) {
            fields.addAll(r.unions().stream()
                    .map(u -> new RegisteredTypeGenerator(u).listFields())
                    .flatMap(Collection::stream)
                    .toList());
        }

        fields.addAll(switch (rt) {
            case Class c -> c.fields();
            case Interface i -> i.fields();
            case FieldContainer fc -> fc.fields();
            default -> emptyList();
        });

        return fields;
    }

    public void setFreeFunc(MethodSpec.Builder builder,
                            String identifier,
                            TypeName className) {

        if (List.of("GTypeInstance", "GTypeClass", "GTypeInterface").contains(rt.cType()))
            return;

        if (rt instanceof Record rec && rec.foreign())
            return;

        // Class with unref method
        if (rt instanceof Class cls) {
            var unrefFunc = cls.unrefFunc();
            if (unrefFunc != null) {
                builder.addStatement("$T.setFreeFunc($L, $S)",
                        ClassNames.MEMORY_CLEANER,
                        identifier,
                        unrefFunc.callableAttrs().cIdentifier());
            }
            return;
        }

        // Record/union with free function
        if (rt instanceof StandardLayoutType slt) {
            // (Possibly) boxed types, no free-func
            if (slt.getTypeFunc() != null && slt.freeFunction() == null) {
                if (className == null)
                    builder.addStatement("$T _type = getType()", ClassNames.G_TYPE);
                else
                    builder.addStatement("$T _type = $T.getType()", ClassNames.G_TYPE, className);

                builder.beginControlFlow("if ($T.isBoxed(_type))", ClassNames.BOXED_UTIL)
                       .addStatement("$T.setBoxedType($L, _type)", ClassNames.MEMORY_CLEANER, identifier)
                       .endControlFlow();
            }

            // Record or union with free-function
            var freeFunc = slt.freeFunction();
            if (freeFunc != null) {
                builder.addStatement("$T.setFreeFunc($L, $S)",
                        ClassNames.MEMORY_CLEANER,
                        identifier,
                        freeFunc.callableAttrs().cIdentifier());
            }
        }
    }
}
