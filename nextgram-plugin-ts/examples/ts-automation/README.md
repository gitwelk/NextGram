# Welcome automation

Adds a disabled `member_joined` rule. Automation stays inert until the user grants
`messages.automation`, enables the per-plugin automation switch and turns on the
global automation switch.

The rule only sends text; it still requires `messages.send` in addition to
`messages.automation`.
