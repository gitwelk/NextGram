package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.MessageContainsEmojiButton;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProvider;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProviderBuilder;
import org.telegram.ui.Components.blur3.utils.Blur3Utils;
import org.telegram.ui.Components.chat.ViewPositionWatcher;
import org.telegram.utils.glass.source.GlassSource;
import org.telegram.utils.glass.source.GlassSourceBitmap;
import org.telegram.utils.glass.source.GlassSourceColor;
import org.telegram.utils.glass.source.GlassSourceRenderNode;

import java.util.List;
import java.util.function.IntConsumer;

public final class PluginMessageMenuView {

    private static final int PRIMARY_RADIUS_DP = 26;
    private static final int PILL_RADIUS_DP = 28;
    private static final int PRIMARY_PADDING_DP = 6;
    private static final int PILL_PADDING_DP = 4;
    private static final int ROW_HEIGHT_DP = 52;
    private static final int ROW_PADDING_DP = 18;
    private static final int ICON_SIZE_DP = 24;
    private static final int TITLE_GAP_DP = 16;
    private static final int DIVIDER_INSET_DP = 18;
    private static final int BLOCK_GAP_DP = 8;
    private static final int MENU_WIDTH_DP = 200;
    private static final int PILL_BUTTON_SIZE_DP = 48;
    private static final int BACKDROP_DOWNSAMPLE = 8;

    public static final class Backdrop {
        public final BlurredBackgroundDrawableViewFactory factory;
        public final BlurredBackgroundProvider colors;

