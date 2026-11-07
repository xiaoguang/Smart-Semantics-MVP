# Progress: ontology-use-p02-p04-corrected-review

- Status: COMPLETE
- Agent role: Fast read-only design/debug review
- Model: gpt-6-sol / xhigh requested review role
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Corrected P02 material/XML preparation and P04 wire/prerequisite fidelity only; no production, test, or contract edits.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P02/P04 correction review.
- Approved inputs: Source-scoped `AGENTS.md`, `progress/TEMPLATE.md`, source-first input contract §§3.2/8.1/8.6/8.7, response contract §§10.2/10.3/10.8/10.9, and the named Java implementation files.
- Current branch/worktree: Shared dirty worktree; pre-existing changes preserved.

## Completed

- Inspected the actual P02 context, XML closure, write-binding generation, and source-map paths and the P04 schema/prerequisite directory paths.
- Found five bounded fidelity blockers, listed below. No compile, test, build, scan, network, model call, subagent, or commit was run.
- Generative content planned or invoked: none. No non-routine capability was used.

## Current state

1. `OntologyUseMaterialPreparer.java:448-466`: duplicate request roots for an exact saved `requestId` are reported as conflicting but still all added to `context.rootUses`, original inventory membership, and later source selection. An ambiguous string-resolved context thus becomes a member of every matching root. Keep the context and explicit conflict gap, but do not publish a definite root/selection membership until one exact owner is established.
2. `OntologyXmlClosure.java:110-128`: `mergeReferences` appends a supplied dependency even when the selected XML root has no matching DOM reference. A saved `DECLARED` or `RESOLVED_STATIC` reference can therefore add an unrelated XML piece or a spurious missing-dependency gap. Apply saved resolution only to a matching discovered kind/reference; preserve unmatched saved metadata privately as a discrepancy.
3. `OntologyXmlWriteBindings.java:387-410`: column evidence searches the entire `<insert>`/`<update>` source slice for the first column token followed by `,`, `)` or `=`. For a writable column named `id`, the first match is the XML root's `id="..."` attribute, so `columnEvidence` cites the statement identifier rather than the SQL column. Locate evidence within the matched SQL/DOM leaf span, with a unique offset, before publishing the binding.
4. `OntologyXmlWriteBindings.java:424-430` and `OntologyUseMaterialPreparer.java:2121-2124`: the binding key omits `entryId` while the deduplication set is global across all corpus entries. Two entries with the same mapper binding key, statement ref, operation, column, and property silently collapse to the first entry's proof. Include the entry identity in the private key or deduplicate by `(entryId, bindingKey)`.
5. `OntologyUseWireContract.java:2101-2110,2167-2196`: all `validReferenceCatalog` and `entityCatalog` tuples enter the operational schema without checking that they belong to the complete prerequisite directory and its `validReferences`. Even when a snapshot declares a prior record invalid, an input catalog can reintroduce that same record as an allowed cross-task operand. Bind these catalogs to actual prerequisite snapshots and their valid-reference sets; preserve the complete directory solely for correction targets.

## Changed files

- `progress/ontology-use-p02-p04-corrected-review.md` only.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/contract inspection | Completed | Findings above are based on current Java control flow and formal sections. |
| Build/tests | Not run | Root owns serial focused verification; prior RED receipts are not attributed to corrected code. |

## Decisions

- Report only confirmed source-level fidelity paths; no GREEN or semantic acceptance assertion.
- Do not classify pending downstream runtime/store work as a regression in these corrections.

## Blockers

- The five findings above require bounded corrections before claiming contract fidelity. Root's in-progress compile/behavior checks may add direct evidence but have not been reviewed here.

## Exact next action

- Root or the assigned implementation author should apply the five smallest fixes and run only the directly related focused tests serially.

## Resume checks

- Recheck the shared worktree and root's latest focused compile/test receipt before any follow-up review.
- Confirm exact source/contract line positions if files change.

## Plan closeout destinations

- Durable decisions: Source-first input contract §§3.2/8.1/8.7 and response contract §§10.3/10.8/10.9.
- Remaining issues: Five bounded findings above.
- Verification and output references: This review handoff; root-owned focused receipts remain separate.
