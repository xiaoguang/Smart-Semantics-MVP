# Progress: 操作证据闭合与代码单元选择薄实验设计

- Status: COMPLETE_DESIGN_ONLY
- Agent role: 实际请求／原答排查、通用薄设计；独立只读复核
- Model: 当前设计／审阅绑定；不启动业务模型，不改原Luna配置
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 后继实验设计、当前设计导航与backlog；生产、旧实验程序和原答保持
- Owning plan: docs/modules/evidence-ontology/experiments/operation-evidence-closure-thin-design-20261027.md
- Approved inputs: 现有范围引文实验实际请求、Schema、原答、原文与已保存定位／结构
- Current branch/worktree: 原dirty工作区，Git状态保存在/tmp/ontology-range-next-design-status-20261027.txt；不修改既有生产变更

## Completed

- 对照三份实际请求及原答，确认末行已发送、Schema仍为任意字符串、检查只保证地址与非空依据。
- 财务所漏保存桥接、dh非空和实际更新均在原输入中；源缺失不是本次原因。
- 分工只读核对财务及采购／库存，未追加业务调用。
- 新设计已写，独立审阅提出的4处缺口已补齐并复核闭合：菜单生成边界、完整上下文不冒充模型补全、targetChecks局部隔离、最小实施范围和估时。
- 真实前端记录的2个代码单元与本轮源SHA／完整范围核对通过；Java调用边、Mapper绑定边和守卫全集仍未核实，不冒称已实现。

## Current state

仅设计已交付。后继最小方案为完整代码单元选择、已核前端导航对应、保存／动作局部核对和兄弟保护；尚未编写或执行新实验适配。累计357／495保持。

## Changed files

本进度、新实验设计、前案设计的后继导航、backlog末节、只读actual-io-audit.json及design-integrity.json。生产、E程序／请求／原答／HTML不变。

## Verification

只读实际JSON、程序消费者及保存结构；1110生产／测试／资源文件、E的79份实物及更早447份实物摘要保持。文档空白检查和定向git diff --check通过；未运行生产测试、395阅读、JDT／前端／SQL分析或客户构建。

## Decisions

- 不继续把“自由行号＋非空依据”当作完整证据证明。
- 先复用已有代码单元／调用事实；确实缺结构时标明能力边界，不以人工正确行号或新解析框架补齐。
- 本轮只设计，0业务调用；未来新增调用需按获准范围冻结和组合计账，旧357/495保持。

## Blockers

无设计阻塞；旧审阅代理曾容量失败，由新的只读代理分担，不影响或重试业务阅读。

## Exact next action

向用户交付根因及薄设计；后续实施必须先过零模型菜单／来源映射核查，当前不启动或修改生产。

## Resume checks

先核当前完整性回执；旧实验冻结件不可改，不能改旧原答来制造新方案通过。

## Plan closeout destinations

- Durable decisions: 后继实验设计
- Remaining issues: evidence-to-ontology-improvement-backlog.md
- Verification and output references: .workspace/ontology-operation-evidence-closure-design-20261027/actual-io-audit.json、design-integrity.json；新详细设计已含输入／处理／输出、验收、调用及上下文边界。本进度作为尚待实验的交接保留。
