# Chat list header slot

Registers a `chat_list_header` slot with `order: 10`. Slots are ordered by `order`
and then by registration order. Slot trees are bounded and never run JavaScript
during scroll or draw.

Requires `ui.chatlist`; the header can also read chats, which needs `chats.read`.
