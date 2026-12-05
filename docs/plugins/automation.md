# Automation

Automation is a critical capability, off at install, and gated by the global
**Allow automation** switch. In this build the rule engine is implemented but only
manual execution is wired: `runRule` evaluates a rule, while automatic triggers and
schedules do not fire yet. Rules are kept in memory and do not survive a process death.

## 1. Permission and toggles

A package declares `messages.automation` and `minHost`. The user grants the permission,
then enables the per-plugin automation toggle. Both the global switch and the per-plugin
toggle must be on. `messages.automation` never substitutes for the permission of the
action being executed: sending still needs `messages.send`, deleting needs
`messages.modify`, reactions need `messages.react`, admin actions need `chats.admin`,
and notifications need `notifications.manage`.

The confirmation guard for destructive actions exists in the host, but no UI grants the
one-time confirmation and the manager cannot revoke it. As a result, an automation
`DELETE_FOR_ALL` action fails with `E_CONFIRMATION_REQUIRED`.

## 2. Rule shape

```java
AutomationRule rule = AutomationRule.builder()
        .id("welcome")
        .enabled(true)
        .trigger(RuleTrigger.builder()
                .type(TriggerType.MEMBER_JOINED)
                .dialogIds(new long[]{dialogId})
                .build())
        .filter(RuleFilter.builder()
                .dialogTypes(new DialogType[]{DialogType.GROUP})
                .build())
        .actions(Arrays.asList(RuleAction.builder()
                .type(ActionType.SEND_TEXT)
                .text("Welcome!")
                .build()))
        .limits(RuleLimits.builder()
                .maxRunsPerMinute(5)
                .stopOnError(false)
                .build())
        .build();
context.automation().addRule(rule);
```

| Part | Values |
| --- | --- |
| Trigger | `MESSAGE_RECEIVED`, `MESSAGE_SENT`, `MESSAGE_EDITED`, `MESSAGE_DELETED`, `MEMBER_JOINED`, `MEMBER_LEFT`, `MEMBER_BANNED`, `SCHEDULE`, `MANUAL` |
| Trigger scope | account ids, dialog ids |
| Filter | dialog types, sender ids, message kinds, outgoing flag, condition tree |
| Condition | `ALL`, `ANY`, `NOT`, `EQUALS`, `PREFIX`, `CONTAINS`, `WILDCARD` |
| Action | `SEND_TEXT`, `DELETE`, `DELETE_FOR_ALL`, `FORWARD`, `REACT`, `NOTIFY`, `CALL_HANDLER` |

All trigger values are accepted by the model. Only `MANUAL` is evaluated today through
`runRule`; the other trigger types are stored but no host event or scheduler dispatches
them.

There is no regex engine. `WILDCARD` supports `*` and `?`, a pattern length of 256 and a
bounded match budget, so catastrophic backtracking is impossible.

`SEND_MEDIA` is not implemented and fails with `E_UNSUPPORTED_ACTION`. `CALL_HANDLER`
is also unsupported: the host executor returns `E_UNSUPPORTED` because no script-side
handler bridge exists. Actions run serially per rule; a failure is logged and the next
action runs unless `stopOnError` is set.

## 3. Schedule rules

`SCHEDULE` is a valid trigger value, but this build has no scheduler wiring. Scheduled
rules never fire, and a run missed while the process was dead is not replayed. There is
no foreground service, wake lock or alarm path; WorkManager support is a separate
future task.

## 4. Safety

- Secret chats, protected surfaces and disabled accounts never match. A match is
  skipped and audited without message text.
- Global limits: 20 sends/min and 500 sends/day; 60 deletes/min and 2,000 deletes/day
  per plugin and account. A rule can lower a limit, never raise it.
- A flood-wait pauses the rule for the server-provided duration. The host never spins.
- `runRule` obeys the same gates: it fails with `E_AUTOMATION_DISABLED` when the global
  switch is off, `E_PERMISSION` when the per-plugin toggle is off, still applies rate
  limits and still skips secret chats.
- The manager shows rule count, rate-limit status, the last 100 audit entries and a
  kernel-owned automation switch.

## 5. Audit

An audit entry records the rule id, action count, error code, timestamp and result. The
current audit writer passes `-1` for account, `0` for dialog and target ids and an empty
message-id array, so those ids are not available in the audit view.

## 6. API

```java
Registration addRule(AutomationRule rule);
List<RuleStatus> rules();
void setRuleEnabled(String ruleId, boolean enabled);
void removeRule(String ruleId);
CompletableFuture<RuleRunResult> runRule(String ruleId);
```

Rules are stored per plugin in memory. They stay inert while disabled and are lost when
the process dies; there is no persistence or reload path yet.

## 7. Chat command routing

A command router is an event listener, not a rule action. The TypeScript SDK exports
`parseCommand`, `parseDuration`, `resolveCommandTarget`, `checkCommandRight`,
`CommandRateLimiter` and `sendCommandReply` from `@nextgram/plugin`. A plugin listens to
`message_received`, parses `.` or `/` commands, resolves the target from the reply,
an explicit numeric id, a `@username` through `chats.getMembers`, or the command sender,
checks `chats.permissions`, and calls `chatAdmin`.

The host remains authoritative:

- `chats.permissions` is advisory; `ChatAdmin` re-checks the account's current right
  before the upstream call and rejects with `E_PERMISSION`.
- `chatAdmin` still needs `chats.admin`; mention lookup needs `chats.members.read`.
- Replies sent with `Origin.EVENT` need `messages.automation`.
- Cooldowns and per-chat limits live in plugin storage and reset when the plugin data
  is cleared. They are best-effort and do not replace host rate limits.

Execution window: `message_received` is delivered only while the Telegram process is
alive. If Android kills the process, a command is not received and not replayed. This
release adds no foreground service, WorkManager job or other background guarantee for
commands. The application process must be running for `.mute 5d` and the other example
commands to execute.

See `nextgram-plugin-ts/examples/ts-admin-commands` for the complete example and the
required manifest permissions.
