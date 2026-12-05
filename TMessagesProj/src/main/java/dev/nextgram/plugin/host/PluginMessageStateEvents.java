package dev.nextgram.plugin.host;

import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.events.MessagePinnedEvent;
import dev.nextgram.plugin.v1.events.MessageReactionEvent;
import dev.nextgram.plugin.v1.events.MessageReadEvent;

public final class PluginMessageStateEvents {

    private static final PluginUpdateGate gate = new PluginUpdateGate();
    private static final int MAX_REACTIONS_PER_UPDATE = 10;
    private static final int MAX_IDS_PER_EVENT = 100;

    private PluginMessageStateEvents() {
    }

    public static void reaction(
            int account,
            long dialogId,
            int messageId,
            TLRPC.MessageReactions reactions) {
        if (reactions == null || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!gate.allowReaction(account, dialogId, messageId, fingerprint(reactions), now)) {
            return;
        }
        List<TLRPC.MessagePeerReaction> recent = reactions.recent_reactions;
        if (recent != null && !recent.isEmpty()) {
            int emitted = 0;
            for (TLRPC.MessagePeerReaction peerReaction : recent) {
                if (peerReaction == null || emitted >= MAX_REACTIONS_PER_UPDATE) {
                    break;
                }
                long senderId = peerReaction.peer_id != null
                        ? MessageObject.getPeerId(peerReaction.peer_id)
                        : 0;
                runtime.publish(new MessageReactionEvent(
                        account,
                        dialogId,
                        messageId,
                        reactionText(peerReaction.reaction),
                        senderId,
                        now));
                emitted++;
            }
            return;
        }
        runtime.publish(new MessageReactionEvent(
                account,
                dialogId,
                messageId,
                aggregateReaction(reactions),
                0,
                now));
    }

    public static void pinned(
            int account,
            long dialogId,
            List<Integer> messageIds,
            boolean pinned,
            int pts) {
        if (messageIds == null || messageIds.isEmpty() || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        long now = System.currentTimeMillis();
        int emitted = 0;
        for (Integer messageId : messageIds) {
            if (messageId == null || emitted >= MAX_IDS_PER_EVENT) {
                continue;
            }
            if (!gate.allowPinned(account, dialogId, messageId, pinned, pts)) {
                continue;
            }
            runtime.publish(new MessagePinnedEvent(account, dialogId, messageId, pinned, now));
            emitted++;
        }
    }

    public static void read(
            int account,
            long dialogId,
            List<Integer> messageIds,
            int pts) {
        if (messageIds == null || messageIds.isEmpty() || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        List<Integer> ids = new ArrayList<>(Math.min(messageIds.size(), MAX_IDS_PER_EVENT));
        for (Integer messageId : messageIds) {
            if (messageId != null && ids.size() < MAX_IDS_PER_EVENT) {
                ids.add(messageId);
            }
        }
        if (ids.isEmpty() || !gate.allowRead(account, dialogId, pts, ids.hashCode())) {
            return;
        }
        runtime.publish(new MessageReadEvent(
                account, dialogId, ids, System.currentTimeMillis()));
    }

    public static void readCeiling(int account, long dialogId, int maxId, int pts) {
        if (maxId <= 0) {
            return;
        }
        List<Integer> ids = new ArrayList<>(1);
        ids.add(maxId);
        read(account, dialogId, ids, pts);
    }

    static String reactionText(TLRPC.Reaction reaction) {
        if (reaction instanceof TLRPC.TL_reactionEmoji) {
            return ((TLRPC.TL_reactionEmoji) reaction).emoticon;
        }
        if (reaction instanceof TLRPC.TL_reactionCustomEmoji) {
            return "custom:" + ((TLRPC.TL_reactionCustomEmoji) reaction).document_id;
        }
        if (reaction instanceof TLRPC.TL_reactionPaid) {
            return "paid";
        }
        return "";
    }

    private static String aggregateReaction(TLRPC.MessageReactions reactions) {
        if (reactions.results == null || reactions.results.isEmpty()) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        int count = 0;
        for (TLRPC.ReactionCount reaction : reactions.results) {
            if (reaction == null || count >= MAX_REACTIONS_PER_UPDATE) {
                break;
            }
            String text = reactionText(reaction.reaction);
            if (text.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append(',');
            }
            result.append(text);
            count++;
        }
        return result.toString();
    }

    private static int fingerprint(TLRPC.MessageReactions reactions) {
        int result = 17;
        if (reactions.results != null) {
            for (TLRPC.ReactionCount count : reactions.results) {
                if (count == null) {
                    continue;
                }
                result = 31 * result + reactionText(count.reaction).hashCode();
                result = 31 * result + count.count;
            }
        }
        if (reactions.recent_reactions != null) {
            for (TLRPC.MessagePeerReaction reaction : reactions.recent_reactions) {
                if (reaction == null) {
                    continue;
                }
                result = 31 * result + reactionText(reaction.reaction).hashCode();
                long peerId = reaction.peer_id != null
                        ? MessageObject.getPeerId(reaction.peer_id)
                        : 0;
                result = 31 * result + Long.hashCode(peerId);
            }
        }
        return result;
    }
}
