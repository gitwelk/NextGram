export const MAX_UI_NODES = 10_000;
export const MAX_UI_DEPTH = 64;
export const MAX_STRING_LENGTH = 10_000;
export const MAX_CANVAS_OPS = 10_000;
export const MAX_UI_SERIALIZED_BYTES = 2 * 1024 * 1024;
export const MAX_CANVAS_SERIALIZED_BYTES = 4 * 1024 * 1024;
export const MAX_BUNDLE_BYTES = 8 * 1024 * 1024;
export const MAX_REQUEST_BYTES = 1024 * 1024;
export const MAX_RESPONSE_BYTES = 4 * 1024 * 1024;

export const LIMITS = {
  uiNodes: MAX_UI_NODES,
  uiDepth: MAX_UI_DEPTH,
  stringLength: MAX_STRING_LENGTH,
  canvasOps: MAX_CANVAS_OPS,
  uiSerializedBytes: MAX_UI_SERIALIZED_BYTES,
  canvasSerializedBytes: MAX_CANVAS_SERIALIZED_BYTES,
  bundleBytes: MAX_BUNDLE_BYTES,
  requestBytes: MAX_REQUEST_BYTES,
  responseBytes: MAX_RESPONSE_BYTES,
} as const;

export function utf8ByteLength(value: string): number {
  let bytes = 0;
  for (let index = 0; index < value.length; index += 1) {
    const code = value.charCodeAt(index);
    if (code < 0x80) {
      bytes += 1;
    } else if (code < 0x800) {
      bytes += 2;
    } else if (code >= 0xd800 && code <= 0xdbff && index + 1 < value.length) {
      const next = value.charCodeAt(index + 1);
      if (next >= 0xdc00 && next <= 0xdfff) {
        bytes += 4;
        index += 1;
      } else {
        bytes += 3;
      }
    } else {
      bytes += 3;
    }
  }
  return bytes;
}
