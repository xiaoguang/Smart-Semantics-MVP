# Progress: ontology protected correction v6

- Status: IMPLEMENTATION_COMPLETE_PENDING_ROOT_VERIFICATION
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh, normal speed
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: closed scoped-base-v2 policy-v3 generated-original PATCH execution, v6 publication/readback, and the protected-v6 catalog wire-schema to internal-effective-schema handoff
- Owning plan: docs/plans/evidence-ontology-production-remediation-implementation.md
- Approved inputs: frozen scoped-base-v2 context, policy-v3, authenticated prior v5 BUILD receipt, and protected execution brief
- Current branch/worktree: shared dirty worktree; all assigned files were untracked at handoff

## Completed

- Preserved exact working-tree preimages, including the assigned untracked source and design files, at `.workspace/ontology-production-remediation-20261025/before/scoped-protected-correction-v6-terra-20261026/` with `SHA256SUMS`.
- Located the actual RED: scoped v2 catalog execution rejects `context.hasRecordCorrectionPolicy()` before any correction binding or Provider dispatch.
- Confirmed the authenticated-runtime path already verifies the saved v5 BUILD, private started/outcome/raw receipt, v4 basis, and policy-v3 target before queueing, but discards that binding before execution.

## Current state

- The saved BUILD → protected PATCH reaches `publishScopedProtectedRefined`, but protected catalog content still has internal effective-catalog v2 while its descriptor requires protected-catalog v1. This bounded handoff must set protected v1 only on the stored catalog after all v2 input/continuity checks, then restore v2 only after the v6 reader completes its protected validations. Root retains all compile and runtime verification.

## Changed files

- `PersistedOntologyRunExecutor`: admits only the policy-v3 protected scoped-v2 sub-branch, rechecks its binding before dispatch, executes exactly one correction-loop PATCH under the inherited normal budget, and selects v6 publication.
- `OntologyRefinementExecutionContext`: carries the compact authenticated prior-v5/original/private-store binding only for v3 protected contexts.
- `OntologyRecordCorrectionLoop`: adds `beginForScopedGeneratedOriginal` without weakening legacy `begin`; it independently checks the saved BUILD start/outcome/raw before the existing recipe/ledger path.
- `OntologyCatalogPublisher`: adds closed v6 protected five-file publication, exact v4+prior-v5 upstream binding, baseline continuity checks, and non-private receipt identities. Its protected publication now stamps the copied stored catalog as `ontology-refinement-protected-catalog-v1` after attaching the protected receipt and before its hash, log, coverage, admission, and payload construction; the internal `effective` value stays v2.
- `OntologyArtifactReader`: adds v6 direct/public/retainless reopening with fresh v4 and prior-v5 validation, raw/target/sibling continuity, and actual protected status checks. It now restores copied protected catalog content to effective-catalog v2 only after all protected validations, immediately before raw-artifact attachment and generic effective-catalog reopening.
- `OntologyConfiguredRuntime`: preserves the authenticated original binding through execution and supplies the exact prior output-policy Store to artifact reads.
- Both owning design documents now record the v3-only normal-PATCH/v6 contract and explicitly leave verification to Root.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No build/test/compile/provider command run | Not run by assignment | Root owns serial verification. |
| Narrow source-order and generic-decoder inspection | Passed | Stored catalog is v1 before `catalogHash`; v6 reader conversion is after protected validation; generic `EffectiveCatalog.reopen` still accepts only v1/v2. |
| `git diff --no-index --check` against both preserved complete-file preimages | No whitespace diagnostics | Expected nonzero-difference status because the working files contain the protected-v6 work; no whitespace error was printed. |

## Decisions

- Existing v1/v2 loop `begin` and v5 scoped publication/reader remain separate and strict.
- A policy-v3 scoped execution must dispatch its one PATCH through the correction loop; it must not treat the empty regular task list as zero-work completion.
- Protected-catalog v1 is a persisted v6 payload representation only. The internal effective-catalog representation remains v2 and is restored only by the v6 reader after its closed validation path.

## Blockers

- None identified in the authorized seam.

## Exact next action

- Root: first run the genuine protected execute/fresh CLI selector and protected queue, then targeted v5 and v3 controls. Do not accept compilation alone as GREEN. Keep the separate prior-v5 supplementary source-map-row continuity finding outside this schema-handoff patch.

## Resume checks

- Re-read each shared file immediately before its patch; preserve unrelated concurrent changes.
- Do not run builds, tests, compile, Provider, Codex, or development runners.

## Plan closeout destinations

- Durable decisions: `docs/plans/evidence-ontology-audit-remediation-design.md` and `docs/modules/evidence-ontology/layered-architecture.md`.
- Remaining issues: root verification receipt.
- Verification and output references: plan-workspace before-image manifest and final SHA receipt.
