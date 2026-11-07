# 上次完整实验：实现基线与复现约束

状态：记录已经执行的实现，不是新方案，也不是成功验收。原代码、模型原答和旧验收JSON保留；本轮只记录、核对和纠正文档解释，不重跑模型。后续实验设计见[实体绑定与场景识别实验](scene-bound-ontology-experiment-20261017.md)。

## 1．完整输入和实际范围

上次工作目录为`.workspace/source-owned-facts-20261017/`。输入来自前一版`.workspace/source-distinction-flow-20261017/prepared/`的339份真实保存材料，不重新运行JDT、客户构建或源码捕获。14主表单是E116内的用途范围，不是14次模型调用。

| 内容 | E116 | E114 |
|---|---:|---:|
| 阅读项 | 54 | 44 |
| 材料项sourceUnits | 458 | 271 |
| 去重正文bodies | 413 | 235 |
| 用途uses | 843 | 603 |
| 程序原文地址sourceFacts | 843 | 603 |
| CURRENT／SOURCE／READING scopes | 63 | 51 |
| 完整实际输入 | 0.831882 MB | 0.488443 MB |
| 实际原答 | 0.092630 MB | 0.054597 MB |
| 模型耗时 | 138.697秒 | 82.345秒 |
| 合同诊断 | 31 | 13 |

MB按1,000,000字节计算。完整输入是实际presenter请求加Schema，不含CLI内部系统指令及协议；不据此换算模型token窗口。两任务均为`gpt-5.6-luna/low`，已登录ChatGPT订阅Provider，非API；框架自动重试0，CLI可见重连提示0，未独立观测所有后端物理尝试数。

最多3个任务的原范围实际执行2单包，两个原答均无效，联合任务`PAIR-E114-E116`明确阻断、未装配、未调用。没有真实合法双首轮，所以没有完整包对实际大小。

## 2．一个适配器实际做了什么

核心文件为`owned_adapter.py`。本轮另将它逐字节保存在[只读文本副本](experiments/source-owned-facts-baseline-20261017/owned_adapter.py.txt)，SHA与原文件相同。其上游依赖、测试、脚本、请求、Schema、原答和保存记录的身份见[基线manifest](source-owned-facts-baseline-20261017.json)。该manifest不是源码快照替代物；保留原workspace及其指向的上游依赖，不得日后凭名称另造一份输入。

实际代码依赖为owned_adapter→flow_adapter→adapter_v5→adapter_v4→旧adapter，准备／检查还用row_transport。上次engineering-gate只锁定其中的flow等三项，并非全传递依赖。本次manifest另补录7项实际依赖／presenter文件的当前指纹，**这是设计复核时的记录，不追认为上次执行时已经完整锁定**。后续先用旧原答复放诊断，再冻结新实验所有实际依赖；旧收据不改写。Maven缓存、Node库及Provider二进制没有被本记录打包。

| 接口 | 输入、程序处理、输出及消费者 |
|---|---|
| `prepare(packet)` | 读原bodies、sourceUnits、uses、readingItems和sourceDistinctionScopes；按uses原顺序，对有非空正文的用途登记`{index,useRef,bodyRef}`，scope增加supportFactIndices；返回模型逻辑包。旧字段不删除，不生成业务名字。|
| `make_schema(scoped_schema, packet)` | 从实际v5-scoped Schema生成新profile；改additionalFacts及typed gaps，并同步每处事实索引说明；供发送和解析使用。|
| `legacy_schema(schema)` | 机械恢复原Schema，339份分别与原scoped Schema完全相等；没有依赖进程内缓存。|
| `validation_view(packet,response)` | 将程序原文地址还原为旧fact形状，接上模型additionalFacts；typed缺口投影为detail；仅供旧校验使用，不是模型原答。|
| `validate(packet,response,schema,prior_results)` | 先严格新Schema与目录／typed缺口／prior不可改检查，再委托旧flow校验；返回诊断、明确所有权的私有投影及真实地址映射。没有业务语义自动裁决。|
| `fact_address_map`／`prior_fact_address_map` | 区分旧检查视图虚拟`/facts/N`与真实INPUT原文目录／RESPONSE追加事实；prior按左右原任务命名空间定位。|
| `save_reopen(...)` | 新原答原样保存，连同packet／Schema／指纹、单独标记的检查视图和诊断；同答重开须诊断一致，任何原答或输入漂移拒绝。失败原答也保存。|
| `assemble_pair(task_ref,left,right)` | 必须重校验两份完整新首轮；通过旧视图复用既有装配，再恢复完整新原答；返回pair及原packet／Schema私有绑定。|

逻辑包根实际保留：`bodies/contextLinks/readingItems/sourceDistinctionScopes/sourceFacts/sourceUnits/task/technicalGaps/uses`。`sourceFacts`是源码地址，不是已成立的业务事实；843项不等于843个函数，也不等于843条业务结论。

## 3．新合同和事实所有权

实验响应profile为`urn:sourceanalysis:ontology-response-owned-facts-experiment-v1`。原v5-scoped的阅读项内观察／定义、其余九类ontology、scopeBindings、条件、量、阶段及引用合同保留。

仅改变以下职责：

1. 模型根`facts`改为`additionalFacts`，只补确有必要的细粒度连续引文；程序已登记的正文不再要求复制。
2. 所有factIndices及其变体均引用“sourceFacts前缀＋additionalFacts尾部”。前缀长为P时，模型第j条追加事实的合成下标为P+j；不能用材料数字或源码行号代替。
3. 阅读项gaps为`{kind,detail}`，root unknowns同样带kind：STATIC_GAP、SEMANTIC_AMBIGUITY、RUNTIME_VALUE、EXECUTION_OUTCOME。只有后两种未知不能成为拒绝识别已有静态业务类型的理由。

