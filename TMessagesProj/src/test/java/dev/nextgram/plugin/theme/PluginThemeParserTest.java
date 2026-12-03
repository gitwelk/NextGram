package dev.nextgram.plugin.theme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.host.PluginFormatException;

public class PluginThemeParserTest {

    private static final String VALID = "{"
            + "\"formatVersion\":1,"
            + "\"base\":\"dark\","
            + "\"colors\":{"
            + "\"window.background\":\"#0E1117\","
            + "\"actionBar.background\":\"#151A22\","
            + "\"text.primary\":\"#F5F7FA\","
            + "\"accent\":\"#6D8BFF\","
            + "\"chat.bubbleIn\":\"#1A1F27\","
            + "\"chat.bubbleOut\":\"#2B5CFF\""
            + "},"
            + "\"wallpaper\":{\"asset\":\"assets/wallpaper.webp\",\"mode\":\"cover\",\"dim\":0.15},"
            + "\"fonts\":{\"regular\":\"assets/fonts/Inter-Regular.ttf\"},"
            + "\"icons\":{\"settings\":\"assets/icons/settings.webp\"}"
            + "}";

    @Test
    public void parsesValidTheme() throws Exception {
        PluginTheme theme = PluginThemeParser.parse(VALID, "dev.example.theme", "Example", "/tmp/payload");
        assertEquals("dev.example.theme", theme.id());
        assertEquals("Example", theme.name());
        assertEquals(ThemeBase.DARK, theme.base());
        assertEquals("#FF0E1117", theme.color(ThemeTokens.WINDOW_BACKGROUND));
        assertEquals("#FF6D8BFF", theme.color(ThemeTokens.ACCENT));
        assertEquals("assets/wallpaper.webp", theme.wallpaper().asset());
        assertEquals("cover", theme.wallpaper().mode());
        assertEquals(0.15f, theme.wallpaper().dim(), 0.001f);
        assertEquals("assets/fonts/Inter-Regular.ttf", theme.fonts().get("regular"));
        assertEquals("assets/icons/settings.webp", theme.icons().get("settings"));
        assertEquals("/tmp/payload", theme.sourcePath());
        assertTrue(theme.warnings().isEmpty());
        assertEquals(3, theme.assetPaths().size());
    }

    @Test
    public void rejectsUnsupportedFormatVersion() {
        assertCode("E_THEME", VALID.replace("\"formatVersion\":1", "\"formatVersion\":2"));
    }

    @Test
    public void rejectsMissingBase() {
        assertCode("E_THEME", VALID.replace("\"base\":\"dark\",", ""));
    }

    @Test
    public void rejectsUnknownBase() {
        assertCode("E_THEME", VALID.replace("\"dark\"", "\"sepia\""));
    }

    @Test
    public void rejectsUnknownTopLevelField() {
        assertCode("E_THEME", VALID.replace("\"colors\"", "\"extra\":1,\"colors\""));
    }

    @Test
    public void rejectsCodeField() {
        assertCode("E_THEME", VALID.replace("\"colors\"", "\"code\":\"x\",\"colors\""));
    }

    @Test
    public void rejectsInvalidColor() {
        assertCode("E_THEME", VALID.replace("\"#6D8BFF\"", "\"#GGGGGG\""));
        assertCode("E_THEME", VALID.replace("\"#6D8BFF\"", "\"#12345\""));
        assertCode("E_THEME", VALID.replace("\"#6D8BFF\"", "#FF6D8BFF"));
    }

    @Test
    public void ignoresUnknownColorTokenWithWarning() throws Exception {
        String json = VALID.replace("\"accent\":\"#6D8BFF\",", "\"accent\":\"#6D8BFF\",\"future.token\":\"#123456\",");
        PluginTheme theme = PluginThemeParser.parse(json, "dev.example.theme", "Example", null);
        assertNull(theme.color("future.token"));
        assertEquals(1, theme.warnings().size());
        assertTrue(theme.warnings().get(0).contains("future.token"));
    }

