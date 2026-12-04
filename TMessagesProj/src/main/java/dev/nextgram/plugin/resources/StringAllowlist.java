package dev.nextgram.plugin.resources;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class StringAllowlist {

    private static final List<String> DENIED_PREFIXES = Collections.unmodifiableList(Arrays.asList(
            "login.",
            "passcode.",
            "payment.",
            "permission.",
            "consent.",
            "warning.",
            "secret.",
            "plugin_manager."
    ));

    private static final String PLUGIN_PREFIX = "plugin.ui.";

    private static final Set<String> KEYS;

    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    static {
        Set<String> keys = new LinkedHashSet<>();
        keys.add("app.name");
        keys.add("settings.title");
        keys.add("settings.general");
        keys.add("chat_list.title");
        keys.add("tab.chats");
        keys.add("tab.contacts");
        keys.add("profile.title");
        KEYS = Collections.unmodifiableSet(keys);
    }

    private StringAllowlist() {
    }

    public static boolean isAllowed(String key) {
        if (key == null || key.isEmpty() || key.length() > 128 || !KEY_PATTERN.matcher(key).matches()) {
            return false;
        }
        for (String prefix : DENIED_PREFIXES) {
            if (key.startsWith(prefix)) {
                return false;
            }
        }
        return KEYS.contains(key) || isPluginKey(key);
    }

    public static Set<String> keys() {
        return KEYS;
    }

    public static List<String> deniedPrefixes() {
        return DENIED_PREFIXES;
    }

    private static boolean isPluginKey(String key) {
        if (!key.startsWith(PLUGIN_PREFIX) || key.length() == PLUGIN_PREFIX.length()) {
            return false;
        }
        String suffix = key.substring(PLUGIN_PREFIX.length());
        return !suffix.startsWith(".") && !suffix.endsWith(".");
    }
}
