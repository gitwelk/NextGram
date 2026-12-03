package dev.nextgram.plugin.v1.host;

import dev.nextgram.plugin.v1.PlatformHost;

import java.util.concurrent.CompletableFuture;

/**
 * Appearance controls, including blur, avatar shape and code-plugin themes.
 */
public interface AppearanceHost extends PlatformHost {

    int DEFAULT_BLUR_STRENGTH = 50;
    int MIN_BLUR_STRENGTH = 1;
    int MAX_BLUR_STRENGTH = 100;

    int AVATAR_SHAPE_CIRCLE = 0;
    int AVATAR_SHAPE_SQUIRCLE = 1;
    int AVATAR_SHAPE_ROUNDED = 2;
    int AVATAR_SHAPE_SQUARE = 3;

    int blurStrength();

    void setBlurStrength(int strength);

    void resetBlurStrength();

    int avatarShape();

    void setAvatarShape(int shape);

    void resetAvatarShape();

    CompletableFuture<Void> applyTheme(AppearanceTheme theme);

    void resetTheme();

    boolean hasTheme();

    int themeColor(String token, int fallback);

    int customColor(String key, int fallback);

    void applyPalette(AppearancePalette palette);

    void resetPalette();

    boolean hasPalette();
}
