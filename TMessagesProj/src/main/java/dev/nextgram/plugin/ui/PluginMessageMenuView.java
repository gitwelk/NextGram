package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;

import java.util.List;
import java.util.function.IntConsumer;

public final class PluginMessageMenuView {

    public static final class Entry {
        private final int option;
        private final CharSequence title;
        private final int icon;

        public Entry(int option, CharSequence title, int icon) {
            this.option = option;
            this.title = title;
            this.icon = icon;
        }
    }

    private PluginMessageMenuView() {
    }

    public static View create(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            List<Entry> primary,
            List<Entry> secondary,
            IntConsumer onAction
    ) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);

        if (!primary.isEmpty()) {
            root.addView(createPrimary(context, resourcesProvider, primary, onAction), LayoutParams.matchWrap());
        }
        if (!secondary.isEmpty()) {
            if (!primary.isEmpty()) {
                root.addView(new View(context), LayoutParams.space(8));
            }
            root.addView(createPill(context, resourcesProvider, secondary, onAction), LayoutParams.matchWrap());
        }
        return root;
    }

    private static View createPrimary(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            list.addView(createRow(context, resourcesProvider, entry, onAction), LayoutParams.matchHeight(52));
            if (i < entries.size() - 1) {
                View divider = new View(context);
                divider.setBackgroundColor(Theme.multAlpha(
                        Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider), 0.1f));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(1));
                params.leftMargin = AndroidUtilities.dp(56);
                list.addView(divider, params);
            }
        }
        return list;
    }

    private static View createRow(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            Entry entry,
            IntConsumer onAction
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(16), 0, AndroidUtilities.dp(16), 0);
        row.setBackground(Theme.createRadSelectorDrawable(
                Theme.getColor(Theme.key_dialogButtonSelector, resourcesProvider),
                AndroidUtilities.dp(8), AndroidUtilities.dp(8)));
        row.setContentDescription(entry.title);
        row.setOnClickListener(v -> onAction.accept(entry.option));

        ImageView icon = new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setImageResource(entry.icon);
        ThemeBind.colorFilter(icon, Theme.key_actionBarDefaultSubmenuItemIcon, resourcesProvider,
                android.graphics.PorterDuff.Mode.MULTIPLY);
        row.addView(icon, new LinearLayout.LayoutParams(AndroidUtilities.dp(24), AndroidUtilities.dp(24)));

        TextView title = new TextView(context);
        title.setText(entry.title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        title.setTypeface(Typeface.DEFAULT);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL);
        ThemeBind.textColor(title, Theme.key_actionBarDefaultSubmenuItem, resourcesProvider);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        titleParams.leftMargin = AndroidUtilities.dp(16);
        row.addView(title, titleParams);

        return row;
    }

    private static View createPill(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4));

        int pillColor = Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, resourcesProvider);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Theme.multAlpha(pillColor, 0.12f));
        background.setStroke(AndroidUtilities.dp(1), Theme.multAlpha(pillColor, 0.1f));
        background.setCornerRadius(AndroidUtilities.dp(28));
        pill.setBackground(background);

        for (Entry entry : entries) {
            FrameLayout button = new FrameLayout(context);
            button.setContentDescription(entry.title);
            button.setBackground(Theme.createRadSelectorDrawable(
                    Theme.getColor(Theme.key_dialogButtonSelector, resourcesProvider),
                    AndroidUtilities.dp(24), AndroidUtilities.dp(24)));
            button.setOnClickListener(v -> onAction.accept(entry.option));

            ImageView icon = new ImageView(context);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setImageResource(entry.icon);
            ThemeBind.colorFilter(icon, Theme.key_actionBarDefaultSubmenuItemIcon, resourcesProvider,
                    android.graphics.PorterDuff.Mode.MULTIPLY);
            button.addView(icon, new FrameLayout.LayoutParams(AndroidUtilities.dp(24), AndroidUtilities.dp(24), Gravity.CENTER));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, AndroidUtilities.dp(52), 1f);
            params.leftMargin = AndroidUtilities.dp(2);
            params.rightMargin = AndroidUtilities.dp(2);
            pill.addView(button, params);
        }
        return pill;
    }

    private static final class LayoutParams {

        private LayoutParams() {
        }

        static LinearLayout.LayoutParams matchWrap() {
            return new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }

        static LinearLayout.LayoutParams matchHeight(int dp) {
            return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(dp));
        }

        static LinearLayout.LayoutParams space(int dp) {
            return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(dp));
        }
    }
}
