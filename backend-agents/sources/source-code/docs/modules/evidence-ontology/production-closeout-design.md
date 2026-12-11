# 本体父计划剩余整改：正式构建、有限语义与出站合同

本文件细化[业务视图推导设计](business-view-derivation.md)和[原八步骤计划](../../plans/evidence-ontology-current-thin-production-implementation.md)的剩余工作。**状态：本轮五步已完成处置，条件能力DEFER。** 正式构建、v30出站/重建及当前纠正CLI已有限通过；效果/新显示组缺准确已接受决定，未实现新正向分支。原v25数据保持，本轮未新发布业务结果、未新增业务调用或395派发。[正式交付](../../reviews/evidence-ontology-parent-closeout-delivery-20261102.md)记录实际结果与保留问题；不替代原计划、子计划或历史回执。

## 一、实际基线与问题边界

### 已完成的内容不重新实施

- producer-v24/plan-v16/config-v28：第二层从已保存首版本体、当前语义、已有决定和出处读取；正常路径不恢复395历史任务、请求和全部原答。原核心report-v7与独立readiness-v1分开。
- producer-v25/plan-v17/config-v29：准确当前前像、policy-v5、当前PATCH material/response-v4、已有候选采用、五文件保存及新JVM独立核验已有实现和有限验证。
- [真实CLI交付](../../reviews/evidence-ontology-current-record-cli-live-20261102.md)完成一次真实Luna回答、具名接受、正式发布和独立重开。当前采用基线为`analysis-run:8b0abaf356243d844550e49ccdf3ba60e370343777b43125d099b298da1fee26`，不能回退到v24覆盖该条新的meaning。候选及失败采用原件均保留。
- 该稳定目标累计3/3，原共享池334/495；本计划不预占、不派发、不获得第四次。本轮所有业务调用预算为0，不重跑395或源码分析。

真实采用只改变选中关系的meaning，在effectiveCatalog的records/relations及presentationData的对应位置一致更新；其他值保持。它证明一条受保护纠正贯通，不证明全局语义、效果或任意来源形状自动修复。

### 本轮输入基线的五项问题

下表描述实施前问题；当前处置及验证以第九节和正式交付为准，不表示五项仍全部未实施。

| 项目 | 实际问题与归因 | 最薄处置 |
| --- | --- | --- |
| 正式运行产物 | 最近CLI的75项classpath含10个`/private/tmp`和2个workspace编译目录。静态首解析1539个自有class中1306来自tmp；不是395证据重新变大，也不是源码丢失 | 现有Maven构建、正式资源和生产runtime classpath；先核历史摘要可复现，不复制旧class冒充编译 |
| 操作效果／显示组 | readiness收录action-result，但写入／反向效果仍NOT_EVALUATED；已有读写互补组不是主单／明细同效果决定 | 先核真实已接受的操作比较。仅做可证明的有限评估；缺决定则DEFER且图不变 |
| 第一层入模噪音 | Assembler仍复制recipe.gaps到technicalGaps；Preparer已经压缩部分导航，不能重复宣称全量收益 | 实际出站分账后仅投影纯机械登记；原诊断、阻断和源码身份留程序侧 |
| 当前纠正CLI说明 | v29仍走旧v1摘要，阶段误标COMPUTATION、继承旧批合同状态；接受失败可保存FAILED却返回0，缺可靠fresh原因 | 新的限定摘要与安全失败收据；不改原业务输出，不因exit=0猜成功 |
| 正式产物验收 | 真实调用通过使用了临时叠加class；不能据此声称正式构建可重现 | 对同一真实采用基线做零模型发布／读取／导出和守恒，不再新纠正 |

当前小范围CLI七次合计230.835秒，最高RSS1,449,021,440字节、2GB堆。这是已交付路径实测；历史12GB堆／8—9GB驻留不能继续称为当前所有正常路径。此次没有新的内存收益实测，也不把静态class计数当实际全部加载。

## 二、结果保持先于实现

### 允许差异必须先登记

| 修改 | 允许改变 | 必须保持 |
| --- | --- | --- |
| 构建、资源和classpath | 新构建产物位置、运行配置的正式路径及准确新身份、计量收据 | 同一旧产物的独立来源／摘要核验规则；全部业务值、原答、旧冻结配置、账本、旧提示及Schema |
| 输入减噪 | 未来新请求中的机械诊断表示、实际请求指纹和分项回执 | 原manifest、recipe、正文、用途、必要连接、完整真实前置和旧请求原字节；不能把减噪后请求说成旧请求精确复用 |
| CLI说明 | 本次阶段、局部结果与继承结果的分项、安全错误码、真实可查询键 | 源批CONTRACT_INVALID、候选NOT_ADOPTED、目录WITHHELD和实际终态；不修改业务采用 |
| 有据效果评估 | 新旁层中准确选中操作的范围、条件、来源与评估 | 原核心report-v7、记录公式、原条件、原证据和未评估面向；不声称运行时成功或完整算法已证 |
| 有据图内归组（条件项） | 已登记graphRef＋edgeKey＋recordRef的显示决定 | 原成员、行路径、调出／调入角色、计算输入边、非目标边、有序操作数和各自条件；不新增全局别名或语义SAME |

冻结实际JSON位置／成员和预期前像；不能只比较条数。继承记录、四修复、三对采用、四量、23增量／36见证、七图角色及全部67图保留；数量只用作此夹具回归分母，不进入框架规则。runId、日期、产物引用、评估旁层等明确允许的元数据分别比较。路径／操作数／条件的有序数组必须逐值保序，不用排序掩盖改变。

**证明逻辑：**前三项不重新解释业务；它们的业务值差集必须为空。效果／显示组只消费准确已有决定，允许变化被地址和前像限定，未知依赖不延用。独立重开再次核出处和决定，图和机器阅读使用同一结果。这样能把回退限制在可检测范围；不能保证未经审阅的新结论天然正确。

