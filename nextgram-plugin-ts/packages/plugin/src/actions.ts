import { BridgeError } from "./bridge.js";
import type { Unsubscribe } from "./ui-host.js";
import type { MessageActionEvent } from "./events.js";
import type { Messages } from "./messages.js";
import type {
  MessageEntity,
  MessageSnapshot,
  SendTextRequest,
} from "./value-objects.js";

export const ACTION_LINK_SCHEME = "nextgram";
export const ACTION_LINK_MAX_ACTIONS = 4;
export const ACTION_LINK_MAX_LABEL_LENGTH = 64;
export const ACTION_LINK_MAX_DATA_LENGTH = 512;
export const ACTION_LINK_MAX_URL_LENGTH = 2048;
export const ACTION_LINK_SEPARATOR = " \u00b7 ";

export interface MessageActionLink {
  readonly actionId: string;
  readonly label: string;
  readonly data?: string;
}

export interface ActionRow {
  readonly text: string;
  readonly entities: readonly MessageEntity[];
}

export interface ParsedActionLink {
  readonly pluginId: string;
  readonly actionId: string;
  readonly data: string;
}

const PLUGIN_ID = /^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$/;
const UNRESERVED = /^[A-Za-z0-9\-._~]$/;

function encodeComponent(value: string): string {
  let output = "";
  for (const character of value) {
    if (UNRESERVED.test(character)) {
      output += character;
      continue;
    }
    let encoded: string;
    try {
      encoded = encodeURIComponent(character);
    } catch {
      throw new BridgeError("E_INVALID_ARGUMENT", "Action link value contains invalid characters");
    }
    output += encoded;
  }
  return output;
}

function decodeComponent(value: string): string | null {
  try {
    return decodeURIComponent(value);
  } catch {
    return null;
  }
}

function validId(value: string): boolean {
  return PLUGIN_ID.test(value);
}

export function actionLinkUrl(
  pluginId: string,
  actionId: string,
  data = "",
): string {
  if (!validId(pluginId) || !validId(actionId)) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Action link id is invalid");
  }
  if (data.length > ACTION_LINK_MAX_DATA_LENGTH) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Action link data is too long");
  }
  const suffix = data === "" ? "" : `?data=${encodeComponent(data)}`;
  const url =
    `${ACTION_LINK_SCHEME}://action/${encodeComponent(pluginId)}/` +
    `${encodeComponent(actionId)}${suffix}`;
  if (url.length > ACTION_LINK_MAX_URL_LENGTH) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Action link is too long");
  }
  return url;
}

export function parseActionLink(url: string): ParsedActionLink | null {
  if (
    typeof url !== "string" ||
    url.length > ACTION_LINK_MAX_URL_LENGTH ||
    !/^nextgram:/i.test(url)
  ) {
    return null;
  }
  const match =
    /^nextgram:\/\/action\/([^/?#]+)\/([^/?#]+)(?:\?data=([^&#]*))?$/i.exec(url);
  if (match === null) {
    return null;
  }
  const pluginId = decodeComponent(match[1] ?? "");
  const actionId = decodeComponent(match[2] ?? "");
  const data = decodeComponent(match[3] ?? "");
  if (
    pluginId === null ||
    actionId === null ||
    data === null ||
    !validId(pluginId) ||
    !validId(actionId) ||
    data.length > ACTION_LINK_MAX_DATA_LENGTH
  ) {
    return null;
  }
  return { pluginId, actionId, data };
}

export function actionRow(
  pluginId: string,
  links: readonly MessageActionLink[],
): ActionRow {
  if (links.length === 0 || links.length > ACTION_LINK_MAX_ACTIONS) {
    throw new BridgeError(
      "E_INVALID_ARGUMENT",
      `An action row needs 1..${ACTION_LINK_MAX_ACTIONS} links`,
    );
  }
  if (!validId(pluginId)) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Plugin id is invalid");
  }
  let text = "";
  const entities: MessageEntity[] = [];
  for (const link of links) {
    if (
      typeof link.label !== "string" ||
      link.label.length === 0 ||
      link.label.length > ACTION_LINK_MAX_LABEL_LENGTH ||
      /[\u0000-\u001f\u007f]/.test(link.label)
    ) {
      throw new BridgeError(
        "E_INVALID_ARGUMENT",
        `An action label must be 1..${ACTION_LINK_MAX_LABEL_LENGTH} characters without control characters`,
      );
    }
    if (text.length > 0) {
      text += ACTION_LINK_SEPARATOR;
    }
    const offset = text.length;
    text += link.label;
    entities.push({
      type: "TEXT_URL",
      offset,
      length: link.label.length,
      url: actionLinkUrl(pluginId, link.actionId, link.data ?? ""),
    });
  }
  if (text.length > 4096) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Action row is too long");
  }
  return { text, entities };
}

export function sendTextWithActions(
  messages: Pick<Messages, "sendText">,
  pluginId: string,
  request: Omit<SendTextRequest, "text" | "entities"> & {
    readonly text?: string;
    readonly entities?: readonly MessageEntity[];
  },
  links: readonly MessageActionLink[],
): Promise<MessageSnapshot> {
  const row = actionRow(pluginId, links);
  const prefix = request.text === undefined || request.text === "" ? "" : `${request.text}\n`;
  const entities = [...(request.entities ?? [])];
  for (const entity of row.entities) {
    entities.push({
      ...entity,
      offset: entity.offset + prefix.length,
    });
  }
  return messages.sendText({
    ...request,
    text: `${prefix}${row.text}`,
    entities,
  });
}

export function onMessageAction(
  events: { on(type: "message_action", listener: (event: MessageActionEvent) => void): Unsubscribe },
  listener: (event: MessageActionEvent) => void,
): Unsubscribe {
  return events.on("message_action", listener);
}
