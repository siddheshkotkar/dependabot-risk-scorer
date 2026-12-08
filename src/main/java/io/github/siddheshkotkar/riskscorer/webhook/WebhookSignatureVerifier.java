package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.github.GitHubAppProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Verifies that a webhook really came from GitHub.
 * <p>
 * GitHub computes {@code HMAC-SHA256(webhookSecret, rawBody)} and sends it as
 * {@code X-Hub-Signature-256: sha256=<64 hex chars>}. We recompute it over the exact bytes
 * we received and compare in constant time.
 *
 * @see <a href="https://docs.github.com/webhooks/using-webhooks/validating-webhook-deliveries">GitHub docs</a>
 */
@Component
public class WebhookSignatureVerifier {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "sha256=";

    private final SecretKeySpec key;

    /** The constructor Spring uses (marked explicitly because the class has two). */
    @Autowired
    public WebhookSignatureVerifier(GitHubAppProperties properties) {
        this(properties.webhookSecret());
    }

    /** For unit tests: build directly from a secret, no Spring needed. */
    WebhookSignatureVerifier(String webhookSecret) {
        // Fail closed: never run with signature checking silently disabled.
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new IllegalStateException(
                    "github.app.webhook-secret is not set (GITHUB_WEBHOOK_SECRET). Refusing to start without it.");
        }
        this.key = new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /**
     * @param rawBody         the request body exactly as received (never re-serialized JSON)
     * @param signatureHeader value of {@code X-Hub-Signature-256}, may be null
     * @return true only if the header is present, well-formed and matches
     */
    public boolean isValid(byte[] rawBody, String signatureHeader) {
        if (rawBody == null || signatureHeader == null || !signatureHeader.startsWith(PREFIX)) {
            return false;
        }
        byte[] received;
        try {
            received = HexFormat.of().parseHex(signatureHeader.substring(PREFIX.length()));
        } catch (IllegalArgumentException notHex) {
            return false;
        }
        // Constant-time comparison: does not stop at the first differing byte (prevents timing attacks).
        return MessageDigest.isEqual(hmac(rawBody), received);
    }

    private byte[] hmac(byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM); // Mac is not thread-safe, so one per call
            mac.init(key);
            return mac.doFinal(body);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e); // every JDK ships it
        }
    }
}
