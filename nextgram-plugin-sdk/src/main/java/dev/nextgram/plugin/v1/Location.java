/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.LocationRequest;
import dev.nextgram.plugin.v1.capabilities.LocationSnapshot;

public interface Location {

    CompletableFuture<LocationSnapshot> lastKnown();

    CompletableFuture<LocationSnapshot> requestCurrent(LocationRequest request);
}
