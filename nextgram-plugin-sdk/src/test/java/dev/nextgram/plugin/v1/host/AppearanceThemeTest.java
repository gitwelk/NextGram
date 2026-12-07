/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class AppearanceThemeTest {

    private static final int COLOR = 0xFF336699;

    @Test
    public void semanticTokensAreAccepted() {
        AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.DARK)
                .color(AppearancePalette.WINDOW_BACKGROUND, COLOR)
                .color(AppearancePalette.ACCENT, 0x7F112233)
                .build();

        assertEquals(COLOR, theme.colors().get(AppearancePalette.WINDOW_BACKGROUND).intValue());
        assertEquals(0x7F112233, theme.colors().get(AppearancePalette.ACCENT).intValue());
        assertEquals(AppearanceTheme.Base.DARK, theme.base());
    }

    @Test
    public void unknownSemanticTokenIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).color("window.unknown", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).color("accent ", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).color("", COLOR));
    }

    @Test
    public void rawKeysAreAccepted() {
        AppearanceTheme theme = AppearanceTheme.builder(null)
                .rawColor("windowBackgroundWhite", COLOR)
                .rawColor("A1_b2", 0xFFFFFFFF)
                .rawColor("k".repeat(128), 0x00000000)
                .build();

        assertEquals(3, theme.rawColors().size());
        assertEquals(0xFFFFFFFF, theme.rawColors().get("A1_b2").intValue());
        assertEquals(0x00000000, theme.rawColors().get("k".repeat(128)).intValue());
    }

    @Test
    public void invalidRawKeysAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor(null, COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor("", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor("window background", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor("window-background", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor("window.background", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).rawColor("k".repeat(129), COLOR));
    }

    @Test
    public void customKeysAreAcceptedAtRegexBoundaries() {
        AppearanceTheme theme = AppearanceTheme.builder(null)
                .customColor("a", COLOR)
                .customColor("Z", COLOR)
                .customColor("0", COLOR)
                .customColor(".", COLOR)
                .customColor("_", COLOR)
                .customColor("-", COLOR)
                .customColor("aZ0._-", COLOR)
                .customColor("a".repeat(128), COLOR)
                .build();

        assertEquals(8, theme.customColors().size());
        assertEquals(COLOR, theme.customColors().get("a".repeat(128)).intValue());
    }

    @Test
    public void invalidCustomKeysAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor(null, COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("a".repeat(129), COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("a b", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("a/b", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("a@b", COLOR));
        assertThrows(IllegalArgumentException.class,
                () -> AppearanceTheme.builder(null).customColor("ключ", COLOR));
    }

    @Test
    public void rawColorMapAccepts256EntriesAndRejects257() {
        AppearanceTheme.Builder builder = AppearanceTheme.builder(null);
        for (int i = 0; i < 256; i++) {
            builder.rawColor("key" + i, COLOR);
        }

        assertEquals(256, builder.build().rawColors().size());
        assertThrows(IllegalArgumentException.class, () -> builder.rawColor("key256", COLOR));
    }

    @Test
    public void customColorMapAccepts256EntriesAndRejects257() {
        AppearanceTheme.Builder builder = AppearanceTheme.builder(null);
        for (int i = 0; i < 256; i++) {
            builder.customColor("key" + i, COLOR);
        }

        assertEquals(256, builder.build().customColors().size());
        assertThrows(IllegalArgumentException.class, () -> builder.customColor("key256", COLOR));
    }

    @Test
    public void semanticColorMapAcceptsEveryKnownToken() {
        AppearanceTheme.Builder builder = AppearanceTheme.builder(null);
        for (String token : AppearancePalette.tokens()) {
            builder.color(token, COLOR);
        }

        AppearanceTheme theme = builder.build();
        assertEquals(AppearancePalette.tokens().size(), theme.colors().size());
        assertTrue(theme.colors().keySet().containsAll(AppearancePalette.tokens()));
    }

    @Test
    public void mapsAreImmutableSnapshots() {
        AppearanceTheme.Builder builder = AppearanceTheme.builder(null)
                .color(AppearancePalette.ACCENT, COLOR)
                .rawColor("windowBackgroundWhite", COLOR)
                .customColor("surface", COLOR);
        AppearanceTheme theme = builder.build();

        builder.color(AppearancePalette.LINK, COLOR)
                .rawColor("windowBackgroundGray", COLOR)
                .customColor("onSurface", COLOR);

        assertEquals(1, theme.colors().size());
        assertEquals(1, theme.rawColors().size());
        assertEquals(1, theme.customColors().size());
        assertMapIsImmutable(theme.colors(), AppearancePalette.LINK);
        assertMapIsImmutable(theme.rawColors(), "windowBackgroundGray");
        assertMapIsImmutable(theme.customColors(), "onSurface");
    }

    @Test
    public void mapsPreserveInsertionOrder() {
        AppearanceTheme theme = AppearanceTheme.builder(null)
                .color(AppearancePalette.ACCENT, COLOR)
                .color(AppearancePalette.LINK, COLOR)
                .color(AppearancePalette.DANGER, COLOR)
                .rawColor("charlie", COLOR)
                .rawColor("alpha", COLOR)
                .rawColor("bravo", COLOR)
                .customColor("zulu", COLOR)
                .customColor("xray", COLOR)
                .customColor("yankee", COLOR)
                .build();

        assertEquals(Arrays.asList(AppearancePalette.ACCENT, AppearancePalette.LINK, AppearancePalette.DANGER),
                new ArrayList<>(theme.colors().keySet()));
        assertEquals(Arrays.asList("charlie", "alpha", "bravo"),
                new ArrayList<>(theme.rawColors().keySet()));
        assertEquals(Arrays.asList("zulu", "xray", "yankee"),
                new ArrayList<>(theme.customColors().keySet()));
    }

    @Test
    public void baseDefaultsToLight() {
        assertEquals(AppearanceTheme.Base.LIGHT, AppearanceTheme.builder(null).build().base());
        assertEquals(AppearanceTheme.Base.DARK, AppearanceTheme.builder(AppearanceTheme.Base.DARK).build().base());
        assertEquals(AppearanceTheme.Base.AMOLED, AppearanceTheme.builder(AppearanceTheme.Base.AMOLED).build().base());
    }

    @Test
    public void paletteKnowsEveryDeclaredToken() {
        Set<String> expected = new LinkedHashSet<>(Arrays.asList(
                AppearancePalette.WINDOW_BACKGROUND,
                AppearancePalette.WINDOW_BACKGROUND_GRAY,
                AppearancePalette.ACTION_BAR_BACKGROUND,
                AppearancePalette.ACTION_BAR_TEXT,
                AppearancePalette.CHAT_BACKGROUND,
                AppearancePalette.CHAT_BUBBLE_IN,
                AppearancePalette.CHAT_BUBBLE_OUT,
                AppearancePalette.CHAT_BUBBLE_TEXT_IN,
                AppearancePalette.CHAT_BUBBLE_TEXT_OUT,
                AppearancePalette.CHAT_SERVICE,
                AppearancePalette.TEXT_PRIMARY,
                AppearancePalette.TEXT_SECONDARY,
                AppearancePalette.TEXT_DISABLED,
                AppearancePalette.ACCENT,
                AppearancePalette.DIVIDER,
                AppearancePalette.LINK,
                AppearancePalette.BUTTON_BACKGROUND,
                AppearancePalette.BUTTON_TEXT,
                AppearancePalette.BADGE,
                AppearancePalette.DIALOG_BACKGROUND,
                AppearancePalette.DIALOG_TEXT,
                AppearancePalette.NOTIFICATION_BACKGROUND,
                AppearancePalette.SELECTION_BACKGROUND,
                AppearancePalette.DANGER,
                AppearancePalette.WARNING,
                AppearancePalette.SUCCESS
        ));

        assertEquals(expected, AppearancePalette.tokens());
        assertTrue(AppearancePalette.isKnown(AppearancePalette.ACCENT));
        assertFalse(AppearancePalette.isKnown("accent "));
        assertFalse(AppearancePalette.isKnown("unknown"));
        assertFalse(AppearancePalette.isKnown(null));
        assertThrows(UnsupportedOperationException.class, () -> AppearancePalette.tokens().add("extra"));
    }

    private static void assertMapIsImmutable(Map<String, Integer> map, String key) {
        assertThrows(UnsupportedOperationException.class, () -> map.put(key, COLOR));
        assertThrows(UnsupportedOperationException.class, () -> map.remove(key));
        assertThrows(UnsupportedOperationException.class, map::clear);
    }
}
