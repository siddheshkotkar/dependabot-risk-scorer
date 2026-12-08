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
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static io.github.siddheshkotkar.riskscorer.webhook.TestPayloads.dependabot;
import static io.github.siddheshkotkar.riskscorer.webhook.TestPayloads.pullRequest;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer test: controller + verifier + filter, requests go through real Spring MVC (no network). */
@WebMvcTest(GitHubWebhookController.class)
@Import({WebhookSignatureVerifier.class, PullRequestEventFilter.class})
@EnableConfigurationProperties(GitHubAppProperties.class)
@TestPropertySource(properties = "github.app.webhook-secret=" + GitHubWebhookControllerTest.SECRET)
class GitHubWebhookControllerTest {

    static final String SECRET = "test-webhook-secret";

    @Autowired
    private MockMvc mvc;

    @Test
    void dependabotPrThatChangedCodeIsAccepted() throws Exception {
        send("pull_request", dependabot("synchronize"), sign(dependabot("synchronize")))
                .andExpect(status().isAccepted());                       // 202
    }

    @Test
    void editedDependabotPrIsIgnored() throws Exception {
        send("pull_request", dependabot("edited"), sign(dependabot("edited")))
                .andExpect(status().isNoContent());                      // 204
    }

    @Test
    void humanPrIsIgnored() throws Exception {
        String body = pullRequest("opened", "siddheshkotkar", "siddheshkotkar");
        send("pull_request", body, sign(body))
                .andExpect(status().isNoContent());                      // 204
    }

    @Test
    void pingIsIgnored() throws Exception {
        String body = "{\"zen\":\"Keep it logically awesome.\",\"hook_id\":1}";
        send("ping", body, sign(body))
                .andExpect(status().isNoContent());                      // 204
    }

    @Test
    void signedButUnreadablePayloadIsBadRequest() throws Exception {
        String body = "{ not json";
        send("pull_request", body, sign(body))
                .andExpect(status().isBadRequest());                     // 400
    }

    @Test
    void unsignedEventIsRejected() throws Exception {
        send("pull_request", dependabot("opened"), null)
                .andExpect(status().isUnauthorized());                   // 401
    }

    @Test
    void eventWhoseBodyWasChangedAfterSigningIsRejected() throws Exception {
        String signedFor = dependabot("edited");
        send("pull_request", dependabot("opened"), sign(signedFor))     // attacker flips edited → opened
                .andExpect(status().isUnauthorized());                   // 401
    }

    private ResultActions send(String event, String body, String signature) throws Exception {
        var request = post("/webhooks/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-GitHub-Event", event)
                .header("X-GitHub-Delivery", "test-delivery")
                .content(body);
        if (signature != null) {
            request.header("X-Hub-Signature-256", signature);
        }
        return mvc.perform(request);
    }

    private static String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
