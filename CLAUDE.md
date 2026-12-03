# CLAUDE.md — Dependabot Risk Scorer

> Working name: **Dependabot Risk Scorer** (final name TBD — update here when chosen)

## What this project is

A GitHub App that comments on Dependabot PRs and tells the team **whether the dependency update will break *their* code, and why** — before they merge.

- Dependabot tells you *what* to update. Security scanners tell you *why* you should. **This tool tells you *what happens* if you do.**
- It is NOT a vulnerability detector. Vulnerability/CVE data is only used as an extra "urgency" signal.
- Every PR gets two independent signals:
  - **Urgency** — should I update soon? (from GitHub Advisory Database)
  - **Risk** — will it break if I do? (our core product)

This is a personal side project, built publicly on GitHub as a portfolio piece, with the aim of real users and possible scaling later.

## How to work with me (learning mode)

I need to understand and explain every part of this project in interviews. So for every step:

- **Before** doing a step: explain in plain words what we are about to do and **why** (what problem it solves, alternatives considered, why this choice).
- **After** doing it: summarise what was created/changed, walk through the important code (classes, key methods, config), and explain how it fits into the overall pipeline.
- Explain any new concept, library, or tool the first time it appears (e.g. GitHub App vs OAuth App, webhooks, JWT/installation tokens, japicmp, JavaParser symbol solver).
- Work in **small steps** and pause after each one so I can ask questions before moving on. Don't chain many steps silently.
- At the end of each session: give a short "interview recap" — what we built today, key design decisions, and 3–5 questions an interviewer might ask about it, with answers.

## Hard rules

- **No employer code, data, or internal knowledge** anywhere in this repo. Test only on personal and public open-source repos.
- **Stay in v1 scope** (below). New ideas go into `IDEAS.md`, not into code.
- **Deterministic facts first, LLM second.** The LLM never invents facts about the user's code — it may only reference code locations the usage scanner actually found.
- GitHub App permissions stay minimal: contents **read-only**, pull requests **read & write**, issues **write** (labels only).
- Never log or persist user source code beyond what is needed for a single analysis run.

## Tech stack (v1)

| Area | Choice |
|---|---|
| Language / framework | Java 21, Spring Boot 4.x (3.x lost free OSS support on 2026-06-30), Maven (via `./mvnw`) |
| GitHub integration | GitHub App (JWT → installation token); `org.kohsuke:github-api` (hub4j) |
| API diffing | `japicmp` (compare old vs new JAR from Maven Central) |
| Code analysis | `JavaParser` + `JavaSymbolSolver` (library JAR on the solver classpath) |
| Security data | GitHub Advisory Database API |
| LLM | Called via Spring AI or a plain HTTP client; strict JSON output, validated in code |
| Database | PostgreSQL + Flyway migrations |
| Async work | v1: Spring `@Async` + DB-backed job table. Redis/RabbitMQ only if needed later |
| Testing | JUnit 5, Testcontainers (Postgres), recorded webhook payloads as fixtures |
| Deploy | Docker → Railway / Fly.io / small VPS |
| Local webhooks | smee.io forwarding to localhost |

## Pipeline

```
Dependabot PR opened (webhook)
  → [1] Parse PR: groupId:artifactId, oldVersion → newVersion (pom.xml / build.gradle diff + PR title)
  → [2a] API diff: download both JARs, run japicmp → removed / changed / deprecated APIs   (cached per artifact+versions)
  → [2b] Changelog: map artifact → GitHub repo (POM <scm>), fetch Releases + CHANGELOG.md, keep only sections between versions   (cached)
  → [2c] Advisories: CVEs fixed by this upgrade   (cached)
  → [3] Usage scan: shallow-clone PR branch, find usages of the library's classes/methods with file:line
  → [4] Intersect: changed APIs ∩ used APIs
  → [5] LLM reasoning: inputs = intersections + relevant changelog chunks + code snippets
        output JSON = { risk, urgency, items[{title, explanation, locations[], fix}], sources[] }
  → [6] Validate JSON + guardrails (locations must exist in scanner output)
  → [7] Post markdown PR comment + label risk:low|medium|high
```

