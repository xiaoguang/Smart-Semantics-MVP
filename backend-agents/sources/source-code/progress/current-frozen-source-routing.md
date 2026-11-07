# Progress: Frozen source routing metadata

- Status: COMPLETE
- Agent role: Metadata-only frozen-file routing helper
- Model: inherited from parent
- Started: 2026-11-02
- Last updated: 2026-11-02
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Scope: New adapter/cli/OntologyFrozenSourceRouting.java, focused same-name Test and this progress. Runtime remains owned by Root and is not edited.
- Worktree: codex/technical-analysis-cli-vue-deps; existing unrelated changes preserved.

## Completed

- Inspected Runtime reopenFrozen, exact artifact prefix/directory/filename and selected metadata paths.
- Confirmed existing constants v6 and v8..v28; v7 has no frozen contract. The parent-approved v29 is included explicitly for its upcoming route.
- Selected mature Jackson streaming strict duplicate detection, JDK strict UTF-8 decoding, digest input and NOFOLLOW file APIs; no full frozen tree is needed.
- Added four focused cases and observed a pure missing-helper compile RED before production implementation. Corrected a fixture generator overload separately before that RED; the initial diagnostic is preserved.
- Implemented only the new helper and test. The positive fixture streams two large unknown trees (over 4,000,000 physical bytes) with at most 4,096 captured metadata bytes and exactly four skipped tree roots.
- Fixed an observed parser-owned resource issue by disabling AUTO_CLOSE_SOURCE; try-with-resources owns the Reader through explicit EOF/SHA verification.
- Compiled only the new helper and test with Java17; all four focused tests pass under a 128MiB test heap. No real config, customer source, 395 rebuild or model call was used.
- Released the serial slot and passed the helper API and final classpath to Root for independent Runtime wiring/real verification.

## Current state

Complete: the helper verifies full physical byte SHA/EOF and strict UTF-8 JSON syntax, retains only four metadata values, and skips unselected trees even inside normalizedConfig. SourceBasis is opaque object metadata; this does not validate the complete frozen contract or grant source, registry, Provider or adoption authority. Root owns wiring and real input verification; the child changed no Runtime code.

## Decisions

- Package-private static read(Path journalDirectory, ArtifactReference) returns immutable Metadata with only schemaVersion, outputRegistryFile, outputRegistryRef, defensive sourceBasis, verifiedBytes, selectedMetadataBytes and skippedTrees.
- File address remains ontology-configurations/<reference SHA>.json and artifact ID model-job-execution-config:<same SHA>.
- Reject symbolic-link path components/final file, require a canonical absolute journal path, and open with NOFOLLOW_LINKS. The declared output registry path is checked as canonical absolute text only; no registry file is opened here.
- selectedMetadataBytes is the sum of UTF-8 JSON bytes captured for the four retained values. A 1MiB cumulative selected-value limit fails explicitly without truncation; Jackson token limits protect selected string decoding.
- skippedTrees counts each unselected object/array root explicitly bypassed, not every descendant. The helper makes no measured peak-heap claim; metadata byte counts describe captured JSON encoding.
- Strict duplicate detection applies throughout skipped trees; EOF rejects trailing values. Hashing covers all read bytes, including every skipped source/manifest/body value.
- The parser's automatic source closing is disabled; owned streams remain open for the explicit physical EOF check and close together afterward.
- Schema allowlist is explicit v6, v8..v29; v7 and future unknown versions are rejected. No whole frozen contract semantic claim is made.

## Changed files

- progress/current-frozen-source-routing.md
- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenSourceRouting.java
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenSourceRoutingTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short --untracked-files=no | Read | Existing changes preserved |
| Java17 focused test compile before implementation | Intended RED | Missing OntologyFrozenSourceRouting only; initial fixture-overload diagnostic separately preserved |
| google-java-format 1.36.1 on new helper/test only | Pass | No Runtime formatting or edit |
| Java17 helper and focused test compile | Pass | No warnings |
| DirectJUnit focused test, -Xmx128m | Pass | 4 found/4 successful, 0 skipped/failed; includes whole-SHA drift, trailing/malformed/duplicate JSON, symlinks, missing/wrong metadata/schema and explicit metadata limit |

## Blockers

- None; serial verification is coordinated with Root.

## Exact next action

Root wires the metadata-only helper and performs its independent real gate. This child has no remaining changes or heavy verification work.

## Resume checks

Read this progress and Root's latest serial-slot/ownership message before edits or verification. Never modify Runtime or open real large frozen configs in this unit.

## Closeout

- Root centrally records the metadata-only contract and remaining Runtime wiring in durable owner design.
- Logs and delivery receipt: .workspace/ontology-current-record-correction-subplan-implementation-20261101/current-frozen-source-routing/
