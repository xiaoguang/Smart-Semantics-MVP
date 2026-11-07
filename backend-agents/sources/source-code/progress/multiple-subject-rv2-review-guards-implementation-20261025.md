# Rv2 review guard implementation — 2026-10-25

Scope: `OntologyResultValidator.java` explicit reference-v2 validation and the response-contract current facts. Before-image and SHA manifest: `.workspace/ontology-production-remediation-20261025/before/multiple-subject-rv2-review-guards-round-1/`.

- A YES source match used by a binding requires its own nonempty evidence; existing physical quote checks remain. Affected relations and their existing dependent children are isolated.
- A resolved SOURCE reference identity must be an actual current detail identity with its catalog/source-map owner, or a valid prior LOCAL identity with its explicit owner; the owner must be the endpoint opposite `holderSide`. Unresolved slots are untouched.
- A GENERAL binding with `linkAssessment.state=NO_LINK` invalidates its relation and propagates through existing dependencies.

No schema, wire, v1 validation, tests, build, generation, or source access was changed or run in this assignment. The parent owns compilation, direct tests, and independent review; no verification or business correctness is claimed here.
