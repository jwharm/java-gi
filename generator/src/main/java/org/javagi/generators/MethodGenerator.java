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

import org.javagi.gir.Record;
import org.javagi.javapoet.*;
import org.javagi.configuration.ClassNames;
import org.javagi.gir.*;
import org.javagi.util.Conversions;
import org.javagi.gir.Class;
import org.javagi.util.NativeOperations;

import javax.lang.model.element.Modifier;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.function.Predicate;

import static org.javagi.util.Conversions.*;
import static java.util.Comparator.comparing;

public class MethodGenerator {

    private final Callable func;
    private final VirtualMethod vm;
    private final ReturnValue returnValue;
    private final boolean isConstructor;
    private final MethodSpec.Builder builder;
    private final CallableGenerator generator;

    public MethodGenerator(Callable func) {
        this(func, getName(func));
    }

    public static String getName(Callable func) {
        String name = func.name();
        // Strip "new_" from named constructors
        if (name.startsWith("new_") && func instanceof Constructor c && c.isNamed())
            name = name.substring(4);

        // Strip "new_" from functions that start with "new_for_" etc
        else if ((name.startsWith("new_for_")
                    || name.startsWith("new_with_")
                    || name.startsWith("new_build_")
                    || name.startsWith("new_take")
                    || name.startsWith("new_from_")
                    || name.equals("new_null_terminated")
                    || name.equals("new_full"))
                && func instanceof Function && returnsEnclosingType(func))
            name = name.substring(4);

        return toJavaIdentifier(name);
    }

    private static boolean returnsEnclosingType(Callable func) {
        if (func instanceof Constructor)
            return true;

        if (func.returnValue() instanceof ReturnValue rv
                && rv.anyType() instanceof Type t
                && func.parent().equals(t.lookup()))
            return true;

        if (func.callableAttrs().finishFunc() != null) {
            String cIdentifier = func.callableAttrs().finishFunc();
            if (func.namespace().parent().lookupCIdentifier(cIdentifier) instanceof Callable finishFunc)
                return returnsEnclosingType(finishFunc);
        }

        return false;
    }

    public MethodGenerator(Callable func, String name) {
        this.func = func;
        this.generator = new CallableGenerator(func);
        this.isConstructor = func instanceof Constructor c && !c.isNamed();

        if (isConstructor)
            this.builder = MethodSpec.constructorBuilder();
        else
            this.builder = MethodSpec.methodBuilder(name);

        switch (func) {
            case Method method -> {
                vm = method.invokerFor();
                // When the return value of the invoker is not the same,
                // we choose the one that isn't void.
                if (vm != null && func.returnValue().anyType().isVoid())
                    returnValue = vm.returnValue();
                else
                    returnValue = func.returnValue();
            }
            case VirtualMethod virtualMethod -> {
                vm = virtualMethod;
                returnValue = virtualMethod.returnValue();
            }
            default -> {
                vm = null;
                returnValue = func.returnValue();
            }
        }
    }

    public FieldSpec generateNamedDowncallHandle(Modifier... modifiers) {
        return FieldSpec.builder(MethodHandle.class, func.callableAttrs().cIdentifier(), modifiers)
                .initializer(CodeBlock.builder()
                    .add("$T.downcallHandle($Z$S,$W", ClassNames.INTEROP, func.callableAttrs().cIdentifier())
                    .add(generator.generateFunctionDescriptor())
                    .add(",$W$L)", generator.varargs())
                    .build())
                .build();
    }

