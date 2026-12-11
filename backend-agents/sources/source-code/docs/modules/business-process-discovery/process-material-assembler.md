# ProcessMaterialAssembler

## 目的与内部Interface

把模型选择的Activity和同源原文变成自包含ProcessReadingPacket。内部collect/assemble执行确定性读取；一次PROCESS_READING_CHECK由Discovery使用现有Provider调度。不是公共检索接口，也不新增语义解析器。

当前旧Activity/M10/冻结文本取材已实现。[FrozenAnalysisCorpus](frozen-analysis-corpus.md)也能从验证后的新Activity provenance、Step05 packet和同snapshot冻结文本解析实际来源，并隔离packet-local短ref。M11 v3 reader、ProcessDiscoveryRequest/Result、Publisher和持久Step07 executor已有独立Step05分支；正式CLI选择已接入，完整新来源端到端回归仍需补齐。任何运行接线都不得把新Step05强转M10。

## 首批实际读取

完整Activity按ID取一份，保留目的、对象、参与者、输入、条件、步骤、结果、规则、公式、问题、限制和全部原字段。所有(ActivityId,variant)用法及context身份分别保存。声明为context不自动成为成员。

读取请求可选已有SourceRef、文件范围、全文或字面量搜索；purpose说明调查问题。每个实际片段按请求/返回顺序分配R1…Rn，保存requestId、purpose、真实范围/文本、complete、preview、totalLineCount、遗漏/未命中原因。一次搜索多命中可分别选择；未命中不造R正文。

当前Step07仅INITIAL WHOLE_FILE超过120行时返回真实前120行导航预览，标preview=true/complete=false；小文件完整，SUPPLEMENTARY WHOLE_FILE仍完整。CHECK外层savedSourceLocators给出同文件已有M10来源ref/真实完整范围和前8行原文，只是定位目录，不混入已读sourceExcerpts。保留预览R只保留该预览，不偷偷恢复整文件。该既有导航约束不用于新Activity的语义slice，后者见[大材料阅读](../activity-explanation/large-material-reading.md)。

## 每候选一次CHECK与补读

每个进入重建的候选必须有一次模型CHECK；Java不判断是否充分。输入含调查背景、实际完整Activity/原文、R记录、未命中/预览说明、全仓可召回导航及完整文件目录。

CHECK输入不重复已完整提供Activity的导航卡；未读卡仅省terms，仍可由名称/目的/对象/来源召回。CHECK副本可省不用的statementDirectory；完整原Activity及最终DRAFT包仍保留它。实际已读Activity与未读导航ID并集必须是全体，不按候选成员名单缩小召回范围。

响应：

~~~text
name / purpose / scope                 required但可null；null沿用原值
activityUses                          完整最终非空集合，含activityId/variant/role
contextActivityIds                    完整最终集合，可空；空不表示沿用
retainedReadingRecordIds               首批实际R的完整保留集，可空；空表示全部移出
supplementaryRequests                  一次补读，可空
unresolvedQuestions / selectionNotes   具体未知与保留/移出/补读说明
changedActivityDispositions            仅必要增量，移出最后成员必须明确去向
~~~

先选择R，再按相同真实来源去重正文、合并所保留目的。首批原记录不删除、不重读；同一片段来自多请求时保留任一R即保留原文。新增完整Activity与context随补读取回。补读后不再第三次选材；仍缺则具体限制。空补读不表示材料充分。

## 最终包与调用

已交付的process-reading-packet-v1含candidate、完整reviewedActivities、唯一statementDirectory、实际sourceExcerpts与readingLimitations。本次候选生成改用v2：同样保留完整Activity及实际原文，但statementDirectory按A/T局部编号记录owner与字段位置。包内来源来自实际已读allowlist，不来自旧候选/M10 owner边界。ActivityUse.activityId须在最终成员内，stage/rule用法须属于本过程；statement owner不改，context/新冻结文本可作为依据。

DRAFT外层实际输入另带investigationContext和readingSelections，分别保存问题/系统假设与实际用途/选择metadata；不重复片段或重新发送移出原文。最终RULE_REVIEW复用同一完整外层输入并加actualDraft/actualWriting；WRITE仅收完整actualDraft。

