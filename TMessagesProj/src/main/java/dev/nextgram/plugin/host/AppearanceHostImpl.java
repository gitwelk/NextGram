package dev.nextgram.plugin.host;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.AvatarShape;
import org.telegram.messenger.BlurIntensity;
import org.telegram.messenger.MainNavigationAppearance;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.PhonePrivacy;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;

final class AppearanceHostImpl implements AppearanceHost {

    private final PluginRuntime runtime;
    private final String pluginId;
    private final PluginPermissions permissions;
    private boolean closed;

    AppearanceHostImpl(PluginRuntime runtime, String pluginId, PluginPermissions permissions) {
        this.runtime = runtime;
        this.pluginId = pluginId;
        this.permissions = permissions;
    }

    @Override
    public int blurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        return BlurIntensity.strength();
    }

    @Override
    public void setBlurStrength(int strength) {
        permissions.require(Permissions.UI_APPEARANCE);
        BlurIntensity.setStrength(pluginId, strength);
    }

    @Override
    public void resetBlurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        BlurIntensity.reset(pluginId);
    }

    @Override
    public int avatarShape() {
        permissions.require(Permissions.UI_APPEARANCE);
        return AvatarShape.shape();
    }

    @Override
    public void setAvatarShape(int shape) {
        permissions.require(Permissions.UI_APPEARANCE);
        AvatarShape.setShape(pluginId, shape);
        refreshAvatarShape();
    }

    @Override
    public void resetAvatarShape() {
        permissions.require(Permissions.UI_APPEARANCE);
        AvatarShape.reset(pluginId);
        refreshAvatarShape();
    }

    private static void refreshAvatarShape() {
        AndroidUtilities.runOnUIThread(() -> ThemeBind.updateAll(true, null));
    }

    @Override
    public MainNavigationStyle mainNavigation() {
        permissions.require(Permissions.UI_APPEARANCE);
        return MainNavigationAppearance.style();
    }

    @Override
    public synchronized void setMainNavigation(MainNavigationStyle style) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (closed) {
            throw new IllegalStateException("Plugin context is closed");
        }
        MainNavigationAppearance.apply(pluginId, Objects.requireNonNull(style));
    }

    @Override
    public synchronized void resetMainNavigation() {
        permissions.require(Permissions.UI_APPEARANCE);
        if (!closed) {
            clearMainNavigation();
        }
    }

    synchronized void clearMainNavigation() {
        MainNavigationAppearance.reset(pluginId);
    }

    synchronized void close() {
        closed = true;
        clearMainNavigation();
    }

    @Override
    public int phoneDisplayMode() {
        permissions.require(Permissions.UI_APPEARANCE);
        return PhonePrivacy.mode();
    }

    @Override
    public int phoneDisplayScope() {
        permissions.require(Permissions.UI_APPEARANCE);
        return PhonePrivacy.scope();
    }

    @Override
    public String phoneDisplayReplacement() {
        permissions.require(Permissions.UI_APPEARANCE);
        return PhonePrivacy.replacement();
    }

    @Override
    public void setPhoneDisplay(int mode, int scope, String replacement) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (mode < PHONE_DISPLAY_DEFAULT || mode > PHONE_DISPLAY_SPOILER) {
            throw new IllegalArgumentException("Unknown phone display mode");
        }
        if ((scope & PHONE_SCOPE_ALL) == 0) {
            throw new IllegalArgumentException("Unknown phone display scope");
        }
        PhonePrivacy.set(pluginId, mode, scope, replacement);
        refreshPhoneDisplay();
    }

    @Override
    public void resetPhoneDisplay() {
        permissions.require(Permissions.UI_APPEARANCE);
        PhonePrivacy.reset(pluginId);
        refreshPhoneDisplay();
    }

    private static void refreshPhoneDisplay() {
        AndroidUtilities.runOnUIThread(() -> ThemeBind.updateAll(true, null));
    }

    @Override
    public CompletableFuture<Void> applyTheme(AppearanceTheme theme) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (theme == null) {
            throw new IllegalArgumentException("Theme is required");
        }
        return runtime.appearanceRuntime().apply(pluginId, theme);
    }

    @Override
    public void resetTheme() {
        permissions.require(Permissions.UI_APPEARANCE);
        runtime.appearanceRuntime().resetIfActive(pluginId);
    }

    @Override
    public boolean hasTheme() {
        permissions.require(Permissions.UI_APPEARANCE);
        return runtime.appearanceRuntime().isActive(pluginId);
    }

    @Override
    public int themeColor(String token, int fallback) {
        return runtime.appearanceRuntime().themeColor(token, fallback);
    }

    @Override
    public int customColor(String key, int fallback) {
        return runtime.appearanceRuntime().customColor(pluginId, key, fallback);
    }

    @Override
    public void applyPalette(AppearancePalette palette) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (palette == null) {
            throw new IllegalArgumentException("Palette is required");
        }
        AppearanceTheme.Builder builder = AppearanceTheme.builder(base(palette.base()));
        for (Map.Entry<String, Integer> entry : palette.colors().entrySet()) {
            builder.color(entry.getKey(), entry.getValue());
        }
        runtime.appearanceRuntime().apply(pluginId, builder.build());
    }

    @Override
    public void resetPalette() {
        resetTheme();
    }

    @Override
    public boolean hasPalette() {
        return hasTheme();
    }

    private static AppearanceTheme.Base base(AppearancePalette.Base base) {
        if (base == AppearancePalette.Base.DARK) {
            return AppearanceTheme.Base.DARK;
        }
        if (base == AppearancePalette.Base.AMOLED) {
            return AppearanceTheme.Base.AMOLED;
        }
        return AppearanceTheme.Base.LIGHT;
    }
}
