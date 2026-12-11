package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import java.util.Objects;
import java.util.Set;

/** Complete, typed prerequisites made available to a later frozen use-first task. */
public final class OntologyUsePrerequisites {
  private static final List<String> LOCAL_CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final List<String> DETAIL_CATEGORIES =
      List.of("identities", "properties", "actions", "rules", "processes", "dimensions");
  private static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");

  private final List<Snapshot> snapshots;
  private final Map<String, ReferenceEndpointProof> referenceEndpointProofs;

  private OntologyUsePrerequisites(List<Snapshot> snapshots) {
    this(snapshots, Map.of());
  }

  private OntologyUsePrerequisites(List<Snapshot> snapshots, Map<String, ReferenceEndpointProof> proofs) {
    this.snapshots = snapshots;
    this.referenceEndpointProofs = Map.copyOf(proofs);
  }

  public static OntologyUsePrerequisites none() {
    return new OntologyUsePrerequisites(List.of());
  }

  /**
   * Validates complete responses and their explicitly exposed typed record catalogues.
   *
   * <p>Diagnostics remain complete and are deliberately not reduced to an admission signal.
   */
  public static OntologyUsePrerequisites of(List<Snapshot> snapshots) {
    Objects.requireNonNull(snapshots, "snapshots");
    List<Snapshot> owned = List.copyOf(snapshots);
    Set<String> taskRefs = new HashSet<>();
    for (Snapshot snapshot : owned) {
      if (!taskRefs.add(snapshot.taskRef())) {
        throw new IllegalArgumentException("duplicate prerequisite taskRef: " + snapshot.taskRef());
      }
      validateSnapshot(snapshot);
    }
    return new OntologyUsePrerequisites(owned);
  }

