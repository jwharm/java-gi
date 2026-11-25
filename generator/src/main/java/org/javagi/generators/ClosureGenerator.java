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
import org.javagi.util.GeneratedAnnotationBuilder;
import org.javagi.gir.*;

import javax.lang.model.element.Modifier;

import java.lang.foreign.Arena;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Objects;

import static org.javagi.util.Conversions.*;
import static java.util.Comparator.comparing;

public class ClosureGenerator {

    private final Callable closure;
    private final CallableGenerator generator;
    private final ReturnValue returnValue;

    public ClosureGenerator(Callable closure) {
        this.closure = closure;
        this.generator = new CallableGenerator(closure);
        this.returnValue = closure.returnValue();
    }

    TypeSpec generateFunctionalInterface() {
        String name = getName();
        TypeSpec.Builder builder = TypeSpec.interfaceBuilder(name)
                .addSuperinterface(ClassNames.FUNCTION_POINTER)
                .addJavadoc("""
                        Functional interface declaration of the {@code $1L} callback.
                        <p>
                        @see $1L#run
                        """, name)
                .addAnnotation(FunctionalInterface.class)
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                .addMethod(generateRunMethod())
                .addMethod(generateToCallbackMethod(name))
                .addMethod(generateUpcallMethod(name, "upcall", "run", false));

        if (closure.hasLong())
            builder.addMethod(generateUpcallMethod(name, "upcall_w64", "run", true));

        if (closure instanceof Callback cb) {
            if (cb.generic() > 0)
                builder.addTypeVariable(ClassNames.GENERIC_T);
            if (cb.generic() == 2)
                builder.addTypeVariable(ClassNames.GENERIC_U);
        }

        if (closure.deprecated())
            builder.addAnnotation(Deprecated.class);

        if (closure instanceof Callback cb && cb.parent() instanceof Namespace)
            builder.addAnnotation(GeneratedAnnotationBuilder.generate());

        return builder.build();
    }

    private String getName() {
        String name = closure.name();
        if ((closure instanceof Callback cb && cb.parent() instanceof Field)
            || (closure instanceof Signal))
            name += "Callback";
        return toJavaSimpleType(name, closure.namespace());
    }

    MethodSpec generateRunMethod() {
        var returnValueGenerator = new TypedValueGenerator(returnValue);
        returnValueGenerator.useGenericType(closure instanceof Callback cb && cb.generic() > 0);

        MethodSpec.Builder run = MethodSpec.methodBuilder("run")
                .addModifiers(Modifier.PUBLIC, Modifier.ABSTRACT)
                .returns(returnValueGenerator.getType());

        if (closure.deprecated())
            run.addAnnotation(Deprecated.class);
        if (closure.infoElements().doc() != null)
            run.addJavadoc(new DocGenerator(closure.infoElements().doc()).generate());
        if (closure.throws_())
            run.addException(ClassNames.GERROR_EXCEPTION);

        generator.generateMethodParameters(run, true);
        return run.build();
    }

