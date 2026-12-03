package io.github.siddheshkotkar.riskscorer;

import io.github.siddheshkotkar.riskscorer.github.GitHubAppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/** Smoke test: the Spring context starts and config properties bind. */
@SpringBootTest(properties = {
        "github.app.app-id=12345",
        "github.app.private-key-path=/tmp/test-key.pem",
        "github.app.webhook-secret=test-secret"
})
class RiskScorerApplicationTest {

    @Autowired
    private GitHubAppProperties props;

    @Test
    void contextLoadsAndBindsGitHubAppProperties() {
        assertThat(props.appId()).isEqualTo(12345L);
        assertThat(props.isConfigured()).isTrue();
        assertThat(props.toString()).doesNotContain("test-secret");
    }
}
