package dev.nextgram.plugin.appearance;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.theme.MappedTheme;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;

public class AppearanceMapperTest {

    private static final AppearanceMapper.RawKeyValidator KNOWN = key ->
            "windowBackgroundWhite".equals(key) || "chat_outBubble".equals(key);

    @Test
    public void mapsSemanticTokensAndDerivesColors() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.DARK)
                .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF101820)
                .color(AppearancePalette.TEXT_PRIMARY, 0xFFF0F0F0)
                .color(AppearancePalette.ACCENT, 0xFF6D8BFF)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertEquals("#FF101820", mapped.color("windowBackgroundWhite"));
        assertEquals("#FFF0F0F0", mapped.color("windowBackgroundWhiteBlackText"));
        assertEquals("#FF6D8BFF", mapped.color("featuredStickers_addButton"));
        assertTrue(mapped.colors().size() > theme.colors().size());
    }

    @Test
    public void rawColorOverridesSemanticToken() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.LIGHT)
                .color(AppearancePalette.WINDOW_BACKGROUND, 0xFFAA0000)
                .rawColor("windowBackgroundWhite", 0xFF0000FF)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertEquals("#FF0000FF", mapped.color("windowBackgroundWhite"));
    }

    @Test
    public void unknownRawColorIsDroppedWithWarning() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.LIGHT)
                .rawColor("unknownKey", 0xFF00FF00)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertNull(mapped.color("unknownKey"));
        assertFalse(mapped.toAtTheme().contains("unknownKey"));
        assertEquals(1, mapped.warnings().size());
        assertTrue(mapped.warnings().get(0).contains("unknownKey"));
    }

    @Test
    public void mapsServiceAndStatusTokens() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.LIGHT)
                .color(AppearancePalette.CHAT_SERVICE, 0xFF203040)
                .color(AppearancePalette.DANGER, 0xFFD32F2F)
                .color(AppearancePalette.WARNING, 0xFFF57C00)
                .color(AppearancePalette.SUCCESS, 0xFF2E7D32)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertEquals("#FF203040", mapped.color("chat_serviceBackground"));
        assertEquals("#FF1D2C3B", mapped.color("chat_serviceBackgroundSelected"));
        assertEquals("#FFD32F2F", mapped.color("text_RedRegular"));
        assertEquals("#FFF57C00", mapped.color("color_orange"));
        assertEquals("#FF2E7D32", mapped.color("windowBackgroundWhiteGreenText"));
    }

    @Test
    public void notificationBackgroundIsNotReportedAsApplied() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.DARK)
                .color(AppearancePalette.NOTIFICATION_BACKGROUND, 0xFF101010)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertNull(mapped.color("notification.background"));
        assertEquals(1, mapped.warnings().size());
        assertTrue(mapped.warnings().get(0).contains(AppearancePalette.NOTIFICATION_BACKGROUND));
    }

    @Test
    public void customColorsAreNotWrittenUpstream() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.LIGHT)
                .customColor("brand.background", 0xFF123456)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        assertNull(mapped.color("brand.background"));
        assertFalse(mapped.toAtTheme().contains("brand.background"));
    }

    @Test
    public void lowContrastProducesWarning() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.LIGHT)
                .color(AppearancePalette.WINDOW_BACKGROUND, 0xFFFFFFFF)
                .color(AppearancePalette.TEXT_PRIMARY, 0xFFFFFFFF)
                .build();
        AppearanceSpec spec = AppearanceSpec.from(theme);

        MappedTheme mapped = AppearanceMapper.map(spec, KNOWN);

        boolean found = false;
        for (String warning : mapped.warnings()) {
            if (warning.startsWith("Low contrast: text.primary on window.background")) {
                found = true;
                break;
            }
        }
        assertTrue(found);
    }

    @Test
    public void basePaletteChangesWithAppearanceBase() {
        AppearanceSpec light = AppearanceSpec.from(
                AppearanceTheme.builder(AppearanceTheme.Base.LIGHT).build()
        );
        AppearanceSpec dark = AppearanceSpec.from(
                AppearanceTheme.builder(AppearanceTheme.Base.DARK).build()
        );
        AppearanceSpec amoled = AppearanceSpec.from(
                AppearanceTheme.builder(AppearanceTheme.Base.AMOLED).build()
        );

        MappedTheme lightTheme = AppearanceMapper.map(light, KNOWN);
        MappedTheme darkTheme = AppearanceMapper.map(dark, KNOWN);
        MappedTheme amoledTheme = AppearanceMapper.map(amoled, KNOWN);

        assertEquals("#FFFFFFFF", lightTheme.color("windowBackgroundWhite"));
        assertEquals("#FF17212B", darkTheme.color("windowBackgroundWhite"));
        assertEquals("#FF000000", amoledTheme.color("windowBackgroundWhite"));
    }
}
