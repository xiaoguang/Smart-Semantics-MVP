# Progress: Ontology-use native common compatibility compile

- Status: BLOCKED
- Agent role: production implementation and selective main-Java verification
- Model: Terra / xhigh (user-required execution lane)
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: only the three authorized ontology-use Java classes and this progress handoff
- Owning plan: user-directed native replay corrections
- Approved inputs: current code, root-provided replay and compile findings, input contract §§8.5 and 8.7
- Current branch/worktree: preserve all pre-existing unrelated changes

## Completed

- Read the source-agent instructions and the bounded input-contract sections §§8.5 and 8.7.
- Confirmed the requested lane excludes tests, Maven/lifecycle execution, source scans, network, models, commits, and edits outside the authorized files.

## Current state

- Applied the three authorized narrow corrections. The saved selective Java 17 command stopped before compilation because its required existing `verification/test-classpath.txt` file is absent.

## Changed files

- progress/ontology-use-native-common-compat-compile.md
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java
- verification/native-common-compat-main-compile.command
- verification/native-common-compat-main-compile.log

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `bash verification/native-common-compat-main-compile.command` | Blocked before `javac` | `MISSING_REQUIRED_TEST_CLASSPATH: verification/test-classpath.txt` |

## Decisions

- Preserve source parameters for reading; calculate candidate comparison fields from the dynamic CURRENT intersection with SOURCE parameter names.
- Restore only the existing qualified saved declaring-type path when no source support is available; do not add inference.

## Blockers

- The user-specified classpath input `verification/test-classpath.txt` is absent. The machine has Java 17 at `/usr/local/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home`, but no compilation was attempted without the required classpath.

## Exact next action

- Once the existing required classpath file is made available, rerun `bash verification/native-common-compat-main-compile.command`; it invokes only the requested Java 17 `javac` file set and overwrites the saved log.

## Resume checks

- Inspect the three allowed files and the selective compilation log; do not run tests or Maven.

## Plan closeout destinations

- Durable decisions: bounded current-task handoff only.
- Remaining issues: root owns tests and broader P05 semantic verification.
- Verification and output references: verification/native-common-compat-main-compile.*
