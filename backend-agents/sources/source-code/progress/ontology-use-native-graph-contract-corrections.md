# Progress: ontology-use-native-graph-contract-corrections

- Status: IN_PROGRESS — implementation handoff ready; root owns all execution.
- Agent role: Production implementer
- Model: gpt-5.6-terra/xhigh (requested execution role)
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: P02/P03/P04 demonstrated fidelity corrections only in `OntologyUseMaterialPreparer.java`, `OntologyUseTaskPlanner.java`, `UseTaskManifest.java`, and `OntologyUseWireContract.java`; this progress handoff is the only documentation write.
- Owning plan: P00—P13 approved ontology-use implementation
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`, `docs/modules/evidence-ontology/source-first-input-contract.md` §§8.5 and 8.8 including the final legacy-SHA paragraph, `docs/modules/evidence-ontology/source-first-response-contract.md` §§2 and 10.4, and the supplied P02/P03/P04 fidelity findings/receipts.
- Current branch/worktree: Shared dirty worktree preserved. The ontology tree is untracked and P05-owned request/DTO/resource files are out of scope. No target-class write is authorized.

## Completed

- Read the required instructions, template, formal input and response sections, current P02/P03/P04 handoffs, and the supplied fidelity receipt summary.
- Confirmed no generative-model product content, source scan, network access, build, compilation, test, model invocation, subagent, commit, or external write is planned or authorized.
- P02: changed method identity admission so an exact same-basis reader slice supplies identity when legacy saved Java omits SHA; an explicit saved SHA still must equal that reader SHA. A missing reader/catalog now fails closed instead of deriving an owner from saved text. The method/catalog/type-owner checks remain exact and do not parse opaque method keys.
- P03: made ordinary source closure directional, restricted displayed unit memberships to the task scope, made source candidates atomic across all comparable fields, rejected multi-target literal promotion and compound/raw-escaped literals, included full normalized technical-link context in C identity, rejected selected empty singleton expansions, and constructed each source-selection B scope/dependency set from its owner plus its one candidate rather than every candidate.
- P04: removed only Entity's accidental self `ownerEntityRef`; LocalOwned detail categories, relations, and all fixed-detail guards remain unchanged.

## Current state

- Source-only review is complete. No compilation or execution has been performed. The P05-owned request/DTO/resource files and the permitted package-private planner helper visibility were not edited.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java`
- `progress/ontology-use-native-graph-contract-corrections.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source/contract and supplied-receipt review | Completed | P02 missing-SHA admission, P03 graph/candidate/fingerprint/selection corrections, and P04 Entity ownership removal are the requested boundaries. |
| Post-edit source-only review | Completed | The source-set projections retain actual P02 unit/body/link identities for P05 while displaying only task-scoped memberships; P05-owned files remain unchanged. |
| Build, compilation, or tests | Not run by scope | Root serial verification owns all execution. |

## Decisions

- Preserve the explicit graph direction and shared-backend context; do not fit the known invalid sibling-closure oracle.
- Preserve P05-owned files and any package-private `materialFingerprint` visibility change already present in the planner.
- Missing legacy method SHA may be admitted only through exact same-basis reader/corpus/catalog identity; an explicit mismatch remains a rejection.
- A source-selection B task includes its exact source owner plus one candidate in its reading scope and only that candidate's C dependency. If that candidate lacks C, the reference recipe records `NO_CANDIDATE_COMPUTATION_GROUP` and no B task borrows another candidate's computation.

## Blockers

- Root-owned source compilation and targeted execution are intentionally not performed here. The known `keepsEachBusinessBindingCandidateClosureSeparateFromSiblingCandidates` assertion remains invalid when its sibling set includes legitimate shared backend units; production was not weakened to make that oracle pass.

## Exact next action

- Root should serially compile source (not stale target classes) and run only the supplied P02/P03/P04 fidelity selectors. Re-measure the native five-write case after P02 compilation: the prior all-zero result was `WRITE_BINDING_IDENTITY_MISMATCH` at `capacity-native-dependencies` and must not be reported as resolved without that measurement.

## Resume checks

- Re-read this handoff; inspect only the four authorized production files; preserve all existing unrelated and P05-owned changes.

## Plan closeout destinations

- Durable decisions: the formal source-first input/response contracts.
- Remaining issues: root-owned targeted source compilation and receipt interpretation, correction of the known invalid sibling-closure oracle, and post-fix remeasurement of the native five-write case.
- Verification and output references: `verification/p03-p05-fidelity-tests-20261018/` and root's later serial source verification.
