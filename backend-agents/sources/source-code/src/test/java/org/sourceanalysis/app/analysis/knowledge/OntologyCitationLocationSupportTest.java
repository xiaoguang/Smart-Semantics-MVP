package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

/** Program source facts and independent business judgments have different owners. */
class OntologyCitationLocationSupportTest {
  private static ObjectNode fixture() {
    var f=OntologyNativeCitationGroundingTest.fixture("header\nTYPE = 'order'\nwrite(header, rows);\nfooter","TYPE = 'order'",2,2);
    ((ObjectNode)f.path("sourceMap")).put("nativeCurrentValidation","citation-location-and-business-support");
    return f;
  }
  private static ObjectNode view(OntologyRefinementInput.PreparedRead p,ObjectNode raw)throws Exception {
    var m=OntologyRefinementMaterial.class.getDeclaredMethod("nativeReviewForAdoption",OntologyRefinementInput.PreparedRead.class,ObjectNode.class);
    m.setAccessible(true);return (ObjectNode)m.invoke(null,p,raw);
  }
  private static ObjectNode response(OntologyRefinementInput.PreparedRead p) {
    var r=OntologyActualUseReadbackTest.accept(p);
    r.putObject("semanticChecks");r.putObject("retainedLimits");
    ((ObjectNode)r.at("/recordReview/knownIssueDispositions")).remove("quote:one");
    return r;
  }
  @Test void programContinuityDoesNotForceModelBusinessAcceptanceOrEraseSupportIssue()throws Exception {
    var f=fixture();var p=OntologyActualUseReadbackTest.prepare(f);var r=response(p);String atom=f.at("/input/atoms/0/atomRef").asText();
    ((ObjectNode)r.path("atomicReviews").path(atom)).put("decision","REJECT");
    ((ObjectNode)r.path("recordReview")).put("decision","REJECT").putArray("remainingIssues").addObject()
        .put("fieldPath","/evidence/0").put("problemCode","BUSINESS_SUPPORT_INSUFFICIENT").put("problem","Classification alone does not prove writing header and rows");
    var parsed=OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(r));assertThat(parsed).isEqualTo(r);
    var effective=view(p,parsed);assertThat(effective.at("/recordReview/knownIssueDispositions/quote:one").asText()).isEqualTo("RESOLVED");
    assertThat(effective.at("/recordReview/decision").asText()).isEqualTo("REJECT");assertThat(effective.path("atomicReviews")).isEqualTo(parsed.path("atomicReviews"));
    assertThat(effective.at("/recordReview/remainingIssues")).isEqualTo(parsed.at("/recordReview/remainingIssues"));
    assertThat(parsed.at("/recordReview/knownIssueDispositions").has("quote:one")).isFalse();
    assertThat(effective.path("programCitationReview").isObject()).isTrue();
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,parsed).toString()).contains("WHOLE_RECORD_NOT_ACCEPTED");
  }
  @Test void existingOldWordsDoNotPreventSelectingStrongerContinuousEvidenceInTheAuthorizedMenu() {
    var f=fixture();var in=(ObjectNode)f.path("input");
    var changes=(ObjectNode)in.at("/actualProposal/questionAnswers/issue:one/items/0/statement/changes");
    changes.putObject("/evidence/0").put("unitRef","unit:one").put("startLine",3).put("endLine",3);
    in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)in.path("actualProposal")));
    assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    changes.putObject("/evidence/0").put("unitRef","unit:foreign").put("startLine",3).put("endLine",3);
    in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)in.path("actualProposal")));
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void legalSemanticAcceptanceCanCloseMechanicalIssueWithoutPretendingItWasInModelRaw()throws Exception {
    var p=OntologyActualUseReadbackTest.prepare(fixture());var raw=response(p);var before=raw.deepCopy();
    var parsed=OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(raw));
    var effective=view(p,parsed);assertThat(raw).isEqualTo(before);assertThat(parsed).isEqualTo(before);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,parsed)).isEmpty();
    assertThat(effective.at("/recordReview/knownIssueDispositions/quote:one").asText()).isEqualTo("RESOLVED");
    assertThat(view(p,effective)).isEqualTo(effective);
    raw.set("programCitationReview",effective.path("programCitationReview"));
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(raw))).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void modelCannotReclassifyProgramLocationFactsAsBusinessProblems() {
    var p=OntologyActualUseReadbackTest.prepare(fixture());var r=response(p);
    ((ObjectNode)r.path("recordReview")).put("decision","REJECT").putArray("remainingIssues").addObject()
        .put("fieldPath","/evidence/0").put("problemCode","QUOTE_CONTINUITY").put("problem","The supplied line is allegedly elsewhere");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(r))).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void missingExactProgramWitnessCannotBeDelegatedToModelSigning() {
    var f=fixture();((ObjectNode)f.path("sourceMap")).remove("currentCitationDiagnostics");
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }
}
