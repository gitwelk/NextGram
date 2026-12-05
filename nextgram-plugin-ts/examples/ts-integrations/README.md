# Integrations demo

Exercises the P8 host integrations from TypeScript:

- a sandbox file round-trip: `mkdir`, atomic `write`, `stat`, `read`, `list` and `usage`;
- clipboard write followed by a permission-gated read;
- a `wss://` WebSocket echo against `wss://ws.postman-echo.com/raw`;
- a last-known location fix behind the `location` permission check;
- a bounded contacts page behind `contacts.read`.

The example uses the `files.*`, `clipboard.*`, `location.*`, `contacts.*` and
`webSockets.*` bridge methods. The manifest declares `files.read`, `files.write`,
`clipboard.read`, `clipboard.write`, `location`, `contacts.read` and `network`; grant the
high-risk ones in the install sheet before running it.

```sh
pnpm install
pnpm --filter nextgram-example-ts-integrations build
pnpm --filter nextgram-example-ts-integrations pack
nextgram-plugin verify build/*.ngp
```

Open **NextGram Settings → Plugins → Integrations demo** and use the buttons. Each
action writes a one-line result into the screen.

## Boundaries

- Sandbox paths are relative to `files/` inside the plugin's private no-backup
  directory. Absolute paths, `..`, backslashes, null bytes and symlinks are rejected.
  The quota is 20 MB per plugin and 1 MB per file, and directory listings are bounded.
- Clipboard calls run on the main thread and only while NextGram is focused. Android 12
  and later shows its own clipboard-access toast on every read and the system may hide
  clipboard contents from a background app.
- Location is a single fix or the last known value, never continuous tracking.
- Contacts are paged, read-only and limited to id, display name and normalized phone
  numbers.
- The WebSocket is `wss://` only, uses the same public-address policy as HTTP, allows at
  most two sockets, caps a message at 1 MB and closes when the app goes to the
  background or the plugin is unloaded.
