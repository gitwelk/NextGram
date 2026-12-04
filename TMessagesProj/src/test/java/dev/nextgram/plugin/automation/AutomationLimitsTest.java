package dev.nextgram.plugin.automation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.capabilities.RuleLimits;

public class AutomationLimitsTest {

    private static final String PLUGIN = "dev.example.automation";

    @Test
    public void globalSendLimitIsTwentyPerMinute() {
        AutomationLimits limits = new AutomationLimits();
        for (int i = 0; i < AutomationLimits.SENDS_PER_MINUTE; i++) {
            assertTrue(limits.allowSend(PLUGIN, 1, null, 1_000L));
        }
        assertFalse(limits.allowSend(PLUGIN, 1, null, 1_000L));
        assertTrue(limits.allowSend(PLUGIN, 1, null, 61_001L));
    }

    @Test
    public void ruleLimitCanOnlyLowerTheGlobalLimit() {
        AutomationLimits limits = new AutomationLimits();
        RuleLimits stricter = RuleLimits.builder().maxRunsPerMinute(2).build();

        assertTrue(limits.allowSend(PLUGIN, 1, stricter, 1_000L));
        assertTrue(limits.allowSend(PLUGIN, 1, stricter, 1_000L));
        assertFalse(limits.allowSend(PLUGIN, 1, stricter, 1_000L));

        AutomationLimits looserLimits = new AutomationLimits();
        RuleLimits looser = RuleLimits.builder().maxRunsPerMinute(500).build();
        for (int i = 0; i < AutomationLimits.SENDS_PER_MINUTE; i++) {
            assertTrue(looserLimits.allowSend(PLUGIN, 1, looser, 1_000L));
        }
        assertFalse(looserLimits.allowSend(PLUGIN, 1, looser, 1_000L));
    }

    @Test
    public void globalSendLimitIsFiveHundredPerDay() {
        AutomationLimits limits = new AutomationLimits();
        for (int i = 0; i < AutomationLimits.SENDS_PER_DAY; i++) {
            assertTrue(limits.allowSend(PLUGIN, 1, null, i * 60_000L));
        }
        assertFalse(limits.allowSend(PLUGIN, 1, null, AutomationLimits.SENDS_PER_DAY * 60_000L));
    }

    @Test
    public void globalDeleteLimitIsSixtyPerMinute() {
        AutomationLimits limits = new AutomationLimits();
        for (int i = 0; i < AutomationLimits.DELETES_PER_MINUTE; i++) {
            assertTrue(limits.allowDelete(PLUGIN, 1, null, 1_000L));
        }
        assertFalse(limits.allowDelete(PLUGIN, 1, null, 1_000L));
    }

    @Test
    public void accountsHaveIndependentBuckets() {
        AutomationLimits limits = new AutomationLimits();
        for (int i = 0; i < AutomationLimits.SENDS_PER_MINUTE; i++) {
            assertTrue(limits.allowSend(PLUGIN, 1, null, 1_000L));
        }
        assertFalse(limits.allowSend(PLUGIN, 1, null, 1_000L));
        assertTrue(limits.allowSend(PLUGIN, 2, null, 1_000L));
    }

    @Test
    public void floodWaitPausesAndExpires() {
        AutomationLimits limits = new AutomationLimits();
        limits.noteFloodWait(PLUGIN, 5_000L);

        assertTrue(limits.isFloodWaiting(PLUGIN, 1_000L));
        assertFalse(limits.allowSend(PLUGIN, 1, null, 1_000L));
        assertFalse(limits.isFloodWaiting(PLUGIN, 5_000L));
        assertTrue(limits.allowSend(PLUGIN, 1, null, 5_000L));
    }

    @Test
    public void laterFloodWaitWinsAndClearResetsState() {
        AutomationLimits limits = new AutomationLimits();
        limits.noteFloodWait(PLUGIN, 9_000L);
        limits.noteFloodWait(PLUGIN, 3_000L);
        assertTrue(limits.isFloodWaiting(PLUGIN, 8_000L));

        for (int i = 0; i < AutomationLimits.SENDS_PER_MINUTE; i++) {
            assertTrue(limits.allowSend(PLUGIN, 1, null, 10_000L));
        }
        assertFalse(limits.allowSend(PLUGIN, 1, null, 10_000L));

        limits.clear(PLUGIN);
        assertFalse(limits.isFloodWaiting(PLUGIN, 10_000L));
        assertTrue(limits.allowSend(PLUGIN, 1, null, 10_000L));
    }

    @Test
    public void nullPluginAndNegativeAccountAreRejected() {
        AutomationLimits limits = new AutomationLimits();
        assertFalse(limits.allowSend(null, 1, null, 1_000L));
        assertFalse(limits.allowSend(PLUGIN, -1, null, 1_000L));
        assertFalse(limits.allowDelete(null, 1, null, 1_000L));
    }
}
