# Screen demo

A code plugin that replaces two host surfaces with plain Android views:

- `ScreenKey.CHAT_LIST`: a custom title, an **Open settings** button, and two content rows;
- `ScreenKey.MAIN_NAVIGATION`: a compact bottom bar with four tab buttons that call
  `MainNavigationScreenContext.selectTab`.

The plugin registers both factories in `onLoad`, keeps the returned `Registration`s, and closes
them in `onUnload` so the stock screens return. Every interactive view has a content description,
all colors come from `ScreenContext.appearance().themeColor` and `customColor` with light and dark
fallbacks, and the padding includes the host insets.

This example imitates the app interface. Only install screen replacement plugins from an author
you trust.

## Build

From the repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava :nextgram-plugin-sdk-android:assembleDebug
docs/plugins/tools/build-ngp.sh docs/plugins/examples/screen-plugin screen-demo.ngp
```

The script compiles the Java sources against both SDK modules and `android.jar`, produces DEX and
signs the package with the development key. Pass `--unsigned` only for developer-mode testing.

## Permissions

- `ui.screens` replaces the chat list and the main navigation.
- `chats.read` is required by the `CHAT_LIST` screen registration.
- `ui.appearance` is declared for theme-aware colors; reading `themeColor` and
  `customColor` is currently not permission-checked, while apply and reset are.
