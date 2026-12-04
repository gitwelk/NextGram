package dev.nextgram.plugin.host;

import java.util.Objects;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.android.PluginScreenFactory;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.Screens;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;

public final class PluginScreensImpl implements Screens {

    private final PluginPermissions permissions;
    private final String pluginId;

    public PluginScreensImpl(
            PluginRuntime runtime,
            PluginContext pluginContext,
            PluginPermissions permissions
    ) {
        Objects.requireNonNull(runtime, "runtime");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.pluginId = Objects.requireNonNull(pluginContext, "pluginContext").info().id();
    }

    @Override
    public Registration replace(ScreenKey key, PluginScreenFactory factory) {
        if (key == null) {
            throw new IllegalArgumentException("Screen key is required");
        }
        if (factory == null) {
            throw new IllegalArgumentException("Screen factory is required");
        }
        permissions.require(Permissions.UI_SCREENS);
        for (String permission : PluginScreenCatalogue.screenPermissions(key)) {
            permissions.require(permission);
        }
        PluginScreenRuntime runtime = screenRuntime();
        runtime.screens().register(pluginId, key, factory);
        String contributionId = pluginId + "/screen/" + key.id();
        return new ScreenRegistration(key, contributionId);
    }

    @Override
    public Registration replace(ScreenKey key, dev.nextgram.plugin.v1.android.DeclarativeScreen screen) {
        if (screen == null) {
            throw new IllegalArgumentException("Screen is required");
        }
        return replace(key, () -> new dev.nextgram.plugin.ui.DeclarativeScreenAdapter(screen));
    }

    @Override
    public Registration addSlot(SlotKey key, dev.nextgram.plugin.v1.android.DeclarativeSlot slot) {
        if (slot == null) {
            throw new IllegalArgumentException("Slot is required");
        }
        return addSlot(key, new dev.nextgram.plugin.ui.DeclarativeSlotAdapter(slot));
    }

    @Override
    public Registration addSlot(SlotKey key, SlotContribution contribution) {
        if (key == null) {
            throw new IllegalArgumentException("Slot key is required");
        }
        if (contribution == null) {
            throw new IllegalArgumentException("Slot contribution is required");
        }
        for (String permission : PluginScreenCatalogue.slotPermissions(key)) {
            permissions.require(permission);
        }
        PluginScreenRuntime runtime = screenRuntime();
        runtime.slots().add(pluginId, key, contribution);
        String contributionId = pluginId + "/slot/" + key.id() + "/" + contribution.id();
        return new SlotRegistration(key, contribution.id(), contributionId);
    }

    @Override
    public boolean isReplaced(ScreenKey key) {
        if (key == null) {
            return false;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()
                || !permissions.isGranted(Permissions.UI_SCREENS)) {
            return false;
        }
        PluginScreenRegistry.Provider provider = runtime.screens().provider(key);
        return provider != null && pluginId.equals(provider.pluginId());
    }

    private PluginScreenRuntime screenRuntime() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null) {
            throw new IllegalStateException("PluginRuntime is not installed");
        }
        return runtime;
    }

    private final class ScreenRegistration implements Registration {
        private final ScreenKey key;
        private final String contributionId;
        private boolean active = true;

        private ScreenRegistration(ScreenKey key, String contributionId) {
            this.key = key;
            this.contributionId = contributionId;
        }

        @Override
        public synchronized void close() {
            if (!active) {
                return;
            }
            active = false;
            PluginScreenRuntime runtime = PluginScreenRuntime.peek();
            if (runtime != null) {
                runtime.screens().remove(pluginId, key);
            }
        }

        @Override
        public synchronized boolean isActive() {
            return active;
        }

        @Override
        public String contributionId() {
            return contributionId;
        }
    }

    private final class SlotRegistration implements Registration {
        private final SlotKey key;
        private final String slotContributionId;
        private final String contributionId;
        private boolean active = true;

        private SlotRegistration(SlotKey key, String slotContributionId, String contributionId) {
            this.key = key;
            this.slotContributionId = slotContributionId;
            this.contributionId = contributionId;
        }

        @Override
        public synchronized void close() {
            if (!active) {
                return;
            }
            active = false;
            PluginScreenRuntime runtime = PluginScreenRuntime.peek();
            if (runtime != null) {
                runtime.slots().remove(pluginId, key, slotContributionId);
            }
        }

        @Override
        public synchronized boolean isActive() {
            return active;
        }

        @Override
        public String contributionId() {
            return contributionId;
        }
    }
}
