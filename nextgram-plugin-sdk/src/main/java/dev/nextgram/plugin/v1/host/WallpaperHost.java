/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Chat wallpaper imported from a user-picked image. The host owns the stored copy,
 * decodes it and applies the blur independently of {@link AppearanceHost} blur.
 */
public interface WallpaperHost extends PlatformHost {

    int DEFAULT_BLUR = 1;
    int MIN_BLUR = 1;
    int MAX_BLUR = 100;

    CompletableFuture<Void> applyFromUri(String contentUri, int blur);

    CompletableFuture<Void> restore(int blur);

    CompletableFuture<Void> setBlur(int blur);

    void clear();

    boolean hasStoredWallpaper();

    int blur();
}
