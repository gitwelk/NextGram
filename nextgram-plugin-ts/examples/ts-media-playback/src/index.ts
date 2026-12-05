import {
  button,
  column,
  definePlugin,
  divider,
  mediaSource,
  text,
  type MediaPlayer,
  type SettingsScreen,
  type VoiceRecording,
} from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    let status = "Ready";
    let player: MediaPlayer | null = null;
    let recording: VoiceRecording | null = null;

    const screen: SettingsScreen = () =>
      column({
        style: { padding: 16, gap: 8, background: "appearance.surface" },
        children: [
          text("Media demo", { style: { fontSize: 20, fontWeight: "bold" } }),
          text(status),
          divider(),
          button("Play tone", { onPress: "play" }),
          button("Pause", { onPress: "pause" }),
          button("Resume", { onPress: "resume" }),
          button("Stop and release", { onPress: "stop" }),
          divider(),
          button("Record a voice note", { onPress: "record" }),
          button("Stop recording", { onPress: "stopRecord" }),
          divider(),
          button("Speak", { onPress: "speak" }),
          button("Stop speech", { onPress: "stopSpeech" }),
          divider(),
          button("Take a photo", { onPress: "capture" }),
          text("Use this chat's overflow menu to pick a photo or document and send it."),
        ],
      });

    screen.onAction = async (action) => {
      try {
        switch (action) {
          case "play": {
            if (player === null) {
              player = await context.media.openPlayer({
                source: mediaSource.asset("assets/tone.wav"),
                volume: 0.8,
              });
            }
            await player.play();
            status = "Playing tone";
            break;
          }
          case "pause":
            await player?.pause();
            status = "Paused";
            break;
          case "resume":
            await player?.play();
            status = "Playing tone";
            break;
          case "stop":
            if (player !== null) {
              await player.stop();
              await player.release();
              player = null;
            }
            status = "Stopped";
            break;
          case "record":
            recording = await context.media.startVoiceRecording({
              maxDurationMs: 5_000,
              maxBytes: 2 * 1024 * 1024,
            });
            status = "Recording for up to 5 seconds";
            break;
          case "stopRecord": {
            if (recording === null) {
              status = "No recording is active";
              break;
            }
            const audio = await recording.stop();
            recording = null;
            status = `Recorded ${audio.durationMs} ms, ${audio.size} bytes`;
            break;
          }
          case "speak":
            await context.media.speak({
              text: "NextGram plugins can speak. This is a media demo.",
              locale: "en-US",
              rate: 1,
              pitch: 1,
            });
            status = "Speaking";
            break;
          case "stopSpeech":
            await context.media.stopSpeaking();
            status = "Speech stopped";
            break;
          case "capture": {
            const photo = await context.media.capturePhoto({ maxBytes: 8 * 1024 * 1024 });
            status = `Captured ${photo.displayName} (${photo.size} bytes)`;
            break;
          }
          default:
            break;
        }
      } catch (error) {
        status = `Error: ${String(error)}`;
        context.logger.warn(`Media demo action failed: ${String(error)}`);
      }
      context.ui.invalidate();
    };

    context.contributions.addSettingsEntry({
      id: "media",
      title: "Media demo",
      subtitle: "Playback, recording, camera, speech",
      screen,
      onAction: screen.onAction,
    });

    context.contributions.addChatToolbarAction({
      id: "pick-send",
      title: "Pick and send",
      permission: "media.read",
      handler: async ({ account, dialogId }) => {
        try {
          const file = await context.media.pickFile({
            kind: "DOCUMENT",
            maxBytes: 8 * 1024 * 1024,
          });
          const request = {
            account,
            dialogId,
            kind: file.mimeType.startsWith("image/") ? ("PHOTO" as const) : ("DOCUMENT" as const),
            source: mediaSource.file(file.contentUri, file.mimeType, file.displayName),
            caption: "Picked by a NextGram plugin",
            origin: "PLUGIN_UI" as const,
          };
          if (request.kind === "PHOTO") {
            await context.media.sendPhoto(request);
          } else {
            await context.media.sendDocument(request);
          }
          status = `Sent ${file.displayName}`;
        } catch (error) {
          status = `Pick failed: ${String(error)}`;
          context.logger.warn(`Pick and send failed: ${String(error)}`);
        }
      },
    });
  },
});
