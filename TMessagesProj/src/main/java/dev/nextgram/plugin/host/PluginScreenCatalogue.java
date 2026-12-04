package dev.nextgram.plugin.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SlotKey;

public final class PluginScreenCatalogue {

    private static final Map<ScreenKey, List<String>> SCREENS;
    private static final Map<SlotKey, List<String>> SLOTS;
    private static final Set<SlotKey> ATTACHED_SLOTS;

    static {
        Map<ScreenKey, List<String>> screens = new LinkedHashMap<>();
        screens.put(ScreenKey.CHAT_LIST, Arrays.asList(Permissions.CHATS_READ));
        screens.put(ScreenKey.CHAT, Arrays.asList(Permissions.CHATS_READ, Permissions.MESSAGES_READ));
        screens.put(ScreenKey.SETTINGS, Collections.emptyList());
        screens.put(ScreenKey.PROFILE, Arrays.asList(Permissions.USERS_READ));
        screens.put(ScreenKey.MAIN_NAVIGATION, Collections.emptyList());
        screens.put(ScreenKey.CONTACTS, Arrays.asList(Permissions.USERS_READ));
        screens.put(ScreenKey.CHAT_TOPICS, Arrays.asList(Permissions.CHATS_READ, Permissions.MESSAGES_READ));
        screens.put(ScreenKey.CHAT_EDIT, Arrays.asList(Permissions.CHATS_ADMIN));
        screens.put(ScreenKey.CHAT_MEMBERS, Arrays.asList(Permissions.CHATS_MEMBERS_READ));
        screens.put(ScreenKey.INVITE_LINKS, Arrays.asList(Permissions.CHATS_ADMIN));
        screens.put(ScreenKey.GROUP_CREATE, Arrays.asList(Permissions.CHATS_CREATE));
        screens.put(ScreenKey.CHANNEL_CREATE, Arrays.asList(Permissions.CHATS_CREATE));
        screens.put(ScreenKey.THEME, Collections.emptyList());
        screens.put(ScreenKey.DATA, Collections.emptyList());
        SCREENS = Collections.unmodifiableMap(screens);

        Map<SlotKey, List<String>> slots = new LinkedHashMap<>();
        slots.put(SlotKey.CHAT_LIST_HEADER, Arrays.asList(Permissions.UI_CHATLIST));
        slots.put(SlotKey.CHAT_LIST_FOOTER, Arrays.asList(Permissions.UI_CHATLIST));
        slots.put(SlotKey.CHAT_LIST_ITEM_BADGE, Arrays.asList(Permissions.UI_CHATLIST));
        slots.put(SlotKey.SETTINGS_HEADER, Arrays.asList(Permissions.UI_SETTINGS));
        slots.put(SlotKey.SETTINGS_FOOTER, Arrays.asList(Permissions.UI_SETTINGS));
        slots.put(SlotKey.CHAT_HEADER, Arrays.asList(Permissions.UI_CHAT));
        slots.put(SlotKey.CHAT_COMPOSER, Arrays.asList(Permissions.UI_CHAT));
        slots.put(SlotKey.MESSAGE_BUBBLE_HEADER, Arrays.asList(Permissions.UI_CHAT));
        slots.put(SlotKey.MESSAGE_BUBBLE_FOOTER, Arrays.asList(Permissions.UI_CHAT));
        slots.put(SlotKey.PROFILE_HEADER, Arrays.asList(Permissions.UI_PROFILE));
        slots.put(SlotKey.MAIN_NAVIGATION_START, Arrays.asList(Permissions.UI_SCREENS));
        slots.put(SlotKey.MAIN_NAVIGATION_END, Arrays.asList(Permissions.UI_SCREENS));
        slots.put(SlotKey.NOTIFICATION_FOOTER, Arrays.asList(Permissions.NOTIFICATIONS_MANAGE));
        SLOTS = Collections.unmodifiableMap(slots);

        Set<SlotKey> attached = new HashSet<>();
        attached.add(SlotKey.CHAT_LIST_HEADER);
        attached.add(SlotKey.CHAT_LIST_FOOTER);
        attached.add(SlotKey.SETTINGS_HEADER);
        attached.add(SlotKey.SETTINGS_FOOTER);
        attached.add(SlotKey.CHAT_HEADER);
        attached.add(SlotKey.CHAT_COMPOSER);
        attached.add(SlotKey.PROFILE_HEADER);
        attached.add(SlotKey.MAIN_NAVIGATION_START);
        attached.add(SlotKey.MAIN_NAVIGATION_END);
        ATTACHED_SLOTS = Collections.unmodifiableSet(attached);
    }

    private PluginScreenCatalogue() {
    }

    public static List<String> screenPermissions(ScreenKey key) {
        List<String> permissions = key != null ? SCREENS.get(key) : null;
        if (permissions == null) {
            throw new IllegalArgumentException("Unknown or protected screen key: " + key);
        }
        return permissions;
    }

    public static List<String> slotPermissions(SlotKey key) {
        List<String> permissions = key != null ? SLOTS.get(key) : null;
        if (permissions == null) {
            throw new IllegalArgumentException("Unknown slot key: " + key);
        }
        return permissions;
    }

    public static boolean isCatalogued(ScreenKey key) {
        return key != null && SCREENS.containsKey(key);
    }

    public static boolean isAttached(SlotKey key) {
        return key != null && ATTACHED_SLOTS.contains(key);
    }

    public static Set<SlotKey> attachedSlots() {
        return ATTACHED_SLOTS;
    }
}
