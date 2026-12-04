import { inflateRawSync } from "node:zlib";

export interface ZipInputEntry {
  readonly name: string;
  readonly data: Uint8Array;
}

export interface ZipArchiveEntry {
  readonly name: string;
  readonly data: Buffer;
  readonly size: number;
  readonly compressedSize: number;
  readonly method: number;
  readonly crc32: number;
  readonly directory: boolean;
}

export interface ZipArchive {
  readonly names: readonly string[];
  readonly entries: ReadonlyMap<string, ZipArchiveEntry>;
  readonly uncompressedSize: number;
  has(name: string): boolean;
  get(name: string): ZipArchiveEntry | undefined;
}

const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let index = 0; index < 256; index += 1) {
    let value = index;
    for (let bit = 0; bit < 8; bit += 1) {
      value = (value & 1) === 1 ? 0xedb88320 ^ (value >>> 1) : value >>> 1;
    }
    table[index] = value >>> 0;
  }
  return table;
})();

export function crc32(data: Uint8Array): number {
  let value = 0xffffffff;
  for (const byte of data) {
    value = CRC_TABLE[(value ^ byte) & 0xff]! ^ (value >>> 8);
  }
  return (value ^ 0xffffffff) >>> 0;
}

function normalizeName(name: string): string {
  if (name.length === 0 || name.length > 512) {
    throw new Error(`Invalid ZIP entry name: ${name}`);
  }
  if (name.startsWith("/") || name.includes("\\") || name.includes("//")) {
    throw new Error(`Unsafe ZIP entry path: ${name}`);
  }
  if (name !== name.normalize("NFC")) {
    throw new Error(`ZIP entry path is not NFC-normalized: ${name}`);
  }
  const segments = name.split("/");
  for (const segment of segments) {
    if (segment.length === 0 || segment === "." || segment === "..") {
      throw new Error(`Unsafe ZIP entry path: ${name}`);
    }
    for (const character of segment) {
      const code = character.codePointAt(0) ?? 0;
      if (code < 0x20 || code === 0x7f) {
        throw new Error(`Control character in ZIP entry name: ${name}`);
      }
    }
  }
  return name;
}

export function writeZip(entries: readonly ZipInputEntry[]): Buffer {
  const sorted = [...entries].sort((left, right) => (left.name < right.name ? -1 : 1));
  const seen = new Set<string>();
  const normalized: ZipInputEntry[] = sorted.map((entry) => {
    const name = normalizeName(entry.name);
    if (seen.has(name.toLowerCase())) {
      throw new Error(`Duplicate ZIP entry: ${name}`);
    }
    seen.add(name.toLowerCase());
    return { name, data: entry.data };
  });

  const localParts: Buffer[] = [];
  const centralParts: Buffer[] = [];
  let offset = 0;

  for (const entry of normalized) {
    const nameBytes = Buffer.from(entry.name, "utf8");
    const data = Buffer.from(entry.data);
    const checksum = crc32(data);

    const local = Buffer.alloc(30);
    local.writeUInt32LE(0x04034b50, 0);
    local.writeUInt16LE(20, 4);
    local.writeUInt16LE(0x0800, 6);
    local.writeUInt16LE(0, 8);
    local.writeUInt16LE(0, 10);
    local.writeUInt16LE(0x0021, 12);
    local.writeUInt32LE(checksum, 14);
    local.writeUInt32LE(data.length, 18);
    local.writeUInt32LE(data.length, 22);
    local.writeUInt16LE(nameBytes.length, 26);
    local.writeUInt16LE(0, 28);

    localParts.push(local, nameBytes, data);

    const central = Buffer.alloc(46);
    central.writeUInt32LE(0x02014b50, 0);
    central.writeUInt16LE(20, 4);
    central.writeUInt16LE(20, 6);
    central.writeUInt16LE(0x0800, 8);
    central.writeUInt16LE(0, 10);
    central.writeUInt16LE(0, 12);
    central.writeUInt16LE(0x0021, 14);
    central.writeUInt32LE(checksum, 16);
    central.writeUInt32LE(data.length, 20);
    central.writeUInt32LE(data.length, 24);
    central.writeUInt16LE(nameBytes.length, 28);
    central.writeUInt16LE(0, 30);
    central.writeUInt16LE(0, 32);
    central.writeUInt16LE(0, 34);
    central.writeUInt16LE(0, 36);
    central.writeUInt32LE(0, 38);
    central.writeUInt32LE(offset, 42);
    centralParts.push(central, nameBytes);

    offset += local.length + nameBytes.length + data.length;
    if (offset > 0xffffffff) {
      throw new Error("ZIP64 output is not supported");
    }
  }

  const centralSize = centralParts.reduce((total, part) => total + part.length, 0);
  if (normalized.length > 0xffff) {
    throw new Error("Too many ZIP entries");
  }
  if (centralSize > 0xffffffff) {
    throw new Error("ZIP64 output is not supported");
  }

  const end = Buffer.alloc(22);
  end.writeUInt32LE(0x06054b50, 0);
  end.writeUInt16LE(0, 4);
  end.writeUInt16LE(0, 6);
  end.writeUInt16LE(normalized.length, 8);
  end.writeUInt16LE(normalized.length, 10);
  end.writeUInt32LE(centralSize, 12);
  end.writeUInt32LE(offset, 16);
  end.writeUInt16LE(0, 20);

  return Buffer.concat([...localParts, ...centralParts, end]);
}