  /** Builds a private endpoint carrier only from the actual validated reference outcomes. */
  public static OntologyUsePrerequisites withReferenceEndpointProofs(
      List<Snapshot> snapshots, List<OntologyUseJobOutcome> actualReferenceOutcomes) {
    OntologyUsePrerequisites base = of(snapshots);
    Objects.requireNonNull(actualReferenceOutcomes, "actualReferenceOutcomes");
    Map<String, ReferenceEndpointProof> proofs = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : actualReferenceOutcomes) {
      if (outcome == null || outcome.kind() != OntologyUseKind.REFERENCE) {
        throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: outcome kind");
      }
      Snapshot actual = outcome.snapshot().orElseThrow(
          () -> new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: outcome unavailable"));
      Snapshot supplied = base.snapshots.stream().filter(s -> s.taskRef().equals(outcome.taskRef()))
          .findFirst().orElseThrow(() -> new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: snapshot missing"));
      if (supplied.kind() != actual.kind()
          || !supplied.response().canonicalJson().equals(actual.response().canonicalJson())
          || !OntologyUseJobOutcome.sameCanonical(supplied.diagnostics(), actual.diagnostics())
          || !new HashSet<>(supplied.validReferences()).equals(new HashSet<>(actual.validReferences()))
          || !("urn:sourceanalysis:ontology-reference-response-v2".equals(actual.response().schemaVersion())
              || OntologyUseResponse.hasProgramResolvedEndpoints(actual.response().schemaVersion()))
          || !outcome.responseFingerprint().equals(OntologyUseJobOutcome.sha(actual.response().canonicalJson().copyToByteArray()))) {
        throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: outcome snapshot mismatch");
      }
      ObjectNode prepared = outcome.preparedSnapshot();
      if (prepared == null || !outcome.taskRef().equals(prepared.path("taskRef").asText())
          || !outcome.kind().name().equals(prepared.path("kind").asText())
          || !outcome.inputFingerprint().equals(prepared.path("fingerprint").asText())
          || !(prepared.get("sourceMap") instanceof ObjectNode sourceMap)
          || !(sourceMap.get("useFirstEntityCatalog") instanceof ObjectNode entities)
          || !(sourceMap.get("useFirstEndpointCatalog") instanceof ObjectNode endpoints)
          || sourceMap.path("sourceKey").asText().isBlank()) {
        throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: prepared origin");
      }
      String sourceMapSha = OntologyUseJobOutcome.sha(new CanonicalJsonCodec().encodeCanonical(sourceMap).copyToByteArray());
      ReferenceEndpointProof proof = new ReferenceEndpointProof(sourceMap.path("sourceKey").asText(),
          outcome.inputFingerprint(), outcome.responseFingerprint(), sourceMapSha, entities, endpoints,
          OntologyUseResponse.hasProgramResolvedEndpoints(actual.response().schemaVersion())
              ? OntologyUseResponse.resolveReferenceEndpoints(actual.response(), sourceMap) : null, sourceMap);
      if (proofs.putIfAbsent(outcome.taskRef(), proof) != null) {
        throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: duplicate outcome");
      }
    }
    return new OntologyUsePrerequisites(base.snapshots, proofs);
  }

  /** Builds the same bounded carrier from separately retained, verified public outcomes. */
  public static OntologyUsePrerequisites withPublishedReferenceEndpointProofs(
      List<Snapshot> snapshots, List<OntologyUsePublishedOutcome> actualReferenceOutcomes) {
    try {
      OntologyUsePrerequisites base = of(snapshots);
      Objects.requireNonNull(actualReferenceOutcomes, "actualReferenceOutcomes");
      Map<String, ReferenceEndpointProof> proofs = new LinkedHashMap<>();
      for (OntologyUsePublishedOutcome outcome : actualReferenceOutcomes) {
        if (outcome == null || outcome.kind() != OntologyUseKind.REFERENCE
            || !outcome.structureValid()) {
          throw new IllegalArgumentException("outcome unavailable or wrong kind");
        }
        OntologyUseResponse response = outcome.response().orElseThrow(
            () -> new IllegalArgumentException("outcome unavailable"));
        Snapshot supplied = base.snapshots.stream()
            .filter(s -> s.taskRef().equals(outcome.taskRef()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("snapshot missing"));
        ObjectNode schema = outcome.outputSchema();
        ObjectNode validation = outcome.validation();
        JsonNode catalog = validation.get("validReferenceCatalog");
        Set<JsonNode> actualRefs = new HashSet<>();
        if (!(catalog instanceof ArrayNode references)) {
          throw new IllegalArgumentException("reference catalog missing");
        }
        for (JsonNode reference : references) {
          if (!actualRefs.add(reference)) {
            throw new IllegalArgumentException("duplicate reference");
          }
        }
        Set<JsonNode> suppliedRefs = new HashSet<>();
        supplied.validReferences().forEach(reference -> suppliedRefs.add(reference.toJson()));
        validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState",
            "validReferenceCatalog", "admission", OntologyUseValidationReport.RECORD_DIAGNOSTIC_OWNERS));
        if (supplied.kind() != OntologyUseKind.REFERENCE
            || !outcome.taskRef().equals(response.taskRef())
            || response.kind() != OntologyUseKind.REFERENCE
            || !supplied.response().canonicalJson().equals(response.canonicalJson())
            || !OntologyUseJobOutcome.sameCanonical(supplied.diagnostics(), validation)
            || !suppliedRefs.equals(actualRefs)
            || !("urn:sourceanalysis:ontology-reference-response-v2".equals(response.schemaVersion())
                || OntologyUseResponse.hasProgramResolvedEndpoints(response.schemaVersion()))
            || schema == null || !response.schemaVersion().equals(schema.path("$id").asText())
            || !outcome.taskRef().equals(schema.path("properties").path("taskRef").path("const").asText())
            || !outcome.kind().name().equals(schema.path("properties").path("kind").path("const").asText())
            || !outcome.inputFingerprint().matches("[0-9a-f]{64}")
            || !outcome.responseFingerprint().equals(
                OntologyUseJobOutcome.sha(response.canonicalJson().copyToByteArray()))) {
          throw new IllegalArgumentException("outcome snapshot mismatch");
        }
        ObjectNode sourceMap = outcome.sourceMap();
        if (sourceMap == null || sourceMap.isEmpty()
            || !(sourceMap.get("useFirstEntityCatalog") instanceof ObjectNode entities)
            || !(sourceMap.get("useFirstEndpointCatalog") instanceof ObjectNode endpoints)
            || !sourceMap.path("sourceKey").isTextual()
            || sourceMap.path("sourceKey").asText().isBlank()) {
          throw new IllegalArgumentException("source map missing or invalid");
        }
        String sourceMapSha = OntologyUseJobOutcome.sha(
            new CanonicalJsonCodec().encodeCanonical(sourceMap).copyToByteArray());
        ReferenceEndpointProof proof = new ReferenceEndpointProof(sourceMap.path("sourceKey").asText(),
            outcome.inputFingerprint(), outcome.responseFingerprint(), sourceMapSha, entities, endpoints,
            OntologyUseResponse.hasProgramResolvedEndpoints(response.schemaVersion())
                ? OntologyUseResponse.resolveReferenceEndpoints(response, sourceMap) : null, sourceMap);
        if (proofs.putIfAbsent(outcome.taskRef(), proof) != null) {
          throw new IllegalArgumentException("duplicate outcome");
        }
      }
      return new OntologyUsePrerequisites(base.snapshots, proofs);
    } catch (IllegalArgumentException | NullPointerException failure) {
      throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: " + failure.getMessage(), failure);
    }
  }

