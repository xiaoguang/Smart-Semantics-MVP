package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceProjection;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.w3c.dom.Element;

/**
 * Deliberately narrow organization of saved source material from Step05.
 *
 * <p>This class does not discover new source relationships. It only re-groups saved identities,
 * exact source bodies, directed Java recovery, selected XML closure, and explicitly supplied
 * frontend locators under one frozen source basis.
 */
final class OntologyUseMaterialPreparer {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> PROVENANCE_FIELDS =
      Set.of(
          "entryId",
          "sourceKey",
          "source",
          "sourceRange",
          "sourcePath",
          "resourcePath",
          "sourceSha256",
          "sha256",
          "sourceUnitId",
          "sourceUnitRange",
          "unitRef",
          "fromUnitRef",
          "toUnitRef",
          "callRange",
          "navigationSite",
          "startOffsetUtf16",
          "lengthUtf16",
          "startLine",
          "endLine",
          "methodKey",
          "callKey",
          "callerMethodKey",
          "observationId",
          "rawSource",
          "nodeAst",
          "xmlSubtree");
  private static final Set<String> REQUEST_FIELDS =
      Set.of(
          "requestId",
          "pagePath",
          "instanceKey",
          "httpMethod",
          "resolvedPath",
          "rawUrlExpression",
          "baseUrlExpression",
          "baseUrlStaticFallback",
          "requestOrigin",
          "resolution",
          "candidateState",
          "navigation",
          "argumentBindings",
          "actualArguments",
          "formalParameters",
          "requestConditions");

  private final OntologyEvidenceHydrator hydrator = new OntologyEvidenceHydrator();
  private final NodeFrontendSyntaxTool frontendSyntaxTool;

  OntologyUseMaterialPreparer(NodeFrontendSyntaxTool frontendSyntaxTool) {
    this.frontendSyntaxTool = frontendSyntaxTool;
  }

  OntologyUseMaterials prepare(OntologyEvidenceCorpus corpus) {
    return prepare(corpus, false, false);
  }

  OntologyUseMaterials prepareSourceAligned(OntologyEvidenceCorpus corpus) {
    return prepare(corpus, true, false);
  }

  OntologyUseMaterials prepareSourceAlignedV2(OntologyEvidenceCorpus corpus) {
    return prepare(corpus, true, true);
  }

  private OntologyUseMaterials prepare(OntologyEvidenceCorpus corpus, boolean sourceAligned, boolean nestedRequests) {
    Objects.requireNonNull(corpus, "corpus");
    State state = new State(corpus, frontendSyntaxTool, sourceAligned, nestedRequests);
    List<String> entryIds = new ArrayList<>(corpus.entryIds());
    entryIds.sort(String::compareTo);
    OntologyEvidenceHydrator.DirectoryIndex hydrationIndex = null;
    for (String entryId : entryIds) {
      JsonNode original = corpus.entryForPreparation(entryId);
      state.beginEntry(entryId);
      try {
        state.recordOriginalEntry(entryId, original);
        JsonNode materialEntry = original;
        List<OntologyEvidenceHydrator.Gap> hydrationGaps = List.of();
        if (state.support != null) {
          if (hydrationIndex == null && original.path("java").isObject()) {
            hydrationIndex = OntologyEvidenceHydrator.buildIndex(state.support);
          }
          OntologyEvidenceHydrator.Result hydrated = hydrator.hydrate(original, state.support, hydrationIndex);
          materialEntry = hydrated.entry();
          hydrationGaps = hydrated.gaps();
          state.recordHydrationDiagnostics(entryId, hydrationGaps);
        }
        prepareEntry(state, entryId, original, materialEntry);
        state.compactHydrationState(entryId, hydrationGaps);
        if (state.entryBytes != null) state.releaseEntryTrees(entryId);
      } finally {
        state.endEntry(entryId);
      }
    }
    prepareExplicitDependencies(state);
    state.projectFrontendBodies();
    state.finish();
    return state.entryBytes == null
        ? OntologyUseMaterials.fromCompletedPreparation(
            corpus.sourceKey(), state.input, state.receipt, state.sourceMap)
        : OntologyUseMaterials.fromCompletedPreparation(
            corpus.sourceKey(), state.input, state.receipt, state.sourceMap,
            state.entryBytes, state.originalEntryIds);
  }

  /** Counts the existing canonical representation without retaining its encoded byte array. */
  static long canonicalByteCount(JsonNode value) {
    ByteCountSink sink = new ByteCountSink();
    try {
      CANONICAL.writeCanonical(value, sink);
    } catch (java.io.IOException unavailable) {
      throw new IllegalStateException("canonical material size unavailable", unavailable);
    }
    return sink.size;
  }

  private static final class ByteCountSink extends java.io.OutputStream {
    private long size;

    @Override
    public void write(int value) {
      size = Math.addExact(size, 1);
    }

    @Override
    public void write(byte[] value, int offset, int length) {
      Objects.checkFromIndexSize(offset, length, value.length);
      size = Math.addExact(size, length);
    }
  }

  private void prepareEntry(
      State state, String entryId, JsonNode original, JsonNode materialEntry) {
    Entry entry = new Entry(entryId);
    entry.nestedRequests = state.nestedRequests && (EntryEvidenceContract.hasFrontendRequestContext(text(original, "schemaVersion"))
        || OntologyMaterialAdapter.SAVED_FRONTEND_ENTRY_SCHEMA.equals(text(original, "schemaVersion")));
    entry.savedPageRequestMembership = OntologyMaterialAdapter.SAVED_FRONTEND_ENTRY_SCHEMA.equals(text(original, "schemaVersion"));
    state.entries.put(entryId, entry);
    JsonNode originalFrontend = original.path("frontend");
    JsonNode materialFrontend = materialEntry.path("frontend");
    if (originalFrontend.isObject()) prepareFrontend(state, entry, originalFrontend, materialFrontend);

    boolean hasBackend = materialEntry.path("java").isObject() || materialEntry.path("persistence").isObject();
    if (entry.rootUses.isEmpty() && hasBackend) {
      entry.rootUses.add(state.use("BACKEND_OPERATION", entryId, null).path("useKey").asText());
    }

    if (original.path("java").isObject()) {
      prepareJava(state, entry, original.path("java"), materialEntry.path("java"));
    }
    if (materialEntry.path("persistence").isObject()) {
      preparePersistence(
          state, entry, original.path("persistence"), materialEntry.path("persistence"));
    }
    inventoryUnhandledTopLevel(state, entryId, original);
  }

  private void prepareFrontend(State state, Entry entry, JsonNode original, JsonNode material) {
    ArrayNode originalUnits = array(original, "units");
    ArrayNode materialUnits = array(material, "units");
    for (int index = 0; index < originalUnits.size(); index++) {
      JsonNode sourceUnit = originalUnits.get(index);
      JsonNode materialUnit = index < materialUnits.size() ? materialUnits.get(index) : sourceUnit;
      String unitId = nonblank(text(sourceUnit, "sourceUnitId"), "frontend-unit-" + index);
      String identity = entry.entryId + "\u0000" + unitId;
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "FRONTEND_UNIT", unitId, "/frontend/units/" + index, "RETAINED", null);
      String path = text(sourceUnit, "path");
      String sha = text(sourceUnit, "sourceSha256");
      String kind = nonblank(text(sourceUnit, "sourceUnitKind"), "FRONTEND_UNIT");
      JsonNode savedRange = sourceUnit.path("sourceUnitRange");
      String savedText = text(materialUnit, "text");
      if (savedText.isBlank()) {
        inventory.defer(state, "FRONTEND_UNIT_BODY_MISSING");
        state.requiredSourceGap(
            "FRONTEND_UNIT_BODY_MISSING", unitId, "Saved frontend unit text was absent.");
        continue;
      }
      state.originalBody(identity, savedText);
      Recovery recovered = state.recoverWhole(path, sha, unitId, true, "FRONTEND_UNIT");
      String body = savedText;
      String technicalState = "SAVED";
      boolean recoveredWholeFile = false;
      if (recovered != null) {
        if (matchesSavedRange(recovered.text, savedRange, savedText)) {
          body = recovered.text;
          technicalState = "RECOVERED_FULL_FILE";
          recoveredWholeFile = true;
          inventory.project("FULL_VERIFIED_FILE");
        } else {
          state.preparationGap(
              "INVALID_SAVED_RANGE",
              unitId,
              "A verified frontend file could not prove the saved unit's physical text range.");
        }
      }
      SourceUnit prepared =
          state.sourceUnit(
              entry.entryId,
              identity,
              unitId,
              kind,
              languageFor(path),
              body,
              path,
              sha,
              recoveredWholeFile ? wholeFileRange(body) : savedRange,
              technicalState,
              "SAVED_FRONTEND_UNIT");
      entry.frontendById.put(unitId, prepared);
      entry.frontendByPhysical.computeIfAbsent(physical(path, sha, kind, savedRange), ignored -> new ArrayList<>())
          .add(prepared);
      inventory.target(prepared.ref);
      state.sourceSelection(prepared, "SAVED_FRONTEND_UNIT", inventory);
    }

