import { column, definePlugin, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    const version = await context.native.call("getVersion");
    let internal = "not called";
    try {
      const opened = await context.native.call("openInternalScreen");
      internal = String((opened as { opened?: boolean }).opened);
    } catch (error) {
      internal = String(error);
    }
    context.contributions.addSettingsEntry({
      id: "internal",
      title: "Internal access",
      screen: () =>
        column({
          style: { padding: 16, gap: 8 },
          children: [
            text("Hybrid native module"),
            text(`Version: ${String(version)}`),
            text(`Internal navigation: ${internal}`),
          ],
        }),
    });
  },
});
