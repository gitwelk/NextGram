package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class NotificationInterceptorChainTest {

    @Test
    public void appliesTitleTextAndChannelChangesInOrder() {
        NotificationInterceptorChain chain = new NotificationInterceptorChain();
        chain.add("dev.example.one", context -> {
            context.setTitle(context.title() + "!");
            context.setText(context.text().toUpperCase());
        });
        chain.add("dev.example.two", context -> context.setChannelId("plugin_channel"));

        NotificationInterceptorChain.Result result =
                chain.run(4, 123L, "Title", "text", "stock");

        assertEquals("Title!", result.title());
        assertEquals("TEXT", result.text());
        assertEquals("plugin_channel", result.channelId());
        assertFalse(result.cancelled());
    }

    @Test
    public void cancellationStopsTheChain() {
        NotificationInterceptorChain chain = new NotificationInterceptorChain();
        boolean[] secondRan = new boolean[1];
        chain.add("dev.example.one", context -> {
            context.setTitle("ignored");
            context.cancel();
        });
        chain.add("dev.example.two", context -> secondRan[0] = true);

        NotificationInterceptorChain.Result result =
                chain.run(0, 1L, "Title", "text", "stock");

        assertTrue(result.cancelled());
        assertFalse(secondRan[0]);
    }

    @Test
    public void slowInterceptorLeavesTheNotificationUnmodified() {
        NotificationInterceptorChain chain = new NotificationInterceptorChain();
        chain.add("dev.example.slow", context -> {
            context.setTitle("changed");
            try {
                Thread.sleep(80);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        });

        NotificationInterceptorChain.Result result =
                chain.run(0, 1L, "Title", "text", "stock");

        assertEquals("Title", result.title());
        assertEquals("text", result.text());
        assertFalse(result.cancelled());
    }

    @Test
    public void removeAllDropsEveryInterceptorForThePlugin() {
        NotificationInterceptorChain chain = new NotificationInterceptorChain();
        chain.add("dev.example.one", context -> context.setTitle("one"));
        chain.add("dev.example.other", context -> context.setTitle("other"));

        chain.removeAll("dev.example.one");

        assertEquals("other", chain.run(0, 1L, "Title", "text", "stock").title());
        assertFalse(chain.isEmpty());
        chain.removeAll("dev.example.other");
        assertEquals("Title", chain.run(0, 1L, "Title", "text", "stock").title());
        assertTrue(chain.isEmpty());
    }
}
