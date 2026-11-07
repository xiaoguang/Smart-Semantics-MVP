# 本体实验总设计与知识沉淀

本文汇合2026-10-15至2026-11-01本体实验的设计、成功机制、失败原因、修改依据和避坑点。它是实验知识总入口，不是另一套运行合同。**现行规范已按职责写入生产设计，不代表全部已实现。** [当前31组代码机制/15项差异](../../reviews/evidence-ontology-experiment-production-reconciliation-20261101.md)取代把20261028矩阵作为现状的用法，原矩阵只保留历史分母；[业务视图推导实施部分](business-view-derivation.md#实施差异与后续生产整改)拥有准确剩余接点、输入输出、正反例和执行边界。K01—K40及历史关闭范围保持，K41—K45补两层封存、限定对应/效果、读写分项、计量投影和CLI/性能边界。原设计、代码、冻结提示、请求、Schema、原答、失败和测量留存，证伪机制明确不迁；本轮只修改文档，既有交付通过数不当本轮测试。

## 1. 要解决的业务问题及两层设计

### 新交接和内存边界的实施结论

第二层正常读取已保存的首版本体/有效业务视图及已有决定。旧v23会再次推导历史并核三个整类字节摘要，因此纯展示新增方法也可能使旧重放失效。保留原实现/摘要，新增受保护v24紧凑分支。PERSISTED_VERIFIED只表示已存内容与绑定通过核验，不代表旧算法重放或全语义已审。

大JSON中不需要的currentProjection、reviewedKnowledge、sealingProvenance树由Jackson跳过，必要元数据、原摘要、sourceBasis/scope及五文件绑定仍验证。完整文件字节核验不等于构造全部原答树。普通handoff目前仍暂存约76MB已核字节，不能把metadataBytes或5.28MB有效视图当整体RSS。原生单任务诊断另用两次受核流式访问，按字节位置只捕获准确选中行；未选行不建对象树，全部文件仍读到EOF校验。

诊断位置、生成业务记录、程序纠正目标是三种身份。四条真实修复的生成关系对应LOCAL实体目标，不能改标成Native-R来套纠正合同。非执行草案可指出准确原生诊断字段，但原BUILD收据、稳定身份、同源材料与三次历史仍另核；无回答不能报告“没有问题”。提案不等于派发，更不是人工预写业务答案。

核心report-v7和同级readiness-v1分开保存，不能把新内容换名为旧报告骗过Reader。未知版本、摘要、来源及计数在调用前拒绝。合法继承的null提示摘要不能被强制补成伪hash。零模型派生不能标成COMPUTATION，普通进度查询不能读取大冻结配置。准确实施范围和计量见[本轮交付](../../reviews/evidence-ontology-current-thin-production-delivery-20261101.md)。

### 当前新增知识K41—K45

| 知识 | 输入/程序职责及已证明机制 | 必须留下的边界/失败反例 | 生产拥有处 |
| --- | --- | --- | --- |
| K41 两层封存交接 | 第二层只读首版/有效语义、准确已有决定与必要出处；完整原答仍有签名原件和可独立回取的引用，不再全量恢复历次任务 | 没有完整审阅决定不能仅靠精简HTML数据重现人审；只换producer/rule版本若跳回旧分支会丢四量/角色边，必须继承全部前版消费者 | business-view-derivation第十一节及实施部分，Importer/Reader/Publisher |
| K42 类型、观察、父归属与端点分开 | 一个查询用途可观察业务类型；三对限定读写先采用，不要求父类型全等才保留字段联系；完整型SAME另审 | 旧`type=出库 AND subType=调拨`不能读成两类并集；状态/期间/结果行集不同不直接推DIFFERENT。已有端点/表示不等于完整父类型合并；不得按名字/表/端点合并 | 同上差异02、03，SemanticCompletion/受保护采用 |
| K43 操作、图边和条件分项 | 保存、查询、业务推进、数量重算分别有字段、方向、范围、守卫；只替换已采用目标边，角色/计算输入边不动 | 主单概括/行效果可能同端点重叠，要有操作语义决定才分组；七图保真与v6对照不能变成按端点去重。查询WHERE不证明新增保存，反审核不等于事务回滚 | 差异03、05、06，关系合同/图投影 |
| K44 单量投影、可比与效果证明分开 | 原答单量说明+前像生成阅读覆盖，原公式/操作数不改；有基本单位换算应准确保留，是否可汇总另核范围/单位/币种 | q147 SUM(all_price)没有因为共同说明污染就计算错；单行转换不证明统计SUM(oper_number)可跨单位。存在写入源码、尚未评估、查询不适用、确实缺声明分别报告，不能全用false或“缺证” | 差异01、04—06、10，量角色/就绪评估与阅读消费者 |
| K45 可操作、可测且不夸大的交付 | CLI/Skill解释真实范围、模型数、分项状态和来源引用；结构化阅读、HTML、Markdown消费同一规则；按路径记录实耗、RSS、重开 | 零模型整理不能叫新计算阅读；历史fast原答不可改normal；样本低RSS不外推全系统，未计旧链打开次数不能报精确0。目录扫描不等于通读，也不等于新增几千任务 | 差异10—15，阶段交接设计及当前审计 |

K01—K45通过[逐文档/实验代码归属](experiment-document-migration-map.md#当前完整归集与生产迁移边界)关联原件；当前实现程度按31组而非逐文件计数。证伪方案保留为“为何不采用”，已审业务句子作为有作者的数据，脚本/测量工具只记可复现接点，不复制成生产运行框架。

交付的是统一、可追溯、可沿关系理解业务的本体：具体对象类型及属性、对象之间有条件的联系、可以执行的动作、规则，以及有归属和口径的量、指标、维度与业务过程。不是数据库表图、程序调用图，也不是几千条阅读记录直接画在一起。

“本体”指整体业务语义与操作模型，对象类型只是其中组成部分。项目十类输出是自己的整理视图，不宣称是Palantir官方十分类；[已保存的定义研究](palantir-ontology-reference-20261021.md)继续保留。明细是否作为主图节点是产品投影选择，不是“有明细表就有独立主本体”，也不能反过来声称所有行级业务概念都不可能有独立身份。

```text
第一层：冻结源码 → 技术索引 → 真实用途完整证据 → L → R/C → B → 首版候选
第二层：首版及真实原答 → 统一同异 → 业务重建 → 记录核对/补读/纠正 → 有效结构 → 图
```

E1冻结来源、E2结构索引、E3持久化补充、E4阅读材料是证据依赖层；F1局部、F2联系/计算、F3量绑定是第一层阅读职责；S1统一、S2业务重建、S3纠正、S4投影是第二层职责。层数不等于调用数。L/R/C/B全属于第一大层；历史“单包/包对两轮”不等于这两大层。C可独立执行，共享依赖相同才复用；R等真实L，B只取本场景真实前置，不要求全批逐层串行。

## 2. 证据组织：必须保留什么、移走什么

| 知识项 | 已形成的通用设计与原因 | 避坑及当前边界 |
|---|---|---|
| K01 冻结来源 | 用sourceBasis、物理文件摘要、准确UTF-16范围连接已有源码Reader、索引和结果 | 不从本地同名路径、最新分支或另一次分析偷偷换源；本轮不重跑JDT、客户构建、数据库 |
| K02 索引职责 | JDT、前端、Mapper/SQL结果用于找位置、选材、连接和检查；业务含义由实际源码支持 | 同名调用、共同表、解析候选不升级为已确认调用或业务关系；不让模型重复解释全部AST台账 |
| K03 真实用途 | 从pageContext、requestUses及候选请求的并集登记页面操作、事件、类型分支、来源选择；无前端入口也保留 | 一个Controller/接口可服务多个业务；相同正文不等于相同用途；来源实例订单001未知不妨碍确认“采购订单”类型 |
| K04 调用前闭包 | 按需补选择、回填、字段登记、表单取值、序列化、HTTP、Java、Mapper/XML及实际调用/SQL依赖 | 库存登记了XML不等于实际发送；第一层核taskSourceSets/closureReceipt与实际正文，第二层核requiredSourceBlocks→sourceMenu→actualInput；缺必需正文只阻断受影响任务 |
| K05 完整相关原文 | 保留方法条件、实参、默认/覆盖、循环/返回及XML动态依赖；可靠裁剪范围不足时保留验证过的完整文件 | 不只给孤立表达式，让模型猜上游值或后续覆盖；不按任意字数截断完整算法 |
| K06 表示精简 | 同正文一次、各用途分别保留；移走重复签名/控制树/返回树、等价目录、机器编号台账、长路径、哈希和登记诊断 | NON_LITERAL_ASSIGNMENT等解析状态不是业务阅读任务；不要重复“识别中/不能确定”等无信息说明。真实缺口只简明说明缺哪一段，后台保留诊断 |
| K07 框架及Vue | 保留页面业务名称、事件、请求/参数、条件、校验、计算；纯布局/样式/图标可移出。框架映射和动态SQL按业务作用保留 | 不整类删除工具、异常、缓存、会话、Spring/MyBatis：权限、租户、重复提交、拒绝保存、默认值可能就在里面。仅证明纯机械的构造/注入壳可裁 |
| K08 连续阅读块 | 删除区间两侧分成独立连续block，保留原坐标和用途映射；程序恢复物理位置，模型只用必要短引用 | 不能把裁剪后的两段拼成“连续原文”再责怪模型错引；实际发送段、允许引用段、冻结原文三者一致 |
| K09 机器写证明 | 只在受支持结构内附列、参数、同guard和精确Mapper→statement依据；模型解释用途和值流 | WHERE、UPDATE或明细赋值不能证明新增主表引用；复杂表达式/条件错位继续未支持，不自研通用解释器 |

技术候选的准确规则是METHOD/STATEMENT/TABLE去重后，公共项同时从交集和两侧分母排除；任一侧交集比例≥5%或共同项≥10，再要求共同未排除Statement或配置认定Service/Mapper方法的具体线索、该项频次≤20。阈值冻结在profile，比例用整数交叉乘法，空分母不算；只生成有交集无序对，不做传递扩张，不把未入选解释为无业务联系。同源当前重算944对，旧1011成员未复现，二者都不是框架常数。同入口真实来源调查不依赖跨入口门槛，GENERAL_LINK也不冒充来源选择。

原E116约1.319727MB请求中裸源码约201518B，说明过宽目录和作答义务可大于源码。实验曾把全部381项恢复材料追加进单包，不能拿该错误输入代表“单包必须这样大”。前置补齐和压缩收益分别记账，不能靠删必要正文制造变小。历史LF摘录/摘要与CRLF原文件的差异必须显式映射，只用于对应旧展示/摘要；新quote和正文保持原始连续范围，不通过全局去空白放宽引用。历史格式冲突不能直接计业务幻觉。

已查过的工具和候选收益也要保留：JDT能给构造器、调用和准确范围，不能自动裁决业务无关；优先消费已有JDT/前端/XML/SQL产物，不为精简重建分析框架。Repomix压缩和签名地图会丢实现条件，Aider地图是导航；ast-grep/Semgrep是位置候选，CodeQL/切片工具有另建模型及映射成本，均不能替代完整证据。原E116实际没有第三方Spring/MyBatis实现正文，不存在靠删它们得到的样本收益。可逆表示1319727→570503B是零模型往返测量，不代表阅读质量通过；Vue重复行上界、构造/工具候选集合和已共享XML不能重复相加成可删收益。具体保护反例和工具边界见输入§10.2及三份原研究。

## 3. 第一次识别：具体业务不能被角色或共享代码替代

| 知识项 | 输入→处理→输出 | 已证实的失败与边界 |
|---|---|---|
| K10 L局部识别 | 一个真实用途+完整相关原文→识别具体类型、身份、属性、规则/量及来源观察→冻结定义和原答 | 十类定义只列名词不足以指导识别；主业务不可被“通用单据/当前对象/来源对象”替代；命名正确不等于完整关系/量成立 |
| K11 多主体与归属 | 一个用途可以涉及多个具体对象；每条属性/规则/量指定owner，每条关系固定两端 | 旧四kind中仍有唯一CURRENT装配门；私有V2和二层有限机制不能追认为旧L/R已全面多槽。禁止按名称挑一个，保留原答并登记这一限制 |
| K12 R固定比较 | 比较“本来源选择所指类型”与“候选L的具体类型”；本用途当前对象只作上下文 | 不比较请购与采购订单是否同型；不把来源类型未知和运行时实例未知混为一谈；普通技术联系用GENERAL_LINK，不伪造选择/回填 |
| K13 关系分段 | 字段持有者→被引用标识、业务来源→承接者、计算作用对象分别说明 | 两个合法端点仍可能方向反转；选择可用不证明保存引用，保存引用不证明实物/现金已发生；只解释固定调查槽，不能跨场景追加另一段流程 |
| K14 C计算专读 | 完整方法/SQL/依赖→Query、Call、Argument、Transform、Branch及阶段→独立可引用计算记录 | 代码顺序不是业务主线。合法调用和错误分支分别保留；一个坏else不删除正确SQL调用，正确调用也不证明完整算法通过 |
| K15 B量绑定 | 固定场景的L/R/C与源码→基准、本次、累计、来源行量绑定→量、指标、规则、状态影响 | 分清实物数、金额、记录数；页面/新增/修改/保存后/分析阶段；SUM(oper_number)与SUM(basic_number)不能共用口径 |
| K16 有依据派生 | 同对象范围、粒度、单位、过滤/时间可比后，生成基准−累计、累计÷基准等分析候选 | 本次量不能代累计，金额不能代数量；保留空值、零分母、超量和符号；分析定义不是源码已有报表，不能借比例推断默认完成 |
| K17 主线先于实现细节 | 先逐用途识别真实业务，再把具体阅读结果与共享实现联合核对，最后补计算和状态细节 | 先读共享保存方法、要求同次自己组织全包流程，会只解释“软件保存单据”，继续泛化业务主线；只加提示词不能修任务粒度错误 |

通用验收例是请购、采购订单、采购入库分别存在，并以具体关系贯通；名称不是算法常量。同类分离要求适用于其他业务。局部识别成功的定义必须真正贯穿关系、属性、量与指标；后续R/B不能自由重建或覆盖L。确有定义错误，走具名修订和实际依赖处理。

## 4. 第二次整理：从重复候选成为可解释业务本体

| 知识项 | 生产应保留的机制 | 禁止的捷径 |
|---|---|---|
| K18 先有限分组 | 用准确来源、已有引用/对应、身份范围和职责产生待比较组；按已筛用途阅读已有结论及必要源码 | 不把几千定义做全排列，不因展示同名就合并；名称和共表/共代码只提供候选 |
| K19 判同异 | SAME须业务含义、实例身份/范围、职责及生命周期相容；条件同型单独保留 | SAME/DIFFERENT冲突阻止整个相关组件的传递合并；不能按多数票或按名称指定代表 |
| K20 完整来源面向 | 每份sourceFacet保留原definition、facts、conditions和出处；代表只是地址/摘要 | 不能把代表的一份无条件定义冒充全组真理。SAME后要改实际typed端点/owner/operands等全部已知入边，不只改标签 |
| K21 重复与不同关系 | 同一联系同口径保留一族及条件变体；反向遍历不是额外link type | 同两端的字段来源、数量限制、状态推进或人员角色可以是不同联系；不能全部缩为“包含/引用” |
| K22 附属内容归属 | 属性归具体类型；规则归动作/关系/对象的适用路径；维度保留观察对象、来源、范围与粒度 | 同名status不跨对象合一；普通字段不自动成为维度；业务类型不能仅藏在分类维度，关系却接通用对象 |
| K23 一量一口径 | 量写清值表达式、角色、归属、阶段、过滤/粒度、时间、单位和默认覆盖；公式引用明确有序操作数 | 同owner或公式看起来正确不证明操作数正确。账户公式须补齐全部基础量，资金金额、表单值、局部欠款不可混写 |
| K24 业务关系卡 | 每条联系讲清具体两端、业务含义、连接字段/多跳、条件/约束、动作、结果、可推与不可推及来源 | 人员创建/经办/审批角色必须由实际字段和动作支持；权限检查不等于审批，状态已审核不自动证明谁批准或实物流转 |
| K25 明细与资源 | 主图默认明细收进单据；保留行身份、商品、仓库、来源行、数量/金额及粒度；必要的行级承诺仍可独立记录 | 折叠不能丢商品/仓库/来源边，不把每张明细表当业务主本体，也不无差别删明细；对象点击仍能展开明细 |
| K26 问题分层 | 确认业务错误、真实缺源码、历史引文/定位问题分开，历史已处理项与当前有效问题去重 | 143待审、旧14标记、91引文错等都不能直接叫业务幻觉或真实缺证。原误审也可根据实际源码撤销，不能永远继承PARTIAL |
| K27 同一有效版本 | 目录、场景、图、属性/指标列表和详情消费同一有效结构，展示零模型 | 场景只用显式relationRefs；不按同端点补边。汇报副本去技术字样不等于业务已核，v6是可订正参考不是答案或固定节点数 |

## 5. 记录级补读、核对、纠正及采用

| 知识项 | 完整闭环 | 实施与验收重点 |
|---|---|---|
| K28 按记录发现 | 保存原记录/原答准确地址、错误位置、类型、前像和必要源码需求 | 自动能查连续引文、typed依赖和已锁字段，业务量错配仍可能需具名原文审定；不宣称自动发现全部语义错误 |
| K29 有界补读 | 先查实际已发送→已有同源父范围→冻结Reader定向补段；不足再明确边界 | 区分已提供未使用、只缺静态类型判定、同源可补和外部真缺证；不要求运行数据库实例或靠想象补流程 |
| K30 具名局部PATCH | 固定真实原前像、问题、实际坏答、允许变化字段、同源材料；模型仅给允许补丁 | 不预填Agent正确after；不把原答多数意见当依据；合法源码但对应相邻另一个量仍错，须固定实际赋值/调用位置 |
| K31 稳定三次预算 | 当前policy-v1按sourceBasis+真实原任务+类别/记录位置+原前像形成身份；在真实预约点最多三次物理启动 | 失败启动和已核历史启动计数，精确复用不增；改task/plan名不能清零；同记录原任务须锚定真实候选provenance |
| K32 重开与历史 | origin绑定run/task/fingerprint；先核前轮started/outcome/实际原答与来源 | 合格前轮不继续，未知终态不盲重试，明确失败才用剩余次数。满额仍审历史；R2历史错误不撤销有效R3 |
| K33 作者与采用 | 保存Luna原答、Agent源码审定、程序地址生成、机械合成definition及实际采用决定 | before+真实PATCH须与MODEL_LOCAL_CORRECTION后像逐值相同；原Agent审定不能包装成Luna输出；新补丁默认提案 |
| K34 隔离与守恒 | 旧四kind先过整答JSON/Schema，再对记录及真实typed依赖局部隔离；第二层按显式逐记录合同保兄弟，变更带前像和实际入边处理 | 整答结构失败仍阻断结构消费；结构合法后的局部越界不能抹正确独立关系；不按自由dependsOn扩大删除，不把旧整答review用于复合新版本 |

有限续读已在首轮正式机制中区分“可继续核读”和“合格引用”：Schema合法L中的唯一具体CURRENT、准确selectionKey来源观察即使因局部证据问题隔离，仍可在`pendingReadingCandidates`以`UNVERIFIED_PRIOR_CANDIDATE`供R/B核读；原`validReferenceCatalog`不变，P06/P10仍可隔离其未合格依赖。缺记录、GENERAL或多个端点仍不由程序猜选。这条已实施机制不等于旧四kind已全面支持多主体，也不使待核记录自动获得准入。

### 不同“三轮”不可混用

早期薄实验有“初答后至多三轮修正”，定向修正实验有“初始补丁+三次修正”的历史约定。它们不是当前生产预算。**当前plan-v3/config-v11记录策略是每稳定记录总共最多三次物理启动，已核历史也占额度**，并受原400启动/6并发父预算约束；不是额外三次。旧三目标各用满3/3，本次只能重开原答，不能换名发第四次。

### 真实纠正例及有限证据

其它入库来源量：曾把preNumber引用的原数量写成相邻排当前单累计量；引文虽真实仍语义错误，固定实际赋值位置后由真实Luna PATCH纠正。另一条单位说明曾引用不存在的`depotItem.setOperNumber(oNumber);`，程序按实际发送正文定位两个错引位置。销售退货的一条规则曾误改owners并把共用状态分支当当前路径，最后只授权错误字段，正确归属保持。三条最终采用确为真实旧前像加真实补丁，另50条补充仍标Agent源码审定。

这支持“目标定位+有限PATCH+原文审定”的机制，不证明任意Luna回答都会正确。顶层白名单对businessUnit等复杂字段内部的保护缺口，已由后继policy-v2有限对象子字段锁补齐：原前像与真实PATCH合成后像，审计及正式采用共用同一锁检查；数组仍只允许整体锁定，不扩成任意JSON Patch或数组元素编辑。未审补丁仍不能自动采用，其余复杂结构及全量语义义务继续保留。

## 6. 调用、容量、故障、性能与正式链路

| 知识项 | 正确做法 | 已证实不能这样做 |
|---|---|---|
| K35 范围和计数 | 固定用途选择及真实依赖闭包，记录逻辑任务/新启动/复用/修正/阻断/回答/采用分别计数；最多6并发只作用独立就绪任务 | 395逻辑范围不能重新展开2314背景节点；339入口+944对不是当前调用数；不把273正式候选与390私有V2候选合计 |
| K36 精确复用 | 源码、用途、前置、提示、Schema、配置和真实Provider身份的准确请求绑定；历史原答可作为历史输入 | 历史沿用不冒充精确缓存命中；未知STARTED不重发。LongNode/IntNode同值用规范JSON字节比对，不按内存节点类误报漂移 |
| K37 定位与顺序 | 程序生成任务/类别/局部号地址，typed重绑；多来源sourceMenu首次顺序稳定 | 旧l1碰撞不能隔离正确端点；导航Map.copyOf可跨JVM换序。兼容旧导航只在唯一成员及全内容完全相同时恢复旧数组，其余业务数组不得排序 |
| K38 完整上下文 | 实际UTF-8指令+输入+Schema+包装分项计MB，另报入口UTF-16字符、回答与耗时；R/B等真实完整前置后再量 | 后台351MB source-map、324MB manifest、Java堆、Provider门、模型窗口不是同一件事；无真实前置不冒充全量最大值 |
| K39 Schema和故障 | 同一合同发送/解析/保存/重开；表示压缩保持有限正反例及真实Provider运输，再单独验业务 | 147KB冗余Schema、not/uniqueItems形状、PATCH.required不全可在无业务源码时失败。max_output_tokens不自动等于超上下文；capacity、权限/IPC和OOM也不是业务识别错误 |
| K40 发布与性能 | 复用原执行器/Store/Reader/Publisher；进程内已验证对象可复用，新持久边界仍fresh验证。记录wall、RSS及结果等价 | 不建新运行框架，不用12GB堆当性能修复；不可根据一次局部提速宣称全链/全仓解决，不为优化跳过来源/摘要/canonical门 |

实验自设门曾获准放宽，但真实CLI的1048576字符门仍拦截；加倍私有字符门并未改变实际入口能力，后已撤回。生产继续分别检查已知字节门、字符门和Provider限制，超限零调用，不静默摘要、删源码或换模型。取消实验软件门不等于上游窗口无限。

Schema必须覆盖所有已声明属性的required规则，禁止Provider已知不兼容形状；本地重复引用检查不能因去除uniqueItems而丢失。根可达定义和相同子树共享只改变表示，不能把固定引用集合换成任意字符串。有限实例等价、服务可运输、业务语义正确是三道不同门。

另有明确的职责收敛：真实R以REPORT_ONLY报告旧记录问题，不生成替换/撤回；B以DEFERRED_TO_DIAGNOSTICS保持纠错数组为空，继续交业务量/指标/状态。它减少了旧任务附加修订职责，**不是无损Schema压缩**；旧FULL_REVISION仍按原版本读取。任务策略、生成Schema、提示、指纹和消费者须同步；不能用后来第二层PATCH能力追认旧R/B已完成自动修订，也不为修Schema重跑已保存的大型证据准备。

### 6.1 后继A—E与M1—M4的正式实验结论

这些结论来自同一存量正式链路，不重跑395或读取几千新任务，输入仍为固定395范围、53补充和1006原答。机制已合入生产设计；原答、失败、旧版和被中断候选分别保留，不再把“实验通过”直接解释为所有生产业务正确。

| 机制与实验证据 | 已迁入的代码设计 | 必须保留的反例／边界 |
|---|---|---|
| policy-v2对象子字段保护 | 补读合同：审计与正式采用都核同一合成后像及锁位置 | 父替换、子删除、改正确单位／归属仍拒绝；v1严格读取和稳定三次额度不变 |
| 同次`VerifiedRefinementBase` | 两层§11.2：Reader私有创建的轻量已核绑定交给Context／Publisher | 错store／basis／scope／准确引用拒绝；独立CLI／新进程仍fresh，无全局缓存 |
| M1内部材料所有权 | 两层§11.4：typed清单读取及private canonical recipe视图 | 外部输入及公开getter仍防御；坏图／身份／范围仍拒绝，原规范字节不变 |
| M2逐行核验与只读字节流 | 两层§11.4、验收§10：全部行严格核完再成功 | 转交流的外部write曾能改owned数组，已用标准FilterInputStream修复并保留真实RED；坏晚行／SHA／重复ref仍拒绝 |
| M3展示不携raw全文 | 两层§11.4：仅HTML／Markdown private投影省装配，完整公开Reader仍保raw | 必须核实际分派；页面相同不等于校验完整或确实未装配raw |
| M4正式A/B与完整守恒 | 两层§11.5、验收§10 | 27检查与全内容守恒通过；整体峰值仅降6.6%、耗时增95.2%，性能未达目标。函数级回退原因未定位，不删检查制造通过 |

准确源、请求、原答、测试与阶段收据由[A—E交付](production-thin-remediation-delivery-20261024.md)和[M1—M4交付](memory-thin-implementation-delivery-20261024.md)拥有。本文不另造第二套执行协议，不以低于旧9.56GB的一次读数夸大同轮收益，也不把材料清理当作已证明模型上下文变小。

### 6.2 Codec薄实施的后继结论

[2026-10-25交付](codec-thin-implementation-delivery-20261025.md)将测得的编码／严格UTF-8分配热点收敛到现有共享Codec：复用现有Jackson UTF-8 generator、按调用隔离输出缓冲，使用ImmutableBytes准确值比较，并以16,384个UTF-16字符槽（约32KiB）的CharBuffer循环严格解码。输出转义、补充字符、数字、深度、重复键及异常边界仍受既有合同约束；不是改存储格式、放松Reader或换模型。

30项直接检查与新旧边界矩阵、相同正式链的五payload和来源／业务守恒已有限通过。匹配对照准备＋执行34.28→18.79分钟，峰值RSS8.577→8.684GB；提速和累计分配减少已实测，高内存未解决。旧M1—M3的49.76分钟不能拿来当此次Codec旧侧。P2整树副本没有独立热点优先级证据，未改；后继先核Step05重复重开和payload驻留，不以减少合法核验换性能。

完整处理、消费者、异常与身份门归[共享canonical合同§1.1](../../references/canonical-persistence-identity-contracts.md#11-当前codec的生产详细处理)，模块当前状态归[两层设计§11.6](layered-architecture.md#116-codec缓冲薄改与字节合同门已有限正式验收)。本节只保留可复用机制与已证实边界，不拥有另一套Codec规范。

### 6.3 读取核验的成功机制与路径验证教训

本批将成功机制压到三个现有类：Reader私有返回目录及同次controls，Adapter v2只调用严格Reader；材料实例内只记住准确同一不可变corpus的成功完整证明。全部来源／覆盖门、不同对象重核、失败不登记、并发单飞和fresh边界保持。36项直接检查及339份真实入口摘要、全五payload／原答／业务图守恒通过，没有业务模型调用。具体字段和消费者归输入§10.6、两层§11.7与验收§12。

必须记录的验证设计错误：最初沿用的零任务ontology-refinement大链路没有进入改动的首层Adapter／Assembler；它只能证明发布守恒与全局负载，不能证明本批提速。已从真实冻结请求／canonical stores调用实际Adapter补对照，进程45.570→23.761秒、RSS3.232→2.188GB；不是想象证据或重跑395。正式控制15.62→20.39分钟和9.500→8.951GB保留，不掩盖回退，也不归因未调用的代码。后继每项性能计划都须先证明入口命中，再分层测量。不能仅看classpath已加载新class、测试通过或图相同就声称生产热点已改善。

材料强引用局限、命中后的防御副本补例及旧测试名作为非阻断余项；F02只诊断，未做全局材料共享或生命周期改造。全部原件和准确收益边界见[本批交付](read-verification-thin-delivery-20261025.md)。

## 7. 已证伪或不得复用的设计

| 旧做法 | 根因 | 采用的替代机制 |
|---|---|---|
| 同次读共享Controller并自组全包流程 | 共享实现掩盖不同业务用途，模型只描述保存逻辑 | K03、K10、K17：逐用途具体定义后联合核对 |
| 不断加“拒绝泛化”提示 | 输出角色和归属仍自由，定义未贯穿关系和量 | K11–K15、K19–K24：固定具体定义、比较槽、量角色和typed依赖 |
| 全局事实下标/逐位置回应/数字数组 | 机械作答过重，重复编号或持续枚举至截断 | K06、K08、K37：程序生地址，模型只交业务记录和必要短引用 |
| 单包追加全部恢复材料/递归prepared包 | 任务范围膨胀，实验与正式实发不等价 | K04–K06、K38：准确闭包，补齐与压缩分别计量 |
| 来源不知实例就不承认类型/关系 | 混淆静态语义与某次运行发生事实 | K03、K12、K13：类型和机制可确认，运行值仍未知 |
| 名称/共表/同端点自动合并 | 合并不同业务及不同条件的联系 | K18–K21：有据同异、冲突组件阻断、条件变体和入边守恒 |
| 孤立真实引文证明任意业务量 | 引文合法但选错相邻赋值、分支或阶段 | K14–K16、K23、K30：绑定位置、角色、完整路径和原文审定 |
| 整答结构合法后，一个坏位置否定整答/整方法 | 正确兄弟和后续关系一起消失 | K14、K26、K34：逐记录/真实依赖局部隔离，完整性另判；JSON/Schema门不绕过 |
| 按当前数量是2就永久拒绝整个用途 | 把技术装配限制当业务唯一性 | K11：新REFERENCE/BINDING已按完整定义目录/逐关系端点；旧版本strict门仍保留，不再视作整个当前通路未迁 |
| 旧review签新复合结果/手工after叫模型纠正 | 来源、作者和当前有效版本脱节 | K20、K33：原答版本、前像及真实PATCH机械合成，独立采用 |
| 重开只看剩余次数 | 成功/不明前轮也可能误发下一轮 | K31、K32：稳定预算+不可变origin+真实终态恢复 |
| 为性能重排严格匹配分支 | 提前读取缺失facet字段会改变原异常行为 | K40：撤回未证明等价的顺序优化；保留原接受路径，另做请求级复用 |

## 8. 当前有限验证、尚未解决和不变的原件

395固定分解为93L/205R/31C/66B，来自所选31后端入口及其真实用途；原5入口/2指定包对对应首批99逻辑职责，不是7个模型调用。正式395历史批次273候选/121调用前阻断/1失败；私有V2后来形成390候选/5B无完整候选，是不同版本。两层迁移对395均有去向，不等于全部正确。原五旧B中两项保留有据NO_LINK，另外三场景的量/指标/状态由第二层有界补充采用，不能伪造三份旧B已返回完整回答。

业务覆盖由实际冻结范围决定：已有财务/统计可继续整理解读，只有系统用户/权限材料不能自行补成人事/薪酬流程；不能为了每个场景都有人/财/仓/物/事而编无证边。旧q40/m12等过度保守判断可据实际参数/SQL双分支纠正，但采用有限收付口径不等于已证明更强供应商预付款余额和消费业务。

三场景正式迁移的历史run `1c315ccc3b8ca686b73def66814a0334483682ed2ae0e33be59994116bacf439`已执行、发布、新进程重开；新增业务启动0。53补充（50 Agent原文审定+3实际模型纠正）、1006原答和全部旧业务记录保持。图52节点/228边及完整交互保持，正式准入仍WITHHELD。后继A—E、M1—M3及Codec各有独立正式收据，不把本run继续标作最新。六条历史机械问题有原任务/轮次，不等于六个新增业务错误或六个当前待审项。

| 测量 | 实际结果 | 可作何结论 |
|---|---|---|
| 缺依赖四段补齐 | 实际输入336451B、Schema3556B；36.853s/RSS0.501GB | 同源源码和实际出站闭包通过，不是新模型语义验收 |
| 跨run真实预约控制 | 三隔离案例39.883s/RSS0.513GB；0新业务启动 | 成功/不明不误重试、真实坏答只准备剩额；scripted不是新Luna推理 |
| 同一HTML少一次reopen | 153.576→150.459s；RSS7.650→8.140GB | 未证明显著整体收益 |
| 219058441B输入摘要阶段 | 13.821→1.760s；RSS4.440→0.529GB；旧SHA相同 | 局部精确复用有效，不能外推全流程 |
| 正式execute/独立HTML | 853.152s/RSS9.217GB；127.472s/RSS8.011GB | 整体加载仍重；全量语义与全局性能义务不关闭 |

当前开放：全量语义、自动发现/审定全部目标错配、限定类型对应的受保护正例、完整操作效果/单位可比性、通用补读装配、明确结构化阅读出口、全局共享/按需材料及全清单真实R/B容量。新多主体端点、对象子字段锁、同次已验证基线传递及封存两层交接已有有限正式消费者，不再全部列为待接；旧版本strict读取不改造。任意数组元素编辑属于本轮明确不做，不为“全面能力”扩工程。性能分路径按回执解释，不把旧9GB结果或新2.428GB都当全系统现状。原25项及EXP/CG的关闭范围不扩大。

[20261025第二轮审计](../../reviews/evidence-ontology-three-phase-reaudit-20261025.md)登记过retainedText拼接、ADD采用检查、缺raw误伤兄弟及多主体载体问题；这些是当时快照，不能继续整组当当前缺口。后继代码已有物理分块、数值阶段、links→relations、局部隔离及新R/B端点消费者；各自有限实现和未证范围由当前31组矩阵区分。这里不追改历史成功/失败，也未据文档订正认定395/53/1006中哪份已受损。

## 9. 生产合并覆盖矩阵

以下各生产章节已经容纳机制、输入输出、实际消费者、失败边界和验收要求；不是仅引用本文。详尽字段仍由原合同拥有，本文不复制一套冲突Schema。

| 知识项 | 生产权威章节 |
|---|---|
| K01–K09、K35–K39输入部分 | [输入合同§10](source-first-input-contract.md#10-实验知识合入选材复用与容量的生产边界) |
| K10–K17、K22–K23、K34 | [响应合同§15](source-first-response-contract.md#15-实验知识合入具体对象关系与计算的语义边界) |
| K18–K27 | [两层设计§10](layered-architecture.md#10-第二层生产算法与业务图的完整语义合同) |
| K28–K34 | [补读纠正合同§生产记录闭环](reviewed-supplement-contract.md#生产记录闭环的字段状态与实际消费者) |
| K36–K40执行/性能 | [两层设计§11](layered-architecture.md#11-执行复用故障与性能的生产边界) |
| 全部模型职责和局部纠正输入 | [提示设计§10](prompts.md#10-两层实验知识合入提示设计与防过度作答) |
| 全部知识项的正反例与验收分母 | [验收合同§9](acceptance.md#9-全实验知识的生产验收矩阵) |
| 全部证伪与退役机制 | [纠错退役表§6](corrections.md#6-全实验合并后的禁止回归项) |

## 10. 实验来源家族与保存规则

逐文档覆盖见[归集清单](experiment-document-migration-map.md)：盘点开始时95份模块顶层Markdown及3份research，按当前规范、实验家族、交付实测或已退役入口分类；新总设计和覆盖清单不伪装成旧来源。早期仓库外`ontology-luna-*`及模块`experiments/*/frozen-*`由对应历史设计的原引用继续定位，不复制/改写原字节。已完成实施计划仅拥有当时执行和验收收据，不继续充当活跃合同。

维护顺序固定为：核真实错误和原件→更新实验知识/状态→更新相应生产权威章节→只在获授权范围实现→正式出站、发布、重开与结果守恒验证。没有实物的设计标待实施；旧失败保留且指明替代机制；不新增强模型、业务名称分支、通用解析器/恢复框架或无限补问。

## 11. 逐知识项的原件、状态与生产去向

以下行号是本次核对原件时的定位，链接直达原章节；历史设计的“应做”与后继交付的“已验证”结合阅读。
“有限生产”仅指对应实现/样本已贯通，不把整条原则、全量语义或自动审定整体计为完成。

| 知识项 | 原实验/收据章节及行 | 成熟度及未完成边界 | 生产所有者 |
|---|---|---|---|
| K01 | [experiment-fidelity-audit-20261016.md · 5. 正确的修复与验收基准](experiment-fidelity-audit-20261016.md#5-正确的修复与验收基准)（行56） | 有限生产：冻结Reader/来源检查已用；全部任务语义不继承 | 输入§10.1 |
| K02 | [research/jdt-pruning-20261016.md · 结论](research/jdt-pruning-20261016.md#结论)（行3）；[research/existing-pruning-tools-20261016.md · 解析与分析工具：按已知缺口选用](research/existing-pruning-tools-20261016.md#解析与分析工具按已知缺口选用)（行30） | 已有索引可复用；自动裁决任意代码无关性未实现 | 输入§10.1–10.2 |
| K03 | [frontend-use-two-round-verification-20261018.md · 1. 实际执行了什么](frontend-use-two-round-verification-20261018.md#1-实际执行了什么)（行7） | 逐用途机制有限生产；旧四kind多主体仍受限 | 输入§10.1、响应§15 |
| K04 | [dependency-reading-v4-verification-20261018.md · 3.1 保存链：原答不足与重复证明义务并存](dependency-reading-v4-verification-20261018.md#31-保存链原答不足与重复证明义务并存)（行43）；[record-correction-loop-delivery-20261024.md · 已验证机制](record-correction-loop-delivery-20261024.md#已验证机制)（行9） | 有限生产闭包/补读已核；全清单必要依赖尚未全验 | 输入§10.1 |
| K05 | [dependency-reading-v4-verification-20261018.md · 2. 哪些确实改善了](dependency-reading-v4-verification-20261018.md#2-哪些确实改善了)（行19） | 有限完整计算材料已核；材料齐不等于算法已正确识别 | 输入§10.1–10.2、响应§15 |
| K06 | [context-pruning-analysis-20261016.md · 6. 已证明还能压缩多少](context-pruning-analysis-20261016.md#6-已证明还能压缩多少)（行113）；[experiment-fidelity-audit-20261016.md · 2. 哪些实现了，哪些没有忠实迁移](experiment-fidelity-audit-20261016.md#2-哪些实现了哪些没有忠实迁移)（行17） | 部分投影已实施；全部表示/全局重复清理仍开放 | 输入§10.2 |
| K07 | [context-pruning-analysis-20261016.md · 4. 不止构造器：完整候选清单](context-pruning-analysis-20261016.md#4-不止构造器完整候选清单)（行60）；[research/existing-pruning-tools-20261016.md · 为什么不能按代码形状直接剪掉](research/existing-pruning-tools-20261016.md#为什么不能按代码形状直接剪掉)（行44） | 裁剪候选/保护反例已归纳；不宣称目录整类删除已获证明 | 输入§10.2 |
| K08 | [evidence-ownership-corrective-design.md · 2. 修改一：让可见材料边界与可引用边界一致](evidence-ownership-corrective-design.md#2-修改一让可见材料边界与可引用边界一致)（行36）；[two-layer-formal-delivery-20261023.md · 生产接入](two-layer-formal-delivery-20261023.md#生产接入)（行11） | 连续块有限生产；跨删除区间拼接已否定 | 输入§9.2/10.2 |
| K09 | [dependency-reading-v4-verification-20261018.md · 3.1 保存链：原答不足与重复证明义务并存](dependency-reading-v4-verification-20261018.md#31-保存链原答不足与重复证明义务并存)（行43） | 有限XML写绑定已接；复杂动态表达式不猜测 | 输入§10.1 |
| K10 | [frontend-use-two-round-verification-20261018.md · 3. 哪些成功，哪些没有成功](frontend-use-two-round-verification-20261018.md#3-哪些成功哪些没有成功)（行45） | 三个具体类型有限支持；非全量十类识别成功 | 响应§15 |
| K11 | [evidence-ownership-corrective-design.md · 5. 修改四：允许多实体，关系确认后冻结每条归属](evidence-ownership-corrective-design.md#5-修改四允许多实体关系确认后冻结每条归属)（行171）；[nonfatal-reading-continuation.md · 最小合同与处理](nonfatal-reading-continuation.md#最小合同与处理)（行37） | 二层逐记录多owner有限生产；旧四kind全面多槽待实施 | 响应§15、两层§10 |
| K12 | [frontend-use-role-bound-v3-verification-20261018.md · 2.1 比较错双方：采购两项已纠正，其他用途尚未全部确认](frontend-use-role-bound-v3-verification-20261018.md#21-比较错双方采购两项已纠正其他用途尚未全部确认)（行25） | 固定比较槽有限有效；其他用途仍须逐条验 | 响应§3/15 |
| K13 | [frontend-use-two-round-verification-20261018.md · 4.2 输入任务有限，输出却仍允许混入另一交接](frontend-use-two-round-verification-20261018.md#42-输入任务有限输出却仍允许混入另一交接)（行69）；[business-ontology-relation-explanation-thin-experiment-design.md · 4.2 连接字段的准确性](business-ontology-relation-explanation-thin-experiment-design.md#42-连接字段的准确性)（行83） | 方向和保存链已有限核；不自动推运行完成 | 响应§15、两层§10.2 |
| K14 | [dependency-reading-v4-verification-20261018.md · 3.2 计算已经读出，却被整份方法隔离](dependency-reading-v4-verification-20261018.md#32-计算已经读出却被整份方法隔离)（行55） | 正确调用保留已有工程验证；完整状态算法仍分开验 | 响应§15 |
| K15 | [dependency-reading-v4-verification-20261018.md · 3.3 业务绑定仍在回答“页面字段来自哪里”](dependency-reading-v4-verification-20261018.md#33-业务绑定仍在回答页面字段来自哪里)（行73）；[frontend-use-role-bound-v3-verification-20261018.md · 2.3 量和指标错配：显式错误通道封住，正确累计口径没有识别完整](frontend-use-role-bound-v3-verification-20261018.md#23-量和指标错配显式错误通道封住正确累计口径没有识别完整)（行61） | 五量族/阶段分工已接；历史模型量错配不追认正确 | 响应§15 |
| K16 | [frontend-use-role-bound-v3-verification-20261018.md · 2.3 量和指标错配：显式错误通道封住，正确累计口径没有识别完整](frontend-use-role-bound-v3-verification-20261018.md#23-量和指标错配显式错误通道封住正确累计口径没有识别完整)（行61）；[reviewed-supplement-formal-delivery-20261023.md · 真实模型补丁的正式发布及最终核对](reviewed-supplement-formal-delivery-20261023.md#真实模型补丁的正式发布及最终核对)（行54） | 三场景有限补齐/审定；不是任意公式自动语义通过 | 响应§15、两层§10.2 |
| K17 | [frontend-use-two-round-verification-20261018.md · 6. 保留机制及下一版的最小修改边界](frontend-use-two-round-verification-20261018.md#6-保留机制及下一版的最小修改边界)（行94） | 逐用途后共享核对保留；共享方法一次组织全流程被否定 | 响应§15、提示§10 |
| K18 | [canonical-cross-group-experiment-design.md · 5. 候选发现：程序如何找到值得共同读的定义](canonical-cross-group-experiment-design.md#5-候选发现程序如何找到值得共同读的定义)（行106） | 有限分组/显式任务已有；不做全记录全排列 | 两层§10.1 |
| K19 | [canonical-consolidation-experiment-design.md · 4. 核心机制：什么合并，什么保持独立](canonical-consolidation-experiment-design.md#4-核心机制什么合并什么保持独立)（行82）；[canonical-cross-group-experiment-design.md · 16. 实测结果与迁移裁定](canonical-cross-group-experiment-design.md#16-实测结果与迁移裁定)（行512） | 内部同异内核及有限历史重放已接；新正式审定包只允许ADD_RECORD，当前relations端点重绑／闭包未齐，不能据此启用新SAME。旧use可选review消费者的传递冲突防护另需核查；自动判同异全覆盖未实现 | 两层§10.1 |
| K20 | [canonical-cross-group-experiment-design.md · 10. 程序如何应用决定](canonical-cross-group-experiment-design.md#10-程序如何应用决定)（行309）；[two-layer-formal-delivery-20261023.md · 生产接入](two-layer-formal-delivery-20261023.md#生产接入)（行11） | sourceFacets及历史typed变更已有限生产；新正式SAME仍关闭，当前relations等实际入边尚不具备完整重绑／闭包，不把links夹具通过当当前目录已覆盖 | 两层§10.1/10.3 |
| K21 | [business-ontology-refinement-thin-experiment-design.md · 4. 方案A：业务联系归一，条件作为变体保留](business-ontology-refinement-thin-experiment-design.md#4-方案a业务联系归一条件作为变体保留)（行63）；[business-ontology-refinement-thin-experiment-design.md · 14. 最终交付与验收](business-ontology-refinement-thin-experiment-design.md#14-最终交付与验收)（行304） | 联系族/条件变体已有有限结果；不能按同端点自动去重 | 两层§10.1–10.2 |
| K22 | [business-ontology-relation-explanation-thin-experiment-design.md · 17. run-3：剩余五类记录的完整核审执行合同](business-ontology-relation-explanation-thin-experiment-design.md#17-run-3剩余五类记录的完整核审执行合同)（行400） | 属性/规则/维度逐项审定有限迁入；自动语义归属未保证 | 响应§15、两层§10.2 |
| K23 | [business-ontology-relation-explanation-thin-experiment-design.md · 18. run-4：六类问题零模型薄实验的实际采用](business-ontology-relation-explanation-thin-experiment-design.md#18-run-4六类问题零模型薄实验的实际采用)（行463）；[reviewed-supplement-formal-delivery-20261023.md · 真实模型补丁的正式发布及最终核对](reviewed-supplement-formal-delivery-20261023.md#真实模型补丁的正式发布及最终核对)（行54） | 账户基础量等有限补齐；操作数/阶段语义仍需核原文 | 响应§15、两层§10.2 |
| K24 | [business-ontology-relation-explanation-thin-experiment-design.md · 4. 每条关系必须解释什么](business-ontology-relation-explanation-thin-experiment-design.md#4-每条关系必须解释什么)（行66）；[business-ontology-relation-explanation-thin-experiment-design.md · 16. run-2：全部183剩余关系的实际核审与薄投影](business-ontology-relation-explanation-thin-experiment-design.md#16-run-2全部183剩余关系的实际核审与薄投影)（行372） | 关系卡/有限历史审定及正式消费者已接；不编审批/结算边 | 两层§10.2 |
| K25 | [business-ontology-relation-explanation-thin-experiment-design.md · 10. 新图怎样消费，用户会看到什么](business-ontology-relation-explanation-thin-experiment-design.md#10-新图怎样消费用户会看到什么)（行242）；[two-layer-formal-delivery-20261023.md · v6差异与未关闭义务](two-layer-formal-delivery-20261023.md#v6差异与未关闭义务)（行59） | 明细折叠/资源边/交互有限生产；不是禁止一切行级对象 | 两层§10.4 |
| K26 | [business-ontology-refinement-thin-experiment-design.md · 7. “待核与缺口”怎样分类、去重](business-ontology-refinement-thin-experiment-design.md#7-待核与缺口怎样分类去重)（行142）；[business-ontology-relation-explanation-thin-experiment-design.md · 18. run-4：六类问题零模型薄实验的实际采用](business-ontology-relation-explanation-thin-experiment-design.md#18-run-4六类问题零模型薄实验的实际采用)（行463） | 三类问题和历史去重已有限核；旧数字不作当前错误率 | 两层§10.3 |
| K27 | [business-ontology-relation-explanation-thin-experiment-design.md · 10.3 同一结构消费](business-ontology-relation-explanation-thin-experiment-design.md#103-同一结构消费)（行258）；[two-layer-formal-delivery-20261023.md · 验证证据](two-layer-formal-delivery-20261023.md#验证证据)（行39） | 同结构/图/列表消费者有限验证；v6非全局语义真值 | 两层§10.4 |
| K28 | [record-correction-loop-experiment.md · 薄机制](record-correction-loop-experiment.md#薄机制)（行13）；[record-correction-loop-delivery-20261024.md · 已验证机制](record-correction-loop-delivery-20261024.md#已验证机制)（行9） | 机械问题按记录发现已有；自动发现所有业务错配待实现 | 补读合同生产闭环 |
| K29 | [record-correction-loop-delivery-20261024.md · 已验证机制](record-correction-loop-delivery-20261024.md#已验证机制)（行9）；[business-ontology-relation-explanation-thin-experiment-design.md · 5. 证据处理顺序：先复用，再定向补查](business-ontology-relation-explanation-thin-experiment-design.md#5-证据处理顺序先复用再定向补查)（行120） | 同源定向补读及真实出站闭包有限核；外部缺证不补想象 | 输入§10.1、补读合同生产闭环 |
| K30 | [reviewed-supplement-formal-delivery-20261023.md · 真实模型纠正及已暴露的机制问题](reviewed-supplement-formal-delivery-20261023.md#真实模型纠正及已暴露的机制问题)（行30）；[reviewed-supplement-formal-delivery-20261023.md · 真实模型补丁的正式发布及最终核对](reviewed-supplement-formal-delivery-20261023.md#真实模型补丁的正式发布及最终核对)（行54） | 三条实际Luna PATCH已审定；policy-v2有限对象子字段锁及采用共用检查已正式实现，任意结构／数组元素编辑未开放 | 补读合同、提示§10 |
| K31 | [record-correction-loop-delivery-20261024.md · 已验证机制](record-correction-loop-delivery-20261024.md#已验证机制)（行9） | 稳定记录三次总启动有限生产；更早全部历史未统一 | 补读合同生产闭环 |
| K32 | [record-correction-loop-delivery-20261024.md · 已验证机制](record-correction-loop-delivery-20261024.md#已验证机制)（行9） | 跨run origin/成功与未知不重试已核；无origin旧槽拒猜 | 补读合同生产闭环 |
| K33 | [reviewed-supplement-formal-delivery-20261023.md · 真实模型补丁的正式发布及最终核对](reviewed-supplement-formal-delivery-20261023.md#真实模型补丁的正式发布及最终核对)（行54） | 真实PATCH作者与50Agent审定分开；不可人工after冒充模型 | 补读合同生产闭环 |
| K34 | [nonfatal-reading-continuation.md · 最小合同与处理](nonfatal-reading-continuation.md#最小合同与处理)（行37）；[two-layer-formal-delivery-20261023.md · 已证实并修正的消费缺陷](two-layer-formal-delivery-20261023.md#已证实并修正的消费缺陷)（行27） | 待核可读/准入分离及局部overlay已接；整答Schema门不绕过 | 响应§15、补读合同 |
| K35 | [all-evidence-v2-execution-20261020.md · 最终交付与验收边界](all-evidence-v2-execution-20261020.md#最终交付与验收边界)（行5）；[two-layer-formal-delivery-20261023.md · 范围与完成含义](two-layer-formal-delivery-20261023.md#范围与完成含义)（行5） | 395处置与背景2314分开已核；不表示395语义全验 | 输入§10.3、两层§11 |
| K36 | [two-layer-formal-delivery-20261023.md · 本次新阅读与原答复用](two-layer-formal-delivery-20261023.md#本次新阅读与原答复用)（行19）；[two-layer-formal-delivery-20261023.md · 已证实并修正的消费缺陷](two-layer-formal-delivery-20261023.md#已证实并修正的消费缺陷)（行27） | 历史沿用/真实请求精确复用有限生产；漂移不自动新发 | 输入§10.3、两层§11 |
| K37 | [two-layer-formal-delivery-20261023.md · 已证实并修正的消费缺陷](two-layer-formal-delivery-20261023.md#已证实并修正的消费缺陷)（行27） | 程序地址/IntLong/跨进程导航修正有限核；不得对其它业务数组普遍排序 | 输入§10.3、两层§11 |
| K38 | [context-pruning-analysis-20261016.md · 1. 核对范围与真实大小](context-pruning-analysis-20261016.md#1-核对范围与真实大小)（行7）；[schema-size-and-contract-audit-20261019.md · 1. 先纠正比较口径](schema-size-and-contract-audit-20261019.md#1-先纠正比较口径)（行9） | 分项容量已测；全清单真实R/B最大值仍未完整测得 | 输入§10.4、两层§11 |
| K39 | [provider-schema-diagnosis-20261019.md · 2. LOCAL的因果对照和修正](provider-schema-diagnosis-20261019.md#2-local的因果对照和修正)（行13）；[nonfatal-reading-continuation.md · Schema组合故障的有限修复](nonfatal-reading-continuation.md#schema组合故障的有限修复)（行90） | 有限Schema运输修复/显式职责收敛已接；非所有错误皆超窗 | 输入§10.4、响应§15 |
| K40 | [record-correction-loop-delivery-20261024.md · 重复加载的真实收益和限制](record-correction-loop-delivery-20261024.md#重复加载的真实收益和限制)（行26）；[record-correction-loop-delivery-20261024.md · 保留的边界](record-correction-loop-delivery-20261024.md#保留的边界)（行56） | 正式发布重开/局部摘要收益已测；全链性能仍开放 | 两层§11、验收§9 |
| K41 | [A—E交付](production-thin-remediation-delivery-20261024.md)、[审定合同](reviewed-supplement-contract.md) | 有限对象子字段锁与正式采用共用检查；v1、旧前像及三次额度保持 | 补读合同、两层§11.2、验收§9 |
| K42 | [实际加载诊断](memory-loading-diagnosis-20261024.md)、[M1—M4交付](memory-thin-implementation-delivery-20261024.md) | 内部只读所有权已接，外部防御及完整图／字节检查保留 | 两层§11.4、输入§10.5、验收§10 |
| K43 | [M1—M4交付：直接验证](memory-thin-implementation-delivery-20261024.md#直接验证审阅和证据绑定) | 逐行严格核验及transferTo对抗性RED→GREEN；不暴露owned数组 | 两层§11.4、纠错§7、验收§10 |
| K44 | [M1—M4交付](memory-thin-implementation-delivery-20261024.md) | 展示不装配raw，仍核全部行；公开完整Reader保raw；图／交互及来源守恒 | 两层§11.4、验收§10 |
| K45 | [正式性能实测](memory-thin-implementation-delivery-20261024.md#正式性能实测) | 工程／守恒通过，整体性能目标未达到；旧资源／类摘要仍有消费者，不能盲删 | 两层§11.5、纠错§7、清理计划 |


## 后继实验保全与未迁生产结论

[逐文档迁移保全索引](experiment-document-migration-map.md#未迁实验的结论效果与原件保全)现在同时登记原件、实际结论/效果、验证边界及生产成熟度。**原设计、提示/Schema、输入/原答、失败与旧结果不可因迁文档或清理计划删除、重写或只留最终HTML。** 未复核的迁移状态如实保留，不自动标成已实施。

当前新增待实施结论是[量说明按准确输出归属、关系按字段和角色组织](business-view-derivation.md#量与指标说明关系角色整理待实施薄设计)：原模型q147仅金额，后继共同说明进入单卡；关系重复与调出/调入不同角色应分开。该设计现已有限迁入生产：四量/指标投影及七图角色整理，由[正式交付](../../reviews/evidence-ontology-quantity-role-refinement-delivery-20261101.md)保存107直接、247守恒、468实际点击、正式发布/独立重开及全部失败。没有新增模型回答。全局判同/完整语义仍未审，不扩大旧实验效果。

已有效果继续保留：目录样本54组68属性折叠/不同状态不合；23增量及出处；四真实修复和三对限定采用；v21七图角色/输入保真。全局SAME、所有量/公式边界和整体性能仍未关闭。原实验和正式交付按各自范围记录，后续实现复用成功机制而不是复制最终业务答案；保护反例也随之迁入。

量说明/角色机制的关键避坑：前像先于展示规范化；正确公式无需重复覆盖；外部冲突状态不得被来源facet的VERIFIED冲掉；须真实点击验证单位/字段能看到；原始状态、路径和计算输入边独立守恒。所有未迁生产的实验原件/结论/限制继续保全。

跨来源范围、计量边界与操作效果的[有限接入](../../reviews/evidence-ontology-identity-unit-effect-delivery-20261101.md)复用上述成果：先证明新rule完整继承旧视图，再附分项说明；不能只加版本号便跳过边保真或量投影。已有表示对应不同于类型全等；单位字面量继承不同于汇总可比；VERIFIED空actions不同于动作存在。G0没有真实计量正例时不建自动可比分支。XML只读已核显式条件及父守卫，未知include闭包和完整调用算法保持未证。原l254/l275冲突与当前源码面向分开，不以旧冲突抹掉可用事实，也不自动清掉历史状态。

本批120直接、193守恒、500点击及三次正式CLI/独立重开通过；零新增模型/395派发，原v22完整数据和67图逐项相同。所有原设计、原答、失败和旧产物继续保全；这项生产接入不代表全局SAME、统一单位/币种或库存写入撤销已经自动正确。
