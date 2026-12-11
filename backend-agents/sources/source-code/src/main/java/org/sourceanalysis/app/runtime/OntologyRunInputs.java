package org.sourceanalysis.app.runtime;

import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/** Frozen, path-free inputs for one ontology recognition or consolidation run. */
public record OntologyRunInputs(
    Operation operation,
    OntologyMaterialInput evidenceInput,
    ProgramGraphsReference navigationPublication,
    AnalysisStepPublicationReference persistencePublication,
    OntologyProfile profile,
    String manifestFingerprint,
    Set<String> selectedTaskRefs,
    ModulePublicationReference firstRoundCheckpoint,
    ArtifactReference modelExecutionConfigurationRef,
    ScopedSelection scopeSelection) {

  public record PrerequisiteRun(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      String sourceKey,
      String useManifestSha256,
      String outcomeTaskRefsSha256) {
    public PrerequisiteRun {
      if (runId == null || checkpoint == null
          || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
          || !runId.equals(address.runId()) || checkpoint.moduleArtifactRoot() == null
          || checkpoint.moduleReceiptId() == null || checkpoint.moduleReceiptSha256() == null
          || sourceKey == null || sourceKey.isBlank()
          || useManifestSha256 == null || !SHA_256.matcher(useManifestSha256).matches()
          || outcomeTaskRefsSha256 == null || !SHA_256.matcher(outcomeTaskRefsSha256).matches()) {
        throw new IllegalArgumentException("ONTOLOGY_PREREQUISITE_INVALID");
      }
    }

    public String referenceKey() {
      AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) checkpoint.address();
      String separator = Character.toString(0);
      return address.runId().value() + separator + address.analysisStepKey().wireValue()
          + separator + String.format(java.util.Locale.ROOT, "%010d", address.moduleNumber()) + separator
          + address.moduleKey() + separator + checkpoint.moduleArtifactRoot().value()
          + separator + checkpoint.moduleReceiptId().value() + separator
          + checkpoint.moduleReceiptSha256().value();
    }
  }

  public record ScopedSelection(
      String mode, String receiptSha256, OntologyUseKind readingKind,
      List<PrerequisiteRun> prerequisiteRuns) {
    public ScopedSelection(String mode, String receiptSha256) {
      this(mode, receiptSha256, null, List.of());
    }

    /** Selects the dependency view after full authentication of the original prior publications. */
    public static <T> Map<String, T> effectivePrior(
        Map<String, T> authenticated, List<String> affectedTaskRefs) {
      Map<String, T> effective = new LinkedHashMap<>(authenticated);
      affectedTaskRefs.forEach(effective::remove);
      return effective;
    }

    public ScopedSelection {
      if (!"FRONTEND_REGISTERED".equals(mode)
          || receiptSha256 == null || !SHA_256.matcher(receiptSha256).matches()
          || prerequisiteRuns == null) {
        throw new IllegalArgumentException("ONTOLOGY_SCOPE_SELECTION_INVALID");
      }
      prerequisiteRuns = List.copyOf(prerequisiteRuns);
      String prior = null;
      for (PrerequisiteRun prerequisite : prerequisiteRuns) {
        String key = prerequisite.referenceKey();
        if (prior != null && prior.compareTo(key) >= 0) {
          throw new IllegalArgumentException("ONTOLOGY_PREREQUISITE_ORDER_INVALID");
        }
        prior = key;
      }
    }
  }

  public OntologyRunInputs(
      Operation operation,
      OntologyMaterialInput evidenceInput,
      ProgramGraphsReference navigationPublication,
      AnalysisStepPublicationReference persistencePublication,
      OntologyProfile profile,
      String manifestFingerprint,
      Set<String> selectedTaskRefs,
      ModulePublicationReference firstRoundCheckpoint,
      ArtifactReference modelExecutionConfigurationRef) {
    this(
        operation,
        evidenceInput,
        navigationPublication,
        persistencePublication,
        profile,
        manifestFingerprint,
        selectedTaskRefs,
        firstRoundCheckpoint,
        modelExecutionConfigurationRef,
        null);
  }

  public enum Operation {
    SINGLE,
    CATALOG
  }

  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  public OntologyRunInputs {
    Objects.requireNonNull(operation, "ontology operation");
    Objects.requireNonNull(evidenceInput, "ontology evidence input");
    Objects.requireNonNull(profile, "ontology profile");
    Objects.requireNonNull(modelExecutionConfigurationRef, "model execution configuration");
    if (manifestFingerprint == null || !SHA_256.matcher(manifestFingerprint).matches()) {
      throw new IllegalArgumentException("ONTOLOGY_MANIFEST_FINGERPRINT_INVALID");
    }
    if (selectedTaskRefs == null) {
      throw new IllegalArgumentException("ONTOLOGY_SELECTED_TASK_REFS_REQUIRED");
    }
    LinkedHashSet<String> copied = new LinkedHashSet<>(selectedTaskRefs);
    if (copied.stream().anyMatch(ref -> ref == null || ref.isBlank())) {
      throw new IllegalArgumentException("ONTOLOGY_SELECTED_TASK_REF_INVALID");
    }
    if ((operation == Operation.SINGLE || scopeSelection != null) && copied.isEmpty()) {
      throw new IllegalArgumentException("ONTOLOGY_SELECTED_TASK_REFS_REQUIRED");
    }
    selectedTaskRefs = Set.copyOf(copied);

    if ((navigationPublication == null) != (persistencePublication == null)) {
      throw new IllegalArgumentException("ONTOLOGY_TECHNICAL_CONTEXT_PAIR_REQUIRED");
    }
    if (navigationPublication != null
        && navigationPublication.publication().address().analysisStepKey()
            != AnalysisStepKey.PROGRAM_GRAPHS) {
      throw new IllegalArgumentException("ONTOLOGY_NAVIGATION_PUBLICATION_INVALID");
    }
    if (persistencePublication != null
        && persistencePublication.address().analysisStepKey()
            != AnalysisStepKey.PROVEN_CODE_FACTS) {
      throw new IllegalArgumentException("ONTOLOGY_PERSISTENCE_PUBLICATION_INVALID");
    }

    if (scopeSelection != null && scopeSelection.readingKind() != null
        && ((operation == Operation.SINGLE) != (scopeSelection.readingKind() == OntologyUseKind.LOCAL))) {
      throw new IllegalArgumentException("ONTOLOGY_READING_KIND_INVALID");
    }
    switch (operation) {
      case SINGLE -> {
        if (firstRoundCheckpoint != null) {
          throw new IllegalArgumentException("ONTOLOGY_SINGLE_FIRST_ROUND_NOT_ALLOWED");
        }
      }
      case CATALOG -> {
        if (scopeSelection == null) requireSingleCheckpoint(firstRoundCheckpoint);
        else if (firstRoundCheckpoint != null) throw new IllegalArgumentException("ONTOLOGY_SCOPED_FIRST_ROUND_NOT_ALLOWED");
      }
    }
  }

  private static void requireSingleCheckpoint(ModulePublicationReference reference) {
    if (reference == null
        || !(reference.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.FLOW_INTERPRETATION
        || address.moduleNumber() != 12
        || !"ontology-single-recognizer".equals(address.moduleKey())) {
      throw new IllegalArgumentException("ONTOLOGY_FIRST_ROUND_CHECKPOINT_INVALID");
    }
  }
}
