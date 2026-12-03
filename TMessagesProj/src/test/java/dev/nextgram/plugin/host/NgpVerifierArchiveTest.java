package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class NgpVerifierArchiveTest {

    private static final byte[] DEX = "dex\n035\0".getBytes(StandardCharsets.US_ASCII);

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private final NgpVerifier verifier = new NgpVerifier();

    @Test
    public void rejectsDuplicateEntryNames() throws Exception {
        File packageFile = file("duplicate.ngp");
        writeStoredZip(
                packageFile,
                new String[]{"plugin.json", "plugin.json"},
                new byte[][]{minimalManifest().getBytes(StandardCharsets.UTF_8), minimalManifest().getBytes(StandardCharsets.UTF_8)},
                new long[]{-1, -1}
        );
        assertCode("E_DUPLICATE_ENTRY", packageFile);
    }

    @Test
    public void rejectsCaseInsensitiveDuplicateNames() throws Exception {
        File packageFile = file("case.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            write(output, "assets/Icon.png", "one");
            write(output, "assets/icon.png", "two");
        }
        assertCode("E_DUPLICATE_ENTRY", packageFile);
    }

    @Test
    public void rejectsAbsoluteEntryPath() throws Exception {
        File packageFile = zip("absolute.ngp", "plugin.json", "/assets/icon.png");
        assertCode("E_UNSAFE_PATH", packageFile);
    }

    @Test
    public void rejectsBackslashEntryPath() throws Exception {
        File packageFile = zip("backslash.ngp", "plugin.json", "assets\\icon.png");
        assertCode("E_UNSAFE_PATH", packageFile);
    }

    @Test
    public void rejectsTraversalEntryPath() throws Exception {
        File packageFile = zip("traversal.ngp", "plugin.json", "assets/../../escape");
        assertCode("E_UNSAFE_PATH", packageFile);
    }

    @Test
    public void rejectsOversizedDeclaredEntry() throws Exception {
        File packageFile = file("oversized.ngp");
        writeStoredZip(
                packageFile,
                new String[]{"plugin.json", "assets/data.bin"},
                new byte[][]{minimalManifest().getBytes(StandardCharsets.UTF_8), new byte[]{1}},
                new long[]{-1, NgpVerifier.MAX_ENTRY_SIZE + 1}
        );
        assertCode("E_TOO_LARGE", packageFile);
    }

    @Test
    public void rejectsCompressionRatioBomb() throws Exception {
        File packageFile = file("ratio.ngp");
        byte[] zeros = new byte[1024 * 1024];
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            output.putNextEntry(new ZipEntry("assets/data.bin"));
            output.write(zeros);
            output.closeEntry();
        }
        assertCode("E_TOO_LARGE", packageFile);
    }

    @Test
    public void rejectsTooManyEntries() throws Exception {
        File packageFile = file("entries.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            for (int index = 0; index <= NgpVerifier.MAX_ENTRIES; index++) {
                write(output, "assets/f" + index, "x");
            }
        }
        assertCode("E_TOO_LARGE", packageFile);
    }

    @Test
    public void rejectsTruncatedArchive() throws Exception {
        File complete = zip("complete.ngp", "plugin.json", "assets/icon.png");
        byte[] bytes = java.nio.file.Files.readAllBytes(complete.toPath());
        File truncated = file("truncated.ngp");
        try (FileOutputStream output = new FileOutputStream(truncated)) {
            output.write(bytes, 0, bytes.length / 2);
        }
        assertCode("E_NOT_ZIP", truncated);
    }

    @Test
    public void rejectsUnexpectedMetaInfEntry() throws Exception {
        File packageFile = zip("meta.ngp", "plugin.json", "META-INF/EVIL.SF", "assets/icon.png");
        assertCode("E_SIGNATURE", packageFile);
    }

    @Test
    public void rejectsNestedArchiveRegardlessOfExtension() throws Exception {
        File packageFile = file("nested.ngp");
        byte[] nested = {0x50, 0x4b, 0x03, 0x04, 0x00, 0x00, 0x00, 0x00};
        writeStoredZip(
                packageFile,
                new String[]{"plugin.json", "assets/data.bin"},
                new byte[][]{minimalManifest().getBytes(StandardCharsets.UTF_8), nested},
                new long[]{-1, -1}
        );
        assertCode("E_PAYLOAD", packageFile);
    }

    @Test
    public void rejectsNestedArchiveByExtension() throws Exception {
        File packageFile = zip("nested-extension.ngp", "plugin.json", "assets/nested.zip");
        assertCode("E_PAYLOAD", packageFile);
    }

    @Test
    public void rejectsTruncatedPngIconWithoutCrashing() throws Exception {
        File packageFile = file("icon.ngp");
        byte[] icon = {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0};
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            output.putNextEntry(new ZipEntry("android/dex/classes.dex"));
            output.write(DEX);
            output.closeEntry();
            output.putNextEntry(new ZipEntry("assets/icon.png"));
            output.write(icon);
            output.closeEntry();
        }
        assertCode("E_PAYLOAD", packageFile);
    }

    @Test
    public void fuzzesArchiveBytesWithoutUnexpectedFailures() throws Exception {
        File valid = file("fuzz-base.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(valid))) {
            write(output, "plugin.json", minimalManifest());
            output.putNextEntry(new ZipEntry("android/dex/classes.dex"));
            output.write(DEX);
            output.closeEntry();
            output.putNextEntry(new ZipEntry("assets/icon.png"));
            output.write(new byte[]{
                    (byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a,
                    0, 0, 0, 13, 'I', 'H', 'D', 'R',
                    0, 0, 0, 1, 0, 0, 0, 1
            });
            output.closeEntry();
        }
        byte[] base = java.nio.file.Files.readAllBytes(valid.toPath());
        Random random = new Random(0x4e47505aL);
        File mutatedFile = file("fuzz.ngp");
        for (int iteration = 0; iteration < 200; iteration++) {
            byte[] mutated = base.clone();
            int changes = 1 + random.nextInt(3);
            for (int change = 0; change < changes; change++) {
                mutated[random.nextInt(mutated.length)] = (byte) random.nextInt(256);
            }
            try (FileOutputStream output = new FileOutputStream(mutatedFile)) {
                output.write(mutated);
            }
            try {
                verifier.verify(mutatedFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            } catch (PluginFormatException | IOException expected) {
            } catch (Throwable unexpected) {
                fail("Archive parser threw " + unexpected + " at iteration " + iteration);
            }
        }
    }

    private void assertCode(String code, File packageFile) throws Exception {
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException " + code);
        } catch (PluginFormatException exception) {
            assertEquals(code, exception.code());
        }
    }

    private File zip(String name, String... entries) throws Exception {
        File packageFile = file(name);
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            for (String entry : entries) {
                write(output, entry, entry.equals("plugin.json") ? minimalManifest() : "x");
            }
        }
        return packageFile;
    }

    private File file(String name) throws Exception {
        return new File(temporaryFolder.getRoot(), name);
    }

    private static void write(ZipOutputStream output, String name, String content) throws Exception {
        output.putNextEntry(new ZipEntry(name));
        output.write(content.getBytes(StandardCharsets.UTF_8));
        output.closeEntry();
    }

    private static void writeStoredZip(
            File file,
            String[] names,
            byte[][] contents,
            long[] declaredSizes
    ) throws Exception {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        long[] offsets = new long[names.length];
        for (int index = 0; index < names.length; index++) {
            byte[] name = names[index].getBytes(StandardCharsets.UTF_8);
            byte[] content = contents[index];
            long size = declaredSizes[index] >= 0 ? declaredSizes[index] : content.length;
            CRC32 crc = new CRC32();
            crc.update(content);
            offsets[index] = body.size();
            writeInt(body, 0x04034b50);
            writeShort(body, 20);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0x21);
            writeInt(body, (int) crc.getValue());
            writeInt(body, content.length);
            writeInt(body, (int) size);
            writeShort(body, name.length);
            writeShort(body, 0);
            body.write(name);
            body.write(content);
        }
        long centralOffset = body.size();
        for (int index = 0; index < names.length; index++) {
            byte[] name = names[index].getBytes(StandardCharsets.UTF_8);
            byte[] content = contents[index];
            long size = declaredSizes[index] >= 0 ? declaredSizes[index] : content.length;
            CRC32 crc = new CRC32();
            crc.update(content);
            writeInt(body, 0x02014b50);
            writeShort(body, 20);
            writeShort(body, 20);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0x21);
            writeInt(body, (int) crc.getValue());
            writeInt(body, content.length);
            writeInt(body, (int) size);
            writeShort(body, name.length);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0);
            writeShort(body, 0);
            writeInt(body, 0);
            writeInt(body, (int) offsets[index]);
            body.write(name);
        }
        long centralSize = body.size() - centralOffset;
        writeInt(body, 0x06054b50);
        writeShort(body, 0);
        writeShort(body, 0);
        writeShort(body, names.length);
        writeShort(body, names.length);
        writeInt(body, (int) centralSize);
        writeInt(body, (int) centralOffset);
        writeShort(body, 0);
        try (FileOutputStream output = new FileOutputStream(file)) {
            body.writeTo(output);
        }
    }

    private static void writeShort(ByteArrayOutputStream output, int value) {
        output.write(value & 0xff);
        output.write((value >>> 8) & 0xff);
    }

    private static void writeInt(ByteArrayOutputStream output, int value) {
        output.write(value & 0xff);
        output.write((value >>> 8) & 0xff);
        output.write((value >>> 16) & 0xff);
        output.write((value >>> 24) & 0xff);
    }

    private static String minimalManifest() {
        return "{"
                + "\"format\":\"ngp\","
                + "\"formatVersion\":1,"
                + "\"id\":\"dev.example.minimal\","
                + "\"name\":\"Minimal\","
                + "\"version\":\"1.0.0\","
                + "\"versionCode\":1,"
                + "\"kind\":\"code\","
                + "\"api\":1,"
                + "\"platforms\":[\"android\"],"
                + "\"entrypoints\":{\"android\":\"dev.example.minimal.Plugin\"},"
                + "\"description\":\"Minimal plugin\","
                + "\"author\":{\"name\":\"Example\"},"
                + "\"license\":\"MIT\","
                + "\"icon\":\"assets/icon.png\","
                + "\"permissions\":[]"
                + "}";
    }
}
