# Progress: OntologyUseMaterials per-instance row lookup

- Status: FINITE_DIRECT_GREEN; comparative wall/RSS/allocation and actual hotspot benefit pending
- Owner: unit 12 finite performance experiment
- Owning design: `docs/plans/evidence-ontology-audit-remediation-design.md`, AUD-12 paragraph under the fifth step
- Scope: five `OntologyUseMaterials.inputRow` callers only; no global cache, wire, hash, source, or business-call change

## Evidence and current boundary

The original-five LOCAL execution completed in 909.124 seconds with zero business model calls. One read-only thread sample at 471.16 seconds showed `necessaryLink→inputRow` scanning the frozen material's 10,372 links. It identifies a repeated lookup candidate, not the fraction of total CPU time or an expected speedup. The current implementation scans the entire selected array for every reference and returns a deep copy. It validates rows in order, rejects only a repeated queried key, and returns null for an absent key.

The approved experiment is a lazy index of internally owned row references for `sourceUnits`, `bodyStore`, `necessaryLinks`, `useInventory`, and `selectionInventory` within one materials instance. It must preserve constructor/input/return deep copies and row validation precedence, including a target duplicate before a malformed row versus a malformed row before the target's second occurrence. Direct tests will use a test-only counting `ArrayNode` to observe row traversal, not a production counter. Jackson 2.21.4 exposes overridable `ArrayNode.elements()` and `deepCopy()`; `ObjectNode.deepCopy()` calls each child node's `deepCopy()`.

## Verification state

- Normal-speed Luna wrote one new direct test class with eight selectors covering the five counted accessors and their existing validation/copying behavior. Static review corrected three test-local calls from nonexistent `ObjectMapper.textNode` to the actual `ObjectMapper.getNodeFactory().textNode`; no assertion changed.
- Root's `verification/materials-five-row-lookup-counted-red` compiled the main and test sources successfully. The measured selector failed at all five arrays with 1,024 iterator `next()` calls per array for eight lookups of 128 rows, a genuine repeated-scan RED.
- Normal-speed Terra then changed only `OntologyUseMaterials` and the owning AUD-12 paragraph. The index is lazy and per field, keeps internal row references, retains first malformed-row message and valid-prefix duplicate IDs, and returns copied rows. Static review removed an unused stored prefix length.
- Root's `verification/materials-five-row-index-and-request-controls` compiled the one changed main and selected test sources successfully; new Materials controls 8/8 and directly related Factory/physical-source controls 3/3 passed, with no skips, container failure, or source drift. Normal-speed bounded Sol review found no Critical/Important issue in the before/after delta. This is a finite direct behavior result, not a measured overall speedup.
- A separate before-change fresh task-artifact read succeeded in 65.273 seconds with RSS 5,708,402,688 bytes and output SHA unchanged. That path may not hit this `inputRow` hotspot; it is a compatibility baseline, not evidence of a lookup speedup.
- Parent owns the later same-input serial wall/RSS/allocation and full result/source comparison.
- No performance improvement is claimed before that comparison.
