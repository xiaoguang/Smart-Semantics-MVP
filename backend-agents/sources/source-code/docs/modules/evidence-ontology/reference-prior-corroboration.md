# 联合阅读对既有定义的独立复核

## 范围与状态

本设计补充[2026-10-29薄整改总计划](../../plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md)的T3，属于同一完整REFERENCE任务内的证据与前置交接修正。解释层已加入显式补证协议、精确旧记录资格和绑定局部R/B证明。17项R/B直接检查及1项实际B-v2数量记录检查通过：准确补证的端点可在本条绑定中拥有量，旧LOCAL的全局有效引用集合保持不变。正式Runtime、Publisher和独立Reader的R3协议、物理核源和程序映射保存／重放已接线。旧v1已正式保存一次真实业务原答，并由新进程task query成功重开；该结果语义仍无效，不能据此宣布旧LOCAL已通过或正式准入。新v2的冻结协议及全菜单负例已通过直接测试，完整roundtrip仍在定向验证；必要LOCAL定向重读仍是回退。

现有REFERENCE回答已经要求`entityChecks`及来源匹配，但校验器没有使用`entityChecks`建立新依据。旧定义即使业务具体、完整源码已在联合输入中，仍会因首轮摘抄格式不合格而不能作为端点。再次生成LOCAL还会改变回答指纹及数组位置，增加调用和新旧端点对应负担。

修正是让**完整的新REFERENCE回答独立复核准确的既有定义和选择位置**，程序只核验身份、范围及来源。程序不代替模型判断代码是否支持业务含义，不重写旧回答，不合成另一份R，不增加导航轮或实体全排列。

## 明确的授权单位

授权只属于“本次R的准确场景、绑定、侧别和旧记录”，由该关系的后继B使用。不能把一个已确认标记加入全局`validPriorRecords`，不能据此使用旧的无效属性、身份、规则、条件、量或计算。

两端定义必须原样存在于已认证LOCAL中，类别为`BUSINESS_ENTITY`或`SUBTYPE`，准确地址及原回答指纹固定。既有定义有效时沿原门；需要新的复核时，仅允许其**准确记录**的阻断原因属于已列明的引文或定位缺陷。已知引用错误、类型错误、未知归因及其它非定位错误不能获得这项授权。诊断归属按解码后的JSON Pointer和实际登记的最深记录确定，不使用任务级诊断摘要作为权限依据。

新R使用既有回答字段：

- 本条绑定实际选中的两个alias，都必须有`entityChecks[alias].state=CONFIRMED`及非空的新R代码单元证据。
- alias仍须属于这个场景对应的一侧；同一alias合法出现在两侧时不因角色标签而拒绝。
- SOURCE还必须有本场景、本候选的`sourceMatches.matchesSelectedSource=YES`及非空的新R证据。没有确认、没有证据或模型反对既有定义时，不能形成相应授权。

没有加入正确业务答案或重定义实体的字段，也不从名称、共表或同接口推导同型。

## 选择位置与旧观察的边界

新SOURCE判断的是：**程序已登记的这处选择位置，在实际代码中选择哪种来源类型**。位置由原recipe的selection、current use、candidate及准确旧观察地址交叉绑定，模型必须重新阅读实际选择代码。

这不是“整份旧观察已被修好”。旧观察的条件、查询参数、回填和其它面向保持各自原状态；后继不能借本证明使用它们。旧观察仅因另一个条件缺少单列依据而不合格时，只有诊断准确归属到被排除的条件面向、位置身份仍可靠、新R用选择关联的物理单元重新支持本次位置判断，才可建立这项更小的新主张。不能把`CONDITION_EVIDENCE_REQUIRED`笼统列为观察全部可用。

未知错误、位置或引用身份错误、需要认证整份旧观察、选择条件仍未确定、所需原文缺失等情况，继续阻断该绑定或回退到必要LOCAL重读。新R条件必须用本轮证据独立支持，不能继承旧观察的无效条件。

## 新真实阅读暴露的嵌套条件边界（v2，测试中）