function findEndOfCentralDirectory(buffer: Buffer): number {
  const minimum = Math.max(0, buffer.length - 22 - 0xffff);
  for (let offset = buffer.length - 22; offset >= minimum; offset -= 1) {
    if (buffer.readUInt32LE(offset) === 0x06054b50) {
      return offset;
    }
  }
  throw new Error("Not a ZIP archive: end of central directory is missing");
}

export function readZip(buffer: Buffer): ZipArchive {
  if (buffer.length < 22) {
    throw new Error("Not a ZIP archive: file is too small");
  }
  const endOffset = findEndOfCentralDirectory(buffer);
  const entryCount = buffer.readUInt16LE(endOffset + 10);
  const centralOffset = buffer.readUInt32LE(endOffset + 16);
  if (centralOffset >= buffer.length) {
    throw new Error("Malformed ZIP archive: central directory offset is invalid");
  }

  const entries = new Map<string, ZipArchiveEntry>();
  const names: string[] = [];
  let position = centralOffset;
  let uncompressedSize = 0;

  for (let index = 0; index < entryCount; index += 1) {
    if (position + 46 > buffer.length || buffer.readUInt32LE(position) !== 0x02014b50) {
      throw new Error("Malformed ZIP archive: invalid central directory entry");
    }
    const flags = buffer.readUInt16LE(position + 8);
    const method = buffer.readUInt16LE(position + 10);
    const checksum = buffer.readUInt32LE(position + 16);
    const compressedSize = buffer.readUInt32LE(position + 20);
    const size = buffer.readUInt32LE(position + 24);
    const nameLength = buffer.readUInt16LE(position + 28);
    const extraLength = buffer.readUInt16LE(position + 30);
    const commentLength = buffer.readUInt16LE(position + 32);
    const localOffset = buffer.readUInt32LE(position + 42);
    const nameStart = position + 46;
    const name = buffer.toString("utf8", nameStart, nameStart + nameLength);
    if (entries.has(name)) {
      throw new Error(`Duplicate ZIP entry: ${name}`);
    }
    if (localOffset + 30 > buffer.length || buffer.readUInt32LE(localOffset) !== 0x04034b50) {
      throw new Error(`Malformed ZIP archive: invalid local header for ${name}`);
    }
    const localNameLength = buffer.readUInt16LE(localOffset + 26);
    const localExtraLength = buffer.readUInt16LE(localOffset + 28);
    const dataStart = localOffset + 30 + localNameLength + localExtraLength;
    if (dataStart + compressedSize > buffer.length) {
      throw new Error(`Malformed ZIP archive: truncated data for ${name}`);
    }
    const compressed = buffer.subarray(dataStart, dataStart + compressedSize);
    let data: Buffer;
    if (method === 0) {
      data = Buffer.from(compressed);
    } else if (method === 8) {
      data = inflateRawSync(compressed);
    } else {
      throw new Error(`Unsupported ZIP compression method ${method} for ${name}`);
    }
    if (data.length !== size) {
      throw new Error(`ZIP entry size mismatch for ${name}`);
    }
    if (crc32(data) !== checksum) {
      throw new Error(`ZIP entry checksum mismatch for ${name}`);
    }
    if ((flags & 0x0800) === 0 && /[^\x00-\x7f]/.test(name)) {
      throw new Error(`ZIP entry name is not UTF-8 flagged: ${name}`);
    }
    const directory = name.endsWith("/");
    entries.set(name, {
      name,
      data,
      size,
      compressedSize,
      method,
      crc32: checksum,
      directory,
    });
    names.push(name);
    uncompressedSize += size;
    position = nameStart + nameLength + extraLength + commentLength;
  }

  return {
    names,
    entries,
    uncompressedSize,
    has(name: string): boolean {
      return entries.has(name);
    },
    get(name: string): ZipArchiveEntry | undefined {
      return entries.get(name);
    },
  };
}
