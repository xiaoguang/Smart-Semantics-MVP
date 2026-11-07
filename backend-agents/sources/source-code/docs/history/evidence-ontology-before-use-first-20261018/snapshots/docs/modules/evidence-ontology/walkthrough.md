# 采购例子：从证据到代码合同的完整接力

本例解释[主设计](README.md)的实际输入输出。E114/E116是历史实验的入口别名，不是当前正式Java已经发布的entry文件名。下文短ref和JSON字段组合是**目标合同示意**，不是新模型回答或已经通过的完整结果；真实证据、V8结果与V11失败保持原文件。

## 1. 证据已经给了什么

历史新增入口E116的材料包含多种页面和通用后端分支。页面用途、请求和实现可共同支持：

| 观察 | 已见的具体类型条件 | 来源机制 |
| --- | --- | --- |
| 当前入库页面与订单来源选择 | 当前`type=入库/subType=采购`；来源`type=其它/subType=采购订单` | 当前主单linkNumber引用来源单号；当前明细linkId引用来源明细ID |
| 当前订单页面与请购来源选择 | 当前`type=其它/subType=采购订单`；来源`type=其它/subType=请购单` | 当前主单linkApply引用来源单号；当前明细linkId引用来源明细ID |

这些不是根据“采购通常怎么做”猜的。V8曾独立生成三个具体子类型和两具体关系，见[原语义核对](../../../../../../../ontology-luna-v8-definition-probe-20261016/semantic-review.json)。同一订单在两个用途出现，一边是来源、一边是当前；CURRENT/SOURCE是该用途的位置，不能把它改成两种通用业务实体。

原始E114/E116/E128没有完整状态比较算法；B版通过同源冻结位置定向恢复21项方法/声明/常量，合计7,450字节，另取3份XML。最终E116阅读材料405,752字节。此处不能说“原包本来就有算法”，也不能为补几个方法把381登记项全部追加。

## 2. 模块如何接力

| 环节 | 主要输入 | 必须完成的处理 | 主要输出及消费者 |
| --- | --- | --- | --- |
| 准入 | 准确Step05索引/ref、source basis和entryId | 重开核对版本/owner/排除范围，区分正式新证据与历史预览 | corpus；计划器和投影器读取 |
| 筛选 | E114/E116技术集合、排除profile | 排除后计算A/B/C及5%/10门槛，再查共享具体项频次≤20 | pair任务和实际入选理由；不是已确认关系 |
| 投影 | E116完整Java、前端用途、XML/SQL及冻结声明 | 保留实际完整实现，定向补算法，移重复表示，正文一份多用途，形成位置导航和私有sourceMap | 单包readingPacket；RequestFactory消费 |
| 首轮一次 | readingPacket、通用四段prompt和当次Schema | 同一响应做候选→评估→三类具体定义→关系/量/规则等；没有额外导航模型 | E116完整首轮、原答、诊断、容量；Step06保存 |
| 包对一次 | E114/E116完整去重材料、两份完整真实首轮、目录/映射/判定 | 核对已有定义，补证、否定或精确修订，识别本范围跨入口场景 | pair结果、correspondences/amendments；汇总器消费 |
| 校验/汇总 | 两轮结果、actualrequest、sourceMap、验收 | typed闭合、具体端点、引用和条件/阶段校验；仅显式同型/修订；冲突保留 | 候选catalog或被接受的闭合范围；Publisher消费 |
| 保存/显示 | catalog、coverage、来源、admission | 新kind原子安装/重开；artifact派生图文，同条件同事实 | 本体说明、三图和来源展开；不再调用模型 |

E116首轮已经有条件识别两条关系；不强迫它等待包对轮。E114+E116联合的价值可以只是核对查询/新增两种用途、补充适用范围，而非必须“新增一条更复杂关系”。未选中的其他包对仍是未共同阅读，不能标成无业务关联。

## 3. 什么输出才算拒绝泛化

以下只摘重要字段，省略共同证据、用途等必填字段，**不能直接发送/保存为完整响应**：

