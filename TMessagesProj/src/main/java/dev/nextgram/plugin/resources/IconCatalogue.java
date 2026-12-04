package dev.nextgram.plugin.resources;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class IconCatalogue {

    private static final Set<String> KEYS;

    static {
        Set<String> keys = new LinkedHashSet<>();
        keys.add("chat.action.reply");
        keys.add("chat.action.forward");
        keys.add("chat.action.delete");
        keys.add("settings.icon");
        keys.add("tab.chat");
        keys.add("tab.contacts");
        keys.add("tab.profile");
        keys.add("chatlist.badge");
        KEYS = Collections.unmodifiableSet(keys);
    }

    private IconCatalogue() {
    }

    public static boolean isAllowed(String key) {
        return key != null && KEYS.contains(key);
    }

    public static Set<String> keys() {
        return KEYS;
    }
}
