package dev.nextgram.plugin.host;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.PluginThemeParser;

public final class NgpVerifier {

    public static final long MAX_PACKAGE_SIZE = 64L * 1024 * 1024;
    public static final long MAX_UNCOMPRESSED_SIZE = 192L * 1024 * 1024;
    public static final int MAX_ENTRIES = 4096;
    public static final long MAX_ENTRY_SIZE = 64L * 1024 * 1024;
    public static final long MAX_MANIFEST_SIZE = 256L * 1024;
    public static final long MAX_DEX_SIZE = 32L * 1024 * 1024;
    public static final long MAX_ICON_SIZE = 2L * 1024 * 1024;
    public static final int MAX_ICON_DIMENSION = 1024;
    public static final long MAX_README_SIZE = 128L * 1024;
    public static final long MAX_SCRIPT_SIZE = 4L * 1024 * 1024;
    public static final long MAX_COMPRESSION_RATIO = 200L;

    private static final Set<String> ALLOWED_ROOT;
    private static final Set<String> ALLOWED_META_INF;
    private static final Set<String> PROHIBITED_EXTENSIONS;

    static {
        Set<String> root = new LinkedHashSet<>(Arrays.asList(
                "plugin.json", "LICENSE", "CHANGELOG.md", "README.md",
                "android", "script", "theme", "assets", "i18n", "META-INF"
        ));
        ALLOWED_ROOT = Collections.unmodifiableSet(root);

        Set<String> meta = new LinkedHashSet<>(Arrays.asList(
                "META-INF/MANIFEST.MF", "META-INF/NGP.SF",
                "META-INF/NGP.RSA", "META-INF/NGP.EC"
        ));
        ALLOWED_META_INF = Collections.unmodifiableSet(meta);

        Set<String> prohibited = new LinkedHashSet<>(Arrays.asList(
                ".so", ".dylib", ".dll", ".apk", ".jar", ".ngp", ".sh",
                ".bat", ".cmd", ".ps1", ".svg", ".html", ".htm", ".js", ".mjs",
                ".cjs", ".xml", ".zip", ".gz", ".tar"
        ));
        PROHIBITED_EXTENSIONS = Collections.unmodifiableSet(prohibited);
    }

    public VerifiedPackage verify(File file, VerifyOptions options) throws PluginFormatException, IOException {
        if (file == null || !file.isFile()) {
            throw new PluginFormatException("E_IO", "Package file does not exist");
        }
        long fileSize = file.length();
        if (fileSize <= 0) {
            throw new PluginFormatException("E_NOT_ZIP", "Empty package");
        }
        if (fileSize > MAX_PACKAGE_SIZE) {
            throw new PluginFormatException("E_TOO_LARGE", "Package exceeds 64 MB");
        }

        String sha256 = sha256(file);
        Map<String, ZipEntry> entries = inspectStructure(file);
        Set<String> names = Collections.unmodifiableSet(new LinkedHashSet<>(entries.keySet()));

        if (!names.contains("plugin.json")) {
            throw new PluginFormatException("E_MANIFEST", "plugin.json is missing");
        }
        ZipEntry manifestEntry = entries.get("plugin.json");
        if (manifestEntry.getSize() > MAX_MANIFEST_SIZE) {
            throw new PluginFormatException("E_MANIFEST", "plugin.json is too large");
        }
        String manifestJson = new String(readEntry(file, "plugin.json", MAX_MANIFEST_SIZE), StandardCharsets.UTF_8);
        PluginManifest manifest = PluginManifest.parse(manifestJson, names, options.hostVersion());

        if (manifest.kind() == dev.nextgram.plugin.v1.PluginKind.CODE) {
            validateDex(file, entries);
        }
        if (manifest.kind() == dev.nextgram.plugin.v1.PluginKind.THEME) {
            validateTheme(file, names, manifest);
        }
        byte[] icon = readEntry(file, manifest.icon(), MAX_ICON_SIZE);
        validateImage(icon);
        byte[] readme = names.contains("README.md") ? readEntry(file, "README.md", MAX_README_SIZE) : null;
        byte[] changelog = names.contains("CHANGELOG.md") ? readEntry(file, "CHANGELOG.md", MAX_README_SIZE) : null;

        SignatureInfo signature = verifySignature(file, names, options.developerMode());
        if (!signature.signed && !options.developerMode()) {
            throw new PluginFormatException("E_UNSIGNED", "Unsigned packages are disabled outside developer mode");
        }

        return new VerifiedPackage(
                file, manifest, sha256, fileSize,
                signature.fingerprint, signature.subject, !signature.signed,
                icon, readme, changelog
        );
    }

