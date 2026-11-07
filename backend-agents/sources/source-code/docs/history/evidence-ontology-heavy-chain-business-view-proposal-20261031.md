# 已取代：当前重链上的第二层接线与性能薄优化草案

状态：2026-10-31由两层独立语义交接设计取代；仅作历史依据，禁止据此实施。此处的八文件/三进程/20%—40%收益目标和全父链正常重开路线不再是当前计划。实际历史产物、测量和来源不改。当前唯一拥有者为 docs/modules/evidence-ontology/business-view-derivation.md 第十一节；当前任务表为 docs/plans/evidence-ontology-current-business-view-thin-plan.md。

## 原详细设计草案

## 十一、在真实纠正结果之后接通第二层（待审，未实施）

### 11.1 目标、唯一权威和不做的事

本补充处理“真实已发布候选→第二层业务整理→正式业务图”的漏接，并先按第十二节去除该链中已定位的重复核验和复制。性能修改不承担新的业务判断。不重新识别395项，不跑源码分析，不增加业务模型启动，不写业务后像，不改历史原答/旧配置/旧publication。人物、财务、商品、仓库、单据等概念均从已有定义及可核决定产生，不写任何系统或业务名称分支。

本批第一层权威是完整checkpoint `analysis-run:9d6d1d9aa214e238f5d396b6ecbdd86258a86d5ee1cf859c087b153b22658a68` 的protected-v10累计结果，四个PATCH和历史父链保持原样。新业务视图是它的**零模型后继派生publication**，不是改写它或重新跑四次纠正。v6参考HTML只作比较标准，禁止把其DOM、最终DATA或base64嵌图导入成新答案。

### 11.2 漏接的准确位置及不能只改一行的原因

- `OntologyRecordCorrectionLoop.projectProtectedPatchView`当前调用`OntologyFreshCandidateView.project`，从prior derived只续接memberEvidence。它适合保存候选及具名修正，没有执行完整第二层。
- `projectWithLocalDetailContent`已能按LOCAL明确DETAIL/RESOLVED父引用折叠内容，但该protected分支没调用。只切这个方法只能修部分明细，不能产生类型分组、场景、关系卡及23条已核增量。
- 已有`OntologyBusinessViewImport`→`OntologyRetainedViewProjection`→`OntologyBusinessViewDerivation`执行有限受审整理；原导入绑定旧父、旧ID/前像、旧review及来源，不能拿新effective直接顶替旧输入。
- Renderer只是消费：fresh分支不产生typeViews/typeRelations/latestReviewed，就会显示空栏目。使用同一模板不证明业务内容一致；不得在Renderer里按名称补对象、关系或规则。

因此选择“在最终v10后增加版本化的零阅读业务视图”，保留旧v10生产/读取行为。否决：只换CSS/HTML、直接拼旧图、给旧v10 wire偷偷加字段、把空review当已核、重读395项或为每个PATCH再跑第二层。

### 11.3 先验证输入是否足够，禁止用程序填语义缺口

新原答与旧实验不是逐字一致输入。第二层所需的业务分类、同异、内容分组、关系机制和场景决定不是Java天然拥有的语义；旧实验含已保存的有限源码审阅，必须保作者及采用范围。

在修改生产前先生成**决定可复用表**，每条含：当前记录的task/category/path/response fingerprint、当前投影地址及前像SHA；旧决定的准确目标、前像/作者/作用字段/状态；冻结来源和范围；结果为直接适用、可证明的地址重绑、已被新PATCH取代、待重新审定或无当前对应。全部当前记录都有去向，不只给成功项计数。

可复用条件：

1. 相同原答记录及相同前像/状态/来源可直接复用；记录只是程序地址变化时，必须由正式已核命名空间/来源面向证明一一对应。
2. 同一冻结源码、同字段或同页面只证明可能相关，不能把新回答当旧回答。BUILD的targetRef有时仅表示任务主对象，不能不核协议角色就当成对象同型证明。
3. 新旧原答不同，只有旧决定的**明确适用前提与实际作用面向**仍逐项成立、当前依赖和守卫不变，才允许转录该有限决定；不得以文字相似或忽略条件取得映射。无法确定即待审。
4. 旧23条已核原句先保留其原请求/原句/见证/作者；当前关系映射不足时放原声明范围的已核事实列表，不能猜挂到新关系。来源或声明范围都不兼容时不挂入当前目录，明确保留历史可查。
5. 四个真实PATCH是当前事实，旧决定若碰到其锁定字段则失效或只应用无冲突的独立面向，不允许旧决定把billId等新修正改回去。

**继续门G0：** 先报告可复用覆盖与具名缺项。若形成关键业务分组所需的审定不存在，零模型不能承诺完整v6效果；停止该面向的自动应用，交准确缺项表。本设计不授权追加模型审读或伪造决定，不能为达到27个对象随便收缩候选。其他来源完整、决定有效的独立面向仍可派生。

### 11.4 最小执行结构

    最后真实v10 checkpoint＋同源原答/状态/来源
       ＋已有决定及G0可复用/失效/待审表
      → 现有Reader签发当前父的已验证绑定
      → Import认证有限决定及当前记录映射
      → 明细归属、受审类型/角色分组、关系卡和保守别名
      → 同一个DerivedView
      → 新版五文件发布 → 新进程重算 → 既定v6模板/Markdown/查询

新的`VerifiedBusinessView`只由Import认证入口构造；须绑定完整当前v10 checkpoint、原始scope/source basis、输入及决定摘要、四PATCH见证摘要。普通JSON的verified=true无效。沿用现有零任务refinement上下文及执行器，不新建调度器、数据流分析器、缓存、UI框架或公共Agent方法。

认证上下文须明确区分两个引用：`originalReadingBase`是产生原始首层记录/材料的已核基线，`currentEffectiveParent`是最终v10完整checkpoint。前者用于回取原答、源范围和旧审阅出处，后者才是派生前像与四条修正的权威。originalReadingBase必须保现有Reader返回的真实分层：原BUILD所属v8以及其更早的scoped-v4读取基线分别登记，不能把两者当成同一父；当前v10链须准确涵盖这些原始来源。两者必须由正式父链证明相连，不可将v10 checkpoint假装成旧scoped-v4，也不可只重开旧根而忽略后来的PATCH。新的不透明当前父载体由现有ArtifactReader在完整核验后签发，Import/Context/Publisher消费同一绑定；新进程从真实地址重做，不信外部序列化的认证结果。

