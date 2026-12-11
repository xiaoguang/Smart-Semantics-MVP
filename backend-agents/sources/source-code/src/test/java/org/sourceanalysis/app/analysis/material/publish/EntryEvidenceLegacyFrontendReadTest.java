package org.sourceanalysis.app.analysis.material.publish;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/** Historical canonical headers remain immutable; aliases are exact read-only alternatives. */
class EntryEvidenceLegacyFrontendReadTest {
  private int count(String profileName, ObjectNode header) throws Exception {
    Field profile = EntryEvidenceReader.class.getDeclaredField(profileName); profile.setAccessible(true);
    Method method = EntryEvidenceReader.class.getDeclaredMethod("frontendPageContextCount", ObjectNode.class, profile.getType());
    method.setAccessible(true); return (int)method.invoke(null, header, profile.get(null));
  }
  @Test void legacyContextReadsItsOriginalCountNameWithoutRenamingTheHeader() throws Exception {
    ObjectNode header = JsonNodeFactory.instance.objectNode().put("frontendPageContextCount", 14);
    ObjectNode original = header.deepCopy();
    assertThat(count("LEGACY_FRONTEND_CONTEXT", header)).isEqualTo(14);
    assertThat(header).isEqualTo(original);
    assertThat(count("LEGACY_FRONTEND_CONTEXT", JsonNodeFactory.instance.objectNode().put("v2PageContextCount", 14))).isEqualTo(14);
  }
  @Test void ambiguousOrInvalidCountsRemainRejectedAndSemanticHeaderStaysExact() throws Exception {
    var factory = JsonNodeFactory.instance;
    assertThat(count("LEGACY_FRONTEND_CONTEXT", factory.objectNode().put("frontendPageContextCount", 14).put("v2PageContextCount", 14))).isEqualTo(-1);
    assertThat(count("LEGACY_FRONTEND_CONTEXT", factory.objectNode().put("frontendPageContextCount", -1))).isEqualTo(-1);
    assertThat(count("LEGACY_FRONTEND_CONTEXT", factory.objectNode())).isEqualTo(-1);
    assertThat(count("FRONTEND_CONTEXT", factory.objectNode().put("frontendPageContextCount", 14))).isEqualTo(14);
    assertThat(count("FRONTEND_CONTEXT", factory.objectNode().put("v2PageContextCount", 14))).isEqualTo(-1);
  }
}
