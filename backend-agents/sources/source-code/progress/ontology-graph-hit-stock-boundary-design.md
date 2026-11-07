# Progress: 关系图命中与库存对象边界设计

- Status: COMPLETE
- Agent role: root / design and read-only verification
- Model: inherited main conversation model
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: 关系图设计及对象边界核查；按最新要求将手填库存到仓库映射改为阅读输出驱动的通用对象层级与展示合同设计。不修改生产代码、模板或正式结果。
- Owning plan: 本轮用户设计请求；不恢复或扩大已收口父计划。
- Approved inputs: 既有正式v25目录、公开HTML、保留原答、既有实现、用户截图及Palantir官方定义。
- Current branch/worktree: existing codex/technical-analysis-cli-vue-deps worktree; preserve pre-existing changes.

## Completed

- 核对正式目录到HTML的67图、1462边及195关系字段；未发现该交接的语义字段差异。
- 实际浏览器复现付款关系标签被相邻l3透明路径遮挡；同一目标Enter打开准确详情。
- 核对o23、o34为SUPPORT，不属于27个主对象；来源追到继承种子，首次模型raw尚未定位。
- 独立核对实际曲线锚点、透明命中层、有限避让和画布边界，写入薄设计。
- 核冻结序列号入库写仓库，但查重不含仓库；不将仓库字段推成独占父归属。
- 9.6已按framework要求修订：撤出手填库存到仓库的当前方案；由阅读输出对象边界、归属、普通关联及有据折叠决定，既有双端/内部边保护继续保留。

## Current state

通用阅读输出设计修订完成。已核首轮parent候选、后续DOCUMENT/DETAIL_LINE窄合同及部分from折叠的实际限制；生产代码、提示资源、Schema和产物均未改变。

## Changed files

- This progress file.
- docs/modules/evidence-ontology/business-view-derivation.md: sections 9.4, 9.5 and 9.6.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| read-only JSON and HTML comparison | inspected | formal/HTML graph and relation mapping unchanged |
| browser pointer hit / keyboard comparison | reproduced | label hits l3 path; Enter opens intended current relation |
| existing code and official documentation reading | inspected | native SVG; Palantir object/property/link distinctions |
| design read-back and independent bounded review | inspected | sections 9.4/9.5 complete; no mandatory review findings; no code/tests executed |

## Decisions

- 保留旧v6模板及其历史摘要；初步展示验证可以只生成数据不变的独立副本。
- 不因对象含“记录”二字删除对象，不因关联仓库设置唯一contentParent。

## Blockers

- No implementation authorized by this design-only request.

## Exact next action

交付修订设计；后续先薄接通用阅读/响应/采用/展示字段，取得批准后以不同业务小范围真实回答验证，不手填parent、不重跑395项。

## Resume checks

- Recheck Git status and document context before any later approved implementation.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md
- Remaining issues: bounded design section; existing backlog unchanged until exact issues are classified
- Verification and output references: existing official closeout HTML/catalogue and retained raw references