    public MethodSpec generate() {
        boolean parentIsGObject = func.parent() instanceof RegisteredType rt && rt.checkIsGObject();

        // Javadoc
        if (func.infoElements().doc() != null) {
            String javadoc = new DocGenerator(func.infoElements().doc()).generate();
            builder.addJavadoc(javadoc);
        }

        // Deprecated annotation
        if (func.callableAttrs().deprecated())
            builder.addAnnotation(Deprecated.class);

        // Modifiers
        generator.generateModifiers(builder, isConstructor);

        // Generic types used by parameters or return value
        int generic = 0;
        if (func instanceof Constructor && func.parent() instanceof RegisteredType rt)
            generic = rt.generic();
        else if (func instanceof Function f && f.static_())
            generic = generator.hasGenericArguments();

        if (!isConstructor) {
            // Type variables
            if (generic > 0) {
                builder.addTypeVariable(ClassNames.GENERIC_T);
                if (generic == 2)
                    builder.addTypeVariable(ClassNames.GENERIC_U);
            }

            // Return type
            if (func.returnsSelf() && func.parent() instanceof RegisteredType rt)
                builder.returns(rt.typeName());
            else if (returnValue.anyType() instanceof Type t && t.typeVariable() instanceof String tv)
                builder.returns(TypeVariableName.get(tv));
            else {
                if (returnValue.anyType() instanceof Type t && t.requiresTypeVariableForInterface())
                    generator.generateTypeVariableForInterface(builder, t);
                var generator = new TypedValueGenerator(returnValue);
                generator.useGenericType(func.parent() instanceof RegisteredType rt && rt.generic() > 0);
                builder.returns(generator.getAnnotatedType(true));
            }
        }

        // Parameters for constructors with generic parameters
        if (!parentIsGObject && generic > 0) {
            // Add a parameter to initialize the native operations for the generic parameter.
            builder.addParameter(ParameterizedTypeName.get(ClassNames.TYPE_REFERENCE, ClassNames.GENERIC_T), "genericTypeT")
                    .addStatement("$1T<T> _operationsT = $1T.createFor(genericTypeT)", ClassNames.NATIVE_OPERATIONS);
            if (generic == 2)
                builder.addParameter(ParameterizedTypeName.get(ClassNames.TYPE_REFERENCE, ClassNames.GENERIC_U), "genericTypeU")
                        .addStatement("$1T<U> _operationsU = $1T.createFor(genericTypeU)", ClassNames.NATIVE_OPERATIONS);
        }

        // Parameters
        generator.generateMethodParameters(builder, true);

        // Exception
        if (func.callableAttrs().throws_())
            builder.addException(ClassNames.GERROR_EXCEPTION);

        // Declare return value
        if (!returnValue.anyType().isVoid())
            builder.addStatement("$T _result",
                    Conversions.getCarrierTypeName(returnValue.anyType(), true));

        // try-block for arena
        if (func.allocatesMemory())
            builder.beginControlFlow("try (var _arena = $T.ofConfined())", Arena.class);

        // When ownership of the instance parameter is transferred away, the
        // instance is consumed. Add a ref() call to prevent this.
        if (func.parameters() != null
                && func.parameters().instanceParameter() != null
                && func.parameters().instanceParameter().transferOwnership() == TransferOwnership.FULL) {
            if (func.parameters().instanceParameter().type().lookup().checkIsGObject())
                builder.addStatement("ref()");
            else
                builder.addStatement("$T.yieldOwnership(this)", ClassNames.MEMORY_CLEANER);
        }

        // Preprocessing
        if (func.parameters() != null)
            func.parameters().parameters().stream()
                    // Array parameters may refer to other parameters for their
                    // length, so they must be processed last.
                    .sorted((comparing(p -> p.anyType() instanceof Array)))
                    .map(PreprocessingGenerator::new)
                    .forEach(p -> p.generate(builder));

        // Allocate GError
        if (func.callableAttrs().throws_())
            builder.addStatement("$T _gerror = _arena.allocate($T.ADDRESS)",
                    MemorySegment.class,
                    ValueLayout.class);

        // Try-catch for function invocation
        builder.beginControlFlow("try");

        // Function invocation
        if (vm != null && vm != func) {
            if (func.parent() instanceof Interface)
                builder.beginControlFlow("if ((($T) this).callParent())",
                        ClassNames.G_TYPE_INSTANCE);
            else
                builder.beginControlFlow("if (callParent())");
            functionPointerInvocation();
            builder.nextControlFlow("else");
            functionNameInvocation();
            builder.endControlFlow();
        } else if (vm != null) {
            functionPointerInvocation();
        } else {
            functionNameInvocation();
        }

        // Wrap function invocation exceptions into runtime AssertionErrors
        builder.nextControlFlow("catch (Throwable _err)")
                .addStatement("throw new AssertionError(_err)")
                .endControlFlow();

        // Throw GErrorException
        if (func.callableAttrs().throws_())
            builder.beginControlFlow("if ($T.isErrorSet(_gerror))",
                            ClassNames.GERROR_EXCEPTION)
                    .addStatement("throw $T.take(_gerror)",
                            ClassNames.GERROR_EXCEPTION)
                    .endControlFlow();

        // Propagate exceptions from callbacks
        builder.addStatement("$T.propagateExceptions()", ClassNames.EXCEPTION_HANDLER);

        // Postprocessing
        if (func.parameters() != null)
            func.parameters().parameters().stream()
                    // Process Array parameters last
                    .sorted((comparing(p -> p.anyType() instanceof Array)))
                    .map(PostprocessingGenerator::new)
                    .forEach(p -> p.generate(builder));

        // Constructors: initialize the instance
        if (isConstructor) {
            var parent = (RegisteredType) func.parent();

            // End try-block for arena
            if (func.allocatesMemory())
                builder.endControlFlow();

            builder.addStatement("this(_result)");

            // Set the generic type operations
            if (!parentIsGObject && generic > 0) {
                builder.addStatement("this._operationsT = _operationsT");
                if (generic == 2)
                    builder.addStatement("this._operationsU = _operationsU");
            }

            // Cache new GObject instance
            if (parent.checkIsGObject())
                builder.addStatement("$T.put(handle(), this)", ClassNames.INSTANCE_CACHE);

            // These constructors return floating references
            else if (parent instanceof Record rec && List.of("GVariant", "GClosure").contains(rec.cType())) {
                builder.addStatement(rec.cType().equals("GVariant") ? "refSink()" : "ref().sink()")
                       .addStatement("$T.takeOwnership(this)", ClassNames.MEMORY_CLEANER)
                       .addStatement("$T.setFreeFunc(this, $S)", ClassNames.MEMORY_CLEANER, rec.attr("free-function"));
            }

            // Add cleaner to struct/union pointer
            else {
                builder.addStatement("$T.takeOwnership(this)", ClassNames.MEMORY_CLEANER);
                new RegisteredTypeGenerator(parent).setFreeFunc(builder, "this", parent.typeName());
            }
        }

        // Marshal return value and handle ownership transfer
        else if (!returnValue.anyType().isVoid()) {
            var generator = new PostprocessingGenerator(returnValue);
            // First check for NULL
            if (generator.checkNull()) {
                builder.beginControlFlow("if (_result == null || _result.equals($T.NULL))",
                                MemorySegment.class)
                        .addStatement("return null")
                        .endControlFlow();
            }

            // If this is an instance method and returns an instance of the
            // surrounding class, check if we can simply "return this".
            if (couldReturnThis()) {
                builder.beginControlFlow("if (handle().equals(_result))")
                        .addStatement("return this")
                        .endControlFlow();
            }

            refReturnedGObject();

            // Marshal "_result" to "_returnValue"
            marshalReturnValue();

            // Generate postprocessing statements
            generator.generate(builder);

            // Return "_returnValue"
            builder.addStatement("return _returnValue");
        }

        else if (func.returnsSelf()) {
            builder.addStatement("return this");
        }

        // End try-block for arena
        if (!isConstructor && func.allocatesMemory())
            builder.endControlFlow();

        return builder.build();
    }

