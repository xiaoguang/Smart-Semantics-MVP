# Progress: source-distinction scope-binding tests

- Status: AUTHORED_NOT_RUN
- Role: Luna/xhigh test author only
- Scope: three focused contract tests in `.workspace/source-distinction-flow-20261017/test_scope_bindings.py`
- Design source: `docs/modules/evidence-ontology/source-distinction-flow-experiment-20261017.md`
- Test lock: `.workspace/source-distinction-flow-20261017/bindings-test-lock.json`

## Coverage

1. The scoped Schema uses the frozen v5 Schema as an exact base projection,
   adds only the closed `scopeBindings` root field, requires every CURRENT and
   SOURCE scope key, and does not add a READING binding task or mutate inputs.
2. A complete neutral v5 response passes with one valid binding per object
   scope. Missing, extra, wrong-reading, wrong-role, and out-of-range bindings
   fail while the payload without the experiment field remains v5-valid. Null
   bindings remain contract-valid but are not concrete or semantically ready.
3. A reading with two CURRENT observations uses the explicitly selected index,
   permits one canonical typed definition across CURRENT/SOURCE roles, rejects
   a SOURCE binding from another reading, and preserves the scoped Schema and
   raw response through `save_reopen`.

## Verification boundary

The test file and hash receipt were authored without running tests. No RED or
GREEN result is claimed. No model, network, customer tool, JDT, build, or
full-suite command was used, and no old test, adapter, prompt, business file,
or fixture framework was changed.
