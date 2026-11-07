# Progress: scoped prerequisite publication identity tests

- Status: COMPLETE — test source handoff; parent verification pending
- Agent role: Focused tests lane
- Model: gpt-5.6-luna / xhigh / fast
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: Add the bounded prerequisite-publication identity tests only; no production, helper, build, test, model, agent, or customer-data work.
- Owning plan: `.workspace/ontology-production-remediation-20261025`
- Approved inputs: `briefs/scoped-relation-prerequisite-identity-tests.md`; source-first response contract §16 cross-run identity paragraph; existing neutral R and private-reflection B fixtures.
- Current branch/worktree: Shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the source-scoped instructions, assignment brief, typed `OntologyRunInputs.PrerequisiteRun` contract, current Factory overload, and existing R/B fixture helpers.
- Confirmed the new Factory overload is not present in the current source; the test will reflect its API shape so the current binary produces the expected API RED without a compile-time dependency.

## Current state

- Added one new test class with three focused tests covering the generic API shape/legacy identity, R/B fingerprint binding and immutable request material, and invalid prerequisite list/source/manifest identity.
- The test constructs only valid shaped local `ModulePublicationReference` values. It does not claim those synthetic references were authenticated by a reader.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedPrerequisiteIdentityTest.java`
- This progress handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source and contract inspection | PASS (read-only) | Existing R helper and private B fixture identified; typed prerequisite fields and canonical ordering confirmed. |
| Owned-source static review | PASS (read-only) | New test only; legacy Factory/helper paths untouched; valid shaped publication references and canonical task-set SHA helper are bounded. |
| Maven, compilation, tests, build, model calls, agents, customer data | NOT RUN | Explicitly prohibited; parent owns heavy verification. |

## Decisions

- Use the existing `OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase()` for actual R/L material and reflect the existing private `OntologyScopedBindingRequestTest.sourceFixture()` / `prepareBinding(...)` for the actual B request.
- Hash the actual prior snapshot task-reference set as the canonical SHA-256 of a sorted JSON string array; use the manifest's actual `canonicalSha256()` as `useManifestSha256`.
- Keep legacy Factory invocation and legacy request bytes as the baseline; the new overload is invoked reflectively with an explicit typed `List<OntologyRunInputs.PrerequisiteRun>`.
- Generative content: none.

## Blockers

- The production overload is intentionally absent in the current source. New-overload assertions are expected to remain API RED until the parent production lane adds the finite overload.

## Exact next action

- Parent should add the production overload, then perform the authorized serial compilation and focused verification; this lane performs no execution.

## Resume checks

- Do not edit `OntologyRequestFactory` or existing fixture/helpers.
- Do not run Maven, a test runner, a build, model/agent/API calls, source capture, or customer-data access.
- Report the expected API RED and exact helper/selector/SHA requirements to the parent; do not claim a run or pass.

## Plan closeout destinations

- Durable decisions: parent plan's scoped relation prerequisite identity handoff.
- Remaining issues: parent production overload and parent-owned serial verification.
- Verification and output references: this handoff and the new test source.
