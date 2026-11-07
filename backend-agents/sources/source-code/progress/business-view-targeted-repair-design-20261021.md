# Progress: 业务本体逐记录修正薄实验设计

- Status: COMPLETE（仅设计交付；后续实验未实施）
- Agent role: 根因核对与实验设计；不实施、不调用业务模型
- Model: 当前主对话；不更换业务识别模型
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 现有业务视图实验的剩余类型、计算、关系、引文及补读问题
- Owning plan: 用户本轮“先写薄实验设计”的请求
- Approved inputs: 现有run-1实发请求、原答、图、审计及读取适配；全部只读
- Current branch/worktree: 当前工作目录；保留既有无关改动

## Completed

- 核对root及模块AGENTS、当前设计、实际NamedRepair、RecordSelection、Normalize、Model、Run和审计。
- 只读并行复核现有消费者限制；确认整答修正、类型改义、补源后数组变化不能假装已由原消费者支持。
- 当前business-ontology.json摘要核对为2b7e0c2c06988ab182e6414f5ca80d02cf3752afd489c0d1f927c4f454c0680d。
- 完成339行薄实验设计及原设计导航；逐项写明类型、归属、阶段、关系、引文、补读、记录补丁与真实消费者限制。
- 独立只读审阅后补齐完整投影来源／精简模型输入隔离、嵌套属性保护、全typed依赖；首批6—7调用，每包至多2次，总上限12—14次。

## Current state

- 设计已交付；新增业务Provider调用0次、代码／测试修改0项。未来运行须按本设计冻结新清单，旧原答和额度保持。

## Changed files

- 本进度文件。
- docs/modules/evidence-ontology/business-ontology-view-targeted-repair-experiment-design.md
- docs/modules/evidence-ontology/business-ontology-view-experiment-design.md（仅增加后续设计导航）

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | 已核 | 既有改动保留；尚未修改代码 |
| 直接读取实物与SHA | 已核 | 当前图摘要、152条补读清单、现有消费者接口 |
| 文档静态核对 | PASS | 链接存在；12—14预算一致；图SHA未变；152请求及5处接口限制符合实际；新实验执行目录尚不存在 |
| 独立只读设计审阅 | 无剩余重要矛盾 | 仅设计审阅，不是业务语义验收 |
| 定向／全仓测试、模型调用 | 未执行 | 本轮文档修改，无运行或正确性冒认 |

## Decisions

- 本轮只写设计，新增业务Provider调用为0；不修改生产或旧实验。
- 后续以原记录加局部补丁形成新候选；不让模型重新提交整份业务结果。
- 多主体保留；身份、归属、阶段和连续出处分别检查，结构通过不冒充语义通过。

## Blockers

- 无文档阻断。后续模型运行尚未开始。

## Exact next action

- 等待用户对设计的后续指令；不因文档完成自动启动业务模型。

## Resume checks

- 重新读取用户最新范围、当前设计及run-1报告，不重启旧失败任务或重置旧修正额度。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-ontology-view-targeted-repair-experiment-design.md
- Remaining issues: 同文档问题矩阵及试点边界；不因写设计关闭任何问题
- Verification and output references: 同文档的实物、接口核对与验证章节
