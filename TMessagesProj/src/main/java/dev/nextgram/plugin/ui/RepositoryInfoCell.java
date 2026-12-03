package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

public class RepositoryInfoCell extends LinearLayout {

    private final TextView titleView;
    private final TextView valueView;
    private final Paint dividerPaint;
    private boolean divider;

    public RepositoryInfoCell(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(10),
                AndroidUtilities.dp(21), AndroidUtilities.dp(10));

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT
        ));

        valueView = new TextView(context);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        valueView.setSingleLine(false);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        valueView.setLineSpacing(AndroidUtilities.dp(2), 1f);
        valueView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(valueView, Theme.key_windowBackgroundWhiteValueText);
        addView(valueView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                0, 2, 0, 0
        ));

        dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Theme.getColor(Theme.key_divider));
        dividerPaint.setStrokeWidth(Math.max(1, AndroidUtilities.dp(0.5f)));
    }

    public void setInfo(CharSequence title, CharSequence value, boolean monospace, int maxLines,
                        boolean divider) {
        titleView.setText(title);
        valueView.setTypeface(monospace ? Typeface.MONOSPACE : Typeface.DEFAULT);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, monospace ? 13 : 14);
        valueView.setMaxLines(maxLines);
        valueView.setText(value);
        this.divider = divider;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (divider) {
            int start = AndroidUtilities.dp(21);
            int end = getMeasuredWidth() - AndroidUtilities.dp(21);
            canvas.drawLine(start, getMeasuredHeight() - 1, end,
                    getMeasuredHeight() - 1, dividerPaint);
        }
    }
}
