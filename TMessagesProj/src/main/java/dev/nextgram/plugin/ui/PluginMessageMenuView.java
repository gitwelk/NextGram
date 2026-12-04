package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Typeface;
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
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.List;
import java.util.function.IntConsumer;

public final class PluginMessageMenuView {

    private static final int PRIMARY_RADIUS_DP = 20;
    private static final int PILL_RADIUS_DP = 28;
    private static final int PRIMARY_PADDING_DP = 6;
    private static final int PILL_PADDING_DP = 4;
    private static final int ROW_HEIGHT_DP = 52;
    private static final int ROW_PADDING_DP = 18;
    private static final int ICON_SIZE_DP = 24;
    private static final int TITLE_GAP_DP = 16;
    private static final int DIVIDER_INSET_DP = 18;
    private static final int BLOCK_GAP_DP = 8;

    public static final class Entry {
        private final int option;
        private final CharSequence title;
        private final int icon;
        private final boolean dividerAbove;

        public Entry(int option, CharSequence title, int icon) {
            this(option, title, icon, false);
        }

        public Entry(int option, CharSequence title, int icon, boolean dividerAbove) {
            this.option = option;
            this.title = title;
            this.icon = icon;
            this.dividerAbove = dividerAbove;
        }
    }

    private PluginMessageMenuView() {
    }

    public static View create(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            BlurredBackgroundDrawableViewFactory glassFactory,
            List<Entry> primary,
            List<Entry> secondary,
            IntConsumer onAction
    ) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);

        if (!primary.isEmpty()) {
            root.addView(createPrimary(context, resourcesProvider, glassFactory, primary, onAction), LayoutParams.matchWrap());
        }
        if (!secondary.isEmpty()) {
            if (!primary.isEmpty()) {
                root.addView(new View(context), LayoutParams.space(BLOCK_GAP_DP));
            }
            root.addView(createPill(context, resourcesProvider, glassFactory, secondary, onAction), LayoutParams.matchWrap());
        }
        return root;
    }

    private static View createPrimary(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            BlurredBackgroundDrawableViewFactory glassFactory,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(glass(glassFactory, resourcesProvider, list, PRIMARY_RADIUS_DP, PRIMARY_PADDING_DP));
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (i > 0 && entry.dividerAbove) {
                list.addView(createDivider(context, resourcesProvider), LayoutParams.divider());
            }
            list.addView(createRow(context, resourcesProvider, entry, onAction), LayoutParams.matchHeight(ROW_HEIGHT_DP));
        }
        return list;
    }

    private static View createDivider(Context context, Theme.ResourcesProvider resourcesProvider) {
        View divider = new View(context);
        ThemeBind.backgroundColor(divider, Theme.key_divider, resourcesProvider);
        return divider;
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
        row.setPadding(AndroidUtilities.dp(ROW_PADDING_DP), 0, AndroidUtilities.dp(ROW_PADDING_DP), 0);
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
        row.addView(icon, new LinearLayout.LayoutParams(AndroidUtilities.dp(ICON_SIZE_DP), AndroidUtilities.dp(ICON_SIZE_DP)));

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
        titleParams.leftMargin = AndroidUtilities.dp(TITLE_GAP_DP);
        row.addView(title, titleParams);

        return row;
    }

    private static View createPill(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            BlurredBackgroundDrawableViewFactory glassFactory,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(glass(glassFactory, resourcesProvider, pill, PILL_RADIUS_DP, PILL_PADDING_DP));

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
            button.addView(icon, new FrameLayout.LayoutParams(AndroidUtilities.dp(ICON_SIZE_DP), AndroidUtilities.dp(ICON_SIZE_DP), Gravity.CENTER));

            pill.addView(button, LayoutParams.pillButton());
        }
        return pill;
    }

    private static BlurredBackgroundDrawable glass(
            BlurredBackgroundDrawableViewFactory glassFactory,
            Theme.ResourcesProvider resourcesProvider,
            View view,
            int radiusDp,
            int paddingDp
    ) {
        return glassFactory.create(view, true)
                .setColorProvider(BlurredBackgroundProviderImpl.messageMenuBackground(resourcesProvider))
                .setRadius(AndroidUtilities.dp(radiusDp))
                .setPadding(AndroidUtilities.dp(paddingDp));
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

        static LinearLayout.LayoutParams divider() {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(1));
            params.leftMargin = AndroidUtilities.dp(DIVIDER_INSET_DP);
            params.rightMargin = AndroidUtilities.dp(DIVIDER_INSET_DP);
            return params;
        }

        static LinearLayout.LayoutParams pillButton() {
            return new LinearLayout.LayoutParams(0, AndroidUtilities.dp(48), 1f);
        }
    }
}
