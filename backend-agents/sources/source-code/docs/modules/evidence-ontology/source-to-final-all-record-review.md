# 全部普通记录的只读双阅读

职责边界：ALL_MODEL_RECORDS是“全部已有记录”的只读复核，不是对全部源码用途重新精确识别；首轮合法空任务和未生成的对象/关系不因此得到补缺。当前实现仍有效，原运行/验收不改；目标缺口及未实施薄修正由[第二轮精确识别设计](second-reading-precise-identification-design.md)拥有。

本接点让一次普通阅读批次中的全部实际模型记录进入同一个现有READ/盲CHECK执行，不要求操作者手写业务问题或预期答案。实现属于[源码到最终结果计划](../../plans/source-to-final-real-e2e-implementation.md)。原实施的44项直接检查、受影响10项复验及Reader另19项检查均通过；2026-11-16批次的40个LOCAL、36个联合任务、50组双阅读及545条记录见[原交付](../../reviews/source-to-final-real-e2e-delivery-20261116.md)。该批次JAR不是当前启动选择依据，整轮必须按[正式构建声明](../source-analysis-runtime-selection.md)固定。2026-11-17从零运行实际生成75项首轮、639条记录、48个二层范围；47个范围取得双答，1个范围的22条记录因派发前容量拒绝未完成，最终运行FAILED但已保存刊物并由新JVM导出，见[本轮计划与证据](../../plans/source-to-final-pinned-real-e2e-20261117.md)。全部NOT_APPLIED，模型同意不代表业务全对。

## 输入与程序动作

Runtime以`ordinaryReviewScope: ALL_MODEL_RECORDS`选择本接点。输入是正式Reader认证的Handoff、现有ScopePlanner职责、按taskRef索引的原始保存outcome，以及Runtime根据该来源冻结配置恢复的材料。恢复不采集新源码；Factory使用原manifest/task、投影规则和准确先决结果恢复同一份`PreparedUse.input()`。

例如同一职责含LOCAL任务的一个实体、REFERENCE任务的一个关系时，Composition按实际`nativeRef.taskRef`分成两个材料组。它保留原职责引用，并由职责、拥有者及实际recordRefs确定各组的独立任务标识。每条记录生成一个`MODEL_RECORD`问题，选择原记录实际存在的`businessName`、`meaning`、`relatedRefs`、`conditions`、`evidence`、`limitations`、`details`及关系端点字段。字段值错误、未知或为空不构成业务拒绝条件。

公开准备入口为`prepareAllReadingDrivenClaimReviewGoals(handoff, scopes, savedMaterialsByTask, restoredMaterialsByTask, model)`。四参数重载只接受未压缩或v1的原模型输入；共享阅读投影必须显式提供恢复材料。Composition先用原capture receipt校验outcome与prepared哈希，再校验恢复材料的task/kind及`readingProjectionReceipt.validationBasisSha256`。非投影输入必须与原出站输入完全相同。缺失或漂移的真实认证材料不能通过换名或推断字段获得权限。

ScopePlanner已知的来源不可读或没有可用职责会生成现有`BLOCKED`目标，保留原记录及问题；它不启动模型，也不阻止其他可读组。普通分支不使用`nonAdoptableRecordRefs`、effective成员、引用业务正确性等标记选择答案。整个目录没有记录时准备返回空目标；Runtime沿用明确的无记录边界，不制造问题或意见。

全部记录准备和正式重开各自只建立一次私有操作上下文：复用已拥有的目录、source packet、provenance、职责哈希、记录索引及capture查找。各材料拥有者只认证和绑定一次；各组使用共享只读来源数组的浅层packet外壳，不再为每组防御性复制或重新哈希全部来源。上下文不跨操作保留，也不增加全局缓存；单菜单输出及认证仍保持原合同。

## 模型动作与保存输出

全部目标交给同一次现有Loop。READ和CHECK读取同一冻结问题、原记录与材料；CHECK不接收READ意见。两次回答均只表达`conclusion`、`reason`和`limitations`，不能表达CORRECT或采用。

`openAllReadingDrivenClaimReviews(...)`使用同一组保存outcome及恢复材料重新生成目标，并从真实journal重开原答。最终仍保存现有五个文档；候选原值不改。新模式的receipt在`reading.answer`与`independentCheck.answer`保存各自准确回答，同时保留原taskRef、responseSha256、`AGREED`/`DISAGREED`/`INCOMPLETE`及`adoption: NOT_APPLIED`。没有回答的一侧保持缺失，不伪造UNRESOLVED回答。

