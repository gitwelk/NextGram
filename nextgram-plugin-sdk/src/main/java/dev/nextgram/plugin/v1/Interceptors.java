package dev.nextgram.plugin.v1;

public interface Interceptors {

    Registration addOutgoingMessageInterceptor(OutgoingMessageInterceptor interceptor);

    Registration addNotificationInterceptor(NotificationInterceptor interceptor);
}