新视图私有收据至少绑定两层父引用、scope/source basis、完整输入/决定摘要、当前记录与前像映射、四PATCH来源、逐项应用/待审处置；公开只保安全来源及显示结果。当前v10与原raw仍由既有地址保存，不为每条决定再复制一棵完整父库。

下一次的四条关系已在当前父内，不再让模型重答。原父effectiveCatalog和原raw不可变；第二层只改变派生显示集合及可逆地址映射。语义新纠正仍走原有具名PATCH协议，本分支不开放SAME/宽ISOLATE或新业务字段替换。

### 11.5 整理顺序和输出合同

1. **完整取当前值。** Reader重开最终v10及其真实父链，认证实际输入、旧/新raw、来源、审阅状态和四条修正。一次执行内沿用已有已验证绑定，不再机械加一次ADMISSION读取；独立新进程仍fresh核验。
2. **先固定当前关系，再应用可复用决定。** 保存四条完整当前关系的锁定快照，含两端/两个方向/连接/条件/动作/结果及有序路径。其他决定逐面向检查前像/作者/权限；无效决定局部隔离，不删正确兄弟。
3. **内容归属。** 复用LOCAL DETAIL＋明确RESOLVED父以及已接受DETAIL_LINE/documentRef机制。保完整属性、身份、条件和各自面向；错误/多义/循环父引用不猜。canonical与generated地址只有来源面向、协议角色及当前定义能证明同一显示身份时才产生可逆显示映射；不因此正式宣告SAME。映射不成立则保两面向和差异，不能按名称合并。
4. **业务角色和同型组织。** 主业务、内容、观察、参考/支持、上下文、技术或未整理分别有明确依据。CURRENT/SOURCE/PARTICIPANT是任务角色，不能直接充当业务主对象分类；GENERAL不自动变业务主类型。没有合法分类的原件放已有候选/来源状态明细，不能默认全部进入主图。
5. **有限消重。** 属性/维度沿已有完整载荷（仅去身份）＋真实外部状态/来源/owner守卫；未核成员不自动折叠。对象/关系分组仅用有效已审决定及准确成员。不同条件、量口径、角色、review、并行边和有序重复项保留。
6. **闭合引用。** 只按类型登记的地址位置重绑owners、父/内容、关系两端、方向fromRef/toRef、connections的holderRef/targetRef、范围、图边及量依赖。字符串、原引文和未登记形状不做全树替换；别名环或未知引用只阻断相应折叠。计算操作数、有序路径和重复项不排序/不去重。
7. **关系卡/场景。** 每条卡保业务含义、准确字段/多跳、约束、条件作用范围、动作及结果。只有已保存结论才展示；库存卡当前空conditions须保持真实缺项，不把SQL过滤或审核状态解释成审批流程。场景来自已审对象/关系成员和次序，不沿图随便遍历造流程。
8. **同步派生。** effectiveCatalog/presentationData、分类目录、graph、scope/scenario、memberEvidence、aliases及问题处置共同来自一次派生。旧候选、已处理历史和真实缺证分别可查。原状态/WITHHELD不因显示更好而提高。

进入正式业务图的DerivedView必须有显式分类与主图成员、内容绑定及资源边、逐关系卡/图边key、来源/成员映射、范围、场景及已核事实的已应用/待审处置。缺少这些时应报告未完成，不能按fresh默认值导出为“已整理业务全景”。允许栏目为空的真实含义必须有处置说明，不能用非空数量凑验收。

### 11.6 版本与最小文件范围

方案预留一组统一版本：private config-v19、refinement-plan-v10、current-view recipe-v2、producer-v11以及current-business-view五文件合同族v1；DerivedView和未变的公开Agent/八步骤/请求输出保持。实施前G0再核占用；旧v10及旧v7严格原版本读取，不修改其配置来接受新代码或新语义。新分支任务列表必须为空，新增业务Provider启动额度为0，现有332/495及稳定三次账本不动。“0”是本操作的新增派发约束，不是把已有Budget.maxStarts改为0（当前Budget合同要求至少1）；必须原样绑定旧总账，用空任务和拒绝调用Provider的守卫保证不发模型。

**八个第二层主接线点**（均在`src/main/java/org/sourceanalysis/app/`），另有下述第九项条件适配。性能先修改其中Reader、Runtime和必要的Publisher/Atomic接点，不另起执行框架；任务清单的流式写入只有直接检查证明需要时，才增加第十二节的两个文件。全轮Java上界为八个主点＋一个条件证据适配＋两个条件流式写入点，并非每项都必须改：

| 文件 | 最小职责；为何不能漏 |
| --- | --- |
| `analysis/knowledge/OntologyBusinessViewImport.java` | current profile认证、当前父/原记录/决定映射和Opaque VerifiedBusinessView；复用旧物理原答/来源认证，不导入最终HTML |
| `analysis/knowledge/OntologyRetainedViewProjection.java` | 沿既有有限操作接当前typed引用形状，保条件/状态/数组顺序；不扩大语义操作 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 同一refinement命令的新零阅读profile、计划/配置摘要、当前父及输出范围冻结；不改公共CLI表面 |
| `runtime/OntologyRefinementExecutionContext.java` | 将已认证当前父与业务视图绑定传给原执行器；不让外部自造已验证标记，不再重做模型任务 |
| `runtime/PersistedOntologyRunExecutor.java` | 必须在旧scoped-v4重开/输入相等检查之前走新版专用零任务分派，以不透明当前v10和原v8/v4来源绑定认证；不能只在末端选择Publisher或伪造旧input，不派发第一层 |
| `analysis/knowledge/OntologyCatalogPublisher.java` | 新版派生五文件、当前父及决定/成员来源、未解决处置；不能把旧v4入口改名假装兼容v10 |
| `runtime/OntologyArtifactReader.java` | 新profile从真实v10及决定重新认证/重算，与保存业务视图逐值比较；HTML使用现有htmlBusinessView，避免fresh覆盖 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 新producer及准确五文件schema/inventory准入；旧合同保持严格 |

