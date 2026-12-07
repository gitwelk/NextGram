/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.services;

import java.util.Objects;

public final class TranslationRequest {

    private final String text;
    private final String targetLanguage;
    private final String sourceLanguage;

    public TranslationRequest(String text, String targetLanguage, String sourceLanguage) {
        this.text = Objects.requireNonNull(text, "text");
        this.targetLanguage = Objects.requireNonNull(targetLanguage, "targetLanguage");
        this.sourceLanguage = sourceLanguage;
    }

    public String text() {
        return text;
    }

    public String targetLanguage() {
        return targetLanguage;
    }

    public String sourceLanguage() {
        return sourceLanguage;
    }
}
