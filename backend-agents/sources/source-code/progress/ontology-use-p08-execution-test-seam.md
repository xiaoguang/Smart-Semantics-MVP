# Progress: ontology-use-p08-execution-test-seam

- Status: COMPLETE
- Agent role: P08 finite execution test seam design; no production edit
- Model: GPT-6 Sol / xhigh Fast requested; actual service tier unverified
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Internal P08 execution contract and ready test brief only
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P08–P11
- Approved inputs: Frozen repository files, prior P08–P11 seam audit, root coordination inbox
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; pre-existing changes preserved

## Completed

- Read scoped rules, P08 plan/design, prior seam audit and current implementation.
- Located the P05 execution identity gap: fingerprinted input is not retained on `PreparedOntologyUseRequest`.
- Froze the finite P08 internal method/type/JSON shape, journal and dependency behavior below.
- Wrote Luna's RED test brief at `.workspace/ontology-use-implementation-20261018/development/p08-execution-test-seam-design/briefs/p08-execution-tests.md`.
- Corrected README §4.1's current-fact statement about P05 identity retention.

## Current state

- Finite private execution seam frozen below; Luna RED test brief is a separate workspace file. No production implementation has started in this role.
- Product-content generation: none. Model/source/business calls: none.
- Non-routine capabilities needed: none; writes stay in this source Agent workspace.

### P08 finite execution seam — internal design, not implemented

**Input → processing → output → actual consumer → current gap.** `PreparedOntologyUseRequest` already has the actual `PreparedUse`, `StructuredModelRequest`, dynamic schema, measurements and P05 fingerprint. `OntologyResultValidator.validate(prepared, bytes)` now returns `OntologyUseValidationReport` with `structureValid()`, `contractComplete()`, `response()`, `snapshot()`, `validReferences()` and `toJson()`. P08 passes a prepared task to the existing bounded pool and provider, saves raw bytes first, then validates and writes one private typed outcome. Step07 consumes only an actual `snapshot()` as the next task's prerequisite. Currently the v1 executor/outcome and `OntologyPairDiscovery` cannot do this; P05 hashes `executionIdentity` but discards the object after `prepareUse`, so dispatch cannot prove the chosen binding. P09 alone installs/reopens canonical Step06/07 artifacts; P10 alone interprets/adopts records.

#### Exact narrow Java surface

All new types below live in `org.sourceanalysis.app.analysis.interpretation.ontology` unless stated. These are internal contracts, not new public Agent APIs.

```java
// Add to existing class; production prepareUse uses this constructor.
PreparedOntologyUseRequest(PreparedUse packet, StructuredModelRequest request,
    String fingerprint, JsonNode schema, ObjectNode measurements,
    ObjectNode executionIdentity);
public ObjectNode executionIdentity(); // defensive copy, program side only

// Existing org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding:
public ModelJobProviderBinding(String key, String quotaScope, int maxConcurrentJobs,
    List<StructuredModelProvider> providerClients,
    ModelRuntimeIdentityV1 expectedRuntimeIdentity, ModelJobCapacityProfile capacity,
    ObjectNode ontologyUseExecutionIdentity);
public ObjectNode ontologyUseExecutionIdentity(); // null for legacy bindings; defensive copy

// Existing class; distinct method name avoids List generic erasure.
public OntologyUseRoundResultSet OntologySingleEntryExecutor.executeUses(
    List<PreparedOntologyUseRequest> prepared, String phase);

// New immutable private result classes; constructors may be package-private.
public final class OntologyUseJobOutcome {
  public enum Status { SUCCEEDED, INVALID_CONTRACT, PROVIDER_FAILED, REUSED,
      CAPACITY_BLOCKED, UNCERTAIN_STARTED, BLOCKED_BY_DEPENDENCY }
  public String taskRef();
  public OntologyUseKind kind();
  public Status status();
  public boolean structureValid();
  public boolean contractComplete();
  public Optional<OntologyUseResponse> response();
  public Optional<OntologyUsePrerequisites.Snapshot> snapshot();
  public ObjectNode validation();
  public ObjectNode preparedSnapshot();
  public String inputFingerprint();
  public ObjectNode completeMetadata();
  public boolean executionComplete();
  public ObjectNode toJson();
  public static OntologyUseJobOutcome fromJson(ObjectNode value);
}
public final class OntologyUseRoundResultSet {
  public OntologyUseRoundResultSet(List<OntologyUseJobOutcome> outcomes);
  public List<OntologyUseJobOutcome> outcomes();
  public boolean executionComplete();
  public ObjectNode toJson();
  public static OntologyUseRoundResultSet fromJson(ObjectNode value);
}

// In org.sourceanalysis.app.analysis.knowledge.OntologyPairDiscovery:
public OntologyUseRoundResultSet discoverUses(UseTaskManifest manifest,
    OntologyEvidenceCorpus corpus, OntologyUseMaterials materials,
    List<UseTaskManifest.Task> selectedClosure,
    OntologyUseRoundResultSet localResults);
```

