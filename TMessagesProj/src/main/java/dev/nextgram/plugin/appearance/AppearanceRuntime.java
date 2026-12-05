package dev.nextgram.plugin.appearance;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginOverlayRuntime;
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.theme.MappedTheme;
import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.events.ThemeChangedEvent;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;

public final class AppearanceRuntime {

    private static final String PREFS = "nextgram_plugin_runtime";
    private static final String KEY_ACTIVE = "active_appearance_plugin_id";
    private static final String KEY_PREVIOUS = "previous_appearance_theme_key";
    private static final String KEY_BASE = "appearance_base_theme_key";
    private static final String LEGACY_KEY_ACTIVE_THEME = "active_theme_plugin_id";
    private static final String LEGACY_KEY_PREVIOUS_THEME = "previous_theme_key";
    private static final String CUSTOM_PREFIX = "appearance_custom_";
    private static final String APPEARANCE_PREFIX = "plugin-appearance:";
    private static final String TAG = "ngp/appearance";
    private static final Type CUSTOM_COLORS_TYPE =
            new TypeToken<LinkedHashMap<String, Integer>>() { }.getType();

    private final PluginRuntime runtime;
    private final Context context;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Gson gson = new Gson();
    private final AppearanceState state;

    public AppearanceRuntime(PluginRuntime runtime, Context context) {
        this.runtime = runtime;
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.contains(LEGACY_KEY_ACTIVE_THEME) || prefs.contains(LEGACY_KEY_PREVIOUS_THEME)) {
            prefs.edit()
                    .remove(LEGACY_KEY_ACTIVE_THEME)
                    .remove(LEGACY_KEY_PREVIOUS_THEME)
                    .apply();
        }
        this.state = new AppearanceState(
                prefs.getString(KEY_ACTIVE, null),
                prefs.getString(KEY_PREVIOUS, null),
                prefs.getString(KEY_BASE, null)
        );
        String active = state.activePluginId();
        if (active == null) {
            state.clear();
        } else {
            state.setCustomColors(active, readCustomColors(active));
        }
    }

    public CompletableFuture<Void> apply(String pluginId, AppearanceTheme theme) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        runOnMain(() -> applyOnMain(pluginId, theme, result));
        return result;
    }

    public void reset() {
        runOnMain(this::resetOnMain);
    }

    public void resetIfActive(String pluginId) {
        runOnMain(() -> {
            if (state.isActive(pluginId)) {
                resetOnMain();
            }
        });
    }

    public boolean isActive(String pluginId) {
        String active = state.activePluginId();
        return pluginId != null
                && pluginId.equals(active)
                && appearanceName(pluginId).equals(Theme.getCurrentThemeName());
    }

    public boolean hasTheme() {
        String active = state.activePluginId();
        return active != null && appearanceName(active).equals(Theme.getCurrentThemeName());
    }

    public String activePluginId() {
        return state.activePluginId();
    }

    public int themeColor(String token, int fallback) {
        int key = themeKey(token);
        if (key < 0) {
            return fallback;
        }
        int color = Theme.getColor(key);
        return color != 0 ? color : fallback;
    }

    public int customColor(String pluginId, String key, int fallback) {
        return state.customColor(pluginId, key, fallback);
    }

    public void onPluginDisabled(String pluginId) {
        runOnMain(() -> {
            if (state.isActive(pluginId)) {
                resetOnMain();
                return;
            }
            state.clearCustomColors(pluginId);
            prefs.edit().remove(customKey(pluginId)).apply();
            deleteGeneratedTheme(pluginId);
        });
    }

    public void onPluginUninstalled(String pluginId) {
        onPluginDisabled(pluginId);
    }

    public void onSafeModeEnabled() {
        runOnMain(this::enterSafeMode);
    }

    public void onBoot() {
        runOnMain(this::onBootOnMain);
    }

    public static String appearanceName(String pluginId) {
        return APPEARANCE_PREFIX + pluginId;
    }

    private void applyOnMain(
            String pluginId,
            AppearanceTheme theme,
            CompletableFuture<Void> result
    ) {
        if (pluginId == null || pluginId.isEmpty()) {
            result.completeExceptionally(new IllegalArgumentException("Plugin id is required"));
            return;
        }
        if (theme == null) {
            result.completeExceptionally(new IllegalArgumentException("Theme is required"));
            return;
        }
        if (runtime.isSafeMode()) {
            result.completeExceptionally(new IllegalStateException("Safe mode is on; appearances are not applied"));
            return;
        }
        InstalledPlugin installed = runtime.registry().get(pluginId);
        if (installed == null) {
            result.completeExceptionally(new IllegalStateException("Plugin is not installed"));
            return;
        }
        if (!installed.enabled()) {
            result.completeExceptionally(new IllegalStateException("Plugin is disabled"));
            return;
        }

        File source = appearanceFile(pluginId);
        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        String currentThemeKey = currentTheme != null ? currentTheme.getKey() : null;
        try {
            AppearanceSpec spec = AppearanceSpec.from(theme);
            MappedTheme mapped = AppearanceMapper.map(
                    spec,
                    key -> ThemeColors.stringKeyToInt(key) >= 0
            );
            for (String warning : mapped.warnings()) {
                Log.w(TAG, pluginId + ": " + warning);
            }
            writeTheme(source, mapped);
            Theme.ThemeInfo applied = Theme.applyThemeFile(source, appearanceName(pluginId), null, false);
            if (applied == null) {
                restoreTheme(currentThemeKey);
                result.completeExceptionally(new IOException("Theme engine rejected the appearance"));
                return;
            }
            state.activate(pluginId, currentThemeKey, spec.customColors());
            persist(pluginId, spec.customColors());
            notifyAppearanceChanged();
            result.complete(null);
        } catch (Exception error) {
            Log.e(TAG, "Cannot apply appearance " + pluginId, error);
            restoreTheme(currentThemeKey);
            result.completeExceptionally(error);
        } finally {
            deleteQuietly(source);
        }
    }

    private void persist(String pluginId, Map<String, Integer> colors) {
        prefs.edit()
                .putString(KEY_ACTIVE, pluginId)
                .putString(KEY_PREVIOUS, state.previousThemeKey())
                .putString(KEY_BASE, state.baseThemeKey())
                .putString(customKey(pluginId), gson.toJson(colors))
                .apply();
    }

    private void resetOnMain() {
        String active = state.activePluginId();
        if (active == null) {
            return;
        }
        String previousKey = state.previousThemeKey();
        String baseKey = state.baseThemeKey();
        String previousPluginId = pluginIdFromThemeKey(previousKey);
        boolean restorePreviousProvider = previousPluginId != null
                && !previousPluginId.equals(active)
                && isPluginUsable(previousPluginId)
                && Theme.getTheme(previousKey) != null;
        if (restorePreviousProvider) {
            Map<String, Integer> colors = readCustomColors(previousPluginId);
            state.deactivate();
            state.activate(previousPluginId, baseKey, colors);
            restoreTheme(previousKey);
            prefs.edit().remove(customKey(active)).apply();
            persist(previousPluginId, colors);
            deleteGeneratedTheme(active);
            return;
        }
        String restoreKey = previousPluginId != null ? baseKey : previousKey;
        state.deactivate();
        prefs.edit()
                .remove(KEY_ACTIVE)
                .remove(KEY_PREVIOUS)
                .remove(KEY_BASE)
                .remove(customKey(active))
                .apply();
        restoreTheme(restoreKey);
        deleteGeneratedTheme(active);
    }

    private void enterSafeMode() {
        String active = state.activePluginId();
        String baseKey = state.baseThemeKey();
        String restoreKey = state.safeMode();
        SharedPreferences.Editor editor = prefs.edit()
                .remove(KEY_ACTIVE)
                .remove(KEY_PREVIOUS)
                .remove(KEY_BASE);
        for (String key : new ArrayList<>(prefs.getAll().keySet())) {
            if (key.startsWith(CUSTOM_PREFIX)) {
                editor.remove(key);
            }
        }
        editor.apply();
        if (active == null) {
            return;
        }
        String effectiveKey = pluginIdFromThemeKey(restoreKey) != null
                ? baseKey
                : restoreKey;
        restoreTheme(effectiveKey);
        deleteGeneratedTheme(active);
    }

    private void onBootOnMain() {
        if (runtime.isSafeMode()) {
            enterSafeMode();
            return;
        }
        String active = state.activePluginId();
        if (active == null) {
            return;
        }
        if (!isPluginUsable(active)) {
            resetOnMain();
            return;
        }
        if (!appearanceName(active).equals(Theme.getCurrentThemeName())) {
            clearStaleActive(active);
            return;
        }
        state.setCustomColors(active, readCustomColors(active));
    }

    private void clearStaleActive(String pluginId) {
        state.deactivate();
        prefs.edit()
                .remove(KEY_ACTIVE)
                .remove(KEY_PREVIOUS)
                .remove(KEY_BASE)
                .remove(customKey(pluginId))
                .apply();
        deleteGeneratedTheme(pluginId);
    }

    private boolean isPluginUsable(String pluginId) {
        InstalledPlugin plugin = runtime.registry().get(pluginId);
        if (plugin == null || !plugin.enabled()) {
            return false;
        }
        PluginRevocationStatus revocation = runtime.revocationStatus(pluginId);
        return revocation == null || !revocation.critical();
    }

    private static String pluginIdFromThemeKey(String themeKey) {
        if (themeKey == null) {
            return null;
        }
        String value = themeKey.endsWith(".attheme")
                ? themeKey.substring(0, themeKey.length() - ".attheme".length())
                : themeKey;
        if (!value.startsWith(APPEARANCE_PREFIX)) {
            return null;
        }
        String pluginId = value.substring(APPEARANCE_PREFIX.length());
        return pluginId.isEmpty() ? null : pluginId;
    }

    private void restoreTheme(String themeKey) {
        Theme.ThemeInfo current = Theme.getCurrentTheme();
        if (themeKey != null && current != null && themeKey.equals(current.getKey())) {
            return;
        }
        Theme.ThemeInfo previous = themeKey != null ? Theme.getTheme(themeKey) : null;
        if (previous != null) {
            Theme.applyTheme(previous);
        } else {
            Theme.applyPreviousTheme();
        }
        notifyIfAppearanceTheme();
    }

    private void notifyAppearanceChanged() {
        try {
            Theme.ThemeInfo current = Theme.getCurrentTheme();
            if (current == null) {
                return;
            }
            runtime.publish(new ThemeChangedEvent(
                    current.getKey(),
                    current.isDark(),
                    System.currentTimeMillis()
            ));
            PluginOverlayRuntime.onThemeChanged();
            PluginScreenSeams.onThemeChanged();
        } catch (RuntimeException error) {
            Log.w(TAG, "Cannot publish the appearance change", error);
        }
    }

    private void notifyIfAppearanceTheme() {
        Theme.ThemeInfo current = Theme.getCurrentTheme();
        if (current != null && current.getKey().startsWith(APPEARANCE_PREFIX)) {
            notifyAppearanceChanged();
        }
    }

    private void deleteGeneratedTheme(String pluginId) {
        Theme.ThemeInfo generated = Theme.getTheme(generatedKey(pluginId));
        if (generated != null) {
            Theme.deleteTheme(generated);
        }
        deleteQuietly(appearanceFile(pluginId));
    }

    private File appearanceFile(String pluginId) {
        return new File(context.getCacheDir(), "appearance-" + safeId(pluginId) + ".attheme");
    }

    private static String generatedKey(String pluginId) {
        return appearanceName(pluginId) + ".attheme";
    }

    private Map<String, Integer> readCustomColors(String pluginId) {
        String json = prefs.getString(customKey(pluginId), null);
        if (json == null) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Integer> parsed = gson.fromJson(json, CUSTOM_COLORS_TYPE);
            if (parsed == null || parsed.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<String, Integer> result = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : parsed.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    result.put(entry.getKey(), entry.getValue());
                }
            }
            return result;
        } catch (RuntimeException error) {
            Log.w(TAG, "Cannot read custom colors for " + pluginId, error);
            return Collections.emptyMap();
        }
    }

    private static String customKey(String pluginId) {
        return CUSTOM_PREFIX + safeId(pluginId);
    }

    private static String safeId(String pluginId) {
        return pluginId.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static void writeTheme(File file, MappedTheme mapped) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create theme directory");
        }
        try (FileOutputStream output = new FileOutputStream(file);
             Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
            writer.write(mapped.toAtTheme());
            writer.flush();
            output.getFD().sync();
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    private void runOnMain(Runnable action) {
        if (isMainThread()) {
            action.run();
        } else {
            mainHandler.post(action);
        }
    }

    private static boolean isMainThread() {
        return Looper.myLooper() == Looper.getMainLooper();
    }

    private static int themeKey(String token) {
        if (token == null) {
            return -1;
        }
        switch (token) {
            case AppearancePalette.WINDOW_BACKGROUND:
                return Theme.key_windowBackgroundWhite;
            case AppearancePalette.WINDOW_BACKGROUND_GRAY:
                return Theme.key_windowBackgroundGray;
            case AppearancePalette.ACTION_BAR_BACKGROUND:
                return Theme.key_actionBarDefault;
            case AppearancePalette.ACTION_BAR_TEXT:
                return Theme.key_actionBarDefaultTitle;
            case AppearancePalette.CHAT_BACKGROUND:
                return Theme.key_chat_wallpaper;
            case AppearancePalette.CHAT_BUBBLE_IN:
                return Theme.key_chat_inBubble;
            case AppearancePalette.CHAT_BUBBLE_OUT:
                return Theme.key_chat_outBubble;
            case AppearancePalette.CHAT_BUBBLE_TEXT_IN:
                return Theme.key_chat_messageTextIn;
            case AppearancePalette.CHAT_BUBBLE_TEXT_OUT:
                return Theme.key_chat_messageTextOut;
            case AppearancePalette.CHAT_SERVICE:
                return Theme.key_chat_serviceBackground;
            case AppearancePalette.TEXT_PRIMARY:
                return Theme.key_windowBackgroundWhiteBlackText;
            case AppearancePalette.TEXT_SECONDARY:
                return Theme.key_windowBackgroundWhiteGrayText2;
            case AppearancePalette.TEXT_DISABLED:
                return Theme.key_windowBackgroundWhiteGrayText4;
            case AppearancePalette.ACCENT:
                return Theme.key_featuredStickers_addButton;
            case AppearancePalette.DIVIDER:
                return Theme.key_divider;
            case AppearancePalette.LINK:
                return Theme.key_windowBackgroundWhiteLinkText;
            case AppearancePalette.BUTTON_BACKGROUND:
                return Theme.key_featuredStickers_addButton;
            case AppearancePalette.BUTTON_TEXT:
                return Theme.key_featuredStickers_buttonText;
            case AppearancePalette.BADGE:
                return Theme.key_chats_unreadCounter;
            case AppearancePalette.DIALOG_BACKGROUND:
                return Theme.key_dialogBackground;
            case AppearancePalette.DIALOG_TEXT:
                return Theme.key_dialogTextBlack;
            case AppearancePalette.SELECTION_BACKGROUND:
                return Theme.key_windowBackgroundWhiteLinkSelection;
            case AppearancePalette.DANGER:
                return Theme.key_text_RedRegular;
            case AppearancePalette.WARNING:
                return Theme.key_color_orange;
            case AppearancePalette.SUCCESS:
                return Theme.key_windowBackgroundWhiteGreenText;
            default:
                return -1;
        }
    }
}
