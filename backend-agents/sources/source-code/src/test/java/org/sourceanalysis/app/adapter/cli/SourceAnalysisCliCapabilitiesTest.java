package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SourceAnalysisCliCapabilitiesTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> OPERATIONS = Set.of(
            "prepare-source", "collect-code", "analyze-persistence", "assemble-materials",
            "capture-local-git", "start", "execute-step", "inspect", "artifact", "render",
            "export-materials-state");
    private static final Set<String> TECHNICAL_OPERATIONS = Set.of(
            "collect-code", "analyze-persistence", "assemble-materials");
    private static final Set<String> PREPARATION_ARTIFACTS = Set.of(
            "source-preparation-input", "source-preparation-inventory",
            "source-preparation-issues", "source-preparation-result");

    @Test
    void sourceScopeCandidateReadingAdvertisesTheExactNewProtocolAndLegacyReadBoundary() throws Exception {
        JsonNode result=JSON.readTree(SourceAnalysisCliCapabilities.json());
        for(JsonNode command:result.path("executableCommands")) {
            if ("inspect".equals(command.path("operation").asText())) {
                assertThat(command.path("usage").asText()).contains("--prepare-second-reading-plan", "without dispatch");
            }
            if(!Set.of("start","execute-step").contains(command.path("operation").asText())) continue;
            assertThat(command.path("usage").asText()).contains("ontology-source-scope-independent-reading",
                    "presentationIdentities", "LOCAL", "ontology-precise-second-reading is read-only",
                    "NOT_APPLIED", "source-scope-reading-task-slot", "focusQuestion", "default|fast");
        }
    }

    @Test
    void ordinaryAllRecordCapabilitiesDescribeTheCurrentSourceToResultChain() throws Exception {
        JsonNode result = JSON.readTree(SourceAnalysisCliCapabilities.json());
        Map<String, JsonNode> commands = new java.util.HashMap<>();
        result.path("executableCommands").forEach(command -> commands.put(command.path("operation").asText(), command));
        assertThat(commands.get("collect-code").path("usage").asText()).contains("frontend", "Java");
        assertThat(commands.get("assemble-materials").path("usage").asText())
                .contains("--product entry-evidence", "technical-analysis-config-with-entry-evidence");
        assertThat(commands.get("start").path("usage").asText())
                .contains("ordinaryReviewScope=ALL_MODEL_RECORDS", "ontology-reading-driven-claim-review",
                        "READ_CHECK_ONLY", "use-and-source-context", "serviceTier=default",
                        "omits selectedRecordRefs and existingClaimQuestions", "LEGACY_READING_MODE_READ_ONLY");
        assertThat(commands.get("artifact").path("usage").asText())
                .contains("ordinary model records", "independent opinions", "NOT_APPLIED", "JSON", "Markdown", "HTML");
        assertThat(result.path("nonCallableStages").toString()).contains("collect-frontend", "not implemented");
    }

    @Test
    void historicalOntologyArtifactsRemainQueryableWithoutAdvertisingLegacyDispatch() throws Exception {
        Invocation invocation = invoke("capabilities", "--format", "json");
        assertThat(invocation.exitCode()).isZero();
        assertThat(invocation.stderr()).isEmpty();
        JsonNode result = JSON.readTree(invocation.stdout());
        Map<String, JsonNode> commands = new java.util.HashMap<>();
        result.path("executableCommands").forEach(command -> commands.put(command.path("operation").asText(), command));
        assertThat(commands.get("artifact").toString()).contains("ONTOLOGY_CANDIDATE_VIEW_HTML", "ontology-issue-guided-native-review");
        for (String operation : Set.of("start", "execute-step")) {
            assertThat(commands.get(operation).path("usage").asText())
                    .contains("ontology-reading-driven-claim-review", "READ_CHECK_ONLY",
                            "LEGACY_READING_MODE_READ_ONLY", "inspect", "artifact", "reopen")
                    .doesNotContain("savedReviewRun", "savedReadingsFromRun", "nativeRepairRepresentation",
                            "same-run authenticated continuation", "initial READ/CHECK");
        }
        assertThat(commands.get("execute-step").path("usage").asText())
                .contains("--saved-outcomes-only true", "zero new model starts", "--close-interrupted true");
        assertThat(commands.get("inspect").path("usage").asText())
                .contains("--target ontology-refinement", "--refinement-plan ABSOLUTE_PATH");
    }

    @ParameterizedTest
    @ValueSource(strings = {"--help", "-h"})
    void helpIsStandaloneAndReadable(String option) {
        Invocation invocation = invoke(option);

        assertThat(invocation.exitCode()).isZero();
        assertThat(invocation.stdout()).isNotBlank();
        assertThat(invocation.stderr()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"--version", "-V"})
    void versionIsStandaloneAndDoesNotInventAVersion(String option) {
        Invocation invocation = invoke(option);
        String embeddedVersion = SourceAnalysisCli.class.getPackage()
                .getImplementationVersion();

        assertThat(invocation.exitCode()).isZero();
        assertThat(invocation.stderr()).isEmpty();
        if (embeddedVersion == null || embeddedVersion.isBlank()) {
            assertThat(invocation.stdout()).containsAnyOf("development", "not embedded");
        } else {
            assertThat(invocation.stdout()).contains(embeddedVersion);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"capabilities", "capabilities --format json"})
    void capabilitiesDescribeSyntaxAndRouting(String commandLine) throws Exception {
        Invocation invocation = invoke(commandLine.split(" "));

        assertThat(invocation.exitCode()).isZero();
        assertThat(invocation.stderr()).isEmpty();

        JsonNode document = JSON.readTree(invocation.stdout());
        assertThat(document.isObject()).isTrue();
        assertThat(document.path("schemaVersion").asText()).isEqualTo(
                "source-analysis-capabilities-v1");
        assertThat(document.path("executableCommands").isArray()).isTrue();
        assertThat(document.path("nonCallableStages").isArray()).isTrue();

        Map<String, JsonNode> commands = new java.util.HashMap<>();
        document.path("executableCommands").forEach(command -> {
            assertThat(command.path("operation").asText()).isIn(OPERATIONS);
            assertThat(command.path("usage").asText()).isNotBlank();
            assertThat(command.path("artifactKeys").isArray()).isTrue();
            commands.put(command.path("operation").asText(), command);
        });

        assertThat(commands.keySet()).containsAll(OPERATIONS);
        assertThat(commands.get("analyze-persistence").path("usage").asText())
                .contains("--code-run");
        assertThat(commands.get("assemble-materials").path("usage").asText())
                .contains("--persistence-run", "entry-evidence-v2");

        assertThat(commands.get("collect-code").path("usage").asText())
                .containsIgnoringCase("frontend");
        String startUsage = commands.get("start").path("usage").asText();
        assertThat(startUsage)
                .contains(
                        "ontology-single",
                        "ontology-catalog",
                        "ontology-refinement",
                        "--scope",
                        "frontend-registered",
                        "--include-entry",
                        "--reading-kind",
                        "--max-starts",
                        "--prerequisite-run RUN",
                        "--format json");
        assertThat(startUsage)
                .containsIgnoringCase("scoped single local")
                .containsIgnoringCase("catalog")
                .containsIgnoringCase("reference")
                .containsIgnoringCase("computation")
                .containsIgnoringCase("business_binding")
                .containsIgnoringCase("default")
                .containsIgnoringCase("mixed")
                .doesNotContain("--reading-kind MIXED");
        assertThat(commands.get("execute-step").toString())
                .contains("ontology-single", "ontology-catalog", "ontology-refinement",
                        "flow-interpretation", "repository-knowledge", "--format json");
        assertThat(commands.get("inspect").path("usage").asText())
                .contains("--format json", "--target ontology-refinement", "--refinement-plan ABSOLUTE_PATH");
        assertThat(startUsage).contains("ontology-use-reading-from-saved-materials");
        assertThat(commands.get("inspect").path("usage").asText())
                .contains("saved semantic inputs").doesNotContain("v16/v19/v20/v21");
        assertThat(commands.get("render").toString()).contains("historical");
        assertThat(commands.get("artifact").path("usage").asText())
                .contains("--task-ref", "ONTOLOGY_TASK_RESULT", "ONTOLOGY_CORRECTION_DRAFT");

        Set<String> artifactKeys = new HashSet<>();
        commands.get("artifact").path("artifactKeys")
                .forEach(key -> artifactKeys.add(key.asText()));
        assertThat(artifactKeys)
                .contains(
                        "CODE_READING_MATERIALS_V2",
                        "ONTOLOGY_VIEW_HTML",
                        "ONTOLOGY_BUSINESS_READING",
                        "ONTOLOGY_TASK_RESULT",
                        "ONTOLOGY_CORRECTION_DRAFT",
                        "ENTRY_EVIDENCE_INDEX",
                        "FRONTEND_EVIDENCE_COVERAGE",
                        "ENTRY_EVIDENCE");
        assertThat(artifactKeys).containsAll(PREPARATION_ARTIFACTS);

        assertThat(commands.keySet()).doesNotContain("collect-frontend");
        assertThat(commands.get("collect-code").path("usage").asText())
                .doesNotContain("collect-frontend");
        String catalog = document.path("executableCommands").toString();
        assertThat(catalog).doesNotContain("source-analysis-command-result-v1", "v12");
        assertThat(document.path("nonCallableStages").toString())
                .contains("collect-frontend")
                .doesNotContain("REFERENCE", "BUSINESS_BINDING");
    }

    @Test
    void discoversRefinementSourceMenuAndSavedSemanticPlanInspection() throws Exception {
        JsonNode document = JSON.readTree(invoke("capabilities", "--format", "json").stdout());
        Map<String, JsonNode> commands = new java.util.HashMap<>();
        document.path("executableCommands").forEach(command ->
                commands.put(command.path("operation").asText(), command));

        JsonNode artifact = commands.get("artifact");
        Set<String> artifactKeys = new HashSet<>();
        artifact.path("artifactKeys").forEach(key -> artifactKeys.add(key.asText()));
        assertThat(artifactKeys)
                .contains(
                        "ONTOLOGY_REFINEMENT_SOURCE_MENU",
                        "ONTOLOGY_TASK_RESULT",
                        "ONTOLOGY_CORRECTION_DRAFT");
        assertThat(artifact.path("usage").asText())
                .contains("--task-ref", "ONTOLOGY_REFINEMENT_SOURCE_MENU")
                .contains("ONTOLOGY_TASK_RESULT", "ONTOLOGY_CORRECTION_DRAFT");

        String inspectUsage = commands.get("inspect").path("usage").asText();
        assertThat(inspectUsage)
                .contains("--refinement-plan", "saved semantic inputs");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "--help extra",
            "--version --format json",
            "capabilities --format yaml",
            "capabilities --format json extra",
            "capabilities --reading-kind LOCAL",
            "--format json capabilities"
    })
    void unsupportedFormsFailAsControlledArgumentErrors(String commandLine) {
        Invocation invocation = invoke(commandLine.split(" "));

        assertThat(invocation.exitCode()).isEqualTo(2);
        assertThat(invocation.stdout()).isEmpty();
        assertThat(invocation.stderr())
                .contains("SOURCE_ANALYSIS_FAILED:ARGUMENTS_INVALID")
                .doesNotContain("/", "\\", "Exception", "at ", "java.");
    }

    private static Invocation invoke(String... arguments) {
        StringWriter output = new StringWriter();
        StringWriter errors = new StringWriter();
        int exitCode = SourceAnalysisCli.executeConfigured(
                arguments, new PrintWriter(output), new PrintWriter(errors));
        return new Invocation(exitCode, output.toString(), errors.toString());
    }

    private record Invocation(int exitCode, String stdout, String stderr) {
    }
}