`executeUses` accepts only `ontologySingleEntry` when every task kind is `LOCAL`; it accepts only `ontologyEntryPair` when every kind is `REFERENCE`, `COMPUTATION` or `BUSINESS_BINDING`. Require distinct taskRefs, matching `packet.task().taskRef() == request.taskId()`, `packet.task().kind().name() == request.taskKind()`, and stable taskRef order before binding by `configuration.binding(phase, ordinal).forJobOrdinal(ordinal)`. It uses the existing phase journal names `ontology-single-entry` and `ontology-entry-pair`, the existing `sha256(taskRef)` job key, `BoundedModelJobExecutor`, and `PrivateModelJobResultStore`'s `ontology-started.json`, `ontology-raw.json`, `ontology-outcome.json`. The new outcome version is never parsed through `OntologyJobOutcome.fromJson` or converted from an old response. The current `execute(List<PreparedOntologyRequest>, phase)` and v1 readers remain exact.

The P08 binding identity is one exact, private JSON object with fields `providerBindingKey`, `quotaScope`, `runtimeIdentity` (`upstreamProvider`, `model`, `reasoningEffort`, `sandbox`), `launcherSha256`, and `serviceTier` (string or JSON null). It is not model input. `providerBindingKey` and `quotaScope` must equal the selected binding; `runtimeIdentity` must equal `binding.expectedRuntimeIdentity()` and the returned provider identity; `launcherSha256` must be the SHA-256 of the validated frozen executable at the configured boundary. Current v5 configuration has no service-tier field: use JSON null and make no claim that the server honored a UI tier. A future private, verified launcher/service descriptor may supply a string, but its declared value must match the bound descriptor before dispatch. Keep the existing YAML and external run contracts unchanged. The smallest binding seam is an optional, defensive `ObjectNode ontologyUseExecutionIdentity()` on `ModelJobProviderBinding`, carried unchanged by `forJobOrdinal`; legacy constructors return null and cannot run `executeUses`. The configured runtime creates this descriptor from its validated non-secret provider configuration and executable; scripted tests create a matching descriptor from their frozen fixture. Before **any** STARTED write or provider call, `executeUses` compares the prepared retained object to the chosen binding descriptor exactly and rejects null, missing/extra fields, mismatch and P05's `neutral-test-provider`/fake-hash placeholder. Merely recomputing the P05 fingerprint from the supplied identity is insufficient. This binding addition does not change the old executor.

