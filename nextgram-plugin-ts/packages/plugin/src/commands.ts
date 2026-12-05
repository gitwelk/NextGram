import type { Chats } from "./chats.js";
import type { Messages } from "./messages.js";
import type { Storage } from "./storage.js";
import type {
  ChatMemberSnapshot,
  ChatPermissionsSnapshot,
  MessageSnapshot,
  Origin,
} from "./value-objects.js";

export const COMMAND_PREFIXES = [".", "/"] as const;
export type CommandPrefix = (typeof COMMAND_PREFIXES)[number];

export type CommandErrorCode =
  | "E_COMMAND"
  | "E_ARGUMENT"
  | "E_DURATION"
  | "E_TARGET"
  | "E_PERMISSION"
  | "E_COOLDOWN"
  | "E_RATE_LIMITED"
  | "E_STORAGE"
  | "E_HOST";

export interface CommandSuccess<T> {
  readonly ok: true;
  readonly value: T;
}

export interface CommandFailure {
  readonly ok: false;
  readonly code: CommandErrorCode;
  readonly message: string;
  readonly retryAfterMs?: number;
}

export type CommandResult<T> = CommandSuccess<T> | CommandFailure;

export function commandSuccess<T>(value: T): CommandSuccess<T> {
  return { ok: true, value };
}

export function commandFailure(
  code: CommandErrorCode,
  message: string,
  retryAfterMs?: number,
): CommandFailure {
  return retryAfterMs === undefined
    ? { ok: false, code, message }
    : { ok: false, code, message, retryAfterMs };
}

export interface CommandToken {
  readonly prefix: CommandPrefix;
  readonly name: string;
  readonly args: readonly string[];
  readonly raw: string;
}

const COMMAND_NAME = /^[a-z0-9_]+$/i;

export function parseCommand(
  text: string | null | undefined,
  prefixes: readonly CommandPrefix[] = COMMAND_PREFIXES,
): CommandToken | null {
  if (typeof text !== "string") {
    return null;
  }
  const trimmed = text.trimStart();
  const prefix = prefixes.find((candidate) => trimmed.startsWith(candidate));
  if (prefix === undefined) {
    return null;
  }
  const body = trimmed.slice(prefix.length).trim();
  if (body === "") {
    return null;
  }
  const [head, ...args] = body.split(/\s+/);
  if (head === undefined) {
    return null;
  }
  const name = (head.split("@")[0] ?? "").toLowerCase();
  if (!COMMAND_NAME.test(name)) {
    return null;
  }
  return { prefix, name, args, raw: body };
}

export const DURATION_MIN_MS = 30_000;
export const DURATION_MAX_MS = 366 * 24 * 60 * 60 * 1000;

export interface DurationBounds {
  readonly minMs: number;
  readonly maxMs: number;
}

const DURATION_UNITS: Readonly<Record<string, number>> = {
  s: 1_000,
  m: 60_000,
  h: 3_600_000,
  d: 86_400_000,
  w: 604_800_000,
};

export function parseDuration(
  input: string | null | undefined,
  bounds: Partial<DurationBounds> = {},
): CommandResult<number> {
  const minMs = bounds.minMs ?? DURATION_MIN_MS;
  const maxMs = bounds.maxMs ?? DURATION_MAX_MS;
  if (minMs > maxMs) {
    return commandFailure("E_DURATION", "duration bounds are invalid");
  }
  const value = typeof input === "string" ? input.trim().toLowerCase() : "";
  const match = /^(\d+)([smhdw])$/.exec(value);
  if (match === null) {
    return commandFailure("E_DURATION", "duration must look like 30m, 2h, 5d or 1w");
  }
  const amount = Number(match[1]);
  const unit = DURATION_UNITS[match[2] ?? ""];
  if (unit === undefined || !Number.isSafeInteger(amount)) {
    return commandFailure("E_DURATION", "duration must look like 30m, 2h, 5d or 1w");
  }
  const durationMs = amount * unit;
  if (!Number.isSafeInteger(durationMs) || durationMs < minMs || durationMs > maxMs) {
    return commandFailure(
      "E_DURATION",
      `duration must be between ${formatDuration(minMs)} and ${formatDuration(maxMs)}`,
    );
  }
  return commandSuccess(durationMs);
}

export function formatDuration(durationMs: number): string {
  const units: readonly (readonly [number, string])[] = [
    [604_800_000, "w"],
    [86_400_000, "d"],
    [3_600_000, "h"],
    [60_000, "m"],
    [1_000, "s"],
  ];
  for (const [unitMs, suffix] of units) {
    if (durationMs % unitMs === 0) {
      return `${durationMs / unitMs}${suffix}`;
    }
  }
  return `${Math.max(0, Math.round(durationMs))}ms`;
}

