package io.github.siddheshkotkar.riskscorer.webhook;

/**
 * Hand-built pull_request payloads with the same shape as a real GitHub delivery (inspected from a real
 * synchronize event on the testbed), trimmed to the fields we read plus a few we ignore.
 * Week 1 step 3 adds recorded real payloads as fixtures alongside these.
 */
final class TestPayloads {

    static final String HEAD_SHA = "1b1c6f6e2d1c4f0a9b8e7d6c5b4a39281706f5e4";
    static final String TITLE = "Bump com.google.guava:guava from 31.1-jre to 33.8.0-jre";

    private TestPayloads() {
    }

    static String pullRequest(String action, String author, String sender) {
        return """
                {
                  "action": "%s",
                  "number": 9,
                  "pull_request": {
                    "number": 9,
                    "state": "open",
                    "title": "%s",
                    "body": "Bumps guava from 31.1-jre to 33.8.0-jre. Release notes ...",
                    "user": { "login": "%s", "type": "Bot" },
                    "head": { "ref": "dependabot/maven/com.google.guava-guava-33.8.0-jre", "sha": "%s" },
                    "base": { "ref": "main", "sha": "0000000000000000000000000000000000000000" },
                    "draft": false
                  },
                  "repository": { "full_name": "siddheshkotkar/dependabot-risk-scorer-testbed", "private": false },
                  "installation": { "id": 188671864, "node_id": "MDIz..." },
                  "sender": { "login": "%s" }
                }
                """.formatted(action, TITLE, author, HEAD_SHA, sender);
    }

    static String dependabot(String action) {
        return pullRequest(action, "dependabot[bot]", "dependabot[bot]");
    }
}
