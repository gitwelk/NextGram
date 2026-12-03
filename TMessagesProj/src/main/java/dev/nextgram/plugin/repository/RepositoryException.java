package dev.nextgram.plugin.repository;

public final class RepositoryException extends Exception {

    public static final String E_FORMAT = "E_FORMAT";
    public static final String E_NOT_CONFIGURED = "E_NOT_CONFIGURED";
    public static final String E_SIGNATURE = "E_SIGNATURE";
    public static final String E_NETWORK = "E_NETWORK";
    public static final String E_TOO_LARGE = "E_TOO_LARGE";
    public static final String E_SIZE = "E_SIZE";
    public static final String E_CHECKSUM = "E_CHECKSUM";
    public static final String E_IO = "E_IO";

    private final String code;

    public RepositoryException(String code, String message) {
        super(message);
        this.code = code;
    }

    public RepositoryException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
