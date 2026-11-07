# 页面业务类型被泛化：V8与原文优先薄实验根因复查

**这次泛化是缺陷。页面提供了业务类型赋值、来源选择与编号传递，具体类型不应被“单据主表／关联单据”替代。已查明的流程退化是：V8按逐用途登记的两端逐项建模，本次改为模型自由报告候选，再只检查已报告候选。成功实验的防漏机制没有完整保留下来。**

本次只复查冻结原件、提示词和代码，没有修改程序／提示词，没有新模型调用。对照是V8中“三具体类型／两关系”的局部成功，不将V8整份结果称为通过；它仍有公式与证据问题。此前[薄实验报告](source-first-probe-20261016.md)的失败结论保持。

## 1. 页面已经明确说明了什么

| 页面证据 | 本次模型实收材料 | 可判断的静态业务含义 |
| --- | --- | --- |
| 采购订单表单设置`type='其它', subType='采购订单'` | `R290/B263`，`sourceUnits[289]` | 该用途处理采购订单 |
| 采购入库表单设置`type='入库', subType='采购'` | `R285/B259`，`sourceUnits[284]` | 该用途处理采购入库单 |
| 采购订单选择器传入`其它/请购单`；回填检查`res.data.subType==='请购单'`后设置`linkApply` | `R292/R293/R294`，选择器连接`K243` | 有条件地引用另一种业务单据：请购单 |
| 采购入库选择器传入`其它/采购订单`，保存来源编号`linkNumber`与明细`linkId` | `R286/R287`，选择器连接`K199` | 有条件地引用采购订单及其明细 |

因此应至少建立可引用的**请购单、采购订单、采购入库单**定义，并分别表示订单→请购、入库→订单。可以另有共享父类型，不能让父类型替代这三个定义。判断依据不只是页面标题不同，还包括表单值、处理职责、独立编号引用与实际来源分支。三个定义可以共享表／类，也不要求三套物理主键机制。

这些关键页面片段在V8源文S132—S140与本次R285—R294之间仅有换行差异，内容匹配。本次泛化不能解释为采购订单／入库的代码没有交给模型。

可直接查看固定源码：[订单类型赋值](../../../.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue:383)、[订单选择请购](../../../.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue:420)、[入库类型赋值](../../../.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/PurchaseInModal.vue:427)、[入库选择订单](../../../.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/PurchaseInModal.vue:459)。

## 2. 泛化在哪里发生

核对未经修改的`response.txt`与格式化`result.json`，解析对象相等。**模型原答已经泛化，保存／汇总程序没有把三个正确实体再合并掉。**

原答有以下路径：

```text
businessCandidates[0]：BC1 = 单据主表
typeAssessments[0]：保留BC1，映射到O_HEAD
ontology.objectTypes[0]：O_HEAD = 单据主表

businessCandidates[10]：BC11 = 关联单据
ontology.objectTypes[10]：O_LINK_BILL = 关联单据
ontology.relations[7]：O_HEAD → O_LINK_BILL
carrier：DepotHead.linkNumber/linkApply
```

与此同时，`ontology.dimensions[1]`的`D_BILL_TYPE.values`已经列出`入库/采购`、`其它/采购订单`、`其它/请购单`等值。**它没有完全看不到区分；它把区分仅落成分类维度，没有落实为具体业务类型。** 这里没有候选已经具体、后续因去重被误合并的证据；可观察到的候选层一开始就是通用类型。

`BC1.limitations`写“运行时具体单据类型和字段值未知”。这个未知适用于某次提交，不影响系统存在多个静态业务类型。页面→接口的映射标为`UNRESOLVED_REQUEST`也只能限制跨层调用确认，不能否定页面中直接可见的类型赋值／来源选择。V8的A导航曾同时保留`traceStatus=CANDIDATE`和局部`certainty=DIRECT`，正是把这两件事分开。

## 3. 以前成功实验与这次的实质区别

| 位置 | V8的实际做法 | 本次实际做法 | 对遗漏的影响 |
| --- | --- | --- | --- |
| 阅读组织 | 先前V7的A导航已将11个用途分别组织为当前记录、来源记录、类型条件、编号传递和证据 | 339份材料、489条技术用途及296条连接；候选业务用途由本次模型自行归纳 | 原文都在，不等于逐用途的业务区别被保留为必答任务 |
| 候选范围 | 程序从A的11个用途两端登记22个不可静默漏掉的观察候选 | 模型自行输出11个候选，包含单据主表、关联单据等 | 具体类型没被报告，也就没有相应的后续评估义务 |
| 作答合同 | 每候选一评估；每用途一结果；保留／纠正候选指向定义；关系两端等于该用途两端映射 | “每个报告的候选”有去向，未要求每个实际业务用途都有建模回应 | 闭合检查只检查模型选择报告的集合 |
| 程序核对 | 对照外部登记的候选目录和完整A用途清单核覆盖、定义和端点 | `check_result.py:73—83`遍历回答自己的`businessCandidates` | 能发现已报告项错配，不能据此发现具体用途被整体漏报 |
| 任务范围 | B只识别导航覆盖的实体、关系、量、状态与直接公式片段 | 一次从头识别十类本体及事实／条件／绑定／阶段等完整结构 | 工作范围改变，不能视为成功实验原样迁移 |
| 结果 | 三个具体类型、两条具体关系；整份结果仍未准入 | 三具体类型0／3，两关系0／2；其他引用也失败 | 本次是回退，不是成功机制已经保留后的等价复测 |

