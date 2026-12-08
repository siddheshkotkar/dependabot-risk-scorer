package io.github.siddheshkotkar.riskscorer.github;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of our registered GitHub App, bound from the {@code github.app.*} keys in
 * {@code application.yml} (which in turn read environment variables / the local {@code .env} file).
 *
 * @param appId          numeric App ID shown on the GitHub App settings page; used as the JWT issuer
 * @param privateKeyPath path to the App's private key (.pem) on disk; NEVER inside the repo
 * @param webhookSecret  shared secret used to verify the {@code X-Hub-Signature-256} header of webhooks
 *
 * <p>The webhook secret is enforced by {@code WebhookSignatureVerifier} (the app refuses to start
 * without it). App ID and key path are enforced once GitHub API calls are added.
 */
@ConfigurationProperties(prefix = "github.app")
public record GitHubAppProperties(
        Long appId,
        String privateKeyPath,
        String webhookSecret) {

    /** True once all three values are filled in. */
    public boolean isConfigured() {
        return appId != null
                && privateKeyPath != null && !privateKeyPath.isBlank()
                && webhookSecret != null && !webhookSecret.isBlank();
    }

    /** Never print the secret, even by accident in logs. */
    @Override
    public String toString() {
        return "GitHubAppProperties[appId=" + appId
                + ", privateKeyPath=" + privateKeyPath
                + ", webhookSecret=" + (webhookSecret == null || webhookSecret.isBlank() ? "<unset>" : "<redacted>") + "]";
    }
}
