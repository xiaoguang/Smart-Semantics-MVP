# Progress: 业务本体逐记录修正薄实验执行

- Status: COMPLETE_WITH_EXPLICIT_SEMANTIC_REMAINDERS
- Agent role: 实验接线、执行、汇总与交付
- Model: 主对话；业务Provider固定gpt-5.6-luna/low；初始6次fast完成后，按用户最新要求后续普通速度
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 新实验W；现有Z只读；不改生产代码
- Owning plan: docs/modules/evidence-ontology/business-ontology-view-targeted-repair-experiment-design.md
- Approved inputs: 用户批准按设计执行；旧原答、源码、逐记录采用结果和审计
- Current branch/worktree: 当前工作目录的独立私有实验W；保留无关改动

## Completed

- 核对git状态和已批准设计；建立新实验目录。
- 冻结454份旧文件摘要；首批6个局部请求全部取得完整回答，无max_output_tokens故障。
- 最终投影69、Probe14、发布17、对齐13项直接检查通过；图9项通过。454份旧文件未改。
- 7包20次业务请求全部完整回答；7初读＋13局部修正，包内最多初读后3次；后续14次普通速度。
- 实际完整输入0.058913—0.165290MB；原99范围复用，未重跑395，没有生产代码修改。
- 新图83类型／233关系及全部本体类别可读；38个实际采用动作可回原答。图／来源独立复核通过。

## Current state

- 执行及图交付完成，formalAdmission=0；不是所有语义通过。T1采用真实v2，后两次类型回退拒绝；T2错绑定已纠正；T3账户/集合计算与T4实际换算改良；T5两条新边因键及引文问题未安装；人员箭头已纠正，插件外部实现保留缺口。
- 旧转账规则遗漏在许可清单外、两个新guard重复、空support、方法符号、集合owners、四上下文/四对齐及145未审子问题明确写入设计/报告/backlog，不再追加模型调用。
- 预览服务只提供graph根及白名单原件；旧99份大private-source-map不复制为附件。实际模型上下文与整批网页附件／磁盘索引分开统计。

## Changed files

- 本进度文件；W中的新实验文件。

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | 已核 | 既有无关改动保留 |

## Decisions

- Ruling: 使用用户指定W私有目录隔离实验，不创建／移动旧产物到Git worktree；源码与旧原答只读。
- 不自动生成新全量任务；无答案保留可定位理由；非致命问题逐记录隔离。
- 请求授权沿用本轮明确批准；Codex登录和状态写入能力在实发前核对。

## Blockers

- 无执行阻断。未解决语义及生产义务保留，不将其伪装为通过。

## Exact next action

- 交付W/experiment-report.md、final-report.json、final-output/business-ontology-reviewed.json与graph/index.html。后续若迁移生产，按实验设计9节保留实际闭包、许可、逐记录审阅及消费者，不重新调用已结束任务。

## Resume checks

- 读取本文件、设计、W冻结清单及calls实际终态，绝不重发不确定STARTED。

## Plan closeout destinations

- Durable decisions: 本实验设计实测章节
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: W/experiment-report.md、W/final-report.json及新图
