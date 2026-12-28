package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

public class PluginSettingsRowCell extends FrameLayout {

    private static final int MIN_HEIGHT_DP = 50;
    private static final int TEXT_VERTICAL_PADDING_DP = 12;
    private static final int SUBTITLE_TOP_PADDING_DP = 10;
    private static final int SUBTITLE_BOTTOM_PADDING_DP = 10;
    private static final int SUBTITLE_GAP_DP = 2;
    private static final int TEXT_HORIZONTAL_PADDING_DP = 21;
    private static final int TEXT_ICON_PADDING_DP = 58;
    private static final int END_PADDING_DP = 21;
    private static final int ARROW_RESERVE_DP = 44;
    private static final int DIVIDER_INSET_DP = 20;

    public int id;
    private final TextView titleView;
    private final TextView subtitleView;
    private final TextView valueView;
    private final ImageView arrowView;
    private ImageView leadingIcon;
    private boolean hasIcon;
    private boolean hasSubtitle;
    private boolean hasValue;
    private boolean showArrow;
    private boolean needDivider;

    public PluginSettingsRowCell(Context context) {
        super(context);

        titleView = new TextView(context);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setMaxLines(2);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        addView(titleView, LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? END_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP,
                0,
                LocaleController.isRTL ? TEXT_HORIZONTAL_PADDING_DP : END_PADDING_DP,
                0
        ));