  ReferenceEndpointProof referenceEndpointProof(String taskRef) {
    return referenceEndpointProofs.get(taskRef);
  }

  record ReferenceEndpointProof(String sourceKey, String inputFingerprint, String responseFingerprint,
      String sourceMapSha256, ObjectNode entityCatalog, ObjectNode endpointCatalog,
      OntologyUseResponse.ReferenceResolution resolution, ObjectNode sourceMap) {
    ReferenceEndpointProof(String sourceKey, String inputFingerprint, String responseFingerprint,
        String sourceMapSha256, ObjectNode entityCatalog, ObjectNode endpointCatalog) {
      this(sourceKey, inputFingerprint, responseFingerprint, sourceMapSha256, entityCatalog, endpointCatalog, null, null);
    }
    ReferenceEndpointProof {
      entityCatalog = entityCatalog.deepCopy();
      endpointCatalog = endpointCatalog.deepCopy();
      sourceMap = sourceMap == null ? null : sourceMap.deepCopy();
    }
    @Override public ObjectNode sourceMap() { return sourceMap == null ? null : sourceMap.deepCopy(); }
    @Override public ObjectNode entityCatalog() { return entityCatalog.deepCopy(); }
    @Override public ObjectNode endpointCatalog() { return endpointCatalog.deepCopy(); }
  }

  public List<Snapshot> snapshots() {
    return snapshots;
  }

  /** Returns complete response, diagnostics, and valid-reference data as defensive JSON copies. */
  public ArrayNode toJson() {
    ArrayNode values = JsonNodeFactory.instance.arrayNode();
    for (Snapshot snapshot : snapshots) {
      ObjectNode entry = values.addObject();
      entry.put("taskRef", snapshot.taskRef());
      entry.put("kind", snapshot.kind().name());
      if (OntologyUseWireContract.isReadingDrivenSchema(snapshot.response().schemaVersion()))
        entry.put("schemaVersion", snapshot.response().schemaVersion());
      entry.set("response", snapshot.response().toJson());
      entry.set("diagnostics", snapshot.diagnostics());
      ArrayNode references = entry.putArray("validReferences");
      snapshot.validReferences().forEach(reference -> references.add(reference.toJson()));
    }
    return values;
  }

  /**
   * Enumerates only formal, kind-specific record locations from a structurally complete response.
   * It deliberately does not walk arbitrary JSON objects: invalid records remain addressable when
   * stored at one of these registered locations, while metadata and arbitrary descendants do not.
   */
  public static List<OntologyRecordRef> completeRecordDirectory(
      String taskRef, OntologyUseKind kind, ObjectNode response) {
    Objects.requireNonNull(response, "response");
    requireResponseIdentity(taskRef, kind, response);
    List<OntologyRecordRef> records = new ArrayList<>();
    switch (kind) {
      case LOCAL -> collectLocal(records, taskRef, response);
      case REFERENCE -> {
        if (response.has("entityDetails")) collectScopedEndpointReferences(records, taskRef, response);
        else collectReference(records, taskRef, response);
      }
      case COMPUTATION -> collectComputation(records, taskRef, response);
      case BUSINESS_BINDING -> {
        if (response.has("bindingResults")) collectScopedRelationBindings(records, taskRef, response);
        else collectBusinessBinding(records, taskRef, response);
      }
    }
    records.sort(
        Comparator.comparing(OntologyRecordRef::category).thenComparing(OntologyRecordRef::path));
    return List.copyOf(records);
  }