**第九项条件改动：`analysis/knowledge/OntologyBusinessViewDerivation.java`。** 旧eligible要求proof.id、rawRecord.key、facet.recordRef和当前record.id一致；fresh会把投影key改为raw-record地址hash。旧内核不能直接吃新记录，更不能篡改原raw key/facet来假装一致。G0逐类核可建立的准确原记录→当前投影映射；若需要新属性/维度折叠且证明齐全，只增加独立current证明路径，核原task/category/path/fingerprint、真实原key、当前投影地址/载荷摘要和外部状态。旧eligible及历史分支不动；证明不够则不折叠，不承诺该类已对齐。不得仅传同源标志或当前投影行冒充原raw。

`OntologyFreshCandidateView.projectWithLocalDetailContent`和`OntologyCatalogRenderer.htmlBusinessView`原样复用；不改`OntologyRecordCorrectionLoop`旧v10投影，不改v6模板/提示词/模型Schema。指定参考文件的实际全景、页面和交互才是对照，不能仅以资源名含v6证明一致。若G0证明某个接点现有接口已足够可少改；若还需改其他生产类（如OntologyRefinementInput）/公共合同，先列具体阻断并修订本设计，不边调试边扩成全方位实施。

**必要私有配置产物另计，不是生产Java。** 在本批工作目录单独生成config-v19、plan-v10、current recipe-v2和`artifact-policy-v11.json`；新五文件除了Atomic契约/inventory，还必须由真实`CanonicalArtifactPolicyRegistry.resolveArtifactPolicy`经`RepositoryRunConfiguration`加载的policy JSON准入，逐schema绑定相同隐私/内容暴露规则和摘要。旧策略文件不改名覆写，不以Java枚举注册代替实际policy。

不把“只调两个现成函数”称为已实现：当前新/旧记录形状和父版本确有差别。相反，也不新建可复用的任意映射框架；Import只支持当前真实使用的有限形状，未知形状保持拒绝/待审。

### 11.7 正式HTML对齐的验收标准

**固定基线：** `/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html`，6,956,205字节，SHA-256 `44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b`。基线包含外层目录/归属修正和展开后的完整历史业务图；只数外层采购三个类型，或只取内层旧数据，都不等于用户实际看到的参考版。可轻量提取它作为测试期望，禁止导入到生产推导输入。

- **通过含义：** 参考版已有正确业务能力必须逻辑保留，或逐项证明新结果更合理。不能以更多候选、不同模型措辞、数量变化或“已登记缺口”替代通过。每个实质差异保存旧结论、新结论、准确原答/源码范围、条件/口径及审定理由；没有证据证明旧错新对的丢失或弱化，计为回退或未通过。参考版自身仍未证明的内容也不能自动升级准入。
- **相同历史完整输入的回归：** 原受审配方继续重现27主业务、19内容、6场景、23原句/36见证及既有54组68属性折叠、605属性/146维度，作为原夹具断言；不把这些数写到通用算法。
- **本次真实新答：** 按职责/身份、属性归属、关系条件、动作/规则、基础量/指标口径、维度及来源逐项比较为逻辑一致、有据改进、确认回退或待审。每个参考概念/内容/场景/事实及其已正确面向都有当前准确对应或明确差异；数量可以不同，不能靠截取27项、名称合并或搬旧DATA通过。
- **四PATCH锁定：** 三种库存连接和财务billId连接及其实际raw/父链/原状态保持；显示端点变换只有合法可逆地址映射，既有字段/方向/条件/动作/结果不变，源目标各有合法主对象/内嵌内容去向。
- **零丢失：** 每个当前候选和已有有效决定有处置；原969文件及本轮新raw按原清单哈希不变。旧原答/未采用提案不可变，来源和作者可回查。
- **业务主图：** 每个主图节点有显式业务/上下文资格，不再默认把395候选铺成395主对象；同一已核类型能看到其面向，明细在所属单据可点，商品/仓库/账户/人员的有据联系仍在图中。真实不同业务不因共表/共字段/同名合并。
- **关系详情：** 按实际edge key打开具体卡，可见已知字段、方向、约束、条件及作用阶段、动作和结果；缺项准确提示，不把“无保存字段”伪造为外键。调入与调出、同端点不同关系独立可点。
- **正式链：** 同一CLI准备→零业务Provider执行→新版五文件发布→结束写入→新进程Reader重算→HTML/Markdown/artifact一致。只改私有函数/网页或只验证四条字段不算通过。

三个结论单列：程序接线通过、与参考版逻辑对齐通过、全范围业务语义/正式准入。后两者不能由哈希、合法引文、布局或第一项自动推出。

## 十二、第二层前置：减少重复重开、解析和复制（待审，未实施）

### 12.1 这段Java的职责与实际步骤

这里是现有`SourceAnalysisCli`及本体refinement运行链，不是再次运行JDT、客户ERP或另一个识别模型。实际操作的输入是已保存的配置、任务清单、原答、源码引用、父结果及具名纠正；输出是可独立核验的正式结果和HTML。

| 步骤 | 处理与输出 | 为什么需要；当前问题 |
| --- | --- | --- |
| 确认本次操作 | 解析run、版本、来源、范围、当前父及计划 | 避免把其他版本/来源的结果混入 |
| 重开并核验保存材料 | 检查五文件、原答/出处、摘要、任务与父链，恢复可用结构 | 来源真实性必需；当前会重复走同一大基线 |
| 恢复累计结果 | 回放真实原答和已接受PATCH，保留失败/未采用状态 | 四条正确修复的权威在这里；不能只拿旧根或只导四条新边 |
| 派生阅读视图 | 当前v10只做fresh候选；第十一节拟补受审分类、归属、消重及关系卡 | 第二层漏接属于正确性问题，不能用性能优化掩盖 |
| 正式发布 | 规范编码、身份计算、暂存核验、安装五文件及血缘 | 必须保留；当前大字节数组复制和重复物化增加开销 |
| 独立重开与导出 | 写入结束后，新进程从正式地址重核并生成业务图 | 证明结果不依赖进程内对象；必须保留这次独立核验 |

Java在系统中的意义是可信交接、可重开和可追溯，不是自行猜业务，也不是每次都让Luna重读。后台大对象与模型上下文必须分开计量。

