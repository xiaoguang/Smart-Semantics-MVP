# Progress: JDT workspace bridge implementation

- Status: IMPLEMENTED; two focused regressions GREEN; real-LS bridge reached catalog but its entry declaration is absent, handed to coordinator for catalog debugging
- Agent role: Production implementation
- Model: GPT-6 Terra / xhigh (assigned production role)
- Date: 2026-09-27
- Scope: C2 JDT workspace bridge and directly required callback correctness only
- Workspace: shared dirty `codex/technical-analysis-cli-vue-deps`; unrelated changes preserved

## Implemented

- Added the narrow `JdtCodeEngine.open(JavaCompilationEnvironment)` admission seam. It adapts the already-verified module projects, direct source-module edges, and target platforms into the package-private workspace binding without creating another project model.
- Implemented merged `JdtWorkspaceSession.catalog()` and `collect()` through the existing collector/navigation algorithms. A source-owner router selects the owning projection and one lazily reused JDT Core helper per module. Entry admission requires exactly one merged catalog method matching its key and exact range, with an admitted `sourcePath`.
- Helper launch receives the module's projected source roots, explicit classpath, target JavaSE version, and target JDK home. There is no fallback to the host/tool JVM for its target platform.
- Added per-project JDT settings classpath readback alongside target-VM readback. Real source roots and library JARs are canonicalized; virtual workspace project references are verified by their exact controlled project names rather than as host files.
- Fixed the readback callback race: diagnostics use a dedicated `diagnosticLock`, so an inbound diagnostics notification cannot wait on the monitor held by the outgoing settings query response.

## Fake-LS regression

`JdtProjectSessionTest#readsProjectSettingsWhenDiagnosticsArriveBeforeItsJsonRpcResponse` sends `publishDiagnostics` before the fake LS returns `java.project.getSettings`.

| Phase | Result | Evidence |
| --- | --- | --- |
| RED | Failed as expected | `JDT_QUERY_FAILED` caused by `TimeoutException` while the settings query held the client monitor and diagnostics attempted to record on it. |
| GREEN | Passed | After the dedicated diagnostic lock, the exact selector completed with 1 test, 0 failures, 0 errors. |

## Verification

```text
mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o \
  -t .mvn/toolchains.local.xml -DskipITs=true \
  -Dtest=JdtProjectSessionTest#readsProjectSettingsWhenDiagnosticsArriveBeforeItsJsonRpcResponse test
```

Result: exit 0; `JdtProjectSessionTest` 1/1 passed. Main and test sources compiled successfully. This is a named direct unit test, not a real-JDT acceptance run.

```text
mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o \
  -t .mvn/toolchains.local.xml -DskipITs=true \
  -Dtest=JdtProjectSessionTest#acceptsExpectedWorkspaceProjectReferenceWithoutTreatingItAsFilesystemPath test
```

Result: RED at test compilation before the four-argument project-reference readback seam existed; GREEN after implementation, exit 0, `JdtProjectSessionTest` 1/1 passed. The test uses a real projected source root and JAR plus a `kind=2`, `/<controlled-project-name>` virtual entry; it also rejects a different expected project name.

The coordinator separately reran the pre-existing real-LS readback selector after the diagnostic-lock fix: 1/1 GREEN in 41.34 seconds. That validates the callback deadlock fix but not yet this workspace bridge's catalog/collect path.

## Remaining verification

The original bridge selector then reached classpath readback and exposed a virtual workspace project reference being treated as a host file. The focused fix is unit-GREEN. The coordinator's rerun passed workspace open and `session.catalog()` but its web `entry` method list was empty; cross-module collection has therefore not run and the two-module bridge IT is not reported GREEN. Catalog/navigation debugging is explicitly outside this handoff.
