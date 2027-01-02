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

package org.javagi.gobject;

import org.gnome.gio.*;
import org.gnome.glib.GLib;
import org.gnome.glib.MainContext;
import org.gnome.glib.MainLoop;
import org.gnome.gobject.GObject;
import org.gnome.gobject.GObjects;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test that Java-GI automatically invokes g_initable_init or
 * g_async_initable_init when the Initable or AsyncInitable interface is
 * implemented.
 */
public class InitableClassTest {
    @BeforeAll
    static void ensureInitialized() {
        GObjects.javagi$ensureInitialized();
    }

    //
    // Test synchronous initialization
    //

    @Test
    void testInitable() {
        Foo foo = new Foo();
        assertTrue(foo.initialized);
    }

    public static class Foo extends GObject implements Initable {
        public boolean initialized;

        @Override
        public boolean init(@Nullable Cancellable cancellable) {
            initialized = true;
            return true;
        }
    }

    //
    // Test asynchronous initialization
    //

    @Test
    void testAsyncInitable() {
        MainLoop loop = new MainLoop(MainContext.getThreadDefault(), true);
        AtomicBoolean success = new AtomicBoolean();
        GLib.idleAddOnce(() -> {
            FooAsync foo = new FooAsync();
            GLib.timeoutAdd(GLib.PRIORITY_LOW, 100, () -> {
                success.set(foo.initialized);
                loop.quit();
                return GLib.SOURCE_REMOVE;
            });
        });
        loop.run();
        assertTrue(success.get());
    }

    public static class FooAsync extends GObject implements AsyncInitable {
        public boolean initialized;

        @Override
        public void initAsync(int ioPriority, @Nullable Cancellable cancellable, @Nullable AsyncReadyCallback callback) {
            var task = new Task(this, cancellable, callback);
            task.setPriority(ioPriority);
            task.runInThread((_, _, _, _) -> {});
        }

        @Override
        public boolean initFinish(@NonNull AsyncResult res) {
            initialized = true;
            return true;
        }
    }
}