        public Backdrop(ViewGroup root, ViewPositionWatcher watcher, Theme.ResourcesProvider resourcesProvider) {
            final int surface = Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground, resourcesProvider) | 0xFF000000;
            final GlassSourceColor solid = new GlassSourceColor();
            solid.setColor(surface);
            final GlassSourceBitmap snapshot = new GlassSourceBitmap();
            if (LiteMode.isEnabled(LiteMode.FLAG_CHAT_BLUR)
                    && root.getWidth() >= BACKDROP_DOWNSAMPLE && root.getHeight() >= BACKDROP_DOWNSAMPLE) {
                AndroidUtilities.makeGlobalBlurBitmap(bitmap -> {
                    if (bitmap != null) {
                        snapshot.setBitmap(bitmap);
                        Blur3Utils.checkBitmapSourceMatrixScale(snapshot, root);
                    }
                }, BACKDROP_DOWNSAMPLE, Math.max(1, AndroidUtilities.dp(64) / BACKDROP_DOWNSAMPLE), root, null);
            }
            final boolean captured = snapshot.getBitmap() != null;
            final GlassSource frosted = captured ? snapshot : solid;
            final GlassSource liquid = captured && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ? recordSnapshot(root, snapshot) : frosted;
            factory = new BlurredBackgroundDrawableViewFactory(liquid, frosted, solid);
            factory.setSourceRootView(watcher, root);
            factory.setLiquidGlassEffectAllowed(true);
            colors = new BlurredBackgroundProviderBuilder(resourcesProvider)
                    .setBackgroundColor((r, dark) -> {
                        final int themed = Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground, r) | 0xFF000000;
                        if (!captured) {
                            return themed;
                        }
                        final int tint = dark ? ColorUtils.blendARGB(themed, Color.BLACK, .4f) : themed;
                        return Theme.multAlpha(tint, dark ? .52f : .65f);
                    })
                    .setStrokeColorTop(0x24000000, 0x40FFFFFF)
                    .setStrokeColorBottom(0x16000000, 0x16FFFFFF)
                    .setStrokeWidth(AndroidUtilities.dpf2(.6f), AndroidUtilities.dpf2(.6f))
                    .build();
        }

        @RequiresApi(Build.VERSION_CODES.Q)
        private static GlassSource recordSnapshot(View root, GlassSourceBitmap snapshot) {
            final GlassSourceRenderNode source = new GlassSourceRenderNode(snapshot);
            final Canvas canvas = source.beginRecording(root.getWidth(), root.getHeight());
            snapshot.draw(canvas, 0, 0, root.getWidth(), root.getHeight());
            source.endRecording();
            return source;
        }
    }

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

    public static LinearLayout create(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            Backdrop backdrop,
            List<Entry> primary,
            List<Entry> secondary,
            IntConsumer onAction
    ) {
        final int preferredWidth = AndroidUtilities.dp(Math.max(MENU_WIDTH_DP,
                PILL_BUTTON_SIZE_DP * secondary.size() + 2 * PILL_PADDING_DP));
        LinearLayout root = new LinearLayout(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int width = resolveSize(preferredWidth, widthMeasureSpec);
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec);
            }
        };
        root.setOrientation(LinearLayout.VERTICAL);

        if (!primary.isEmpty()) {
            root.addView(createPrimary(context, resourcesProvider, backdrop, primary, onAction), LayoutParams.matchWrap());
        }
        if (!secondary.isEmpty()) {
            if (!primary.isEmpty()) {
                root.addView(new View(context), LayoutParams.matchHeight(BLOCK_GAP_DP));
            }
            root.addView(createPill(context, resourcesProvider, backdrop, secondary, onAction), LayoutParams.matchWrap());
        }
        return root;
    }

    private static View createPrimary(
            Context context,
            Theme.ResourcesProvider resourcesProvider,
            Backdrop backdrop,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(glass(backdrop, list, PRIMARY_RADIUS_DP, PRIMARY_PADDING_DP));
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
            Backdrop backdrop,
            List<Entry> entries,
            IntConsumer onAction
    ) {
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(glass(backdrop, pill, PILL_RADIUS_DP, PILL_PADDING_DP));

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

    public static void addEmojiPacks(LinearLayout root, Backdrop backdrop, MessageContainsEmojiButton button) {
        root.addView(new View(root.getContext()), LayoutParams.matchHeight(BLOCK_GAP_DP));
        FrameLayout panel = new FrameLayout(root.getContext());
        panel.setBackground(glass(backdrop, panel, 18, 0));
        panel.setClipToOutline(true);
        button.checkWidth = false;
        button.setMinimumHeight(AndroidUtilities.dp(48));
        panel.addView(button, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        root.addView(panel, LayoutParams.matchWrap());
    }

    public static void groupHeaderRows(
            ActionBarPopupWindow.ActionBarPopupWindowLayout popup,
            Backdrop backdrop,
            int gravity
    ) {
        int count = popup.getItemsCount();
        while (count > 0 && popup.getItemAt(count - 1) instanceof ActionBarPopupWindow.GapView) {
            count--;
        }
        if (count == 0) {
            return;
        }

        LinearLayout panel = new LinearLayout(popup.getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setMinimumWidth(AndroidUtilities.dp(MENU_WIDTH_DP));
        panel.setBackground(glass(backdrop, panel, 18, 0));
        panel.setClipToOutline(true);

        View[] rows = new View[count];
        for (int i = 0; i < count; i++) {
            rows[i] = popup.getItemAt(i);
        }
        popup.removeInnerViews();
        for (View row : rows) {
            panel.addView(row);
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = gravity;
        params.bottomMargin = AndroidUtilities.dp(BLOCK_GAP_DP);
        popup.addView(panel, params);
    }

    private static BlurredBackgroundDrawable glass(Backdrop backdrop, View view, int radiusDp, int paddingDp) {
        return backdrop.factory.create(view, true)
                .setColorProvider(backdrop.colors)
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

        static LinearLayout.LayoutParams divider() {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(1));
            params.leftMargin = AndroidUtilities.dp(DIVIDER_INSET_DP);
            params.rightMargin = AndroidUtilities.dp(DIVIDER_INSET_DP);
            return params;
        }

        static LinearLayout.LayoutParams pillButton() {
            return new LinearLayout.LayoutParams(0, AndroidUtilities.dp(PILL_BUTTON_SIZE_DP), 1f);
        }
    }
}
