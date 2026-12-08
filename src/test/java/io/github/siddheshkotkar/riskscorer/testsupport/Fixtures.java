package io.github.siddheshkotkar.riskscorer.testsupport;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Loads recorded real-world fixtures from {@code src/test/resources/fixtures/prs/<owner>/<repo>/pr-<N>/}
 * (recorded with {@code scripts/record-fixture.sh}).
 */
public final class Fixtures {

    /** Root of recorded PR fixtures on disk (Maven runs tests with the project directory as working dir). */
    public static final Path PRS_ROOT = Path.of("src/test/resources/fixtures/prs");

    public static final String TESTBED = "siddheshkotkar/dependabot-risk-scorer-testbed";

    private Fixtures() {
    }

    /** Raw bytes of a fixture file, e.g. {@code bytes(TESTBED, 9, "webhook-synchronize.json")}. */
    public static byte[] bytes(String repo, int pr, String file) {
        String resource = "/fixtures/prs/" + repo + "/pr-" + pr + "/" + file;
        try (InputStream in = Fixtures.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("No fixture on the classpath: " + resource);
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Every recorded PR directory ({@code .../pr-<N>}), sorted. */
    public static List<Path> allPrDirectories() {
        try (Stream<Path> paths = Files.walk(PRS_ROOT)) {
            return paths.filter(Files::isDirectory)
                    .filter(p -> p.getFileName().toString().matches("pr-\\d+"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
