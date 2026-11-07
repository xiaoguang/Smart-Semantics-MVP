# Progress: Private canonical catalog exporter

- Status: COMPLETE
- Agent role: private experiment exporter implementer
- Model: inherited parent model
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: `run-1/CanonicalPublish.java`, `CanonicalPublishTest.java`, `catalog-export.md`, this progress file only.
- Owning plan: `docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md`, E6 private projection.
- Approved inputs: existing `run-1/records.json`; explicit `adoptions/*.json` and their request, provenance, response and checks files.
- Current branch/worktree: shared existing worktree; pre-existing repository changes preserved.

## Completed

- Read repository and source-scoped instructions, current experiment design, actual `CanonicalModel` response, real record/provenance shapes.
- Confirmed 11824 original records and ten core versus known auxiliary categories.
- Implemented private export API/CLI, exact scoped references, pending-reference isolation, complete original-record dispositions and immutable version directories.
- Added direct synthetic tests, including 11824-record conservation and record-specific fact scopes; observed RED and final GREEN.
- Documented actual input/output contract, semantic limitations and command in `run-1/catalog-export.md`.

## Current state

Parent-authorized nested child allowlists and derived-origin disclosure are complete. Direct new behavior test established RED before these two changes and passed GREEN afterward. Generative/model invocation inventory: none. No production integration, UI, source scanning, network, or original input writes.

## Changed files

- This progress file.
- `run-1/CanonicalPublishTest.java`
- `run-1/CanonicalPublish.java`
- `run-1/catalog-export-red.txt`
- `run-1/catalog-export-green.txt`
- `run-1/catalog-export.md`
- `run-1/publish-test-classes/` (local compiled direct-test artifacts)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | completed before edits | existing unrelated changes and untracked prototype preserved |
| bounded JSON inventory inspection | passed | 11824 original records; task-local provenance arrays |
| Java 17 direct `CanonicalPublishTest` | expected RED | `AssertionError: private catalog exporter must implement publish(Path, Path)` |
| Java 17 direct `CanonicalPublishTest` | GREEN, exit 0 | 11824 dispositions, scoped refs, duplicate names, pending-reference propagation, zero kinds, immutable exports |
| Added record-specific scope assertion | expected RED | target borrowed scopes from another original record before the correction |
| Final Java 17 `javac -Xlint:deprecation` for only exporter and its test | passed, exit 0 | no warnings |
| Final Java 17 direct `CanonicalPublishTest` | passed, exit 0 | `catalog-export-green.txt`; all exporter checks passed |
| Nested child/origin behavior test | expected RED | child key incorrectly treated as unknown before nested allowlist fix |
| Final exporter Java17 compile and direct main | passed, exit0 | child identity resolved; derived origin/nature exposed; all earlier direct assertions retained |

## Decisions

- New export directories only; preserve raw response files and their links.
- Exact task-scoped definition, member and material references; no name-based union.
- Unknown references quarantine the affected definition and dependent owners, with diagnostics.
- Structural mapping never claims all semantic checks passed.
- Only adopted, reference-resolved definitions contribute to `countsByKind`/record `targetIds`; pending definitions remain visible separately.
- Scope maps include only facts linked to the original record, or definition-wide facts with empty record keys.

## Blockers

None.

## Exact next action

Parent may compile with the existing Jackson classpath and call `CanonicalPublish publish <X> --out output-v1` after writing explicit adoption descriptors. The default `publish(X)` uses the same new `output-v1` directory and refuses overwrite.

## Resume checks

Read this file, inspect Git status and check referenced export test receipts before continuing.

## Plan closeout destinations

- Durable decisions: `run-1/catalog-export.md`; parent owns main design update.
- Remaining issues: parent experiment report.
- Verification and output references: `run-1/catalog-export-red.txt`, `run-1/catalog-export-green.txt`; no real-corpus export was created by this subtask.

Keep this handoff while the owning plan remains active.
