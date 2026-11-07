# Ontology refinement normal-speed provider tests

## Scope

T08 provider-boundary test for the new `CodexSubscriptionStructuredProvider.forRefinementMaterials`
factory. This unit owns `OntologyRefinementNormalSpeedProviderTest` and does not edit the existing
provided-materials or legacy provider tests.

## Frozen behavior contract

- The refinement-materials factory uses the existing provided-materials process boundary.
- Its captured command explicitly binds `service_tier="default"` and disables `fast_mode`.
- Existing ChatGPT authentication preflight remains in force, API-key environment variables are
  absent in the child process, and the actual prompt/schema bytes reach the process unchanged.
- The legacy provider factory contracts remain covered by the existing focused tests.

The fake executable records argv, prompt, schema, and the authentication marker only. It returns a
fixed structured JSON response and never invokes a model or reads customer material.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Tests/builds | NOT RUN | Root owns serial verification; no heavy command run by this task |

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/provider/OntologyRefinementNormalSpeedProviderTest.java`
- `progress/ontology-refinement-normal-speed-provider-tests.md`

## Exact expected seam

`CodexSubscriptionStructuredProvider.forRefinementMaterials(CodexSubscriptionProfile)` returns a
provider wired to the existing provided-materials process with explicit normal-speed options.
