import {
  button,
  column,
  definePlugin,
  divider,
  text,
  type SettingsScreen,
  type WebSocketConnection,
} from "@nextgram/plugin";

const FILE_PATH = "integrations/demo.txt";
const ECHO_URL = "wss://ws.postman-echo.com/raw";

export default definePlugin({
  onLoad(context) {
    let status = "Ready";
    let socket: WebSocketConnection | null = null;

    const writeStatus = (value: string): void => {
      status = value;
      context.ui.invalidate();
    };

    const encode = (value: string): Uint8Array => {
      const result = new Uint8Array(value.length);
      for (let index = 0; index < value.length; index++) {
        result[index] = value.charCodeAt(index) & 0xff;
      }
      return result;
    };

    const decode = (value: Uint8Array): string => {
      let result = "";
      for (let index = 0; index < value.length; index++) {
        result += String.fromCharCode(value[index] ?? 0);
      }
      return result;
    };

    const screen: SettingsScreen = () =>
      column({
        style: { padding: 16, gap: 8, background: "appearance.surface" },
        children: [
          text("Integrations demo", { style: { fontSize: 20, fontWeight: "bold" } }),
          text(status),
          divider(),
          button("File round-trip", { onPress: "files" }),
          button("Clipboard write and read", { onPress: "clipboard" }),
          button("WebSocket echo", { onPress: "echo" }),
          button("Location", { onPress: "location" }),
          button("Contacts page", { onPress: "contacts" }),
        ],
      });

    screen.onAction = async (action) => {
      try {
        switch (action) {
          case "files": {
            if (!context.permissions.isGranted("files.write")) {
              writeStatus("files.write is not granted");
              break;
            }
            await context.files.mkdir("integrations");
            const payload = encode(`written at ${Date.now()}`);
            await context.files.write(FILE_PATH, payload);
            const stat = await context.files.stat(FILE_PATH);
            const read = await context.files.read(FILE_PATH);
            const usage = await context.files.usage();
            const entries = await context.files.list("integrations", { limit: 10 });
            writeStatus(
              `file ${stat.size} B, read ${decode(read)}, ` +
                `entries ${entries.length}, used ${usage.usedBytes}/${usage.quotaBytes}`,
            );
            break;
          }
          case "clipboard": {
            if (!context.permissions.isGranted("clipboard.write")) {
              writeStatus("clipboard.write is not granted");
              break;
            }
            await context.clipboard.write("NextGram plugin clipboard demo");
            if (!context.permissions.isGranted("clipboard.read")) {
              writeStatus("clipboard written; clipboard.read is not granted");
              break;
            }
            const value = await context.clipboard.read();
            writeStatus(`clipboard: ${value}`);
            break;
          }
          case "echo": {
            if (!context.permissions.isGranted("network")) {
              writeStatus("network is not granted");
              break;
            }
            if (socket !== null) {
              await socket.close(1000, "Replaced");
            }
            socket = await context.webSockets.connect({
              url: ECHO_URL,
              listener: {
                onText: (_connection, message) => writeStatus(`echo: ${message}`),
                onClosed: (_connection, code) => writeStatus(`socket closed ${code}`),
                onFailure: (_connection, code, message) =>
                  writeStatus(`socket failed ${code}: ${message}`),
              },
            });
            await socket.sendText(`ping ${Date.now()}`);
            writeStatus("echo sent");
            break;
          }
          case "location": {
            if (!context.permissions.isGranted("location")) {
              writeStatus("location is not granted");
              break;
            }
            const fix = await context.location.lastKnown();
            writeStatus(
              `location ${fix.latitude.toFixed(4)},${fix.longitude.toFixed(4)} ` +
                `±${Math.round(fix.accuracyMeters)} m via ${fix.provider}`,
            );
            break;
          }
          case "contacts": {
            if (!context.permissions.isGranted("contacts.read")) {
              writeStatus("contacts.read is not granted");
              break;
            }
            const page = await context.contacts.list({ offset: 0, limit: 5 });
            writeStatus(`contacts: ${page.contacts.length}, more ${page.hasMore}`);
            break;
          }
          default:
            writeStatus(`unknown action ${action}`);
        }
      } catch (error) {
        writeStatus(`Error: ${String(error)}`);
        context.logger.warn(`Integrations demo failed: ${String(error)}`);
      }
    };

    context.contributions.addSettingsEntry({
      id: "integrations",
      title: "Integrations demo",
      subtitle: "Files, clipboard, WebSocket, location and contacts",
      screen,
      onAction: screen.onAction,
    });
  },
});
