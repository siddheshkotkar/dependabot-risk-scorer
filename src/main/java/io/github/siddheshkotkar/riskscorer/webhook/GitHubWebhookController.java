package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Accepted;
import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Ignored;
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
 * Order matters: (1) verify the signature over the RAW body, (2) filter to Dependabot PRs whose code
 * changed, (3) answer fast (GitHub times out after 10 s) — real work will be queued, not done inline.
 * The body is never logged.
 * <p>
 * Responses: 401 bad signature · 400 signed but unreadable · 204 verified, nothing to do · 202 will analyse.
 */
@RestController
public class GitHubWebhookController {

    private static final Logger log = LoggerFactory.getLogger(GitHubWebhookController.class);

    private final WebhookSignatureVerifier verifier;
    private final PullRequestEventFilter filter;

    public GitHubWebhookController(WebhookSignatureVerifier verifier, PullRequestEventFilter filter) {
        this.verifier = verifier;
        this.filter = filter;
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

        FilterResult result;
        try {
            result = filter.filter(event, body);
        } catch (MalformedWebhookException e) {
            log.warn("Malformed webhook (delivery={}): {}", deliveryId, e.getMessage());
            return ResponseEntity.badRequest().build();
        }

        // Exhaustive switch over a sealed type: no default branch needed, and the compiler
        // will flag this switch if a new FilterResult kind is ever added.
        return switch (result) {
            case Accepted(DependabotPullRequest pr) -> {
                log.info("Dependabot PR {}#{} {} head={} \"{}\" (installation={}, delivery={})",
                        pr.repository(), pr.number(), pr.action(), pr.headSha().substring(0, 7),
                        pr.title(), pr.installationId(), deliveryId);
                // Later: enqueue an analysis job here (jobs/ package).
                yield ResponseEntity.accepted().build();
            }
            case Ignored(String reason) -> {
                log.info("Ignored webhook (delivery={}): {}", deliveryId, reason);
                yield ResponseEntity.noContent().build();
            }
        };
    }
}
