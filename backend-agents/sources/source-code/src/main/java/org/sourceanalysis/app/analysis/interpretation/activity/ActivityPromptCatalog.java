package org.sourceanalysis.app.analysis.interpretation.activity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Classpath-owned Chinese instructions for Activity reading and explanation tasks. */
final class ActivityPromptCatalog {

  private static final String READING_PLAN = load("activity-reading-plan-v2.txt");
  private static final String FACT_DRAFTING = load("activity-draft-v2.txt");
  private static final String SOURCE_RULE_REVIEW = load("activity-review-v2.txt");
  private static final String COMPACT_REVIEW_JSON =
      "输出格式：只返回一个紧凑、完整、可解析的 JSON 对象。JSON 结构符号与值之间不插入空格、换行、制表符或缩进，数组的左方括号后直接写第一个值或右方括号。字符串内容按 JSON"
          + " 规则正常转义；外层右花括号输出后立即结束。";

  private ActivityPromptCatalog() {}

  static String instructionsFor(String taskKind) {
    return instructionsFor(taskKind, false);
  }

  static String instructionsFor(String taskKind, boolean compactReviewJson) {
    return switch (taskKind) {
      case "ACTIVITY_READING_PLAN" -> READING_PLAN;
      case "ACTIVITY_DRAFT" -> FACT_DRAFTING;
      case "ACTIVITY_REVIEW" ->
          compactReviewJson
              ? SOURCE_RULE_REVIEW + "\n\n" + COMPACT_REVIEW_JSON
              : SOURCE_RULE_REVIEW;
      default -> throw new IllegalArgumentException("unknown activity prompt task kind");
    };
  }

  static String continuationReadingInstructions() {
    return READING_PLAN + "\n\n" + Continuation.INSTRUCTIONS;
  }

  private static final class Continuation {
    private static final String INSTRUCTIONS = load("activity-reading-continuation.txt");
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