    ContextRegistry contexts = new ContextRegistry();
    collectContexts(
        state,
        entry,
        array(original, "pageContexts"),
        "/frontend/pageContexts",
        contexts,
        true);
    collectRequestUses(
        state,
        entry,
        array(original, "requestUses"),
        "/frontend/requestUses",
        contexts,
        false);
    collectCandidateRequests(
        state,
        entry,
        array(original, "candidateRequestUses"),
        "/frontend/candidateRequestUses",
        contexts);
    for (Context context : contexts.contexts()) {
      connectContextUnits(state, entry, context);
      if (context.rootUses.isEmpty() && independentPageContext(context.source)) {
        ObjectNode use = state.use("PAGE_OPERATION", entry.entryId, context.source);
        use.put("instanceKey", context.instanceKey);
        context.rootUses.add(use.path("useKey").asText());
        entry.rootUses.add(use.path("useKey").asText());
        for (Inventory inventory : context.inventories) {
          inventory.target(use.path("useKey").asText());
          state.membership(inventory, context.rootUses, List.of(), "SAVED_PAGE_CONTEXT");
        }
      }
      if (context.rootUses.isEmpty() && !context.conflictingOwnership) {
        for (Inventory inventory : context.inventories)
          inventory.defer(state, "UNRESOLVED_REQUEST_MEMBERSHIP");
        state.preparationGap(
            "UNRESOLVED_REQUEST_MEMBERSHIP",
            context.contextId,
            "A saved page context could not be assigned to one exact request root.");
      }
      prepareSelections(state, entry, context);
    }
    prepareFrontendSupportingSources(state, entry, array(original, "supportingSources"));
  }

  private void collectContexts(
      State state,
      Entry entry,
      ArrayNode contexts,
      String pointer,
      ContextRegistry collected,
      boolean topLevelContext) {
    for (int index = 0; index < contexts.size(); index++) {
      JsonNode source = contexts.get(index);
      if (source.isTextual()) {
        collectContextReference(
            state, entry, source.textValue(), pointer + "/" + index, collected);
        continue;
      }
      if (!source.isObject()) {
        Inventory inventory =
            state.inventory(
                entry.entryId,
                "PAGE_CONTEXT_REFERENCE",
                pointer + "/" + index,
                pointer + "/" + index,
                "DEFERRED_WITH_GAP",
                "UNSUPPORTED_PAGE_CONTEXT_REFERENCE");
        state.preparationGap(
            "UNSUPPORTED_PAGE_CONTEXT_REFERENCE",
            pointer + "/" + index,
            "A saved page-context value was neither an object nor a contextId reference.");
        continue;
      }
      String contextId = nonblank(text(source, "contextId"), pointer + "/" + index);
      String identity = entry.entryId + "\u0000" + contextId;
      String key = identity + "\u0000" + physicalContext(source);
      Inventory inventory =
          state.inventory(
              entry.entryId, "PAGE_CONTEXT", contextId, pointer + "/" + index, "RETAINED", null);
      Context existing = collected.byPhysical.get(key);
      if (existing != null) {
        inventory.project("SAME_PHYSICAL_CONTEXT");
        existing.inventories.add(inventory);
        if (topLevelContext) collected.register(contextId, existing);
        continue;
      }
      Context context = new Context(source, inventory, contextId);
      collected.byPhysical.put(key, context);
      if (topLevelContext) collected.register(contextId, context);
      entry.contexts.add(context);
    }
  }

  private void collectContextReference(
      State state,
      Entry entry,
      String contextId,
      String pointer,
      ContextRegistry contexts) {
    Inventory inventory =
        state.inventory(
            entry.entryId,
            "PAGE_CONTEXT_REFERENCE",
            contextId,
            pointer,
            "RETAINED",
            null);
    List<Context> matches = contexts.topLevelById.getOrDefault(contextId, List.of());
    if (matches.size() == 1) {
      Context target = matches.get(0);
      inventory.project("PAGE_CONTEXT_ID_REFERENCE");
      target.inventories.add(inventory);
      return;
    }
    String code = matches.isEmpty() ? "UNRESOLVED_PAGE_CONTEXT_REFERENCE" : "AMBIGUOUS_PAGE_CONTEXT_REFERENCE";
    inventory.defer(state, code);
    state.preparationGap(
        code,
        contextId,
        "A saved contextId reference did not select one already registered page context in this entry.");
  }

  private void collectRequestUses(
      State state,
      Entry entry,
      ArrayNode requests,
      String pointer,
      ContextRegistry contexts,
      boolean candidate) {
    for (int index = 0; index < requests.size(); index++) {
      JsonNode raw = requests.get(index);
      JsonNode request = (candidate || entry.nestedRequests) && raw.path("request").isObject() ? raw.path("request") : raw;
      String identity = nonblank(text(request, "requestId"), pointer + "/" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              candidate ? "CANDIDATE_REQUEST_USE" : "REQUEST_USE",
              identity,
              pointer + "/" + index,
              "RETAINED",
              null);
      if (entry.nestedRequests && !candidate
          && (text(request, "requestId").isBlank() || text(request, "pagePath").isBlank()
              || text(request, "sourceSha256").isBlank() || !raw.path("request").isObject())) {
        inventory.defer(state, "CONFIRMED_REQUEST_IDENTITY_MISSING");
        state.preparationGap("CONFIRMED_REQUEST_IDENTITY_MISSING", pointer + "/" + index,
            "A confirmed request lacks its saved request or page identity.");
        continue;
      }
      ObjectNode use = state.use("PAGE_OPERATION", entry.entryId, request);
      copyRequest(request, use);
      if (entry.nestedRequests && !candidate) copyText(raw, use, "resolution");
      if (candidate) {
        copyText(raw, use, "resolution");
        if (!use.has("resolution")) use.put("resolution", "UNRESOLVED_REQUEST");
        use.put("candidateState", "CANDIDATE");
      }
      String useRef = use.path("useKey").asText();
      entry.rootUses.add(useRef);
      entry.requestUses.computeIfAbsent(identity, ignored -> new ArrayList<>()).add(useRef);
      entry.requestRecords.add(new Request(identity, useRef, request, inventory));
      inventory.target(useRef);
      state.membership(inventory, List.of(useRef), List.of(), "SAVED_REQUEST_ROOT");

      for (JsonNode sourceUnitId : raw.path("sourceUnitIds")) {
        if (!sourceUnitId.isTextual()) continue;
        SourceUnit unit = entry.frontendById.get(sourceUnitId.textValue());
        if (unit == null) {
          state.membershipForIdentity(
              entry.entryId,
              sourceUnitId.textValue(),
              List.of(useRef),
              List.of(),
              "SAVED_REQUEST_MISSING_UNIT");
          state.preparationGap(
              "SOURCE_UNIT_MISSING", useRef, "Saved request references an unknown frontend unit.");
        } else unit.use(useRef);
      }
      for (JsonNode sourceUnitId : request.path("supportingSourceUnits")) {
        if (sourceUnitId.isTextual()) {
          SourceUnit unit = entry.frontendById.get(sourceUnitId.textValue());
          if (unit != null) unit.use(useRef);
        }
      }
      collectContexts(
          state,
          entry,
          array(raw, "pageContexts"),
          pointer + "/" + index + "/pageContexts",
          contexts,
          false);
      if (raw.path("requestContext").isObject()) {
        ArrayNode one = JSON.createArrayNode().add(raw.path("requestContext"));
        collectContexts(
            state,
            entry,
            one,
            pointer + "/" + index + "/requestContext",
            contexts,
            false);
      }
      recoverRequestPage(state, entry, request, useRef, candidate);
    }
  }

  private void collectCandidateRequests(
      State state,
      Entry entry,
      ArrayNode candidates,
      String pointer,
      ContextRegistry contexts) {
    collectRequestUses(state, entry, candidates, pointer, contexts, true);
  }

  private void recoverRequestPage(
      State state, Entry entry, JsonNode request, String useRef, boolean requiredCandidatePage) {
    String path = text(request, "pagePath");
    String sha = text(request, "sourceSha256");
    if (path.isBlank() || sha.isBlank()) return;
    List<SourceUnit> matchingPageUnits = new ArrayList<>();
    for (SourceUnit known : entry.frontendById.values())
      if (path.equals(known.path) && sha.equals(known.sha256)) matchingPageUnits.add(known);
    if (matchingPageUnits.size() == 1) {
      matchingPageUnits.get(0).use(useRef);
      return;
    }
    String identity = entry.entryId + "\u0000request-page\u0000" + path + "\u0000" + sha;
    if (entry.recoveredRequestPages.containsKey(identity)) {
      entry.recoveredRequestPages.get(identity).use(useRef);
      return;
    }
    Recovery recovered =
        state.recoverWhole(
            path,
            sha,
            text(request, "requestId"),
            requiredCandidatePage,
            "FRONTEND_CONTEXT");
    if (recovered == null) {
      if (!requiredCandidatePage || state.support == null) {
        state.preparationGap(
            "INDEX_DEPENDENCY_GAP",
            useRef,
            "A saved request named a page source but no same-basis full file was available.");
      }
      return;
    }
    SourceUnit unit =
        state.sourceUnit(
            entry.entryId,
            identity,
            "request-page",
            "FRONTEND_CONTEXT",
            languageFor(path),
            recovered.text,
            path,
            sha,
            wholeFileRange(recovered.text),
            "RECOVERED_FULL_FILE",
            "SAVED_REQUEST_PAGE");
    unit.use(useRef);
    entry.recoveredRequestPages.put(identity, unit);
    state.sourceSelection(unit, "SAVED_REQUEST_PAGE");
  }

  private void connectContextUnits(State state, Entry entry, Context context) {
    LinkedHashSet<String> roots = new LinkedHashSet<>();
    for (JsonNode requestId : context.source.path("requestIds")) {
      if (!requestId.isTextual()) continue;
      if (entry.nestedRequests) {
        List<Request> requests = entry.requestRecords.stream()
            .filter(request -> request.requestId().equals(requestId.textValue())).toList();
        // A legacy page context includes requests served by other entries. Only its explicit
        // local members contribute reading roots; it never gains exact instance ownership.
        if (entry.savedPageRequestMembership && requests.isEmpty()) continue;
        if (requests.size() != 1
            || !text(requests.get(0).source(), "pagePath").equals(text(context.source, "pagePath"))
            || !text(requests.get(0).source(), "sourceSha256").equals(text(context.source, "sourceSha256"))
            || (!entry.savedPageRequestMembership
                && !text(requests.get(0).source(), "instanceKey").equals(text(context.source, "instanceKey")))) {
          state.preparationGap("REQUEST_PAGE_IDENTITY_MISMATCH", context.contextId,
              "The saved request and page context do not identify the same page instance.");
          context.conflictingOwnership = true;
          continue;
        }
      }
      List<String> matches = entry.requestUses.get(requestId.textValue());
      if (matches != null) roots.addAll(matches);
    }
    if (roots.size() > 1 && !entry.nestedRequests) {
      context.conflictingOwnership = true;
      state.preparationGap(
          "CONFLICTING_REQUEST_OWNERSHIP",
          context.contextId,
          "One saved page context belongs to more than one request root.");
    } else {
      context.rootUses.addAll(roots);
    }
    for (Inventory inventory : context.inventories)
      for (String root : context.rootUses) {
        inventory.target(root);
        state.membership(inventory, List.of(root), List.of(), entry.savedPageRequestMembership
            ? "SAVED_PAGE_REQUEST_MEMBERSHIP" : "REQUEST_ID_MEMBERSHIP");
      }

    for (JsonNode sourceUnit : context.source.path("sourceUnits")) {
      List<SourceUnit> matches = entry.frontendByPhysical.get(physical(sourceUnit));
      if (matches != null && matches.size() > 1) {
        state.preparationGap(
            "AMBIGUOUS_PAGE_SOURCE_UNIT",
            context.contextId,
            "A saved page source unit matched more than one frontend identity.");
        continue;
      }
      if (matches == null || matches.isEmpty()) {
        SourceUnit recovered = recoverContextUnit(state, entry, sourceUnit, context.contextId);
        if (recovered == null) {
          state.preparationGap(
              "PAGE_SOURCE_UNIT_MISSING",
              context.contextId,
              "Saved page source unit did not match a same-basis frontend unit.");
        } else matches = List.of(recovered);
      }
      if (matches != null) {
        for (SourceUnit unit : matches) for (String root : roots) unit.use(root);
      }
    }
  }

  private SourceUnit recoverContextUnit(
      State state, Entry entry, JsonNode sourceUnit, String contextId) {
    String path = nonblank(text(sourceUnit, "sourcePath"), text(sourceUnit, "path"));
    String sha = text(sourceUnit, "sourceSha256");
    String kind = nonblank(text(sourceUnit, "sourceUnitKind"), "FRONTEND_CONTEXT");
    if (path.isBlank() || sha.isBlank()) return null;
    String identity = entry.entryId + "\u0000context-unit\u0000" + physical(sourceUnit);
    SourceUnit known = entry.recoveredContextUnits.get(identity);
    if (known != null) return known;
    Recovery recovered = state.recoverWhole(path, sha, contextId, false, kind);
    if (recovered == null) return null;
    SourceUnit result =
        state.sourceUnit(
            entry.entryId,
            identity,
            "context-unit",
            kind,
            languageFor(path),
            recovered.text,
            path,
            sha,
            wholeFileRange(recovered.text),
            "RECOVERED_FULL_FILE",
            "SAVED_PAGE_SOURCE_UNIT");
    entry.recoveredContextUnits.put(identity, result);
    state.sourceSelection(result, "SAVED_PAGE_SOURCE_UNIT");
    return result;
  }

  private void prepareSelections(State state, Entry entry, Context context) {
    for (int index = 0; index < array(context.source, "observations").size(); index++) {
      JsonNode observation = array(context.source, "observations").get(index);
      if (!"DIRECT_CALL".equals(text(observation, "kind"))) continue;
      String identity = nonblank(text(observation, "observationId"), context.contextId + ":" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "DIRECT_CALL_SELECTION",
              identity,
              context.inventory.pointer + "/observations/" + index,
              "RETAINED",
              null);
      String selectionKey = state.selection(identity, observation, context);
      ObjectNode selection = state.selectionNodes.get(selectionKey);
      for (String root : context.rootUses) {
        addUnique(selection.withArray("useRefs"), root);
        addUnique(selection.withArray("ownerUseRefs"), root);
      }
      if (context.conflictingOwnership)
        selection.put("candidateState", "CONFLICTING_OWNERSHIP");
      else if (!context.rootUses.isEmpty()) {
        JsonNode root = state.useNodes.get(context.rootUses.get(0));
        if (root != null && root.has("candidateState")) selection.put("candidateState", "CANDIDATE");
      }
      ObjectNode child = state.use("SOURCE_SELECTION", entry.entryId, context.source);
      child.put("instanceKey", context.instanceKey).put("selectionRef", selectionKey);
      ArrayNode parentRefs = child.putArray("parentUseRefs");
      for (String root : context.rootUses) parentRefs.add(root);
      String childRef = child.path("useKey").asText();
      inventory.target(childRef);
      state.membership(inventory, List.of(childRef), List.of(selectionKey), "DIRECT_CALL_SOURCE_SELECTION");
      List<SourceUnit> from = unitsForReference(entry, text(observation, "fromUnitRef"));
      List<SourceUnit> to = unitsForReference(entry, text(observation, "toUnitRef"));
      for (SourceUnit unit : exactUnits(from, to)) {
        unit.selection(selectionKey);
        unit.use(childRef);
      }
      if (!from.isEmpty() && !to.isEmpty()) {
        ObjectNode link = state.link("DIRECT_CALL", from.get(0).ref, to.get(0).ref);
        link.set("actualArguments", visible(array(observation, "actualArguments")));
        link.set("argumentBindings", visible(array(observation, "argumentBindings")));
        copyScalar(observation, link, "candidateState");
      } else {
        inventory.defer(state, "UNRESOLVED_SOURCE_UNIT_REFERENCE");
        state.preparationGap(
            "UNRESOLVED_SOURCE_UNIT_REFERENCE",
            identity,
            "A direct-call source or target reference was not one exact saved frontend unit.");
      }
      for (JsonNode condition : array(context.source, "requestConditions")) {
        selection.withArray("conditions").add(visible(condition));
      }
    }
  }

  private static List<SourceUnit> unitsForReference(Entry entry, String reference) {
    if (reference == null || reference.isBlank()) return List.of();
    int lengthSeparator = reference.lastIndexOf(':');
    int startSeparator = reference.lastIndexOf(':', lengthSeparator - 1);
    int kindSeparator = reference.lastIndexOf(':', startSeparator - 1);
    if (kindSeparator <= 0 || startSeparator <= kindSeparator || lengthSeparator <= startSeparator)
      return List.of();
    String path = reference.substring(0, kindSeparator);
    String kind = reference.substring(kindSeparator + 1, startSeparator);
    int start;
    int length;
    try {
      start = Integer.parseInt(reference.substring(startSeparator + 1, lengthSeparator));
      length = Integer.parseInt(reference.substring(lengthSeparator + 1));
    } catch (NumberFormatException invalidReference) {
      return List.of();
    }
    if (start < 0 || length < 0) return List.of();
    List<SourceUnit> result = new ArrayList<>();
    for (Map.Entry<String, List<SourceUnit>> unit : entry.frontendByPhysical.entrySet()) {
      String[] physical = unit.getKey().split("\u0000", -1);
      if (physical.length == 5
          && path.equals(physical[0])
          && kind.equals(physical[2])
          && Integer.toString(start).equals(physical[3])
          && Integer.toString(length).equals(physical[4])) {
        result.addAll(unit.getValue());
      }
    }
    return result.size() == 1 ? result : List.of();
  }

  private static List<SourceUnit> exactUnits(List<SourceUnit> first, List<SourceUnit> second) {
    LinkedHashSet<SourceUnit> result = new LinkedHashSet<>();
    result.addAll(first);
    result.addAll(second);
    return List.copyOf(result);
  }

  private void prepareFrontendSupportingSources(State state, Entry entry, ArrayNode sources) {
    for (int index = 0; index < sources.size(); index++) {
      JsonNode supporting = sources.get(index);
      JsonNode source = supporting.path("source");
      String body = text(source, "text");
      String identity = nonblank(text(supporting, "sourceUnitId"), "frontend-support-" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "FRONTEND_SUPPORTING_SOURCE",
              identity,
              "/frontend/supportingSources/" + index,
              body.isBlank() ? "DEFERRED_WITH_GAP" : "RETAINED",
              null);
      if (body.isBlank()) {
        inventory.defer(state, "FRONTEND_SUPPORTING_SOURCE_MISSING");
        state.requiredSourceGap(
            "FRONTEND_SUPPORTING_SOURCE_MISSING",
            identity,
            "Saved supporting frontend text was absent.");
        continue;
      }
      state.originalBody(entry.entryId + "\u0000" + identity, body);
      SourceUnit unit =
          state.sourceUnit(
              entry.entryId,
              entry.entryId + "\u0000" + identity,
              identity,
              nonblank(text(supporting, "kind"), "FRONTEND_CONTEXT"),
              languageFor(text(source, "path")),
              body,
              text(source, "path"),
              text(source, "sha256"),
              source,
              "SAVED",
              "SAVED_SUPPORTING_SOURCE");
      for (String root : entry.rootUses) unit.use(root);
      inventory.target(unit.ref);
      state.sourceSelection(unit, "SAVED_SUPPORTING_SOURCE", inventory);
    }
  }

  private void prepareJava(State state, Entry entry, JsonNode original, JsonNode material) {
    Map<String, SourceUnit> methods = new LinkedHashMap<>();
    ArrayNode originalMethods = array(original, "methods");
    ArrayNode materialMethods = array(material, "methods");
    for (int index = 0; index < originalMethods.size(); index++) {
      JsonNode originalMethod = originalMethods.get(index);
      String key = nonblank(text(originalMethod, "methodKey"), "java-method-" + index);
      Inventory inventory =
          state.inventory(entry.entryId, "JAVA_METHOD", key, "/java/methods/" + index, "RETAINED", null);
      JsonNode current = matchingMethod(materialMethods, key, originalMethod);
      JsonNode source = current.path("source");
      String body = text(source, "text");
      if (body.isBlank()) {
        inventory.defer(state, "JAVA_METHOD_BODY_MISSING");
        state.requiredSourceGap("JAVA_METHOD_BODY_MISSING", key, "Saved Java method body was absent.");
        continue;
      }
      state.originalBody(entry.entryId + "\u0000" + key, body);
      SourceUnit unit =
          state.sourceUnit(
              entry.entryId,
              entry.entryId + "\u0000" + key,
              key,
              "BACKEND_IMPLEMENTATION",
              "JAVA",
              body,
              text(source, "path"),
              text(source, "sha256"),
              source,
              "SAVED",
              "SAVED_JAVA_METHOD");
      for (String root : entry.rootUses) unit.use(root);
      methods.put(key, unit);
      entry.registerJavaMethod(key, unit, current);
      inventory.target(unit.ref);
      state.sourceSelection(unit, "SAVED_JAVA_METHOD", inventory);
      moveSyntaxRepresentations(state, key, current);
    }
    Set<String> originalMethodKeys = new LinkedHashSet<>();
    for (JsonNode originalMethod : originalMethods) originalMethodKeys.add(text(originalMethod, "methodKey"));
    for (JsonNode recovered : materialMethods) {
      if (originalMethodKeys.contains(text(recovered, "methodKey"))) continue;
      if (!"CANDIDATE".equals(text(recovered, "recoveryAssociation"))) continue;
      addRecoveredJavaMethod(state, entry, recovered, methods);
    }
    for (int index = 0; index < array(original, "supportingSources").size(); index++) {
      JsonNode supporting = array(original, "supportingSources").get(index);
      String identity =
          nonblank(
              text(supporting, "sourceUnitId"),
              nonblank(text(supporting.path("source"), "path"), "java-support-" + index));
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "JAVA_SUPPORTING_SOURCE", identity, "/java/supportingSources/" + index, "RETAINED", null);
      JsonNode source = supporting.path("source");
      String body = text(source, "text");
      if (body.isBlank()) {
        inventory.defer(state, "JAVA_SUPPORTING_SOURCE_MISSING");
        state.requiredSourceGap(
            "JAVA_SUPPORTING_SOURCE_MISSING", identity, "Saved supporting Java text was absent.");
        continue;
      }
      state.originalBody(entry.entryId + "\u0000" + identity, body);
      SourceUnit unit =
          state.sourceUnit(
              entry.entryId,
              entry.entryId + "\u0000" + identity,
              identity,
              "BACKEND_IMPLEMENTATION",
              "JAVA",
              body,
              text(source, "path"),
              text(source, "sha256"),
              source,
              "SAVED",
              "SAVED_JAVA_SUPPORT");
      for (String root : entry.rootUses) unit.use(root);
      inventory.target(unit.ref);
      state.sourceSelection(unit, "SAVED_JAVA_SUPPORT", inventory);
    }
    prepareJavaCalls(state, entry, original, methods);
    for (int index = 0; index < array(original, "observations").size(); index++) {
      JsonNode observation = array(original, "observations").get(index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "JAVA_OBSERVATION",
              nonblank(text(observation, "observationId"), "java-observation-" + index),
              "/java/observations/" + index,
              "MOVED_PROGRAM_SIDE",
              null);
      state.moveOut(
          nonblank(text(observation, "code"), "JAVA_OBSERVATION"),
          nonblank(text(observation, "observationId"), "java-observation-" + index),
          "Saved diagnostic metadata remains program-side.",
          text(observation, "detail"));
      state.membership(inventory, List.of(), List.of(), "PROGRAM_SIDE_DIAGNOSTIC");
    }
  }

  private void addRecoveredJavaMethod(
      State state, Entry entry, JsonNode method, Map<String, SourceUnit> methods) {
    String key = text(method, "methodKey");
    if (key.isBlank() || methods.containsKey(key)) return;
    JsonNode source = method.path("source");
    String body = text(source, "text");
    if (body.isBlank()) return;
    SourceUnit unit =
        state.sourceUnit(
            entry.entryId,
            entry.entryId + "\u0000recovered\u0000" + key,
            key,
            "BACKEND_IMPLEMENTATION",
            "JAVA",
            body,
            text(source, "path"),
            text(source, "sha256"),
            source,
            "CANDIDATE",
            "DIRECTED_JAVA_RECOVERY");
    state.addedSource(
        entry.entryId,
        "HYDRATED_JAVA_METHOD",
        key,
        text(source, "path"),
        text(source, "sha256"),
        body,
        "DIRECTED_JAVA_RECOVERY");
    state.addedSourceTarget(entry.entryId, "HYDRATED_JAVA_METHOD", key, unit.ref);
    for (String root : entry.rootUses) unit.use(root);
    methods.put(key, unit);
    entry.registerJavaMethod(key, unit, method);
    state.sourceSelection(unit, "DIRECTED_JAVA_RECOVERY");
  }

  private void moveSyntaxRepresentations(State state, String methodKey, JsonNode method) {
    for (String field : List.of("controls", "exits")) {
      for (JsonNode syntax : array(method, field)) {
        state.moveOut(
            "DUPLICATE_SYNTAX_REPRESENTATION",
            methodKey,
            "The complete Java body retains this syntax; its duplicate tree is program-side.",
            text(syntax, "expression"));
      }
    }
  }

  private void prepareJavaCalls(
      State state, Entry entry, JsonNode original, Map<String, SourceUnit> methods) {
    for (int index = 0; index < array(original, "calls").size(); index++) {
      JsonNode call = array(original, "calls").get(index);
      String identity = nonblank(text(call, "callKey"), "java-call-" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId, "JAVA_CALL", identity, "/java/calls/" + index, "MOVED_PROGRAM_SIDE", null);
      String caller = text(call, "callerMethodKey");
      SourceUnit from = methods.get(caller);
      boolean linked = false;
      for (JsonNode target : array(call, "targets")) {
        SourceUnit to = methods.get(text(target, "methodKey"));
        if (from == null || to == null) continue;
        ObjectNode link = state.link("JAVA_CALL", from.ref, to.ref);
        copyScalar(call, link, "resolution");
        copyScalar(call, link, "candidateState");
        linked = true;
      }
      if (!linked) {
        state.moveOut(
            "JAVA_CALL_NAVIGATION",
            identity,
            "Saved call navigation has no complete source-unit pair in this preparation.",
            "");
      }
      state.membership(inventory, List.of(), List.of(), "PROGRAM_SIDE_CALL_NAVIGATION");
    }
  }

  private void preparePersistence(State state, Entry entry, JsonNode original, JsonNode material) {
    Map<String, OntologyXmlClosure.Resource> resources = new LinkedHashMap<>();
    List<OntologyXmlClosure.Resource> allResources = new ArrayList<>();
    Map<String, List<Inventory>> resourceInventories = new LinkedHashMap<>();
    Map<String, List<Inventory>> statementInventories = new LinkedHashMap<>();
    Map<String, List<Inventory>> bindingInventories = new LinkedHashMap<>();
    for (int index = 0; index < array(original, "resources").size(); index++) {
      JsonNode raw = array(original, "resources").get(index);
      String path = nonblank(text(raw, "resourcePath"), "xml-resource-" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "PERSISTENCE_RESOURCE",
              path,
              "/persistence/resources/" + index,
              "RETAINED",
              null);
      resourceInventories.computeIfAbsent(path, ignored -> new ArrayList<>()).add(inventory);
      String rawSource = text(raw, "rawSource");
      if (rawSource.isBlank()) {
        inventory.defer(state, "PERSISTENCE_RESOURCE_BODY_MISSING");
        state.requiredSourceGap(
            "PERSISTENCE_RESOURCE_BODY_MISSING",
            path,
            "Saved mapper XML text was absent.");
      } else state.originalBody(entry.entryId + "\u0000" + path, rawSource);
    }
    for (int index = 0; index < array(original, "statements").size(); index++) {
      JsonNode statement = array(original, "statements").get(index);
      String statementRef = nonblank(text(statement, "statementRef"), "statement-" + index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "PERSISTENCE_STATEMENT",
              statementRef,
              "/persistence/statements/" + index,
              "RETAINED",
              null);
      statementInventories.computeIfAbsent(statementRef, ignored -> new ArrayList<>()).add(inventory);
    }
    for (int index = 0; index < array(original, "bindings").size(); index++) {
      JsonNode binding = array(original, "bindings").get(index);
      String bindingKey = nonblank(text(binding, "bindingKey"), text(binding, "methodKey"));
      if (bindingKey.isBlank()) bindingKey = "binding-" + index;
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "PERSISTENCE_BINDING",
              bindingKey,
              "/persistence/bindings/" + index,
              "RETAINED",
              null);
      bindingInventories.computeIfAbsent(bindingKey, ignored -> new ArrayList<>()).add(inventory);
    }

    Set<String> materialResourcePaths = new LinkedHashSet<>();
    for (int index = 0; index < array(material, "resources").size(); index++) {
      JsonNode raw = array(material, "resources").get(index);
      String path = nonblank(text(raw, "resourcePath"), "xml-resource-" + index);
      materialResourcePaths.add(path);
      List<Inventory> originals = resourceInventories.getOrDefault(path, List.of());
      if (originals.isEmpty()) {
        state.addedSource(
            entry.entryId,
            "HYDRATED_PERSISTENCE_RESOURCE",
            path,
            path,
            "",
            text(raw, "rawSource"),
            "DIRECTED_PERSISTENCE_RECOVERY");
      }
      try {
        OntologyXmlClosure.Resource resource =
            OntologyXmlClosure.resource(path, text(raw, "namespace"), text(raw, "rawSource"));
        resources.put(path, resource);
        allResources.add(resource);
      } catch (IllegalArgumentException rejected) {
        for (Inventory inventory : originals) inventory.defer(state, "XML_PARSE_REJECTED");
        state.preparationGap(
            "XML_PARSE_REJECTED", path, "Saved mapper XML could not be safely selected.");
      }
    }
    for (Map.Entry<String, List<Inventory>> originalResource : resourceInventories.entrySet()) {
      if (materialResourcePaths.contains(originalResource.getKey())) continue;
      for (Inventory inventory : originalResource.getValue())
        inventory.defer(state, "PERSISTENCE_RESOURCE_MISSING");
      state.requiredSourceGap(
          "PERSISTENCE_RESOURCE_MISSING",
          originalResource.getKey(),
          "An original mapper resource was absent from the material under preparation.");
    }

    Map<String, List<SourceUnit>> statementRoots = new LinkedHashMap<>();
    Map<String, List<StatementRoot>> statementRootDetails = new LinkedHashMap<>();
    Set<String> materialStatementRefs = new LinkedHashSet<>();
    for (int index = 0; index < array(material, "statements").size(); index++) {
      JsonNode statement = array(material, "statements").get(index);
      String statementRef = nonblank(text(statement, "statementRef"), "statement-" + index);
      materialStatementRefs.add(statementRef);
      List<Inventory> originalStatements = statementInventories.getOrDefault(statementRef, List.of());
      if (originalStatements.isEmpty()) {
        state.addedSource(
            entry.entryId,
            "HYDRATED_PERSISTENCE_STATEMENT",
            statementRef,
            text(statement, "resourceRef"),
            "",
            "",
            "DIRECTED_PERSISTENCE_RECOVERY");
      }
      OntologyXmlClosure.Resource resource = resources.get(text(statement, "resourceRef"));
      if (resource == null) {
        for (Inventory inventory : originalStatements)
          inventory.defer(state, "XML_ROOT_RESOURCE_MISSING");
        state.preparationGap(
            "XML_ROOT_RESOURCE_MISSING", statementRef, "The saved statement resource was unavailable.");
        continue;
      }
      List<Element> roots =
          OntologyXmlClosure.roots(
              resource,
              text(statement, "statementKind"),
              text(statement, "statementId"),
              text(statement, "databaseId"));
      if (roots.size() != 1) {
        for (Inventory inventory : originalStatements)
          inventory.defer(state, roots.isEmpty() ? "XML_ROOT_MISSING" : "XML_ROOT_AMBIGUOUS");
        state.preparationGap(
            roots.isEmpty() ? "XML_ROOT_MISSING" : "XML_ROOT_AMBIGUOUS",
            statementRef,
            "The saved mapper statement did not select one exact XML root.");
        continue;
      }
      List<OntologyXmlClosure.Reference> supplied = new ArrayList<>();
      for (JsonNode dependency : array(statement, "dependencyRefs")) {
        supplied.add(
            new OntologyXmlClosure.Reference(
                text(dependency, "kind"), text(dependency, "reference"), text(dependency, "resolution")));
      }
      OntologyXmlClosure.Result closure = OntologyXmlClosure.close(resource, roots.get(0), allResources, supplied);
      for (OntologyXmlClosure.Gap gap : closure.gaps())
        state.preparationGap(gap.code(), statementRef, gap.detail());
      List<Inventory> linkedOriginals = new ArrayList<>(originalStatements);
      linkedOriginals.addAll(resourceInventories.getOrDefault(resource.path(), List.of()));
      for (OntologyXmlClosure.Piece piece : closure.pieces()) {
        SourceUnit unit =
            state.sourceUnit(
                entry.entryId,
                entry.entryId
                    + "\u0000xml\u0000"
                    + piece.resource().path()
                    + "\u0000"
                    + piece.start()
                    + "\u0000"
                    + piece.length(),
                statementRef,
                "PERSISTENCE",
                "XML",
                piece.text(),
                piece.resource().path(),
                "",
                range(piece.start(), piece.length()),
                originalStatements.isEmpty()
                    ? "HYDRATED_XML_CLOSURE"
                    : piece.exact() ? "SAVED_XML_CLOSURE" : "WHOLE_RESOURCE_FALLBACK",
                "XML_DEPENDENCY_CLOSURE");
        for (String root : entry.rootUses) unit.use(root);
        for (Inventory inventory : linkedOriginals) inventory.target(unit.ref);
        state.sourceSelection(unit, "XML_DEPENDENCY_CLOSURE", linkedOriginals);
        if (originalStatements.isEmpty())
          state.addedSourceTarget(
              entry.entryId, "HYDRATED_PERSISTENCE_STATEMENT", statementRef, unit.ref);
        if (resourceInventories.getOrDefault(piece.resource().path(), List.of()).isEmpty())
          state.addedSourceTarget(
              entry.entryId,
              "HYDRATED_PERSISTENCE_RESOURCE",
              piece.resource().path(),
              unit.ref);
        if (piece.element() == roots.get(0)) {
          String rootIdentity = statementIdentity(statement);
          statementRoots.computeIfAbsent(rootIdentity, ignored -> new ArrayList<>()).add(unit);
          statementRootDetails
              .computeIfAbsent(rootIdentity, ignored -> new ArrayList<>())
              .add(new StatementRoot(statement, resource, roots.get(0), unit, piece.exact()));
        }
      }
      for (Inventory inventory : resourceInventories.getOrDefault(resource.path(), List.of()))
        inventory.project("SELECTED_XML_CLOSURE");
    }
    for (Map.Entry<String, List<Inventory>> originalStatement : statementInventories.entrySet()) {
      if (materialStatementRefs.contains(originalStatement.getKey())) continue;
      for (Inventory inventory : originalStatement.getValue())
        inventory.defer(state, "PERSISTENCE_STATEMENT_MISSING");
      state.requiredSourceGap(
          "PERSISTENCE_STATEMENT_MISSING",
          originalStatement.getKey(),
          "An original mapper statement was absent from the material under preparation.");
    }

    for (int index = 0; index < array(material, "bindings").size(); index++) {
      JsonNode binding = array(material, "bindings").get(index);
      String bindingKey = nonblank(text(binding, "bindingKey"), text(binding, "methodKey"));
      if (bindingKey.isBlank()) bindingKey = "binding-" + index;
      List<Inventory> originals = bindingInventories.getOrDefault(bindingKey, List.of());
      if (originals.isEmpty()) {
        state.addedSource(
            entry.entryId,
            "HYDRATED_PERSISTENCE_BINDING",
            bindingKey,
            "",
            "",
            "",
            "DIRECTED_PERSISTENCE_RECOVERY");
      }
      String methodKey = text(binding, "methodKey");
      SavedJavaMethod savedMethod = entry.uniqueJavaMethod(methodKey);
      SourceUnit method = savedMethod == null ? null : savedMethod.unit();
      List<String> links = new ArrayList<>();
      if (method != null) {
        for (JsonNode statementRef : array(binding, "statementRefs")) {
          String rootIdentity = statementIdentity(statementRef);
          List<SourceUnit> roots = statementRoots.getOrDefault(rootIdentity, List.of());
          List<StatementRoot> rootDetails =
              statementRootDetails.getOrDefault(rootIdentity, List.of());
          for (int rootIndex = 0; rootIndex < roots.size(); rootIndex++) {
            SourceUnit root = roots.get(rootIndex);
            ObjectNode link = state.link("PERSISTENCE_BINDING", method.ref, root.ref);
            copyScalar(binding, link, "candidateNature");
            if (link.has("candidateNature"))
              link.put("candidateState", link.path("candidateNature").asText());
            links.add(link.path("linkRef").asText());
            if (originals.isEmpty())
              state.addedSourceTarget(
                  entry.entryId,
                  "HYDRATED_PERSISTENCE_BINDING",
                  bindingKey,
                  link.path("linkRef").asText());
            if (rootDetails.size() == 1 && rootIndex == 0) {
              if (savedMethod != null) {
                prepareWriteBindings(
                    state,
                    entry,
                    binding,
                    bindingKey,
                    rootDetails.get(0),
                    savedMethod,
                    link.path("linkRef").asText());
              } else {
                state.writeBindingDiagnostic(
                    root.ref,
                    "WRITE_BINDING_METHOD_AMBIGUOUS",
                    "The mapper binding did not select one unique saved Java method.");
              }
            }
          }
          if (roots.size() == 1 && rootDetails.size() != 1) {
            state.writeBindingDiagnostic(
                roots.get(0).ref,
                "WRITE_BINDING_ROOT_IDENTITY_UNAVAILABLE",
                "The selected persistence root had no unique exact XML identity for finite write proof.");
          } else if (roots.size() != 1 && !roots.isEmpty()) {
            for (SourceUnit root : roots)
              state.writeBindingDiagnostic(
                  root.ref,
                  "WRITE_BINDING_ROOT_AMBIGUOUS",
                  "The mapper binding did not select one unique XML statement root.");
          }
        }
      }
      if (links.isEmpty()) {
        for (Inventory inventory : originals)
          inventory.defer(state, "UNRESOLVED_PERSISTENCE_BINDING");
        state.preparationGap(
            "UNRESOLVED_PERSISTENCE_BINDING",
            bindingKey,
            "A saved mapper binding had no exact Java method and selected statement root.");
      } else {
        for (Inventory inventory : originals) {
          for (String link : links) inventory.target(link);
          inventory.project("PERSISTENCE_BINDING_LINK");
          state.membership(inventory, List.of(), List.of(), "PERSISTENCE_BINDING_LINK");
        }
      }
    }
    for (int index = 0; index < array(original, "sqlAnalyses").size(); index++) {
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "SQL_ANALYSIS",
              "sql-analysis-" + index,
              "/persistence/sqlAnalyses/" + index,
              "MOVED_PROGRAM_SIDE",
              null);
      state.moveOut(
          "SQL_ANALYSIS",
          "sql-analysis-" + index,
          "Saved SQL analysis remains program-side; selected XML is retained separately.",
          array(original, "sqlAnalyses").get(index).toString());
      state.membership(inventory, List.of(), List.of(), "PROGRAM_SIDE_SQL_ANALYSIS");
    }
    for (int index = 0; index < array(original, "diagnostics").size(); index++) {
      JsonNode diagnostic = array(original, "diagnostics").get(index);
      Inventory inventory =
          state.inventory(
              entry.entryId,
              "PERSISTENCE_DIAGNOSTIC",
              nonblank(text(diagnostic, "diagnosticId"), "persistence-diagnostic-" + index),
              "/persistence/diagnostics/" + index,
              "MOVED_PROGRAM_SIDE",
              null);
      state.moveOut(
          "PERSISTENCE_DIAGNOSTIC",
          nonblank(text(diagnostic, "diagnosticId"), "persistence-diagnostic-" + index),
          "Saved diagnostic metadata remains program-side.",
          text(diagnostic, "detail"));
      state.membership(inventory, List.of(), List.of(), "PROGRAM_SIDE_DIAGNOSTIC");
    }
  }

  private void prepareWriteBindings(
      State state,
      Entry entry,
      JsonNode binding,
      String mapperBindingKey,
      StatementRoot root,
      SavedJavaMethod savedMethod,
      String linkRef) {
    if (!"EXACT_NAMESPACE_AND_METHOD_ID".equals(text(binding, "candidateNature"))) {
      state.writeBindingDiagnostic(
          root.unit().ref,
          "WRITE_BINDING_CANDIDATE_NATURE_NOT_EXACT",
          "The saved mapper binding is not an exact namespace-and-method identity.");
      return;
    }
    if (!root.exact()) {
      state.writeBindingDiagnostic(
          root.unit().ref,
          "WRITE_BINDING_ROOT_SOURCE_NOT_EXACT",
          "Finite write proof requires the exact selected XML statement body.");
      return;
    }
    String methodKey = text(binding, "methodKey");
    MethodIdentity method = methodIdentity(state, savedMethod, methodKey);
    String bindingNamespace = text(binding, "javaInterfaceFqn");
    String statementNamespace = text(root.statement(), "namespace");
    if (method == null
        || !method.ownerFqn().equals(bindingNamespace)
        || !method.ownerFqn().equals(statementNamespace)
        || !method.ownerFqn().equals(root.resource().namespace())
        || !method.name().equals(text(root.statement(), "statementId"))) {
      state.writeBindingDiagnostic(
          root.unit().ref,
          "WRITE_BINDING_IDENTITY_MISMATCH",
          "The exact binding flag disagreed with the saved Java method, namespace, or statement identity.");
      return;
    }
    OntologyXmlWriteBindings.Result result =
        OntologyXmlWriteBindings.extract(
            root.root(),
            root.unit().text,
            root.unit().ref,
            entry.entryId,
            mapperBindingKey,
            text(root.statement(), "statementRef"),
            methodKey,
            linkRef,
            text(binding, "candidateNature"),
            entry.rootUses);
    state.recordWriteBindings(result);
  }

  private static MethodIdentity methodIdentity(
      State state, SavedJavaMethod savedMethod, String methodKey) {
    String savedName = text(savedMethod.declaration(), "name");
    String savedOwner = text(savedMethod.declaration(), "declaringType");
    if (methodKey.isBlank() || savedName.isBlank() || savedOwner.isBlank()) return null;
    if (state.support == null) {
      return explicitlyQualifiedType(savedOwner) ? new MethodIdentity(savedOwner, savedName) : null;
    }

    SourceRange savedRange = sourceRange(savedMethod.unit().range);
    if (savedRange == null || savedMethod.unit().path.isBlank() || savedMethod.unit().text.isBlank()) {
      return null;
    }
    OntologySourceSupport.SourceSlice actual =
        state
            .support
            .slice(savedMethod.unit().path, savedRange)
            .filter(slice -> savedMethod.unit().path.equals(slice.path()))
            .filter(
                slice ->
                    savedRange.startOffsetUtf16() == slice.startOffsetUtf16()
                        && savedRange.lengthUtf16() == slice.lengthUtf16())
            .filter(slice -> savedMethod.unit().text.equals(slice.text()))
            .orElse(null);
    if (actual == null
        || (!savedMethod.unit().sha256.isBlank()
            && !savedMethod.unit().sha256.equals(actual.sha256()))) {
      return null;
    }

    List<JavaDeclarationCatalog.MethodDeclarationView> declarations =
        state.support.catalog().methods().stream()
            .filter(candidate -> methodKey.equals(candidate.methodKey()))
            .filter(candidate -> savedName.equals(candidate.name()))
            .filter(candidate -> savedMethod.unit().path.equals(candidate.sourcePath()))
            .filter(candidate -> savedRange.equals(candidate.sourceRange()))
            .filter(
                candidate ->
                    !explicitlyQualifiedType(savedOwner)
                        || savedOwner.equals(candidate.declaringType()))
            .toList();
    if (declarations.size() != 1) return null;
    JavaDeclarationCatalog.MethodDeclarationView declaration = declarations.get(0);

    List<JavaDeclarationCatalog.TypeDeclaration> owners =
        state.support.catalog().types().stream()
            .filter(candidate -> candidate.methodKeys().contains(methodKey))
            .filter(candidate -> savedMethod.unit().path.equals(candidate.sourcePath()))
            .filter(candidate -> contains(candidate.sourceRange(), savedRange))
            .filter(candidate -> candidate.qualifiedName() != null && !candidate.qualifiedName().isBlank())
            .filter(candidate -> candidate.qualifiedName().equals(declaration.declaringType()))
            .toList();
    return owners.size() == 1 ? new MethodIdentity(owners.get(0).qualifiedName(), savedName) : null;
  }

  private static boolean explicitlyQualifiedType(String declaringType) {
    int separator = declaringType.lastIndexOf('.');
    return separator > 0 && separator < declaringType.length() - 1;
  }

  private static SourceRange sourceRange(JsonNode range) {
    int start = range.path("startOffsetUtf16").asInt(-1);
    int length = range.path("lengthUtf16").asInt(-1);
    if (start < 0 || length < 0) return null;
    int startLine = range.path("startLine").asInt(1);
    int endLine = range.path("endLine").asInt(startLine);
    if (startLine < 1 || endLine < startLine) return null;
    return new SourceRange(start, length, startLine, endLine);
  }

  private static boolean contains(SourceRange container, SourceRange contained) {
    return container.startOffsetUtf16() <= contained.startOffsetUtf16()
        && container.startOffsetUtf16() + container.lengthUtf16()
            >= contained.startOffsetUtf16() + contained.lengthUtf16();
  }

  private void prepareExplicitDependencies(State state) {
    if (state.support == null) return;
    for (OntologySourceSupport.FrontendDependency dependency : state.support.frontendDependencies()) {
      Entry entry = state.entries.get(dependency.ownerEntryId());
      SourceUnit trigger =
          entry == null ? null : entry.frontendById.get(dependency.triggerUnitId());
      if (trigger == null) {
        state.dependencyProblem(
            dependency,
            "TRIGGER_UNIT_MISSING",
            "The declared dependency trigger is not an original saved frontend unit.");
        continue;
      }
      Recovery recovered =
          state.recoverWhole(
              dependency.path(), dependency.sha256(), dependency.triggerUnitId(), dependency.required(), dependency.role());
      if (recovered == null) continue;
      String identity =
          dependency.ownerEntryId()
              + "\u0000dependency\u0000"
              + dependency.triggerUnitId()
              + "\u0000"
              + dependency.path()
              + "\u0000"
              + dependency.sha256()
              + "\u0000"
              + dependency.role();
      SourceUnit unit =
          state.sourceUnit(
              dependency.ownerEntryId(),
              identity,
              "dependency",
              dependency.role(),
              languageFor(dependency.path()),
              recovered.text,
              dependency.path(),
              dependency.sha256(),
              wholeFileRange(recovered.text),
              "RECOVERED_DEPENDENCY",
              "EXPLICIT_FRONTEND_DEPENDENCY");
      for (String useRef : trigger.useRefs) unit.use(useRef);
      for (String selectionRef : trigger.selectionRefs) unit.selection(selectionRef);
      state.sourceSelection(unit, "EXPLICIT_FRONTEND_DEPENDENCY");
    }
  }

  private void inventoryUnhandledTopLevel(State state, String entryId, JsonNode entry) {
    for (String group : List.of("sourceRefs", "coverage")) {
      JsonNode value = entry.get(group);
      if (value == null || value.isNull()) continue;
      Inventory inventory =
          state.inventory(
              entryId,
              "ENTRY_" + group.toUpperCase(Locale.ROOT),
              entryId + ":" + group,
              "/" + group,
              "MOVED_PROGRAM_SIDE",
              null);
      state.moveOut(
          "ENTRY_" + group.toUpperCase(Locale.ROOT),
          entryId + ":" + group,
          "Saved source-reference or coverage navigation remains program-side.",
          value.toString());
      state.membership(inventory, List.of(), List.of(), "PROGRAM_SIDE_NAVIGATION");
    }
  }

  private static JsonNode matchingMethod(ArrayNode methods, String key, JsonNode fallback) {
    for (JsonNode method : methods) if (key.equals(text(method, "methodKey"))) return method;
    return fallback;
  }

  private static boolean matchesSavedRange(String full, JsonNode range, String saved) {
    int start = range.path("startOffsetUtf16").asInt(-1);
    int length = range.path("lengthUtf16").asInt(-1);
    return start >= 0
        && length >= 0
        && start <= full.length()
        && length <= full.length() - start
        && saved.equals(full.substring(start, start + length));
  }

  private static void copyRequest(JsonNode request, ObjectNode target) {
    for (String field : REQUEST_FIELDS) {
      JsonNode value = request.get(field);
      if (value == null || value.isMissingNode()) continue;
      target.set(field, visible(value));
    }
  }

  private static void copyScalar(JsonNode source, ObjectNode target, String field) {
    JsonNode value = source.get(field);
    if (value != null && value.isValueNode()) target.set(field, value.deepCopy());
  }

  private static void copyText(JsonNode source, ObjectNode target, String field) {
    if (source.path(field).isTextual()) target.put(field, source.path(field).textValue());
  }

  private static JsonNode visible(JsonNode source) {
    if (source.isObject()) {
      ObjectNode result = JSON.createObjectNode();
      source
          .fields()
          .forEachRemaining(
              field -> {
                if (!PROVENANCE_FIELDS.contains(field.getKey())) result.set(field.getKey(), visible(field.getValue()));
              });
      return result;
    }
    if (source.isArray()) {
      ArrayNode result = JSON.createArrayNode();
      for (JsonNode item : source) result.add(visible(item));
      return result;
    }
    return source.deepCopy();
  }

  private static ArrayNode array(JsonNode node, String field) {
    JsonNode value = node == null ? null : node.get(field);
    return value instanceof ArrayNode result ? result : JSON.createArrayNode();
  }

  private static String text(JsonNode node, String field) {
    return node != null && node.path(field).isTextual() ? node.path(field).textValue() : "";
  }

  private static String nonblank(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }

  private static String languageFor(String path) {
    String normalized = path == null ? "" : path.toLowerCase(Locale.ROOT);
    if (normalized.endsWith(".java")) return "JAVA";
    if (normalized.endsWith(".xml")) return "XML";
    if (normalized.endsWith(".vue") || normalized.endsWith(".js") || normalized.endsWith(".ts"))
      return "JAVASCRIPT";
    return "TEXT";
  }

  private static String physical(JsonNode unit) {
    return physical(
        nonblank(text(unit, "sourcePath"), text(unit, "path")),
        text(unit, "sourceSha256"),
        text(unit, "sourceUnitKind"),
        unit.path("sourceUnitRange"));
  }

  private static String physical(String path, String sha, String kind, JsonNode range) {
    return path
        + "\u0000"
        + sha
        + "\u0000"
        + kind
        + "\u0000"
        + range.path("startOffsetUtf16").asInt(-1)
        + "\u0000"
        + range.path("lengthUtf16").asInt(-1);
  }

  private static String physicalContext(JsonNode context) {
    return text(context, "pagePath")
        + "\u0000"
        + text(context, "sourceSha256")
        + "\u0000"
        + text(context, "instanceKey");
  }

  private static String statementIdentity(JsonNode statement) {
    return text(statement, "statementRef") + "\u0000" + text(statement, "databaseId");
  }

  private static boolean independentPageContext(JsonNode context) {
    if (array(context, "requestIds").size() > 0) return false;
    for (JsonNode observation : array(context, "observations"))
      if ("DIRECT_CALL".equals(text(observation, "kind"))) return false;
    return true;
  }

  private static ObjectNode range(int start, int length) {
    return JSON.createObjectNode().put("startOffsetUtf16", start).put("lengthUtf16", length);
  }

  private static ObjectNode wholeFileRange(String text) {
    int lines = 1;
    for (int index = 0; index < text.length(); index++) if (text.charAt(index) == '\n') lines++;
    return JSON.createObjectNode()
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("startLine", 1)
        .put("endLine", lines);
  }

  private static void addUnique(ArrayNode values, String value) {
    for (JsonNode existing : values) if (value.equals(existing.asText())) return;
    values.add(value);
  }

  private static final class Entry {
    final String entryId;
    boolean nestedRequests;
    boolean savedPageRequestMembership;
    final List<String> rootUses = new ArrayList<>();
    final Map<String, SourceUnit> frontendById = new LinkedHashMap<>();
    final Map<String, List<SourceUnit>> frontendByPhysical = new LinkedHashMap<>();
    final Map<String, List<String>> requestUses = new LinkedHashMap<>();
    final List<Request> requestRecords = new ArrayList<>();
    final List<Context> contexts = new ArrayList<>();
    final Map<String, SourceUnit> recoveredRequestPages = new LinkedHashMap<>();
    final Map<String, SourceUnit> recoveredContextUnits = new LinkedHashMap<>();
    final Map<String, SourceUnit> javaMethods = new LinkedHashMap<>();
    final Map<String, List<SavedJavaMethod>> javaMethodsByKey = new LinkedHashMap<>();

    Entry(String entryId) {
      this.entryId = entryId;
    }

    void registerJavaMethod(String methodKey, SourceUnit method, JsonNode declaration) {
      javaMethods.put(methodKey, method);
      javaMethodsByKey
          .computeIfAbsent(methodKey, ignored -> new ArrayList<>())
          .add(new SavedJavaMethod(method, declaration));
    }

    SavedJavaMethod uniqueJavaMethod(String methodKey) {
      List<SavedJavaMethod> methods = javaMethodsByKey.getOrDefault(methodKey, List.of());
      return methods.size() == 1 ? methods.get(0) : null;
    }
  }

  private static final class Context {
    final JsonNode source;
    final Inventory inventory;
    final List<Inventory> inventories = new ArrayList<>();
    final String contextId;
    final String instanceKey;
    final List<String> rootUses = new ArrayList<>();
    boolean conflictingOwnership;

    Context(JsonNode source, Inventory inventory, String contextId) {
      this.source = source;
      this.inventory = inventory;
      this.inventories.add(inventory);
      this.contextId = contextId;
      this.instanceKey = nonblank(text(source, "instanceKey"), contextId);
    }
  }

  /** Keeps physical context de-duplication separate from exact top-level contextId references. */
  private static final class ContextRegistry {
    final Map<String, Context> byPhysical = new LinkedHashMap<>();
    final Map<String, List<Context>> topLevelById = new LinkedHashMap<>();

    void register(String contextId, Context context) {
      List<Context> contexts = topLevelById.computeIfAbsent(contextId, ignored -> new ArrayList<>());
      if (!contexts.contains(context)) contexts.add(context);
    }

    List<Context> contexts() {
      return List.copyOf(byPhysical.values());
    }
  }

  private record Request(String requestId, String useRef, JsonNode source, Inventory inventory) {}

  private record SavedJavaMethod(SourceUnit unit, JsonNode declaration) {}

  private record MethodIdentity(String ownerFqn, String name) {}

  private record StatementRoot(
      JsonNode statement,
      OntologyXmlClosure.Resource resource,
      Element root,
      SourceUnit unit,
      boolean exact) {}

  private static final class Inventory {
    final String entryId;
    final String identity;
    final ObjectNode row;
    final String pointer;

    Inventory(String entryId, String identity, ObjectNode row, String pointer) {
      this.entryId = entryId;
      this.identity = identity;
      this.row = row;
      this.pointer = pointer;
    }

    void target(String sourceRef) {
      addUnique(row.withArray("targetSourceRefs"), sourceRef);
    }

    void project(String reason) {
      row.put("disposition", "PROJECTED").put("reason", reason);
    }

    void defer(State state, String gap) {
      row.put("disposition", "DEFERRED_WITH_GAP").put("reason", gap);
      state.partial = true;
    }
  }

  private static final class SourceUnit {
    final String entryId;
    final String ref;
    final ObjectNode node;
    final String bodyRef;
    final String language;
    final String text;
    final String path;
    final String sha256;
    final JsonNode range;
    final List<String> useRefs = new ArrayList<>();
    final List<String> selectionRefs = new ArrayList<>();

    SourceUnit(
        String entryId,
        String ref,
        ObjectNode node,
        String bodyRef,
        String language,
        String text,
        String path,
        String sha256,
        JsonNode range) {
      this.entryId = entryId;
      this.ref = ref;
      this.node = node;
      this.bodyRef = bodyRef;
      this.language = language;
      this.text = text;
      this.path = path;
      this.sha256 = sha256;
      this.range = range == null ? JSON.createObjectNode() : range.deepCopy();
    }

    void use(String useRef) {
      if (useRef == null || useRef.isBlank() || useRefs.contains(useRef)) return;
      useRefs.add(useRef);
      node.withArray("useRefs").add(useRef);
    }

    void selection(String selectionRef) {
      if (selectionRef == null || selectionRef.isBlank() || selectionRefs.contains(selectionRef)) return;
      selectionRefs.add(selectionRef);
      node.withArray("selectionRefs").add(selectionRef);
    }
  }

  private record Recovery(String text, String sha256) {}

  private record ProjectionSource(SourceUnit unit, int startOffsetUtf16, int lengthUtf16) {
    String physicalIdentity() {
      return unit.path
          + "\u0000"
          + unit.sha256
          + "\u0000"
          + startOffsetUtf16
          + "\u0000"
          + lengthUtf16;
    }
  }

  private static final class State {
    private static final String SOURCE_GAP_SEPARATOR = "\n[[NON_SOURCE_GAP]]\n";
    final OntologyEvidenceCorpus corpus;
    final OntologyEvidenceCorpus.EntryBytes entryBytes;
    final List<String> originalEntryIds = new ArrayList<>();
    final OntologySourceSupport support;
    final NodeFrontendSyntaxTool frontendSyntaxTool;
    final boolean sourceAligned;
    final boolean nestedRequests;
    final ObjectNode input = JSON.createObjectNode();
    final ObjectNode receipt = JSON.createObjectNode();
    final ObjectNode sourceMap = JSON.createObjectNode();
    final ArrayNode bodies = input.putArray("bodyStore");
    final ArrayNode units = input.putArray("sourceUnits");
    final ArrayNode uses = input.putArray("useInventory");
    final ArrayNode selections = input.putArray("selectionInventory");
    final ArrayNode links = input.putArray("necessaryLinks");
    final ArrayNode gaps = input.putArray("technicalGaps");
    final ArrayNode originalInventory = receipt.putArray("originalInventory");
    final ArrayNode useMembership = receipt.putArray("useMembership");
    final ArrayNode sourceSelection = receipt.putArray("sourceSelection");
    final ArrayNode recoveredSources = receipt.putArray("recoveredSources");
    final ArrayNode addedSources = receipt.putArray("addedSources");
    final ArrayNode movedOut = receipt.putArray("movedOut");
    final ArrayNode unresolvedDependencies = receipt.putArray("unresolvedDependencies");
    final ArrayNode fidelityChecks = receipt.putArray("fidelityChecks");
    final ArrayNode completenessChecks = receipt.putArray("completenessChecks");
    final ArrayNode hydrationDiagnostics = receipt.putArray("hydrationDiagnostics");
    final ArrayNode frontendProjection = receipt.putArray("frontendProjection");
    final ObjectNode actualMeasurements = receipt.putObject("actualMeasurements");
    final ObjectNode aliases = sourceMap.putObject("aliases");
    final ArrayNode sourceUnitAliases = aliases.putArray("sourceUnits");
    final ArrayNode useAliases = aliases.putArray("uses");
    final ArrayNode selectionAliases = aliases.putArray("selections");
    final ArrayNode bodyOrigins = sourceMap.putArray("bodyOrigins");
    final ArrayNode locators = sourceMap.putArray("sourceLocators");
    final ArrayNode originalEntries = sourceMap.putArray("originalEntries");
    final ArrayNode originalBodies = sourceMap.putArray("originalBodies");
    final ArrayNode projectionSegments = sourceMap.putArray("projectionSegments");
    final ArrayNode literalNavigation = sourceMap.putArray("literalNavigation");
    final ArrayNode projectionUnsupported = sourceMap.putArray("projectionUnsupported");
    final ArrayNode writeBindings = sourceMap.putArray("writeBindings");
    final ArrayNode writeBindingDiagnostics = sourceMap.putArray("writeBindingDiagnostics");
    final Map<String, String> bodyRefs = new LinkedHashMap<>();
    final Map<String, ObjectNode> useNodes = new LinkedHashMap<>();
    final Map<String, String> useEntries = new LinkedHashMap<>();
    final Map<String, ObjectNode> selectionNodes = new LinkedHashMap<>();
    final Map<String, ObjectNode> sourceSelectionRows = new LinkedHashMap<>();
    final Map<String, Entry> entries = new LinkedHashMap<>();
    final Map<String, List<Inventory>> inventoriesByIdentity = new LinkedHashMap<>();
    final Map<String, List<SourceUnit>> unitsByBodyRef = new LinkedHashMap<>();
    final Map<String, SourceUnit> unitsByRef = new LinkedHashMap<>();
    final Map<String, List<SourceUnit>> unitsByOriginalIdentity = new LinkedHashMap<>();
    final Set<String> recovered = new LinkedHashSet<>();
    final Map<String, String> recoveredTexts = new LinkedHashMap<>();
    final Map<String, String> recoveryTriggers = new LinkedHashMap<>();
    final Set<String> originalBodyIdentities = new LinkedHashSet<>();
    final Map<String, ObjectNode> gapNodes = new LinkedHashMap<>();
    final Set<String> addedSourceKeys = new LinkedHashSet<>();
    final Map<String, ObjectNode> addedSourceRows = new LinkedHashMap<>();
    final Set<String> originalProjectionBodyRefs = new LinkedHashSet<>();
    final Set<String> projectedBodyRefs = new LinkedHashSet<>();
    final Set<String> movedSourceSpans = new LinkedHashSet<>();
    final Set<String> writeBindingKeys = new LinkedHashSet<>();
    int bodyNumber;
    int unitNumber;
    int useNumber;
    int selectionNumber;
    int linkNumber;
    int originalNumber;
    long originalBytes;
    long recoveredBytes;
    long movedBytes;
    long layoutSavingsBytes;
    boolean missingRequired;
    boolean invalidSource;
    boolean partial;
    String activeEntryId = "";

    State(
        OntologyEvidenceCorpus corpus,
        NodeFrontendSyntaxTool frontendSyntaxTool,
        boolean sourceAligned, boolean nestedRequests) {
      this.corpus = corpus;
      this.entryBytes = corpus.entryBytes();
      this.support = corpus.sourceSupport().orElse(null);
      this.frontendSyntaxTool = frontendSyntaxTool;
      this.sourceAligned = sourceAligned;
      this.nestedRequests = nestedRequests;
      sourceMap.put("sourceKey", corpus.sourceKey());
      JsonNode savedFrontend = corpus.provenance().path("savedFrontendProjection");
      if (savedFrontend.isObject()) {
        ObjectNode origin = sourceMap.putObject("savedFrontendEvidence")
            .put("schemaVersion", "ontology-saved-frontend-source-binding")
            .put("projectionSha256", org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(savedFrontend).copyToByteArray()));
        for (String field : List.of("materialModule", "frontendModule", "coverageArtifact", "frontendArtifact"))
          origin.set(field, savedFrontend.path(field).deepCopy());
      }
      receipt.put("sourceKey", corpus.sourceKey());
      recordDiscoveryNotices(corpus.provenance());
      if (sourceAligned) receipt.put("frontendProjectionMode", "SOURCE_ALIGNED");
      if (support == null || !support.sources().repositoryCompletionEligible()) partial = true;
    }

    private void recordDiscoveryNotices(ObjectNode provenance) {
      JsonNode header = provenance.path("entryDirectory").path("header");
      if (!header.has("frontendDiagnostics")) return; // Older material did not record this coverage.
      JsonNode diagnostics = header.path("frontendDiagnostics");
      if (!diagnostics.isArray()) throw new IllegalArgumentException("frontend discovery diagnostics are invalid");
      receipt.put("technicalDiscoveryScopeState", header.path("frontendStatus").asText("UNRECORDED"));
      ArrayNode notices = receipt.putArray("technicalDiscoveryNotices");
      Set<String> seen = new LinkedHashSet<>();
      for (JsonNode diagnostic : diagnostics) {
        if (!diagnostic.isObject() || diagnostic.path("code").asText().isBlank()
            || diagnostic.path("sourcePath").asText().isBlank()
            || !diagnostic.path("sourceSha256").asText().matches("[0-9a-f]{64}"))
          throw new IllegalArgumentException("frontend discovery diagnostic identity is invalid");
        ObjectNode notice = ((ObjectNode) diagnostic).deepCopy();
        ObjectNode origin = notice.putObject("origin");
        if (header.hasNonNull("frontendPublication")) origin.set("frontendPublication", header.get("frontendPublication").deepCopy());
        if (provenance.has("step05Reference")) origin.set("step05Reference", provenance.get("step05Reference").deepCopy());
        if (seen.add(notice.toString())) notices.add(notice);
      }
    }

    void beginEntry(String entryId) {
      if (entryId == null || entryId.isBlank() || !activeEntryId.isBlank()) {
        throw new IllegalStateException("preparation entry scope is invalid");
      }
      activeEntryId = entryId;
    }

    void endEntry(String entryId) {
      if (!entryId.equals(activeEntryId)) {
        throw new IllegalStateException("preparation entry scope ended out of order");
      }
      activeEntryId = "";
    }

    void recordOriginalEntry(String entryId, JsonNode source) {
      if (entryBytes == null) {
        // Tree-backed corpus entries are borrowed read-only from their private owner.
        originalEntries.addObject().put("entryId", entryId).set("originalEvidence", source);
      } else {
        originalEntryIds.add(entryId);
      }
    }

    void releaseEntryTrees(String entryId) {
      Entry entry = entries.get(entryId);
      if (entry != null) {
        entry.contexts.clear();
        entry.requestRecords.clear();
        entry.javaMethodsByKey.clear();
      }
    }

    void recordHydrationDiagnostics(String entryId, List<OntologyEvidenceHydrator.Gap> diagnostics) {
      for (OntologyEvidenceHydrator.Gap diagnostic : diagnostics) {
        hydrationDiagnostics
            .addObject()
            .put("entryId", entryId)
            .put("code", diagnostic.code())
            .put("subject", diagnostic.subject())
            .put("detail", diagnostic.detail());
      }
    }

    void compactHydrationState(String entryId, List<OntologyEvidenceHydrator.Gap> diagnostics) {
      if (diagnostics.isEmpty()) return;
      Entry entry = entries.get(entryId);
      ObjectNode compact = gaps.addObject().put("code", "PARTIAL_NAVIGATION");
      compact.put("count", diagnostics.size()).put("preparationImpact", "PARTIAL_INDEX");
      ArrayNode sourceUnitRefs = compact.putArray("sourceUnitRefs");
      for (List<SourceUnit> bodyUnits : unitsByBodyRef.values()) {
        for (SourceUnit unit : bodyUnits) {
          if (entryId.equals(unit.entryId)) addUnique(sourceUnitRefs, unit.ref);
        }
      }
      ArrayNode useRefs = compact.putArray("useRefs");
      if (entry != null) for (String useRef : entry.rootUses) addUnique(useRefs, useRef);
      partial = true;
    }

    void projectFrontendBodies() {
      if (frontendSyntaxTool == null) {
        frontendProjection
            .addObject()
            .put("applied", false)
            .put("reason", "NODE_FRONTEND_PROJECTOR_NOT_CONFIGURED");
        return;
      }
      if (support == null) {
        frontendProjection
            .addObject()
            .put("applied", false)
            .put("reason", "VERIFIED_SOURCE_SUPPORT_UNAVAILABLE");
        return;
      }

      Map<String, List<ProjectionSource>> sourcesByBody = new LinkedHashMap<>();
      Set<String> frontendBodies = new LinkedHashSet<>();
      for (List<SourceUnit> bodyUnits : unitsByBodyRef.values()) {
        for (SourceUnit unit : bodyUnits) {
          if (!isFrontendSource(unit)) continue;
          frontendBodies.add(unit.bodyRef);
          projectionSource(unit)
              .ifPresent(
                  source ->
                      addUniqueProjectionSource(
                          sourcesByBody.computeIfAbsent(unit.bodyRef, ignored -> new ArrayList<>()),
                          source));
        }
      }
      for (String bodyRef : frontendBodies) {
        if (sourcesByBody.containsKey(bodyRef)) continue;
        frontendProjection
            .addObject()
            .put("bodyRef", bodyRef)
            .put("applied", false)
            .put("reason", "VERIFIED_BODY_LOCATOR_UNAVAILABLE");
      }
      if (sourcesByBody.isEmpty() && frontendBodies.isEmpty()) {
        frontendProjection.addObject().put("applied", false).put("reason", "NO_FRONTEND_BODIES");
      }

      for (Map.Entry<String, List<ProjectionSource>> selected : sourcesByBody.entrySet()) {
        String bodyRef = selected.getKey();
        List<ProjectionSource> physicalSources = selected.getValue();
        ProjectionSource primary = physicalSources.get(0);
        FrontendSourceProjection.Slice slice =
            new FrontendSourceProjection.Slice(
                bodyRef,
                primary.unit.path,
                primary.unit.sha256,
                new SourceRange(primary.startOffsetUtf16(), primary.lengthUtf16(), 1, 1),
                projectionLanguage(primary.unit.path));
        FrontendSourceProjection projection =
            frontendSyntaxTool.project(support.sources(), List.of(slice));
        FrontendSourceProjection.Body result = projection.bodies().get(0);
        String projectedText =
            retainedText(primary.unit.text, result.retainedSpans(), sourceAligned);
        recordOriginalProjectionBody(bodyRef);
        replaceBodyText(bodyRef, projectedText);
        projectedBodyRefs.add(bodyRef);
        recordProjectionSegments(bodyRef, result.retainedSpans(), primary, physicalSources);
        recordProjectionAssignments(bodyRef, result, primary, physicalSources);
        recordProjectionUnsupported(bodyRef, result, primary);
        recordLayoutSavings(result.movedSpans(), physicalSources);
        ObjectNode projectionReceipt =
            frontendProjection
                .addObject()
                .put("bodyRef", bodyRef)
                .put("applied", true)
                .put("retainedSpanCount", result.retainedSpans().size())
                .put("movedSpanCount", result.movedSpans().size())
                .put("unsupportedCount", result.unsupported().size());
        if (sourceAligned) {
          int blockCount = physicalBlockCount(result.retainedSpans());
          projectionReceipt
              .put("mode", "SOURCE_ALIGNED")
              .put("separator", SOURCE_GAP_SEPARATOR)
              .put("separatorCount", Math.max(0, blockCount - 1))
              .put("physicalBlockCount", blockCount);
        }
      }
    }

    private Optional<ProjectionSource> projectionSource(SourceUnit unit) {
      int start = unit.range.path("startOffsetUtf16").asInt(-1);
      int length = unit.range.path("lengthUtf16").asInt(-1);
      if (start < 0 || length < 0 || unit.path.isBlank() || unit.sha256.isBlank()) return Optional.empty();
      try {
        Optional<OntologySourceSupport.SourceSlice> source =
            support.slice(unit.path, new SourceRange(start, length, 1, 1));
        if (source.isEmpty()
            || !unit.sha256.equals(source.get().sha256())
            || !unit.text.equals(source.get().text())) return Optional.empty();
        return Optional.of(new ProjectionSource(unit, start, length));
      } catch (IllegalArgumentException unavailable) {
        return Optional.empty();
      }
    }

    private void addUniqueProjectionSource(
        List<ProjectionSource> sources, ProjectionSource candidate) {
      for (ProjectionSource existing : sources) {
        if (existing.physicalIdentity().equals(candidate.physicalIdentity())) return;
      }
      sources.add(candidate);
    }

    private void recordOriginalProjectionBody(String bodyRef) {
      if (!originalProjectionBodyRefs.add(bodyRef)) return;
      ObjectNode body = bodyNode(bodyRef);
      if (body == null) throw new IllegalStateException("selected frontend body is absent");
      originalBodies
          .addObject()
          .put("bodyRef", bodyRef)
          .put("language", text(body, "language"))
          .put("text", text(body, "text"));
    }

    private void replaceBodyText(String bodyRef, String projectedText) {
      ObjectNode body = bodyNode(bodyRef);
      if (body == null) throw new IllegalStateException("selected frontend body is absent");
      String language = text(body, "language");
      String originalText = text(body, "text");
      if (originalText.equals(projectedText)) return;
      String originalKey = language + "\u0000" + originalText;
      if (bodyRef.equals(bodyRefs.get(originalKey))) bodyRefs.remove(originalKey);
      String projectedKey = language + "\u0000" + projectedText;
      String existing = bodyRefs.get(projectedKey);
      if (existing != null && !existing.equals(bodyRef)) {
        throw new IllegalStateException("frontend projection would create an ambiguous body identity");
      }
      body.put("text", projectedText);
      bodyRefs.put(projectedKey, bodyRef);
    }

    private void recordProjectionSegments(
        String bodyRef,
        List<FrontendSourceProjection.Span> retained,
        ProjectionSource primary,
        List<ProjectionSource> physicalSources) {
      List<FrontendSourceProjection.Span> ordered = new ArrayList<>(retained);
      ordered.sort(Comparator.comparingInt(FrontendSourceProjection.Span::startOffsetUtf16));
      int projectedStart = 0;
      int previousEnd = -1;
      for (FrontendSourceProjection.Span span : ordered) {
        if (sourceAligned && previousEnd >= 0 && span.startOffsetUtf16() > previousEnd) {
          projectedStart += SOURCE_GAP_SEPARATOR.length();
        }
        ObjectNode segment =
            projectionSegments
                .addObject()
                .put("bodyRef", bodyRef)
                .put("projectedStartOffsetUtf16", projectedStart)
                .put("lengthUtf16", span.lengthUtf16())
                .put("sourceStartOffsetUtf16", primary.startOffsetUtf16() + span.startOffsetUtf16())
                .put("path", primary.unit.path)
                .put("sha256", primary.unit.sha256);
        ArrayNode alternatives = segment.putArray("alternatives");
        for (int index = 1; index < physicalSources.size(); index++) {
          ProjectionSource alternative = physicalSources.get(index);
          alternatives
              .addObject()
              .put("sourceStartOffsetUtf16", alternative.startOffsetUtf16() + span.startOffsetUtf16())
              .put("path", alternative.unit.path)
              .put("sha256", alternative.unit.sha256);
        }
        projectedStart += span.lengthUtf16();
        previousEnd = span.startOffsetUtf16() + span.lengthUtf16();
      }
    }

    private void recordProjectionAssignments(
        String bodyRef,
        FrontendSourceProjection.Body result,
        ProjectionSource primary,
        List<ProjectionSource> physicalSources) {
      for (FrontendSourceProjection.LiteralAssignment assignment : result.assignments()) {
        if (!containedByRetained(assignment.sourceSpan(), result.retainedSpans())) continue;
        ObjectNode navigation =
            literalNavigation
                .addObject()
                .put("bodyRef", bodyRef)
                .put("ownerKey", assignment.ownerKey())
                .put("target", assignment.target())
                .set("value", assignment.value());
        navigation
            .put("conditional", assignment.conditional())
            .set(
                "sourceSpan",
                range(
                    primary.startOffsetUtf16() + assignment.sourceSpan().startOffsetUtf16(),
                    assignment.sourceSpan().lengthUtf16()));
        ArrayNode unitRefs = navigation.putArray("unitRefs");
        ArrayNode useRefs = navigation.putArray("useRefs");
        ArrayNode selectionRefs = navigation.putArray("selectionRefs");
        for (SourceUnit unit : unitsByBodyRef.getOrDefault(bodyRef, List.of())) {
          addUnique(unitRefs, unit.ref);
          for (String useRef : unit.useRefs) addUnique(useRefs, useRef);
          for (String selectionRef : unit.selectionRefs) addUnique(selectionRefs, selectionRef);
        }
        ArrayNode alternatives = navigation.putArray("alternatives");
        for (int index = 1; index < physicalSources.size(); index++) {
          ProjectionSource alternative = physicalSources.get(index);
          alternatives
              .addObject()
              .put("path", alternative.unit.path)
              .put("sha256", alternative.unit.sha256)
              .set(
                  "sourceSpan",
                  range(
                      alternative.startOffsetUtf16() + assignment.sourceSpan().startOffsetUtf16(),
                      assignment.sourceSpan().lengthUtf16()));
        }
      }
    }

    private void recordProjectionUnsupported(
        String bodyRef, FrontendSourceProjection.Body result, ProjectionSource primary) {
      for (FrontendSourceProjection.Unsupported unsupported : result.unsupported()) {
        projectionUnsupported
            .addObject()
            .put("bodyRef", bodyRef)
            .put("code", unsupported.code())
            .put("detail", unsupported.detail())
            .put("path", primary.unit.path)
            .put("sha256", primary.unit.sha256)
            .set(
                "sourceSpan",
                range(
                    primary.startOffsetUtf16() + unsupported.span().startOffsetUtf16(),
                    unsupported.span().lengthUtf16()));
      }
    }

    private void recordLayoutSavings(
        List<FrontendSourceProjection.Span> moved, List<ProjectionSource> physicalSources) {
      for (ProjectionSource source : physicalSources) {
        for (FrontendSourceProjection.Span span : moved) {
          int start = source.startOffsetUtf16() + span.startOffsetUtf16();
          String identity =
              source.unit.path
                  + "\u0000"
                  + source.unit.sha256
                  + "\u0000"
                  + start
                  + "\u0000"
                  + span.lengthUtf16();
          if (!movedSourceSpans.add(identity)) continue;
          layoutSavingsBytes +=
              source
                  .unit
                  .text
                  .substring(span.startOffsetUtf16(), span.startOffsetUtf16() + span.lengthUtf16())
                  .getBytes(StandardCharsets.UTF_8)
                  .length;
        }
      }
    }

    private static boolean containedByRetained(
        FrontendSourceProjection.Span candidate, List<FrontendSourceProjection.Span> retained) {
      int end = candidate.startOffsetUtf16() + candidate.lengthUtf16();
      for (FrontendSourceProjection.Span span : retained) {
        int retainedEnd = span.startOffsetUtf16() + span.lengthUtf16();
        if (candidate.startOffsetUtf16() >= span.startOffsetUtf16() && end <= retainedEnd) return true;
      }
      return false;
    }

    private static boolean isFrontendSource(SourceUnit unit) {
      String path = unit.path.toLowerCase(Locale.ROOT);
      return path.endsWith(".vue") || path.endsWith(".js") || path.endsWith(".ts");
    }

    private static String projectionLanguage(String path) {
      return path.toLowerCase(Locale.ROOT).endsWith(".vue") ? "VUE" : "JAVASCRIPT";
    }

    private static String retainedText(
        String original, List<FrontendSourceProjection.Span> retainedSpans, boolean sourceAligned) {
      List<FrontendSourceProjection.Span> ordered = new ArrayList<>(retainedSpans);
      ordered.sort(Comparator.comparingInt(FrontendSourceProjection.Span::startOffsetUtf16));
      StringBuilder result = new StringBuilder();
      int previousEnd = -1;
      for (FrontendSourceProjection.Span span : ordered) {
        if (sourceAligned && previousEnd >= 0 && span.startOffsetUtf16() > previousEnd) {
          result.append(SOURCE_GAP_SEPARATOR);
        }
        result.append(
            original,
            span.startOffsetUtf16(),
            span.startOffsetUtf16() + span.lengthUtf16());
        previousEnd = span.startOffsetUtf16() + span.lengthUtf16();
      }
      return result.toString();
    }

    private static int physicalBlockCount(List<FrontendSourceProjection.Span> retainedSpans) {
      List<FrontendSourceProjection.Span> ordered = new ArrayList<>(retainedSpans);
      ordered.sort(Comparator.comparingInt(FrontendSourceProjection.Span::startOffsetUtf16));
      int count = 0;
      int previousEnd = -1;
      for (FrontendSourceProjection.Span span : ordered) {
        if (previousEnd < 0 || span.startOffsetUtf16() > previousEnd) count++;
        previousEnd = span.startOffsetUtf16() + span.lengthUtf16();
      }
      return count;
    }

    private ObjectNode bodyNode(String bodyRef) {
      for (JsonNode body : bodies) {
        if (bodyRef.equals(text(body, "bodyRef")) && body instanceof ObjectNode object) return object;
      }
      return null;
    }

    void originalBody(String identity, String text) {
      if (originalBodyIdentities.add(identity)) {
        originalBytes += text.getBytes(StandardCharsets.UTF_8).length;
      }
    }

    Inventory inventory(
        String entryId,
        String category,
        String identity,
        String pointer,
        String disposition,
        String reason) {
      ObjectNode row =
          originalInventory
              .addObject()
              .put("originalRef", "O" + (++originalNumber))
              .put("entryId", entryId)
              .put("category", category)
              .put("originalIdentity", identity)
              .put("jsonPointer", pointer)
              .put("disposition", disposition);
      row.putArray("targetSourceRefs");
      if (reason != null && !reason.isBlank()) row.put("reason", reason);
      Inventory inventory = new Inventory(entryId, identity, row, pointer);
      inventoriesByIdentity.computeIfAbsent(identity, ignored -> new ArrayList<>()).add(inventory);
      return inventory;
    }

    ObjectNode use(String role, String entryId, JsonNode source) {
      String ref = "U" + (++useNumber);
      ObjectNode node = uses.addObject().put("useKey", ref).put("role", role);
      if (source != null) {
        copyText(source, node, "instanceKey");
        copyText(source, node, "pagePath");
      }
      useNodes.put(ref, node);
      useEntries.put(ref, entryId);
      useAliases.addObject().put("alias", ref).put("entryId", entryId).put("role", role);
      return node;
    }

    String selection(String original, JsonNode observation, Context context) {
      String ref = "K" + (++selectionNumber);
      ObjectNode node = selections.addObject().put("selectionKey", ref).put("kind", "DIRECT_CALL");
      String selectionId = selectionId(observation);
      if (!selectionId.isBlank()) node.put("selectionId", selectionId);
      node.set("actualArguments", visible(array(observation, "actualArguments")));
      node.set("formalParameters", visible(array(observation, "formalParameters")));
      node.set("argumentBindings", visible(array(observation, "argumentBindings")));
      node.putArray("conditions");
      node.putArray("useRefs");
      node.putArray("ownerUseRefs");
      copyScalar(observation, node, "candidateState");
      selectionNodes.put(ref, node);
      selectionAliases
          .addObject()
          .put("alias", ref)
          .put("original", original)
          .put("pageContext", context.contextId);
      return ref;
    }

    SourceUnit sourceUnit(
        String entryId,
        String identity,
        String original,
        String role,
        String language,
        String text,
        String path,
        String sha,
        JsonNode range,
        String technicalState,
        String inclusionReason) {
      String bodyRef = body(language, text, identity, path, sha, range);
      recordRecoveredBody(path, sha, bodyRef, text);
      String ref = "S" + (++unitNumber);
      ObjectNode node =
          units
              .addObject()
              .put("unitRef", ref)
              .put("role", role)
              .put("bodyRef", bodyRef)
              .put("technicalState", technicalState);
      node.putArray("useRefs");
      node.putArray("selectionRefs");
      sourceUnitAliases.addObject().put("alias", ref).put("original", original).put("entryId", entryId);
      ObjectNode locator = locators.addObject().put("unitRef", ref).put("originalIdentity", identity);
      if (path != null && !path.isBlank()) locator.put("path", path);
      if (sha != null && !sha.isBlank()) locator.put("sha256", sha);
      if (range != null && range.isObject()) locator.set("range", range.deepCopy());
      SourceUnit unit =
          new SourceUnit(
              entryId, ref, node, bodyRef, language, text, path, sha, range);
      unitsByBodyRef.computeIfAbsent(bodyRef, ignored -> new ArrayList<>()).add(unit);
      unitsByRef.put(ref, unit);
      unitsByOriginalIdentity.computeIfAbsent(original, ignored -> new ArrayList<>()).add(unit);
      return unit;
    }

    String body(
        String language, String text, String identity, String path, String sha, JsonNode range) {
      String key = language + "\u0000" + text;
      String known = bodyRefs.get(key);
      if (known != null) return known;
      String ref = "B" + (++bodyNumber);
      bodyRefs.put(key, ref);
      bodies.addObject().put("bodyRef", ref).put("language", language).put("text", text);
      ObjectNode origin = bodyOrigins.addObject().put("bodyRef", ref).put("originalIdentity", identity);
      if (path != null && !path.isBlank()) origin.put("path", path);
      if (sha != null && !sha.isBlank()) origin.put("sha256", sha);
      if (range != null && range.isObject()) origin.set("range", range.deepCopy());
      return ref;
    }

    ObjectNode link(String kind, String from, String to) {
      return links
          .addObject()
          .put("linkRef", "L" + (++linkNumber))
          .put("kind", kind)
          .put("fromUnitRef", from)
          .put("toUnitRef", to);
    }

    void membership(Inventory inventory, List<String> uses, List<String> selections, String reason) {
      ObjectNode row =
          useMembership
              .addObject()
              .put("originalRef", inventory.row.path("originalRef").asText())
              .put("entryId", inventory.entryId)
              .put("reason", reason);
      ArrayNode useRefs = row.putArray("useRefs");
      for (String use : uses) useRefs.add(use);
      ArrayNode selectionRefs = row.putArray("selectionRefs");
      for (String selection : selections) selectionRefs.add(selection);
    }

    void membershipForIdentity(
        String entryId,
        String identity,
        List<String> uses,
        List<String> selections,
        String reason) {
      for (Inventory inventory : inventoriesByIdentity.getOrDefault(identity, List.of())) {
        if (entryId.equals(inventory.entryId)) membership(inventory, uses, selections, reason);
      }
    }

    void sourceSelection(SourceUnit unit, String inclusionReason) {
      sourceSelection(unit, inclusionReason, List.of());
    }

    void sourceSelection(SourceUnit unit, String inclusionReason, Inventory inventory) {
      sourceSelection(unit, inclusionReason, List.of(inventory));
    }

    void sourceSelection(
        SourceUnit unit, String inclusionReason, List<Inventory> originalInventories) {
      ObjectNode row =
          sourceSelection
          .addObject()
          .put("unitRef", unit.ref)
          .put("entryId", unit.entryId)
          .put("inclusionReason", inclusionReason)
          .put("bodyRef", unit.node.path("bodyRef").asText());
      ArrayNode originalRefs = row.putArray("originalRefs");
      for (Inventory inventory : originalInventories)
        addUnique(originalRefs, inventory.row.path("originalRef").asText());
      sourceSelectionRows.put(unit.ref, row);
    }

    void recordWriteBindings(OntologyXmlWriteBindings.Result result) {
      for (ObjectNode binding : result.bindings()) {
        if (writeBindingKeys.add(text(binding, "bindingKey"))) writeBindings.add(binding);
      }
      for (ObjectNode diagnostic : result.diagnostics())
        writeBindingDiagnostic(
            text(diagnostic, "statementRef"), text(diagnostic, "code"), text(diagnostic, "detail"));
    }

    void writeBindingDiagnostic(String statementRef, String code, String detail) {
      for (JsonNode existing : writeBindingDiagnostics) {
        if (statementRef.equals(text(existing, "statementRef"))
            && code.equals(text(existing, "code"))) return;
      }
      writeBindingDiagnostics
          .addObject()
          .put("statementRef", statementRef)
          .put("code", code)
          .put("detail", detail);
    }

    void addedSource(
        String entryId,
        String category,
        String identity,
        String path,
        String sha,
        String text,
        String reason) {
      String key = entryId + "\u0000" + category + "\u0000" + identity;
      if (!addedSourceKeys.add(key)) return;
      ObjectNode row =
          addedSources
              .addObject()
              .put("entryId", entryId)
              .put("category", category)
              .put("identity", identity)
              .put("reason", reason)
              .put("byteCount", text.getBytes(StandardCharsets.UTF_8).length);
      row.putArray("targetRefs");
      if (path != null && !path.isBlank()) row.put("path", path);
      if (sha != null && !sha.isBlank()) row.put("sha256", sha);
      addedSourceRows.put(key, row);
    }

    void addedSourceTarget(String entryId, String category, String identity, String targetRef) {
      ObjectNode row = addedSourceRows.get(entryId + "\u0000" + category + "\u0000" + identity);
      if (row != null) addUnique(row.withArray("targetRefs"), targetRef);
    }

    Recovery recoverWhole(String path, String sha, String trigger, boolean required, String role) {
      if (support == null) return null;
      if (path == null || path.isBlank() || sha == null || sha.isBlank()) {
        preparationGap(
            "INDEX_DEPENDENCY_GAP",
            trigger,
            "A complete verified file could not be selected without both a path and canonical SHA.");
        return null;
      }
      Optional<OntologySourceSupport.SourceSlice> recoveredFile = support.fullFile(path, sha);
      if (recoveredFile.isPresent()) {
        OntologySourceSupport.SourceSlice source = recoveredFile.get();
        String key = path + "\u0000" + source.sha256();
        recoveredTexts.putIfAbsent(key, source.text());
        recoveryTriggers.putIfAbsent(key, trigger);
        return new Recovery(source.text(), source.sha256());
      }
      boolean pathExists = false;
      for (var document : support.sources().documents()) {
        if (path.equals(document.path())) {
          pathExists = true;
          break;
        }
      }
      if (pathExists) {
        invalidSource = true;
        dependencyProblem(role, trigger, path, sha, required, "SOURCE_SHA_MISMATCH", "The verified file path exists but its SHA differs.");
      } else {
        dependencyProblem(role, trigger, path, sha, required, "MISSING_REQUIRED_SOURCE", "No verified source document exists at the declared locator.");
      }
      return null;
    }

    private void recordRecoveredBody(String path, String sha, String bodyRef, String text) {
      if (path == null || path.isBlank() || sha == null || sha.isBlank()) return;
      String key = path + "\u0000" + sha;
      if (!text.equals(recoveredTexts.get(key)) || !recovered.add(key)) return;
      recoveredBytes += text.getBytes(StandardCharsets.UTF_8).length;
      recoveredSources
          .addObject()
          .put("triggerRef", recoveryTriggers.getOrDefault(key, ""))
          .put("path", path)
          .put("byteCount", text.getBytes(StandardCharsets.UTF_8).length)
          .put("bodyRef", bodyRef)
          .set("frozenLocator", JSON.createObjectNode().put("path", path).put("sha256", sha));
    }

    void dependencyProblem(OntologySourceSupport.FrontendDependency dependency, String code, String detail) {
      dependencyProblem(
          dependency.role(),
          dependency.triggerUnitId(),
          dependency.path(),
          dependency.sha256(),
          dependency.required(),
          code,
          detail);
    }

    void dependencyProblem(
        String role,
        String trigger,
        String path,
        String sha,
        boolean required,
        String code,
        String detail) {
      ObjectNode row =
          unresolvedDependencies
              .addObject()
              .put("triggerRef", trigger)
              .put("neededRole", role)
              .put("path", path)
              .put("sha256", sha)
              .put("reason", code)
              .put("required", required);
      if (required && "MISSING_REQUIRED_SOURCE".equals(code)) missingRequired = true;
      else partial = true;
      if (required && "MISSING_REQUIRED_SOURCE".equals(code)) requiredSourceGap(code, trigger, detail);
      else if ("SOURCE_SHA_MISMATCH".equals(code)) recordGap(code, trigger, detail, "INVALID_SOURCE_SHA");
      else preparationGap(code, trigger, detail);
      ObjectNode gap = gapNodes.get(code + "\u0000" + trigger + "\u0000" + activeEntryId);
      if (gap != null) {
        ObjectNode locator = gap.putObject("locator").put("path", path).put("sha256", sha);
        locator.put("triggerRef", trigger).put("role", role);
      }
    }

    void gap(String code, String subject, String detail) {
      recordGap(code, subject, detail, "NONE");
    }

    void preparationGap(String code, String subject, String detail) {
      partial = true;
      recordGap(code, subject, detail, "PARTIAL_INDEX");
    }

    void requiredSourceGap(String code, String subject, String detail) {
      missingRequired = true;
      recordGap(code, subject, detail, "MISSING_REQUIRED_SOURCE");
    }

    private void recordGap(String code, String subject, String detail, String impact) {
      String key = code + "\u0000" + subject + "\u0000" + activeEntryId;
      ObjectNode row = gapNodes.get(key);
      if (row == null) {
        row = gaps.addObject().put("code", code);
        gapNodes.put(key, row);
      }
      if (subject != null && !subject.isBlank()) row.put("subjectRef", subject);
      if (detail != null && !detail.isBlank()) row.put("detail", detail);
      if (impactRank(impact) >= impactRank(text(row, "preparationImpact")))
        row.put("preparationImpact", impact);
      scopeGapToActiveEntry(row, impact);
      attachGapProvenance(row);
    }

    /**
     * Retains only already-saved ownership paths for a preparation gap. Entry identity is receipt
     * context; P03 routes a blocking gap solely through its explicit use, selection, or source-unit
     * membership so another task in the same corpus is never blocked by association alone.
     */
    private void attachGapProvenance(ObjectNode gap) {
      String subject = text(gap, "subjectRef");
      if (subject.isBlank()) return;
      ArrayNode entryIds = gap.withArray("entryIds");
      ArrayNode originalRefs = gap.withArray("originalRefs");
      ArrayNode originalIdentities = gap.withArray("originalIdentities");
      ArrayNode useRefs = gap.withArray("useRefs");
      ArrayNode selectionRefs = gap.withArray("selectionRefs");
      ArrayNode sourceUnitRefs = gap.withArray("sourceUnitRefs");

      for (Inventory inventory : inventoriesByIdentity.getOrDefault(subject, List.of())) {
        if (!gapOwnsEntry(entryIds, inventory.entryId)) continue;
        addUnique(entryIds, inventory.entryId);
        addUnique(originalRefs, text(inventory.row, "originalRef"));
        addUnique(originalIdentities, inventory.identity);
        for (JsonNode membership : useMembership) {
          if (!text(inventory.row, "originalRef").equals(text(membership, "originalRef"))) continue;
          for (JsonNode useRef : membership.path("useRefs")) addUnique(useRefs, useRef.asText());
          for (JsonNode selectionRef : membership.path("selectionRefs"))
            addUnique(selectionRefs, selectionRef.asText());
        }
      }
      SourceUnit unit = unitsByRef.get(subject);
      if (unit != null && gapOwnsEntry(entryIds, unit.entryId))
        addGapUnitProvenance(unit, entryIds, useRefs, selectionRefs, sourceUnitRefs);
      for (SourceUnit original : unitsByOriginalIdentity.getOrDefault(subject, List.of())) {
        if (!gapOwnsEntry(entryIds, original.entryId)) continue;
        addGapUnitProvenance(original, entryIds, useRefs, selectionRefs, sourceUnitRefs);
      }
      if (useEntries.containsKey(subject)) {
        String entryId = useEntries.get(subject);
        if (gapOwnsEntry(entryIds, entryId)) {
          addUnique(entryIds, entryId);
          addUnique(useRefs, subject);
        }
      }
      ObjectNode selection = selectionNodes.get(subject);
      if (selection != null) {
        addUnique(selectionRefs, subject);
        for (JsonNode owner : selection.path("ownerUseRefs")) {
          String ownerRef = owner.asText();
          String entryId = useEntries.get(ownerRef);
          if (entryId != null && !entryId.isBlank() && gapOwnsEntry(entryIds, entryId)) {
            addUnique(useRefs, ownerRef);
            addUnique(entryIds, entryId);
          }
        }
      }
    }

    private void scopeGapToActiveEntry(ObjectNode gap, String impact) {
      if (activeEntryId.isBlank()) return;
      ArrayNode entryIds = gap.withArray("entryIds");
      addUnique(entryIds, activeEntryId);
      String subject = text(gap, "subjectRef");
      if (subject.isBlank()) return;
      ArrayNode originalRefs = gap.withArray("originalRefs");
      ArrayNode originalIdentities = gap.withArray("originalIdentities");
      ArrayNode useRefs = gap.withArray("useRefs");
      for (Inventory inventory : inventoriesByIdentity.getOrDefault(subject, List.of())) {
        if (!activeEntryId.equals(inventory.entryId)) continue;
        addUnique(originalRefs, text(inventory.row, "originalRef"));
        addUnique(originalIdentities, inventory.identity);
        for (JsonNode membership : useMembership) {
          if (!text(inventory.row, "originalRef").equals(text(membership, "originalRef"))) continue;
          for (JsonNode useRef : membership.path("useRefs")) addUnique(useRefs, useRef.asText());
        }
      }
      if ("MISSING_REQUIRED_SOURCE".equals(impact)) {
        Entry entry = entries.get(activeEntryId);
        if (entry != null) for (String rootUse : entry.rootUses) addUnique(useRefs, rootUse);
      }
    }

    private static boolean gapOwnsEntry(ArrayNode entryIds, String entryId) {
      if (entryIds.isEmpty()) return true;
      for (JsonNode value : entryIds) if (entryId.equals(value.asText())) return true;
      return false;
    }

    private static void addGapUnitProvenance(
        SourceUnit unit,
        ArrayNode entryIds,
        ArrayNode useRefs,
        ArrayNode selectionRefs,
        ArrayNode sourceUnitRefs) {
      addUnique(entryIds, unit.entryId);
      addUnique(sourceUnitRefs, unit.ref);
      for (String useRef : unit.useRefs) addUnique(useRefs, useRef);
      for (String selectionRef : unit.selectionRefs) addUnique(selectionRefs, selectionRef);
    }

    private static int impactRank(String impact) {
      return switch (impact) {
        case "MISSING_REQUIRED_SOURCE" -> 3;
        case "INVALID_SOURCE_SHA" -> 2;
        case "PARTIAL_INDEX" -> 1;
        default -> 0;
      };
    }

    void moveOut(String kind, String originalRef, String reason, String text) {
      int bytes = text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
      movedBytes += bytes;
      movedOut
          .addObject()
          .put("representationKind", kind)
          .put("originalRef", originalRef)
          .put("reason", reason)
          .put("byteCount", bytes)
          .put("programSide", true);
    }

    void finish() {
      for (JsonNode gap : gaps) {
        if (gap instanceof ObjectNode object) attachGapProvenance(object);
      }
      Map<String, JsonNode> byUnitRef = new LinkedHashMap<>();
      for (JsonNode unit : units) byUnitRef.put(text(unit, "unitRef"), unit);
      for (Map.Entry<String, ObjectNode> selected : sourceSelectionRows.entrySet()) {
        JsonNode unit = byUnitRef.get(selected.getKey());
        if (unit == null) continue;
        selected.getValue().set("useRefs", unit.path("useRefs").deepCopy());
        selected.getValue().set("selectionRefs", unit.path("selectionRefs").deepCopy());
      }
      String state =
          missingRequired
              ? "MISSING_REQUIRED_SOURCE"
              : invalidSource ? "INVALID_SOURCE_SHA" : partial ? "PARTIAL_INDEX" : "READY";
      receipt.put("preparationState", state);
      actualMeasurements
          .put("originalBytes", originalBytes)
          .put("retainedBytes", bodyBytes())
          .put("projectedBytes", projectedBodyBytes())
          .put("recoveredBytes", recoveredBytes)
          .put("metadataBytes", organizationMetadataBytes())
          .put("movedOutBytes", movedBytes)
          .put("layoutSavingsBytes", layoutSavingsBytes)
          .put("modelInputBytes", Math.toIntExact(canonicalByteCount(input)));
      fidelityChecks
          .addObject()
          .put("name", "BODY_STORE_SOURCE_UNIT_CLOSURE")
          .put("passed", everyUnitHasBody());
      completenessChecks
          .addObject()
          .put("coverageBasis", support == null ? "PARTIAL_INDEX" : support.sources().inventoryScopeKind())
          .put("fullDependencyGraphClaimed", false)
          .put("state", state);
    }

    private long bodyBytes() {
      long result = 0;
      for (JsonNode body : bodies) result += body.path("text").asText().getBytes(StandardCharsets.UTF_8).length;
      return result;
    }

    private long projectedBodyBytes() {
      long result = 0;
      for (JsonNode body : bodies) {
        if (projectedBodyRefs.contains(text(body, "bodyRef"))) {
          result += body.path("text").asText().getBytes(StandardCharsets.UTF_8).length;
        }
      }
      return result;
    }

    private long organizationMetadataBytes() {
      ObjectNode organization = JSON.createObjectNode();
      input.fields().forEachRemaining(field -> {
        if (!field.getKey().equals("bodyStore")) organization.set(field.getKey(), field.getValue());
      });
      return canonicalByteCount(organization);
    }

    private boolean everyUnitHasBody() {
      Set<String> available = new LinkedHashSet<>();
      for (JsonNode body : bodies) available.add(text(body, "bodyRef"));
      for (JsonNode unit : units) if (!available.contains(text(unit, "bodyRef"))) return false;
      return true;
    }
  }

  private static String selectionId(JsonNode observation) {
    for (JsonNode binding : array(observation, "argumentBindings")) {
      String expression = text(binding, "expression");
      if (!expression.isBlank()) return expression;
    }
    for (JsonNode argument : array(observation, "actualArguments")) {
      if (argument.isTextual() && !argument.textValue().isBlank()) return argument.textValue();
    }
    return "";
  }
}
