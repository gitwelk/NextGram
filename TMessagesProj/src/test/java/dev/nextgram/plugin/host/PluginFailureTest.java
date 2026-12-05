package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginFailureTest {

    @Test
    public void rejectedOnLoadIsFatal() {
        PluginFatalException error = PluginFatalException.onLoad(
                new IllegalStateException("E_PAYLOAD: plugin onLoad failed: boom"));

        assertEquals(PluginFailure.Kind.FATAL, PluginFailure.classify(error));
        assertTrue(PluginFailure.disables(PluginFailure.Kind.FATAL, 1));
        assertTrue(PluginFailure.disables(PluginFailure.Kind.FATAL, 0));
    }

    @Test
    public void stackOverflowIsFatal() {
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new StackOverflowError("stack overflow")));
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new IllegalStateException(
                        "wrapped", new StackOverflowError())));
    }

    @Test
    public void sandboxViolationsAreFatal() {
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(PluginFatalException.sandboxViolation("forbidden key")));
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new SecurityException("E_PERMISSION: internal access")));
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new IllegalStateException("InternalError: out of memory")));
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new IllegalStateException("InternalError: stack overflow")));
        assertEquals(PluginFailure.Kind.FATAL,
                PluginFailure.classify(new IllegalStateException("Maximum call stack size exceeded")));
    }

    @Test
    public void nativeTimeoutIsFatal() {
        PluginFatalException error = PluginFatalException.nativeTimeout("native.call timed out after 5000 ms");

        assertEquals("E_TIMEOUT", error.code());
        assertEquals(PluginFailure.Kind.FATAL, PluginFailure.classify(error));
    }

    @Test
    public void ordinaryCallbackAndInterceptorFailuresStayNonFatal() {
        assertEquals(PluginFailure.Kind.ORDINARY,
                PluginFailure.classify(new IllegalStateException("callback failed")));
        assertEquals(PluginFailure.Kind.ORDINARY,
                PluginFailure.classify(new IllegalStateException(
                        "E_TIMEOUT: script callback exceeded its time budget")));
        assertEquals(PluginFailure.Kind.ORDINARY,
                PluginFailure.classify(new IllegalStateException(
                        "E_TIMEOUT: notification interceptor exceeded 50 ms")));
        assertEquals(PluginFailure.Kind.ORDINARY, PluginFailure.classify(null));
    }

    @Test
    public void ordinaryFailuresDisableOnTheThirdStrike() {
        assertFalse(PluginFailure.disables(PluginFailure.Kind.ORDINARY, 0));
        assertFalse(PluginFailure.disables(PluginFailure.Kind.ORDINARY, 1));
        assertFalse(PluginFailure.disables(PluginFailure.Kind.ORDINARY, 2));
        assertTrue(PluginFailure.disables(PluginFailure.Kind.ORDINARY, 3));
        assertTrue(PluginFailure.disables(PluginFailure.Kind.ORDINARY, 4));
    }
}
