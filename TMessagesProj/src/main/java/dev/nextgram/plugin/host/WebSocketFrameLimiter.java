package dev.nextgram.plugin.host;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

final class WebSocketFrameLimiter extends FilterInputStream {

    private static final int HANDSHAKE = 0;
    private static final int HEADER = 1;
    private static final int EXTENDED = 2;
    private static final int MASK = 3;
    private static final int PAYLOAD = 4;
    private static final int HANDSHAKE_DONE = 4;

    private final int maxPayloadBytes;
    private final byte[] header = new byte[2];
    private final byte[] extended = new byte[8];

    private int phase = HANDSHAKE;
    private int handshakeState;
    private int headerLength;
    private int extendedLength;
    private int extendedNeeded;
    private int maskRemaining;
    private long payloadRemaining;
    private long messageBytes;
    private int opcode;
    private boolean masked;

    WebSocketFrameLimiter(InputStream input, int maxPayloadBytes) {
        super(input);
        this.maxPayloadBytes = maxPayloadBytes;
    }

    @Override
    public int read() throws IOException {
        if (phase == PAYLOAD && payloadRemaining > 0) {
            int value = in.read();
            if (value < 0) {
                return -1;
            }
            payloadRemaining--;
            if (payloadRemaining == 0) {
                phase = HEADER;
            }
            return value;
        }
        int value = in.read();
        if (value < 0) {
            return -1;
        }
        process((byte) value);
        return value & 0xff;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        if (length == 0) {
            return 0;
        }
        if (phase == PAYLOAD && payloadRemaining > 0) {
            int chunk = (int) Math.min(length, payloadRemaining);
            int count = in.read(buffer, offset, chunk);
            if (count < 0) {
                return -1;
            }
            payloadRemaining -= count;
            if (payloadRemaining == 0) {
                phase = HEADER;
            }
            return count;
        }
        int first = read();
        if (first < 0) {
            return -1;
        }
        buffer[offset] = (byte) first;
        int count = 1;
        while (count < length) {
            if (phase == PAYLOAD && payloadRemaining > 0) {
                int chunk = (int) Math.min(length - count, payloadRemaining);
                int read = in.read(buffer, offset + count, chunk);
                if (read < 0) {
                    break;
                }
                count += read;
                payloadRemaining -= read;
                if (payloadRemaining == 0) {
                    phase = HEADER;
                }
            } else {
                int next = read();
                if (next < 0) {
                    break;
                }
                buffer[offset + count] = (byte) next;
                count++;
            }
        }
        return count;
    }

    private void process(byte value) throws IOException {
        if (phase == HANDSHAKE) {
            handshakeState = nextHandshakeState(handshakeState, value);
            if (handshakeState == HANDSHAKE_DONE) {
                phase = HEADER;
                handshakeState = 0;
            }
            return;
        }
        if (phase == HEADER) {
            header[headerLength++] = value;
            if (headerLength == 2) {
                headerLength = 0;
                opcode = header[0] & 0x0f;
                masked = (header[1] & 0x80) != 0;
                long length = header[1] & 0x7f;
                if (length == 126) {
                    phase = EXTENDED;
                    extendedLength = 0;
                    extendedNeeded = 2;
                } else if (length == 127) {
                    phase = EXTENDED;
                    extendedLength = 0;
                    extendedNeeded = 8;
                } else {
                    beginPayload(length);
                }
            }
            return;
        }
        if (phase == EXTENDED) {
            extended[extendedLength++] = value;
            if (extendedLength == extendedNeeded) {
                long length = 0;
                for (int index = 0; index < extendedNeeded; index++) {
                    length = (length << 8) | (extended[index] & 0xff);
                }
                if (length < 0) {
                    throw new WebSocketPayloadTooLargeException();
                }
                beginPayload(length);
            }
            return;
        }
        if (phase == MASK) {
            maskRemaining--;
            if (maskRemaining == 0) {
                startPayloadBody();
            }
        }
    }

    private void beginPayload(long length) throws IOException {
        if (length > maxPayloadBytes) {
            throw new WebSocketPayloadTooLargeException();
        }
        if (opcode == 0) {
            messageBytes += length;
        } else if (opcode == 1 || opcode == 2) {
            messageBytes = length;
        }
        if ((opcode == 0 || opcode == 1 || opcode == 2) && messageBytes > maxPayloadBytes) {
            throw new WebSocketPayloadTooLargeException();
        }
        payloadRemaining = length;
        if (masked) {
            phase = MASK;
            maskRemaining = 4;
        } else {
            startPayloadBody();
        }
    }

    private void startPayloadBody() {
        phase = PAYLOAD;
        if (payloadRemaining == 0) {
            phase = HEADER;
        }
    }

    private static int nextHandshakeState(int state, byte value) {
        if (value == '\r') {
            return state == 2 ? 3 : 1;
        }
        if (value == '\n') {
            if (state == 1) {
                return 2;
            }
            if (state == 3) {
                return HANDSHAKE_DONE;
            }
            return 0;
        }
        return 0;
    }
}