### 12.2 已定位的成本，及不能从样本推出的结论

证据来自已保存的本次实际回执和线程/GC采样，没有为本设计再启动大内存Java：

- 最后一个目标准备1,327.853秒、执行/发布4,422.282秒、最终独立HTML重开1,285.395秒，合计117.259分钟；该目标模型started/outcome捕获约9.877秒。两者口径不同，但足以排除“这117分钟主要是模型在读0.55MB”这一解释。
- 成功四目标链最大RSS为10,051,600,384字节（10.052十进制GB），最大footprint为13,918,375,936字节；某次堆样本约9.282GiB已用。RSS、footprint、堆使用及`-Xmx12g`不是同一指标，不能混加。保存的累计GC时间为640.758秒，不能等同全部墙钟时间或全部停顿。
- 同次准备的两份线程样本分别命中任务清单重新规范编码、以及`prepareProtectedByTarget`再次`reopenScopedCatalog`。代码中Reader的v8父核验已经经`validateScopedRefinementBase`打开基线；Runtime仍再次打开同一基线取得selection。这一重复可以直接修，不能仅把两份采样间隔算成该函数独占耗时。
- 历史大catalog约209.5MB、source-map约217.6MB、全局任务图约277.9MB说明证明输入的量级；这些来自保存样本，不是本次同时存活堆的完整分摊表。Java解析树、规范字节、调用方快照及临时数组可以共存，多个副本再触发GC，才可能远大于磁盘大小。不能宣称这些全部必需，也不能未经对象存活统计断言全是泄漏。
- `UseTaskManifest`已通过DigestOutputStream流式计算整体摘要，但每个task仍经过`encodeCanonical(...).copyToByteArray()`临时物化；构造/恢复还需要两种不同的完整性写入。`AtomicCanonicalPublicationEngine`普通大JSON身份仍有encode→copy→frame→concatenate；它的任务清单专用摘要路径已经采用分段digest，不能把这项已有优化再报作新增成果。
- 主机16GiB内存、系统swap约14.8GB的保存观察只能说明存在系统内存压力；没有该Java进程的完整分页统计，不能把所有迟缓都归因于swap。

详细证据位置：本批工作目录`.workspace/fresh-recognition-thin-remediation-20261029/receipts/remaining-three-3-{start,execute}-launch.json`、`remaining-three-final-fresh-html-launch.json`、`round2-live-host-memory-readonly.json`及`reports/finance-round2-attempt2-start-thread{1,2}.txt`、`finance-round2-execute-gc-kilobytes1.txt`。模型输入/原答大小与捕获时间由各目标`*-actual-answer.json`给出。

**当前父链的只读实物分解（2026-10-31，不是新Java性能运行）：** 实际入口为`org.sourceanalysis.app.adapter.cli.SourceAnalysisCli`，命令分别为`start --target ontology-refinement`、`execute-step --target ontology-refinement`和`artifact --key ONTOLOGY_VIEW_HTML`，保存启动参数为`-Xmx12g`。按真实v10→原v8→scoped-v4引用核五份文件的metadata及流式SHA：

| 实际文件角色 | 字节 |
| --- | ---: |
| 最终v10累计目录 | 239,248,641 |
| 原v8整理/补读目录 | 209,548,768 |
| 原v8来源映射 | 217,603,454 |
| 原scoped-v4首版候选目录 | 325,474,532 |
| 原scoped-v4来源映射 | 138,315,105 |

这五份不同文件合计1,130,190,500字节，尚未计背景manifest、其他中间父和冻结配置；不是同时存活堆的总量，也不是ERP源码大小。流式读取最终v10记录到3,230,057个JSON叶值（含空集合，绝非业务对象数）。其中`effectiveCatalog.projectionData`的叶值编码约171,065,259B；`derivedView.presentationData`约4,226,560B，`derivedView.effectiveCatalog`约6,756,594B。这是排除key/容器开销的内容体积统计，不是准确子树文件大小或heap attribution；不能用171MB推断全部是无用内容，或把4.23MB说成第二层全部必要输入。

`OntologyRefinementOverlay.baselineFromInput`把原记录分别放入candidateRecords及unadoptedRecords；taskDispositions还保候选原答和sourceMaps。两种状态与来源必须保留，但并不意味着必须在每次第二层操作中恢复多份完整载荷。Reader的catalog/effective及EffectiveCatalog构造/getter另有深拷贝，Atomic身份核验还有正文级字节副本，已有线程样本确实命中这些路径。尚未做当前堆支配树统计，不能报某一副本占几GB或假称全部只是可回收垃圾。

这些事实强化的是**两层交接边界仍未成立**：常规第二层应消费可独立读取的首版本体、准确来源/状态与决定，只为具名缺口回取必要材料；不能把完整上游恢复当成每次业务整理的必然前置。12.3—12.5局部优化只是止血，不足以证明框架规模能力，实施前须先校准这条交接边界。当前不据此新增架构、改代码、重跑395项或发模型。原始只读回执保存在本批`receipts/java-current-catalog-size-analysis-20261031.json`；五份输入读取期间大小/mtime稳定，hash仅用于本次观察，不冒充正式Reader认证。

### 12.3 薄修改一：同命令复用核验结果，不重复重开大基线

最少位置是现有`OntologyArtifactReader`、`OntologyConfiguredRuntime`及新第二层的Import/Context/Publisher接点，均属于11.6已有八文件范围。

