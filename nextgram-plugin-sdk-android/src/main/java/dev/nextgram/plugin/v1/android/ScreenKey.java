package dev.nextgram.plugin.v1.android;

/**
 * Identifies a host screen that can be replaced by a plugin.
 */
public final class ScreenKey {

    /** Chat list content. */
    public static final ScreenKey CHAT_LIST = new ScreenKey("chat_list");

    /** Chat content. */
    public static final ScreenKey CHAT = new ScreenKey("chat");

    /** Settings content. */
    public static final ScreenKey SETTINGS = new ScreenKey("settings");

    /** Profile content. */
    public static final ScreenKey PROFILE = new ScreenKey("profile");

    /** Main navigation tab bar. */
    public static final ScreenKey MAIN_NAVIGATION = new ScreenKey("main_navigation");

    private final String id;

    private ScreenKey(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ScreenKey)) {
            return false;
        }
        return id.equals(((ScreenKey) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