单菜单普通分支及历史分支保持原receipt形状和重开字节，不因本模式补入新字段。旧Import、Completion、Renderer、模板和旧采用流程不参与本接点。

## 下游与验证

最终JSON保留全部组的意见，不重新问模型或判定业务真假。模型错误与来源/完整性错误分别保留。上次运行的普通HTML实际使用了内联字段清单页，未接入用户指定的完整页面；导出成功只证明该出口可运行，不证明指定模板已复用。当前显示目标统一归[指定模板接入设计](ordinary-reading-export.md)，模板接入及限定清理已有[正式CLI交付证据](../../reviews/source-to-final-approved-template-delivery-20261117.md)，阅读行为、原始JSON及既有回执不变。[本轮固定构建从零运行](../../plans/source-to-final-pinned-real-e2e-20261117.md)对新输入的验证另按实际状态报告，不以此前交付代替。

直接测试使用实际任务规划、模拟Provider的普通第一层捕获、正式发布与SelectedCanonical目录，覆盖四种用途的非空记录、多拥有者自动出题、稳定重建、投影恢复哈希绑定、已知来源阻断不影响独立组，以及完整意见文本与旧单菜单receipt兼容性。该模拟CLI执行、五文件发布和新JVM JSON/Markdown/HTML重开已通过；不能以此冒充本批新的真实模型意见。真实首轮逐任务请求、原答及诊断统计见[联合指标](../../../.workspace/source-to-final-real-e2e-20261116/metrics/joint-requests.json)和[首轮汇总](../../../.workspace/source-to-final-real-e2e-20261116/metrics/first-layer-summary.json)。

2026-11-16首轮实际为LOCAL40、REFERENCE16、COMPUTATION17、BUSINESS_BINDING3，共76次新启动，唯一cohort的starts/observed/finished均为76，所有回答非reuse。545条十类模型记录由LOCAL345、联合200逐类求和得到；保存状态、结构通过与contractComplete分别统计，不把引文或地址诊断改写为业务错误结论。三份B回答确已保存和正式发布，但十类记录数为0；其中两个绑定对象、三个unknown、三个未决范围和七条限制仍逐值保留在首轮response。当前ALL选择器只给十类记录生成问题，B的这些顶层字段没有成为独立二层问题，不能据“0记录”称整个B回答已被二次核对。

## 新技术材料到普通首轮的准备入口

当前从零路径由Skill选择本批正式`materialRunId`。新普通配置`ontology-use-reading-from-saved-materials`可用准确`materialRunId`及profile作为原生选择；Runtime完整认证该技术运行的请求、源码版本、发布、导航和持久化，调用已有准备器计算Step05引用、controls及manifestFingerprint，再冻结为标准普通配置。原生选择与调用者提供完整evidenceInput的现有入口互斥；不能混填来源或自己补摘要。

旧`ontology-reading-from-technical-materials`只在声明外部frontendDependencyManifest时启用共享命名输出；无此声明的新采集不能因此被要求借历史前端依赖。薄修改仅让新普通配置辨认`materialRunId`形状，并在规范化时保留显式模型投影及普通输出身份；旧原生配置和旧拒绝条件不变。真实材料仍来自该运行，外部依赖声明未提供时保持未声明。Configuration.load直接反例、正式编译和定向GREEN已通过；本批新技术运行已沿该入口实际完成普通LOCAL与联合请求的准备、执行和发布，不再是仅配置解析通过。隔离本体夹具不伪造技术owner生命周期；本次真实新材料认证与模型派发另有实际run、请求和原答，二层及最终结果仍按未完成门核验。

### 私有材料缺失的准确边界

Handoff对每个来源分别登记raw/prepared/source可读性。已知不可读的拥有者使用既有BLOCKED回执，Runtime在此判断后才打开可读拥有者的私有outcome。BLOCKED目标保留同一原生scopedReadingTask完整计划身份（协议、实际taskKey、scopeRef、scopeTaskRefs、模型配置），防止既有Loop在跳过阻断项前误归到历史10次分支；这不是材料已认证标记，不补造缺失的捕获摘要，也不派发该目标。其余共享预算与来源核验不变。独立来源仍可阅读。私有原件漂移或伪造不属于合法未知，仍拒绝。

