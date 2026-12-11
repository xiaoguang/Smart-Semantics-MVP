# 联合阅读对既有定义的意见与来源交接

## 当前目标：允许阅读，不以业务资格保证正确

程序组织准确旧定义、原答、必要源码、调用/实参/条件和已有意见，交给模型联合阅读。模型可以确认、反对、提出关系/规则/指标意见、保持未知或无结果；这些意见保存为本次阅读结果，不等于程序已证明业务正确。

可读材料按实际存在、准确来源、任务范围和权限确定。新生成不再要求旧实体是CURRENT、BUSINESS_ENTITY/SUBTYPE，不按GENERAL排除，不要求双方CONFIRMED或来源YES，也不按“仅引文错误/特定条件缺证”等诊断形态发放重核资格。多个定义、多个关系和各自条件原样保留，程序不选业务上正确的一项。

旧原答、条件、观察和状态不被覆盖。新意见不自动升级旧记录、合并对象或扩大后继使用权限；程序如实记录来源、意见和未知，而非围绕每种错答建立补救业务门。

## 输入、处理、输出与实际使用

输入为本目标的准确原记录/原答身份、原状态和必要同源证据。程序定位实际地址和源码，去重复但保持字段及来源归属；已登记的程序精确位置和代码单元可直接回取，不让模型重复生成坐标。

模型按材料解释本体、联系、条件、指标/维度/规则及作用对象。程序只核JSON和字段基本类型、实际引用、准确来源/权限及预算，保存原答和第二轮意见。引用存在或代码单元真实不说明断言得到支持；模型支持性判断也可能错。

后继阅读只取得本目标必要内容和准确原出处，不把新意见改写成全局有效事实。真实缺文、程序传递错误与模型识别失败分别报告。允许在已有预算内缩小单次材料、改善粒度或增加有限阅读；失败或未确认不自动触发LOCAL重读、递归补证或强制ACCEPT。

## 历史只读认证／旧资格机制待移除

原设计属于[2026-10-29薄整改总计划](../../plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md)T3。既有实现用完整新REFERENCE对旧定义/选择位置作独立复核，并用本场景/绑定/侧别的程序证明供后继B使用；旧LOCAL原答、全局validRefs保持不变。已有记录为17项R/B直接检查及1项B-v2数量记录检查通过，Runtime/Publisher/Reader的R3、物理核源和程序映射保存/重放已接线；一次旧v1真实业务原答已保存并经新进程task query重开，但语义仍无效。这些工程事实保留，不追认为新目标的生产通过。

旧机制曾把具体类别、定位错误白名单、嵌套条件例外、双方CONFIRMED及来源YES作为资格门。只读认证的精简旧备注：v1限定观察直属`conditions/<i>/evidence`，v2增加`fillbacks/<i>/guard/conditions/<j>/evidence`空数组对应的`CONDITION_EVIDENCE_REQUIRED`例外，仍按各层真实字段/数组索引及原诊断归属认证。它们从当前要求移除，后续实施不继续扩充异常清单。旧保存资格和证明按准确原冻结只读认证；认证旧字节不等于对新模型继续执行旧业务规则。原条件/fillback未被新位置判断整体修好，旧无效项也不得被追认为已核。

原两份采购R的场景侧定义有31项仅定位错误、2项已有效（含复用alias，并非33独立实体）；三处来源观察仅引文错误，一处缺条件单列依据。这是原资格核查实物，不能当成当前错误率或新阅读准入标准。

## 历史协议、精确定位与来源保护

原策略为`ontology-reference-prior-corroboration-v1/v2`：v1对应input-v3顶层菜单，v2对应input-v4 `bodyStore[].referenceEvidenceUnits`分组菜单。原607行菜单的body归属、unitKey、字段值、签发算法、私有issued表和全部正文守恒；旧sourceUnits及原请求/Schema/指纹保持。分组降低查找负担，不保证模型选对业务依据，也不强制跨方法佐证来自同一sourceRef。

受影响v16曾默认冻结`ontology-use-reference-v3-corroboration-v2`，v12默认R2保持；回答为`urn:sourceanalysis:ontology-reference-response-v3`，结果行为`ontology-use-round-result-v3`，保存programResolution、其canonical SHA及actualInputFingerprint。v2旧结果行保持原形。三参数Reader需要CanonicalModuleArtifactStore、CanonicalAnalysisStepArtifactStore和VerifiedSourceTextReader；两参数Reader不能认证该R3来源。

ReferenceResolution/ReferenceEndpointProof的历史分支保存新R/旧LOCAL指纹、准确记录、场景/侧别、单元和资格。旧读取从准确冻结协议、manifest、LOCAL snapshots重发目录并规范比较，不让保存map自报protocol决定认证方式；bare R3不凭追加资格标记取得旧权限。旧同侧alias连贯替换、资格表伪造和跨绑定借用的反例仍属于该旧合同认证。

来源保护继续保留：优先使用已核corpus原文，无导航时由既有VerifiedSourceTextReader从同一准确Step01发布读取并在本次执行复用；独立Reader从Step01重开核物理字节。不得造JavaCatalog、扫描工作树或把自洽hash当真实来源。菜单/recipe/物理范围比较用canonical JSON字节处理等值整数，路径、range、hash和物理原文另核。

## 历史具名反馈与预算保护

已有goal-v2在旧七键外增加priorNativeRAttempt和namedErrors；前者绑定真实上轮run/task/请求与started/outcome/raw/frozen摘要、bindingPath及完整binding前像，后者绑定实际字段路径、before摘要和人工具名问题。它不含正确业务后像。稳定身份、原目标、原BUILD历史、scope、source basis、prerequisite runs和预算锚点不因换goal/run/协议重置。

既有Runtime经真实journal/frozen/raw认证后，以VerifiedNativeRecordCorrectionTarget交ExecutionContext/Executor，RequestFactory在指纹前加入有限correctionFeedback。反馈保存priorResponse、priorDiagnostics和namedErrors，旧原答是待阅读内容；原v1/无反馈请求缺省该字段。v17的feedbackPromptSha256绑定独立反馈资源，旧资源字节不变。这些来源/权限/预算保护保留，不把人工诊断或模型自评当业务事实。

旧SOURCE_SELECTION和GENERAL_LINK按实际冻结场景认证alias侧别；同目录错选另一个实体曾可进入具名纠正，不要求它等于更早原选择，否则会自锁。该定位/前像权限能力可保留，但不再依靠具体业务类别或诊断白名单决定新阅读资格。

## 后续实施接点与验证边界

新生成的简化阅读须沿现有Assembler/RequestFactory、ReferenceReadingCapability/Resolver、Scope/Runtime/ExecutionContext/Executor、Publisher及ArtifactReader/CheckpointReader处理；准确旧协议仍走历史只读认证，新请求不落回旧资格规则。新路径只保存实际原答、来源定位和意见，不新增重核策略框架或第三层。

后续直接检查只需证明：真实未核记录可读，空/未知/多关系可保存；不存在/错任务/越权引用如实报告；来源菜单/字节和前像不可伪造；旧协议、旧raw/报告/Schema/摘要保持；新回答不执行旧类别/诊断/CONFIRMED/YES业务门。脚本transport只能证明接线，真实模型识别效果另报。

原文记录的完整roundtrip、native canonical重装/fresh Reader连贯map反例及部分authority/compatibility selectors仍有待验证范围；本轮只做设计整理，未重新编译、运行JVM或测试，不能消除这些未核边界。没有模型确认并不自动新增调用，已有调用上限、未知STARTED不重发及暂停状态继续有效。
