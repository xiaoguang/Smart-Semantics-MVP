package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.w3c.dom.Element;

/** Projects frozen evidence without exposing source-system navigation identities to the model. */
public final class OntologyReadingProjector {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Set<String> PRIVATE_FIELDS =
      Set.of(
          "entryId",
          "sourceKey",
          "source",
          "sourceRange",
          "sourcePath",
          "resourcePath",
          "path",
          "sourceSha256",
          "sha256",
          "hash",
          "rawSource",
          "sourceUnitRange",
          "sourceUnitId",
          "unitRef",
          "signature",
          "nodeAst",
          "diagnostic",
          "diagnostics",
          "controls",
          "exits",
          "xmlSubtree",
          "site",
          "navigationSite",
          "startOffsetUtf16",
          "lengthUtf16",
          "startLine",
          "endLine",
          "methodKey",
          "callerMethodKey",
          "callKey");
  private static final Set<String> BUSINESS_METADATA_FIELDS =
      Set.of(
          "businessName",
          "businessNames",
          "businessPurpose",
          "pageBusinessPurpose",
          "purpose",
          "context",
          "route",
          "routes",
          "httpMethod",
          "httpMethods",
          "method",
          "methods",
          "handler",
          "handlerFqn",
          "handlerName",
          "controller",
          "endpoint",
          "endpointName",
          "requestMapping",
          "requestMappings",
          "methodCondition",
          "typeCondition",
          "parameter",
          "parameters",
          "parameterName",
          "parameterNames",
          "requestParameters",
          "queryParameters",
          "pathVariables",
          "filter",
          "filters",
          "filterName",
          "filterNames",
          "criteria",
          "criteriaNames",
          "page",
          "pageName",
          "pageNames",
          "pageContext",
          "pageContexts",
          "view",
          "viewName",
          "screen",
          "screenName",
          "form",
          "formName",
          "type",
          "types",
          "typeName",
          "typeNames",
          "businessType",
          "businessTypes",
          "entity",
          "entityName",
          "operation",
          "operations",
          "action",
          "actions",
          "feature",
          "features",
          "actualArguments",
          "requestConditions",
          "routeParts",
          "routeSourceExcerpts",
          "protocol",
          "title");
  private static final Set<String> BUSINESS_VALUE_FIELDS =
      Set.of(
          "kind",
          "type",
          "name",
          "names",
          "value",
          "values",
          "route",
          "routes",
          "path",
          "paths",
          "pattern",
          "patterns",
          "method",
          "methods",
          "httpMethod",
          "httpMethods",
          "parameter",
          "parameters",
          "parameterName",
          "parameterNames",
          "requestParameters",
          "queryParameters",
          "pathVariables",
          "filter",
          "filters",
          "filterName",
          "filterNames",
          "criteria",
          "criteriaNames",
          "required",
          "condition",
          "conditions",
          "operation",
          "operations",
          "purpose",
          "context",
          "page",
          "pageName",
          "pageNames",
          "view",
          "viewName",
          "screen",
          "screenName",
          "form",
          "formName",
          "typeName",
          "typeNames",
          "businessType",
          "businessTypes",
          "entity",
          "entityName",
          "businessName",
          "businessPurpose",
          "expression",
          "branch",
          "title");
  private static final Set<String> PAGE_OBSERVATION_FIELDS =
      Set.of(
          "kind",
          "eventName",
          "formalParameters",
          "actualArguments",
          "argumentBindings",
          "requestConditions",
          "branch",
          "type",
          "value",
          "source");
  private static final Set<String> BUSINESS_STRUCTURE_PROVENANCE_FIELDS =
      Set.of(
          "entryId",
          "sourceKey",
          "sourceRange",
          "sourcePath",
          "resourcePath",
          "sourceSha256",
          "sha256",
          "hash",
          "rawSource",
          "sourceUnitRange",
          "sourceUnitId",
          "sourceUnit",
          "sourceUnitRef",
          "unitRef",
          "fromUnitRef",
          "toUnitRef",
          "signature",
          "nodeAst",
          "diagnostic",
          "diagnostics",
          "controls",
          "exits",
          "xmlSubtree",
          "site",
          "navigationSite",
          "startOffsetUtf16",
          "lengthUtf16",
          "startLine",
          "endLine",
          "methodKey",
          "callerMethodKey",
          "callKey",
          "observationId",
          "callRange");
  private static final String LEXICAL_NAVIGATION_LIMITATION =
      "Lexical candidate navigation only; runtime behavior and execution order are not established.";
  private final OntologySourceLocationIndex locations = new OntologySourceLocationIndex();
  private final OntologyEvidenceHydrator hydrator = new OntologyEvidenceHydrator();
  private final OntologyValueNavigation valueNavigation = new OntologyValueNavigation();
  private final NodeFrontendSyntaxTool frontendSyntaxTool;

  /** Keeps the existing material contract whole-text-only when no finite frontend projector is set. */
  public OntologyReadingProjector() {
    this.frontendSyntaxTool = null;
  }

  /**
   * Enables the bounded, verified-source frontend layout/literal projection for {@link
   * #prepareUses(OntologyEvidenceCorpus)} only. Legacy {@code project(...)} remains unchanged.
   */
  public OntologyReadingProjector(NodeFrontendSyntaxTool frontendSyntaxTool) {
    this.frontendSyntaxTool = Objects.requireNonNull(frontendSyntaxTool, "frontend syntax tool");
  }