  /** Enumerates records under the parsed response's exact frozen contract. */
  public static List<OntologyRecordRef> completeRecordDirectory(OntologyUseResponse response) {
    Objects.requireNonNull(response, "response");
    return completeRecordDirectory(
        response.taskRef(), response.kind(), response.toJson(), response.schemaVersion());
  }

  /** An explicit ordinary identity never changes the historical three-argument directory. */
  public static List<OntologyRecordRef> completeRecordDirectory(
      String taskRef, OntologyUseKind kind, ObjectNode response, String schemaVersion) {
    if (!OntologyUseWireContract.isReadingDrivenSchema(schemaVersion))
      return completeRecordDirectory(taskRef, kind, response);
    if (!OntologyUseWireContract.readingDrivenSchemaId(kind).equals(schemaVersion))
      throw new IllegalArgumentException("ordinary response schema does not match its kind");
    Objects.requireNonNull(response, "response");
    requireResponseIdentity(taskRef, kind, response);
    List<OntologyRecordRef> records = new ArrayList<>();
    if (kind == OntologyUseKind.BUSINESS_BINDING) {
      ObjectNode bindings = requiredObject(response, "bindingResults", "/bindingResults");
      bindings.fields().forEachRemaining(entry -> {
        String base = pointer("bindingResults", entry.getKey());
        ObjectNode binding = requiredObject(entry.getValue(), base);
        requiredObject(binding, "bindingRef", append(base, "bindingRef"));
        collectReadingDrivenOntology(records, taskRef,
            requiredObject(binding, "ontology", append(base, "ontology")), append(base, "ontology"));
      });
    } else collectReadingDrivenOntology(records, taskRef,
        requiredObject(response, "ontology", "/ontology"), "/ontology");
    records.sort(Comparator.comparing(OntologyRecordRef::category).thenComparing(OntologyRecordRef::path));
    return List.copyOf(records);
  }

  private static void collectReadingDrivenOntology(
      List<OntologyRecordRef> records, String taskRef, ObjectNode ontology, String base) {
    for (String category : LOCAL_CATEGORIES)
      addArrayRecords(records, taskRef, ontology, category, append(base, category), category);
  }

  private static void validateSnapshot(Snapshot snapshot) {
    if (!snapshot.taskRef().equals(snapshot.response().taskRef())) {
      throw new IllegalArgumentException("prerequisite taskRef does not match its response");
    }
    if (snapshot.kind() != snapshot.response().kind()) {
      throw new IllegalArgumentException("prerequisite kind does not match its response");
    }
    Set<OntologyRecordRef> actual =
        new HashSet<>(
            completeRecordDirectory(snapshot.response()));
    Set<OntologyRecordRef> exposed = new HashSet<>();
    for (OntologyRecordRef reference : snapshot.validReferences()) {
      if (!snapshot.taskRef().equals(reference.taskRef())) {
        throw new IllegalArgumentException("valid prerequisite reference belongs to another task");
      }
      if (!exposed.add(reference)) {
        throw new IllegalArgumentException("duplicate valid prerequisite reference: " + reference);
      }
      if (!actual.contains(reference)) {
        throw new IllegalArgumentException(
            "valid prerequisite reference is not an actual registered response record: "
                + reference.path());
      }
    }
  }

  private static void collectLocal(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    ObjectNode ontology = requiredObject(response, "ontology", "/ontology");
    for (String category : LOCAL_CATEGORIES) {
      List<LocatedObject> values =
          addArrayRecords(
              records,
              taskRef,
              ontology,
              category,
              pointer("ontology", category),
              category);
      if ("processes".equals(category)) collectProcessSteps(records, taskRef, values);
      if ("measures".equals(category)) collectMeasureChildren(records, taskRef, values);
    }
    addMapRecords(
        records,
        taskRef,
        requiredObject(response, "sourceObservations", "/sourceObservations"),
        "sourceObservations",
        "sourceObservations");
  }

