# Progress: ontology-use-p02-p05-fidelity-repair

- Status: IMPLEMENTED_AWAITING_ROOT_VERIFICATION
- Agent role: Production implementation
- Model: Fast Terra / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Confirmed P02/P03/P05 fidelity repairs only: owner-local SOURCE selection material, entry-scoped required-source provenance from P02 through P03/P05, finite saved-fact computation navigation, and exact P05 request accounting. No P04 work, new parser/framework, analysis rerun, public-version change, or test edit.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P02, P03, P05)
- Approved inputs: `AGENTS.md`; formal use-first plan; input/response contracts; root coordination inbox; joined RED receipts; captured native local-selection audit; current P02/P03/P05 production seams.
- Current branch/worktree: shared dirty worktree preserved. This task will modify only the named production seams and this progress handoff.

## Completed

- Read the module instructions, formal plan and contracts, root inbox, joined RED receipt, and the captured native LOCAL audit.
- Confirmed the captured replay retains one CURRENT page in every LOCAL task but omits nine owner-local selection positions.
- Confirmed the three authorized defects in the current sources: LOCAL scope excludes owned SOURCE child/selection membership; source gaps carry only a subject; C navigation emits every backend/XML source unit.
- Applied the three confirmed repairs without changing public versions or source capture behavior:
  - LOCAL scope now retains only its explicitly owned SOURCE child use and selection annotations while keeping the existing `currentUseRef` as its sole root.
  - P02 enriches preparation gaps with saved entry/original/use/selection/unit/locator provenance; P03 routes those gaps only through matching scoped references, so P05 rejects the affected task before request construction without corpus-wide blocking.
  - C keeps every backend source unit/body in the packet but emits navigation candidates only for lexical calculation evidence and actual SQL statements, each keyed by the normal `sourceRef` with technical metadata.
  - LOCAL task identity now uses exactly its root `currentUseRef`; the expanded owned SOURCE child remains only in the reading scope/source set.
  - CURRENT resolution accepts exactly one `BUSINESS_ENTITY` or `SUBTYPE`, excluding `GENERAL` and `BUSINESS_ROLE`; multiple SOURCE owners now fail closed instead of taking the first owner.
  - SOURCE_SELECTION emits an empty `definitionPairs` map unless separately evidenced, and BUSINESS_BINDING emits only the variant's closed `contextKey` fields (no model-visible `candidateKey`).
  - GENERAL_LINK emits one fixed, technically identified backend-use pair with explicit `leftUse`, `rightUse`, entities, and technical reason; a non-unique technical side fails closed rather than selecting an implicit pair.
  - Frozen P02 unit role/state and membership-subset claims, plus each selected necessary-link row, are verified against the actual saved material before request assembly.
  - The use fingerprint now includes the actual `StructuredModelRequest.presentedPrompt()` wrapper.
- Read the root-authorized direct-RED receipt: six selected tests compiled and ran with five behavioral failures and no fixture errors. The two native positive ownership branches, entry-isolated required source, aggregate/direct-return navigation, and all three exact measurement assertions were RED; the wrong-SHA negative already remained correct.
- Implemented the four bounded corrections without changing a public version or the model-visible input shape:
  - Native mapper identity now treats a short saved declaring type as display metadata. It requires the opaque method key, exact path/range, reader text, method name, a unique catalog method, and a unique containing catalog type whose qualified name equals that method's catalog owner; an explicit saved FQN remains a consistency check.
  - Every gap now carries the active entry identity from creation and resolves original inventories/units only inside that entry. Missing required source without a source unit attaches the owning entry's root uses, while a matching key in another entry remains unrelated.
  - Computation navigation adds direct arithmetic returns and reverse-closes only saved `PERSISTENCE_BINDING` then `JAVA_CALL` links from selected lexical calculation or SQL roots. It emits related callers as candidates with `NOT_VERIFIED` coverage and leaves contextual bodies unchanged.
  - Measurements now expose the full canonical prerequisite array, model-visible organization remainder, and private receipt bytes. The existing receipt field remains an explicit private alias.
- No model, source capture, analysis rerun, business call, build, test, compilation, or commit has run.

## Current state

- The bounded P02/P05 production changes are saved. Root owns compilation, focused GREEN, and the native graph/capacity replay; no result from the pre-fix native replay is reusable as a post-fix measurement.

## Changed files

- `progress/ontology-use-p02-p05-fidelity-repair.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java`
- `docs/modules/evidence-ontology/native-material-verification.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only root guidance and authoritative receipts | PASS | Joined receipt and native audit establish the bounded defects. |
| Root direct RED | PASS | `p02-p05-native-owner-g1-p05-red-v3-receipt.json`: 6 selected, 5 expected failures, 0 errors; authorizes this implementation. |
| Compile, tests, Maven, build, native replay | NOT RUN | Reserved to root/Luna. |

## Decisions

- LOCAL keeps exactly one `currentUseRef`; owner-local SOURCE reading positions are additive scope, never a second LOCAL root.
- Required-source and explicit SHA failures will be tied to their recorded entry/use/unit/selection provenance so unaffected tasks remain available.
- Computation candidates will be navigation only, derived from saved Java/XML structural state and narrow calculation/SQL evidence; full backend context remains in the packet.
- A short legacy declaring type never proves ownership; a catalog method and its unique catalog owner do. An explicit FQN remains a reject-on-conflict field.
- Exact byte fields measure actual serialized positions only: no snapshot bucket substitutes for the full prerequisite array, and no component sum substitutes for `presentedUtf8Bytes`.

## Blockers

- Root/Luna serial verification is pending by assignment; no implementation blocker is known.

## Exact next action

- Root serially compiles and runs the six direct selectors, then repeats the approved native graph/capacity replay. Any failure must be classified against the recorded direct-RED cases before another edit.

## Resume checks

- Re-read the root inbox before every edit, verification, and final handoff.
- Do not touch tests. The multiple-owner guard is now implemented after root confirmed its repaired fixture reaches the target assertion.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/native-material-verification.md`, the existing input contract §8.8, and the root verification receipt.
- Remaining issues: root/Luna-owned serial verification and native replay only.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-receipt.json` and the post-fix root-owned receipts to be recorded after serial verification.
