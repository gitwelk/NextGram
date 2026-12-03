package dev.nextgram.plugin.repository;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;

public class RepositoryTrustTest {

    private static final byte[] INDEX = "{\"format\":\"ngp-index\"}".getBytes(StandardCharsets.UTF_8);

    @Test
    public void acceptsValidSignature() throws Exception {
        KeyPair keyPair = keyPair();
        RepositoryTrust trust = RepositoryTrust.of(keyPair.getPublic());
        RepositoryTrust.Decision decision = trust.decide(INDEX, sign(keyPair, INDEX), false);
        assertTrue(decision.verified());
        assertFalse(decision.unsigned());
    }

    @Test
    public void rejectsTamperedIndex() throws Exception {
        KeyPair keyPair = keyPair();
        RepositoryTrust trust = RepositoryTrust.of(keyPair.getPublic());
        byte[] signature = sign(keyPair, INDEX);
        byte[] tampered = "{\"format\":\"other\"}".getBytes(StandardCharsets.UTF_8);
        assertCode(RepositoryException.E_SIGNATURE, trust, tampered, signature, false);
    }

    @Test
    public void rejectsSignatureFromAnotherKey() throws Exception {
        RepositoryTrust trust = RepositoryTrust.of(keyPair().getPublic());
        byte[] signature = sign(keyPair(), INDEX);
        assertCode(RepositoryException.E_SIGNATURE, trust, INDEX, signature, false);
    }

    @Test
    public void rejectsMalformedSignature() throws Exception {
        RepositoryTrust trust = RepositoryTrust.of(keyPair().getPublic());
        assertCode(
                RepositoryException.E_SIGNATURE,
                trust,
                INDEX,
                "not base64".getBytes(StandardCharsets.US_ASCII),
                false
        );
    }

    @Test
    public void unsignedIsAcceptedOnlyInDeveloperMode() throws Exception {
        RepositoryTrust trust = RepositoryTrust.of(keyPair().getPublic());
        RepositoryTrust.Decision decision = trust.decide(INDEX, null, true);
        assertTrue(decision.unsigned());
        assertFalse(decision.verified());
        assertCode(RepositoryException.E_SIGNATURE, trust, INDEX, null, false);
    }

    @Test
    public void missingKeyReportsNotConfigured() throws Exception {
        KeyPair keyPair = keyPair();
        RepositoryTrust trust = RepositoryTrust.unconfigured();
        assertFalse(trust.isConfigured());
        assertTrue(trust.decide(INDEX, null, true).unsigned());
        assertCode(RepositoryException.E_NOT_CONFIGURED, trust, INDEX, null, false);
        assertCode(RepositoryException.E_NOT_CONFIGURED, trust, INDEX, sign(keyPair, INDEX), true);
    }

    @Test
    public void pinnedKeyIsConfigured() {
        assertTrue(RepositoryTrust.pinned().isConfigured());
    }

    @Test
    public void acceptsBase64PublicKey() throws Exception {
        KeyPair keyPair = keyPair();
        String encoded = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        RepositoryTrust trust = RepositoryTrust.ofBase64(encoded);
        assertTrue(trust.isConfigured());
        assertTrue(trust.decide(INDEX, sign(keyPair, INDEX), false).verified());
    }

    private static KeyPair keyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(256);
        return generator.generateKeyPair();
    }

    private static byte[] sign(KeyPair keyPair, byte[] data) throws Exception {
        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(keyPair.getPrivate());
        signer.update(data);
        return Base64.getEncoder().encode(signer.sign());
    }

    private void assertCode(String expected, RepositoryTrust trust, byte[] index, byte[] signature,
                            boolean developerMode) {
        try {
            trust.decide(index, signature, developerMode);
            fail("Expected RepositoryException " + expected);
        } catch (RepositoryException exception) {
            org.junit.Assert.assertEquals(expected, exception.code());
        }
    }
}
