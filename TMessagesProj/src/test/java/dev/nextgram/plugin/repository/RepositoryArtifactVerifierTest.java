package dev.nextgram.plugin.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class RepositoryArtifactVerifierTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void acceptsMatchingSizeAndHash() throws Exception {
        File file = write("hello");
        String hash = RepositoryArtifactVerifier.sha256(file);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
        RepositoryArtifactVerifier.verify(file, file.length(), hash);
    }

    @Test
    public void rejectsWrongSize() throws Exception {
        File file = write("hello");
        assertCode(
                RepositoryException.E_SIZE,
                file,
                file.length() + 1,
                RepositoryArtifactVerifier.sha256(file)
        );
    }

    @Test
    public void rejectsWrongHash() throws Exception {
        File file = write("hello");
        assertCode(
                RepositoryException.E_CHECKSUM,
                file,
                file.length(),
                "0000000000000000000000000000000000000000000000000000000000000000"
        );
    }

    @Test
    public void enforcesDownloadSizeBounds() {
        assertFalse(RepositoryArtifactVerifier.isValidDownloadSize(0));
        assertFalse(RepositoryArtifactVerifier.isValidDownloadSize(-1));
        assertTrue(RepositoryArtifactVerifier.isValidDownloadSize(1));
        assertTrue(RepositoryArtifactVerifier.isValidDownloadSize(64L * 1024 * 1024));
        assertFalse(RepositoryArtifactVerifier.isValidDownloadSize(64L * 1024 * 1024 + 1));
    }

    @Test
    public void validatesHttpsUrls() {
        assertTrue(RepositoryUrls.isHttps("https://raw.githubusercontent.com/gitwelk/nextgram-plugins/main/catalog/index.json"));
        assertFalse(RepositoryUrls.isHttps("http://raw.githubusercontent.com/gitwelk/nextgram-plugins/main/catalog/index.json"));
        assertFalse(RepositoryUrls.isHttps("https://user@example.com/file"));
        assertFalse(RepositoryUrls.isHttps("https:///missing-host"));
        assertFalse(RepositoryUrls.isHttps("https://example.com/a b"));
        assertFalse(RepositoryUrls.isHttps(null));
    }

    @Test
    public void validatesSha256Format() {
        assertTrue(RepositoryHashes.isSha256(
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        ));
        assertFalse(RepositoryHashes.isSha256(
                "0123456789ABCDEF0123456789abcdef0123456789abcdef0123456789abcdef"
        ));
        assertFalse(RepositoryHashes.isSha256("0123"));
    }

    private File write(String content) throws Exception {
        File file = folder.newFile();
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    private void assertCode(String expected, File file, long size, String hash) {
        try {
            RepositoryArtifactVerifier.verify(file, size, hash);
            fail("Expected RepositoryException " + expected);
        } catch (RepositoryException exception) {
            assertEquals(expected, exception.code());
        }
    }
}
