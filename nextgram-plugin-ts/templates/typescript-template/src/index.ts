import { button, column, definePlugin, defineScreen, text } from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    context.contributions.addSettingsEntry({
      id: "main",
      title: "TypeScript template",
      screen: () =>
        column({
          style: { padding: 16, gap: 12 },
          children: [text("Hello from TypeScript"), button("Open settings", { onPress: "settings" })],
        }),
    });

    context.screens.replace(
      "settings",
      defineScreen({
        create: () =>
          column({
            style: { padding: 16, gap: 8 },
            children: [
              text("Template settings", { style: { fontSize: 20, fontWeight: "bold" } }),
              button("Done", { onPress: "done" }),
            ],
          }),
        onAction(action) {
          if (action === "done") {
            context.navigation.back();
          }
        },
      }),
    );
  },
});
