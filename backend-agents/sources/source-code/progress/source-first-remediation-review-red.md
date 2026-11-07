# Progress: source-first-remediation-review-red

- Status: COMPLETE — true RED review suite recorded
- Agent role: Luna / xhigh test author
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: direct R1/R2 review regressions for the private source-first adapter
- Normative contracts: `docs/modules/evidence-ontology/source-first-input-contract.md` and `source-first-response-contract.md`

## Completed

- Read the source-scoped instructions, the exact input/response contract sections needed for R1/R2, the existing `.workspace/source-first-remediation-20261017/test_adapter.py` helpers, and the relevant `adapter.py` projection/validation sections.
- Added 13 independent unittest regressions in `.workspace/source-first-remediation-20261017/test_adapter_review.py`.
- Imported the existing frozen-snapshot, schema-fixture, and module-loader helpers without subclassing the original 26-test `TestCase`.
- Used the fixed source root for positive recovery and a temporary output directory for `prepare`; the old Luna packet was loaded only as a saved program projection for mechanical comparison. No old response or HTML was loaded into input.
- Kept response mutations schema-shaped and baseline-valid before each requested closure/arity/PARTIAL mutation.

## Review coverage

- Recovered `PurchaseApplyModal.vue` page and same saved request branch association, while retaining `UNRESOLVED_REQUEST`.
- All 195 saved `JAVA_CALL` edges and all 51 nonempty positional-binding cases, normalized through source material refs.
- All 18 saved `XML_DEPENDENCY` edges, XML namespace/statement/resultMap/include identities, and distinct same-file frontend function identities for `R284`/`R285`.
- Concrete saved unresolved/conflict expressions and statuses, plus `NO_MATCHING_REPOSITORY_CANDIDATE` subject closure instead of an empty list/count-only detail.
- `this.model.id` TRUE/FALSE condition carriers and explicit-gap behavior for null carriers.
- Short model-visible `taskRef`/`useRef`/`executionContext` values with private receipt provenance and no source-body hash scan.
- Recovery delta attribution, per-section accounting, packet-total reconciliation, and independent use/link fidelity evidence.
- Candidate-to-reading-item reverse role closure for `UNRESOLVED` items.
- Generic object/property/metric/condition ID closure beyond schema `idList` acceptance.
- Typed `orderingClaims` fact/guard/context/self-cycle closure.
- Normative arithmetic arity (`DIVIDE` binary and `SUM` unary mutations) and `PARTIAL` static-gap requirement.

## Verification

Command run, and only this targeted discovery was run:

```text
python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter_review.py -v > .workspace/source-first-remediation-20261017/red-review-tests.log 2>&1
```

Result:

| Tests | Failures | Errors | Duration | Status |
| ---: | ---: | ---: | ---: | --- |
| 13 | 13 | 0 | 12.727s | RED |

All failures are assertion-level RED signals from the implemented adapter; there were no import or fixture-setup errors. The complete captured output is [red-review-tests.log](../.workspace/source-first-remediation-20261017/red-review-tests.log).

## Changed files

- `.workspace/source-first-remediation-20261017/test_adapter_review.py`
- `.workspace/source-first-remediation-20261017/red-review-tests.log`
- `progress/source-first-remediation-review-red.md`

No implementation, existing `test_adapter.py`, old experiment, prepared artifact, source scanner, customer build, live model/subagent call, or repository test suite was run or changed. No API was changed and no assertion was weakened.

## Handoff

The review suite is intentionally left RED for the approved R0–R7 implementation work. The next implementation task must make the 13 targeted tests pass without modifying their frozen inputs, reducing the assertions, promoting unresolved HTTP candidates, or treating technical counts as evidence.