    // Ref GObject when ownership is not transferred
    private void refReturnedGObject() {
        if (returnValue.anyType() instanceof Type type
                && returnValue.transferOwnership() == TransferOwnership.NONE
                // don't call ref() from ref() itself
                && (! "ref".equals(func.name())) && (! "ref_sink".equals(func.name()))) {
            var target = type.lookup();
            if (target != null && target.checkIsGObject()) {
                builder.addStatement("$T.refOnce(_result)", ClassNames.INSTANCE_CACHE);
            }
        }
    }

    // Prepare a statement that marshals the return value to Java
    private void marshalReturnValue() {
        var generator = new TypedValueGenerator(returnValue);
        generator.useGenericType(func.parent() instanceof RegisteredType rt && rt.generic() > 0);
        if (returnValue.anyType() instanceof Type t && t.typeVariable() instanceof String tv) {
            builder.addStatement("$1T _returnValue = ($1T) $2L",
                    TypeVariableName.get(tv), generator.marshalNativeToJava(CodeBlock.of("_result"), false));
        } else {
            builder.addStatement("$T _returnValue = $L",
                    generator.getType(), generator.marshalNativeToJava(CodeBlock.of("_result"), false));
        }

        // Set the generic type operations for a returned generic instance
        if (returnValue.anyType() instanceof Type t && t.generic() > 0 && t.lookup() instanceof Record) {
            if (t.genericActual() instanceof RegisteredType rt)
                builder.addStatement("_returnValue.getGenericType($T.class)", rt.typeName());
            else if (t.typeVariable() instanceof String tv)
                builder.addStatement("_returnValue.setNativeOperations(_operations$L)", tv);
            else if (t.anyTypes().size() == 1)
                builder.addStatement("_returnValue.setNativeOperations($L)",
                        NativeOperations.getNativeOperationsConstructor(t.anyTypes().getFirst()));
            else if (t.anyTypes().size() == 2)
                builder.addStatement("_returnValue.setNativeOperations($L, $L)",
                        NativeOperations.getNativeOperationsConstructor(t.anyTypes().getFirst()),
                        NativeOperations.getNativeOperationsConstructor(t.anyTypes().getLast()));
        }
    }

