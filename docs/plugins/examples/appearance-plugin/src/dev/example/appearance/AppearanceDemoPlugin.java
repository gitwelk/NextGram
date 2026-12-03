package dev.example.appearance;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;

public final class AppearanceDemoPlugin extends AbstractNextGramPlugin {

    private AppearanceHost appearance;

    @Override
    public void onLoad(PluginContext context) {
        appearance = context.require(AppearanceHost.class);
    }

    @Override
    public void onStart() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.DARK)
                .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF0B1017)
                .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, 0xFF080C12)
                .color(AppearancePalette.ACTION_BAR_BACKGROUND, 0xFF101821)
                .color(AppearancePalette.ACTION_BAR_TEXT, 0xFFF2F6FA)
                .color(AppearancePalette.CHAT_BACKGROUND, 0xFF0B1017)
                .color(AppearancePalette.CHAT_BUBBLE_IN, 0xFF1A2430)
                .color(AppearancePalette.CHAT_BUBBLE_OUT, 0xFF2F6FED)
                .color(AppearancePalette.TEXT_PRIMARY, 0xFFF2F6FA)
                .color(AppearancePalette.TEXT_SECONDARY, 0xFF8C9AAB)
                .color(AppearancePalette.ACCENT, 0xFF6D9BFF)
                .color(AppearancePalette.DIVIDER, 0xFF1C2836)
                .color(AppearancePalette.LINK, 0xFF6D9BFF)
                .color(AppearancePalette.BUTTON_BACKGROUND, 0xFF2F6FED)
                .color(AppearancePalette.BUTTON_TEXT, 0xFFFFFFFF)
                .rawColor("windowBackgroundWhite", 0xFF0B1017)
                .rawColor("chat_wallpaper", 0xFF080C12)
                .customColor("demo.surface", 0xFF16202B)
                .customColor("demo.accent", 0xFF6D9BFF)
                .build();
        appearance.applyTheme(theme);
    }

    @Override
    public void onUnload() {
        if (appearance != null && appearance.hasTheme()) {
            appearance.resetTheme();
        }
    }
}
