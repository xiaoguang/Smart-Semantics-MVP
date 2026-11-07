# P11 frontend identity and P06 assertion handoff — 2026-10-19

Status: TESTS_AUTHORED_HANDOFF; no GREEN claim.

## Scope

This is the assigned Luna/xhigh fast test-author continuation. It changes only
the stale P06 assertion, the existing configured-entry fixture, the existing
configured-runtime tests, and this handoff. Generative model use: none. No
production, schema, prompt, P10, source capture, customer execution, network,
Node, Maven, Java test, or build run was performed.

The coordination inbox was read before each edit and remains `No updates yet`.

## P06 correction

`OntologyUseRecordValidationP06Test#fixedCurrentSourceSlotsKeepReferenceAndHandoffSeparateAndTypeGapReviewable`
now compares the raw `typeCorrespondences` keys exactly with the prepared
`definitionPairs` keys and requires each fixed correspondence decision to be
`UNRESOLVED`. The existing reference/handoff validity and `SOURCE` direction
checks remain unchanged; the production gap behavior was not weakened.

## Bounded configured frontend identity checks

`ConfigFixture.createCompleteFrontend(root)` is a separate fixture variant.
It keeps `create` and `createComplete` unchanged, writes one minimal Vue file
into the source-file map before R0 preparation, and persists its exact path,
text, SHA-256, and whole-file UTF-16 range in Step05 `frontend.units`.
The fixture remains a `PARTIAL_INDEX` fixture; it is not native projection or
source-support acceptance.

Each of the three independent fresh-JVM cases:

1. copies the repository's existing helper `main.cjs`, `src/main.cjs`,
   `package.json`, and `package-lock.json` to a temporary framework home at
   the production fixed paths;
2. uses a temporary executable shell wrapper as the configured Node path and a
   valid empty `ontology-frontend-dependencies-v1` locator file;
3. starts the real configured CLI with physical environment paths, asserts the
   saved `PRESENT` identities and original SHAs, then mutates exactly one Node
   wrapper, helper, or locator byte source; and
4. executes the queued run and requires failure before the Node marker, fake
   Provider marker, or ChatGPT login-status marker appears, with the original
   frozen configuration still readable and unchanged.

The framework-home contract is the existing
`sourceanalysis.framework.home` system property, so no test-only production
path API or JSON identity injection was added. The empty locator has zero
dependencies by design and still freezes its actual file and canonical SHAs.
Positive actual native frontend projection is separately covered by the
existing P02 captures; these checks prove configuration identity drift only
and do not claim that missing `SourceSupport` is fixed by the fixture.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP06Test.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyConfiguredEntryTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `progress/p11-frontend-identity-tests.md`

## Verification boundary and next owner

No verification command was run by this agent, per assignment. Root owns the
named serial checks and should preserve the first compile or behavioral result
from this exact source state. In particular, root should verify that the
temporary framework-home files are read only for identity preparation and
that all three drift cases stop before Node/provider side effects.
