/**
 * Builds the LLM prompt from deterministic facts, calls the LLM, validates its strict JSON output
 * and applies guardrails (every cited location must exist in the usage scanner output).
 * <p>Pipeline: steps 5 and 6.
 */
package io.github.siddheshkotkar.riskscorer.reasoning;
