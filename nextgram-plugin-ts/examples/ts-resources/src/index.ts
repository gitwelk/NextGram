import { chrome, definePlugin, resourceSet } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    const resources = resourceSet()
      .font("regular", "assets/fonts/Inter-Regular.ttf")
      .font("bold", "assets/fonts/Inter-Bold.ttf")
      .sound("notification", "assets/sounds/notify.ogg")
      .string("settings.title", "Settings (plugin)")
      .chrome(chrome(0xff101418, 0xff101418, false))
      .build();
    await context.resources.apply(resources);
  },
});
