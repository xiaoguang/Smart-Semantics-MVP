package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyResultValidator;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseValidationReport;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** A narrow, candidate-only reviewed replacement derived from actual response material. */
public final class OntologyReviewedRelationReplacement {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private OntologyReviewedRelationReplacement() {}

  public static VerifiedReferenceProposal forNativeReference(
      UseTaskManifest manifest, PreparedOntologyUseRequest prepared, ObjectNode raw,
      OntologyUsePrerequisites prerequisites, SelectedSourceBasis basis,
      VerifiedSourceTextSet sourceTexts) {
    Objects.requireNonNull(manifest); Objects.requireNonNull(prepared); Objects.requireNonNull(raw);
    Objects.requireNonNull(prerequisites); Objects.requireNonNull(basis); Objects.requireNonNull(sourceTexts);
    var packet = prepared.packet();
    var task = manifest.task(packet.task().taskRef());
    if (task.kind() != OntologyUseKind.REFERENCE
        || packet.task().kind() != task.kind()
        || !packet.task().entryIds().equals(task.entryIds())
        || !packet.task().useRefs().equals(task.useRefs())
        || !packet.task().dependencyTaskRefs().equals(task.dependencyTaskRefs())
        || !packet.task().recipe().equals(task.recipe())
        || !prepared.request().taskId().equals(task.taskRef())
        || !"REFERENCE".equals(prepared.request().taskKind())
        || !"urn:sourceanalysis:ontology-reference-response-v3".equals(prepared.schema().path("$id").asText())
        || !JSON.encodeCanonical(packet.modelEvidence()).equals(prepared.request().untrustedInputJson())
        || !JSON.encodeCanonical(prepared.schema()).equals(prepared.request().outputJsonSchema())
        || !packet.input().path("taskPrerequisites").equals(sortedPrerequisites(prerequisites))) throw invalid();
    OntologyUseRequestAssembler.verifyReferenceEvidenceMenu(packet.input(), packet.sourceMap());
    OntologyUseRequestAssembler.verifyReferenceAuthority(manifest, task.taskRef(), packet.sourceMap(), prerequisites);
    OntologySourceSupport.verifyIssuedEvidenceUnits(manifest, task.taskRef(), packet.sourceMap(), basis, sourceTexts);
    OntologyUseValidationReport report = new OntologyResultValidator().validate(prepared, JSON.encodeCanonical(raw));
    OntologyUseResponse parsed = report.response().orElseThrow(OntologyReviewedRelationReplacement::invalid);
    if (!report.structureValid() || !"urn:sourceanalysis:ontology-reference-response-v3".equals(parsed.schemaVersion())) throw invalid();
    OntologyUseResponse.ReferenceResolution resolution = OntologyUseResponse.resolveReferenceV3(parsed, packet.sourceMap());
    return new VerifiedReferenceProposal(prepared, raw, prerequisites, basis, report.validReferences(), resolution);
  }

  private static ArrayNode sortedPrerequisites(OntologyUsePrerequisites prerequisites) {
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>(prerequisites.snapshots());
    snapshots.sort(java.util.Comparator.comparing(OntologyUsePrerequisites.Snapshot::taskRef));
    return OntologyUsePrerequisites.of(snapshots).toJson();
  }

  public static final class VerifiedReferenceProposal {
    private final PreparedOntologyUseRequest prepared;
    private final ObjectNode raw;
    private final OntologyUsePrerequisites prerequisites;
    private final SelectedSourceBasis basis;
    private final List<OntologyRecordRef> valid;
    private final OntologyUseResponse.ReferenceResolution resolution;
    private VerifiedReferenceProposal(PreparedOntologyUseRequest prepared, ObjectNode raw,
        OntologyUsePrerequisites prerequisites, SelectedSourceBasis basis, List<OntologyRecordRef> valid,
        OntologyUseResponse.ReferenceResolution resolution) {
      this.prepared = prepared; this.raw = raw.deepCopy(); this.prerequisites = prerequisites;
      this.basis = basis; this.valid = List.copyOf(valid); this.resolution = resolution;
    }
  }

