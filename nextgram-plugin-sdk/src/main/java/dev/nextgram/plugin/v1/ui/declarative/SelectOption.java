/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class SelectOption {

    private final String value;
    private final String label;

    public SelectOption(String value, String label) {
        this.value = value != null ? value : "";
        this.label = label != null ? label : "";
    }

    public String value() {
        return value;
    }

    public String label() {
        return label;
    }
}