  public OntologyReadingPacket project(
      OntologyEvidenceCorpus corpus, OntologyTaskManifest.SingletonTask task) {
    Objects.requireNonNull(task, "task");
    return project(corpus, task.taskRef(), "SINGLE_ENTRY", List.of(task.entryId()));
  }

  public OntologyReadingPacket project(
      OntologyEvidenceCorpus corpus, OntologyTaskManifest.PairTask task) {
    Objects.requireNonNull(task, "task");
    return project(
        corpus, task.taskRef(), "ENTRY_PAIR", List.of(task.leftEntryId(), task.rightEntryId()));
  }

  /**
   * Prepares the formal source-first use materials without changing either legacy task projection
   * contract. P03 owns task-specific assembly from this immutable result.
   */
  public OntologyUseMaterials prepareUses(OntologyEvidenceCorpus corpus) {
    return new OntologyUseMaterialPreparer(frontendSyntaxTool).prepare(corpus);
  }

  private OntologyReadingPacket project(
      OntologyEvidenceCorpus corpus, String taskRef, String taskKind, List<String> entryIds) {
    Objects.requireNonNull(corpus, "corpus");
    Model model = new Model(taskRef, taskKind, entryIds, corpus.sourceKey());
    for (String entryId : entryIds) {
      JsonNode entry = corpus.entry(entryId);
      ObjectNode original = model.originalEntries.putObject(entryId);
      original.put("privateHash", hash(entry));
      original.set("originalEvidence", entry.deepCopy());
      if (corpus.sourceSupport().isPresent()) {
        OntologyEvidenceHydrator.Result recovered =
            hydrator.hydrate(entry, corpus.sourceSupport().get());
        entry = recovered.entry();
        for (OntologyEvidenceHydrator.Gap gap : recovered.gaps()) {
          model.gap(gap.code(), gap.subject(), gap.detail());
        }
      }
      String entryRef = model.entryRef(entryId);
      ObjectNode projected = model.entries.addObject().put("entryRef", entryRef);
      ObjectNode metadata = projected.putObject("metadata");
      copyBusinessMetadata(entry, metadata);
      projectEntry(model, entryId, entryRef, entry, metadata);
    }
    ObjectNode enrichedInput = valueNavigation.enrich(model.input);
    registerValueNavigationLocations(model, enrichedInput);
    return new OntologyReadingPacket(
        taskRef,
        taskKind,
        entryIds,
        enrichedInput,
        model.sourceMap,
        model.materialRefs,
        model.useRefs,
        model.locationRefs,
        model.declarationRefs);
  }

  private static void registerValueNavigationLocations(Model model, ObjectNode input) {
    ObjectNode navigation = model.sourceMap.putObject("valueNavigation");
    navigation.put("restriction", "LEXICAL_CANDIDATE_ONLY_NO_RUNTIME_ORDER_OR_EXECUTION_PROOF");
    ArrayNode mappings = navigation.putArray("locations");
    for (JsonNode location : input.path("sourceLocations")) {
      String locationRef = text(location, "locationRef");
      if (locationRef.isBlank()) continue;
      model.locationRefs.add(locationRef);
      ObjectNode mapping = mappings.addObject().put("locationRef", locationRef);
      copyText(location, mapping, "materialRef");
      if (location.path("startOffsetUtf16").canConvertToInt()) {
        mapping.put(
            "materialRelativeStartOffsetUtf16", location.path("startOffsetUtf16").intValue());
      }
      if (location.path("lengthUtf16").canConvertToInt()) {
        mapping.put("lengthUtf16", location.path("lengthUtf16").intValue());
      }
      copyText(location, mapping, "navigationSupport");
      copyText(location, mapping, "supportClassification");
    }
  }

  private void projectEntry(
      Model model, String entryId, String entryRef, JsonNode entry, ObjectNode metadata) {
    if (entry.path("java").isObject())
      projectJava(model, entryRef, entry, metadata, entry.path("java"));
    if (entry.path("frontend").isObject())
      projectFrontend(model, entryRef, entry, metadata, entry.path("frontend"));
    if (entry.path("persistence").isObject())
      projectPersistence(model, entryRef, entry, metadata, entry.path("persistence"));
  }

