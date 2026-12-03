package dev.nextgram.plugin.v1.host;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Appearance controls that are not tied to a color theme.
 */
public interface AppearanceHost extends PlatformHost {

    int DEFAULT_BLUR_STRENGTH = 50;
    int MIN_BLUR_STRENGTH = 1;
    int MAX_BLUR_STRENGTH = 100;

    int blurStrength();

    void setBlurStrength(int strength);

    void resetBlurStrength();
}