另一个尚未动态验证的边界是：R自身可读而其LOCAL私有outcome已不可用。正式刊物保有完整typed响应及校验，已有CheckpointReader可据认证刊物构造同一个Snapshot；不能从公开directory补造。这不是本次新运行已发生的问题，不为它扩展恢复框架或改来源标记；本轮将如实记录验证范围。

## 从零运行已核配置交接

技术命令的policy-set输入不是本体Reader的完整registry。两者须由原`SourceAnalysisExecution.loadPolicies`算法转换并保持ref完全一致；证据registry又必须采用实际entry-evidence专属发布者，不能以通用technical registry代替。新运行的JSON非规范/缺ID及准确registry不匹配失败均保留在Provider前；修配置，不放宽Reader或改旧摘要。2026-11-16正式JAR已认证该次源码、339条入口及新材料，保留40个未确认页面用途并生成76项实际任务；这些任务已完成首轮真实派发与发布，未知请求仍未被强制确认。

前端正文的已有整理器需要显式`SOURCE_ANALYSIS_FRONTEND_NODE`。技术采集配置的nodeExecutable不会自动成为本体运行环境；同声明路径要在准备、执行及重开保持。无外部依赖声明时，原locator实际返回NOT_REQUIRED，本轮未补造依赖清单。新首轮请求冻结的模型身份均为`gpt-6-luna`／low／default，保存的返回serviceTier未记录时为null，不把请求值冒充返回确认。该批次后续真实双阅读及最终结果已取得独立回执；当前状态以本页开头区分的两次真实运行和各自交付为准，不能把原准备快照当作当前未完成项。

第二轮私有计划是严格规范JSON：CLI的正式codec拒绝末尾额外LF；普通配置JSON解析不代表计划字节已满足规范。Skill应从原typed checkpoint生成metadata、用既有CanonicalJsonCodec输出，随后验证计划加载，再执行start。一次真实准备在此运输门被拒，未进入材料认证或Provider；原失败文件保留，新计划不改变模型业务材料。

## 首轮LOCAL标头的准确兼容

真实第二轮完整准备在`OntologySelectedCanonicalOutcomeReader.requireHeader`拒绝本批新LOCAL刊物：原`OntologyCheckpointPublisher`明确允许SINGLE的`readingKind`为null或LOCAL，并原样保存；读取器却仅接受null。先前夹具省略显式LOCAL，未覆盖此组合。这是生产者/消费者合同不一致，不是模型错答或引文失败；读取器在扫描outcome前已拒绝。

薄修只增加该现有Reader的精确兼容：LOCAL标头接受null或准确文本LOCAL，其他字符串、空串、非文本及非空prerequisiteRuns继续拒绝。字段集合、SINGLE操作、sourceKey、scopeReceipt、manifest、task成员和计数核验不变。原刊物/摘要/回答不修改、不重读模型；保留contractComplete=false的回答。直接正例先复现失败，错误kind/先决项反例及既有不完整回答保存测试通过后，正式构建，再从同Store重新执行完整准备。


## 固定构建实跑后的材料合同后继

状态：**新模式已迁生产，实际CLI保存及独立新JVM通过。** 缺新选择的旧模式仍把basis作evidenceMaterial，records行保持category/recordRef/value。新模式用原saved view出站并保nativeRef。这是本轮改前真实断点；新模式已分别消除此重展开与原nativeRef交接遗漏，业务判断不由程序补写。

两项合并为一种新私有输入表示，详细规则只由[普通两轮阅读材料合同§5—§7](ordinary-reading-material-contracts.md#5第二轮完整认证紧凑出站)拥有：保持完整认证、复用原投影/准确读法，在已有行旁保nativeRef，READ与盲CHECK同材料，不增加业务语义校验。旧模式严格恢复原三字段/expanded，不能给旧run换输入。

联合离线测量及其未过真实消费者的限制见主设计§8；准备与恢复两处接点、Material内部构造顺序及实际出站/新JVM验收见[逐文件台账](../../reviews/ordinary-reading-contract-remediation-ledger.md)和[新实施计划](../../plans/ordinary-reading-material-contracts-implementation.md)。原22条缺答、FAILED及NOT_APPLIED保持，不把设计或少字节当作它们已经重新读完。
