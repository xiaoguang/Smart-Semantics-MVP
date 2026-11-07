package org.sourceanalysis.app.analysis.material.publish;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndex;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndexModulePublisher;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpRequestRecord;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceUnits;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendWrapperCall;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.material.EntryEvidenceSavedInputs;
import org.sourceanalysis.app.analysis.material.EntryEvidenceSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepInstallRequest;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepPublisherModuleProvenance;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepPayload;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.capture.localgit.SourceRegistrationReference;
import org.sourceanalysis.app.evidence.SourceExcerptV1;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * Receipt-last publisher for the finite Step05 entry-evidence v2 directory.
 *
 * <p>The current R1 index saves requests, not page contexts. The assembler receives page contexts
 * projected by {@link EntryEvidenceSavedInputs#projectPages} from verified R0 full-file bytes. This
 * publisher checks the assembled projection against reopened R1 requests and its complete units; it
 * does not reopen R0 text or independently prove that the assembler used that projection. Missing
 * contexts remain unavailable and cannot be promoted to successful pages here.
 */
public final class EntryEvidencePublisher {
  public static final String MODULE_KEY = EntryEvidenceContract.MODULE_KEY;
  public static final String MODULE_VERSION = EntryEvidenceContract.MODULE_VERSION;
  public static final String PRODUCER = EntryEvidenceContract.PRODUCER;
  public static final String ENTRY_FILE_PREFIX = EntryEvidenceContract.ENTRY_FILE_PREFIX;
  public static final String ENTRY_TYPE = EntryEvidenceContract.ENTRY_TYPE;
  public static final String ENTRY_SCHEMA = EntryEvidenceContract.ENTRY_SCHEMA;
  public static final String INDEX_FILE = EntryEvidenceContract.INDEX_FILE;
  public static final String INDEX_TYPE = EntryEvidenceContract.INDEX_TYPE;
  public static final String INDEX_SCHEMA = EntryEvidenceContract.INDEX_SCHEMA;
  public static final String COVERAGE_FILE = EntryEvidenceContract.COVERAGE_FILE;
  public static final String COVERAGE_TYPE = EntryEvidenceContract.COVERAGE_TYPE;
  public static final String COVERAGE_SCHEMA = EntryEvidenceContract.COVERAGE_SCHEMA;
  public static final String V2_MODULE_VERSION = EntryEvidenceContract.V2_MODULE_VERSION;
  public static final String V2_PRODUCER = EntryEvidenceContract.V2_PRODUCER;
  public static final String V2_ENTRY_SCHEMA = EntryEvidenceContract.V2_ENTRY_SCHEMA;
  public static final String V2_INDEX_SCHEMA = EntryEvidenceContract.V2_INDEX_SCHEMA;
  public static final String V2_COVERAGE_SCHEMA = EntryEvidenceContract.V2_COVERAGE_SCHEMA;

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Comparator<String> UTF8_ORDER = EntryEvidencePublisher::compareUtf8;

  private final CanonicalModuleArtifactStore modules;
  private final CanonicalAnalysisStepArtifactStore steps;
  private final CanonicalAnalysisStepArtifactStore sourceSteps;
  private final CanonicalAnalysisStepArtifactStore backendSteps;
  private final CanonicalAnalysisStepArtifactStore persistenceSteps;
  private final CanonicalModuleArtifactStore frontendModules;
  private final CanonicalJsonCodec json = new CanonicalJsonCodec();

  public EntryEvidencePublisher(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalAnalysisStepArtifactStore sourceSteps) {
    this(modules, steps, sourceSteps, steps, steps);
  }

  /**
   * Uses explicit saved R2 and R3 stores when an R4 producer cites predecessors governed by
   * distinct policy registries. The three-argument constructor retains the historical single-store
   * behavior.
   */
  public EntryEvidencePublisher(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      CanonicalAnalysisStepArtifactStore backendSteps,
      CanonicalAnalysisStepArtifactStore persistenceSteps) {
    this(modules, steps, sourceSteps, backendSteps, persistenceSteps, modules);
  }

  public EntryEvidencePublisher(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      CanonicalAnalysisStepArtifactStore backendSteps,
      CanonicalAnalysisStepArtifactStore persistenceSteps,
      CanonicalModuleArtifactStore frontendModules) {
    this.frontendModules = Objects.requireNonNull(frontendModules, "frontend module store");
    this.modules = Objects.requireNonNull(modules, "entry-evidence module store");
    this.steps = Objects.requireNonNull(steps, "entry-evidence analysis-step store");
    this.sourceSteps =
        Objects.requireNonNull(sourceSteps, "entry-evidence source analysis-step store");
    this.backendSteps =
        Objects.requireNonNull(backendSteps, "entry-evidence backend analysis-step store");
    this.persistenceSteps =
        Objects.requireNonNull(persistenceSteps, "entry-evidence persistence analysis-step store");
  }

  /** Installs an R4-owned v2 set after checking its exact R0/R1/R2/R3 predecessor chain. */
  public AnalysisStepPublicationReference publishTechnicalV4(
      AnalysisRunId destinationRun,
      VerifiedSourceInventoryReference source,
      SelectedSourceBasis sourceBasis,
      ApplicationDiscoveryReference discovery,
      ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistence,
      ModulePublicationReference frontend,
      ArtifactControls frontendControls,
      ArtifactControls backendControls,
      ArtifactControls persistenceControls,
      ArtifactControls materialControls,
      EntryEvidenceSet set) {
    return publishWithFrontendRequestContext(destinationRun, source, sourceBasis, discovery,
        navigation, persistence, frontend, frontendControls, backendControls, persistenceControls,
        materialControls, set, V2_ENTRY_SCHEMA);
  }

  /** Writes the selected frontend-context contract under its exact publication controls. */
  public AnalysisStepPublicationReference publishWithFrontendRequestContext(
      AnalysisRunId destinationRun,
      VerifiedSourceInventoryReference source,
      SelectedSourceBasis sourceBasis,
      ApplicationDiscoveryReference discovery,
      ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistence,
      ModulePublicationReference frontend,
      ArtifactControls frontendControls,
      ArtifactControls backendControls,
      ArtifactControls persistenceControls,
      ArtifactControls destinationControls,
      EntryEvidenceSet set,
      String entrySchema) {
    boolean semantic = EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA.equals(entrySchema);
    if (!semantic && !V2_ENTRY_SCHEMA.equals(entrySchema)) throw invalid();
    String moduleVersion = semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_MODULE : V2_MODULE_VERSION;
    if (semantic && !EntryEvidenceContract.frontendContextPolicies(json).reference()
        .equals(destinationControls.artifactPolicyRegistryRef())) throw invalid();
    try {
      Objects.requireNonNull(destinationRun, "R4 destination run");
      Objects.requireNonNull(source, "R0 source inventory");
      Objects.requireNonNull(sourceBasis, "R0 selected source basis");
      Objects.requireNonNull(discovery, "R2 application discovery");
      Objects.requireNonNull(navigation, "R2 Java navigation");
      Objects.requireNonNull(persistence, "R3 persistence publication");
      Objects.requireNonNull(frontend, "R1 frontend publication");
      Objects.requireNonNull(frontendControls, "frontend R1 controls");
      Objects.requireNonNull(backendControls, "R2 controls");
      Objects.requireNonNull(persistenceControls, "R3 controls");
      Objects.requireNonNull(destinationControls, "R4 controls");
      Objects.requireNonNull(set, "entry-evidence set");
      if (!set.header().sourceInventory().equals(source)
          || !set.header().applicationDiscovery().equals(discovery)
          || !set.header().navigationPublication().equals(navigation)
          || !set.header().persistencePublication().equals(persistence)
          || !set.header().frontendPublication().equals(frontend)
          || sourceBasis.kind() != SelectedSourceBasis.Kind.PREPARED_V1
          || !sourceBasis.preparedSource().publication().equals(source.publication())
          || !sourceBasis.snapshotId().value().equals(set.header().sourceSnapshotId())) {
        throw invalid();
      }
      ReopenedAnalysisStepPublication sourceStep =
          reopen(source.publication(), AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, sourceSteps);
      ReopenedAnalysisStepPublication discoveryStep =
          reopen(discovery.publication(), AnalysisStepKey.APPLICATION_DISCOVERY, backendSteps);
      ReopenedAnalysisStepPublication navigationStep =
          reopen(navigation.publication(), AnalysisStepKey.PROGRAM_GRAPHS, backendSteps);
      ReopenedAnalysisStepPublication persistenceStep =
          reopen(persistence, AnalysisStepKey.PROVEN_CODE_FACTS, persistenceSteps);
      ReopenedModulePublication frontendModule = frontendModules.reopen(frontend);
      if (!(frontend.address() instanceof AnalysisStepModuleAddress frontendAddress)) {
        throw invalid();
      }
      FrontendHttpIndex frontendIndex =
          new FrontendHttpIndexModulePublisher(frontendModules)
              .reopen(frontend, frontendAddress.runId(), sourceBasis, frontendControls);
      requireFrontendDenominator(set, frontendIndex);
      requireFrontendPageContexts(set, frontendIndex);
      requireTechnicalPredecessors(
          destinationRun,
          sourceStep,
          discoveryStep,
          navigationStep,
          persistenceStep,
          frontendModule,
          frontend,
          frontendControls,
          backendControls,
          persistenceControls);

      List<CanonicalModulePayload> payloads = frontendContextPayloads(set, sourceBasis, semantic);
      requireBudget(payloads, set);
      AnalysisStepModuleAddress address =
          new AnalysisStepModuleAddress(
              destinationRun, AnalysisStepKey.BUSINESS_FLOWS, 4, MODULE_KEY);
      InstalledModulePublication module =
          modules.install(
              new ModuleInstallRequest(
                  address,
                  moduleVersion,
                  upstreamPayloadReferences(
                      sourceStep, discoveryStep, navigationStep, persistenceStep, frontendModule),
                  destinationControls,
                  ModuleCompletionStatus.SUCCEEDED,
                  List.of(),
                  payloads));
      ReopenedModulePublication reopenedModule = modules.reopen(module.reference());
      if (!reopenedModule.reference().equals(module.reference())
          || !reopenedModule.receipt().address().equals(address)
          || !moduleVersion.equals(reopenedModule.receipt().moduleVersion())
          || !reopenedModule.receipt().controls().equals(destinationControls)
          || reopenedModule.receipt().status() != ModuleCompletionStatus.SUCCEEDED
          || !reopenedModule.receipt().gapRefs().isEmpty()
          || reopenedModule.payloads().size() != payloads.size()) {
        throw invalid();
      }
      InstalledAnalysisStepPublication step =
          steps.install(
              new AnalysisStepInstallRequest(
                  new AnalysisStepPublicationAddress(
                      destinationRun, AnalysisStepKey.BUSINESS_FLOWS),
                  new AnalysisStepPublisherModuleProvenance(module.reference()),
                  List.of(
                      sourceStep.reference(),
                      discoveryStep.reference(),
                      navigationStep.reference(),
                      persistenceStep.reference()),
                  destinationControls,
                  ModuleCompletionStatus.SUCCEEDED,
                  List.of(),
                  payloads.stream().map(EntryEvidencePublisher::stepPayload).toList(),
                  null));
      ReopenedAnalysisStepPublication reopened = steps.reopen(step.reference());
      if (!reopened.reference().equals(step.reference())
          || !reopened.receipt().controls().equals(destinationControls)
          || reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED
          || !reopened.receipt().gapRefs().isEmpty()
          || !reopened
              .receipt()
              .publicationProvenance()
              .equals(new AnalysisStepPublisherModuleProvenance(module.reference()))
          || !reopened
              .receipt()
              .upstreamAnalysisStepReferences()
              .equals(
                  List.of(
                      sourceStep.reference(),
                      discoveryStep.reference(),
                      navigationStep.reference(),
                      persistenceStep.reference()))
          || reopened.semanticPayloads().size() != payloads.size()) {
        throw invalid();
      }
      new EntryEvidenceReader(modules, steps)
          .reopenWithFrontendRequestContext(step.reference(), destinationRun, sourceBasis,
              destinationControls, entrySchema);
      return step.reference();
    } catch (RuntimeException failure) {
      if (failure instanceof CapacityExceededException
          || (failure instanceof IllegalArgumentException
              && "ENTRY_EVIDENCE_PUBLICATION_INVALID".equals(failure.getMessage()))) {
        throw failure;
      }
      throw invalid(failure);
    }
  }

  private List<CanonicalModulePayload> frontendContextPayloads(
      EntryEvidenceSet set, SelectedSourceBasis sourceBasis, boolean semantic) {
    String entrySchema = semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA : V2_ENTRY_SCHEMA;
    String indexSchema = semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_INDEX_SCHEMA : V2_INDEX_SCHEMA;
    String coverageSchema = semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_COVERAGE_SCHEMA : V2_COVERAGE_SCHEMA;
    String producer = semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_MODULE : V2_PRODUCER;
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    ObjectNode header = frontendContextIndexDocument(set, sourceBasis, semantic);
    List<EntryEvidenceSet.Entry> entriesById =
        set.entries().stream()
            .sorted(Comparator.comparing(EntryEvidenceSet.Entry::entryId, UTF8_ORDER))
            .toList();
    for (EntryEvidenceSet.Entry entry : entriesById) {
      ObjectNode document = frontendContextEntryDocument(entry, header);
      document.put("schemaVersion", entrySchema);
      document.put("producer", producer);
      document.set("header", header.deepCopy());
      payloads.add(
          standalonePayload(entryFileName(entry.entryId()), ENTRY_TYPE, entrySchema, document));
    }
    ObjectNode index = JsonNodeFactory.instance.objectNode();
    index.put("schemaVersion", indexSchema);
    index.put("producer", producer);
    index.set("header", header.deepCopy());
    var entries = index.putArray("entries");
    for (EntryEvidenceSet.Entry entry : entriesById) {
      ObjectNode item = entries.addObject();
      item.put("entryId", entry.entryId());
      item.put("file", entryFileName(entry.entryId()));
      item.put("assemblyStatus", entry.assemblyStatus().name());
      item.put("route", entry.entry().route());
      item.set("methodCondition", MAPPER.valueToTree(entry.entry().methodCondition()));
      item.put("handlerFqn", entry.entry().handlerFqn());
      item.put("methodKey", entry.entry().methodKey());
      item.put("limitationCount", entry.limitations().size());
    }
    payloads.add(standalonePayload(INDEX_FILE, INDEX_TYPE, indexSchema, index));
    payloads.add(frontendContextCoveragePayload(set, header, coverageSchema, producer));
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName, UTF8_ORDER));
    return List.copyOf(payloads);
  }

  private static ObjectNode frontendContextEntryDocument(EntryEvidenceSet.Entry entry, ObjectNode header) {
    return entryDocument(entry, header, MAPPER.valueToTree(entry.frontend()));
  }

  private static ObjectNode entryDocument(
      EntryEvidenceSet.Entry entry, ObjectNode header, ObjectNode frontend) {
    ObjectNode document = JsonNodeFactory.instance.objectNode();
    document.put("entryId", entry.entryId());
    document.set("entry", httpEntry(entry.entry()));
    document.put("assemblyStatus", entry.assemblyStatus().name());
    document.set("coverage", MAPPER.valueToTree(entry.coverage()));
    document.set("frontend", frontend);
    document.set("java", MAPPER.valueToTree(entry.java()));
    document.set("persistence", MAPPER.valueToTree(entry.persistence()));
    document.set("limitations", MAPPER.valueToTree(entry.limitations()));
    document.set("sourceBasis", header.get("sourceBasis").deepCopy());
    ObjectNode upstream = document.putObject("upstream");
    upstream.set("applicationDiscovery", header.get("applicationDiscovery").deepCopy());
    upstream.set("navigationPublication", header.get("navigationPublication").deepCopy());
    upstream.set("persistencePublication", header.get("persistencePublication").deepCopy());
    upstream.set("frontendPublication", header.get("frontendPublication").deepCopy());
    // Keep this explicit even though it is also a record component: an entry document is a
    // standalone wire contract, not an accidental Jackson projection of an implementation type.
    document.set("sourceRefs", MAPPER.valueToTree(entry.sourceRefs()));
    return document;
  }

  private static ObjectNode httpEntry(
      org.sourceanalysis.app.analysis.discovery.HttpEntryPoint entry) {
    ObjectNode document = JsonNodeFactory.instance.objectNode();
    document.put("entryId", entry.entryId().value());
    document.put("kind", entry.kind().name());
    document.put("protocol", entry.protocol());
    document.put("method", entry.method());
    ObjectNode methodCondition = document.putObject("methodCondition");
    methodCondition.put("kind", entry.methodCondition().kind().name());
    var methods = methodCondition.putArray("methods");
    entry.methodCondition().methods().forEach(methods::add);
    document.put("route", entry.route());
    var routeParts = document.putArray("routeParts");
    entry.routeParts().forEach(routeParts::add);
    document.put("handlerFqn", entry.handlerFqn());
    document.put("methodKey", entry.methodKey());
    ObjectNode methodRange = document.putObject("methodRange");
    methodRange.put("startOffsetUtf16", entry.methodRange().startOffsetUtf16());
    methodRange.put("lengthUtf16", entry.methodRange().lengthUtf16());
    methodRange.put("startLine", entry.methodRange().startLine());
    methodRange.put("endLine", entry.methodRange().endLine());
    var parameters = document.putArray("parameterNames");
    entry.parameterNames().forEach(parameters::add);
    var excerpts = document.putArray("routeSourceExcerpts");
    for (SourceExcerptV1 excerpt : entry.routeSourceExcerpts()) {
      excerpts.add(sourceExcerpt(excerpt));
    }
    return document;
  }

  /**
   * Mirrors the established source-excerpt wire contract without exposing {@link ImmutableBytes}.
   */
  private static ObjectNode sourceExcerpt(SourceExcerptV1 excerpt) {
    ObjectNode item = JsonNodeFactory.instance.objectNode();
    ObjectNode locator = item.putObject("locator");
    locator.put("fileId", excerpt.locator().fileId().value());
    locator.put("path", excerpt.locator().path());
    locator.put("startByte", excerpt.locator().startByte());
    locator.put("endByteExclusive", excerpt.locator().endByteExclusive());
    locator.put("startLine", excerpt.locator().startLine());
    locator.put("startColumn", excerpt.locator().startColumn());
    locator.put("endLine", excerpt.locator().endLine());
    locator.put("endColumn", excerpt.locator().endColumn());
    item.put("rawUtf8", new String(excerpt.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8));
    item.put("rawUtf8Sha256", excerpt.rawUtf8Sha256().value());
    return item;
  }

  /**
   * Uses an explicit, path-free source-basis form. Entry evidence
   * must retain the selected R0 basis itself, rather than substituting the weaker R0 receipt
   * reference held by its assembled-domain header.
   */
  private static ObjectNode sourceBasisNode(SelectedSourceBasis basis) {
    ObjectNode node = MAPPER.createObjectNode();
    node.put("kind", basis.kind().name());
    node.put("snapshotId", basis.snapshotId().value());
    node.put("effectiveScopeDigest", basis.effectiveScopeDigest().value());
    if (basis.kind() == SelectedSourceBasis.Kind.PREPARED_V1) {
      PreparedSourceReference prepared = basis.preparedSource();
      ObjectNode preparedNode = node.putObject("preparedSource");
      preparedNode.put("sourceVersionId", prepared.sourceVersionId().value());
      preparedNode.set("publication", publicationNode(prepared));
      preparedNode.set("schemaBundleRef", referenceNode(prepared.schemaBundleRef()));
      preparedNode.set("artifactPolicyRegistryRef", policyNode(prepared));
      node.putNull("legacyCapture");
    } else {
      SourceRegistrationReference legacy = basis.legacyCapture();
      ObjectNode legacyNode = node.putObject("legacyCapture");
      legacyNode.put("sourceRegistrationId", legacy.sourceRegistrationId().value());
      legacyNode.put("snapshotId", legacy.snapshotId());
      legacyNode.set("snapshotManifestRef", referenceNode(legacy.snapshotManifestRef()));
      legacyNode.set("captureReceiptRef", referenceNode(legacy.captureReceiptRef()));
      node.putNull("preparedSource");
    }
    return node;
  }

  private static ObjectNode headerDocument(
      EntryEvidenceSet.Header header, SelectedSourceBasis sourceBasis) {
    ObjectNode document = MAPPER.valueToTree(header);
    document.set("sourceBasis", sourceBasisNode(sourceBasis));
    return document;
  }

  private static ObjectNode frontendContextIndexDocument(
      EntryEvidenceSet set, SelectedSourceBasis sourceBasis, boolean semantic) {
    ObjectNode document = headerDocument(set.header(), sourceBasis);
    document.put(semantic ? EntryEvidenceContract.FRONTEND_CONTEXT_COUNT_FIELD
        : EntryEvidenceContract.LEGACY_CONTEXT_COUNT_FIELD, set.frontendPageContextCoverage().size());
    return document;
  }

  private static ObjectNode publicationNode(PreparedSourceReference prepared) {
    var publication = prepared.publication();
    ObjectNode node = MAPPER.createObjectNode();
    node.putObject("address")
        .put("runId", publication.address().runId().value())
        .put("analysisStepKey", publication.address().analysisStepKey().wireValue());
    node.put("analysisStepArtifactRoot", publication.analysisStepArtifactRoot().value());
    node.put("analysisStepReceiptId", publication.analysisStepReceiptId().value());
    node.put("analysisStepReceiptSha256", publication.analysisStepReceiptSha256().value());
    return node;
  }

  private static ObjectNode policyNode(PreparedSourceReference prepared) {
    return MAPPER
        .createObjectNode()
        .put("artifactId", prepared.artifactPolicyRegistryRef().artifactId().value())
        .put("sha256", prepared.artifactPolicyRegistryRef().sha256().value());
  }

  private static ObjectNode referenceNode(ArtifactReference reference) {
    return MAPPER
        .createObjectNode()
        .put("artifactId", reference.artifactId().value())
        .put("sha256", reference.sha256().value());
  }

  private CanonicalModulePayload standalonePayload(
      String fileName, String artifactType, String schemaVersion, ObjectNode document) {
    // Standalone JSON has a self-describing identity. Unlike JSONL coverage, the canonical store
    // verifies these three top-level fields before it admits the module receipt.
    ObjectNode withoutArtifactId = document.deepCopy();
    withoutArtifactId.put("schemaVersion", schemaVersion);
    withoutArtifactId.put("artifactType", artifactType);
    String artifactId =
        modules
                .resolveArtifactPolicy(new ArtifactPolicyKey(artifactType, schemaVersion))
                .artifactIdPrefix()
            + ":"
            + sha256(
                concatenate(
                    frame("canonical-standalone-json-artifact-id-v1"),
                    frame(schemaVersion),
                    frame(artifactType),
                    frame(json.encodeCanonical(withoutArtifactId).copyToByteArray())));
    withoutArtifactId.put("artifactId", artifactId);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        json.encodeCanonical(withoutArtifactId));
  }

  private CanonicalModulePayload frontendContextCoveragePayload(
      EntryEvidenceSet set, ObjectNode headerDocument, String coverageSchema, String producer) {
    StringBuilder content = new StringBuilder();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", coverageSchema);
    header.put("recordType", "HEADER");
    header.put("producer", producer);
    header.set("header", headerDocument.deepCopy());
    appendJsonLine(content, header);
    for (EntryEvidenceSet.FrontendCoverage coverage :
        set.frontendCoverage().stream()
            .sorted(Comparator.comparing(EntryEvidenceSet.FrontendCoverage::requestId, UTF8_ORDER))
            .toList()) {
      ObjectNode line = JsonNodeFactory.instance.objectNode();
      line.put("schemaVersion", coverageSchema);
      line.put("recordType", "REQUEST_COVERAGE");
      line.set("payload", MAPPER.valueToTree(coverage));
      appendJsonLine(content, line);
    }
    for (EntryEvidenceSet.FrontendPageContextCoverage coverage :
        set.frontendPageContextCoverage().stream()
            .sorted(
                Comparator.comparing(
                    EntryEvidenceSet.FrontendPageContextCoverage::contextId, UTF8_ORDER))
            .toList()) {
      ObjectNode line = JsonNodeFactory.instance.objectNode();
      line.put("schemaVersion", coverageSchema);
      line.put("recordType", "PAGE_CONTEXT_COVERAGE");
      line.set("payload", MAPPER.valueToTree(coverage));
      appendJsonLine(content, line);
    }
    return payload(
        COVERAGE_FILE,
        COVERAGE_TYPE,
        coverageSchema,
        CanonicalMediaType.APPLICATION_X_NDJSON,
        ImmutableBytes.copyOf(content.toString().getBytes(StandardCharsets.UTF_8)),
        "canonical-jsonl-artifact-id-v1");
  }

  private void appendJsonLine(StringBuilder content, ObjectNode line) {
    content.append(
        new String(json.encodeCanonical(line).copyToByteArray(), StandardCharsets.UTF_8));
    content.append('\n');
  }

  private CanonicalModulePayload payload(
      String fileName,
      String artifactType,
      String schemaVersion,
      CanonicalMediaType mediaType,
      ImmutableBytes bytes,
      String identityDomain) {
    String prefix =
        modules
            .resolveArtifactPolicy(new ArtifactPolicyKey(artifactType, schemaVersion))
            .artifactIdPrefix();
    ArtifactId artifactId =
        ArtifactId.parse(
            prefix
                + ":"
                + sha256(
                    concatenate(
                        frame(identityDomain),
                        frame(schemaVersion),
                        frame(artifactType),
                        frame(bytes.copyToByteArray()))));
    return new CanonicalModulePayload(
        fileName, artifactType, schemaVersion, artifactId, mediaType, bytes);
  }

  private static void requireBudget(List<CanonicalModulePayload> payloads, EntryEvidenceSet set) {
    long total = 0L;
    for (CanonicalModulePayload payload : payloads) {
      long size = payload.canonicalUtf8().size();
      if (ENTRY_TYPE.equals(payload.artifactType())
          && size > set.header().profile().maxEntryUtf8Bytes()) {
        String fileName = payload.fileName();
        String entryId =
            "entry:"
                + fileName.substring(
                    ENTRY_FILE_PREFIX.length(), fileName.length() - ".json".length());
        throw new CapacityExceededException(
            "ENTRY_EVIDENCE_ENTRY_BYTE_LIMIT_EXCEEDED",
            entryId,
            set.header().profile().maxEntryUtf8Bytes(),
            size);
      }
      total = Math.addExact(total, size);
    }
    if (total > set.header().profile().maxPublicationUtf8Bytes()) {
      throw new CapacityExceededException(
          "ENTRY_EVIDENCE_PUBLICATION_BYTE_LIMIT_EXCEEDED",
          "publication",
          set.header().profile().maxPublicationUtf8Bytes(),
          total);
    }
  }

  private static void requireTechnicalPredecessors(
      AnalysisRunId destinationRun,
      ReopenedAnalysisStepPublication source,
      ReopenedAnalysisStepPublication discovery,
      ReopenedAnalysisStepPublication navigation,
      ReopenedAnalysisStepPublication persistence,
      ReopenedModulePublication frontend,
      ModulePublicationReference frontendReference,
      ArtifactControls frontendControls,
      ArtifactControls backendControls,
      ArtifactControls persistenceControls) {
    if (!frontend.reference().equals(frontendReference)
        || !(frontend.reference().address() instanceof AnalysisStepModuleAddress frontendAddress)
        || frontendAddress.analysisStepKey() != AnalysisStepKey.APPLICATION_DISCOVERY
        || frontendAddress.moduleNumber() != 6
        || !"frontend-http-discovery".equals(frontendAddress.moduleKey())
        || !frontend.receipt().controls().equals(frontendControls)
        || source.reference().address().runId().equals(discovery.reference().address().runId())
        || frontendAddress.runId().equals(source.reference().address().runId())
        || !frontendAddress.runId().equals(discovery.reference().address().runId())
        || frontendAddress.runId().equals(persistence.reference().address().runId())
        || frontendAddress.runId().equals(destinationRun)
        || !discovery.reference().address().runId().equals(navigation.reference().address().runId())
        || persistence.reference().address().runId().equals(source.reference().address().runId())
        || persistence.reference().address().runId().equals(discovery.reference().address().runId())
        || destinationRun.equals(source.reference().address().runId())
        || destinationRun.equals(discovery.reference().address().runId())
        || destinationRun.equals(persistence.reference().address().runId())
        || !discovery.receipt().controls().equals(backendControls)
        || !navigation.receipt().controls().equals(backendControls)
        || !persistence.receipt().controls().equals(persistenceControls)
        || !discovery.receipt().upstreamAnalysisStepReferences().equals(List.of(source.reference()))
        || !navigation
            .receipt()
            .upstreamAnalysisStepReferences()
            .equals(List.of(source.reference(), discovery.reference()))
        || !persistence
            .receipt()
            .upstreamAnalysisStepReferences()
            .equals(List.of(source.reference(), discovery.reference(), navigation.reference()))) {
      throw invalid();
    }
  }

  /**
   * The entry directory may only describe the saved frontend denominator, never a request that a
   * caller constructed beside an otherwise valid module-6 receipt. This also makes a DISABLED index
   * observably empty rather than a vehicle for synthetic unmatched coverage.
   */
  private static void requireFrontendDenominator(EntryEvidenceSet set, FrontendHttpIndex index) {
    if (set.header().frontendStatus() != index.status()
        || !set.header().frontendFiles().equals(index.files())
        || !set.header().frontendDiagnostics().equals(index.diagnostics())) {
      throw invalid();
    }
    Map<String, FrontendHttpRequestRecord> requests = new LinkedHashMap<>();
    for (FrontendHttpRequestRecord request : index.requests()) {
      if (requests.putIfAbsent(request.requestId(), request) != null) {
        throw invalid();
      }
    }
    Map<String, EntryEvidenceSet.FrontendCoverage> coverageByRequest = new LinkedHashMap<>();
    for (EntryEvidenceSet.FrontendCoverage coverage : set.frontendCoverage()) {
      if (coverageByRequest.putIfAbsent(coverage.requestId(), coverage) != null
          || !coverage.request().equals(requests.get(coverage.requestId()))) {
        throw invalid();
      }
    }
    if (!coverageByRequest.keySet().equals(requests.keySet())) throw invalid();
    for (EntryEvidenceSet.Entry entry : set.entries()) {
      if (!usesSavedRequests(entry.frontend().requestUses(), requests)
          || !usesSavedRequests(entry.frontend().candidateRequestUses(), requests)) {
        throw invalid();
      }
    }
  }

  private static void requireFrontendPageContexts(EntryEvidenceSet set, FrontendHttpIndex index) {
    Map<String, FrontendHttpRequestRecord> requests = new HashMap<>();
    index.requests().forEach(request -> requests.put(request.requestId(), request));
    Map<String, EntryEvidenceSet.FrontendCoverage> requestCoverage = new HashMap<>();
    set.frontendCoverage().forEach(coverage -> requestCoverage.put(coverage.requestId(), coverage));
    Map<String, EntryEvidenceSet.FrontendPageContextCoverage> contexts = new HashMap<>();
    Set<String> represented = new HashSet<>();
    for (EntryEvidenceSet.FrontendPageContextCoverage coverage :
        set.frontendPageContextCoverage()) {
      EntryEvidenceSavedInputs.PageContext context = coverage.context();
      if (contexts.put(context.contextId(), coverage) != null
          || coverage.disposition()
              != EntryEvidenceSet.FrontendPageContextCoverage.Disposition.REQUEST_MEMBERSHIP
          || context.requestIds().isEmpty()
          || context.sourceUnits().size() != 1
          || coverage.units().size() != 1) {
        throw invalid();
      }
      FrontendSourceUnits.Unit unit = coverage.units().get(0);
      EntryEvidenceSavedInputs.PageSourceUnit metadata = context.sourceUnits().get(0);
      if (!unit.sourceUnitId().equals(metadata.unitRef())
          || !unit.path().equals(metadata.sourcePath())
          || !unit.sourceSha256().equals(metadata.sourceSha256())
          || !unit.sourceUnitRange().equals(metadata.sourceUnitRange())
          || unit.sourceUnitKind() != metadata.sourceUnitKind()
          || unit.sourceUnitKind() != FrontendWrapperCall.SourceUnitKind.FILE_FALLBACK
          || !unit.path().equals(context.pagePath())
          || !unit.sourceSha256().equals(context.sourceSha256())
          || unit.sourceUnitRange().startOffsetUtf16() != 0
          || unit.sourceUnitRange().startLine() != 1
          || unit.sourceUnitRange().endLine() != lastLine(unit.text())
          || unit.sourceUnitRange().lengthUtf16() != unit.text().length()
          || !sha256(unit.text().getBytes(StandardCharsets.UTF_8)).equals(unit.sourceSha256())
          || !unit.sourceUnitId()
              .equals(
                  pageIdentity(
                      "entry-evidence-page-unit-v1", context.pagePath(), context.sourceSha256()))
          || !context.contextId()
              .equals(
                  pageIdentity(
                      "entry-evidence-page-context-v1",
                      context.pagePath(),
                      context.sourceSha256(),
                      context.instanceKey()))) {
        throw invalid();
      }
      for (String requestId : context.requestIds()) {
        FrontendHttpRequestRecord request = requests.get(requestId);
        EntryEvidenceSet.FrontendCoverage row = requestCoverage.get(requestId);
        if (request == null
            || row == null
            || !represented.add(requestId)
            || !request.pagePath().equals(context.pagePath())
            || !request.sourceSha256().equals(context.sourceSha256())
            || !request.instanceKey().equals(context.instanceKey())
            || (long) request.callRange().startOffsetUtf16() + request.callRange().lengthUtf16()
                > unit.text().length()
            || !row.pageContexts().equals(List.of(context.contextId()))
            || !row.units().contains(unit)) {
          throw invalid();
        }
      }
    }
    for (EntryEvidenceSet.FrontendCoverage row : set.frontendCoverage()) {
      if (!represented.contains(row.requestId())
          && (!row.pageContexts().isEmpty()
              || row.reason() == null
              || !row.includedEntryIds().isEmpty())) {
        throw invalid();
      }
    }
    Map<String, Set<String>> entriesByContext = new HashMap<>();
    for (EntryEvidenceSet.Entry entry : set.entries()) {
      Map<String, EntryEvidenceSavedInputs.PageContext> localContexts = new HashMap<>();
      for (EntryEvidenceSavedInputs.PageContext context : entry.frontend().pageContexts()) {
        EntryEvidenceSet.FrontendPageContextCoverage saved = contexts.get(context.contextId());
        if (saved == null
            || !saved.context().equals(context)
            || !entry.frontend().units().containsAll(saved.units())) {
          throw invalid();
        }
        localContexts.put(context.contextId(), context);
        entriesByContext.computeIfAbsent(context.contextId(), ignored -> new HashSet<>())
            .add(entry.entryId());
      }
      Set<String> usedContexts = new HashSet<>();
      for (EntryEvidenceSet.RequestUse use :
          java.util.stream.Stream.concat(
                  entry.frontend().requestUses().stream(),
                  entry.frontend().candidateRequestUses().stream())
              .toList()) {
        EntryEvidenceSet.FrontendCoverage row = requestCoverage.get(use.request().requestId());
        if (row == null
            || !row.request().equals(use.request())
            || row.resolution() != use.resolution()
            || !row.entryIds().equals(use.candidateEntryIds())
            || !row.pageContexts().equals(use.pageContexts())
            || !Objects.equals(row.reason(), use.reason())
            || !use.sourceUnitIds()
                .equals(row.units().stream().map(FrontendSourceUnits.Unit::sourceUnitId).toList())
            || !entry.frontend().units().containsAll(row.units())
            || !row.entryIds().contains(entry.entryId())) {
          throw invalid();
        }
        usedContexts.addAll(use.pageContexts());
      }
      if (!usedContexts.equals(localContexts.keySet())) {
        throw invalid();
      }
    }
    for (EntryEvidenceSet.FrontendPageContextCoverage coverage : contexts.values()) {
      if (!Set.copyOf(coverage.includedEntryIds())
          .equals(entriesByContext.getOrDefault(coverage.contextId(), Set.of()))) {
        throw invalid();
      }
    }
  }

  private static String pageIdentity(String... values) {
    byte[][] framed = new byte[values.length][];
    for (int i = 0; i < values.length; i++) {
      framed[i] = frame(values[i]);
    }
    return sha256(concatenate(framed));
  }

  private static int lastLine(String text) {
    int line = 1;
    for (int i = 0; i < text.length(); i++) {
      if (text.charAt(i) == '\n'
          || (text.charAt(i) == '\r'
              && (i + 1 == text.length() || text.charAt(i + 1) != '\n'))) {
        line++;
      }
    }
    return line;
  }

  private static boolean usesSavedRequests(
      List<EntryEvidenceSet.RequestUse> uses, Map<String, FrontendHttpRequestRecord> requests) {
    for (EntryEvidenceSet.RequestUse use : uses) {
      if (!use.request().equals(requests.get(use.request().requestId()))) {
        return false;
      }
    }
    return true;
  }


  private static ReopenedAnalysisStepPublication reopen(
      AnalysisStepPublicationReference reference,
      AnalysisStepKey expectedStep,
      CanonicalAnalysisStepArtifactStore store) {
    ReopenedAnalysisStepPublication reopened = store.reopen(reference);
    if (!reopened.reference().equals(reference)
        || reference.address().analysisStepKey() != expectedStep) {
      throw invalid();
    }
    return reopened;
  }

  private static List<ArtifactReference> upstreamPayloadReferences(
      ReopenedAnalysisStepPublication source,
      ReopenedAnalysisStepPublication discovery,
      ReopenedAnalysisStepPublication navigation,
      ReopenedAnalysisStepPublication persistence,
      ReopenedModulePublication frontend) {
    Map<String, ArtifactReference> values = new LinkedHashMap<>();
    java.util.stream.Stream.of(source, discovery, navigation, persistence)
        .flatMap(step -> step.semanticPayloads().stream())
        .forEach(
            payload ->
                putReference(
                    values, payload.descriptor().artifactId(), payload.descriptor().sha256()));
    frontend
        .payloads()
        .forEach(
            payload ->
                putReference(
                    values, payload.descriptor().artifactId(), payload.descriptor().sha256()));
    return values.values().stream()
        .sorted(Comparator.comparing(value -> value.artifactId().value(), UTF8_ORDER))
        .toList();
  }

  private static void putReference(
      Map<String, ArtifactReference> values,
      ArtifactId artifactId,
      org.sourceanalysis.app.artifact.Sha256Digest sha256) {
    ArtifactReference value = new ArtifactReference(artifactId, sha256);
    ArtifactReference prior = values.putIfAbsent(artifactId.value(), value);
    if (prior != null && !prior.equals(value)) {
      throw invalid();
    }
  }

  private static CanonicalAnalysisStepPayload stepPayload(CanonicalModulePayload payload) {
    return new CanonicalAnalysisStepPayload(
        payload.fileName(),
        payload.artifactType(),
        payload.schemaVersion(),
        payload.artifactId(),
        payload.mediaType(),
        payload.canonicalUtf8());
  }

  public static String entryFileName(String entryId) {
    return EntryEvidenceContract.entryFileName(entryId);
  }

  /**
   * A resource failure that callers can report without manufacturing a successful Step05 receipt.
   */
  public static final class CapacityExceededException extends IllegalArgumentException {
    private final String code;
    private final String subject;
    private final long limit;
    private final long actual;

    private CapacityExceededException(String code, String subject, long limit, long actual) {
      super(code);
      this.code = code;
      this.subject = subject;
      this.limit = limit;
      this.actual = actual;
    }

    public String code() {
      return code;
    }

    public String subject() {
      return subject;
    }

    public long limit() {
      return limit;
    }

    public long actual() {
      return actual;
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ENTRY_EVIDENCE_PUBLICATION_INVALID");
  }

  private static IllegalArgumentException invalid(Throwable cause) {
    return new IllegalArgumentException("ENTRY_EVIDENCE_PUBLICATION_INVALID", cause);
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  private static byte[] concatenate(byte[]... values) {
    int size = 0;
    for (byte[] value : values) size = Math.addExact(size, value.length);
    ByteBuffer bytes = ByteBuffer.allocate(size);
    for (byte[] value : values) bytes.put(value);
    return bytes.array();
  }

  private static int compareUtf8(String first, String second) {
    return java.util.Arrays.compareUnsigned(
        first.getBytes(StandardCharsets.UTF_8), second.getBytes(StandardCharsets.UTF_8));
  }
}