  private void projectJava(
      Model model, String entryRef, JsonNode entry, JsonNode metadata, JsonNode java) {
    Map<String, Material> methods = new HashMap<>();
    Map<String, String> declarations = new HashMap<>();
    for (JsonNode method : java.path("methods")) {
      String key = text(method, "methodKey");
      String methodRef = model.alias("methods", key, "M");
      JsonNode source = method.path("source");
      String body = text(source, "text");
      boolean bodyPresent = method.path("bodyPresent").asBoolean(false);
      String purpose = cue(method, entry, metadata, "purpose", "JAVA_METHOD");
      String context = cue(method, entry, metadata, "context", entryRef);
      Material material = null;
      if (!body.isEmpty()) {
        material =
            model.material(
                entryRef,
                languageFor(source),
                body,
                bodyPresent,
                purpose,
                context,
                List.of(bodyPresent ? "JAVA_METHOD_BODY" : "JAVA_DECLARATION_TEXT"),
                source);
        material.node.put("methodRef", methodRef);
        methods.put(key, material);
        addSavedRanges(model, material, body, source, methodRef, method.path("controls"));
        addSavedRanges(model, material, body, source, methodRef, method.path("exits"));
      }
      boolean recovered = "CANDIDATE".equals(text(method, "recoveryAssociation"));
      boolean field = "FIELD".equals(text(method, "kind"));
      ObjectNode declaration =
          model.declaration(entryRef, field ? "JAVA_FIELD" : "JAVA_METHOD", material);
      declaration.put("methodRef", methodRef);
      copyText(method, declaration, "kind");
      copyText(method, declaration, "declaringType");
      copyText(method, declaration, "name");
      copyText(method, declaration, "returnTypeText");
      copyText(method, declaration, "typeText");
      declaration.put("bodyPresent", bodyPresent);
      declarations.put(key, declaration.path("declarationRef").asText());
      model.javaDeclarations.put(
          entryRef + '\u0000' + key, declaration.path("declarationRef").asText());
      if (recovered) {
        declaration.put("recoveryAssociation", "CANDIDATE");
        model.recoveredJavaMethods.add(entryRef + '\u0000' + key);
        ObjectNode origin =
            model
                .recoveredOrigins
                .addObject()
                .put("methodRef", methodRef)
                .put("declarationRef", declaration.path("declarationRef").asText());
        origin.set("source", source.deepCopy());
        if (material != null) {
          model
              .hydrationReceipt
              .addObject()
              .put("materialRef", material.materialRef)
              .put("bodyRef", material.bodyRef)
              .put("status", "CANDIDATE_MATERIALIZED")
              .put("recoveryAssociation", "CANDIDATE");
        }
      }
    }
    for (JsonNode sourceCall : java.path("calls")) {
      String callRef = model.alias("calls", text(sourceCall, "callKey"), "C");
      ObjectNode call = model.calls.addObject().put("callRef", callRef).put("entryRef", entryRef);
      call.put("purpose", cue(sourceCall, entry, metadata, "purpose", "JAVA_CALL"));
      call.put("context", cue(sourceCall, entry, metadata, "context", entryRef));
      copyCallSummary(sourceCall, call);
      String caller = text(sourceCall, "callerMethodKey");
      if (!caller.isEmpty()) call.put("callerMethodRef", model.alias("methods", caller, "M"));
      ArrayNode targets = call.putArray("targets");
      for (JsonNode target : sourceCall.path("targets")) {
        ObjectNode projected = targets.addObject();
        copyCallSummary(target, projected);
        if (!text(target, "methodKey").isEmpty()) {
          projected.put("targetMethodRef", model.alias("methods", text(target, "methodKey"), "M"));
        }
      }
      ObjectNode use =
          model.use(
              "JAVA_CALL",
              entryRef,
              cue(sourceCall, entry, metadata, "purpose", "JAVA_CALL"),
              cue(sourceCall, entry, metadata, "context", entryRef));
      use.put("callRef", callRef);
      Material callerMaterial = methods.get(caller);
      if (callerMaterial != null) {
        use.putArray("materialRefs").add(callerMaterial.materialRef);
      }
      putIfText(use, "callerDeclarationRef", declarations.get(caller));
    }
    projectSupportingSources(
        model, entryRef, entry, metadata, java.path("supportingSources"), "JAVA_SUPPORTING_SOURCE");
  }

  private void addSavedRanges(
      Model model,
      Material material,
      String body,
      JsonNode source,
      String methodRef,
      JsonNode nodes) {
    int methodStart = source.path("startOffsetUtf16").asInt(-1);
    for (JsonNode saved : nodes) {
      JsonNode range = saved.path("sourceRange");
      int absolute = range.path("startOffsetUtf16").asInt(-1);
      int length = range.path("lengthUtf16").asInt(-1);
      if (methodStart < 0 || absolute < 0 || length <= 0) {
        model.gap("INVALID_SAVED_RANGE", material.materialRef, "Saved Java range was incomplete.");
        continue;
      }
      locations
          .savedLexicalRange(
              model.nextLocationRef(),
              material.materialRef,
              body,
              absolute - methodStart,
              length,
              material.executionContext,
              text(saved, "kind"),
              methodRef,
              material.ownerUseRef)
          .ifPresent(model::location);
    }
  }

  private void projectFrontend(
      Model model, String entryRef, JsonNode entry, JsonNode metadata, JsonNode frontend) {
    List<Unit> units = new ArrayList<>();
    for (JsonNode unit : frontend.path("units")) {
      String body = text(unit, "text");
      if (body.isEmpty()) continue;
      String unitRef = model.alias("sourceUnits", text(unit, "sourceUnitId"), "S");
      Material material =
          model.material(
              entryRef,
              languageFor(unit),
              body,
              true,
              cue(unit, entry, metadata, "purpose", text(unit, "sourceUnitKind")),
              cue(unit, entry, metadata, "context", entryRef),
              List.of(nonblank(text(unit, "sourceUnitKind"), "FRONTEND_UNIT")),
              unit);
      material.node.put("sourceUnitRef", unitRef);
      units.add(
          new Unit(
              text(unit, "sourceUnitId"),
              unitRef,
              text(unit, "path"),
              text(unit, "sourceUnitKind"),
              unit.path("sourceUnitRange").path("startOffsetUtf16").asInt(-1),
              unit.path("sourceUnitRange").path("lengthUtf16").asInt(-1),
              material));
    }
    for (JsonNode page : frontend.path("pageContexts")) pageContext(model, entryRef, page, units);
    projectRequestUses(
        model, entryRef, entry, metadata, frontend.path("requestUses"), units, "FRONTEND_REQUEST");
    projectRequestUses(
        model,
        entryRef,
        entry,
        metadata,
        frontend.path("candidateRequestUses"),
        units,
        "FRONTEND_CANDIDATE_REQUEST");
    projectSupportingSources(
        model,
        entryRef,
        entry,
        metadata,
        frontend.path("supportingSources"),
        "FRONTEND_SUPPORTING_SOURCE");
  }

