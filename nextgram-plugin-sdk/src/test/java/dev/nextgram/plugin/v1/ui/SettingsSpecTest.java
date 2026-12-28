package dev.nextgram.plugin.v1.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicReference;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public class SettingsSpecTest {

    @Test
    public void buildsNestedScreenPreviewAndIconRows() {
        UiNode preview = UiNode.card(UiNode.text("Preview"));
        IconRef palette = IconRef.host("msg_palette");
        SettingsScreenFactory child = () -> new AbstractSettingsScreen() {
            @Override
            public CharSequence title() {
                return "Appearance";
            }

            @Override
            public SettingsSpec build(SettingsContext context) {
                return SettingsSpec.builder().build();
            }
        };

        SettingsSpec spec = SettingsSpec.builder()
                .screenRow("appearance", "Appearance", "Colors and layout", child, palette)
                .previewRow("card_preview", preview)
                .switchRow("enabled", "Enabled", "Toggle behavior", true, palette)
                .sliderRow("size", "Size", "Adjust spacing", 0, 12, 24, palette)
                .buttonRow("reset", "Reset", "Restore defaults", ctx -> { }, palette)
                .build();

        assertEquals(5, spec.rows().size());
        SettingsRow screenRow = spec.rows().get(0);
        assertEquals(SettingsRow.Type.SCREEN, screenRow.type());
        assertEquals("Colors and layout", screenRow.subtitle());
        assertSame(palette, screenRow.icon());
        assertSame(child, screenRow.screenFactory());

        SettingsRow previewRow = spec.rows().get(1);
        assertEquals(SettingsRow.Type.PREVIEW, previewRow.type());
        assertEquals("card_preview", previewRow.key());
        assertSame(preview, previewRow.preview());

        SettingsRow switchRow = spec.rows().get(2);
        assertEquals("Toggle behavior", switchRow.subtitle());
        assertSame(palette, switchRow.icon());

        SettingsRow sliderRow = spec.rows().get(3);
        assertEquals("Adjust spacing", sliderRow.subtitle());
        assertEquals(0, sliderRow.minNumber());
        assertEquals(12, sliderRow.defaultNumber());
        assertEquals(24, sliderRow.maxNumber());

        SettingsRow buttonRow = spec.rows().get(4);
        assertEquals("Restore defaults", buttonRow.subtitle());
    }

    @Test
    public void distinguishesRowsByIconAndPreview() {
        SettingsRow first = SettingsSpec.builder()
                .switchRow("flag", "Flag", true, IconRef.host("msg_info"))
                .build().rows().get(0);
        SettingsRow second = SettingsSpec.builder()
                .switchRow("flag", "Flag", true, IconRef.host("msg_palette"))
                .build().rows().get(0);
        assertNotEquals(first, second);

        SettingsRow previewA = SettingsSpec.builder()
                .previewRow("p", UiNode.text("A"))
                .build().rows().get(0);
        SettingsRow previewB = SettingsSpec.builder()
                .previewRow("p", UiNode.text("B"))
                .build().rows().get(0);
        assertNotEquals(previewA, previewB);
    }

    @Test
    public void defaultOnActionDelegatesToOnChanged() {
        AtomicReference<String> received = new AtomicReference<>();
        SettingsScreen screen = new SettingsScreen() {
            @Override
            public CharSequence title() {
                return "Test";
            }

            @Override
            public SettingsSpec build(SettingsContext context) {
                return SettingsSpec.builder().build();
            }

            @Override
            public void onChanged(String key) {
                received.set(key);
            }
        };

        screen.onAction("preview_tap", "btn", null);
        assertEquals("preview_tap", received.get());
        assertTrue(screen.title().length() > 0);
    }
}
