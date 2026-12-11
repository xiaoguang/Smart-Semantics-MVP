package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceReader;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Reopens only a frozen, independently selected Step 05 entry-evidence directory. */
public final class OntologyMaterialAdapter {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private final CanonicalModuleArtifactStore modules;
  private final CanonicalAnalysisStepArtifactStore steps;
  private final Supplier<SelectedSourceBasis> independentReopen;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();

  public OntologyMaterialAdapter(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Supplier<SelectedSourceBasis> independentReopen) {
    this.modules = Objects.requireNonNull(modules, "moduleStore");
    this.steps = Objects.requireNonNull(steps, "stepStore");
    this.independentReopen = Objects.requireNonNull(independentReopen, "independentReopen");
  }

  public OntologyEvidenceCorpus reopen(OntologyMaterialInput input) {
    Objects.requireNonNull(input, "input");
    // This check intentionally precedes invocation of the provider.
    if (input.independentlySelectedBasis().kind() != SelectedSourceBasis.Kind.PREPARED_V1) {
      throw invalid();
    }
    SelectedSourceBasis independentlyReopened =
        Objects.requireNonNull(independentReopen.get(), "independent source basis");
    if (!input.independentlySelectedBasis().equals(independentlyReopened)) throw invalid();

    EntryEvidenceReader reader = new EntryEvidenceReader(modules, steps);
    EntryEvidenceReader.Directory directory;
    if (EntryEvidenceContract.hasFrontendRequestContext(input.entrySchema())) {
      directory =
          reader.reopenWithFrontendRequestContext(
              input.step05Reference(),
              input.expectedRunId(),
              input.independentlySelectedBasis(),
              input.expectedControls(),
              input.entrySchema());
    } else if (EntryEvidenceContract.ENTRY_SCHEMA.equals(input.entrySchema())) {
      ReopenedAnalysisStepPublication step = steps.reopen(input.step05Reference());
      if (!step.reference().equals(input.step05Reference())
          || !input.step05Reference().address().runId().equals(input.expectedRunId())
          || !step.receipt().controls().equals(input.expectedControls())) {
        throw invalid();
      }
      directory = reader.reopen(input.step05Reference());
      verifyLegacyMaterialMetadata(directory, input);
    } else {
      throw invalid();
    }

    LinkedHashMap<String, ImmutableBytes> entries = new LinkedHashMap<>();
    for (EntryEvidenceReader.EntryDocument document : directory.entries()) {
      // Reader has already authenticated each canonical object and its directory entry ID.
      // The corpus owner performs its own eager canonical and source-key admission once.
      if (entries.put(document.entryId(), document.canonicalJson()) != null)
        throw invalid();
    }
    ObjectNode index = object(canonicalJson.parseCanonical(directory.indexCanonicalJson()));
    ObjectNode provenance = provenance(index, directory, input);
    return OntologyEvidenceCorpus.takeCanonicalOwnership(
        OntologyEvidenceCorpus.sourceKeyFor(input.independentlySelectedBasis()),
        entries,
        provenance);
  }

  public static final String SAVED_FRONTEND_ENTRY_SCHEMA = "ontology-reading-entry-with-saved-frontend";
  public static final String SAVED_FRONTEND_DIRECTORY_SCHEMA = "ontology-reading-directory-with-saved-frontend";

  /** Produces a reading projection, not a newly published Step05 or a semantic decision. */
  public OntologyEvidenceCorpus withSavedFrontend(OntologyEvidenceCorpus base,
      EntryEvidenceReader.VerifiedFrontendSlice frontend) {
    Objects.requireNonNull(frontend, "authenticated frontend slice");
    if (!base.sourceKey().equals(OntologyEvidenceCorpus.sourceKeyFor(frontend.basis()))) throw invalid();
    return projectVerifiedFrontend(base, frontend.rows(), frontend.binding());
  }

  /** Pure projection used by the authenticated entry; this method grants no source authority. */
  static OntologyEvidenceCorpus projectSavedFrontend(OntologyEvidenceCorpus base, ArrayNode rows, ObjectNode binding) {
    return projectFrontend(base, rows, binding, false);
  }

  /** Only the authenticated slice path can select ordered byte ownership for derived entries. */
  private static OntologyEvidenceCorpus projectVerifiedFrontend(
      OntologyEvidenceCorpus base, ArrayNode rows, ObjectNode binding) {
    return projectFrontend(base, rows, binding, true);
  }

