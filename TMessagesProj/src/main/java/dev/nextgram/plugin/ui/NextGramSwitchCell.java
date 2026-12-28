package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;

public class NextGramSwitchCell extends FrameLayout {

    private static final int MIN_HEIGHT_DP = 50;
    private static final int TEXT_VERTICAL_PADDING_DP = 12;
    private static final int SUBTITLE_TOP_PADDING_DP = 10;
    private static final int SUBTITLE_BOTTOM_PADDING_DP = 10;
    private static final int SUBTITLE_GAP_DP = 2;
    private static final int TEXT_HORIZONTAL_PADDING_DP = 21;
    private static final int TEXT_ICON_PADDING_DP = 58;
    private static final int TEXT_SWITCH_RESERVE_DP = 64;
    private static final int DIVIDER_INSET_DP = 20;

    public int id;
    private final TextView textView;
    private final TextView subtitleView;
    private final Switch checkBox;
    private ImageView leadingIcon;
    private boolean hasIcon;
    private boolean hasSubtitle;
    private boolean needDivider;
    private boolean controlEnabled = true;

    public NextGramSwitchCell(Context context) {
        super(context);

        textView = new TextView(context);
        ThemeBind.textColor(textView, Theme.key_windowBackgroundWhiteBlackText);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        textView.setMaxLines(2);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        textView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        addView(textView, LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? TEXT_SWITCH_RESERVE_DP : TEXT_HORIZONTAL_PADDING_DP,
                0,
                LocaleController.isRTL ? TEXT_HORIZONTAL_PADDING_DP : TEXT_SWITCH_RESERVE_DP,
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
                LocaleController.isRTL ? TEXT_SWITCH_RESERVE_DP : TEXT_HORIZONTAL_PADDING_DP,
                0,
                LocaleController.isRTL ? TEXT_HORIZONTAL_PADDING_DP : TEXT_SWITCH_RESERVE_DP,
                0
        ));

        checkBox = new Switch(context);
        addView(checkBox, LayoutHelper.createFrame(
                37,
                40,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                22,
                0,
                22,
                0
        ));
    }

    public void setTextAndCheck(CharSequence text, boolean checked, boolean divider, boolean animated) {
        setTextAndCheck(text, null, null, checked, divider, animated);
    }

    public void setTextAndCheck(
            CharSequence text,
            CharSequence subtitle,
            Drawable icon,
            boolean checked,
            boolean divider,
            boolean animated
    ) {
        textView.setText(text);
        hasSubtitle = !TextUtils.isEmpty(subtitle);
        subtitleView.setText(subtitle);
        subtitleView.setVisibility(hasSubtitle ? VISIBLE : GONE);
        setLeadingIcon(icon);
        checkBox.setChecked(checked, animated);
        needDivider = divider;
        setWillNotDraw(!divider);
        requestLayout();
    }

    public void setLeadingIcon(Drawable drawable) {
        hasIcon = drawable != null;
        if (leadingIcon == null) {
            if (drawable == null) {
                updateHorizontalMargins();
                return;
            }
            leadingIcon = new ImageView(getContext());
            leadingIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            leadingIcon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            ThemeBind.colorFilter(leadingIcon, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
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
        leadingIcon.setImageDrawable(drawable);
        leadingIcon.setVisibility(hasIcon ? VISIBLE : GONE);
        updateHorizontalMargins();
    }

    private void updateHorizontalMargins() {
        int start = hasIcon ? TEXT_ICON_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP;
        int left = AndroidUtilities.dp(LocaleController.isRTL ? TEXT_SWITCH_RESERVE_DP : start);
        int right = AndroidUtilities.dp(LocaleController.isRTL ? start : TEXT_SWITCH_RESERVE_DP);
        for (TextView view : new TextView[]{textView, subtitleView}) {
            LayoutParams params = (LayoutParams) view.getLayoutParams();
            if (params.leftMargin != left || params.rightMargin != right) {
                params.leftMargin = left;
                params.rightMargin = right;
                view.setLayoutParams(params);
            }
        }
    }

    public void setEnabled(boolean value, boolean animated) {
        super.setEnabled(value);
        checkBox.setEnabled(value);
        float alpha = value ? 1.0f : 0.5f;
        if (!animated) {
            controlEnabled = value;
            textView.animate().cancel();
            subtitleView.animate().cancel();
            checkBox.animate().cancel();
            if (leadingIcon != null) {
                leadingIcon.animate().cancel();
                leadingIcon.setAlpha(alpha);
            }
            textView.setAlpha(alpha);
            subtitleView.setAlpha(alpha);
            checkBox.setAlpha(alpha);
            return;
        }
        if (controlEnabled != value) {
            controlEnabled = value;
            textView.animate().alpha(alpha).setDuration(200).start();
            subtitleView.animate().alpha(alpha).setDuration(200).start();
            checkBox.animate().alpha(alpha).setDuration(200).start();
            if (leadingIcon != null) {
                leadingIcon.animate().alpha(alpha).setDuration(200).start();
            }
        }
    }

    public Switch getCheckBox() {
        return checkBox;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int startPadding = hasIcon ? TEXT_ICON_PADDING_DP : TEXT_HORIZONTAL_PADDING_DP;
        int textWidth = Math.max(0, width
                - AndroidUtilities.dp(startPadding)
                - AndroidUtilities.dp(TEXT_SWITCH_RESERVE_DP));
        textView.measure(
                MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int contentHeight = textView.getMeasuredHeight();
        int minHeight = AndroidUtilities.dp(MIN_HEIGHT_DP);
        int height;
        if (hasSubtitle) {
            subtitleView.measure(
                    MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            );
            contentHeight += AndroidUtilities.dp(SUBTITLE_GAP_DP) + subtitleView.getMeasuredHeight();
            height = Math.max(
                    minHeight,
                    contentHeight + AndroidUtilities.dp(SUBTITLE_TOP_PADDING_DP + SUBTITLE_BOTTOM_PADDING_DP)
            );
        } else {
            height = Math.max(
                    minHeight,
                    contentHeight + AndroidUtilities.dp(TEXT_VERTICAL_PADDING_DP)
            );
        }
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height + (needDivider ? 1 : 0), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int height = bottom - top - (needDivider ? 1 : 0);
        if (hasSubtitle) {
            int totalHeight = textView.getMeasuredHeight()
                    + AndroidUtilities.dp(SUBTITLE_GAP_DP)
                    + subtitleView.getMeasuredHeight();
            int textTop = Math.max(AndroidUtilities.dp(SUBTITLE_TOP_PADDING_DP), (height - totalHeight) / 2);
            textView.layout(
                    textView.getLeft(),
                    textTop,
                    textView.getRight(),
                    textTop + textView.getMeasuredHeight()
            );
            int subTop = textTop + textView.getMeasuredHeight() + AndroidUtilities.dp(SUBTITLE_GAP_DP);
            subtitleView.layout(
                    subtitleView.getLeft(),
                    subTop,
                    subtitleView.getRight(),
                    subTop + subtitleView.getMeasuredHeight()
            );
        } else {
            int textTop = (height - textView.getMeasuredHeight()) / 2;
            textView.layout(
                    textView.getLeft(),
                    textTop,
                    textView.getRight(),
                    textTop + textView.getMeasuredHeight()
            );
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checkBox.isChecked());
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
