/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class Permissions {

    public static final String UI_SETTINGS = "ui.settings";
    public static final String UI_APPEARANCE = "ui.appearance";
    public static final String UI_CHAT = "ui.chat";
    public static final String UI_CHATLIST = "ui.chatlist";
    public static final String UI_PROFILE = "ui.profile";
    public static final String UI_DRAWER = "ui.drawer";
    public static final String UI_COMPOSER = "ui.composer";
    public static final String UI_SCREENS = "ui.screens";
    public static final String UI_OVERLAY = "ui.overlay";
    public static final String UI_CUSTOM_SCREENS = "ui.custom_screens";
    public static final String UI_RESOURCES = "ui.resources";
    public static final String UI_STRINGS = "ui.strings";
    public static final String MESSAGES_READ = "messages.read";
    public static final String MESSAGES_SEND = "messages.send";
    public static final String MESSAGES_MODIFY = "messages.modify";
    public static final String MESSAGES_BACKGROUND = "messages.background";
    public static final String MESSAGES_REACT = "messages.react";
    public static final String MESSAGES_AUTOMATION = "messages.automation";
    public static final String MESSAGES_DELETED = "messages.deleted";
    public static final String PROTECTED_CONTENT = "protected.content";
    public static final String CHATS_READ = "chats.read";
    public static final String CHATS_MEMBERS_READ = "chats.members.read";
    public static final String CHATS_CREATE = "chats.create";
    public static final String CHATS_JOIN = "chats.join";
    public static final String CHATS_ADMIN = "chats.admin";
    public static final String INTERNAL_ACCESS = "internal.access";
    public static final String USERS_READ = "users.read";
    public static final String CONTACTS_READ = "contacts.read";
    public static final String MEDIA_READ = "media.read";
    public static final String MEDIA_WRITE = "media.write";
    public static final String MEDIA_PLAYBACK = "media.playback";
    public static final String MEDIA_RECORD = "media.record";
    public static final String MEDIA_CAMERA = "media.camera";
    public static final String MEDIA_TTS = "media.tts";
    public static final String NOTIFICATIONS_READ = "notifications.read";
    public static final String NOTIFICATIONS_MANAGE = "notifications.manage";
    public static final String ACCOUNTS_LIST = "accounts.list";
    public static final String ACCOUNTS_SWITCH = "accounts.switch";
    public static final String TELEGRAM_ACTIONS = "telegram.actions";
    public static final String PRIVACY_CONTROL = "privacy.control";
    public static final String TRANSFER_SPEED = "transfer.speed";
    public static final String NETWORK = "network";
    public static final String CLIPBOARD_READ = "clipboard.read";
    public static final String CLIPBOARD_WRITE = "clipboard.write";
    public static final String LOCATION = "location";
    public static final String FILES_READ = "files.read";
    public static final String FILES_WRITE = "files.write";
    public static final String BACKGROUND = "background";

    public enum Risk {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    private static final Map<String, Risk> RISKS;
    private static final Set<String> BLOCKED;
    private static final Set<String> REQUIRES_MIN_HOST;

    static {
        Map<String, Risk> risks = new LinkedHashMap<>();
        risks.put(UI_SETTINGS, Risk.LOW);
        risks.put(UI_APPEARANCE, Risk.LOW);
        risks.put(UI_CHAT, Risk.MEDIUM);
        risks.put(UI_CHATLIST, Risk.MEDIUM);
        risks.put(UI_PROFILE, Risk.MEDIUM);
        risks.put(UI_DRAWER, Risk.LOW);
        risks.put(UI_COMPOSER, Risk.MEDIUM);
        risks.put(UI_SCREENS, Risk.HIGH);
        risks.put(UI_OVERLAY, Risk.HIGH);
        risks.put(UI_CUSTOM_SCREENS, Risk.LOW);
        risks.put(UI_RESOURCES, Risk.HIGH);
        risks.put(UI_STRINGS, Risk.HIGH);
        risks.put(MESSAGES_READ, Risk.HIGH);
        risks.put(MESSAGES_SEND, Risk.HIGH);
        risks.put(MESSAGES_MODIFY, Risk.HIGH);
        risks.put(MESSAGES_BACKGROUND, Risk.CRITICAL);
        risks.put(MESSAGES_REACT, Risk.MEDIUM);
        risks.put(MESSAGES_AUTOMATION, Risk.CRITICAL);
        risks.put(MESSAGES_DELETED, Risk.HIGH);
        risks.put(PROTECTED_CONTENT, Risk.CRITICAL);
        risks.put(CHATS_READ, Risk.MEDIUM);
        risks.put(CHATS_MEMBERS_READ, Risk.HIGH);
        risks.put(CHATS_CREATE, Risk.HIGH);
        risks.put(CHATS_JOIN, Risk.MEDIUM);
        risks.put(CHATS_ADMIN, Risk.CRITICAL);
        risks.put(INTERNAL_ACCESS, Risk.CRITICAL);
        risks.put(USERS_READ, Risk.MEDIUM);
        risks.put(CONTACTS_READ, Risk.HIGH);
        risks.put(MEDIA_READ, Risk.HIGH);
        risks.put(MEDIA_WRITE, Risk.HIGH);
        risks.put(MEDIA_PLAYBACK, Risk.LOW);
        risks.put(MEDIA_RECORD, Risk.HIGH);
        risks.put(MEDIA_CAMERA, Risk.HIGH);
        risks.put(MEDIA_TTS, Risk.LOW);
        risks.put(NOTIFICATIONS_READ, Risk.HIGH);
        risks.put(NOTIFICATIONS_MANAGE, Risk.MEDIUM);
        risks.put(ACCOUNTS_LIST, Risk.LOW);
        risks.put(ACCOUNTS_SWITCH, Risk.MEDIUM);
        risks.put(TELEGRAM_ACTIONS, Risk.HIGH);
        risks.put(PRIVACY_CONTROL, Risk.HIGH);
        risks.put(TRANSFER_SPEED, Risk.HIGH);
        risks.put(NETWORK, Risk.MEDIUM);
        risks.put(CLIPBOARD_READ, Risk.HIGH);
        risks.put(CLIPBOARD_WRITE, Risk.LOW);
        risks.put(LOCATION, Risk.HIGH);
        risks.put(FILES_READ, Risk.LOW);
        risks.put(FILES_WRITE, Risk.HIGH);
        risks.put(BACKGROUND, Risk.MEDIUM);
        RISKS = Collections.unmodifiableMap(risks);

        Set<String> blocked = new LinkedHashSet<>();
        blocked.add("secret_chats");
        blocked.add("passcode");
        blocked.add("payments");
        blocked.add("calls");
        BLOCKED = Collections.unmodifiableSet(blocked);

        Set<String> requiresMinHost = new LinkedHashSet<>();
        requiresMinHost.add(UI_RESOURCES);
        requiresMinHost.add(UI_STRINGS);
        requiresMinHost.add(UI_OVERLAY);
        requiresMinHost.add(MESSAGES_REACT);
        requiresMinHost.add(MESSAGES_AUTOMATION);
        requiresMinHost.add(MESSAGES_DELETED);
        requiresMinHost.add(PROTECTED_CONTENT);
        requiresMinHost.add(CHATS_MEMBERS_READ);
        requiresMinHost.add(CHATS_CREATE);
        requiresMinHost.add(CHATS_JOIN);
        requiresMinHost.add(CHATS_ADMIN);
        requiresMinHost.add(INTERNAL_ACCESS);
        requiresMinHost.add(MEDIA_PLAYBACK);
        requiresMinHost.add(MEDIA_RECORD);
        requiresMinHost.add(MEDIA_CAMERA);
        requiresMinHost.add(MEDIA_TTS);
        requiresMinHost.add(PRIVACY_CONTROL);
        requiresMinHost.add(TRANSFER_SPEED);
        requiresMinHost.add(CLIPBOARD_READ);
        requiresMinHost.add(CLIPBOARD_WRITE);
        requiresMinHost.add(LOCATION);
        requiresMinHost.add(FILES_READ);
        requiresMinHost.add(FILES_WRITE);
        REQUIRES_MIN_HOST = Collections.unmodifiableSet(requiresMinHost);
    }

    private Permissions() {
    }

    public static boolean isKnown(String permission) {
        return RISKS.containsKey(permission);
    }

    public static boolean isBlocked(String permission) {
        return BLOCKED.contains(permission);
    }

    public static Risk risk(String permission) {
        return RISKS.get(permission);
    }

    public static Set<String> all() {
        return RISKS.keySet();
    }

    public static Set<String> blocked() {
        return BLOCKED;
    }

    public static boolean isDefaultGranted(String permission) {
        Risk risk = RISKS.get(permission);
        return risk == Risk.LOW;
    }

    public static boolean requiresMinHost(String permission) {
        return REQUIRES_MIN_HOST.contains(permission);
    }

    public static Set<String> requiresMinHost() {
        return REQUIRES_MIN_HOST;
    }

    public static boolean isInert(String permission) {
        return MESSAGES_BACKGROUND.equals(permission);
    }
}