1. Reader第一次验证v8读取根、原scoped基线及当前v10父链后，签发进程内不透明绑定。附带**已核的小型声明**：准确publication/receipt、store身份、source basis、scope/selection收据、manifest及输入摘要、完整性和预期output绑定。复用现有`catalogClaims`回调提取这些声明，保留其现有`verifyV8OutputClaims`核验，不用一个新collector替代原检查。Runtime从它取selection，不再额外调用一次`OntologyCheckpointReader.reopenScopedCatalog`。这里减少的是语义恢复调用2→1；Reader内部的`modules.reopen`仍有必要的多次底层读取，不能误报物理读取2→1。
2. Import→执行上下文→Publisher复用同一绑定和不可变父包装，不将同一父再次解析成另一棵完整树。只为取source/scope几个字段时不调用整库`toJson`再reopen。新零任务分支不需要改写旧Budget后重新构造整个输入；保留原总账和空派发守卫。
3. 一次派生最多保有一份受控工作副本；前像/原答继续只读。仅在确需改变派生内容的所有权边界复制，不全局删除防御性复制，不把每个祖先的大JSON缓存到context。
4. 绑定只在本命令有效；下一条CLI命令/独立进程从实际地址重新认证。复用前检查store、父引用、来源、范围和输出。提交前用既有摘要机制流式复核实际绑定输入：当前v10五文件/输出、原v8与scoped基线引用及其文件、冻结config/policy/资源、实际用到的私有started/outcome/raw、源码/材料及审阅决定/见证。不能只核当前目录或source路径而遗漏journal/决定漂移；不靠mtime、不信外部`verified:true`，也不再完整parse/replay。写入阶段的暂存和安装检查保持。

已存在的`ProtectedReplayContext`、Reader output-bound重开、source-map流式摘要及Atomic两处根对象浅拷贝均保留，本轮不重复实施或夸大为新功能。普通canonical store与语义Reader的首次合法解析可能仍各自存在；本轮通过消除**整次重复重开**减少重复解析，不承诺所有层全局只parse一次。

### 12.4 薄修改二：大字节只按现有算法读，不再复制后拼接

最少位置为已有八点中的`artifact/AtomicCanonicalPublicationEngine.java`；使用已有`ImmutableBytes.openStream()`和JDK MessageDigest，不改ImmutableBytes的公开防御性复制合同。

对当前仍整段`frame/concatenate`的大JSON身份计算，保持同一canonical编码和字段排除规则，按原顺序更新digest：domain、schema、artifact type及规范正文。每段长度前缀严格保持**8字节大端无符号长度编码（现有u64）**，不改成4字节或普通文本。保留既有长度限额及Math.addExact越界拒绝，不借分段写入扩大合同容量。大正文写完长度后由只读流进入digest，删除为hash而产生的正文copy、frame数组和总拼接数组。已有分段路径不重写。

设规范正文为S字节，这条路径理论上可少约3S的**累计分配量**（copy、frame、concatenate），S约200MB时约600MB/次；这不是已测RSS降低600MB，也不包含仍需的canonical编码缓冲。对相同载荷及相同合同，公开编码、落盘格式、artifactId和独立核验结果必须逐字节一致。新第二层使用新schema产生新身份是另一个操作，不能将其差异误判为hash优化破坏兼容，也不能借此放松旧载荷一致性。

### 12.5 条件修改：任务清单逐项直接写入已有流

只有直接计量确认清单构造/恢复仍明显耗时才启用；不先改全局解析协议。最多增加两个已有文件：

- `artifact/CanonicalJsonCodec.java`：增加向OutputStream写canonical值的有限入口，委托现有Jackson generator和同一`appendCanonical`。不关闭调用方拥有的流，正确传播IOException并保持所有排序、转义、数字和Unicode规则；现有encode/parse合同不变。
- `analysis/interpretation/ontology/UseTaskManifest.java`：`ManifestWriter.writeJson`直接写当前task到计数/摘要流，去掉每项临时BAOS→ImmutableBytes→byte[]。仍验证全部任务、边、计数和成员；保留有/无integrity字段两种不同摘要的必要遍历，不把它们合并成一次或跳过任务。实际保存完整清单时仍可生成必要的规范字节。

不用新解析器、磁盘数据库、通用缓存或数据流框架；不改395范围或清单身份。若需改更多生产文件/公共合同，先说明数据证据和阻断，不能边调试边扩。

### 12.6 收益口径、继续门与验证

| 内容 | 可证明或规划的收益 | 不可宣称 |
| --- | --- | --- |
| 同基线复用 | 已定位准备分支的`reopenScopedCatalog`语义恢复2→1；新增Import/Publisher不为传递同一已核父再额外恢复 | 底层modules.reopen必为2→1、全部父链只读一次、每个进程不再验证、全程一定减半 |
| 分段digest | 上述热路径每次少约3S分配；身份字节完全相同 | 总堆/峰值RSS必然减少3S；来源核验可删 |
| 逐task写流 | 摘要路径每个task不再创建正文级临时编码数组；两种完整性遍历保持 | 不读全任务、少核部分内容、395之外索引可随意丢 |
| 相同核验工作整体 | **低置信度规划目标**：耗时减少20%—40%，峰值RSS少0.5—1.5十进制GB；以本次约10.05GB样本计算，目标约8.55—9.55GB | 已有实测收益、可直接缩小堆至9GB、新增第二层后整轮一定落入这个区间 |

当前没有完整阶段占比/对象存活账，最后一行只是决定是否值得继续的目标，不是承诺。新第二层增加合法决定认证和派生工作，整体另计；如果重复工作本来占比低，整体收益会小于目标。不能把历史117分钟直接按百分比换成新的交付时间。

先用小夹具和窄计数验证再接第二层；正式大数据只走准备、执行/发布、独立HTML导出**三次进程**，最多一个大JVM运行。不额外运行大型历史回放或另开一轮性能基线。既有实物作旧测量；新阶段按进程分别报耗时、RSS/footprint、GC、完整父链open次数、每个准确publication的重开/读取次数、解析输入总字节、规范编码字节及临时复制量。对相同输入和相同核验子路径可比较；新旧整个业务视图工作量不同，不能把总时长差直接称严格A/B加速。

必须通过的直接反例包括：同命令复用但错store/父/source/scope/output拒绝；提交前已绑定文件或来源改变拒绝；新命令/新进程fresh读取能拒绝真实漂移；有序数组/重复操作数/数字/Unicode、u64 framing及artifactId逐字节相同；畸形/重复键/非规范UTF-8/尾随值仍拒绝；调用方流不被关闭；四条完整PATCH、正确兄弟、969份原文件及后续raw全部守恒。性能测试不替代11.7的v6内容/交互验收，也不提高WITHHELD或业务审定状态。


## 原计划草案

# 当前真实结果接通第二层业务视图：性能前置的薄实施与验证计划

