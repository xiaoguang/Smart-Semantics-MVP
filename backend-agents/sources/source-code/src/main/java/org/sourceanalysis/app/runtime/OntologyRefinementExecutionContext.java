package org.sourceanalysis.app.runtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * Private execution binding for a frozen second-layer ontology refinement run.
 *
 * <p>The public persisted run remains a catalog consolidation request. This context carries only
 * the already reopened, finite refinement input and an optional effective catalog supplied by a
 * separately verified historical-replay adapter. It never opens a path, infers a historical result
 * from final JSON, or expands the frozen task scope.
 */
public final class OntologyRefinementExecutionContext {
  private final OntologyRefinementInput input;
  private final List<OntologyRefinementInput.Task> tasks;
  private final OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog;
  private final CanonicalModuleArtifactStore refinementBaseModules;
  private final Map<String, ExactReuse> exactReuses;
  private final OntologyReviewedSupplement reviewedSupplement;
  private final OntologyRecordCorrectionPolicy recordCorrectionPolicy;
  private final VerifiedSourceTextSet recordCorrectionSourceTexts;
  private final OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase;
  private final boolean scopedFastMaterial;
  private final boolean scopedV2Material;
  private final OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof;
  private final ScopedProtectedOriginal scopedProtectedOriginal;
  private final OntologyBusinessViewImport.VerifiedBusinessView businessView;
  private final BiFunction<AnalysisRunId, ArtifactControls, OntologyRunOutput> separatedBusinessWork;
  private ObjectNode nativeAdoption;
  private org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier nativeAdoptionVerifier;
  private ProtectedByTarget protectedByTarget;

