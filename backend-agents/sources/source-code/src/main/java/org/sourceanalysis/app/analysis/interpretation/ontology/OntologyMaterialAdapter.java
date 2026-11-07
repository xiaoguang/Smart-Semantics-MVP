package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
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

    LinkedHashMap<String, JsonNode> entries = new LinkedHashMap<>();
    for (EntryEvidenceReader.EntryDocument document : directory.entries()) {
      JsonNode parsed = canonicalJson.parseCanonical(document.canonicalJson());
      if (!parsed.isObject() || entries.put(document.entryId(), parsed.deepCopy()) != null)
        throw invalid();
    }
    ObjectNode index = object(canonicalJson.parseCanonical(directory.indexCanonicalJson()));
    ObjectNode provenance = provenance(index, directory, input);
    return new OntologyEvidenceCorpus(
        OntologyEvidenceCorpus.sourceKeyFor(input.independentlySelectedBasis()),
        entries,
        provenance);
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
    result.set("entryDirectory", index.deepCopy());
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
