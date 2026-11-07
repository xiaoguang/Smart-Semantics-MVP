# Progress: ontology-use-p01-implementation

- Status: IN_PROGRESS
- Agent role: Production implementer
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: P01 only — retain the reopened canonical entry directory and every frontend-coverage JSONL record in ontology corpus provenance.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P01)
- Approved inputs: Existing frozen Step05 EntryEvidenceReader.Directory; Root-supplied targeted RED receipt at .workspace/ontology-use-implementation-20261018/verification/p01-red.log.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; pre-existing dirty worktree preserved.

## Completed

- Read the P01 plan, source-scoped instructions, progress template, adapter, reader/corpus contracts, targeted assertions, and supplied RED receipt.
- Confirmed the supplied scoped RED compiled and ran two selectors; both failed because provenance lacks `entryDirectory`.
- Implemented the P01 provenance retention in the authorized adapter only.

## Current state

- The adapter still reopens and validates V1/V2 directories and entries, then retains the parsed canonical index as `entryDirectory` and every canonical frontend-coverage JSONL line as ordered `frontendCoverage` provenance.
- The trailing-LF convention and interior-empty-line rejection are explicit in the adapter; every line is parsed with `CanonicalJsonCodec`. Existing host-path rejection remains after the added metadata.

## Changed files

- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyMaterialAdapter.java
- progress/ontology-use-p01-implementation.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root-supplied P01 targeted RED receipt | RED confirmed | 2 tests run; 2 failures; provenance did not retain entry directory. |
| Authorized adapter source inspection | Complete | Retains exact parsed directory and all ordered canonical coverage records; no build or test run by this role. |

## Decisions

- Reuse `CanonicalJsonCodec` and the reader's validated canonical strings; preserve record order and retain no model-visible metadata path.
- Do not run tests, builds, model calls, network access, source scans, or JDT under this implementer boundary.

## Blockers

- None for the authorized production edit. Root owns GREEN verification.

## Exact next action

- Root serially verifies only these selectors: `EntryEvidenceCanonicalStoreContractTest#ontologyMaterialAdapterRetainsExactDirectoryIndexAndEveryCoverageRecord` and `EntryEvidenceCanonicalStoreContractTest#ontologyMaterialAdapterRetainedOriginalMaterialIsDefensiveThroughProvenance`.

## Resume checks

- Confirm only the authorized adapter and this progress record have changed, and hand Root the two exact selectors for serial verification.

## Plan closeout destinations

- Durable decisions: Owning P00—P13 plan/design documentation, by Root at plan closeout.
- Remaining issues: None known for P01 implementation.
- Verification and output references: .workspace/ontology-use-implementation-20261018/verification/p01-red.log; Root-owned GREEN receipt pending.
