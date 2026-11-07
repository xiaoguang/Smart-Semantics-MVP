# Progress: mapper interface hydration regression — tests only

- Status: TESTS_AUTHORED — root-owned targeted verification pending.
- Agent role: TEST AUTHOR ONLY.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P02/G1.
- Scope: only `OntologyDirectedHydrationTest.java` and this progress handoff.
- Generative model or network access: none.

## Completed

- Extended the existing frozen `JavaDeclarationCatalog` / `OntologySourceSupport`
  fixture with a bodyless `InvoiceQuantityMapper` interface, one exact saved
  persistence binding, its aggregate XML statement/include/resource, an unbound
  bodyless method, and a class constructor declaration.
- Added
  `OntologyDirectedHydrationTest#hydratesOnlyExactBodylessInterfaceBindingAndPreservesCandidateMaterial`.
  It exercises direct hydration and `prepareUses` for a selected service method
  whose saved physical calls target the Mapper field.
- The test requires the exact bodyless declaration text with
  `bodyPresent=false` and `recoveryAssociation=CANDIDATE`; it rejects promotion
  of the bodyless method without a saved binding and the class constructor.
- The test requires the exact binding, statement, include dependency, raw XML
  resource, and original `SUM(quantity)` text to survive projector preparation.
  It also requires the recovered Java source unit to remain a candidate and
  does not assert any exact/proven Java call or dispatch claim.

## Expected RED cause

Current production `OntologyEvidenceHydrator.recoverable(...)` requires
`hasBody()`, and `State.methodsByNameAndArity` applies the same filter. Therefore
the exact bodyless interface binding is not selected, and hydration cannot emit
the binding/statement/resource closure. This is the intended input-selection
regression, not an LLM or fixture-data failure.

## Fixture limitation

The test deliberately uses the existing hand-built catalog and frozen reader
builders; it does not run a parser, source scanner, customer repository, model,
network, or new dataflow implementation. The compact source contains both the
existing Mapper cases and the new generic invoice-quantity case so existing
hydration coverage remains intact.

## Verification

| Check | Result |
| --- | --- |
| Scoped instructions and coordination inbox read | PASS |
| Test/build/Maven/full-suite execution | NOT RUN — root owns targeted verification |
| Production edits | NOT RUN |
| Model/network/source scan/customer execution | NOT RUN |
| Commit | NOT RUN |

## Files changed

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyDirectedHydrationTest.java`
- `progress/mapper-interface-hydration-tests.md`

## Root next action

Run the new test selector and directly relevant existing hydration tests. A
failure before the bodyless-binding assertion would indicate a compile or
fixture issue; the intended RED is absence of `TOTAL_QUANTITY` from hydrated
methods under the current body-only gate. Production direction remains
root-owned: permit only an exact saved persistence binding for a `METHOD` whose
catalog owner is an `INTERFACE`; keep unbound bodyless methods and constructors
excluded.
