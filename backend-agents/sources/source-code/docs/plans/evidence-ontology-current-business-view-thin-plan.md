# 两层分离：语义交接、按需补读与v6验收计划

> **For agentic workers:** 本轮实际执行已收口，见[正式回执](../reviews/evidence-ontology-separated-handoff-delivery-20261031.md)。九个生产接点已实施，v11签发、v12派生、独立重开及HTML完成；v6公开投影38项对照通过。两次失败迁移保留，实际共九条正式CLI。正常execute10.709秒／RSS1.551GB；含全档案artifact34.395秒／2.470GB，后者超过2GiB目标。库存三项父归属提案未采用，新旧全部语义统一及全部业务正确未证明。旧重链草案不恢复，不扩大实现。

**Goal:** 一次性认证并封存现有首版语义、四条真实修复和可用整理决定；正常第二层只消费独立交接与必要出处，不再恢复上游历史，正式生成对齐指定v6的业务本体图。

**Architecture:** 同一ontology模块内新增语义交接/业务视图两种profile；复用现有CLI、执行器、Provider守卫、canonical store、冻结源Reader、有限派生和v6模板。原档案留存，正常依赖核验、全档案守恒、显式深审计分开。

**Tech Stack:** 当前Java17/Jackson/JDK摘要流、原refinement执行链和原五文件发布；不新建数据库、通用解析器、缓存或运行框架。

