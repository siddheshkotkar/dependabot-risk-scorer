package io.github.siddheshkotkar.riskscorer.testsupport;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the fixture set itself: every recorded PR must be complete and its hand-written
 * expected.json well-formed, so later tests (dependency parser, evaluation) can rely on it.
 */
class FixtureLayoutTest {

    private static final Set<String> DECLARED_AS = Set.of("dependency", "bom-import", "build-plugin", "maven-wrapper");

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void thereAreRecordedPrs() {
        assertThat(Fixtures.allPrDirectories()).hasSizeGreaterThanOrEqualTo(9);
    }

    @Test
    void everyPrHasRequiredFilesAndAConsistentExpectedAnswer() throws Exception {
        for (Path dir : Fixtures.allPrDirectories()) {
            assertThat(dir.resolve("pull-request.json")).as("%s pull-request.json", dir).isRegularFile();
            assertThat(dir.resolve("pr.diff")).as("%s pr.diff", dir).isRegularFile();
            assertThat(dir.resolve("expected.json")).as("%s expected.json", dir).isRegularFile();

            JsonNode pr = json.readTree(dir.resolve("pull-request.json").toFile());
            JsonNode expected = json.readTree(dir.resolve("expected.json").toFile());
            int number = Integer.parseInt(dir.getFileName().toString().substring("pr-".length()));

            assertThat(pr.get("number").asInt()).as("%s number", dir).isEqualTo(number);
            assertThat(pr.get("user").get("login").asString()).as("%s author", dir).isEqualTo("dependabot[bot]");
            assertThat(expected.get("pr").asInt()).as("%s expected.pr", dir).isEqualTo(number);
            assertThat(expected.has("analyse")).as("%s expected.analyse", dir).isTrue();

            List<JsonNode> changes = expected.get("changes").valueStream().toList();
            assertThat(changes).as("%s expected.changes", dir).isNotEmpty();
            String diff = Files.readString(dir.resolve("pr.diff"));
            for (JsonNode change : changes) {
                for (String field : List.of("groupId", "artifactId", "fromVersion", "toVersion", "declaredAs")) {
                    assertThat(change.hasNonNull(field)).as("%s change.%s", dir, field).isTrue();
                }
                assertThat(DECLARED_AS).as("%s declaredAs", dir).contains(change.get("declaredAs").asString());
                // The answer must be grounded in the real diff: both versions appear in it.
                assertThat(diff).as("%s diff mentions old version", dir).contains(change.get("fromVersion").asString());
                assertThat(diff).as("%s diff mentions new version", dir).contains(change.get("toVersion").asString());
            }
        }
    }
}
