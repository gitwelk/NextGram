# Crash demo

QA-only example of an intentional runtime failure. The plugin replaces the `settings`
screen with a themed screen whose button throws from `onAction`. Use it to verify that the
app survives a TypeScript plugin failure, shows the failure sheet and keeps running.

This plugin is not meant for distribution. Requires `ui.screens`.

```sh
nextgram-plugin build
nextgram-plugin pack --unsigned
nextgram-plugin verify build/*.ngp
```
