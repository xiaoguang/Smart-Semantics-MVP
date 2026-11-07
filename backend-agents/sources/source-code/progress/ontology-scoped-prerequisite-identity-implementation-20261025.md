# Progress: scoped prerequisite publication identity

- Status: COMPLETE
- Agent role: implementation
- Model: user-assigned gpt-5.6-terra
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: relation request factory and runtime codec; this progress file
- Owning plan: .workspace/ontology-production-remediation-20261025
- Approved inputs: scoped prerequisite identity test and existing code; no generation
- Current branch/worktree: shared source-code workspace; target Java files are untracked

## Completed

- Read the three scoped identity tests and implemented the typed relation overload with a copied, ordered and manifest-bound prerequisite directory.
- Extracted the existing explicit runtime directory encoder and reused it in the relation fingerprint scope.

## Current state

- The supplied API RED reports a missing overload; it is not a behavioral RED.
- This is a finite preparation API change. Runtime and publisher consumption of the new overload is not established; publication authenticity remains the runtime reader's responsibility.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java`
- `src/main/java/org/sourceanalysis/app/runtime/OntologyRuntimeCodec.java`
- This progress file.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source inspection and SHA-256 | Complete | Verified placement of encoder and scope assignment; file hashes reported to parent. |
| Tests and build | Not run | User reserved them to the parent. |

## Decisions

- Existing arity delegates with an empty list; prerequisite identities affect only the relation fingerprint scope. Existing model protocol and model-visible request construction are retained.

## Blockers

- None for the bounded edit. Behavior and compatibility remain unverified until parent testing.

## Exact next action

- Parent compiles both changed classes, runs the three scoped tests and old controls serially, and independently reviews integration.

## Resume checks

- Review the scoped test and target files; preserve concurrent work outside this scope.

## Plan closeout destinations

- Durable decisions: owning response contract.
- Remaining issues: runtime and publisher integration require separate work.
- Verification and output references: parent-owned verification.
