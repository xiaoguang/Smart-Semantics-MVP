# Ontology business refiner tests

## Scope

This test unit covers the narrow T05 execution seam only. It uses a scripted in-memory
`StructuredModelProvider`, the existing `BoundedModelJobExecutor`, and a temporary
`PrivateModelJobResultStore`; it never calls a live model. Material is prepared through the
typed `OntologyRefinementMaterial.prepareWire` seam and is expected to expose the real
`StructuredModelRequest` through `OntologyRefinementInput.PreparedRead.request()`.

## Frozen behavior contract

- `OntologyBusinessRefiner` is constructed with
  `(StructuredModelProvider, BoundedModelJobExecutor, PrivateModelJobResultStore)`.
- `execute(OntologyRefinementInput, List<OntologyRefinementInput.PreparedRead>)` returns
  `List<OntologyRefinementInput.ReadingResult>`.
- The provider is called with the actual prepared `StructuredModelRequest`; a malformed answer
  is captured in the private journal before response parsing fails.
- Reopening the same completed read reuses its stored outcome without another Provider call.
- Starts share the input plan budget across separate execute invocations, with at most six
  concurrent starts and no implicit review/retry or unknown-start restart.
- A local malformed/invalid result does not erase an independent valid sibling answer.
- A strict response containing one valid object and one invalid object preserves the parsed
  response and the schema diagnostic, marks structure invalid, and does not rewrite the invalid
  object or erase the independent valid result.

The test invokes the new seams reflectively so a missing production seam reports a clear
`AssertionError` RED instead of a compile-time class or method failure. No build or test command
was run while writing this unit.
