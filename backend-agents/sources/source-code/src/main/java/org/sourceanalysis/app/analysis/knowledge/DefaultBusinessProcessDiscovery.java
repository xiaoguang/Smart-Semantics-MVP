package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationResult;
import org.sourceanalysis.app.analysis.interpretation.activity.ReviewedActivity;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterial;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterialBuildResult;
import org.sourceanalysis.app.analysis.interpretation.material.SourceReference;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.SourceBasisGuard;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Default Step07 implementation over already reviewed activities and saved source references. */
public final class DefaultBusinessProcessDiscovery implements BusinessProcessDiscovery {

  static final String CATALOG_DRAFT = "BUSINESS_CATALOG_DRAFT";
  static final String CATALOG_REVIEW = "BUSINESS_CATALOG_REVIEW";
  static final String CATALOG_SHARD_DRAFT = "BUSINESS_CATALOG_SHARD_DRAFT";
  static final String CATALOG_SHARD_REVIEW = "BUSINESS_CATALOG_SHARD_REVIEW";
  static final String CATALOG_MERGE_DRAFT = "BUSINESS_CATALOG_MERGE_DRAFT";
  static final String CATALOG_MERGE_REVIEW = "BUSINESS_CATALOG_MERGE_REVIEW";
  static final String MATERIAL_SELECTION = "PROCESS_MATERIAL_SELECTION";
  static final String READING_CHECK = "PROCESS_READING_CHECK";
  static final String GLOBAL_ASSESSMENT = "PROCESS_GLOBAL_ASSESSMENT";
  static final String CANDIDATE_MATERIAL = "PROCESS_CANDIDATE_MATERIAL";
  static final String BOUNDED_READING_CHECK = "PROCESS_BOUNDED_READING_CHECK";
  static final String PROCESS_DRAFT = "BUSINESS_PROCESS_DRAFT";
  static final String PROCESS_WRITE = "BUSINESS_PROCESS_WRITE";
  static final String PROCESS_RULE_REVIEW = "BUSINESS_PROCESS_RULE_REVIEW";
  private static final String PROCESS_PIPELINE = "business-reasoning-writing-rule-review-v2";
  static final String CONSOLIDATION_DRAFT = "BUSINESS_PROCESS_CONSOLIDATION_DRAFT";
  static final String CONSOLIDATION_REVIEW = "BUSINESS_PROCESS_CONSOLIDATION_REVIEW";

  private static final Set<String> ACTIVITY_DISPOSITIONS =
      Set.of(
          "PROCESS_MEMBER", "SUPPORT_ONLY", "STANDALONE", "UNCLASSIFIED", "NOT_PROCESSED_CAPACITY");
  private static final Set<String> CANDIDATE_ROLES =
      Set.of("CORE", "OPTIONAL", "ROLLBACK", "SUPPORT", "QUERY", "ANALYTICS");
  private static final Set<String> CANDIDATE_DISPOSITIONS =
      Set.of(
          "RECONSTRUCTED",
          "SPLIT",
          "SUPPORT_ONLY",
          "INSUFFICIENT_MATERIAL",
          "NOT_PROCESSED_CAPACITY");
  private static final Set<String> CERTAINTIES = Set.of("CONFIRMED", "INFERRED", "UNRESOLVED");
  private static final int INITIAL_PREVIEW_LINES = 120;
  private static final int SAVED_SOURCE_LOCATOR_LINES = 8;
  private static final String REMOVED_MEMBER_REASON = "目录审阅将该活动移出全部候选，未提供新的过程归属。";
  private static final Comparator<String> UTF8_ORDER =
      (left, right) -> {
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        int length = Math.min(leftBytes.length, rightBytes.length);
        for (int index = 0; index < length; index++) {
          int compared =
              Integer.compare(
                  Byte.toUnsignedInt(leftBytes[index]), Byte.toUnsignedInt(rightBytes[index]));
          if (compared != 0) {
            return compared;
          }
        }
        return Integer.compare(leftBytes.length, rightBytes.length);
      };
  private static final Comparator<SourceIdentity> SOURCE_IDENTITY_ORDER =
      Comparator.comparing(SourceIdentity::file, UTF8_ORDER)
          .thenComparingInt(SourceIdentity::startLine)
          .thenComparingInt(SourceIdentity::endLine)
          .thenComparing(SourceIdentity::snippet, UTF8_ORDER);

  private final StructuredModelProvider provider;
  private final ModelJobExecutionConfiguration modelJobs;
  private final boolean boundedReading;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();

  public DefaultBusinessProcessDiscovery(StructuredModelProvider provider) {
    this(Objects.requireNonNull(provider, "structured model provider"), null, false);
  }

  private DefaultBusinessProcessDiscovery(ModelJobExecutionConfiguration modelJobs) {
    this(null, Objects.requireNonNull(modelJobs, "model job execution configuration"), false);
  }

  private DefaultBusinessProcessDiscovery(
      StructuredModelProvider provider, ModelJobExecutionConfiguration modelJobs, boolean boundedReading) {
    this.provider = provider;
    this.modelJobs = modelJobs;
    this.boundedReading = boundedReading;
  }

  /** Selects the bounded request contract for the caller's current Step05 execution. */
  public DefaultBusinessProcessDiscovery withBoundedProcessReading() {
    return new DefaultBusinessProcessDiscovery(provider, modelJobs, true);
  }

  /**
   * Creates process discovery using the run's configured routing, concurrency, and reuse source.
   */
  public static DefaultBusinessProcessDiscovery forExecution(
      ModelJobExecutionConfiguration modelJobs) {
    return new DefaultBusinessProcessDiscovery(modelJobs);
  }

  /** Creates the typed ontology seam using the run's configured model-job execution bindings. */
  public static DefaultBusinessProcessDiscovery withModelJobs(
      ModelJobExecutionConfiguration modelJobs) {
    return new DefaultBusinessProcessDiscovery(modelJobs);
  }

  @Override
  public OntologyDiscoveryResult discover(OntologyDiscoveryRequest request) {
    if (modelJobs == null) {
      throw new IllegalStateException("ontology pair discovery requires model-job execution configuration");
    }
    return new OntologyDiscoveryCoordinator(modelJobs).discover(request);
  }

  @Override
  public ProcessDiscoveryResult discover(ProcessDiscoveryRequest request) {
    CatalogSample sample = discoverCatalogSample(request);
    List<ReadingPacket> packets = prepareReadingPackets(sample, sample.catalog.candidates());
    CatalogResult catalog = finalCatalog(sample, packets);
    SourceNormalization sourceNormalization = normalizeSources(sample.corpus, packets);
    List<CandidateResult> candidateResults =
        reconstructReadingPackets(
            packets, sourceNormalization, sample.corpus, sample.request.profile());
    Consolidated consolidated =
        consolidate(catalog, candidateResults, sample.corpus, sample.request.profile());
    return new ProcessDiscoveryResult(
        consolidated.catalog(),
        consolidated.coverage(),
        packetSources(sample.corpus, sourceNormalization.finalPacketList()),
        sample.request.outputRunId(),
        sample.request.activities().checkpoint(),
        sample.request.materials() == null ? null : sample.request.materials().checkpoint(),
        sample.request.codeReadingMaterialCheckpoint());
  }

  private CatalogInput openCatalogInput(ProcessDiscoveryRequest request) {
    Objects.requireNonNull(request, "process discovery request");
    FrozenProcessSourceCorpus sourceText;
    FrozenCorpus corpus;
    if (request.usesCodeReadingMaterials()) {
      sourceText =
          new FrozenProcessSourceCorpus(
              request.sourceTextReader().reopen(request.sourceInventoryReference()));
      corpus = FrozenCorpus.open(request.activities(), request.codeReadingMaterials(), sourceText);
    } else {
      sourceText = null;
      corpus = FrozenCorpus.open(request.activities(), request.materials());
    }
    List<ActivityIndexCard> cards =
        corpus.activities().stream()
            .map(
                activity ->
                    ActivityIndexCard.from(activity, corpus.sourceGroup(activity.activityId())))
            .toList();
    if (!request.usesCodeReadingMaterials() && request.sourceTextReader() != null) {
      sourceText =
          new FrozenProcessSourceCorpus(
              request.sourceTextReader().reopen(request.sourceInventoryReference()));
    }
    ReadingNavigation navigation = boundedReading && request.usesCodeReadingMaterials()
        ? ReadingNavigation.create(cards, corpus, sourceText) : null;
    return new CatalogInput(corpus, sourceText, cards, navigation);
  }

  /** Opens the fixed corpus and completes the real catalog stage without reconstructing candidates. */
  CatalogSample discoverCatalogSample(ProcessDiscoveryRequest request) {
    CatalogInput input = openCatalogInput(request);
    FrozenCorpus corpus = input.corpus();
    FrozenProcessSourceCorpus sourceText = input.sourceText();
    List<ActivityIndexCard> cards = input.cards();
    ReadingNavigation navigation = input.navigation();
    CatalogCapacityPlan capacityPlan = null;
    if (request.savedCatalogInput() == null) {
      capacityPlan = navigation == null
          ? planCatalogCapacity(cards, corpus, sourceText, request.profile(), request.focusQuestion())
          : planCatalogCapacity(cards, corpus, sourceText, request.profile(), request.focusQuestion(), navigation);
    }
    CatalogResult savedOrNewCatalog =
        capacityPlan == null
            ? reopenCatalogInput(request.savedCatalogInput(), cards)
            : discoverCatalog(cards, request.profile(), capacityPlan);
    MaterialSelection selection = navigation == null
        ? selectMaterials(savedOrNewCatalog, cards, corpus, sourceText, request, capacityPlan)
        : assessCatalog(savedOrNewCatalog, cards, sourceText, request, capacityPlan, navigation);
    CatalogResult catalog =
        selection.catalogWith(selection.candidates(), selection.changedDispositions(), cards);
    return new CatalogSample(request, corpus, cards, catalog, selection, sourceText, navigation);
  }

  /** Read-only capacity and physical-start bound for fresh bounded Step07 execution. */
  public ProcessCapacityPreparation prepareCapacity(ProcessDiscoveryRequest request) {
    Objects.requireNonNull(request, "process discovery request");
    if (!boundedReading || !request.usesCodeReadingMaterials() || request.savedCatalogInput() != null) {
      throw failure("PROCESS_CAPACITY_PREFLIGHT_REQUIRES_FRESH_BOUNDED_STEP05");
    }
    CatalogInput input = openCatalogInput(request);
    ProcessDiscoveryProfile profile = request.profile();
    CatalogCapacityPlan plan = planCatalogCapacity(input.cards(), input.corpus(), input.sourceText(),
        profile, request.focusQuestion(), input.navigation(), false);
    List<ProcessRequestCapacity> requests = new ArrayList<>();
    int shardCount = plan.shards().size();
    ObjectNode finalCatalogSchema;
    ModelJobProviderBinding summary = binding("repositorySummary", 0);
    if (shardCount == 1) {
      List<ActivityIndexCard> shard = plan.shards().get(0);
      ObjectNode body = catalogInput(shard, List.of());
      finalCatalogSchema = catalogSchema(shard);
      addPairCapacity(requests, "business-catalog", CATALOG_DRAFT, CATALOG_REVIEW,
          body, canonicalJson.encodeCanonical(body).size(),
          finalCatalogSchema, plan.mergeOutputBytes(), profile, summary);
    } else {
      for (int ordinal = 0; ordinal < shardCount; ordinal++) {
        List<ActivityIndexCard> shard = plan.shards().get(ordinal);
        ObjectNode body = catalogShardInput(shard, ordinal, shardCount);
        addPairCapacity(requests, "business-catalog-shard-" + ordinal, CATALOG_SHARD_DRAFT, CATALOG_SHARD_REVIEW,
            body, canonicalJson.encodeCanonical(body).size(), catalogSchema(shard),
            plan.shardOutputBytes().get(ordinal), profile, binding("processGroup", ordinal));
      }
      finalCatalogSchema = mergedCatalogSchema(plan.references().localIds());
      addPairCapacity(requests, "business-catalog-merge", CATALOG_MERGE_DRAFT, CATALOG_MERGE_REVIEW,
          plan.mergeBase(), plan.maximumMergeInputBytes(), finalCatalogSchema, plan.mergeOutputBytes(),
          profile, summary);
    }
    int catalogStarts = requests.size();
    requests.add(requestCapacity("process-global-assessment", GLOBAL_ASSESSMENT, plan.selectionBase(),
        plan.maximumSelectionInputBytes(), plan.selectionSchema(), profile.maxModelOutputBytes(), profile,
        summary));
    // Only the saved catalog REVIEW and global assessment can create a candidate entering this graph.
    long maximumCandidates = input.cards().isEmpty() ? 0
        : (long) plan.mergeOutputBytes() / minimumCandidateObjectBytes(finalCatalogSchema, "candidateProcesses")
            + (long) profile.maxModelOutputBytes()
                / minimumCandidateObjectBytes(plan.selectionSchema(), "candidateChanges");
    long maximumStarts = catalogStarts + 1L + maximumCandidates * 5 + (maximumCandidates == 0 ? 0 : 2);
    return new ProcessCapacityPreparation(input.cards().size(), shardCount, catalogStarts, 1,
        maximumCandidates, maximumStarts, requests);
  }

  private int minimumCandidateObjectBytes(ObjectNode schema, String field) {
    ObjectNode lowerBound = JsonNodeFactory.instance.objectNode();
    schema.at("/properties/" + field + "/items/required")
        .forEach(key -> lowerBound.put(key.asText(), 0)); // Every JSON field value occupies at least one byte.
    return canonicalJson.encodeCanonical(lowerBound).size();
  }

  private void addPairCapacity(List<ProcessRequestCapacity> requests, String taskId, String draftKind,
      String reviewKind, ObjectNode body, long maximumInputBytes, ObjectNode schema, int outputBytes,
      ProcessDiscoveryProfile profile, ModelJobProviderBinding binding) {
    requests.add(requestCapacity(taskId + "-draft", draftKind, body, maximumInputBytes, schema,
        outputBytes, profile, binding));
    requests.add(requestCapacity(taskId + "-review", reviewKind, body,
        maximumInputBytes + outputBytes + 15L, schema, outputBytes, profile, binding));
  }

  private ProcessRequestCapacity requestCapacity(String taskId, String kind, ObjectNode fixedBody,
      long maximumInputBytes, ObjectNode schema, int outputBytes, ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    ImmutableBytes body = canonicalJson.encodeCanonical(fixedBody);
    ImmutableBytes schemaBytes = canonicalJson.encodeCanonical(schema);
    int room = availableInputBytes(taskId, kind, schema, outputBytes, profile, binding);
    if (maximumInputBytes > room) throw capacityFailure(kind, taskId, maximumInputBytes, room, false);
    StructuredModelRequest fixed = new StructuredModelRequest(taskId, kind,
        BusinessProcessPromptCatalog.instructionsFor(kind), body, schemaBytes, outputBytes);
    long maximumPromptUnits = fixed.presentedPrompt().length() + maximumInputBytes - body.size();
    return new ProcessRequestCapacity(taskId, kind, body.size(), maximumInputBytes, room,
        schemaBytes.size(), outputBytes, maximumPromptUnits, providedPromptLimit(binding));
  }

  public record ProcessCapacityPreparation(int activityCount, int catalogShards, int catalogStarts,
      int globalStarts, long maximumCandidates, long maximumPhysicalStarts,
      List<ProcessRequestCapacity> preDispatchRequests) {
    public ProcessCapacityPreparation {
      preDispatchRequests = List.copyOf(preDispatchRequests);
    }
  }

  public record ProcessRequestCapacity(String taskId, String taskKind, int fixedInputBytes,
      long maximumInputBytes, int inputLimitBytes, int schemaBytes, int reservedOutputBytes,
      long maximumPromptUtf16Units, Integer promptLimitUtf16Units) {}

  /**
   * Verifies the persisted execution selection against an independently reopened source basis
   * before opening a corpus or invoking the catalog provider.
   */
  CatalogSample discoverCatalogSample(
      ProcessDiscoveryRequest request,
      SelectedSourceBasis expectedFromSavedRequest,
      SelectedSourceBasis actualFromReopenedUpstream) {
    SourceBasisGuard.requireMatch(expectedFromSavedRequest, actualFromReopenedUpstream);
    return discoverCatalogSample(request);
  }

  /**
   * Reconstructs a chosen catalog subset while preserving each candidate's full-catalog ordinal.
   */
  List<String> reconstructSelected(CatalogSample sample, List<String> selectedCandidateIds) {
    return reconstructSelectedPreview(sample, selectedCandidateIds).candidates().stream()
        .map(CandidatePreview::candidateId)
        .toList();
  }

  /** Exports every final typed fragment without consolidation, coverage closing or publication. */
  SelectedPreview reconstructSelectedPreview(
      CatalogSample sample, List<String> selectedCandidateIds) {
    Objects.requireNonNull(sample, "catalog sample");
    Objects.requireNonNull(selectedCandidateIds, "selected candidate IDs");
    if (selectedCandidateIds.isEmpty()
        || new LinkedHashSet<>(selectedCandidateIds).size() != selectedCandidateIds.size()) {
      throw failure("PROCESS_ACCEPTANCE_SAMPLE_SELECTION_INVALID");
    }
    Set<String> selected = Set.copyOf(selectedCandidateIds);
    Set<String> known =
        sample.catalog.candidates().stream()
            .map(Candidate::candidateId)
            .collect(Collectors.toSet());
    if (!known.containsAll(selected)) {
      throw failure("PROCESS_ACCEPTANCE_SAMPLE_UNKNOWN_CANDIDATE");
    }

    List<Candidate> candidates =
        sample.catalog.candidates().stream()
            .filter(candidate -> selected.contains(candidate.candidateId()))
            .toList();
    List<ReadingPacket> packets = prepareReadingPackets(sample, candidates);
    SourceNormalization normalization = normalizeSources(sample.corpus, packets);
    Map<String, CandidateResult> results =
        reconstructReadingPackets(packets, normalization, sample.corpus, sample.request.profile())
            .stream()
            .collect(
                Collectors.toMap(result -> result.candidate().candidateId(), Function.identity()));
    List<CandidatePreview> previews =
        packets.stream()
            .map(
                packet -> {
                  CandidateResult result = results.get(packet.candidate().candidateId());
                  return new CandidatePreview(
                      packet.candidate().candidateId(),
                      packet.ordinal(),
                      result.disposition(),
                      result.reason(),
                      result.processes());
                })
            .toList();
    Set<String> referenced =
        previews.stream()
            .flatMap(preview -> preview.processes().stream())
            .flatMap(process -> process.sourceRefs().stream())
            .collect(Collectors.toSet());
    List<SourceReference> sources =
        packetSources(sample.corpus, normalization.finalPacketList()).stream()
            .filter(source -> referenced.contains(source.ref()))
            .toList();
    return new SelectedPreview(previews, sources);
  }

  private CatalogResult reopenCatalogInput(
      ImmutableBytes savedCatalogInput, List<ActivityIndexCard> cards) {
    JsonNode parsed = canonicalJson.parseCanonical(savedCatalogInput);
    if (!(parsed instanceof ObjectNode saved)
        || !"model-job-reviewed-result-v2".equals(nullableText(saved.path("schemaVersion")))
        || !"COMPLETED".equals(nullableText(saved.path("status")))
        || !(saved.path("draft") instanceof ObjectNode draft)
        || !(saved.path("review") instanceof ObjectNode review)) {
      throw failure("PROCESS_CATALOG_INPUT_INVALID");
    }
    return parseMergedCatalogReview(draft, review, cards);
  }

  private MaterialSelection selectMaterials(
      CatalogResult catalog,
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryRequest request,
      CatalogCapacityPlan capacityPlan) {
    CatalogActivityReferences references = capacityPlan == null ? null : capacityPlan.references();
    ObjectNode input = references == null
        ? materialSelectionInput(catalog, cards, corpus, sourceText, request.focusQuestion())
        : compactMaterialSelectionInput(capacityPlan.selectionBase(), catalog, references);
    ObjectNode schema = references == null
        ? materialSelectionSchema(cards, corpus, sourceText)
        : capacityPlan.selectionSchema();
    requireInputCapacity(
        input, request.profile(), "PROCESS_MATERIAL_SELECTION_INPUT_CAPACITY_EXCEEDED");
    return singleDecision(
        MATERIAL_SELECTION,
        "process-material-selection",
        input,
        schema,
        request.profile(),
        binding("repositorySummary", 0),
        "process-reading-selection",
        value -> parseMaterialSelection(
            references == null ? value : references.expandSelection(value), catalog, cards));
  }

  private MaterialSelection assessCatalog(
      CatalogResult catalog, List<ActivityIndexCard> cards, FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryRequest request, CatalogCapacityPlan capacityPlan, ReadingNavigation navigation) {
    ObjectNode base = capacityPlan == null
        ? globalAssessmentInput(cards, sourceText, request.focusQuestion(), navigation.references())
        : capacityPlan.selectionBase();
    ObjectNode schema = capacityPlan == null
        ? globalAssessmentSchema(navigation.references().localIds()) : capacityPlan.selectionSchema();
    ObjectNode input = compactMaterialSelectionInput(base, catalog, navigation.references());
    return boundedDecision(GLOBAL_ASSESSMENT, "process-global-assessment", input, schema,
        request.profile(), binding("repositorySummary", 0), "process-global-assessment", value -> {
          ObjectNode expanded = navigation.references().expandSelection(value);
          for (JsonNode candidate : array(expanded, "candidateChanges")) {
            object(candidate).putArray("initialReadingRequests");
          }
          MaterialSelection selected = parseMaterialSelection(expanded, catalog, cards);
          if (selected.candidates().stream().map(Candidate::localId).distinct().count()
              != selected.candidates().size()) {
            throw failure("PROCESS_MATERIAL_SELECTION_DUPLICATE_CANDIDATE");
          }
          return selected;
        });
  }

