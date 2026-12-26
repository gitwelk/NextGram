package dev.nextgram.plugin.host;

import android.content.Context;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;

public final class DeletedMessagesHostImpl implements DeletedMessagesHost {

    private final GhostStore store;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final String pluginId;

    public DeletedMessagesHostImpl(
            Context context,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.store = new GhostStore(context, pluginId);
        if (this.store.enabled()) {
            GhostRuntime.register(this.store);
        }
    }

    @Override
    public GhostConfig config() {
        permissions.require(Permissions.MESSAGES_DELETED);
        return store.config();
    }

    @Override
    public void configure(GhostConfig config) {
        permissions.require(Permissions.MESSAGES_DELETED);
        store.setConfig(config);
        GhostRuntime.register(store);
        audit("deleted.configure", config != null && config.enabled() ? "enabled" : "disabled");
    }

    @Override
    public GhostStats stats() {
        permissions.require(Permissions.MESSAGES_DELETED);
        return store.stats();
    }

    @Override
    public List<GhostMessage> list(int account, long dialogId, int offset, int limit) {
        permissions.require(Permissions.MESSAGES_DELETED);
        return store.list(account, dialogId, offset, limit);
    }

    @Override
    public List<GhostMessage> search(int account, String query, int offset, int limit) {
        permissions.require(Permissions.MESSAGES_DELETED);
        return store.search(account, query, offset, limit);
    }

    @Override
    public CompletableFuture<Void> delete(int account, long dialogId, int messageId) {
        permissions.require(Permissions.MESSAGES_DELETED);
        audit("deleted.delete", "requested");
        return store.delete(account, dialogId, messageId);
    }

    @Override
    public CompletableFuture<Void> clear() {
        permissions.require(Permissions.MESSAGES_DELETED);
        audit("deleted.clear", "requested");
        return store.clear();
    }

    public void close() {
        GhostRuntime.unregister(store);
        store.close();
    }

    public void onPermissionRevoked(String permission) {
        if (Permissions.MESSAGES_DELETED.equals(permission)) {
            GhostRuntime.unregister(store);
        }
    }

    private void audit(String action, String result) {
        if (audit != null) {
            audit.record(pluginId, action, -1, 0, 0, new int[0], result,
                    System.currentTimeMillis());
        }
    }
}
