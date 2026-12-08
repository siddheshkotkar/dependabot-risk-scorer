package io.github.siddheshkotkar.riskscorer.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The few parts of GitHub's {@code pull_request} webhook payload we read (~8 of several hundred fields).
 * <p>
 * Mirrors the JSON shape exactly; {@code ignoreUnknown} means extra or newly added GitHub fields
 * never break parsing. Field meaning: https://docs.github.com/webhooks/webhook-events-and-payloads#pull_request
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PullRequestPayload(
        String action,
        Long number,
        @JsonProperty("pull_request") PullRequest pullRequest,
        Repository repository,
        Installation installation) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PullRequest(String title, User user, Ref head, Ref base) {
    }

    /** {@code user} = who OPENED the PR (not who triggered this event; that is {@code sender}). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record User(String login) {
    }

    /** A branch tip: {@code ref} is the branch name, {@code sha} the exact commit. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Ref(String ref, String sha) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Repository(@JsonProperty("full_name") String fullName) {
    }

    /** Which installation of our App this event belongs to; needed later to get an access token. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Installation(Long id) {
    }
}
