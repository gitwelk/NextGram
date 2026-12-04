import { definePlugin } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    const automation = await context.automation();
    context.events.on("chat_opened", (event) => {
      context.logger.info(`chat_opened ${event.dialog.dialogId}`);
    });
    await automation.addRule({
      id: "welcome",
      enabled: false,
      trigger: {
        type: "member_joined",
        dialogIds: [123456789],
      },
      filter: {
        dialogTypes: ["GROUP"],
      },
      actions: [
        {
          type: "send_text",
          text: "Welcome! Please read the pinned rules.",
        },
      ],
      limits: {
        maxRunsPerMinute: 10,
        maxRunsPerDay: 200,
        stopOnError: true,
      },
    });
    context.logger.info(`automation rules ${(await automation.rules()).length}`);
  },
});
