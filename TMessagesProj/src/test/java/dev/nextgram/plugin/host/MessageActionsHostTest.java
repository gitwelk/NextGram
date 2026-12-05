package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.capabilities.MessageActionLinks;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public class MessageActionsHostTest {

    private static final String PLUGIN_ID = "dev.nextgram.example.actions";

    @Test
    public void topicIdValidationRejectsNegativeValues() {
        assertNull(CapabilityValidation.topicIdError(0));
        assertNull(CapabilityValidation.topicIdError(42));
        assertEquals(
                CapabilityValidation.E_INVALID_ARGUMENT,
                CapabilityValidation.resultCode(CapabilityValidation.topicIdError(-1)));
    }

    @Test
    public void topicIdIsCarriedByRequests() {
        SendTextRequest text = SendTextRequest.builder()
                .account(0)
                .dialogId(1)
                .text("hello")
                .topicId(7)
                .build();
        assertEquals(7, text.topicId());
        SendMediaRequest media = SendMediaRequest.builder()
                .account(0)
                .dialogId(1)
                .kind(MediaKind.PHOTO)
                .source(MediaSource.asset("a.png"))
                .topicId(8)
                .build();
        assertEquals(8, media.topicId());
    }

    @Test
    public void actionLinkValidationAcceptsOwnLinksOnly() {
        String own = MessageActionLinks.buildUrl(PLUGIN_ID, "approve", "1");
        String foreign = MessageActionLinks.buildUrl("other.plugin", "approve", "1");
        List<MessageEntity> ownEntities = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.TEXT_URL, 0, 4, own));
        List<MessageEntity> foreignEntities = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.TEXT_URL, 0, 4, foreign));
        List<MessageEntity> malformed = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.TEXT_URL, 0, 4, "nextgram://action/x/y/z"));
        List<MessageEntity> normal = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.TEXT_URL, 0, 4, "https://t.me/example"));

        assertNull(PluginActionLinks.actionLinksError(PLUGIN_ID, ownEntities));
        assertNotNull(PluginActionLinks.actionLinksError(PLUGIN_ID, foreignEntities));
        assertNotNull(PluginActionLinks.actionLinksError(PLUGIN_ID, malformed));
        assertNull(PluginActionLinks.actionLinksError(PLUGIN_ID, normal));
        assertNull(PluginActionLinks.actionLinksError(PLUGIN_ID, null));
    }

    @Test
    public void actionDispatchRequiresOutgoingMessage() {
        String url = MessageActionLinks.buildUrl(PLUGIN_ID, "approve", "1");
        List<MessageActionLinks.Ref> dispatched = new ArrayList<>();

        assertTrue(PluginActionLinks.handle(url, true, dispatched::add));
        assertEquals(1, dispatched.size());
        assertEquals("approve", dispatched.get(0).actionId());

        assertTrue(PluginActionLinks.handle(url, false, dispatched::add));
        assertEquals(1, dispatched.size());

        assertFalse(PluginActionLinks.handle("https://t.me/example", true, dispatched::add));
        assertEquals(1, dispatched.size());

        assertTrue(PluginActionLinks.handle("nextgram://action/broken", true, dispatched::add));
        assertEquals(1, dispatched.size());
    }

    @Test
    public void entityCountIsBounded() {
        MessageEntity[] entities = new MessageEntity[CapabilityValidation.ENTITIES_MAX + 1];
        Arrays.fill(entities, new MessageEntity(MessageEntity.Type.BOLD, 0, 1, null));
        String error = CapabilityValidation.entitiesError("a", Arrays.asList(entities));
        assertEquals(CapabilityValidation.E_INVALID_ARGUMENT,
                CapabilityValidation.resultCode(error));
    }

    @Test
    public void deepLinkAllowlistIsStrict() {
        assertNull(PluginLinkLauncher.validate("tg://resolve?domain=telegram"));
        assertNull(PluginLinkLauncher.validate("https://t.me/telegram"));
        assertNull(PluginLinkLauncher.validate("https://telegram.me/telegram"));

        assertNotNull(PluginLinkLauncher.validate(null));
        assertNotNull(PluginLinkLauncher.validate(""));
        assertNotNull(PluginLinkLauncher.validate("file:///data/local/tmp/x"));
        assertNotNull(PluginLinkLauncher.validate("javascript:alert(1)"));
        assertNotNull(PluginLinkLauncher.validate("http://t.me/telegram"));
        assertNotNull(PluginLinkLauncher.validate("https://example.com/telegram"));
        assertNotNull(PluginLinkLauncher.validate("https://t.me/"));
        assertNotNull(PluginLinkLauncher.validate("https://user@t.me/telegram"));
        assertNotNull(PluginLinkLauncher.validate("https://t.me:8443/telegram"));
        assertNotNull(PluginLinkLauncher.validate("tg://"));
        assertNotNull(PluginLinkLauncher.validate("not a url"));
    }
}
