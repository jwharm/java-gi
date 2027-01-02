/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2026 Jan-Willem Harmannij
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

package org.javagi.gobject;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.ref.Cleaner;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.gnome.gio.AsyncInitable;
import org.gnome.gio.Initable;
import org.gnome.glib.GLib;
import org.javagi.base.Floating;
import org.javagi.base.GErrorException;
import org.javagi.base.ProxyInstance;
import org.javagi.gobject.types.TypeCache;
import org.javagi.interop.Interop;
import org.gnome.glib.MainContext;
import org.gnome.glib.Type;
import org.gnome.gobject.*;

import org.javagi.base.Proxy;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

/**
 * Caches TypeInstances so the same instance is used for the same memory
 * address.
 */
@NullMarked
public class InstanceCache {

    /*
     * The Ref type represents either a strong or weak reference to a Java
     * proxy for a GObject. When a toggle-notify event is received, the cached
     * Ref is toggled between strong and weak.
     */
    private sealed interface Ref<T> permits Ref.Strong, Ref.Weak {
        record Strong<T>(@Nullable T proxy) implements Ref<T> {
            public @Nullable T get() {
                return proxy;
            }
        }

        record Weak<T>(WeakReference<@Nullable T> proxy) implements Ref<T> {
            Weak(@Nullable T proxy) {
                this(new WeakReference<>(proxy));
            }
            public @Nullable T get() {
                return proxy.get();
            }
        }

        @Nullable T get();

        default Ref<T> asWeak() {
            return this instanceof Weak ? this : new Weak<>(get());
        }

        default Ref<T> asStrong() {
            return this instanceof Strong ? this : new Strong<>(get());
        }
    }

    private static final ScopedValue<GObject> CONSTRUCTING = ScopedValue.newInstance();
    private static final ConcurrentHashMap<MemorySegment, Ref<Proxy>> references = new ConcurrentHashMap<>();
    private static final Set<MemorySegment> unownedUserDefinedInstances = ConcurrentHashMap.newKeySet();
    private static final Cleaner CLEANER = Cleaner.create();
    private static final MemorySegment toggle_notify;
    private static final VarHandle ADDRESS_FIELD;
    private static final MemorySegment REMOVE_TOGGLE_REF;

