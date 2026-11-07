package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.Sha256Digest;

/**
 * Formal declaration selection/routing only; a successful Current cap requires Root's real gate.
 */
class OntologyCurrentRecordAuthenticationTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TYPE =
      "org.sourceanalysis.app.adapter.cli.OntologyCurrentRecordAuthentication";
  @TempDir Path temporary;

  @Test
  void derivesSourcePathsFromBothActualV4RecipeShapesWithoutAWorkspaceInventory() throws Exception {
    entry();
    try (Fixture f = fixture()) {
      assertThat(sourcePaths(f.policy(), saved(f)))
          .containsExactly("src/main/java/fixture/tickets/ServiceTicket.java");
    }
  }

  @Test
  void selectsTheEightFrozenBuildTasksInsideTheUnchanged395TaskParentScope() throws Exception {
    ObjectNode parentScope = JsonNodeFactory.instance.objectNode();
    ArrayNode global = parentScope.putArray("taskRefs");
    List<String> expected = new ArrayList<>();
    for (int i = 0; i < 7; i++) expected.add("selected-local-" + i);
    expected.add("selected-reference");
    expected.forEach(global::add);
    for (int i = 8; i < 395; i++) global.add("global-only-" + i);
    ObjectNode evidence = JsonNodeFactory.instance.objectNode().put("taskKey", "selected-build");
    ObjectNode reading =
        evidence.putObject("readingResult").put("taskKey", "selected-build").put("kind", "BUILD");
    ObjectNode frozenTask =
        reading
            .putObject("metadata")
            .putObject("frozenTask")
            .put("taskKey", "selected-build")
            .put("kind", "BUILD");
    ArrayNode selected = frozenTask.putArray("scopeTaskRefs");
    expected.forEach(selected::add);
    Set<String> actual = buildScope(parentScope, evidence);
    assertThat(actual.size()).isEqualTo(8);
    assertThat(actual).containsExactlyInAnyOrderElementsOf(expected);
    assertThat(global.size()).isEqualTo(395);
    selected.add("outside-the-parent");
    assertThatThrownBy(() -> buildScope(parentScope, evidence))
        .isInstanceOf(IllegalArgumentException.class);
    frozenTask.remove("scopeTaskRefs");
    assertThatThrownBy(() -> buildScope(parentScope, evidence))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsWrongShaMissingExtraOrRepeatedHistoricalPolicies() throws Exception {
    entry();
    try (Fixture f = fixture()) {
      List<Object> values = saved(f);
      for (List<?> changed :
          List.of(
              List.of(values.get(0)),
              List.of(values.get(0), values.get(1), values.get(1)),
              List.of(values.get(0), values.get(0))))
        assertThatThrownBy(() -> sourcePaths(f.policy(), changed))
            .isInstanceOf(IllegalArgumentException.class);
      ((ObjectNode) f.current().at("/historicalAttempts/0/policyReference"))
          .put("sha256", "0".repeat(64));
      assertThatThrownBy(() -> sourcePaths(f.policy(), values))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("file or SHA");
    }
  }

  @Test
  void rejectsDisagreementBetweenTheThreeExplicitHistoricalPathDirectories() throws Exception {
    entry();
    try (Fixture f = fixture()) {
      ObjectNode old = f.old().get(0).toJson();
      ((ObjectNode) old.at("/targets/0/recipes/0/sourceMap/readingBlocks/0/sourceRange"))
          .put("path", "different/source.java");
      f.old().set(0, OntologyRecordCorrectionPolicy.reopenProtectedV4(old));
      ((ObjectNode) f.current().at("/historicalAttempts/0/policyReference"))
          .put("sha256", hash(JSON.encodeCanonical(old)));
      assertThatThrownBy(() -> sourcePaths(f.policy(), saved(f)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("source path sets differ");
    }
  }

  @Test
  void refusesDuplicateUnknownWrongRowOrWrongPlanForwardInputsBeforeAnyStoreRead()
      throws Exception {
    entry();
    try (Fixture f = fixture()) {
      ObjectNode original = f.current().deepCopy();
      for (Consumer<ObjectNode> mutation :
          List.<Consumer<ObjectNode>>of(
              wire ->
                  wire.withObject("currentBaseline")
                      .withArray("forwardWitnesses")
                      .add(wire.at("/currentBaseline/forwardWitnesses/0").deepCopy()),
              wire ->
                  ((ObjectNode) wire.at("/currentBaseline/forwardWitnesses/0"))
                      .put("kind", "UNREGISTERED_INPUT"),
              wire ->
                  ((ObjectNode) wire.at("/currentBaseline/forwardWitnesses/0/reference"))
                      .put("recordPath", "/0/baseViewCheckpoint"))) {
        f.current().removeAll();
        f.current().setAll(original.deepCopy());
        mutation.accept(f.current());
        StopStore store = new StopStore();
        assertThatThrownBy(() -> authenticate(f, store, f.currentRef()))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(store.visits).isZero();
      }
      f.current().removeAll();
      f.current().setAll(original);
      StopStore store = new StopStore();
      assertThatThrownBy(() -> authenticate(f, store, checkpoint('e')))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(store.visits).isZero();
    }
  }

  @Test
  void validSavedDeclarationsReachTheExistingOriginReaderWithoutFabricatingACurrentCapability()
      throws Exception {
    entry();
    try (Fixture f = fixture()) {
      StopStore store = new StopStore();
      assertThatThrownBy(() -> authenticate(f, store, f.currentRef()))
          .isInstanceOf(OriginReaderReached.class);
      assertThat(store.visits).isEqualTo(1);
    }
  }

  private Fixture fixture() throws Exception {
    Class<?> type =
        Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTargetTest");
    Constructor<?> constructor = type.getDeclaredConstructor();
    constructor.setAccessible(true);
    Object owner = constructor.newInstance();
    var directory = type.getDeclaredField("temporary");
    directory.setAccessible(true);
    Path journal = Files.createTempDirectory(temporary, "source-auth-");
    directory.set(owner, journal);
    Object historical = call(type.getDeclaredMethod("historyFixture"), owner);
    @SuppressWarnings("unchecked")
    List<OntologyRecordCorrectionPolicy> originalPolicies =
        (List<OntologyRecordCorrectionPolicy>) value(historical, "policies");
    List<OntologyRecordCorrectionPolicy> policies = new ArrayList<>();
    for (var original : originalPolicies) {
      ObjectNode wire = original.toJson();
      for (JsonNode recipe : wire.at("/targets/0/recipes"))
        for (JsonNode row : recipe.path("sourceMap").path("bodyOrigins")) {
          ObjectNode body = (ObjectNode) row;
          body.withObject("range").set("path", body.remove("path"));
          body.withObject("range").set("sha256", body.remove("sha256"));
        }
      policies.add(OntologyRecordCorrectionPolicy.reopenProtectedV4(wire));
    }
    @SuppressWarnings("unchecked")
    List<OntologyRecordCorrectionPolicy.HistoricalAttempt> attempts =
        (List<OntologyRecordCorrectionPolicy.HistoricalAttempt>) value(historical, "attempts");
    Class<?> currentFixture =
        Class.forName(
            "org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrectionPolicyTest");
    ObjectNode current = (ObjectNode) call(currentFixture.getDeclaredMethod("wire"), null);
    ObjectNode old = policies.get(0).toJson();
    ObjectNode target = (ObjectNode) old.at("/targets/0");
    current.withObject("sourceBasis").put("sourceBasisKey", old.path("sourceBasisKey").asText());
    ObjectNode origin = current.withObject("originAnchor");
    origin.removeAll();
    for (String field :
        List.of(
            "stableIdentity",
            "originalTaskKey",
            "category",
            "recordKey",
            "recordPath",
            "originalPreimageSha256",
            "originalBuildReceipt")) origin.set(field, target.path(field).deepCopy());
    ObjectNode baseline = current.withObject("currentBaseline");
    ModulePublicationReference now = checkpoint('a'),
        prior = checkpoint('b'),
        adopted = checkpoint('c'),
        handoff = checkpoint('d');
    ((ObjectNode) baseline.path("retainedNativeBefore")).set("checkpoint", wire(handoff));
    ((ObjectNode) baseline.path("viewBefore")).set("checkpoint", wire(now));
    ArrayNode witnesses = baseline.putArray("forwardWitnesses");
    witness(witnesses, now, "ontology-source-map.jsonl", "/1/baseViewCheckpoint");
    witness(witnesses, prior, "ontology-refinement.jsonl", "/1/adoptionPlan/baseViewCheckpoint");
    witness(witnesses, adopted, "ontology-refinement.jsonl", "/1/adoptionPlan/handoffCheckpoint");
    witness(witnesses, adopted, "ontology-refinement.jsonl", "/1/adoptionPlan/decisions/0");
    witness(witnesses, adopted, "ontology-refinement.jsonl", "/1/adoptionPlan/decisions/1");
    witness(
        witnesses, adopted, "ontology-catalog.json", "/derivedView/effectiveCatalog/objects/13");
    witness(
        witnesses, adopted, "ontology-catalog.json", "/derivedView/effectiveCatalog/objects/39");
    witness(
        witnesses,
        adopted,
        "ontology-catalog.json",
        "/derivedView/semanticRelationCompletion/operationFacts/0");
    witness(witnesses, handoff, "ontology-source-map.jsonl", "/1/currentOrigin");
    for (JsonNode witness : witnesses)
      ((ObjectNode) witness)
          .put("afterSha256", baseline.at("/currentEditBefore/recordSha256").asText());
    ArrayNode history = current.putArray("historicalAttempts");
    for (int i = 0; i < 2; i++) {
      var attempt = attempts.get(i);
      ObjectNode row =
          history
              .addObject()
              .put("round", i + 1)
              .put("policyVersion", "ontology-record-correction-policy-v4")
              .put("materialVersion", "ontology-refinement-material-v3")
              .put("responseVersion", "ontology-refinement-response-v3")
              .put("priorRunId", attempt.priorRunId())
              .put("taskKey", attempt.taskKey())
              .put("inputFingerprint", attempt.inputFingerprint())
              .put("outcomeSha256", attempt.outcomeSha256())
              .put("rawSha256", attempt.rawSha256());
      row.putObject("policyReference")
          .put("fileName", "old-" + (i + 1) + ".json")
          .put("sha256", hash(JSON.encodeCanonical(policies.get(i).toJson())));
    }
    return new Fixture(
        (AutoCloseable) historical,
        current,
        policies,
        (VerifiedSourceTextSet) value(historical, "sources"),
        journal,
        now,
        handoff);
  }

  private static void witness(
      ArrayNode rows, ModulePublicationReference checkpoint, String file, String path) {
    ObjectNode row =
        rows.addObject()
            .put("kind", "REGISTERED_CURRENT_PROJECTION_INPUT")
            .put("beforeSha256", "2".repeat(64))
            .put("afterSha256", "3".repeat(64));
    row.putObject("reference")
        .put("fileName", file)
        .put("recordPath", path)
        .put("recordSha256", "4".repeat(64))
        .set("checkpoint", wire(checkpoint));
  }

  private static List<Object> saved(Fixture f) throws Exception {
    List<Object> result = new ArrayList<>();
    Class<?> type = Class.forName(TYPE + "$SavedPolicy");
    Constructor<?> constructor =
        type.getDeclaredConstructor(
            String.class, ImmutableBytes.class, OntologyRecordCorrectionPolicy.class);
    constructor.setAccessible(true);
    for (int i = 0; i < f.old().size(); i++)
      result.add(
          constructor.newInstance(
              "old-" + (i + 1) + ".json",
              JSON.encodeCanonical(f.old().get(i).toJson()),
              f.old().get(i)));
    return result;
  }

  @SuppressWarnings("unchecked")
  private static List<String> sourcePaths(
      OntologyRecordCorrectionPolicy.CurrentPolicy policy, List<?> old) throws Exception {
    return (List<String>)
        call(
            entry()
                .getDeclaredMethod(
                    "sourcePaths", OntologyRecordCorrectionPolicy.CurrentPolicy.class, List.class),
            null,
            policy,
            old);
  }

  private static Object authenticate(
      Fixture fixture, CanonicalModuleArtifactStore store, ModulePublicationReference current)
      throws Exception {
    return call(
        entry()
            .getDeclaredMethod(
                "authenticate",
                CanonicalModuleArtifactStore.class,
                OntologyRecordCorrectionPolicy.CurrentPolicy.class,
                List.class,
                VerifiedSourceTextSet.class,
                Path.class,
                ModulePublicationReference.class,
                ModulePublicationReference.class),
        null,
        store,
        fixture.policy(),
        saved(fixture),
        fixture.sources(),
        fixture.journal(),
        current,
        fixture.handoff());
  }

  @SuppressWarnings("unchecked")
  private static Set<String> buildScope(ObjectNode parentScope, ObjectNode evidence)
      throws Exception {
    return (Set<String>)
        call(
            entry().getDeclaredMethod("buildScope", ObjectNode.class, ObjectNode.class),
            null,
            parentScope,
            evidence);
  }

  private static Class<?> entry() {
    try {
      return Class.forName(TYPE);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError(
          "RED: formal current-record authentication helper is missing", missing);
    }
  }

  private static Object value(Object owner, String name) throws Exception {
    return call(owner.getClass().getDeclaredMethod(name), owner);
  }

  private static Object call(Method method, Object owner, Object... args) throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(owner, args);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception e) throw e;
      if (failure.getCause() instanceof Error e) throw e;
      throw failure;
    }
  }

  private static String hash(ImmutableBytes bytes) {
    return org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(
        bytes.copyToByteArray());
  }

  private static ModulePublicationReference checkpoint(char value) {
    String sha = String.valueOf(value).repeat(64);
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + sha),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE,
            6,
            "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + sha),
        ModuleReceiptId.parse("module-receipt:" + sha),
        Sha256Digest.parse(sha));
  }

  private static ObjectNode wire(ModulePublicationReference reference) {
    var a = (AnalysisStepModuleAddress) reference.address();
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.putObject("address")
        .put("runId", a.runId().value())
        .put("analysisStepKey", a.analysisStepKey().wireValue())
        .put("moduleNumber", a.moduleNumber())
        .put("moduleKey", a.moduleKey());
    return node.put("moduleArtifactRoot", reference.moduleArtifactRoot().value())
        .put("moduleReceiptId", reference.moduleReceiptId().value())
        .put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
  }

  private record Fixture(
      AutoCloseable historical,
      ObjectNode current,
      List<OntologyRecordCorrectionPolicy> old,
      VerifiedSourceTextSet sources,
      Path journal,
      ModulePublicationReference currentRef,
      ModulePublicationReference handoff)
      implements AutoCloseable {
    OntologyRecordCorrectionPolicy.CurrentPolicy policy() {
      return OntologyRecordCorrectionPolicy.reopenCurrent(current);
    }

    public void close() throws Exception {
      historical.close();
    }
  }

  private static final class OriginReaderReached extends IllegalStateException {}

  private static final class StopStore implements CanonicalModuleArtifactStore {
    int visits;

    public InstalledModulePublication install(ModuleInstallRequest request) {
      throw new AssertionError("installation forbidden");
    }

    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      throw new AssertionError("unexpected policy lookup");
    }

    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      throw new AssertionError("unexpected full reopen");
    }

    public <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(
        ModulePublicationReference reference, Set<String> files, PayloadStreamVisitor<T> visitor) {
      visits++;
      throw new OriginReaderReached();
    }
  }
}
