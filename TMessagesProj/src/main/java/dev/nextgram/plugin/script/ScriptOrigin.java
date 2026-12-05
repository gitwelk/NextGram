package dev.nextgram.plugin.script;

import dev.nextgram.plugin.v1.capabilities.Origin;

final class ScriptOrigin {

    static final String SCHEDULER_EVENT = "__scheduler";

    private ScriptOrigin() {
    }

    static Origin forUi() {
        return Origin.PLUGIN_UI;
    }

    static Origin forEvent(String type) {
        return SCHEDULER_EVENT.equals(type) ? Origin.SCHEDULE : Origin.EVENT;
    }

    static Origin resolve(String ignoredOrigin, Origin active) {
        return active != null ? active : Origin.PLUGIN_UI;
    }
}