程序还原的fact.quote是对应用途的完整精确正文，observation明确只是源码存在，不自动证明断言。所有权标记为`PROGRAM_DERIVED_VALIDATION_VIEW`；原答保持新profile。程序没有补模型的factIndices、实体、关系、公式或场景。

两份新原答additionalFacts均为0。E116实际引用592个不同下标、2548次出现，其中843、17132、17187越界；E114引用393个不同下标、1276次出现，无证据下标越界，但仍有其他悬空引用。引用次数不是语义通过数量。

## 4．来源关系原有实现——必须保留的解释修正

[v5合同第5节](source-first-response-v5-design.md#5-来源关系与其他关系)已经规定：来源关系属于各阅读项`sourceLinks`，`ontology.relations`用于其他实际业务关系。量和维度可直接引用`{kind:SOURCE_LINK,readingItemRef,index}`；不要求将同一来源关系再写一份GLOBAL。

旧`adapter_v5.py`的1002—1045行已解析SOURCE_LINK和GLOBAL两种关系端点，1328—1357行已登记统一关系寻址、拥有者和`resolvedRelationEndpoints`。这是既有私有合同投影，不是自动语义合并或正式发布；1297—1299行规定任何合同错误都会返回`projection=null`。本次两份原答因此没有有效完整投影。

**旧审阅中“来源关系未进入ontology.relations，所以不存在正式关系”的判据不成立。** 旧人工JSON保留为当时审阅记录；当前关系验收须同时读取SOURCE_LINK＋GLOBAL。两个来源关系仍只达到部分语义：I28载体混写两字段；I26证据只支持选择，不足支持其保存／基数断言；重复实体定义没有统一。纠正容器判据不改变整答失败或这些实际错误。

## 5．程序原文、实际提示词和冻结请求

完整提示词在[source-owned-facts-prompts-20261017.md](source-owned-facts-prompts-20261017.md)，装配顺序是共同方法＋单包／包对任务＋输出合同。保留十类识别、业务类型／实例值分别判断、精确原文、数量口径、默认覆盖、条件阶段和派生分析边界。没有采购答案词典、HTML答案或人工验收表进入请求。

请求生成链如下，后续不能只复制其中一个环节：

1. `prepare-run.py`对全部339旧逻辑包调用同一prepare，核对旧字段、幂等、row_transport往返、Schema恢复。
2. 既有`MeasureFrozenRequests`调用正式Java `StructuredModelRequest`和CanonicalJsonCodec，生成实际request、canonical input和canonical Schema。
3. `check-gate.py`核对上游hash、原答保护、339包保真、29来源caller、原文地址、19直接测试及容量，再冻结请求。
4. `business-run.py`核对冻结指纹，以同一Provider发送一次完整请求；记录原答、事件、stderr、耗时和实际字节。观察截止900秒，不自动追加业务重试。
5. `assess-run.py`严格解析、校验、保存重开两次并比较诊断；保存程序检查视图、语义清单和终态。

同一原答已完成新profile保存重开，不能把派生旧视图冒充模型原答。完整请求一致只证明presenter层一致，不等于正式R6所有消费者已迁移。

## 6．真实材料支持与结构边界

E116实际提供以下源码，今后不能重新归因为缺原文：

| 所需证据 | E116 sourceFacts下标 |
|---|---|
| 请购／订单／入库页面提交类型 | 455／330／325 |
| 订单选择请购、条件回填linkApply | 332、333；用途地址784、780 |
| 入库选择订单、回填linkNumber | 326、327；用途地址696、694 |
| 请求、主单保存、两字段XML及读回 | 0、4、352、354 |
| 整单原量／办理量SUM(oper_number) | 423／449 |
| 来源明细SUM(basic_number)及换算 | 402、144 |
| 完整状态／常量／场景调用／写回 | 154、214、264、265、30、155 |

**正文齐全不等于语法结构齐全。** getBillStatusByParam/getRealFinishNumber来自recoveredOrigins，不在旧java.methods的controls/exits集合；三段目标进度SQL也没有旧SQL分析树。旧保存结构可用于其他已有方法／XML节点的中性导航，但不能声称程序已经自动列全这些恢复算法的每个分支、计算或可比量。

E114缺上述后端进度及新增保存方法。它有页面来源选择、回调和读回映射；其241是另一统计SQL。不能把E116后端结论补给E114。

## 7．验证与剩余范围

19项直接测试通过，最后合跑30.590秒；339原字段和正文保真、Schema可逆、29来源caller一致。独立审阅的3个实际缺陷已在调用前修复：事实下标说明残留、prior body／顺序未核对、prior真实地址映射缺失。测试RED／GREEN及有限调试差异在原workspace保留。

采购40项原人工审阅为2通过、15部分、18失败、5未建立；30财务统计范围外。来源关系容器的错误理由按第4节修正，不能沿用单一数组作为以后验收依据。13层合同、30历史回归保留ID和目的；19适配测试不是30历史业务回归全部重跑。

不删除已经有效的原文所有权、typed未知、精确来源、失败保存、版本隔离和同答复现。进一步压缩、联合阅读、正式迁移按用户要求延期；原始失败不准入正式业务图。本记录不是R0—R8全计划完成证明。
