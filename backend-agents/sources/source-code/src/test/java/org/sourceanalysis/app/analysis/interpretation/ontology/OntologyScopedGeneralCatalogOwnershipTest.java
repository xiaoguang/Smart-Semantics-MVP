package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * Direct private-kernel coverage for the actual GENERAL_LINK response-v2 page case.
 *
 * <p>The positive ownership scenario deliberately stops at {@code fixedOwnerAvailable}. A small
 * negative {@code closeDependencies} probe only checks that the pending owner is not admitted; it
 * does not claim a fresh runtime, checkpoint, catalog publication, or formal model. Every response,
 * source map, local prerequisite, validation report, and source identity comes from the existing
 * neutral fixture.
 * Retained concrete LOCAL definitions are used only to check ownership here. A pending definition
 * remains readable for this ownership check but is not promoted into the formal catalog or shown
 * as admitted by this test.
 * The fixed source fixture has no same-LOCAL {@code SOURCE_SELECTION} candidate, so that remains
 * an explicit coverage gap; this test does not claim positive GENERAL binding coverage either.
 */
class OntologyScopedGeneralCatalogOwnershipTest {
  private static final String CONSUMER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogConsumer";
  private static final String ZERO_SHA = "0".repeat(64);

  @Test
  void actualPageGeneralLinkNoLinkKeepsRootDetailsWithTheirPageLocalOwners() throws Exception {
    ActualCase actual = actualGeneralLinkCase();
    PreparedOntologyUseRequest prepared = actual.prepared;
    ObjectNode input = prepared.packet().input();
    ObjectNode raw = actual.raw;
    ObjectNode sourceMap = actual.published.sourceMap();

    assertThat(prepared.packet().sourceMap().path("sourceKey").asText())
        .as("the fixed page fixture retains its frozen source basis")
        .isNotBlank();
    assertThat(actual.report.structureValid()).isTrue();
    assertThat(actual.report.toJson().path("validReferenceCatalog")).isNotEmpty();

    String pairKey = soleField(input.path("fixedLinkPairs"));
    ObjectNode pair = requiredObject(input.path("fixedLinkPairs"), pairKey);
    ObjectNode link = requiredObject(raw.path("linkResults"), pairKey);
    assertThat(useRole(input, pair.path("leftUse").asText()))
        .as("the actual GENERAL_LINK left side is a PAGE_OPERATION")
        .isEqualTo("PAGE_OPERATION");
    assertThat(useRole(input, pair.path("rightUse").asText()))
        .as("the actual GENERAL_LINK right side is a PAGE_OPERATION")
        .isEqualTo("PAGE_OPERATION");
    assertThat(link.path("state").asText()).isEqualTo("NO_LINK");
    assertThat(link.path("bindings")).isEmpty();
    assertThat(actual.report.validReferences())
        .noneMatch(reference -> "relations".equals(reference.category()))
        .noneMatch(reference -> "linkAssessment".equals(reference.category()));

    List<OntologyRecordRef> rootDetails = rootDetails(actual.report);
    assertThat(rootDetails)
        .as("actual PAGE_OPERATION GENERAL_LINK NO_LINK response has root entityDetails")
        .isNotEmpty();
    Set<String> detailAliases = aliases(rootDetails);
    assertThat(detailAliases)
        .as("actual root entityDetails have emitted aliases")
        .isNotEmpty();

    Set<String> fixedDefinitionAliases = new LinkedHashSet<>();
    fixedDefinitionAliases.addAll(textValues(pair.path("leftDefinitions")));
    fixedDefinitionAliases.addAll(textValues(pair.path("rightDefinitions")));
    assertThat(fixedDefinitionAliases)
        .as("every emitted root detail alias is a fixed PAGE_OPERATION definition alias")
        .containsAll(detailAliases);

    Object inputs = catalogInputs(actual.reference.manifest(), actual.locals, actual.published);
    Set<OntologyRecordRef> localRecords = localEntityRecords(actual.locals);
    for (String alias : detailAliases) {
      OntologyRecordRef owner =
          recordRef(requiredObject(sourceMap, "useFirstEntityCatalog").path(alias));
      assertThat(localRecords)
          .as("the catalog owner for %s is a retained concrete LOCAL definition", alias)
          .contains(owner);
      assertThat(
              actual
                  .reference
                  .manifest()
                  .task(owner.taskRef())
                  .recipe()
                  .path("rootRole")
                  .asText())
          .as("GENERAL_LINK detail %s is owned by a PAGE_OPERATION LOCAL", alias)
          .isEqualTo("PAGE_OPERATION");

      for (OntologyRecordRef detail : detailsForAlias(rootDetails, alias)) {
        assertThat(ownerAvailable(inputs, actual.published, detail))
            .as("NO_LINK must not discard the independent root detail %s", detail)
            .isTrue();
      }
    }

    String affectedAlias = detailAliases.iterator().next();
    OntologyRecordRef originalOwner =
        recordRef(requiredObject(sourceMap, "useFirstEntityCatalog").path(affectedAlias));
    OntologyUsePublishedOutcome originalOwnerOutcome = localOutcome(actual.locals, originalOwner);
    JsonNode ownerDiagnostics = originalOwnerOutcome.validation().path("diagnostics");
    assertThat(originalOwnerOutcome.structureValid())
        .as("the actual left owner remains structurally readable")
        .isTrue();
    assertThat(validReferences(originalOwnerOutcome.validation()))
        .as("the actual left owner is not a formally valid LOCAL reference")
        .doesNotContain(originalOwner);
    assertThat(originalOwnerOutcome.contractComplete())
        .as("the actual left owner remains pending rather than contract-complete")
        .isFalse();
    assertThat(ownerDiagnostics)
        .as("the actual left owner retains its pending validation diagnostics")
        .isNotEmpty();
    List<String> pendingDiagnosticCodes = ownerDiagnostics.findValuesAsText("code");
    assertThat(pendingDiagnosticCodes)
        .as("exact pending diagnostic codes for the retained left owner")
        .isNotEmpty();
    String rightUseRef = actual.reference.task().recipe().path("rightUseRef").asText();
    OntologyRecordRef alternateOwner =
        localRecords.stream()
            .filter(reference -> !reference.equals(originalOwner))
            .filter(
                reference ->
                    rightUseRef.equals(
                        actual
                            .reference
                            .manifest()
                            .task(reference.taskRef())
                            .recipe()
                            .path("currentUseRef")
                            .asText()))
            .findFirst()
            .orElse(null);
    assertThat(alternateOwner)
        .as("the actual fixed page fixture has a different right-page LOCAL entity")
        .isNotNull();
    assertThat(
            actual
                .reference
                .manifest()
                .task(alternateOwner.taskRef())
                .recipe()
                .path("rootRole")
                .asText())
        .as("the global-alias drift alternate is a fixed PAGE_OPERATION LOCAL")
        .isEqualTo("PAGE_OPERATION");

    ObjectNode driftedSourceMap = sourceMap.deepCopy();
    requiredObject(driftedSourceMap, "useFirstEntityCatalog")
        .set(affectedAlias, alternateOwner.toJson());
    OntologyUsePublishedOutcome drifted =
        withSourceMap(actual, driftedSourceMap);
    Object driftedInputs = catalogInputs(actual.reference.manifest(), actual.locals, drifted);

    assertThat(actual.published.sourceMap())
        .as("the actual published source map remains the unmutated premise")
        .isEqualTo(sourceMap);
    assertThat(actual.raw)
        .as("the actual validated raw response remains the unmutated premise")
        .isEqualTo(actual.published.response().orElseThrow().toJson());

    List<OntologyRecordRef> affectedDetails = detailsForAlias(rootDetails, affectedAlias);
    assertThat(affectedDetails)
        .as("the affected emitted root detail alias has an actual detail record")
        .isNotEmpty();
    for (OntologyRecordRef detail : affectedDetails) {
      assertThat(ownerAvailable(driftedInputs, drifted, detail))
          .as("global alias drift rejects the affected root detail %s", detail)
          .isFalse();
    }

    Set<Object> eligibleWithoutPendingOwner = new LinkedHashSet<>();
    for (OntologyRecordRef detail : affectedDetails) {
      eligibleWithoutPendingOwner.add(privateRef(detail));
    }
    assertThat(eligibleWithoutPendingOwner)
        .as("the admission probe starts without the pending left owner")
        .doesNotContain(privateRef(originalOwner));
    closeDependencies(inputs, eligibleWithoutPendingOwner);
    assertThat(eligibleWithoutPendingOwner)
        .as("a root detail depending on the pending left owner is not admitted")
        .isEmpty();

    if (detailAliases.size() == 1) {
      OntologyUsePublishedOutcome alternateLocal =
          localOutcome(actual.locals, alternateOwner);
      assertThat(alternateLocal.kind()).isEqualTo(OntologyUseKind.LOCAL);
      assertThat(ownerAvailable(driftedInputs, alternateLocal, alternateOwner))
          .as("the independent actual right-page LOCAL entity remains owner-available")
          .isTrue();
    } else {
      for (String siblingAlias : detailAliases) {
        if (siblingAlias.equals(affectedAlias)) continue;
        for (OntologyRecordRef sibling : detailsForAlias(rootDetails, siblingAlias)) {
          assertThat(ownerAvailable(driftedInputs, drifted, sibling))
              .as("global alias drift does not erase sibling root detail %s", sibling)
              .isTrue();
        }
      }
    }
  }

