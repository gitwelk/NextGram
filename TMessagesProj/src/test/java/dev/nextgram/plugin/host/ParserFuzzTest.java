package dev.nextgram.plugin.host;

import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

import dev.nextgram.plugin.repository.RepositoryException;
import dev.nextgram.plugin.repository.RepositoryIndexParser;
import dev.nextgram.plugin.repository.RepositoryRevocationParser;

public class ParserFuzzTest {

    private static final long SEED = 0x4e47504cL;
    private static final int ITERATIONS = 500;
    private static final char[] ALPHABET =
            "{}[]\":,0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ.-_/\\\n\t ".toCharArray();

    private static final String INDEX = "{"
            + "\"format\":\"ngp-index\","
            + "\"formatVersion\":1,"
            + "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\","
            + "\"generatedAt\":\"2026-12-03T12:00:00Z\","
            + "\"commit\":\"0123456789abcdef0123456789abcdef01234567\","
            + "\"plugins\":[{"
            + "\"id\":\"dev.example.hello\","
            + "\"name\":\"Hello NextGram\","
            + "\"summary\":\"A minimal example plugin.\","
            + "\"category\":\"examples\","
            + "\"license\":\"GPL-3.0\","
            + "\"source\":\"https://example.com/source\","
            + "\"authors\":[{\"name\":\"NextGram\"}],"
            + "\"iconUrl\":\"https://example.com/icon.png\","
            + "\"latest\":{"
            + "\"version\":\"1.1.0\","
            + "\"versionCode\":2,"
            + "\"api\":1,"
            + "\"downloadUrl\":\"https://example.com/hello.ngp\","
            + "\"sha256\":\"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\","
            + "\"size\":48213,"
            + "\"signatureFingerprint\":\"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\","
            + "\"publishedAt\":\"2026-12-03T11:00:00Z\","
            + "\"verified\":true"
            + "}"
            + "}]"
            + "}";

    private static final String REVOCATIONS = "{"
            + "\"format\":\"ngp-revocations\","
            + "\"formatVersion\":1,"
            + "\"issuedAt\":\"2026-12-02T00:00:00Z\","
            + "\"entries\":[{"
            + "\"id\":\"dev.example.bad\","
            + "\"fingerprint\":\"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\","
            + "\"maxVersionCode\":12,"
            + "\"reason\":\"malware\","
            + "\"severity\":\"critical\""
            + "}]"
            + "}";

    private static final String MANIFEST = "{"
            + "\"format\":\"ngp\","
            + "\"formatVersion\":1,"
            + "\"id\":\"dev.example.hello\","
            + "\"name\":\"Hello NextGram\","
            + "\"version\":\"1.2.3\","
            + "\"versionCode\":12,"
            + "\"kind\":\"code\","
            + "\"api\":1,"
            + "\"platforms\":[\"android\"],"
            + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},"
            + "\"description\":\"A test plugin\","
            + "\"author\":{\"name\":\"Example\"},"
            + "\"license\":\"MIT\","
            + "\"icon\":\"assets/icon.png\","
            + "\"permissions\":[\"ui.settings\"]"
            + "}";

    @Test
    public void indexParserRejectsOrParsesMutatedInput() {
        Random random = new Random(SEED);
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            String input = mutate(INDEX, random);
            try {
                RepositoryIndexParser.parse(input);
            } catch (RepositoryException expected) {
            } catch (Throwable unexpected) {
                fail("Index parser threw " + unexpected + " at iteration " + iteration + ": " + input);
            }
        }
    }

    @Test
    public void revocationParserRejectsOrParsesMutatedInput() {
        Random random = new Random(SEED + 1);
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            String input = mutate(REVOCATIONS, random);
            try {
                RepositoryRevocationParser.parse(input);
            } catch (RepositoryException expected) {
            } catch (Throwable unexpected) {
                fail("Revocation parser threw " + unexpected + " at iteration " + iteration + ": " + input);
            }
        }
    }

    @Test
    public void manifestParserRejectsOrParsesMutatedInput() {
        Random random = new Random(SEED + 2);
        Set<String> entries = new LinkedHashSet<>();
        entries.add("plugin.json");
        entries.add("android/dex/classes.dex");
        entries.add("assets/icon.png");
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            String input = mutate(MANIFEST, random);
            try {
                PluginManifest.parse(input, entries, "13.4.0");
            } catch (PluginFormatException expected) {
            } catch (Throwable unexpected) {
                fail("Manifest parser threw " + unexpected + " at iteration " + iteration + ": " + input);
            }
        }
    }

    private static String mutate(String source, Random random) {
        StringBuilder builder = new StringBuilder(source);
        int operations = 1 + random.nextInt(3);
        for (int operation = 0; operation < operations; operation++) {
            int kind = random.nextInt(3);
            if (kind == 0 && builder.length() > 1) {
                builder.deleteCharAt(random.nextInt(builder.length()));
            } else if (kind == 1) {
                builder.insert(random.nextInt(builder.length() + 1), ALPHABET[random.nextInt(ALPHABET.length)]);
            } else if (builder.length() > 0) {
                builder.setCharAt(random.nextInt(builder.length()), ALPHABET[random.nextInt(ALPHABET.length)]);
            }
        }
        return builder.toString();
    }
}
