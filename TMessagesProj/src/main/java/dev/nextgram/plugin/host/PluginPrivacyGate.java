package dev.nextgram.plugin.host;

import java.util.HashMap;
import java.util.Map;

/**
 * Aggregated privacy state contributed by loaded plugins. Presence and network code
 * reads the cached fields, so the hot paths never allocate or lock.
 */
public final class PluginPrivacyGate {

    public static final int PRESENCE_NORMAL = 0;
    public static final int PRESENCE_INVISIBLE = 1;
    public static final int PRESENCE_ALWAYS_ONLINE = 2;

    public static final int MAX_SEND_DELAY_SECONDS = 120;

    private static final Object LOCK = new Object();
    private static final Map<String, State> STATES = new HashMap<>();

    private static volatile boolean hideTyping;
    private static volatile boolean hideReadReceipts;
    private static volatile boolean hideStoryViews;
    private static volatile int presenceMode = PRESENCE_NORMAL;
    private static volatile int sendDelaySeconds;

    private PluginPrivacyGate() {
    }

    static void setPresenceMode(String pluginId, int mode) {
        int safe = mode == PRESENCE_INVISIBLE || mode == PRESENCE_ALWAYS_ONLINE
                ? mode : PRESENCE_NORMAL;
        synchronized (LOCK) {
            state(pluginId).presenceMode = safe;
            recompute();
        }
    }

    static void setHideTyping(String pluginId, boolean hide) {
        synchronized (LOCK) {
            state(pluginId).hideTyping = hide;
            recompute();
        }
    }

    static void setHideReadReceipts(String pluginId, boolean hide) {
        synchronized (LOCK) {
            state(pluginId).hideReadReceipts = hide;
            recompute();
        }
    }

    static void setHideStoryViews(String pluginId, boolean hide) {
        synchronized (LOCK) {
            state(pluginId).hideStoryViews = hide;
            recompute();
        }
    }

    static void setSendDelaySeconds(String pluginId, int seconds) {
        int safe = Math.max(0, Math.min(MAX_SEND_DELAY_SECONDS, seconds));
        synchronized (LOCK) {
            state(pluginId).sendDelaySeconds = safe;
            recompute();
        }
    }

    static int presenceMode(String pluginId) {
        synchronized (LOCK) {
            return state(pluginId).presenceMode;
        }
    }

    static boolean hideTyping(String pluginId) {
        synchronized (LOCK) {
            return state(pluginId).hideTyping;
        }
    }

    static boolean hideReadReceipts(String pluginId) {
        synchronized (LOCK) {
            return state(pluginId).hideReadReceipts;
        }
    }

    static boolean hideStoryViews(String pluginId) {
        synchronized (LOCK) {
            return state(pluginId).hideStoryViews;
        }
    }

    static int sendDelaySeconds(String pluginId) {
        synchronized (LOCK) {
            return state(pluginId).sendDelaySeconds;
        }
    }

    public static void remove(String pluginId) {
        synchronized (LOCK) {
            if (STATES.remove(pluginId) != null) {
                recompute();
            }
        }
    }

    public static boolean shouldSuppressTyping() {
        return hideTyping || presenceMode == PRESENCE_INVISIBLE;
    }

    public static boolean shouldSuppressReadReceipts() {
        return hideReadReceipts;
    }

    public static boolean shouldSuppressStoryViews() {
        return hideStoryViews;
    }

    public static int presenceMode() {
        return presenceMode;
    }

    public static int sendDelaySeconds() {
        return sendDelaySeconds;
    }

    private static State state(String pluginId) {
        String safe = pluginId != null ? pluginId : "";
        State state = STATES.get(safe);
        if (state == null) {
            state = new State();
            STATES.put(safe, state);
        }
        return state;
    }

    private static void recompute() {
        boolean typing = false;
        boolean readReceipts = false;
        boolean storyViews = false;
        int delay = 0;
        int presence = PRESENCE_NORMAL;
        for (State state : STATES.values()) {
            typing |= state.hideTyping;
            readReceipts |= state.hideReadReceipts;
            storyViews |= state.hideStoryViews;
            delay = Math.max(delay, state.sendDelaySeconds);
            if (state.presenceMode == PRESENCE_INVISIBLE) {
                presence = PRESENCE_INVISIBLE;
            } else if (state.presenceMode == PRESENCE_ALWAYS_ONLINE && presence != PRESENCE_INVISIBLE) {
                presence = PRESENCE_ALWAYS_ONLINE;
            }
        }
        hideTyping = typing;
        hideReadReceipts = readReceipts;
        hideStoryViews = storyViews;
        sendDelaySeconds = delay;
        presenceMode = presence;
    }

    private static final class State {
        int presenceMode = PRESENCE_NORMAL;
        boolean hideTyping;
        boolean hideReadReceipts;
        boolean hideStoryViews;
        int sendDelaySeconds;
    }
}
