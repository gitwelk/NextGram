package dev.nextgram.plugin.resources;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.UserConfig;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import dev.nextgram.plugin.v1.host.SoundRole;

public final class AndroidSoundHooks implements AndroidResourceApplier.SoundHooks {

    private static volatile Map<SoundRole, String> active = Collections.emptyMap();

    public static String activePath(SoundRole role) {
        return role != null ? active.get(role) : null;
    }

    @Override
    public synchronized void soundsApplied(Map<SoundRole, String> sounds) {
        Map<SoundRole, String> next = copy(sounds);
        Map<SoundRole, String> previous = active;
        active = next;
        if (previous.equals(next)) {
            return;
        }
        refresh(notificationSoundChanged(previous, next));
    }

    @Override
    public synchronized void soundsReset() {
        Map<SoundRole, String> previous = active;
        if (previous.isEmpty()) {
            return;
        }
        active = Collections.emptyMap();
        refresh(previous.containsKey(SoundRole.NOTIFICATION));
    }

    static boolean notificationSoundChanged(
            Map<SoundRole, String> previous,
            Map<SoundRole, String> next
    ) {
        return !Objects.equals(path(previous), path(next));
    }

    private static String path(Map<SoundRole, String> sounds) {
        return sounds != null ? sounds.get(SoundRole.NOTIFICATION) : null;
    }

    private static Map<SoundRole, String> copy(Map<SoundRole, String> sounds) {
        Map<SoundRole, String> copy = new EnumMap<>(SoundRole.class);
        if (sounds != null) {
            for (Map.Entry<SoundRole, String> entry : sounds.entrySet()) {
                if (entry.getValue() != null) {
                    copy.put(entry.getKey(), entry.getValue());
                }
            }
        }
        return copy.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(copy);
    }

    private static void refresh(boolean notificationSoundChanged) {
        AndroidUtilities.runOnUIThread(() -> {
            for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
                if (!UserConfig.getInstance(account).isClientActivated()) {
                    continue;
                }
                NotificationsController controller = NotificationsController.getInstance(account);
                controller.resetResourceSounds();
                if (notificationSoundChanged) {
                    controller.deleteAllNotificationChannels();
                }
            }
        });
    }
}
