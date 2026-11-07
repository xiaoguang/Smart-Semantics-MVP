# Ontology refinement final direct regressions — 2026-10-23

## Scope

Luna/xhigh normal regression-test handoff. Only the three assigned test files
were changed; no production code, root documents, shared contracts, model calls,
business execution, or customer material was added.

## Test coverage added

- `OntologyRefinementConfiguredRuntimeTest`
  - A nonempty `ontology-refinement-plan-v1` envelope carries a finite BUILD
    task plus actual-input/source-map recipe derived from the existing frozen
    configured-entry archive. The scripted provider is expected to receive
    exactly one new request, and fresh-JVM inspect/HTML reopen is asserted.
  - Plain task wire and physical source-range drift are asserted to fail before
    any provider request.
- `OntologyRefinementOverlayTest`
  - Source key A is bound to the registered first quote block while the quote
    exists only in physical block B. Exact B alias matching remains a control;
    A must remain `UNREVIEWED` with `SOURCE_EVIDENCE_QUOTE_UNRESOLVED`.
- `OntologyRefinementRendererTest`
  - The actual run-4 background boundary (`l308`) is present in the browser
    administration data, and the generated relation-detail path must resolve
    active or background relations instead of showing not-found.

## RED receipts

All direct runs used the existing `serial_verify.py` lock and immutable
`final-related79-current/classpath.txt`; no Maven or full suite was run.

- `verification/luna-final-regressions-red3-20261023/`: main compile 0,
  test compile 0; both overlay and renderer tests fail on the intended missing
  behavior.
- `verification/luna-configured-material-red-20261023/`: main compile 0,
  test compile 0; the plain/drifted material gate passes with zero provider
  increase. The positive envelope test is rejected by the current runtime with
  `SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID` before queueing, which is the
  current missing envelope/material execution behavior.

## Terra handoff

Implement the approved runtime envelope/material path and frozen Reader checks,
then rerun the owned methods. Preserve old plain-wire zero-provider behavior,
exact source identity/body/continuous-block checks, and one-provider/fresh-JVM
assertions. Independently fix overlay source-key binding and renderer lookup of
background relations. The generated-provider script is local and deterministic;
it does not call a live model.
