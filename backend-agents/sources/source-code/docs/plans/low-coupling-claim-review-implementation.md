# 低耦合实际用法核对、真实纠正与正式验收执行计划

有限后继真实方法门：[准确错端点关系的新READ/盲CHECK](../reviews/program-located-wrong-endpoint-real-review-20261111.md)已完成两次Luna/low/fast，READ发现供应商错接，CHECK误接受，门失败。生产代码未改，未纠正/采用，不恢复本计划G5/G6。

有限后继：[程序定位已有依据的生产迁入计划](program-located-existing-claim-review-implementation.md)已按六组真实实验更新详细设计与代码差距，四个现有类已接通，17项直接检查及隔离正式发布／新JVM重开通过；真实只读核验及守恒通过，新增模型调用为零。它不替代本计划，不关闭G5/G6或恢复原运行；首批不自动纠正／采用新业务值。

> 当前执行状态：**用户已明确暂停执行，不自动恢复。** G0/G1/G2/G3/G4完成；G5/G6未完成。G1中性正式首轮→新READ/CHECK→源码表达式纠正→采用→发布→fresh Reader通过，仅一个许可操作数变化、1个pool兄弟保持（模拟Provider，真实业务调用0）。新位置／业务支持分离已通过最小真实Luna正反例及60项直接检查；采购／退货尚未完成。后继20已用20，均终态、无在途，未改历史。剩余准确调用图最低8次，最新call_62111588已授权当前起剩余最多12次；不叠加旧卡、不重置历史。两个端点的正式准备进行中，尚未派发。
>
> 执行者沿用执行计划、TDD和验证工作流；仅运行直接相关检查。原失败与原三轮保持，任何新合同、继任预算和业务采用分别验收。状态以本段及各项真实回执为准，不用旧估时或工程成功覆盖未完成门。

**目标：**先证明第二层可以核对真实组成而不是复述正确文字，再完成原目标的受保护真实纠正、独立核对、采用、发布和独立重开。

**架构：**第一版本体、当前决定和必要出处保持；在现有Material生成有限、可回取的实际用法。原Refiner、Loop、Provider、Store、采用和发布体系继续使用。原目标三轮已耗尽，既有获准追加一轮的接线作为后置独立单元，不混作呈现修改。

**技术：**现有Java17/Maven、Jackson规范Codec、JSON Schema验证器、正式Publisher/Reader；Luna/low/fast、最多6并发。原共享800及获准的本次剩余可用20后继授权分别记账，原余11不叠加；后继已登记，当前8次start／observed／finished（机制4、客户whole4），余12。根因诊断统一GPT-6.1 Sol/ultra。

