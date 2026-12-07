/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.WebSocketConnection;
import dev.nextgram.plugin.v1.capabilities.WebSocketRequest;

public interface WebSockets {

    int MAX_CONNECTIONS = 2;
    int MAX_MESSAGE_BYTES = 1024 * 1024;
    int MAX_QUEUED_MESSAGES = 64;
    long MAX_QUEUED_BYTES = 4L * 1024 * 1024;

    CompletableFuture<WebSocketConnection> connect(WebSocketRequest request);
}
