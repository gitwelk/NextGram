# Resource overrides

`ResourcesHost` owns fonts, notification and in-app sounds, the outgoing ringtone,
reaction sounds, wallpaper, icon packs, allowlisted strings, haptics, motion and
status/navigation bar chrome. `AppearanceHost` keeps colors, blur and avatar shape.

## 1. One atomic provider

```java
ResourcesHost resources = context.require(ResourcesHost.class);
resources.apply(AppResources.builder()
        .font(FontRole.REGULAR, "assets/fonts/regular.ttf")
        .font(FontRole.BOLD, "assets/fonts/bold.ttf")
        .sound(SoundRole.NOTIFICATION, "assets/sounds/notify.ogg")
        .wallpaper(WallpaperSpec.asset("assets/wallpaper.webp").withBlur(0.2f))
        .string("settings.title", "Settings")
        .build());
```

Validation is all-or-nothing. A single invalid asset or key fails the whole set with
`E_RESOURCE_INVALID` and applies nothing. A runtime load failure for one role keeps the
applier's previous value for that role; the provider stack's `resourcesBelow` helper
exists but is not wired into the host yet.

Providers form a stack ordered by successful apply time. A plugin occupies exactly one
entry; a second successful apply updates it and moves it to the top with a new monotonic
sequence number. A late completion with an older sequence number is discarded.
Disabling or uninstalling a provider removes its entry and re-applies the current top
provider or stock, without a restart.

Only one resource provider is active. The manager shows its name and a kernel-owned
**Reset resources** action that clears the whole stack. Safe mode resets resources.

## 2. Limits

| Resource | Rules |
| --- | --- |
| Font | TTF/OTF, 8 MB each, max 8 files; roles regular/medium/bold/italic/mono/code; `sfnt`/`OTTO`/`true`/`ttcf` magic |
| Sound | OGG/MP3/WAV, 5 MB each, max 16 files, max 60 s; roles notification/inAppSent/inAppReceived/reaction/ringtone |
| Wallpaper | PNG/WebP, 10 MB, max 4096x4096; asset, gradient (2–8 colors) or solid; optional blur/dim |
| Icon | PNG/WebP, 1 MB, 512x512, max 128; keys from the host icon catalogue |
| String | Plain text, max 2,000 chars, max 200; allowlisted non-security keys only |
| Haptic | 1–8 steps, max 2 s total; the six `HapticRole` values |
| Motion | Duration 0–5,000 ms; the six `MotionRole` values |
| Total copied assets | 32 MB per plugin |

Assets are copied from the package into the plugin cache and made read-only. The host
never loads an asset directly from the package.

## 3. Fonts

Fonts are copied into the plugin cache and loaded as host `Typeface` objects. The
applier publishes them to `AndroidUtilities`, which owns the process-wide typeface
cache. The following seams consult the active role before returning a stock typeface:

- `AndroidUtilities.bold()` uses the `bold` role, then `medium`, then stock;
- `AndroidUtilities.getTypeface("fonts/rmedium.ttf")` uses `medium`;
- `AndroidUtilities.getTypeface("fonts/rextrabold.ttf")` and `fonts/rbold*` use `bold`;
- italic and mono stock paths use the `italic` and `mono` roles;
- `regular` answers explicit `fonts/rregular*` lookups.

Text that cached a `Typeface` before the apply refreshes on the next screen creation.
Reset clears the published roles and the next lookup returns stock. Per-role fallback is
deterministic: a role that fails to load keeps the previous provider value for that role,
then stock.

Stock body text is the framework default `Typeface`, not a path passed through
`AndroidUtilities.getTypeface`. The `regular` role therefore reaches host-requested
regular text but does not replace the default body font of every `TextView`; `medium`,
`bold`, `italic` and `mono` are the roles with broad UI coverage.

### 3.1 Font from a picked file

`FontHost` imports one font file chosen through `Media.pickFile`, keeps a private copy in
the plugin data directory and applies it to every font role:

```java
FontHost font = context.require(FontHost.class);
context.media().pickFile(PickFileRequest.builder()
        .kind(MediaKind.DOCUMENT)
        .maxBytes(FontHost.MAX_FONT_BYTES)
        .mimeTypes(new String[]{"font/*", "application/octet-stream"})
        .build())
    .thenCompose(picked -> font.applyFromUri(picked.contentUri()));

font.restore();
font.clear();
```

- `applyFromUri` accepts a `content://` or `file://` TTF/OTF/TTC up to 8 MB, checks the
  `sfnt`, `OTTO`, `true` or `ttcf` magic and loads the file before replacing the stored
  copy.
- `restore` re-applies the stored copy after a restart. `hasStoredFont` reports whether
  it exists.
- `clear` deletes the stored copy and restores stock typefaces. Disabling, unloading or
  revoking `ui.resources` clears the applied font; uninstall removes the stored copy.
- One plugin can own the picked font at a time. A newer apply replaces the previous
  file. A second font provider that applies later takes the process-wide roles; the
  first provider's reset does not clear the second.
- The font is applied to `regular`, `medium`, `bold`, `italic`, `mono` and `code`.
  Synthetic bold and italic come from `Typeface.create`; `medium` uses the regular
  weight because a single picked file does not provide separate weights.
- `ResourcesHost` remains the path for packaged font assets. `FontHost` is the path for
  a user-picked file. Both paths write the same process-wide roles, so do not mix them
  in one setup: a later `ResourcesHost` apply or reset can replace or clear the picked
  font. Call `restore()` afterwards when the picked font should stay active.

