package org.sourceanalysis.app.adapter.cli;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.*;
import java.util.*;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;

class OntologySavedPublicationRecoveryTest {
  @Test void oneArtifactFitsInsideExistingTotalPublicationAllowance() throws Exception {
    var f=OntologyConfiguredRuntime.class.getDeclaredField("STORE_LIMITS");f.setAccessible(true);
    var limits=(ArtifactStoreLimits)f.get(null);
    assertTrue(limits.maxArtifactBytes()>=649926637L);
    assertEquals(1000000000L,limits.maxPublicationBytes());
    assertTrue(limits.maxArtifactBytes()<=limits.maxPublicationBytes());
  }
  @Test void explicitSavedOnlyModeRejectsOtherCommandsAndNonTrueValues() throws Exception {
    var a=Class.forName(OntologyConfiguredRuntime.class.getName()+"$Arguments");
    var parse=a.getDeclaredMethod("parse",String.class,List.class);parse.setAccessible(true);
    var accessor=a.getDeclaredMethod("savedOutcomesOnly");accessor.setAccessible(true);
    var args=List.of("--target","ontology-single","--run","analysis-run:"+"a".repeat(64),"--saved-outcomes-only","true");
    assertEquals(true,accessor.invoke(parse.invoke(null,"execute-step",args)));
    var invalid=new ArrayList<>(args);invalid.set(invalid.size()-1,"false");
    assertThrows(InvocationTargetException.class,()->parse.invoke(null,"execute-step",invalid));
    assertThrows(InvocationTargetException.class,()->parse.invoke(null,"inspect",args));
  }
  @Test void onlyFailedUnpublishedScopedFirstReadingCanRecover() throws Exception {
    var m=OntologyConfiguredRuntime.class.getDeclaredMethod("requireSavedPublicationRecovery",AnalysisRunLifecycleState.class,boolean.class,boolean.class,boolean.class);m.setAccessible(true);
    assertDoesNotThrow(()->m.invoke(null,AnalysisRunLifecycleState.FAILED,false,true,true));
    for(var state:List.of(AnalysisRunLifecycleState.QUEUED,AnalysisRunLifecycleState.RUNNING,AnalysisRunLifecycleState.FINISHED))
      assertThrows(InvocationTargetException.class,()->m.invoke(null,state,false,true,true));
    assertThrows(InvocationTargetException.class,()->m.invoke(null,AnalysisRunLifecycleState.FAILED,true,true,true));
    assertThrows(InvocationTargetException.class,()->m.invoke(null,AnalysisRunLifecycleState.FAILED,false,false,true));
    assertThrows(InvocationTargetException.class,()->m.invoke(null,AnalysisRunLifecycleState.FAILED,false,true,false));
  }
}
