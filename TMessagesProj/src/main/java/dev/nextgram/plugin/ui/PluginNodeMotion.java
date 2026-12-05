package dev.nextgram.plugin.ui;

import android.content.Context;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import org.telegram.messenger.AndroidUtilities;

import dev.nextgram.plugin.v1.ui.declarative.NodeAnimation;
import dev.nextgram.plugin.v1.ui.declarative.PressFeedback;

final class PluginNodeMotion {

    private PluginNodeMotion() {
    }

    static void applyEnter(View view, Context context, NodeAnimation animation) {
        if (view == null || animation == null || !enabled(context)) {
            return;
        }
        float density = view.getResources().getDisplayMetrics().density;
        float duration = Math.max(1, animation.durationMs());
        long startDelay = Math.max(0, animation.delayMs());
        Interpolator interpolator = interpolator(animation.easing());
        switch (animation.effect()) {
            case FADE:
                float targetAlpha = view.getAlpha();
                view.setAlpha(0f);
                whenAttached(view, () -> view.animate()
                        .alpha(targetAlpha)
                        .setDuration((long) duration)
                        .setStartDelay(startDelay)
                        .setInterpolator(interpolator)
                        .withLayer()
                        .start());
                break;
            case SLIDE:
                float distance = (float) animation.distanceDp() * density;
                float dx = 0;
                float dy = 0;
                switch (animation.direction()) {
                    case END:
                        dx = isRtl(view) ? -distance : distance;
                        break;
                    case UP:
                        dy = distance;
                        break;
                    case DOWN:
                        dy = -distance;
                        break;
                    case START:
                    default:
                        dx = isRtl(view) ? distance : -distance;
                        break;
                }
                view.setTranslationX(dx);
                view.setTranslationY(dy);
                whenAttached(view, () -> view.animate()
                        .translationX(0)
                        .translationY(0)
                        .setDuration((long) duration)
                        .setStartDelay(startDelay)
                        .setInterpolator(interpolator)
                        .withLayer()
                        .start());
                break;
            case SCALE:
                float from = (float) animation.scale();
                view.setScaleX(from);
                view.setScaleY(from);
                whenAttached(view, () -> view.animate()
                        .scaleX(1)
                        .scaleY(1)
                        .setDuration((long) duration)
                        .setStartDelay(startDelay)
                        .setInterpolator(interpolator)
                        .withLayer()
                        .start());
                break;
            default:
                break;
        }
    }

    static void applyPulse(View view, Context context, NodeAnimation animation) {
        if (view == null || animation == null || !enabled(context)) {
            return;
        }
        if (animation.effect() == NodeAnimation.Effect.SLIDE) {
            applyEnter(view, context, animation);
            return;
        }
        int cycles = animation.repeat() <= 0 ? 1 : animation.repeat();
        int half = Math.max(1, animation.durationMs() / 2);
        long startDelay = Math.max(0, animation.delayMs());
        whenAttached(view, () -> pulse(view, animation, cycles, half, startDelay));
    }

    private static void pulse(
            View view, NodeAnimation animation, int remaining, int half, long startDelay) {
        switch (animation.effect()) {
            case FADE:
                float high = view.getAlpha() > 0f ? view.getAlpha() : 1f;
                pulseAlpha(view, high, Math.max(0f, high * 0.4f),
                        half, remaining, startDelay, animation);
                break;
            case SCALE:
                pulseScale(view, (float) animation.scale(),
                        half, remaining, startDelay, animation);
                break;
            default:
                break;
        }
    }

    private static void pulseAlpha(
            View view,
            float high,
            float low,
            int half,
            int remaining,
            long startDelay,
            NodeAnimation animation
    ) {
        view.animate()
                .alpha(low)
                .setDuration(half)
                .setStartDelay(startDelay)
                .setInterpolator(interpolator(animation.easing()))
                .withEndAction(() -> view.animate()
                        .alpha(high)
                        .setDuration(half)
                        .setInterpolator(interpolator(animation.easing()))
                        .withEndAction(() -> {
                            if (remaining > 1) {
                                pulseAlpha(view, high, low, half, remaining - 1, 0, animation);
                            }
                        })
                        .start())
                .start();
    }

    private static void pulseScale(
            View view,
            float from,
            int half,
            int remaining,
            long startDelay,
            NodeAnimation animation
    ) {
        view.animate()
                .scaleX(from)
                .scaleY(from)
                .setDuration(half)
                .setStartDelay(startDelay)
                .setInterpolator(interpolator(animation.easing()))
                .withEndAction(() -> view.animate()
                        .scaleX(1)
                        .scaleY(1)
                        .setDuration(half)
                        .setInterpolator(interpolator(animation.easing()))
                        .withEndAction(() -> {
                            if (remaining > 1) {
                                pulseScale(view, from, half, remaining - 1, 0, animation);
                            }
                        })
                        .start())
                .start();
    }

    static void pressDown(View view, PressFeedback press) {
        if (view == null || press == null || !enabled(view.getContext())) {
            return;
        }
        float duration = Math.max(1, press.durationMs());
        view.animate()
                .scaleX((float) press.scale())
                .scaleY((float) press.scale())
                .alpha((float) press.alpha())
                .setDuration((long) duration)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    static void pressUp(View view, PressFeedback press, float targetAlpha) {
        if (view == null || press == null || !enabled(view.getContext())) {
            return;
        }
        view.animate()
                .scaleX(1)
                .scaleY(1)
                .alpha(targetAlpha)
                .setDuration((long) Math.max(1, press.durationMs()))
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    static boolean enabled(Context context) {
        try {
            if (!AndroidUtilities.shouldEnableAnimation()) {
                return false;
            }
            return AndroidUtilities.getAnimatorDurationScale() > 0f;
        } catch (RuntimeException error) {
            return true;
        }
    }

    private static Interpolator interpolator(NodeAnimation.Easing easing) {
        switch (easing) {
            case LINEAR:
                return new LinearInterpolator();
            case ACCELERATE:
                return new AccelerateInterpolator();
            case OVERSHOOT:
                return new OvershootInterpolator();
            case DECELERATE:
            default:
                return new DecelerateInterpolator();
        }
    }

    private static boolean isRtl(View view) {
        return view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }

    private static void whenAttached(View view, Runnable action) {
        if (view.isAttachedToWindow()) {
            action.run();
            return;
        }
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View attached) {
                attached.removeOnAttachStateChangeListener(this);
                action.run();
            }

            @Override
            public void onViewDetachedFromWindow(View detached) {
                detached.removeOnAttachStateChangeListener(this);
            }
        });
    }
}