export type TargetArgument =
  | { readonly kind: "user"; readonly userId: number }
  | { readonly kind: "mention"; readonly username: string };

export function parseTargetArgument(value: string | null | undefined): TargetArgument | null {
  if (typeof value !== "string") {
    return null;
  }
  const cleaned = value.trim();
  if (/^[1-9]\d*$/.test(cleaned)) {
    const userId = Number(cleaned);
    return Number.isSafeInteger(userId) ? { kind: "user", userId } : null;
  }
  const mention = /^@([a-z0-9_]{1,64})$/i.exec(cleaned);
  if (mention !== null) {
    return { kind: "mention", username: (mention[1] ?? "").toLowerCase() };
  }
  return null;
}

export interface CommandTargetSources {
  readonly account: number;
  readonly dialogId: number;
  readonly replyToMessageId?: number | null;
  readonly explicitUserId?: number | null;
  readonly mention?: string | null;
  readonly selfId?: number | null;
  readonly messageSenderId?: number | null;
  readonly messages?: Pick<Messages, "getMessage">;
  readonly chats?: Pick<Chats, "getMembers">;
  readonly memberLimit?: number;
}

export type CommandTargetSource = "reply" | "explicit" | "mention" | "self";

export interface CommandTarget {
  readonly userId: number;
  readonly displayName: string;
  readonly source: CommandTargetSource;
}

export async function resolveCommandTarget(
  sources: CommandTargetSources,
): Promise<CommandResult<CommandTarget>> {
  const replyToMessageId = sources.replyToMessageId ?? 0;
  if (replyToMessageId > 0) {
    if (sources.messages === undefined) {
      return commandFailure(
        "E_TARGET",
        "reply target lookup requires the messages capability",
      );
    }
    let reply: MessageSnapshot | null;
    try {
      reply = await sources.messages.getMessage(
        sources.account,
        sources.dialogId,
        replyToMessageId,
      );
    } catch (error) {
      return lookupFailure("reply message lookup failed", error);
    }
    if (reply === null || reply.senderId <= 0) {
      return commandFailure("E_TARGET", `reply message ${replyToMessageId} is not available`);
    }
    return commandSuccess({
      userId: reply.senderId,
      displayName: reply.senderName,
      source: "reply",
    });
  }

  const explicitUserId = sources.explicitUserId ?? 0;
  if (explicitUserId > 0) {
    return commandSuccess({
      userId: explicitUserId,
      displayName: "",
      source: "explicit",
    });
  }

  if (sources.mention !== undefined && sources.mention !== null && sources.mention !== "") {
    return resolveMention(sources, sources.mention);
  }

  const selfId = sources.selfId ?? sources.messageSenderId ?? 0;
  if (selfId > 0) {
    return commandSuccess({ userId: selfId, displayName: "", source: "self" });
  }
  return commandFailure(
    "E_TARGET",
    "no target: reply to a message, pass a user id or mention a member",
  );
}

async function resolveMention(
  sources: CommandTargetSources,
  rawMention: string,
): Promise<CommandResult<CommandTarget>> {
  if (sources.chats === undefined) {
    return commandFailure("E_TARGET", "member lookup is unavailable for mention targets");
  }
  const username = rawMention.replace(/^@/, "").toLowerCase();
  let members: readonly ChatMemberSnapshot[];
  try {
    members = await sources.chats.getMembers(
      sources.account,
      sources.dialogId,
      sources.memberLimit ?? 200,
      0,
    );
  } catch (error) {
    return lookupFailure("member lookup failed", error);
  }
  const found = members.find((member) => member.username.toLowerCase() === username);
  if (found === undefined) {
    return commandFailure("E_TARGET", `@${username} was not found in this chat`);
  }
  return commandSuccess({
    userId: found.userId,
    displayName: found.displayName,
    source: "mention",
  });
}

export type CommandRight = "ban" | "pin" | "admin";

export function checkCommandRight(
  permissions: ChatPermissionsSnapshot | null | undefined,
  right: CommandRight,
): CommandResult<ChatPermissionsSnapshot> {
  if (permissions === null || permissions === undefined) {
    return commandFailure("E_PERMISSION", "chat permissions are unavailable");
  }
  if (right === "admin" && !permissions.admin) {
    return commandFailure("E_PERMISSION", "this command needs chat admin rights");
  }
  if (right === "ban" && !permissions.canBan && !permissions.admin) {
    return commandFailure(
      "E_PERMISSION",
      "this command needs the ban users admin right in this chat",
    );
  }
  if (right === "pin" && !permissions.canPin && !permissions.admin) {
    return commandFailure(
      "E_PERMISSION",
      "this command needs the pin messages admin right in this chat",
    );
  }
  return commandSuccess(permissions);
}

