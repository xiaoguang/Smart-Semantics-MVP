# Progress: 实验机制迁入生产 T00—T08

- Status: COMPLETE_WITH_DOCUMENTED_BOUNDARIES
- Started: 2026-11-03
- Last updated: 2026-11-03
- Scope: 获批T00—T08；先一条旧关联，再完整实验机制；新增模型启动0、不重跑395、保留原答和来源。
- Owning plan: docs/plans/evidence-ontology-scoped-relations-implementation.md
- Approved inputs: scoped-relation-refinement.md、single-legacy-association实施计划及用户本轮完整执行指令。
- Current branch/worktree: codex/source-analysis-import；原工作区继续，保留已有文档改动，不切新worktree。

## Task state

| Task | State | Evidence |
| --- | --- | --- |
| T00 来源门 | COMPLETE | .workspace/scoped-relations-production-20261103/t00-receipt.json；现有正式Reader exit0，22单元正文及raw/review/端点通过 |
| T01 有限采用 | COMPLETE | 旧关联、值摘要、后继隔离、多项目/不同角色/同型及名称ID变换反例通过 |
| T02 正式执行/存储 | COMPLETE | v33计划及v28五文件正式发布；冻结旧registry认证修正；新JVM复算 |
| T03 统一展示 | COMPLETE | JSON/Markdown/HTML同地址；o34/o324两端鼠标实际打开相同itemRef |
| T04 首轮正式验证 | COMPLETE | run4b183650；守恒PASS；准备37.833s、发布36.810s、重开38.387s；峰值RSS1.468GB |
| T05 通用阅读合同 | COMPLETE_LIMITED | 三段提示、共享Schema、实际scripted请求/raw/解析/保存，真实启动0 |
| T06 分项关系/证据 | COMPLETE_LIMITED | 独立任务来源、精确叶审阅、15引文重算及27分项；未审保持候选 |
| T07 追加历史认证 | COMPLETE_READ_ONLY | 原3+1、实际request、共享预算和终态对应；不产生新许可 |
| T08 完整有限交付 | COMPLETE_LIMITED | 正式run151750b2发布、新JVM、47不同检查、实际点击、守恒及JFR流式计量 |

## Rulings and preflight

- Ruling: 用户明确禁止新增开发/审阅模型，按executing-plans和TDD由当前Agent执行/自审，不派发子代理；不冒称独立模型审查。
- Ruling: 当前非main的专用codex分支已有必需未提交设计，原位实施而不创建缺这些输入的新worktree；不提交或推送未授权内容。
- T01→T02→T03共享VerifiedScopedRelations与同一documents函数；T05新增请求不能迫使旧答改形状；T06只扩版本化历史消费，T07只读认证，不开放派发。
- 先行只绑定实际消费资源，不把未使用提示写冻结；后续新准备使用新指纹，旧冻结不回写。
- Ruling: Maven定向test仍先编译全部测试，因无关EntryCodeCollectorTest既有缺失BindingSpec/nested/filter而失败，未执行本用例，不能算T01 RED。仅用显式Java17编译本次两个测试到正式target/test-classes，再用Surefire指定类；最终生产仍走正式Maven编译，不修无关模块、不增加tmp覆盖。
- Ruling: 真实CLI首次start因新registry被用于旧v27模块而ARTIFACT_POLICY_MISMATCH，未分配运行/模型。复用既有sealHistoricalOutputStore的准确冻结registry认证，V32/V33 Reader使用同句柄的借用policy视图；不放宽receipt规则、不改旧policy。诊断parse一次/完整start一次另计，均未调用模型，原失败保留。
- Ruling: 累计新计划首次准备因实验准备器写了pretty JSON而在parseCanonical退出，未分配运行；另存规范编码新计划，不修改历史冻结。Maven必须显式使用忽略的本机Java17 toolchains文件。
- Ruling: 一次定向复验在历史身份编译尾段误启动，后续等两者全部退出；不将该编译耗时用于性能比较。正式真实数据进程均串行。
- Ruling: 一次浏览器连接失效后，重置工具连接并重绑原tab恢复，最终两端同地址再次核验；没有修改业务数据来回避页面问题。

## Current state

首轮与累计里程碑均通过。最新正式run为151750b23e1633dc72644d8c609bcc3b4ee0d6ef9ec0f58b5ab728a2965a6545，producer-v28。旧合法关联正式采用；补读分项、引文、历史资格分别保存。除新增层外derivedView及67图JSON逐值保持，七事实/三对采用/四修复保持。实际鼠标同地址、候选入口、采购属性和商品行通过。旧SVG几何未改。HTTP只监听127.0.0.1。

## Verification

47个不同直接检查通过：整轮45项，后增展示类型1项并复验展示3项，再增操作范围1项；非一轮47。正式Maven main/历史身份构建通过，三份受保护outer SHA相同。新JVM重算五文件及实际HTML通过。14实际原件摘要保持，全部既有目录/来源引用保持。正常累计准备36.622s/RSS1387216896B、发布56.063s/RSS1193922560B、最终导出36.563s/RSS1130196992B。额外FileRead诊断单列：250775867B、24394事件、无DataLoss，JDK流式聚合；恢复方法次数未埋点，不报0。真实原答/账本只读，新增模型启动0。未跑全仓套件。

## Exact next action

本有限子计划交付；当前不再启动模型、重复395或扩展来源形状。后续新语义、完整约束、授权派发、全局判同/单位、生命周期、全算法及旧SVG/读取性能按Backlog处理。父计划DEFER与全范围语义未关闭。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/scoped-relation-refinement.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Outputs: 本轮正式交付报告；原父计划不误关。
