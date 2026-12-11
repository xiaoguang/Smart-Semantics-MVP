package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded production validation for a generated ontology response. */
public final class OntologyResultValidator {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  public OntologyValidationReport validate(
      PreparedOntologyRequest prepared, ImmutableBytes actualResponse) {
    Objects.requireNonNull(prepared, "prepared");
    Objects.requireNonNull(actualResponse, "actualResponse");
    Check check = new Check(prepared);
    JsonNode parsed;
    try {
      parsed = JSON.parseStrictJson(actualResponse);
    } catch (RuntimeException failure) {
      check.bad(
          "transport",
          "ONTOLOGY_JSON_INVALID",
          "response",
          List.of(),
          "one strict JSON value",
          "unparseable");
      return new OntologyValidationReport(check.issues, null, null);
    }
    if (!(parsed instanceof ObjectNode root)) {
      check.bad(
          "schema",
          "ONTOLOGY_SCHEMA_INVALID",
          "response",
          List.of(),
          "JSON object",
          parsed.getNodeType().name());
      return new OntologyValidationReport(check.issues, null, null);
    }
    check.schema(root);
    OntologyReferenceIndex index = OntologyReferenceIndex.of(root);
    for (String duplicate : index.duplicates())
      check.bad(
          "references",
          "ONTOLOGY_ID_DUPLICATE",
          duplicate,
          List.of(),
          "unique identifier within category",
          duplicate);
    Sources sources = new Sources(prepared.packet());
    check.validate(root, index, sources);
    ImmutableBytes canonical =
        check.issues.stream().noneMatch(i -> "ERROR".equals(i.severity()))
            ? JSON.encodeCanonical(root)
            : null;
    return new OntologyValidationReport(check.issues, root, canonical, prepared.packet().input());
  }

  /**
   * Validates a use-first response without allowing one invalid record to erase unrelated valid
   * formal records. The v1 overload above intentionally retains its original all-or-nothing
   * behavior.
   */
  public OntologyUseValidationReport validate(
      PreparedOntologyUseRequest prepared, ImmutableBytes actualResponse) {
    Objects.requireNonNull(prepared, "prepared");
    Objects.requireNonNull(actualResponse, "actualResponse");
    return validateDerivedUse(
        prepared.packet(), prepared.schema(), prepared.validationPolicy(), actualResponse);
  }

  /** Validates a derived root using its original basis, schema, and validation policy. */
  OntologyUseValidationReport validateDerivedUse(
      PreparedUse packet, JsonNode originalSchema, String validationPolicy,
      ImmutableBytes derivedResponse) {
    Objects.requireNonNull(packet, "packet");
    Objects.requireNonNull(originalSchema, "originalSchema");
    Objects.requireNonNull(derivedResponse, "derivedResponse");
    JsonNode parsed;
    try {
      parsed = JSON.parseStrictJson(derivedResponse);
    } catch (RuntimeException failure) {
      return invalidUseReport(
          "transport",
          "ONTOLOGY_JSON_INVALID",
          "response",
          List.of(),
          "one strict JSON value",
          "unparseable");
    }
    if (!(parsed instanceof ObjectNode)) {
      return invalidUseReport(
          "schema",
          "ONTOLOGY_SCHEMA_INVALID",
          "response",
          List.of(),
          "JSON object matching the prepared schema",
          parsed.getNodeType().name());
    }
    final OntologyUseResponse response;
    try {
      response = OntologyUseResponse.parse(derivedResponse, originalSchema);
    } catch (RuntimeException failure) {
      return invalidUseReport(
          "schema",
          "ONTOLOGY_SCHEMA_INVALID",
          "response",
          List.of(),
          "closed prepared response schema",
          "schema validation failed");
    }
    if (!packet.task().taskRef().equals(response.taskRef())
        || packet.task().kind() != response.kind()) {
      return invalidUseReport(
          "schema",
          "ONTOLOGY_SCHEMA_INVALID",
          "response",
          List.of(),
          "task identity matching the prepared packet",
          "task identity mismatch");
    }
    boolean ordinary = OntologyUseWireContract.isReadingDrivenSchema(response.schemaVersion());
    if (ordinary != OntologyRequestFactory.isReadingDrivenValidationPolicy(validationPolicy)) {
      return invalidUseReport("schema", "ONTOLOGY_SCHEMA_INVALID", "response", List.of(),
          "the exact schema and validation policy frozen together", "mixed reading contracts");
    }
    UseCheck check = new UseCheck(packet, validationPolicy, response);
    return ordinary ? check.validateReadingDriven() : check.validate();
  }

  /**
   * Rechecks a stored proposal fragment only against the frozen sources selected by its task.
   * This shares evidence quotation CRLF normalization, unique-context, and retained physical
   * projection semantics without accepting an evidence reference from another task.
   */
  public static boolean matchesFrozenUseEvidenceTree(
      ObjectNode sourceSet, ObjectNode sourceMap, JsonNode candidate) {
    if (sourceSet == null || sourceMap == null || candidate == null) return false;
    EvidenceTreeCheck check = new EvidenceTreeCheck(sourceSet, sourceMap);
    check.visit(candidate);
    return check.sawEvidence && check.valid;
  }

  private static boolean matchesFrozenUseEvidence(
      JsonNode bodies,
      JsonNode sourceUnits,
      JsonNode allowedSourceUnits,
      ObjectNode sourceMap,
      JsonNode evidence) {
    if (!(evidence instanceof ObjectNode value)) return false;
    Map<String, String> bodiesByRef = new LinkedHashMap<>();
    for (JsonNode body : bodies) {
      String bodyRef = body.path("bodyRef").asText();
      if (!bodyRef.isBlank() && body.path("text").isTextual()) {
        bodiesByRef.put(bodyRef, body.path("text").asText());
      }
    }
    Set<String> allowed = new LinkedHashSet<>();
    for (JsonNode unit : allowedSourceUnits) {
      String sourceRef = unit.path("unitRef").asText();
      if (!sourceRef.isBlank()) allowed.add(sourceRef);
    }
    if (allowed.isEmpty()) {
      for (JsonNode unit : sourceUnits) {
        String sourceRef = unit.path("unitRef").asText();
        if (!sourceRef.isBlank()) allowed.add(sourceRef);
      }
    }
    Map<String, SourceBody> sources = new LinkedHashMap<>();
    for (JsonNode unit : sourceUnits) {
      String sourceRef = unit.path("unitRef").asText();
      String bodyRef = unit.path("bodyRef").asText();
      String body = bodiesByRef.get(bodyRef);
      if (!sourceRef.isBlank() && body != null) sources.put(sourceRef, new SourceBody(bodyRef, body));
    }
    String sourceRef = value.path("sourceRef").asText();
    SourceBody source = sources.get(sourceRef);
    if (source == null || !allowed.contains(sourceRef)) return false;
    String quote = value.path("quote").asText();
    if (quote.isEmpty()) return false;
    String before = value.path("contextBefore").asText();
    String after = value.path("contextAfter").asText();
    NormalizedText body = normalize(source.text());
    String normalizedQuote = normalize(quote).text();
    String normalizedBefore = normalize(before).text();
    String normalizedAfter = normalize(after).text();
    int matches = 0;
    for (int start = body.text().indexOf(normalizedQuote);
        start >= 0;
        start = body.text().indexOf(normalizedQuote, start + 1)) {
      int end = start + normalizedQuote.length();
      if (!body.text().regionMatches(
          Math.max(0, start - normalizedBefore.length()),
          normalizedBefore,
          0,
          normalizedBefore.length())) {
        continue;
      }
      if (normalizedBefore.length() > start) continue;
      if (end + normalizedAfter.length() > body.text().length()) continue;
      if (!body.text().regionMatches(end, normalizedAfter, 0, normalizedAfter.length())) continue;
      int windowStart = start - normalizedBefore.length();
      int windowEnd = end + normalizedAfter.length();
      if (!isInsideRetainedProjection(
          sourceMap,
          source.bodyRef(),
          body.rawOffsets()[windowStart],
          body.rawOffsets()[windowEnd])) {
        continue;
      }
      matches++;
    }
    return matches == 1;
  }

  /** Literal existence in the declared source; model context is retained as explanation only. */
  private static boolean matchesFrozenUseLiteralQuote(
      JsonNode bodies,
      JsonNode sourceUnits,
      JsonNode allowedSourceUnits,
      ObjectNode sourceMap,
      JsonNode evidence) {
    if (!(evidence instanceof ObjectNode value)
        || !value.path("sourceRef").isTextual() || !value.path("quote").isTextual()) return false;
    Map<String, String> bodiesByRef = new LinkedHashMap<>();
    for (JsonNode body : bodies) {
      String bodyRef = body.path("bodyRef").asText();
      if (!bodyRef.isBlank() && body.path("text").isTextual()) {
        bodiesByRef.put(bodyRef, body.path("text").asText());
      }
    }
    Set<String> allowed = new LinkedHashSet<>();
    for (JsonNode unit : allowedSourceUnits) {
      String sourceRef = unit.path("unitRef").asText();
      if (!sourceRef.isBlank()) allowed.add(sourceRef);
    }
    if (allowed.isEmpty()) {
      for (JsonNode unit : sourceUnits) {
        String sourceRef = unit.path("unitRef").asText();
        if (!sourceRef.isBlank()) allowed.add(sourceRef);
      }
    }
    Map<String, SourceBody> sources = new LinkedHashMap<>();
    for (JsonNode unit : sourceUnits) {
      String sourceRef = unit.path("unitRef").asText();
      String bodyRef = unit.path("bodyRef").asText();
      String body = bodiesByRef.get(bodyRef);
      if (!sourceRef.isBlank() && body != null) sources.put(sourceRef, new SourceBody(bodyRef, body));
    }
    String sourceRef = value.path("sourceRef").asText();
    SourceBody source = sources.get(sourceRef);
    if (source == null || !allowed.contains(sourceRef)) return false;
    String quote = value.path("quote").asText();
    if (quote.isEmpty()) return false;
    NormalizedText body = normalize(source.text());
    String normalizedQuote = normalize(quote).text();
    for (int start = body.text().indexOf(normalizedQuote);
        start >= 0;
        start = body.text().indexOf(normalizedQuote, start + 1)) {
      int end = start + normalizedQuote.length();
      if (isInsideRetainedProjection(sourceMap, source.bodyRef(),
          body.rawOffsets()[start], body.rawOffsets()[end])) return true;
    }
    return false;
  }

