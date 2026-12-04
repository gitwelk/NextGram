package dev.example.screens;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.android.MainNavigationScreenContext;
import dev.nextgram.plugin.v1.android.MainTab;
import dev.nextgram.plugin.v1.android.PluginScreenAdapter;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;

public final class ScreenDemoPlugin extends AbstractNextGramPlugin {

    private final List<Registration> registrations = new ArrayList<>();

    @Override
    public void onLoad(PluginContext context) {
        AndroidHost host = context.require(AndroidHost.class);
        registrations.add(host.screens().replace(ScreenKey.CHAT_LIST, ChatListDemoScreen::new));
        registrations.add(host.screens().replace(ScreenKey.MAIN_NAVIGATION, MainNavigationDemoScreen::new));
    }

    @Override
    public void onUnload() {
        for (Registration registration : registrations) {
            registration.close();
        }
        registrations.clear();
    }

    private static final class ChatListDemoScreen extends PluginScreenAdapter {

        @Override
        public View onCreateView(ScreenContext context) {
            AppearanceHost appearance = context.appearance();
            boolean dark = context.isDark();
            int background = appearance.themeColor(
                    AppearancePalette.WINDOW_BACKGROUND, dark ? 0xFF0B1017 : 0xFFFFFFFF);
            int surface = appearance.customColor(
                    "demo.surface", dark ? 0xFF1A2430 : 0xFFF1F4F8);
            int primary = appearance.themeColor(
                    AppearancePalette.TEXT_PRIMARY, dark ? 0xFFF2F6FA : 0xFF111418);
            int secondary = appearance.themeColor(
                    AppearancePalette.TEXT_SECONDARY, dark ? 0xFF8C9AAB : 0xFF5F6B7A);

            LinearLayout root = new LinearLayout(context.context());
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(background);
            ScreenInsets insets = context.insets();
            root.setPadding(
                    insets.left() + dp(context, 20),
                    insets.top() + dp(context, 24),
                    insets.right() + dp(context, 20),
                    insets.bottom() + dp(context, 24));

            TextView title = text(context, "Chat list", 26f, primary);
            title.setTypeface(title.getTypeface(), Typeface.BOLD);
            root.addView(title, rowParams());

            root.addView(text(context, "Rendered by dev.example.screens", 14f, secondary),
                    rowParams());

            Button openSettings = new Button(context.context());
            openSettings.setText("Open settings");
            openSettings.setContentDescription("Open settings");
            openSettings.setOnClickListener(view -> context.navigation().openSettings());
            LinearLayout.LayoutParams buttonParams = rowParams();
            buttonParams.topMargin = dp(context, 20);
            root.addView(openSettings, buttonParams);

            LinearLayout.LayoutParams firstRow = rowParams();
            firstRow.topMargin = dp(context, 20);
            root.addView(row(context, surface, primary, secondary,
                    "NextGram Design", "Custom rows rendered by a plugin view"), firstRow);

            LinearLayout.LayoutParams secondRow = rowParams();
            secondRow.topMargin = dp(context, 12);
            root.addView(row(context, surface, primary, secondary,
                    "Plugin Builders", "No resources, no AndroidX, no reflection"), secondRow);
            return root;
        }

        private static View row(
                ScreenContext context,
                int surface,
                int primary,
                int secondary,
                String heading,
                String detail
        ) {
            LinearLayout row = new LinearLayout(context.context());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundColor(surface);
            row.setPadding(dp(context, 16), dp(context, 14), dp(context, 16), dp(context, 14));
            row.addView(text(context, heading, 16f, primary));
            row.addView(text(context, detail, 13f, secondary));
            return row;
        }
    }

    private static final class MainNavigationDemoScreen extends PluginScreenAdapter {

        @Override
        public View onCreateView(ScreenContext context) {
            MainNavigationScreenContext navigation = (MainNavigationScreenContext) context;
            AppearanceHost appearance = context.appearance();
            boolean dark = context.isDark();
            int background = appearance.themeColor(
                    AppearancePalette.ACTION_BAR_BACKGROUND, dark ? 0xFF101821 : 0xFFFFFFFF);
            int surface = appearance.customColor("demo.navSurface", background);
            int active = appearance.themeColor(AppearancePalette.ACCENT, 0xFF2F6FED);
            int inactive = appearance.themeColor(
                    AppearancePalette.TEXT_SECONDARY, dark ? 0xFF8C9AAB : 0xFF5F6B7A);

            LinearLayout bar = new LinearLayout(context.context());
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER);
            bar.setBackgroundColor(surface);
            ScreenInsets insets = context.insets();
            bar.setPadding(
                    insets.left() + dp(context, 8),
                    dp(context, 8),
                    insets.right() + dp(context, 8),
                    insets.bottom() + dp(context, 8));

            for (MainTab tab : MainTab.values()) {
                TextView button = text(context, label(tab), 12f,
                        tab == navigation.currentTab() ? active : inactive);
                button.setGravity(Gravity.CENTER);
                button.setMinHeight(dp(context, 48));
                button.setFocusable(true);
                button.setContentDescription(label(tab) + " tab");
                button.setOnClickListener(view -> navigation.selectTab(tab));
                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                params.setMarginStart(dp(context, 4));
                params.setMarginEnd(dp(context, 4));
                bar.addView(button, params);
            }
            return bar;
        }

        private static String label(MainTab tab) {
            switch (tab) {
                case CHATS:
                    return "Chats";
                case NEWS_OR_CONTACTS:
                    return "Contacts";
                case CALLS_OR_SETTINGS:
                    return "Settings";
                case PROFILE:
                    return "Profile";
                default:
                    return tab.name();
            }
        }
    }

    private static TextView text(ScreenContext context, String value, float size, int color) {
        TextView view = new TextView(context.context());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private static LinearLayout.LayoutParams rowParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static int dp(ScreenContext context, int value) {
        return Math.round(value * context.density());
    }
}
