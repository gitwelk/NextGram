# Theme Plugins

Themes are the safest kind of plugin: they contain data, not code. The format can
describe colors, fonts, wallpapers and in-app icons; this release applies color
palettes only. A theme cannot execute code, load native libraries or access messages.

Status: **color themes delivered**. The package format and verifier accept
`kind: "theme"`, `PluginThemeRuntime` applies a single active color theme through the
existing theme engine, and preview/apply/revert plus a Themes section in the plugin
manager are implemented. Wallpapers, fonts and in-app icons are parsed and validated
but not rendered yet. `.attheme` import remains the upstream flow, not a `.ngp` theme.
This document is the design; sections that are still targets are marked below.

## 1. Package

A theme plugin is a normal `.ngp` package with:

```json
{
  "kind": "theme",
  "theme": "theme/theme.json",
  "platforms": ["*"],
  "permissions": []
}
```

The payload layout:

```
plugin.json
theme/theme.json
assets/
  icon.png
  wallpaper.webp
  fonts/Inter-Regular.ttf
  ...
```

No DEX, no JavaScript, no XML drawables, no SVG.

## 2. `theme/theme.json`

```json
{
  "formatVersion": 1,
  "base": "dark",
  "colors": {
    "window.background": "#0E1117",
    "window.backgroundGray": "#0A0D12",
    "actionBar.background": "#0E1117",
    "chat.background": "#0A0D12",
    "chat.bubbleIn": "#1A1F27",
    "chat.bubbleOut": "#2B5CFF",
    "text.primary": "#F5F7FA",
    "text.secondary": "#8B93A1",
    "accent": "#6D8BFF",
    "divider": "#1F2630",
    "link": "#6D8BFF",
    "button.background": "#2B5CFF",
    "button.text": "#FFFFFF",
    "badge": "#FF5C5C",
    "dialog.background": "#151A22",
    "notification.background": "#151A22"
  },
  "wallpaper": {
    "asset": "assets/wallpaper.webp",
    "mode": "cover",
    "dim": 0.15
  },
  "fonts": {
    "regular": "assets/fonts/Inter-Regular.ttf",
    "medium": "assets/fonts/Inter-Medium.ttf",
    "bold": "assets/fonts/Inter-Bold.ttf"
  },
  "icons": {
    "settings": "assets/icons/settings.webp",
    "messageAction": "assets/icons/action.webp"
  }
}
```

### 2.1 Base

`base` is required and is one of:

- `light`
- `dark`
- `amoled`

The base provides defaults for every token the theme does not override. A theme is a
palette overlay, not a full copy of Telegram's theme system. This keeps theme packages
small and compatible with upstream changes.

### 2.2 Colors

- Values are `#RRGGBB` or `#AARRGGBB`.
- Colors with alpha are composited by the host.
- Unknown token names are ignored with a warning. This is how new tokens can be added
  without breaking older clients.
- The host checks contrast for primary text, secondary text and buttons. A failing
  check is a warning in the theme preview, not a hard error.
- The initial token set is semantic, not tied to upstream `Theme.key_*` names. The host
  maps tokens to all required upstream keys, including selected states, ripples,
  dividers, bubbles, badges, sheets, dialogs and the action bar.

Initial token set:

| Token | Used for |
| --- | --- |
| `window.background` | Main window and list background |
| `window.backgroundGray` | Grouped settings background |
| `actionBar.background` | Action bar and toolbar |
| `actionBar.text` | Action bar title and icons |
| `chat.background` | Chat canvas behind bubbles |
| `chat.bubbleIn` | Incoming bubble |
| `chat.bubbleOut` | Outgoing bubble |
| `chat.bubbleTextIn` | Incoming bubble text |
| `chat.bubbleTextOut` | Outgoing bubble text |
| `chat.service` | Service message background |
| `text.primary` | Primary text |
| `text.secondary` | Secondary text and subtitles |
| `text.disabled` | Disabled text |
| `accent` | Accent, selected state, links |
| `divider` | Dividers and separators |
| `link` | Links in messages and profiles |
| `button.background` | Primary button fill |
| `button.text` | Primary button text |
| `badge` | Unread and mention badges |
| `dialog.background` | Dialogs and bottom sheets |
| `dialog.text` | Dialog text |
| `notification.background` | Notification cards and banners |
| `selection.background` | Text selection and list selection |
| `danger` | Destructive actions |
| `warning` | Warnings |
| `success` | Success states |

