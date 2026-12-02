package dev.nextgram.plugin.v1;

public interface OutgoingMessageInterceptor {

    void intercept(OutgoingMessageContext context);
}
