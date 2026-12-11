# 源码分析：阶段调用、结果交接与语义命名

状态：**当前新本体分析使用普通scoped首层与`READ_CHECK_ONLY`二层；旧纠正、采用和迁移只保留历史查询与准确重开，新派发已关闭。** 当前命令见[Skill本体参考](../../skills/source-analysis/references/ontology-analysis.md)，固定模板出口及本批验收见[导出设计](evidence-ontology/ordinary-reading-export.md)与[CLI接线清理台账](../reviews/source-to-final-cli-reachability-and-cleanup-20261117.md)。本文拥有跨阶段 CLI 交接和 Skill 编排，命名规则见[语义命名设计](semantic-naming-design.md)；具体分析、来源、模型合同、存储仍由各模块拥有，不新建阶段引擎、任务池、解析器或存储框架。

## 当前链路与历史记录

当前链路是源码准备→含可选前端的代码采集→持久化材料→入口证据→普通scoped LOCAL→同范围非LOCAL CATALOG→普通`ontology-reading-driven-claim-review`的`READ_CHECK_ONLY`→`artifact` JSON／Markdown／HTML。首层使用普通响应及基本检查策略；二层保存同源独立阅读意见，保持`adoption=NOT_APPLIED`，不自动CORRECT或采用。当前合同由[阅读驱动结果设计](evidence-ontology/reading-driven-output-design.md)拥有，指定页面适配、正式导出及剩余验收由上述导出设计和清理台账拥有；旧父计划不再作为当前新纠正／迁移的执行清单。

