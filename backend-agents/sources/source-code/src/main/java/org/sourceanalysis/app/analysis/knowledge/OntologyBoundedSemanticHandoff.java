package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Extracts only bound metadata from byte-verified v11 material, without replaying its seed. */
final class OntologyBoundedSemanticHandoff {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final int MAX_METADATA_BYTES = 8 * 1024 * 1024;
  private static final Set<String> FILES = Set.of(OntologyCatalogPublisher.CATALOG_FILE,
      OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.ADMISSION_FILE,
      OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE);

  record Result(ModulePublicationReference checkpoint, OntologyRunInputs inputs,
      SelectedSourceBasis basis, OntologyRunOutput original, ObjectNode scope,
      List<ArtifactDescriptor> descriptors, long metadataBytes, int skippedTrees,
      int sourceTreesMaterialized, long verifiedBytes, long capturedBytes,
      ObjectNode selectedProtectedMember, String selectedProtectedRecordPath, ObjectNode currentOrigin) {
    Result {
      currentOrigin = currentOrigin == null ? null : currentOrigin.deepCopy();
      selectedProtectedMember = selectedProtectedMember == null ? null : selectedProtectedMember.deepCopy();
    }
    @Override public ObjectNode currentOrigin() { return currentOrigin == null ? null : currentOrigin.deepCopy(); }
    @Override public ObjectNode selectedProtectedMember() {
      return selectedProtectedMember == null ? null : selectedProtectedMember.deepCopy();
    }
  }

  private record Span(long start, long end) {}
  private record SelectedMember(Span span, int index) {}
  private record Catalog(ObjectNode root, ObjectNode state, String catalogHash,
      String stateHash, String provenanceHash, String archivedRefsHash,
      long metadataBytes, int skippedTrees, int sourceTreesMaterialized,
      ObjectNode selectedProtectedMember, String selectedProtectedRecordPath) {}

  static Result open(CanonicalModuleArtifactStore store, ModulePublicationReference ref) {
    return open(store, ref, null);
  }

  /** Selects one saved native member; it does not authenticate BUILD/PATCH authority. */
  static Result openSelected(CanonicalModuleArtifactStore store, ModulePublicationReference ref,
      String originalRecordKey) {
    if (originalRecordKey == null || originalRecordKey.isBlank()) throw invalid();
    return open(store, ref, originalRecordKey);
  }

