package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Runs only memory mutations of the real fixture, never changes its source files. */
public final class InventoryProjectionNegativeChecks {
  static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  public static void main(String[] args) throws Exception {
    Path w = Path.of(args[0]); ObjectNode inputs = read(w.resolve("inputs.json")), base = read(w.resolve("source-catalog.json"));
    Map<String, ObjectNode> raw = new LinkedHashMap<>();
    for (JsonNode slot : base.at("/derivedView/reviewedComposition/unresolvedSlots")) {
      String task = slot.path("priorClaimRefs").get(0).path("taskRef").asText();
      raw.put(task, read(Path.of(inputs.path("originalRawDirectory").asText()).resolve("calls").resolve(task).resolve("response.json")));
    }
    ArrayNode q = (ArrayNode) read(Path.of(inputs.path("oldZeroModelDirectory").asText()).resolve("results/derived-view.json"))
        .at("/experimentalSingleFact/quarantinedFacets");
    InventoryZeroModelExperiment.derive(base, raw, q);
    ArrayNode badHash = q.deepCopy(); ObjectNode first = (ObjectNode) badHash.get(0);
    first.put("valueSha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(first.path("originalValue").asText().getBytes(StandardCharsets.UTF_8))));
    reject(() -> InventoryZeroModelExperiment.derive(base, raw, badHash), "QUARANTINE_PREIMAGE");
    ArrayNode wrongPointer = q.deepCopy(); ((ObjectNode) wrongPointer.get(0)).put("pointer", "/not-present");
    reject(() -> InventoryZeroModelExperiment.derive(base, raw, wrongPointer), "QUARANTINE_PREIMAGE");
    Map<String, ObjectNode> badScope = new LinkedHashMap<>(); raw.forEach((k,v) -> badScope.put(k,v.deepCopy()));
    badScope.values().iterator().next().put("scopeRef", "unrelated-scope");
    reject(() -> InventoryZeroModelExperiment.derive(base, badScope, q), "RAW_SCOPE");
    ObjectNode parent = base.deepCopy();
    for (JsonNode o : parent.at("/derivedView/effectiveCatalog/objects")) if ("SUPPORT".equals(o.path("displayRole").asText())) {
      ((ObjectNode)o).put("contentParent", "invented-parent"); break;
    }
    reject(() -> InventoryZeroModelExperiment.derive(parent, raw, q), "EXISTING_PARENT_MUST_NOT_BE_REPLACED");
    ObjectNode duplicate = base.deepCopy(); ArrayNode objects = (ArrayNode) duplicate.at("/derivedView/effectiveCatalog/objects"); objects.add(objects.get(0).deepCopy());
    reject(() -> InventoryZeroModelExperiment.derive(duplicate, raw, q), "DUPLICATE_ID");
    ObjectNode names = base.deepCopy();
    for (JsonNode o : names.at("/derivedView/effectiveCatalog/objects")) ((ObjectNode)o).put("name", "same-display-name");
    ObjectNode changedNames = InventoryZeroModelExperiment.derive(names, raw, q);
    if (changedNames.path("targets").size()!=2 || changedNames.path("associationPanels").size()!=3 || changedNames.path("heldPanelProposals").size()!=1)
      throw new AssertionError("names must not drive membership or panel endpoints");
    System.out.println("PASS 7 direct memory checks: valid source +5 rejection guards + name-independent endpoints");
  }
  static void reject(Runnable work, String reason) {
    try { work.run(); } catch (IllegalArgumentException e) {
      if (e.getMessage().equals("ZERO_MODEL_EXPERIMENT:"+reason)) return;
      throw new AssertionError("wrong rejection: "+e.getMessage(),e);
    }
    throw new AssertionError("expected rejection "+reason);
  }
  static ObjectNode read(Path p) throws Exception { return (ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(p))); }
}
