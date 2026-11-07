# Progress: p08-runtime-real-red-production-fix

- Status: IMPLEMENTED_UNVERIFIED
- Agent role: P08 production correction (Terra/xhigh Fast)
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P08
- Scope: existing P08 outcome/result-set/executor only, plus P08 current facts in the formal Module README
- Approval: `PRODUCTION_EDIT_GRANTED` after the isolated P06/P08 receipt; no new model, customer, network, capture, build, or test action is authorized here

## Current state

- The root-owned isolated result reports 6/9 P08 checks passing and three genuine production REDs: fractional result counts, typed outcome validation reopening, and same-run reopen with equivalent JSON integer representations.
- P09 owns `OntologyUsePublishedOutcome`, canonical publication, ArtifactReader, and storage. This correction must preserve the existing `OntologyUseJobOutcome` constructor and static helpers used there.
- The selected finite reopening policy now accepts exactly two program-emitted validation envelopes: the full P06/P07 report or the smaller local/blocked transport envelope. Both require typed state, a `WITHHELD` admission, and finite P08 metadata; diagnostics retain their existing additional program fields.

## Implemented change

- `OntologyUseRoundResultSet` now requires a nonnegative integral number in the signed-long range for every derived count; decimal nodes cannot pass through `canConvertToLong()`.
- `OntologyUseJobOutcome.fromJson` now validates the finite report/local envelopes, typed core diagnostics, valid `OntologyRecordRef` directories, exact `WITHHELD` admission, exact metadata fields/types, status/request/capture consistency, and prepared-state consistency. It preserves the constructor/static-helper surface P09 uses.
- Same-run prepared and P06/P07 revalidation comparisons now use canonical JSON bytes, so equal JSON integers with different Jackson node representations do not cause `ONTOLOGY_JOB_REOPEN_INVALID` or validation drift. Raw capture still must equal the canonical response and is still revalidated.
- `docs/modules/evidence-ontology/README.md` §4.1 records the intentional two-envelope policy and current P08 facts. No P09 file, validator, report, request factory, schema, prompt, test, Provider, recovery, or pair-discovery route was changed.

## Verification and handoff

- No build, test, model, customer execution, network, capture, or Maven lifecycle was run under this production-edit lease. The root owns the named isolated checks.
- P09 handoff: the private outcome constructor and static helpers are unchanged. P08 now requires full-report or local/blocked validation envelopes; `completeMetadata.serviceTier` remains null because no Provider receipt proves it, while `requestedServiceTier` remains nullable text.

## Next action

- Root may run the isolated P08 selector and review the result. Do not claim GREEN until root records that result.
