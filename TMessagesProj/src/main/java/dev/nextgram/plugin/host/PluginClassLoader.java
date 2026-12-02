package dev.nextgram.plugin.host;

import dalvik.system.DexClassLoader;

public final class PluginClassLoader extends DexClassLoader {

    private static final String[] PARENT_FIRST = {
            "java.", "javax.", "android.", "dalvik.", "org.json.", "org.w3c.", "org.xml.",
            "dev.nextgram.plugin.v1.", "org.telegram."
    };

    private static final String[] RESERVED_DEFINITIONS = {
            "java.", "javax.", "android.", "dalvik.", "org.telegram.",
            "dev.nextgram.plugin.", "dev.nextgram.builtin."
    };

    public PluginClassLoader(String dexPath, String optimizedDirectory, ClassLoader parent) {
        super(dexPath, optimizedDirectory, null, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (isParentFirst(name)) {
            return super.loadClass(name, resolve);
        }
        synchronized (this) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null) {
                try {
                    loaded = findClass(name);
                } catch (ClassNotFoundException ignored) {
                    loaded = getParent().loadClass(name);
                }
            }
            if (resolve) {
                resolveClass(loaded);
            }
            return loaded;
        }
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        for (String prefix : RESERVED_DEFINITIONS) {
            if (name.startsWith(prefix)) {
                throw new ClassNotFoundException("Reserved package: " + name);
            }
        }
        return super.findClass(name);
    }

    private static boolean isParentFirst(String name) {
        for (String prefix : PARENT_FIRST) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
