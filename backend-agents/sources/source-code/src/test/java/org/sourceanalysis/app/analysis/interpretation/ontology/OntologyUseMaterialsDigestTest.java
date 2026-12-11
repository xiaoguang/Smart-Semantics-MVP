package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyUseMaterialsDigestTest {
  @Test void largeCanonicalIdentityDoesNotRequireAnEquallyLargeByteArray() throws Exception {
    String classpath=System.getProperty("surefire.test.class.path",System.getProperty("java.class.path"));
    var log=Files.createTempFile("bounded-material-digest-",".log");
    Process child=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-Xmx48m","-cp",classpath,BoundedDigestProbe.class.getName())
        .redirectErrorStream(true).redirectOutput(log.toFile()).start();
    assertThat(child.waitFor(45,java.util.concurrent.TimeUnit.SECONDS)).as("bounded digest terminated").isTrue();
    String result=Files.readString(log);assertThat(child.exitValue()).withFailMessage(result).isZero();assertThat(result).contains("BOUNDED_DIGEST_OK");
  }
  @Test void allThreeMaterialIdentitiesKeepTheOriginalCanonicalDefinition() {
    var input=input();input.withArray("bodyStore").addObject().put("bodyRef","body:one").put("text","\u4ed3\u5e93\r\nquoted \" source");
    var source=JsonNodeFactory.instance.objectNode().put("sourceKey","source:one");source.putArray("projectionSegments").add("one").add("two");
    var receipt=JsonNodeFactory.instance.objectNode().put("condition",true);
    var m=new OntologyUseMaterials("source:one",input,receipt,source);var codec=new CanonicalJsonCodec();
    assertThat(m.sourceMapSha256()).isEqualTo(UseTaskManifest.sha256(codec.encodeCanonical(source)));
    assertThat(m.organizationReceiptSha256()).isEqualTo(UseTaskManifest.sha256(codec.encodeCanonical(receipt)));
    var identity=JsonNodeFactory.instance.objectNode();identity.set("input",input);identity.set("sourceMap",source);
    assertThat(m.materialFingerprint()).isEqualTo(UseTaskManifest.sha256(codec.encodeCanonical(identity)));
    source.put("mutated",true);receipt.put("mutated",true);input.withArray("bodyStore").removeAll();
    assertThat(m.sourceMap().has("mutated")).isFalse();assertThat(m.input().path("bodyStore")).hasSize(1);
  }

  @Test void byteOwnedOriginalsPreserveCompleteCanonicalDigestAndDefensiveExpansion() {
    var codec = new CanonicalJsonCodec();
    String entryId = "entry:\"中😀";
    var entry = JsonNodeFactory.instance.objectNode().put("entryId", entryId)
        .put("sourceKey", "source:one").put("text", "quote \" slash \\ line\n😀");
    var corpus = OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of(entryId, codec.encodeCanonical(entry)),
        JsonNodeFactory.instance.objectNode());
    var source = JsonNodeFactory.instance.objectNode().put("sourceKey", "source:one");
    source.put("😀", "supplementary"); source.put("\ue000", "bmp");
    source.putNull("quoted\"field"); source.putArray("originalEntries");
    var materials = OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of(entryId));
    ObjectNode expanded = materials.sourceMap();
    assertThat(expanded.path("originalEntries").get(0).path("originalEvidence")).isEqualTo(entry);
    assertThat(materials.sourceMapSha256())
        .isEqualTo(UseTaskManifest.sha256(codec.encodeCanonical(expanded)));
    ((ObjectNode) expanded.path("originalEntries").get(0).path("originalEvidence")).put("text", "changed");
    expanded.put("new", true);
    assertThat(materials.sourceMap().path("originalEntries").get(0).path("originalEvidence"))
        .isEqualTo(entry);
    assertThat(materials.sourceMap().has("new")).isFalse();
  }

  @Test void byteOwnedOriginalsVerifySameOwnerAndExactDifferentCorpusValues() {
    var codec = new CanonicalJsonCodec();
    var entry = JsonNodeFactory.instance.objectNode().put("entryId", "entry:one")
        .put("sourceKey", "source:one").put("number", 1);
    var corpus = OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", codec.encodeCanonical(entry)),
        JsonNodeFactory.instance.objectNode());
    var source = JsonNodeFactory.instance.objectNode().put("sourceKey", "source:one");
    source.putArray("originalEntries");
    var materials = OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of("entry:one"));
    materials.requireExactOriginalEntries(corpus);
    var equal = new OntologyEvidenceCorpus("source:one", Map.of("entry:one", entry));
    materials.requireExactOriginalEntries(equal);

    var differentNumericNode = entry.deepCopy().put("number", 1L);
    assertThat(codec.encodeCanonical(differentNumericNode)).isEqualTo(codec.encodeCanonical(entry));
    var numericMismatch = new OntologyEvidenceCorpus("source:one", Map.of("entry:one", differentNumericNode));
    assertThatThrownBy(() -> materials.requireExactOriginalEntries(numericMismatch))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ORIGINAL_ENTRY_IDENTITY_MISMATCH");
    var missing = new OntologyEvidenceCorpus("source:one", Map.of());
    assertThatThrownBy(() -> materials.requireExactOriginalEntries(missing))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ORIGINAL_ENTRY_IDENTITY_MISMATCH");
    var extraEntries = new LinkedHashMap<String, com.fasterxml.jackson.databind.JsonNode>();
    extraEntries.put("entry:one", entry);
    extraEntries.put("entry:two", JsonNodeFactory.instance.objectNode().put("entryId", "entry:two"));
    var extra = new OntologyEvidenceCorpus("source:one", extraEntries);
    assertThatThrownBy(() -> materials.requireExactOriginalEntries(extra))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ORIGINAL_ENTRY_IDENTITY_MISMATCH");
  }

  @Test void orderedProjectedBytesKeepTheirOriginalOrderAndCanonicalMapIdentity() {
    var codec = new CanonicalJsonCodec();
    var entry = JsonNodeFactory.instance.objectNode().put("z", "last in canonical order")
        .put("entryId", "entry:one").put("a", "first in canonical order");
    var bytes = ImmutableBytes.copyOf(entry.toString().getBytes(StandardCharsets.UTF_8));
    var corpus = OntologyEvidenceCorpus.takeProjectedOwnership(
        "source:one", Map.of("entry:one", bytes), JsonNodeFactory.instance.objectNode());
    var source = JsonNodeFactory.instance.objectNode().put("sourceKey", "source:one");
    source.putArray("originalEntries");
    var materials = OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of("entry:one"));
    assertThat(corpus.entry("entry:one").toString()).isEqualTo(entry.toString());
    assertThat(materials.sourceMap().path("originalEntries").get(0).path("originalEvidence").toString())
        .isEqualTo(entry.toString());
    assertThat(materials.sourceMapSha256())
        .isEqualTo(UseTaskManifest.sha256(codec.encodeCanonical(materials.sourceMap())));
    materials.requireExactOriginalEntries(corpus);
  }

  @Test void byteOwnedOriginalsRejectIncompleteOrConflictingOwnerBindings() {
    var codec = new CanonicalJsonCodec();
    var entry = JsonNodeFactory.instance.objectNode().put("entryId", "entry:one");
    var corpus = OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", codec.encodeCanonical(entry)),
        JsonNodeFactory.instance.objectNode());
    var source = JsonNodeFactory.instance.objectNode().put("sourceKey", "source:one");
    source.putArray("originalEntries");
    assertThatThrownBy(() -> OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("owner is invalid");
    assertThatThrownBy(() -> OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of("entry:one", "entry:one")))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("owner is invalid");
    source.withArray("originalEntries").addObject();
    assertThatThrownBy(() -> OntologyUseMaterials.fromCompletedPreparation(
        "source:one", input(), JsonNodeFactory.instance.objectNode(), source,
        corpus.entryBytes(), List.of("entry:one")))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("owner is invalid");
  }
  static ObjectNode input(){var input=JsonNodeFactory.instance.objectNode();for(String key:java.util.List.of("bodyStore","sourceUnits","useInventory","selectionInventory","necessaryLinks","technicalGaps"))input.putArray(key);return input;}
  public static class BoundedDigestProbe {
    public static void main(String[] args){
      var source=JsonNodeFactory.instance.objectNode().put("sourceKey","source:one");var rows=source.putArray("projectionSegments");String text="x".repeat(1024*1024);for(int i=0;i<128;i++)rows.add(text);
      var m=new OntologyUseMaterials("source:one",input(),JsonNodeFactory.instance.objectNode(),source);
      if(!m.sourceMapSha256().matches("[0-9a-f]{64}") || !m.materialFingerprint().matches("[0-9a-f]{64}"))throw new AssertionError("identity missing");
      System.out.println("BOUNDED_DIGEST_OK");
    }
  }
}