  private static void collectScopedEndpointReferences(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    addMapRecords(records, taskRef,
        requiredObject(response, "typeCorrespondences", "/typeCorrespondences"),
        "typeCorrespondences", "typeCorrespondences");
    ObjectNode details = requiredObject(response, "entityDetails", "/entityDetails");
    details.fields().forEachRemaining(entry -> {
      String path = pointer("entityDetails", entry.getKey());
      collectDetails(records, taskRef, requiredObject(entry.getValue(), path), path);
    });
    String variant = requiredText(response, "kindVariant", "/kindVariant");
    boolean source = "SOURCE_SELECTION".equals(variant);
    if (!source && !"GENERAL_LINK".equals(variant)) {
      throw new IllegalArgumentException("reference response has unknown kindVariant: " + variant);
    }
    String root = source ? "comparisons" : "linkResults";
    ObjectNode scenes = requiredObject(response, root, "/" + root);
    scenes.fields().forEachRemaining(entry -> {
      String base = pointer(root, entry.getKey());
      ObjectNode scene = requiredObject(entry.getValue(), base);
      String bindingsPath = append(base, "bindings");
      ArrayNode bindings = requiredArray(scene, "bindings", bindingsPath);
      for (int i = 0; i < bindings.size(); i++) {
        String bindingPath = append(bindingsPath, Integer.toString(i));
        ObjectNode binding = requiredObject(bindings.get(i), bindingPath);
        addObjectRecord(records, taskRef, "relations", binding, "relation", append(bindingPath, "relation"));
        if (source) {
          addObjectRecord(records, taskRef, "reference", binding, "reference", append(bindingPath, "reference"));
          addObjectRecord(records, taskRef, "handoff", binding, "handoff", append(bindingPath, "handoff"));
          addArrayRecords(records, taskRef, binding, "sourceEffects", append(bindingPath, "sourceEffects"), "sourceEffects");
        } else {
          addObjectRecord(records, taskRef, "linkAssessment", binding, "linkAssessment", append(bindingPath, "linkAssessment"));
        }
      }
    });
  }

  private static void collectReference(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    addMapRecords(
        records,
        taskRef,
        requiredObject(response, "typeCorrespondences", "/typeCorrespondences"),
        "typeCorrespondences",
        "typeCorrespondences");
    String variant = requiredText(response, "kindVariant", "/kindVariant");
    if ("SOURCE_SELECTION".equals(variant)) {
      ObjectNode comparisons = requiredObject(response, "comparisons", "/comparisons");
      comparisons
          .fields()
          .forEachRemaining(
              entry -> {
                String base = pointer("comparisons", entry.getKey());
                ObjectNode comparison = requiredObject(entry.getValue(), base);
                addObjectRecord(
                    records, taskRef, "reference", comparison, "reference", append(base, "reference"));
                addObjectRecord(records, taskRef, "handoff", comparison, "handoff", append(base, "handoff"));
                collectDetails(
                    records,
                    taskRef,
                    requiredObject(comparison, "currentDetails", append(base, "currentDetails")),
                    append(base, "currentDetails"));
                addArrayRecords(
                    records,
                    taskRef,
                    comparison,
                    "sourceEffects",
                    append(base, "sourceEffects"),
                    "sourceEffects");
              });
      return;
    }
    if ("GENERAL_LINK".equals(variant)) {
      ObjectNode links = requiredObject(response, "linkResults", "/linkResults");
      links
          .fields()
          .forEachRemaining(
              entry -> {
                String base = pointer("linkResults", entry.getKey());
                ObjectNode link = requiredObject(entry.getValue(), base);
                addObjectRecord(
                    records,
                    taskRef,
                    "linkAssessment",
                    link,
                    "linkAssessment",
                    append(base, "linkAssessment"));
                collectDetails(
                    records,
                    taskRef,
                    requiredObject(link, "leftDetails", append(base, "leftDetails")),
                    append(base, "leftDetails"));
                collectDetails(
                    records,
                    taskRef,
                    requiredObject(link, "rightDetails", append(base, "rightDetails")),
                    append(base, "rightDetails"));
              });
      return;
    }
    throw new IllegalArgumentException("reference response has unknown kindVariant: " + variant);
  }

