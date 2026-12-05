# Media Playback, Recording, Camera and Speech

This document covers the `Media` capability added in SDK v1. It is additive: the
existing `pickFile`, `readAsset`, `sendPhoto`, `sendDocument`, `sendVoice` and
`sendSticker` calls keep their behavior. The new calls are available in Java and,
through the script bridge, in TypeScript.

The source of truth is `nextgram-plugin-sdk/src/main/java/dev/nextgram/plugin/v1/Media.java`
and `nextgram-plugin-sdk/src/main/java/dev/nextgram/plugin/v1/media/`.

## 1. Permissions

| Permission | Risk | Default | Grants |
| --- | --- | --- | --- |
| `media.playback` | low | on | Open up to two local audio players |
| `media.record` | high | off | Use the microphone to record voice notes |
| `media.camera` | high | off | Capture a photo with a camera app |
| `media.tts` | low | on | Queue text with the system speech engine |

These are new permissions, so every package that declares them must set a `minHost`
range that contains the installed host. Older hosts reject the package at install.

The Android microphone permission (`RECORD_AUDIO`) is requested at the first recording
call. The host shows the system prompt from a host-owned transparent activity. A denied
prompt fails the call with `E_PERMISSION`; the plugin permission stays granted so the
user can try again later.

The camera path uses `ACTION_IMAGE_CAPTURE` with a `FileProvider` output URI. The app
does not request the Android `CAMERA` runtime permission for the external camera app;
the system camera app owns that prompt. A device without a camera app or without a
handler fails with `E_UNSUPPORTED`.

Revoking `media.playback`, `media.record` or `media.tts` stops the matching active
work immediately. Revoking `media.camera` prevents new captures. Unload releases every
player, cancels recordings and shuts the speech engine down; no audio is produced after
unload. Backgrounding the app stops players, cancels an active recording and stops
speech.

## 2. Playback

```java
MediaPlayerHandle player = context.media().openPlayer(
        PlayMediaRequest.builder()
                .source(MediaSource.asset("assets/tone.wav"))
                .volume(0.8f)
                .loop(false)
                .startPositionMs(0)
                .build()).get();

player.play();
player.pause();
player.seekTo(1_500);
long position = player.positionMs();
long duration = player.durationMs();
MediaPlaybackState state = player.state();
player.stop();
player.release();
```

Sources use `MediaSource`:

- `asset("assets/...")` reads a packaged asset and stays inside `assets/`;
- `file(contentUri)` accepts only `content://` URIs served by the host provider under
  its `plugin_media/` cache root; `file://` and absolute paths are rejected with
  `E_INVALID_ARGUMENT`;
- `bytes(...)` is bounded to 16 MB and copied into the plugin cache before playback.

Each plugin may keep at most two open players. A third call fails with `E_LIMIT`.
Release a player when it is no longer needed; `release()` is idempotent. The plugin
cache file created for a `bytes` source is deleted when the player is released, on
unload, or when it fails to open.

State machine: `IDLE -> PREPARING -> READY -> PLAYING <-> PAUSED`, with `COMPLETED`,
`STOPPED` and `ERROR`. `play()` after `COMPLETED` restarts from zero. `stop()` pauses
and returns to the start but keeps the prepared media; `release()` frees it.

Video files are accepted as sources, but the API exposes audio output only. There is no
surface or video renderer in v1; a plugin that needs video draws its own view through
`AndroidHost.openScreen` and a trusted internal API.

### TypeScript

```ts
const player = await context.media.openPlayer({
  source: mediaSource.asset("assets/tone.wav"),
  volume: 0.8,
});
await player.play();
await player.pause();
await player.seek(1500);
const snapshot = await player.snapshot();
await player.release();
```

## 3. Voice recording

```java
VoiceRecording recording = context.media().startVoiceRecording(
        VoiceRecordRequest.builder()
                .maxDurationMs(60_000)
                .maxBytes(8 * 1024 * 1024)
                .fileName("note.m4a")
                .build()).get();

RecordedAudio audio = recording.stop().get();
context.media().sendVoice(SendMediaRequest.builder()
        .account(account)
        .dialogId(dialogId)
        .kind(MediaKind.VOICE)
        .source(MediaSource.file(audio.contentUri()))
        .origin(Origin.PLUGIN_UI)
        .build());
```

Recording format is AAC in an MP4 container (`audio/mp4`). The output file lives in the
plugin cache and is exposed through the host `FileProvider`, so the same
`sendVoice` path works with no additional file permissions. The result carries
`contentUri`, `displayName`, `mimeType`, `size` and `durationMs`.

Limits:

- default maximum duration 60 seconds, hard cap 5 minutes;
- default maximum size 8 MB, hard cap 16 MB;
- one active recording per plugin;
- a recording that is too short to encode fails with `E_INVALID_ARGUMENT` and deletes
  the partial file;
- `cancel()` deletes the file; unload and backgrounding do the same.

The host never keeps a microphone session after `stop()`, `cancel()`, unload or
backgrounding.

## 4. Camera

