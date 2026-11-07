# Frontend-use direct tests

This work unit contains only the RED contract test and this progress note. It
does not change the Java agent, prompts, provider, or frozen inputs.

The target private adapter is expected at
`.workspace/frontend-use-two-round-20261018/adapter.py` and exposes:

`load_corpus(path)`, `inventory(corpus)`, `project(corpus, use_refs)`,
`build_request(corpus, task, priors=None)`, `schema_for(packet)`,
`evaluate(packet, raw_bytes)`, `reopen(directory)`, and `replay(directory)`.

The direct tests currently cover the offline seam needed before the adapter
exists: a neutral literal-only candidate, `U<root item number>` use identity,
`J<call number>` joint identity, `callRef` handoff identity, exact body
deduplication with aliases, frontend scope isolation, retained source-selection
and backend/supplement bodies, missing-body failure before a provider boundary,
and the frozen E116 conservation capture. The frozen capture must produce 14
uses covering each of its 53 frontend reading items once, plus 9 joints;
`I54` remains the shared backend bundle.

Literal candidate selection is constrained by the saved input: a candidate
must satisfy every common unconditional literal field shared by the current
scope and source binding. Comma-separated values are compared as complete
tokens. A source `status` literal with no current counterpart therefore does
not recall a use. No business-name dictionary or semantic keyword matching is
part of the test fixture.

The actual local Schema is now exercised with a compact neutral answer: one
CURRENT `BUSINESS_ENTITY`, a unique source quote, fixed `callRef` source-role
keys, all ten ontology categories, and matching category dispositions. JOINT
tests require both local raw answers to pass `usableForJoint`; arbitrary byte
markers are rejected as incomplete/invalid first-round results. The original
raw answers and diagnostics must appear in the JOINT sources. The JOINT Schema
has no entity additions, excludes GENERAL entities from its first-round
directory, and rejects an unknown endpoint. A bad property quote is
quarantined while the valid primary remains usable, and unknown formula
operands plus duplicate JSON keys are rejected.

The reopen/replay test writes a completed run with `packet.json`, exact request
and Schema bytes, raw response, final `item.completed` agent event, completed
`run.json`, inspection diagnostics, and hashed `freeze.json`. Reopen and replay
must agree exactly; tampering request, Schema, or saved diagnostics must fail
the frozen verification gate.

The current review RED adds six focused guards. An invalid measure quote must
quarantine a metric that uses that measure, and a DETAIL entity whose parent is
quarantined must stay out of the safe entity directory. JOINT calculation
assessments may cite an accepted first-round metric. Metric identifiers must be
unique and remain in the current task namespace. If a SAME_TYPE source match
has an invalid quote, its reference relations, business handoffs, and
calculation assessments are all quarantined together. Reopen must also reject
tampered `input-canonical.json` or `result-seal.json` even when their individual
freeze entries are rewritten, and must require both `run.json` and
`events.jsonl`.

Running only this direct file currently yields 21 tests with 15 passing and 6
intentional RED failures, one for each guard above. The adapter remains
unchanged; these failures are the implementation handoff to the parent task.