首个真实R3已获得完整原答并正式保存。旧LOCAL的来源观察同时有引文错误和`fillbacks/<i>/guard/conditions/<j>/evidence`空数组；现有v1仅识别观察直属`conditions/<i>/evidence`，因此新R的准确来源匹配和物理单元仍被场景门拒绝。这是程序资格粒度缺口；同份新答另有不存在的identity地址，属于独立输出错误，不能用资格修复放行。

新增明确的`ontology-use-reference-v3-corroboration-v2`和`ontology-reference-prior-corroboration-v2`。v1按原规则发送、保存和重开，既有raw、报告和冻结文件不改。v2仅增加上述嵌套条件的精确例外：必须是已隔离的来源观察；每层与数组索引实际存在、索引为规范非负整数；条件为封闭的expression／meaning／evidence结构，evidence确为空数组；诊断准确为CONDITION_EVIDENCE_REQUIRED，且该观察所有归属错误均属于既有定位缺陷或这项例外。未知诊断、其它字段缺失、错类型、无效引用、非空证据、错误路径或身份错误继续拒绝。

该v2请求使用`ontology-use-input-v4`。R3输入原有顶层`referenceEvidenceUnits`按每行的`bodyRef`完整分组到对应`bodyStore[]`行的`referenceEvidenceUnits`；这些菜单行保持字段和值不变，不能泄漏到其它body或丢失。不存在的bodyRef、菜单行与所属bodyRef不一致、跨菜单重复unitKey均拒绝。R3输出仍使用`urn:sourceanalysis:ontology-reference-response-v3`；响应schema的unitKey枚举和Validator注册检查从v4 body菜单读取。`sourceUnits`与私有`issuedEvidenceUnits`保持原字节。既有`ontology-use-input-v3`顶层菜单路径继续兼容，不能被这次迁移重写。

发布时从经认证的冻结执行绑定取得预期协议，严格匹配v1策略与input-v3或v2策略与input-v4，再从实际LOCAL重新发出资格；不得从待验source map自行选择预期版本。菜单完整对照私有issued表，要求每行的规范JSON准确、每个签发key恰好出现一次；数值节点的内存整数类型不改变规范JSON身份。配置的native Reader从实际proposal run重开冻结配置和私有捕获后执行同一绑定及全菜单对照，并独立核验物理来源；裸公开checkpoint不含私有请求和冻结协议，不单独证明该绑定。

这只使来源位置有资格接受新R独立复核，不修复或采用旧fillback、guard和条件。新的双方CONFIRMED、来源YES、位置关联物理单元及来源核验继续必需；新回答声明的条件仍按新证据独立检查。Reader从原LOCAL快照按冻结的v1／v2重发资格，不能相信保存方自报的版本。协议须贯穿Factory、Scope、Publisher、Reader及实际提示指纹。错误identity引用仍被隔离；独立正确记录仅在其真实依赖成立时保留。

同次真实输入还暴露方向说明不足：当前实际提示只说“第一侧／第二侧”，未明确SOURCE的第一侧是sourceEntityKey、第二侧是currentEntityKey。新v2任务提示必须明确SOURCE与GENERAL_LINK的侧别映射；引用方向是持有引用字段的一方指向被定位对象，业务承接方向另由handoff说明。reference.assignment只解释reference.fieldPath所述同一字段的赋值链，不能用另一个数量或金额的赋值替代；不同字段的正确业务信息保留在自身位置。targetIdentity只能引用实际存在、符合该字段类别的地址，否则保留未决。提示不包含采购、财务或库存的正确答案，不修改旧v1资源。结构检查不替代对方向和字段链的语义核对。

v2同时采用显式`ontology-use-input-v4`，仅调整证据导航布局。真实R输入原有607个全局unit菜单行、另一份bodyStore和sourceUnits；原答将字段上下文的来源与不同源码的unit混用。新布局保留原签发算法、unitKey、私有issuedEvidenceUnits和全部正文，将模型可见菜单按bodyRef无损搬至各`bodyStore[].referenceEvidenceUnits`，不复制正文、不补业务说明、不按名称选材；删除顶层重复菜单。每行必须属于唯一实际body，逐字段等于原签发投影，展平后的数量和集合完全守恒。Schema的unitKey枚举、证据校验、captured request重开及精确请求重备按input-v3/v4明确分派；R3输出合同及形状不变。旧协议保持全局布局和原指纹。

