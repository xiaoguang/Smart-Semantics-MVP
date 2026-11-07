# Source preparation reader tests — Luna/xhigh

## Scope and status

This progress note records Task 2 directory-reader test preparation only. The completed draft has
now been promoted, at root's explicit instruction, to
`src/test/java/org/sourceanalysis/app/capture/preparation/DirectorySourcePreparationTest.java`;
root owns the RED run. No production source, Maven command, commit, source capture, customer scan,
JDT, network, or model call was made.

The draft remains at
`.workspace/source-preparation-implementation-20260925/DirectorySourcePreparationTest.java.draft`
as the design/freeze record. After the first targeted RED exposed only the macOS `/var` versus
`/private/var` spelling in the fixture, both files now resolve `@TempDir` through `toRealPath()`;
the dedicated root-symlink security case is unchanged. Current SHA-256 values are draft
`ac32b63f0010f9999ee201897678e68df00c9fa6afe2dcee691308766765c91a` and promoted
`f6a3f60874f804c90d4b73e262d4ca1a80835c578bcb0ffd2e6ae9371b98ab57` (the only remaining
difference is the promoted-file freeze comment). Its test package is the approved internal seam package
`org.sourceanalysis.app.capture.preparation`; immutable Step 1 values remain in
`org.sourceanalysis.app.analysis.inventory`.

## Frozen directory coverage

The draft groups behavior by six real reader flows rather than one assertion per value field:

1. Default directory scope includes hidden, dependency, build, empty, and archive-named files;
   `.git` is policy-skipped without reading its contents. The same stream verifies CRLF, UTF-8
   BOM, NUL, malformed UTF-8, an actual `ZipOutputStream` ZIP, raw staged bytes, and byte-based
   text/media classification through `DirectorySourceOriginReader(outputRoot)`'s production
   default no-follow adapter.
2. A declared exact DIRECTORY exclusion is represented as `EXCLUDED_BY_USER`, does not enumerate
   or open its subtree, retains unknown-subtree coverage, and leaves an unmatched exact
   declaration in `unmatchedExclusions` without inventing a source entry.
3. Source symlinks are listed but not followed; an output root contained by the source is rejected
   before the overlap attempt opens a directory or input. The overlap assertion uses a fresh
   recording access, so the first successful read cannot contaminate it.
4. A child directory-list failure and one file-read failure preserve safe siblings and typed local
   issues; a root-list failure blocks with no usable entries.
5. Observable size/mtime change is recorded, while a file-count limit retains completed facts,
   marks the result aborted/incomplete, and leaves readiness to the named evaluator. The same flow
   also exercises a single-file `maxTotalBytes` overflow and verifies it is not `VERIFIED`.
6. A source input failure and a staged-writer output failure remain distinct and are evaluated via
   `SourcePreparationReadinessEvaluator`.

The default byte flow additionally uses a multi-byte UTF-8 fixture larger than 8192 bytes, checks
the actual staged size/SHA-256/file identity against `SourceVersionCalculator.fileId`, and verifies
the complete cross-chunk bytes. The root safety flow covers a symlink root and a ZIP regular file
used as root; both are `BLOCKED` without opening source inputs.

The test helper writes actual staged bytes under a real temporary output root. It implements the
approved package-private `DirectorySourceAccess` and blob sink seams; it does not define a second
filesystem or public API. A missing completed blob now fails explicitly instead of being treated as
an empty file.

## Git RED handoff

Directory basic GREEN is now confirmed by root (6/0/0). Formal RED tests have been added, without
changing the legacy `LocalGitCommitCaptureAdapterTest`:

- `GitSourcePreparationTest` uses real temporary repositories for exact-commit/worktree isolation,
  Unicode/newline paths and a non-NUL C0 control byte classified as media, symlink/submodule non-opening, explicit FILE exclusion, one blob
  failure with sibling continuation, shared stream limits, unsafe object sources, and source/output
  overlap. The happy path calls `GitSourceOriginReader(outputRoot, trustedGitExecutable)`; injected
  fault paths use the approved validated `FixedGitObjectAccess.Session` seam.
- `ConstrainedGitObjectAccessTest` uses a controlled executable and the allowed Duration overload to
  prove a timeout covers stdout consumption, with no sleep.
- `DirectorySourcePreparationBudgetTest` locks the regressions where failed input attempts bypass
  `maxFiles` and bytes delivered before IOException bypass `maxTotalBytes`; later entries must remain
  `UNCHECKED` and source failures remain present.
- `StagedSourcePreparationBlobSinkTest` checks actual blob roundtrip/content identity and no-follow
  protection for symlinked output/parent paths.

The bounded Git fixture was corrected without changing its assertion: `a-first.txt` contains the
six-byte UTF-8 text `first\n`, so its one-file `maxTotalBytes` limit is `6L` rather than `5L`.

The approved direction remains: existing restricted Git plumbing owns NUL-safe flattened tree
parsing; the reader does not recurse or call the legacy all-or-nothing `capture()`. A package-private
`GitTreeEntry` record extracted from the existing private tree entry is acceptable, not a second
filesystem DTO. The fixed-tree mapping is:

- mode `120000`: `SYMLINK`/`SKIPPED_SYMLINK` with an informational `UNSUPPORTED_ENTRY` issue;
- mode `160000`: `SUBMODULE`/`UNSUPPORTED` with an open `UNSUPPORTED_ENTRY` issue until explicitly
  excluded.

The exact Git seam is recorded in
`.workspace/source-preparation-implementation-20260925/task-2-git-api.md`: one validated
`FixedGitObjectAccess.Session`, NUL-safe flattened tree entries, sized blob inputs, and explicit
close/timeout lifecycle. No public Agent API or old v1 test has been expanded. Root owns the first
Maven run for this RED set.

## Verification evidence

Only scoped static checks/draft inspection were run after editing; no Maven was run in this worker.
The related detailed report is
`.workspace/source-preparation-implementation-20260925/task-2-tests-report.md`.
