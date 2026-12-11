package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** Real canonical installation and reopen; these small bodies test metadata, not business semantics. */
class OntologyScopedRelationArtifactContractTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final List<String> PARTS = List.of("admission", "catalog", "coverage", "log", "source-map");
  private static final List<String> FILES = List.of("ontology-admission.json", "ontology-catalog.json", "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
  private static final List<String> TYPES = List.of("ADMISSION", "CATALOG", "COVERAGE", "REFINEMENT", "SOURCE_MAP");

  @Test void semanticCitationFormatHasAnExactFiveFileProducerAndSeparatePolicy() throws Exception {
    var policies = org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract.policies(JSON);
    Path root = Files.createDirectory(temporary.resolve("semantic-citations"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = new ArrayList<>();
      for (int i = 0; i < PARTS.size(); i++) {
        String schema = org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract.schema(PARTS.get(i));
        String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
        ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
        if (i >= 3) body.put("artifactType", type);
        values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
            : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
      }
      assertThatThrownBy(() -> modules.install(request(policies, values, "v32")))
          .isInstanceOf(ArtifactStoreException.class);
      String producer = org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract.PRODUCER;
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), producer)))
          .isInstanceOf(ArtifactStoreException.class);
      ref = modules.install(request(policies, values, producer)).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      assertThatThrownBy(() -> OntologyP09StorageFixture.moduleStore(handle, policies()).reopen(ref))
          .isInstanceOf(ArtifactStoreException.class);
    }
  }

  @Test void installsFiveCompositionFilesAndReopensAfterClosingWriter() throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies();
    Path root = Files.createDirectory(temporary.resolve("store"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      ref = modules.install(request(policies, payloads(modules), "v28")).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v28");
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      for (int i = 0; i < PARTS.size(); i++)
        assertThat(reopened.payloads().get(i).descriptor().schemaVersion())
            .isEqualTo("ontology-scoped-relation-" + PARTS.get(i) + "-v1");
    }
  }

  @Test void legacyProducerCannotInstallNewShapeAndMissingMemberIsRejected() throws Exception {
    var policies = policies();
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("reject")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = payloads(modules);
      assertThatThrownBy(() -> modules.install(request(policies, values, "v27")))
          .isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), "v28")))
          .isInstanceOf(ArtifactStoreException.class);
    }
  }

  @Test void newProducerInstallsExactV2InventoryAndLegacyProducerCannot()throws Exception{
    CanonicalArtifactPolicyRegistry policies;
    try(var in=getClass().getResourceAsStream("/org/sourceanalysis/app/artifact/policies/output-policy-v28.json")){
      assertThat(in).as("new scoped atomic policy").isNotNull();policies=CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()),JSON);
    }
    ModulePublicationReference ref;Path root=Files.createDirectory(temporary.resolve("atomic"));
    try(var handle=RunStoreBootstrap.openForTest(root)){
      var modules=OntologyP09StorageFixture.moduleStore(handle,policies);var values=new ArrayList<CanonicalModulePayload>();
      for(int i=0;i<PARTS.size();i++){
        String type="REPOSITORY_KNOWLEDGE_ONTOLOGY_"+TYPES.get(i),schema="ontology-scoped-relation-"+PARTS.get(i)+"-v2";
        ObjectNode body=JsonNodeFactory.instance.objectNode().put("schemaVersion",schema);if(i>=3)body.put("artifactType",type);
        values.add(i<3?OntologyPublicationSupport.standalonePayload(modules,FILES.get(i),type,schema,body):OntologyPublicationSupport.jsonlPayload(modules,FILES.get(i),type,schema,List.of(body)));
      }
      assertThatThrownBy(()->modules.install(request(policies,values,"v28"))).isInstanceOf(ArtifactStoreException.class);
      ref=modules.install(request(policies,values,"v29")).reference();
    }
    try(var handle=RunStoreBootstrap.open(root)){assertThat(OntologyP09StorageFixture.moduleStore(handle,policies).reopen(ref).receipt().moduleVersion()).isEqualTo("v29");}
  }

  @Test void liveProducerInstallsAndReopensOnlyTheExactFiveV3Files() throws Exception {
    CanonicalArtifactPolicyRegistry policies;
    try (var in = getClass().getResourceAsStream("/org/sourceanalysis/app/artifact/policies/output-policy-v29.json")) {
      assertThat(in).as("live scoped output policy").isNotNull();
      policies = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
    Path root = Files.createDirectory(temporary.resolve("live"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = new ArrayList<>();
      for (int i = 0; i < PARTS.size(); i++) {
        String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
        String schema = "ontology-scoped-relation-" + PARTS.get(i) + "-v3";
        ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
        if (i >= 3) body.put("artifactType", type);
        values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
            : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
      }
      assertThatThrownBy(() -> modules.install(request(policies, values, "v29")))
          .isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), "v30")))
          .isInstanceOf(ArtifactStoreException.class);
      List<CanonicalModulePayload> extra = new ArrayList<>(values);
      String extraType = "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG";
      String extraSchema = "ontology-scoped-relation-catalog-v3";
      extra.add(OntologyPublicationSupport.standalonePayload(modules, "zz-extra.json", extraType, extraSchema,
          JsonNodeFactory.instance.objectNode().put("schemaVersion", extraSchema).put("unexpected", true)));
      assertThatThrownBy(() -> modules.install(request(policies, extra, "v30")))
          .isInstanceOf(ArtifactStoreException.class);
      ref = modules.install(request(policies, values, "v30")).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v30");
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      for (int i = 0; i < PARTS.size(); i++) {
        assertThat(reopened.payloads().get(i).descriptor().schemaVersion())
            .isEqualTo("ontology-scoped-relation-" + PARTS.get(i) + "-v3");
        assertThat(reopened.payloads().get(i).descriptor().artifactType())
            .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i));
      }
    }
  }

  @Test void v31InstallsAndReopensOnlyTheExactFiveV4Files() throws Exception {
    CanonicalArtifactPolicyRegistry policies;
    try (var in = getClass().getResourceAsStream("/org/sourceanalysis/app/artifact/policies/output-policy-v30.json")) {
      assertThat(in).as("v31 scoped output policy").isNotNull();
      policies = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
    Path root = Files.createDirectory(temporary.resolve("live-v31")); ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies); List<CanonicalModulePayload> values = new ArrayList<>();
      for (int i = 0; i < PARTS.size(); i++) {
        String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
        String schema = "ontology-scoped-relation-" + PARTS.get(i) + "-v4";
        ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
        if (i >= 3) body.put("artifactType", type);
        values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
            : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
      }
      assertThatThrownBy(() -> modules.install(request(policies, values, "v30"))).isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), "v31"))).isInstanceOf(ArtifactStoreException.class);
      ref = modules.install(request(policies, values, "v31")).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v31");
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      for (int i = 0; i < PARTS.size(); i++) assertThat(reopened.payloads().get(i).descriptor().schemaVersion())
          .isEqualTo("ontology-scoped-relation-" + PARTS.get(i) + "-v4");
    }
  }

  @Test void v32InstallsAndReopensOnlyTheExactFiveV5Files() throws Exception {
    CanonicalArtifactPolicyRegistry policies;
    try (var in = getClass().getResourceAsStream("/org/sourceanalysis/app/artifact/policies/output-policy-v31.json")) {
      assertThat(in).as("v32 scoped output policy").isNotNull();
      policies = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
    Path root = Files.createDirectory(temporary.resolve("live-v32"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = new ArrayList<>();
      for (int i = 0; i < PARTS.size(); i++) {
        String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
        String schema = "ontology-scoped-relation-" + PARTS.get(i) + "-v5";
        ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
        if (i >= 3) body.put("artifactType", type);
        values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
            : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
      }
      assertThatThrownBy(() -> modules.install(request(policies, values, "v31")))
          .isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), "v32")))
          .isInstanceOf(ArtifactStoreException.class);
      ref = modules.install(request(policies, values, "v32")).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v32");
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      for (int i = 0; i < PARTS.size(); i++) {
        assertThat(reopened.payloads().get(i).descriptor().schemaVersion())
            .isEqualTo("ontology-scoped-relation-" + PARTS.get(i) + "-v5");
        assertThat(reopened.payloads().get(i).descriptor().artifactType())
            .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i));
      }
    }
  }

  @Test void nativeReadingInventoryRequiresExactProducerAndAllFiveSchemas() throws Exception {
    var policies = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff.publicationPolicies(JSON);
    String producer = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff.PRODUCER;
    var root = Files.createDirectory(temporary.resolve("native-reading"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = new ArrayList<>();
      for (int i = 0; i < PARTS.size(); i++) {
        String schema = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff.publicationSchema(PARTS.get(i));
        String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
        ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
        if (i >= 3) body.put("artifactType", type);
        values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
            : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
      }
      assertThatThrownBy(() -> modules.install(request(policies, values, "v32")))
          .isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), producer)))
          .isInstanceOf(ArtifactStoreException.class);
      ref = modules.install(request(policies, values, producer)).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(producer);
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
    }
  }

  private static CanonicalArtifactPolicyRegistry policies() throws Exception {
    try (var in = OntologyScopedRelationArtifactContractTest.class.getResourceAsStream(
        "/org/sourceanalysis/app/artifact/policies/output-policy-v27.json")) {
      assertThat(in).as("reviewed composition formal registry is registered").isNotNull();
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
  }
  private static List<CanonicalModulePayload> payloads(CanonicalModuleArtifactStore modules) {
    List<CanonicalModulePayload> values = new ArrayList<>();
    for (int i = 0; i < PARTS.size(); i++) {
      String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
      String schema = "ontology-scoped-relation-" + PARTS.get(i) + "-v1";
      ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
      if (i >= 3) body.put("artifactType", type);
      values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
          : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
    }
    return values;
  }
  private static ModuleInstallRequest request(CanonicalArtifactPolicyRegistry policies,
      List<CanonicalModulePayload> values, String version) {
    var run = AnalysisRunId.parse("analysis-run:" + "7".repeat(64));
    return new ModuleInstallRequest(new AnalysisStepModuleAddress(run, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6,
        "ontology-catalog-publisher"), version, List.of(new ArtifactReference(
            ArtifactId.parse("repository-knowledge-ontology-catalog:" + "1".repeat(64)), Sha256Digest.parse("2".repeat(64)))),
        OntologyP09StorageFixture.controls(policies), ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"), values);
  }
}