历史收口记录保留：[正式构建与CLI收口设计](evidence-ontology/production-closeout-design.md)及[旧计划checklist](../plans/evidence-ontology-current-thin-production-implementation.md#剩余五步执行checklist)记录了v16/v28零任务v2摘要、v17/v29纠正调用、采用和独立重开。准确计划的显式refinement inspect仍可按保存合同区分历史本次纠正、继承状态及安全失败原因；摘要版本或继承的CONTRACT_INVALID不足以判断一次历史PATCH是否失败。这些只读记录不授权新start、CHECK／CORRECT、采用、迁移或纠正续跑；旧专用模式的新start／dispatch返回`LEGACY_READING_MODE_READ_ONLY`。FAILED且未发布的scoped首层保存恢复及显式中断收口是当前独立操作，准确边界见Skill；保存恢复排除refinement。

目标是：用户选择业务目标后，Skill能调用真实阶段，读取有范围、有结果、有问题定位的输出，解释给用户，再将准确结果交给下一阶段。**能启动命令、能观察结果、能正确交接是三项验收。** 不把某个Java helper可调用写成已经有独立CLI。

当前正式main已提供无配置的`--help`／`--version`／`capabilities`，能力目录只把已验收的可执行路由列为命令；`--format json`已为现有技术及本体`start/execute-step/inspect`提供有限任务摘要，原文本与artifact原文读取保留。技术材料可显式生成并读取已核`entry-evidence-v2`产物。

历史版本接线验收（原版本与当时状态保留，不表示其新派发仍可用）：页面范围的本体LOCAL Step06 v4与无依赖COMPUTATION Step07 v4已通过真实执行、发布、新进程Reader；独立C不用伪造Step06。跨run真实LOCAL发布→后继CATALOG的排队、冻结、前检及请求／发布范围交叉核验已有限通过。REFERENCE的真实L-v4前置→R-v2派发→Step07-v4发布→fresh Reader正控、容量阻断发布及逐R可用前置核验反例均通过。BUSINESS_BINDING的真实L/R/C前置→B-v2派发→Step07-v4发布→fresh Reader正控及私有冻结前置、公开绑定归属反例已通过；同LOCAL两定义别名错位的Reader修复有直接正反例，跨LOCAL的额外推断被现有角色地址与来源门拒绝。默认多kind CATALOG也已从真实LOCAL前置完成C/R/B派发、保存和fresh Reader，模型调用走新启动的正常速度。旧C四原文键、R/B整件及已发布Step07逐任务键均通过直接兼容检查；LOCAL逐任务与QUEUED/RUNNING/FAILED无产物状态查询已在真实发布及保存请求上取得2/2直接GREEN。能力目录的R/B、前置与任务键两项直接检查通过；同一脚本夹具的无配置能力发现→真实LOCAL运行→带前置默认CATALOG→排队任务查询→正式发布重开已通过1/1，属于有限零业务模型链。`readRequests`仍只有响应Schema、没有调度消费者；FAILED异常的全链可观察性也未因此完成。

下文保留已实现的交接合同、历史版本验收及未实现目标；历史版本通过不代表其新派发仍开放，未实现项也不自动成为本轮开发任务。

## 阶段按实际职责命名

八个 AnalysisStepKey 用于持久化定位。本表表达当前操作职责和历史读取边界。显示名结合真实意图、目标、已核任务种类和推导规则。活动解释、普通本体阅读及历史实时审阅／零启动迁移分别报告，不因共用发布格式而混同。

| 语义阶段 | 当前实际入口／边界 | 输入与输出 | 下游与待修 |
|---|---|---|---|
| 源码准备 | `prepare-source`，已独立 | 明确目录／固定提交→来源版本、清单、问题、readiness | 技术分析精确消费READY来源；现有JSON摘要可复用 |
| 代码与入口采集 | `collect-code`，当前含可选前端 | 准备来源、官方编译输出／JDK／固定工具→入口、导航、前端索引、就绪报告 | 持久化分析；不能把尚未实施的独立`collect-frontend`当现有命令 |
| 持久化材料分析 | `analyze-persistence --code-run` | 准确代码采集结果＋同源XML→持久化索引及局限 | 阅读材料组装，不重新启动JDT／Node |
| 阅读材料／入口证据组装 | `assemble-materials --persistence-run`保留阅读包；可显式选择入口证据产品 | 准确上游及已保存正文→当前阅读包或入口证据产物 | 新产物按实际profile与上游来源核验；旧Activity路径仍按原合同 |
| 局部业务识别 | 普通`ontology-single --scope frontend-registered`；使用普通响应及基本检查策略 | 具体用途完整证据→模型原生本体记录、来源及未知 | 已有有限 JSON 摘要及已发布结果读取；FINISHED不等于语义审定 |
| 引用与业务交接阅读 | 普通scoped `ontology-catalog`选择REFERENCE或默认混合，使用实际保存前置 | 准确局部结果及源码→模型报告的对应、关系、条件和归属 | 保模型原值、真实引用与来源；历史R-v2接线及反例见下文记录，不作新答案语义门 |
| 计算逻辑解释 | 普通scoped CATALOG选择COMPUTATION或默认混合，依赖由实际任务确定 | 完整相关方法／SQL／实参及依赖→模型报告的计算、条件、调用记录 | 无依赖C不伪造LOCAL前置；默认CATALOG若含未就绪R/B不能截断为C，历史键仍按保存版本读取 |
| 业务场景绑定 | 普通scoped CATALOG选择BUSINESS_BINDING或默认混合，消费实际L/R/C依赖 | 具体用途、真实引用与计算材料→模型报告的本体、规则、状态及指标 | 和其他首层用途共用普通响应／基本检查，保存原答与未知；历史来源反例和发布记录分别保留 |
| 本体二轮只读精读 | 普通`ontology-refinement`，合同为`ontology-reading-driven-claim-review`＋`READ_CHECK_ONLY` | 准确首层checkpoint、原生记录及同源证据→两份独立意见、分歧、未知／缺答 | 原值及完整意见保存发布，`NOT_APPLIED`；无自动纠正／采用，readRequests无调度消费者 |
| 历史具名纠正、采用与迁移 | 仅`inspect`／`artifact`及准确保存重开；旧专用新start／dispatch关闭 | 原冻结计划、原答、策略及来源→已保存的历史处置和显示 | 原历史身份与认证闭包保留；零启动配方也不绕过当前新start门 |
| 结果读取与业务图导出 | `inspect`、`artifact`，已支持有限`--format json`摘要 | 准确run及实际结果引用→摘要、完整受限artifact、HTML | 当前`ONTOLOGY_VIEW_HTML`由原Reader调用`OntologyReviewedCompositionPresentation.readingDrivenHtml`并机械适配指定两层固定模板；正式导出验收见台账。历史键按各自保存合同读取，历史report才用`render` |

Activity解释和业务流程发现保留原默认分支及真实入口；其内部DRAFT／REVIEW等不自动加入本体任务。Step08只保留历史报告读取／渲染，不恢复新报告生成。其余Source Agent及HTTP目前的占位不写成全链已实现。

## CLI调用与交接边界

### 发现真实能力

正式main已在解析或加载客户配置、Store、工具或Provider之前处理独立`--help`／`-h`、`--version`／`-V`、`capabilities`及`capabilities --format json`，复用唯一main分发。能力默认输出`source-analysis-capabilities-v1` JSON；版本来自包内嵌版本，缺失时明确标为开发版／未嵌入。发现形式不接受额外参数或其他格式，错误以受控参数错误返回。能力仅描述现有语法／路由及部分实际artifact键，不能保证环境就绪或每个run都有这些产物。

能力结果分开：**可执行操作目录**只列当前parser／分派真支持的命令、选项、输入要求及实际artifact键；**阶段信息目录**可说明仅内部、历史只读、尚未实现，但未实现项明确不可调用，不能进入可执行列表或下一动作。不得根据目录或类存在声称可调用。命令能力表与真实解析／分派共用有限定义，或由直接一致性检查约束；不引入可插拔阶段注册框架。能力查询零源码读取、零模型、零Store初始化。

这里的“可执行”仅表示当前程序支持该语法／路由，不证明本机工具、登录、客户配置、来源和前置已就绪。无配置发现仍返回各项必需条件，不虚构readiness或初始化环境来凑绿色状态。

### 先核材料合同，再连上下游

当前技术`assemble-materials`默认经DefaultCodeReadingMaterialBuilder／publishTechnical保存阅读包；显式`--product entry-evidence-v2`已沿真实技术上游生成入口证据，并有保存、独立读取和查询的有限验证。本体Adapter／EntryEvidenceReader按入口证据合同消费v1/v2；默认阅读包与入口证据仍是不同产物，不能换名互用。已有395范围沿其原准确来源核验；技术产物的有限生产和查询不等于独立前后端采集四操作或Skill全链已经完成。

交接必须核实际artifactType／schema／producer／sourceBasis／owner及完整性；不匹配就在模型前报需要哪种材料，不能换个key、把Packet冒充EntryEvidence或让Skill手写成功JSON。显式入口证据分支复用已保存上游、冻结Reader、材料Builder和canonical安装，零模型发布及新进程读取已有限验证；不能为交接重跑JDT／前端／SQL分析。若具体上游事实不足则保真实缺口。入口证据生产接线与独立前后端四操作拆分分开验收，具体格式仍由技术材料合同拥有，不另造转换框架。

### 本体阅读的阶段选择

保持唯一`start/execute-step`及现有五个Agent方法。当前首层使用普通scoped请求和`ontology-reading-driven-basic-validation`，`--reading-kind LOCAL|REFERENCE|COMPUTATION|BUSINESS_BINDING`仍选择实际阅读用途；二层使用准确首层checkpoint和普通只读计划，不进入历史纠正／采用／迁移。四个kind的语义和枚举值不变，也不新增L/R/C/B命令。下列原五入口／99／395及v4、v5的具体接线、失败与验收保留为历史记录；其“本次／当前／后续”均指原记录的当时状态，不是当前新派发或继续旧计划的指令。

选择合同必须冻结：准确manifest／来源、原选区、kind、该kind任务地址、实际前置引用、依赖策略、模型配置、预算。范围取原选区与kind的交集，不能从全局manifest再展开到2314；395只是现有数据分母，不是框架常数。

- 公共运行仍分两个真实步骤：`SINGLE`生成LOCAL Step06，后继`CATALOG`用显式`--prerequisite-run`读取已保存LOCAL，生成非LOCAL Step07；不在同一run伪造双checkpoint。默认完整CATALOG在自身非LOCAL范围内复用已有DAG及并发，`readingKind=null`选实际入选的全部非LOCAL节点，不强迫用户为R/C/B每kind另启一轮，也不改变本体识别方法或增加模型轮数。
- 首批原五入口／两包对先用golden及真实脚本链验证核心接线，新增业务模型调用保持零。正式阅读只生成并冻结一次完整程序选择范围、来源、共享预算身份和`finalTaskRefs`指纹；核心引用由已保存入口映射及真实依赖从该完整范围派生，不把历史99／395写成生产常数，也不先启动99范围再换395范围重发。当前scoped执行器对每个operation取完整`finalTaskRefs∩kind`一次派发；后继可在同一范围和cohort内按核心优先编排，并先作语义对照与独立兄弟处置。底层并发会在核心尚未全部结束时补位启动其余任务，公开v4要求完整stage结果，因此现有排序不能保证核心任务先完成。公共`SINGLE`全LOCAL完成后才能运行`CATALOG`，也不能声称跨kind严格99项先于非核心LOCAL结束。严格完成屏障或借用旧出版物若成为必需，另立受限合同与直接反例；本轮不新增partial-stage／borrowed缓存框架，不把改变v3指纹的旧答说成精确复用。
- 旧`finite-scope-manifest.json`的五个single根／两个pair根及99个taskRef是旧manifest的历史身份；与已存当前395选区的taskRef交集为零，manifest摘要亦不同，不能直接把这99个旧ref当本次新范围或缓存键。原五入口定位、旧99任务和原答只提供业务职责、来源与语义golden；本次范围须由真实同源材料、现行manifest和页面选择器重新生成，并在零模型准备阶段核原五入口／两对对应的新任务及依赖确属完整最终选区。现有正式CLI与`ConfiguredCliFakeCodex`可提供分阶段scripted运输起点，实际新R/B-v2回答必须由当前模型可见输入和Schema产生并经Validator验证；旧v1原答保持原身份只读比较，不换标签作新成功回答。小夹具链已证明命令/出版机制，原五入口真实材料链仍属后续正式零模型贯通验收。
- 原五入口真实材料的首个新LOCAL运行已用当前正式CLI排队并保存请求（`formal-zero-model/operational-01/measurements/original-five-local-start-01/receipt.json`）；零fake及业务模型调用，12 GiB堆，293.648秒，单进程峰值RSS 7,699,001,344B，原配置及四份历史材料锚未变。冻结文件在512 MiB Java流式读取中通过原文件SHA、保存请求及scope身份核验：完整native有2314任务，本次31入口receipt有395项，首个SINGLE请求final为73项（34 LOCAL／16 REFERENCE／2 COMPUTATION／21 BUSINESS_BINDING）。旧99的每一项按唯一`(kind,entryIds,useRefs)`在当前native及当前395中均有对应；差的14 R／12 B恰是两个pair根当前展开的26项。`scopedRefs`在SINGLE只应用五个single根，得到71项，再补真实依赖C2成73；pair根26的依赖闭包61与73并集恰99，种类分母34／30／2／33与旧99一致，结构职责99/99。因而当前73不是planner漏候选，也不能直接当整个旧核心。实际SINGLE只派发LOCAL34；若后续CATALOG仍只应用两个pair根，其非LOCAL阶段只派发14 R／2 C／12 B，single根中另16 R／21 B虽在两请求final并集却仍无派发。原实现的有限CATALOG只读取pair根，不能覆盖两个根类；空旧根则会走完整395范围。执行器、发布者和fresh Reader还曾把非空限制一律按single根展开。原五入口直接反例已在冻结目录证实只保存pair根、漏两条single根。当前生产切片已新增manifest严格根类分类与展开，在新CATALOG准备时冻结两类真实根的排序并集，并让scoped运行、执行及发布读取共用此展开；旧保存请求仍按自身精确身份重开，旧C-only空限制不改。非空根小夹具的原生闭包已精确核对：三条single根包含第三入口的SOURCE REFERENCE，pair根包含另一REFERENCE、独立COMPUTATION及BUSINESS_BINDING；第三入口虽在native有独立COMPUTATION，它不属于这两类显式根的依赖闭包。测试原先额外要求singleton-only COMPUTATION的前提已撤销，仍严格要求两类根各自贡献非LOCAL任务、选中阶段含真实C/R/B及最终闭包相等。当前非空根直接selector已证实冻结的两类根、C/R/B阶段与排队查询相符，但执行在第三入口SOURCE_SELECTION的REFERENCE请求准备处遇到真实`NO_LITERAL_CANDIDATE`而中止；该任务的冻结候选为空，属于可准确归因的本任务阻断，不得阻止无依赖的pair C/R/B继续。旧Executor只把缺来源和容量识别为逐任务准备阻断；v4发布与fresh Reader同样只准这两种blocked原因。有限修复必须对实际SOURCE_SELECTION R且冻结候选为空的`NO_LITERAL_CANDIDATE`逐任务保存阻断，并在出版、重开时重建同一blocked字节作严格对比；不能吞任意配置／来源漂移，也不能给C/B泛化新阻断码。Assembler的新v2另有`SOURCE_OBSERVATION_NOT_AVAILABLE`、`UNRESOLVED_USE_PAIR`等具名局部材料／回答缺项；它们是否逐任务阻断须各自真实反例和独立来源核验，不能因本次NO_LITERAL直接放行。`CURRENT_DEFINITION_NOT_AVAILABLE`及旧唯一CURRENT检查属于历史v1路径，不作为新v2多主体能力未实现的依据。`SOURCE_BASIS_MISMATCH`、`MATERIAL_FINGERPRINT_MISMATCH`、`PREREQUISITE_SET_MISMATCH`及固定endpoint漂移仍是整run停门；不增通用异常捕获框架。本有限切片已在`W/verification/scoped-no-candidate-canonical-code-stable-green`直接1/1通过：实际非空根CATALOG执行、五文件出版和fresh Reader保留完整范围；候选为空的single-only SOURCE REFERENCE被准确记为`NO_LITERAL_CANDIDATE`逐任务阻断，独立pair C/R/B继续成功。旧空根及受保护排队各有同生产直接正控；有限Sol审查对三个新消费者未报Critical／Important。该结果仍是夹具纵切；真实原五入口CATALOG随后在另一项冻结owner缺口处失败，其局部隔离合同及有限验证见下条，新原99后来已有同源正式执行的FINISHED／Step07回执，但保存结果声明合同与required scope未完成；保存coverage的阶段计数已按SHA核对，且同一实际run随后通过独立Reader支撑的零新增reading v5基线准备；逐kind理由、v5发布／HTML和业务语义仍待另核。对已核小metadata逐ref重算确认：按当前原五single／两pair根并集、typed direct交集与原生依赖闭包，后继final恰99（34L／30R／2C／33B），其中LOCAL集合与已排队SINGLE final73内LOCAL集合逐taskRef完全相等34／34，新增26全为R14／B12、没有新增LOCAL。该LOCAL已由同一正式CLI执行至FINISHED并发布Step06 v4：34个唯一任务outcome均为SUCCEEDED，coverage计数selected／started／completed／outcomes均为34、blocked／failed为0，final73／stage34；真实execute耗时909.124秒、峰值RSS 7,502,061,568B，脚本fake调用34、业务模型调用0，原配置和四份golden锚未变。前置Resolver与执行器应核这份出版物自身的final73／stage34、同源manifest及来源，不能要求后继CATALOG final也等于73；后继仍须实际preflight与fresh Reader证明其所需LOCAL来自此真出版物。新进程inspect已成功；该真实大文件的逐任务artifact读取曾返回CONFIGURATION_INVALID。私有同字节码栈将拒绝定位到Step05索引的`sourceInventory.publication`：真实索引用正式DTO形状，旧Reader只与同一publication的wire形状作树比较。现Reader仅接受由同一typed来源生成的完整wire或完整DTO树，保原sourceBasis、快照及上游摘要门；独立安装并fresh重开的wire／DTO正控和wrong SHA／snapshot／scope／upstream／unknown field／混形负控已在`actual-local-evidence-basis-official-shapes-green`直接1/1通过。同一真实LOCAL run与已保存taskRef已用显式新Reader在新JVM重新读取：`original-five-local-task-read-source-shape-fixed-02`返回`ontology-task-result-v1`／SUCCEEDED，Java退出0、只读命令完成、fake增量0，原配置／请求／证据锚未变，耗时53.769秒；计量wrapper因sandbox系统调用拒绝而退出1、RSS未取得，不能把本次当性能测量通过。旧full395审计与本次receipt虽同31入口／395总数，native SHA不同且taskRef集合仅交10项，不得沿用旧指纹或旧395任务ID。另有轻量结构职责对照 `W/logical-comparison/historical-current-duty-correspondence.json`：按kind／排序入口与useRefs唯一映射395/395，依赖职责及kindVariant一致、sourceKey相同、问题0，分布93 L／205 R／31 C／66 B；它只证明职责导航，不是请求缓存身份或回答语义等价。
- 来源选择缺所属用途的有限隔离合同：仅当实际任务为`REFERENCE/SOURCE_SELECTION`、冻结配方`currentOwnerUseRefs`是空数组，且配方含Planner产生的准确缺口`{code:UNRESOLVED_SOURCE_OWNER, detail:The saved source selection has no exact root owner.}`时，将Assembler准确异常文本`UNRESOLVED_SOURCE_OWNER`保存为本任务阻断。不得接受前后缀、自由文本、缺字段、其它kind或任意配置错误。Publisher与fresh Reader须从同一配方重建允许的完整blocked结果并逐字节核对；独立C/R/B继续，依赖缺结果的B保持阻断。不从同表、邻近用途或taskUseRefs猜所属对象。当前原五入口30个R中有2个保存的来源选择缺owner；实际只读准备在2个C和4个R成功准备后命中该异常。直接反例已证明真实Planner配方与Factory异常符合条件，旧Executor分类器返回null。三消费者有限修复已在`scoped-ownerless-source-canonical-publication-green`编译并1/1通过：独立C/R/B有效结果、缺owner的R及实际B后继的阻断同时发布并fresh重开；将有owner的独立R伪签同一码的Publisher负例也被拒。该selector用真实TaskExecutor/Publisher/Reader但不是完整PersistedExecutor.execute；原五入口新CATALOG的实际正式执行另验，不能将本回执记作业务识别成功。
- 当前原五入口新CATALOG请求以`analysis-run:c34c9f1c727f2492ad1f806a44fa1a6f8b8f04152df9d20090654ec79e61f9d5`保存，启动336.423秒、峰值RSS 7,569,518,592B，启动时fake增量0、业务模型调用0，历史材料锚不变。其首轮正式执行1347.707秒后以Java退出码2及保存生命周期`FAILED`结束；轻量观察时fake目录仍只有先前LOCAL的34次，本run无私有model-job目录或正式run-output。失败门仍须由同版本精确诊断，不把最后采样位置当根因，也不重试这个FAILED run；99项执行和395项语义都未因此完成。同一冻结manifest的程序395范围已有3.8 KB只读结构预检`W/logical-comparison/pre-reading-395-structural-preflight.json`：395 ref均解析，SOURCE_SELECTION R29项中27项一owner、K6/K7两项空owner，29个selectionKey完整且唯一；GENERAL_LINK R176项中142项左右useRef身份均空仅属记录到的变体形状，不据此判失败。此小摘要没有逐任务`gaps`、候选、sourceSet或正文；`scopeReceipt.gaps=0`只针对选区，native全图`manifest.gapCount`不能分摊到395。后继正式全范围run还须重新核自己的保存请求／来源身份。
- GENERAL_LINK单侧剩余用途的真实准备缺口：同版本、同冻结原件的只读首批32项探针在34份已核LOCAL前置及配置绑定均通过后，得到28项PREPARED、3项已知局部BLOCKED、1项FATAL_UNCLASSIFIED；fake维持34、业务调用0，详见`W/diagnostics/catalog-first-batch-all-gaps-readonly-02`。未分类任务是GENERAL_LINK/REFERENCE `ontology-use-reference-c85c8d899b3b7e9fd9fd1d1f55e4ff356b282c6a21da9fdc00a7370bb1deb993`：Planner冻结`UNRESOLVED_USE_PAIR`及准确无精确PAGE_OPERATION配对的detail，旧Assembler却要求左右剩余数组均非空并抛`GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID`。Planner的`GeneralLinkPlan.unresolved()`只要求任一侧非空；两侧均有真实剩余用途的cross-product阅读继续保留。真实Planner左非空／右空与四字段gap的Factory反例已行为RED。当前四类生产切片已落：Assembler核gap、左右并集、用途物理角色、两entry与LOCAL依赖后，对合法单侧返回具名`UNRESOLVED_USE_PAIR`；scoped Executor用实际manifest与materials分类为局部阻断，Publisher和fresh Reader各自重建有限证明。任意成员错位、重叠、缺gap、来源／指纹／范围漂移仍拒绝。直接selector已完成真实Planner左右单侧配方、Factory局部分类、同Store LOCAL先件、C/R/B执行、五件v4正式出版与fresh Reader，根侧 `verification/scoped-general-link-single-sided-mixed-identity-controls` 显式main/test编译0且1/1 PASS、源码无漂移。Publisher假阻断负控同步阻断实际依赖B；Reader伪出版物安装真实blocked R/B行，独立证明固定R不允许单侧专码，并以真实fresh reopen异常栈证实拒绝到达`verifyMixedOutcomes`，而非被目录／coverage旁门遮挡；根侧 `verification/scoped-general-link-single-sided-reader-rejection-gate` 同selector 1/1 PASS、无源码漂移。正常速度有限Sol复审没有新的生产缺陷，原I1 Publisher旁支已闭合，I2在这个真实Reader reason门补测后闭合；此结果仅证固定R伪阻断拒绝，不替代全部语义审定。该GREEN只闭合小夹具工程门；原99真实CATALOG后来已同源重跑并保存Step07，但其run-output明确合同与required scope尚不完整，不能把28项准备成功、小夹具GREEN或FINISHED冒称99项合同／语义通过。测试brief在`W/briefs/scoped-general-link-single-sided-gap-luna-normal.md`。
- 全395真实业务的配置准备件已独立保存于`W/formal-real-model/operational-01/`，没有CLI start／execute或Provider调用：它从已核历史v5来源配置保留同源证据与profile，清空两个旧根子选区、指向新真实journal和已安装的普通速度Codex入口，模型`gpt-5.6-luna`／low、有效并发6。当前真实receipt的31入口由29个页面owner加2个明确backend `--include-entry`组成；新SINGLE和后继CATALOG都须传同样两项并以各自保存请求再核全395范围。总额495、上界8和稳定记录最多三次共用同一真实cohort与journal。配置只是待执行输入；fake34及旧v1原答不成为全范围精确缓存、业务调用或额度占用。具体启动前检查和首20／核心99只读计量点见同目录`start-and-observation-checklist.md`。
- 当前工程状态：原14个单元中13个完成有限工程门；单元10已有受限BUILD／PATCH、v5／v6保存和fresh Reader，单元12已有具名重复读取薄修和同条件正式计量，单元13已有原五入口的零模型发布／重开／HTML。历史scripted失败、profile表示问题和被终止run仍保留在对应回执，不当作当前未启动，也不据此证明全部业务语义。7GB峰值目标、自动生成纠正policy、全部算法覆盖及新SAME采用仍开放。实际逐项证据统一见progress/ontology-production-remediation-20261025.md和所属实施计划，不在此复制不断增长的运行日志。
- 单元14当前真实状态：程序生成31入口／395职责，用户已选择沿LOCAL93→CATALOG302两阶段执行、优先核核心99、不另开重复池。两阶段均已FINISHED并由fresh typed Reader核得320份回答、73项未调用阻断、2项Provider失败；核心99中81份回答、18项阻断。正常Luna/low及fast=false已有实际参数实物；首轮消耗322物理启动。后续首次BUILD1项与两项聚焦BUILD均已结束，同cohort累计325，末轮两项具名纠正仍在准备／排队，最多再启动2次。后续不改写首轮处置，不重跑395，不因新run刷新三次额度。来源、合同、有限语义和正式准入继续分报；当前不得宣称395语义已审或新图已复现v6明细形状。最终HTML必须由真实非空发布经公共ONTOLOGY_VIEW_HTML导出，历史图只作独立参照。
- 现有小型`catalog-first-batch-static-metadata-01.json`只给首批2C／30R的kind、variant、entry/use职责和依赖在选区内的布尔值；它明确没有逐任务`recipe.gaps`、候选、`currentOwnerUseRefs`、GENERAL固定角色成员或已核LOCAL观察。另一个395结构摘要只对29个SOURCE_SELECTION R给出27个单owner／2个空owner，仍无各项缺口与候选正文。因此从保存的小摘要只能提前确认空owner这一已证实局部门，**不能**列全首批SOURCE缺口种类或推断其它R一定可准备。当前只读全首批探针会复用保存的预检、LOCAL鉴权和闭包，逐项调用实际RequestFactory及生产分类器；即使诊断为未分类，也只在探针中继续记录其余独立C/R，不改变正式执行的fatal门。
- 显式单kind调用只执行所选节点；依赖只接受准确已保存结果。缺少前置则逐项说明，不暗中启动其它kind、改范围或替换来源。
- COMPUTATION是否需要前置按实际节点判断，不能为了外部命令形式伪造LOCAL结果。未知STARTED不自动恢复；结束run的新选择创建新运行，不能重新激活。
- 现有历史输入与精确执行缓存分开。没有完整真实前置不能装配请求；具名坏记录只限制真实依赖，不能删除正确独立节点。

私有 v16 前置预检按每个已完成前置自己的冻结范围及实际 stage 核对 v9 出版物和 outcome；v12/v4 仍要求原完整 stage。不同 operation 的完整 final scope 可以不同，但来源、Step05 与 manifest 必须一致。受影响混合目录只有实际 stage 含 B 才接收显式 R/C 前置，所需 R 必须由该 stage 或已核前置提供，不自动派发；这部分预检正在等待直接验证。私有 v16 受影响任务的目录执行与 v9/coverage-v3 保存正在接线：完整 final scope 与原 receipt 不变，实际 stage 只含指定且合格的任务；子集不得当作完整范围。实际 B 请求的 `availableBindings` 为空时，保存 `NO_VALIDATED_BINDINGS` 的准备回执且不调用 Provider，Publisher 重做准备，Reader 按已核 R 前置和场景重算零绑定；这不表示 `NO_LINK`。容量回执只保存有界计量、阈值与命中门，不复制正文；重开时核对结构与算术，不能单凭它独立重建原请求字节。本段目录接线尚待定向验证；R3 端点映射与物理核源另有后续门，不视为真实 R3 业务通过。

旧catalog入口要求首轮checkpoint，并把多种阅读与发布绑在一起；新scoped分支已为LOCAL和无依赖COMPUTATION分别接通冻结配置、真实outcome、v4发布与有限公共读取，C独立运行不伪造首轮checkpoint。REFERENCE真实L前置、v2输入／回答、执行、容量阻断发布和fresh Reader逐任务前置核验已有限闭合。BUSINESS_BINDING真实L/R/C前置、v2输入／回答、执行、v4发布与fresh Reader及两项来源身份保护正反例已通过；同LOCAL联合别名错位的Reader拒绝有直接GREEN，跨LOCAL角色换名及归属换位已被现有固定成员／来源门拒绝，无额外生产修复。私有B前置门按每个准确prior引用额外顺序读取一次v12冻结配置并流式核内嵌native manifest的canonical SHA、顶部旧manifest指纹及原文件SHA；不常驻第二份native树，该额外IO／CPU应计入后续性能测量。默认多kind `CATALOG` 已复用现有DAG，实际C/R先于依赖的B派发并保存统一v4五件，由fresh Reader按混合profile及真实LOCAL前置核验；已发布Step07任务键和四原文键已直接核验。能力目录现按真实parser广告R/B、`--prerequisite-run`和任务键，两个直接参数化控制及同一脚本CLI链已通过；它们不证明本次原五入口材料的职责完整性。

阶段可分调不等于全局加载已轻量化。需要核实际路径与准备次数；不得使Skill每解释一步便重新分析源码或重复准备全图。默认批处理和精确复用保持，按实际wall／RSS验证后再宣称性能收益。

上述真实start的两次只读线程采样分别落在`OntologyUseTaskPlanner.Index.backendScope`的逐root物理单元扫描，以及`writeFrozen→canonicalFrozenBytes→writeCanonicalFrozenTasks`的全manifest规范编码；后一次GC后存活堆约7.85GB。另一个512 MiB流式只读分解核得实际冻结文件325,415,340字节，其中`task.recipe.sourceSet`为316,020,893字节（97.11%）；所选73职责正文仅26,069,466字节，完整395职责为128,379,801字节。这证明全图正文重复保存是本次冻结体量的主因，不是单个模型输入大小，也不授权跳过严格来源核验；原件与计量见`W/performance/actual-frozen-byte-parts-01`。当前`prepareScoped`先生成完整native manifest再选73项，冻结v12仍保存全图及每项`recipe.sourceSet`，规范写入再遍历全部任务。这些是耗时／持有量的机制证据，不是采样时长比例或无扰动benchmark。历史材料有15,703个source unit、10,372条link和约401个非selection root，原`backendScope`对每个root扫全部unit，后续link闭包与正文摘要仍有重复候选；可在既有`Index`内研究按entry/use和link邻接的有界索引，必须保持native SHA、任务／缺口成员与来源核验。仅优化该扫描不能解决全图冻结及重复正文物化，不能为减内存删去严格Reader所依赖的未选任务。实际LOCAL execute的只读采样另先落在preflight重新准备材料时的`OntologyUseMaterials`全source-map规范编码，后落在`prepareScopedLocalUse→requireActualSourceSet→OntologyUseMaterials.necessaryLink→inputRow`的逐ID线性查找；两处都发生在模型调用前。它们是不同机制，样本时间不能当无扰动耗时占比。可在现有Materials单实例内考虑不可变ID→row引用索引以消除重复线性查找，但不得复制正文、跳过来源核验或另建全局缓存；需先以同值直接反例和前后计量证明。

### 模型可理解的结果

现已提供`source-analysis-command-result-v1`显式JSON输出合同，复用各操作真实结果，不替换正式artifact。源码准备原有v1摘要严格保留；新增选项只由已接通的真实parser提供，不能以内部formatter存在推断其他命令也支持。

本轮有限接线沿唯一 `SourceAnalysisCli.executeConfigured` 分派，不改变默认输出：`SourcePreparationConfiguredRuntime` 既有 `--format json` 仍输出原摘要，技术 `collect-code` 的既有默认 JSON 及其余技术／本体文本也保留。新的显式 `--format json` 只由相应配置分支的真实 `Invocation`／`Arguments` parser 接受 `start`、`execute-step`、`inspect`（技术只对其现有操作加相同选项）；`artifact` 继续原样返回完整受限字节，`render` 和历史 Activity／Process 路由不重包。`SourceAnalysisCli` 只负责配置分派和无配置发现，不截获成功文本再解析，也不为结果重新运行分析。

本体分支的薄投影在现有 CLI 包内从本次 `AnalysisRunReference`、已持久化的 `AnalysisRunRequest`／`RunInspection` 及其 `OntologyRunOutput` 产生一份 `source-analysis-command-result-v1`；`start` 使用已准备的请求和排队引用，`execute-step` 已经过 preflight 并可只读 inspect 保存结果，独立 `inspect` 从准确 run 的已存请求判语义阶段，RUNNING／FAILED 时无 output 就保留未知字段。scoped `SINGLE` 的阶段是 LOCAL；scoped `CATALOG` 已有C、R、B及默认混合的实际执行／保存和fresh Reader正控，R/B公开任务查询及B来源身份保护已有直接正反例；旧请求分别标识为 SINGLE 或 CATALOG；已存请求未独立标记 refinement，故旧 CATALOG 与 refinement 的摘要不能仅凭请求区分。JSON 根字段为 `schemaVersion`、`operation`、`stage`、`runId`、`lifecycleState`、`source`、`upstream`、`scope`、`execution`、`contract`、`semanticReview`、`admission`、`outputs`、`counts`。`source` 只给已选快照／来源身份；`upstream` 只给真实已存 run／checkpoint；`scope` 区分本次所选任务与背景全库；`execution`／`contract` 分列保存的布尔值；`semanticReview` 只用 `OntologyRunOutput.semanticReviewState`，`admission` 没有已核直接状态时为 `null` 并仅给可查询的 `ONTOLOGY_ADMISSION` 键。`requiredScopeComplete` 是已保存的背景覆盖标志，不能把页面内 LOCAL/C 执行成功误写成 395 全部完成：当前 scoped LOCAL 和 COMPUTATION 分别比较背景中同类任务，旧 catalog 可比较全种类；旧 single 的含义取决于执行路径。计数只放可从请求或已核小元数据直接取得、且标明分母的值；阶段任务数、物理启动／复用、有效业务记录等无廉价已存依据的值为 `null`，不从已冻结 manifest 或模型 raw 重算。

`outputs` 的`queryableKeys`沿现有摘要只列该已保存输出可读的整件键与准确checkpoint：scoped CATALOG列四个原文键，旧catalog另列其实际可读的视图键。`ONTOLOGY_TASK_RESULT`是派生任务键，当前不列在该整件数组内；它另以准确run与`--task-ref`在已核Step06/Step07结果上读取一条。仅当scoped run没有保存输出且生命周期为`QUEUED`、`RUNNING`或`FAILED`时返回保存请求的可用性状态；`FINISHED`却缺输出或已有不兼容出版物则拒绝。目录中的任务键不保证任意run存在结果。技术分支已沿其现有 `Invocation` 和经过来源/lineage 验证的 `TechnicalRunOutput`／`availableOutputs()` 接同一薄投影；`TechnicalOutputArtifactKey` 与具体 `TechnicalArtifactQueryKey` 逐一按实际 Reader 对应，输出组名不冒充可调用文件键，摘要不重开全材料。现有 blocked R1 的 `FAILED`／`BLOCKED` 保留，不能写作业务通过。`capabilities` 只公布各 parser 已真支持的选项：scoped LOCAL 与显式REFERENCE／COMPUTATION／BUSINESS_BINDING及省略kind的默认混合CATALOG，`--prerequisite-run`用于准确已保存前置；`--scope`、`--include-entry`、`--reading-kind`、`--max-starts`只属于相应本体start，技术`entry-evidence-v2`产品与查询键按其真实parser列出。新JSON的错误仍沿已有受控stderr/reasonCode，不在stdout混日志、路径或私有内容。

已核`ontology-refinement-plan-v16`／`model-job-execution-config-v28`的紧凑业务视图派生使用同字段的`source-analysis-command-result-v2`：stage为`ONTOLOGY_BUSINESS_VIEW_DERIVATION`，范围完整性含义为`INHERITED_SOURCE_SCOPE_COVERAGE`。计划固定空任务且派生路径拒绝模型调用，因此本阶段任务数和物理启动数为0；复用数与有效业务记录数没有已核统计，仍为null。完成且输出绑定同一run的scoped出版物后，只列Reader实际支持的CATALOG、COVERAGE、ADMISSION、HTML、MARKDOWN和BUSINESS_READING公开键；私有SOURCE_MAP不作为公开正文键。排队、运行中和失败没有完成输出时不广告这些键。`contract`、`semanticReview`及范围完整性来自继承的已存输出，不表示本次重新审定；例如继承`CONTRACT_INVALID`不等于本次零任务派生又发生模型失败。独立compact inspect须显式使用`inspect --run RUN --target ontology-refinement --refinement-plan ABSOLUTE_PLAN --format json`；程序先核验该v16计划，再按当前run请求的准确配置引用核验v28及计划摘要，两者不匹配时拒绝，不为摘要重开出版物或历史任务。普通inspect不读冻结配置并保持v1解释；旧摘要原件不改。

技术 JSON 的有限入口是 `TechnicalAnalysisConfiguredRuntime.Invocation` 对 `collect-code`／`analyze-persistence`／`assemble-materials`／已保存技术 `inspect` 的显式 `--format json`；`artifact --format markdown --output` 仍是原来的完整导出语法，技术 R0 源码准备的 inspect 不接受此新格式。默认三项技术执行仍返回现有 `runId`／`operation`／`resultStatus`／`continuationStatus`／`availableOutputs` JSON，默认 inspect 仍是旧文本。显式结果用同一根 `schemaVersion=source-analysis-command-result-v1`，`operation` 为实际 CLI 命令、`stage` 为保存的 `TechnicalOperation`，另列生命周期、`technical.inspectionStatus`／`technical.continuationStatus`／已存问题码；没有正式技术语义审定、合同完成和物理启动计数时这些字段为 `null`，不能把 `READY` 或退出0翻译成业务审定通过。已验证的 `TechnicalRunOutput.availableOutputs()` 逐项列为 `outputs.availableOutputGroups`，因此 R3 同时保留其已存上游输出组；`outputs.queryableKeys` 只列能按实际已保存版本确认的键，普通 reading-materials v1/v2 不同时猜报。`ASSEMBLE_MATERIALS` 的 `MaterialProduct.ENTRY_EVIDENCE_V2` 从已存请求区分三个真实查询键，`ENTRY_EVIDENCE` 注明需要 `--entry-id`；blocked R1 经小型就绪模块验证后返回可查的 `JAVA_ANALYSIS_READINESS` 及 `FAILED`／`BLOCKED`。技术 `inspect` 先沿现有完整来源／lineage门重开结果，再作小型投影；刚完成的 execute 摘要则直接消费已保存的 run/output 和与持久请求逐项相等的 typed request，避免为了摘要再次重开 R1/R2/R3 大出版物。两条路径均不得重新运行 JDT、Node、Provider 或因摘要改变 Store。

| 字段组 | 来自哪里／说明什么 |
|---|---|
| 操作、阶段名、runId及准确上游 | 实际选择／已保存请求；阶段使用语义名称，未分配run则不伪造 |
| 生命周期、执行／合同／范围状态、业务审定／准入 | 分别读取真实状态，不能从exit=0或FINISHED推导全部通过；来源准备readiness与本体admission不混用 |
| 有范围的计数及完整性 | 明确逻辑任务、物理启动、完整原答、复用、阻断／失败、有效记录等各自分母；无实际数据不填零／100% |
| 输出目录 | 直接给可查询的artifact文件键、schema、引用及可用范围；不是只返回无法用于artifact的输出组名 |
| 问题摘要与完整问题定位 | 复用已存诊断／coverage，有限摘要注明总数和是否完整；无正式保存则如实说明，不能编receipt |
| 下一动作所需引用 | 只给真实可继续边界及必需上游；缺输入说明具体缺口，不从“无回答”推出NO_LINK |

stdout的JSON不夹日志／进度文本；诊断输出分流，不泄露本机路径、凭据、完整Prompt／raw。业务实体及关系摘要必须来自实际结果，Java不另推业务结论。给**编排模型的摘要**不能代替给**业务阅读模型的完整证据与真实前置**，更不能凭摘要证明原文充分。

现有本体`start/execute-step/inspect --format json`已有有限命令摘要，scoped LOCAL有已核Step06公共v4读取，C/R/B及混合CATALOG有实际Step07-v4发布与fresh Reader正控。`ONTOLOGY_TASK_RESULT`已沿真实Step07保存结果实现逐任务派生读取，R/B及混合CLI的直接正反例和整件兼容已通过；Step06逐任务和无出版物时的状态查询已按真实Step06／保存请求取得2/2直接验证。能力目录与同一真实脚本链已经覆盖这些入口，但原五入口／两包对和实际业务语义仍未由此证明。FAILED本体任务的准确查询及技术输出组与文件键的区别仍需在Reader／Agent／CLI同验。局部 LOCAL 视图只在 scoped SINGLE 的 HTML／Markdown 查询、同一 run 的 Step06 第12模块 `ontology-single-recognizer` checkpoint 上进入读取器；读取器仍单独核验 v9 出版物、来源和完整范围，并从实际保存的 LOCAL stage 生成既有 v6 视图。其他 SINGLE 本体整件键仍拒绝；该路径已通过直接单任务执行、发布、fresh Reader、任务查询及 HTML 定向验证。没有可用产物便返回精确状态，未知或损坏来源不为解释方便而放宽。

R/B任务结果复用现有`ArtifactQuery.taskRef`传递链，不新增查询DTO：`ONTOLOGY_TASK_RESULT`需给准确`--run`与`--task-ref`，从该run的已核v4 Step07结果选择一条owned outcome，返回真实状态／响应Schema／诊断或阻断理由与不可变来源引用；错误任务、错误stage及来源漂移拒绝，完整结果超`--max-bytes`即拒绝。旧四个整件键按实际生产版本fresh重开并保持旧不带taskRef调用。默认混合CATALOG已在同一页面冻结范围和共享预算里验证真实C/R/B依赖顺序：已存LOCAL为外部前置，本次CATALOG内R/C先于依赖它们的B；复用现有DAG的就绪／局部阻断规则，未回退旧`prepareUse`，也未增加第六件产物。Step07任务键和旧整件查询经Reader／Agent／CLI最终兼容门后才进capabilities。

混合 Step07 v4 已在 catalog、coverage、result HEADER context 和 source-map HEADER context 中绑定 `stageProfile="MIXED_CATALOG"` 与排序去重的实际 `stageKinds`；其 admission scope 同时绑定二者，精确字段及旧单kind边界见[响应合同§11.6](evidence-ontology/source-first-response-contract.md#116-scoped-首层-v4-发布与重开目标)。真实C/R/B混合派发、发布及fresh Reader和新启动normal速度已通过直接selector；公开任务查询仍有独立验收边界。

现有artifact整件超限失败且无分页。摘要不是静默截断的完整结果；不能承诺所有大JSON可一次交模型。若需要按kind／task读，则选择器、最大字节、返回完整性、原位置及准确引用必须进入正式查询合同，并贯穿实际Reader／Agent；本轮不新增无消费者的分页／路径字段。先用阶段摘要和准确artifact定位满足解释，不自动全量加载原答。

### 错误与进度

CLI应保留已有安全原因码、运行ID及真实已保存问题位置；不得把模型失败、来源漂移、容量阻断一律说成“配置错误”。只透出受控诊断，不直接打印未知异常消息或栈。未启动、已结束局部失败、成功回答缺raw、未知终态和共享来源错误仍按[响应合同](evidence-ontology/source-first-response-contract.md)及AUD-14区分。

阶段结束即返回可解释摘要；运行中应只读查询已持久化的范围与真实保存状态。当前`RunInspection`在RUNNING无output，`LocalRepositoryAnalysisAgent.businessArtifact`对本体任务键允许查询无产物的QUEUED／RUNNING／FAILED实际run状态，不能声称已有任务实时百分比。现有`RunStoreBootstrap.reopenPersistedAnalysisRunRequest`会按原请求SHA及state中的引用核身份，scoped请求持有最终`selectedTaskRefs`；`reopenAnalysisRunOutput`提供可选的真实发布结果。现有薄接线用这两个入口区分：有output则经对应Step06／Step07 typed Reader核某条owned outcome；无output只对冻结最终范围内的taskRef报告实际run生命周期与`NO_PUBLISHED_RESULT`，明确阶段成员及该任务是否已启动均未核，不把run的FAILED冒充某任务的模型失败。查询不调用Provider、重建证据或更改STARTED，也不因轮询重开大冻结配置／全库材料。

已实现的任务键覆盖已核Step07-v4和LOCAL Step06-v4 publication。LOCAL路径使用现有`OntologyCheckpointReader.reopenUses`核Step06-v4的范围、sourceBasis与任务行，不能把它当Step07；无出版物的状态使用独立`ontology-task-availability-v1`小型schema，与`ontology-task-result-v1`已发布结果分开。普通已发布任务结果由`configuredArtifactReader`按冻结配置选择相应存储和Reader。无出版物的可用性分支按冻结请求和运行状态读取，不走已发布任务结果的配置重开路径。旧v5 refinement base路径按原合同读取。若以后增加journal级实时逐任务状态，只能按准确run／phase／jobKey只读已存小型marker，并量化轮询代价；不能每次重新准备P02/P03/corpus或重开全库大manifest。

## Skill如何串联

同一个`skills/source-analysis`的本体参考说明现用唯一`start/execute-step`给出LOCAL→真实前置CATALOG、默认混合与显式kind的命令，并用派生任务键说明已出版结果和无出版物可用性的不同含义；保留原源码准备和技术材料说明，不复制执行逻辑或自动安装全局Skill。`capabilities`的2/2直接参数化测试核验目录JSON文字及字段；同一真实混合CLI方法又按当前共享测试版本通过1/1，串起无配置能力发现、真实LOCAL保存run、带该run前置的默认CATALOG、排队任务可用性及正式发布重开。它证明有限脚本链，不证明原五入口／两包对或Skill自动判断业务语义。Skill须从已返回的LOCAL runId提供真实前置，并从保存请求或已核checkpoint取得taskRef；不得另造R/B命令、猜入口或taskRef，也不得把无出版物的run状态解释为该任务已启动。引用核对、业务绑定或受限菜单未通过正式入口时，不教模型绕开能力门自行造调用或来源证明。原Skill九项只读演练不执行CLI，不能拿演练替代实际命令链。

Skill官方静态检查器在系统Python和现有捆绑Python均因缺少`yaml`依赖未能启动；没有为此安装依赖或把只读演练替代为静态检查通过。该环境边界不改变Java入口和来源的验收要求。

Skill读取真实capabilities和用户的终点／范围，检查准确前置，调用明确命令，读取结构化结果，再向用户说明：本步做了什么、得到什么、哪些范围没完成、下一步为何能继续。使用返回引用而非查“最新”目录；总体授权覆盖已确定步骤时不逐步重复索取同一授权。新增客户构建、外部工具或业务调用仍按原授权／预算约束。

双向审计整改将普通本体摘要的 `stage` 与真实读取 kind 对齐。混合运行使用已经冻结的阶段集合，整件查询键按保存的 producer 和发布库存推导。历史 plan-v19／v20／v21 可显式交给 `inspect` 核准确计划；`capabilities` 可发现本体受限菜单。技术证据容量失败使用独立 `inspect` 读取已保存的实际值、单位和上限。可执行命令见[Skill 本体参考](../../skills/source-analysis/references/ontology-analysis.md)，各验证边界见[双向审计整改回执](../reviews/evidence-ontology-bidirectional-audit-remediation-delivery-20261105.md)。

模型提出readRequests时，仅是问题提案，当前没有自动调度消费者。正式CLI的`artifact --key ONTOLOGY_REFINEMENT_SOURCE_MENU --task-ref <准确任务>`只查询准确已发布任务的受限菜单；它不授权新plan-v4、补读、CHECK／CORRECT或纠正续跑。准确查询和当前普通两轮命令见[Skill本体参考](../../skills/source-analysis/references/ontology-analysis.md)。

历史plan-v4选择经Reader补正文、核位置／SHA／范围并绑定材料与来源；这些准确保存事实继续按旧合同重开。自动消费模型提案没有当前入口，本轮不新增调度器或派发条件。任意路径、越界来源和缺物理定位继续拒绝。

历史recordCorrectionPolicy只对已登记目标和预先冻结recipe限定最多三次稳定记录物理启动；该历史控制不再作为Skill可启动的当前具名纠正路线。原预算、原处置和原引文身份保留，未知STARTED不重发，不换策略取得第四次。现有395范围不因Skill编排重跑。

当前普通本体图沿原`artifact --key ONTOLOGY_VIEW_HTML`出口读取，由`OntologyReviewedCompositionPresentation.readingDrivenHtml`消费Reader已核目录，使用`approved-business-view.html`与`approved-business-panorama.html`两层指定资源；数据机械映射和固定模板守恒由[导出设计](evidence-ontology/ordinary-reading-export.md)拥有，正式stdout及验收状态以[清理台账](../reviews/source-to-final-cli-reachability-and-cleanup-20261117.md)为准。历史HTML按原合同／模板读取。`render`只重渲历史报告，不能教Skill用它生成本体图；也不能把技术证据边直接当业务发生或审核必经关系。

## 命名修改的三种边界

| 类别 | 目标修改 | 必须保留／版本要求 |
|---|---|---|
| Java职责名 | `OntologySingleEntryExecutor`→`OntologyTaskExecutor`；`OntologyPairDiscovery`→`OntologyDiscoveryCoordinator`；`requireR1`→`requireCodeCollectionOwner`；`requireContinuableR1Reports`→`requireContinuableCodeCollectionReports`；`requireCompletedR1/R2/R3`按代码采集／持久化／材料职责；`AnalysisRunOutput.codeReadingActivities`、`AnalysisRunOutput.codeReadingProcesses`工厂及`codeReadingActivitiesOutputFromJson`、`codeReadingProcessOutputFromJson`私有parser已按codeReading输入命名 | 核完整真实调用、import／constructor及直接测试；这些内部改名不能连带改job phase、缓存键或wire。技术私有helper及其代码采集owner局部变量改名已由修改前后15项直接控制及修改后两类显式编译核验；两项本体类修改前后5项执行／复用／预算控制，以及工厂／parser修改前后3项保存／重开／旧版控制通过，相关生产类已显式编译。独立Sol对本有限命名切片无C/I，unit11有限验收完成；新链路与业务语义仍分别验收 |
| 当前说明／Prompt／用户输出 | 用局部业务识别、引用与交接核对、计算逻辑解释、业务场景绑定替代裸L/R/C/B；用职责代替P02/P06/P08等实施编号。源码准备／代码采集／持久化／证据组装替代技术R标签 | Javadoc不改行为；limitations/reason及Prompt会改变新产物／请求字节，必须保原因码和历史原件，重核实际fingerprint，旧答只作历史输入 |
| 稳定合同／地址 | `step05Reference`、`ontologySingleEntry/ontologyEntryPair`路由及journal phase、8个AnalysisStepKey的wire／目录、moduleNumber等 | 本轮不机械替换。对外也要改名须另定新版本、全部producer／codec／Reader／查询及旧版严格读取；不能仅换字符串或新增一层兼容别名 |

本次涉及的本体源码注释已使用实际职责命名；持久化的reason及wire字符串仍是有意保留的历史协议内容。正式kind本身已完整有意义，保留`LOCAL/REFERENCE/COMPUTATION/BUSINESS_BINDING`。短bodyRef、record key、source引用、版本号、轮次、数组序号不是阶段名，不应一律重命名；模型原答与历史目录保持。P/T编号测试类可按真实职责改导航，但只运行直接受影响检查，不给纯注释变化制造镜像测试。

当前三技术操作的R0→R1→R2→R3与待实施四操作的R1—R4不同；当前说明用语义名称并直接给真实命令，不复用一套R数字解释两种实现。旧历史报告维持当时含义。AnalysisStepKey中的旧graphs/facts/flows地址分别承载当前导航／持久化／材料，展示说明按实际生产职责订正，不恢复已退役producer。

“分析步骤”“技术操作”“本体阅读kind”“计算取值阶段”“纠正轮次”分别命名；不把valueStages当分析流水线，不把两层本体设计当两次模型调用。

## 验收与实施边界

后续只运行修改直接覆盖的检查，新增业务模型调用默认0。不能因编排或命名变化重跑395项。

- 正式main帮助／能力查询无需客户配置、Store、JDT、模型；声明的可执行能力必须能被同一parser分派，未实现阶段不得伪装可用。
- 当前阅读包不能直接冒充入口证据；以真实组装命令发布所需准确格式→新进程Reader→OntologyMaterialAdapter验证交接，错schema／owner／来源在Provider前拒绝，原395证据与原答不重写。
- 精确冻结范围内分kind调用：真实前置／缓存／预算核对、缺答和未知STARTED、安全中间结果读取；默认全catalog与按kind执行的独立正确记录及来源一致。不能只测试Java内部helper。
- 用真实CLI→scripted Provider→发布→新进程Reader→artifact串联，核每步stdout JSON、准确文件键及问题位置；失败也可观察实际保存范围，来源损坏仍拒绝。退出0不等于语义正确。
- 同一源码／原答下，Java职责重命名不改业务记录、来源、顺序、模型调用数。新Prompt／原因文字变化单列，原请求／原答不改；wire／路由不随Java类名暗变。
- 默认Activity／Process、严格旧读、历史报告渲染与本体图读取分别验证。未把当前技术新材料接到旧Activity state前，Skill明确不宣称全链可达。
- 编排不以摘要代原文、不隐藏问题、不新建框架；当前普通两轮不自动补读、纠正或采用，readRequests无调度消费者。历史具名纠正／准入的保存消费者不构成新派发能力；独立前端命令和HTTP业务入口仍未实现，Step08仅历史读取／渲染。

本文区分当前路由、历史合同与未实现目标；不单凭设计文字宣布正式交付完成。当前指定模板导出和清理的实施／验收归属[已批准计划](../plans/approved-template-and-cli-cleanup.md)及清理台账，历史计划与旧测量保持原身份，不作为恢复旧业务运行的授权。

### 历史Scoped profile的Set顺序回归合同（只读保留）

以下保留原回归合同及当时的运行状态，涉及的v4→v5零任务refinement新start现已由普通阅读门关闭；旧测试／运行记录不构成当前可执行配方，也不改变保存profile、来源及摘要的准确核验。

`OntologyConfiguredRuntime.sourceMenu` 和 `prepareScopedRefinement` 都须将冻结文件中的原始 `profile` 按封闭的 `OntologyProfile` 字段形状严格解码，再与已保存 `OntologyRunInputs.profile` 的 typed record 比较；不得把该 typed record 重新编码为 JSON 后作数组字节比较。`OntologyProfile` 的三个 Set 字段（`excludedMethodKeys`、`excludedPathFragments`、`specificMethodPathFragments`）因此按成员语义比较，运行时 `Set` 的迭代顺序不得使合法的 scoped catalog 或 v4→v5 refinement 被拒绝。未知字段或无法按该 record 解码的冻结 profile 仍拒绝。

`prepareScopedRefinement` 保留冻结 profile 与当前配置 profile 的 canonical 比较，以及原有 source／manifest／frozen digest、publication 和 budget guards；typed profile 比较不重签、排序或改写任何既有冻结文件或当前配置。

回归测试 `OntologyUseConfiguredRuntimeTest#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4` 使用同一真实 configured fixture：三个 Set 都含有冻结 fixture 中未命中的 `alpha`、`zeta`，先从实际保存的 request／config／v4 publication 证明冻结 wire 的数组顺序与 typed runtime request wire 顺序不同但成员相同，再启动并执行零任务 refinement，读取真实 v5 publication 与 fresh Reader。该成功路径仍须保持零新增 Provider 请求、原始 publication／source basis／budget／profile hash 与 reopen guards 不变。测试随后分别把一个 Set 成员和一个 scalar (`ratioNumerator`) 改写到独立的 refinement config；两次 `start` 都必须在 Provider 前拒绝且 Provider 计数不增加。其它 configured-runtime selectors 继续覆盖原空 Set profile。

这是一项冻结 fixture 的 deterministic regression；不读取客户输入、不调用模型、不进行新的源码分析，也不授权弱化 canonical、publication、source 或 budget guard。实现仅修改上述两个 configured-runtime profile 比较点、此合同和对应进度记录；测试及 fixture 仍由其既有窄范围维护。父协调器负责串行执行直接 selector，禁止以全套件结果替代本回归。

当前Reader版本的具名selector已在`scoped-refinement-profile-set-order-current-reader-green`通过1/1，旧零任务控制在前一轮通过1/1；正常速度有限审查未见Critical／Important。原五入口真实v5首次`start`因该顺序门返回CONFIGURATION_INVALID且没有runId，失败原件保留。修正后的真实`start`正在独立计量，尚未取得终态；此直接回归不代替真实v5发布、新进程重开、HTML或业务语义验收。

Scoped command summaries use `source-analysis-command-result-v4`: start and execute use the already authenticated selected stage tasks to report a single kind or `ONTOLOGY_CATALOG_MIXED`; ordinary inspect reports the saved explicit reading kind, or `ONTOLOGY_SCOPED_CATALOG` when the stage set cannot be proved from bounded saved facts. For finished publications, the verified producer receipt identifies v27–v29 as `ONTOLOGY_BUSINESS_VIEW_DERIVATION` and v30–v32 as `ONTOLOGY_SCOPED_LIVE_READING`, except that a v32 receipt owned by an authenticated v39 configuration reports `ONTOLOGY_EVIDENCE_HISTORY_MIGRATION` with zero starts. Exact plan-v25 queries bind the saved plan and its digest and use the same migration stage. Earlier producer stages retain their existing interpretation. `requiredScopeComplete` retains the saved selection-and-prerequisite meaning (`SAVED_SCOPED_SELECTION_COVERAGE`), not a new whole-repository claim. Ordinary inspect uses authenticated receipt metadata for supported whole-artifact keys, including the four original v5 scoped-refinement keys; derived views exclude private SOURCE_MAP. Exact plan-v19/v20/v21 inspect validates the matching frozen v32/v33/v34 plan and digest before its compact v2 result.

For explicit ontology configuration, a validly shaped but mismatched manifest fingerprint returns exit 2 with `ONTOLOGY_MANIFEST_FINGERPRINT_MISMATCH`, without queueing a run or starting the Provider. The scoped route has been checked against the saved synthetic EntryEvidence v2 fixture; its reported reason excludes the local configuration path and authentication environment name. This does not add automatic configuration generation.
