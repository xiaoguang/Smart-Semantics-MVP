package org.sourceanalysis.app.analysis.material.publish;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class EntryEvidenceSavedPageMembershipTest {
  @Test void authenticatesPageMembersWithoutInventingExactInstanceOwnership() throws Exception {
    var n=JsonNodeFactory.instance;
    var a=n.objectNode().put("pagePath","ui/Any.vue").put("sourceSha256","a".repeat(64)).put("instanceKey","Any#save");
    var b=a.deepCopy().put("instanceKey","Any#select");
    var context=a.deepCopy().put("instanceKey","Any#page");context.putArray("requestIds").add("request:a").add("request:b");
    var requests=Map.of("request:a",a,"request:b",b);var contexts=Map.of("context:one",context);
    var method=EntryEvidenceReader.class.getDeclaredMethod("validateSavedPageRequestMembership",Map.class,Map.class);
    method.setAccessible(true);method.invoke(null,requests,contexts);
    assertThat(context.path("instanceKey").asText()).isEqualTo("Any#page");
    context.withArray("requestIds").add("missing");
    assertThatThrownBy(()->method.invoke(null,requests,contexts)).hasCauseInstanceOf(IllegalArgumentException.class);
    context.withArray("requestIds").remove(2);b.put("pagePath","other.vue");
    assertThatThrownBy(()->method.invoke(null,requests,contexts)).hasCauseInstanceOf(IllegalArgumentException.class);
    b.put("pagePath","ui/Any.vue").put("sourceSha256","b".repeat(64));
    assertThatThrownBy(()->method.invoke(null,requests,contexts)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
}
