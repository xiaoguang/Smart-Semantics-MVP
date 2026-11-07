# Progress: source-first-remediation-pair-red

## Scope

Luna/xhigh authored the private R2 pair-contract RED suite only. The suite
uses the existing frozen E116 input, the existing `one_item_packet` and
`closed_graph_response` helpers, and the existing v3 factory/validator/AJV
path. It does not invoke the business call, a model, a subagent, network,
source scan, customer build, or full test suite.

## Tests

Added exactly eight tests in
`.workspace/source-first-remediation-20261017/test_adapter_pair.py` covering:

1. complete pair assembly, ordered full priors, side-preserving input and
   readiness;
2. actual prior revalidation versus forged complete status;
3. v1/v2, identity, missing-root, summary, side-snapshot and transport
   fail-closed cases;
4. exact four-domain current-to-prior mappings and source/body/use/condition
   preservation;
5. deterministic five-field catalog membership and separation from input maps;
6. the exact four-field saved validation projection and frozen-wire rejection;
7. pair Schema expansion for correspondences/amendments, typed prior paths,
   and the existing provider-subset guard;
8. a nonempty correspondence plus a complete `readingItemResults` amendment
   using only concrete fixture IDs, with unknown/wrong prior references rejected.

All positive fixture responses are validated before pair assembly. The pair
transport expects `assemble_pair(task_ref, left, right)` and passes its private
`priorInputs` only to the optional pair `build_request` keyword.

## Verification

Command run exactly as scoped:

```text
python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter_pair.py -v > .workspace/source-first-remediation-20261017/pair-contract-red.log 2>&1
```

Result: exit code 1; `Ran 8 tests`; 8 assertion failures and 0 errors. Every
failure is the intended assertion that the new private `assemble_pair` seam is
absent. No setup/import error occurred.

## Handoff

New artifacts are the pair test, its RED log, this progress note, and
`pair-test-lock.json`. `adapter.py`, existing tests and locks, preparations,
attempts, frozen sources, formal Java/resources/config, and the prior E116
materials remain unchanged. No implementation or style refactoring was done.
