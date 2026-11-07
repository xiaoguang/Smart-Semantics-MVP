# Captured R3 reference request reconstruction

`OntologyRequestFactory.reopenCapturedReferenceRequest` reconstructs a prepared R3 REFERENCE value from the existing v1 snapshot. It binds the manifest task and visible task fields, validates the saved shape, canonical base64 and JSON, R3 input/schema identity, and restores the actual source-map preparation receipt and exact request bytes. It preserves the saved fingerprint without recomputation; reconstruction grants no source or runtime authority.

The focused test was observed red by the integrating agent before implementation. Compilation and targeted tests remain for serial integration; no model or customer data was used here.