  private String pageContext(Model model, String entryRef, JsonNode source, List<Unit> units) {
    String key = source.toString();
    String known = model.pageRefs.get(key);
    if (known != null) return known;
    String contextRef = model.alias("pageContexts", key, "P");
    model.pageRefs.put(key, contextRef);
    ObjectNode page =
        model.pageContexts.addObject().put("contextRef", contextRef).put("entryRef", entryRef);
    copyBusinessFields(source, page);
    ArrayNode projectedUnits = page.putArray("sourceUnits");
    for (JsonNode pageUnit : source.path("sourceUnits")) {
      List<Unit> matches = matchingUnits(pageUnit, units);
      if (matches.isEmpty()) {
        model.gap(
            "PAGE_SOURCE_UNIT_MISSING",
            contextRef,
            "No exact frontend unit matched the page source unit.");
      } else {
        for (Unit unit : matches)
          projectedUnits.addObject().put("materialRef", unit.material.materialRef);
      }
    }
    JsonNode observations = source.path("observations");
    if (observations.isArray() && observations.size() > 0) {
      ArrayNode projectedObservations = page.putArray("observations");
      Set<String> seenObservations = new LinkedHashSet<>();
      for (JsonNode observation : observations) {
        if (seenObservations.add(observation.toString())) {
          projectPageObservation(
              model, contextRef, observation, units, projectedObservations.addObject());
        }
      }
    }
    return contextRef;
  }

  private static void projectPageObservation(
      Model model, String contextRef, JsonNode source, List<Unit> units, ObjectNode target) {
    copyBusinessFields(source, target);
    for (String field : PAGE_OBSERVATION_FIELDS) {
      JsonNode value = source.get(field);
      if (value != null) target.set(field, businessStructureValue(value));
    }
    routeObservationUnit(model, contextRef, source, units, target, "fromUnitRef");
    routeObservationUnit(model, contextRef, source, units, target, "toUnitRef");
  }

  private static void routeObservationUnit(
      Model model,
      String contextRef,
      JsonNode source,
      List<Unit> units,
      ObjectNode target,
      String field) {
    String originalId = text(source, field);
    if (originalId.isBlank()) return;
    for (Unit unit : units) {
      if (originalId.equals(unit.originalId)) {
        target.put(field, unit.unitRef);
        return;
      }
    }
    target.put(field, model.alias("sourceUnits", originalId, "S"));
    target.put("candidateState", "CANDIDATE");
    model.gap(
        "PAGE_OBSERVATION_SOURCE_UNIT_MISSING",
        contextRef,
        "A page observation source unit could not be resolved.");
  }

  private void projectRequestUses(
      Model model,
      String entryRef,
      JsonNode entry,
      JsonNode metadata,
      JsonNode requestUses,
      List<Unit> units,
      String role) {
    for (JsonNode request : requestUses) {
      ObjectNode use =
          model.use(
              role,
              entryRef,
              cue(request, entry, metadata, "purpose", role),
              cue(request, entry, metadata, "context", entryRef));
      copyBusinessFields(request, use);
      copyCallSummary(request, use);
      if (role.contains("CANDIDATE")) use.put("candidateState", "CANDIDATE");
      ArrayNode unitRefs = use.putArray("sourceUnitIds");
      ArrayNode materials = use.putArray("materialRefs");
      LinkedHashSet<String> seenMaterials = new LinkedHashSet<>();
      for (JsonNode id : request.path("sourceUnitIds")) {
        if (!id.isTextual()) continue;
        String original = id.textValue();
        unitRefs.add(model.alias("sourceUnits", original, "S"));
        boolean found = false;
        for (Unit unit : units)
          if (original.equals(unit.originalId)) {
            found = true;
            if (seenMaterials.add(unit.material.materialRef))
              materials.add(unit.material.materialRef);
          }
        if (!found)
          model.gap(
              "SOURCE_UNIT_MISSING",
              use.path("useRef").asText(),
              "Requested frontend unit was absent.");
      }
      ArrayNode contexts = use.putArray("contextRefs");
      for (JsonNode page : request.path("pageContexts"))
        contexts.add(pageContext(model, entryRef, page, units));
      JsonNode requestContext = request.path("requestContext");
      if (requestContext.isObject())
        contexts.add(pageContext(model, entryRef, requestContext, units));
    }
  }

  private static List<Unit> matchingUnits(JsonNode pageUnit, List<Unit> units) {
    String path = nonblank(text(pageUnit, "sourcePath"), text(pageUnit, "path"));
    String kind = text(pageUnit, "sourceUnitKind");
    JsonNode range = pageUnit.path("sourceUnitRange");
    int start = range.path("startOffsetUtf16").asInt(-1);
    int length = range.path("lengthUtf16").asInt(-1);
    if (path.isEmpty() || start < 0 || length < 0) return List.of();
    List<Unit> result = new ArrayList<>();
    for (Unit unit : units) {
      if (path.equals(unit.path)
          && start == unit.start
          && length == unit.length
          && (kind.isEmpty() || kind.equals(unit.kind))) result.add(unit);
    }
    return result;
  }

