# 第二轮恢复本体精确识别：职责订正与通用薄设计

当前生产已支持对选定的单用途首轮任务重新精读，使用 `ontology-source-scope-independent-reading`。采购 U110 和库存 U10 已分别用正式 CLI 完成两次新的 Sol／ultra 正常速度阅读、候选保存及新 JVM 重开。所核的关键遗漏在这两个用途得到补识别，候选均为 `NOT_APPLIED`。实际使用策略、端到端推导和适用边界见第11节。第9、10节保留早期迁入和 Luna 复验的空答、错端点及版本边界。全范围精读、业务采用和父计划原状态保持。

12 月 9 日一键实跑后的整改设计见[第 18 节](#source-identity-and-precise-reading-remediation)。来源身份随材料传递和一键接入指定用途精读是待验收的生产方案。已有共同查询、同源补文和聚焦入口按各自的已验范围复用。

## 1．为什么要改：识别、核对、采用不是同一个动作

原两层目标是：第一轮把源码和具体用途变成局部业务候选；第二轮结合这些候选与必要原文，形成更精确的本体、关系和约束，并能发现之前没有表达出来的内容。两轮均由模型判断业务；程序不保证模型一定正确。

清理过度耦合时，应撤掉程序专用公式/实体校验、强迫ACCEPT和自动语义修法，不能连带撤掉模型的新识别能力。**不自动采用，只表示不把新答直接当作已证正确、覆盖旧有效结果；不表示Luna只能对旧记录作评论。** 候选可以正式生成、保存、查询，且仍未获业务采用。

本次偏离已经写在清理设计里，不是Java执行时偶然漏了一个字段：

| 位置 | 可核事实 |
| --- | --- |
| layered-architecture.md:25、66—71 | 原第二层是统一、业务重建、核对与补充；不是纯画图或去重，不要求每张表都是实体 |
| scoped-relation-refinement.md:937 | 新业务对象超出首版自动采用范围，但保存准确候选及原因；不是禁止发现候选 |
| reading-driven-output-design.md原§3/§5；清理计划任务4 | 普通第二轮被定义成支持/矛盾/未知的只读意见，只有实际已有记录问题 |
| source-to-final-all-record-review.md | 将选择范围扩成全部已有记录，未扩成所有源码用途或完整本体重识别 |
| Composition:861、868—889 | 从已有record分组和出题；空任务不形成记录核对目标 |
| Material:962—993 | records/questions必须非空，输出只含固定questionAnswers及结论/理由/限制 |
| Composition:2605—2609 | 普通只读路线保留nativeBefore，只挂意见，不建立二轮新候选本体 |

Git提交8f86c69的原两层页23行、scoped页690行保有广义职责及“保存新候选、限制自动采用”的文字。阅读驱动设计等文件未跟踪，不能编造精确首次改写时间。上一次17日真实端到端的计划也已经是READ_CHECK_ONLY/ALL_MODEL_RECORDS；不是本次引文/紧凑材料/原编号三项整改才收窄。

完整Sol/ultra诊断与三份真实plan证据：[职责偏离报告](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/second-reading-responsibility-audit-20261117/design-drift-sol.md)、[root复核旧新计划](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/second-reading-responsibility-audit-20261117/root-old-new-plan-verification.json)。

## 2．首轮究竟发生了什么

本轮不是把旧raw拿来换一种导出：用户批准从源码新冻结、新采集、所有模型重新阅读。旧原件不变，不代表新调用一定复现旧答。首轮还使用了明确的新literal说明、准确新编号及不同正文排列；不能说可见输入从头到尾逐字没变。

| 首轮输出计数 | 上一次17日 | 本次最终批 |
| --- | ---: | ---: |
| 任务 | 75 | 76 |
| 非空/空任务 | 48 / 27 | 48 / 28 |
| 全部十类记录 | 639 | 608 |
| 实体 | 118 | 117 |
| 关系 | 110 | 81 |
| 属性 | 91 | 95 |
| 度量 / 指标 | 91 / 11 | 85 / 11 |

全部少31条，约4.85%，不是程序删除31条，也不能据计数算准确率。局部阅读记录总数反而396→412；跨用途关系阅读83→41，说明主要数量变化不在所有LOCAL一齐减少。采购这个用途10→0、库存这个用途20→10是具体局部缺项，不代表整个608目录不存在商品或明细。

现成同请求重复还已证明：本轮初批和最终批完整快照/请求/登记配置相等，采购14→0、库存15→10（初批不是16）。两次库存都没有完整头→明细→商品链；采购初批亦有出处错误，不能当全部正确答案。该证据能证明模型返回覆盖不同，不能证明黑箱采样、某611字节说明或排列是唯一成因，也不能证明新呈现不影响遗漏概率。

[完整首轮对照](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/second-reading-responsibility-audit-20261117/first-comparison-sol.md)、[两final直接计数](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/second-reading-responsibility-audit-20261117/root-final-count-verification.json)、[同请求原答核验](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/omission-root-cause-diagnosis-20261117/root-final-verification.json)。

## 3．两轮分别负责什么

| 阶段 | 模型输入 | 模型职责 | 程序职责与输出 |
| --- | --- | --- | --- |
| 材料整理 | 冻结源码、页面请求、调用、实参、SQL、真实缺口 | 不让模型预造业务答案 | 精确选择/共享/定位；输出可读材料及出处，不根据名称强定对象 |
| 第一轮：局部初识别 | 一个实际用途及必要调用链 | 识别局部对象、关系、条件、规则、维度、量和指标；允许未知、漏项和错误 | 保存完整原答，做基本结构与真实引用/出处检查；不强制预定实体/公式 |
| 第二轮：本体精读与再识别 | 该业务范围完整首轮结果（包括空答及限制）、必要原文和有明确身份的相关用途 | 重新理解范围，保留、细化或提出不同候选；可以发现新对象、关系及约束；不能只给旧项打分 | 准确组织同范围材料、两次独立调用、保存候选及出处，不替模型补业务内容或裁定同异 |
| 采用/结果使用 | 有来源的候选及明确决定 | 模型意见可供参考，也可能错误 | 候选正式保存不等于业务采用；不自动覆盖旧有效结果，不把两答相同宣称正确 |

本轮已证采购和库存关键源码没有丢，故**先恢复第二轮被收窄的职责，不先改采集、首轮Schema或加首轮语义校验**。如以后实际证明首轮材料缺文/串用，应在对应材料接点修复，不能指望二层凭空补证。首轮模型误读本身不自动成为新程序功能需求。

第二轮可能补出首轮漏项，但没有必然保证；两次独立阅读也可能共同遗漏。工程必须提供候选表达与保存能力，不能靠程序要求某几个指定实体出现来伪造成功。

## 4．最薄方案选择

不采用两个替代办法：只让reason自由文本提到遗漏，却不形成可消费本体候选，仍不是精确识别；恢复旧复杂自动纠正/语义接受门，也违背用户职责边界。

推荐在**现有第二轮READ/CHECK路线内**恢复范围阅读与普通本体候选输出。不新增第三层、独立分析器、导航模型、调度器或预算Store，不借旧专用CORRECT合同绕行。

### 4.1 先以用途/阅读职责生成范围，不能由记录是否非空决定能否读

复用正式Handoff内真实task目录、用途、来源职责及准确依赖。当前NO_REGISTERED_RECORDS可仍是首轮事实，但不能再自动推出“第二轮没有任务”。

- 有合法空原答且必要材料可认证：可生成精读范围，输入真实空答、scopeAssessment、未知和完整证据。
- 有已有记录：同样进入范围，已有定义及其准确nativeRef完整交接。
- 未启动、失败无raw、材料不可认证：按实际原因保留阻断，不伪造成合法空答。
- 按已有准确职责/用途和依赖组织范围；不把每条记录变成一次新调用，也不按同名、同端点或共表强并任务。L/R/C/B属于首轮，不机械要求每个派生空B另读一遍同用途；零菜单可以机械报告，但相应真实用途的精读覆盖须明确登记。

完整范围、上下文、真实缺项在调用前冻结。程序认证来源和范围，不提供“应当识别哪些实体”的答案表。首批只取本次采购空用途和库存非空用途验证路线，不重跑全量首轮。

### 4.2 第二轮输出本体候选，复用普通十类记录含义

拟定一个准确语义命名的新第二轮回答合同。内容至少包括任务/范围身份、普通ontology十类数组、scopeAssessment及未知。普通记录继续使用businessName、meaning、relatedRefs、conditions、evidence、limitations、details；关系保实际两端，不限制只能一条关系或一个全局父对象。

这是**整个选定范围的精读候选结果**，可以有首轮已表达的内容，也可以有新发现、细化和不同判断。不能为了缩小实现只要求填写“缺了一个实体”的自由句，再让开发者补后像。无需同时给每个旧record重复一份状态意见和一份完整新定义，避免叠加输出义务；历史逐记录意见合同继续只读保持。

该合同不强制每类非空，也不设“必须出现商品/明细/采购订单”等配额。缺证、未知、未识别和两答不同都可保存。模型文字、源字段引用不自动升级成全局同一、排他组成、外键或完整生命周期证明。

复用已验证的普通记录含义，不另造业务模型。本次修正按第10节从准确原首轮捕获复制Schema并机械替换本答身份，不以新context重建菜单；已有构造器具备十类形状不等于其不同context生成的Schema相同。首轮Schema拥有者不改，原首轮/历史输出字节及冻结身份保持。

### 4.3 保留盲双读，但不虚称它已经接受另一份新提案

默认保留当前已选的独立盲策略：READ与CHECK读同一份精确范围、首轮原答和证据，CHECK不看READ。**两次均可输出自己的精读候选本体**，各自原答、出处、限制和未决完整保存。

这让独立复读同样有发现遗漏的能力，但两份新记录不一定逐项同编号、同措辞或同粒度。程序只验证各自内部引用和来源，不能按名称自动合并、投票选真、要求两答一致或机械宣布新候选已被对方ACCEPT。

若未来要求“CHECK逐项支持READ新提案”，必须明确选择让CHECK看到真实提案，并承认它不再是当前盲策略；本设计不暗中切换，也不默认增加第三次调用或新增一层。业务采用另行明确，不把发现候选变为全图先审全对的前置。

### 4.4 程序只做机械保存，正式结果必须真实消费二层候选

继续复用原答Store、执行器、Provider和五文件发布/Reader。新原答归属到准确run/task/阶段及JSON位置，由程序生成稳定记录地址；新目标以实际实验Schema的原许可为界：首轮原答完整供阅读，不能因此自动把它的全部记录加为本轮端点菜单。原Schema已有的必要前置引用保持；本次两个LOCAL样本只允许本答引用。此前“本答或已给既有目录”扩大了许可范围，代码已经实现该扩展，但没有实验证明忠实迁入必须这样做；该行为仅留作旧合同兼容事实，不作为新读法目标。模型不维护全局台账，程序不按业务名字修引用。

第一轮原答/目录保持原身份。第二轮READ候选与独立复读候选分开保存，明确来源与NOT_APPLIED状态。**它们本身就是可查询的正式二层候选结果，不是只写在日志或reason里。** 最终JSON应区分首轮原始候选、两份精读候选和采用状态；不得继续原样返回first nativeBefore并只加评论，却称精确识别已经完成。

新schema/recipe/策略组合需一次冻结并由Publisher与Reader共同认证；沿原五文件地址，新旧合同严格读取。独立重开须从真实原答、来源和新合同重建，不能信保存的“已验证”标签。既有业务采用、四修复、三对采用、七事实、原答及账本保持；新候选不自动覆盖旧有效结果。

本设计当前不改HTML、不做新页面。先以正式JSON验证二层候选完整保存与查询；未来展示只机械消费明确选定候选集，不能将两个候选集按名字拼成一份伪统一本体。

## 5．初始实验时的采购与库存推演（当前修正见第10节）

### 采购空用途

1. 输入：本次准确用途、首轮十类空数组与限制；selector、linkId/linkNumber、剩余数量及必要后端正文照原实际材料交付。
2. 当前断点：由records取得owners和出题，本任务0记录，故没有精读目标。
3. 拟输出：Luna可以自己提出对象、联系、规则和量候选，也可以再次为空或报告未知；程序不能预填“采购/销售订单必出现”。
4. 能否表达的格式探针：本轮初批14条真实候选证明这种普通结构能表达来源选择、剩余量等；它有出处问题，只可作明确标模拟的合同样例，不能当成新的二轮回答或直接放入最终结果。
5. 未来真实门：确实由新二层任务取得新候选，记录实际识别及不足。即便仍为空，工程保真结果与模型未补出分开，不追加专用修法逼其成功。

### 库存非空用途

1. 输入：当前10条及来源；包含当前waitBillList头/明细/商品连接，不只交头和仓库的两句引文。
2. 当前断点：问题只对应10条，输出合同没有新对象/关系；不是source SQL丢失。
3. 拟输出：Luna可保原粒度、把明细/商品单列、解释组成或保未知，必须由阅读决定。已有SQL连接不是预设对象答案，更不是每表都必须建实体的规则。
4. 保存：实际新对象及关系若生成，按本答准确地址正式保存；若只是文字提明细但未产生独立记录，就如实报告没有独立表示，不由程序补造子实体。
5. 未来真实门：用原文评价实际补识别及边界，不能用15>10、两答相同或格式通过证明业务更正确。

本节是实施前的推演，不替代后来消费者和真实门；实际实施、输入/原答及工程与语义的不同结论见第9节和生产交付。

## 6．首次迁入时定位的接点（已实施，当前差集见第10节）

| 既有职责 | 必要变化 |
| --- | --- |
| Runtime | 新精读选择与冻结；由准确task/用途而不是仅records发现材料owner；新旧模式分开，空record不直接拒整个范围 |
| SecondReadingScopePlanner；NativeReadingHandoff暂保持 | Handoff已经登记合法空答及响应身份，不预改；新Planner模式的可读资格不能只接CANDIDATE_RECORDS；保失败/缺源真实分支，实际消费者证明缺字段时另报最小差额 |
| ReviewedComposition | 同一准备/重开算法构造范围；认证两份新候选及来源；正式结果投影消费真实二层答，不自动语义合并/采用 |
| RefinementMaterial | 范围任务及普通候选输出合同；当前非空records与固定questionAnswers只留旧合同；新合同的引用边界完整闭合 |
| RecordCorrectionLoop | 沿既有调度与预算接新精读envelope，两次独立阅读/保存/恢复共用准确分派，不派旧CORRECT |
| 记录Schema拥有者 | 复用十类记录形状及引用构造，先核真实消费者和冻结类/资源身份；首轮Schema/历史输出不改 |
| Publisher / ArtifactReader / 发布策略 | 正式五文件、新组合认证及独立重建新候选；先小夹具定位必要差额，不预改Canonical Core或旧Renderer |

这不是“加一句提示词”即可实现；当前范围、回答与正式保存都封闭。也不另造执行器、Store、预算、全局判同、证据采集器或业务语义校验。实际文件列表、合同身份、兼容门须在上述小探针后冻结，不能先宣布只改几个字段、几小时必完。

## 7．验证次序和系统负担

当前修正新增前置门：真正进入Provider的完整input、systemInstructions、outputSchema、presentedPrompt与实验金样相同，不能仅比材料子树。以下保留初次验证事实；新五处接线、历史兼容及有限复验的具体门由第10节与后继子计划拥有。

1. **先零模型最小正反例：** 合法空原答能成为准确范围；失败无raw不能冒充空答；多对象/多关系/未知均能表达；新增引用不能跨来源或误绑；READ和盲CHECK材料一致；恢复不再调用；旧合同严格旧读。模拟只证明接线，不证明语义。
2. **再正式保存与新JVM：** 同一中性候选和真实来源夹具，经原CLI/Publisher/Store/Reader保存、查询新候选，两个候选集各自保真，第一轮及受保护旧件不变。不能用旁路JSON代替正式链。
3. **最小真实两例已于11月18日完成：** 采购空用途、库存非空用途各两次独立精读，共4次新调用，不拿旧14或旧20回放。采购0/36、库存21/28条；库存两答实际补出头—明细—商品，采购仍有空答及引用串义。新增候选能力有有限实证，稳定/完整性未通过；未补出的结果照实报告，不因模型仍错扩专用机制。该项是先前隔离实验；后来正式入口的有限复验另见第9节，不能混作同批答案。
4. **成本：** 单范围仍两次模型调用；因空用途新纳入，总范围数可能增加，须先零模型计算实际范围图。新增有意义的候选输出比三字段意见可能更大，不预报固定百分比。输入复用现有紧凑材料/准确编号及局部必要上下文，不加全量历史、全局manifest或祖先缓存，不为此重采或加堆。实际prompt、Schema、wall、RSS及保存量以后分别实测。

隔离实验、生产工程贯通及模型语义正确分别判定。当前实施状态由第9节及对应交付拥有；原失败、暂停、旧收口状态和未解决业务项不因此关闭。

## 8．此前已实施的接缝与P0结果（兼容事实，不等于协议保真）

用户已批准按最薄计划实施及两用途有限正常速度Luna复验。P0直接反例确认当前Material拒新候选合同、范围从非空记录枚举、旧Loop会重写未知schema并进入提案核对；不是采集缺失。新增`ontology-precise-second-reading`合同按准确首轮task/用途准备，一份task职责一个精读范围，合法空答保留；已有任务依赖仅作上下文，不按业务名称归并。有限复验可用`selectedSourceTaskRefs`选择真实物理任务，默认范围为ALL_SOURCE_SCOPES，不伪装成旧ALL_MODEL_RECORDS。

普通十类Schema复用已有`OntologyUseWireContract.schemaForReadingDriven`构造器。此前新Material用已认证的来源/use/既有准确地址目录重造类型上下文，这额外纳入了当前首轮记录地址，并非实验原Schema的忠实复制；Schema输出kind为PRECISE_SECOND_READING；完整首轮材料与原答仍以原身份交给模型，不改变其task.kind、来源或字节。首轮Schema拥有者和首轮提示不修改。新提示资源只承接实验任务与原材料读法，无指定业务对象/公式。

首轮原答与必要源码经现有Runtime保存请求恢复路径认证；sourceMap只存原捕获/准备/正文/答复摘要及准确菜单，不再次嵌整份源码历史。第二轮直接引用实际新候选的path做存在性/拥有者检查；不解析公式意义、不按名字补端点。

两答分别进入`derivedView.secondReadingCandidates`，每项含sourceTaskRef/scopeRef/NOT_APPLIED和reading、independentReading各自完整candidate及实际答复摘要；空答也保存，不自动合并或比较投票。首轮currentView仍原值保留。旧目录、五文件schema/producer族、Publisher和Reader暂不改；新精读配方在Composition独立分派，Reader沿原重新认证并全值重建。这一静态可达性需由正式CLI及新JVM实际门证明，不能因这里写明就宣称已贯通。

阶段/覆盖分别报告首轮记录与二轮两集合，避免把候选数量当准确率或已采用数量。新模式不走旧membership/语义接受投影，也不派CORRECT。已保存结果恢复走相同合同，不重新调用模型。已有旧模式按原合同保持；旧失败、当前正式结果与历史预算不改写。

P3真实模拟执行已暴露一处旧观察器形状假设：Loop无条件保存`input.questions`，新用途精读没有该字段，造成`nativeReviewBinding.observations[i].questions`为MissingNode，在正式catalog摘要时被Codec正确拒绝。准确失败原件与Sol/ultra定位保留在本批workspace。最小修正仅在新合同观察中保存实际sourceTaskRef，旧问题合同维持原值；不补假questions、不丢认证、不改Codec/Publisher/Reader。直接双读恢复测试同时规范编码观察回执，正式CLI发布门复验。

新候选还须与另一侧是否成功解耦保存：旧Loop在CHECK合法后才追加READ，若READ合法而CHECK终态失败，已合法候选会从正式session遗漏。直接失败例已RED；Sol/ultra确认执行与重开有同一假设。只对新精读合同，在READ基本解析通过后立即保存其认证原件，重开走同一解析后保留；CHECK失败仍为真实失败，配对标INCOMPLETE，不重发、不改轮次或诊断。旧合同的双答追加和接受逻辑不变。这是已有记录的保真修正，不新增调度器或语义修法。

最终Sol/ultra审查另证实：CHECK可通过Schema却指向本答不存在的地址；执行已登记CHECK_RECORD_INVALID，但恢复在同一解析处抛出，阻断合法READ保存。直接反例已复现。仅在新合同的CHECK响应解析处保留该结构失败并结束配对；冻结、来源、请求及原答认证仍在捕获范围外，旧合同继续原规则。新提示同时撤掉“程序定位引文并回取上下文”的未实现承诺；本模式只认证来源菜单、字节身份和地址，不新增引文恢复或业务语义门。


## 9．生产实际验收与保留问题

P0—P4已执行；六个生产职责的准确变化、31项直接检查、真实CLI、新JVM及保护边界见[生产交付](../../reviews/second-reading-precise-production-delivery-20261118.md)。Publisher/ArtifactReader/Core及首轮Schema拥有者均无需修改，五文件格式族保持；新的member合同及`ontology-precise-second-reading-candidates`配方在既有Composition认证和重建路径分派。

实际run为`analysis-run:183dafd568c7f475ce0e8942c9f32552eee275fdf5638505c866c667129b9465`。两用途各READ与盲独立读，全部Luna/low/default、fastMode=false，共4次新启动，不重试、不新增cohort。正式`derivedView.secondReadingCandidates`逐值保存两答，业务原视图与旧正式结果逐值相等；没有自动合并、CORRECT或采用。两答材料除本次taskRef外相等，不含对方新答，原材料与隔离实验完整材料逐值相等。

真实采购0/0，库存0/32。库存32条含新的单据明细和商品实体，但关系实际引用仍有错挂：文字“明细引用商品”指向旧仓库和新账户。采购独立读自报无源码，也被其实际240,416字节完整输入反证。地址存在并不证明业务对应正确；程序保持这类模型候选及原答，不增加专用语义验证或修正编号。该有限复验证明新候选可以正式保存和查询，**没有证明稳定补漏或识别整体更优**。模型内部差异因果未证，不能用条数或CHECKED状态冒充正确率/接受。

本次完整输入/Schema/原答、正式文件摘要、预算增量及wall/RSS均有实测；未完整采集底层读取次数及正文驻留副本，不为补次要计数重新跑大进程。新JVM重开47.683秒，复合命令测量峰值1.631GiB，使用既定4GiB堆。后续全范围效果、候选采用及固定模板新候选展示仍是未授权/未验收范围，不自动展开。


## 10．恢复实验模型协议：最薄修正设计

### 10.1 改动依据与应撤回的推导

原§4.4允许“本答或已给既有目录”，§8据此让Composition把首轮当前答的完整目录放进`validReferenceCatalog`，再经Material/原Schema构造器变成可选旧地址。技术选择是复用既有引用通道；没有找到实验要求必须扩大这个通道的证据。读取首轮定义，和允许新答直接填写首轮编号，是两个不同选择。P0中自造“含旧引用”的合法载荷只能证明允许和保真，不能反向证明扩展必需。这里是当初迁入设计/核对的遗漏，不以文档中写过或模拟通过追认必要性。

[依据核查](../../../.workspace/precise-experiment-fidelity-design-20261119/change-basis-sol.md)限定核查范围与真实代码/测试位置。库存原答确实使用新增分支，但采购Schema没有这个扩展；不能声称收回旧引用就能修复所有空答或本答内错号。

本轮方案由用户指定为恢复实验，不沿“继续扩旧引用并叠说明”路线，也不只删菜单却保留其他未验证的提示/包装变化。 新合同在准备时明确要求准确源task.kind=LOCAL；其他种类在Provider前返回合同暂不支持、启动0，不靠缺身份映射碰巧阻断，也不将R/C/B伪装为LOCAL。不同源/不同合同的合法前置引用仍保留，不能写全局禁止外部引用的规则。

### 10.2 两层身份分开，模型包保持原样

沿原CLI、ScopePlanner、Loop、Refiner、Store及五文件。新增私有语义合同`ontology-source-scope-independent-reading`，候选配方`ontology-source-scope-candidate-results`；它们只在非模型冻结/来源绑定中分派。已发布的`ontology-precise-second-reading`及其资源、输入、Schema算法和配方继续严格读取，不改旧字节或旧摘要。 该旧扩展模式不再作为新阅读入口：当前新分支已将该旧合同的公开start/新派发在Provider前明确拒绝，不自动改成新协议。旧完整结果的只读认证/重开仍可用，已冻结运行状态不自动转换或重发。

| 程序侧，保持唯一 | 模型侧，同一用途两次完全相同 |
| --- | --- |
| 当前run、scopeRef、READ/CHECK原生taskKey、request.taskId、阶段、账本槽、冻结来源和指纹 | `scope.outputTaskRef`、完整input、systemInstructions、outputSchema与presentedPrompt |

原生`request.taskId`继续等于真实taskKey；它与本地taskKind都不进入Provider的presentedPrompt。模型输出taskRef使用`precise-second-reading-`加准确原taskRef的SHA256，沿实验算法，同一用途两角色不加run/role/round后缀。这样两次真调用各计一次，但不为了内部记账改变模型任务。

新模型input准确四字段如下，不加根taskRef、scopeRef、sourceBasis、认证台账或业务预填：

- `schemaVersion`保持实验字面值`isolated-precise-second-reading-input`。这是已有模型协议标签；实际是否为生产调用，由原生来源、Provider、预算及终态回执证明，不由该标签冒充。
- `scope`保留sourceRun/sourceTaskRef/entryIds/useRefs/outputTaskRef。sourceRun必须来自已认证目录中该task真正的owner checkpoint，不借用joint run或当前执行run。
- `completeSourceMaterials`使用原实发的紧凑modelEvidence，全部字段、正文、顺序、实参、条件、候选状态和原编号保持；不换成重新展开的认证大树。
- `firstReadingAnswer`是准确首轮原答，包含空数组、未知与限制，完整保留。

READ与盲读不得互传新答案。共享同一模型包不等于共享一个调用槽，不能缓存第一答冒充第二答。

### 10.3 直接复制原Schema的读法，撤掉新增当前首轮菜单

Composition沿现有保存请求认证取得原`preparedSnapshot.request`的Schema及systemInstructions。按实验`prepare.py`机械派生：

1. 从原Schema递归替换**原本答taskRef**为model outputTaskRef，只替换完整相等的身份值，不能按编号或业务名换对象。
2. 保留原定义、选择、顺序、来源和必要前置地址；不再把`completeRecordDirectory(currentFirstAnswer)`追加到模型可写菜单。
3. kind保持实验PRECISE_SECOND_READING；本答path仍按当前候选内部解析。多实体、多关系、空数组、未知均合法。
4. `$id`和title也不得偷偷改成生产新值。本次两份金样的原$id含外部case标签，不能从采购/库存名称写生产分支。用非模型冻结的`presentationIdentities`登记准确sourceTaskRef→modelSchemaId，值机械取自被批准金样；title保持实验固定值。代码只处理不透明协议身份，不据URI选择业务对象或规则。该声明冻结在原plan/来源绑定中，不依赖运行时访问旧实验目录。样例是[设计数据，非执行授权](../../../.workspace/precise-experiment-fidelity-design-20261119/planned-presentation-identities.json)。

该身份登记仅为保持本次完整Schema原值，不允许任意提供Schema正文或扩大引用权限。没有准确身份声明时在Provider前报告缺项，不先改metadata再称一致。未来新来源的协议身份须明确冻结；本批只验证已有两个LOCAL来源，不借此宣称R/C/B都已迁入。

### 10.4 提示逐字复原，不追加说明

新正式资源仅保存实验固定任务前缀，例如`prompts/evidence-ontology/source-scope-independent-reading/task-prefix.zh.txt`。尾部从已认证原首轮systemInstructions的“仅返回符合本次JSON Schema”起完整保留，与实验构造相同。旧`precise-second-reading/read.zh.txt`不覆盖，也不再把生产额外的四组修辞混进新包。

必须单列一处已知历史问题：原提示含“程序定位原句并回取上下文”的未实现承诺。严格等协议复验保留它的字面内容，**不据此新增定位机制、宣布已完成引文认证或宣传该能力**。若要订正文案，作为后续单变量阅读调整另行审定，不能在本次复现中静默改句后声称相同。相同原则适用于实验旧Schema标题/标签，不以命名清理改变本次模型条件。

### 10.5 五处必要接线及正式保存

| 现有生产文件 | 只改新合同分支 |
| --- | --- |
| OntologyReviewedComposition | 从已认证原请求构造实验包、准确owner和Schema身份；不新增当前首轮记录菜单；新配方重建同一算法；候选分别存原值 |
| OntologyRefinementMaterial | 新input四字段/Schema/提示；以model outputTaskRef核本答引用存在性；native request.taskId仍为实际stage taskKey |
| OntologyRecordCorrectionLoop | 新分支在根taskRef写入之前保留模型input；scope在非模型绑定中认证；执行/恢复整包相等，不再删除/重写scope.outputTaskRef |
| OntologyBusinessRefiner | 仅新合同将旧`nativeKey=input.taskRef`及根scopeRef等式改为准确的native/model双绑定；request.taskId=nativeKey、范围/预算/配置检查保持 |
| OntologyConfiguredRuntime | 冻结新私有合同、Schema身份和新资源；新scope身份区分旧占用；按原命令接准备/执行/查询/重开，旧模式分派保持 |

静态核查未发现必须改WireContract、ScopePlanner、Provider、预算Store、Publisher、ArtifactReader、Canonical Core或模板的理由。另仅同步SourceAnalysisCliCapabilities的帮助文案及Skill引用，准确说明旧扩展读法只读和新读法入口；不增加执行逻辑、命令或调度器。未来真实消费者若反证有差额，先保存准确断点，不自行扩框架。

两候选可以有同一model outputTaskRef，但公开侧槽继续绑定各自native taskKey、原答摘要及run；本答引用只在**该份原答**中解释，不能按共同outputTaskRef把两答或旧实验答合并。原有`derivedView.secondReadingCandidates`地址保持，每侧明确outputTaskRef与native来源。仍为NOT_APPLIED，不覆盖首轮、旧已采用值或判断整图已正确。

既有ReadingResult、原答Store、Publisher及Reader没有强制response.taskRef=native taskKey的门。Reader仍从来源/原答重建五文件再全值比较；旧run与新run分别按准确合同认证。

### 10.6 消费者验证与当前实施状态

主Agent和Sol/ultra分别从两个真实首轮保存请求重建实验包；完整input、完整Schema、完整prompt逐字节等于对应实验原件。主回执见[静态复原](../../../.workspace/precise-experiment-fidelity-design-20261119/static-wire-reconstruction.json)，消费者接点见[独立核查](../../../.workspace/precise-experiment-fidelity-design-20261119/seam-check-sol.md)。这说明所需源数据已经存在，不需要重采或手工业务后像。

实施前已用真实Material→Loop→Refiner复现根taskRef/scopeRef及原生身份耦合拒绝，反例日志保留。新分支已接通五处；最终82项直接检查加1项正式CLI纵切通过（共83项，不重复累计重跑），包括完整模拟Provider/子进程出站、原生身份、部分失败、恢复及来源篡改拒绝。正式Java17构建a055dc88…实际执行4次新的Luna/low/default，run c363772f…已累计发布并由新JVM重建；全部包与实验四项逐字相同。采购0/27、库存0/17均NOT_APPLIED，采购原答还有文字/端点编号矛盾；工程与效果分别见[生产交付](../../reviews/source-scope-independent-reading-production-delivery-20261119.md)。

正式模拟首个反例另核实了合法空首答的材料交接：旧records枚举不含空答，虽然其capture作为依赖保存，却没有生成restored材料。新候选模式必须把准确selectedSourceTaskRefs传入现有材料恢复，不能回退到仅枚举record owner；准备和重开使用相同选择。这是同一Runtime接线内的机械缺口，不更改证据采集或输出语义。

| 两题模型包 | input B | Schema B | prompt B |
| --- | ---: | ---: | ---: |
| 采购金样 | 240,559 | 11,636 | 3,702 |
| 库存金样 | 153,939 | 10,096 | 3,702 |

模拟Provider实际子进程stdin及4次真实保存请求已核完整包；加Schema后可见总字节为采购256,114、库存167,954，与实验同字节。真实请求回执不冒充远端服务器独立收包证明，证据层次见交付。输入没有新增正文、全批历史或语义台账；小Schema/提示合同可在现有私有上下文传递，不能复制整份请求树或缓存祖先。Java保持4GiB，不重跑源码分析/395项；4个正常真实数据Java进程峰值RSS为1.386、1.764、1.471、1.153GiB，墙钟42.184、38.442、305.805、43.516秒；执行阶段含模型等待。不从本轮推出全系统性能收益。

### 10.7 验收与授权边界

已按完整协议金样及中性正反例、正式模拟发布/新JVM、最后已授权两题4次Luna/low/正常速度执行。结构与来源门保持，**不设必须36条、必须出现指定实体/公式、禁止所有自环或两答必须相同的语义门**。

原答合法但业务错挂，仍保存为未采用候选；本答地址不存在或原Schema未允许的owner才是基本结构错误。新调用取得空答也记录真实空答，不因此叠提示、扩大菜单、自动纠正或重复到答对。调用额度和目标历史仍按原机制，不初始化新cohort或重置旧账本；用户已批准按本节实施及最多4次新Luna；已实际4次派发且全终态，原共享180→184，无失败重试或新增cohort。

## 11．选定用途的生产使用设计

### 11.1 两轮分别交付什么

第一轮按真实用途从技术证据形成初始候选，并保存准确的原答、请求和来源。第二轮从**用途**开始，读取原首轮结果和该用途已经交付的证据，重新识别对象、关系、约束、规则、维度和指标。整组材料以实际用途和来源身份绑定，首轮记录的数量不会改变二轮是否有范围可读。有效空答、已有部分候选都可进入精读；未调用、失败无原答、缺认证材料分别保留实际处置。

既有记录意见模式继续服务于已明确的复核目标。需要发现首轮遗漏时，使用现有按用途的独立精读模式。首轮已有定义供阅读，输出可分别重述、细化或增加普通候选。模型仅使用原 Schema 允许的准确地址和来源。程序按所属答复解析引用，并保存未知、歧义及可定位出处；业务含义由阅读判断。即使引用能解析、引文能回取，也只证明结构和位置。

### 11.2 调用、输出和采用

| 决定 | 生产规则 |
| --- | --- |
| 范围 | 针对已认证的 `LOCAL` 任务明确列准确 `selectedSourceTaskRefs`。`presentationIdentities` 一一覆盖这些任务。名称、页面标题或项目名称只供人选范围，不能用来替代保存任务身份。 |
| 材料 | 复用保存的紧凑证据、准确首轮原答、原输入边界和原提示。重验已验证用途时，完整输入、提示、Schema、实际出站正文须和原件逐字节相同。原首轮字段是原包的一部分，已返的独立二轮答复不再送入新请求。 |
| 模型 | 由获准的新二轮运行配置选择模型与推理档位，冻结到运行身份中。两个本地验证过的采购、库存用途可选 `gpt-6.1-sol`／`ultra`，计划用 `serviceTier=default`，实际 `fastMode=false`。现有首轮配置、历史配置和默认用法保持。该选项不会因为首轮或二轮返回空集合而自动触发。 |
| 两次独立阅读 | 同一用途共预留两个物理启动槽。两次收到相同材料和任务要求，有独立的运行任务、调用和原答归属。第二次是盲读，生成自己的候选。第二次派发仍由既有终态和结构条件控制；第一份失败且无法开始第二份时，准确保存一侧失败、另一侧未派发。未知启动继续按原账本处理。 |
| 正式输出 | 经现有 Store 和 Publisher 保存原答及 `derivedView.secondReadingCandidates`。其中 `reading` 和 `independentReading` 各绑定准确原生任务、模型输出身份、原答摘要及完整 `candidate`。两份候选各自可读，保留 `NOT_APPLIED`，原首轮和采用结果单独保留。未作明确采用决定的内容不会写进有效业务值。 |
| 展示结论 | 用新 JVM 的 `ONTOLOGY_CATALOG` 验证公开候选等于各自原答。两答一致的主张可优先对照源码。两答不同的粒度、分类、遗漏或未知照实保留。避免把 `CHECKED`、候选数或两答一致写成已接受、已正确。 |

完整判断范围仍只有当前已支持的 `LOCAL`。计划里的 `ALL_SOURCE_SCOPES` 是该合同的范围模式，实际选取由准确任务清单限定。省略选择会取来源目录中的所有任务，混合目录可能带入当前尚不支持的联合关系、计算或业务绑定。运行说明必须区分指定用途精读和全范围运行，不以这个枚举值承诺全部种类可读。[范围选择代码](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L3245) · [任务种类检查](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L592)

### 11.3 从实发输入推到重开结果

1. **决定有没有可读的用途。** 程序从已认证首轮及联合检查点定位准确任务及原材料拥有者，并据源任务恢复完整请求。采购 U110 的首轮十类数组均空，库存 U10 有 10 条首轮记录。两份都能恢复准确材料并创建精读目标。这证明材料可达性取决于用途和保存证据，记录非空不是前置条件。既有按记录出题只可能覆盖已有记录，所以采购空答不会产生待查记录，库存已漏掉的两条关系也不会成为该模式的核对目标。[范围与恢复代码](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L2604) · [材料及目标构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1008)
2. **确认变化来自哪里。** 从四份正式调用回执重建完整出站正文，逐字节匹配原采购或库存请求，两个角色的完整输入、system、Schema 和实际提示分别一致。采购原包含页面选择器、实参、关联单号和金额数量有关的原文，库存原包含 `waitBillList`、`waitBillCount` 以及头到明细、明细到商品的 SQL。四次真实模型均来自 Sol／ultra 的新冻结配置。相同材料曾得到 Luna 的空答或局部答案，也能得到本次更完整的候选，因此此样本没有新采集、提示改写或格式扩展的必要证据。模型和推理档位共同变化，无法分别量化贡献。[模型配置接线](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L13159) · [独立阶段构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java#L583)
3. **核业务实际填了什么。** 用每份原答自己的地址解出端点，逐项对照出站证据。采购两答都把采购订单的 `linkNumber` 指向来源销售订单，识别 `preNumber - finishNumber`、`purchaseDecimal` 和财务先汇总再取绝对值。采购首答另有一处扩展字段名称可配置的说明缺准确定义。库存两答都恢复 “单据头 → 明细 → 商品”，区分 `DISTINCT dh.id` 的单据总数与全单未删除明细 `SUM(oper_number)` 的数量，并保留父页面角标来源未知。验收取的是这些具体主张，而非采购 87／97、库存 80／67 的候选数。[采购实际核查](../../reviews/procurement-sol-formal-second-reading-20261119.md) · [库存实际核查](../../reviews/inventory-sol-formal-second-reading-20261120.md)
4. **确认可以被正式消费。** 两个写进程各自完成、公开目录由新 JVM 读取。每个用途两侧候选各自等于自己的原答解析值，正式目录与新进程导出字节相同。原答字节通过原 Store 的 capture 保留。离线交换两侧候选值会破坏这项对应，删任一正文会破坏实发输入等值。这次反证只在保存值副本上进行，正式拒绝仍以已有直接反例为证。本轮未重新派发或重开 JVM。[离线推导回执](../../../.workspace/source-scope-second-reading-operational-design-20261120/offline-derivation.json)

由此可以确定：**对材料仍在、首轮已保存且当前合同能认证的两个实际用途，二轮精读有能力补回关键候选，正式保存和独立读取可用。** 这不能推出全部用途都能补漏，或同一业务的所有字段都已证实。两份正式调用在采购用时约40分钟、库存约37分钟，重开约48秒和37秒。请求体与原件同字节，本设计不增加出站上下文或新的 Java 数据处理环节。本轮没有测量全量吞吐，不能将这两个耗时按任务总数外推。[按用途落地计划](../../plans/selected-scope-second-reading-rollout.md)

## 12．盲读超时后的单次续接

用途精读可以用一个后继运行补齐已知终止的盲读。现有计划的 `savedReadingsFromRun` 在此模式下只接受一个显式 `LOCAL` 用途，检查点、材料、呈现身份和模型配置须匹配原计划。原运行须有已发布的不完整配对、完整 READ 原答及已结束且没有有效原答的 `REQUEST_TIMEOUT` CHECK。程序认证原启动、调用收据、原答和账本。无法证明时在派发前拒绝。

后继计划预算为 `maxNewStarts=1`、`maxConcurrency=1`，复用原共享账本。在派发前以旧 CHECK 物理尝试键追加一份不可变的后继绑定，防止两个后继分别启动。等待上限来自新配置中冻结的 `modelJobs.provider.timeoutSeconds`。U111 实际使用 3600 秒及 Sol／ultra 正常速度。原账本中的超时继续占用历史额度。

程序按用途精读合同重新认证旧 READ。模型输入保留 U111 的完整材料和原始首轮空答。已成功的二轮 READ 只供保存及重开认证。新 CHECK 使用与旧 CHECK 相同的正文、提示和 Schema。Publisher 仍写原文件集合，目录中的 `blindCheckContinuation` 连回旧 READ 和超时收据。新 JVM 重新认证原 READ、原 CHECK 终态和新 CHECK，再比较正式文件。成功时两侧候选各自保留，采用状态为 `NOT_APPLIED`。重试失败时保住旧 READ，配对仍为 `INCOMPLETE`。

定向验收使用模拟 Provider 覆盖单次派发、盲读等值、重复续接拒绝、失败保留和正式重开。有限真实验收按各自原答的实际端点核对采购订单指向请购单、`linkApply` 写入所选单号、状态 1／3、需选明细和返回子类型分支。验收记录区分模拟结果与实际答复。

Java 17 正式构建上的三项定向检查通过。成功和再次超时均经正式保存及新 JVM 重开，旧双读和只读行为也通过回归。会话自动审批曾阻断派发，随后由用户在本机执行唯一一次后继 CHECK。真实调用用时约 14 分 16 秒，账本 204→205，原超时、原首答和新原答均保留。新 JVM 输出与正式目录逐字节相等，两个候选保持 `NOT_APPLIED`。[定向检查记录](../../../.workspace/procurement-u111-blind-check-retry-20261120/scripted-provider-verification.log) · [真实验收回执](../../../.workspace/procurement-u111-blind-check-retry-20261120/verification.aD6jph/audit-verification.json)

## 13．共享明细类型的两端角色和定向写入证据

### 13.1 用真实原答和保存链推演

明细的共享类型、业务角色、行身份、所属单据分别表达。一个通用明细类型可以有多个业务角色。每条明细依据自己的行标识和所属单据参与关系。存储表和 Java 类可以作为共享结构的证据，角色和方向仍以实际业务操作及字段引用为依据。

| U111 事实 | 补文前两份原答的表达 | 实际源码与判断 |
| --- | --- | --- |
| 采购订单到请购单的单头引用 | 首答与盲读都在 `/ontology/relations/0` 指向正确的两个单头。 | 选中明细、按来源单号查询且成功返回请购单后，订单表单将所选单号写入 `linkApply`。这条单头关系的两端独立于明细分类。[单头回填](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L451) |
| 目标行到来源行的引用 | 首答 `relations/3` 以“采购订单明细 → 请购单明细”明确两端。盲读 `relations/1` 的两端皆引用自己的 `entities/2`“单据商品明细”，在条件说明里写明目标采购行与来源请购行。两份都说目标行的 `linkId` 取来源行的 `id`。 | 页面按所选请购单的 `headerId` 查询，再把来源行的 `id` 放进目标回填数据的 `linkId`。[来源明细读取](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/dialog/LinkBillList.vue#L353) · [回填来源行 ID](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L429) |
| 保存后各行的身份和归属 | 首答、盲读都保留后台保存的未知。这段写入代码没有进入两份实发材料。 | 两类单据使用同一新增接口，提交各自的单头类别和明细。服务取得目标单头 ID，为每条目标明细构造新 `DepotItem`，写入目标 `header_id` 和可用的 `linkId`。批量插入将其保存为 `link_id`，目标行的 `id` 由表的自增主键生成。[两类单据的提交对应](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseApplyModal.vue#L262) · [订单提交](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L379) · [单头到明细保存](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java#L1295) · [目标行构造](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java#L394) · [保存来源 ID](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java#L495) · [插入 SQL](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotItemMapperEx.xml#L113) · [表定义](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/docs/jsh_erp.sql#L182) |

按这条保存路径，采购订单明细属于采购订单，请购单明细属于请购单。两条记录共享明细结构，引用从采购订单明细的 `link_id` 指向请购单明细的 `id`。例示值为目标行 `id=83`、`link_id=17`，所以追踪方向为 `83 → 17`。单头字段 `linkApply` 保存请购单号，两层引用各自保留。写入代码能证明这条实际路径的字段传递。明细保存会先处理目标单据原有明细、再构造并插入目标行，行标识应按实际保存结果解释；跨编辑保持同一行 ID 需要另行取证。实际数据的全局基数、所有来源的强制性及并发约束仍需各自的证据。[头字段映射](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L258) · [后端按来源行定位](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java#L264)

### 13.2 现有输出格式的表达上限

| 需求 | 现有字段能保存的内容 | 实际边界 |
| --- | --- | --- |
| 共享一个明细类型并区分两端 | `fromEntityRef` 和 `toEntityRef` 分别保留方向，允许指向同一个类型。关系的 `conditions` 可表达适用角色，`details` 可逐端写清角色和所属单据。 | 两个引用都指向相同类型时，端点本身只提供类型地址。角色需要读关系说明，不能据地址相同推出两条业务记录身份相同。 |
| 追溯所属单据 | 可用普通包含关系表达“单据 → 明细”。端点说明的 `details.relatedRefs` 也可直接指向各自已有的单头记录。必要时，模型可以像首答一样分别输出两个业务明细候选，使引用端点可区分。 | 当前 `details.name`、`details.value` 是自由文本。`relatedRefs` 可机械定位单头，但合同未定义哪条说明绑定哪一端，也未定义归属或类型专门化的结构字段。两个单头共同指向通用明细类型时，单靠这些边仍无法为某条追踪关系绑定两个具体角色。 |
| 追踪字段和方向 | `fromEntityRef` 指目标明细类型或角色候选，`toEntityRef` 指来源明细类型或角色候选。`details` 保存“目标行的来源字段 → 来源行的主键字段”和对应出处。 | 两端类型相同时，字段到字段的精确含义通过关系说明交付。通用关系合同没有专用的字段配对槽。 |

采用现有格式作为薄方案。面向阅读的正式候选，保存两端各自的说明、可定位的所属单据引用和有向字段事实。模型若输出可区分的业务明细候选，保持各自角色与证据。程序按各自的原答解析引用并保留方向、条件和值，不按同端点去重、合并或补造角色。已有下游若只消费两个类型地址，暂时只能看到同类型关系。只有真实消费者需要独立读取端点角色或字段映射，并且现有关系和引用仍无法承载时，再单列通用合同差额；本设计不增加字段、固定命名词表或专用语义校验。

已用真实保存的 Schema 和两份原答在内存中做字段级推演。补文前的首答使用两个不同类型引用，同一轮的独立盲答使用同类型引用。在这份盲答的关系副本上，两端分别增加普通 `details` 并指向原答中准确的两个单头，字段形状及引用类型符合现有定义；模拟新增顶层 `fromRole` 或在端点引用里添加 `ownerDocumentRef` 时，封闭对象规则拒绝该形状。此检查针对相关字段和引用，未运行新准备、派发或发布。副本未保存为答案，原关系、条件和原件均保持。[关系原答](../../../.workspace/procurement-u111-sol-formal-second-reading-20261120/raw-read.json) · [盲读原答](../../../.workspace/procurement-u111-blind-check-retry-20261120/verification.aD6jph/raw-check.json) · [关系及引用定义](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java#L127) · [分别保存真实候选](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1385)

### 13.3 定向补入写入证据

1. **按用途和问题选证据。** 当问题是“目标行是否获得新身份、归属哪个单头、来源 ID 是否实际保存”，从原请求及已认证技术材料追到对应提交入口、持久化调用和写入。缺口出在后端写入环节。U111 的最小补充包括接收单头和明细的 Controller、同入口取得目标单头并调用明细保存的片段、目标行构造及 `linkId` 绑定片段、实际批量插入和主键声明。保留必要条件和调用对应。每段使用同一冻结源中的独立连续范围。多个片段分开给出处，控制流或分支未核清就保留有意义的连续上下文。框架按准确用途、操作和注册位置选材；本例的名称和 ID 只作回归数据。[Controller 接口](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotHeadController.java#L613) · [现有选定文件读取](../../../src/main/java/org/sourceanalysis/app/analysis/inventory/PreparedVerifiedSourceTextReader.java#L49)
2. **复用同源读取和紧凑材料。** 在新准备中核源快照、文件身份、文件摘要、连续范围和所属用途。已有同一物理位置和正文时复用引用，保留各自用途及原有编号。新片段使用独立出处，并绑定准确写入操作和原材料，正文放进现有紧凑材料表示。缺少已登记的写入路径时，报告具体缺口，等确切来源获准再补。保住已交付的 `linkApply` 原文、分支条件、两个单头和原首答。准备只打开已选文件，读取量按实际文件与送出片段分别记账。
3. **为增强包单独准备，旧协议按原件重开。** 按用途精读从已认证首轮包恢复 `completeSourceMaterials`，在准备时核材料摘要和回答 Schema 的有限出处枚举。增强包由 §13.6 的 `writingEvidence` 入口冻结原材料摘要、已选片段及出站摘要。保留四字段输入和回答结构，只为新请求登记新增出处。新旧请求各按自己的材料和指纹认证，已保存的原答和续接回执按原包重开。增强包的 READ 和独立盲读共用同一冻结材料，各自生成回答。

### 13.4 验证和守恒

- **已做零调用核查。** 两份实发材料相同，检查正文确认 `saveDetials`、设置 `linkId`、批量插入与明细 DDL 未交付。两份原答的关系指针均已解到各自真实候选；同类型与分角色表达的字段级探针见上文。
- **若后续迁入，先做最小正反例。** 正例从同源、准确用途选中实际写入片段，原编号、候选、条件、单头 `linkApply` 和首答逐值保持；两个准备的出站字节相同，新出处可回到自己的物理连续区间。用中性业务夹具验证同类型的两条明细能以不同角色和归属关联。反例覆盖错用途、错操作、异源、拼接、片段缺失及未授权引用；保存时保留无可用写入证据的准确处置，不由程序断言业务结论。旧件按原包重开，新件使用现有发布和读取前先证实同一输入来源可重建。
- **验收分开记录格式能力和实际识别。** 表达夹具证明两端说明和各自单头引用可保存。真实回答实际写出的角色、归属和条件以 §13.7 的原答为准。历史账本、原答和已核单头事实按原记录保留，候选各自保存。

### 13.5 U111 零模型实测及最小迁入门

用 U111 正式 Java 17 构建，在隔离目录重建已保存的盲读。原包的输入、提示、Schema 和实发正文摘要一致。正式回答解析器先读通两份真实原答，再读通携带两端角色说明和所属单头引用的表达夹具。单头 `linkApply`、原明细方向及原关系记录保持；新增端点字段和不存在的归属引用按现行规则拒绝。

同源 Reader 在原冻结快照只打开 5 个已选文件，回取 7 段连续写入证据。夹具原输入 240,457 字节，增强副本 249,031 字节，多 8,574 字节，其中源码正文 7,423 字节。删去夹具末尾新增行后恢复原输入字节，原编号、出处及原有调用、条件保持。`S6517` 仍引用原 `B1308` 正文。增强副本未获正式准备。[实测回执](../../../.workspace/u111-write-evidence-zero-model-20261120/probe-receipt.json) · [隔离输入副本](../../../.workspace/u111-write-evidence-zero-model-20261120/probe-input-not-prepared.json)

正式 `prepareScopedLive` 使用原冻结绑定时拒绝增强副本，错误为 `source scope reading source binding differs`，实际差额是 `completeSourceMaterials` 的摘要。旧回答解析器也拒绝引用新增片段编号，因为它仍按原 `evidence.sourceRef` 枚举认证。两个门的失败分别复现，保留原摘要和原枚举作为历史认证。

| 实施顺序 | 薄接点与验收 |
| --- | --- |
| 冻结定向补文 | 在 `OntologyConfiguredRuntime` 与 `OntologyReviewedComposition` 接收一个指定用途的写入证据选择，从已认证原包和同源选段生成新的准备身份。绑定原摘要、准确操作、文件及片段摘要、连续范围和实际交付摘要。正例只追加已选片段，原正文和编号逐值相同；错用途、错操作、异源、摘要变化或范围漂移在准备时拦截。 |
| 登记可引用出处 | 在 `OntologyRefinementMaterial` 沿现有出处枚举规则为新请求登记新增片段，回答字段和现有角色表达保持。实际解析器可接收登记的新引用并拒绝未登记的引用。旧读取和原盲读续接继续验证原包及其原出处菜单。 |
| 用模拟 Provider 验收正式链路 | 从新准备到正式存储及新 JVM 重开，核对两次出站使用同一增强材料、盲读输入没有已成功二轮首答、角色与各自单头引用按实际回答保存、`linkId` 方向和原 `linkApply` 一致。两份候选分别标为 `NOT_APPLIED`。复查旧原答、真实账本、既有业务值和原出处。Publisher 和 Reader 优先复用现有重建入口，实际出现额外拒绝再记录差额。 |

本节所述隔离探针使用零次模型调用，未发布增强副本。正式接线和真实增强包验收见后续各节。

### 13.6 指定用途写入补文的生产接线

选定用途的独立精读计划可以显式声明 `writingEvidence`。字段名沿用既有合同，承载同源连续源码证据，范围包括写入、查询、结果映射和字段取值。该分支只处理一个明确选中的 `LOCAL` 任务。旧超时续接仍依赖原始输入，`writingEvidence` 与 `savedReadingsFromRun` 互斥。当前和聚焦问题组合的合同见 [第 16 节](#16单用途同源补文与聚焦的生产合同)。

声明包括准确 `sourceTaskRef`、`useRef`、原材料中的 `operationAnchor` 和有序 `fragments`。操作锚点保存原 `sourceRef` 及唯一连续原句。每个片段保存相对路径、文件摘要、UTF-16 起点和长度、片段摘要。范围和源码关联由获准计划选定。程序核查任务、用途、操作锚点、同源快照和物理字节，调用与写入的业务含义留给阅读。提交另一个操作或其他范围需要另一份准备身份。

Runtime 用现有已选源码 Reader 认证范围。Composition 在原紧凑包末尾追加片段并保留原编号。已交付同源、同位置、同文本的唯一出处复用原编号。准备回执保存原包摘要、选择摘要及两者与实际交付片段的映射，补文范围参与生成新的作用域和执行任务键。Material 保持回答字段并扩大新请求的出处枚举。未声明聚焦问题时保留同一配方的任务句。当前独立配方把新片段标为 `SUPPLEMENTAL_SOURCE_CONTEXT`，Schema 内容改变会派生新的 `$id`。两角色共用同一材料，正式重开按同一声明重新认证。旧合同和旧补文标签按原件重开。

历史 U111 来源的 journal 真实路径参与认证，并与它的原始预算绑定。测试只读使用真实保存的 U111 来源做生产准备。正式保存和独立重开使用模拟 Provider 与隔离的 Store 和账本，以便读取、整形及写出链路得到验证，同时避免给真实 U111 的账本增加测试记录。

正式 Java 17 构建已对真实 U111 重新准备一个增强包。原 349 个出处和对应正文保持，7 个新出处获准引用，出站输入从 240,457 字节增至 248,941 字节。两阶段输入、提示和 Schema 各自相等，执行任务键与历史盲读不同。回答解析器接收已登记出处及在现有字段中表达的两个角色和所属单据，并拒绝未登记出处。原 `linkApply` 和 `linkId` 方向在核验中保持。[真实材料准备回执](../../../.workspace/u111-write-evidence-zero-model-20261120/actual-u111-enhanced-preparation-receipt.json)

隔离的正式 CLI 验收得到两份分别保存的模拟候选。实发盲读未包含二轮首答，新 JVM 导出与发布目录同字节，双方角色引用、单头引用、明细追踪、原答和有效目录均逐值核对。错用途、错操作锚点、文件不在认证清单、错摘要及范围漂移均在派发前拒绝。旧的单次盲读续接回归通过。新构建重开真实 U111 原目录也逐字节一致，原超时和原答保持，真实账本为 205 次。模拟候选未采用。这一阶段只完成真实 U111 的准备和隔离模拟保存。后续真实增强包使用独立运行编号，验收见 §13.7。[模拟 CLI 核验](../../../.workspace/u111-write-evidence-zero-model-20261120/scripted-cli-acceptance-receipt.json) · [真实 U111 守恒](../../../.workspace/u111-write-evidence-zero-model-20261120/real-u111-conservation-receipt.json)

### 13.7 U111 真实增强包验收及结果边界

U111 的正式运行用 Sol／ultra、正常速度完成一次精读和一次独立盲读。两次实发输入、提示和 Schema 一致，盲读不含二轮首答。原紧凑材料的 349 处、对应正文和首轮原答逐值保留，只追加 7 处同源写入证据。两份原答各自与新 JVM 重开后的候选逐值相等。原超时及保护文件摘要保持，原共享账本从 205 到 207，两个候选均为 `NOT_APPLIED`，有效业务目录逐值保持。验证范围限于这一个用途。[正式目录](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/catalog.json) · [实际调用、出处和守恒回执](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/verification.json)

| 原答 | 单头引用 | 明细角色、各自归属及行级追踪 |
| --- | --- | --- |
| [补文前首答](../../../.workspace/procurement-u111-sol-formal-second-reading-20261120/raw-read.json#L1967) | `/ontology/relations/0` 为采购订单 → 请购单，保留成功返回请购单时写 `linkApply` 的条件。 | `relations/1`、`/2` 分别保存请购单包含来源明细、采购订单包含目标明细。`relations/3` 用不同明细候选作两端，方向为目标行 `linkId` → 来源行 `id`。 |
| [补文前盲答](../../../.workspace/procurement-u111-blind-check-retry-20261120/verification.aD6jph/raw-check.json#L2138) | `relations/0` 的方向与条件一致。 | `relations/2` 只保存通用的单据包含明细。`relations/1` 两端指同一明细类型，用文字区分目标采购行和来源请购行，保留相同的追踪方向。 |
| [增强首答](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/raw-read.json#L2261) | `relations/1` 方向与条件保持。`rules/4` 将 `linkNumber` 回退限定在其他成功返回。 | `relations/0` 只输出通用归属，`relations/2` 用同一类型及文字保留两端角色和方向。新增对后端赋值与插入的引用，`identities/2` 区分目标行自增主键与来源行 ID。 |
| [增强盲答](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/raw-check.json#L2426) | `relations/1` 的方向与条件正确。`rules/7/details/1/value` 的回退范围说宽。 | `relations/0` 只输出通用归属，`relations/2` 明写起点是采购订单目标明细、终点是所选请购单来源明细。新增对后端赋值与插入的引用。 |

**归属是模型表达遗漏。** 增强两答都只有通用归属边，行级追踪的 `details.relatedRefs` 均为空，因而本次没把两端各自的所属单头写成可单独取用的引用。这比补文前首答少了两条具体归属关系，补文前盲答已使用同等粒度的通用归属。原答在保存前就如此，新 JVM 保留了原值。现有格式允许多个普通关系，也可在共享类型的追踪关系中写两条端点说明，用 `details.relatedRefs` 各指向自身单头。§13.5 的正式解析探针已通过后一种表达。专用的端点角色或所属字段目前没有定义，所以仅看两个类型地址无法机械读出各自归属。下游应以模型实际提供的关系和说明为准，缺项保持可见。[现有格式和引用](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java#L125) · [正式解析探针](../../../.workspace/u111-write-evidence-zero-model-20261120/probe-receipt.json) · [候选分别保存](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1385)

**盲答的回退偏差只涉及一条候选规则。** 在 `linkBillListOk` 的非空明细分支里，查询返回 `200` 且有数据、子类型为请购单时，表单的 `linkApply` 写入所选来源单号。返回 `200` 的其他情况，包括无数据，才写 `linkNumber`。非 `200` 或请求失败时，这段回调没有给这两个字段赋值，已有字段是否存值需看调用前状态。增强盲答 `rules/7` 把“查询成功且为请购单”后的其他情况统称为回退，按该规则单独解释会误判失败分支。它自己的 `relations/1` 仍明确保留成功返回请购单的条件，和其余三答的单头主关系一致。补文前盲答记录的 `editAfter` 只检查 `linkNumber` 的重开编辑边界，本次仅增强首答保留。[实际回填分支](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L429) · [增强盲答回退规则](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/raw-check.json#L3354) · [增强首答的成功条件](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/raw-read.json#L3097) · [旧盲答重开编辑条件](../../../.workspace/procurement-u111-blind-check-retry-20261120/verification.aD6jph/raw-check.json#L2933)

**行级追踪有独立证据。** 选择器按所选请购单的表头 ID 取来源行。订单页面在异步查单头类型之前把来源 `id` 赋给 `linkId`，并按正数量条件保留目标明细。提交进入已验证的后端路径时，保存逻辑给目标行使用目标采购订单的 `header_id`，提交行的 `linkId` 通过 `StringUtil.isExist` 时，才把该值写入 `link_id`。因此错误规则不会改变行级引用方向，也不能用行级赋值推断类型查询失败后一定提交成功。增强包支持这条明细保存路径。单头 `linkApply` 的完整写入、来源行与来源单头的一致性约束、跨编辑行 ID、累计数量和并发限制仍在本包验证范围之外。[来源行查询](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/dialog/LinkBillList.vue#L353) · [带入来源 ID](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L443) · [后端来源字段](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java#L495) · [明细批量插入](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotItemMapperEx.xml#L113)

生产使用已实现的定向补文、同材料独立阅读和候选独立保存。框架校验限于结构、引用存在和来源认证。清晰的角色、来源和适用条件由各份原答提供，回答差异及遗漏保留在候选中。按这次证据无需改变输出格式，业务采用保持单独授权。

### 13.8 U111 单头 `linkApply` 的实际落库及材料缺口

原冻结快照可以追到采购订单的新增和编辑 SQL。用 `linkApply` 引用的是所选请购单的业务单号，写在目标采购订单的 `jsh_depot_head.link_apply`。结论来自已冻结源码和正式源码清单。这次四份模型材料没有覆盖完整写入链，§13.7 的结论因此限定为当时已送达的材料。[冻结源码清单](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/stores/runs/analysis-run--5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/steps/01-verified-source-inventory/source-inventory.jsonl)

| 环节 | 实际流转 |
| --- | --- |
| 表单和请求体 | `PurchaseOrderModal` 把 `linkApply` 注册为只读表单字段。选中明细且来源查询成功并确认是请购单后，回填所选单号。共享 `handleOk` 调用 `validateFormAndTables` 取得主表单和明细。采购订单组件将 `allValues.formValue` 合入 `billMain`，把 `JSON.stringify(billMain)` 放入 `info`，明细另放 `rows`。保存和保存并审核都走这条提交链，各自给 `billStatus` 设值。[表单回填](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L451) · [表单序列化](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L379) · [保存入口](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/mixins/BillModalMixin.js#L1180) · [表单收集](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/utils/JEditableTableUtil.js#L53) · [共享提交](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/mixins/JEditableTableMixin.js#L129) |
| HTTP 和 Controller | `request(formData)` 有 `model.id` 时发 `PUT /depotHead/updateDepotHeadAndDetail`，否则发 `POST /depotHead/addDepotHeadAndDetail`。两条路都把完整 `formData` 作为请求体。Controller 从 `DepotHeadVo4Body` 取字符串 `info` 和 `rows`，分别传到同名 Service。`linkApply` 在 `info` 里随单头交接。[路由配置](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L307) · [实际分发](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/mixins/JEditableTableMixin.js#L94) · [请求体](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/api/manage.js#L25) · [请求对象](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/datasource/entities/DepotHeadVo4Body.java#L5) · [新增 Controller](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotHeadController.java#L613) · [编辑 Controller](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotHeadController.java#L630) |
| Service | 新增和编辑都在事务中把 `info` 解析为 `DepotHead`。两者均拒绝 `linkApply`、`linkNumber` 同时非空，编辑额外要求原单状态是 `0`。新增执行 `depotHeadMapper.insertSelective(depotHead)`，编辑执行 `depotHeadMapper.updateByPrimaryKeySelective(depotHead)`。实体 setter 对非 `null` 值去首尾空白。[实体字段赋值](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/datasource/entities/DepotHead.java#L333) · [新增解析和检查](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java#L1211) · [新增写入](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java#L1281) · [编辑解析和检查](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java#L1321) · [编辑写入](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java#L1391) |
| Mapper 和列 | `insertSelective` 在 `linkApply != null` 时加入 `link_apply` 列和 `#{linkApply,jdbcType=VARCHAR}`。`updateByPrimaryKeySelective` 在同一条件下设置该列，通过目标单头 `id` 更新。提交对象中的 `linkApply` 为 `null` 时，新增省略该列，按 DDL 默认 `NULL`，编辑省略对该列的赋值。SQL 判断的是 `null`，空串仍会参与赋值。[新增 SQL](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L162) · [新增列](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L261) · [新增参数](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L368) · [编辑赋值及主键条件](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L635) · [主表列定义](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/docs/jsh_erp.sql#L166) |

逐次解码四份实际请求的 `inputBase64`，用引用映射核对完整送达正文。旧首答与旧盲答同为 240,457 字节、349 处出处，增强首答与增强盲答同为 248,941 字节、356 处出处。各阶段覆盖如下。[增强输入和来源回执](../../../.workspace/procurement-u111-enhanced-live-recheck-20261120/verification.FUK7ex/verification.json)

| 已实发材料 | 可以看到 | 缺的关键证据 |
| --- | --- | --- |
| 两份补文前请求 | `S6517` 中有表单回填、序列化 `info` 和新增及编辑的 URL，`S6505` 有通用 `httpAction`。`S6838` 和 `S6846` 是 `link_apply` 到 `linkApply` 的读回映射。 | 缺少共享保存方法的实际分发，以及两条 Controller、Service 和主表写入 SQL。 |
| 两份增强请求 | 原材料完整保留。`S350` 增加了新增 Controller，证明 `info` 和 `rows` 交给 Service。`S351` 从按单号取得已写单头 ID 开始，随后进入明细保存。 | `S351` 的起点已在主表插入之后。四份请求都缺少编辑 Controller、Service 解析 `info` 及两次主表 Mapper 写入的实际代码、主表写入 SQL 和主表列定义。新增的明细 `INSERT` 无法补上主表写入的证据。 |

判断写入证据是否闭合，应核对已选用途和保存分支的实际字段传递，从表单序列化、入口消费和对象绑定追到写入语句。读回映射和明细写入分别支持各自的结论。记录缺口时区分冻结源码中没有可用证据与源码存在但未进入本次出站材料。U111 本次属后者。静态源码说明成功事务中的写入行为，实际提交成功、查询失败后的具体取值及来源状态回写算法各有独立的验证范围。两端归属漏写与盲答回退偏差按 §13.7 保留，两份正式候选保持 `NOT_APPLIED`。

### 13.9 U111 实发 SQL 后仍漏写空值条件的诊断

#### 已证实的事实

重新解码四份实发输入并核对模型原答。新增两答收到相同材料，编辑两答也收到相同材料。两组提示都是相同的 3,702 字节，要求对同一个 U111 用途重新识别十类候选。实际 `scope` 只有来源、用途和输出身份，U111 仍登记为采购订单页面的 `GET /depotHead/list` 用途。首轮答的十类数组都为空，盲读也没收到本组首答。新增和编辑的精确 `operationAnchor` 保存在程序的认证回执中。提供给模型的是相应追加源码，任务提示没有把操作锚点变成独立的保存条件问题。[实际提示](../../../.workspace/u111-head-linkapply-zero-model.wOZDt5/edit-prompt.txt) · [新增实发及重开回执](../../../.workspace/u111-head-linkapply-real.8stD25/add/verification.json) · [编辑实发及重开回执](../../../.workspace/u111-head-linkapply-real.8stD25/edit/verification.json) · [实际任务构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1303) · [实发请求合同](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L592)

| 实发请求 | 确实送达的 Mapper 源码 | 对应原答 |
| --- | --- | --- |
| 新增，输入 264,386 字节，364 处源码、519 条导航 | `S364` 是最后一处源码，包含 217 行 `insertSelective`。`linkApply != null` 分别控制列名和参数。为 `null` 时省略该列，表定义给出默认 `NULL`。 | 首答引用了 `#{linkApply,jdbcType=VARCHAR}`，它就在条件内部，但结论只说字段被插入。盲答引用 `S362` 的列注释和 `S363` 的 Service 调用，未引用 `S364`。两答分别输出 85、95 条本体记录。[新增首答](../../../.workspace/u111-head-linkapply-real.8stD25/add/raw-read.json#L2140) · [新增盲答](../../../.workspace/u111-head-linkapply-real.8stD25/add/raw-check.json#L2242) · [Mapper 条件](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L261) · [参数条件](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L368) |
| 编辑，输入 262,852 字节，366 处源码、519 条导航 | `S366` 是最后一处源码，包含 108 行 `updateByPrimaryKeySelective`。第 97 行以 `linkApply != null` 控制赋值。为 `null` 时保留旧值。 | 两答都概述主表更新，单头关系引用的是 `S362` 的 `NULL DEFAULT NULL` 列定义，均未引用 `S366`。列的默认值不决定编辑如何处理旧值。两答分别输出 88、103 条本体记录。[编辑首答](../../../.workspace/u111-head-linkapply-real.8stD25/edit/raw-read.json#L2273) · [编辑盲答](../../../.workspace/u111-head-linkapply-real.8stD25/edit/raw-check.json#L2512) · [Mapper 条件](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L635) · [主表列定义](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/docs/jsh_erp.sql#L166) |

四份原答均为完整捕获，Provider 成功返回，其大小为 137,119 至 152,295 字节，低于 1,000,000 字节的应用捕获上限。正式重开保留了原答逐值内容。当前合同允许在 `conditions`、`details` 或 `rules` 写出文义及出处，通用结构允许未报告的条件，程序只做结构、来源地址及原答保存检查。四份原答都没有写出 `linkApply` 的实际非 `null` 写入条件、缺值后果和空字符串的区别。本次已有直接的原答遗漏证据。[现有表达字段](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java#L140) · [独立候选解析](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L3155)

#### 可能影响阅读的因素及证据强度

- **任务覆盖宽是已证实的配置事实。** 这次分别改变的是新增和编辑的补文范围。对模型仍是整份用途的候选识别，四答各产出数十条记录，提示只笼统要求保留适用条件。未有同材料的定向问题对照，无法把四次漏写归结为任务过宽。
- **证据组织有可见的接法缺口。** 写入 SQL 和前端保存片段按声明追加，`S364`／`S366` 在各自包的最后一处源码，重要条件位于较长 XML 语句内。实发的 519 条原导航未接到新增写入片段，追加成员的 `selectionRefs` 为空，只有 U111 的用途关联。正文和上下文均在包里，现有对照无法量化片段位置、长度或缺少导航的影响。[补文构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1183) · [实际追加位置与出处](../../../.workspace/u111-head-linkapply-zero-model.wOZDt5/verification.json)
- **标签不准确是确定的问题，标签导致漏写仍待验证。** 四段前端保存代码 `S357`–`S360` 被统一标为 `BACKEND_IMPLEMENTATION`／`CANDIDATE`。追加的 Mapper XML 也使用这套通用标签，原包已经有 `PERSISTENCE` 层的读 SQL。四份原答都实际引用过至少一处误标的前端片段，新增首答也引用了同标签的写 SQL。标签没有挡住引用。标签是否改变阅读侧重还缺单变量对照。[共同标签赋值](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1204)

#### 最薄验证方案

1. **对照只选编辑，单独改变任务焦点。** 如另行批准真实复验，只选编辑一条链，因为两份编辑原答都漏了实际更新 SQL。做两次新的独立读取。A 逐字复现实发编辑请求。B 只替换任务前缀，让模型追踪本次编辑时 `linkApply` 对应的主表列在什么输入条件下写入、各分支结果和各自源码依据。模型不看任何旧二轮答或另一组答案，问题中不提供判据答案。材料字节、出处编号和顺序、标签、首轮原答、Schema 和提示中的格式说明均相同。同用 Sol／ultra、正常速度、60 分钟时限，一组一次，初测上限两次并照实记账。
2. **先走零模型差异门。** 比较拟实发的两份完整请求，确认除了任务段外没有差异。现有 `source-scope-independent-reading` 生产计划选用途和补文，任务前缀来自固定资源，计划允许字段也没有这个粒度的任务焦点。因此焦点对照只作隔离实验，复用既有结构化 Provider、原答保存和预算方式，并在派发前核实相同的路由、参数和输入。历史隔离驱动的固定样本与时限仍按其原合同保留，不能直接把这次请求塞入其旧身份。对照请求及回答各保存，结果留作实验意见。[生产计划允许字段](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L17168) · [固定任务前缀](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L625) · [已有隔离调用与保存方式](../../../.workspace/procurement-model-profile-comparison-20261119/ProfileReadingExperiment.java#L65)
3. **读原答判断写入行为。** 人工按 `S366` 的 `if`、`SET` 和 `WHERE` 核对是否指向当前采购订单 `id`，送入的字段非 `null` 时才参与 `SET`，为 `null` 时保留旧值，空字符串仍满足非 `null` 判断。保住正确的单号指向。只引用 DDL 或只说主表更新仍是遗漏，不能以格式通过或引用正确代替业务结论。`linkId`、归属和查询回退保留现有完整答及其已记录局限，聚焦试验不要求重输出其他结论。[编辑 Mapper](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L635) · [字段 setter](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/datasource/entities/DepotHead.java#L333)
4. **按差异决定是否继续。** 若只有 B 给出正确完整行为，记为这个范围内的任务聚焦有效信号。一次配对不足以证明稳定，也不足以外推新增。若两答都对或都漏，保留任务聚焦未证。若只有 A 正确，记录本次焦点写法未改善及可能回退。任一请求失败照实保存，不自动重发。确有必要继续区分时，先固定问题、正文、编号、标签和 Schema，只改变已认证 SQL 的位置或阅读索引其中一种。检查标签时另起对照，只改已证错标的角色字段，保持其他内容相同。每组独立保留原始请求、原答和预算，避免同时缩范围、重排和改标签导致无法归因。

本节记录的是已有结果的零模型溯源及后续验证设计。既有正式结果仍是未采用候选，框架继续做证据组织、结构和引用核验。空值条件和回退的业务判断由阅读提供，既有合同及程序校验保持现行范围。

### 13.10 U111 编辑的聚焦阅读重复验证

沿 §13.9 的隔离方案，在首次配对后再做两组独立对照，每组原样一次、聚焦一次。四次均为新的独立会话，串行运行 Sol／ultra、正常速度，每次限时 60 分钟。零模型预检和实际发送回执共同确认，每份材料 262,852 字节，Schema 11,802 字节，均与首次配对逐字节一致。原样与聚焦之间仍只有一条任务说明差异，源码顺序、出处、标签及运行设置保持一致。两组均未提供旧二轮答或同组另一份回答。[零模型预检](../../../.workspace/u111-edit-focus-replication.uXE4ap/actual-request-preflight.json) · [任务差异](../../../.workspace/u111-edit-focus-replication.uXE4ap/wire-diff.json) · [四次实发、全部原答及账本回执](../../../.workspace/u111-edit-focus-replication.uXE4ap/verification.json)

| 配对 | 原样阅读 | 聚焦阅读 |
| --- | --- | --- |
| 首次 | 写了采购订单来源及 SQL 的 `WHERE id`，漏写 `link_apply` 赋值的非 `null` 条件和两种空值行为。[原答](../../../.workspace/u111-edit-focused-control.rdpnqi/original/raw-response.json#L707) | 用 `S366` 的 `if` 和 `SET` 分别说明显式 `null` 保留旧值、空字符串覆盖旧值。[原答](../../../.workspace/u111-edit-focused-control.rdpnqi/focused/raw-response.json#L606) |
| 复验第一组 | 报告了来源请购单号及字段含义，引用的是列定义，没有引用 `S366` 或写出两种空值行为。[原答](../../../.workspace/u111-edit-focus-replication.uXE4ap/group1-original/raw-response.json#L2144) | 区分最终 `info` 缺键、显式 `null` 和空字符串。引用 `S366` 说明显式 `null` 跳过该列，空字符串仍参与 `SET`。[原答](../../../.workspace/u111-edit-focus-replication.uXE4ap/group1-focused/raw-response.json#L603) |
| 复验第二组 | 报告了表头引用及字段映射，也只引用了 `link_apply` 的列定义，未引用 `S366` 或写出两种空值行为。[原答](../../../.workspace/u111-edit-focus-replication.uXE4ap/group2-original/raw-response.json#L2338) | 引用 `S366` 的条件写入，按目标 `id` 更新。分别说明 `null` 保留旧值和空字符串覆盖旧值。[原答](../../../.workspace/u111-edit-focus-replication.uXE4ap/group2-focused/raw-response.json#L695) |

核对以实际 `UPDATE` 为准。进入 Mapper 以后，`linkApply` 为 `null` 时不生成该列的赋值，旧值保留。传入空字符串时仍满足 `!= null`，事务成功时列值可被空字符串覆盖。三份聚焦答都保留了另一个相关边界：前端先把 `formValue` 合并到已有 `model`，所以表单缺键时最终 `info` 仍可能携带旧值。真正到达 Mapper 的属性为 `null`，才适用跳过该列的规则。实验是静态源码阅读，实际事务结果和表单在清空时送出的值没有运行见证。[实际 Mapper 条件](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapper.xml#L635) · [实体 setter](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-boot/src/main/java/com/jsh/erp/datasource/entities/DepotHead.java#L333) · [表单合并](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/preparations/source-preparation-staging/analysis-run:5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/source-preparation-blobs/jshERP-web/src/views/bill/modules/PurchaseOrderModal.vue#L379)

以同时说清 `null` 保留旧值和空字符串仍写入为通过标准，两组复验均为原样漏写、聚焦通过。计入首次隔离配对，原样为 0/3，聚焦为 3/3。相同材料上的改善在 U111 编辑中重复出现，支持用一个明确的字段写入问题做有界精读。三组均是先原样后聚焦，样本只覆盖这一用途和既定配置。证据位置、标签及执行顺序的独立影响仍未测量，结论范围保持在编辑。

本次账本由 213 增至 217，增加的恰为四个独立尝试，全部完成。109 份历史保护文件及原有每条账本记录的摘要一致，四份新结果保持 `NOT_APPLIED`。沿用现有回答字段、模型原答和隔离回执保存，这项验证没有引入专用业务校验或生产动作。[四次终态与守恒回执](../../../.workspace/u111-edit-focus-replication.uXE4ap/verification.json)

## 14．按明确问题发起第二轮聚焦补读

聚焦补读在已选用途的第二轮阅读中追查一个具体问题。U111 编辑的同材料隔离对照原样 0/3、聚焦 3/3，三组均先原样后聚焦。正式 CLI 已在该用途完成真实 Sol／ultra fast 双读，两个原答均读清两条写入规则。U110 的当前正式配方又实测了同源补文与聚焦组合，两个独立原答均读清单位字段的来源断点与下游影响。U110 同时补入两段原文并收窄问题，验收对象是该组合。两组用途的结论限于所测问题、档位和材料。 [U111 同材料对照](#1310-u111-编辑的聚焦阅读重复验证) · [U110 当前正式合同](#16单用途同源补文与聚焦的生产合同)

从源码重新采集的全链验收使用 `ALL_MODEL_RECORDS`，向 608 条已有记录提供独立意见，12 个首轮全空的 `LOCAL` 用途没有记录可进入该路径。按用途产生新候选是单独的精读入口，现有 U111 回执不能用于关闭全范围遗漏识别的验收。[从源码全链交付](../../reviews/ordinary-reading-material-contracts-delivery-20261117.md#质量比较与未通过项)

### 14.1 问题从哪来，何时补读

1. 操作者从已有原答、独立阅读的分歧或源码核查中选一个值得追问的遗漏或未知，按准确 `selectedSourceTaskRefs` 定位一个用途，在新私有运行计划中填入一条 `focusQuestion`。已保存的二轮原答和核查记录继续供人追溯。本次模型收到的是这个问题、已有首轮原答和认证过的源码材料。提问描述需查的操作、对象或字段和所需依据，答案由模型阅读后给出。例如可问“编辑提交时，这个来源字段在什么条件下写入哪条记录，各输入分支的源码依据是什么？”问题可来自不同业务，不需要一条已存在的实体或关系记录。
2. 当一个用途的宽题已经完成、具体问题仍值得查，且该用途自己的完整材料可用时，按明确授权准备一个新 `READ_CHECK_ONLY` 运行。在已有真实问题的情况下也可直接显式选择聚焦。范围限当前 `ontology-source-scope-independent-reading` 已支持的单个显式 `LOCAL` 任务，保留该任务原有全部 `useRefs`。计划为两个阅读角色预留 `maxNewStarts=2`，执行 `maxConcurrency=1`。普通用途阅读继续可用。空答、漏项或两答分歧照实保存，均无自动派发、自动重试或自动采用。
3. 缺了可定位的写入或调用证据时，可以先用现有 `writingEvidence` 机制认证同源片段，再使用带齐材料的冻结计划补读。可定位的证据包括查询和结果装配，例如字段声明与访问器。找不到准确片段、所有者或完整请求时，先报告证据缺口。正反对照固定在同一个材料版本，给问题和材料同时做变更时，不能把结果变化单独归给聚焦。[现有定向补文](#136-指定用途写入补文的生产接线) · [正式编辑计划原件](../../../.workspace/u111-head-linkapply-real.8stD25/edit/plan.json)

### 14.2 从实际代码推演到新进程重开

下表记录 U111 历史配方的迁入和重开行为。当前新计划以第 15、16 节为准，使用固定任务槽和派生 Schema ID。

| 生产环节 | 迁入前的输入与行为 | 本次接线和产出 |
| --- | --- | --- |
| `OntologyConfiguredRuntime` 接收并冻结计划 | `SeparatedBusinessPlan.parse` 对允许字段作精确检查。迁入前可声明选定用途、呈现身份、`writingEvidence` 和既有盲读续接。准备会冻结范围和目标摘要，新进程以同一准备路径重算并比较。 | 仅在上述用途合同和阶段接收可选的非空单行 `focusQuestion`，保留准确文本，沿现有出站容量门校验。将其交给范围及目标组装，重建时用已冻结计划传回同一实现。首批聚焦关闭 `savedReadingsFromRun` 的组合，旧的超时续接仍按原合同读取和执行。省略问题时保持原计划行为和字节。 [计划解析](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L17089) · [冻结](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L2669) · [重建](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L4487) |
| `OntologyReviewedComposition` 恢复材料并建立目标 | 按已选 `LOCAL` 的准确 owner 恢复保存的模型材料及原首答，验证原捕获和恢复值。已有补文按准确用途追加。范围身份带已有材料来源和补文摘要。 | 只在存在问题时把准确问题的 UTF-8 摘要加入 `scopeRef` 的身份输入，问题文本放入目标的私有 `sourceMap`。同一问题的两个角色共享这个范围，各有自己的原生任务键。原 `scope.outputTaskRef`、呈现身份和四字段输入保持。查询的 `secondReadingCandidates` 只增加可选 `focusQuestionSha256` 标明这一对是聚焦候选，问题原文可回查私有计划和请求。 [范围身份](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1037) · [材料和目标](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1275) · [候选投影](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1385) |
| `OntologyRefinementMaterial` 组装实际出站 | 读取固定任务前缀，再接原格式说明。已认证的完整用途材料与首轮原答按原有四字段编码，回答 Schema 从既有用途合同生成。 | 仅替换固定前缀中实验实际替换的那一句宽题，要求该句存在且唯一。保留其余提示、完整材料、顺序、编号、标签、紧凑表示、原首答及 Schema。新请求通过现有机制得到新指纹，问题改变不了来源范围或引用权限。无需修改固定提示资源。 [实际请求构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L592) · [实验的唯一替换](../../../.workspace/u111-edit-focus-replication.uXE4ap/wire-diff.json) |
| 现有 Loop、Refiner 和 Store 执行并保存 | `READ` 有可继续的结构结果后，现有 `CHECK` 用同一冻结目标盲读，请求不含本组首答。请求、启动及原答和处置按角色保存。 | 沿用正式双读。每个新聚焦计划最多两次启动，串行，按批准的现有模型配置和共享账本执行。合法空答可照常进入盲读。若首答超时或结构无效，后续按现有规则阻断或保留不完整处置。模型回答的空、错、分歧和未知按原样保存，保留 `NOT_APPLIED`。 [盲读和零派发恢复](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java#L583) · [实际留存原答](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessRefiner.java#L835) · [正式发布路径](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L5181) |
| 正式 Publisher、Reader 与独立重开 | Runtime 从私有冻结配置恢复目标，Composition 重新核两个角色的已保存请求、结果、来源与所属运行，Reader 重建并比较五文件。 | 准备和重开都把同一个冻结问题传入同一范围及目标构造。范围摘要、目标摘要和请求指纹共同绑定它，不另造一份冻结合同。关掉写进程后，新 JVM 沿 `artifact ONTOLOGY_CATALOG` 及 `ONTOLOGY_COVERAGE` 验证两答和出处。原答、原用途精读和旧正式业务产物各按自身运行保留，现有 Reader、Publisher 和文件集合继续使用。 [重开接线](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L4855) · [会话和原捕获重验](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L2990) · [五文件核验](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517) |

迁入前用固定 Java 17 构建调用实际计划解析器，正式编辑计划原件可读，只在内存副本加 `focusQuestion` 会被拒绝。迁入后用最终正式构建重新准备真实原件，原样、聚焦两侧分别与两组已保存实发请求逐字节一致。两侧的输入与 Schema 各为 262,852 字节及 11,802 字节，正文、编号和出处保持，聚焦提示多 146 字节。程序只校验计划形状、来源身份、材料、请求和引用，原答中的写入条件或其他业务判断仍由阅读给出。两份准备合计约 58.4 秒，进程峰值 RSS 约 1.28 GiB。这次只测了两份准备的合计开销，没有单独测量重开资源或全量吞吐。[正式编辑计划原件](../../../.workspace/u111-head-linkapply-real.8stD25/edit/plan.json) · [最终构建字节回执](../../../.workspace/second-reading-focused-supplement.IlKjPt/archived-u111-final-build-receipt.json) · [资源与守恒回执](../../../.workspace/second-reading-focused-supplement.IlKjPt/final-preservation-receipt.json)

首批聚焦接线修改 `OntologyConfiguredRuntime`、`OntologyReviewedComposition` 和 `OntologyRefinementMaterial` 三个已有生产文件。正式 Java 17 构建使用非采购夹具完成 fast 模拟双读及发布。新 JVM 复核五文件、公开目录和覆盖，两份聚焦候选各自与原答对应，采用数为零。第二答格式无效时，原始响应和有效首答仍可重开。篡改保存的提示会被拒绝。工程验证阶段的 22 项检查均通过，真实模型派发为零，单独的真实复验见 §14.4。[实施与验收](../../plans/second-reading-precise-identification-implementation.md#聚焦补读迁入)

fast 路径沿用现有原生任务记录，保存冻结请求、启动和结果记录、原答及预算终态。§14.4 的早期真实 U111 fast 运行在底层观察尚未接线时完成，原汇总为 `CAPTURE_GAP`。后继接线见 §14.5。历史运行继续按各自原件认证。[观察汇总](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L13390)

### 14.3 生产运行与验收合同

当前新运行按 [第 15 节](#15审计后续从首轮空答接入用途精读并简化准备) 从已认证的首轮 `LOCAL` run 和联合 run 生成计划。操作请求提供准确的 `sourceTaskRef`、预算和服务档位，可另加 `focusQuestion`、`writingEvidence`。当前配方由 CLI 生成完整类型化检查点引用和 Schema ID，历史计划中自己保存的 `presentationIdentities` 按原合同重开。执行前固定有该能力的正式 Java 17 构建，再依次运行 `inspect --prepare-second-reading-plan`、`start`、`execute-step`。写进程结束后，用新 JVM 查 `ONTOLOGY_CATALOG` 与 `ONTOLOGY_SOURCE_MAP`。

两角色的模型输入、提示和 Schema 逐字一致，各有独立任务键、启动回执、原始答复和处置。`completeSourceMaterials` 带认证过的材料，`firstReadingAnswer` 取已保存的首轮原答。保持补文选择时，改变问题只改任务句。改变补文选择时，新增片段和出处菜单，并重算 Schema ID。新运行在候选行带 `focusQuestionSha256`，原文从私有计划及真实请求查。候选、原有效视图和各历史运行独立保留，正式路径如下表和第 16 节。 [保存接口](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java#L124) · [实际任务槽](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L647) · [独立重开](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517)

| 运行发现 | 处置和验收边界 |
| --- | --- |
| 错用途、错出处、缺正文、范围或预算不够 | 通过 `start` 或现有准备检查记录具体阻断。从准确来源修复准备条件。旧配置的摘要仍按原件认证。 |
| READ 结构合法但候选为空或存在未知 | 可正常进行盲读。保留两份实际输出，业务核查按源码单独记录。 |
| READ 超时或结构无效 | 保留已发生的启动及终态或原答，CHECK 不派发。已有聚焦方案的两个预留槽仍受共享账本原合同约束。 |
| CHECK 缺答、超时或结构无效 | 保留有效首答、盲读尝试和可用原件。结果可为 `INCOMPLETE`。聚焦模式当前拒绝搭配 `savedReadingsFromRun`，原普通用途续接按自己的合同。未知 `STARTED` 保持待查。 |
| 两答有漏项或分歧 | 如实保留两份候选和已查明的差异。框架核请求所用的材料、身份、允许引用的来源编号及结构。此合同的候选解析只核格式和本答引用是否存在，模型填写的 `quote` 是否原样出自该编号对应源码，由验收时分别对照原文。两份候选继续保持 `NOT_APPLIED`。 [候选解析](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L3210) |

启动时保存的 `normalizedConfig` 包含 `timeoutSeconds`。本节原聚焦配方的 Provider 身份比较沿用原字段。第 15 节新配方在进入执行前比较冻结时限，逐次 `REQUEST` 记录实际进程时限。审计时的旧实现先同步写入管道，再限时等待。修正后将准确 UTF-8 材料短暂写入私有临时目录，通过标准输入交给子进程，从子进程启动后立即限时等待。临时输入与运行临时文件一并清理。[新执行时限比较](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L5916) · [进程写入及等待](../../../src/main/java/org/sourceanalysis/app/adapter/provider/ProcessCodexSubscriptionCommand.java#L143)

聚焦候选的正式交付依据是目录和覆盖 JSON。真实 U111 的历史响应还列出了 HTML 和 Markdown 键。它的 `derivedView` 为 `ontology-native-first-reading-view`，三个展示键会进入要求 `ontology-issue-guided-business-view` 的旧投影。第 15 节修正执行和查询的键宣告，精读候选返回目录、覆盖、准入和来源映射。全链已有记录意见的固定模板验收另有回执。[历史 U111 执行响应](../../../.workspace/u111-edit-fast-provider-observation.uqdwe8/execute.json) · [当前 CLI 键](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L4320) · [固定模板验收](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-template-and-export-verification.json)

### 14.4 真实生产验收与可外推范围

| 验收项 | 本次真实结果 |
| --- | --- |
| 运行范围和请求 | 只选 U111 编辑，一个 READ、一个盲 CHECK。Sol／ultra、fast，每次限时 60 分钟。两份正式保存的请求与既有聚焦材料、任务句、Schema 逐字相同，均未携带旧二轮答，盲读未收到本次首答。[首读请求](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/read-request.json) · [盲读请求](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/blind-request.json) |
| 业务判断和出处 | READ 原答 `/ontology/rules/0`、CHECK 原答 `/ontology/rules/2` 都引用 `S366`。冻结 Mapper 第 635 行按 `linkApply != null` 决定是否给 `link_apply` 赋值。到达 Mapper 的 `null` 保留旧值，空字符串仍参与写入并在成功提交后覆盖旧值。页面表单缺键与最终 `info` 缺键分别解释。[首读原答](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/read-raw.json#L462) · [盲读原答](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/blind-raw.json#L720) · [源码逐份核查](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/source-comparison.json) |
| 正式保存和重开 | 写进程结束后新 JVM 读出的目录与正式发布文件逐字一致。两答分别保存，`TWO_INDEPENDENT_CANDIDATES`，两份均保持 `NOT_APPLIED`。新 JVM 查询产生零派发，旧业务视图保持。[正式目录](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/catalog.json) · [覆盖](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/coverage.json) |
| 调用与历史 | 启动、已观察和结束各恰增两条，真实账本 217→219。134 份受保护原件摘要保持，采用数为零。[核验回执](../../../.workspace/u111-edit-focused-fast-live.Bs7wXZ/verification.json) |

正式复验只说明这个已选编辑问题的两份回答都正确，也表明同一机制能按原格式保存并独立重开。代码夹具证明选题、材料和保存接线可跨业务复用。表单实际清空时会送出哪种值、事务实际执行、其他用途的回答质量及全量资源消耗仍各有独立的证据要求。后续按真实问题有界使用，继续逐份核对模型回答与来源。

### 14.5 fast 逐次进程回执

第二轮用途精读在 fast 分支复用普通档使用的私有观察回调。Provider 按工厂选择的进程方式挂载观察，`FAST_PROVIDED_MATERIALS` 保持实际 `service_tier="fast"` 和 `--enable fast_mode`。每个角色保存自身的 `REQUEST` 与 `OUTCOME`，两份回执以同一个调用 ID 和原生任务绑定连接。绑定包括运行、任务角色、输入指纹与物理启动键，分别对照冻结请求、原答和原共享账本。已有未接观察的 fast 调用者沿用其工厂入口。[Provider 工厂](../../../src/main/java/org/sourceanalysis/app/adapter/provider/CodexSubscriptionStructuredProvider.java#L31) · [Runtime 路由](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L13299)

汇总中的 `CAPTURE_COMPLETE` 表示本次汇总列出的角色均有匹配的过程回执，具体进程终态和模型原答分别查询。汇总写成且所列角色缺回执时显示 `CAPTURE_GAP`。汇总本身写入失败时可能没有汇总文件，同样属于观察缺口。进程日志保存方式、诊断上限、发布与独立读取合同沿用现有实现。旧运行按已保存汇总读取。证据和提示由 Skill 按获准任务和问题传递，源码对照用于人工验收模型结论，聚焦候选保持 `NOT_APPLIED`。[汇总实现](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L13376) · [Skill 生产操作](../../../skills/source-analysis/references/ontology-analysis.md#focus-on-one-question) · [实施与验收](../../plans/second-reading-precise-identification-implementation.md#聚焦补读迁入)

后继 U111 编辑真实闭环已验证。首读和盲读各有一组 `REQUEST`／`OUTCOME`，运行、角色、指纹、物理启动键和独立调用 ID 对应正确。两组实际参数都是 `gpt-6.1-sol`、`ultra`、`service_tier="fast"`、`--enable fast_mode`、3,600,000 毫秒。逐次核对输入和 Schema 字节摘要、原答摘要及进程退出状态后，汇总为 `CAPTURE_COMPLETE`。新 JVM 输出与正式目录同字节，查询零派发，真实账本启动、观察和结束均从 219 增至 221，159 份保护原件保持。旧 `CAPTURE_GAP` 原件仍按旧值读取。[进程回执与守恒核对](../../../.workspace/u111-edit-fast-provider-observation.uqdwe8/verification.json) · [新正式目录](../../../.workspace/u111-edit-fast-provider-observation.uqdwe8/catalog.json)

两份新原答各自引用冻结 Mapper 的 `S366`。达到 Mapper 的显式 `null` 跳过 `link_apply` 赋值并保留旧值，空字符串仍满足非 `null` 条件，成功提交时写入。首读和盲读对这两点的静态源码判断均通过。真实端到端验证范围是这一条编辑用途和正式识别流程。两份候选均未采用。[逐份源码核查](../../../.workspace/u111-edit-fast-provider-observation.uqdwe8/source-comparison.json)

## 15．审计后续：从首轮空答接入用途精读并简化准备

本节记录新的单用途 CLI 交接及请求准备合同。框架负责组织证据、驱动两次独立阅读、检查基本结构和引用、如实保存。业务事实及遗漏由阅读报告。正式 CLI 已使用真实 U110 空答和两份归档二轮原答，在同路径隔离副本中完成两次模拟调用、正式发布和新 JVM 重开。全范围精读、自动采用、采集、首轮提示和 Schema、HTML 输出及模板均在本节实施范围之外。本节与第 10、13、14 节的历史复验并存。[原实施计划](../../plans/second-reading-precise-identification-implementation.md#审计后续cli-交接与用途精读减负)

### 15.1 用真实空答推演正式消费者

样本为采购订单选择来源销售订单 U110。首轮 `LOCAL` 任务为 `ontology-use-local-5571a113124f1bff62c909b294a900d1f8540d545f56323ae62a3a4e59719fa7`，首轮 run `analysis-run:1d82bbd4152870e1995b777bd64a6f2844b604a3421de646759fff6bfdc95718`，联合 run `analysis-run:213deacae2c16963889c1dcfc1482fd0dcf6683172864fb78ccca36b0d24405c`。这些值只用于核对历史原件。新计划按实际 run 及用途选择。[首轮正式结果第 20 行](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/stores/runs/analysis-run--1d82bbd4152870e1995b777bd64a6f2844b604a3421de646759fff6bfdc95718/steps/06-flow-interpretation/modules/12-ontology-single-recognizer/ontology-single-results.jsonl#L20) · [实际二轮计划](../../../.workspace/procurement-sol-formal-second-reading-20261119/plan.json)

| 环节 | 从真实文件追到的输入和行为 | 新接线的验收 |
| --- | --- | --- |
| 首轮结果 | 解码私有 `ontology-raw.json`，JSON 值与保存 `outcome.response` 相同。十类本体数组均为空，结构及合同通过，范围说明照存。旧 `ALL_MODEL_RECORDS` 没有此任务的记录可出题。 | 用任务和出处选范围。合法空答可准备，缺捕获、失败无答和来源错配分别拒绝。 [首轮原答包](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/journal/model-jobs/1d82bbd4152870e1995b777bd64a6f2844b604a3421de646759fff6bfdc95718/ontology-single-entry/dd1d97dad02d7d3d40821b731458de293dc42dc055661419f09084df278b750c/ontology-raw.json) · [用途规划](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologySecondReadingScopePlanner.java#L204) |
| CLI 交接 | 首轮与联合两个 CLI 的 `outputs.checkpoint` 与成功的精读计划在 run、步骤、模块名、模块号、收据 ID 及摘要上相符。摘要缺 `moduleArtifactRoot` 和类型化对象，且计划读取器要求规范 JSON 字节。原运行使用 Java 助手调用已有 Store 和 Codec 完成。 | 新只读 CLI 用这两个返回的 run 生成 `firstReadingCheckpoint` 和 `jointReadingCheckpoint`，输出可直接供现有 `start --refinement-plan` 使用的规范计划字节。只加一个摘要字段仍缺规范计划组织。 [实际辅助命令记录](../../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/operational/second-plan-configuration-calls.json) · [严格引用解码](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyPublicationSupport.java#L623) |
| 精读与发现 | 现有正式入口按用途恢复首轮捕获和紧凑材料。历史 U110 实发两份 240,559 B 输入，材料、提示、Schema 相同，各自有独立任务键，盲读输入有原首轮空答，没有本组二轮首答或更旧二轮答。首读原答 87 条、盲读 97 条，两份都写出了采购订单与来源销售订单的关系。 | 复用原材料、来源与首答。模拟 Provider 捕获两角色的真实请求，分别输出可解析的新候选；用历史两份原答作回归载荷时标明回放，条数及采购内容都不是生产判据。 [正式运行与源码对照](../../reviews/procurement-sol-formal-second-reading-20261119.md#原答与源码核查) · [盲读构造](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java#L583) |
| 保存与重开 | 既有 `execute-step` 保存两份候选，分别等于各自原答，均为 `NOT_APPLIED`。独立 JVM 的 `ONTOLOGY_CATALOG` 与正式目录逐字节相同，SHA-256 为 `3e131a13d466b8d86cd49230e6d444204e17163ba79d912cbcb967637973549c`。 | 沿原 Publisher 发布五文件，新 JVM 认证父引用、原答及来源、重建并核对五文件。候选各自可查，原业务视图逐值保持，独立重开零派发。 [首读原答](../../../.workspace/procurement-sol-formal-second-reading-20261119/raw-read.json) · [盲读原答](../../../.workspace/procurement-sol-formal-second-reading-20261119/raw-check.json) · [新 JVM 目录](../../../.workspace/procurement-sol-formal-second-reading-20261119/final-catalog.json) · [Reader 消费者](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517) |

固定新 JAR 的正式 CLI 生成真实 U110 计划，两个角色的 240,559 B 业务输入与归档请求逐字一致，共用新提示和派生 Schema。实际模拟 Provider 分别返回已归档原答。首读 87 条、盲读 97 条，均为 `NOT_APPLIED`，继承业务视图保持。新 JVM 重建五文件，目录与来源映射的 CLI 查询值分别与正式文件同字节。引文保留各自在材料里的 `S…` 编号，沿首轮捕获的 `sourceLocators` 查到冻结文件和范围，154 与 146 处引文全部可回取。目录的 `physicalSources` 使用 `native-source:…`，继续承载父视图的物理出处。[U110 实际计划](../../../.workspace/u110-same-path-replay.iGpj5z/output/plan.json) · [正式重开目录](../../../.workspace/u110-same-path-replay.iGpj5z/output/catalog.json) · [来源映射](../../../.workspace/u110-same-path-replay.iGpj5z/output/source-map.jsonl) · [引文定位](../../../.workspace/u110-same-path-replay.iGpj5z/output/source-locations.json)

隔离环境的 Store、源码和账本副本使用冻结配置中的原绝对路径。正式准备重开旧冻结时会检查历史 launcher、Node 和 helper 路径，隔离环境从宿主提供只读副本，新的 Provider 仍唯一绑定本地模拟程序。执行观察使用容器的回环主机名。宿主归档及全部真实账本无差异，副本账本的启动、观察和结束均从 221 增至 223。独立重开无新事件。[隔离启动与挂载](../../../.workspace/u110-same-path-replay.iGpj5z/launch.sh) · [守恒回执](../../../.workspace/u110-same-path-replay.iGpj5z/output/conservation.json)

U110 的有限真实验收已完成。正式 CLI 使用 Sol／ultra fast 串行各执行一次首读、盲读，完整业务材料均与归档一致，两个角色都未看到旧二轮原答，盲读未收到本组首答。新两答在单头 `linkNumber`、明细 `linkId`、待采购数量、预填金额与提交金额上均与冻结源码一致。新首读把明细来源单独写成类型化关系。后端数量及采购参考价的形成代码未交付给两次阅读，保存和状态回写也继续未决。新配方与旧答的速度同时变化，此单用途结果只能支持所核业务项的验收。两份原答和候选分别正式保存，新 JVM 重开零派发，真实账本从 221 增至 223，原历史摘要保持。[实发与账本核验](../../../.workspace/u110-standalone-fast-live.TcxNzE/output/verification.json) · [四份原答与冻结源码对照](../../../.workspace/u110-standalone-fast-live.TcxNzE/output/business-comparison.md)

### 15.2 先补 CLI 交接，沿用现有生产链

现有只读 `inspect` 支持 `--prepare-second-reading-plan ABS_REQUEST_JSON`。`--run` 取本次实际首轮 `LOCAL` run，输入文件只声明 `jointRun`、一个准确 `sourceTaskRef`、现有预算与 `serviceTier`，以及需要时的已有单行 `focusQuestion`、`writingEvidence`。`inspect` 使用同一现有配置打开准确 Store，从保存输出取得真实类型化检查点，通过现有 `metadataNode` 和 `metadataModuleReference` 对读后写规范字节到 stdout，写入计划文件由 shell 重定向完成。生成入口与新请求配方同批启用。U110 已保存的旧计划用于逐字兼容基线，仍由原 `start` 和 Reader 消费。现有 CLI 摘要字段继续提供同样的摘要。[当前 Runtime 分派](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L850) · [现有 CLI 摘要](../../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResult.java#L362) · [现有元数据 Codec](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyPublicationSupport.java#L603)

首批沿单用途 `READ_CHECK_ONLY`。`readingBudget` 沿用 `maxNewStarts=2`、`maxConcurrency=1`，`serviceTier` 为获准的 `default` 或 `fast`。新命令的 stdout 只写现有 Codec 生成的计划 UTF-8 字节，包括 Codec 对结尾的原约定。下面的 `SECOND_RUN` 取 `start` 的实际返回，另起 JVM 查询正式文件。

```text
bin/source-analysis --config CONFIG inspect --run LOCAL_RUN --prepare-second-reading-plan REQUEST_JSON --format json > PLAN
bin/source-analysis --config CONFIG start --target ontology-refinement --refinement-plan PLAN --format json
bin/source-analysis --config CONFIG execute-step --target ontology-refinement --run SECOND_RUN --refinement-plan PLAN --format json
bin/source-analysis --config CONFIG artifact --run SECOND_RUN --key ONTOLOGY_CATALOG --max-bytes LIMIT
bin/source-analysis --config CONFIG artifact --run SECOND_RUN --key ONTOLOGY_COVERAGE --max-bytes LIMIT
```

生成时认证两个已保存输出的拥有者、任务种类、同一源码、入口范围及声明任务，并核实所选 `LOCAL` 在正式首轮结果中有响应行。存在响应而本体为空是可精读的范围。只有任务登记、实际没有响应行时返回失败，stdout 无计划。错 Store、调换两个 run、跨来源或未发布也会拒绝。外部输入只指定范围和控制字段。准备只创建可供解析的计划，零预算绑定和预占、零状态变更、零派发。正式 `start` 按当前合同重新认证引用、权限、预算及运行条件。`execute-step`、保存和新 JVM `artifact` 沿现有入口。[计划生成与正式响应核验](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L880) · [现有计划解析](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L17029)

从准备到重开均使用同一个具备该能力的固定正式构建。启动前同时设置 Java 17 路径、正式运行声明及其期望摘要，并从该构建的 `capabilities` 确认 `--prepare-second-reading-plan`。默认声明和原隔离声明有各自的构建绑定。U110 的实测使用显式验收声明，具体选型和复验见第 16 节。Java 与 Skill 根据指定构建和实际 CLI 返回工作。[启动器选择和校验](../../../bin/source-analysis#L45) · [本批验收声明](../../../target/ontology-runtime/source-analysis-standalone-second-reading.properties)

### 15.3 四项简化与保护边界

| 审计发现 | 最小新路径 | 必须保留及验收 |
| --- | --- | --- |
| 提示按两段中文原文查找和截取 | 新配方为 `requestRecipe=source-scope-reading-task-slot`。二轮提示有自己的输出说明及任务位置，按计划放入用途任务或聚焦问题。聚焦时允许无关类别留空。资源摘要、配方和题目进入冻结及请求身份。 | 历史精读、聚焦的原资源、中文截取、精确提示字节及摘要保留。新准备在首轮提示改措辞或缺旧中文标记时仍可成功。两角色的材料、任务说明及 Schema 逐字相同。 [当前组装代码](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L629) · [二轮提示资源](../../../src/main/resources/prompts/evidence-ontology/source-scope-independent-reading/standalone-task.zh.txt) |
| 所有新用途手填 `presentationIdentities` | 新配方禁止手填 Schema ID。沿现有 Schema 转换和来源菜单，完成任务引用、类型和补文允许列表后，对移除 `$id` 的最终规范 Schema 计算 SHA-256，写回确定的 `urn:source-analysis:second-reading:<sha256>`。配方加入新范围身份，同一配方的两角色共用模型输出地址，各自持有正式任务键。 | 旧计划声明的 `$id`、标题、选定映射、原输出地址和旧范围哈希公式原样认证。当前发布先消费 `PreparedStandaloneSourceScope`。只有历史回退分支以 `presentationIdentities` 选择旧协议。新 Schema 保持结构和允许范围。相同规范 Schema 派生同一 ID，追加获准出处也纳入摘要。 [现有外填 ID](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1270) · [当前重开分派](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L4957) |
| 单用途准备先展开父批次，且同次操作重复恢复 | Runtime 通过 `NativeReviewScopePreparation` 交接同次已认证的所选材料和目标，Composition 用它完成收据和发布验证。隔离检查在两份模拟回答保存后移开原材料，旧路径发布失败，新路径通过。 | 缺件时新 JVM 仍拒绝，恢复后重开成功。完整父业务视图和两边来源仍有消费者，保留父视图和现有 64 MiB 选择／8 MiB 单行上限。提前裁剪全局职责规划尚待证明等价。本次只验证消除同次所选材料重复恢复，未测得可外推的峰值内存收益。 [同次准备交接](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L4950) · [直接反例](../../../.workspace/second-reading-cli-audit.Lt307z/a2-red.log) · [通过记录](../../../.workspace/second-reading-cli-audit.Lt307z/a2-green.log) |
| 新增补文统一写成 `BACKEND_IMPLEMENTATION` | 新配方的补文如果复用原材料中的同一物理单元，就原样保留原角色和编号。新增片段统一以中性 `SUPPLEMENTAL_SOURCE_CONTEXT` 表示已认证、由这次计划选择的上下文，沿现有候选技术状态、角色列和来源登记。处理的技术含义限于选送来源，业务归属交给阅读。 | 历史已经冻结的错标签字节保持。新片段仍核源码快照、任务和所选用途、原操作锚点、文件摘要、片段摘要及准确偏移；保留原出处和同一物理位置复用。只有新 Schema 真实允许的编号可引用。验证一对前端片段和 Mapper，字节及作用域保持，错误物理来源被拒。 [补文认证](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1119) · [现有角色赋值](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1222) |

同一用途、同一材料选择下保持 `schemaVersion`、`scope`、`completeSourceMaterials`、`firstReadingAnswer` 四字段出站形状及紧凑表示。原正文、编号、顺序、调用、条件、首答和引用权限逐值保持。新配方的提示、Schema 呈现元数据和新增补文的技术角色是预期差异，另记实际字节数，避免把 Java 减量误计作模型上下文减量。发布沿用同一五文件和 Reader。旧按记录意见、旧精读、旧聚焦及普通盲读续接继续按各自冻结身份重开，不把历史补成新版本。模型的遗漏、空答、分歧及未知保留原状。程序保持授权范围、解析、引用、身份及出处编号的检查，业务语义、原答引文是否充分由验收按实际出处核对。禁止为样本发明新规则或自动采用。

### 15.4 其他已证实的交接与运行差额

- **时限**分两处。Runtime 进入新配方执行前比较已冻结配置与当前配置的时限，旧记录和旧超时续接按原约定。现有 Provider 在进程启动前写成私有输入临时文件，消除启动后阻塞在输入管道的路径。从子进程启动后限时等待，准备输入及版本检查发生在启动前，终止确认和清理发生在等待后。实际启动、确认结束和未知终态沿用原账本规则。[新配方配置比较](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L5916) · [限时等待](../../../src/main/java/org/sourceanalysis/app/adapter/provider/ProcessCodexSubscriptionCommand.java#L180)
- **CLI 能力与可读键**从实际分派对齐。能力说明写清只读准备、`LOCAL`、聚焦与 `default`/`fast`。用途精读执行和查询只宣告 Reader 能读的键，先完整核通目录、覆盖及已支持的结构化键。第 14 节已定位的展示键由返回清单收窄解决，现有 Renderer、HTML、模板及普通全链导出保持。实际进程回执缺失按观察缺口记录，不用来阻止保存业务候选。[现有 CLI 广告](../../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilities.java#L29) · [当前 Reader 分派](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2583)
- **前端动态地址和 SQL 排序投影**归技术材料设计。显式映射还须能验证目标应用，SQL 正文已有排序但结构化投影未补。两项据实留为上游已知缺口，本计划的调用链样本全用现有材料，不重采集。[动态路由边界](../../../src/main/java/org/sourceanalysis/app/analysis/material/EntryEvidenceAssembler.java#L994) · [SQL 排序设计](../../analysis-steps/04-proven-code-facts.md#7-本轮sql排序投影修正目标待实施)

## 16．单用途同源补文与聚焦的生产合同

### 16.1 用途、输入与职责

当宽题结果有一个可定位的空缺、分歧或证据断点时，选一个已经保存首轮原答和材料的 `LOCAL` 任务，沿真实数据路径提出一个中性问题。首轮答复可以是合法空候选。程序负责核准用途、组织材料、限制引用、分别保存。业务解释、分歧和未知由两份独立原答与人工源码核验体现。U110 和采购字段只用于验证这个通用合同。

| 操作 | 输入 | 可观察产出和继续条件 |
| --- | --- | --- |
| 选题 | 保存的首轮与联合检查点、准确任务和操作锚点 | 记录待解问题及手头缺证。如果原材料已经覆盖证据链，保留原有 `writingEvidence` 选择，只加 `focusQuestion`。 |
| 补材料（需要时） | 同一冻结快照内的连续原文、旧材料内的唯一操作原句 | `writingEvidence` 保存原任务、用途、原 `sourceRef` 和原句、有序片段。每段绑定相对路径、文件 SHA、UTF-16 范围和片段 SHA。保留原材料、原编号和前置。无法核准的片段在实际准备时拒绝，报告具体差额。 |
| 生成计划和准备请求 | `inspect --prepare-second-reading-plan` 的选择文件和固定构建 | 选择文件有 `jointRun`、`sourceTaskRef`、`readingBudget` 和 `serviceTier`，按需要附两个可选字段。CLI 从真实保存输出生成规范计划和完整引用，生成计划产生零运行写入和零派发。实际准备另核来源、片段、作用域、容量与预算。 |
| 双读 | 同一规范计划、同一配置和获准共享账本 | `READ_CHECK_ONLY` 串行，最多两次真实启动。READ 有可继续的结构结果时，用同一冻结材料独立触发 CHECK。两次可见材料、提示和 Schema 相同，执行任务键不同。两次都只携带该任务已保存的首轮原答，已有二轮答复和本轮另一答复留在各自原件。 |
| 保存和独立重开 | 原生请求、各自原答与终态、准确来源、正式发布 | 保存两份候选及各自摘要，状态 `NOT_APPLIED`。读方由新 JVM 重建并核对正式文件，查询目录和来源映射。比较前后账本、原件及继承业务视图。原运行的宽题和聚焦候选各按其运行引用读取。 |

命令及模型配置见 §15.2 与实施计划。[U110 实际选择文件](../../../.workspace/u110-unitid-focus-zero.aadozb/selection.json) 可以核到原锚点、范围和准确聚焦问题。运行时选 `source-scope-reading-task-slot`，CLI 负责生成引用与身份。补文按有序声明追加，中性标签 `SUPPLEMENTAL_SOURCE_CONTEXT`。同源、同位置、同文且已可见的唯一出处复用旧编号。新增编号只追加到出处枚举，回答结构沿用原合同，派生 `$id` 随其内容改变。题目摘要和补文摘要分别绑定运行范围，生成新的角色任务键。保留当前输出身份、题目外的提示和来源边界。 [操作入口](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L880) · [补文资格与认证](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1101) · [提示与 Schema](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L641)

### 16.2 用 U110 倒查契约

U110 第一次真实精读的原材料长 240,559 字节，有前端明细请求和回填链，缺少对应 Controller、Service 和 Mapper 的统计及参考价路径。宽题增强包沿原材料里的 `S6510` 增加 19 处同源片段，实发 259,552 字节。两答均找到已采购数量和参考价的来源，也读到换算函数。SQL、实际结果映射及明细 DDL 已在包中，DTO 字段和 getter/setter 缺失。两份宽题原答都没串起这些证据来追问查询是否给 `unitId` 赋值。聚焦运行沿同一锚点再追加同一 DTO 的两段原文 157 字节（`S369`、`S370`），只替换任务句。实发 259,983 字节，增量 431 字节含材料包装。368 个原出处、274 段正文、原首答和原范围逐值相同。 [增强宽题回执](../../../.workspace/u110-detail-fast-live.1BRfZf/output/verification.json) · [聚焦准备逐项检查](../../../.workspace/u110-unitid-focus-zero.aadozb/verification.json)

| 用户验收点 | 此次实际结论 |
| --- | --- |
| `unitId` 和换算 | 两答均沿 SQL 投影、两层 result map、DDL 和访问器确认 `unitId` 没有赋值。按冻结链，Controller 查不到单位配置。部分采购的已采购量保留基础单位的 `basic_number` 汇总。 |
| 待采购量和金额 | 两答均追到前端先筛选、再相减、再用参考价重算金额。操作单位与基础单位不同时可能误筛或算偏，影响行金额、预填金额和提交合计。具体订单、倍率、计价单位、实库和实际差额仍未知。 |
| 原有结论 | 两份聚焦回答都复述了采购行金额、预填与提交合计，两份的关系数组为空。原单头 `linkNumber`、行级 `linkId` 和列表财务口径在宽题原答及其原目录供查。原出处也在新请求，继承业务视图逐值通过。 |
| 保存和账本 | 只调用 U110 的两次 Sol／ultra fast，每次限时 60 分钟。两答各自保存并能由新 JVM 独立重开。36 和 37 处引文均能在各自获准的冻结范围连续定位。候选均为 `NOT_APPLIED`，225→227 次，重开零派发，3,460 个旧原件摘要相同。两角色的实际进程各约 4 分半，本次没有全量吞吐或内存收益测量。 |

这是组合实证，单独换任务句、单独补访问器的贡献没有实测。允许回答空数组和明确未知，聚焦答复不承担重新识别全部本体的义务。引用允许范围和类型结构由生产检查，业务判断和具体引文的连续性按每份原答核源。没有由此推广全范围、提高准入或把静态风险写成已发生的数据问题。 [U110 真实逐份对照](../../../.workspace/u110-unitid-focus-live.tj0lVh/output/business-comparison.md) · [正式目录](../../../.workspace/u110-unitid-focus-live.tj0lVh/output/catalog.json) · [账本及重开](../../../.workspace/u110-unitid-focus-live.tj0lVh/output/verification.json)

### 16.3 实施边界

目标状态已由固定 Java 17 构建的真实 U110 聚焦运行达到。实施按原 [实施计划的当前单用途验收](../../plans/second-reading-precise-identification-implementation.md#当前单用途同源补文与聚焦的实施与验收) 复用现成接线。旧默认构建或其他部署先核能力及摘要。原默认构建的选择策略、历史发布、历史配置、旧续接、采集及首轮回答保持各自合同。模型再次读取同一业务时，业务质量需要逐份核查，工程重建遵循确定字节。没有新采集、重试框架、特殊业务校验或默认重发。已有真实运行无需再派发即可重开和证明组合现状。 [双向审计与端到端推演](../../reviews/u110-focused-second-reading-bidirectional-audit.md)

## 17．关系端点就地展示、单用途追问和同一对象入口

基线是 11 月 29 日一键运行的正式目录。该目录的普通二轮保存逐记录意见，状态为 `NOT_APPLIED`。本节分别解决三个问题：准确交付关系的现有端点，复核既有材料里的一个业务断点，以及让经过确认的同一对象有共同入口。程序负责引用、来源和展示，业务同一性仍须有明确结论。三个问题可以独立验证。 [正式目录](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/exports/ontology.json)

### 17.1 普通核对把实际端点定义放在关系旁

同一份普通核对请求同时包含商品列表与进销存统计的首轮材料。两个任务各自有 `/ontology/entities/1` 和 `/ontology/entities/2`。类别、单位两条关系均正确指向商品列表任务，盲答却把它们解释为进销存任务的仓库和初始库存。两份定义都已送达。现行普通出站记录只直接展示关系的类型化引用，模型需要跨任务查找定义。 [实际盲核对请求与原答](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/journal/model-jobs/9ade5a6bf1fd05cb2fb6e2b1ec8f642acde9c5a21e5683f2e96cf430332f50c9/ontology-refinement/scoped-live-check-67f128b03f1d028fffd929a74a783689942f3bdd6f36f16af1275e341b1a6909/ontology-outcome.json)

| 接点 | 输入和输出 |
| --- | --- |
| 普通材料准备 | 从每条现有关系取 `fromEntityRef` 和 `toEntityRef`。按完整的任务、类别、路径查已交付的定义。同任务已随记录交付的定义从 `records` 查，前置任务的定义复用 `OntologyRefinementMaterial.materialReference`。两处都保留实际地址。 |
| 就地展示 | 在 `providedEvidence.endpointDefinitions` 交付原名称、原 `meaning`、原引用和定义位置。相同完整引用只展示一次定义，用 `usedAt` 标出每条关系的起点或终点。缺失或不唯一时保留准确状态，前像也保留。 |
| 独立核对与重开 | `saved-model-with-native-record-refs-and-endpoint-definitions` 冻结新请求表示，两角色使用同一投影。问题范围和任务编号沿用此前的逻辑身份，提示与 Schema 因此保持原字节。新请求的实际字节参与指纹。冻结保留基础材料和确切投影选择。保存和 Reader 认证该基础材料，再用相同投影重算端点展示，与实际出站逐值比较。旧保存请求按原表示重建，原候选记录和既有引用范围各沿其合同。 |

旧端点展示依赖 `role`，并会改写证据表示。以原正式构建在两份真实请求上调用旧逻辑均得到 0 份展示。隔离推演只为两条目标关系增加三个定义、四个端点位置，两请求各增 1,337 字节。真实请求同组有五条关系，生产投影一并说明其端点。实际请求分别为 295,599→298,259 字节、295,600→298,260 字节，六份定义覆盖十个位置，删除新增字段后与旧请求规范字节相等。提示词、回答 Schema 和原任务编号相等。模型判断的变化留待后续真实复验。 [新构建请求对照](../../../.workspace/section17-20261129/green.log) · [解析和展示](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L999) · [普通目标组装](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L973)

真实首轮与联合发布的隔离副本完成 76 组 Fast 模拟双读，保存原 152 份答复。正式 CLI 经初始读核对续接发布，新 JVM 独立拿到目录、覆盖、准入和来源映射。原结果的 149 个对象、150 条关系及 901 条意见均保持，原两条商品分歧仍按 `NOT_APPLIED` 保存。来源映射中的原答、原地址和物理来源一致，4,513 个宿主原件及真实账本摘要保持。将回执里的商品类别替换成同编号仓库时，Reader 拒绝重开。旧真实目录用同一修复构建仍能逐字节重开。 [发布与新进程回执](../../../.workspace/section17-20261129/isolated-all-record/output/verification.json) · [守恒记录](../../../.workspace/section17-20261129/isolated-all-record/output/conservation.json) · [篡改拒绝](../../../.workspace/section17-20261129/isolated-all-record/output/wrong-endpoint-reopen.json) · [旧目录回归](../../../.workspace/section17-20261129/isolated-all-record/output/archived-catalog-reopen.json)

### 17.2 成本价流水沿现有入口聚焦

选择本轮 U338 自己保存的首轮任务和联合检查点。原请求已经有页面打开成本价流水组件、组件配置查询并装入标志、通用列表代码发送查询、Controller 修改开关和 Mapper 消费开关五段材料。照第 16 节生成单用途方案，只提交问题 `从成本价明细弹窗触发开始，追踪发送的请求与参数，说明该参数如何影响普通流水分支的筛选，说明静态源码可确认的范围。`。本题的原材料已覆盖该链，`writingEvidence` 留空。静态相对路径和参数可核，当前部署地址是否生效仍待实地证据。 [U338 实发材料和原答](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/journal/model-jobs/e2234759a9f78f2149b665beb2d76f3fac253437ab8377977167c36dee3fc57e/ontology-single-entry/337c8eee922ba58d982a14736aa2a9c00f69f0131856d3e58af5ea56360a3e6c/ontology-outcome.json) · [现有聚焦入口](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L889)

未来获准真实复验时，两份独立答案都用同一材料，分别核参数发送、接收和筛选条件。候选与原规则均可追查，原规则按原回执保存。聚焦任务只回答这段调用链，保留两两意见和实际不足。

已用现有正式入口生成 U338 的 Fast 计划和两份准备请求。两份请求的材料、提示和 Schema 逐字节相同。与无聚焦实际准备相比，仅替换任务句，119 个来源单元和 104 段正文保持。通过冻结文件可核 `stockPriceFlag=true`，Controller 对列表和计数均传 `inOutManageFlag=false`，因此 SQL 普通流水分支不追加四类业务排除条件。此次仅准备，未排队或派发。 [准备用料和守恒回执](../../../.workspace/u338-focused-preparation.OqQM6C/verification.json)

默认 Java 17 构建的真实复验确认，两份独立回答均读到成本价弹窗传入 `stockPriceFlag=true`，列表和计数的普通分支只取消采购、采购退货、销售和销售退货这四类子类型的排除。商品、仓库、强审核等其他条件仍按原代码生效，独立调拨入库分支没有这条排除。首读明确记录请求缺省及为 false 时沿用系统设置，并分别引用两处 Service 透传。盲读省略缺省分支，支持同一主干。首读 18 处、盲读 17 处引用的原句都在声明的冻结位置连续定位。两个候选各自保留，状态为 `NOT_APPLIED`。运行时配置及实际返回数据未观察。 [逐份业务对照](../../../.workspace/u338-focused-fast-live-20261129/business-comparison.md) · [逐条冻结出处](../../../.workspace/u338-focused-fast-live-20261129/source-locations.json)

### 17.3 同一对象只增加一个共同查询入口

共用入口解决对象在多个用途里重复出现的问题。正式底层记录继续保存原定义、身份、关系、条件和出处。归并结果是一个可追溯的索引，含共同入口标识、准确成员原记录引用、获确认的同一性依据和各自用途。读方由共同入口返回全部成员，旧编号也仍可回查。共同入口标识由冻结范围与确定排序的成员地址派生，同成员同范围重建一致。索引用原地址，名称与共表仅用于找到待核样本。 [现有对象与引用投影](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L1015) · [统一候选职责](layered-architecture.md#4-第二大层现有实验归纳为4个职责层)

1. 输入为两份已认证对象记录与准确的同一性依据。先核对象粒度和具体身份，例如同为商品主档，并由各自代码返回同一主档 ID。由项目指定的、有权确认该业务口径的审阅人作决定，项目负责人也可明确委托。发布操作者从独立原件核实授权和决定，绑定确认人、时间、范围、记录与摘要。模型双答支持可供审阅，原 `NOT_APPLIED` 意见保持自身状态。当前用户已明确确认商品列表和进销存统计这对定义指向同一商品主档。该确认只涵盖这对定义的共同查询入口。 [原待确认材料](../../../.workspace/section17-20261129/product-identity-review-packet.json) · [用户确认引用及凭据摘要](../../../.workspace/section17-c-common-object/approval-origin.json)
2. 程序核地址、来源和成员范围。生产查询每次接受一份决定和两个不同成员，拒绝不存在的成员、版本漂移及本声明内的重复成员。该决定以外的对象在本次视图各有独立入口。第 17.4 节的离线多组夹具还检验了跨组重复成员，生产查询目前没有跨声明登记、冲突检查或传递合组。分别提交的决定之间需要统一视图时，要另行确定冲突处置和批准范围。
3. 查询按原端点返回与成员相连的关系，保留原定义已登记的方向、角色、条件和出处。直接关系合同把签认所用的对应关系单列为依据，共同出处合同则将两条原业务关系都留在关系列表，并另外回传其出处定位。两种输出分别见第 17.8 和 17.9 节。
4. 仓库先从可追溯的场景对开始。若核实两个场景用同一仓库主档，共用对象入口，入库、出库、调入、调出和权限筛选仍各有角色及生效条件。源明细和目标明细也可能共用类型，但单头归属、原明细 ID 和目标行的职责需要独立保存。同名「单据明细」是本次防误并的反例。

| 零模型门 | 正例与反例 |
| --- | --- |
| 一对真实商品 | 商品列表和进销存统计各一个「商品」。按保存关系回查两份首轮原答，再从冻结代码核实共同主档 ID。以隔离分组验证一个入口返回两份来源，分类和单位关系的实际终点保持，所有原记录和关系仍可独立查询。该分组仅用于推演。 |
| 同名反例 | 选实际请购单填报行与销售退货选择原单行的两条「单据明细」。两者名称相同且有各自用途与来源。缺同一性结论时保留两个入口及各自关系。交换两组输入顺序和身份字段做反例；原账本和模型原答继续只读。 |
| 生产门 | 零模型先核共同入口与原端点守恒。消费路径明确后，再用同一组真实值验证正式输出及独立重开。活动、流程和 HTML 展示不在该接线的职责中。 |

### 17.4 真实样本的零模型结果

在内存里读取本轮正式目录。按 `nativeRef` 回查两份商品原答、两份单据明细原答，以及商品对应、类别筛选和单位配置三条关系的原答。核对真实捕获字节与保存答复、原记录摘要与正式记录。冻结源码从本轮归档按原文件摘要读取。商品列表按 `m.id` 组织，随后回连 `jsh_material`；进销存 SQL 取 `m.id` 为 `MId`，Controller 将同一值作为结果的 `id`。这是同一商品主档粒度的依据。正式的商品对应关系有两份支持意见，原采用状态为 `NOT_APPLIED`。仅把该对作为明确选定的验证分组送入推演。 [商品原关系和原答](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/journal/model-jobs/f0f17d3a4107522ddcf9926d40000296bea030692d9448dab9997c3a75a785ab/ontology-entry-pair/caafc8ff993ec271568df45c30ba347da8129005ea39485316e1248b6987642f/ontology-outcome.json) · [商品列表 SQL](../../../../linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/resources/mapper_xml/MaterialMapperEx.xml#L41) · [进销存 SQL](../../../../linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/resources/mapper_xml/DepotItemMapperEx.xml#L368) · [进销存 Controller](../../../../linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotItemController.java#L388)

| 核验项 | 实际结果 |
| --- | --- |
| 商品共同入口 | 推演对象入口由 149 降至 148，两个原商品地址都能查到同一个入口和两份原答。该入口关联原有的 15 条关系，14 条按原值提供业务查询，1 条商品对应单列为可回查的分组依据。 |
| 现有关系守恒 | 150 条原关系仍可按原 ID 查询。「商品 → 商品类别」和「商品 → 单位」保留原方向、原地址、目标定义和来源。149 条原对象也仍可按原 ID 查询。 |
| 同名单据明细 | 请购单表格中的填报商品行、销售退货时从选中原单加载的商品行均从各自原答取回。两者各有入口，交换输入顺序结果相同。将这对明细错绑到商品对应依据时被拒绝。这个反例只说明缺该分组的同一性依据。 |
| 机械反例 | 不存在的成员、已记录定义摘要漂移、重复归组均拒绝。交换两个合法成员和全部对象的输入顺序，共同入口与查询结果一致。提供空分组时仍有 149 个入口。14 条同名「仓库」均未加入测试分组。 |
| 原件 | 对照前后 18 个实际读取的目录、原答与冻结归档文件摘要一致。结果仅存在于内存，未发布派生目录。本次没有启动模型。 |

### 17.5 生产接线顺序与实证门

| 顺序 | 最小接点与通过条件 |
| --- | --- |
| 先接普通核对端点 | 在 `OntologyRefinementMaterial` 复用解析器产出确定的端点展示。用一个语义命名的新出站表示冻结选择。Runtime 登记普通核对计划的新表示，Composition 沿现有的准备与重开共用路径传入，旧表示照其冻结合同重建。用本次两份真实请求作直接对照，实际出站只增加展示字段。再用原正式发布与新 JVM 重开验证新、旧字节。 |
| 复用现有成本价补读 | U338 自己的材料已经覆盖调用链。准备和真实复验均可走原单用途入口，沿第 16 节留各自原答和候选。此项暂无程序改动需求。 |
| 对象入口先接结构化查询 | 使用本次用户确认的商品对，从现有已认证目录派生只读入口。正式原记录、原关系和 `NOT_APPLIED` 意见继续使用原发布地址。新查询的输入、来源和输出合同见第 17.8 节。 |

普通核对端点及 U338 的验收见本节记录。仓库其它分组尚未做语义确认。

### 17.6 按准确组编号做有限复验

在既有 `ALL_MODEL_RECORDS` 准备请求中可声明一个 `selectedReviewGroupRef`。组编号来自按源任务和职责生成的核对分组。保留该组全部成员、问题、角色编号、证据、端点展示、提示与回答 Schema。先用原父目录和任务图验证地址，再由同一个组生成器选择准备、执行和重开的输入。错误或不可读的组必须拒绝，不能退回全量或按名称寻找其它组。

只读准备保存所选组的计划，预算限定两次、并发一。发布目录保留原业务视图，在核对范围里明确标注一个组，只记录该组意见和独立原答。真实复验选用原 Terra／high／Fast 配置。两次都使用该组的真实首轮产物和原证据，旧二轮回答只在运行外用于对照。盲核对看不到新首答。准备、保存和独立重开继续使用原合同和原账本，候选状态为 `NOT_APPLIED`。

11 月 29 日真实复验只派发了这一个组。两条目标在 READ 与盲 CHECK 均为 `SUPPORTED`。新盲答根据 S9126 的 `m.category_id` 筛选指向商品类别，并根据同段的 `unit_id` 关联、S9007 的 `ratio` 换算指向单位配置。原盲答错用的仓库和商品初始库存未再成为这两条关系的终点。正式独立重开确认七条意见均为 `NOT_APPLIED`。范围为这一组的两次真实回答。 [新旧意见及真实请求、原答回执](../../../.workspace/section17-single-review-group/live-control/live-20261129/verification.json)

### 17.7 已验收 Java 17 构建的默认选择与回退

当前工作区由 `bin/source-analysis` 默认读取 `target/source-analysis-runtime.properties`。正式声明、应用 JAR 和依赖清单必须在同一个受检目录。默认声明指向已验收商品共用查询构建的同字节副本，应用 SHA-256 为 `bb9cbed610bcbd549c562e7f79836aa6446aae16cbc74242731fb912993c114a`。依赖清单及固定模板摘要沿用原值。Skill 使用默认声明时可省略 `SOURCE_ANALYSIS_RUNTIME_DECLARATION`，整轮仍按既有启动约定锁定生效声明的摘要。 [CLI 启动验证](../../../bin/source-analysis#L45) · [Skill 构建选择](../../../skills/source-analysis/SKILL.md) · [现行默认部署回执](../../../.workspace/section17-c-default-rollout-20261129/verification.json)

上一版商品单组复验的默认声明原字节保存在 `target/source-analysis-rollback-before-section17-c.properties`，旧 JAR 在原地址。单次需要旧构建时，设置 `SOURCE_ANALYSIS_RUNTIME_DECLARATION` 指向该声明，并使用原摘要 `714f4ca3360e796e9f668cce9a67b8aad83c3908833393cff6f0c6f2098ca2c5`。恢复工作区默认时，运行部署脚本的 `rollback` 操作，由脚本核对当前默认和旧声明后原子恢复。此前的旧声明也按各自原件保留。 [上一版声明](../../../target/source-analysis-rollback-before-section17-c.properties) · [当前回退脚本](../../../.workspace/section17-c-default-rollout-20261129/deploy.py) · [更早的旧声明](../../../target/source-analysis-rollback-before-section17.properties)

上一版默认验收用了旧 U338 聚焦计划、旧正式总目录及商品组选组，重建两份请求并核目录、原答、出处和账本。现行默认复用了旧 U338 计划和旧正式目录的兼容门，并完成第 17.8 节的两个原编号和反例验证。 [上一版启动验收](../../plans/second-reading-precise-identification-implementation.md#17-e已验收-java-17-构建晋级默认) · [现行部署验收](../../plans/confirmed-object-query-production-rollout.md)

### 17.8 生产同一对象只读查询合同

共同入口处理「两个已识别定义分别从不同用途指向同一业务主档」的情况。审阅依据能够从两端定义追到各自代码取值，再确认同一主档键与适用数据范围。商品 U28 与 U134 的确认就到主档粒度，原始两条定义及各自用途中的扩展记录、查询集合、关系和条件独立保留。同名单据明细的不同单头归属、仓库的出入角色及权限范围仍可独立查询。 [完整证据对照](../../reviews/duplicate-object-identity-review-20261129.md)

#### 输入和责任

操作者先从项目用户或受委托业务审阅人的独立决定原件核实范围，再把该决定绑定到本次请求。本节说明直接关系声明 `ontology-object-group-review`，固定一对成员。第 17.9 节说明两条原关系与共同出处声明。每次操作显式提交其中一份声明和预先核定的文件 SHA-256。

| 输入字段 | 来源和校验 |
| --- | --- |
| `runId`、`catalogSha256` | 精确绑定已发布的正式目录。`runId` 与实参相同，目录 SHA 与正式 Reader 开出的产物引用一致。 |
| `decision` | `outcome=SAME`、`scope=MASTER_RECORD_DEFINITION` 以及确认者引用、确认记录引用和时间。CLI 检查字段及格式。一份经过独立核实的授权由操作者从原件取得，SHA 校验用于检测声明字节漂移。 |
| `members` | 两个不同的正式对象。每项保留 `recordRef`、包含任务和指针的 `nativeRef`、`nativeValueSha256`，三者与该目录起源记录逐值一致。 |
| `evidence` | 现有对应关系的准确 `recordRef`、`nativeRef`、`nativeValueSha256`。关系的两端及其类型化引用须绑定这两个成员，不能用商品关系为同名明细作证。 |

#### CLI 消费、输出及重开

```text
bin/source-analysis --config ABS_CONFIG inspect --run RUN --format json
  --object-group-review ABS_DECISION_JSON --object-group-review-sha256 SHA256
  [--object-ref RECORD_OR_GROUP_REF]
```

`OntologyConfiguredRuntime` 只在 `inspect` 处理此组封闭参数，按绝对正规文件读取不超过 64 KiB 的声明，校验实际字节。目录经原 `artifact` 使用的配置和正式 Reader 打开，复用正式发布来源、旧冻结和原答校验。一次 CLI 调用认证一个目录。来源不符、声明漂移、未知记录和非法选项均返回非零且无部分结果。 [只读 CLI 接线](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L882)

`OntologyReviewedComposition` 只从已认证目录构造结果。以正式运行、目录摘要、审阅范围及排序后的两条准确成员地址派生共同入口编号。传任一原编号、共同编号，或省略 `--object-ref`，都可获得共同入口的两份定义。传不在该对中的正式对象编号时返回它自己的入口和定义。输出包括全目录的入口索引、所选入口、成员原定义、各自业务用途、关系原端点和对应依据。每条成员和关系都有原始 `nativeRef`、定义摘要、任务回答指纹及原目录检查点引用，定义里的证据编号由同一个 `nativeRef` 界定所属任务。后续取物理出处或私有原答沿原来源映射和授权入口。 [派生实现](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9827)

关系仍用原端点返回。签认引用的对应关系在 `identityEvidence` 可查，其他相连业务关系在 `relations`。结果通过既有公开输出安全检查，新 JVM 用同一目录和声明重新计算。共同入口只存在于该只读输出，底层 149 条对象和 150 条关系继续按原地址保存，商品声明的查询中，14 条仓库定义仍各有入口。默认构建中 U28 与 U134 两次重开输出逐字节一致，关系共 14 条业务关系和 1 条签认对应依据。同名明细替换、错误运行及声明摘要错误均拒绝。 [本对签认声明](../../../.workspace/section17-c-common-object/approved-product.json) · [默认构建实际验收](../../../.workspace/section17-c-default-rollout-20261129/verification.json) · [生产部署记录](../../plans/confirmed-object-query-production-rollout.md)

### 17.9 两条原关系的共同物理出处

当两个用途各有一条指向各自主档定义的原关系时，可由具备业务权限的人签认两条定义所指的主档身份。程序复用各用途的原答和冻结证据，核对声明所用的关系确实指向对应成员、两条引文确实落在同一位置。本节的签认只为当前目录派生一个共同查询入口，两个成员、库存行和其它正式记录仍各用原编号。两份答案的引文编号碰巧相同、名称相同或底表相同，都不能替代具名签认与出处核验。 [业务签认清单](../../reviews/u180-current-stock-warehouse-signoff.md) · [实验回执](../../../.workspace/section17-20261129/u180-warehouse-signoff/shared-source-design-probe.json)

#### 17.9.1 实验输入、结论和边界

2026-12-01 项目用户只确认当前正式目录中 U180 的仓库和当前库存计算的仓库指向同一仓库主档定义。实验扫描了全部 150 条关系，两条仓库定义之间没有直接关系。能复用的是以下两条原库存行关系。两份原答的 `S12514` 分别属于各自任务，必须分别解析。 [两条定义及原始捕获](../../reviews/u180-current-stock-warehouse-signoff.md#精确记录及前像) · [正式目录](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/exports/ontology.json)

| 用途 | 原本的业务关系 | 原答内的位置 |
| --- | --- | --- |
| U180 当前库存分布弹窗 | 库存行 `74b0f63e…` 经原关系 `201093a4…` 指向仓库 `a21c59b4…` | 关系 `/ontology/relations/1`，引文 `/evidence/0`，局部编号 `S12514` |
| 当前库存计算 | 库存行 `e048e998…` 经原关系 `bd89b57e…` 指向仓库 `2893bb4e…` | 关系 `/ontology/relations/1`，引文 `/evidence/0`，局部编号 `S12514` |

核查时沿 U180 仓库选项的 `depot.id`、弹窗的 `depotIds` 和 `materialId`、`GET /material/getMaterialDepotStock`、Controller、Service 追到 Mapper。Mapper 选择的是库存行的 `mcs.id` 与 `mcs.depot_id`，再用 `mcs.depot_id=d.id` 左连接 `jsh_depot` 取名称。两条引文均落在 `MaterialMapperEx.xml` 第 846 行。冻结物理片段的 UTF-16 偏移为 `38543`、长度为 `877`，引文的原文件偏移为 `38999`、长度为 `78`。文件身份、文件摘要、片段位置和摘要以及引文位置、摘要均相同，原句在该片段内只出现一次。完整运行编号、目录 SHA、冻结快照编号及两个完整的原关系前像随回执保存。 [定位回执](../../../.workspace/section17-20261129/u180-warehouse-signoff/shared-source-design-probe.json) · [上下游文件及调用](../../reviews/u180-current-stock-warehouse-signoff.md#两条正式记录及原答) · [冻结 SQL](../../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/maven-source-copy/jshERP-boot/src/main/resources/mapper_xml/MaterialMapperEx.xml#L841)

两份原答仍各自描述库存行、筛选与权限。库存结果按所选商品、默认商品扩展及非零库存过滤，仓库数组非空时才附加仓库 IN 条件。仓库左连接只匹配未删主档，未匹配时库存行仍可出现。未传仓库 ID 的路径取当前用户可用仓库，开启仓库开关时再按 `UserDepot` 缩小范围。显式传入 ID 的分支在该方法内仅转换传入值。角色价格限制独立于仓库主档，限制值包含 `7` 时会清空显示单价，金额只在数量与处理后单价都有值时计算。签认的粒度是主档定义，实际返回的仓库集合、运行时租户拦截及部署权限仍须另取运行证据。 [查询范围及权限原件](../../reviews/u180-current-stock-warehouse-signoff.md#签认后仍各自保留的内容)

#### 17.9.2 请求合同与签认责任

继续使用第 17.8 节的 `inspect` 命令和参数。显式给出声明文件及其事先从核准原件取得的摘要。试验只使用已签认的两条记录，其他对象若需共查，应另行核定准确成员和依据。

| 声明位置 | 准确合同 |
| --- | --- |
| `schemaVersion` | `ontology-object-group-review-with-shared-source`。旧商品等直接关系仍使用 `ontology-object-group-review`。 |
| `runId`、`catalogSha256` | 实参与已发布正式目录的运行及产物摘要必须精确一致。 |
| `decision` | 只接受 `outcome=SAME`、`scope=MASTER_RECORD_DEFINITION`，另给 `reviewerRef`、`approvalRef` 和可解析的 `confirmedAt`。操作者从独立签认原件核实授权和范围。CLI 只校验值、引用语法和时间格式。声明 SHA 校验的是文件字节。此签认原件只有日期，编码用 `2026-12-01T00:00:00Z`，其精度仍为日期。 |
| `members` | 恰好两个不同的正式对象。每项 `recordRef`、`nativeRef`、`nativeValueSha256` 都必须与正式目录的起源记录相等。 |
| `evidence.relations[]` | 恰好两项。每项只含 `memberRef`、完整原关系起源 `relation` 和从关系记录根开始的 `citationPointer`（`/evidence/<index>`）。每条原关系以声明的成员为 `toRef`，两个 `fromRef` 各自存在、相互不同，也各自独立于两个成员。正式关系和原答的类型化端点必须相符。 |
| `evidence.sharedSourceRef`、`bodySha256`、`quoteSha256`、`quoteRangeInFile` | 固定源与选中引文。原文件范围为 `{startOffsetUtf16,lengthUtf16}`。读取时从两份认证原件重算，再逐值比较声明。 |

[已批准声明](../../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/approved-warehouse.json) · [确认日期与精度](../../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/approval-reference.json) · [决定与成员检查](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9834)

#### 17.9.3 从正式 Reader 到查询的实现

1. **CLI 选路和封闭输入。** `OntologyConfiguredRuntime` 校验该组合只用于 JSON `inspect`，在打开 Store 前核绝对声明文件、最多 64 KiB、实际字节 SHA 及运行参数。现行共同出处路径只接受可在本次重开获得 `VerifiedNativeReviews` 的常规原生 issue-guided 审阅目录。累计及续接 Reader 当前各自走独立分支，缺少本查询所需的同次认证凭据时拒绝。
2. **Reader 完成原件认证。** 重开的回调只在本次操作保留经过认证的原生交接。正式 Reader 继续核验发布回执、拥有者、原答及来源，并重建五项正式产物逐值比对。这条原生读取路径要求发布回执为 `SUCCEEDED_WITH_GAPS` 且保留 `ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD`，共同查询沿用原准入状态。成功得到 `ArtifactView` 后，派生器再比对该目录的原生审阅绑定与同次交接。查证与派生共用一次正式重开，交接无需复制整份来源包。
3. **从各自任务定位同一出处。** `OntologyNativeReadingHandoff` 确认原关系起源、前像摘要、原答锚、所属任务及认证回执。核对正式关系的类型化端点和选中原引文，再沿该任务的 `taskSourceAliases → taskCodeUnits → codeUnits → sourceUnits` 找到已登记物理切片。程序校验切片身份与正文 SHA，以连续且唯一的原句在片段内定位，将局部位置换成原文件 UTF-16 范围。正文相同但物理切片不同、片段未在该任务登记、找不到原句或原句重复，均拒绝。认证针对已登记切片，来源包中的完整性状态仍为 `NOT_PROVEN`。
4. **生成只读视图。** `OntologyReviewedComposition` 验证两条不同原关系及两端依据，比较从两边独立算出的物理位置、片段和引文摘要，再与声明比对。按运行、目录 SHA、决定范围和排序后的准确成员起源派生共同编号。任一未满足的条件均使查询失败，无旧格式降级，也无部分视图。本次正式 CLI 三项反例均公开为 `SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID`、退出码 `2`，具体拒绝分支在定向测试断言。

[CLI 声明入口](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L882) · [Reader 分派](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L7381) · [正式产物重开](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517) · [逐任务出处解析](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L108) · [共同出处校验与派生](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9872)

#### 17.9.4 输出、消费者和兼容

返回 `ontology-object-group-query-with-shared-source` JSON。带任一原成员编号、派生编号或省略 `--object-ref` 时选择共同入口，带其它有效原编号时选择单成员入口。两原编号使用同一声明时返回同一 JSON。`reviewSha256` 对应实际声明字节，因此重新编码声明即使生成相同共同编号，也不能据此承诺输出每个字节相同。

- `entries` 保存全目录查询入口索引。共同入口有两个 `memberRefs`，其余入口对应各自的原对象。正式发布目录、通过状态和入图资格继续由原产物决定。
- `selection.members` 和 `selection.relations` 按正式定义返回原记录。各行保留 `origin`、`answerRef` 和现有 `businessUses`。两条作为依据的库存关系仍在 `relations`，使用各自原端点。
- `selection.identityEvidence` 回传两条原关系起源及原答内引文指针，并给出共同 `sharedSourceRef`、摘要、原文件引文范围和相对路径的 `physical` 元数据。定位原答和完整规则仍走原任务及正式目录的读取路径。验收回执的 `scopeByMember` 是对原任务和原规则的独立复查结果，查询 JSON 没有这一字段。
- 第 17.8 节的旧输出继续将一条直接关系单列于 `identityEvidence`。新输出独立标识版本，既有商品调用和解析方式沿原合同使用。当前仓库格式通过已验收的具名正式 Java 17 构建启用，工作区默认声明仍为原商品构建。查询本身只读保存值，原发布、权限规则、模型额度及 HTML 沿既有路径。

[输出和安全检查](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9887) · [实际共同查询输出](../../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/warehouse-from-u180.stdout) · [验收构建及命令](../../plans/warehouse-shared-source-object-query.md#正式-cli-重开方式)

#### 17.9.5 验收证据和适用范围

| 验收层 | 已证明的结果 |
| --- | --- |
| 离线实验 | 两条真实原关系、两份原答及共同冻结位置可逐一回查，用户的签认范围为两条主档定义。旧直接关系声明只给其中一条库存关系时，正式 CLI 拒绝。 |
| 定向测试 | 旧直接关系和新共同出处各一项测试通过。新测试覆盖成员与端点、所用任务的切片登记、摘要、重复引文、两个任务的同号别名落在不同物理片段、独立入口等。 |
| 正式重开 | 保存的 Java 17 回执记录两原编号分别在新 JVM 退出 0，输出逐字相同。正式目录为 149 个对象、150 条关系，共同查询为 148 个入口、10 条相连原关系，其余 12 条仓库各有入口。另有三份被篡改的声明各退出 2，依次覆盖错端点、错引文指针、声明中的片段 SHA 漂移。 |
| 兼容及原件 | 旧商品查询逐字节相等。核验脚本按各自原答核对两个库存行、两条原关系、两份适用范围与每侧四条原规则。2,244 份受保护原件的摘要相同，账本启动、观察和结束计数各为 232，模型启动增量 0，现有 HTML 摘要相同。 |

具名构建的正式 CLI 已实跑两原编号，并补齐派生编号、缺省查询和组外 U244 原编号的独立 JVM 复验。其他发布类型适用范围以及引文缺失、隔离归档漂移的尚缺反例，见专题双向审计。 [正式验收回执](../../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json) · [定向测试日志](../../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/direct-tests.log) · [专题双向审计](../../reviews/warehouse-shared-source-bidirectional-audit.md)

<a id="source-identity-and-precise-reading-remediation"></a>

## 18．一键实跑后的证据交接与指定用途精读

### 18.1 依据、优先级和完成边界

12 月 9 日的一键命令退出 0，从同一具名 Java 17 构建生成首轮原答和 76 对独立核对意见，正式目录包含 1,190 条模型记录。计划选择的是 `ALL_MODEL_RECORDS / READ_CHECK_ONLY`。目录保存原值和意见，业务准入为 `WITHHELD`。本节依据 20 条非双支持记录的实际出站、原答和源码，以及已签认对象和采集失败的单独对照。工程实跑、业务判断和业务采用仍分别验收。 [完整运行回执](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/ontology-release.json) · [逐项原件与摘要](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/issue-evidence.json) · [隔离复现](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/mechanical-reproduction.txt)

| 顺序 | 处理方式 | 当前状态 |
| --- | --- | --- |
| 1 | 随代码段交付准确文件身份，并核一、二轮实际出站和保存重建 | 已接入生产并从真实运行核对出站、来源和独立重开。标签对阅读结果的单独影响仍待同档单变量验证 |
| 2 | 一键编排接入显式指定的单用途精读，先走成本价流水商品端点一条真实链路 | 具名构建从源码一键运行退出 0，成本价流水首读和盲读均读对商品端点，正式保存并由新 JVM 重开 |
| 3 | 按业务需要选择同源补文或单问题聚焦 | 现有能力可用，付款、当前真实采购编辑及权限范围分别确认材料 |
| 4 | 新目录的仓库、商品共同入口沿既有签认和只读查询 | 旧目录正反例已验收，新编号分别待核及签认 |
| 条件项 | 部署地址明确后登记映射，采集超时复现或影响核心用途时再启用有限验证 | 两项均有实际证据，当前无需作为前两项的前置 |

已采用业务结果、原答、来源、历史账本和固定模板沿原合同读取。程序负责交付证据、执行、基本输出结构、真实引用和保存。业务判断仍由阅读与必要的源码复核作出。新候选采用另有独立决定。 [阅读驱动的核心设计](reading-driven-output-design.md#3-两轮输入处理和输出)

### 18.2 把已认证的文件身份交给模型

成本价流水的实际出站材料中，`S7687`、`S7688` 分别绑定 `B1377` 和 `B1378`。两份 Vue 源码的内部组件名都是 `MaterialInOutList`，冻结文件分别是 `MaterialInOutList.vue` 和 `StockPriceInOutList.vue`。后者的 `stockPriceFlag: true` 已在首轮局部、首轮关系与二轮出站正文中。物理路径存在于保存请求的私有来源映射，实发正文没有同时带这个路径。首轮「缺组件实现」的意见后来作为前置进入两份核对。文件身份、部署地址及预先已有的模型意见分别表达。 [已存原请求和原答](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/issue-evidence.json) · [物理身份与正文分别保存](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java#L2343) · [冻结组件](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/maven-source-copy/jshERP-web/src/views/report/modules/StockPriceInOutList.vue#L78)

**输入与输出。** 在已选用途或复核组内，针对实际交付的文件级源码单元、以及需区分文件来源的相关单元，从该任务已认证的 `sourceLocators` 按局部 `sourceRef` 得到项目相对路径。首批验真实交付的两个组件文件单元。生成一份小型的“源码单元编号 → 相对文件路径”表，放在模型证据中，便于正文与文件对应。表以本任务及源码单元为准，正文共享的 `bodyRef` 继续只表示正文。一个正文被多个单元复用时，分别保留各自文件身份；存在多个未消歧来源时保留歧义。保持原局部编号、正文、前置、提示和回答 Schema。包含物理标签的表示及实际出站摘要须冻结为新请求身份，历史请求按其原约定读取。

**最小接点。** 首轮由现有 `OntologyRequestFactory` 与材料投影拥有者从已认证私有来源生成标签，往返校验沿原冻结与认证逻辑。二轮普通路径本来复用保存的实际模型表示，能随新首轮材料直接接收标签。若本次仅给历史捕获准备新的二轮实验请求，从同次已认证的来源映射派生该请求自己的标签；历史首轮材料保留原字节，二轮准备、执行和 Reader 按同一输入规则重建。先让实际消费者验证可否复用这一分派，再决定有无必要调整二轮独立读取的材料接点。已有端点定义的附加方式可作为实现参照。 [首轮投影](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyModelEvidenceProjection.java#L39) · [二轮读取保存材料](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1498) · [已有端点展示](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L1034)

**实现合同。** 新配置以 `ontology.modelEvidenceProjection: ontology-model-reading-with-source-labels` 显式启用。模型 JSON 继续使用已有紧凑导航的 `schemaVersion`，只增加 `sourceLabels` 对照表。首批覆盖已交付的 `RECOVERED_FULL_FILE` 或 `FILE_FALLBACK` 单元。路径必须来自该编号在已认证 `sourceLocators` 中的唯一物理身份。公开标签只包含项目相对路径。正文共享、候选和引文权限继续由原字段表达。恢复先按已冻结规则恢复基础材料，再重新生成标签并核对整份请求表示及回执。只有新规则启用此字段，历史规则和提示继续走原分派。 [生成与恢复](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyModelEvidenceProjection.java#L74) · [请求分派](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java#L66)

投影选择由生产新材料的首轮配置声明。二轮配置沿用其 `ontology-issue-guided-native-review` 策略，从已认证的首轮捕获继承实际呈现的标签。首趟实跑在两个二轮生成计划入口均以退出码 2 拒绝误写的投影字段。在隔离配置中移除该字段后，同一具名构建、同一真实父件和账本成功生成普通、空答和聚焦三个计划，模型启动为零。 [两轮配置门](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L18190) · [首趟拒绝回执](../../../.workspace/ontology-source-labels-oneclick-20261210T021151Z/commands/29-plan-all-records/stderr) · [普通计划](../../../.workspace/ontology-source-labels-implementation.PyBI89/second-config-probe/ordinary-plan.json) · [聚焦计划](../../../.workspace/ontology-source-labels-implementation.PyBI89/second-config-probe/focus-plan.json)

**验收。** 从真实捕获生成上述两个标签的离线对照，出站 JSON 仅增加 155 字节，移除标签即恢复原规范字节。这个数字只适用于该样本。正式最小检查必须捕获实际出站请求，并验证两份同名组件能准确区分、任务内同号跨任务互不串用、同正文不同文件和来源不可唯一定位的情况按原身份处理。分别核新旧请求指纹、正文、调用位置、原答与正式重开，记录临界请求的实际字节增量。若做真实效果对照，先在同一组固定模型、材料范围、提示和 Schema，只切换文件标签。验证回答能指明实际文件和静态调用依据。改善效果以实际回答为准。

### 18.3 一键流程接通已实现的指定用途精读

**两个入口各有用途。** 已有记录复核从正式记录生成问题，输出支持、矛盾或未知。指定用途精读从已认证的首轮材料重新读同一用途，能保存新对象、关系和其他候选。成本价流水样本首轮已收到 `di.material_id = #{mId}`，原答的商品端点仍空，二轮普通核对正确保存了未决。本轮一键只跑了全部已有记录及自动查询合法空答的入口，自动查询返回空计划。这个有记录但缺端点的 `LOCAL` 用途可由显式选择进入独立精读。 [一键主分派](../../../.workspace/activity-process-real-continuation/from-zero-acceptance-plan-formats-sol/fresh-business-rerun.py#L223) · [现有计划生成](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L925) · [库存原答与正式值](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/inventory-recognition-review.md)

**输入。** 一键入口接收获准的明确用途选择，绑定本次新首轮与联合发布返回的准确运行引用，以及已选 `LOCAL` 的 `sourceTaskRef`。问题来自人工核对或已留存的具体缺项，按当前入口提交一行 `focusQuestion`。先使用成本价流水商品端点，提问“查询明细通过哪个字段联系哪个业务对象，关系两端及适用的查询条件由哪些已送源码支持？”此例已有必要代码，直接调用单用途计划。保留原有 `omissions: []` 合法空答支线。其显式条目要求 `writingEvidence` 的入口用于有确切补文的情形。同一任务出现在两个选择中时，明确留一次计划，冲突选择在派发前报出。示例用途编号仅用于本次比对，生产按准确任务身份选择。 [单任务和空答计划的现行合同](../../../skills/source-analysis/references/ontology-analysis.md#L262) · [显式条目要求](../../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L974)

一键声明包含 `instanceKey`、`role`、`httpMethod`、`resolvedPath` 和单行 `focusQuestion`。启动时固定声明字节。技术链生成新快照后，从同一次正式 LOCAL 请求、输出及保存出站确认快照和任务。相同冻结目录的前两次扫描也产生不同快照编号，故该编号由本次技术交接提供。零匹配、歧义、历史答案或请求身份不符时，保存指定用途未完成的准确原因，其他独立正式结果继续可查。 [第一次源码准备](../../../.workspace/ontology-warehouse-fresh-20261209T014501Z/technical-runs.json) · [第二次源码准备](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/technical-runs.json)

**处理与输出。** 复用现有 `inspect --prepare-second-reading-plan`、`start`、`execute-step` 和 `artifact`，使用正式 CLI 返回的计划原件。一个用途共享本轮账本，最多两次串行的独立阅读，第二份读取同一冻结材料和问题。核对实际出站，确认第二份可读证据来自冻结范围，首份新原答只用于留存及认证。两份结果独立保存为 `derivedView.secondReadingCandidates`，各自的原答、引用、失败或未知和 `NOT_APPLIED` 可查。原一键回执记录所选任务、真实补读运行、正式目录键、可查询的来源、摘要、两次处置及账本增量。普通复核的正式目录与补读候选目录各按原 Reader 独立重开。请求的补读缺答或保存失败在一键回执准确列明；普通复核的已发布结果仍可查询。 [单用途范围和记录合同](#112-调用输出和采用) · [现有候选执行和回读分支](../../../.workspace/activity-process-real-continuation/from-zero-acceptance-plan-formats-sol/fresh-business-rerun.py#L297) · [正式 Reader](../../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517)

**验收。** 先用真实历史任务和模拟 Provider 证明非空的首轮候选也能生成正确计划，同一目标限定两次且盲读看不到首答。错任务、错首轮、失败无原答及超出 `LOCAL` 的选择在派发前应被明确处置。正式保存后用新 JVM 核对两个候选与各自原答、出处和账本。取得真实复验许可后，才执行该一条的两次阅读。以答复中的实际商品端点、明细端点、`material_id` 的方向及查询范围为验收对象。若只得到形式正确的非空结果或两答继续漏写，如实保存失败和已获结果。计算、关系、业务绑定的范围阅读仍按各自已实证的现行入口处理。

### 18.4 缺证的用途用现有机制定向补齐

按准确用途保留原完整必要材料，用已有 `writingEvidence` 做同源片段登记。优先核冻结文件、连续位置、调用顺序和实际出站的补文。验证原材料编号、端点、题目范围和原答仍可追溯。证据不足或当前入口拒绝时，记录准确的文件、调用或阶段差额。 [现有同源补文流程](#142-从实际代码推演到新进程重开)

| 用途 | 最少需带到模型的证据 | 可以判定的范围 |
| --- | --- | --- |
| 付款单与所选欠款单据 | 已有 GET 选单及序列化，加事件回填方法、实际保存入口及明细保存中单号换 `billId` 的连续片段。分别核新增与编辑所选路径。 | 追踪被选的单据如何成为实际写入的付款明细。保存结果和运行权限以相应证据为准。 |
| 采购单头 `linkApply` | 沿用 U111 编辑已验证的表单参数及同源 UPDATE 片段，必要时核 Controller、Service 的字段传递。读取当前冻结版本的原件。 | 以实际到达 Mapper 的值为准，`null` 跳过该列、空字符串参与赋值。字段是否到达 Mapper、单头引用与明细 `linkId` 各有证据。 |
| 请购选择、请购历史与当前用户仓库范围 | 选出已送 Service 实际比较的常量定义和必要调用来源。其他材料保持原样。 | 只解释何时生成仓库或客户数组及此数组的 SQL 条件。显式过滤、其他权限和运行配置继续按各自证据。 |

[付款实际回填](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/maven-source-copy/jshERP-web/src/views/financial/mixins/FinancialModalMixin.js#L355) · [付款明细写入](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/maven-source-copy/jshERP-boot/src/main/java/com/jsh/erp/service/AccountItemService.java#L128) · [U111 编辑的已验原件](../../../.workspace/u111-edit-fast-provider-observation.uqdwe8/source-comparison.json) · [冻结分类常量](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/maven-source-copy/jshERP-boot/src/main/java/com/jsh/erp/constants/BusinessConstants.java#L85)

### 18.5 材料充足时按实际业务问题聚焦

影响取数或解释的业务结论可以单独精读。用已有单用途聚焦准备，固定一份完整材料及原回答格式。每次只问一个可由源码回答的问题。两份意见各自说明所核命题，避免按算式正确来代表整条记录通过。当前入口须先核到能证明该问题的已认证 `LOCAL` 用途；计算记录如只有联合任务有必要证据，原问题保留，并单列当前入口的范围差额。

| 争议 | 精读和验收对象 |
| --- | --- |
| 库存或对账的起始边界 | 问恰好等于开始时刻的记录如何计入。分别核库存与对账的实际查询，比较说明与 SQL 的包含条件。 |
| 对账收付款的符号 | 分别追踪写入的符号、查询的聚合和取反、聚合为零的路径。答案按条件说明结果。 |
| 大单位库存换算 | 单独核「单位 ID 有值，但查不到单位」的分支与正常不满足换算条件的分支。引用方法、查单位代码和异常处理。 |

其他出库的编辑范围、列表角色的 ID 与名称、请购价格列和空仓库数组继续以有据的静态核查为准。价格列已用冻结原数组和循环复现。仓库 SQL 已用本批 MyBatis 复现了 `null` 跳过、零长度数组生成 `IN ()`，应用在当前无仓库 ID 时传的是 `null`。保留业务原答以及“空数组实际可达性待核”的边界。通用输出检查继续核结构、地址和来源守恒。 [实际核对原答](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/issue-evidence.json) · [机械复现](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/mechanical-reproduction.txt)

### 18.6 重复候选和共同查询只处理有确证的对象对

按 §17.8、§17.9 逐对准备新目录的签认清单。当前重新识别后，旧仓库那一对可追到新目录的 `4808190e…`、`6ad22642…`，两条新旧库存关系引用同一个冻结 JOIN 位置。商品仍要分别查两份新定义和各自上下文的原始键。每份决定绑定本次目录、两个准确前像及共同出处或已有对应关系，由项目用户或受委托业务审阅人确认。

通过现有只读共同入口查询，两份原定义、原关系端点、有序引用、用途条件和权限范围继续能按原编号取回。验收用同一声明在新 JVM 查两个原编号、共同编号和缺省选择，再用组外编号、同名单据明细、错端点、错出处或旧摘要验证边界。这个查询层方案不改变底层业务记录，也不按名称批量并项。 [查询的身份与来源规则](#179-两条原关系的共同物理出处) · [旧仓库签认及真实验收](../../plans/warehouse-shared-source-object-query.md#p0p3-验收结果)

### 18.7 部署路由和 JDT 采集的条件性后续

- **部署路由。** 当场景确实需要确认运行时前后端绑定，取得可归属到目标客户端和部署的地址与前缀依据，再按现有 `httpMappings` 配置验证一个正例和错误目标反例。静态源码配置下的请求链可用同源证据说明。没有实际地址映射时，结果继续显示候选及未知。插件场景可在必要时补实际控制器类级路径，用来完成静态说明。 [地址来源和匹配边界](../technical-analysis/frontend-http-discovery.md#4-组装时的地址匹配及结果) · [当前运行配置](../../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/technical-entry.yaml#L14)
- **JDT 超时。** 人员接口的定义查询有 30.009 秒的等待超时原始事件，同日同一位置曾在 4.562 毫秒返回。本次入口没进入实际业务出站范围。只在同类失败重复出现或影响核心用途时进入技术验证。先以可控迟到答复核现有同查询键的 pending 结果能否在同一会话内被消费。候选设计是在正常入口完成后，仅对已证实的等待超时入口补走一次，仍用现有查询等待配置，记录首次失败和补走终态。验证迟到成功、再次超时、共享故障三类，沿用原共享故障的终止规则。成功补走也须保留首次失败，无法证实服务端原因时保持未知。 [真实查询事件](../../../.workspace/ontology-warehouse-root-cause-audit-20261209.mmQjlH/mechanical-reproduction.txt#L17) · [现有等待与处置](../../../src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtLanguageServerClient.java#L827) · [入口失败收口](../../../src/main/java/org/sourceanalysis/app/analysis/graph/ProgramGraphsExecution.java#L291)

### 18.8 验收顺序与交付

| 步骤 | 可检查的交付 |
| --- | --- |
| 机械门 | 固定真实保存输入，验证文件标签增量、来源对应、相同外观不串号、新旧读取和实际出站。此阶段模型启动为 0。 |
| 接线门 | 用模拟 Provider 只走一条非空 `LOCAL` 精读，验证两份独立出站、正式保存、准确回执及新 JVM 重开。核准其他用途未误入。 |
| 真实一键门 | 通过直接测试后固定一个具名 Java 17 构建，从获准原始目录重新采集，执行首轮、全部普通二轮、空答支线和一条指定用途的首读及盲读。新业务阅读全用 GPT‑6.1 Sol／ultra／Fast。核对退出状态、两份聚焦原答、有效字段方向、源码和候选处置，再从新 JVM 读取正式结果。12 月 9 日的 Terra／xhigh／Fast 结果用于业务对照。文件标签的单独效果仍须按 §18.2 的同档单变量实验评估。 |
| 后续范围 | 依据首例确定是否有理由推进付款、采购写入和权限范围。共同入口按逐对决定复用，部署和采集各按 §18.7 的触发条件。 |

12 月 10 日正式复验从源码采集到独立重开耗时 6 小时 46 分 44 秒，统一使用同一具名 Java 17 构建。新采集发现 339 个后端入口，338 个组装后带有各自限制，1 个未组装。另保存 896 条前端 HTTP 调用索引。首轮 72 次真实调用，普通二轮 72 组首读和盲读，成本价流水另有 1 组，两轮合计 218 次 GPT‑6.1 Sol／ultra／Fast。独立读取普通目录、覆盖、来源、Markdown、HTML 和聚焦目录、来源，新增调用为 0。HTML 的模板字节与旧版一致，嵌入的原始记录与正式目录逐值一致。4,572 份受保护旧文件的摘要一致。 [正式发布回执](../../../.workspace/ontology-source-labels-oneclick-retry-20261210T055526Z/ontology-release.json) · [逐项验收记录](../../../.workspace/ontology-source-labels-implementation.PyBI89/final-verification.json) · [模板数据核对](../../../.workspace/ontology-source-labels-oneclick-retry-20261210T055526Z/template-readback-verification.json)

该趟恢复了待入库单据的明细链及去重计数。成本价流水的两份聚焦原答分别将单据商品明细指向商品，并给出 `di.material_id = m.id` 和当前 `mId` 筛选条件。两份意见以 `NOT_APPLIED` 留存。仍有四项首轮关系请求因容量未派发、一处原答引文不匹配，以及未进入本次用途范围的批量保存入口缺少 JDT 证据。候选保留反证、分歧和未知。共同入口签认与条件性验证仍按 §18.4–18.7 处理。 [源码与新旧结果对照](../../../.workspace/ontology-source-labels-implementation.PyBI89/business-comparison.md) · [原实施计划的后继项](../../plans/second-reading-precise-identification-implementation.md#one-click-remediation-follow-up)
