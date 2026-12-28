// Generated schema map; source of truth: contracts/sdk-contract.json

export const SDK_SCHEMA = {
  "api": 1,
  "namespaces": {
    "accounts": [
      {
        "name": "Accounts",
        "kind": "interface",
        "members": [
          {
            "name": "current",
            "kind": "method",
            "signature": "current(): Promise<number>;",
            "optional": false
          },
          {
            "name": "list",
            "kind": "method",
            "signature": "list(): Promise<readonly AccountSnapshot[]>;",
            "optional": false
          }
        ]
      },
      {
        "name": "HostInfo",
        "kind": "interface",
        "members": [
          {
            "name": "androidSdk",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "apiVersion",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "versionCode",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "versionName",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      }
    ],
    "actions": [
      {
        "name": "ACTION_LINK_MAX_ACTIONS",
        "kind": "const"
      },
      {
        "name": "ACTION_LINK_MAX_DATA_LENGTH",
        "kind": "const"
      },
      {
        "name": "ACTION_LINK_MAX_LABEL_LENGTH",
        "kind": "const"
      },
      {
        "name": "ACTION_LINK_MAX_URL_LENGTH",
        "kind": "const"
      },
      {
        "name": "ACTION_LINK_SCHEME",
        "kind": "const"
      },
      {
        "name": "ACTION_LINK_SEPARATOR",
        "kind": "const"
      },
      {
        "name": "ActionRow",
        "kind": "interface",
        "members": [
          {
            "name": "entities",
            "kind": "property",
            "type": "readonly MessageEntity[]",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageActionLink",
        "kind": "interface",
        "members": [
          {
            "name": "actionId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "data",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "label",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "ParsedActionLink",
        "kind": "interface",
        "members": [
          {
            "name": "actionId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "data",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "pluginId",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "actionLinkUrl",
        "kind": "function",
        "signature": "export declare function actionLinkUrl(pluginId: string, actionId: string, data?: string): string;"
      },
      {
        "name": "actionRow",
        "kind": "function",
        "signature": "export declare function actionRow(pluginId: string, links: readonly MessageActionLink[]): ActionRow;"
      },
      {
        "name": "onMessageAction",
        "kind": "function",
        "signature": "export declare function onMessageAction(events: { on(type: \"message_action\", listener: (event: MessageActionEvent) => void): Unsubscribe; }, listener: (event: MessageActionEvent) => void): Unsubscribe;"
      },
      {
        "name": "parseActionLink",
        "kind": "function",
        "signature": "export declare function parseActionLink(url: string): ParsedActionLink | null;"
      },
      {
        "name": "sendTextWithActions",
        "kind": "function",
        "signature": "export declare function sendTextWithActions(messages: Pick<Messages, \"sendText\">, pluginId: string, request: Omit<SendTextRequest, \"text\" | \"entities\"> & { readonly text?: string; readonly entities?: readonly MessageEntity[]; }, links: readonly MessageActionLink[]): Promise<MessageSnapshot>;"
      }
    ],
    "admin": [
      {
        "name": "ChatAdmin",
        "kind": "interface",
        "members": [
          {
            "name": "banMember",
            "kind": "method",
            "signature": "banMember(account: number, dialogId: number, userId: number, untilDate: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "clearHistory",
            "kind": "method",
            "signature": "clearHistory(account: number, dialogId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "createInviteLink",
            "kind": "method",
            "signature": "createInviteLink(account: number, dialogId: number, request: InviteLinkRequest): Promise<InviteLink>;",
            "optional": false
          },
          {
            "name": "deleteChat",
            "kind": "method",
            "signature": "deleteChat(account: number, dialogId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "deleteMessagesForAll",
            "kind": "method",
            "signature": "deleteMessagesForAll(account: number, dialogId: number, messageIds: readonly number[]): Promise<void>;",
            "optional": false
          },
          {
            "name": "demoteMember",
            "kind": "method",
            "signature": "demoteMember(account: number, dialogId: number, userId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "getInviteLinks",
            "kind": "method",
            "signature": "getInviteLinks(account: number, dialogId: number): Promise<readonly InviteLink[]>;",
            "optional": false
          },
          {
            "name": "kickMember",
            "kind": "method",
            "signature": "kickMember(account: number, dialogId: number, userId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "muteMember",
            "kind": "method",
            "signature": "muteMember(account: number, dialogId: number, userId: number, untilDate: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "pinMessage",
            "kind": "method",
            "signature": "pinMessage(account: number, dialogId: number, messageId: number, pin: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "promoteMember",
            "kind": "method",
            "signature": "promoteMember(account: number, dialogId: number, userId: number, rights: ChatAdminRights): Promise<void>;",
            "optional": false
          },
          {
            "name": "restrictMember",
            "kind": "method",
            "signature": "restrictMember(account: number, dialogId: number, userId: number, rights: ChatBannedRights): Promise<void>;",
            "optional": false
          },
          {
            "name": "revokeInviteLink",
            "kind": "method",
            "signature": "revokeInviteLink(account: number, dialogId: number, link: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "setDescription",
            "kind": "method",
            "signature": "setDescription(account: number, dialogId: number, description: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "setPhoto",
            "kind": "method",
            "signature": "setPhoto(account: number, dialogId: number, photo: MediaSource): Promise<void>;",
            "optional": false
          },
          {
            "name": "setSlowMode",
            "kind": "method",
            "signature": "setSlowMode(account: number, dialogId: number, seconds: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "setTitle",
            "kind": "method",
            "signature": "setTitle(account: number, dialogId: number, title: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "unbanMember",
            "kind": "method",
            "signature": "unbanMember(account: number, dialogId: number, userId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "unmuteMember",
            "kind": "method",
            "signature": "unmuteMember(account: number, dialogId: number, userId: number): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "appearance": [
      {
        "name": "Appearance",
        "kind": "interface",
        "members": [
          {
            "name": "apply",
            "kind": "method",
            "signature": "apply(spec: AppearanceSpec): Promise<void>;",
            "optional": false
          },
          {
            "name": "applyTheme",
            "kind": "method",
            "signature": "applyTheme(spec: AppearanceSpec): Promise<void>;",
            "optional": false
          },
          {
            "name": "avatarShape",
            "kind": "method",
            "signature": "avatarShape(): Promise<AvatarShape>;",
            "optional": false
          },
          {
            "name": "blurStrength",
            "kind": "method",
            "signature": "blurStrength(): Promise<number>;",
            "optional": false
          },
          {
            "name": "customColor",
            "kind": "method",
            "signature": "customColor(key: string, fallback: number): number;",
            "optional": false
          },
          {
            "name": "hasTheme",
            "kind": "method",
            "signature": "hasTheme(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "mainNavigation",
            "kind": "method",
            "signature": "mainNavigation(): Promise<MainNavigationStyle>;",
            "optional": false
          },
          {
            "name": "phoneDisplay",
            "kind": "method",
            "signature": "phoneDisplay(): Promise<PhoneDisplayState>;",
            "optional": false
          },
          {
            "name": "reset",
            "kind": "method",
            "signature": "reset(): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetAvatarShape",
            "kind": "method",
            "signature": "resetAvatarShape(): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetBlurStrength",
            "kind": "method",
            "signature": "resetBlurStrength(): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetMainNavigation",
            "kind": "method",
            "signature": "resetMainNavigation(): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetPhoneDisplay",
            "kind": "method",
            "signature": "resetPhoneDisplay(): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetTheme",
            "kind": "method",
            "signature": "resetTheme(): Promise<void>;",
            "optional": false
          },
          {
            "name": "setAvatarShape",
            "kind": "method",
            "signature": "setAvatarShape(shape: AvatarShape): Promise<void>;",
            "optional": false
          },
          {
            "name": "setBlurStrength",
            "kind": "method",
            "signature": "setBlurStrength(strength: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "setMainNavigation",
            "kind": "method",
            "signature": "setMainNavigation(style: Partial<MainNavigationStyle>): Promise<void>;",
            "optional": false
          },
          {
            "name": "setPhoneDisplay",
            "kind": "method",
            "signature": "setPhoneDisplay(spec: PhoneDisplaySpec): Promise<void>;",
            "optional": false
          },
          {
            "name": "state",
            "kind": "method",
            "signature": "state(): Promise<AppearanceState>;",
            "optional": false
          },
          {
            "name": "subscribe",
            "kind": "method",
            "signature": "subscribe(listener: () => void): Unsubscribe;",
            "optional": false
          },
          {
            "name": "theme",
            "kind": "method",
            "signature": "theme(): AppearanceTheme;",
            "optional": false
          },
          {
            "name": "themeColor",
            "kind": "method",
            "signature": "themeColor(token: string, fallback: number): number;",
            "optional": false
          }
        ]
      },
      {
        "name": "AppearanceBase",
        "kind": "type",
        "type": "\"light\" | \"dark\" | \"amoled\""
      },
      {
        "name": "AppearanceSpec",
        "kind": "interface",
        "members": [
          {
            "name": "base",
            "kind": "property",
            "type": "AppearanceBase",
            "optional": true
          },
          {
            "name": "colors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "customColors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "rawColors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          }
        ]
      },
      {
        "name": "AppearanceState",
        "kind": "interface",
        "members": [
          {
            "name": "active",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "appliedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "providerPluginId",
            "kind": "property",
            "type": "string | null",
            "optional": false
          }
        ]
      },
      {
        "name": "AppearanceTheme",
        "kind": "interface",
        "members": [
          {
            "name": "base",
            "kind": "property",
            "type": "AppearanceBase",
            "optional": false
          },
          {
            "name": "colors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": false
          },
          {
            "name": "customColors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": false
          },
          {
            "name": "rawColors",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": false
          }
        ]
      },
      {
        "name": "AvatarShape",
        "kind": "const"
      },
      {
        "name": "AvatarShape",
        "kind": "type",
        "type": "(typeof AvatarShape)[keyof typeof AvatarShape]"
      },
      {
        "name": "MainNavigationStyle",
        "kind": "interface",
        "members": [
          {
            "name": "dragSelectedTab",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "floatingMarginDp",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "heightDp",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "placement",
            "kind": "property",
            "type": "\"floating\" | \"docked\"",
            "optional": false
          },
          {
            "name": "visualStyle",
            "kind": "property",
            "type": "\"liquidGlass\" | \"material3\"",
            "optional": false
          },
          {
            "name": "widthDp",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "PhoneDisplayMode",
        "kind": "const"
      },
      {
        "name": "PhoneDisplayMode",
        "kind": "type",
        "type": "(typeof PhoneDisplayMode)[keyof typeof PhoneDisplayMode]"
      },
      {
        "name": "PhoneDisplayScope",
        "kind": "const"
      },
      {
        "name": "PhoneDisplayScope",
        "kind": "type",
        "type": "(typeof PhoneDisplayScope)[keyof typeof PhoneDisplayScope]"
      },
      {
        "name": "PhoneDisplaySpec",
        "kind": "interface",
        "members": [
          {
            "name": "mode",
            "kind": "property",
            "type": "PhoneDisplayMode",
            "optional": false
          },
          {
            "name": "replacement",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "scope",
            "kind": "property",
            "type": "PhoneDisplayScope",
            "optional": true
          }
        ]
      },
      {
        "name": "PhoneDisplayState",
        "kind": "interface",
        "members": [
          {
            "name": "mode",
            "kind": "property",
            "type": "PhoneDisplayMode",
            "optional": false
          },
          {
            "name": "replacement",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "scope",
            "kind": "property",
            "type": "PhoneDisplayScope",
            "optional": false
          }
        ]
      }
    ],
    "automation": [
      {
        "name": "Automation",
        "kind": "interface",
        "members": [
          {
            "name": "addRule",
            "kind": "method",
            "signature": "addRule(rule: AutomationRule): Promise<string>;",
            "optional": false
          },
          {
            "name": "removeRule",
            "kind": "method",
            "signature": "removeRule(id: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "rules",
            "kind": "method",
            "signature": "rules(): Promise<readonly RuleStatus[]>;",
            "optional": false
          },
          {
            "name": "runRule",
            "kind": "method",
            "signature": "runRule(id: string): Promise<RuleRunResult>;",
            "optional": false
          },
          {
            "name": "setRuleEnabled",
            "kind": "method",
            "signature": "setRuleEnabled(id: string, enabled: boolean): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "bridge": [
      {
        "name": "BridgeError",
        "kind": "class",
        "members": [
          {
            "name": "",
            "kind": "member",
            "signature": "constructor(code: string, message: string, data?: unknown);"
          },
          {
            "name": "code",
            "kind": "member",
            "signature": "readonly code: string;"
          },
          {
            "name": "data",
            "kind": "member",
            "signature": "readonly data: unknown;"
          },
          {
            "name": "toJSON",
            "kind": "member",
            "signature": "toJSON(): { code: string; message: string; data: unknown; };"
          }
        ]
      },
      {
        "name": "BridgeLogLevel",
        "kind": "type",
        "type": "\"debug\" | \"info\" | \"warn\" | \"error\""
      },
      {
        "name": "NgpBridge",
        "kind": "interface",
        "members": [
          {
            "name": "call",
            "kind": "method",
            "signature": "call(method: string, payload: string): Promise<string>;",
            "optional": false
          },
          {
            "name": "emit",
            "kind": "method",
            "signature": "emit(event: string, payload: string): void;",
            "optional": false
          },
          {
            "name": "log",
            "kind": "method",
            "signature": "log(level: BridgeLogLevel, message: string): void;",
            "optional": false
          },
          {
            "name": "ready",
            "kind": "method",
            "signature": "ready(): void;",
            "optional": false
          }
        ]
      },
      {
        "name": "bridgeReady",
        "kind": "function",
        "signature": "export declare function bridgeReady(): void;"
      },
      {
        "name": "callBridge",
        "kind": "function",
        "signature": "export declare function callBridge<T>(method: string, payload?: unknown): Promise<T>;"
      },
      {
        "name": "emitBridge",
        "kind": "function",
        "signature": "export declare function emitBridge(event: string, payload?: unknown): void;"
      },
      {
        "name": "getBridge",
        "kind": "function",
        "signature": "export declare function getBridge(): NgpBridge;"
      },
      {
        "name": "installNgpBridge",
        "kind": "function",
        "signature": "export declare function installNgpBridge(bridge: NgpBridge): void;"
      },
      {
        "name": "logBridge",
        "kind": "function",
        "signature": "export declare function logBridge(level: BridgeLogLevel, message: string): void;"
      }
    ],
    "catalog": [
      {
        "name": "AppearanceToken",
        "kind": "const"
      },
      {
        "name": "AppearanceToken",
        "kind": "type",
        "type": "(typeof AppearanceToken)[keyof typeof AppearanceToken]"
      },
      {
        "name": "COMMON_THEME_KEYS",
        "kind": "const"
      },
      {
        "name": "DENIED_STRING_PREFIXES",
        "kind": "const"
      },
      {
        "name": "ERROR_DESCRIPTIONS",
        "kind": "const"
      },
      {
        "name": "EVENT_CATALOG",
        "kind": "const"
      },
      {
        "name": "ErrorCode",
        "kind": "const"
      },
      {
        "name": "ErrorCode",
        "kind": "type",
        "type": "(typeof ErrorCode)[keyof typeof ErrorCode]"
      },
      {
        "name": "EventCatalogEntry",
        "kind": "interface",
        "members": [
          {
            "name": "description",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "requiredPermission",
            "kind": "property",
            "type": "Permission | null",
            "optional": false
          }
        ]
      },
      {
        "name": "HostIcon",
        "kind": "const"
      },
      {
        "name": "HostIcon",
        "kind": "type",
        "type": "(typeof HostIcon)[keyof typeof HostIcon]"
      },
      {
        "name": "PERMISSION_CATALOG",
        "kind": "const"
      },
      {
        "name": "PermissionCatalogEntry",
        "kind": "interface",
        "members": [
          {
            "name": "apis",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          },
          {
            "name": "defaultGranted",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "description",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "Permission",
            "optional": false
          },
          {
            "name": "requiresMinHost",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "risk",
            "kind": "property",
            "type": "PermissionRisk",
            "optional": false
          }
        ]
      },
      {
        "name": "RESOURCE_STRING_PLUGIN_PREFIX",
        "kind": "const"
      },
      {
        "name": "ResourceIconTarget",
        "kind": "const"
      },
      {
        "name": "ResourceIconTarget",
        "kind": "type",
        "type": "(typeof ResourceIconTarget)[keyof typeof ResourceIconTarget]"
      },
      {
        "name": "ResourceStringKey",
        "kind": "const"
      },
      {
        "name": "ResourceStringKey",
        "kind": "type",
        "type": "(typeof ResourceStringKey)[keyof typeof ResourceStringKey]"
      },
      {
        "name": "SCREEN_CATALOG",
        "kind": "const"
      },
      {
        "name": "SLOT_CATALOG",
        "kind": "const"
      },
      {
        "name": "SurfaceCatalogEntry",
        "kind": "interface",
        "members": [
          {
            "name": "description",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "key",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "requiredPermissions",
            "kind": "property",
            "type": "readonly Permission[]",
            "optional": false
          },
          {
            "name": "wired",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      }
    ],
    "chats": [
      {
        "name": "Chats",
        "kind": "interface",
        "members": [
          {
            "name": "archiveDialog",
            "kind": "method",
            "signature": "archiveDialog(account: number, dialogId: number, archived: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "createChannel",
            "kind": "method",
            "signature": "createChannel(request: CreateChannelRequest): Promise<DialogSnapshot>;",
            "optional": false
          },
          {
            "name": "createGroup",
            "kind": "method",
            "signature": "createGroup(request: CreateGroupRequest): Promise<DialogSnapshot>;",
            "optional": false
          },
          {
            "name": "getDialog",
            "kind": "method",
            "signature": "getDialog(account: number, dialogId: number): Promise<DialogSnapshot | null>;",
            "optional": false
          },
          {
            "name": "getDialogByUsername",
            "kind": "method",
            "signature": "getDialogByUsername(account: number, username: string): Promise<DialogSnapshot | null>;",
            "optional": false
          },
          {
            "name": "getDialogs",
            "kind": "method",
            "signature": "getDialogs(account: number, limit: number): Promise<readonly DialogSnapshot[]>;",
            "optional": false
          },
          {
            "name": "getMembers",
            "kind": "method",
            "signature": "getMembers(account: number, dialogId: number, limit: number, offset: number): Promise<readonly ChatMemberSnapshot[]>;",
            "optional": false
          },
          {
            "name": "join",
            "kind": "method",
            "signature": "join(account: number, dialogId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "leave",
            "kind": "method",
            "signature": "leave(account: number, dialogId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "muteDialog",
            "kind": "method",
            "signature": "muteDialog(account: number, dialogId: number, muteUntil: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "permissions",
            "kind": "method",
            "signature": "permissions(account: number, dialogId: number): Promise<ChatPermissionsSnapshot>;",
            "optional": false
          },
          {
            "name": "pinDialog",
            "kind": "method",
            "signature": "pinDialog(account: number, dialogId: number, pinned: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "searchDialogs",
            "kind": "method",
            "signature": "searchDialogs(account: number, query: string, limit: number): Promise<readonly DialogSnapshot[]>;",
            "optional": false
          }
        ]
      }
    ],
    "commands": [
      {
        "name": "COMMAND_PREFIXES",
        "kind": "const"
      },
      {
        "name": "CommandErrorCode",
        "kind": "type",
        "type": "\"E_COMMAND\" | \"E_ARGUMENT\" | \"E_DURATION\" | \"E_TARGET\" | \"E_PERMISSION\" | \"E_COOLDOWN\" | \"E_RATE_LIMITED\" | \"E_STORAGE\" | \"E_HOST\""
      },
      {
        "name": "CommandFailure",
        "kind": "interface",
        "members": [
          {
            "name": "code",
            "kind": "property",
            "type": "CommandErrorCode",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "ok",
            "kind": "property",
            "type": "false",
            "optional": false
          },
          {
            "name": "retryAfterMs",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "CommandPrefix",
        "kind": "type",
        "type": "(typeof COMMAND_PREFIXES)[number]"
      },
      {
        "name": "CommandRateLimitKey",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "command",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "CommandRateLimitOptions",
        "kind": "interface",
        "members": [
          {
            "name": "chatLimit",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "chatWindowMs",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "cooldownMs",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "CommandRateLimiter",
        "kind": "class",
        "members": [
          {
            "name": "",
            "kind": "member",
            "signature": "constructor(storage: Storage, options?: CommandRateLimitOptions);"
          },
          {
            "name": "chatLimit",
            "kind": "member",
            "signature": "private readonly chatLimit;"
          },
          {
            "name": "chatWindowMs",
            "kind": "member",
            "signature": "private readonly chatWindowMs;"
          },
          {
            "name": "consume",
            "kind": "member",
            "signature": "consume(key: CommandRateLimitKey, now?: number): Promise<CommandResult<undefined>>;"
          },
          {
            "name": "cooldownMs",
            "kind": "member",
            "signature": "private readonly cooldownMs;"
          },
          {
            "name": "storage",
            "kind": "member",
            "signature": "private readonly storage;"
          }
        ]
      },
      {
        "name": "CommandReplyRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "origin",
            "kind": "property",
            "type": "Origin",
            "optional": true
          },
          {
            "name": "replyToMessageId",
            "kind": "property",
            "type": "number | null",
            "optional": true
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "CommandResult",
        "kind": "type",
        "type": "CommandSuccess<T> | CommandFailure"
      },
      {
        "name": "CommandRight",
        "kind": "type",
        "type": "\"ban\" | \"pin\" | \"admin\""
      },
      {
        "name": "CommandSuccess",
        "kind": "interface",
        "members": [
          {
            "name": "ok",
            "kind": "property",
            "type": "true",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "T",
            "optional": false
          }
        ]
      },
      {
        "name": "CommandTarget",
        "kind": "interface",
        "members": [
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "source",
            "kind": "property",
            "type": "CommandTargetSource",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "CommandTargetSource",
        "kind": "type",
        "type": "\"reply\" | \"explicit\" | \"mention\" | \"self\""
      },
      {
        "name": "CommandTargetSources",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "chats",
            "kind": "property",
            "type": "Pick<Chats, \"getMembers\">",
            "optional": true
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "explicitUserId",
            "kind": "property",
            "type": "number | null",
            "optional": true
          },
          {
            "name": "memberLimit",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "mention",
            "kind": "property",
            "type": "string | null",
            "optional": true
          },
          {
            "name": "messageSenderId",
            "kind": "property",
            "type": "number | null",
            "optional": true
          },
          {
            "name": "messages",
            "kind": "property",
            "type": "Pick<Messages, \"getMessage\">",
            "optional": true
          },
          {
            "name": "replyToMessageId",
            "kind": "property",
            "type": "number | null",
            "optional": true
          },
          {
            "name": "selfId",
            "kind": "property",
            "type": "number | null",
            "optional": true
          }
        ]
      },
      {
        "name": "CommandToken",
        "kind": "interface",
        "members": [
          {
            "name": "args",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "prefix",
            "kind": "property",
            "type": "CommandPrefix",
            "optional": false
          },
          {
            "name": "raw",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "DURATION_MAX_MS",
        "kind": "const"
      },
      {
        "name": "DURATION_MIN_MS",
        "kind": "const"
      },
      {
        "name": "DurationBounds",
        "kind": "interface",
        "members": [
          {
            "name": "maxMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "minMs",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "TargetArgument",
        "kind": "type",
        "type": "{ readonly kind: \"user\"; readonly userId: number; } | { readonly kind: \"mention\"; readonly username: string; }"
      },
      {
        "name": "checkCommandRight",
        "kind": "function",
        "signature": "export declare function checkCommandRight(permissions: ChatPermissionsSnapshot | null | undefined, right: CommandRight): CommandResult<ChatPermissionsSnapshot>;"
      },
      {
        "name": "commandFailure",
        "kind": "function",
        "signature": "export declare function commandFailure(code: CommandErrorCode, message: string, retryAfterMs?: number): CommandFailure;"
      },
      {
        "name": "commandSuccess",
        "kind": "function",
        "signature": "export declare function commandSuccess<T>(value: T): CommandSuccess<T>;"
      },
      {
        "name": "formatCommandResult",
        "kind": "function",
        "signature": "export declare function formatCommandResult(result: CommandResult<unknown>, successText?: string): string;"
      },
      {
        "name": "formatDuration",
        "kind": "function",
        "signature": "export declare function formatDuration(durationMs: number): string;"
      },
      {
        "name": "parseCommand",
        "kind": "function",
        "signature": "export declare function parseCommand(text: string | null | undefined, prefixes?: readonly CommandPrefix[]): CommandToken | null;"
      },
      {
        "name": "parseDuration",
        "kind": "function",
        "signature": "export declare function parseDuration(input: string | null | undefined, bounds?: Partial<DurationBounds>): CommandResult<number>;"
      },
      {
        "name": "parseTargetArgument",
        "kind": "function",
        "signature": "export declare function parseTargetArgument(value: string | null | undefined): TargetArgument | null;"
      },
      {
        "name": "resolveCommandTarget",
        "kind": "function",
        "signature": "export declare function resolveCommandTarget(sources: CommandTargetSources): Promise<CommandResult<CommandTarget>>;"
      },
      {
        "name": "sendCommandReply",
        "kind": "function",
        "signature": "export declare function sendCommandReply(messages: Pick<Messages, \"sendText\">, request: CommandReplyRequest, result: CommandResult<unknown> | string, successText?: string): Promise<MessageSnapshot>;"
      }
    ],
    "context": [
      {
        "name": "HostToken",
        "kind": "interface",
        "members": [
          {
            "name": "[hostTokenBrand]",
            "kind": "property",
            "type": "T",
            "optional": true
          },
          {
            "name": "key",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "PluginContext",
        "kind": "interface",
        "members": [
          {
            "name": "accounts",
            "kind": "property",
            "type": "Accounts",
            "optional": false
          },
          {
            "name": "api",
            "kind": "property",
            "type": "1",
            "optional": false
          },
          {
            "name": "appearance",
            "kind": "property",
            "type": "Appearance",
            "optional": false
          },
          {
            "name": "automation",
            "kind": "method",
            "signature": "automation(): Promise<Automation>;",
            "optional": false
          },
          {
            "name": "chatAdmin",
            "kind": "method",
            "signature": "chatAdmin(): Promise<ChatAdmin>;",
            "optional": false
          },
          {
            "name": "chats",
            "kind": "method",
            "signature": "chats(): Promise<Chats>;",
            "optional": false
          },
          {
            "name": "clipboard",
            "kind": "property",
            "type": "Clipboard",
            "optional": false
          },
          {
            "name": "contacts",
            "kind": "property",
            "type": "Contacts",
            "optional": false
          },
          {
            "name": "contributions",
            "kind": "property",
            "type": "Contributions",
            "optional": false
          },
          {
            "name": "deletedMessages",
            "kind": "property",
            "type": "DeletedMessages",
            "optional": false
          },
          {
            "name": "events",
            "kind": "property",
            "type": "Events",
            "optional": false
          },
          {
            "name": "files",
            "kind": "property",
            "type": "Files",
            "optional": false
          },
          {
            "name": "fonts",
            "kind": "property",
            "type": "Fonts",
            "optional": false
          },
          {
            "name": "host",
            "kind": "property",
            "type": "HostInfo",
            "optional": false
          },
          {
            "name": "http",
            "kind": "property",
            "type": "Http",
            "optional": false
          },
          {
            "name": "interceptors",
            "kind": "property",
            "type": "Interceptors",
            "optional": false
          },
          {
            "name": "location",
            "kind": "property",
            "type": "Location",
            "optional": false
          },
          {
            "name": "logger",
            "kind": "property",
            "type": "Logger",
            "optional": false
          },
          {
            "name": "media",
            "kind": "property",
            "type": "Media",
            "optional": false
          },
          {
            "name": "messages",
            "kind": "method",
            "signature": "messages(): Promise<Messages>;",
            "optional": false
          },
          {
            "name": "native",
            "kind": "property",
            "type": "NativeBridge",
            "optional": false
          },
          {
            "name": "navigation",
            "kind": "property",
            "type": "Navigation",
            "optional": false
          },
          {
            "name": "notifications",
            "kind": "property",
            "type": "Notifications",
            "optional": false
          },
          {
            "name": "overlays",
            "kind": "property",
            "type": "Overlays",
            "optional": false
          },
          {
            "name": "permissions",
            "kind": "property",
            "type": "PluginPermissions",
            "optional": false
          },
          {
            "name": "plugin",
            "kind": "property",
            "type": "PluginInfo",
            "optional": false
          },
          {
            "name": "privacy",
            "kind": "property",
            "type": "Privacy",
            "optional": false
          },
          {
            "name": "protectedContent",
            "kind": "property",
            "type": "ProtectedContent",
            "optional": false
          },
          {
            "name": "require",
            "kind": "method",
            "signature": "require<T>(token: HostToken<T>): T;",
            "optional": false
          },
          {
            "name": "resources",
            "kind": "property",
            "type": "Resources",
            "optional": false
          },
          {
            "name": "scheduler",
            "kind": "property",
            "type": "Scheduler",
            "optional": false
          },
          {
            "name": "screens",
            "kind": "property",
            "type": "Screens",
            "optional": false
          },
          {
            "name": "storage",
            "kind": "property",
            "type": "ScopedStorage",
            "optional": false
          },
          {
            "name": "ui",
            "kind": "property",
            "type": "Ui",
            "optional": false
          },
          {
            "name": "users",
            "kind": "property",
            "type": "Users",
            "optional": false
          },
          {
            "name": "wallpapers",
            "kind": "property",
            "type": "Wallpapers",
            "optional": false
          },
          {
            "name": "webSockets",
            "kind": "property",
            "type": "WebSockets",
            "optional": false
          }
        ]
      },
      {
        "name": "PluginPermissions",
        "kind": "interface",
        "members": [
          {
            "name": "granted",
            "kind": "method",
            "signature": "granted(): readonly string[];",
            "optional": false
          },
          {
            "name": "isGranted",
            "kind": "method",
            "signature": "isGranted(permission: string): boolean;",
            "optional": false
          },
          {
            "name": "require",
            "kind": "method",
            "signature": "require(permission: string): void;",
            "optional": false
          }
        ]
      },
      {
        "name": "hostToken",
        "kind": "function",
        "signature": "export declare function hostToken<T>(key: string): HostToken<T>;"
      }
    ],
    "contributions": [
      {
        "name": "ChatToolbarAction",
        "kind": "interface",
        "members": [
          {
            "name": "handler",
            "kind": "property",
            "type": "(context: ChatToolbarActionContext) => void | Promise<void>",
            "optional": false
          },
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "permission",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "LocalizedText",
            "optional": false
          },
          {
            "name": "visible",
            "kind": "property",
            "type": "(context: ChatToolbarActionContext) => boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "ChatToolbarActionContext",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialog",
            "kind": "property",
            "type": "DialogSnapshot",
            "optional": true
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "selectedMessageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          }
        ]
      },
      {
        "name": "Contributions",
        "kind": "interface",
        "members": [
          {
            "name": "addChatToolbarAction",
            "kind": "method",
            "signature": "addChatToolbarAction(action: ChatToolbarAction): Registration;",
            "optional": false
          },
          {
            "name": "addMessageAction",
            "kind": "method",
            "signature": "addMessageAction(action: MessageAction): Registration;",
            "optional": false
          },
          {
            "name": "addMessageMenuProvider",
            "kind": "method",
            "signature": "addMessageMenuProvider(provider: MessageMenuProvider): Registration;",
            "optional": false
          },
          {
            "name": "addSettingsEntry",
            "kind": "method",
            "signature": "addSettingsEntry(entry: SettingsEntry): Registration;",
            "optional": false
          }
        ]
      },
      {
        "name": "IconRef",
        "kind": "type",
        "type": "{ readonly type: \"host\"; readonly name: string; } | { readonly type: \"asset\"; readonly path: string; }"
      },
      {
        "name": "LocalizedText",
        "kind": "type",
        "type": "string | Readonly<Record<string, string>>"
      },
      {
        "name": "MessageAction",
        "kind": "interface",
        "members": [
          {
            "name": "handler",
            "kind": "property",
            "type": "(context: MessageActionContext) => void | Promise<void>",
            "optional": false
          },
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "permission",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "LocalizedText",
            "optional": false
          },
          {
            "name": "visible",
            "kind": "property",
            "type": "(context: MessageActionContext) => boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "MessageActionContext",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageMenuAction",
        "kind": "type",
        "type": "\"REPLY\" | \"COPY\" | \"EDIT\" | \"DELETE\" | \"FORWARD\" | \"PIN\" | \"UNPIN\" | \"SELECT\" | \"SHARE\" | \"SAVE_TO_GALLERY\" | \"SAVE_TO_DOWNLOADS\""
      },
      {
        "name": "MessageMenuContext",
        "kind": "interface",
        "members": [
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageMenuProvider",
        "kind": "type",
        "type": "(context: MessageMenuContext) => MessageMenuSpec | null | undefined"
      },
      {
        "name": "MessageMenuSpec",
        "kind": "interface",
        "members": [
          {
            "name": "backgroundBlurStrength",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "blurBackground",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "primary",
            "kind": "property",
            "type": "readonly MessageMenuAction[]",
            "optional": true
          },
          {
            "name": "secondary",
            "kind": "property",
            "type": "readonly MessageMenuAction[]",
            "optional": true
          },
          {
            "name": "showReactions",
            "kind": "property",
            "type": "boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "SettingsEntry",
        "kind": "interface",
        "members": [
          {
            "name": "action",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "onAction",
            "kind": "property",
            "type": "(action: string, value?: unknown) => void | Promise<void>",
            "optional": true
          },
          {
            "name": "screen",
            "kind": "property",
            "type": "SettingsScreen",
            "optional": true
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "LocalizedText",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "LocalizedText",
            "optional": false
          }
        ]
      },
      {
        "name": "SettingsScreen",
        "kind": "interface",
        "members": [
          {
            "name": "",
            "kind": "member",
            "signature": "(): UiNode;"
          },
          {
            "name": "onAction",
            "kind": "method",
            "signature": "onAction?(action: string, value?: unknown): void | Promise<void>;",
            "optional": true
          }
        ]
      },
      {
        "name": "icons",
        "kind": "const"
      }
    ],
    "deleted-messages": [
      {
        "name": "DeletedMessages",
        "kind": "interface",
        "members": [
          {
            "name": "clear",
            "kind": "method",
            "signature": "clear(): Promise<void>;",
            "optional": false
          },
          {
            "name": "config",
            "kind": "method",
            "signature": "config(): Promise<GhostConfig>;",
            "optional": false
          },
          {
            "name": "configure",
            "kind": "method",
            "signature": "configure(config: Partial<GhostConfig>): Promise<void>;",
            "optional": false
          },
          {
            "name": "delete",
            "kind": "method",
            "signature": "delete(account: number, dialogId: number, messageId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "list",
            "kind": "method",
            "signature": "list(account: number, dialogId: number, offset?: number, limit?: number): Promise<readonly GhostMessage[]>;",
            "optional": false
          },
          {
            "name": "search",
            "kind": "method",
            "signature": "search(account: number, query: string, offset?: number, limit?: number): Promise<readonly GhostMessage[]>;",
            "optional": false
          },
          {
            "name": "stats",
            "kind": "method",
            "signature": "stats(): Promise<GhostStats>;",
            "optional": false
          }
        ]
      },
      {
        "name": "GhostConfig",
        "kind": "interface",
        "members": [
          {
            "name": "enabled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "icon",
            "kind": "property",
            "type": "GhostIcon",
            "optional": false
          },
          {
            "name": "maxBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "opacityPercent",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "retentionDays",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "GhostIcon",
        "kind": "type",
        "type": "\"CROSS\" | \"EYE\" | \"TRASH\""
      },
      {
        "name": "GhostMessage",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "caption",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "date",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "deletedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "MessageKind",
            "optional": false
          },
          {
            "name": "mediaMime",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "mediaName",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "mediaPath",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "mediaSize",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "outgoing",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "senderId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "senderName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string | null",
            "optional": false
          }
        ]
      },
      {
        "name": "GhostStats",
        "kind": "interface",
        "members": [
          {
            "name": "bytes",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "count",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "newestDeletedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "oldestDeletedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      }
    ],
    "events": [
      {
        "name": "AccountEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"STARTED\" | \"STOPPED\" | \"SWITCHED\"",
            "optional": false
          }
        ]
      },
      {
        "name": "AppLifecycleEvent",
        "kind": "interface",
        "members": [
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"START\" | \"RESUME\" | \"PAUSE\" | \"STOP\"",
            "optional": false
          }
        ]
      },
      {
        "name": "AutomationEvent",
        "kind": "interface",
        "members": [
          {
            "name": "errorCode",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "ruleId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "status",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatAdminChangedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "rights",
            "kind": "property",
            "type": "ChatAdminRights",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatClosedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatMemberChange",
        "kind": "type",
        "type": "\"JOINED\" | \"LEFT\" | \"BANNED\""
      },
      {
        "name": "ChatMemberEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "change",
            "kind": "property",
            "type": "ChatMemberChange",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatOpenedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialog",
            "kind": "property",
            "type": "DialogSnapshot",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatTitleChangedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "EventPriority",
        "kind": "type",
        "type": "\"low\" | \"normal\" | \"high\""
      },
      {
        "name": "Events",
        "kind": "interface",
        "members": [
          {
            "name": "on",
            "kind": "method",
            "signature": "on<T extends NextGramEventType>(type: T, listener: (event: NextGramEventMap[T]) => void | Promise<void>): Unsubscribe;",
            "optional": false
          },
          {
            "name": "on",
            "kind": "method",
            "signature": "on<T extends NextGramEventType>(type: T, priority: EventPriority, listener: (event: NextGramEventMap[T]) => void | Promise<void>): Unsubscribe;",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageActionEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "actionId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "data",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "pluginId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageDeletedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": true
          },
          {
            "name": "messageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageEditedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": false
          }
        ]
      },
      {
        "name": "MessagePinnedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "pinned",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageReactionEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "reaction",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "senderId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageReadEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageReceivedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageSendFailedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "errorCode",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "MessageSentEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "MessageSnapshot",
            "optional": false
          },
          {
            "name": "origin",
            "kind": "property",
            "type": "Origin",
            "optional": false
          }
        ]
      },
      {
        "name": "NextGramEventMap",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "AccountEvent",
            "optional": false
          },
          {
            "name": "app_lifecycle",
            "kind": "property",
            "type": "AppLifecycleEvent",
            "optional": false
          },
          {
            "name": "automation",
            "kind": "property",
            "type": "AutomationEvent",
            "optional": false
          },
          {
            "name": "chat_admin_changed",
            "kind": "property",
            "type": "ChatAdminChangedEvent",
            "optional": false
          },
          {
            "name": "chat_closed",
            "kind": "property",
            "type": "ChatClosedEvent",
            "optional": false
          },
          {
            "name": "chat_member",
            "kind": "property",
            "type": "ChatMemberEvent",
            "optional": false
          },
          {
            "name": "chat_opened",
            "kind": "property",
            "type": "ChatOpenedEvent",
            "optional": false
          },
          {
            "name": "chat_title_changed",
            "kind": "property",
            "type": "ChatTitleChangedEvent",
            "optional": false
          },
          {
            "name": "message_action",
            "kind": "property",
            "type": "MessageActionEvent",
            "optional": false
          },
          {
            "name": "message_deleted",
            "kind": "property",
            "type": "MessageDeletedEvent",
            "optional": false
          },
          {
            "name": "message_edited",
            "kind": "property",
            "type": "MessageEditedEvent",
            "optional": false
          },
          {
            "name": "message_pinned",
            "kind": "property",
            "type": "MessagePinnedEvent",
            "optional": false
          },
          {
            "name": "message_reaction",
            "kind": "property",
            "type": "MessageReactionEvent",
            "optional": false
          },
          {
            "name": "message_read",
            "kind": "property",
            "type": "MessageReadEvent",
            "optional": false
          },
          {
            "name": "message_received",
            "kind": "property",
            "type": "MessageReceivedEvent",
            "optional": false
          },
          {
            "name": "message_send_failed",
            "kind": "property",
            "type": "MessageSendFailedEvent",
            "optional": false
          },
          {
            "name": "message_sent",
            "kind": "property",
            "type": "MessageSentEvent",
            "optional": false
          },
          {
            "name": "notification",
            "kind": "property",
            "type": "NotificationEvent",
            "optional": false
          },
          {
            "name": "plugin_state",
            "kind": "property",
            "type": "PluginStateEvent",
            "optional": false
          },
          {
            "name": "resource_changed",
            "kind": "property",
            "type": "ResourceChangedEvent",
            "optional": false
          },
          {
            "name": "theme_changed",
            "kind": "property",
            "type": "ThemeChangedEvent",
            "optional": false
          },
          {
            "name": "typing",
            "kind": "property",
            "type": "TypingEvent",
            "optional": false
          },
          {
            "name": "user_status",
            "kind": "property",
            "type": "UserStatusEvent",
            "optional": false
          }
        ]
      },
      {
        "name": "NextGramEventType",
        "kind": "type",
        "type": "keyof NextGramEventMap"
      },
      {
        "name": "NotificationEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "PluginStateEvent",
        "kind": "interface",
        "members": [
          {
            "name": "enabled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "pluginId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "ResourceChangedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "kinds",
            "kind": "property",
            "type": "readonly ResourceKind[]",
            "optional": false
          },
          {
            "name": "providerPluginId",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "ThemeChangedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "dark",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "themeId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "TypingEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "action",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "UserStatusEvent",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "online",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      }
    ],
    "fonts": [
      {
        "name": "Fonts",
        "kind": "interface",
        "members": [
          {
            "name": "applyFromUri",
            "kind": "method",
            "signature": "applyFromUri(contentUri: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "clear",
            "kind": "method",
            "signature": "clear(): Promise<void>;",
            "optional": false
          },
          {
            "name": "hasStoredFont",
            "kind": "method",
            "signature": "hasStoredFont(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "restore",
            "kind": "method",
            "signature": "restore(): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "MAX_FONT_BYTES",
        "kind": "const"
      }
    ],
    "http": [
      {
        "name": "Http",
        "kind": "interface",
        "members": [
          {
            "name": "request",
            "kind": "method",
            "signature": "request(request: HttpRequest): Promise<HttpResponse>;",
            "optional": false
          }
        ]
      }
    ],
    "integrations": [
      {
        "name": "Clipboard",
        "kind": "interface",
        "members": [
          {
            "name": "read",
            "kind": "method",
            "signature": "read(): Promise<string>;",
            "optional": false
          },
          {
            "name": "write",
            "kind": "method",
            "signature": "write(text: string): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "ContactSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "phoneNumbers",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          }
        ]
      },
      {
        "name": "Contacts",
        "kind": "interface",
        "members": [
          {
            "name": "list",
            "kind": "method",
            "signature": "list(options?: ContactsListOptions): Promise<ContactsPage>;",
            "optional": false
          }
        ]
      },
      {
        "name": "ContactsListOptions",
        "kind": "interface",
        "members": [
          {
            "name": "limit",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "offset",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "ContactsPage",
        "kind": "interface",
        "members": [
          {
            "name": "contacts",
            "kind": "property",
            "type": "readonly ContactSnapshot[]",
            "optional": false
          },
          {
            "name": "hasMore",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "offset",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "FileEntry",
        "kind": "interface",
        "members": [
          {
            "name": "directory",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "modifiedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "path",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "FileListOptions",
        "kind": "interface",
        "members": [
          {
            "name": "limit",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "offset",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "FileStat",
        "kind": "interface",
        "members": [
          {
            "name": "directory",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "modifiedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "path",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "FileUsage",
        "kind": "interface",
        "members": [
          {
            "name": "fileCount",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "quotaBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "usedBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "Files",
        "kind": "interface",
        "members": [
          {
            "name": "delete",
            "kind": "method",
            "signature": "delete(path: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "list",
            "kind": "method",
            "signature": "list(path?: string, options?: FileListOptions): Promise<readonly FileEntry[]>;",
            "optional": false
          },
          {
            "name": "mkdir",
            "kind": "method",
            "signature": "mkdir(path: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "read",
            "kind": "method",
            "signature": "read(path: string): Promise<Uint8Array>;",
            "optional": false
          },
          {
            "name": "stat",
            "kind": "method",
            "signature": "stat(path: string): Promise<FileStat>;",
            "optional": false
          },
          {
            "name": "usage",
            "kind": "method",
            "signature": "usage(): Promise<FileUsage>;",
            "optional": false
          },
          {
            "name": "write",
            "kind": "method",
            "signature": "write(path: string, data: Uint8Array): Promise<FileStat>;",
            "optional": false
          }
        ]
      },
      {
        "name": "Location",
        "kind": "interface",
        "members": [
          {
            "name": "lastKnown",
            "kind": "method",
            "signature": "lastKnown(): Promise<LocationSnapshot>;",
            "optional": false
          },
          {
            "name": "requestCurrent",
            "kind": "method",
            "signature": "requestCurrent(request?: LocationRequest): Promise<LocationSnapshot>;",
            "optional": false
          }
        ]
      },
      {
        "name": "LocationRequest",
        "kind": "interface",
        "members": [
          {
            "name": "highAccuracy",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "timeoutMs",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "LocationSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "accuracyMeters",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "latitude",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "longitude",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "provider",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "time",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "WebSocketConnection",
        "kind": "interface",
        "members": [
          {
            "name": "close",
            "kind": "method",
            "signature": "close(code?: number, reason?: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "sendBinary",
            "kind": "method",
            "signature": "sendBinary(data: Uint8Array): Promise<void>;",
            "optional": false
          },
          {
            "name": "sendText",
            "kind": "method",
            "signature": "sendText(text: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "state",
            "kind": "property",
            "type": "WebSocketState",
            "optional": false
          }
        ]
      },
      {
        "name": "WebSocketListener",
        "kind": "interface",
        "members": [
          {
            "name": "onBinary",
            "kind": "method",
            "signature": "onBinary?(connection: WebSocketConnection, data: Uint8Array): void;",
            "optional": true
          },
          {
            "name": "onClosed",
            "kind": "method",
            "signature": "onClosed?(connection: WebSocketConnection, code: number, reason: string): void;",
            "optional": true
          },
          {
            "name": "onFailure",
            "kind": "method",
            "signature": "onFailure?(connection: WebSocketConnection, code: string, message: string): void;",
            "optional": true
          },
          {
            "name": "onOpen",
            "kind": "method",
            "signature": "onOpen?(connection: WebSocketConnection): void;",
            "optional": true
          },
          {
            "name": "onText",
            "kind": "method",
            "signature": "onText?(connection: WebSocketConnection, text: string): void;",
            "optional": true
          }
        ]
      },
      {
        "name": "WebSocketRequest",
        "kind": "interface",
        "members": [
          {
            "name": "headers",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "listener",
            "kind": "property",
            "type": "WebSocketListener",
            "optional": true
          },
          {
            "name": "protocols",
            "kind": "property",
            "type": "readonly string[]",
            "optional": true
          },
          {
            "name": "url",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "WebSocketState",
        "kind": "type",
        "type": "\"CONNECTING\" | \"OPEN\" | \"CLOSING\" | \"CLOSED\" | \"FAILED\""
      },
      {
        "name": "WebSockets",
        "kind": "interface",
        "members": [
          {
            "name": "connect",
            "kind": "method",
            "signature": "connect(request: WebSocketRequest): Promise<WebSocketConnection>;",
            "optional": false
          }
        ]
      }
    ],
    "interceptors": [
      {
        "name": "Interceptors",
        "kind": "interface",
        "members": [
          {
            "name": "notification",
            "kind": "method",
            "signature": "notification(interceptor: NotificationInterceptor): Unsubscribe;",
            "optional": false
          },
          {
            "name": "outgoing",
            "kind": "method",
            "signature": "outgoing(interceptor: OutgoingInterceptor): Unsubscribe;",
            "optional": false
          }
        ]
      },
      {
        "name": "NotificationInterceptor",
        "kind": "type",
        "type": "(notification: NotificationDraft) => NotificationDraft | null | Promise<NotificationDraft | null>"
      },
      {
        "name": "OutgoingInterceptor",
        "kind": "type",
        "type": "(message: OutgoingMessage) => OutgoingMessage | null | Promise<OutgoingMessage | null>"
      }
    ],
    "limits": [
      {
        "name": "LIMITS",
        "kind": "const"
      },
      {
        "name": "MAX_BUNDLE_BYTES",
        "kind": "const"
      },
      {
        "name": "MAX_CANVAS_OPS",
        "kind": "const"
      },
      {
        "name": "MAX_CANVAS_SERIALIZED_BYTES",
        "kind": "const"
      },
      {
        "name": "MAX_REQUEST_BYTES",
        "kind": "const"
      },
      {
        "name": "MAX_RESPONSE_BYTES",
        "kind": "const"
      },
      {
        "name": "MAX_STRING_LENGTH",
        "kind": "const"
      },
      {
        "name": "MAX_UI_DEPTH",
        "kind": "const"
      },
      {
        "name": "MAX_UI_NODES",
        "kind": "const"
      },
      {
        "name": "MAX_UI_SERIALIZED_BYTES",
        "kind": "const"
      },
      {
        "name": "utf8ByteLength",
        "kind": "function",
        "signature": "export declare function utf8ByteLength(value: string): number;"
      }
    ],
    "logger": [
      {
        "name": "Logger",
        "kind": "interface",
        "members": [
          {
            "name": "debug",
            "kind": "method",
            "signature": "debug(message: string, ...arguments_: readonly unknown[]): void;",
            "optional": false
          },
          {
            "name": "error",
            "kind": "method",
            "signature": "error(message: string, ...arguments_: readonly unknown[]): void;",
            "optional": false
          },
          {
            "name": "info",
            "kind": "method",
            "signature": "info(message: string, ...arguments_: readonly unknown[]): void;",
            "optional": false
          },
          {
            "name": "warn",
            "kind": "method",
            "signature": "warn(message: string, ...arguments_: readonly unknown[]): void;",
            "optional": false
          }
        ]
      }
    ],
    "media": [
      {
        "name": "CapturePhotoRequest",
        "kind": "interface",
        "members": [
          {
            "name": "fileName",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "maxBytes",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "Media",
        "kind": "interface",
        "members": [
          {
            "name": "capturePhoto",
            "kind": "method",
            "signature": "capturePhoto(request?: CapturePhotoRequest): Promise<PickedFile>;",
            "optional": false
          },
          {
            "name": "isSpeaking",
            "kind": "method",
            "signature": "isSpeaking(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "openPlayer",
            "kind": "method",
            "signature": "openPlayer(request: PlayMediaRequest): Promise<MediaPlayer>;",
            "optional": false
          },
          {
            "name": "pickFile",
            "kind": "method",
            "signature": "pickFile(request: PickFileRequest): Promise<PickedFile>;",
            "optional": false
          },
          {
            "name": "readAsset",
            "kind": "method",
            "signature": "readAsset(path: string): Promise<Uint8Array>;",
            "optional": false
          },
          {
            "name": "sendDocument",
            "kind": "method",
            "signature": "sendDocument(request: SendMediaRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "sendPhoto",
            "kind": "method",
            "signature": "sendPhoto(request: SendMediaRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "sendSticker",
            "kind": "method",
            "signature": "sendSticker(request: SendMediaRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "sendVoice",
            "kind": "method",
            "signature": "sendVoice(request: SendMediaRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "speak",
            "kind": "method",
            "signature": "speak(request: SpeakRequest): Promise<void>;",
            "optional": false
          },
          {
            "name": "startVoiceRecording",
            "kind": "method",
            "signature": "startVoiceRecording(request?: VoiceRecordRequest): Promise<VoiceRecording>;",
            "optional": false
          },
          {
            "name": "stopSpeaking",
            "kind": "method",
            "signature": "stopSpeaking(): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "MediaPlaybackState",
        "kind": "type",
        "type": "\"IDLE\" | \"PREPARING\" | \"READY\" | \"PLAYING\" | \"PAUSED\" | \"COMPLETED\" | \"STOPPED\" | \"ERROR\""
      },
      {
        "name": "MediaPlayer",
        "kind": "interface",
        "members": [
          {
            "name": "duration",
            "kind": "method",
            "signature": "duration(): Promise<number>;",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "isPlaying",
            "kind": "method",
            "signature": "isPlaying(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "pause",
            "kind": "method",
            "signature": "pause(): Promise<void>;",
            "optional": false
          },
          {
            "name": "play",
            "kind": "method",
            "signature": "play(): Promise<void>;",
            "optional": false
          },
          {
            "name": "position",
            "kind": "method",
            "signature": "position(): Promise<number>;",
            "optional": false
          },
          {
            "name": "release",
            "kind": "method",
            "signature": "release(): Promise<void>;",
            "optional": false
          },
          {
            "name": "seek",
            "kind": "method",
            "signature": "seek(positionMs: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "setVolume",
            "kind": "method",
            "signature": "setVolume(volume: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "snapshot",
            "kind": "method",
            "signature": "snapshot(): Promise<MediaPlayerSnapshot>;",
            "optional": false
          },
          {
            "name": "state",
            "kind": "method",
            "signature": "state(): Promise<MediaPlaybackState>;",
            "optional": false
          },
          {
            "name": "stop",
            "kind": "method",
            "signature": "stop(): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "MediaPlayerSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "durationMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "playing",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "positionMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "state",
            "kind": "property",
            "type": "MediaPlaybackState",
            "optional": false
          },
          {
            "name": "volume",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "PlayMediaRequest",
        "kind": "interface",
        "members": [
          {
            "name": "loop",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "source",
            "kind": "property",
            "type": "MediaSource",
            "optional": false
          },
          {
            "name": "startPositionMs",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "volume",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "RecordedAudio",
        "kind": "interface",
        "members": [
          {
            "name": "contentUri",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "durationMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "mimeType",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "SpeakRequest",
        "kind": "interface",
        "members": [
          {
            "name": "flushQueue",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "locale",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "pitch",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "rate",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "utteranceId",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "VoiceRecordRequest",
        "kind": "interface",
        "members": [
          {
            "name": "fileName",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "maxBytes",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "maxDurationMs",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "VoiceRecording",
        "kind": "interface",
        "members": [
          {
            "name": "cancel",
            "kind": "method",
            "signature": "cancel(): Promise<void>;",
            "optional": false
          },
          {
            "name": "elapsedMs",
            "kind": "method",
            "signature": "elapsedMs(): Promise<number>;",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "sizeBytes",
            "kind": "method",
            "signature": "sizeBytes(): Promise<number>;",
            "optional": false
          },
          {
            "name": "state",
            "kind": "method",
            "signature": "state(): Promise<VoiceRecordingState>;",
            "optional": false
          },
          {
            "name": "stop",
            "kind": "method",
            "signature": "stop(): Promise<RecordedAudio>;",
            "optional": false
          }
        ]
      },
      {
        "name": "VoiceRecordingState",
        "kind": "type",
        "type": "\"STARTING\" | \"RECORDING\" | \"STOPPED\" | \"CANCELLED\" | \"ERROR\""
      }
    ],
    "messages": [
      {
        "name": "Messages",
        "kind": "interface",
        "members": [
          {
            "name": "deleteMessages",
            "kind": "method",
            "signature": "deleteMessages(request: DeleteRequest): Promise<void>;",
            "optional": false
          },
          {
            "name": "editText",
            "kind": "method",
            "signature": "editText(request: EditTextRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "forwardMessages",
            "kind": "method",
            "signature": "forwardMessages(request: ForwardRequest): Promise<readonly MessageSnapshot[]>;",
            "optional": false
          },
          {
            "name": "getMessage",
            "kind": "method",
            "signature": "getMessage(account: number, dialogId: number, messageId: number): Promise<MessageSnapshot | null>;",
            "optional": false
          },
          {
            "name": "getMessages",
            "kind": "method",
            "signature": "getMessages(account: number, dialogId: number, limit: number, offset: number): Promise<readonly MessageSnapshot[]>;",
            "optional": false
          },
          {
            "name": "markAsRead",
            "kind": "method",
            "signature": "markAsRead(account: number, dialogId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "saveDraft",
            "kind": "method",
            "signature": "saveDraft(account: number, dialogId: number, text: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "searchMessages",
            "kind": "method",
            "signature": "searchMessages(account: number, dialogId: number, query: string, limit: number): Promise<readonly MessageSnapshot[]>;",
            "optional": false
          },
          {
            "name": "sendMedia",
            "kind": "method",
            "signature": "sendMedia(request: SendMediaRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "sendReaction",
            "kind": "method",
            "signature": "sendReaction(request: ReactionRequest): Promise<void>;",
            "optional": false
          },
          {
            "name": "sendText",
            "kind": "method",
            "signature": "sendText(request: SendTextRequest): Promise<MessageSnapshot>;",
            "optional": false
          },
          {
            "name": "sendTyping",
            "kind": "method",
            "signature": "sendTyping(account: number, dialogId: number): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "native": [
      {
        "name": "NativeBridge",
        "kind": "interface",
        "members": [
          {
            "name": "call",
            "kind": "method",
            "signature": "call(method: string, arguments_?: unknown): Promise<unknown>;",
            "optional": false
          }
        ]
      }
    ],
    "navigation": [
      {
        "name": "Navigation",
        "kind": "interface",
        "members": [
          {
            "name": "back",
            "kind": "method",
            "signature": "back(): boolean;",
            "optional": false
          },
          {
            "name": "openChat",
            "kind": "method",
            "signature": "openChat(dialogId: number, account?: number): void;",
            "optional": false
          },
          {
            "name": "openLink",
            "kind": "method",
            "signature": "openLink(url: string): void;",
            "optional": false
          },
          {
            "name": "openPluginSettings",
            "kind": "method",
            "signature": "openPluginSettings(): void;",
            "optional": false
          },
          {
            "name": "openProfile",
            "kind": "method",
            "signature": "openProfile(userId: number, account?: number): void;",
            "optional": false
          },
          {
            "name": "openScreen",
            "kind": "method",
            "signature": "openScreen(screen: ScreenKey, parameters?: Readonly<Record<string, unknown>>): void;",
            "optional": false
          },
          {
            "name": "openSettings",
            "kind": "method",
            "signature": "openSettings(): void;",
            "optional": false
          },
          {
            "name": "openUrl",
            "kind": "method",
            "signature": "openUrl(url: string): void;",
            "optional": false
          }
        ]
      }
    ],
    "notifications": [
      {
        "name": "Notifications",
        "kind": "interface",
        "members": [
          {
            "name": "cancel",
            "kind": "method",
            "signature": "cancel(account: number, notificationId: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "list",
            "kind": "method",
            "signature": "list(account: number): Promise<readonly NotificationSnapshot[]>;",
            "optional": false
          },
          {
            "name": "update",
            "kind": "method",
            "signature": "update(account: number, notificationId: number, update: NotificationUpdate): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "overlay": [
      {
        "name": "OverlayAnchor",
        "kind": "type",
        "type": "\"top_start\" | \"top_end\" | \"bottom_start\" | \"bottom_end\" | \"center\""
      },
      {
        "name": "OverlayContext",
        "kind": "interface",
        "members": [
          {
            "name": "appearance",
            "kind": "method",
            "signature": "appearance(): AppearanceTheme;",
            "optional": false
          },
          {
            "name": "density",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dismiss",
            "kind": "method",
            "signature": "dismiss(): void;",
            "optional": false
          },
          {
            "name": "fontScale",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "height",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "insets",
            "kind": "property",
            "type": "Insets",
            "optional": false
          },
          {
            "name": "isDark",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "layoutDirection",
            "kind": "property",
            "type": "\"ltr\" | \"rtl\"",
            "optional": false
          },
          {
            "name": "plugin",
            "kind": "method",
            "signature": "plugin(): PluginInfo;",
            "optional": false
          },
          {
            "name": "requestLayout",
            "kind": "method",
            "signature": "requestLayout(): void;",
            "optional": false
          },
          {
            "name": "spec",
            "kind": "property",
            "type": "{\n        readonly id: string;\n        readonly width: number;\n        readonly height: number;\n    }",
            "optional": false
          },
          {
            "name": "width",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "OverlayGesture",
        "kind": "type",
        "type": "\"tap\" | \"long_press\" | \"drag\" | \"drag_end\""
      },
      {
        "name": "OverlayHandle",
        "kind": "interface",
        "members": [
          {
            "name": "dismiss",
            "kind": "method",
            "signature": "dismiss(): void;",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "update",
            "kind": "method",
            "signature": "update(): void;",
            "optional": false
          }
        ]
      },
      {
        "name": "OverlaySpec",
        "kind": "interface",
        "members": [
          {
            "name": "anchor",
            "kind": "property",
            "type": "OverlayAnchor",
            "optional": true
          },
          {
            "name": "create",
            "kind": "property",
            "type": "(context: OverlayContext) => UiNode",
            "optional": false
          },
          {
            "name": "draggable",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "height",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "margin",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "onAction",
            "kind": "property",
            "type": "(action: string, nodeKey?: string, value?: unknown) => void | Promise<void>",
            "optional": true
          },
          {
            "name": "onGesture",
            "kind": "property",
            "type": "(gesture: OverlayGesture, x: number, y: number) => void | Promise<void>",
            "optional": true
          },
          {
            "name": "width",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "Overlays",
        "kind": "interface",
        "members": [
          {
            "name": "show",
            "kind": "method",
            "signature": "show(spec: OverlaySpec): OverlayHandle;",
            "optional": false
          }
        ]
      }
    ],
    "permissions": [
      {
        "name": "BLOCKED_PERMISSIONS",
        "kind": "const"
      },
      {
        "name": "BlockedPermission",
        "kind": "type",
        "type": "(typeof BLOCKED_PERMISSIONS)[number]"
      },
      {
        "name": "PERMISSION_RISK",
        "kind": "const"
      },
      {
        "name": "Permission",
        "kind": "type",
        "type": "\"ui.settings\" | \"ui.appearance\" | \"ui.resources\" | \"ui.strings\" | \"ui.chat\" | \"ui.chatlist\" | \"ui.profile\" | \"ui.drawer\" | \"ui.composer\" | \"ui.screens\" | \"ui.overlay\" | \"ui.custom_screens\" | \"messages.read\" | \"messages.send\" | \"messages.modify\" | \"messages.react\" | \"messages.automation\" | \"messages.deleted\" | \"protected.content\" | \"messages.background\" | \"chats.read\" | \"chats.members.read\" | \"chats.create\" | \"chats.join\" | \"chats.admin\" | \"users.read\" | \"contacts.read\" | \"media.read\" | \"media.write\" | \"media.playback\" | \"media.record\" | \"media.camera\" | \"media.tts\" | \"notifications.read\" | \"notifications.manage\" | \"accounts.list\" | \"accounts.switch\" | \"telegram.actions\" | \"privacy.control\" | \"transfer.speed\" | \"network\" | \"clipboard.read\" | \"clipboard.write\" | \"location\" | \"files.read\" | \"files.write\" | \"background\" | \"internal.access\""
      },
      {
        "name": "PermissionRisk",
        "kind": "type",
        "type": "\"low\" | \"medium\" | \"high\" | \"critical\""
      },
      {
        "name": "isBlockedPermission",
        "kind": "function",
        "signature": "export declare function isBlockedPermission(value: string): value is BlockedPermission;"
      },
      {
        "name": "isDefaultGranted",
        "kind": "function",
        "signature": "export declare function isDefaultGranted(permission: Permission): boolean;"
      },
      {
        "name": "isPermission",
        "kind": "function",
        "signature": "export declare function isPermission(value: string): value is Permission;"
      }
    ],
    "plugin": [
      {
        "name": "AppEvent",
        "kind": "interface",
        "members": [
          {
            "name": "timestamp",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "AppEventType",
            "optional": false
          }
        ]
      },
      {
        "name": "AppEventType",
        "kind": "type",
        "type": "\"START\" | \"RESUME\" | \"PAUSE\" | \"STOP\""
      },
      {
        "name": "NextGramPlugin",
        "kind": "interface",
        "members": [
          {
            "name": "onAccountStart",
            "kind": "method",
            "signature": "onAccountStart?(account: number): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onAccountStop",
            "kind": "method",
            "signature": "onAccountStop?(account: number): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onAppEvent",
            "kind": "method",
            "signature": "onAppEvent?(event: AppEvent): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onLoad",
            "kind": "method",
            "signature": "onLoad?(context: PluginContext): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onPermissionRevoked",
            "kind": "method",
            "signature": "onPermissionRevoked?(event: PermissionRevokedEvent): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onStart",
            "kind": "method",
            "signature": "onStart?(): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onStop",
            "kind": "method",
            "signature": "onStop?(): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onUnload",
            "kind": "method",
            "signature": "onUnload?(): void | Promise<void>;",
            "optional": true
          }
        ]
      },
      {
        "name": "PermissionRevokedEvent",
        "kind": "interface",
        "members": [
          {
            "name": "critical",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "permission",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "PluginDefinition",
        "kind": "type",
        "type": "NextGramPlugin"
      },
      {
        "name": "PluginInfo",
        "kind": "interface",
        "members": [
          {
            "name": "author",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "builtIn",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "description",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "developer",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "PluginKind",
            "optional": false
          },
          {
            "name": "license",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "unsigned",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "version",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "versionCode",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "PluginKind",
        "kind": "type",
        "type": "\"ts\" | \"java\" | \"hybrid\""
      },
      {
        "name": "definePlugin",
        "kind": "function",
        "signature": "export declare function definePlugin<T extends NextGramPlugin>(plugin: T): T;"
      },
      {
        "name": "defineScreen",
        "kind": "function",
        "signature": "export declare function defineScreen<T extends ScreenHandler>(handler: T): T;"
      },
      {
        "name": "defineSlot",
        "kind": "function",
        "signature": "export declare function defineSlot<T extends SlotHandler>(handler: T): T;"
      },
      {
        "name": "pluginInfo",
        "kind": "function",
        "signature": "export declare function pluginInfo(info: Pick<PluginInfo, \"id\" | \"name\" | \"version\" | \"versionCode\" | \"kind\"> & Partial<Omit<PluginInfo, \"id\" | \"name\" | \"version\" | \"versionCode\" | \"kind\">>): PluginInfo;"
      }
    ],
    "privacy": [
      {
        "name": "MAX_SEND_DELAY_SECONDS",
        "kind": "const"
      },
      {
        "name": "PresenceMode",
        "kind": "const"
      },
      {
        "name": "PresenceMode",
        "kind": "type",
        "type": "(typeof PresenceMode)[keyof typeof PresenceMode]"
      },
      {
        "name": "Privacy",
        "kind": "interface",
        "members": [
          {
            "name": "goOfflineNow",
            "kind": "method",
            "signature": "goOfflineNow(): Promise<void>;",
            "optional": false
          },
          {
            "name": "goOnlineNow",
            "kind": "method",
            "signature": "goOnlineNow(): Promise<void>;",
            "optional": false
          },
          {
            "name": "hideReadReceipts",
            "kind": "method",
            "signature": "hideReadReceipts(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "hideStoryViews",
            "kind": "method",
            "signature": "hideStoryViews(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "hideTyping",
            "kind": "method",
            "signature": "hideTyping(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "presenceMode",
            "kind": "method",
            "signature": "presenceMode(): Promise<PresenceMode>;",
            "optional": false
          },
          {
            "name": "sendDelaySeconds",
            "kind": "method",
            "signature": "sendDelaySeconds(): Promise<number>;",
            "optional": false
          },
          {
            "name": "setHideReadReceipts",
            "kind": "method",
            "signature": "setHideReadReceipts(hide: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "setHideStoryViews",
            "kind": "method",
            "signature": "setHideStoryViews(hide: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "setHideTyping",
            "kind": "method",
            "signature": "setHideTyping(hide: boolean): Promise<void>;",
            "optional": false
          },
          {
            "name": "setPresenceMode",
            "kind": "method",
            "signature": "setPresenceMode(mode: PresenceMode): Promise<void>;",
            "optional": false
          },
          {
            "name": "setSendDelaySeconds",
            "kind": "method",
            "signature": "setSendDelaySeconds(seconds: number): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "protected-content": [
      {
        "name": "CopyRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "fromDialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "toDialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ProtectedContent",
        "kind": "interface",
        "members": [
          {
            "name": "copyMessages",
            "kind": "method",
            "signature": "copyMessages(request: CopyRequest): Promise<readonly MessageSnapshot[]>;",
            "optional": false
          },
          {
            "name": "isProtected",
            "kind": "method",
            "signature": "isProtected(account: number, dialogId: number): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "isProtectedMessage",
            "kind": "method",
            "signature": "isProtectedMessage(account: number, dialogId: number, messageId: number): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "saveMedia",
            "kind": "method",
            "signature": "saveMedia(account: number, dialogId: number, messageId: number): Promise<SavedMedia>;",
            "optional": false
          },
          {
            "name": "setUnlockEnabled",
            "kind": "method",
            "signature": "setUnlockEnabled(enabled: boolean): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "SavedMedia",
        "kind": "interface",
        "members": [
          {
            "name": "fileName",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "MessageKind",
            "optional": false
          },
          {
            "name": "mimeType",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "uri",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      }
    ],
    "registration": [
      {
        "name": "Registration",
        "kind": "interface",
        "members": [
          {
            "name": "active",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "close",
            "kind": "method",
            "signature": "close(): void;",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "registration",
        "kind": "const"
      }
    ],
    "resources": [
      {
        "name": "ResourceBuilder",
        "kind": "interface",
        "members": [
          {
            "name": "build",
            "kind": "method",
            "signature": "build(): AppResources;",
            "optional": false
          },
          {
            "name": "chrome",
            "kind": "method",
            "signature": "chrome(spec: ChromeSpec): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "font",
            "kind": "method",
            "signature": "font(role: FontRole, assetPath: string): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "fontScale",
            "kind": "method",
            "signature": "fontScale(scale: number): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "haptic",
            "kind": "method",
            "signature": "haptic(role: HapticRole, pattern: readonly number[]): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "icon",
            "kind": "method",
            "signature": "icon(key: string, assetPath: string): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "motion",
            "kind": "method",
            "signature": "motion(role: MotionRole, spec: MotionSpec): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "sound",
            "kind": "method",
            "signature": "sound(role: SoundRole, assetPath: string): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "string",
            "kind": "method",
            "signature": "string(key: string, value: string): ResourceBuilder;",
            "optional": false
          },
          {
            "name": "wallpaper",
            "kind": "method",
            "signature": "wallpaper(spec: WallpaperSpec): ResourceBuilder;",
            "optional": false
          }
        ]
      },
      {
        "name": "Resources",
        "kind": "interface",
        "members": [
          {
            "name": "apply",
            "kind": "method",
            "signature": "apply(resources: AppResources): Promise<void>;",
            "optional": false
          },
          {
            "name": "isActive",
            "kind": "method",
            "signature": "isActive(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "reset",
            "kind": "method",
            "signature": "reset(): Promise<void>;",
            "optional": false
          },
          {
            "name": "state",
            "kind": "method",
            "signature": "state(): Promise<ResourceState>;",
            "optional": false
          }
        ]
      },
      {
        "name": "chrome",
        "kind": "const"
      },
      {
        "name": "motion",
        "kind": "const"
      },
      {
        "name": "resourceSet",
        "kind": "function",
        "signature": "export declare function resourceSet(): ResourceBuilder;"
      },
      {
        "name": "wallpaper",
        "kind": "const"
      }
    ],
    "scheduler": [
      {
        "name": "ScheduledTask",
        "kind": "interface",
        "members": [
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "Scheduler",
        "kind": "interface",
        "members": [
          {
            "name": "after",
            "kind": "method",
            "signature": "after(delayMs: number, task: SchedulerCallback): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "after",
            "kind": "method",
            "signature": "after(delayMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "at",
            "kind": "method",
            "signature": "at(epochMs: number, task: SchedulerCallback): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "at",
            "kind": "method",
            "signature": "at(epochMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "cancel",
            "kind": "method",
            "signature": "cancel(id: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "cancelAll",
            "kind": "method",
            "signature": "cancelAll(): Promise<void>;",
            "optional": false
          },
          {
            "name": "every",
            "kind": "method",
            "signature": "every(periodMs: number, task: SchedulerCallback): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "every",
            "kind": "method",
            "signature": "every(periodMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;",
            "optional": false
          },
          {
            "name": "runOnBackground",
            "kind": "method",
            "signature": "runOnBackground?(task: SchedulerCallback): Promise<void>;",
            "optional": true
          },
          {
            "name": "runOnMain",
            "kind": "method",
            "signature": "runOnMain?(task: SchedulerCallback): Promise<void>;",
            "optional": true
          }
        ]
      },
      {
        "name": "SchedulerCallback",
        "kind": "type",
        "type": "() => void | Promise<void>"
      }
    ],
    "screens": [
      {
        "name": "ScreenContext",
        "kind": "interface",
        "members": [
          {
            "name": "appearance",
            "kind": "method",
            "signature": "appearance(): AppearanceTheme;",
            "optional": false
          },
          {
            "name": "density",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "fontScale",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "insets",
            "kind": "property",
            "type": "Insets",
            "optional": false
          },
          {
            "name": "isDark",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "key",
            "kind": "property",
            "type": "ScreenKey",
            "optional": false
          },
          {
            "name": "layoutDirection",
            "kind": "property",
            "type": "\"ltr\" | \"rtl\"",
            "optional": false
          },
          {
            "name": "navigation",
            "kind": "method",
            "signature": "navigation(): Navigation;",
            "optional": false
          },
          {
            "name": "plugin",
            "kind": "method",
            "signature": "plugin(): PluginInfo;",
            "optional": false
          },
          {
            "name": "requestLayout",
            "kind": "method",
            "signature": "requestLayout(): void;",
            "optional": false
          },
          {
            "name": "resources",
            "kind": "method",
            "signature": "resources(): ResourceState;",
            "optional": false
          }
        ]
      },
      {
        "name": "ScreenHandler",
        "kind": "interface",
        "members": [
          {
            "name": "create",
            "kind": "method",
            "signature": "create(context: ScreenContext): UiNode;",
            "optional": false
          },
          {
            "name": "onAction",
            "kind": "method",
            "signature": "onAction?(action: string, nodeKey?: string, value?: unknown): void | Promise<void>;",
            "optional": true
          },
          {
            "name": "onBackPressed",
            "kind": "method",
            "signature": "onBackPressed?(): boolean;",
            "optional": true
          },
          {
            "name": "onDestroy",
            "kind": "method",
            "signature": "onDestroy?(): void;",
            "optional": true
          },
          {
            "name": "onPause",
            "kind": "method",
            "signature": "onPause?(): void;",
            "optional": true
          },
          {
            "name": "onResume",
            "kind": "method",
            "signature": "onResume?(): void;",
            "optional": true
          },
          {
            "name": "onThemeChanged",
            "kind": "method",
            "signature": "onThemeChanged?(): void;",
            "optional": true
          }
        ]
      },
      {
        "name": "ScreenKey",
        "kind": "type",
        "type": "\"chat_list\" | \"chat\" | \"settings\" | \"profile\" | \"main_navigation\" | \"contacts\" | \"chat_topics\" | \"chat_edit\" | \"chat_members\" | \"invite_links\" | \"group_create\" | \"channel_create\" | \"theme\" | \"data\" | \"language\" | \"stickers\" | \"featured_stickers\" | \"wallpaper\" | \"proxy\" | \"cache\" | \"auto_delete\" | \"lite_mode\" | \"boosts\" | \"statistics\" | \"peer_color\" | \"channel_wallpaper\" | \"filters\" | \"filter_edit\" | \"filter_chats\" | \"archived_stickers\" | \"member_requests\" | \"chat_reactions\" | \"chat_rights\" | \"header_settings\" | \"data_usage\""
      },
      {
        "name": "Screens",
        "kind": "interface",
        "members": [
          {
            "name": "addSlot",
            "kind": "method",
            "signature": "addSlot(slot: SlotKey, spec: SlotSpec): Registration;",
            "optional": false
          },
          {
            "name": "open",
            "kind": "method",
            "signature": "open?(screen: ScreenKey, parameters?: Readonly<Record<string, unknown>>): void;",
            "optional": true
          },
          {
            "name": "openCustom",
            "kind": "method",
            "signature": "openCustom(handler: ScreenHandler): Promise<void>;",
            "optional": false
          },
          {
            "name": "replace",
            "kind": "method",
            "signature": "replace(screen: ScreenKey, handler: ScreenHandler): Registration;",
            "optional": false
          }
        ]
      },
      {
        "name": "SlotContext",
        "kind": "interface",
        "members": [
          {
            "name": "slot",
            "kind": "property",
            "type": "SlotKey",
            "optional": false
          },
          {
            "name": "surface",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "SlotHandler",
        "kind": "interface",
        "members": [
          {
            "name": "create",
            "kind": "method",
            "signature": "create(context: SlotContext): UiNode;",
            "optional": false
          },
          {
            "name": "onAction",
            "kind": "method",
            "signature": "onAction?(action: string, nodeKey?: string, value?: unknown): void | Promise<void>;",
            "optional": true
          }
        ]
      },
      {
        "name": "SlotKey",
        "kind": "type",
        "type": "\"chat_list_header\" | \"chat_list_footer\" | \"settings_header\" | \"settings_footer\" | \"chat_header\" | \"chat_composer\" | \"profile_header\" | \"main_navigation_start\" | \"main_navigation_end\" | \"message_bubble_footer\" | \"message_bubble_header\" | \"chat_list_item_badge\" | \"notification_footer\""
      },
      {
        "name": "SlotSpec",
        "kind": "interface",
        "members": [
          {
            "name": "create",
            "kind": "property",
            "type": "(context: SlotContext) => UiNode",
            "optional": false
          },
          {
            "name": "height",
            "kind": "property",
            "type": "number | \"wrap\" | \"match\"",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onAction",
            "kind": "property",
            "type": "(action: string, nodeKey?: string, value?: unknown) => void | Promise<void>",
            "optional": true
          },
          {
            "name": "order",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      }
    ],
    "settings-helper": [
      {
        "name": "SettingsDefaults",
        "kind": "type",
        "type": "Readonly<Record<string, unknown>>"
      },
      {
        "name": "SettingsStore",
        "kind": "interface",
        "members": [
          {
            "name": "get",
            "kind": "method",
            "signature": "get<K extends keyof T & string>(key: K): Promise<T[K]>;",
            "optional": false
          },
          {
            "name": "loadAll",
            "kind": "method",
            "signature": "loadAll(): Promise<{ readonly [K in keyof T]: T[K]; }>;",
            "optional": false
          },
          {
            "name": "reset",
            "kind": "method",
            "signature": "reset<K extends keyof T & string>(key: K): Promise<void>;",
            "optional": false
          },
          {
            "name": "resetAll",
            "kind": "method",
            "signature": "resetAll(): Promise<void>;",
            "optional": false
          },
          {
            "name": "set",
            "kind": "method",
            "signature": "set<K extends keyof T & string>(key: K, value: T[K]): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "createSettingsStore",
        "kind": "function",
        "signature": "export declare function createSettingsStore<T extends SettingsDefaults>(storage: Storage, defaults: T): SettingsStore<T>;"
      }
    ],
    "storage": [
      {
        "name": "ScopedStorage",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "method",
            "signature": "account(accountId: number): Storage;",
            "optional": false
          }
        ]
      },
      {
        "name": "Storage",
        "kind": "interface",
        "members": [
          {
            "name": "clear",
            "kind": "method",
            "signature": "clear(): Promise<void>;",
            "optional": false
          },
          {
            "name": "get",
            "kind": "method",
            "signature": "get<T = unknown>(key: string): Promise<T | null>;",
            "optional": false
          },
          {
            "name": "has",
            "kind": "method",
            "signature": "has(key: string): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "keys",
            "kind": "method",
            "signature": "keys(): Promise<readonly string[]>;",
            "optional": false
          },
          {
            "name": "remove",
            "kind": "method",
            "signature": "remove(key: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "set",
            "kind": "method",
            "signature": "set(key: string, value: unknown): Promise<void>;",
            "optional": false
          }
        ]
      }
    ],
    "testing": [
      {
        "name": "NavigationCall",
        "kind": "interface",
        "members": [
          {
            "name": "arguments",
            "kind": "property",
            "type": "readonly unknown[]",
            "optional": false
          },
          {
            "name": "method",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "TestHost",
        "kind": "interface",
        "members": [
          {
            "name": "chatToolbarActions",
            "kind": "method",
            "signature": "chatToolbarActions(): readonly ChatToolbarAction[];",
            "optional": false
          },
          {
            "name": "context",
            "kind": "property",
            "type": "PluginContext",
            "optional": false
          },
          {
            "name": "customScreens",
            "kind": "method",
            "signature": "customScreens(): readonly ScreenHandler[];",
            "optional": false
          },
          {
            "name": "dispose",
            "kind": "method",
            "signature": "dispose(): Promise<void>;",
            "optional": false
          },
          {
            "name": "emit",
            "kind": "method",
            "signature": "emit<T extends NextGramEventType>(type: T, event: NextGramEventMap[T]): Promise<void>;",
            "optional": false
          },
          {
            "name": "listenerErrors",
            "kind": "property",
            "type": "readonly unknown[]",
            "optional": false
          },
          {
            "name": "logs",
            "kind": "property",
            "type": "readonly TestLogEntry[]",
            "optional": false
          },
          {
            "name": "messageActions",
            "kind": "method",
            "signature": "messageActions(): readonly MessageAction[];",
            "optional": false
          },
          {
            "name": "messageMenuProviders",
            "kind": "method",
            "signature": "messageMenuProviders(): readonly MessageMenuProvider[];",
            "optional": false
          },
          {
            "name": "navigation",
            "kind": "property",
            "type": "TestNavigation",
            "optional": false
          },
          {
            "name": "permissions",
            "kind": "property",
            "type": "TestPermissions",
            "optional": false
          },
          {
            "name": "renderScreen",
            "kind": "method",
            "signature": "renderScreen(key: ScreenKey): ReturnType<ScreenHandler[\"create\"]>;",
            "optional": false
          },
          {
            "name": "renderSettings",
            "kind": "method",
            "signature": "renderSettings(id: string): ReturnType<NonNullable<SettingsEntry[\"screen\"]>>;",
            "optional": false
          },
          {
            "name": "renderSlot",
            "kind": "method",
            "signature": "renderSlot(slot: SlotKey, id?: string): ReturnType<SlotSpec[\"create\"]>;",
            "optional": false
          },
          {
            "name": "runChatToolbarAction",
            "kind": "method",
            "signature": "runChatToolbarAction(id: string, context: ChatToolbarActionContext): Promise<void>;",
            "optional": false
          },
          {
            "name": "runMessageAction",
            "kind": "method",
            "signature": "runMessageAction(id: string, message: MessageSnapshot): Promise<void>;",
            "optional": false
          },
          {
            "name": "runScreenAction",
            "kind": "method",
            "signature": "runScreenAction(key: ScreenKey, action: string, nodeKey?: string, value?: unknown): Promise<void>;",
            "optional": false
          },
          {
            "name": "runSettingsAction",
            "kind": "method",
            "signature": "runSettingsAction(id: string, action: string, value?: unknown): Promise<void>;",
            "optional": false
          },
          {
            "name": "runSlotAction",
            "kind": "method",
            "signature": "runSlotAction(slot: SlotKey, id: string | undefined, action: string, nodeKey?: string, value?: unknown): Promise<void>;",
            "optional": false
          },
          {
            "name": "scheduler",
            "kind": "property",
            "type": "TestScheduler",
            "optional": false
          },
          {
            "name": "settingsEntries",
            "kind": "method",
            "signature": "settingsEntries(): readonly SettingsEntry[];",
            "optional": false
          },
          {
            "name": "storage",
            "kind": "property",
            "type": "TestStorage",
            "optional": false
          },
          {
            "name": "ui",
            "kind": "property",
            "type": "TestUi",
            "optional": false
          }
        ]
      },
      {
        "name": "TestHostOptions",
        "kind": "interface",
        "members": [
          {
            "name": "accounts",
            "kind": "property",
            "type": "Partial<Accounts>",
            "optional": true
          },
          {
            "name": "appearance",
            "kind": "property",
            "type": "Partial<Appearance>",
            "optional": true
          },
          {
            "name": "automation",
            "kind": "property",
            "type": "Partial<Automation>",
            "optional": true
          },
          {
            "name": "chatAdmin",
            "kind": "property",
            "type": "Partial<ChatAdmin>",
            "optional": true
          },
          {
            "name": "chats",
            "kind": "property",
            "type": "Partial<Chats>",
            "optional": true
          },
          {
            "name": "clipboard",
            "kind": "property",
            "type": "Partial<Clipboard>",
            "optional": true
          },
          {
            "name": "contacts",
            "kind": "property",
            "type": "Partial<Contacts>",
            "optional": true
          },
          {
            "name": "deletedMessages",
            "kind": "property",
            "type": "Partial<DeletedMessages>",
            "optional": true
          },
          {
            "name": "files",
            "kind": "property",
            "type": "Partial<Files>",
            "optional": true
          },
          {
            "name": "fonts",
            "kind": "property",
            "type": "Partial<Fonts>",
            "optional": true
          },
          {
            "name": "host",
            "kind": "property",
            "type": "Partial<HostInfo>",
            "optional": true
          },
          {
            "name": "http",
            "kind": "property",
            "type": "Partial<Http>",
            "optional": true
          },
          {
            "name": "location",
            "kind": "property",
            "type": "Partial<Location>",
            "optional": true
          },
          {
            "name": "media",
            "kind": "property",
            "type": "Partial<Media>",
            "optional": true
          },
          {
            "name": "messages",
            "kind": "property",
            "type": "Partial<Messages>",
            "optional": true
          },
          {
            "name": "native",
            "kind": "property",
            "type": "Partial<NativeBridge>",
            "optional": true
          },
          {
            "name": "navigation",
            "kind": "property",
            "type": "Partial<Navigation>",
            "optional": true
          },
          {
            "name": "notifications",
            "kind": "property",
            "type": "Partial<Notifications>",
            "optional": true
          },
          {
            "name": "permissions",
            "kind": "property",
            "type": "readonly string[]",
            "optional": true
          },
          {
            "name": "plugin",
            "kind": "property",
            "type": "Partial<PluginInfo>",
            "optional": true
          },
          {
            "name": "privacy",
            "kind": "property",
            "type": "Partial<Privacy>",
            "optional": true
          },
          {
            "name": "protectedContent",
            "kind": "property",
            "type": "Partial<ProtectedContent>",
            "optional": true
          },
          {
            "name": "resources",
            "kind": "property",
            "type": "Partial<Resources>",
            "optional": true
          },
          {
            "name": "storage",
            "kind": "property",
            "type": "Readonly<Record<string, unknown>>",
            "optional": true
          },
          {
            "name": "ui",
            "kind": "property",
            "type": "Partial<Ui>",
            "optional": true
          },
          {
            "name": "users",
            "kind": "property",
            "type": "Partial<Users>",
            "optional": true
          },
          {
            "name": "wallpapers",
            "kind": "property",
            "type": "Partial<Wallpapers>",
            "optional": true
          },
          {
            "name": "webSockets",
            "kind": "property",
            "type": "Partial<WebSockets>",
            "optional": true
          }
        ]
      },
      {
        "name": "TestLogEntry",
        "kind": "interface",
        "members": [
          {
            "name": "arguments",
            "kind": "property",
            "type": "readonly unknown[]",
            "optional": false
          },
          {
            "name": "level",
            "kind": "property",
            "type": "\"debug\" | \"info\" | \"warn\" | \"error\"",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "TestNavigation",
        "kind": "interface",
        "members": [
          {
            "name": "calls",
            "kind": "property",
            "type": "readonly NavigationCall[]",
            "optional": false
          }
        ]
      },
      {
        "name": "TestPermissions",
        "kind": "interface",
        "members": [
          {
            "name": "grant",
            "kind": "method",
            "signature": "grant(permission: string): void;",
            "optional": false
          },
          {
            "name": "revoke",
            "kind": "method",
            "signature": "revoke(permission: string): void;",
            "optional": false
          }
        ]
      },
      {
        "name": "TestScheduledTask",
        "kind": "interface",
        "members": [
          {
            "name": "callback",
            "kind": "property",
            "type": "SchedulerCallback",
            "optional": true
          },
          {
            "name": "delayMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "event",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "payload",
            "kind": "property",
            "type": "unknown",
            "optional": false
          },
          {
            "name": "periodic",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "TestScheduler",
        "kind": "interface",
        "members": [
          {
            "name": "pending",
            "kind": "property",
            "type": "readonly TestScheduledTask[]",
            "optional": false
          },
          {
            "name": "runAll",
            "kind": "method",
            "signature": "runAll(): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "TestStorage",
        "kind": "interface",
        "members": [
          {
            "name": "snapshot",
            "kind": "method",
            "signature": "snapshot(): Readonly<Record<string, unknown>>;",
            "optional": false
          }
        ]
      },
      {
        "name": "TestUi",
        "kind": "interface",
        "members": [
          {
            "name": "bulletins",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          },
          {
            "name": "clipboard",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          },
          {
            "name": "invalidations",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "toasts",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          }
        ]
      },
      {
        "name": "createTestHost",
        "kind": "function",
        "signature": "export declare function createTestHost(options?: TestHostOptions): TestHost;"
      },
      {
        "name": "loadPlugin",
        "kind": "function",
        "signature": "export declare function loadPlugin(plugin: NextGramPlugin, options?: TestHostOptions): Promise<TestHost>;"
      },
      {
        "name": "testAccount",
        "kind": "function",
        "signature": "export declare function testAccount(overrides?: Partial<AccountSnapshot>): AccountSnapshot;"
      },
      {
        "name": "testDialog",
        "kind": "function",
        "signature": "export declare function testDialog(overrides?: Partial<DialogSnapshot>): DialogSnapshot;"
      },
      {
        "name": "testMessage",
        "kind": "function",
        "signature": "export declare function testMessage(overrides?: Partial<MessageSnapshot>): MessageSnapshot;"
      },
      {
        "name": "testUser",
        "kind": "function",
        "signature": "export declare function testUser(overrides?: Partial<UserSnapshot>): UserSnapshot;"
      }
    ],
    "trace": [
      {
        "name": "BridgeTraceEntry",
        "kind": "interface",
        "members": [
          {
            "name": "at",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "durationMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "errorCode",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "method",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "outcome",
            "kind": "property",
            "type": "BridgeTraceOutcome",
            "optional": false
          },
          {
            "name": "pluginId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "requestBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "responseBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "BridgeTraceOutcome",
        "kind": "type",
        "type": "\"ok\" | \"error\""
      },
      {
        "name": "BridgeTraceSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "enabled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "entries",
            "kind": "property",
            "type": "readonly BridgeTraceEntry[]",
            "optional": false
          }
        ]
      },
      {
        "name": "bridgeTrace",
        "kind": "const"
      }
    ],
    "ui": [
      {
        "name": "A11y",
        "kind": "interface",
        "members": [
          {
            "name": "focusOrder",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "focusable",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "hint",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "label",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "role",
            "kind": "property",
            "type": "AccessibilityRole",
            "optional": true
          },
          {
            "name": "stateDescription",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "AccessibilityRole",
        "kind": "type",
        "type": "\"button\" | \"link\" | \"switch\" | \"checkbox\" | \"slider\" | \"text\" | \"heading\" | \"image\" | \"list\" | \"listItem\""
      },
      {
        "name": "Alignment",
        "kind": "type",
        "type": "\"start\" | \"center\" | \"end\" | \"stretch\""
      },
      {
        "name": "AlphaOp",
        "kind": "interface",
        "members": [
          {
            "name": "op",
            "kind": "property",
            "type": "\"alpha\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "AvatarNode",
        "kind": "interface",
        "members": [
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "src",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"avatar\"",
            "optional": false
          }
        ]
      },
      {
        "name": "AvatarOptions",
        "kind": "type",
        "type": "NodeBase & { readonly name?: string; readonly src?: string; }"
      },
      {
        "name": "BadgeNode",
        "kind": "interface",
        "members": [
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"badge\"",
            "optional": false
          }
        ]
      },
      {
        "name": "Border",
        "kind": "interface",
        "members": [
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "radius",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "width",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ButtonNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "onPress",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"button\"",
            "optional": false
          }
        ]
      },
      {
        "name": "ButtonOptions",
        "kind": "type",
        "type": "NodeBase & { readonly onPress?: string; readonly subtitle?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "CanvasImageOp",
        "kind": "interface",
        "members": [
          {
            "name": "h",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"image\"",
            "optional": false
          },
          {
            "name": "src",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "w",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "CanvasNode",
        "kind": "interface",
        "members": [
          {
            "name": "onGesture",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "ops",
            "kind": "property",
            "type": "readonly CanvasOp[]",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"canvas\"",
            "optional": false
          }
        ]
      },
      {
        "name": "CanvasOp",
        "kind": "type",
        "type": "SaveOp | RestoreOp | TranslateOp | RotateOp | ScaleOp | AlphaOp | RectOp | CircleOp | LineOp | PathOp | CanvasTextOp | CanvasImageOp | ClipOp"
      },
      {
        "name": "CanvasOpName",
        "kind": "type",
        "type": "CanvasOp[\"op\"]"
      },
      {
        "name": "CanvasOptions",
        "kind": "type",
        "type": "NodeBase & { readonly onGesture?: string; }"
      },
      {
        "name": "CanvasTextOp",
        "kind": "interface",
        "members": [
          {
            "name": "align",
            "kind": "property",
            "type": "TextAlignment",
            "optional": true
          },
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"text\"",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "CardNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"card\"",
            "optional": false
          }
        ]
      },
      {
        "name": "CheckboxNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "label",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"checkbox\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "CheckboxOptions",
        "kind": "type",
        "type": "NodeBase & { readonly label?: string; readonly subtitle?: string; readonly onChange?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "CircleOp",
        "kind": "interface",
        "members": [
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"circle\"",
            "optional": false
          },
          {
            "name": "r",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ClipOp",
        "kind": "interface",
        "members": [
          {
            "name": "h",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"clip\"",
            "optional": false
          },
          {
            "name": "radius",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "w",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ColumnNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"column\"",
            "optional": false
          }
        ]
      },
      {
        "name": "ContainerOptions",
        "kind": "type",
        "type": "NodeBase & { readonly children?: readonly UiNode[]; }"
      },
      {
        "name": "Dimension",
        "kind": "type",
        "type": "number | \"match\" | \"wrap\""
      },
      {
        "name": "DividerNode",
        "kind": "interface",
        "members": [
          {
            "name": "type",
            "kind": "property",
            "type": "\"divider\"",
            "optional": false
          }
        ]
      },
      {
        "name": "FontWeight",
        "kind": "type",
        "type": "\"regular\" | \"medium\" | \"bold\""
      },
      {
        "name": "GestureAction",
        "kind": "type",
        "type": "TouchPhase | \"swipe\" | \"doubleTap\" | \"longPress\""
      },
      {
        "name": "GesturePayload",
        "kind": "interface",
        "members": [
          {
            "name": "action",
            "kind": "property",
            "type": "GestureAction",
            "optional": false
          },
          {
            "name": "direction",
            "kind": "property",
            "type": "SwipeDirection",
            "optional": true
          },
          {
            "name": "pressure",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "velocity",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "GridNode",
        "kind": "interface",
        "members": [
          {
            "name": "columns",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "items",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"grid\"",
            "optional": false
          }
        ]
      },
      {
        "name": "GridOptions",
        "kind": "type",
        "type": "NodeBase & { readonly items: readonly UiNode[]; readonly columns: number; }"
      },
      {
        "name": "HapticFeedbackRole",
        "kind": "type",
        "type": "\"tap\" | \"selection\" | \"longPress\" | \"success\" | \"warning\" | \"error\""
      },
      {
        "name": "IconButtonNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "onPress",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"iconButton\"",
            "optional": false
          }
        ]
      },
      {
        "name": "IconButtonOptions",
        "kind": "type",
        "type": "NodeBase & { readonly onPress?: string; }"
      },
      {
        "name": "IconNode",
        "kind": "interface",
        "members": [
          {
            "name": "name",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"icon\"",
            "optional": false
          }
        ]
      },
      {
        "name": "IconOptions",
        "kind": "type",
        "type": "NodeBase"
      },
      {
        "name": "ImageNode",
        "kind": "interface",
        "members": [
          {
            "name": "src",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"image\"",
            "optional": false
          }
        ]
      },
      {
        "name": "ImageOptions",
        "kind": "type",
        "type": "NodeBase"
      },
      {
        "name": "Insets",
        "kind": "interface",
        "members": [
          {
            "name": "bottom",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "end",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "left",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "right",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "start",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "top",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "Justification",
        "kind": "type",
        "type": "\"start\" | \"center\" | \"end\" | \"spaceBetween\" | \"spaceAround\""
      },
      {
        "name": "LineOp",
        "kind": "interface",
        "members": [
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"line\"",
            "optional": false
          },
          {
            "name": "width",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x1",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x2",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y1",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y2",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ListNode",
        "kind": "interface",
        "members": [
          {
            "name": "itemHeight",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "items",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"list\"",
            "optional": false
          }
        ]
      },
      {
        "name": "ListOptions",
        "kind": "type",
        "type": "NodeBase & { readonly items: readonly UiNode[]; readonly itemHeight?: number; }"
      },
      {
        "name": "Motion",
        "kind": "interface",
        "members": [
          {
            "name": "delay",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "direction",
            "kind": "property",
            "type": "MotionDirection",
            "optional": true
          },
          {
            "name": "distance",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "duration",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "easing",
            "kind": "property",
            "type": "MotionEasing",
            "optional": true
          },
          {
            "name": "effect",
            "kind": "property",
            "type": "MotionEffect",
            "optional": false
          },
          {
            "name": "repeat",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "scale",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "MotionDirection",
        "kind": "type",
        "type": "\"start\" | \"end\" | \"up\" | \"down\""
      },
      {
        "name": "MotionEasing",
        "kind": "type",
        "type": "\"linear\" | \"decelerate\" | \"accelerate\" | \"overshoot\""
      },
      {
        "name": "MotionEffect",
        "kind": "type",
        "type": "\"fade\" | \"slide\" | \"scale\""
      },
      {
        "name": "NodeBase",
        "kind": "interface",
        "members": [
          {
            "name": "a11y",
            "kind": "property",
            "type": "A11y",
            "optional": true
          },
          {
            "name": "animate",
            "kind": "property",
            "type": "Motion",
            "optional": true
          },
          {
            "name": "enter",
            "kind": "property",
            "type": "Motion",
            "optional": true
          },
          {
            "name": "haptic",
            "kind": "property",
            "type": "HapticFeedbackRole",
            "optional": true
          },
          {
            "name": "key",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "longPressHaptic",
            "kind": "property",
            "type": "HapticFeedbackRole",
            "optional": true
          },
          {
            "name": "onDoubleTap",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onLongPress",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onPress",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onSwipe",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "onTouch",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "press",
            "kind": "property",
            "type": "PressFeedback",
            "optional": true
          },
          {
            "name": "style",
            "kind": "property",
            "type": "Style",
            "optional": true
          },
          {
            "name": "testId",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "NodeOptions",
        "kind": "type",
        "type": "NodeBase"
      },
      {
        "name": "NumberFieldNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "max",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "min",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "placeholder",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"numberField\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "NumberFieldOptions",
        "kind": "type",
        "type": "NodeBase & { readonly text?: string; readonly placeholder?: string; readonly min?: number; readonly max?: number; readonly onChange?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "PathOp",
        "kind": "interface",
        "members": [
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "d",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "fill",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"path\"",
            "optional": false
          },
          {
            "name": "width",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "PressFeedback",
        "kind": "interface",
        "members": [
          {
            "name": "alpha",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "duration",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "scale",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "ProgressNode",
        "kind": "interface",
        "members": [
          {
            "name": "type",
            "kind": "property",
            "type": "\"progress\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "RectOp",
        "kind": "interface",
        "members": [
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "h",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"rect\"",
            "optional": false
          },
          {
            "name": "radius",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "w",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "RestoreOp",
        "kind": "interface",
        "members": [
          {
            "name": "op",
            "kind": "property",
            "type": "\"restore\"",
            "optional": false
          }
        ]
      },
      {
        "name": "RichTextNode",
        "kind": "interface",
        "members": [
          {
            "name": "spans",
            "kind": "property",
            "type": "readonly TextSpan[]",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"richText\"",
            "optional": false
          }
        ]
      },
      {
        "name": "RichTextOptions",
        "kind": "type",
        "type": "NodeBase"
      },
      {
        "name": "RotateOp",
        "kind": "interface",
        "members": [
          {
            "name": "degrees",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "op",
            "kind": "property",
            "type": "\"rotate\"",
            "optional": false
          }
        ]
      },
      {
        "name": "RowNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"row\"",
            "optional": false
          }
        ]
      },
      {
        "name": "SaveOp",
        "kind": "interface",
        "members": [
          {
            "name": "op",
            "kind": "property",
            "type": "\"save\"",
            "optional": false
          }
        ]
      },
      {
        "name": "ScaleOp",
        "kind": "interface",
        "members": [
          {
            "name": "op",
            "kind": "property",
            "type": "\"scale\"",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ScrollNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"scroll\"",
            "optional": false
          }
        ]
      },
      {
        "name": "SectionNode",
        "kind": "interface",
        "members": [
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"section\"",
            "optional": false
          }
        ]
      },
      {
        "name": "SelectNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "options",
            "kind": "property",
            "type": "readonly SelectOption[]",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"select\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "SelectOption",
        "kind": "interface",
        "members": [
          {
            "name": "label",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "SelectOptions",
        "kind": "type",
        "type": "NodeBase & { readonly onChange?: string; readonly text?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "SettingsPageNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": false
          },
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "key",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"settingsPage\"",
            "optional": false
          }
        ]
      },
      {
        "name": "SettingsPageOptions",
        "kind": "type",
        "type": "NodeBase & { readonly key: string; readonly subtitle?: string; readonly children: readonly UiNode[]; readonly icon?: IconRef; }"
      },
      {
        "name": "SliderNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "max",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "min",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"slider\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "SliderOptions",
        "kind": "type",
        "type": "NodeBase & { readonly min: number; readonly max: number; readonly onChange?: string; readonly text?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "SpacerNode",
        "kind": "interface",
        "members": [
          {
            "name": "type",
            "kind": "property",
            "type": "\"spacer\"",
            "optional": false
          }
        ]
      },
      {
        "name": "StackNode",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly UiNode[]",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"stack\"",
            "optional": false
          }
        ]
      },
      {
        "name": "Style",
        "kind": "interface",
        "members": [
          {
            "name": "align",
            "kind": "property",
            "type": "Alignment",
            "optional": true
          },
          {
            "name": "backdropBlur",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "background",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "border",
            "kind": "property",
            "type": "Border",
            "optional": true
          },
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "dim",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "elevation",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "flex",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "fontFamily",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "fontSize",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "fontWeight",
            "kind": "property",
            "type": "FontWeight",
            "optional": true
          },
          {
            "name": "gap",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "height",
            "kind": "property",
            "type": "Dimension",
            "optional": true
          },
          {
            "name": "justify",
            "kind": "property",
            "type": "Justification",
            "optional": true
          },
          {
            "name": "margin",
            "kind": "property",
            "type": "number | Insets",
            "optional": true
          },
          {
            "name": "maxHeight",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "maxWidth",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "minHeight",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "minWidth",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "opacity",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "padding",
            "kind": "property",
            "type": "number | Insets",
            "optional": true
          },
          {
            "name": "radius",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "scrim",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "textAlign",
            "kind": "property",
            "type": "TextAlignment",
            "optional": true
          },
          {
            "name": "visibility",
            "kind": "property",
            "type": "Visibility",
            "optional": true
          },
          {
            "name": "width",
            "kind": "property",
            "type": "Dimension",
            "optional": true
          }
        ]
      },
      {
        "name": "SwipeDirection",
        "kind": "type",
        "type": "\"start\" | \"end\" | \"up\" | \"down\""
      },
      {
        "name": "SwitchNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"switch\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "SwitchOptions",
        "kind": "type",
        "type": "NodeBase & { readonly onChange?: string; readonly text?: string; readonly subtitle?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "TextAlignment",
        "kind": "type",
        "type": "\"start\" | \"center\" | \"end\""
      },
      {
        "name": "TextFieldNode",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "IconRef",
            "optional": true
          },
          {
            "name": "multiline",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "onChange",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "placeholder",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"textField\"",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "TextFieldOptions",
        "kind": "type",
        "type": "NodeBase & { readonly placeholder?: string; readonly multiline?: boolean; readonly onChange?: string; readonly icon?: IconRef; }"
      },
      {
        "name": "TextNode",
        "kind": "interface",
        "members": [
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "\"text\"",
            "optional": false
          }
        ]
      },
      {
        "name": "TextOptions",
        "kind": "type",
        "type": "NodeBase"
      },
      {
        "name": "TextSpan",
        "kind": "interface",
        "members": [
          {
            "name": "bold",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "color",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "italic",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "mono",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "onPress",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "TouchPhase",
        "kind": "type",
        "type": "\"down\" | \"move\" | \"up\" | \"cancel\""
      },
      {
        "name": "TranslateOp",
        "kind": "interface",
        "members": [
          {
            "name": "op",
            "kind": "property",
            "type": "\"translate\"",
            "optional": false
          },
          {
            "name": "x",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "y",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "UiNode",
        "kind": "type",
        "type": "ColumnNode | RowNode | StackNode | ScrollNode | ListNode | GridNode | TextNode | RichTextNode | ImageNode | IconNode | ButtonNode | IconButtonNode | SettingsPageNode | SectionNode | TextFieldNode | NumberFieldNode | SwitchNode | SliderNode | SelectNode | CheckboxNode | SpacerNode | DividerNode | CardNode | AvatarNode | BadgeNode | ProgressNode | CanvasNode"
      },
      {
        "name": "UiNodeType",
        "kind": "type",
        "type": "UiNode[\"type\"]"
      },
      {
        "name": "Visibility",
        "kind": "type",
        "type": "\"visible\" | \"hidden\" | \"gone\""
      },
      {
        "name": "alpha",
        "kind": "function",
        "signature": "export declare function alpha(value: number): AlphaOp;"
      },
      {
        "name": "avatar",
        "kind": "function",
        "signature": "export declare function avatar(options?: AvatarOptions): AvatarNode;"
      },
      {
        "name": "badge",
        "kind": "function",
        "signature": "export declare function badge(value: string, options?: NodeOptions): BadgeNode;"
      },
      {
        "name": "button",
        "kind": "function",
        "signature": "export declare function button(label: string, options?: ButtonOptions): ButtonNode;"
      },
      {
        "name": "canvas",
        "kind": "function",
        "signature": "export declare function canvas(ops: readonly CanvasOp[], options?: CanvasOptions): CanvasNode;"
      },
      {
        "name": "card",
        "kind": "function",
        "signature": "export declare function card(options?: ContainerOptions): CardNode;"
      },
      {
        "name": "checkbox",
        "kind": "function",
        "signature": "export declare function checkbox(value: boolean, options?: CheckboxOptions): CheckboxNode;"
      },
      {
        "name": "circle",
        "kind": "function",
        "signature": "export declare function circle(x: number, y: number, radius: number, color: string): CircleOp;"
      },
      {
        "name": "clip",
        "kind": "function",
        "signature": "export declare function clip(x: number, y: number, width: number, height: number, options?: { readonly radius?: number; }): ClipOp;"
      },
      {
        "name": "column",
        "kind": "function",
        "signature": "export declare function column(options?: ContainerOptions): ColumnNode;"
      },
      {
        "name": "divider",
        "kind": "function",
        "signature": "export declare function divider(options?: NodeOptions): DividerNode;"
      },
      {
        "name": "grid",
        "kind": "function",
        "signature": "export declare function grid(options: GridOptions): GridNode;"
      },
      {
        "name": "icon",
        "kind": "function",
        "signature": "export declare function icon(name: string, options?: IconOptions): IconNode;"
      },
      {
        "name": "iconButton",
        "kind": "function",
        "signature": "export declare function iconButton(iconName: string, options?: IconButtonOptions): IconButtonNode;"
      },
      {
        "name": "image",
        "kind": "function",
        "signature": "export declare function image(src: string, options?: ImageOptions): ImageNode;"
      },
      {
        "name": "imageOp",
        "kind": "function",
        "signature": "export declare function imageOp(src: string, x: number, y: number, width: number, height: number): CanvasImageOp;"
      },
      {
        "name": "isGesturePayload",
        "kind": "function",
        "signature": "export declare function isGesturePayload(value: unknown): value is GesturePayload;"
      },
      {
        "name": "line",
        "kind": "function",
        "signature": "export declare function line(x1: number, y1: number, x2: number, y2: number, color: string, width: number): LineOp;"
      },
      {
        "name": "list",
        "kind": "function",
        "signature": "export declare function list(options: ListOptions): ListNode;"
      },
      {
        "name": "numberField",
        "kind": "function",
        "signature": "export declare function numberField(value: number, options?: NumberFieldOptions): NumberFieldNode;"
      },
      {
        "name": "path",
        "kind": "function",
        "signature": "export declare function path(d: string, color: string, options?: { readonly width?: number; readonly fill?: boolean; }): PathOp;"
      },
      {
        "name": "progress",
        "kind": "function",
        "signature": "export declare function progress(value: number, options?: NodeOptions): ProgressNode;"
      },
      {
        "name": "rect",
        "kind": "function",
        "signature": "export declare function rect(x: number, y: number, width: number, height: number, color: string, options?: { readonly radius?: number; }): RectOp;"
      },
      {
        "name": "restore",
        "kind": "function",
        "signature": "export declare function restore(): RestoreOp;"
      },
      {
        "name": "richText",
        "kind": "function",
        "signature": "export declare function richText(spans: readonly TextSpan[], options?: RichTextOptions): RichTextNode;"
      },
      {
        "name": "rotate",
        "kind": "function",
        "signature": "export declare function rotate(degrees: number): RotateOp;"
      },
      {
        "name": "row",
        "kind": "function",
        "signature": "export declare function row(options?: ContainerOptions): RowNode;"
      },
      {
        "name": "save",
        "kind": "function",
        "signature": "export declare function save(): SaveOp;"
      },
      {
        "name": "scale",
        "kind": "function",
        "signature": "export declare function scale(x: number, y: number): ScaleOp;"
      },
      {
        "name": "scroll",
        "kind": "function",
        "signature": "export declare function scroll(options?: ContainerOptions): ScrollNode;"
      },
      {
        "name": "select",
        "kind": "function",
        "signature": "export declare function select(value: string, choices: readonly SelectOption[], options?: SelectOptions): SelectNode;"
      },
      {
        "name": "settingsPage",
        "kind": "function",
        "signature": "export declare function settingsPage(title: string, options: SettingsPageOptions): SettingsPageNode;"
      },
      {
        "name": "settingsSection",
        "kind": "function",
        "signature": "export declare function settingsSection(title: string, options?: NodeOptions): SectionNode;"
      },
      {
        "name": "slider",
        "kind": "function",
        "signature": "export declare function slider(value: number, options: SliderOptions): SliderNode;"
      },
      {
        "name": "spacer",
        "kind": "function",
        "signature": "export declare function spacer(options?: NodeOptions): SpacerNode;"
      },
      {
        "name": "stack",
        "kind": "function",
        "signature": "export declare function stack(options?: ContainerOptions): StackNode;"
      },
      {
        "name": "text",
        "kind": "function",
        "signature": "export declare function text(value: string, options?: TextOptions): TextNode;"
      },
      {
        "name": "textField",
        "kind": "function",
        "signature": "export declare function textField(value: string, options?: TextFieldOptions): TextFieldNode;"
      },
      {
        "name": "textOp",
        "kind": "function",
        "signature": "export declare function textOp(value: string, x: number, y: number, size: number, color: string, options?: { readonly align?: TextAlignment; }): CanvasTextOp;"
      },
      {
        "name": "toggle",
        "kind": "function",
        "signature": "export declare function toggle(value: boolean, options?: SwitchOptions): SwitchNode;"
      },
      {
        "name": "translate",
        "kind": "function",
        "signature": "export declare function translate(x: number, y: number): TranslateOp;"
      }
    ],
    "ui-host": [
      {
        "name": "ChoiceDialogOptions",
        "kind": "interface",
        "members": [
          {
            "name": "options",
            "kind": "property",
            "type": "readonly string[]",
            "optional": false
          },
          {
            "name": "selectedIndex",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "DialogSpec",
        "kind": "interface",
        "members": [
          {
            "name": "destructive",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "message",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "negative",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "positive",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "InputDialogOptions",
        "kind": "interface",
        "members": [
          {
            "name": "hint",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "initialValue",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "message",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "negative",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "positive",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "PageRequest",
        "kind": "interface",
        "members": [
          {
            "name": "cursor",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "limit",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "screen",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "Ui",
        "kind": "interface",
        "members": [
          {
            "name": "copyToClipboard",
            "kind": "method",
            "signature": "copyToClipboard(text: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "invalidate",
            "kind": "method",
            "signature": "invalidate(): void;",
            "optional": false
          },
          {
            "name": "page",
            "kind": "method",
            "signature": "page(request: PageRequest): Promise<readonly UiNode[]>;",
            "optional": false
          },
          {
            "name": "pickChat",
            "kind": "method",
            "signature": "pickChat(account: number, title?: string): Promise<number>;",
            "optional": false
          },
          {
            "name": "showBulletin",
            "kind": "method",
            "signature": "showBulletin(text: string): Promise<void>;",
            "optional": false
          },
          {
            "name": "showChoice",
            "kind": "method",
            "signature": "showChoice(options: ChoiceDialogOptions): Promise<number>;",
            "optional": false
          },
          {
            "name": "showConfirm",
            "kind": "method",
            "signature": "showConfirm(spec: DialogSpec): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "showDialog",
            "kind": "method",
            "signature": "showDialog(spec: DialogSpec): Promise<void>;",
            "optional": false
          },
          {
            "name": "showInput",
            "kind": "method",
            "signature": "showInput(options: InputDialogOptions): Promise<string | null>;",
            "optional": false
          },
          {
            "name": "showToast",
            "kind": "method",
            "signature": "showToast(text: string): Promise<void>;",
            "optional": false
          }
        ]
      },
      {
        "name": "Unsubscribe",
        "kind": "type",
        "type": "() => void"
      }
    ],
    "users": [
      {
        "name": "Users",
        "kind": "interface",
        "members": [
          {
            "name": "getCurrentUser",
            "kind": "method",
            "signature": "getCurrentUser(account: number): Promise<UserSnapshot | null>;",
            "optional": false
          },
          {
            "name": "getUser",
            "kind": "method",
            "signature": "getUser(account: number, userId: number): Promise<UserSnapshot | null>;",
            "optional": false
          },
          {
            "name": "getUserBio",
            "kind": "method",
            "signature": "getUserBio(account: number, userId: number): Promise<string | null>;",
            "optional": false
          },
          {
            "name": "getUsers",
            "kind": "method",
            "signature": "getUsers(account: number, userIds: readonly number[]): Promise<readonly UserSnapshot[]>;",
            "optional": false
          },
          {
            "name": "searchUsers",
            "kind": "method",
            "signature": "searchUsers(account: number, query: string, limit: number): Promise<readonly UserSnapshot[]>;",
            "optional": false
          }
        ]
      }
    ],
    "validation": [
      {
        "name": "UiValidationCode",
        "kind": "type",
        "type": "\"E_UI_NODE\" | \"E_UI_TYPE\" | \"E_UI_CHILDREN\" | \"E_UI_DEPTH\" | \"E_UI_NODE_COUNT\" | \"E_UI_CYCLE\" | \"E_UI_STRING\" | \"E_UI_VALUE\" | \"E_UI_CANVAS_OP\" | \"E_UI_CANVAS_COUNT\" | \"E_UI_SIZE\""
      },
      {
        "name": "UiValidationError",
        "kind": "class",
        "members": [
          {
            "name": "",
            "kind": "member",
            "signature": "constructor(issues: readonly UiValidationIssue[]);"
          },
          {
            "name": "code",
            "kind": "member",
            "signature": "readonly code = \"E_UI_INVALID\";"
          },
          {
            "name": "issues",
            "kind": "member",
            "signature": "readonly issues: readonly UiValidationIssue[];"
          }
        ]
      },
      {
        "name": "UiValidationIssue",
        "kind": "interface",
        "members": [
          {
            "name": "code",
            "kind": "property",
            "type": "UiValidationCode",
            "optional": false
          },
          {
            "name": "message",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "path",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "UiValidationResult",
        "kind": "interface",
        "members": [
          {
            "name": "canvasOps",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "depth",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "issues",
            "kind": "property",
            "type": "readonly UiValidationIssue[]",
            "optional": false
          },
          {
            "name": "nodeCount",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "ok",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "serializedBytes",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "assertUiTree",
        "kind": "function",
        "signature": "export declare function assertUiTree(root: unknown): asserts root is UiNode;"
      },
      {
        "name": "validateUiTree",
        "kind": "function",
        "signature": "export declare function validateUiTree(root: unknown): UiValidationResult;"
      }
    ],
    "value-objects": [
      {
        "name": "AccountSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "active",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ActionType",
        "kind": "type",
        "type": "\"SEND_TEXT\" | \"SEND_MEDIA\" | \"DELETE\" | \"DELETE_FOR_ALL\" | \"FORWARD\" | \"REACT\" | \"NOTIFY\" | \"CALL_HANDLER\""
      },
      {
        "name": "ActionTypeAlias",
        "kind": "type",
        "type": "\"send_text\" | \"send_media\" | \"delete\" | \"delete_for_all\" | \"forward\" | \"react\" | \"notify\" | \"call_handler\""
      },
      {
        "name": "AppResources",
        "kind": "interface",
        "members": [
          {
            "name": "chrome",
            "kind": "property",
            "type": "ChromeSpec",
            "optional": true
          },
          {
            "name": "fontScale",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "fonts",
            "kind": "property",
            "type": "Partial<Readonly<Record<FontRole, string>>>",
            "optional": true
          },
          {
            "name": "haptics",
            "kind": "property",
            "type": "Partial<Readonly<Record<HapticRole, readonly number[]>>>",
            "optional": true
          },
          {
            "name": "icons",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "motion",
            "kind": "property",
            "type": "Partial<Readonly<Record<MotionRole, MotionSpec>>>",
            "optional": true
          },
          {
            "name": "sounds",
            "kind": "property",
            "type": "Partial<Readonly<Record<SoundRole, string>>>",
            "optional": true
          },
          {
            "name": "strings",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "wallpaper",
            "kind": "property",
            "type": "WallpaperSpec",
            "optional": true
          }
        ]
      },
      {
        "name": "AutomationRule",
        "kind": "interface",
        "members": [
          {
            "name": "actions",
            "kind": "property",
            "type": "readonly RuleAction[]",
            "optional": false
          },
          {
            "name": "enabled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "filter",
            "kind": "property",
            "type": "RuleFilter",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "limits",
            "kind": "property",
            "type": "RuleLimits",
            "optional": true
          },
          {
            "name": "trigger",
            "kind": "property",
            "type": "RuleTrigger",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatAdminRights",
        "kind": "interface",
        "members": [
          {
            "name": "addAdmins",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "anonymous",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "banUsers",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "changeInfo",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "deleteMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "editMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "inviteUsers",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "manageCall",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "manageTopics",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "pinMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "postMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatBannedRights",
        "kind": "interface",
        "members": [
          {
            "name": "changeInfo",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "embedLinks",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "inviteUsers",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "manageTopics",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "pinMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendGames",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendGifs",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendInline",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendMedia",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendPolls",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "sendStickers",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "untilDate",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "viewMessages",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatMemberSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "admin",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "bot",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "creator",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "joinedDate",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "rights",
            "kind": "property",
            "type": "ChatAdminRights | null",
            "optional": false
          },
          {
            "name": "userId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "username",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "ChatPermissionsSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "admin",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canBan",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canDelete",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canEdit",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canInvite",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canManageTopics",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canPin",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canPost",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canPromote",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "canSend",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "creator",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "ChromeSpec",
        "kind": "interface",
        "members": [
          {
            "name": "lightIcons",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "navigationBarColor",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "statusBarColor",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ConditionOp",
        "kind": "type",
        "type": "\"ALL\" | \"ANY\" | \"NOT\" | \"EQUALS\" | \"PREFIX\" | \"CONTAINS\" | \"WILDCARD\""
      },
      {
        "name": "CreateChannelRequest",
        "kind": "interface",
        "members": [
          {
            "name": "about",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "megagroup",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "photo",
            "kind": "property",
            "type": "MediaSource",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "CreateGroupRequest",
        "kind": "interface",
        "members": [
          {
            "name": "photo",
            "kind": "property",
            "type": "MediaSource",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "userIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          }
        ]
      },
      {
        "name": "DeleteMode",
        "kind": "type",
        "type": "\"FOR_ME\" | \"FOR_ALL\""
      },
      {
        "name": "DeleteRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          },
          {
            "name": "mode",
            "kind": "property",
            "type": "DeleteMode",
            "optional": false
          },
          {
            "name": "origin",
            "kind": "property",
            "type": "Origin",
            "optional": false
          }
        ]
      },
      {
        "name": "DialogSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "archived",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "channel",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "folderId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "group",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "lastMessageDate",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "muted",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "participantsCount",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "pinned",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "secret",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "unreadCount",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "username",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "DialogType",
        "kind": "type",
        "type": "\"USER\" | \"GROUP\" | \"CHANNEL\" | \"BOT\""
      },
      {
        "name": "EditTextRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "entities",
            "kind": "property",
            "type": "readonly MessageEntity[]",
            "optional": true
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "FontRole",
        "kind": "type",
        "type": "\"regular\" | \"medium\" | \"bold\" | \"italic\" | \"mono\" | \"code\""
      },
      {
        "name": "ForwardRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "fromDialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": false
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "toDialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "HapticRole",
        "kind": "type",
        "type": "\"selection\" | \"success\" | \"warning\" | \"error\" | \"messageSent\" | \"messageReceived\""
      },
      {
        "name": "HttpRequest",
        "kind": "interface",
        "members": [
          {
            "name": "body",
            "kind": "property",
            "type": "Uint8Array",
            "optional": true
          },
          {
            "name": "followRedirects",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "headers",
            "kind": "property",
            "type": "Readonly<Record<string, string>>",
            "optional": true
          },
          {
            "name": "method",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "timeoutMs",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "url",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "HttpResponse",
        "kind": "interface",
        "members": [
          {
            "name": "body",
            "kind": "property",
            "type": "Uint8Array",
            "optional": false
          },
          {
            "name": "contentType",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "headers",
            "kind": "property",
            "type": "Readonly<Record<string, readonly string[]>>",
            "optional": false
          },
          {
            "name": "status",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "InviteLink",
        "kind": "interface",
        "members": [
          {
            "name": "creatorId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "date",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "expireDate",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "link",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "requestNeeded",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "revoked",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "usage",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "usageLimit",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "InviteLinkRequest",
        "kind": "interface",
        "members": [
          {
            "name": "expireDate",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "requestNeeded",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "usageLimit",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "MediaKind",
        "kind": "type",
        "type": "\"PHOTO\" | \"DOCUMENT\" | \"VOICE\" | \"STICKER\""
      },
      {
        "name": "MediaSource",
        "kind": "type",
        "type": "{ readonly type: \"asset\"; readonly path: string; } | { readonly type: \"file\"; readonly contentUri: string; readonly mimeType?: string; readonly fileName?: string; } | { readonly type: \"bytes\"; readonly base64: string; readonly mimeType: string; readonly fileName: string; }"
      },
      {
        "name": "MessageEntity",
        "kind": "interface",
        "members": [
          {
            "name": "length",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "offset",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "type",
            "kind": "property",
            "type": "MessageEntityType",
            "optional": false
          },
          {
            "name": "url",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "MessageEntityType",
        "kind": "type",
        "type": "\"BOLD\" | \"ITALIC\" | \"UNDERLINE\" | \"STRIKETHROUGH\" | \"SPOILER\" | \"CODE\" | \"PRE\" | \"BLOCKQUOTE\" | \"TEXT_URL\" | \"MENTION\" | \"HASHTAG\" | \"CASHTAG\" | \"BOT_COMMAND\" | \"URL\" | \"EMAIL\" | \"PHONE\" | \"CUSTOM_EMOJI\" | \"OTHER\""
      },
      {
        "name": "MessageKind",
        "kind": "type",
        "type": "\"TEXT\" | \"PHOTO\" | \"VIDEO\" | \"FILE\" | \"VOICE\" | \"STICKER\" | \"GIF\" | \"LOCATION\" | \"CONTACT\" | \"POLL\" | \"SERVICE\" | \"OTHER\""
      },
      {
        "name": "MessageSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "caption",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "date",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "entities",
            "kind": "property",
            "type": "readonly MessageEntity[]",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "MessageKind",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "outgoing",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "replyToMessageId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "secret",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "senderId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "senderName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string | null",
            "optional": false
          }
        ]
      },
      {
        "name": "MotionRole",
        "kind": "type",
        "type": "\"fast\" | \"normal\" | \"slow\" | \"screenEnter\" | \"screenExit\" | \"listItem\""
      },
      {
        "name": "MotionSpec",
        "kind": "interface",
        "members": [
          {
            "name": "durationMs",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "easing",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "NotificationDraft",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "cancelled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "channelId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "NotificationSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "channelId",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "postedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "NotificationUpdate",
        "kind": "interface",
        "members": [
          {
            "name": "iconKey",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "sound",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "Origin",
        "kind": "type",
        "type": "\"USER\" | \"PLUGIN_UI\" | \"EVENT\" | \"SCHEDULE\""
      },
      {
        "name": "OutgoingMessage",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "caption",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "MessageKind",
            "optional": false
          },
          {
            "name": "media",
            "kind": "property",
            "type": "MediaSource",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "PickFileRequest",
        "kind": "interface",
        "members": [
          {
            "name": "kind",
            "kind": "property",
            "type": "MediaKind",
            "optional": false
          },
          {
            "name": "maxBytes",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "mimeTypes",
            "kind": "property",
            "type": "readonly string[]",
            "optional": true
          }
        ]
      },
      {
        "name": "PickedFile",
        "kind": "interface",
        "members": [
          {
            "name": "contentUri",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "mimeType",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "size",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "ReactionRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "reaction",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "remove",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "ResourceKind",
        "kind": "type",
        "type": "\"FONT\" | \"SOUND\" | \"WALLPAPER\" | \"ICON\" | \"STRINGS\" | \"HAPTICS\" | \"MOTION\" | \"CHROME\""
      },
      {
        "name": "ResourceState",
        "kind": "interface",
        "members": [
          {
            "name": "active",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "appliedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "kinds",
            "kind": "property",
            "type": "readonly ResourceKind[]",
            "optional": false
          },
          {
            "name": "providerPluginId",
            "kind": "property",
            "type": "string | null",
            "optional": false
          }
        ]
      },
      {
        "name": "RuleAction",
        "kind": "interface",
        "members": [
          {
            "name": "handlerName",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "media",
            "kind": "property",
            "type": "MediaSource",
            "optional": true
          },
          {
            "name": "messageId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "reaction",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "targetDialogId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "ActionType | ActionTypeAlias",
            "optional": false
          }
        ]
      },
      {
        "name": "RuleCondition",
        "kind": "interface",
        "members": [
          {
            "name": "children",
            "kind": "property",
            "type": "readonly RuleCondition[]",
            "optional": true
          },
          {
            "name": "field",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "op",
            "kind": "property",
            "type": "ConditionOp",
            "optional": false
          },
          {
            "name": "value",
            "kind": "property",
            "type": "string",
            "optional": true
          }
        ]
      },
      {
        "name": "RuleFilter",
        "kind": "interface",
        "members": [
          {
            "name": "condition",
            "kind": "property",
            "type": "RuleCondition",
            "optional": true
          },
          {
            "name": "dialogTypes",
            "kind": "property",
            "type": "readonly DialogType[]",
            "optional": true
          },
          {
            "name": "kinds",
            "kind": "property",
            "type": "readonly MessageKind[]",
            "optional": true
          },
          {
            "name": "outgoing",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "senderIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": true
          }
        ]
      },
      {
        "name": "RuleLimits",
        "kind": "interface",
        "members": [
          {
            "name": "maxRunsPerDay",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "maxRunsPerMinute",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "stopOnError",
            "kind": "property",
            "type": "boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "RuleRunResult",
        "kind": "interface",
        "members": [
          {
            "name": "actionsRun",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "completedAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "errorCode",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "ran",
            "kind": "property",
            "type": "boolean",
            "optional": false
          }
        ]
      },
      {
        "name": "RuleStatus",
        "kind": "interface",
        "members": [
          {
            "name": "enabled",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "lastError",
            "kind": "property",
            "type": "string | null",
            "optional": false
          },
          {
            "name": "lastRunAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "nextRunAt",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "runsToday",
            "kind": "property",
            "type": "number",
            "optional": false
          }
        ]
      },
      {
        "name": "RuleTrigger",
        "kind": "interface",
        "members": [
          {
            "name": "accountIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": true
          },
          {
            "name": "atEpochMs",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "dialogIds",
            "kind": "property",
            "type": "readonly number[]",
            "optional": true
          },
          {
            "name": "intervalMs",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "type",
            "kind": "property",
            "type": "TriggerType | TriggerTypeAlias",
            "optional": false
          }
        ]
      },
      {
        "name": "ScreenListItem",
        "kind": "interface",
        "members": [
          {
            "name": "icon",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "selected",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "subtitle",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "title",
            "kind": "property",
            "type": "string",
            "optional": false
          }
        ]
      },
      {
        "name": "SendMediaRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "caption",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "kind",
            "kind": "property",
            "type": "MediaKind",
            "optional": false
          },
          {
            "name": "origin",
            "kind": "property",
            "type": "Origin",
            "optional": false
          },
          {
            "name": "replyToMessageId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "scheduleDate",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "source",
            "kind": "property",
            "type": "MediaSource",
            "optional": false
          },
          {
            "name": "topicId",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "SendTextRequest",
        "kind": "interface",
        "members": [
          {
            "name": "account",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "dialogId",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "entities",
            "kind": "property",
            "type": "readonly MessageEntity[]",
            "optional": true
          },
          {
            "name": "origin",
            "kind": "property",
            "type": "Origin",
            "optional": false
          },
          {
            "name": "replyToMessageId",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "scheduleDate",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "silent",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "text",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "topicId",
            "kind": "property",
            "type": "number",
            "optional": true
          }
        ]
      },
      {
        "name": "SoundRole",
        "kind": "type",
        "type": "\"notification\" | \"inAppSent\" | \"inAppReceived\" | \"reaction\" | \"ringtone\""
      },
      {
        "name": "TriggerType",
        "kind": "type",
        "type": "\"MESSAGE_RECEIVED\" | \"MESSAGE_SENT\" | \"MESSAGE_EDITED\" | \"MESSAGE_DELETED\" | \"MEMBER_JOINED\" | \"MEMBER_LEFT\" | \"MEMBER_BANNED\" | \"SCHEDULE\" | \"MANUAL\""
      },
      {
        "name": "TriggerTypeAlias",
        "kind": "type",
        "type": "\"message_received\" | \"message_sent\" | \"message_edited\" | \"message_deleted\" | \"member_joined\" | \"member_left\" | \"member_banned\" | \"schedule\" | \"manual\""
      },
      {
        "name": "UserSnapshot",
        "kind": "interface",
        "members": [
          {
            "name": "bot",
            "kind": "property",
            "type": "boolean",
            "optional": false
          },
          {
            "name": "displayName",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "fake",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "firstName",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "id",
            "kind": "property",
            "type": "number",
            "optional": false
          },
          {
            "name": "lastName",
            "kind": "property",
            "type": "string",
            "optional": true
          },
          {
            "name": "lastSeenEpochSec",
            "kind": "property",
            "type": "number",
            "optional": true
          },
          {
            "name": "mutualContact",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "online",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "premium",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "scam",
            "kind": "property",
            "type": "boolean",
            "optional": true
          },
          {
            "name": "username",
            "kind": "property",
            "type": "string",
            "optional": false
          },
          {
            "name": "verified",
            "kind": "property",
            "type": "boolean",
            "optional": true
          }
        ]
      },
      {
        "name": "WallpaperSpec",
        "kind": "type",
        "type": "{ readonly type: \"asset\"; readonly path: string; readonly blur?: number; readonly dim?: number; } | { readonly type: \"gradient\"; readonly colors: readonly string[]; readonly rotation: number; readonly blur?: number; readonly dim?: number; } | { readonly type: \"solid\"; readonly color: string; readonly blur?: number; readonly dim?: number; }"
      },
      {
        "name": "base64ToBytes",
        "kind": "function",
        "signature": "export declare function base64ToBytes(value: string): Uint8Array;"
      },
      {
        "name": "bytesToBase64",
        "kind": "function",
        "signature": "export declare function bytesToBase64(value: Uint8Array): string;"
      },
      {
        "name": "mediaSource",
        "kind": "const"
      }
    ],
    "wallpapers": [
      {
        "name": "WALLPAPER_DEFAULT_BLUR",
        "kind": "const"
      },
      {
        "name": "WALLPAPER_MAX_BLUR",
        "kind": "const"
      },
      {
        "name": "WALLPAPER_MIN_BLUR",
        "kind": "const"
      },
      {
        "name": "Wallpapers",
        "kind": "interface",
        "members": [
          {
            "name": "applyFromUri",
            "kind": "method",
            "signature": "applyFromUri(contentUri: string, blur?: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "blur",
            "kind": "method",
            "signature": "blur(): Promise<number>;",
            "optional": false
          },
          {
            "name": "clear",
            "kind": "method",
            "signature": "clear(): Promise<void>;",
            "optional": false
          },
          {
            "name": "hasStoredWallpaper",
            "kind": "method",
            "signature": "hasStoredWallpaper(): Promise<boolean>;",
            "optional": false
          },
          {
            "name": "restore",
            "kind": "method",
            "signature": "restore(blur?: number): Promise<void>;",
            "optional": false
          },
          {
            "name": "setBlur",
            "kind": "method",
            "signature": "setBlur(blur: number): Promise<void>;",
            "optional": false
          }
        ]
      }
    ]
  },
  "limits": {
    "bundleBytes": 8388608,
    "canvasOps": 10000,
    "stringLength": 10000,
    "uiDepth": 64,
    "uiNodes": 10000
  }
};
