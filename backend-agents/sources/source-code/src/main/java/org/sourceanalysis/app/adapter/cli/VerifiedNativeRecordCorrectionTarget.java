package org.sourceanalysis.app.adapter.cli;

import java.util.List;
import java.util.Objects;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.HistoricalAttempt;

/** Internal capability issued only by configured CLI after reauthentication of all source receipts. */
public final class VerifiedNativeRecordCorrectionTarget {
  private final String sourceBasisSha256;
  private final String taskRef;
  private final String category;
  private final String path;
  private final String originalReceiptSha256;
  private final String stableIdentity;
  private final List<HistoricalAttempt> history;
  private final ObjectNode correctionFeedback;

  private VerifiedNativeRecordCorrectionTarget(String sourceBasisSha256, String taskRef, String category,
      String path, String originalReceiptSha256, String stableIdentity, List<HistoricalAttempt> history,
      ObjectNode correctionFeedback) {
    this.sourceBasisSha256 = Objects.requireNonNull(sourceBasisSha256);
    this.taskRef = Objects.requireNonNull(taskRef);
    this.category = Objects.requireNonNull(category);
    this.path = Objects.requireNonNull(path);
    this.originalReceiptSha256 = Objects.requireNonNull(originalReceiptSha256);
    this.stableIdentity = Objects.requireNonNull(stableIdentity);
    this.history = List.copyOf(history);
    this.correctionFeedback = correctionFeedback == null ? null : correctionFeedback.deepCopy();
  }

  static VerifiedNativeRecordCorrectionTarget authenticated(String sourceBasisSha256, String taskRef,
      String category, String path, String originalReceiptSha256, String stableIdentity,
      List<HistoricalAttempt> history) {
    return new VerifiedNativeRecordCorrectionTarget(sourceBasisSha256, taskRef, category, path,
        originalReceiptSha256, stableIdentity, history, null);
  }

  static VerifiedNativeRecordCorrectionTarget authenticated(String sourceBasisSha256, String taskRef,
      String category, String path, String originalReceiptSha256, String stableIdentity,
      List<HistoricalAttempt> history, ObjectNode correctionFeedback) {
    return new VerifiedNativeRecordCorrectionTarget(sourceBasisSha256, taskRef, category, path,
        originalReceiptSha256, stableIdentity, history, Objects.requireNonNull(correctionFeedback));
  }

  public String sourceBasisSha256() { return sourceBasisSha256; }
  public String taskRef() { return taskRef; }
  public String category() { return category; }
  public String path() { return path; }
  public String originalReceiptSha256() { return originalReceiptSha256; }
  public String stableIdentity() { return stableIdentity; }
  public List<HistoricalAttempt> history() { return history; }
  public ObjectNode correctionFeedback() { return correctionFeedback == null ? null : correctionFeedback.deepCopy(); }
}