    private Map<String, ZipEntry> inspectStructure(File file) throws PluginFormatException, IOException {
        Map<String, ZipEntry> result = new LinkedHashMap<>();
        Set<String> lowerNames = new LinkedHashSet<>();
        long totalUncompressed = 0;
        int count = 0;
        try (ZipFile zip = new ZipFile(file)) {
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                count++;
                if (count > MAX_ENTRIES) {
                    throw new PluginFormatException("E_TOO_LARGE", "Package has too many entries");
                }
                String name = entry.getName();
                if (entry.isDirectory()) {
                    throw new PluginFormatException("E_UNSAFE_PATH", "Directory entries are not allowed: " + name);
                }
                validateName(name);
                if (!lowerNames.add(name.toLowerCase(Locale.US))) {
                    throw new PluginFormatException("E_DUPLICATE_ENTRY", "Duplicate entry: " + name);
                }
                if (result.containsKey(name)) {
                    throw new PluginFormatException("E_DUPLICATE_ENTRY", "Duplicate entry: " + name);
                }

                long size = entry.getSize();
                long compressed = entry.getCompressedSize();
                if (size < 0 || compressed < 0) {
                    throw new PluginFormatException("E_NOT_ZIP", "Entry size is unknown");
                }
                if (size > MAX_ENTRY_SIZE) {
                    throw new PluginFormatException("E_TOO_LARGE", "Entry exceeds 64 MB: " + name);
                }
                if (name.equals("script/main.js") && size > MAX_SCRIPT_SIZE) {
                    throw new PluginFormatException("E_TOO_LARGE", "script/main.js exceeds 4 MB");
                }
                totalUncompressed += size;
                if (totalUncompressed > MAX_UNCOMPRESSED_SIZE) {
                    throw new PluginFormatException("E_TOO_LARGE", "Uncompressed package exceeds 192 MB");
                }
                if (size > 1024 && compressed > 0 && size / compressed > MAX_COMPRESSION_RATIO) {
                    throw new PluginFormatException("E_TOO_LARGE", "Suspicious compression ratio: " + name);
                }

                String root = name.contains("/") ? name.substring(0, name.indexOf('/')) : name;
                if (!ALLOWED_ROOT.contains(root)) {
                    throw new PluginFormatException("E_FORMAT", "Unknown package entry: " + name);
                }
                if (name.startsWith("META-INF/")) {
                    if (!ALLOWED_META_INF.contains(name)) {
                        throw new PluginFormatException("E_SIGNATURE", "Unexpected META-INF entry: " + name);
                    }
                    if (size > 64L * 1024) {
                        throw new PluginFormatException("E_SIGNATURE", "Signature entry is too large");
                    }
                } else {
                    validateContent(name);
                    validateArchiveMagic(zip, entry, name);
                }
                result.put(name, entry);
            }
        } catch (ZipException error) {
            throw new PluginFormatException("E_NOT_ZIP", "Malformed ZIP archive", error);
        }
        if (count == 0) {
            throw new PluginFormatException("E_NOT_ZIP", "Package is empty");
        }
        return result;
    }

    private static void validateName(String name) throws PluginFormatException {
        if (name.isEmpty() || name.length() > 512) {
            throw new PluginFormatException("E_UNSAFE_PATH", "Invalid entry name");
        }
        if (name.startsWith("/") || name.contains("\\") || name.contains("//")) {
            throw new PluginFormatException("E_UNSAFE_PATH", "Unsafe entry path: " + name);
        }
        if (!Normalizer.normalize(name, Normalizer.Form.NFC).equals(name)) {
            throw new PluginFormatException("E_UNSAFE_PATH", "Entry path is not NFC-normalized: " + name);
        }
        for (char c : name.toCharArray()) {
            if (c < 0x20 || c == 0x7f) {
                throw new PluginFormatException("E_UNSAFE_PATH", "Control characters in entry name");
            }
        }
        String[] segments = name.split("/", -1);
        for (String segment : segments) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new PluginFormatException("E_UNSAFE_PATH", "Unsafe entry path: " + name);
            }
        }
        if (name.length() >= 2 && name.charAt(1) == ':') {
            throw new PluginFormatException("E_UNSAFE_PATH", "Drive letters are not allowed");
        }
    }

    private static void validateContent(String name) throws PluginFormatException {
        String lower = name.toLowerCase(Locale.US);
        if (lower.startsWith("lib/") || lower.contains("/lib/")) {
            throw new PluginFormatException("E_PAYLOAD", "Native libraries are not allowed");
        }
        for (String extension : PROHIBITED_EXTENSIONS) {
            if (lower.endsWith(extension)) {
                if (lower.equals("android/dex/classes.dex") || lower.equals("script/main.js")) {
                    continue;
                }
                throw new PluginFormatException("E_PAYLOAD", "Prohibited file type: " + name);
            }
        }
        if (lower.endsWith(".dex") && !lower.equals("android/dex/classes.dex")) {
            throw new PluginFormatException("E_PAYLOAD", "Unexpected DEX file: " + name);
        }
        if (lower.startsWith("android/") && !lower.equals("android/dex/classes.dex")) {
            throw new PluginFormatException("E_PAYLOAD", "Unexpected Android payload entry: " + name);
        }
        if (lower.startsWith("theme/") && !lower.equals("theme/theme.json")) {
            throw new PluginFormatException("E_THEME", "Unexpected theme entry: " + name);
        }
        if (lower.startsWith("script/") && !lower.equals("script/main.js")) {
            throw new PluginFormatException("E_SCRIPT", "Unexpected script entry: " + name);
        }
    }

    private static void validateArchiveMagic(ZipFile zip, ZipEntry entry, String name)
            throws PluginFormatException, IOException {
        if (entry.getSize() < 4) {
            return;
        }
        byte[] prefix = new byte[8];
        int read = 0;
        try (InputStream input = zip.getInputStream(entry)) {
            while (read < prefix.length) {
                int count = input.read(prefix, read, prefix.length - read);
                if (count == -1) {
                    break;
                }
                read += count;
            }
        }
        if (isArchive(prefix, read)) {
            throw new PluginFormatException("E_PAYLOAD", "Nested archives are not allowed: " + name);
        }
    }

    private static boolean isArchive(byte[] prefix, int length) {
        if (length >= 4 && prefix[0] == 'P' && prefix[1] == 'K'
                && (prefix[2] == 3 || prefix[2] == 5 || prefix[2] == 7)
                && (prefix[3] == 4 || prefix[3] == 6 || prefix[3] == 8)) {
            return true;
        }
        if (length >= 2 && (prefix[0] & 0xff) == 0x1f && (prefix[1] & 0xff) == 0x8b) {
            return true;
        }
        if (length >= 6
                && prefix[0] == 0x37 && prefix[1] == 0x7a && (prefix[2] & 0xff) == 0xbc
                && (prefix[3] & 0xff) == 0xaf && prefix[4] == 0x27 && prefix[5] == 0x1c) {
            return true;
        }
        if (length >= 7
                && prefix[0] == 0x52 && prefix[1] == 0x61 && prefix[2] == 0x72
                && prefix[3] == 0x21 && prefix[4] == 0x1a && prefix[5] == 0x07) {
            return true;
        }
        if (length >= 6
                && (prefix[0] & 0xff) == 0xfd && prefix[1] == 0x37 && prefix[2] == 0x7a
                && prefix[3] == 0x58 && prefix[4] == 0x5a && prefix[5] == 0x00) {
            return true;
        }
        return length >= 3 && prefix[0] == 0x42 && prefix[1] == 0x5a && prefix[2] == 0x68;
    }

    private void validateDex(File file, Map<String, ZipEntry> entries) throws PluginFormatException, IOException {
        ZipEntry dex = entries.get("android/dex/classes.dex");
        if (dex == null) {
            throw new PluginFormatException("E_PAYLOAD", "Code payload is missing");
        }
        if (dex.getSize() > MAX_DEX_SIZE) {
            throw new PluginFormatException("E_DEX", "classes.dex exceeds 32 MB");
        }
        byte[] header = readPrefix(file, "android/dex/classes.dex", 8);
        if (header.length < 8 || header[0] != 'd' || header[1] != 'e' || header[2] != 'x' || header[3] != '\n') {
            throw new PluginFormatException("E_DEX", "Invalid DEX magic");
        }
        String version = new String(header, 4, 3, StandardCharsets.US_ASCII);
        if (version.compareTo("035") < 0 || version.compareTo("039") > 0) {
            throw new PluginFormatException("E_DEX", "Unsupported DEX version " + version);
        }
    }

    private static void validateTheme(File file, Set<String> names, PluginManifest manifest)
            throws PluginFormatException, IOException {
        if (names.contains("android/dex/classes.dex") || names.contains("script/main.js")) {
            throw new PluginFormatException("E_THEME", "Theme packages cannot contain code");
        }
        if (!names.contains("theme/theme.json")) {
            throw new PluginFormatException("E_PAYLOAD", "Theme payload is missing");
        }
        String json = new String(
                readEntry(file, "theme/theme.json", PluginThemeParser.MAX_SIZE),
                StandardCharsets.UTF_8
        );
        PluginTheme theme = PluginThemeParser.parse(json, manifest.id(), manifest.name(), "");
        for (String asset : theme.assetPaths()) {
            if (!names.contains(asset)) {
                throw new PluginFormatException("E_PAYLOAD", "Missing theme asset: " + asset);
            }
        }
    }

    private static void validateImage(byte[] bytes) throws PluginFormatException {
        if (bytes.length < 12) {
            throw new PluginFormatException("E_PAYLOAD", "Icon is not a valid image");
        }
        if ((bytes[0] & 0xff) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            if (bytes.length < 24) {
                throw new PluginFormatException("E_PAYLOAD", "Icon is not a valid PNG image");
            }
            int width = readInt(bytes, 16);
            int height = readInt(bytes, 20);
            if (width <= 0 || height <= 0 || width > MAX_ICON_DIMENSION || height > MAX_ICON_DIMENSION) {
                throw new PluginFormatException("E_PAYLOAD", "Icon dimensions are too large");
            }
            return;
        }
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return;
        }
        throw new PluginFormatException("E_PAYLOAD", "Icon must be PNG or WebP");
    }

    private static int readInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xff) << 24)
                | ((bytes[offset + 1] & 0xff) << 16)
                | ((bytes[offset + 2] & 0xff) << 8)
                | (bytes[offset + 3] & 0xff);
    }

    private SignatureInfo verifySignature(File file, Set<String> names, boolean developerMode)
            throws PluginFormatException, IOException {
        boolean hasSf = names.contains("META-INF/NGP.SF");
        boolean hasBlock = names.contains("META-INF/NGP.RSA") || names.contains("META-INF/NGP.EC");
        if (!hasSf || !hasBlock) {
            return SignatureInfo.unsigned();
        }

        try (JarFile jar = new JarFile(file, true)) {
            Manifest manifest = jar.getManifest();
            if (manifest == null) {
                throw new PluginFormatException("E_SIGNATURE", "JAR manifest is missing");
            }
            Map<String, Attributes> manifestEntries = manifest.getEntries();
            for (String name : names) {
                if (name.startsWith("META-INF/")) {
                    continue;
                }
                Attributes attributes = manifestEntries.get(name);
                if (attributes == null || attributes.getValue("SHA-256-Digest") == null) {
                    throw new PluginFormatException("E_SIGNATURE", "Entry is not covered by a SHA-256 digest: " + name);
                }
            }

            X509Certificate signer = null;
            String signerSubject = null;
            for (String name : names) {
                if (name.startsWith("META-INF/")) {
                    continue;
                }
                JarEntry entry = jar.getJarEntry(name);
                if (entry == null) {
                    throw new PluginFormatException("E_SIGNATURE", "Entry disappeared during verification: " + name);
                }
                try (InputStream input = jar.getInputStream(entry)) {
                    drain(input);
                }
                Certificate[] certificates = entry.getCertificates();
                if (certificates == null || certificates.length == 0) {
                    throw new PluginFormatException("E_SIGNATURE", "Unsigned entry: " + name);
                }
                if (!(certificates[0] instanceof X509Certificate)) {
                    throw new PluginFormatException("E_SIGNATURE", "Unsupported signing certificate");
                }
                X509Certificate certificate = (X509Certificate) certificates[0];
                if (signer == null) {
                    signer = certificate;
                    signerSubject = certificate.getSubjectX500Principal().getName();
                } else if (!Arrays.equals(signer.getEncoded(), certificate.getEncoded())) {
                    throw new PluginFormatException("E_SIGNATURE", "Package has more than one signer");
                }
            }
            if (signer == null) {
                throw new PluginFormatException("E_SIGNATURE", "Package has no signed entries");
            }
            validateKey(signer);
            validateSignatureFile(file, names);
            String fingerprint = fingerprint(signer);
            return new SignatureInfo(true, fingerprint, signerSubject);
        } catch (PluginFormatException e) {
            throw e;
        } catch (SecurityException e) {
            throw new PluginFormatException("E_SIGNATURE", "Invalid JAR signature", e);
        } catch (Exception e) {
            if (developerMode) {
                throw new PluginFormatException("E_SIGNATURE", "Signature verification failed", e);
            }
            throw new PluginFormatException("E_SIGNATURE", "Signature verification failed", e);
        }
    }

    private static void validateSignatureFile(File file, Set<String> names) throws PluginFormatException, IOException {
        String sfName = "META-INF/NGP.SF";
        byte[] sf = readEntry(file, sfName, 64L * 1024);
        String text = new String(sf, StandardCharsets.UTF_8);
        if (!text.contains("SHA-256-Digest-Manifest")) {
            throw new PluginFormatException("E_SIGNATURE", "A SHA-256 manifest digest is required");
        }
        if (!names.contains("META-INF/MANIFEST.MF")) {
            throw new PluginFormatException("E_SIGNATURE", "JAR manifest is missing");
        }
    }

    private static void validateKey(X509Certificate certificate) throws PluginFormatException {
        String algorithm = certificate.getPublicKey().getAlgorithm();
        int size = keySize(certificate);
        if ("RSA".equalsIgnoreCase(algorithm)) {
            if (size < 2048) {
                throw new PluginFormatException("E_SIGNATURE", "RSA keys smaller than 2048 bits are not allowed");
            }
            return;
        }
        if ("EC".equalsIgnoreCase(algorithm)) {
            if (size < 256) {
                throw new PluginFormatException("E_SIGNATURE", "EC keys smaller than P-256 are not allowed");
            }
            return;
        }
        throw new PluginFormatException("E_SIGNATURE", "Only RSA and EC signing keys are allowed");
    }

    private static int keySize(X509Certificate certificate) {
        try {
            java.security.PublicKey key = certificate.getPublicKey();
            if (key instanceof java.security.interfaces.RSAPublicKey) {
                return ((java.security.interfaces.RSAPublicKey) key).getModulus().bitLength();
            }
            if (key instanceof java.security.interfaces.ECPublicKey) {
                return ((java.security.interfaces.ECPublicKey) key).getParams().getCurve().getField().getFieldSize();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static String fingerprint(X509Certificate certificate) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(certificate.getEncoded());
        StringBuilder builder = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            builder.append(String.format(Locale.US, "%02x", b & 0xff));
        }
        return builder.toString();
    }

    private static void drain(InputStream input) throws IOException {
        byte[] buffer = new byte[8192];
        while (input.read(buffer) != -1) {
        }
    }

    static String sha256(File file) throws IOException {
        try (InputStream input = new java.io.FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hash = digest.digest();
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                builder.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            return builder.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] readEntry(File file, String name, long limit) throws PluginFormatException, IOException {
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry entry = zip.getEntry(name);
            if (entry == null) {
                throw new PluginFormatException("E_PAYLOAD", "Missing package entry: " + name);
            }
            if (entry.getSize() > limit) {
                throw new PluginFormatException("E_TOO_LARGE", "Entry is too large: " + name);
            }
            try (InputStream input = zip.getInputStream(entry)) {
                return readLimited(input, limit);
            }
        }
    }

    private static byte[] readPrefix(File file, String name, int limit) throws IOException {
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry entry = zip.getEntry(name);
            if (entry == null) {
                return new byte[0];
            }
            try (InputStream input = zip.getInputStream(entry)) {
                byte[] buffer = new byte[limit];
                int read = input.read(buffer);
                return read <= 0 ? new byte[0] : Arrays.copyOf(buffer, read);
            }
        }
    }

    private static byte[] readLimited(InputStream input, long limit) throws IOException, PluginFormatException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > limit) {
                throw new PluginFormatException("E_TOO_LARGE", "Entry exceeds its size limit");
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    public static final class VerifyOptions {
        private final boolean developerMode;
        private final String hostVersion;

        public VerifyOptions(boolean developerMode, String hostVersion) {
            this.developerMode = developerMode;
            this.hostVersion = hostVersion;
        }

        public boolean developerMode() {
            return developerMode;
        }

        public String hostVersion() {
            return hostVersion;
        }
    }

    private static final class SignatureInfo {
        final boolean signed;
        final String fingerprint;
        final String subject;

        SignatureInfo(boolean signed, String fingerprint, String subject) {
            this.signed = signed;
            this.fingerprint = fingerprint;
            this.subject = subject;
        }

        static SignatureInfo unsigned() {
            return new SignatureInfo(false, null, null);
        }
    }
}
