package org.sourceanalysis.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;

class SemanticInternalReadingNamesTest {

  @Test
  void privateReadingRolesUseResponsibilitiesWhilePublicCompatibilityRemainsAvailable()
      throws Exception {
    List<String> numberedRoles = new ArrayList<>();
    Map<String, Set<String>> frozenNames = Map.of(
        "analysis.interpretation.ontology.OntologyUseWireContract",
        Set.of("sourceMatchDecisionV2", "installReferenceV2Root", "installBusinessBindingV2Root", "v2Keys"),
        "analysis.interpretation.ontology.OntologyUseResponse",
        Set.of("collectV3Evidence", "registeredV3Unit", "sameV3Physical"));
    for (String owner : List.of(
        "analysis.interpretation.ontology.OntologyUseWireContract",
        "analysis.interpretation.ontology.OntologyUseResponse",
        "analysis.code.JavaCompilationInputReader",
        "analysis.knowledge.OntologyRefinementInput",
        "analysis.knowledge.OntologyRecordCorrectionLoop",
        "analysis.knowledge.OntologyRefinementMaterial",
        "analysis.knowledge.OntologyRecordCorrectionPolicy",
        "analysis.knowledge.OntologyRefinementOverlay",
        "analysis.knowledge.OntologyUseCatalogConsumer",
        "adapter.cli.OntologyConfiguredRuntime",
        "adapter.cli.TechnicalAnalysisConfiguredRuntime",
        "artifact.FileSystemAnalysisRunRegistry")) {
      var pending = new ArrayDeque<Class<?>>();
      pending.add(Class.forName("org.sourceanalysis.app." + owner, false, getClass().getClassLoader()));
      while (!pending.isEmpty()) {
        Class<?> type = pending.removeFirst();
        String currentOwner = type.getName().substring("org.sourceanalysis.app.".length());
        for (var method : type.getDeclaredMethods()) {
          if (Modifier.isPrivate(method.getModifiers()) && !method.isSynthetic()
              && method.getName().matches(".*[vV][0-9]+.*|[rR][0-9]+[A-Za-z_]*")
              && !frozenNames.getOrDefault(currentOwner, Set.of()).contains(method.getName())) {
            numberedRoles.add(type.getName() + "." + method.getName());
          }
        }
        for (var nested : type.getDeclaredClasses()) {
          pending.add(nested);
          if (Modifier.isPrivate(nested.getModifiers())
              && nested.getSimpleName().matches(".*[vV][0-9]+.*")) {
            numberedRoles.add(nested.getName());
          }
          if (Modifier.isPrivate(nested.getModifiers()) && nested.isRecord()) {
            for (var component : nested.getRecordComponents()) {
              if (component.getName().matches("[rR][0-9]+[A-Za-z_]*")) {
                numberedRoles.add(nested.getName() + "." + component.getName());
              }
            }
          }
        }
      }
    }
    assertThat(numberedRoles).isEmpty();
    assertThat(OntologyReviewedComposition.VerifiedScopedRelations.class.getMethod("v5Documents"))
        .isNotNull();
  }
}
