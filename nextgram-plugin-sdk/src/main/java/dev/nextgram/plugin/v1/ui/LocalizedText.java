/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Objects;
import java.util.function.Function;

/**
 * Text with an optional localization key. The host resolves the key through the
 * plugin's {@code i18n/<locale>.json} and falls back to {@link #fallback()}.
 */
public final class LocalizedText {

    private final String key;
    private final String fallback;

    private LocalizedText(String key, String fallback) {
        this.key = key;
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    public static LocalizedText of(String text) {
        return new LocalizedText(null, text);
    }

    public static LocalizedText key(String key, String fallback) {
        return new LocalizedText(Objects.requireNonNull(key, "key"), fallback);
    }

    public String key() {
        return key;
    }

    public String fallback() {
        return fallback;
    }

    public String resolve(Function<String, String> resolver) {
        if (key != null) {
            String localized = resolver.apply(key);
            if (localized != null) {
                return localized;
            }
        }
        return fallback;
    }
}