允许只去掉重复表示：完整Activity不再附一份逐字段statements文本；handle集中在statementDirectory；响应Schema相同allowlist用根$defs/$ref复用，required/enum/未知ID拒绝不放宽。不是有损业务摘要。

每阶段核对实际序列化输入、Prompt、Schema和输出空间。完整包或最终核对超容量时不静默截断、不删条件/公式、不自动补料循环；保存实际完成内容与明确未处理/失败原因。

## 保存、当前状态与测试

选择/检查为process-reading-decision-v2/producer v4；CHECK Prompt 已升v5，历史v1/producer v3仅严格读。实际R、预览、导航、最终保留、背景、Schema/Prompt和绑定参与指纹。新Step05来源可从M11 v4重开后经显式ProcessDiscoveryRequest进入同一Assembler，历史M11 v3仍按原合同读取；同入口导航已接线并通过直接测试。本次剩余缺口是局部编码及正式贯穿验证，不是另造Assembler或把Step05包装成M10。

定向验证应检查全文/公式/条件不丢、多variant共享正文、真实行段、空保留/空补读、context引用合法但非成员、未知R/ref拒绝、重开与零上游调用。来源/容量结构正确不表示真实语义充分。

<a id="本次目标候选局部引用编码与完整包v2"></a>
## 候选局部引用编码与完整阅读包

在CHECK结束、实际补读完成后，对封闭包构造process-local-reference-map-v1：按全局稳定顺序建立A→真实Activity、T→(ActivityId,field,index)原statement、S→真实SourceRef。仅模型投影使用短ID；私有映射保留真实来源身份。F/R负责选材定位，process/use键另有命名空间；阶段沿现有(processLocalId,order)，不新增stageLocalId。

process-reading-packet-v2保存同入口关联和编码合同；完整Activity文本只保留一份，statement目录用T定位原字段，不再重复字段正文。该目录不是摘要，模型能从完整Activity找到对应文字。编码贯穿候选成员/context、完整Activity、statementDirectory、Schema、DRAFT/WRITE/RULE_REVIEW；只改结构化ID字段，绝不全局替换业务字符串。

现有根$defs和RULE_REVIEW包装提升已经实现，应继续复用。新枚举用短A/T，$ref仍指根；无来源时allowlist为空的引用必须被最终校验拒绝，不能放任任意字符串。三阶段共用一份映射，raw响应不改；保存前按字段解码，再执行原来源归一化、身份生成和parser。

未读导航继续全仓可召回，已读Activity附来源组/入口键，context与成员目录明确分开。全文按ID去重不删除variant，也不因同入口就只传一个切片。重复来源只合并完全相同字节与范围，所有读取purpose保留。

容量观测记录编码前后实际input、Prompt、Schema、两稿及输出余量，不能只算字符串ID节约率；最后仍超容量即保留已生成稿和明确原因。不得为适配模型删任一稿件或增加自动摘要/层层聚合模块。

直接测试：不同候选均有A1/T1不串源；A10不按前缀映射；业务正文恰好含A1/T1字符串不被改写；完整包编码/解码业务内容一致；多variant与候选拆分保留；改变映射或输入使相关复用失效；实际最终核对保留原文和两稿。

实现状态：`ProcessLocalReferenceMap`已作为候选包私有值对象接入过程输入和最终结构化引用解码；104项直接Step07回归通过，包含A1/A10、同名局部编号不同真实身份、完整包/源码传递、重开复用与来源归属。真实模型的上下文容量及完整本地CI尚未验收。完整Activity自带但本次未展开的来源保留可逆短编号，输出Schema只允许本次实际展开的`sourceExcerpts`，不能把未读原文当作已核对来源。

## 明确选择语义发布格式

语义配置 `repository-run-with-reviewed-business-publications` 通过独立的输出策略选择已审活动与业务过程格式，输入策略显式提供。过程生产者使用 `reviewed-business-processes-with-source-index`，五件文件的地址、内容字段及阅读算法保持原合同。Reader 由已认证生产者决定准确格式，Markdown 仍使用带来源索引的同一渲染规则。旧配置、旧读取与旧公开 Java 构造方法保持。实际状态以语义命名执行记录为准。


## 同批新 Step05 的 CLI 输入