    private static final MethodHandle g_object_new =
            Interop.downcallHandle(
                    "g_object_new",
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS),
                    true);

    private static final MethodHandle g_object_add_toggle_ref =
            Interop.downcallHandle(
                    "g_object_add_toggle_ref",
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    false);

    private static final MethodHandle g_object_remove_toggle_ref =
            Interop.downcallHandle(
                    "g_object_remove_toggle_ref",
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    false);

    private static final MethodHandle g_main_context_invoke =
            Interop.downcallHandle(
                    "g_main_context_invoke", FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    false);

    static {
        GObjects.javagi$ensureInitialized();

        // Create an upcall stub for the "handleToggleNotify" function
        try {
            FunctionDescriptor fdesc = FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT);
            var handle = MethodHandles.lookup().findStatic(
                    InstanceCache.class, "handleToggleNotify", fdesc.toMethodType());
            toggle_notify = Linker.nativeLinker().upcallStub(handle, fdesc, Arena.global());
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        // Initialize the ADDRESS_FIELD VarHandle. This is used to update the
        // (private) address field of a newly constructed GObject instance.
        try {
            ADDRESS_FIELD = MethodHandles
                    .privateLookupIn(ProxyInstance.class, MethodHandles.lookup())
                    .findVarHandle(ProxyInstance.class, "address", MemorySegment.class);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }

        // Allocate the upcall stub for the removeToggleRef callback method
        try {
            FunctionDescriptor _fdesc = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
            MethodHandle _handle = MethodHandles.lookup().findStatic(
                    InstanceCache.class, "removeToggleRef", _fdesc.toMethodType());
            REMOVE_TOGGLE_REF = Linker.nativeLinker().upcallStub(_handle, _fdesc, Arena.global());
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Internal helper function to retrieve a Proxy object from the
     * Strong/WeakReferences caches.
     *
     * @param  address get the Proxy object for this address from the cache
     * @return the instance (if found), or null (if not found)
     */
    private static @Nullable Proxy lookup(@Nullable MemorySegment address) {
        // Null check on the memory address
        if (address == null || address.equals(MemorySegment.NULL))
            return null;

        // Get instance from cache
        var ref = references.get(address);
        if (ref == null)
            return null;

        // Remove dangling references (though this should never happen)
        if (ref.get() == null)
            references.remove(address);

        return ref.get();
    }

    /**
     * For a GObject-derived class that is declared in Java, a new instance is
     * already available in the "CONSTRUCTING" scoped value. We set its address
     * and return it.
     * <p>
     * This function is only called from `GInstanceInitFunc` because that's the
     * first time the Java side is informed about the new instance.
     * <p>
     * To determine the GType of the new instance, we use the {@code gClass}
     * parameter, because the typeclass of {@code address} will be set to the
     * parent typeclass initially.
     *
     * @param address the native address of the new instance
     * @param gClass  the target typeclass of the instance
     * @return the Java instance, with the correct native memory address
     */
    public static TypeInstance getForInstanceInit(MemorySegment address, MemorySegment gClass) {
        var newType = new TypeClass(gClass).readGType();

        if (CONSTRUCTING.isBound()) {
            var proxy = CONSTRUCTING.get();
            if (MemorySegment.NULL.equals(proxy.handle())) {
                var creatingType = TypeCache.getType(proxy.getClass());
                if (newType.equals(creatingType)) {
                    // Get instance size
                    TypeQuery query = new TypeQuery();
                    GObjects.typeQuery(newType, query);
                    int size = query.readInstanceSize();

                    // Set field, cache and return instance
                    ADDRESS_FIELD.set(proxy, address.reinterpret(size));
                    return (TypeInstance) put(address, proxy);
                }
            }
        }

        // In other cases, get the existing instance from the cache
        if (lookup(address) instanceof TypeInstance instance)
            return instance;

        // Create a new instance
        var ctor = requireNonNull(TypeCache.getConstructor(newType, TypeInstance::new));
        var newInstance = (TypeInstance) ctor.apply(address);

        // Cache GObject
        if (newInstance instanceof GObject gobject)
            return (TypeInstance) put(address, gobject);

        return newInstance;
    }

    /**
     * Get a {@link Proxy} object for the provided native memory address. If a
     * Proxy object does not yet exist for this address, a new Proxy object is
     * instantiated and added to the cache. The type of the Proxy object is
     * read from the gtype field of the native instance. Invalid references are
     * removed from the cache using a GObject toggle reference.
     *
     * @param  address  memory address of the native object
     * @param  fallback fallback constructor to use when the type is not found
     *                  in the TypeCache
     * @return a Proxy instance for the provided memory address
     */
    public static @Nullable Proxy get(MemorySegment address, Function<MemorySegment, ? extends Proxy> fallback) {
        // Get instance from the cache
        Proxy instance = lookup(address);
        if (instance != null)
            return instance;

        // Read gclass->gtype and get constructor from the type registry
        Function<MemorySegment, ? extends Proxy> ctor = TypeCache.getConstructor(address, fallback);
        if (ctor == null)
            return null;

        // No instance in cache: Create a new instance
        Proxy newInstance = ctor.apply(address);

        // Cache GObject
        if (newInstance instanceof GObject gobject)
            return put(address, gobject);

        // Sink initially floating ParamSpec
        else if (newInstance instanceof ParamSpec paramSpec)
            paramSpec.refSink();

        return newInstance;
    }

    /**
     * Get a {@link Proxy} object for the provided native memory address of a
     * TypeClass. The type of the Proxy object is read from the gtype field of
     * the native TypeClass.
     *
     * @param  address  memory address of the native object
     * @param  fallback fallback constructor to use when the type is not found
     *                  in the TypeCache
     * @return a Proxy instance for the provided memory address
     */
    public static @Nullable Proxy getTypeClass(@Nullable MemorySegment address,
                                               Function<MemorySegment, ? extends Proxy> fallback) {
        // Don't try to dereference a null pointer
        if (address == null || MemorySegment.NULL.equals(address))
            return null;

        // Get the GType of the GTypeClass
        Type type = new TypeClass(address).readGType();
        while (type.getValue() != 0) {
            // Get the Java GTypeClass constructor for this type
            Function<MemorySegment, ? extends Proxy> constructor = TypeCache.getTypeClassConstructor(type);

            if (constructor != null)
                return constructor.apply(address);

            // Not found: Try the parent type
            type = GObjects.typeParent(type);
        }

        return fallback.apply(address);
    }

    /**
     * Add the new GObject instance to the cache. Floating references are
     * sunk, and a toggle reference is installed.
     *
     * @param  address the memory address of the native instance
     * @param  object  the GObject instance
     * @return the cached GObject instance
     */
    public static Proxy put(MemorySegment address, GObject object) {
        // If it was already cached, putIfAbsent() will return the existing one
        var existing = references.putIfAbsent(address, new Ref.Strong<>(object));
        if (existing != null) {
            var value = existing.get();
            if (value != null)
                return value;
        }

        // Sink floating references
        if (object instanceof Floating floatingReference)
            floatingReference.refSink();
        else if (object instanceof InitiallyUnowned floatingReference)
            floatingReference.refSink();

        // Setup a toggle ref
        addToggleRef(object);
        object.unref();

        // Register a cleaner that will remove the toggle reference
        CLEANER.register(object, new ToggleRefFinalizer(address));

        // Return the new instance.
        return object;
    }

    /**
     * Get the size of the instance cache, which is the number of cached
     * object instances (both strong and weak references). This is intended
     * for debugging purposes.
     *
     * @return the size of the instance cache
     */
    @SuppressWarnings("unused")
    public static int getCacheSize() {
        return references.size();
    }

    /**
     * Construct a new GObject instance and set the provided Java proxy to
     * its address.
     *
     * @param object     the Java proxy for the newly constructed GObject
     *                   instance
     * @param type the GType, if {@code null} it will be queried from
     *                   the TypeCache
     * @param size       the size of the native instance
     * @param properties pairs of property names and values (optional).
     *                   A trailing {@code null} will be added automatically.
     */
    public static void newGObject(
            GObject object, @Nullable Type type, long size, @Nullable Object @Nullable ... properties) {
        // Split varargs into first property name and the rest
        String first;
        @Nullable Object[] rest;
        if (properties == null || properties.length == 0) {
            first = null;
            rest = new Object[] {};
        } else {
            if (properties.length == 1)
                throw new IllegalArgumentException("Invalid number of arguments");
            if (properties[0] instanceof String string) {
                first = string;
                rest = Arrays.copyOfRange(properties, 1, properties.length + 1);
            } else {
                throw new IllegalArgumentException("First argument is not a String");
            }
        }

        // Use a Scoped Value to make the object available during initialization
        ScopedValue.where(CONSTRUCTING, object).run(() -> {
            try (var _arena = Arena.ofConfined()) {
                // Invoke g_object_new()
                long t = (type == null ? TypeCache.getType(object.getClass()) : type).getValue().longValue();
                MemorySegment f = first == null ? MemorySegment.NULL : Interop.allocate(first, _arena);
                var address = (MemorySegment) g_object_new.invokeExact(t, f, rest);

                // The object should have an address assigned by now, but let's check again
                if (MemorySegment.NULL.equals(object.handle()))
                    ADDRESS_FIELD.set(object, address.reinterpret(size));

                // Ensure the new object is cached
                put(address, object);
            } catch (Throwable _err) {
                throw new AssertionError(_err);
            }
        });

        // This object is created on the Java side, so we own it, so there is
        // no need for the additional ref.
        unrefUnownedUserDefinedInstance(object);

        // Call Initable.init() or AsyncInitable.initAsync().
        initInitableObject(object);
    }

    // Calls the init or init_async method on GObjects that implement
    // GInitable or GAsyncInitable. When an object implements both interfaces,
    // only the synchronous init method is called.
    private static void initInitableObject(GObject object) {
        if (object instanceof Initable initable) {
            try {
                initable.init(null);
            } catch (GErrorException e) {
                throw new RuntimeException(e);
            }
        } else if (object instanceof AsyncInitable asyncInitable) {
            asyncInitable.initAsync(GLib.PRIORITY_DEFAULT, null, res -> {
                try {
                    asyncInitable.initFinish(res);
                } catch (GErrorException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    // Calls g_object_add_toggle_ref
    private static void addToggleRef(Proxy object) {
        try {
            g_object_add_toggle_ref.invokeExact(object.handle(), toggle_notify, MemorySegment.NULL);
        } catch (Throwable _err) {
            throw new AssertionError("Unexpected exception occurred: ", _err);
        }
    }

    /**
     * Call {@code g_object_ref} if the reference is not cached.
     * <p>
     * The refcount is only increased once. On subsequent uses, the refcount
     * is not increased anymore.
     *
     * @param address address of a GObject
     */
    public static void refOnce(@Nullable MemorySegment address) {
        if (! (address == null || MemorySegment.NULL.equals(address) || references.containsKey(address))) {
            GObject object = new GObject(address);
            Type objectType = GObject.getType();
            if (objectType != null && GObjects.typeCheckInstanceIsA(object, objectType))
                object.ref();
        }
    }

    /**
     * Increase the refcount of a GObject instance that was defined in Java.
     * This prevents a double free when the object is owned by native code.
     *
     * @param object the object to ref
     */
    public static void refUnownedUserDefinedInstance(GObject object) {
        if (unownedUserDefinedInstances.add(object.handle()))
            object.ref();
    }

    /**
     * Decrease the refcount of a GObject instance that was defined in Java.
     * This prevents a memory leak when native code doesn't have ownership
     * and therefore will not free the instance.
     *
     * @param object the object to unref
     */
    public static void unrefUnownedUserDefinedInstance(GObject object) {
        if (unownedUserDefinedInstances.remove(object.handle()))
            object.unref();
    }

    // Callback function, triggered by the toggle-notify signal
    private static void handleToggleNotify(MemorySegment ignored, MemorySegment object, int isLastRef) {
        if (isLastRef != 0)
            references.computeIfPresent(object, (_, v) -> v.asWeak());
        else
            references.computeIfPresent(object, (_, v) -> v.asStrong());
    }

    /**
     * Remove toggle ref from a GObject instance. Called directly or from the
     * default GLib MainContext.
     *
     * @param address address of the object
     * @return always 0
     */
    public static int removeToggleRef(MemorySegment address) {
        try {
            g_object_remove_toggle_ref.invokeExact(address, toggle_notify, MemorySegment.NULL);
        } catch (Throwable _err) {
            throw new AssertionError("Unexpected exception occurred: ", _err);
        }
        references.remove(address);
        unownedUserDefinedInstances.remove(address);
        return 0;
    }

    /**
     * This callback is run by the {@link Cleaner} when a {@link GObject}
     * instance has become unreachable, to remove the toggle reference. The
     * reference is removed in the default GLib MainContext.
     *
     * @param address memory address of the object instance to be cleaned
     */
    private record ToggleRefFinalizer(MemorySegment address) implements Runnable {
        public void run() {
            // g_object_remove_toggle_ref must be called from the main context
            var defaultContext = MainContext.default_();
            if (defaultContext != null) {
                try {
                    g_main_context_invoke.invokeExact(defaultContext.handle(), REMOVE_TOGGLE_REF, address);
                } catch (Throwable _err) {
                    throw new AssertionError(_err);
                }
            } else {
                removeToggleRef(address);
            }
        }
    }
}
