# Source-preparation Step 3: publication GREEN

- Status: IN_PROGRESS
- Agent role: Terra/xhigh production implementation
- Model: GPT-5
- Started: 2026-09-25
- Last updated: 2026-09-25
- Scope: Step 3 prepared-source private archive, v3 M1/M2/M3 and four-file publication/reopen, plus actual tool identity factory only
- Owning plan: `docs/plans/source-preparation-implementation-plan.md` §3
- Approved inputs: scoped `AGENTS.md`; source-preparation README/contracts; frozen Step 3 brief; `PreparedSourcePublicationTest`; root-confirmed expected test-compile RED
- Current branch/worktree: `codex/source-preparation` in the formal source-code directory

## Completed

- Preserved the existing dirty Activity and reader worktree changes after inspecting `git status --short`.
- Read the approved Step 3 contract, frozen implementation brief, canonical store seams, policy adapter, and the promoted direct publication RED test.
- Added the frozen typed capture handoff, private v2 prepared-source archive, new isolated v3 policy set, v3 M1/M2/M3 publisher, strict v3 typed reader, and the exact module/step v2-versus-v3 whitelist selection.
- Kept legacy v2 payload schemas, three-file whitelists, policy files, and readers untouched. The canonical module/step stores select the exact file set only after the relevant request version or verified publisher receipt version is available.
- Private archive writes accepted bytes with a stream-length/SHA-256 check, persists the referenced private facts as canonical bytes, and fresh-reopen verifies the facts, controls and frozen content without reopening the customer source root.
- Added the package-internal `SourcePreparationToolIdentityFactory`, `TrustedGitVersionProbe`, and `ConstrainedGitVersionProbe`. The production constructor derives its identity from a product anchor's actual CodeSource and running JVM; the test constructor is package-only. JAR bytes use whole-file SHA-256; classes directories use the frozen framed package recipe. Git origins alone invoke the explicit trusted executable probe; directory origins do not.
- Closed the direct factory traversal RED at its boundary: the terminal `Files.walk(...).toList()` can wrap traversal I/O in `UncheckedIOException`; the factory now translates only that wrapper back to the declared checked `IOException`.

## Current state

- Root confirmed the initial Step 3 RED was valid: test compilation was blocked only by the missing typed capture/archive/publisher/reader seam (16 symbols).
- Root's direct suite has since exercised real M1/M2/M3/Step publication, raw reopen, private archive tampering, BLOCKED result handling, and canonical projection comparisons. The remaining first-pass fixture ordering expectation was corrected to the contract's canonical order. New RED coverage now requires typed reopen to reject a missing M1 or M2 receipt and allows the same frozen sourceVersion to publish and fresh-reopen independently in two analysis runs.

## Changed files

- `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`
- `src/main/java/org/sourceanalysis/app/artifact/AtomicAnalysisStepPublicationEngine.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationBlobReader.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/CapturedSourcePreparation.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationToolIdentity.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/PreparedSourceArchive.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/SourcePreparationToolIdentityFactory.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/TrustedGitVersionProbe.java`
- `src/main/java/org/sourceanalysis/app/capture/preparation/ConstrainedGitVersionProbe.java`
- `src/main/java/org/sourceanalysis/app/analysis/inventory/SavedSourcePreparation.java`
- `src/main/java/org/sourceanalysis/app/analysis/inventory/SourcePreparationPublisher.java`
- `src/main/java/org/sourceanalysis/app/analysis/inventory/SourcePreparationReader.java`
- `tools/repository-run/source-preparation-artifact-policy-set-v1.json`
- `progress/source-preparation-publication-green.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Root targeted Step 3 RED | expected test-compile failure | 16 missing typed publication symbols; no production behavior assertion has been bypassed |
| Root first `PreparedSourcePublicationTest` GREEN attempt | compilation passed; 2 fixture errors | M1/M2/M3 and receipt-last Step publication/raw reopen succeeded; fixture used the wrong store bootstrap for fresh typed reopen |
| Root targeted `PreparedSourcePublicationTest,PreparedSourcePublicationBoundaryTest` | PASS | 10/10; real M1/M2/M3/Step, empty/blocked/partial projections, private bytes, receipt-break rejection, and same-capture two-run reopen all passed |
| Root targeted `SourcePreparationToolIdentityFactoryTest,PreparedSourcePublicationTest,PreparedSourcePublicationBoundaryTest` | PASS | 17/17: six factory assertions plus eleven publication assertions; actual CodeSource/JVM identity and the frozen hash recipe passed directly |
| Root serial historical/new direct regression | PASS | 32/32: 6 old inventory spec, 10 new publication, 13 module-store, and 3 step-store tests; `git diff --check` was clean before the post-review create-new link hardening |
| Terra selected new Java `spotless:apply` then `spotless:check` | PASS | only the seven Step 3 production files; no existing Activity file was formatted |
| Terra selected tool-identity `spotless:apply` then `spotless:check` | PASS | only factory/probe production files and the factory test; no existing Activity file was formatted |
| Root direct tool-identity/probe review RED | expected failure | 2/11: the factory exposed `UncheckedIOException` for failed directory traversal; the shell fixture also observed that `/bin/sh` creates its own default `PATH` even after Java clears the parent environment |
| Root targeted `ConstrainedGitVersionProbeTest,SourcePreparationToolIdentityFactoryTest,PreparedSourcePublicationTest,PreparedSourcePublicationBoundaryTest` | PASS | 22/22, BUILD SUCCESS: explicit executable/environment/timeout/output guards, checked traversal I/O, actual factory identity, and the complete Step 3 publication/reopen set |

## Decisions

- Keep the historical v2 source index, reader and old policy bytes untouched; add an exact v3 path selected from verified module version.
- The publisher consumes only staged accepted-byte handles and private archive bytes; it never opens the customer source root.
- Private M1/M2 links are immutable per `(sourceVersionId, report address)`, not per sourceVersion alone, so a second run cannot overwrite the first run's closure evidence. A same-directory staged hard-link gives atomic create-new semantics; an existing target is accepted only after strict equality, and unsupported semantics fail closed. The reader uses that stored link to reopen and verify the exact M1→M2→M3 chain.
- Root owns all Maven, Spotless and other heavy verification slots.

## Remaining Step 3 closeout evidence

- The new v3 payloads contain no line offsets/digests, but legacy `VerifiedSourceIndexer`/`VerifiedSourceFile` still calculate and write their v2 line index. Removing only new-path computation while preserving historical v2 bytes remains unimplemented and unproved.
- The production composition service remains absent, so it has no demonstrated pre-staging source/output overlap check and does not yet call the completed factory. Step 4 owns that connection.
- Same-size concurrent CodeSource replacement remains a separate review hardening item. The current tests have no deterministic RED for it; any pre/post attribute guard must be added only with a stable contract test or direct root direction.

## Resume checks

- Recheck `git status --short`; keep unrelated Activity, old Git capture, JDT, Process, model and database paths untouched.

## Plan closeout destinations

- Durable decisions: source-preparation module contracts.
- Remaining issues: plan/backlog only when not resolved by direct Step 3 verification.
- Verification and output references: root’s serial direct-test records.
