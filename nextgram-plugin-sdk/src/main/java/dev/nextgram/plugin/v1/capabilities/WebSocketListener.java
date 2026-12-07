/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public interface WebSocketListener {

    default void onOpen(WebSocketConnection connection) {
    }

    default void onText(WebSocketConnection connection, String text) {
    }

    default void onBinary(WebSocketConnection connection, byte[] data) {
    }

    default void onClosed(WebSocketConnection connection, int code, String reason) {
    }

    default void onFailure(WebSocketConnection connection, String code, String message) {
    }
}