> **For agentic workers:** 当前仅设计，未实施。获批准后使用superpowers:executing-plans或subagent-driven-development逐项执行；不恢复此前宽计划。先去除已定位的重复核验/复制，再接第二层。仅运行直接覆盖本次改动的检查。

**两层边界复核状态：待校准，不进入实施。** 用户随后明确质疑第二层为何仍完整恢复第一层；最新只读分解见详细设计12.2。以下保留原重链薄优化/接线方案与估时，不能把它当作已经成立的通用轻量第二层。须先明确首版本体的独立交接、正常消费与深审计的边界，再修订需要实施的最小内容；不自动恢复本计划或扩大实现。

**Goal:** 复用最终四PATCH的真实v10及原答，减少同命令重复重开/解析/复制，生成经正式发布和独立重开的第二层业务图；对齐用户指定v6目录与归属核对版，或逐项证明有据改进。

**Architecture:** 保留第一层、四条修复、来源与旧版本；使用同命令Reader签发绑定、现有摘要流和有限受审派生。不引入另一执行/缓存/解析/前端框架，不将旧HTML数据当答案输入。

**Tech Stack:** Java17、现有Jackson/JDK MessageDigest、ImmutableBytes只读流、原refinement执行器、canonical store和CLI/v6模板。

**Spec:** [生产详细设计第十一、十二节](../modules/evidence-ontology/business-view-derivation.md#十一在真实纠正结果之后接通第二层待审未实施)及[漏接证据](../reviews/evidence-ontology-bounded-four-target-v6-output-gap-20261031.md)。本计划是同一整改的唯一当前任务表，不另开一份冲突的性能计划。

## 范围与硬边界

- 新增业务模型启动0、空任务数组、拒绝调用Provider；不重跑395项、四次PATCH或源码分析。现有332/495总账和稳定三次账本保持，不设不合法的Budget.maxStarts=0。
- 旧v10/旧v7、配置、失败结果、原答和来源不变；新视图另存。已有四条完整修复锁定：付款billId→入库id；调拨明细material_id→商品id、depot_id→调出仓库id、another_depot_id→调入仓库id。具体关系来自真实原答，不能把本表写成生产业务规则。
- 同命令复用只对准确store、父、source、scope、output和摘要有效；新CLI/新进程fresh核验。提交前输入漂移仍拒绝，不以mtime或外来verified标记代替检查。
- 只采用可核历史决定；不按名称/共表合并，不猜审批或量公式，不手工填业务后像，不开放新SAME/宽ISOLATE。
- 所有大Java串行，正常成功主线最多三次进程：准备、执行/发布、独立HTML导出。G0和历史机制检查不能暗中再启动大型历史回放；失败先定位并保留，不静默反复跑大库。
- 新代码的直接测试用小夹具；已有大库真实实物作为历史证据，不把它冒称本轮测试。参考HTML仅用于验收期望，不能成为派生输入。

## 固定的业务验收基线

[业务本体全景-v6目录与归属核对版.html](../../.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html)，6,956,205字节，SHA-256 `44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b`。

必须比较用户实际可展开的完整全景、各业务页面及外层目录/归属修正，不能仅比较模板名或外层采购3类型。原历史完整夹具的27主业务、19内容、6场景、23已核原句/36见证、54组68副本折叠、605属性/146维度是夹具断言，不是框架常数。

当前新答案不要求同字同号同数量，但参考版已有正确内容必须逻辑保留；差异只有同时给出旧/新结论、实际原答/源码、条件/口径和审定理由，才能记为有据改进。未证明旧错的遗漏/弱化不得算通过。未整理原件、真实缺证和待审可保留，但不能用“列了缺口”替代对齐。WITHHELD及实际语义状态保持，不由显示或结构通过自动提高。

## 文件边界

全部生产Java相对于`src/main/java/org/sourceanalysis/app/`：

| 最少位置 | 本轮职责 | 执行顺序 |
| --- | --- | --- |
| `runtime/OntologyArtifactReader.java` | 签发同命令已核父/小型selection声明；新视图独立重算 | 先性能，后第二层 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 去掉同基线第二次完整重开及无用整树物化；接零任务profile | 先性能，后第二层 |
| `analysis/knowledge/OntologyCatalogPublisher.java` | 新视图消费同一绑定；五文件/血缘，保留旧入口独立验证 | 先定义复用边界，后第二层 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 普通大JSON分段digest；新producer/schema/inventory | 先性能，后新合同 |
| `analysis/knowledge/OntologyBusinessViewImport.java` | 有来源的决定/原记录/当前父认证，不导入旧图DATA | 第二层 |
| `analysis/knowledge/OntologyRetainedViewProjection.java` | 有限归属/已审操作及当前typed引用 | 第二层 |
| `runtime/OntologyRefinementExecutionContext.java` | 传已核绑定和单一派生工作副本，不缓存全祖先树 | 第二层 |
| `runtime/PersistedOntologyRunExecutor.java` | 在旧scoped-v4校验前按新版封闭分派，不重发第一层 | 第二层 |

**条件文件：** 当前属性/维度证明确需适配时才改`analysis/knowledge/OntologyBusinessViewDerivation.java`；清单临时编码仍是热点时才改`artifact/CanonicalJsonCodec.java`与`analysis/interpretation/ontology/UseTaskManifest.java`。因此上界八主点＋一条件证据适配＋两条件流式写入，不预先把十一文件都列为必须。超出时先指出具体阻断并修订设计，不能边调试边扩。

Renderer、FreshCandidateView的既有明细投影、ImmutableBytes公共合同、RecordCorrectionLoop旧v10、提示词/Schema/Provider不改。必要的新私有config-v19、plan-v10、current recipe-v2、artifact-policy-v11及producer-v11五文件合同按设计11.6统一绑定，旧文件不覆写。

## 优先审查的风险

- 同源码但原答/条件不同，不是同前像；BUILD targetRef不能直接当实体同型证明。
- 少重开不能漏来源核验；提交前篡改和下一进程读取真实漂移必须拒绝。
- 分段hash必须仍是原8字节大端长度帧和规范正文，不能改变artifactId。
- 新地址映射必须闭合owner、方向、connections、范围、图边和量依赖，不能只改graph两端。
- 四条PATCH保住但类型/内容/场景缺失，仍算业务图未对齐，不能只测四字段或模板SHA。

## 任务一：冻结、轻量差集与计量基线（0.5—1有效小时，零大Java）

**输入：** 最终v10真实checkpoint、四PATCH原答及正式回执、既有决定/见证、历史原答清单、v6参考文件、已保存耗时/RSS/GC/线程样本。

**位置与输出：** 本批私有工作目录的预检回执、决定可复用表、锁定记录清单、原文件hash、预期计数。此处是预检，不自造正式Reader认证；第一段真实准备仍完整核实际来源。

- [ ] 记录当前源码/资源/配置摘要和准确父链；区分originalReadingBase的v8/v4与currentEffectiveParent的最终v10。
- [ ] 从真实原答、受绑定原前像和保存回执定位四条完整关系，锁住字段、方向、条件、状态和作者；必要大文件顺序/定向读取，不物化全部祖先树。
- [ ] 建旧决定→当前task/category/path/fingerprint/前像映射，区分准确复用、有证据重绑、新PATCH已替代、缺对应/缺审定。不能仅凭同源给YES。
- [ ] 每个参考主概念、内容、场景和已核事实有对应依据或缺口；v6的DATA可提作测试期望，禁止成为运行输入。
- [ ] 固定旧样本：最后准备1,327.853秒、执行4,422.282秒、独立导出1,285.395秒；注明这不是新第二层整个工作量的严格A/B基准。
- [ ] 为已命中的方法设窄计数：每个进程单列完整父链open次数、按准确publication的重开/读取、manifest恢复/编码、解析输入总字节、编码字节和临时副本。复用现有测试store/observer，不建监控平台。

**G0语义可达门：** 分类、内容、关系卡、场景、已核事实有关键决定缺失时，不投入全部第二层接线后才宣布不能对齐；先交精确缺口。性能小修可独立验证，但不得补猜业务或暗加模型。不可用只剩27对象代替证明。

## 任务二：先做性能薄修，再用小夹具证明（约2—4有效小时）

**位置：** Reader、Runtime、必要的Publisher绑定消费及Atomic；仅直接计量需要时增加Codec/Manifest两文件。沿用设计12.3—12.5，不重写旧解析合同。

**输入：** 现有重开路径、真实失败线程位置、小型正式存储夹具；输出为同身份/同来源/同结果、较少重复操作的实现及直接回执。

**现有测试接点：**

- `src/test/java/org/sourceanalysis/app/artifact/OntologyArtifactReaderDuplicateReopenTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyRefinedProjectionReaderTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngineIdCopyTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/CanonicalJsonCodecTest.java`
- 以及直接覆盖当前Manifest的具名用例；不跑完整suite或大真实replay。

- [ ] 先用计数反例暴露Reader已核scoped基线后Runtime又调用`reopenScopedCatalog`，复用现有catalogClaims及已核selection；保原verifyV8OutputClaims。该方法语义恢复2→1，底层modules.reopen分别计数，不承诺物理读取必为2→1；其他必需祖先仍核。
- [ ] 验证绑定不含另一份大父树；精确store/父/来源/范围/output不符拒绝；新命令fresh。提交前覆盖v10五文件/输出、v8/scoped父、config/policy/资源、实际started/outcome/raw、源码/材料和review决定/见证的hash；每类篡改均拒绝，不能只保护source文件。
- [ ] Atomic仅对仍整段拼接的路径改MessageDigest分段更新；保原canonical字节、域和u64 framing，用已有ImmutableBytes.openStream，不改公开防御性复制。
- [ ] 对相同载荷及同一旧合同逐字节核artifactId、原五文件及Reader结果；测试数字、Unicode、有序重复数组、空值和长度/越界拒绝。新第二层schema生成的新身份单列。错误UTF-8/重复键/尾随值/非canonical仍拒绝。
- [ ] 若清单临时编码仍占明显成本，才加`writeCanonical(value, output)`→Manifest计数/摘要流：不关闭调用方流；保有/无integrity的两种完整性遍历、任务集合和原fingerprint。
- [ ] 每项直接反例失败→最小实现→相关检查通过→同步所属设计。旧ProtectedReplayContext、source-map流式摘要、已有浅拷贝和output-bound Reader不再报作新增优化。

**性能继续门P0：** 小夹具计数必须证明重复工作已去除且漂移反例仍拒绝；否则不启动大库观察来碰运气。目标是减少重复工作，不要求全父链只读一次。不变更堆大小来宣称优化。新增第二层复用点在任务三接入同一绑定，而不是再建缓存。

## 任务三：第二层最小接线与历史机制小样回归（约5—8有效小时，G0/P0通过后）

**输入：** 当前完整父、G0合法决定/映射、同命令已核绑定。

**输出：** 封闭config-v19/plan-v10/current recipe-v2、producer-v11五文件与同一受审DerivedView；第一层/四PATCH/旧版本不变。

**测试接点：** 既有`OntologyBusinessViewNonzeroV2RuntimeE2ETest`、`OntologyBusinessViewDerivationTest`、`OntologyBusinessViewRendererTest`及必要ConfiguredRuntime具名selector。历史`OntologyBusinessViewRetainedActualReplayTest`的既有大库回执只作存量证据，本轮不重新运行其真实大数据用例；需要新增回归时提炼小夹具，不能再加一轮12GB Java。

- [ ] 先写当前分支直达fresh的反例，再接Import/Projection/Context/Executor/Publisher/Reader同一认证路径；只测算法或页面不算贯通。
- [ ] 新分支在旧scoped-v4校验前准确分派，以真实v10及分层v8/v4认证，不伪造旧input或改旧配置接受漂移。
- [ ] Import/Publisher消费Reader已签发绑定；只为取几个字段不复制整库；派生工作副本有明确所有权，原前像和raw保持只读。
- [ ] 当前proof.id/rawRecord.key/facet.recordRef/投影id不一致时，只有准确原地址及前像证明才能接新证明路径；不改旧eligible或原raw，不足则该类不折叠。
- [ ] 小夹具覆盖同名异职责、共表异业务、异条件/审阅、金额/数量或粒度不同不合并；原状态、WITHHELD、有序路径和重复操作数保持。
- [ ] 四PATCH正确兄弟保持；canonical/generated明细经合法映射收进单据后，商品/仓库真实边和原行端点仍可点。任务角色不直接当业务主对象分类。
- [ ] 覆盖错父/错basis/scope/前像/外来review、歧义/循环映射和未知引用形状；局部拒绝不抹独立正确记录。
- [ ] 注册新五文件schema/inventory及真实私有policy registry JSON，由正式配置加载和摘要绑定；Reader重算与保存值一致。
- [ ] 小型正式CLI用scripted Provider形成受保护父链，再零任务派生、发布、独立读取；不重启实际四条Luna纠正，不把scripted输出冒称新业务识别。
- [ ] 同一DerivedView供HTML/Markdown/业务查询；禁止新profile回落fresh。不同数量小夹具证明27/395等未写死。

**工程门G1：** 新零任务分支能发布、重开和展示；旧版本严格读取、负例及来源保护均在。G1通过仍不等于v6业务内容对齐。

## 任务四：真实正式链，仅三次大Java（开发完成后的独立观察窗口）

三次复用同一冻结范围、同一原答与决定；不额外执行大型历史回放、ADMISSION/catalog/Markdown独立重开，也不另开旧版性能基线。业务模型新增调用0。

| 次数 | 操作 | 同时取得的实物/计量 |
| --- | --- | --- |
| 一 | 正式准备 | 当前父/来源/决定认证、冻结recipe、实际重复重开计数、耗时和峰值内存 |
| 二 | 零任务执行/正式发布 | 绑定复用、一次派生、五文件及血缘、四PATCH/全部业务记录/来源守恒摘要、性能计数 |
| 三 | 写入结束后的新进程artifact HTML导出 | fresh重核来源和父链、派生重算/保存值比较、正式业务图和同一视图摘要、耗时/RSS |

- [ ] 第一段后检查计数和真实耗时；若仍反复重开同一基线，先定位并报告，不连续启动后两段或重试三遍。
- [ ] 三段均保存完整命令、JDK、堆参数、来源/配置/输入摘要、退出码、elapsed、峰值RSS/footprint和GC信息。大JVM最多一个；不并发重型验证。
- [ ] 按进程、准确publication对照读取/解析/编码/复制计数，单列完整父链open次数及解析输入总字节；所有必要不同祖先保持，不以Store.read总数必须为1替代正确性。
- [ ] 发布时在现有回执中记录业务视图/四PATCH/原答与来源守恒摘要；第三段同时返回重开/展示摘要，不再启动多个命令取同一结果。
- [ ] 969份原始文件及其后新增raw按各自完整清单流式哈希不变；四条完整关系及状态/作者、正确兄弟、原公式/操作数/条件和数组顺序保持。
- [ ] 第三段fresh核验不能使用上一进程的认证对象替代真实来源。原版独立Publisher入口、暂存安装核验和旧合同保持。

**比较口径：** 历史22.1/73.7/21.4分钟属于旧fresh流程，新流程包含额外业务整理，不是严格同工作量的全程A/B。可比较相同父核验子路径、字节/调用计数和同源结果守恒；三个阶段的实际总时长和峰值另报。不用摘要局部快了多少冒称全链加速。

## 任务五：轻量业务对照、页面检查与交付（约1—2有效小时）

**输入：** 第三段生成的实际HTML/摘要、指定v6、G0成员/来源和全部差异；不再重开Java全库。

- [ ] 每个参考主业务/内容/场景/已核事实及其正确属性、规则、动作、关系、基础量、指标和维度映射到逻辑一致、有据改进、确认回退或未解决；丢失正确内容而无旧错证据，不能通过。全体结构/归属由映射检查，实际语义差异回到现存原答和审阅见证，不新编答案。
- [ ] 核所有页面的数据结构和引用；采购、财务、调拨实际点击对象/明细、关系、属性、规则、量、指标和维度。主图显式分类，不把全部395候选当主对象。
- [ ] 明细在所属单据可打开，商品/仓库/账户/人员有据边保留；按edge key分别核调出/调入及并行边，关系展示字段、方向、约束、条件作用范围、动作和结果。
- [ ] 核displayRole、内容/父映射、原端点/lineRef、关系卡、scenarios、latestReviewed、成员/来源/别名、目录及所有scope；不只核模板SHA/非空数。
- [ ] 输出单文件HTML、v6差异/改进证据、性能实测、四PATCH及原答/来源守恒回执和Backlog；工程接线、参考版逻辑对齐、全范围业务准入三项分别判定。

## 工时、预计收益与停止扩展规则

| 范围 | 规划有效工时 | 边界 |
| --- | --- | --- |
| 轻量预检 | 0.5—1小时 | 零大Java；不足的语义输入先暴露 |
| 性能薄修及直接小夹具 | 2—4小时 | 优先同命令复用及分段hash；Codec/Manifest只有数据支持才改 |
| 第二层正式接线与小样回归 | 5—8小时 | G0/P0后；不是恢复宽计划 |
| 对照、交互和交付 | 1—2小时 | 用已导出的结果，不再重开全库 |
| 合计 | **约9—15有效小时** | 以G0决定足够且差异有限为前提；条件证据适配或流式写入若超此范围先单列，不暗加 |

真实三段Java另留约1—3小时观察窗口，**不是时限保证**；旧最后三段合计117.259分钟。首段按实际计数/速度更新，明确延后原因，不能续报旧估时。若硬件内存压力或新决定认证增加工作，真实墙钟可能更长。

确定目标：已定位基线的`reopenScopedCatalog`语义恢复2→1（不是所有底层读取2→1）；大JSON hash少约3S累计分配；条件清单写入不再为每个task制造正文级临时数组。对**相同核验工作**，先以耗时少20%—40%、峰值RSS少0.5—1.5十进制GB作为低置信规划目标，非实测承诺；约10.05GB样本对应约8.55—9.55GB是目标换算，不是预测。新业务整理整体不能直接套此范围，也不据此降低`-Xmx12g`或宣称内存问题全部解决。

若G0无足够语义决定、P0没有消除重复、或需要新增公共合同/范围外生产类，先交精确阻断。不得用猜答案、取消来源核验、全局缓存、加堆、换强模型或395重跑掩盖。本轮当前仅修改设计/计划/Backlog，没有生产代码修改、测试运行、大Java或业务模型调用。
