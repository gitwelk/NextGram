package dev.nextgram.plugin.host;

import org.telegram.messenger.MessageObject;

import java.util.List;
import java.util.function.Consumer;

import dev.nextgram.plugin.v1.capabilities.MessageActionLinks;
import dev.nextgram.plugin.v1.events.MessageActionEvent;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class PluginActionLinks {

    private PluginActionLinks() {
    }

    public static boolean handle(MessageObject message, String url) {
        if (message == null) {
            return MessageActionLinks.isActionUrl(url);
        }
        return handle(url, message.isOut(), ref -> publish(message, ref));
    }

    static boolean handle(
            String url, boolean outgoing, Consumer<MessageActionLinks.Ref> dispatcher) {
        if (!MessageActionLinks.isActionUrl(url)) {
            return false;
        }
        MessageActionLinks.Ref ref = MessageActionLinks.parse(url);
        if (ref == null || !outgoing) {
            return true;
        }
        dispatcher.accept(ref);
        return true;
    }

    private static void publish(MessageObject message, MessageActionLinks.Ref ref) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        InstalledPlugin descriptor = runtime.installedPlugin(ref.pluginId());
        if (descriptor == null || !descriptor.enabled()
                || runtime.pluginContext(ref.pluginId()) == null) {
            return;
        }
        runtime.eventBus().publishTo(ref.pluginId(), new MessageActionEvent(
                message.currentAccount,
                message.getDialogId(),
                message.getId(),
                ref.pluginId(),
                ref.actionId(),
                ref.data(),
                System.currentTimeMillis()));
    }

    static String actionLinksError(String pluginId, List<MessageEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return null;
        }
        for (MessageEntity entity : entities) {
            if (entity == null || entity.url() == null
                    || !MessageActionLinks.isActionUrl(entity.url())) {
                continue;
            }
            MessageActionLinks.Ref ref = MessageActionLinks.parse(entity.url());
            if (ref == null || pluginId == null || !pluginId.equals(ref.pluginId())) {
                return CapabilityValidation.E_INVALID_ARGUMENT
                        + ": action links must use the owning plugin id and a valid format";
            }
        }
        return null;
    }
}