## 4. Sounds

The applier copies sounds into the plugin cache and publishes the notification sound to
`NotificationsController`. When a notification is prepared:

- the per-chat user sound wins over every plugin value;
- otherwise the plugin `notification` sound replaces the global channel sound;
- the channel id includes a hash of the effective sound, so a new channel is created for
  a plugin sound and the old channel is not reused;
- in-app received and sent samples load from the plugin cache instead of the stock
  `sound_in`/`sound_out` resources;
- `reaction` is validated and stored but is not consumed yet; the notification path
  currently reads only `notification`, `inAppSent` and `inAppReceived`.

Apply and reset release the loaded `SoundPool` samples. Notification channels are deleted
only when the notification sound identifier actually changes; font, string or in-app-only
sound updates never clear channels. When only in-app samples change, the existing
channels are left untouched. `ringtone` is validated and stored but not yet consumed by
the VoIP ringtone path.

## 5. Wallpaper and chrome

A wallpaper becomes the process-wide `Theme.getCachedWallpaper()` result, so new chat and
tablet backgrounds use it: an asset is decoded from the plugin cache, a solid becomes a
color, a gradient becomes a linear gradient. Asset dimensions are read first, sampled
down to at most 4096 px per edge and treated as "no wallpaper" when the file is corrupt.
A gradient with fewer than two colors falls back to a solid color or no wallpaper. An
asset copy failure rejects the apply before the provider is committed, so the state never
reports a wallpaper the applier did not load. Blur and dim are not applied by
`ResourcesHost`; use `WallpaperHost` for a device image with blur. Existing chat screens
keep their current background until recreated.

### 5.1 Wallpaper from a picked image

`WallpaperHost` imports an image chosen through `Media.pickFile`, keeps a private copy in
the plugin data directory, applies wallpaper-only blur and restores it on the next start:

```java
WallpaperHost wallpaper = context.require(WallpaperHost.class);
context.media().pickFile(PickFileRequest.builder()
        .kind(MediaKind.PHOTO)
        .maxBytes(16L * 1024 * 1024)
        .mimeTypes(new String[]{"image/*"})
        .build())
    .thenCompose(picked -> wallpaper.applyFromUri(picked.contentUri(), 40));

wallpaper.setBlur(75);
wallpaper.clear();
```

- `applyFromUri` accepts a `content://` or `file://` image up to 16 MB, decodes it and
  stores a private copy; the picker temp file may disappear afterwards.
- Blur is `1..100`, applied to the wallpaper bitmap itself and independent of
  `AppearanceHost` blur strength. `Better Blur` therefore does not change it.
- `restore(blur)` re-applies the stored copy after a process restart.
- `setBlur` re-decodes the stored copy; it fails when no wallpaper is stored.
- `clear` deletes the stored copy and restores the theme background.
- The state is per plugin. Disabling, unloading or revoking `ui.resources` clears the
  applied wallpaper; uninstall removes the stored copy with the plugin data directory.
- `hasStoredWallpaper` reports whether the private copy exists.

Status and navigation bar colors are applied to the current activity window when the
`chrome` declaration is present. Screen changes may reapply Telegram's own bar colors;
the override is therefore best-effort and screen-scoped rather than permanent. Reset
clears the plugin wallpaper and restores the theme's action-bar and window colors.

Protected surfaces may be tinted by a global wallpaper or bar color; that is the
documented residual. They never receive plugin views or data.

## 6. Icons and strings

`IconKey` is a stable host catalogue used by plugin UI, settings entries, the tab bar and
the chat list. A plugin maps a key to a packaged PNG/WebP image. Unknown keys are
rejected. SVG is not accepted by the validator because Android cannot decode it without
an extra renderer.

Wired key consumers:

| Key | Consumer |
| --- | --- |
| `tab.chat`, `tab.contacts` | Main tab bar icon |
| `settings.icon` | Settings tab and host settings entries |
| `chat.action.reply` | Reply preview icon in the chat input panel |
| `chat.action.forward`, `chat.action.delete` | Selected-message action bar items |

`chatlist.badge` is accepted and stored but is not wired: the unread counter in the chat
list is drawn directly with `Paint` and a path, not a drawable, so replacing it safely
needs a dedicated badge renderer. This is the remaining documented-only icon override.

`StringKey` is an allowlist of non-security labels. Keys with prefixes `login.`,
`passcode.`, `payment.`, `permission.`, `consent.`, `warning.`, `secret.` and
`plugin_manager.` are rejected, as are keys marked security. String overrides never
change the installer, consent, safe mode or plugin manager.

The resolver is consulted by `LocaleController` for `app.name`, `tab.chats`,
`tab.contacts`, `chat_list.title` and `settings.title`. `profile.title` layers over the
profile tab label; `tab.profile` itself is not in the allowlist and is rejected. Plugin
settings entries and the plugin manager resolve values whose fallback starts with
`plugin.ui.`. Reset returns the stock localized text on the next `LocaleController`
lookup.

## 7. State and reset

`state()` returns whether a provider is active, its plugin id, the overridden kinds and
the apply timestamp. `reset()` pops the calling plugin. A failed apply leaves the
current stack unchanged and completes the future exceptionally. Concurrent applies
cannot land out of order.

Reset clears fonts, sounds, icons, strings, wallpaper and chrome, then republishes stock
values. Removing one provider re-applies the top provider; a role it does not override
keeps the previous applied value until the next apply or reset.
