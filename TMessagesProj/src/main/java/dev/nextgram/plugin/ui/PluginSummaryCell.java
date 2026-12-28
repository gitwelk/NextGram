package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

public class PluginSummaryCell extends LinearLayout {

    private final ImageView iconView;
    private final TextView titleView;
    private final TextView summaryView;
    private final ImageView chevronView;

    public PluginSummaryCell(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(AndroidUtilities.dp(60));
        setPadding(0, AndroidUtilities.dp(10), 0, AndroidUtilities.dp(10));

        iconView = new ImageView(context);
        iconView.setScaleType(ImageView.ScaleType.CENTER);
        ThemeBind.colorFilter(iconView, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        addView(iconView, LayoutHelper.createLinear(
                24, 24, Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 0 : 21, 0, LocaleController.isRTL ? 21 : 0, 0
        ));

        LinearLayout textLayout = new LinearLayout(context);
        textLayout.setOrientation(VERTICAL);
        addView(textLayout, LayoutHelper.createLinear(
                0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 14 : 14, 0, LocaleController.isRTL ? 14 : 14, 0
        ));

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        textLayout.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        summaryView = new TextView(context);
        summaryView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        summaryView.setMaxLines(2);
        summaryView.setEllipsize(TextUtils.TruncateAt.END);
        summaryView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(summaryView, Theme.key_windowBackgroundWhiteGrayText2);
        textLayout.addView(summaryView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0
        ));

        chevronView = new ImageView(context);
        chevronView.setImageResource(R.drawable.msg_arrowright);
        chevronView.setScaleType(ImageView.ScaleType.CENTER);
        chevronView.setScaleX(LocaleController.isRTL ? -1f : 1f);
        ThemeBind.colorFilter(chevronView, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        chevronView.setVisibility(GONE);
        addView(chevronView, LayoutHelper.createLinear(
                24, 24, Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 14 : 0, 0, LocaleController.isRTL ? 0 : 14, 0
        ));
    }

    public void setContent(int iconRes, CharSequence title, CharSequence summary) {
        iconView.setImageResource(iconRes);
        titleView.setText(title);
        summaryView.setText(summary);
    }

    public void setChevronVisible(boolean visible) {
        chevronView.setVisibility(visible ? VISIBLE : GONE);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                heightMeasureSpec
        );
    }
}
