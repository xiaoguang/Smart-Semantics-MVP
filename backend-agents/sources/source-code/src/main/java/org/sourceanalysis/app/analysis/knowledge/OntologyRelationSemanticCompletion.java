package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import org.sourceanalysis.app.analysis.discovery.MapperXmlResourceView;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Bounded projection of signed source declarations; never an equivalence or admission decision. */
final class OntologyRelationSemanticCompletion {
  private OntologyRelationSemanticCompletion() {}

  /** Literal typed facts only. A narrower interpretation is not a global SAME or row-coverage claim. */
  static boolean compatibleTypeContext(JsonNode saved, JsonNode query) {
    Map<String, JsonNode> known = literalTypeValues(saved), observed = literalTypeValues(query);
    return known != null && observed != null && !known.isEmpty() && !observed.isEmpty()
        && observed.entrySet().stream().allMatch(e -> e.getValue().equals(known.get(e.getKey())));
  }

  private static Map<String, JsonNode> literalTypeValues(JsonNode values) {
    if (!values.isArray()) return null;
    Map<String, JsonNode> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      String field = value.path("expression").asText();
      if (!field.matches("[A-Za-z_][A-Za-z0-9_]*") || !value.path("value").isValueNode()
          || value.path("value").isNull() || result.putIfAbsent(field, value.path("value")) != null) return null;
    }
    return result;
  }

  /** Uses the already deployed XML and SQL parsers; supports equality joins and one-table projections. */
  static ArrayNode queryReferenceFacts(ObjectNode unit) {
    Element root = MapperXmlResourceView.parseSavedRawSource(unit.path("text").asText()).getDocumentElement();
    if (!"select".equals(root.getTagName()) || root.getElementsByTagName("include").getLength() > 0
        || root.getElementsByTagName("choose").getLength() > 0) throw new IllegalArgumentException("unsupported reference query");
    StringBuilder body = new StringBuilder();
    for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling())
      if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE) body.append(n.getTextContent()).append(' ');
    try {
      Select select = (Select) CCJSqlParserUtil.parse(body.toString().replaceAll("#\\{[^}]+}", "?"));
      PlainSelect plain = select.getPlainSelect();
      Map<String, net.sf.jsqlparser.statement.select.FromItem> aliases = new LinkedHashMap<>();
      registerQueryAlias(aliases, plain.getFromItem());
      if (plain.getJoins() != null) for (var join : plain.getJoins()) registerQueryAlias(aliases, join.getRightItem());
      ArrayNode result = unit.arrayNode();
      if (plain.getJoins() != null) for (var join : plain.getJoins())
        for (var on : join.getOnExpressions()) referenceEqualities(on, aliases, result);
      return result;
    } catch (Exception failure) { throw new IllegalArgumentException("unsupported reference query", failure); }
  }

  private static void registerQueryAlias(Map<String, net.sf.jsqlparser.statement.select.FromItem> aliases,
      net.sf.jsqlparser.statement.select.FromItem item) {
    String key = item.getAlias() != null ? item.getAlias().getName()
        : item instanceof net.sf.jsqlparser.schema.Table table ? table.getName() : "";
    if (key.isBlank() || aliases.putIfAbsent(key, item) != null) throw new IllegalArgumentException("ambiguous query alias");
  }

  private static String[] physicalColumn(net.sf.jsqlparser.schema.Column column,
      Map<String, net.sf.jsqlparser.statement.select.FromItem> aliases) {
    var source = aliases.get(column.getTable().getName());
    if (source instanceof net.sf.jsqlparser.schema.Table table) return new String[]{table.getName(), column.getColumnName()};
    if (source instanceof net.sf.jsqlparser.statement.select.ParenthesedSelect nested) {
      PlainSelect plain = nested.getPlainSelect();
      if (plain == null || plain.getJoins() != null || !(plain.getFromItem() instanceof net.sf.jsqlparser.schema.Table table)) return null;
      for (var item : plain.getSelectItems()) if (item.getExpression() instanceof net.sf.jsqlparser.schema.Column inner) {
        String exposed = item.getAlias() != null ? item.getAlias().getName() : inner.getColumnName();
        if (exposed.equals(column.getColumnName())) return new String[]{table.getName(), inner.getColumnName()};
      }
    }
    return null;
  }

  private static void referenceEqualities(net.sf.jsqlparser.expression.Expression expression,
      Map<String, net.sf.jsqlparser.statement.select.FromItem> aliases, ArrayNode output) {
    if (expression instanceof net.sf.jsqlparser.expression.operators.conditional.AndExpression and) {
      referenceEqualities(and.getLeftExpression(), aliases, output);
      referenceEqualities(and.getRightExpression(), aliases, output);
    } else if (expression instanceof net.sf.jsqlparser.expression.operators.relational.EqualsTo equal
        && equal.getLeftExpression() instanceof net.sf.jsqlparser.schema.Column left
        && equal.getRightExpression() instanceof net.sf.jsqlparser.schema.Column right) {
      String[] a = physicalColumn(left, aliases), b = physicalColumn(right, aliases);
      if (a == null || b == null) return;
      for (boolean reverse : List.of(false, true)) {
        String[] holder = reverse ? b : a, target = reverse ? a : b;
        output.addObject().put("holderTable", holder[0]).put("holderField", holder[1])
            .put("targetTable", target[0]).put("targetField", target[1]);
      }
    }
  }

  /** New decisions supplement historical identity receipts; neither raw records nor admission changes. */
  static void resolveScopedReferenceOperations(ObjectNode view, OntologyBusinessViewImport.VerifiedScopedReferenceContext context) {
    ObjectNode report = (ObjectNode) view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v5");
    ArrayNode scopeDecisions = report.putArray("useScopeDecisions"), pairs = report.putArray("operationPairDecisions");
    Map<String,ObjectNode> relations = index(view.path("effectiveCatalog").path("relations"));
    Map<String,String> folds = new LinkedHashMap<>(), foldTypes = new HashMap<>(); Set<String> observerCandidates = new HashSet<>();
    Map<String,JsonNode> referenceMechanisms = new HashMap<>();
    for (JsonNode scope : context.evidence.path("scopes")) {
      ObjectNode decision = scopeDecisions.addObject();
      for (String field : List.of("scopeKey", "legacyTypeRef", "queryUseRef", "oldTypeValues", "queryTypeValues", "typedFactOrigins"))
        decision.set(field, scope.path(field).deepCopy());
      decision.put("comparisonSubject", "USE_APPLIES_WITHIN_TYPE").put("authority", "PROGRAM_DERIVATION")
          .put("decision", scope.path("scopeQualified").asBoolean() ? "APPLY_VIEW" : "UNRESOLVED")
          .put("typeIdentityDecision", "NOT_REQUESTED").put("queryResultCoverage", "NOT_VERIFIED")
          .put("changesQueryPredicates", false);
      for (JsonNode pair : scope.path("pairs")) {
        String oldRef = pair.path("oldRecordRef").asText(), ref = pair.path("currentRecordRef").asText();
        boolean applied = pair.path("qualified").asBoolean();
        ObjectNode result = pairs.addObject().put("scopeKey", scope.path("scopeKey").asText())
            .put("oldRecordRef", oldRef).put("currentRecordRef", ref).put("authority", "PROGRAM_DERIVATION")
            .put("comparisonSubject", "SCOPED_READ_WRITE_COMPLEMENT").put("decision", applied ? "COMPLEMENTARY" : "UNRESOLVED")
            .put("applied", applied).put("reasonCode", pair.path("reasonCode").asText());
        for (String field : List.of("expectedOldRecordSha256", "expectedCurrentRecordSha256", "sourceQualification", "referenceMechanism"))
          if (pair.has(field)) result.set(field, pair.path(field).deepCopy());
        for (JsonNode comparison : report.path("relationComparisons")) if (ref.equals(comparison.path("recordRef").asText()) && comparison instanceof ObjectNode main) {
          if (!applied && Set.of("REJECT", "DIFFERENT").contains(main.path("decision").asText())) continue;
          main.put("comparisonSubject", "SCOPED_READ_WRITE_COMPLEMENT").put("decision", result.path("decision").asText())
              .put("applied", applied).put("reasonCode", result.path("reasonCode").asText());
          main.put("scopeKey", scope.path("scopeKey").asText());
        }
        ObjectNode receipt = report.withArray("adoptionReceipts").addObject().put("recordRef", ref)
            .put("oldRecordRef", oldRef).put("comparisonSubject", "SCOPED_READ_WRITE_COMPLEMENT")
            .put("status", applied ? "APPLIED_VIEW_ONLY" : "NOT_APPLIED").put("formalAdmissionChanged", false);
        receipt.put("scopeKey", scope.path("scopeKey").asText());
        if (!applied) continue;
        ObjectNode old = relations.get(oldRef), fresh = relations.get(ref);
        ObjectNode group = report.withArray("displayGroups").addObject()
            .put("id", "scoped-operation:" + OntologyRefinementImport.sha256((scope.path("scopeKey").asText()+"\0"+oldRef+"\0"+ref).getBytes(StandardCharsets.UTF_8)))
            .put("primaryRef", oldRef).put("subject", "SCOPED_READ_WRITE_COMPLEMENT").put("applied", true)
            .put("scopeKey", scope.path("scopeKey").asText()).put("legacyTypeRef", scope.path("legacyTypeRef").asText())
            .put("queryUseRef", scope.path("queryUseRef").asText()).put("conditionsEquivalentClaim", false);
        group.putArray("memberRefs").add(oldRef).add(ref);
        group.set("referenceMechanism", pair.path("referenceMechanism").deepCopy());
        ArrayNode operations = group.putArray("operationObservations");
        ObjectNode write = operations.addObject().put("recordRef", oldRef).put("operation", "REVIEWED_REFERENCE_WRITE");
        write.set("conditions", old.path("conditions").deepCopy());
        write.set("connections", pair.path("reviewedCard").path("connections").deepCopy());
        for (String field : List.of("actions", "outcomes", "constraints")) write.set(field, pair.path("reviewedCard").path(field).deepCopy());
        ObjectNode read = operations.addObject().put("recordRef", ref).put("operation", "QUERY");
        for (String field : List.of("conditions", "filters", "connections", "actions", "results"))
          if (fresh.has(field)) read.set(field, fresh.path(field).deepCopy());
        folds.put(ref, oldRef); foldTypes.put(ref,scope.path("legacyTypeRef").asText());
        referenceMechanisms.put(ref,pair.path("referenceMechanism"));
        observerCandidates.add(scope.path("queryUseRef").asText());
      }
    }
    boolean preserveEdges = Set.of("scoped-reference-rule-v2", "scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(context.evidence.path("ruleVersion").asText());
    Map<String,JsonNode> canonicalEdges = new LinkedHashMap<>();
    if (!preserveEdges) for (ObjectNode graph : graphs(view)) for (JsonNode edge : graph.path("edges")) canonicalEdges.putIfAbsent(edgeRef(edge), edge);
    Map<String,ObjectNode> objects = index(view.path("effectiveCatalog").path("objects"));
    for (ObjectNode graph : graphs(view)) {
      Set<String> present = new HashSet<>(); for (JsonNode node : graph.path("nodes")) present.add(id(node));
      for (JsonNode ref : graph.path("nodeRefs")) if (ref.isTextual()) present.add(ref.asText());
      Map<String,String> localFolds = new LinkedHashMap<>();
      for (var fold : folds.entrySet()) if (graph == view.at("/effectiveCatalog/overviewGraph") || present.contains(foldTypes.get(fold.getKey()))) localFolds.put(fold.getKey(),fold.getValue());
      if (localFolds.isEmpty()) continue;
      ArrayNode edges = view.arrayNode(); Set<String> emitted = new HashSet<>();
      Set<String> foldableMembers = new HashSet<>();
      if (preserveEdges) for (var fold : localFolds.entrySet()) {
        List<JsonNode> members = new ArrayList<>(), representatives = new ArrayList<>();
        for (JsonNode edge : graph.path("edges")) {
          if (fold.getKey().equals(edgeRef(edge))) members.add(edge);
          if (fold.getValue().equals(edgeRef(edge))) representatives.add(edge);
        }
        if (members.isEmpty()) continue;
        boolean unique = members.size() == 1 && representatives.size() == 1
            && !"binding".equals(members.get(0).path("kind").asText())
            && !"binding".equals(representatives.get(0).path("kind").asText())
            && present.contains(representatives.get(0).path("from").asText())
            && present.contains(representatives.get(0).path("to").asText())
            && scopedRepresentativeMatches(representatives.get(0), relations.get(fold.getValue()), referenceMechanisms.get(fold.getKey()));
        if (unique) foldableMembers.add(fold.getKey());
        else {
          ObjectNode problem = view.withArray("issues").addObject();
          problem.put("recordRef",fold.getKey()).put("code","SCOPED_GRAPH_PROJECTION_UNRESOLVED")
              .put("graphPath",graphPath(view, graph));
        }
      }
      for (JsonNode edge : graph.path("edges")) {
        if (preserveEdges) {
          if (!foldableMembers.contains(edgeRef(edge))) edges.add(edge.deepCopy());
          continue;
        }
        String ref = edgeRef(edge), primary = localFolds.getOrDefault(ref, ref);
        JsonNode selected = canonicalEdges.getOrDefault(primary, edge);
        if (!localFolds.containsValue(primary) || emitted.add(primary)) edges.add(selected.deepCopy());
      }
      graph.set("edges", edges);
      Set<String> incident = new HashSet<>();
      for (JsonNode edge : edges) { incident.add(edge.path("from").asText()); incident.add(edge.path("to").asText()); }
      ArrayNode nodes = view.arrayNode();
      for (JsonNode node : graph.path("nodes")) {
        String ref = id(node);
        if (observerCandidates.contains(ref) && !incident.contains(ref) && objects.containsKey(ref)
            && "OBSERVATION".equals(objects.get(ref).path("displayRole").asText())) continue;
        nodes.add(node.deepCopy());
      }
      if (graph.path("nodes").isArray()) graph.set("nodes", nodes);
      if (graph.path("nodeRefs").isArray()) {
        ArrayNode refs = view.arrayNode();
        for (JsonNode ref : graph.path("nodeRefs")) {
          String key = ref.asText();
          if (observerCandidates.contains(key) && !incident.contains(key) && objects.containsKey(key)
              && "OBSERVATION".equals(objects.get(key).path("displayRole").asText())) continue;
          refs.add(ref.deepCopy());
        }
        graph.set("nodeRefs", refs);
      }
    }
    if (Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(context.evidence.path("ruleVersion").asText())) {
      refineQuantityPresentations(view, context.evidence);
      refineRelationRoleGroups(view, context.evidence);
    }
    if ("scoped-reference-rule-v4".equals(context.evidence.path("ruleVersion").asText())) appendBusinessReadinessAssessments(view, context);
  }

  /** Reuses authenticated existing decisions; assessment never becomes a new global identity. */
  static void appendBusinessReadinessAssessments(ObjectNode view, OntologyBusinessViewImport.VerifiedScopedReferenceContext context) {
    ObjectNode report=(ObjectNode)view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion","ontology-semantic-correspondence-resolution-v7");
    ArrayNode types=report.putArray("typeScopeAssessments"),quantities=report.putArray("quantityComparability"),effects=report.putArray("effectConditions");
    Map<String,ObjectNode> objects=index(view.at("/effectiveCatalog/objects")),records=index(view.at("/effectiveCatalog/records")),relations=index(view.at("/effectiveCatalog/relations"));
    for(JsonNode scope:context.evidence.path("scopes")) {
      for(String subject:List.of("QUERY_WITHIN_TYPE","ENTITY_TYPE")) {
        boolean within="QUERY_WITHIN_TYPE".equals(subject)&&scope.path("scopeQualified").asBoolean();
        ObjectNode row=types.addObject().put("recordRef",scope.path("queryUseRef").asText()).put("leftRef",scope.path("queryUseRef").asText())
            .put("rightRef",scope.path("legacyTypeRef").asText()).put("comparisonSubject",subject).put("scopeKey",scope.path("scopeKey").asText())
            .put("decision",within?"SCOPED_APPLICABILITY_ONLY":"UNRESOLVED").put("globalTypeIdentityApplied",false)
            .put("reasonCode",within?"EXISTING_QUALIFIED_USE_WITHIN_TYPE":"TYPE_EQUIVALENCE_REVIEW_NOT_AVAILABLE");
        row.set("sourceOrigins",scope.path("typedFactOrigins").deepCopy());
        row.set("leftTypeValues",scope.path("queryTypeValues").deepCopy());row.set("rightTypeValues",scope.path("oldTypeValues").deepCopy());
        row.set("expectedLeftSha256",scope.path("expectedQueryUseSha256").deepCopy());row.set("expectedRightSha256",scope.path("expectedLegacyTypeSha256").deepCopy());
        ArrayNode members=row.putArray("memberRefs");for(JsonNode pair:scope.path("pairs"))members.add(pair.path("currentRecordRef"));
      }
    }
    for(JsonNode fact:context.evidence.path("typeMappingCandidates")) {
      String left=fact.path("leftRef").asText(),right=fact.path("rightRef").asText();JsonNode mapping=fact.path("acceptedMapping");
      boolean ready=objects.containsKey(left)&&objects.containsKey(right)&&recordHash(objects.get(left)).equals(fact.path("expectedLeftSha256").asText())
          &&recordHash(objects.get(right)).equals(fact.path("expectedRightSha256").asText())&&mapping.isObject()&&mapping.path("applied").asBoolean()
          &&left.equals(mapping.path("memberRef").asText())&&right.equals(mapping.path("representativeRef").asText())
          &&"EXACT_ORIGINAL_TARGET_AND_DECLARED_PARENT".equals(mapping.path("authority").asText())
          &&"CURRENT_CANONICAL_RECORD_V1".equals(mapping.at("/sourceAnchor/sourceKind").asText())
          &&mapping.at("/sourceAnchor/responseFingerprint").asText().matches("[a-f0-9]{64}")
          &&mapping.at("/sourceAnchor/path").asText().startsWith("/")&&recordHash(mapping).equals(fact.path("acceptedMappingSha256").asText());
      boolean found=false;for(JsonNode accepted:report.path("representations"))if(accepted.equals(mapping))found=true;ready&=found;
      ObjectNode row=types.addObject().put("recordRef",left).put("leftRef",left).put("rightRef",right).put("comparisonSubject","REPRESENTATION_IDENTITY")
          .put("decision",ready?"REUSE_ACCEPTED_MAPPING":"UNRESOLVED").put("reasonCode",ready?"EXACT_EXISTING_APPLIED_REPRESENTATION":"ACCEPTED_MAPPING_OR_PREIMAGE_NOT_AVAILABLE")
          .put("globalTypeIdentityApplied",false).put("reusedAppliedMapping",ready);
      if(ready) {row.set("sourceAnchor",mapping.path("sourceAnchor").deepCopy());row.set("acceptedMappingSha256",fact.path("acceptedMappingSha256").deepCopy());}
    }
    Map<String,String> kinds=new HashMap<>();
    for(JsonNode q:context.evidence.path("quantityCandidates"))if(q.path("originalRecord").hasNonNull("quantityKind"))kinds.put(q.path("recordRef").asText(),q.at("/originalRecord/quantityKind").asText());
    for(JsonNode q:report.path("quantityPresentations")) {
      String ref=q.path("recordRef").asText();ObjectNode raw=records.get(ref);if(raw==null)continue;
      ObjectNode shown=quantityReadingRecord(raw,report);String kind=kinds.getOrDefault(ref,raw.path("quantityKind").asText());
      if(kind.isBlank()) {Set<String> inherited=new HashSet<>();for(JsonNode operand:raw.path("operands"))if(kinds.containsKey(operand.asText()))inherited.add(kinds.get(operand.asText()));if(inherited.size()==1)kind=inherited.iterator().next();}
      boolean matched=recordHash(raw).equals(q.path("expectedRecordSha256").asText())&&!q.path("sourceRefs").isEmpty();
      ObjectNode row=quantities.addObject().put("recordRef",ref).put("state",matched?"MEASUREMENT_BASIS_MISSING":"REVIEW_REQUIRED")
          .put("quantityKind",kind.isBlank()?"UNDECLARED":kind).put("formulaSourceVerified",matched)
          .put("automaticComparabilityEnabled",false).put("semanticAdmissionChanged",false).put("unitAuthority","ORIGINAL_RESPONSE_LITERAL");
      for(String field:List.of("formula","unit","operands","owners"))if(shown.has(field))row.set(field,shown.path(field).deepCopy());
      row.set("expectedRecordSha256",q.path("expectedRecordSha256").deepCopy());row.set("sourceRefs",q.path("sourceRefs").deepCopy());row.set("sourceProvenance",q.path("sourceProvenance").deepCopy());
      ArrayNode missing=row.putArray("missingEvidence");missing.add("NORMALIZED_UNIT_AND_COMPARISON_SCOPE_NOT_VERIFIED");
      if("MONEY".equals(kind))missing.add("CURRENCY_BASIS_NOT_DECLARED");
      if(kind.isBlank())missing.add("QUANTITY_KIND_NOT_ESTABLISHED");
    }
    for(JsonNode fact:context.evidence.path("effectCandidates")) {
      String ref=fact.path("recordRef").asText();ObjectNode record=relations.get(ref);JsonNode card=fact.path("reviewedCard");
      ObjectNode row=effects.addObject().put("recordRef",ref).put("state","REVIEW_REQUIRED").put("semanticAdmissionChanged",false)
          .put("originalModelReviewState",fact.path("modelReviewState").asText()).put("currentFacetState","SOURCE_FACET_ONLY")
          .put("persistenceProven",false).put("reversalProven",false).put("completeAlgorithmVerified",false);
      row.set("expectedRecordSha256",fact.path("expectedRecordSha256").deepCopy());
      boolean ready=record!=null&&recordHash(record).equals(fact.path("expectedRecordSha256").asText())
          &&record.path("from").equals(card.path("fromRef"))&&record.path("to").equals(card.path("toRef"))
          &&availableEffectFacet(fact,"connection","connections")&&availableEffectFacet(fact,"constraints","constraints");
      if(!ready){row.put("reasonCode",fact.path("reasonCode").asText("SOURCE_OR_PREIMAGE_NOT_QUALIFIED"));continue;}
      boolean query=false,validation=false;
      for(JsonNode condition:card.path("constraints")){String kind=condition.path("kind").asText();query|=kind.startsWith("QUERY_");validation|=Set.of("ACTION_REJECTION","ACTION_PRECONDITION","WRITE_VALIDATION").contains(kind);}
      if(query&&validation){row.put("reasonCode","MIXED_OPERATION_FACETS_REQUIRE_REVIEW");continue;}
      String operation=query?"QUERY_READ":validation?"SAVE_VALIDATION":"REFERENCE_REGISTRATION";
      row.put("operation",operation).put("state","REVIEWED_FACET_AVAILABLE").put("reasonCode","EXISTING_NONEMPTY_REVIEWED_FACETS");
      row.put("actionApplicability",query&&card.path("actions").isEmpty()?"NOT_APPLICABLE":availableEffectFacet(fact,"actions","actions")?"REVIEWED_FACET_AVAILABLE":"REVIEW_REQUIRED");
      row.set("fromRef",card.path("fromRef").deepCopy());row.set("toRef",card.path("toRef").deepCopy());row.set("businessMeaning",card.path("businessMeaning").deepCopy());
      row.set("connections",card.path("connections").deepCopy());row.set("conditions",card.path("constraints").deepCopy());
      if(availableEffectFacet(fact,"actions","actions"))row.set("actions",card.path("actions").deepCopy());else row.putArray("actions");
      if(availableEffectFacet(fact,"outcomes","outcomes"))row.set("outcomes",card.path("outcomes").deepCopy());else row.putArray("outcomes");
      row.set("sourceRefs",fact.path("facetProofs").deepCopy());
      if(query){row.set("sourceQueryConditions",fact.path("sourceQueryConditions").isArray()?fact.path("sourceQueryConditions").deepCopy():view.arrayNode());row.put("querySourceCoverage",fact.path("querySourceCoverage").asText("NOT_VERIFIED"));if(fact.path("sourceStatements").isArray())row.set("sourceStatements",fact.path("sourceStatements").deepCopy());}
      else row.putArray("sourceQueryConditions");
    }
  }

  private static boolean availableEffectFacet(JsonNode fact,String block,String content) {
    return "VERIFIED".equals(fact.at("/reviewedCard/assessment/blocks/"+block+"/status").asText())
        &&fact.path("reviewedCard").path(content).isArray()&&!fact.path("reviewedCard").path(content).isEmpty()
        &&fact.path("facetProofs").path(block).isArray()&&!fact.path("facetProofs").path(block).isEmpty();
  }

  /** Selects existing single-output literals, never translates the shared explanation. */
  private static void refineQuantityPresentations(ObjectNode view, JsonNode evidence) {
    ObjectNode report=(ObjectNode)view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion","ontology-semantic-correspondence-resolution-v6");
    ArrayNode output=report.putArray("quantityPresentations");
    Map<String,ObjectNode> records=index(view.path("effectiveCatalog").path("records"));
    Map<String,Set<String>> expressions=new HashMap<>();
    for (JsonNode fact:evidence.path("quantityCandidates")) {
      JsonNode card=fact.at("/reviewedFacet/card");
      String key=quantityContextKey(card);
      if (fact.at("/sourceOutput/qualified").asBoolean() && !fact.at("/sourceOutput/expression").asText().isBlank())
        expressions.computeIfAbsent(key,ignored->new HashSet<>()).add(fact.at("/sourceOutput/expression").asText());
    }
    Set<String> seen=new HashSet<>();
    for (JsonNode fact:evidence.path("quantityCandidates")) {
      String ref=fact.path("recordRef").asText();ObjectNode record=records.get(ref);
      JsonNode card=fact.at("/reviewedFacet/card"), original=fact.path("originalRecord");
      String expression=fact.at("/sourceOutput/expression").asText();
      boolean ready=record!=null && seen.add(ref) && recordHash(record).equals(fact.path("expectedRecordSha256").asText())
          && "VERIFIED".equals(fact.at("/reviewedFacet/status").asText())
          && fact.at("/sourceOutput/qualified").asBoolean() && !fact.at("/sourceOutput/proofRefs").isEmpty();
      int matching=0;
      for (JsonNode path:card.path("fieldPaths"))
        if (Set.of(ref+".value",ref+".formula").contains(path.path("target").asText())
            && expression.equals(path.path("source").asText())) matching++;
      ready &= matching==1 && !expression.isBlank();
      if (!ready) {
        view.withArray("issues").addObject().put("recordRef",ref).put("code","QUANTITY_PRESENTATION_UNRESOLVED");continue;
      }
      if (expressions.getOrDefault(quantityContextKey(card),Set.of()).size()<2) continue;
      ObjectNode fields=record.objectNode();
      if (record.path("formula").asText().isBlank() || record.path("formula").equals(card.path("formulaExplanation"))) {
        fields.put("formula",expression);
        if (record.path("formulaLabel").asText().isBlank() || record.path("formulaLabel").equals(card.path("formulaExplanation")))
          fields.put("formulaLabel",expression);
      }
      if (original.path("unit").isTextual() && !original.path("unit").asText().isBlank()
          && record.path("unit").equals(card.path("unit")) && !record.path("unit").equals(original.path("unit")))
        fields.set("unit",original.path("unit").deepCopy());
      if (fields.isEmpty()) continue;
      ObjectNode row=output.addObject().put("recordRef",ref).put("expectedRecordSha256",recordHash(record))
          .put("authority","PROGRAM_DERIVATION").put("decision","APPLY_PRESENTATION_ONLY")
          .put("unitAuthority","ORIGINAL_RESPONSE_LITERAL").put("semanticAdmissionChanged",false);
      row.set("fieldOverrides",fields);row.set("sourceRefs",fact.at("/sourceOutput/proofRefs").deepCopy());
      ObjectNode common=row.putObject("sharedContext");
      for (String key:List.of("unit","formulaExplanation")) if (card.has(key)) common.set(key,card.path(key).deepCopy());
      if (fact.has("sourceProvenance")) row.set("sourceProvenance",fact.path("sourceProvenance").deepCopy());
    }
    if (!output.isEmpty()) {
      ObjectNode presentation=view.path("presentationData") instanceof ObjectNode p?p:view.putObject("presentationData");
      ObjectNode normalized=presentation.path("normalizedRecords") instanceof ObjectNode n?n:presentation.putObject("normalizedRecords");
      for (JsonNode item:output) {
        ObjectNode raw=records.get(item.path("recordRef").asText()),shown=quantityReadingRecord(raw,report);
        ArrayNode rows=normalized.withArray(raw.path("kind").asText());boolean found=false;
        for (int i=0;i<rows.size();i++)if(id(raw).equals(id(rows.get(i)))) {rows.set(i,shown);found=true;break;}
        if (!found)rows.add(shown);
      }
    }
  }

  /** A pure view shared by structured presentation, HTML and Markdown; canonical records stay verbatim. */
  static ObjectNode quantityReadingRecord(JsonNode original,JsonNode report) {
    ObjectNode result=((ObjectNode)original).deepCopy();JsonNode selected=null;
    for (JsonNode row:report.path("quantityPresentations"))if(id(original).equals(row.path("recordRef").asText())) {
      if(selected!=null)return result;selected=row;
    }
    if(selected==null || !recordHash(original).equals(selected.path("expectedRecordSha256").asText()))return result;
    var fields=selected.path("fieldOverrides").fields();
    while(fields.hasNext()) {
      var field=fields.next();
      if(!Set.of("formula","formulaLabel","unit").contains(field.getKey()) || !field.getValue().isTextual())return ((ObjectNode)original).deepCopy();
      result.set(field.getKey(),field.getValue().deepCopy());
    }
    return result;
  }

  /** Composes reviewed aspects by a physical role inside one graph; source records never alias. */
  private static void refineRelationRoleGroups(ObjectNode view, JsonNode evidence) {
    ObjectNode report=(ObjectNode)view.path("semanticCorrespondenceResolution");
    ArrayNode groups=report.putArray("relationRoleGroups");
    Map<String,ObjectNode> relations=index(view.path("effectiveCatalog").path("relations"));
    Map<String,JsonNode> facts=new LinkedHashMap<>();
    for (JsonNode fact:evidence.path("roleCandidates")) {
      String ref=fact.path("recordRef").asText();JsonNode record=relations.get(ref),card=fact.path("reviewedCard");
      boolean ready=record!=null && recordHash(record).equals(fact.path("expectedRecordSha256").asText())
          && record.path("from").equals(card.path("fromRef")) && record.path("to").equals(card.path("toRef"))
          && !fact.path("proofRefs").isEmpty() && !fact.path("operationWitnessRefs").isEmpty();
      for (String field:List.of("connection","constraints","actions"))
        ready &= "VERIFIED".equals(card.path("assessment").path("blocks").path(field).path("status").asText());
      if (!ready || facts.containsKey(ref)) {
        view.withArray("issues").addObject().put("recordRef",ref).put("code","ROLE_PRESENTATION_UNRESOLVED");continue;
      }
      facts.put(ref,fact);
    }
    for (ObjectNode graph:graphs(view)) {
      String path=graphPath(view,graph);Set<String> removed=new HashSet<>();List<ObjectNode> local=new ArrayList<>();
      for (JsonNode pair:report.path("operationPairDecisions")) {
        if (!pair.path("applied").asBoolean()) continue;
        String primary=pair.path("oldRecordRef").asText();JsonNode primaryFact=facts.get(primary),record=relations.get(primary);
        if (primaryFact==null || !pair.path("scopeKey").equals(primaryFact.path("scopeKey"))) continue;
        JsonNode mechanism=pair.path("referenceMechanism");List<JsonNode> representatives=new ArrayList<>();
        for (JsonNode edge:graph.path("edges")) if (primary.equals(edgeRef(edge)) && !"binding".equals(edge.path("kind").asText())
            && scopedRepresentativeMatches(edge,record,mechanism)) representatives.add(edge);
        if (representatives.size()!=1) continue;
        JsonNode representative=representatives.get(0);ObjectNode group=groups.addObject();local.add(group);
        group.put("groupKind","ROLE").put("groupId","role-view:"+recordHash(graph.textNode(path+"\0"+primary+"\0"+recordHash(mechanism))))
            .put("graphRef",path).put("primaryRef",primary).put("primaryEdgeKey",edgeKey(representative))
            .put("scopeKey",pair.path("scopeKey").asText()).put("applied",true).put("semanticEqualityClaim",false);
        group.set("referenceMechanism",mechanism.deepCopy());group.set("path",representative.path("path").deepCopy());
        ArrayNode members=group.putArray("members");roleMember(members,primaryFact,representative);
        for (var candidate:facts.entrySet()) {
          JsonNode fact=candidate.getValue(),other=relations.get(candidate.getKey());
          if (candidate.getKey().equals(primary) || !pair.path("scopeKey").equals(fact.path("scopeKey"))
              || !"REVIEWED_CANDIDATE".equals(primaryFact.path("modelReviewState").asText())
              || !primaryFact.path("modelReviewState").equals(fact.path("modelReviewState"))
              || !"field-reference".equals(other.path("relationFacet").asText())
              || !record.path("from").equals(other.path("from")) || !record.path("to").equals(other.path("to"))
              || !intersects(primaryFact.path("operationWitnessRefs"),fact.path("operationWitnessRefs"))) continue;
          List<JsonNode> matches=new ArrayList<>();
          for (JsonNode edge:graph.path("edges")) if (candidate.getKey().equals(edgeRef(edge))
              && !"binding".equals(edge.path("kind").asText())
              && representative.path("from").equals(edge.path("from")) && representative.path("to").equals(edge.path("to"))
              && representative.path("path").equals(edge.path("path")) && scopedRepresentativeMatches(edge,other,mechanism)) matches.add(edge);
          if (matches.size()!=1 || removed.contains(edgeKey(matches.get(0)))) continue;
          roleMember(members,fact,matches.get(0));removed.add(edgeKey(matches.get(0)));
        }
      }
      for (JsonNode fact:facts.values()) {
        JsonNode card=fact.path("reviewedCard");ArrayNode affected=view.arrayNode();
        for (ObjectNode group:local) {
          JsonNode primary=facts.get(group.path("primaryRef").asText());
          if (!primary.path("scopeKey").equals(fact.path("scopeKey"))
              || !primary.at("/reviewedCard/fromRef").equals(card.path("fromRef"))
              || !primary.at("/reviewedCard/toRef").equals(card.path("toRef"))
              || !intersects(primary.path("operationWitnessRefs"),fact.path("operationWitnessRefs"))) continue;
          for (JsonNode c:card.path("connections")) if (connectionMatches(c,group.path("referenceMechanism"))) {
            affected.add(group.path("groupId"));break;
          }
        }
        if (affected.size()<2 || card.path("constraints").isEmpty()) continue;
        ObjectNode shared=groups.addObject().put("groupKind","SHARED_CONSTRAINT")
            .put("groupId","constraint-view:"+recordHash(view.textNode(path+"\0"+fact.path("recordRef").asText())))
            .put("graphRef",path).put("recordRef",fact.path("recordRef").asText())
            .put("modelReviewState",fact.path("modelReviewState").asText()).put("projectionState","SOURCE_FACET_ONLY")
            .put("semanticAdmissionChanged",false);
        shared.set("roleGroupRefs",affected);shared.set("constraints",card.path("constraints").deepCopy());shared.set("sourceRefs",fact.path("proofRefs").deepCopy());
      }
      if (!removed.isEmpty()) {
        ArrayNode edges=view.arrayNode();for(JsonNode edge:graph.path("edges"))if(!removed.contains(edgeKey(edge)))edges.add(edge.deepCopy());graph.set("edges",edges);
      }
    }
  }

  private static boolean connectionMatches(JsonNode connection, JsonNode mechanism) {
    return mechanism.path("holderField").asText().equals(OntologyBusinessViewImport.technicalLeaf(connection.path("source").asText()))
        && mechanism.path("targetField").asText().equals(OntologyBusinessViewImport.technicalLeaf(connection.path("target").asText()));
  }

  private static boolean intersects(JsonNode left, JsonNode right) {
    for(JsonNode a:left)for(JsonNode b:right)if(a.equals(b))return true;return false;
  }

  private static String edgeKey(JsonNode edge) { return edge.path("id").asText(edge.path("key").asText()); }

  private static void roleMember(ArrayNode members, JsonNode fact, JsonNode edge) {
    ObjectNode member=members.addObject().put("recordRef",fact.path("recordRef").asText()).put("edgeKey",edgeKey(edge))
        .put("modelReviewState",fact.path("modelReviewState").asText());
    member.set("connections",edge.path("fieldConnections").deepCopy());member.set("sourceRefs",fact.path("proofRefs").deepCopy());
    ObjectNode original=member.putObject("operationFacet");
    for(String field:List.of("businessMeaning","connections","constraints","conditions","actions","outcomes"))
      if(fact.path("reviewedCard").has(field))original.set(field,fact.path("reviewedCard").path(field).deepCopy());
  }

  /** Matches a saved expression inside exactly one supported SQL projection, using the existing parser. */
  static boolean hasUniqueSourceOutput(String body,String expression) {
    if(!body.stripLeading().startsWith("<select"))return false;
    try {
      Element root=MapperXmlResourceView.parseSavedRawSource(body).getDocumentElement();
      if(root.getElementsByTagName("include").getLength()>0 || root.getElementsByTagName("choose").getLength()>0)return false;
      StringBuilder sql=new StringBuilder();for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling())
        if(n.getNodeType()==Node.TEXT_NODE || n.getNodeType()==Node.CDATA_SECTION_NODE)sql.append(n.getTextContent()).append(' ');
      PlainSelect select=((Select)CCJSqlParserUtil.parse(sql.toString().replaceAll("#\\{[^}]+}","?"))).getPlainSelect();
      String expected=CCJSqlParserUtil.parseExpression(expression).toString().replaceAll("\\s+","").toLowerCase(java.util.Locale.ROOT);
      int matches=0;for(var item:select.getSelectItems())if(containsSqlOutput(item.getExpression(),expected))matches++;
      return matches==1;
    } catch(Exception unsupported) {return false;}
  }

  private static boolean containsSqlOutput(net.sf.jsqlparser.expression.Expression expression,String expected) {
    if(expression.toString().replaceAll("\\s+","").toLowerCase(java.util.Locale.ROOT).equals(expected))return true;
    if(expression instanceof net.sf.jsqlparser.expression.Function function && function.getParameters()!=null)
      for(var parameter:function.getParameters())if(containsSqlOutput(parameter,expected))return true;
    return false;
  }

  private static String quantityContextKey(JsonNode card) {
    return card.path("decisionBasis").toString()+"\0"+card.path("unit").asText()+"\0"+card.path("formulaExplanation").asText();
  }

  private static String recordHash(JsonNode record) {
    return OntologyRefinementImport.sha256(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(record).copyToByteArray());
  }

  private static String graphPath(ObjectNode view, ObjectNode graph) {
    if (graph == view.at("/effectiveCatalog/overviewGraph")) return "/effectiveCatalog/overviewGraph";
    for (String kind : List.of("scopes", "scenarios")) {
      int position = 0;
      for (JsonNode scope : view.path("effectiveCatalog").path(kind)) {
        if (scope.path("view").path("graph") == graph) return "/effectiveCatalog/"+kind+"/"+position+"/view/graph";
        position++;
      }
    }
    throw new IllegalArgumentException("unregistered graph");
  }

  private static boolean scopedRepresentativeMatches(JsonNode edge, JsonNode record, JsonNode mechanism) {
    if (record == null || mechanism == null || !edge.path("to").equals(record.path("to"))) return false;
    String holder = record.path("from").asText();
    boolean fromMatches = holder.equals(edge.path("from").asText())
        || holder.equals(edge.path("referenceFrom").asText()) || holder.equals(edge.path("originalFrom").asText());
    for (JsonNode step : edge.path("path")) if (holder.equals(step.asText())) fromMatches = true;
    if (!fromMatches) return false;
    for (JsonNode connection : edge.path("fieldConnections"))
      if (mechanism.path("holderField").asText().equals(OntologyBusinessViewImport.technicalLeaf(connection.path("source").asText()))
          && mechanism.path("targetField").asText().equals(OntologyBusinessViewImport.technicalLeaf(connection.path("target").asText()))) return true;
    return false;
  }

  /** Recipe v6 consumes authenticated existing proposals; canonical records are never collapsed. */
  static void resolveProtected(ObjectNode view, ObjectNode projection, ObjectNode packet, ObjectNode response,
      OntologyBusinessViewImport.VerifiedCorrespondenceContext context) {
    resolve(view, projection, packet, response);
    ObjectNode report = (ObjectNode) view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v2");
    report.put("claim", "Qualified existing scoped decisions affect display only; source records, operation conditions and formal admission remain separate.");
    ArrayNode mappings = report.putArray("recordCorrespondences"), groups = report.putArray("displayGroups");
    ArrayNode decisions = report.putArray("adoptionReceipts"), parents = report.putArray("sharedParentChecks");
    Map<String, String> keys = sourceKeys(view);
    Map<String, ObjectNode> relations = index(view.path("effectiveCatalog").path("relations"));
    Map<String, ObjectNode> checks = new LinkedHashMap<>();
    Map<String, String> parentAliases = new LinkedHashMap<>();
    for (JsonNode alias : report.path("representations")) if (alias.path("applied").asBoolean())
      parentAliases.put(alias.path("memberRef").asText(), alias.path("representativeRef").asText());
    for (JsonNode parent : report.path("parentComparisons")) if (parent instanceof ObjectNode row) {
      List<String> parentSources = new ArrayList<>();
      for (JsonNode target : packet.path("currentTargets"))
        if (row.path("recordRef").asText().equals(keys.get(target.path("currentRecord").path("key").asText())))
          for (ObjectNode unit : qualifiedUnits(target, packet))
            if (unit.path("text").asText().stripLeading().startsWith("<select"))
              parentSources.add(unit.path("sourceFileSha256").asText() + ":" + unit.path("sourceStartOffsetUtf16") + ":" + unit.path("textSha256"));
      String parentRef = parentAliases.getOrDefault(row.path("currentParentRef").asText(), row.path("currentParentRef").asText());
      row.put("comparisonParentRef", parentRef);
      String identity = parentRef + "\0" + row.path("legacyParentRef").asText() + "\0" + parentSources;
      String checkId = "parent-check:" + OntologyRefinementImport.sha256(identity.getBytes(StandardCharsets.UTF_8));
      ObjectNode check = checks.get(checkId);
      if (check == null) {
        check = parents.addObject().put("id", checkId).put("currentParentRef", parentRef)
            .put("legacyParentRef", row.path("legacyParentRef").asText()).put("decision", "UNRESOLVED")
            .put("reasonCode", "BUSINESS_TYPE_SCOPE_NOT_VERIFIED");
        String legacy = row.path("legacyParentRef").asText();
        if (legacy.startsWith("priorView/") && legacy.substring(10).equals(row.path("currentParentRef").asText()))
          check.put("decision", "SAME").put("reasonCode", "ALREADY_BOUND_EXACT_PARENT_REFERENCE");
        check.putArray("memberRefs"); checks.put(checkId, check);
      }
      ((ArrayNode) check.path("memberRefs")).add(row.path("recordRef").asText());
      row.put("sharedCheckRef", checkId).put("decision", check.path("decision").asText())
          .put("reasonCode", check.path("reasonCode").asText()).put("applied", "SAME".equals(check.path("decision").asText()));
    }
    Map<String, String> folds = new LinkedHashMap<>();
    for (JsonNode value : context.records) {
      ObjectNode source = (ObjectNode) value;
      ObjectNode mapping = mappings.addObject();
      for (String field : List.of("target", "qualified", "reasonCode", "legacyReference", "oldRecordRef", "recordProvenance", "witness"))
        if (source.has(field)) mapping.set(field, source.get(field).deepCopy());
      String ref = keys.getOrDefault(source.path("currentKey").asText(), "");
      mapping.put("currentRecordRef", ref);
      ObjectNode main = null;
      for (JsonNode item : report.path("relationComparisons"))
        if (ref.equals(item.path("recordRef").asText())) main = (ObjectNode) item;
      if (main == null) continue;
      ObjectNode fresh = relations.get(ref), old = relations.get(source.path("oldRecordRef").asText());
      String reason = source.path("reasonCode").asText(); boolean apply = false;
      if (source.path("qualified").asBoolean() && fresh != null && old != null) {
        boolean bound = fresh.path("from").equals(old.path("from")) && fresh.path("to").equals(old.path("to"))
            && !fresh.path("from").asText().startsWith("current:") && !fresh.path("to").asText().startsWith("current:")
            && !id(fresh).equals(id(old)) && "ENTITY_WRITE".equals(fresh.path("operation").asText())
            && legacySignature(old).equals(source.path("oldSignature"));
        if (bound) { apply = true; reason = "QUALIFIED_EXISTING_SCOPED_OPERATION_PROPOSAL"; }
        else reason = "ENDPOINT_OR_OLD_RECORD_PREIMAGE_MISMATCH";
      }
      main.put("reasonCode", reason).put("applied", apply).put("decision", apply ? "SAME" : "UNRESOLVED")
          .put("comparisonSubject", "SCOPED_OPERATION");
      main.put("reviewState", apply ? "EXISTING_MODEL_PROPOSAL_SOURCE_QUALIFIED" : "NEEDS_REVIEW");
      decisions.addObject().put("recordRef", ref).put("status", apply ? "APPLIED_VIEW_ONLY" : "NOT_APPLIED")
          .put("reasonCode", reason).put("formalAdmissionChanged", false);
      if (!apply) continue;
      String oldId = id(old);
      ObjectNode group = groups.addObject().put("id", "operation-group:" + OntologyRefinementImport.sha256(
          (ref + "\0" + oldId + "\0" + source.path("witness")).getBytes(StandardCharsets.UTF_8)))
          .put("primaryRef", ref).put("subject", "SCOPED_OPERATION").put("scope", "THIS_TARGET_ONLY")
          .put("applied", true).put("conditionsEquivalentClaim", false);
      group.putArray("memberRefs").add(ref).add(oldId);
      ArrayNode observations = group.putArray("operationObservations");
      observations.addObject().put("recordRef", ref).put("operation", fresh.path("operation").asText())
          .set("conditions", fresh.path("conditions").deepCopy());
      observations.addObject().put("recordRef", oldId).put("operation", "LEGACY_OPERATION_CONTEXT")
          .set("conditions", source.path("oldConditionObservations").deepCopy());
      group.set("witness", source.path("witness").deepCopy());
      folds.put(oldId, ref);
    }
    Map<String, ObjectNode> primaryEdges = new LinkedHashMap<>();
    for (ObjectNode graph : graphs(view)) for (JsonNode edge : graph.path("edges"))
      if (edge instanceof ObjectNode row) primaryEdges.putIfAbsent(edgeRef(row), row);
    for (ObjectNode graph : graphs(view)) if (graph.path("edges").isArray()) {
      ArrayNode edges = view.arrayNode(); Set<String> seen = new HashSet<>();
      for (JsonNode edge : graph.path("edges")) {
        String old = edgeRef(edge), primary = folds.getOrDefault(old, old);
        JsonNode emitted = old.equals(primary) ? edge : primaryEdges.get(primary);
        if (emitted == null) { edges.add(edge.deepCopy()); continue; }
        if (seen.add(primary) || !folds.containsValue(primary)) edges.add(emitted.deepCopy());
      }
      graph.set("edges", edges);
    }
  }

  private static String edgeRef(JsonNode edge) { return edge.path("relationKey").asText(edge.path("recordRef").asText()); }

  /** Adds independent source receipts without treating a source match as scope or operation SAME. */
  static void applyIndependentSourceQualification(ObjectNode view,
      OntologyBusinessViewImport.VerifiedCorrespondenceContext context) {
    ObjectNode report = (ObjectNode) view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v3");
    report.put("claim", "Independent source verification, parent scope, operation comparison and display adoption are separate.");
    Map<String,ObjectNode> records = index(view.path("effectiveCatalog").path("relations"));
    ArrayNode mappings = (ArrayNode) report.path("recordCorrespondences");
    for (JsonNode source : context.records) {
      ObjectNode qualification = view.objectNode();
      qualification.set("old", source.path("oldSource").deepCopy());
      qualification.set("current", source.path("currentSource").deepCopy());
      ObjectNode mapping = mappings.addObject();
      for (String key : List.of("target", "currentRecordRef", "oldRecordRef", "legacyReference"))
        if (source.has(key)) mapping.set(key, source.path(key).deepCopy());
      mapping.set("sourceQualification", qualification);
      mapping.put("qualified", false).put("reasonCode", "SOURCE_QUALIFICATION_IS_NOT_OPERATION_ADOPTION");
      for (JsonNode value : report.path("relationComparisons")) {
        if (!(value instanceof ObjectNode comparison)
            || !comparison.path("recordRef").equals(source.path("currentRecordRef"))) continue;
        for (JsonNode item : comparison.path("candidateComparisons")) {
          if (!(item instanceof ObjectNode candidate) || !candidate.path("recordRef").equals(source.path("oldRecordRef"))) continue;
          candidate.set("sourceQualification", qualification.deepCopy());
          candidate.put("comparisonSubject", "REFERENCE_FACT");
          boolean ready = "VERIFIED".equals(source.path("oldSource").path("state").asText())
              && "VERIFIED".equals(source.path("currentSource").path("state").asText());
          if (!candidate.path("applied").asBoolean()
              && Set.of("", "UNRESOLVED").contains(candidate.path("decision").asText())) {
            candidate.put("decision", "UNRESOLVED").put("applied", false)
                .put("reasonCode", ready ? "SOURCE_COMPLETE_BUSINESS_SCOPE_NOT_PROVEN" : "SOURCE_CHAIN_INCOMPLETE");
          }
          ArrayNode observations = candidate.putArray("operationObservations");
          for (String ref : List.of(source.path("currentRecordRef").asText(), source.path("oldRecordRef").asText())) {
            ObjectNode record = records.get(ref);
            if (record == null) continue;
            ObjectNode observation = observations.addObject().put("recordRef", ref)
                .put("operation", record.path("operation").asText("LEGACY_REFERENCE_OBSERVATION"));
            for (String field : List.of("conditions", "connections", "actions", "outcomes", "referenceDirection", "businessDirection"))
              if (record.has(field)) observation.set(field, record.path(field).deepCopy());
          }
        }
      }
    }
    for (JsonNode value : report.path("sharedParentChecks")) if (value instanceof ObjectNode check) {
      if ("UNRESOLVED".equals(check.path("decision").asText()))
        check.put("reasonCode", "BUSINESS_TYPE_SCOPE_NOT_VERIFIED").put("sourceVerificationImpliesSameScope", false);
    }
  }

  /** Exact lineage projection of the OLD record only, not a semantic comparison of new prose. */
  static ObjectNode legacySignature(JsonNode record) {
    ObjectNode result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    for (String field : List.of("from", "to", "meaning")) result.set(field, record.path(field).deepCopy());
    ArrayNode conditions = result.putArray("conditions");
    for (JsonNode condition : record.path("conditions"))
      conditions.add(condition.isTextual() ? condition.asText() : condition.path("when").asText());
    return result;
  }

  /** v8 connects authenticated reviewed facets; type coverage never follows from field equality. */
  static void applyScopedSourceRecovery(ObjectNode view,
      OntologyBusinessViewImport.VerifiedCorrespondenceContext context, ObjectNode packet) {
    applyScopedSourceRecovery(view, context, packet, true);
  }

  static void applyScopedSourceRecovery(ObjectNode view,
      OntologyBusinessViewImport.VerifiedCorrespondenceContext context, ObjectNode packet, boolean historicalWitnesses) {
    ObjectNode report = (ObjectNode) view.path("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v4");
    report.put("claim", "Original-model support, sealed source-review facets, query coverage and adoption remain separate.");
    for (JsonNode source : context.records) {
      for (JsonNode value : report.path("recordCorrespondences")) {
        if (!(value instanceof ObjectNode row)
            || !row.path("currentRecordRef").equals(source.path("currentRecordRef"))
            || !row.path("oldRecordRef").equals(source.path("oldRecordRef")) || !row.has("sourceQualification")) continue;
        ((ObjectNode) row.path("sourceQualification")).set("reviewed", source.path("reviewedSource").deepCopy());
        row.put("reviewedSourceDoesNotRewriteOriginal", true);
      }
      for (JsonNode value : report.path("relationComparisons")) {
        if (!value.path("recordRef").equals(source.path("currentRecordRef"))) continue;
        for (JsonNode item : value.path("candidateComparisons")) {
          if (!(item instanceof ObjectNode candidate) || !candidate.path("recordRef").equals(source.path("oldRecordRef"))) continue;
          ObjectNode qualification = (ObjectNode) candidate.path("sourceQualification");
          qualification.set("reviewed", source.path("reviewedSource").deepCopy());
          candidate.put("reviewedSourceFacet", source.path("reviewedSource").path("facet").asText());
          if ("VERIFIED".equals(source.path("reviewedSource").path("state").asText())
              && "UNRESOLVED".equals(candidate.path("decision").asText()) && !candidate.path("applied").asBoolean())
            candidate.put("reasonCode", "REVIEWED_CONNECTION_SOURCE_COMPLETE_SCOPE_NOT_PROVEN");
        }
      }
    }
    ArrayNode scopes = report.putArray("scopeAssessments");
    Set<String> seen = new HashSet<>();
    Map<String, ObjectNode> sharedScopes = new LinkedHashMap<>();
    for (JsonNode target : packet.path("currentTargets")) {
      String key = target.path("currentRecord").path("key").asText();
      if (!seen.add(key)) throw new IllegalArgumentException("duplicate scope target");
      String relationRef = sourceKeys(view).get(key);
      ObjectNode currentRelation = index(view.path("effectiveCatalog").path("relations")).get(relationRef);
      if (currentRelation != null && !"QUERY".equals(currentRelation.path("operation").asText())) continue;
      ObjectNode scope = scopes.addObject().put("target", target.path("target").asText())
          .put("comparisonSubject", "QUERY_COVERAGE_OF_KNOWN_BUSINESS_TYPE")
          .put("entityIdentityDecision", "UNRESOLVED").put("coverageDecision", "NOT_VERIFIED")
          .put("reasonCode", "STRUCTURED_CROSS_SOURCE_TYPE_SCOPE_NOT_AVAILABLE")
          .put("applied", false).put("conditionsEquivalentClaim", false)
          .put("savedRecordsSubsetOfQueryResultsClaim", false);
      ArrayNode evidence = scope.putArray("currentSourceProofRefs");
      for (ObjectNode unit : qualifiedUnits(target, packet)) evidence.add(unit.path("proofId").asText());
      scope.set("currentOperationConditions", target.path("currentRecord").path("conditions").deepCopy());
      ArrayNode filters = scope.putArray("locatedQueryFilters");
      for (ObjectNode unit : qualifiedUnits(target, packet)) {
        if (!unit.path("text").asText().stripLeading().startsWith("<select")) continue;
        try { locatedQueryFilters(unit, filters); }
        catch (IllegalArgumentException unsupported) {
          scope.put("queryFilterCompleteness", "NOT_VERIFIED");
        }
      }
      ArrayNode types = scope.putArray("currentTypeObservations");
      Set<String> parentIds = new HashSet<>();
      Map<String, String> sourceKeys = sourceKeys(view);
      Map<String, ObjectNode> objects = index(view.path("effectiveCatalog").path("objects"));
      if (historicalWitnesses) for (JsonNode check : report.path("sharedParentChecks"))
        for (JsonNode member : check.path("memberRefs"))
          if (member.isTextual() && member.asText().equals(relationRef)
              && objects.containsKey(check.path("currentParentRef").asText()))
            parentIds.add(check.path("currentParentRef").asText());
      for (JsonNode endpoint : target.path("endpointRefs")) {
        ObjectNode child = objects.get(sourceKeys.get(endpoint.path("actualReference").asText()));
        if (child != null && child.path("contentParent").isTextual()) parentIds.add(child.path("contentParent").asText());
      }
      for (JsonNode parent : packet.path("actualCurrentEndpointContentParents")) {
        JsonNode definition = parent.path("definition");
        if (!parentIds.contains(sourceKeys.get(definition.path("key").asText()))) continue;
        ObjectNode observed = types.addObject();
        observed.put("reference", sourceKeys.get(definition.path("key").asText()));
        observed.set("definitionSha256", parent.path("definitionSha256").deepCopy());
        observed.put("authority", "EXISTING_CURRENT_MODEL_TYPE_OBSERVATION");
        ArrayNode conditions = observed.putArray("typeConditions");
        for (JsonNode condition : definition.path("record").path("conditions")) {
          if (!"TYPE_FILTER".equals(condition.path("kind").asText())) continue;
          ObjectNode observedCondition = conditions.addObject();
          for (String field : List.of("kind", "when", "meaning", "operationScope"))
            if (condition.has(field)) observedCondition.set(field, condition.get(field).deepCopy());
        }
      }
      // Retain the exact declarations as observations, not a parser's interpretation of prose.
      scope.put("scopeEvidenceMaturity", "SOURCE_BACKED_OBSERVATIONS_NOT_TYPE_EQUIVALENCE");
      ArrayNode legacyTypes = scope.putArray("legacyTypeObservations");
      for (JsonNode check : report.path("sharedParentChecks")) {
        if (!parentIds.contains(check.path("currentParentRef").asText())) continue;
        String oldParent = check.path("legacyParentRef").asText();
        if (!oldParent.startsWith("priorView/")) continue;
        ObjectNode old = objects.get(oldParent.substring("priorView/".length()));
        if (old == null) continue;
        ObjectNode observation = legacyTypes.addObject().put("reference", id(old))
            .put("authority", "EXISTING_LEGACY_TYPE_OBSERVATION_NOT_NEW_REVIEW");
        for (String field : List.of("name", "meaning", "role"))
          if (old.has(field)) observation.set(field, old.get(field).deepCopy());
      }
      String basis = evidence.isEmpty() ? key : evidence + "\0" + types + "\0" + legacyTypes + "\0" + scope.path("currentOperationConditions");
      ObjectNode previous = sharedScopes.putIfAbsent(basis, scope);
      if (previous == null) {
        scope.putArray("memberRefs").add(relationRef == null ? key : relationRef);
      } else {
        ((ArrayNode)previous.path("memberRefs")).add(relationRef == null ? key : relationRef);
        scopes.remove(scopes.size() - 1);
      }
    }
  }

  /** Recipe v5: qualified representation navigation and comparison; never global semantic SAME. */
  static void resolve(ObjectNode view, ObjectNode projection, ObjectNode packet, ObjectNode response) {
    complete(view, projection, packet);
    ObjectNode report = view.putObject("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v1");
    report.put("claim", "BOUNDED_COMPARISON_NOT_GLOBAL_ADOPTION");
    ArrayNode representations = report.putArray("representations");
    ArrayNode parents = report.putArray("parentComparisons");
    ArrayNode comparisons = report.putArray("relationComparisons");
    ArrayNode properties = report.putArray("propertyGroups");
    Map<String, String> keys = sourceKeys(view);
    Map<String, ObjectNode> dependencies = new LinkedHashMap<>();
    for (JsonNode dependency : projection.path("protectedDependencies"))
      if (dependency instanceof ObjectNode object) dependencies.put(object.path("key").asText(), object);
    Set<String> acceptedEndpointDefinitions = new HashSet<>();
    Map<String, ObjectNode> relationsById = index(view.path("effectiveCatalog").path("relations"));
    for (JsonNode target : packet.path("currentTargets")) {
      JsonNode original = target.path("currentRecord");
      JsonNode effective = relationsById.get(keys.get(original.path("key").asText()));
      if (effective == null) continue;
      for (String end : List.of("from", "to")) {
        String bound = effective.path(end).asText();
        if (!bound.isBlank() && !bound.startsWith("current:") && original.path(end).isTextual())
          acceptedEndpointDefinitions.add(original.path(end).asText());
      }
    }
    Map<String, String> aliases = representationAliases(dependencies, packet, keys,
        acceptedEndpointDefinitions, representations);
    projectRepresentations(view, aliases);
    classifyQueryControls(view, packet, keys);
    propertyObservations(view, packet, keys, properties);

    Map<String, ObjectNode> currentRelations = index(view.path("effectiveCatalog").path("relations"));
    for (JsonNode target : packet.path("currentTargets")) {
      String targetKey = target.path("target").asText();
      String recordRef = keys.getOrDefault(target.path("currentRecord").path("key").asText(), "");
      JsonNode proposal = response.path("byTarget").path(targetKey);
      if ("CONTENT_OF_PARENT".equals(proposal.path("fromBinding").path("decision").asText())) {
        ObjectNode row = parents.addObject();
        row.put("recordRef", recordRef);
        row.put("legacyParentRef", proposal.path("fromBinding").path("legacyParentRef").asText());
        row.put("decision", "UNRESOLVED"); row.put("reviewState", "NEEDS_REVIEW");
        row.put("reasonCode", "CROSS_SOURCE_TYPE_SCOPE_NOT_PROVEN"); row.put("applied", false);
        JsonNode relation = currentRelations.get(recordRef);
        if (relation != null) {
          ObjectNode child = index(view.path("effectiveCatalog").path("objects")).get(relation.path("from").asText());
          if (child != null && child.path("contentParent").isTextual())
            row.put("currentParentRef", aliases.getOrDefault(child.path("contentParent").asText(), child.path("contentParent").asText()));
        }
      }
      ObjectNode row = comparisons.addObject(); row.put("recordRef", recordRef);
      row.put("decision", "UNRESOLVED"); row.put("reviewState", "NEEDS_REVIEW"); row.put("applied", false);
      row.put("reasonCode", "NO_QUALIFIED_EQUIVALENCE_DECISION");
      JsonNode originalProposal = proposal.path("oldObservation");
      if (originalProposal.path("decision").isTextual()) row.set("originalProposal", originalProposal.path("decision").deepCopy());
      if (originalProposal.path("legacyObservationRef").isTextual()) row.set("originalLegacyRef", originalProposal.path("legacyObservationRef").deepCopy());
      ArrayNode candidates = row.putArray("candidateComparisons");
      for (JsonNode candidate : view.path("semanticRelationCompletion").path("comparisonCandidates")) {
        if (!recordRef.equals(candidate.path("currentRecordRef").asText())) continue;
        ObjectNode item = candidates.addObject(); item.set("recordRef", candidate.path("recordRef").deepCopy());
        item.set("matchFields", candidate.path("matchFields").deepCopy());
        item.put("decision", "UNRESOLVED"); item.put("applied", false);
        String facet = candidate.path("record").path("relationFacet").asText();
        JsonNode current = currentRelations.get(recordRef);
        String compared = current == null ? "UNRESOLVED" : compareRecordedRelations(current, candidate.path("record"));
        if (!"UNRESOLVED".equals(compared)) {
          item.put("decision", compared);
          item.put("reasonCode", "DIFFERENT".equals(compared) ? "ACCEPTED_ENDPOINT_CONFLICT" : "EXACT_REVIEWED_RECORDED_SCOPE");
        } else if (current != null && "QUERY".equals(current.path("operation").asText())
            && "field-reference".equals(facet)) {
          item.put("mechanismComparison", "READS_REFERENCE_DESCRIBED_BY_OLD_RECORD");
          item.put("reasonCode", "COMPLEMENTARY_OBSERVATION_REQUIRES_SCOPE_REVIEW");
        } else item.put("reasonCode", "CONDITIONS_AND_SOURCE_IDENTITY_REQUIRE_REVIEW");
      }
    }
  }

  private static Map<String, String> sourceKeys(ObjectNode view) {
    Map<String, String> keys = new LinkedHashMap<>(); Set<String> ambiguous = new HashSet<>();
    for (JsonNode member : view.path("memberEvidence")) {
      String source = member.path("originalRecord").path("key").asText(), id = member.path("id").asText();
      if (source.isBlank() || id.isBlank()) continue;
      String prior = keys.putIfAbsent(source, id);
      if (prior != null && !prior.equals(id)) ambiguous.add(source);
    }
    ambiguous.forEach(keys::remove);
    return keys;
  }

  private static String anchor(JsonNode node) {
    List<String> parts = new ArrayList<>();
    for (String field : List.of("sourceKind", "taskRef", "responseFingerprint", "category", "path")) {
      if (!node.path(field).isTextual() || node.path(field).asText().isBlank()) return "";
      parts.add(node.path(field).asText());
    }
    return String.join("\0", parts);
  }

  private static Map<String, String> representationAliases(Map<String, ObjectNode> dependencies,
      ObjectNode packet, Map<String, String> keys, Set<String> acceptedEndpoints, ArrayNode receipts) {
    Map<String, Set<String>> originals = new LinkedHashMap<>();
    for (JsonNode item : packet.path("actualCurrentObjectDefinitions")) {
      JsonNode definition = item.path("definition");
      String child = definition.path("key").asText();
      ObjectNode saved = dependencies.get(child);
      if (saved == null) continue;
      for (JsonNode facet : definition.path("sourceFacets")) {
        if (!anchor(facet).isBlank()) originals.computeIfAbsent(anchor(facet), ignored -> new LinkedHashSet<>()).add(child);
        JsonNode parent = definition.path("record").path("parentEntity");
        String parentKey = saved.path("parentRef").asText();
        if (!"RESOLVED".equals(parent.path("state").asText()) || !dependencies.containsKey(parentKey)
            || !(facet instanceof ObjectNode raw) || !parent.path("ref").path("path").isTextual()
            || !facet.path("taskRef").equals(parent.path("ref").path("taskRef"))) continue;
        ObjectNode parentAnchor = raw.deepCopy();
        parentAnchor.set("path", parent.path("ref").path("path").deepCopy());
        parentAnchor.set("category", parent.path("ref").path("category").deepCopy());
        if (!anchor(parentAnchor).isBlank()) originals.computeIfAbsent(anchor(parentAnchor), ignored -> new LinkedHashSet<>()).add(parentKey);
      }
    }
    Map<String, List<String>> interpretations = new LinkedHashMap<>();
    for (var entry : dependencies.entrySet()) {
      ObjectNode record = entry.getValue(); String key = anchor(record.path("targetRef"));
      // A repair target is shared by newly introduced child definitions; it is not their identity.
      if (key.isBlank() || acceptedEndpoints.contains(entry.getKey())
          || !"SOURCE_REVIEWED".equals(record.path("sourceReviewState").asText())
          || record.path("documentRef").isTextual() || record.path("parentRef").isTextual()
          || "DETAIL".equals(record.path("role").asText())) continue;
      interpretations.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry.getKey());
    }
    Map<String, String> aliases = new LinkedHashMap<>();
    for (var entry : interpretations.entrySet()) {
      Set<String> raw = originals.getOrDefault(entry.getKey(), Set.of());
      if (entry.getValue().size() != 1 || raw.size() != 1) continue;
      String original = raw.iterator().next(), interpreted = entry.getValue().get(0);
      ObjectNode source = dependencies.get(original);
      if (source == null || source.path("parentRef").isTextual() || source.path("documentRef").isTextual()
          || "DETAIL".equals(source.path("role").asText())) continue;
      String member = keys.get(original), representative = keys.get(interpreted);
      if (member == null || representative == null || member.equals(representative)) continue;
      aliases.put(member, representative);
      ObjectNode receipt = receipts.addObject(); receipt.put("memberRef", member); receipt.put("representativeRef", representative);
      receipt.put("decision", "SAME_REPRESENTATION"); receipt.put("applied", true);
      receipt.put("authority", "EXACT_ORIGINAL_TARGET_AND_DECLARED_PARENT");
      receipt.set("sourceAnchor", dependencies.get(interpreted).path("targetRef").deepCopy());
      receipt.put("semanticTypeEqualityClaim", false);
    }
    return aliases;
  }

  private static List<ObjectNode> graphs(ObjectNode view) {
    List<ObjectNode> graphs = new ArrayList<>(); JsonNode effective = view.path("effectiveCatalog");
    if (effective.path("overviewGraph") instanceof ObjectNode graph) graphs.add(graph);
    for (String category : List.of("scopes", "scenarios"))
      for (JsonNode scope : effective.path(category)) if (scope.path("view").path("graph") instanceof ObjectNode graph) graphs.add(graph);
    return graphs;
  }

  private static void projectRepresentations(ObjectNode view, Map<String, String> aliases) {
    Map<String, ObjectNode> objects = index(view.path("effectiveCatalog").path("objects"));
    Map<String, ObjectNode> relations = index(view.path("effectiveCatalog").path("relations"));
    for (ObjectNode graph : graphs(view)) {
      Map<String, String> folded = new LinkedHashMap<>();
      for (JsonNode edge : graph.path("edges")) if (edge instanceof ObjectNode row) {
        String ref = row.path("relationKey").asText(row.path("recordRef").asText());
        ObjectNode relation = relations.get(ref);
        if (ref.startsWith("current:") && relation != null) {
          String child = relation.path("from").asText(); ObjectNode definition = objects.get(child);
          String parent = definition == null ? "" : definition.path("contentParent").asText();
          if (objects.containsKey(parent)) { row.put("from", parent); row.put("lineRef", child); folded.put(child, parent); }
        }
        for (String end : List.of("from", "to")) {
          String value = row.path(end).asText();
          if (aliases.containsKey(value)) { row.put(end, aliases.get(value)); row.put("representation" + end, value); }
        }
      }
      if (graph.path("nodes").isArray()) {
        Map<String, JsonNode> nodes = new LinkedHashMap<>();
        Set<String> used = new HashSet<>();
        for (JsonNode edge : graph.path("edges")) { used.add(edge.path("from").asText()); used.add(edge.path("to").asText()); }
        for (JsonNode node : graph.path("nodes")) {
          ObjectNode original = objects.get(id(node));
          if (original != null && original.path("contentParent").isTextual() && !used.contains(id(node))) continue;
          String target = aliases.getOrDefault(id(node), id(node));
          JsonNode displayed = node;
          if (!target.equals(id(node)) && objects.containsKey(target)) {
            ObjectNode replacement = ((ObjectNode) node).deepCopy();
            replacement.put("key", target); if (replacement.has("id")) replacement.put("id", target);
            for (String field : List.of("name", "title", "label", "meaning", "kind"))
              if (objects.get(target).has(field)) replacement.set(field, objects.get(target).get(field).deepCopy());
            displayed = replacement;
          }
          if (displayed != null) nodes.putIfAbsent(target, displayed);
        }
        for (String ref : used) if (!nodes.containsKey(ref) && objects.containsKey(ref)) {
          ObjectNode node = view.objectNode().put("key", ref);
          for (String field : List.of("name", "meaning", "kind"))
            if (objects.get(ref).has(field)) node.set(field, objects.get(ref).get(field).deepCopy());
          nodes.put(ref, node);
        }
        ArrayNode result = graph.putArray("nodes"); nodes.values().forEach(n -> result.add(n.deepCopy()));
      }
      if (graph.path("nodeRefs").isArray()) {
        Set<String> refs = new LinkedHashSet<>();
        Set<String> used = new LinkedHashSet<>();
        for (JsonNode edge : graph.path("edges")) { used.add(edge.path("from").asText()); used.add(edge.path("to").asText()); }
        for (JsonNode ref : graph.path("nodeRefs")) {
          String id = used.contains(ref.asText()) ? ref.asText() : folded.getOrDefault(ref.asText(), ref.asText());
          refs.add(aliases.getOrDefault(id, id));
        }
        for (String id : used) if (objects.containsKey(id)) refs.add(id);
        ArrayNode result = graph.putArray("nodeRefs"); refs.forEach(result::add);
      }
    }
  }

  private static boolean knownDifferentEndpoint(JsonNode current, JsonNode old) {
    for (String end : List.of("from", "to")) {
      String a = current.path(end).asText(), b = old.path(end).asText();
      if (!a.isBlank() && !b.isBlank() && !a.startsWith("current:") && !b.startsWith("current:") && !a.equals(b)) return true;
    }
    return false;
  }

  private static String compareRecordedRelations(JsonNode current, JsonNode old) {
    if (knownDifferentEndpoint(current, old)) return "DIFFERENT";
    for (String end : List.of("from", "to"))
      if (!current.path(end).isTextual() || current.path(end).asText().startsWith("current:")
          || !current.path(end).equals(old.path(end))) return "UNRESOLVED";
    if (!current.path("sourceReviewed").asBoolean() || !old.path("sourceReviewed").asBoolean()
        || !current.path("sourceFacets").isArray() || current.path("sourceFacets").isEmpty()
        || !current.path("sourceFacets").equals(old.path("sourceFacets"))
        || !current.path("conditions").isArray() || current.path("conditions").isEmpty()
        || !current.path("conditions").equals(old.path("conditions"))
        || !current.path("connections").isArray() || current.path("connections").isEmpty()
        || !current.path("connections").equals(old.path("connections"))) return "UNRESOLVED";
    String a = current.path("operation").asText(), b = old.path("operation").asText();
    if (!Set.of("QUERY", "ENTITY_WRITE").contains(a) || !Set.of("QUERY", "ENTITY_WRITE").contains(b))
      return "UNRESOLVED";
    if (!a.equals(b)) return "COMPLEMENTARY";
    for (String field : List.of("results", "outcomes", "actions", "referenceDirection", "businessDirection"))
      if (!current.path(field).equals(old.path(field))) return "UNRESOLVED";
    return "SAME";
  }

  private static void propertyObservations(ObjectNode view, ObjectNode packet,
      Map<String, String> keys, ArrayNode output) {
    Map<String, Set<String>> parametersByOwner = new HashMap<>();
    Map<String, ObjectNode> objects = index(view.path("effectiveCatalog").path("objects"));
    Map<String, ObjectNode> relations = index(view.path("effectiveCatalog").path("relations"));
    for (JsonNode target : packet.path("currentTargets")) {
      ObjectNode relation = relations.get(keys.get(target.path("currentRecord").path("key").asText()));
      if (relation == null) continue;
      Set<String> parameters = new HashSet<>();
      for (JsonNode unit : qualifiedUnits(target, packet)) {
        var matcher = Pattern.compile("[#\u0024]\\{([A-Za-z_][A-Za-z0-9_]*)[},]").matcher(unit.path("text").asText());
        while (matcher.find()) parameters.add(matcher.group(1));
      }
      Set<String> owners = new HashSet<>();
      for (String end : List.of("from", "to")) {
        String owner = relation.path(end).asText();
        while (objects.containsKey(owner) && owners.add(owner)) owner = objects.get(owner).path("contentParent").asText();
      }
      for (String owner : owners) parametersByOwner.computeIfAbsent(owner, ignored -> new HashSet<>()).addAll(parameters);
    }
    for (JsonNode object : view.path("effectiveCatalog").path("objects")) {
      if (!id(object).startsWith("current:")) continue;
      Map<String, List<Integer>> fields = new LinkedHashMap<>();
      JsonNode props = object.path("properties");
      for (int i = 0; i < props.size(); i++) {
        JsonNode expression = props.get(i).path("field").path("expression");
        if (expression.isTextual() && !expression.asText().isBlank())
          fields.computeIfAbsent(expression.asText(), ignored -> new ArrayList<>()).add(i);
      }
      for (var field : fields.entrySet()) {
        ObjectNode row = output.addObject(); row.put("ownerRef", id(object)); row.put("fieldExpression", field.getKey());
        row.put("role", parametersByOwner.getOrDefault(id(object), Set.of()).contains(field.getKey()) ? "QUERY_PARAMETER" : "FIELD_OBSERVATIONS");
        row.put("decision", "KEEP_OBSERVATIONS"); row.put("semanticEqualityClaim", false);
        ArrayNode members = row.putArray("memberPointers"); field.getValue().forEach(i -> members.add("/properties/" + i));
      }
    }
  }

  private static void classifyQueryControls(ObjectNode view, ObjectNode packet, Map<String, String> keys) {
    for (JsonNode target : packet.path("currentTargets")) {
      String record = keys.get(target.path("currentRecord").path("key").asText());
      if (record == null) continue;
      for (ObjectNode unit : qualifiedUnits(target, packet)) {
        String body = unit.path("text").asText(); if (!body.stripLeading().startsWith("<select")) continue;
        Element root = MapperXmlResourceView.parseSavedRawSource(body).getDocumentElement();
        Map<String, String> controls = new LinkedHashMap<>(); var nodes = root.getElementsByTagName("if");
        ArrayNode added = view.arrayNode();
        for (int i = 0; i < nodes.getLength(); i++) {
          Element element = (Element) nodes.item(i); String kind = queryControlKind(element, root);
          if (kind.isBlank()) continue;
          List<String> path = new ArrayList<>();
          for (Node parent = element; parent != root && parent instanceof Element e; parent = parent.getParentNode())
            if ("if".equals(e.getTagName())) path.add(0, e.getAttribute("test"));
          String when = path.size() == 1 ? path.get(0) : "(" + String.join(") && (", path) + ")";
          controls.put(when, kind); filter(added, kind, xmlExpression(element), when, true, unit);
        }
        for (JsonNode fact : view.path("semanticRelationCompletion").path("operationFacts")) {
          if (!record.equals(fact.path("recordRef").asText()) || !(fact instanceof ObjectNode operation)) continue;
          ArrayNode updated = view.arrayNode();
          for (JsonNode original : fact.path("filters")) if (!controls.containsKey(original.path("when").asText())) updated.add(original.deepCopy());
          updated.addAll(added); operation.set("filters", updated);
          for (ObjectNode relation : rows(view, "relations", record)) relation.set("filters", updated.deepCopy());
        }
      }
    }
  }

  private static String queryControlKind(Element element, Element root) {
    for (Node parent = element; parent != root && parent instanceof Element e; parent = parent.getParentNode()) {
      String sql = e.getTextContent().strip();
      if (sql.matches("(?is)^order\\s+by\\b.*")) return "QUERY_SORT_CONTROL";
      if (sql.matches("(?is)^(limit|offset)\\b.*")) return "QUERY_PAGINATION_CONTROL";
    }
    return "";
  }

  static void complete(ObjectNode view, ObjectNode projection, ObjectNode packet) {
    if (!(view.path("effectiveCatalog") instanceof ObjectNode effective))
      throw new IllegalArgumentException("effective catalog required");
    ObjectNode report = view.putObject("semanticRelationCompletion");
    report.put("schemaVersion", "ontology-semantic-relation-completion-v1");
    report.put("claim", "SOURCE_PROJECTION_NOT_SEMANTIC_ADOPTION");
    ArrayNode parents = report.putArray("parentFacts");
    ArrayNode candidates = report.putArray("comparisonCandidates");
    ArrayNode operations = report.putArray("operationFacts");
    ArrayNode issues = report.putArray("issues");
    Map<String, String> keys = new HashMap<>();
    Set<String> ambiguous = new HashSet<>();
    for (JsonNode member : view.path("memberEvidence")) {
      if (!"CURRENT_HANDOFF_DEPENDENCY".equals(member.path("authority").asText())
          && !"CURRENT_HANDOFF_RECORD".equals(member.path("authority").asText())) continue;
      String key = member.path("originalRecord").path("key").asText();
      String id = member.path("id").asText();
      if (!key.isBlank() && !id.isBlank()) {
        String previous = keys.putIfAbsent(key, id);
        if (previous != null && !previous.equals(id)) ambiguous.add(key);
      }
    }
    ambiguous.forEach(keys::remove);
    Map<String, ObjectNode> objects = index(effective.path("objects"));
    Map<String, String> declared = new LinkedHashMap<>();
    Map<String, ObjectNode> declarations = new HashMap<>();
    for (JsonNode source : projection.path("protectedDependencies")) {
      String child = keys.get(source.path("key").asText());
      if (child == null || !objects.containsKey(child)) continue;
      Set<String> refs = new LinkedHashSet<>();
      for (String field : List.of("documentRef", "parentRef"))
        if (source.path(field).isTextual() && !source.path(field).asText().isBlank()) refs.add(source.path(field).asText());
      if (refs.isEmpty()) continue;
      String parent = refs.size() == 1 ? keys.get(refs.iterator().next()) : null;
      if (refs.size() > 1) { issue(issues, child, "PARENT_DECLARATION_CONFLICT"); continue; }
      if (parent == null || !objects.containsKey(parent)) { issue(issues, child, "PARENT_DEFINITION_MISSING"); continue; }
      if (parent.equals(child)) { issue(issues, child, "PARENT_CYCLE"); continue; }
      declared.put(child, parent);
      declarations.put(child, (ObjectNode) source);
    }
    Set<String> cycles = new HashSet<>();
    for (String child : declared.keySet()) {
      Set<String> path = new HashSet<>();
      String next = child;
      while (declared.containsKey(next)) {
        if (!path.add(next)) { cycles.addAll(path); break; }
        next = declared.get(next);
      }
    }
    for (String child : cycles) { declared.remove(child); issue(issues, child, "PARENT_CYCLE"); }
    for (var entry : declared.entrySet()) {
      String child = entry.getKey(), parent = entry.getValue();
      ObjectNode source = declarations.get(child);
      for (ObjectNode row : rows(view, "objects", child)) {
        row.put("contentParent", parent);
        row.put("displayRole", "CONTENT");
      }
      for (ObjectNode row : rows(view, "objects", parent)) addUnique(row.withArray("contentRefs"), child);
      ObjectNode fact = parents.addObject();
      fact.put("recordRef", child); fact.put("parentRef", parent);
      fact.put("sourceKey", source.path("key").asText());
      fact.put("authority", "SAME_SOURCE_DECLARATION");
      fact.put("sourceReviewState", source.path("sourceReviewState").asText("UNREVIEWED"));
      fact.put("declaredField", source.has("documentRef") ? "documentRef" : "parentRef");
    }
    Map<String, ObjectNode> relations = index(effective.path("relations"));
    for (JsonNode target : packet.path("currentTargets")) {
      JsonNode record = target.path("currentRecord");
      String currentId = keys.get(record.path("key").asText());
      Set<String> fields = holderFields(record);
      for (JsonNode old : effective.path("relations")) {
        String oldId = id(old);
        if (oldId.startsWith("current:") || oldId.isBlank()) continue;
        ObjectNode currentRelation = relations.get(currentId);
        if (currentRelation != null) {
          boolean endpointsMatch = true;
          for (String end : List.of("from", "to")) {
            String accepted = currentRelation.path(end).asText();
            if (!accepted.isBlank() && !accepted.startsWith("current:")
                && !accepted.equals(old.path(end).asText())) endpointsMatch = false;
          }
          if (!endpointsMatch) continue;
        }
        Set<String> matched = new LinkedHashSet<>();
        String connectionText = normalize(old.path("connections").toString());
        for (String field : fields)
          if (!field.equals("id") && Pattern.compile("(?<![a-z0-9_])" + Pattern.quote(field) + "(?![a-z0-9_])")
              .matcher(connectionText).find()) matched.add(field);
        if (matched.isEmpty()) continue;
        ObjectNode candidate = candidates.addObject();
        candidate.put("currentRecordRef", currentId == null ? record.path("key").asText() : currentId);
        candidate.put("recordRef", oldId);
        candidate.put("status", "COMPARISON_ONLY");
        candidate.put("namespace", "VERIFIED_LEGACY_CATALOG");
        ArrayNode matches = candidate.putArray("matchFields"); matched.forEach(matches::add);
        candidate.set("record", old.deepCopy());
      }
      if (currentId == null || !relations.containsKey(currentId)) continue;
      List<ObjectNode> units = qualifiedUnits(target, packet);
      ObjectNode fact = operations.addObject(); fact.put("recordRef", currentId);
      fact.put("coverage", "NOT_VERIFIED");
      ArrayNode sourceRefs = fact.putArray("sourceRefs");
      ArrayNode filters = fact.putArray("filters");
      String kind = "UNSUPPORTED";
      for (ObjectNode unit : units) {
        ObjectNode ref = sourceRefs.addObject();
        for (String field : List.of("proofId", "textSha256", "sourceFileSha256", "sourcePath"))
          if (unit.has(field)) ref.set(field, unit.get(field).deepCopy());
        String body = unit.path("text").asText();
        if (body.stripLeading().startsWith("<select")) {
          try { queryFilters(unit, filters); kind = "QUERY"; }
          catch (RuntimeException failure) { issue(issues, currentId, "QUERY_SCOPE_UNSUPPORTED"); }
        } else if (hasPersistedEntityMutation(body, unit, target)) {
          kind = "ENTITY_WRITE";
        }
      }
      fact.put("kind", kind);
      if (kind.equals("UNSUPPORTED")) { issue(issues, currentId, "OPERATION_SCOPE_NOT_PROVEN"); continue; }
      String facet = kind.equals("QUERY") ? "field-reference" : "action-result";
      for (ObjectNode row : rows(view, "relations", currentId)) {
        row.put("relationFacet", facet);
        row.put("operation", kind);
        if (!filters.isEmpty()) row.set("filters", filters.deepCopy());
      }
      for (JsonNode edge : effective.path("overviewGraph").path("edges"))
        if (currentId.equals(edge.path("relationKey").asText()) && edge instanceof ObjectNode object)
          object.put("relationFacet", facet);
    }
    Map<String, String> displayParents = new LinkedHashMap<>(declared);
    for (var entry : objects.entrySet()) {
      String parent = entry.getValue().path("contentParent").asText();
      if (!parent.isBlank() && !parent.equals(entry.getKey()) && objects.containsKey(parent))
        displayParents.putIfAbsent(entry.getKey(), parent);
    }
    // Each graph consumes the same finite facts; record endpoints are never rewritten here.
    List<ObjectNode> graphs = new ArrayList<>();
    if (effective.path("overviewGraph") instanceof ObjectNode graph) graphs.add(graph);
    for (String category : List.of("scopes", "scenarios"))
      for (JsonNode scope : effective.path(category))
        if (scope.path("view").path("graph") instanceof ObjectNode graph) graphs.add(graph);
    for (ObjectNode graph : graphs) {
      Map<String, ObjectNode> originalNodes = index(graph.path("nodes"));
      Map<String, ObjectNode> visible = new LinkedHashMap<>(originalNodes);
      boolean changed = false;
      for (JsonNode ref : graph.path("nodeRefs"))
        if (objects.containsKey(ref.asText())) visible.putIfAbsent(ref.asText(), objects.get(ref.asText()));
      for (JsonNode edge : graph.path("edges")) {
        String relationId = edge.path("relationKey").asText();
        if (!relationId.startsWith("current:") || !(edge instanceof ObjectNode object)) continue;
        changed = true;
        ObjectNode relation = relations.get(relationId);
        if (relation != null && relation.has("relationFacet")) object.set("relationFacet", relation.get("relationFacet").deepCopy());
        String child = edge.path("from").asText(), parent = displayParents.get(child);
        if (parent == null) continue;
        object.put("from", parent); object.put("lineRef", child);
        visible.putIfAbsent(parent, objects.get(parent));
      }
      if (!changed) continue;
      Set<String> used = new HashSet<>();
      for (JsonNode edge : graph.path("edges")) { used.add(edge.path("from").asText()); used.add(edge.path("to").asText()); }
      visible.keySet().removeIf(key -> displayParents.containsKey(key) && !used.contains(key));
      ArrayNode nodes = graph.putArray("nodes");
      for (var entry : visible.entrySet()) {
        if (originalNodes.containsKey(entry.getKey())) { nodes.add(originalNodes.get(entry.getKey()).deepCopy()); continue; }
        ObjectNode node = nodes.addObject(); node.put("key", entry.getKey());
        for (String field : List.of("name", "label", "title", "kind", "meaning", "role"))
          if (entry.getValue().has(field)) node.set(field, entry.getValue().get(field).deepCopy());
      }
      if (graph.has("nodeRefs")) {
        ArrayNode refs = graph.putArray("nodeRefs"); visible.keySet().forEach(refs::add);
      }
    }
  }

  static List<ObjectNode> qualifiedUnits(JsonNode target, ObjectNode packet) {
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode candidate : packet.path("currentSourceUnits")) {
      if (!(candidate instanceof ObjectNode unit)) continue;
      String body = unit.path("text").asText();
      if (!OntologyRefinementImport.sha256(body.getBytes(StandardCharsets.UTF_8)).equals(unit.path("textSha256").asText())) continue;
      boolean matched = false;
      for (JsonNode receipt : target.path("sourceReview").path("receipts")) {
        String quote = receipt.path("quote").asText();
        JsonNode location = receipt.path("location");
        int offset = location.path("sourceStartOffsetUtf16").asInt(-1) - unit.path("sourceStartOffsetUtf16").asInt(-1);
        if (!quote.isBlank() && location.path("sourceStartOffsetUtf16").isIntegralNumber()
            && unit.path("sourceStartOffsetUtf16").isIntegralNumber() && offset >= 0
            && offset + quote.length() <= body.length() && body.startsWith(quote, offset)
            && location.path("path").equals(unit.path("sourcePath"))
            && location.path("sha256").equals(unit.path("sourceFileSha256"))) matched = true;
      }
      if (matched) result.add(unit);
    }
    return result;
  }

  private static void queryFilters(ObjectNode unit, ArrayNode filters) {
    queryFilters(unit, filters, false);
  }

  private static void locatedQueryFilters(ObjectNode unit, ArrayNode filters) {
    queryFilters(unit, filters, true);
  }

  private static void queryFilters(ObjectNode unit, ArrayNode filters, boolean located) {
    String body = unit.path("text").asText();
    Element root = MapperXmlResourceView.parseSavedRawSource(body).getDocumentElement();
    if (!"select".equals(root.getTagName()) || root.getElementsByTagName("include").getLength() > 0
        || root.getElementsByTagName("choose").getLength() > 0) throw new IllegalArgumentException("unsupported query closure");
    StringBuilder staticSql = new StringBuilder();
    for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling())
      if (node.getNodeType() == Node.TEXT_NODE || node.getNodeType() == Node.CDATA_SECTION_NODE)
        staticSql.append(node.getTextContent()).append(' ');
    String sql = staticSql.toString().replaceAll("#\\{([A-Za-z_][A-Za-z0-9_]*)(?:,[^}]*)?}", ":$1");
    try {
      if (!(CCJSqlParserUtil.parse(sql) instanceof Select select)) throw new IllegalArgumentException("unsupported select");
      PlainSelect plain = select.getPlainSelect();
      if (plain == null) throw new IllegalArgumentException("unsupported select");
      if (plain.getWhere() != null) filter(filters, "QUERY_WHERE", plain.getWhere().toString(), "", false, unit);
      if (plain.getJoins() != null)
        for (var join : plain.getJoins()) filter(filters, "QUERY_JOIN", join.toString(), "", false, unit);
    } catch (Exception failure) { throw new IllegalArgumentException("unsupported static query", failure); }
    appendDynamicGuards(root,unit,filters,located);
  }

  /** Projects explicit source nodes only; includes never acquire a completeness claim. */
  static ArrayNode explicitXmlGuards(ObjectNode unit) {
    Element root=MapperXmlResourceView.parseSavedRawSource(unit.path("text").asText()).getDocumentElement();
    if(!"select".equals(root.getTagName()) || root.getElementsByTagName("choose").getLength()>0)
      throw new IllegalArgumentException("unsupported explicit query guard nodes");
    ArrayNode filters=unit.arrayNode();appendDynamicGuards(root,unit,filters,true);return filters;
  }

  private static void appendDynamicGuards(Element root,ObjectNode unit,ArrayNode filters,boolean located) {
    var nodes = root.getElementsByTagName("if");
    for (int i = 0; i < nodes.getLength(); i++) {
      Element element = (Element) nodes.item(i);
      String expression = element.getTextContent().strip();
      if (expression.matches("(?is)^(order\\s+by|limit|offset)\\b.*")) continue;
      if (located) {
        boolean control = false;
        for (Node parent = element.getParentNode(); parent != root && parent instanceof Element; parent = parent.getParentNode())
          if (parent.getTextContent().strip().matches("(?is)^(order\\s+by|limit|offset)\\b.*")) control = true;
        if (control) continue;
      }
      List<String> path = new ArrayList<>();
      for (Node parent = element; parent != root && parent instanceof Element current; parent = parent.getParentNode())
        if ("if".equals(current.getTagName())) path.add(0, current.getAttribute("test"));
      String when = path.size() == 1 ? path.get(0) : "(" + String.join(") && (", path) + ")";
      filter(filters, "QUERY_DYNAMIC_FILTER", xmlExpression(element), when, true, unit);
      if (located) {
        List<String> address = new ArrayList<>();
        for (Node cursor = element; cursor != root && cursor instanceof Element e; cursor = cursor.getParentNode()) {
          int ordinal = 1;
          for (Node sibling = cursor.getPreviousSibling(); sibling != null; sibling = sibling.getPreviousSibling())
            if (sibling instanceof Element previous && previous.getTagName().equals(e.getTagName())) ordinal++;
          address.add(0, e.getTagName() + "[" + ordinal + "]");
        }
        ((ObjectNode)filters.get(filters.size() - 1)).put("xmlNodePath", "/select/" + String.join("/", address));
      }
    }
  }

  private static String xmlExpression(Element element) {
    try {
      var factory = javax.xml.transform.TransformerFactory.newInstance();
      factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD, "");
      factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
      var transformer = factory.newTransformer();
      transformer.setOutputProperty(javax.xml.transform.OutputKeys.OMIT_XML_DECLARATION, "yes");
      var text = new java.io.StringWriter();
      transformer.transform(new javax.xml.transform.dom.DOMSource(element), new javax.xml.transform.stream.StreamResult(text));
      return text.toString();
    } catch (javax.xml.transform.TransformerException failure) {
      throw new IllegalArgumentException("XML expression projection unsupported", failure);
    }
  }

  private static void filter(ArrayNode filters, String kind, String expression, String when, boolean optional, ObjectNode unit) {
    ObjectNode filter = filters.addObject(); filter.put("kind", kind); filter.put("operation", "QUERY");
    filter.put("expression", expression); filter.put("when", when); filter.put("optional", optional);
    filter.put("sourceRef", unit.path("proofId").asText()); filter.put("bodySha256", unit.path("textSha256").asText());
    filter.put("expressionRepresentation", "PARSED_EXPRESSION_NOT_VERBATIM_QUOTE");
  }

  private static boolean hasPersistedEntityMutation(String source, ObjectNode unit, JsonNode target) {
    var setter = Pattern.compile("\\b([A-Za-z_$][A-Za-z0-9_$]*)\\.set[A-Z][A-Za-z0-9_$]*\\s*\\(").matcher(source);
    while (setter.find()) {
      boolean anchored = false;
      for (JsonNode receipt : target.path("sourceReview").path("receipts")) {
        if (receipt.path("location").path("path").equals(unit.path("sourcePath"))
            && receipt.path("location").path("sourceStartOffsetUtf16").asInt(-1)
                == unit.path("sourceStartOffsetUtf16").asInt(-2) + setter.start()
            && receipt.path("quote").asText().startsWith(setter.group())) anchored = true;
      }
      if (anchored && Pattern.compile("\\.updateByPrimaryKey(?:Selective)?\\s*\\(\\s*" + Pattern.quote(setter.group(1)) + "\\s*\\)")
          .matcher(source.substring(setter.start())).find()) return true;
    }
    return false;
  }

  private static Set<String> holderFields(JsonNode record) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode connection : record.path("connections")) {
      String field = connection.path("holderField").asText();
      if (!field.isBlank()) result.add(normalize(field));
    }
    return result;
  }

  private static String normalize(String value) {
    return value.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
  }

  private static String id(JsonNode node) { return node.path("id").asText(node.path("key").asText()); }

  private static Map<String, ObjectNode> index(JsonNode rows) {
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    if (rows.isArray()) for (JsonNode row : rows) if (row instanceof ObjectNode object && !id(row).isBlank()) result.put(id(row), object);
    return result;
  }

  private static List<ObjectNode> rows(ObjectNode view, String category, String id) {
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode array : List.of(view.path("effectiveCatalog").path(category), view.path("effectiveCatalog").path("records"), view.path("presentationData").path("normalizedRecords").path(category)))
      if (array.isArray()) for (JsonNode row : array) if (id.equals(id(row)) && row instanceof ObjectNode object) result.add(object);
    return result;
  }

  private static void addUnique(ArrayNode array, String id) {
    for (JsonNode value : array) if (id.equals(value.asText())) return;
    array.add(id);
  }

  private static void issue(ArrayNode issues, String id, String code) {
    ObjectNode issue = issues.addObject(); issue.put("recordRef", id); issue.put("code", code);
  }
}
