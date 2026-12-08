package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.github.GitHubAppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer test: only the controller + verifier are loaded, requests go through real Spring MVC. */
@WebMvcTest(GitHubWebhookController.class)
@Import(WebhookSignatureVerifier.class)
@EnableConfigurationProperties(GitHubAppProperties.class)
@TestPropertySource(properties = "github.app.webhook-secret=" + GitHubWebhookControllerTest.SECRET)
class GitHubWebhookControllerTest {

    static final String SECRET = "test-webhook-secret";
    private static final String BODY = "{\"action\":\"opened\",\"zen\":\"Keep it logically awesome.\"}";

    @Autowired
    private MockMvc mvc;

    @Test
    void acceptsCorrectlySignedEvent() throws Exception {
        mvc.perform(post("/webhooks/github")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-GitHub-Delivery", "test-delivery-1")
                        .header("X-Hub-Signature-256", sign(BODY))
                        .content(BODY))
                .andExpect(status().isAccepted());
    }

    @Test
    void rejectsUnsignedEvent() throws Exception {
        mvc.perform(post("/webhooks/github")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsEventWhoseBodyWasChangedAfterSigning() throws Exception {
        mvc.perform(post("/webhooks/github")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-Hub-Signature-256", sign(BODY))
                        .content(BODY.replace("opened", "closed")))
                .andExpect(status().isUnauthorized());
    }

    private static String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
