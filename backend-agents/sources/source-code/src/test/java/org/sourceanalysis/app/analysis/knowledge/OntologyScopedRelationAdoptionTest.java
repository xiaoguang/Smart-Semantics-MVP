package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;

/** Generic saved-reading adoption; fixtures are not customer business answers. */
class OntologyScopedRelationAdoptionTest {
  @Test void selfTypeBusinessAssociationIsNotConfusedWithASelfDisplayEntry() {
    var f=fixture();var task=(ObjectNode)f.input().at("/tasks/0");
    var response=OntologyReviewedCompositionTest.decoded(task,"response");
    ((ObjectNode)response.at("/byObject/entry/objectLinks/0")).put("otherObjectRef","entry");
    OntologyReviewedCompositionTest.replaceResponse(f,response);
    ((ObjectNode)f.input().at("/selectedClaims/0")).put("responseSha256",f.input().at("/tasks/0/responseSha256").asText());
    assertThat(project(f).at("/scopedRelations/adoptedItems")).hasSize(1);
  }
  @Test void changingNamesIdsAndMemberOrderCannotChangeTypedAssociationMeaning() {
    var f=fixture();
    var objects=(com.fasterxml.jackson.databind.node.ArrayNode)f.view().at("/effectiveCatalog/objects");
    ((ObjectNode)objects.get(0)).put("id","document-a").put("name","same label").put("contentParent","document-b");
    ((ObjectNode)objects.get(1)).put("id","document-b").put("name","same label");
    var hashes=f.input().withObject("/objectPreimages");hashes.removeAll();
    for(var object:objects)hashes.put(object.path("id").asText(),OntologyReviewedCompositionTest.canonicalHash(object));
    var task=(ObjectNode)f.input().at("/tasks/0");var request=OntologyReviewedCompositionTest.decoded(task,"request");
    var members=(com.fasterxml.jackson.databind.node.ArrayNode)request.at("/input/objects");members.removeAll();
    members.addObject().put("objectRef","document-b");members.addObject().put("objectRef","document-a");
    OntologyReviewedCompositionTest.transport(task,"request",request);
    var response=OntologyReviewedCompositionTest.decoded(task,"response");var by=(ObjectNode)response.path("byObject");
    var a=(ObjectNode)by.remove("entry");var b=(ObjectNode)by.remove("session");
    ((ObjectNode)a.at("/objectLinks/0")).put("otherObjectRef","document-b");
    ((ObjectNode)b.at("/objectLinks/0")).put("otherObjectRef","document-a");by.set("document-b",b);by.set("document-a",a);
    var review=OntologyReviewedCompositionTest.decoded((ObjectNode)f.input().path("review"),"original");
    ((ObjectNode)review.at("/accepted/0")).put("objectRef","document-a").put("pointer","/byObject/document-a");
    ((ObjectNode)review.at("/rejected/0")).put("objectRef","document-b").put("pointer","/byObject/document-b/objectLinks/0");
    OntologyReviewedCompositionTest.transport((ObjectNode)f.input().path("review"),"original",review);
    OntologyReviewedCompositionTest.replaceResponse(f,response);
    ((ObjectNode)f.input().at("/selectedClaims/0")).put("pointer","/byObject/document-a/objectLinks/0")
        .put("responseSha256",f.input().at("/tasks/0/responseSha256").asText());
    var result=project(f);
    assertThat(result.at("/scopedRelations/adoptedItems/0/fromRef").asText()).isEqualTo("document-a");
    assertThat(result.at("/scopedRelations/adoptedItems/0/toRef").asText()).isEqualTo("document-b");
    assertThat(result.at("/effectiveCatalog/objects")).hasSize(2);
  }
  @Test void employeeMayParticipateInTwoProjectsWithoutChoosingOneParent() {
    var f = fixture();
    var third = f.view().withObject("/effectiveCatalog").withArray("objects").addObject().put("id", "project-b").put("name", "Project B");
    f.input().withObject("/objectPreimages").put("project-b", OntologyReviewedCompositionTest.canonicalHash(third));
    var task = (ObjectNode) f.input().at("/tasks/0"); var request = OntologyReviewedCompositionTest.decoded(task, "request");
    request.withObject("/input").withArray("objects").addObject().put("objectRef", "project-b");
    OntologyReviewedCompositionTest.transport(task,"request",request);
    var response = OntologyReviewedCompositionTest.decoded(task,"response");
    var link = (ObjectNode) response.at("/byObject/entry/objectLinks/0").deepCopy(); link.put("otherObjectRef","project-b");
    ((com.fasterxml.jackson.databind.node.ArrayNode)response.at("/byObject/entry/objectLinks")).add(link);
    OntologyReviewedCompositionTest.replaceResponse(f,response);
    ((ObjectNode)f.input().at("/selectedClaims/0")).put("responseSha256",f.input().at("/tasks/0/responseSha256").asText());
    f.input().withArray("selectedClaims").addObject().put("taskRef","local-review")
        .put("pointer","/byObject/entry/objectLinks/1").put("responseSha256",f.input().at("/tasks/0/responseSha256").asText());
    var result=project(f);
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(2);
    assertThat(result.path("effectiveCatalog")).isEqualTo(f.view().path("effectiveCatalog"));
    assertThat(result.at("/effectiveCatalog/objects/0/contentParent").asText()).isEqualTo("session");
  }
  @Test void acceptedLegacyAssociationWithoutRelationRefCanBeAdopted() {
    var f = fixture();
    ObjectNode before = f.view().deepCopy();
    ObjectNode after = project(f);
    assertThat(after.path("effectiveCatalog")).isEqualTo(before.path("effectiveCatalog"));
    assertThat(after.path("reviewedComposition")).isEqualTo(before.path("reviewedComposition"));
    JsonNode item = after.at("/scopedRelations/adoptedItems/0");
    assertThat(item.path("kind").asText()).isEqualTo("ASSOCIATION");
    assertThat(item.path("fromRef").asText()).isEqualTo("entry");
    assertThat(item.path("toRef").asText()).isEqualTo("session");
    assertThat(item.path("semanticReview").asText()).isEqualTo("ACCEPTED");
    assertThat(item.path("itemRef").asText()).startsWith("association:");
    assertThat(f.view()).isEqualTo(before);
  }

