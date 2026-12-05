package dev.nextgram.plugin.script;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import dev.nextgram.plugin.v1.capabilities.Origin;

public class ScriptOriginTest {

    @Test
    public void eventDispatchDerivesEventOrigin() {
        assertEquals(Origin.EVENT, ScriptOrigin.forEvent("message_received"));
        assertEquals(Origin.EVENT, ScriptOrigin.forEvent("theme_changed"));
        assertEquals(Origin.EVENT, ScriptOrigin.forEvent("APP"));
    }

    @Test
    public void schedulerDispatchDerivesScheduleOrigin() {
        assertEquals(Origin.SCHEDULE, ScriptOrigin.forEvent(ScriptOrigin.SCHEDULER_EVENT));
    }

    @Test
    public void screenActionAndOverlayDerivePluginUi() {
        assertEquals(Origin.PLUGIN_UI, ScriptOrigin.forUi());
    }

    @Test
    public void claimedRequestOriginIsIgnored() {
        assertEquals(Origin.PLUGIN_UI, ScriptOrigin.resolve("USER", Origin.PLUGIN_UI));
        assertEquals(Origin.EVENT, ScriptOrigin.resolve("USER", Origin.EVENT));
        assertEquals(Origin.SCHEDULE, ScriptOrigin.resolve("USER", Origin.SCHEDULE));
        assertEquals(Origin.PLUGIN_UI, ScriptOrigin.resolve("EVENT", null));
    }
}
