/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public enum PluginKind {
    CODE("code"),
    SCRIPT("script"),
    HYBRID("hybrid");

    private final String manifestValue;

    PluginKind(String manifestValue) {
        this.manifestValue = manifestValue;
    }

    public String manifestValue() {
        return manifestValue;
    }

    public boolean hasDexPayload() {
        return this == CODE || this == HYBRID;
    }

    public boolean hasScriptPayload() {
        return this == SCRIPT || this == HYBRID;
    }

    public boolean isTrustedCode() {
        return this == CODE || this == HYBRID;
    }

    public static PluginKind fromManifest(String value) {
        if (value == null) {
            return null;
        }
        if ("java".equals(value)) {
            return CODE;
        }
        if ("ts".equals(value)) {
            return SCRIPT;
        }
        for (PluginKind kind : values()) {
            if (kind.manifestValue.equals(value)) {
                return kind;
            }
        }
        return null;
    }
}
