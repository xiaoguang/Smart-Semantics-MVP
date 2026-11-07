# Source-first thin-correction — 2026-10-17

## Scope and authority

- **Input:** the frozen R0 entries `E114`, `E116`, `E194`, `E225`, and `E316`; the current source-first input/response contracts and supplement; immutable saved program projection and full singleton manifest.
- **Processing:** only `.workspace/source-first-remediation-20261017/adapter.py` was changed.  The work restored saved connections and added deterministic projection/validation checks; it did not run a model, a subagent, a network client, a scanner/JDT, or a customer build.
- **Output:** private, immutable `prepared-03/<entry>/` input artifacts.  They have `modelInvocation: "NOT_RUN"`; they are not a business response, formal candidate, or R6 migration.
- **Actual consumers:** none.  No business call was made or authorized by these artifacts.

## Corrected adapter behavior

- Restored saved Java call links and non-empty actual/formal bindings without breadth-first expansion.  `E116` retains 195 selected calls and 51 bindings; it also retains 18 XML-dependency links and 14 saved page/request links.
- Page/request items are keyed by saved `pagePath + instanceKey + requestId`; an unresolved URL remains `UNRESOLVED_REQUEST` with `toUseRef: null`.  Conditions retain their original expression/TRUE-or-FALSE branch and use carrier or a concrete affected gap.
- Source identities now use saved Java signatures, XML declaration identities, and frontend function/template ranges.  Candidate state is preserved rather than defaulted to `LOCATED`; model-visible use/context/task references are short aliases with private reversible mappings.
- Concrete saved-call gaps retain caller material, expression, resolution, candidate hint, and reason.  Receipts retain selected-connection counts, independent-use/link mappings, source/material fidelity, per-section sizes, and non-overlapping recovery increments.
- The v3 response schema/validator now closes candidate, assessment, relation, ontology, condition, expression, process-stage, measure/metric/comparison, summary, unknown/conflict, and ordering references.  A prior measure/rule may be an ordering subject only when it is a real prior record and a current amendment targets it.

## Prepared artifacts and verification

`prepared-02` was created before the final closure addition and is preserved unchanged.  The final adapter was therefore prepared into the new `prepared-03` directories, never overwriting an earlier set.

| Entry | Items | Gaps | Recovery request delta (B) | Ready |
| --- | ---: | ---: | ---: | --- |
| E114 | 44 | 139 | 0 | yes |
| E116 | 54 | 109 | 106,026 | yes |
| E194 | 1 | 22 | 0 | yes |
| E225 | 13 | 56 | 89,473 | yes |
| E316 | 1 | 49 | 0 | yes |

For all five final artifacts, the verification log confirms: the six expected private files only; full Schema compilation through the installed AJV; empty missing-reading-item lists; `NOT_RUN`; preservation of all original bodies and material identities; recovery increments that reconcile to the final-vs-baseline request delta; and nonempty subject references on saved `NO_MATCHING` gaps.  The full per-section byte accounting is in `correction-prepared-03-verification.log`.

## Test result

The required command was run twice, with its original requested log retained and a final-rerun log after the last closure correction:

```text
python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p 'test_adapter*.py' -v
```

- Review regressions: 13/13 pass.
- Combined result: 38/39 pass, 1 failure.
- The only failure is the read-only original `test_candidate_measure_type_and_phase_refs_close`.  Its `closed_graph_response` fixture supplies `operator: "ADD"` with zero operands.  The normative T07 arity rule and the new review regression require `ADD` to have at least two operands, and the validator correctly returns `EXPRESSION_ARITY` for `measures.Q_FIXTURE`.

This is a fixture/spec contradiction for Luna correction: make that shared positive fixture contain two valid operands (as the review fixture already does), or mark it as an expected invalid-arity case.  The test was not modified and the validator was not weakened.

## Remaining gates

1. **Pair dispatch remains pending, not bypassed.**  The contract requires each full v3 prior response to carry a validation status, but does not define a serialized field/shape for that status.  The adapter derives its prior catalog only from real full prior records and supports amendment-gated prior ordering subjects, but no pair artifact or business call was prepared.  A precise validation-status wire must be specified before pair dispatch can be accepted.
2. The failing legacy fixture must be corrected before this can be reported as a fully green test suite.
3. No business/model call, selection, freeze, package, formal migration, or downstream activation has occurred.