  private void projectSupportingSources(
      Model model,
      String entryRef,
      JsonNode entry,
      JsonNode metadata,
      JsonNode sources,
      String role) {
    for (JsonNode supporting : sources) {
      JsonNode source = supporting.path("source");
      String body = text(source, "text");
      if (body.isEmpty()) continue;
      String purpose =
          cue(supporting, entry, metadata, "purpose", nonblank(text(supporting, "kind"), role));
      Material material =
          model.material(
              entryRef,
              languageFor(source),
              body,
              true,
              purpose,
              cue(supporting, entry, metadata, "context", entryRef),
              List.of(role),
              supporting);
      ObjectNode receipt =
          model
              .hydrationReceipt
              .addObject()
              .put("materialRef", material.materialRef)
              .put("bodyRef", material.bodyRef)
              .put("status", "MATERIALIZED")
              .put("role", role);
      copyText(supporting, receipt, "reason");
    }
  }

  private void projectPersistence(
      Model model, String entryRef, JsonNode entry, JsonNode metadata, JsonNode persistence) {
    Map<String, OntologyXmlClosure.Resource> resources = new LinkedHashMap<>();
    List<OntologyXmlClosure.Resource> allResources = new ArrayList<>();
    for (JsonNode raw : persistence.path("resources")) {
      String path = text(raw, "resourcePath");
      String xml = text(raw, "rawSource");
      if (path.isEmpty() || xml.isEmpty()) continue;
      try {
        OntologyXmlClosure.Resource resource =
            OntologyXmlClosure.resource(path, text(raw, "namespace"), xml);
        resources.put(path, resource);
        allResources.add(resource);
      } catch (IllegalArgumentException failure) {
        model
            .xmlRejected
            .addObject()
            .put("resourcePath", path)
            .put("rawSource", xml)
            .put("reason", failure.getMessage());
        model.gap(
            failure.getMessage().contains("SECURITY")
                ? "XML_SECURITY_REJECTED"
                : "XML_PARSE_REJECTED",
            entryRef,
            "Mapper XML was retained privately and was not executed or sent.");
      }
    }
    Map<String, List<String>> declarationRefs = new HashMap<>();
    for (JsonNode statement : persistence.path("statements")) {
      String statementRef = nonblank(text(statement, "statementRef"), "statement");
      OntologyXmlClosure.Resource resource = resources.get(text(statement, "resourceRef"));
      if (resource == null) {
        model.gap("XML_ROOT_RESOURCE_MISSING", entryRef, "Statement resource was unavailable.");
        continue;
      }
      List<Element> roots =
          OntologyXmlClosure.roots(
              resource,
              text(statement, "statementKind"),
              text(statement, "statementId"),
              text(statement, "databaseId"));
      if (roots.size() != 1) {
        model.gap(
            roots.isEmpty() ? "XML_ROOT_MISSING" : "XML_ROOT_AMBIGUOUS",
            entryRef,
            "Statement root was not uniquely selectable.");
        continue;
      }
      List<OntologyXmlClosure.Reference> supplied = new ArrayList<>();
      for (JsonNode dependency : statement.path("dependencyRefs")) {
        supplied.add(
            new OntologyXmlClosure.Reference(
                text(dependency, "kind"),
                text(dependency, "reference"),
                text(dependency, "resolution")));
      }
      OntologyXmlClosure.Result closure =
          OntologyXmlClosure.close(resource, roots.get(0), allResources, supplied);
      for (OntologyXmlClosure.Gap gap : closure.gaps())
        model.gap(gap.code(), entryRef, gap.detail());
      List<Material> selected = new ArrayList<>();
      Material rootMaterial = null;
      for (OntologyXmlClosure.Piece piece : closure.pieces()) {
        ObjectNode origin =
            JSON.createObjectNode()
                .put("resourcePath", piece.resource().path())
                .put("startOffsetUtf16", piece.start())
                .put("lengthUtf16", piece.length())
                .put("exact", piece.exact());
        Material material =
            model.material(
                entryRef,
                "XML",
                piece.text(),
                true,
                "XML_" + piece.elementName().toUpperCase(Locale.ROOT),
                "statement:" + statementRef,
                List.of("PERSISTENCE_XML_NODE"),
                origin);
        model
            .xmlOrigins
            .addObject()
            .put("materialRef", material.materialRef)
            .put("resourcePath", piece.resource().path())
            .put("startOffsetUtf16", piece.start())
            .put("lengthUtf16", piece.length())
            .put("root", piece.element() == roots.get(0));
        if (!piece.exact())
          model.gap(
              "EXACT_PROJECTION_GAP",
              material.materialRef,
              "The selected resource was retained whole because an exact XML span was unavailable.");
        selected.add(material);
        if (piece.element() == roots.get(0)) rootMaterial = material;
        String key = piece.resource().namespace() + "." + piece.id();
        ObjectNode declaration =
            model.declaration(
                entryRef, "XML_" + piece.elementName().toUpperCase(Locale.ROOT), material);
        declaration
            .put("namespace", piece.resource().namespace())
            .put("elementName", piece.elementName())
            .put("elementId", piece.id());
        declarationRefs
            .computeIfAbsent(key, ignored -> new ArrayList<>())
            .add(declaration.path("declarationRef").asText());
      }
      ObjectNode declaration = model.declaration(entryRef, "PERSISTENCE_STATEMENT", rootMaterial);
      declaration.put("statementRef", statementRef);
      copyText(statement, declaration, "namespace");
      copyText(statement, declaration, "statementId");
      copyText(statement, declaration, "statementKind");
      copyText(statement, declaration, "databaseId");
      model.statementDeclarations.put(
          entryRef + '\u0000' + statementRef, declaration.path("declarationRef").asText());
      ObjectNode use =
          model.use(
              "PERSISTENCE_STATEMENT",
              entryRef,
              cue(statement, entry, metadata, "purpose", "PERSISTENCE_STATEMENT"),
              cue(statement, entry, metadata, "context", entryRef));
      use.put("declarationRef", declaration.path("declarationRef").asText())
          .put("statementRef", statementRef);
      ArrayNode materialRefs = use.putArray("materialRefs");
      for (Material material : selected) materialRefs.add(material.materialRef);
      ArrayNode dependencies = use.putArray("dependencyRefs");
      for (JsonNode dependency : statement.path("dependencyRefs")) {
        ObjectNode projected = dependencies.addObject();
        copyText(dependency, projected, "kind");
        copyText(dependency, projected, "reference");
        copyText(dependency, projected, "resolution");
        String qualified = qualify(text(statement, "namespace"), text(dependency, "reference"));
        List<String> refs = declarationRefs.getOrDefault(qualified, List.of());
        if (refs.size() == 1) projected.put("declarationRef", refs.get(0));
      }
      model
          .statements
          .addObject()
          .put("statementRef", statementRef)
          .put("declarationRef", declaration.path("declarationRef").asText())
          .put("useRef", use.path("useRef").asText());
    }
    projectBindings(model, entryRef, persistence.path("bindings"));
    projectSqlAnalyses(model, entryRef, persistence.path("sqlAnalyses"));
    for (JsonNode diagnostic : persistence.path("diagnostics")) {
      model.gap(
          nonblank(text(diagnostic, "code"), "PERSISTENCE_DIAGNOSTIC"),
          entryRef,
          text(diagnostic, "detail"));
    }
  }

