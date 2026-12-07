/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class UiNodeException extends RuntimeException {

    private final String nodePath;

    public UiNodeException(String message) {
        this(message, "");
    }

    public UiNodeException(String message, String nodePath) {
        super(message);
        this.nodePath = nodePath != null ? nodePath : "";
    }

    public String nodePath() {
        return nodePath;
    }
}