正式 Process 需要同源且完整的 Activity 输出。旧目录合并会把全部活动卡片连同分片结果组成同一个请求，容量只在分片调用后检查。用正式重开的 283 条活动经原编码复验，仅活动卡片及空分片占位已有 620,142 字节，超过配置的 256,000 字节。该下界尚未计入来源组和实际分片答案。 [实测与当前状态](../../plans/java17-default-and-full-e2e.md#activity-零调用恢复与剩余执行条件)

新分片路径在提交首个任务前计算各片草稿、各片审核、合并草稿、合并审核和全局选材的容量。计算使用各阶段实际提示、Schema、输出限额、Provider 容量参数和 CLI 输入上限。预留合并输出时也计算审核收到的实际草稿和选材可能接收的两份目录答案。有界请求的回复还会在进入下一阶段前按规范 JSON 字节检查，读取已保存回复时使用相同检查。

分片继续读取完整活动。全局合并用短活动编号、名称、用途及来源组位置收录所有活动，并读取已审分片目录。全局选材沿用同一编号，保留各活动准确来源选择、完整文件菜单及项目说明。编号关联已认证的原活动、原包、入口、切片和来源。只有已定义的活动引用字段被转换，原说明字符串不参与转换。恢复正式编号后沿用原解析、覆盖、取材和发布，历史目录读取仍走原合同。 [合并推演及验收](../../plans/java17-default-and-full-e2e.md#process-在首个分片前验证完整容量)

正式 Java 17 构建用模拟 Provider 验证了两端。超限的合并在首片前拒绝。418 条夹具活动经 14 片合并和全局选材保留全部身份及来源组位置，包含同名不同活动。另一个三片夹具通过正式执行器和发布器，新 JVM 重开目录、活动处置和来源索引，与原未分片夹具逐值一致。验证使用现有 Publisher 和 Reader。

Step05 的整份 Mapper 引用在最后一个 LF 后用结束游标计行。Process 确认引用类型为整份 Mapper、包内保存的原始 XML 等于同源冻结全文、且声明只比物理行尾多该游标时，以完整原字节建立引用并保留原地址及声明行范围。其他越界行区间继续拒绝。普通 `SOURCE_REF` 阅读复用已核正文。文件预览从原物理行数超过 120 的文件中回取最多 8 个片段起始行，因此不请求该空游标。

用正式 Java 17 构建和独立认证的真实 Step05、冻结源码及 283 条已发布活动运行容量门。35 个来源包与 4,214 条原编号映射均可核对，1,723 条实际引用逐项重开并保持，当中包括 63 条 Mapper 结束游标。合并按最低回答预留需要 100,816 B（草稿）和 118,942 B（审核），分别低于 196,185 B 和 196,397 B 可用容量。全局选材固定输入已经达到 253,826 B，含 686 个文件与三份项目说明。配置预留输出及 Provider 开销后可用 123,203 B，固定正文仍超 130,623 B。Process 在首个分片前拒绝，Provider 派发为 0。完整 Activity 准入和全局选材容量仍是实际 Process 发布的前置。 [真实容量回执](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-formal.json) [来源守恒回执](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-283-source-link-audit.json)

`execute-step --target repository-knowledge --material-run RUN --technical-config ABS_CONFIG
--activity-model-batch ACTIVITY_RUN` 从相同的认证材料及准确 Activity checkpoint 进入原
`ProcessDiscoveryRequest`。程序核 R0、材料完整引用和 Activity checkpoint 的实际拥有者；
已认证的准备源码 reader 交接原冻结正文，不用 Git reader 解释 PREPARED_SOURCE。
原构造器继续核实际 material packet/entry 集合、所需 slices 和 Activity 完整性；
不完整结果拒绝进入流程发现，不把输出标志当成实际覆盖证明。
多 run 技术认证由现有技术 Runtime/Reader 完成，历史材料保持原 codec。
验证状态见 [B1–B3 进度](../../../progress/java17-b1-b3-engineering.md)。


Process Publisher 的旧 Step05 descriptor 门仅接受 v1；当前真实 v2 材料须按已有 v2
Reader/descriptor 读取。对该分支，用 Activity receipt 的准确 upstream material artifacts
核对引用，保留各 run 自己的 controls；技术材料 controls 不能代替 Activity controls。
旧 v1/M10 保留原 controls 相等门。实际 CLI 反例为
`BUSINESS_PROCESS_STEP05_PUBLICATION_INVALID`，修后须在新进程查询正式 Process 产物。
