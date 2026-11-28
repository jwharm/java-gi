package org.javagi.gio;

import org.gnome.gio.Application;
import org.javagi.base.CallbackInvocationException;
import org.javagi.base.ExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test handling of exceptions from callback methods
 */
@Isolated
public class ExceptionHandlerTest {
    @BeforeEach
    public void clearGlobalState() {
        ExceptionHandler.setUncaughtExceptionHandler(null);
    }

    @Test
    public void testExceptionHandling() {
        var success = new AtomicBoolean();
        assertNull(ExceptionHandler.getUncaughtExceptionHandler(), "Another exception handler was set");

        ExceptionHandler.setUncaughtExceptionHandler((e, source) -> {
            /*
             * The asserts in the handler don't *directly* cause the test to
             * fail, because all exceptions thrown by the handler (including
             * AssertionFailedErrors) will be silently ignored by Java-GI.
             * However, if any of the assertions fails, the `success` variable
             * will not be updated.
             */
            assertInstanceOf(RuntimeException.class, e);
            assertEquals("Exception from callback", e.getMessage());
            assertEquals("ActivateCallback", source);
            success.set(true);
        });

        assertInstanceOf(ExceptionHandler.UncaughtExceptionHandler.class,
                         ExceptionHandler.getUncaughtExceptionHandler(),
                         "Exception handler not set");

        try {
            var app = new Application("javagi.test.ExceptionHandling");
            app.onActivate(() -> {
                throw new RuntimeException("Exception from callback");
            });
            app.run(null);
            assertTrue(success.get(), "Exception handler did not run successfully");
        } catch (CallbackInvocationException e) {
            fail("Exception should have been handled by the handler");
        } finally {
            ExceptionHandler.setUncaughtExceptionHandler(null);
        }
    }

    @Test
    public void testExceptionPropagation() {
        assertNull(ExceptionHandler.getUncaughtExceptionHandler(), "An exception handler was set");
        try {
            var app = new Application("javagi.test.ExceptionPropagation");
            app.onActivate(() -> {
                throw new RuntimeException("Exception from callback");
            });
            app.run(null);
            fail("Exception should have been thrown");
        } catch (CallbackInvocationException e) {
            assertEquals("Exception from callback", e.getCause().getMessage());
        }
    }
}
