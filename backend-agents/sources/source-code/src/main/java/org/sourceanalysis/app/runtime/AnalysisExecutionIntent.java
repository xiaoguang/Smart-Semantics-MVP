package org.sourceanalysis.app.runtime;

/** Explicit public execution intents; each names one independently persisted result boundary. */
public enum AnalysisExecutionIntent {
  PREPARE_SOURCE,
  PREPARE_MATERIALS,
  EXPLAIN_ACTIVITIES,
  DISCOVER_PROCESSES,
  RECOGNIZE_ONTOLOGY,
  CONSOLIDATE_ONTOLOGY,
  CONSOLIDATE_SCOPED_ONTOLOGY,
  COLLECT_CODE,
  ANALYZE_PERSISTENCE,
  ASSEMBLE_MATERIALS
}
