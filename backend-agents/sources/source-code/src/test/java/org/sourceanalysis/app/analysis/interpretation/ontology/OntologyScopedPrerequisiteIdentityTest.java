package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;

/** Focused cross-run publication-identity checks for the scoped relation request seam. */
class OntologyScopedPrerequisiteIdentityTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final String REFERENCE_PROTOCOL =
      "urn:sourceanalysis:ontology-reference-response-v2";
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";

  @Test
  void relationFactoryDeclaresTypedPrerequisiteOverloadAndKeepsLegacyArity() {
    Method legacy = relationFactoryMethod(false);
    Method scoped = relationFactoryMethod(true);

    assertThat(legacy.getParameterTypes())
        .containsExactly(
            UseTaskManifest.class,
            String.class,
            OntologyEvidenceCorpus.class,
            OntologyUseMaterials.class,
            OntologyUsePrerequisites.class,
            OntologyProfile.class,
            ObjectNode.class,
            String.class,
            String.class,
            OntologyUseKind.class,
            String.class);
    assertThat(scoped.getParameterTypes())
        .containsExactly(
            UseTaskManifest.class,
            String.class,
            OntologyEvidenceCorpus.class,
            OntologyUseMaterials.class,
            OntologyUsePrerequisites.class,
            OntologyProfile.class,
            ObjectNode.class,
            String.class,
            String.class,
            OntologyUseKind.class,
            String.class,
            List.class);
    assertThat(scoped.getGenericParameterTypes()[11].getTypeName())
        .isEqualTo(
            "java.util.List<org.sourceanalysis.app.runtime.OntologyRunInputs$PrerequisiteRun>");
  }

  @Test
  void publicationIdentityChangesRAndBFingerprintWithoutChangingPreparedWire() {
    for (FactoryCase candidate : List.of(referenceCase(), bindingCase())) {
      OntologyRunInputs.PrerequisiteRun original = prerequisiteRun(candidate, "origin-a");
      OntologyRunInputs.PrerequisiteRun changed = prerequisiteRun(candidate, "origin-b");
      assertThat(original.referenceKey()).isNotEqualTo(changed.referenceKey());

      PreparedOntologyUseRequest withOriginal =
          prepareWithRuns(candidate, List.of(original));
      PreparedOntologyUseRequest withChanged = prepareWithRuns(candidate, List.of(changed));
      PreparedOntologyUseRequest withEmpty = prepareWithRuns(candidate, List.of());

      assertSamePreparedWire(candidate.legacy(), withEmpty);
      assertSamePreparedWire(candidate.legacy(), withOriginal);
      assertSamePreparedWire(withOriginal, withChanged);
      assertThat(withEmpty.fingerprint())
          .as("an empty new overload must retain the old fingerprint bytes")
          .isEqualTo(candidate.legacy().fingerprint());
      assertThat(withOriginal.fingerprint())
          .as("the cross-run publication reference must bind the fingerprint")
          .isNotEqualTo(candidate.legacy().fingerprint());
      assertThat(withOriginal.fingerprint())
          .as("changing only the origin publication must change the fingerprint")
          .isNotEqualTo(withChanged.fingerprint());

      List<OntologyRunInputs.PrerequisiteRun> mutable = new ArrayList<>(List.of(original));
      PreparedOntologyUseRequest stable = prepareWithRuns(candidate, mutable);
      mutable.clear();
      mutable.add(changed);
      assertThat(stable.fingerprint())
          .as("a prepared request must not retain the caller's mutable prerequisite list")
          .isEqualTo(withOriginal.fingerprint());
      assertThat(stable.request()).isEqualTo(withOriginal.request());
    }

    OntologyRunInputs.PrerequisiteRun original = prerequisiteRun(referenceCase(), "selection");
    List<OntologyRunInputs.PrerequisiteRun> callerList = new ArrayList<>(List.of(original));
    OntologyRunInputs.ScopedSelection selection =
        new OntologyRunInputs.ScopedSelection(
            "FRONTEND_REGISTERED", sha256("scope"), OntologyUseKind.REFERENCE, callerList);
    callerList.clear();
    assertThat(selection.prerequisiteRuns()).containsExactly(original);
    assertThatThrownBy(() -> selection.prerequisiteRuns().add(original))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void relationFactoryRejectsDuplicateOrderForeignSourceAndNativeManifestIdentity() {
    FactoryCase candidate = referenceCase();
    OntologyRunInputs.PrerequisiteRun first = prerequisiteRun(candidate, "order-a");
    OntologyRunInputs.PrerequisiteRun second = prerequisiteRun(candidate, "order-b");
    assertThat(first.referenceKey()).isNotEqualTo(second.referenceKey());

    assertRejected(candidate, List.of(first, first));

    List<OntologyRunInputs.PrerequisiteRun> reversed = List.of(first, second);
    if (first.referenceKey().compareTo(second.referenceKey()) < 0) {
      reversed = List.of(second, first);
    }
    assertThat(reversed.get(0).referenceKey())
        .isGreaterThan(reversed.get(1).referenceKey());
    assertRejected(candidate, reversed);

    OntologyRunInputs.PrerequisiteRun foreignSource =
        new OntologyRunInputs.PrerequisiteRun(
            first.runId(),
            first.checkpoint(),
            "foreign-source-key",
            first.useManifestSha256(),
            first.outcomeTaskRefsSha256());
    assertRejected(candidate, List.of(foreignSource));

    OntologyRunInputs.PrerequisiteRun foreignManifest =
        new OntologyRunInputs.PrerequisiteRun(
            first.runId(),
            first.checkpoint(),
            candidate.manifest().sourceKey(),
            sha256("foreign-native-manifest"),
            first.outcomeTaskRefsSha256());
    assertRejected(candidate, List.of(foreignManifest));
  }

  private static void assertSamePreparedWire(
      PreparedOntologyUseRequest expected, PreparedOntologyUseRequest actual) {
    assertThat(actual.packet().input()).isEqualTo(expected.packet().input());
    assertThat(actual.request()).isEqualTo(expected.request());
    assertThat(actual.request().presentedPrompt()).isEqualTo(expected.request().presentedPrompt());
    assertThat(actual.schema()).isEqualTo(expected.schema());
  }

  private static void assertRejected(
      FactoryCase candidate, List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    assertThatThrownBy(() -> prepareWithRuns(candidate, prerequisiteRuns))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static PreparedOntologyUseRequest prepareWithRuns(
      FactoryCase candidate, List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    Method method = relationFactoryMethod(true);
    try {
      Object value =
          method.invoke(
              FACTORY,
              candidate.manifest(),
              candidate.taskRef(),
              candidate.corpus(),
              candidate.materials(),
              candidate.prerequisites(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity(),
              candidate.scopeReceiptSha256(),
              candidate.finalTaskRefsSha256(),
              candidate.kind(),
              candidate.protocol(),
              prerequisiteRuns);
      assertThat(value).isInstanceOf(PreparedOntologyUseRequest.class);
      return (PreparedOntologyUseRequest) value;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("scoped relation preparation failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("scoped relation preparation API invocation failed", failure);
    }
  }

  private static Method relationFactoryMethod(boolean withPrerequisiteRuns) {
    Class<?>[] types =
        new Class<?>[] {
          UseTaskManifest.class,
          String.class,
          OntologyEvidenceCorpus.class,
          OntologyUseMaterials.class,
          OntologyUsePrerequisites.class,
          OntologyProfile.class,
          ObjectNode.class,
          String.class,
          String.class,
          OntologyUseKind.class,
          String.class
        };
    if (withPrerequisiteRuns) {
      types = Arrays.copyOf(types, types.length + 1);
      types[types.length - 1] = List.class;
    }
    try {
      return OntologyRequestFactory.class.getMethod("prepareScopedRelationUse", types);
    } catch (NoSuchMethodException failure) {
      throw new AssertionError(
          "missing prepareScopedRelationUse API overload; expected final List<"
              + "OntologyRunInputs.PrerequisiteRun>",
          failure);
    }
  }

  private static FactoryCase referenceCase() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    return new FactoryCase(
        reference.manifest(),
        reference.task().taskRef(),
        reference.fixture().corpus(),
        reference.fixture().materials(),
        reference.prerequisites(),
        OntologyUseKind.REFERENCE,
        REFERENCE_PROTOCOL,
        sha256("scope-receipt"),
        sha256("final-task-refs"),
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference));
  }

  private static FactoryCase bindingCase() {
    Object actualFixture =
        invokePrivateStatic(OntologyScopedBindingRequestTest.class, "sourceFixture");
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        (OntologyScopedRelationRequestTest.ReferenceCase) accessor(actualFixture, "reference");
    UseTaskManifest.Task binding =
        (UseTaskManifest.Task)
            invokePrivateStatic(OntologyScopedBindingRequestTest.class, "bindingTask", reference);
    @SuppressWarnings("unchecked")
    List<OntologyUsePrerequisites.Snapshot> snapshots =
        (List<OntologyUsePrerequisites.Snapshot>)
            invokePrivateStatic(
                OntologyScopedBindingRequestTest.class,
                "bindingSnapshots",
                actualFixture,
                binding);
    OntologyUseJobOutcome outcome =
        (OntologyUseJobOutcome) accessor(actualFixture, "outcome");
    OntologyUsePrerequisites prerequisites =
        OntologyUsePrerequisites.withReferenceEndpointProofs(snapshots, List.of(outcome));
    PreparedOntologyUseRequest legacy =
        (PreparedOntologyUseRequest)
            invokePrivateStatic(
                OntologyScopedBindingRequestTest.class, "prepareBinding", actualFixture);
    return new FactoryCase(
        reference.manifest(),
        binding.taskRef(),
        reference.fixture().corpus(),
        reference.fixture().materials(),
        prerequisites,
        OntologyUseKind.BUSINESS_BINDING,
        BUSINESS_PROTOCOL,
        sha256("binding-scope"),
        sha256("binding-final-task-refs"),
        legacy);
  }

  private static OntologyRunInputs.PrerequisiteRun prerequisiteRun(
      FactoryCase candidate, String originSeed) {
    AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + sha256(originSeed + "-run"));
    ModulePublicationReference checkpoint =
        new ModulePublicationReference(
            new AnalysisStepModuleAddress(
                runId,
                AnalysisStepKey.FLOW_INTERPRETATION,
                12,
                "ontology-single-recognizer"),
            ModuleArtifactRoot.parse("module-root:" + sha256(originSeed + "-root")),
            ModuleReceiptId.parse("module-receipt:" + sha256(originSeed + "-receipt-id")),
            new Sha256Digest(sha256(originSeed + "-receipt")));
    List<String> priorTaskRefs =
        candidate.prerequisites().snapshots().stream()
            .map(OntologyUsePrerequisites.Snapshot::taskRef)
            .sorted()
            .toList();
    return new OntologyRunInputs.PrerequisiteRun(
        runId,
        checkpoint,
        candidate.manifest().sourceKey(),
        candidate.manifest().canonicalSha256(),
        canonicalSha256(stringArray(priorTaskRefs)));
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JSON.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static String canonicalSha256(JsonNode value) {
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static Object accessor(Object value, String name) {
    try {
      Method method = value.getClass().getDeclaredMethod(name);
      method.setAccessible(true);
      return method.invoke(value);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      throw new AssertionError("private fixture accessor failed: " + name, cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("private fixture accessor is unavailable: " + name, failure);
    }
  }

  private static Object invokePrivateStatic(Class<?> owner, String name, Object... arguments) {
    Method target = null;
    for (Method method : owner.getDeclaredMethods()) {
      if (!method.getName().equals(name)
          || !Modifier.isStatic(method.getModifiers())
          || method.getParameterCount() != arguments.length) {
        continue;
      }
      Class<?>[] parameterTypes = method.getParameterTypes();
      boolean compatible = true;
      for (int index = 0; index < arguments.length; index++) {
        if (arguments[index] == null
            || !parameterTypes[index].isAssignableFrom(arguments[index].getClass())) {
          compatible = false;
          break;
        }
      }
      if (compatible) {
        target = method;
        break;
      }
    }
    if (target == null) {
      throw new AssertionError("private fixture helper is unavailable: " + name);
    }
    try {
      target.setAccessible(true);
      return target.invoke(null, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("private fixture helper failed: " + name, cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("private fixture helper invocation failed: " + name, failure);
    }
  }

  private record FactoryCase(
      UseTaskManifest manifest,
      String taskRef,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites,
      OntologyUseKind kind,
      String protocol,
      String scopeReceiptSha256,
      String finalTaskRefsSha256,
      PreparedOntologyUseRequest legacy) {}
}
