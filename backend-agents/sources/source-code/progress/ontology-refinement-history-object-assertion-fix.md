# Progress: ontology refinement history object assertion fix

- Status: COMPLETE_WITH_VERIFICATION_BLOCKED
- Scope: Test-only correction for the direct object-name assertion in `OntologyRefinementHistoryTest`.
- Coordination: Read the task inbox before editing; it had no updates.
- Changed files: `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementHistoryTest.java` and this progress handoff.
- Correction: Iterate the direct `objects` entries and read each entry's direct `name`; recursive property names are no longer included.
- Preserved: Production code, fixtures, source facets, properties, and all other assertions are unchanged.
- Generative-content/model calls: none.
- Verification: The narrow Maven test was attempted and stopped before compilation because no matching JDK 17 Maven toolchain was configured; no full suite or heavy verification was run.
