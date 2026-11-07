# Progress: P02 projection integration and literal regression tests

- Status: ACTUAL_TESTS_AUTHORED_EXPECTED_RED
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: the existing Vue `prepareUses` integration selector, one direct
  `prepareUses` hydration diagnostic selector, and the existing Node helper
  literal-regression selector.
- Owning plan: approved P00–P13 P02 projection integration follow-up.

## Generation inventory

None. No LLM or other generative model was planned or invoked. The tests use
neutral, repository-local frozen fixtures and the real Node helper adapter.

## Actual edits

### Java: `OntologyUseMaterialPreparationTest.java`

Corrected the existing Vue fixture only: `submit` now declares `selectedId`
from its form and invokes `openPicker(selectedId)` inside the complete submit
function; the declaration uses `selectionId` to match the fixture helper's
formal parameter. The `DIRECT_CALL.callRange` assertion now proves the range
is within the caller span and that its exact frozen source slice is the call,
so a later function declaration cannot satisfy the fixture.

### Java: `OntologyDirectedHydrationTest.java`

Added exactly one focused `prepareUses` method,
`prepareUsesKeepsRepeatedNavigationDiagnosticsProgramSide`. It reuses the
existing neutral comments/text-block/alias fixture and requires the original
Java bodies, a real `UNSUPPORTED_TEXT_BLOCK` Hydrator code/detail in a private
receipt/source-map diagnostic collection, and a compact source/use-scoped
partial-navigation state. Model-facing `technicalGaps` may remain non-empty,
but must not carry the source SHA or the full Hydrator diagnostic details.

The two pre-existing selectors remain preserved alongside the new hydration
selector:

1. `projectsActualWholeVuePageInsideFormalPrepareUsesAndMeasuresCanonicalInput`
2. `marksMissingKnownRequestPageAsRequiredSourceWithoutDroppingBackendOnlyUse`
3. `prepareUsesKeepsRepeatedNavigationDiagnosticsProgramSide`

The first test constructs the actual `OntologyReadingProjector` with:

```java
new OntologyReadingProjector(
    new NodeFrontendSyntaxTool(
        Path.of("node"),
        FrontendToolIdentity.frameworkHelperScript(),
        Duration.ofSeconds(10),
        2 * 1024 * 1024))
```

It calls formal `prepareUses` through the existing source-bound support helper,
using one complete neutral `.vue` page with CRLF, an emoji heading, event and
field registration, `JSON.stringify(payload)`, dynamic `:class`/`v-if`, a
static class/style pair, and a top-level style block. Two distinct saved
function ranges on that same page/path/SHA are mapped to the one recovered
body. A page context supplies use and selection membership, so the test checks
both memberships and entry ownership in the program-side aliases.

The test freezes these private projection fields:

- root `sourceMap.projectionSegments` is an array;
- each segment has direct `bodyRef`, `projectedStartOffsetUtf16`,
  `lengthUtf16`, `sourceStartOffsetUtf16`, `path`, and `sha256` fields;
- segments partition the projected body by projected UTF-16 offsets, and every
  segment independently equals the exact original page slice. A segment may
  not bridge a removed static decoration or style-block gap;
- `sourceMap.literalNavigation` contains an entry with `ownerKey`, `target`,
  scalar `value`, `conditional`, and `sourceSpan`/`range`.

It also asserts that the model body retains the heading, event, registration,
serialization, dynamic class, dynamic condition, and literal source while
omitting static decoration and the style block. The input excludes the page
SHA, diagnostics, `NON_LITERAL_ASSIGNMENT`, helper protocol schemas, and host
paths. `actualMeasurements.modelInputBytes` is compared to the byte size of
`new CanonicalJsonCodec().encodeCanonical(materials.input())`; metadata must
be positive. `layoutSavingsBytes` is frozen to the UTF-8 bytes of the exact
`class="static"`, `style="color: red"`, and complete `<style>...</style>`
spans. `recoveredSources` separately checks the complete original page byte
count.

The second test supplies a candidate request whose known page path/SHA is
absent from same-basis support, while support contains only an unrelated
neutral page. It calls the same formal path and checks:

- `preparationState == MISSING_REQUIRED_SOURCE`;
- the candidate remains a `PAGE_OPERATION` with its request identity,
  `UNRESOLVED_REQUEST`, and `CANDIDATE` state;
- the unresolved page dependency has reason `MISSING_REQUIRED_SOURCE` and
  `required == true`;
- no unrelated support page is attached; and
- a separate Java entry still emits a distinct `BACKEND_OPERATION`.

### Node: `frontend-source-projection-contract.test.cjs`

Added exactly one selector:

`recognizesSameOwnerObjectAssignInitializerAndRejectsUnrelatedFactories`

It invokes the existing `project(...)` helper, which spawns the real
`tools/frontend-syntax-helper/main.cjs`. The fixture includes the same-owner
`Object.assign(this.model, values.formValue)` initializer, literal `kind`,
`category`, and emoji `note` assignments, plus `+=`, computed, general-factory,
cross-function, shadowed-local, and locally shadowed-`Object` negatives. It
asserts one owner key and exact source spans for all positive literals, exact
UTF-16 unsupported spans for all six rejected constructs, and lossless
retained-source partitioning.
The test performs no execution or evaluation of the JavaScript.

## Expected RED, not executed

No build, test, or compile command was run, as explicitly required. The current
production state is expected to remain RED for these additions:

- the requested `OntologyReadingProjector(NodeFrontendSyntaxTool)` constructor
  is intentionally not present yet, so Java compilation is an expected API
  RED until Terra implements it;
- current formal preparation has no projection segments, literal-navigation
  receipt, canonical model-input measurement, positive metadata measurement,
  or nonzero layout savings;
- current formal preparation has no private Hydrator diagnostic collection or
  compact source/use-scoped partial-navigation summary, so
  `prepareUsesKeepsRepeatedNavigationDiagnosticsProgramSide` is expected to
  remain assertion RED after the Java API compiles;
- current missing request-page recovery does not yet expose the required
  `MISSING_REQUIRED_SOURCE` dependency state; and
- current Node helper literal navigation accepts only an `ObjectExpression`
  initializer, so the three same-owner `Object.assign` positives are expected
  to be absent until production correction.

The assertions were not weakened to accommodate those known production gaps.

## Verification and scope guard

| Check | Result |
| --- | --- |
| Existing instructions, §8.6, current tests, and relevant APIs read | PASS |
| Two Java selectors authored in the existing allowed test file | PASS |
| One Node selector authored in the existing allowed test file | PASS |
| Existing ten Java and four Node tests preserved | PASS by file edit scope |
| Build / compilation / Java tests / Node tests | NOT RUN |
| Source scan, network, Provider, model call, sub-agent, commit | NOT USED |

Only the two requested Java test files and this progress file were edited in
this turn; unrelated pre-existing worktree changes were preserved.
