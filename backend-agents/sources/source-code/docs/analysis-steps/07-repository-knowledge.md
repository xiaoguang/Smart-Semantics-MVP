# 仓库业务过程

> 固定key：repository-knowledge；目录：steps/07-repository-knowledge/。详细职责见[业务过程Modules](../modules/business-process-discovery/README.md)，当前/目标边界见[主设计](../DESIGN.md)。

## 1. 目的与输入

显式本体分支消费局部识别和同源证据，分别核对引用、解释计算并绑定业务场景。第二层使用实际首轮结果和原答开展审阅、具名纠正、已有回答采用或零启动引文迁移。覆盖、结构合同、语义审阅及准入分开记录。任务数来自实际选定任务图。默认业务过程与显式本体使用各自的材料和前置。[本体设计](../modules/evidence-ontology/README.md) · [业务视图推导](../modules/evidence-ontology/business-view-derivation.md)

Step07从完整Activity和同源原文发现可合读的业务用法，重建开始、条件、分支、对象变化与结束结果，发布business-processes.md。共享方法、同表或相近名称不是业务时序证明。

默认运行可重开历史活动与流程材料，也可从已保存代码阅读材料及活动结果进入过程管线。正式 CLI 与持久执行器核对准确材料及活动检查点。读取未闭合范围、错来源或任意取材状态时应拒绝推进。覆盖新来源、发布及独立重开的当前验收边界以对应实测为准。

来源由阅读材料检查点和活动自身的材料标识、切片及原始来源引用共同绑定。语料库按显式合同重开历史流程材料或代码阅读材料，并核对来源与模型批次。覆盖逐包处置通过其专属字段表达。[语料库](../modules/business-process-discovery/frozen-analysis-corpus.md) · [接入合同](../modules/activity-explanation/integration-contracts.md)

## 2. 内部接力

BusinessProcessDiscovery.discover隐藏目录、取材、重建与归并；BusinessProcessPublisher.publish验证封闭结果并确定性发布。两者是Step07内部Interface，不增加公共Agent方法。

| 内部责任 | 输入→工作→输出 |
| --- | --- |
| FrozenAnalysisCorpus | 完整引用→同源验证/只读查询→Activity、statement、来源和冻结文本 |
| RepositoryBusinessCataloger | 全卡片或旧目录→首次目录或全局系统认识/选材→候选/问题/清单 |
| ProcessMaterialAssembler | 清单→实际读取→一次CHECK保留/移出及一次可空补读→完整包 |
| CandidateProcessReconstructor | 完整包→事实DRAFT→WRITE→最终RULE_REVIEW→完整已审过程 |
| RepositoryProcessConsolidator | 全过程业务完整视图→关系/无损归并裁决→封闭目录 |
| BusinessProcessPublisher | 目录/覆盖/来源→验证、排版→五文件 |

旧目录仅作资料时不重跑其分片/merge；无旧目录保留首次发现。系统类型来自模型读取项目说明及全仓导航，可混合/未知；常识只提出可证伪问题，Java不设行业路由。

每候选一次CHECK，首批保留集须明确；全文按ActivityId去重，variant用法保留，context不自动变成员。原文在DRAFT前到位；WRITE只见完整事实DRAFT，最终RULE_REVIEW见同包+实际DRAFT+WRITE，返回完整processResult与私有corrections。之后无模型润色。

## 3. 结果与保存

保留目的、范围、对象、参与者、ActivityUse、stage.narrative、进入/拒绝条件、动作、状态、结果、转移、规则适用用法、知识正文、来源和certainty。引用可以来自已读context/原文，规则仍须限定用途；Java不自动判断中文蕴含。

业务过程发布有公共目录、覆盖、Markdown 及来源文件。现行三阶段私有结果保存事实起草、受约束写作、最终规则核对及局部引用映射。私有 Reader 按准确格式、身份和指纹验证复用，旧结果按原字节保留。[发布合同](../modules/business-process-discovery/business-process-publisher.md)

不同候选按全局/账户上限并行，同候选三阶段顺序、绑定不变，完整成功job立即保存，按原ordinal聚合。全部处置及归并闭合才正式发布，preview不声明全仓完成。

## 4. 失败、复用与当前状态

Step07没有自动重试；新Activity重试政策不扩展到本步。fatal停止新派发，已开始且前置合法的job排空保存，不归并/正式发布。显式新批次只复用完整匹配的三阶段job，旧pair/孤立DRAFT/WRITE不可冒充完成；不重跑上游。

合法未命中、材料不足或无法无损合并保留限制/原过程；未知ID/ref、错来源、坏Schema/Provider失败不能以PARTIAL隐藏。Activity/候选/已审过程三个分母保留，variant遗漏须语义审阅。

三阶段、系统认识、候选阅读核对、正式过程发布、保存复用和预览均已接线；新Step05来源已接到Step07内部协议与持久executor，正式运行编排已接线。历史12次请求的三例未全通过：采购最终未发送、销售用法引用非法、调拨仍有条件错误，见[实测](../supplements/cross-object-process-reconstruction/three-case-acceptance-result-20260916.md)。可读性认可不等于准确性或全仓通过。

本次收尾设计见[端到端业务交付](../end-to-end-business-delivery-design.md)：核对Activity必需范围，新增同入口导航、候选局部编码及WRITE字段限制，再从正式CLI做离线贯穿和真实样例。测试Luna/xhigh、代码Terra/xhigh、方向/设计文档/调试Astra/ultra。已批准端到端计划正在离线实施；本轮尚未运行真实业务模型或JDT，小样展示后的全仓扩大仍须确认。

## 5. 本次待评审的端到端增量

新418条必须拥有匹配自身的首次目录；当前新Step05分支拒绝旧catalogFromModelBatchId，不顺带扩建旧目录导入。全部原Activity身份保留，同packet/entry仅在导航中一起展示，模型可将多个切片放进同一业务阶段或作为支撑，不强制每条一个步骤。

Assembler一次生成可逆候选局部A/T映射，保持完整原文和两稿，复用已有$defs。WRITE只改展示字段，最终RULE_REVIEW对照原文同步核对正文与结构。新的Discovery/Prompt/私有结果升版，公共五文件、正式过程 Publisher 的排版和三个owner保持。

原NOT_COLLECTED的技术缺口、普通语义未知、必需执行未完成分别处理；不是见PARTIAL就拒绝，也不是见activityBatchComplete=true就不核对范围。样例preview先交用户看，未经扩大同意不得全仓。三阶段失败政策不自动改为Activity的阶段retry。
