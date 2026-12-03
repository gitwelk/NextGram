package dev.nextgram.plugin.host;

final class LifecycleGate {

    private boolean started;

    synchronized boolean enterStarted() {
        if (started) {
            return false;
        }
        started = true;
        return true;
    }

    synchronized boolean enterStopped() {
        if (!started) {
            return false;
        }
        started = false;
        return true;
    }

    synchronized boolean isStarted() {
        return started;
    }
}
