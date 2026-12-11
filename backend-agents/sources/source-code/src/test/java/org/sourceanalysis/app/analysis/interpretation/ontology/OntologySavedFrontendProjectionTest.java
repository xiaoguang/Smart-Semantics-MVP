package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

class OntologySavedFrontendProjectionTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();
  @Test void frontendProjectionPreservesJavaSqlAndEveryOtherSourceAndUsesExactEntryIds() throws Exception {
    ObjectNode base=N.objectNode().put("entryId","entry:one").put("schemaVersion","entry-evidence-v2");
    base.putObject("frontend").putArray("requestUses");
    base.putObject("java").put("method","unchanged");base.putObject("persistence").put("sql","unchanged");
    base.putObject("coverage").put("frontendStatus","NO_MATCHED_REQUEST").put("javaCollected",true);
    base.putArray("sourceRefs").addObject().put("kind","JAVA_METHOD").put("reference","java:one");
    base.putArray("limitations");
    ObjectNode provenance=N.objectNode();provenance.putObject("entryDirectory").putArray("entries");
    var corpus=new OntologyEvidenceCorpus("source:one",Map.of("entry:one",base),provenance);
    ArrayNode rows=rows("entry:one");var result=project(corpus,rows);
    var after=result.entry("entry:one");
    assertThat(after.path("java")).isEqualTo(base.path("java"));
    assertThat(after.path("persistence")).isEqualTo(base.path("persistence"));
    assertThat(after.path("sourceRefs").get(0)).isEqualTo(base.path("sourceRefs").get(0));
    assertThat(after.at("/frontend/candidateRequestUses/0/request/requestId").asText()).isEqualTo("request:one");
    assertThat(after.at("/frontend/units/0/text").asText()).isEqualTo("const quantity = 1;");
    assertThat(after.at("/coverage/frontendStatus").asText()).isEqualTo("MATCHING_LIMITATIONS");
    assertThat(corpus.entry("entry:one")).isEqualTo(base);
    assertThat(result.provenance().path("savedFrontendProjection").path("entryReceipts")).hasSize(1);
    var foreign=rows("entry:other");
    assertThatThrownBy(()->project(corpus,foreign)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void sourceDriftOrConflictingUnitIdentityCannotBeSilentlyOverwritten() throws Exception {
    ObjectNode base=N.objectNode().put("entryId","entry:one");base.putObject("frontend");base.putArray("sourceRefs");
    base.putObject("coverage");base.putArray("limitations");
    var corpus=new OntologyEvidenceCorpus("source:one",Map.of("entry:one",base),N.objectNode());
    ArrayNode rows=rows("entry:one");ObjectNode second=(ObjectNode)rows.get(1).deepCopy();
    second.withObject("/payload").put("requestId","request:two");second.withObject("/payload/request").put("requestId","request:two");
    ((ObjectNode)second.at("/payload/units/0")).put("text","changed");rows.add(second);
    assertThatThrownBy(()->project(corpus,rows)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void canonicalOwnerProjectionKeepsCompleteLegacyValuesAndDefensiveBoundaries() throws Exception {
    ObjectNode base=N.objectNode().put("entryId","entry:one").put("schemaVersion","entry-evidence-v2");
    base.putObject("frontend").putArray("requestUses");
    base.putObject("java").put("method","unchanged");base.putObject("persistence").put("sql","unchanged");
    base.putObject("coverage").put("frontendStatus","NO_MATCHED_REQUEST").put("unknown",7);
    base.putArray("sourceRefs").addObject().put("kind","JAVA_METHOD").put("reference","java:one");
    base.putArray("limitations").addObject().put("code","OTHER_SOURCE");
    base.putObject("unknown").putArray("ordered").add(2).addNull().add(2);
    ObjectNode provenance=N.objectNode();provenance.putObject("entryDirectory").putArray("entries");
    // The legacy authenticated adapter parsed the original canonical bytes before projection.
    var parsedBase=JSON.parseCanonical(JSON.encodeCanonical(base));
    var tree=new OntologyEvidenceCorpus("source:one",Map.of("entry:one",parsedBase),provenance);
    var bytes=OntologyEvidenceCorpus.takeCanonicalOwnership("source:one",
        Map.of("entry:one",JSON.encodeCanonical(base)),provenance.deepCopy());
    // Synthetic post-authentication mechanism test; no Reader authority is inferred here.
    ArrayNode rows=(ArrayNode)JSON.parseCanonical(JSON.encodeCanonical(rows("entry:one")));
    var expected=project(tree,rows);var actual=projectVerified(bytes,rows);
    assertThat(actual.entryBytes()).isNotNull();
    assertThat(actual.entries()).isEqualTo(expected.entries());
    assertThat(actual.provenance()).isEqualTo(expected.provenance());
    assertThat(JSON.encodeCanonical(actual.entry("entry:one")))
        .isEqualTo(JSON.encodeCanonical(expected.entry("entry:one")));
    assertThat(actual.entry("entry:one").path("sourceRefs").get(0)).isEqualTo(base.path("sourceRefs").get(0));
    assertThat(actual.entry("entry:one").path("limitations")).isEqualTo(base.path("limitations"));
    var singleton=new OntologyTaskManifest.SingletonTask("singleton:test","entry:one",Set.of());
    var projector=new OntologyReadingProjector();
    var legacyPacket=projector.project(expected,singleton);
    var actualPacket=projector.project(actual,singleton);
    assertThat(actualPacket.input()).isEqualTo(legacyPacket.input());
    assertThat(actualPacket.sourceMap()).as("legacy source map including order-sensitive privateHash")
        .isEqualTo(legacyPacket.sourceMap());
    ((ObjectNode)actual.entry("entry:one")).put("callerMutation",true);
    ((ObjectNode)actual.entries().get("entry:one")).put("callerMutation",true);
    rows.removeAll();provenance.put("callerMutation",true);
    assertThat(actual.entries()).isEqualTo(expected.entries());
    assertThat(actual.provenance()).isEqualTo(expected.provenance());
    assertThat(bytes.entry("entry:one")).isEqualTo(base);
  }
  @Test void pureProjectionPreservesSuppliedNumericNodeTypes() throws Exception {
    ObjectNode base=N.objectNode().put("entryId","entry:one");
    base.putObject("frontend").putArray("requestUses");base.putObject("coverage");
    base.putObject("java");base.putObject("persistence");
    base.putArray("sourceRefs");base.putArray("limitations");
    var canonical=JSON.encodeCanonical(base);
    var tree=new OntologyEvidenceCorpus("source:one",Map.of("entry:one",JSON.parseCanonical(canonical)));
    var bytes=OntologyEvidenceCorpus.takeCanonicalOwnership("source:one",Map.of("entry:one",canonical),N.objectNode());
    ArrayNode rows=rows("entry:one");
    ((ObjectNode)rows.get(1).at("/payload/request")).put("longValue",1L)
        .set("bigIntegerValue",N.numberNode(java.math.BigInteger.ONE));
    var expected=project(tree,rows);var actual=project(bytes,rows);
    assertThat(actual.entry("entry:one")).isEqualTo(expected.entry("entry:one"));
    assertThat(actual.entry("entry:one").at("/frontend/candidateRequestUses/0/request/longValue").isLong()).isTrue();
    assertThat(actual.entry("entry:one").at("/frontend/candidateRequestUses/0/request/bigIntegerValue").isBigInteger()).isTrue();
  }
  private static OntologyEvidenceCorpus project(OntologyEvidenceCorpus corpus,ArrayNode rows)throws Exception {
    var binding=N.objectNode().put("rowsSha256",OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(rows).copyToByteArray()));
    var method=OntologyMaterialAdapter.class.getDeclaredMethod("projectSavedFrontend",OntologyEvidenceCorpus.class,ArrayNode.class,ObjectNode.class);
    method.setAccessible(true);return (OntologyEvidenceCorpus)method.invoke(null,corpus,rows,binding);
  }
  private static OntologyEvidenceCorpus projectVerified(OntologyEvidenceCorpus corpus,ArrayNode rows)throws Exception {
    var binding=N.objectNode().put("rowsSha256",OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(rows).copyToByteArray()));
    var method=OntologyMaterialAdapter.class.getDeclaredMethod("projectVerifiedFrontend",OntologyEvidenceCorpus.class,ArrayNode.class,ObjectNode.class);
    method.setAccessible(true);return (OntologyEvidenceCorpus)method.invoke(null,corpus,rows,binding);
  }
  private static ArrayNode rows(String entry) {
    ArrayNode rows=N.arrayNode();rows.addObject().put("recordType","HEADER").putObject("header").put("frontendStatus","ENABLED");
    ObjectNode p=rows.addObject().put("recordType","REQUEST_COVERAGE").putObject("payload");
    p.put("requestId","request:one").put("resolution","UNRESOLVED_REQUEST").put("reason","base URL is configured at runtime");
    p.putObject("request").put("requestId","request:one");p.putArray("entryIds").add(entry);p.putArray("includedEntryIds");p.putArray("pageContexts");
    var u=p.putArray("units").addObject().put("sourceUnitId","unit:one").put("path","src/Page.vue").put("sourceSha256","a".repeat(64)).put("sourceUnitKind","FUNCTION").put("text","const quantity = 1;");
    u.putObject("sourceUnitRange").put("startOffsetUtf16",0).put("lengthUtf16",19).put("startLine",1).put("endLine",1);
    return rows;
  }
}
