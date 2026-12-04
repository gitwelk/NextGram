import {
  button,
  card,
  column,
  definePlugin,
  defineScreen,
  scroll,
  spacer,
  text,
} from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    context.screens.replace(
      "settings",
      defineScreen({
        create: () =>
          scroll({
            children: [
              column({
                style: { padding: 24, gap: 12 },
                children: [
                  text("Crash demo", {
                    style: { fontSize: 22, fontWeight: "bold", color: "text.primary" },
                  }),
                  text(
                    "QA-only example. The button below makes this plugin fail while the rest of the app keeps running.",
                    { style: { fontSize: 14, color: "text.secondary" } },
                  ),
                  spacer({ style: { height: 8 } }),
                  card({
                    style: { background: "danger", radius: 12 },
                    children: [
                      button("Trigger plugin crash", {
                        onPress: "crash",
                        style: {
                          width: "match",
                          padding: 12,
                          background: "#00000000",
                          color: "#FFFFFF",
                          fontSize: 15,
                          fontWeight: "bold",
                        },
                      }),
                    ],
                  }),
                ],
              }),
            ],
          }),
        onAction(action) {
          if (action === "crash") {
            throw new Error("demo crash requested by user");
          }
        },
      }),
    );
  },
});