Steps 2a/2b/2c depend only on the library + versions → computed once and cached for all repos. Steps 3–7 are per repo.

## Suggested package layout

```
src/main/java/<base>/
  webhook/      # webhook controller, signature verification, event filtering (dependabot[bot] only)
  github/       # GitHub App auth, API client wrappers, cloning, commenting, labels
  depchange/    # extract dependency change from PR (Maven + Gradle)
  apidiff/      # Maven Central download + japicmp → normalized ApiChange list
  usage/        # JavaParser-based usage scanner → Usage(file, line, symbol)
  changelog/    # release notes / CHANGELOG fetching and version-range slicing
  advisory/     # GitHub Advisory lookups
  reasoning/    # prompt building, LLM call, JSON schema validation, guardrails
  report/       # markdown comment rendering, label selection
  jobs/         # async job queue, retries, status
  store/        # entities, repositories, caches
```

## v1 scope

- Java only: Maven + Gradle (incl. multi-module, version catalogs, BOM-managed versions)
- Dependabot PRs only
- PR comment + risk label
- Changelog from GitHub Releases + CHANGELOG files
- Security urgency from GitHub Advisory Database

## NOT in v1 (do not build yet)

- npm / Python ecosystems
- Renovate PR support
- Web dashboard
- Auto-fix PRs
- Slack / email notifications, org policies, paid tier

## Build plan (~10–12 hrs/week)

- [ ] **Week 0 — Setup:** repo + license, register GitHub App, smee.io, test repo with old Jackson/Guava/Commons versions and Dependabot enabled, LLM key with spend limit
- [ ] **Week 1 — Bot skeleton:** receive + verify `pull_request.opened`, filter `dependabot[bot]`, parse dependency change, post placeholder comment. Save 20–30 real Dependabot PRs from public repos as fixtures
- [ ] **Week 2 — API diff engine:** Maven Central download, japicmp, normalized change list, Postgres cache
- [ ] **Week 3 — Usage scanner (hardest):** shallow clone, JavaParser + symbol solver, usages with file:line, intersect with API diff. Fallback if resolution is messy: import + method-name matching first
- [ ] **Week 4 — Changelog + advisories:** artifact → GitHub repo mapping, release notes slicing by version, Advisory lookups
- [ ] **Week 5 — LLM reasoning + real comment:** prompt, strict JSON, validation, guardrails, markdown comment, labels, async processing
- [ ] **Week 6 — Hardening + deploy:** retries, rate limits, timeouts, per-PR LLM cost logging, Docker deploy, install on personal/friends' repos, build-tool edge cases
- [ ] **Week 7 — Evaluation:** 200–400 historical Dependabot PRs from public Java repos; auto-label "breaking" if CI failed, PR reverted, or a follow-up commit within 7 days touched code using the library; measure precision/recall; iterate and keep a before/after table in `eval/RESULTS.md`
- [ ] **Week 8 — Launch:** README with demo GIF + architecture + eval numbers, landing page, data blog post ("I analysed N Dependabot PRs…"), Show HN / r/java / LinkedIn / dev.to, GitHub Marketplace listing

## Conventions

- Keep the core engine (steps 1–4) **fully testable without any LLM or network** — use fixtures.
- Every external call (GitHub, Maven Central, LLM) goes behind an interface so it can be mocked.
- Prompts live in versioned files under `src/main/resources/prompts/`, not inline strings.
- Log LLM token usage and cost per analysis.
- Commit small and often; the public commit history is part of the showcase.

## Commands

Requires JDK 21. On this machine the default `java` is 17, so set `JAVA_HOME` first:

```
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
./mvnw clean verify       # build + tests (enforcer fails fast on Java < 21)
./mvnw spring-boot:run    # run locally on :8080; reads secrets from git-ignored .env (see .env.example)
```

Test repo (Dependabot PR source): https://github.com/siddheshkotkar/dependabot-risk-scorer-testbed — local copy in `../dependabot-risk-scorer-testbed`, Java 17.
