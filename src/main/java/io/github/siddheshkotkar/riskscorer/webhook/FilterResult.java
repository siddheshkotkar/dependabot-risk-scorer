package io.github.siddheshkotkar.riskscorer.webhook;

/**
 * Outcome of {@link PullRequestEventFilter}: exactly one of two kinds, each carrying its own data.
 * <p>
 * {@code sealed ... permits} closes the list, so a {@code switch} over a FilterResult is checked by the
 * compiler: adding a third kind later makes every switch that doesn't handle it fail to compile.
 */
public sealed interface FilterResult permits FilterResult.Accepted, FilterResult.Ignored {

    /** A Dependabot PR whose code changed: analyse it. */
    record Accepted(DependabotPullRequest pullRequest) implements FilterResult {
    }

    /** A genuine GitHub event we deliberately skip; {@code reason} is for the log. */
    record Ignored(String reason) implements FilterResult {
    }
}