    @Test
    public void rejectsTraversalWallpaper() {
        assertCode("E_THEME", VALID.replace("assets/wallpaper.webp", "assets/../wallpaper.webp"));
        assertCode("E_THEME", VALID.replace("assets/wallpaper.webp", "wallpaper.webp"));
        assertCode("E_THEME", VALID.replace("assets/wallpaper.webp", "/assets/wallpaper.webp"));
    }

    @Test
    public void rejectsTraversalFont() {
        assertCode("E_THEME", VALID.replace("assets/fonts/Inter-Regular.ttf", "assets/fonts/../../x.ttf"));
    }

    @Test
    public void rejectsSvgAsset() {
        assertCode("E_THEME", VALID.replace("assets/icons/settings.webp", "assets/icons/settings.svg"));
    }

    @Test
    public void rejectsUnknownWallpaperField() {
        assertCode("E_THEME", VALID.replace("\"dim\":0.15", "\"dim\":0.15,\"script\":\"x\""));
    }

    @Test
    public void rejectsOversizedJson() {
        String padding = String.join("", Collections.nCopies(PluginThemeParser.MAX_SIZE, " "));
        assertCode("E_TOO_LARGE", VALID + padding);
    }

    @Test
    public void rejectsMalformedJson() {
        assertCode("E_THEME", VALID.substring(0, VALID.length() - 1));
    }

    @Test
    public void mapsCoreTokensToUpstreamKeys() {
        Map<String, String> colors = new LinkedHashMap<>();
        colors.put(ThemeTokens.WINDOW_BACKGROUND, "#101010");
        colors.put(ThemeTokens.WINDOW_BACKGROUND_GRAY, "#0A0A0A");
        colors.put(ThemeTokens.ACTION_BAR_BACKGROUND, "#181818");
        colors.put(ThemeTokens.ACTION_BAR_TEXT, "#FFFFFF");
        colors.put(ThemeTokens.TEXT_PRIMARY, "#FFFFFF");
        colors.put(ThemeTokens.TEXT_SECONDARY, "#AAAAAA");
        colors.put(ThemeTokens.CHAT_BACKGROUND, "#080808");
        colors.put(ThemeTokens.CHAT_BUBBLE_IN, "#202020");
        colors.put(ThemeTokens.CHAT_BUBBLE_OUT, "#304060");
        colors.put(ThemeTokens.ACCENT, "#3366FF");
        colors.put(ThemeTokens.DIVIDER, "#292929");
        colors.put(ThemeTokens.LINK, "#66AAFF");
        colors.put(ThemeTokens.BUTTON_BACKGROUND, "#2244CC");
        colors.put(ThemeTokens.BUTTON_TEXT, "#FFFFFF");
        colors.put(ThemeTokens.BADGE, "#FF4444");
        colors.put(ThemeTokens.DIALOG_BACKGROUND, "#141414");
        colors.put(ThemeTokens.DIALOG_TEXT, "#FFFFFF");
        colors.put(ThemeTokens.SELECTION_BACKGROUND, "#3366FF");

        PluginTheme theme = theme(ThemeBase.DARK, colors);
        MappedTheme mapped = ThemeMapper.map(theme);

        assertEquals("#FF101010", mapped.color("windowBackgroundWhite"));
        assertEquals("#FF0A0A0A", mapped.color("windowBackgroundGray"));
        assertEquals("#FF181818", mapped.color("actionBarDefault"));
        assertEquals("#FFFFFFFF", mapped.color("actionBarDefaultTitle"));
        assertEquals("#FFFFFFFF", mapped.color("windowBackgroundWhiteBlackText"));
        assertEquals("#FFAAAAAA", mapped.color("windowBackgroundWhiteGrayText2"));
        assertEquals("#FF080808", mapped.color("chat_wallpaper"));
        assertEquals("#FF202020", mapped.color("chat_inBubble"));
        assertEquals("#FF304060", mapped.color("chat_outBubble"));
        assertEquals("#FF2244CC", mapped.color("featuredStickers_addButton"));
        assertEquals("#FF292929", mapped.color("divider"));
        assertEquals("#FF66AAFF", mapped.color("windowBackgroundWhiteLinkText"));
        assertEquals("#FF2244CC", mapped.color("chat_messagePanelSend"));
        assertEquals("#FFFFFFFF", mapped.color("featuredStickers_buttonText"));
        assertEquals("#FFFF4444", mapped.color("chats_unreadCounter"));
        assertEquals("#FF141414", mapped.color("dialogBackground"));
        assertEquals("#FFFFFFFF", mapped.color("dialogTextBlack"));
        assertEquals("#403366FF", mapped.color("windowBackgroundWhiteLinkSelection"));
        assertNotNull(mapped.toAtTheme());
        assertTrue(mapped.toAtTheme().contains("windowBackgroundWhite=#FF101010"));
    }

