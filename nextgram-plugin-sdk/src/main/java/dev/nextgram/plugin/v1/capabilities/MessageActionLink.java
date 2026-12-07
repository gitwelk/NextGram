/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.Objects;

public final class MessageActionLink {

    private final String actionId;
    private final String label;
    private final String data;

    public MessageActionLink(String actionId, String label, String data) {
        this.actionId = Objects.requireNonNull(actionId, "actionId");
        this.label = Objects.requireNonNull(label, "label");
        this.data = data != null ? data : "";
    }

    public String actionId() {
        return actionId;
    }

    public String label() {
        return label;
    }

    public String data() {
        return data;
    }
}
