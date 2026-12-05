package dev.nextgram.plugin.host;

import java.util.Objects;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.android.DeclarativeOverlay;
import dev.nextgram.plugin.v1.android.OverlayHandle;
import dev.nextgram.plugin.v1.android.OverlayHost;
import dev.nextgram.plugin.v1.android.OverlaySpec;

public final class PluginOverlaysImpl implements OverlayHost {

    private final String pluginId;
    private final PluginPermissions permissions;

    public PluginOverlaysImpl(
            PluginContext pluginContext,
            PluginPermissions permissions
    ) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.pluginId = Objects.requireNonNull(pluginContext, "pluginContext").info().id();
    }

    @Override
    public OverlayHandle show(OverlaySpec spec, DeclarativeOverlay overlay) {
        permissions.require(Permissions.UI_OVERLAY);
        PluginOverlayRuntime runtimeOverlays = PluginOverlayRuntime.peek();
        if (runtimeOverlays == null) {
            throw new IllegalStateException("PluginRuntime is not installed");
        }
        runtimeOverlays.overlays().add(pluginId, spec, overlay);
        return new Handle(spec.id());
    }

    @Override
    public int count() {
        PluginOverlayRuntime runtimeOverlays = PluginOverlayRuntime.peek();
        return runtimeOverlays != null ? runtimeOverlays.overlays().count(pluginId) : 0;
    }

    private final class Handle implements OverlayHandle {
        private final String overlayId;
        private boolean active = true;

        private Handle(String overlayId) {
            this.overlayId = overlayId;
        }

        @Override
        public String id() {
            return overlayId;
        }

        @Override
        public void update() {
            if (!active) {
                return;
            }
            PluginOverlayRuntime runtimeOverlays = PluginOverlayRuntime.peek();
            if (runtimeOverlays != null) {
                runtimeOverlays.requestUpdate(pluginId, overlayId);
            }
        }

        @Override
        public synchronized void dismiss() {
            if (!active) {
                return;
            }
            active = false;
            PluginOverlayRuntime runtimeOverlays = PluginOverlayRuntime.peek();
            if (runtimeOverlays != null) {
                runtimeOverlays.dismiss(pluginId, overlayId);
            }
        }

        @Override
        public synchronized boolean isVisible() {
            return active;
        }
    }
}