  private static Result open(CanonicalModuleArtifactStore store, ModulePublicationReference ref,
      String originalRecordKey) {
    try {
      if (!(ref.address() instanceof AnalysisStepModuleAddress address)
          || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
          || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();
      var verified = store.readVerifiedPublicationBytes(ref, FILES);
      var receipt = verified.receipt();
      if (!ref.address().equals(receipt.address()) || !ref.moduleReceiptId().equals(receipt.moduleReceiptId())
          || !ref.moduleArtifactRoot().equals(receipt.moduleArtifactRoot()) || !"v11".equals(receipt.moduleVersion())
          || receipt.status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
          || !receipt.gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))
          || verified.payloads().size() != 5) throw invalid();
      Map<String, CanonicalModuleArtifactStore.VerifiedPayloadBytes> payloads = new HashMap<>();
      for (var payload : verified.payloads())
        if (payloads.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalid();
      var catalogPayload = payload(store, payloads, OntologyCatalogPublisher.CATALOG_FILE,
          OntologyCatalogPublisher.CATALOG_TYPE, "ontology-semantic-handoff-catalog-v1",
          CanonicalMediaType.APPLICATION_JSON, PublicContentExposure.METADATA_ONLY);
      Catalog parsed = extractCatalog(catalogPayload.bytes(), originalRecordKey);
      ObjectNode root = parsed.root(), state = parsed.state();
      if (!catalogPayload.descriptor().artifactId().value().equals(root.path("artifactId").asText())
          || !OntologyCatalogPublisher.CATALOG_TYPE.equals(root.path("artifactType").asText())
          || !"ontology-semantic-handoff-catalog-v1".equals(root.path("schemaVersion").asText())
          || !"ontology-semantic-handoff-state-v1".equals(state.path("schemaVersion").asText())) throw invalid();
      ObjectNode coverage = document(store, payloads, OntologyCatalogPublisher.COVERAGE_FILE,
          OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-semantic-handoff-coverage-v1");
      ObjectNode admission = document(store, payloads, OntologyCatalogPublisher.ADMISSION_FILE,
          OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-semantic-handoff-admission-v1");
      List<ObjectNode> log = rows(store, payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
          OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-semantic-handoff-log-v1");
      List<ObjectNode> maps = rows(store, payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
          OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-semantic-handoff-source-map-v1");
      if (!fields(coverage).equals(Set.of("schemaVersion", "catalogSha256", "semanticStateSha256", "sealingProvenanceSha256", "historicalOutput", "execution", "counts"))
          || !fields(admission).equals(Set.of("schemaVersion", "catalogSha256", "coverageSha256", "admission", "formallyAdmitted", "semanticReviewState"))
          || !parsed.catalogHash().equals(coverage.path("catalogSha256").asText())
          || !parsed.stateHash().equals(coverage.path("semanticStateSha256").asText())
          || !parsed.provenanceHash().equals(coverage.path("sealingProvenanceSha256").asText())
          || !coverage.path("catalogSha256").equals(admission.path("catalogSha256"))
          || !hash(coverage).equals(admission.path("coverageSha256").asText())
          || !"WITHHELD".equals(admission.path("admission").asText())
          || !admission.path("formallyAdmitted").isBoolean() || admission.path("formallyAdmitted").asBoolean()
          || !same(root.path("sourceBasis"), state.path("sourceBasis"))
          || !same(root.path("scope"), state.path("scope"))
          || !same(coverage.path("historicalOutput"), state.path("originalOutput"))) throw invalid();
      ObjectNode execution = object(coverage.path("execution"));
      if (!fields(execution).equals(Set.of("tasks", "modelStarts")) || !execution.path("tasks").isArray()
          || !execution.path("tasks").isEmpty() || !execution.path("modelStarts").isIntegralNumber()
          || execution.path("modelStarts").longValue() != 0) throw invalid();
      AnalysisRunRequest request = new OntologyRuntimeCodec().requestFromJson(object(state.path("sourceRequest")));
      OntologyRunInputs inputs = request.ontologyInputs(); SelectedSourceBasis basis = request.selectedSourceBasis();
      ObjectNode output = object(state.path("originalOutput"));
      if (!fields(output).equals(Set.of("kind", "singleCheckpoint", "catalogCheckpoint", "evidencePublication", "sourceBasis", "manifestFingerprint", "executionComplete", "contractComplete", "requiredScopeComplete", "semanticReviewState"))
          || !output.path("singleCheckpoint").isNull() || !output.path("executionComplete").isBoolean()
          || !output.path("contractComplete").isBoolean() || !output.path("requiredScopeComplete").isBoolean()) throw invalid();
      OntologyRunOutput original = new OntologyRunOutput(OntologyRunOutput.Kind.valueOf(output.path("kind").asText()), null,
          OntologyPublicationSupport.metadataModuleReference(object(output.path("catalogCheckpoint"))),
          inputs.evidenceInput().step05Reference(), basis, inputs.manifestFingerprint(), output.path("executionComplete").booleanValue(),
          output.path("contractComplete").booleanValue(), output.path("requiredScopeComplete").booleanValue(), output.path("semanticReviewState").asText());
      if (original.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG || inputs.operation() != OntologyRunInputs.Operation.CATALOG
          || inputs.scopeSelection() == null || !same(OntologyPublicationSupport.metadataNode(original), output)
          || !same(OntologyPublicationSupport.metadataNode(basis), state.path("sourceBasis"))
          || !original.semanticReviewState().equals(admission.path("semanticReviewState").asText())) throw invalid();
      ObjectNode binding = object(state.path("reviewedBinding")), origin = object(state.path("currentOrigin"));
      if (!fields(binding).equals(Set.of("sourceBasis", "parentCheckpoint", "scope", "budget"))
          || !fields(origin).equals(Set.of("checkpoint", "catalogDescriptor"))
          || !same(binding.path("sourceBasis"), state.path("sourceBasis")) || !same(binding.path("scope"), state.path("scope"))) throw invalid();
      OntologyRefinementInput.Scope.reopen(object(state.path("scope")));
      OntologyRefinementInput.Budget.reopen(object(binding.path("budget")));
      ModulePublicationReference current = OntologyPublicationSupport.metadataModuleReference(object(origin.path("checkpoint")));
      ModulePublicationReference reviewed = OntologyPublicationSupport.metadataModuleReference(object(binding.path("parentCheckpoint")));
      ArtifactDescriptor descriptor = OntologyPublicationSupport.metadataValue(object(origin.path("catalogDescriptor")), ArtifactDescriptor.class);
      if (!OntologyCatalogPublisher.CATALOG_FILE.equals(descriptor.fileName())
          || !OntologyCatalogPublisher.CATALOG_TYPE.equals(descriptor.artifactType())
          || !"ontology-protected-by-target-catalog-v1".equals(descriptor.schemaVersion())
          || descriptor.mediaType() != CanonicalMediaType.APPLICATION_JSON) throw invalid();
      Set<ArtifactReference> upstream = new HashSet<>(); upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
      for (var parent : List.of(current, reviewed)) upstream.add(new ArtifactReference(ArtifactId.parse(parent.moduleReceiptId().value()), parent.moduleReceiptSha256()));
      if (upstream.size() != receipt.upstreamArtifacts().size() || !upstream.equals(new HashSet<>(receipt.upstreamArtifacts()))) throw invalid();
      ObjectNode logHeader = header("ontology-semantic-handoff-log-v1", OntologyCatalogPublisher.REFINEMENT_TYPE);
      ObjectNode entry = logHeader.deepCopy().put("recordKind", "HANDOFF_BINDING").put("catalogSha256", parsed.catalogHash())
          .put("semanticStateSha256", parsed.stateHash()).put("sealingProvenanceSha256", parsed.provenanceHash());
      ObjectNode mapHeader = header("ontology-semantic-handoff-source-map-v1", OntologyCatalogPublisher.SOURCE_MAP_TYPE);
      if (log.size() != 2 || maps.size() != 2 || !same(log.get(0), logHeader) || !same(log.get(1), entry)
          || !same(maps.get(0), mapHeader)) throw invalid();
      ObjectNode map = maps.get(1);
      if (!fields(map).equals(Set.of("schemaVersion", "artifactType", "recordKind", "currentOrigin", "reviewedBinding", "archivedFieldRefs", "sealingProvenanceSha256"))
          || !"ontology-semantic-handoff-source-map-v1".equals(map.path("schemaVersion").asText())
          || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(map.path("artifactType").asText())
          || !"HANDOFF_ORIGINS".equals(map.path("recordKind").asText()) || !same(map.path("currentOrigin"), origin)
          || !same(map.path("reviewedBinding"), binding) || !parsed.archivedRefsHash().equals(hash(map.path("archivedFieldRefs")))
          || !parsed.provenanceHash().equals(map.path("sealingProvenanceSha256").asText())) throw invalid();
      return new Result(ref, inputs, basis, original, object(state.path("scope")).deepCopy(),
          List.copyOf(receipt.payloadArtifacts()), parsed.metadataBytes(), parsed.skippedTrees(),
          parsed.sourceTreesMaterialized(), verified.verifiedBytes(), verified.capturedBytes(),
          parsed.selectedProtectedMember(), parsed.selectedProtectedRecordPath(), object(state.path("currentOrigin")));
    } catch (RuntimeException failure) { throw failure; }
    catch (Exception failure) { throw invalid(); }
  }

  private static Catalog extractCatalog(ImmutableBytes bytes) throws Exception {
    return extractCatalog(bytes, null);
  }

  private static Catalog extractCatalog(ImmutableBytes bytes, String originalRecordKey) throws Exception {
    ObjectNode root = JsonNodeFactory.instance.objectNode(), state = JsonNodeFactory.instance.objectNode();
    List<Span> catalogFields = new ArrayList<>(); Span stateSpan = null, provenance = null, archivedRefs = null;
    SelectedMember selectedMember = null;
    long metadataBytes = 0; int skipped = 0;
    JsonFactory factory = new JsonFactory(); factory.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    try (InputStream input = bytes.openStream(); JsonParser parser = factory.createParser(input)) {
      if (parser.nextToken() != JsonToken.START_OBJECT) throw invalid();
      Set<String> rootFields = new HashSet<>();
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
        String name = parser.currentName(); if (!rootFields.add(name)) throw invalid();
        long fieldStart = parser.currentTokenLocation().getByteOffset(); parser.nextToken();
        long start = parser.currentTokenLocation().getByteOffset();
        if ("semanticState".equals(name)) {
          if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
          Set<String> stateFields = new HashSet<>();
          while (parser.nextToken() != JsonToken.END_OBJECT) {
            String field = parser.currentName(); if (!stateFields.add(field)) throw invalid(); parser.nextToken();
            long begin = parser.currentTokenLocation().getByteOffset();
            if ("currentProjection".equals(field)) {
              if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
              while (parser.nextToken() != JsonToken.END_OBJECT) {
                String projectionField = parser.currentName(); parser.nextToken();
                long projectionBegin = parser.currentTokenLocation().getByteOffset();
                if (originalRecordKey != null && "protectedRecords".equals(projectionField)) {
                  if (selectedMember != null) throw invalid();
                  selectedMember = locateProtectedMember(parser, originalRecordKey);
                } else parser.skipChildren();
                parser.finishToken();
                if ("archivedFieldRefs".equals(projectionField)) archivedRefs = new Span(projectionBegin, parser.currentLocation().getByteOffset());
              }
              skipped++;
            } else {
              parser.skipChildren(); parser.finishToken(); long end = parser.currentLocation().getByteOffset();
              if ("sealingProvenance".equals(field)) { provenance = new Span(begin, end); skipped++; }
              else if ("reviewedKnowledge".equals(field)) skipped++;
              else {
                Span span = new Span(begin, end); metadataBytes += span.end() - span.start();
                state.set(field, smallValue(bytes, span));
              }
            }
          }
          if (!stateFields.equals(Set.of("schemaVersion", "currentProjection", "reviewedKnowledge", "sourceRequest", "originalOutput", "sourceBasis", "scope", "currentOrigin", "reviewedBinding", "sealingProvenance"))) throw invalid();
          stateSpan = new Span(start, parser.currentLocation().getByteOffset());
        } else {
          parser.skipChildren(); parser.finishToken(); Span span = new Span(start, parser.currentLocation().getByteOffset());
          metadataBytes += span.end() - span.start(); root.set(name, smallValue(bytes, span));
        }
        if (!Set.of("artifactId", "artifactType").contains(name)) catalogFields.add(new Span(fieldStart, parser.currentLocation().getByteOffset()));
      }
      if (!rootFields.equals(Set.of("artifactId", "artifactType", "schemaVersion", "sourceBasis", "scope", "semanticState"))
          || parser.nextToken() != null || stateSpan == null || provenance == null || archivedRefs == null) throw invalid();
    }
    ObjectNode selected = null;
    if (originalRecordKey != null) {
      if (selectedMember == null) throw invalid();
      JsonNode value = smallValue(bytes, selectedMember.span());
      if (!(value instanceof ObjectNode object)
          || !object.path("conservation").isBoolean() || !object.path("conservation").booleanValue()
          || !object.path("dependenciesClosed").isBoolean() || !object.path("dependenciesClosed").booleanValue()
          || !originalRecordKey.equals(object.path("evidence").path("id").asText())
          || !originalRecordKey.equals(object.path("record").path("key").asText())
          || !"relations".equals(object.path("record").path("kind").asText())) throw invalid();
      selected = object;
      metadataBytes += selectedMember.span().end() - selectedMember.span().start();
    }
    return new Catalog(root, state, hashSpans(bytes, catalogFields, true), hashSpans(bytes, List.of(stateSpan), false),
        hashSpans(bytes, List.of(provenance), false), hashSpans(bytes, List.of(archivedRefs), false), metadataBytes, skipped,
        (state.has("currentProjection") ? 1 : 0) + (state.has("reviewedKnowledge") ? 1 : 0)
            + (state.has("sealingProvenance") ? 1 : 0), selected, selectedMember == null ? null
            : "/semanticState/currentProjection/protectedRecords/" + selectedMember.index() + "/record");
  }

  private static SelectedMember locateProtectedMember(JsonParser parser, String key) throws Exception {
    if (parser.currentToken() != JsonToken.START_ARRAY) throw invalid();
    SelectedMember selected = null;
    int index = 0;
    while (parser.nextToken() != JsonToken.END_ARRAY) {
      if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
      long start = parser.currentTokenLocation().getByteOffset();
      String evidenceId = null, recordKey = null;
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        String field = parser.currentName();
        if (parser.nextToken() == null) throw invalid();
        if ("evidence".equals(field)) evidenceId = memberIdentity(parser, "id");
        else if ("record".equals(field)) recordKey = memberIdentity(parser, "key");
        else parser.skipChildren();
      }
      if (key.equals(evidenceId) || key.equals(recordKey)) {
        if (selected != null || !key.equals(evidenceId) || !key.equals(recordKey)) throw invalid();
        selected = new SelectedMember(new Span(start, parser.currentLocation().getByteOffset()), index);
      }
      index++;
    }
    return selected;
  }

  private static String memberIdentity(JsonParser parser, String field) throws Exception {
    if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
    String identity = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      String name = parser.currentName();
      if (parser.nextToken() == null) throw invalid();
      if (field.equals(name)) {
        if (parser.currentToken() != JsonToken.VALUE_STRING) throw invalid();
        identity = parser.getText();
      } else parser.skipChildren();
    }
    return identity;
  }

  private static JsonNode smallValue(ImmutableBytes bytes, Span span) throws Exception {
    long size = span.end() - span.start(); if (size < 0 || size > MAX_METADATA_BYTES) throw invalid();
    try (InputStream input = bytes.openStream()) { input.skipNBytes(span.start());
      byte[] raw = input.readNBytes((int) size); if (raw.length != size) throw invalid();
      return JSON.parseCanonical(ImmutableBytes.copyOf(raw)); }
  }

  private static String hashSpans(ImmutableBytes bytes, List<Span> spans, boolean object) throws Exception {
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    if (object) digest.update((byte) '{'); long position = 0; boolean first = true;
    try (InputStream input = bytes.openStream()) {
      byte[] buffer = new byte[8192];
      for (Span span : spans) {
        if (span.start() < position || span.end() < span.start()) throw invalid();
        input.skipNBytes(span.start() - position); position = span.start();
        if (object && !first) digest.update((byte) ','); first = false;
        long remaining = span.end() - span.start();
        while (remaining > 0) { int n = input.read(buffer, 0, (int) Math.min(buffer.length, remaining));
          if (n < 0) throw invalid(); digest.update(buffer, 0, n); remaining -= n; position += n; }
      }
    }
    if (object) digest.update((byte) '}'); return HexFormat.of().formatHex(digest.digest());
  }

  private static CanonicalModuleArtifactStore.VerifiedPayloadBytes payload(CanonicalModuleArtifactStore store, Map<String, CanonicalModuleArtifactStore.VerifiedPayloadBytes> payloads, String file, String type, String schema, CanonicalMediaType media, PublicContentExposure exposure) {
    var value = payloads.get(file); if (value == null || !type.equals(value.descriptor().artifactType()) || !schema.equals(value.descriptor().schemaVersion()) || value.descriptor().mediaType() != media) throw invalid();
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy.mediaType() != media || policy.publicContentExposure() != exposure || policy.envelopeKind() != (media == CanonicalMediaType.APPLICATION_JSON ? CanonicalEnvelopeKind.STANDALONE_JSON : CanonicalEnvelopeKind.CANONICAL_JSONL)
        || !value.descriptor().artifactId().value().startsWith(policy.artifactIdPrefix() + ":")) throw invalid(); return value;
  }
  private static ObjectNode document(CanonicalModuleArtifactStore store, Map<String, CanonicalModuleArtifactStore.VerifiedPayloadBytes> payloads, String file, String type, String schema) {
    var value = payload(store, payloads, file, type, schema, CanonicalMediaType.APPLICATION_JSON, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    ObjectNode document = OntologyPublicationSupport.standaloneDocument(new VerifiedCanonicalPayload(value.descriptor(), value.bytes()), file, type, schema);
    document.remove(List.of("artifactId", "artifactType")); return document;
  }
  private static List<ObjectNode> rows(CanonicalModuleArtifactStore store, Map<String, CanonicalModuleArtifactStore.VerifiedPayloadBytes> payloads, String file, String type, String schema) {
    return OntologyPublicationSupport.parseCanonicalJsonl(payload(store, payloads, file, type, schema, CanonicalMediaType.APPLICATION_X_NDJSON, PublicContentExposure.METADATA_ONLY).bytes());
  }
  private static ObjectNode header(String schema, String type) { return JsonNodeFactory.instance.objectNode().put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER"); }
  private static ObjectNode object(JsonNode value) { if (!(value instanceof ObjectNode result)) throw invalid(); return result; }
  private static Set<String> fields(JsonNode value) { Set<String> names = new HashSet<>(); value.fieldNames().forEachRemaining(names::add); return names; }
  private static boolean same(JsonNode a, JsonNode b) { return JSON.encodeCanonical(a).equals(JSON.encodeCanonical(b)); }
  private static String hash(JsonNode value) { return OntologyRefinementImport.sha256(JSON.encodeCanonical(value).copyToByteArray()); }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("invalid persisted semantic handoff"); }
}
