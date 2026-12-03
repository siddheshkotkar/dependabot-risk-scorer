/**
 * Receives GitHub webhooks: verifies the {@code X-Hub-Signature-256} HMAC, filters to
 * {@code pull_request} events opened by {@code dependabot[bot]}, and enqueues an analysis job.
 * <p>Pipeline: entry point (before step 1).
 */
package io.github.siddheshkotkar.riskscorer.webhook;