### 不把缺审阅包装成程序成功

来源可读、字节已核、已有非空审阅面向、决定被接受、当前视图采用、正式准入分别报告。调查笔记不得由开发代理重签成已有业务接受决定。没有合法正例时交付具名缺口和保持证明，状态为DEFER，不以“全拒绝测试通过”声称正向能力完成。

## 三、先建立正式可复现运行产物

### 输入、输出与现成工具

输入是当前`src/main/java`、`src/main/resources`、`pom.xml`、现有`bin/source-analysis`及固定历史摘要。输出是正式`target/classes`、`target/ontology-runtime/classes`或相应目录下的本模块JAR、Maven的runtime依赖清单、准确构建收据。复用Maven Compiler/Resources/Dependency及受限Exec插件，不自造编译器、依赖解析器、类加载器、运行框架或下载器。

生产实现只存在于`src/main/java`；资源由`src/main/resources`拥有；`target`是可再生构建产物。workspace保留运行数据、请求、原答、回执和历史证明，但不再作为生产class或源码根。JDK和`.m2`依赖允许在工程外；依赖树不能包含测试JAR。系统临时文件可供工具内部瞬时使用，但持久classpath、源码、策略和启动配方不依赖它们。

最少修改：`pom.xml`、`bin/source-analysis`、`tools/repository-run/README.md`、`docs/modules/source-preparation/cli-and-skill.md`；资源增入`src/main/resources/org/sourceanalysis/app/artifact/policies/`。Skill仅同步正式运行前提，不隐式构建、不重新分析客户源码。启动器仍调用同一SourceAnalysisCli。

### G0：先核三个受摘要绑定的实现能否再生

旧证据绑定`OntologyBusinessViewImport`、`OntologyRelationSemanticCompletion`、`OntologyCatalogRenderer`的整个outer class字节，且旧模板SHA也在证据中。当前target产物不匹配；只说明编译产物不同，不能由此认定业务源码不同。必须保留原三类和模板源码，先比较确切JDK17/compiler/参数、调试元数据和源文件。

| outer class | 旧证据绑定SHA-256 |
| --- | --- |
| OntologyBusinessViewImport | `75b23920cbb8324fa23cf7864fee0b028022c3e23d608cd7acc030c857044664` |
| OntologyRelationSemanticCompletion | `23e1db97608b482438582206df9320a01e9a5ef52aac78abefdfa2c70a243404` |
| OntologyCatalogRenderer | `7aff83441762b611a3c0d9813557496cbb217eda690d9b3f5937c689a7d7d770` |

POM打开`parameters=true`，历史产物没有MethodParameters/LocalVariableTable、有LineNumberTable。G0已在诊断目录证明真实源码以`--release 17 -proc:none -implicit:none -sourcepath "" -g:source,lines`且不加`-parameters`复编时三份outer SHA匹配。Maven Compiler 3.15的两种增量模式都可能跳过，现用Exec 3.6.3在主编译后调用已选JDK的javac，每次只复编这三份源码及其内部类至正式输出，`-sourcepath`取正式classes；隔离目录正式clean compile后的三份outer SHA已全部匹配。其他源码保留原参数，不能全局关闭参数元数据以换取旧摘要。

正式构建位置Ruling：`formal-main-compile-01.log`显示共享`target/classes`于05:31完成Maven构建；05:34三个受保护类又出现MethodParameters/LocalVariableTable。只读进程检查发现模块目录同时存在VS Code Red Hat Java进程，这是高度匹配的并发改写线索，不视为已证明因果。为使产物可验证，`sourceanalysis.build.directory`默认仍为`target`，本轮正式命令显式设为`target/ontology-runtime`，主编译和受限复编都在该独立正式目录直接完成；不复制旧class、不更改用户IDE设置或终止其进程。启动器只新增这个精确位置，不接受临时或workspace覆盖层。

G0不匹配则停止该构建迁移，交准确字段／产物差异，旧运行原件不动。禁止把tmp旧class拷到target冒充复编、重写旧expectedSha、增加忽略摘要选项或隐式回落tmp。不能通过清理旧目录来证明新路径独立；验收应限制新classpath并在新JVM记录三类及关键运行类的实际code source。

### 固定注册表资源，保住旧绝对路径读取

三份旧注册表当前在`target/ontology-codegen`，31份旧冻结配置仍按其原路径重读。`clean`会删除它们；仅改新config不足。将原字节纳入正式资源，关闭filtering、不格式化、不改变条目序和身份：

| 原文件 | SHA-256／条数 |
| --- | --- |
| source-preparation-canonical-registry.json | `27718cc66e25287eccbcbd4c4341b3c8be54f9fdd38d2769cdeafedc274b803c`／6 |
| technical-v2-canonical-registry.json | `cb2576bc48e4ac3642cea4fc3d53d64ff3d75f539dc08838ecbb950f47d551bd`／54 |
| technical-v3-canonical-registry.json | `d9af1c60a864e08974215b3077986e257a05f9692e006bb9908eea140a572d34`／58 |
| output-policy-v25.json | `a2cf1bf6ead3ed9c4f04b3eb1857eba4a82ff904ce5e0503059d0288f49752d4`／44 |

