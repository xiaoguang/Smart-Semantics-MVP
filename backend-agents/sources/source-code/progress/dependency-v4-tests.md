# Progress: dependency reading v4 direct tests

- Status: RED adapter import recorded; direct contracts drafted; awaiting root adapter.
- Agent role: direct-test author.
- Scope: `.workspace/dependency-reading-v4-20261018/test_dependency_reading.py` and this progress note only. No adapter, business code, model, network, scanner, build, or database work.
- Inputs read: `AGENTS.md`, `docs/modules/evidence-ontology/dependency-reading-v4-experiment-20261018.md`, and the frozen v4 prompt contract.

## Initial RED

The first minimal import/API contract was run serially from
`backend-agents/sources/source-code/`:

```text
python3 .workspace/dependency-reading-v4-20261018/test_dependency_reading.py -v
```

Result: one test ran and failed at the intended boundary:

```text
AssertionError: False is not true : RED: missing private adapter .workspace/dependency-reading-v4-20261018/adapter.py
```

`python3 -m unittest .workspace/...` was not used afterward because the
hyphenated private directory is not an importable Python module path and gives
`ValueError: Empty module name`.

## Direct contract coverage drafted

- XML write catalog emits exact dynamic INSERT/UPDATE column/property pairs,
  excludes SELECT read conditions, rejects condition/value mismatches, and
  never cross-validates different fields. The focused regression also rejects
  expression-valued UPDATEs, nested dynamic `<set>/<choose>`, and reordered
  INSERT conditions.
- The computation plan retains real status/detail aggregate text and method
  query references as lexical candidates, without upgrading them to confirmed
  business dependencies. Only complete executable method bodies with matching
  SQL identity names enter the candidate list; comment-only/non-method text is
  excluded.
- R packets expose the fixed wire keys and full-input capacity measurement;
  current details contain no free `entityRef` and require CURRENT-page
  evidence; reference persistence cannot be proven by a read condition or a
  different field.
- C results must cover exactly the fixed query/method sourceRef keys; missing
  and extra keys are rejected.
- B packet assembly requires both complete R and shared C raw responses and
  rejects isolated/invalid prerequisites. Raw response assertions recurse over
  exact string values so JSON escaping cannot falsely claim byte reuse.
- `evaluate` returns the five frozen result keys and invalid JSON is never
  usable; reopen/replay require exact packet, schema, response and evaluation
  bytes.

All answer objects in these tests are neutral program fixtures. They are never
sent to a model.

The R neutral fixture selects the program-derived `linkApply`/`link_apply` write
binding and stage-specific source refs (CURRENT page, SOURCE page, request,
resolved Mapper caller, and XML statement). C's positive fixture is intentionally
`UNRESOLVED` with unknown aggregate fields so it does not invent a business
calculation; the computation-plan fixture separately checks real `COUNT`/`SUM`
text and lexical candidates.

The revised test file passes `git diff --check` and Python AST parsing. After
root supplied the private adapter, the direct command was run serially:

```text
python3 .workspace/dependency-reading-v4-20261018/test_dependency_reading.py -v
```

Result: 13 tests ran, 12 passed, and one implementation failure remained.
`write_catalog` incorrectly emitted direct bindings for an expression-valued
UPDATE (`link_apply = #{linkApply} + 1`) and a nested `<set><choose>` UPDATE.
The reordered dynamic INSERT was correctly rejected. No adapter or business
code was changed by this test task.

Root then requested three consumer negatives. The test file now also checks
that R cannot use an XML quote for source selection or a backend-only quote
for the frontend request, that an EVIDENCED C filter or method argument has
its own evidence, and that B rejects legal query/method refs when their pair
is absent from C's actual call pairs. The B fixture is schema-shaped and
neutral; it asserts only the pair diagnostic.

The latest serial run was:

```text
python3 .workspace/dependency-reading-v4-20261018/test_dependency_reading.py -v
```

Result: 16 tests ran, 13 passed, and three implementation REDs remained:

- R emitted `WRONG_SOURCE_OBSERVATION` but did not emit the required
  `REQUEST_FRONTEND_EVIDENCE_REQUIRED` for the backend-only request quote.
- C accepted EVIDENCED child data with empty evidence and emitted no
  `MISSING_REQUIRED_EVIDENCE`.
- B emitted no `CALCULATION_PAIR_REQUIRED` for the legal-but-unpaired
  quantity refs; unrelated neutral calculation diagnostics were present.

No adapter, business code, prompt, freeze artifact, model, or network work
was performed.

## Next action

Root adds the private adapter, then runs this single test file serially and
adapts only the agreed final schema details if an API mismatch is found.