`OntologyUseJobOutcome` has independent `schemaVersion = ontology-use-outcome-v1`. Its exact top-level JSON fields are `schemaVersion`, `taskRef`, `kind`, `status`, `structureValid`, `contractComplete`, `inputFingerprint`, `responseFingerprint`, `response`, `validation`, `preparedSnapshot`, `completeMetadata`. `preparedSnapshot` is `ontology-use-prepared-v1` and contains exact `taskRef`, `kind`, `fingerprint`, `request` (`systemInstructions`, `untrustedInputBase64`, `outputSchemaBase64`, `maxOutputBytes`), `sourceMap`, `measurements`, `executionIdentity`; no model-generated identity. `validation` is the actual P06/P07 `report.toJson()` or an explicit transport failure diagnostic, never a made-up success flag. `response` is the complete schema-valid parsed response or null. `responseFingerprint` is SHA-256 of canonical response bytes, or empty-byte SHA-256 if absent. `completeMetadata` retains selected binding key, quota scope, expected and returned runtime identities where available, and actual `requestStarted`/`requestEnded` booleans plus `rawCaptureStatus`. Strict `fromJson` rejects unknown/missing fields, wrong version/kind/taskRef, malformed hashes, nonmatching response digest, invalid response schema, invalid `validReferenceCatalog`, or inconsistency between status, structure and response. `snapshot()` is present **only** when the stored complete response is JSON/Schema valid; it is built from the actual P06 report or, on reopen, the validated response plus saved full diagnostics and checked `validReferenceCatalog`. `OntologyUsePrerequisites.of` verifies that those references are actual registered locations. `contractComplete` may be false with `SUCCEEDED` and a present snapshot when individual records fail; only the report's valid references are available downstream. `SUCCEEDED` here means a structurally usable completed response, not semantic approval. `INVALID_CONTRACT` has no snapshot on invalid JSON/Schema/raw integrity. `REUSED` is allowed only for a prior structurally usable completed response with exact same prepared snapshot, fingerprint and binding, retaining the original report and partial diagnostics. `BLOCKED_BY_DEPENDENCY` has no provider start or response. `UNCERTAIN_STARTED` makes `executionComplete()` false. `OntologyUseRoundResultSet` uses independent `ontology-use-round-result-set-v1`, an ordered `outcomes` array, derived `executionComplete` and derived `counts` (`planned`, `started`, `completed`, `reused`, `blocked`, `failed`); its reader recomputes counts and rejects drift. P09's canonical `ontology-use-checkpoint-v1` is separate.

Raw capture sequence is `writeOntologyStarted` → provider `generate(request, raw -> writeOntologyRaw(...))` → require actual complete raw capture → validate **the captured bytes** with `OntologyResultValidator.validate(prepared, raw.capturedUtf8())` → write typed outcome. Compare a successful provider's canonical response bytes to canonicalized raw bytes; mismatch, missing/truncated capture or invalid JSON remains a local invalid outcome with no snapshot. If `StructuredModelProviderFailure.rawResponse()` supplies actual bounded bytes before a callback, store those actual bytes before its failure outcome; never synthesize raw from a parsed response. Once a started marker exists without a conclusive matching outcome, same-run reopen throws `ONTOLOGY_JOB_UNCERTAIN_STARTED`; no automatic retry, provider replacement or recovery. A known completed task-local error is saved and does not stop independent siblings. Authentication, authorization, credentials, runtime identity, configuration and source-basis failures stop new dispatches through the existing pool/fail-closed path; already started jobs retain their journal records. Capacity failure before provider invocation is local, with measured bytes and no start. Same-run prior terminal outcome is read strictly and never silently rerun. Cross-run reuse reads only `reuseFromModelBatchId`, only a matching v1 use outcome and complete raw record, and only exact request/prompt/schema/source map/prerequisites/profile/execution identity; this is already covered by P05 fingerprint plus equality of the saved prepared snapshot and binding. An old v1 ontology outcome is not a cache hit.

