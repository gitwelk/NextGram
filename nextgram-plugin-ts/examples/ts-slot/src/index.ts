import { badge, column, definePlugin, row, text } from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    context.screens.addSlot("chat_list_header", {
      id: "example-header",
      order: 10,
      height: "wrap",
      create: () =>
        row({
          style: {
            padding: 12,
            gap: 8,
            background: "appearance.surface",
            align: "center",
          },
          children: [
            column({
              style: { flex: 1, gap: 2 },
              children: [
                text("Chat list header", { style: { fontWeight: "bold" } }),
                text("Rendered by a declarative slot", { style: { fontSize: 12 } }),
              ],
            }),
            badge("slot"),
          ],
        }),
      onAction() {
        context.navigation.openSettings();
      },
    });
  },
});
