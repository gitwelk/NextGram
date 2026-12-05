import {
  CommandRateLimiter,
  type ChatAdmin,
  type ChatPermissionsSnapshot,
  type Chats,
  type CommandFailure,
  type CommandResult,
  type CommandTarget,
  type Messages,
  type MessageSnapshot,
  checkCommandRight,
  commandFailure,
  commandSuccess,
  definePlugin,
  formatDuration,
  parseCommand,
  parseDuration,
  parseTargetArgument,
  resolveCommandTarget,
  sendCommandReply,
} from "@nextgram/plugin";

const HELP_TEXT = [
  "Available commands:",
  ".mute <duration> [@user|id] - mute the replied or mentioned member",
  ".unmute [@user|id] - remove a mute",
  ".ban [@user|id] - ban the replied or mentioned member",
  ".unban [@user|id] - remove a ban",
  ".pin - pin the replied message or pass a message id",
  ".help - show this list",
  "Durations: 30m, 2h, 5d, 1w.",
].join("\n");

interface CommandInput {
  readonly prefix: string;
  readonly name: string;
  readonly args: readonly string[];
  readonly message: MessageSnapshot;
  readonly messages: Messages;
  readonly chats: Chats;
  readonly admin: ChatAdmin;
}

interface CommandOutcome {
  readonly result: CommandResult<unknown>;
  readonly successText: string;
}

export default definePlugin({
  async onLoad(context) {
    const limiter = new CommandRateLimiter(context.storage, {
      cooldownMs: 3_000,
      chatWindowMs: 60_000,
      chatLimit: 20,
    });

    context.events.on("message_received", async (event) => {
      const message = event.message;
      if (message.secret || message.text === null) {
        return;
      }
      const token = parseCommand(message.text);
      if (token === null) {
        return;
      }
      const request = {
        account: message.account,
        dialogId: message.dialogId,
        replyToMessageId: message.messageId,
      };
      try {
        const [messages, chats, admin] = await Promise.all([
          context.messages(),
          context.chats(),
          context.chatAdmin(),
        ]);
        const limited = await limiter.consume({
          command: token.name,
          account: message.account,
          dialogId: message.dialogId,
          userId: message.senderId,
        });
        if (!limited.ok) {
          await sendCommandReply(messages, request, limited);
          return;
        }
        const outcome = await runCommand({
          prefix: token.prefix,
          name: token.name,
          args: token.args,
          message,
          messages,
          chats,
          admin,
        });
        await sendCommandReply(messages, request, outcome.result, outcome.successText);
      } catch (error) {
        context.logger.error(`command ${token.name} failed`, error);
      }
    });
  },
});

async function runCommand(input: CommandInput): Promise<CommandOutcome> {
  switch (input.name) {
    case "mute":
      return mute(input);
    case "unmute":
      return unmute(input);
    case "ban":
      return ban(input);
    case "unban":
      return unban(input);
    case "pin":
      return pin(input);
    case "help":
      return { result: commandSuccess(undefined), successText: HELP_TEXT };
    default:
      return {
        result: commandFailure(
          "E_COMMAND",
          `unknown command ${input.prefix}${input.name}; try ${input.prefix}help`,
        ),
        successText: "",
      };
  }
}

async function mute(input: CommandInput): Promise<CommandOutcome> {
  const duration = parseDuration(input.args[0]);
  if (!duration.ok) {
    return { result: duration, successText: "" };
  }
  const rights = await requireRights(input, "ban");
  if (!rights.ok) {
    return { result: rights, successText: "" };
  }
  const target = await requireTarget(input, input.args[1]);
  if (!target.ok) {
    return { result: target, successText: "" };
  }
  const untilDate = Math.floor((Date.now() + duration.value) / 1_000);
  const host = await callHost(() =>
    input.admin.muteMember(
      input.message.account,
      input.message.dialogId,
      target.value.userId,
      untilDate,
    ),
  );
  if (!host.ok) {
    return { result: host, successText: "" };
  }
  return {
    result: commandSuccess(undefined),
    successText: `Muted ${targetText(target.value)} for ${formatDuration(duration.value)}.`,
  };
}

async function unmute(input: CommandInput): Promise<CommandOutcome> {
  const rights = await requireRights(input, "ban");
  if (!rights.ok) {
    return { result: rights, successText: "" };
  }
  const target = await requireTarget(input, input.args[0]);
  if (!target.ok) {
    return { result: target, successText: "" };
  }
  const host = await callHost(() =>
    input.admin.unmuteMember(
      input.message.account,
      input.message.dialogId,
      target.value.userId,
    ),
  );
  if (!host.ok) {
    return { result: host, successText: "" };
  }
  return {
    result: commandSuccess(undefined),
    successText: `Unmuted ${targetText(target.value)}.`,
  };
}

