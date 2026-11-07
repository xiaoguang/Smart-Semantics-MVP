package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** RED contracts for exact-range source supplementation from the frozen source set. */
class OntologyDirectedSourceSupplementTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Path RECEIPT =
      Path.of(
          ".workspace/ontology-binding-gap-completion-experiment-20261023/sources/receipt.json");
  private static final Path ORIGINAL_SOURCE_V2 =
      Path.of(
          ".workspace/ontology-use-implementation-20261018/schema-trigger-diagnosis-20261019/"
              + "semantic-continuation-v1/model-jobs/model-jobs/"
              + "c401903ae6bd8085094d2498a369d063c573f5daba878e625a45adaf81998e17/"
              + "ontology-refinement/refinement-other-in-sales-return-source-v2/ontology-outcome.json");
  private static final Path SOURCE_REQUIREMENTS =
      Path.of(".workspace/ontology-record-correction-loop-experiment-20261024/source-requirements.json");
  private static final Path SOURCE_CLOSURE_RECIPE =
      Path.of(".workspace/ontology-record-correction-loop-experiment-20261024/source-closure-recipe.json");

  @Test
  void directedSupplementAddsOnlyRegisteredFrozenSlicesToTheOriginalPacket() throws Exception {
    ObjectNode originalActualInput = decodeOriginalInput();
    ObjectNode closureRecipe = readObject(SOURCE_CLOSURE_RECIPE);
    ObjectNode directedTask = (ObjectNode) closureRecipe.path("task").deepCopy();
    ObjectNode actualInput =
        (ObjectNode) closureRecipe.path("material").path("actualInput").deepCopy();
    ObjectNode registeredSourceMap =
        (ObjectNode) closureRecipe.path("material").path("sourceMap").deepCopy();
    VerifiedSourceTextSet frozenSources = frozenSources();

    // The original packet contains method names in CALLS, but not the registered exact bodies.
    assertThat(bodyRefs(originalActualInput))
        .doesNotContain("B3~EDIT_SUM", "B3~STATE", "B3~WRITE");
    assertThat(bodyRefs(originalActualInput)).contains("B3~1");

    // This is the actual source/material seam: verify the frozen recipe first, then prepare the
    // existing model-visible packet. No generic directed-supplement helper is introduced here.
    OntologyRefinementMaterial.verifyFrozenSourceRecipe(
        actualInput, registeredSourceMap, directedTask, frozenSources);
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput, registeredSourceMap, new OntologyRefinementInput.Task(directedTask));
    ObjectNode preparedInput = prepared.input();
    assertThat(bodyRefs(preparedInput))
        .contains("B5~1", "B3~SAVE", "B3~STATE", "B3~WRITE", "B3~EDIT_SUM");
    assertThat(preparedInput.path("sourceUses").isArray()).isTrue();
    for (JsonNode sourceUse : preparedInput.path("sourceUses")) {
      assertThat(sourceUse.has("sourceKey"))
          .as("sourceKey belongs to sourceUses.blocks entries")
          .isFalse();
      for (JsonNode block : sourceUse.path("blocks")) {
        assertThat(block.path("sourceKey").asText()).isNotBlank();
        assertThat(block.path("bodyRef").asText()).isNotBlank();
      }
    }

    // Every required exact range is both registered and actually sent in the selected block.
    for (JsonNode requirement : JSON.readTree(Files.readAllBytes(SOURCE_REQUIREMENTS))) {
      String sourceRef = requirement.path("sourceRef").asText();
      String blockRef = requirement.path("blockRef").asText();
      ObjectNode range = (ObjectNode) requirement.path("registeredRange");
      JsonNode registered =
          findReadingBlock(registeredSourceMap, sourceRef, blockRef).path("sourceRange");
      assertThat(registered.path("path")).isEqualTo(range.path("path"));
      assertThat(registered.path("bodyRef")).isEqualTo(range.path("bodyRef"));
      assertThat(registered.path("sourceStartOffsetUtf16"))
          .isEqualTo(range.path("sourceStartOffsetUtf16"));
      assertThat(registered.path("lengthUtf16")).isEqualTo(range.path("lengthUtf16"));
      assertThat(sentBlock(preparedInput, sourceRef, blockRef)).isNotNull();
    }
  }

  @Test
  void missingRegisteredSourceFailsBeforeAProviderBoundary() throws Exception {
    VerifiedSourceTextSet complete = frozenSources();
    List<VerifiedSourceTextDocument> withoutService =
        complete.documents().stream()
            .filter(
                document ->
                    !document.path()
                        .equals("jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java"))
            .toList();
    VerifiedSourceTextSet missing =
        new VerifiedSourceTextSet(
            complete.snapshotId(),
            complete.inventoryScopeKind(),
            complete.repositoryCompletionEligible(),
            complete.capabilityProfileRef(),
            complete.sourceInventoryRef(),
            complete.verifiedSnapshotRef(),
            complete.controls(),
            withoutService);

    assertThatThrownBy(
            () ->
                OntologyRefinementMaterial.verifyFrozenSourceRecipe(
                    (ObjectNode) readObject(SOURCE_CLOSURE_RECIPE).path("material").path("actualInput"),
                    (ObjectNode) readObject(SOURCE_CLOSURE_RECIPE).path("material").path("sourceMap"),
                    (ObjectNode) readObject(SOURCE_CLOSURE_RECIPE).path("task"),
                    missing))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("selected source path or SHA-256 is not in the frozen source basis");
  }

  private static List<String> bodyRefs(ObjectNode input) {
    List<String> refs = new ArrayList<>();
    input.path("sourceBodies").forEach(body -> refs.add(body.path("bodyRef").asText()));
    return refs;
  }

  private static JsonNode findReadingBlock(ObjectNode sourceMap, String sourceRef, String blockRef) {
    for (JsonNode block : sourceMap.path("readingBlocks")) {
      if (sourceRef.equals(block.path("sourceRef").asText())
          && blockRef.equals(block.path("blockRef").asText())) {
        return block;
      }
    }
    throw new AssertionError("registered reading block is missing: " + sourceRef + "/" + blockRef);
  }

  private static JsonNode sentBlock(ObjectNode input, String sourceRef, String blockRef) {
    for (JsonNode sourceUse : input.path("sourceUses")) {
      if (!sourceRef.equals(sourceUse.path("sourceRef").asText())) continue;
      for (JsonNode block : sourceUse.path("blocks")) {
        if (blockRef.equals(block.path("blockRef").asText())) return block;
      }
    }
    return null;
  }

  private static VerifiedSourceTextSet frozenSources() throws IOException {
    ObjectNode receipt = readObject(RECEIPT);
    ObjectNode basis = (ObjectNode) receipt.path("sourceBasis");
    ObjectNode prepared = (ObjectNode) basis.path("preparedSource");
    ObjectNode policy = (ObjectNode) prepared.path("artifactPolicyRegistryRef");
    ObjectNode schema = (ObjectNode) prepared.path("schemaBundleRef");
    List<VerifiedSourceTextDocument> documents = new ArrayList<>();
    for (JsonNode entry : receipt.path("files")) {
      byte[] bytes = Files.readAllBytes(Path.of(entry.path("saved").asText()).normalize());
      String sha = entry.path("sha256").asText();
      if (!sha.equals(sha256(bytes))) throw new AssertionError("frozen source digest drift: " + entry.path("path"));
      documents.add(
          new VerifiedSourceTextDocument(
              new ArtifactId("file:" + sha),
              entry.path("path").asText(),
              "100644",
              "text/plain; charset=UTF-8",
              bytes.length,
              new Sha256Digest(sha),
              ImmutableBytes.copyOf(bytes)));
    }
    ArtifactPolicyRegistryReference policyRef =
        new ArtifactPolicyRegistryReference(
            ArtifactId.parse(policy.path("artifactId").asText()),
            Sha256Digest.parse(policy.path("sha256").asText()));
    return new VerifiedSourceTextSet(
        basis.path("snapshotId").asText(),
        "BOUNDED_PATH_SET",
        false,
        reference("capability-profile", 'a'),
        reference("source-inventory", 'b'),
        reference("verified-snapshot", 'c'),
        new ArtifactControls(
            new Sha256Digest("d".repeat(64)),
            new Sha256Digest("e".repeat(64)),
            Sha256Digest.parse(schema.path("sha256").asText()),
            null,
            policyRef),
        documents);
  }

  private static ArtifactReference reference(String prefix, char value) {
    return new ArtifactReference(
        new ArtifactId(prefix + ":" + String.valueOf(value).repeat(64)),
        new Sha256Digest(String.valueOf(value).repeat(64)));
  }

  private static ObjectNode decodeOriginalInput() throws IOException {
    ObjectNode outcome = readObject(ORIGINAL_SOURCE_V2);
    String encoded = outcome.path("request").path("inputBase64").asText();
    return (ObjectNode) JSON.readTree(Base64.getDecoder().decode(encoded));
  }

  private static ObjectNode readObject(Path path) throws IOException {
    return (ObjectNode) JSON.readTree(Files.readAllBytes(path));
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
