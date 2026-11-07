# 两段薄实验：实际阶段合同

状态：用户已授权实施[实验设计](scene-bound-ontology-experiment-20261017.md)。本页固定实现／测试字段，[最新复跑](scene-bound-replay-verification-20261017.md)通过23直接测试与等价Schema共享；完整A已返回且合同合法，但实体泛化、主体与参与者混绑，语义拒绝，B阻断。首次[执行失败](scene-bound-verification-20261017.md)保留。完整E116保持；业务gpt-5.6-luna/low，同一订阅Provider，最多2次。公共接口、正式模块、旧工件不变。

## A：实体与用途

模型原答恰含taskRef、stage、entities、scopeBindings、readingReviews、additionalFacts、unknowns；stage固定ENTITY_BINDINGS。Schema ID为`urn:sourceanalysis:scene-entity-bindings-experiment-v1`。

- entities数组：entityKey、originReadingItemRef、name、meaning、nature、modelingKind（ENTITY／GENERAL）、businessThing、responsibility、instanceHandling、identityHints[]、conditionDescriptions[]、factIndices[]、limitations[]。entityKey是模型局部类型引用；originReadingItemRef必须来自输入。不按名字／表／源码自动合并。
- scopeBindings以**全部输入scopeRef**为必填键：status（BOUND／NON_ENTITY／UNRESOLVED）、entityKeys[]、factIndices[]、conditionDescriptions[]、reason、gaps[]。BOUND须非空；非实体或未决不能填实体；UNRESOLVED须实际静态缺口／歧义。
- readingReviews以全部readingItemRef为必填键：status（MODELED_SPECIFIC／GENERIC_SUPPORTED／EXCLUDED／UNRESOLVED）、entityKeys[]、factIndices[]、reason、gaps[]。具体声明必须指具体ENTITY。
- gaps／unknowns为kind与detail，kind沿用四类未知。additionalFacts沿用旧精确事实五字段；所有factIndices指sourceFacts前缀＋本段additionalFacts。
- 引用须存在且非循环；重复entityKey拒绝。不同entityKey同名不机械合并；需人工核同型映射和业务边界。

冻结前有独立人工语义门：三主类型、订单跨用途复用、当前／来源准确、核心非泛化及证据支持。manualReview必须approved=true，不能用Schema通过替代。具体reading的已绑定CURRENT／SOURCE不能只挂GENERAL；程序检查与人工语义门分开。错误则不启动B。

## 冻结结构与派生旧视图

程序按entities原顺序生成D1…Dn，canonicalDefinitions仅保存canonicalRef、entityKey、responsePointer及原OTHER观察地址；不复制完整实体定义。完整A原答在B中只存entityStageResult一份。scopeEntityBindings保存scope→canonicalRefs及本reading角色数组真实下标；readingItemBindings由真实A绑定生成，保留未决。rawFingerprint、packetFingerprint和人工门记录随冻结保存。

用于复用旧校验的观察视图：每个A定义只在originReadingItemRef的OTHER数组登记一次DEFINE_OBJECT；CURRENT/SOURCE均由明确绑定REFERENCE_OBJECT指向该定义。每个scope成员的角色位置保留，不按同名去重。READING保留原角色，派生观察位置机械放入OTHER，且排在该reading全部规范定义之后；冻结同时记录observationRole和真实下标。READING不能假装CURRENT。无主语的后端helper允许非实体用途，不能为通过覆盖强造单据。

conditionDescriptions是原文语义说明，不是旧conditionRefs；不能把原句塞进ID引用数组。派生视图中原实体的typeConditions等旧引用数组为空时保留A条件说明在已标明原语义说明的位置，并在B原答保留其需要的规范条件定义；不制造C编号。派生检查收据的conditionDescriptionMap逐项保存原A JSON Pointer和精确文本，旧conditions不造编号。A原答始终单独保存。

## B：其余九类和场景核对

Schema ID为`urn:sourceanalysis:scene-semantics-experiment-v1`。输入是完整原packet＋完整A原答＋冻结薄映射＋stage=SCENE_SEMANTICS。已有row_transport仍可逆编码原packet，新增字段保留。

原答恰含taskRef、stage、ontology、additionalFacts、conditions、sourceBindings、valueStages、quantityComparisons、valueSummaries、orderingClaims、sourceLinksByScope、sceneReviews、algorithmReviews、unknowns、conflicts、entityCorrections、scopeAssessment。