async function ban(input: CommandInput): Promise<CommandOutcome> {
  const rights = await requireRights(input, "ban");
  if (!rights.ok) {
    return { result: rights, successText: "" };
  }
  const target = await requireTarget(input, input.args[0]);
  if (!target.ok) {
    return { result: target, successText: "" };
  }
  const host = await callHost(() =>
    input.admin.banMember(
      input.message.account,
      input.message.dialogId,
      target.value.userId,
      0,
    ),
  );
  if (!host.ok) {
    return { result: host, successText: "" };
  }
  return {
    result: commandSuccess(undefined),
    successText: `Banned ${targetText(target.value)}.`,
  };
}

async function unban(input: CommandInput): Promise<CommandOutcome> {
  const rights = await requireRights(input, "ban");
  if (!rights.ok) {
    return { result: rights, successText: "" };
  }
  const target = await requireTarget(input, input.args[0]);
  if (!target.ok) {
    return { result: target, successText: "" };
  }
  const host = await callHost(() =>
    input.admin.unbanMember(
      input.message.account,
      input.message.dialogId,
      target.value.userId,
    ),
  );
  if (!host.ok) {
    return { result: host, successText: "" };
  }
  return {
    result: commandSuccess(undefined),
    successText: `Unbanned ${targetText(target.value)}.`,
  };
}

async function pin(input: CommandInput): Promise<CommandOutcome> {
  const rights = await requireRights(input, "pin");
  if (!rights.ok) {
    return { result: rights, successText: "" };
  }
  const messageId = pinnedMessageId(input);
  if (messageId <= 0) {
    return {
      result: commandFailure(
        "E_ARGUMENT",
        `reply to a message or use ${input.prefix}pin <message id>`,
      ),
      successText: "",
    };
  }
  const host = await callHost(() =>
    input.admin.pinMessage(
      input.message.account,
      input.message.dialogId,
      messageId,
      true,
    ),
  );
  if (!host.ok) {
    return { result: host, successText: "" };
  }
  return {
    result: commandSuccess(undefined),
    successText: `Pinned message ${messageId}.`,
  };
}

async function requireRights(
  input: CommandInput,
  right: "ban" | "pin",
): Promise<CommandResult<ChatPermissionsSnapshot>> {
  let permissions: ChatPermissionsSnapshot | null;
  try {
    permissions = await input.chats.permissions(
      input.message.account,
      input.message.dialogId,
    );
  } catch (error) {
    return hostFailure(error);
  }
  return checkCommandRight(permissions, right);
}

async function requireTarget(
  input: CommandInput,
  argument: string | undefined,
): Promise<CommandResult<CommandTarget>> {
  const parsed = parseTargetArgument(argument);
  if (argument !== undefined && parsed === null) {
    return commandFailure(
      "E_ARGUMENT",
      `target must be a numeric user id or @username, got "${argument}"`,
    );
  }
  const target = await resolveCommandTarget({
    account: input.message.account,
    dialogId: input.message.dialogId,
    replyToMessageId: input.message.replyToMessageId,
    explicitUserId: parsed?.kind === "user" ? parsed.userId : null,
    mention: parsed?.kind === "mention" ? parsed.username : null,
    messageSenderId: input.message.senderId,
    messages: input.messages,
    chats: input.chats,
    memberLimit: 200,
  });
  if (!target.ok) {
    return target;
  }
  if (target.value.source === "self") {
    return commandFailure(
      "E_TARGET",
      "reply to a member or pass @username/user id; refusing to target the command sender",
    );
  }
  return target;
}

function pinnedMessageId(input: CommandInput): number {
  const replyToMessageId = input.message.replyToMessageId ?? 0;
  if (replyToMessageId > 0) {
    return replyToMessageId;
  }
  const argument = input.args[0] ?? "";
  return /^\d+$/.test(argument) ? Number(argument) : 0;
}

async function callHost(action: () => Promise<void>): Promise<CommandResult<undefined>> {
  try {
    await action();
    return commandSuccess(undefined);
  } catch (error) {
    return hostFailure(error);
  }
}

function hostFailure(error: unknown): CommandFailure {
  const message = messageOf(error);
  const code = message.startsWith("E_PERMISSION")
    ? "E_PERMISSION"
    : message.startsWith("E_RATE_LIMITED")
      ? "E_RATE_LIMITED"
      : "E_HOST";
  return commandFailure(code, message.replace(/^E_[A-Z_]+:\s*/, ""));
}

function targetText(target: CommandTarget): string {
  return target.displayName !== "" ? target.displayName : `user ${target.userId}`;
}

function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}
