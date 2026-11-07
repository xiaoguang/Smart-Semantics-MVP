# Progress: 关系条件、财务字段与库存漏答的薄实验设计

- Status: COMPLETE_DESIGN_EXECUTION_HANDOFF
- Agent role: 实物根因核对与实验设计；不执行新阅读、不补业务答案
- Started: 2026-10-27
- Scope: 已保存通用实验请求、原答、薄适配器和所属实验文档；生产代码及原HTML不改
- Owning plan: docs/modules/evidence-ontology/experiments/relation-gap-targeted-refinement-thin-design-20261027.md
- Approved inputs: ontology-generic-type-relation-thin-experiment-20261027的真实请求、原答、来源和诊断
- Current branch/worktree: 原dirty工作区；已读git status，保留预先存在修改

## Completed

- 核对现有Schema、机械检查、实际采购条件及纠正范围。
- 两个独立只读审阅分别追踪财务字段和库存跨轮覆盖，不改文件、不调用业务模型。
- 确认库存10条原联系三轮输入不变，回答数7／7／8；p2第二轮存在、末轮消失，l7三轮均漏。
- 确认财务第二轮已发送临时编号解析、持久字段赋值和XML列映射的主要原文；调用衔接一处正文只在菜单。
- 完成薄实验设计：选择条件增量、字段链核对、按原地址裁决及非目标保护，未实施新协议。
- 独立设计复核的两项中等问题已订正：COVERED_BY是明确的实验外层处置；旧八条中的六处引文问题保持，不以覆盖完整冒称全范围通过。
- 完成只读守恒核对：1110生产受保护文件、20冻结输入、当前HTML摘要保持；旧实验18启动不变，本轮业务调用0。

## Current state

本文件记录的是先前零模型设计核对。用户随后批准三个关系目标各追加一次，后继实验已执行完，当前累计348／495；准确执行状态见ontology-targeted-refinement-execution-20261027.md。此设计核对没有被反向改成业务阅读成功，p2旧候选和l7重复机制边界仍保留。

## Changed files

- 本进度文件；所属新实验设计、旧通用设计导航、backlog现有问题澄清，以及实验review目录中的只读核对回执。

## Verification

只读JSON／源码片段与实际消费者核对；不运行生产测试、客户构建、JDT或395阅读。`targeted-design-source-audit.json`核库存三轮同10条输入、7／7／8输出，p2缺／有／缺，l7缺／缺／缺；财务主要字段链可达及377字节缺口保持。1110文件及当前HTML摘要检查通过。

## Exact next action

后继实验已经交付，结果及原答位于新的定向实验目录；不在本设计核对任务另开调用或改生产。

## Plan closeout destinations

- Durable decisions: 所属新实验设计及通用实验设计导航
- Remaining issues: 原18／22／23 backlog中的关系与纠正机制边界
- Verification and output references: 新设计的实物证据表；历史原答与HTML保持原位置
