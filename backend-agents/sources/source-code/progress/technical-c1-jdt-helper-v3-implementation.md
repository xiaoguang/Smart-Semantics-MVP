# Progress: Technical C1 JDT helper v3 target-platform isolation

- Status: IN_PROGRESS
- Agent role: Helper protocol/parser implementation owner
- Model: GPT-6 Terra / xhigh
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: `tools/jdt-syntax-helper` v3 private protocol/parser and matching host private client wire, direct helper/client tests, and Java-readiness contract documentation only
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md, C1-J
- Approved inputs: The self-owned `JdtTargetPlatformIsolationTest` platform classfile fixture and helper source; no customer project, JDT session, build, or source
- Current branch/worktree: codex/technical-analysis-cli-vue-deps in the shared source-code checkout

## Completed

- Read the target-platform isolation RED test, current helper v2 protocol/parser, helper POM, Java-readiness contract, progress template, and recorded the broad pre-existing dirty worktree.
- Confirmed the existing parser calls `ASTParser.setEnvironment(classpath, sourcepath, encodings, true)`, which admits the helper JVM boot classpath and violates the requested target-platform boundary.

## Current state

- The helper and host private wire now carry v3 fields. The helper puts target-platform entries before ordinary dependencies and disables the running-VM bootclasspath. The host's explicit target-platform overload sends v3; legacy starts fail closed because current project/CLI configuration has no verified per-module target platform.
- `JdtLanguageServerClient.openSyntaxHelper` now makes that current projection gap explicit with `ENGINE_CONFIGURATION_INVALID`, rather than reaching a legacy overload. The real-JDT IT supplies an explicit platform to the v3 overload but remains out of scope for this plan.
- Three focused selector attempts compiled and executed the target test but exposed a locked-Core boundary, not a parser fallback: `ASTParser` 3.47 processes `setEnvironment` entries as classpath entries and, at compliance >= 9, requires an actual JRT-backed `java.base` module. Adding a valid self-owned `module-info.class` in a directory named `java.base` still leaves `Classpath.getModule(java.base)` empty in this public API route. The portable fixture is therefore being narrowed to Java 8 source/compliance with distinct self-owned old/new API shapes; it proves target-platform isolation but not Java 17/JRT operation. No host bootclasspath fallback or parser relaxation is permitted.

## Changed files

- progress/technical-c1-jdt-helper-v3-implementation.md
- tools/jdt-syntax-helper/src/main/java/org/sourceanalysis/tools/jdtsyntax/JdtSyntaxProtocol.java
- tools/jdt-syntax-helper/src/main/java/org/sourceanalysis/tools/jdtsyntax/JdtSyntaxReader.java
- tools/jdt-syntax-helper/src/test/java/org/sourceanalysis/tools/jdtsyntax/JdtSyntaxReaderTest.java
- tools/jdt-syntax-helper/src/test/java/org/sourceanalysis/tools/jdtsyntax/JdtSyntaxHelperExecutableIT.java
- src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxProtocol.java
- src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxHelperClient.java
- src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtLanguageServerClient.java
- src/test/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxHelperClientTest.java
- src/test/java/org/sourceanalysis/app/analysis/code/jdt/JdtSyntaxHelperRealIT.java
- docs/modules/technical-analysis/java-readiness.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected | Broad pre-existing shared-worktree changes recorded and preserved. |
| `mvn -f tools/jdt-syntax-helper/pom.xml -Dtest=JdtTargetPlatformIsolationTest test` | JRT admission boundary (three attempts) | Each exit 1; 1 test, 0 failures, 1 error. The Java 17-compliance request fails at JDT `ASTParser.checkForSystemLibrary` with `Missing system library` before assertions. A self-owned directory `java.base/module-info.class` does not populate the JRT module map. No customer JDT/build ran. |

## Decisions

- Keep the protocol private to the helper and matching host client; do not modify CLI, run/store, Maven C3 code, or JDT navigation algorithm in this task.
- Use the request's explicit target-platform entries as the only boot platform (`setEnvironment(..., false)`), with ordinary classpath entries retained for third-party dependencies.
- The host private protocol/client must remain byte-shape-compatible with the helper. Its previous no-platform starts now reject configuration rather than claiming the helper JVM is a selected platform; per-module host configuration is a later C1-J/Step02 task.

## Blockers

- Luna is revising the portable test to exercise target-platform API isolation under Java 8 source/compliance. A real verified Java 17 JRT probe, formal host-client connection test, and LS/project-platform tests remain later work.

## Exact next action

- After Luna releases the Maven slot, re-run only the revised `JdtTargetPlatformIsolationTest`; do not enable a host bootclasspath fallback.

## Resume checks

- Recheck `git status --short`, test-owner Maven-slot status, and the exact target test before an edit or Maven invocation.
- Do not run a customer JDT process, Maven build, plugin, or generator.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/java-readiness.md
- Remaining issues: C1-J LS/project-level diagnostic completion and later client wiring
- Verification and output references: this file and the focused helper selector
