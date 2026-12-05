package dev.nextgram.plugin.ui;

import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;

import dev.nextgram.plugin.v1.ui.declarative.HapticEffect;

final class PluginHaptics {

    private PluginHaptics() {
    }

    static void play(View view, HapticEffect effect) {
        if (view == null || effect == null) {
            return;
        }
        int constant = constant(effect);
        try {
            view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        } catch (RuntimeException ignored) {
        }
    }

    static int constant(HapticEffect effect) {
        switch (effect) {
            case SELECTION:
                return HapticFeedbackConstants.CLOCK_TICK;
            case LONG_PRESS:
                return HapticFeedbackConstants.LONG_PRESS;
            case SUCCESS:
                return Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.CONFIRM
                        : HapticFeedbackConstants.KEYBOARD_TAP;
            case WARNING:
                return Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.GESTURE_END
                        : HapticFeedbackConstants.LONG_PRESS;
            case ERROR:
                return Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.REJECT
                        : HapticFeedbackConstants.LONG_PRESS;
            case TAP:
            default:
                return HapticFeedbackConstants.KEYBOARD_TAP;
        }
    }
}