interface ChatRateState {
  readonly startedAt: number;
  readonly count: number;
}

export interface CommandRateLimitOptions {
  readonly cooldownMs?: number;
  readonly chatWindowMs?: number;
  readonly chatLimit?: number;
}

export interface CommandRateLimitKey {
  readonly command: string;
  readonly account: number;
  readonly dialogId: number;
  readonly userId: number;
}

export class CommandRateLimiter {
  private readonly storage: Storage;
  private readonly cooldownMs: number;
  private readonly chatWindowMs: number;
  private readonly chatLimit: number;

  constructor(storage: Storage, options: CommandRateLimitOptions = {}) {
    this.storage = storage;
    this.cooldownMs = Math.max(0, options.cooldownMs ?? 3_000);
    this.chatWindowMs = Math.max(1_000, options.chatWindowMs ?? 60_000);
    this.chatLimit = Math.max(1, options.chatLimit ?? 20);
  }

  async consume(
    key: CommandRateLimitKey,
    now: number = Date.now(),
  ): Promise<CommandResult<undefined>> {
    const cooldownKey = `commands.v1.cooldown.${key.command}.${key.account}.${key.dialogId}.${key.userId}`;
    const chatKey = `commands.v1.rate.${key.account}.${key.dialogId}`;
    try {
      const cooldownUntil = await this.storage.get<number>(cooldownKey);
      if (typeof cooldownUntil === "number" && now < cooldownUntil) {
        const retryAfterMs = cooldownUntil - now;
        return commandFailure(
          "E_COOLDOWN",
          `command is on cooldown; retry in ${formatRetry(retryAfterMs)}`,
          retryAfterMs,
        );
      }
      const state = await this.storage.get<ChatRateState>(chatKey);
      const active = state !== null
        && typeof state === "object"
        && Number.isFinite(state.startedAt)
        && Number.isFinite(state.count)
        && now - state.startedAt < this.chatWindowMs;
      const count = active && state !== null ? state.count : 0;
      const startedAt = active && state !== null ? state.startedAt : now;
      if (count >= this.chatLimit) {
        const retryAfterMs = Math.max(0, startedAt + this.chatWindowMs - now);
        return commandFailure(
          "E_RATE_LIMITED",
          `too many commands in this chat; retry in ${formatRetry(retryAfterMs)}`,
          retryAfterMs,
        );
      }
      if (this.cooldownMs > 0) {
        await this.storage.set(cooldownKey, now + this.cooldownMs);
      }
      await this.storage.set(chatKey, { startedAt, count: count + 1 });
      return commandSuccess(undefined);
    } catch (error) {
      return commandFailure("E_STORAGE", `command limits are unavailable: ${messageOf(error)}`);
    }
  }
}

export interface CommandReplyRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly replyToMessageId?: number | null;
  readonly silent?: boolean;
  readonly origin?: Origin;
}

export function formatCommandResult(
  result: CommandResult<unknown>,
  successText = "Done.",
): string {
  if (result.ok) {
    return successText;
  }
  return `Error (${result.code}): ${result.message}`;
}

export async function sendCommandReply(
  messages: Pick<Messages, "sendText">,
  request: CommandReplyRequest,
  result: CommandResult<unknown> | string,
  successText = "Done.",
): Promise<MessageSnapshot> {
  const text = typeof result === "string" ? result : formatCommandResult(result, successText);
  const replyToMessageId = request.replyToMessageId ?? 0;
  return messages.sendText({
    account: request.account,
    dialogId: request.dialogId,
    text: text.slice(0, 4_096),
    ...(replyToMessageId > 0 ? { replyToMessageId } : {}),
    ...(request.silent === undefined ? {} : { silent: request.silent }),
    origin: request.origin ?? "EVENT",
  });
}

function lookupFailure(context: string, error: unknown): CommandFailure {
  const message = messageOf(error);
  if (message.startsWith("E_PERMISSION")) {
    return commandFailure("E_PERMISSION", message.replace(/^E_[A-Z_]+:\s*/, ""));
  }
  return commandFailure("E_TARGET", `${context}: ${message}`);
}

function formatRetry(retryAfterMs: number): string {
  const seconds = Math.max(1, Math.ceil(retryAfterMs / 1_000));
  return `${seconds}s`;
}

function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}
