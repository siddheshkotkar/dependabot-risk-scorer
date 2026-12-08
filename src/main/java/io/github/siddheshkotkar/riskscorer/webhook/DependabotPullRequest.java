package io.github.siddheshkotkar.riskscorer.webhook;

/**
 * A Dependabot PR event worth analysing — the clean hand-off from the webhook layer to the pipeline.
 * Unlike {@link PullRequestPayload} (which mirrors GitHub's JSON), every field here is guaranteed non-null.
 *
 * @param repository     "owner/name", e.g. siddheshkotkar/dependabot-risk-scorer-testbed
 * @param number         PR number
 * @param action         opened | synchronize | reopened
 * @param title          e.g. "Bump com.google.guava:guava from 31.1-jre to 33.8.0-jre"
 * @param headSha        exact commit to analyse (the dedupe key together with repository + number)
 * @param headRef        PR branch, e.g. dependabot/maven/com.google.guava-guava-33.8.0-jre
 * @param baseRef        target branch, e.g. main
 * @param installationId our App's installation on that account; used to obtain an access token
 */
public record DependabotPullRequest(
        String repository,
        long number,
        String action,
        String title,
        String headSha,
        String headRef,
        String baseRef,
        long installationId) {
}
