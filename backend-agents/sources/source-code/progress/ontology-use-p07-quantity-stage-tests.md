# Progress: P07 finite quantity/formula/stage direct tests

- Status: WRITEONLY COMPLETE — tests and one finite fixture prepared; serial verification is
  intentionally released to root.
- Owner: Fast Luna test lane.
- Started: 2026-10-18.
- Scope: P07 BUSINESS_BINDING quantity, formula, value-stage, and state-effect direct tests only.
- Governing contract: `docs/modules/evidence-ontology/source-first-response-contract.md` §5,
  §10.7, and §10.11; typed entry point
  `OntologyResultValidator.validate(PreparedOntologyUseRequest, ImmutableBytes)`.
- Generative content: none. No model, source, capture, network, or customer-code execution was
  invoked or planned.
- Coordination inbox at handoff: `No updates yet.`

## Completed

- Added one finite BUSINESS_BINDING prepared-request path to the existing P06 fixture. It selects
  the actual P03 manifest task and recursively uses each typed P06 `report.snapshot()` for L/R/C
  prerequisites; it fails with the report JSON if a prerequisite snapshot is unavailable.
- Added a schema-valid neutral BUSINESS_BINDING seed response to P06 fixture support. It contains
  all five families and real prepared source identity after the existing P06 rebinding helper;
  it does not claim semantic validity.
- Added one P07 mutation fixture with no new preparation/source-support framework. It creates two
  same-family baseline/cumulative measures, ordered comparisons, fixed proposal boundaries,
  actual prior-ref helpers, formula/stage mutations, and state-effect mutations.
- Added ten focused direct cases. They cover:
  - five-family membership, baseline/cumulative role ownership, root comparison order, current
    handling and cross-family isolation;
  - compatible physical quantities, fixed SUBTRACT/DIVIDE order, proposal nature, owner refs,
    and preserved zero/null/negative/excess/rounding/unit boundaries;
  - known money-vs-physical incompatibility and UNKNOWN/CONDITIONAL compatibility gates;
  - NOT_APPLICABLE/INSUFFICIENT_EVIDENCE isolation without alternate-field bypass;
  - actual prior formula reference kind and role-order checks plus SUBTRACT/DIVIDE two-operand and
    IDENTITY unary arity checks;
  - CONFIRMED call versus actual prior call/query evidence and candidate non-promotion;
  - measure-owned value stages, context/overwrite identity, local/form binding separation, and
    invalid summary references retained as raw review material;
  - FULL_ALGORITHM coverage-not-verified rejection and PARTIAL_RULE reviewability.
- Every positive/counterexample response is schema-preflighted in the test before typed validation.
  No assertion treats finite structural checks as semantic truth; derived candidates remain
  `CANDIDATE_UNREVIEWED` and semantic review remains pending in the production report contract.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseP06Fixture.java`
  — one package-visible P07 prepared builder, validated prerequisite recursion, and finite B seed.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseP07Fixture.java`
  — one finite response mutation fixture.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP07Test.java`
  — ten P07 direct tests.
- `progress/ontology-use-p07-quantity-stage-tests.md`
  — this durable handoff.

## Verification

- Maven, Surefire, compilation, full suite, source analysis, production calls, model calls, and
  heavy commands were not run. Root owns the serial RED/Terra verification lane.
- Read-only source review only: no production Java and no P06 test class was edited.
- Known compile/runtime dependency: the P06 typed `OntologyUseValidationReport` and overload are
  still Terra-owned in this shared worktree; P07 intentionally references that approved API.
- If a required actual prerequisite category is absent from the P06 report snapshot, the fixture
  throws a precise category-specific assertion rather than manufacturing a valid reference.

## Handoff

Root should compile and run only the P06/P07 direct lane after Terra's report implementation is
available. Any schema or prerequisite failure should be treated as a fixture/API integration issue
first; do not weaken the fixed source identity, typed ref, formula-order, stage-binding, or
semantic-review boundaries to make a positive case pass.
