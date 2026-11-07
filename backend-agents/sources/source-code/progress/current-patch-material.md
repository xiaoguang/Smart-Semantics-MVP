# Progress: current PATCH material

- Status: COMPLETE
- Agent role: pure current-policy material/request assembly and direct tests
- Model: inherited GPT-6
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: OntologyRefinementMaterial.java, new OntologyCurrentPatchMaterialTest.java, new refinement-v4/patch.zh.txt prompt, this handoff only
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: parent's bounded material assignment; owning current-record design and agreed policy-v5 structural contract
- Current branch/worktree: shared dirty worktree; existing unrelated changes preserved

## Completed

Checked assigned paths with git status before edits and located the existing protected-v3 material builder/source-recipe validation. Wrote six directly failing tests before implementation. Added the v4 pure assembler/new prompt and shared the existing protected PATCH core without changing old v3 arguments. Verified six new tests plus one adjacent v3 endpoint-schema test. The exact old v3 PATCH prompt file SHA is unchanged.

## Current state

New API `prepareCurrentPatchV4(CurrentPolicy, VerifiedSourceTextSet)` validates the physical frozen recipe, task-round/basis self-consistency, then prepares the v4 request. The v4-only candidate projection appends current-view objects with their own precise view facets, without invented task ownership. Actual serialized request, prompt, response schema, source text, source-map provenance and enum boundaries passed directly. The final fixture includes nonempty retained original support and a marked uneditable sibling to catch accidental loss; six new tests and the one adjacent v3 selector passed on this final source. Serial slot released; parent owns remaining authenticated Runtime/Loop integration.

## Changed files

- progress/current-patch-material.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentPatchMaterialTest.java
- src/main/resources/prompts/evidence-ontology/refinement-v4/patch.zh.txt

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short -- assigned paths | inspected | Material.java is existing untracked prototype source; no assigned new files pre-existed |
| Java17 run-material-tests.py red | intended RED | compile exit 0; six tests fail at missing prepareCurrentPatchV4 |
| Java17 run-material-tests.py green-final plus named adjacent v3 selector | passed | seven tests passed: six new + v3LinksOnlySlotRestrictsTypedEndpointsToIssuedObjectKeys |
| Java17 run-material-tests.py green-retained plus same adjacent v3 selector | passed | final strengthened fixture, 7/7 passed; compile exit 0 |
| old v3 prompt SHA comparison | unchanged | 12b66bfd205eecb80a15b150d1be2e98b08c0da7233fbd13b85a97eee3169e7d |
| before/current Material.java no-index whitespace check | clean | no diagnostics; expected exit 1 for content difference |

Logs/receipts/before-image/diff are retained under `.workspace/ontology-current-record-correction-implementation-20261101/material/`. First GREEN compile found one JsonNode/ObjectNode typing issue; next run had one failure requiring explicit locked-value wording in the new v4 prompt. Both diagnostics remain alongside final passing output. SLF4J reports its existing no-provider warning during schema validation; assertions pass.

Final reusable class directory is `material/green-retained`; full classpath is `material/green-retained-classpath.txt`, with compile/JUnit logs and exact selector receipt in `green-retained-{compile,junit}.log` and `green-retained-result.json`. `OntologyCurrentPatchMaterialTest.fixture()` exposes the complete synthetic policy/source fixture to directly related consumer tests.

## Decisions

Use mandatory RED→minimal GREEN with parent-granted serial test slots. New API assembles immutable material only and grants no source/current-target/dispatch authority. Existing v3 prompt/content/schema/fingerprint and capacity checks must remain exact. Business/model/source-analysis calls: none.

Parent approved current input additions: trace-only three-field originAnchor and patch.lockedFields; exact full current target appears once in candidates. Object candidates are appended after original TaskSpec parsing, carry category/key/record plus CURRENT_VIEW_RECORD_V1 source facets bound to the view checkpoint/record ID/hash, and have no synthetic taskRef/shortKey. Execution source-map metadata retains the same facets. Actual candidate keys drive both endpoint and readRequests/issues enums. No history/receipt/raw-origin record is sent. Runtime must authenticate the current target/object menu and authority separately.

The complete existing MaterialV2 service-ticket fixture supplies source units, scopes, source menus, original bodies, paths/ranges and source text. The v5 decoder test fixture supplies anchor boilerplate only; its incomplete source recipe is replaced entirely, its basis/stable identity rebound to the complete recipe, and frozen documents built from the exact full original text.

## Blockers

None for this pure material-assembly subtask. The returned PreparedRead is not an authenticated current-target capability or permission to dispatch.

## Exact next action

Parent: integrate the pure factory only behind authenticated current-target/source/history/budget checks, perform the separate PATCH lock/sibling audit, and update the owning current-record contract. This subtask is handed off; no additional tests or source expansion planned.

## Resume checks

Check Git state, parent slot ownership and actual source before edits or any compile.

## Plan closeout destinations

- Durable decisions: owning current-record business-view design, maintained by parent
- Remaining issues: parent subplan/backlog
- Verification and output references: parent delivery record

Keep this handoff while the owning plan is active.
