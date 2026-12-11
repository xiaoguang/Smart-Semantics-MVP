# 阅读驱动结果清理：生产代码实施与验收计划

职责订正：本计划任务4已实现并验证的是“已有记录双意见”，不是原两层目标中的完整本体精确识别。其原勾选和历史交付保持；恢复合法空用途阅读及二层候选输出的后继[薄设计](../modules/evidence-ontology/second-reading-precise-identification-design.md)尚未实施，也不由本文自动授权。

> **执行状态：** 本轮六个工作包已完成。33项新增定向测试、8项历史合同测试、正式JAR新旧结果独立重开及指定历史守恒通过。原父计划仍暂停，新增真实业务模型调用为0。

**Goal:** 新生成只组织证据、驱动两轮阅读、基本解析及忠实保存；移除程序语义裁定和错答专用修法，保住旧原答、来源、已采用结果及历史读取。

**Architecture:** 复用现有首轮Factory/Executor/Publisher/Reader及第二轮只读双阅读和NOT_APPLIED意见回执。新普通结构按精确冻结身份分派；旧合同只读重建，不新建分析层、验证框架、纠正器或兼容运行框架。

**Tech Stack:** 正式Java17、现有Jackson/JSON Schema、原Store/Provider和预算、直接相关JUnit。

**Spec:** [详细设计](../modules/evidence-ontology/reading-driven-output-design.md)；[逐文件移除台账](../reviews/semantic-output-removal-ledger.md)。承接原[父计划](frozen-source-real-e2e-unblocking.md)及[端到端清单](current-business-e2e-closeout.md)，原状态/失败/采用不覆盖。

## 全局约束

- 不修改业务原答、旧Schema/提示、冻结摘要、来源、已签修订和账本；不重跑395/407项，不重新采集/分析源码。
- 本计划已获代码实施授权，未授权自动新增真实业务模型调用。原父计划暂停保持；本轮仅在隔离存储用模拟Provider验证工程链，真实原答和运行状态不改。
- 只保JSON/基本类型、任务和ID、真实引用、源码出处、权限/预算及保存完整性；不以公式、角色、量族、阶段或整记录全正确拒绝新模型结果。
- 允许细粒度证据、原定义就地展示、共享/分组、有界提示和阅读次数改进；模型仍错可如实结束，不扩业务约束补救。
- 旧Import/SemanticCompletion/Renderer/template不得直接改字节；其旧证据绑定已核实，不能复制class进tmp、降低来源检查或修改旧SHA。
- 4GiB堆、正式产物、重型验证串行。只运行直接新增/覆盖的测试方法，不全仓测试、不按记录反复起大JVM。
- 不改公共Agent或HTML布局。新模型结果和未核状态可发布，工程贯通与语义效果分别报告。
- 原P4未完成的多raw分组正式链仍单列父计划待办；本次保留缩证据知识，不把该能力或全部407差集隐含算入16文件和本次工时，也不以业务答案全对作为其继续前提。

## Review Focus

1. 模型给出完全不同的公式/实体类别，但结构和引用合法：保原值，不制造程序业务ERROR。
2. 模型无结果、两答分歧或两答同错：准确保存，不补业务答案、不自动CORRECT/ACCEPT。
3. 未审对象被关系或规则引用：地址存在可保关联，不递归要求整对象已审。
4. 新旧协议、原答、前像或出处混用：准确拒绝相关结构交接，不能串值、吞原答或改旧报告。
5. 新普通读法偷偷进入旧语义投影或旧修法：派发前拒绝，不因出现新错答另造合同。

## 任务0：先核历史身份和最小范围

**Files/inputs:** 当前正式JAR；原已采用目录/原答/来源及保护清单；旧Import、SemanticCompletion、Renderer、模板字节；现有执行配置和冻结身份。

**Consumes:** 已保存的准确发布引用和当前工具链。**Produces:** 冻结字节清单、新旧协议用途表和条件接点的明确验证顺序；不产生业务后像。

- [x] 保存当前正式产物和相关class/template摘要，核对同工具链重建约束；保留未提交工作树。
- [x] 固定“历史读取可用、旧语义模式不能新派发”的对照；先用原保存值做最小历史读取，不为它发模型请求。
- [x] 明确新读取能力的语义命名、完整输入与输出形状、基础校验策略及只读第二轮envelope；不修改旧标识。
- [x] 记录三个条件接点（Handoff、publication policy/contract、ArtifactReader）的真实输入及预期消费者，不能先假定免改。

这些工作计入下述路由/历史验收包，不另加一轮工时。若旧身份不可重现，先给准确字节差额；不开始全量代码清理，也不通过放宽历史核验来继续。

## 任务1：普通输出、目录和最简单校验

**Files:** `OntologyUseWireContract`、`OntologyUseResponse`、`OntologyUsePrerequisites`、`OntologyResultValidator`。

**Consumes:** 同一有界证据和实际任务/来源菜单。**Produces:** 新精确普通响应、完整记录目录、只含结构/真实引用/出处问题的报告；原答不改。

