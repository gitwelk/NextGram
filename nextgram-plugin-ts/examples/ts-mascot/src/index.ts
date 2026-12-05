import { column, definePlugin, text } from "@nextgram/plugin";

type Mood = "idle" | "happy" | "sleepy";

interface MascotHandle {
  update(): void;
}

const moodFace: Readonly<Record<Mood, string>> = {
  idle: "🐱",
  happy: "😸",
  sleepy: "😴",
};

const moodLabel: Readonly<Record<Mood, string>> = {
  idle: "meow",
  happy: "purr",
  sleepy: "zzz",
};

export default definePlugin({
  onLoad(context) {
    let mood: Mood = "idle";
    let pets = 0;
    let handle: MascotHandle | null = null;

    context.storage.get<number>("pets").then((stored) => {
      if (typeof stored === "number" && stored > 0) {
        pets = stored;
        handle?.update();
      }
    });

    handle = context.overlays.show({
      id: "mascot",
      width: 96,
      height: 96,
      margin: 20,
      anchor: "bottom_end",
      draggable: true,
      create: () =>
        column({
          key: "mascot-body",
          style: {
            width: "match",
            height: "match",
            align: "center",
            justify: "center",
            gap: 2,
            radius: 48,
            background: "#FFAB91",
            border: { width: 2, color: "#FFFFFFFF", radius: 48 },
          },
          a11y: {
            role: "button",
            label: `Mascot, ${mood}, petted ${pets} times`,
          },
          children: [
            text(moodFace[mood], {
              style: {
                fontSize: 32,
                textAlign: "center",
                color: "#FF202124",
              },
            }),
            text(moodLabel[mood], {
              style: {
                fontSize: 10,
                fontWeight: "bold",
                textAlign: "center",
                color: "#FF202124",
              },
            }),
          ],
        }),
      onGesture: (gesture) => {
        if (gesture === "tap") {
          pets += 1;
          mood = "happy";
          void context.storage.set("pets", pets);
          handle?.update();
        } else if (gesture === "long_press") {
          mood = mood === "sleepy" ? "idle" : "sleepy";
          handle?.update();
        }
      },
    });

    context.logger.info("Mascot overlay is ready");
  },
});
