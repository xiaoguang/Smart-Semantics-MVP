# Progress: one-shot scoped v4 to zero-reading v5 preparation

- Status: IN_PROGRESS
- Agent role: production source/handoff subagent
- Model: current Codex subagent; no external development model or business Provider call
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: private one-shot Java preparation source, under-130-line serial measurement runner, and private handoff only; no production, test, frozen config, or saved answer edit
- Owning plan: `docs/plans/evidence-ontology-audit-remediation-design.md`, Unit 13/14 delivery bridge
- Approved inputs: existing real config, actually FINISHED scoped-v4 run ID, new empty output directory
- Current branch/worktree: shared working tree; preserve unrelated changes

## Completed

- Read the existing C zero-task v4→v5 configured test, generic scoped Reader and input factory, canonical policy registry loader, and shared cohort validation.
- Wrote the one-shot private Java preparer and updated its execution handoff. It reads the saved scoped request/output, validates FINISHED and the actual v4 through the production Reader, and generates a new plan/config/registry plus a last-written hash receipt.
- Statically matched the preparer to the actual top-level `repository-run-config-v5` fields, `RunStoreBootstrap`, store constructors, `OntologyArtifactReader.openScopedRefinementBase`, `metadataNode`, canonical policy writer and `scopedRefinementBudgetProof`. Added the private serial runner that compiles/prepares once and measures one v5 CLI operation per later invocation, retaining full HTML separately from bounded diagnostics.
- Root compiled and ran the corrected private preparer against the actual FINISHED scoped v4 run. Preparation receipt `original-five-v5-prepare-02` is `PREPARED` with exit 0; all eight original anchors and 65 shared-cohort file anchors are unchanged.

## Current state

Private preparation is complete for the actual base; the adapter obtained the saved run/output and independently reopened v4, wrote no evidence claims, and made no Provider call. The first actual v5 `start` (`original-five-v5-start-01`) returned Java exit 2 after 63.783 seconds with only public `CONFIGURATION_INVALID` and no run ID. Private read-only profile diagnosis independently pinpointed the first `prepareScopedRefinement` frozen/request profile predicate: the three Set fields have the same typed value, but `excludedMethodKeys` array order changed during request re-encoding. The original frozen profile remains canonical-equal to the current config. A narrow production fix and its direct test are pending; execution, fresh v5 publication/Reader, and final HTML are still unverified. Current preparer Java source SHA-256: `33d2b8de2c888dcd897c11ac3266e0ece8dca20c87ffb0a588d02899d77b16d9`.

## Changed files

- This progress file.
- `.workspace/ontology-production-remediation-20261025/briefs/Unit13ZeroReadingV5Preparer.java`
- `.workspace/ontology-production-remediation-20261025/briefs/unit13-zero-reading-v5-after-scoped-v4.md`
- `.workspace/ontology-production-remediation-20261025/briefs/Unit13ProfileGuardProbe.java` and its private handoff
- `.workspace/ontology-production-remediation-20261025/formal-real-model/operational-01/measure_zero_v5.py`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Targeted static source inspection | Completed | Exact v4→v5 zero-task shape and five v5 policy entries identified |
| Python AST parse and line count | Completed before runtime | `measure_zero_v5.py` parses and is under 130 lines; the runner was subsequently used for both preparation attempts |
| `original-five-v5-prepare-01` | Compile failure only | `PosixFilePermissions.asFileAttribute` needed `fromString`; no Java invocation or generated directory |
| `original-five-v5-prepare-02` | PREPARED, Java exit 0 | 699.895 s, RSS fallback 6,335,537,152 B; receipt SHA-256 `0cf209ef4f09ef1abf1e9a5a122c4147f7355c5fe74492a6ee87ec84b06cac10`; v4 fresh Reader and all original/cohort anchors validated |
| `original-five-v5-start-01` | Rejected before queue, Java exit 2 | 63.783 s; public `CONFIGURATION_INVALID`, no run ID; no Provider call |
| `unit13-profile-guard-01` | Private read-only probe exit 0 | 32.832 s, peak RSS 251,871,232 B; guard1085 canonical false/typed true, guard1097 canonical true; 184-member Set differs only in order |

## Decisions

- Use the saved request's selected refs only as a scope proposal, then require `OntologyArtifactReader.openScopedRefinementBase` to independently authenticate the actual v4 Reader and exact final set.
- Use production `SourceAnalysisExecution.loadPolicies` to derive a canonical registry ID and `CanonicalArtifactPolicyRegistry.load` to verify the generated registry; new output directory is exclusive and receipt is written last.
- Keep the same journal and inherited cohort. Plan budget 1/1 is only a per-plan ceiling; `scopedRefinementBudgetProof` reopens the saved original 495-budget cohort.
- The serial runner requires the same drift-free classpath and original saved anchors for all steps. It refuses retry of an attempted execute, compares shared-cohort initialization, limits and start-event file hashes before/after, preserves bounded private stderr and status-only stdout, records both time RSS and raw Darwin rusage fallback, and writes the complete HTML artifact with its own SHA-256.

## Blockers

- Real v5 start remains rejected at the confirmed profile-order predicate. No v5 queue, execution, fresh Reader, or HTML deliverable has been verified yet.

## Exact next action

Root is obtaining the targeted test and production correction for the proved Set-order mismatch while preserving frozen profile/config identities. Only after that repair is verified should a fresh start label continue from the existing prepared receipt; do not repeat preparation or reuse `original-five-v5-start-01`.

## Resume checks

- Confirm saved preparation receipt `original-five-v5-prepare-02` and generated-file SHAs; the real base is already FINISHED with authenticated scoped Step07 v4.

## Plan closeout destinations

- Durable decisions: Unit 13/14 sections of owning plan and Skill delivery reference.
- Remaining issues: scoped `inspect.outputs.queryableKeys` omits HTML for actual v5/v6, already in backlog; no v4 HTML.
- Verification and output references: root's future real-run receipt and direct Reader/HTML check.
