# Source-owned facts experimental adapter — implementation

## Scope

- Authorized private experiment only: `.workspace/source-owned-facts-20261017/owned_adapter.py`.
- No generative-model, network, business-model, or customer-build invocation is planned.
- Locked tests, frozen flow adapter, historical V5 adapter, raw inputs, prompts, orchestration, and production modules are read-only.

## Initial state

- `git status --short` was inspected before this file was created. The worktree contains extensive pre-existing user changes outside this experiment; they are preserved.
- Implementation will reuse the frozen flow adapter through `importlib`, as required.

## Verification

- Ran only `python -m unittest discover -s .workspace/source-owned-facts-20261017 -p test_owned_adapter.py -v`.
- Result after implementation: 9 passing; 3 harness errors before an owned-adapter assertion.
  The locked test loads `test_flow_adapter.py` as `BASE`, then accesses
  `BASE.PARENT_REF` and `BASE.SOURCE_REF`.  That module declares neither;
  those constants exist only in the separate V5 core helper.  The errors occur
  at test lines 381, 435 and 327 respectively, before the target operation
  under test runs.  The actual locked-test SHA is the audit's corrected SHA
  (`2a700fc99647ca47ed13dba4addb3ed3876444fede31aff024b09e074520a9d7`).
- The implemented pair validation path is green: it converts only the frozen
  validation packet, maps prior source bodies through the old-to-current use
  map, preserves new raw first-round responses, and rejects prior program
  source-fact amendments.

## Files changed

- `.workspace/source-owned-facts-20261017/owned_adapter.py` (ignored private
  experiment file): source directory, new/legacy Schema transforms,
  mechanical validation views, address map, strict save/reopen, pair assembly
  and validation-packet conversion.
- This progress handoff only. No production source, prompt, frozen raw input,
  old adapter, or locked test was changed.
