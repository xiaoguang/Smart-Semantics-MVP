# Progress: scoped refinement profile Set-order regression

- Status: TEST_SOURCE_READY; ROOT VERIFICATION PENDING
- Agent role: Luna test author
- Model invocation policy: new calls NORMAL (`service_tier=default`, fast mode disabled); no model, runner, JVM, build, or test execution used
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: unit13 RED regression at the configured scoped-refinement runtime seam
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`, unit13
- Approved inputs: existing frozen configured fixture, saved request/config/publications, and the existing zero-task v4-to-v5 refinement path
- Changed paths: `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`, `src/test/java/org/sourceanalysis/app/artifact/OntologyConfiguredEntryTest.java`, `docs/modules/source-analysis-stage-orchestration.md`, and this progress file

## Current state

- The base fixture is `OntologyUseConfiguredRuntimeTest`'s real computation/catalog publication followed by zero-task v4-to-v5 refinement and fresh Reader reopen.
- The runtime guard compares the frozen base profile with the canonical `OntologyRuntimeCodec.requestJson(baseRequest)` profile and with the current config profile. The new test will assert the saved typed-wire Set order differs from the frozen/configured order while preserving identical members.
- The custom profile uses the intentionally unused values `alpha` and `zeta` in all three Set fields so task selection remains unchanged. The test re-encodes the saved typed request and asserts each frozen array is `[alpha,zeta]` while the runtime wire is `[zeta,alpha]`, with equal members and unequal canonical bytes.
- The same selector starts and executes the existing zero-task refinement, reopens the real v5 publication/fresh Reader, then checks a changed Set member and changed `ratioNumerator` each refuse before increasing the scripted Provider count.
- With current main unchanged, the intended RED is the legal zero-task refinement `start` reaching `prepareScopedRefinement` and rejecting the frozen/request profile canonical comparison solely because of Set-array order; no production correction was made in this handoff.
- No test/JVM/build verification command has been run, per the bounded assignment. A read-only status/diff check was performed; the files remain untracked dirty workspace inputs owned by the parent.

## Next action

Parent-owned verification selector: `org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4`.

Direct test dependency: `org.sourceanalysis.app.artifact.OntologyConfiguredEntryTest.ConfigFixture#createComplete(Path, OntologyProfile)` plus the existing fixture/test-support classes already required by that selector. Direct production seams compiled by the parent are the unchanged configured `OntologyConfiguredRuntime`, `OntologyRuntimeCodec`, and `OntologyProfile` classes; no main Java file was edited.

Next action: parent runs only the named selector with its serial verification tool, records the intended RED/GREEN result, and owns any production follow-up. No full suite, JVM, build, runner, model, API, source scan, or customer input was used here.
