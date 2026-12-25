/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;

public final class FakeAppearanceHost implements AppearanceHost {

    private final PluginPermissions permissions;
    private int blurStrength = DEFAULT_BLUR_STRENGTH;
    private int avatarShape = AVATAR_SHAPE_CIRCLE;
    private MainNavigationStyle mainNavigation = MainNavigationStyle.DEFAULT;
    private int phoneDisplayMode = PHONE_DISPLAY_DEFAULT;
    private int phoneDisplayScope = PHONE_SCOPE_ALL;
    private String phoneDisplayReplacement = "";
    private AppearanceTheme activeTheme;
    private final Map<String, Integer> customColors = new LinkedHashMap<>();

    public FakeAppearanceHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public AppearanceTheme activeTheme() {
        return activeTheme;
    }

    @Override
    public int blurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        return blurStrength;
    }

    @Override
    public void setBlurStrength(int strength) {
        permissions.require(Permissions.UI_APPEARANCE);
        this.blurStrength = Math.max(MIN_BLUR_STRENGTH, Math.min(MAX_BLUR_STRENGTH, strength));
    }

    @Override
    public void resetBlurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        this.blurStrength = DEFAULT_BLUR_STRENGTH;
    }

    @Override
    public int avatarShape() {
        permissions.require(Permissions.UI_APPEARANCE);
        return avatarShape;
    }

    @Override
    public void setAvatarShape(int shape) {
        permissions.require(Permissions.UI_APPEARANCE);
        this.avatarShape = shape;
    }

    @Override
    public void resetAvatarShape() {
        permissions.require(Permissions.UI_APPEARANCE);
        this.avatarShape = AVATAR_SHAPE_CIRCLE;
    }

    @Override
    public MainNavigationStyle mainNavigation() {
        permissions.require(Permissions.UI_APPEARANCE);
        return mainNavigation;
    }

    @Override
    public void setMainNavigation(MainNavigationStyle style) {
        permissions.require(Permissions.UI_APPEARANCE);
        this.mainNavigation = style != null ? style : MainNavigationStyle.DEFAULT;
    }

    @Override
    public void resetMainNavigation() {
        permissions.require(Permissions.UI_APPEARANCE);
        this.mainNavigation = MainNavigationStyle.DEFAULT;
    }

    @Override
    public int phoneDisplayMode() {
        permissions.require(Permissions.UI_APPEARANCE);
        return phoneDisplayMode;
    }

    @Override
    public int phoneDisplayScope() {
        permissions.require(Permissions.UI_APPEARANCE);
        return phoneDisplayScope;
    }

    @Override
    public String phoneDisplayReplacement() {
        permissions.require(Permissions.UI_APPEARANCE);
        return phoneDisplayReplacement;
    }

    @Override
    public void setPhoneDisplay(int mode, int scope, String replacement) {
        permissions.require(Permissions.UI_APPEARANCE);
        this.phoneDisplayMode = mode;
        this.phoneDisplayScope = scope;
        this.phoneDisplayReplacement = replacement != null ? replacement : "";
    }

    @Override
    public void resetPhoneDisplay() {
        permissions.require(Permissions.UI_APPEARANCE);
        this.phoneDisplayMode = PHONE_DISPLAY_DEFAULT;
        this.phoneDisplayScope = PHONE_SCOPE_ALL;
        this.phoneDisplayReplacement = "";
    }

    @Override
    public CompletableFuture<Void> applyTheme(AppearanceTheme theme) {
        permissions.require(Permissions.UI_APPEARANCE);
        this.activeTheme = theme;
        this.customColors.clear();
        if (theme != null) {
            this.customColors.putAll(theme.customColors());
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void resetTheme() {
        permissions.require(Permissions.UI_APPEARANCE);
        this.activeTheme = null;
        this.customColors.clear();
    }

    @Override
    public boolean hasTheme() {
        permissions.require(Permissions.UI_APPEARANCE);
        return activeTheme != null;
    }

    @Override
    public int themeColor(String token, int fallback) {
        if (activeTheme != null && activeTheme.colors().containsKey(token)) {
            return activeTheme.colors().get(token);
        }
        return fallback;
    }

    @Override
    public int customColor(String key, int fallback) {
        return customColors.getOrDefault(key, fallback);
    }

    @Override
    public void applyPalette(AppearancePalette palette) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (palette == null) {
            return;
        }
        AppearanceTheme.Base base = AppearanceTheme.Base.valueOf(palette.base().name());
        AppearanceTheme.Builder builder = AppearanceTheme.builder(base);
        for (Map.Entry<String, Integer> entry : palette.colors().entrySet()) {
            builder.color(entry.getKey(), entry.getValue());
        }
        applyTheme(builder.build());
    }

    @Override
    public void resetPalette() {
        resetTheme();
    }

    @Override
    public boolean hasPalette() {
        return hasTheme();
    }
}
