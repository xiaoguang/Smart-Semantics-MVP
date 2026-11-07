# Progress: 对象边界单次组成事实设计修订

- Status: COMPLETE_DOCUMENTATION_ONLY_EXECUTION_NOT_STARTED
- Agent role: root / documentation only
- Model: inherited; no business, development, review or delegated model calls
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: 更新现有实验详细设计和验证计划；不改生产或实验适配，不新增阅读，不改旧原答/决定/HTML。
- Owning plan: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- Approved inputs: 原19候选、v1请求/原答/审读、同snapshot源码、四修复与三对采用，以及用户已认可的单次组成事实与生命周期补文方案。
- Current branch/worktree: codex/rag-frontend-phase-one; preserve unrelated existing changes.

## Completed

- 核原财务反向PART_OF、正确子向原答、现有校验/隔离接点。
- 核同snapshot的DepotService.batchDeleteDepotByIds完整方法与SHA，确认仓库删除前清理当前库存；该调用方法不在已发送stock请求，不能说Luna已读过。
- 已读现有设计、计划及本模块文档规则。

## Current state

两份文档修订完成：v1实物保持，v2仅设计；一次组成事实、定向生命周期材料、身份/归属/展示分离、限定范围冲突及精确采用已写清。新增验证未执行。

## Changed files

- This progress file.
- docs/modules/evidence-ontology/experiments/object-boundary-reading-thin-design-20261102.md
- docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status / branch | inspected | unrelated dirty work preserved |
| Frozen DepotService SHA and exact method | matched | 006a2cc…67574; stock request does not contain this caller |
| Documentation links/anchors/fences and checklist | passed | 2 documents, 10 local links; future checks all unchecked |
| Before/after protected files and call count | unchanged | 697 production files, 217 experiment files and formal catalogue; calls remain8 |

## Decisions

- 不新增模型/子代理调用；本轮用户只授权设计。
- 新合同使用显式partRef/wholeRef，只表达一次组成；程序只派生反向包含说明，不猜方向。
- 生命周期按目标范围定向核，不建通用数据流或全库闭包证明；不以缺级联删除否定组成。
- 不从独立身份、多个限定方或当前显示位置推导全局父归属。

## Blockers

- 财务及库存稳定目标均已3/3，本设计不授权第四次、不更名重置。
- 历史raw不足及库存完整父范围尚未证；不能把补源存在直接写成业务采用。

## Exact next action

交付文档；未经下一步授权不修改实验适配、不启动模型、不迁生产。后续执行先读设计第11节及补充checklist，核历史额度，保留旧原答。

## Resume checks

- Read this progress and current design before edits; no Provider or Java-history commands.

## Plan closeout destinations

- Durable decisions: experiment design section11 and validation follow-up checklist.
- Remaining issues: named in same plan; no unrelated backlog closure.
- Verification and output references: documentation checks and existing immutable W receipts.
