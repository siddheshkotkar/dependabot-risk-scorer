package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Accepted;
import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Ignored;
import io.github.siddheshkotkar.riskscorer.webhook.PullRequestPayload.PullRequest;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;

/**
 * Decides whether a (signature-verified) webhook is a Dependabot PR worth analysing.
 * <p>
 * Rules, in order:
 * <ol>
 *   <li>event is {@code pull_request} — skips ping, installation, ... (without even parsing them)</li>
 *   <li>action changes code: opened / synchronize / reopened — skips edited, labeled, closed, ...</li>
 *   <li>the PR's AUTHOR is {@code dependabot[bot]} — not the sender, so a human pushing a fix onto a
 *       Dependabot branch still counts. GitHub logins cannot contain '[' or ']', so no human can match.</li>
 * </ol>
 */
@Component
public class PullRequestEventFilter {

    static final String DEPENDABOT_LOGIN = "dependabot[bot]";
    static final Set<String> ANALYSED_ACTIONS = Set.of("opened", "synchronize", "reopened");

    private final JsonMapper jsonMapper;

    public PullRequestEventFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * @param event value of the {@code X-GitHub-Event} header
     * @param body  raw request body
     * @throws MalformedWebhookException if it is a pull_request event we cannot read
     */
    public FilterResult filter(String event, byte[] body) {
        if (!"pull_request".equals(event)) {
            return new Ignored("event '" + event + "' is not a pull_request");
        }

        PullRequestPayload payload = parse(body);

        if (!ANALYSED_ACTIONS.contains(payload.action())) {
            return new Ignored("action '" + payload.action() + "' does not change code");
        }

        PullRequest pr = require(payload.pullRequest(), "pull_request");
        String author = pr.user() == null ? null : pr.user().login();
        if (!DEPENDABOT_LOGIN.equals(author)) {
            return new Ignored("PR #" + payload.number() + " author '" + author + "' is not " + DEPENDABOT_LOGIN);
        }

        return new Accepted(new DependabotPullRequest(
                require(payload.repository(), "repository").fullName(),
                require(payload.number(), "number"),
                payload.action(),
                require(pr.title(), "pull_request.title"),
                require(require(pr.head(), "pull_request.head").sha(), "pull_request.head.sha"),
                require(pr.head().ref(), "pull_request.head.ref"),
                require(require(pr.base(), "pull_request.base").ref(), "pull_request.base.ref"),
                require(require(payload.installation(), "installation").id(), "installation.id")));
    }

    private PullRequestPayload parse(byte[] body) {
        try {
            return jsonMapper.readValue(body, PullRequestPayload.class);
        } catch (JacksonException e) {
            throw new MalformedWebhookException("pull_request payload is not valid JSON", e);
        }
    }

    private static <T> T require(T value, String field) {
        if (value == null) {
            throw new MalformedWebhookException("pull_request payload is missing '" + field + "'");
        }
        return value;
    }
}
