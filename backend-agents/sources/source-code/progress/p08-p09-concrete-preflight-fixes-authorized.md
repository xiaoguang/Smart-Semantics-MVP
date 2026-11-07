# Progress: p08-p09-concrete-preflight-fixes-authorized

- Status: IN_PROGRESS
- Agent role: P08/P09 production correction (Terra/xhigh Fast)
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: finite P08 dependency-preparation isolation and P09 task-manifest provenance guarding; README §4.1 current facts only.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P08–P09
- Approved inputs: frozen source, the two named local RED receipts, current evidence-ontology README, and the root coordination inbox.
- Current branch/worktree: shared dirty worktree; unrelated changes remain untouched.

## Completed

- Read the source-scoped instructions, approved P00–P13 plan, P08/P09 current facts, named inbox, and the concrete RequestAssembler failure sites.
- Applied the finite P08 classification: only the observed task-local missing-CURRENT and missing-source-observation codes become blocked outcomes. All other preparation failures remain fatal.
- Applied the P09 root-only manifest-envelope guard while retaining recursive `hostPath` rejection and strict decoding.
- Recorded both current facts in README §4.1 without a GREEN claim.

## Current state

- Source corrections are ready for Luna/root isolated verification. The ordinal adjustment is explicitly deferred pending Luna's requested two-provider regression evidence.

## Changed files

- `progress/p08-p09-concrete-preflight-fixes-authorized.md` — required task handoff.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyPairDiscovery.java` — finite dependency-preparation isolation.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyTaskManifest.java` — root-only reserved provenance guard with recursive host-path protection.
- `docs/modules/evidence-ontology/README.md` — §4.1 current facts for both corrections.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No build or test command | Not run | Luna owns isolated verification; this production lane has no verification lease. |
| Read-only source review | Complete | The P08 catch path is finite, P09 retains nested `schemaVersion`, and recursive `hostPath` rejection remains present. |

## Decisions

- Treat only observed task-local RequestAssembler prerequisite absence as blockable; configuration, identity, source, and manifest integrity failures remain fatal.
- Keep `hostPath` recursively prohibited while limiting reserved-manifest key rejection to the provenance root object.

## Blockers

- The requested direct two-provider ordinal regression evidence has not yet been recorded; do not edit ordinal binding until it is explicit.

## Exact next action

- Await Luna/root isolated verification and the explicit ordinal regression evidence; do not make the ordinal edit before that evidence.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p08-p09-concrete-preflight-fixes-authorized/root-inbox.md` before every edit, verification action, and final handoff.
- Do not run builds, tests, providers, models, customer execution, JDT, network, or source capture.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/README.md` §4.1.
- Remaining issues: root-owned checks and the deferred ordinal correction.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p08-final-isolated-v4-current-gate-receipt.json` and `p09-v8-current-red-v1-receipt.json`.
- Source hashes at handoff: `OntologyPairDiscovery.java` `edcf415634a9f4598c4f2e4c280de6732b591bf30a27666f0190edb1d9f36f38`; `OntologyTaskManifest.java` `c762ced5dfacb32bb66024619f6af1ac7354984e7d44a08222934024f1346917`; `README.md` `a83e8356a7f4dff9ef06b11c2eb1dbc7584ab4ac832aea955640a9410c935f50`.
