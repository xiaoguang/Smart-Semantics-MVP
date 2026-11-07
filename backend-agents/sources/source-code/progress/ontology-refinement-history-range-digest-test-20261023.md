# Progress: T04 history range-digest regression

- Scope: Luna/xhigh test-only regression for the frozen ontology history replay.
- Changed only `OntologyRefinementHistoryTest.java`: added the fifth test and a
  temporary-fixture helper that reads the existing `history-source.java` bytes,
  hashes raw lines 3–5 including the final line feed, adds `textSHA` and
  `textBytes` to both relation/facet audit witnesses, and recomputes both audit
  lineage hashes in the staged manifest. The staged `OntologyRefinementInput`
  is reused unchanged; `fileSHA`, quote, raw source, and baseline business
  fixtures are unchanged.
- Verification: the authorized immutable-snapshot command used
  `serial_verify.py` plus `run_tests_on_snapshot.py` with classpath
  `verification/t04-history-real-chain-green-1/classpath.txt` and only
  `OntologyRefinementHistoryTest`. Result: `testCompile 0`; `5 tests, 4
  passed, 1 failed`. The only failure is the new exact-range test, as expected
  while the frozen production reader compares range fields to whole-file
  values.
- No production compilation, Maven, full suite, model call, customer code, or
  source refresh was run.

