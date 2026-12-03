/**
 * Maps an artifact to its GitHub repo (POM {@code <scm>}), fetches Releases and CHANGELOG files,
 * and keeps only the sections between the old and new versions. Cached.
 * <p>Pipeline: step 2b.
 */
package io.github.siddheshkotkar.riskscorer.changelog;
