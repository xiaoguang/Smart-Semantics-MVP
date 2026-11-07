# Source-first remediation: schema-provider RED tests

Status: COMPLETE; final bounded RED contract recorded before adapter repair.

Scope is limited to the private E116 R3 Provider-rejection regression file
`.workspace/source-first-remediation-20261017/test_adapter_schema_compatibility.py`,
its fresh RED log/lock, and this progress/final handoff. The earlier two-test
type-only RED artifacts remain byte-archived under
`schema-type-contract-v1-archive`; the existing 41-test suite and its locks are
immutable.

Inputs are the frozen E116-r1 packet, instructions, captured rejected Schema,
saved events/run receipt, the fixed source root `fixed-source-8c30ce7`, and
section 4 of `source-first-response-contract.md`. The captured attempt has no
business answer: Provider rejected the Schema before content generation.

The revised contract must preserve exact packet/instruction identity, all
static Schema fields/required lists/small allowed enums/constraints, closed
objects, exact validator domains and coverage. It permits only explicit
primitive scalar types, dynamic-member `$ref` lexical shapes backed by the
existing program validator, reuse of the provided reading-item ID definition,
and a proven disjoint tagged `operand` `oneOf` to `anyOf` representation. It
does not permit blind union conversion, source/prompt/model changes, weaker
business validation, or a knowingly over-budget type-only Schema.

Planned verification is only:

```text
python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter_schema_compatibility.py -v
```

Final result against the current adapter: five discovered tests, five
assertion-level RED findings, zero setup errors, exit code 1. The valid graph
response and dynamic membership mutations passed on the explicit lexical
comparison copy; the generated Schema still fails the required provider-shape
gate. No business/model/network/scanner/full-suite call was used.

Final artifacts: `test_adapter_schema_compatibility.py`,
`schema-provider-red-tests.log`, `schema-provider-test-lock.json`, and
`schema-provider-test-final.txt` under the scoped workspace directory.
