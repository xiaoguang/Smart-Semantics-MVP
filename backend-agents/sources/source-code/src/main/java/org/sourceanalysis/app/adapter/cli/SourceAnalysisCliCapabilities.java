package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.TechnicalArtifactQueryKey;

/** Finite description of configured CLI routes, without inspecting a configuration or a run. */
final class SourceAnalysisCliCapabilities {
  private static final List<String> PREPARATION_KEYS =
      List.of(
          "source-preparation-input",
          "source-preparation-inventory",
          "source-preparation-issues",
          "source-preparation-result");
  private static final String MATERIALS_KEY = TechnicalArtifactQueryKey.TECHNICAL_CODE_READING_MATERIALS.name();
  private static final String HISTORICAL_TECHNICAL_MATERIALS_KEY = TechnicalArtifactQueryKey.CODE_READING_MATERIALS_V2.name();
  private static final String ONTOLOGY_HTML_KEY = BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML.name();

  private static final List<Map<String, Object>> COMMANDS =
      List.of(
          command("prepare-source", "--config ABSOLUTE_CONFIG prepare-source [--format text|json] [--base-preparation RUN (--refresh-file PATH|--refresh-directory PATH)... | --base-preparation RUN (--exclude-file PATH|--exclude-directory PATH)...] (refresh and exclusion cannot be mixed)", PREPARATION_KEYS),
          command("collect-code", "--config CONFIG collect-code [--run RUN] [--format json] (includes optional configured frontend work)", List.of()),
          command("analyze-persistence", "--config CONFIG analyze-persistence --code-run RUN [--run RUN] [--format json]", List.of()),
          command("assemble-materials", "--config CONFIG assemble-materials --persistence-run RUN [--run RUN] [--product entry-evidence|entry-evidence-v2] [--format json]; entry-evidence requires technical-analysis-config-with-entry-evidence", List.of(MATERIALS_KEY, "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE", "ENTRY_EVIDENCE")),
          command("capture-local-git", "--config CONFIG capture-local-git (repository and commit come from configuration)", List.of()),
          command("start", "--config CONFIG start --source-registration ID (legacy); ontology configuration: start --target ontology-single|ontology-catalog|ontology-refinement [--first-round-model-batch RUN] [--refinement-plan ABSOLUTE_PATH]. Legacy catalog and refinement require the first-round batch; refinement also requires the plan; single accepts neither. Saved-material use configuration ontology-use-reading-from-saved-materials supports page-scoped reading. Scoped single LOCAL: --scope frontend-registered [--include-entry ID]... --max-starts N [--reading-kind LOCAL]. Scoped catalog: --scope frontend-registered [--include-entry ID]... --max-starts N [--reading-kind REFERENCE|COMPUTATION|BUSINESS_BINDING] [--prerequisite-run RUN]...; omitted kind defaults to eligible mixed COMPUTATION, REFERENCE and BUSINESS_BINDING tasks. REFERENCE and BUSINESS_BINDING require compatible finished saved prerequisite runs; scoped start accepts [--service-tier fast] (omitted: default); [--format json]", List.of()),
          command("execute-step", "--config CONFIG execute-step --target flow-interpretation [--run RUN] [--material-id ID|--packet-id ID] [--reuse-from-model-batch RUN] [--retry-failed-from-model-batch RUN] [--reuse-only]; or --target repository-knowledge --activity-model-batch RUN [--run RUN] [--catalog-from-model-batch RUN] [--focus-question TEXT] [--reuse-from-model-batch RUN]; ontology configuration: --target ontology-single|ontology-catalog|ontology-refinement --run RUN [--first-round-model-batch RUN] [--refinement-plan ABSOLUTE_PATH]. Legacy catalog and refinement require the first-round batch; refinement also requires the plan; scoped catalog accepts neither. Ontology only: [--format json]", List.of()),
          command("inspect", "--config CONFIG inspect --run RUN (ontology or saved technical configuration: [--format json]); compact ontology summary from saved semantic inputs: --target ontology-refinement --refinement-plan ABSOLUTE_PATH --format json", List.of()),
          command("artifact", "--config CONFIG artifact --run RUN --key KEY --max-bytes BYTES; ONTOLOGY_TASK_RESULT, ONTOLOGY_CORRECTION_DRAFT and ONTOLOGY_REFINEMENT_SOURCE_MENU require --task-ref REF; SOURCE_MENU and CORRECTION_DRAFT require a published, correctly owned task in a supported catalog version; TASK_RESULT can expose bounded availability for owned queued or failed tasks; TECHNICAL_CODE_READING_MATERIALS and CODE_READING_MATERIALS_V2 can additionally use --format markdown --output PATH; ENTRY_EVIDENCE requires --entry-id entry:SHA256; ENTRY_EVIDENCE_INDEX and FRONTEND_EVIDENCE_COVERAGE reject --entry-id", List.of("source-preparation-input", "source-preparation-inventory", "source-preparation-issues", "source-preparation-result", MATERIALS_KEY, HISTORICAL_TECHNICAL_MATERIALS_KEY, ONTOLOGY_HTML_KEY, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING.name(), BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT.name(), BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT.name(), BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU.name(), "ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_SOURCE_MAP", "ONTOLOGY_ADMISSION", "ONTOLOGY_VIEW_MARKDOWN", "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE", "ENTRY_EVIDENCE")),
          command("render", "--config CONFIG render --run RUN (historical report rendering)", List.of()),
          command("export-materials-state", "--config CONFIG export-materials-state --output-state PATH", List.of()));

  private SourceAnalysisCliCapabilities() {}

  static String json() {
    // The same finite membership predicate is used by the configured dispatcher. This guard
    // detects an accidental reclassification of any advertised operation as technical.
    for (Map<String, Object> command : COMMANDS) {
      String operation = (String) command.get("operation");
      boolean advertisedTechnical =
          List.of("collect-code", "analyze-persistence", "assemble-materials").contains(operation);
      if (advertisedTechnical != TechnicalAnalysisConfiguredRuntime.isTechnicalOperation(operation)) {
        throw new IllegalStateException("capability catalog does not match technical routing");
      }
    }
    Map<String, Object> catalog =
        Map.of(
            "schemaVersion", "source-analysis-capabilities-v1",
            "description", "Executable means syntax and routing exist; configuration, tools, inputs and prerequisites must still be ready. Listed artifact keys are examples and may not exist for a given run.",
            "executableCommands", COMMANDS,
            "nonCallableStages", List.of(
                "collect-frontend: independent command is not implemented; frontend work may be part of collect-code."));
    try {
      return new ObjectMapper().writeValueAsString(catalog);
    } catch (JsonProcessingException impossible) {
      throw new IllegalStateException("capability catalog serialization failed", impossible);
    }
  }

  private static Map<String, Object> command(String operation, String usage, List<String> keys) {
    return Map.of("operation", operation, "usage", usage, "artifactKeys", keys);
  }
}
