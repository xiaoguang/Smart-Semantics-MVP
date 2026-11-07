# Progress: protected v6 prior-run lineage

- Status: FINITE_VERIFIED_PLAN_CONTINUES
- Agent role: bounded v6 Reader lineage repair coordinator
- Model: GPT-6.1 Sol; production edit delegated to Terra/xhigh at normal speed
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: `OntologyArtifactReader.validateProtectedScopedCatalog` only, with the owning AUD10 design paragraph
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`
- Approved inputs: actual fully re-signed v6 prior-run-id RED; no customer data or business model call
- Current branch/worktree: shared checkout with extensive pre-existing changes

## Completed

- Checked repository status and source-scoped instructions before edits.
- Confirmed Root's targeted compile and behavior RED: both alternate valid run ID and null pass full/HTML fresh reads (four failed reject assertions); the earlier v6 positives and other negatives pass.
- Preserved the exact pre-edit Reader and AUD10 design files in `.workspace/ontology-production-remediation-20261025/before/unit10-v6-prior-run-lineage-terra-normal-01/`.
- Normal-speed Terra/xhigh bounded implementation completed with `serviceTier=default`, `fastMode=false`, business calls 0. The only Java delta is four lines inside `validateProtectedScopedCatalog`; the owning AUD10 paragraph records the actual RED and pending GREEN.
- Root's first R/B nonempty tail run found one test-only collection-order mismatch: `OntologyRunInputs.selectedTaskRefs` is a `Set<String>`, while the assertion imposed list order. One assertion now compares exact members in any order; serialized plan array order checks remain unchanged. No production behavior was changed.
- Root's merged v6/R/B run passed the protected execution, fresh Reader and lineage negatives before reaching an outer budget assertion that counted only BUILD after PATCH had also run. Both R/B tests independently retained the BUILD raw/log but required its private task key in public catalog. Two test-only assertions now use accurate contracts: +1 BUILD or +2 BUILD-and-PATCH physical starts, and public catalog source/projection bytes equal the saved catalog; raw/log, HTML, source and later budget checks remain.

## Current state

- Reader requires textual `priorRunId` equal to the independently reopened prior-v5 publication's concrete run ID. Root's actual protected v6 and R/B nonempty refinement selectors passed 3/3 without source drift; the directly affected old v5/v3 and stable-budget controls then passed 5/5. This is finite engineering verification, not the 395-task semantic review.

## Changed files

- `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java` (four-line v6 lineage guard)
- `docs/plans/evidence-ontology-audit-remediation-design.md` (AUD10 current maturity)
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java` (one Set-membership assertion plus two later fixture corrections; SHA `8dc27490`)
- This progress file and bounded Terra brief/receipt.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root targeted v6 selector | genuine RED | Main/test compile 0; exactly four failed fresh Reader/HTML reject assertions |
| `sha256sum` Reader/Test/design | completed | Reader preimage `ca2ef5c2`; frozen Test `67e7020f` |
| Normal Terra development runner | completed, exit 0 | Reader `d917b54e`, AUD10 design `568fec52`; default speed, business 0 |
| Root merged v6/R/B selectors | GREEN 3/3 | `verification/scoped-protected-lineage-and-selected-kind-refinement-contract-fixed`: main/test compile 0, actual protected v6 full/HTML and lineage rejects plus R/B nonempty BUILD, no source drift |
| Root old and budget controls | GREEN 5/5 | `verification/protected-v6-old-publication-and-stable-budget-controls`: old v5/v3, new reading-budget three slots/fourth reject, cross-run origin |

## Decisions

- Compare a required textual `priorRunId` to the concrete `AnalysisStepModuleAddress.runId().value()` of the independently reopened v5 reference. Preserve the existing v6 closed shape and all older versions.
- Keep prior-v5 supplemental source-map-row continuity as a separate unproven audit item.

## Blockers

- None for this narrow repair.

## Exact next action

- Finish bounded review and retain the explicit limits: v12 has one actual configured protected PATCH, while full cross-run rounds two/three/four and prior-v5 supplementary SOURCE_MAP rows remain unproven. Unit 10 remains part of the larger remediation plan.

## Resume checks

- Recheck Reader/Test SHA, Terra receipt and targeted Root result before claiming GREEN.

## Plan closeout destinations

- Durable decisions: owning AUD10 design paragraph.
- Remaining issues: prior-v5 source-map-row continuity boundary.
- Verification and output references: preserved preimages, normal Terra receipt and Root's targeted RED/GREEN receipts.