  private static void collectComputation(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    ObjectNode queries = requiredObject(response, "queryResults", "/queryResults");
    queries
        .fields()
        .forEachRemaining(
            entry -> {
              String base = pointer("queryResults", entry.getKey());
              ObjectNode query = requiredObject(entry.getValue(), base);
              records.add(new OntologyRecordRef(taskRef, "queryResults", base));
              addArrayRecords(records, taskRef, query, "filters", append(base, "filters"), "queryFilters");
              addArrayRecords(records, taskRef, query, "joins", append(base, "joins"), "queryJoins");
              addArrayRecords(records, taskRef, query, "groupBy", append(base, "groupBy"), "queryGroups");
            });
    ObjectNode methods = requiredObject(response, "methodResults", "/methodResults");
    methods
        .fields()
        .forEachRemaining(
            entry -> {
              String base = pointer("methodResults", entry.getKey());
              ObjectNode method = requiredObject(entry.getValue(), base);
              List<LocatedObject> calls =
                  addArrayRecords(records, taskRef, method, "calls", append(base, "calls"), "calls");
              for (LocatedObject call : calls) {
                addArrayRecords(
                    records,
                    taskRef,
                    call.value(),
                    "arguments",
                    append(call.path(), "arguments"),
                    "arguments");
              }
              addArrayRecords(
                  records, taskRef, method, "transforms", append(base, "transforms"), "transforms");
              addArrayRecords(records, taskRef, method, "branches", append(base, "branches"), "branches");
              addObjectRecord(
                  records,
                  taskRef,
                  "algorithmCoverage",
                  method,
                  "algorithmCoverage",
                  append(base, "algorithmCoverage"));
            });
  }

  private static void collectScopedRelationBindings(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    ObjectNode bindings = requiredObject(response, "bindingResults", "/bindingResults");
    bindings.fields().forEachRemaining(entry -> {
      String base = pointer("bindingResults", entry.getKey());
      ObjectNode binding = requiredObject(entry.getValue(), base);
      ObjectNode families = requiredObject(binding, "quantityFamilies", append(base, "quantityFamilies"));
      for (String family : FAMILIES) {
        String familyBase = append(append(base, "quantityFamilies"), family);
        ObjectNode result = requiredObject(families, family, familyBase);
        List<LocatedObject> measures = addArrayRecords(records, taskRef, result, "measures", append(familyBase, "measures"), "measures");
        collectMeasureChildren(records, taskRef, measures);
        addArrayRecords(records, taskRef, result, "comparisons", append(familyBase, "comparisons"), "quantityComparisons");
      }
      addArrayRecords(records, taskRef, binding, "stateEffects", append(base, "stateEffects"), "stateEffects");
    });
  }

  private static void collectBusinessBinding(
      List<OntologyRecordRef> records, String taskRef, ObjectNode response) {
    ObjectNode families = requiredObject(response, "quantityFamilies", "/quantityFamilies");
    for (String family : FAMILIES) {
      String base = pointer("quantityFamilies", family);
      ObjectNode result = requiredObject(families, family, base);
      List<LocatedObject> measures =
          addArrayRecords(records, taskRef, result, "measures", append(base, "measures"), "measures");
      collectMeasureChildren(records, taskRef, measures);
      addArrayRecords(
          records,
          taskRef,
          result,
          "comparisons",
          append(base, "comparisons"),
          "quantityComparisons");
    }
    addArrayRecords(records, taskRef, response, "stateEffects", "/stateEffects", "stateEffects");
  }

  private static void collectDetails(
      List<OntologyRecordRef> records, String taskRef, ObjectNode details, String base) {
    for (String category : DETAIL_CATEGORIES) {
      List<LocatedObject> values =
          addArrayRecords(records, taskRef, details, category, append(base, category), category);
      if ("processes".equals(category)) collectProcessSteps(records, taskRef, values);
    }
  }

  private static void collectProcessSteps(
      List<OntologyRecordRef> records, String taskRef, List<LocatedObject> processes) {
    for (LocatedObject process : processes) {
      addArrayRecords(
          records,
          taskRef,
          process.value(),
          "steps",
          append(process.path(), "steps"),
          "processSteps");
    }
  }