  @Test void sourceCheckedClaimWithoutAcceptanceRemainsCandidate() {
    var f = fixture();
    ObjectNode review = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().path("review"), "original");
    review.withArray("accepted").removeAll();
    OntologyReviewedCompositionTest.transport((ObjectNode) f.input().path("review"), "original", review);
    ObjectNode after = project(f);
    assertThat(after.at("/scopedRelations/adoptedItems")).isEmpty();
    assertThat(after.at("/scopedRelations/candidateItems/0/semanticReview").asText()).isEqualTo("NOT_REVIEWED");
  }

  @Test void laterLeafIsolationLimitsWholeObjectAcceptanceAndRequiresCanonicalValueDigest() {
    var f = fixture();
    JsonNode leaf = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().path("tasks").get(0), "response")
        .at("/byObject/entry/objectLinks/0");
    ObjectNode q = f.input().withArray("qualifications").addObject()
        .put("taskRef", "local-review").put("pointer", "/byObject/entry/objectLinks/0")
        .put("responseSha256", f.input().at("/tasks/0/responseSha256").asText())
        .put("valueSha256", OntologyReviewedCompositionTest.canonicalHash(leaf))
        .put("reviewer", OntologyReviewedCompositionTest.AUTHOR).put("reasonCode", "REVIEWED_LEAF_REJECTION");
    q.set("originalValue", leaf.deepCopy());
    assertThat(project(f).at("/scopedRelations/adoptedItems")).isEmpty();
    assertThat(project(f).at("/scopedRelations/isolatedItems")).hasSize(1);
    q.put("valueSha256", "0".repeat(64));
    assertThatThrownBy(() -> project(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void repeatedExactSelectionDoesNotDuplicateFactAndUnknownPointerIsRejected() {
    var f = fixture();
    f.input().withArray("selectedClaims").add(f.input().at("/selectedClaims/0").deepCopy());
    assertThat(project(f).at("/scopedRelations/adoptedItems")).hasSize(1);
    ((ObjectNode) f.input().at("/selectedClaims/1")).put("pointer", "/byObject/entry/objectLinks/9");
    assertThatThrownBy(() -> project(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void canonicalValueDigestIsNotBareStringDigest() {
    var f = fixture();
    JsonNode reason = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().at("/tasks/0"), "response")
        .at("/byObject/entry/objectLinks/0/reason");
    ObjectNode q = f.input().withArray("qualifications").addObject().put("taskRef", "local-review")
        .put("pointer", "/byObject/entry/objectLinks/0/reason")
        .put("responseSha256", f.input().at("/tasks/0/responseSha256").asText())
        .put("valueSha256", OntologyReviewedCompositionTest.canonicalHash(reason))
        .put("reviewer", OntologyReviewedCompositionTest.AUTHOR).put("reasonCode", "EXPLANATION_ONLY");
    q.set("originalValue", reason.deepCopy());
    assertThat(project(f).at("/scopedRelations/adoptedItems")).hasSize(1);
    q.put("valueSha256", OntologyReviewedCompositionTest.hash(reason.asText()));
    assertThatThrownBy(() -> project(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void declaredAndConsumedSourceBodiesMustMatchAndWrongReviewerIsRejected() {
    var f = fixture();
    ObjectNode review = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().path("review"), "original");
    review.put("reviewer", "UNEXPECTED_REVIEWER");
    OntologyReviewedCompositionTest.transport((ObjectNode) f.input().path("review"), "original", review);
    assertThatThrownBy(() -> project(f)).isInstanceOf(IllegalArgumentException.class);
    var changed = fixture();
    ObjectNode task = (ObjectNode) changed.input().at("/tasks/0");
    ObjectNode request = OntologyReviewedCompositionTest.decoded(task, "request");
    ((ObjectNode) request.at("/input/evidence/0")).put("text", "another unverified body");
    OntologyReviewedCompositionTest.transport(task, "request", request);
    assertThatThrownBy(() -> project(changed)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void distinctRolesWithSameEndpointsRemainDistinctAndOriginalConstraintIsPreserved() {
    var f = fixture();
    f.view().putObject("declaredCompositionConstraint").put("maximumSimultaneousWholes", 1);
    ObjectNode response = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().at("/tasks/0"), "response");
    ObjectNode second = (ObjectNode) response.at("/byObject/entry/objectLinks/0").deepCopy();
    second.put("reason", "Another explicitly reviewed role with the same endpoints");
    ((com.fasterxml.jackson.databind.node.ArrayNode) response.at("/byObject/entry/objectLinks")).add(second);
    OntologyReviewedCompositionTest.replaceResponse(f, response);
    ((ObjectNode) f.input().at("/selectedClaims/0")).put("responseSha256", f.input().at("/tasks/0/responseSha256").asText());
    ObjectNode selection = (ObjectNode) f.input().at("/selectedClaims/0").deepCopy();
    selection.put("pointer", "/byObject/entry/objectLinks/1"); f.input().withArray("selectedClaims").add(selection);
    ObjectNode after = project(f);
    assertThat(after.at("/scopedRelations/adoptedItems")).hasSize(2);
    assertThat(after.path("declaredCompositionConstraint")).isEqualTo(f.view().path("declaredCompositionConstraint"));
  }

  @Test void multipleAssociationsDoNotRequireOneParentOrReplaceContentOwnership() {
    var f = fixture();
    ObjectNode response = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().at("/tasks/0"), "response");
    ((ObjectNode) response.at("/byObject/session/objectLinks/0")).put("kind", "ASSOCIATED_WITH");
    OntologyReviewedCompositionTest.replaceResponse(f, response);
    ObjectNode review = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().path("review"), "original");
    review.withArray("rejected").removeAll();
    review.withArray("accepted").addObject().put("taskRef", "local-review").put("objectRef", "session")
        .put("pointer", "/byObject/session").put("responseSha256", f.input().at("/tasks/0/responseSha256").asText());
    OntologyReviewedCompositionTest.transport((ObjectNode) f.input().path("review"), "original", review);
    ((ObjectNode) f.input().at("/selectedClaims/0")).put("responseSha256", f.input().at("/tasks/0/responseSha256").asText());
    ObjectNode selection = (ObjectNode) f.input().at("/selectedClaims/0").deepCopy();
    selection.put("pointer", "/byObject/session/objectLinks/0"); f.input().withArray("selectedClaims").add(selection);
    ObjectNode after = project(f);
    assertThat(after.at("/scopedRelations/adoptedItems")).hasSize(2);
    assertThat(after.at("/effectiveCatalog/objects/0/contentParent").asText()).isEqualTo("session");
  }

  static OntologyReviewedCompositionTest.Fixture fixture() {
    var f = OntologyReviewedCompositionTest.fixture();
    ObjectNode response = OntologyReviewedCompositionTest.decoded((ObjectNode) f.input().path("tasks").get(0), "response");
    ((ObjectNode) response.at("/byObject/entry/objectLinks/0")).put("kind", "ASSOCIATED_WITH");
    OntologyReviewedCompositionTest.replaceResponse(f, response);
    f.input().put("schemaVersion", "ontology-scoped-relation-input-v1");
    f.input().putArray("qualifications");
    f.input().putArray("selectedClaims").addObject().put("taskRef", "local-review")
        .put("pointer", "/byObject/entry/objectLinks/0")
        .put("responseSha256", f.input().at("/tasks/0/responseSha256").asText());
    f.view().putObject("reviewedComposition").put("schemaVersion", "ontology-reviewed-composition-view-v1")
        .putArray("facts").addObject().put("slotRef", "preserved-original-fact");
    return f;
  }

  static ObjectNode project(OntologyReviewedCompositionTest.Fixture f) {
    try {
      var method = OntologyReviewedComposition.class.getDeclaredMethod("projectScopedRelations", ObjectNode.class,
          ObjectNode.class, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet.class, String.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, f.view(), f.input(), f.sources(), OntologyReviewedCompositionTest.AUTHOR);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof RuntimeException r) throw r;
      throw new AssertionError(e.getCause());
    } catch (ReflectiveOperationException e) {
      throw new AssertionError("Saved ordinary association adoption is missing", e);
    }
  }
}
