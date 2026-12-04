package dev.nextgram.plugin.internal;

public interface ThemeFacade {

    int color(String key, int fallback);

    boolean isDark();

    void onThemeChanged();
}
