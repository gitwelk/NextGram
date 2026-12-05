package dev.nextgram.plugin.host;

import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Holds user-originated outgoing messages for the configured delay and replays the
 * original send on the UI thread. The identity set marks the replay so it bypasses the
 * delay once.
 */
public final class PluginOutgoingDelay {

    private static final Set<SendMessagesHelper.SendMessageParams> DELAYED =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<SendMessagesHelper.SendMessageParams> REPLAY =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private PluginOutgoingDelay() {
    }

    public static boolean handle(SendMessagesHelper helper, SendMessagesHelper.SendMessageParams params) {
        if (helper == null || params == null) {
            return false;
        }
        synchronized (REPLAY) {
            if (REPLAY.remove(params)) {
                return false;
            }
        }
        int seconds = PluginPrivacyGate.sendDelaySeconds();
        if (seconds <= 0 || params.scheduleDate != 0 || params.retryMessageObject != null) {
            return false;
        }
        synchronized (DELAYED) {
            DELAYED.add(params);
        }
        AndroidUtilities.runOnUIThread(() -> {
            boolean replay;
            synchronized (DELAYED) {
                replay = DELAYED.remove(params);
            }
            if (replay) {
                synchronized (REPLAY) {
                    REPLAY.add(params);
                }
                helper.sendMessage(params);
            }
        }, seconds * 1000L);
        showToast(seconds);
        return true;
    }

    private static void showToast(int seconds) {
        if (ApplicationLoader.applicationContext == null) {
            return;
        }
        String text = LocaleController.formatString(
                "NextGramPluginSendDelayed",
                R.string.NextGramPluginSendDelayed,
                seconds);
        AndroidUtilities.runOnUIThread(() -> Toast.makeText(
                ApplicationLoader.applicationContext, text, Toast.LENGTH_SHORT).show());
    }
}