这项布局改善减少跨目录寻找，并不能保证模型选对依据。只能实测新的完整请求字节与实际回答；不能把“unit存在”称为“业务断言得到支持”。本轮不引入通用上下文推断，也不强制所有跨方法佐证来自同一sourceRef。

直接验证必须证明v1拒绝该嵌套例、v2接受精确例且不改变旧validRefs和条件；其它错误、错单元、无来源确认及跨绑定借用继续拒绝。新调用前核累计目标余额；零模型反例、真实业务回答和正式发布分别报告。

## 同一固定绑定的具名错误反馈（实现中，尚未完成正式验收）

本节是总薄计划中“首轮问题具名、后续只修目标”的有限接线设计。生产接线及两项正式直接验证已通过：真实保存的R3前像可以进入goal-v2，同一已签场景内错选另一实体也可以进入纠正；真实Luna的goal-v2调用尚未完成。已有首轮真实R使用corroboration-v1；下一轮完整R请求使用corroboration-v2／input-v4。验证上一轮时按它自身冻结的协议重开，不要求与本轮相同。没有可用上一轮R回答的首读不携带纠正反馈。

输入是同一稳定目标的原native goal、上一轮新R的准确run／task／输入指纹与私有started／outcome／raw身份，以及人工具名的实际错误。闭合的native-goal-v2只增加上一轮R引用和错误清单；原`originalCheckpoint`、`originalRecord`、旧BUILD历史、来源基准、scope、前置和稳定身份不变。错误必须指向上一轮真实回答中**同一固定场景的准确绑定**，可涉及该绑定的`relation`、`reference`、`linkAssessment`等实际字段，不误限为原关系record的子字段；上一轮绑定路径及前像摘要需从原答核定。若同一场景存在多个绑定而无法唯一对应，停止，不凭数组位置或错误alias猜测，也不把单条goal扩成其它场景或task。错误说明是具名人工诊断，程序只证明其目标、路径、前像和来源身份，不宣称自动判定业务对错。

`OntologyConfiguredRuntime.attachNativeGoal`先沿既有`verifyNativeOriginal`和`verifyNativeHistory`认证原目标及旧BUILD历史，再以`PrivateModelJobResultStore.ontologyRefinementRecordAttemptSnapshot/Origin`证明上一轮native R的真实占位。按该origin重开上一轮已完成run的冻结配置、正式R outcome及`ontology-entry-pair`私有started／outcome／raw，核同一原目标、source basis、scope、prerequisite runs、预算锚点和上一轮**自身**合法v1协议；raw规范解析必须等于保存的R原答。无完整raw／可解析R原答、origin不符、其它绑定或余额不足时，在Provider前拒绝。续跑本次run若已有准确自身origin，只作为幂等重开，不把本次占位误认作新的上一轮；累计三轮上限不能因goal-v2、换run或换协议重置。

认证后的上一轮**新R原答**和具名错误通过`VerifiedNativeRecordCorrectionTarget`及现有`OntologyUseExecutionContext`交给`PersistedOntologyRunExecutor`。`OntologyRequestFactory.prepareScopedRelationUse`仅在该认证反馈存在时、构造schema与请求指纹之前，向本轮`ontology-use-input-v4`加入带独立`schemaVersion`的有限`correctionFeedback`；无反馈的v2首读和既有v1输入必须缺省。反馈标明旧候选是待复核原答，不是golden答案或当前事实；本轮模型仍须独立阅读同源正文和签发单元，给出完整真实R3回答。固定v2提示只解释这个反馈的用途，不植入业务正确后像。`sourceUnits`、分组证据菜单、私有issued表和`urn:sourceanalysis:ontology-reference-response-v3`输出Schema不变；真实输入增加的字节仍受原容量门计量。

