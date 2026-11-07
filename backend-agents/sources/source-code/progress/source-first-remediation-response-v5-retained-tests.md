# Response-v5 retained-test R2 handoff

Date: 2026-10-17
Status: TEST AUTHOR complete; implementation handoff is RED-expected and has not been executed.

## Scope and authorization

This handoff records the authorized Luna/xhigh TEST AUTHOR phase only. The
private work root is
`.workspace/source-first-remediation-20261017/response-v5/`. Terra call30 was
complete before this phase. No adapter, production code, core test, design,
input, lock, historical answer, HTML answer, model output, or source artifact
was changed.

Generative-content plan: none. No LLM, provider, source capture, network,
scanner, compilation, or test execution was requested or performed.

## Completed outputs

- Added [test_v5_retained.py](../.workspace/source-first-remediation-20261017/response-v5/test_v5_retained.py), ten focused public-behavior test methods using neutral fixtures only. The helper modules are imported as modules; no existing unittest class, historical response, or HTML answer is used.
- Corrected exactly one pair fixture field in [test_v5_pair.py](../.workspace/source-first-remediation-20261017/response-v5/test_v5_pair.py:623): `valueSummaries[0].quantityRef` now follows the fixture’s actual renamed measure localId. Existing positive, bad-alias-negative, and runtime-contract assertions remain unchanged.
- Added [retained-review-test-lock.json](../.workspace/source-first-remediation-20261017/response-v5/retained-review-test-lock.json), including the exact pair diff, immutable input hashes, protected adapter/core/design hashes, method counts, and no-execution receipt.

## Retained coverage

1. Mature V4 AJV retention: valid V5 response passes `V4.BASE._ajv_validate`; invalid enum, unknown nested field, and missing required field are rejected.
2. Fact context is source-continuous and contains the selected unique quote; null and legitimate context pass, empty/foreign context fail.
3. Complete measures require observation exit fact indices; partial measures retain the static-gap requirement.
4. Condition child/expression binding and quantity comparison left/right quantity plus difference/ratio metric references close over real rows.
5. Processes close process actions/conditions, process-stage actions/conditions/transitions, and do not treat a value stage as a process stage.
6. Metrics close filter/comparison references and require actual measure inputs.
7. Ordering claims use current fact-index fields, typed measure/rule subjects, same-context facts, acyclic sequence edges, opposite-branch separation, and loop boundaries.
8. Unknown/conflict subjects are typed and must resolve by task/category/localId; names are not used as a fallback.
9. Source bindings and value stages retain material/use, execution-context, binding, and applicable-condition closure. `effectLocationRefs` remains retired by the authoritative V3/V4 schema path; no old per-location obligation was recreated.
10. Pair amendment accepts a real prior-measure replacement with the existing typed operation contract and rejects a wrong typed replacement category. No R6 graph closure is claimed.

## Exact fixture and protected hashes

The pair correction is the single added line shown in the lock. The archived
pre-review pair test is unchanged except for that copied target correction:

- pre-review pair test: `b6a17a32763d53d8cb979584e903b42f368493884bc22915b15c330c924ad393`
- corrected pair test: `4add14de5c67d5bf42b47b5513cbf1ceb3425edce1f6a8a5cbbdf01da40efa28`
- old pair lock archived/current: `c5d4fbeb1770b025c33c8e06b63c1510221932a66bf7c10c53c8bbfb600e1770`
- retained test: `2642a2dff990ac64a3efce25744b800be3b3b8285cd4e9846030346cffff70ea`
- retained lock: `2896f543057edca96bf2cb387818ad658c94a3ec4db746b6a661eb5e6b0bc5b1`

Protected review inputs remain recorded in the lock: adapter/current and
pre-review adapter `7069cf…a6a7e59`, v5 design `f95748…eda376`, root
counterexamples `1caede…d7d8e8`, core test `a03a23…0be8b2`, core lock
`4856f4…a78fe`, and frozen v1 outcome `91ff49…f888b`.

## Verification boundary

Tests and compilation were deliberately not run. Only read-only inspection,
neutral diff review, method counting, SHA-256, and owned-path review were
performed. The next authorized phase is Root observation of RED followed by
Terra implementation; this handoff does not authorize that implementation.
