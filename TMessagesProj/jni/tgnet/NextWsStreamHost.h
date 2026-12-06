/*
 * This is the source code of tgnet library v. 1.1
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 */

#ifndef NEXTWSSTREAMHOST_H
#define NEXTWSSTREAMHOST_H

#include <cstdint>
#include "mtproto_engine/mtproto_engine.h"

// Byte streams the engine opens for Telegram Web's endpoints (the "next-ws" route): a browser-like TLS client under
// MTProto, so a network that lets only browsers through still carries the session. Stands in for the WEB proxy
// carrier, which this host does not carry.

class NextWsStreamHost {

public:
    static const MTStreamHost *callbacks();
    static bool enabled();
    static void setEnabled(bool value);

private:
    static void onOpen(void *context, uint64_t stream, const MTStreamTarget *target);
    static void onWrite(void *context, uint64_t stream, MTBytes bytes);
    static void onClose(void *context, uint64_t stream);
    static void onResume(void *context, uint64_t stream);
};

#endif
