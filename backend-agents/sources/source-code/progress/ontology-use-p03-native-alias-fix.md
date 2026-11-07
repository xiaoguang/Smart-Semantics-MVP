# P03 native alias replay correction

## Observed RED

The read-only replay of the exact frozen P02 E116 inputs stopped at
`Index.aliases:802`: `uses must be an array`.

## Cause and correction

`object(JsonNode, String)` only verifies that its supplied node is an object;
it does not select a named child. The aliases reader supplied `sourceMap`
itself, then sought `uses` at the source-map root. Native P02 aliases are at
`sourceMap.aliases.uses`.

The reader now explicitly selects `sourceMap.get("aliases")` before the
existing strict object check. The other `object` uses in
`OntologyUseTaskPlanner` already pass a selected node or an array row and need
no change.

## Scope

No P02 material, public API, recipe, fingerprint, fallback alias, or other P03
semantics changed. No build, test, or replay was run here; this note makes no
GREEN claim.
