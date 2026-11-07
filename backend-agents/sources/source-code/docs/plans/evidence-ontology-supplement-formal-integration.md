# 三场景补读、核对和具名纠正正式接入计划

状态：三场景正式接入及有限真实纠正验收完成。复用原三个场景与395范围，不重跑旧任务；不代表全395业务语义通过。准确交付见[正式交付记录](../modules/evidence-ontology/reviewed-supplement-formal-delivery-20261023.md)。

**Goal:** 将已有补读审定接入真实CLI发布、重开与绘图；再由Luna从真实错误提出局部修改，而非仅回放Agent正确答案。
**Architecture:** 复用refinement plan、SourceReader、Provider、Overlay、Publisher、ArtifactReader和ReadingProjection。增加一个有限审定包消费者及plan-v2/v10绑定，不新建运行框架。
**Spec:** docs/modules/evidence-ontology/business-binding-gap-completion-thin-experiment-20261023.md §3、§8—9，以及本轮用户批准的流程。

## 固定范围和输入

- 仅其它入库→采购入库、销售退货→销售出库、其它入库→销售退货；旧79对象、234关系及全部独立旧记录保持。两项NO_DIRECT_LINK保持。
- 使用同一冻结source-basis、V5正式基线、12份正常速度Luna原答、53条具名审定数据、44条原文见证。来源一律由正式Reader核实，不信私有Python自报。
- 全部新增业务调用gpt-5.6-luna/low/default、fast=false，最多6并发，每场景最多3次局部修正。开发Terra/xhigh、测试Luna/xhigh，正常速度。
- 新调用仅针对已保存真实错误；不把正确after注入纠正输入。错误描述可以指出问题和待核目标，不给预期业务答案。
- 源码、原答、失败、旧producer和395状态不改；不跑JDT/客户构建/数据库，不增加公共Agent方法。
- 使用现有开发工作区，因批准实现大多尚未提交，洁净worktree会丢失当前实现。保留所有原改动；验证仅直接相关，重型串行。

## 最小合同

私有ontology-refinement-plan-v2在v1字段上仅增加reviewedSupplement:{path,sha256}或null；新执行冻结为config-v10，v9仍严格只认plan-v1。实际来源、审定包、请求、提示、schema、模型配置摘要在Provider前重核。

新增knowledge/OntologyReviewedSupplement，一个封闭typed入口：verify(ObjectNode package, EffectiveCatalog baseline, VerifiedSourceTextSet source)→OntologyReviewedSupplement；apply(EffectiveCatalog baseline)→EffectiveCatalog。不暴露裸applyWire到runtime。

包版本ontology-reviewed-supplement-v1，必需字段：schemaVersion、baselineSha256、sourceBasisKey、readings、rawCaptures、verifiedSourceReceipts、decisions、businessScopes、relationBindings、receipt。readings保留真实ReadingResult；已核readings里的错误草稿可作为局部PATCH的准确前像，通过task/category/key及完整内容核对，不因尚未采用而不可阅读；正式CLI另按receipt.savedReadings的priorRunId/taskKey从既有PrivateModelJobResultStore重开真实outcome/raw并核摘要，不能只核包内两份数据自洽；rawCaptures按taskKey绑定现有真实完整capture，解码长度及原始JSON必须与response相符，不用重新序列化回答冒充原文；decisions沿用有限ADD_RECORD，包括真实reviewBefore、after、原因、taskKey/原记录定位；无前像的新增必须显式标识。非空前像必须有readingRecordPath，按明确类别/位置定位原记录并核完整值，禁止全response模糊找相同内容；物理sourceRef固定path#UTF16start，与source-map局部别名分开。程序核对前像确属readings，核原文path/SHA/UTF16范围及同sourceBasis，核引用归属/公式操作数，记录无效隔离。包不是新的模型响应合同，声明Agent审定与模型候选来源，不能把合法引文当语义正确。

先对绑定摘要的原历史基线应用审定包，再Overlay追加本次新阅读；不能先追加新草稿后按旧基线摘要采用。审定包可用receipt.baselineCatalogCheckpoint显式引用已发布v3基线，由现有ArtifactReader重开并核对sourceBasis/scope/baseCheckpoint；有此引用必须使用准确正式结果，不再重建更早实验历史，也不静默降级。应用时追加实际原答、来源收据及采用回执，调用既有Overlay有限决策内核，再typed重开；来源收据和review过程必须进入正式source-map、coverage及refinement日志，而非仅在网页或磁盘旁挂。formal admission仍WITHHELD。

ReadingProjection只按显式relationKey→recordRefs连接量/指标/规则/影响，副本中丰富关系详情；不能改canonical关系、按owner/名称猜场景或重复追加。

真实局部纠正沿用PATCH任务及有限字段白名单。输入为真实错误前像、具名问题、同源必要源码，不提供审定after；保存真实新原答。涉及conditions等受保护来源字段，不绕过旧PATCH_FIELDS；作为明确的新审定记录或隔离旧未采用草稿处理，保留原答。新模型纠正必须经过同一正式审定包消费者与发布路径，不能再用私有HTML拼接。决策的readingTaskKey/readingRecordPath定位旧错误；evidenceReadingTaskKey定位新补文，二者不得混用。MODEL_LOCAL_CORRECTION另有correctionRecordPath：BUILD定义必须逐值等于真实新记录，PATCH定义只能由旧记录与实际允许字段补丁机械合成，不能手填正确后像后标为模型产出。

