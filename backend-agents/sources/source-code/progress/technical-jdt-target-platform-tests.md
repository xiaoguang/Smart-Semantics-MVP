# Progress: JDT Core target-platform input tests

- Status: IN_PROGRESS
- Agent role: direct test author, no production changes
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: self-owned fixture tests for mapping selected Java 8/17 target JDK homes to JDT Core platform archives and failing closed when the archive is absent
- Owning plan: user-approved external Maven handoff, Vue-to-SQL technical materials, and technical CLI implementation; see `progress/technical-external-handoff-coordination.md`
- Approved inputs: actual Java 8/17 homes supplied through the existing JDT IT system properties; self-owned missing-platform fixtures; no customer build, customer source analysis, or model
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal `source-code` checkout; existing dirty state preserved

## Completed

- Read the scoped `AGENTS.md`, `docs/modules/technical-analysis/java-readiness.md`, and owning coordination progress.
- Confirmed Core helper protocol v3 already requires non-empty target-platform paths and disables the running VM bootclasspath; the bridge currently passes the target JDK home directory itself.
- Confirmed existing `JdtTargetPlatformIsolationTest` uses synthetic class files and therefore does not cover actual Java 8/17 archive mapping.
- Agreed with the coordinating agent to add a narrow named Failsafe test for archive mapping and missing-platform failure, without duplicating the JDT LS workspace/navigation test.
- Added three named cases to the already included `JdtSyntaxHelperRealIT`: Java 8 `rt.jar` API visibility, Java 17 `jrt-fs.jar` API visibility, and fail-closed behavior for either missing archive.

## Current state

- The tests exercise the real helper with actual selected target-JDK homes from existing Failsafe properties. They assert that each platform archive belongs to the target home and is distinct from the helper/tool JDK, and use `Optional.isEmpty()` to show Java 8 versus Java 17 Core behavior.
- The tests call the agreed `JdtTargetRuntime.targetPlatformEntries()` seam, which does not exist yet; the coordinating agent will run the focused RED serially before handing the implementation to Terra.
- No Maven test/build was run by this test-writing agent.

## Changed files

- `progress/technical-jdt-target-platform-tests.md`
- `src/test/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxHelperRealIT.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | pre-existing dirty worktree; existing `JdtProjectSettingsReadbackIT.java` is not to be edited |
| focused Maven Failsafe test | not run by this agent | coordinator owns the exclusive build slot; expected RED is missing target-platform mapping seam |

## Decisions

- Use the agreed `JdtTargetRuntime.targetPlatformEntries()` seam with actual JDK 8 `jre/lib/rt.jar` and JDK 17 `lib/jrt-fs.jar` paths, then run the real helper to prove those archives determine API visibility.
- Use self-owned incomplete JDK-home fixtures to assert missing `rt.jar` and `jrt-fs.jar` fail with `ENGINE_CONFIGURATION_INVALID` before helper startup.
- Keep this test-only handoff out of the temporary assertion area in `JdtProjectSettingsReadbackIT`; retain that existing bridge IT for later end-to-end acceptance.

## Blockers

- The coordinator will run the targeted Failsafe selector serially and report the RED output.

## Exact next action

- Coordinator runs Failsafe selector `JdtSyntaxHelperRealIT`; if RED is at the absent `targetPlatformEntries()` seam, hand the test and output to Terra for implementation.

## Resume checks

- Re-read this progress record, check `git status --short`, and preserve all shared dirty work before editing.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/` and the cleanup design.
- Remaining issues: `docs/supplements/implementation-lessons-and-followups.md`.
- Verification and output references: `progress/technical-external-handoff-coordination.md`.
