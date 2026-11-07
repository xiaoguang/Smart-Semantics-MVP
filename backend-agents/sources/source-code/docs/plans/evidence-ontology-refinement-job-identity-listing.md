# Guarded ontology refinement job identity listing

**Status:** narrow persistence API proposal with a focused missing-API test added; root owns serialized compile/RED. This is an index of opaque identities, not a result or raw-data reader.

## API

Add a read-only `PrivateModelJobResultStore.listOntologyRefinementJobIdentities()` returning an immutable, deterministic list of a two-field record, for example:

```java
public record OntologyRefinementJobIdentity(AnalysisRunId runId, String jobKey) {}
```

The listing walks the configured journal root's existing `model-jobs/<run>/<ontology-refinement>/<job>` directories. It returns only the parsed run ID and validated job key. It does not open started/outcome/raw files, create a missing `model-jobs` or run directory, or recurse into a job's contents.

## Filesystem rules

- An absent root `model-jobs` directory and an absent requested phase produce an empty list without creating either directory.
- Validate each path segment with existing guarded/nofollow rules. A symlink, malformed run directory, non-directory job entry, or invalid job key fails closed.
- Ignore other phases. Return stable ordering by canonical `AnalysisRunId.value()` and then `jobKey`.
- Do not return fingerprints, schema, outcomes, raw capture bytes, or filesystem paths. A caller that needs a record must separately reopen it through the existing run-and-job keyed store methods.

## Regression coverage

`PrivateModelJobStageRecordStoreTest#listsOntologyRefinementJobIdentitiesAcrossRunsWithoutCreatingDirectories` should first assert that listing on a fresh journal is empty and does not create `model-jobs`; then write actual started markers under refinement for two distinct valid runs and one under a different phase, and require exactly the two refinement `(runId, jobKey)` values. It should finally place a symlink entry in the listed phase and assert fail-closed behavior.

The separate NativeGoal runtime control in `OntologyUseConfiguredRuntimeTest` ensures a second valid same-source/same-scope LOCAL publication remains acceptable as an ordinary R prerequisite while the original native goal cannot be rebound to that alternate run ID.
