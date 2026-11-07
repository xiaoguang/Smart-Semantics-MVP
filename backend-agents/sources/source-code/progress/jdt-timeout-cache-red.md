# Progress: JDT timeout-cache RED tests

- Status: RED_COMPLETE
- Scope: direct regression tests for the approved bounded JDT timeout-cache fix.
- Production code: unchanged; this worker writes tests and this handoff only.
- Contract under test: a caller wait timeout does not become a cached final
  failure. The pending request remains one physical request per key; a later
  caller reuses its eventual empty/nonempty success or final remote/protocol
  failure. Private diagnostics distinguish the wait timeout from completion
  cause and elapsed time.
- Test basis: the existing `JdtProjectSessionTest` fake LSP peer, with
  latch-controlled late responses so the regression is deterministic and does
  not use real JDT or sleeps for synchronization.
- Added tests in `JdtProjectSessionTest`:
  - `reusesLateSuccessfulNavigationAfterCallerWaitTimesOutWithoutSendingSecondRpc`
  - `laterCallerAwaitsThePendingNavigationFutureInsteadOfReplayingTimeoutOrResending`
  - `keepsFinalRemoteFailureDistinctFromCallerTimeoutInPrivateNavigationJournal`
- The fake peer holds one definition response behind latches, then releases an
  empty result or a final remote error. Its request/response latches make the
  late completion deterministic; no real JDT, sleeps, Maven downloads,
  customer build or production edit is involved.
- The pending-caller regression starts the second caller while the peer is
  still holding the first response. Both callers must receive independent
  wait-timeout causes; only then does the test release the response and make a
  third call consume the late empty result, while asserting one physical RPC.
- The fake peer's late-response safety waits use a 10-second bounded latch and
  are always released in `finally` cleanup.
- RED verification command (offline, focused tests only):
  `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JdtProjectSessionTest#reusesLateSuccessfulNavigationAfterCallerWaitTimesOutWithoutSendingSecondRpc+laterCallerAwaitsThePendingNavigationFutureInsteadOfReplayingTimeoutOrResending+keepsFinalRemoteFailureDistinctFromCallerTimeoutInPrivateNavigationJournal test`
- Result: test compilation succeeded; 3 tests executed, 2 errors and 1
  assertion failure, all at the intended missing behavior. The two late-success
  tests replayed the cached `JDT_QUERY_FAILED`/`TimeoutException`; the final
  failure test retained only the old `QUERY_EXCHANGE` timeout failure and
  `CACHE_HIT`, with no `WAIT_TIMEOUT` or completion cause/elapsed fields.
- After that RED run, the pending-caller test was tightened to require two
  distinct caller timeout causes before releasing the response. Terra owns the
  next build; this refinement was not rerun here to preserve the single build
  slot.
