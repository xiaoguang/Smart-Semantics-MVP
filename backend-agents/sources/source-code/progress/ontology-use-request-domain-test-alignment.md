# Progress: ontology-use request-domain test alignment

- Status: COMPLETE
- Agent role: Luna test-only finite migration
- Model: gpt-5.6-luna / xhigh (test work only; no model invocation)
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: P00-P13 native-capacity addendum; owned request-factory test alignment and bounded corpus guard
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, with the native-capacity addendum
- Approved inputs: root inbox; `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`; preserved compatibility RED receipt `W/verification/current-metadata-compatibility-red-v1-receipt.json`
- Current branch/worktree: shared dirty worktree; unrelated existing changes preserved

## Completed

- Read the root and source-scoped AGENTS instructions.
- Read the coordination inbox; it currently says `No updates yet.`
- Confirmed the exact request-factory RED in the preserved receipt: `fingerprintIncludesTheActualPresentedPromptWrapper()` expected `d0cae6afa3e14b032e89ff476101c43c02b93f331bf6ab91fb9a50c4f073a36b`, actual `2344f0006bcb3f337dd673504965ca43e261b11b8f58021ea94521a2561a9b62`.
- Confirmed the receipt also contains three unrelated `OntologyUseProgramMetadataCapacityTest` REDs; they are Terra-owned and remain untouched.
- Confirmed the production v2 preimage binds `fingerprintDomain`, complete manifest `canonicalSha256`, and the actual presented prompt.
- Confirmed the existing capacity-class changed-corpus test does not cover repeated preparation and caller-input immutability, so the owned request-factory guard is not an exact duplicate.

## Current state

- The owned helper now reconstructs the approved v2 preimage with `fingerprintDomain` and complete `manifestCanonicalSha256`, while retaining the actual `presentedPrompt`.
- The oracle task object now mirrors the production v2 task shape, including `entryIds`, `useRefs`, and `dependencyTaskRefs`.
- The owned test now asserts that omitting or changing `presentedPrompt` changes the expected fingerprint and differs from the actual fingerprint.
- The owned test now covers repeated preparation against the same corpus/materials, same-sourceKey changed-original rejection, and caller-entry defensive copying.
- No production edits or Provider-byte golden edits were made.
- No GREEN claim is made; root owns the subsequent relevant verification.

## Changed files

- Planned: `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- Planned if needed: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`
- Created: this progress handoff
- Updated: this progress handoff and the scoped addendum test section

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Preserved RED receipt inspection | PASS (read-only) | Request-factory class: 24 passed, 1 failed; exact failure recorded above |
| Owned-file review after edit | PASS (read-only) | v2 oracle and bounded guard are present; no provider goldens or production files changed |
| Tests/compile after edits | NOT RUN | Explicitly prohibited for this worker; root holds the heavy lease |

## Decisions

- Migrate only the test oracle to the approved `ontology-use-request-fingerprint-v2` preimage; do not hardcode a newly observed fingerprint and do not remove the presented-prompt assertion.
- Add negative oracle checks for both omitted and changed `presentedPrompt`.
- Add one bounded regression guard: two preparations over the same immutable corpus/materials, then a same-sourceKey corpus with changed original evidence must reject `ORIGINAL_ENTRY_IDENTITY_MISMATCH`; mutate caller-owned construction JSON and assert the corpus snapshot remains unchanged.
- Do not edit `OntologyUseProgramMetadataCapacityTest` provider-byte goldens or production code.

## Blockers

- None currently. Verification is intentionally deferred to root.

## Exact next action

- Handoff is ready for root: run the directly relevant suite and record the post-edit result in the root verification receipt.

## Resume checks

- Reread the inbox, inspect only owned-file diffs, and ensure the request-factory test has no hardcoded new fingerprint or provider-golden changes.

## Plan closeout destinations

- Durable decisions: native-capacity addendum test note if appended.
- Remaining issues: root’s Terra-owned metadata REDs and all relevant test/compile verification.
- Verification and output references: root’s final verification receipt.
