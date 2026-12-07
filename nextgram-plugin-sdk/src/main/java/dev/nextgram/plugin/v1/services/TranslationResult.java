/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.services;

import java.util.Objects;

public final class TranslationResult {

    private final String text;
    private final String detectedLanguage;

    public TranslationResult(String text, String detectedLanguage) {
        this.text = Objects.requireNonNull(text, "text");
        this.detectedLanguage = detectedLanguage;
    }

    public String text() {
        return text;
    }

    public String detectedLanguage() {
        return detectedLanguage;
    }
}
