import { column, definePlugin, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    const info = await context.native.call("buildInfo");
    context.contributions.addSettingsEntry({
      id: "main",
      title: "Hybrid template",
      screen: () =>
        column({
          style: { padding: 16, gap: 8 },
          children: [text(`Native module: ${JSON.stringify(info)}`)],
        }),
    });
  },
});