- [x] 直接反例：旧五量/公式规则拒绝或改写一个基本结构合法的非模板答案；保存该行为作为要移除的程序行为，不把它当模型业务验收。
- [x] 新协议复用十类记录骨架，但移除必填五量族、角色数学、阶段/COMPLETE义务、实体必须具体/已确认等业务形状。B保准确binding范围，内含普通记录，允许空/未知。
- [x] 运输Schema按实际Provider支持的完整格式构造；需固定键时用空数组/null表示未报告，不变成业务必答门。核实际Schema引用闭合和完整请求，不按错误名猜`max_output_tokens`原因，不为格式问题增加业务约束。
- [x] 新目录支持准确嵌套记录路径与模型声明的作用对象；真实引用可定位，不按名称重绑。
- [x] 新校验不运行公式元数/量种可比性/固定差额比例/FULL_ALGORITHM业务门，不调用自动指标派生；原表达式、顺序、重复输入、单位和条件照实保存。
- [x] 新旧同一raw各按原冻结身份处理：新路径仅基本检查，历史报告仍可精确重现；不存在的地址和来源漂移继续拒绝相关结构交接。

**Tests:** `OntologyUseContractTest`、`OntologyUseRecordValidationP06Test`、`P07Test`、`OntologyDistinctRecordDiagnosticsTest`。旧协议断言标清历史，不重写golden；新测试断言“框架未裁定语义”，不要求模型答出预设公式。

## 任务2：准备、冻结、实际请求和执行一次接通

**Files:** `OntologyUseRequestAssembler`、`OntologyRequestFactory`、`ReferenceReadingCapability`、`OntologyUseExecutionContext`、`PersistedOntologyRunExecutor`、`OntologyConfiguredRuntime`。

**Consumes:** 任务1的新精确协议与记录目录、原Frozen材料和预算。**Produces:** 实际Provider请求及可重建的保存结果，准备/执行/恢复使用同一新选择。

- [x] Assembler不按BUSINESS_ENTITY/SUBTYPE、CONFIRMED/YES或特定错引字段组合决定新阅读资格；来源和范围认证保留。
- [x] Factory新协议、Schema、提示和指纹一起绑定；Context及Executor三处准备/执行/重建不再硬传旧B版本。
- [x] Runtime新默认生成选择普通结构/只读意见；旧输出/专用修法只能按准确旧运行查询/重开，不允许新start借旧策略发业务调用。
- [x] 新提示资源使用独立目录`prompts/evidence-ontology/reading-driven-records/`，按common/local/reference/computation/business-binding/output/review职责准备，旧资源字节不改。提示不预填本系统答案，不要求五量、指定实体或公式。
- [x] 捕获scripted Provider实际收到的正文、提示和Schema，逐值验证必要页面/HTTP/调用/实参/条件/源码/前置交接；不是只看内部Prepared对象。
- [x] 保存回答恢复时新增Provider调用为0，未知STARTED不重发；不利用新格式重置旧历史或新增预算。

**Tests:** `OntologyScopedBindingRequestTest`、`OntologyUseExecutionP08Test`、`OntologyUseConfiguredRuntimeTest`及实际冻结合同的直接用例。

## 任务3：正式保存、完整查询和独立重开

**Files:** `OntologyUseCatalogConsumer`、`OntologyCatalogPublisher`、`OntologyCheckpointReader`；条件性验证Handoff、publication contract/policy、ArtifactReader。

**Consumes:** 新普通原答、基本检查报告及实际来源。**Produces:** 原五文件地址下可独立重开的模型记录与准确状态；不自动采用为语义真值。

- [x] 普通记录经现有scoped候选目录和Native机械投影保存非LOCAL实体及全部真实引用；已由正式R/C/B及Handoff验证。旧P10 Consumer不复制新投影，在进入ownerSlot/类别/EFFECTIVE旧语义逻辑前明确拒绝新协议误路由，历史旧合同保持。
- [x] Publisher/Reader同步新精确协议，保全部模型原答与出处。安装/查询不以整记录语义ACCEPT为前提。
- [x] 一条实际准备范围以脚本返回非空普通记录，经正式执行/发布后关闭写Store，由新JVM重新读五文件和raw，得到同一记录、意见及来源。
- [x] 反例覆盖缺文件、错来源、任务/Schema混用、原答漂移和typed地址串值；结构错误与语义错误分开。
- [x] 条件接点只有真实小纵切拒绝时才修改，准确登记追加文件/资源。如果必须改外层格式或中央登记，先固定差额及估计，不悄悄扩大16文件范围。

**Tests:** `OntologyScopedBindingValidationTest`、`OntologyScopedBindingPublicationIntegrityTest`、`OntologyCatalogConsumerP10Test`、`OntologyUsePersistenceP09Test`、`OntologyNativeReadingHandoffTest`。

## 任务4：复用第二轮只读双阅读，不再自动纠正

