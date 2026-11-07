# R2-V4A core test authoring handoff

Date: 2026-10-17
Owner: Luna/xhigh, repository-designated test author
Status: RED suite authored; NOT_RUN by author

## Scope and source boundary

The full response-v4 design was read before authoring. This handoff covers the
private `SINGLE_ENTRY` core only: saved `ontology-source-first-input-v2`, a
saved immutable v1 Schema template, the four requested V4 APIs, and the
private `_provider_schema_errors` provider-subset check. `ENTRY_PAIR` is an
explicit fail-closed boundary for the next unit.

The new test module builds its business-shaped values from neutral authored
packets, candidates, definitions, evidence, relations, stages and measures.
It does not use a historic business/model response as a fixture. The E116
input is read only for its exact 54 reading-item IDs, generated-Schema
coverage, provider-subset checks and frozen digest sentinels. The historic raw
answer is recorded only as a protected hash in `core-test-lock.json` and is
not loaded by the tests.

## Authored coverage

`test_v4_core.py` contains 29 direct unittest methods covering:

- exact closed keyed reading-item coverage, order independence, missing/extra/
  case keys, strict duplicate/equivalent escaped keys, trailing tokens and
  non-object JSON;
- the closed root and nine-category ontology shape, six disjoint candidate
  decisions, complete 14-field inline definitions, typed references, duplicate
  IDs, same-name non-merging, CURRENT/SOURCE role preservation, GENERAL
  protection, UNKNOWN/EXCLUDE/UNRESOLVED, and explicit same-role MERGE chains;
- bad reference scopes, broken merge chains, relation endpoint closure,
  non-manufactured relations, nine-category `readingItemRefs`, excluded-item
  active definitions, continuous evidence/material/use checks, and a valid
  neutral measure followed by a mismatched operand and stage-context mutation;
- exact eight-field private projection, response immutability, null projection
  on invalid input, E116's 54-key generated Schema, provider compatibility,
  complex measure/expression/stage/quantity fields, and exact generic
  common+single+output instruction assembly.

The assertions prefer structural rejection and category tokens where useful;
they do not depend on diagnostic prose or error ordering. No pair assembly,
amendment, save/reopen, formal runtime migration, model call, scanner, JDT,
customer source/build, dependency resolution or network operation is included.

## Implementation handoff

The target path is intentionally still absent at authoring time:

`.workspace/source-first-remediation-20261017/response-v4/adapter_v4.py`

Root must run only this new file, serially, and observe assertion-level RED
from the loader before Terra writes the implementation. The lock records
`NOT_RUN`; this author did not invoke the adapter or tests.

## Files written by this task

- `.workspace/source-first-remediation-20261017/response-v4/test_v4_core.py`
- `.workspace/source-first-remediation-20261017/response-v4/core-test-lock.json`
- `progress/source-first-remediation-response-v4-core-tests.md`

## Remaining test-contract ambiguity

The design specifies the projection's eight field names and typed-ref shapes,
but does not prescribe diagnostic code vocabulary or deterministic array sort
details beyond identity-based ordering. The suite therefore checks field
membership, identities, roles and structural outcomes, while avoiding exact
error prose and implementation-private ordering. Pair transport and the
remaining V4-C19--C23 contracts are intentionally deferred to the subsequent
unit.