  private void projectBindings(Model model, String entryRef, JsonNode bindings) {
    for (JsonNode binding : bindings) {
      ObjectNode use = model.use("PERSISTENCE_BINDING", entryRef, "PERSISTENCE_BINDING", entryRef);
      copyText(binding, use, "candidateState");
      copyText(binding, use, "candidateNature");
      String methodKey = text(binding, "methodKey");
      if (!methodKey.isEmpty()) {
        use.put("methodRef", model.alias("methods", methodKey, "M"));
        putIfText(
            use, "declarationRef", model.javaDeclarations.get(entryRef + '\u0000' + methodKey));
        if (model.recoveredJavaMethods.contains(entryRef + '\u0000' + methodKey))
          use.put("candidateState", "CANDIDATE");
      }
      ArrayNode statements = use.putArray("statementDeclarationRefs");
      for (JsonNode statement : binding.path("statementRefs")) {
        String ref =
            model.statementDeclarations.get(entryRef + '\u0000' + text(statement, "statementRef"));
        if (ref != null) statements.add(ref);
      }
    }
  }

  private void projectSqlAnalyses(Model model, String entryRef, JsonNode analyses) {
    for (JsonNode analysis : analyses) {
      model.use("SQL_ANALYSIS", entryRef, "SQL_ANALYSIS", entryRef);
    }
  }

  private static void copyBusinessMetadata(JsonNode entry, ObjectNode target) {
    copyBusinessFields(entry, target);
    copyBusinessFields(entry.path("entry"), target);
    copyBusinessFields(entry.path("metadata"), target);
  }

  private static void copyBusinessFields(JsonNode source, ObjectNode target) {
    if (!source.isObject()) return;
    source
        .fields()
        .forEachRemaining(
            field -> {
              if (BUSINESS_METADATA_FIELDS.contains(field.getKey())) {
                JsonNode value = field.getValue();
                target.set(
                    field.getKey(),
                    "actualArguments".equals(field.getKey())
                            || "requestConditions".equals(field.getKey())
                        ? businessStructureValue(value)
                        : businessValue(value));
              }
            });
  }

  private static JsonNode businessValue(JsonNode value) {
    if (value.isObject()) {
      ObjectNode result = JSON.createObjectNode();
      value
          .fields()
          .forEachRemaining(
              field -> {
                if (BUSINESS_VALUE_FIELDS.contains(field.getKey())) {
                  result.set(field.getKey(), businessValue(field.getValue()));
                }
              });
      return result;
    }
    if (value.isArray()) {
      ArrayNode result = JSON.createArrayNode();
      for (JsonNode member : value) result.add(businessValue(member));
      return result;
    }
    return value.deepCopy();
  }

  private static JsonNode businessStructureValue(JsonNode value) {
    if (value.isObject()) {
      ObjectNode result = JSON.createObjectNode();
      value
          .fields()
          .forEachRemaining(
              field -> {
                if (!BUSINESS_STRUCTURE_PROVENANCE_FIELDS.contains(field.getKey())) {
                  result.set(field.getKey(), businessStructureValue(field.getValue()));
                }
              });
      return result;
    }
    if (value.isArray()) {
      ArrayNode result = JSON.createArrayNode();
      for (JsonNode member : value) result.add(businessStructureValue(member));
      return result;
    }
    return value.deepCopy();
  }

  private static void copyCallSummary(JsonNode source, ObjectNode target) {
    for (String field : Set.of("navigation", "resolution", "candidateState")) {
      JsonNode value = source.get(field);
      if (value != null && value.isValueNode()) target.set(field, value.deepCopy());
    }
  }

