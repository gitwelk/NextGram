package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LoadingDrawable;

public class RepositorySkeletonCell extends View {

    private static final int[] TITLE_WIDTHS = { 148, 182, 164 };
    private static final int[] SUMMARY_WIDTHS = { 216, 188, 234 };
    private static final int[] META_WIDTHS = { 92, 108, 84 };

    private final LoadingDrawable avatarDrawable;
    private final LoadingDrawable lineDrawable;
    private final Paint dividerPaint;
    private final int variant;
    private final boolean divider;

    public RepositorySkeletonCell(Context context, int variant, boolean divider) {
        super(context);
        this.variant = variant;
        this.divider = divider;
        setWillNotDraw(false);

        avatarDrawable = new LoadingDrawable();
        avatarDrawable.setColors(
                Theme.multAlpha(Theme.getColor(Theme.key_listSelector), 1.25f),
                Theme.multAlpha(Theme.getColor(Theme.key_listSelector), .8f)
        );
        avatarDrawable.setRadiiDp(12);

        lineDrawable = new LoadingDrawable();
        lineDrawable.setColors(
                Theme.multAlpha(Theme.getColor(Theme.key_listSelector), 1.25f),
                Theme.multAlpha(Theme.getColor(Theme.key_listSelector), .8f)
        );
        lineDrawable.setRadiiDp(4);

        dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Theme.getColor(Theme.key_divider));
        dividerPaint.setStrokeWidth(Math.max(1, AndroidUtilities.dp(0.5f)));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(82), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getMeasuredWidth();
        int avatarLeft = LocaleController.isRTL
                ? width - AndroidUtilities.dp(69)
                : AndroidUtilities.dp(21);
        avatarDrawable.setBounds(
                avatarLeft,
                AndroidUtilities.dp(17),
                avatarLeft + AndroidUtilities.dp(48),
                AndroidUtilities.dp(65)
        );
        avatarDrawable.draw(canvas);

        int available = width - AndroidUtilities.dp(97);
        drawLine(canvas, width,
                Math.min(AndroidUtilities.dp(TITLE_WIDTHS[variant % TITLE_WIDTHS.length]), available),
                AndroidUtilities.dp(14), AndroidUtilities.dp(10));
        drawLine(canvas, width,
                Math.min(AndroidUtilities.dp(SUMMARY_WIDTHS[variant % SUMMARY_WIDTHS.length]), available),
                AndroidUtilities.dp(34), AndroidUtilities.dp(8));
        drawLine(canvas, width,
                Math.min(AndroidUtilities.dp(META_WIDTHS[variant % META_WIDTHS.length]), available),
                AndroidUtilities.dp(54), AndroidUtilities.dp(8));

        if (divider) {
            int start = LocaleController.isRTL ? 0 : AndroidUtilities.dp(81);
            int end = width - (LocaleController.isRTL ? AndroidUtilities.dp(81) : 0);
            canvas.drawLine(start, getMeasuredHeight() - 1, end, getMeasuredHeight() - 1, dividerPaint);
        }
        invalidate();
    }

    private void drawLine(Canvas canvas, int width, int lineWidth, int top, int height) {
        int left = LocaleController.isRTL
                ? width - AndroidUtilities.dp(81) - lineWidth
                : AndroidUtilities.dp(81);
        lineDrawable.setBounds(left, top, left + lineWidth, top + height);
        lineDrawable.draw(canvas);
    }
}
