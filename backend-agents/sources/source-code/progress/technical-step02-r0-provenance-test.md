# Progress: technical Step02 exact R0 provenance test

- Status: IN_PROGRESS
- Agent role: direct test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: test that the technical Step02 v4 publisher binds all M1–M3 inventory/snapshot references to the exact R0 Step01 selected by the publication request. No production changes.
- Owning plan: [technical analysis CLI and runtime](../docs/modules/technical-analysis/cli-and-runtime.md)
- Approved inputs: self-owned typed R0/R1 fixture references and the real canonical module/step stores used by the existing publisher tests.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared dirty source-code checkout; preserve all unrelated work.

## Completed

- Added `ApplicationDiscoveryPublicationSpecifierTest#rejectsTechnicalPublicationWhoseM1ToM3ReferencesBelongToAnotherR0`: the request selects R0-A while M1–M3 are installed with consistent R0-B inventory/snapshot references; technical publication must fail with `APPLICATION_DISCOVERY_UPSTREAM_INVALID`.
- Left the legacy v3 producer test unchanged.
- Clarified the exact R0 binding contract in the technical runtime design.

## Current state

- The coordinated targeted Maven selector produced the intended behavioral RED: canonical M1–M3 setup succeeded, but `publishTechnical` accepted request R0-A with M1–M3 references from R0-B. Maven slot returned to root.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/discovery/ApplicationDiscoveryPublicationSpecifierTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-step02-r0-provenance-test.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Existing shared worktree changes preserved. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/analysis/discovery/ApplicationDiscoveryPublicationSpecifierTest.java docs/modules/technical-analysis/cli-and-runtime.md` | passed | Scoped whitespace check was clean before the targeted selector. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=ApplicationDiscoveryPublicationSpecifierTest#rejectsTechnicalPublicationWhoseM1ToM3ReferencesBelongToAnotherR0 test` | 1 test, 1 failure, 0 errors/skips; Maven 52.793 s | Expected RED at line 276: `Expecting code to raise a throwable.` All three canonical M1–M3 modules reopened with R0-B refs, but technical v4 publication did not reject their mismatch with requested R0-A. Slot returned to root. |

## Decisions

- R0-A and R0-B differ in their typed Step01 run/root/receipt identities; the installed M1–M3 closure uses B's explicitly named inventory/snapshot references, while the M4 request selects A.
- The expected result is a structured upstream rejection; accepting and publishing M4 is the regression.
- Do not modify production code or historical `publish(...)` producer behavior in this test task.

## Blockers

- A GREEN selector awaits root/Terra's production R0-provenance guard and later build-slot coordination.

## Exact next action

- Await root/Terra's implementation and run only the same named selector when the single Maven slot is coordinated.

## Resume checks

- Confirm the single Maven slot is still free.
- Do not run the legacy selector or broader suite.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining implementation: root/Terra own production R0-provenance enforcement.
- Verification/handoff: this progress record and the named selector result.
