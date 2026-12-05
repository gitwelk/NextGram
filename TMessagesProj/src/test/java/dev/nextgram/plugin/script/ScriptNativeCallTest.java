package dev.nextgram.plugin.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import dev.nextgram.plugin.host.PluginFailure;
import dev.nextgram.plugin.host.PluginFatalException;

public class ScriptNativeCallTest {

    @Test
    public void nativeTimeoutIsFatal() {
        CompletableFuture<Object> pending = new CompletableFuture<>();

        try {
            ScriptPluginAdapter.awaitNative(pending, 10);
            fail("Expected a fatal timeout");
        } catch (PluginFatalException error) {
            assertEquals("E_TIMEOUT", error.code());
            assertEquals(PluginFailure.Kind.FATAL, PluginFailure.classify(error));
            assertTrue(pending.isCancelled());
        } catch (Exception error) {
            fail("Expected PluginFatalException, got " + error);
        }
    }

    @Test
    public void nativeExceptionStaysOrdinary() {
        CompletableFuture<Object> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalArgumentException("native failure"));

        try {
            ScriptPluginAdapter.awaitNative(failed, 1_000);
            fail("Expected the native failure");
        } catch (Exception error) {
            assertEquals(IllegalArgumentException.class, error.getClass());
            assertEquals(PluginFailure.Kind.ORDINARY, PluginFailure.classify(error));
            assertFalse(error instanceof ExecutionException);
        }
    }

    @Test
    public void nativeResultIsReturned() {
        CompletableFuture<Object> completed = CompletableFuture.completedFuture("value");

        try {
            assertEquals("value", ScriptPluginAdapter.awaitNative(completed, 1_000));
        } catch (Exception error) {
            fail("Expected a value, got " + error);
        }
    }
}
