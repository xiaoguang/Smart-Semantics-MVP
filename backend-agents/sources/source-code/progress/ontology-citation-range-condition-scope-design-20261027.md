# Progress: 源内范围引用与条件范围保真的薄实验设计

- Status: COMPLETE_DESIGN_ONLY
- Agent role: 实际输入／原答／投影消费者审计与设计
- Model: 主对话及两个既有只读审阅代理；不启动业务模型
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 新实验设计、前案导航及backlog；不改生产、前案图、协议或原答
- Owning plan: docs/modules/evidence-ontology/experiments/citation-range-condition-scope-thin-design-20261027.md
- Approved inputs: 单一字段路径实验的实际请求、原答、校验与冻结投影器；原G保存的来源定位材料
- Current branch/worktree: 原dirty工作区；已记录git status，保留预先修改

## Completed

- 确认采购6处、库存1处重复引文及财务2处方法对象名误抄。
- 确认财务原答operationScope／kind／evidence／limits已经分开，投影器丢失范围与类别。
- 已取得两项只读审阅，核源内行范围能力和物理来源证明边界。
- 只读实测完整行前缀开销：采购15688B、财务4120B、库存3944B；不是新请求或模型调用。
- 新设计完成；两项独立只读复核均无必须修项。
- 前案设计导航与backlog同步；没有改前案协议、HTML或原答。

## Current state

设计已完成：把逐字复制交给程序、让模型选连续范围；条件优先沿用原答结构，不添加机械语义分类或按中文猜阶段。尚未实现、尚未发模型。没有恢复原生产plan或改变354／495预算。

## Changed files

本进度；citation-range-condition-scope-thin-design-20261027.md；前案设计11.6导航；backlog后继设计说明；.workspace/ontology-citation-range-condition-scope-design-20261027/actual-input-audit.json与最终守恒回执。

## Verification

最终只读摘要核对通过：1110受保护文件、20原冻结输入、270份G／T旧实物及104份当前实验实物均保持；当前HTML、原答和请求不变，累计354启动不变、新业务调用0。两项独立审阅无必须修项；文档定向git diff --check通过。未跑生产测试、客户构建或395任务。

## Decisions

- 不再以“强调更长引文”作为主要修复；新引用合同移除模型手抄quote。
- 源内行地址不等于物理文件行号；不同业务用途和同正文的多个来源不合并。
- 条件保持kind、operationScope与出处；限制不是布尔条件，后续操作前提不变成引用前提。
- 当前只交设计；原354／495启动账不改，不追加阅读。

## Blockers

无设计阻断；全自动判断条件适用操作／业务语义不在本次能力承诺。

## Exact next action

交付设计和实际根因说明。后续实施／新阅读另按明确范围，不在本任务启动。

## Resume checks

先核前案ledger与frozen-manifest；不得回填旧引文后宣称模型成功，不重启已结束请求。

## Plan closeout destinations

- Durable decisions: 新薄实验设计
- Remaining issues: evidence-to-ontology-improvement-backlog.md原18／22／23
- Verification and output references: 新只读审计回执；前案实物保持