V8的采购路径实际为：

```text
用途：采购入库承接采购订单
  CURRENT C001 → E_PURCHASE_RECEIPT
  REFERENCED C002 → E_PURCHASE_ORDER

用途：采购订单承接请购单
  CURRENT C005 → E_PURCHASE_ORDER
  REFERENCED C006 → E_PURCHASE_REQUEST
```

程序只是登记A的端点观察，业务标签是前一模型根据源码形成的待核对结论，并非JDT直接识别出的本体，也不是可信验收答案。V8的B仍需回原文纠错。**那份A导航承载了已经完成的一部分业务识别工作，不能把它当作纯技术目录删掉后，称识别任务没有变化。**

V8复用了旧A，因此当次只有一次新的B调用；从零获得A再做B包含两个模型任务。新设计要求单包一次调用，不能靠偷偷恢复额外A调用或注入旧A答案来声称方案通过。需要保留的是按页面用途、类型分支和两端职责识别的约束，具体如何放进同一次任务仍需设计和验证。

## 4. 从页面角度看，输入组织哪里仍然弱

本次`R285`与`R290`完整保留，但它们的普通use分别只有`purpose=FUNCTION`；页面use为`purpose=P1/P8`。这与V8中的“当前记录是什么、来源记录是什么、各自类型条件是什么、编号如何传递”的一项业务用途并不等价。**两边都叫uses，语义不同。**

页面代码中共享提交方法会调用`this.classifyIntoFormData(allValues)`再`this.request(formData)`，但已保存观察和本次连接均没有明确连上两份页面自己的`classifyIntoFormData`实现。这增加了模型重建页面上下文的工作；并非原文中的静态区别消失，更不能据此将两种业务合为一种。

另一个确实存在的上游缺口：保存的请求目录列出了`PurchaseApplyModal.vue`，但该页源码未进入E116阅读包。固定文件确有`type='其它', subType='请购单'`，见[请购页面原文](../../../.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/PurchaseApplyModal.vue:266)。这个遗漏在薄适配前的材料中就存在，不能称为“请购创建页已完整提供”。订单页的请购选择器和`linkApply`分支已支持把请购识别为被引用业务事物；完整请购创建行为仍需该页正文。它不能解释为什么已有完整类型赋值的采购订单和采购入库也被泛化。

## 5. 根因判定与边界

**已查明的主要设计缺陷：**保留了“不泛化”“候选→定义→端点”的要求文字，但把成功实验的**输入用途覆盖→两端候选→建模决定→具体定义→具体关系**收缩为**模型自报候选→检查自报集合**。当前实体泛化直接违反约定；通用候选仍可自洽地通过候选层局部检查。本次HTML语义验收正确拦下，不能说程序已发布了泛化结果。

**已查明的辅助输入缺陷：**页面分组只是技术来源分组，尚未保住成功实验中当前／来源及类型条件的组织作用；动态共享方法缺少具体页面实现连接；请购创建页面正文缺失。分别解决，不能归结为“再提醒一次模型不要泛化”。

**尚未隔离的因素：**两次均为`gpt-5.6-luna/high`和登录态Codex CLI，但V8 B输入0.472845 MB、回答0.051975 MB，本次输入0.609729 MB、回答0.113923 MB；上下文、任务范围、导航与合同同时变化。更大范围和编码负担可能影响漏报，但没有控制变量实验证明其贡献，不能据此断言模型能力不足或上下文超限。

后续修改应让实际页面／请求／类型分支有明确的建模去向，并检查输入用途的覆盖；是否属于独立实体／子类型、是否业务同义仍由证据判断。不要恢复全体技术位置必答，不把页面名称机械转为实体，不写死请购／采购等行业答案。这里只提出修复方向，**没有修改合同、增加模型轮次或证明修复有效**。

## 原件与核对点

- [V8 runner](</Users/yexiaoguang/Documents/ErpMock/ontology-luna-v8-definition-probe-20261016/run.py:36>)：登记每用途两端，并把完整A和候选目录实际拼进B。
- [V8提示词](</Users/yexiaoguang/Documents/ErpMock/ontology-luna-v8-definition-probe-20261016/prompts.json:3>)、[V8用途与候选核对](</Users/yexiaoguang/Documents/ErpMock/ontology-luna-v8-definition-probe-20261016/postprocess.py:55>)、[V8局部成功／整体失败判定](</Users/yexiaoguang/Documents/ErpMock/ontology-luna-v8-definition-probe-20261016/evaluation.json>)。
- [本次输入](../../../.workspace/source-first-luna-probe-20261016/reading-packet.json)、[实际提示词](../../../.workspace/source-first-luna-probe-20261016/instructions.txt)、[原答](../../../.workspace/source-first-luna-probe-20261016/response.txt)、[候选检查代码](../../../.workspace/source-first-luna-probe-20261016/check_result.py:73)、[失败回执](../../../.workspace/source-first-luna-probe-20261016/gate-report.json)。

本次核对不重跑模型／JDT／客户构建／测试，不改历史证据；开放backlog不关闭。本页结论是已观察的建模错误和可核实的设计退化，不宣称知道模型内部的唯一心理原因。