复用[官方resources:copy-resources](https://maven.apache.org/plugins/maven-resources-plugin/examples/copy-resources.html)：在现有生命周期内，仅把前三个精确文件恢复到`${project.basedir}/target/ontology-codegen`，其他资源正常进入target/classes。资源覆盖必须能纠正时间戳较新的错误旧副本。旧workspace中的v25策略原件保持，不让Maven写回workspace；新的本地配置指正式资源。旧冻结配置和SHA都不改。不复用形状／条数不同的policy-set文件替代注册表。

完整`compile`生命周期（包含process-resources）后核正式源、所选classes资源、三个兼容输出逐字节相等，再验新JVM旧源路由；清理前须保全旧内容。直接`compiler:compile`绕过资源生命周期，不能算完整验收。兼容副本始终写在当前checkout的`target/ontology-codegen`，不随可配置构建目录迁移；仓库搬家和旧配置绝对路径迁移不在本次范围，不冒称历史配置已可移植。

### runtime classpath和读取预算

使用Maven runtime scope依赖输出，生产classes唯一来自本模块正式产物；去掉10个tmp和两个workspace编译覆盖层、测试JAR。启动器按实路径要求恰好一个正式应用classes根或应用jar，多个或重复应用项均拒绝，避免先解析到旧构建。不提供另一个main、不自动重编客户工程。原`SOURCE_ANALYSIS_JAVA_HOME/CLASSPATH`接口可保持，但文档与预检必须能明确拒绝临时自有class根，并记录实际formal产物摘要。

不重跑395；先定向编译／小夹具，再真实同一采用结果独立读取。正常最终大数据预算不超过四次：旧基线只读一次（已有准确同条件回执可沿用并注明非本轮重测），新正式准备、新正式执行／发布、新JVM读取／导出各一次。来源认证不可因预算少而省略。预检失败或额外诊断另计，不掩盖重试次数。新JVM仍独立fresh，同进程只复用程序签发的已核绑定，不加全局缓存。

## 四、效果和显示组：先分开判断，再决定是否写代码

### G0只读清单

对具名action-result登记：准确记录／前像、原答指针、sourceBasis、操作、触发及拒绝守卫、实参、记录定位键、插入／更新／重算及后续覆盖、已有审阅作者和接受决定。源码能取得与业务已接受分别写。查询卡、VERIFIED空actions、readiness的false都不能代替正例。

对主单／明细两边另列：准确成员、主单概括与行级路径、各自角色／操作／条件／结果、已有受信比较决定及适用图。三对已采用读写联系只能证明其本身，不给其他边授权。

### 有限效果适配，不做新证明引擎

实际接点：`OntologyBusinessReadiness`、`OntologyBusinessReadingProjection`、`OntologyBusinessReadinessPresentation`；必要时新增一个包内`OntologyBusinessEffectAssessment`，只核现存决定、前像、来源和范围。输入是已核紧凑上下文和准确选择，不恢复原请求树；输出是同级有限评估，不改原report-v7。

若G0确有正例，后继封闭旁层保留原typeScopeAssessments/quantityComparability/effectConditions，仅为选中记录增加`operationAssessment`：recordRef/beforeSha256、operation、operationScopeRef、evidenceRefs、reviewDecisionRef及`persistenceState/reversalState/algorithmState`。三状态分别为`NOT_APPLICABLE/NOT_EVALUATED/REVIEWED_IN_SCOPE`；末者仅指本条操作路径已审，不表示库存运行时已发生、事务rollback或完整算法证明。无决定的行原值保持。

后继需一次同步plan-v18/config-v31、producer-v26/recipe-v16及readiness-v2，沿用五个文件地址，**新载荷使用`ontology-current-business-view-{catalog,coverage,admission,log,source-map}-v4`**；旧v3是当前PATCH专用，不能塞新字段后仍叫v3。Publisher、Reader、Atomic版本门、策略注册和HTML/Markdown/机器阅读共同消费。旧v24/v25和旧v1严格按原语义读。**这是条件迁移，不是本轮已实现的版本**；G0无正例就不做这组版本及执行改动，只登记DEFER。config-v30只属于第五节第一层证据投影，不与第二层效果共用一个含糊分支。

当前`OntologyBusinessReadiness.open`仅承接其限定旧视图，不能直接把最新v25传进去，也不能回退v23丢掉新meaning。若G0有正例，在`OntologyArtifactReader.readCurrentRecordBusinessView`已核五件并重算完成的接点提取有限`VerifiedCurrentBusinessSnapshot`（拟增包内能力，非现有API），复用同一`byTargetVerifier`与`OntologyCurrentRecordAuthentication`结果；构造器只由此认证路径调用，不从公共ArtifactView JSON造cap。它保留准确基线、完整derivedView、来源/原答/接受及输出引用，再将有限评估附于此值。只驻留紧凑语义和所选来源；独立读取仍走v25认证，不能信调用者交来的JSON或“verified”位。正常派生不调用只接受v24前像的CurrentTarget来假装再次纠正v25。

条件后继的五文件必须完整闭合，不能仅登记producer-v26：catalog保存基线引用、baseViewSha256、新旁层与overlaySha256及派生view；log仍两行，但按新v4分别为继承header和operation-decision-batch（每项准确前像、已有接受决定、APPLY/DEFER及有限处理见证）；source-map两行分别为来源header和operation-source-bindings（base/计划/决定/原答/所选源的准确引用与SHA）；coverage分别列继承范围、本次选择与逐项处置、真实启动0；admission的业务状态原样继承。五份公共字段沿现有envelope规则，private log/map仍METADATA_ONLY。新增策略另存并保旧全部注册，不改原output-policy-v25.json。新writer/reader有独立类型分派，不能复用强制currentRecordCorrection字段的旧`currentRecordCorrectionDocuments`。

新config-v31只绑定后继plan-v18的准确文件/SHA、来源/范围、基线checkpoint及完整语义摘要、既有决定/必要源码选择和overlay配方，不包含新PATCH或Provider选择。新plan-v18闭合字段为`schemaVersion,profile,semanticHandoffCheckpoint,baseViewCheckpoint,tasks,operationAssessments,graphDisplayGroups`；profile固定既有DERIVE_REVIEWED_BUSINESS_VIEW，tasks为空，两个checkpoint不同；两个选择数组有序、至少一个非空。每项只包含record/edge准确地址、expectedBeforeSha256、已有decision文件声明及SHA，不允许手写业务结论；显示成员另绑定graphRef/edgeKey，effect另绑定operationScopeRef。缺字段/重复/混旧分支在Provider前拒绝。沿v29的共同来源/输出controls元数据冻结与路由核验，但省去currentRecordCorrections及新配方字段，不把该形状伪装成v29。

Reader先独立认证准确v25基线及原当前纠正，再认证计划/既有决定/所选同源材料，重算有限覆盖及overlaySha256，比较原五文件、完整派生值和白名单；保存的见证不是权限。没有新模型回答，不另造raw；原raw和决定按准确引用保留。发生来源漂移拒绝派生，语义审阅缺项局部DEFER。该条件分支的公开HTML/Markdown/BUSINESS_READING从同一核后值生成，不能退回v24旧值或重演Importer旧树。

### 图内组不能使用全局别名捷径

当前Completion已有SCOPED_OPERATION及SCOPED_READ_WRITE_COMPLEMENT组；旧v6模板把recordAliases全局替换，不能表达一张图内才折叠的主单／明细边。不能把新group塞入旧report-v7，不能修改三个摘要绑定旧类或模板来“顺便支持”。

若G0有准确已接受显示决定，新增有限图内投影助手，仅接收`graphRef,edgeKey,recordRef,expectedEdgeSha256,decisionRef`及同图成员，生成独立显示回执并交同级Presentation消费。保留v6布局、六类箭头和原点击卡，不另创图模板；不删除原关系、原路径和计算输入。没有此正例／适配消费者则**全部图逐值不变**，不以未归组冒称识别错。

测试必须同时有合法采用正例和拒绝不同角色／不同操作／跨图泄漏反例。条件任务工时单列，不能在发现G0失败后继续搭通用归组系统。

## 五、第一层出站减噪：改表示，不改识别职责

### 先量实际发送的内容

只读取已保存的真实LOCAL、COMPUTATION、REFERENCE、BUSINESS_BINDING请求各至少一份及当前最大已知样本，登记实际字节／字段／消费者。R/B使用真实完整前置，缺前置则列缺口，不拼造最大样本。分别量bodyStore、sourceUnits、用途、连接、technicalGaps、完整前置、提示和Schema，按实际请求位置计量而非重复相加。

`OntologyUseRequestAssembler.assembleInternal`是出站接点；当前把recipe.gaps完整复制。`OntologyUseMaterialPreparer`已经合并部分Hydrator状态，不能把未出站材料再算作删除收益。Planner、manifest和全部gap原事实保持，`rejectRequiredSourceGaps`等门先对原完整recipe执行，再生成模型表示。

### 有限投影合同

本节规则的已实施范围仍仅为technicalGaps中的具名机械登记，业务原文、必要连接和真实前置保持。它没有处理全局正文共享或输入/校验依据耦合；不能将下面的671/536/1150/217B收益扩大成当前上下文/GB问题已解决。[后继分离详细设计](model-evidence-and-memory-separation.md)另行规定待实施的认证依据、模型投影和共享正文接点，旧规则、旧摘要与旧Reader保持。

新增一个包内纯投影`OntologyModelEvidenceProjection`，规则名`ontology-model-evidence-projection-v1`。输入为当前完整合法input及原gap记录，输出为同形input与私有投影回执。`technicalGaps`数组字段和每kind现有输入形状保持，不增新模型任务、导航轮次、响应Schema或另一套Prompt。

- 仅移出能明确证明纯机械的登记detail、重复定位和无业务影响的解析状态；代码白名单必须来自实物分账，不能按名字含UNKNOWN／工具／异常整类删。
- 对当前阅读确有影响的缺正文、未知调用、精确绑定未决、归属冲突保留最短code及准确unit/use/selection连接。相同机械细节可移后台，不能删它所代表的真实边界或条件。
- 未分类gap保守保留；业务原文、sourceUnits/bodyStore、用途、selectionInventory、necessaryLinks和全部真实前置逐值不变。不得修改已有CONTINUOUS_BLOCK或把候选升为确认。
- 回执保存原gap摘要／位置、出站对应、移出理由和原／新／净UTF-8字节；原完整diagnostics仍可供程序检查。哈希和运行路径只留程序侧。

本次实发材料预核得到四kind真实gap分别772/4058/1245/2210B，不能将程序侧大目录体积算成可删上下文。首条规则只处理已观测的`PARTIAL_NAVIGATION`且`preparationImpact=PARTIAL_INDEX`、字段局限于code/count/preparationImpact/sourceUnitRefs/useRefs的机械行：count为正整数、引用为有效唯一字符串；移出重复的preparationImpact与不在本请求sourceUnits/uses的导航引用。当前sourceUnitRefs恰覆盖全部本次sourceUnits时，以`sourceScope=ALL_INPUT_SOURCE_UNITS`替代重复枚举；真子集保准确原序列表。交集全空、额外字段或未知形状整行保持，不能猜归属；MISSING_SOURCE_LITERAL等真实缺口不改。code/count和当前边界仍可读，完整原gap由原recipe及私有回执定位。sourceUnits/bodyStore/用途/前置不因此改变。该规则收益仅按实测字节计，不宣称容量或GB问题已解决。

纯投影实现已按上述规则生成独立input和私有回执；每条已改gap记录原／新摘要、位置、字节数及具体移出字段和理由。七项纯函数测试通过。对四份实际保存输入做纯投影计量，LOCAL、REFERENCE、COMPUTATION、BUSINESS_BINDING的净减少分别为671、536、1150、217 UTF-8字节，非gap字段逐值一致；这不是模型语义效果验证。v30有限正式链路已通过下述配置级验证，范围见[实施工作单](../../../progress/ontology-model-evidence-projection-implementation-20261102.md)。

启用只在新冻结config-v30显式绑定此规则；缺该字段的旧config严格走原路径，不重算旧请求。输入外层的v2/v3/v4各自合同不变，因为未改形状；这是**表示规则的新版本**，不是把旧模型回答升级。config-v30只用于第一层scoped准备，严格复用原v12对应kind的字段并增加必填`modelEvidenceProjection={ruleVersion}`；不把一个任务的gap摘要当作整批共同值。每个真实Prepared请求的私有source-map另存`projectionReceipt={taskRef,ruleVersion,originalGapsSha256,projectedGapsSha256,removedEntries}`及其规范摘要；由程序计算，不接手写正文。该回执不含自己的hash或最终inputFingerprint，避免自引用；prepared/outcome绑定回执摘要，请求指纹覆盖实际input、私有source-map及规则。不同taskRef各自核验，不增加全局大摘要表。旧v12无此字段仍走identity表示。v29/current不得选择此配置。若只实施减噪，不生成效果plan-v18/config-v31或producer-v26。

实现已在三个scoped Factory入口应用显式规则。标准scoped新start现冻结v38，并在原表示规则外绑定首轮材料与校验规则；v30仍按原表示与校验重开，旧v12重准备及v16 affected仍用原表示。私有回执随prepared/outcome source-map进入现有指纹；发布者按同一规则校验。独立Reader使用配置注入的有限认证回调，从持久run、实际checkpoint和冻结引用核对规则与范围，再按真实已保存prepared outcome、manifest原gap及已选unit/use重算回执；旧Reader缺认证时拒绝新回执。流式读取还核对selectedScope、identity和小型executionBinding的闭合字段与绑定SHA；旧配置继续跳过该树。回调仅在自身生命周期内按冻结引用复用已验的流式元数据，不建立全局缓存。此前v30定向测试覆盖四kind Factory、LOCAL真实保存与新JVM读取，以及mixed、COMPUTATION、REFERENCE的配置级保存和第二层认证重开；使用脚本化测试Provider，不证明真实模型语义。v38的贯通验证状态以[整改计划](../../plans/evidence-ontology-bidirectional-audit-remediation-20261105.md)为准。

验证记录中`W=.workspace/ontology-parent-closeout-implementation-20261102`。`W/configured-projection-run-05.log`包含四kind Factory、两项冻结元数据闭合及LOCAL保存／新JVM重开的通过结果；`W/configured-projection-run-07.log`记录mixed、COMPUTATION、REFERENCE三项配置级及第二层认证重开3/3通过。测试Provider为脚本化夹具，未进行业务模型调用或395派发。

无输出且尚未FINISHED的`ONTOLOGY_TASK_RESULT`查询仅走已存request的任务范围核查并返回未发布状态；不提前建立要求当前run已完成的出版物路由。有输出时仍走正式Reader和相应认证。

第二层scoped refinement在重新打开v30基线及发布派生结果时继续传入同一冻结认证能力；不能退回无认证的默认Reader。默认Reader仍只供无投影回执的历史结果使用。

| 路由 | 冻结及输入选择 | 发布／读取 |
| --- | --- | --- |
| 旧第一层 | 原v12及既有后继，原input版本/原投影 | 原合同原字节，不解释新字段 |
| 新第一层减噪 | config-v30＋原scoped kind＋唯一projection-v1 | 原kind回答/发布合同，Reader按v30重建出站；prepared/outcome保存实际新指纹与回执 |
| 旧当前纠正 | plan-v17/config-v29 | producer-v25/recipe-v15；完整当前认证保持 |
| 条件第二层效果 | 仅G0正例支持的plan-v18/config-v31 | producer-v26/recipe-v16/readiness-v2、五文件v4；按准确v25基线及已有决定重算 |

未知组合在Provider前拒绝。新version在CLI prepare/冻结读取/执行/checkpoint/outcome/Publisher/Reader同时分派；不能只给enum加常量。若真实旧第一层需要其他后继冻结字段，本轮只支持已核的具体旧分支，其他分支继续旧表示，不宣称一次覆盖全部历史合同。

`OntologyRequestFactory`的prepareScoped各kind、result binding、真实presented prompt、fingerprint和measurement、`OntologyCheckpointReader`、`PersistedOntologyRunExecutor`都必须选择同一规则。规则参与冻结及请求指纹；变更后不能命中旧精确缓存，历史原答仍可按原版本读取。本轮使用scripted Provider捕获出站和回存，不发Luna；因此只证明证据／合同保真和字节收益，不宣称减噪后模型语义已验。

## 六、当前纠正CLI：本次结果与继承状态分开

### 闭合摘要及失败语义

保留原`source-analysis-command-result-v1`、v16/v28的v2不变；新`source-analysis-command-result-v3`只用于显式绑定plan-v17/config-v29的当前纠正及其后继等价分支。普通无plan inspect继续旧解释，不能猜它在执行纠正。

v3根字段固定：`schemaVersion,operation,stage,runId,lifecycleState,source,upstream,scope,currentCorrection,inheritedSource,outputs,counts`。stage固定`ONTOLOGY_CURRENT_RECORD_CORRECTION`。

| 字段组 | 准确来源／闭合形状 |
| --- | --- |
| source/upstream/scope | 复用已存请求准确来源／上游；scope沿用mode/requiredScopeCompleteMeaning/requiredScopeComplete，完整性含义固定INHERITED_SOURCE_SCOPE_COVERAGE |
| currentCorrection | `{mode,executionState,disposition,applied,changedFields,reasonCodes,reasonAvailability}`；mode仅NEW_REQUEST或ADOPT_SAVED_PATCH；值从实际纠正／接受收据投影，未保存就null，不由FINISHED推导接受 |
| inheritedSource | `{executionComplete,contractComplete,semanticReviewState,admissionState}`；逐项继承真实旧结果，未知null，不能把它们当成本次PATCH失败 |
| outputs | `{checkpoint,queryableKeys}`；只给该完成结果Reader真支持的公开键，明确含HTML/Markdown/BUSINESS_READING；私有SOURCE_MAP不冒充公开键 |
| counts | `{stageTasks,physicalStarts,reused,validBusinessRecords}`；真实收据有据才填；已有候选采用的本次physicalStarts为0，不把历史次数再次计本次 |

`executionState`使用`NOT_STARTED/RUNNING/SUCCEEDED/FAILED`；`disposition/changedFields/applied`沿用保存收据的实际值和顺序，未产生则null。reasonCodes为封闭安全码数组，reasonAvailability为`RECORDED/NOT_APPLICABLE/LEGACY_REASON_NOT_RECORDED`。本计划不改既有业务采用状态枚举，不让摘要重新推导业务。

executionState是**新摘要映射**，不是收据自带字段，按下表闭合；disposition包括现有PENDING_ACCEPTANCE/APPLY/DEFER/REJECT/DEPENDENCIES_CHANGED/VIEW_PROJECTION_UNSUPPORTED，按原收据原样读取，不能把后两项说成已经应用。

| 已存生命周期与局部收据 | executionState／业务说明 |
| --- | --- |
| QUEUED且无执行收据 | NOT_STARTED；结果/物理启动未知则null |
| RUNNING且无终态 | RUNNING；不得根据局部回答宣布发布完成 |
| FAILED，无完整输出 | FAILED；优先实际outcome诊断，否则受控失败收据，旧缺原因明确legacy |
| FINISHED且输出与完整纠正收据绑定 | SUCCEEDED表示本次工程链完成；applied/disposition独立读取，PENDING_ACCEPTANCE/DEFER不变成APPLY |
| FINISHED缺输出/所需收据，或终态与收据冲突 | 拒绝摘要并报告安全合同错误，不猜成功，不自行修run状态 |

同一请求的NEW_REQUEST与后继ADOPT_SAVED_PATCH是不同run的事实；采用run本次启动0，先前候选run真实启动仍在自身收据和账本。摘要不得把二者合并计数。

实际当前分支中newRequest不携接受决定，其合法完成结果是PENDING_ACCEPTANCE/applied=false；APPLY来自后继adoptSavedPatch，且本次modelStarts=0。测试不得用不存在的“newRequest直接APPLY”当正例。

现有`RunInspection`不保存一般失败原因。仅当前纠正分支复用`PrivateModelJobResultStore.writeTerminalFailure/readTerminalFailure`保存一个run/plan绑定的控制失败收据，phase=`ontology-current-correction-control`、jobKey=`control`。它不是模型启动，不预占、不伪造started/outcome；只保存run/plan摘要及安全reasonCode，不公开exception message、路径、源码或堆栈。Provider/结构失败优先读取实际已有outcome.diagnostics。旧FAILED缺原因保留LEGACY_REASON_NOT_RECORDED，不回填推测。

控制失败收据闭合字段为`schemaVersion=ontology-current-correction-control-failure-v1,runId,planSha256,reasonCode,inheritedSource`。inheritedSource为null或已存父output的executionComplete/contractComplete/semanticReviewState/admissionState，未知项不猜；不为此重开大图。Runtime桥先将planSha256与准确冻结计划文件SHA核对，formatter不能从ObjectNode伪造原非canonical文件SHA，只核形状及run绑定。

安全码在此闭合，不解析异常message推原因，也不把现有统一mismatch捏造成更细已知原因：

| code | 生产点和使用条件 |
| --- | --- |
| CURRENT_ACCEPTANCE_DECLARATION_INVALID | 新纯声明parser拒绝字段/metadata格式、独立author或声明间绑定；发生在分配run前，不伪造run失败收据 |
| CURRENT_PATCH_ACCEPTANCE_MISMATCH | 现有完整verify拒绝候选/权限/收据等任一准确接受约束；不擅分成“作者错/来源错” |
| CURRENT_CORRECTION_SOURCE_BINDING_FAILED | 在现有来源/当前前像认证接点捕获已具名绑定拒绝，不能捕获所有IllegalArgumentException就套此码 |
| CURRENT_CORRECTION_PROVIDER_FAILED | 实际Provider失败终态及已有outcome，未知STARTED不套用 |
| CURRENT_CORRECTION_RESPONSE_INVALID | 实际已保存回答的JSON/Schema/引用检查失败，不用于无回答的来源失败 |
| CURRENT_CORRECTION_EXECUTION_FAILED | 当前控制分支其他失败的固定安全兜底，不公开未审异常字符串 |

receipt.issues中的DEPENDENCIES_CHANGED/VIEW_PROJECTION_UNSUPPORTED等是已有局部处置，保留在disposition及其对应说明，不自动升格为Provider失败。mode由已核`execution.mode=newRequest/adoptSavedPatch`分别转换为NEW_REQUEST/ADOPT_SAVED_PATCH，未执行时只可由冻结计划判mode；stageTasks取真实execution.tasks长度，physicalStarts取execution.modelStarts，均非背景395。控制失败未写这些值时保持null，不从文件名猜。reasonAvailability无失败时NOT_APPLICABLE、有受控失败时RECORDED；旧未记原因的FAILED为LEGACY_REASON_NOT_RECORDED。

当前纠正`execute-step`持久化FAILED应返回既有失败码2；成功执行的inspect即使读到FAILED仍返回0，JSON如实报告。旧协议返回行为不变。CLI不再吞掉失败后用0伪装成功，不自动重启或续发未知STARTED。

### 接受检查尽量前置，不放松来源门

已存候选采用在分配新run／准备大材料前，先做接受文件的纯语法、metadata形状、独立expectedAuthor、已声明候选／前像摘要一致性检查。当前`OntologyCurrentPatchAcceptance.verify`需要已经完整认证的Candidate，**不能在此直接调用或伪造Candidate**；最小修改是在同一类抽出共享的纯shape/metadata/声明比较函数，verify继续调用它，再执行全部候选/权限/来源收据检查。预检返回ParsedAcceptanceFacts而非Decision/cap，不授采用权。metadata复用`OntologyPublicationSupport.metadataNode/metadataModuleReference`；不能手造较弱decoder。尚需读取才可验证的来源／完整候选留原认证门，不能将预检成功冒充完整接受。

当前实现已在分配run前按计划文件声明和SHA读取接受文件，并在重新准备当前纠正时重做同一纯预检；原候选、权限和来源完整门仍保留。v29的start、execute与显式plan inspect共用v3投影，成功摘要只选读正式v25日志并核对保存绑定，失败摘要使用run/原计划文件SHA绑定的私有控制收据；普通inspect保留v1。八项CLI摘要／终态控制和七项接受声明直接测试已通过；隔离正式产物还独立读取已有v25并验证显式plan的v3 inspect。该验证未新建业务纠正运行，范围见[CLI工作单](../../../progress/ontology-closeout-cli-20261102.md)。

wire形状的失败原件作为直接反例，**不同时接受两种形状、不自动转换原接受文件**。准确新输入由正式收据序列化，旧失败原样保留。start、execute、显式plan inspect共用同一个只读摘要投影，不为解释状态再恢复整树。

## 七、精确修改位置与验证顺序

以下是候选最小接点，实施只改G0证实需要的文件，不以表中列出就全部重写。路径均相对本模块；已有三类历史实现和旧模板保持。

实际生产路径前缀：`K=src/main/java/org/sourceanalysis/app/analysis/knowledge/`，`I=src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/`，`C=src/main/java/org/sourceanalysis/app/adapter/cli/`，`R=src/main/java/org/sourceanalysis/app/runtime/`，`A=src/main/java/org/sourceanalysis/app/artifact/`。这些只是文档缩写，不是新包或新模块。

| 修改级别 | 精确文件／职责 |
| --- | --- |
| 构建必需 | `pom.xml`、`bin/source-analysis`；四份正式资源，具体名称和SHA见第三节；新本地配置从正式资源取路径，历史配置不改 |
| CLI必需 | `C/SourceAnalysisCliCommandResult.java`增加限定v3；`C/OntologyConfiguredRuntime.java`分派/安全失败/早检；`K/OntologyCurrentPatchAcceptance.java`抽纯声明检查，`K/OntologyCurrentRecordCorrection.java`窄转发。复用`R/modeljob/PrivateModelJobResultStore.java`现有接口 |
| 出站减噪必需 | `I/OntologyRequestFactory.java`和新增`I/OntologyModelEvidenceProjection.java`；原assembler、recipe及材料不改 |
| 冻结及重建同迁 | `C/OntologyConfiguredRuntime.java`、`C/OntologyFrozenSourceRouting.java`、`K/OntologyCheckpointReader.java`、`K/OntologyCheckpointPublisher.java`、`K/OntologyCatalogPublisher.java`、`R/OntologyArtifactReader.java`、`R/OntologyUseExecutionContext.java`、`R/PersistedOntologyRunExecutor.java`；第一层与第二层的真实消费者透传同一冻结认证能力，不另写第二Reader |
| 仅效果G0正例触发 | `K/OntologyBusinessReadiness.java`、`K/OntologyBusinessReadinessPresentation.java`、`K/OntologyBusinessReadingProjection.java`；必要时新增`K/OntologyBusinessEffectAssessment.java`。它只验证已有接受，不生成业务决定 |
| 仅效果正式发布触发 | 上述Publisher、ArtifactReader和Runtime/SourceRouting的效果版本分派，以及`A/AtomicCanonicalPublicationEngine.java`；新五文件v4和独立策略，不能放松v25旧v3门。v30认证透传已实施，不表示条件效果版本已实施 |
| 仅显示组正例触发 | 一个有限图内投影helper及同级Presentation消费者；名字在G0确定职责后登记；旧三类和旧v6模板不改。没有正确现成消费者就不把组数据塞入旧全局别名 |
| 明确保留 | `K/OntologyBusinessViewImport.java`、`K/OntologyRelationSemanticCompletion.java`、`K/OntologyCatalogRenderer.java`及`src/main/resources/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html`原资源；实际模板路径由原资源SHA定位，不复制一个同名新模板 |

本轮生产实现涉及12个既有Java源码和一个新的投影helper；readiness、上述三个受摘要保护的历史源码及旧模板均未改。

| 单元 | 生产／构建接点 | 直接验证接点 |
| --- | --- | --- |
| 正式构建 | pom.xml；bin/source-analysis；src/main/resources/org/sourceanalysis/app/artifact/policies/；运行说明及Skill引用 | CanonicalArtifactPolicyRegistryContractTest；正式source/classes/resource摘要检查、classpath拒绝tmp、fresh code source |
| 有据效果／图内组（条件） | analysis/knowledge/OntologyBusinessReadiness、BusinessReadingProjection、BusinessReadinessPresentation；必要时新增有限EffectAssessment；Publisher/Reader/Runtime/Atomic仅作条件版本分派 | OntologyBusinessViewImportTest、OntologyRelationSemanticCompletionTest复用正反例；OntologyBusinessViewRendererTest；CurrentCorrectionPublisher/ReaderTest及七图交互 |
| 出站减噪 | OntologyRequestFactory、纯ModelEvidenceProjection；冻结配置、Checkpoint/Publisher/ArtifactReader及执行器透传认证 | 四kind真实Factory出站、冻结元数据反例及配置级保存／独立重开，见第五节回执 |
| 当前CLI | SourceAnalysisCliCommandResult、OntologyConfiguredRuntime、CurrentPatchAcceptance及CurrentRecordCorrection；复用PrivateModelJobResultStore与Skill reference | CLI摘要／终态控制和接受声明直接测试，以及已有v25显式plan inspect，见第六节 |
| 最终正式验收 | 既有CLI/Publisher/Reader/HTML/Markdown/BUSINESS_READING | OntologyCurrentCorrectionArtifactContractTest；src/test/js/ontology-business-view-v6-interaction.test.cjs；真实守恒/计量回执 |

每个代码单元：直接反例RED→最小实现→仅相关测试GREEN→同步当前设计。Java17、小夹具及直接JUnit；重型串行，不跑全仓套件。既有无关testCompile故障单列；不能把它说成main编译失败，也不能靠tmp旧class掩盖主源码不可编译。

## 八、最终门与估计

顺序：**正式构建G0 → 有据效果／显示组G0 → 出站减噪与CLI（可独立开发，重型串行）→ 正式产物零模型贯通。** 五步实施checklist由原父计划维护，不另立冲突计划。

有效工时：正式构建4—8小时；效果／显示组7—11小时（含取得准确已有正例后的条件实现，缺决定则只交缺口）；减噪4—7小时；CLI2—3小时；最终2—3小时，合计19—32小时。前约1小时先核G0能否成立，若失败应据实更新分支与工时，不能继续给无前置能力堆代码。不是新的模型运行时间，也不承诺固定内存下降。

性能验收同输入/JDK/2GB堆/准确操作、串行对比wall/RSS/读取次数和字节，正常旧整树恢复0、全源码正文恢复0，独立来源认证保持。构建去叠层主要消除环境依赖，不必然降低GB；减噪只降低实际移出字段字节，不降低模型调用数；效果／摘要不允许为解释再重复重开。若超过已有同条件RSS/耗时，报告真实回退和读取差异，不以网页快代替正式链路快。

交付必须有正式classpath、编译／资源身份、实际code source、差异白名单与逐值报告、保全原件和3/3账本、正式发布／独立读取、v6交互、实际容量与性能。若效果/显示组G0全部DEFER，**不为了凑流程新建一次纠正或伪造派生决定**：小夹具验证受影响发布合同，真实大数据仅用正式产物独立认证/导出既有v25，并明确“原正式发布保持，本轮未新发布”。若G0有采用项，才按上述条件后继准备/执行/发布/fresh读取，不再调用当前纠正newRequest。Provider使用拒调守卫；新业务启动0、395派发0。无决定的能力按DEFER交付，不提升WITHHELD、不宣称全语义正确。未经用户批准，不恢复大范围识别。

## 九、已验证的有限实现及继续保留的边界

本轮正式Maven编译631份主源码通过；三历史class从正式源码复现原SHA。生产classpath只有一个正式应用根及Maven运行依赖，拒绝tmp/workspace覆盖、多个正式根和作为普通依赖混入的本项目自身JAR。默认IDE输出发生过构建后改写，正式运行采用既有Maven的`target/ontology-runtime`输出；不终止IDE，不复制旧class。

`config-v38`属于第一层标准scoped新请求，冻结投影及首轮材料／校验规则；历史v30保留其原投影语义，旧v12重准备及affected v16使用原表示。每任务的回执、实际input、指纹及原recipe由真实保存请求重算。私有source-map有投影标记但Reader没有冻结/run绑定认证能力时拒绝。第一层Publisher、前置查询、第二层scoped refinement、独立ArtifactReader全部透传该能力，不能只改第一层的三个执行分支。

真实四kind组装与scripted Provider、正式发布、新JVM读取及第二层复用已通过定向检查：最终64项直接回归和3项完整配置选择器通过；没有新Luna业务调用，不据此宣称模型业务语义提高。未启动plan-v18/config-v31/producer-v26。原30行效果、4个显示组及3条操作互补决定保持，不把meaning接受或读写互补扩大成新写入/反向或主单明细等价授权。

实际四kind input净删671/536/1150/217B；当前保存集合最大input样本977843→977291B，非gap值逐值保持。其余指令、Schema及包装不变，完整上下文按实际measurements记录；保存集合上界不代表缺前置/未准备任务或全系统上界。收益仅为表示减量。

CLI实际接受早拒绝不创建run；1035份累计账本无变化。显式v29摘要准确区分本次APPLY和继承合同状态。历史FAILED可查询，旧原因未记即明确未知，查询成功退出0不被称为执行成功。普通inspect保留旧版本解释。

最新正式v25 HTML与已有采用后版本逐字节一致，机器阅读与原`OntologyBusinessReadingProjection`一致。该既有投影对四量应用已接受的角色说明，原catalog保留原生值；比较时不能将这项正常投影视为本轮业务改写。保留四修复、三采用、全部条件/有序路径、23/36见证及67图。正常导出34.511秒/775557120B RSS，机器读取31.416秒/920395776B；JFR诊断开销单列，不能拿它与未录制结果直接归因比较。

仍有实际读取放大：JFR观测一次导出读取约3.54GB，旧catalog/source-map存在同文件多份字节长度的累计读取；两个约325MB frozen各流读一次。旧Importer未加载，流式核验不等于历史整树重放，也不能将语义输入5MB说成磁盘只读5MB。后续仅在证明认证范围可共享后复用同请求的已核句柄，独立进程仍fresh；本轮不追加全局缓存。原始JFR和准确文件分账保留，不把逐事件大JSON送给模型。

实际IAB验证全景及六场景、对象/明细和内容按钮；准确edgeKey的键盘入口可读字段、条件、动作和结果。密集SVG标签鼠标可命中相邻关系，属于旧展示限制，保留在Backlog；不修改v6模板，不误写“全部鼠标点击已解决”。完整采用、全局判同、跨单位/币种、完整算法及全395语义继续分别开放。

验证夹具必须来自真实prepared版本：新LOCAL观察、R端点证明及B前置不能套用旧K1台账。直接javac须显式编译被shell字符串启动的fake Provider；否则测试环境PROVIDER_FAILED不能归因Luna。v30测试以canonical冻结字节验证小字段闭合/摘要，不为错误夹具放松生产。所有成功测试Reader/Publisher使用实际store+journal认证，不用no-op回调掩盖接线遗漏。
