package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginRateLimiterTest {

    @Test
    public void enforcesWindowAndResets() {
        PluginRateLimiter limiter = new PluginRateLimiter();
        PluginRateLimiter.Limit limit = new PluginRateLimiter.Limit(2, 1000);
        assertTrue(limiter.tryAcquire("send", limit, 1000));
        assertTrue(limiter.tryAcquire("send", limit, 1100));
        assertFalse(limiter.tryAcquire("send", limit, 1200));
        assertEquals(2, limiter.count("send", limit, 1200));
        assertTrue(limiter.tryAcquire("send", limit, 2101));
    }

    @Test
    public void isolatesKeys() {
        PluginRateLimiter limiter = new PluginRateLimiter();
        PluginRateLimiter.Limit limit = new PluginRateLimiter.Limit(1, 1000);
        assertTrue(limiter.tryAcquire("a", limit, 0));
        assertTrue(limiter.tryAcquire("b", limit, 0));
        assertFalse(limiter.tryAcquire("a", limit, 1));
    }
}
