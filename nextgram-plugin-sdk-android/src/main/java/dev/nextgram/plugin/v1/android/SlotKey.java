package dev.nextgram.plugin.v1.android;

/**
 * Identifies a host insertion point for a slot contribution.
 */
public final class SlotKey {

    /** Header above the chat list. */
    public static final SlotKey CHAT_LIST_HEADER = new SlotKey("chat_list_header");

    /** Header above the settings content. */
    public static final SlotKey SETTINGS_HEADER = new SlotKey("settings_header");

    private final String id;

    private SlotKey(String id) {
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
        if (!(other instanceof SlotKey)) {
            return false;
        }
        return id.equals(((SlotKey) other).id);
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
