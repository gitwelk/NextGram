package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.LocationRequest;
import dev.nextgram.plugin.v1.capabilities.LocationSnapshot;

public interface Location {

    CompletableFuture<LocationSnapshot> lastKnown();

    CompletableFuture<LocationSnapshot> requestCurrent(LocationRequest request);
}
