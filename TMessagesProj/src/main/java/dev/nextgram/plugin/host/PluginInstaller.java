package dev.nextgram.plugin.host;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import dev.nextgram.plugin.v1.Permissions;

public final class PluginInstaller {

    private final File pluginsRoot;
    private final File dataRoot;
    private final PluginRegistry registry;
    private final NgpVerifier verifier;
    private final int sdkInt;

    public PluginInstaller(File pluginsRoot, File dataRoot, PluginRegistry registry) {
        this(pluginsRoot, dataRoot, registry, new NgpVerifier());
    }

    public PluginInstaller(File pluginsRoot, File dataRoot, PluginRegistry registry, NgpVerifier verifier) {
        this(pluginsRoot, dataRoot, registry, verifier, android.os.Build.VERSION.SDK_INT);
    }

    public PluginInstaller(
            File pluginsRoot,
            File dataRoot,
            PluginRegistry registry,
            NgpVerifier verifier,
            int sdkInt
    ) {
        this.pluginsRoot = pluginsRoot;
        this.dataRoot = dataRoot;
        this.registry = registry;
        this.verifier = verifier;
        this.sdkInt = sdkInt;
    }

    public VerifiedPackage preview(File file, NgpVerifier.VerifyOptions options) throws PluginFormatException, IOException {
        VerifiedPackage verified = verifier.verify(file, options);
        PluginSdkGate.check(sdkInt, verified.manifest().kind());
        return verified;
    }