  private ObjectNode globalAssessmentInput(
      List<ActivityIndexCard> cards, FrozenProcessSourceCorpus sourceText,
      String focusQuestion, CatalogActivityReferences references) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.put("task", GLOBAL_ASSESSMENT);
    input.set("activityIndex", activityDirectory(cards, references, true));
    ArrayNode descriptions = input.putArray("projectDescriptions");
    sourceText.files().forEach(file -> addProjectDescription(sourceText, file, descriptions));
    input.putArray("savedCatalogCandidates");
    input.putArray("savedActivityDispositions");
    input.put("focusQuestion", focusQuestion);
    return input;
  }

  private List<SourceReadRequest> selectCandidateMaterials(
      int ordinal, Candidate candidate, ObjectNode investigationContext, FrozenCorpus corpus,
      ProcessDiscoveryRequest request, ReadingNavigation navigation) {
    ObjectNode input = JsonNodeFactory.instance.objectNode().put("task", CANDIDATE_MATERIAL);
    CatalogActivityReferences references = navigation.references();
    input.set("candidate", references.localCandidate(candidate.toJson()));
    input.set("investigationQuestions", investigationContext.path("investigationQuestions"));
    ArrayNode members = input.putArray("activityMembers");
    candidate.uses().stream().map(CandidateUse::activityId).distinct().forEach(activityId ->
        members.add(references.navigationCard(activityId, corpus)));
    ArrayNode context = input.putArray("contextActivities");
    candidate.contextActivityIds().forEach(activityId ->
        context.add(references.navigationCard(activityId, corpus)));
    navigation.addSourceMenus(input);
    return boundedDecision(CANDIDATE_MATERIAL,
        "process-candidate-material-" + idSuffix(candidate.candidateId()), input,
        candidateMaterialSchema(candidate, navigation), request.profile(), binding("processGroup", ordinal),
        "process-candidate-material", value -> {
          if (!candidate.candidateId().equals(text(value, "candidateId"))) {
            throw failure("PROCESS_CANDIDATE_MATERIAL_OWNER_INVALID");
          }
          return requireBoundedReadRequests(array(value, "initialReadingRequests"), navigation);
        });
  }

  private List<SourceReadRequest> requireBoundedReadRequests(ArrayNode values, ReadingNavigation navigation) {
    List<SourceReadRequest> requests = sourceReadRequests(values);
    for (SourceReadRequest request : requests) {
      if (("SOURCE_REF".equals(request.kind()) && !navigation.sourceLocators().has(request.sourceRef()))
          || (!"SOURCE_REF".equals(request.kind()) && !navigation.fileKeys().contains(request.fileKey()))) {
        throw failure("PROCESS_READING_REQUEST_INVALID");
      }
    }
    return requests;
  }

  private ObjectNode materialSelectionInput(
      CatalogResult catalog,
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      String focusQuestion) {
    return materialSelectionInput(catalog, cards, corpus, sourceText, focusQuestion, null);
  }

  private ObjectNode materialSelectionInput(
      CatalogResult catalog,
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      String focusQuestion,
      CatalogActivityReferences references) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.put("task", MATERIAL_SELECTION);
    ArrayNode candidates = input.putArray("savedCatalogCandidates");
    catalog.candidates().forEach(candidate -> candidates.add(candidate.toJson()));
    ArrayNode dispositions = input.putArray("savedActivityDispositions");
    catalog
        .activityDispositions()
        .forEach(
            disposition -> {
              ObjectNode item = dispositions.addObject();
              item.put("activityId", disposition.activityId());
              item.put("disposition", disposition.disposition());
              item.put("reason", disposition.reason());
            });
    ArrayNode activities = input.putArray("activityIndexCards");
    cards.forEach(card -> {
      ObjectNode navigation = card.toNavigationJson(corpus, references != null);
      if (references != null) {
        navigation.put("activityId", references.localId(card.activityId()));
      }
      activities.add(navigation);
    });
    ArrayNode files = input.putArray("files");
    ArrayNode descriptions = input.putArray("projectDescriptions");
    if (sourceText != null) {
      sourceText
          .files()
          .forEach(
              file -> {
                ObjectNode item = files.addObject();
                item.put("fileKey", file.fileKey());
                item.put("path", file.path());
                item.put("mediaType", file.mediaType());
                item.put("sizeBytes", file.sizeBytes());
                item.put("lineCount", file.lineCount());
                addProjectDescription(sourceText, file, descriptions);
              });
    }
    if (focusQuestion == null) {
      input.putNull("focusQuestion");
    } else {
      input.put("focusQuestion", focusQuestion);
    }
    String instruction = "先从已保存项目说明与全部导航提出可修正的系统/业务假设，再提出调查问题、跨活动候选和实际阅读请求；旧目录是输入，不新增分类调用，也不编写详细过程。";
    if (references != null) {
      instruction += "活动编号沿用合并索引。已存候选按candidateLocalId引用，候选范围沿用原用途。";
    }
    input.put("instruction", instruction);
    return input;
  }

  private static void addProjectDescription(
      FrozenProcessSourceCorpus sourceText, FrozenProcessSourceCorpus.SourceFile file,
      ArrayNode descriptions) {
    String name = file.path().substring(file.path().lastIndexOf('/') + 1);
    if (name.equalsIgnoreCase("README") || name.toUpperCase(java.util.Locale.ROOT).startsWith("README.")) {
      FrozenProcessSourceCorpus.SourceText description =
          sourceText.read(file.fileKey(), FrozenProcessSourceCorpus.ReadRange.wholeFile());
      descriptions.addObject().put("fileKey", file.fileKey()).put("path", description.path())
          .put("complete", description.complete()).put("text", description.text());
    }
  }

  private static ObjectNode compactMaterialSelectionInput(
      ObjectNode base, CatalogResult catalog, CatalogActivityReferences references) {
    ObjectNode input = base.deepCopy();
    ArrayNode candidates = input.putArray("savedCatalogCandidates");
    for (Candidate candidate : catalog.candidates()) {
      ObjectNode value = candidate.toJson();
      value.remove(List.of("candidateId", "scope", "contextActivityIds"));
      references.remapUses(value.path("activityUses"), false);
      candidates.add(value);
    }
    ArrayNode dispositions = input.putArray("savedActivityDispositions");
    for (ProcessCoverage.ActivityDisposition disposition : catalog.activityDispositions()) {
      dispositions.addObject().put("activityId", references.localId(disposition.activityId()))
          .put("disposition", disposition.disposition()).put("reason", disposition.reason());
    }
    return input;
  }

  private MaterialSelection parseMaterialSelection(
      ObjectNode value, CatalogResult baseline, List<ActivityIndexCard> cards) {
    Set<String> activityIds =
        cards.stream().map(ActivityIndexCard::activityId).collect(Collectors.toSet());
    Map<String, Candidate> changes = new LinkedHashMap<>();
    Map<String, List<SourceReadRequest>> initialRequests = new LinkedHashMap<>();
    Map<String, List<String>> questions = new LinkedHashMap<>();
    ObjectNode assessment = parseSystemAssessment(object(value.path("systemAssessment")));
    for (JsonNode item : array(value, "candidateChanges")) {
      ObjectNode change = object(item);
      String localId = text(change, "candidateLocalId");
      Candidate candidate = candidate(change, activityIds, true);
      if (changes.put(localId, candidate) != null) {
        throw failure("PROCESS_MATERIAL_SELECTION_DUPLICATE_CANDIDATE");
      }
      initialRequests.put(localId, sourceReadRequests(array(change, "initialReadingRequests")));
      questions.put(localId, strings(change, "investigationQuestions"));
    }
    Map<String, Candidate> original =
        baseline.candidates().stream()
            .collect(Collectors.toMap(Candidate::localId, Function.identity()));
    Set<String> replaced = new HashSet<>();
    Set<String> decided = new HashSet<>();
    for (JsonNode item : array(value, "oldCandidateDecisions")) {
      ObjectNode decision = object(item);
      String localId = text(decision, "candidateLocalId");
      String disposition = text(decision, "disposition");
      if (!original.containsKey(localId) || !decided.add(localId)) {
        throw failure("PROCESS_MATERIAL_SELECTION_OLD_CANDIDATE_INVALID");
      }
      if ("KEEP".equals(disposition)) {
        if (!array(decision, "replacementCandidateLocalIds").isEmpty()) {
          throw failure("PROCESS_MATERIAL_SELECTION_OLD_CANDIDATE_INVALID");
        }
      } else if ("REPLACE".equals(disposition)) {
        List<String> replacements = strings(decision, "replacementCandidateLocalIds");
        if (replacements.isEmpty() || !changes.keySet().containsAll(replacements)) {
          throw failure("PROCESS_MATERIAL_SELECTION_OLD_CANDIDATE_INVALID");
        }
        replaced.add(localId);
      } else {
        throw failure("PROCESS_MATERIAL_SELECTION_OLD_CANDIDATE_INVALID");
      }
      text(decision, "reason");
    }
    List<Candidate> candidates = new ArrayList<>();
    original.values().stream()
        .filter(candidate -> !replaced.contains(candidate.localId()))
        .forEach(candidates::add);
    candidates.addAll(changes.values());
    if (candidates.stream().map(Candidate::candidateId).distinct().count() != candidates.size()) {
      throw failure("PROCESS_MATERIAL_SELECTION_DUPLICATE_CANDIDATE");
    }
    candidates.sort(Comparator.comparing(Candidate::candidateId, UTF8_ORDER));
    return new MaterialSelection(
        baseline,
        List.copyOf(candidates),
        Map.copyOf(initialRequests),
        activityDispositions(array(value, "changedActivityDispositions"), cards),
        assessment,
        Map.copyOf(questions));
  }

  private ObjectNode parseSystemAssessment(ObjectNode assessment) {
    text(assessment, "description");
    for (JsonNode item : array(assessment, "typeHypotheses")) {
      ObjectNode type = object(item);
      text(type, "label");
      strings(type, "basis");
      strings(type, "uncertainties");
    }
    Set<String> keys = new HashSet<>();
    for (JsonNode item : array(assessment, "businessHypotheses")) {
      ObjectNode hypothesis = object(item);
      if (!keys.add(text(hypothesis, "key"))) {
        throw failure("PROCESS_SYSTEM_ASSESSMENT_DUPLICATE_HYPOTHESIS");
      }
      text(hypothesis, "name");
      text(hypothesis, "hypothesis");
      text(hypothesis, "whyInvestigate");
      text(hypothesis, "refutingObservation");
      strings(hypothesis, "questions");
    }
    return assessment.deepCopy();
  }

  private ObjectNode investigationContext(CatalogSample sample, Candidate candidate) {
    ObjectNode context = JsonNodeFactory.instance.objectNode();
    if (sample.request.focusQuestion() == null) {
      context.putNull("focusQuestion");
    } else {
      context.put("focusQuestion", sample.request.focusQuestion());
    }
    context.set("systemAssessment", sample.selection.systemAssessment().deepCopy());
    strings(
        context.putArray("investigationQuestions"),
        sample.selection.investigationQuestions().getOrDefault(candidate.localId(), List.of()));
    return context;
  }

  private ReadingPacket prepareReadingPacket(
      int ordinal,
      Candidate candidate,
      List<SourceReadRequest> initialRequests,
      ObjectNode investigationContext,
      List<ProcessCoverage.ActivityDisposition> selectionChanges,
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryRequest request,
      ReadingNavigation navigation) {
    List<SourceReadRequest> requested = navigation == null ? initialRequests
        : selectCandidateMaterials(ordinal, candidate, investigationContext, corpus, request, navigation);
    PacketMaterials initial =
        packetMaterials(
            candidate,
            candidate.contextActivityIds(),
            requested,
            corpus,
            sourceText,
            List.of(),
            1,
            "INITIAL");
    ReadingPacket initialPacket =
        new ReadingPacket(
            ordinal,
            candidate,
            initial.activityIds(),
            initial.sources(),
            initial.limitations(),
            selectionChanges,
            List.of(),
            investigationContext,
            readingSelections(
                initial.readingRecords(),
                List.of(),
                initial.readingRecords().stream().map(ReadingRecord::recordId).toList(),
                List.of(),
                initial.sources()));
    ObjectNode input = readingCheckInput(initialPacket, corpus, cards, sourceText,
        initial.readingRecords(), navigation);
    ObjectNode schema = readingCheckSchema(initialPacket, corpus, cards, sourceText, navigation);
    ReadingCheck check;
    if (navigation == null) {
      requireInputCapacity(input, request.profile(), "PROCESS_READING_CHECK_INPUT_CAPACITY_EXCEEDED");
      check = singleDecision(READING_CHECK, "process-reading-check-" + idSuffix(candidate.candidateId()),
          input, schema, request.profile(), binding("processGroup", ordinal), "process-reading-check",
          value -> parseReadingCheck(value, candidate, cards, initial.readingRecords()));
    } else {
      check = boundedDecision(BOUNDED_READING_CHECK,
          "process-bounded-reading-check-" + idSuffix(candidate.candidateId()), input, schema,
          request.profile(), binding("processGroup", ordinal), "process-bounded-reading-check", value -> {
            requireBoundedReadRequests(array(value, "supplementaryRequests"), navigation);
            return parseReadingCheck(navigation.references().expandReadingCheck(value), candidate,
                cards, initial.readingRecords());
          });
    }
    List<ReadingRecord> retained =
        initial.readingRecords().stream()
            .filter(record -> check.retainedReadingRecordIds().contains(record.recordId()))
            .toList();
    PacketMaterials supplemented =
        packetMaterials(
            check.candidate(),
            check.contextActivityIds(),
            check.supplementaryRequests(),
            corpus,
            sourceText,
            retained,
            initial.readingRecords().size() + 1,
            "SUPPLEMENTARY");
    List<ProcessCoverage.ActivityDisposition> changes = new ArrayList<>(selectionChanges);
    changes.addAll(check.changedDispositions());
    return new ReadingPacket(
        ordinal,
        check.candidate(),
        supplemented.activityIds(),
        supplemented.sources(),
        java.util.stream.Stream.concat(
                initial.limitations().stream(), supplemented.limitations().stream())
            .distinct()
            .toList(),
        List.copyOf(changes),
        check.unresolvedQuestions(),
        investigationContext,
        readingSelections(
            initial.readingRecords(),
            supplemented.readingRecords().stream()
                .filter(record -> "SUPPLEMENTARY".equals(record.stage()))
                .toList(),
            check.retainedReadingRecordIds(),
            check.selectionNotes(),
            supplemented.sources()));
  }

  private List<ReadingPacket> prepareReadingPackets(
      CatalogSample sample, List<Candidate> candidates) {
    List<IndexedCandidateSelection> selected = new ArrayList<>();
    for (int ordinal = 0; ordinal < sample.catalog.candidates().size(); ordinal++) {
      Candidate candidate = sample.catalog.candidates().get(ordinal);
      if (candidates.contains(candidate)) {
        selected.add(new IndexedCandidateSelection(ordinal, candidate));
      }
    }
    if (modelJobs == null) {
      return selected.stream()
          .map(
              selection ->
                  prepareReadingPacket(
                      selection.ordinal(),
                      selection.candidate(),
                      sample
                          .selection
                          .initialRequests()
                          .getOrDefault(selection.candidate().localId(), List.of()),
                      investigationContext(sample, selection.candidate()),
                      sample.selection.changedDispositions(),
                      sample.cards,
                      sample.corpus,
                      sample.sourceText,
                      sample.request, sample.navigation))
          .toList();
    }
    List<BoundedModelJobExecutor.ModelJob<ReadingPacket>> jobs = new ArrayList<>();
    for (IndexedCandidateSelection selection : selected) {
      Candidate candidate = selection.candidate();
      int ordinal = selection.ordinal();
      ModelJobProviderBinding binding = binding("processGroup", ordinal);
      ObjectNode packetSeed = JsonNodeFactory.instance.objectNode();
      packetSeed.put("candidateId", candidate.candidateId());
      packetSeed.put("ordinal", ordinal);
      jobs.add(
          new BoundedModelJobExecutor.ModelJob<>(
              "process-reading-check-" + idSuffix(candidate.candidateId()),
              sha256(canonicalJson.encodeCanonical(packetSeed)),
              binding,
              () ->
                  prepareReadingPacket(
                      ordinal,
                      candidate,
                      sample
                          .selection
                          .initialRequests()
                          .getOrDefault(candidate.localId(), List.of()),
                      investigationContext(sample, candidate),
                      sample.selection.changedDispositions(),
                      sample.cards,
                      sample.corpus,
                      sample.sourceText,
                      sample.request, sample.navigation)));
    }
    return executor().execute(jobs, ignored -> {}).stream()
        .map(BoundedModelJobExecutor.CompletedJob::result)
        .sorted(Comparator.comparingInt(ReadingPacket::ordinal))
        .toList();
  }

  private CatalogResult finalCatalog(CatalogSample sample, List<ReadingPacket> packets) {
    return sample.selection.catalogWith(
        packets.stream().map(ReadingPacket::candidate).toList(),
        packets.stream().flatMap(packet -> packet.changedDispositions().stream()).toList(),
        sample.cards);
  }

  private ObjectNode materialSelectionSchema(
      List<ActivityIndexCard> cards, FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText) {
    return materialSelectionSchemaForReferences(cardIds(cards), corpus, sourceText);
  }

  private ObjectNode materialSelectionSchemaForReferences(
      List<String> activityIds, FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText) {
    ObjectNode root = objectSchema();
    ObjectNode properties = root.putObject("properties");
    properties.set("systemAssessment", systemAssessmentSchema());
    properties.set(
        "candidateChanges", arraySchema(selectionCandidateSchema(activityIds, corpus, sourceText)));
    properties.set("oldCandidateDecisions", arraySchema(oldCandidateDecisionSchema()));
    properties.set("changedActivityDispositions", arraySchema(activityDispositionSchema(activityIds)));
    required(
        root,
        "systemAssessment",
        "candidateChanges",
        "oldCandidateDecisions",
        "changedActivityDispositions");
    return root;
  }

  private ObjectNode globalAssessmentSchema(List<String> activityIds) {
    ObjectNode schema = objectSchema();
    schema.putObject("$defs").set("globalActivityId", activityIds.isEmpty() ? textSchema() : enumSchema(activityIds));
    ObjectNode properties = schema.putObject("properties");
    properties.set("systemAssessment", systemAssessmentSchema());
    ObjectNode candidate = objectSchema();
    ObjectNode fields = candidate.putObject("properties");
    for (String field : List.of("candidateLocalId", "name", "purpose", "scope")) {
      fields.set(field, textSchema());
    }
    fields.set("activityUses", arraySchema(readingCheckCandidateUseSchema()));
    fields.set("contextActivityIds", enumArrayReferenceSchema("globalActivityId", activityIds));
    fields.set("investigationQuestions", stringsSchema());
    required(candidate, "candidateLocalId", "name", "purpose", "scope", "activityUses",
        "contextActivityIds", "investigationQuestions");
    ObjectNode changes = arraySchema(candidate);
    ObjectNode dispositions = arraySchema(readingCheckActivityDispositionSchema());
    if (activityIds.isEmpty()) {
      changes.put("maxItems", 0);
      dispositions.put("maxItems", 0);
    }
    properties.set("candidateChanges", changes);
    properties.set("oldCandidateDecisions", arraySchema(oldCandidateDecisionSchema()));
    properties.set("changedActivityDispositions", dispositions);
    required(schema, "systemAssessment", "candidateChanges", "oldCandidateDecisions",
        "changedActivityDispositions");
    return schema;
  }

  private ObjectNode candidateMaterialSchema(Candidate candidate, ReadingNavigation navigation) {
    ObjectNode schema = objectSchema();
    ObjectNode definitions = schema.putObject("$defs");
    definitions.set("frozenFileKey", enumSchema(navigation.fileKeys()));
    ObjectNode properties = schema.putObject("properties");
    properties.set("candidateId", enumSchema(List.of(candidate.candidateId())));
    properties.set("initialReadingRequests", arraySchema(boundedSourceReadRequestSchema(navigation)));
    required(schema, "candidateId", "initialReadingRequests");
    return schema;
  }

  private ObjectNode systemAssessmentSchema() {
    ObjectNode root = objectSchema();
    ObjectNode properties = root.putObject("properties");
    properties.set("description", textSchema());
    ObjectNode type = objectSchema();
    ObjectNode typeProperties = type.putObject("properties");
    typeProperties.set("label", textSchema());
    typeProperties.set("basis", stringsSchema());
    typeProperties.set("uncertainties", stringsSchema());
    required(type, "label", "basis", "uncertainties");
    properties.set("typeHypotheses", arraySchema(type));
    ObjectNode hypothesis = objectSchema();
    ObjectNode hypothesisProperties = hypothesis.putObject("properties");
    for (String field :
        List.of("key", "name", "hypothesis", "whyInvestigate", "refutingObservation")) {
      hypothesisProperties.set(field, textSchema());
    }
    hypothesisProperties.set("questions", stringsSchema());
    required(
        hypothesis,
        "key",
        "name",
        "hypothesis",
        "whyInvestigate",
        "refutingObservation",
        "questions");
    properties.set("businessHypotheses", arraySchema(hypothesis));
    required(root, "description", "typeHypotheses", "businessHypotheses");
    return root;
  }

  private ObjectNode readingCheckSchema(
      ReadingPacket packet,
      FrozenCorpus corpus,
      List<ActivityIndexCard> cards,
      FrozenProcessSourceCorpus sourceText,
      ReadingNavigation navigation) {
    ObjectNode root = objectSchema();
    List<String> activityIds = navigation == null ? cardIds(cards) : navigation.references().localIds();
    List<String> fileKeys =
        sourceText == null
            ? List.of()
            : sourceText.files().stream()
                .map(FrozenProcessSourceCorpus.SourceFile::fileKey)
                .sorted(UTF8_ORDER)
                .toList();
    ObjectNode definitions = root.putObject("$defs");
    definitions.set("globalActivityId", enumSchema(activityIds));
    definitions.set("frozenFileKey", enumSchema(fileKeys));
    ObjectNode properties = root.putObject("properties");
    properties.set("name", nullableTextSchema());
    properties.set("purpose", nullableTextSchema());
    properties.set("scope", nullableTextSchema());
    ObjectNode activityUses = arraySchema(readingCheckCandidateUseSchema());
    activityUses.put("minItems", 1);
    properties.set("activityUses", activityUses);
    properties.set("contextActivityIds", enumArrayReferenceSchema("globalActivityId", activityIds));
    properties.set("supplementaryRequests", arraySchema(navigation == null
        ? readingCheckSourceReadRequestSchema(corpus) : boundedSourceReadRequestSchema(navigation)));
    properties.set("unresolvedQuestions", stringsSchema());
    List<String> readingRecordIds = new ArrayList<>();
    packet
        .readingSelections()
        .path("initialReadingRecords")
        .forEach(record -> readingRecordIds.add(record.path("readingRecordId").asText()));
    properties.set("retainedReadingRecordIds", enumArraySchema(readingRecordIds));
    properties.set("selectionNotes", stringsSchema());
    properties.set(
        "changedActivityDispositions", arraySchema(readingCheckActivityDispositionSchema()));
    required(
        root,
        "name",
        "purpose",
        "scope",
        "activityUses",
        "contextActivityIds",
        "supplementaryRequests",
        "unresolvedQuestions",
        "retainedReadingRecordIds",
        "selectionNotes",
        "changedActivityDispositions");
    return root;
  }

  private ObjectNode readingCheckCandidateUseSchema() {
    ObjectNode use = objectSchema();
    ObjectNode properties = use.putObject("properties");
    properties.set("activityId", definitionReference("globalActivityId"));
    properties.set("role", enumSchema(CANDIDATE_ROLES.stream().sorted().toList()));
    properties.set("variant", textSchema());
    required(use, "activityId", "role", "variant");
    return use;
  }

  private ObjectNode readingCheckActivityDispositionSchema() {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("activityId", definitionReference("globalActivityId"));
    properties.set("disposition", enumSchema(ACTIVITY_DISPOSITIONS.stream().sorted().toList()));
    properties.set("reason", textSchema());
    required(schema, "activityId", "disposition", "reason");
    return schema;
  }

  private ObjectNode readingCheckSourceReadRequestSchema(FrozenCorpus corpus) {
    List<String> sourceRefs =
        corpus.sourceReferences().stream().map(SourceReference::ref).sorted(UTF8_ORDER).toList();
    return referencedFileReadRequests(sourceRefs, false);
  }

  private ObjectNode boundedSourceReadRequestSchema(ReadingNavigation navigation) {
    List<String> sources = new ArrayList<>();
    navigation.sourceLocators().fieldNames().forEachRemaining(sources::add);
    return referencedFileReadRequests(sources, true);
  }

  private ObjectNode referencedFileReadRequests(List<String> sourceRefs, boolean omitUnavailableSources) {
    ObjectNode variants = JsonNodeFactory.instance.objectNode();
    ArrayNode anyOf = variants.putArray("anyOf");
    if (!omitUnavailableSources || !sourceRefs.isEmpty()) {
      anyOf.add(sourceReadRequestVariant("SOURCE_REF", enumSchema(sourceRefs), null, false, false));
    }
    anyOf.add(
        sourceReadRequestVariant(
            "WHOLE_FILE", null, definitionReference("frozenFileKey"), false, false));
    anyOf.add(
        sourceReadRequestVariant(
            "FILE_RANGE", null, definitionReference("frozenFileKey"), true, false));
    anyOf.add(
        sourceReadRequestVariant(
            "LITERAL_SEARCH", null, definitionReference("frozenFileKey"), false, true));
    return variants;
  }

  private ObjectNode selectionCandidateSchema(
      List<String> activityIds, FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("candidateLocalId", textSchema());
    properties.set("name", textSchema());
    properties.set("purpose", textSchema());
    properties.set("scope", textSchema());
    properties.set("activityUses", arraySchema(candidateUseSchema(activityIds)));
    properties.set("contextActivityIds", enumArraySchema(activityIds));
    properties.set("investigationQuestions", stringsSchema());
    properties.set(
        "initialReadingRequests", arraySchema(sourceReadRequestSchema(corpus, sourceText)));
    required(
        schema,
        "candidateLocalId",
        "name",
        "purpose",
        "scope",
        "activityUses",
        "contextActivityIds",
        "investigationQuestions",
        "initialReadingRequests");
    return schema;
  }

  private ObjectNode oldCandidateDecisionSchema() {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("candidateLocalId", textSchema());
    properties.set("disposition", enumSchema(List.of("KEEP", "REPLACE")));
    properties.set("replacementCandidateLocalIds", stringsSchema());
    properties.set("reason", textSchema());
    required(schema, "candidateLocalId", "disposition", "replacementCandidateLocalIds", "reason");
    return schema;
  }

  private ObjectNode candidateUseSchema(List<String> activityIds) {
    ObjectNode use = objectSchema();
    ObjectNode properties = use.putObject("properties");
    properties.set("activityId", enumSchema(activityIds));
    properties.set("role", enumSchema(CANDIDATE_ROLES.stream().sorted().toList()));
    properties.set("variant", textSchema());
    required(use, "activityId", "role", "variant");
    return use;
  }

  private ObjectNode sourceReadRequestSchema(
      FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText) {
    List<String> sourceRefs =
        corpus.sourceReferences().stream().map(SourceReference::ref).sorted(UTF8_ORDER).toList();
    List<String> fileKeys =
        sourceText == null
            ? List.of()
            : sourceText.files().stream()
                .map(FrozenProcessSourceCorpus.SourceFile::fileKey)
                .sorted(UTF8_ORDER)
                .toList();
    ObjectNode variants = JsonNodeFactory.instance.objectNode();
    ArrayNode anyOf = variants.putArray("anyOf");
    anyOf.add(sourceReadRequestVariant("SOURCE_REF", enumSchema(sourceRefs), null, false, false));
    anyOf.add(sourceReadRequestVariant("WHOLE_FILE", null, enumSchema(fileKeys), false, false));
    anyOf.add(sourceReadRequestVariant("FILE_RANGE", null, enumSchema(fileKeys), true, false));
    anyOf.add(sourceReadRequestVariant("LITERAL_SEARCH", null, enumSchema(fileKeys), false, true));
    return variants;
  }

  private ObjectNode sourceReadRequestVariant(
      String kind, ObjectNode sourceRef, ObjectNode fileKey, boolean range, boolean literalSearch) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("requestId", textSchema());
    properties.set("kind", enumSchema(List.of(kind)));
    if (sourceRef != null) {
      properties.set("sourceRef", sourceRef);
      required(schema, "requestId", "kind", "sourceRef", "purpose");
    } else {
      properties.set("fileKey", fileKey);
      if (range) {
        properties.set("startLine", integerSchema());
        properties.set("endLine", integerSchema());
        required(schema, "requestId", "kind", "fileKey", "startLine", "endLine", "purpose");
      } else if (literalSearch) {
        properties.set("literal", textSchema());
        ObjectNode contextLines = JsonNodeFactory.instance.objectNode();
        contextLines.put("type", "integer");
        contextLines.put("minimum", 0);
        properties.set("contextLines", contextLines);
        required(schema, "requestId", "kind", "fileKey", "literal", "contextLines", "purpose");
      } else {
        required(schema, "requestId", "kind", "fileKey", "purpose");
      }
    }
    properties.set("purpose", textSchema());
    return schema;
  }

  private Candidate candidate(ObjectNode value, Set<String> activityIds, boolean requiresScope) {
    String localId = text(value, "candidateLocalId");
    List<CandidateUse> uses = candidateUses(array(value, "activityUses"), activityIds);
    String name = text(value, "name");
    String purpose = text(value, "purpose");
    String scope = requiresScope ? text(value, "scope") : purpose;
    List<String> contexts =
        requiresScope
            ? contextActivityIds(array(value, "contextActivityIds"), activityIds, uses)
            : List.of();
    return new Candidate(
        candidateId(name, purpose, uses), localId, name, purpose, scope, uses, contexts);
  }

  private List<CandidateUse> candidateUses(ArrayNode values, Set<String> activityIds) {
    List<CandidateUse> uses = new ArrayList<>();
    Set<CandidateActivityVariant> unique = new HashSet<>();
    for (JsonNode item : values) {
      ObjectNode value = object(item);
      String activityId = text(value, "activityId");
      String role = text(value, "role");
      String variant = text(value, "variant");
      if (!activityIds.contains(activityId)
          || !CANDIDATE_ROLES.contains(role)
          || !unique.add(new CandidateActivityVariant(activityId, variant))) {
        throw failure("PROCESS_READING_CANDIDATE_INVALID");
      }
      uses.add(new CandidateUse(activityId, role, variant));
    }
    if (uses.isEmpty()) {
      throw failure("PROCESS_READING_CANDIDATE_INVALID");
    }
    return List.copyOf(uses);
  }

  private static List<String> contextActivityIds(
      ArrayNode values, Set<String> activityIds, List<CandidateUse> uses) {
    Set<String> members = uses.stream().map(CandidateUse::activityId).collect(Collectors.toSet());
    List<String> contexts = strings(values).stream().distinct().sorted(UTF8_ORDER).toList();
    if (contexts.size() != values.size()
        || !activityIds.containsAll(contexts)
        || contexts.stream().anyMatch(members::contains)) {
      throw failure("PROCESS_READING_CONTEXT_ACTIVITY_INVALID");
    }
    return contexts;
  }

  private List<ProcessCoverage.ActivityDisposition> activityDispositions(
      ArrayNode values, List<ActivityIndexCard> cards) {
    Map<String, ActivityIndexCard> cardsById =
        cards.stream()
            .collect(Collectors.toMap(ActivityIndexCard::activityId, Function.identity()));
    List<ProcessCoverage.ActivityDisposition> dispositions = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (JsonNode item : values) {
      ObjectNode value = object(item);
      String activityId = text(value, "activityId");
      String disposition = text(value, "disposition");
      ActivityIndexCard card = cardsById.get(activityId);
      if (card == null || !seen.add(activityId) || !ACTIVITY_DISPOSITIONS.contains(disposition)) {
        throw failure("PROCESS_READING_ACTIVITY_DISPOSITION_INVALID");
      }
      dispositions.add(
          new ProcessCoverage.ActivityDisposition(
              activityId, card.name(), disposition, text(value, "reason")));
    }
    return List.copyOf(dispositions);
  }

  private List<SourceReadRequest> sourceReadRequests(ArrayNode values) {
    List<SourceReadRequest> requests = new ArrayList<>();
    Set<String> ids = new HashSet<>();
    for (JsonNode item : values) {
      ObjectNode value = object(item);
      String requestId = text(value, "requestId");
      String kind = text(value, "kind");
      if (!ids.add(requestId)
          || !Set.of("SOURCE_REF", "WHOLE_FILE", "FILE_RANGE", "LITERAL_SEARCH").contains(kind)) {
        throw failure("PROCESS_READING_REQUEST_INVALID");
      }
      String sourceRef = optionalNullableText(value.path("sourceRef"));
      String fileKey = optionalNullableText(value.path("fileKey"));
      String literal = optionalNullableText(value.path("literal"));
      int startLine = optionalPositiveInt(value.path("startLine"));
      int endLine = optionalPositiveInt(value.path("endLine"));
      int contextLines = optionalNonNegativeInt(value.path("contextLines"));
      if (("SOURCE_REF".equals(kind) && sourceRef == null)
          || (("WHOLE_FILE".equals(kind)
                  || "FILE_RANGE".equals(kind)
                  || "LITERAL_SEARCH".equals(kind))
              && fileKey == null)
          || ("FILE_RANGE".equals(kind) && (startLine < 1 || endLine < startLine))
          || ("LITERAL_SEARCH".equals(kind) && (literal == null || contextLines < 0))) {
        throw failure("PROCESS_READING_REQUEST_INVALID");
      }
      requests.add(
          new SourceReadRequest(
              requestId,
              kind,
              sourceRef,
              fileKey,
              startLine,
              endLine,
              literal,
              contextLines,
              text(value, "purpose")));
    }
    return List.copyOf(requests);
  }

  private PacketMaterials packetMaterials(
      Candidate candidate,
      List<String> contextActivityIds,
      List<SourceReadRequest> requests,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      List<ReadingRecord> retained,
      int nextRecordId,
      String stage) {
    Set<String> memberIds =
        candidate.uses().stream().map(CandidateUse::activityId).collect(Collectors.toSet());
    Set<String> activityIds = new LinkedHashSet<>(memberIds);
    for (String activityId : contextActivityIds) {
      if (!corpus.activityIds().contains(activityId) || memberIds.contains(activityId)) {
        throw failure("PROCESS_READING_CONTEXT_ACTIVITY_INVALID");
      }
      activityIds.add(activityId);
    }
    Set<String> corpusSourceReferences =
        corpus.sourceReferences().stream().map(SourceReference::ref).collect(Collectors.toSet());
    Set<String> reservedSourceReferences = new HashSet<>(corpusSourceReferences);
    retained.forEach(record -> reservedSourceReferences.add(record.source().ref()));
    List<ReadingRecord> records = new ArrayList<>(retained);
    List<String> limitations = new ArrayList<>();
    int nextLocalSource = 1;
    for (SourceReadRequest request : requests) {
      if ("SOURCE_REF".equals(request.kind())) {
        records.add(
            new ReadingRecord(
                "R" + nextRecordId++, request, corpus.source(request.sourceRef()), false, stage));
      } else if (sourceText == null) {
        limitations.add(request.requestId() + ": no frozen text reader was supplied");
      } else if ("WHOLE_FILE".equals(request.kind())) {
        int totalLineCount =
            sourceText.files().stream()
                .filter(
                    file ->
                        file.fileKey().equals(request.fileKey())
                            || file.path().equals(request.fileKey()))
                .findFirst()
                .orElseThrow(() -> failure("PROCESS_SOURCE_TEXT_UNKNOWN_FILE"))
                .lineCount();
        boolean preview = "INITIAL".equals(stage) && totalLineCount > INITIAL_PREVIEW_LINES;
        FrozenProcessSourceCorpus.SourceText read =
            sourceText.read(
                request.fileKey(),
                preview
                    ? FrozenProcessSourceCorpus.ReadRange.of(1, INITIAL_PREVIEW_LINES)
                    : FrozenProcessSourceCorpus.ReadRange.wholeFile());
        while (reservedSourceReferences.contains("S" + nextLocalSource)) nextLocalSource++;
        SourceReference source =
            new SourceReference(
                "S" + nextLocalSource++,
                read.path(),
                read.startLine(),
                read.endLine(),
                read.text());
        reservedSourceReferences.add(source.ref());
        records.add(
            new ReadingRecord(
                "R" + nextRecordId++,
                request,
                source,
                read.complete(),
                stage,
                preview,
                totalLineCount));
      } else if ("FILE_RANGE".equals(request.kind())) {
        FrozenProcessSourceCorpus.SourceText read =
            sourceText.read(
                request.fileKey(),
                FrozenProcessSourceCorpus.ReadRange.of(request.startLine(), request.endLine()));
        while (reservedSourceReferences.contains("S" + nextLocalSource)) nextLocalSource++;
        SourceReference source =
            new SourceReference(
                "S" + nextLocalSource++,
                read.path(),
                read.startLine(),
                read.endLine(),
                read.text());
        reservedSourceReferences.add(source.ref());
        records.add(
            new ReadingRecord("R" + nextRecordId++, request, source, read.complete(), stage));
      } else {
        List<FrozenProcessSourceCorpus.SearchHit> hits =
            sourceText.search(
                List.of(request.fileKey()), request.literal(), request.contextLines());
        if (hits.isEmpty()) {
          limitations.add(request.requestId() + ": literal not found");
        }
        for (FrozenProcessSourceCorpus.SearchHit hit : hits) {
          while (reservedSourceReferences.contains("S" + nextLocalSource)) nextLocalSource++;
          SourceReference source =
              new SourceReference(
                  "S" + nextLocalSource++, hit.path(), hit.startLine(), hit.endLine(), hit.text());
          reservedSourceReferences.add(source.ref());
          records.add(new ReadingRecord("R" + nextRecordId++, request, source, false, stage));
        }
      }
    }
    List<SourceReference> sources;
    if ("INITIAL".equals(stage)) {
      sources = records.stream().map(ReadingRecord::source).distinct().toList();
    } else {
      Map<String, SourceReference> saved = new LinkedHashMap<>();
      Map<SourceIdentity, SourceReference> unique = new LinkedHashMap<>();
      records.forEach(
          record -> {
            if (corpusSourceReferences.contains(record.source().ref())) {
              saved.putIfAbsent(record.source().ref(), record.source());
            } else {
              unique.putIfAbsent(SourceIdentity.from(record.source()), record.source());
            }
          });
      saved.values().forEach(source -> unique.remove(SourceIdentity.from(source)));
      sources =
          java.util.stream.Stream.concat(saved.values().stream(), unique.values().stream())
              .toList();
    }
    return new PacketMaterials(
        activityIds.stream().sorted(UTF8_ORDER).toList(),
        sources.stream().sorted(Comparator.comparing(SourceReference::ref, UTF8_ORDER)).toList(),
        List.copyOf(limitations),
        List.copyOf(records));
  }

  private ObjectNode readingSelections(
      List<ReadingRecord> initial,
      List<ReadingRecord> supplementary,
      List<String> retainedIds,
      List<String> notes,
      List<SourceReference> selectedSources) {
    ObjectNode selections = JsonNodeFactory.instance.objectNode();
    ArrayNode initialValues = selections.putArray("initialReadingRecords");
    initial.forEach(record -> initialValues.add(readingRecordMetadata(record)));
    ArrayNode supplementaryValues = selections.putArray("supplementaryReadingRecords");
    supplementary.forEach(record -> supplementaryValues.add(readingRecordMetadata(record)));
    strings(selections.putArray("retainedReadingRecordIds"), retainedIds);
    strings(selections.putArray("selectionNotes"), notes);
    Map<SourceIdentity, List<ReadingRecord>> selectedBySource = new LinkedHashMap<>();
    java.util.stream.Stream.concat(
            initial.stream().filter(record -> retainedIds.contains(record.recordId())),
            supplementary.stream())
        .forEach(
            record ->
                selectedBySource
                    .computeIfAbsent(
                        SourceIdentity.from(record.source()), ignored -> new ArrayList<>())
                    .add(record));
    ArrayNode selected = selections.putArray("selectedReadingRecords");
    Set<String> selectedRefs =
        selectedSources.stream().map(SourceReference::ref).collect(Collectors.toSet());
    selectedBySource
        .values()
        .forEach(
            records -> {
              ObjectNode value = selected.addObject();
              strings(
                  value.putArray("sourceRefs"),
                  records.stream()
                      .map(record -> record.source().ref())
                      .filter(selectedRefs::contains)
                      .distinct()
                      .toList());
              strings(
                  value.putArray("readingRecordIds"),
                  records.stream().map(ReadingRecord::recordId).toList());
              strings(
                  value.putArray("purposes"),
                  records.stream().map(record -> record.request().purpose()).distinct().toList());
            });
    return selections;
  }

  private ObjectNode readingRecordMetadata(ReadingRecord record) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("readingRecordId", record.recordId());
    value.put("requestId", record.request().requestId());
    value.put("kind", record.request().kind());
    value.put("purpose", record.request().purpose());
    value.put("complete", record.complete());
    value.put("preview", record.preview());
    if ("WHOLE_FILE".equals(record.request().kind())) {
      value.put("totalLineCount", record.totalLineCount());
    }
    value.put("startLine", record.source().startLine());
    value.put("endLine", record.source().endLine());
    value.put("stage", record.stage());
    return value;
  }

  private ObjectNode readingCheckInput(
      ReadingPacket packet,
      FrozenCorpus corpus,
      List<ActivityIndexCard> cards,
      FrozenProcessSourceCorpus sourceText,
      List<ReadingRecord> records,
      ReadingNavigation boundedNavigation) {
    ObjectNode input = packetInput(packet, corpus);
    Map<String, SourceReference> checkSources = new LinkedHashMap<>();
    Map<SourceIdentity, SourceReference> sourcesByIdentity = new LinkedHashMap<>();
    records.stream()
        .filter(record -> "SOURCE_REF".equals(record.request().kind()))
        .forEach(
            record -> {
              checkSources.putIfAbsent(record.source().ref(), record.source());
              sourcesByIdentity.putIfAbsent(SourceIdentity.from(record.source()), record.source());
            });
    records.stream()
        .filter(record -> !"SOURCE_REF".equals(record.request().kind()))
        .forEach(
            record -> {
              SourceReference source =
                  sourcesByIdentity.computeIfAbsent(
                      SourceIdentity.from(record.source()), ignored -> record.source());
              checkSources.putIfAbsent(source.ref(), source);
            });
    ArrayNode excerpts = ((ObjectNode) input.path("readingPacket")).putArray("sourceExcerpts");
    checkSources.values().forEach(source -> sourceJson(excerpts.addObject(), source));
    ArrayNode readingRecords = input.putArray("readingRecords");
    Map<String, String> checkReferenceMapping = new LinkedHashMap<>();
    records.forEach(
        record -> {
          ObjectNode value = readingRecordMetadata(record);
          String actualRef =
              "SOURCE_REF".equals(record.request().kind())
                  ? record.source().ref()
                  : sourcesByIdentity.get(SourceIdentity.from(record.source())).ref();
          value.put("sourceRef", actualRef);
          checkReferenceMapping.put(record.source().ref(), actualRef);
          readingRecords.add(value);
        });
    remapSourceReferences(input.path("readingSelections"), checkReferenceMapping);
    ((ObjectNode) input.path("readingPacket")).remove("statementDirectory");
    Set<String> previewedFiles =
        records.stream()
            .filter(ReadingRecord::preview)
            .map(record -> record.source().file())
            .collect(Collectors.toSet());
    ArrayNode locators = input.putArray("savedSourceLocators");
    corpus.sourceReferences().stream()
        .filter(source -> previewedFiles.contains(source.file()))
        .forEach(
            source -> {
              ObjectNode locator = locators.addObject();
              locator.put("ref", source.ref());
              locator.put("file", source.file());
              locator.put("startLine", source.startLine());
              locator.put("endLine", source.endLine());
              locator.put(
                  "snippet",
                  sourceText
                      .read(
                          source.file(),
                          FrozenProcessSourceCorpus.ReadRange.of(
                              source.startLine(),
                              Math.min(
                                  source.endLine(),
                                  source.startLine() + SAVED_SOURCE_LOCATOR_LINES - 1)))
                      .text());
            });
    if (boundedNavigation != null) {
      input.put("task", BOUNDED_READING_CHECK);
      CatalogActivityReferences references = boundedNavigation.references();
      input.set("candidate", references.localCandidate(object(input.path("candidate"))));
      ObjectNode detail = object(input.path("readingPacket"));
      detail.set("candidate", references.localCandidate(object(detail.path("candidate"))));
      references.remapUses(array(detail, "reviewedActivities"), false);
      input.set("allActivityNavigation", boundedNavigation.checkActivities());
      boundedNavigation.addSourceMenus(input);
      return input;
    }
    input.put("task", READING_CHECK);
    ArrayNode navigation = input.putArray("activityIndexCards");
    cards.stream()
        .filter(card -> !packet.activityIds().contains(card.activityId()))
        .forEach(
            card -> {
              ObjectNode value = card.toNavigationJson(corpus, false);
              value.remove("terms");
              navigation.add(value);
            });
    ArrayNode files = input.putArray("files");
    if (sourceText != null) {
      sourceText
          .files()
          .forEach(
              file -> {
                ObjectNode value = files.addObject();
                value.put("fileKey", file.fileKey());
                value.put("path", file.path());
                value.put("mediaType", file.mediaType());
                value.put("lineCount", file.lineCount());
              });
    }
    return input;
  }

  private ReadingCheck parseReadingCheck(
      ObjectNode value,
      Candidate previous,
      List<ActivityIndexCard> cards,
      List<ReadingRecord> records) {
    List<String> retainedIds = strings(value, "retainedReadingRecordIds");
    Set<String> knownIds =
        records.stream().map(ReadingRecord::recordId).collect(Collectors.toSet());
    if (new HashSet<>(retainedIds).size() != retainedIds.size()
        || !knownIds.containsAll(retainedIds)) {
      throw failure("PROCESS_READING_RETAINED_RECORD_INVALID");
    }
    Set<String> activityIds =
        cards.stream().map(ActivityIndexCard::activityId).collect(Collectors.toSet());
    List<CandidateUse> uses = candidateUses(array(value, "activityUses"), activityIds);
    String name = optionalText(value.path("name"), previous.name());
    String purpose = optionalText(value.path("purpose"), previous.purpose());
    String scope = optionalText(value.path("scope"), previous.scope());
    List<String> contexts =
        contextActivityIds(array(value, "contextActivityIds"), activityIds, uses);
    Candidate candidate =
        new Candidate(
            candidateId(name, purpose, uses),
            previous.localId(),
            name,
            purpose,
            scope,
            uses,
            contexts);
    return new ReadingCheck(
        candidate,
        contexts,
        sourceReadRequests(array(value, "supplementaryRequests")),
        activityDispositions(array(value, "changedActivityDispositions"), cards),
        strings(value, "unresolvedQuestions"),
        retainedIds,
        strings(value, "selectionNotes"));
  }

  private static int optionalPositiveInt(JsonNode value) {
    if (value == null || value.isMissingNode() || value.isNull()) {
      return 0;
    }
    return value.isInt() && value.intValue() > 0 ? value.intValue() : -1;
  }

  private static int optionalNonNegativeInt(JsonNode value) {
    if (value == null || value.isMissingNode() || value.isNull()) {
      return 0;
    }
    return value.isInt() && value.intValue() >= 0 ? value.intValue() : -1;
  }

  private CatalogCapacityPlan planCatalogCapacity(
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryProfile profile,
      String focusQuestion) {
    return planCatalogCapacity(cards, corpus, sourceText, profile, focusQuestion, null);
  }

  private CatalogCapacityPlan planCatalogCapacity(
      List<ActivityIndexCard> cards,
      FrozenCorpus corpus,
      FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryProfile profile,
      String focusQuestion,
      ReadingNavigation navigation) {
    return planCatalogCapacity(cards, corpus, sourceText, profile, focusQuestion, navigation, true);
  }

  private CatalogCapacityPlan planCatalogCapacity(
      List<ActivityIndexCard> cards, FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText,
      ProcessDiscoveryProfile profile, String focusQuestion, ReadingNavigation navigation,
      boolean recordRefusal) {
    List<List<ActivityIndexCard>> shards = catalogShards(cards, profile);
    if (shards.size() == 1 && navigation == null) {
      return new CatalogCapacityPlan(shards, List.of(), null, 0, null, null, null, 0, 0);
    }

    CatalogActivityReferences references = navigation == null
        ? CatalogActivityReferences.from(cards) : navigation.references();
    ObjectNode mergeBase = compactCatalogMergeInput(cards, references);
    ObjectNode mergeSchema = mergedCatalogSchema(references.localIds());
    CatalogResult empty = new CatalogResult(List.of(), List.of(), List.of(), List.of(), List.of());
    ObjectNode selectionBase = navigation == null
        ? materialSelectionInput(empty, cards, corpus, sourceText, focusQuestion, references)
        : globalAssessmentInput(cards, sourceText, focusQuestion, references);
    ObjectNode selectionSchema = navigation == null
        ? materialSelectionSchemaForReferences(references.localIds(), corpus, sourceText)
        : globalAssessmentSchema(references.localIds());
    int selectionLimit = availableInputBytes(
        navigation == null ? "process-material-selection" : "process-global-assessment",
        navigation == null ? MATERIAL_SELECTION : GLOBAL_ASSESSMENT, selectionSchema,
        profile.maxModelOutputBytes(), profile, binding("repositorySummary", 0));
    int mergeFloor = minimumCatalogOutputBytes(references.localIds());
    // Candidate fields come from REVIEW. The reconciled denominator can also borrow DRAFT reasons.
    int fallbackReasonBytes = canonicalJson.encodeCanonical(
        JsonNodeFactory.instance.textNode(REMOVED_MEMBER_REASON)).size();
    long selectionFixed = (long) canonicalJson.encodeCanonical(selectionBase).size()
        + (long) fallbackReasonBytes * cards.size();
    long mergeFixed = (long) canonicalJson.encodeCanonical(mergeBase).size() + shards.size() - 1;
    int mergeLimit = (int) Math.min(profile.maxModelOutputBytes(),
        Math.max(0, (selectionLimit - selectionFixed) / 2));

    if (navigation != null && mergeLimit < mergeFloor) {
      throw capacityFailure(GLOBAL_ASSESSMENT, "process-global-assessment",
          selectionFixed + 2L * mergeFloor, selectionLimit, recordRefusal);
    }
    if (shards.size() == 1) {
      List<ActivityIndexCard> shard = shards.get(0);
      int minimum = minimumCatalogOutputBytes(cardIds(shard));
      int output = Math.min(mergeLimit, maximumPairOutput("business-catalog", CATALOG_DRAFT,
          CATALOG_REVIEW, canonicalJson.encodeCanonical(catalogInput(shard, List.of())).size(),
          catalogSchema(shard), profile, binding("repositorySummary", 0)));
      if (output < minimum) throw failure("PROCESS_CATALOG_REVIEW_INPUT_CAPACITY_EXCEEDED");
      return new CatalogCapacityPlan(shards, List.of(), references, output, mergeBase,
          selectionBase, selectionSchema, 0, selectionFixed + 2L * output);
    }

    List<CatalogShardCapacity> shardCapacities = new ArrayList<>();
    long minimumShardBytes = 0;
    for (int ordinal = 0; ordinal < shards.size(); ordinal++) {
      List<ActivityIndexCard> shard = shards.get(ordinal);
      ObjectNode input = catalogShardInput(shard, ordinal, shards.size());
      ObjectNode schema = catalogSchema(shard);
      int floor = minimumCatalogOutputBytes(cardIds(shard));
      int limit = maximumPairOutput(
          "business-catalog-shard-" + ordinal, CATALOG_SHARD_DRAFT, CATALOG_SHARD_REVIEW,
          canonicalJson.encodeCanonical(input).size(), schema, profile, binding("processGroup", ordinal));
      int maxIdExpansion = shard.stream().mapToInt(card -> {
        int local = references.localId(card.activityId()).length() + 2;
        return Math.max(0, local - canonicalJson.encodeCanonical(
            JsonNodeFactory.instance.textNode(card.activityId())).size());
      }).max().orElse(0);
      CatalogShardCapacity shardCapacity = new CatalogShardCapacity(floor, limit, maxIdExpansion);
      shardCapacities.add(shardCapacity);
      minimumShardBytes += shardCapacity.normalizedOutput(floor);
    }

    ModelJobProviderBinding mergeBinding = binding("repositorySummary", 0);
    String draftId = "business-catalog-merge-draft";
    int mergeDraftLimit = availableInputBytes(
        draftId, CATALOG_MERGE_DRAFT, mergeSchema, mergeFloor, profile, mergeBinding);
    if (mergeFixed + minimumShardBytes > mergeDraftLimit) {
      throw failure("PROCESS_CATALOG_MERGE_INPUT_CAPACITY_EXCEEDED");
    }
    int mergeReviewLimit = availableInputBytes(
        "business-catalog-merge-review", CATALOG_MERGE_REVIEW, mergeSchema,
        mergeFloor, profile, mergeBinding);
    if (mergeFixed + minimumShardBytes + mergeFloor + 15 > mergeReviewLimit) {
      throw failure("PROCESS_CATALOG_MERGE_REVIEW_INPUT_CAPACITY_EXCEEDED");
    }
    if (mergeLimit < mergeFloor) {
      throw failure("PROCESS_MATERIAL_SELECTION_INPUT_CAPACITY_EXCEEDED");
    }
    for (CatalogShardCapacity shard : shardCapacities) {
      if (shard.maximumOutput() < shard.minimumOutput()) {
        throw failure("PROCESS_CATALOG_SHARD_REVIEW_INPUT_CAPACITY_EXCEEDED");
      }
    }

    // Share remaining room by the measured minimum envelope sizes. Larger consumers stop at
    // their own feasible maximum, rather than claiming capacity from a smaller provider lane.
    int low = 0;
    int high = profile.maxModelOutputBytes();
    List<Integer> shardOutput = List.of();
    int mergeOutput = 0;
    long maximumMergeInput = 0;
    while (low <= high) {
      int extra = low + (high - low) / 2;
      int proposedMerge = (int) Math.min(mergeLimit, (long) mergeFloor + extra);
      List<Integer> proposedShards = new ArrayList<>();
      long mergedInput = mergeFixed;
      for (CatalogShardCapacity shard : shardCapacities) {
        int proposed = (int) Math.min(shard.maximumOutput(),
            shard.minimumOutput() + (long) extra * shard.minimumOutput() / mergeFloor);
        proposedShards.add(proposed);
        mergedInput += shard.normalizedOutput(proposed);
      }
      int maximumMergeOutput = maximumPairOutput(
          "business-catalog-merge", CATALOG_MERGE_DRAFT, CATALOG_MERGE_REVIEW,
          mergedInput, mergeSchema, profile, mergeBinding);
      if (proposedMerge <= maximumMergeOutput) {
        mergeOutput = proposedMerge;
        shardOutput = List.copyOf(proposedShards);
        maximumMergeInput = mergedInput;
        if (extra == high) {
          break;
        }
        low = extra + 1;
      } else {
        high = extra - 1;
      }
    }
    if (mergeOutput == 0) {
      throw failure("PROCESS_CATALOG_MERGE_REVIEW_INPUT_CAPACITY_EXCEEDED");
    }
    return new CatalogCapacityPlan(
        shards, shardOutput, references, mergeOutput, mergeBase, selectionBase, selectionSchema,
        maximumMergeInput, selectionFixed + 2L * mergeOutput);
  }

  private int minimumCatalogOutputBytes(List<String> activityIds) {
    ObjectNode response = JsonNodeFactory.instance.objectNode();
    response.putArray("businessAreas");
    response.putArray("aliases");
    response.putArray("candidateProcesses");
    ArrayNode dispositions = response.putArray("activityDispositions");
    activityIds.forEach(id -> dispositions.addObject().put("activityId", id)
        .put("disposition", "UNCLASSIFIED").put("reason", "-"));
    response.putArray("unresolvedQuestions");
    return canonicalJson.encodeCanonical(response).size();
  }

  private int maximumPairOutput(
      String taskBase, String draft, String review, long input, ObjectNode schema,
      ProcessDiscoveryProfile profile, ModelJobProviderBinding binding) {
    long maximum = (long) profile.maxModelInputBytes() - input - 15;
    Integer promptLimit = providedPromptLimit(binding);
    if (promptLimit != null) {
      if (input > promptLimit - fixedPromptUnits(draft)) return 0;
      maximum = Math.min(maximum, promptLimit - fixedPromptUnits(review) - input - 15);
    }
    if (binding.capacity() != null) {
      var schemaBytes = canonicalJson.encodeCanonical(schema);
      int providerDraft = binding.capacity().availableInputBytes(taskBase + "-draft", draft,
          BusinessProcessPromptCatalog.instructionsFor(draft), schemaBytes, 0);
      int providerReview = binding.capacity().availableInputBytes(taskBase + "-review", review,
          BusinessProcessPromptCatalog.instructionsFor(review), schemaBytes, 0);
      maximum = Math.min(maximum, providerDraft - input);
      maximum = Math.min(maximum, (providerReview - input - 15) / 2);
    }
    return (int) Math.max(0, Math.min(profile.maxModelOutputBytes(), maximum));
  }

  private int availableInputBytes(
      String taskId, String taskKind, ObjectNode schema, int outputBytes,
      ProcessDiscoveryProfile profile, ModelJobProviderBinding binding) {
    int available = profile.maxModelInputBytes();
    Integer promptLimit = providedPromptLimit(binding);
    if (promptLimit != null) {
      available = Math.min(available, Math.max(0, promptLimit - fixedPromptUnits(taskKind)));
    }
    if (binding.capacity() == null) return available;
    return Math.min(available, binding.capacity().availableInputBytes(
        taskId, taskKind, BusinessProcessPromptCatalog.instructionsFor(taskKind),
        canonicalJson.encodeCanonical(schema), outputBytes));
  }

  private Integer providedPromptLimit(ModelJobProviderBinding binding) {
    ModelRuntimeIdentityV1 identity = binding.expectedRuntimeIdentity();
    if (!boundedReading || identity == null) return null;
    return switch (identity.upstreamProvider()) {
      case "codex_subscription", "codex_subscription_fast", "codex_subscription_normal_refinement" ->
          CodexSubscriptionStructuredProvider.providedMaterialsPromptUtf16Limit();
      default -> null;
    };
  }

  private static int fixedPromptUnits(String kind) {
    ImmutableBytes empty = ImmutableBytes.copyOf(new byte[0]);
    return new StructuredModelRequest(kind, kind, BusinessProcessPromptCatalog.instructionsFor(kind),
        empty, empty, 1).presentedPrompt().length();
  }

  private IllegalArgumentException capacityFailure(
      String taskKind, String taskId, long actual, int capacity) {
    return capacityFailure(taskKind, taskId, actual, capacity, true);
  }

  private IllegalArgumentException capacityFailure(
      String taskKind, String taskId, long actual, int capacity, boolean recordRefusal) {
    String reason = taskKind + "_INPUT_CAPACITY_EXCEEDED";
    if (recordRefusal && boundedReading && modelJobs != null) {
      ObjectNode receipt = JsonNodeFactory.instance.objectNode()
          .put("schemaVersion", "process-reading-capacity-refusal").put("status", "FAILED")
          .put("reason", reason).put("runId", modelJobs.runId().value())
          .put("taskKind", taskKind).put("taskId", taskId)
          .put("actualBytes", actual).put("maximumBytes", capacity)
          .put("providerDispatchedForRole", false);
      new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), "process-capacity")
          .writeTerminalFailure(taskId, receipt);
    }
    return failure(reason + " " + taskId + " actualBytes=" + actual + " maximumBytes=" + capacity);
  }

  private CatalogResult discoverCatalog(
      List<ActivityIndexCard> cards, ProcessDiscoveryProfile profile, CatalogCapacityPlan plan) {
    List<List<ActivityIndexCard>> shards = plan.shards();
    if (shards.size() == 1) {
      ObjectNode input = catalogInput(shards.get(0), List.of());
      boolean bounded = plan.references() != null;
      ObjectNode reviewed =
          draftAndReviewPair(
              CATALOG_DRAFT,
              CATALOG_REVIEW,
              "business-catalog",
              input,
              catalogSchema(shards.get(0)),
              bounded ? withCatalogOutputLimit(profile, plan.mergeOutputBytes()) : profile,
              binding("repositorySummary", 0),
              "process-catalog", bounded).review().value();
      return parseCatalog(reviewed, cards);
    }
    List<ObjectNode> shardCatalogs = discoverCatalogShards(shards, plan.shardOutputBytes(), profile);
    ObjectNode mergeInput = plan.mergeBase();
    ArrayNode catalogs = mergeInput.withArray("reviewedShardCatalogs");
    shardCatalogs.forEach(shard -> catalogs.add(plan.references().remapCatalog(shard, false)));
    requireInputCapacity(mergeInput, profile, "PROCESS_CATALOG_MERGE_INPUT_CAPACITY_EXCEEDED");
    ReviewedPair reviewed =
        draftAndReviewPair(
            CATALOG_MERGE_DRAFT,
            CATALOG_MERGE_REVIEW,
            "business-catalog-merge",
            mergeInput,
            mergedCatalogSchema(plan.references().localIds()),
            withCatalogOutputLimit(profile, plan.mergeOutputBytes()),
            binding("repositorySummary", 0),
            "process-catalog",
            true);
    return parseMergedCatalogReview(
        plan.references().remapCatalog(reviewed.draft().value(), true),
        plan.references().remapCatalog(reviewed.review().value(), true), cards);
  }

  private List<ObjectNode> discoverCatalogShards(
      List<List<ActivityIndexCard>> shards, List<Integer> outputBytes, ProcessDiscoveryProfile profile) {
    if (modelJobs == null) {
      List<ObjectNode> result = new ArrayList<>();
      for (int index = 0; index < shards.size(); index++) {
        result.add(discoverCatalogShard(shards.get(index), index, shards.size(),
            withCatalogOutputLimit(profile, outputBytes.get(index))));
      }
      return List.copyOf(result);
    }
    List<BoundedModelJobExecutor.ModelJob<IndexedJson>> jobs = new ArrayList<>();
    for (int index = 0; index < shards.size(); index++) {
      int ordinal = index;
      ObjectNode input = catalogShardInput(shards.get(index), index, shards.size());
      ObjectNode schema = catalogSchema(shards.get(index));
      ModelJobProviderBinding binding = binding("processGroup", ordinal);
      ProcessDiscoveryProfile shardProfile = withCatalogOutputLimit(profile, outputBytes.get(index));
      jobs.add(
          new BoundedModelJobExecutor.ModelJob<>(
              "catalog-shard-" + ordinal,
              inputFingerprint(
                  CATALOG_SHARD_DRAFT, CATALOG_SHARD_REVIEW, input, schema, shardProfile, binding),
              binding,
              () ->
                  new IndexedJson(
                      ordinal,
                      discoverCatalogShard(shards.get(ordinal), ordinal, shards.size(), shardProfile))));
    }
    return executor().execute(jobs, ignored -> {}).stream()
        .map(BoundedModelJobExecutor.CompletedJob::result)
        .sorted(Comparator.comparingInt(IndexedJson::ordinal))
        .map(IndexedJson::value)
        .toList();
  }

  private ObjectNode discoverCatalogShard(
      List<ActivityIndexCard> shard, int ordinal, int pageCount, ProcessDiscoveryProfile profile) {
    ObjectNode reviewed =
        draftAndReviewPair(
            CATALOG_SHARD_DRAFT,
            CATALOG_SHARD_REVIEW,
            "business-catalog-shard-" + ordinal,
            catalogShardInput(shard, ordinal, pageCount),
            catalogSchema(shard),
            profile,
            binding("processGroup", ordinal),
            "process-catalog", true).review().value();
    parseCatalog(reviewed, shard);
    return reviewed;
  }

  private static ProcessDiscoveryProfile withCatalogOutputLimit(ProcessDiscoveryProfile profile, int bytes) {
    return new ProcessDiscoveryProfile(profile.maxCardsPerCatalogShard(),
        profile.maxActivitiesPerCandidate(), profile.maxRequestedSourceRefs(),
        profile.maxRequestedSourceChars(), profile.maxModelInputBytes(), bytes,
        profile.maxProcessesPerCandidate(), profile.maxValuesPerField(), profile.maxTextCharsPerValue());
  }

  private ObjectNode catalogShardInput(List<ActivityIndexCard> shard, int ordinal, int pageCount) {
    ObjectNode input = catalogInput(shard, List.of());
    input.put("catalogPageIndex", ordinal + 1);
    input.put("catalogPageCount", pageCount);
    return input;
  }

  private List<CandidateResult> reconstructReadingPackets(
      List<ReadingPacket> packets,
      SourceNormalization sourceNormalization,
      FrozenCorpus corpus,
      ProcessDiscoveryProfile profile) {
    Map<Integer, CandidateResult> completedByOrdinal = new LinkedHashMap<>();
    if (modelJobs != null) {
      List<BoundedModelJobExecutor.ModelJob<IndexedRawCandidate>> jobs = new ArrayList<>();
      for (ReadingPacket packet : packets) {
        ModelJobProviderBinding binding = binding("processGroup", packet.ordinal());
        ObjectNode packetSeed = JsonNodeFactory.instance.objectNode();
        packetSeed.put("candidateId", packet.candidate().candidateId());
        packetSeed.put("ordinal", packet.ordinal());
        jobs.add(
            new BoundedModelJobExecutor.ModelJob<>(
                "candidate-" + idSuffix(packet.candidate().candidateId()),
                sha256(canonicalJson.encodeCanonical(packetSeed)),
                binding,
                () ->
                    new IndexedRawCandidate(
                        packet.ordinal(), reconstructRaw(packet, corpus, profile, binding))));
      }
      executor()
          .execute(
              jobs,
              completed -> {
                IndexedRawCandidate raw = completed.result();
                CandidateResult candidate =
                    finalizeCandidate(raw.value(), sourceNormalization, corpus, profile);
                if (completedByOrdinal.put(raw.ordinal(), candidate) != null) {
                  throw failure("PROCESS_READING_PACKET_ORDINAL_DUPLICATE");
                }
              });
    } else {
      for (ReadingPacket packet : packets) {
        CandidateResult candidate =
            finalizeCandidate(
                reconstructRaw(packet, corpus, profile, binding("processGroup", packet.ordinal())),
                sourceNormalization,
                corpus,
                profile);
        if (completedByOrdinal.put(packet.ordinal(), candidate) != null) {
          throw failure("PROCESS_READING_PACKET_ORDINAL_DUPLICATE");
        }
      }
    }
    return completedByOrdinal.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .map(Map.Entry::getValue)
        .toList();
  }

  private RawCandidateResult reconstructRaw(
      ReadingPacket packet,
      FrozenCorpus corpus,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    Candidate candidate = packet.candidate();
    if (candidate.uses().size() > profile.maxActivitiesPerCandidate()) {
      return RawCandidateResult.notProcessed(packet, "NOT_PROCESSED_CAPACITY");
    }
    ObjectNode globalInput = processInput(packet, corpus);
    ProcessLocalReferenceMap localReferences =
        ProcessLocalReferenceMap.fromGlobalInput(globalInput);
    ObjectNode input = localReferences.encodeInput(globalInput);
    if (canonicalJson.encodeCanonical(input).size() > profile.maxModelInputBytes()) {
      return RawCandidateResult.notProcessed(packet, "NOT_PROCESSED_CAPACITY");
    }
    ObjectNode schema = processSchema(packet, localReferences);
    Schema intermediateSchema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
    ObjectNode reviewSchema = processRuleReviewSchema(schema);
    Schema finalResponseSchema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(reviewSchema);
    String taskBase = "business-process-" + idSuffix(candidate.candidateId());
    String fingerprint =
        processFingerprint(input, localReferences, schema, reviewSchema, profile, binding);
    ReviewedProcess reused =
        reopenProcess(
            taskBase,
            fingerprint,
            input,
            localReferences,
            intermediateSchema,
            finalResponseSchema,
            binding);
    if (reused != null) {
      return new RawCandidateResult(
          packet,
          input,
          localReferences,
          reused.draft(),
          reused.writing(),
          reused.review(),
          fingerprint,
          binding,
          true);
    }
    ModelCall draft = call(PROCESS_DRAFT, taskBase + "-draft", input, schema, profile, binding);
    requireIntermediateSchema(draft.value(), intermediateSchema, "PROCESS_MODEL_SCHEMA_INVALID");
    requireLocalUseClosure(draft.value());
    ObjectNode writingInput = JsonNodeFactory.instance.objectNode();
    writingInput.set("actualDraft", draft.value());
    requireInputCapacity(writingInput, profile, "PROCESS_WRITE_INPUT_CAPACITY_EXCEEDED");
    ModelCall writing =
        call(PROCESS_WRITE, taskBase + "-write", writingInput, schema, profile, binding);
    requireIntermediateSchema(writing.value(), intermediateSchema, "PROCESS_MODEL_SCHEMA_INVALID");
    requireLocalUseClosure(writing.value());
    requireWritingPreservesFacts(draft.value(), writing.value());
    if (!draft.runtimeIdentity().equals(writing.runtimeIdentity())) {
      throw failure("PROCESS_JOB_RUNTIME_IDENTITY_MISMATCH");
    }
    ObjectNode reviewInput = input.deepCopy();
    reviewInput.set("actualDraft", draft.value());
    reviewInput.set("actualWriting", writing.value());
    requireInputCapacity(reviewInput, profile, "PROCESS_RULE_REVIEW_INPUT_CAPACITY_EXCEEDED");
    ModelCall review =
        call(
            PROCESS_RULE_REVIEW,
            taskBase + "-rule-review",
            reviewInput,
            reviewSchema,
            profile,
            binding);
    requireIntermediateSchema(review.value(), finalResponseSchema, "PROCESS_MODEL_SCHEMA_INVALID");
    if (!draft.runtimeIdentity().equals(review.runtimeIdentity())) {
      throw failure("PROCESS_JOB_RUNTIME_IDENTITY_MISMATCH");
    }
    return new RawCandidateResult(
        packet, input, localReferences, draft, writing, review, fingerprint, binding, false);
  }

  private static void requireIntermediateSchema(ObjectNode response, Schema schema, String code) {
    if (!schema.validate(response).isEmpty()) {
      throw failure(code);
    }
  }

  private static void requireLocalUseClosure(ObjectNode response) {
    for (JsonNode item : array(response, "processes")) {
      ObjectNode process = object(item);
      Set<String> uses = new HashSet<>();
      for (JsonNode use : array(process, "activityUses")) {
        if (!uses.add(text(object(use), "useLocalId"))) {
          throw failure("PROCESS_LOCAL_ACTIVITY_USE_INVALID");
        }
      }
      if (uses.isEmpty()) {
        throw failure("PROCESS_LOCAL_ACTIVITY_USE_INVALID");
      }
      for (JsonNode stage : array(process, "stages")) {
        requireSubset(
            strings(object(stage), "activityUseLocalIds"),
            uses,
            "PROCESS_LOCAL_ACTIVITY_USE_INVALID");
      }
      for (JsonNode rule : array(process, "businessRules")) {
        requireSubset(
            strings(object(rule), "activityUseLocalIds"),
            uses,
            "PROCESS_LOCAL_ACTIVITY_USE_INVALID");
      }
      requireSubset(
          strings(process, "supportActivityUseLocalIds"),
          uses,
          "PROCESS_LOCAL_ACTIVITY_USE_INVALID");
    }
  }

  private static void requireWritingPreservesFacts(ObjectNode draft, ObjectNode writing) {
    ObjectNode protectedDraft = draft.deepCopy();
    ObjectNode protectedWriting = writing.deepCopy();
    removeWritingDisplayFields(protectedDraft);
    removeWritingDisplayFields(protectedWriting);
    if (!protectedDraft.equals(protectedWriting)) {
      throw failure("PROCESS_WRITE_PROTECTED_FIELDS_CHANGED");
    }
  }

  private static void removeWritingDisplayFields(ObjectNode response) {
    for (JsonNode item : array(response, "processes")) {
      ObjectNode process = object(item);
      process.remove(List.of("name", "purpose"));
      for (JsonNode stageItem : array(process, "stages")) {
        object(stageItem).remove(List.of("name", "narrative"));
      }
    }
  }

  private ObjectNode processRuleReviewSchema(ObjectNode processSchema) {
    ObjectNode root = objectSchema();
    root.set("$defs", processSchema.path("$defs").deepCopy());
    ObjectNode result = processSchema.deepCopy();
    result.remove("$defs");
    ObjectNode properties = root.putObject("properties");
    properties.set("processResult", result);
    ObjectNode correction = objectSchema();
    ObjectNode fields = correction.putObject("properties");
    for (String field : List.of("location", "before", "after", "reason")) {
      fields.set(field, textSchema());
    }
    required(correction, "location", "before", "after", "reason");
    properties.set("corrections", arraySchema(correction));
    required(root, "processResult", "corrections");
    return root;
  }

  private ObjectNode finalProcessResult(ObjectNode wrapper) {
    for (JsonNode item : array(wrapper, "corrections")) {
      ObjectNode correction = object(item);
      for (String field : List.of("location", "before", "after", "reason")) text(correction, field);
    }
    return object(wrapper.path("processResult"));
  }

  private CandidateResult finalizeCandidate(
      RawCandidateResult raw,
      SourceNormalization sourceNormalization,
      FrozenCorpus corpus,
      ProcessDiscoveryProfile profile) {
    if (raw.review() == null) {
      return CandidateResult.notProcessed(raw.packet().candidate(), raw.capacityDisposition());
    }
    ReadingPacket finalPacket = sourceNormalization.finalPacket(raw.packet().ordinal());
    List<SourceReferenceMapping> sourceMapping =
        sourceNormalization.mappingFor(raw.packet().ordinal());
    ObjectNode remappedReview =
        remapSourceReferences(
            raw.localReferences().decodeProcess(finalProcessResult(raw.review().value())),
            sourceMapping);
    ParsedCandidateDraft reviewed = parseCandidate(remappedReview, finalPacket, corpus, profile);
    saveProcessTriple(
        "business-process-" + idSuffix(raw.packet().candidate().candidateId()),
        raw.inputFingerprint(),
        raw.binding(),
        raw.draft(),
        raw.writing(),
        raw.review(),
        raw.input(),
        raw.localReferences(),
        sourceMapping,
        raw.reused());
    return new CandidateResult(
        raw.packet().candidate(),
        reviewed.disposition(),
        reviewed.reason(),
        reviewed.processes(),
        remappedReview);
  }

  private List<List<ActivityIndexCard>> catalogShards(
      List<ActivityIndexCard> cards, ProcessDiscoveryProfile profile) {
    if (cards.isEmpty()) {
      return List.of(List.of());
    }
    List<List<ActivityIndexCard>> result = new ArrayList<>();
    List<ActivityIndexCard> current = new ArrayList<>();
    for (ActivityIndexCard card : cards) {
      List<ActivityIndexCard> proposed = new ArrayList<>(current);
      proposed.add(card);
      boolean countExceeded = proposed.size() > profile.maxCardsPerCatalogShard();
      boolean bytesExceeded =
          !catalogShardCanFit(proposed, result.size(), cards.size(), profile);
      if (!current.isEmpty() && (countExceeded || bytesExceeded)) {
        result.add(List.copyOf(current));
        current.clear();
        current.add(card);
        requireInputCapacity(
            catalogInput(current, List.of()),
            profile,
            "PROCESS_CATALOG_CARD_INPUT_CAPACITY_EXCEEDED");
      } else {
        current.add(card);
      }
    }
    if (!current.isEmpty()) {
      result.add(List.copyOf(current));
    }
    return List.copyOf(result);
  }

  private boolean catalogShardCanFit(List<ActivityIndexCard> cards, int ordinal, int maxPages,
      ProcessDiscoveryProfile profile) {
    ObjectNode input = catalogShardInput(cards, ordinal, maxPages);
    return maximumPairOutput("business-catalog-shard-" + ordinal,
        CATALOG_SHARD_DRAFT, CATALOG_SHARD_REVIEW, canonicalJson.encodeCanonical(input).size(),
        catalogSchema(cards), profile, binding("processGroup", ordinal))
        >= minimumCatalogOutputBytes(cardIds(cards));
  }

  private Consolidated consolidate(
      CatalogResult catalog,
      List<CandidateResult> candidates,
      FrozenCorpus corpus,
      ProcessDiscoveryProfile profile) {
    List<RepositoryBusinessProcessCatalog.BusinessProcess> reviewedProcesses =
        candidates.stream().flatMap(value -> value.processes().stream()).toList();
    ConsolidationDecision decision;
    if (reviewedProcesses.isEmpty()) {
      decision = new ConsolidationDecision(List.of(), List.of(), List.of(), List.of());
    } else {
      ObjectNode input = consolidationInput(catalog, reviewedProcesses);
      requireInputCapacity(input, profile, "PROCESS_CONSOLIDATION_INPUT_CAPACITY_EXCEEDED");
      ReviewedPair reviewed =
          draftAndReviewPair(
              CONSOLIDATION_DRAFT,
              CONSOLIDATION_REVIEW,
              "business-process-consolidation",
              input,
              consolidationSchema(reviewedProcesses),
              profile,
              binding("repositorySummary", 0),
              "process-consolidation");
      decision =
          parseConsolidation(
              completeConsolidationDecisions(reviewed.review().value(), reviewedProcesses),
              reviewedProcesses);
      decision = preserveNonLosslessMerges(decision, reviewedProcesses);
    }
    RepositoryBusinessProcessCatalog finalCatalog =
        applyConsolidation(catalog, reviewedProcesses, decision, corpus);
    ProcessCoverage coverage = coverage(catalog, candidates, decision, finalCatalog, corpus);
    return new Consolidated(finalCatalog, coverage);
  }

  private ReviewedPair draftAndReviewPair(
      String draftKind,
      String reviewKind,
      String taskBase,
      ObjectNode input,
      ObjectNode schema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding,
      String phase) {
    return draftAndReviewPair(draftKind, reviewKind, taskBase, input, schema, profile, binding,
        phase, false);
  }

  private ReviewedPair draftAndReviewPair(
      String draftKind, String reviewKind, String taskBase, ObjectNode input, ObjectNode schema,
      ProcessDiscoveryProfile profile, ModelJobProviderBinding binding, String phase,
      boolean requireCanonicalOutputLimit) {
    requireInputCapacity(input, profile, "PROCESS_MODEL_INPUT_CAPACITY_EXCEEDED");
    String fingerprint = inputFingerprint(draftKind, reviewKind, input, schema, profile, binding);
    ReviewedPair reused = reopenPair(phase, taskBase, fingerprint, binding);
    if (reused != null) {
      if (requireCanonicalOutputLimit) {
        requireCatalogOutputCapacity(reused.draft(), profile);
        requireCatalogOutputCapacity(reused.review(), profile);
      }
      return reused;
    }
    ModelCall draft = call(draftKind, taskBase + "-draft", input, schema, profile, binding);
    if (requireCanonicalOutputLimit) {
      requireCatalogOutputCapacity(draft, profile);
    }
    ObjectNode reviewInput = input.deepCopy();
    reviewInput.set("actualDraft", draft.value());
    requireInputCapacity(reviewInput, profile, "PROCESS_MODEL_REVIEW_INPUT_CAPACITY_EXCEEDED");
    ModelCall review =
        call(reviewKind, taskBase + "-review", reviewInput, schema, profile, binding);
    if (requireCanonicalOutputLimit) {
      requireCatalogOutputCapacity(review, profile);
    }
    if (!draft.runtimeIdentity().equals(review.runtimeIdentity())) {
      throw failure("PROCESS_JOB_RUNTIME_IDENTITY_MISMATCH");
    }
    savePair(phase, taskBase, fingerprint, binding, draft, review);
    return new ReviewedPair(draft, review);
  }

  private void requireCatalogOutputCapacity(ModelCall modelCall, ProcessDiscoveryProfile profile) {
    if (canonicalJson.encodeCanonical(modelCall.value()).size() > profile.maxModelOutputBytes()) {
      throw failure("PROCESS_CATALOG_CANONICAL_RESPONSE_CAPACITY_EXCEEDED");
    }
  }

  private ModelCall call(
      String taskKind,
      String taskId,
      ObjectNode input,
      ObjectNode schema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    String instructions = BusinessProcessPromptCatalog.instructionsFor(taskKind);
    ImmutableBytes inputBytes = canonicalJson.encodeCanonical(input);
    ImmutableBytes schemaBytes = canonicalJson.encodeCanonical(schema);
    if (boundedReading && binding.capacity() != null) {
      int room = binding.capacity().availableInputBytes(
          taskId, taskKind, instructions, schemaBytes, profile.maxModelOutputBytes());
      if (inputBytes.size() > room) throw capacityFailure(taskKind, taskId, inputBytes.size(), room);
    }
    StructuredModelRequest request = new StructuredModelRequest(
        taskId, taskKind, instructions, inputBytes, schemaBytes, profile.maxModelOutputBytes());
    Integer promptLimit = providedPromptLimit(binding);
    if (promptLimit != null && (long) inputBytes.size() + fixedPromptUnits(taskKind) > promptLimit) {
      int actualUnits = request.presentedPrompt().length();
      if (actualUnits > promptLimit) {
        throw failure(taskKind + "_PROMPT_UTF16_CAPACITY_EXCEEDED " + taskId
            + " actualUnits=" + actualUnits + " maximumUnits=" + promptLimit);
      }
    }
    StructuredModelResponse response =
        binding.provider().generate(request);
    if (binding.expectedRuntimeIdentity() != null
        && !binding.expectedRuntimeIdentity().equals(response.runtimeIdentity())) {
      throw failure("PROCESS_JOB_RUNTIME_IDENTITY_MISMATCH");
    }
    JsonNode parsed = canonicalJson.parseCanonical(response.responseJson());
    if (!(parsed instanceof ObjectNode value)) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return new ModelCall(value, response.runtimeIdentity());
  }

  private <T> T boundedDecision(
      String taskKind, String jobKey, ObjectNode input, ObjectNode schema,
      ProcessDiscoveryProfile profile, ModelJobProviderBinding binding, String phase,
      Function<ObjectNode, T> parseDecision) {
    int actual = canonicalJson.encodeCanonical(input).size();
    int room = availableInputBytes(jobKey, taskKind, schema, profile.maxModelOutputBytes(), profile, binding);
    if (actual > room) throw capacityFailure(taskKind, jobKey, actual, room);
    Schema contract = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
    return singleDecision(taskKind, jobKey, input, schema, profile, binding, phase, value -> {
      requireIntermediateSchema(value, contract, taskKind + "_RESPONSE_INVALID");
      return parseDecision.apply(value);
    });
  }

  private static boolean boundedDecisionKind(String taskKind) {
    return GLOBAL_ASSESSMENT.equals(taskKind) || CANDIDATE_MATERIAL.equals(taskKind)
        || BOUNDED_READING_CHECK.equals(taskKind);
  }

  /** Executes one saved reading decision; unlike a process pair it has no DRAFT/REVIEW wrapper. */
  private <T> T singleDecision(
      String taskKind,
      String jobKey,
      ObjectNode input,
      ObjectNode schema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding,
      String phase,
      Function<ObjectNode, T> parseDecision) {
    String fingerprint = decisionFingerprint(taskKind, input, schema, profile, binding);
    boolean bounded = boundedDecisionKind(taskKind);
    if (bounded && modelJobs != null) {
      ObjectNode own = new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), phase)
          .readClaimedProcessReadingDecision(jobKey, taskKind, fingerprint, binding.quotaScope(),
              binding.expectedRuntimeIdentity(), input).orElse(null);
      if (own != null) {
        requireBoundedSavedRequest(own, taskKind, input, schema);
        return parseDecision.apply(object(own.path("response")));
      }
    }
    if (modelJobs != null && modelJobs.reuseFromModelBatchId() != null) {
      PrivateModelJobResultStore source =
          new PrivateModelJobResultStore(
              modelJobs.journalDirectory(), modelJobs.reuseFromModelBatchId(), phase);
      ObjectNode saved =
          source
              .readCompletedDecision(
                  jobKey, fingerprint, binding.quotaScope(), binding.expectedRuntimeIdentity())
              .orElse(null);
      if (saved != null) {
        if (bounded) requireBoundedSavedRequest(saved, taskKind, input, schema);
        T decision = parseDecision.apply(object(saved.path("response")));
        ObjectNode copied = saved.deepCopy();
        copied.put("runId", modelJobs.runId().value());
        copied.put("reusedFromModelBatchId", modelJobs.reuseFromModelBatchId().value());
        new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), phase)
            .writeDecision(jobKey, copied);
        return decision;
      }
    }
    ModelCall response = call(taskKind, jobKey, input, schema, profile, binding);
    T decision = parseDecision.apply(response.value());
    if (modelJobs != null) {
      ObjectNode record = JsonNodeFactory.instance.objectNode();
      record.put("schemaVersion", "process-reading-decision-v2");
      record.put("status", "COMPLETED");
      record.put("runId", modelJobs.runId().value());
      record.put("phase", phase);
      record.put("taskKind", taskKind);
      record.put("jobKey", jobKey);
      record.put("inputFingerprint", fingerprint);
      record.put("providerBindingKey", binding.key());
      record.put("quotaScope", binding.quotaScope());
      record.put("producerVersion", "v4");
      ObjectNode identity = record.putObject("runtimeIdentity");
      identity.put("upstreamProvider", response.runtimeIdentity().upstreamProvider());
      identity.put("model", response.runtimeIdentity().model());
      identity.put("reasoningEffort", response.runtimeIdentity().reasoningEffort());
      identity.put("sandbox", response.runtimeIdentity().sandbox());
      record.set("input", input);
      record.set("response", response.value());
      if (bounded) {
        record.put("systemInstructions", BusinessProcessPromptCatalog.instructionsFor(taskKind));
        record.set("outputSchema", schema);
      }
      new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), phase)
          .writeDecision(jobKey, record);
    }
    return decision;
  }

  private void requireBoundedSavedRequest(
      ObjectNode saved, String taskKind, ObjectNode input, ObjectNode schema) {
    if (!taskKind.equals(saved.path("taskKind").asText())
        || !BusinessProcessPromptCatalog.instructionsFor(taskKind).equals(saved.path("systemInstructions").asText())
        || !(saved.path("input") instanceof ObjectNode savedInput)
        || !(saved.path("outputSchema") instanceof ObjectNode savedSchema)
        || !canonicalJson.encodeCanonical(input).equals(canonicalJson.encodeCanonical(savedInput))
        || !canonicalJson.encodeCanonical(schema).equals(canonicalJson.encodeCanonical(savedSchema))) {
      throw failure("PROCESS_READING_DECISION_REQUEST_INVALID");
    }
  }

  private ModelJobProviderBinding binding(String phase, int ordinal) {
    if (modelJobs == null) {
      return new ModelJobProviderBinding(
          "single-provider", "direct-single-provider", 1, provider, null);
    }
    return modelJobs.binding(phase, ordinal).forJobOrdinal(ordinal);
  }

  private BoundedModelJobExecutor executor() {
    Map<String, Integer> caps =
        modelJobs.providers().values().stream()
            .collect(
                Collectors.toMap(
                    ModelJobProviderBinding::key, ModelJobProviderBinding::maxConcurrentJobs));
    return new BoundedModelJobExecutor(modelJobs.maxConcurrentJobs(), caps);
  }

  private String inputFingerprint(
      String draftKind,
      String reviewKind,
      ObjectNode input,
      ObjectNode schema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "business-process-job-input-fingerprint-v2");
    value.put("moduleVersion", "repository-business-process-catalog-v2");
    value.put("providerBindingKey", binding.key());
    value.put("quotaScope", binding.quotaScope());
    value.put("inputSha256", sha256(canonicalJson.encodeCanonical(input)));
    value.put("draftInstructions", BusinessProcessPromptCatalog.instructionsFor(draftKind));
    value.put("reviewInstructions", BusinessProcessPromptCatalog.instructionsFor(reviewKind));
    value.put("outputSchemaSha256", sha256(canonicalJson.encodeCanonical(schema)));
    value.put("maxModelInputBytes", profile.maxModelInputBytes());
    value.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    if (binding.expectedRuntimeIdentity() != null) {
      ObjectNode identity = value.putObject("expectedRuntimeIdentity");
      identity.put("upstreamProvider", binding.expectedRuntimeIdentity().upstreamProvider());
      identity.put("model", binding.expectedRuntimeIdentity().model());
      identity.put("reasoningEffort", binding.expectedRuntimeIdentity().reasoningEffort());
      identity.put("sandbox", binding.expectedRuntimeIdentity().sandbox());
    }
    return sha256(canonicalJson.encodeCanonical(value));
  }

  private String decisionFingerprint(
      String taskKind,
      ObjectNode input,
      ObjectNode schema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "process-reading-decision-input-v2");
    value.put("producerVersion", "v4");
    value.put("taskKind", taskKind);
    value.put("providerBindingKey", binding.key());
    value.put("quotaScope", binding.quotaScope());
    value.put("inputSha256", sha256(canonicalJson.encodeCanonical(input)));
    value.put("instructions", BusinessProcessPromptCatalog.instructionsFor(taskKind));
    value.put("outputSchemaSha256", sha256(canonicalJson.encodeCanonical(schema)));
    value.put("maxModelInputBytes", profile.maxModelInputBytes());
    value.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    if (binding.expectedRuntimeIdentity() != null) {
      ObjectNode identity = value.putObject("expectedRuntimeIdentity");
      identity.put("upstreamProvider", binding.expectedRuntimeIdentity().upstreamProvider());
      identity.put("model", binding.expectedRuntimeIdentity().model());
      identity.put("reasoningEffort", binding.expectedRuntimeIdentity().reasoningEffort());
      identity.put("sandbox", binding.expectedRuntimeIdentity().sandbox());
    }
    return sha256(canonicalJson.encodeCanonical(value));
  }

  private String processFingerprint(
      ObjectNode input,
      ProcessLocalReferenceMap localReferences,
      ObjectNode processSchema,
      ObjectNode finalSchema,
      ProcessDiscoveryProfile profile,
      ModelJobProviderBinding binding) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "business-process-three-stage-input-fingerprint-v2");
    value.put("pipeline", PROCESS_PIPELINE);
    value.put("producerVersion", "v5");
    value.put("inputEncodingVersion", ProcessLocalReferenceMap.VERSION);
    value.set("localReferenceMap", localReferences.toPrivateRecord());
    strings(
        value.putArray("taskSequence"), List.of(PROCESS_DRAFT, PROCESS_WRITE, PROCESS_RULE_REVIEW));
    value.put(
        "readingAndReviewFingerprint",
        inputFingerprint(PROCESS_DRAFT, PROCESS_RULE_REVIEW, input, finalSchema, profile, binding));
    value.put("writingInstructions", BusinessProcessPromptCatalog.instructionsFor(PROCESS_WRITE));
    value.put("draftWritingSchemaSha256", sha256(canonicalJson.encodeCanonical(processSchema)));
    value.put("maxCardsPerCatalogShard", profile.maxCardsPerCatalogShard());
    value.put("maxActivitiesPerCandidate", profile.maxActivitiesPerCandidate());
    value.put("maxRequestedSourceRefs", profile.maxRequestedSourceRefs());
    value.put("maxRequestedSourceChars", profile.maxRequestedSourceChars());
    value.put("maxProcessesPerCandidate", profile.maxProcessesPerCandidate());
    value.put("maxValuesPerField", profile.maxValuesPerField());
    value.put("maxTextCharsPerValue", profile.maxTextCharsPerValue());
    return sha256(canonicalJson.encodeCanonical(value));
  }

  private ReviewedPair reopenPair(
      String phase, String jobKey, String inputFingerprint, ModelJobProviderBinding binding) {
    if (modelJobs == null || modelJobs.reuseFromModelBatchId() == null) {
      return null;
    }
    ObjectNode saved =
        new PrivateModelJobResultStore(
                modelJobs.journalDirectory(), modelJobs.reuseFromModelBatchId(), phase)
            .readCompleted(
                jobKey, inputFingerprint, binding.quotaScope(), binding.expectedRuntimeIdentity())
            .orElse(null);
    if (saved == null) {
      return null;
    }
    ModelCall draft = new ModelCall(object(saved.path("draft")), binding.expectedRuntimeIdentity());
    ModelCall review =
        new ModelCall(object(saved.path("review")), binding.expectedRuntimeIdentity());
    ObjectNode copied = saved.deepCopy();
    copied.put("runId", modelJobs.runId().value());
    copied.put("reusedFromModelBatchId", modelJobs.reuseFromModelBatchId().value());
    new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), phase)
        .write(jobKey, copied);
    return new ReviewedPair(draft, review);
  }

  private ReviewedProcess reopenProcess(
      String jobKey,
      String inputFingerprint,
      ObjectNode input,
      ProcessLocalReferenceMap localReferences,
      Schema intermediateSchema,
      Schema finalResponseSchema,
      ModelJobProviderBinding binding) {
    if (modelJobs == null || modelJobs.reuseFromModelBatchId() == null) {
      return null;
    }
    ObjectNode saved =
        new PrivateModelJobResultStore(
                modelJobs.journalDirectory(), modelJobs.reuseFromModelBatchId(), "business-process")
            .readCompletedProcessV5(
                jobKey, inputFingerprint, binding.quotaScope(), binding.expectedRuntimeIdentity())
            .orElse(null);
    if (saved == null) {
      return null;
    }
    requireReusableProcess(saved, jobKey, binding, localReferences);
    if (!input.equals(saved.path("input"))) {
      throw failure("MODEL_JOB_RESULT_INPUT_MISMATCH");
    }
    requireIntermediateSchema(
        object(saved.path("draft")), intermediateSchema, "MODEL_JOB_RESULT_INVALID");
    requireIntermediateSchema(
        object(saved.path("writing")), intermediateSchema, "MODEL_JOB_RESULT_INVALID");
    requireIntermediateSchema(
        object(saved.path("review")), finalResponseSchema, "MODEL_JOB_RESULT_INVALID");
    requireLocalUseClosure(object(saved.path("draft")));
    requireLocalUseClosure(object(saved.path("writing")));
    requireWritingPreservesFacts(object(saved.path("draft")), object(saved.path("writing")));
    return new ReviewedProcess(
        new ModelCall(object(saved.path("draft")), binding.expectedRuntimeIdentity()),
        new ModelCall(object(saved.path("writing")), binding.expectedRuntimeIdentity()),
        new ModelCall(object(saved.path("review")), binding.expectedRuntimeIdentity()));
  }

  /** Validates the extra immutable packet contract owned only by cross-object process reuse. */
  private void requireReusableProcess(
      ObjectNode saved,
      String jobKey,
      ModelJobProviderBinding binding,
      ProcessLocalReferenceMap localReferences) {
    if (!modelJobs.reuseFromModelBatchId().value().equals(nullableText(saved.path("runId")))
        || !"business-process".equals(nullableText(saved.path("phase")))
        || !jobKey.equals(nullableText(saved.path("jobKey")))
        || !binding.key().equals(nullableText(saved.path("providerBindingKey")))
        || !(saved.path("readingPacket") instanceof ObjectNode packet)
        || !"process-reading-packet-v2".equals(nullableText(packet.path("schemaVersion")))
        || !ProcessLocalReferenceMap.VERSION.equals(
            nullableText(saved.path("inputEncodingVersion")))
        || !localReferences.toPrivateRecord().equals(saved.path("localReferenceMap"))
        || !(saved.path("sourceReferenceMapping") instanceof ArrayNode)) {
      throw failure("MODEL_JOB_RESULT_INVALID");
    }
  }

  private void savePair(
      String phase,
      String jobKey,
      String inputFingerprint,
      ModelJobProviderBinding binding,
      ModelCall draft,
      ModelCall review) {
    if (modelJobs == null) {
      return;
    }
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", "model-job-reviewed-result-v2");
    record.put("status", "COMPLETED");
    record.put("runId", modelJobs.runId().value());
    record.put("phase", phase);
    record.put("jobKey", jobKey);
    record.put("inputFingerprint", inputFingerprint);
    record.put("providerBindingKey", binding.key());
    record.put("quotaScope", binding.quotaScope());
    ObjectNode identity = record.putObject("runtimeIdentity");
    identity.put("upstreamProvider", review.runtimeIdentity().upstreamProvider());
    identity.put("model", review.runtimeIdentity().model());
    identity.put("reasoningEffort", review.runtimeIdentity().reasoningEffort());
    identity.put("sandbox", review.runtimeIdentity().sandbox());
    record.set("draft", draft.value());
    record.set("review", review.value());
    record.putNull("reusedFromModelBatchId");
    new PrivateModelJobResultStore(modelJobs.journalDirectory(), modelJobs.runId(), phase)
        .write(jobKey, record);
  }

  private void saveProcessTriple(
      String jobKey,
      String inputFingerprint,
      ModelJobProviderBinding binding,
      ModelCall draft,
      ModelCall writing,
      ModelCall review,
      ObjectNode input,
      ProcessLocalReferenceMap localReferences,
      List<SourceReferenceMapping> sourceReferenceMapping,
      boolean reused) {
    if (modelJobs == null) {
      return;
    }
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", "model-job-reviewed-result-v5");
    record.put("pipeline", PROCESS_PIPELINE);
    record.put("producerVersion", "v5");
    record.put("inputEncodingVersion", ProcessLocalReferenceMap.VERSION);
    record.set("localReferenceMap", localReferences.toPrivateRecord());
    record.put("status", "COMPLETED");
    record.put("runId", modelJobs.runId().value());
    record.put("phase", "business-process");
    record.put("jobKey", jobKey);
    record.put("inputFingerprint", inputFingerprint);
    record.put("providerBindingKey", binding.key());
    record.put("quotaScope", binding.quotaScope());
    ObjectNode identity = record.putObject("runtimeIdentity");
    identity.put("upstreamProvider", review.runtimeIdentity().upstreamProvider());
    identity.put("model", review.runtimeIdentity().model());
    identity.put("reasoningEffort", review.runtimeIdentity().reasoningEffort());
    identity.put("sandbox", review.runtimeIdentity().sandbox());
    record.set("draft", draft.value());
    record.set("writing", writing.value());
    record.set("review", review.value());
    record.set("input", input);
    record.set("readingPacket", input.path("readingPacket"));
    ArrayNode mapping = record.putArray("sourceReferenceMapping");
    sourceReferenceMapping.forEach(
        source -> {
          ObjectNode value = mapping.addObject();
          value.put("localRef", source.localRef());
          value.put("finalRef", source.finalRef());
          value.put("file", source.source().file());
          value.put("startLine", source.source().startLine());
          value.put("endLine", source.source().endLine());
          value.put("snippet", source.source().snippet());
        });
    if (reused) {
      record.put("reusedFromModelBatchId", modelJobs.reuseFromModelBatchId().value());
    } else {
      record.putNull("reusedFromModelBatchId");
    }
    new PrivateModelJobResultStore(
            modelJobs.journalDirectory(), modelJobs.runId(), "business-process")
        .write(jobKey, record);
  }

  private CatalogResult parseCatalog(ObjectNode value, List<ActivityIndexCard> expectedCards) {
    Set<String> expectedIds =
        expectedCards.stream().map(ActivityIndexCard::activityId).collect(Collectors.toSet());
    List<AreaSeed> areas = new ArrayList<>();
    Set<String> areaLocalIds = new HashSet<>();
    for (JsonNode item : array(value, "businessAreas")) {
      ObjectNode area = object(item);
      String localId = text(area, "areaLocalId");
      if (!areaLocalIds.add(localId)) {
        throw failure("PROCESS_CATALOG_DUPLICATE_AREA");
      }
      List<String> activityIds = strings(area, "activityIds").stream().distinct().toList();
      requireSubset(activityIds, expectedIds, "PROCESS_CATALOG_UNKNOWN_ACTIVITY");
      areas.add(new AreaSeed(localId, text(area, "name"), text(area, "purpose"), activityIds));
    }
    List<RepositoryBusinessProcessCatalog.BusinessAlias> aliases = new ArrayList<>();
    Set<String> canonicalAliasNames = new HashSet<>();
    for (JsonNode item : array(value, "aliases")) {
      ObjectNode alias = object(item);
      String canonicalName = text(alias, "canonicalName");
      if (!canonicalAliasNames.add(canonicalName)) {
        throw failure("PROCESS_CATALOG_DUPLICATE_ALIAS");
      }
      List<String> observedAliases = strings(alias, "aliases");
      if (observedAliases.stream().distinct().count() != observedAliases.size()) {
        throw failure("PROCESS_CATALOG_DUPLICATE_ALIAS_VALUE");
      }
      aliases.add(
          new RepositoryBusinessProcessCatalog.BusinessAlias(canonicalName, observedAliases));
    }
    List<Candidate> candidates = new ArrayList<>();
    Set<String> localCandidateIds = new HashSet<>();
    for (JsonNode item : array(value, "candidateProcesses")) {
      ObjectNode candidate = object(item);
      String localId = text(candidate, "candidateLocalId");
      if (!localCandidateIds.add(localId)) {
        throw failure("PROCESS_CATALOG_DUPLICATE_CANDIDATE");
      }
      List<CandidateUse> uses = new ArrayList<>();
      Set<CandidateActivityVariant> usedActivityVariants = new HashSet<>();
      for (JsonNode useValue : array(candidate, "activityUses")) {
        ObjectNode use = object(useValue);
        String activityId = text(use, "activityId");
        String variant = text(use, "variant");
        if (!expectedIds.contains(activityId)
            || !usedActivityVariants.add(new CandidateActivityVariant(activityId, variant))) {
          throw failure("PROCESS_CATALOG_INVALID_CANDIDATE_MEMBERSHIP");
        }
        String role = text(use, "role");
        if (!CANDIDATE_ROLES.contains(role)) {
          throw failure("PROCESS_CATALOG_INVALID_ACTIVITY_ROLE");
        }
        uses.add(new CandidateUse(activityId, role, variant));
      }
      if (uses.isEmpty()) {
        throw failure("PROCESS_CATALOG_EMPTY_CANDIDATE");
      }
      String name = text(candidate, "name");
      String purpose = text(candidate, "purpose");
      String candidateId = candidateId(name, purpose, uses);
      candidates.add(
          new Candidate(
              candidateId, localId, name, purpose, purpose, List.copyOf(uses), List.of()));
    }
    List<ProcessCoverage.ActivityDisposition> dispositions = new ArrayList<>();
    Set<String> dispositionIds = new HashSet<>();
    for (JsonNode item : array(value, "activityDispositions")) {
      ObjectNode disposition = object(item);
      String activityId = text(disposition, "activityId");
      String kind = text(disposition, "disposition");
      if (!expectedIds.contains(activityId)
          || !dispositionIds.add(activityId)
          || !ACTIVITY_DISPOSITIONS.contains(kind)) {
        throw failure("PROCESS_CATALOG_ACTIVITY_DISPOSITION_INVALID");
      }
      boolean member =
          candidates.stream()
              .flatMap(candidate -> candidate.uses().stream())
              .anyMatch(use -> use.activityId().equals(activityId));
      String reason = text(disposition, "reason");
      if (member) {
        kind = "PROCESS_MEMBER";
      } else if ("PROCESS_MEMBER".equals(kind)) {
        throw failure("PROCESS_CATALOG_PROCESS_MEMBER_WITHOUT_CANDIDATE");
      }
      String activityName =
          expectedCards.stream()
              .filter(card -> activityId.equals(card.activityId()))
              .map(ActivityIndexCard::name)
              .findFirst()
              .orElseThrow(() -> failure("PROCESS_CATALOG_ACTIVITY_NAME_MISSING"));
      dispositions.add(
          new ProcessCoverage.ActivityDisposition(activityId, activityName, kind, reason));
    }
    if (!dispositionIds.equals(expectedIds)) {
      throw failure("PROCESS_CATALOG_ACTIVITY_DENOMINATOR_OPEN");
    }
    return new CatalogResult(
        List.copyOf(areas),
        aliases.stream()
            .sorted(
                Comparator.comparing(
                    RepositoryBusinessProcessCatalog.BusinessAlias::canonicalName, UTF8_ORDER))
            .toList(),
        candidates.stream().sorted(Comparator.comparing(Candidate::candidateId)).toList(),
        dispositions.stream()
            .sorted(Comparator.comparing(ProcessCoverage.ActivityDisposition::activityId))
            .toList(),
        strings(value, "unresolvedQuestions"));
  }

  private CatalogResult parseMergedCatalogReview(
      ObjectNode draft, ObjectNode review, List<ActivityIndexCard> expectedCards) {
    Set<String> expectedIds =
        expectedCards.stream().map(ActivityIndexCard::activityId).collect(Collectors.toSet());
    List<String> reviewedDispositionIds = new ArrayList<>();
    for (JsonNode value : array(review, "activityDispositions")) {
      reviewedDispositionIds.add(text(object(value), "activityId"));
    }
    if (reviewedDispositionIds.size() == expectedIds.size()
        && reviewedDispositionIds.stream().distinct().count() == expectedIds.size()
        && expectedIds.containsAll(reviewedDispositionIds)) {
      return parseCatalog(review, expectedCards);
    }

    Map<String, ProcessCoverage.ActivityDisposition> draftDispositions =
        catalogDispositionLedger(draft, expectedCards);
    Set<String> reviewedMembers = new HashSet<>();
    for (JsonNode candidateValue : array(review, "candidateProcesses")) {
      for (JsonNode useValue : array(object(candidateValue), "activityUses")) {
        reviewedMembers.add(text(object(useValue), "activityId"));
      }
    }

    ObjectNode reconciled = review.deepCopy();
    ArrayNode dispositions = reconciled.putArray("activityDispositions");
    expectedCards.stream()
        .sorted(Comparator.comparing(ActivityIndexCard::activityId, UTF8_ORDER))
        .forEach(
            card -> {
              ProcessCoverage.ActivityDisposition baseline =
                  draftDispositions.get(card.activityId());
              ObjectNode disposition = dispositions.addObject();
              disposition.put("activityId", card.activityId());
              if (reviewedMembers.contains(card.activityId())) {
                disposition.put("disposition", "PROCESS_MEMBER");
                disposition.put("reason", baseline.reason());
              } else if ("PROCESS_MEMBER".equals(baseline.disposition())) {
                disposition.put("disposition", "UNCLASSIFIED");
                disposition.put("reason", REMOVED_MEMBER_REASON);
              } else {
                disposition.put("disposition", baseline.disposition());
                disposition.put("reason", baseline.reason());
              }
            });
    return parseCatalog(reconciled, expectedCards);
  }

  private Map<String, ProcessCoverage.ActivityDisposition> catalogDispositionLedger(
      ObjectNode value, List<ActivityIndexCard> expectedCards) {
    Map<String, ActivityIndexCard> cardsById =
        expectedCards.stream()
            .collect(Collectors.toMap(ActivityIndexCard::activityId, Function.identity()));
    Map<String, ProcessCoverage.ActivityDisposition> dispositions = new LinkedHashMap<>();
    for (JsonNode item : array(value, "activityDispositions")) {
      ObjectNode disposition = object(item);
      String activityId = text(disposition, "activityId");
      String kind = text(disposition, "disposition");
      ActivityIndexCard card = cardsById.get(activityId);
      if (card == null
          || dispositions.containsKey(activityId)
          || !ACTIVITY_DISPOSITIONS.contains(kind)) {
        throw failure("PROCESS_CATALOG_ACTIVITY_DISPOSITION_INVALID");
      }
      dispositions.put(
          activityId,
          new ProcessCoverage.ActivityDisposition(
              activityId, card.name(), kind, text(disposition, "reason")));
    }
    if (!dispositions.keySet().equals(cardsById.keySet())) {
      throw failure("PROCESS_CATALOG_ACTIVITY_DENOMINATOR_OPEN");
    }
    return Map.copyOf(dispositions);
  }

  private ParsedCandidateDraft parseCandidate(
      ObjectNode value,
      ReadingPacket packet,
      FrozenCorpus corpus,
      ProcessDiscoveryProfile profile) {
    Candidate candidate = packet.candidate();
    String disposition = text(value, "disposition");
    if (!CANDIDATE_DISPOSITIONS.contains(disposition)
        || "NOT_PROCESSED_CAPACITY".equals(disposition)) {
      throw failure("PROCESS_CANDIDATE_DISPOSITION_INVALID");
    }
    ArrayNode processValues = array(value, "processes");
    boolean expectsProcesses = Set.of("RECONSTRUCTED", "SPLIT").contains(disposition);
    if (expectsProcesses != !processValues.isEmpty()) {
      throw failure("PROCESS_CANDIDATE_OUTPUT_DISPOSITION_MISMATCH");
    }
    if (expectsProcesses) {
      Set<String> expectedActivityIds =
          candidate.uses().stream().map(CandidateUse::activityId).collect(Collectors.toSet());
      Set<String> responseActivityIds = new HashSet<>();
      for (JsonNode processValue : processValues) {
        for (JsonNode useValue : array(object(processValue), "activityUses")) {
          responseActivityIds.add(text(object(useValue), "activityId"));
        }
      }
      if (expectedActivityIds.containsAll(responseActivityIds)
          && !responseActivityIds.equals(expectedActivityIds)) {
        throw failure("PROCESS_CANDIDATE_ACTIVITY_COVERAGE_OPEN");
      }
    }
    List<RepositoryBusinessProcessCatalog.BusinessProcess> processes = new ArrayList<>();
    Set<String> processLocalIds = new HashSet<>();
    for (JsonNode processValue : processValues) {
      ObjectNode process = object(processValue);
      if (!processLocalIds.add(text(process, "processLocalId"))) {
        throw failure("PROCESS_CANDIDATE_DUPLICATE_PROCESS");
      }
      processes.add(process(process, packet, corpus));
    }
    if (processes.size() > profile.maxProcessesPerCandidate()) {
      throw failure("PROCESS_CANDIDATE_OUTPUT_CAPACITY_EXCEEDED");
    }
    if (expectsProcesses) {
      Set<String> expectedActivityIds =
          candidate.uses().stream().map(CandidateUse::activityId).collect(Collectors.toSet());
      Set<String> usedActivityIds =
          processes.stream()
              .flatMap(process -> process.activityUses().stream())
              .map(RepositoryBusinessProcessCatalog.ActivityUse::activityId)
              .collect(Collectors.toSet());
      if (!usedActivityIds.equals(expectedActivityIds)) {
        throw failure("PROCESS_CANDIDATE_ACTIVITY_COVERAGE_OPEN");
      }
    }
    return new ParsedCandidateDraft(disposition, text(value, "reason"), List.copyOf(processes));
  }

  private RepositoryBusinessProcessCatalog.BusinessProcess process(
      ObjectNode value, ReadingPacket packet, FrozenCorpus corpus) {
    Candidate candidate = packet.candidate();
    String processId = "business-process:" + sha256(canonicalJson.encodeCanonical(value));
    Set<String> candidateIds =
        candidate.uses().stream().map(CandidateUse::activityId).collect(Collectors.toSet());
    Set<String> allowedStatements =
        packet.activityIds().stream()
            .flatMap(activityId -> corpus.statementHandles(activityId).stream())
            .collect(Collectors.toSet());
    Set<String> allowedSources =
        packet.sources().stream().map(SourceReference::ref).collect(Collectors.toSet());
    Map<String, RepositoryBusinessProcessCatalog.ActivityUse> useByLocalId = new LinkedHashMap<>();
    for (JsonNode item : array(value, "activityUses")) {
      ObjectNode use = object(item);
      String localId = text(use, "useLocalId");
      String activityId = text(use, "activityId");
      String role = text(use, "role");
      String variant = text(use, "variant");
      if (!candidateIds.contains(activityId) || !CANDIDATE_ROLES.contains(role)) {
        throw failure("PROCESS_ACTIVITY_USE_INVALID");
      }
      List<String> statementRefs = strings(use, "statementRefs").stream().distinct().toList();
      requireSubset(statementRefs, allowedStatements, "PROCESS_STATEMENT_REFERENCE_INVALID");
      List<String> sourceRefs = strings(use, "sourceRefs").stream().distinct().toList();
      requireSubset(sourceRefs, allowedSources, "PROCESS_SOURCE_REFERENCE_INVALID");
      String useId =
          "activity-use:"
              + sha256(
                  canonicalJson.encodeCanonical(
                      activityUseIdentity(
                          candidate.candidateId(),
                          activityId,
                          role,
                          variant,
                          statementRefs,
                          sourceRefs)));
      if (useByLocalId.put(
              localId,
              new RepositoryBusinessProcessCatalog.ActivityUse(
                  useId, activityId, role, variant, statementRefs, sourceRefs))
          != null) {
        throw failure("PROCESS_DUPLICATE_ACTIVITY_USE");
      }
    }
    if (useByLocalId.isEmpty()) {
      throw failure("PROCESS_ACTIVITY_USE_REQUIRED");
    }
    List<RepositoryBusinessProcessCatalog.ProcessStage> stages = new ArrayList<>();
    Set<Integer> orders = new HashSet<>();
    for (JsonNode item : array(value, "stages")) {
      ObjectNode stage = object(item);
      int order = positiveInt(stage, "order");
      if (!orders.add(order)) {
        throw failure("PROCESS_STAGE_ORDER_DUPLICATE");
      }
      List<String> localUseIds = strings(stage, "activityUseLocalIds");
      if (!useByLocalId.keySet().containsAll(localUseIds)) {
        throw failure("PROCESS_STAGE_ACTIVITY_USE_INVALID");
      }
      List<String> statementRefs = strings(stage, "statementRefs").stream().distinct().toList();
      List<String> sourceRefs = strings(stage, "sourceRefs").stream().distinct().toList();
      requireSubset(statementRefs, allowedStatements, "PROCESS_STAGE_STATEMENT_REFERENCE_INVALID");
      requireSubset(sourceRefs, allowedSources, "PROCESS_STAGE_SOURCE_REFERENCE_INVALID");
      String certainty = certainty(stage);
      requireConfirmedBasis(certainty, statementRefs, sourceRefs);
      stages.add(
          new RepositoryBusinessProcessCatalog.ProcessStage(
              order,
              text(stage, "name"),
              text(stage, "narrative"),
              localUseIds.stream()
                  .map(useByLocalId::get)
                  .map(RepositoryBusinessProcessCatalog.ActivityUse::activityUseId)
                  .toList(),
              strings(stage, "entryConditions"),
              strings(stage, "actions"),
              strings(stage, "stateChanges"),
              strings(stage, "rejectionConditions"),
              strings(stage, "outcomes"),
              strings(stage, "transitions"),
              certainty,
              statementRefs,
              sourceRefs));
    }
    stages.sort(Comparator.comparingInt(RepositoryBusinessProcessCatalog.ProcessStage::order));
    for (int index = 0; index < stages.size(); index++) {
      if (stages.get(index).order() != index + 1) {
        throw failure("PROCESS_STAGE_ORDER_NOT_CONTIGUOUS");
      }
    }
    List<RepositoryBusinessProcessCatalog.BusinessRule> rules = new ArrayList<>();
    for (JsonNode item : array(value, "businessRules")) {
      ObjectNode rule = object(item);
      List<String> localUseIds = strings(rule, "activityUseLocalIds");
      if (localUseIds.isEmpty()
          || localUseIds.stream().distinct().count() != localUseIds.size()
          || !useByLocalId.keySet().containsAll(localUseIds)) {
        throw failure("PROCESS_RULE_ACTIVITY_USE_INVALID");
      }
      List<RepositoryBusinessProcessCatalog.ActivityUse> ruleUses =
          localUseIds.stream().map(useByLocalId::get).toList();
      List<String> statementRefs = strings(rule, "statementRefs").stream().distinct().toList();
      List<String> sourceRefs = strings(rule, "sourceRefs").stream().distinct().toList();
      requireSubset(statementRefs, allowedStatements, "PROCESS_RULE_STATEMENT_REFERENCE_INVALID");
      requireSubset(sourceRefs, allowedSources, "PROCESS_RULE_SOURCE_REFERENCE_INVALID");
      String certainty = certainty(rule);
      requireConfirmedBasis(certainty, statementRefs, sourceRefs);
      rules.add(
          new RepositoryBusinessProcessCatalog.BusinessRule(
              text(rule, "subject"),
              text(rule, "when"),
              text(rule, "actionOrDecision"),
              nullableText(rule.path("otherwise")),
              text(rule, "result"),
              certainty,
              ruleUses.stream()
                  .map(RepositoryBusinessProcessCatalog.ActivityUse::activityUseId)
                  .toList(),
              statementRefs,
              sourceRefs));
    }
    List<RepositoryBusinessProcessCatalog.KnowledgeItem> knowledge = new ArrayList<>();
    for (JsonNode item : array(value, "knowledgeItems")) {
      ObjectNode knowledgeValue = object(item);
      List<String> statementRefs =
          strings(knowledgeValue, "statementRefs").stream().distinct().toList();
      List<String> sourceRefs = strings(knowledgeValue, "sourceRefs").stream().distinct().toList();
      requireSubset(
          statementRefs, allowedStatements, "PROCESS_KNOWLEDGE_STATEMENT_REFERENCE_INVALID");
      requireSubset(sourceRefs, allowedSources, "PROCESS_KNOWLEDGE_SOURCE_REFERENCE_INVALID");
      String certainty = certainty(knowledgeValue);
      requireConfirmedBasis(certainty, statementRefs, sourceRefs);
      knowledge.add(
          new RepositoryBusinessProcessCatalog.KnowledgeItem(
              text(knowledgeValue, "kind"),
              text(knowledgeValue, "text"),
              processId,
              certainty,
              statementRefs,
              sourceRefs));
    }
    List<String> supportIds = strings(value, "supportActivityUseLocalIds");
    if (!useByLocalId.keySet().containsAll(supportIds)) {
      throw failure("PROCESS_SUPPORT_ACTIVITY_USE_INVALID");
    }
    List<String> processSources =
        java.util.stream.Stream.of(
                useByLocalId.values().stream().flatMap(use -> use.sourceRefs().stream()),
                stages.stream().flatMap(stage -> stage.sourceRefs().stream()),
                rules.stream().flatMap(rule -> rule.sourceRefs().stream()),
                knowledge.stream().flatMap(item -> item.sourceRefs().stream()))
            .flatMap(Function.identity())
            .distinct()
            .sorted(UTF8_ORDER)
            .toList();
    return new RepositoryBusinessProcessCatalog.BusinessProcess(
        processId,
        text(value, "name"),
        text(value, "purpose"),
        text(value, "scope"),
        strings(value, "participants"),
        strings(value, "businessObjects"),
        List.copyOf(useByLocalId.values()),
        stages,
        strings(value, "branches"),
        rules,
        strings(value, "endResults"),
        supportIds.stream()
            .map(useByLocalId::get)
            .map(RepositoryBusinessProcessCatalog.ActivityUse::activityUseId)
            .toList(),
        knowledge,
        strings(value, "pendingConnections"),
        processSources);
  }

  private ConsolidationDecision parseConsolidation(
      ObjectNode value, List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {
    Set<String> processIds =
        processes.stream()
            .map(RepositoryBusinessProcessCatalog.BusinessProcess::processId)
            .collect(Collectors.toSet());
    List<AreaDecision> areas = new ArrayList<>();
    Set<String> areaIds = new HashSet<>();
    for (JsonNode item : array(value, "businessAreas")) {
      ObjectNode area = object(item);
      String areaId = text(area, "areaId");
      if (!areaIds.add(areaId)) {
        throw failure("PROCESS_CONSOLIDATION_DUPLICATE_AREA");
      }
      List<String> ids = strings(area, "processIds");
      requireSubset(ids, processIds, "PROCESS_CONSOLIDATION_AREA_PROCESS_INVALID");
      areas.add(new AreaDecision(areaId, text(area, "name"), text(area, "purpose"), ids));
    }
    List<ProcessDecision> decisions = new ArrayList<>();
    Set<String> decided = new HashSet<>();
    for (JsonNode item : array(value, "processDecisions")) {
      ObjectNode decision = object(item);
      String processId = text(decision, "processId");
      String disposition = text(decision, "disposition");
      String target = nullableText(decision.path("targetProcessId"));
      if (!processIds.contains(processId)
          || !decided.add(processId)
          || !Set.of("KEEP", "MERGE_INTO", "REJECT").contains(disposition)
          || ("MERGE_INTO".equals(disposition) != (target != null))
          || (target != null && (!processIds.contains(target) || target.equals(processId)))) {
        throw failure("PROCESS_CONSOLIDATION_DECISION_INVALID");
      }
      decisions.add(new ProcessDecision(processId, disposition, target, text(decision, "reason")));
    }
    if (!decided.equals(processIds)) {
      throw failure("PROCESS_CONSOLIDATION_PROCESS_DENOMINATOR_OPEN");
    }
    Map<String, ProcessDecision> byId =
        decisions.stream()
            .collect(Collectors.toMap(ProcessDecision::processId, Function.identity()));
    for (ProcessDecision decision : decisions) {
      if (decision.targetProcessId() != null
          && !"KEEP".equals(byId.get(decision.targetProcessId()).disposition())) {
        throw failure("PROCESS_CONSOLIDATION_MERGE_TARGET_INVALID");
      }
    }
    List<RepositoryBusinessProcessCatalog.ProcessRelation> relations = new ArrayList<>();
    Set<String> allowedSourceRefs =
        processes.stream()
            .flatMap(process -> process.sourceRefs().stream())
            .collect(Collectors.toSet());
    for (JsonNode item : array(value, "processRelations")) {
      ObjectNode relation = object(item);
      String from = text(relation, "fromProcessId");
      String to = text(relation, "toProcessId");
      List<String> refs = strings(relation, "sourceRefs");
      if (!processIds.contains(from) || !processIds.contains(to) || from.equals(to)) {
        throw failure("PROCESS_CONSOLIDATION_RELATION_INVALID");
      }
      requireSubset(refs, allowedSourceRefs, "PROCESS_CONSOLIDATION_SOURCE_REFERENCE_INVALID");
      relations.add(
          new RepositoryBusinessProcessCatalog.ProcessRelation(
              from,
              to,
              text(relation, "relationType"),
              text(relation, "description"),
              certainty(relation),
              refs));
    }
    return new ConsolidationDecision(
        List.copyOf(areas),
        List.copyOf(decisions),
        List.copyOf(relations),
        strings(value, "pendingConfirmations"));
  }

  private RepositoryBusinessProcessCatalog applyConsolidation(
      CatalogResult catalog,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes,
      ConsolidationDecision consolidation,
      FrozenCorpus corpus) {
    Map<String, RepositoryBusinessProcessCatalog.BusinessProcess> byId =
        processes.stream()
            .collect(
                Collectors.toMap(
                    RepositoryBusinessProcessCatalog.BusinessProcess::processId,
                    Function.identity()));
    Map<String, List<RepositoryBusinessProcessCatalog.BusinessProcess>> merges = new HashMap<>();
    Set<String> kept = new HashSet<>();
    for (ProcessDecision decision : consolidation.decisions()) {
      if ("KEEP".equals(decision.disposition())) {
        kept.add(decision.processId());
      } else if ("MERGE_INTO".equals(decision.disposition())) {
        merges
            .computeIfAbsent(decision.targetProcessId(), ignored -> new ArrayList<>())
            .add(byId.get(decision.processId()));
      }
    }
    List<RepositoryBusinessProcessCatalog.BusinessProcess> published = new ArrayList<>();
    for (String processId : kept.stream().sorted(UTF8_ORDER).toList()) {
      published.add(merge(byId.get(processId), merges.getOrDefault(processId, List.of())));
    }
    Map<String, String> finalId = new HashMap<>();
    for (ProcessDecision decision : consolidation.decisions()) {
      if ("KEEP".equals(decision.disposition())) {
        finalId.put(decision.processId(), decision.processId());
      } else if ("MERGE_INTO".equals(decision.disposition())) {
        finalId.put(decision.processId(), decision.targetProcessId());
      }
    }
    List<RepositoryBusinessProcessCatalog.ProcessRelation> relations =
        consolidation.relations().stream()
            .filter(
                relation ->
                    finalId.containsKey(relation.fromProcessId())
                        && finalId.containsKey(relation.toProcessId()))
            .map(
                relation ->
                    new RepositoryBusinessProcessCatalog.ProcessRelation(
                        finalId.get(relation.fromProcessId()),
                        finalId.get(relation.toProcessId()),
                        relation.relationType(),
                        relation.description(),
                        relation.certainty(),
                        relation.sourceRefs()))
            .filter(relation -> !relation.fromProcessId().equals(relation.toProcessId()))
            .distinct()
            .toList();
    List<RepositoryBusinessProcessCatalog.BusinessArea> areas =
        consolidation.areas().stream()
            .map(
                area ->
                    new RepositoryBusinessProcessCatalog.BusinessArea(
                        area.areaId(),
                        area.name(),
                        area.purpose(),
                        area.processIds().stream()
                            .map(finalId::get)
                            .filter(Objects::nonNull)
                            .distinct()
                            .sorted(UTF8_ORDER)
                            .toList()))
            .toList();
    List<String> standalone = activityIds(catalog, "STANDALONE");
    List<String> unclassified = activityIds(catalog, "UNCLASSIFIED");
    List<RepositoryBusinessProcessCatalog.KnowledgeItem> directKnowledge =
        catalog.activityDispositions().stream()
            .filter(
                disposition ->
                    Set.of("SUPPORT_ONLY", "STANDALONE", "UNCLASSIFIED")
                        .contains(disposition.disposition()))
            .flatMap(
                disposition ->
                    corpus
                        .directKnowledge(disposition.activityId(), disposition.disposition())
                        .stream())
            .toList();
    List<String> pending =
        java.util.stream.Stream.of(
                catalog.unresolvedQuestions().stream(),
                published.stream().flatMap(process -> process.pendingConnections().stream()),
                consolidation.pendingConfirmations().stream())
            .flatMap(Function.identity())
            .distinct()
            .toList();
    return new RepositoryBusinessProcessCatalog(
        areas,
        catalog.aliases(),
        published,
        relations,
        standalone,
        unclassified,
        directKnowledge,
        pending);
  }

  private static ConsolidationDecision preserveNonLosslessMerges(
      ConsolidationDecision consolidation,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {
    Map<String, RepositoryBusinessProcessCatalog.BusinessProcess> byId =
        processes.stream()
            .collect(
                Collectors.toMap(
                    RepositoryBusinessProcessCatalog.BusinessProcess::processId,
                    Function.identity()));
    List<ProcessDecision> decisions =
        consolidation.decisions().stream()
            .map(
                decision -> {
                  if (!"MERGE_INTO".equals(decision.disposition())) {
                    return decision;
                  }
                  RepositoryBusinessProcessCatalog.BusinessProcess target =
                      byId.get(decision.targetProcessId());
                  RepositoryBusinessProcessCatalog.BusinessProcess source =
                      byId.get(decision.processId());
                  if (isLosslessMerge(target, source)) {
                    return decision;
                  }
                  return new ProcessDecision(
                      decision.processId(),
                      "KEEP",
                      null,
                      decision.reason() + "；机械合并会改变阶段或过程含义，因此保留原完整过程。");
                })
            .toList();
    return new ConsolidationDecision(
        consolidation.areas(),
        decisions,
        consolidation.relations(),
        consolidation.pendingConfirmations());
  }

  private ProcessCoverage coverage(
      CatalogResult catalog,
      List<CandidateResult> candidates,
      ConsolidationDecision consolidation,
      RepositoryBusinessProcessCatalog finalCatalog,
      FrozenCorpus corpus) {
    List<ProcessCoverage.CandidateDisposition> candidateCoverage =
        candidates.stream()
            .map(
                candidate ->
                    new ProcessCoverage.CandidateDisposition(
                        candidate.candidate().candidateId(),
                        candidate.disposition(),
                        candidate.reason()))
            .sorted(Comparator.comparing(ProcessCoverage.CandidateDisposition::candidateId))
            .toList();
    List<ProcessCoverage.ReviewedProcessDisposition> processCoverage =
        consolidation.decisions().stream()
            .map(
                decision ->
                    new ProcessCoverage.ReviewedProcessDisposition(
                        decision.processId(),
                        switch (decision.disposition()) {
                          case "KEEP" -> "PUBLISHED";
                          case "MERGE_INTO" -> "MERGED_INTO";
                          case "REJECT" -> "REJECTED";
                          default -> throw failure("PROCESS_CONSOLIDATION_DECISION_INVALID");
                        },
                        decision.targetProcessId(),
                        decision.reason()))
            .sorted(Comparator.comparing(ProcessCoverage.ReviewedProcessDisposition::processId))
            .toList();
    boolean partial =
        catalog.activityDispositions().stream()
                .anyMatch(
                    value ->
                        Set.of("UNCLASSIFIED", "NOT_PROCESSED_CAPACITY")
                            .contains(value.disposition()))
            || candidateCoverage.stream()
                .anyMatch(
                    value ->
                        Set.of("INSUFFICIENT_MATERIAL", "NOT_PROCESSED_CAPACITY")
                            .contains(value.disposition()))
            || !corpus.unexplainedEntryIds().isEmpty();
    Set<String> coveredActivityIds =
        catalog.activityDispositions().stream()
            .map(ProcessCoverage.ActivityDisposition::activityId)
            .collect(Collectors.toSet());
    if (!coveredActivityIds.equals(corpus.activityIds())) {
      throw failure("PROCESS_ACTIVITY_DENOMINATOR_OPEN");
    }
    Set<String> publishedIds =
        finalCatalog.processes().stream()
            .map(RepositoryBusinessProcessCatalog.BusinessProcess::processId)
            .collect(Collectors.toSet());
    Set<String> expectedPublished =
        processCoverage.stream()
            .filter(value -> "PUBLISHED".equals(value.disposition()))
            .map(ProcessCoverage.ReviewedProcessDisposition::processId)
            .collect(Collectors.toSet());
    if (!publishedIds.equals(expectedPublished)) {
      throw failure("PROCESS_PUBLICATION_PROCESS_DENOMINATOR_OPEN");
    }
    return new ProcessCoverage(
        catalog.activityDispositions(),
        candidateCoverage,
        processCoverage,
        "CLOSED",
        partial ? "PARTIAL" : "COMPLETE");
  }

  private ObjectNode catalogInput(
      List<ActivityIndexCard> cards, List<ObjectNode> reviewedShardCatalogs) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.put("task", reviewedShardCatalogs.isEmpty() ? "DISCOVER_CATALOG" : "MERGE_CATALOG");
    ArrayNode cardValues = input.putArray("activityIndexCards");
    cards.forEach(card -> cardValues.add(card.toJson()));
    ArrayNode shards = input.putArray("reviewedShardCatalogs");
    reviewedShardCatalogs.forEach(shards::add);
    input.put("instruction", "只发现材料中存在的业务领域和候选关系，不使用预设行业词，不在本轮编写详细过程。");
    return input;
  }

  private static ObjectNode compactCatalogMergeInput(
      List<ActivityIndexCard> cards, CatalogActivityReferences references) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.put("task", "MERGE_CATALOG");
    ArrayNode rows = input.putArray("activityIndexCards");
    for (ActivityIndexCard card : cards) {
      ObjectNode row = rows.addObject().put("activityId", references.localId(card.activityId()))
          .put("name", card.name()).put("businessPurpose", card.businessPurpose());
      if (card.sourceGroup() != null) {
        row.set("sourceGroup", card.sourceGroup().toGroupPositionJson());
      }
    }
    input.putArray("reviewedShardCatalogs");
    input.put("instruction", "用活动索引和已审分片目录统一业务领域、候选关系和活动处置；"
        + "使用索引中的原有编号，允许候选跨分片，不在本轮编写详细过程。");
    return input;
  }

  private static ObjectNode activityDirectory(
      List<ActivityIndexCard> cards, CatalogActivityReferences references, boolean globalAssessment) {
    ObjectNode directory = JsonNodeFactory.instance.objectNode();
    ArrayNode columns = directory.putArray("columns");
    columns.add("activityId").add("name").add("businessPurpose");
    if (globalAssessment) columns.add("businessObjects").add("terms");
    columns.add("packetKey").add("groupPosition").add("groupSize");
    ArrayNode rows = directory.putArray("rows");
    for (ActivityIndexCard card : cards) {
      ArrayNode row = rows.addArray().add(references.localId(card.activityId()))
          .add(card.name()).add(card.businessPurpose());
      if (globalAssessment) {
        strings(row.addArray(), card.businessObjects());
        strings(row.addArray(), card.terms());
      }
      ActivitySourceGroup group = card.sourceGroup();
      row.add(group.packetKey()).add(group.groupPosition()).add(group.groupSize());
    }
    return directory;
  }

  private static List<SourceReference> packetSources(
      FrozenCorpus corpus, List<ReadingPacket> packets) {
    Map<String, SourceReference> sources = new LinkedHashMap<>();
    corpus.sourceReferences().forEach(source -> sources.put(source.ref(), source));
    for (ReadingPacket packet : packets) {
      for (SourceReference source : packet.sources()) {
        SourceReference previous = sources.putIfAbsent(source.ref(), source);
        if (previous != null && !previous.equals(source)) {
          throw failure("PROCESS_READING_SOURCE_REFERENCE_COLLISION");
        }
      }
    }
    return sources.values().stream()
        .sorted(Comparator.comparing(SourceReference::ref, UTF8_ORDER))
        .toList();
  }

  private SourceNormalization normalizeSources(FrozenCorpus corpus, List<ReadingPacket> packets) {
    Set<String> corpusReferences =
        corpus.sourceReferences().stream()
            .map(SourceReference::ref)
            .collect(Collectors.toUnmodifiableSet());
    Map<SourceIdentity, SourceReference> newlyReadSources = new LinkedHashMap<>();
    for (ReadingPacket packet : packets) {
      for (SourceReference source : packet.sources()) {
        if (!corpusReferences.contains(source.ref())) {
          SourceIdentity identity = SourceIdentity.from(source);
          SourceReference previous = newlyReadSources.putIfAbsent(identity, source);
          if (previous != null && !sameSourceIdentity(previous, source)) {
            throw failure("PROCESS_READING_SOURCE_IDENTITY_INVALID");
          }
        }
      }
    }
    List<SourceIdentity> identities = new ArrayList<>(newlyReadSources.keySet());
    identities.sort(SOURCE_IDENTITY_ORDER);
    Map<SourceIdentity, String> finalRefs = new LinkedHashMap<>();
    int next = 1;
    for (SourceIdentity identity : identities) {
      String reference = "S" + next;
      while (corpusReferences.contains(reference)) {
        reference = "S" + ++next;
      }
      finalRefs.put(identity, reference);
      next++;
    }
    Map<Integer, ReadingPacket> finalPackets = new LinkedHashMap<>();
    Map<Integer, List<SourceReferenceMapping>> mappings = new LinkedHashMap<>();
    for (ReadingPacket packet : packets) {
      List<SourceReferenceMapping> mapping = new ArrayList<>();
      List<SourceReference> sources = new ArrayList<>();
      for (SourceReference source : packet.sources()) {
        String finalRef =
            corpusReferences.contains(source.ref())
                ? source.ref()
                : finalRefs.get(SourceIdentity.from(source));
        if (finalRef == null) {
          throw failure("PROCESS_READING_SOURCE_REFERENCE_MAPPING_INVALID");
        }
        mapping.add(new SourceReferenceMapping(source.ref(), finalRef, source));
        sources.add(
            new SourceReference(
                finalRef, source.file(), source.startLine(), source.endLine(), source.snippet()));
      }
      mapping.sort(Comparator.comparing(SourceReferenceMapping::localRef, UTF8_ORDER));
      sources.sort(Comparator.comparing(SourceReference::ref, UTF8_ORDER));
      if (finalPackets.put(
                  packet.ordinal(),
                  new ReadingPacket(
                      packet.ordinal(),
                      packet.candidate(),
                      packet.activityIds(),
                      List.copyOf(sources),
                      packet.limitations(),
                      packet.changedDispositions(),
                      packet.unresolvedQuestions(),
                      packet.investigationContext(),
                      remapSourceReferences(packet.readingSelections(), mapping)))
              != null
          || mappings.put(packet.ordinal(), List.copyOf(mapping)) != null) {
        throw failure("PROCESS_READING_PACKET_ORDINAL_DUPLICATE");
      }
    }
    return new SourceNormalization(Map.copyOf(finalPackets), Map.copyOf(mappings));
  }

  private static boolean sameSourceIdentity(SourceReference left, SourceReference right) {
    return SourceIdentity.from(left).equals(SourceIdentity.from(right));
  }

  private ObjectNode remapSourceReferences(
      ObjectNode response, List<SourceReferenceMapping> sourceReferenceMapping) {
    Map<String, String> mappings = new LinkedHashMap<>();
    for (SourceReferenceMapping mapping : sourceReferenceMapping) {
      if (mappings.put(mapping.localRef(), mapping.finalRef()) != null) {
        throw failure("PROCESS_READING_SOURCE_REFERENCE_MAPPING_INVALID");
      }
    }
    ObjectNode remapped = response.deepCopy();
    remapSourceReferences(remapped, mappings);
    return remapped;
  }

  private static void remapSourceReferences(JsonNode value, Map<String, String> mappings) {
    if (value instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        remapSourceReferences(array.get(index), mappings);
      }
      return;
    }
    if (!(value instanceof ObjectNode object)) {
      return;
    }
    java.util.Iterator<Map.Entry<String, JsonNode>> fields = object.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> entry = fields.next();
      if ("sourceRefs".equals(entry.getKey()) && entry.getValue() instanceof ArrayNode refs) {
        for (int index = 0; index < refs.size(); index++) {
          JsonNode localRef = refs.get(index);
          if (localRef.isTextual()) {
            String finalRef = mappings.get(localRef.textValue());
            if (finalRef == null) {
              throw failure("PROCESS_SOURCE_REFERENCE_INVALID");
            }
            refs.set(index, JsonNodeFactory.instance.textNode(finalRef));
          }
        }
      } else {
        remapSourceReferences(entry.getValue(), mappings);
      }
    }
  }

  private ObjectNode processInput(ReadingPacket packet, FrozenCorpus corpus) {
    ObjectNode input = packetInput(packet, corpus);
    input.put("instruction", "只根据完整阅读包重建过程；保留具体条件、状态值、拒绝路径、结果与未解决问题，不再请求源码。");
    return input;
  }

  private ObjectNode packetInput(ReadingPacket packet, FrozenCorpus corpus) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.set("candidate", packet.candidate().toJson());
    input.set("investigationContext", packet.investigationContext().deepCopy());
    input.set("readingSelections", packet.readingSelections().deepCopy());
    ObjectNode readingPacket = input.putObject("readingPacket");
    readingPacket.put("schemaVersion", "process-reading-packet-v1");
    readingPacket.set("candidate", packet.candidate().toJson());
    ArrayNode reviewedActivities = readingPacket.putArray("reviewedActivities");
    packet.activityIds().stream()
        .sorted(UTF8_ORDER)
        .map(corpus::activityJson)
        .forEach(reviewedActivities::add);
    ArrayNode statementDirectory = readingPacket.putArray("statementDirectory");
    packet.activityIds().stream()
        .flatMap(activityId -> corpus.statementHandles(activityId).stream())
        .distinct()
        .sorted(UTF8_ORDER)
        .forEach(statementDirectory::add);
    ArrayNode excerpts = readingPacket.putArray("sourceExcerpts");
    packet.sources().forEach(source -> sourceJson(excerpts.addObject(), source));
    strings(readingPacket.putArray("readingLimitations"), packet.limitations());
    strings(readingPacket.putArray("unresolvedQuestions"), packet.unresolvedQuestions());
    return input;
  }

  private ObjectNode consolidationInput(
      CatalogResult catalog, List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    ArrayNode processValues = input.putArray("processes");
    processes.stream()
        .sorted(Comparator.comparing(RepositoryBusinessProcessCatalog.BusinessProcess::processId))
        .map(this::consolidationProcessJson)
        .forEach(processValues::add);
    ArrayNode areas = input.putArray("businessAreas");
    for (AreaSeed seed : catalog.areas()) {
      ObjectNode area = areas.addObject();
      area.put("areaId", "business-area:" + sha256(seed.name() + "\n" + seed.purpose()));
      area.put("name", seed.name());
      area.put("purpose", seed.purpose());
      ArrayNode processIds = area.putArray("processIds");
      processes.stream()
          .filter(
              process ->
                  process.activityUses().stream()
                      .anyMatch(use -> seed.activityIds().contains(use.activityId())))
          .map(RepositoryBusinessProcessCatalog.BusinessProcess::processId)
          .sorted(UTF8_ORDER)
          .forEach(processIds::add);
    }
    input.put("instruction", "只裁决重复、父子、相关、替代和拒绝关系；不得重写或压缩已审阶段、规则和来源。");
    return input;
  }

  private ObjectNode consolidationProcessJson(
      RepositoryBusinessProcessCatalog.BusinessProcess process) {
    ObjectNode value = processJson(process);
    removeEvidenceFields(value.path("activityUses"));
    removeEvidenceFields(value.path("stages"));
    removeEvidenceFields(value.path("businessRules"));
    removeEvidenceFields(value.path("knowledgeItems"));
    return value;
  }

  private static ObjectNode completeConsolidationDecisions(
      ObjectNode review, List<RepositoryBusinessProcessCatalog.BusinessProcess> reviewedProcesses) {
    ObjectNode completed = review.deepCopy();
    ArrayNode decisions = (ArrayNode) completed.path("processDecisions");
    Set<String> decided = new HashSet<>();
    decisions.forEach(item -> decided.add(item.path("processId").asText()));
    reviewedProcesses.stream()
        .map(RepositoryBusinessProcessCatalog.BusinessProcess::processId)
        .filter(processId -> !decided.contains(processId))
        .sorted(UTF8_ORDER)
        .forEach(
            processId -> {
              ObjectNode decision = decisions.addObject();
              decision.put("processId", processId);
              decision.put("disposition", "KEEP");
              decision.putNull("targetProcessId");
              decision.put("reason", "归并审阅未返回该过程的处置；保留原完整已审过程。");
            });
    return completed;
  }

  private static void removeEvidenceFields(JsonNode values) {
    for (JsonNode item : values) {
      if (item instanceof ObjectNode object) {
        object.remove(List.of("statementRefs", "sourceRefs"));
      }
    }
  }

  private ObjectNode processJson(RepositoryBusinessProcessCatalog.BusinessProcess process) {
    return (ObjectNode) new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(process);
  }

  private ObjectNode catalogSchema(List<ActivityIndexCard> cards) {
    return catalogSchemaForReferences(cardIds(cards));
  }

  private ObjectNode catalogSchemaForReferences(List<String> activityIds) {
    ObjectNode root = objectSchema();
    ObjectNode properties = root.putObject("properties");
    properties.set("businessAreas", arraySchema(areaSchema(activityIds)));
    properties.set("aliases", arraySchema(aliasSchema()));
    properties.set("candidateProcesses", arraySchema(candidateSchema(activityIds)));
    properties.set("activityDispositions", arraySchema(activityDispositionSchema(activityIds)));
    properties.set("unresolvedQuestions", stringsSchema());
    required(
        root,
        "businessAreas",
        "aliases",
        "candidateProcesses",
        "activityDispositions",
        "unresolvedQuestions");
    return root;
  }

  private ObjectNode mergedCatalogSchema(List<String> activityIds) {
    ObjectNode schema = catalogSchemaForReferences(activityIds);
    ObjectNode dispositions = (ObjectNode) schema.path("properties").path("activityDispositions");
    dispositions.put("minItems", activityIds.size());
    dispositions.put("maxItems", activityIds.size());
    return schema;
  }

  private ObjectNode processSchema(ReadingPacket packet, ProcessLocalReferenceMap localReferences) {
    Set<String> statementRefs = Set.copyOf(localReferences.statementRefs().values());
    Set<String> sourceRefs = localReferences.allowedSourceRefs();
    ObjectNode root = objectSchema();
    ObjectNode definitions = root.putObject("$defs");
    definitions.set(
        "statementRef", statementRefs.isEmpty() ? textSchema() : enumSchema(statementRefs));
    definitions.set("sourceRef", sourceRefs.isEmpty() ? textSchema() : enumSchema(sourceRefs));
    ObjectNode properties = root.putObject("properties");
    properties.set(
        "disposition",
        enumSchema(
            CANDIDATE_DISPOSITIONS.stream()
                .filter(value -> !"NOT_PROCESSED_CAPACITY".equals(value))
                .sorted()
                .toList()));
    properties.set("reason", textSchema());
    properties.set(
        "processes",
        arraySchema(
            detailedProcessSchema(
                packet.candidate(),
                packet.candidate().uses().stream()
                    .map(CandidateUse::activityId)
                    .map(localReferences.activityRefs()::get)
                    .toList(),
                statementRefs,
                sourceRefs)));
    required(root, "disposition", "reason", "processes");
    return root;
  }

  private ObjectNode consolidationSchema(
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {
    Set<String> ids =
        processes.stream()
            .map(RepositoryBusinessProcessCatalog.BusinessProcess::processId)
            .collect(Collectors.toSet());
    ObjectNode root = objectSchema();
    ObjectNode properties = root.putObject("properties");
    properties.set("businessAreas", arraySchema(consolidatedAreaSchema(ids)));
    properties.set("processDecisions", arraySchema(processDecisionSchema(ids)));
    List<String> sourceRefs =
        processes.stream()
            .flatMap(process -> process.sourceRefs().stream())
            .distinct()
            .sorted(UTF8_ORDER)
            .toList();
    properties.set("processRelations", arraySchema(processRelationSchema(ids, sourceRefs)));
    properties.set("pendingConfirmations", stringsSchema());
    required(root, "businessAreas", "processDecisions", "processRelations", "pendingConfirmations");
    return root;
  }

  private ObjectNode areaSchema(List<String> activityIds) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("areaLocalId", textSchema());
    properties.set("name", textSchema());
    properties.set("purpose", textSchema());
    properties.set("activityIds", enumArraySchema(activityIds));
    required(schema, "areaLocalId", "name", "purpose", "activityIds");
    return schema;
  }

  private ObjectNode aliasSchema() {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("canonicalName", textSchema());
    properties.set("aliases", stringsSchema());
    required(schema, "canonicalName", "aliases");
    return schema;
  }

  private ObjectNode candidateSchema(List<String> activityIds) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("candidateLocalId", textSchema());
    properties.set("name", textSchema());
    properties.set("purpose", textSchema());
    ObjectNode use = objectSchema();
    ObjectNode useProperties = use.putObject("properties");
    useProperties.set("activityId", enumSchema(activityIds));
    useProperties.set("role", enumSchema(CANDIDATE_ROLES.stream().sorted().toList()));
    useProperties.set("variant", textSchema());
    required(use, "activityId", "role", "variant");
    properties.set("activityUses", arraySchema(use));
    required(schema, "candidateLocalId", "name", "purpose", "activityUses");
    return schema;
  }

  private ObjectNode activityDispositionSchema(List<String> activityIds) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("activityId", enumSchema(activityIds));
    properties.set("disposition", enumSchema(ACTIVITY_DISPOSITIONS.stream().sorted().toList()));
    properties.set("reason", textSchema());
    required(schema, "activityId", "disposition", "reason");
    return schema;
  }

  private ObjectNode detailedProcessSchema(
      Candidate candidate,
      List<String> memberActivityIds,
      Set<String> statementRefs,
      Set<String> sourceRefs) {
    ObjectNode process = objectSchema();
    ObjectNode properties = process.putObject("properties");
    properties.set("processLocalId", textSchema());
    properties.set("name", textSchema());
    properties.set("purpose", textSchema());
    properties.set("scope", textSchema());
    properties.set("participants", stringsSchema());
    properties.set("businessObjects", stringsSchema());
    properties.set(
        "activityUses",
        arraySchema(activityUseSchema(memberActivityIds, statementRefs, sourceRefs)));
    properties.set("stages", arraySchema(stageSchema(statementRefs, sourceRefs)));
    properties.set("branches", stringsSchema());
    properties.set("businessRules", arraySchema(ruleSchema(statementRefs, sourceRefs)));
    properties.set("endResults", stringsSchema());
    properties.set("supportActivityUseLocalIds", stringsSchema());
    properties.set("knowledgeItems", arraySchema(knowledgeSchema(statementRefs, sourceRefs)));
    properties.set("pendingConnections", stringsSchema());
    required(
        process,
        "processLocalId",
        "name",
        "purpose",
        "scope",
        "participants",
        "businessObjects",
        "activityUses",
        "stages",
        "branches",
        "businessRules",
        "endResults",
        "supportActivityUseLocalIds",
        "knowledgeItems",
        "pendingConnections");
    return process;
  }

  private ObjectNode activityUseSchema(
      List<String> memberActivityIds, Set<String> statementRefs, Set<String> sourceRefs) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("useLocalId", textSchema());
    properties.set("activityId", enumSchema(memberActivityIds));
    properties.set("role", enumSchema(CANDIDATE_ROLES.stream().sorted().toList()));
    properties.set("variant", textSchema());
    properties.set("statementRefs", enumArrayReferenceSchema("statementRef", statementRefs));
    properties.set("sourceRefs", enumArrayReferenceSchema("sourceRef", sourceRefs));
    required(schema, "useLocalId", "activityId", "role", "variant", "statementRefs", "sourceRefs");
    return schema;
  }

  private ObjectNode stageSchema(Set<String> statementRefs, Set<String> sourceRefs) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("order", integerSchema());
    properties.set("name", textSchema());
    properties.set("narrative", textSchema());
    properties.set("activityUseLocalIds", stringsSchema());
    properties.set("entryConditions", stringsSchema());
    properties.set("actions", stringsSchema());
    properties.set("stateChanges", stringsSchema());
    properties.set("rejectionConditions", stringsSchema());
    properties.set("outcomes", stringsSchema());
    properties.set("transitions", stringsSchema());
    properties.set("certainty", enumSchema(CERTAINTIES.stream().sorted().toList()));
    properties.set("statementRefs", enumArrayReferenceSchema("statementRef", statementRefs));
    properties.set("sourceRefs", enumArrayReferenceSchema("sourceRef", sourceRefs));
    required(
        schema,
        "order",
        "name",
        "narrative",
        "activityUseLocalIds",
        "entryConditions",
        "actions",
        "stateChanges",
        "rejectionConditions",
        "outcomes",
        "transitions",
        "certainty",
        "statementRefs",
        "sourceRefs");
    return schema;
  }

  private ObjectNode ruleSchema(Set<String> statementRefs, Set<String> sourceRefs) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("subject", textSchema());
    properties.set("when", textSchema());
    properties.set("actionOrDecision", textSchema());
    properties.set("otherwise", nullableTextSchema());
    properties.set("result", textSchema());
    properties.set("certainty", enumSchema(CERTAINTIES.stream().sorted().toList()));
    ObjectNode activityUseLocalIds = stringsSchema();
    activityUseLocalIds.put("minItems", 1);
    properties.set("activityUseLocalIds", activityUseLocalIds);
    properties.set("statementRefs", enumArrayReferenceSchema("statementRef", statementRefs));
    properties.set("sourceRefs", enumArrayReferenceSchema("sourceRef", sourceRefs));
    required(
        schema,
        "subject",
        "when",
        "actionOrDecision",
        "otherwise",
        "result",
        "certainty",
        "activityUseLocalIds",
        "statementRefs",
        "sourceRefs");
    return schema;
  }

  private ObjectNode knowledgeSchema(Set<String> statementRefs, Set<String> sourceRefs) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set(
        "kind",
        enumSchema(
            List.of(
                "OBJECT",
                "FIELD_OR_DIMENSION",
                "OBJECT_RELATION",
                "FORMULA_OR_METRIC",
                "QUESTION")));
    properties.set("text", textSchema());
    properties.set("certainty", enumSchema(CERTAINTIES.stream().sorted().toList()));
    properties.set("statementRefs", enumArrayReferenceSchema("statementRef", statementRefs));
    properties.set("sourceRefs", enumArrayReferenceSchema("sourceRef", sourceRefs));
    required(schema, "kind", "text", "certainty", "statementRefs", "sourceRefs");
    return schema;
  }

  private ObjectNode consolidatedAreaSchema(Set<String> processIds) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("areaId", textSchema());
    properties.set("name", textSchema());
    properties.set("purpose", textSchema());
    properties.set("processIds", enumArraySchema(processIds));
    required(schema, "areaId", "name", "purpose", "processIds");
    return schema;
  }

  private ObjectNode processDecisionSchema(Set<String> processIds) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("processId", enumSchema(processIds));
    properties.set("disposition", enumSchema(List.of("KEEP", "MERGE_INTO", "REJECT")));
    ObjectNode target = JsonNodeFactory.instance.objectNode();
    ArrayNode targetVariants = target.putArray("anyOf");
    targetVariants.add(enumSchema(processIds));
    targetVariants.addObject().put("type", "null");
    properties.set("targetProcessId", target);
    properties.set("reason", textSchema());
    required(schema, "processId", "disposition", "targetProcessId", "reason");
    return schema;
  }

  private ObjectNode processRelationSchema(Set<String> processIds, List<String> sourceRefs) {
    ObjectNode schema = objectSchema();
    ObjectNode properties = schema.putObject("properties");
    properties.set("fromProcessId", enumSchema(processIds));
    properties.set("toProcessId", enumSchema(processIds));
    properties.set("relationType", enumSchema(List.of("PARENT_CHILD", "RELATED", "ALTERNATIVE")));
    properties.set("description", textSchema());
    properties.set("certainty", enumSchema(CERTAINTIES.stream().sorted().toList()));
    properties.set("sourceRefs", enumArraySchema(sourceRefs));
    required(
        schema,
        "fromProcessId",
        "toProcessId",
        "relationType",
        "description",
        "certainty",
        "sourceRefs");
    return schema;
  }

  private static ObjectNode objectSchema() {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    schema.put("type", "object");
    schema.put("additionalProperties", false);
    return schema;
  }

  private static ObjectNode textSchema() {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    schema.put("type", "string");
    schema.put("minLength", 1);
    return schema;
  }

  private static ObjectNode nullableTextSchema() {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    ArrayNode types = schema.putArray("type");
    types.add("string").add("null");
    return schema;
  }

  private static ObjectNode integerSchema() {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    schema.put("type", "integer");
    schema.put("minimum", 1);
    return schema;
  }

  private static ObjectNode stringsSchema() {
    return arraySchema(textSchema());
  }

  private static ObjectNode arraySchema(ObjectNode item) {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    schema.put("type", "array");
    schema.set("items", item);
    return schema;
  }

  private static ObjectNode enumSchema(Iterable<String> values) {
    ObjectNode schema = textSchema();
    ArrayNode allowed = schema.putArray("enum");
    List<String> stableValues = new ArrayList<>();
    values.forEach(stableValues::add);
    stableValues.stream().distinct().sorted(UTF8_ORDER).forEach(allowed::add);
    return schema;
  }

  private static ObjectNode enumArraySchema(Iterable<String> values) {
    List<String> allowed = new ArrayList<>();
    values.forEach(allowed::add);
    ObjectNode schema = arraySchema(allowed.isEmpty() ? textSchema() : enumSchema(allowed));
    if (allowed.isEmpty()) {
      schema.put("maxItems", 0);
    }
    return schema;
  }

  private static ObjectNode enumArrayReferenceSchema(
      String definitionName, Iterable<String> values) {
    List<String> allowed = new ArrayList<>();
    values.forEach(allowed::add);
    ObjectNode schema = arraySchema(definitionReference(definitionName));
    if (allowed.isEmpty()) {
      schema.put("maxItems", 0);
    }
    return schema;
  }

  private static ObjectNode definitionReference(String definitionName) {
    ObjectNode schema = JsonNodeFactory.instance.objectNode();
    schema.put("$ref", "#/$defs/" + definitionName);
    return schema;
  }

  private static void required(ObjectNode schema, String... fields) {
    ArrayNode required = schema.putArray("required");
    for (String field : fields) {
      required.add(field);
    }
  }

  private static List<String> cardIds(List<ActivityIndexCard> cards) {
    return cards.stream().map(ActivityIndexCard::activityId).toList();
  }

  private static void requireInputCapacity(
      ObjectNode input, ProcessDiscoveryProfile profile, String code) {
    if (new CanonicalJsonCodec().encodeCanonical(input).size() > profile.maxModelInputBytes()) {
      throw failure(code);
    }
  }

  private static void requireConfirmedBasis(
      String certainty, List<String> statementRefs, List<String> sourceRefs) {
    if ("CONFIRMED".equals(certainty) && statementRefs.isEmpty() && sourceRefs.isEmpty()) {
      throw failure("CONFIRMED_PROCESS_CLAIM_REQUIRES_SOURCE");
    }
  }

  private static String certainty(ObjectNode value) {
    String certainty = text(value, "certainty");
    if (!CERTAINTIES.contains(certainty)) {
      throw failure("PROCESS_CERTAINTY_INVALID");
    }
    return certainty;
  }

  private static List<String> activityIds(CatalogResult catalog, String disposition) {
    return catalog.activityDispositions().stream()
        .filter(value -> disposition.equals(value.disposition()))
        .map(ProcessCoverage.ActivityDisposition::activityId)
        .sorted(UTF8_ORDER)
        .toList();
  }

  private static ObjectNode activityUseIdentity(
      String candidateId,
      String activityId,
      String role,
      String variant,
      List<String> statementRefs,
      List<String> sourceRefs) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("candidateId", candidateId);
    value.put("activityId", activityId);
    value.put("role", role);
    value.put("variant", variant);
    ArrayNode statements = value.putArray("statementRefs");
    statementRefs.stream().sorted(UTF8_ORDER).forEach(statements::add);
    ArrayNode sources = value.putArray("sourceRefs");
    sourceRefs.stream().sorted(UTF8_ORDER).forEach(sources::add);
    return value;
  }

  private static String candidateId(String name, String purpose, List<CandidateUse> uses) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("name", name);
    value.put("purpose", purpose);
    ArrayNode members = value.putArray("activityUses");
    uses.stream()
        .sorted(
            Comparator.comparing(CandidateUse::activityId)
                .thenComparing(CandidateUse::role)
                .thenComparing(CandidateUse::variant))
        .forEach(use -> members.add(use.toJson()));
    return "process-candidate:" + sha256(new CanonicalJsonCodec().encodeCanonical(value));
  }

  private static boolean isLosslessMerge(
      RepositoryBusinessProcessCatalog.BusinessProcess target,
      RepositoryBusinessProcessCatalog.BusinessProcess source) {
    Map<String, ActivityUseTuple> targetUses = activityUseTuples(target);
    Map<String, ActivityUseTuple> sourceUses = activityUseTuples(source);
    return normalizedStages(target, targetUses).equals(normalizedStages(source, sourceUses))
        && processIdentity(target).equals(processIdentity(source));
  }

  private static ProcessIdentity processIdentity(
      RepositoryBusinessProcessCatalog.BusinessProcess process) {
    return new ProcessIdentity(process.name(), process.purpose(), process.scope());
  }

  private static RepositoryBusinessProcessCatalog.BusinessProcess merge(
      RepositoryBusinessProcessCatalog.BusinessProcess primary,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> duplicates) {
    RepositoryBusinessProcessCatalog.BusinessProcess merged = primary;
    for (RepositoryBusinessProcessCatalog.BusinessProcess duplicate : duplicates) {
      merged = merge(merged, duplicate);
    }
    return merged;
  }

  private static RepositoryBusinessProcessCatalog.BusinessProcess merge(
      RepositoryBusinessProcessCatalog.BusinessProcess target,
      RepositoryBusinessProcessCatalog.BusinessProcess source) {
    ActivityUseMerge uses = mergeActivityUses(target.activityUses(), source.activityUses());
    return new RepositoryBusinessProcessCatalog.BusinessProcess(
        target.processId(),
        target.name(),
        target.purpose(),
        target.scope(),
        unionStrings(target.participants(), source.participants()),
        unionStrings(target.businessObjects(), source.businessObjects()),
        uses.activityUses(),
        target.stages(),
        unionStrings(target.branches(), source.branches()),
        mergeRules(target.businessRules(), source.businessRules(), uses.sourceActivityUseIdMap()),
        unionStrings(target.endResults(), source.endResults()),
        unionStrings(
            target.supportActivityUseIds(),
            remappedUseIds(source.supportActivityUseIds(), uses.sourceActivityUseIdMap())),
        mergeKnowledgeItems(target.processId(), target.knowledgeItems(), source.knowledgeItems()),
        unionStrings(target.pendingConnections(), source.pendingConnections()),
        unionStrings(target.sourceRefs(), source.sourceRefs()));
  }

  private static ActivityUseMerge mergeActivityUses(
      List<RepositoryBusinessProcessCatalog.ActivityUse> target,
      List<RepositoryBusinessProcessCatalog.ActivityUse> source) {
    List<RepositoryBusinessProcessCatalog.ActivityUse> merged = new ArrayList<>(target);
    Map<ActivityUseTuple, Integer> targetIndexes = new LinkedHashMap<>();
    for (int index = 0; index < merged.size(); index++) {
      targetIndexes.putIfAbsent(activityUseTuple(merged.get(index)), index);
    }
    Map<String, String> sourceUseIds = new LinkedHashMap<>();
    for (RepositoryBusinessProcessCatalog.ActivityUse sourceUse : source) {
      ActivityUseTuple tuple = activityUseTuple(sourceUse);
      Integer targetIndex = targetIndexes.get(tuple);
      if (targetIndex == null) {
        targetIndexes.put(tuple, merged.size());
        merged.add(sourceUse);
        sourceUseIds.put(sourceUse.activityUseId(), sourceUse.activityUseId());
        continue;
      }
      RepositoryBusinessProcessCatalog.ActivityUse targetUse = merged.get(targetIndex);
      merged.set(
          targetIndex,
          new RepositoryBusinessProcessCatalog.ActivityUse(
              targetUse.activityUseId(),
              targetUse.activityId(),
              targetUse.role(),
              targetUse.variant(),
              unionStrings(targetUse.statementRefs(), sourceUse.statementRefs()),
              unionStrings(targetUse.sourceRefs(), sourceUse.sourceRefs())));
      sourceUseIds.put(sourceUse.activityUseId(), targetUse.activityUseId());
    }
    return new ActivityUseMerge(List.copyOf(merged), Map.copyOf(sourceUseIds));
  }

  private static List<RepositoryBusinessProcessCatalog.BusinessRule> mergeRules(
      List<RepositoryBusinessProcessCatalog.BusinessRule> target,
      List<RepositoryBusinessProcessCatalog.BusinessRule> source,
      Map<String, String> sourceUseIds) {
    List<RepositoryBusinessProcessCatalog.BusinessRule> merged = new ArrayList<>(target);
    for (RepositoryBusinessProcessCatalog.BusinessRule sourceRule : source) {
      RepositoryBusinessProcessCatalog.BusinessRule remapped =
          new RepositoryBusinessProcessCatalog.BusinessRule(
              sourceRule.subject(),
              sourceRule.when(),
              sourceRule.actionOrDecision(),
              sourceRule.otherwise(),
              sourceRule.result(),
              sourceRule.certainty(),
              remappedUseIds(sourceRule.activityUseIds(), sourceUseIds),
              sourceRule.statementRefs(),
              sourceRule.sourceRefs());
      if (!merged.contains(remapped)) {
        merged.add(remapped);
      }
    }
    return List.copyOf(merged);
  }

  private static List<RepositoryBusinessProcessCatalog.KnowledgeItem> mergeKnowledgeItems(
      String targetProcessId,
      List<RepositoryBusinessProcessCatalog.KnowledgeItem> target,
      List<RepositoryBusinessProcessCatalog.KnowledgeItem> source) {
    List<RepositoryBusinessProcessCatalog.KnowledgeItem> merged = new ArrayList<>(target);
    for (RepositoryBusinessProcessCatalog.KnowledgeItem sourceItem : source) {
      RepositoryBusinessProcessCatalog.KnowledgeItem remapped =
          new RepositoryBusinessProcessCatalog.KnowledgeItem(
              sourceItem.kind(),
              sourceItem.text(),
              targetProcessId,
              sourceItem.certainty(),
              sourceItem.statementRefs(),
              sourceItem.sourceRefs());
      if (!merged.contains(remapped)) {
        merged.add(remapped);
      }
    }
    return List.copyOf(merged);
  }

  private static List<String> remappedUseIds(
      List<String> sourceUseIds, Map<String, String> sourceUseIdMap) {
    return sourceUseIds.stream()
        .map(
            sourceUseId -> {
              String targetUseId = sourceUseIdMap.get(sourceUseId);
              if (targetUseId == null) {
                throw failure("PROCESS_CONSOLIDATION_MERGE_NOT_LOSSLESS");
              }
              return targetUseId;
            })
        .toList();
  }

  private static List<String> unionStrings(List<String> target, List<String> source) {
    LinkedHashSet<String> merged = new LinkedHashSet<>(target);
    merged.addAll(source);
    return List.copyOf(merged);
  }

  private static ActivityUseTuple activityUseTuple(
      RepositoryBusinessProcessCatalog.ActivityUse activityUse) {
    return new ActivityUseTuple(
        activityUse.activityId(), activityUse.variant(), activityUse.role());
  }

  private static Map<String, ActivityUseTuple> activityUseTuples(
      RepositoryBusinessProcessCatalog.BusinessProcess process) {
    Map<String, ActivityUseTuple> tuples = new LinkedHashMap<>();
    for (RepositoryBusinessProcessCatalog.ActivityUse use : process.activityUses()) {
      tuples.put(
          use.activityUseId(), new ActivityUseTuple(use.activityId(), use.variant(), use.role()));
    }
    return Map.copyOf(tuples);
  }

  private static List<NormalizedStage> normalizedStages(
      RepositoryBusinessProcessCatalog.BusinessProcess process,
      Map<String, ActivityUseTuple> activityUses) {
    return process.stages().stream()
        .map(
            stage ->
                new NormalizedStage(
                    stage.order(),
                    stage.name(),
                    stage.narrative(),
                    normalizedUseIds(stage.activityUseIds(), activityUses),
                    stage.entryConditions(),
                    stage.actions(),
                    stage.stateChanges(),
                    stage.rejectionConditions(),
                    stage.outcomes(),
                    stage.transitions(),
                    stage.certainty(),
                    stage.statementRefs(),
                    stage.sourceRefs()))
        .toList();
  }

  private static List<ActivityUseTuple> normalizedUseIds(
      List<String> activityUseIds, Map<String, ActivityUseTuple> activityUses) {
    return activityUseIds.stream()
        .map(
            activityUseId -> {
              ActivityUseTuple activityUse = activityUses.get(activityUseId);
              if (activityUse == null) {
                throw failure("PROCESS_CONSOLIDATION_MERGE_NOT_LOSSLESS");
              }
              return activityUse;
            })
        .toList();
  }

  private static ArrayNode array(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!(node instanceof ArrayNode array)) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return array;
  }

  private static ObjectNode object(JsonNode value) {
    if (!(value instanceof ObjectNode object)) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return object;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.textValue().isBlank()) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return node.textValue();
  }

  private static String nullableText(JsonNode value) {
    if (value.isNull()) {
      return null;
    }
    if (!value.isTextual()) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return value.textValue();
  }

  private static String optionalNullableText(JsonNode value) {
    if (value == null || value.isMissingNode() || value.isNull()) {
      return null;
    }
    if (!value.isTextual() || value.textValue().isBlank()) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return value.textValue();
  }

  private static String optionalText(JsonNode value, String fallback) {
    if (value == null || value.isMissingNode() || value.isNull()) {
      return fallback;
    }
    if (!value.isTextual() || value.textValue().isBlank()) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return value.textValue();
  }

  private static int positiveInt(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.canConvertToInt() || node.intValue() < 1) {
      throw failure("PROCESS_MODEL_RESPONSE_INVALID");
    }
    return node.intValue();
  }

  private static List<String> strings(ObjectNode value, String field) {
    return strings(array(value, field));
  }

  private static List<String> strings(ArrayNode array) {
    List<String> result = new ArrayList<>();
    for (JsonNode item : array) {
      if (!item.isTextual() || item.textValue().isBlank()) {
        throw failure("PROCESS_MODEL_RESPONSE_INVALID");
      }
      result.add(item.textValue());
    }
    return List.copyOf(result);
  }

  private static void requireSubset(List<String> values, Set<String> allowed, String code) {
    if (values.stream().distinct().count() != values.size()
        || values.stream().anyMatch(value -> !allowed.contains(value))) {
      throw failure(code);
    }
  }

  private static String idSuffix(String id) {
    int separator = id.indexOf(':');
    return separator < 0 ? id : id.substring(separator + 1);
  }

  private static String sha256(String value) {
    return sha256(ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8)));
  }

  private static String sha256(ImmutableBytes bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.copyToByteArray()));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static IllegalArgumentException failure(String code) {
    return new IllegalArgumentException(code);
  }

  private record ModelCall(ObjectNode value, ModelRuntimeIdentityV1 runtimeIdentity) {}

  private record ReviewedPair(ModelCall draft, ModelCall review) {}

  private record ReviewedProcess(ModelCall draft, ModelCall writing, ModelCall review) {}

  private record IndexedJson(int ordinal, ObjectNode value) {}

  private record CatalogInput(FrozenCorpus corpus, FrozenProcessSourceCorpus sourceText,
      List<ActivityIndexCard> cards, ReadingNavigation navigation) {}

  private record CatalogCapacityPlan(
      List<List<ActivityIndexCard>> shards,
      List<Integer> shardOutputBytes,
      CatalogActivityReferences references,
      int mergeOutputBytes,
      ObjectNode mergeBase,
      ObjectNode selectionBase,
      ObjectNode selectionSchema,
      long maximumMergeInputBytes,
      long maximumSelectionInputBytes) {}

  private record CatalogShardCapacity(int minimumOutput, int maximumOutput, int maxIdExpansion) {
    long normalizedOutput(int bytes) {
      // Every replaced reference occupied at least three bytes as a JSON string.
      return bytes + (long) (bytes / 3) * maxIdExpansion;
    }
  }

  /** A shared outbound directory for one frozen Step05 corpus, without source content. */
  private record ReadingNavigation(
      CatalogActivityReferences references, ObjectNode checkActivities, ObjectNode files,
      Set<String> fileKeys, ObjectNode sourceLocators) {
    static ReadingNavigation create(List<ActivityIndexCard> cards, FrozenCorpus corpus,
        FrozenProcessSourceCorpus sourceText) {
      CatalogActivityReferences refs = CatalogActivityReferences.from(cards);
      ObjectNode files = JsonNodeFactory.instance.objectNode();
      ArrayNode columns = files.putArray("columns");
      columns.add("fileKey").add("directoryIndex").add("fileName").add("lineCount").add("sizeBytes");
      List<FrozenProcessSourceCorpus.SourceFile> sourceFiles = sourceText.files();
      List<String> media = sourceFiles.stream().map(FrozenProcessSourceCorpus.SourceFile::mediaType)
          .distinct().toList();
      boolean shareMediaType = media.size() == 1;
      if (shareMediaType) files.put("mediaType", media.get(0));
      else columns.add("mediaType");
      Map<String, Integer> directoryIndices = new LinkedHashMap<>();
      ArrayNode directories = files.putArray("directories");
      ArrayNode rows = files.putArray("rows");
      Map<String, String> keysByPath = new HashMap<>();
      for (FrozenProcessSourceCorpus.SourceFile file : sourceFiles) {
        int separator = file.path().lastIndexOf('/');
        String directory = separator < 0 ? "" : file.path().substring(0, separator);
        int index = directoryIndices.computeIfAbsent(directory, path -> {
          directories.add(path);
          return directories.size() - 1;
        });
        ArrayNode row = rows.addArray().add(file.fileKey()).add(index).add(file.path().substring(separator + 1))
            .add(file.lineCount()).add(file.sizeBytes());
        if (!shareMediaType) row.add(file.mediaType());
        // FrozenProcessSourceCorpus assigns F by this same authenticated file order.
        if (!("F" + rows.size()).equals(file.fileKey())
            || keysByPath.put(file.path(), file.fileKey()) != null) {
          throw failure("PROCESS_READING_FILE_DIRECTORY_INVALID");
        }
      }
      ObjectNode locators = JsonNodeFactory.instance.objectNode();
      for (SourceReference source : corpus.sourceReferences()) {
        String file = keysByPath.get(source.file());
        if (file == null) throw failure("PROCESS_READING_SOURCE_DIRECTORY_INVALID");
        locators.putArray(source.ref()).add(file).add(source.startLine()).add(source.endLine());
      }
      return new ReadingNavigation(refs, activityDirectory(cards, refs, false), files,
          Set.copyOf(keysByPath.values()), locators);
    }

    void addSourceMenus(ObjectNode input) {
      input.set("allFiles", files);
      input.set("allSourceLocators", sourceLocators);
    }
  }

  private record CatalogActivityReferences(
      Map<String, String> localByGlobal, Map<String, ActivityIndexCard> cardsByLocal) {
    static CatalogActivityReferences from(List<ActivityIndexCard> cards) {
      Map<String, String> localByGlobal = new LinkedHashMap<>();
      Map<String, ActivityIndexCard> cardsByLocal = new LinkedHashMap<>();
      for (ActivityIndexCard card : cards) {
        String local = "A" + (cardsByLocal.size() + 1);
        if (localByGlobal.putIfAbsent(card.activityId(), local) != null) {
          throw failure("PROCESS_CATALOG_DUPLICATE_ACTIVITY_REFERENCE");
        }
        cardsByLocal.put(local, card);
      }
      return new CatalogActivityReferences(localByGlobal, cardsByLocal);
    }

    List<String> localIds() {
      return List.copyOf(cardsByLocal.keySet());
    }

    String localId(String global) {
      return remap(global, false);
    }

    ObjectNode navigationCard(String global, FrozenCorpus corpus) {
      String id = localId(global);
      return cardsByLocal.get(id).toNavigationJson(corpus, true).put("activityId", id);
    }

    ObjectNode localCandidate(ObjectNode value) {
      ObjectNode result = value.deepCopy();
      remapUses(array(result, "activityUses"), false);
      remapIds(array(result, "contextActivityIds"), false);
      return result;
    }

    ObjectNode remapCatalog(ObjectNode value, boolean toGlobal) {
      ObjectNode result = value.deepCopy();
      for (JsonNode area : array(result, "businessAreas")) {
        remapIds(array(object(area), "activityIds"), toGlobal);
      }
      for (JsonNode candidate : array(result, "candidateProcesses")) {
        remapUses(array(object(candidate), "activityUses"), toGlobal);
      }
      remapUses(array(result, "activityDispositions"), toGlobal);
      return result;
    }

    ObjectNode expandSelection(ObjectNode value) {
      ObjectNode result = value.deepCopy();
      for (JsonNode candidate : array(result, "candidateChanges")) {
        remapUses(array(object(candidate), "activityUses"), true);
        remapIds(array(object(candidate), "contextActivityIds"), true);
      }
      remapUses(array(result, "changedActivityDispositions"), true);
      return result;
    }

    ObjectNode expandReadingCheck(ObjectNode value) {
      ObjectNode result = value.deepCopy();
      remapUses(array(result, "activityUses"), true);
      remapIds(array(result, "contextActivityIds"), true);
      remapUses(array(result, "changedActivityDispositions"), true);
      return result;
    }

    void remapUses(JsonNode uses, boolean toGlobal) {
      for (JsonNode item : uses) {
        ObjectNode row = object(item);
        row.put("activityId", remap(text(row, "activityId"), toGlobal));
      }
    }

    private void remapIds(ArrayNode ids, boolean toGlobal) {
      for (int index = 0; index < ids.size(); index++) {
        JsonNode id = ids.get(index);
        if (!id.isTextual()) {
          throw failure("PROCESS_CATALOG_ACTIVITY_REFERENCE_INVALID");
        }
        ids.set(index, JsonNodeFactory.instance.textNode(remap(id.textValue(), toGlobal)));
      }
    }

    private String remap(String id, boolean toGlobal) {
      ActivityIndexCard card = toGlobal ? cardsByLocal.get(id) : null;
      String result = toGlobal ? card == null ? null : card.activityId() : localByGlobal.get(id);
      if (result == null) {
        throw failure("PROCESS_CATALOG_ACTIVITY_REFERENCE_INVALID");
      }
      return result;
    }
  }

  private record IndexedCandidate(int ordinal, CandidateResult value) {}

  private record IndexedRawCandidate(int ordinal, RawCandidateResult value) {}

  private record IndexedCandidateSelection(int ordinal, Candidate candidate) {}

  static final class CatalogSample {
    private final ProcessDiscoveryRequest request;
    private final FrozenCorpus corpus;
    private final List<ActivityIndexCard> cards;
    private final CatalogResult catalog;
    private final MaterialSelection selection;
    private final FrozenProcessSourceCorpus sourceText;
    private final ReadingNavigation navigation;

    private CatalogSample(
        ProcessDiscoveryRequest request,
        FrozenCorpus corpus,
        List<ActivityIndexCard> cards,
        CatalogResult catalog,
        MaterialSelection selection,
        FrozenProcessSourceCorpus sourceText,
        ReadingNavigation navigation) {
      this.request = request;
      this.corpus = corpus;
      this.cards = cards;
      this.catalog = catalog;
      this.selection = selection;
      this.sourceText = sourceText;
      this.navigation = navigation;
    }

    List<String> candidateIds() {
      return catalog.candidates().stream().map(Candidate::candidateId).toList();
    }
  }

  record SelectedPreview(
      List<CandidatePreview> candidates, List<SourceReference> sourceReferences) {
    SelectedPreview {
      candidates = List.copyOf(candidates);
      sourceReferences = List.copyOf(sourceReferences);
    }
  }

  record CandidatePreview(
      String candidateId,
      int ordinal,
      String disposition,
      String reason,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {
    CandidatePreview {
      processes = List.copyOf(processes);
    }
  }

  private record AreaSeed(String localId, String name, String purpose, List<String> activityIds) {}

  private record AreaDecision(
      String areaId, String name, String purpose, List<String> processIds) {}

  private record CandidateUse(String activityId, String role, String variant) {
    ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("activityId", activityId);
      value.put("role", role);
      value.put("variant", variant);
      return value;
    }
  }

  private record CandidateActivityVariant(String activityId, String variant) {}

  private record Candidate(
      String candidateId,
      String localId,
      String name,
      String purpose,
      String scope,
      List<CandidateUse> uses,
      List<String> contextActivityIds) {
    ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("candidateId", candidateId);
      value.put("candidateLocalId", localId);
      value.put("name", name);
      value.put("purpose", purpose);
      value.put("scope", scope);
      ArrayNode values = value.putArray("activityUses");
      uses.forEach(use -> values.add(use.toJson()));
      strings(value.putArray("contextActivityIds"), contextActivityIds);
      return value;
    }
  }

  private record MaterialSelection(
      CatalogResult baseline,
      List<Candidate> candidates,
      Map<String, List<SourceReadRequest>> initialRequests,
      List<ProcessCoverage.ActivityDisposition> changedDispositions,
      ObjectNode systemAssessment,
      Map<String, List<String>> investigationQuestions) {
    CatalogResult catalogWith(
        List<Candidate> finalCandidates,
        List<ProcessCoverage.ActivityDisposition> additionalChanges,
        List<ActivityIndexCard> cards) {
      Map<String, ProcessCoverage.ActivityDisposition> baselineById =
          baseline.activityDispositions().stream()
              .collect(
                  Collectors.toMap(
                      ProcessCoverage.ActivityDisposition::activityId, Function.identity()));
      Map<String, ProcessCoverage.ActivityDisposition> changes = new LinkedHashMap<>();
      java.util.stream.Stream.concat(changedDispositions.stream(), additionalChanges.stream())
          .forEach(
              change -> {
                ProcessCoverage.ActivityDisposition previous =
                    changes.put(change.activityId(), change);
                if (previous != null && !previous.equals(change)) {
                  throw failure("PROCESS_READING_ACTIVITY_DISPOSITION_INVALID");
                }
              });
      Set<String> members =
          finalCandidates.stream()
              .flatMap(candidate -> candidate.uses().stream())
              .map(CandidateUse::activityId)
              .collect(Collectors.toSet());
      List<ProcessCoverage.ActivityDisposition> dispositions = new ArrayList<>();
      for (ActivityIndexCard card : cards) {
        ProcessCoverage.ActivityDisposition baselineDisposition =
            baselineById.get(card.activityId());
        ProcessCoverage.ActivityDisposition changed = changes.get(card.activityId());
        if (baselineDisposition == null) {
          throw failure("PROCESS_CATALOG_ACTIVITY_DENOMINATOR_OPEN");
        }
        if (members.contains(card.activityId())) {
          dispositions.add(
              new ProcessCoverage.ActivityDisposition(
                  card.activityId(), card.name(), "PROCESS_MEMBER", baselineDisposition.reason()));
        } else if (changed != null && !"PROCESS_MEMBER".equals(changed.disposition())) {
          dispositions.add(changed);
        } else if ("PROCESS_MEMBER".equals(baselineDisposition.disposition())) {
          throw failure("PROCESS_READING_REMOVED_MEMBER_DISPOSITION_REQUIRED");
        } else {
          dispositions.add(baselineDisposition);
        }
      }
      return new CatalogResult(
          baseline.areas(),
          baseline.aliases(),
          finalCandidates.stream()
              .sorted(Comparator.comparing(Candidate::candidateId, UTF8_ORDER))
              .toList(),
          dispositions.stream()
              .sorted(
                  Comparator.comparing(ProcessCoverage.ActivityDisposition::activityId, UTF8_ORDER))
              .toList(),
          baseline.unresolvedQuestions());
    }
  }

  private record SourceReadRequest(
      String requestId,
      String kind,
      String sourceRef,
      String fileKey,
      int startLine,
      int endLine,
      String literal,
      int contextLines,
      String purpose) {}

  private record ReadingRecord(
      String recordId,
      SourceReadRequest request,
      SourceReference source,
      boolean complete,
      String stage,
      boolean preview,
      int totalLineCount) {
    private ReadingRecord(
        String recordId,
        SourceReadRequest request,
        SourceReference source,
        boolean complete,
        String stage) {
      this(recordId, request, source, complete, stage, false, 0);
    }
  }

  private record PacketMaterials(
      List<String> activityIds,
      List<SourceReference> sources,
      List<String> limitations,
      List<ReadingRecord> readingRecords) {}

  private record ReadingCheck(
      Candidate candidate,
      List<String> contextActivityIds,
      List<SourceReadRequest> supplementaryRequests,
      List<ProcessCoverage.ActivityDisposition> changedDispositions,
      List<String> unresolvedQuestions,
      List<String> retainedReadingRecordIds,
      List<String> selectionNotes) {}

  private record ReadingPacket(
      int ordinal,
      Candidate candidate,
      List<String> activityIds,
      List<SourceReference> sources,
      List<String> limitations,
      List<ProcessCoverage.ActivityDisposition> changedDispositions,
      List<String> unresolvedQuestions,
      ObjectNode investigationContext,
      ObjectNode readingSelections) {}

  private record SourceIdentity(String file, int startLine, int endLine, String snippet) {
    static SourceIdentity from(SourceReference source) {
      return new SourceIdentity(
          source.file(), source.startLine(), source.endLine(), source.snippet());
    }
  }

  private record SourceReferenceMapping(String localRef, String finalRef, SourceReference source) {}

  private record SourceNormalization(
      Map<Integer, ReadingPacket> finalPackets,
      Map<Integer, List<SourceReferenceMapping>> mappings) {
    ReadingPacket finalPacket(int ordinal) {
      ReadingPacket packet = finalPackets.get(ordinal);
      if (packet == null) {
        throw failure("PROCESS_READING_SOURCE_REFERENCE_MAPPING_INVALID");
      }
      return packet;
    }

    List<SourceReferenceMapping> mappingFor(int ordinal) {
      List<SourceReferenceMapping> mapping = mappings.get(ordinal);
      if (mapping == null) {
        throw failure("PROCESS_READING_SOURCE_REFERENCE_MAPPING_INVALID");
      }
      return mapping;
    }

    List<ReadingPacket> finalPacketList() {
      return finalPackets.values().stream()
          .sorted(Comparator.comparingInt(ReadingPacket::ordinal))
          .toList();
    }
  }

  private record CatalogResult(
      List<AreaSeed> areas,
      List<RepositoryBusinessProcessCatalog.BusinessAlias> aliases,
      List<Candidate> candidates,
      List<ProcessCoverage.ActivityDisposition> activityDispositions,
      List<String> unresolvedQuestions) {}

  private record ParsedCandidateDraft(
      String disposition,
      String reason,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes) {}

  private record CandidateResult(
      Candidate candidate,
      String disposition,
      String reason,
      List<RepositoryBusinessProcessCatalog.BusinessProcess> processes,
      ObjectNode reviewedResponse) {
    static CandidateResult notProcessed(Candidate candidate, String disposition) {
      return new CandidateResult(candidate, disposition, "候选材料超过单任务容量", List.of(), null);
    }
  }

  private record RawCandidateResult(
      ReadingPacket packet,
      ObjectNode input,
      ProcessLocalReferenceMap localReferences,
      ModelCall draft,
      ModelCall writing,
      ModelCall review,
      String inputFingerprint,
      ModelJobProviderBinding binding,
      boolean reused,
      String capacityDisposition) {
    RawCandidateResult(
        ReadingPacket packet,
        ObjectNode input,
        ProcessLocalReferenceMap localReferences,
        ModelCall draft,
        ModelCall writing,
        ModelCall review,
        String inputFingerprint,
        ModelJobProviderBinding binding,
        boolean reused) {
      this(
          packet,
          input,
          localReferences,
          draft,
          writing,
          review,
          inputFingerprint,
          binding,
          reused,
          null);
    }

    static RawCandidateResult notProcessed(ReadingPacket packet, String disposition) {
      return new RawCandidateResult(
          packet, null, null, null, null, null, null, null, false, disposition);
    }
  }

  private record ProcessDecision(
      String processId, String disposition, String targetProcessId, String reason) {}

  private record ConsolidationDecision(
      List<AreaDecision> areas,
      List<ProcessDecision> decisions,
      List<RepositoryBusinessProcessCatalog.ProcessRelation> relations,
      List<String> pendingConfirmations) {}

  private record Consolidated(RepositoryBusinessProcessCatalog catalog, ProcessCoverage coverage) {}

  private record ProcessIdentity(String name, String purpose, String scope) {}

  private record ActivityUseTuple(String activityId, String variant, String role) {}

  private record ActivityUseMerge(
      List<RepositoryBusinessProcessCatalog.ActivityUse> activityUses,
      Map<String, String> sourceActivityUseIdMap) {}

  private record NormalizedStage(
      int order,
      String name,
      String narrative,
      List<ActivityUseTuple> activityUses,
      List<String> entryConditions,
      List<String> actions,
      List<String> stateChanges,
      List<String> rejectionConditions,
      List<String> outcomes,
      List<String> transitions,
      String certainty,
      List<String> statementRefs,
      List<String> sourceRefs) {}

  private record ActivitySourceGroup(
      String packetKey,
      String sourceSnapshotId,
      String navigationReceiptId,
      String packetId,
      List<String> packetEntryIds,
      List<String> activityEntryIds,
      String sliceKey,
      int groupPosition,
      int groupSize) {

    ObjectNode toGroupPositionJson() {
      return JsonNodeFactory.instance.objectNode()
          .put("packetKey", packetKey).put("groupPosition", groupPosition).put("groupSize", groupSize);
    }

    ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("packetKey", packetKey);
      value.put("sourceSnapshotId", sourceSnapshotId);
      value.put("navigationReceiptId", navigationReceiptId);
      value.put("packetId", packetId);
      ArrayNode entries = value.putArray("packetEntries");
      for (int index = 0; index < packetEntryIds.size(); index++) {
        ObjectNode entry = entries.addObject();
        entry.put("entryKey", packetKey + "/E" + (index + 1));
        entry.put("entryId", packetEntryIds.get(index));
      }
      strings(value.putArray("activityEntryIds"), activityEntryIds);
      if (sliceKey == null) {
        value.putNull("sliceKey");
      } else {
        value.put("sliceKey", sliceKey);
      }
      value.put("groupPosition", groupPosition);
      value.put("groupSize", groupSize);
      return value;
    }
  }

  private record ActivityIndexCard(
      String activityId,
      String name,
      String businessPurpose,
      List<String> participants,
      List<String> businessObjects,
      List<String> triggerOrInput,
      List<String> conditions,
      List<String> activitySteps,
      List<String> codeDefinedResults,
      List<String> businessRules,
      List<String> terms,
      List<String> scopeLimitations,
      ActivitySourceGroup sourceGroup) {
    static ActivityIndexCard from(ReviewedActivity activity, ActivitySourceGroup sourceGroup) {
      return new ActivityIndexCard(
          activity.activityId(),
          activity.name(),
          activity.businessPurpose(),
          activity.participants(),
          activity.businessObjects(),
          activity.triggerOrInput(),
          activity.conditions(),
          activity.activitySteps(),
          activity.codeDefinedResults(),
          activity.businessRules(),
          activity.terms(),
          activity.scopeLimitations(),
          sourceGroup);
    }

    ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("activityId", activityId);
      value.put("name", name);
      value.put("businessPurpose", businessPurpose);
      strings(value.putArray("participants"), participants);
      strings(value.putArray("businessObjects"), businessObjects);
      strings(value.putArray("triggerOrInput"), triggerOrInput);
      strings(value.putArray("conditions"), conditions);
      strings(value.putArray("activitySteps"), activitySteps);
      strings(value.putArray("codeDefinedResults"), codeDefinedResults);
      strings(value.putArray("businessRules"), businessRules);
      strings(value.putArray("terms"), terms);
      strings(value.putArray("scopeLimitations"), scopeLimitations);
      if (sourceGroup != null) {
        value.set("sourceGroup", sourceGroup.toJson());
      }
      return value;
    }

    ObjectNode toNavigationJson(FrozenCorpus corpus, boolean compactSourceGroup) {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("activityId", activityId);
      value.put("name", name);
      value.put("businessPurpose", businessPurpose);
      strings(value.putArray("businessObjects"), businessObjects);
      strings(value.putArray("terms"), terms);
      value.put("statementCount", corpus.statementHandles(activityId).size());
      strings(
          value.putArray("sourceRefs"),
          corpus.activitySourceRefs(activityId).stream().sorted(UTF8_ORDER).toList());
      if (sourceGroup != null) {
        value.set("sourceGroup", compactSourceGroup ? sourceGroup.toGroupPositionJson() : sourceGroup.toJson());
      }
      return value;
    }
  }

  static final class FrozenCorpus {
    private static final List<String> LIST_FIELDS =
        List.of(
            "participants",
            "businessObjects",
            "triggerOrInput",
            "conditions",
            "activitySteps",
            "codeDefinedResults",
            "businessRules",
            "formulasOrMetrics",
            "terms",
            "questions",
            "scopeLimitations");

    private final List<ReviewedActivity> activities;
    private final Map<String, ReviewedActivity> activitiesById;
    private final Map<String, SourceReference> sourcesByRef;
    private final Map<String, Set<String>> sourceRefsByActivity;
    private final Map<String, Map<String, String>> statementsByActivity;
    private final Map<String, ActivitySourceGroup> sourceGroupsByActivity;
    private final Set<String> unexplainedEntryIds;

    private FrozenCorpus(
        List<ReviewedActivity> activities,
        Map<String, ReviewedActivity> activitiesById,
        Map<String, SourceReference> sourcesByRef,
        Map<String, Set<String>> sourceRefsByActivity,
        Map<String, Map<String, String>> statementsByActivity,
        Map<String, ActivitySourceGroup> sourceGroupsByActivity,
        Set<String> unexplainedEntryIds) {
      this.activities = activities;
      this.activitiesById = activitiesById;
      this.sourcesByRef = sourcesByRef;
      this.sourceRefsByActivity = sourceRefsByActivity;
      this.statementsByActivity = statementsByActivity;
      this.sourceGroupsByActivity = sourceGroupsByActivity;
      this.unexplainedEntryIds = unexplainedEntryIds;
    }

    static FrozenCorpus open(
        ActivityExplanationResult activityResult, BusinessMaterialBuildResult materialResult) {
      List<ReviewedActivity> activities =
          activityResult.reviewedActivities().stream()
              .sorted(Comparator.comparing(ReviewedActivity::activityId, UTF8_ORDER))
              .toList();
      Map<String, ReviewedActivity> byId = new LinkedHashMap<>();
      for (ReviewedActivity activity : activities) {
        if (byId.put(activity.activityId(), activity) != null) {
          throw failure("PROCESS_CORPUS_DUPLICATE_ACTIVITY");
        }
      }
      Set<String> coveredActivities =
          activityResult.coverage().stream()
              .flatMap(value -> value.activityIds().stream())
              .collect(Collectors.toSet());
      if (!coveredActivities.equals(byId.keySet())) {
        throw failure("PROCESS_CORPUS_ACTIVITY_COVERAGE_OPEN");
      }
      Map<String, BusinessMaterial> materialsById =
          materialResult.materialSet().materials().stream()
              .collect(Collectors.toMap(BusinessMaterial::materialId, Function.identity()));
      Map<String, SourceReference> sources = new LinkedHashMap<>();
      for (BusinessMaterial material : materialResult.materialSet().materials()) {
        for (SourceReference source : material.sourceRefs()) {
          SourceReference previous = sources.putIfAbsent(source.ref(), source);
          if (previous != null && !previous.equals(source)) {
            throw failure("PROCESS_CORPUS_SOURCE_IDENTITY_COLLISION");
          }
        }
      }
      Map<String, Set<String>> activitySources = new LinkedHashMap<>();
      Map<String, Map<String, String>> statements = new LinkedHashMap<>();
      for (ReviewedActivity activity : activities) {
        if (!"BUSINESS_MATERIALS".equals(activity.materialSource())) {
          throw failure("PROCESS_CORPUS_ACTIVITY_MATERIAL_SOURCE_MISMATCH");
        }
        BusinessMaterial material = materialsById.get(activity.materialId());
        if (material == null) {
          throw failure("PROCESS_CORPUS_ACTIVITY_MATERIAL_MISSING");
        }
        Map<String, SourceReference> materialSources =
            material.sourceRefs().stream()
                .collect(Collectors.toMap(SourceReference::ref, Function.identity()));
        Set<String> refs = new LinkedHashSet<>();
        for (String ref : activity.sourceRefs()) {
          SourceReference source = materialSources.get(ref);
          if (source == null) {
            throw failure("PROCESS_CORPUS_ACTIVITY_SOURCE_MISSING");
          }
          refs.add(ref);
        }
        activitySources.put(activity.activityId(), immutableOrderedSet(refs));
        statements.put(activity.activityId(), statementMap(activity));
      }
      Set<String> unexplained =
          activityResult.unexplainedActivityEntries().stream()
              .map(value -> value.entryId())
              .collect(Collectors.toUnmodifiableSet());
      return new FrozenCorpus(
          activities,
          Map.copyOf(byId),
          Map.copyOf(sources),
          Map.copyOf(activitySources),
          Map.copyOf(statements),
          Map.of(),
          unexplained);
    }

    static FrozenCorpus open(
        ActivityExplanationResult activityResult,
        CodeReadingMaterialSet materialResult,
        FrozenProcessSourceCorpus sourceText) {
      Objects.requireNonNull(activityResult, "activity result");
      Objects.requireNonNull(materialResult, "code reading materials");
      Objects.requireNonNull(sourceText, "frozen process source corpus");
      if (!materialResult.header().sourceSnapshotId().equals(sourceText.snapshotId())) {
        throw failure("PROCESS_CORPUS_SOURCE_SNAPSHOT_MISMATCH");
      }

      List<ReviewedActivity> activities =
          activityResult.reviewedActivities().stream()
              .sorted(Comparator.comparing(ReviewedActivity::activityId, UTF8_ORDER))
              .toList();
      Map<String, ReviewedActivity> byId = new LinkedHashMap<>();
      for (ReviewedActivity activity : activities) {
        if (byId.put(activity.activityId(), activity) != null) {
          throw failure("PROCESS_CORPUS_DUPLICATE_ACTIVITY");
        }
      }
      Set<String> coveredActivities =
          activityResult.coverage().stream()
              .flatMap(value -> value.activityIds().stream())
              .collect(Collectors.toSet());
      if (!coveredActivities.equals(byId.keySet())) {
        throw failure("PROCESS_CORPUS_ACTIVITY_COVERAGE_OPEN");
      }

      Map<String, CodeReadingMaterialSet.Packet> packetsById =
          materialResult.packets().stream()
              .collect(
                  Collectors.toMap(
                      CodeReadingMaterialSet.Packet::packetId,
                      Function.identity(),
                      (left, right) -> {
                        throw failure("PROCESS_CORPUS_DUPLICATE_PACKET");
                      },
                      LinkedHashMap::new));
      Map<String, ActivitySourceGroup> sourceGroups = sourceGroups(materialResult, activities);
      Map<PacketSourceKey, CodeReadingMaterialSet.SourceReference> packetSources =
          new LinkedHashMap<>();
      for (ReviewedActivity activity : activities) {
        if (!"CODE_READING_MATERIALS".equals(activity.materialSource())) {
          throw failure("PROCESS_CORPUS_ACTIVITY_MATERIAL_SOURCE_MISMATCH");
        }
        CodeReadingMaterialSet.Packet packet = packetsById.get(activity.materialId());
        if (packet == null) {
          throw failure("PROCESS_CORPUS_ACTIVITY_PACKET_MISSING");
        }
        Map<String, CodeReadingMaterialSet.SourceReference> sourcesByOriginalRef =
            packet.sourceReferences().stream()
                .collect(
                    Collectors.toMap(
                        CodeReadingMaterialSet.SourceReference::sourceRef, Function.identity()));
        if (!activity.originalSourceRefs().keySet().containsAll(activity.sourceRefs())) {
          throw failure("PROCESS_CORPUS_ACTIVITY_SOURCE_MAPPING_INVALID");
        }
        for (String localRef : activity.sourceRefs()) {
          String originalRef = activity.originalSourceRefs().get(localRef);
          CodeReadingMaterialSet.SourceReference source = sourcesByOriginalRef.get(originalRef);
          if (source == null) {
            throw failure("PROCESS_CORPUS_ACTIVITY_SOURCE_MISSING");
          }
          PacketSourceKey key = new PacketSourceKey(packet.packetId(), originalRef);
          CodeReadingMaterialSet.SourceReference previous = packetSources.putIfAbsent(key, source);
          if (previous != null && !previous.equals(source)) {
            throw failure("PROCESS_CORPUS_SOURCE_IDENTITY_COLLISION");
          }
        }
      }

      List<PacketSourceKey> sourceKeys =
          packetSources.keySet().stream()
              .sorted(
                  Comparator.comparing(PacketSourceKey::packetId, UTF8_ORDER)
                      .thenComparing(PacketSourceKey::originalSourceRef, UTF8_ORDER))
              .toList();
      Map<PacketSourceKey, String> finalRefs = new LinkedHashMap<>();
      Map<String, SourceReference> sources = new LinkedHashMap<>();
      for (int index = 0; index < sourceKeys.size(); index++) {
        PacketSourceKey key = sourceKeys.get(index);
        CodeReadingMaterialSet.UnitLocation location = packetSources.get(key).location();
        FrozenProcessSourceCorpus.SourceText text =
            reopenMaterialSource(sourceText, packetsById.get(key.packetId()), location);
        String finalRef = "S" + (index + 1);
        finalRefs.put(key, finalRef);
        sources.put(
            finalRef,
            new SourceReference(
                finalRef, text.path(), text.startLine(), text.endLine(), text.text()));
      }

      Map<String, Set<String>> activitySources = new LinkedHashMap<>();
      Map<String, Map<String, String>> statements = new LinkedHashMap<>();
      for (ReviewedActivity activity : activities) {
        Set<String> refs = new LinkedHashSet<>();
        for (String localRef : activity.sourceRefs()) {
          PacketSourceKey key =
              new PacketSourceKey(
                  activity.materialId(), activity.originalSourceRefs().get(localRef));
          String finalRef = finalRefs.get(key);
          if (finalRef == null) {
            throw failure("PROCESS_CORPUS_ACTIVITY_SOURCE_MAPPING_INVALID");
          }
          refs.add(finalRef);
        }
        activitySources.put(activity.activityId(), immutableOrderedSet(refs));
        statements.put(activity.activityId(), statementMap(activity));
      }
      Set<String> unexplained =
          activityResult.unexplainedActivityEntries().stream()
              .map(value -> value.entryId())
              .collect(Collectors.toUnmodifiableSet());
      return new FrozenCorpus(
          activities,
          Map.copyOf(byId),
          Map.copyOf(sources),
          Map.copyOf(activitySources),
          Map.copyOf(statements),
          Map.copyOf(sourceGroups),
          unexplained);
    }

    private static FrozenProcessSourceCorpus.SourceText reopenMaterialSource(
        FrozenProcessSourceCorpus sourceText, CodeReadingMaterialSet.Packet packet,
        CodeReadingMaterialSet.UnitLocation location) {
      if ("MAPPER_RESOURCE".equals(location.unitKind())
          && location.unitRef().equals(location.path())
          && location.startLine() == 1) {
        var whole = sourceText.read(location.path(), FrozenProcessSourceCorpus.ReadRange.wholeFile());
        if (location.endLine() == whole.endLine()) {
          return whole;
        }
        if (location.endLine() == whole.endLine() + 1
            && whole.text().endsWith("\n")
            && location.endLine() == whole.text().chars().filter(c -> c == '\n').count() + 1
            && packet.persistence().resources().stream().anyMatch(resource ->
                resource.resourcePath().equals(location.unitRef())
                    && resource.rawSource().equals(whole.text()))) {
          // Step05 stores the full mapper endpoint as the cursor after its final LF.
          return new FrozenProcessSourceCorpus.SourceText(
              whole.path(), 1, location.endLine(), whole.text(), true);
        }
      }
      return sourceText.read(location.path(),
          FrozenProcessSourceCorpus.ReadRange.of(location.startLine(), location.endLine()));
    }

    private static Map<String, ActivitySourceGroup> sourceGroups(
        CodeReadingMaterialSet materials, List<ReviewedActivity> activities) {
      List<CodeReadingMaterialSet.Packet> packets =
          materials.packets().stream()
              .sorted(Comparator.comparing(CodeReadingMaterialSet.Packet::packetId, UTF8_ORDER))
              .toList();
      Map<String, List<ReviewedActivity>> byPacket =
          activities.stream().collect(Collectors.groupingBy(ReviewedActivity::materialId));
      Map<String, ActivitySourceGroup> groups = new LinkedHashMap<>();
      for (int packetIndex = 0; packetIndex < packets.size(); packetIndex++) {
        CodeReadingMaterialSet.Packet packet = packets.get(packetIndex);
        String packetKey = "P" + (packetIndex + 1);
        List<String> entryIds =
            packet.entries().stream().map(EntrySeed::entryId).sorted(UTF8_ORDER).toList();
        List<ReviewedActivity> members =
            byPacket.getOrDefault(packet.packetId(), List.of()).stream()
                .sorted(Comparator.comparing(ReviewedActivity::activityId, UTF8_ORDER))
                .toList();
        for (int position = 0; position < members.size(); position++) {
          ReviewedActivity activity = members.get(position);
          if (!entryIds.containsAll(activity.entryIds())) {
            throw failure("PROCESS_CORPUS_ACTIVITY_ENTRY_OUTSIDE_PACKET");
          }
          ActivitySourceGroup group =
              new ActivitySourceGroup(
                  packetKey,
                  materials.header().sourceSnapshotId(),
                  materials
                      .header()
                      .navigationPublication()
                      .publication()
                      .analysisStepReceiptId()
                      .value(),
                  packet.packetId(),
                  entryIds,
                  activity.entryIds(),
                  activity.sliceKey(),
                  position + 1,
                  members.size());
          if (groups.put(activity.activityId(), group) != null) {
            throw failure("PROCESS_CORPUS_DUPLICATE_ACTIVITY");
          }
        }
      }
      if (groups.size() != activities.size()) {
        throw failure("PROCESS_CORPUS_ACTIVITY_PACKET_MISSING");
      }
      return groups;
    }

    private static Map<String, String> statementMap(ReviewedActivity activity) {
      Map<String, String> values = new LinkedHashMap<>();
      values.put(activity.activityId() + "/businessPurpose", activity.businessPurpose());
      Map<String, List<String>> lists = new LinkedHashMap<>();
      lists.put("participants", activity.participants());
      lists.put("businessObjects", activity.businessObjects());
      lists.put("triggerOrInput", activity.triggerOrInput());
      lists.put("conditions", activity.conditions());
      lists.put("activitySteps", activity.activitySteps());
      lists.put("codeDefinedResults", activity.codeDefinedResults());
      lists.put("businessRules", activity.businessRules());
      lists.put("formulasOrMetrics", activity.formulasOrMetrics());
      lists.put("terms", activity.terms());
      lists.put("questions", activity.questions());
      lists.put("scopeLimitations", activity.scopeLimitations());
      for (String field : LIST_FIELDS) {
        List<String> items = lists.get(field);
        for (int index = 0; index < items.size(); index++) {
          values.put(activity.activityId() + "/" + field + "/" + index, items.get(index));
        }
      }
      return Map.copyOf(values);
    }

    List<ReviewedActivity> activities() {
      return activities;
    }

    Set<String> activityIds() {
      return activitiesById.keySet();
    }

    ActivitySourceGroup sourceGroup(String activityId) {
      if (!activitiesById.containsKey(activityId)) {
        throw failure("PROCESS_CORPUS_UNKNOWN_ACTIVITY");
      }
      return sourceGroupsByActivity.get(activityId);
    }

    Set<String> unexplainedEntryIds() {
      return unexplainedEntryIds;
    }

    SourceReference source(String ref) {
      SourceReference source = sourcesByRef.get(ref);
      if (source == null) {
        throw failure("PROCESS_CORPUS_UNKNOWN_SOURCE_REFERENCE");
      }
      return source;
    }

    List<SourceReference> sourceReferences() {
      return sourcesByRef.values().stream()
          .sorted(Comparator.comparing(SourceReference::ref, UTF8_ORDER))
          .toList();
    }

    Set<String> activitySourceRefs(String activityId) {
      Set<String> refs = sourceRefsByActivity.get(activityId);
      if (refs == null) {
        throw failure("PROCESS_CORPUS_UNKNOWN_ACTIVITY");
      }
      return refs;
    }

    Set<String> statementHandles(String activityId) {
      Map<String, String> statements = statementsByActivity.get(activityId);
      if (statements == null) {
        throw failure("PROCESS_CORPUS_UNKNOWN_ACTIVITY");
      }
      return statements.keySet();
    }

    ObjectNode activityJson(String activityId) {
      ReviewedActivity activity = activitiesById.get(activityId);
      if (activity == null) {
        throw failure("PROCESS_CORPUS_UNKNOWN_ACTIVITY");
      }
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("activityId", activity.activityId());
      value.put("name", activity.name());
      value.put("businessPurpose", activity.businessPurpose());
      strings(value.putArray("participants"), activity.participants());
      strings(value.putArray("businessObjects"), activity.businessObjects());
      strings(value.putArray("triggerOrInput"), activity.triggerOrInput());
      strings(value.putArray("conditions"), activity.conditions());
      strings(value.putArray("activitySteps"), activity.activitySteps());
      strings(value.putArray("codeDefinedResults"), activity.codeDefinedResults());
      strings(value.putArray("businessRules"), activity.businessRules());
      strings(value.putArray("formulasOrMetrics"), activity.formulasOrMetrics());
      strings(value.putArray("terms"), activity.terms());
      value.put("certainty", activity.certainty());
      strings(value.putArray("sourceRefs"), List.copyOf(activitySourceRefs(activityId)));
      strings(value.putArray("questions"), activity.questions());
      strings(value.putArray("scopeLimitations"), activity.scopeLimitations());
      ActivitySourceGroup group = sourceGroupsByActivity.get(activityId);
      if (group != null) {
        value.set("sourceGroup", group.toJson());
      }
      return value;
    }

    List<RepositoryBusinessProcessCatalog.KnowledgeItem> directKnowledge(
        String activityId, String disposition) {
      ReviewedActivity activity = activitiesById.get(activityId);
      if (activity == null) {
        throw failure("PROCESS_CORPUS_UNKNOWN_ACTIVITY");
      }
      List<RepositoryBusinessProcessCatalog.KnowledgeItem> values = new ArrayList<>();
      List<String> sourceRefs = List.copyOf(activitySourceRefs(activityId));
      addKnowledge(
          values,
          activity,
          disposition,
          "OBJECT",
          "businessObjects",
          activity.businessObjects(),
          sourceRefs);
      addKnowledge(
          values,
          activity,
          disposition,
          "FIELD_OR_DIMENSION",
          "terms",
          activity.terms(),
          sourceRefs);
      addKnowledge(
          values,
          activity,
          disposition,
          "FORMULA_OR_METRIC",
          "formulasOrMetrics",
          activity.formulasOrMetrics(),
          sourceRefs);
      addKnowledge(
          values, activity, disposition, "QUESTION", "questions", activity.questions(), sourceRefs);
      return List.copyOf(values);
    }

    private static void addKnowledge(
        List<RepositoryBusinessProcessCatalog.KnowledgeItem> target,
        ReviewedActivity activity,
        String disposition,
        String kind,
        String field,
        List<String> values,
        List<String> sourceRefs) {
      for (int index = 0; index < values.size(); index++) {
        target.add(
            new RepositoryBusinessProcessCatalog.KnowledgeItem(
                kind,
                values.get(index),
                activity.activityId() + "#" + disposition,
                "DIRECT_CODE_BEHAVIOR".equals(activity.certainty()) ? "CONFIRMED" : "INFERRED",
                List.of(activity.activityId() + "/" + field + "/" + index),
                sourceRefs));
      }
    }

    private record PacketSourceKey(String packetId, String originalSourceRef) {}

    private static <T> Set<T> immutableOrderedSet(Set<T> values) {
      return Collections.unmodifiableSet(new LinkedHashSet<>(values));
    }
  }

  private static void strings(ArrayNode target, List<String> values) {
    values.forEach(target::add);
  }

  private static void sourceJson(ObjectNode value, SourceReference source) {
    value.put("ref", source.ref());
    value.put("file", source.file());
    value.put("startLine", source.startLine());
    value.put("endLine", source.endLine());
    value.put("snippet", source.snippet());
  }
}
