import {
  button,
  column,
  definePlugin,
  divider,
  onMessageAction,
  parseCommand,
  sendTextWithActions,
  text,
} from "@nextgram/plugin";

const COMMAND = "actions";

function topicKey(dialogId: number): string {
  return `topic:${dialogId}`;
}

function parseTopicId(args: readonly string[]): number {
  if (args[0] !== "topic" || args[1] === undefined) {
    return 0;
  }
  const value = Number(args[1]);
  return Number.isSafeInteger(value) && value > 1 ? value : 0;
}

export default definePlugin({
  onLoad(context) {
    context.events.on("message_received", async (event) => {
      const command = parseCommand(event.message.text);
      if (command === null || command.name !== COMMAND) {
        return;
      }
      const topicId = parseTopicId(command.args);
      const messages = await context.messages();
      await context.storage.set("lastDialogId", event.message.dialogId);
      await context.storage.set(topicKey(event.message.dialogId), topicId);
      await sendTextWithActions(
        messages,
        context.plugin.id,
        {
          account: event.account,
          dialogId: event.message.dialogId,
          text: topicId > 0 ? `Topic ${topicId}. Choose:` : "Choose:",
          origin: "EVENT",
          ...(topicId > 0 ? { topicId } : {}),
        },
        [
          { actionId: "approve", label: "Approve", data: String(event.message.messageId) },
          { actionId: "reject", label: "Reject", data: String(event.message.messageId) },
        ],
      );
    });

    onMessageAction(context.events, async (event) => {
      const messages = await context.messages();
      const stored = Number(await context.storage.get(topicKey(event.dialogId)));
      const topicId = Number.isSafeInteger(stored) && stored > 1 ? stored : 0;
      await messages.sendText({
        account: event.account,
        dialogId: event.dialogId,
        text: `You chose ${event.actionId}.`,
        replyToMessageId: event.messageId,
        origin: "EVENT",
        ...(topicId > 0 ? { topicId } : {}),
      });
    });

    context.contributions.addSettingsEntry({
      id: "message-actions",
      title: "Message actions",
      screen: () =>
        column({
          children: [
            text(`Send /${COMMAND} in a chat to post Approve and Reject action links.`),
            text(`Use /${COMMAND} topic <topic id> to send the row into a forum topic.`),
            divider(),
            button("Open https://t.me deep link", { onPress: "open_tme" }),
            button("Open tg:// deep link", { onPress: "open_tg" }),
            button("Send action row to the last command chat", { onPress: "send_last" }),
          ],
        }),
      onAction: async (action) => {
        if (action === "open_tme") {
          context.navigation.openLink("https://t.me/telegram");
        } else if (action === "open_tg") {
          context.navigation.openLink("tg://resolve?domain=telegram");
        } else if (action === "send_last") {
          const dialogId = Number(await context.storage.get("lastDialogId"));
          if (!Number.isSafeInteger(dialogId) || dialogId === 0) {
            return;
          }
          const messages = await context.messages();
          await sendTextWithActions(
            messages,
            context.plugin.id,
            { account: 0, dialogId, text: "Settings demo:", origin: "USER" },
            [{ actionId: "info", label: "Details", data: "settings" }],
          );
        }
      },
    });
  },
});
