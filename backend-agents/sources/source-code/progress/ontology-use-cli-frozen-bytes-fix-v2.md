# Progress: ontology-use-cli-frozen-bytes-fix-v2

- Status: COMPLETE
- Agent role: Production implementer
- Model: Terra/xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: The private `OntologyConfiguredRuntime.writeFrozen` method only, plus this handoff.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`
- Approved inputs: User assignment; `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md` section 7.2; direct v4 CLI RED receipt and log named in the assignment.
- Current branch/worktree: Existing shared worktree; unrelated changes are preserved.

## Completed

- Read the scoped instructions, the root coordination inbox, and addendum section 7.2.
- Replaced the duplicate canonical encoding in `writeFrozen` with one canonical `byte[]`; the SHA and `ArtifactReference` now derive from that same array.
- Reused that array for the new-file write and both existing/race byte-equality checks.

## Current state

- The implementation change is complete. Root's current coordination instruction is to run the configured CLI tests and native v5 only after this handoff; this task must not run them.

## Changed files

- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`
- `progress/ontology-use-cli-frozen-bytes-fix-v2.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Direct source inspection | Passed statically | `writeFrozen` contains one `CANONICAL.encodeCanonical(frozen)` call; the digest, reference, write, and both equality checks reuse its resulting byte array. |
| `git diff --check -- <owned paths>` | Exit 0 | No whitespace errors reported. The Java source is currently untracked, so ordinary Git diff did not render it; direct source inspection above is the applicable static check. |
| No test, build, model, customer, or native CLI command run | Intentionally deferred | Root owns the specified serial checks and original native CLI v4 rerun. |

## Decisions

- Kept `referenceFor(ObjectNode)` unchanged for all other callers.
- Kept schema versions, strict reads, identifier formula, path/symlink checks, `CREATE_NEW`, and equality gates unchanged.
- The inline `ArtifactReference` construction exactly preserves the `referenceFor` formula: `model-job-execution-config:` plus SHA-256 of canonical bytes, with the same `Sha256Digest` parser.

## Blockers

- None for this scoped code correction.

## Exact next action

- Root runs the leased configured CLI tests and native v5; no further production edit is assigned to this task.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/cli-frozen-bytes-fix-v2/root-inbox.md` before any edit, verification, or handoff.
- Confirm only the two listed files are modified by this task; do not run tests/builds/model/customer/native CLI commands under this lease.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md` section 7.2.
- Remaining issues: Root-owned serial configured CLI tests and direct native CLI v5 rerun.
- Verification and output references: The direct v4 RED receipt/log named in the assignment, followed by root-owned results.
