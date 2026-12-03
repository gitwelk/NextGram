package dev.nextgram.plugin.theme;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.PluginKind;

public final class PluginThemeRuntime {

    public interface Callback {
        void onResult(boolean success, String error);
    }

    private static final String PREFS = "nextgram_plugin_runtime";
    private static final String KEY_ACTIVE = "active_theme_plugin_id";
    private static final String KEY_PREVIOUS = "previous_theme_key";
    private static final String KEY_ACTIVE_APPEARANCE = "active_appearance_plugin_id";
    private static final String KEY_APPEARANCE_PREVIOUS = "previous_appearance_theme_key";
    private static final String THEME_PREFIX = "plugin:";
    private static final String APPEARANCE_PREFIX = "plugin-appearance:";
    private static final String TAG = "ngp/theme";

    private final PluginRuntime runtime;
    private final Context context;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private String previewPluginId;
    private String previewPreviousKey;

    public PluginThemeRuntime(PluginRuntime runtime, Context context) {
        this.runtime = runtime;
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String activePluginId() {
        return prefs.getString(KEY_ACTIVE, null);
    }

    public boolean isActive(String pluginId) {
        String active = activePluginId();
        return active != null
                && active.equals(pluginId)
                && themeName(pluginId).equals(Theme.getCurrentThemeName());
    }

    public boolean isPreviewing() {
        return previewPluginId != null;
    }

    public String previewPluginId() {
        return previewPluginId;
    }

    public PluginTheme readPackageTheme(VerifiedPackage verified) throws PluginFormatException, IOException {
        return PluginThemeReader.fromPackage(
                verified.file(), verified.manifest().id(), verified.manifest().name());
    }

    public PluginTheme installedTheme(String pluginId) {
        InstalledPlugin plugin = runtime.registry().get(pluginId);
        if (plugin == null || plugin.kind() != PluginKind.THEME || plugin.payloadPath() == null) {
            return null;
        }
        try {
            return PluginThemeReader.fromPayload(new File(plugin.payloadPath()), plugin.id(), plugin.name());
        } catch (Exception error) {
            Log.e(TAG, "Cannot read theme " + pluginId, error);
            return null;
        }
    }

    public MappedTheme startPreview(PluginTheme theme) throws IOException {
        requireMainThread();
        if (runtime.isSafeMode()) {
            throw new IOException("Safe mode is on; themes are not applied");
        }
        stopPreview();
        MappedTheme mapped = ThemeMapper.map(theme);
        File file = previewFile(theme.id());
        writeTheme(file, mapped);
        previewPreviousKey = Theme.getCurrentTheme().getKey();
        previewPluginId = theme.id();
        if (Theme.applyThemeFile(file, themeName(theme.id()), null, true) == null) {
            previewPluginId = null;
            previewPreviousKey = null;
            throw new IOException("Theme engine rejected the preview");
        }
        return mapped;
    }

    public void stopPreview() {
        if (!isMainThread()) {
            mainHandler.post(this::stopPreview);
            return;
        }
        String pluginId = previewPluginId;
        if (pluginId == null) {
            return;
        }
        String previousKey = previewPreviousKey;
        previewPluginId = null;
        previewPreviousKey = null;
        if (Theme.getPreviousTheme() != null) {
            Theme.applyPreviousTheme();
        } else {
            applyPreviousKey(previousKey);
        }
        File preview = previewFile(pluginId);
        if (preview.exists()) {
            preview.delete();
        }
    }

    public void apply(String pluginId, Callback callback) {
        if (!isMainThread()) {
            mainHandler.post(() -> apply(pluginId, callback));
            return;
        }
        if (runtime.isSafeMode()) {
            callback.onResult(false, "Safe mode is on; themes are not applied");
            return;
        }
        InstalledPlugin plugin = runtime.registry().get(pluginId);
        if (plugin == null || plugin.kind() != PluginKind.THEME) {
            callback.onResult(false, "Theme plugin is not installed");
            return;
        }
        if (!plugin.enabled()) {
            callback.onResult(false, "Theme plugin is disabled");
            return;
        }
        if (plugin.payloadPath() == null) {
            callback.onResult(false, "Theme payload is missing");
            return;
        }

        if (previewPluginId != null && !pluginId.equals(previewPluginId)) {
            stopPreview();
        }
        String previousKey = resolvePreviousKey(pluginId);
        File source = sourceFile(pluginId);
        try {
            PluginTheme theme = PluginThemeReader.fromPayload(
                    new File(plugin.payloadPath()), plugin.id(), plugin.name());
            writeTheme(source, ThemeMapper.map(theme));
            Theme.ThemeInfo applied = Theme.applyThemeFile(
                    source, themeName(pluginId), null, false);
            if (applied == null) {
                callback.onResult(false, "Theme engine rejected the package");
                return;
            }
            prefs.edit()
                    .putString(KEY_ACTIVE, pluginId)
                    .putString(KEY_PREVIOUS, previousKey)
                    .apply();
            if (pluginId.equals(previewPluginId)) {
                clearPreviewState(pluginId);
            }
            callback.onResult(true, null);
        } catch (Exception error) {
            Log.e(TAG, "Cannot apply theme " + pluginId, error);
            if (pluginId.equals(previewPluginId)) {
                stopPreview();
            }
            callback.onResult(false, error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName());
        } finally {
            if (source.exists()) {
                source.delete();
            }
        }
    }

    private String resolvePreviousKey(String pluginId) {
        String active = activePluginId();
        if (pluginId.equals(previewPluginId)) {
            String previewPrevious = previewPreviousKey;
            if (active != null && previewPrevious != null && previewPrevious.equals(themeName(active))) {
                String stored = prefs.getString(KEY_PREVIOUS, null);
                return stored != null ? stored : previewPrevious;
            }
            return previewPrevious;
        }
        if (active == null || !isActive(active)) {
            return Theme.getCurrentTheme().getKey();
        }
        String stored = prefs.getString(KEY_PREVIOUS, null);
        return stored != null ? stored : Theme.getCurrentTheme().getKey();
    }

    public void revert() {
        if (!isMainThread()) {
            mainHandler.post(this::revert);
            return;
        }
        String active = activePluginId();
        if (active == null) {
            return;
        }
        boolean applied = themeName(active).equals(Theme.getCurrentThemeName());
        String previousKey = prefs.getString(KEY_PREVIOUS, null);
        prefs.edit()
                .remove(KEY_ACTIVE)
                .remove(KEY_PREVIOUS)
                .apply();
        if (!applied) {
            return;
        }
        if (!applyPreviousKey(previousKey)) {
            Theme.applyPreviousTheme();
        }
    }

    private boolean applyPreviousKey(String previousKey) {
        if (previousKey == null) {
            return false;
        }
        Theme.ThemeInfo previous = Theme.getTheme(previousKey);
        if (previous == null) {
            return false;
        }
        Theme.applyTheme(previous);
        return true;
    }

    public boolean isAppearanceActive(String pluginId) {
        String active = prefs.getString(KEY_ACTIVE_APPEARANCE, null);
        return pluginId != null
                && pluginId.equals(active)
                && appearanceName(pluginId).equals(Theme.getCurrentThemeName());
    }

    public void applyAppearance(String pluginId, String name, PluginTheme theme, Callback callback) {
        if (!isMainThread()) {
            mainHandler.post(() -> applyAppearance(pluginId, name, theme, callback));
            return;
        }
        if (runtime.isSafeMode()) {
            callback.onResult(false, "Safe mode is on; appearances are not applied");
            return;
        }
        if (previewPluginId != null) {
            stopPreview();
        }
        File source = appearanceFile(pluginId);
        try {
            MappedTheme mapped = ThemeMapper.map(theme);
            writeTheme(source, mapped);
            String previousKey = resolveAppearancePreviousKey(pluginId);
            Theme.ThemeInfo applied = Theme.applyThemeFile(
                    source, appearanceName(pluginId), null, false);
            if (applied == null) {
                callback.onResult(false, "Theme engine rejected the appearance");
                return;
            }
            prefs.edit()
                    .putString(KEY_ACTIVE_APPEARANCE, pluginId)
                    .putString(KEY_APPEARANCE_PREVIOUS, previousKey)
                    .apply();
            callback.onResult(true, null);
        } catch (Exception error) {
            Log.e(TAG, "Cannot apply appearance " + pluginId, error);
            callback.onResult(false, error.getMessage() != null
                    ? error.getMessage() : error.getClass().getSimpleName());
        } finally {
            if (source.exists()) {
                source.delete();
            }
        }
    }

    public void revertAppearance(String pluginId) {
        if (!isMainThread()) {
            mainHandler.post(() -> revertAppearance(pluginId));
            return;
        }
        String active = prefs.getString(KEY_ACTIVE_APPEARANCE, null);
        if (pluginId == null || !pluginId.equals(active)) {
            return;
        }
        boolean applied = appearanceName(pluginId).equals(Theme.getCurrentThemeName());
        String previousKey = prefs.getString(KEY_APPEARANCE_PREVIOUS, null);
        prefs.edit()
                .remove(KEY_ACTIVE_APPEARANCE)
                .remove(KEY_APPEARANCE_PREVIOUS)
                .apply();
        if (!applied) {
            return;
        }
        if (!applyPreviousKey(previousKey)) {
            Theme.applyPreviousTheme();
        }
    }

    private String resolveAppearancePreviousKey(String pluginId) {
        String active = prefs.getString(KEY_ACTIVE_APPEARANCE, null);
        if (pluginId.equals(active)) {
            return prefs.getString(KEY_APPEARANCE_PREVIOUS, Theme.getCurrentTheme().getKey());
        }
        return Theme.getCurrentTheme().getKey();
    }

    private String appearanceName(String pluginId) {
        return APPEARANCE_PREFIX + pluginId;
    }

    private File appearanceFile(String pluginId) {
        return new File(context.getCacheDir(), "appearance-" + safeId(pluginId) + ".attheme");
    }

    private void deleteAppearanceFile(String pluginId) {
        deleteQuietly(new File(ApplicationLoader.getFilesDirFixed(), appearanceName(pluginId) + ".attheme"));
        deleteQuietly(appearanceFile(pluginId));
    }

    public void onPluginDisabled(String pluginId) {
        if (!isMainThread()) {
            mainHandler.post(() -> onPluginDisabled(pluginId));
            return;
        }
        if (pluginId.equals(previewPluginId)) {
            stopPreview();
        }
        if (isActive(pluginId)) {
            revert();
        }
        if (isAppearanceActive(pluginId)) {
            revertAppearance(pluginId);
        }
        removeGeneratedTheme(pluginId);
        deleteAppearanceFile(pluginId);
    }

    public void onPluginUninstalled(String pluginId) {
        if (!isMainThread()) {
            mainHandler.post(() -> onPluginUninstalled(pluginId));
            return;
        }
        onPluginDisabled(pluginId);
        deleteQuietly(previewFile(pluginId));
        deleteQuietly(sourceFile(pluginId));
        deleteAppearanceFile(pluginId);
    }

    private void removeGeneratedTheme(String pluginId) {
        Theme.ThemeInfo generated = Theme.getTheme(themeName(pluginId) + ".attheme");
        if (generated != null) {
            Theme.deleteTheme(generated);
        }
    }

    public void onSafeModeEnabled() {
        stopPreview();
        if (activePluginId() != null) {
            revert();
        }
        String appearance = prefs.getString(KEY_ACTIVE_APPEARANCE, null);
        if (appearance != null) {
            revertAppearance(appearance);
        }
    }

    private void clearPreviewState(String pluginId) {
        previewPluginId = null;
        previewPreviousKey = null;
        File preview = previewFile(pluginId);
        if (preview.exists()) {
            preview.delete();
        }
    }

    public static String themeName(String pluginId) {
        return THEME_PREFIX + pluginId;
    }

    private File sourceFile(String pluginId) {
        return new File(ApplicationLoader.getFilesDirFixed(), "plugin-" + safeId(pluginId) + ".attheme");
    }

    private File previewFile(String pluginId) {
        return new File(context.getCacheDir(), "plugin-preview-" + safeId(pluginId) + ".attheme");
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

    private static boolean isMainThread() {
        return Looper.myLooper() == Looper.getMainLooper();
    }

    private static void requireMainThread() {
        if (!isMainThread()) {
            throw new IllegalStateException("Theme preview must run on the main thread");
        }
    }
}
