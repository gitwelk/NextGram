import {
  button,
  column,
  definePlugin,
  defineScreen,
  text,
  toggle,
} from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    let dialogId = 0;

    context.screens.replace(
      "chat_edit",
      defineScreen({
        create(screen) {
          dialogId = screen.dialogId ?? 0;
          return column({
            style: { padding: 16, gap: 12 },
            children: [
              text("Chat administration", { style: { fontSize: 20, fontWeight: "bold" } }),
              toggle(true, { key: "slow-mode", onChange: "slow_mode" }),
              button("Pin first message", { onPress: "pin", style: { background: "appearance.accent" } }),
              button("Clear history", { onPress: "clear", style: { background: "appearance.danger" } }),
            ],
          });
        },
        async onAction(action, _nodeKey, value) {
          const admin = await context.chatAdmin();
          if (action === "pin") {
            await admin.pinMessage(1, dialogId, 1, true);
          } else if (action === "clear") {
            await admin.clearHistory(1, dialogId);
          } else if (action === "slow_mode") {
            await admin.setSlowMode(1, dialogId, value === true ? 30 : 0);
          }
        },
      }),
    );

    const automation = await context.automation();
    await automation.addRule({
      id: "welcome",
      enabled: false,
      trigger: { type: "member_joined", dialogIds: [123456789] },
      actions: [{ type: "send_text", text: "Welcome!" }],
      limits: { maxRunsPerMinute: 10, maxRunsPerDay: 200, stopOnError: true },
    });
  },
});