**依据：**[低耦合详细设计](../modules/evidence-ontology/scoped-relation-refinement.md#当前根因复核后的低耦合设计先改变被核对对象的读法)、[已做模块推演](../reviews/low-coupling-root-diagnosis-and-design-probes-20261111.md)、[原plan](reading-responsibilities-evidence-validation-implementation.md)。这是原E3/E4及最终验收的后继子计划，不替代原五主步，不关闭父端到端计划。

## 基线、保护及不做的部分

- 原五主步保持“两步完成、三步未完成”。130项检查、两份独立Sol诊断及复查、约1秒/129MiB隔离探针均为已有证据，不重做来凑进展。
- 当前实际父结果为r6：`analysis-run:d7fa2ebee90aec7760471fefacc524911683c08521dcdebaf82007834f565dc7`，2386业务记录未被坏PATCH改写。本次从准确正式引用读取，不从HTML还原。
- 四条修复、三对采用、七条组成事实、原答/raw、来源、已接受决定、失败和历史额度保持。原4270保护索引中一项已获准历史状态变化仍单列，不能声称所有原件都与最早索引同字节。
- 不动证据采集、前端索引、JDT/MyBatis/SQL分析、首轮Schema/提示；不重跑395/407项或客户构建，不增加第三层、通用JSON Patch、SQL/代数解释器、导航调用或新运行框架。
- 不手工补客户答案，不将旧A2转换为当前PATCH，不按名称/共表合并，不修改旧摘要。未采用负例和中性夹具绝不进入正式业务目录。
- 数据门先于HTML。新Luna是否改善尚未证明；不能以地址正确、Schema合法、CHECK自报ACCEPT或模拟通过关闭业务门。

## 最少文件与职责

**当前G5验收发现的有限差集：** 四份whole CHECK的原答都已保存，但订单越界引文触发Material异常，在初始报告保存前中断整批。Material逐记录隔离，Loop提供无Provider的完整capture恢复，Runtime沿既有savedReviewRun冻结／发布／父链认证；不新增逐CHECK owner框架，不修改旧FAILED、原答、原配置或历史报告。直接反例分别覆盖坏whole／semantic引文、正确兄弟、未认证诊断不得改权、缺capture／请求漂移不能派发，以及current+saved的准确计划组合。实际新发布和新JVM重开尚未通过，不以12项模块检查替代。

以下路径均以`src/main/java/org/sourceanalysis/app/`为前缀。预计六个**已有**生产类，两个实施单元有重叠；不是再增加六个模块。

| 文件 | 呈现单元 | 追加一轮单元 | 最小职责 |
| --- | --- | --- | --- |
| `analysis/knowledge/OntologyRefinementMaterial.java` | 必改 | 保持 | 派生/回取实际用法、旧分派、共同接受检查 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 必改 | 必改 | 新语义选择冻结、实际Context准备、追加声明/门收据绑定 |
| `analysis/knowledge/OntologyReviewedComposition.java` | 必改 | 必改 | 新策略准备和回执、具名第四轮决策、采用及重开认证 |
| `runtime/modeljob/PrivateModelJobResultStore.java` | 保持 | 必改 | 原稳定身份下只追加一槽，原三轮读取不改，同共享预算锁内预占 |
| `analysis/knowledge/OntologyBusinessRefiner.java` | 保持 | 必改 | 原二参数三轮载体保持；新增受限追加载体，Provider边界核权 |
| `analysis/knowledge/OntologyRecordCorrectionLoop.java` | 保持 | 必改 | 同一授权下执行、计数、拒绝、重开均使用一致上限 |

不预改原Policy、第一层WireContract、Provider、Publisher、ArtifactReader、Canonical发布格式、Renderer或模板。实际测试如证明这些消费者拒绝新私有载荷，先列准确断点和最小设计，不修改旧版本放行，也不悄悄扩成整模块。

**已核代码依据：**Material的呈现/回取和共同review hook；Runtime约15150行的策略白名单；Composition约754行的当前准备及2206行的上限；Store约1807—1858行的三轮预占、2428—2439行的旧事件最大值匹配；Refiner约1229行构造限制及700行真实预占；Loop执行、计数、重开多处上限。行号随实施变化，按具名方法定位。

## 顺序、工时与继续门

| 步骤 | 输入与处理 | 输出和通过条件 | 有效工时 |
| --- | --- | --- | ---: |
| G0 冻结真实输入及允许差异 | 读r6当前值、原三轮、授权、原来源和共享余额；确定试验/真实任务清单 | 精确前像、权限、身份、材料、保护和调用角色表；缺项不派发 | 0.5—1小时 |
| G1 新读法及旧合同守恒 | 三个呈现接点，替换散落比较，保留原文和现有回答字段 | 真实出站、往返、旧请求和来源权限通过；不只看内部对象 | 3—5小时 |
| G2 真实负/正机制门 | 先各一次CHECK，再通过时各重复一次；不启动原目标CORRECT | 闭合负例被语义拒绝、合法正例被有边界地接受 | 0.5—1小时，模型另计 |
| G3 受保护追加一轮 | **仅G2通过后**实施五个后置接点，原三轮不改 | 合法第四槽、共享预算、拒绝/并发/失败/回放和采用重开反例通过 | 12—18小时 |
| G4 一个真实目标贯通 | 原准确库存目标，一次新CORRECT及一次独立CHECK | 按源码修对，允许叶外保持；正式采用/发布、新JVM重开 | 0.75—1.5小时，模型另计 |
| G5 其余原范围核对 | 采购、财务、退货按G0资格顺序复用/核对/必要纠正 | 每项有实际处置；已经正确不强制再改；缺证/不支持单列 | 1.5—3小时，模型另计 |
| G6 累计交付 | 从正式累计结果独立认证、导出既定HTML、对账 | 数据/来源/账本/图映射分列验收，原plan逐门更新 | 1—2小时 |

**完整条件范围约20—32有效小时，模型执行与排队另计。** 相比此前9—16小时条件估计，本次把第四轮执行、原账本兼容及采用重开五个接点完整计入，不能继续沿用呈现改动的估计。先只投入G0—G2约4—7有效小时；机制门不通过，就不投入G3的12—18小时。不是先做20小时再验证假设。

### G0：冻结与角色资格

- [x] 固定正式Java17/JAR、当前源码SHA、准确当前出版物和本次最小范围。保留当前工作树，避免将既有dirty改动算成本计划。
- [x] 从真实记录和出处冻结前像、三轮attempt/origin/终态、用户追加授权原文与SHA；确认原稳定身份，不从任务名重建新身份。
- [x] 原四范围分别标`REUSE_CURRENT`、`REVIEW_REQUIRED`、`CORRECTION_ELIGIBLE`或`BLOCKED`。问题提问不是修改权；财务当前客户终点已有真实修复，不能从旧raw认定它仍错。
- [x] 原三份库存CORRECT继续保持；没有一份是兼容完整正例，不补写行号/删越权字段制造正例。
- [x] 重新锁内核共享段。最近快照reserved757/800、observed752、inFlight0、余43只作计划基线，不冒称当前余额已重核。
- [x] 固定差异白名单：新请求/原答/运行回执；准确接受后的具名目标叶和必要类型化引用；原回答、来源、账本旧事件不允许变化。

### G1：在现有Material形成实际用法

**输入/输出合同：**输入仍为准确当前记录、实际PATCH、所选已有定义、当前回执、原文；输出仍是现有CORRECT/CHECK请求及原回答Schema。新私有选择命名为`source-compared-actual-use`，旧`reference-closed-claim-checks`及更早规则按原算法读取。新选择必须进计划/goals/请求指纹，不原地修改旧冻结。

- [x] 在`OntologyNativeIssueRepairTest`先写并观察RED：说明改变但实际用法不变；操作数改变则相应出现位置改变；重复操作数/顺序不丢；OTHER/UNKNOWN/回指/未选上下文不能被编成伪公式。
- [x] Material生成有限用法：精确出现路径、operator、有序输入、原生引用、定义SHA及必要定义；作者explanation/sourceExpression明确为待核说明。替换原平面比较，不叠第三份完整记录/源码。
- [x] 初始有限上限冻结为探针已覆盖的深度6、出现数32；超限显式`UNEXPANDED_LIMIT`，不能宣称完整。该值是呈现上限，不是业务规则。任何更大实际用例先报准确未展开位置，不递归加载全历史。
- [x] 完整认证依据留程序侧。往返由当前定义和实际PATCH重算期望呈现，拒绝调用者伪造的树、前像和引用含义；输出Schema不新增自报“角色已核”字段。
- [x] Runtime只放行新选择的准确当前模式；Composition按原Context生成必要定义/回执，不能沿旧map换标记冒充完整新准备。
- [ ] 正式普通新READ选择同一新合同：私有selector冻结／Reader重建；首次before与当前before分别认证；无旧member用本次memberBatch，有旧member必须真实prior。普通新READ此前未接marker是已证生产缺口，不仅是少一个测试；正常新READ的单MEMBER限制与saved旧答认证分别保持。
- [ ] 中性夹具走真实Context→CORRECT/CHECK实际请求→解析→共同接受→保存/重开；（分段Context、实际请求及Loop保存恢复已通过；未把分段检查称为正式发布贯通）捕获Provider真正接收的请求。合法来源表达式走原Policy及首轮LITERAL Schema，正确兄弟保持。使用已有非本系统COUNT(*)完整源码，测试Provider隔离；不伪称Luna业务验收，不额外派发客户控制。
- [x] 复验旧r6捕获请求/Schema按旧选择字节不变；错来源、陈旧值、未知选择、回执缺失/漂移分别拒绝。

**定向验证命令：**使用明确Java17和`.mvn/toolchains.local.xml`；按本次实际修改文件定向编译，再运行`mvn -o -t .mvn/toolchains.local.xml -Dtest=OntologyNativeIssueRepairTest,OntologyNativeMaterialConfigurationTest,OntologyNativeReviewMaterialTest,OntologyNativeViewMembershipTest surefire:test`。G3另只运行列出的账本/Refiner/Loop/决策及对应Runtime新增用例；命令串行，日志留本计划隔离目录。正式入口沿用已验证`bin/source-analysis --config CONFIG start --target ontology-refinement --refinement-plan PLAN --format json`及同输入`execute-step --run RUN`；独立读取/导出按已宣告的准确artifact键，不另造CLI。

**新增直接用例：**`OntologyActualUseReadbackTest`覆盖组成、叙述不变性、重复输入、opaque/回指/上限、深层引用与旧合同；不调用真实模型。

**优先复用测试：**`OntologyNativeIssueRepairTest`、`OntologyNativeMaterialConfigurationTest`、`OntologyNativeReviewMaterialTest`、`OntologyNativeViewMembershipTest`及现有小型Runtime纵切。只新增上述真实缺口，不重跑全仓。

### G2：真实Luna机制门，不消耗原目标第四轮

- [x] 使用G1的**实际生产准备/呈现与接受消费者**冻结两个隔离案例；不再只切历史map标记。
- [x] 负例以真实原件的允许第二输入换成已有且定义不变的q，形成q×q。原正确叙述保留，准确前像/引用/来源/权限通过；不采用该故意变异。它不等于“嵌套金额误作单价”全部语义已验收，后者在真实纠正门另核。
- [x] 正例使用明确标记的中性SOURCE_EXPRESSION小夹具，程序由受限PATCH生成后像；不是客户答案，不转入正式业务。全记录包含合法未知单位且不声称汇总/换算/舍入。
- [x] 预期结果、案例分类和人工判定留程序侧，不传模型；请求使用不暴露负/正标签的任务地址，重复时交错顺序。
- [x] 第一对Luna CHECK用相同模型/low/fast、同合同及真实原文，无预期标签；若任一不达标停止重复，交Sol/ultra诊断；均达标才重复一对。初始合同正常最多4次CHECK；首对实际失败后按下述根因修订，累计机制池最多6次。
- [x] 负例必须定位真实错误输入并说明其角色，不能因坏引文、越权、过期回执、额度拒绝而算语义成功。正例必须接受合法计算并保留未知，不要求未声明能力。
  发起前用清楚标记的模拟全ACCEPT通过真实共同Validator，证明两个固定案例无机械阻断；该模拟不作为语义证据。实际返回还须requestEnded且taskKey一一对应。负例结果若新增引用/回执/展开等机械问题不得通过；第二对前的人工源码核验须绑定manifest、pair、task、request及outcome摘要，不能只检查审计文件存在。
- [x] 原答、started/raw/outcome、实际指纹及预算终态全保存。由实际原文人工复核模型理由；不只检查ACCEPT/REJECT标签。
- [x] 保存可复核根因门回执，绑定新策略/实现、准确案例、实际请求/回答/原文SHA、核验作者及结论。Runtime后续认证原收据和预期结果，不接受计划自报`gatePassed=true`。

此门仅证明有限CHECK机制可行；通过后才允许启动原目标已获准的额外CORRECT。真实目标正确修复、采用和重开仍是G4的独立完成条件。

### G3：原稳定身份的“一次追加”，不是整体放开四轮

**已有缺口：**Store旧事件记录`maxAttempts:3`，旧Reader要求事件最大值等于读取参数；Refiner载体、Loop执行/计数/回放、Composition决策/采用也限制3。不能简单改数字4，不能换run/task/协议重置目标。

**有限合同：**现有私有当前计划可绑定`nativeSupplementalCorrectionAllowance`，包含准确授权引用/SHA、原source/cohort、目标原锚/原三轮历史摘要，以及G2真实门回执引用/SHA。获准目标由操作者数据提供并对当前原选择核验，不把四个业务ID或“库存”写进框架。无该字段保持原三轮。

- [x] Store新增**一个原稳定身份下的私有追加槽**及精确schema：保存round4占用、run/task/input fingerprint、原锚、原三轮历史SHA、授权和门回执SHA、原cohort。旧三份attempt/origin同字节、旧读法保持。新槽全局按原stable定位，不能按新run/授权文件重新开槽。
- [x] 原记录锁与共享预算锁内认证原三轮连续且origin完整、无未知STARTED、原锚/来源/余额匹配，再预占一次；继续同一800和原逻辑任务身份。第五轮永远拒绝。
- [x] 返回“原三轮＋追加槽”的限定原生视图；round1—3仍走原Reader，round4走新私有槽Reader，不把`maxAttempts=4`传给旧事件Reader。
- [x] Refiner保留现有`RecordCorrectionAttempt(stableIdentity,round)`三轮约束。增加原生追加专用的已认证载体/内部重载，由Store发行有限绑定并在实际Provider前核与冻结sourceMap一致；不向一般路径开放第四轮。
- [x] Loop执行、计数、有限上限、未知启动、失败、恢复和CHECK采用同一绑定。一次CORRECT只配一次独立CHECK；拒绝后仍保正确兄弟，不自动第五轮。
- [x] Composition生成/恢复第四轮goal、decision及origin认证；Runtime只在G2通过后冻结准确声明。实际接受/重开重新核原答、门、授权、前像和来源；不能凭保存的状态位认证。
- [x] 沿现有Publisher/Reader外层读取，不新增本体五文件格式。若既有外层格式确实拒绝新增私有报告形状，列准确反例后修改设计，不塞入旧合同或扩大注册表。

**必须的RED→GREEN：**合法第四轮实际预占/执行/独立CHECK/采用/重开；精确恢复新启动0；无/错/过期门、错cohort、缺origin、不连续历史、错锚/指纹拒绝；其他目标仍3；两个JVM竞争仅占一次；换计划/运行/任务/授权文件不增额；共享余额/并发耗尽仍拒绝；部分预占和未知STARTED保持占用；篡改追加回执/决定拒绝；原三轮报告仍重开。

**复用测试：**`PrivateOntologyReadingBudgetTest`、`OntologyBusinessRefinerTest`、`OntologyRecordCorrectionLoopTest`、`OntologyNativeCorrectionGoalsTest`、`OntologyNativeIssueRepairTest`及现有Runtime/生命周期正式小夹具。账本竞争测试串行于其他重型验证。


**状态边界：**G3直接工程与真实门收据认证已通过；合法第四槽的客户正式采用及新JVM贯通仍待G4，不能由上述小夹具代替。

### G4—G5：真实业务纠正及数据验收

- [ ] 先只选准确库存目标。正式CLI准备新策略/已核G2门/追加声明；认证全部来源和原3轮后，Luna生成一次CORRECT，不预写单价答案/行号/后像。
- [ ] 下一次真实CHECK读取实际PATCH合成的整条当前记录，核计算输入、粒度、条件和引用。程序并核连续引文、引用回执、许可叶及正确兄弟。
- [ ] 按源码裁决“逻辑一致、有据改进、确认回退、未解决”。仅合法实际修订采用。错引、业务错误或缺证保候选，绝不因已花额度而放行。
- [ ] 正式发布并关闭写进程；新JVM独立核当前值、raw、CHECK、接受、来源、原3轮及追加槽。先一条成立，才进入其余原范围。
- [ ] 采购、财务、退货先复用准确当前结果；已有正确结论不重改。只对确需修正且权限成立的原目标各最多一次CORRECT＋CHECK。无准确当前审阅时才启用条件READ/CHECK，纯提问不扩大修改权限。
- [ ] 返回端点/对象边界如超出既有有限合同，写具体缺口，不能借根因修复扩建类型框架或改首轮Schema。该项不算完成，但独立合法结果继续。

### G6：累计发布、独立重开、HTML及守恒

- [ ] 对非目标业务值、原角色/有序路径/重复操作数/条件逐值比较；允许差异只含已接受的具名修订和其准确引用。原四修复/三采用/七事实逐项给见证，不能用总数相同替代。
- [ ] 全部旧原答、raw、请求、原文、source map、历史决定及原额度事件核SHA；新修订保留旧值/旧依据可追溯。WITHHELD及全局语义状态不自动提升。
- [ ] 从新正式累计目录导出JSON/既定单文件HTML，新JVM校验typed引用与图映射；不得拼接旧图补新数据。
- [ ] 数据通过后才鼠标核对象属性、单据明细、关系字段/约束/条件/动作/结果。绘图/命中问题和业务错答分列；不因此重写模板。
- [ ] 交付每门结果、完整新请求/raw/CHECK/采用、差异、预算/性能、实际HTML和Backlog。父计划只在实际对应门通过后逐项更新，不宣称全部业务正确。

## G2首对实际结果后的必要根因修订（不进入G3）

Sol/ultra复核原程序receipt和本次原答：原缺引用已闭合，新的计算角色仍错；模型把两者混作同一问题。本次负例语义判别成功、合法正例成功，但原总门失败，原`allPassed=false`保留。不得仅忽略OPEN或放宽原判定。

在原Material和现有策略分派内新增`mechanically-grounded-actual-use`：准确原receipt、前像、namespace和位置通过才由程序重核原缺地址谓词；同一个knownIssueDispositions键在新CHECK Schema受计算出的const约束，Validator独立重算。依赖有效性和业务角色仍分别检查，未被程序见证的语义问题不接管。不改首轮/采集/五文件，不删除旧键，不覆盖旧原答。

新增测试先RED→GREEN：合法来源表达式且有真实形状的原缺引用receipt；q×q闭合仍语义拒绝；未改缺引用；目标receipt/选中定义SHA或namespace不足；已存在但依赖坏；其它语义问题保持；const矛盾拒绝；原两种策略请求守恒。先完成模块上下游探针，再冻结新研究请求，旧第一对及其未发第二对不改。

该根因修正预计增加1—2有效小时及最多4次新CHECK。累计机制池最多6、整体角色上限20，仍受原800共享实际余量（首对后reserved759/observed754/inFlight0、余41）约束；不改原目标三轮或启用G3。此必要追加依据用户已授权的“根因修复后的最小必要验证”，不因小字段或展示反复调用。新合同两对现已通过；可进入G3，但真实CORRECT、采用和重开仍未完成。若后续新机制失败仍先Sol，不扩大上游。

## 真实调用与历史额度预算

| 池 | 准确角色及触发 | 最大新增启动 |
| --- | --- | ---: |
| 机制池 | 旧合同首对2保留失败；根因新合同负/正各最多2，首次失败不重复 | 6 |
| 具名纠正池 | 原四个目标各最多一次已批准追加CORRECT＋一次独立CHECK；其中真实库存先做 | 8 |
| 条件重核池 | 其余原三个目标仅在当前前像变化/准确审阅不足时READ＋CHECK，不生成PATCH，不借此重置CORRECT | 6 |
| 合计 | 确定/按需角色上限，不是必须花完的次数 | **20** |

原最薄路径为6次；现已发生旧合同首对2次失败总门，新根因合同4次通过后再真实CORRECT/CHECK，当前最薄累计8次。其余目标已有正确结果时可零调用复用。覆盖全部确需纠正的原四目标当前最多14次；加满条件重核池才到20次。机制正例是中性fixture CHECK，不是偷偷追加原目标CORRECT。

全部Luna/low/fast，沿原共享800，最多6并发；初始机制第一对并发最多2，后续真实纠正逐目标进行以保依赖。当前静态余43看似足够，实际以派发前原Store锁内认证为准。失败启动也计入20及800；无自动重发额度，未知STARTED禁重发。首轮新阅读预算0。Sol诊断按用户另行授权单列，不冒充Luna业务回答或重置业务账本。

若出现新重要根因，先由Sol/ultra诊断、按证据调整设计和影响差集；不因小字段/显示修改不断追加。不得因未用满预算继续耗尽已满的稳定目标。

## 上下文、内存与来源验收

- **内容：**原文、用途、实参、条件、当前业务定义逐值保持；新用法只替换原比较。现有Schema字段不增加，额外回执/授权均留程序侧。
- **上下文：**分别报告完整可见请求、Schema、正文、定义、组织信息和提示字节。以r6同源请求为配对参照；不得增加正文或全历史。若新表示使完整可见请求增长超过5%，作为工程复核门暂停真实派发，定位是必要展开还是重复；不是业务容量常数，不靠截断凑门。
- **程序：**不加堆、不缓存祖先大树，不为核对一条逐条重开；同次认证复用，新JVM重新认证。真实数据使用既有4GiB堆。不能用约129MiB模块探针声称整链只需该内存。
- **性能：**准备、执行、发布、独立读取逐段记录墙钟、RSS、读取字节和旧链恢复次数；仅从准确同操作配对判断回退，不许减少验源。真实流程不得OOM或新增整批manifest/祖先物化；无配对基线的部分不承诺降幅。
- **原件：**原3轮/3+1、旧原答和来源不可重写；仅新增授权绑定/追加槽/新请求结果及准确接受的修订。所有额外读取和失败诊断单列。

## 正式Java进程安排

不按记录重复起大进程。机制试验复用有界材料和正式Refiner；原合同失败首对1个、新根因合同两对2个，当前累计最多3个小进程；这是隔离研究，不发布负例/中性夹具。

真实第一目标正常安排3个进程：准备、执行并发布、独立重开。其余原目标采用一次累计准备/执行发布/最终重开导出，再3个进程。**正常真实数据最多6个Java进程**，每个职责明确；若其余无须变更，后3个可跳过，HTML并入第一目标独立重开。轻量查询/直接测试单列，不偷偷按每条关系重跑。

## 完成与停止规则

机制门通过不等于客户纠正通过；追加额度测试通过不等于新Luna答案正确；正式发布不等于全量语义通过。所有三层必须分别留证。

任何缺源、缺权限、未知启动、历史漂移、闭合负例仍被接受、合法正例被误拒、真实修订超许可或额外轮次耗尽，停止受影响分支并交Sol/ultra核查；继续独立守恒和交付，不扩大上游或制造成功状态。

本计划当前为**执行中**。G0、G2、G3、G4已通过各自有限门；G1尚余中性正式发布纵切。最新ecf6625a正式目录经新JVM核验，五节点effective、金额9ff保持，2381个非目标完整记录与r6同。下节保留原D0—D5失败与修复依据。D1—D3的193项直接检查包括准确Context依赖授权正例、summary有限权限、Schema/Validator同谓词、五节点有效闭包和原子接受不足的反例。采购、退货已完成下节8次READ／CHECK，仍未完成必要纠正；财务当前正确值保持而端点资格未闭合。G5—G6仍未关闭。
## G4后置数据门：经批准的当前五节点闭包（保留原阶段状态）

G4修订ADOPTED/发布/独立重开及五节点有效成员门现已通过；以下保留达到该门的步骤与历史失败。详细因果和选择见详细设计“已采用修订的有效闭包”。先修数据消费者，不修改HTML。用户已先批准两依赖（call_620965ab961141bbbe96792c33746330），后批准完整五节点（call_65ed3a493d7048e6b16558bf4047c1e5）；四条依赖均已核3/3、终态已知，不再逐个扩目标。

| 子门 | 内容 | 文件与验收 | 工时 |
| --- | --- | --- | ---: |
| D0 | 核完整闭包、四依赖原锚/三轮/终态/当前值、两次范围授权 | 零模型，5节点/7出现边/0未解析；四目标均3/3且终态已知。已通过 | 0.5小时 |
| D1 | 新显式revisionClosure选择及依赖授权交集，当前机械诊断重绑 | Runtime/Composition；旧声明不变，闭包外/缺上下文/错SHA拒绝，合法依赖能生成准确受保护goal | 1—2小时 |
| D2 | 有限summary策略及准确谓词闭合 | 追加已有Policy，Material/Composition；锁正确数量/阶段/owner，原Schema不改，COMPLETE缺阶段仍拒绝 | 1.5—2.5小时 |
| D3 | 父替换、whole接受与严格依赖闭合 | Composition；正例、相邻路径、错/拒绝whole、旧字节及依赖未审反例；五节点都合法时指标才effective | 1—2小时 |
| D4 | 四依赖实际CORRECT/CHECK、一次发布、独立重开 | 原800内最多8新Luna；准确接受才采用，缺证保边界，旧库存9ff修复及全部其他业务值保持 | 1—2小时，模型另计 |

剩余四依赖均有旧KEEP/独立REJECT及准确原件；优先实际纠正与whole CHECK，不制造重复READ。确需新READ时单列真实原因和角色，不改本轮三轮历史。原计划角色池20重新分配：机制6、已发生stock2、四依赖最多8、采购/退货最多4、财务复用0，总计最多20；条件重核池不再预占。真正需额外角色仍先根因证据与原800余额，不能自动重发已耗尽目标。

D4通过后再恢复G5模型派发。已准备的其余业务run保持QUEUED，不称已执行、不隐式启动。G6累计交付保持，不以这一数据子门代替原剩余义务。

## D4真实结果后的共同职责修复：D5（原状态保留）

D4已实跑8次并FINISHED；数量/维度whole ACCEPT，两个owner未采用，数据门未关闭。117份源码完整；Sol/ultra已核到空回读适用性与统一核对职责冲突。先修共同机制，不追改明细名称等连带字段，不重发CORRECT。

- D5a：Material/Runtime/Composition接新显式record-specific策略，程序声明准确后像支持的结构路径；旧策略及已冻请求字节保持。零模型正/负及公式回归（约1—2有效小时）。
- D5b：先真实2次CHECK职责门：合法无公式实体应接受、闭合错误公式仍拒绝；门失败先Sol，不派owner新核对。所有请求/raw保存，不将控制夹具采用进客户目录（模型另计）。
- D5c：当前Context及Runtime接准确保存CORRECT核对绑定和跨run认证，复用已有Refiner/采用/发布/Reader；旧候选、当前before、11字段、policy、真实依赖、原第四槽保护。用scripted Provider核合法采用、wrong before/source/owner/dependency拒绝，独立重开复算。预计3—5有效小时，确需发布格式扩大时先报告，不能绕认证。
- D5d：仅两个owner保存提案各新CHECK1次；从D4正式父前向累计采用并发布，后继fresh JVM验证。数量、维度及库存9ff完整值保持，原3+1及旧CHECK不改。通过后继续G5，不提前做HTML（约1—2有效小时，模型另计）。

当前角色上限按根因修复必要追加为24：原机制6+库存2+四依赖8+新职责门2+两个owner重CHECK2+采购/退货4。共享800总上限不变，启动前须核实际余量；并非所有角色必用。新CHECK不占原纠正第五轮。全部Luna/low/fast，诊断Sol/ultra单列。本节是原D4失败后的必要根因修复，不覆盖原D0—D4/G5—G6未完成事实。

### D5e：真实条件误读后的原合同闭合（不是业务补条件）

两个保存候选的新CHECK均真实完成，正式发布d703896…：仓库ACCEPT，明细仅以/conditions为空与SQL过滤未枚举为由REJECT，原3+1保持。原断言合同和实发LOCAL Schema已被Sol核实，不支持这项完整性义务。先新显式schema-scoped策略发送有限原合同语义，旧模式不变；保存候选分支按冻结策略准备。直接正/负反例与旧请求守恒后，真实2CHECK最小门（合法空追加条件、显式虚称无过滤）通过才对同一保存明细提案新CHECK1次。预计1—2有效小时，真实运行另计。原库存/数量/维度/仓库保持，绝不以追加第五CORRECT或手补conditions解决核对误读。

实际门：第一对中负例精确拒绝虚称无过滤，正控因来源只含SQL且缺原Entity必需字段未通过；不计作合法实体正例。冻结生产策略，仅补中性UI／Controller／SQL及原Entity字段，先用真实首轮Entity叶Schema预核，再追加一次正控CHECK，实际ACCEPT且remainingIssues为空。完整正控与原失败均保留。201项直接检查通过。该门只允许对原保存明细候选做一次新的独立CHECK；不生成第五次CORRECT，不重复数量、维度或仓库核对。 正式新准备首次被CONFIGURATION_INVALID阻断（0新启动、无新运行），尚不能调用明细CHECK。先用原官方产物取得私有精确cause，再补经发布Reader的孙代续接反例；一代保存候选参数测试不能替代此门。失败和诊断进程单独计量，不改原捕获件或旧身份。

当前累计已发生23次Luna：原机制6、库存2、四依赖8、适用性门2、两个保存候选核对2、本条件合同门3。接下来仅明细保存候选CHECK1次、采购CORRECT/CHECK最多2次；退货最多2次仍以表达能力与原历史通过为前提，不能先派不可能回答的请求。当前必要角色上界28，不是重开预算或自动重试许可，全部仍扣原800及各目标原历史。完整首轮目录中存在其他用途的出库头候选，不能仅因本地菜单缺项就认定全体材料缺类型；准确用途／来源／当前决定及有限复用能力先由Sol核清，不按名称迁移。

### G5完整依赖预核：不能只算关系PATCH

现已对正式r9和原第三轮CORRECT/CHECK核清：采购修正后真正必要闭包为关系及两个准确端点，共3节点；错误Supplier不是修正后必要依赖。两个端点都仅是context、未获独立审阅且有原引文问题，所以关系PATCH获接受也不能直接成为effective。只读物理源码比较分别发现4槽、7槽连续引用问题；此数尚须正式currentValidator确认，不当成已执行修复。

退货完整首轮目录已有一个与原选择器同一物理调用、pageContext和四实参的来源单据候选；它不是按名称拼接的答案，但仍只有candidate且有两处错引，不能直接放入菜单即宣布正确。原已采用sales_return_document及5个owner绑定保持，不需重造它。

新增这3个准确依赖已收到call_d09a…集中授权；仅按本节后续18角色上界准备，仍需直接测试和正式门。原四目标／库存五节点许可不代入新目标。预计角色仅作冻结前上界：3目标READ/CHECK最多6、必要CORRECT/CHECK最多6、两原关系最多4，共16；若需更多或实际原余额不足须集中报告。原800和稳定历史不重置。

已核可达性缺口：当前context-only记录无MEMBER_REVIEW owner；currentRecords要求既有prior；selected追加被parent.containsAll拒绝；continueUnreviewedScopes会展开全部未审，不得采用。后续须先在现有正式Scope／Material／Loop中推演有限owner交接和准确只读端点菜单，不能改成全量未审、放宽依赖门或手补语义。没有证据要求改采集或首轮Schema。诊断实物：`.workspace/low-coupling-actual-use-implementation-20261111/other-business-complete-preflight.json`。

### D5f：已核来源身份缺陷的正式恢复（零新增模型）

私有精确诊断334.853秒、RSS4247396352B，定位Reader2326的upstream拒绝；实际比对已确认新saved-CHECK分支误用joint source配置。保持该拒绝，不能直接改旧r9发布或继续以它为父。

- [x] Runtime早分支复用现有openPreparedNativeReviews，并用当前run真实配置发布；真实base/current不同的正式反例已通过新发布及freshReader。
- [x] 有限私有声明认证已保存R9 CHECK，Runtime核真实owner配置，Composition核原CORRECT／完全相同CHECK请求／raw／共享start，纯恢复不构造或调用Provider。
- [x] 报告只计新run新任务；真实R9任务owner及配置留有明确出处。错配置／raw／策略／假新owner任务直接反例拒绝，55项相关及全202项直接检查通过。
- [x] 从最后合法r8前向累计恢复，两原CHECK仅认证，零启动发布为新run0f280d4f；旧r9坏receipt保持，不升级其状态。
- [x] 新JVM重开恢复结果已通过，derivedView／2386业务记录等原r9，来源配置正确且0新启动；下一代detail真实CHECK、发布及freshReader均已通过。ecf6625a读取474.881秒、RSS4101550080B、0派发，五节点均effective。累计账本完整最终复核仍待G6。

预计增加1—2有效小时及恢复准备／执行／独立读取三个零模型正式进程，均单列计量。不会把这段称为新的业务识别或用回放代替尚未发生的detail新核对。原G5三依赖范围现已获准（call_d09a17e47d8d48e58912a76204aaedbb），先模块推演、再薄接有限owner和准确菜单；其保守预算须增加原退货当前READ/CHECK2次，总18，连detail1共19，仍仅在原800真实余额内。

### G5获准三依赖的执行差集（保留原目标和失败）

授权已收到，仅三准确依赖。先按详细设计的有限owner与SOURCE_SELECTION对应做模块I/O推演，生产最多追加Handoff一个已有职责；不新增阅读框架、Model协议或首轮Schema。

| 子步 | 修改／输入输出 | 验收 | 暂估有效工时 |
| --- | --- | --- | ---: |
| 有限owner推演和实现 | Runtime／Composition；父当前值、精确差集、Planner owner→保留父94项职责并只追加3项，本次仅四个获准问位READ | 新无prior合法正例可读／采用；旧member按前像替换；未选不读、旧状态不变 | 1.5—3小时 |
| 跨scope源对应和菜单推演 | Handoff／Composition；原capture两个选择点→有限来源证明及只读context | 原始位置／页SHA／有序实参一致才交接；同名不证明，错alias／Source拒绝 | 1—2小时 |
| 正式新READ/CHECK | 最新合法累计父→三个新owner及原退货重核，一次批次 | 最多8新启动；独立诊断给准确字段，不能从旧文字猜权限 | 0.5小时＋模型／Java |
| 有条件有限修正 | 当前诊断／现有普通和追加历史→三依赖及两原关系 | 最多10新启动；逐条核允许差异／正确兄弟，不能强行凑有效 | 0.5—1小时＋模型／Java |
| 累计数据、发布重开和守恒 | 新正式目录／全部原答／旧成果→差异与实际HTML | 分开旧4/3/7保存与新业务结论；数据先过门 | 1—2小时 |

本差集使原先“采购一次关系PATCH、退货菜单直接够用”的估计失效；不再据此承诺0.5—1小时完成采购。新增范围及时间单列，不覆盖原状态。新启动上界18，加detail1共19，以派发前原800实际余额为准；共享起点失败也计账，未知STARTED不重发。

### 财务复用的准确边界

已正确的收款—客户关系值继续零调用保持，不把它重新写成账户；当前正式图的两个端点尚无完整独立资格，因此该关系仍不在effective集合。此项是未验收／依赖未闭合，不据此认定关系字段又错。新获准三依赖只涵盖采购两端及退货来源候选，不静默纳入这两个财务对象。最终分别报告“正确值保持”和“完整业务图资格”，不把前者代替后者。实核清单：`.workspace/low-coupling-actual-use-implementation-20261111/finance-reuse-membership-boundary.json`。


### G5零模型与正式准备门的当前结果

- [x] 精确授权并集与逐父子校验；新member不伪造prior，原return按准确旧member前像替换。
- [x] 父94项审阅责任保留，有限合并新增3项；问位另按三新增与原return四项收窄，MEMBER_REVIEW之外不授权。
- [x] 中性跨任务来源／页版本／有序参数与scope正反例；实际CORRECT及CHECK保留各自独占源体，未审候选不进入新端点菜单。
- [x] 旧CLOSED过滤保持；只有新精确bridge或显式`nativeContextSourceProjection=included-task-aliases`改变来源投影。原四份冻结CHECK字节守恒，212项直接检查通过。
- [x] 正式START已通过：ee8eeb7c…，291.561秒、RSS4082671616B、4GiB堆；selected7、当前角色4、scope7。准备不启动模型。
- [x] 本批8次真实READ／CHECK及首次累计发布已完成，结论与合同缺口见下节。
- [ ] 必要CORRECT／CHECK、最后累计发布与新JVM读取未完成，不以READ完成代替。

后继原关系纠正必须继续显式绑定准确`nativeEndpointContext`并重算候选当前revision／effective资格；采购等已有context的完整来源选择用新投影字段，不改旧配方。原800账本派发前实核781reserved／776observed／0inFlight。旧五个真实库存CORRECT的included task只有同一个52c27…、117 units，Sol未发现它们受此次新源码传递分支影响；这不是全体旧CLOSED兼容证明。


### G5真实READ结果门：未通过的共同合同接线

8次Luna真实READ／CHECK已FINISHED并正式发布ee8eeb7c…：347.344秒、RSS3870085120B，0CORRECT。三新owner均未effective；不得据执行成功称业务已修好。完整当前值仍保持，库存五节点不回退。实际请求、原答及位置见该目录`actual-reading-call-report.json`、`member-handoff-probe.json`。

Sol/ultra已定位MEMBER多项Schema／唯一消费者不一致、普通CHECK缺当前整记录核对、/definition包装路径、修正后仍被旧duplicate阻断，以及订单uniqueness有限Policy缺口。按详细设计新节先处理共同合同，暂停连带字段纠正；不加提示词或重做采集。

| 补门 | 最小位置与输入输出 | 继续标准 | 暂估有效工时 |
| --- | --- | --- | ---: |
| 实际I/O推演 | 原READ／CHECK／准确当前值→Material／diagnostic／membership模块 | 复现旧拒绝、确认新whole无需PATCH，精确源与字段不变；不能用模拟业务后像 | 0.5—1小时 |
| 当前MEMBER whole CHECK | Material、Composition、Runtime；沿原saved READ认证接新CHECK | 正／负、来源／前像漂移及诊断有效≠整记录采用；旧请求不变 | 2—4小时 |
| 有限纠正及后继资格 | 原Loop／Composition；条件性Policy身份状态 | 只认证准确路径，whole ACCEPT才解除同批旧多项；异批仍拒绝 | 1—2小时 |
| 真实有限验证与交付 | 原账本、角色图、旧READ、实际新CHECK→纠正／采用／发布／重开 | 预算／权限通过才派发，来源及库存五节点守恒，数据先于HTML | 1—2小时＋真实调用／Java |

新门不覆盖原G5未完成状态。原800可用11，当前保守最低后继12且尚无失败／机制控制余量；不能把原“余2—4小时”继续当完整门的保证。先完成零模型推演，按实际角色图集中处理预算及能力前置，不预先搭新预算框架或继续盲发。


#### G5新根因门的授权与执行顺序

追加授权已收到call_b4c68d8d9a024b86ad1ca93aca4c2c1d，仅补本次剩余可用20，旧余11不重复加；旧3／3＋1、原cohort事件保持。先零模型实现现有后继预算和source／dispatch分离，实际bind／seal仍在工程门后。

1. 当前MEMBER完整投影与多问位固定Schema：从真实旧CHECK隔离输入证实旧Material拒绝非PATCH当前记录（已实跑，原CHECK字节完全重建，return before SHA3b9a…）。补合法／负例，保原READ／CHECK及全部source；不修改业务值。
2. 保存MEMBER READ新CHECK的当前认证及诊断接线：精确source owner／before／typed依赖，whole拒绝与诊断效力分开。normal新READ的一问一summary在Schema执行，旧多项仍按旧Schema认证。正式发布／重开需要同一前向推导。
3. 复用现有单后继budget，保留旧事件、sealed余额和global stable历史；继任第四槽历史ledger与实际派发ledger分别认证。并发／错源／未知STARTED直接测试，禁止独立新池重置。
4. 真实中性新READ＋独立whole CHECK合法门，以及已闭合的错误组成控制例新READ＋CHECK门；后者不得靠已知错引或权限失败算业务语义拒绝。实际订单／退货的当前whole CHECK随后分别取得真实字段诊断。通过后再核实际退货当前whole，按准确字段生成后续权限。
5. 先闭三owner，字段recipe仅在有准确诊断时签发；whole接受且effective后，重新准备两原关系，重算精准来源和菜单。最后一次累计重开／HTML和全部守恒。任何缺证仍保明确边界，不自动抹去候选凑完成。

共同合同与预算接线预计新增5—8有效小时，有限真实后继核对／交付另1—2小时及模型／Java执行。该更新由实际8调用的root证据引起，不是原估计偷偷缩放；已过G4与历史保护门保持，不把新工程未完成写成业务通过。

#### 当前整记录合同与后继预算的零模型验收

- [x] 正常新READ每问一summary；旧多项READ按旧合同认证。currentRecords只定位当前定义，不重复源码或定义正文。整记录拒绝保留准确诊断，引用和补文授权保护有直接反例。
- [x] 真实Refiner／Loop接口中，旧READ用历史预算认证，新whole CHECK用直接后继派发；Context按原答、来源、前像重开。中性scripted验证通过，不称新的Luna业务修复。
- [x] 两个根因反例先失败再通过：新whole诊断实际生成有限CORRECT；最新同SHA拒绝阻断较早ACCEPT。旧候选和回执不删除。
- [x] 后继预算保持原三轮和全局唯一第四槽。allowance仍属历史段，slot记真实child；父快照与fresh消费者同谓词，sealed段不再追加迟到终态事件。
- [x] Runtime区分已授权后继总20槽与本次run的2槽，旧余11不叠加。真实Store尚未bind／seal。
- [x] 合并239项直接回归通过，正式JAR为c656edfa…；旧四份CHECK请求逐字节保持。
- [x] 最小真实Luna新READ／独立CHECK正反例通过有限源码门：数量重复代替单价被准确定位，合法Team对象通过；实际4次均终态。负例附带金额说明判断属歧义／过审，不授客户改权。
- [ ] 订单、退货真实当前whole核对、必要依赖及关系纠正、采用、发布和独立重开。

此门仍属G5；G1和G6原未完成义务保持。当前本计划真实Luna启动为36，后继20已用4，原800的789占位／784观察及三轮历史不变。两问位正式准备82d0a…通过（317.991秒、RSS4273025024B、0调用），保持QUEUED不执行；按同一合同另准备原四问位的四CHECK，条件角色上界18，均扣同一后继20。修改延续Material、Composition、Runtime和现有Store四个职责，没有改变采集、首轮Schema或展示模板。

### 引文字面事实共同门（G5，先于剩余真实纠正）

按详细设计的`citation-grounded-actual-use`最小分支实施，不改采集/首轮Schema。先直接反例与真实保存输入探针，再最小真实正反核对。真实订单已正确的CORRECT可按原保存候选入口重新独立CHECK，不能手工采用；出库只重做实际错误的引用纠正，后续采购/退货继续原稳定目标和受保护追加历史。旧请求与误拒raw均保持。预计共同门2—4小时、剩余业务闭环2—4小时、最终重开与守恒1—2小时；随实际门更新，不能凭回答已落盘关闭任务。

真实引用职责反例门已通过：`citation-business-negative-canonical/report.json`一份新的Luna/low/fast CHECK，准确将已核引文标RESOLVED，同时按SQL/UI的enabled=1拒绝错误“无过滤”meaning并定位`/meaning`，未采用到客户结果。Child20累计15/15/15，剩5；先前控制封存不重用调用身份。G1新正式中性READ/CHECK已发布4e4b4538…，正确实体生效、缺失引用指标仍候选；其SOURCE_EXPRESSION纠正纵切正在验证。模拟工程结果与上述真实Luna结果分开报告。

G1工程正式纵切现已完成，实物为`formal-neutral-source-expression/formal-closure-gate.json`。首次before没有prior，保留该次memberBatch；准确缺失引用经现有SOURCE_EXPRESSION政策修复，独立CHECK与采用后仍保留原ISSUE历史。新JVM正式CLI/Reader重建并由原消费者导出有效/候选HTML，259084288B RSS、2.271秒。先前2个pool成员仅目标操作数变化，1个pool兄弟全值不变；同一隔离授权段贯穿，无客户调用。此结果不替代G5真实Luna正例与采购／退货门。

#### 正例传输阻断的最小因果对照

两个相同新合同CHECK均完整计账并终态失败（`e24b6229…`、`2cd41b20…`）：`max_output_tokens`且无结构化回答，不等于业务REJECT。不得第三次原样重试。Sol/ultra复核排除本地1MB返回门和“Schema没有合法解”；旧A与新B的源码、完整后像和实际提案相同，Schema均深度10、646项unit枚举同字节。新B增加机械事实及有限常量，尚不能据此宣布远端失败根因。

只新增一次完整旧C4合同A的实际传输控制：旧提示／输入／Schema逐字节重建、当前相同Luna/low/fast、新物理run扣当前后继预算，不采用、不替换当前目录、不增纠正轮次。A有合法JSON只证明当前环境能承接旧合同，不能单独归因某个字段；A同样无回答则不能归罪新引文机制。保留所有失败、调用和未知远端限制，不改采集、证据内容、Provider参数或HTML。先零模型断言完全相同再发起一次。

对照已实际通过传输及旧完整Schema；当前后继20为18已终态、余2。Luna拒绝理由是behavior引用只覆盖分类而未支持完整保存主张。独立只读源码核对确认既有实发菜单已含保存头和明细链；这是选取依据不足，不是上游缺源码。原order依赖只用过普通CORRECT round1，后继CHECK和对照不增加轮次；下一普通round2仍合法。先处理字面连续性与业务支持的共同职责缺口，再用原菜单纠正，不扩采集、不将此控制回答直接采用。

有限接线清单：Material保旧策略，新增位置／支持分离策略与raw认证后的派生消费函数；Loop在认证后读派生状态；Composition在采用及重建时同函数，保存分项程序来源；Runtime只接现有准确策略选择。先直接反例RED→GREEN、真实旧请求守恒及实际消费者I/O推演，预计1—2有效小时；再真实正反门，不通过先Sol诊断，不展开采购／退货业务派发。新代码不改变远端输出参数，不能宣称修好了尚未定因的incomplete。

位置／支持分离门已通过：60项定向检查包含准确程序见证、raw保持、保存CHECK合法采用／拒绝、跨后继第四槽及错误链；最小真实Luna正例ACCEPT、无过滤假主张负例REJECT并定位meaning。真实采购A的隔离I/O推演保留其业务拒绝，源码／提案／后像不变，输入720287B（原717948B），不生成客户后像。新策略是否能承接真实大包仍待采购实际运行；不能由中性正反例提前关闭业务门。旧四份冻结请求保持原字节。

后续执行收窄为两批：两个独立端点同一正式准备／执行、最多4次；二者有效后，两条原关系同一正式准备／执行、最多4次；最后一次新JVM认证并导出。不按记录启动大进程，不复制旧图。额外4次只作必要核对／合法剩余普通轮次余量，不允许原受保护第四槽变第五槽。原20已全部使用后，须有准确追加授权才绑定后继及派发，余额不重复加入。预算工程接线不是授权。

#### Latest scope steering: data correctness before presentation

The user's latest instruction removes HTML work from the current repair stage. Validate the four business outcomes against formal JSON, actual raw replies and source first. No Renderer/HTML changes or exports while these business gates remain open. Prior HTML artifacts and the parent plan history stay preserved. Owner batch START a45eddfb passed735.106s/RSS3635683328B,zero model starts. A read-only jcmd attach attempt caused a diagnostic thread dump in the CLI stdout; preserve original stdout, extract its single complete command-result JSON to a separate start-result.json and cross-check the persisted QUEUED run. This is operational recovery only, no production JSON contract relaxation or business data edit.

#### User-requested pause

Execution is paused by explicit user instruction; this plan and the parent plan are not complete. Current data acceptance remains one complete business outcome (stock amount), one partial (finance), and two unresolved (procurement and return). Current run/process, actual new12 budget events and unchanged lifecycle are recorded in `.workspace/low-coupling-actual-use-implementation-20261111/user-stop-checkpoint.json`. No additional model dispatch, code changes or HTML work are authorized during the pause.
