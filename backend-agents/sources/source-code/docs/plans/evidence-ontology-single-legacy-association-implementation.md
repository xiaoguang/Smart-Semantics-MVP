# 一条真实旧关联：正式采用与独立重开子计划

> **执行结果：**T00—T04有限正式贯通已通过；原设计菜单保留，实际证据见文末及[累计交付](../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)。新增开发、审阅、业务模型启动0。该里程碑未替代完整T00—T08或父计划。

**目标：**让一条已有准确审阅的普通关联从原答进入正式结果，并经新JVM恢复到JSON、Markdown和既定v6 HTML。

**架构：**复用现有Reader、ReviewedComposition、CLI、Publisher和canonical store，以有限新版本承接旧ASSOCIATED_WITH。首轮不接新模型请求，不重建第一层或全部历史。

**技术：**Java17、现有Jackson/CanonicalJsonCodec、Maven/JUnit5、现有JS交互检查与浏览器。

**设计：**[通用详细设计9.1](../modules/evidence-ontology/scoped-relation-refinement.md#91-首轮收窄只正式采用一条真实旧普通关联)。**上级：**[完整关系子计划](evidence-ontology-scoped-relations-implementation.md)，再归属[原父计划](evidence-ontology-current-thin-production-implementation.md)。本文件不覆盖二者、不把首轮完成写成整体完成。

**实验合入后的边界：**全部适用机制由[详细设计第11节E01—E20](../modules/evidence-ontology/scoped-relation-refinement.md#11实验结论完整合入及实施归属)及上级完整计划拥有；本页是先行里程碑，不是以收窄名义删除后续迁入。新增四项具体验收为原值摘要编码、声明/实际来源一致、执行失败退出码、新入口鼠标与旧SVG分别计量。已迁的七事实等直接守恒，不重建。

## 固定约束与退出边界

- 复用现有原答/证据/接受决定；不重跑395或背景2314，不重新分析源码，新增真实模型启动0，不创建新接受决定或业务后像。
- 保住四修复、三对采用、七组成事实、全部原答/出处、条件/公式/有序路径、WITHHELD及3+1账本；不按名称、同表、相同端点或固定ID合并。
- 不改历史绑定的三个outer类、旧模板或旧版本字节；不把ASSOCIATED_WITH改名为PART_OF通过旧合同。
- 六个既有生产owner及必要版本policy是拟定最小落点，不是已经改动的文件数。若实际需要第七个Java文件，先列准确缺口及原因，不能静默扩大范围。
- 只支持已存boundary-v1的准确选中叶；新supplemental原件保存但不作为本轮新采用输入。新提示/Schema、完整关系卡、全局判同、新组成和一般约束执行延期。
- 首轮不新增SVG几何或把库存边统一接仓库；正式关联通过对象详情双向入口可查，原67图节点/边保持。不能把“详情可查”称为“新图边已绘制”。

## 真实目标与可继承审阅

选取已有“序列号库存记录—仓库”的普通关联，仅作为真实回归夹具，业务名称及下列ID不得成为生产判断规则。

| 输入 | 已只读核到的内容 | 正式首门仍须证明 |
| --- | --- | --- |
| 原答 | task=`boundary-stock-attempt-3`，SHA=`e3a3f202849483bdbb26de8ee606b75f5098c15fd3519dcc35a04e2b47506135`；`/byObject/o34/objectLinks/1`为ASSOCIATED_WITH，otherObjectRef=o324，旧relationRefs为空 | 实际raw、实际request、response对应，任务局部名称空间与当前具体对象能准确绑定 |
| 原接受 | `object-boundary-source-review-v1`接受`/byObject/o34`及同一response SHA；reviewer=`ROOT_SOURCE_REVIEW_NOT_MODEL_SELF_ACCEPTANCE`；review文件SHA=`9158104206b1e8baf12a2525a5a17a28eae189bc3e088a640028c481c0208a20` | 作者匹配已有核验规则、整对象接受合法覆盖此未变叶；后继隔离和锁定兄弟不被遗漏。作者字符串不是外部签名或Luna自审 |
| 原来源 | evidenceRefs为D5/S19/S28/S30；入库写仓库与按仓库查询的旧说明已存在 | 正式Reader核同sourceBasis、每项原材料及连续范围。区分上下文和源码；不能让实验派生audit替代原收据 |
| 原展示建议 | `/byObject/o34/display/1`为RELATED_PANEL，入口指向o324 | 同一身份双向访问，不产生组成、第二份实体或未审新图边 |

私有路径从显式配置读取原保留模块的W/V目录，不扫描相邻目录找同名答案；本仓库`.workspace/inventory-membership-supplemental-one-read-20261103/old-association-audit.json`仅是复核线索，不是正式信任根。当前正式基线与保护摘要沿用完整子计划任务一，实施前fresh认证。

**可以继承：**原同一叶的ASSOCIATED_WITH类别、准确两端、原局部范围及其有效接受；原解释/引用原样留存，不扩大语义。四修复/三采用/七事实是既有正式结果，直接保护。

**不能自动继承：**新答的商品组成、排他性、当前物理位置、字段/条件/动作/效果；新response不能继承旧review。后继隔离优先于旧整对象接受。

实验中的四个人工问题选择仍不是通用发现能力：位置关联被说成当前实际位置、仓库删除检查串入序列号关联、当前库存清理串为序列号动作、未知效果写为确认结果。原人工决定必须带实际作者/位置/原答身份才能被消费，不能把实验固定路径或原因码写成业务规则。首轮不消费这些新主张，因此不必等其通用自动发现机制完成；这不表示它们已经解决。

## Review Focus

1. 旧对象accepted不接受新response；后继叶隔离能限制原大位置。任务一/二。
2. 关联旧relationRefs为空仍可签发来源派生地址，但不能伪造旧编号或按名称匹配。任务二。
3. 多个普通关联/入口不覆盖原组成约束，不把关联当作新父关系。任务二。
4. 旧v27已有reviewedComposition，不能为接新分支删层；正式reading不能遗漏新关联。任务二/三。
5. HTML详情可查但正式产物无记录、或写进程缓存掩盖新JVM来源失败，都不算贯通。任务三/四。

## 四步实施与工时

| 步骤 | 输入→输出 | 继续条件 | 有效工时 |
| --- | --- | --- | ---: |
| 一 认证一个可采用目标 | 当前正式结果、原request/raw/response、review/后继隔离和必要源码→来源/前像/权限及允许差异回执 | 真实正例闭合；否则精确报告缺口，停该分支，不补造决定 | 0.5—1小时 |
| 二 薄接采用与正式存储 | 已认证单叶→稳定关联地址、分项资格、新五文件和读取分派 | 合法旧关联能采用；摘要/来源和失败退出反例通过，非目标逐值保持 | 4—7小时 |
| 三 同结构详情出口 | 正式新层→JSON/Markdown/原模板关联入口 | 两端点击指向同一itemRef，未审细节不冒充已采用，旧图不变 | 0.5—1小时 |
| 四 正式验证与交付 | 同一配置→CLI发布、新JVM查询/导出、点击及守恒/计量 | 三出口、来源和保护均通过，真实模型启动0 | 1—2小时 |

合计**6—11有效工时**，来源门通过后按实际差异更新；不是已完成工时或性能承诺。原5—9小时未明确覆盖四项实验保护，本次为其增加1—2小时，不是新增业务阅读。减少的是新请求合同、两库存新组成、完整新关系卡及对应测试范围，正式来源和发布保护不减少。上级完整计划包含本页工时，不叠加计算；其余能力继续待实施，不重复计已完成成果。

### 一：先认证，不先堆执行代码

仅更新实施进度及私有回执，不修改业务原件。输出`target-provenance.json`、`allowed-diff.json`、`missing-prerequisites.json`，不得含伪造签名/接受或新业务答案。

- [ ] 重查git、版本预留、现有完整保护基线；确认正式产物来自本仓库构建，不使用tmp/workspace生产类覆盖。
- [ ] 通过原Reader规则核原答、review、完整后继历史、当前两端前像和同源材料；缺raw/作者/准确映射即报告，不以实验audit替代。
- [ ] 核原manifest/sourceMap声明与真正读入的文件/摘要及request指纹。旧声明不一致时只接受既有规则可认证的准确消费见证，同时保留原声明；缺此见证报告SOURCE_MAPPING_GAP，不扫描路径找同名答案、不改旧元数据。
- [ ] 明确可采用断言仅旧kind/两端/原scope；保存原reason及引用，但不解析为全局不组成或当前物理位置承诺。
- [ ] 冻结允许差异：仅新单条关联及来源/采用回执、版本元数据、统一读取索引与双向详情入口。所有旧业务值零差异。

### 二：六个既有文件中的前五个，接通真实采用和存储

| 修改文件（相对src/main/java/org/sourceanalysis/app/） | 拟定最小修改 |
| --- | --- |
| `analysis/knowledge/OntologyReviewedComposition.java` | 沿完整设计的openScopedRelations/VerifiedScopedRelations/documentsScopedRelations增加旧准确关联叶认证、有限投影和五文件构造；保留旧v1及七事实 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 沿现有SeparatedBusinessPlan解析/冻结/执行和artifact Reader工厂接ADOPT_SAVED_READINGS、空tasks及精确单叶选择；不准备模型请求 |
| `analysis/knowledge/OntologyCatalogPublisher.java` | publishScopedRelations类型化发布，复用既有store及五文件 |
| `runtime/OntologyArtifactReader.java` | 新producer独立认证、有限重算及统一reading索引；旧v27分派不变 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 新producer/schema/inventory门及实际policy注册，旧门不放松 |

资源仅新增实际需要的`output-policy-v27.json`及正式注册。沿完整设计预留plan-v20/config-v33/producer-v28和scoped-relation合同族，实施首门重查占用；不覆盖旧版本。**暂不修改**`OntologyRefinementMaterial`、提示/输出Schema、原Renderer/Import/SemanticCompletion、旧模板。

内部接口沿详细设计第9节，不另建运行器。首轮`openScopedRelations(...)`只接受已存boundary-v1输入；未实施的新回答形状明确拒绝，不以“忽略字段”假装兼容。相同原答SHA＋准确叶位置生成稳定itemRef；不同源主张不按同端点消重。原reason/evidence保持，外部状态与接受摘要分别存；新层无未审补充字段。

- [ ] **RED→最小实现→GREEN：**在现有`OntologyReviewedCompositionTest`覆盖旧ASSOCIATED_WITH可采用、review错SHA/作者/前像拒绝、整对象接受受后继隔离限制、未知引用拒绝及正确兄弟保留。
- [ ] **RED→GREEN：**`canonicalValueDigestIsNotBareStringDigest`用真实旧隔离和含引号/换行的合成值，按旧版本规范JSON值算法验证；原raw字节摘要单独核，不改旧SHA，不尝试多算法放行。
- [ ] **RED→GREEN：**`declaredAndConsumedSourceMapsMustHaveAuthenticatedBinding`覆盖声明错前缀、存在未认证同名文件、准确已有消费见证、错任务命名空间及错SHA；没有可靠见证只拒绝受影响输入，不替换原证据。
- [ ] **RED→GREEN：**新`OntologyScopedRelationAdoptionTest`覆盖下表非客户反例和地址稳定性；有限保护函数不扩成通用语义解释器。
- [ ] **RED→GREEN：**扩展既有`OntologyReviewedCompositionPlanRuntimeTest`、`OntologyReviewedCompositionArtifactContractTest`，核新分派、合法五文件安装、缺文件/错版本/来源漂移拒绝，当前v27含旧层仍保留。
- [ ] **RED→GREEN：**`scopedExecuteFailureReturnsNonzeroWithoutCheckpoint`和`inspectFailedScopedRunReportsFailureWithoutReexecuting`核新分支执行FAILED返回2/无成功publication，读取失败记录可返回0但清楚暴露失败状态/原因；不得扩大到所有旧CLI分支重构。
- [ ] 旧计数/语义/准入及raw/source引用保持；同次认证复用，后续新进程fresh；不为此小增量恢复旧历史整树或新增全局缓存。

### 三：第六个文件，只加正式关联详情

修改`analysis/knowledge/OntologyReviewedCompositionPresentation.java`，沿完整设计`scopedReading/scopedMarkdown/scopedHtml`共用正式scopedRelations；不改原图几何。

- [ ] **RED→GREEN：**新`OntologyScopedRelationPresentationTest`核一条关联可从两端打开同一itemRef；JSON/Markdown/HTML资格和出处一致，原组成详情、属性、明细和关系均保留。
- [ ] 复用`src/test/js/ontology-business-view-v6-interaction.test.cjs`的直接入口检查；无新已审字段就显示原有说明/边界，不靠Renderer补业务答案。
- [ ] 新双向关联入口均以鼠标实际点击并核itemRef；旧SVG已知误命中分别记录鼠标/键盘实际结果。不得把旧问题当新采用失败，也不得用键盘通过宣称全图鼠标已修。

### 四：正式有限贯通，不以回放HTML代替

- [ ] 用现有`bin/source-analysis`的真实语法准备/执行本有限模式，新增Provider启动守卫为0；不发395任务，不重置账本。
- [ ] 正常真实数据Java进程预算3个：start冻结、execute发布、结束写进程后artifact查询并导出。若实际CLI一次不能合并多种查询/导出，先列额外用途和次数，不能暗中反复重开；失败诊断另计。
- [ ] `OntologyScopedRelationRuntimeIntegrationTest`用小型同源夹具验证CLI→正式保存→新JVM独立reading/HTML；真实目标另走同一正式路径。旧测试同JVM关store不能代替此证明。
- [ ] 实际点击两端对象、原明细、该关联双向入口及四修复的准确详情。新入口鼠标必须通过；旧SVG限制按上述分账，不隐去失败。67图节点/边逐值保持，三对采用/七事实、raw/source/条件/公式/顺序/状态和3+1账本守恒。
- [ ] 记录各进程耗时、峰值RSS、实际读取量和旧链恢复次数；不预承诺GB降幅。正常路径出现全量旧链恢复则定位对应调用，不靠跳核验放行。
- [ ] 交付正式publication、fresh-JVM回执、实际HTML、允许差异和剩余项；来源通过/采用通过/整体WITHHELD分开报告。回填上级计划的准确子项，不关闭整项或父计划。

实施时仅串行运行直接选择器，不运行全仓套件；当前未运行以下命令：

```bash
mvn -Dtest=OntologyReviewedCompositionTest,OntologyScopedRelationAdoptionTest,OntologyReviewedCompositionPlanRuntimeTest,OntologyReviewedCompositionArtifactContractTest,OntologyScopedRelationPresentationTest,OntologyScopedRelationRuntimeIntegrationTest -DskipITs=true test
```

## 非本系统的合成反例：不靠名称通过

以下是明确声明预期约束的测试夹具，不是新的业务识别答案。全部走相同有限采用/读取/展示函数，框架不得分支识别业务名称。

| 夹具与输入 | 必须验证的结果 |
| --- | --- |
| 员工同时参与两个项目，两条不同已接受ASSOCIATED_WITH | 两条都采用，同一员工身份不变；不强选父、不折叠成一个项目 |
| 设备关联所属机构及维护组织，并从机构/维护两个入口查看 | 同一deviceRef，两个角色/入口分别保存，不自动组成或复制设备 |
| 已有“组成部分在同一时刻至多属于一个整体”的准确排他声明，再增加普通关联/查看入口 | 原声明、依据和范围逐值保持；普通关联不变成另一条组成。尝试把新PART_OF塞入本轮仅普通关联输入必须拒绝；不宣称已执行实例时间冲突推理 |
| 同一记录分别有查询筛选和保存校验，并存在两个角色不同的关联 | 原操作归属保持；本轮不补新条件，不能把查询条件复制到保存或按端点合并两角色 |
| 一条叶被后继隔离，另一条已有合法接受 | 被隔离叶不采用，合法兄弟仍可发布；不以整对象接受覆盖隔离 |
| 原关联存在两个查看入口，或同一原答被重复读取 | 同一itemRef只有一条采用记录，入口不重复生成事实；没有准确来源身份的其他主张不因此合并 |

每组再做一次对象ID/名称改写及输入顺序置换，对照准确ID映射后的结果。普通列表可重排比较，原条件/路径/操作数数组必须保序。所有非目标结果逐值不变；合成测试通过只能证明程序保护和表示通用，不能宣称新模型已跨业务理解正确。

## 先行里程碑之外的完整迁入

通用新阅读提示/Schema、分项关系卡和条件/组成依据、已发生具名追加的历史认证及新回答/审阅消费，均纳入上级完整计划任务一—五，不能以本页贯通关闭。已有输入确实缺语义接受的项保候选，并交现有受限补读机制；本轮零真实调用不变，不能手写答案。四处人工问题选择的自动发现、新SAME、一般排他/时间执行及新SVG布局不是实验已证明成熟的能力；设计保留其真实边界，不在本轮自研。原件与候选不删除。**本文件为待审实施计划，本轮没有修改生产、运行测试或正式发布。**

## 当前执行结果

T00—T04已通过。正式run为`analysis-run:4b183650a343776729db86186262de75f147138f8263009a4fb465eaa05b4517`，producer v28；原图/目录逐值保持，新增关联由原Luna回答及原署名审阅导出。新JVM重算、两端实际鼠标同地址通过；旧SVG命中未重写、不称全图通过。准备37.833秒、执行36.810秒、独立导出38.387秒，最高RSS1,467,768,832字节；新增模型启动0。后续完整计划仍继续。