  public OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        Map.of(),
        null,
        null,
        null,
        null,
        false,
        null,
        null);
  }

  /** Private v9 binding for exact prior-reading reuse, keyed only by the frozen task key. */
  public OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        exactReuses,
        null,
        null,
        null,
        null,
        false,
        null,
        null);
  }

  /** Private v10 binding for one already source-verified reviewed supplement. */
  public OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        exactReuses,
        reviewedSupplement,
        null,
        null,
        null,
        false,
        null,
        null);
  }

  /** Private v11 binding for an explicit finite record-correction policy and frozen source text. */
  public OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement,
      OntologyRecordCorrectionPolicy recordCorrectionPolicy,
      VerifiedSourceTextSet recordCorrectionSourceTexts) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        exactReuses,
        reviewedSupplement,
        recordCorrectionPolicy,
        recordCorrectionSourceTexts,
        null,
        false,
        null,
        null);
  }

  /**
   * Private binding for a Reader-opened v2 base that may be consumed by the same execution's
   * Publisher without another v2 reopen.
   */
  public OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement,
      OntologyRecordCorrectionPolicy recordCorrectionPolicy,
      VerifiedSourceTextSet recordCorrectionSourceTexts,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        exactReuses,
        reviewedSupplement,
        recordCorrectionPolicy,
        recordCorrectionSourceTexts,
        verifiedRefinementBase,
        false,
        null,
        null);
  }

  /** Creates the explicitly verified scoped-v4 fast material context. */
  public static OntologyRefinementExecutionContext scopedFast(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      CanonicalModuleArtifactStore baseModules,
      Map<String, ExactReuse> exactReuses) {
    return new OntologyRefinementExecutionContext(
        input, tasks, null, baseModules, exactReuses, null, null, null, null, true, null, null);
  }

  /** Binds a v2 scoped BUILD to the authenticated reading budget. */
  public static OntologyRefinementExecutionContext scopedFastV2(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      CanonicalModuleArtifactStore baseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyUseExecutionContext.ScopedReadingBudgetProof readingBudgetProof) {
    return new OntologyRefinementExecutionContext(
        input, tasks, null, baseModules, exactReuses, null, null, null, null, true,
        Objects.requireNonNull(readingBudgetProof), null, null, true);
  }

  /** Creates a scoped fast context bound to the authenticated first-layer reading budget. */
  public static OntologyRefinementExecutionContext scopedFast(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      CanonicalModuleArtifactStore baseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyUseExecutionContext.ScopedReadingBudgetProof readingBudgetProof) {
    return new OntologyRefinementExecutionContext(
        input,
        tasks,
        null,
        baseModules,
        exactReuses,
        null,
        null,
        null,
        null,
        true,
        Objects.requireNonNull(readingBudgetProof, "reading budget proof"),
        null);
  }

  /** Creates a scoped normal context bound to the authenticated first-layer reading budget. */
  public static OntologyRefinementExecutionContext scopedNormal(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      CanonicalModuleArtifactStore baseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyUseExecutionContext.ScopedReadingBudgetProof readingBudgetProof) {
    return new OntologyRefinementExecutionContext(
        input,
        tasks,
        null,
        baseModules,
        exactReuses,
        null,
        null,
        null,
        null,
        false,
        Objects.requireNonNull(readingBudgetProof, "reading budget proof"),
        null);
  }

  public static OntologyRefinementExecutionContext scopedNativeAdoption(
      OntologyRefinementInput input, CanonicalModuleArtifactStore baseModules,
      OntologyUseExecutionContext.ScopedReadingBudgetProof budget, ObjectNode adoption,
      org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier verifier) {
    OntologyRefinementExecutionContext context = scopedNormal(input, List.of(), baseModules, Map.of(), budget);
    context.nativeAdoption = Objects.requireNonNull(adoption).deepCopy();
    context.nativeAdoptionVerifier = Objects.requireNonNull(verifier);
    return context;
  }

  public ObjectNode nativeAdoption() {
    return nativeAdoption == null ? null : nativeAdoption.deepCopy();
  }

  public org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier nativeAdoptionVerifier() {
    return nativeAdoptionVerifier;
  }

  /** The v18 capability binds the authenticated origin and retained parent before execution. */
  public record ProtectedByTarget(
      OntologyArtifactReader.OpenedScopedRefinementParent retainedParent,
      ObjectNode retainedParentWire,
      OntologyRecordCorrectionPolicy policy,
      org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.VerifiedByTargetOriginal original,
      VerifiedSourceTextSet sourceTexts,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier verifier) {
    public ProtectedByTarget {
      Objects.requireNonNull(retainedParent);
      retainedParentWire = Objects.requireNonNull(retainedParentWire).deepCopy();
      Objects.requireNonNull(policy);
      Objects.requireNonNull(original);
      Objects.requireNonNull(sourceTexts);
      Objects.requireNonNull(verifier);
      if (!"ontology-record-correction-policy-v4".equals(policy.schemaVersion()))
        throw new IllegalArgumentException("protected by-target policy required");
    }
    @Override public ObjectNode retainedParentWire() { return retainedParentWire.deepCopy(); }
  }

  public static OntologyRefinementExecutionContext scopedProtectedByTarget(
      OntologyRefinementInput input, CanonicalModuleArtifactStore baseModules,
      OntologyUseExecutionContext.ScopedReadingBudgetProof budget, ProtectedByTarget protectedByTarget) {
    OntologyRefinementExecutionContext context = scopedNormal(input, List.of(), baseModules, Map.of(), budget);
    context.protectedByTarget = Objects.requireNonNull(protectedByTarget);
    return context;
  }

  public ProtectedByTarget protectedByTarget() { return protectedByTarget; }

  /** Binds a protected policy to the same authenticated scoped reading budget. */
  public static OntologyRefinementExecutionContext scopedProtected(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      CanonicalModuleArtifactStore baseModules,
      OntologyUseExecutionContext.ScopedReadingBudgetProof readingBudgetProof,
      OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet sourceTexts,
      ScopedProtectedOriginal protectedOriginal) {
    return new OntologyRefinementExecutionContext(
        input,
        tasks,
        null,
        baseModules,
        Map.of(),
        null,
        Objects.requireNonNull(policy, "correction policy"),
        Objects.requireNonNull(sourceTexts, "correction source texts"),
        null,
        false,
        Objects.requireNonNull(readingBudgetProof, "reading budget proof"),
        Objects.requireNonNull(protectedOriginal, "protected original binding"));
  }

  private OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement,
      OntologyRecordCorrectionPolicy recordCorrectionPolicy,
      VerifiedSourceTextSet recordCorrectionSourceTexts,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase,
      boolean scopedFastMaterial,
      OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof,
      ScopedProtectedOriginal scopedProtectedOriginal) {
    this(
        input,
        tasks,
        historicalEffectiveCatalog,
        refinementBaseModules,
        exactReuses,
        reviewedSupplement,
        recordCorrectionPolicy,
        recordCorrectionSourceTexts,
        verifiedRefinementBase,
        scopedFastMaterial,
        scopedReadingBudgetProof,
        scopedProtectedOriginal,
        null);
  }

  private OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement,
      OntologyRecordCorrectionPolicy recordCorrectionPolicy,
      VerifiedSourceTextSet recordCorrectionSourceTexts,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase,
      boolean scopedFastMaterial,
      OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof,
      ScopedProtectedOriginal scopedProtectedOriginal,
      OntologyBusinessViewImport.VerifiedBusinessView businessView) {
    this(input, tasks, historicalEffectiveCatalog, refinementBaseModules, exactReuses,
        reviewedSupplement, recordCorrectionPolicy, recordCorrectionSourceTexts,
        verifiedRefinementBase, scopedFastMaterial, scopedReadingBudgetProof,
        scopedProtectedOriginal, businessView, false);
  }

  private OntologyRefinementExecutionContext(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.Task> tasks,
      OntologyRefinementInput.EffectiveCatalog historicalEffectiveCatalog,
      CanonicalModuleArtifactStore refinementBaseModules,
      Map<String, ExactReuse> exactReuses,
      OntologyReviewedSupplement reviewedSupplement,
      OntologyRecordCorrectionPolicy recordCorrectionPolicy,
      VerifiedSourceTextSet recordCorrectionSourceTexts,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase,
      boolean scopedFastMaterial,
      OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof,
      ScopedProtectedOriginal scopedProtectedOriginal,
      OntologyBusinessViewImport.VerifiedBusinessView businessView,
      boolean scopedV2Material) {
    this.separatedBusinessWork = null;
    this.scopedFastMaterial = scopedFastMaterial;
    this.scopedV2Material = scopedV2Material;
    this.scopedReadingBudgetProof = scopedReadingBudgetProof;
    this.input = Objects.requireNonNull(input, "refinement input");
    this.tasks = List.copyOf(Objects.requireNonNull(tasks, "refinement tasks"));
    this.historicalEffectiveCatalog = historicalEffectiveCatalog;
    this.refinementBaseModules =
        Objects.requireNonNull(refinementBaseModules, "refinement base module store");
    Map<String, ExactReuse> verified = new HashMap<>();
    for (Map.Entry<String, ExactReuse> entry :
        Objects.requireNonNull(exactReuses, "exact reuses").entrySet()) {
      String taskKey = entry.getKey();
      ExactReuse receipt = entry.getValue();
      if (taskKey == null
          || taskKey.isBlank()
          || receipt == null
          || !taskKey.equals(receipt.taskKey())) {
        throw new IllegalArgumentException("refinement exact reuse binding is invalid");
      }
      if (verified.putIfAbsent(taskKey, receipt) != null) {
        throw new IllegalArgumentException("duplicate refinement exact reuse binding");
      }
    }
    this.exactReuses = Map.copyOf(verified);
    this.reviewedSupplement = reviewedSupplement;
    if ((recordCorrectionPolicy == null) != (recordCorrectionSourceTexts == null)) {
      throw new IllegalArgumentException("record correction policy/source binding is invalid");
    }
    this.recordCorrectionPolicy = recordCorrectionPolicy;
    this.recordCorrectionSourceTexts = recordCorrectionSourceTexts;
    this.verifiedRefinementBase = verifiedRefinementBase;
    if (scopedProtectedOriginal != null
        && (recordCorrectionPolicy == null
            || !OntologyRecordCorrectionPolicy.VERSION_V3.equals(
                recordCorrectionPolicy.schemaVersion())
            || !this.tasks.isEmpty()
            || historicalEffectiveCatalog != null
            || reviewedSupplement != null
            || verifiedRefinementBase != null
            || scopedFastMaterial
            || scopedReadingBudgetProof == null)) {
      throw new IllegalArgumentException("scoped protected correction binding is invalid");
    }
    if (recordCorrectionPolicy != null
        && OntologyRecordCorrectionPolicy.VERSION_V3.equals(recordCorrectionPolicy.schemaVersion())
        && scopedProtectedOriginal == null) {
      throw new IllegalArgumentException("protected v3 correction binding is missing");
    }
    this.scopedProtectedOriginal = scopedProtectedOriginal;
    if (businessView != null
        && (!this.tasks.isEmpty()
            || historicalEffectiveCatalog != null
            || reviewedSupplement != null
            || recordCorrectionPolicy != null
            || verifiedRefinementBase != null
            || scopedFastMaterial
            || scopedReadingBudgetProof == null)) {
      throw new IllegalArgumentException("scoped business view binding is invalid");
    }
    this.businessView = businessView;
  }

  private OntologyRefinementExecutionContext(
      BiFunction<AnalysisRunId, ArtifactControls, OntologyRunOutput> trustedWork) {
    this.separatedBusinessWork = Objects.requireNonNull(trustedWork, "separated business work");
    this.input = null;
    this.tasks = List.of();
    this.historicalEffectiveCatalog = null;
    this.refinementBaseModules = null;
    this.exactReuses = Map.of();
    this.reviewedSupplement = null;
    this.recordCorrectionPolicy = null;
    this.recordCorrectionSourceTexts = null;
    this.verifiedRefinementBase = null;
    this.scopedFastMaterial = false;
    this.scopedV2Material = false;
    this.scopedReadingBudgetProof = null;
    this.scopedProtectedOriginal = null;
    this.businessView = null;
  }

  /** Binds deferred work; this callback alone does not authenticate source material. */
  public static OntologyRefinementExecutionContext separatedBusinessView(
      BiFunction<AnalysisRunId, ArtifactControls, OntologyRunOutput> trustedWork) {
    return new OntologyRefinementExecutionContext(trustedWork);
  }

  public boolean isSeparatedBusinessView() {
    return separatedBusinessWork != null;
  }

  public OntologyRunOutput executeSeparatedBusinessView(
      AnalysisRunId runId, ArtifactControls controls) {
    if (separatedBusinessWork == null) {
      throw new IllegalStateException("separated business work is not bound");
    }
    return Objects.requireNonNull(
        separatedBusinessWork.apply(
            Objects.requireNonNull(runId, "run ID"), Objects.requireNonNull(controls, "controls")),
        "separated business output");
  }

  /** Binds one verified zero-reading business view to the existing scoped base. */
  public static OntologyRefinementExecutionContext scopedBusinessView(
      OntologyRefinementInput input,
      CanonicalModuleArtifactStore baseModules,
      OntologyUseExecutionContext.ScopedReadingBudgetProof readingBudgetProof,
      OntologyBusinessViewImport.VerifiedBusinessView businessView) {
    return new OntologyRefinementExecutionContext(
        input,
        List.of(),
        null,
        baseModules,
        Map.of(),
        null,
        null,
        null,
        null,
        false,
        Objects.requireNonNull(readingBudgetProof),
        null,
        Objects.requireNonNull(businessView));
  }

  public OntologyBusinessViewImport.VerifiedBusinessView businessView() {
    return businessView;
  }

  public OntologyRefinementInput input() {
    if (isSeparatedBusinessView()) {
      throw new IllegalStateException("separated business context has no refinement input");
    }
    return input;
  }

  public List<OntologyRefinementInput.Task> tasks() {
    return tasks;
  }

  /** Returns the optional exact prior-reading receipt for the named prepared task. */
  public ExactReuse exactReuse(String taskKey) {
    return exactReuses.get(taskKey);
  }

  public Map<String, ExactReuse> exactReuses() {
    return exactReuses;
  }

  /** Returns the optional verified adoption package bound before Provider startup. */
  public OntologyReviewedSupplement reviewedSupplement() {
    return reviewedSupplement;
  }

  public OntologyRecordCorrectionPolicy recordCorrectionPolicy() {
    return recordCorrectionPolicy;
  }

  public VerifiedSourceTextSet recordCorrectionSourceTexts() {
    return recordCorrectionSourceTexts;
  }

  public boolean hasRecordCorrectionPolicy() {
    return recordCorrectionPolicy != null;
  }

  /** Returns the v3-only saved BUILD and prior-v5 binding for one protected scoped PATCH. */
  public ScopedProtectedOriginal scopedProtectedOriginal() {
    return scopedProtectedOriginal;
  }

  public boolean scopedFastMaterial() {
    return scopedFastMaterial;
  }

  public boolean scopedV2Material() {
    return scopedV2Material;
  }

  public OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof() {
    return scopedReadingBudgetProof;
  }

  public boolean requiresProvider() {
    return !tasks.isEmpty();
  }

  /**
   * Produces model-visible packets only from actual input/source-map bytes already verified by the
   * owning private-import boundary. This method never opens a source path or reprojects a corpus.
   */
  public List<OntologyRefinementInput.PreparedRead> preparedReads() {
    return tasks.stream()
        .map(
            task ->
                scopedV2Material
                    ? OntologyRefinementMaterial.prepareScopedFastV2(
                        task.verifiedActualInput(), task.verifiedSourceMap(), task)
                    : scopedFastMaterial
                    ? OntologyRefinementMaterial.prepareScopedFast(
                        task.verifiedActualInput(), task.verifiedSourceMap(), task)
                    : OntologyRefinementMaterial.prepareActual(
                        task.verifiedActualInput(), task.verifiedSourceMap(), task))
        .toList();
  }

  /** Exact-policy reader/store for the immutable v2 base, never the v3 output registry. */
  public CanonicalModuleArtifactStore refinementBaseModules() {
    return refinementBaseModules;
  }

  /** Returns the optional Reader-created v2 binding for same-execution v3 publication. */
  public OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase() {
    return verifiedRefinementBase;
  }

  /**
   * Returns the verified historical baseline independently of whether the selected plan has new
   * provider work. New readings are overlaid on this exact catalog, never on a reconstructed
   * approximation of it.
   */
  public OntologyRefinementInput.EffectiveCatalog baselineEffectiveCatalog() {
    if (historicalEffectiveCatalog != null) {
      verifyBound(historicalEffectiveCatalog);
      return historicalEffectiveCatalog;
    }

    return candidateOnlyEffectiveCatalog();
  }

  /** Creates the closed candidate-only baseline used when no historical replay is supplied. */
  private OntologyRefinementInput.EffectiveCatalog candidateOnlyEffectiveCatalog() {
    ObjectNode inputWire = input.toJson();
    ObjectNode effective = JsonNodeFactory.instance.objectNode();
    effective.put("schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION);
    effective.put("fixtureKind", "ZERO_TASK_CANONICAL_REUSE");
    effective.set("sourceBasis", inputWire.path("sourceBasis").deepCopy());
    effective.set("scope", inputWire.path("scope").deepCopy());
    effective.set("baseCheckpoint", inputWire.path("baseCheckpoint").deepCopy());
    ObjectNode metadata = effective.putObject("metadata");
    metadata.put("execution", "ZERO_TASK_REUSE");
    ObjectNode states = metadata.putObject("states");
    states.put("candidate", "PRESENT");
    states.put("adopted", "NOT_ASSERTED");
    states.put("sourceReviewed", "NOT_ASSERTED");
    states.put("formallyAdmitted", "WITHHELD");
    metadata.set("sourceRecords", inputWire.path("records").deepCopy());
    emptyArray(effective, "objects");
    emptyArray(effective, "detailLines");
    emptyArray(effective, "relations");
    emptyArray(effective, "actions");
    emptyArray(effective, "rules");
    emptyArray(effective, "measures");
    emptyArray(effective, "metrics");
    emptyArray(effective, "dimensions");
    emptyArray(effective, "effects");
    emptyArray(effective, "processes");
    emptyArray(effective, "issues");
    emptyArray(effective, "isolated");
    emptyArray(effective, "quarantined");
    effective.set("rawArtifacts", inputWire.path("rawArtifacts").deepCopy());
    emptyArray(effective, "decisions");
    emptyArray(effective, "agentDecisions");
    emptyArray(effective, "modelDecisions");
    return new OntologyRefinementInput.EffectiveCatalog(effective);
  }

  private void verifyBound(OntologyRefinementInput.EffectiveCatalog candidate) {
    ObjectNode inputWire = input.toJson();
    ObjectNode effective = candidate.toJson();
    if (!inputWire.path("sourceBasis").equals(effective.path("sourceBasis"))
        || !inputWire.path("scope").equals(effective.path("scope"))
        || !inputWire.path("baseCheckpoint").equals(effective.path("baseCheckpoint"))
        || !containsAllInputRawArtifacts(
            inputWire.path("rawArtifacts"), effective.path("rawArtifacts"))) {
      throw new IllegalArgumentException("historical effective catalog binding is invalid");
    }
  }

  /** Historical replay may add verified second-layer raw captures, never alter an input capture. */
  private static boolean containsAllInputRawArtifacts(JsonNode inputRaw, JsonNode effectiveRaw) {
    if (!(inputRaw instanceof ArrayNode inputs) || !(effectiveRaw instanceof ArrayNode effective)) {
      return false;
    }
    Map<String, JsonNode> effectiveByIdentity = new HashMap<>();
    for (JsonNode artifact : effective) {
      String identity = rawIdentity(artifact);
      if (identity == null || effectiveByIdentity.putIfAbsent(identity, artifact) != null)
        return false;
    }
    Set<String> inputIdentities = new HashSet<>();
    for (JsonNode artifact : inputs) {
      String identity = rawIdentity(artifact);
      if (identity == null
          || !inputIdentities.add(identity)
          || !artifact.equals(effectiveByIdentity.get(identity))) {
        return false;
      }
    }
    return true;
  }

  private static String rawIdentity(JsonNode artifact) {
    if (!(artifact instanceof ObjectNode object)
        || !object.path("taskRef").isTextual()
        || !object.path("diagnostic").isTextual()) {
      return null;
    }
    return object.path("taskRef").textValue() + "\u0000" + object.path("diagnostic").textValue();
  }

  private static ArrayNode emptyArray(ObjectNode parent, String name) {
    return parent.putArray(name);
  }

  /** Strict private plan receipt; it names an existing result but never a filesystem path. */
  public record ExactReuse(
      String priorRunId, String taskKey, String inputFingerprint, String rawSha256) {
    public ExactReuse {
      AnalysisRunId.parse(priorRunId);
      requireText(taskKey, "exact reuse task key");
      requireHash(inputFingerprint, "exact reuse input fingerprint");
      requireHash(rawSha256, "exact reuse raw SHA-256");
    }

    public ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("priorRunId", priorRunId);
      value.put("taskKey", taskKey);
      value.put("inputFingerprint", inputFingerprint);
      value.put("rawSha256", rawSha256);
      return value;
    }

    private static void requireText(String value, String label) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException(label + " is invalid");
      }
    }

    private static void requireHash(String value, String label) {
      if (value == null || !value.matches("[0-9a-f]{64}")) {
        throw new IllegalArgumentException(label + " is invalid");
      }
    }
  }

  /**
   * Immutable same-execution handoff created only after the configured runtime authenticated the
   * original BUILD's v5 publication and private start/outcome/raw receipt. It contains no policy
   * path or source text; callers must still re-open and compare each retained identity.
   */
  public record ScopedProtectedOriginal(
      ModulePublicationReference priorV5Checkpoint,
      CanonicalModuleArtifactStore priorV5Modules,
      OntologyRefinementInput.EffectiveCatalog priorEffectiveCatalog,
      OntologyRefinementInput.ReadingResult originalReading,
      PrivateModelJobResultStore priorResultStore) {
    public ScopedProtectedOriginal {
      priorV5Checkpoint = Objects.requireNonNull(priorV5Checkpoint, "prior v5 checkpoint");
      priorV5Modules = Objects.requireNonNull(priorV5Modules, "prior v5 module store");
      priorEffectiveCatalog =
          OntologyRefinementInput.EffectiveCatalog.reopen(
              Objects.requireNonNull(priorEffectiveCatalog, "prior v5 effective catalog").toJson());
      originalReading =
          OntologyRefinementInput.ReadingResult.reopen(
              Objects.requireNonNull(originalReading, "saved BUILD reading").toJson());
      priorResultStore = Objects.requireNonNull(priorResultStore, "prior private result store");
    }
  }
}