The final list is frozen with the first public SDK; adding a token is an additive change.

### 2.3 Wallpaper

```json
"wallpaper": {
  "asset": "assets/wallpaper.webp",
  "mode": "cover",
  "dim": 0.15
}
```

- `asset` is optional.
- `mode` is `cover`, `tile` or `fill`; default `cover`.
- `dim` is `0.0`–`0.8`; default `0.0`.
- Supported formats: WebP, JPEG, PNG. Animated wallpapers are not supported in v1.
- Limits: 16 MB, max 4096x4096, max 16 megapixels.
- The host may downsample the image for the device.

### 2.4 Fonts

```json
"fonts": {
  "regular": "assets/fonts/Inter-Regular.ttf",
  "medium": "assets/fonts/Inter-Medium.ttf",
  "bold": "assets/fonts/Inter-Bold.ttf"
}
```

- Weights are optional; missing weights fall back to the base theme.
- Supported formats: TTF and OTF. Variable fonts are allowed if Android can load them.
- Limit: 8 MB per font.
- The plugin must have the right to distribute the font. The manifest `license` field
  covers the plugin, not the font; the plugin details screen shows the license and the
  source link if provided.
- A font that fails to parse is skipped and the theme still applies with the base font.
- Fonts are copied to the plugin cache and loaded by path. The host does not load fonts
  from the package file directly.

### 2.5 Icons

`icons` maps semantic in-app icon names to PNG/WebP assets. It cannot replace the app
launcher icon; launcher icons are a core feature with separate Android constraints.

- Icons are tinted with the current theme unless they declare a fixed color.
- Recommended size: 24x24 dp at 3x (72x72 px), with transparent padding.
- Formats: PNG, WebP. No XML vector drawables, no SVG.
- Limit: 1 MB per icon.
- Unknown icon names are ignored.

## 3. Application

- Installing a theme opens a preview. The current preview shows the chat list, action
  bar, incoming/outgoing bubbles, a dialog and buttons. Wallpaper, settings and font
  previews are still targets.
- "Apply" applies immediately. "Cancel" keeps the previous theme.
- The theme manager keeps the previous theme and offers "Revert".
- Themes are mutually exclusive in v1: one active theme plugin at a time. A future
  version can combine a base theme with a font pack or icon pack.
- Disabling, uninstalling or losing the active theme plugin reverts to the previous
  theme. Safe mode never applies a theme and reverts an active plugin theme at boot.
- Theme changes fire `ThemeChangedEvent` for plugins that need to redraw custom content.

## 4. Validation

- JSON size: 256 KB.
- No code, scripts, XML or SVG.
- All asset paths must exist and stay under `assets/`.
- Images are decoded with bounds-first options; dimensions and pixel counts are capped
  before allocation.
- Fonts are parsed by Android's font loader; invalid fonts are skipped.
- Colors are validated by regex and alpha range.
- Contrast warnings are computed for key text/background pairs.
- A theme that fails structural validation is rejected before install.
- A theme that applies but produces unreadable colors can always be reverted from the
  theme manager and from safe mode.

## 5. Security and policy

- A theme cannot execute code. The attack surface is the JSON parser, the image decoder
  and the font parser.
- The package verifier and signature rules are identical to code plugins.
- Offensive imagery is a catalog policy issue, not a sandbox issue.
- A theme must not impersonate NextGram or Telegram branding in the plugin details.
- A theme cannot hide security warnings, permission prompts or the plugin manager.
  The host applies themes to normal app surfaces only; protected surfaces keep their
  own styling.

## 6. Future

- Light/dark variants in one package.
- Per-chat themes.
- Font packs and icon packs as separate combinable kinds.
- Animated and video wallpapers.
- A code-provided `ThemeProvider` service for dynamic themes. In v1, code plugins can
  provide a theme only through the same declarative token model; arbitrary view
  replacement is not supported.
