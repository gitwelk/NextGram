# Chat admin example

Shows a declarative `chat_edit` screen backed by `ChatAdmin` and a disabled
`member_joined` automation rule. Admin actions re-check both the plugin grant and
the signed-in account's chat rights on the host.

Every admin action also needs the user to grant `chats.admin` and confirm the
destructive-action group once.
