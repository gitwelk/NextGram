# Appearance demo

A code plugin that applies a complete color theme through `AppearanceHost.applyTheme`:

- semantic tokens from `AppearancePalette`, including the window, chat, text and button colors;
- raw upstream keys `windowBackgroundWhite` and `chat_wallpaper`, which override the mapped values;
- custom colors `demo.surface` and `demo.accent`, readable only by this plugin through
  `AppearanceHost.customColor`.

The plugin applies the theme on `onStart`, keeps it while the plugin is stopped, and resets it on
unload when it still owns the active appearance.

## Build

From the repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava :nextgram-plugin-sdk-android:assembleDebug
docs/plugins/tools/build-ngp.sh docs/plugins/examples/appearance-plugin appearance-demo.ngp
```

The script compiles the Java sources, produces DEX and signs the package with the development
key. Pass `--unsigned` only for developer-mode testing.

## Permissions

`ui.appearance` is required to apply, reset or query the active theme. The host does not
currently gate `themeColor` and `customColor` reads.
