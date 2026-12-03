package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

import dev.nextgram.plugin.theme.MappedTheme;

public class ThemePreviewView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final int window;
    private final int windowGray;
    private final int actionBar;
    private final int actionBarText;
    private final int primary;
    private final int secondary;
    private final int accent;
    private final int divider;
    private final int bubbleIn;
    private final int bubbleOut;
    private final int bubbleTextIn;
    private final int bubbleTextOut;
    private final int chatBackground;
    private final int dialog;
    private final int dialogText;
    private final int button;
    private final int buttonText;
    private final int badge;
    private final int badgeText;

    public ThemePreviewView(Context context, MappedTheme theme) {
        super(context);
        window = theme.colorInt("windowBackgroundWhite");
        windowGray = theme.colorInt("windowBackgroundGray");
        actionBar = theme.colorInt("actionBarDefault");
        actionBarText = theme.colorInt("actionBarDefaultTitle");
        primary = theme.colorInt("windowBackgroundWhiteBlackText");
        secondary = theme.colorInt("windowBackgroundWhiteGrayText2");
        accent = theme.colorInt("featuredStickers_addButton");
        divider = theme.colorInt("divider");
        bubbleIn = theme.colorInt("chat_inBubble");
        bubbleOut = theme.colorInt("chat_outBubble");
        bubbleTextIn = theme.colorInt("chat_messageTextIn");
        bubbleTextOut = theme.colorInt("chat_messageTextOut");
        chatBackground = theme.colorInt("chat_wallpaper");
        dialog = theme.colorInt("dialogBackground");
        dialogText = theme.colorInt("dialogTextBlack");
        button = theme.colorInt("featuredStickers_addButton");
        buttonText = theme.colorInt("featuredStickers_buttonText");
        badge = theme.colorInt("chats_unreadCounter");
        badgeText = theme.colorInt("chats_unreadCounterText");
        textPaint.setTypeface(Typeface.DEFAULT);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, AndroidUtilities.dp(460));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float barHeight = AndroidUtilities.dp(52);
        canvas.drawColor(window);
        drawActionBar(canvas, width, barHeight);
        float listTop = barHeight;
        float listBottom = AndroidUtilities.dp(190);
        drawChatList(canvas, width, listTop, listBottom);
        float chatTop = listBottom;
        float chatBottom = AndroidUtilities.dp(292);
        drawChat(canvas, width, chatTop, chatBottom);
        drawDialog(canvas, width, chatBottom);
    }

    private void drawActionBar(Canvas canvas, float width, float height) {
        paint.setColor(actionBar);
        canvas.drawRect(0, 0, width, height, paint);
        textPaint.setColor(actionBarText);
        textPaint.setTextSize(AndroidUtilities.dp(17));
        textPaint.setFakeBoldText(true);
        canvas.drawText("NextGram", AndroidUtilities.dp(20), height / 2f + AndroidUtilities.dp(6), textPaint);
        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(AndroidUtilities.dp(12));
        paint.setColor(actionBarText);
        paint.setAlpha(170);
        canvas.drawCircle(width - AndroidUtilities.dp(56), height / 2f, AndroidUtilities.dp(8), paint);
        canvas.drawCircle(width - AndroidUtilities.dp(28), height / 2f, AndroidUtilities.dp(8), paint);
        paint.setAlpha(255);
    }

    private void drawChatList(Canvas canvas, float width, float top, float bottom) {
        float rowHeight = (bottom - top) / 3f;
        for (int i = 0; i < 3; i++) {
            float rowTop = top + rowHeight * i;
            if (i % 2 == 1) {
                paint.setColor(windowGray);
                canvas.drawRect(0, rowTop, width, rowTop + rowHeight, paint);
            }
            paint.setColor(i == 0 ? accent : secondary);
            canvas.drawCircle(AndroidUtilities.dp(34), rowTop + rowHeight / 2f, AndroidUtilities.dp(18), paint);
            paint.setColor(primary);
            textPaint.setColor(primary);
            textPaint.setTextSize(AndroidUtilities.dp(14));
            textPaint.setFakeBoldText(true);
            canvas.drawText(i == 0 ? "NextGram team" : "Contact " + (i + 1),
                    AndroidUtilities.dp(64), rowTop + rowHeight / 2f - AndroidUtilities.dp(4), textPaint);
            textPaint.setFakeBoldText(false);
            textPaint.setColor(secondary);
            textPaint.setTextSize(AndroidUtilities.dp(12));
            canvas.drawText("Latest message preview", AndroidUtilities.dp(64),
                    rowTop + rowHeight / 2f + AndroidUtilities.dp(14), textPaint);
            if (i == 0) {
                paint.setColor(badge);
                canvas.drawCircle(width - AndroidUtilities.dp(30), rowTop + rowHeight / 2f - AndroidUtilities.dp(4),
                        AndroidUtilities.dp(11), paint);
                textPaint.setColor(badgeText);
                textPaint.setTextSize(AndroidUtilities.dp(10));
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("3", width - AndroidUtilities.dp(30),
                        rowTop + rowHeight / 2f, textPaint);
                textPaint.setTextAlign(Paint.Align.LEFT);
            }
            paint.setColor(divider);
            canvas.drawRect(AndroidUtilities.dp(64), rowTop + rowHeight - AndroidUtilities.dp(1), width, rowTop + rowHeight, paint);
        }
    }

    private void drawChat(Canvas canvas, float width, float top, float bottom) {
        paint.setColor(chatBackground);
        canvas.drawRect(0, top, width, bottom, paint);
        drawBubble(canvas, top + AndroidUtilities.dp(16), width * 0.08f, width * 0.72f,
                bubbleIn, bubbleTextIn, "Incoming bubble");
        drawBubble(canvas, top + AndroidUtilities.dp(58), width * 0.28f, width * 0.92f,
                bubbleOut, bubbleTextOut, "Outgoing bubble");
        drawBubble(canvas, top + AndroidUtilities.dp(100), width * 0.08f, width * 0.6f,
                bubbleIn, bubbleTextIn, "Reply text");
    }

    private void drawBubble(Canvas canvas, float top, float left, float right, int color, int textColor, String text) {
        float height = AndroidUtilities.dp(34);
        rect.set(left, top, right, top + height);
        paint.setColor(color);
        canvas.drawRoundRect(rect, AndroidUtilities.dp(12), AndroidUtilities.dp(12), paint);
        textPaint.setColor(textColor);
        textPaint.setTextSize(AndroidUtilities.dp(12));
        canvas.drawText(text, left + AndroidUtilities.dp(12), top + AndroidUtilities.dp(21), textPaint);
    }

    private void drawDialog(Canvas canvas, float width, float top) {
        float left = AndroidUtilities.dp(28);
        float right = width - AndroidUtilities.dp(28);
        rect.set(left, top + AndroidUtilities.dp(8), right, getHeight() - AndroidUtilities.dp(12));
        paint.setColor(dialog);
        canvas.drawRoundRect(rect, AndroidUtilities.dp(16), AndroidUtilities.dp(16), paint);
        textPaint.setColor(dialogText);
        textPaint.setTextSize(AndroidUtilities.dp(15));
        textPaint.setFakeBoldText(true);
        canvas.drawText("Theme dialog", left + AndroidUtilities.dp(18), top + AndroidUtilities.dp(38), textPaint);
        textPaint.setFakeBoldText(false);
        textPaint.setColor(secondary);
        textPaint.setTextSize(AndroidUtilities.dp(12));
        canvas.drawText("Buttons and selected states use the same palette.",
                left + AndroidUtilities.dp(18), top + AndroidUtilities.dp(62), textPaint);
        float buttonTop = getHeight() - AndroidUtilities.dp(64);
        float buttonBottom = getHeight() - AndroidUtilities.dp(32);
        rect.set(left + AndroidUtilities.dp(18), buttonTop, left + AndroidUtilities.dp(120), buttonBottom);
        paint.setColor(button);
        canvas.drawRoundRect(rect, AndroidUtilities.dp(10), AndroidUtilities.dp(10), paint);
        textPaint.setColor(buttonText);
        textPaint.setTextSize(AndroidUtilities.dp(13));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Apply", rect.centerX(), rect.centerY() + AndroidUtilities.dp(5), textPaint);
        textPaint.setColor(accent);
        canvas.drawText("Cancel", rect.right + AndroidUtilities.dp(48), rect.centerY() + AndroidUtilities.dp(5), textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
    }
}
