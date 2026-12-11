package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

/** The exact shared policy travels through real CLI freeze, execution, publication and new JVM. */
public class OntologySharedBodyConfiguredRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String SHARED_EXECUTION =
      "ontology-execution-scoped-use-readings-with-shared-source-bodies";
  private static final String SEPARATED_EXECUTION =
      "ontology-execution-scoped-use-readings-with-separated-model-evidence";
  private static final String SHARED_NAVIGATION_RULE = "ontology-model-reading-with-shared-navigation";
  private static final String SHARED_PRIOR_READING_RULE =
      "ontology-model-reading-with-shared-prior-references";
  private static final String INPUT_MARKER = "结构化输入：\n";
  private static final String SCHEMA_MARKER = "\n\n只返回与提供 JSON Schema";
  @TempDir Path temporaryDirectory;

  @Test
  void sharedSemanticConfigurationAcceptsOnlyTheClosedExplicitFrontendDeclaration() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("explicit-frontend-config");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) ontology.path("evidenceInput").path("independentlySelectedBasis"));
    String sourceKey = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis);
    Path directory = Files.createDirectories(root.resolve("frontend-declaration")).toRealPath();
    byte[] document = "{\"dependencies\":[],\"schemaVersion\":\"ontology-frontend-dependencies-v1\"}"
        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    Files.write(directory.resolve("frontend-dependencies.json"), document);
    String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(document));
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Method load = configuration.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);

    // No declaration preserves the original normalized input exactly.
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Object noDeclaration = load.invoke(null, fixture.configFile());
    assertThat(value(noDeclaration, "document")).isEqualTo(config);
    assertThat(((ObjectNode) value(noDeclaration, "ontology")).has("frontendDependencyManifest")).isFalse();

    ObjectNode declared = ontology.putObject("frontendDependencyManifest")
        .put("directory", directory.toString()).put("sha256", digest).put("sourceKey", sourceKey);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Object accepted = load.invoke(null, fixture.configFile());
    assertThat(((ObjectNode) value(accepted, "ontology")).path("frontendDependencyManifest"))
        .isEqualTo(declared);
    ((ObjectNode) value(accepted, "ontology")).remove("frontendDependencyManifest");
    assertThat(config.path("ontology").path("frontendDependencyManifest")).isEqualTo(declared);

    declared.put("verified", true);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void nativeMaterialNormalizationPreservesExplicitDeclarationWithoutChangingAbsentShape() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("native-normalization-declaration");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode sourceConfig = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> scopedType = Class.forName(runtime.getName() + "$ScopedPreparation");
    Method load = configurationType.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);
    Object template = load.invoke(null, fixture.configFile());
    ObjectNode oldOntology = (ObjectNode) sourceConfig.path("ontology");
    ObjectNode inputWire = (ObjectNode) oldOntology.path("evidenceInput");
    Method stepReference = runtime.getDeclaredMethod("stepReference", ObjectNode.class);
    stepReference.setAccessible(true);
    var evidence = (AnalysisStepPublicationReference) stepReference.invoke(null, inputWire.path("step05Reference"));
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) inputWire.path("independentlySelectedBasis"));
    var controls = JSON.treeToValue(inputWire.path("expectedControls"), ArtifactControls.class);
    var input = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput(
        evidence, evidence.address().runId(), basis, controls, inputWire.path("entrySchema").asText());
    var profile = JSON.treeToValue(oldOntology.path("profile"),
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile.class);
    // Synthetic reference identities exercise only this private normalization operation, not Store authority.
    var run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    var navRef = new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(run, AnalysisStepKey.PROGRAM_GRAPHS),
        evidence.analysisStepArtifactRoot(), evidence.analysisStepReceiptId(), evidence.analysisStepReceiptSha256());
    var persistence = new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(run, AnalysisStepKey.PROVEN_CODE_FACTS),
        evidence.analysisStepArtifactRoot(), evidence.analysisStepReceiptId(), evidence.analysisStepReceiptSha256());
    var scopedConstructor = scopedType.getDeclaredConstructors()[0];
    scopedConstructor.setAccessible(true);
    Object scoped = scopedConstructor.newInstance(basis, null, input,
        new org.sourceanalysis.app.analysis.graph.ProgramGraphsReference(navRef), persistence,
        profile, oldOntology.path("manifestFingerprint").asText(), java.util.List.of());
    var constructor = configurationType.getDeclaredConstructors()[0];
    constructor.setAccessible(true);
    Method normalize = runtime.getDeclaredMethod("normalizeNativeMaterialConfiguration", configurationType, scopedType);
    normalize.setAccessible(true);
    ObjectNode nativeDoc = sourceConfig.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = nativeDoc.putObject("ontology")
        .put("materialRunId", evidence.address().runId().value());
    nativeOntology.set("profile", oldOntology.path("profile").deepCopy());
    Object without = nativeConfiguration(constructor, template, nativeDoc, nativeOntology);
    ObjectNode normalizedWithout = (ObjectNode) value(normalize.invoke(null, without, scoped), "document");
    assertThat(normalizedWithout.path("ontology").has("frontendDependencyManifest")).isFalse();

    ObjectNode declaration = nativeOntology.putObject("frontendDependencyManifest")
        .put("directory", root.toString()).put("sha256", "e".repeat(64))
        .put("sourceKey", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis));
    Path sharedPolicy = root.resolve("native-normalization-shared-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), sharedPolicy);
    ((ObjectNode) nativeDoc.path("policies")).put("output", sharedPolicy.toRealPath().toString());
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(nativeDoc).copyToByteArray());
    Object with = load.invoke(null, fixture.configFile());
    ObjectNode normalizedWith = (ObjectNode) value(normalize.invoke(null, with, scoped), "document");
    assertThat(normalizedWith.path("ontology").path("frontendDependencyManifest")).isEqualTo(declaration);
    assertThat(normalizedWith.path("schemaVersion").asText()).isEqualTo(OntologyUsePublicationContract.USER_CONFIGURATION);
    ((ObjectNode) normalizedWith.path("ontology")).remove("frontendDependencyManifest");
    normalizedWith.put("schemaVersion", normalizedWithout.path("schemaVersion").asText());
    ((ObjectNode) normalizedWith.path("policies")).set("output", normalizedWithout.path("policies").path("output"));
    assertThat(normalizedWith).isEqualTo(normalizedWithout);

  }

  @Test
  void nativeExplicitDeclarationLoadsOnlyWithTheExistingSharedPolicy() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("native-explicit-shared-load");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode original = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    ObjectNode originalOntology = (ObjectNode) original.path("ontology");
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) originalOntology.path("evidenceInput").path("independentlySelectedBasis"));
    String sourceKey = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis);
    ObjectNode nativeConfig = original.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = nativeConfig.putObject("ontology")
        .put("materialRunId", originalOntology.path("evidenceInput").path("expectedRunId").asText());
    nativeOntology.set("profile", originalOntology.path("profile").deepCopy());
    Path sharedPolicy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), sharedPolicy);
    ((ObjectNode) nativeConfig.path("policies")).put("output", sharedPolicy.toRealPath().toString());
    Path directory = Files.createDirectories(root.resolve("declared-frontend")).toRealPath();
    byte[] document = "{\"dependencies\":[],\"schemaVersion\":\"ontology-frontend-dependencies-v1\"}"
        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    Files.write(directory.resolve("frontend-dependencies.json"), document);
    String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(document));
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Method load = configuration.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(nativeConfig).copyToByteArray());
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);

    ObjectNode declaration = nativeOntology.putObject("frontendDependencyManifest")
        .put("directory", directory.toString()).put("sha256", digest).put("sourceKey", sourceKey);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(nativeConfig).copyToByteArray());
    Object accepted = load.invoke(null, fixture.configFile());
    assertThat(((ObjectNode) value(accepted, "ontology")).path("frontendDependencyManifest")).isEqualTo(declaration);

    ObjectNode oldPolicy = nativeConfig.deepCopy();
    ((ObjectNode) oldPolicy.path("policies")).set("output", original.path("policies").path("output"));
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(oldPolicy).copyToByteArray());
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    declaration.put("verified", true);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(nativeConfig).copyToByteArray());
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static Object nativeConfiguration(java.lang.reflect.Constructor<?> constructor, Object template,
      ObjectNode document, ObjectNode ontology) throws Throwable {
    return constructor.newInstance(document.deepCopy(), value(template, "source"), ontology.deepCopy(),
        value(template, "providerNode"), value(template, "runStore"), value(template, "preparedSourceArchive"),
        value(template, "journalDirectory"), value(template, "evidencePolicy"), value(template, "technicalPolicy"),
        value(template, "sourcePolicy"), value(template, "outputPolicy"), value(template, "maxConcurrentJobs"),
        value(template, "provider"));
  }

  @Test
  void modelReadingOptionIsClosedAndLimitedToSharedSemanticRoutes() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("reading-rule-configuration");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode legacy = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    ObjectNode shared = legacy.deepCopy().put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) shared.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) shared.path("ontology");
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Method load = configuration.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    writeConfiguration(fixture.configFile(), shared);
    Object absent = load.invoke(null, fixture.configFile());
    assertThat(((ObjectNode) value(absent, "ontology")).has("modelEvidenceProjection")).isFalse();
    ontology.put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    writeConfiguration(fixture.configFile(), shared);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    Path materialsPolicy = root.resolve("shared-materials-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), materialsPolicy);
    ((ObjectNode) shared.path("policies")).put("output", materialsPolicy.toRealPath().toString());
    ontology.remove("modelEvidenceProjection");
    writeConfiguration(fixture.configFile(), shared);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    ontology.put("modelEvidenceProjection", "ontology-model-evidence-projection-v1");
    writeConfiguration(fixture.configFile(), shared);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    ontology.put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    writeConfiguration(fixture.configFile(), shared);
    Object accepted = load.invoke(null, fixture.configFile());
    assertThat(((ObjectNode) value(accepted, "ontology")).path("modelEvidenceProjection").asText())
        .isEqualTo(SHARED_NAVIGATION_RULE);
    for (String invalidRule : new String[] {"unknown-rule", "ontology-model-evidence-projection-v1"}) {
      ontology.put("modelEvidenceProjection", invalidRule);
      writeConfiguration(fixture.configFile(), shared);
      assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    }
    ontology.putNull("modelEvidenceProjection");
    writeConfiguration(fixture.configFile(), shared);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) legacy.path("ontology")).put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    writeConfiguration(fixture.configFile(), legacy);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);

    ObjectNode nativeConfig = legacy.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = nativeConfig.putObject("ontology")
        .put("materialRunId", legacy.at("/ontology/evidenceInput/expectedRunId").asText())
        .put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    nativeOntology.set("profile", legacy.path("ontology").path("profile").deepCopy());
    ((ObjectNode) nativeConfig.path("policies")).put("output", materialsPolicy.toRealPath().toString());
    writeConfiguration(fixture.configFile(), nativeConfig);
    assertThatThrownBy(() -> load.invoke(null, fixture.configFile())).hasCauseInstanceOf(IllegalArgumentException.class);
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) legacy.at("/ontology/evidenceInput/independentlySelectedBasis"));
    nativeOntology.putObject("frontendDependencyManifest").put("directory", root.toRealPath().toString())
        .put("sha256", "a".repeat(64)).put("sourceKey",
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis));
    writeConfiguration(fixture.configFile(), nativeConfig);
    Object nativeAccepted = load.invoke(null, fixture.configFile());
    assertThat(((ObjectNode) value(nativeAccepted, "ontology")).path("modelEvidenceProjection").asText())
        .isEqualTo(SHARED_NAVIGATION_RULE);
    Method publication = configuration.getDeclaredMethod("publicationSchema", String.class);
    publication.setAccessible(true);
    assertThat(publication.invoke(nativeAccepted, "ontology-use-task-manifest-v2"))
        .isEqualTo(OntologyUsePublicationContract.SHARED_MATERIALS_MANIFEST_SCHEMA);
    assertThat(publication.invoke(nativeAccepted, "ontology-use-round-result-v2"))
        .isEqualTo(OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v2"));
    assertThat(publication.invoke(nativeAccepted, "ontology-use-coverage-v2"))
        .isEqualTo(OntologyUsePublicationContract.semanticSchema("ontology-use-coverage-v2"));

    // Old native configuration without shared declaration retains its original publication contract.
    ObjectNode oldNative = nativeConfig.deepCopy();
    ((ObjectNode) oldNative.path("ontology")).remove(java.util.List.of("frontendDependencyManifest", "modelEvidenceProjection"));
    ((ObjectNode) oldNative.path("policies")).set("output", legacy.path("policies").path("output"));
    writeConfiguration(fixture.configFile(), oldNative);
    Object oldNativeAccepted = load.invoke(null, fixture.configFile());
    assertThat(publication.invoke(oldNativeAccepted, "ontology-use-task-manifest-v2"))
        .isEqualTo("ontology-use-task-manifest-v2");
  }

  private static void writeConfiguration(Path file, ObjectNode config) throws Exception {
    Files.write(file, new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
  }

  @Test
  void nativeNormalizationRetainsTheExplicitSharedReadingRule() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("native-reading-normalization");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode original = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    ObjectNode oldOntology = (ObjectNode) original.path("ontology");
    ObjectNode inputWire = (ObjectNode) oldOntology.path("evidenceInput");
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) inputWire.path("independentlySelectedBasis"));
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Class<?> scopedType = Class.forName(runtime.getName() + "$ScopedPreparation");
    Method stepReference = runtime.getDeclaredMethod("stepReference", ObjectNode.class); stepReference.setAccessible(true);
    var evidence = (AnalysisStepPublicationReference) stepReference.invoke(null, inputWire.path("step05Reference"));
    var controls = JSON.treeToValue(inputWire.path("expectedControls"), ArtifactControls.class);
    var input = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput(
        evidence, evidence.address().runId(), basis, controls, inputWire.path("entrySchema").asText());
    var profile = JSON.treeToValue(oldOntology.path("profile"),
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile.class);
    var run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    var navigation = new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(run, AnalysisStepKey.PROGRAM_GRAPHS),
        evidence.analysisStepArtifactRoot(), evidence.analysisStepReceiptId(), evidence.analysisStepReceiptSha256());
    var persistence = new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(run, AnalysisStepKey.PROVEN_CODE_FACTS),
        evidence.analysisStepArtifactRoot(), evidence.analysisStepReceiptId(), evidence.analysisStepReceiptSha256());
    var constructor = scopedType.getDeclaredConstructors()[0]; constructor.setAccessible(true);
    Object scoped = constructor.newInstance(basis, null, input,
        new org.sourceanalysis.app.analysis.graph.ProgramGraphsReference(navigation), persistence,
        profile, oldOntology.path("manifestFingerprint").asText(), java.util.List.of());

    ObjectNode nativeDoc = original.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = nativeDoc.putObject("ontology").put("materialRunId", evidence.address().runId().value())
        .put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    nativeOntology.set("profile", oldOntology.path("profile").deepCopy());
    ObjectNode declaration = nativeOntology.putObject("frontendDependencyManifest").put("directory", root.toRealPath().toString())
        .put("sha256", "a".repeat(64))
        .put("sourceKey", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis));
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), policy);
    ((ObjectNode) nativeDoc.path("policies")).put("output", policy.toRealPath().toString());
    writeConfiguration(fixture.configFile(), nativeDoc);
    Method load = configuration.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    Object configured = load.invoke(null, fixture.configFile());
    Method normalize = runtime.getDeclaredMethod("normalizeNativeMaterialConfiguration", configuration, scopedType);
    normalize.setAccessible(true);
    ObjectNode normalized = (ObjectNode) value(normalize.invoke(null, configured, scoped), "document");
    assertThat(normalized.path("schemaVersion").asText()).isEqualTo(OntologyUsePublicationContract.USER_CONFIGURATION);
    assertThat(normalized.at("/ontology/frontendDependencyManifest")).isEqualTo(declaration);
    assertThat(normalized.at("/ontology/modelEvidenceProjection").asText()).isEqualTo(SHARED_NAVIGATION_RULE);
  }

  @Test
  void separatedReadingRuleFreezesAndReopensWithoutChangingTheOldSharedContract() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("separated-reading-frozen");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    ontology.putArray("selectedSingleTaskRefs");ontology.putArray("selectedPairTaskRefs");
    writeConfiguration(fixture.configFile(), config);
    Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString());
    Object oldStart = cli(fixture.configFile(), environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(oldStart);
    ObjectNode oldFrozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SHARED_EXECUTION);
    assertThat(oldFrozen.at("/modelEvidenceProjection/ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    assertThat(oldFrozen.at("/useExecution/resourceDigests").has("compactReadingCommonSha256")).isFalse();
    Path oldConfigFile = root.resolve("old-shared-configuration.json");
    writeConfiguration(oldConfigFile, config);

    ontology.put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    Path materialsPolicy = root.resolve("shared-materials-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), materialsPolicy);
    ((ObjectNode) config.path("policies")).put("output", materialsPolicy.toRealPath().toString());
    writeConfiguration(fixture.configFile(), config);
    Object started = cli(fixture.configFile(), environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(started);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode frozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SEPARATED_EXECUTION);
    assertThat(frozen.at("/normalizedConfig/ontology/modelEvidenceProjection").asText()).isEqualTo(SHARED_NAVIGATION_RULE);
    assertThat(frozen.at("/firstLayerRules/validationPolicy").asText())
        .isEqualTo(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION);
    assertThat(frozen.at("/modelEvidenceProjection/ruleVersion").asText()).isEqualTo(SHARED_NAVIGATION_RULE);
    assertThat(frozen.at("/useExecution/useManifest/schemaVersion").asText()).isEqualTo("ontology-use-shared-materials-manifest-reference");
    assertThat(oldFrozen.at("/useExecution/useManifest/schemaVersion").asText()).isEqualTo("ontology-use-shared-manifest-reference");
    byte[] prompt = Files.readAllBytes(Path.of("src/main/resources/prompts/evidence-ontology/compact-reading/common.zh.txt"));
    String promptSha = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(prompt));
    assertThat(frozen.at("/useExecution/resourceDigests/compactReadingCommonSha256").asText()).isEqualTo(promptSha);

    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Class<?> storesType = Class.forName(runtime.getName() + "$OpenedStores");
    Method load = configuration.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    Object configured = load.invoke(null, fixture.configFile());
    Method referenceFor = runtime.getDeclaredMethod("referenceFor", ObjectNode.class); referenceFor.setAccessible(true);
    ArtifactReference ref = (ArtifactReference) referenceFor.invoke(null, frozen);
    ArtifactReference oldRef = (ArtifactReference) referenceFor.invoke(null, oldFrozen);
    Method open = storesType.getDeclaredMethod("open", configuration); open.setAccessible(true);
    Method reopen = storesType.getDeclaredMethod("reopenFrozen", configuration, ArtifactReference.class); reopen.setAccessible(true);
    Object oldConfigured = load.invoke(null, oldConfigFile);
    try (AutoCloseable stores = (AutoCloseable) open.invoke(null, configured);
        AutoCloseable oldStores = (AutoCloseable) open.invoke(null, oldConfigured)) {
      Object checked = reopen.invoke(stores, configured, ref);
      assertThat((ObjectNode) value(checked, "document")).isEqualTo(frozen);
      Object manifest = value(checked, "verifiedManifest");
      Object oldChecked = reopen.invoke(oldStores, oldConfigured, oldRef);
      Object oldManifest = value(oldChecked, "verifiedManifest");
      Method validateReference = runtime.getDeclaredMethod("validateSharedUseManifestReference", ObjectNode.class,
          org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.class);
      validateReference.setAccessible(true);
      ObjectNode wrongNewReference = ((ObjectNode) frozen.at("/useExecution/useManifest")).deepCopy()
          .put("schemaVersion", "ontology-use-shared-manifest-reference");
      assertThatThrownBy(() -> validateReference.invoke(null, wrongNewReference, manifest))
          .hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode wrongOldReference = ((ObjectNode) oldFrozen.at("/useExecution/useManifest")).deepCopy()
          .put("schemaVersion", "ontology-use-shared-materials-manifest-reference");
      assertThatThrownBy(() -> validateReference.invoke(null, wrongOldReference, oldManifest))
          .hasCauseInstanceOf(IllegalArgumentException.class);
      Method validate = runtime.getDeclaredMethod("validateFrozenSourceBoundFirstLayerValidation", ObjectNode.class,
          org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.class);
      validate.setAccessible(true);
      ObjectNode oldRule = frozen.deepCopy();
      ((ObjectNode) oldRule.path("modelEvidenceProjection")).put("ruleVersion", "ontology-model-evidence-projection-v1");
      assertThatThrownBy(() -> validate.invoke(null, oldRule, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode oldSchema = frozen.deepCopy().put("schemaVersion", SHARED_EXECUTION);
      assertThatThrownBy(() -> validate.invoke(null, oldSchema, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode absentChoice = frozen.deepCopy();
      ((ObjectNode) absentChoice.at("/normalizedConfig/ontology")).remove("modelEvidenceProjection");
      assertThatThrownBy(() -> validate.invoke(null, absentChoice, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode missingDigest = frozen.deepCopy();
      ((ObjectNode) missingDigest.at("/useExecution/resourceDigests")).remove("compactReadingCommonSha256");
      assertThatThrownBy(() -> validate.invoke(null, missingDigest, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode changedDigest = frozen.deepCopy();
      ((ObjectNode) changedDigest.at("/useExecution/resourceDigests")).put("compactReadingCommonSha256", "0".repeat(64));
      assertThatThrownBy(() -> validate.invoke(null, changedDigest, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode extraDigest = frozen.deepCopy();
      ((ObjectNode) extraDigest.at("/useExecution/resourceDigests")).put("unknown", "0".repeat(64));
      assertThatThrownBy(() -> validate.invoke(null, extraDigest, manifest)).hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode oldWithNewRule = oldFrozen.deepCopy();
      ((ObjectNode) oldWithNewRule.path("modelEvidenceProjection")).put("ruleVersion", SHARED_NAVIGATION_RULE);
      assertThatThrownBy(() -> validate.invoke(null, oldWithNewRule, oldManifest)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void explicitFrontendDeclarationSurvivesActualSharedFreezeAndFrozenReopen() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("shared-declaration-frozen");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) ontology.path("evidenceInput").path("independentlySelectedBasis"));
    String sourceKey = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis);
    Path directory = Files.createDirectories(root.resolve("declared-frontend")).toRealPath();
    byte[] document = "{\"dependencies\":[],\"schemaVersion\":\"ontology-frontend-dependencies-v1\"}"
        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    Files.write(directory.resolve("frontend-dependencies.json"), document);
    String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(document));
    ObjectNode declaration = ontology.putObject("frontendDependencyManifest")
        .put("directory", directory.toString()).put("sha256", digest).put("sourceKey", sourceKey);
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());

    Object started = cli(fixture.configFile(), Map.of("P11_CODEX_HOME", home.toString()),
        "start", "--target", "ontology-single", "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(started);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode frozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SHARED_EXECUTION);
    assertThat(frozen.at("/normalizedConfig/ontology/frontendDependencyManifest")).isEqualTo(declaration);
    assertThat(frozen.at("/useExecution/frontendLocators/state").asText()).isEqualTo("PRESENT");
    assertThat(frozen.at("/useExecution/frontendLocators/directory").asText()).isEqualTo(directory.toString());
    assertThat(frozen.at("/useExecution/frontendLocators/fileSha256").asText()).isEqualTo(digest);
    assertThat(frozen.at("/useExecution/frontendTool/state").asText()).isEqualTo("NOT_REQUIRED");

    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Class<?> storesType = Class.forName(runtime.getName() + "$OpenedStores");
    Method load = configuration.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    Object configured = load.invoke(null, fixture.configFile());
    Method referenceFor = runtime.getDeclaredMethod("referenceFor", ObjectNode.class); referenceFor.setAccessible(true);
    ArtifactReference reference = (ArtifactReference) referenceFor.invoke(null, frozen);
    Method open = storesType.getDeclaredMethod("open", configuration); open.setAccessible(true);
    Method reopen = storesType.getDeclaredMethod("reopenFrozen", configuration, ArtifactReference.class);
    reopen.setAccessible(true);
    try (AutoCloseable stores = (AutoCloseable) open.invoke(null, configured)) {
      Object checked = reopen.invoke(stores, configured, reference);
      assertThat(((ObjectNode) value(checked, "document"))).isEqualTo(frozen);
      Object manifest = value(checked, "verifiedManifest");
      Method validate = runtime.getDeclaredMethod("validateFrozenSourceBoundFirstLayerValidation", ObjectNode.class,
          org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.class);
      validate.setAccessible(true);
      ObjectNode wrongHash = frozen.deepCopy();
      ((ObjectNode) wrongHash.at("/normalizedConfig/ontology/frontendDependencyManifest")).put("sha256", "0".repeat(64));
      assertThatThrownBy(() -> validate.invoke(null, wrongHash, manifest))
          .hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode wrongSource = frozen.deepCopy();
      ((ObjectNode) wrongSource.at("/normalizedConfig/ontology/frontendDependencyManifest")).put("sourceKey", "source-basis:wrong");
      assertThatThrownBy(() -> validate.invoke(null, wrongSource, manifest))
          .hasCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode wrongState = frozen.deepCopy();
      ((ObjectNode) wrongState.path("useExecution")).putObject("frontendLocators").put("state", "NOT_REQUIRED");
      assertThatThrownBy(() -> validate.invoke(null, wrongState, manifest))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void explicitFrontendLocatorReopensFromDeclarationAndRejectsSourceOrFileDrift() throws Throwable {
    Path directory = Files.createDirectories(temporaryDirectory.resolve("bounded-frontend-locator")).toRealPath();
    Path file = directory.resolve("frontend-dependencies.json");
    byte[] document = "{\"dependencies\":[],\"schemaVersion\":\"ontology-frontend-dependencies-v1\"}"
        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    Files.write(file, document);
    String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(document));
    String key = "source-basis:" + "a".repeat(64);
    var corpus = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus(key, Map.of());
    ObjectNode declaration = JSON.createObjectNode().put("directory", directory.toString())
        .put("sha256", digest).put("sourceKey", key);
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Method prepare = runtime.getDeclaredMethod("frontendPreparation",
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.class,
        ObjectNode.class, ObjectNode.class);
    prepare.setAccessible(true);
    Object fresh = prepare.invoke(null, corpus, null, declaration);
    ObjectNode locator = (ObjectNode) value(fresh, "locatorIdentity");
    assertThat(locator.path("state").asText()).isEqualTo("PRESENT");
    assertThat(locator.path("fileSha256").asText()).isEqualTo(digest);
    ObjectNode saved = JSON.createObjectNode();
    saved.set("frontendLocators", locator.deepCopy());
    saved.set("frontendTool", ((ObjectNode) value(fresh, "toolIdentity")).deepCopy());
    Object reopened = prepare.invoke(null, corpus, saved, declaration);
    assertThat((ObjectNode) value(reopened, "locatorIdentity")).isEqualTo(locator);

    ObjectNode wrongSource = declaration.deepCopy().put("sourceKey", "source-basis:" + "b".repeat(64));
    assertThatThrownBy(() -> prepare.invoke(null, corpus, saved, wrongSource))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongSaved = saved.deepCopy();
    ((ObjectNode) wrongSaved.path("frontendLocators")).put("canonicalSha256", "0".repeat(64));
    assertThatThrownBy(() -> prepare.invoke(null, corpus, wrongSaved, declaration))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode absentSaved = saved.deepCopy();
    absentSaved.putObject("frontendLocators").put("state", "NOT_REQUIRED");
    assertThatThrownBy(() -> prepare.invoke(null, corpus, absentSaved, declaration))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    Files.writeString(file, new String(document, java.nio.charset.StandardCharsets.UTF_8) + " ");
    assertThatThrownBy(() -> prepare.invoke(null, corpus, saved, declaration))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void reusesCheckedSharedFrozenOnlyWithinTheOwningOpenedStores() throws Throwable {
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    Class<?> storesType = Class.forName(runtime.getName() + "$OpenedStores");
    Method reopen;
    try { reopen = storesType.getDeclaredMethod("reopenFrozen", configuration, ArtifactReference.class); }
    catch (NoSuchMethodException missing) {
      throw new AssertionError("OpenedStores must retain the same-operation checked shared frozen binding", missing);
    }
    reopen.setAccessible(true);
    Path root = temporaryDirectory.toRealPath().resolve("operation-owned-shared");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ((ObjectNode) config.path("ontology")).putArray("selectedSingleTaskRefs");
    ((ObjectNode) config.path("ontology")).putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Object started = cli(fixture.configFile(), Map.of("P11_CODEX_HOME", home.toString()),
        "start", "--target", "ontology-single", "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(started);
    ObjectNode frozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SHARED_EXECUTION);
    Method referenceFor = runtime.getDeclaredMethod("referenceFor", ObjectNode.class);
    referenceFor.setAccessible(true);
    ArtifactReference reference = (ArtifactReference) referenceFor.invoke(null, frozen);
    Method load = configuration.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);
    Object configured = load.invoke(null, fixture.configFile());
    Method open = storesType.getDeclaredMethod("open", configuration);
    open.setAccessible(true);
    try (AutoCloseable first = (AutoCloseable) open.invoke(null, configured)) {
      Object checked = reopen.invoke(first, configured, reference);
      ObjectNode exposed = (ObjectNode) value(checked, "document");
      exposed.put("sourceBasis", "caller-mutation");
      Path shared = root.resolve("journal/ontology-configurations").resolve(
          frozen.at("/useExecution/useManifest/storageSha256").asText() + ".use-task-manifest.json");
      Files.writeString(shared, "{}");
      Object reused = reopen.invoke(first, configured, reference);
      assertThat(((ObjectNode) value(reused, "document")).path("sourceBasis").isObject()).isTrue();
      assertThat(value(reused, "verifiedManifest")).isSameAs(value(checked, "verifiedManifest"));
    }
    try (AutoCloseable fresh = (AutoCloseable) open.invoke(null, configured)) {
      assertThatThrownBy(() -> reopen.invoke(fresh, configured, reference))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void sharedPolicyPublishesFromAddressedGraphAndFreshJvmReopensIt() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("shared-configured");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ((ObjectNode) config.path("ontology")).putArray("selectedSingleTaskRefs");
    ((ObjectNode) config.path("ontology")).putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString());
    Object started = cli(fixture.configFile(), environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(started);
    String runId = value(started, "output").toString().lines()
        .filter(line -> line.startsWith("runId=")).findFirst().orElseThrow().substring(6);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode frozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SHARED_EXECUTION);
    JsonNode ref = frozen.at("/useExecution/useManifest");
    assertThat(ref.path("schemaVersion").asText()).isEqualTo("ontology-use-shared-manifest-reference");
    assertThat(ref.has("tasks")).isFalse();
    assertThat(new CanonicalJsonCodec().encodeCanonical(frozen).size()).isLessThan(100_000);
    Path shared = root.resolve("journal/ontology-configurations")
        .resolve(ref.path("storageSha256").asText() + ".use-task-manifest.json");
    assertThat(Files.isRegularFile(shared)).isTrue();
    Object executed = cli(fixture.configFile(), environment, "execute-step", "--target", "ontology-single",
        "--run", runId, "--format", "json");
    assertSuccess(executed);
    assertThat(JSON.readTree(value(executed, "output").toString()).path("lifecycleState").asText())
        .isEqualTo("FINISHED");
    Object reopened = invokeHelper("invokeFreshReaderProbe", new Class<?>[] {Path.class, String.class, String[].class},
        fixture.configFile(), runId, new String[0]);
    assertSuccess(reopened);
    assertThat(value(reopened, "output")).isEqualTo("fresh-reader=OK\n");
    config.put("schemaVersion", "repository-run-config-v5");
    Files.write(fixture.configFile(), new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Object wrongFamily = cli(fixture.configFile(), environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--max-starts", "10");
    assertThat(value(wrongFamily, "exitCode")).isEqualTo(2);
  }

  @Test
  void sharedMaterialsCompactReadingReachesScriptedTransportAndFreshReader() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("shared-materials-compact-transport");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-materials-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    ontology.put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
    writeConfiguration(fixture.configFile(), config);
    Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString(), "P11_CAPTURE_FAKE_STDERR", "1");
    Object started = cli(fixture.configFile(), environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry",
        EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0), "--max-starts", "10");
    assertSuccess(started);
    String runId = value(started, "output").toString().lines()
        .filter(line -> line.startsWith("runId=")).findFirst().orElseThrow().substring(6);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode frozen = (ObjectNode) invokeHelper("findSchema", new Class<?>[] {Path.class, String.class},
        root.resolve("journal"), SEPARATED_EXECUTION);
    JsonNode reference = frozen.at("/useExecution/useManifest");
    assertThat(reference.path("schemaVersion").asText()).isEqualTo("ontology-use-shared-materials-manifest-reference");
    Path storedManifest = root.resolve("journal/ontology-configurations")
        .resolve(reference.path("storageSha256").asText() + ".use-task-manifest.json");
    assertThat(JSON.readTree(Files.readAllBytes(storedManifest)).path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-manifest-with-shared-materials");

    Object executed = cli(fixture.configFile(), environment, "execute-step", "--target", "ontology-single",
        "--run", runId, "--format", "json");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    String prompt = Files.readString(capture.resolve("exec-1.prompt"));
    String inputMarker = "结构化输入：\n", schemaMarker = "\n\n只返回与提供 JSON Schema";
    int first = prompt.indexOf(inputMarker), last = prompt.lastIndexOf(schemaMarker);
    assertThat(first).isGreaterThanOrEqualTo(0);
    assertThat(last).isGreaterThan(first + inputMarker.length());
    JsonNode input = JSON.readTree(prompt.substring(first + inputMarker.length(), last));
    JsonNode schema = JSON.readTree(Files.readAllBytes(capture.resolve("exec-1.schema")));
    String taskRef = schema.at("/properties/taskRef/const").asText();
    assertThat(taskRef).isNotBlank().isEqualTo(input.at("/task/taskRef").asText());
    assertThat(schema.at("/properties/kind/const").asText()).isEqualTo("LOCAL");
    assertThat(input.path("schemaVersion").asText()).isEqualTo(SHARED_NAVIGATION_RULE);
    assertThat(input.at("/readingColumnShapes/sourceFacts").isArray()).isTrue();
    assertThat(input.at("/readingColumnShapes/sourceMembers").isArray()).isTrue();
    assertThat(input.path("sourceUnits").isArray()).isTrue();
    assertThat(input.path("sourceUnits").isEmpty()).isFalse();
    assertThat(input.path("sourceUnits").path(0).isArray()).isTrue();
    assertSuccess(executed);
    assertThat(JSON.readTree(value(executed, "output").toString()).path("lifecycleState").asText()).isEqualTo("FINISHED");
    Path responseFile = capture.resolve("exec-1.response");
    Path fakeError = capture.resolve("exec-1.stderr");
    assertThat(Files.isRegularFile(responseFile)).as("scripted response missing; CLI output: %s; CLI errors: %s; fake stderr: %s",
        value(executed, "output"), value(executed, "errors"), Files.exists(fakeError) ? Files.readString(fakeError) : "<not captured>").isTrue();
    JsonNode response = JSON.readTree(Files.readAllBytes(responseFile));
    assertThat(response.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(response.at("/ontology/entities").isEmpty()).isFalse();
    JsonNode evidence = response.at("/ontology/entities/0/evidence/0");
    assertThat(evidence.path("sourceRef").asText()).isNotBlank();
    String quote = evidence.path("quote").asText();
    assertThat(quote).isNotBlank();
    boolean quoteInModelBody = false;
    for (JsonNode body : input.path("bodyStore"))
      if (body.path("text").isTextual() && body.path("text").textValue().contains(quote)) quoteInModelBody = true;
    assertThat(quoteInModelBody).isTrue();
    Object reader = invokeHelper("invokeFreshReaderProbe", new Class<?>[] {Path.class, String.class, String[].class},
        fixture.configFile(), runId, new String[0]);
    assertSuccess(reader);
    assertThat(value(reader, "output")).isEqualTo("fresh-reader=OK\n");
    Object wrongBasis = invokeHelper("invokeFreshReaderProbe", new Class<?>[] {Path.class, String.class, String[].class},
        fixture.configFile(), runId, new String[] {"wrong-source-basis"});
    assertSuccess(wrongBasis);
    assertThat(value(wrongBasis, "output")).isEqualTo("wrong-source-basis=REJECTED\n");
    Object taskResult = cli(fixture.configFile(), environment, "artifact", "--run", runId,
        "--key", "ONTOLOGY_TASK_RESULT", "--task-ref", taskRef, "--max-bytes", "16000000");
    assertSuccess(taskResult);
    JsonNode exported = JSON.readTree(value(taskResult, "output").toString());
    assertThat(exported.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(exported.path("kind").asText()).isEqualTo("LOCAL");
    assertThat(exported.path("status").asText()).isEqualTo("SUCCEEDED");
    assertThat(exported.at("/outcome/structureValid").asBoolean()).isTrue();
    assertThat(exported.at("/outcome/contractComplete").asBoolean()).isTrue();
    Object html = cli(fixture.configFile(), environment, "artifact", "--run", runId,
        "--key", "ONTOLOGY_VIEW_HTML", "--max-bytes", "16000000");
    assertSuccess(html);
    assertThat(value(html, "output").toString()).startsWith("<!doctype html>");
  }

  @Test
  void sharedMaterialsCompactReferenceAndBindingPublishAndFreshCliReads() throws Throwable {
    sharedMaterialsCompactReferenceAndBindingPublishAndFreshCliReads(SHARED_NAVIGATION_RULE);
  }

  @Test
  void sharedPriorReferencesRoundTripThroughReferenceAndBindingPublication() throws Throwable {
    sharedMaterialsCompactReferenceAndBindingPublishAndFreshCliReads(SHARED_PRIOR_READING_RULE);
  }

  private void sharedMaterialsCompactReferenceAndBindingPublishAndFreshCliReads(String readingRule)
      throws Throwable {
    String retained = System.getProperty("sourceanalysis.memory.fixtureOutput");
    Path root;
    if (retained == null) {
      root = temporaryDirectory.toRealPath().resolve("shared-materials-reference-binding-" + readingRule);
    } else {
      if (retained.isBlank()) throw new IllegalArgumentException("fixture output must be a nonblank new path");
      root = Path.of(retained).toAbsolutePath().normalize();
      Files.createDirectory(root); // Fail if an earlier test's preserved output already exists.
    }
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    if (SHARED_PRIOR_READING_RULE.equals(readingRule)) installSharedPriorFakeAdapter(fixture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-materials-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    ontology.put("modelEvidenceProjection", readingRule);
    writeConfiguration(fixture.configFile(), config);
    Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString(), "P11_CAPTURE_FAKE_STDERR", "1",
        "P11_CONFIGURED_FAKE_LOCAL_TWO_ENTITY_FIXTURE", "1",
        "P11_CONFIGURED_FAKE_SINGLE_BINDING_QUANTITY_FIXTURE", "1");
    var entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    Stage local = compactStage(fixture.configFile(), environment, capture, "ontology-single", null, entries, java.util.List.of());
    Stage reference = compactStage(fixture.configFile(), environment, capture, "ontology-catalog", "reference", entries,
        java.util.List.of(local.runId()));
    Stage computation = compactStage(fixture.configFile(), environment, capture, "ontology-catalog", "computation", entries,
        java.util.List.of());
    Stage business = compactStage(fixture.configFile(), environment, capture, "ontology-catalog", "business-binding", entries,
        java.util.List.of(local.runId(), reference.runId(), computation.runId()));

    var referenceCaptures = compactCaptures(capture, reference, "REFERENCE");
    var businessCaptures = compactCaptures(capture, business, "BUSINESS_BINDING");
    String referenceSchemaId = expectedOrdinaryReferenceSchemaId(fixture.configFile(), reference.runId());
    assertThat(referenceCaptures).as("REFERENCE must reach the scripted executable").isNotEmpty();
    assertThat(businessCaptures).as("BUSINESS_BINDING must reach the scripted executable").isNotEmpty();
    java.util.Map<String, CapturedCompact> nonemptyReferences = new java.util.LinkedHashMap<>();
    for (CapturedCompact observed : referenceCaptures) {
      assertCompactCapture(observed, "REFERENCE", referenceSchemaId, readingRule);
      for (String field : java.util.List.of("comparisons", "linkResults")) {
        for (JsonNode comparison : observed.response().path(field)) {
          for (JsonNode binding : comparison.path("bindings")) {
            if (binding.path("relation").isObject() && !binding.path("relation").isEmpty())
              nonemptyReferences.put(observed.taskRef(), observed);
          }
        }
      }
    }
    assertThat(nonemptyReferences).as("a real REFERENCE response must contain a relation binding").isNotEmpty();
    CapturedCompact chosenReference = null, chosenBusiness = null;
    String chosenBinding = null;
    for (CapturedCompact observed : businessCaptures) {
      assertCompactCapture(observed, "BUSINESS_BINDING", "urn:sourceanalysis:ontology-business-binding-response-v2", readingRule);
      var available = observed.input().path("availableBindings").fields();
      while (available.hasNext()) {
        var binding = available.next();
        JsonNode relationRef = binding.getValue().path("relationRef");
        String referenceTask = relationRef.path("taskRef").asText();
        CapturedCompact candidate = nonemptyReferences.get(referenceTask);
        String relationPath = relationRef.path("path").asText();
        if (nonemptyReferences.containsKey(referenceTask)
            && relationPath.startsWith("/") && candidate.response().at(relationPath).isObject()
            && !candidate.response().at(relationPath).isEmpty()
            && observed.response().path("bindingResults").path(binding.getKey()).isObject()
            && observed.response().path("bindingResults").path(binding.getKey()).path("bindingRef").equals(relationRef)
            && hasPositiveQuantity(observed.response().path("bindingResults").path(binding.getKey()), binding.getValue())) {
          chosenReference = candidate;
          chosenBusiness = observed;
          chosenBinding = binding.getKey();
          break;
        }
      }
      if (chosenBusiness != null) break;
    }
    assertThat(chosenBusiness).as("B must consume a verified nonempty R binding and return a positive quantity").isNotNull();
    assertThat(chosenBusiness.input().path("availableBindings").path(chosenBinding).path("relationRef").path("taskRef").asText())
        .isEqualTo(chosenReference.taskRef());
    assertThat(hasPositiveQuantity(chosenBusiness.response().path("bindingResults").path(chosenBinding),
        chosenBusiness.input().path("availableBindings").path(chosenBinding))).isTrue();
    assertPublishedCompactTask(fixture.configFile(), environment, reference.runId(), chosenReference, readingRule);
    assertPublishedCompactTask(fixture.configFile(), environment, business.runId(), chosenBusiness, readingRule);
  }

  @Test
  void sharedPriorReadingRuleFreezesWithoutDispatchingAProvider() throws Throwable {
    Path root = temporaryDirectory.toRealPath().resolve("shared-prior-reading-freeze");
    var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("capture"));
    invokeHelper("installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
    Path home = Files.createDirectories(root.resolve("fake-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    Path policy = root.resolve("shared-prior-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json"), policy);
    ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
    ObjectNode ontology = (ObjectNode) config.path("ontology");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    ontology.put("modelEvidenceProjection", SHARED_PRIOR_READING_RULE);
    writeConfiguration(fixture.configFile(), config);
    Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString());
    var entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    var arguments = new java.util.ArrayList<String>(List.of(
        "--target", "ontology-single", "--scope", "frontend-registered", "--max-starts", "64"));
    for (String entry : entries) arguments.addAll(List.of("--include-entry", entry));

    Object started = cli(fixture.configFile(), environment, "start", arguments.toArray(String[]::new));
    assertSuccess(started);
    String runId = value(started, "output").toString().lines()
        .filter(line -> line.startsWith("runId=")).findFirst().orElseThrow().substring(6);
    assertThat(compactCaptureCount(capture)).as("start must not dispatch a provider").isZero();

    Object persisted = invokeHelper("reopenRequest", new Class<?>[] {Path.class, String.class},
        fixture.configFile(), runId);
    Object request = value(persisted, "request");
    Path journal = Path.of(JSON.readTree(Files.readAllBytes(fixture.configFile()))
        .at("/paths/journalDirectory").asText());
    ObjectNode frozen = (ObjectNode) invokeHelper("frozenFor",
        new Class<?>[] {Path.class, request.getClass()}, journal, request);
    assertThat(frozen.path("schemaVersion").asText()).isEqualTo(SEPARATED_EXECUTION);
    assertThat(frozen.at("/modelEvidenceProjection/ruleVersion").asText())
        .isEqualTo(SHARED_PRIOR_READING_RULE);
    assertThat(frozen.at("/selectedScope/taskRefs").isArray()).isTrue();
    assertThat(compactCaptureCount(capture)).as("reading the frozen configuration must stay local").isZero();
  }

  @Test
  void sharedPriorReadingRuleRequiresTheSemanticUnchangedScopedBinding() throws Exception {
    Class<?> selectionOwner = Class.forName("org.sourceanalysis.app.artifact.OntologyScopedSelectionFreezeTest");
    Method selectionFactory = selectionOwner.getDeclaredMethod("actualPageSelection");
    selectionFactory.setAccessible(true);
    var selection = (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection)
        selectionFactory.invoke(null);
    List<String> refs = selection.taskRefs().stream().sorted().toList();
    String protocol = "ontology-use-reference-v3-corroboration-v1";

    assertThatThrownBy(() -> new org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(), protocol,
        SHARED_PRIOR_READING_RULE,
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2,
        false))
        .as("the new reading rule cannot bypass the semantic unchanged-scope guard")
        .isInstanceOf(IllegalArgumentException.class);

    var accepted = new org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(), protocol,
        SHARED_PRIOR_READING_RULE,
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2,
        true);
    assertThat(accepted.modelEvidenceProjection()).isEqualTo(SHARED_PRIOR_READING_RULE);
    assertThat(accepted.semanticPublication()).isTrue();
  }

  @Test
  void sharedPreparationAuditAuthenticatesBothFamiliesWithoutDispatchAndRejectsFileDrift() throws Throwable {
    for (boolean compact : new boolean[] {false, true}) {
      Path root = temporaryDirectory.toRealPath().resolve("shared-audit-" + compact);
      var fixture = OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
      Path capture = Files.createDirectories(root.resolve("capture"));
      invokeHelper("installActualTransport",
          new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class}, fixture, capture);
      Path home = Files.createDirectories(root.resolve("fake-home"));
      ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
      config.put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
      Path policy = root.resolve("shared-output-policy.json");
      Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/"
          + (compact ? "ontology-use-shared-materials.json" : "ontology-use-shared-body-materials.json")), policy);
      ((ObjectNode) config.path("policies")).put("output", policy.toRealPath().toString());
      ObjectNode ontology = (ObjectNode) config.path("ontology");
      ontology.putArray("selectedSingleTaskRefs"); ontology.putArray("selectedPairTaskRefs");
      if (compact) ontology.put("modelEvidenceProjection", SHARED_NAVIGATION_RULE);
      writeConfiguration(fixture.configFile(), config);
      Map<String, String> environment = Map.of("P11_CODEX_HOME", home.toString(),
          "P11_CONFIGURED_FAKE_LOCAL_TWO_ENTITY_FIXTURE", "1");
      var entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
      Stage local = compactStage(fixture.configFile(), environment, capture, "ontology-single", null, entries, List.of());
      var arguments = new java.util.ArrayList<String>(List.of("--target", "ontology-catalog",
          "--scope", "frontend-registered", "--prerequisite-run", local.runId(), "--max-starts", "64", "--format", "json"));
      for (String entry : entries) arguments.addAll(List.of("--include-entry", entry));
      Object started = cli(fixture.configFile(), environment, "start", arguments.toArray(String[]::new));
      assertSuccess(started);
      String run = JSON.readTree(value(started, "output").toString()).path("runId").asText();
      // The existing audit requires a genuine saved REFERENCE control; do not weaken that gate.
      Object joint = cli(fixture.configFile(), environment, "execute-step", "--target", "ontology-catalog",
          "--run", run, "--format", "json");
      assertSuccess(joint);
      int invocations = compactCaptureCount(capture);
      ArtifactReference frozenReference;
      try (var handle = RunStoreBootstrap.open(fixture.runStore())) {
        frozenReference = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(handle, AnalysisRunId.parse(run))
            .request().ontologyInputs().modelExecutionConfigurationRef();
      }
      ObjectNode frozen = (ObjectNode) JSON.readTree(Files.readAllBytes(root.resolve("journal/ontology-configurations")
          .resolve(frozenReference.sha256().value() + ".json")));
      assertThat(frozen.path("schemaVersion").asText()).isEqualTo(compact ? SEPARATED_EXECUTION : SHARED_EXECUTION);
      String task = java.util.stream.StreamSupport.stream(frozen.at("/useExecution/expandedTaskRefs").spliterator(), false)
          .map(JsonNode::asText).filter(ref -> ref.startsWith("ontology-use-reference-")).findFirst().orElseThrow();
      Path state = fixture.runStore().resolve("analysis-runs").resolve(run).resolve("run-state.json");
      byte[] stateBefore = Files.readAllBytes(state);
      var budgetBefore = budgetFileHashes(root.resolve("journal/ontology-reading-budgets-v2"));
      Object audit = cli(fixture.configFile(), environment, "inspect", "--run", run,
          "--preparation-audit", "true", "--audit-task-ref", task, "--format", "json");
      JsonNode audited = JSON.readTree(value(audit, "output").toString());
      if (!audited.path("complete").asBoolean()) {
        Path receipt = root.resolve("journal/model-jobs").resolve(run.substring("analysis-run:".length()))
            .resolve("ontology-preparation-audit")
            .resolve(audited.path("auditRef").asText().substring("ontology-preparation-audit:".length()))
            .resolve("failed-result.json");
        assertThat(audited.path("complete").asBoolean())
            .as("owned preparation failure: %s", JSON.readTree(Files.readAllBytes(receipt)).path("privateCause").asText())
            .isTrue();
      }
      assertSuccess(audit);
      assertThat(JSON.readTree(value(audit, "output").toString()).path("complete").asBoolean()).isTrue();
      assertThat(compactCaptureCount(capture)).isEqualTo(invocations);
      assertThat(Files.readAllBytes(state)).isEqualTo(stateBefore);
      assertThat(budgetFileHashes(root.resolve("journal/ontology-reading-budgets-v2"))).isEqualTo(budgetBefore);
      Path shared = root.resolve("journal/ontology-configurations").resolve(
          frozen.at("/useExecution/useManifest/storageSha256").asText() + ".use-task-manifest.json");
      Files.writeString(shared, "{}");
      Object drift = cli(fixture.configFile(), environment, "inspect", "--run", run,
          "--preparation-audit", "true", "--audit-task-ref", task, "--format", "json");
      assertThat(JSON.readTree(value(drift, "output").toString()).path("complete").asBoolean()).isFalse();
      assertThat(compactCaptureCount(capture)).isEqualTo(invocations);
      assertThat(Files.readAllBytes(state)).isEqualTo(stateBefore);
      assertThat(budgetFileHashes(root.resolve("journal/ontology-reading-budgets-v2"))).isEqualTo(budgetBefore);
    }
  }

  private static java.util.Map<String, String> budgetFileHashes(Path root) throws Exception {
    var result = new java.util.TreeMap<String, String>();
    try (var files = Files.walk(root)) {
      for (Path file : files.filter(Files::isRegularFile).toList())
        result.put(root.relativize(file).toString(), java.util.HexFormat.of().formatHex(
            java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))));
    }
    return result;
  }

  private static boolean hasPositiveQuantity(JsonNode binding, JsonNode available) {
    for (JsonNode family : binding.path("quantityFamilies")) {
      for (JsonNode measure : family.path("measures")) {
        String owner = measure.path("ownerSlot").asText();
        if (measure.isObject() && !owner.isBlank() && available.path("owners").has(owner)
            && measure.path("businessMeaning").isTextual()
            && !measure.path("businessMeaning").textValue().isBlank()) return true;
      }
    }
    return false;
  }

  private static Stage compactStage(Path configuration, Map<String, String> environment, Path capture,
      String target, String readingKind, java.util.List<String> entries, java.util.List<String> priors) throws Throwable {
    int before = compactCaptureCount(capture);
    var args = new java.util.ArrayList<String>(java.util.List.of("--target", target, "--scope", "frontend-registered"));
    if (readingKind != null) args.addAll(java.util.List.of("--reading-kind", readingKind));
    for (String entry : entries) args.addAll(java.util.List.of("--include-entry", entry));
    for (String prior : priors) args.addAll(java.util.List.of("--prerequisite-run", prior));
    args.addAll(java.util.List.of("--max-starts", "64"));
    Object started = cli(configuration, environment, "start", args.toArray(String[]::new));
    assertSuccess(started);
    assertThat(compactCaptureCount(capture)).as("start cannot invoke the scripted executable").isEqualTo(before);
    String runId = value(started, "output").toString().lines()
        .filter(line -> line.startsWith("runId=")).findFirst().orElseThrow().substring(6);
    Map<String, String> executionEnvironment = environment;
    if ("reference".equals(readingKind)) {
      String selected = selectedGeneralLinkReference(configuration, runId);
      executionEnvironment = new java.util.HashMap<>(environment);
      executionEnvironment.put("P11_CONFIGURED_FAKE_R2_GENERAL_LINK_BINDING_TASK_REF", selected);
    }
    Object executed = cli(configuration, executionEnvironment, "execute-step", "--target", target, "--run", runId, "--format", "json");
    assertSuccess(executed);
    assertThat(JSON.readTree(value(executed, "output").toString()).path("lifecycleState").asText()).isEqualTo("FINISHED");
    return new Stage(runId, before + 1, compactCaptureCount(capture));
  }

  private static String selectedGeneralLinkReference(Path configuration, String runId) throws Throwable {
    Object persisted = invokeHelper("reopenRequest", new Class<?>[] {Path.class, String.class}, configuration, runId);
    Object request = value(persisted, "request");
    Path journal = Path.of(JSON.readTree(Files.readAllBytes(configuration)).at("/paths/journalDirectory").asText());
    ObjectNode frozen = (ObjectNode) invokeHelper("frozenFor", new Class<?>[] {Path.class, request.getClass()}, journal, request);
    assertThat(frozen.path("schemaVersion").asText()).isEqualTo(SEPARATED_EXECUTION);
    ObjectNode reference = (ObjectNode) frozen.at("/useExecution/useManifest");
    assertThat(reference.path("schemaVersion").asText()).isEqualTo("ontology-use-shared-materials-manifest-reference");
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Method read = runtime.getDeclaredMethod("readSharedUseManifest", Path.class, ObjectNode.class);
    read.setAccessible(true);
    var manifest = (org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest) read.invoke(null, journal, reference);
    assertThat(manifest.storageSchemaVersion()).isEqualTo("ontology-use-task-manifest-with-shared-materials");
    var selected = new java.util.LinkedHashSet<String>();
    frozen.at("/selectedScope/taskRefs").forEach(node -> selected.add(node.asText()));
    return manifest.tasks().stream()
        .filter(task -> selected.contains(task.taskRef()))
        .filter(task -> task.kind() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.REFERENCE)
        .filter(task -> "GENERAL_LINK".equals(task.recipeMetadata().path("kindVariant").asText()))
        .map(org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task::taskRef)
        .findFirst().orElseThrow(() -> new AssertionError("selected scope has no GENERAL_LINK reference task"));
  }

  private static String expectedOrdinaryReferenceSchemaId(Path configuration, String runId) throws Throwable {
    Object persisted = invokeHelper("reopenRequest", new Class<?>[] {Path.class, String.class}, configuration, runId);
    Object request = value(persisted, "request");
    Path journal = Path.of(JSON.readTree(Files.readAllBytes(configuration)).at("/paths/journalDirectory").asText());
    ObjectNode frozen = (ObjectNode) invokeHelper("frozenFor",
        new Class<?>[] {Path.class, request.getClass()}, journal, request);
    String validationPolicy = frozen.at("/firstLayerRules/validationPolicy").asText(null);
    return org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
        .forOrdinaryReading(validationPolicy).referenceProtocol();
  }

  private static int compactCaptureCount(Path capture) throws Exception {
    Path sequence = capture.resolve("sequence");
    return Files.exists(sequence) ? Integer.parseInt(Files.readString(sequence).trim()) : 0;
  }

  private static java.util.List<CapturedCompact> compactCaptures(Path capture, Stage stage, String kind) throws Exception {
    var result = new java.util.ArrayList<CapturedCompact>();
    for (int index = stage.first(); index <= stage.last(); index++) {
      Path schemaFile = capture.resolve("exec-" + index + ".schema");
      if (!Files.isRegularFile(schemaFile)) continue;
      JsonNode schema = JSON.readTree(Files.readAllBytes(schemaFile));
      if (!kind.equals(schema.at("/properties/kind/const").asText())) continue;
      Path responseFile = capture.resolve("exec-" + index + ".response");
      Path errors = capture.resolve("exec-" + index + ".stderr");
      assertThat(Files.isRegularFile(responseFile)).as("missing scripted %s response; fake stderr: %s", kind,
          Files.exists(errors) ? Files.readString(errors) : "<not captured>").isTrue();
      String prompt = Files.readString(capture.resolve("exec-" + index + ".prompt"));
      String inputMarker = "结构化输入：\n", schemaMarker = "\n\n只返回与提供 JSON Schema";
      int first = prompt.indexOf(inputMarker), last = prompt.lastIndexOf(schemaMarker);
      assertThat(first).isGreaterThanOrEqualTo(0);
      assertThat(last).isGreaterThan(first + inputMarker.length());
      JsonNode input = JSON.readTree(prompt.substring(first + inputMarker.length(), last));
      result.add(new CapturedCompact(schema.at("/properties/taskRef/const").asText(), schema, input,
          JSON.readTree(Files.readAllBytes(responseFile))));
    }
    return result;
  }

  private static void assertCompactCapture(
      CapturedCompact capture, String kind, String schemaId, String readingRule) {
    assertThat(capture.taskRef()).isNotBlank().isEqualTo(capture.input().at("/task/taskRef").asText());
    assertThat(capture.schema().path("$id").asText()).isEqualTo(schemaId);
    assertThat(capture.input().path("schemaVersion").asText()).isEqualTo(readingRule);
    assertThat(capture.input().at("/task/kind").asText()).isEqualTo(kind);
    assertThat(capture.input().at("/readingColumnShapes/sourceFacts").isArray()).isTrue();
    assertThat(capture.response().path("taskRef").asText()).isEqualTo(capture.taskRef());
    if (SHARED_PRIOR_READING_RULE.equals(readingRule)) {
      JsonNode representation = capture.input().path("modelInputRepresentation");
      assertThat(representation.path("taskAddresses").isArray()).isTrue();
      assertThat(textValues(representation.path("priorEvidenceColumns")))
          .containsExactly("contextAfter", "contextBefore", "quote", "sourceRef");
      assertThat(representation.path("referencePaths").isArray()).isTrue();
      assertThat(representation.path("evidencePaths").isArray()).isTrue();
    }
  }

  private static void assertPublishedCompactTask(Path configuration, Map<String, String> environment,
      String runId, CapturedCompact capture, String readingRule) throws Throwable {
    Object result = cli(configuration, environment, "artifact", "--run", runId,
        "--key", "ONTOLOGY_TASK_RESULT", "--task-ref", capture.taskRef(), "--max-bytes", "16000000");
    assertSuccess(result);
    JsonNode published = JSON.readTree(value(result, "output").toString());
    assertThat(published.path("taskRef").asText()).isEqualTo(capture.taskRef());
    assertThat(published.path("kind").asText()).isEqualTo(capture.input().at("/task/kind").asText());
    assertThat(published.path("status").asText()).isEqualTo("SUCCEEDED");
    assertThat(published.at("/outcome/structureValid").asBoolean()).isTrue();
    assertThat(published.at("/outcome/contractComplete").asBoolean()).isTrue();
    assertThat(published.at("/outcome/response")).isEqualTo(capture.response());
    assertThat(published.path("outcome").path("preparedSnapshot").isMissingNode()).isTrue();
    JsonNode privateWire = privateOutcome(configuration, runId, capture.taskRef());
    var privateOutcome = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome
        .fromJson((ObjectNode) privateWire);
    assertThat(published.path("outcome"))
        .isEqualTo(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome
            .from(privateOutcome).toJson());
    JsonNode preparedSnapshot = privateOutcome.preparedSnapshot();
    assertThat(preparedSnapshot.path("taskRef").asText()).isEqualTo(capture.taskRef());
    JsonNode request = preparedSnapshot.path("request");
    assertThat(JSON.readTree(java.util.Base64.getDecoder().decode(
        request.path("untrustedInputBase64").asText()))).isEqualTo(capture.input());
    assertThat(JSON.readTree(java.util.Base64.getDecoder().decode(
        request.path("outputSchemaBase64").asText()))).isEqualTo(capture.schema());
    if (SHARED_PRIOR_READING_RULE.equals(readingRule)) {
      JsonNode sourceMap = preparedSnapshot.path("sourceMap");
      JsonNode receipt = sourceMap.path("readingProjectionReceipt");
      assertThat(receipt.path("taskRef").asText()).isEqualTo(capture.taskRef());
      assertThat(receipt.path("ruleVersion").asText()).isEqualTo(SHARED_PRIOR_READING_RULE);
      assertThat(receipt.path("modelEvidenceSha256").asText()).isEqualTo(canonicalSha256(capture.input()));
      assertThat(sourceMap.path("readingProjectionReceiptSha256").asText())
          .isEqualTo(canonicalSha256(receipt));
      JsonNode sourceReceipt = sourceMap.path("projectionReceipt");
      assertThat(sourceReceipt.path("taskRef").asText()).isEqualTo(capture.taskRef());
      assertThat(sourceReceipt.path("originalGapsSha256").asText()).matches("[0-9a-f]{64}");
      assertThat(sourceReceipt.path("projectedGapsSha256").asText())
          .isEqualTo(canonicalSha256(capture.input().path("technicalGaps")));
      assertThat(sourceReceipt.path("ruleVersion").asText())
          .isEqualTo(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1);
      assertThat(sourceReceipt.path("removedEntries").isArray()).isTrue();
      assertThat(sourceMap.path("projectionReceiptSha256").asText())
          .isEqualTo(canonicalSha256(sourceReceipt));
      assertThat(receipt.path("validationBasisSha256").asText()).matches("[0-9a-f]{64}");
      assertThat(receipt.at("/oldReadingReceipt/validationBasisSha256"))
          .isEqualTo(receipt.path("validationBasisSha256"));
      assertThat(receipt.at("/oldReadingReceipt/ruleVersion").asText())
          .isEqualTo(SHARED_NAVIGATION_RULE);
    }
    JsonNode validation = published.at("/outcome/validation");
    assertThat(validation.path("isolatedRecords")).isEmpty();
    assertThat(validation.path("admission").path("state").asText()).isEqualTo("WITHHELD");
    String category = "REFERENCE".equals(capture.input().at("/task/kind").asText())
        ? "relations" : "measures";
    boolean validNonemptyRecord = false;
    for (JsonNode reference : validation.path("validReferenceCatalog")) {
      if (category.equals(reference.path("category").asText())
          && capture.taskRef().equals(reference.path("taskRef").asText())
          && capture.response().at(reference.path("path").asText()).isObject()
          && !capture.response().at(reference.path("path").asText()).isEmpty()) {
        validNonemptyRecord = true;
      }
    }
    assertThat(validNonemptyRecord).as("published %s must remain a valid nonempty record", category).isTrue();
  }

  private static JsonNode privateOutcome(Path configuration, String runId, String taskRef) throws Exception {
    JsonNode config = JSON.readTree(Files.readAllBytes(configuration));
    Path journal = Path.of(config.at("/paths/journalDirectory").asText());
    String key = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest(taskRef.getBytes(StandardCharsets.UTF_8)));
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(
        journal, AnalysisRunId.parse(runId), "ontology-entry-pair");
    return store.readOntologyOutcome(key).orElseThrow();
  }

  private static String canonicalSha256(JsonNode value) throws Exception {
    byte[] canonical = new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray();
    return java.util.HexFormat.of().formatHex(
        java.security.MessageDigest.getInstance("SHA-256").digest(canonical));
  }

  private static List<String> textValues(JsonNode values) {
    if (!values.isArray()) throw new IllegalArgumentException("expected an array of text values");
    var result = new java.util.ArrayList<String>();
    for (JsonNode value : values) {
      if (!value.isTextual()) throw new IllegalArgumentException("expected an array of text values");
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static void installSharedPriorFakeAdapter(
      OntologyConfiguredEntryTest.ConfigFixture fixture) throws Exception {
    String originalFake = "org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex";
    String testAdapter = "'org.sourceanalysis.app.artifact.OntologySharedBodyConfiguredRuntimeTest$SharedPriorFakeAdapter'";
    String script = Files.readString(fixture.providerExecutable());
    assertThat(script).contains(originalFake);
    Files.writeString(fixture.providerExecutable(), script.replace(originalFake, testAdapter));
    if (!fixture.providerExecutable().toFile().setExecutable(true, true)) {
      throw new IllegalStateException("configured test adapter executable could not be enabled");
    }
  }

  /** Adapts only the captured model copy for the existing scripted response generator. */
  public static final class SharedPriorFakeAdapter {
    private SharedPriorFakeAdapter() {}

    public static void main(String[] arguments) throws Exception {
      if (arguments.length != 3) throw new IllegalArgumentException("shared-prior adapter needs three arguments");
      Path promptPath = Path.of(arguments[2]);
      String prompt = Files.readString(promptPath, StandardCharsets.UTF_8);
      int inputStart = prompt.indexOf(INPUT_MARKER);
      int schemaStart = prompt.lastIndexOf(SCHEMA_MARKER);
      if (inputStart < 0 || schemaStart <= inputStart + INPUT_MARKER.length())
        throw new IllegalArgumentException("structured prompt envelope is missing");
      ObjectNode model = (ObjectNode) JSON.readTree(
          prompt.substring(inputStart + INPUT_MARKER.length(), schemaStart));
      decodeSharedPriorModelCopy(model);
      String adaptedPrompt = prompt.substring(0, inputStart + INPUT_MARKER.length())
          + JSON.writeValueAsString(model) + prompt.substring(schemaStart);
      Path fakePrompt = Files.createTempFile(promptPath.getParent(), "shared-prior-fake-", ".prompt");
      try {
        Files.writeString(fakePrompt, adaptedPrompt, StandardCharsets.UTF_8);
        org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex.main(
            new String[] {arguments[0], arguments[1], fakePrompt.toString()});
      } finally {
        Files.deleteIfExists(fakePrompt);
      }
    }

    private static void decodeSharedPriorModelCopy(ObjectNode model) {
      if (!SHARED_PRIOR_READING_RULE.equals(model.path("schemaVersion").asText())
          || !(model.get("modelInputRepresentation") instanceof ObjectNode representation)
          || representation.size() != 4) {
        throw new IllegalArgumentException("shared-prior model representation is missing");
      }
      List<String> addresses = textValues(representation.path("taskAddresses"));
      List<String> columns = textValues(representation.path("priorEvidenceColumns"));
      for (JsonNode path : representation.path("referencePaths")) {
        if (!path.isTextual()) throw new IllegalArgumentException("reference path is not text");
        decodeReferences(model, path.textValue(), addresses);
      }
      for (JsonNode path : representation.path("evidencePaths")) {
        if (!path.isTextual()) throw new IllegalArgumentException("evidence path is not text");
        decodeEvidence(model, path.textValue(), columns);
      }
      model.remove("modelInputRepresentation");
      model.put("schemaVersion", SHARED_NAVIGATION_RULE);
    }

    private static void decodeReferences(ObjectNode model, String path, List<String> addresses) {
      boolean owner = path.equals("taskPrerequisites/*") || path.equals("taskPrerequisites/*/response");
      visit(model, path.split("/"), 0, slot -> {
        boolean taskScope = path.endsWith("unknowns/*/scopeRef") && slot.size() == 2
            && "TASK".equals(slot.path("kind").asText());
        boolean typed = slot.size() == 3 && slot.has("category") && slot.has("path");
        JsonNode ref = slot.get("taskRef");
        if (ref == null || !(owner || taskScope || typed)) return;
        if (ref.isIntegralNumber()) {
          if (!ref.canConvertToInt() || ref.intValue() < 0 || ref.intValue() >= addresses.size())
            throw new IllegalArgumentException("shared-prior address index is invalid");
          slot.put("taskRef", addresses.get(ref.intValue()));
        } else if (ref.isObject() && ref.size() == 1 && ref.has("$literal")) {
          slot.set("taskRef", ref.get("$literal").deepCopy());
        } else if (!ref.isTextual()) {
          throw new IllegalArgumentException("shared-prior task reference has an invalid shape");
        }
      });
    }

    private static void decodeEvidence(ObjectNode model, String path, List<String> columns) {
      visit(model, path.split("/"), 0, slot -> {
        JsonNode evidence = slot.get("evidence");
        if (!(evidence instanceof ObjectNode encoded) || encoded.size() != 1) return;
        if (encoded.has("$literal")) {
          slot.set("evidence", encoded.get("$literal").deepCopy());
          return;
        }
        if (!encoded.has("$columns") || !encoded.path("$columns").isArray()) return;
        var restored = JSON.createArrayNode();
        for (JsonNode row : encoded.path("$columns")) {
          if (!row.isArray() || row.size() != columns.size())
            throw new IllegalArgumentException("shared-prior evidence columns are invalid");
          ObjectNode full = restored.addObject();
          for (int index = 0; index < columns.size(); index++)
            full.set(columns.get(index), row.get(index).deepCopy());
        }
        slot.set("evidence", restored);
      });
    }

    private static void visit(
        JsonNode node, String[] path, int position,
        java.util.function.Consumer<ObjectNode> action) {
      if (position == path.length) {
        if (node instanceof ObjectNode object) action.accept(object);
        return;
      }
      if ("*".equals(path[position])) {
        if (node.isContainerNode()) node.elements().forEachRemaining(
            child -> visit(child, path, position + 1, action));
      } else if (node.isObject() && node.has(path[position])) {
        visit(node.get(path[position]), path, position + 1, action);
      }
    }
  }

  private record Stage(String runId, int first, int last) {}
  private record CapturedCompact(String taskRef, JsonNode schema, JsonNode input, JsonNode response) {}

  private static Object cli(Path config, Map<String, String> environment,
      String operation, String... arguments) throws Throwable {
    return invokeHelper("invokeFreshJvm", new Class<?>[] {Path.class, Map.class, String.class, String[].class},
        config, environment, operation, arguments);
  }

  private static void assertSuccess(Object result) throws Throwable {
    assertThat(value(result, "exitCode")).as(value(result, "errors").toString()).isEqualTo(0);
  }

  private static Object value(Object record, String name) throws Throwable {
    Method method = record.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return method.invoke(record);
  }

  private static Object invokeHelper(String name, Class<?>[] types, Object... arguments) throws Throwable {
    Method method = OntologyUseConfiguredRuntimeTest.class.getDeclaredMethod(name, types);
    method.setAccessible(true);
    try { return method.invoke(null, arguments); }
    catch (InvocationTargetException failure) { throw failure.getCause(); }
  }
}