  private static String cue(
      JsonNode value, JsonNode entry, JsonNode metadata, String field, String fallback) {
    String result = text(value, field);
    if (result.isEmpty()) result = text(metadata, field);
    if (result.isEmpty()) result = text(entry.path("entry"), field);
    if (result.isEmpty()) result = text(entry.path("metadata"), field);
    return nonblank(result, fallback);
  }

  private static String qualify(String namespace, String reference) {
    return reference.contains(".") ? reference : namespace + "." + reference;
  }

  private static String text(JsonNode node, String field) {
    return node != null && node.path(field).isTextual() ? node.path(field).textValue() : "";
  }

  private static void copyText(JsonNode source, ObjectNode target, String field) {
    if (source.path(field).isTextual()) target.put(field, source.path(field).textValue());
  }

  private static void putIfText(ObjectNode target, String field, String value) {
    if (value != null && !value.isBlank()) target.put(field, value);
  }

  private static String nonblank(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }

  private static String languageFor(JsonNode source) {
    String path = text(source, "path").toLowerCase(Locale.ROOT);
    if (path.endsWith(".java")) return "JAVA";
    if (path.endsWith(".js") || path.endsWith(".ts") || path.endsWith(".vue")) return "JAVASCRIPT";
    if (path.endsWith(".xml")) return "XML";
    return "TEXT";
  }

  private static String hash(JsonNode value) {
    try {
      byte[] bytes =
          MessageDigest.getInstance("SHA-256")
              .digest(value.toString().getBytes(StandardCharsets.UTF_8));
      StringBuilder result = new StringBuilder(bytes.length * 2);
      for (byte b : bytes) result.append(String.format("%02x", Byte.toUnsignedInt(b)));
      return result.toString();
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 unavailable", impossible);
    }
  }

  private final class Model {
    final ObjectNode input = JSON.createObjectNode();
    final ObjectNode sourceMap = JSON.createObjectNode();
    final ObjectNode aliases = sourceMap.putObject("aliases");
    final ArrayNode entries = input.putArray("entries");
    final ArrayNode bodies = input.putArray("bodies");
    final ArrayNode materials = input.putArray("materials");
    final ArrayNode uses = input.putArray("uses");
    final ArrayNode calls = input.putArray("calls");
    final ArrayNode statements = input.putArray("statements");
    final ArrayNode declarations = input.putArray("declarations");
    final ArrayNode sourceLocations = input.putArray("sourceLocations");
    final ArrayNode hydrationReceipt = input.putArray("hydrationReceipt");
    final ArrayNode limitations = input.putArray("limitations");
    final ArrayNode pageContexts = input.putArray("pageContexts");
    final ArrayNode gaps = input.putArray("technicalGaps");
    final ObjectNode originalEntries = sourceMap.putObject("originalEntries");
    final ArrayNode materialOrigins = sourceMap.putArray("materialOrigins");
    final ArrayNode xmlOrigins = sourceMap.putArray("xmlOrigins");
    final ArrayNode xmlRejected = sourceMap.putArray("xmlRejected");
    final ArrayNode recoveredOrigins = sourceMap.putArray("recoveredOrigins");
    final ArrayNode technicalGapOrigins = sourceMap.putArray("technicalGapOrigins");
    final Map<String, String> bodyRefs = new LinkedHashMap<>();
    final Map<String, Map<String, String>> aliasValues = new HashMap<>();
    final Map<String, String> entryRefs = new LinkedHashMap<>();
    final Map<String, String> pageRefs = new HashMap<>();
    final Map<String, String> javaDeclarations = new HashMap<>();
    final Map<String, String> statementDeclarations = new HashMap<>();
    final Set<String> recoveredJavaMethods = new LinkedHashSet<>();
    final Set<String> materialRefs = new LinkedHashSet<>();
    final Set<String> useRefs = new LinkedHashSet<>();
    final Set<String> locationRefs = new LinkedHashSet<>();
    final Set<String> declarationRefs = new LinkedHashSet<>();
    final Set<String> gapKeys = new LinkedHashSet<>();
    final Map<String, ObjectNode> visibleGapCodes = new LinkedHashMap<>();
    int bodyNumber, materialNumber, useNumber, locationNumber, declarationNumber, contextNumber;

    Model(String taskRef, String taskKind, List<String> entryIds, String sourceKey) {
      ObjectNode task = input.putObject("task").put("taskRef", taskRef).put("taskKind", taskKind);
      input.put("taskRef", taskRef); // compatibility fields contain aliases only.
      input.put("taskKind", taskKind);
      ArrayNode compatibilityIds = input.putArray("entryIds");
      ArrayNode taskEntries = task.putArray("entryRefs");
      for (int index = 0; index < entryIds.size(); index++) {
        String ref = "E" + (index + 1);
        entryRefs.put(entryIds.get(index), ref);
        alias("entries", entryIds.get(index), ref);
        taskEntries.add(ref);
        compatibilityIds.add(ref);
      }
      if ("ENTRY_PAIR".equals(taskKind)) {
        ArrayNode sides = input.putArray("taskSides");
        sides.addObject().put("taskSide", "LEFT").put("entryRef", "E1");
        sides.addObject().put("taskSide", "RIGHT").put("entryRef", "E2");
      }
      sourceMap.put("sourceKey", sourceKey).put("taskRef", taskRef).put("taskKind", taskKind);
    }

