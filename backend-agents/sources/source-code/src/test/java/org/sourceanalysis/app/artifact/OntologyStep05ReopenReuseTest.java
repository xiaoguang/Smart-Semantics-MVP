package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** RED tests for the P1 Step05 directory-read reuse boundary. */
class OntologyStep05ReopenReuseTest {

  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN_ID =
      AnalysisRunId.parse("analysis-run:" + "a".repeat(64));

  @TempDir java.nio.file.Path temporaryDirectory;

  @Test
  void adapterV2ReopensTheInjectedStepStoreOnceAndKeepsTheLateEntry() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());

      OntologyEvidenceCorpus corpus =
          new OntologyMaterialAdapter(modules, steps, () -> fixture.basis())
              .reopen(fixture.input());

      assertThat(steps.reopenCalls()).as("injected step-store calls").isEqualTo(1);
      assertThat(modules.reopenCalls()).as("injected module-store calls").isEqualTo(1);
      assertThat(corpus.entries()).containsOnlyKeys(fixture.entryIds().toArray(String[]::new));
      assertThat(corpus.entry(fixture.entryIds().get(1)).path("entryId").asText())
          .isEqualTo(fixture.entryIds().get(1));
    }
  }

  @Test
  void strictV2ReaderReopensEachInjectedStoreOnce() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());

      EntryEvidenceReader.Directory directory =
          new EntryEvidenceReader(modules, steps)
              .reopenV2(
                  fixture.stepReference(),
                  RUN_ID,
                  fixture.basis(),
                  fixture.controls());

      assertThat(steps.reopenCalls()).as("injected step-store calls").isEqualTo(1);
      assertThat(modules.reopenCalls()).as("injected module-store calls").isEqualTo(1);
      assertThat(directory.entries())
          .extracting(EntryEvidenceReader.EntryDocument::entryId)
          .containsExactlyElementsOf(fixture.entryIds());
    }
  }

  @Test
  void twoIndependentStrictReaderCallsEachPerformOneFreshReopen() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      CountingModuleStore firstModules = new CountingModuleStore(fixture.modules());
      CountingStepStore firstSteps = new CountingStepStore(fixture.steps());
      CountingModuleStore secondModules = new CountingModuleStore(fixture.modules());
      CountingStepStore secondSteps = new CountingStepStore(fixture.steps());

      strictRead(fixture, firstModules, firstSteps);
      strictRead(fixture, secondModules, secondSteps);

      assertThat(firstSteps.reopenCalls()).isEqualTo(1);
      assertThat(firstModules.reopenCalls()).isEqualTo(1);
      assertThat(secondSteps.reopenCalls()).isEqualTo(1);
      assertThat(secondModules.reopenCalls()).isEqualTo(1);
    }
  }

  @Test
  void secondStrictReadAfterStepContentChangesIsRejected() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());
      EntryEvidenceReader reader = new EntryEvidenceReader(modules, steps);

      reader.reopenV2(fixture.stepReference(), RUN_ID, fixture.basis(), fixture.controls());
      steps.replaceAfterReopenWithChangedIndex(fixture.steps().reopen(fixture.stepReference()));

      assertThatThrownBy(
              () ->
                  reader.reopenV2(
                      fixture.stepReference(), RUN_ID, fixture.basis(), fixture.controls()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      assertThat(steps.reopenCalls()).isEqualTo(2);
      assertThat(modules.reopenCalls()).isEqualTo(2);
    }
  }

  @Test
  void v1AdapterKeepsItsHistoricalTwoExplicitStepReopens() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV1 fixture = installV1(handle);
      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());

      OntologyEvidenceCorpus corpus =
          new OntologyMaterialAdapter(modules, steps, () -> fixture.basis())
              .reopen(fixture.input());

      assertThat(steps.reopenCalls()).as("v1 injected step-store calls").isEqualTo(2);
      assertThat(modules.reopenCalls()).as("v1 injected module-store calls").isEqualTo(1);
      assertThat(corpus.entries()).containsOnlyKeys(fixture.entryIds().toArray(String[]::new));
    }
  }

  @Test
  void strictV2StillRejectsOwnerControlsBasisAndModuleStepMismatches() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      ArtifactControls wrongControls =
          new ArtifactControls(
              new Sha256Digest("f".repeat(64)),
              fixture.controls().profileSha256(),
              fixture.controls().schemaBundleSha256(),
              fixture.controls().promptBundleSha256(),
              fixture.controls().artifactPolicyRegistryRef());

      assertThatThrownBy(
              () ->
                  new EntryEvidenceReader(fixture.modules(), fixture.steps())
                      .reopenV2(
                          fixture.stepReference(),
                          AnalysisRunId.parse("analysis-run:" + "b".repeat(64)),
                          fixture.basis(),
                          fixture.controls()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      assertThatThrownBy(
              () ->
                  new EntryEvidenceReader(fixture.modules(), fixture.steps())
                      .reopenV2(
                          fixture.stepReference(), RUN_ID, fixture.basis(), wrongControls))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      assertThatThrownBy(
              ()
                  -> new EntryEvidenceReader(fixture.modules(), fixture.steps())
                      .reopenV2(
                          fixture.stepReference(),
                          RUN_ID,
                          EntryEvidenceCanonicalStoreContractTest.preparedBasis(
                              fixture.basis().preparedSource().publication(), 'c'),
                          fixture.controls()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");

      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());
      steps.replaceAfterReopenWithChangedIndex(fixture.steps().reopen(fixture.stepReference()));
      assertThatThrownBy(
              () ->
                  new EntryEvidenceReader(modules, steps)
                      .reopenV2(
                          fixture.stepReference(), RUN_ID, fixture.basis(), fixture.controls()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
    }
  }

  @Test
  void strictV2StillRejectsCoverageMembershipThatHasNoPageContextRecord() throws Exception {
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      InstalledV2 fixture = installV2(handle);
      CountingModuleStore modules = new CountingModuleStore(fixture.modules());
      CountingStepStore steps = new CountingStepStore(fixture.steps());
      modules.replaceWithChangedCoverage(fixture.modules().reopen(fixture.moduleReference()));
      steps.replaceWithChangedCoverage(fixture.steps().reopen(fixture.stepReference()));

      assertThatThrownBy(
              () ->
                  new EntryEvidenceReader(modules, steps)
                      .reopenV2(
                          fixture.stepReference(), RUN_ID, fixture.basis(), fixture.controls()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
    }
  }

  private static void strictRead(
      InstalledV2 fixture, CountingModuleStore modules, CountingStepStore steps) {
    new EntryEvidenceReader(modules, steps)
        .reopenV2(fixture.stepReference(), RUN_ID, fixture.basis(), fixture.controls());
  }

  private InstalledV2 installV2(RunStoreHandle handle) throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies();
    ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
    List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    AnalysisStepPublicationReference r0 =
        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
            AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = EntryEvidenceCanonicalStoreContractTest.preparedBasis(r0, 'b');
    List<CanonicalModulePayload> source =
        EntryEvidenceCanonicalStoreContractTest.withSelectedBasis(
            JSON,
            policies,
            EntryEvidenceCanonicalStoreContractTest.entryEvidencePayloads(JSON, policies, entryIds),
            basis);
    List<CanonicalModulePayload> payloads = v2Payloads(source);
    CanonicalModuleArtifactStore modules = moduleStore(handle, policies);
    CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies);
    InstalledModulePublication module =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, EntryEvidenceContract.MODULE_KEY),
                EntryEvidenceContract.V2_MODULE_VERSION,
                List.of(),
                controls,
                ModuleCompletionStatus.SUCCEEDED,
                List.of(),
                payloads));
    AnalysisStepPublicationReference stepReference =
        steps
            .install(
                new AnalysisStepInstallRequest(
                    new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
                    new AnalysisStepPublisherModuleProvenance(module.reference()),
                    List.of(
                        r0,
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
                    controls,
                    ModuleCompletionStatus.SUCCEEDED,
                    List.of(),
                    payloads.stream()
                        .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                        .toList(),
                    null))
            .reference();
    return new InstalledV2(
        modules,
        module.reference(),
        steps,
        stepReference,
        basis,
        controls,
        entryIds,
        new OntologyMaterialInput(
            stepReference, RUN_ID, basis, controls, EntryEvidenceContract.V2_ENTRY_SCHEMA));
  }

  private InstalledV1 installV1(RunStoreHandle handle) throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies();
    ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
    List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    AnalysisStepPublicationReference r0 =
        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
            AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '1');
    SelectedSourceBasis basis = EntryEvidenceCanonicalStoreContractTest.preparedBasis(r0, 'b');
    List<CanonicalModulePayload> payloads =
        EntryEvidenceCanonicalStoreContractTest.withSelectedBasis(
            JSON,
            policies,
            EntryEvidenceCanonicalStoreContractTest.entryEvidencePayloads(JSON, policies, entryIds),
            basis);
    CanonicalModuleArtifactStore modules = moduleStore(handle, policies);
    CanonicalAnalysisStepArtifactStore steps = stepStore(handle, policies);
    InstalledModulePublication module =
        modules.install(
            EntryEvidenceCanonicalStoreContractTest.request(
                new AnalysisStepModuleAddress(
                    RUN_ID, AnalysisStepKey.BUSINESS_FLOWS, 4, EntryEvidenceContract.MODULE_KEY),
                controls,
                payloads));
    AnalysisStepPublicationReference stepReference =
        steps
            .install(
                new AnalysisStepInstallRequest(
                    new AnalysisStepPublicationAddress(RUN_ID, AnalysisStepKey.BUSINESS_FLOWS),
                    new AnalysisStepPublisherModuleProvenance(module.reference()),
                    List.of(
                        r0,
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.APPLICATION_DISCOVERY, '2'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROGRAM_GRAPHS, '3'),
                        EntryEvidenceCanonicalStoreContractTest.upstreamReference(
                            AnalysisStepKey.PROVEN_CODE_FACTS, '4')),
                    controls,
                    ModuleCompletionStatus.SUCCEEDED,
                    List.of(),
                    payloads.stream()
                        .map(EntryEvidenceCanonicalStoreContractTest::stepPayload)
                        .toList(),
                    null))
            .reference();
    return new InstalledV1(
        modules,
        steps,
        stepReference,
        basis,
        controls,
        entryIds,
        new OntologyMaterialInput(
            stepReference, RUN_ID, basis, controls, EntryEvidenceContract.ENTRY_SCHEMA));
  }

  private static List<CanonicalModulePayload> v2Payloads(
      List<CanonicalModulePayload> source) {
    ObjectNode index = null;
    for (CanonicalModulePayload payload : source) {
      if (EntryEvidenceContract.INDEX_TYPE.equals(payload.artifactType())) {
        index = (ObjectNode) JSON.parseCanonical(payload.canonicalUtf8());
        break;
      }
    }
    if (index == null) throw new AssertionError("synthetic v1 fixture has no index");
    ObjectNode header = (ObjectNode) index.get("header");
    header.put("v2PageContextCount", 0);

    List<CanonicalModulePayload> result = new ArrayList<>();
    for (CanonicalModulePayload payload : source) {
      if (EntryEvidenceContract.ENTRY_TYPE.equals(payload.artifactType())) {
        ObjectNode entry = (ObjectNode) JSON.parseCanonical(payload.canonicalUtf8());
        entry.put("schemaVersion", EntryEvidenceContract.V2_ENTRY_SCHEMA);
        entry.put("producer", EntryEvidenceContract.V2_PRODUCER);
        entry.set("header", header.deepCopy());
        entry.set("sourceBasis", header.get("sourceBasis").deepCopy());
        ObjectNode frontend = entry.putObject("frontend");
        frontend.putArray("units");
        frontend.putArray("requestUses");
        frontend.putArray("candidateRequestUses");
        frontend.putArray("pageContexts");
        frontend.putArray("supportingSources");
        result.add(
            jsonPayload(
                payload.fileName(),
                payload.artifactType(),
                EntryEvidenceContract.V2_ENTRY_SCHEMA,
                "entry-evidence-v2",
                entry));
      } else if (EntryEvidenceContract.INDEX_TYPE.equals(payload.artifactType())) {
        index.put("schemaVersion", EntryEvidenceContract.V2_INDEX_SCHEMA);
        index.put("producer", EntryEvidenceContract.V2_PRODUCER);
        index.set("header", header.deepCopy());
        result.add(
            jsonPayload(
                payload.fileName(),
                payload.artifactType(),
                EntryEvidenceContract.V2_INDEX_SCHEMA,
                "entry-evidence-index-v2",
                index));
      } else if (EntryEvidenceContract.COVERAGE_TYPE.equals(payload.artifactType())) {
        String content =
            new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
        List<String> lines = new ArrayList<>();
        for (String raw : content.split("\\n", -1)) {
          if (raw.isEmpty()) continue;
          ObjectNode record =
              (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(raw.getBytes(StandardCharsets.UTF_8)));
          record.put("schemaVersion", EntryEvidenceContract.V2_COVERAGE_SCHEMA);
          record.put("producer", EntryEvidenceContract.V2_PRODUCER);
          if ("HEADER".equals(record.path("recordType").asText())) {
            record.set("header", header.deepCopy());
          } else {
            record.with("payload").putArray("pageContexts");
          }
          lines.add(new String(JSON.encodeCanonical(record).copyToByteArray(), StandardCharsets.UTF_8));
        }
        result.add(
            jsonlPayload(
                payload.fileName(),
                payload.artifactType(),
                EntryEvidenceContract.V2_COVERAGE_SCHEMA,
                "frontend-evidence-coverage-v2",
                String.join("\n", lines) + "\n"));
      } else {
        throw new AssertionError("unexpected synthetic entry payload: " + payload.fileName());
      }
    }
    return List.copyOf(result);
  }

  private static CanonicalModulePayload jsonPayload(
      String fileName, String artifactType, String schema, String prefix, ObjectNode body) {
    body.remove("artifactId");
    byte[] unsigned = JSON.encodeCanonical(body).copyToByteArray();
    String artifactId = prefix + ":" + sha256(concat(frame("canonical-standalone-json-artifact-id-v1"), frame(schema), frame(artifactType), frame(unsigned)));
    body.put("artifactId", artifactId);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schema,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        JSON.encodeCanonical(body));
  }

  private static CanonicalModulePayload jsonlPayload(
      String fileName, String artifactType, String schema, String prefix, String content) {
    byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
    String artifactId = prefix + ":" + sha256(concat(frame("canonical-jsonl-artifact-id-v1"), frame(schema), frame(artifactType), frame(bytes)));
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schema,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_X_NDJSON,
        ImmutableBytes.copyOf(bytes));
  }

  private static CanonicalArtifactPolicyRegistry policies() {
    ObjectNode withoutId = JsonNodeFactory.instance.objectNode();
    withoutId.put("schemaVersion", "artifact-policy-registry-v2");
    ArrayNode policies = withoutId.putArray("policies");
    policy(policies.addObject(), "ENTRY_EVIDENCE", EntryEvidenceContract.ENTRY_SCHEMA, "entry-evidence");
    policy(policies.addObject(), "ENTRY_EVIDENCE", EntryEvidenceContract.V2_ENTRY_SCHEMA, "entry-evidence-v2");
    policy(policies.addObject(), "ENTRY_EVIDENCE_INDEX", EntryEvidenceContract.INDEX_SCHEMA, "entry-evidence-index");
    policy(policies.addObject(), "ENTRY_EVIDENCE_INDEX", EntryEvidenceContract.V2_INDEX_SCHEMA, "entry-evidence-index-v2");
    policy(policies.addObject(), "FRONTEND_EVIDENCE_COVERAGE", EntryEvidenceContract.COVERAGE_SCHEMA, "frontend-evidence-coverage");
    policy(policies.addObject(), "FRONTEND_EVIDENCE_COVERAGE", EntryEvidenceContract.V2_COVERAGE_SCHEMA, "frontend-evidence-coverage-v2");
    withoutId.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + sha256(concat(frame("canonical-artifact-policy-registry-id-v2"), frame(JSON.encodeCanonical(withoutId).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(JSON.encodeCanonical(withoutId), JSON);
  }

  private static void policy(ObjectNode policy, String type, String schema, String prefix) {
    policy.put("artifactType", type);
    policy.put("schemaVersion", schema);
    policy.put("artifactIdPrefix", prefix);
    policy.put(
        "mediaType",
        EntryEvidenceContract.COVERAGE_SCHEMA.equals(schema)
                || EntryEvidenceContract.V2_COVERAGE_SCHEMA.equals(schema)
            ? "application/x-ndjson"
            : "application/json");
    policy.put(
        "envelopeKind",
        EntryEvidenceContract.COVERAGE_SCHEMA.equals(schema)
                || EntryEvidenceContract.V2_COVERAGE_SCHEMA.equals(schema)
            ? "CANONICAL_JSONL"
            : "STANDALONE_JSON");
    policy.put("emptyJsonlAllowed", false);
    policy.put("publicContentExposure", "PATH_FREE_COMPLETE_UTF8");
  }

  private static CanonicalModuleArtifactStore moduleStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies) {
    return new FileSystemCanonicalModuleArtifactStore(
        handle,
        JSON,
        policies,
        new ArtifactStoreLimits(4, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  private static CanonicalAnalysisStepArtifactStore stepStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies) {
    return new FileSystemCanonicalAnalysisStepArtifactStore(
        handle,
        JSON,
        policies,
        new ArtifactStoreLimits(4, 16 * 1024 * 1024, 32 * 1024 * 1024, 256));
  }

  private static ReopenedAnalysisStepPublication changedIndex(
      ReopenedAnalysisStepPublication original) {
    List<VerifiedCanonicalPayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.semanticPayloads()) {
      if (!EntryEvidenceContract.INDEX_FILE.equals(payload.descriptor().fileName())) {
        payloads.add(payload);
        continue;
      }
      ObjectNode index = (ObjectNode) JSON.parseCanonical(payload.canonicalUtf8());
      ((ObjectNode) index.get("header")).put("v2PageContextCount", 1);
      payloads.add(new VerifiedCanonicalPayload(payload.descriptor(), JSON.encodeCanonical(index)));
    }
    return new ReopenedAnalysisStepPublication(
        original.reference(), original.receipt(), payloads, original.archiveManifestPayload());
  }

  private static ReopenedAnalysisStepPublication changedCoverage(
      ReopenedAnalysisStepPublication original) {
    List<VerifiedCanonicalPayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.semanticPayloads()) {
      payloads.add(
          EntryEvidenceContract.COVERAGE_FILE.equals(payload.descriptor().fileName())
              ? new VerifiedCanonicalPayload(
                  payload.descriptor(), changedCoverageBytes(payload.canonicalUtf8()))
              : payload);
    }
    return new ReopenedAnalysisStepPublication(
        original.reference(), original.receipt(), payloads, original.archiveManifestPayload());
  }

  private static ReopenedModulePublication changedCoverage(ReopenedModulePublication original) {
    List<VerifiedCanonicalPayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      payloads.add(
          EntryEvidenceContract.COVERAGE_FILE.equals(payload.descriptor().fileName())
              ? new VerifiedCanonicalPayload(
                  payload.descriptor(), changedCoverageBytes(payload.canonicalUtf8()))
              : payload);
    }
    return new ReopenedModulePublication(original.reference(), original.receipt(), payloads);
  }

  private static ImmutableBytes changedCoverageBytes(ImmutableBytes original) {
    String content = new String(original.copyToByteArray(), StandardCharsets.UTF_8);
    List<String> lines = new ArrayList<>();
    for (String raw : content.split("\\n", -1)) {
      if (raw.isEmpty()) continue;
      ObjectNode record =
          (ObjectNode)
              JSON.parseCanonical(ImmutableBytes.copyOf(raw.getBytes(StandardCharsets.UTF_8)));
      if ("REQUEST_COVERAGE".equals(record.path("recordType").asText())) {
        record.with("payload").withArray("pageContexts").add("page:orphan");
      }
      lines.add(new String(JSON.encodeCanonical(record).copyToByteArray(), StandardCharsets.UTF_8));
    }
    return ImmutableBytes.copyOf((String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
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
    int length = 0;
    for (byte[] value : values) length += value.length;
    ByteBuffer result = ByteBuffer.allocate(length);
    for (byte[] value : values) result.put(value);
    return result.array();
  }

  private record InstalledV2(
      CanonicalModuleArtifactStore modules,
      ModulePublicationReference moduleReference,
      CanonicalAnalysisStepArtifactStore steps,
      AnalysisStepPublicationReference stepReference,
      SelectedSourceBasis basis,
      ArtifactControls controls,
      List<String> entryIds,
      OntologyMaterialInput input) {}

  private record InstalledV1(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      AnalysisStepPublicationReference stepReference,
      SelectedSourceBasis basis,
      ArtifactControls controls,
      List<String> entryIds,
      OntologyMaterialInput input) {}

  private static final class CountingModuleStore implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private final AtomicInteger reopenCalls = new AtomicInteger();
    private volatile ReopenedModulePublication replacement;

    private CountingModuleStore(CanonicalModuleArtifactStore delegate) {
      this.delegate = delegate;
    }

    @Override
    public InstalledModulePublication install(ModuleInstallRequest request) {
      return delegate.install(request);
    }

    @Override
    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      return delegate.resolveArtifactPolicy(key);
    }

    @Override
    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      reopenCalls.incrementAndGet();
      ReopenedModulePublication changed = replacement;
      return changed == null ? delegate.reopen(reference) : changed;
    }

    private void replaceWithChangedCoverage(ReopenedModulePublication original) {
      replacement = changedCoverage(original);
    }

    private int reopenCalls() {
      return reopenCalls.get();
    }
  }

  private static final class CountingStepStore implements CanonicalAnalysisStepArtifactStore {
    private final CanonicalAnalysisStepArtifactStore delegate;
    private final AtomicInteger reopenCalls = new AtomicInteger();
    private volatile ReopenedAnalysisStepPublication replacement;

    private CountingStepStore(CanonicalAnalysisStepArtifactStore delegate) {
      this.delegate = delegate;
    }

    @Override
    public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
      return delegate.install(request);
    }

    @Override
    public ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference) {
      reopenCalls.incrementAndGet();
      ReopenedAnalysisStepPublication changed = replacement;
      return changed == null ? delegate.reopen(reference) : changed;
    }

    private void replaceAfterReopenWithChangedIndex(ReopenedAnalysisStepPublication original) {
      replacement = changedIndex(original);
    }

    private void replaceWithChangedCoverage(ReopenedAnalysisStepPublication original) {
      replacement = changedCoverage(original);
    }

    private int reopenCalls() {
      return reopenCalls.get();
    }
  }
}
