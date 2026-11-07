# Progress: separated-business-view-plan-tests-20261031

- Status: COMPLETE
- Agent role: Luna, bounded test author
- Model: GPT-6 Luna
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: Add only the small private plan-wire test for `OntologyConfiguredRuntime$SeparatedBusinessPlan.load(Path)`; no production code or runtime/customer evidence.
- Owning plan: `docs/plans/evidence-ontology-current-business-view-thin-plan.md`
- Approved inputs: `docs/modules/evidence-ontology/business-view-derivation.md` §11 and the owning thin plan.
- Current branch/worktree: existing source-code checkout; unrelated changes preserved.

## Completed

- Read scoped repository guidance, checked existing worktree state, and reviewed the plan/design contract plus the existing V5 private parser test pattern.

## Current state

- The single requested test class is written. A return-type compile issue in its `commonPlan` helper was corrected; the owning agent will run its selector serially after this handoff because the runtime type is not present yet.

## Changed files

- `progress/separated-business-view-plan-tests-20261031.md`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologySeparatedBusinessViewPlanTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short -- src/test/java/org/sourceanalysis/app/adapter/cli/OntologySeparatedBusinessViewPlanTest.java progress` | inspected before edits | Existing progress changes/untracked files are present; no target test file existed. |
| `mvn -q -Dtest=OntologySeparatedBusinessViewPlanTest test` | blocked before compilation | Default Maven invocation did not select the checkout's Java 17 toolchain. |
| `mvn -t .mvn/toolchains.local.xml -q -Dtest=OntologySeparatedBusinessViewPlanTest test` | interrupted before result | Stopped on parent direction to keep heavy verification serial; no RED/GREEN claim. |
| `awk 'length($0) > 100 ...'` and `git diff --no-index --check /dev/null <new-test>` | clean | No overlong Java lines or whitespace diagnostics; the diff command's exit 1 only indicates the new file differs from `/dev/null`. |

## Decisions

- Use only synthetic, typed `ModulePublicationReference` fixture metadata produced by the existing codec; do not assert that parsing grants verification.
- Use nonexistent temp paths for recipe/archive declarations so a valid parse proves the plan loader checks declaration shape without reading those files.
- Keep the test focused on the two closed profiles and a compact set of wire rejection boundaries.
- Follow the parent clarification: the profile wire has no `planId`; the two documents contain only the explicitly specified fields.
- Build the plan as an `ObjectNode`, add its `tasks` array separately, and then return the object because `putArray` returns an `ArrayNode`.

## Blockers

- No test result yet; the parent agent will run the exact selector serially before handing off to production implementation.

## Exact next action

- Parent runs `mvn -t .mvn/toolchains.local.xml -Dtest=OntologySeparatedBusinessViewPlanTest test` to observe the expected missing-type RED, then hands it to Terra.

## Resume checks

- Recheck only the target test/progress paths before editing; preserve all unrelated existing changes.

## Plan closeout destinations

- Durable decisions: owning design §11 and plan.
- Remaining issues: owning agent implements the runtime nested parser and runs its selector.
- Verification and output references: target test selector and implementation agent's compile/test report.
