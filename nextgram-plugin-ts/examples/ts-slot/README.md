# Slot QA board

Places a labelled marker in every slot that the current host actually attaches. Use it to
confirm placement, ordering, theme refresh, RTL and removal on disable or safe mode.

Requires `ui.chatlist`, `ui.settings`, `ui.chat`, `ui.profile` and `ui.screens`.

## Attached slots

| Slot | Where the marker appears |
| --- | --- |
| `chat_list_header` | Below the chat-list action bar, above the stock list |
| `chat_list_footer` | Bottom edge of the chat-list content |
| `settings_header` | Below the settings action bar |
| `settings_footer` | Bottom edge of the settings content |
| `chat_header` | Below the chat action bar, over the message list |
| `chat_composer` | Directly above the message input island |
| `profile_header` | Below the profile action bar |
| `main_navigation_start` | Above the main tab bar, on the leading edge |
| `main_navigation_end` | Above the main tab bar, on the trailing edge |

The catalogue also contains `message_bubble_header`, `message_bubble_footer`,
`chat_list_item_badge` and `notification_footer`. Those keys register successfully but
do not render yet; see `docs/plugins/screens.md` for the reasons.

## Exercise one slot at a time

`src/index.ts` keeps the active slots in `ENABLED_SLOTS`. Remove or comment out entries to
leave the other screens clean, then rebuild:

```sh
pnpm --filter nextgram-example-ts-slot build
pnpm --filter nextgram-example-ts-slot exec nextgram-plugin pack --unsigned
```

The build writes `build/ts-slot.ngp`. Install it with `adb install -r` or through the
plugin manager. Every marker uses `appearance.surface`, so switch the app theme to check
that the slot is recreated with the current colors. Change the app language to an RTL
locale to check that leading and trailing placements flip.

Disabling the plugin, revoking a permission or entering safe mode must remove every
marker immediately; no stock screen may keep an empty host view.