    // Check if this is an instance method that returns an instance of the
    // surrounding class
    private boolean couldReturnThis() {
        if (func instanceof Method || func instanceof VirtualMethod) {
            var returnType = returnValue.anyType().typeName();
            var thisType = ((RegisteredType) func.parent()).typeName();
            return returnType.equals(thisType);
        }
        return false;
    }

    private void functionNameInvocation() {
        Predicate<Node> predicate = n -> n instanceof Type t && t.isLong();
        if (func.deepMatch(predicate, Callback.class)) {
            builder.beginControlFlow("if ($T.longAsInt())", ClassNames.INTEROP);
            functionNameInvocation(true);
            builder.nextControlFlow("else");
            functionNameInvocation(false);
            builder.endControlFlow();
        } else {
            functionNameInvocation(false);
        }
    }

    private void functionNameInvocation(boolean longAsInt) {
        // Result assignment
        var invoke = CodeBlock.builder();
        var returnType = func.returnValue().anyType();
        if (!returnType.isVoid()) {
            if (!longAsInt && returnType instanceof Type t && t.isLong()) {
                // First cast to long, this is used by the MethodHandle to
                // determine the return type. Then cast to int, because that is
                // returned to the caller.
                invoke.add("_result = (int) (long) ");
            } else {
                invoke.add("_result = ($T) ", getCarrierTypeName(func.returnValue().anyType(), longAsInt));
            }
        }

        // Function invocation
        invoke.add("$T.$L.invokeExact($Z$L)",
                ((RegisteredType) func.parent()).helperClass(),
                func.callableAttrs().cIdentifier(),
                generator.marshalParameters(!longAsInt));

        builder.addStatement(invoke.build());

        // Override result with a default value
        if (!returnValue.equals(func.returnValue())) {
            String value = "null";
            if ("gboolean".equals(returnValue.anyType().name()))
                value = "1";
            builder.addStatement("_result = $L", value);
        }
    }

    private void functionPointerInvocation() {
        Predicate<Node> predicate = n -> n instanceof Type t && t.isLong();
        if (func.deepMatch(predicate, Callback.class)) {
            builder.beginControlFlow("if ($T.longAsInt())", ClassNames.INTEROP);
            functionPointerInvocation(true);
            builder.nextControlFlow("else");
            functionPointerInvocation(false);
            builder.endControlFlow();
        } else {
            functionPointerInvocation(false);
        }
    }

    private void functionPointerInvocation(boolean longAsInt) {
        // Base the generator on func, not on vm, because sometimes the virtual
        // method has different parameter names than the invoker method
        var generator = new CallableGenerator(func);

        // Generate function descriptor
        builder.addStatement(generator.generateFunctionDescriptorDeclaration());

        // Function pointer lookup
        switch (vm.parent()) {
            case Class c ->
                builder.addStatement("$T _func = $T.lookupVirtualMethodParent(handle(),$W$T.getMemoryLayout(),$W$S)",
                        MemorySegment.class, ClassNames.OVERRIDES, c.typeStruct().typeName(), vm.name());
            case Interface i ->
                builder.addStatement("$T _func = $T.lookupVirtualMethodParent(handle(),$W$T.getMemoryLayout(),$W$S,$W$T.getType())",
                        MemorySegment.class, ClassNames.OVERRIDES, i.typeStruct().typeName(), vm.name(), i.typeName());
            default -> throw new IllegalStateException("Virtual Method parent must be a class or an interface");
        }

        // Result assignment
        var invoke = CodeBlock.builder();
        var returnType = returnValue.anyType();
        if (!returnType.isVoid()) {
            if (!longAsInt && returnType instanceof Type t && t.isLong()) {
                // First cast to long, this is used by the MethodHandle to
                // determine the return type. Then cast to int, because that is
                // returned to the caller.
                invoke.add("_result = (int) (long) ");
            } else {
                invoke.add("_result = ($T) ", getCarrierTypeName(returnValue.anyType(), longAsInt));
            }
        }

        // Function pointer invocation
        invoke.add("$T.downcallHandle(_func, _fdesc)$Z.invokeExact($Z$L)",
                        ClassNames.INTEROP, generator.marshalParameters(!longAsInt));

        builder.addStatement(invoke.build());
    }
}
