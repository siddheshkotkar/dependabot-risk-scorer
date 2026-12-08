package io.github.siddheshkotkar.riskscorer.webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * The bot's front door: GitHub (via smee.io locally) POSTs every App event here.
 * <p>
 * Rules: verify the signature over the RAW body before anything else, never log the body,
 * and answer fast (GitHub times out after 10 s) — real work will be queued, not done inline.
 */
@RestController
public class GitHubWebhookController {

    private static final Logger log = LoggerFactory.getLogger(GitHubWebhookController.class);

    private final WebhookSignatureVerifier verifier;

    public GitHubWebhookController(WebhookSignatureVerifier verifier) {
        this.verifier = verifier;
    }

    @PostMapping("/webhooks/github")
    public ResponseEntity<Void> receive(
            @RequestHeader(value = "X-GitHub-Event", required = false) String event,
            @RequestHeader(value = "X-GitHub-Delivery", required = false) String deliveryId,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody(required = false) byte[] body) {

        if (!verifier.isValid(body, signature)) {
            log.warn("Rejected webhook: invalid or missing signature (event={}, delivery={})", event, deliveryId);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        log.info("Accepted webhook event={} delivery={} bytes={}", event, deliveryId, body.length);
        // Step 2 will parse the payload and filter to Dependabot pull_request events.
        return ResponseEntity.accepted().build();
    }
}
