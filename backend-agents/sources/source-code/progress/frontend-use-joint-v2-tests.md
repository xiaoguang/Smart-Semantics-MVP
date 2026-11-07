# Frontend-use joint verification v2 direct tests

This work unit adds only the v2 RED contract at
`.workspace/frontend-use-joint-verification-v2-20261018/test_frontend_use_joint_v2.py`.
It does not edit the v1 adapter, v1 requests, v1 answers, v1 diagnostics, or
the frozen source capture. The test imports v1 only as an immutable fixture
provider.

The expected v2 adapter is a separate `adapter.py` exposing `V1`,
`current_candidates(inspection, use_ref)`, `build_request(corpus, task,
priors)`, `evaluate(packet, raw_bytes)`, `reopen(directory)`, and
`replay(directory)`. `V1` must remain the original adapter surface.

The eight focused tests cover the v2 boundaries: the real v1 U1 answer stays
`usableForJoint=false` while a unique `CURRENT` plus
`BUSINESS_ENTITY` candidate is projected as `PENDING_SOURCE_VERIFICATION`;
invalid v1 primary lists are allowed into the v2 request only when their raw
JSON, Schema-valid content, and exact v1 diagnostics are retained; no-CURRENT
uses block the joint request; pending candidates cannot enter a SAME_TYPE
handoff; an invalid entity-check citation cascades to source matches,
reference relations, business handoffs, and calculation assessments; every
fixed candidate ID needs exactly one entity check; the second round cannot add
or overwrite entities; and the joint directory contains only CURRENT business
candidates while saved source bodies remain byte-exact.

The v2 schema contract used by these tests names the fixed candidate map
`data.entityCheckCandidates`, and each answer uses `entityChecks` entries with
`entityRef`, `status` (`CONFIRMED`, `REJECTED`, or `UNRESOLVED`), `reason`, and
separate unique contiguous evidence. The v1 `primaryEntityRefs` list is not
used as the v2 candidate admission gate. Schema-invalid second-round output
must leave `derived=None`; the tests do not accept a fabricated empty derived
state.

The direct file contains ten tests, all PASS after the minimal source-match
dependency correction (root independently observed 13.714 seconds). The added
negative fixture previously demonstrated real RED: invalid or UNRESOLVED
source matches let cross-entity additions and source-prior-measure metrics
survive. The corrected adapter isolates them while preserving current-only
properties. A private J48 replay fixture uses the real frozen U9/U6 answer
bytes and verifies exact request/Schema/consumer replay plus tamper rejection.
Test fixtures stay temporary and never enter business/. No provider, model,
scanner or full suite is called by this test file. Actual business execution
and semantic outcomes belong to the separate verification report; these ten
tests do not claim semantic acceptance.
