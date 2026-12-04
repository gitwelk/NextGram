package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

import dev.nextgram.plugin.v1.ui.declarative.CanvasOp;

/**
 * Draws a retained display list. No plugin code runs during measure or draw.
 */
public final class PluginCanvasView extends View {

    public interface GestureListener {
        void onGesture(String action, float x, float y);

        void onLongPress(String action, float x, float y);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final GestureDetector gestures;
    private List<CanvasOp> ops;
    private String action;
    private GestureListener listener;
    private float density;

    public PluginCanvasView(Context context) {
        super(context);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapUp(MotionEvent event) {
                if (listener != null && action != null) {
                    listener.onGesture(action, event.getX(), event.getY());
                }
                return action != null;
            }

            @Override
            public void onLongPress(MotionEvent event) {
                if (listener != null && action != null) {
                    listener.onLongPress(action, event.getX(), event.getY());
                }
            }
        });
    }

    public void setDisplayList(List<CanvasOp> ops) {
        this.ops = ops;
        invalidate();
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setGestureListener(GestureListener listener) {
        this.listener = listener;
    }

    public void setDensity(float density) {
        this.density = density;
        invalidate();
    }

    public List<CanvasOp> displayList() {
        return ops;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (ops == null) {
            return;
        }
        int saves = 0;
        for (CanvasOp op : ops) {
            if (op == null || op.op() == null) {
                continue;
            }
            switch (op.op()) {
                case SAVE:
                    canvas.save();
                    saves++;
                    break;
                case RESTORE:
                    if (saves > 0) {
                        canvas.restore();
                        saves--;
                    }
                    break;
                case TRANSLATE:
                    canvas.translate(dp(op.x()), dp(op.y()));
                    break;
                case ROTATE:
                    canvas.rotate((float) op.degrees());
                    break;
                case SCALE:
                    canvas.scale((float) op.x(), (float) op.y());
                    break;
                case ALPHA:
                    canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(),
                            (int) Math.max(0, Math.min(255, op.value() * 255)), Canvas.ALL_SAVE_FLAG);
                    saves++;
                    break;
                case RECT:
                    paint.setColor(color(op.color()));
                    paint.setStyle(Paint.Style.FILL);
                    rect.set(dp(op.x()), dp(op.y()), dp(op.x() + op.w()), dp(op.y() + op.h()));
                    canvas.drawRoundRect(rect, dp(op.radius()), dp(op.radius()), paint);
                    break;
                case CIRCLE:
                    paint.setColor(color(op.color()));
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(dp(op.x()), dp(op.y()), dp(op.r()), paint);
                    break;
                case LINE:
                    paint.setColor(color(op.color()));
                    paint.setStrokeWidth(dp(op.width()));
                    paint.setStyle(Paint.Style.STROKE);
                    canvas.drawLine(dp(op.x1()), dp(op.y1()), dp(op.x2()), dp(op.y2()), paint);
                    break;
                case PATH:
                    path.reset();
                    paint.setColor(color(op.color()));
                    paint.setStrokeWidth(dp(op.width()));
                    paint.setStyle(op.fill() ? Paint.Style.FILL : Paint.Style.STROKE);
                    canvas.drawPath(path, paint);
                    break;
                case TEXT:
                    paint.setColor(color(op.color()));
                    paint.setTextSize(sp(op.size()));
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawText(op.text(), dp(op.x()), dp(op.y()), paint);
                    break;
                case CLIP:
                    rect.set(dp(op.x()), dp(op.y()), dp(op.x() + op.w()), dp(op.y() + op.h()));
                    canvas.save();
                    saves++;
                    canvas.clipRect(rect);
                    break;
                case IMAGE:
                    break;
                default:
                    break;
            }
        }
        while (saves > 0) {
            canvas.restore();
            saves--;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (action == null) {
            return false;
        }
        return gestures.onTouchEvent(event);
    }

    private float dp(double value) {
        return (float) value * density;
    }

    private float sp(double value) {
        return (float) value * getResources().getDisplayMetrics().scaledDensity;
    }

    private static int color(String value) {
        if (value == null) {
            return Color.BLACK;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException error) {
            return Color.BLACK;
        }
    }
}
