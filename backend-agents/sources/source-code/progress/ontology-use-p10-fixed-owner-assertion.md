# P10 fixed-owner assertion correction

Status: PASS on the frozen current-main-integration-v2 baseline; metadata projection change will require relevant regression.

## Scope

- Corrected only `OntologyCatalogConsumerP10Test.sourceSelectionKeepsCurrentSourceAndFixedBusinessOwnersSeparate()`.
- The test now anchors expected CURRENT and SOURCE entity refs to the exact prepared pair outcome, its frozen manifest recipe, the recipe's actual owner/candidate use refs, and the corresponding first LOCAL outcome's validated entity ref.
- It does not use business names, entity-catalog order, candidate array order, or the source-map output under test to derive expectations.

## Assertion meaning

- The CURRENT and SOURCE role slots remain independently asserted through their `ownerSlot` values and exact expected refs.
- Equal entity refs are valid when the selected candidate use is the same frozen LOCAL business type/use as CURRENT. Role/schema separation is still required because the two slots retain distinct direction and ownership semantics.
- Per-candidate checks retain both same-ref and differing-ref behavior when the frozen fixture provides either or both; the test does not claim coverage absent from the fixture.

## Verification

- Luna did not run heavy commands. Root's p10-current-fixed-owners-final-v1 ran22 cases,21 passed: the new expectation incorrectly renumbered a B candidate to comparison-1 after filtering, whereas the actual R directory retained comparison-2.
- Root preserved the complete frozen R candidate order while selecting the one B candidate, so its expected address retains the original R comparison slot. Production and role/entity assertions remain unchanged. The same full22-case class then passed22/22 in p10-current-fixed-owners-final-v2-receipt.json; sourceChangedDuringVerification was empty.
- Generative model use: none.
