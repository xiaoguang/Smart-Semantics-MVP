# Progress: Unit 12 scoped v4 same-start reopen design

- Status: IN_PROGRESS
- Agent role: bounded read-only analysis and handoff design
- Model: GPT-6.1 Sol
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: `prepareScopedRefinement` same-start v4 base reopen, without production or test edits
- Owning plan: `docs/plans/evidence-ontology-audit-remediation-design.md` fifth step, AUD-12
- Approved inputs: current Java code, existing direct tests, saved bounded performance receipts; no business or model invocation
- Current branch/worktree: shared checkout; unrelated repository-root modifications retained

## Completed

- Read the actual Runtime, ArtifactReader, CheckpointReader and Input construction paths. Confirmed one strict reopen in the private Runtime helper followed by two same-checkpoint module reopens in the public ArtifactReader path.
- Confirmed the existing `OpenedRefinementBase/VerifiedRefinementBase` is explicitly v2-only and cannot certify a v4 scoped base. Confirmed R/B/mixed construction needs the typed checkpoint's `verifiedPrerequisites`.
- Recorded the proposed private-only handoff in the owning design and a bounded Luna/Terra brief. Identified the existing test-local `CountingModuleStore` and reflection seam for a direct helper count without production instrumentation.
- Read Root's bounded file-size receipt after the profile-fixed zero-reading v5 start queued; updated the owning design with exact whole-process and file-size observations without attributing them to the duplicate reopens.
- Read the bounded macOS native sample from the still-running formal v5 execute and traced the separate execute-side refinement path in source. The sample has one active, unnamed thread with unsymbolized Java frames and one observed G1 humongous array allocation; it does not identify a Java method or establish a repeated-allocation cause. The start-only 3-to-1 reopen proposal cannot improve an already queued execute by itself.

## Current state

- Design and briefs only. Root's actual profile-fixed zero-reading v5 start reached `QUEUED` in 707.911 seconds with whole-process peak RSS 8,606,208,000B and business calls 0. Its saved v4 frozen configuration is 325,421,301B; the new v5 frozen configuration is 75,958B. These sizes and whole-process numbers do not attribute cost to the duplicate reopens; this Unit 12 candidate remains unimplemented and unmeasured. Root owns the subsequent formal execute lock. A 0.88-second native sample of that still-running execute reported 12.8G physical footprint, which is neither a Java heap measurement nor a causal attribution.

## Changed files

- `docs/plans/evidence-ontology-audit-remediation-design.md` (AUD-12 candidate paragraph)
- `.workspace/ontology-production-remediation-20261025/briefs/unit12-v4-scoped-same-start-verified-input-handoff.md` (bounded test and implementation handoff)
- `progress/ontology-unit12-scoped-v4-reopen-design-20261026.md` (this handoff)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` from repository root | completed | unrelated worktree changes and untracked module preserved |
| targeted `rg`/`sed` current Java, direct test and receipt reads | completed | same v4 checkpoint has 1 + 2 module reopens within one configuration preparation; no JVM launched |
| bounded receipt `diagnostics/unit12-scoped-start-material-sizes.json` | read only | start queued; exact elapsed/RSS and two actual frozen file sizes recorded; no heap attribution |
| `diagnostics/unit13-v5-execute-native-sample-01.txt` and targeted execute/publisher source reads | read only | 88 native samples: active unnamed thread has unsymbolized frames; one G1 humongous array allocation observed; GC workers mostly waiting. No Java stack/heap histogram because attach failed. Static zero-reading execute path performs `Overlay.apply(input, List.of())`, then Publisher independently reopens the v4 base, validates copied input/effective JSON and reapplies the overlay. These are measurement candidates, not sample-identified hotspots. |

## Decisions

- Reuse the first strict typed checkpoint inside one Runtime start to build existing Input; keep public, Publisher and fresh Reader independent.
- No v2 binding reuse, public trust token, global cache, Store or wire change. An existing test-only counting wrapper can cover the private helper; whole-start call elimination also requires source review.
- Report performance only after matched successful v5 start measurements and result/source conservation.
- Keep the same-start Runtime 3-to-1 proposal separate from current execute latency. Execution has its own authenticated v4 reopen and Publisher validation; any future reduction needs a direct execute-side counter/timing and preservation of independent publication checks, without a global cache or trust shortcut.

## Blockers

- Root's Unit 13 formal execute owns the heavy verification window. The duplicate-reopen implementation remains a separate, unmeasured Unit 12 candidate.

## Exact next action

- Root finishes the current formal execute, reviews the bounded brief, and releases the Runtime/test window. Then the already prepared Luna test is compiled and classified accurately as API or behavior RED before any Terra change.

## Resume checks

- Re-read the latest Runtime/test SHAs, Root's formal start result, current scoped policy, and the owning design before any edit. Do not replay the existing preparer.

## Plan closeout destinations

- Durable decisions: owning AUD-12 paragraph.
- Remaining issues: actual v5 start wall/RSS attribution and this private handoff implementation.
- Verification and output references: Root's eventual directly selected test receipt and matched before/after measurement.