`OntologyCatalogPublisher.publishScopedCatalog`及`OntologyRequestFactory.requireScopedRelationResultBinding`必须从同一个已认证能力重备并比较反馈、完整输入、提示和指纹，不能从待验sourceMap或captured input自报反馈。正式native adoption从冻结goal-v2重新认证上一轮身份并核本次captured input的反馈一致；goal-v1或无goal必须拒绝额外反馈。接口只需有限改动`OntologyNativeReferenceRecordCorrectionGoal`、`OntologyConfiguredRuntime`、`VerifiedNativeRecordCorrectionTarget`、`PersistedOntologyRunExecutor`、`OntologyRequestFactory`、`OntologyCatalogPublisher`及固定v2提示；现有Context可继续携带Target，`OntologyTaskExecutor`预算预留及R3输出Schema不扩版。不增通用修改器或另一个模型调用。

直接验证应覆盖：旧v1精确重放与无反馈的v2首读；上一轮v1原答进入下一轮v2反馈；篡改origin、raw／outcome、冻结协议、绑定路径、具名字段或反馈字节均拒；同一run幂等重开与三轮耗尽拒绝。真实模型判断、正式发布和独立Reader验收分别出具结果；本节不是这些结果的通过声明。

现有 scripted 正控 `nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route` 在实际v17修正run完成后，通过 `captureNativeRFeedbackEvidence` 固定读取准确run/task/taskKey、私有started/outcome/raw、round-1 ledger origin与累计attempt snapshot、原始响应字节及稳定身份，并核对raw规范JSON等于saved outcome响应。Goal-v2方向正控使用真实GENERAL_LINK R3目标，并从实际保存binding选择 `relation.direction`（该字段缺失时才使用同一binding已有的`reference.direction`）作为具名待复核错误，前像直接来自saved prior R。它检查v1闭合、goal版本不改变旧稳定身份、私有started/outcome/raw/frozen摘要不匹配时拒绝，以及真实v2 Factory请求含认证反馈并沿同一三轮账本占用第二轮。提示绑定检查对照实际captured feedback prompt与冻结的 `feedbackPromptSha256`，要求无反馈的原v16和goal-v1冻结无该字段，并通过只改该摘要的v17冻结反例拒绝漂移。测试从保存outcome的 `validation.diagnostics` 读取prior diagnostics。P1使用独立GENERAL_LINK selector，不改方向正控：LOCAL schema允许`ontology.entities`多项，测试仅对该selector启用中立LOCAL响应分支，重开原LOCAL后必须确认实际同侧目录有两个真实实体；后续R1只生成一个binding，并将其`leftEntityKey`设为目录中的第二项，保留完整endpoint scene和来源信息。Goal-v2具名错误使用保存响应的`/linkResults/<scene>/bindings/0/leftEntityKey`及其真实前像；不把GENERAL_LINK伪造成SOURCE_SELECTION，也不改prepared/sourceMap。Goal-v2现有合同按冻结`kindVariant`分别支持`leftEntityKey/rightEntityKey`或`sourceEntityKey/currentEntityKey`，并比较完整签发endpoint scene；同目录另一实体应可接受为可纠正回答，跨scene、错侧、目录外与前像漂移仍拒绝。独立selector `nativeReferenceGoalV2AcceptsWrongSameSceneIssuedLeftEntityAsCorrectableFeedback` 已新增到 `OntologyUseConfiguredRuntimeTest`，但尚未编译或运行；只有该selector通过实际重新打开和 goal-v2 执行后，才能确认同场景错误实体可纠正。

### 已冻结的有限反馈合同（实现仍待直接验证）

`OntologyNativeReferenceRecordCorrectionGoal.parse(ObjectNode)`按`schemaVersion`严格分派；旧`ontology-native-record-correction-goal-v1`七键保持。新`ontology-native-record-correction-goal-v2`只在原七键之外增加以下两键，不复用旧BUILD的`HistoricalAttempt`：

