# 四目标真实纠正：正式链路交付核对

## 结论和边界

**补充订正：与用户指定v6逐项对比后，确认当前产物未经过完整第二层整理，不能作为对齐v6的业务本体图验收通过。四条真实PATCH及发布/重开结论仍成立，整图交付判断不成立。详见[输出层级差异核对](evidence-ontology-bounded-four-target-v6-output-gap-20261031.md)。**

四个目标均已取得真实Luna原答、完成正式产物发布，并通过最后一个新Java进程对累计父链的独立重开和HTML导出。**执行链通过；不等于全目录业务语义全部正确或正式业务准入。** 本轮未重跑395项，未手写业务后像，未在导出后改HTML。

实际产物：`.workspace/fresh-recognition-thin-remediation-20261029/share/业务本体全景-四目标真实纠正-20261030.html`。11,452,717字节；SHA-256 `9fdd18576fc584f4550b436db9dc827768a320d3813109a2932796f3c921f8e6`。沿用冻结的business-view-v6.html模板。最终run为 `analysis-run:9d6d1d9aa214e238f5d396b6ecbdd86258a86d5ee1cf859c087b153b22658a68`。

## 逐项目标

| 目标 | 真实Luna产生并进入当前视图的修正 | 实发完整输入MB／原答字节 | 尚未解决的边界 |
|---|---|---|---|
| 付款明细到采购入库单 | billId → id；last_debt保留为金额回写结果，不再当身份连接字段；具体两端、已有回写条件和动作保持 | 0.554238／2060 | 本轮只审字段链；没有重验完整欠款算法、全部条件和全流程 |
| 调拨明细到商品 | material_id → 商品id；端点使用真实已登记定义 | 0.525535／1312 | conditions仍为空；SQL关联过滤及完整业务规则未在本补丁中补齐 |
| 调拨明细到调出仓库 | depot_id → 仓库id；调出作为关系角色 | 0.525321／1893 | conditions仍为空；完整权限、过滤和流程未重验 |
| 调拨明细到调入仓库 | another_depot_id → 仓库id；调入作为关系角色 | 0.525373／1601 | 原首轮候选与新修正仍并列；它选canonical明细，而另两条选内嵌generated明细，两套同源地址尚未统一；conditions仍为空 |

四项均没有把具体业务改成通用“单据”。仓库承担调入／调出两个角色，不要求产生两个仓库类型。这是本范围源码审阅结论，不能推成全395无泛化。

两条商品／调出关系的from不在顶层objects中，是因为明细已正确内嵌到调拨单；递归对象索引和graph.lineRef均能定位，图上从所属调拨单连接，原明细端点保持。调入关系则仍连接原canonical明细节点。不能将这两种情况混为“丢端点”，也不能因同名手工合并。

实际点击四条关系均能显示方向、连接字段、已有动作和结果；财务同时显示已有回写条件。实际点击新调拨单，能看到编号、日期、备注及内嵌调拨明细；继续点击明细可看数量、单价、金额、单位、调出和调入仓库。库存条件为空时页面没有凭空显示条件。

当前HTML保留395个主候选对象、276条关系定义。对象记录数与历史395逻辑任务不是同一分母，亦不是归一后业务本体数量。全景仍有历史重复和旧候选，不宣称已完成全目录消重。

## 为什么确认是真实流程

- 原答直接解码各实际job的ontology-raw.json，保留原字节SHA、完整请求、Schema、outcome、runtime identity及来源；不是把Root核源码写的答案送入采用链。
- 请求配置均为gpt-5.6-luna／low／fast；runtime identity确认模型及low，未回报实际服务tier，因此只声明“请求fast”。四份成功捕获区间分别约11.39／9.18／9.85／9.88秒，不是整个Java操作耗时。
- 财务成功run `6ed37762` → 商品 `4db657e2` → 调出仓库 `f3072e11` → 调入仓库 `9d6d1d9a`，每层使用前一真实完整checkpoint，全部execute exit0。下一目标准备时独立重开前一层，最后导出又用新进程重开完整四层；最终命令--run、run-output、checkpoint、最终回执和HTML哈希逐项一致。
- 第一条财务另有明确承诺的新进程ADMISSION读取通过；这份收据认证产物身份，不等于全业务准入。实际视图保留CANDIDATE、NOT_ADOPTED、SOURCE_REVIEWED、NOT_FORMALLY_ADMITTED，WITHHELD没有被改成通过。
- 本轮新增5次真实物理启动：第一次财务虽有完整原答，但程序发布失败；其失败状态和原答保留，再做真实有账本的第二轮。后三目标各一次。稳定财务2/3、库存各1次，两个已满3/3采购目标没有第四次。共享累计332/495，未通过新run重置。
- 969份原始started/outcome/raw、共429,816,715字节重新逐文件哈希，零差异。其余来源由正式Reader完整核验；不存在跳过来源换取速度。

## 已改代码与未改范围

本次恢复后的直接新增修复仅在已有 `OntologyRefinementOverlay.java` 中：按版本核验真正签发的canonical候选。v2的shortKey不能套用v3删去shortKey的比较，且该例外只开放受保护关系的准确实体端点；未放宽普通消费者、错类型、未签发候选或来源漂移。新增直接反例和既有正式消费者检查见下列回执；中性夹具RED后通过1个直接selector和2个相关正式selector，实际四目标进一步验证真实消费。

已有28文件宽整改基线不是本次全部新增，继续保留原盘点；本轮没有再增加解析器、执行框架、SAME机制、自动归一或性能缓存。私有Python只装配已核目标、调用正式Java命令和计时，不产生本体业务答案。QA只读，未改生产或HTML。

## 性能和后续问题

成功主链10段CLI累计约9小时52分钟，包含准备、执行和独立读取；不含此前失败、开发及诊断。最后一次独立重开导出1285.3951秒。最大RSS10,051,600,384字节，最大peak memory footprint13,918,375,936字节；两者是不同系统计量，不是模型上下文。本轮未承诺或宣称内存／吞吐整改通过。

继续开放：大父库重复核验成本；完整失败原答的零模型恢复；canonical／generated同源视图地址及历史候选归一；库存关系条件说明；完整欠款／状态算法；原采购满额未解决项；全395语义和正式准入。不在本交付后自动恢复宽计划。

## 核验实物

均在 `.workspace/fresh-recognition-thin-remediation-20261029/`：

- `receipts/four-target-final-html.json`、`remaining-three-formal-progress.json`及全部launch回执：真实累计run、完整checkpoint、exit、输入及预算。
- `receipts/four-target-export-content-check.json`：四份原答逐项比对最终HTML，顶层／内嵌端点区别、重复候选和残留问题。
- `receipts/four-target-html-ui-check.json`：实际关系和内嵌明细点击检查，不改数据。
- `receipts/original-model-artifacts-final-conservation.json`：969份原始文件零差异。
- `receipts/*-actual-answer.json`与`reports/*-actual-response.json`：实际回答原字节、来源核对作者与有限边界。
- `receipts/live-protected-v18-build3-freeze.json`及`build3-compiled-live-classpath-comparison.json`：不可变实际加载类，209个比较类无差异。
- `reports/canonical-endpoint-consumer-red2.log`、`canonical-endpoint-consumer-green2.log`、`canonical-endpoint-related-formal-green1.log`：有限修复的直接验证，不当全仓验收。
