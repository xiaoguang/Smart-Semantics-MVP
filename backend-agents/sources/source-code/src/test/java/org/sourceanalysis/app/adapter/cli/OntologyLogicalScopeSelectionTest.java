package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun;
import org.sourceanalysis.app.runtime.OntologyRunInputs.ScopedSelection;

/** Neutral logical scope checks; physical publication authenticity belongs to its Reader. */
class OntologyLogicalScopeSelectionTest {
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String MODE = "FRONTEND_REGISTERED";
  private static final String RECEIPT_SHA = "a".repeat(64);
  private static final OntologyUseKind READING_KIND = OntologyUseKind.REFERENCE;
  private static final String MANIFEST_A = "b".repeat(64);
  private static final String MANIFEST_B = "c".repeat(64);
  private static final String OUTCOMES_A = "d".repeat(64);
  private static final String OUTCOMES_B = "e".repeat(64);

  @Test
  void acceptsDifferentPhysicalRunsAndReferenceOrderingForTheSameLogicalScope()
      throws Exception {
    PrerequisiteRun originalA =
        prerequisite("1".repeat(64), "source-neutral-a", MANIFEST_A, OUTCOMES_A);
    PrerequisiteRun originalB =
        prerequisite("2".repeat(64), "source-neutral-b", MANIFEST_B, OUTCOMES_B);
    ScopedSelection original = selection(MODE, RECEIPT_SHA, READING_KIND, originalA, originalB);

    PrerequisiteRun relocatedB =
        prerequisite("3".repeat(64), "source-neutral-b", MANIFEST_B, OUTCOMES_B);
    PrerequisiteRun relocatedA =
        prerequisite("4".repeat(64), "source-neutral-a", MANIFEST_A, OUTCOMES_A);
    ScopedSelection reidentified =
        selection(MODE, RECEIPT_SHA, READING_KIND, relocatedB, relocatedA);

    assertThat(original.prerequisiteRuns()).isNotEqualTo(reidentified.prerequisiteRuns());
    assertThat(original.prerequisiteRuns().stream().map(PrerequisiteRun::sourceKey).toList())
        .containsExactly("source-neutral-a", "source-neutral-b");
    assertThat(reidentified.prerequisiteRuns().stream().map(PrerequisiteRun::sourceKey).toList())
        .containsExactly("source-neutral-b", "source-neutral-a");
    assertThat(compare(comparator(), original, reidentified)).isTrue();
  }

  @Test
  void rejectsReceiptKindAndLogicalPrerequisiteMultiplicityOrIdentityChanges() throws Exception {
    PrerequisiteRun baselineA =
        prerequisite("baseline-a", "source-neutral-a", MANIFEST_A, OUTCOMES_A);
    PrerequisiteRun baselineB =
        prerequisite("baseline-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B);
    ScopedSelection baseline =
        selection(MODE, RECEIPT_SHA, READING_KIND, baselineA, baselineB);
    Method comparator = comparator();

    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    "f".repeat(64),
                    READING_KIND,
                    prerequisite("receipt-a", "source-neutral-a", MANIFEST_A, OUTCOMES_A),
                    prerequisite("receipt-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();
    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    RECEIPT_SHA,
                    OntologyUseKind.COMPUTATION,
                    prerequisite("kind-a", "source-neutral-a", MANIFEST_A, OUTCOMES_A),
                    prerequisite("kind-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();

    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    RECEIPT_SHA,
                    READING_KIND,
                    prerequisite("source-a", "source-neutral-changed", MANIFEST_A, OUTCOMES_A),
                    prerequisite("source-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();
    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    RECEIPT_SHA,
                    READING_KIND,
                    prerequisite("manifest-a", "source-neutral-a", "f".repeat(64), OUTCOMES_A),
                    prerequisite("manifest-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();
    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    RECEIPT_SHA,
                    READING_KIND,
                    prerequisite("outcome-a", "source-neutral-a", MANIFEST_A, "f".repeat(64)),
                    prerequisite("outcome-b", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();

    assertThat(
            compare(
                comparator,
                baseline,
                selection(
                    MODE,
                    RECEIPT_SHA,
                    READING_KIND,
                    prerequisite("duplicate-a", "source-neutral-a", MANIFEST_A, OUTCOMES_A),
                    prerequisite("duplicate-b", "source-neutral-a", MANIFEST_A, OUTCOMES_A),
                    prerequisite("duplicate-c", "source-neutral-b", MANIFEST_B, OUTCOMES_B))))
        .isFalse();
    assertThat(compare(comparator, null, baseline)).isFalse();
    assertThat(compare(comparator, baseline, null)).isFalse();

    assertThatThrownBy(
            () -> new ScopedSelection("OTHER_MODE", RECEIPT_SHA, READING_KIND, List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ScopedSelection selection(
      String mode, String receiptSha, OntologyUseKind kind, PrerequisiteRun... prerequisites) {
    List<PrerequisiteRun> sorted =
        java.util.Arrays.stream(prerequisites)
            .sorted(Comparator.comparing(PrerequisiteRun::referenceKey))
            .toList();
    return new ScopedSelection(mode, receiptSha, kind, sorted);
  }

  private static PrerequisiteRun prerequisite(
      String physicalLabel, String sourceKey, String manifestSha, String outcomeTaskRefsSha)
      throws Exception {
    String runSuffix =
        physicalLabel.matches("[0-9a-f]{64}") ? physicalLabel : sha256("run:" + physicalLabel);
    AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + runSuffix);
    ModulePublicationReference checkpoint =
        new ModulePublicationReference(
            new AnalysisStepModuleAddress(
                runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
            ModuleArtifactRoot.parse("module-root:" + sha256("root:" + physicalLabel)),
            ModuleReceiptId.parse("module-receipt:" + sha256("receipt:" + physicalLabel)),
            Sha256Digest.parse(sha256("receipt-bytes:" + physicalLabel)));
    return new PrerequisiteRun(
        runId, checkpoint, sourceKey, manifestSha, outcomeTaskRefsSha);
  }

  private static Method comparator() throws Exception {
    Class<?> runtime = Class.forName(RUNTIME);
    Method method =
        runtime.getDeclaredMethod(
            "sameLogicalScopeSelection", ScopedSelection.class, ScopedSelection.class);
    assertThat(Modifier.isPrivate(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(boolean.class);
    method.setAccessible(true);
    return method;
  }

  private static boolean compare(Method comparator, ScopedSelection first, ScopedSelection second)
      throws Exception {
    try {
      return (boolean) comparator.invoke(null, first, second);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static String sha256(String value) throws Exception {
    return HexFormat.of()
        .formatHex(
            MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }
}
