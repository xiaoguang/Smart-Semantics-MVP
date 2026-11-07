# Progress: all-evidence contracts investigation

- Status: COMPLETE
- Agent role: Read-only contracts investigation; documentation handoff only
- Model: GPT-6 Sol / xhigh
- Started: 2026-10-20
- Last updated: 2026-10-20
- Scope: V2 request/schema, reference/binding preparation, formal RequestFactory and manifest scheduling seam
- Owning plan: Parent all-evidence V2 investigation, 2026-10-20; implementation deferred
- Approved inputs: Existing source, frozen experiment artifacts, authoritative native-graph-v1 manifest
- Current branch/worktree: Shared current worktree; pre-existing changes preserved

## Completed

- Read applicable repository/source instructions and the requested experiment classes.
- Traced sampleResponsePath to schema record-field decoration, independently of actual business prerequisites.
- Traced formal manifest recipes, exact dependency checks and the old unique-CURRENT limitation.
- Identified exact computation reuse inputs and immutable outcome requirements.

## Current state

The bounded investigation handoff is saved and verified. No implementation, model invocation, customer build or test run.

## Changed files

- progress/all-evidence-contracts-20261020.md
- .workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/contracts-investigation.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Read before edits | Existing root/web-next modifications and untracked directories preserved |
| Narrow source reads/searches | Complete | RequestFactory, V2 and Thin preparation seams inspected |
| shasum -a 256 authoritative native-graph-v1/manifest.json | Matched parent identity | 579e04721e0e85425c9588418ca7edecc7b5c6956860c79ca2689baa79ff04ba |
| Saved document wc/heading/content checks | Complete | Contract investigation contains source lineage, schema, R/B and C reuse guidance |

## Decisions

- Reuse the existing private request/provider/validation adapters; do not design a new execution framework.
- Freeze all tasks from the authoritative real manifest, not the prior 28 selected answers.
- Keep all legacy business answers out of fresh V2 inputs except an explicitly validated exact result reuse.

## Blockers

None for this investigation. Implementation and model dispatch remain outside this subtask.

## Exact next action

Parent to issue the separately scoped implementation task; preserve this handoff while the owning plan remains active.

## Resume checks

- Read this file and check Git status.
- Reopen referenced contracts and immutable artifact identities before implementation.

## Plan closeout destinations

- Durable decisions: all-evidence-v2-20261020/contracts-investigation.md pending the parent plan
- Remaining issues: Parent implementation task scope
- Verification and output references: This file and the investigation handoff
