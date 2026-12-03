package dev.nextgram.plugin.host;

import org.telegram.messenger.AvatarShape;
import org.telegram.messenger.BlurIntensity;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.ThemeBase;
import dev.nextgram.plugin.theme.ThemeColorUtil;
import dev.nextgram.plugin.theme.ThemeTokens;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;

final class AppearanceHostImpl implements AppearanceHost {

    private final PluginRuntime runtime;
    private final String pluginId;
    private final PluginPermissions permissions;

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
    }

    @Override
    public void resetAvatarShape() {
        permissions.require(Permissions.UI_APPEARANCE);
        AvatarShape.reset(pluginId);
    }

    @Override
    public void applyPalette(AppearancePalette palette) {
        permissions.require(Permissions.UI_APPEARANCE);
        if (palette == null) {
            throw new IllegalArgumentException("Palette is required");
        }
        Map<String, String> colors = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : palette.colors().entrySet()) {
            if (!ThemeTokens.isKnown(entry.getKey())) {
                throw new IllegalArgumentException("Unknown palette token: " + entry.getKey());
            }
            colors.put(entry.getKey(), ThemeColorUtil.toHex(entry.getValue()));
        }
        InstalledPlugin installed = runtime.registry().get(pluginId);
        String name = installed != null ? installed.name() : pluginId;
        PluginTheme theme = PluginTheme.of(pluginId, name, base(palette.base()), colors);
        runtime.themeRuntime().applyAppearance(pluginId, name, theme, (success, error) -> {
        });
    }

    @Override
    public void resetPalette() {
        permissions.require(Permissions.UI_APPEARANCE);
        runtime.themeRuntime().revertAppearance(pluginId);
    }

    @Override
    public boolean hasPalette() {
        permissions.require(Permissions.UI_APPEARANCE);
        return runtime.themeRuntime().isAppearanceActive(pluginId);
    }

    private static ThemeBase base(AppearancePalette.Base base) {
        if (base == AppearancePalette.Base.DARK) {
            return ThemeBase.DARK;
        }
        if (base == AppearancePalette.Base.AMOLED) {
            return ThemeBase.AMOLED;
        }
        return ThemeBase.LIGHT;
    }
}
