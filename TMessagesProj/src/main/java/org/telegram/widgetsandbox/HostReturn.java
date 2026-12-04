package org.telegram.widgetsandbox;

public abstract class HostReturn {

    private HostReturn() {
    }

    public static final class Undefined extends HostReturn {

        public static final Undefined INSTANCE = new Undefined();

        private Undefined() {
        }
    }

    public static final class Null extends HostReturn {

        public static final Null INSTANCE = new Null();

        private Null() {
        }
    }

    public static final class Str extends HostReturn {

        public final String value;

        public Str(String value) {
            this.value = value;
        }
    }

    public static final class Num extends HostReturn {

        public final double value;

        public Num(double value) {
            this.value = value;
        }
    }

    public static final class ArrayBuffer extends HostReturn {

        public final byte[] bytes;

        public ArrayBuffer(byte[] bytes) {
            this.bytes = bytes;
        }
    }
}