  private static boolean isInsideRetainedProjection(
      ObjectNode sourceMap, String bodyRef, int start, int end) {
    boolean hasSegments = false;
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
      hasSegments = true;
      int segmentStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int length = segment.path("lengthUtf16").asInt(-1);
      if (segmentStart < 0
          || length <= 0
          || segmentStart > start
          || (long) segmentStart + length <= start) continue;
      long projectedEnd = (long) segmentStart + length;
      if (end <= projectedEnd) return true;
      String path = segment.path("path").asText();
      String sha256 = segment.path("sha256").asText();
      int sourceStart = segment.path("sourceStartOffsetUtf16").asInt(-1);
      if (path.isBlank() || sha256.isBlank() || sourceStart < 0) continue;
      long sourceEnd = (long) sourceStart + length;
      while (projectedEnd < end) {
        JsonNode next = null;
        for (JsonNode candidate : sourceMap.path("projectionSegments")) {
          if (bodyRef.equals(candidate.path("bodyRef").asText())
              && path.equals(candidate.path("path").asText())
              && sha256.equals(candidate.path("sha256").asText())
              && candidate.path("projectedStartOffsetUtf16").asLong(-1) == projectedEnd
              && candidate.path("sourceStartOffsetUtf16").asLong(-1) == sourceEnd
              && candidate.path("lengthUtf16").asInt(-1) > 0) {
            next = candidate;
            break;
          }
        }
        if (next == null) break;
        int nextLength = next.path("lengthUtf16").asInt();
        projectedEnd += nextLength;
        sourceEnd += nextLength;
      }
      if (end <= projectedEnd) return true;
    }
    return !hasSegments;
  }

  private static NormalizedText normalize(String value) {
    StringBuilder text = new StringBuilder(value.length());
    List<Integer> offsets = new ArrayList<>();
    for (int index = 0; index < value.length(); index++) {
      offsets.add(index);
      char current = value.charAt(index);
      if (current == '\r' && index + 1 < value.length() && value.charAt(index + 1) == '\n') {
        text.append('\n');
        index++;
      } else {
        text.append(current);
      }
    }
    int[] rawOffsets = new int[offsets.size() + 1];
    for (int index = 0; index < offsets.size(); index++) rawOffsets[index] = offsets.get(index);
    rawOffsets[offsets.size()] = value.length();
    return new NormalizedText(text.toString(), rawOffsets);
  }

  private static final class EvidenceTreeCheck {
    private final ObjectNode sourceSet;
    private final ObjectNode sourceMap;
    private boolean sawEvidence;
    private boolean valid = true;

    EvidenceTreeCheck(ObjectNode sourceSet, ObjectNode sourceMap) {
      this.sourceSet = sourceSet;
      this.sourceMap = sourceMap;
    }

    void visit(JsonNode value) {
      if (!valid) return;
      if (value instanceof ObjectNode object) {
        var fields = object.fields();
        while (fields.hasNext()) {
          Map.Entry<String, JsonNode> field = fields.next();
          if ("evidence".equals(field.getKey()) || "sourceEvidence".equals(field.getKey())) {
            if (!(field.getValue() instanceof ArrayNode evidence)) {
              valid = false;
              return;
            }
            sawEvidence = true;
            for (JsonNode item : evidence) {
              if (!matchesFrozenUseEvidence(
                  sourceSet.path("bodies"),
                  sourceSet.path("sourceUnits"),
                  sourceSet.path("sourceUnits"),
                  sourceMap,
                  item)) {
                valid = false;
                return;
              }
            }
          } else {
            visit(field.getValue());
          }
        }
      } else if (value instanceof ArrayNode values) {
        for (JsonNode item : values) visit(item);
      }
    }
  }

  private record SourceBody(String bodyRef, String text) {}

  private record NormalizedText(String text, int[] rawOffsets) {}

  private static OntologyUseValidationReport invalidUseReport(
      String layer,
      String code,
      String targetRef,
      List<String> sourceRefs,
      String expected,
      String actual) {
    return new OntologyUseValidationReport(
        false,
        List.of(
            new OntologyValidationReport.Issue(
                layer, code, targetRef, sourceRefs, expected, actual, "ERROR")),
        null,
        List.of(),
        JsonNodeFactory.instance.arrayNode(),
        JsonNodeFactory.instance.arrayNode(),
        JsonNodeFactory.instance.arrayNode(),
        List.of());
  }

  /** Finite ontology-record checks over schema-valid, frozen use-first records. */
  private static final class UseCheck {
    private final PreparedUse packet;
    private final String validationPolicy;
    private final OntologyUseResponse response;
    private final ObjectNode root;
    private final ObjectNode input;
    private final ObjectNode sourceMap;
    private final Map<OntologyRecordRef, ObjectNode> records = new LinkedHashMap<>();
    private final Map<String, OntologyRecordRef> recordsByPath = new LinkedHashMap<>();
    private final Map<OntologyRecordRef, ObjectNode> priorRecords = new LinkedHashMap<>();
    private final Set<OntologyRecordRef> validPriorRecords = new LinkedHashSet<>();
    private final Map<OntologyRecordRef, Set<OntologyRecordRef>> dependencies = new LinkedHashMap<>();
    private final Set<OntologyRecordRef> invalid = new LinkedHashSet<>();
    private final List<OntologyValidationReport.Issue> issues = new ArrayList<>();
    private final Map<Integer, OntologyRecordRef> issueOwners = new LinkedHashMap<>();
    private final ArrayNode algorithmCoverage = JsonNodeFactory.instance.arrayNode();
    private final ArrayNode callPairs = JsonNodeFactory.instance.arrayNode();
    private final ArrayNode derivedMetrics = JsonNodeFactory.instance.arrayNode();
    private final Set<OntologyRecordRef> eligibleQuantityComparisons = new LinkedHashSet<>();
    private boolean orderedRootComparisons = true;
    private final Map<String, Boolean> orderedBindingComparisons = new LinkedHashMap<>();

    UseCheck(PreparedUse packet, String validationPolicy, OntologyUseResponse response) {
      this.packet = packet;
      this.validationPolicy = validationPolicy;
      this.response = response;
      this.root = response.toJson();
      this.input = packet.input();
      this.sourceMap = packet.sourceMap();
      indexCurrentRecords();
      indexPriorRecords();
    }

    /** Structural references and literal source matching only; model meaning is not adjudicated. */
    OntologyUseValidationReport validateReadingDriven() {
      validPriorRecords.addAll(priorRecords.keySet());
      for (var entry : records.entrySet()) {
        validateEvidence(entry.getKey(), entry.getValue(), entry.getKey().path());
        validateRecordReferences(entry.getKey(), entry.getValue(), entry.getKey().path(), false);
      }
      List<OntologyRecordRef> valid = records.keySet().stream()
          .filter(record -> !invalid.contains(record)).toList();
      return new OntologyUseValidationReport(true, issues, response, valid,
          algorithmCoverage, callPairs, derivedMetrics, new ArrayList<>(invalid));
    }

    OntologyUseValidationReport validate() {
      for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
        OntologyRecordRef record = entry.getKey();
        validateRequiredEvidence(record, entry.getValue(), record.path());
        validateEvidence(record, entry.getValue(), record.path());
        validateRecordReferences(record, entry.getValue(), record.path(), false);
        validateWriteBinding(record, entry.getValue());
        validateUnresolvedCall(record, entry.getValue());
        registerOperationalDependencies(record, entry.getValue());
        if (OntologyRequestFactory.supportsFirstLayerValidationPolicy(validationPolicy)) {
          JsonNode formula = switch (record.category()) {
            case "measures", "transforms" -> entry.getValue().path("expression");
            case "metrics" -> entry.getValue().path("formula");
            default -> null;
          };
          if (formula != null && formula.isObject()
              && ((response.kind() == OntologyUseKind.LOCAL
                      && Set.of("measures", "metrics").contains(record.category()))
                  || (response.kind() == OntologyUseKind.COMPUTATION
                      && "transforms".equals(record.category())))) {
            validateFormula(record, formula, append(record.path(),
                "metrics".equals(record.category()) ? "formula" : "expression"), "expressions");
            registerTypedFormulaDependencies(record, formula);
          }
        }
      }
      if (response.kind() == OntologyUseKind.LOCAL) {
        for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
          switch (entry.getKey().category()) {
            case "valueStages" -> validateValueStage(entry.getKey(), entry.getValue());
            case "valueSummaries" -> validateValueSummary(entry.getKey(), entry.getValue());
            default -> {
              // Other record rules remain specific to their response kind.
            }
          }
        }
      }
      if (usesScopedEndpointReferences() || usesSourceUnitReferences()) validateScopedEndpointReferences();
      if (response.kind() == OntologyUseKind.BUSINESS_BINDING) validateBusinessBinding();
      propagateOperationalInvalidity();
      deriveAlgorithmCoverage();
      deriveCallPairs();
      if (response.kind() == OntologyUseKind.BUSINESS_BINDING) deriveBusinessMetrics();
      List<OntologyRecordRef> valid = new ArrayList<>();
      for (OntologyRecordRef record : records.keySet()) if (!invalid.contains(record)) valid.add(record);
      boolean distinct = OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION.equals(validationPolicy);
      List<OntologyValidationReport.Issue> resultIssues = issues;
      Map<Integer, OntologyRecordRef> resultOwners = null;
      if (distinct) {
        resultIssues = new ArrayList<>();resultOwners = new LinkedHashMap<>();
        Set<OwnedDiagnostic> seen = new LinkedHashSet<>();
        for (int index = 0; index < issues.size(); index++) {
          OntologyRecordRef owner = issueOwners.get(index);
          if (!seen.add(new OwnedDiagnostic(issues.get(index), owner))) continue;
          if (owner != null) resultOwners.put(resultIssues.size(), owner);
          resultIssues.add(issues.get(index));
        }
      }
      return new OntologyUseValidationReport(
          true,
          resultIssues,
          response,
          valid,
          algorithmCoverage,
          callPairs,
          derivedMetrics,
          new ArrayList<>(invalid), resultOwners);
    }

    private record OwnedDiagnostic(OntologyValidationReport.Issue issue, OntologyRecordRef owner) {}

    private boolean usesScopedEndpointReferences() {
      return response.kind() == OntologyUseKind.REFERENCE
          && ("urn:sourceanalysis:ontology-reference-response-v2".equals(response.schemaVersion())
              || ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol().equals(response.schemaVersion()))
          && "ontology-use-input-v2".equals(input.path("schemaVersion").asText());
    }

    private boolean usesSourceUnitReferences() {
      return response.kind() == OntologyUseKind.REFERENCE
          && "urn:sourceanalysis:ontology-reference-response-v3".equals(response.schemaVersion())
          && Set.of("ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText());
    }

    private boolean usesScopedRelationBindings() {
      return response.kind() == OntologyUseKind.BUSINESS_BINDING
          && "urn:sourceanalysis:ontology-business-binding-response-v2".equals(response.schemaVersion());
    }

    private void validateScopedEndpointReferences() {
      boolean source = "SOURCE_SELECTION".equals(root.path("kindVariant").asText());
      String sceneField = source ? "fixedComparisons" : "fixedLinkPairs";
      String resultField = source ? "comparisons" : "linkResults";
      String firstField = source ? "candidateDefinitions" : "leftDefinitions";
      String secondField = source ? "currentDefinitions" : "rightDefinitions";
      JsonNode scenes = input.path(sceneField);
      JsonNode projection = sourceMap.path("useFirstEndpointCatalog");
      JsonNode catalog = input.path("entityCatalog");
      JsonNode mappedCatalog = sourceMap.path("useFirstEntityCatalog");

      // Detail records inherit only their catalog owner, not any relationship.
      for (OntologyRecordRef record : records.keySet()) {
        List<String> tokens = OntologyRecordRef.pointerTokens(record.path());
        if (tokens.size() < 3 || !"entityDetails".equals(tokens.get(0))) continue;
        String key = tokens.get(1);
        OntologyRecordRef owner = recordReference(catalog.path(key));
        boolean found = false;
        var sceneEntries = scenes.fields();
        while (sceneEntries.hasNext()) {
          Map.Entry<String, JsonNode> entry = sceneEntries.next();
          JsonNode scene = entry.getValue();
          JsonNode mappedScene = projection.path(entry.getKey());
          if ((member(scene.path(firstField), key)
                  && endpointValid(key, scene, mappedScene, firstField, catalog, mappedCatalog))
              || (member(scene.path(secondField), key)
                  && endpointValid(key, scene, mappedScene, secondField, catalog, mappedCatalog))) {
            found = true;
            break;
          }
        }
        if (!found || owner == null || !validPriorRecords.contains(owner)) {
          invalidate(record, "references", "ONTOLOGY_REFERENCE_V2_OWNER_INVALID", record.path(),
              List.of(), "exact valid catalog owner in a fixed scene", key);
        }
      }

      var resultEntries = root.path(resultField).fields();
      while (resultEntries.hasNext()) {
        Map.Entry<String, JsonNode> entry = resultEntries.next();
        String key = entry.getKey();
        String base = append("/" + resultField, key);
        JsonNode result = entry.getValue();
        JsonNode scene = scenes.path(key);
        JsonNode mappedScene = projection.path(key);
        boolean corroborating = usesSourceUnitReferences()
            && OntologyUseResponse.referenceV3CorroborationPolicy(sourceMap, response.taskRef());
        boolean sceneValid = scene.isObject() && mappedScene.isObject()
            && sceneIdentityValid(source, scene, mappedScene, corroborating);
        if (!sceneValid) {
          issues.add(new OntologyValidationReport.Issue("references", "ONTOLOGY_REFERENCE_V2_SCENE_INVALID",
              base, List.of(), "the exact fixed scene and source-map identity", "scene is unavailable or inconsistent", "ERROR"));
        }
        JsonNode bindings = result.path("bindings");
        String state = result.path("state").asText();
        boolean stateValid = source || ("HAS_BINDINGS".equals(state) ? !bindings.isEmpty()
            : ("NO_LINK".equals(state) || "UNRESOLVED".equals(state)) && bindings.isEmpty());
        if (!source && !stateValid) {
          issues.add(new OntologyValidationReport.Issue("references", "ONTOLOGY_REFERENCE_V2_STATE_INVALID",
              append(base, "state"), List.of(), "HAS_BINDINGS with bindings or NO_LINK/UNRESOLVED without bindings",
              state, "ERROR"));
        }
        if (!source) {
          int evidenceIndex = 0;
          for (JsonNode evidence : result.path("evidence")) {
            if (!evidenceMatches(evidence)) {
              issues.add(new OntologyValidationReport.Issue("evidence", "ONTOLOGY_QUOTE_MISMATCH",
                  append(append(base, "evidence"), Integer.toString(evidenceIndex)), List.of(),
                  "one continuous quote in the declared frozen source body", "evidence did not match", "ERROR"));
              sceneValid = false;
            }
            evidenceIndex++;
          }
        }
        Set<String> invalidMatches = new LinkedHashSet<>();
        if (source) {
          var matchEntries = result.path("sourceMatches").fields();
          while (matchEntries.hasNext()) {
            Map.Entry<String, JsonNode> matchEntry = matchEntries.next();
            String matchPath = append(append(base, "sourceMatches"), matchEntry.getKey());
            int evidenceIndex = 0;
            for (JsonNode evidence : matchEntry.getValue().path("evidence")) {
              if (!evidenceMatches(evidence)) {
                invalidMatches.add(matchEntry.getKey());
                issues.add(new OntologyValidationReport.Issue("evidence", "ONTOLOGY_QUOTE_MISMATCH",
                    append(append(matchPath, "evidence"), Integer.toString(evidenceIndex)), List.of(),
                    "one continuous quote in the declared frozen source body", "evidence did not match", "ERROR"));
              }
              evidenceIndex++;
            }
          }
        }
        for (int i = 0; i < bindings.size(); i++) {
          JsonNode binding = bindings.get(i);
          String bindingPath = append(append(base, "bindings"), Integer.toString(i));
          OntologyRecordRef relation = recordsByPath.get(append(bindingPath, "relation"));
          if (relation == null) continue;
          // Only records inside this binding inherit the relation's validity.
          for (OntologyRecordRef child : records.keySet()) {
            if (child.path().startsWith(bindingPath + "/") && !child.equals(relation)) {
              addRecordDependency(child, relation);
            }
          }
          String first = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
          String second = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
          boolean valid = sceneValid && stateValid
              && endpointValid(first, scene, mappedScene, firstField, catalog, mappedCatalog, corroborating)
              && endpointValid(second, scene, mappedScene, secondField, catalog, mappedCatalog, corroborating)
              && (!corroborating || OntologyUseResponse.referenceV3Checks(root, sourceMap, response.taskRef(),
                  scene, result, first, second, source));
          if (source) {
            JsonNode match = result.path("sourceMatches").path(first);
            if ("YES".equals(match.path("matchesSelectedSource").asText())
                && match.path("evidence").isEmpty() && invalidMatches.add(first)) {
              issues.add(new OntologyValidationReport.Issue("evidence", "ONTOLOGY_REFERENCE_V2_MATCH_EVIDENCE_REQUIRED",
                  append(append(append(base, "sourceMatches"), first), "evidence"), List.of(),
                  "at least one evidence item for a used YES source match", "no evidence declared", "ERROR"));
            }
            valid &= "YES".equals(match.path("matchesSelectedSource").asText())
                && !invalidMatches.contains(first);
          }
          OntologyRecordRef firstRef = recordReference(catalog.path(first));
          OntologyRecordRef secondRef = recordReference(catalog.path(second));
          OntologyRecordRef from;
          OntologyRecordRef to;
          if (OntologyUseResponse.hasProgramResolvedEndpoints(response.schemaVersion())) {
            try {
              var resolution = OntologyUseResponse.resolveReferenceEndpoints(response, sourceMap);
              from = resolution.fromEntityRef(append(bindingPath, "relation"));
              to = resolution.toEntityRef(append(bindingPath, "relation"));
            } catch (IllegalArgumentException invalidResolution) {
              from = null;
              to = null;
            }
          } else {
            from = recordReference(binding.path("relation").path("fromEntityRef"));
            to = recordReference(binding.path("relation").path("toEntityRef"));
          }
          valid &= firstRef != null && secondRef != null && from != null && to != null
              && ((firstRef.equals(from) && secondRef.equals(to))
                  || (firstRef.equals(to) && secondRef.equals(from)));
          if (!valid) {
            invalidate(relation, "references", "ONTOLOGY_REFERENCE_V2_BINDING_INVALID", bindingPath,
                List.of(), "valid fixed scene, selected endpoints and matching relationship", "binding is inconsistent");
          }
          if (!source && "NO_LINK".equals(binding.path("linkAssessment").path("state").asText())) {
            invalidate(relation, "references", "ONTOLOGY_REFERENCE_V2_LINK_CONTRADICTION",
                append(append(bindingPath, "linkAssessment"), "state"), List.of(),
                "a binding assessment that does not deny the binding", "NO_LINK");
          }
          if (source) {
            JsonNode reference = binding.path("reference");
            JsonNode target = reference.path("targetIdentity");
            if ("RESOLVED".equals(target.path("state").asText())) {
              OntologyRecordRef referenceRecord = recordsByPath.get(append(bindingPath, "reference"));
              if (referenceRecord != null) addResolvedDependency(referenceRecord, target);
              OntologyRecordRef identity = recordReference(target.path("ref"));
              OntologyRecordRef identityOwner = scopedIdentityOwner(identity, catalog, mappedCatalog);
              String holder = reference.path("holderSide").asText();
              OntologyRecordRef expectedOwner = "CURRENT".equals(holder) ? firstRef
                  : "SOURCE".equals(holder) ? secondRef : null;
              if (referenceRecord != null && (expectedOwner == null || !expectedOwner.equals(identityOwner))) {
                invalidate(referenceRecord, "references", "ONTOLOGY_REFERENCE_V2_IDENTITY_OWNER_INVALID",
                    append(append(append(bindingPath, "reference"), "targetIdentity"), "ref"), List.of(),
                    "a valid identity owned by the opposite binding endpoint", "identity owner does not match");
              }
            }
          }
        }
      }
    }

    private OntologyRecordRef scopedIdentityOwner(
        OntologyRecordRef identity, JsonNode catalog, JsonNode mappedCatalog) {
      if (identity == null || !"identities".equals(identity.category())) return null;
      List<String> tokens = OntologyRecordRef.pointerTokens(identity.path());
      if (records.containsKey(identity) && tokens.size() == 4
          && "entityDetails".equals(tokens.get(0)) && "identities".equals(tokens.get(2))) {
        JsonNode owner = catalog.path(tokens.get(1));
        if (!owner.equals(mappedCatalog.path(tokens.get(1)))) return null;
        OntologyRecordRef ref = recordReference(owner);
        return ref != null && "entities".equals(ref.category()) && validPriorRecords.contains(ref) ? ref : null;
      }
      if (validPriorRecords.contains(identity) && tokens.size() == 3
          && "ontology".equals(tokens.get(0)) && "identities".equals(tokens.get(1))) {
        ObjectNode original = priorRecords.get(identity);
        boolean local = false;
        for (JsonNode snapshot : input.path("taskPrerequisites")) {
          if ("LOCAL".equals(snapshot.path("kind").asText())
              && identity.taskRef().equals(snapshot.path("taskRef").asText())
              && original != null && original.equals(snapshot.path("response").at(identity.path()))) {
            local = true;
            break;
          }
        }
        if (!local) return null;
        OntologyRecordRef ref = original == null ? null : recordReference(original.path("ownerEntityRef"));
        return ref != null && "entities".equals(ref.category()) && validPriorRecords.contains(ref) ? ref : null;
      }
      return null;
    }

    private boolean endpointValid(String key, JsonNode scene, JsonNode projection, String field,
        JsonNode catalog, JsonNode mappedCatalog) {
      return endpointValid(key, scene, projection, field, catalog, mappedCatalog, false);
    }

    private boolean endpointValid(String key, JsonNode scene, JsonNode projection, String field,
        JsonNode catalog, JsonNode mappedCatalog, boolean corroborating) {
      if (key.isBlank() || !member(scene.path(field), key)) return false;
      JsonNode value = catalog.path(key);
      OntologyRecordRef ref = recordReference(value);
      String taskField = ("candidateDefinitions".equals(field) ? "candidateTask"
          : "currentDefinitions".equals(field) ? "currentTask"
          : "leftDefinitions".equals(field) ? "leftTask" : "rightTask");
      if (ref == null || !"entities".equals(ref.category())
          || !scene.path(taskField).asText().equals(ref.taskRef())
          || !value.equals(mappedCatalog.path(key)) || !value.equals(projection.path(field).path(key))
          || !(validPriorRecords.contains(ref) || (corroborating && OntologyUseResponse.referenceV3Eligible(sourceMap, ref)))) return false;
      JsonNode original = priorRecords.get(ref);
      String kind = original == null ? "" : original.path("modelingKind").asText();
      return "BUSINESS_ENTITY".equals(kind) || "SUBTYPE".equals(kind);
    }

    private boolean sceneIdentityValid(boolean source, JsonNode scene, JsonNode projection, boolean corroborating) {
      List<String> fields = source
          ? List.of("selectedSource", "selectionKey", "candidateKey", "candidateUse", "candidateTask", "currentUse", "currentTask")
          : List.of("leftUse", "rightUse", "leftTask", "rightTask");
      for (String field : fields) {
        if (scene.path(field).isMissingNode() || !scene.path(field).equals(projection.path(field))) return false;
      }
      if (!source) return true;
      JsonNode recipe = packet.task().recipe();
      JsonNode candidate = objectMember(recipe.path("candidates"), "candidateKey", scene.path("candidateKey").asText());
      if (candidate == null || !candidate.equals(scene.path("candidate"))
          || !candidate.path("candidateUseRef").asText().equals(scene.path("candidateUse").asText())
          || !recipe.path("selectionKey").asText().equals(scene.path("selectionKey").asText())
          || !member(recipe.path("currentOwnerUseRefs"), scene.path("currentUse").asText())) return false;
      OntologyRecordRef observation = recordReference(scene.path("selectedSource"));
      return observation != null && "sourceObservations".equals(observation.category())
          && scene.path("currentTask").asText().equals(observation.taskRef())
          && observation.path().equals(append("/sourceObservations", scene.path("selectionKey").asText()))
          && (validPriorRecords.contains(observation) || (corroborating
              && OntologyUseResponse.referenceV3Eligible(sourceMap, observation)));
    }

    private static boolean member(JsonNode array, String key) {
      if (!array.isArray()) return false;
      for (JsonNode item : array) if (item.isTextual() && key.equals(item.asText())) return true;
      return false;
    }

    private void indexCurrentRecords() {
      for (OntologyRecordRef record :
          OntologyUsePrerequisites.completeRecordDirectory(response)) {
        JsonNode value = root.at(record.path());
        if (value instanceof ObjectNode object) {
          records.put(record, object);
          recordsByPath.put(record.path(), record);
        }
      }
    }

    private void validateRequiredEvidence(OntologyRecordRef record, JsonNode value, String path) {
      if (isDifferentFormalRecord(record, path)) return;
      if (value instanceof ObjectNode object) {
        if ("SUPPORTED".equals(object.path("state").asText())
            && object.path("evidence").isArray()
            && object.path("evidence").isEmpty()) {
          invalidate(
              record,
              "evidence",
              "ONTOLOGY_SUPPORTED_EVIDENCE_REQUIRED",
              append(path, "evidence"),
              List.of(),
              "at least one evidence item for a SUPPORTED formal assertion",
              "no evidence declared");
        }
        if (isCondition(object) && object.path("evidence").isEmpty()) {
          invalidate(
              record,
              "evidence",
              "ONTOLOGY_CONDITION_EVIDENCE_REQUIRED",
              append(path, "evidence"),
              List.of(),
              "at least one evidence item for a formal condition",
              "no evidence declared");
        }
        var fields = object.fields();
        while (fields.hasNext()) {
          Map.Entry<String, JsonNode> field = fields.next();
          validateRequiredEvidence(record, field.getValue(), append(path, field.getKey()));
        }
      } else if (value instanceof ArrayNode values) {
        for (int index = 0; index < values.size(); index++) {
          validateRequiredEvidence(record, values.get(index), append(path, Integer.toString(index)));
        }
      }
    }

    private void indexPriorRecords() {
      for (JsonNode snapshot : input.path("taskPrerequisites")) {
        if (!(snapshot instanceof ObjectNode value)) continue;
        String taskRef = value.path("taskRef").asText();
        OntologyUseKind kind;
        try {
          kind = OntologyUseKind.valueOf(value.path("kind").asText());
        } catch (IllegalArgumentException ignored) {
          continue;
        }
        if (!(value.path("response") instanceof ObjectNode priorResponse)) continue;
        for (OntologyRecordRef record :
            OntologyUsePrerequisites.completeRecordDirectory(taskRef, kind, priorResponse,
                value.path("schemaVersion").asText())) {
          JsonNode recordValue = priorResponse.at(record.path());
          if (recordValue instanceof ObjectNode object) priorRecords.put(record, object);
        }
        for (JsonNode reference : value.path("validReferences")) {
          OntologyRecordRef record = recordReference(reference);
          if (record != null && priorRecords.containsKey(record)) validPriorRecords.add(record);
        }
      }
    }

    private void validateEvidence(OntologyRecordRef owner, JsonNode value, String path) {
      if (value instanceof ObjectNode object) {
        var fields = object.fields();
        while (fields.hasNext()) {
          Map.Entry<String, JsonNode> field = fields.next();
          String childPath = append(path, field.getKey());
          if (isDifferentFormalRecord(owner, childPath)) continue;
          if ("evidence".equals(field.getKey()) || "sourceEvidence".equals(field.getKey())) {
            if (field.getValue() instanceof ArrayNode values) {
              for (int index = 0; index < values.size(); index++) {
                if (!evidenceMatches(values.get(index))) {
                  invalidate(
                      owner,
                      "evidence",
                      "ONTOLOGY_QUOTE_MISMATCH",
                      append(childPath, Integer.toString(index)),
                      List.of(),
                      "one continuous quote in the declared frozen source body",
                      OntologyRequestFactory.READING_DRIVEN_LITERAL_EVIDENCE_VALIDATION.equals(validationPolicy)
                          ? "quote, source ownership, or retained projection segment did not match"
                          : "quote, context, source ownership, or retained projection segment did not match");
                }
              }
            }
          } else {
            validateEvidence(owner, field.getValue(), childPath);
          }
        }
      } else if (value instanceof ArrayNode values) {
        for (int index = 0; index < values.size(); index++) {
          String childPath = append(path, Integer.toString(index));
          if (!isDifferentFormalRecord(owner, childPath)) {
            validateEvidence(owner, values.get(index), childPath);
          }
        }
      }
    }

    private boolean evidenceMatches(JsonNode evidence) {
      if (usesSourceUnitReferences()) {
        if (!evidence.isObject() || evidence.size() != 1 || !evidence.path("unitKey").isTextual()) return false;
        String key = evidence.path("unitKey").textValue();
        JsonNode issued = sourceMap.path("issuedEvidenceUnits").path(key);
        if (!issued.isObject() || !OntologyUseResponse.referenceV3UnitIsRegistered(
            sourceMap, key, response.taskRef())) return false;
        for (JsonNode unit : OntologyUseRequestAssembler.referenceEvidenceMenu(input))
          if (key.equals(unit.path("unitKey").asText())
              && JSON.encodeCanonical(unit).equals(JSON.encodeCanonical(
                  OntologyUseRequestAssembler.referenceEvidenceMenuRow(issued)))) return true;
        return false;
      }
      if (OntologyRequestFactory.READING_DRIVEN_LITERAL_EVIDENCE_VALIDATION.equals(validationPolicy))
        return matchesFrozenUseLiteralQuote(
            input.path("bodyStore"),
            input.path("sourceUnits"),
            packet.task().recipe().path("sourceSet").path("sourceUnits"),
            sourceMap,
            evidence);
      return matchesFrozenUseEvidence(
          input.path("bodyStore"),
          input.path("sourceUnits"),
          packet.task().recipe().path("sourceSet").path("sourceUnits"),
          sourceMap,
          evidence);
    }

    private void validateRecordReferences(
        OntologyRecordRef owner, JsonNode value, String path, boolean correctionTarget) {
      if (!(value instanceof ObjectNode object)) {
        if (value instanceof ArrayNode values) {
          for (int index = 0; index < values.size(); index++) {
            validateRecordReferences(owner, values.get(index), append(path, Integer.toString(index)), correctionTarget);
          }
        }
        return;
      }
      if (looksLikeRecordReference(object)) {
        validateRecordReference(owner, recordReference(object), path, correctionTarget);
        return;
      }
      if ("RESOLVED".equals(object.path("state").asText())
          && object.path("ref") instanceof ObjectNode reference
          && looksLikeRecordReference(reference)) {
        validateRecordReference(owner, recordReference(reference), append(path, "ref"), correctionTarget);
        return;
      }
      var fields = object.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        String childPath = append(path, field.getKey());
        if (isDifferentFormalRecord(owner, childPath)) continue;
        validateRecordReferences(
            owner,
            field.getValue(),
            childPath,
            correctionTarget || "targetPriorRef".equals(field.getKey()));
      }
    }

    private void validateRecordReference(
        OntologyRecordRef owner, OntologyRecordRef target, String fieldPath, boolean correctionTarget) {
      boolean actualCurrent = target != null && records.containsKey(target);
      boolean actualPrior = target != null && priorRecords.containsKey(target);
      boolean allowed =
          correctionTarget ? actualPrior : actualCurrent || (actualPrior && validPriorRecords.contains(target));
      if (allowed && usesScopedRelationBindings() && actualCurrent
          && "measures".equals(target.category())
          && !Objects.equals(businessBindingKey(owner.path()), businessBindingKey(target.path()))) {
        allowed = false;
      }
      if (!allowed) {
        invalidate(
            owner,
            "references",
            "ONTOLOGY_RECORD_REFERENCE_INVALID",
            fieldPath,
            List.of(),
            correctionTarget
                ? "an actual original prerequisite record"
                : "an actual current record or VALID_FOR_REVIEW prerequisite record",
            target == null ? "malformed record reference" : target.path());
      }
    }

    private void validateWriteBinding(OntologyRecordRef record, ObjectNode value) {
      if (!"reference".equals(record.category())) return;
      JsonNode slot = value.path("writeBindingKey");
      if (!"RESOLVED".equals(slot.path("state").asText()) || !slot.path("ref").isTextual()) return;
      String visibleKey = slot.path("ref").asText();
      JsonNode visible = objectMember(input.path("writeBindings"), "bindingKey", visibleKey);
      String privateKey = sourceMap.path("useFirstBindingKeyMap").path(visibleKey).asText();
      JsonNode privateBinding = objectMember(sourceMap.path("writeBindings"), "bindingKey", privateKey);
      boolean exact =
          visible != null
              && !privateKey.isBlank()
              && privateBinding != null
              && "INSERT".equals(privateBinding.path("operation").asText())
              && nonBlank(privateBinding, "table")
              && nonBlank(privateBinding, "column")
              && nonBlank(privateBinding, "propertyPath")
              && nonBlank(privateBinding, "methodKey")
              && statementEvidenceMatches(privateBinding, "columnEvidence")
              && statementEvidenceMatches(privateBinding, "valueEvidence");
      if (!exact) {
        invalidate(
            record,
            "machine",
            "ONTOLOGY_WRITE_BINDING_INVALID",
            append(record.path(), "writeBindingKey"),
            List.of(),
            "one registered INSERT table/column/property binding with statement-owned evidence",
            visibleKey);
      }
    }

    private void validateUnresolvedCall(OntologyRecordRef record, ObjectNode value) {
      if (!"calls".equals(record.category())) return;
      boolean unresolved =
          "UNRESOLVED".equals(value.path("state").asText())
              || "UNRESOLVED".equals(value.path("callKind").asText());
      if (!unresolved || hasNonBlankText(value.path("gaps"))) return;
      invalidate(
          record,
          "computation",
          "ONTOLOGY_UNRESOLVED_CALL_GAP_REQUIRED",
          append(record.path(), "gaps"),
          List.of(),
          "at least one declared gap for an unresolved call",
          "no gap declared");
    }

    private boolean statementEvidenceMatches(JsonNode binding, String field) {
      String statementRef = binding.path("statementRef").asText();
      JsonNode evidence = binding.path(field);
      return !statementRef.isBlank()
          && statementRef.equals(evidence.path("sourceRef").asText())
          && evidenceMatches(evidence);
    }

    private void registerOperationalDependencies(OntologyRecordRef record, ObjectNode value) {
      switch (record.category()) {
        case "calls" -> addResolvedDependency(record, value.path("queryRef"));
        case "transforms" -> {
          for (JsonNode reference : value.path("overwrittenBy")) addRecordDependency(record, recordReference(reference));
        }
        case "branches" -> {
          for (JsonNode ordering : value.path("ordering")) addRecordDependency(record, recordReference(ordering.path("other")));
        }
        case "algorithmCoverage" -> {
          for (JsonNode reference : value.path("branchRefs")) addRecordDependency(record, recordReference(reference));
        }
        case "measures" -> registerFormulaDependencies(record, value.path("expression"));
        case "valueStages" -> {
          registerFormulaDependencies(record, value.path("assignment"));
          for (JsonNode reference : value.path("overwrittenBy")) {
            addRecordDependency(record, recordReference(reference));
          }
        }
        case "valueSummaries" -> {
          for (JsonNode reference : value.path("stageRefs")) {
            addRecordDependency(record, recordReference(reference));
          }
        }
        case "quantityComparisons" -> {
          addResolvedDependency(record, value.path("baselineRole"));
          addResolvedDependency(record, value.path("cumulativeRole"));
        }
        default -> {
          // Only formal fields above participate in dependency propagation.
        }
      }
    }

    private void registerFormulaDependencies(OntologyRecordRef record, JsonNode formula) {
      for (JsonNode operand : formula.path("operands")) {
        if ("MEASURE".equals(operand.path("kind").asText())) {
          addRecordDependency(record, recordReference(operand.path("ref")));
        }
      }
    }

    private void registerTypedFormulaDependencies(OntologyRecordRef record, JsonNode formula) {
      for (JsonNode operand : formula.path("operands")) {
        String expectedCategory = switch (operand.path("kind").asText()) {
          case "MEASURE" -> "measures";
          case "QUERY" -> "queryResults";
          case "CALL" -> "calls";
          case "TRANSFORM" -> "transforms";
          default -> null;
        };
        if (expectedCategory == null) continue;
        OntologyRecordRef target = recordReference(operand.path("ref"));
        if (target != null && expectedCategory.equals(target.category())) {
          addRecordDependency(record, target);
        }
      }
    }

    private void validateBusinessBinding() {
      if (usesScopedRelationBindings()) {
        validateScopedRelationBindings();
      } else {
        validateRootQuantityComparisons();
      }
      for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
        OntologyRecordRef record = entry.getKey();
        ObjectNode value = entry.getValue();
        switch (record.category()) {
          case "measures" -> validateBusinessMeasure(record, value);
          case "valueStages" -> validateValueStage(record, value);
          case "valueSummaries" -> validateValueSummary(record, value);
          case "quantityComparisons" -> validateQuantityComparison(record, value);
          case "stateEffects" -> validateStateEffect(record, value);
          default -> {
            // Business binding has no other finite record checks.
          }
        }
      }
    }

    private void validateScopedRelationBindings() {
      JsonNode available = input.path("availableBindings");
      JsonNode mapped = sourceMap.path("availableBindings");
      boolean source = "SOURCE_SELECTION".equals(input.path("contextKey").path("kindVariant").asText());
      boolean general = "GENERAL_LINK".equals(input.path("contextKey").path("kindVariant").asText());
      String firstSlot = source ? "SOURCE" : "LEFT";
      String secondSlot = source ? "CURRENT" : "RIGHT";
      var entries = root.path("bindingResults").fields();
      while (entries.hasNext()) {
        Map.Entry<String, JsonNode> entry = entries.next();
        String key = entry.getKey();
        String base = append("/bindingResults", key);
        JsonNode binding = available.path(key);
        JsonNode owners = binding.path("owners");
        OntologyRecordRef relation = recordReference(binding.path("relationRef"));
        OntologyRecordRef first = recordReference(owners.path(firstSlot));
        OntologyRecordRef second = recordReference(owners.path(secondSlot));
        ObjectNode relationBody = relation == null ? null : priorRecords.get(relation);
        boolean corroborated = bindingCorroboration(relation, owners);
        String scene = input.path("contextKey").path(source ? "comparisonKey" : "pairKey").asText();
        String relationPrefix = append(append(source ? "/comparisons" : "/linkResults", scene), "bindings") + "/";
        boolean valid = (source || general) && binding.isObject() && binding.size() == 2
            && owners.isObject() && owners.size() == 2 && owners.has(firstSlot) && owners.has(secondSlot)
            && binding.equals(mapped.path(key)) && entry.getValue().path("bindingRef").equals(binding.path("relationRef"))
            && relation != null && "relations".equals(relation.category())
            && input.path("contextKey").path("referenceTask").asText().equals(relation.taskRef())
            && relation.path().startsWith(relationPrefix)
            && relation.path().substring(relationPrefix.length()).matches("(?:0|[1-9][0-9]*)/relation")
            && validPriorRecords.contains(relation) && catalogContains(input.path("validReferenceCatalog"), relation)
            && concreteBindingOwner(first, corroborated) && concreteBindingOwner(second, corroborated)
            && relationBody != null && relationOwnersMatch(relation, relationBody, first, second);
        if (!valid) {
          issue("references", "ONTOLOGY_BUSINESS_BINDING_V2_INVALID", base,
              "the exact available relation and concrete owners in the private projection and valid prerequisites",
              "binding identity or ownership is unavailable or inconsistent");
        }
        for (OntologyRecordRef record : records.keySet()) {
          if (!key.equals(businessBindingKey(record.path()))) continue;
          addRecordDependency(record, relation);
          addRecordDependency(record, first);
          addRecordDependency(record, second);
          if (!valid) {
            invalidate(record, "dependencies", "ONTOLOGY_BUSINESS_BINDING_V2_INVALID", record.path(),
                List.of(), "valid relation and owners for this binding", "binding identity or ownership is inconsistent");
          }
        }
        orderedBindingComparisons.put(key, validateQuantityComparisons(entry.getValue(), base));
      }
    }

    private boolean bindingCorroboration(OntologyRecordRef relation, JsonNode owners) {
      if (relation == null || !owners.isObject()) return false;
      JsonNode row = sourceMap.path("useFirstBindingCorroborations").path(relation.path());
      JsonNode origin = sourceMap.path("useFirstReferenceOrigins").path(relation.taskRef());
      boolean source = "SOURCE_SELECTION".equals(input.path("contextKey").path("kindVariant").asText());
      String scene = input.path("contextKey").path(source ? "comparisonKey" : "pairKey").asText();
      OntologyRecordRef first = recordReference(owners.path(source ? "SOURCE" : "LEFT"));
      OntologyRecordRef second = recordReference(owners.path(source ? "CURRENT" : "RIGHT"));
      if (!"ontology-reference-binding-corroboration-v1".equals(row.path("schemaVersion").asText())
          || !scene.equals(row.path("sceneKey").asText()) || !relation.toJson().equals(row.path("relationRef"))
          || !owners.equals(row.path("owners"))
          || !origin.path("responseFingerprint").asText().matches("[0-9a-f]{64}")
          || !origin.path("sourceMapSha256").asText().matches("[0-9a-f]{64}")
          || !origin.path("responseFingerprint").equals(row.path("referenceResponseFingerprint"))
          || !origin.path("sourceMapSha256").equals(row.path("referenceSourceMapSha256"))
          || !"CONFIRMED".equals(row.path("firstCheck").path("state").asText())
          || !"CONFIRMED".equals(row.path("secondCheck").path("state").asText())
          || !proofUnitEvidence(row, row.path("firstCheck").path("evidence"), null)
          || !proofUnitEvidence(row, row.path("secondCheck").path("evidence"), null)
          || !proofPrior(row, first) || !proofPrior(row, second)) return false;
      if (!source) return true;
      OntologyRecordRef observation = recordReference(input.path("contextKey").path("selectedSource"));
      return observation != null && observation.toJson().equals(row.path("selectedSource"))
          && proofPrior(row, observation) && "YES".equals(row.path("sourceMatch").path("matchesSelectedSource").asText())
          && proofUnitEvidence(row, row.path("sourceMatch").path("evidence"), input.path("contextKey").path("selectionKey").asText());
    }

    private boolean proofPrior(JsonNode proof, OntologyRecordRef ref) {
      if (ref == null) return false;
      for (JsonNode item : proof.path("priorProofs")) {
        if (!item.path("ref").equals(ref.toJson())) continue;
        for (JsonNode snapshot : input.path("taskPrerequisites")) {
          if (!ref.taskRef().equals(snapshot.path("taskRef").asText())) continue;
          String responseSha = OntologyUseJobOutcome.sha(new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
              .encodeCanonical(snapshot.path("response")).copyToByteArray());
          String diagnosticSha = OntologyUseJobOutcome.sha(new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
              .encodeCanonical(snapshot.path("diagnostics")).copyToByteArray());
          return responseSha.equals(item.path("responseFingerprint").asText())
              && diagnosticSha.equals(item.path("diagnosticsSha256").asText())
              && item.path("priorValid").isBoolean() && item.path("priorValid").booleanValue() == validPriorRecords.contains(ref);
        }
      }
      return false;
    }

    private boolean proofUnitEvidence(JsonNode proof, JsonNode evidence, String selectionKey) {
      if (!evidence.isArray() || evidence.isEmpty()) return false;
      boolean selected = selectionKey == null;
      for (JsonNode item : evidence) {
        String key = item.path("unitKey").asText();
        JsonNode unit = proof.path("units").path(key);
        if (!item.isObject() || item.size() != 1 || key.isBlank() || !key.equals(unit.path("unitKey").asText())) return false;
        if (selectionKey != null) for (JsonNode ref : unit.path("selectionRefs"))
          if (selectionKey.equals(ref.asText())) selected = true;
      }
      return selected;
    }

    private boolean concreteBindingOwner(OntologyRecordRef owner, boolean corroborated) {
      if (owner == null || !"entities".equals(owner.category())
          || (!corroborated && (!validPriorRecords.contains(owner)
          || !catalogContains(input.path("validReferenceCatalog"), owner)))) return false;
      boolean inCatalog = false;
      var catalog = input.path("entityCatalog").fields();
      while (catalog.hasNext()) {
        Map.Entry<String, JsonNode> entry = catalog.next();
        if (owner.equals(recordReference(entry.getValue()))
            && entry.getValue().equals(sourceMap.path("useFirstEntityCatalog").path(entry.getKey()))) {
          inCatalog = true;
          break;
        }
      }
      ObjectNode original = priorRecords.get(owner);
      String kind = original == null ? "" : original.path("modelingKind").asText();
      return inCatalog && ("BUSINESS_ENTITY".equals(kind) || "SUBTYPE".equals(kind));
    }

    private static boolean catalogContains(JsonNode catalog, OntologyRecordRef ref) {
      for (JsonNode value : catalog) if (ref.equals(recordReference(value))) return true;
      return false;
    }

    private boolean relationOwnersMatch(
        OntologyRecordRef relationRef, JsonNode relation, OntologyRecordRef first, OntologyRecordRef second) {
      OntologyRecordRef from = recordReference(relation.path("fromEntityRef"));
      OntologyRecordRef to = recordReference(relation.path("toEntityRef"));
      if (from == null || to == null) {
        JsonNode resolution = sourceMap.path("useFirstReferenceResolutions").path(relationRef.taskRef());
        JsonNode origin = sourceMap.path("useFirstReferenceOrigins").path(relationRef.taskRef());
        if (!"ontology-reference-resolution-v1".equals(resolution.path("schemaVersion").asText())
            || !relationRef.taskRef().equals(resolution.path("taskRef").asText())
            || !origin.path("responseFingerprint").equals(resolution.path("responseFingerprint"))
            || !origin.path("sourceMapSha256").equals(resolution.path("sourceMapSha256"))) return false;
        JsonNode resolved = resolution.path("relations").path(relationRef.path());
        from = recordReference(resolved.path("fromEntityRef"));
        to = recordReference(resolved.path("toEntityRef"));
      }
      return from != null && to != null
          && ((from.equals(first) && to.equals(second)) || (from.equals(second) && to.equals(first)));
    }

    private boolean validateQuantityComparisons(JsonNode container, String base) {
      List<OntologyRecordRef> expected = new ArrayList<>();
      for (String family : businessFamilies()) {
        JsonNode comparisons = container.path("quantityFamilies").path(family).path("comparisons");
        for (int index = 0; index < comparisons.size(); index++) {
          expected.add(new OntologyRecordRef(response.taskRef(), "quantityComparisons",
              append(append(append(base, "quantityFamilies"), family), "comparisons") + "/" + index));
        }
      }
      List<OntologyRecordRef> actual = new ArrayList<>();
      for (JsonNode value : container.path("comparisons")) {
        OntologyRecordRef ref = recordReference(value);
        if (ref != null) actual.add(ref);
      }
      boolean ordered = expected.equals(actual);
      if (!ordered) issue("business-binding", "ONTOLOGY_QUANTITY_COMPARISON_ORDER_INVALID",
          append(base, "comparisons"), "the ordered, exact five-family quantity-comparison addresses",
          "missing, duplicate, cross-family, or out-of-order comparison reference");
      return ordered;
    }

    private void validateRootQuantityComparisons() {
      List<OntologyRecordRef> expected = new ArrayList<>();
      for (String family : businessFamilies()) {
        JsonNode comparisons = root.path("quantityFamilies").path(family).path("comparisons");
        for (int index = 0; index < comparisons.size(); index++) {
          expected.add(
              new OntologyRecordRef(
                  response.taskRef(),
                  "quantityComparisons",
                  "/quantityFamilies/" + family + "/comparisons/" + index));
        }
      }
      List<OntologyRecordRef> actual = new ArrayList<>();
      for (JsonNode value : root.path("comparisons")) {
        OntologyRecordRef reference = recordReference(value);
        if (reference != null) actual.add(reference);
      }
      orderedRootComparisons = expected.equals(actual);
      if (!orderedRootComparisons) {
        issue(
            "business-binding",
            "ONTOLOGY_QUANTITY_COMPARISON_ORDER_INVALID",
            "/comparisons",
            "the ordered, exact five-family quantity-comparison addresses",
            "missing, duplicate, cross-family, or out-of-order comparison reference");
      }
    }

    private void validateBusinessMeasure(OntologyRecordRef record, ObjectNode measure) {
      String family = businessFamily(record.path());
      if (!knownValue(measure.path("family"), family)) {
        invalidate(
            record,
            "business-binding",
            "ONTOLOGY_QUANTITY_FAMILY_INVALID",
            append(record.path(), "family"),
            List.of(),
            "KNOWN family " + family,
            measure.path("family").toString());
      }
      if (usesScopedRelationBindings()
          && bindingOwnerRef(businessBindingKey(record.path()), measure.path("ownerSlot").asText()) == null) {
        invalidate(record, "business-binding", "ONTOLOGY_QUANTITY_OWNER_INVALID",
            append(record.path(), "ownerSlot"), List.of(), "an owner slot of this binding",
            measure.path("ownerSlot").asText());
      }
      validateFormula(
          record,
          measure.path("expression"),
          append(record.path(), "expression"),
          "business-binding");
      String callState = measure.path("callState").asText();
      if (callState.startsWith("CONFIRMED") && !hasConfirmedCallPair(measure, callState)) {
        invalidate(
            record,
            "business-binding",
            "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED",
            append(record.path(), "callState"),
            List.of(),
            "a matching prior CONFIRMED program CallPair with query, call, and ordered arguments",
            "no matching confirmed CallPair");
      }
    }

    private void validateValueStage(OntologyRecordRef record, ObjectNode stage) {
      String layer = response.kind() == OntologyUseKind.LOCAL ? "local" : "business-binding";
      if (!stage.path("binding").path("context").equals(stage.path("executionContext"))) {
        invalidate(
            record,
            layer,
            "ONTOLOGY_VALUE_STAGE_CONTEXT_INVALID",
            append(record.path(), "executionContext"),
            List.of(),
            "the actual binding execution context",
            stage.path("executionContext").toString());
      }
      JsonNode assignment = stage.path("assignment");
      String assignmentPath = append(record.path(), "assignment");
      validateFormula(record, assignment, assignmentPath, layer);
      String measurePath = record.path().substring(0, record.path().lastIndexOf("/valueStages/"));
      int ordinal = valueStageOrdinal(record.path(), measurePath);
      for (JsonNode reference : stage.path("overwrittenBy")) {
        OntologyRecordRef target = recordReference(reference);
        ObjectNode later = target == null ? null : records.get(target);
        int targetOrdinal = target == null ? -1 : valueStageOrdinal(target.path(), measurePath);
        boolean laterStage =
            target != null
                && "valueStages".equals(target.category())
                && record.taskRef().equals(target.taskRef())
                && later != null
                && ordinal >= 0
                && targetOrdinal > ordinal;
        boolean sameBinding = later != null && stage.path("binding").equals(later.path("binding"));
        boolean sameContext =
            later != null
                && stage.path("executionContext").equals(later.path("executionContext"));
        if (!laterStage || !sameBinding || !sameContext) {
          invalidate(
              record,
              layer,
              "ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID",
              append(record.path(), "overwrittenBy"),
              List.of(),
              "a later stage of the same measure with the same binding and execution context",
              target == null ? "invalid stage reference" : target.path());
        }
      }
    }

    private void validateValueSummary(OntologyRecordRef record, ObjectNode summary) {
      String layer = response.kind() == OntologyUseKind.LOCAL ? "local" : "business-binding";
      String measurePath = record.path().substring(0, record.path().lastIndexOf("/valueSummary"));
      Set<OntologyRecordRef> stages = new LinkedHashSet<>();
      for (JsonNode reference : summary.path("stageRefs")) {
        OntologyRecordRef stage = recordReference(reference);
        if (stage == null
            || !"valueStages".equals(stage.category())
            || !record.taskRef().equals(stage.taskRef())
            || valueStageOrdinal(stage.path(), measurePath) < 0
            || !records.containsKey(stage)) {
          invalidate(
              record,
              layer,
              "ONTOLOGY_VALUE_SUMMARY_STAGE_INVALID",
              append(record.path(), "stageRefs"),
              List.of(),
              "actual value stages of this measure only",
              stage == null ? "invalid stage reference" : stage.path());
          continue;
        }
        stages.add(stage);
      }
      if (!"COMPLETE".equals(summary.path("state").asText())) return;
      if (stages.isEmpty()) {
        invalidate(
            record,
            layer,
            "ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID",
            append(record.path(), "state"),
            List.of(),
            "complete summaries retain their necessary actual stages",
            "no stage references");
        return;
      }
      for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
        OntologyRecordRef stage = entry.getKey();
        if (!"valueStages".equals(stage.category())
            || !record.taskRef().equals(stage.taskRef())
            || valueStageOrdinal(stage.path(), measurePath) < 0) continue;
        String stageKind = entry.getValue().path("stage").asText();
        if (("DEFAULT".equals(stageKind) || "OVERRIDE".equals(stageKind)) && !stages.contains(stage)) {
          invalidate(
              record,
              layer,
              "ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID",
              append(record.path(), "stageRefs"),
              List.of(),
              "complete summaries retain actual DEFAULT and OVERRIDE stages",
              "necessary stage omitted: " + stage.path());
        }
      }
    }

    private static int valueStageOrdinal(String path, String measurePath) {
      String prefix = measurePath + "/valueStages/";
      if (!path.startsWith(prefix)) return -1;
      String token = path.substring(prefix.length());
      if (token.isEmpty()) return -1;
      for (int index = 0; index < token.length(); index++) {
        if (token.charAt(index) < '0' || token.charAt(index) > '9') return -1;
      }
      try {
        return Integer.parseInt(token);
      } catch (NumberFormatException ignored) {
        return -1;
      }
    }

    private void validateQuantityComparison(OntologyRecordRef record, ObjectNode comparison) {
      String family = businessFamily(record.path());
      OntologyRecordRef baseline = resolvedCurrentMeasure(comparison.path("baselineRole"));
      OntologyRecordRef cumulative = resolvedCurrentMeasure(comparison.path("cumulativeRole"));
      if (!validComparisonMeasure(record, baseline, family, "baseline")
          || !validComparisonMeasure(record, cumulative, family, "cumulativeHandled")) return;
      ObjectNode baselineMeasure = records.get(baseline);
      ObjectNode cumulativeMeasure = records.get(cumulative);
      if (knownQuantityKindsDiffer(baselineMeasure, cumulativeMeasure)) {
        invalidate(
            record,
            "business-binding",
            "ONTOLOGY_QUANTITY_KIND_INCOMPATIBLE",
            record.path(),
            List.of(),
            "matching known quantityKind values",
            baselineMeasure.path("quantityKind").asText()
                + " versus "
                + cumulativeMeasure.path("quantityKind").asText());
        return;
      }
      if (!compatibleForProgramCandidate(comparison.path("compatibility"))) return;
      eligibleQuantityComparisons.add(record);
      validateExistingFormula(record, comparison, "difference", "SUBTRACT", baseline, cumulative);
      validateExistingFormula(record, comparison, "ratio", "DIVIDE", cumulative, baseline);
    }

    private boolean validComparisonMeasure(
        OntologyRecordRef comparison, OntologyRecordRef measure, String family, String role) {
      ObjectNode value = measure == null ? null : records.get(measure);
      boolean valid =
          value != null
              && measure.path().startsWith(businessBase(comparison.path()) + "/quantityFamilies/" + family + "/measures/")
              && knownValue(value.path("family"), family)
              && knownValue(value.path("role"), role);
      if (!valid) {
        invalidate(
            comparison,
            "business-binding",
            "ONTOLOGY_QUANTITY_ROLE_INVALID",
            comparison.path(),
            List.of(),
            "a same-family measure with KNOWN role " + role,
            measure == null ? "unresolved measure" : measure.path());
      }
      return valid;
    }

    private boolean compatibleForProgramCandidate(JsonNode compatibility) {
      String state = compatibility.path("state").asText();
      boolean conditions = hasConditions(compatibility.path("conditions"));
      if ("INCOMPATIBLE".equals(state)) return false;
      if ("CONDITIONAL".equals(state) && !conditions) return false;
      if (!"COMPATIBLE".equals(state) && !"CONDITIONAL".equals(state)) return false;
      for (String aspect : compatibilityAspects()) {
        String aspectState = compatibility.path(aspect).path("state").asText();
        if ("DIFFERENT".equals(aspectState) || "UNKNOWN".equals(aspectState)) return false;
        if ("CONDITIONAL".equals(aspectState) && !conditions) return false;
        if (!"SAME".equals(aspectState) && !"CONDITIONAL".equals(aspectState)) return false;
      }
      return true;
    }

    private void validateExistingFormula(
        OntologyRecordRef comparison,
        ObjectNode value,
        String field,
        String operator,
        OntologyRecordRef first,
        OntologyRecordRef second) {
      JsonNode decision = value.path(field);
      if (!"EXISTING_IMPLEMENTATION".equals(decision.path("state").asText())) return;
      OntologyRecordRef formulaRef = resolvedRecordReference(decision.path("existingFormulaRef"));
      ObjectNode source = formulaRef == null ? null : priorRecords.get(formulaRef);
      JsonNode formula = source == null ? null : source.path("expression");
      if (formula == null || formula.isMissingNode()) formula = source == null ? null : source.path("formula");
      if (!formulaMatches(formula, operator, first, second)
          && !transformFormulaMatchesBindings(formulaRef, formula, operator, first, second)) {
        invalidate(
            comparison,
            "business-binding",
            "ONTOLOGY_EXISTING_FORMULA_INVALID",
            append(comparison.path(), field),
            List.of(),
            "an actual valid " + operator + " formula with the selected ordered measure references",
            formulaRef == null ? "unresolved formula record" : formulaRef.path());
      }
    }

    private boolean transformFormulaMatchesBindings(
        OntologyRecordRef formulaRef,
        JsonNode formula,
        String operator,
        OntologyRecordRef first,
        OntologyRecordRef second) {
      if (formulaRef == null
          || !"transforms".equals(formulaRef.category())
          || formula == null
          || !operator.equals(formula.path("operator").asText())
          || formula.path("operands").size() != 2) return false;
      return bindingOperandMatches(formula.path("operands").path(0), records.get(first))
          && bindingOperandMatches(formula.path("operands").path(1), records.get(second));
    }

    private static boolean bindingOperandMatches(JsonNode operand, ObjectNode measure) {
      JsonNode sourceBinding = measure == null ? null : measure.path("sourceBinding");
      JsonNode actualBinding = sourceBinding == null ? null : sourceBinding.path("value");
      return "BINDING".equals(operand.path("kind").asText())
          && sourceBinding != null
          && "KNOWN".equals(sourceBinding.path("state").asText())
          && actualBinding != null
          && actualBinding.isObject()
          && actualBinding.equals(operand.path("binding"));
    }

    private void validateStateEffect(OntologyRecordRef record, ObjectNode effect) {
      OntologyRecordRef algorithm = resolvedRecordReference(effect.path("algorithmRef"));
      String algorithmMethod = algorithm == null ? "" : methodKey(algorithm.path());
      if (!algorithmMethod.isBlank()) {
        for (JsonNode reference : effect.path("branchRefs")) {
          validateEffectBranch(record, reference, algorithmMethod);
        }
        for (JsonNode outcome : effect.path("outcomes")) {
          for (JsonNode reference : outcome.path("branchRefs")) {
            validateEffectBranch(record, reference, algorithmMethod);
          }
        }
      }
      if ("FULL_ALGORITHM".equals(effect.path("scope").asText())
          && (algorithm == null || !programCoverageVerified(algorithm))) {
        invalidate(
            record,
            "business-binding",
            "ONTOLOGY_FULL_ALGORITHM_NOT_VERIFIED",
            append(record.path(), "scope"),
            List.of(),
            "independently verified program algorithm coverage before full-algorithm review",
            "coverage is not verified");
      }
    }

    private void validateEffectBranch(
        OntologyRecordRef effect, JsonNode reference, String algorithmMethod) {
      OntologyRecordRef branch = recordReference(reference);
      if (branch == null
          || !"branches".equals(branch.category())
          || algorithmMethod.isBlank()
          || !algorithmMethod.equals(methodKey(branch.path()))) {
        invalidate(
            effect,
            "business-binding",
            "ONTOLOGY_STATE_EFFECT_BRANCH_INVALID",
            append(effect.path(), "branchRefs"),
            List.of(),
            "branches from the actual algorithm method",
            branch == null ? "invalid branch reference" : branch.path());
      }
    }

    private void deriveBusinessMetrics() {
      if (usesScopedRelationBindings()) {
        var entries = root.path("bindingResults").fields();
        while (entries.hasNext()) {
          Map.Entry<String, JsonNode> entry = entries.next();
          if (Boolean.TRUE.equals(orderedBindingComparisons.get(entry.getKey()))) {
            deriveBusinessMetrics(entry.getValue(), append("/bindingResults", entry.getKey()));
          }
        }
      } else if (orderedRootComparisons) {
        deriveBusinessMetrics(root, "");
      }
    }

    private void deriveBusinessMetrics(JsonNode container, String base) {
      for (String family : businessFamilies()) {
        JsonNode comparisons = container.path("quantityFamilies").path(family).path("comparisons");
        for (int index = 0; index < comparisons.size(); index++) {
          OntologyRecordRef comparison =
              new OntologyRecordRef(
                  response.taskRef(),
                  "quantityComparisons",
                  base + "/quantityFamilies/" + family + "/comparisons/" + index);
          ObjectNode value = records.get(comparison);
          if (value == null || invalid.contains(comparison) || !eligibleQuantityComparisons.contains(comparison)) {
            continue;
          }
          OntologyRecordRef baseline = resolvedCurrentMeasure(value.path("baselineRole"));
          OntologyRecordRef cumulative = resolvedCurrentMeasure(value.path("cumulativeRole"));
          if (baseline == null || cumulative == null || invalid.contains(baseline) || invalid.contains(cumulative)) {
            continue;
          }
          addProposalMetric(
              comparison,
              family,
              value.path("difference"),
              "SUBTRACT",
              baseline,
              cumulative);
          addProposalMetric(
              comparison,
              family,
              value.path("ratio"),
              "DIVIDE",
              cumulative,
              baseline);
        }
      }
    }

    private void addProposalMetric(
        OntologyRecordRef comparison,
        String family,
        JsonNode decision,
        String operator,
        OntologyRecordRef first,
        OntologyRecordRef second) {
      if (!"ANALYSIS_PROPOSAL".equals(decision.path("state").asText())
          || !"NOT_APPLICABLE".equals(decision.path("existingFormulaRef").path("state").asText())) {
        return;
      }
      String bindingKey = businessBindingKey(comparison.path());
      OntologyRecordRef firstOwner = usesScopedRelationBindings()
          ? bindingOwnerRef(bindingKey, records.get(first).path("ownerSlot").asText())
          : fixedOwnerRef(records.get(first).path("ownerSlot").asText());
      OntologyRecordRef secondOwner = usesScopedRelationBindings()
          ? bindingOwnerRef(bindingKey, records.get(second).path("ownerSlot").asText())
          : fixedOwnerRef(records.get(second).path("ownerSlot").asText());
      if (firstOwner == null || secondOwner == null) return;
      ObjectNode metric = derivedMetrics.addObject();
      if (usesScopedRelationBindings()) {
        metric.set("bindingRef", input.path("availableBindings").path(bindingKey).path("relationRef").deepCopy());
      }
      metric.set("comparisonRef", comparison.toJson());
      metric.put("family", family);
      ArrayNode owners = metric.putArray("ownerRefs");
      owners.add(firstOwner.toJson());
      if (!firstOwner.equals(secondOwner)) owners.add(secondOwner.toJson());
      metric.put("nature", "ANALYSIS_PROPOSAL");
      metric.put("operator", operator);
      ArrayNode measures = metric.putArray("measureRefs");
      measures.add(first.toJson());
      measures.add(second.toJson());
      metric.set("boundaries", decision.path("boundaries").deepCopy());
      metric.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    }

    private OntologyRecordRef bindingOwnerRef(String key, String ownerSlot) {
      if (key == null) return null;
      return recordReference(input.path("availableBindings").path(key).path("owners").path(ownerSlot));
    }

    private OntologyRecordRef fixedOwnerRef(String ownerSlot) {
      OntologyRecordRef first = recordReference(input.path("entityCatalog").path("entity-1"));
      OntologyRecordRef second = recordReference(input.path("entityCatalog").path("entity-2"));
      if (first == null) return null;
      String variant = input.path("contextKey").path("kindVariant").asText();
      if ("SOURCE_SELECTION".equals(variant)) {
        if ("SOURCE".equals(ownerSlot)) return first;
        if ("CURRENT".equals(ownerSlot)) return second == null ? first : second;
        return null;
      }
      if ("GENERAL_LINK".equals(variant)) {
        if ("LEFT".equals(ownerSlot)) return first;
        if ("RIGHT".equals(ownerSlot)) return second == null ? first : second;
      }
      return null;
    }

    private boolean hasConfirmedCallPair(ObjectNode measure, String expectedLevel) {
      OntologyRecordRef call = resolvedRecordReference(measure.path("callRef"));
      OntologyRecordRef query = resolvedRecordReference(measure.path("sourceQueryRef"));
      if (call == null || query == null) return false;
      for (JsonNode snapshot : input.path("taskPrerequisites")) {
        for (JsonNode pair : snapshot.path("diagnostics").path("callPairs")) {
          if (!expectedLevel.equals(pair.path("resolutionLevel").asText())
              || !call.equals(recordReference(pair.path("callRef")))) continue;
          OntologyRecordRef pairedQuery = resolvedRecordReference(pair.path("sourceQueryRef"));
          if (query.equals(pairedQuery) && pair.path("arguments").isArray()) return true;
        }
      }
      return false;
    }

    private boolean programCoverageVerified(OntologyRecordRef algorithm) {
      String method = methodKey(algorithm.path());
      for (JsonNode snapshot : input.path("taskPrerequisites")) {
        if (!algorithm.taskRef().equals(snapshot.path("taskRef").asText())) continue;
        for (JsonNode coverage : snapshot.path("diagnostics").path("algorithmCoverage")) {
          if (method.equals(coverage.path("methodKey").asText())
              && "VERIFIED".equals(coverage.path("coverageVerified").asText())) return true;
        }
      }
      return false;
    }

    private void validateFormula(
        OntologyRecordRef owner, JsonNode formula, String path, String layer) {
      String operator = formula.path("operator").asText();
      int count = formula.path("operands").size();
      boolean valid =
          switch (operator) {
            case "SUBTRACT", "DIVIDE" -> count == 2;
            case "IDENTITY", "ABS", "NEGATE" -> count == 1;
            case "ADD", "MULTIPLY", "SUM", "MIN", "MAX", "COALESCE" -> count >= 1;
            default -> true;
          };
      if (!valid) {
        invalidate(
            owner,
            layer,
            "ONTOLOGY_FORMULA_ARITY_INVALID",
            path,
            List.of(),
            expectedFormulaArity(operator),
            Integer.toString(count));
      }
    }

    private static boolean formulaMatches(
        JsonNode formula,
        String operator,
        OntologyRecordRef first,
        OntologyRecordRef second) {
      if (formula == null
          || !operator.equals(formula.path("operator").asText())
          || formula.path("operands").size() != 2) return false;
      JsonNode firstOperand = formula.path("operands").path(0);
      JsonNode secondOperand = formula.path("operands").path(1);
      return "MEASURE".equals(firstOperand.path("kind").asText())
          && "MEASURE".equals(secondOperand.path("kind").asText())
          && first.equals(recordReference(firstOperand.path("ref")))
          && second.equals(recordReference(secondOperand.path("ref")));
    }

    private static String expectedFormulaArity(String operator) {
      return switch (operator) {
        case "SUBTRACT", "DIVIDE" -> operator + " has exactly two operands";
        case "IDENTITY", "ABS", "NEGATE" -> operator + " has exactly one operand";
        default -> operator + " has at least one operand";
      };
    }

    private static boolean knownValue(JsonNode value, String expected) {
      return "KNOWN".equals(value.path("state").asText()) && expected.equals(value.path("value").asText());
    }

    private static boolean knownQuantityKindsDiffer(ObjectNode first, ObjectNode second) {
      String firstKind = first.path("quantityKind").asText();
      String secondKind = second.path("quantityKind").asText();
      return !"UNKNOWN".equals(firstKind) && !"UNKNOWN".equals(secondKind) && !firstKind.equals(secondKind);
    }

    private static boolean hasConditions(JsonNode conditions) {
      return conditions.isArray() && !conditions.isEmpty();
    }

    private static boolean hasNonBlankText(JsonNode values) {
      if (!values.isArray()) return false;
      for (JsonNode value : values) {
        if (value.isTextual() && !value.asText().isBlank()) return true;
      }
      return false;
    }

    private static String ownerMeasurePath(String path, String childPrefix) {
      int position = path.indexOf(childPrefix);
      return position < 0 ? path : path.substring(0, position);
    }

    private static String businessFamily(String path) {
      List<String> tokens = OntologyRecordRef.pointerTokens(path);
      if (tokens.size() > 1 && "quantityFamilies".equals(tokens.get(0))) return tokens.get(1);
      return tokens.size() > 3 && "bindingResults".equals(tokens.get(0))
              && "quantityFamilies".equals(tokens.get(2)) ? tokens.get(3) : "";
    }

    private static String businessBindingKey(String path) {
      List<String> tokens = OntologyRecordRef.pointerTokens(path);
      return tokens.size() >= 2 && "bindingResults".equals(tokens.get(0)) ? tokens.get(1) : null;
    }

    private static String businessBase(String path) {
      String key = businessBindingKey(path);
      return key == null ? "" : append("/bindingResults", key);
    }

    private OntologyRecordRef resolvedCurrentMeasure(JsonNode slot) {
      OntologyRecordRef reference = resolvedRecordReference(slot);
      return reference != null
              && response.taskRef().equals(reference.taskRef())
              && "measures".equals(reference.category())
              && records.containsKey(reference)
          ? reference
          : null;
    }

    private void issue(String layer, String code, String target, String expected, String actual) {
      issues.add(new OntologyValidationReport.Issue(layer, code, target, List.of(), expected, actual, "ERROR"));
    }

    private static boolean isCondition(ObjectNode value) {
      return value.size() == 3 && value.has("expression") && value.has("meaning") && value.has("evidence");
    }

    private static List<String> businessFamilies() {
      return List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");
    }

    private static List<String> compatibilityAspects() {
      return List.of(
          "objectScope",
          "sourceIdentity",
          "filters",
          "grain",
          "timeScope",
          "unit",
          "quantityKind",
          "valueStage");
    }

    private void addResolvedDependency(OntologyRecordRef owner, JsonNode slot) {
      if ("RESOLVED".equals(slot.path("state").asText())) addRecordDependency(owner, recordReference(slot.path("ref")));
    }

    private void addRecordDependency(OntologyRecordRef owner, OntologyRecordRef target) {
      if (target != null && (records.containsKey(target)
          || (usesScopedRelationBindings() && validPriorRecords.contains(target)))) {
        dependencies.computeIfAbsent(owner, ignored -> new LinkedHashSet<>()).add(target);
      }
    }

    private void propagateOperationalInvalidity() {
      boolean changed;
      do {
        changed = false;
        for (Map.Entry<OntologyRecordRef, Set<OntologyRecordRef>> entry : dependencies.entrySet()) {
          if (invalid.contains(entry.getKey())) continue;
          for (OntologyRecordRef dependency : entry.getValue()) {
            if (!invalid.contains(dependency)) continue;
            invalidate(
                entry.getKey(),
                "dependencies",
                "ONTOLOGY_OPERATIONAL_DEPENDENCY_INVALID",
                entry.getKey().path(),
                List.of(),
                "valid operational dependency",
                dependency.path());
            changed = true;
            break;
          }
        }
      } while (changed);
    }

    private void deriveAlgorithmCoverage() {
      for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
        OntologyRecordRef coverage = entry.getKey();
        if (!"algorithmCoverage".equals(coverage.category())) continue;
        String methodKey = methodKey(coverage.path());
        ObjectNode result = algorithmCoverage.addObject();
        result.put("methodKey", methodKey);
        result.put("declaredCoverage", entry.getValue().path("declaredCoverage").asText());
        JsonNode candidate = input.path("methodCandidates").path(methodKey).path("expectedChildren");
        result.put("coverageBasis", candidate.isArray() ? "PARTIAL_INDEX" : "NO_CHILD_INDEX");
        result.putArray("expectedChildResults");
        ArrayNode validBranches = result.putArray("validBranchRefs");
        ArrayNode invalidBranches = result.putArray("invalidBranchRefs");
        for (OntologyRecordRef branch : branchesFor(methodKey)) {
          (invalid.contains(branch) ? invalidBranches : validBranches).add(branch.toJson());
        }
        result.putArray("missingChildKeys");
        result.put("coverageVerified", "NOT_VERIFIED");
        result
            .putArray("limitations")
            .add("P06 has no complete program child index and cannot verify algorithm coverage.");
      }
    }

    private void deriveCallPairs() {
      for (Map.Entry<OntologyRecordRef, ObjectNode> entry : records.entrySet()) {
        OntologyRecordRef callRef = entry.getKey();
        ObjectNode call = entry.getValue();
        if (!"calls".equals(callRef.category()) || invalid.contains(callRef)) continue;
        if (!"DIRECT_MAPPER".equals(call.path("callKind").asText())) continue;
        OntologyRecordRef query = resolvedRecordReference(call.path("queryRef"));
        String callee = resolvedTextReference(call.path("resolvedCallee"));
        String methodKey = methodKey(callRef.path());
        JsonNode calleeCandidate = input.path("calleeCandidates").path(callee);
        String methodSource = input.path("methodCandidates").path(methodKey).path("sourceRef").asText();
        if (query == null
            || invalid.contains(query)
            || !records.containsKey(query)
            || callee.isBlank()
            || !methodSource.equals(calleeCandidate.path("fromUnitRef").asText())) continue;
        ObjectNode pair = callPairs.addObject();
        pair.set("callRef", callRef.toJson());
        pair.put("callerMethod", methodKey);
        pair.set("physicalCallEvidence", call.path("evidence").deepCopy());
        ArrayNode arguments = pair.putArray("arguments");
        for (OntologyRecordRef argument : argumentsFor(callRef)) {
          if (!invalid.contains(argument)) arguments.add(argument.toJson());
        }
        pair.set("intermediates", call.path("intermediates").deepCopy());
        pair.set("sourceQueryRef", call.path("queryRef").deepCopy());
        pair.set("resolvedCallee", call.path("resolvedCallee").deepCopy());
        pair
            .putObject("statementRef")
            .put("state", "UNRESOLVED")
            .putNull("ref")
            .put("reason", "P06 has no saved exact mapper-statement proof for this call pair");
        pair.putArray("mapperBindingEvidence");
        pair.put("resolutionLevel", "CANDIDATE");
        pair
            .putArray("gaps")
            .add("Candidate navigation does not prove an exact physical call-to-statement binding.");
      }
    }

    private List<OntologyRecordRef> branchesFor(String methodKey) {
      String prefix = "/methodResults/" + escape(methodKey) + "/branches/";
      List<OntologyRecordRef> result = new ArrayList<>();
      for (OntologyRecordRef record : records.keySet()) {
        if ("branches".equals(record.category()) && record.path().startsWith(prefix)) result.add(record);
      }
      return result;
    }

    private List<OntologyRecordRef> argumentsFor(OntologyRecordRef call) {
      String prefix = call.path() + "/arguments/";
      List<OntologyRecordRef> result = new ArrayList<>();
      for (OntologyRecordRef record : records.keySet()) {
        if ("arguments".equals(record.category()) && record.path().startsWith(prefix)) result.add(record);
      }
      return result;
    }

    private void invalidate(
        OntologyRecordRef record,
        String layer,
        String code,
        String targetRef,
        List<String> sourceRefs,
        String expected,
        String actual) {
      boolean firstFailure = invalid.add(record);
      if (!firstFailure && !OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION.equals(validationPolicy)) return;
      if (OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION.equals(validationPolicy)) issueOwners.put(issues.size(), record);
      issues.add(new OntologyValidationReport.Issue(layer, code, targetRef, sourceRefs, expected, actual, "ERROR"));
    }

    private boolean isDifferentFormalRecord(OntologyRecordRef owner, String path) {
      OntologyRecordRef nested = recordsByPath.get(path);
      return nested != null && !nested.equals(owner);
    }

    private static JsonNode objectMember(JsonNode values, String field, String expected) {
      for (JsonNode value : values) {
        if (expected.equals(value.path(field).asText())) return value;
      }
      return null;
    }

    private static boolean nonBlank(JsonNode value, String field) {
      return value.path(field).isTextual() && !value.path(field).asText().isBlank();
    }

    private static OntologyRecordRef resolvedRecordReference(JsonNode slot) {
      return "RESOLVED".equals(slot.path("state").asText()) ? recordReference(slot.path("ref")) : null;
    }

    private static String resolvedTextReference(JsonNode slot) {
      return "RESOLVED".equals(slot.path("state").asText()) && slot.path("ref").isTextual()
          ? slot.path("ref").asText()
          : "";
    }

    private static OntologyRecordRef recordReference(JsonNode value) {
      if (!(value instanceof ObjectNode object) || !looksLikeRecordReference(object)) return null;
      try {
        return new OntologyRecordRef(
            object.path("taskRef").asText(), object.path("category").asText(), object.path("path").asText());
      } catch (IllegalArgumentException ignored) {
        return null;
      }
    }

    private static boolean looksLikeRecordReference(ObjectNode value) {
      return value.has("taskRef") && value.has("category") && value.has("path");
    }

    private static String methodKey(String path) {
      List<String> tokens = OntologyRecordRef.pointerTokens(path);
      return tokens.size() >= 2 && "methodResults".equals(tokens.get(0)) ? tokens.get(1) : "";
    }

    private static String append(String base, String token) {
      return base + "/" + escape(token);
    }

    private static String escape(String value) {
      return value.replace("~", "~0").replace("/", "~1");
    }

  }

  private static final class Check {
    final PreparedOntologyRequest prepared;
    final List<OntologyValidationReport.Issue> issues = new ArrayList<>();
    final PriorReferenceCatalog priorCatalog;
    boolean schemaInvalid;

    Check(PreparedOntologyRequest prepared) {
      this.prepared = prepared;
      PriorReferenceCatalog catalog;
      try {
        catalog =
            PriorReferenceCatalog.fromModelInput(
                JSON.parseStrictJson(prepared.request().untrustedInputJson()));
      } catch (RuntimeException failure) {
        catalog = PriorReferenceCatalog.fromModelInput(null);
      }
      this.priorCatalog = catalog;
    }

    void schema(ObjectNode root) {
      try {
        Schema schema =
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(prepared.schema());
        if (!schema.validate(root).isEmpty()) {
          schemaInvalid = true;
          bad(
              "schema",
              "ONTOLOGY_SCHEMA_INVALID",
              "response",
              List.of(),
              "closed generated schema",
              "schema validation failed");
        }
      } catch (RuntimeException failure) {
        schemaInvalid = true;
        bad(
            "schema",
            "ONTOLOGY_SCHEMA_INVALID",
            "response",
            List.of(),
            "usable generated schema",
            "schema validation failed");
      }
    }

    void validate(ObjectNode root, OntologyReferenceIndex ix, Sources src) {
      if (!priorCatalog.validTransport()) {
        invalid("priorReferenceCatalog", "invalid", "closed request prior-reference catalog");
      }
      for (String category : ix.categories())
        for (String id : ix.ids(category)) {
          if (priorCatalog.isAlias(id)) {
            invalid(
                "reservedAlias", id, "current identifiers must not shadow request prior aliases");
          }
        }
      for (JsonNode fact : a(root, "facts"))
        refCurrent(
            ix,
            "evidenceSelections",
            s(fact, "evidenceSelectionRef"),
            "facts.evidenceSelectionRef");
      evidence(root, ix, src);
      conditions(root, ix);
      candidates(root, ix);
      definitions(root, ix);
      stages(root, ix, src);
      quantities(root, ix);
      reviews(root, ix, src);
      processes(root, ix);
      historical(root, ix);
    }

    void evidence(ObjectNode root, OntologyReferenceIndex ix, Sources src) {
      for (JsonNode item : a(root, "evidenceSelections")) {
        String material = s(item, "materialRef"),
            use = s(item, "useRef"),
            location = s(item, "locationRef");
        boolean missingLocation = item.path("locationRef").isNull();
        if (!prepared.packet().materialRefs().contains(material))
          invalid("evidence.materialRef", material, "registered materialRef");
        if (!prepared.packet().useRefs().contains(use))
          invalid("evidence.useRef", use, "registered useRef");
        if (!missingLocation && !src.locations.containsKey(location))
          invalid("evidence.locationRef", location, "registered locationRef");
        if (missingLocation
            ? !src.materialUseOwned(material, use)
            : !src.compatible(material, use, location))
          invalid("evidence.owner", s(item, "selectionRef"), "actual material/use/location owner");
        String body = src.body(material), quote = s(item, "quote");
        List<String> quoteSources = missingLocation ? List.of() : List.of(location);
        if (body == null || quote.isEmpty()) {
          bad(
              "evidence",
              "ONTOLOGY_QUOTE_MISMATCH",
              s(item, "selectionRef"),
              quoteSources,
              "contiguous provided-body quote",
              quote);
          continue;
        }
        List<Integer> matches = src.matches(body, quote, missingLocation ? null : location);
        if (matches.isEmpty())
          bad(
              "evidence",
              "ONTOLOGY_QUOTE_MISMATCH",
              s(item, "selectionRef"),
              quoteSources,
              "quote inside declared location",
              quote);
        else if (matches.size() > 1
            && !src.contextSelects(body, quote, s(item, "context"), matches))
          bad(
              "evidence",
              "AMBIGUOUS_SOURCE_SELECTION",
              s(item, "selectionRef"),
              quoteSources,
              "unique quote or disambiguating context",
              quote);
      }
    }

    void conditions(ObjectNode root, OntologyReferenceIndex ix) {
      Map<String, JsonNode> all = new LinkedHashMap<>();
      for (JsonNode item : a(root, "conditions")) {
        String id = s(item, "localId");
        all.putIfAbsent(id, item);
        refs(ix, "conditions", a(item, "childConditionRefs"), "condition.childConditionRefs");
        refs(ix, "facts", a(item, "factRefs"), "condition.factRefs");
        packetRefs(a(item, "useRefs"), prepared.packet().useRefs(), "condition.useRefs");
        expr(item.path("expression"), ix, "condition:" + id, 0);
        if ("NOT".equals(s(item, "combinator"))
            && a(item, "childConditionRefs").size() > 0
            && a(item, "childConditionRefs").size() != 1)
          bad(
              "expressions",
              "ONTOLOGY_EXPRESSION_ARITY",
              id,
              List.of(),
              "NOT has one child",
              Integer.toString(a(item, "childConditionRefs").size()));
      }
      Map<String, Integer> marks = new HashMap<>();
      for (String id : all.keySet()) conditionCycle(id, all, marks, new ArrayDeque<>());
    }

    void conditionCycle(
        String id, Map<String, JsonNode> all, Map<String, Integer> marks, ArrayDeque<String> path) {
      int mark = marks.getOrDefault(id, 0);
      if (mark == 1) {
        bad(
            "references",
            "ONTOLOGY_CONDITION_CYCLE",
            id,
            List.copyOf(path),
            "acyclic condition graph",
            id);
        return;
      }
      if (mark == 2 || !all.containsKey(id)) return;
      marks.put(id, 1);
      path.addLast(id);
      for (JsonNode child : a(all.get(id), "childConditionRefs"))
        conditionCycle(child.asText(), all, marks, path);
      path.removeLast();
      marks.put(id, 2);
    }

    void candidates(ObjectNode root, OntologyReferenceIndex ix) {
      Map<String, JsonNode> candidates = new LinkedHashMap<>();
      Map<String, List<JsonNode>> assessments = new LinkedHashMap<>();
      for (JsonNode item : a(root, "businessCandidates")) {
        String id = s(item, "candidateRef");
        candidates.putIfAbsent(id, item);
        refsProgram(
            a(item, "locationRefs"),
            new LinkedHashSet<>(prepared.packet().locationRefs()),
            "candidate.locationRefs");
        packetRefs(a(item, "useRefs"), prepared.packet().useRefs(), "candidate.useRefs");
        refs(ix, "conditions", a(item, "typeConditions"), "candidate.typeConditions");
        refs(ix, "facts", a(item, "factRefs"), "candidate.factRefs");
      }
      for (JsonNode item : a(root, "typeAssessments")) {
        String candidate = s(item, "candidateRef");
        assessments.computeIfAbsent(candidate, ignored -> new ArrayList<>()).add(item);
        refCurrent(ix, "businessCandidates", candidate, "assessment.candidateRef");
        refs(ix, "conditions", a(item, "conditionRefs"), "assessment.conditionRefs");
        refs(ix, "facts", a(item, "factRefs"), "assessment.factRefs");
      }
      for (String candidate : candidates.keySet())
        if (assessments.getOrDefault(candidate, List.of()).size() != 1)
          bad(
              "coverage",
              "ONTOLOGY_CANDIDATE_COVERAGE",
              candidate,
              List.of(),
              "exactly one type assessment",
              Integer.toString(assessments.getOrDefault(candidate, List.of()).size()));
      for (String candidate : assessments.keySet())
        if (!candidates.containsKey(candidate))
          invalid("assessment.candidateRef", candidate, "business candidate");
    }

    void definitions(ObjectNode root, OntologyReferenceIndex ix) {
      JsonNode ontology = root.path("ontology");
      for (String category : OntologyWireContract.ONTOLOGY_CATEGORIES)
        for (JsonNode item : a(ontology, category))
          common(item, ix, category + ":" + s(item, "localId"));
      Map<String, String> base = new LinkedHashMap<>();
      Map<String, DefinitionTarget> concreteForCandidate = new LinkedHashMap<>();
      Map<String, DefinitionTarget> retainedDefinitionForCandidate = new LinkedHashMap<>();
      for (JsonNode object : a(ontology, "objectTypes")) {
        String id = s(object, "localId"), parent = s(object, "baseObjectRef");
        if (!parent.isEmpty()) {
          ref(ix, "objectTypes", parent, "object.baseObjectRef");
          if (ix.has("objectTypes", parent)) base.put(id, parent);
        }
        refs(ix, "businessCandidates", a(object, "candidateRefs"), "object.candidateRefs");
        for (JsonNode discriminator : a(object, "typeDiscriminators")) {
          expr(discriminator.path("expression"), ix, "object:" + id, 0);
          refs(ix, "facts", a(discriminator, "factRefs"), "object.discriminator.factRefs");
        }
      }
      cycleSingle(base, "ONTOLOGY_REFERENCE_INVALID", "object subtype hierarchy");
      for (JsonNode identity : a(ontology, "identityCandidates"))
        ref(ix, "objectTypes", s(identity, "objectRef"), "identity.objectRef");
      for (JsonNode property : a(ontology, "properties")) {
        ref(ix, "objectTypes", s(property, "ownerObjectRef"), "property.ownerObjectRef");
        refs(ix, "conditions", a(property, "readConditionRefs"), "property.readConditionRefs");
        refs(ix, "conditions", a(property, "writeConditionRefs"), "property.writeConditionRefs");
      }
      for (JsonNode action : a(ontology, "actions")) {
        refs(ix, "objectTypes", a(action, "participantObjectRefs"), "action.participantObjectRefs");
        refs(ix, "sourceBindings", a(action, "inputRefs"), "action.inputRefs");
        refs(ix, "sourceBindings", a(action, "outputRefs"), "action.outputRefs");
        refs(ix, "conditions", a(action, "preconditionRefs"), "action.preconditionRefs");
        refs(ix, "rules", a(action, "ruleRefs"), "action.ruleRefs");
      }
      for (JsonNode rule : a(ontology, "rules")) {
        refs(ix, "actions", a(rule, "actionRefs"), "rule.actionRefs");
        refs(ix, "objectTypes", a(rule, "objectRefs"), "rule.objectRefs");
        refs(ix, "sourceBindings", a(rule, "configurationRefs"), "rule.configurationRefs");
        refs(ix, "conditions", a(rule, "loopConditionRefs"), "rule.loopConditionRefs");
        expr(rule.path("predicate"), ix, "rule:" + s(rule, "localId"), 0);
      }
      for (JsonNode dimension : a(ontology, "dimensions")) {
        ref(ix, "objectTypes", s(dimension, "observedObjectRef"), "dimension.observedObjectRef");
        refs(ix, "properties", a(dimension, "propertyRefs"), "dimension.propertyRefs");
        refs(ix, "relations", a(dimension, "relationRefs"), "dimension.relationRefs");
      }
      for (JsonNode metric : a(ontology, "metrics")) {
        Expr result = expr(metric.path("expression"), ix, "metric:" + s(metric, "localId"), 0);
        refs(ix, "measures", a(metric, "operandRefs"), "metric.operandRefs");
        refs(ix, "measures", a(metric, "measureRefs"), "metric.measureRefs");
        refs(ix, "dimensions", a(metric, "dimensionRefs"), "metric.dimensionRefs");
        refs(ix, "conditions", a(metric, "filterConditionRefs"), "metric.filterConditionRefs");
        refs(ix, "quantityComparisons", a(metric, "comparisonRefs"), "metric.comparisonRefs");
      }
      Map<String, JsonNode> assessmentForCandidate = new LinkedHashMap<>();
      for (JsonNode assessment : a(root, "typeAssessments"))
        assessmentForCandidate.putIfAbsent(s(assessment, "candidateRef"), assessment);

      for (JsonNode assessment : a(root, "typeAssessments")) {
        String candidate = s(assessment, "candidateRef"),
            disposition = s(assessment, "candidateDisposition"),
            decision = s(assessment, "modelingDecision");
        if ("RETAINED".equals(disposition) || "CORRECTED".equals(disposition)) {
          DefinitionTarget definition =
              definitionTarget(assessment.get("definitionRef"), ix, "assessment.definitionRef");
          if (definition == null) continue;
          if ("ATTRIBUTE".equals(decision)) {
            if (!"properties".equals(definition.category()))
              invalid(
                  "assessment.definitionRef",
                  definition.category(),
                  "properties category for ATTRIBUTE");
            else retainedDefinitionForCandidate.put(candidate, definition);
          } else if ("ENTITY".equals(decision)
              || "SUBTYPE".equals(decision)
              || "ROLE".equals(decision)) {
            if (!"objectTypes".equals(definition.category())) {
              invalid(
                  "assessment.definitionRef",
                  definition.category(),
                  "objectTypes category for " + decision);
              continue;
            }
            if (prepared.packet().taskRef().equals(definition.taskRef())) {
              JsonNode object = ix.get("objectTypes", definition.localId());
              if (object != null && !decision.equals(s(object, "modelingKind"))) {
                invalid(
                    "assessment.definitionRef",
                    definition.localId(),
                    "object modelingKind " + decision);
                continue;
              }
            }
            retainedDefinitionForCandidate.put(candidate, definition);
            concreteForCandidate.put(candidate, definition);
          } else {
            invalid(
                "assessment.modelingDecision", candidate, "ENTITY, SUBTYPE, ROLE, or ATTRIBUTE");
          }
        } else if (("EXCLUDED".equals(disposition) || "UNKNOWN".equals(disposition))
            && !assessment.path("definitionRef").isNull())
          invalid(
              "assessment.definitionRef", candidate, "no invented definition for " + disposition);
      }
      Map<String, String> merged = new LinkedHashMap<>();
      for (JsonNode assessment : a(root, "typeAssessments"))
        if ("MERGED".equals(s(assessment, "candidateDisposition"))) {
          String from = s(assessment, "candidateRef"), to = s(assessment, "mergeIntoCandidateRef");
          if (!"SAME_AS_EXISTING".equals(s(assessment, "modelingDecision"))) {
            invalid("assessment.modelingDecision", from, "SAME_AS_EXISTING for MERGED");
            continue;
          }
          if (to.isEmpty() || !ix.has("businessCandidates", to) || from.equals(to)) {
            bad(
                "mappings",
                "ONTOLOGY_CANDIDATE_MAPPING",
                from,
                List.of(to),
                "other known candidate",
                to);
          } else merged.put(from, to);
        }
      for (String start : merged.keySet()) {
        Set<String> seen = new LinkedHashSet<>();
        String cursor = start;
        boolean cycle = false;
        while (merged.containsKey(cursor)) {
          if (!seen.add(cursor)) {
            cycle = true;
            break;
          }
          cursor = merged.get(cursor);
        }
        if (cycle) {
          bad(
              "mappings",
              "ONTOLOGY_CANDIDATE_MAPPING",
              start,
              List.copyOf(seen),
              "acyclic candidate merge mapping",
              cursor);
          continue;
        }
        JsonNode terminalAssessment = assessmentForCandidate.get(cursor);
        DefinitionTarget terminal = retainedDefinitionForCandidate.get(cursor);
        if (terminalAssessment == null
            || (!("RETAINED".equals(s(terminalAssessment, "candidateDisposition"))
                || "CORRECTED".equals(s(terminalAssessment, "candidateDisposition"))))
            || terminal == null) {
          bad(
              "mappings",
              "ONTOLOGY_CANDIDATE_MAPPING",
              start,
              List.copyOf(seen),
              "mapping ending in retained/corrected definition",
              cursor);
          continue;
        }
        DefinitionTarget declared =
            definitionTarget(
                assessmentForCandidate.get(start).get("definitionRef"),
                ix,
                "assessment.definitionRef");
        if (!terminal.equals(declared)) {
          bad(
              "mappings",
              "ONTOLOGY_CANDIDATE_MAPPING",
              start,
              List.of(cursor),
              "definitionRef equal to terminal task/category/localId",
              declared == null ? "null" : declared.toString());
          continue;
        }
        if ("objectTypes".equals(terminal.category())) concreteForCandidate.put(start, terminal);
      }
      Map<String, Set<String>> expectedObjectCandidates = new LinkedHashMap<>();
      for (Map.Entry<String, DefinitionTarget> entry : concreteForCandidate.entrySet()) {
        DefinitionTarget target = entry.getValue();
        if (prepared.packet().taskRef().equals(target.taskRef())
            && "objectTypes".equals(target.category())) {
          expectedObjectCandidates
              .computeIfAbsent(target.localId(), ignored -> new LinkedHashSet<>())
              .add(entry.getKey());
        }
      }
      for (JsonNode object : a(ontology, "objectTypes")) {
        String id = s(object, "localId");
        Set<String> actual = new LinkedHashSet<>(strings(object, "candidateRefs"));
        Set<String> expected = expectedObjectCandidates.getOrDefault(id, Set.of());
        if (!expected.equals(actual))
          bad(
              "mappings",
              "ONTOLOGY_CANDIDATE_MAPPING",
              id,
              List.copyOf(expected),
              "candidateRefs matching retained/merged object mappings",
              actual.toString());
      }
      for (JsonNode relation : a(ontology, "relations")) {
        ref(ix, "objectTypes", s(relation, "sourceObjectRef"), "relation.sourceObjectRef");
        ref(ix, "objectTypes", s(relation, "targetObjectRef"), "relation.targetObjectRef");
        endpoint(relation, "source", concreteForCandidate, ix);
        endpoint(relation, "target", concreteForCandidate, ix);
        refs(
            ix,
            "facts",
            a(relation.path("cardinality"), "basisRefs"),
            "relation.cardinality.basisRefs");
      }
    }

    void endpoint(
        JsonNode relation,
        String side,
        Map<String, DefinitionTarget> concrete,
        OntologyReferenceIndex ix) {
      String candidate = s(relation, side + "CandidateRef");
      if (candidate.isEmpty()) return;
      DefinitionTarget expected = concrete.get(candidate);
      String actual = s(relation, side + "ObjectRef");
      DefinitionTarget actualTarget =
          ix.has("objectTypes", actual)
              ? new DefinitionTarget(prepared.packet().taskRef(), "objectTypes", actual)
              : priorCatalog
                  .resolve(actual)
                  .filter(value -> "objectTypes".equals(value.category()))
                  .map(
                      value ->
                          new DefinitionTarget(value.taskRef(), value.category(), value.localId()))
                  .orElse(null);
      if (expected == null || !expected.equals(actualTarget))
        bad(
            "mappings",
            "ONTOLOGY_CANDIDATE_MAPPING",
            s(relation, "localId"),
            List.of(candidate),
            "mapped concrete object endpoint " + (expected == null ? "" : expected.localId()),
            actual);
    }

    void stages(ObjectNode root, OntologyReferenceIndex ix, Sources src) {
      for (JsonNode binding : a(root, "sourceBindings")) {
        packetRefs(a(binding, "factRefs"), ix.ids("facts"), "binding.factRefs");
        String material = s(binding, "materialRef"), use = s(binding, "useRef");
        if (!prepared.packet().materialRefs().contains(material))
          invalid("binding.materialRef", material, "registered materialRef");
        if (!prepared.packet().useRefs().contains(use) || !src.useOwns(use, material))
          invalid("binding.useRef", use, "actual material owner useRef");
      }
      for (JsonNode stage : a(root, "valueStages")) {
        String binding = s(stage, "bindingRef"), use = s(stage, "useRef"), id = s(stage, "localId");
        ref(ix, "sourceBindings", binding, "stage.bindingRef");
        JsonNode owner = ix.get("sourceBindings", binding);
        if (owner != null && !use.equals(s(owner, "useRef")))
          bad(
              "stages",
              "ONTOLOGY_VALUE_STAGE_SCOPE",
              id,
              List.of(binding),
              "source binding owner useRef " + s(owner, "useRef"),
              use);
        refs(
            ix, "conditions", a(stage, "applicableConditionRefs"), "stage.applicableConditionRefs");
        refs(ix, "facts", a(stage, "factRefs"), "stage.factRefs");
        for (JsonNode value : a(stage, "effectLocationRefs")) {
          String location = value.asText();
          if (!src.locations.containsKey(location))
            invalid("stage.effectLocationRefs", location, "registered locationRef");
          if (owner != null
              && !src.stageCompatible(
                  s(owner, "materialRef"), use, s(stage, "executionContext"), location))
            bad(
                "stages",
                "ONTOLOGY_VALUE_STAGE_SCOPE",
                id,
                List.of(location),
                "binding material and location execution context",
                location);
        }
      }
    }

    void quantities(ObjectNode root, OntologyReferenceIndex ix) {
      JsonNode ontology = root.path("ontology");
      for (JsonNode measure : a(ontology, "measures")) {
        String id = s(measure, "localId");
        refs(ix, "objectTypes", a(measure, "objectRefs"), "measure.objectRefs");
        refs(ix, "sourceBindings", a(measure, "sourceBindingRefs"), "measure.sourceBindingRefs");
        refs(ix, "sourceBindings", a(measure, "selfBindingRefs"), "measure.selfBindingRefs");
        refs(
            ix, "sourceBindings", a(measure, "directInputBindings"), "measure.directInputBindings");
        refs(ix, "valueStages", a(measure, "stageRefs"), "measure.stageRefs");
        refs(ix, "conditions", a(measure, "filterConditionRefs"), "measure.filterConditionRefs");
        refs(ix, "relations", a(measure, "joinRelationRefs"), "measure.joinRelationRefs");
        packetRefs(
            a(measure, "observationExitRefs"),
            prepared.packet().locationRefs(),
            "measure.observationExitRefs");
        Expr formula = expr(measure.path("expression"), ix, "measure:" + id, 0);
        List<String> wanted = unique(formula.bindings),
            actual = strings(measure, "directInputBindings");
        if (!wanted.equals(actual)
            || intersects(
                new HashSet<>(actual), new HashSet<>(strings(measure, "selfBindingRefs"))))
          bad(
              "quantities",
              "ONTOLOGY_QUANTITY_INPUT_MISMATCH",
              id,
              wanted,
              "ordered direct expression inputs",
              actual.toString());
      }
      Map<String, Integer> summaries = new HashMap<>();
      for (JsonNode summary : a(root, "valueSummaries")) {
        String quantity = s(summary, "quantityRef");
        ref(ix, "measures", quantity, "summary.quantityRef");
        summaries.merge(quantity, 1, Integer::sum);
        refs(ix, "facts", a(summary, "sourceFactRefs"), "summary.sourceFactRefs");
        refs(ix, "valueStages", a(summary, "stageRefs"), "summary.stageRefs");
        if ("COMPLETE_WITHIN_PROVIDED_SCOPE".equals(s(summary, "staticStatus"))
            && !a(summary, "staticGaps").isEmpty())
          bad(
              "coverage",
              "ONTOLOGY_VALUE_SUMMARY_COVERAGE",
              quantity,
              List.of(),
              "no static gaps for COMPLETE status",
              Integer.toString(a(summary, "staticGaps").size()));
      }
      for (String measure : ix.ids("measures"))
        if (summaries.getOrDefault(measure, 0) != 1)
          bad(
              "coverage",
              "ONTOLOGY_VALUE_SUMMARY_COVERAGE",
              measure,
              List.of(),
              "exactly one value summary",
              Integer.toString(summaries.getOrDefault(measure, 0)));
      for (JsonNode comparison : a(root, "quantityComparisons")) {
        String left = s(comparison, "leftQuantityRef"), right = s(comparison, "rightQuantityRef");
        ref(ix, "measures", left, "comparison.leftQuantityRef");
        ref(ix, "measures", right, "comparison.rightQuantityRef");
        refs(ix, "conditions", a(comparison, "conditionRefs"), "comparison.conditionRefs");
        refs(ix, "facts", a(comparison, "factRefs"), "comparison.factRefs");
        decision(comparison.path("difference"), ix, left, right, "SUBTRACT", "difference");
        decision(comparison.path("ratio"), ix, left, right, "DIVIDE", "ratio");
      }
    }

    void decision(
        JsonNode decision,
        OntologyReferenceIndex ix,
        String left,
        String right,
        String operator,
        String name) {
      String kind = s(decision, "decision"), metric = s(decision, "metricRef");
      if ("NOT_APPLICABLE".equals(kind) || "INSUFFICIENT_EVIDENCE".equals(kind)) {
        if (!decision.path("metricRef").isNull())
          invalid("comparison." + name + ".metricRef", metric, "null for " + kind);
        return;
      }
      ref(ix, "metrics", metric, "comparison." + name + ".metricRef");
      JsonNode value = ix.get("metrics", metric);
      if (value == null) return;
      if (!kind.equals(s(value, "metricNature")))
        bad(
            "quantities",
            "ONTOLOGY_QUANTITY_COMPARISON",
            metric,
            List.of(),
            "metric nature " + kind,
            s(value, "metricNature"));
      Expr expression = expr(value.path("expression"), ix, "metric:" + metric, 0);
      if (!operator.equals(s(value.path("expression"), "operator"))
          || !List.of(left, right).equals(unique(expression.measures))
          || !List.of(left, right).equals(strings(value, "measureRefs")))
        bad(
            "quantities",
            "ONTOLOGY_QUANTITY_COMPARISON",
            metric,
            List.of(left, right),
            operator + " with ordered comparison measures",
            s(value.path("expression"), "operator"));
    }

    void reviews(ObjectNode root, OntologyReferenceIndex ix, Sources src) {
      Map<String, Integer> count = new HashMap<>();
      List<Order> orders = new ArrayList<>();
      for (JsonNode review : a(root, "locationReviews")) {
        String location = s(review, "locationRef");
        if (!src.locations.containsKey(location))
          invalid("review.locationRef", location, "registered locationRef");
        else count.merge(location, 1, Integer::sum);
        String context = s(review, "executionContext"), actual = src.context(location);
        if (!actual.isEmpty() && !actual.equals(context))
          invalid(
              "review.executionContext", context, "actual location execution context " + actual);
        refs(ix, "sourceBindings", a(review, "readBindings"), "review.readBindings");
        refs(ix, "sourceBindings", a(review, "writeBindings"), "review.writeBindings");
        refs(ix, "measures", a(review, "quantityRefs"), "review.quantityRefs");
        refs(ix, "conditions", a(review, "conditionRefs"), "review.conditionRefs");
        for (JsonNode claim : a(review, "orderingClaims")) orders.add(checkOrder(claim, ix, src));
      }
      for (String location : prepared.packet().locationRefs())
        if (count.getOrDefault(location, 0) != 1)
          bad(
              "coverage",
              "ONTOLOGY_LOCATION_COVERAGE",
              location,
              List.of(),
              "exactly one location review",
              Integer.toString(count.getOrDefault(location, 0)));
      Map<String, Set<String>> kinds = new HashMap<>(), graph = new HashMap<>();
      for (Order order : orders) {
        String key = order.from + "\u0000" + order.to;
        kinds.computeIfAbsent(key, ignored -> new HashSet<>()).add(order.kind);
        if ("SEQUENCE_WITHIN_GUARD".equals(order.kind) && order.valid)
          graph.computeIfAbsent(order.from, ignored -> new HashSet<>()).add(order.to);
      }
      for (Map.Entry<String, Set<String>> entry : kinds.entrySet())
        if (entry.getValue().contains("BRANCH_ALTERNATIVE")
            && entry.getValue().contains("SEQUENCE_WITHIN_GUARD"))
          bad(
              "ordering",
              "ONTOLOGY_ORDERING_INVALID",
              entry.getKey(),
              List.of(),
              "no branch/sequence contradiction",
              entry.getValue().toString());
      cycle(graph, "ONTOLOGY_ORDERING_INVALID", "supported sequence ordering");
    }

    Order checkOrder(JsonNode claim, OntologyReferenceIndex ix, Sources src) {
      String from = s(claim, "fromLocationRef"),
          to = s(claim, "toLocationRef"),
          kind = s(claim, "relation"),
          context = s(claim, "executionContext");
      boolean valid = true;
      if (!src.locations.containsKey(from) || !src.locations.containsKey(to)) {
        invalid("ordering.locationRef", from + "->" + to, "registered source locations");
        valid = false;
      }
      refs(ix, "facts", a(claim, "basisRefs"), "ordering.basisRefs");
      String guard = s(claim, "guard");
      if (!guard.isEmpty()) ref(ix, "conditions", guard, "ordering.guard");
      String first = src.context(from), second = src.context(to);
      if ((!first.isEmpty() && !first.equals(context))
          || (!second.isEmpty() && !second.equals(context))) {
        bad(
            "ordering",
            "ONTOLOGY_ORDERING_INVALID",
            from + "->" + to,
            List.of(),
            "actual common execution context",
            context);
        valid = false;
      }
      if ("SEQUENCE_WITHIN_GUARD".equals(kind) && guard.isEmpty()) {
        bad(
            "ordering",
            "ONTOLOGY_ORDERING_INVALID",
            from + "->" + to,
            List.of(),
            "guarded sequence",
            "missing guard");
        valid = false;
      }
      if ("LOOP_CARRIED".equals(kind) && s(claim, "iterationBoundary").isEmpty()) {
        bad(
            "ordering",
            "ONTOLOGY_ORDERING_INVALID",
            from + "->" + to,
            List.of(),
            "iteration boundary",
            "missing");
        valid = false;
      }
      if (!"UNKNOWN".equals(kind) && (!src.supported(from) || !src.supported(to))) {
        bad(
            "ordering",
            "CONTROL_SUPPORT_INSUFFICIENT",
            from + "->" + to,
            List.of(),
            "program-provided control support",
            "lexical-only or absent");
        bad(
            "ordering",
            "ONTOLOGY_ORDERING_INVALID",
            from + "->" + to,
            List.of(),
            "supported ordering claim",
            kind);
        valid = false;
      }
      return new Order(from, to, kind, valid);
    }

    void processes(ObjectNode root, OntologyReferenceIndex ix) {
      for (JsonNode process : a(root.path("ontology"), "processes")) {
        Set<String> stages = new HashSet<>();
        for (JsonNode stage : a(process, "stages")) {
          String id = s(stage, "localId");
          if (!stages.add(id))
            bad(
                "references",
                "ONTOLOGY_ID_DUPLICATE",
                "process-stage:" + id,
                List.of(),
                "unique process-local stage",
                id);
          packetRefs(a(stage, "useRefs"), prepared.packet().useRefs(), "process.stage.useRefs");
          refs(ix, "actions", a(stage, "actionRefs"), "process.stage.actionRefs");
          refs(ix, "conditions", a(stage, "conditionRefs"), "process.stage.conditionRefs");
          refs(ix, "facts", a(stage, "factRefs"), "process.stage.factRefs");
        }
        refs(ix, "conditions", a(process, "entryConditionRefs"), "process.entryConditionRefs");
        refs(ix, "conditions", a(process, "exitConditionRefs"), "process.exitConditionRefs");
        refs(ix, "actions", a(process, "actionRefs"), "process.actionRefs");
        for (JsonNode transition : a(process, "transitions")) {
          for (String endpoint :
              List.of(s(transition, "fromStageRef"), s(transition, "toStageRef")))
            if (!endpoint.isEmpty() && !stages.contains(endpoint)) {
              if (ix.has("valueStages", endpoint))
                bad(
                    "processes",
                    "ONTOLOGY_VALUE_STAGE_SCOPE",
                    s(process, "localId"),
                    List.of(endpoint),
                    "stage local to this process",
                    endpoint);
              else invalid("process.transition", endpoint, "declared process stage");
            }
          refs(
              ix, "conditions", a(transition, "conditionRefs"), "process.transition.conditionRefs");
        }
      }
    }

    void historical(ObjectNode root, OntologyReferenceIndex ix) {
      for (JsonNode correspondence : a(root, "correspondences")) {
        refs(ix, "conditions", a(correspondence, "conditionRefs"), "correspondence.conditionRefs");
        refs(ix, "facts", a(correspondence, "factRefs"), "correspondence.factRefs");
        correspondenceSide(correspondence, "left");
        correspondenceSide(correspondence, "right");
      }
      for (JsonNode amendment : a(root, "amendments")) {
        scoped(amendment.get("targetTaskScopedRef"), ix, null, "amendment.targetTaskScopedRef");
        scopedCurrent(
            amendment.get("replacementRecordRef"), ix, null, "amendment.replacementRecordRef");
        for (JsonNode action : a(amendment, "dependentRefActions")) {
          scoped(
              action.get("dependentRef"), ix, null, "amendment.dependentRefActions.dependentRef");
        }
        refs(ix, "facts", a(amendment, "factRefs"), "amendment.factRefs");
      }
      for (JsonNode unknown : a(root, "unknowns")) {
        scoped(unknown.get("subjectRef"), ix, null, "unknown.subjectRef");
        refs(ix, "facts", a(unknown, "factRefs"), "unknown.factRefs");
      }
      for (JsonNode conflict : a(root, "conflicts")) {
        for (JsonNode subject : a(conflict, "subjectRefs"))
          scoped(subject, ix, null, "conflict.subjectRefs");
        refs(ix, "facts", a(conflict, "factRefs"), "conflict.factRefs");
      }
    }

    void common(JsonNode item, OntologyReferenceIndex ix, String target) {
      packetRefs(a(item, "useRefs"), prepared.packet().useRefs(), target + ".useRefs");
      refs(ix, "conditions", a(item, "conditionRefs"), target + ".conditionRefs");
      refs(ix, "facts", a(item, "factRefs"), target + ".factRefs");
    }

    void refs(OntologyReferenceIndex ix, String category, JsonNode values, String target) {
      for (JsonNode value : values) ref(ix, category, value.asText(), target);
    }

    void ref(OntologyReferenceIndex ix, String category, String id, String target) {
      if (ix.has(category, id)) return;
      PriorReferenceCatalog.Entry prior = priorCatalog.resolve(id).orElse(null);
      if (prior != null && category.equals(prior.category())) return;
      invalid(target, id, category + " reference in current response or request prior catalog");
    }

    void refCurrent(OntologyReferenceIndex ix, String category, String id, String target) {
      if (!ix.has(category, id)) invalid(target, id, category + " reference in current response");
    }

    void packetRefs(JsonNode values, Set<String> allowed, String target) {
      for (JsonNode value : values)
        if (!allowed.contains(value.asText()))
          invalid(target, value.asText(), "registered reference");
    }

    void refsProgram(JsonNode values, Set<String> allowed, String target) {
      packetRefs(values, allowed, target);
    }

    String scoped(
        JsonNode value, OntologyReferenceIndex ix, String expectedCategory, String target) {
      if (value == null || value.isNull()) return null;
      if (!value.isObject()) {
        invalid(target, value.asText(), "task-scoped reference object");
        return null;
      }
      String task = s(value, "taskRef"), category = s(value, "category"), id = s(value, "localId");
      if (expectedCategory != null && !expectedCategory.equals(category))
        invalid(target, category, expectedCategory + " category");
      if (prepared.packet().taskRef().equals(task)) {
        if (!ix.has(category, id)) invalid(target, id, category + " in current task");
        return expectedCategory == null || expectedCategory.equals(category) ? id : null;
      }
      if (!priorCatalog.contains(task, category, id)) {
        invalid(
            target,
            task + "/" + category + "/" + id,
            "prior task-scoped reference in actual request catalog");
      }
      return null;
    }

    String scopedCurrent(
        JsonNode value, OntologyReferenceIndex ix, String expectedCategory, String target) {
      if (value == null || value.isNull()) return null;
      if (!value.isObject()) {
        invalid(target, value.asText(), "current task-scoped reference object");
        return null;
      }
      if (!prepared.packet().taskRef().equals(s(value, "taskRef"))) {
        invalid(target, s(value, "taskRef"), "current task reference");
        return null;
      }
      return scoped(value, ix, expectedCategory, target);
    }

    DefinitionTarget definitionTarget(JsonNode value, OntologyReferenceIndex ix, String target) {
      if (value == null || value.isNull()) {
        invalid(target, "null", "required task-scoped definition reference");
        return null;
      }
      if (!value.isObject()) {
        invalid(target, value.asText(), "task-scoped definition reference object");
        return null;
      }
      String task = s(value, "taskRef"), category = s(value, "category"), id = s(value, "localId");
      if (task.isEmpty() || category.isEmpty() || id.isEmpty()) {
        invalid(target, value.toString(), "complete task-scoped definition reference");
        return null;
      }
      if (prepared.packet().taskRef().equals(task)) {
        if (!ix.has(category, id)) {
          invalid(target, id, category + " in current task");
          return null;
        }
      } else if (!priorCatalog.contains(task, category, id)) {
        invalid(
            target,
            task + "/" + category + "/" + id,
            "prior task-scoped reference in actual request catalog");
        return null;
      }
      return new DefinitionTarget(task, category, id);
    }

    void correspondenceSide(JsonNode correspondence, String side) {
      String task = s(correspondence, side + "TaskRef");
      String object = s(correspondence, side + "ObjectRef");
      if (!object.isEmpty() && !priorCatalog.containsSide(side, task, "objectTypes", object)) {
        invalid(
            "correspondence." + side + "ObjectRef",
            object,
            side + " prior objectTypes reference in actual request catalog");
      }
      JsonNode prior = correspondence.path("priorEntityRefs");
      for (JsonNode value : a(prior, side)) {
        if (!priorCatalog.containsSide(side, task, "objectTypes", value.asText())) {
          invalid(
              "correspondence.priorEntityRefs." + side,
              value.asText(),
              side + " prior objectTypes reference in actual request catalog");
        }
      }
    }

    Expr expr(JsonNode expression, OntologyReferenceIndex ix, String target, int depth) {
      List<String> bindings = new ArrayList<>(), measures = new ArrayList<>();
      if (!expression.isObject() || depth > 40) {
        bad(
            "expressions",
            "ONTOLOGY_EXPRESSION_ARITY",
            target,
            List.of(),
            "bounded expression object",
            "invalid");
        return new Expr(bindings, measures);
      }
      String operator = s(expression, "operator");
      int size = a(expression, "operands").size();
      boolean arity =
          switch (operator) {
            case "ADD", "MULTIPLY", "AND", "OR" -> size >= 2;
            case "SUBTRACT", "DIVIDE", "EQ", "NE", "GT", "GTE", "LT", "LTE" -> size == 2;
            case "ABS", "NEGATE", "NOT", "SUM" -> size == 1;
            case "ROUND", "CONVERT" -> size >= 1 && size <= 2;
            case "COALESCE", "MIN", "MAX" -> size >= 1;
            case "REJECT", "THROW" -> size <= 1;
            case "UNKNOWN_OPERATOR" -> !s(expression, "gap").isBlank();
            default -> false;
          };
      if (!arity)
        bad(
            "expressions",
            "ONTOLOGY_EXPRESSION_ARITY",
            target,
            List.of(),
            "operator arity and explicit unknown gap",
            operator + "/" + size);
      refs(ix, "conditions", a(expression, "conditionRefs"), target + ".conditionRefs");
      String result = s(expression, "resultBindingRef");
      if (!result.isEmpty()) ref(ix, "sourceBindings", result, target + ".resultBindingRef");
      for (JsonNode operand : a(expression, "operands")) {
        String kind = s(operand, "kind");
        if ("BINDING".equals(kind)) {
          String binding = s(operand, "bindingRef");
          ref(ix, "sourceBindings", binding, target + ".binding");
          bindings.add(binding);
        } else if ("MEASURE".equals(kind)) {
          String measure = s(operand, "measureRef");
          ref(ix, "measures", measure, target + ".measure");
          measures.add(measure);
        } else if ("EXPRESSION".equals(kind)) {
          Expr nested = expr(operand.path("expression"), ix, target, depth + 1);
          bindings.addAll(nested.bindings);
          measures.addAll(nested.measures);
        }
      }
      return new Expr(bindings, measures);
    }

    void cycle(Map<String, ? extends Set<String>> graph, String code, String expectation) {
      Map<String, Integer> marks = new HashMap<>();
      for (String id : graph.keySet()) dfs(id, graph, marks, code, expectation);
    }

    void cycleSingle(Map<String, String> graph, String code, String expectation) {
      Map<String, Set<String>> expanded = new HashMap<>();
      graph.forEach((a, b) -> expanded.put(a, Set.of(b)));
      cycle(expanded, code, expectation);
    }

    void dfs(
        String id,
        Map<String, ? extends Set<String>> graph,
        Map<String, Integer> marks,
        String code,
        String expectation) {
      if (marks.getOrDefault(id, 0) == 1) {
        bad("references", code, id, List.of(), expectation, "cycle");
        return;
      }
      if (marks.getOrDefault(id, 0) == 2) return;
      marks.put(id, 1);
      Set<String> edges = graph.get(id);
      if (edges != null) for (String next : edges) dfs(next, graph, marks, code, expectation);
      marks.put(id, 2);
    }

    void invalid(String target, String actual, String expected) {
      bad("references", "ONTOLOGY_REFERENCE_INVALID", target, List.of(), expected, actual);
    }

    void bad(
        String layer,
        String code,
        String target,
        List<String> sources,
        String expected,
        String actual) {
      issues.add(
          new OntologyValidationReport.Issue(
              layer, code, target, sources, expected, actual, "ERROR"));
    }
  }

  private record Expr(List<String> bindings, List<String> measures) {}

  private record Order(String from, String to, String kind, boolean valid) {}

  private record DefinitionTarget(String taskRef, String category, String localId) {}

  private static List<String> strings(JsonNode node, String field) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : a(node, field)) if (value.isTextual()) values.add(value.textValue());
    return values;
  }

  private static List<String> unique(List<String> input) {
    return new ArrayList<>(new LinkedHashSet<>(input));
  }

  private static boolean intersects(Set<String> first, Set<String> second) {
    first.retainAll(second);
    return !first.isEmpty();
  }

  private static ArrayNode a(JsonNode node, String name) {
    JsonNode value = node == null ? null : node.get(name);
    return value instanceof ArrayNode array ? array : JsonNodeFactory.instance.arrayNode();
  }

  private static String s(JsonNode node, String name) {
    JsonNode value = node == null ? null : node.get(name);
    return value != null && value.isTextual() ? value.textValue() : "";
  }

  private static final class Sources {
    final Map<String, JsonNode> locations = new HashMap<>(),
        materials = new HashMap<>(),
        uses = new HashMap<>();
    final Map<String, String> bodies = new HashMap<>();

    Sources(OntologyReadingPacket packet) {
      JsonNode input = packet.input();
      for (JsonNode body : a(input, "bodies")) bodies.put(s(body, "bodyRef"), s(body, "exactText"));
      for (JsonNode material : a(input, "materials"))
        materials.put(s(material, "materialRef"), material);
      for (JsonNode use : a(input, "uses")) uses.put(s(use, "useRef"), use);
      for (JsonNode location : a(input, "sourceLocations"))
        locations.put(s(location, "locationRef"), location);
    }

    String body(String material) {
      JsonNode value = materials.get(material);
      return value == null ? null : bodies.get(s(value, "bodyRef"));
    }

    boolean useOwns(String use, String material) {
      JsonNode value = uses.get(use);
      if (value == null) return true;
      String single = s(value, "materialRef");
      if (!single.isEmpty() && !single.equals(material)) return false;
      ArrayNode many = a(value, "materialRefs");
      if (!many.isEmpty())
        for (JsonNode member : many) if (material.equals(member.asText())) return true;
      return many.isEmpty();
    }

    boolean materialUseOwned(String material, String use) {
      JsonNode value = uses.get(use);
      return value != null
          && useOwns(use, material)
          && (!s(value, "materialRef").isEmpty() || !a(value, "materialRefs").isEmpty());
    }

    boolean compatible(String material, String use, String location) {
      JsonNode value = locations.get(location);
      if (value == null || !useOwns(use, material)) return false;
      String locationMaterial = s(value, "materialRef"), locationUse = s(value, "useRef");
      return (locationMaterial.isEmpty() || material.equals(locationMaterial))
          && (locationUse.isEmpty() || use.equals(locationUse));
    }

    boolean stageCompatible(String material, String use, String context, String location) {
      return compatible(material, use, location)
          && (context(location).isEmpty() || context(location).equals(context));
    }

    String context(String location) {
      return s(locations.get(location), "executionContext");
    }

    boolean supported(String location) {
      String value = s(locations.get(location), "controlSupport");
      return "SUPPORTED".equals(value) || value.startsWith("SUPPORTED_");
    }

    List<Integer> matches(String body, String quote, String location) {
      JsonNode value = locations.get(location);
      int start = offset(value), end = start + length(value, body.length() - start);
      if (start < 0 || end < start || end > body.length()) return List.of();
      List<Integer> found = new ArrayList<>();
      for (int at = body.indexOf(quote); at >= 0; at = body.indexOf(quote, at + 1))
        if (at >= start && at + quote.length() <= end) found.add(at);
      return found;
    }

    boolean contextSelects(String body, String quote, String context, List<Integer> matches) {
      if (context.isEmpty()) return false;
      int count = 0;
      for (int at = body.indexOf(context); at >= 0; at = body.indexOf(context, at + 1))
        for (int quoteAt : matches)
          if (quoteAt >= at && quoteAt + quote.length() <= at + context.length()) count++;
      return count == 1;
    }

    int offset(JsonNode value) {
      JsonNode range = value == null ? null : value.path("sourceRange");
      JsonNode node = range != null && range.isObject() ? range : value;
      return node == null ? 0 : node.path("startOffsetUtf16").asInt(0);
    }

    int length(JsonNode value, int fallback) {
      JsonNode range = value == null ? null : value.path("sourceRange");
      JsonNode node = range != null && range.isObject() ? range : value;
      return node == null ? fallback : node.path("lengthUtf16").asInt(fallback);
    }
  }
}