    public InstalledPlugin install(VerifiedPackage verified, InstallRequest request)
            throws PluginFormatException, IOException {
        PluginManifest manifest = verified.manifest();
        PluginSdkGate.check(sdkInt, manifest.kind());
        if (verified.unsigned() && !request.developerMode()) {
            throw new PluginFormatException("E_UNSIGNED", "Unsigned packages are disabled outside developer mode");
        }

        InstalledPlugin existing = registry.get(manifest.id());
        if (existing != null) {
            checkUpdate(existing, verified, request);
        }
        checkDependencies(manifest, existing);
        checkConflicts(manifest);

        Set<String> grants = new LinkedHashSet<>();
        if (existing != null) {
            grants.addAll(existing.granted());
        }
        for (String permission : manifest.permissions()) {
            if (grants.contains(permission) || request.granted().contains(permission)) {
                grants.add(permission);
            } else if (Permissions.isDefaultGranted(permission)) {
                grants.add(permission);
            } else {
                throw new PluginFormatException("E_PERMISSION", "Permission was not granted: " + permission);
            }
        }

        File staging = new File(pluginsRoot, ".staging/" + UUID.randomUUID());
        if (!staging.mkdirs()) {
            throw new PluginFormatException("E_IO", "Cannot create staging directory");
        }
        File payload = new File(staging, "payload");
        try {
            File stagedPackage = new File(staging, "package.ngp");
            copyFile(verified.file(), stagedPackage);
            if (stagedPackage.length() != verified.size()
                    || !NgpVerifier.sha256(stagedPackage).equals(verified.sha256())) {
                throw new PluginFormatException(
                        "E_SIGNATURE", "Package changed after verification");
            }
            extract(stagedPackage, payload);
            verifyExtracted(manifest, payload);
            setReadOnly(payload);

            File finalDir = new File(pluginsRoot, manifest.id() + "/" + manifest.versionCode());
            if (finalDir.exists()) {
                deleteRecursively(finalDir);
            }
            File parent = finalDir.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new PluginFormatException("E_IO", "Cannot create plugin directory");
            }
            if (!staging.renameTo(finalDir)) {
                copyDirectory(staging, finalDir);
                deleteRecursively(staging);
            }

            InstalledPlugin plugin = new InstalledPlugin();
            plugin.id = manifest.id();
            plugin.name = manifest.name();
            plugin.version = manifest.version();
            plugin.versionCode = manifest.versionCode();
            plugin.kind = manifest.kind().manifestValue();
            plugin.api = manifest.api();
            plugin.author = manifest.authorName();
            plugin.description = manifest.description();
            plugin.license = manifest.license();
            plugin.iconEntry = manifest.icon();
            plugin.fingerprint = verified.fingerprint();
            plugin.signerSubject = verified.signerSubject();
            plugin.unsigned = verified.unsigned();
            plugin.enabled = existing != null ? existing.enabled() : true;
            plugin.builtIn = false;
            plugin.developer = request.developerMode();
            plugin.core = false;
            plugin.pendingRestart = manifest.kind().isTrustedCode();
            plugin.packagePath = new File(finalDir, "package.ngp").getAbsolutePath();
            plugin.payloadPath = new File(finalDir, "payload").getAbsolutePath();
            plugin.entryPoint = manifest.entryPoint();
            plugin.source = request.source();
            plugin.sha256 = verified.sha256();
            plugin.installedAt = System.currentTimeMillis();
            plugin.size = verified.size();
            plugin.crashCount = 0;
            plugin.lastError = null;
            plugin.lastFailureKind = null;
            plugin.permissions = new LinkedHashSet<>(manifest.permissions());
            plugin.granted = grants;
            plugin.conflicts = new ArrayList<>(manifest.conflicts());
            plugin.nativeMethods = new ArrayList<>(manifest.nativeMethods());

            registry.put(plugin);
            try {
                registry.save();
            } catch (IOException error) {
                if (existing != null) {
                    registry.put(existing);
                } else {
                    registry.remove(manifest.id());
                }
                if (existing == null || existing.versionCode() != manifest.versionCode()) {
                    deleteRecursively(finalDir);
                }
                throw error;
            }
            removeOldVersions(finalDir);
            return plugin;
        } catch (PluginFormatException | IOException e) {
            deleteRecursively(staging);
            throw e;
        } catch (RuntimeException e) {
            deleteRecursively(staging);
            throw e;
        }
    }

    private void removeOldVersions(File current) {
        File parent = current.getParentFile();
        File[] children = parent != null ? parent.listFiles() : null;
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (!child.equals(current)) {
                deleteRecursively(child);
            }
        }
    }

    private void checkUpdate(InstalledPlugin existing, VerifiedPackage verified, InstallRequest request)
            throws PluginFormatException {
        PluginManifest manifest = verified.manifest();
        if (existing.builtIn()) {
            throw new PluginFormatException("E_PERMISSION", "Built-in plugins cannot be replaced");
        }
        if (existing.core()) {
            throw new PluginFormatException("E_PERMISSION", "Core system plugins cannot be replaced");
        }
        String oldKey = existing.fingerprint();
        String newKey = verified.fingerprint();
        boolean bothUnsigned = existing.unsigned() && verified.unsigned();
        if (!bothUnsigned && (oldKey == null || !oldKey.equals(newKey))) {
            throw new PluginFormatException("E_KEY_MISMATCH", "Update is signed by a different key");
        }
        if (manifest.versionCode() < existing.versionCode()) {
            throw new PluginFormatException("E_DOWNGRADE", "This version is older than the installed one");
        }
        if (manifest.versionCode() == existing.versionCode()) {
            if (!request.developerMode()) {
                throw new PluginFormatException("E_DOWNGRADE", "The same versionCode is already installed");
            }
            if (existing.sha256() != null
                    && !existing.sha256().equals(verified.sha256())
                    && !"dev-inbox".equals(request.source())) {
                throw new PluginFormatException("E_DOWNGRADE", "Different content under the same versionCode");
            }
        }
    }

    private void checkDependencies(PluginManifest manifest, InstalledPlugin replacing) throws PluginFormatException {
        for (PluginManifest.Dependency dependency : manifest.dependencies()) {
            InstalledPlugin installed = dependency.id().equals(manifest.id()) ? replacing : registry.get(dependency.id());
            if (installed == null || !installed.enabled()) {
                if (dependency.optional()) {
                    continue;
                }
                throw new PluginFormatException("E_DEPENDENCY", "Missing dependency: " + dependency.id());
            }
            Semver version = Semver.parse(installed.version());
            Semver min = Semver.parse(dependency.minVersion());
            Semver max = Semver.parse(dependency.maxVersion());
            if (version == null
                    || (min != null && version.compareTo(min) < 0)
                    || (max != null && version.compareTo(max) > 0)) {
                throw new PluginFormatException("E_DEPENDENCY", "Dependency version mismatch: " + dependency.id());
            }
        }
    }

    private void checkConflicts(PluginManifest manifest) throws PluginFormatException {
        for (String conflict : manifest.conflicts()) {
            if (registry.contains(conflict)) {
                throw new PluginFormatException("E_CONFLICT", "Conflicts with installed plugin: " + conflict);
            }
        }
        for (InstalledPlugin installed : registry.list()) {
            if (installed.conflicts().contains(manifest.id())) {
                throw new PluginFormatException("E_CONFLICT", "Conflicts with installed plugin: " + installed.id());
            }
        }
    }

    private void extract(File packageFile, File payloadDir) throws PluginFormatException, IOException {
        if (!payloadDir.mkdirs()) {
            throw new PluginFormatException("E_IO", "Cannot create payload directory");
        }
        long total = 0;
        String payloadPath = payloadDir.getCanonicalPath();
        try (ZipFile zip = new ZipFile(packageFile)) {
            java.util.Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                if (entry.getName().startsWith("META-INF/")) {
                    continue;
                }
                File target = new File(payloadDir, entry.getName());
                String targetPath = target.getCanonicalPath();
                if (!targetPath.startsWith(payloadPath + File.separator)) {
                    throw new PluginFormatException("E_UNSAFE_PATH", "Entry escapes the payload directory");
                }
                File parent = target.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new PluginFormatException("E_IO", "Cannot create payload directory");
                }
                long remaining = Math.min(
                        NgpVerifier.MAX_ENTRY_SIZE,
                        NgpVerifier.MAX_UNCOMPRESSED_SIZE - total
                );
                if (remaining <= 0) {
                    throw new PluginFormatException("E_TOO_LARGE", "Uncompressed package exceeds 192 MB");
                }
                try (InputStream input = zip.getInputStream(entry);
                     OutputStream output = new FileOutputStream(target)) {
                    total += copyLimited(input, output, remaining);
                }
            }
        }
    }

    private void verifyExtracted(PluginManifest manifest, File payload) throws PluginFormatException {
        if (manifest.kind().hasDexPayload()) {
            File dex = new File(payload, "android/dex/classes.dex");
            if (!dex.isFile() || dex.length() > NgpVerifier.MAX_DEX_SIZE) {
                throw new PluginFormatException("E_DEX", "Extracted code payload is invalid");
            }
        }
        if (manifest.kind().hasScriptPayload()) {
            File script = new File(payload, "script/main.js");
            if (!script.isFile() || script.length() > NgpVerifier.MAX_SCRIPT_SIZE) {
                throw new PluginFormatException("E_SCRIPT", "Extracted script payload is invalid");
            }
        }
        if (!new File(payload, manifest.icon()).isFile()) {
            throw new PluginFormatException("E_PAYLOAD", "Extracted icon is missing");
        }
    }

    public void uninstall(String pluginId, boolean keepData) throws IOException, PluginFormatException {
        InstalledPlugin plugin = registry.get(pluginId);
        if (plugin == null) {
            throw new PluginFormatException("E_IO", "Plugin is not installed");
        }
        if (plugin.builtIn()) {
            throw new PluginFormatException("E_PERMISSION", "Built-in plugins cannot be uninstalled");
        }
        if (plugin.core()) {
            throw new PluginFormatException("E_PERMISSION", "Core system plugins cannot be uninstalled");
        }
        deleteRecursively(new File(pluginsRoot, pluginId));
        if (!keepData) {
            deleteRecursively(new File(dataRoot, pluginId));
        }
        registry.remove(pluginId);
        registry.save();
    }

    public InstalledPlugin setEnabled(String pluginId, boolean enabled) throws IOException, PluginFormatException {
        InstalledPlugin plugin = registry.get(pluginId);
        if (plugin == null) {
            throw new PluginFormatException("E_IO", "Plugin is not installed");
        }
        if (plugin.core() && !enabled) {
            throw new PluginFormatException("E_PERMISSION", "Core system plugins cannot be disabled");
        }
        plugin.enabled = enabled;
        plugin.pendingRestart = enabled
                && !plugin.builtIn()
                && plugin.kind() != null
                && plugin.kind().isTrustedCode();
        if (enabled) {
            plugin.crashCount = 0;
            plugin.lastError = null;
            plugin.lastFailureKind = null;
        }
        registry.put(plugin);
        registry.save();
        return plugin;
    }

    public InstalledPlugin updateGrants(String pluginId, Set<String> granted) throws IOException, PluginFormatException {
        InstalledPlugin plugin = registry.get(pluginId);
        if (plugin == null) {
            throw new PluginFormatException("E_IO", "Plugin is not installed");
        }
        if (plugin.builtIn()) {
            throw new PluginFormatException("E_PERMISSION", "Built-in plugin permissions are fixed");
        }
        Set<String> result = new LinkedHashSet<>();
        for (String permission : plugin.permissions()) {
            if (granted.contains(permission)) {
                result.add(permission);
            }
        }
        plugin.granted = result;
        registry.put(plugin);
        registry.save();
        return plugin;
    }

    public void recordCrash(String pluginId, String message, PluginFailure.Kind kind) throws IOException {
        InstalledPlugin plugin = registry.get(pluginId);
        if (plugin == null) {
            return;
        }
        plugin.crashCount++;
        plugin.lastError = message;
        plugin.lastFailureKind = kind != null ? kind.name().toLowerCase(java.util.Locale.ROOT) : null;
        registry.put(plugin);
        try {
            registry.save();
        } catch (IOException ignored) {
        }
    }

    public PluginRegistry registry() {
        return registry;
    }


    private static long copyLimited(InputStream input, OutputStream output, long limit) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > limit) {
                throw new IOException("Package entry exceeds its declared size");
            }
            output.write(buffer, 0, read);
        }
        return total;
    }

    private static void copyFile(File source, File target) throws IOException {
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(target)) {
            copyLimited(input, output, Long.MAX_VALUE);
        }
    }

    private static void setReadOnly(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    setReadOnly(child);
                }
            }
        }
        file.setReadable(true, true);
        file.setWritable(false, false);
        if (file.isDirectory()) {
            file.setExecutable(true, true);
        } else {
            file.setExecutable(false, false);
        }
    }

    private static void copyDirectory(File source, File target) throws IOException {
        if (!target.exists() && !target.mkdirs()) {
            throw new IOException("Cannot create directory " + target);
        }
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File destination = new File(target, child.getName());
            if (child.isDirectory()) {
                copyDirectory(child, destination);
            } else {
                copyFile(child, destination);
            }
        }
    }

    static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            file.setReadable(true, false);
            file.setWritable(true, false);
            file.setExecutable(true, false);
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        file.setWritable(true, false);
        file.delete();
    }
}