    String entryRef(String original) {
      return entryRefs.get(original);
    }

    String alias(String group, String original, String prefix) {
      String key = original == null || original.isBlank() ? "<anonymous>" : original;
      Map<String, String> values =
          aliasValues.computeIfAbsent(group, ignored -> new LinkedHashMap<>());
      String existing = values.get(key);
      if (existing != null) return existing;
      String alias = prefix.matches("[A-Z][0-9]+") ? prefix : prefix + (values.size() + 1);
      values.put(key, alias);
      aliases.withArray(group).addObject().put("alias", alias).put("original", key);
      return alias;
    }

    Material material(
        String entryRef,
        String language,
        String exactText,
        boolean bodyPresent,
        String purpose,
        String context,
        List<String> roles,
        JsonNode origin) {
      String bodyKey = language + '\u0000' + exactText;
      String bodyRef = bodyRefs.get(bodyKey);
      if (bodyRef == null) {
        bodyRef = "B" + (++bodyNumber);
        bodyRefs.put(bodyKey, bodyRef);
        bodies
            .addObject()
            .put("bodyRef", bodyRef)
            .put("language", language)
            .put("exactText", exactText);
      }
      String materialRef = "R" + (++materialNumber);
      String executionContext = "X" + (++contextNumber);
      ObjectNode owner = use("MATERIAL_OWNER", entryRef, purpose, context);
      owner.put("materialRef", materialRef).put("executionContext", executionContext);
      ObjectNode material =
          materials
              .addObject()
              .put("materialRef", materialRef)
              .put("bodyRef", bodyRef)
              .put("entryRef", entryRef)
              .put("purpose", purpose)
              .put("context", context)
              .put("executionContext", executionContext)
              .put("ownerUseRef", owner.path("useRef").asText())
              .put("language", language)
              .put("bodyPresent", bodyPresent);
      ArrayNode actualRoles = material.putArray("actualRoles");
      new LinkedHashSet<>(roles).forEach(actualRoles::add);
      materialRefs.add(materialRef);
      Material result =
          new Material(
              materialRef,
              bodyRef,
              material,
              purpose,
              context,
              executionContext,
              owner.path("useRef").asText());
      location(
          locations.wholeBody(
              nextLocationRef(),
              materialRef,
              exactText,
              purpose,
              executionContext,
              result.ownerUseRef));
      ObjectNode privateOrigin =
          materialOrigins
              .addObject()
              .put("materialRef", materialRef)
              .put("entryRef", entryRef)
              .put("privateHash", hash(origin));
      privateOrigin.set("original", origin.deepCopy());
      return result;
    }

    ObjectNode use(String role, String entryRef, String purpose, String context) {
      String ref = "U" + (++useNumber);
      useRefs.add(ref);
      return uses.addObject()
          .put("useRef", ref)
          .put("role", role)
          .put("entryRef", entryRef)
          .put("purpose", nonblank(purpose, role))
          .put("context", nonblank(context, entryRef));
    }

    ObjectNode declaration(String entryRef, String kind, Material material) {
      String ref = "D" + (++declarationNumber);
      declarationRefs.add(ref);
      ObjectNode result =
          declarations
              .addObject()
              .put("declarationRef", ref)
              .put("entryRef", entryRef)
              .put("kind", kind);
      if (material != null) result.put("materialRef", material.materialRef);
      return result;
    }

    String nextLocationRef() {
      return "L" + (++locationNumber);
    }

    void location(ObjectNode location) {
      location.remove("lexicalLimitations");
      locationRefs.add(location.path("locationRef").asText());
      sourceLocations.add(location);
      limitation(LEXICAL_NAVIGATION_LIMITATION);
    }

    void gap(String code, String subjectRef, String detail) {
      String compactSubject = compactGapSubject(code, subjectRef);
      String key = code.length() + ":" + code + compactSubject;
      if (!gapKeys.add(key)) return;
      ObjectNode grouped =
          visibleGapCodes.computeIfAbsent(
              code,
              ignored -> {
                ObjectNode row = gaps.addObject().put("code", code);
                row.putArray("subjectRefs");
                return row;
              });
      if (compactSubject != null && !compactSubject.isBlank())
        grouped.withArray("subjectRefs").add(compactSubject);
      ObjectNode original = technicalGapOrigins.addObject().put("code", code);
      putIfText(original, "subjectRef", compactSubject);
      putIfText(original, "detail", detail);
      limitation(code);
    }

    private String compactGapSubject(String code, String subjectRef) {
      if ("NO_MATCHING_REPOSITORY_CANDIDATE".equals(code)
          && subjectRef != null
          && !subjectRef.isBlank()) {
        return alias("calls", subjectRef, "C");
      }
      if (subjectRef == null
          || subjectRef.isBlank()
          || materialRefs.contains(subjectRef)
          || useRefs.contains(subjectRef)
          || locationRefs.contains(subjectRef)) return subjectRef;
      return alias("gapSubjects", subjectRef, "G");
    }

    void limitation(String value) {
      for (JsonNode existing : limitations) if (value.equals(existing.asText())) return;
      limitations.add(value);
    }
  }

  private record Material(
      String materialRef,
      String bodyRef,
      ObjectNode node,
      String purpose,
      String context,
      String executionContext,
      String ownerUseRef) {}

  private record Unit(
      String originalId,
      String unitRef,
      String path,
      String kind,
      int start,
      int length,
      Material material) {}
}