  private static OntologyEvidenceCorpus projectFrontend(
      OntologyEvidenceCorpus base, ArrayNode rows, ObjectNode binding, boolean verifiedSlice) {
    if (!materialHash(rows).equals(binding.path("rowsSha256").asText()) || rows.isEmpty()) throw invalid();
    Map<String, ObjectNode> fronts = new LinkedHashMap<>(), units = new LinkedHashMap<>(), requests = new LinkedHashMap<>();
    for (String id : base.entryIds()) {
      ObjectNode front = JSON.objectNode(); front.putArray("requestUses"); front.putArray("candidateRequestUses");
      front.putArray("units"); front.putArray("pageContexts"); fronts.put(id, front);
    }
    ObjectNode header = object(rows.get(0).path("header"));
    for (int i = 1; i < rows.size(); i++) {
      ObjectNode row = object(rows.get(i)), value = object(row.path("payload"));
      String type = row.path("recordType").asText();
      for (JsonNode unit : requiredArray(value, "units")) {
        String id = unit.path("sourceUnitId").asText();
        if (id.isBlank()) throw invalid();
        ObjectNode prior = units.putIfAbsent(id, object(unit));
        if (prior != null && !prior.equals(unit)) throw invalid();
      }
      if (type.equals("REQUEST_COVERAGE")) {
        String id = value.path("requestId").asText();
        if (id.isBlank() || requests.putIfAbsent(id, value) != null) throw invalid();
        for (JsonNode entry : requiredArray(value, "entryIds")) {
          ObjectNode front = fronts.get(entry.asText()); if (front == null) throw invalid();
          ObjectNode use = JSON.objectNode(); use.set("request", value.path("request").deepCopy());
          use.set("resolution", value.path("resolution").deepCopy()); use.set("reason", value.path("reason").deepCopy());
          use.set("candidateEntryIds", value.path("entryIds").deepCopy()); use.set("pageContexts", value.path("pageContexts").deepCopy());
          ArrayNode refs = use.putArray("sourceUnitIds");
          for (JsonNode unit : requiredArray(value, "units")) refs.add(unit.path("sourceUnitId").asText());
          boolean included = false;
          for (JsonNode admitted : requiredArray(value, "includedEntryIds")) if (entry.equals(admitted)) included = true;
          ((ArrayNode)front.path(included ? "requestUses" : "candidateRequestUses")).add(use);
          addFrontendUnits(front, requiredArray(value, "units"));
        }
      } else if (type.equals("PAGE_CONTEXT_COVERAGE")) {
        for (JsonNode entry : requiredArray(value, "includedEntryIds")) {
          ObjectNode front = fronts.get(entry.asText()); if (front == null) throw invalid();
          ((ArrayNode)front.path("pageContexts")).add(value.path("context").deepCopy());
          addFrontendUnits(front, requiredArray(value, "units"));
        }
      } else throw invalid();
    }
    boolean canonicalOwner = verifiedSlice && base.entryBytes() != null;
    LinkedHashMap<String, JsonNode> projected = new LinkedHashMap<>();
    LinkedHashMap<String, ImmutableBytes> projectedBytes = new LinkedHashMap<>();
    CanonicalJsonCodec codec = canonicalOwner ? new CanonicalJsonCodec() : null;
    ObjectNode proof = binding.deepCopy().put("recipe", "saved-frontend-with-fresh-java-and-persistence");
    ArrayNode receipts = proof.putArray("entryReceipts");
    for (String id : base.entryIds()) {
      ObjectNode before = object(base.entry(id)), front = fronts.get(id), after = before;
      // The same exact request location must not acquire different method, arguments or address.
      for (String uses : List.of("requestUses", "candidateRequestUses")) for (JsonNode use : before.path("frontend").path(uses)) {
        JsonNode request = use.path("request"), saved = requests.get(request.path("requestId").asText());
        if (saved == null) throw invalid();
        var fields = request.fields();
        while (fields.hasNext()) {
          var field = fields.next();
          if (!Set.of("wrapperPath", "supportingSourceUnits").contains(field.getKey())
              && !field.getValue().equals(saved.path("request").path(field.getKey()))) throw invalid();
        }
      }
      var sortedUnits = new java.util.ArrayList<JsonNode>(); front.path("units").forEach(sortedUnits::add);
      sortedUnits.sort((a, b) -> java.util.Arrays.compareUnsigned(
          a.path("sourceUnitId").asText().getBytes(StandardCharsets.UTF_8),
          b.path("sourceUnitId").asText().getBytes(StandardCharsets.UTF_8)));
      ArrayNode orderedUnits = front.putArray("units"); sortedUnits.forEach(orderedUnits::add);
      ObjectNode receipt = receipts.addObject().put("entryId", id)
          .put("contextMembershipBasis", "SAVED_PAGE_REQUEST_MEMBERSHIP")
          .put("baseFrontendSha256", materialHash(before.path("frontend")))
          .put("savedFrontendSha256", materialHash(front))
          .put("javaSha256", materialHash(before.path("java")))
          .put("persistenceSha256", materialHash(before.path("persistence")))
          .put("baseSourceRefsSha256", materialHash(before.path("sourceRefs")))
          .put("unselectedBaseFrontend", "RETAINED_IN_ORIGINAL_STEP05");
      if (before.has("artifactId")) receipt.set("baseEntryArtifactId", before.path("artifactId").deepCopy());
      JsonNode oldReferences = before.path("sourceRefs"), oldLimitations = before.path("limitations");
      after.remove(List.of("artifactId", "artifactType", "producer"));
      after.put("schemaVersion", SAVED_FRONTEND_ENTRY_SCHEMA); after.set("frontend", front);
      String status = !front.path("requestUses").isEmpty() ? "MATCHED"
          : !front.path("candidateRequestUses").isEmpty() ? "MATCHING_LIMITATIONS" : "NO_MATCHED_REQUEST";
      ObjectNode coverage = before.path("coverage").isObject() ? object(before.path("coverage")).deepCopy() : JSON.objectNode();
      coverage.put("frontendStatus", status); after.set("coverage", coverage);
      ArrayNode references = after.putArray("sourceRefs");
      for (JsonNode ref : oldReferences) if (!"FRONTEND_UNIT".equals(ref.path("kind").asText())) references.add(ref.deepCopy());
      for (JsonNode unit : front.path("units")) {
        ObjectNode ref = references.addObject().put("kind", "FRONTEND_UNIT")
            .put("reference", "frontend-unit:" + unit.path("sourceUnitId").asText())
            .put("path", unit.path("path").asText()).put("sourceSha256", unit.path("sourceSha256").asText());
        ref.putNull("sourceIdentity"); ref.set("range", unit.path("sourceUnitRange").deepCopy());
      }
      ArrayNode limitations = after.putArray("limitations"), retired = receipt.putArray("retiredFrontendDiagnostics");
      for (JsonNode limitation : oldLimitations)
        (limitation.path("code").asText().startsWith("FRONTEND_") ? retired : limitations).add(limitation.deepCopy());
      if (canonicalOwner) {
        // Validate before UTF-8 conversion so malformed Unicode cannot be replaced silently.
        try { codec.writeCanonical(after, java.io.OutputStream.nullOutputStream()); }
        catch (java.io.IOException impossible) { throw new IllegalStateException("cannot validate projected entry", impossible); }
        projectedBytes.put(id, ImmutableBytes.copyOf(after.toString().getBytes(StandardCharsets.UTF_8)));
      }
      else projected.put(id, after);
    }
    ObjectNode provenance = base.provenance();
    provenance.set("frontendCoverage", rows.deepCopy());
    if (provenance.path("entryDirectory").isObject()) {
      ObjectNode directory = object(provenance.get("entryDirectory"));
      proof.put("baseDirectorySha256", materialHash(directory));
      directory.remove(List.of("artifactId", "artifactType", "producer"));
      directory.put("schemaVersion", SAVED_FRONTEND_DIRECTORY_SCHEMA);
      ObjectNode effectiveHeader = directory.path("header").isObject() ? object(directory.path("header")) : directory.putObject("header");
      for (String name : List.of("frontendPublication", "frontendStatus", "frontendFiles", "frontendDiagnostics", "frontendPageContextCount"))
        if (header.has(name)) effectiveHeader.set(name, header.get(name).deepCopy());
    }
    provenance.set("savedFrontendProjection", proof);
    var result = canonicalOwner
        ? OntologyEvidenceCorpus.takeProjectedOwnership(base.sourceKey(), projectedBytes, provenance)
        : OntologyEvidenceCorpus.takeOwnership(base.sourceKey(), projected, provenance);
    return base.sourceSupport().isEmpty() ? result : result.withSourceSupport(base.sourceSupport().orElseThrow());
  }

