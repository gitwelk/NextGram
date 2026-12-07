/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * User-picked font file imported by the host. The host owns the stored copy,
 * validates it and applies it to the process-wide UI typefaces.
 */
public interface FontHost extends PlatformHost {

    long MAX_FONT_BYTES = 8L * 1024 * 1024;

    CompletableFuture<Void> applyFromUri(String contentUri);

    CompletableFuture<Void> restore();

    void clear();

    boolean hasStoredFont();
}
