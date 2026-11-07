# 新组成与操作分项交接：薄实施和验证子计划

**当前处置：** 零模型预核与两轮真实业务修正实验已完成；后继已由[原子迁入六步计划](evidence-ontology-atomic-repair-production-migration.md)完成producer-v29有限发布及fresh/HTML验收。原S1—S3逐旧字符串资格方案不另行建设，由两种真实保存pair的只读adapter替代；本页原实验步骤保留历史，不据此追加调用。准确完成边界见[生产交付](../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)。

> **For agentic workers:** 两轮各2次真实薄实验已结束，全部追加额度已用完。本页保留原资格及首轮验收历史；当前零模型生产迁入按[原子机制薄计划](evidence-ontology-atomic-repair-production-migration.md)和拥有设计第14节执行，须另获实施授权。不得据本页启动更多模型或修改生产。

**Goal:** 让已有准确审阅能够按叶采用，分开条件、动作及结果；对未获语义接受的库存组成如实保留，不补造父对象。

**Architecture:** 复用当前紧凑本体、原答、必要出处与既有typed review。给旧字符串分项增加受保护的资格绑定，经同一有限投影交给正式发布及独立Reader；不全量恢复历史。

**Tech Stack:** Java17、现有Jackson/CanonicalJsonCodec、冻结Reader、JUnit/Surefire、现有CLI和五文件存储；无新依赖。