    MethodSpec generateUpcallMethod(String methodName, String name, String methodToInvoke, boolean longAsInt) {
        MethodSpec.Builder upcall = MethodSpec.methodBuilder(name);

        // Type variable <M extends GObject & {Interface}>
        if (returnValue.anyType() instanceof Type t && t.requiresTypeVariableForInterface())
            generator.generateTypeVariableForInterface(upcall, t);

        // Method return type
        boolean returnsVoid = returnValue.anyType().isVoid();
        if (returnsVoid)
            upcall.returns(TypeName.VOID);
        else if (returnValue.anyType() instanceof Type t && t.typeVariable() instanceof String tv)
            upcall.returns(TypeVariableName.get(tv));
        else
            upcall.returns(getCarrierTypeName(returnValue.anyType(), longAsInt));

        // Javadoc
        if (methodToInvoke.equals("run"))
            upcall.addJavadoc("""
                    The {@code upcall} method is called from native code. The parameters
                    are marshaled and {@link #run} is executed.
                    """);

        // Visibility
        if (methodToInvoke.equals("run"))
            upcall.addModifiers(Modifier.PUBLIC, Modifier.DEFAULT);
        else
            upcall.addModifiers(Modifier.PRIVATE);

        // Generic type
        if (closure instanceof Callback cb && cb.generic() > 0) {
            TypeName operationsT = ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T);
            upcall.addParameter(operationsT, "_operationsT");
            if (cb.generic() == 2) {
                TypeName operationsU = ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_U);
                upcall.addParameter(operationsU, "_operationsU");
            }
        }

        // Add source parameter to signal callback method
        if (closure instanceof Signal signal) {
            String paramName = "source" + toCamelCase(signal.parent().name(), true);
            upcall.addParameter(TypeName.get(MemorySegment.class), paramName);
        }

        // Add parameters (native carrier types)
        if (closure.parameters() != null) {
            for (Parameter p : closure.parameters().parameters()) {
                var generator = new TypedValueGenerator(p);
                upcall.addParameter(getCarrierTypeName(p.anyType(), longAsInt), generator.getName());
            }
        }

        // GError** parameter
        if (closure.throws_())
            upcall.addParameter(MemorySegment.class, "_gerrorPointer");

        // Try-catch block for uncaught exceptions
        upcall.beginControlFlow("try");

        // Null-check the Method field
        if (methodToInvoke.endsWith("invoke"))
            upcall.addStatement("$T.requireNonNull($L, $S)", Objects.class, methodName, "No method override");

        /*
         * In the upcall method, memory allocations are only necessary for
         * memory segments that are returned back to the caller. Therefore,
         * we cannot use a confined arena, but have to fall back to the "auto"
         * arena and let the GC close it.
         */
        if (closure.allocatesMemory())
            upcall.addStatement("$1T _arena = $1T.ofAuto()", Arena.class);

        // Parameter preprocessing
        if (closure.parameters() != null)
            closure.parameters().parameters().stream()
                    // Array parameters may refer to other parameters for their
                    // length, so they must be processed last.
                    .sorted(comparing(p -> p.anyType() instanceof Array))
                    .map(PreprocessingGenerator::new)
                    .forEach(p -> p.generateUpcall(upcall, longAsInt));

        // Try-block for GErrorExceptions
        if (closure.throws_())
            upcall.beginControlFlow("try");

        // Callback invocation
        CodeBlock.Builder invoke = CodeBlock.builder();
        if (!returnsVoid) {
            invoke.add("var _result = ");
            if (methodToInvoke.endsWith("invoke")) {
                var returnValueGenerator = new TypedValueGenerator(returnValue);
                returnValueGenerator.useGenericType(closure instanceof Callback cb && cb.generic() > 0);
                invoke.add("($T) ", returnValueGenerator.getType());
            }
        }
        invoke.add(methodToInvoke)
              .add("(")
              .add(marshalParameters(upcall, methodToInvoke, longAsInt))
              .add(")");
        upcall.addStatement(invoke.build());

        // Parameter postprocessing
        if (closure.parameters() != null)
            for (var p : closure.parameters().parameters())
                new PostprocessingGenerator(p).generateUpcall(upcall, longAsInt);

        // Null-check the return value
        if ((!returnsVoid)
                && getCarrierTypeName(returnValue.anyType(), longAsInt).equals(TypeName.get(MemorySegment.class))
                && (!returnValue.notNull()))
            upcall.beginControlFlow("if (_result == null)")
                  .addStatement("return $T.NULL", MemorySegment.class)
                  .endControlFlow();

        // Ref returned GObjects when ownership is transferred to the caller
        if (returnValue.anyType() instanceof Type t && t.checkIsGObject()
                && returnValue.transferOwnership() != TransferOwnership.NONE)
            upcall.beginControlFlow("if (_result instanceof $T _gobject)", ClassNames.G_OBJECT)
                  .addStatement("_gobject.ref()")
                  .endControlFlow();

        // Marshal return value
        if (!returnsVoid)
            upcall.addStatement("return $L",
                    new TypedValueGenerator(returnValue).marshalJavaToNative(CodeBlock.of("_result")));

        // Catch exceptions and set the GError** value
        if (closure.throws_()) {
            if (methodToInvoke.endsWith("invoke")) {
                upcall.nextControlFlow("catch ($T _ite)", InvocationTargetException.class)
                      .beginControlFlow("if (_ite.getCause() instanceof $T _ge)", ClassNames.GERROR_EXCEPTION);
            } else {
                upcall.nextControlFlow("catch ($T _ge)", ClassNames.GERROR_EXCEPTION);
            }
            upcall.addStatement("_gerrorPointer.set($T.ADDRESS, 0, _ge.toGErrorUnowned().handle())", ValueLayout.class);
            if (!returnsVoid)
                returnNull(upcall);
            if (methodToInvoke.endsWith("invoke")) {
                upcall.nextControlFlow("else")
                      .addStatement("throw _ite")
                      .endControlFlow();
            }
            upcall.endControlFlow();
        }

        // Catch exceptions from reflection calls
        if (methodToInvoke.endsWith("invoke")) {
            upcall.nextControlFlow("catch ($T _ite)",
                    InvocationTargetException.class);
            upcall.addStatement("$T.handleException(_ite, $S)", ClassNames.EXCEPTION_HANDLER, methodName);
            if (!returnsVoid)
                returnNull(upcall);
        }

        // Catch other exceptions
        upcall.nextControlFlow("catch ($T _t)", Throwable.class);
        upcall.addStatement("$T.handleException(_t, $S)", ClassNames.EXCEPTION_HANDLER, methodName);
        if (!returnsVoid)
            returnNull(upcall);
        upcall.endControlFlow();

        return upcall.build();
    }

    private boolean isHiddenParameter(Parameter p) {
        return p.isUserDataParameter()
                || p.isDestroyNotifyParameter()
                || p.isArrayLengthParameter();
    }

    private CodeBlock marshalParameters(MethodSpec.Builder upcallBuilder, String methodToInvoke, boolean longAsInt) {
        CodeBlock.Builder stmt = CodeBlock.builder();

        if (closure.parameters() == null)
            return stmt.build();

        List<Parameter> parameters = closure.parameters().parameters();
        boolean first = true;

        // Determine the index of the last (non-hidden) parameter
        int last = parameters.size() - 1;
        while (last > 0 && isHiddenParameter(parameters.get(last)))
            last--;

        // Generate the parameters
        for (int i = 0; i <= last; i++) {
            Parameter p = parameters.get(i);

            if (isHiddenParameter(p))
                continue;

            if (p.anyType() instanceof Type t && t.requiresTypeVariableForInterface())
                generator.generateTypeVariableForInterface(upcallBuilder, t);

            if (first)
                first = false;
            else
                stmt.add(",$W");

            if (p.anyType() instanceof Type t && t.isUnannotatedReference()) {
                stmt.add(toJavaIdentifier(p.name()));
                continue;
            }

            if (p.anyType() instanceof Type t
                    && t.isPointer()
                    && t.lookup() instanceof Alias a
                    && a.isValueWrapper()) {
                stmt.add("_$LAlias", toJavaIdentifier(p.name()));
                continue;
            }

            if (p.isOutParameter()) {
                stmt.add("_$LOut", toJavaIdentifier(p.name()));
                continue;
            }

            if (p.anyType() instanceof Type t && t.generic() > 0 && t.lookup() instanceof Record) {
                stmt.add("_$LGeneric", toJavaIdentifier(p.name()));
                continue;
            }

            // For GInstanceInitFunc, retrieve the instance that is currently under construction
            if (closure instanceof Callback cb && "GInstanceInitFunc".equals(cb.cType()) && "instance".equals(p.name())) {
                stmt.add("$T.getForInstanceInit(instance, gClass)", ClassNames.INSTANCE_CACHE);
                continue;
            }

            if (p.anyType() instanceof Type t) {
                if (t.typeVariable() instanceof String tv) {
                    stmt.add("_operations$L.read($L)", tv, toJavaIdentifier(p.name()));
                    continue;
                } else if (t.requiresTypeVariableForInterface())
                    generator.generateTypeVariableForInterface(upcallBuilder, t);
            }

            // Invoking a method using reflection calls Method.invoke() which is
            // variadic. If the last parameter is an array, that will trigger a
            // compiler warning, because it is unsure if the array should be
            // treated as varargs or not.
            if (i == last && methodToInvoke.endsWith("invoke"))
                if (p.anyType() instanceof Array || (p.anyType() instanceof Type t && t.isActuallyAnArray()))
                    stmt.add("($T) ", Object.class);

            // This is unsupported; it generates a "null". Suppress the warning
            // when it's the trailing parameter.
            if (i == last && p.varargs())
                stmt.add("($T) ", Object.class);

            // Cast long parameters on linux/macos to int in Java
            if (p.anyType() instanceof Type t && t.isLong() && !longAsInt)
                stmt.add("(int) ");

            stmt.add(new TypedValueGenerator(p)
                    .marshalNativeToJava(CodeBlock.of(toJavaIdentifier(p.name())), true));
        }
        return stmt.build();
    }

    private void returnNull(MethodSpec.Builder upcall) {
        if (returnValue.anyType() instanceof Type type) {
            var target = type.lookup();
            if ((type.isPrimitive()
                        || target instanceof EnumType
                        || (target instanceof Alias a && a.isValueWrapper()))
                    && (!type.isPointer())) {
                upcall.addStatement("return 0");
                return;
            }
        }
        upcall.addStatement("return $T.NULL", MemorySegment.class);
    }

    MethodSpec generateToCallbackMethod(String className) {
        var spec = MethodSpec.methodBuilder("toCallback")
                .addJavadoc("""
                        Creates a native function pointer to the {@link #upcall} method.
                        
                        @param arena the arena in which the function pointer is allocated
                        @return the native function pointer
                        """)
                .addModifiers(Modifier.PUBLIC, Modifier.DEFAULT);

        // Add class parameters for generic types (if any)
        if (closure instanceof Callback cb && cb.generic() > 0) {
            TypeName operationsT = ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T);
            spec.addParameter(operationsT, "_operationsT");
            if (cb.generic() == 2) {
                TypeName operationsU = ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_U);
                spec.addParameter(operationsU, "_operationsU");
            }
        }

        spec.addParameter(Arena.class, "arena")
                .returns(MemorySegment.class)
                .addStatement(generator.generateFunctionDescriptorDeclaration())
                .addStatement(generator.generateMethodTypeDeclaration());
        if (closure.hasLong())
            spec.addStatement("$1T _handle = $2T.upcallHandle($3T.lookup(), $4L.class, $2T.longAsInt() ? $5S : $6S, _mtype)",
                    MethodHandle.class, ClassNames.INTEROP, MethodHandles.class, className, "upcall_w64", "upcall");
        else
            spec.addStatement("$T _handle = $T.upcallHandle($T.lookup(), $L.class, $S, _mtype)",
                    MethodHandle.class, ClassNames.INTEROP, MethodHandles.class, className, "upcall");
        spec.addStatement("_handle = _handle.bindTo(this)");

        // Bind parameters for generic type operations (if any)
        if (closure instanceof Callback cb) {
            if (cb.generic() > 0)
                spec.addStatement("_handle = _handle.bindTo(_operationsT)");
            if (cb.generic() == 2)
                spec.addStatement("_handle = _handle.bindTo(_operationsU)");
        }

        return spec.addStatement("return $T.nativeLinker().upcallStub(_handle, _fdesc, arena)",
                        Linker.class)
                .build();
    }
}
