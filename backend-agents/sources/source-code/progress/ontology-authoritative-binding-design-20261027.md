# Progress: 字段单一来源、引文消歧与候选端点修订的薄实验设计

- Status: COMPLETE_DESIGN_ONLY
- Agent role: 真实输入／原答／消费者根因核对及实验设计
- Model: 主对话当前模型；两个既有只读审阅代理复核财务及库存
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 实验设计、所属设计导航与backlog；不修改生产、当前HTML、请求或原答
- Owning plan: docs/modules/evidence-ontology/experiments/authoritative-bindings-and-evidence-context-thin-design-20261027.md
- Approved inputs: 三次定向增量的真实请求、原答、检查器和投影器，以及其已保存上游材料
- Current branch/worktree: 原dirty工作区；已保存本轮git status，保留预先存在修改

## Completed

- 已核财务原答两处PERSISTENCE与connection.sourceFields不一致；实际消费者只投影connection。
- 已核采购三条相同赋值各在两个方法出现；原答有方法名，但定位器逐条匹配，不利用所属上下文。
- 已核库存旧候选的仓库文字与库存端点冲突；RESOLVE代码允许换到已给对象，未受财务分支的端点锁限制。
- 已取得两项独立只读审阅；没有新增业务调用。
- 已完成独立复核的订正：引文优先采用现合同可表达的唯一连续段，备选才加地址；具体目标类型不能靠id和端点锁自动通过。
- 已核四个实际连续段各仅出现一次；1110文件、20冻结输入、三份实发请求／原答和两份HTML摘要保持。

## Current state

最薄设计已写：字段只提交一份、程序派生候选连接，具体目标类型另审；歧义引文先用现协议可表达的唯一连续长段，出现位置新格式只作备选；复用现有库存处置合同并明确候选端点修订权限。现有失败和当前图保持原状态。

## Changed files

- 本进度文件。
- docs/modules/evidence-ontology/experiments/authoritative-bindings-and-evidence-context-thin-design-20261027.md
- docs/modules/evidence-ontology/experiments/relation-gap-targeted-refinement-thin-design-20261027.md的后继设计导航。
- docs/supplements/evidence-to-ontology-improvement-backlog.md当前机制说明。
- 定向实验review/authoritative-binding-design-audit.json只读回执，不是生成输入。

## Verification

Python只读摘要／JSON核对通过：1110受保护文件、20冻结输入、两份既有HTML、三份准确请求／原始捕获与响应保持；旧18＋3启动不变，本轮0。四个真实连续段唯一匹配。文档定向git diff --check通过；未跑生产测试、客户构建或模型。

## Decisions

- 当前只设计，不启动第五次目标阅读，不把旧原答换合同后伪称生成成功。
- 不新建Vue解析器、数据流分析器或运行框架。

## Blockers

无阻断设计的条件；未来执行范围另行明确，旧目标追加额度不因新合同重置。

## Exact next action

交付已审设计。只有用户后续要求实施实验才按该设计准备；不自动新增第五次目标阅读。

## Resume checks

核git状态、前案frozen-manifest及call-ledger，严禁重写原答与现有图。

## Plan closeout destinations

- Durable decisions: 所属新实验设计
- Remaining issues: evidence-to-ontology-improvement-backlog.md原18／22／23
- Verification and output references: 本轮只读核对回执
