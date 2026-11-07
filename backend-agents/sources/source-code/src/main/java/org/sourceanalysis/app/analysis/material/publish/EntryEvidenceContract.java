package org.sourceanalysis.app.analysis.material.publish;

import java.io.IOException;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Frozen identities extracted from the existing v1/v2 evidence producer for strict readers. */
public final class EntryEvidenceContract {
  public static final String LEGACY_CONTEXT_COUNT_FIELD = "v2PageContextCount";
  public static final String FRONTEND_CONTEXT_COUNT_FIELD = "frontendPageContextCount";
  public static final String MODULE_KEY = "entry-evidence";
  public static final String MODULE_VERSION = "v3";
  public static final String PRODUCER = "entry-evidence-v1";
  public static final String ENTRY_FILE_PREFIX = "entry-";
  public static final String ENTRY_TYPE = "ENTRY_EVIDENCE";
  public static final String ENTRY_SCHEMA = "entry-evidence-v1";
  public static final String INDEX_FILE = "entry-evidence-index.json";
  public static final String INDEX_TYPE = "ENTRY_EVIDENCE_INDEX";
  public static final String INDEX_SCHEMA = "entry-evidence-index-v1";
  public static final String COVERAGE_FILE = "frontend-coverage.jsonl";
  public static final String COVERAGE_TYPE = "FRONTEND_EVIDENCE_COVERAGE";
  public static final String COVERAGE_SCHEMA = "frontend-evidence-coverage-v1";
  public static final String V2_MODULE_VERSION = "v4";
  public static final String V2_PRODUCER = "entry-evidence-v2";
  public static final String V2_ENTRY_SCHEMA = "entry-evidence-v2";
  public static final String V2_INDEX_SCHEMA = "entry-evidence-index-v2";
  public static final String V2_COVERAGE_SCHEMA = "frontend-evidence-coverage-v2";

  public static final String FRONTEND_CONTEXT_MODULE = "entry-evidence-from-saved-code-and-persistence";
  public static final String FRONTEND_CONTEXT_ENTRY_SCHEMA = "entry-evidence-with-frontend-request-context";
  public static final String FRONTEND_CONTEXT_INDEX_SCHEMA = "entry-evidence-index-with-frontend-request-context";
  public static final String FRONTEND_CONTEXT_COVERAGE_SCHEMA = "frontend-evidence-coverage-with-request-context";

  /** The semantic publication has its own immutable policy identity. */
  public static CanonicalArtifactPolicyRegistry frontendContextPolicies(CanonicalJsonCodec json) {
    String resource = "/org/sourceanalysis/app/artifact/policies/entry-evidence-with-frontend-request-context.json";
    try (var input = EntryEvidenceContract.class.getResourceAsStream(resource)) {
      if (input == null) throw new IllegalStateException("ENTRY_EVIDENCE_POLICY_UNAVAILABLE");
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("ENTRY_EVIDENCE_POLICY_UNAVAILABLE", failure);
    }
  }

  public static boolean hasFrontendRequestContext(String entrySchema) {
    return V2_ENTRY_SCHEMA.equals(entrySchema) || FRONTEND_CONTEXT_ENTRY_SCHEMA.equals(entrySchema);
  }

  private EntryEvidenceContract() {}

  public static String entryFileName(String entryId) {
    if (entryId == null || !entryId.matches("entry:[0-9a-f]{64}")) {
      throw new IllegalArgumentException("entry-evidence entry ID is invalid");
    }
    return ENTRY_FILE_PREFIX + entryId.substring("entry:".length()) + ".json";
  }
}
