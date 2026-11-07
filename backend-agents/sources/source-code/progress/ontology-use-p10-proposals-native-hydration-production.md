# Progress: ontology-use-p10-proposals-native-hydration-production

- Status: IMPLEMENTATION_COMPLETE_PENDING_ROOT_VERIFICATION
- Agent role: Terra/xhigh Fast, production-only correction lane
- Model: gpt-5.6-terra / xhigh / Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: The released native null-owner guard in `OntologyEvidenceHydrator`, the released P10 proposal visibility projection in `OntologyUseCatalogConsumer`, and the root-released General PAGE_OPERATION locator correction in two named methods. The evidence-quote gate is explicitly excluded until the root inbox releases it.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P10) and the root coordination brief `p10-proposals-and-native-hydration-production`.
- Approved inputs: `AGENTS.md`, response contract §12.4, native preparation receipt, P10 consumer failure description, current source, and the root coordination inbox.
- Current branch/worktree: Shared dirty source-code worktree; unrelated changes are preserved.

## Completed

- Read the source-agent instructions, root inbox, response contract §12.4, current native preparation receipt, direct P10 consumer tests, and the finite existing consumer/hydrator methods.
- Confirmed the native failure path calls `receivers.contains(candidateOwner)` while `candidateOwner` may be null for a recoverable unowned supplemental declaration.
- Confirmed the consumer parses every catalog proposal but only serializes proposal information indirectly through reviewed revision rows, losing unreviewed and rejected proposal bodies from the view.
- Applied the released native guard: an unowned recoverable declaration is no longer passed to `receivers.contains`; no receiver is inferred and no source material is removed.
- Applied the root-released General correction in only `Index.validatePageOperationLocators` and `actualPageUse`: frozen locator path, owning unit and entry, and locator SHA remain mandatory; absent PAGE_OPERATION `sourceSha256` no longer rejects native P02 input, while a supplied nonblank value must still match the locator.
- Added the P10 view `proposalRefs[]` projection. Every catalog proposal now retains its actual task/kind/path tuple, response fingerprint and one correction body in stable address order. The raw correction target remains distinct from a separately-created derived contribution ID.

## Current state

- The released hydrator, General locator and P10 proposal-visibility changes are complete and have stable source hashes for root verification.
- The quote gate has not been released.
- No build, test, model, network, customer execution, JDT, parser, CLI, planner, publisher, schema, or prompt operation has been run.

## Changed files

- `progress/ontology-use-p10-proposals-native-hydration-production.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceHydrator.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyUseCatalogConsumer.java`
- `docs/modules/evidence-ontology/source-first-response-contract.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Required instruction, receipt, contract, source, and test-fixture inspection | PASS | Both released production defects have bounded causes. |
| Stable-source hash capture | PASS | Hydrator `183fc205b8fed98abae76c6ef66170b0cccf7799c055362c6aa16bdfba5e739a`; planner `e737ad4f34182420b46d2591ad5f1e65a2e0d32e3861ed629460aeddfc2ceb60`; assembler `bd9e7222b0c5f1aab553b08319a664aede5d04fd95ed1ed88c2c68bc104437bb`; consumer `c57627d3bab6905045ecd3b43e4a10081eb6c5b05198f21a23cb7f816c7d76bd`. |
| Build/test/javac/Maven/customer tool/network/model | NOT RUN | Explicitly reserved to root. |

## Decisions

- Generative model use: none.
- The hydrator correction will skip only a candidate with no owner; it will not infer a receiver or remove provided material.
- The consumer view will retain each catalog proposal's real task/kind/path address, response fingerprint, and original correction once without embedding source maps or packets. Revision and derived-contribution records remain separate from the original raw target address.
- General endpoint validation derives the required nonblank SHA from the frozen source locator. A PAGE_OPERATION-supplied SHA is an optional consistency check, not a new native input requirement.

## Blockers

- The correction-evidence quote gate remains blocked until `ROOT_P10_QUOTE_RED_RELEASED` appears in the root inbox.

## Exact next action

- Root should rerun the released 54-test General suite and native preparation, then the direct P10 consumer suite. Do not edit the quote-evidence helper until `ROOT_P10_QUOTE_RED_RELEASED` appears in the root inbox.

## Resume checks

- Re-read the root inbox before every edit, verification attempt, and final handoff.
- Preserve unrelated worktree changes and do not edit tests or the quote-evidence helper before the named release.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-response-contract.md` current facts.
- Remaining issues: root-owned verification and the separately gated correction-evidence validation.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p13-native-all-preparation-command.json` and root-owned P10 consumer results.
