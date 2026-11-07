# P02B bounded frontend projection tests

- Status: COMPLETE
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Date: 2026-10-18
- Scope: the bounded `NodeFrontendSyntaxTool.project` / `PROJECT_SOURCE` contract only.
- Production and P02A ontology-material files were read-only.

## Authored files

- `src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendSourceProjectionTest.java`
- `tools/frontend-syntax-helper/src/test/js/frontend-source-projection-contract.test.cjs`
- this progress handoff

No other test, fixture, production, documentation, shared-contract, customer-source, or
generated file was changed. No model-backed content generation is planned: none.

## Coverage

Java selectors:

- `FrontendSourceProjectionTest#actualHelperProjectsOnlyRequestedVerifiedSliceAndKeepsUtf16SourceBounds`
- `FrontendSourceProjectionTest#rejectsInvalidProjectInputsBeforeSpawnAndReusesTimeoutAndStdoutBounds`
- `FrontendSourceProjectionTest#rejectsClosedResponseProtocolAndRetainsValidSiblingUnsupportedEntries`

The first uses the fixed helper and one requested verified slice, checks the file SHA/range
boundary, exact body SHA, CRLF/non-BMP UTF-16 mapping, unselected-source isolation, and a
would-be filesystem-write string that is never executed. The second checks pre-spawn rejection
for wrong SHA, invalid range, duplicate body reference, and a serialized request over 2 MiB;
the same test also covers the existing timeout and stdout limits with small fake helpers. The
third checks wrong/missing/duplicate/unknown response bodies, wrong digest, overlapping/missing/
invalid spans, strict duplicate keys and unknown fields, plus valid sibling bodies with their
unsupported entries. Immutable lists and scalar JSON are checked in the valid-response path.

Node selectors:

- `extracts only bounded literal assignments for the owning lexical object`
- `maps full Vue and method or anonymous-method fragments without wrapper offsets`
- `moves only AST-proved static decoration while retaining business and dynamic source`
- `rejects projection protocol deviations instead of routing them to legacy scan`

The Node tests invoke only the fixed helper through `spawnSync` with inline bodies. They do not
invoke the legacy scan operation, customer code, a model, a network, or a parser created by the
tests.

## Verification boundary

No Maven, Java test, Node test, build, helper run, customer tool, model, sub-agent, network, or
commit was run by this task. The current tree was inspected before authoring and did not yet
contain `FrontendSourceProjection` or `NodeFrontendSyntaxTool.project`; therefore the expected
initial Java result is compile-RED for the missing frozen API. The current helper only accepts
the legacy scan request, so the Node selectors are expected to be runtime-RED until
`PROJECT_SOURCE` is implemented. The expected post-API assertion RED, if any, must be obtained
by the root owner through the exact selectors above. This handoff does not claim execution
results.

## Handoff

Root owns production implementation, any design synchronization, and serial Java/Node
verification. Terra's P02A files remain read-only for this task. The tests intentionally require
the closed v1 projection request/response, exact body identity set, scalar values, immutable DTO
lists, source-relative UTF-16 spans, and no fallback to the old scan protocol.