  private static void collectMeasureChildren(
      List<OntologyRecordRef> records, String taskRef, List<LocatedObject> measures) {
    for (LocatedObject measure : measures) {
      addArrayRecords(
          records,
          taskRef,
          measure.value(),
          "valueStages",
          append(measure.path(), "valueStages"),
          "valueStages");
      addObjectRecord(
          records,
          taskRef,
          "valueSummaries",
          measure.value(),
          "valueSummary",
          append(measure.path(), "valueSummary"));
    }
  }

  private static List<LocatedObject> addArrayRecords(
      List<OntologyRecordRef> records,
      String taskRef,
      ObjectNode parent,
      String field,
      String base,
      String category) {
    ArrayNode values = requiredArray(parent, field, base);
    List<LocatedObject> result = new ArrayList<>();
    for (int index = 0; index < values.size(); index++) {
      String path = append(base, Integer.toString(index));
      ObjectNode value = requiredObject(values.get(index), path);
      records.add(new OntologyRecordRef(taskRef, category, path));
      result.add(new LocatedObject(path, value));
    }
    return result;
  }

  private static void addMapRecords(
      List<OntologyRecordRef> records,
      String taskRef,
      ObjectNode values,
      String root,
      String category) {
    values
        .fields()
        .forEachRemaining(
            entry -> {
              String path = pointer(root, entry.getKey());
              requiredObject(entry.getValue(), path);
              records.add(new OntologyRecordRef(taskRef, category, path));
            });
  }

  private static void addObjectRecord(
      List<OntologyRecordRef> records,
      String taskRef,
      String category,
      ObjectNode parent,
      String field,
      String path) {
    requiredObject(parent, field, path);
    records.add(new OntologyRecordRef(taskRef, category, path));
  }

  private static void requireResponseIdentity(
      String taskRef, OntologyUseKind kind, ObjectNode response) {
    if (!taskRef.equals(requiredText(response, "taskRef", "/taskRef"))) {
      throw new IllegalArgumentException("prerequisite response taskRef does not match its snapshot");
    }
    if (!kind.name().equals(requiredText(response, "kind", "/kind"))) {
      throw new IllegalArgumentException("prerequisite response kind does not match its snapshot");
    }
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field, String path) {
    return requiredObject(parent.get(field), path);
  }

  private static ObjectNode requiredObject(JsonNode value, String path) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException("registered record container must be an object: " + path);
    }
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field, String path) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw new IllegalArgumentException("registered record container must be an array: " + path);
    }
    return array;
  }

  private static String requiredText(ObjectNode parent, String field, String path) {
    JsonNode value = parent.get(field);
    if (!(value != null && value.isTextual() && !value.textValue().isBlank())) {
      throw new IllegalArgumentException("registered response value must be a nonblank string: " + path);
    }
    return value.textValue();
  }

  private static String pointer(String first, String second) {
    return "/" + escapePointerToken(first) + "/" + escapePointerToken(second);
  }

  private static String append(String base, String token) {
    return base + "/" + escapePointerToken(token);
  }

  private static String escapePointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private record LocatedObject(String path, ObjectNode value) {}

  /** One complete prior response plus its full diagnostics and explicitly valid record directory. */
  public record Snapshot(
      String taskRef,
      OntologyUseKind kind,
      OntologyUseResponse response,
      ObjectNode diagnostics,
      List<OntologyRecordRef> validReferences) {
    public Snapshot {
      if (taskRef == null || taskRef.isBlank()) {
        throw new IllegalArgumentException("taskRef must be nonblank");
      }
      Objects.requireNonNull(kind, "kind");
      Objects.requireNonNull(response, "response");
      Objects.requireNonNull(diagnostics, "diagnostics");
      Objects.requireNonNull(validReferences, "validReferences");
      diagnostics = diagnostics.deepCopy();
      diagnostics.remove(OntologyUseValidationReport.RECORD_DIAGNOSTIC_OWNERS);
      validReferences = List.copyOf(new ArrayList<>(validReferences));
    }

    @Override
    public ObjectNode diagnostics() {
      return diagnostics.deepCopy();
    }

    @Override
    public List<OntologyRecordRef> validReferences() {
      return validReferences;
    }
  }
}
