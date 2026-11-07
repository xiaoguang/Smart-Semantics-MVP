package org.sourceanalysis.app.analysis.interpretation.activity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Classpath-owned Chinese instructions for Activity reading and explanation tasks. */
final class ActivityPromptCatalog {

  private static final String READING_PLAN = load("activity-reading-plan-v2.txt");
  private static final String FACT_DRAFTING = load("activity-draft-v2.txt");
  private static final String SOURCE_RULE_REVIEW = load("activity-review-v2.txt");

  private ActivityPromptCatalog() {}

  static String instructionsFor(String taskKind) {
    return switch (taskKind) {
      case "ACTIVITY_READING_PLAN" -> READING_PLAN;
      case "ACTIVITY_DRAFT" -> FACT_DRAFTING;
      case "ACTIVITY_REVIEW" -> SOURCE_RULE_REVIEW;
      default -> throw new IllegalArgumentException("unknown activity prompt task kind");
    };
  }

  private static String load(String resourceName) {
    try (InputStream stream = ActivityPromptCatalog.class.getResourceAsStream(resourceName)) {
      if (stream == null) {
        throw new IllegalStateException("activity prompt resource is missing");
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException("activity prompt resource cannot be read", failure);
    }
  }
}