    @Test
    public void derivesMissingDependentKeys() {
        PluginTheme theme = theme(ThemeBase.LIGHT, Collections.emptyMap());
        MappedTheme light = ThemeMapper.map(theme);
        assertEquals("#FFFFFFFF", light.color("windowBackgroundWhite"));
        assertEquals("#FF1A1D21", light.color("windowBackgroundWhiteBlackText"));

        Map<String, String> colors = new LinkedHashMap<>();
        colors.put(ThemeTokens.WINDOW_BACKGROUND, "#FFFFFF");
        MappedTheme mapped = ThemeMapper.map(theme(ThemeBase.LIGHT, colors));
        assertFalse(mapped.color("windowBackgroundWhiteBlackText").equals(mapped.color("windowBackgroundWhite")));
        assertFalse(mapped.color("chat_inBubbleSelected").equals(mapped.color("chat_inBubble")));
        assertFalse(mapped.color("chats_unreadCounterText").equals(mapped.color("chats_unreadCounter")));
    }

    @Test
    public void derivesReadableBubbleText() {
        Map<String, String> colors = new LinkedHashMap<>();
        colors.put(ThemeTokens.CHAT_BUBBLE_IN, "#FFFFFF");
        colors.put(ThemeTokens.CHAT_BUBBLE_OUT, "#000000");
        MappedTheme mapped = ThemeMapper.map(theme(ThemeBase.DARK, colors));
        assertEquals("#FF000000", mapped.color("chat_messageTextIn"));
        assertEquals("#FFFFFFFF", mapped.color("chat_messageTextOut"));
    }

    @Test
    public void warnsOnLowContrast() {
        Map<String, String> colors = new LinkedHashMap<>();
        colors.put(ThemeTokens.WINDOW_BACKGROUND, "#000000");
        colors.put(ThemeTokens.TEXT_PRIMARY, "#333333");
        colors.put(ThemeTokens.TEXT_SECONDARY, "#333333");
        MappedTheme mapped = ThemeMapper.map(theme(ThemeBase.DARK, colors));
        boolean textWarning = false;
        for (String warning : mapped.warnings()) {
            if (warning.contains("text.primary")) {
                textWarning = true;
            }
        }
        assertTrue(textWarning);
    }

    private static PluginTheme theme(ThemeBase base, Map<String, String> colors) {
        return new PluginTheme("dev.example.theme", "Example", base, colors, null,
                Collections.emptyMap(), Collections.emptyMap(), null, Collections.emptyList());
    }

    private static void assertCode(String code, String json) {
        try {
            PluginThemeParser.parse(json, "dev.example.theme", "Example", null);
            fail("Expected PluginFormatException " + code);
        } catch (PluginFormatException exception) {
            assertEquals(code, exception.code());
        }
    }
}