**Files:** `OntologyRefinementMaterial`、`OntologyRecordCorrectionLoop`、`OntologyReviewedComposition`。

**Consumes:** 新普通首轮记录、必要定义与出处、已有明确决定。**Produces:** 两个独立意见及AGREED/DISAGREED/INCOMPLETE，adoption仍NOT_APPLIED；保模型记录和旧采用。

- [x] 复用`prepareClaimReviewGoals`、`prepareBlindExistingClaimCheck`和`existingClaimReceipts`；新材料身份可含普通B/必要计算上下文，旧合同含义不变。
- [x] Loop的material白名单按同一只读谓词接新envelope；不得把它改写成旧scoped修订材料，CHECK后结束、不派CORRECT。
- [x] 新路径不运行全部knownIssue必须RESOLVED、整条recordReview必须ACCEPT和递归依赖EFFECTIVE的语义门。
- [x] 两份错误但基本结构合法的模拟意见、一份未知、一份分歧均可保存；不改当前业务值、不生成差额/比例、quantityKind、互补或关系分类。
- [x] 保历史已签修订的原Policy机械读取，不把新意见套旧NativeRepairTarget。新普通投影留在现有Composition，不另建Module。
- [x] 源码检索和直接用例证明新分派不能进入8类专用修订/9类语义策略、旧Import/Completion语义推导和减法/除法特例。

**Tests:** 现有只读claim/program-material阅读测试、`OntologyNativeMemberWholeReviewTest`、`OntologyNativeStructuralClosureTest`的准确新旧对照；旧summary/local-callState修订测试只保历史重放。不得为了“通过”给新路径添加constant语义ACCEPT。

## 任务5：历史守恒、结果效果和实际交付

- [x] 正式Java17构建，核旧Import/Completion/Renderer/class及模板字节与任务0完全相同；不符合则定位构建来源，不改旧摘要。
- [x] 原raw、validation、目录、已签前后像及接受映射逐项重开；两采购采用、四修复、三对、七事实、所有核定来源和历史额度保持。
- [x] 新普通首轮→第二轮意见→累计保存→新JVM查询闭合，明确机器检查只做结构/真实引用/来源，模型意见不被程序升级成真值。
- 若用户后续另行批准真实阅读，仅用有限新Luna样本核实际协议可达和效果，所有请求/原答保留；模型读错照实报告，不能因此加语义程序门。不在本次计划自动派发或设395/407项重读。
- 后续真实观察如获单独授权，首批最多6次正常速度Luna/low：LOCAL/REFERENCE/COMPUTATION/B各至多1次，再对一个首轮结果作两次独立精读；同源已有前置可复用，不为凑次数重复读。失败计账，不以补到正确为重发理由。此处只是未来预算提案，不沿暂停的800段自动启动，也不扩大旧目标纠正轮次。
- [x] 报告真实请求字节、墙钟、RSS、读取量和新启动数；无新大树缓存/全局物化。既定HTML如需导出只作原模板导出，不以图判业务正确、不开展展示整改。
- [x] 更新实际合同/台账，分清“已关闭新路径”“只读历史保留”“仍有可达分支”及条件项，不用文档改名冒充代码移除。

## 实施前工时预算（不是实际人工工时）

| 去重工作包 | 有效人时 | 范围依据 |
| --- | ---: | --- |
| 输出结构、目录和基础检查 | 10–18 | 4文件，新B嵌套目录与旧报告不能混用 |
| 准备/冻结/执行路由 | 10–18 | 6文件，三个实际执行/重建入口一次计算 |
| 正式发布及读取 | 8–14 | 3文件，协议硬门与目录关联，含相应小夹具 |
| 二层普通阅读/意见 | 8–16 | 3文件，复用现有投影和独立阅读，不增加纠正器 |
| 集成/历史守恒 | 9–16 | 旧字节身份、原答/validation/已签修订、新JVM；集成回归只计一次 |
| 实施后的合同/交付核验 | 3–6 | 只同步实现事实及验收，不重复计本次已完成设计清理 |
| **合计** | **48–88** | 规划约50–90；中间情形65–75；信心中低 |

3个条件接点若确需另改，暂估加4–12小时，不先当作零。这里已去除把“新投影”“历史兼容”和集成回归重复计工的部分。不是按文件数乘平均工时，也不是用规则命中比例估算。

原预算基于现有五文件、Store和Composition承载，不另建框架或迁移历史。本轮实际修改16个必改接点，加1个有直接反例的Handoff；其余条件接点无需修改。上述预算不能从测试墙钟反推为实际人工工时。

最终分别交付：程序语义裁定是否退出、来源/旧结果是否保持、真实链路是否贯通、模型识别效果是什么。模型效果不佳不是无限追加工程的理由。本轮已完成，证据见[生产交付](../reviews/reading-driven-output-production-delivery.md)。原工时预算不冒充实耗，新真实Luna效果未重测，旧父计划状态不因此关闭。
