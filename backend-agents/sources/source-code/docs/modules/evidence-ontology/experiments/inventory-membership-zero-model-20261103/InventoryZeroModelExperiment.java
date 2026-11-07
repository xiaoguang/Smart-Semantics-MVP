package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Experiment only: caller authenticates the published catalog; no new business answers or Provider. */
public final class InventoryZeroModelExperiment {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  public static void main(String[] args) throws Exception {
    Path folder = Path.of(args[0]);
    ObjectNode inputs = read(folder.resolve("inputs.json"));
    Path catalogPath = folder.resolve("source-catalog.json");
    require(hash(Files.readAllBytes(catalogPath)).equals(inputs.path("baseCatalogSha256").asText()), "CATALOG_SHA");
    ObjectNode catalog = read(catalogPath);
    Map<String, ObjectNode> raw = new LinkedHashMap<>();
    for (JsonNode slot : catalog.at("/derivedView/reviewedComposition/unresolvedSlots")) {
      for (JsonNode position : slot.path("priorClaimRefs")) {
        String task = position.path("taskRef").asText();
        require(task.matches("[a-zA-Z0-9._-]+"), "TASK_REF");
        Path file = Path.of(inputs.path("originalRawDirectory").asText()).resolve("calls").resolve(task).resolve("response.json");
        require(hash(Files.readAllBytes(file)).equals(position.path("responseSha256").asText()), "RAW_SHA");
        raw.put(task, read(file));
      }
    }
    Path oldView = Path.of(inputs.path("oldZeroModelDirectory").asText()).resolve("results/derived-view.json");
    require(hash(Files.readAllBytes(oldView)).equals(inputs.path("oldZeroModelViewSha256").asText()), "REVIEW_VIEW_SHA");
    ArrayNode quarantine = (ArrayNode) read(oldView).at("/experimentalSingleFact/quarantinedFacets");
    ObjectNode review = derive(catalog, raw, quarantine);
    ObjectNode result = N.objectNode().put("schemaVersion", "inventory-membership-zero-model-result-v1");
    result.set("sourceCatalog", catalog); result.set("zeroModelInventoryReview", review);
    Files.write(folder.resolve("candidate-view.json"), JSON.encodeCanonical(result).copyToByteArray());

    // Reuse the actual production consumers, preserving their complete original datasets and template.
    String baseline = OntologyReviewedCompositionPresentation.html(catalog);
    Files.writeString(folder.resolve("baseline-production.html"), baseline);
    ObjectNode reading = N.objectNode().put("schemaVersion", "inventory-membership-zero-model-reading-v1");
    reading.set("originalReading", OntologyReviewedCompositionPresentation.reading(catalog));
    reading.set("zeroModelInventoryReview", review); Files.write(folder.resolve("reading.json"), JSON.encodeCanonical(reading).copyToByteArray());
    String data = new String(JSON.encodeCanonical(review).copyToByteArray(), StandardCharsets.UTF_8).replace("<", "\\u003c");
    String extension = "<script id=\"inventory-review-data\" type=\"application/json\">" + data + "</script>"
        + Files.readString(folder.resolve("display-extension.html"));
    int end = baseline.lastIndexOf("</body>"); require(end >= 0, "BODY");
    String html = baseline.substring(0, end) + extension + baseline.substring(end);
    Path publicDir = folder.resolve("public"); Files.createDirectories(publicDir);
    Files.writeString(publicDir.resolve("业务本体全景-库存零模型核对-20261103.html"), html);
    System.out.println("EXPERIMENT_RENDERED targets=" + review.path("targets").size()
        + " panels=" + review.path("associationPanels").size() + " held=" + review.path("heldPanelProposals").size()
        + " conditions=" + review.path("conditionContexts").size() + " newModelStarts=0 officialPublication=false");
  }

