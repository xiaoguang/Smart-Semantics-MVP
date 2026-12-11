package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class OntologyNativeDeltaConfigurationTest {
  private static ObjectNode initialPlan() {
    ObjectNode plan = new OntologyNativeCurrentCampaignTest().plan();
    plan.remove(List.of("currentNativeReviewRun", "currentRecordValidation"));
    plan.put("nativeSourceSelectionMode", "affected-joint-stage");
    return plan;
  }

  @Test void explicitDeltaSelectionIsInitialOnlyAndDoesNotAuthorizeAnotherCampaign() throws Exception {
    ObjectNode plan = initialPlan();
    try { assertThat(OntologyNativeCurrentCampaignTest.parse(plan)).isNotNull(); }
    catch (java.lang.reflect.InvocationTargetException rejected) {
      throw new AssertionError("A bounded authenticated joint delta needs an explicit native preparation route", rejected.getCause());
    }
    plan.put("nativeSourceSelectionMode", "unknown");
    assertThatThrownBy(() -> OntologyNativeCurrentCampaignTest.parse(plan)).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.put("nativeSourceSelectionMode", "affected-joint-stage").put("currentNativeReviewRun", "analysis-run:" + "9".repeat(64));
    assertThatThrownBy(() -> OntologyNativeCurrentCampaignTest.parse(plan)).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("currentNativeReviewRun"); plan.putObject("readingCampaign");
    assertThatThrownBy(() -> OntologyNativeCurrentCampaignTest.parse(plan)).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove(List.of("nativeSourceSelectionMode", "readingCampaign"));
    assertThat(OntologyNativeCurrentCampaignTest.parse(plan)).isNotNull();
  }
}
