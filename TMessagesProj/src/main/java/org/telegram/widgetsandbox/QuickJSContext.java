package org.telegram.widgetsandbox;

import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class QuickJSContext implements AutoCloseable {

    public static final long DEFAULT_MAX_STACK = 384L << 10;
    public static final long JS_STACK_LIMIT = 6L << 20;

    public interface HostFunction {
        HostReturn invoke(String[] arguments);
    }

    public static final class Result {

        private final String string;
        private final Double number;

        private Result(String string, Double number) {
            this.string = string;
            this.number = number;
        }

        public static Result undefined() {
            return new Result(null, null);
        }

        public static Result string(String value) {
            return new Result(value, null);
        }

        public static Result number(double value) {
            return new Result(null, value);
        }

        public String string() {
            return string;
        }

        public Double number() {
            return number;
        }
    }

    static {
        System.loadLibrary("ngpquickjs");
    }

    private final List<HostFunction> functions = new ArrayList<>();
    private long handle;

    public QuickJSContext(long memoryLimitBytes) {
        this(memoryLimitBytes, DEFAULT_MAX_STACK);
    }

    public QuickJSContext(long memoryLimitBytes, long maxStackBytes) {
        handle = nativeCreate(memoryLimitBytes, maxStackBytes);
        if (handle == 0L) {
            throw new IllegalStateException("QuickJS runtime allocation failed");
        }
    }

    public void setDeadlineNanos(long nanos) {
        nativeSetDeadline(handle, nanos);
    }

    public void setCpuDeadlineNanos(long nanos) {
        nativeSetCpuDeadline(handle, nanos);
    }

    public long threadCpuNanos() {
        return nativeThreadCpuNanos();
    }

    public boolean interrupted() {
        return nativeInterrupted(handle);
    }

    public void resetInterrupted() {
        nativeResetInterrupted(handle);
    }

    public long memoryUsed() {
        return nativeMemoryUsed(handle);
    }

    public void registerFunction(String name, HostFunction function) {
        functions.add(function);
        nativeRegisterFunction(handle, name, functions.size() - 1);
    }

    @SuppressWarnings("unused")
    private Object dispatch(int magic, byte[][] arguments) {
        try {
            String[] values = new String[arguments.length];
            for (int index = 0; index < arguments.length; index++) {
                values[index] = new String(arguments[index], StandardCharsets.UTF_8);
            }
            HostReturn result = functions.get(magic).invoke(values);
            if (result instanceof HostReturn.Str) {
                return ((HostReturn.Str) result).value.getBytes(StandardCharsets.UTF_8);
            }
            if (result instanceof HostReturn.Num) {
                return ((HostReturn.Num) result).value;
            }
            if (result instanceof HostReturn.Null || result instanceof HostReturn.ArrayBuffer) {
                return result;
            }
            return null;
        } catch (Throwable error) {
            Log.e("ngpquickjs", "Host function failed", error);
            return null;
        }
    }

    @SuppressWarnings("unused")
    private void raise(byte[] description) {
        throw new QuickJSException(new String(description, StandardCharsets.UTF_8));
    }

    public Result evaluate(String code, String filename) {
        return result(nativeEval(handle, code.getBytes(StandardCharsets.UTF_8), filename, false));
    }

    public Result call(String name, List<String> arguments) {
        byte[][] values = new byte[arguments.size()][];
        for (int index = 0; index < arguments.size(); index++) {
            values[index] = arguments.get(index).getBytes(StandardCharsets.UTF_8);
        }
        return result(nativeCall(handle, name, values));
    }

    public void executePendingJobs() {
        for (int index = 0; index < 100; index++) {
            if (nativeExecutePendingJob(handle) == 0) {
                return;
            }
        }
    }

    private static Result result(Object raw) {
        if (raw instanceof byte[]) {
            return Result.string(new String((byte[]) raw, StandardCharsets.UTF_8));
        }
        if (raw instanceof Double) {
            return Result.number((Double) raw);
        }
        return Result.undefined();
    }

    @Override
    public void close() {
        if (handle != 0L) {
            nativeDestroy(handle);
            handle = 0L;
        }
    }

    private native long nativeCreate(long memoryLimit, long maxStack);

    private native void nativeDestroy(long handle);

    private native void nativeRegisterFunction(long handle, String name, int magic);

    private native Object nativeEval(long handle, byte[] code, String filename, boolean asModule);

    private native Object nativeCall(long handle, String name, byte[][] arguments);

    private native int nativeExecutePendingJob(long handle);

    private native long nativeMemoryUsed(long handle);

    private native void nativeSetDeadline(long handle, long nanos);

    private native void nativeSetCpuDeadline(long handle, long nanos);

    private native long nativeThreadCpuNanos();

    private native boolean nativeInterrupted(long handle);

    private native void nativeResetInterrupted(long handle);
}
