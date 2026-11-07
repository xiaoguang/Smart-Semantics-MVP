# Progress: P09/P11 finite configured-runtime tests

- Status: IN_PROGRESS
- Agent role: Luna/xhigh Fast, test-only
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18 (ROOT_V8_READY handoff)
- Scope: final P08 fixture correction, actual v8 configured-runtime RED tests, and no P11 execution
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`; coordination unit `p09-v8-formal-runtime-tests`
- Approved inputs: user coordination brief, frozen local fixtures, existing production/runtime contracts; no live Provider, model, network, or customer analysis
- Current branch/worktree: shared dirty worktree; preserve unrelated production and documentation changes
- Current handoff: Terra's preflight corrections are stable; the configured v8 RED has reached the missing-v8 assertions and is released to the owning runtime lane. This agent retains only the isolated P08/storage verification lease.

## Completed

- Read backend and source-scoped AGENTS instructions and the coordination inbox.
- Confirmed the production policy registry key is `(artifactType, schemaVersion)` and that P09 adds version-distinct keys.
- Confirmed the single-checkpoint filename is `ontology-single-coverage.json`; catalog coverage remains `ontology-coverage.json`.

## Current state

- P09 fixture policy entries now include the eight additive `ontology-use-*` keys and are strictly sorted by `(artifactType, schemaVersion)` after composition. Step06 assertions now use `ontology-single-coverage.json`; Step07 remains `ontology-coverage.json`.
- Configured entry tests now establish the v8 start shape, complete use-manifest/material/expanded-selection/resource/tool/profile/launcher identity checks, launcher-byte drift, and source-binding drift before Provider start. The finite companion test keeps the backend-only frontend state explicit as `NOT_REQUIRED`.
- The tests are intentionally expected to be RED against the current pre-v8 runtime; the root has not released the P09/v8 compile or test lease.
- No production files, schemas, prompts, or old-policy files are in scope for this agent.
- The prior isolated P08 receipt is `verification/p08-final-isolated-v1-receipt.json`: 9 tests, 7 passed, with only `sameRunRetainsTerminalOutcomeAndCrossRunReusesOnlyCompleteExactMaterial` and `uncertainStartedOldV1AndCorruptTypedRecordsFailClosed` failing in fixture setup.
- The planned P08 edits are test-only: select an actual prepared LOCAL input with a nonempty P06 source selection, and create an existing absolute temporary old-v1 journal directory before constructing its private store.
- The configured v8 tests and `OntologyConfiguredRuntime.java` are already present in the worktree; they are compiled only in the private isolated harness. A first dependency-complete run did not reach the configured CLI: the real entry-directory provenance contains the required artifact `schemaVersion`, and the current `OntologyTaskManifest` recursively rejects that reserved field. The immutable baseline `EntryEvidenceCanonicalStoreContractTest.class` hash matches the target helper, so this is not an isolated-helper metadata drift. It is recorded as a pre-CLI engineering failure; no production validator was weakened and no v8 RED is claimed from it.
- The two authorized P08 fixture edits are applied: the partial case now derives its request from the first actual LOCAL prepared input with a nonempty selection key, and the old-v1 case creates an existing absolute temporary journal directory before `PrivateModelJobResultStore`.
- The direct manifest guard regression now covers top-level reserved collision, nested `entryDirectory.schemaVersion/profile/sourceKey` allowance, and nested `hostPath` rejection. The private configured extras explicitly compile the current `OntologyTaskManifest` and this test.
- The optional P08 two-provider preparation-skip coverage was probed against each real P03 singleton expansion and removed after no finite closure exposed the required first-ready R/B plus later odd independent C order. No fabricated ordering or new framework remains; the existing malformed-CURRENT test is preserved.
- Storage verification now compiles current `OntologyTaskPlanner` and `OntologyTaskManifest` through the private storage extras. T10 canonical storage is GREEN; P09 persistence remains blocked before storage assertions by the real fixture error `NO_LITERAL_CANDIDATE: SOURCE_SELECTION has no frozen candidates`.

## Changed files

- This progress handoff updated before source edits; pre-edit SHA-256 values were recorded in the task transcript.

- `src/test/java/org/sourceanalysis/app/artifact/OntologyP09StorageFixture.java` — sorted additive v2 policy registry fixture.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java` — corrected Step06 single-checkpoint filename assertions/lookups.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyConfiguredEntryTest.java` — real executable fixture, v8 frozen-config assertions, and launcher/source drift RED cases.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java` — finite backend-only v8 configured-use tests reusing the frozen fixture.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyPlannerManifestContractTest.java` — direct TaskManifest provenance guard regression.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read coordination inbox | PASS | Root holds P09/v8 compile and test execution; new-use schema family must remain exact |
| Read source/backend AGENTS | PASS | Test-only source scope and progress-file rule confirmed |
| Bounded static diff/marker check | PASS | No whitespace diagnostics; only assigned test/fixture/progress paths changed by this work |
| P08 isolated v2 | PASS | `verification/p08-final-isolated-v2-receipt.json`; 9/9 `OntologyUseExecutionP08Test`, sourceChangedDuringVerification=[] |
| P08 malformed-CURRENT gate | INTENTIONAL-RED | `verification/p08-final-isolated-v4-current-gate-receipt.json`; compile passed, original 9/9 passed, and the new finite case reached `CONCRETE_CURRENT_ENTITY_REQUIRED` from `OntologyUseRequestAssembler.SnapshotIndex.uniqueCurrent` before pair discovery; sourceChangedDuringVerification=[] |
| P09/v8 isolated current RED | BEHAVIOR-RED-PRE-V8 | `verification/p09-v8-current-red-v1-receipt.json`; compile passed, but all 8 tests fail before freeze on `provenance contains a reserved or host-path field`; no v8 schema assertion was reached |
| Manifest guard current-source isolated v4 | GREEN | `.workspace/ontology-use-implementation-20261018/verification/p09-manifest-guard-v4-receipt.json`; 4/4 passed, source drift empty; current `OntologyTaskManifest` was compiled explicitly |
| P08 post-preflight isolated v2 | GREEN | `.workspace/ontology-use-implementation-20261018/verification/p08-pre-ordinal-red-v2-receipt.json`; existing `OntologyUseExecutionP08Test` 10/10 passed, source drift empty |
| P08 two-provider ordinal probe v1 | NOT COVERED | `.workspace/ontology-use-implementation-20261018/verification/p08-preparation-skip-red-v1-receipt.json`; 10/11 passed before the probe was removed; the real fixture had no qualifying finite closure, source drift empty |
| P08 two-provider ordinal probe v2 | NOT COVERED | `.workspace/ontology-use-implementation-20261018/verification/p08-preparation-skip-red-v2-receipt.json`; 10/11 passed; every real singleton expansion lacked the required ready-order shape, source drift empty |
| Configured v8 current isolated v2 | ROOT_V8_READY / BEHAVIOR-RED | `.workspace/ontology-use-implementation-20261018/verification/p09-v8-current-red-v2-receipt.json`; `OntologyConfiguredEntryTest` 5/6 and `OntologyUseConfiguredRuntimeTest` 0/2, source drift empty; execution reached missing-v8 assertions |
| Storage current-basis isolated v2 | STORAGE-SPLIT-RED | `.workspace/ontology-use-implementation-20261018/verification/p09-storage-v8-v2-receipt.json`; T10 8/8, P09 persistence 0/3; all persistence cases stop at `NO_LITERAL_CANDIDATE: SOURCE_SELECTION has no frozen candidates`, source drift empty |
| Old T10 direct isolated v1 | GREEN | `.workspace/ontology-use-implementation-20261018/verification/p09-storage-old-t10-v1-receipt.json`; 8/8 passed with source drift empty |
| P08 final stable isolated v1 | GREEN | `.workspace/ontology-use-implementation-20261018/verification/p08-final-stable-v1-receipt.json`; 10/10 passed after removing the uncovered optional probe, source drift empty |

## Decisions

- Keep legacy and new policy entries when their full `(artifactType, schemaVersion)` keys differ; do not weaken production duplicate detection.
- Correct only the Step06/single-checkpoint filename assertions and lookup; leave catalog filename assertions unchanged.
- Use only local finite scripted executables/processes for P11; never invoke actual Codex or a live model.
- The backend-only fixture has no verified frontend source support, so tests assert explicit `NOT_REQUIRED` tool/locator state and do not invent a required-frontend negative fixture.
- Storage verification uses only the explicitly named private extra source list, including `OntologyP09StorageFixture`, current `OntologyTaskPlanner`/`OntologyTaskManifest`, and the typed storage sources; no configured-runtime source is compiled in storage runs.
- Do not claim Node/helper/lock/locator or P11 subprocess coverage; these remain deferred. P08 multi-provider ordinal-skip and hard-1MB cases also remain deferred to regression coverage.
- An expected missing-v8 schema is categorized as a production implementation RED, never as an LLM/model or test-setup failure. A legacy v6 start success followed by no v8 document is a valid baseline-positive diagnosis.
- The first post-edit P08 attempt stopped at a test-only checked-exception compile diagnostic; this is a mechanical correction to the fixture, not a production RED.
- The fixture now declares `IOException` on the affected test method; no new behavior or production surface was added.
- P08 exact rerun passed 9/9 after the mechanical declaration repair. The receipt's post-run hashes show no source drift; the prior compile-only output is preserved outside the workspace at `/private/tmp/p08-final-isolated-v2-test-compile-red`.
- The first P09 attempt stopped before tests because v8 `OntologyConfiguredRuntime.java` requires accessors on the package-private provider configuration whose baseline binary is v6. This is an isolated dependency-basis repair; no production source was edited.
- Root inbox update received: after the actual v8 schema RED, add one finite P08 direct malformed-CURRENT gate. It must prove dependent R/B blocking while independent C starts, with no fabricated validity; two-provider ordinal coverage is optional only if it stays finite and mechanical.
- The dependency-complete P09 run compiled and executed both requested classes (6 + 2 tests) with no source drift, but the current configured path failed at `OntologyTaskManifest` provenance validation before writing the expected v8 frozen document. The stack is `OntologyConfiguredEntryTest.ConfigFixture.create -> OntologyTaskPlanner.plan -> OntologyTaskManifest.rejectReservedOrHostFields`; the preserved entry-directory index necessarily contains `schemaVersion`. This remains a categorized pre-CLI engineering failure, not an actual v8 schema RED and not an LLM/model failure.
- The required P08 malformed-CURRENT test is now authored as one finite direct case: one LOCAL entity keeps role `CURRENT` but receives a nonexistent entity-evidence quote, all sibling LOCAL responses remain valid, and the test requires dependent R/B blocking plus one independent computation start.
- The clarified malformed-CURRENT fixture reached the intended current production failure: `PairDiscovery.discoverUses` propagates `CONCRETE_CURRENT_ENTITY_REQUIRED` instead of blocking only dependent R/B tasks and starting independent C. The test deliberately remains an assertion of the desired non-throwing behavior so Terra can route this exact RED.
- Terra's stable preflight hashes are `OntologyPairDiscovery` `edcf415634a9f4598c4f2e4c280de6732b591bf30a27666f0190edb1d9f36f38` and `OntologyTaskManifest` `c762ced5dfacb32bb66024619f6af1ac7354984e7d44a08222934024f1346917`; the manifest guard is now GREEN and the configured path reaches the v8 behavior boundary.
- `ROOT_V8_READY`: configured verification receipt v2 has no source drift. The exact failures are `OntologyConfiguredEntryTest.validStartQueuesFromTheRealEntryPublicationAndPersistsV7RequestAndPrivateConfigV8` at `OntologyConfiguredEntryTest.java:86` (`NoSuchElementException`, missing `model-job-execution-config-v8` document) and both `OntologyUseConfiguredRuntimeTest` methods at lines 31/49 (`expected: 0 but was: 2`). This is the current missing-v8 runtime behavior, not the repaired provenance preflight.

- The first storage run's three T10 failures were stale-basis artifacts; after adding current Planner/Manifest sources to the private storage extras, T10 is 8/8 and the direct old T10 rerun is also 8/8. The remaining P09 persistence RED is fixture/producer preparation (`OntologyUsePersistenceP09Test.actualScenario:381` -> `OntologyPairDiscovery:141` -> `OntologyUseRequestAssembler:333`), not a canonical-store assertion failure.

## Blockers

- The configured v8 runtime is now the owning production-lane blocker: it starts far enough to prove the missing v8 document/exit behavior, but does not yet produce the expected v8 frozen configuration or zero exit. The full drift matrix (Node/helper/lock/locator and P11 subprocess proof) remains unrun and is not claimed complete.
- The P09 persistence fixture currently prevents measurement of the typed v2 checkpoint/catalog storage assertions because `SOURCE_SELECTION` has no frozen literal candidate. No fixture or production correction was made in this test-only lane.

## Exact next action

1. Route `.workspace/ontology-use-implementation-20261018/verification/p09-v8-current-red-v2-receipt.json` as `ROOT_V8_READY`; do not rerun configured classes while the owning runtime lane edits them.
2. Route the storage split: T10 and old T10 are GREEN; P09 persistence is blocked at the exact missing-literal-candidate fixture seam and needs its owning fixture/producer decision.
3. Keep P08 two-provider ordinal coverage explicitly not covered by the frozen fixture; do not fabricate an order or add a framework.
4. Preserve final hashes and deferred coverage; no feedback loop, production workaround, live provider/model call, or fake v8 assertion was added.

## Resume checks

- Re-read the coordination inbox before each edit, verification command, and final handoff.
- Re-check `git status --short`; do not overwrite unrelated changes.
- Keep test process output private and bounded; no live source/model/network calls.

## Plan closeout destinations

- Durable decisions: owning plan/progress handoff unless the root consolidates them.
- Remaining issues: exact v8 runtime gaps and any P11 API blocker in this file.
- Verification and output references: directly covering Surefire reports and bounded command output.

## P11 continuation handoff (2026-10-18)

- Applied the two test-setup repairs from the root handoff: compare the frozen profile by canonical
  bytes, and normalize the companion test's `@TempDir` through `toRealPath()` before configured
  runtime entry. No production source or runtime validation was relaxed.
- Added two test-only fresh-JVM boundaries to `OntologyUseConfiguredRuntimeTest`: a separate
  `SourceAnalysisCli.main` process starts a real backend-only configured fixture and a second process
  reopens/inspects the same physical store; a second case mutates the configured launcher bytes and
  proves the fresh-process execute path fails before the provider invocation marker or auth/provider
  diagnostics. Both use the existing `ConfigFixture`, physical paths, and the actual Java classpath.
- The canonical configured fixture has no frontend bodies and therefore freezes
  `frontendTool/frontendLocators` as `NOT_REQUIRED`. Existing frontend material/projection fixtures
  are not a same-basis configured-runtime publication; no synthetic frontend corpus was introduced.
  Frontend-required page-with-empty-pageContext, temporary Node symlink/helper/lock/locator drift,
  and zero-Node-after-drift cases remain an explicit coverage gap pending a real configured fixture.
- Full scripted CLI execution through L, v2 checkpoint, fresh catalog R/C/B, and JSON/Markdown/HTML
  was not authored or run in this continuation because the existing test seams do not yet expose a
  shared legal P06 response scenario for the configured fixture, and no model-output JSON was
  invented. Root retains the heavy lease for the exact eight-test private verification command.
- Verification status for this continuation: not run; root inbox was read before edits and remains
  `No updates yet.`
