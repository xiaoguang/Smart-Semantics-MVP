# Progress: 跨组本体统一实验详细设计

- Status: COMPLETED_DOCUMENT_ONLY
- Agent role: 实验设计与事实核对
- Model: 主会话；本轮无业务Provider调用
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 只新增实验详细设计和必要导航；不实施、不改生产或旧实验、不启动模型。
- Owning plan: 用户已确认的跨组核对、统一编号和引用更新方案；新实验设计文档。
- Approved inputs: 既有run-1/output-v2、实际请求、原答、逐定义来源、最终replay profile和当前代码的只读核对。
- Current branch/worktree: 现有共享工作区；既有无关更改已核并保留。

## Completed

- 读取适用指令、Git状态及既有分组/采纳/发布实现。
- 核对原结果777可见定义、53对象、371关系候选（3条隔离）与按名称提示的局限。
- 独立只读复核两个关系核心同义样本，核对真实用途与字段流。
- 已写独立实验详细设计，包含5组真实正反例、取材投影、通用提示、比较合同、ID映射和全部实际引用更新要求。
- 核对4份基线文件的实际字节和SHA、12个样本ID/Pointer、目录计数、本地链接及JSON示例。
- 完成独立只读设计复核；澄清代表仅决定ID/标签、对象别名允许有据判不同、映射允许自身固定点。未增加模型阶段或实现。

## Current state

实验设计文档已交付准备就绪。对象别名与关系同型分别处理，既有候选不变成已核事实。未创建新运行目录、未实现、未调用Provider；本状态只代表文档完成，不代表实验执行通过。

## Changed files

- 本进度。
- docs/modules/evidence-ontology/canonical-cross-group-experiment-design.md。

## Verification

| Check | Result | Boundary |
| --- | --- | --- |
| git status --short | 已核 | 保留既有修改 |
| 既有目录与代码只读核对 | 已核 | 不进行模型调用或全仓测试 |
| 4份旧实物实际SHA与字节 | 全部一致 | 旧实物只读 |
| 12个真实样本ID/Pointer | 全部一致 | 只证明定位及原分类，不替代新实验语义验收 |
| 777定义/11824记录及当前计数 | 与设计一致 | 774满足当前结构检查，3条保持隔离 |
| 最终本地链接、代码围栏、JSON示例及候选处置覆盖 | PASS，0错误 | 最终设计507行、37855字节；同时复核4份旧文件SHA无漂移 |
| 独立只读设计复核 | 已完成并采纳3项澄清 | 未替代未来真实运行和语义验收 |

## Decisions

- 单独实验设计，不把本轮目标写成生产能力。
- 不更改旧run-1及其已冻结设计/backlog/profile；后续运行拟用新私有目录。
- 名称/SHA仅产生线索；确认同型必须核具体身份/端点/机制与范围。

## Blockers

无。执行与模型调用不在本轮范围。

## Exact next action

交付文档链接；等待用户审阅，不自动启动后续实验。

## Resume checks

先读取新实验设计的状态与范围；当前只有文档。未来执行必须使用新目录并先冻结实际manifest；未执行不得声称模型验证通过。

## Plan closeout destinations

- Durable decisions: 新实验详细设计。
- Remaining issues: 新设计中的限制与实验发现登记。
- Verification and output references: 本进度与设计引用的既有只读实物。

本轮文档任务已完成；后续实验执行另设进度与实际回执。
