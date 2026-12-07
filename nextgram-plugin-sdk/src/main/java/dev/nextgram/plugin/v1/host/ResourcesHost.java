/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Resource overrides for fonts, sounds, wallpaper, icons, strings, haptics,
 * motion and chrome. Appearance colors stay on {@link AppearanceHost}.
 */
public interface ResourcesHost extends PlatformHost {

    CompletableFuture<Void> apply(AppResources resources);

    void reset();

    boolean isActive();

    ResourceState state();
}
