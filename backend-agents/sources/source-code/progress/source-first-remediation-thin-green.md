# Progress: source-first-remediation-thin-green

- Status: COMPLETE
- Agent role: implementation
- Model: Terra / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Private R1–R2 thin source-first adapter only; no production migration or model dispatch.
- Owning plan: `docs/plans/evidence-ontology-source-first-remediation.md`
- Approved inputs: Frozen R0 manifests, saved attempt2 prepared snapshots, exact input/response contracts, supplement §§6/10/12/13, and the test-author RED suite.
- Current branch/worktree: shared dirty workspace; unrelated changes are preserved.

## Completed

- Read the scoped `AGENTS.md`, the source-first input/response contracts, supplement §§6/10/12/13, remediation plan, frozen R0 manifests, and all 26 RED tests.
- Confirmed the exact private API and write boundary: only this progress file and `.workspace/source-first-remediation-20261017/` (excluding frozen/test-author/R0 files).
- Confirmed RED evidence: 26 intended assertion failures caused by the absent `adapter.py`.
- Implemented `.workspace/source-first-remediation-20261017/adapter.py` with the frozen five-function API:
  - `project_input` preserves every saved body/material identity and independent use, projects source-first uses/links/reading items, and records bounded SHA-verified page recovery additions separately.
  - `make_schema` produces strict `ontology-response-v3`: fact-anchored stages/exits/ordering, reading-item result coverage, candidate reading-item reverse links, GENERAL handling, and pair-prior namespaces.
  - `validate_result` runs the installed local AJV against a compatibility view of the same v3 schema, then applies exact source/use/quote, coverage, role, definition/endpoint, measure/stage and pair-identity closure checks.
  - `build_request` reports the frozen seven-key metric/readiness contract without truncation, enforcing the 1,048,576 character ingress guard and configured byte guard.
  - `prepare` writes only the six requested immutable private files into a fresh directory, uses the actual fixed source root, and never dispatches a model request.
- Ran the 26-test RED suite to GREEN.
- Prepared immutable zero-model outputs for all five frozen entries: `E116`, `E114`, `E194`, `E225`, and `E316`.
- Verified all old bodies/material identities are retained, all five prepared artifacts are `READY`, prompt blocks contain no fixture entry or procurement names, ten ontology categories remain, and all five schemas compile through the installed AJV (empty data yields only expected data-validation errors).

## Current state

Private R1--R2 thin artifacts are complete. This is not an E116 semantic-model gate, an R3/R4 run, a model call, or a production migration.

## Changed files

- `progress/source-first-remediation-thin-green.md`
- `.workspace/source-first-remediation-20261017/adapter.py`
- `.workspace/source-first-remediation-20261017/green-tests.log`
- `.workspace/source-first-remediation-20261017/{E114,E116,E194,E225,E316}/` (six immutable private artifacts per entry)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter.py -v > .workspace/source-first-remediation-20261017/green-tests.log 2>&1` | GREEN | `Ran 26 tests in 32.450s`, `OK`. |
| private `prepare` invocation for `E116`, then `E114/E194/E225/E316` | PASS | Five new fresh output directories, no model invocation. |
| AJV compile check for all five v3 schemas | PASS | Each compiled; the empty data probe returned expected schema-data errors only. |

## Decisions

- No model/subagent/network/scanner/JDT/customer build/full suite will run.
- The existing failed probe and frozen baseline/R0 materials are read-only.
- E116 has six SHA-verified full-page recovery additions because those saved candidate request pages had no selected source units; source pages already represented by selected units were not automatically inflated.
- The generic prompt is exactly supplement §10's `common + single-entry + output-contract` blocks; its scan found no fixture entry IDs, procurement labels, or HTML.

## Per-entry private sizes

| Entry | Reading items | Recovery additions | Final input MB | Readiness |
| --- | ---: | ---: | ---: | --- |
| E114 | 43 | 0 | 0.413828 | READY |
| E116 | 54 | 6 | 0.624946 | READY |
| E194 | 1 | 0 | 0.079727 | READY |
| E225 | 13 | 6 | 0.220763 | READY |
| E316 | 1 | 0 | 0.096985 | READY |

## Blockers

No implementation blocker. Semantic correctness of a future E116 model response, pair work, full acceptance and production migration remain outside this task and require separate authorization/gates.

## Exact next action

Hand off the immutable private R1--R2 outputs to the root-owned E116 semantic gate; do not run a model or migrate production from this task.

## Resume checks

- Do not edit tests, old probe, frozen source, R0 files, formal production paths, or these fresh outputs.
- A repeated `prepare` on one generated directory rejects rather than overwriting it.

## Plan closeout destinations

- Durable decisions: source-first contracts and remediation plan.
- Remaining issues: root-owned semantic E116 gate, future pair priors/semantic validation, and any later separately authorized production migration.
- Verification and output references: `.workspace/source-first-remediation-20261017/green-tests.log` and the five private entry directories.