  /** Pure typed projection; references select records, never names or field suffixes. */
  static ObjectNode derive(ObjectNode catalog, Map<String, ObjectNode> raw, ArrayNode quarantine) {
    Map<String, JsonNode> objects = index(catalog.at("/derivedView/effectiveCatalog/objects"));
    Map<String, JsonNode> relations = index(catalog.at("/derivedView/effectiveCatalog/relations"));
    JsonNode composition = catalog.at("/derivedView/reviewedComposition");
    require(composition.path("facts").isArray() && composition.path("unresolvedSlots").isArray(), "CURRENT_COMPOSITION_REQUIRED");
    ObjectNode out = N.objectNode().put("schemaVersion", "inventory-membership-zero-model-review-v1")
        .put("officiallyPublished", false).put("newModelStarts", 0).put("businessConclusionsAdded", 0);
    ArrayNode targets = out.putArray("targets"), panels = out.putArray("associationPanels"), held = out.putArray("heldPanelProposals");
    Map<String, ObjectNode> selected = new LinkedHashMap<>();
    for (JsonNode slot : composition.path("unresolvedSlots")) {
      for (JsonNode member : slot.path("members")) {
        String ref = member.asText(); JsonNode obj = objects.get(ref);
        if (obj == null || !"SUPPORT".equals(obj.path("displayRole").asText()) || selected.containsKey(ref)) continue;
        require(obj.path("contentParent").isNull(), "EXISTING_PARENT_MUST_NOT_BE_REPLACED");
        JsonNode position = slot.path("priorClaimRefs").get(0); String task = position.path("taskRef").asText();
        ObjectNode answer = raw.get(task); require(answer != null && answer.path("scopeRef").equals(slot.path("scopeRef")), "RAW_SCOPE");
        JsonNode row = answer.at("/byObject/" + ref); require(row.isObject(), "RAW_OBJECT");
        ObjectNode t = targets.addObject().put("objectRef", ref).put("identity", obj.path("identity").asText())
            .put("name", obj.path("name").asText()).put("presentationRole", obj.path("displayRole").asText())
            .put("oldBoundaryClaim", row.path("boundary").asText()).put("natureClaim", row.path("nature").asText())
            .put("oldBoundaryClaimAcceptedAsNoComposition", false).put("membershipState", "NO_NEW_ADOPTED_COMPOSITION");
        t.putNull("contentParent"); t.set("unresolvedSlot", slot.deepCopy());
        t.putObject("originalPosition").put("taskRef", task).put("pointer", "/byObject/" + ref)
            .put("responseSha256", position.path("responseSha256").asText()); selected.put(ref, t);
        LinkedHashSet<String> entryRefs = new LinkedHashSet<>();
        for (JsonNode display : row.path("display")) {
          if ("RELATED_PANEL".equals(display.path("mode").asText()) && display.path("parentRef").isTextual()) entryRefs.add(display.path("parentRef").asText());
        }
        for (String entry : entryRefs) {
          require(objects.containsKey(entry), "ENTRY_OBJECT"); ArrayNode matches = N.arrayNode();
          for (JsonNode relation : relations.values()) {
            String a = relation.path("from").asText(), b = relation.path("to").asText();
            if ((ref.equals(a) && entry.equals(b)) || (entry.equals(a) && ref.equals(b))) matches.add(relation.deepCopy());
          }
          if (matches.isEmpty()) {
            held.addObject().put("entryObjectRef", entry).put("supportObjectRef", ref)
                .put("reasonCode", "NO_DIRECT_PUBLISHED_RELATION").put("rawProposalRetained", true); continue;
          }
          ObjectNode panel = panels.addObject().put("entryObjectRef", entry).put("supportObjectRef", ref)
              .put("mode", "RELATED_PANEL").put("claimsComposition", false).put("admissionChanged", false)
              .put("basis", "EXISTING_PUBLISHED_VIEW_RELATIONS_WITH_ORIGINAL_QUALIFICATION");
          panel.set("relations", matches);
        }
      }
    }
    ArrayNode contexts = out.putArray("conditionContexts");
    for (JsonNode fact : composition.path("facts")) {
      for (JsonNode condition : fact.path("sourceConditions")) {
        String ref = condition.path("ref").asText(); int slash = ref.lastIndexOf("/condition/");
        require(slash > 0, "CONDITION_REF"); String record = ref.substring(0, slash);
        int ordinal = Integer.parseInt(ref.substring(slash + "/condition/".length())); JsonNode relation = relations.get(record);
        require(relation != null && ordinal >= 0 && ordinal < relation.path("conditions").size(), "CONDITION_RECORD");
        JsonNode actual = relation.path("conditions").get(ordinal);
        ObjectNode row = contexts.addObject().put("factRef", fact.path("slotRef").asText())
            .put("partRef", fact.path("partRef").asText()).put("wholeRef", fact.path("wholeRef").asText())
            .put("conditionRef", ref).put("sourceRecordRef", record).put("sourceConditionIndex", ordinal)
            .put("originalConditionUse", fact.path("conditionUse").asText())
            .put("compositionApplicability", "UNRESOLVED").put("sourceRelationFacet", relation.path("relationFacet").asText());
        row.set("originalCondition", actual.deepCopy()); row.set("originalClaim", condition.deepCopy());
        row.set("originalActions", relation.path("actions").isArray() ? relation.path("actions").deepCopy() : N.arrayNode());
        row.put("originalTextMatchesCurrentCondition", actual.isTextual() && actual.asText().equals(condition.path("text").asText()));
        if (relation.has("operation")) row.set("sourceOperation", relation.get("operation").deepCopy()); else row.putNull("sourceOperation");
      }
    }
    ArrayNode leaves = out.putArray("leafQualifications");
    for (JsonNode q : quarantine) {
      ObjectNode answer = raw.get(q.path("taskRef").asText()); if (answer == null) continue;
      JsonNode value = answer.at(q.path("pointer").asText());
      require(value.equals(q.path("originalValue")) && hash(JSON.encodeCanonical(value).copyToByteArray()).equals(q.path("valueSha256").asText()), "QUARANTINE_PREIMAGE");
      ObjectNode copy = (ObjectNode) q.deepCopy(); copy.put("originalRawUnchanged", true).put("newBusinessJudgment", false)
          .put("valueHashRepresentation", "CANONICAL_JSON_VALUE"); leaves.add(copy);
    }
    return out;
  }

  private static Map<String, JsonNode> index(JsonNode array) {
    Map<String, JsonNode> out = new LinkedHashMap<>(); require(array.isArray(), "ARRAY");
    for (JsonNode row : array) { String id = row.path("id").asText(row.path("key").asText()); require(!id.isBlank() && out.putIfAbsent(id, row) == null, "DUPLICATE_ID"); }
    return out;
  }
  private static ObjectNode read(Path file) throws Exception { return (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(file))); }
  private static String hash(byte[] bytes) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); } catch (Exception e) { throw new IllegalStateException(e); } }
  private static void require(boolean value, String reason) { if (!value) throw new IllegalArgumentException("ZERO_MODEL_EXPERIMENT:" + reason); }
}
