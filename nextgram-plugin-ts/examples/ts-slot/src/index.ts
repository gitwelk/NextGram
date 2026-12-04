import {
  badge,
  column,
  definePlugin,
  row,
  text,
  type SlotKey,
} from "@nextgram/plugin";

const ENABLED_SLOTS: readonly SlotKey[] = [
  "chat_list_header",
  "chat_list_footer",
  "settings_header",
  "settings_footer",
  "chat_header",
  "chat_composer",
  "profile_header",
  "main_navigation_start",
  "main_navigation_end",
];

const LABELS: Record<SlotKey, string> = {
  chat_list_header: "Chat list header",
  chat_list_footer: "Chat list footer",
  settings_header: "Settings header",
  settings_footer: "Settings footer",
  chat_header: "Chat header",
  chat_composer: "Chat composer",
  profile_header: "Profile header",
  main_navigation_start: "Navigation start",
  main_navigation_end: "Navigation end",
  message_bubble_header: "Message bubble header",
  message_bubble_footer: "Message bubble footer",
  chat_list_item_badge: "Chat list item badge",
  notification_footer: "Notification footer",
};

const COMPACT_SLOTS = new Set<SlotKey>([
  "chat_header",
  "chat_composer",
  "main_navigation_start",
  "main_navigation_end",
]);

export default definePlugin({
  onLoad(context) {
    for (const slot of ENABLED_SLOTS) {
      context.screens.addSlot(slot, {
        id: `qa-${slot}`,
        order: 10,
        height: "wrap",
        create: () =>
          COMPACT_SLOTS.has(slot)
            ? row({
                style: {
                  padding: 6,
                  gap: 6,
                  background: "appearance.surface",
                  align: "center",
                },
                children: [
                  badge("QA"),
                  text(LABELS[slot], { style: { fontSize: 12 } }),
                ],
              })
            : column({
                style: {
                  padding: 10,
                  gap: 2,
                  background: "appearance.surface",
                },
                children: [
                  row({
                    style: { gap: 8, align: "center" },
                    children: [
                      badge("QA"),
                      text(LABELS[slot], { style: { fontWeight: "bold" } }),
                    ],
                  }),
                  text(slot, { style: { fontSize: 12 } }),
                ],
              }),
      });
    }
  },
});
