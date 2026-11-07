package org.sourceanalysis.app.runtime;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;

/**
 * One private immutable v8 execution binding prepared before any Provider is constructed.
 *
 * <p>This is intentionally not an Agent API and is never persisted as a prepared packet. The
 * durable configuration stores only the canonical manifest and the identities needed to rebuild
 * this context from the frozen source basis.
 */
public final class OntologyUseExecutionContext {
  private final OntologyEvidenceCorpus corpus;
  private final OntologyUseMaterials materials;
  private final UseTaskManifest manifest;
  private final List<UseTaskManifest.Task> expandedSelection;
  private final ObjectNode frontendToolIdentity;
  private final ObjectNode providerExecutionIdentity;
  private final ObjectNode firstRoundExecutionIdentity;
  private final OntologyUseCheckpoint firstUseCheckpoint;
  private final ScopedBinding scopedBinding;
  private final org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts;
  private final org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeCorrectionTarget;

  /** Private composition data; the persisted request remains authoritative. */
  public record ScopedBinding(
      OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
      ScopedReadingBudgetProof readingBudgetProof, List<String> affectedTaskRefs, String referenceProtocol,
      String modelEvidenceProjection, String firstLayerValidationPolicy, boolean semanticPublication) {
    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
        ScopedReadingBudgetProof readingBudgetProof, List<String> affectedTaskRefs, String referenceProtocol,
        String modelEvidenceProjection, String firstLayerValidationPolicy) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256,
          readingBudgetProof, affectedTaskRefs, referenceProtocol, modelEvidenceProjection,
          firstLayerValidationPolicy, false);
    }

    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
        ScopedReadingBudgetProof readingBudgetProof, List<String> affectedTaskRefs, String referenceProtocol,
        String modelEvidenceProjection) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256,
          readingBudgetProof, affectedTaskRefs, referenceProtocol, modelEvidenceProjection, null);
    }
    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
        ScopedReadingBudgetProof readingBudgetProof, List<String> affectedTaskRefs, String referenceProtocol) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256,
          readingBudgetProof, affectedTaskRefs, referenceProtocol, null);
    }
    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
        ScopedReadingBudgetProof readingBudgetProof, List<String> affectedTaskRefs) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256,
          readingBudgetProof, affectedTaskRefs, "ontology-use-reference-v3-corroboration-v1");
    }
    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256,
        ScopedReadingBudgetProof readingBudgetProof) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256,
          readingBudgetProof, List.of());
    }

    public ScopedBinding(OntologyUseScopeSelection pageSelection, List<String> explicitLegacyTaskRefs,
        List<String> finalTaskRefs, OntologyUseKind readingKind, String receiptSha256) {
      this(pageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, receiptSha256, null);
    }

    public ScopedBinding {
      Objects.requireNonNull(pageSelection, "page selection");
      if (semanticPublication && (firstLayerValidationPolicy == null || !affectedTaskRefs.isEmpty()))
        throw new IllegalArgumentException("invalid semantic scoped publication binding");
      if (firstLayerValidationPolicy != null
          && (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2.equals(firstLayerValidationPolicy)
              || modelEvidenceProjection == null || !affectedTaskRefs.isEmpty()))
        throw new IllegalArgumentException("invalid first-layer policy");
      if (modelEvidenceProjection != null
          && (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(modelEvidenceProjection)
              || !affectedTaskRefs.isEmpty())) throw new IllegalArgumentException("invalid scoped model projection");
      if (!Set.of("ontology-use-reference-v3-corroboration-v1", "ontology-use-reference-v3-corroboration-v2").contains(referenceProtocol)) throw new IllegalArgumentException("invalid reference protocol");
      explicitLegacyTaskRefs = sortedRefs(explicitLegacyTaskRefs);
      finalTaskRefs = sortedRefs(finalTaskRefs);
      affectedTaskRefs = sortedRefs(affectedTaskRefs);
      if (!finalTaskRefs.containsAll(affectedTaskRefs)) {
        throw new IllegalArgumentException("affected scoped refs must be in the final selection");
      }
      if (finalTaskRefs.isEmpty() || receiptSha256 == null
          || !receiptSha256.matches("[0-9a-f]{64}")) {
        throw new IllegalArgumentException("invalid scoped execution binding");
      }
    }

    private static List<String> sortedRefs(List<String> refs) {
      Objects.requireNonNull(refs, "scoped refs");
      if (refs.stream().anyMatch(ref -> ref == null || ref.isBlank())) {
        throw new IllegalArgumentException("scoped refs must be sorted and unique");
      }
      TreeSet<String> sorted = new TreeSet<>(refs);
      if (sorted.size() != refs.size() || sorted.stream().anyMatch(String::isBlank)
          || !List.copyOf(sorted).equals(refs)) {
        throw new IllegalArgumentException("scoped refs must be sorted and unique");
      }
      return List.copyOf(refs);
    }
  }

  /** Private verified budget identity; the journal directory is never persisted or model-visible. */
  public record ScopedReadingBudgetProof(
      Path journalDirectory, String cohortId, String sourceBasisSha256,
      List<String> completeGeneratedEntryIds, int maxStarts, int maxConcurrency,
      int cohortMaxConcurrency, String quotaScope) {
    public ScopedReadingBudgetProof {
      Objects.requireNonNull(journalDirectory, "journal directory");
      if (!journalDirectory.isAbsolute() || !journalDirectory.normalize().equals(journalDirectory)
          || cohortId == null || !cohortId.matches("[0-9a-f]{64}")
          || sourceBasisSha256 == null || !sourceBasisSha256.matches("[0-9a-f]{64}")
          || maxStarts < 1 || maxConcurrency < 1 || cohortMaxConcurrency < maxConcurrency
          || cohortMaxConcurrency != Math.min(8, maxStarts)
          || quotaScope == null || quotaScope.isBlank()) {
        throw new IllegalArgumentException("invalid scoped reading budget proof");
      }
      completeGeneratedEntryIds = ScopedBinding.sortedRefs(completeGeneratedEntryIds);
      if (completeGeneratedEntryIds.isEmpty()) {
        throw new IllegalArgumentException("empty scoped reading budget entries");
      }
    }
  }

  public OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection,
      ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity) {
    this(
        corpus,
        materials,
        manifest,
        expandedSelection,
        frontendToolIdentity,
        providerExecutionIdentity,
        providerExecutionIdentity,
        null);
  }

  /**
   * Catalog rehydration retains the first Step06 binding in memory so an updated Step07 binding
   * cannot be substituted into an old LOCAL request fingerprint.
   */
  public OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection,
      ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity,
      ObjectNode firstRoundExecutionIdentity) {
    this(
        corpus,
        materials,
        manifest,
        expandedSelection,
        frontendToolIdentity,
        providerExecutionIdentity,
        firstRoundExecutionIdentity,
        null);
  }

  /**
   * Configured catalog execution may retain a checkpoint already reopened and verified in this
   * process. The executor rebinds it to the persisted request before use; null retains the
   * existing fresh-reader path.
   */
  public OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection,
      ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity,
      ObjectNode firstRoundExecutionIdentity,
      OntologyUseCheckpoint firstUseCheckpoint) {
    this(corpus, materials, manifest, expandedSelection, frontendToolIdentity,
        providerExecutionIdentity, firstRoundExecutionIdentity, firstUseCheckpoint, null);
  }

  public OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection, ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity, ObjectNode firstRoundExecutionIdentity,
      OntologyUseCheckpoint firstUseCheckpoint, ScopedBinding scopedBinding) {
    this(corpus, materials, manifest, expandedSelection, frontendToolIdentity, providerExecutionIdentity,
        firstRoundExecutionIdentity, firstUseCheckpoint, scopedBinding, null);
  }

  public OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection, ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity, ObjectNode firstRoundExecutionIdentity,
      OntologyUseCheckpoint firstUseCheckpoint, ScopedBinding scopedBinding,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts) {
    this(corpus, materials, manifest, expandedSelection, frontendToolIdentity, providerExecutionIdentity,
        firstRoundExecutionIdentity, firstUseCheckpoint, scopedBinding, verifiedSourceTexts, null);
  }

  private OntologyUseExecutionContext(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, UseTaskManifest manifest,
      Collection<UseTaskManifest.Task> expandedSelection, ObjectNode frontendToolIdentity,
      ObjectNode providerExecutionIdentity, ObjectNode firstRoundExecutionIdentity,
      OntologyUseCheckpoint firstUseCheckpoint, ScopedBinding scopedBinding,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeCorrectionTarget) {
    this.corpus = Objects.requireNonNull(corpus, "ontology evidence corpus");
    this.materials = Objects.requireNonNull(materials, "ontology use materials");
    this.manifest = Objects.requireNonNull(manifest, "ontology use manifest");
    if (!corpus.sourceKey().equals(materials.sourceKey())
        || !corpus.sourceKey().equals(this.manifest.sourceKey())) {
      throw new IllegalArgumentException("ontology use execution context source key is invalid");
    }
    this.expandedSelection = checkedSelection(expandedSelection, this.manifest);
    this.frontendToolIdentity = copyRequired(frontendToolIdentity, "frontend tool identity");
    this.providerExecutionIdentity =
        executionIdentity(providerExecutionIdentity, "provider execution identity");
    this.firstRoundExecutionIdentity =
        executionIdentity(firstRoundExecutionIdentity, "first-round execution identity");
    if (firstUseCheckpoint != null
        && (!this.manifest.sourceKey().equals(firstUseCheckpoint.manifest().sourceKey())
            || !this.manifest
                .canonicalSha256()
                .equals(firstUseCheckpoint.manifest().canonicalSha256()))) {
      throw new IllegalArgumentException("verified first checkpoint does not match use manifest");
    }
    this.firstUseCheckpoint = firstUseCheckpoint;
    this.scopedBinding = scopedBinding;
    this.verifiedSourceTexts = verifiedSourceTexts;
    this.nativeCorrectionTarget = nativeCorrectionTarget;
    if (nativeCorrectionTarget != null && (scopedBinding == null
        || scopedBinding.readingKind() != OntologyUseKind.REFERENCE
        || !scopedBinding.affectedTaskRefs().equals(List.of(nativeCorrectionTarget.taskRef()))))
      throw new IllegalArgumentException("native correction target does not match scoped execution");
  }

  /** Carries only a capability produced by the configured source authenticator. */
  public OntologyUseExecutionContext withNativeCorrectionTarget(
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget target) {
    Objects.requireNonNull(target, "native correction target");
    return new OntologyUseExecutionContext(corpus, materials, manifest, expandedSelection, frontendToolIdentity,
        providerExecutionIdentity, firstRoundExecutionIdentity, firstUseCheckpoint, scopedBinding,
        verifiedSourceTexts, target);
  }

  org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeCorrectionTarget() {
    return nativeCorrectionTarget;
  }

  org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts() {
    return verifiedSourceTexts;
  }

  OntologyEvidenceCorpus corpus() {
    return corpus;
  }

  OntologyUseMaterials materials() {
    return materials;
  }

  UseTaskManifest manifest() {
    return manifest;
  }

  List<UseTaskManifest.Task> expandedSelection() {
    return expandedSelection;
  }

  ObjectNode frontendToolIdentity() {
    return frontendToolIdentity.deepCopy();
  }

  /** Defensive identity copy for the configured runtime's internal cross-package composition. */
  public ObjectNode providerExecutionIdentity() {
    return providerExecutionIdentity.deepCopy();
  }

  ObjectNode firstRoundExecutionIdentity() {
    return firstRoundExecutionIdentity.deepCopy();
  }

  OntologyUseCheckpoint firstUseCheckpoint() {
    return firstUseCheckpoint;
  }

  ScopedBinding scopedBinding() {
    return scopedBinding;
  }

  private static List<UseTaskManifest.Task> checkedSelection(
      Collection<UseTaskManifest.Task> value, UseTaskManifest manifest) {
    Objects.requireNonNull(value, "expanded use-task selection");
    TreeSet<String> refs = new TreeSet<>();
    for (UseTaskManifest.Task task : value) {
      if (task == null || !refs.add(task.taskRef())) {
        throw new IllegalArgumentException("expanded use-task selection must be unique");
      }
      UseTaskManifest.Task actual = manifest.task(task.taskRef());
      if (actual.kind() != task.kind()
          || !actual.entryIds().equals(task.entryIds())
          || !actual.useRefs().equals(task.useRefs())
          || !actual.dependencyTaskRefs().equals(task.dependencyTaskRefs())
          || !actual.recipe().equals(task.recipe())) {
        throw new IllegalArgumentException("expanded use-task selection is not from its manifest");
      }
    }
    List<UseTaskManifest.Task> result = new ArrayList<>();
    for (String ref : refs) result.add(manifest.task(ref));
    return List.copyOf(result);
  }

  private static ObjectNode copyRequired(ObjectNode value, String name) {
    if (value == null || value.isEmpty()) {
      throw new IllegalArgumentException(name + " is required");
    }
    return value.deepCopy();
  }

  private static ObjectNode executionIdentity(ObjectNode value, String name) {
    ObjectNode copy = copyRequired(value, name);
    Set<String> fields = new LinkedHashSet<>();
    copy.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(
            Set.of(
                "providerBindingKey",
                "quotaScope",
                "runtimeIdentity",
                "launcherSha256",
                "serviceTier"))
        || !copy.path("providerBindingKey").isTextual()
        || copy.path("providerBindingKey").textValue().isBlank()
        || !copy.path("quotaScope").isTextual()
        || copy.path("quotaScope").textValue().isBlank()
        || !copy.path("launcherSha256").isTextual()
        || !copy.path("launcherSha256").textValue().matches("[0-9a-f]{64}")
        || !copy.path("runtimeIdentity").isObject()) {
      throw new IllegalArgumentException(name + " is not a formal ontology execution identity");
    }
    Set<String> runtimeFields = new LinkedHashSet<>();
    copy.path("runtimeIdentity").fieldNames().forEachRemaining(runtimeFields::add);
    if (!runtimeFields.equals(Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox"))) {
      throw new IllegalArgumentException(name + " runtime identity is invalid");
    }
    for (String field : runtimeFields) {
      if (!copy.path("runtimeIdentity").path(field).isTextual()
          || copy.path("runtimeIdentity").path(field).textValue().isBlank()) {
        throw new IllegalArgumentException(name + " runtime identity is invalid");
      }
    }
    if (!(copy.path("serviceTier").isNull()
        || (copy.path("serviceTier").isTextual()
            && !copy.path("serviceTier").textValue().isBlank()))) {
      throw new IllegalArgumentException(name + " service tier is invalid");
    }
    return copy;
  }
}
