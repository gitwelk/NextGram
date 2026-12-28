package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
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
    private static final int TEXT_HORIZONTAL_PADDING_DP = 21;
    private static final int TEXT_SWITCH_RESERVE_DP = 64;
    private static final int DIVIDER_INSET_DP = 20;

    public int id;
    private final TextView textView;
    private final Switch checkBox;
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
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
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
        textView.setText(text);
        checkBox.setChecked(checked, animated);
        needDivider = divider;
        setWillNotDraw(!divider);
        requestLayout();
    }

    public void setEnabled(boolean value, boolean animated) {
        super.setEnabled(value);
        checkBox.setEnabled(value);
        float alpha = value ? 1.0f : 0.5f;
        if (!animated) {
            controlEnabled = value;
            textView.animate().cancel();
            checkBox.animate().cancel();
            textView.setAlpha(alpha);
            checkBox.setAlpha(alpha);
            return;
        }
        if (controlEnabled != value) {
            controlEnabled = value;
            textView.animate().alpha(alpha).setDuration(200).start();
            checkBox.animate().alpha(alpha).setDuration(200).start();
        }
    }

    public Switch getCheckBox() {
        return checkBox;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int textWidth = Math.max(0, width
                - AndroidUtilities.dp(TEXT_HORIZONTAL_PADDING_DP)
                - AndroidUtilities.dp(TEXT_SWITCH_RESERVE_DP));
        textView.measure(
                MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int height = Math.max(
                AndroidUtilities.dp(MIN_HEIGHT_DP),
                textView.getMeasuredHeight() + AndroidUtilities.dp(TEXT_VERTICAL_PADDING_DP)
        );
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height + (needDivider ? 1 : 0), MeasureSpec.EXACTLY)
        );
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
            int inset = AndroidUtilities.dp(DIVIDER_INSET_DP);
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