- ontology继续旧九类完整字段；以旧owned Schema为模板。所有ObjectRef位置改为冻结D编号封闭枚举；不得含新实体定义。其他引用／量／公式合同保留。
- sourceLinksByScope以全部SOURCE scope为必填键，值为旧sourceLink字段数组。currentIndex/sourceIndex只允许该scope冻结角色位置；orientation仍由模型明确给出，程序不猜方向。没有重复GLOBAL义务。关系按scope真实readingItemRef机械放入旧检查视图，并保留原答位置映射。
- sceneReviews以相同SOURCE scope为必填键：quantityStatus（HAS_QUANTITIES／NO_QUANTITY／STATIC_GAP）、measureRefs[]、differenceAssessment／ratioAssessment（SOURCE_IMPLEMENTATION／ANALYSIS_PROPOSAL／NOT_APPLICABLE／INSUFFICIENT）、metricRefs[]、comparability、conditionRefs[]、ruleRefs[]、factIndices[]、reason。逐真实用途核对，不做实体端点笛卡尔积。角色／条件多值但无法确认对应时保留不足。
- algorithmReviews为实际完整方法／XML阅读记录：unitUseRef、scenarioScopeRefs[]、factIndices[]、defaultBehavior、branchCases[]（condition、whenTrue、whenFalse、loopEffect、exitOrWriteback、factIndices）、ruleRefs[]、limitations[]。它不声称机器已枚举恢复方法全部分支，人工按原文检查。
- entityCorrections为canonicalRef、reason、factIndices；非空表示A基础需改，受影响结果不得准入，不启动第三次调用。
- B额外事实在本任务合成序列中排在sourceFacts和A.additionalFacts之后。前缀长P、A追加长A时，B第j项下标P+A+j；不得混用A/B局部尾下标。A旧事实不重写。

派生完整旧owned视图：用A生成readingItemResults与scopeBindings，放入B真实sourceLinks；九类ObjectRef按冻结映射机械变回旧ObservationRef；additionalFacts按A尾＋B尾合并，再委托旧owned/flow完整校验。unknowns／conflicts／conditions等保留B原字段。原答与该PROGRAM_DERIVED_VALIDATION_VIEW分别保存，不修补B悬空编号、字段或业务意思。

阶段B引用SOURCE_LINK时仍用旧readingItemRef/index；程序记录scope→readingItem数组索引的机械位置，不能按关系名称匹配。已绑定具体reading上的量、规则、普通关系不能全部改挂GENERAL参与者；这只能拒绝可机械证明的替代，不能证明任意ENTITY名称正确。冻结的具体用途不能被GENERAL替换；普通GLOBAL仍需核自己的业务参与实体，不因来源边正确而豁免。

## 薄接口（已实现，真实业务验收待执行）

文件仅`.workspace/scene-bound-ontology-20261017/stage_adapter.py`：

- `prepare_stage_a(packet) -> dict`：保持全部原字段，增加阶段信息，校验旧sourceFacts。
- `make_stage_a_schema(packet) -> dict`。
- `validate_stage_a(packet,response,schema=None) -> dict`：valid/errors，检查Schema、覆盖、证据和引用。
- `freeze_bindings(packet,response,manual_review) -> dict`：须A合法及语义approved，生成唯一规范类型和用途绑定，不自动业务合并。
- `prepare_stage_b(packet,frozen) -> dict`：验证input/A/绑定未漂移，A原答一次，生成固定场景目录。
- `make_stage_b_schema(packet_b,old_owned_schema) -> dict`。
- `validate_stage_b(packet_b,response,schema,old_owned_schema) -> dict`：新层检查＋旧合同委托；给显式所有权派生视图，不改原答。
- `save_reopen(directory,stage,packet,raw,schema,old_owned_schema=None) -> dict`：精确原答、输入、Schema、诊断保存重开，漂移拒绝，失败保留。

测试可用中性合成类型和真实旧Schema，不使用历史采购答案。发送前核Schema服务子集，真实测试、薄实现、有限调试和审阅顺序保持。相同枚举叶复用$defs，语义不变；algorithmReviews.unitUseRef沿既有目录引用做程序成员检查，不在Schema重复843个值。空角色索引的来源数组maxItems=0；非空索引是integer封闭枚举。

有限桥接边界：A仍允许多CURRENT类型并完整保存；旧scopeBindings的CURRENT仅能表示单个观察。薄实验在prepare_stage_b发现多CURRENT时明确LEGACY_CURRENT_MULTI_BINDING_UNREPRESENTABLE并在Provider前阻断，不丢类型、不静默合并。此有限支持不等于完整目标已经实现。

## 容量与复现

A与B分别通过同一正式Java presenter实测：源码原始字节、input JSON、提示词、Schema、完整实际输入、入口UTF-16字符和回答。B分列A真答、冻结薄映射／新增导航，不将这些额外材料藏在原packet大小里。原文不重复，A答复只一次，目录只存地址。

调用前校验已知1048576字符入口、冻结10MB提交上限及完整Schema兼容；这些不是所有模型窗口保证。不裁剪核心源码来过门。B超入口则零调用并保留实测，不把A通过当全实验通过。

新profile独立；代码、prompt、Schema、实际请求、A真答、冻结图及传递依赖全部锁定。B人工门须approved=true且绑定实际A原答SHA，门与A前置文件均纳入发送hash；评估先核实发收据和快照，拒绝调用后代码／Schema／原答漂移。相同旧原答先复放；相同新原答保存重开须同诊断。以后迁移必须比较完整请求和同答结果，不能只比名字／MB。

## 当前生成合同暴露的缺口

本页与冻结prompt记录实际合同，不代表语义已实现。完整A显示ENTITY标签不拒绝泛称，CURRENT未约束为本用途主体，全局entities先生成允许在冻结前合并具体用途。逐用途主体候选、定义去向与参与者分离尚未实施，详复跑报告。Schema共享前后展开完全等价，仅修正实际输出路径，不修复这些语义漏洞。
