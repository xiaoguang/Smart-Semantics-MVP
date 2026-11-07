# Ontology refinement typed presentation

## Owning plan

`docs/plans/evidence-ontology-two-layer-implementation.md`, T04–T06 typed
integration. Root coordinates integration and all verification.

## Scope and approvals

- Own only the ontology refinement overlay, reading projection, material,
  renderer, business refiner, refinement-v1 prompt resources, and the two
  evidence-ontology presentation documents named in the assigned task.
- The approved two-layer plan authorizes these local production changes. No
  live model, source capture, customer execution, CLI execution, build, test,
  commit, public-contract expansion, or external side effect is authorized.
- Product-content generation: none.

## Current state

- Read the source-scoped rules, current root inbox and the assigned
  design/prompt material. The root inbox has had no updates throughout this
  implementation pass.
- The existing worktree is shared and already dirty outside this ownership;
  unrelated paths will be preserved.
- The root reports a known expected RED at
  `verification/t08-cli-typed-clean-red/results.json` with four typed failures.
  This worker must not run the CLI or represent that state as passing.
- Implemented the public typed overlay and reading-projection seams. The
  overlay verifies exact input basis/scope, retains complete first-layer
  records as unadopted candidates, decodes the saved request schema/input per
  result, preserves valid siblings when an individual record is malformed, and
  treats source-address review independently from adoption/formal admission.
- BUILD schemas now permit answer-local keys and references; fixed PATCH and
  SAME/DIFFERENT references remain menu-bound. Post-response resolution checks
  the actual typed union and isolates only an unresolved link or malformed
  record.
- Persisted refiner results retain the private prepared source map, permitting
  reopened quote location through the existing material locator without adding
  it to model input. The renderer now offers self-contained refined Markdown
  and HTML from the single reading projection.

## Changed paths

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/`:
  `OntologyRefinementOverlay`, `OntologyReadingProjection`,
  `OntologyRefinementMaterial`, `OntologyBusinessRefiner`, and
  `OntologyCatalogRenderer`.
- `src/main/resources/prompts/evidence-ontology/refinement-v1/` and the
  assigned evidence-ontology prompt/graph-view documents.

## Checks and next action

- No tests, build, CLI, model invocation, formatter, or commit has been run,
  per task lease. The implementation has only received source-level review;
  root owns compilation, the existing direct suites, the known RED ledger,
  CLI verification, and browser checks.
- Next: root should integrate these owned paths with T07 publication/reader
  work, then run the leased serial verification. Any follow-up here must first
  reread the root coordination inbox.
