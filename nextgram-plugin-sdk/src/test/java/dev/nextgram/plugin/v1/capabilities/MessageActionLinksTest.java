/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public class MessageActionLinksTest {

    private static final String PLUGIN_ID = "dev.nextgram.example.actions";

    @Test
    public void urlRoundTripsEncodedData() {
        String url = MessageActionLinks.buildUrl(PLUGIN_ID, "approve", "order 42 & more");
        assertEquals(
                "nextgram://action/dev.nextgram.example.actions/approve?data=order%2042%20%26%20more",
                url);
        MessageActionLinks.Ref ref = MessageActionLinks.parse(url);
        assertNotNull(ref);
        assertEquals(PLUGIN_ID, ref.pluginId());
        assertEquals("approve", ref.actionId());
        assertEquals("order 42 & more", ref.data());
    }

    @Test
    public void parserRejectsMalformedAndForeignSchemes() {
        assertNull(MessageActionLinks.parse(null));
        assertNull(MessageActionLinks.parse("javascript:alert(1)"));
        assertNull(MessageActionLinks.parse("file:///data/local/tmp/x"));
        assertNull(MessageActionLinks.parse("https://t.me/example"));
        assertNull(MessageActionLinks.parse("nextgram://action/one/two/three"));
        assertNull(MessageActionLinks.parse("nextgram://action/../approve"));
        assertNull(MessageActionLinks.parse("nextgram://action/valid/approve?other=1"));
        assertNull(MessageActionLinks.parse("nextgram://action/valid/approve?data=%ZZ"));
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.buildUrl(PLUGIN_ID, "approve", "a".repeat(513)));
    }

    @Test
    public void parserAcceptsMixedCaseSchemeAndAuthority() {
        MessageActionLinks.Ref ref = MessageActionLinks.parse(
                "NEXTGRAM://ACTION/" + PLUGIN_ID + "/approve?data=42");
        assertNotNull(ref);
        assertEquals(PLUGIN_ID, ref.pluginId());
        assertEquals("approve", ref.actionId());
        assertEquals("42", ref.data());
        assertNotNull(MessageActionLinks.parse("NextGram://Action/" + PLUGIN_ID + "/approve"));
    }

    @Test
    public void builderRejectsInvalidIdsAndLongData() {
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.buildUrl("../plugin", "approve", ""));
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.buildUrl(PLUGIN_ID, "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.buildUrl(PLUGIN_ID, "approve", "a".repeat(513)));
    }

    @Test
    public void rowBuildsOneUrlEntityPerLabel() {
        MessageActionLinks.Row row = MessageActionLinks.row(PLUGIN_ID, Arrays.asList(
                new MessageActionLink("approve", "Approve", null),
                new MessageActionLink("reject", "Reject", "42")));
        assertEquals("Approve \u00b7 Reject", row.text());
        assertEquals(2, row.entities().size());
        MessageEntity first = row.entities().get(0);
        assertEquals(MessageEntity.Type.TEXT_URL, first.type());
        assertEquals(0, first.offset());
        assertEquals(7, first.length());
        assertEquals(MessageActionLinks.buildUrl(PLUGIN_ID, "approve", ""), first.url());
        assertEquals(10, row.entities().get(1).offset());
        assertEquals(6, row.entities().get(1).length());
    }

    @Test
    public void rowEnforcesBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.row(PLUGIN_ID, Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> MessageActionLinks.row(
                PLUGIN_ID,
                List.of(
                        new MessageActionLink("a", "a", ""),
                        new MessageActionLink("b", "b", ""),
                        new MessageActionLink("c", "c", ""),
                        new MessageActionLink("d", "d", ""),
                        new MessageActionLink("e", "e", ""))));
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.row(PLUGIN_ID,
                        Collections.singletonList(new MessageActionLink("a", "", ""))));
        assertThrows(IllegalArgumentException.class,
                () -> MessageActionLinks.row(PLUGIN_ID,
                        Collections.singletonList(new MessageActionLink("a", "a\nb", ""))));
    }

    @Test
    public void appendRowSetsTextAndEntities() {
        SendTextRequest request = MessageActionLinks.appendRow(
                        SendTextRequest.builder().account(0).dialogId(1),
                        PLUGIN_ID,
                        Collections.singletonList(new MessageActionLink("approve", "Approve", "1")))
                .build();
        assertEquals("Approve", request.text());
        assertEquals(1, request.entities().size());
        assertTrue(MessageActionLinks.isActionUrl(request.entities().get(0).url()));
    }
}
