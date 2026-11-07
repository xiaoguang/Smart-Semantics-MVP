# 当前实验机制迁入生产：薄实施与验证计划

## 目标及固定边界

执行已批准八步骤计划，覆盖当前15项差异的处置，不把15项全部扩为新功能。不重跑395、不新增业务模型、不重新分析源码。开发测试/实现代理单独计数，不能混作业务阅读；原答和历史fast/normal配置不改。

第二层以第一层已保存的语义结果、已有整理/采用决定和出处引用为输入。允许读取完整的紧凑语义投影（本批当前公开catalog约5.28MB），禁止为正常整理重建395任务manifest、历次请求、全部原答或源码。必要出处按准确同源引用定向回取；原件留存不意味着全部常驻内存。

必须保留四条真实修复、三对采用、四量投影、七图角色整理、23增量/36见证、全部源/作者/状态、正确兄弟、有序路径与操作数、历史WITHHELD及稳定三次账本。不按名称/共表/同端点合并，不手写业务答案。v6为可订正输出基线。

## 八步骤与实际状态

下表工时是原批准计划的估计，不是当前剩余工时。当前剩余范围与顺序以本页[五步执行checklist](#剩余五步执行checklist)为准，不重开已经完成的单条纠正，不替代[子计划](evidence-ontology-current-record-correction-subplan.md)。剩余详细接口、版本、文件接点和结果保持推导由[收口设计](../modules/evidence-ontology/production-closeout-design.md)拥有。

| 步骤 | 输入/输出及实施边界 | 退出条件 | 有效工时估计 |
| --- | --- | --- | --- |
| 一 冻结/正例预核 | v23/v6、准确原答和已有决定→摘要、事实/审阅分项及允许差异 | 来源齐全不误报缺文；无审阅不造采用 | 0.5—1小时 |
| 二 状态/类型归属 | 复用已审映射，分开source/review/proof/operation | 用途可对应类型；不要求查询行集相等；不开放全局SAME | 2—3小时 |
| 三 操作效果/关系整理 | 已有action-result和明确操作/条件→有限效果及有据显示组 | 保存/查询/反审核/删除条件隔离；无已接受操作比较不强组 | 3—5小时 |
| 四 单位/币种边界 | 固定比较双方和已有单位/范围事实→限定可比或明确缺口 | 无正例不启正向分支；不改SUM、不造币种 | 1—2小时 |
| 五 补读/纠正交接 | current只读、未决槽和受限同源菜单→具名提案及受保护PATCH | 前像/正确兄弟/子字段/三次额度保持；scripted验证、不发真实阅读 | 3—5小时 |
| 六 阅读出口/Skill | 一份已核语义投影→只读JSON及HTML/Markdown业务逻辑一致 | 原CATALOG不改；正常新读取不恢复旧链 | 2—3小时 |
| 七 减噪/热点 | 实发请求分项和真实分配/读取计量→最小裁剪/复用 | 源文、用途、连接和来源守恒；无热点不重构加载 | 1—2小时；条件优化另2—4小时 |
| 八 正式贯通/交付 | 正式准备/发布/独立读取/HTML→守恒、计量和差异处置 | 四修复/三采用等无回退；执行完成不冒称全语义正确 | 2—3小时 |

当前：v24有限迁入、v25单条真实纠正及本页五步收口均已完成有据处置；**效果与新增显示归组为DEFER，不等于正向能力全部完成。** 正式采用基线为`analysis-run:8b0abaf356243d844550e49ccdf3ba60e370343777b43125d099b298da1fee26`，该目标3/3、共享334/495，均保持。本轮从正式源码和Maven产物独立读取并导出，已消除生产classpath的tmp/workspace覆盖。原v24交付的“新增业务0”只指该批；[真实CLI追加交付](../reviews/evidence-ontology-current-record-cli-live-20261102.md)另计1次，本轮收口新增0次。见[五步交付](../reviews/evidence-ontology-parent-closeout-delivery-20261102.md)，不重跑395，不把工程通过写成全语义通过。

| 步骤 | 本轮退出结果 |
| --- | --- |
| 一 | 基线、真实资料、准确已有决定与守恒分母冻结完成 |
| 二 | 已有限定对应保持；新增分项状态可读；全类型SAME缺审阅不启用 |
| 三 | action-result可被就绪评估选到；原操作条件/路径保持；缺已接受操作比较不强行组边，强写入/反向证明继续留存 |
| 四 | 四量及可比边界保持；缺跨单位/币种正例，不建自动换算分支 |
| 五 | 非执行诊断已接Reader；具名单条BUILD/PATCH→当前完整前像→受保护新请求及已有候选采用已完成真实CLI有限验证。任意诊断→policy自动化和其他来源形状未覆盖，不作为重做该条的理由 |
| 六 | BUSINESS_READING及原v2保持；显式v29专用v3已区分本次纠正和继承状态，安全失败查询及接受早检已有限验证 |
| 七 | 第一层有限机械投影已按v30接通真实出站、发布及独立读回；原始材料、前置、旧表示保持。全局存储优化及实测约3.54GB来源读取放大继续保留 |
| 八 | 正式构建、历史摘要、无tmp覆盖运行、独立导出及守恒已通过；本轮没有新业务发布。旧密集图鼠标命中限制、条件能力和广域语义义务继续开放 |

## 当前完成边界与子计划归属

第五/八步的[单条子计划](evidence-ontology-current-record-correction-subplan.md)已在具名范围完成历史认证、隔离scripted当前PATCH与已有候选采用、正式发布及新JVM重开；后续一条真实CLI还完成Luna回答及说明采用。历史零调用回执与追加真实回执分别保留。不能把旧“没有第三轮配方”“仍未接发布”的材料门快照继续写作当前状态，也不能把单条成功扩大成任意诊断可自动修复。

原Importer/Completion/Renderer整类SHA仍绑定旧证据，原模板也参与身份。不得直接改三类后修改旧摘要放行。第二层仍只用已存首版语义、当前值、已有决定和必要出处；不得为了收口恢复395历史树。有限效果与主单/明细显示组必须分别核准确已有决定；三对读写采用不能给其他边授权。跨单位/币种、全局SAME与完整算法不在本轮扩展。

最新真实交付的实际派生差异只为目标meaning三处镜像；下一轮基线必须包含这一新值。全部请求/原答/策略/失败接受/真实接受、来源和账本保持，不改旧冻结配置。旧class及注册表的原件保留只作证明，新运行不得继续依赖tmp或workspace编译类。

## 剩余五步执行checklist

**本轮有限执行已完成处置。** 五步分别归属原第七步、第三步、第七步、第六步、第八步，不是新计划。真实已核项用[x]；第二步保留的[ ]明确为条件DEFER，未实施、未通过对应正向能力。无新增业务调用、不重新395派发、不重新源码分析。实际回执与保留问题见正式交付。

### 先建立正式构建和运行产物（原第七／八步，4—8小时）

输入：当前生产源码、Maven/启动器、三份受摘要绑定class及旧注册表、最新真实采用结果。输出：可再生正式classpath、注册表与构建收据。

- [x] 只读核清最近75项classpath、tmp首解析类和三个绑定摘要；区分静态解析位置与真实加载。
- [x] **G0先行**：Java17、`-g:source,lines`且无`-parameters`从三份正式源码复编，三个outer SHA全部一致（5.538秒）；完整Maven630主源码编译也通过（38.395秒）。前者仍使用历史依赖仅作G0，未冒称正式runtime。回执在本批workspace；旧源码/模板/expectedSha不改。
- [x] 在`pom.xml`和`src/main/resources/org/sourceanalysis/app/artifact/policies/`固化四份原字节注册表。Maven只把三份准确历史注册表同字节恢复到本模块`target/ontology-codegen`；不写回workspace，不动态扫描旧frozen并写任意路径。
- [x] 实施最小编译参数接线；仅在G0支持时为三类使用有限第二编译execution。所有class来自当前正式源码，增量构建也能检出漂移。不得拷旧tmp class冒充编译。
- [x] 用Maven runtime scope生成生产依赖；在`bin/source-analysis`及运行说明拒绝tmp/workspace自有class覆盖，不引入第二个启动器或隐式客户构建。
- [x] **直接验证**：`CanonicalArtifactPolicyRegistryContractTest`及构建身份反例；完整资源生命周期后四份源/SHA和三份兼容输出一致，旧冻结路径fresh读成功。依赖不能混入JUnit等测试JAR。
- [x] 新JVM记录关键类实际code source，确认CLI/Runtime/Importer/Completion/Renderer/Provider均来自正式产物；历史class摘要与资源仍匹配。只验证main不等于全仓测试通过。
- [x] 同步`tools/repository-run/README.md`、`docs/modules/source-preparation/cli-and-skill.md`和Skill的运行前提；不改旧config。前后数据差集必须为空。

### 核效果正例与限定显示组（原第三步，7—11小时，条件项）

输入：当前action-result及已有原答/源/审阅，准确图边和比较决定。输出：有限有据评估，或明确DEFER；无决定时原图不变。

- [x] **G0分别核**：最新v25的30行效果、4组显示及3条操作互补决定已核。旧读写互补/限定财务组与meaning接受不授权新的持久化/反向证明或主单/明细同效果组；本次两个正向门均DEFER，原图保持。准确JSON位置、原件摘要和逐项边界见`g0-operation-decisions.json`；不称无源码、不撤旧采用。
- [x] 没有可认证决定的行登记“来源有／缺审阅／程序未支持”的准确原因；保持NOT_EVALUATED/NOT_APPLICABLE及所有图，不继续实现正向分支。
- [ ] **条件DEFER，未实施：** 有真实正例才薄接`OntologyBusinessReadiness`、`OntologyBusinessReadinessPresentation`、`OntologyBusinessReadingProjection`，必要时新增有限`OntologyBusinessEffectAssessment`；不重建语义证明器。
- [ ] **条件DEFER，未实施：** 若启用后继，按设计一次同步plan-v18/config-v31/producer-v26/recipe-v16/readiness-v2及新五文件v4的Publisher/Reader/Atomic/策略消费者；独立于第一层config-v30。先从正式v25认证签上下文，不能退回v23丢新meaning；旧v24/v25、report-v7和当前PATCH合同保持。
- [ ] **条件DEFER，未实施：** 只有具名组决定才实现graphRef+edgeKey+recordRef的图内投影。旧模板的全局recordAliases不能直接承接；保留v6布局/六类箭头，原行路径、两仓角色、计算输入、条件及非目标边不变。
- [ ] **条件DEFER，正向能力未验收：** 复用`OntologyBusinessViewImportTest`、`OntologyRelationSemanticCompletionTest`、`OntologyBusinessViewRendererTest`和CurrentCorrectionPublisher/ReaderTest的相关用例；后继须补合法采用正例及跨操作／角色／图泄漏反例。未证明正向时不得以全拒绝GREEN关项。
- [x] 逐值核四修复/三采用/四量/23与36/67图及全部原件；本轮没有业务差异，历史准入保持。

### 第一层模型证据投影减噪（原第七步，4—7小时）

输入：已保存真实L/C/R/B请求及原recipe/完整前置。输出：字段分账、新出站投影和保真回执；本轮不实际阅读。

- [x] 各kind和最大已知请求按实际字段计字节、记录消费者；缺R/B真实前置只报缺口，不造最大上下文。已未出站的诊断不得算收益。
- [x] 在`OntologyUseRequestAssembler`出口增加纯`OntologyModelEvidenceProjection`；原完整recipe先过现有阻断门，正文/用途/连接/前置不变。明确机械诊断白名单，未知保留；真实缺文/未知调用/归属冲突保留最短必要边界。
- [x] 新冻结config-v30显式绑定projection规则；旧config和输入v2/v3/v4形状、旧请求/原答/指纹保持。不能修改旧缓存键后声称精确复用。
- [x] 同步`OntologyRequestFactory`的实际出站、result binding/fingerprint/分项计量，`OntologyCheckpointReader`及`PersistedOntologyRunExecutor`重建路线、`OntologyFrozenSourceRouting`明确schema白名单；第一层v30/第二层v31混搭拒绝，不复制提示或改响应Schema。
- [x] **直接验证**复用既有材料/Planner夹具；实际运行Factory、纯投影、冻结/Reader定向反例及LOCAL、COMPUTATION、REFERENCE、mixed正式CLI选择器。scripted Provider捕获出站，逐值核正文、用途和前置；不将夹具编译写成整个旧测试类均已运行。
- [x] 分别报告原/新gap及完整请求净字节；仅主张表示收益，不声称模型语义改善、调用减少或GB下降。当前已有业务结果差集为空。

### 当前纠正CLI分项结果与失败前检（原第六步，2—3小时）

输入：v29准确计划、真实成功/失败收据、真实错误wire接受文件。输出：限定v3摘要、安全原因及正确失败退出。

- [x] 在`SourceAnalysisCliCommandResult`增加current-correction专用v3投影；不复用v2的“零任务”常量。区分本次execution/disposition/applied/changedFields与继承contract/semantic/admission，未知null。
- [x] 在`OntologyConfiguredRuntime`统一start/execute/显式plan inspect分派；普通inspect旧v1、v16/v28旧v2保持。只广告可读的公开键，不广告私有SOURCE_MAP。
- [x] 仅当前纠正分支复用`PrivateModelJobResultStore`存安全控制失败码；fresh inspect可读，不伪造模型started/outcome或额外次数；旧未记原因的失败如实标legacy。
- [x] execute已保存FAILED返回2；inspect成功读取FAILED返回0但说明失败。新mode/执行状态按详细设计真值表映射；安全码按实际生产点闭合。接受早检在同一owner抽纯parser，不伪造完整Candidate；完整verify仍核候选/来源/权限。
- [x] **直接验证**复用`OntologyCurrentCorrectionPlanRuntimeTest`、`OntologyCurrentPatchAcceptanceTest`、`OntologyCurrentCorrectionReaderTest`；新增`SourceAnalysisCliCommandResultTest`。覆盖真实wire反例、作者/前像错误、无接受、拒绝、Provider/Schema失败、fresh原因和隐私canary。
- [x] 同步阶段说明和`skills/source-analysis/references/ontology-analysis.md`；不新增命令、通用policy生成器或自动续跑。业务值和账本差集为空。

### 用正式产物完成零模型验收与交付（原第八步，2—3小时）

输入：最新v25真实采用基线、受限新改动、现有原答/源/决定。输出：正式产物、新进程读取、v6 HTML及守恒/计量；本轮条件门DEFER，原发布保持，未新发业务结果。

- [x] 先冻结允许差异地址与前像；仅旁层/具名图显示/CLI元数据可变。没有相应接受决定就不登记业务变化。
- [x] 仅运行本次修改直接测试，重型串行；Provider拒调守卫、账本不预占，已满三次目标不再发起。
- [x] 正常大数据最多四次：已有基线独立读（可准确沿用既有实测并注明）、条件后继正式准备、执行/发布、新JVM读取/导出；额外失败预检/诊断次数另报。若G0全DEFER，不造新决定/新纠正：小夹具验证发布，真实正式产物仅独立核现有v25并导出，明确未新发布。不按每条目标反复跑，绝不执行395批次。
- [x] 原件、raw/提示/Schema/策略/作者/来源、原冻结配置和3/3账本逐件摘要保持；继承原CONTRACT_INVALID/NOT_ADOPTED/WITHHELD。新头部引用与业务载荷差异分开。
- [x] 复用`OntologyCurrentCorrectionArtifactContractTest`和`src/test/js/ontology-business-view-v6-interaction.test.cjs`；正式HTML/Markdown/BUSINESS_READING同值，七图实际点击、属性/明细、字段/条件/动作/结果和非目标边分别检查。
- [x] 同JDK/2GB堆/准确操作串行报告wall/RSS及FileRead字节；正常未调用旧Importer或重跑分析器，两份325MB冻结配置仍流读认证。实测约3.54GB累计I/O与重复来源核验如实开放；不从FileRead事件推断对象分配或Java方法调用次数，不承诺未经测量的内存降幅。
- [x] 更新差异处置、Backlog、当前设计及保全索引；具名DEFER/未验收继续开放。不把执行完成写成全部业务正确，不自动关闭原25项广域义务。

## 后继子计划：按关系分别约束及原子修正的当前边界

用户确认的“关系分别约束，不强制全局唯一父”由[通用薄详细设计](../modules/evidence-ontology/scoped-relation-refinement.md)及[关系实施验证子计划](evidence-ontology-scoped-relations-implementation.md)拥有。对应本父计划的关系解释/归属、补读交接、读取出口和正式贯通职责，不替换本页已完成或DEFER状态，不表示重新启动原八步骤。

原关系子计划的零模型有限工程已发布v28并完成独立重开，旧contentParent、四修复、三采用、七事实和原件保持；准确范围见[正式交付](../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)，不能继续写作生产仅v27/尚未实施。后继两轮真实定向实验另计4次，原3+1+2+2完整，固定13个问题的实验修正不等于已经正式采用。

原子合同、真实模型审阅来源、两边界/补充解释及新五文件/出口，已按[详细设计第14节](../modules/evidence-ontology/scoped-relation-refinement.md#atomic-repair-production-migration)和[六步子计划](evidence-ontology-atomic-repair-production-migration.md)有限迁入producer-v29。正式v28与四原答前向重建、一次成功发布、独立重开和鼠标检查通过，新增模型0，未重跑395。准确范围见[交付](../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)。不替换本页已完成与DEFER；自动新派发、全局SAME/单位/算法和旧链重复读取仍未关闭。

正常新阅读的后继[第二层live薄实施计划](evidence-ontology-live-second-layer-implementation.md)已有限完成，详细合同由[设计第15节](../modules/evidence-ontology/scoped-relation-refinement.md#live-second-layer-production)拥有。实际10次Luna/low/fast、native采用、producer-v31发布、新JVM及鼠标回执见[交付](../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md)。第五/八步的有限新入口已贯通；未重开395、不撤销v29、不重置旧额度。真实补文未触发，对象/关系原始身份未全覆盖及其他类型语义仍有明确边界；原效果/图组、全局判同、完整算法和旧来源链性能等DEFER继续独立保留，不能把后继有限完成写成整个父计划全部正确。

## 验证安排与执行预算

原五步估计为19—32有效工时，现已按各分支完成有限处置；该数字不再代表剩余时间。效果/显示组G0缺决定，对应能力DEFER，不继续建设条件分支。构建与CLI对既有业务结果无差异，减噪只影响未来实际请求表示。后续效果和图边变化仍须有据，不依名称、共表或同端点合并；广域性能、语义与未审能力另留Backlog。

先直接RED→最小GREEN→所属文档同步，只跑当前相关检查，重型串行。无关testCompile错误按实际命令报告，不扩大修复另一模块，不用tmp底座掩盖main不可编译。已有全量输出和所有失败保持，最终同时报告“工程通过”“有限审阅通过”“缺证/缺审阅/未支持”，不相互替代。

设计校准后用户批准的五步已有限收口；正向条件能力仍按DEFER开放，不能说整个框架全部语义完成。实施回执见`progress/ontology-parent-closeout-implementation-20261102.md`及正式交付；先前设计记录保留，不能用历史零执行声明覆盖当前真实检查。

按关系分别约束的后继子计划T00—T08已有限完成，见[准确交付](../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)及[执行checklist](evidence-ontology-scoped-relations-implementation.md#t00t08执行checklist)。采用一条有原审阅的旧普通关联，补读分项/历史资格正式保存并独立重开；三对采用、四修复、七事实、旧目录和图逐值保持。新增模型启动0；未重跑395。新语义接受、全局同型、完整计量/生命周期/算法、旧SVG及读取性能义务不因此关闭。
