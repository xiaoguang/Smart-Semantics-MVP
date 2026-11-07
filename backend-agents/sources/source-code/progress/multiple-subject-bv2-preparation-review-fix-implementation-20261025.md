# Bv2 preparation review fix

- Scope: SOURCE_SELECTION Bv2 preparation and Wire pending endpoint admission. Generative product content: none.
- `OntologyUseRequestAssembler.assembleBindingV2` requires the task uses to equal the deduplicated candidate and owner uses, rejects duplicates, preserves the verified selection key and source address in the context, and retains that observation when narrowing pending endpoints. The valid-reference catalog and relationship selection are unchanged.
- `OntologyUseWireContract.Context.from`, `pendingEndpoints`, and `fixedBindingSource` validate the Bv2 SOURCE context and limit pending observation admission to its exact typed address. Existing pending validation requires an actual LOCAL prerequisite record, a non-valid reference, and diagnostic codes.
- Before files match `before/multiple-subject-bv2-preparation-review-fix/manifest.json` in the plan workspace.
- SHA-256: assembler `4ce19056962ae6efc77dd5309e01bae060e86d1fc1bdf178217f63ad12271ba6`; wire `8c9c239bba75e4d47a87a7f17c942805d876554d547b317658212e6568bc3d64`.
- No tests, build, model, agent, or runner invoked. Parent owns serial verification of the two new cases, original five B request cases, six B consumer cases and R controls, followed by independent review. Behavior remains unverified until those checks pass.
