import {
  button,
  column,
  definePlugin,
  defineScreen,
  divider,
  row,
  text,
} from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    context.screens.replace(
      "chat_list",
      defineScreen({
        create: () =>
          column({
            style: { padding: 16, gap: 8, background: "appearance.surface" },
            children: [
              text("Custom chat list", { style: { fontSize: 20, fontWeight: "bold" } }),
              text("The stock list remains available when this plugin is disabled."),
              divider(),
              row({
                style: { gap: 8, justify: "spaceBetween" },
                children: [
                  button("Settings", { onPress: "settings", style: { flex: 1 } }),
                  button("Refresh", { onPress: "refresh", style: { flex: 1 } }),
                ],
              }),
            ],
          }),
        onAction(action) {
          if (action === "settings") {
            context.navigation.openSettings();
          } else if (action === "refresh") {
            context.ui.invalidate();
          }
        },
      }),
    );
  },
});