- `priorNativeRAttempt`精确包含`priorRunId`、`taskRef`、`inputFingerprint`、`startedSha256`、`outcomeSha256`、`rawSha256`、`frozenConfigSha256`、`bindingPath`、`canonicalPreimageSha256`。最后一个SHA绑定上一轮真实R的整个指定binding，不是原canonical关系的前像。`bindingPath`只允许两种现有REFERENCE形状：SOURCE_SELECTION的`/comparisons/<scene>/bindings/<index>`，GENERAL_LINK的`/linkResults/<scene>/bindings/<index>`。必须按真实冻结任务的kindVariant选定一种，不能相信调用者任意选前缀。数组下标仅定位；仍以唯一绑定、固定scene及来源认证。

认证比较原目标与上一轮的完整`useFirstEndpointCatalog[scene]`，并核所选alias属于该scene正确一侧。来源选择使用candidateDefinitions/currentDefinitions与sourceEntityKey/currentEntityKey；一般联系使用leftDefinitions/rightDefinitions与leftEntityKey/rightEntityKey。不要求待纠正的选择等于更早原答所选实体，否则选错同一目录内实体时会自锁。完整scene包含真实用途、任务和来源选择身份；目录外、错侧、跨scene或前像漂移仍拒绝。此处复用两种已有REFERENCE合同，不新增业务回答Schema或实体组合任务。两种形状均已按冻结任务变体接入，完整场景以规范JSON比较，不比较两轮已选定义；GENERAL_LINK真实前置曾取得parse RED；修正后两个正式控制通过，含两个真实LOCAL候选中错选第二个后的goal-v2准备和执行。证据为本轮t3-t4-three-controls-test7.log中的2项Runtime测试；不据此声称新回答已正式采用或业务正确。
- `namedErrors`为非空数组，每项精确包含`fieldPath`、`beforeSha256`、`message`。`fieldPath`是上一轮原答中的绝对JSON指针，必须严格位于已认证binding的后代且实际存在，不能重复；`beforeSha256`按该值的规范JSON计算，空数组或null仍可定位和散列。`message`只描述真实问题，不包含业务正确后像。完整binding和单字段的两级前像都核验。

Goal增加`priorNativeRAttempt()`和`namedErrors()`类型化读取；v1分别返回null和空列表。`derivedStableIdentity`仍只使用原来源、原task/category/path和原canonical前像，不因goal版本、前轮run或错误说明变动。解析仅校验闭合形状，不产生认证权限。

`OntologyRequestFactory.prepareScopedRelationUse`与`requireScopedRelationResultBinding`在现有最长重载末尾增加nullable `VerifiedNativeRecordCorrectionTarget`参数；旧重载传null。Publisher沿现有最长重载传同一个能力，不能接收外部任意ObjectNode作为认证反馈。能力的防御副本getter `correctionFeedback()`仅由Runtime在核对真实journal／frozen／raw之后填入，v1及无反馈首读为null。

旧corroboration-v2提示资源保持原字节。只有经认证的goal-v2追加独立`reference-corroboration-v2-feedback.zh.txt`；v17 orchestration的`feedbackPromptSha256`绑定该资源，输出控制的prompt bundle同时覆盖原三段与反馈段。准备、执行重开和正式采用均核对该摘要；goal-v1不接受该字段。反馈文本和完整输入均进入本次请求指纹。

模型可见`correctionFeedback`精确包含`schemaVersion=ontology-reference-correction-feedback-v1`、`priorNativeRAttempt`、`priorResponse`、`priorDiagnostics`和`namedErrors`。原答来自实际保存的R3响应，诊断取私有outcome的`validation.diagnostics`，不从图或旧golden拼写。完整请求指纹覆盖上述全部内容；本轮仍生成完整R3回答。无反馈请求不添加空对象。正式采用重新认证goal与前答后按规范字节核对该对象；不得仅相信captured request自报的来源。

## 协议与信任边界

使用显式版本化的`ontology-reference-prior-corroboration-v1`／`v2`策略，绑定提示、实际请求指纹、原始LOCAL回答及报告身份、场景目录、代码单元及冻结配置。v1与input-v3、v2与input-v4准确配对；旧R2和没有该已绑定策略的早期R3严格保持原读，不能给历史回答补一个标记后取得权限。v1闭合路径保留为兼容控制。