`discoverUses` requires that `selectedClosure` contain exact manifest nodes and their dependency closure from `expandSelection`; it rejects extra, duplicate or missing dependencies. LOCAL outcomes must exactly match selected LOCAL refs, real task kind and source basis. Reopen each local outcome from this run's guarded journal, compare it to the supplied typed outcome, and check the raw record against its actual status; for a structurally usable result, revalidate the saved complete raw against the reconstructed prepared request. A pre-dispatch capacity block has no raw to revalidate. No caller-supplied `contractComplete` or fake snapshot may override the saved response/report. Build a taskRef-indexed map from those verified outcomes. Execute ready R and independent C in one `ontologyEntryPair` batch in stable taskRef order; then construct each B from the actual complete `OntologyUsePrerequisites.Snapshot` values of its declared L/R/C dependencies and execute the ready B batch. C appears once per taskRef even if several B nodes depend on it. A structurally invalid prerequisite blocks only true dependents; a structurally valid partial prerequisite supplies its full original response and diagnostics with only the actual valid-reference directory. A dependent whose required record is invalid is blocked by `prepareUse` rather than given invented flags; independent R/C/B continue. Return all selected non-LOCAL task outcomes in stable taskRef order, including explicit blocked outcomes for the denominator. `OntologyUseRequestAssembler` already enforces exact prerequisite taskRef sets and source material; P08 must use it as-is. Step06 L and Step07 R/C/B are selected by existing `PersistedOntologyRunExecutor`/`OntologyPairDiscovery` paths; P09 supplies the saved v8 selection/reading branch. No new framework, retry manager or public method is introduced.

#### Handoff gates and exact RED targets

- Luna writes `OntologyUseExecutionP08Test` for typed L/R/C/B route acceptance, rejected phase/kind and retained identity mismatch **before** STARTED/provider; use `OntologyUseTestFixture.p03()`, `OntologyUseTaskPlannerTest.planForTests`, `OntologyUseP06Fixture.validResponse` and the existing scripted Provider/journal helpers. It first records an intended behavior RED before Terra implements it.
- It proves raw file exists before validation/outcome, invalid JSON and truncated/missing raw cannot yield a snapshot, and actual P06 partial failure keeps a full response plus only real `validReferences` in the next prepared request. Use `OntologyUseRecordValidationP06Test`'s existing partial-record mutations and `OntologyUseP07Fixture` for the B shape; no fabricated acceptance flags.
- It proves exact same-run/cross-run reuse, drifted prompt/schema/prerequisite/identity refusal, uncertain STARTED refusal and old-outcome rejection via `PrivateModelJobResultStore` and a zero-call scripted provider.
- It proves shared C has one `taskRef` and one dispatch for two B consumers, with real snapshots; one local failure isolates an independent task, while auth/config/source failure stops further starts. Use the existing `OntologyPairDiscoveryContractTest` and `OntologySingleEntryExecutorTest` patterns. Bound scripted pool concurrency to one when asserting exact call order.
- It checks independent JSON versions and strict reopen; leaves canonical three/five file publication and v8 private run dispatch to P09, business meaning and admission to P10, formal CLI path to P11. Root owns heavy verification. This design call runs no tests/build.

## Changed files

- `progress/ontology-use-p08-execution-test-seam.md`
- `docs/modules/evidence-ontology/README.md` §4.1
- `.workspace/ontology-use-implementation-20261018/development/p08-execution-test-seam-design/briefs/p08-execution-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source and document inspection | Complete | Existing routes, pool, store, request and P06 report checked |
| `git diff --check -- docs/modules/evidence-ontology/README.md progress/ontology-use-p08-execution-test-seam.md` | Complete | No whitespace errors in tracked diff; new files receive separate read review |
| Read-only contract consistency review | Complete | Route names, versions, P06 partial snapshot and actual journal names matched current code |

## Decisions

- Keep existing `ontologySingleEntry` and `ontologyEntryPair` routes and the private journal.
- P08 results remain private; P09 owns formal checkpoint installation.

## Blockers

- None for design handoff.

## Exact next action

- Luna writes intended P08 RED tests from the brief; Terra implements after RED. Root verifies and coordinates P09.

## Resume checks

- Read root inbox before edits, verification and final handoff.
- Recheck P06 report if its implementation changes before P08 tests start.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/README.md` §4.1 and P08 implementation
- Remaining issues: P09–P11 in owning plan
- Verification and output references: this progress file and the workspace Luna brief
