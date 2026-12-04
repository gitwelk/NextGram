package dev.nextgram.plugin.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import java.util.concurrent.Future;

final class PluginRenderContainer extends FrameLayout {

    private final ProgressBar progress;
    private Future<?> pending;
    private volatile boolean cancelled;

    PluginRenderContainer(Context context) {
        super(context);
        progress = new ProgressBar(context);
        progress.setIndeterminate(true);
        addView(progress, new LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    void track(Future<?> task) {
        if (cancelled) {
            task.cancel(true);
            return;
        }
        pending = task;
    }

    boolean isCancelled() {
        return cancelled;
    }

    boolean showContent(View content) {
        if (cancelled || content == null) {
            return false;
        }
        pending = null;
        removeAllViews();
        addView(content, new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return true;
    }

    void clear() {
        if (cancelled) {
            return;
        }
        pending = null;
        removeAllViews();
    }

    void cancel() {
        if (cancelled) {
            return;
        }
        cancelled = true;
        Future<?> task = pending;
        pending = null;
        removeAllViews();
        if (task != null) {
            task.cancel(true);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancel();
        super.onDetachedFromWindow();
    }
}
