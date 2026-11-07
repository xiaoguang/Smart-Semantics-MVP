# P02 XML diamond implementation

## Owning plan

P02 evidence-ontology use implementation: distinguish real XML dependency cycles from completed shared dependencies.

## Scope and approval

The user authorized only `OntologyXmlClosure.java` and this progress record. No model, network, scan, test, build, documentation change outside this record, or commit is authorized.

## Current state

Implemented, pending Root/Luna serial verification. The supplied targeted RED result reported that the diamond `root -> a`, `root -> b`, `b -> a` was incorrectly recorded as `XML_DEPENDENCY_CYCLE`. The existing MaterialPrep real-cycle guard remains represented by the same cycle Gap on active-path back-edges.

## Changed paths

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlClosure.java` — uses iterative DFS enter/completion work items with separate `active` and `completed` key sets.
- `progress/ontology-use-p02-xml-diamond-implementation.md` — this execution record.

## Decision

Use separate finite traversal states: nodes on the active DFS path identify back-edge cycles; completed nodes are deduplicated dependencies without a Gap. Retain existing reference merge/suppression, resolution, resource binding, and piece construction behavior.

## Checks

No checks run here by authorization. Root/Luna owns serial verification; the supplied pre-change result is `25 tests: 24 pass, 1 fail`.

## Blockers

None for the bounded production change.

## Next action

Root/Luna should run the authorized serial P02 XML verification. This implementation makes no GREEN claim.
