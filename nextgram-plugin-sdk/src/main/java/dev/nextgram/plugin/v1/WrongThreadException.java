package dev.nextgram.plugin.v1;

public final class WrongThreadException extends RuntimeException {

    public WrongThreadException(String message) {
        super(message);
    }
}
