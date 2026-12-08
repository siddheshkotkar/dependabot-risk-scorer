package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Accepted;
import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Ignored;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static io.github.siddheshkotkar.riskscorer.testsupport.Fixtures.TESTBED;
import static io.github.siddheshkotkar.riskscorer.testsupport.Fixtures.bytes;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The filter against REAL webhook payloads that GitHub delivered to our App for testbed PR #9
 * (recorded 2026-12-08 when Dependabot recreated the PR).
 */
class RealWebhookFixturesTest {

    private final PullRequestEventFilter filter = new PullRequestEventFilter(JsonMapper.builder().build());

    @Test
    void realSynchronizeEventIsAcceptedWithExactFields() {
        FilterResult result = filter.filter("pull_request", bytes(TESTBED, 9, "webhook-synchronize.json"));

        assertThat(result).isEqualTo(new Accepted(new DependabotPullRequest(
                "siddheshkotkar/dependabot-risk-scorer-testbed",
                9,
                "synchronize",
                "Bump com.google.guava:guava from 31.1-jre to 33.8.0-jre",
                "1b1c6f617ac3cc0a674d784d9d34c3c985515738",
                "dependabot/maven/com.google.guava-guava-33.8.0-jre",
                "main",
                188671864L)));
    }

    @Test
    void realEditedEventIsIgnored() {
        FilterResult result = filter.filter("pull_request", bytes(TESTBED, 9, "webhook-edited.json"));

        assertThat(result).isEqualTo(new Ignored("action 'edited' does not change code"));
    }

    @Test
    void webhookAndApiSnapshotAgreeOnTheHeadCommit() {
        // Two independent recordings of the same PR must describe the same commit.
        var json = JsonMapper.builder().build();
        String fromApi = json.readTree(bytes(TESTBED, 9, "pull-request.json")).get("head").get("sha").asString();
        String fromWebhook = json.readTree(bytes(TESTBED, 9, "webhook-synchronize.json"))
                .get("pull_request").get("head").get("sha").asString();

        assertThat(fromWebhook).isEqualTo(fromApi);
    }
}
