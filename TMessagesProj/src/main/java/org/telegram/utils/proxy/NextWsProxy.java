package org.telegram.utils.proxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.ConnectionsManager;

public final class NextWsProxy {

    private static final String PREFS_KEY = "next_ws_proxy_enabled";
    private static final String RELAY_KEY = "next_ws_proxy_relay_domain";
    private static final String ACTIVE_RELAY_KEY = "next_ws_proxy_relay_active";
    private static final String WEB_FIRST_KEY = "next_ws_proxy_web_first";

    private NextWsProxy() {
    }

    public static boolean isEnabledForStartup() {
        final SharedPreferences preferences = mainConfig();
        if (preferences == null) {
            return false;
        }
        if (preferences.contains(PREFS_KEY)) {
            return preferences.getBoolean(PREFS_KEY, true);
        }
        preferences.edit().putBoolean(PREFS_KEY, true).apply();
        return true;
    }

    public static boolean isEnabled() {
        final SharedPreferences preferences = mainConfig();
        if (preferences != null && preferences.contains(PREFS_KEY)) {
            return preferences.getBoolean(PREFS_KEY, true);
        }
        return isEnabledForStartup();
    }

    public static void init() {
        if (mainConfig() == null) {
            return;
        }
        ConnectionsManager.native_setNextWsProxyEnabled(isEnabledForStartup());
        ConnectionsManager.native_setNextWsProxyWebFirst(webFirst());
        if (!isEnabled()) {
            return;
        }
        final String relay = relayDomain();
        if (!relay.isEmpty()) {
            applyRelay(relay);
            return;
        }
        final String active = mainConfig().getString(ACTIVE_RELAY_KEY, "");
        if (active != null && !active.isEmpty()) {
            applyRelay(active);
        }
    }

    public static void setEnabled(boolean enabled) {
        final SharedPreferences preferences = mainConfig();
        if (preferences != null) {
            preferences.edit().putBoolean(PREFS_KEY, enabled).apply();
        }
        ConnectionsManager.native_setNextWsProxyEnabled(enabled);
        ConnectionsManager.native_setNextWsProxyWebFirst(webFirst());
        if (enabled) {
            applyRelay(relayDomain());
        }
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    public static String relayDomain() {
        final SharedPreferences preferences = mainConfig();
        if (preferences == null) {
            return "";
        }
        return preferences.getString(RELAY_KEY, "");
    }

    public static void setRelayDomain(String domain) {
        final String normalized = normalizeDomain(domain);
        final SharedPreferences preferences = mainConfig();
        if (preferences != null) {
            preferences.edit().putString(RELAY_KEY, normalized).apply();
        }
        if (isEnabled()) {
            applyRelay(normalized);
        }
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    public static boolean webFirst() {
        final SharedPreferences preferences = mainConfig();
        return preferences != null && preferences.getBoolean(WEB_FIRST_KEY, false);
    }

    public static void setWebFirst(boolean webFirst) {
        final SharedPreferences preferences = mainConfig();
        if (preferences != null) {
            preferences.edit().putBoolean(WEB_FIRST_KEY, webFirst).apply();
        }
        ConnectionsManager.native_setNextWsProxyWebFirst(webFirst);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    static void applyRelay(String domain) {
        ConnectionsManager.native_setNextWsRelayDomain(domain);
        final SharedPreferences preferences = mainConfig();
        if (preferences != null) {
            preferences.edit().putString(ACTIVE_RELAY_KEY, domain).apply();
        }
    }

    static SharedPreferences mainConfig() {
        final Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return null;
        }
        // direct mainconfig read before MessagesController initialization
        return context.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
    }

    private static String normalizeDomain(String domain) {
        if (domain == null) {
            return "";
        }
        String value = domain.trim().toLowerCase();
        int scheme = value.indexOf("://");
        if (scheme >= 0) {
            value = value.substring(scheme + 3);
        }
        int slash = value.indexOf('/');
        if (slash >= 0) {
            value = value.substring(0, slash);
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '-')) {
                return "";
            }
        }
        return value;
    }

    public static boolean isAvailable() {
        return Build.SUPPORTED_64_BIT_ABIS.length > 0;
    }
}
