package io.github.siddheshkotkar.riskscorer.webhook;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookSignatureVerifierTest {

    // Official test vector from GitHub's "Validating webhook deliveries" docs.
    private static final String SECRET = "It's a Secret to Everybody";
    private static final byte[] PAYLOAD = "Hello, World!".getBytes(StandardCharsets.UTF_8);
    private static final String SIGNATURE = "sha256=757107ea0eb2509fc211221cce984b8a37570b6d7586c22c46f4379c8b043e17";

    private final WebhookSignatureVerifier verifier = new WebhookSignatureVerifier(SECRET);

    @Test
    void acceptsGitHubsOfficialTestVector() {
        assertThat(verifier.isValid(PAYLOAD, SIGNATURE)).isTrue();
    }

    @Test
    void rejectsTamperedBody() {
        byte[] tampered = "Hello, World?".getBytes(StandardCharsets.UTF_8);
        assertThat(verifier.isValid(tampered, SIGNATURE)).isFalse();
    }

    @Test
    void rejectsSignatureMadeWithAnotherSecret() {
        WebhookSignatureVerifier other = new WebhookSignatureVerifier("some other secret");
        assertThat(other.isValid(PAYLOAD, SIGNATURE)).isFalse();
    }

    @Test
    void rejectsMissingOrMalformedHeaders() {
        assertThat(verifier.isValid(PAYLOAD, null)).isFalse();
        assertThat(verifier.isValid(PAYLOAD, "")).isFalse();
        assertThat(verifier.isValid(PAYLOAD, SIGNATURE.substring("sha256=".length()))).isFalse(); // no prefix
        assertThat(verifier.isValid(PAYLOAD, "sha1=757107ea0eb2509fc211221cce984b8a")).isFalse(); // old algorithm
        assertThat(verifier.isValid(PAYLOAD, "sha256=not-hex")).isFalse();
        assertThat(verifier.isValid(PAYLOAD, "sha256=757107")).isFalse(); // truncated
        assertThat(verifier.isValid(null, SIGNATURE)).isFalse();
    }

    @Test
    void refusesToStartWithoutASecret() {
        assertThatThrownBy(() -> new WebhookSignatureVerifier(""))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GITHUB_WEBHOOK_SECRET");
        assertThatThrownBy(() -> new WebhookSignatureVerifier((String) null))
                .isInstanceOf(IllegalStateException.class);
    }
}
