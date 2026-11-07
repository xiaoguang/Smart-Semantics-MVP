# Progress: semantic handoff runtime plan parser

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: inherited session model
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: v10 plan parser, store contracts, Context, Executor and SEAL start declaration
- Owning plan: docs/plans/evidence-ontology-current-business-view-thin-plan.md
- Approved inputs: synthetic direct plan test; no customer data or model calls
- Current branch/worktree: codex/rag-frontend-phase-one, existing shared worktree

## Completed

- Implemented the private parser; Root reports its direct selector 3/3 GREEN.
- Reviewed the store's existing version and artifact contract dispatch.
- Implemented the store contracts; Root reports its direct selector 22/22 GREEN.
- Implemented separated Context; Root reports its direct selector 2/2 GREEN.
- Implemented Executor early dispatch; Root reports the direct selector GREEN.

## Current state

Root reports the SEAL start selector GREEN. Two next selectors are RED: v4
SEAL execute reaches the old parser, and DERIVE start rejects its declaration.
Those narrow branches now pass their direct selectors. Root reports the token
shape selector GREEN. A real v11-owner normal CLI fixture is RED at execution;
normal DERIVE and its new-reader artifact dispatch passed the direct selector.
The saved-review helper passed neutral tests and Root's read-only actual-record
check. Fixed archive member checks are implemented; nonempty baseline mapping
fails closed until Root supplies its actual shape. Direct selector is pending.
Full archive HTML remains fail-closed until authenticated.

## Changed files

- This progress file, adapter/cli/OntologyConfiguredRuntime.java and
  artifact/AtomicCanonicalPublicationEngine.java and
  runtime/OntologyRefinementExecutionContext.java and
  runtime/PersistedOntologyRunExecutor.java.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root direct plan selector | RED, reported by Root | Three tests fail on missing parser class. |
| Root direct plan selector | GREEN, reported by Root | 3/3 pass. |
| Root direct store selector | RED, reported by Root | 21 pass; new install fails MODULE_INSTALL_REQUEST_INVALID. |
| Root direct store selector | GREEN, reported by Root | 22/22 pass. |
| Root direct Context selector | RED, reported by Root | 2 fail on missing factory. |
| Root direct Context selector | GREEN, reported by Root | 2/2 pass. |
| Root direct Executor selector | RED, reported by Root | Step05 guard reached before callback. |
| Root direct Executor selector | GREEN, reported by Root | Callback reached; legacy boundary counters zero. |
| Root direct CLI SEAL start selector | RED, reported by Root | Start returned CONFIGURATION_INVALID. |
| Root direct CLI SEAL start selector | GREEN, reported by Root | Small fixture passed. |
| Root direct v19 next selectors | RED, reported by Root | v4 execute and DERIVE start lack dispatch. |
| Root direct v19 next selectors | GREEN, reported by Root | Both passed. |
| Root provenance token selector | RED, reported by Root | Token type absent. |
| Root provenance token selector | GREEN, reported by Root | Private construction and copy shape only. |
| Root normal DERIVE CLI selector | RED, reported by Root | v11-owner execution returned FAILED. |
| Root normal DERIVE CLI selector | GREEN, reported by Root | Component v11 owner to v12 and HTML passed. |
| Root saved-review helper selector | RED, reported by Root | Private helper missing. |
| Root saved-review actual-flat selector | GREEN, reported by Root | 2/2; actual private record checked read-only. |
| Root archive conservation selector | GREEN, reported by Root | Three empty-baseline read-only cases; nonempty baseline remains pending. |

## Decisions

- Declarations do not open recipe or inventory files and do not authenticate data.
- No business model, source scans, or full-suite tests.

## Blockers

- Formal SEAL composes the historical source readers, independently compares the reviewed derivation and plan, validates the saved review, archive bytes, and existing budget ledger before minting its private provenance and publishing. The two formal attempts failed at distinct historical owner gates: the first compared different physical prerequisite identities and the second looked for the reviewed owner's frozen configuration in the current journal. The source now compares the authenticated logical prerequisite multiset, identifies the historical journal through the hash-bound registered inventory, and checks the old V13 configuration, policy snapshots, recipe and small review/ledger inputs before reopening either historical chain. The source change is awaiting targeted validation; formal migration and full-archive HTML still require end-to-end verification.

## Exact next action

- For current-view binding remediation, the v13 implementation binds the limited adoption plan to the signed handoff and one hash-checked review packet, isolates per-decision rejections, and records the plan privately for fresh replay. The v13 publisher and reader use the exact family-v2 while preserving the v12 branch; Atomic explicitly accepts its five schemas. After the actual scope RED, the implementation adds only each applied target's own explicit current scope and preserves existing scopes and scenarios. The latest targeted changes address the v13 preloaded-reader gate and malformed-row isolation; Root is validating these against their RED selectors. None of these component checks alone establishes formal publication or fresh replay.

## Resume checks

- Recheck worktree status and the directly relevant test before further changes.

## Plan closeout destinations

- Durable decisions: current business-view derivation design.
- Remaining issues: owning plan.
- Verification and output references: owning plan delivery record.
