/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GhostConfigTest {

    @Test
    public void clampsPolicyValues() {
        GhostConfig config = GhostConfig.builder()
                .enabled(true)
                .opacityPercent(0)
                .retentionDays(-5)
                .maxBytes(-1)
                .build();
        assertTrue(config.enabled());
        assertEquals(GhostConfig.MIN_OPACITY, config.opacityPercent());
        assertEquals(0, config.retentionDays());
        assertEquals(0, config.maxBytes());
    }

    @Test
    public void capsUpperBounds() {
        GhostConfig config = GhostConfig.builder()
                .opacityPercent(500)
                .retentionDays(99999)
                .maxBytes(Long.MAX_VALUE)
                .build();
        assertEquals(GhostConfig.MAX_OPACITY, config.opacityPercent());
        assertEquals(GhostConfig.MAX_RETENTION_DAYS, config.retentionDays());
        assertEquals(GhostConfig.MAX_BYTES, config.maxBytes());
    }

    @Test
    public void defaultsAreDisabledButConcrete() {
        GhostConfig config = GhostConfig.builder().build();
        assertFalse(config.enabled());
        assertTrue(config.opacityPercent() > 0);
        assertTrue(config.icon() != null);
    }
}
