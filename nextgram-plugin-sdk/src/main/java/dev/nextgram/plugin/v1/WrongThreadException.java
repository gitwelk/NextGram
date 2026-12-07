/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public final class WrongThreadException extends RuntimeException {

    public WrongThreadException(String message) {
        super(message);
    }
}
