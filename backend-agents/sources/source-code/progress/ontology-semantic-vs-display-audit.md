# Progress: 本体识别与展示归并全目录核对

- Status: COMPLETE
- Agent role: root / read-only data audit
- Model: inherited main conversation model
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: 核当前正式目录的对象边界、父归属、显示折叠、别名与未决对应；区分阅读原答、历史定义、已审决定与纯展示。不得修改生产代码、正式数据或HTML。
- Owning plan: 当前用户要求的全目录核对；不恢复父计划及模型运行。
- Approved inputs: 当前v25正式目录、正式机器阅读与HTML、已有原答/决定、相关只读源码。
- Current branch/worktree: existing codex/technical-analysis-cli-vue-deps; preserve pre-existing work.

## Completed

- 已定位78对象、195关系、67图及当前归属/别名/分组各数据集合。
- 独立复算22父声明=19历史+3同源声明；20子对象/67不同关系/698次边在57图折叠，未发现无法解释的端点。
- 核历史70→当前69历史+9current：o90/o118有明确内容视图决定；采购类型有source-reviewed显示决定，均不冒称全局SAME。
- 核全aliases、关系显示组、角色回执、数量说明及未决比较，分母不相加。

## Current state

审计与交付文档完成；代码、原答、正式目录和HTML不变。真正应归并的语义总数仍需通用阅读结论，未据无parent数量捏造错误率。

## Changed files

- This progress file.
- .workspace/ontology-semantic-vs-display-audit-20261102/audit.json
- docs/reviews/evidence-ontology-semantic-vs-display-audit-20261102.md
- docs/modules/evidence-ontology/business-view-derivation.md: 9.6 factual audit link
- docs/supplements/evidence-to-ontology-improvement-backlog.md: existing semantic/display obligations clarified

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| read-only catalogue inventory | inspected | 78 objects / 195 relations / 1578 records |
| independent graph projection calculation | verified | 1462 appearances; 698 parent folds; all denominators close |
| historical seed content/type decision inspection | inspected | GROUP_CONTENT_VIEWS_ONLY and GROUP_TYPE_VIEWS_ONLY; not model raw / global SAME |
| receipt denominator, identity and SHA check | verified | catalogue unchanged; 78 unique object refs; 22 parent declarations |
| independent bounded report review | inspected | no mandatory findings; no model/Java/test runs |

## Decisions

- 不根据名称、共表或外键直接推断子实体或同一实体。
- 模型原答未能定位时明确为历史来源未核，不把原始种子当raw。
- 无新增业务模型调用、无395项运行、无Java链路启动。

## Blockers

- 19 inherited parent declarations lack authenticated initial raw attribution in current memberEvidence; not asserted false.
- No unified reading-boundary decision covers every object; cannot derive a total required-merge count from presentation metadata.

## Exact next action

向用户交付计数、具体例子及未决范围；后续实现通用阅读合同需另行实施，不恢复395阅读。

## Resume checks

- Recheck exact catalogue/HTML hashes and current task boundaries.

## Plan closeout destinations

- Durable decisions: existing business-view-derivation design where facts require correction
- Remaining issues: review report and existing backlog links
- Verification and output references: .workspace/ontology-semantic-vs-display-audit-20261102 and docs/reviews
