package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.HashMap;
import java.util.Map;

public final class PluginFailureSheet {

    private static final long DEBOUNCE_MS = 3_000L;
    private static final int DEBOUNCE_ENTRIES = 32;

    private static final Map<String, Long> lastShown = new HashMap<>();
    private static PluginFailureSheet current;

    private final Activity activity;
    private final Theme.ResourcesProvider resourcesProvider;
    private final String pluginName;
    private final boolean disabled;

    private BottomSheet sheet;

    private PluginFailureSheet(
            Activity activity,
            Theme.ResourcesProvider resourcesProvider,
            String pluginName,
            boolean disabled
    ) {
        this.activity = activity;
        this.resourcesProvider = resourcesProvider;
        this.pluginName = pluginName;
        this.disabled = disabled;
    }

    public static void show(String pluginId, String pluginName, boolean disabled) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return;
        }
        if (current != null && current.isShowing()) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        Long previous = lastShown.get(pluginId);
        if (previous != null && now - previous < DEBOUNCE_MS) {
            return;
        }
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        BaseFragment fragment = LaunchActivity.getSafeLastFragment();
        Theme.ResourcesProvider provider = fragment != null ? fragment.getResourceProvider() : null;
        if (lastShown.size() > DEBOUNCE_ENTRIES) {
            lastShown.clear();
        }
        lastShown.put(pluginId, now);
        new PluginFailureSheet(activity, provider, displayName(pluginId, pluginName), disabled).open();
    }

    private static String displayName(String pluginId, String pluginName) {
        return TextUtils.isEmpty(pluginName) ? pluginId : pluginName;
    }

    private void open() {
        Context context = activity;
        FrameLayout root = new FrameLayout(context);
        BottomSheet.Builder builder = new BottomSheet.Builder(context, false, resourcesProvider);
        builder.setCustomView(root);
        sheet = builder.create();
        sheet.setCanDismissWithSwipe(true);
        sheet.setOnDismissListener(() -> {
            if (current == this) {
                current = null;
            }
        });
        current = this;
        setContent(root, createContent(context));
        sheet.show();
    }

    private boolean isShowing() {
        return sheet != null && sheet.isShowing();
    }

    private View createContent(Context context) {
        float fontScale = fontScale(context);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(12), AndroidUtilities.dp(24), AndroidUtilities.dp(16));

        content.addView(createHandle(context), LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL));
        content.addView(createErrorIcon(context),
                LayoutHelper.createLinear(64, 64, Gravity.CENTER_HORIZONTAL, 0, 24, 0, 0));

        TextView title = createText(context, 18, Theme.key_windowBackgroundWhiteBlackText, true);
        title.setText(LocaleController.formatString(R.string.NextGramPluginFailureTitle, pluginName));
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            title.setAccessibilityHeading(true);
        }
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 18, 0, 0));

        TextView body = createText(context, 14, Theme.key_windowBackgroundWhiteGrayText2, false);
        StringBuilder bodyText = new StringBuilder(
                LocaleController.getString(R.string.NextGramPluginFailureBody));
        if (disabled) {
            bodyText.append('\n').append(
                    LocaleController.getString(R.string.NextGramPluginFailureDisabled));
        }
        body.setText(bodyText);
        body.setLineSpacing(AndroidUtilities.dp(3) * fontScale, 1f);
        content.addView(body, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 10, 0, 0));

        ButtonWithCounterView button = new ButtonWithCounterView(context, resourcesProvider).setRound();
        button.setText(LocaleController.getString(R.string.NextGramPluginFailureButton));
        button.text.setTextSize(AndroidUtilities.dp(14) * fontScale);
        button.setOnClickListener(view -> dismiss());
        int buttonHeight = Math.max(AndroidUtilities.dp(48),
                Math.round(AndroidUtilities.dp(14) * fontScale) + AndroidUtilities.dp(24));
        // raw-pixel layout params to avoid LayoutHelper's extra dp conversion
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, buttonHeight);
        buttonParams.topMargin = AndroidUtilities.dp(24);
        content.addView(button, buttonParams);
        return content;
    }

    private void setContent(FrameLayout root, View content) {
        ScrollView scrollView = new ScrollView(activity);
        scrollView.setFillViewport(true);
        scrollView.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        ));
        root.removeAllViews();
        root.addView(scrollView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT
        ));
    }

    private void dismiss() {
        if (sheet != null) {
            sheet.dismiss();
        }
    }

    private View createHandle(Context context) {
        View handle = new View(context);
        ThemeBind.fillBackground(
                handle,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(2),
                        Theme.getColor(Theme.key_windowBackgroundWhiteGrayText3, resourcesProvider)),
                ThemeBind.of(Theme.key_windowBackgroundWhiteGrayText3),
                resourcesProvider
        );
        handle.setAlpha(0.45f);
        return handle;
    }

    private View createErrorIcon(Context context) {
        FrameLayout badge = new FrameLayout(context);
        int errorColor = Theme.getColor(Theme.key_text_RedRegular, resourcesProvider);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(Theme.multAlpha(errorColor, 0.12f));
        badge.setBackground(background);
        badge.setContentDescription(LocaleController.getString(R.string.NextGramPluginFailureIcon));

        ImageView icon = new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setImageResource(R.drawable.msg_close);
        ThemeBind.colorFilter(icon, Theme.key_text_RedRegular, resourcesProvider, PorterDuff.Mode.SRC_IN);
        badge.addView(icon, LayoutHelper.createFrame(28, 28, Gravity.CENTER));
        return badge;
    }

    private TextView createText(Context context, float size, int colorKey, boolean bold) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size * fontScale(context));
        view.setGravity(Gravity.CENTER);
        view.setLineSpacing(AndroidUtilities.dp(2) * fontScale(context), 1f);
        if (bold) {
            view.setTypeface(AndroidUtilities.bold());
        }
        ThemeBind.textColor(view, colorKey, resourcesProvider);
        return view;
    }

    private static float fontScale(Context context) {
        return context.getResources().getConfiguration().fontScale;
    }
}
