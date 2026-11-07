# Progress: 原395项证据本体识别薄实验

- Status: EXPERIMENT_EXECUTION_COMPLETE_SEMANTICS_PARTIAL
- Agent role: root experiment execution
- Model: gpt-5.6-luna/low；已有launcher请求Fast，实际加速比例未观测
- Started: 2026-10-20 11:55 UTC
- Last updated: 2026-10-21T02:43:26.929680+00:00
- Scope: 395准确任务、31入口，93 LOCAL／205 REFERENCE／31 COMPUTATION／66 BUSINESS_BINDING
- Owning design: docs/modules/evidence-ontology/all-evidence-v2-execution-20261020.md
- Worktree: 既有工作区；只修改私有实验适配和所属文档，保留预存及范围外改动

## 当前结果

模型调用已于2026-10-21 00:45:12 UTC全部结束，不再追加调用、第四轮或新记录读取机制。准确395项已执行到处置终态，统一采用于01:15:20完成：390份候选、5项B未取得候选，范围外633历史候选保留。390不等于全部业务语义通过；正式准入0。

93L、205R、31C都有候选，B为61/66。31份候选保留范围限制（15直接、16继承）；359份没有该限制也不自动证明整个用途完整。342普通原答Schema有效，48个R为显式组合的真实物理阅读、没有单一整答raw，不能称其整答Schema通过。289份有当前绑定的模型审查意见，101份候选无当前绑定的整份审查意见；384条意见不等于已确认业务错误。

最终报告session46133已自然退出0。5045调用目录中5039派发终态明确：4969成功、70历史失败，另6目录仅预检或计量；无未知在途，峰值6。所有已授权阶段的三轮上限分别检查，历史开销保留，不借新阶段重置成本。session46789已自然退出0；最终summary确认selectedExecutionVerified=true、395/395核验、binding错误0、verificationIssues为空、selected未结束0、输入稳定。Base保留2314原索引并不证明wholeRun；准确395 wrapper才是本次完成门。当前无活动模型或核验进程。

## 已完成的实际闭环

- 主恢复池68/68确定终态，session13585退出0；旧1GiB进程在可证明无在途/无写句柄并保留旧phase后安全交接12GiB，旧失败不改写、不重放未知STARTED。
- 18项原MISSING初次物理补读全部取得真实audit、generation、review，54次实际调用峰值6。独立严格核验18/18完整、18/18可供overlay。这里只使用原来未派发的initial，不新加逻辑任务或修正额度。
- 10份零模型record overlay、R040已有不可变快照和Mixed Bcf27真实初答共12份严格采用。完整真实原答及来源均保留，程序组合不冒充模型整答。
- 原3采购实体及2来源关系在专项实际输入/typed父答中具体闭合；数量B仍有单位/粒度/来源诊断，不能据此称采购全部通过。

## 剩余问题与用户收口约束

后续用户要求详细解释，零Provider只读核查确认3份当前R的业务类型/端点描述错配（R701cec、R6df738、Rb757），其中有关系层面类型混同；B45操作数同量、C0b010过滤结构遗漏。5个当前fatal模型旗标不等于5份已人工确认。当前结果仍语义partial；原395终态、原件、采用与最终来源核验保持。详见followup-semantic-explanation-v1，未启动修正或生产修改。

五项无B原因分别见final-five-no-answer-debug-v1/report.md：固定比较NO_LINK、PROVIDED但结构空关联、以及已有实际关系因整份unsafe未被读取。五项均未证明业务本来不应有答案；R132只用了两轮且无具名错误组，不统称五项三轮耗尽。用户要求向前完成、结束修正，剩余槽不再使用。

普通Named准确记录读取与整答准入耦合的问题留backlog；在5个无B中确认1个固定关系、3个历史原答版本，影响1个B，不声称全395只有此1项。新闭合字段/Source2和Mixed分支各有支持边界，不能直接绕过该缺口。最大输出格式故障族、重复来源核验、内存和正式生产迁移仍开放。

## 验证与保留

当前适配的直接RED/GREEN、真实调用收据、实际来源闭合及代码冻结见所属设计和delivery/preservation-index.json；未运行全仓测试、JDT/前端/SQL分析、客户构建或数据库。最终独立核验内部调用Base一次，不另跑重复Base，不与其它重型命令并发。

保留所有原始材料、逻辑/实际请求、Schema、raw、失败、unsafe提案、修正版、物理part和历史版本；selected只是索引。最终交付目录report/index.html，剩余5项原因final-five-no-answer-debug-v1/report.md，保留清单delivery/preservation-index.json。临时进度保留供尚未迁移的正式框架工作衔接，不扩大原17项有限关闭及8项开放义务。

## 下一步

本次实验执行及交付核验结束；正式迁移、全部业务语义和开放backlog继续由原计划持有，不自动启动。仅交付已保存结果及明确缺口，无新模型调用或机制开发。
