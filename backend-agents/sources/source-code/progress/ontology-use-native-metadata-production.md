# Progress: ontology-use-native-metadata-production

- Status: COMPLETE (production handoff only; root verification remains pending)
- Agent role: Terra production implementation (P05 native metadata only)
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Immutable use-manifest identities, finite private task proof/receipt, v2 request fingerprint, and the ontology configured-runtime artifact-file limit.
- Owning plan: `.workspace/ontology-use-implementation-20261018` P05 native-metadata production correction; approved addendum `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`.
- Approved inputs: Frozen direct RED receipt `verification/p05-native-metadata-capacity-red-v5-receipt.json`, the approved native-capacity addendum, and the source-first input contract. Generative model use: none.
- Current branch/worktree: dirty shared worktree; unrelated edits are preserved.

## Completed

- Read the scoped Agent instructions, root coordination inbox, approved native-capacity addendum, RED handoff, source-first input contract, and ontology module README.
- Confirmed the direct RED: six new tests, three intended failures; existing `OntologyUseRequestFactoryTest` was previously 25/25.
- Located the current global-copy paths and all approved production consumers. No build, test, Java, Node, Maven, network, or model call has been run in this work unit.
- Implemented cached immutable manifest identities without retaining an additional complete canonical-byte copy; `fingerprint()` remains the unsigned integrity value and `canonicalSha256()` includes `integritySha256`.
- Replaced per-task global source-map/receipt copying with finite semantic lookup, exact original-corpus comparison, a task-reachable private proof, and the exact nine-field task receipt.
- Replaced the request fingerprint's repeated complete-manifest serialization with the complete canonical manifest SHA under the explicit `ontology-use-request-fingerprint-v2` domain; provider-facing request assembly is unchanged.
- Applied the ontology configured-runtime-only 384,000,000B program-artifact file limit and direct manifest identity reads in configured/runtime/publication consumers.
- Updated the active native-capacity addendum, source-first input contract, and ontology README with implementation facts and the pending-root-verification boundary.

## Current state

- Production edits are complete. The full manifest-v1, 339/944 completion denominator, frozen provider bytes, prompt resources, schemas, and P12 harness remain untouched. Root must determine GREEN/RED.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterials.java` — `10b84e5798d37aae4a2ec3076c29c72541c9a54df45b559bf1ad7ba75e29014f`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceCorpus.java` — `b822127ce2477f79de7319bef56fe7f6ddb10c848998d88bfef5c919d0a7772f`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java` — `6f4154680f223f67c3dad1ab5ebf59a85697afcccbe9306e86a89966c2e0c866`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java` — `06227305e5423d2061be5ed7c20f4b00476f12dd53823158450b75dd89b33443`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java` — `caa4719bff1454b142dffb2a41376a2febd56dbb058bc76193fe00104d4bdbaa`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java` — `81f87436eda7ed71fa1a4d656fd4a2686339b9171c528aba7fd6c6e7ac293298`
- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java` — `be4676b9ebcb68e7f3b414b19a8879c01abf64074d633749f6b5257ec6c735a7`
- `src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java` — `eb9d0c929c71298ecb405dc09d4e363311c47e23e03823738321d3a916465938`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointPublisher.java` — `ea6ec8074e2961fe44d9dbd97352137914bbaa253f0cb2e83d22b4542af30f8d`
- `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md` — `bf396f6a140a576c6dcfbbc59b7133766cd70cd7cd47a4e793989597ada88f73`
- `docs/modules/evidence-ontology/source-first-input-contract.md` — `1cdc295fe4a3c8e336461b78e6d7faceab4461284199c6b1f031f2336c63c9da`
- `docs/modules/evidence-ontology/README.md` — `4169c3c394c3b200156c50ca5ea606719eb764329d91a15773000e59eb38d16f`
- `progress/ontology-use-native-metadata-production.md` (this owned handoff; its hash intentionally is not self-recorded)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check` | Passed | Whitespace-only check; no build or test was run. |
| Root direct RED suite | Pending | `OntologyUseProgramMetadataCapacityTest` must turn its three intended RED cases green while preserving frozen provider hashes; `OntologyUseRequestFactoryTest` was 25/25 only before this production handoff. |
| Root regressions and native capacity | Pending | P05/P06/P07/P08/P09/P10/configured checks, then `native-all-entry-preparation-v3` and `p13-native-all-use-graph-v2`; P12 core-eight remains after capacity. |

## Decisions

- Cache manifest SHA-256 identities, but not a second retained 277 MB canonical-byte copy.
- Retain full material getters for review/export; use finite semantic lookup/projection only on per-task assembly paths.
- The new material fingerprint binds complete global source-map and organization-receipt digests plus the complete input. This prevents a changed program snapshot from exact reuse while preserving manifest-v1 serialization/reopen rules.
- Selected write-binding rows retain their existing field values and evidence coordinates; membership is limited by actual frozen task entry/unit/use references, not names or inferred business scope.

## Blockers

- No implementation blocker. Root verification and the measured native rerun remain pending; do not claim GREEN before those results.

## Exact next action

- Root: run the authorized direct P05 suite, relevant P06–P10/configured regressions, then the named native capacity measurements. Compare model-facing request/input/system/schema/presented-prompt bytes to the frozen test hashes before P12.

## Resume checks

- Re-read the root inbox before every edit, verification, and final handoff.
- Do not run tests or builds in this role; do not edit tests, prompts, schemas, or the P12 harness.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`, `source-first-input-contract.md`, and `README.md`.
- Remaining issues: root direct regressions and native capacity measurements.
- Verification and output references: root-owned receipts under `.workspace/ontology-use-implementation-20261018/verification/`.