```java
PickedFile photo = context.media().capturePhoto(
        CapturePhotoRequest.builder()
                .maxBytes(8 * 1024 * 1024)
                .fileName("capture.jpg")
                .build()).get();

context.media().sendPhoto(SendMediaRequest.builder()
        .account(account)
        .dialogId(dialogId)
        .kind(MediaKind.PHOTO)
        .source(MediaSource.file(photo.contentUri()))
        .origin(Origin.PLUGIN_UI)
        .build());
```

`capturePhoto` opens the system camera app through `ACTION_IMAGE_CAPTURE` with a
`FileProvider` URI. The result is a `PickedFile` whose `contentUri` is a private copy of
the photo. The copy is bounded by `maxBytes` (default 8 MB, hard cap 16 MB). A denied or
cancelled capture fails with `E_CANCELLED`; a missing camera app fails with
`E_UNSUPPORTED`; an oversized capture is deleted and fails with `E_INVALID_ARGUMENT`.

The stock Telegram camera UI is not exposed as a plugin entry point. The system camera
fallback is deliberate: it does not depend on Telegram's in-app recorder state, media
permissions or a particular chat.

## 5. Text to speech

```java
context.media().speak(SpeakRequest.builder()
        .text("Hello from a plugin")
        .locale("en-US")
        .rate(1.0f)
        .pitch(1.0f)
        .flushQueue(false)
        .build()).get();

boolean speaking = context.media().isSpeaking();
context.media().stopSpeaking();
```

- text is limited to 4,000 UTF-16 units and must not be blank;
- the queue is bounded to 8 requests; overflow fails with `E_LIMIT`;
- rate and pitch must be in the Android speech-engine range 0.5–2.0; out-of-range values
are rejected with `E_INVALID_ARGUMENT` before the engine clamps them;
- an unavailable locale fails with `E_INVALID_ARGUMENT`;
- `speak` completes when the utterance is accepted by the engine, not when it finishes;
  use `isSpeaking()` for state;
- `stopSpeaking`, unload and backgrounding stop playback immediately;
- the engine is shut down on unload and never speaks afterward.

## 6. File picking and sending

`pickFile` opens `ACTION_OPEN_DOCUMENT` with a host-owned picker activity. The selected
file is copied into the plugin cache with a size cap (default 16 MB, hard cap 32 MB), so
the returned `contentUri` stays readable after the picker closes.

The plugin cache applies one policy to `pick-`, `playback-`, `voice-` and `photo-` files:
a file older than 24 hours is deleted, at most eight files are kept, and total cache
usage is held to 64 MB. Files modified in the last minute are protected from count and
byte pruning so an active recording or player is never removed. Copies are also deleted
on unload or when their request is cancelled or times out.

Plugin media content URIs are limited to the host provider's `plugin_media/` cache root.
The app FileProvider still declares a legacy `/storage/` root path for non-plugin
sharing; plugin sends and playback reject those paths with `E_INVALID_ARGUMENT`, so a
plugin cannot read arbitrary external storage through the provider.

`pickFile` requires `media.read`; sending requires `media.write` and `messages.send`.
`MediaSource.file(file.contentUri())` is the intended send path for both photos and
documents. The picker returns `E_CANCELLED` when the user backs out or the 60-second
request timeout expires.

## 7. Errors

| Code | Meaning |
| --- | --- |
| `E_PERMISSION` | Plugin permission missing or the Android microphone prompt was denied |
| `E_INVALID_ARGUMENT` | Request outside limits, unreadable file or empty recording |
| `E_CANCELLED` | The user cancelled the picker or camera app |
| `E_LIMIT` | Player, recording or speech queue limit reached |
| `E_UNSUPPORTED` | Host build or device lacks the capability |

## 8. Lifecycle summary

| Event | Playback | Recording | Speech | Picker/camera |
| --- | --- | --- | --- | --- |
| `onStop` / background | stop | cancel and delete | stop | no new capture |
| Permission revoked | stop | cancel and delete | stop | blocked |
| `onUnload` | release | cancel and delete | stop and shutdown | cancel pending copy |
| App process death | released | partial file orphaned in cache | stopped | cache cleanup on next pick |

## 9. Example and tests

`nextgram-plugin-ts/examples/ts-media-playback` demonstrates playback, recording,
speech, camera capture and a chat toolbar "Pick and send" action. The JVM tests cover
request validation, limit clamping and the playback state machine in
`TMessagesProj/src/test/java/dev/nextgram/plugin/media/`. Permission tests are in
`PermissionsTest` and `PluginMediaPermissionTest`.

## 10. Platform and emulator notes

- The emulator's virtual microphone records silence or the host loopback depending on
  the AVD configuration; the encoder still produces a valid file.
- The virtual camera scene is available on API 36 AVDs. A headless AVD without a camera
  app fails with `E_UNSUPPORTED`.
- Text to speech depends on an installed engine and voice data. AOSP emulator images
  without Google TTS fail with `E_UNSUPPORTED`; this is a device limitation, not a
  permission failure.
- `ACTION_OPEN_DOCUMENT` is provided by DocumentsUI on standard AOSP and Google images.
- Video rendering is not part of v1; only the audio track is played.