```json
{
  "businessCandidates": [
    {"localId":"c_receipt","observedName":"采购入库单","occurrenceRole":"CURRENT"},
    {"localId":"c_order_source","observedName":"采购订单","occurrenceRole":"SOURCE"},
    {"localId":"c_order_current","observedName":"采购订单","occurrenceRole":"CURRENT"},
    {"localId":"c_request","observedName":"请购单","occurrenceRole":"SOURCE"}
  ],
  "typeAssessments": [
    {"candidateRef":"c_receipt","candidateDisposition":"RETAINED","modelingDecision":"SUBTYPE","definitionRef":"o_receipt"},
    {"candidateRef":"c_order_source","candidateDisposition":"RETAINED","modelingDecision":"SUBTYPE","definitionRef":"o_order"},
    {"candidateRef":"c_order_current","candidateDisposition":"MERGED","modelingDecision":"SAME_AS_EXISTING","mergeIntoCandidateRef":"c_order_source","definitionRef":"o_order"},
    {"candidateRef":"c_request","candidateDisposition":"RETAINED","modelingDecision":"SUBTYPE","definitionRef":"o_request"}
  ],
  "ontology": {
    "objectTypes": [
      {"localId":"o_document","name":"业务单据","modelingKind":"ENTITY"},
      {"localId":"o_request","name":"请购单","modelingKind":"SUBTYPE","baseObjectRef":"o_document"},
      {"localId":"o_order","name":"采购订单","modelingKind":"SUBTYPE","baseObjectRef":"o_document"},
      {"localId":"o_receipt","name":"采购入库单","modelingKind":"SUBTYPE","baseObjectRef":"o_document"}
    ],
    "relations": [
      {"localId":"r_receipt_order","sourceCandidateRef":"c_receipt","targetCandidateRef":"c_order_source","sourceObjectRef":"o_receipt","targetObjectRef":"o_order","carrier":"linkNumber"},
      {"localId":"r_order_request","sourceCandidateRef":"c_order_current","targetCandidateRef":"c_request","sourceObjectRef":"o_order","targetObjectRef":"o_request","carrier":"linkApply"}
    ]
  }
}
```

合并订单观察必须有相同职责/实际类型条件等证据；上面省略不表示可以免填。独立同型观察可以合并，但关系里仍用同一个具体订单定义。若只有`o_current/o_source`，或者三名称只出现在父类说明里，具体实体验收失败；即使自报SPECIFIC、用途11/11、Schema通过也不能认可。

不同单包若分别定义订单，先保留`task/category/localId`。包对给出有依据的SAME_BUSINESS_TYPE及条件后，程序才能建立对应和稳定映射；不能因为名称都是订单就并。目录中的订单类型相同也不证明两份业务记录就是同一张订单。

## 4. 量、规则和指标怎样接到实体

| 定义 | 必须分别保存的口径 | 不能替换成什么 |
| --- | --- | --- |
| 请购原量/累计被订单承接量 | 对应来源单/商品，整单`SUM(oper_number)`，各自角色、过滤和单位 | 当前行剩余待办量不能当累计已办量 |
| 订单原量/累计入库量 | 对应来源订单/商品，整单`SUM(oper_number)`及linkNumber等实际过滤 | 不能把请购完成含义写成已经入库 |
| 来源明细完成量 | `SUM(basic_number)`、来源明细ID、实际类型/排除当前/反换算条件 | 不能覆盖整单oper口径 |
| 状态规则 | 无关联分批→已审核；非零原商品缺量/不足→部分；有分批且全部足量→完成；原量0跳过 | 无分批不等于完成，比例不能替代算法 |
| 两场景派生指标 | 未承接量/未入库量分别为原量−累计量；比例分别为累计量÷原量 | 不是源码已有报表；零分母、可负/可超100%和单位条件单列 |

对应结构链为：具体实体→所属基础量/角色→来源binding及完整valueSummary→有依据的quantityComparison→差额/比例各自metricRef；来源单据/商品维度引用明确对象/属性/关系。SQL没有仓库分组时，不能画出已实现的仓库进度指标。

税额和表单配置是另两个完整实现中的取值例子，不强行接成采购办理实例：逐行含税分支影响价税额，上游依赖不能漏；局部金额写表单后可能被配置回调置零并转欠款，不能把局部变量也改名为最终零值。V11补出了主要分支，但仍把可选分支误作必经前置，并混写阶段，因此完整量仍不通过。

## 5. 最后的结果及真实验收边界

输出不是“两个包有关”一句话，而是十类可引用定义、证据和用途、条件、跨轮对应/修订、未知/冲突及范围覆盖。图和说明读取同一结构，不再解释业务；类型链、可选引用、分批过程、派生指标和实际实例保持区别。

V8支持保留具体类型闭合设计；V11支持保留位置导航，但完整响应仍失败。新框架的作用是把这些发现落实为输入、合同、诊断、隔离和验收，减少同类设计错误；它不能保证任意模型总能生成正确完整答案。全部40项采购验收必须逐ID检查，不能用三实体成功代替明细、状态、维度、量与指标全部通过。
