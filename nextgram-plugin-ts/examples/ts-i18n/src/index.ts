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
    let taps = 0;
    let greeted = false;

    context.screens.replace(
      "chat_list",
      defineScreen({
        create() {
          return column({
            style: { padding: 16, gap: 8, background: "appearance.surface" },
            children: [
              text("@title", { style: { fontSize: 22, fontWeight: "bold" } }),
              text("@subtitle", { style: { fontSize: 14 } }),
              text("@greeting", { style: { fontSize: 16, fontWeight: "medium" } }),
              row({
                style: { gap: 8 },
                children: [
                  button("@action", { onPress: "hello", style: { flex: 1 } }),
                  button("@reset", { onPress: "reset", style: { flex: 1 } }),
                ],
              }),
              text(`${greeted ? "@helloStatus" : "@idleStatus"}`, {
                style: { fontSize: 13 },
              }),
              row({
                style: { gap: 4 },
                children: [text("@counterLabel"), text(String(taps))],
              }),
              divider(),
              text("@probe.localized"),
              text("@only.default"),
              text("@@username"),
              text("@missing.key"),
            ],
          });
        },
        onAction(action) {
          if (action === "hello") {
            taps += 1;
            greeted = true;
          } else if (action === "reset") {
            taps = 0;
            greeted = false;
          }
          context.ui.invalidate();
        },
      }),
    );
  },
});
