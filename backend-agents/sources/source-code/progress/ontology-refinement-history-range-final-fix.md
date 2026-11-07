# Ontology Refinement History Range Final Fix

## Scope and status

Completed the narrow T04 repair in `OntologyRefinementHistory.java`. No model,
network, JDT, API, customer execution, public-contract, or frozen-input mutation
occurred. V6 remains immutable; this note records only the read-only replay receipt.

## Repairs

1. `textSHA` and `textBytes` now validate the exact extracted UTF-8 source range,
   while `fileSHA` and `manifestBlobRef` remain whole-file checks.
2. The source-range extractor retains the selected end line's original LF byte; it
   does not normalize CRLF or any other source bytes.
3. Relation-card presentation is deferred until all four semantic stages and their
   strict result comparisons complete. The latest verified card per relation may
   fill only missing `connections`, `constraints`, `actions`, and `outcomes`;
   it never overwrites raw meanings or existing stage fields. An unverified card
   never writes business fields and causes a final downgrade only when no verified
   card for that relation exists.

## Direct regression receipt

Compiled current production and the direct five-test class against the immutable
helper classpath:

` .workspace/ontology-two-layer-implementation-20261023/development/t04-history-range-final-fix/verification-range-green-20261023d`

`OntologyRefinementHistoryTest`: 5 tests, 5 passed, 0 failed, 0 container failures.
The receipt is `results.json` in that directory. The current production classes are
in its `main/` directory; its classpath is the immutable
`verification/t04-history-real-chain-green-1/classpath.txt`.

## V6 four-stage actual replay receipt

- Java: `/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home/bin/java`
- Manifest: `frozen-history/history-manifest-v6.json`
  (`cd2e2940deb58f914a9d6a6d6f378186a8e866f542218855078724499ed3b2cd`)
- Input: 686 fixed verified source documents; `businessProviderCalls=0`.
- Stages: `RELATION` 14 operations, `RELATION` 136, `FACET` 627, `FACET` 36.
  `HISTORY_STAGE_RESULT_DIVERGENCE=0` and `HISTORY_PRIOR_STAGE_DIVERGENCE=0`.
- Result: 79 objects, 199 relations, 202 rules, 124 actions, 182 measures,
  46 metrics, 149 dimensions, 2,698 issues, 61 isolated, 475 quarantined,
  and 212 raw artifacts.
- The 15 post-replay `HISTORY_EXISTING_REF_UNRESOLVED` issues are object keys
  `o81`, `o116`, `o143`, `o144`, `o145`, `o305`, `o343`, `o345`, `o346`,
  `o350`, `o351`, `o352`, `o353`, `o358`, and `o382`.
- Output: `verification/history-actual-v6-range-fix/history-actual-v6-range-fix.json`
  (`9b308e8cdbf287f53dccd19748459d7fb77d6344cdf2d8c7ebd2f873dcff7c84`)
  and its `.report.json`
  (`e13ae553ee2cea0977ff48a6792c2111eae58d19a9bfd49e632af4ef9fa398eb`).

The V7 fifth correction stage was explicitly excluded from this lease and remains
for root's follow-up.
