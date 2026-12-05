package dev.nextgram.plugin.resources;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.ResourceState;

public interface ResourceApplier {

    default boolean validate(AppResources resources, String pluginId) {
        return true;
    }

    void apply(AppResources resources, ResourceState state);

    void reset();
}
