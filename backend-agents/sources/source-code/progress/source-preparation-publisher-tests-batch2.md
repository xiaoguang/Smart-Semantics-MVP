# Source-preparation publisher tests — batch 2

Status: focused Step 3 boundary tests staged for root-owned RED. Canonical-order fixtures are corrected; root owns the next targeted run.

The batch adds direct real-store coverage for five approved boundary groups:

- a complete empty directory remains `NO_ANALYZABLE_TEXT`, while a root-level blocker is `BLOCKED` and has no source-version/registration handle;
- an unresolved unknown child retains `UNKNOWN`, its subtree boundary, and both file/directory refresh/exclude choices; a fully excluded source reopens as `NO_ANALYZABLE_TEXT`;
- fresh typed reopen retains Directory and Git metadata, verified text/media entries, and a refresh entry's inheritance record; archive bytes are reopened from the private capture root;
- accepted bytes that do not match the declared digest and an historical registry missing the v3 preparation policies do not return `SavedSourcePreparation`;
- an interrupted final step install returns no saved report; an altered receipt reference or frozen blob is rejected by fresh reopen.
- missing M1 and M2 receipts are tested independently: the step publication, M3 publisher module, and private source archive must remain reopenable while typed source reopen rejects the broken publication link.
- the same immutable source version can be published under two distinct run/report addresses; fresh reopen must resolve each report's own publication links without overwriting the other.
- rewriting identical M1/M2 publication links is idempotent; a conflicting valid-shaped M1 receipt reference is rejected and the original link-file bytes remain unchanged.

The initial strict historical v2 tests remain the coverage for exact three-file v2 publication and byte-preserving reads; this batch does not alter those fixtures.

`PreparedSourcePublicationTest.reopenTyped` now uses `RunStoreBootstrap.open(storeRoot)` because it reopens a populated store. The new batch test class is separate from that first-batch fixture.

The root-owned run after M1/M2 receipt-link implementation compiled and passed the 10 selected Step 3 tests. Additional tests now cover same-capture/two-run link isolation and idempotent/conflicting publication-link writes; these additions await the next root-owned targeted run. No Maven/build command was run by this test agent.