        subtitleView = new TextView(context);
        ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        subtitleView.setVisibility(GONE);
        addView(subtitleView, LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? END_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP,
                0,
                LocaleController.isRTL ? TEXT_HORIZONTAL_PADDING_DP : END_PADDING_DP,
                0
        ));

        valueView = new TextView(context);
        ThemeBind.textColor(valueView, Theme.key_windowBackgroundWhiteValueText);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        valueView.setVisibility(GONE);
        addView(valueView, LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                END_PADDING_DP,
                0,
                END_PADDING_DP,
                0
        ));

        arrowView = new ImageView(context);
        arrowView.setImageResource(R.drawable.msg_arrowright);
        arrowView.setScaleType(ImageView.ScaleType.CENTER);
        arrowView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (LocaleController.isRTL) {
            arrowView.setScaleX(-1f);
        }
        ThemeBind.colorFilter(arrowView, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        arrowView.setVisibility(GONE);
        addView(arrowView, LayoutHelper.createFrame(
                24,
                24,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                14,
                0,
                14,
                0
        ));
    }

    public void bind(
            CharSequence title,
            CharSequence subtitle,
            CharSequence value,
            Drawable icon,
            boolean arrow,
            boolean accent,
            boolean divider
    ) {
        titleView.setText(title);
        ThemeBind.textColor(titleView, accent ? Theme.key_windowBackgroundWhiteBlueText4 : Theme.key_windowBackgroundWhiteBlackText);

        hasSubtitle = !TextUtils.isEmpty(subtitle);
        subtitleView.setText(subtitle);
        subtitleView.setVisibility(hasSubtitle ? VISIBLE : GONE);

        hasValue = !TextUtils.isEmpty(value);
        valueView.setText(value);
        valueView.setVisibility(hasValue ? VISIBLE : GONE);

        showArrow = arrow;
        arrowView.setVisibility(arrow ? VISIBLE : GONE);

        setLeadingIcon(icon, accent);
        needDivider = divider;
        setWillNotDraw(!divider);
        requestLayout();
    }

    private void setLeadingIcon(Drawable drawable, boolean accent) {
        hasIcon = drawable != null;
        if (leadingIcon == null) {
            if (drawable == null) {
                return;
            }
            leadingIcon = new ImageView(getContext());
            leadingIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            leadingIcon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(leadingIcon, LayoutHelper.createFrame(
                    24,
                    24,
                    (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                    21,
                    0,
                    21,
                    0
            ));
        }
        ThemeBind.colorFilter(leadingIcon, accent ? Theme.key_windowBackgroundWhiteBlueIcon : Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        leadingIcon.setImageDrawable(drawable);
        leadingIcon.setVisibility(hasIcon ? VISIBLE : GONE);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int startPadding = AndroidUtilities.dp(hasIcon ? TEXT_ICON_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP);
        int endPadding = AndroidUtilities.dp(showArrow ? ARROW_RESERVE_DP : END_PADDING_DP);
        int valueSpace = 0;
        if (hasValue) {
            int maxValueWidth = Math.max(0, (width - startPadding - endPadding) / 2);
            valueView.measure(
                    MeasureSpec.makeMeasureSpec(maxValueWidth, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            );
            valueSpace = valueView.getMeasuredWidth() + AndroidUtilities.dp(12);
        }
        int textWidth = Math.max(0, width - startPadding - endPadding - valueSpace);
        titleView.measure(
                MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int minHeight = AndroidUtilities.dp(MIN_HEIGHT_DP);
        int height;
        if (hasSubtitle) {
            subtitleView.measure(
                    MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            );
            int contentHeight = titleView.getMeasuredHeight()
                    + AndroidUtilities.dp(SUBTITLE_GAP_DP)
                    + subtitleView.getMeasuredHeight();
            height = Math.max(
                    minHeight,
                    contentHeight + AndroidUtilities.dp(SUBTITLE_TOP_PADDING_DP + SUBTITLE_BOTTOM_PADDING_DP)
            );
        } else {
            height = Math.max(
                    minHeight,
                    titleView.getMeasuredHeight() + AndroidUtilities.dp(TEXT_VERTICAL_PADDING_DP)
            );
        }
        if (showArrow) {
            arrowView.measure(
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY)
            );
        }
        if (leadingIcon != null && leadingIcon.getVisibility() == VISIBLE) {
            leadingIcon.measure(
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY)
            );
        }
        setMeasuredDimension(width, height + (needDivider ? 1 : 0));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        int height = bottom - top - (needDivider ? 1 : 0);
        int startPadding = AndroidUtilities.dp(hasIcon ? TEXT_ICON_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP);
        int textLeft = LocaleController.isRTL
                ? width - startPadding - titleView.getMeasuredWidth()
                : startPadding;
        if (hasSubtitle) {
            int totalHeight = titleView.getMeasuredHeight()
                    + AndroidUtilities.dp(SUBTITLE_GAP_DP)
                    + subtitleView.getMeasuredHeight();
            int titleTop = Math.max(AndroidUtilities.dp(SUBTITLE_TOP_PADDING_DP), (height - totalHeight) / 2);
            titleView.layout(textLeft, titleTop, textLeft + titleView.getMeasuredWidth(), titleTop + titleView.getMeasuredHeight());
            int subTop = titleTop + titleView.getMeasuredHeight() + AndroidUtilities.dp(SUBTITLE_GAP_DP);
            int subLeft = LocaleController.isRTL
                    ? width - startPadding - subtitleView.getMeasuredWidth()
                    : startPadding;
            subtitleView.layout(subLeft, subTop, subLeft + subtitleView.getMeasuredWidth(), subTop + subtitleView.getMeasuredHeight());
        } else {
            int titleTop = (height - titleView.getMeasuredHeight()) / 2;
            titleView.layout(textLeft, titleTop, textLeft + titleView.getMeasuredWidth(), titleTop + titleView.getMeasuredHeight());
        }
        if (leadingIcon != null && leadingIcon.getVisibility() == VISIBLE) {
            int iconTop = (height - leadingIcon.getMeasuredHeight()) / 2;
            int iconLeft = LocaleController.isRTL
                    ? width - AndroidUtilities.dp(21) - leadingIcon.getMeasuredWidth()
                    : AndroidUtilities.dp(21);
            leadingIcon.layout(iconLeft, iconTop, iconLeft + leadingIcon.getMeasuredWidth(), iconTop + leadingIcon.getMeasuredHeight());
        }
        if (showArrow) {
            int arrowTop = (height - arrowView.getMeasuredHeight()) / 2;
            int arrowLeft = LocaleController.isRTL
                    ? AndroidUtilities.dp(14)
                    : width - AndroidUtilities.dp(14) - arrowView.getMeasuredWidth();
            arrowView.layout(arrowLeft, arrowTop, arrowLeft + arrowView.getMeasuredWidth(), arrowTop + arrowView.getMeasuredHeight());
        }
        if (hasValue) {
            int endPadding = AndroidUtilities.dp(showArrow ? ARROW_RESERVE_DP : END_PADDING_DP);
            int valueTop = (height - valueView.getMeasuredHeight()) / 2;
            int valueLeft = LocaleController.isRTL
                    ? endPadding
                    : width - endPadding - valueView.getMeasuredWidth();
            valueView.layout(valueLeft, valueTop, valueLeft + valueView.getMeasuredWidth(), valueTop + valueView.getMeasuredHeight());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (needDivider) {
            int inset = AndroidUtilities.dp(hasIcon ? TEXT_ICON_PADDING_DP : DIVIDER_INSET_DP);
            canvas.drawLine(
                    LocaleController.isRTL ? 0 : inset,
                    getMeasuredHeight() - 1,
                    getMeasuredWidth() - (LocaleController.isRTL ? inset : 0),
                    getMeasuredHeight() - 1,
                    Theme.dividerPaint
            );
        }
    }
}
