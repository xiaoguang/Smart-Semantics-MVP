# Progress: schema-unique-items-fix

- Status: IMPLEMENTED_AWAITING_ROOT_VERIFICATION
- Agent role: production implementation
- Date: 2026-10-19
- Scope: the two assigned ontology response production classes and the narrow response-contract implementation fact.
- Model generation: none.

## Completed change

- Removed `uniqueItems` from the finite outbound-schema keyword allowlist and stopped adding it to `scopeAssessment.readUseRefs`.
- After the existing networknt schema validation, the shared `OntologyUseResponse.fromParsed` path rejects repeated `scopeAssessment.readUseRefs`. Both transport parsing and canonical reopen use this path; the response is not sorted, normalized, or deduplicated.
- The response kind, `$id`, v1 fields, arrays, and other schema constraints are unchanged. Old schemas remain readable but receive the same local duplicate check.

## Verification

No build, test, model, or provider call was run. Root retains the serial verification and live-diagnostic leases.

## Handoff

Provider-compatible schemas no longer carry the unsupported keyword. Final accepted responses retain uniqueness because the local fixed response contract validates it after schema validation on both parse and reopen, while the same compatible schema is still sent, parsed, and saved.
