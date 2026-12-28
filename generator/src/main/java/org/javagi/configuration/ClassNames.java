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

package org.javagi.configuration;

import org.javagi.javapoet.ClassName;
import org.javagi.javapoet.TypeVariableName;

import static org.javagi.javapoet.ClassName.get;

public final class ClassNames {
    public static final String PKG_BASE                = "org.javagi.base";
    public static final String PKG_INTEROP             = "org.javagi.interop";
    public static final String PKG_OPERATIONS          = "org.javagi.operations";
    public static final String PKG_GIO                 = "org.javagi.gio";
    public static final String PKG_GLIB                = "org.javagi.glib";
    public static final String PKG_GOBJECT             = "org.javagi.gobject";
    public static final String PKG_GOBJECT_ANNOTATIONS = "org.javagi.gobject.annotations";
    public static final String PKG_GOBJECT_TYPES       = "org.javagi.gobject.types";
    public static final String PKG_GTK_TYPES           = "org.javagi.gtk.types";

    public static final ClassName ALIAS = get(PKG_BASE, "Alias");
    public static final ClassName ENUMERATION = get(PKG_BASE, "Enumeration");
    public static final ClassName EXCEPTION_HANDLER = get(PKG_BASE, "ExceptionHandler");
    public static final ClassName FILENAME = get(PKG_BASE, "Filename");
    public static final ClassName FLOATING = get(PKG_BASE, "Floating");
    public static final ClassName FUNCTION_POINTER = get(PKG_BASE, "FunctionPointer");
    public static final ClassName GENERIC_BI_TYPE = get(PKG_BASE, "GenericBiType");
    public static final ClassName GENERIC_TYPE = get(PKG_BASE, "GenericType");
    public static final ClassName GERROR_EXCEPTION = get(PKG_BASE, "GErrorException");
    public static final ClassName OUT = get(PKG_BASE, "Out");
    public static final ClassName PROXY = get(PKG_BASE, "Proxy");
    public static final ClassName PROXY_INSTANCE = get(PKG_BASE, "ProxyInstance");
    public static final ClassName TRANSFER_OWNERSHIP = get(PKG_BASE, "TransferOwnership");

    public static final ClassName ARENAS = get(PKG_INTEROP, "Arenas");
    public static final ClassName ARENA_CLOSE_ACTION = get(PKG_INTEROP, "ArenaCloseAction");
    public static final ClassName MEMORY_CLEANER = get(PKG_INTEROP, "MemoryCleaner");
    public static final ClassName INTEROP = get(PKG_INTEROP, "Interop");
    public static final ClassName PLATFORM = get(PKG_INTEROP, "Platform");
    public static final ClassName VARIANTS = get(PKG_INTEROP, "Variants");

    public static final ClassName NATIVE_OPERATIONS = get(PKG_OPERATIONS, "NativeOperations");
    public static final ClassName G_OBJECT_OPERATIONS = get(PKG_OPERATIONS, "GObjectOperations");

    public final static ClassName G_BYTE_ARRAY = get(PKG_GLIB, "ByteArray");
    public final static ClassName G_HASH_TABLE = get(PKG_GLIB, "HashTable");
    public final static ClassName G_LIST = get(PKG_GLIB, "List");
    public final static ClassName G_PTR_ARRAY = get(PKG_GLIB, "PtrArray");
    public final static ClassName G_SLIST = get(PKG_GLIB, "SList");

    public static final ClassName AUTO_CLOSEABLE = get(PKG_GIO, "AutoCloseable");
    public static final ClassName LIST_MODEL_JAVA_LIST = get(PKG_GIO, "ListModelJavaList");
    public static final ClassName LIST_MODEL_JAVA_LIST_MUTABLE = get(PKG_GIO, "ListModelJavaListMutable");
    public static final ClassName LIST_MODEL_JAVA_LIST_SPLICEABLE = get(PKG_GIO, "ListModelJavaListSpliceable");

    public static final ClassName BINDING_BUILDER = get(PKG_GOBJECT, "BindingBuilder");
    public static final ClassName BOXED_UTIL = get(PKG_GOBJECT, "BoxedUtil");
    public static final ClassName BUILDER = get(PKG_GOBJECT, "Builder");
    public static final ClassName BUILDER_INTERFACE = get(PKG_GOBJECT, "BuilderInterface");
    public static final ClassName INSTANCE_CACHE = get(PKG_GOBJECT, "InstanceCache");
    public static final ClassName JAVA_CLOSURE = get(PKG_GOBJECT, "JavaClosure");
    public static final ClassName SIGNAL_CONNECTION = get(PKG_GOBJECT, "SignalConnection");
    public static final ClassName VALUE_UTIL = get(PKG_GOBJECT, "ValueUtil");

    public static final ClassName FLAGS_ANNOTATION = get(PKG_GOBJECT_ANNOTATIONS, "Flags");

    public static final ClassName OVERRIDES = get(PKG_GOBJECT_TYPES, "Overrides");
    public static final ClassName PROPERTIES = get(PKG_GOBJECT_TYPES, "Properties");
    public static final ClassName SIGNALS = get(PKG_GOBJECT_TYPES, "Signals");
    public static final ClassName TYPE_CACHE = get(PKG_GOBJECT_TYPES, "TypeCache");
    public static final ClassName TYPES = get(PKG_GOBJECT_TYPES, "Types");

    public static final ClassName TEMPLATE_TYPES = get(PKG_GTK_TYPES, "TemplateTypes");

    // Some frequently used class names
    public final static ClassName G_ERROR = get("org.gnome.glib", "GError");
    public final static ClassName G_LIB = get("org.gnome.glib", "GLib");
    public final static ClassName G_SOURCE_ONCE_FUNC = get("org.gnome.glib", "SourceOnceFunc");
    public final static ClassName G_TYPE = get("org.gnome.glib", "Type");
    public final static ClassName G_VARIANT = get("org.gnome.glib", "Variant");

    public final static ClassName G_LIST_MODEL = get("org.gnome.gio", "ListModel");

    public final static ClassName G_OBJECT = get("org.gnome.gobject", "GObject");
    public final static ClassName G_OBJECTS = get("org.gnome.gobject", "GObjects");
    public final static ClassName G_VALUE = get("org.gnome.gobject", "Value");
    public final static ClassName G_TYPE_CLASS = get("org.gnome.gobject", "TypeClass");
    public final static ClassName G_TYPE_INTERFACE = get("org.gnome.gobject", "TypeInterface");
    public final static ClassName G_TYPE_INSTANCE = get("org.gnome.gobject", "TypeInstance");

    public static final ClassName STRING_OBJECT = get("org.gnome.gtk", "StringObject");
    public final static ClassName GTK_WIDGET = get("org.gnome.gtk", "Widget");

    public final static TypeVariableName GENERIC_T_GOBJECT = TypeVariableName.get("T", G_OBJECT);
    public final static TypeVariableName GENERIC_T = TypeVariableName.get("T");
    public final static TypeVariableName GENERIC_U = TypeVariableName.get("U");
}