## 任务与验收

### S1 正式审定及展示接线

- [x] Luna先写直接失败用例：前像错、来源错、悬空量引用被拒，独立正确记录保持；显式关系绑定在正式投影可见，旧关系逐JSON不变。
- [x] Terra最小实现typed消费者、plan-v2/config-v10、runtime消费、Publisher血缘及Projection读取。
- [x] targeted RED→GREEN；原v9读取不放宽；同步本设计和当前模块文档。另从实际浏览器消费者发现effects/businessUnit被过滤，增加直接失败用例后修复；旧源码和新源码的失败、通过回执分别保留。

### S2 三场景真实CLI回放

- [x] 由已保存实物生成审定包，不生成新业务结论；真实CLI start→execute-step→Publisher安装。实际run c5ecadfb…，start491.14s、execute852.41s，零业务Provider启动。
- [x] 新进程artifact重开目录、source-map、coverage、HTML。五类真实CLI重开均通过；原九类记录逐值保持，53条增量及44见证进入正式产物。修复后网页再次由正式CLI重开，并实点三个场景，字段、单位、指标、规则及结果可见，图仍52节点／228边。
- [x] 包/来源/前像漂移在Provider前拒绝；直接反例及实际错误基线拒绝保留，持久化来源摘要和实际发布地址可核。

### S3 Luna从真实错误局部纠正

- [x] 为三场景各固定真实错误和允许变化字段，不发送Agent正确after；同源正文按依赖补齐。后继轮次只加入实际前轮错误、明确源码使用位置和更窄字段白名单。
- [x] 正式Refiner发出真实正常速度PATCH，最多每场景3轮、全程持续预算、不重跑395。R1三次启动遇到严格Schema错误；R2三份完整回答仍有局部问题；R3为最终轮，结果按实际journal统计，不追加第四轮。
- [x] 源码核语义：最终R3三份实际补丁均通过目标与原文审定；来源原数量不再解释成累计量，SUM(oper_number)未声称基本单位，当前销售退货路径未带入其他用途的三态结果。所有嵌套引文连续匹配，无第四轮。
- [x] 真实新回答进入同一审定、发布、新进程重开与绘图链；最终run fede566d…安装53条补充，其中3条实际模型纠正、50条原审定保持。新进程Reader验证完整五文件，正式HTML与交付副本字节相等；三个关系抽屉、对象属性及明细均实点通过。结构与语义仍分别记录，准入WITHHELD。

### S4 交付与迁移差异

- [x] 仅运行直接覆盖改动的测试，串行；独立只读审查关键路径。当前源码32项直接检查通过；只读审查提出的原答来源、准确位置和物理引用问题已落实，不表示32项业务语义通过。
- [x] 更新单文件业务图、详细设计、backlog和交付文档。实际新增9次启动、6份回答、3次Schema失败；最后三个完整输入0.254158／0.204135／0.274062MB，没有第四轮。已保留全部请求、原答、失败、审定与正式产物。

## Review Focus

- 审定文件正确不证明Luna能生成同样纠正；真实错误调用与回放分开验收。
- 所有新原答必须入正式日志；sourceFacets不能仍指向已证伪前像。
- 保存后的relationBindings必须由正式投影消费，重开重画不依赖实验适配。
- source-map/coverage必须登记新依据，不能只catalog持有。
- 预算沿用正式父plan身份，旧两个实验账本不冒充已原子统一。

## 验证与进度

当前源码在schema-fix-green中编译成功，32项直接检查通过，覆盖审定包、投影与实际浏览器载荷、严格PATCH Schema和新旧配置合同。实际正式发布、五种新进程重开通过，原79对象／234关系及其他旧记录全部保持；新增22量、6指标、23规则、2影响，472份source-map值中有原427份及新增45份（审定回执1、物理见证44），正式准入仍WITHHELD。

三项真实错误PATCH使用原错误前像，没有提供审定after。R1服务端拒绝后先以直接失败测试修复Schema；R2正常返回，但B仍引用累计量C、单位引文有一处不存在、规则保留了其他用途的结果。R3锁定具体赋值位置和已正确归属，仅授权实际错误字段，三份完整原答均通过具名源码核对；完整输入254158／204135／274062B，回答2616／854／1882B，实际请求与生产API预检逐字节相等。累计9次物理启动、6份完整业务回答、3份服务Schema失败；未进行第四轮。三份采用后像完全由真实补丁机械生成，50条独立审定决定不变。最终run fede566d…实际start573.35s、execute776.91s、新进程HTML重开131.91s，零新增Provider；守恒、55物理见证、483份source-map值及三关系交互均验收通过。原999份rawArtifacts在正式refinement日志中逐值保持，另加7份实际历史／纠正原答。全局存储／内存整改仍在既有Backlog范围，本次不绕过来源验证。
