# Dependabot Risk Scorer

> Working name — final name TBD.

A GitHub App that comments on Dependabot PRs and tells you **whether the dependency update will break *your* code, and why** — before you merge.

- Dependabot tells you *what* to update.
- Security scanners tell you *why* you should.
- **This tool tells you *what happens* if you do.**

Every Dependabot PR gets two independent signals:

| Signal | Question | Source |
|---|---|---|
| **Urgency** | Should I update soon? | GitHub Advisory Database |
| **Risk** | Will it break if I do? | API diff (japicmp) ∩ your actual usages (JavaParser), explained by an LLM |

## Status

🚧 Early development — v1 targets Java projects (Maven + Gradle) and Dependabot PRs only.

## How it works (planned)

```
Dependabot PR opened
  → parse dependency change (groupId:artifactId, old → new)
  → API diff of old vs new JAR (japicmp)        ┐
  → changelog between versions                  ├ cached per library + versions
  → security advisories fixed by the upgrade    ┘
  → scan the repo for usages of the library (JavaParser)
  → intersect changed APIs with used APIs
  → LLM explains the impact (only citing locations the scanner found)
  → PR comment + risk:low|medium|high label
```

## Tech stack

Java 21 · Spring Boot 4 · Maven · hub4j github-api · japicmp · JavaParser · PostgreSQL + Flyway

## Build & run

Requires **JDK 21**. No Maven install needed — use the wrapper:

```bash
./mvnw verify            # build + tests
cp .env.example .env     # then fill in your GitHub App values
./mvnw spring-boot:run   # starts on http://localhost:8080
```

Test repo with live Dependabot PRs: [dependabot-risk-scorer-testbed](https://github.com/siddheshkotkar/dependabot-risk-scorer-testbed)

## License

[Apache License 2.0](LICENSE)