**Spec:** [拥有详细设计第12节](../modules/evidence-ontology/scoped-relation-refinement.md#scoped-semantic-followup)。归属[原T00—T08计划](evidence-ontology-scoped-relations-implementation.md)E05/E07/E09/E12/E13的后继缺口，不覆盖已完成交付或父计划。

**状态：前置零模型实验完成，生产S1—S3仍待实施。** [实验交付](../reviews/evidence-ontology-scoped-semantic-zero-model-experiment-20261103.md)：实际正式class/Reader复现旧关联及当前投影，65机制断言与1,247文件守恒通过；没有新增模型、正式publication或395派发。新资格逻辑仅在隔离夹具验证，未计作生产已实现。

**业务修复补充：**仅完成下列S1—S3资格接线不足以宣称三个业务问题修好。首轮两次真实纠正/核对关闭6/13问题；后继另获授权的两次原子纠正/核对关闭剩余7个原位置，拒绝两条错误额外陈述。正式新合同发布仍未迁入。实际结果按[详细设计13.9—13.10](../modules/evidence-ontology/scoped-relation-refinement.md#139-真实两次实验的可复用结论与修订边界)、[首轮交付](../reviews/evidence-ontology-scoped-semantic-two-call-experiment-20261103.md)及[原子后继交付](../reviews/evidence-ontology-atomic-seven-fix-experiment-20261103.md)核验，不能把实验采用写成全部生产修好。

**当前迁入取舍：**不同时实施原S1逐旧字符串补资格和第13节首轮跨localKey/整问题双票生成器。已有真实新答直接走第14节保存pair读取、原子采用及统一存储；旧格式只读兼容。G0必须从正式v28前向恢复两组实际pair，不能将实验14个采用目标或最终HTML当作已正式认证的base。生产差异表、最少8个owner及6步验证均在新子计划，保留本页历史状态而不重复建设。

## 固定约束

- 不重跑395项，不重跑源码分析，不全量恢复历史。S0—S3仍是零模型生产候选范围；B1/B2已另获两次实验授权并用尽，不新增开发、审阅、子代理或第三次业务调用。
- 保住四条修复、三对采用、七条组成事实、原13条件、已采用普通关联、原答及全部来源；原3+1历史不变，两次新启动准确追加到同一共享预算，不能抹掉或重置。
- 不按名称、外键、共表或显示位置判同/归父；不预设两个库存归商品或仓库。
- 原request/raw/response/review不改写；无合格作者/准确接受不能制作一份新文件冒充旧决定。
- 实施时每个代码单元先直接反例失败，再最小Java修改、相关检查通过、同步拥有设计；重型验证串行，禁止全仓套件。

## 主要审查风险

1. 有连续引文但缺语义接受：仍候选；不能自动产生组成。
2. 合格审阅给旧字符串补了操作/依据：应该能够采用，不能所有旧叶永久拒绝。
3. 当前库存清理被借给序列号：绑定必须拒绝，正确兄弟和旧仓库关联保持。
4. 旧作者或前像缺失：只能保提醒；禁止由适配器补接受。
5. 旧输入重开被新投影改变、或换版本重置额度：旧配方与3+1历史逐值保持。

## 范围和时间

| 步骤 | 输入→输出 | 继续门 | 预计有效工时 |
| --- | --- | --- | ---: |
| S0 来源与决定预核 | 当前v28、一次补读与旧review→目标/原文/决定/缺口矩阵 | 准确分开缺证、缺绑定、缺审阅；不虚构真实接受正例 | 0.5—1小时 |
| S1 有限资格及采用 | 原叶＋合格review→可认证资格和分项状态 | 有合法采用正例，缺作者/前像/操作的反例拒绝 | 2—3小时 |
| S2 冻结及独立读取 | 新input/recipe配对→正式发布与重开一致 | 旧配方输出不变；同源、权限、摘要门保持 | 1—2小时 |
| S3 详情和守恒交付 | 正式分项→既定v6详情、来源与性能报告 | 四修复、三采用及非目标值不变，点击地址一致 | 1—2小时 |

零模型实施暂估**4.5—8小时有效工作**；这不是两个新组成会在该时间内获业务确认的承诺。缺接受时允许完成机制及缺口交付，不用伪造决定凑通过。未来Luna补读另行授权、另计实际等待；本计划当前调用额度0。

## S0：来源和语义决定预核

**输入：**当前正式run`151750b23e1633dc72644d8c609bcc3b4ee0d6ef9ec0f58b5ab728a2965a6545`；原补读request/raw/response/review；当前保护清单和准确来源索引。

**输出接口：**设计约定的预核表，逐项含原答身份/位置/前像摘要、已有原文、原操作、审阅作者/权限及接受位置、缺口类别和是否可零模型采用。它是准备回执，不是业务答案或新的授权台账。

- [ ] 认证两条组成、7条新条件和4处旧资格，核两个有据字段叶；其余分项只登记真实处置，不扩成全目录审阅。
- [ ] current-stock的连续引文和动态查询参数分别记录；不把可选查询条件变成全操作必需条件。
- [ ] serial的虚构/非连续/歧义原引文保持；批量创建、入库及单据处理按各自对象核材料。
- [ ] 检索已有合格接受，核是否确实覆盖同一response和相同值；未找到明确写“缺准确接受”，不写“源码不存在”。
- [ ] 报告25个未绑定分项，不将其计成25份源码缺失；核原13条件与七事实只守恒。
- [ ] 冻结允许差异；无可认证决定时，不编造真实采用正例。后续工程正例使用隔离scripted夹具，真实数据仅候选/隔离/旧事实保持。

S0不需要业务模型或大历史重放；如缺原答/准确来源，停止受影响采用分支，其他独立项继续。

## S1：补旧叶的有限资格，复用现有采用

**Modify:** `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java`。

**Test:** 扩展已有`OntologyScopedRelationFacetTest`和`OntologyScopedRelationAdoptionTest`；不新建运行框架。

**接口决定：**在`applyScopedFacetReview`的现有review分派增加source-review-v2；沿第12.4节的qualifications合同处理。输入仍为原response、准确review和操作菜单；输出仍为当前scopedRelations的资格和采用状态。现有v1及原投影不变。新input-v3只给所选savedReading附加真实`operations`，不得伪称旧request已有该菜单；来源须同任务、同对象、同操作级物理单元，整文件含多操作时核已有位置见证。资格不能含替换后的业务文本。

- [ ] **RED：**增加`reviewedLegacyFacetMayBindSaveOperationWithoutChangingRaw`：原字符串无操作/依据，有合格资格和接受后该叶可采用，raw和兄弟仍不变。
- [ ] **RED：**增加`qualificationWithoutAcceptanceCannotAdoptComposition`、`unattributedHistoricalQualificationRemainsAdvisory`、`wrongValueOrOperationCannotBorrowSiblingEvidence`；分别断言候选、不补作者、错误叶隔离/拒绝而旧关联保持。
- [ ] **RED：**增加`sameFileDifferentOperationDoesNotSatisfyQualification`：查询和写入即使来自同文件，也不得共用另一操作的引文范围；缺准确范围仍候选。
- [ ] **RED：**增加`operationConstraintCannotBypassOperationGateByCategory`：有具体操作含义的约束不得借constraints类别跳过操作检查，普通缺证说明不渲染成业务前提。
- [ ] **RED：**增加`reviewMayPreserveExistingIsolationWithoutReactivatingClaim`、`conflictingQualificationsCannotReclassifyTwice`；不得为认证拒绝先把坏叶恢复有效。
- [ ] **最小实现：**复用现有规范值摘要、引用定位和accepted/rejected检查；资格只改变派生用途及核验状态，前像、原句、地址和出处保持。
- [ ] **GREEN：**定向Java17编译本次测试，再执行`mvn -Dtest=OntologyScopedRelationFacetTest,OntologyScopedRelationAdoptionTest -DskipITs=true surefire:test`。当前Maven test生命周期存在无关EntryCodeCollectorTest编译阻断，沿正式构建的定向测试路径，不修无关模块、不用tmp覆盖生产class。
- [ ] 同步详细设计的实际实现状态；真实review仍无权限时不得以模拟通过宣称库存组成已确认。

复用原测试：连续换行/多匹配区分、query不能借save依据、同端点不同角色、多普通关联不要求唯一父、规范JSON摘要和累积幂等；仅在新行为改变它们时复跑。

## S2：新配方冻结、发布及独立读取

**Modify:** `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`、`src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java`，及S1拥有类内的输入/配方分派。

**Test:** 扩展`OntologyScopedRelationPlanRuntimeTest`、`OntologyScopedRelationArtifactContractTest`。

**接口决定：**拟新增input-v3/recipe-v3，外层零任务ADOPT_SAVED_READINGS和现有profile/五文件集合保持。公开输出仍用现有字段，目标不变producer-v28、view-v1、plan-v20/config-v33；首个反例必须证明准确版本组合可冻结、发布和独立认证。若实际需要改公开形状，先回设计列差异，不能默改旧合同。

- [ ] **RED：**新增`scopedV3ReviewBindingIsFrozenAndReopened`、`v1AndV2RecipesKeepHistoricalBytes`、`changedReviewOrSourceIsRejectedBeforeExecution`。
- [ ] **最小实现：**所有分派消费同一新输入/recipe表；Reader重算相同有限投影，不能信任保存的ACCEPTED/VERIFIED字样。
- [ ] 只改有实际失败的调用点；Publisher、Atomic和policy默认不改，沿既有五文件门验证，不先扩到七个owner。
- [ ] **GREEN：**相关两个测试类经定向编译/Surefire选择通过；Provider设拒调守卫、执行tasks为空、预算无变化。
- [ ] 合格小夹具完成真实CLI发布，结束写进程后新JVM恢复同一已采用叶；真实库存数据若无合格接受则仍不产生新组成。

## S3：v6详情、正式实物及保护验收

**Modify:** `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedCompositionPresentation.java`，仅在原详情不能准确显示分项时修改。

**Test:** `OntologyScopedRelationPresentationTest`及本次实际变动的交互用例。

- [ ] **RED→GREEN：**`acceptedActionIsNotRenderedAsQueryPrecondition`、`unreviewedMembershipCannotNestObjectOrRedirectEdges`、`jsonMarkdownHtmlShareTheSameQualifiedFacet`。
- [ ] 两端打开同一已采用关联地址；旧关联不因新完整卡坏叶而消失；不新增SVG几何、不改图边去冒充采用。
- [ ] 对照指定v6及当前v28，核对象属性/明细、关系字段/条件/动作/结果；新决定缺失处准确保留候选或缺口。
- [ ] 正常真实数据Java最多3次：准备冻结、执行发布、新JVM读取导出。只读必要材料，同次复用基线；额外失败诊断单独说明，不按记录反复启动。
- [ ] 四修复、三采用、七事实、13条件、原答/源码摘要、3+1历史、有序条件/路径/操作数、非目标图JSON逐值守恒。所有新增调用计数为0。
- [ ] 报告各进程wall time、峰值RSS和读取字节；没有方法级计数就报未测，不拿FileRead数推算旧链恢复次数。不为本次设计承诺固定内存降幅。
- [ ] 交付正式HTML、准确允许差异及剩余补读菜单；状态分开写工程、旧决定复用、两个组成语义和真实缺证。

## 历史补读菜单：两轮授权已执行，不再启动

下列是首轮设计时的菜单，已有两轮真实实验处理固定问题，原件和授权分别保留。当前不重开菜单；正式迁入仅认证已发生阅读，剩余新语义需求仍须另行范围授权，不为生产合同变化重读395：

- 当前库存：判断已有证据支持的有限组成范围，解释可选查询条件；允许不认定组成。
- 序列号库存：自行纠正引文，结合批量创建可不写仓库与入库写仓库等原材料说明归属范围；不能照开发者给定答案填。
- 操作分项：把选中原句归到准确对象/操作和条件、动作、结果或缺口；混合句需要新结论时只补该位置，锁定旧正确兄弟。

缺完整方法/SQL先同源定向补文，不先调用。当前历史为3+1+2+2，不能换run重置。真实输入及Schema/原答计量见两份交付；旧143,415字节只是更早实测。下方B1/B2逐issue双层验收条目保留其首轮历史合同，不作为新生成流程；当前生产目标与测试以第14节原子合同为准。

<a id="business-repair-gates"></a>

## 真正业务修复的验证门：实验实际状态与正式目标

2026-11-03真实薄实验已执行B0—B2及实验B3：纠正/独立核对均SUCCEEDED；3关联＋10分项＋1解释有效，6问题关闭、7未决。旧1,247个保护文件、25实发源码单元、原3+1及预算增量2核验通过。安全复验命令：`node docs/modules/evidence-ontology/experiments/scoped-semantic-two-call-20261103/verify.mjs`，不启动模型。

| 门 | 实际结论 | 尚不能声称 |
| --- | --- | --- |
| B0 | 固定13位置/前像、同源25单元与保护清单已核 | 没有新增全生命周期证明 |
| B1 | 真实Luna纠正已保存；两对象均提出范围结论和原子分项 | 3问题的typed引用错误、2引文无效，不能说全部合同/语义通过 |
| B2 | 独立真实核对已认证；17叶接受、3叶拒绝，8整问题接受、5拒绝 | 问题/叶存在矛盾，不能用整问题ACCEPT放行坏叶 |
| 实验B3 | 14目标实验采用；10新分项真实通过现有Java叶采用函数；新进程重算和13新入口＋旧解释鼠标点击通过 | 未安装正式publication，未通过新生产CLI/Reader合同；序列号完整边界仍未关闭 |

下面保留正式验收要求，方框不是本次实验完成度。生产B3需另行实施授权，不能因实验通过自动勾全。

后继原子实验实际通过：固定7问题，13个程序生成atom，11接受/2错误额外项拒绝；新增5操作分项、1有限边界，5次引用复用4个旧记录。原子核对一次决定，覆盖缺口只列原题未覆盖片段，程序推导7/7完成；不是忽略坏叶后把问题无条件标成功。准确边界及处置存入实验catalog，5/5 Java叶门、保存原答新进程重算、边界与5分项鼠标点击通过。保护文件1,312项、旧14目标及原件保持，3+1+2历史不改，本次共享预算再准确+2。实发178,992/210,416B，Schema6,370/6,485B；不宣称减量或正式发布。

后继安全复验：`node docs/modules/evidence-ontology/experiments/scoped-atomic-seven-fix-20261103/verify.mjs`。本次2/2已满，不自动第三次；生产迁入仍须消费问题内陈述、物理范围取文、原子审阅及准确采用/替代，不能回到旧跨localKey台账和整问题双重表决。

### B0：零模型完成可执行问题交接

输入现有正式结果、原答及原25单元；输出固定issuePlan、允许变化和保护清单、实际完整材料及关闭的任务配方。两条新组成、7条条件和4处提醒是当前夹具的13个位置，不是13个模型任务。

- [ ] 逐issue有准确原身份/位置/前像，重复输入按准确来源幂等，不能按名称配对。
- [ ] 同操作的真实完整方法/SQL及必要调用者可从冻结Reader取得；同文件不能当同操作；缺正文列真实缺项，不启动无材料阅读。
- [ ] 当前Luna原答/旧批注均标为待核主张；不预填父对象、改后分类或业务文字。
- [ ] 原25个MISSING与真实缺正文分开，确认原3+1及共享剩余额度。当前只设计，允许启动数为0。

### B1：真实定向纠正，必须产出问题对应答案

未来另行授权后，由同一Provider执行1次Luna/low、fast纠正。物理启动记入同一稳定目标的准确追加和共享预算；不得把本门写成新的原生三次池。

- [ ] 实际Provider请求包含完整必要原文、固定问题、原答及保护边界；源码不递归附加、不附全部历史。
- [ ] 新scoped-v2的issueResolutions精确覆盖输入键，KEEP/REPLACE/RECLASSIFY/RETRACT有准确原后值引用；INSUFFICIENT有具体缺项和已读材料。
- [ ] 两库存各有范围结论，可确认组成或有据保留独立并确认普通关联；不得为了通过强判父对象。
- [ ] 混合句产生可定位的原子分项或有据撤回；保持具体对象和操作。真实新的引文/解释由Luna输出，开发者不补答案。
- [ ] 保存实际request/schema/raw/response和失败终态。格式或明确来源不合格的目标不装成成功；不自动增发修复调用。

### B2：真实独立核对，补齐可认证的审阅交接

未来同一授权明确允许的第二次调用，使用独立请求和实际B1回答；不能回放手工accepted决定。

- [ ] 核对实际看到完整相同原文、实际修正、原问题及支持/反例，逐issue给ACCEPT/REJECT/NEEDS_SOURCE，不生成新的替代文本。
- [ ] 请求、原答和proposal摘要准确对应；缺审阅或同一个生成回答冒充独立核对必须拒绝。
- [ ] 程序从真实已保存job和冻结角色授权生成作者/范围收据，不接受模型自报reviewer；无作者旧批注仍只作历史线索。
- [ ] 错proposal、错sourceBasis、错误模型绑定、未知STARTED、越界issue、只有一个reviewer字符串均有拒绝反例。
- [ ] 不强迫核对ACCEPT；被拒目标继续未修，已接受独立兄弟可以采用。本设计不自动第三次调用。

### B3：实际修正被正式采用且图中生效

输入真实B1/B2和准确采用权限；沿现有执行、发布和Reader接通。核心owner最多先限定Material、Runtime、ReviewedComposition、Reader、Presentation；新公开回执需要的Publisher/Atomic/policy登记单列，不借机扩展其他模块。

- [ ] **真实正例：**至少一项新业务结论或混写修正正式采用；旧关联复现、模拟夹具和候选计数下降均不能代替。
- [ ] 旧目标保持历史，准确替代关系指向新值；有效视图不再同时输出旧错分类和新正确分类。两个同端点不同角色仍分别保留。
- [ ] 确认组成、确认普通关联和展示NEST分别验证，不能只改HTML节点；已采用仓库普通关联不被新组成覆盖。
- [ ] 写进程结束后，新JVM复核B1/B2原答、来源、前后值和采用，并恢复同一当前结果；JSON/Markdown/HTML实际展示该修正。
- [ ] 四修复、三采用、七事实、原13条件、全部原始来源/账本、非目标值及有序路径保持。业务图按JSON值和数组顺序比较，模板按原规则核；禁止按名字合并。
- [ ] 逐项报告修复、未通过、真实缺证；候选/隔离不计已修复。两个库存均须有经核对的明确范围判断，混写须有实际生效的正确分类，审阅须真实可追溯。

非本系统反例复用员工—多项目、设备—机构—状态、查询筛选—发放写入等小夹具，改名/改ID/换序后映射结果一致。它们检验程序，不代替这两个真实目标的Luna核对。

原4.5—8小时仅为S0—S3资格接线的规划估计，不是上述真实语义修复已完成的时限。B1/B2先以薄实验验证新回答及真实收据，再据实际成功机制确认必要生产差异；不得把实验正确直接说成生产已贯通。新公开合同及审阅信任来源须统一版本化，不能偷用v28纯投影兼容假设。

## 完成标准与明确不做

计划完成要求合法精确决定能采用、错误资格被隔离、正确结果和来源保持、正式发布与新JVM/HTML一致。**不要求程序在零模型、零新审阅的前提下自动补出两个组成答案。** 有准确来源但无接受继续候选，强生命周期主张缺证继续缺证。

不迁入自动判同、唯一父推理、通用约束执行、全生命周期证明、绘图布局修复和新授权启动API。不把旧review补作者作为“接线修复”。全部新语义仍未通过时如实交付，不以工程正例或旧图回放冒充新Luna修复。
