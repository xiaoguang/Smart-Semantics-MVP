# Progress: 业务视角本体薄实验执行

- Status: COMPLETE_BOUNDED_EXPERIMENT_WITH_OPEN_SEMANTIC_ITEMS
- Agent role: 实验集成、合同、模型执行、语义核查及交付
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 仅新私有实验目录及当前实验设计；不改生产代码和旧实验。
- Owning plan: docs/modules/evidence-ontology/business-ontology-view-experiment-design.md，用户已明确授权执行、跨业务试点通过后继续现有范围。
- Approved inputs: 609候选、777源定义、395任务/390候选、保存导航、实际来源与同版冻结源码；Luna/low/fast已登录ChatGPT Provider，最多6并发。
- Current branch/worktree: 共享工作区；实验隔离在新.workspace目录，不创建生产工作树或提交。

## Completed

- 核git状态并保留既有工作；codex login status为Logged in using ChatGPT。
- 读取原真实Provider入口与实验调用脚本；使用既有ThinModelCall，不建运行框架。

## Current state

E0—E7有界实验完成；99阅读范围全部有BUILD及首次REVIEW。225次Provider尝试、223份回答，原2次RPC失败保持。只接受5条原文审阅改善记录，其余155非目标原件保持；2组同型实际采用，4组对应待核。当前图83对象、230联系、709属性，正式准入0；两处零售／销售身份错配与部分金额／单位计算仍隔离。225实际请求字节、209表示还原、609原定义去向及7原基线已核；原395不重跑。最终152条模型补读请求未全部执行／认可必要性，语义闭环义务仍开放。交付及迁移边界见Z/experiment-report.md。

## Tasks

| Step | State |
| --- | --- |
| E0 冻结及导航分母 | COMPLETE，339入口完整映射仍明确待核 |
| E1 业务阅读清单 | COMPLETE，56为选材候选而非业务分类 |
| E2 真实闭包及直接验证 | COMPLETE within indexed refs，继承的reading缺口仍明确未验证 |
| E3—E5 不同业务试点 | 有限方向通过；非致命局部问题继续待核 |
| E3—E5 现有范围扩展 | COMPLETE，99范围；局部未通过项保留而非重试到全对 |
| E6 对齐与局部接受 | COMPLETE，1真实调用，2同型采用／4待核；原回答不改 |
| E7 业务图、语义核查与报告 | COMPLETE，56父菜单、可展开属性与业务详情；未宣称全语义通过 |

## Decisions

- Ruling: 用户授权独立实验隔离，不改生产；使用新私有目录而不复制巨大原材料到新worktree。
- Ruling: 原设计初始11及上限38仅是G=5试点预算例，实际范围以真实E1清单冻结；不重跑原395任务。
- 当前模型调用修正与复核全部计数；无答案不伪造成功。

## Verification

只运行本次薄适配的直接检查；不跑全仓、客户构建或JDT/SQL/前端分析。

## Blockers

无当前全局阻断。真实RPC1048576字符门保留，不能用“实验取消应用限额”绕过服务限制。selected-source只证明明确引用已提供且完整正文不改，不声称推导了全部代码依赖；未在原父记录中闭合的31—77个reading依赖仍记账。

## Exact next action

等待剩余BUILD；BusinessViewBatch review全部scope→run-review（最多6并发）。对具名审计问题局部修正，不超过每scope3次；E6用最终已发布JSON生成最多2请求。重建真实图、主浏览器核范围/关系/属性详情和来源跳转，完成报告/replay及设计发现。生产代码保持不变。

## Plan closeout destinations

- Durable decisions: 实验详细设计的实际发现与结论。
- Remaining issues: 新实验issues.json及实验报告。
- Verification and output references: .workspace/ontology-business-view-experiment-20261021/run-1/。