**Spec:** [生产详细设计第十一节](../modules/evidence-ontology/business-view-derivation.md#十一两层分离独立语义交接与按需证据实施合同与验收边界)；[实际大数据诊断](../modules/evidence-ontology/business-view-derivation.md#十二旧重链的只读诊断依据非当前执行路线)。[原草案](../history/evidence-ontology-heavy-chain-business-view-proposal-20261031.md)仅保历史，不是执行依据。

## 固定约束

- 原G0为零业务调用；用户随后仅授权1次四目标对应审阅，已完成并保存真实原答，共享预算333/495。正式签发/正常派生任务列表仍为空，使用拒绝Provider；不重跑395项、JDT、前端/SQL分析或客户程序。
- 395来自既有程序生成范围和scope收据，不是框架常数，不扩背景2314。所有实际成员均有处置；无答不得伪造NO_LINK。
- 当前最终v10、原v8/scoped首层、原答/失败/未采用、作者/来源/WITHHELD和旧配置保持。四PATCH取自真实原答/有效记录，绝不手填后像。
- 原332次历史启动及各稳定目标三次累计保持；新对应审阅使共享账本为333/495，不重新开启四个旧纠正目标；换profile、run、显示别名不重置。0新增启动不是把Budget.maxStarts改成0。
- 正常二层禁止旧链恢复、旧manifest构造、旧大payload解码、旧FrozenConfiguration.document嵌入，以及把原raw/源码/base64藏进紧凑文件。
- 不按名称/共表合并、不开放新SAME/宽ISOLATE、不造审批或指标。需要新语义判断的菜单保留关闭，不自动发Luna。
- 不改变公共Agent五方法、八步骤、SourceAnalysisCli主入口、模型提示/响应Schema或v6展现模板。重型验证串行，小测试只跑直接覆盖本改动的selector。

## 验收基线与范围

[指定v6目录与归属核对版](../../.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html)，6,956,205B，SHA-256 `44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b`。

对照完整展开页面和外层目录/归属修正，参考版已正确的主对象、属性/明细、关系字段/方向/条件/约束/动作/结果、规则、量/指标口径及维度不能丢。旧夹具27主业务、19内容、6场景、23原句/36见证、54组68属性副本折叠、605属性/146维度只作为旧输入断言，不写通用规则。新回答不同须逐项提供逻辑一致或有据改进证明，不能只比数量或搬旧DATA。

工程分层通过、v6逻辑对齐、全部业务正确/正式准入分别判定。旧图不是绝对真值；缺决定或旧问题未解决时仍不可把其状态升级。

## 最小生产位置及交接

Java路径相对`src/main/java/org/sourceanalysis/app/`。九处必需、两处条件；测试和实际policy/config产物另计。

| 文件 | 输入→处理→输出 |
| --- | --- |
| analysis/knowledge/OntologyBusinessViewImport.java | 已核原记录/实际修复/决定/出处→封闭语义抽取、原记录映射与正常读取→VerifiedSemanticHandoff及有限VerifiedBusinessView；内部载体不接受外来已核标记 |
| adapter/cli/OntologyConfiguredRuntime.java | plan-v10/config-v19→按签发/正常profile提前分派，冻结轻量引用，路由受控store→真实请求/context/输出；不先prepare旧Input或全源TextSet |
| runtime/OntologyRefinementExecutionContext.java | 迁移引用或已核交接→准确封闭tag与必要绑定→执行器；正常载体无旧Input/祖先树 |
| runtime/PersistedOntologyRunExecutor.java | context→一次旧链签发或零模型有限派生→正式publication；分派在旧scoped校验前 |
| analysis/knowledge/OntologyCatalogPublisher.java | 交接或派生结果→producer-v11/v12各自五文件→准确publication/来源/处置；不重开旧基线 |
| runtime/OntologyArtifactReader.java | 新publication→独立读交接和当前依赖、重算第二层→artifact/HTML；旧版本照旧 |
| artifact/CanonicalModuleArtifactStore.java | 有限路径无关verifyPublicationBytes(reference, selectedPayloadRefs)能力；默认拒绝，无隐式reopen fallback |
| artifact/FileSystemCanonicalModuleArtifactStore.java | 准确ref/选定载荷→委托Atomic摘要检查→小回执，不返回旧大payload |
| artifact/AtomicCanonicalPublicationEngine.java | registry/receipt/descriptor/store及选定文件→流式hash并登记实际检查集合；同时接新两套完整schema/inventory |

条件：`OntologyRetainedViewProjection`只接确需的typed引用；`OntologyBusinessViewDerivation`只加有原key/当前ID/前像证明的新证据路径。旧eligible不放宽。超出上述生产范围先报告具体阻断，不边调试边改二三十类。Renderer/FreshCandidateView明细入口复用，不改Codec/ImmutableBytes或全局manifest算法。

接口责任：Import签发/读取的opaque载体只由实际Reader和正式交接生成；Runtime/Context/Publisher共享本命令实例。跨进程只传真实publication引用，不传内存认证对象。摘要专用回执只证明实际检查字节/receipt，不代表完整语义重演；空载荷集合不等于整模块已核。

## 任务一：原件冻结、语义差集与G0（0.5—1有效小时）

**输入：** 最终v10及原v8/scoped引用、既有原答/决定/来源收据、395scope和账本、v6。只做小文件/索引/回执预检，不启动大Java。

**输出：** 原件hash/地址清单、完整语义字段去向表、当前记录与决定映射、四PATCH保护清单、准确缺口和工作量。

- [ ] 冻结当前生产/测试/资源摘要及准确artifact引用；区分原首层、已有第二层补答、当前有效修复，不混为同一作者/阶段。
- [ ] 用采购、财务、调拨各一份真实原答及记录，核十类语义与计算事实需保哪些字段；全体按声明schema清点，不把展示数据或最终HTML当输入。
- [ ] 正式改九个接点前，按已有原答逐份做只读语义字段/字节去向统计，保一份任务数据的有界内存；初估10—40MB须由实际记录支持。此处诊断不是交接producer，不能以手工样本通过代替生产Import的同一抽取路径。发现语义仍很大或决定不足先报告，避免全面接线后再改方向。
- [ ] 每个字段分类为语义保留、引用保留、运输/技术包装留档；不明形状/无法独立定位来源写明，不静默删除。
- [ ] 对每条需用的旧决定核target/前像/作者/条件/状态/见证与当前记录是否相容。相同源码或BUILD targetRef不能代替同型证明。
- [ ] 对v6各主概念/内容/场景/事实建立当前对应或缺项；四PATCH完整payload及原收据锁定。
- [ ] 明确常规依赖清单、全档案守恒清单、源基线Reader是否支持、需digest-only能力的具体模块及载荷。文件路径只能来自已注册/认证来源。

**G0继续门：** 如果有关键语义决定、来源锚或独立信任根缺失，先列出本轮零模型无法完成的内容。不投入全部接线后才宣布不能对齐；可独立实现工程交接，但不得宣称业务全景验收通过。条件文件和新增工作据此更新，不用猜答案填缺口。

## 任务二：正式语义交接与摘要读取（3—5有效小时）

**输入：** G0通过部分、真实旧链与原记录/决定；输出是一次可认证的handoff五文件，旧数据不改。

**测试接点：** 现有CanonicalModuleArtifactStoreTest及Atomic/Reader相关selectors；新增小型`src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologySemanticHandoffTest.java`，不建另一套框架。

- [ ] 写RED：语义保持但原包不进入交接；同一载荷不能在candidate/unadopted/处置中复制；源码全文/大manifest/base64旧图不得出现。
- [ ] 在store接口、FS适配和Atomic实现有限摘要读取，默认明确不支持；实际计数证明旧载荷parse/replay为0；选择为空只核receipt、选择缺项/越界/错schema/root/registry/符号链接/改字节均拒绝。
- [ ] 旧full reopen入口保持原行为，不用新摘要回执替换旧VerifiedCanonicalPayload或来源认证对象。
- [ ] 一次性签发路径复用旧source-aware Reader，精确核当前v10四PATCH、原答/状态和source/scope；认证后的全语义逐记录抽取一次，留准确原地址、fingerprint、作者/状态和有序依赖。
- [ ] 发布producer-v11五文件和真实policy注册，输出绑定规则版本/原件清单/四修复/全部记录hash/范围。交接不得接受自报verified:true、旧HTML DATA或伪造后像。
- [ ] 用中性小夹具逐字段/顺序比对原模型记录→交接；覆盖身份/属性/关系/动作/规则/过程/维度/量/指标及计算事实；未知形状和缺来源明确处置。
- [ ] 保失败、无回答、已隔离、未采用及多来源同key记录；有据NO_LINK与缺结论区分，准入不升。

**G1：** 新进程能从受信run输出定位并核交接，不能靠外部JSON自认真实；迁移结束后旧大对象不留在正常context。

## 任务三：正常二层不恢复旧链（3—4有效小时）

**输入：** 已正式发布交接、已有有限决定、受控出处与预算引用；输出为正常start/execute/Reader的独立路径。

**测试接点：** OntologyArtifactReaderDuplicateReopenTest、OntologyRefinedProjectionReaderTest、OntologyBusinessViewNonzeroV2RuntimeE2ETest及必要Runtime具名selectors。

- [ ] 写RED：提供合法交接时，把所有旧Reader/manifest恢复/旧大payload解析路径设置为一调用即失败；start、execute、artifact仍应各自成功。
- [ ] Runtime新增两profile封闭分派。迁移start只冻结轻量请求；迁移execute仅一次完整恢复并签发。正常stage在旧source TextSet/旧Frozen文档/Input准备前进入新路径，不伪造旧Input。
- [ ] 新context只持交接/决定/当前工作副本，零任务/拒绝Provider，原总账与稳定三次额度保持；不新建自动重试或续跑器。
- [ ] 正常Reader核交接与当前依赖闭包，缺原件/错scope/basis/store/hash/前像拒绝；未读历史内容不假称本次已扫描。实际使用的raw/源码/决定在提交前仍核字节，漂移不绕过；按交接taskRef/原答hash回取原字节的结果须与原件一致，不只证明清单存在。
- [ ] 定向补文固定记录/字段/证据类型。本批PREPARED_V1用PreparedSourceArchive.open(sourceVersionId, exactSourceEntry)，条目来自已核菜单且在有效scope/exclusions内；只打开所选文件及必要依赖，核单元/完整物理文件hash。禁止PreparedVerifiedSourceTextReader.reopen或SourcePreparationReader全档案重开作为隐式补读。缺文只阻断对应主张，其他基线无等价入口则拒绝，不回全库、不运行分析器。
- [ ] 必须新语义判断时只产补答菜单，不自动调用模型。已有可用决定重放不能被说成新Luna识别。
- [ ] 新进程全新对象重新核交接和所用出处，不依赖上进程认证对象；整个过程中普通旧链恢复/旧manifest构造/旧大payload解码计数为0。真实早门覆盖Runtime.executeStep/preflightExecutor在旧prepare之前，以及PersistedOntologyRunExecutor.execute在verifyScopedEvidence之前；不得跳过轻量request/run检查。
- [ ] 小型规模反例：相同范围/语义、未消费历史载荷放大10倍，正常语义解码量和旧链调用不增加，索引元数据变化单列；全档案验收的额外hash字节单列。语义成员增加的另一夹具必须完整保留成员，不能丢结果来维持内存数。

**G2：** 分层由实际执行计数证明；只把目录换文件名、隐藏大JSON或网页变小均不通过。

## 任务四：已有业务整理机制、四修复与v6内容（1—3有效小时）

**输入：** 当前交接语义和已认证决定；输出为producer-v12正式DerivedView和成员/来源处置。

**位置：** Import/Publisher/Reader现有接点；RetainedProjection/Derivation仅按G0实际形状启用条件适配；Renderer/v6模板不改。

- [ ] 用已有前像/适用条件执行有限归属、完整载荷/状态相容的显示别名、叶说明隔离和明细收纳。名称/共表/同端点不是合并条件。
- [ ] 按已登记typed位置闭合owner、内容父、两种关系方向、connection持有/目标、范围/图边/量依赖。未知引用局部保留，有序路径/重复操作数不能Set化。
- [ ] 四关系完整payload/原字节与原收据保持：billId而非last_debt；material_id；depot_id；another_depot_id。图端点变换保原行、originalEndpoint及lineRef；状态不同候选不删除，库存空条件不猜补。
- [ ] 同一DerivedView供HTML/Markdown/目录；有明确主对象/内容/资源边/逐关系卡/范围/场景/已核事实，禁止回落全部fresh候选主图。
- [ ] v12五文件只存业务结果、交接引用和小型应用/来源日志，不再内嵌原答或旧目录。新Reader只重算第二层确定性派生并逐值比较，不重演第一层/模型。
- [ ] 小夹具验证采购/财务/调拨通用性以及任意不同数量；同名异职责、异条件/单位/粒度/review、并行边、自环、错误绑定和正确兄弟都有反例。

**G3：** 当前业务内容正确归属和来源保持，与工程/准入状态分开。G0不足的语义缺项不因图生成就关闭。

## 任务五：正式一次性迁移、常规验证与交付（1—2有效小时，机器等待另计）

复用原五入口/两包对和当前完整395来源范围，不派发任何新阅读。真实过程如实计五次Java，不用新批处理/嵌套run生命周期隐去命令：

| 次数 | 命令/职责 | 允许恢复旧链？ |
| --- | --- | --- |
| 1 | 既有start＋SEAL_SEMANTIC_HANDOFF计划：冻结引用与请求 | 否 |
| 2 | execute-step迁移并发布v11 | 只此一次 |
| 3 | 正常业务start：独立重开v11，冻结当前决定/资源 | 否 |
| 4 | 正常execute-step：派生并发布v12 | 否 |
| 5 | 新进程artifact导出实际HTML、重算二层并核保存值 | 否 |

已有精确合法交接时复用它，不重复迁移，仅后三次。此处Java进程数与模型调用数完全不同；编译/小测试另计，所有大作业串行。

- [ ] 每段保存真实命令、输入/配置/资源/来源摘要、exit/status、elapsed/CPU、峰值RSS/堆/GC、旧链调用/载荷解码次数、实际hash/读取字节及输出大小。不只测HTML。
- [ ] 迁移前后全语义记录/范围/来源/状态及四PATCH逐值/hash守恒。本批新run冻结全档案验收选项，第五次artifact在HTML生成/提交/返回前按完整登记清单流式hash并核成员一次；漂移即拒绝交付，不先发布HTML。不为此启动完整Reader或第六个Java，不回写旧产物；普通运行默认仍按当前依赖闭包验证。公开结果不泄本机路径。
- [ ] 使用原5入口/2包对涉及范围先作内容核对，再核完整目录；不分两批重复发布/阅读。图上对象能展开属性/明细，商品/仓库等边仍在；各关系字段、方向、条件范围、动作和结果可看。
- [ ] 对v6所有已正确内容列逻辑一致/有据改进/确认回退/未解决；任何丢失必须有原答/源码证据判旧错才可接受。63旧视图及外层采购细化都纳入结构检查，三业务实际点击验证；不只比模板SHA或节点数。
- [ ] 原390旧候选、新首层回答与v6并非天然同输入；来源和决定适用性分别列清，不把旧图贴到新run当重新识别成功。
- [ ] 交付实际生成单文件HTML、九处及条件修改清单、版本/接口说明、迁移/常规独立回执、性能与守恒、v6差异/依据、待补答和Backlog。没有新增业务回答也不能表述为Luna新E2E。

## 时间、性能目标和止损

| 工作 | 预计有效工时 |
| --- | ---: |
| 轻量冻结/G0 | 0.5—1小时 |
| 交接签发/摘要能力及直接测试 | 3—5小时 |
| 正常分层路径/补文和直接测试 | 3—4小时 |
| 业务派生条件适配 | 1—3小时 |
| 正式对照/交互/交付 | 1—2小时 |
| 合计 | **约9—15小时**，以G0已有决定足够、条件适配有限为前提 |

机器观察独立计算：首次迁移暂留20—60分钟，仍可能接近旧大内存量级；正常三段初步预计每段几十秒至数分钟，以每段≤5分钟/峰值RSS≤2GiB为本批目标，并用4GiB堆完成正控。完整语义交接初估10—40MB，先实测，不以展示4.23MB代替；超出不能裁剪。所有值均待新路径验证，不是完成时间/GB承诺，原117分钟不直接按比例换算。

方法硬门为正常旧链恢复/旧manifest构建/旧大payload解码**均为0**，实际所用来源核验仍在。若仍回旧链，分层未完成；若无旧链但语义或磁盘成本超预期，报告分摊后讨论，不现场增加模型、堆、缓存或生产范围。确认缺新决定时保待补答/明确未通过，不以手工答案或猜测实现v6。

## 本轮状态

正式v11 run为`e531a9a7…fc255`，正常v12 run为`4ee6fd32…06e43`，两者FINISHED。全档案3654项、3,050,064,041B在HTML返回前核验；最终HTML为5,063,898B。38项v6对照及四条修复逐值投影通过，原23增量／36见证保留；共享账本前后同为333/495。正常派生无旧目录／旧frozen／Step05／manifest读取，旧链恢复已从实际普通路径移除。

性能验收有保留：handoff 76,459,299B超过原粗估；artifact峰值2,470,260,736B超过2GiB，正常execute为1,550,946,304B。实际Xmx2g已成功，不另跑原4g正控，也不标为4g已执行。以下专项尚无独立回执，不勾作通过：十倍未消费历史及新增语义成员规模对照；定向补文实际opened-ID集合；交接后taskRef/rawSHA专门回取；完整跨域负例矩阵同批映射。SVG并行边鼠标命中仍有问题，Enter可到正确字段卡，属于原模板展示余项。它们与当前数据的内容对照、来源守恒和正式发布分开。

### 实施过程记录（最终状态以上文和正式回执为准）

G0原件/语义清点及唯一授权对应审阅完成，实际共享预算333/495。九处生产接线已实现；保留store专项22项、来源/投影、Reader、原账本/归档和CLI小夹具的各自回执，不相加成全仓通过。最新locator3项、逻辑范围2项和原发布/独立重开/CLI selector通过。611份生产源码在隔离JDK17构建中编译，实际执行仅使用本次冻结字节码及62个外部JAR，不使用共享target或旧私有build/test目录。未运行全仓suite；既有无关EntryCodeCollectorTest编译边界保持。

第一次真实迁移1455.821秒/峰值8980733952字节后被过强的物理前置run比较拒绝；第二次1284.249秒/峰值9585508352字节后在错误journal查旧owner配置失败，均无新publication。两项根因已按实际请求和控制件修正并建立直接反例。控制件归档保留原3648项，新增旧owner真实配置及5份policy控制，共6文件/225795字节。生产同一`prepareSealingControls`实际只读预检17.186秒/303419392字节峰值通过，0旧语义重放、0模型、0发布。第三次迁移成功签发v11，随后v12和新进程HTML完成；实际结果与保留项以上文和正式回执为准。

五个CLI命令是无失败的计划路径；两次失败实际增加了四个命令，不得仍报只执行五次。私有只读诊断Java另行计数，不冒充业务/正式命令。命令进程exit0可能伴随lifecycleState=FAILED，只有真实终态、发布及新进程重开齐备才算通过。全部失败、请求和计量保留；未重跑395项。
