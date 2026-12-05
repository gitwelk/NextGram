package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class PluginInterceptorChainTest {

    @Test
    public void mutatesTheOutgoingMessage() {
        PluginInterceptorChain chain = new PluginInterceptorChain();
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", null);
        chain.add("dev.example.one", message -> message.setText("changed"));

        chain.run(context);

        assertEquals("changed", context.text());
        assertFalse(context.isCancelled());
    }

    @Test
    public void slowInterceptorLeavesTheMessageUnmodified() {
        List<String> reported = new ArrayList<>();
        PluginInterceptorChain chain = new PluginInterceptorChain(
                (pluginId, operation, error) -> reported.add(pluginId));
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", null);
        chain.add("dev.example.slow", message -> {
            message.setText("changed");
            message.cancel();
            sleep(80);
        });

        chain.run(context);

        assertEquals("hello", context.text());
        assertFalse(context.isCancelled());
        assertEquals(List.of("dev.example.slow"), reported);
    }

    @Test
    public void slowInterceptorStopsTheChainBeforeTheNextOne() {
        List<String> reported = new ArrayList<>();
        PluginInterceptorChain chain = new PluginInterceptorChain(
                (pluginId, operation, error) -> reported.add(pluginId));
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", null);
        boolean[] secondRan = new boolean[1];
        chain.add("dev.example.slow", message -> sleep(80));
        chain.add("dev.example.fast", message -> {
            secondRan[0] = true;
            message.setText(message.text() + "!");
        });

        chain.run(context);

        assertEquals("hello", context.text());
        assertFalse(secondRan[0]);
        assertEquals(List.of("dev.example.slow"), reported);
    }

    @Test
    public void thrownInterceptorIsReportedAndTheChainContinues() {
        List<String> reported = new ArrayList<>();
        PluginInterceptorChain chain = new PluginInterceptorChain(
                (pluginId, operation, error) -> reported.add(pluginId));
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", null);
        chain.add("dev.example.throwing", message -> {
            throw new IllegalStateException("boom");
        });
        chain.add("dev.example.two", message -> message.setText("after"));

        chain.run(context);

        assertEquals("after", context.text());
        assertEquals(List.of("dev.example.throwing"), reported);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
