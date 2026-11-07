# Source-first response-v4 core review tests

Date: 2026-10-17  
Owner: Luna/xhigh, TEST AUTHOR follow-up  
Status: AUTHORED; NOT_RUN

## Scope

Only the authorized response-v4 test surface was changed:

- `.workspace/source-first-remediation-20261017/response-v4/test_v4_core.py`
- `.workspace/source-first-remediation-20261017/response-v4/test_v4_core_review.py`
- `.workspace/source-first-remediation-20261017/response-v4/test_v4_pair.py`
- `.workspace/source-first-remediation-20261017/response-v4/core-test-lock-v2.json`
- `.workspace/source-first-remediation-20261017/response-v4/pair-test-lock-v3.json`
- `progress/source-first-remediation-response-v4-review-tests.md`

No adapter, old adapter, old lock/archive, design, source/input/schema/raw
artifact, or other progress file was changed. No model, business, network,
scanner, JDT, build, dependency, sub-agent, or test execution occurred.

## Core fixture corrections

The existing 29-method core file retains its assertions and now has these
fixture-only corrections:

1. The all-nine category Schema inspection resolves the closed root's
   `ontology` object before indexing category `properties`.
2. The equivalent escaped-key case uses JSON literal `\u006eeutralKey`, so
   both decoded keys are exactly `neutralKey`; trailing-token, non-object and
   nested duplicate-key cases remain.
3. The measure fixture removes retired `sourceBindings.declarationRef`, adds
   actual packet `measure.readingItemRefs`, and keeps the valid measure and
   wrong-binding assertions.
4. Supported candidate fixtures now receive a minimal real fact and selection
   linked to an actual packet material/use/body. The helper selects the
   candidate's real use when available, so `LEFT_USE_A`/`RIGHT_USE_A` pair
   fixtures remain source-valid. `FACT_NEUTRAL` remains the measure fixture
   fact; no retired field was injected.

The resulting core test file is 29 methods, 49,569 bytes, SHA-256
`f19f0e1e3af99fb314675cc8e52ced7d4de8bfbcfb1a04ec506caca99d6efeed`.

## New focused review coverage

`test_v4_core_review.py` contains 8 methods and imports only fixture/adapter
functions from the core helper module, not its TestCase class:

1. Concrete CURRENT plus GENERAL or unresolved SOURCE is not masked; UNKNOWN
   and OTHER role buckets remain distinct, and unresolved OTHER is not forced
   to be specific.
2. A concrete measure with actual facts and reading membership may be the only
   definition for a MODELED_SPECIFIC reading; no entity candidate is invented.
3. MODELED_SPECIFIC and GENERIC_SUPPORTED require reading facts under the
   retained v3 source guard; UNRESOLVED remains allowed without facts.
4. An unused `MISSING`/`null` source unit is admitted only with an explicit
   gap, while a reading marked as requiring that missing source is blocked.
5. Synthetic 1005 reading IDs retain all keyed required properties, use the
   lexical `$defs/id` fallback over the 1000 enum budget, pass provider
   preflight, and still reject a foreign candidate reading ID in program
   membership validation. The existing 54-item E116 fixture is unchanged.
6. `PARTIAL` requires nonempty `staticGaps`; `COMPLETE` and `runtimeUnknowns`
   remain separate.
7. Unknown/conflict typed subject references resolve by exact current
   task/category/localId identity and reject foreign task, category, or ID.
8. A same-context quantity ordering is valid, cross-context `SEQUENCE` and a
   cycle are rejected, and nested process-stage IDs remain distinct from the
   top-level `valueStages` namespace.

The review file is 8 methods, 17,693 bytes, SHA-256
`2fd17c0f0f5638e6b0d538e5dec64d237e6455123814f316a734e8b1a46f0651`.

## Pair handoff and retained discrepancies

The pair test has 13 methods and no behavior change. Its one frozen core SHA
sentinel now points to the corrected core hash; this changes the pair test
file hash to `b77e11c812e486ba18be19820deae6500c734ddf0b0d4d07bacc0bdea8c01d71`
(30,237 bytes). `pair-test-lock-v3.json` records the old v2 hashes and archive
paths, the core fixture corrections, the eight review cases, and the deferred
pair work.

The archived direct receipt remains the only execution evidence: the initial
core implementation run reported 26/29 green with the three known fixture
failures/errors. This task did not rerun it. Static code reading shows current
`adapter_v4.py` visibly contains typed unknown/conflict subject checks,
ordering context/cycle checks, and process-stage/value-stage scope checks;
that is not a passing-test claim. The retained source fact guard, measure-only
specific disposition, optional missing-source admission, and large reading-ID
Schema fallback still require root's serial RED review.

Pair effective dependency redirects/quarantine/closure/isolation/publication
remain deferred, as does C23 raw/canonical/projection storage and reopen.
No business semantic result, implementation success, or production readiness
is claimed.

## Final paths and counts

```text
.workspace/source-first-remediation-20261017/response-v4/test_v4_core.py          29 methods
.workspace/source-first-remediation-20261017/response-v4/test_v4_core_review.py   8 methods
.workspace/source-first-remediation-20261017/response-v4/test_v4_pair.py         13 methods
.workspace/source-first-remediation-20261017/response-v4/core-test-lock-v2.json  new
.workspace/source-first-remediation-20261017/response-v4/pair-test-lock-v3.json  new
progress/source-first-remediation-response-v4-review-tests.md                     this handoff
```

Root owns the next action: run only the targeted core and review files
serially, record actual RED/GREEN behavior, and decide any implementation
follow-up without treating this authoring handoff as verification.
