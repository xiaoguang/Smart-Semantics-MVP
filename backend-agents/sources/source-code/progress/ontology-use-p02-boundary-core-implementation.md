# Progress: ontology-use-p02-boundary-core-implementation

- Status: HANDOFF_READY
- Agent role: Production implementation author
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Only `OntologyUseMaterialPreparer.java`, `OntologyXmlWriteBindings.java`, and this handoff.
- Owning plan: P00—P13 / P02 boundary-core fidelity corrections
- Approved inputs: `AGENTS.md`; `progress/TEMPLATE.md`; `docs/modules/evidence-ontology/source-first-input-contract.md` §§8.1 and 8.7; `docs/modules/evidence-ontology/native-material-verification.md`; current focused ontology-use tests; and `.workspace/ontology-use-implementation-20261018/verification/use-boundary-behavior-red-receipt.json`.
- Current branch/worktree: Shared dirty worktree; preserve all unrelated changes, including P03's sorted `prepare()` traversal and P04 work.

## Completed

- Read the approved instructions, template, formal input boundaries, native-material verification, existing P02 handoffs, and initial working-tree state.
- Confirmed this implementation uses no model/content generation, network, scan, customer execution, subprocess, test, build, commit, or sub-agent.
- Replaced `methodKey` parsing with saved method metadata. With same-basis source support, a write binding now requires one saved source slice, one catalog declaration with the same opaque key/name/source containment, and one catalog type whose `methodKeys` owns that key; its `qualifiedName` is the only resolved owner. Without source support, only already fully qualified saved `declaringType` metadata remains eligible. Opaque values remain unchanged in private output/context.
- Kept contradictory binding namespace input diagnostic-only. It cannot prevent a separately exact same-key owner from producing its bounded write proofs.
- Kept conflicting request context evidence and both request roots, but removed the unsafe effective ownership fan-out: conflicting contexts have no effective `rootUses`, selection ownership arrays, child parent refs, or context-inventory root targets. Their selection carries `CONFLICTING_OWNERSHIP`; unique ownership behavior remains unchanged.
- Made column/value evidence originate from the exact finite SQL or DOM text leaf accepted by the extractor. Evidence now needs one uniquely located matched context and a verified token offset; ambiguous text produces no proof rather than a first-token fallback. The old XML-wide column token search is removed.
- Added `entryId` to the private stable write-proof identity, so body/source-unit deduplication still preserves the entry-owned proof use for shared mapper statements.

## Current state

- The four receipt failures have bounded production corrections in the two permitted Java files. P03's sorted `prepare()` traversal and the unrelated P04/XML-closure work were left intact.
- Product-content/evidence/UI/document/image generation: none. This work deterministically reorganizes existing frozen metadata and exact XML source locations only.

## Changed files

- `progress/ontology-use-p02-boundary-core-implementation.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindings.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only instruction/contract/native-verification inspection | PASS | Scoped inputs read; no execution started. |
| Read-only failure-receipt and relevant test/source inspection | PASS | Confirmed the four named failures and their current implementation seams. |
| Compile, Maven, tests, build, scan, customer execution | NOT RUN | Explicitly prohibited/reserved to root/Luna; no GREEN claim. |

## Decisions

- Keep opaque JDT `methodKey` values opaque; no FQN/suffix/path inference and no new parser/framework.
- Preserve entry-owned write proof uses even when source bodies deduplicate.
- Treat multiple request-root candidates as a retained conflict, not as an all-root membership.
- Treat an evidence-location collision as unsupported rather than manufacture an XML text offset.

## Blockers

- None identified.

## Exact next action

- Root compiles and runs only its reserved focused selectors. In particular, recheck opaque native ownership, conflicting request contexts, SQL `id` leaf positions, and two-entry shared-mapper proof ownership against Luna's corrected shared-statement oracle.

## Resume checks

- Recheck the permitted-file diff only; do not overwrite concurrent P03/P04 edits.
- If a source-location counterexample fails, retain the source and add/keep a private unsupported diagnostic; do not broaden into SQL parsing or dynamic MyBatis execution.

## Plan closeout destinations

- Durable decisions: P02 input-contract §§8.1 and 8.7.
- Remaining issues: root-owned compilation and focused verification; Luna owns the separately masked test-oracle corrections.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/use-boundary-behavior-red-receipt.json` and the relevant ontology-use selectors.
