package dev.nextgram.plugin.repository;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class RepositoryTrust {

    public static final String PINNED_PUBLIC_KEY =
            "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEpvbw2/OmFOsUleoaMqnN0q3H246ukehOboODgBah2D/ZcU3NyvC3USS2b9GqhJtFXmorZao9FTs4Iz/tVrJSKQ==";
    private static final int MAX_SIGNATURE_SIZE = 16 * 1024;

    private final PublicKey key;

    private RepositoryTrust(PublicKey key) {
        this.key = key;
    }

    public static RepositoryTrust pinned() {
        if (PINNED_PUBLIC_KEY.isEmpty()) {
            return unconfigured();
        }
        try {
            return ofBase64(PINNED_PUBLIC_KEY);
        } catch (RepositoryException error) {
            return unconfigured();
        }
    }

    static RepositoryTrust unconfigured() {
        return new RepositoryTrust(null);
    }

    public static RepositoryTrust of(PublicKey key) throws RepositoryException {
        validateKey(key);
        return new RepositoryTrust(key);
    }

    public static RepositoryTrust ofBase64(String encoded) throws RepositoryException {
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded.trim());
            PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(bytes));
            validateKey(key);
            return new RepositoryTrust(key);
        } catch (GeneralSecurityException | IllegalArgumentException error) {
            throw new RepositoryException(
                    RepositoryException.E_NOT_CONFIGURED,
                    "Invalid repository public key",
                    error
            );
        }
    }

    public boolean isConfigured() {
        return key != null;
    }

    public Decision decide(byte[] index, byte[] signature, boolean developerMode)
            throws RepositoryException {
        if (index == null) {
            throw new RepositoryException(
                    RepositoryException.E_SIGNATURE,
                    "Repository index is missing"
            );
        }
        String signatureText = signatureText(signature);
        if (!isConfigured()) {
            if (signatureText == null && developerMode) {
                return Decision.unsignedAccepted();
            }
            throw new RepositoryException(
                    RepositoryException.E_NOT_CONFIGURED,
                    "Repository is not configured"
            );
        }
        if (signatureText == null) {
            if (developerMode) {
                return Decision.unsignedAccepted();
            }
            throw new RepositoryException(
                    RepositoryException.E_SIGNATURE,
                    "Repository index is not signed"
            );
        }
        byte[] signatureBytes;
        try {
            signatureBytes = Base64.getDecoder().decode(signatureText);
        } catch (IllegalArgumentException error) {
            throw new RepositoryException(
                    RepositoryException.E_SIGNATURE,
                    "Repository signature is not valid base64",
                    error
            );
        }
        if (!verify(index, signatureBytes)) {
            throw new RepositoryException(
                    RepositoryException.E_SIGNATURE,
                    "Repository signature is invalid"
            );
        }
        return Decision.verifiedAccepted();
    }

    private boolean verify(byte[] index, byte[] signature) {
        try {
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(key);
            verifier.update(index);
            return verifier.verify(signature);
        } catch (GeneralSecurityException error) {
            return false;
        }
    }

    private static String signatureText(byte[] signature) throws RepositoryException {
        if (signature == null) {
            return null;
        }
        if (signature.length > MAX_SIGNATURE_SIZE) {
            throw new RepositoryException(
                    RepositoryException.E_SIGNATURE,
                    "Repository signature is too large"
            );
        }
        String text = new String(signature, StandardCharsets.US_ASCII).trim();
        return text.isEmpty() ? null : text;
    }

    private static void validateKey(PublicKey key) throws RepositoryException {
        if (!(key instanceof ECPublicKey)) {
            throw new RepositoryException(
                    RepositoryException.E_NOT_CONFIGURED,
                    "Repository key must be an EC public key"
            );
        }
        ECPublicKey ecKey = (ECPublicKey) key;
        int fieldSize = ecKey.getParams().getCurve().getField().getFieldSize();
        if (fieldSize != 256) {
            throw new RepositoryException(
                    RepositoryException.E_NOT_CONFIGURED,
                    "Repository key must use P-256"
            );
        }
    }

    public static final class Decision {

        private final boolean verified;

        private Decision(boolean verified) {
            this.verified = verified;
        }

        static Decision verifiedAccepted() {
            return new Decision(true);
        }

        static Decision unsignedAccepted() {
            return new Decision(false);
        }

        public boolean verified() {
            return verified;
        }

        public boolean unsigned() {
            return !verified;
        }
    }
}
