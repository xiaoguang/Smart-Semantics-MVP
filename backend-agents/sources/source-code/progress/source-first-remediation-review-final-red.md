# Progress: source-first-remediation-review-final-red

- Status: COMPLETE — final review RED artifacts authored; runtime verification
  intentionally not run by this test author.
- Agent role: Luna / xhigh test author.
- Scope: three focused Python adapter regressions and one private generated Java
  probe generator. No production implementation is included.
- Model/content generation: none.

## New artifacts

- `.workspace/source-first-remediation-20261017/test_adapter_review_final.py`
  contains exactly three test methods and imports only existing helper
  functions from `test_adapter.py`; it does not import that module's test
  class.
- `.workspace/source-first-remediation-20261017/generate_abstract_mapper_test.py`
  reads the committed `OntologyDirectedHydrationTest.java` fixture and writes
  only a fresh `AbstractMapperHydrationProbe.java` into a caller-supplied
  private directory. It refuses ambiguous source anchors and refuses to
  overwrite an existing generated file.
- `.workspace/source-first-remediation-20261017/review-final-test-lock.json`
  records the new-artifact hashes and the unchanged hashes/counts for the
  existing 58 active Python test methods.

## Regression cases

1. A baseline-valid relation maps a SOURCE candidate to typed
   `objectTypes/O1`; changing only its final typed definition to
   `properties/O1` while removing the obsolete object backlink must produce
   only `RELATION_ENDPOINT_CLOSURE`. The same method also checks that a
   `MERGED` candidate follows `mergeIntoCandidateRef` to the concrete final
   object type and remains valid.
2. A tiny valid pair with one optional `sourceUnit` cloned from the exact
   input shape, changed only to `availability=MISSING` and `bodyRef=null`,
   assembles, preserves the private prior input and null/state, and is
   dispatch-ready. A mandatory `MISSING_REQUIRED_SOURCE` reading item remains
   rejected.
3. A non-`MISSING` `DECLARATION_ONLY` source unit with `bodyRef=null` remains
   rejected.

## Abstract mapper probe

The generator performs strict text transformations only: it renames the class,
changes both exact count-body occurrences to `int count();`, sets catalog and
entry `bodyPresent` consistently from `hasBody()`, and adds exactly the
`mapped` and `unmapped` main cases. Both cases use a `remaining()` entry,
exactly one COUNT call, and `withPersistence=false`; only the source-support
argument differs. The mapped case requires the abstract declaration, selected
statement, include and `COUNT(*)`, candidate association, and no full-file
marker. The unmapped case requires no abstract recovery, statement, include,
or full-file fallback.

## Verification boundary

- Not run: Python tests, Java compilation, Java probe, Maven, customer build,
  JDT, model/subagent, network, source scan, and full suite.
- Per user instruction, root owns serial execution and any private Hydrator
  copy/fix. Existing adapter, existing tests, frozen source/docs/Java, stored
  artifacts, and model inputs were not edited.

