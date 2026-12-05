# Plugin manager

The plugin manager is kernel-owned UI under `dev.nextgram.plugin.ui`. Plugins cannot
render into it, receive events from it or read its state. See
[security.md](security.md) §7.

## 1. Main screen

`NextGramPluginsActivity` shows:

- installed plugins with kind, version, enabled state, crash count and a pending-restart
  marker when a live load was skipped;
- the active appearance provider and a kernel reset action;
- every replaced screen and the plugin that owns it; tapping a row opens that plugin;
- update checks, repository entry point and install-from-file;
- four global switches: **External plugins**, **Allow automation**, **Allow internal API
  access** and **Allow screen replacement plugins**;
- the security summary, safe-mode switch and its explanation.

The global switches are the same preferences used by `NextGramPluginsSecurityActivity`.
Disabling external code unloads every external plugin immediately; enabling it applies at
the next start. Automation and internal access are checked on every call, so a change is
effective for the next plugin action. Toggling screen overrides calls
`PluginScreenRuntime.setOverridesEnabled`, which refreshes availability and notifies the
screen seams; providers stay registered and return when the switch is re-enabled.

Safe mode stays on the main screen. It disables external loading after a boot crash loop,
unloads external plugins, restores the previous appearance and removes screen and slot
providers.

## 2. Plugin details

`NextGramPluginDetailsActivity` is the per-plugin view.

| Section | Contents |
| --- | --- |
| Status | Enabled, load time, errors, automation state and switch, internal-access switch, resource provider state, pending restart |
| About | Description, size, install date, kind, license |
| Active providers | Appearance provider, replaced screens, provider reset actions |
| Security | Signing key fingerprint, signer subject, trusted-code warning |
| Permissions | Granted count and a switch per requested permission; revocation is applied immediately |
| Contributions | Settings screens, message actions and chat actions |
| Native methods | Every manifest `nativeMethods` entry for a hybrid package |
| Recent activity | Newest 20 audit entries |
| Developer | Debug builds with developer mode only: bridge trace, tracing toggle, clear and reload |
| Advanced | Logs, keep-data and uninstall |

### Audit view

`PluginAuditPresentation` bounds the list to the newest 20 entries. A row exposes only the
action token, account index, time and result token. `PluginAuditLog` already stores no
message text, names, phone numbers or secret-chat fields; the presentation layer also
rejects any free-form token that contains spaces, punctuation outside `._:-`, or a
phone-like digit run. Such a token is replaced with `event` or `done`, so a future caller
cannot leak text through this UI by mistake.

The host keeps at most 100 entries per plugin. The details view never shows dialog IDs,
target IDs or message IDs even though the audit log records them for host diagnostics.

### Native methods

Hybrid packages declare their exported native methods in the manifest. The details view
lists them so the user can compare the declared surface with the package description. A
plain code or script package shows **No native methods.**

### Developer section

The section is present only in debug builds with developer mode on. It lists the newest 20
`BridgeTrace` entries for the plugin (method, time, duration, byte counts, outcome and
error code), a bridge-tracing toggle, a clear action and **Reload plugin**. Reload re-runs
`onUnload`/`onLoad` from the installed payload without restarting the process; it reports
unknown, disabled, built-in, safe-mode, revoked and load-failure results in a toast. Trace
rows contain no message text or storage values. See
[developer-tools.md](developer-tools.md) §4–§6.

## 3. Security screen

`NextGramPluginsSecurityActivity` contains the same four global switches plus the resource
reset action, screen-override description, developer mode (debug builds only) and the
trusted-code notice.

## 4. Consent gate

Install and update share the consent gate described in
[security.md](security.md) §9.1 and implemented by `PluginConsentPolicy`:

- low-risk permissions are pre-selected;
- critical permissions and `ui.screens` / `ui.overlay` start off;
- the install button stays disabled until a separate critical-permission acknowledgement
  is ticked and every requested permission is granted;
- tapping the button shows the final confirmation dialog;
- an update asks again only for critical permissions that are new or were previously
  ungranted.

The quick install sheet hands such packages to `NextGramPluginInstallActivity`; a package
with only already-granted permissions can still install from the sheet.