  private static void addFrontendUnits(ObjectNode front, ArrayNode additions) {
    ArrayNode units = (ArrayNode)front.path("units");
    for (JsonNode unit : additions) {
      boolean found = false;
      for (JsonNode old : units) if (old.path("sourceUnitId").equals(unit.path("sourceUnitId"))) {
        if (!old.equals(unit)) throw invalid(); found = true; break;
      }
      if (!found) units.add(unit.deepCopy());
    }
  }
  private static ArrayNode requiredArray(ObjectNode object, String field) {
    if (!(object.get(field) instanceof ArrayNode value)) throw invalid(); return value;
  }
  private static String materialHash(JsonNode value) {
    try { return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray())); }
    catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
  }

  private void verifyLegacyMaterialMetadata(
      EntryEvidenceReader.Directory directory, OntologyMaterialInput input) {
    ObjectNode index = object(canonicalJson.parseCanonical(directory.indexCanonicalJson()));
    ObjectNode header = object(index.get("header"));
    ObjectNode expectedBasis = selectedBasisWire(input.independentlySelectedBasis());
    if (!expectedBasis.equals(header.get("sourceBasis"))
        || !input
            .independentlySelectedBasis()
            .snapshotId()
            .value()
            .equals(header.path("sourceSnapshotId").asText())
        || !publicationWire(input.independentlySelectedBasis().preparedSource().publication())
            .equals(header.path("sourceInventory").path("publication"))) {
      throw invalid();
    }
  }

  private ObjectNode provenance(
      ObjectNode index, EntryEvidenceReader.Directory directory, OntologyMaterialInput input) {
    ObjectNode header = object(index.get("header"));
    ObjectNode result = JSON.objectNode();
    result.set("sourceBasis", selectedBasisWire(input.independentlySelectedBasis()));
    result.set("entryDirectory", index);
    result.set("frontendCoverage", frontendCoverage(directory.frontendCoverageCanonicalJsonl()));
    ObjectNode upstream = result.putObject("upstream");
    for (String name :
        List.of(
            "applicationDiscovery",
            "navigationPublication",
            "persistencePublication",
            "frontendPublication")) {
      if (header.has(name)) upstream.set(name, header.get(name).deepCopy());
    }
    result.set("controls", controlsWire(input.expectedControls()));
    result.set("step05Reference", publicationWire(input.step05Reference()));
    rejectHostPaths(result);
    return result;
  }

  private ArrayNode frontendCoverage(ImmutableBytes canonicalJsonl) {
    String[] lines =
        new String(canonicalJsonl.copyToByteArray(), StandardCharsets.UTF_8).split("\\n", -1);
    if (lines.length < 2 || !lines[lines.length - 1].isEmpty()) throw invalid();

    ArrayNode records = JSON.arrayNode();
    for (int index = 0; index < lines.length - 1; index++) {
      if (lines[index].isEmpty()) throw invalid();
      records.add(
          canonicalJson.parseCanonical(
              ImmutableBytes.copyOf(lines[index].getBytes(StandardCharsets.UTF_8))));
    }
    return records;
  }

  private static ObjectNode selectedBasisWire(SelectedSourceBasis basis) {
    ObjectNode wire = JSON.objectNode();
    wire.put("kind", basis.kind().name());
    wire.put("snapshotId", basis.snapshotId().value());
    wire.put("effectiveScopeDigest", basis.effectiveScopeDigest().value());
    var prepared = basis.preparedSource();
    ObjectNode source = wire.putObject("preparedSource");
    source.put("sourceVersionId", prepared.sourceVersionId().value());
    source.set("publication", publicationWire(prepared.publication()));
    source
        .putObject("schemaBundleRef")
        .put("artifactId", prepared.schemaBundleRef().artifactId().value())
        .put("sha256", prepared.schemaBundleRef().sha256().value());
    source
        .putObject("artifactPolicyRegistryRef")
        .put("artifactId", prepared.artifactPolicyRegistryRef().artifactId().value())
        .put("sha256", prepared.artifactPolicyRegistryRef().sha256().value());
    return wire;
  }

  private static ObjectNode publicationWire(AnalysisStepPublicationReference reference) {
    ObjectNode result = JSON.objectNode();
    result
        .putObject("address")
        .put("runId", reference.address().runId().value())
        .put("analysisStepKey", reference.address().analysisStepKey().wireValue());
    result.put("analysisStepArtifactRoot", reference.analysisStepArtifactRoot().value());
    result.put("analysisStepReceiptId", reference.analysisStepReceiptId().value());
    result.put("analysisStepReceiptSha256", reference.analysisStepReceiptSha256().value());
    return result;
  }

  private static ObjectNode controlsWire(ArtifactControls controls) {
    ObjectNode result = JSON.objectNode();
    result.put("toolchainSha256", controls.toolchainSha256().value());
    result.put("profileSha256", controls.profileSha256().value());
    result.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    if (controls.promptBundleSha256() == null) result.putNull("promptBundleSha256");
    else result.put("promptBundleSha256", controls.promptBundleSha256().value());
    result
        .putObject("artifactPolicyRegistryRef")
        .put("artifactId", controls.artifactPolicyRegistryRef().artifactId().value())
        .put("sha256", controls.artifactPolicyRegistryRef().sha256().value());
    return result;
  }

  private static void rejectHostPaths(JsonNode value) {
    if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (field.getKey().equalsIgnoreCase("hostPath")) throw invalid();
        rejectHostPaths(field.getValue());
      }
    } else if (value.isArray()) {
      for (JsonNode child : value) rejectHostPaths(child);
    }
  }

  private static ObjectNode object(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ONTOLOGY_MATERIAL_INVALID");
  }
}
