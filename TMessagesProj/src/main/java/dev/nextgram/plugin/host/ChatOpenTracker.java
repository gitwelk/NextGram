package dev.nextgram.plugin.host;

public final class ChatOpenTracker {

    private boolean open;

    public synchronized boolean markOpened() {
        if (open) {
            return false;
        }
        open = true;
        return true;
    }

    public synchronized boolean markClosed() {
        if (!open) {
            return false;
        }
        open = false;
        return true;
    }
}
