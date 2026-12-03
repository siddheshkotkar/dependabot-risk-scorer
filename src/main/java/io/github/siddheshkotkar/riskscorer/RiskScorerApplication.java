package io.github.siddheshkotkar.riskscorer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the Dependabot Risk Scorer GitHub App.
 * <p>
 * {@code @ConfigurationPropertiesScan} finds every {@code @ConfigurationProperties} record
 * (e.g. {@link io.github.siddheshkotkar.riskscorer.github.GitHubAppProperties}) and binds it
 * from {@code application.yml} / environment variables at startup.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RiskScorerApplication {

    public static void main(String[] args) {
        SpringApplication.run(RiskScorerApplication.class, args);
    }
}
