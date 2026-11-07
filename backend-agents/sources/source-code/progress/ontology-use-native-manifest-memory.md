# Progress: ontology-use-native-manifest-memory

- Status: COMPLETE
- Agent role: Terra production implementation
- Model: gpt-5.6-terra / xhigh (assigned role)
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: P09 finite native `UseTaskManifest` reopen-memory correction and the designated current-fact documentation only.
- Owning plan: `.workspace/ontology-use-implementation-20261018/development/p09-native-manifest-reopen-memory/`
- Approved inputs: Frozen local source and the root-maintained coordination inbox. Blanket non-LLM engineering authorization; no provider, network, customer execution, analyzer/build rerun, compile, or test execution.
- Current branch/worktree: Existing shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the source-scoped `AGENTS.md`, the root coordination inbox, and the progress template.
- Recorded the observed native-manifest RED boundary and the required bounded implementation approach from the assigned task.
- Replaced raw manifest reopening with strict parse, one typed logical decoder, cached integrity comparison, and original-transport SHA comparison.
- Removed the four redundant canonical roundtrips from prepared execution, execution context construction/getter, and checkpoint construction; updated the two pre-canonicalized child-object readers to use the typed reopen overload.
- Updated the native-capacity addendum, input contract, and module README with the native RED and root-owned pending acceptance.

## Current state

- Bounded production patch is complete. Read-only source inspection confirms the raw path now calls `parseStrictJson`, uses one logical decoder, and contains no remaining `UseTaskManifest.reopen(...canonicalJson())` or `...encodeCanonical(...)` roundtrip call site.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java` — strict raw/object reopen paths with a shared logical decoder.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseExecutionPreparation.java` — retain immutable manifest.
- `src/main/java/org/sourceanalysis/app/runtime/OntologyUseExecutionContext.java` — retain and return immutable manifest.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyUseCheckpoint.java` — retain immutable manifest.
- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java` and `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReader.java` — use the typed ObjectNode reopen boundary.
- `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`, `source-first-input-contract.md`, and `README.md` — state the finite native RED and pending acceptance accurately.
- `progress/ontology-use-native-manifest-memory.md` — this handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No compile or tests | Intentionally not run | Root holds serial verification; assignment prohibits tests, compile, and heavy commands. |
| Read-only source inspection | Completed | Required raw path/call-site substitutions are present; no canonical-roundtrip `UseTaskManifest.reopen` caller remains. |

## Decisions

- Keep the v1 wire/version and canonical output unchanged.
- Replace only redundant `UseTaskManifest` canonical serialization/reopen copies; preserve all guards and immutable ownership.
- Compare SHA-256 of original raw bytes with the constructor-cached canonical SHA so raw whitespace, order, newline, and metadata changes remain rejected without a final manifest re-serialization.

## Blockers

- No implementation blocker. Root acceptance remains pending: prescribed overload/canonical-negative tests, relevant 150-suite, and the actual 6 GB native read.

## Exact next action

- Root: add/run the exact overload and canonical-negative tests, then run the named related suite and actual 6 GB native read serially.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p09-native-manifest-reopen-memory/root-inbox.md` before each edit, verification, and final handoff.
- Preserve all pre-existing dirty files and do not run tests, compile, build, analyzer, provider, network, or customer execution.

## Plan closeout destinations

- Durable decisions: The designated current native-capacity addendum/input contract/README.
- Remaining issues: Root-owned acceptance results and any failure diagnosis.
- Verification and output references: Root serial verification receipts under `.workspace/ontology-use-implementation-20261018/verification/`.
