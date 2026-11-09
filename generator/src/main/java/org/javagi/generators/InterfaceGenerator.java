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

import org.javagi.javapoet.MethodSpec;
import org.javagi.javapoet.ParameterizedTypeName;
import org.javagi.javapoet.TypeSpec;
import org.javagi.configuration.ClassNames;
import org.javagi.gir.Interface;
import org.javagi.gir.Record;
import org.javagi.util.GeneratedAnnotationBuilder;

import javax.lang.model.element.Modifier;

public class InterfaceGenerator extends RegisteredTypeGenerator {

    private final Interface inf;

    public InterfaceGenerator(Interface inf) {
        super(inf);
        this.inf = inf;
    }

    public TypeSpec generate() {
        TypeSpec.Builder builder = TypeSpec.interfaceBuilder(inf.typeName());
        builder.addAnnotation(GeneratedAnnotationBuilder.generate());

        if (inf.infoElements().doc() != null)
            builder.addJavadoc(
                    new DocGenerator(inf.infoElements().doc()).generate());
        if (inf.infoAttrs().deprecated())
            builder.addAnnotation(Deprecated.class);

        builder.addModifiers(Modifier.PUBLIC)
                .addSuperinterface(ClassNames.PROXY)
                .addType(implClass());

        // Add "extends" clause for all prerequisite interfaces.
        // For generic interfaces, add "<GObject>" generic type.
        for (var prereq : inf.prerequisites())
            if (prereq.lookup() instanceof Interface iface)
                builder.addSuperinterface(iface.generic() > 0
                        ? ParameterizedTypeName.get(iface.typeName(), ClassNames.GENERIC_T_GOBJECT)
                        : iface.typeName());

        if (inf.listInterface())
            builder.addSuperinterface(
                    ParameterizedTypeName.get(ClassNames.LIST_MODEL_JAVA_LIST, ClassNames.GENERIC_T_GOBJECT));

        if (inf.generic() > 0) {
            builder.addTypeVariable(ClassNames.GENERIC_T_GOBJECT);
            builder.addMethod(MethodSpec.methodBuilder("getNativeOperationsT")
                    .addModifiers(Modifier.PUBLIC, Modifier.ABSTRACT)
                    .returns(ParameterizedTypeName.get(ClassNames.NATIVE_OPERATIONS, ClassNames.GENERIC_T))
                    .build());
        }

        if (hasTypeMethod())
            builder.addMethod(getTypeMethod());

        addConstructors(builder);
        addFunctions(builder);
        addMethods(builder);
        addVirtualMethods(builder);
        addSignals(builder);
        addFreeTextCodeblocks(builder);

        if (inf.toStringTarget() != null)
            builder.addMethod(toStringRedirect());

        Record typeStruct = inf.typeStruct();
        if (typeStruct != null)
            builder.addType(new RecordGenerator(typeStruct).generate());

        if (inf.hasProperties())
            builder.addType(new BuilderGenerator(inf)
                                    .generateBuilderInterface());

        return builder.build();
    }
}
