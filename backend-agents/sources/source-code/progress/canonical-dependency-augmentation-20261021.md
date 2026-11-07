# Progress: canonical dependency augmentation

- Status: COMPLETE
- Agent role: thin saved necessaryLinks and referenced source-fact reading helper
- Model: inherited GPT-6 Sol
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: new run-1 CanonicalDependency.java, direct test/receipts, dependency-supplement.md and one main-design end paragraph only
- Owning plan: docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md
- Approved inputs: existing Assembly/Prepared and exact saved task links/facts/units/bodies; zero Provider, source scan or production changes
- Current branch/worktree: shared checkout, unrelated changes preserved

## Completed

- Implemented public augment(assembly,base): forward same-task actual necessaryLinks resolution LOCATED only; unknown/missing targets remain gaps.
- Implemented independent public augmentReferencedFacts(assembly,base): a.ids plus exact typed record closure, original sourceFactKeys to unique same-task sourceFacts actual sourceRef units. No name guessing or call-binding assertion.
- Both append using assembly.addBlock after build; existing source keys/text/content stay stable. Private sources/byte counts refreshed and full actual-edge/fact receipts retained.
- Direct RED/GREEN synthetic tests, including cross-task same-F isolation, missing fact, typed closure, directed edges/cycles/conflict, missing target, source dedup and stable old keys.
- Actual stock check:39 blocks77771B baseline; strict+47 blocks9381B leaves two targetSQLs unreachable; original fact refs F9/F6 plus other actual referenced facts add3 blocks3942B, total89 blocks91094B, both SQLs readable.
- Documented the exact mechanism and remaining EXP-14/EXP-15 scope in dependency-supplement.md; main design final section links it without editing root/exporter code.

## Current state

Parent can place dependency-classes on classpath and call augment then augmentReferencedFacts before downstream projection. Root owns actual new E4 input and stock correction2 calls/verification. Reading existing SQL is not confirmed Java-to-SQL binding.

## Changed files

- run-1/CanonicalDependency.java
- run-1/CanonicalDependencyTest.java
- run-1/dependency-supplement.md
- run-1/dependency-red.txt, dependency-green.txt
- run-1/dependency-facts-red.txt, dependency-facts-green-and-real.txt
- run-1/dependency-stock-strict-and-fact-trial.json and direct material-check receipt
- docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md: one end paragraph linking the supplement
- This progress file.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Java17 direct CanonicalDependencyTest synthetic | RED then GREEN | Forward LOCATED closure; cycles/dedup; missing target and nonlocated gaps; old keys preserved. |
| Java17 direct fact reference tests | RED then GREEN | SameF/task isolation, typed closure, missing-fact gap, stable old source keys/text. |
| Java17 direct saved stock check | GREEN | Strict86 blocks87152B still noS6687/S6727; referenced facts89 blocks91094B contain both; zero Provider. |

## Decisions

No candidate edge promoted to LOCATED. No method-name matching, source parser, full395/globalSQL expansion, utils filtering or production edit. Actual sourceFactKeys are program-side material selectors even when removed from model prose. Fact receipt callBindingClaim is NONE.

## Blockers

None for helper delivery. Broader missing dependency/fact material and business semantics remain explicit pending; production migration is outside scope.

## Exact next action

Parent uses the two public helper calls in newly saved requests only and measures full visible context. Do not overwrite or silently resend old pilot requests.

## Resume checks

Read dependency-supplement.md and root state; test/compiled helper is in dependency-classes, no hot replacement of running root classes.

## Plan closeout destinations

- Durable decisions: run-1/dependency-supplement.md and linked main-design paragraph
- Remaining issues: actual missing edges/candidate binding and all unsolved EXP-14/EXP-15 semantic scope
- Verification/output: direct helper RED/GREEN and actual stock source/fact receipt
