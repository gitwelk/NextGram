package dev.nextgram.plugin.v1;

@FunctionalInterface
public interface NativeMethod {

    Object invoke(Object arguments) throws Exception;
}
