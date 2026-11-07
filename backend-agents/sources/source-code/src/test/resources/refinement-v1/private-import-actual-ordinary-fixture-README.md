# Actual private-import boundary unit fixture

`OntologyRefinementImportTest` clips one ordinary item, or one bounded composite,
from the ignored verification receipt
`.workspace/ontology-two-layer-implementation-20261023/verification/actual-private-import-receipt-v2.json`
at test time. The selected normalized payload, artifact paths, declared byte counts,
SHA-256 values, source descriptor, and physical part states remain the actual values.

This is a bounded unit fixture for the owner boundary. It is not a copied 390-item
receipt and does not claim full actual-receipt acceptance. The test also never creates
raw text for `MISSING_SOURCE` or `FAILED` physical parts.