受影响的v16 REFERENCE当前默认冻结为`ontology-use-reference-v3-corroboration-v2`，没有新增公共CLI选项；闭合v1路径仍保留兼容测试，不能把v1和v2的输入／sourceMap错配。v12默认R2及其既有回答保持不变。真实v16链使用`urn:sourceanalysis:ontology-reference-response-v3`回答协议。其已完成结果行使用`ontology-use-round-result-v3`，并分开保存`programResolution`、其规范SHA-256及与已绑定模型结果指纹相等的`actualInputFingerprint`；v2结果行继续保持原字段和严格解释。R3必须由接收`CanonicalModuleArtifactStore`、`CanonicalAnalysisStepArtifactStore`与`VerifiedSourceTextReader`的三参数Reader重开。两参数Reader不得验证或接受R3。

模型回答形状复用现有字段；策略的约束必须在实际发送的提示中出现。私有资格表由程序根据认证原件生成，模型不能提交或修改它。规范化出处和授权映射由程序单列，实际raw不改。

现有`ReferenceResolution`／`ReferenceEndpointProof`只增加封闭的新版本证明分支，保存新R指纹、原LOCAL指纹及准确记录、旧诊断归属、场景／侧别、单元键和适用绑定。物理核源只需要准确 Step01 的已验证原文，无需 Java 导航目录：优先复用现有 corpus sourceSupport 中的原文；没有导航时从同一 preparedSource publication 用既有 VerifiedSourceTextReader 重开一次并传入执行与发布。缺少已核原文仍 fail closed，禁止构造假 JavaCatalog 或扫描工作树。独立 Reader 仍重新从 Step01 重开。Resolver不能仅凭目录自洽宣布物理来源已核。Provider前与Publisher复用已认证来源集；独立Reader从准确Step01发布重开，重新核物理字节、原LOCAL及新R原答，重新推导并比较保存的证明。

R3 Reader 还必须从认证的manifest、准确REFERENCE taskRef和已验证LOCAL prerequisite snapshots重发alias实体目录、每个场景的分侧目录及prior-corroboration资格，再与保存的sourceMap逐项作规范相等比较；只有通过该授权门后，才可用目录解析原始R回答并比较保存的programResolution。保存的目录与派生映射互相一致、或其哈希均已重算，不代表它们是实际请求签发的目录。回归用`multipleConcreteDefinitionsCase`中的同一LOCAL侧两个真实alias，互换其完整typed ref并同步所有相关私有侧目录，不改alias集合、任务/侧身份或原raw/schema/物理单元；原map应获准，连贯替换map必须在Resolver返回不同端点后被authority gate拒绝。资格快照身份或eligibleRecords若被保存方自洽改写，也必须与从原认证snapshots重发的表比较并拒绝。

旧四参`verifyReferenceAuthority`对无`referencePriorCorroboration`的bare R3只重发并核对实体／分侧目录，不增加资格表，也不授权旧invalid LOCAL记录。新重载另接收从冻结配置认证的预期protocol和实际input，要求v1策略／input-v3或v2策略／input-v4准确配对。外层Dispatch、Publisher和配置的native adoption须使用这个预期版本，缺失不得回退为bare R3；不能让保存map中的自报protocol标记决定权限。一般固定PAGE `GENERAL_LINK`同样可从manifest冻结pair、准确LOCAL任务及当前目录重发alias；这一重发只核侧/alias归属，不取代由实际prepared material与物理来源门完成的PAGE材料选择证明。

The shared authority gate reissues directories from the exact task and authenticated LOCAL snapshots before dispatch, publication and independent reading. It handles SOURCE_SELECTION and GENERAL_LINK exact, fixed-page and residual membership from frozen identities. Fixed-page membership does not assert physical page origin; request generation still verifies the actual page and locator, and physical unit checks remain separate. Bare R3 without a corroboration table compares directories only and gains no new qualification. When the table is present it must match the complete reissued table; native v16 dispatch, publisher and row-v3 reader explicitly require it. Canonical byte comparison permits equivalent persisted number representations while rejecting changed directory or qualification data.

