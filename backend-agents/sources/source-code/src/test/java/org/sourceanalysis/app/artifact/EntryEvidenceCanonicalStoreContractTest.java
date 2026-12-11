package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.material.publish.CodeReadingMaterialReader;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceReader;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseExecutionPreparation;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** RED contracts for the variable, self-contained Step 05 entry-evidence publication. */
class EntryEvidenceCanonicalStoreContractTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final AnalysisRunId RUN_ID = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));

  @TempDir Path temporaryDirectory;

  private static volatile Object allocationResult;

  @Test
  void oneEntryValidationPassDoesNotAllocateThreeCompleteCanonicalParses() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    String entryId = entryIds(1).get(0);
    CanonicalModulePayload entry = entryWithBody(
        json, policies, entryId,
        "public void loadOrders() { /* " + "neutral saved source line\n".repeat(8192)
            + " */ support.load(); }");
    ModuleInstallRequest request = request(
        new AnalysisStepModuleAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
        controls(policies),
        List.of(entry, indexPayload(json, policies, List.of(entryId)), coveragePayload(json, policies, false)));
    var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    assertThat(threads.isThreadAllocatedMemorySupported())
        .as("the explicit HotSpot Java 17 test toolchain must support allocation counting")
        .isTrue();
    boolean wasEnabled = threads.isThreadAllocatedMemoryEnabled();
    threads.setThreadAllocatedMemoryEnabled(true);
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      AtomicCanonicalPublicationEngine engine = new AtomicCanonicalPublicationEngine(
          (FileSystemRunStoreHandle) handle, json, policies,
          new ArtifactStoreLimits(3, 16 * 1024 * 1024, 32 * 1024 * 1024, 16));
      ObjectNode withoutId = ((ObjectNode) json.parseCanonical(entry.canonicalUtf8())).deepCopy();
      withoutId.remove("artifactId");
      // Warm the actual validator and its indispensable parse and standalone-ID encoding.
      // Volatile results prevent unused values; no GC, timing or production spy is involved.
      for (int i = 0; i < 8; i++) {
        allocationResult = json.parseCanonical(entry.canonicalUtf8());
        allocationResult = json.encodeCanonical(withoutId);
        allocationResult = validateEntryRequest(engine, request);
        allocationResult = validateWithTwoExtraEntryParses(engine, request, json, entry.canonicalUtf8());
      }
      long singleParse = minimumThreadAllocation(threads, () -> json.parseCanonical(entry.canonicalUtf8()));
      long standaloneEncoding = minimumThreadAllocation(threads, () -> json.encodeCanonical(withoutId));
      long validation = minimumThreadAllocation(threads, () -> validateEntryRequest(engine, request));
      long threeParseControl = minimumThreadAllocation(threads,
          () -> validateWithTwoExtraEntryParses(engine, request, json, entry.canonicalUtf8()));
      // The ID must still encode the entry independently. Prove the allowance cannot hide
      // two additional complete entry parses by measuring that control against the same budget.
      long allocationBudget = standaloneEncoding + (long) Math.ceil(singleParse * 2.75) + 128 * 1024;
      assertThat(validation)
          .as("validation %s B; parse %s B; standalone encoding %s B; budget %s B",
              validation, singleParse, standaloneEncoding, allocationBudget)
          .isLessThan(allocationBudget);
      assertThat(threeParseControl)
          .as("validation plus two complete entry parses must exceed the same %s B budget", allocationBudget)
          .isGreaterThanOrEqualTo(allocationBudget);
    } finally {
      allocationResult = null;
      threads.setThreadAllocatedMemoryEnabled(wasEnabled);
    }
  }

  @Test
  void separateEntryValidationPassesRecheckFilenameIndexAndCanonicalBytes() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    List<String> ids = entryIds(2);
    AnalysisStepModuleAddress address =
        new AnalysisStepModuleAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence");
    CanonicalModulePayload first = entryWithBody(
        json, policies, ids.get(0), "public void loadOrders() { support.first(); }");
    CanonicalModulePayload changed = entryWithBody(
        json, policies, ids.get(0), "public void loadOrders() { support.changed(); }");
    CanonicalModulePayload index = indexPayload(json, policies, List.of(ids.get(0)));
    CanonicalModulePayload coverage = coveragePayload(json, policies, false);
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      AtomicCanonicalPublicationEngine engine = new AtomicCanonicalPublicationEngine(
          (FileSystemRunStoreHandle) handle, json, policies,
          new ArtifactStoreLimits(3, 16 * 1024 * 1024, 32 * 1024 * 1024, 16));
      // Reusing a filename in another pass must not reuse its old parsed document or ID.
      assertThat(validateEntryRequest(engine, request(address, controls(policies), List.of(first, index, coverage))))
          .isNotNull();
      assertThat(validateEntryRequest(engine, request(address, controls(policies), List.of(changed, index, coverage))))
          .isNotNull();

      CanonicalModulePayload wrongFile = entryPayload(json, policies, ids.get(1), ids.get(0));
      assertThatThrownBy(() -> validateEntryRequest(engine,
              request(address, controls(policies), List.of(wrongFile, index, coverage))))
          .isInstanceOf(ArtifactStoreException.class).hasMessage("MODULE_INSTALL_REQUEST_INVALID");
      assertThatThrownBy(() -> validateEntryRequest(engine,
              request(address, controls(policies),
                  List.of(changed, indexPayload(json, policies, List.of(ids.get(1))), coverage))))
          .isInstanceOf(ArtifactStoreException.class).hasMessage("MODULE_INSTALL_REQUEST_INVALID");

      byte[] canonical = changed.canonicalUtf8().copyToByteArray();
      byte[] noncanonical = java.util.Arrays.copyOf(canonical, canonical.length + 1);
      noncanonical[canonical.length] = ' ';
      CanonicalModulePayload changedBytes = new CanonicalModulePayload(changed.fileName(),
          changed.artifactType(), changed.schemaVersion(), changed.artifactId(), changed.mediaType(),
          ImmutableBytes.copyOf(noncanonical));
      assertThatThrownBy(() -> validateEntryRequest(engine,
              request(address, controls(policies), List.of(changedBytes, index, coverage))))
          .isInstanceOf(ArtifactStoreException.class).hasMessage("MODULE_PAYLOAD_NOT_CANONICAL");

      ObjectNode malformedIndexBody = (ObjectNode) json.parseCanonical(index.canonicalUtf8());
      malformedIndexBody.remove("artifactId");
      malformedIndexBody.put("entries", "not-an-array");
      CanonicalModulePayload malformedIndex = standalonePayload(json, policies, index.fileName(),
          index.artifactType(), index.schemaVersion(), "entry-evidence-index", malformedIndexBody);
      assertThatThrownBy(() -> validateEntryRequest(engine,
              request(address, controls(policies), List.of(changed, malformedIndex, coverage))))
          .isInstanceOf(ArtifactStoreException.class).hasMessage("MODULE_INSTALL_REQUEST_INVALID");
      byte[] coverageBytes = coverage.canonicalUtf8().copyToByteArray();
      byte[] malformedCoverageBytes = java.util.Arrays.copyOf(coverageBytes, coverageBytes.length + 1);
      malformedCoverageBytes[coverageBytes.length] = ' ';
      CanonicalModulePayload malformedCoverage = new CanonicalModulePayload(coverage.fileName(),
          coverage.artifactType(), coverage.schemaVersion(), coverage.artifactId(), coverage.mediaType(),
          ImmutableBytes.copyOf(malformedCoverageBytes));
      assertThatThrownBy(() -> validateEntryRequest(engine,
              request(address, controls(policies), List.of(changed, malformedIndex, malformedCoverage))))
          .as("individual payload canonical errors still precede index-set structure errors")
          .isInstanceOf(ArtifactStoreException.class).hasMessage("MODULE_PAYLOAD_NOT_CANONICAL");
      assertThat(validateEntryRequest(engine, request(address, controls(policies), List.of(changed, index, coverage))))
          .as("a rejected independent pass must not poison the next valid pass")
          .isNotNull();
      assertThat(receiptFiles(temporaryDirectory)).isEmpty();
    }
  }

  private static CanonicalModulePayload entryWithBody(CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies, String entryId, String bodyText) {
    ObjectNode body = (ObjectNode) json.parseCanonical(entryPayload(json, policies, entryId, entryId).canonicalUtf8());
    body.remove("artifactId");
    ((ObjectNode) body.path("java").path("methods").get(0)).put("body", bodyText);
    return standalonePayload(json, policies, entryFileName(entryId), "ENTRY_EVIDENCE",
        "entry-evidence-v1", "entry-evidence", body);
  }

  private static Object validateEntryRequest(AtomicCanonicalPublicationEngine engine,
      ModuleInstallRequest request) throws Exception {
    Method method = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
        "validateInstallRequest", ModuleInstallRequest.class);
    method.setAccessible(true);
    try {
      return method.invoke(engine, request);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      if (failure.getCause() instanceof Error cause) throw cause;
      throw failure;
    }
  }

  private static Object validateWithTwoExtraEntryParses(
      AtomicCanonicalPublicationEngine engine, ModuleInstallRequest request,
      CanonicalJsonCodec json, ImmutableBytes entry) throws Exception {
    Object result = validateEntryRequest(engine, request);
    allocationResult = json.parseCanonical(entry);
    allocationResult = json.parseCanonical(entry);
    return result;
  }

  private static long minimumThreadAllocation(com.sun.management.ThreadMXBean threads,
      AllocatingAction action) throws Exception {
    long threadId = Thread.currentThread().getId();
    long minimum = Long.MAX_VALUE;
    for (int i = 0; i < 5; i++) {
      long before = threads.getThreadAllocatedBytes(threadId);
      allocationResult = action.run();
      minimum = Math.min(minimum, threads.getThreadAllocatedBytes(threadId) - before);
    }
    assertThat(minimum).isPositive();
    return minimum;
  }

  @FunctionalInterface
  private interface AllocatingAction {
    Object run() throws Exception;
  }

  @Test
  void installsAndReopensSixtyFiveFlatEntryFilesWithExactIndexAndCoverageSet() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    List<String> entryIds = entryIds(65);
    List<CanonicalModulePayload> payloads = entryEvidencePayloads(json, policies, entryIds);
    ArtifactControls controls = controls(policies);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 67);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 67);
      ModuleInstallRequest moduleRequest =
          request(
              new AnalysisStepModuleAddress(
                  RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
              controls,
              payloads);

      InstalledModulePublication module = modules.install(moduleRequest);
      assertThat(module.artifactDescriptors())
          .extracting(ArtifactDescriptor::fileName)
          .containsExactlyElementsOf(
              payloads.stream().map(CanonicalModulePayload::fileName).toList());

      ReopenedModulePublication reopened = modules.reopen(module.reference());
      assertThat(reopened.payloads()).hasSize(67);
      assertThat(reopened.payloads())
          .filteredOn(
              payload -> payload.descriptor().fileName().matches("entry-[0-9a-f]{64}\\.json"))
          .allSatisfy(
              payload -> {
                String entryId = payloadEntryId(payload);
                assertThat(payload.descriptor().fileName())
                    .isEqualTo("entry-" + entryId.substring("entry:".length()) + ".json");
              });
      assertThat(
              JSON.readTree(reopened.payloads().get(2).canonicalUtf8().copyToByteArray())
                  .path("java")
                  .path("supportingSources"))
          .isEqualTo(
              JSON.readTree(payloads.get(2).canonicalUtf8().copyToByteArray())
                  .path("java")
                  .path("supportingSources"));
      assertThat(
              JSON.readTree(reopened.payloads().get(2).canonicalUtf8().copyToByteArray())
                  .path("java")
                  .path("technicalEnhancements"))
          .isEqualTo(
              JSON.readTree(payloads.get(2).canonicalUtf8().copyToByteArray())
                  .path("java")
                  .path("technicalEnhancements"));
      JsonNode failedEntry =
          JSON.readTree(reopened.payloads().get(64).canonicalUtf8().copyToByteArray());
      assertThat(failedEntry.path("entryId").asText()).isEqualTo(entryIds.get(64));
      assertThat(failedEntry.path("assemblyStatus").asText()).isEqualTo("NOT_ASSEMBLED");
      assertThat(failedEntry.path("limitations").findValuesAsText("code"))
          .containsExactly("JDT_QUERY_FAILED");
      String coverage =
          new String(
              reopened.payloads().get(66).canonicalUtf8().copyToByteArray(),
              StandardCharsets.UTF_8);
      assertThat(coverage)
          .contains(
              "request:unmatched",
              "/orders/unmatched",
              "getQueryParams",
              "request:ambiguous",
              "candidateEntryIds");
      JsonNode firstEntry =
          JSON.readTree(reopened.payloads().get(0).canonicalUtf8().copyToByteArray());
      assertThat(firstEntry.path("java").path("methods").get(0).path("body").asText())
          .contains("public void loadOrders");
      assertThat(firstEntry.path("java").path("supportingSources").get(0).path("content").asText())
          .contains("Support");
      assertThat(firstEntry.path("persistence").path("resources").get(0).path("content").asText())
          .contains("<select id=\"list\">");
      assertThat(
              firstEntry
                  .path("persistence")
                  .path("sqlAnalyses")
                  .get(0)
                  .path("orderBy")
                  .get(0)
                  .path("direction")
                  .asText())
          .isEqualTo("DESC");

      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1'),
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      InstalledAnalysisStepPublication step = steps.install(stepRequest);
      assertThat(steps.reopen(step.reference()).semanticPayloads()).hasSize(67);
      EntryEvidenceReader reader = new EntryEvidenceReader(modules, steps);
      EntryEvidenceReader.EntryDocument first = reader.read(step.reference(), entryIds.get(0));
      assertThat(first.entryId()).isEqualTo(entryIds.get(0));
      assertThat(new String(first.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8))
          .contains("method:shared", "supportingSources", "technicalEnhancements");
      assertThatThrownBy(() -> reader.read(step.reference(), entryIds.get(0) + "/../other"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      assertThatThrownBy(() -> reader.read(step.reference(), "entry:" + "f".repeat(64)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      // The historical Packet reader must reject this new material before any Step07 model work.
      assertThatThrownBy(() -> new CodeReadingMaterialReader(steps).reopen(step.reference()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("CODE_READING_MATERIAL_SET_INVALID");
    }
  }

  @Test
  void configuredEntryEvidenceV2StoresAcceptSixtyThreeEntriesAndFreshReaderReopens()
      throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry payloadPolicies = entryEvidencePolicies(json);
    List<String> entryIds = entryIds(63);
    List<CanonicalModulePayload> payloads =
        entryEvidencePayloads(json, payloadPolicies, entryIds);
    Path runStore = temporaryDirectory.resolve("configured-entry-evidence-v2-store");
    Files.createDirectory(runStore);
    Path policySet = writeConfiguredCapacityPolicySet();
    Path configuration =
        writeConfiguredCapacityConfiguration(runStore, policySet, true, 63);

    AnalysisStepPublicationReference publication;
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(runStore)) {
      ConfiguredStores stores =
          configuredStores(
              configuration, handle, AnalysisRunRequest.MaterialProduct.ENTRY_EVIDENCE_V2);
      ArtifactControls controls = controls(stores.policyReference());
      InstalledModulePublication module =
          stores
              .modules()
              .install(
                  request(
                      new AnalysisStepModuleAddress(
                          RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                      controls,
                      payloads));
      assertThat(module.artifactDescriptors()).hasSize(65);

      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1'),
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      publication = stores.steps().install(stepRequest).reference();
      assertThat(stores.steps().reopen(publication).semanticPayloads()).hasSize(65);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(runStore)) {
      ConfiguredStores stores =
          configuredStores(
              configuration, handle, AnalysisRunRequest.MaterialProduct.ENTRY_EVIDENCE_V2);
      EntryEvidenceReader.Directory reopened =
          new EntryEvidenceReader(stores.modules(), stores.steps()).reopen(publication);
      assertThat(reopened.entries())
          .extracting(EntryEvidenceReader.EntryDocument::entryId)
          .containsExactlyElementsOf(entryIds);
      assertThat(new EntryEvidenceReader(stores.modules(), stores.steps())
              .read(publication, entryIds.get(62))
              .entryId())
          .isEqualTo(entryIds.get(62));
    }
  }

  @Test
  void configuredLegacyMaterialStoresRejectSixtyFivePayloads() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry payloadPolicies = entryEvidencePolicies(json);
    List<CanonicalModulePayload> payloads =
        entryEvidencePayloads(json, payloadPolicies, entryIds(63));
    Path runStore = temporaryDirectory.resolve("configured-legacy-material-store");
    Files.createDirectory(runStore);
    Path policySet = writeConfiguredCapacityPolicySet();
    Path configuration =
        writeConfiguredCapacityConfiguration(runStore, policySet, false, 0);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(runStore)) {
      ConfiguredStores stores = configuredLegacyStores(configuration, handle);
      ArtifactControls controls = controls(stores.policyReference());
      assertThat(payloads).hasSize(65);
      assertThatThrownBy(
              () ->
                  stores
                      .modules()
                      .install(
                          request(
                              new AnalysisStepModuleAddress(
                                  RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                              controls,
                              payloads)))
          .isInstanceOf(ArtifactStoreException.class)
          .hasMessage("MODULE_INSTALL_REQUEST_INVALID");
    }
  }

  @Test
  void reopensEntryEvidenceAfterMovingTheWholeRunStoreRoot() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    List<String> entryIds = entryIds(2);
    String entryId = entryIds.get(0);
    List<CanonicalModulePayload> payloads = entryEvidencePayloads(json, policies, entryIds);
    Path originalRoot = temporaryDirectory.resolve("store-before-relocation");
    Path relocatedRoot = temporaryDirectory.resolve("store-after-relocation");
    Files.createDirectory(originalRoot);

    AnalysisStepPublicationReference stepReference;
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(originalRoot)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 5);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 5);
      AnalysisStepModuleAddress moduleAddress =
          new AnalysisStepModuleAddress(
              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence");
      InstalledModulePublication module =
          modules.install(request(moduleAddress, controls, payloads));
      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1'),
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      stepReference = steps.install(stepRequest).reference();
    }

    Files.move(originalRoot, relocatedRoot);

    try (RunStoreHandle movedHandle = RunStoreBootstrap.open(relocatedRoot)) {
      EntryEvidenceReader reader =
          new EntryEvidenceReader(
              moduleStore(movedHandle, json, policies, 5),
              stepStore(movedHandle, json, policies, 5));
      EntryEvidenceReader.Directory directory = reader.reopen(stepReference);
      EntryEvidenceReader.EntryDocument entry = reader.read(stepReference, entryId);

      assertThat(directory.entries())
          .extracting(EntryEvidenceReader.EntryDocument::entryId)
          .containsExactlyElementsOf(entryIds);
      assertThat(entry.canonicalJson().copyToByteArray())
          .asString(StandardCharsets.UTF_8)
          .contains(entryId, "loadOrders", "sourceRefs");
      assertThat(directory.frontendCoverageCanonicalJsonl().copyToByteArray())
          .asString(StandardCharsets.UTF_8)
          .contains("request:unmatched", "/orders/unmatched", "getQueryParams");
    }
  }

  @Test
  void rejectsMismatchedEntryIdentityExtraFilesAndPathEscapeWithoutInstallingAReceipt()
      throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    List<String> entryIds = entryIds(2);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 8);
      List<CanonicalModulePayload> valid = entryEvidencePayloads(json, policies, entryIds);
      String extraEntryId = entryIds(3).get(2);
      List<CanonicalModulePayload> extra =
          List.of(
              valid.get(0),
              valid.get(1),
              entryPayload(json, policies, extraEntryId, extraEntryId),
              valid.get(2),
              valid.get(3));
      assertThatThrownBy(
              () ->
                  modules.install(
                      request(
                          new AnalysisStepModuleAddress(
                              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                          controls,
                          extra)))
          .isInstanceOf(ArtifactStoreException.class);

      CanonicalModulePayload mismatchedFirst =
          entryPayload(json, policies, entryIds.get(1), entryIds.get(0));
      CanonicalModulePayload mismatchedSecond =
          entryPayload(json, policies, entryIds.get(0), entryIds.get(1));
      assertThatThrownBy(
              () ->
                  modules.install(
                      request(
                          new AnalysisStepModuleAddress(
                              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                          controls,
                          List.of(
                              mismatchedFirst,
                              mismatchedSecond,
                              indexPayload(json, policies, entryIds),
                              coveragePayload(json, policies)))))
          .isInstanceOf(ArtifactStoreException.class);

      CanonicalModulePayload escaped =
          entryPayloadWithFileName(
              json, policies, entryIds.get(0), "frontend-coverage.jsonl/../entry-escape.json");
      assertThatThrownBy(
              () ->
                  modules.install(
                      request(
                          new AnalysisStepModuleAddress(
                              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                          controls,
                          List.of(
                              entryPayload(json, policies, entryIds.get(1), entryIds.get(1)),
                              indexPayload(json, policies, entryIds),
                              coveragePayload(json, policies),
                              escaped))))
          .isInstanceOf(ArtifactStoreException.class);
      assertThat(receiptFiles(temporaryDirectory)).isEmpty();
    }
  }

  @Test
  void rejectsCapacityFailureWithoutInstallingAFalseSuccessfulCollection() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    List<CanonicalModulePayload> payloads = entryEvidencePayloads(json, policies, entryIds(65));
    ArtifactControls controls = controls(policies);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(
              handle, json, policies, new ArtifactStoreLimits(67, 512, 512, 128));
      assertThatThrownBy(
              () ->
                  modules.install(
                      request(
                          new AnalysisStepModuleAddress(
                              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                          controls,
                          payloads)))
          .isInstanceOf(ArtifactStoreException.class);
      assertThat(receiptFiles(temporaryDirectory)).isEmpty();
    }
  }

  @Test
  void installsAndReopensAnEmptyBackendDenominatorWithFrontendCoverageOnly() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    List<CanonicalModulePayload> payloads = entryEvidencePayloads(json, policies, List.of());

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 4);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 4);
      AnalysisStepModuleAddress address =
          new AnalysisStepModuleAddress(
              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence");
      InstalledModulePublication module = modules.install(request(address, controls, payloads));
      assertThat(module.artifactDescriptors())
          .extracting(ArtifactDescriptor::fileName)
          .containsExactly("entry-evidence-index.json", "frontend-coverage.jsonl");

      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1'),
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      InstalledAnalysisStepPublication step = steps.install(stepRequest);
      assertThat(steps.reopen(step.reference()).semanticPayloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly("entry-evidence-index.json", "frontend-coverage.jsonl");
      assertThat(
              JSON.readTree(
                      steps
                          .reopen(step.reference())
                          .semanticPayloads()
                          .get(0)
                          .canonicalUtf8()
                          .copyToByteArray())
                  .path("entries"))
          .isEmpty();
    }
  }

  @Test
  void installsAndReopensAnEntryWhoseHexIdentitySortsAfterTheIndexFile() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    String fEntryId = "entry:" + "f".repeat(64);
    List<CanonicalModulePayload> payloads =
        entryEvidencePayloads(json, policies, List.of(fEntryId)).stream()
            .sorted(Comparator.comparing(CanonicalModulePayload::fileName))
            .toList();

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 4);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 4);
      AnalysisStepModuleAddress address =
          new AnalysisStepModuleAddress(
              RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence");
      InstalledModulePublication module = modules.install(request(address, controls, payloads));
      assertThat(module.artifactDescriptors())
          .extracting(ArtifactDescriptor::fileName)
          .containsExactly(
              "entry-evidence-index.json",
              "entry-" + "f".repeat(64) + ".json",
              "frontend-coverage.jsonl");

      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1'),
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      InstalledAnalysisStepPublication step = steps.install(stepRequest);
      assertThat(steps.reopen(step.reference()).semanticPayloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly(
              "entry-evidence-index.json",
              "entry-" + "f".repeat(64) + ".json",
              "frontend-coverage.jsonl");
    }
  }

  @Test
  void ontologyMaterialAdapterRequiresIndependentBasisAndReopensTheRealDirectory() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    List<String> entryIds = entryIds(2);
    AnalysisStepPublicationReference r0 =
        upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = preparedBasis(r0, 'f');
    List<CanonicalModulePayload> payloads =
        withSelectedBasis(json, policies, entryEvidencePayloads(json, policies, entryIds), basis);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 5);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 5);
      InstalledModulePublication module =
          modules.install(request(
              new AnalysisStepModuleAddress(
                  RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
              controls, payloads));
      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(r0, upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls, ModuleCompletionStatus.SUCCEEDED, List.of(),
              payloads.stream().map(EntryEvidenceCanonicalStoreContractTest::stepPayload).toList(),
              null);
      AnalysisStepPublicationReference step = steps.install(stepRequest).reference();
      OntologyMaterialInput input = new OntologyMaterialInput(
          step, RUN_ID, basis, controls, EntryEvidenceContract.ENTRY_SCHEMA);
      OntologyMaterialAdapter adapter = new OntologyMaterialAdapter(modules, steps, () -> basis);
      OntologyEvidenceCorpus corpus = adapter.reopen(input);

      assertThat(corpus.entries()).containsOnlyKeys(entryIds.toArray(String[]::new));
      assertThat(corpus.entry(entryIds.get(0)).path("entryId").asText()).isEqualTo(entryIds.get(0));
      assertThat(steps.reopen(step).semanticPayloads().stream()
          .filter(payload -> payload.descriptor().fileName().equals("frontend-coverage.jsonl"))
          .findFirst().orElseThrow().canonicalUtf8().copyToByteArray())
          .asString(StandardCharsets.UTF_8).contains("CANDIDATES", "candidateEntryIds");

      assertThatThrownBy(() -> new OntologyMaterialAdapter(
          modules, steps, () -> preparedBasis(r0, '0')).reopen(input))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void ontologyMaterialAdapterRetainsExactDirectoryIndexAndEveryCoverageRecord()
      throws Exception {
    OntologyFixture fixture = reopenOntologyFixture();
    ObjectNode provenance = fixture.corpus().provenance();

    assertThat(provenance.has("entryDirectory"))
        .as("ontology provenance must retain the original entry directory")
        .isTrue();
    assertThat(provenance.has("frontendCoverage"))
        .as("ontology provenance must retain all frontend coverage records")
        .isTrue();
    assertThat(provenance.get("entryDirectory")).isEqualTo(fixture.expectedIndex());
    assertThat(provenance.get("frontendCoverage")).isEqualTo(fixture.expectedCoverage());
    assertThat(provenance.get("frontendCoverage").get(0).path("recordType").asText())
        .isEqualTo("HEADER");
    assertThat(
            provenance.get("frontendCoverage").get(1).path("payload").path("requestId").asText())
        .isEqualTo("request:unmatched");
    assertThat(
            provenance.get("frontendCoverage").get(2).path("payload").path("requestId").asText())
        .isEqualTo("request:ambiguous");

    assertThat(fixture.corpus().entries())
        .containsOnlyKeys(fixture.entryIds().toArray(String[]::new));
    for (String entryId : fixture.entryIds()) {
      assertThat(fixture.corpus().entry(entryId).path("coverage").path("frontend").asText())
          .as("backend entry %s must survive without a frontend match", entryId)
          .isEqualTo("UNMATCHED");
    }
  }

  @Test
  void ontologyMaterialAdapterRetainedOriginalMaterialIsDefensiveThroughProvenance()
      throws Exception {
    OntologyFixture fixture = reopenOntologyFixture();
    ObjectNode before = fixture.corpus().provenance();
    assertThat(before.has("entryDirectory")).isTrue();
    assertThat(before.has("frontendCoverage")).isTrue();

    ObjectNode returned = fixture.corpus().provenance();
    ((ObjectNode) returned.get("entryDirectory")).put("schemaVersion", "tampered");
    ((ObjectNode) returned.get("entryDirectory").get("entries").get(0))
        .put("entryId", "tampered");
    ((ObjectNode) returned.get("frontendCoverage").get(1).get("payload"))
        .put("requestId", "request:tampered");

    assertThat(fixture.corpus().provenance()).isEqualTo(before);
  }

  @Test
  void authenticatedCorpusKeepsNoWholeEntryTreesAndPreservesPublicEquality() throws Exception {
    OriginalOwnerCase fixture = originalOwnerCase();
    OntologyEvidenceCorpus corpus = fixture.nativeCorpus();
    OntologyEvidenceCorpus control = fixture.legacyCorpus();
    assertThat(corpus.entries()).isEqualTo(control.entries());
    assertThat(corpus.provenance()).isEqualTo(control.provenance());
    for (String id : corpus.entryIds()) {
      assertThat(corpus.entry(id)).isEqualTo(control.entry(id));
    }

    String id = corpus.entryIds().iterator().next();
    ObjectNode same = (ObjectNode) corpus.entry(id);
    ObjectNode numericVariant = same.deepCopy();
    ObjectNode profile = (ObjectNode) numericVariant.path("header").path("profile");
    assertThat(profile.path("maxEntries").isInt()).isTrue();
    profile.put("maxEntries", profile.path("maxEntries").longValue());
    assertThat(new CanonicalJsonCodec().encodeCanonical(numericVariant))
        .isEqualTo(new CanonicalJsonCodec().encodeCanonical(same));
    assertThat(corpus.hasExactEntry(id, same)).isTrue();
    assertThat(corpus.hasExactEntry(id, numericVariant)).isFalse();

    ((ObjectNode) corpus.entry(id)).put("callerMutation", true);
    ((ObjectNode) corpus.entries().get(id)).put("callerMutation", true);
    corpus.provenance().put("callerMutation", true);
    assertThat(corpus.entry(id)).isEqualTo(control.entry(id));
    assertThat(corpus.provenance()).isEqualTo(control.provenance());

    List<String> retainedTrees = new ArrayList<>();
    for (Field field : OntologyEvidenceCorpus.class.getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers())) continue;
      field.setAccessible(true);
      Object value = field.get(corpus);
      if (!(value instanceof Map<?, ?> map)) continue;
      for (String entryId : corpus.entryIds()) {
        Object retained = map.get(entryId);
        if (retained instanceof JsonNode) retainedTrees.add(field.getName() + ":" + entryId);
      }
    }
    assertThat(retainedTrees)
        .as("authenticated corpus retains canonical entry bytes rather than original JSON trees")
        .isEmpty();
  }

  @Test
  void authenticatedPreparationKeepsNoOriginalTreesAndMatchesLegacyMaterialAndManifest()
      throws Exception {
    OriginalOwnerCase fixture = originalOwnerCase();
    OntologyUseExecutionPreparation.Prepared actual = fixture.actual();
    OntologyUseExecutionPreparation.Prepared control = fixture.control();
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    assertThat(actual.materials().input()).isEqualTo(control.materials().input());
    assertThat(actual.materials().organizationReceipt())
        .isEqualTo(control.materials().organizationReceipt());
    assertThat(actual.materials().sourceMap()).isEqualTo(control.materials().sourceMap());
    assertThat(codec.encodeCanonical(actual.materials().sourceMap()))
        .isEqualTo(codec.encodeCanonical(control.materials().sourceMap()));
    assertThat(actual.materials().sourceMapSha256())
        .isEqualTo(control.materials().sourceMapSha256());
    assertThat(actual.materials().organizationReceiptSha256())
        .isEqualTo(control.materials().organizationReceiptSha256());
    assertThat(actual.manifest().materialFingerprint())
        .isEqualTo(control.manifest().materialFingerprint());
    assertThat(actual.manifest().canonicalJson()).isEqualTo(control.manifest().canonicalJson());
    assertThat(actual.manifest().storageCanonicalJson())
        .isEqualTo(control.manifest().storageCanonicalJson());
    assertThat(actual.manifest().tasks().stream().map(task -> task.taskRef()).toList())
        .isEqualTo(control.manifest().tasks().stream().map(task -> task.taskRef()).toList());

    ObjectNode returned = actual.materials().sourceMap();
    ((ObjectNode) returned.path("originalEntries").get(0).path("originalEvidence"))
        .put("callerMutation", true);
    actual.materials().input().put("callerMutation", true);
    actual.materials().organizationReceipt().put("callerMutation", true);
    assertThat(actual.materials().sourceMap()).isEqualTo(control.materials().sourceMap());
    assertThat(actual.materials().input()).isEqualTo(control.materials().input());
    assertThat(actual.materials().organizationReceipt())
        .isEqualTo(control.materials().organizationReceipt());

    Field sourceMap = actual.materials().getClass().getDeclaredField("sourceMap");
    sourceMap.setAccessible(true);
    ObjectNode internal = (ObjectNode) sourceMap.get(actual.materials());
    for (JsonNode row : internal.path("originalEntries")) {
      assertThat(row.has("originalEvidence"))
          .as("authenticated prepared metadata must not retain parsed original trees")
          .isFalse();
    }
  }

  private OriginalOwnerCase originalOwnerCase() throws Exception {
    OntologyEvidenceCorpus nativeCorpus = reopenOntologyFixture().corpus();
    OntologyEvidenceCorpus legacyCorpus = new OntologyEvidenceCorpus(
        nativeCorpus.sourceKey(), nativeCorpus.entries(), nativeCorpus.provenance());
    OntologyProfile profile = new OntologyProfile(
        Set.of(), false, Set.of(), 1, 20, 1, 20, 1_000_000, 1_000_000);
    return new OriginalOwnerCase(nativeCorpus, legacyCorpus,
        OntologyUseExecutionPreparation.prepareSourceAlignedV2(nativeCorpus, profile, null),
        OntologyUseExecutionPreparation.prepareSourceAlignedV2(legacyCorpus, profile, null));
  }

  private record OriginalOwnerCase(
      OntologyEvidenceCorpus nativeCorpus,
      OntologyEvidenceCorpus legacyCorpus,
      OntologyUseExecutionPreparation.Prepared actual,
      OntologyUseExecutionPreparation.Prepared control) {}

  private OntologyFixture reopenOntologyFixture() throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies = entryEvidencePolicies(json);
    ArtifactControls controls = controls(policies);
    List<String> entryIds = entryIds(2);
    AnalysisStepPublicationReference r0 =
        upstreamReference(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = preparedBasis(r0, 'f');
    List<CanonicalModulePayload> payloads =
        withSelectedBasis(json, policies, entryEvidencePayloads(json, policies, entryIds), basis);
    ObjectNode expectedIndex = parseIndexPayload(payloads, EntryEvidenceContract.INDEX_TYPE);
    ArrayNode expectedCoverage =
        parseCoveragePayload(payloads, EntryEvidenceContract.COVERAGE_TYPE);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      CanonicalModuleArtifactStore modules = moduleStore(handle, json, policies, 5);
      CanonicalAnalysisStepArtifactStore steps = stepStore(handle, json, policies, 5);
      InstalledModulePublication module =
          modules.install(
              request(
                  new AnalysisStepModuleAddress(
                      RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, "entry-evidence"),
                  controls,
                  payloads));
      AnalysisStepInstallRequest stepRequest =
          new AnalysisStepInstallRequest(
              new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
              new AnalysisStepPublisherModuleProvenance(module.reference()),
              List.of(
                  r0,
                  upstreamReference(AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                  upstreamReference(AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                  upstreamReference(AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
              controls,
              ModuleCompletionStatus.SUCCEEDED,
              List.of(),
              payloads.stream()
                  .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                  .toList(),
              null);
      AnalysisStepPublicationReference step = steps.install(stepRequest).reference();
      OntologyMaterialInput input =
          new OntologyMaterialInput(
              step, RUN_ID, basis, controls, EntryEvidenceContract.ENTRY_SCHEMA);
      OntologyEvidenceCorpus corpus =
          new OntologyMaterialAdapter(modules, steps, () -> basis).reopen(input);
      return new OntologyFixture(corpus, entryIds, expectedIndex, expectedCoverage);
    }
  }

  private static ObjectNode parseIndexPayload(
      List<CanonicalModulePayload> payloads, String artifactType) throws IOException {
    CanonicalModulePayload payload =
        payloads.stream()
            .filter(candidate -> artifactType.equals(candidate.artifactType()))
            .findFirst()
            .orElseThrow();
    return (ObjectNode) JSON.readTree(payload.canonicalUtf8().copyToByteArray());
  }

  private static ArrayNode parseCoveragePayload(
      List<CanonicalModulePayload> payloads, String artifactType) throws IOException {
    CanonicalModulePayload payload =
        payloads.stream()
            .filter(candidate -> artifactType.equals(candidate.artifactType()))
            .findFirst()
            .orElseThrow();
    ArrayNode records = JsonNodeFactory.instance.arrayNode();
    String content =
        new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    for (String line : content.split("\\n", -1)) {
      if (!line.isEmpty()) records.add(JSON.readTree(line));
    }
    return records;
  }

  private record OntologyFixture(
      OntologyEvidenceCorpus corpus,
      List<String> entryIds,
      ObjectNode expectedIndex,
      ArrayNode expectedCoverage) {}

  static List<CanonicalModulePayload> entryEvidencePayloads(
      CanonicalJsonCodec json, CanonicalArtifactPolicyRegistry policies, List<String> entryIds) {
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    for (int index = 0; index < entryIds.size(); index++) {
      payloads.add(entryPayload(json, policies, entryIds.get(index), entryIds.get(index)));
    }
    payloads.add(indexPayload(json, policies, entryIds));
    payloads.add(coveragePayload(json, policies, entryIds.size() > 1));
    return payloads;
  }

  private static CanonicalModulePayload indexPayload(
      CanonicalJsonCodec json, CanonicalArtifactPolicyRegistry policies, List<String> entryIds) {
    ObjectNode body = document("entry-evidence-index-v1", "ENTRY_EVIDENCE_INDEX");
    body.set("header", lineageHeader());
    ArrayNode entries = body.putArray("entries");
    for (String entryId : entryIds) {
      ObjectNode entry = entries.addObject();
      entry.put("entryId", entryId);
      entry.put("file", fileName(entryId));
      entry.put("route", "/orders/list");
      entry.putObject("methodCondition").put("kind", "UNRESTRICTED").putArray("methods");
      entry.put("handlerFqn", "fixture.OrdersController");
      entry.put("methodKey", "method:shared");
      entry.put("assemblyStatus", entryId.endsWith("41") ? "NOT_ASSEMBLED" : "ASSEMBLED");
    }
    return standalonePayload(
        json,
        policies,
        "entry-evidence-index.json",
        "ENTRY_EVIDENCE_INDEX",
        "entry-evidence-index-v1",
        "entry-evidence-index",
        body);
  }

  private static CanonicalModulePayload coveragePayload(
      CanonicalJsonCodec json, CanonicalArtifactPolicyRegistry policies) {
    return coveragePayload(json, policies, true);
  }

  private static CanonicalModulePayload coveragePayload(
      CanonicalJsonCodec json, CanonicalArtifactPolicyRegistry policies, boolean includeAmbiguous) {
    ObjectNode header = document("frontend-evidence-coverage-v1", "FRONTEND_EVIDENCE_COVERAGE");
    header.put("recordType", "HEADER").put("producer", EntryEvidenceContract.PRODUCER);
    header.set("header", lineageHeader());
    ObjectNode unmatched = document("frontend-evidence-coverage-v1", "FRONTEND_EVIDENCE_COVERAGE");
    unmatched
        .put("recordType", "REQUEST_COVERAGE")
        .put("producer", EntryEvidenceContract.PRODUCER);
    ObjectNode unmatchedPayload = unmatched.putObject("payload");
    unmatchedPayload
        .put("requestId", "request:unmatched")
        .put("resolution", "NO_MATCH")
        .putArray("entryIds")
        .removeAll();
    unmatchedPayload.putArray("includedEntryIds");
    unmatchedPayload
        .putObject("request")
        .put("requestId", "request:unmatched")
        .put("method", "GET")
        .put("url", "/orders/unmatched")
        .put("sourcePath", "web/src/pages/Orders.vue")
        .put("call", "this.getQueryParams()");
    unmatchedPayload
        .putArray("units")
        .addObject()
        .put("unitId", "unit:orders-mixin")
        .put("path", "web/src/mixins/OrdersMixin.js")
        .put("body", "getQueryParams() { return { pageNo: 1 }; }");
    ObjectNode ambiguous = document("frontend-evidence-coverage-v1", "FRONTEND_EVIDENCE_COVERAGE");
    ambiguous
        .put("recordType", "REQUEST_COVERAGE")
        .put("producer", EntryEvidenceContract.PRODUCER);
    ObjectNode ambiguousPayload = ambiguous.putObject("payload");
    ambiguousPayload
        .put("requestId", "request:ambiguous")
        .put("resolution", "AMBIGUOUS")
        .put("status", "CANDIDATES")
        .putArray("entryIds")
        .add("entry:" + "0".repeat(63) + "1")
        .add("entry:" + "0".repeat(63) + "2");
    ambiguousPayload.putArray("includedEntryIds");
    ambiguousPayload
        .putArray("candidateEntryIds")
        .add("entry:" + "0".repeat(63) + "1")
        .add("entry:" + "0".repeat(63) + "2");
    ambiguousPayload
        .putObject("request")
        .put("requestId", "request:ambiguous")
        .put("method", "POST")
        .put("url", "/orders/search");
    ambiguousPayload.putArray("units");
    String content =
        String.join(
            "\n", includeAmbiguous
                ? List.of(line(json, header), line(json, unmatched), line(json, ambiguous), "")
                : List.of(line(json, header), line(json, unmatched), ""));
    return jsonlPayload(
        json,
        policies,
        "frontend-coverage.jsonl",
        "FRONTEND_EVIDENCE_COVERAGE",
        "frontend-evidence-coverage-v1",
        "frontend-evidence-coverage",
        content);
  }

  private static CanonicalModulePayload entryPayload(
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      String bodyEntryId,
      String fileEntryId) {
    return entryPayloadWithFileName(json, policies, bodyEntryId, entryFileName(fileEntryId));
  }

  private static CanonicalModulePayload entryPayloadWithFileName(
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      String bodyEntryId,
      String fileName) {
    ObjectNode body = document("entry-evidence-v1", "ENTRY_EVIDENCE");
    body.put("entryId", bodyEntryId);
    body.set("header", lineageHeader());
    body.set("sourceBasis", lineageHeader().get("sourceInventory").deepCopy());
    ObjectNode upstream = body.putObject("upstream");
    ObjectNode lineage = lineageHeader();
    upstream.set("applicationDiscovery", lineage.get("applicationDiscovery").deepCopy());
    upstream.set("navigationPublication", lineage.get("navigationPublication").deepCopy());
    upstream.set("persistencePublication", lineage.get("persistencePublication").deepCopy());
    upstream.set("frontendPublication", lineage.get("frontendPublication").deepCopy());
    httpEntry(body, bodyEntryId);
    boolean failed = bodyEntryId.endsWith("41");
    body.put("assemblyStatus", failed ? "NOT_ASSEMBLED" : "ASSEMBLED");
    if (failed) {
      body.putArray("limitations").addObject().put("code", "JDT_QUERY_FAILED");
    } else {
      body.putArray("limitations");
    }
    body.putObject("coverage").put("backend", "ASSEMBLED").put("frontend", "UNMATCHED");
    ObjectNode java = body.putObject("java");
    java.putArray("methods")
        .addObject()
        .put("methodKey", "method:shared")
        .put("body", "public void loadOrders() { support.load(); }");
    java.putArray("calls")
        .addObject()
        .put("entryId", bodyEntryId)
        .put("callKey", "call:" + bodyEntryId);
    java.putArray("supportingSources")
        .addObject()
        .put("path", "src/main/java/fixture/Support.java")
        .put("content", "final class Support { void load() {} }");
    java.putObject("technicalEnhancements").put("availability", "AVAILABLE").put("source", "r2");
    ObjectNode persistence = body.putObject("persistence");
    persistence
        .putArray("bindings")
        .addObject()
        .put("statementId", "mapper:orders.list")
        .put("status", "BOUND");
    persistence
        .putArray("statements")
        .addObject()
        .put("statementId", "mapper:orders.list")
        .put("statementRef", "mapper:orders.list")
        .put("xml", "<select id=\"list\">select * from orders</select>");
    persistence
        .putArray("resources")
        .addObject()
        .put("path", "src/main/resources/mapper/OrdersMapper.xml")
        .put(
            "content",
            "<mapper namespace=\"OrdersMapper\"><select id=\"list\">select * from orders</select></mapper>");
    persistence
        .putArray("sqlAnalyses")
        .addObject()
        .put("statementId", "mapper:orders.list")
        .put("analysisCopy", "select * from orders order by id desc")
        .put("status", "PARTIAL")
        .putArray("orderBy")
        .addObject()
        .put("expression", "id")
        .put("direction", "DESC")
        .put("nulls", "UNSPECIFIED");
    body.putArray("sourceRefs")
        .addObject()
        .put("reference", "source:entry")
        .put("kind", "SOURCE_FILE")
        .put("path", "src/main/java/fixture/Entry.java")
        .put("sourceSha256", "a".repeat(64));
    return standalonePayload(
        json, policies, fileName, "ENTRY_EVIDENCE", "entry-evidence-v1", "entry-evidence", body);
  }

  private static CanonicalModulePayload standalonePayload(
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      String fileName,
      String artifactType,
      String schema,
      String prefix,
      ObjectNode body)
      throws RuntimeException {
    String artifactId =
        prefix
            + ":"
            + sha256(
                concat(
                    frame("canonical-standalone-json-artifact-id-v1"),
                    frame(schema),
                    frame(artifactType),
                    frame(json.encodeCanonical(body).copyToByteArray())));
    body.put("artifactId", artifactId);
    policies.resolve(new ArtifactPolicyKey(artifactType, schema));
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schema,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        json.encodeCanonical(body));
  }

  private static CanonicalModulePayload jsonlPayload(
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      String fileName,
      String artifactType,
      String schema,
      String prefix,
      String content) {
    byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
    String artifactId =
        prefix
            + ":"
            + sha256(
                concat(
                    frame("canonical-jsonl-artifact-id-v1"),
                    frame(schema),
                    frame(artifactType),
                    frame(bytes)));
    policies.resolve(new ArtifactPolicyKey(artifactType, schema));
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schema,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_X_NDJSON,
        ImmutableBytes.copyOf(bytes));
  }

  static List<CanonicalModulePayload> withSelectedBasis(
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      List<CanonicalModulePayload> payloads,
      SelectedSourceBasis basis) throws IOException {
    ObjectNode header = selectedBasisHeader(basis);
    List<CanonicalModulePayload> result = new ArrayList<>();
    for (CanonicalModulePayload payload : payloads) {
      if (EntryEvidenceContract.ENTRY_TYPE.equals(payload.artifactType())) {
        ObjectNode body = (ObjectNode) JSON.readTree(payload.canonicalUtf8().copyToByteArray());
        body.remove("artifactId");
        body.set("header", header.deepCopy());
        body.set("sourceBasis", selectedBasisWire(basis));
        result.add(standalonePayload(json, policies, payload.fileName(), payload.artifactType(),
            payload.schemaVersion(), "entry-evidence", body));
      } else if (EntryEvidenceContract.INDEX_TYPE.equals(payload.artifactType())) {
        ObjectNode body = (ObjectNode) JSON.readTree(payload.canonicalUtf8().copyToByteArray());
        body.remove("artifactId");
        body.set("header", header.deepCopy());
        result.add(standalonePayload(json, policies, payload.fileName(), payload.artifactType(),
            payload.schemaVersion(), "entry-evidence-index", body));
      } else {
        String content = new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
        String[] lines = content.split("\\n", -1);
        ObjectNode first = (ObjectNode) JSON.readTree(lines[0]);
        first.set("header", header.deepCopy());
        lines[0] = line(json, first);
        result.add(jsonlPayload(json, policies, payload.fileName(), payload.artifactType(),
            payload.schemaVersion(), "frontend-evidence-coverage", String.join("\n", lines)));
      }
    }
    return result;
  }

  static SelectedSourceBasis preparedBasis(
      AnalysisStepPublicationReference publication, char scope) {
    ArtifactId snapshot = ArtifactId.parse("snapshot:" + "a".repeat(64));
    ArtifactReference schema = new ArtifactReference(
        ArtifactId.parse("schema-bundle:" + "b".repeat(64)), new Sha256Digest("c".repeat(64)));
    ArtifactPolicyRegistryReference registry = new ArtifactPolicyRegistryReference(
        ArtifactId.parse("artifact-policy-registry:" + "d".repeat(64)),
        new Sha256Digest("e".repeat(64)));
    PreparedSourceReference prepared = new PreparedSourceReference(
        snapshot, publication, schema, registry);
    return new SelectedSourceBasis(
        SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot,
        new Sha256Digest(String.valueOf(scope).repeat(64)));
  }

  private static ObjectNode selectedBasisHeader(SelectedSourceBasis basis) {
    ObjectNode header = lineageHeader();
    ObjectNode sourceInventory = header.putObject("sourceInventory");
    sourceInventory.set("publication", publicationWire(basis.preparedSource().publication()));
    header.put("sourceSnapshotId", basis.snapshotId().value());
    header.set("sourceBasis", selectedBasisWire(basis));
    return header;
  }

  private static ObjectNode selectedBasisWire(SelectedSourceBasis basis) {
    PreparedSourceReference prepared = basis.preparedSource();
    ObjectNode wire = JSON.createObjectNode().put("kind", basis.kind().name())
        .put("snapshotId", basis.snapshotId().value())
        .put("effectiveScopeDigest", basis.effectiveScopeDigest().value());
    ObjectNode source = wire.putObject("preparedSource")
        .put("sourceVersionId", prepared.sourceVersionId().value());
    source.set("publication", publicationWire(prepared.publication()));
    source.set("schemaBundleRef", artifactWire(
        prepared.schemaBundleRef().artifactId().value(), prepared.schemaBundleRef().sha256().value()));
    source.set("artifactPolicyRegistryRef", artifactWire(
        prepared.artifactPolicyRegistryRef().artifactId().value(),
        prepared.artifactPolicyRegistryRef().sha256().value()));
    return wire;
  }

  private static ObjectNode publicationWire(AnalysisStepPublicationReference reference) {
    ObjectNode address = JSON.createObjectNode()
        .put("runId", reference.address().runId().value())
        .put("analysisStepKey", reference.address().analysisStepKey().wireValue());
    ObjectNode wire = JSON.createObjectNode();
    wire.set("address", address);
    wire.put("analysisStepArtifactRoot", reference.analysisStepArtifactRoot().value());
    wire.put("analysisStepReceiptId", reference.analysisStepReceiptId().value());
    wire.put("analysisStepReceiptSha256", reference.analysisStepReceiptSha256().value());
    return wire;
  }

  private static ObjectNode artifactWire(String artifactId, String sha256) {
    return JSON.createObjectNode().put("artifactId", artifactId).put("sha256", sha256);
  }

  private static String line(CanonicalJsonCodec json, ObjectNode object) {
    return new String(json.encodeCanonical(object).copyToByteArray(), StandardCharsets.UTF_8);
  }

  static ModuleInstallRequest request(
      AnalysisStepModuleAddress address,
      ArtifactControls controls,
      List<CanonicalModulePayload> payloads) {
    return new ModuleInstallRequest(
        address, "v3", List.of(), controls, ModuleCompletionStatus.SUCCEEDED, List.of(), payloads);
  }

  static CanonicalAnalysisStepPayload stepPayload(CanonicalModulePayload payload) {
    return new CanonicalAnalysisStepPayload(
        payload.fileName(),
        payload.artifactType(),
        payload.schemaVersion(),
        payload.artifactId(),
        payload.mediaType(),
        payload.canonicalUtf8());
  }

  private static CanonicalModuleArtifactStore moduleStore(
      RunStoreHandle handle,
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      int maxPayloadFiles) {
    return new FileSystemCanonicalModuleArtifactStore(
        handle,
        json,
        policies,
        new ArtifactStoreLimits(maxPayloadFiles, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  private static CanonicalAnalysisStepArtifactStore stepStore(
      RunStoreHandle handle,
      CanonicalJsonCodec json,
      CanonicalArtifactPolicyRegistry policies,
      int maxPayloadFiles) {
    return new FileSystemCanonicalAnalysisStepArtifactStore(
        handle,
        json,
        policies,
        new ArtifactStoreLimits(maxPayloadFiles, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  /**
   * Opens the stores selected by the configured runtime, rather than constructing test-limit
   * stores directly. The two-argument product overload is the finite seam Terra must expose for
   * the product-aware capacity split; reflection keeps this RED test compilable before that seam
   * exists and reports its absence as an API failure.
   */
  private static ConfiguredStores configuredStores(
      Path configuration,
      RunStoreHandle handle,
      AnalysisRunRequest.MaterialProduct product)
      throws Exception {
    Object loadedConfiguration =
        loadConfiguration(
            configuration,
            product == AnalysisRunRequest.MaterialProduct.ENTRY_EVIDENCE_V2
                ? List.of(
                    "--persistence-run", RUN_ID.value(), "--product", "entry-evidence-v2")
                : List.of("--persistence-run", RUN_ID.value()));
    try {
      Class<?> configurationType = loadedConfiguration.getClass();
      Method technicalStores =
          configurationType.getDeclaredMethod(
              "technicalStores", RunStoreHandle.class, AnalysisRunRequest.MaterialProduct.class);
      technicalStores.setAccessible(true);
      return configuredStoreAccessors(technicalStores.invoke(loadedConfiguration, handle, product));
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "configured product store seam missing: "
              + "Configuration#technicalStores(RunStoreHandle, MaterialProduct)",
          missing);
    } catch (InvocationTargetException failure) {
      throw reflectionFailure("configured product store selection failed", failure);
    }
  }

  private static ConfiguredStores configuredLegacyStores(Path configuration, RunStoreHandle handle)
      throws Exception {
    Object loadedConfiguration =
        loadConfiguration(configuration, List.of("--persistence-run", RUN_ID.value()));
    try {
      Method technicalStores =
          loadedConfiguration.getClass().getDeclaredMethod("technicalStores", RunStoreHandle.class);
      technicalStores.setAccessible(true);
      return configuredStoreAccessors(technicalStores.invoke(loadedConfiguration, handle));
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "configured legacy store seam missing: Configuration#technicalStores(RunStoreHandle)",
          missing);
    } catch (InvocationTargetException failure) {
      throw reflectionFailure("configured legacy store selection failed", failure);
    }
  }

  private static Object loadConfiguration(Path configuration, List<String> options)
      throws Exception {
    Class<?> invocationType =
        Class.forName(
            "org.sourceanalysis.app.adapter.cli.TechnicalAnalysisConfiguredRuntime$Invocation");
    Method parse = invocationType.getDeclaredMethod("parse", String.class, List.class);
    parse.setAccessible(true);
    Object invocation = parse.invoke(null, "assemble-materials", options);
    Class<?> configurationType =
        Class.forName(
            "org.sourceanalysis.app.adapter.cli.TechnicalAnalysisConfiguredRuntime$Configuration");
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    try {
      return load.invoke(null, configuration, invocation);
    } catch (InvocationTargetException failure) {
      throw reflectionFailure("configured test configuration could not load", failure);
    }
  }

  private static ConfiguredStores configuredStoreAccessors(Object selectedStores)
      throws ReflectiveOperationException {
    Method modules = selectedStores.getClass().getDeclaredMethod("modules");
    Method steps = selectedStores.getClass().getDeclaredMethod("steps");
    Method policyReference = selectedStores.getClass().getDeclaredMethod("policyReference");
    modules.setAccessible(true);
    steps.setAccessible(true);
    policyReference.setAccessible(true);
    ArtifactReference configuredReference =
        (ArtifactReference) policyReference.invoke(selectedStores);
    return new ConfiguredStores(
        (CanonicalModuleArtifactStore) modules.invoke(selectedStores),
        (CanonicalAnalysisStepArtifactStore) steps.invoke(selectedStores),
        new ArtifactPolicyRegistryReference(
            configuredReference.artifactId(), configuredReference.sha256()));
  }

  private static AssertionError reflectionFailure(
      String message, InvocationTargetException failure) {
    Throwable cause = failure.getCause();
    return new AssertionError(message + ": " + cause, cause);
  }

  private Path writeConfiguredCapacityPolicySet() throws IOException {
    ObjectNode policySet = JSON.createObjectNode();
    policySet.put("schemaVersion", "artifact-policy-registry-policy-set-v1");
    ArrayNode policies = policySet.putArray("policies");
    policy(
        policies.addObject(),
        "ENTRY_EVIDENCE",
        "entry-evidence-v1",
        "entry-evidence",
        "application/json",
        "STANDALONE_JSON",
        false);
    policy(
        policies.addObject(),
        "ENTRY_EVIDENCE_INDEX",
        "entry-evidence-index-v1",
        "entry-evidence-index",
        "application/json",
        "STANDALONE_JSON",
        false);
    policy(
        policies.addObject(),
        "FRONTEND_EVIDENCE_COVERAGE",
        "frontend-evidence-coverage-v1",
        "frontend-evidence-coverage",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        false);
    Path path = temporaryDirectory.resolve("configured-entry-evidence-capacity-policy-set.json");
    JSON.writeValue(path.toFile(), policySet);
    return path.toAbsolutePath();
  }

  private Path writeConfiguredCapacityConfiguration(
      Path runStore, Path policySet, boolean entryEvidenceV2, int maxEntries) throws IOException {
    String productSection =
        entryEvidenceV2
            ? """
              entryEvidence:
                httpMappings: []
                maxEntryUtf8Bytes: 1048576
                maxPublicationUtf8Bytes: 67108864
                maxEntries: %d
              """.formatted(maxEntries)
            : """
              readingMaterials:
                maxPacketUtf8Bytes: 4096
                maxEntriesPerPacket: 100
              """;
    String schema =
        entryEvidenceV2 ? "technical-analysis-config-v3" : "technical-analysis-config-v1";
    Path path =
        temporaryDirectory.resolve(
            entryEvidenceV2
                ? "configured-entry-evidence-v2-capacity.yaml"
                : "configured-legacy-material-capacity.yaml");
    String yaml =
        """
        schemaVersion: %s
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        %s
        """
            .formatted(
                schema,
                RUN_ID.value(),
                yamlQuoted(runStore),
                yamlQuoted(temporaryDirectory.resolve("unused-prepared-source-archive")),
                yamlQuoted(policySet),
                yamlQuoted(policySet),
                productSection);
    Files.writeString(path, yaml, StandardCharsets.UTF_8);
    return path.toAbsolutePath();
  }

  private static String yamlQuoted(Path value) {
    return "'" + value.toAbsolutePath().toString().replace("'", "''") + "'";
  }

  private static void policy(
      ObjectNode policy,
      String artifactType,
      String schema,
      String prefix,
      String mediaType,
      String envelopeKind,
      boolean emptyJsonlAllowed) {
    policy.put("artifactType", artifactType);
    policy.put("schemaVersion", schema);
    policy.put("artifactIdPrefix", prefix);
    policy.put("mediaType", mediaType);
    policy.put("envelopeKind", envelopeKind);
    policy.put("emptyJsonlAllowed", emptyJsonlAllowed);
    policy.put("publicContentExposure", "PATH_FREE_COMPLETE_UTF8");
  }

  private static ArtifactControls controls(ArtifactPolicyRegistryReference reference) {
    return new ArtifactControls(digest('a'), digest('b'), digest('c'), null, reference);
  }

  private record ConfiguredStores(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactPolicyRegistryReference policyReference) {}

  static ArtifactControls controls(CanonicalArtifactPolicyRegistry policies) {
    return new ArtifactControls(digest('a'), digest('b'), digest('c'), null, policies.reference());
  }

  static AnalysisStepPublicationReference upstreamReference(
      AnalysisStepKey step, char identity) {
    String value = String.valueOf(identity).repeat(64);
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(RUN_ID, step),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + value),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + value),
        new Sha256Digest(value));
  }

  private static CanonicalArtifactPolicyRegistry entryEvidencePolicies(CanonicalJsonCodec json) {
    ObjectNode withoutId = JsonNodeFactory.instance.objectNode();
    withoutId.put("schemaVersion", "artifact-policy-registry-v2");
    ArrayNode policies = withoutId.putArray("policies");
    policy(
        policies.addObject(),
        "ENTRY_EVIDENCE",
        "entry-evidence-v1",
        "entry-evidence",
        "application/json",
        "STANDALONE_JSON");
    policy(
        policies.addObject(),
        "ENTRY_EVIDENCE_INDEX",
        "entry-evidence-index-v1",
        "entry-evidence-index",
        "application/json",
        "STANDALONE_JSON");
    policy(
        policies.addObject(),
        "FRONTEND_EVIDENCE_COVERAGE",
        "frontend-evidence-coverage-v1",
        "frontend-evidence-coverage",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    ObjectNode document = withoutId.deepCopy();
    document.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + sha256(
                concat(
                    frame("canonical-artifact-policy-registry-id-v2"),
                    frame(json.encodeCanonical(withoutId).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(json.encodeCanonical(document), json);
  }

  private static void policy(
      ObjectNode policy,
      String artifactType,
      String schema,
      String prefix,
      String mediaType,
      String envelopeKind) {
    policy.put("artifactType", artifactType);
    policy.put("schemaVersion", schema);
    policy.put("artifactIdPrefix", prefix);
    policy.put("mediaType", mediaType);
    policy.put("envelopeKind", envelopeKind);
    policy.put("emptyJsonlAllowed", false);
    policy.put("publicContentExposure", "PATH_FREE_COMPLETE_UTF8");
  }

  private static ObjectNode document(String schema, String artifactType) {
    ObjectNode body = JSON.createObjectNode();
    body.put("schemaVersion", schema);
    body.put("artifactType", artifactType);
    body.put("producer", EntryEvidenceContract.PRODUCER);
    return body;
  }

  private static ObjectNode lineageHeader() {
    ObjectNode header = JSON.createObjectNode();
    header.putObject("sourceInventory").putObject("publication").put("reference", "r0");
    header.putObject("applicationDiscovery").putObject("publication").put("reference", "r1");
    header.putObject("navigationPublication").putObject("publication").put("reference", "r2");
    header.putObject("persistencePublication").put("reference", "r3");
    header.putObject("frontendPublication").put("reference", "r1-frontend");
    header.put("sourceSnapshotId", "snapshot:" + "a".repeat(64));
    header.put("frontendStatus", "ENABLED");
    header.putArray("frontendFiles");
    header.putArray("frontendDiagnostics");
    header
        .putObject("profile")
        .put("maxEntryUtf8Bytes", 1_000_000)
        .put("maxPublicationUtf8Bytes", 4_000_000)
        .put("maxEntries", 65);
    return header;
  }

  private static void httpEntry(ObjectNode body, String entryId) {
    ObjectNode entry = body.putObject("entry");
    entry.put("entryId", entryId);
    entry.put("kind", "SPRING_MVC_HTTP");
    entry.put("protocol", "HTTP");
    entry.put("method", "GET");
    entry.putObject("methodCondition").put("kind", "EXPLICIT").putArray("methods").add("GET");
    entry.put("route", "/orders/list");
    entry.putArray("routeParts").add("orders").add("list");
    entry.put("handlerFqn", "fixture.OrdersController");
    entry.put("methodKey", "method:shared");
    entry
        .putObject("methodRange")
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", 42)
        .put("startLine", 1)
        .put("endLine", 4);
    entry.putArray("parameterNames");
    entry.set(
        "routeSourceExcerpts",
        JSON.createArrayNode()
            .add(sourceExcerpt("@RequestMapping(\"/orders\")"))
            .add(sourceExcerpt("@GetMapping(\"/list\")")));
  }

  private static ObjectNode sourceExcerpt(String text) {
    ObjectNode excerpt = JSON.createObjectNode();
    excerpt
        .putObject("locator")
        .put("fileId", "source:" + "a".repeat(64))
        .put("path", "src/main/java/fixture/Entry.java")
        .put("startByte", 0)
        .put("endByteExclusive", text.getBytes(StandardCharsets.UTF_8).length)
        .put("startLine", 1)
        .put("startColumn", 1)
        .put("endLine", 1)
        .put("endColumn", text.length());
    excerpt.put("rawUtf8", text);
    excerpt.put("rawUtf8Sha256", sha256(text.getBytes(StandardCharsets.UTF_8)));
    return excerpt;
  }

  static List<String> entryIds(int count) {
    return java.util.stream.IntStream.range(0, count)
        .mapToObj(index -> "entry:" + String.format("%064x", index + 1))
        .toList();
  }

  private static String fileName(String entryId) {
    return "entry-" + entryId.substring("entry:".length()) + ".json";
  }

  private static String payloadEntryId(VerifiedCanonicalPayload payload) {
    try {
      return JSON.readTree(payload.canonicalUtf8().copyToByteArray()).path("entryId").asText();
    } catch (IOException failure) {
      throw new AssertionError("entry-evidence payload is not JSON", failure);
    }
  }

  private static String entryFileName(String fileEntryId) {
    return fileEntryId.contains("/") || fileEntryId.contains("\\")
        ? fileEntryId
        : fileName(fileEntryId);
  }

  private static List<Path> receiptFiles(Path root) throws Exception {
    if (!Files.exists(root.resolve("runs"))) {
      return List.of();
    }
    try (var paths = Files.walk(root.resolve("runs"))) {
      return paths
          .filter(path -> path.getFileName().toString().equals("module-receipt.json"))
          .toList();
    }
  }

  private static Sha256Digest digest(char value) {
    return new Sha256Digest(String.valueOf(value).repeat(64));
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] bytes) {
    return ByteBuffer.allocate(Long.BYTES + bytes.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(bytes.length)
        .put(bytes)
        .array();
  }

  private static byte[] concat(byte[]... values) {
    int size = 0;
    for (byte[] value : values) {
      size += value.length;
    }
    ByteBuffer result = ByteBuffer.allocate(size);
    for (byte[] value : values) {
      result.put(value);
    }
    return result.array();
  }
}