  private static ActualCase actualGeneralLinkCase() throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode raw = invokeGeneralNoLinkResponse(prepared);
    OntologyUseResponse parsed = OntologyScopedReferenceValidationTest.parseV2(prepared, raw);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(prepared, parsed);
    assertThat(report.structureValid()).isTrue();
    OntologyUsePublishedOutcome published =
        publishedReference(reference, prepared, parsed, report);
    return new ActualCase(reference, prepared, raw, report, published, localPublished(reference));
  }

  private static OntologyUsePublishedOutcome publishedReference(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      OntologyUseResponse response,
      OntologyUseValidationReport report) {
    OntologyUseJobOutcome outcome =
        new OntologyUseJobOutcome(
            reference.task().taskRef(),
            OntologyUseKind.REFERENCE,
            OntologyUseJobOutcome.Status.SUCCEEDED,
            report.structureValid(),
            report.contractComplete(),
            response,
            report.toJson(),
            OntologyUseJobOutcome.preparedSnapshot(prepared),
            prepared.fingerprint(),
            completionMetadata());
    return OntologyUsePublishedOutcome.from(outcome);
  }

  private static List<OntologyUsePublishedOutcome> localPublished(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    try {
      Method method =
          OntologyScopedCatalogOwnershipTest.class.getDeclaredMethod(
              "localPublished",
              UseTaskManifest.class,
              OntologyEvidenceCorpus.class,
              OntologyUseMaterials.class,
              OntologyUsePrerequisites.class);
      method.setAccessible(true);
      @SuppressWarnings("unchecked")
      List<OntologyUsePublishedOutcome> result =
          (List<OntologyUsePublishedOutcome>)
              method.invoke(
                  null,
                  reference.manifest(),
                  reference.fixture().corpus(),
                  reference.fixture().materials(),
                  reference.prerequisites());
      return result;
    } catch (InvocationTargetException failure) {
      throw new AssertionError("existing actual LOCAL wrapper failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("existing actual LOCAL wrapper is unavailable", failure);
    }
  }

  private static Object catalogInputs(
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> locals,
      OntologyUsePublishedOutcome reference)
      throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> outcomeType = nested(consumer, "Outcome");
    Class<?> recordType = nested(consumer, "Record");
    Class<?> refType = nested(consumer, "Ref");
    Constructor<?> outcomeConstructor =
        outcomeType.getDeclaredConstructor(OntologyUsePublishedOutcome.class);
    Constructor<?> refConstructor =
        refType.getDeclaredConstructor(String.class, String.class, String.class);
    Constructor<?> recordConstructor =
        recordType.getDeclaredConstructor(refType, ObjectNode.class, outcomeType);
    outcomeConstructor.setAccessible(true);
    refConstructor.setAccessible(true);
    recordConstructor.setAccessible(true);

    List<OntologyUsePublishedOutcome> outcomes = new ArrayList<>(locals);
    outcomes.add(reference);
    Map<String, Object> outcomesByTask = new TreeMap<>();
    Map<Object, Object> records = new LinkedHashMap<>();
    for (OntologyUsePublishedOutcome published : outcomes) {
      Object privateOutcome = outcomeConstructor.newInstance(published);
      outcomesByTask.put(published.taskRef(), privateOutcome);
      // Formal catalog inputs remain limited to the actual validation catalog; pending concrete
      // LOCAL definitions stay in the typed response for ownership-only reading.
      for (OntologyRecordRef ref : validReferences(published.validation())) {
        JsonNode value = published.response().orElseThrow().toJson().at(ref.path());
        assertThat(value).as("actual published record %s", ref).isInstanceOf(ObjectNode.class);
        Object privateRef = refConstructor.newInstance(ref.taskRef(), ref.category(), ref.path());
        records.put(
            privateRef,
            recordConstructor.newInstance(privateRef, value.deepCopy(), privateOutcome));
      }
    }

    Constructor<?> inputsConstructor = inputsType.getDeclaredConstructors()[0];
    inputsConstructor.setAccessible(true);
    return inputsConstructor.newInstance(
        null,
        manifest,
        outcomesByTask,
        records,
        Map.of(),
        Map.of(),
        ZERO_SHA,
        ZERO_SHA,
        ZERO_SHA);
  }

  private static boolean ownerAvailable(
      Object inputs, OntologyUsePublishedOutcome outcome, OntologyRecordRef reference)
      throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> recordType = nested(consumer, "Record");
    Method method = consumer.getDeclaredMethod("fixedOwnerAvailable", inputsType, recordType);
    method.setAccessible(true);
    Constructor<?> outcomeConstructor =
        nested(consumer, "Outcome").getDeclaredConstructor(OntologyUsePublishedOutcome.class);
    Constructor<?> refConstructor =
        nested(consumer, "Ref").getDeclaredConstructor(String.class, String.class, String.class);
    Constructor<?> recordConstructor =
        recordType.getDeclaredConstructor(
            nested(consumer, "Ref"), ObjectNode.class, nested(consumer, "Outcome"));
    outcomeConstructor.setAccessible(true);
    refConstructor.setAccessible(true);
    recordConstructor.setAccessible(true);
    JsonNode value = outcome.response().orElseThrow().toJson().at(reference.path());
    assertThat(value).as("actual root detail %s", reference).isInstanceOf(ObjectNode.class);
    Object privateRef =
        refConstructor.newInstance(reference.taskRef(), reference.category(), reference.path());
    Object privateOutcome = outcomeConstructor.newInstance(outcome);
    Object record = recordConstructor.newInstance(privateRef, value.deepCopy(), privateOutcome);
    return (Boolean) method.invoke(null, inputs, record);
  }

  private static Object privateRef(OntologyRecordRef reference) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Constructor<?> constructor =
        nested(consumer, "Ref").getDeclaredConstructor(String.class, String.class, String.class);
    constructor.setAccessible(true);
    return constructor.newInstance(reference.taskRef(), reference.category(), reference.path());
  }

  private static void closeDependencies(Object inputs, Set<Object> eligible) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> overlayType = nested(consumer, "Overlay");
    Constructor<?> constructor = overlayType.getDeclaredConstructor();
    constructor.setAccessible(true);
    Object overlay = constructor.newInstance();
    Method method =
        consumer.getDeclaredMethod("closeDependencies", inputsType, Set.class, overlayType);
    method.setAccessible(true);
    method.invoke(null, inputs, eligible, overlay);
  }

  private static OntologyUsePublishedOutcome withSourceMap(
      ActualCase actual, ObjectNode sourceMap) {
    PreparedOntologyUseRequest original = actual.prepared;
    PreparedUse packet =
        new PreparedUse(
            original.packet().task(),
            original.packet().input(),
            sourceMap,
            original.packet().organizationReceipt());
    PreparedOntologyUseRequest prepared =
        new PreparedOntologyUseRequest(
            packet,
            original.request(),
            original.fingerprint(),
            original.schema(),
            original.measurements(),
            original.executionIdentity());
    OntologyUseJobOutcome outcome =
        new OntologyUseJobOutcome(
            actual.published.taskRef(),
            actual.published.kind(),
            actual.published.status(),
            actual.published.structureValid(),
            actual.published.contractComplete(),
            actual.published.response().orElseThrow(),
            actual.published.validation(),
            OntologyUseJobOutcome.preparedSnapshot(prepared),
            actual.published.inputFingerprint(),
            actual.published.completeMetadata());
    return OntologyUsePublishedOutcome.from(outcome);
  }

  private static ObjectNode invokeGeneralNoLinkResponse(PreparedOntologyUseRequest prepared) {
    try {
      Method method =
          OntologyScopedReferenceValidationTest.class.getDeclaredMethod(
              "generalNoLinkResponse", PreparedOntologyUseRequest.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, prepared);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("actual generalNoLinkResponse failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("actual generalNoLinkResponse helper is unavailable", failure);
    }
  }

  private static List<OntologyRecordRef> rootDetails(OntologyUseValidationReport report) {
    return report.validReferences().stream()
        .filter(
            reference -> {
              List<String> tokens = OntologyRecordRef.pointerTokens(reference.path());
              return tokens.size() >= 3 && "entityDetails".equals(tokens.get(0));
            })
        .toList();
  }

  private static List<OntologyRecordRef> detailsForAlias(
      List<OntologyRecordRef> details, String alias) {
    return details.stream()
        .filter(reference -> alias.equals(OntologyRecordRef.pointerTokens(reference.path()).get(1)))
        .toList();
  }

  private static Set<String> aliases(List<OntologyRecordRef> details) {
    Set<String> result = new LinkedHashSet<>();
    for (OntologyRecordRef detail : details) {
      result.add(OntologyRecordRef.pointerTokens(detail.path()).get(1));
    }
    return result;
  }

  private static Set<OntologyRecordRef> localEntityRecords(
      List<OntologyUsePublishedOutcome> locals) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (OntologyUsePublishedOutcome local : locals) {
      if (local.kind() != OntologyUseKind.LOCAL) continue;
      ObjectNode response = local.response().orElseThrow().toJson();
      for (OntologyRecordRef reference :
          OntologyUsePrerequisites.completeRecordDirectory(
              local.taskRef(), local.kind(), response)) {
        if (!"entities".equals(reference.category())) continue;
        JsonNode value = response.at(reference.path());
        if (!(value instanceof ObjectNode)) continue;
        String modelingKind = value.path("modelingKind").asText();
        if ("BUSINESS_ENTITY".equals(modelingKind) || "SUBTYPE".equals(modelingKind)) {
          result.add(reference);
        }
      }
    }
    return result;
  }

  private static OntologyUsePublishedOutcome localOutcome(
      List<OntologyUsePublishedOutcome> locals, OntologyRecordRef reference) {
    return locals.stream()
        .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
        .filter(outcome -> outcome.taskRef().equals(reference.taskRef()))
        .findFirst()
        .orElseThrow(
            () ->
                new AssertionError(
                    "actual LOCAL outcome is absent for entity record: " + reference));
  }

  private static List<OntologyRecordRef> validReferences(ObjectNode validation) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : validation.path("validReferenceCatalog")) {
      result.add(recordRef(value));
    }
    return result;
  }

  private static OntologyRecordRef recordRef(JsonNode value) {
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static ObjectNode requiredObject(JsonNode parent, String field) {
    JsonNode value = parent.path(field);
    assertThat(value).as("required object %s", field).isInstanceOf(ObjectNode.class);
    return (ObjectNode) value;
  }

  private static String soleField(JsonNode object) {
    var fields = object.fieldNames();
    assertThat(fields.hasNext()).as("fixed map is nonempty").isTrue();
    String field = fields.next();
    assertThat(fields.hasNext()).as("fixed fixture has one page pair").isFalse();
    return field;
  }

  private static List<String> textValues(JsonNode values) {
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      assertThat(value.isTextual()).as("fixed definition alias").isTrue();
      result.add(value.asText());
    }
    assertThat(result).as("fixed definition aliases").isNotEmpty();
    return result;
  }

  private static String useRole(ObjectNode input, String useRef) {
    for (JsonNode use : input.path("uses")) {
      if (useRef.equals(use.path("useRef").asText())) return use.path("role").asText();
    }
    throw new AssertionError("actual prepared use is absent: " + useRef);
  }

  private static Class<?> nested(Class<?> owner, String simpleName) {
    for (Class<?> nested : owner.getDeclaredClasses()) {
      if (nested.getSimpleName().equals(simpleName)) return nested;
    }
    throw new AssertionError("missing private nested type: " + owner.getName() + "$" + simpleName);
  }

  private static ObjectNode completionMetadata() {
    try {
      Method method =
          OntologyScopedCatalogOwnershipTest.class.getDeclaredMethod("completionMetadata");
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("existing fixture metadata helper failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("existing fixture metadata helper is unavailable", failure);
    }
  }

  private record ActualCase(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      ObjectNode raw,
      OntologyUseValidationReport report,
      OntologyUsePublishedOutcome published,
      List<OntologyUsePublishedOutcome> locals) {}
}
