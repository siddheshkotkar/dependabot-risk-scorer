package io.github.siddheshkotkar.riskscorer.webhook;

import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Accepted;
import io.github.siddheshkotkar.riskscorer.webhook.FilterResult.Ignored;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static io.github.siddheshkotkar.riskscorer.webhook.TestPayloads.dependabot;
import static io.github.siddheshkotkar.riskscorer.webhook.TestPayloads.pullRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pure unit tests: no Spring, no network — just JSON in, decision out. */
class PullRequestEventFilterTest {

    private final PullRequestEventFilter filter = new PullRequestEventFilter(JsonMapper.builder().build());

    private FilterResult run(String event, String body) {
        return filter.filter(event, body.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void acceptsDependabotSynchronizeAndExtractsAllFields() {
        FilterResult result = run("pull_request", dependabot("synchronize"));

        assertThat(result).isInstanceOf(Accepted.class);
        DependabotPullRequest pr = ((Accepted) result).pullRequest();
        assertThat(pr.repository()).isEqualTo("siddheshkotkar/dependabot-risk-scorer-testbed");
        assertThat(pr.number()).isEqualTo(9);
        assertThat(pr.action()).isEqualTo("synchronize");
        assertThat(pr.title()).isEqualTo(TestPayloads.TITLE);
        assertThat(pr.headSha()).isEqualTo(TestPayloads.HEAD_SHA);
        assertThat(pr.headRef()).isEqualTo("dependabot/maven/com.google.guava-guava-33.8.0-jre");
        assertThat(pr.baseRef()).isEqualTo("main");
        assertThat(pr.installationId()).isEqualTo(188671864L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"opened", "synchronize", "reopened"})
    void acceptsActionsThatChangeCode(String action) {
        assertThat(run("pull_request", dependabot(action))).isInstanceOf(Accepted.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"edited", "closed", "labeled", "assigned", "review_requested"})
    void ignoresActionsThatDoNotChangeCode(String action) {
        assertThat(run("pull_request", dependabot(action)))
                .isEqualTo(new Ignored("action '" + action + "' does not change code"));
    }

    @Test
    void ignoresPullRequestsNotOpenedByDependabot() {
        FilterResult result = run("pull_request", pullRequest("opened", "siddheshkotkar", "siddheshkotkar"));

        assertThat(result).isInstanceOf(Ignored.class);
        assertThat(((Ignored) result).reason()).contains("author 'siddheshkotkar'");
    }

    @Test
    void lookalikeLoginsAreNotDependabot() {
        assertThat(run("pull_request", pullRequest("opened", "dependabot", "dependabot")))
                .isInstanceOf(Ignored.class);
        assertThat(run("pull_request", pullRequest("opened", "Dependabot[bot]", "Dependabot[bot]")))
                .isInstanceOf(Ignored.class);
    }

    @Test
    void humanPushingToADependabotPrStillCounts() {
        // Author is Dependabot, but a human triggered this synchronize by pushing a fix to the branch.
        assertThat(run("pull_request", pullRequest("synchronize", "dependabot[bot]", "siddheshkotkar")))
                .isInstanceOf(Accepted.class);
    }

    @Test
    void ignoresOtherEventsWithoutEvenParsingThem() {
        // Body is not JSON at all: proves non-pull_request events are skipped before parsing.
        assertThat(run("ping", "not json")).isEqualTo(new Ignored("event 'ping' is not a pull_request"));
        assertThat(run("installation", "not json")).isInstanceOf(Ignored.class);
        assertThat(run(null, "not json")).isInstanceOf(Ignored.class);
    }

    @Test
    void rejectsUnreadableJson() {
        assertThatThrownBy(() -> run("pull_request", "{ not json"))
                .isInstanceOf(MalformedWebhookException.class)
                .hasMessageContaining("not valid JSON");
    }

    @Test
    void rejectsDependabotPayloadMissingARequiredField() {
        String noHeadSha = dependabot("opened").replace("\"sha\": \"" + TestPayloads.HEAD_SHA + "\"", "\"sha\": null");

        assertThatThrownBy(() -> run("pull_request", noHeadSha))
                .isInstanceOf(MalformedWebhookException.class)
                .hasMessageContaining("pull_request.head.sha");
    }
}
