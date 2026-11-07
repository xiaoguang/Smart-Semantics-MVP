# Progress: actual private import receipt probe

- Status: COMPLETE — corrected read-only diagnostic receipt and report generated
- Agent role: T06 follow-up; diagnostic generator only
- Started: 2026-10-23
- Last updated: 2026-10-23
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Scope: Verify the real selected private material from the frozen 395-task scope and write a v2 receipt/report under the plan verification directory. No production code, existing tests, build, model, or customer-source scan was changed or run.

## Inputs and boundary

- Read `baseline/scope-and-reuse-receipt.json` and `baseline/canonical-input-locations.json`.
- Read exactly the 395 descriptor paths listed by the frozen scope receipt; selected records are 342 ordinary plus 48 composite and 5 selected-absent/no-B.
- Read only artifact paths named by those descriptors, and the `receipt.json` adjacent to each direct composite candidate. No directory scan of the 2314-task run was used.
- `sourceBasis` is copied from the real `privateSourceBasis`; the scope fingerprint is the real `selectedTaskRefsCanonicalSha256` from `execution-scope-selected395.json`.

## Outputs

- `.workspace/ontology-two-layer-implementation-20261023/verification/ActualPrivateImportProbe.py`
- `.workspace/ontology-two-layer-implementation-20261023/verification/actual-private-import-receipt-v2.json`
- `.workspace/ontology-two-layer-implementation-20261023/verification/actual-private-import-report.json`

The receipt contains 390 items, including actual full normalized payloads and file metadata for all 342 ordinary and 48 composite items. Every item carries the exact `descriptor.records[].ref` values as `recordDirectory`, the producer's validation JSON as `legacyValidation`, validation metadata when the real file exists, and an actual candidate `normalizedResponse` artifact. The probe does not revalidate or upgrade the recorded admission state. The 390 directories contain 11,824 rows, including 1,759 `associations` rows; all 11,824 payload pointers resolve against their item's actual normalized payload. It contains 48 composite records and all 464 physical parts, preserving each source-local `partId` under its `logicalTaskRef` and each composite's original `selectedPhysicalPartIds` order. The 19 physical parts whose source receipts are `MISSING_SOURCE` or `FAILED` are registered with their source state, `completeAnswer:false`, `rawSchemaValid:false`, and compact `summary`, while `rawResponseArtifact`, `parentAnswerIdentity`, and `candidateArtifact` remain null because no actual files were received. `rawArtifacts` is omitted because no actual raw response text exists for those partial parts; no metadata JSON is presented as a model answer.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 .workspace/ontology-two-layer-implementation-20261023/verification/ActualPrivateImportProbe.py --force` | PASS | Generated receipt/report; 395 descriptors, 390 selected, 342 ordinary, 48 composite, 5 no-B, 464 registered physical parts, 0 raw artifacts, 19 partial states; 390 directories, 11,824 rows, 1,759 associations, 11,824/11,824 payload pointers resolved; 3,970 artifact checks, 57 expected missing-path diagnostics, 0 hash mismatches. |
| Maven/build/tests/model | Not run by scope | Root owns serial targeted Java verification. |

## Limitations handed to root

- This is a Python read-and-hash diagnostic and did not call Java `ImportReceipt`, `OntologyRefinementInput`, the formal CLI, Maven, or a model.
- Composite source descriptors expose `sourceMapPath` but no citation/reference map paths; the receipt keeps those values null and the report records the limitation rather than inventing files.
- Where a successful physical receipt has no explicit parent-answer artifact, `parentAnswerIdentity` is derived from the actual request file identity. For the 19 partial parts no metadata path is promoted to an artifact; if a future failed part has an actual raw response file, its actual bytes may be retained in `rawArtifacts` and its real metadata may be retained in `rawResponseArtifact`. File SHA-256 values in the strict artifact fields are computed from actual bytes.
- A generated receipt proves real file admission and hashing only. It does not prove that the unfinished formal Java consumer can reopen or consume it.

## Exact rerun

```text
python3 .workspace/ontology-two-layer-implementation-20261023/verification/ActualPrivateImportProbe.py --force
```

`--force` overwrites only this probe's two new verification outputs.
