# 当前原答记录交接：有限修正

当前跨实验／生产的完整交接目标见[业务视图推导§三](business-view-derivation.md#三交接数据每个结论能找到原答状态与来源)及[实际差异矩阵](../../reviews/evidence-ontology-experiment-production-diff-20261028.md)。本文件下述历史真实BUILD、失败和有限修正均保留；新设计不把它们追改成已全通过。交接必须同时保原答地址、原review／来源核对／采用／准入状态、facet历史及实际current，不能只用无key菜单或H显示payload就判同。最新E的54组68副本需要这份外部上下文；新生产消费者尚待迁入。

## 为什么需要修正

正式395职责的真实两阶段已执行。fresh typed Reader已核验93个LOCAL与302个CATALOG处置；320份非空原答中的记录没有`key`或`id`字段，记录地址由`completeRecordDirectory`产生的`taskRef/category/path/responseFingerprint`确定。第二层旧`matchesRawInputRecord`却要求`payload.at(path).key`等于候选key。因此真实原答无法直接放入现有candidateMenu；若改用空候选菜单重新读源码，便丢失本应复用的前轮结论。这是地址交接缺口，不能归因为模型未理解业务。

另一个已定位的重复工作：`verifyScopedRefinementTasks`在每个选中来源块内调用`sourceMenu`，重新认证同一v4基线及来源文本。一个BUILD envelope只有一个menu receipt，选中的多个块必须属于同一签发任务；不能为了消重暗中允许跨任务拼接。

## 输入与程序动作

现有candidateMenu外形、模型输出Schema和旧原答保持。新候选使用已有`sourceFacets`携带准确的规范记录地址；程序从已独立核验的`OntologyRefinementInput.records`重查该任务的记录目录和完整payload，再与候选原值逐值核对。地址必须包含真实taskRef、原类别、JSON pointer和responseFingerprint。程序生成候选key，不能由模型填旧原答中不存在的业务编号。

只对明确的本体记录做有限类别对应，例如原`entities`到`objects`、原`relations`到`links`；技术调用、查询或整份算法不能为了适配菜单冒充基础量。属性及身份保留原对象归属，不凭名称、共表或相似文字合并。具体支持类别必须在代码和直接反例中穷举；未支持形状明确拒绝，不猜。

旧含key的原答和历史reviewed reading分支严格保持。候选地址只证明“这是已保存的这条原答”，不证明业务正确，不提升采用或准入，不开放SAME/ISOLATE。模型仍依据现有源码及真实候选判断其同异、关系和修正。

在同一次`verifyScopedRefinementTasks`内，按签发任务复用第一次完整认证所得的菜单；逐块继续检查receipt、完整签发元组、gaps、同源文件hash、范围和正文hash。缓存只活在这次prepare调用中，不跨CLI/进程，不接收外部收据当信任依据。公开artifact查询仍完整重开。

## 输出、验证和继续条件

输出仍为冻结plan-v4、现有私有v12配置及正式BUILD/PATCH原答，不重写原始payload或补造key。以真实无key形状的有限夹具覆盖：正确记录可复用，错任务/类别/路径/指纹/原值不能进入模型；旧key分支保持。以已有CountingModuleStore覆盖多块同任务只认证一次，签发任务混用、receipt漂移和物理来源漂移仍拒绝。

先直接反例RED，再由正常速度Terra作最小实现，直接GREEN及正常速度Sol有限审阅，随后才准备受影响补读。已有395两阶段不重跑，全部新业务启动沿用495共享预算和稳定目标三次规则。正式Reader、Publisher、来源准入条件保持；候选图不能冒称业务已审。

## 工作位置与边界

在`OntologyRefinementInput`内提供有限的`canonicalCandidateMenu`生成能力，输入已冻结范围内的taskRef子集，输出由真实目录生成的候选。它使用现有RecordRef和CanonicalJsonCodec，不接受外部收据或任意路径，调用者不能手填来源证明。Runtime复用此能力核对候选，不另写一个不同的地址解释器。

每项候选的唯一规范facet为`{sourceKind:"CURRENT_CANONICAL_RECORD_V1",taskRef,category,path,responseFingerprint}`，其中category是原始目录类别。`key`为`raw-record-v1-`加该facet规范JSON的SHA-256，`shortKey`为不同前缀的同一摘要；不改原答，也不把它当业务主键。只允许`entities→objects`、`relations→links`及`actions/rules/processes/dimensions/measures/metrics`原名对应，其余形状不提升为业务候选。

必须重核CANONICAL_PUBLICATION来源、完整payload摘要、目录成员及指向的对象原值。带新facet或新key前缀的候选必须走严格新分支，畸形新facet不得退回历史分支。旧含key及reviewed reading保持旧路径；该能力不处理判同异或正式采用。

Runtime另作调用内菜单复用。只增加直接覆盖此次缺口的测试。正常速度Sol的设计审阅已确认现有wire足够，并要求错任务、类别、路径、指纹、原值及历史回退绕过的负例。发现必须更改公共wire或扩大信任时回到所属设计，不通过放宽校验迎合现有回答。

## 直接测试及有限验证

以下测试只读有限 fixture，并通过窄反射 seam 调用当前私有校验器；不启动395职责、Maven、javac、模型或开发 runner。

- `OntologyRefinementInputTest#keylessCanonicalLocalEntityIsAcceptedByTheCurrentVerifierRed`：使用`canonical-base.json`中真实注册的`LOCAL / entities / /ontology/entities/0`记录，要求规范无key候选通过现有校验器。当前实现预期 RED，因为`matchesRawInputRecord`仍要求原始对象有`key`。
- `OntologyRefinementInputTest#canonicalCandidateMenuGeneratesDeterministicKeylessCandidateWithoutAliasingInput`：直接调用公开`canonicalCandidateMenu(List<String>)`，从真实`localResponseWithIdentityAndProperty`输入读取task、目录类别、路径、响应指纹和原值，核对唯一facet、类别映射、短键/键摘要及候选字段；修改返回候选后，输入和下一次生成结果保持不变，并拒绝越界task和重复task。
- `OntologyRefinementInputTest#keylessCanonicalCandidateAddressOrValueDriftIsRejected`：任务、原类别映射、路径、responseFingerprint和原值变更均拒绝。
- `OntologyRefinementInputTest#malformedCurrentCanonicalFacetCannotFallBackToLegacyKeyedRecord`：带`CURRENT_CANONICAL_RECORD_V1`标记的畸形候选不得退回历史key分支；当前实现预期 RED。
- `OntologyRefinementInputTest#legacyKeyedCandidateStillPassesTheCurrentVerifier`：保留既有含key历史候选的通过路径。
- `OntologyRefinementInputTest#ownedDetailsAndComputationRecordsCannotBecomeBusinessCandidates`：真实有限LOCAL细节记录和COMPUTATION query记录不能映射为`objects`、`measures`或`effects`。
- `OntologyRefinementInputTest#canonicalCandidateMenuOmitsUnsupportedOwnedDetailsAndComputationDirectoryEntries`：直接调用菜单生成，确认真实`localResponseWithIdentityAndProperty`的`identities`目录项及真实`computationResponse`的`queryResults`目录项均不产生业务候选。
- `OntologyUseConfiguredRuntimeTest#scopedVerifierReusesOneIssuedMenuForTwoBlocksAndRejectsSignedDrift`：实际冻结配置和已有`CountingModuleStore`覆盖同一签发任务的两个真实LOCATOR_SLICE块只做一次菜单/基线认证，并拒绝receipt、task和blockRef物理身份漂移。该 selector 属于现有配置运行时 fixture，执行成本由父任务承担；当前无缓存实现预期在一次认证次数断言处 RED。

`keylessCanonicalCandidateAddressOrValueDriftIsRejected`对任务、类别、路径和响应指纹变更同步重算facet对应的key/shortKey，再断言拒绝；原值变更保留不重算键的负例，以区分目录/值绑定和陈旧键摘要。上述七个记录交接测试已在`unit14-current-record-handoff-green-01`实际7/7通过；菜单复用及其漂移反例在`unit14-source-menu-reuse-green-01`实际1/1通过。每次验证保存显式编译前后摘要，无所选源码漂移。它们证明有限交接与缓存约束，不代表395项语义正确。

## 实现事实（2026-10-27）

`OntologyRefinementInput.canonicalCandidateMenu(taskRefs)`现已实现为模块内公开能力。它只处理请求范围内的`CANONICAL_PUBLICATION`记录：重算完整payload的规范SHA-256、核对保存的响应指纹和记录目录地址，并用`completeRecordDirectory`重新确认地址仍是当前响应中的对象。它生成唯一的`CURRENT_CANONICAL_RECORD_V1` facet及由该facet规范JSON派生的`raw-record-v1-`/`raw-candidate-v1-`键。类别映射严格限于`entities→objects`、`relations→links`和`actions`、`rules`、`processes`、`dimensions`、`measures`、`metrics`同名项；其余已保存记录不生成候选。输出保留原始对象值的副本，不向原payload写入键或采用结论。

`OntologyConfiguredRuntime.verifyRefinementTaskCandidates`现先识别上述marker或键前缀，并且每次校验调用最多生成一次相应菜单。该分支要求一条字段完全一致的facet、生成的短键和键、任务、目标类别及原始对象值均完全匹配；可选`role`仅接受非空文本，不作为来源证明。该分支不回退到历史、旧raw或reviewed匹配分支。未标记的既有分支没有改变。

`verifyScopedRefinementTasks`现有调用内、按`sourceTaskRef`的已认证菜单缓存。同一BUILD envelope中的每个已选块必须声明同一签发任务；首次签发仍做完整公开菜单认证，后续块复用该调用内菜单，并继续逐块核对receipt、签发项、Gap、物理文件、范围和slice hash。缓存不跨调用，也不接受外部receipt作为认证来源。

父任务已串行显式编译两生产类并完成上述8项直接检查；正常速度Sol有限代码审查没有发现Critical/Important/Minor。真实补读准备、实际Luna新回答、正式发布及非空业务图仍须另行验收。补读菜单的物理地址适配已由同源fresh CLI实际证明422项可签发、0缺口，见`frozen-source-menu-addresses.md`；这不能替代上述业务验收。

## 真实补读后的任务边界

正式非空BUILD已实际执行，输入311,421字节、Schema97,875字节、完整呈现412,321字节，Luna/low/default/fast=false返回结构合法原答，没有max_output_tokens；原答及v5发布保留。结构合法不能冒称业务成立：该答缺请购实体、关系存在未定义端点与明细自循环，且部分引文来源与数量操作数仍错误。

这次操作者把一个“当前入库/来源订单”的两用途菜单用于同时重建三类对象、两处交接和多种计算；请购虽有已存候选，但其页面不在该菜单。它不能作为宽任务方案成功的证据。后续沿既有合同将每次复核固定到一处真实交接，当前/来源由实际用途声明，不从原LOCAL中多个CURRENT标签推断。候选只选择实际记录地址并保留原值/面向；明细不作为新的主业务对象，连接字段与条件仍逐字核原文。来源菜单仍一次一签发任务，不为拼图混用收据；不同交接分别签发。

这不是保证模型必然正确；无法采用的记录仍隔离，正确独立结果和原答保留。新增调用沿同495账本，按稳定问题累计最多三次。跨BUILD的同型采用仍未开放，不凭名称消重或声称已经产出全局唯一业务目录。

## 新回答的单据明细形状限制

本轮直接核发送Schema与实际消费者，确认BUILD对象合同没有kind及明确的明细父引用字段，后置Overlay也不会补出这些分类。历史基线若已明确保存DOCUMENT/DETAIL_LINE及父引用，原投影仍能保持；新BUILD不能仅靠提示词产生Schema不允许的结构。普通对象properties可以保留属性，但不等同于已有`detailLines`结构与商品／仓库连线已贯通。

当前真实验收须分别报告：具体主体和字段关系是否正确、对象属性是否保存、是否实际形成单据所属明细。不得凭旧明细测试宣称第三项通过。本轮不按名称添加分类或父引用，不修改历史输出。后续合同薄迁移及新输出到投影正反例归backlog原22／23；跨BUILD同型采用仍不开放。私有原答机械核对脚本`briefs/review_saved_build.py`仅检查实际发送正文中的连续引文和显式地址，不推断业务含义、不写入采用结论。

## BUILD 新记录键与候选键的当前边界

两份聚焦真实BUILD各返回2个对象，4个`objects.key`均复用其各自菜单中的candidate key。实际question没有要求复制候选键；通用`build.zh.txt`／`output.zh.txt`仅说可以定义新本地key以及引用可指候选或本答key，未明确新记录键不得复用候选键。发送Schema中BUILD新对象`key`是任意字符串；Overlay的`responseLocalKeyNamespace`却对复用candidate key的**新记录**给`AMBIGUOUS_GENERATED_KEY`并隔离。这是提示／Schema与保存消费者的交叉合同缺口，不能归为模型单独违反已发送Schema，也不能删Overlay保护使旧候选被覆盖。准确两份保存件摘要、question／systemInstructions来源和代码点见本轮私有`briefs/unit14-build-local-key-contract-audit.md`。

通用后继须给**未来新启动版本**的BUILD提示与Schema同步加“新记录key与candidate集合不相交且同答唯一”的约束，并要求关系、归属、目标和公式引用随新键一致；菜单键仍可引用既有对象，`explicitDecisions`继续只指菜单。旧冻结Prompt／Schema／回答按原身份严格读取，直接正反例核复用、重复、错类别及未定义引用。第三次局部question可要求两主体的新键和引用同步，但不因此宣称通用合同已修、前两份回答已自动materialize或业务已审。

### 新定义的机械自引用归属检查

本轮正式新图的四个对象各把owners写为自身的新local key。Schema允许本答local引用，Overlay却在添加对象之前要求owner已在有效目录，造成4对象、3联系及其它依赖共19记录全部隔离。空图的直接原因是这一程序先后缺口，并非7处引文瑕疵或业务泛化。原失败run/HTML保持。

薄修限定：只在对象记录的owners检查中，允许它引用本条已经形状/唯一性/类别核验并完成命名空间重写的自身对象key；这只是机械引用闭合，不确认业务自有关系。未知owner、错类别、同答冲突和候选键复用继续拒绝；非对象不能靠自owner逃过对象归属，targets、关系端点和操作数门不放宽。无新的Schema、提示或业务规则。先直接反例，再最小修改；新运行通过现有exactReuse重用完整原请求和原答，保留原run/原件/三次账本，Provider启动为0。新旧Reader、源码引用及未采纳状态分别核验。

### 保存内容到HTML的无损业务展示

真实末轮原答及正式目录均保存了指标的`formula.expression`，但Renderer递归白名单没有expression，导致页面只剩操作数；关系字段的`key=linkNumber/linkId`仍在嵌入数据，详情却将全部key隐藏。这是已证实的展示损失，不是模型没写公式或字段。

最薄修正限定在现有Renderer：保留已有公式表达式并用textContent展示；仅在fields／connectionFields／fieldConnections条目内显示其已保存的字段标识，不把所有记录key公开成业务字段，也不从key推导外键、基数或连接方向。已保存from→to的默认标题用“关系记录方向”，只有明确referenceDirection才显示字段引用方向说明。原support、raw、私有来源路径仍不直接嵌入公开HTML，来源状态和正式准入不变；不生成新业务事实，不改Schema、原答、采用或Reader。

验收先用不同业务名称的合成目录验证表达式、字段标识与隐私canary，再用同一已正式出版目录通过真实CLI独立重开导出；对象、关系、属性、条件、操作数、顺序、状态及来源摘要保持，差异仅为上述已声明展示内容。零新增业务调用，不重执行395项，也不重新执行同两份BUILD。原缺失公式HTML保持作为失败实物。

当前有限验证已完成：两个行为反例后7项直接检查及正常Sol有限独审通过；同一c04目录真实CLI重导为66,376B，920.571秒／峰值RSS9,197,621,248B／0新增启动。嵌入数据仅补回已有formula.expression，其余逐值保持；实际7分类、减法公式、四连接字段及对象属性可见。并行边命中余项、单据明细形状、同型归并、业务语义与7GB目标未由此关闭，原答／目录／来源的正确性不能由页面显示推定。
