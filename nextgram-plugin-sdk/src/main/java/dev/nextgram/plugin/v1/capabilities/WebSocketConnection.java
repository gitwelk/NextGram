/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.concurrent.CompletableFuture;

public interface WebSocketConnection {

    String id();

    WebSocketState state();

    CompletableFuture<Void> sendText(String text);

    CompletableFuture<Void> sendBinary(byte[] data);

    CompletableFuture<Void> close(int code, String reason);
}
