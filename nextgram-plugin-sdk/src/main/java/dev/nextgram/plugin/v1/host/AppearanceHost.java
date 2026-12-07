/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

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
    int AVATAR_SHAPE_EXTRA_SMALL = 4;
    int AVATAR_SHAPE_SMALL = 5;
    int AVATAR_SHAPE_MEDIUM = 6;
    int AVATAR_SHAPE_LARGE = 7;
    int AVATAR_SHAPE_EXTRA_LARGE = 8;
    int AVATAR_SHAPE_ARCH = 9;
    int AVATAR_SHAPE_LEAF = 10;
    int AVATAR_SHAPE_DIAMOND = 11;
    int AVATAR_SHAPE_PENTAGON = 12;
    int AVATAR_SHAPE_HEXAGON = 13;
    int AVATAR_SHAPE_FLOWER = 14;
    int AVATAR_SHAPE_COOKIE = 15;
    int AVATAR_SHAPE_CLOVER = 16;
    int AVATAR_SHAPE_BURST = 17;

    int PHONE_DISPLAY_DEFAULT = 0;
    int PHONE_DISPLAY_REPLACE = 1;
    int PHONE_DISPLAY_BLUR = 2;
    int PHONE_DISPLAY_HIDE = 3;
    int PHONE_DISPLAY_SPOILER = 4;

    int PHONE_SCOPE_OWN = 1;
    int PHONE_SCOPE_OTHERS = 2;
    int PHONE_SCOPE_ALL = PHONE_SCOPE_OWN | PHONE_SCOPE_OTHERS;

    int MAX_PHONE_REPLACEMENT_LENGTH = 32;

    int blurStrength();

    void setBlurStrength(int strength);

    void resetBlurStrength();

    int avatarShape();

    void setAvatarShape(int shape);

    void resetAvatarShape();

    MainNavigationStyle mainNavigation();

    void setMainNavigation(MainNavigationStyle style);

    void resetMainNavigation();

    int phoneDisplayMode();

    int phoneDisplayScope();

    String phoneDisplayReplacement();

    void setPhoneDisplay(int mode, int scope, String replacement);

    void resetPhoneDisplay();

    CompletableFuture<Void> applyTheme(AppearanceTheme theme);

    void resetTheme();

    boolean hasTheme();

    int themeColor(String token, int fallback);

    int customColor(String key, int fallback);

    void applyPalette(AppearancePalette palette);

    void resetPalette();

    boolean hasPalette();
}