  public static final class VerifiedReplacementInputs {
    private final ObjectNode input, effective, buildResponse, buildSourceMap;
    private final OntologyRefinementInput.PreparedRead build;
    private final VerifiedReferenceProposal proposal;
    private VerifiedReplacementInputs(ObjectNode input, ObjectNode effective,
        OntologyRefinementInput.PreparedRead build, ObjectNode buildResponse,
        ObjectNode buildSourceMap, VerifiedReferenceProposal proposal) {
      this.input = input.deepCopy(); this.effective = effective.deepCopy(); this.build = build;
      this.buildResponse = buildResponse == null ? null : buildResponse.deepCopy();
      this.buildSourceMap = buildSourceMap == null ? null : buildSourceMap.deepCopy();
      this.proposal = proposal;
    }

    public static VerifiedReplacementInputs fromActual(OntologyRefinementInput input,
        OntologyRefinementInput.EffectiveCatalog effective, OntologyRefinementInput.PreparedRead build,
        OntologyRefinementInput.ReadingResult reading, VerifiedReferenceProposal proposal) {
      Objects.requireNonNull(input); Objects.requireNonNull(effective); Objects.requireNonNull(build);
      Objects.requireNonNull(reading); Objects.requireNonNull(proposal);
      ObjectNode in = input.toJson(), cat = effective.toJson(), saved = reading.toJson();
      verifyBaseline(in, cat, proposal);
      var request = build.request();
      JsonNode receipt = saved.path("request");
      if (!"BUILD".equals(saved.path("kind").asText()) || !"BUILD".equals(request.taskKind())
          || !request.taskId().equals(saved.path("taskKey").asText())
          || !request.taskId().equals(receipt.path("taskId").asText())
          || !request.taskKind().equals(receipt.path("taskKind").asText())
          || !request.systemInstructions().equals(receipt.path("systemInstructions").asText())
          || !Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()).equals(receipt.path("inputBase64").asText())
          || !Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()).equals(receipt.path("schemaBase64").asText())
          || request.maxOutputBytes() != receipt.path("maxOutputBytes").asInt(-1)
          || request.presentedUtf8Bytes() != receipt.path("presentedUtf8Bytes").asLong(-1)
          || !JSON.encodeCanonical(build.input()).equals(request.untrustedInputJson())
          || !JSON.encodeCanonical(build.schema()).equals(request.outputJsonSchema())
          || !build.sourceMap().equals(saved.path("metadata").path("sourceMap"))
          || !(saved.path("response") instanceof ObjectNode response)
          || !request.taskId().equals(response.path("taskKey").asText())
          || !"ontology-refinement-response-v2".equals(response.path("schemaVersion").asText())
          || !SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(build.schema()).validate(response).isEmpty()) throw invalid();
      return new VerifiedReplacementInputs(in, cat, build, response, build.sourceMap(), proposal);
    }

    public static VerifiedReplacementInputs forCanonicalRecord(OntologyRefinementInput input,
        OntologyRefinementInput.EffectiveCatalog effective, VerifiedReferenceProposal proposal) {
      Objects.requireNonNull(input); Objects.requireNonNull(effective); Objects.requireNonNull(proposal);
      ObjectNode in = input.toJson(), cat = effective.toJson();
      verifyBaseline(in, cat, proposal);
      return new VerifiedReplacementInputs(in, cat, null, null, null, proposal);
    }
  }

  private static void verifyBaseline(ObjectNode in, ObjectNode cat, VerifiedReferenceProposal proposal) {
    if (!in.path("sourceBasis").equals(cat.path("sourceBasis"))
        || !in.path("scope").equals(cat.path("scope"))
        || !in.path("baseCheckpoint").equals(cat.path("baseCheckpoint"))
        || !in.path("sourceBasis").equals(OntologyPublicationSupport.metadataNode(proposal.basis))) throw invalid();
    for (OntologyUsePrerequisites.Snapshot snapshot : proposal.prerequisites.snapshots()) {
      if (snapshot.kind() != OntologyUseKind.LOCAL) continue;
      int count = 0;
      for (JsonNode row : in.path("records")) {
        if (!snapshot.taskRef().equals(row.path("taskRef").asText())) continue;
        if (!"CANONICAL_PUBLICATION".equals(row.path("sourceKind").asText())
          || !"LOCAL".equals(row.path("kind").asText())
          || !snapshot.response().toJson().equals(row.path("payload"))
          || !digest(snapshot.response().toJson()).equals(row.path("responseFingerprint").asText())) throw invalid();
        count++;
      }
      if (count != 1) throw invalid();
    }
  }

  public static final class VerifiedReplacement {
    private final String inputSha, effectiveSha, key, beforeSha, from, to;
    private final boolean accepted;
    private final ObjectNode canonicalAfter;
    private VerifiedReplacement(String inputSha, String effectiveSha, String key, String beforeSha,
        String from, String to, boolean accepted) {
      this(inputSha, effectiveSha, key, beforeSha, from, to, accepted, null);
    }
    private VerifiedReplacement(String inputSha, String effectiveSha, String key, String beforeSha,
        String from, String to, boolean accepted, ObjectNode canonicalAfter) {
      this.inputSha = inputSha; this.effectiveSha = effectiveSha; this.key = key;
      this.beforeSha = beforeSha; this.from = from; this.to = to; this.accepted = accepted;
      this.canonicalAfter = canonicalAfter == null ? null : canonicalAfter.deepCopy();
    }
  }

  public static VerifiedReplacement verify(VerifiedReplacementInputs inputs, ObjectNode acceptance) {
    Objects.requireNonNull(inputs); Objects.requireNonNull(acceptance);
    fields(acceptance, Set.of("schemaVersion", "decisionId", "decision", "author", "reason", "target", "proposal", "allowedFacets", "witnesses"));
    if (!"ontology-reviewed-relation-replacement-v1".equals(text(acceptance, "schemaVersion"))) throw invalid();
    text(acceptance, "decisionId"); text(acceptance, "author"); text(acceptance, "reason");
    String decision = text(acceptance, "decision");
    if (!Set.of("ACCEPTED", "REJECTED").contains(decision)) throw invalid();
    ObjectNode target = object(acceptance.path("target"));
    if ("CANONICAL_RECORD".equals(target.path("originKind").asText())) {
      return verifyCanonical(inputs, acceptance, target, decision);
    }
    if (inputs.build == null) throw invalid();
    JsonNode facets = acceptance.path("allowedFacets");
    if (!facets.isArray() || facets.size() != 1 || !"ENDPOINTS".equals(facets.get(0).asText())) throw invalid();
    fields(target, Set.of("originKind", "taskKey", "responseFingerprint", "canonicalResponseSha256",
        "recordPath", "targetSlot", "targetRef", "effectiveKey", "beforeSha256"));
    String buildHash = digest(inputs.buildResponse);
    if (!"BUILD_BY_TARGET".equals(text(target, "originKind"))
        || !inputs.build.request().taskId().equals(text(target, "taskKey"))
        || !buildHash.equals(text(target, "responseFingerprint"))
        || !buildHash.equals(text(target, "canonicalResponseSha256"))) throw invalid();
    String slot = text(target, "targetSlot");
    String path = text(target, "recordPath");
    String prefix = "/byTarget/" + pointer(slot) + "/records/links/";
    if (!path.startsWith(prefix) || !path.substring(prefix.length()).matches("(?:0|[1-9][0-9]*)")) throw invalid();
    JsonNode slotRaw = inputs.buildResponse.path("byTarget").path(slot);
    JsonNode privateSlot = inputs.buildSourceMap.path("targetSlots").path(slot);
    JsonNode publicSlot = inputs.build.input().path("targetSlots").path(slot);
    if (!slotRaw.isObject() || !"PROPOSED".equals(slotRaw.path("status").asText())
        || !privateSlot.isObject() || !publicSlot.isObject()
        || !privateSlot.path("targetRef").equals(target.path("targetRef"))) throw invalid();
    ObjectNode publicProjection = ((ObjectNode) privateSlot).deepCopy();
    publicProjection.remove("targetRef");
    if (!publicProjection.equals(publicSlot)) throw invalid();
    ObjectNode original = object(inputs.buildResponse.at(path));
    String localKey = text(original, "key");
    String effectiveKey = text(target, "effectiveKey");
    Map<String, String> objectOrigins = verifyOrigins(inputs, slot, localKey, effectiveKey);
    ObjectNode before = uniqueRelation(inputs.effective, effectiveKey);
    if (!slot.equals(before.path("targetSlot").asText())
        || !target.path("targetRef").equals(before.path("targetRef"))
        || !digest(before).equals(text(target, "beforeSha256"))) throw invalid();
    verifyTargetFacet(inputs, target.path("targetRef"), privateSlot.path("facet"));
    if (!"CANDIDATE".equals(before.path("candidateState").asText())
        || !"NOT_ADOPTED".equals(before.path("adoptionState").asText())
        || !"NOT_FORMALLY_ADMITTED".equals(before.path("formalState").asText())
        || !before.path("candidate").isBoolean() || !before.path("candidate").booleanValue()
        || !before.path("adopted").isBoolean() || before.path("adopted").booleanValue()
        || !before.path("formallyAdmitted").isBoolean() || before.path("formallyAdmitted").booleanValue()
        || !before.path("sourceReviewed").isBoolean()
        || !before.path("sourceReview").isObject()
        || !before.path("sourceReviewState").asText().equals(before.path("sourceReview").path("state").asText())) throw invalid();
    ObjectNode expected = original.deepCopy();
    expected.put("key", effectiveKey);
    rewriteReferences(expected, objectOrigins);
    ObjectNode observed = before.deepCopy();
    observed.remove(List.of("targetSlot", "targetRef", "candidateState", "adoptionState", "sourceReviewState",
        "formalState", "candidate", "adopted", "sourceReviewed", "formallyAdmitted", "sourceReview"));
    if (!expected.equals(observed)) throw invalid();

    ObjectNode proposal = object(acceptance.path("proposal"));
    fields(proposal, Set.of("kind", "taskRef", "responseFingerprint", "canonicalResponseSha256",
        "inputFingerprint", "sourceMapSha256", "recordPath"));
    VerifiedReferenceProposal r = inputs.proposal;
    String rHash = digest(r.raw);
    if (!"NATIVE_REFERENCE_V3".equals(text(proposal, "kind"))
        || !r.prepared.packet().task().taskRef().equals(text(proposal, "taskRef"))
        || !rHash.equals(text(proposal, "responseFingerprint"))
        || !rHash.equals(text(proposal, "canonicalResponseSha256"))
        || !r.prepared.fingerprint().equals(text(proposal, "inputFingerprint"))
        || !digest(r.prepared.packet().sourceMap()).equals(text(proposal, "sourceMapSha256"))) throw invalid();
    String relationPath = text(proposal, "recordPath");
    OntologyRecordRef relation = new OntologyRecordRef(r.prepared.packet().task().taskRef(), "relations", relationPath);
    if (!r.valid.contains(relation) || !r.raw.at(relationPath).isObject()) throw invalid();
    OntologyRecordRef fromRef = r.resolution.fromEntityRef(relationPath);
    OntologyRecordRef toRef = r.resolution.toEntityRef(relationPath);
    String from = canonicalObject(inputs, fromRef), to = canonicalObject(inputs, toRef);
    JsonNode witnesses = acceptance.path("witnesses");
    if (!witnesses.isArray() || witnesses.isEmpty()) throw invalid();
    Set<String> seen = new HashSet<>();
    for (JsonNode item : witnesses) {
      ObjectNode witness = object(item);
      fields(witness, Set.of("proposalEvidencePointer", "unitKey"));
      String evidencePath = text(witness, "proposalEvidencePointer");
      String evidencePrefix = relationPath + "/evidence/";
      String unit = text(witness, "unitKey");
      if (!evidencePath.startsWith(evidencePrefix)
          || !evidencePath.substring(evidencePrefix.length()).matches("(?:0|[1-9][0-9]*)")
          || !seen.add(evidencePath) || !unit.equals(r.raw.at(evidencePath).path("unitKey").asText())
          || !r.prepared.packet().sourceMap().path("issuedEvidenceUnits").path(unit).isObject()) throw invalid();
    }
    if ("ACCEPTED".equals(decision)) requireCompatibleUnchangedFacets(before, from, to);
    return new VerifiedReplacement(digest(inputs.input), digest(inputs.effective), effectiveKey,
        digest(before), from, to, "ACCEPTED".equals(decision));
  }

  private static VerifiedReplacement verifyCanonical(VerifiedReplacementInputs inputs,
      ObjectNode acceptance, ObjectNode target, String decision) {
    if (inputs.build != null) throw invalid();
    fields(target, Set.of("originKind", "taskRef", "category", "path", "responseFingerprint",
        "canonicalResponseSha256", "effectiveKey", "beforeSha256"));
    String task = text(target, "taskRef"), category = text(target, "category"), path = text(target, "path");
    if (!"relations".equals(category)) throw invalid();
    OntologyRecordRef oldRef = new OntologyRecordRef(task, category, path);
    ObjectNode record = null;
    for (JsonNode value : inputs.input.path("records")) {
      if (!task.equals(value.path("taskRef").asText())) continue;
      if (record != null || !(value instanceof ObjectNode row)) throw invalid();
      record = row;
    }
    if (record == null || !"CANONICAL_PUBLICATION".equals(record.path("sourceKind").asText())
        || !(record.path("payload") instanceof ObjectNode oldRaw)) throw invalid();
    String oldHash = digest(oldRaw);
    if (!oldHash.equals(record.path("responseFingerprint").asText())
        || !oldHash.equals(text(target, "responseFingerprint"))
        || !oldHash.equals(text(target, "canonicalResponseSha256"))) throw invalid();
    OntologyUseKind kind;
    try { kind = OntologyUseKind.valueOf(text(record, "kind")); }
    catch (IllegalArgumentException failure) { throw invalid(); }
    if (!OntologyUsePrerequisites.completeRecordDirectory(task, kind, oldRaw).contains(oldRef)
        || !oldRaw.at(path).isObject()) throw invalid();
    int savedKeys = 0;
    for (JsonNode key : record.path("recordKeys")) {
      if (task.equals(key.path("taskRef").asText()) && category.equals(key.path("category").asText())
          && path.equals(key.path("path").asText()) && oldHash.equals(key.path("responseFingerprint").asText())) savedKeys++;
    }
    if (savedKeys != 1) throw invalid();
    OntologyRefinementInput baseline = OntologyRefinementInput.reopen(inputs.input);
    OntologyRefinementInput.EffectiveCatalog effective = OntologyRefinementInput.EffectiveCatalog.reopen(inputs.effective);
    String effectiveKey = text(target, "effectiveKey");
    boolean candidateFound = false;
    for (ObjectNode candidate : baseline.canonicalCandidateMenu(List.of(task))) {
      JsonNode facet = candidate.path("sourceFacets").path(0);
      if (!category.equals(facet.path("category").asText()) || !path.equals(facet.path("path").asText())
          || !oldHash.equals(facet.path("responseFingerprint").asText())) continue;
      if (candidateFound || !"links".equals(candidate.path("category").asText())
          || !effectiveKey.equals(candidate.path("key").asText())
          || !OntologyRefinementInput.matchesCanonicalCandidate(List.of(candidate), candidate)) throw invalid();
      candidateFound = true;
    }
    if (!candidateFound) throw invalid();
    ObjectNode view = OntologyFreshCandidateView.project(baseline, effective);
    ObjectNode before = uniqueRelation(object(view.path("effectiveCatalog")), effectiveKey);
    if (!digest(before).equals(text(target, "beforeSha256"))) throw invalid();

    JsonNode values = acceptance.path("allowedFacets");
    if (!values.isArray() || values.isEmpty()) throw invalid();
    Set<String> facets = new HashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || !Set.of("ENDPOINTS", "NAME", "MEANING", "NATIVE_LINK_ASSESSMENT",
          "NATIVE_REFERENCE", "NATIVE_HANDOFF").contains(value.asText())
          || !facets.add(value.asText())) throw invalid();
    }
    ObjectNode proposal = object(acceptance.path("proposal"));
    fields(proposal, Set.of("kind", "taskRef", "responseFingerprint", "canonicalResponseSha256",
        "inputFingerprint", "sourceMapSha256", "recordPath"));
    VerifiedReferenceProposal r = inputs.proposal;
    String rHash = digest(r.raw);
    if (!"NATIVE_REFERENCE_V3".equals(text(proposal, "kind"))
        || !r.prepared.packet().task().taskRef().equals(text(proposal, "taskRef"))
        || !rHash.equals(text(proposal, "responseFingerprint"))
        || !rHash.equals(text(proposal, "canonicalResponseSha256"))
        || !r.prepared.fingerprint().equals(text(proposal, "inputFingerprint"))
        || !digest(r.prepared.packet().sourceMap()).equals(text(proposal, "sourceMapSha256"))) throw invalid();
    String relationPath = text(proposal, "recordPath");
    OntologyRecordRef relation = new OntologyRecordRef(r.prepared.packet().task().taskRef(), "relations", relationPath);
    if (!r.valid.contains(relation) || !(r.raw.at(relationPath) instanceof ObjectNode proposalRelation)
        || !relationPath.endsWith("/relation")) throw invalid();
    OntologyRecordRef fromRef = r.resolution.fromEntityRef(relationPath);
    OntologyRecordRef toRef = r.resolution.toEntityRef(relationPath);
    String from = canonicalObject(inputs, fromRef), to = canonicalObject(inputs, toRef);
    requireWitnesses(acceptance.path("witnesses"), r, relationPath);
    ObjectNode after = before.deepCopy();
    if ("ACCEPTED".equals(decision)) {
      boolean differentEndpoints = !from.equals(before.path("from").asText())
          || !to.equals(before.path("to").asText());
      if (differentEndpoints && !facets.contains("ENDPOINTS")) throw invalid();
      boolean endpointsChanged = facets.contains("ENDPOINTS") && differentEndpoints;
      if (before.has("direction") && !facets.contains("ENDPOINTS")
          && (facets.contains("NATIVE_REFERENCE") || facets.contains("NATIVE_HANDOFF"))
          && !before.path("direction").equals(proposalRelation.path("direction"))) throw invalid();
      if (endpointsChanged && ((before.has("linkAssessment") && !facets.contains("NATIVE_LINK_ASSESSMENT"))
          || (before.has("reference") && !facets.contains("NATIVE_REFERENCE"))
          || (before.has("handoff") && !facets.contains("NATIVE_HANDOFF")))) throw invalid();
      if (endpointsChanged) requireCompatibleCanonicalFacets(before, from, to);
      if (facets.contains("ENDPOINTS")) {
        after.put("from", from).put("to", to);
        after.set("fromEntityRef", fromRef.toJson()); after.set("toEntityRef", toRef.toJson());
        if (before.has("direction")) after.set("direction", proposalRelation.path("direction").deepCopy());
      }
      if (facets.contains("NAME")) {
        if (!proposalRelation.path("businessName").isTextual()) throw invalid();
        after.set("businessName", proposalRelation.path("businessName").deepCopy());
        after.set("name", proposalRelation.path("businessName").deepCopy());
      }
      if (facets.contains("MEANING")) {
        if (!proposalRelation.path("meaning").isTextual()) throw invalid();
        after.set("meaning", proposalRelation.path("meaning").deepCopy());
      }
      if (facets.contains("NATIVE_LINK_ASSESSMENT")) {
        String assessmentPath = relationPath.substring(0, relationPath.length() - "/relation".length()) + "/linkAssessment";
        OntologyRecordRef assessment = new OntologyRecordRef(r.prepared.packet().task().taskRef(), "linkAssessment", assessmentPath);
        if (!r.valid.contains(assessment) || !r.raw.at(assessmentPath).isObject()) throw invalid();
        after.set("linkAssessment", r.raw.at(assessmentPath).deepCopy());
      }
      for (String nativeCategory : List.of("reference", "handoff")) {
        String facet = "reference".equals(nativeCategory) ? "NATIVE_REFERENCE" : "NATIVE_HANDOFF";
        if (!facets.contains(facet)) continue;
        if (!relationPath.startsWith("/comparisons/")) throw invalid();
        String nativeRecordPath = relationPath.substring(0, relationPath.length() - "/relation".length()) + "/" + nativeCategory;
        OntologyRecordRef ref = new OntologyRecordRef(r.prepared.packet().task().taskRef(), nativeCategory, nativeRecordPath);
        if (!r.valid.contains(ref) || !r.raw.at(nativeRecordPath).isObject()) throw invalid();
        after.set(nativeCategory, r.raw.at(nativeRecordPath).deepCopy());
      }
    }
    return new VerifiedReplacement(digest(inputs.input), digest(inputs.effective), effectiveKey,
        digest(before), from, to, "ACCEPTED".equals(decision), after);
  }

  private static void requireWitnesses(JsonNode witnesses, VerifiedReferenceProposal r, String relationPath) {
    if (!witnesses.isArray() || witnesses.isEmpty()) throw invalid();
    Set<String> seen = new HashSet<>();
    for (JsonNode item : witnesses) {
      ObjectNode witness = object(item);
      fields(witness, Set.of("proposalEvidencePointer", "unitKey"));
      String evidencePath = text(witness, "proposalEvidencePointer");
      String prefix = relationPath + "/evidence/";
      String unit = text(witness, "unitKey");
      if (!evidencePath.startsWith(prefix) || !evidencePath.substring(prefix.length()).matches("(?:0|[1-9][0-9]*)")
          || !seen.add(evidencePath) || !unit.equals(r.raw.at(evidencePath).path("unitKey").asText())
          || !r.prepared.packet().sourceMap().path("issuedEvidenceUnits").path(unit).isObject()) throw invalid();
    }
  }

  static Map<String, VerifiedReplacement> canonicalReplacements(List<VerifiedReplacement> replacements) {
    Map<String, VerifiedReplacement> result = new HashMap<>();
    for (VerifiedReplacement replacement : replacements)
      if (replacement.canonicalAfter != null && result.putIfAbsent(replacement.key, replacement) != null) throw invalid();
    return Map.copyOf(result);
  }

  static ObjectNode applyCanonical(ObjectNode before, VerifiedReplacement replacement) {
    if (!digest(before).equals(replacement.beforeSha)) throw invalid();
    return replacement.canonicalAfter.deepCopy();
  }

  static ObjectNode apply(OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog effective,
      List<VerifiedReplacement> replacements) {
    ObjectNode in = input.toJson(), result = effective.toJson();
    Set<String> keys = new HashSet<>();
    for (VerifiedReplacement replacement : List.copyOf(replacements)) {
      if (replacement == null || !digest(in).equals(replacement.inputSha)
          || !digest(effective.toJson()).equals(replacement.effectiveSha)
          || !keys.add(replacement.key)) throw invalid();
      if (replacement.canonicalAfter != null) continue;
      ObjectNode row = uniqueRelation(result, replacement.key);
      if (!digest(row).equals(replacement.beforeSha)) throw invalid();
      if (replacement.accepted) row.put("from", replacement.from).put("to", replacement.to);
    }
    return result;
  }

  private static void verifyTargetFacet(VerifiedReplacementInputs inputs, JsonNode targetRef, JsonNode facet) {
    String task = targetRef.path("taskRef").asText();
    if (task.isBlank()) throw invalid();
    OntologyRefinementInput input = OntologyRefinementInput.reopen(inputs.input);
    boolean found = false;
    for (ObjectNode candidate : input.canonicalCandidateMenu(List.of(task))) {
      if (candidate.path("sourceFacets").path(0).equals(targetRef)
          && candidate.path("record").equals(facet)
          && OntologyRefinementInput.matchesCanonicalCandidate(List.of(candidate), candidate)) {
        if (found) throw invalid();
        boolean issued = false;
        for (JsonNode requestCandidate : inputs.build.input().path("candidates"))
          if (candidate.equals(requestCandidate)) issued = true;
        if (!issued) throw invalid();
        found = true;
      }
    }
    if (!found) throw invalid();
  }

  private static Map<String, String> verifyOrigins(VerifiedReplacementInputs inputs, String slot,
      String targetLocalKey, String targetKey) {
    String owner = inputs.build.request().taskId() + ":" + slot;
    JsonNode groups = inputs.buildResponse.path("byTarget").path(slot).path("records");
    if (!groups.isObject()) throw invalid();
    Map<String, String> categories = new HashMap<>();
    var fields = groups.fields();
    while (fields.hasNext()) {
      var group = fields.next();
      if (!group.getValue().isArray()) throw invalid();
      String category = "links".equals(group.getKey()) ? "relations" : group.getKey();
      for (JsonNode record : group.getValue()) {
        String key = text(record, "key");
        if (categories.putIfAbsent(key, category) != null) throw invalid();
      }
    }
    Set<String> candidates = new HashSet<>();
    for (JsonNode candidate : inputs.build.input().path("candidates")) candidates.add(text(candidate, "key"));
    for (String key : categories.keySet()) if (candidates.contains(key)) throw invalid();
    Map<String, String> objectOrigins = new HashMap<>();
    Set<String> localKeys = new HashSet<>(), addresses = new HashSet<>();
    boolean foundTarget = false;
    for (JsonNode value : inputs.effective.path("metadata").path("responseLocalKeyOrigins")) {
      if (!owner.equals(value.path("taskKey").asText())) continue;
      ObjectNode origin = object(value);
      fields(origin, Set.of("taskKey", "category", "localKey", "address"));
      String local = text(origin, "localKey"), category = text(origin, "category"), address = text(origin, "address");
      String expected = "response-local:" + owner + ":" + category + ":" + local;
      // Suffix variants need the actual earlier overlay baseline; this seam does not guess it.
      if (!expected.equals(address) || !category.equals(categories.get(local))
          || !localKeys.add(local) || !addresses.add(address)) throw invalid();
      if ("objects".equals(category)) objectOrigins.put(local, address);
      if ("relations".equals(category) && targetLocalKey.equals(local) && targetKey.equals(address)) foundTarget = true;
    }
    if (!foundTarget || !"relations".equals(categories.get(targetLocalKey))) throw invalid();
    // An object reference that was created in this slot must have its own exact origin.
    for (var entry : categories.entrySet()) {
      if ("objects".equals(entry.getValue()) && !objectOrigins.containsKey(entry.getKey())) throw invalid();
    }
    return objectOrigins;
  }

  private static void rewriteReferences(ObjectNode row, Map<String, String> objects) {
    rewrite(row, "from", objects); rewrite(row, "to", objects);
    for (String field : List.of("referenceDirection", "businessDirection")) {
      if (row.path(field) instanceof ObjectNode direction) {
        rewrite(direction, "fromRef", objects); rewrite(direction, "toRef", objects);
      }
    }
    for (JsonNode node : row.path("connections")) if (node instanceof ObjectNode connection) {
      rewrite(connection, "holderRef", objects); rewrite(connection, "targetRef", objects);
    }
    JsonNode owners = row.path("owners");
    if (owners instanceof ArrayNode values) for (int i = 0; i < values.size(); i++) {
      String replacement = objects.get(values.get(i).asText());
      if (replacement != null) values.set(i, com.fasterxml.jackson.databind.node.TextNode.valueOf(replacement));
    }
  }

  private static void rewrite(ObjectNode object, String field, Map<String, String> objects) {
    String replacement = objects.get(object.path(field).asText());
    if (replacement != null) object.put(field, replacement);
  }

  private static void requireCompatibleCanonicalFacets(ObjectNode before, String from, String to) {
    Set<String> endpoints = new HashSet<>(); endpoints.add(from); endpoints.add(to);
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode direction = before.get(field);
      if (direction == null || direction.isNull()) continue;
      if (!direction.isObject() || !endpoints.contains(direction.path("fromRef").asText())
          || !endpoints.contains(direction.path("toRef").asText())) throw invalid();
    }
    JsonNode connections = before.get("connections");
    if (connections == null || connections.isNull()) return;
    if (!connections.isArray()) throw invalid();
    for (JsonNode connection : connections)
      if (!connection.isObject() || !endpoints.contains(connection.path("holderRef").asText())
          || !endpoints.contains(connection.path("targetRef").asText())) throw invalid();
  }

  private static void requireCompatibleUnchangedFacets(ObjectNode before, String from, String to) {
    Set<String> endpoints = new HashSet<>(); endpoints.add(from); endpoints.add(to);
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode direction = before.get(field);
      if (direction == null || direction.isNull()) continue;
      if (!direction.isObject() || !endpoints.contains(direction.path("fromRef").asText())
          || !endpoints.contains(direction.path("toRef").asText())) throw invalid();
    }
    JsonNode connections = before.path("connections");
    if (!connections.isArray()) throw invalid();
    for (JsonNode connection : connections) {
      if (!connection.isObject() || !endpoints.contains(connection.path("holderRef").asText())
          || !endpoints.contains(connection.path("targetRef").asText())) throw invalid();
    }
  }

  private static String canonicalObject(VerifiedReplacementInputs inputs, OntologyRecordRef ref) {
    if (ref == null || !"entities".equals(ref.category())) throw invalid();
    OntologyRefinementInput input = OntologyRefinementInput.reopen(inputs.input);
    String found = null;
    for (ObjectNode candidate : input.canonicalCandidateMenu(List.of(ref.taskRef()))) {
      JsonNode facet = candidate.path("sourceFacets").path(0);
      if (!"objects".equals(candidate.path("category").asText())
          || !ref.taskRef().equals(facet.path("taskRef").asText())
          || !ref.category().equals(facet.path("category").asText())
          || !ref.path().equals(facet.path("path").asText())) continue;
      if (!OntologyRefinementInput.matchesCanonicalCandidate(List.of(candidate), candidate) || found != null) throw invalid();
      found = text(candidate, "key");
    }
    if (found == null) throw invalid();
    return found;
  }

  private static ObjectNode uniqueRelation(ObjectNode catalog, String key) {
    ObjectNode result = null;
    for (JsonNode node : catalog.path("relations")) {
      if (!key.equals(node.path("key").asText())) continue;
      if (result != null || !(node instanceof ObjectNode object)) throw invalid();
      result = object;
    }
    if (result == null) throw invalid();
    return result;
  }

  private static String digest(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray());
  }
  private static ObjectNode object(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }
  private static String text(JsonNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.asText().isBlank()) throw invalid();
    return node.asText();
  }
  private static void fields(ObjectNode object, Set<String> expected) {
    Set<String> names = new HashSet<>(); object.fieldNames().forEachRemaining(names::add);
    if (!names.equals(expected)) throw invalid();
  }
  private static String pointer(String value) { return value.replace("~", "~0").replace("/", "~1"); }
  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("REVIEWED_RELATION_REPLACEMENT_INVALID");
  }
}
