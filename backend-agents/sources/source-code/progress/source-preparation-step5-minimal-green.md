# Progress: Source-preparation Step 5 minimal GREEN

- Status: IMPLEMENTED_PENDING_PARENT_TEST_RUN
- Scope: only the two production seams requested after the Step 5 RED tests.

## Changes

- Added strict, package-private parsing of the two mutually exclusive
  `repository-run-config-v4` source declarations: `PREPARED_SOURCE` with only
  `preparationRunId`, and `LEGACY_REGISTRATION` with only
  `sourceRegistrationId`.
- Added the guarded `DefaultBusinessProcessDiscovery.discoverCatalogSample`
  overload. It compares the saved expected source basis with an independently
  reopened actual basis before the existing method can open a corpus or call a
  provider.

## Verification

- No Maven command was run, as assigned. The parent task owns the already
  prepared RED/GREEN test selector.
