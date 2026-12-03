/**
 * Downloads the old and new library JARs from Maven Central and runs japicmp to produce a
 * normalized list of removed / changed / deprecated APIs. Cached per artifact + version pair.
 * <p>Pipeline: step 2a.
 */
package io.github.siddheshkotkar.riskscorer.apidiff;
