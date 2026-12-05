# Media demo

This example exercises the media capability:

- play, pause, resume, seek and release a packaged tone;
- record a short voice note, then stop it and read the duration and size;
- speak text through the system text-to-speech engine;
- capture a photo with the system camera app;
- pick a photo or document and send it to the current chat from the chat overflow menu.

The demo screen is under **NextGram settings → Plugin settings → Media demo**. The
"Pick and send" action is in the chat overflow menu. Open Saved Messages to try the send
without notifying anyone.

Permissions: `ui.settings`, `ui.chat`, `messages.send`, `media.read`, `media.write`,
`media.playback`, `media.record`, `media.camera`, `media.tts`.

Build:

```sh
pnpm --filter nextgram-example-ts-media-playback build
pnpm --filter nextgram-example-ts-media-playback pack
```