R关系和B拥有者／依赖检查仅在相应绑定内接受这个证明。其它记录的有效性集合不变；不能通过放宽通用引用校验顺带放行无效旧记录。

物理核源不依赖导航索引是否存在。优先使用当前corpus中已经核验的来源集；没有导航或`sourceSupport`时，可由既有`VerifiedSourceTextReader`重开同一准确Step01发布，并在同次执行复用该来源集。不能为此伪造Java目录、重新扫描仓库或信任本地路径。没有对应Reader、来源身份或物理正文时仍阻断。新进程必须独立重开来源，不能把上次内存对象或保存的已核标记作为证明。

## 验证与回退

直接正例必须从真实中立材料构造旧定义的定位错误，完整新R用现有字段独立确认，产生合法关系、非空B并通过发布和独立重开；原LOCAL raw、报告和有效引用逐字保持。Native persistence 回归沿现有真实v16部分LOCAL→REFERENCE fixture启动，不构造合成业务回答或独立伪造来源清单：它检查冻结协议、实际捕获的R3请求与原始响应、v9/v3结果行、精确Step01来源重开、fresh task-result查询及Fresh Candidate端点映射。其脚本传输只证明接线与持久化，不作为真实模型语义证据。

对应的反例在同一真实链上使用正确策略重新安装规范化v9发布，只修改保存的程序端点映射并重新计算该映射哈希；原始R回答、source map及源绑定保持不变。带真实Step01 reader的独立Reader必须重算并拒绝该映射。上述回归尚需由父任务串行编译和定向运行后才能记录为通过。

同侧alias连贯替换目前由纯authority重发回归覆盖：它使用实际manifest和LOCAL prerequisites，证明R原回答/Schema保持不变而Resolver端点可被自洽sourceMap替换，并要求重发门拒绝。该反例尚未叠加到native canonical reinstall/fresh Reader链；因此目前不声称集成级连贯map伪造覆盖已证明。新增authority selector尚待父任务定向编译和运行。

兼容正控还覆盖实际quote-mismatch LOCAL上的bare R3：无策略map通过目录重发、保持无资格字段、旧invalid引用在VALIDATION及resolver中仍无权限。新literal协议的固定PAGE GENERAL_LINK正例从真实冻结pair和LOCAL快照重发端点目录；side pair key、entry receipt、use/task身份和依赖快照缺失/漂移都应拒绝。该检查只证明目录归属，不替代真实prepared PAGE use与物理源门。兼容selectors尚待父任务串行运行，未宣称通过。

直接反例至少覆盖：另一侧未确认／无证据；来源匹配非YES；GENERAL或错误类型；准确记录有非定位错误；任务其它记录的诊断不能授权或误伤；证据不属于实际位置；旧指纹、场景或source basis漂移；同侧alias目录的连贯替换以及保存资格表伪造；bare R3不自动取得资格；新冻结协议缺少qualification marker时由外层认证执行上下文拒绝；固定PAGE pairKey、entry/use/task/dependency或侧角色不完整时拒绝；旧条件借位置证明被采用；本绑定证明被其它关系或B借用；旧R2及未绑定策略R3冒用；未知或错误引用仍拒绝；正确兄弟保留。

实物核对已发现原两份采购R的场景侧定义项中31项仅有定位错误，另2项已有效（存在复用别名，不是33个独立实体）；三处来源观察只有引文错误，一处仅缺条件的单列依据。这只是精确资格核对，不是授权或语义验收。能否节省必要LOCAL调用，要由新策略的直接测试及真实新R回答决定，不能保证模型一定确认。

本设计不取消T4的具名接受／有限替换，不自动SAME，不使图可展示等于业务已审。资格不满足或本轮确认失败时，原计划的必要LOCAL重读继续适用；所有实际启动仍受原总预算及目标三次上限约束。

Registered R3 units, their reissued recipe and the Validator's cited menu rows are compared as canonical JSON bytes so persisted integral numbers remain equivalent across Jackson numeric node types; path, range, hashes and physical source bytes are still independently verified.
