package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;

/** Private capability issued after the configured runtime authenticates source-selection inputs. */
public final class VerifiedSourceSelectionReading {
  private final String taskRef;
  private final String sourceBasisSha256;
  private final String originalRequestSha256;
  private final String comparisonKey;
  private final String authenticationSha256;
  private final ObjectNode feedback;

  private VerifiedSourceSelectionReading(String taskRef, String sourceBasisSha256,
      String originalRequestSha256, String comparisonKey, String authenticationSha256,
      ObjectNode feedback) {
    if (taskRef == null || taskRef.isBlank() || comparisonKey == null || comparisonKey.isBlank()
        || !isSha256(sourceBasisSha256) || !isSha256(originalRequestSha256)
        || !isSha256(authenticationSha256) || feedback == null || feedback.isEmpty()
        || !comparisonKey.equals(feedback.path("targetComparison").asText())) {
      throw new IllegalArgumentException("invalid authenticated source-selection reading");
    }
    this.taskRef = taskRef;
    this.sourceBasisSha256 = sourceBasisSha256;
    this.originalRequestSha256 = originalRequestSha256;
    this.comparisonKey = comparisonKey;
    this.authenticationSha256 = authenticationSha256;
    this.feedback = feedback.deepCopy();
  }

  static VerifiedSourceSelectionReading authenticated(String taskRef, String sourceBasisSha256,
      String originalRequestSha256, String comparisonKey, String authenticationSha256,
      ObjectNode feedback) {
    return new VerifiedSourceSelectionReading(taskRef, sourceBasisSha256, originalRequestSha256,
        comparisonKey, authenticationSha256, Objects.requireNonNull(feedback));
  }

  private static boolean isSha256(String value) {
    return value != null && value.matches("[0-9a-f]{64}");
  }

  public String taskRef() { return taskRef; }
  public String sourceBasisSha256() { return sourceBasisSha256; }
  public String originalRequestSha256() { return originalRequestSha256; }
  public String comparisonKey() { return comparisonKey; }
  public String authenticationSha256() { return authenticationSha256; }
  public ObjectNode feedback() { return feedback.deepCopy(); }
}
