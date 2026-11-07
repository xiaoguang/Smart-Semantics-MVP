# 证据到本体：设计纠错清单

状态：2026-10-16，**框架接线与直接验证完成，计划内真实复测已报告但业务验收未通过**。本页把既有实验和真实代码核对转成可实施的修正决定；不记录执行流水，不改写历史请求、回答、检查、失败记录或既有发布。详细输入输出与类归属由[主设计](README.md)拥有，直接验收由[验收矩阵](acceptance.md)拥有，实施顺序见[实施计划](../../plans/evidence-ontology-framework-implementation.md)。本页的 `EO-C01`—`EO-C24` 是纠错身份，不是已完成任务。

`KEEP` 保留已有效的原则或现有能力；`MODIFY` 修改错误或不足的合同；`DELETE` 删除目标路径中的无效假设或多余环节；`ADD` 补齐尚不存在的接线或检查。一个条目可以同时使用多个决定。各条目保留纠错决定；实施状态以主设计、实施台账及直接测试为准。代码接入不代表模型语义已经通过。

当前实施与真实复测见[报告](verification-20261016.md)：机械实现及有限直接验证不表示采购语义已经通过。历史实验保持只读。

2026-10-17用户确认的页面用途修正已整合到[补充详细设计](source-first-supplement.md)及两份精确合同：目标input-v2／response-v3，input readingItems→逐项结果→候选／定义／具体关系闭合，按输入而非自报候选核覆盖。仅更新设计，未改程序或复测；EO-C08／09进一步明确如下，纠错身份与原25项backlog不变。

## 证据及适用边界

- [最初五调用结论](../../../../../../../ontology-luna-experiment-20261015/findings.json)、[材料审查](../../../../../../../ontology-luna-experiment-20261015/context-audit-20261015/summary.json)和[650条XML树等价检查](../../../../../../../ontology-luna-experiment-20261015/context-audit-20261015/all339-xml-ast-equivalence.json)：支持定向补正文和去重复表示，不证明全部依赖闭合。
- [V3判定](../../../../../../../ontology-luna-v3-validation-20261015/evaluation.json)与[V4判定](../../../../../../../ontology-luna-v4-validation-20261016/evaluation.json)：均为5单包、2联合包；V4引用门禁更严格，通过率不能直接与V3作效果比较。
- [V5](../../../../../../../ontology-luna-v5-probe-20261016/findings.md)、[V6](../../../../../../../ontology-luna-v6-output-probe-20261016/findings.md)、[V7](../../../../../../../ontology-luna-v7-role-probe-20261016/findings.md)、[V8](../../../../../../../ontology-luna-v8-definition-probe-20261016/findings.md)、[V9](../../../../../../../ontology-luna-v9-binding-probe-20261016/findings.md)、[V10](../../../../../../../ontology-luna-v10-value-reading-probe-20261016/findings.md)、[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)：是逐步定位已知问题的薄实验，部分沿用旧A或实体基线，不能累计解释成正式全十类、全仓两轮回归，也不能把A导航当成程序已有的语义能力。
- [原25项Backlog](../../supplements/evidence-to-ontology-improvement-backlog.md)保留问题身份；[根两轮设计](../../../../../../../evidence-to-ontology-design.md)与[HTML](../../../../../../../evidence-to-ontology-two-round-design.html)保存实验阶段设计。正式框架合同以本模块主设计和验收矩阵为准；历史输入不升级为新合同。

## 当前框架与接入位置

### EO-C01：把概念模块、目标API和实际Java接口分开

- **过去的假设／错误：**把 `FrozenAnalysisCorpus`、`ProcessMaterialAssembler` 等设计模块名写成可直接调用的Java类；把目标七项操作全部说成当前公共API，或另建 `analysis.ontology` 与第二套运行框架。
- **实际依据：**[RepositoryAnalysisAgent](../../../src/main/java/org/sourceanalysis/app/RepositoryAnalysisAgent.java)当前只有 `start`、`executeStep`、`inspect`、`artifact`、`render` 五项方法。Step07实际协调者是[DefaultBusinessProcessDiscovery](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java)，其中有嵌套 `FrozenCorpus`、`ReadingPacket` 等私有类型；设计中的五个内部模块并非同名Java类。
- **决定：MODIFY / DELETE / KEEP。**修改实现陈述；删除新公共Agent、新步骤、新Java根包的方案；保留八步骤、现有 `BusinessProcessDiscovery`／`BusinessProcessPublisher` 两个Step07深接口。
- **具体框架改变：**新增能力作为既有 `analysis.interpretation`／`analysis.knowledge` 内显式内部profile接入；复用 `runtime.modeljob`、Provider和canonical store。新类型、profile及版本由主设计列明，不借本清单冒充已存在。
- **验收条件：**从正式入口追到实际profile、读取器、Provider、校验和发布；没有第九步骤、第二公共Agent、跨Source Agent导入或 `analysis.ontology` 根；文档准确列出当前五项公共方法。
- **残余：**当前 `validate`／`trace` 不是可复用公共方法；本轮设计不授权补齐它们或修改共享candidate合同。

### EO-C02：339个入口处置不等于339份当前入口JSON

- **过去的假设／错误：**把实验中的339个入口别名说成Java已按入口发布的339份自包含文件；忽略当前容量合包。
- **实际依据：**[入口证据设计](../technical-analysis/entry-evidence.md)明确：旧固定技术运行是47个容量packet、339条入口处置；当前已存在严格原版本的v1／v2 reader；本次按准确R4 v2发布重开339份入口证据，而不是从47旧包数量推断。[CodeReadingMaterialPublisher](../../../src/main/java/org/sourceanalysis/app/analysis/material/publish/CodeReadingMaterialPublisher.java)当前发布 `code-reading-materials.jsonl` v1/v2；[CodeReadingMaterialProfile](../../../src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialProfile.java)仍有 `maxEntriesPerPacket`。
- **决定：MODIFY / ADD。**准确区分当前文件、实验入口投影与未来逐入口合同。
- **具体框架改变：**本体profile从明确版本的保存材料定位一个入口及其真实材料；兼容当前保存材料须使用其真实reader和packet内映射。本次逐入口v2 publication已通过独立来源准入；旧JSONL仍按旧合同读取，不把历史容量包改写成新文件。
- **验收条件：**多入口packet能分出正确入口范围；同Controller两个接口不会合成同一任务；缺正文入口保留具名状态；旧47／339事实与目标339份示例不混写。
- **残余：**上游调用准确性及全部潜在XML依赖不因本体reader重开成功而自动通过；不修改其他分支或重跑工具。

### EO-C03：正式两轮不是旧DRAFT／REVIEW，也不是实验A／B

- **过去的假设／错误：**先让模型自由规划调查主题、按类别分批识别，再继承Activity或Step07的审阅／写作链；把V6、V7两次实验调用解释成正式两轮。
- **实际依据：**[V6](../../../../../../../ontology-luna-v6-output-probe-20261016/README.md)的A是模型模拟导航、B是同包识别；[V8](../../../../../../../ontology-luna-v8-definition-probe-20261016/README.md)沿用V7 A，只新调用一次B。它们都不是第一轮单入口、第二轮包对的完整运行。
- **决定：KEEP / DELETE。**保留两轮直接识别；删除自由规划、按十类另开任务、隐藏A阶段、独立第三审阅和后续模型润色。
- **具体框架改变：**新profile固定第一轮每入口一次、第二轮每保留包对一次，两轮均输出全部有支持类别。第二轮只带当前两包真实材料及两份完整首轮结果；任务依赖由程序冻结，不能调用既有DRAFT／REVIEW或DRAFT／WRITE／RULE_REVIEW替代。
- **验收条件：**scripted Provider看到的任务数、类型、上下文与冻结清单一致；第二轮缺合法前置结果时保留阻塞；第一轮无额外导航调用；不存在第三次纠错请求。
- **残余：**历史记录339＋1,011＝1,350仅是试算计划任务数。当前明确R4/184排除/既定门槛重算339＋944＝1,283，历史差异未复现；两者均不是已经执行数、后端请求数或通用常数。

### EO-C04：技术重合只筛共同阅读候选

- **过去的假设／错误：**遍历所有包对；从共表、共同方法或关系传递直接认定业务关联；把当前184项排除集合当成框架行业规则。
- **实际依据：**[Backlog第4—7项](../../supplements/evidence-to-ontology-improvement-backlog.md)记录本批339入口的技术试算和1,011候选对。生产Java未核实到METHOD／STATEMENT／TABLE反向包对索引的现成实现，不能把“复用索引”写成无需接线。
- **决定：KEEP / MODIFY / DELETE / ADD。**保留有界筛选；删除全对调用与关联传递；新增对真实保存索引的确定性接入。
- **具体框架改变：**程序按METHOD、STATEMENT、TABLE集合精确去重，排除项同时从交集与双方分母移除；按任一 `C/A≥5%`、`C/B≥5%`、`C≥10` 后，再要求共同稀有STATEMENT或Service／Mapper方法。空分母不计算；本批稀有阈值20和排除清单随输入profile冻结。已有技术数据可复用，反向索引及任务清单是待新增消费者，不能另跑源码分析器生成业务结论。
- **验收条件：**同输入重算得到同一无序任务集；每对保存共同项、排除后分母和保留理由；排除只影响筛选，正文保留；不入选对不显示“无业务关系”。
- **残余：**筛选召回率及1,011对的语义质量未验收；当前阈值不是跨系统经验保证。

## 材料阅读与上下文

### EO-C05：登记位置不是已提供正文，取消整批追加381项

- **过去的假设／错误：**有方法位置或状态更新调用就当已读算法；为补缺直接把381条旧登记材料全部追加。
- **实际依据：**[材料审查](../../../../../../../ontology-luna-experiment-20261015/context-audit-20261015/summary.json)和[根设计采购说明](../../../../../../../evidence-to-ontology-design.md)区分原E114／E116／E128与补齐版：本例定向恢复21项完整方法／声明／常量，共7,450字节，另取同冻结归档3份XML；不是原包本来已有。[CodeReadingMaterialSet.Packet](../../../src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialSet.java)没有上游 `EntryCodeContext.supportingSources` 的独立字段。
- **决定：DELETE / ADD。**删除381项全追加；新增实际依赖正文的定向恢复和完整清单。
- **具体框架改变：**复用[CodeReadingMaterialReader](../../../src/main/java/org/sourceanalysis/app/analysis/material/publish/CodeReadingMaterialReader.java)、`JavaCodeIndexReader`、声明catalog及[VerifiedSourceTextReader](../../../src/main/java/org/sourceanalysis/app/analysis/inventory/VerifiedSourceTextReader.java)，按准确snapshot、范围及已有对应读取。每项区分已提供全文、仅位置、未确认对应、缺失，不通过当前checkout、网络、JDT或扫描器补齐。
- **验收条件：**实际请求逐项证明关键算法全文在场；恢复材料绑定同源且原文一致；缺失仍是具体未知；上游分析器调用为0。
- **残余：**51包存在Mapper调用但缺包内XML线索，尚未逐包闭合；21项补齐不外推为全仓完整。

### EO-C06：去重复表示，保留完整实现与业务分支

- **过去的假设／错误：**为容量截取几行、用摘要代替算法，或按utils／构造器／缓存／会话／异常目录整类删除；反过来把完整控制树、返回树、长ID目录和全量诊断都塞进模型。
- **实际依据：**[ActivityMaterialProjector](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityMaterialProjector.java)已有完整源码与短ref基础，但当前methods仍同时发signature、parameters、annotations、controls、exits。现有投影能力不能证明新精简合同已接入。Backlog明确筛选排除不等于阅读删除。
- **决定：KEEP / MODIFY / DELETE。**保留完整方法、前端函数／回调及相关业务分支；删除正文已表达的重复语法表示和无效目录；删除按技术目录作业务取舍。
- **具体框架改变：**新内部投影只对完全相同正文去重，保留声明身份和各用途映射。原长路径、哈希、回执、预算和重复诊断留程序侧；模型保留逐调用状态、有效候选、必要原因、SQL状态和具体未知。控制位置导航可短引原文，不重新复制整棵控制／返回树。
- **验收条件：**原文可逐字展开；权限、默认、空值、拒绝和采购／销售／退货等保留分支不丢；不同类同文getter仍有不同身份；容量失败不静默截断。
- **残余：**精确字典压缩只证明可逆，不证明模型理解所有用途；同字节不表示同业务对象。

### EO-C07：SQL必须保留动态原文及完整相关依赖

- **过去的假设／错误：**已选statement清单等于依赖闭合；用静态SQL／AST工作副本代替动态Mapper实现；仅从显式 `this.` 调用定位SQL。
- **实际依据：**650条已登记XML树等价只覆盖已登记树；不能证明缺失Mapper根及include等依赖已找到。既有[ActivityMaterialProjector](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityMaterialProjector.java)读取保存 `Resource.rawSource` 的依赖；[MapperXmlResourceView.parseSavedRawSource](../../../src/main/java/org/sourceanalysis/app/analysis/discovery/MapperXmlResourceView.java)是已有安全读取缝。
- **决定：KEEP / MODIFY / ADD。**复用安全XML能力；补候选根和递归依赖，禁止伪装等价实现。
- **具体框架改变：**从保存调用、声明、JavaBinding与statement身份核对根，处理省略 `this.`、include、resultMap、extends、parameterMap等依赖及多个候选。保留动态条件、关联字段、公式和解析状态；不能闭合时提供完整已保存资源或具名Gap，不重跑PersistenceAnalyzer／JSqlParser／OGNL。
- **验收条件：**跨资源依赖、继承、循环、动态ref与缺资源fixture各有可见处置；外部实体、DTD网络访问关闭；原DOM投影不伪造逐字范围。
- **残余：**SQL解析失败不否定已给原文能支持的局部事实；静态材料也不证明运行时实际SQL和结果。

### EO-C08：已有前端材料字段不等于已进入业务请求

- **过去的假设／错误：**Step05有 `FrontendSelection` 就认为Activity投影及所有后续业务消费者已读取前端逻辑；拿路径目录当页面正文。
- **实际依据：**[CodeReadingMaterialSet](../../../src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialSet.java)保存sourceUnits、requestUses、instanceKey、请求及精确入口链接；当前[ActivityMaterialProjector.materialize](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityMaterialProjector.java)没有输出frontendSelection。V7—V11的关键类型、数量与配置规则来自真实前端原文，不能丢弃。
- **决定：MODIFY / ADD。**新增显式前端读取投影及consumer版本处理，不能声称沿用旧projection即完成。
- **具体框架改变：**新profile保存页面context、完整源码单元、事件／请求／封装实参与形参、后端关联及各用途；按页面操作、已记录来源选择和本入口请求分支生成readingItems，相同正文只存一份。先并集requestUses/candidateRequestUses与pageContext，不能把请求已登记但正文未选的页面漏掉。调用前定向补齐必需页面／回调／共享提交和配置覆盖；补不齐则准备失败、零Provider；技术关联候选保持原状态，不抹去局部直接类型或把fallback URL当运行事实。
- **验收条件：**通过真实保存reader重开后，在最终Provider请求中断言完整前端业务逻辑和用途；两个页面实例、一个页面多个入口、缺源码单元及未确认映射均不串源。
- **残余：**旧技术材料漏选的源码单元不能凭投影制造；未来技术补齐与旧包历史事实分别记录。

## 业务定义与数量口径

### EO-C09：用途位置、候选观察和实体定义不能相互替代

- **过去的假设／错误：**“当前记录／来源记录”直接成为两个业务类型；填 `SPECIFIC` 就通过验收；按同名、字符串、共表、共类自动合并；或者仅检查模型自报候选，让已给具体页面用途整体漏报。
- **实际依据：**[V7](../../../../../../../ontology-luna-v7-role-probe-20261016/findings.md)11／11用途回应，但所有关系仍连接通用当前单据和来源单据；[V8](../../../../../../../ontology-luna-v8-definition-probe-20261016/findings.md)恢复候选→决定→定义后，22观察映射得到11子类型及1父类型，生成三个目标子类型和两条来源关系，整份结果仍未全通过。
- **决定：KEEP / MODIFY / DELETE / ADD。**保留当前／来源用途；增加候选处置和明确可引用定义；删除字符串／共表语义合并与自报标签验收。
- **具体框架改变：**input-v2程序登记readingItems；response-v3对每个输入项恰一readingItemResult，再保存businessCandidates（readingItemRefs／角色）、typeAssessments、objectTypes及具体关系端点；每个候选有建模决定。允许GENERAL支持父类但不能完成MODELED_SPECIFIC；GENERIC_SUPPORTED／UNRESOLVED／EXCLUDED均不计具体成功。同一业务在不同用途／角色可共用定义，一页／一分支不机械生成实体。程序核输入覆盖、角色反链和端点；伪ENTITY、假排除及业务同义由原文F/S判断，不新增业务名称分类器。
- **验收条件：**当前／来源位置中的同一业务类型可有依据复用；不同类型即使共表仍可分别引用；关系两端与建模决定一致；UNKNOWN不强造对象。
- **残余：**映射覆盖通过不证明业务同义；V8目标结构改善不能外推为完整十类或稳定成功。

### EO-C10：未知唯一性不阻止实体候选，也不创造唯一性

- **过去的假设／错误：**必须先有唯一源标识／已证明全局唯一键才允许识别实体；一个查询条件或编号字段就证明唯一；要求每条业务结论有独占来源。
- **实际依据：**[Backlog第15项](../../supplements/evidence-to-ontology-improvement-backlog.md)要求实体与标识分别记录，查询键不证明全局唯一。一个真实片段可以支持多个有范围的事实；来源引用身份的唯一与业务实例唯一不是同一件事。
- **决定：DELETE / MODIFY。**删除实体成立的强制唯一性前置和一结论一独占证据要求；保留来源身份不冲突和引用闭合。
- **具体框架改变：**对象定义与 `identityCandidates` 独立保存，以内部ID／业务编号／组合键的生成、传递、保存、查询和约束说明已知范围；未知唯一性单列。精确来源可被多处引用，不因此增加根证据数量或宣称独立佐证。
- **验收条件：**实体存在但唯一性未证实的fixture能合法保留对象和未知；查询键不会自动获得GLOBAL_UNIQUE；跨用途相同字段不自动合并实例。
- **残余：**静态源码不保证数据库当前约束、实际数据无重复或某次实例真实存在。

### EO-C11：量自身绑定、计算输入与业务角色分别记录

- **过去的假设／错误：**自由文本 `sourceBindings` 能靠精确字符串比对证明口径；右侧出现变量就把它当输出量；本次量、剩余量与累计办理量因同名或相似SQL合并。
- **实际依据：**[V6](../../../../../../../ontology-luna-v6-output-probe-20261016/findings.md)把 `operNumber=preNumber-finishNumber` 的剩余／本次待办量当累计已办理量，套差额／比例模板后业务仍错；V7继续沿用此角色。整单 `SUM(oper_number)` 与来源明细 `SUM(basic_number)` 口径不能互换。
- **决定：MODIFY / ADD。**新增有类型和上下文的量绑定，删除字段名即业务同义的判断。
- **具体框架改变：**新响应区分量的直接变量／字段及用途、独立计算输入量、常量、非数值和未知；记录对象、角色、粒度、过滤、聚合、关联、时间、单位、换算、空值及后处理。量身份包含实际作用域与阶段，不靠裸变量名连接。
- **验收条件：**当前量／累计量／剩余量和基本单位／操作单位不会错配；无直接绑定只记未验证；变量列表、量引用和有序操作数一致。
- **残余：**合法量ID仍可能语义选错；程序只能验证登记绑定及结构，不证明任意业务量同义。

### EO-C12：计算、比较、拒绝规则与派生指标分开

- **过去的假设／错误：**所有表达式都必须有命名金额输出；看见两个量就自动列公式；程序生成候选即可当正确指标；派生约定变成源码既有行为。
- **实际依据：**[V5](../../../../../../../ontology-luna-v5-probe-20261016/findings.md)公式 `allPrice+taxMoney` 的量引用却指 `taxLastMoney`；[V6](../../../../../../../ontology-luna-v6-output-probe-20261016/findings.md)12条模板候选全部隔离；[V9](../../../../../../../ontology-luna-v9-binding-probe-20261016/findings.md)把订金匿名加法、比较及异常规则分开后改善。
- **决定：MODIFY / DELETE / KEEP。**删除强造输出量、任意公式枚举和自动录入；保留有业务依据的差额／比例评估。
- **具体框架改变：**计算保留运算、顺序、精度、转换和常量；比较以谓词表达，异常／拒绝以规则表达；`quantityComparisons` 只针对实际业务比较，分别判断已有实现、派生候选、不适用、证据不足，指标准确引用两量及顺序。源码已有、业务解释、派生分析有独立性质字段。
- **验收条件：**常量阈值不强凑两量；匿名加法不创造金额输出；不适用评估不得另生同义指标；零分母、空值、可超额和条件可比范围保留。
- **残余：**操作数一致不能发现应有但漏出的指标；模板正确不证明角色正确，候选保持待核对。

## 位置、引用和证据支持

### EO-C13：变量起点不是源码位置完成清单

- **过去的假设／错误：**对旧变量binding去重得到若干任务，逐项回答就算整个取值过程完整；把V10剩余遗漏全部归于模型能力。
- **实际依据：**[V9](../../../../../../../ontology-luna-v9-binding-probe-20261016/findings.md)局部公式改善但漏税额和配置覆盖；[V10](../../../../../../../ontology-luna-v10-value-reading-probe-20261016/findings.md)13任务、17量都有回应仍漏后续覆盖；[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)补90个候选位置后主要遗漏进入解释，仍未完整通过。
- **决定：MODIFY / DELETE。**v1曾把局部位置实验推广为全包逐位置回应，导致技术锚点与业务任务混同；该目标已由[原文阅读补充设计](source-first-supplement.md)撤回。完整位置目录留程序，不按变量／位置拆模型调用，也不要求每位置一份回答。
- **具体框架改变：**程序用已有位置／结构选材和定位，LLM读完整源码，围绕实际业务量建立facts、条件、绑定、stage与必要出口；原文选择由程序解析span。技术下标不自动派业务量任务，不新建全语言数据流分析器。
- **验收条件：**原文／用途／条件／SQL依赖保真；默认、赋值／累计／覆盖及观察出口的业务解释仍正确。撤销登记位置恰一门禁，实际读到的范围与已报告事实分别计量，引用／Schema通过不代替语义验收。
- **残余：**90／90回应不证明源码位置全集，也不证明全部业务口径已读懂；未被导航发现的原文仍须可读。

### EO-C14：引用有类型和归属，单向关联由程序派生反向索引

- **过去的假设／错误：**材料用途ID、A导航用途ID、sourceRef、连续引文ID、位置ID和量ID混用；让模型重复维护多层输入／步骤及双向引用。
- **实际依据：**[V6](../../../../../../../ontology-luna-v6-output-probe-20261016/findings.md)提示本身冲突，30处用途引用不合字段合同；[V10](../../../../../../../ontology-luna-v10-value-reading-probe-20261016/findings.md)有5处引用错误；[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)仍把材料S编号放入位置字段，并引用未定义量。
- **决定：MODIFY / DELETE / ADD。**统一有类型、任务限定的允许集；删除模型重复维护反向成员目录；程序生成反向导航。
- **具体框架改变：**新目标规范关联为业务定义／量／stage→facts→evidenceSelections，由程序定位span并派生反向目录；不再维护locationReviews位置→量表。量总结保留判断、缺口和直接事实支持；精确wire见[响应合同](source-first-response-contract.md)。首轮定义ID按结构化字段可逆限定到任务，第二轮左右object允许集分开；材料、用途、事实、阶段和定义不能相互代填。借鉴[ProcessLocalReferenceMap](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/ProcessLocalReferenceMap.java)字段级编码，不能全文替换业务字符串。
- **验收条件：**不同任务均有S1／L1仍不串；A1／A10不按前缀误映射；空allowlist拒绝引用；未知量、错类别、错侧定义和反向目录不一致可定位；raw响应不改。
- **残余：**合法ID不证明语义选择正确；V11实验 `quantities` 等有限合同只能按原记录解释，不能标成正式新Schema已通过。

### EO-C15：词法相邻和无环不证明条件前驱成立

- **过去的假设／错误：**源码排列就是执行先后；所有被提到的上游赋值都是本位置无条件前置；前驱图无环即可证明取值过程正确。
- **实际依据：**[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)把仅税分支内的赋值当累计的前置，把“有订金才扣减”当所有表单回调前置，并遗漏优惠默认0路径。先行方向写清后仍有条件汇合错误。
- **决定：MODIFY / DELETE。**保留有依据的条件偏序；删除裸 `predecessorLocationRefs` 清单、词法推执行、无条件传递闭包和图无环即语义正确。
- **具体框架改变：**v3根级 `orderingClaims` 使用 `fromFactRef/toFactRef/relation/guardConditionRef/basisFactRefs/iterationBoundary`，上下文由事实材料、use和stage核对。`SEQUENCE` 表示有依据的同一执行上下文局部顺序；仅在适用条件成立时才有from先于to，条件通过 `guardConditionRef` 保留，无附加条件的直线顺序才可为null。`BRANCH_ALTERNATIVE`只表示互斥分支，不产生先后边；`ASYNC_SCHEDULES`只表示安排回调，不证明跨回调全序；`LOOP_CARRIED`保留跨迭代含义，不进入同次DAG；`UNKNOWN`不证明顺序。旧 `SEQUENCE_WITHIN_GUARD` 只供v1历史reader，不进入新Schema。词法候选仅供阅读，每条判断须回原文核对，准确字段以[响应合同](source-first-response-contract.md)为准。
- **验收条件：**不走税分支、无订金、累计为0和回调未执行路径均不会被条件序列排除；程序分别校验关系语义和适用范围，只对同context的序列边检查自环／无环，不把互斥／跨迭代边当普通前置。条件正确另做语义样例核对。
- **残余：**本设计不建立通用控制流、路径可达性或程序依赖证明器；多线程／异步实际执行顺序仍可未知。

### EO-C16：局部计算量、表单字段和配置后的阶段值分开

- **过去的假设／错误：**同一变量名跨方法、页面、回调连接成一个最终量；一次局部赋值就是可观察的最终金额。
- **实际依据：**[V9—V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)围绕S134逐步揭示默认优惠后金额→有订金扣减→表单写入→配置成功且开启时表单金额置0、原表单值转欠款；V11仍存在局部量与表单阶段合写。
- **决定：MODIFY / ADD。**新增阶段和执行context区分，禁止按同名跨范围合并。
- **具体框架改变：**新量记录保存局部变量／对象字段、所属完整实现、用途、写入／使用阶段；按实际赋值和参数／返回／字段传递建立有证据联系。S129累计后筛正数量行与S134回填是不同证据实现，不能拼成一次真实执行。
- **验收条件：**配置前后表单金额、本地变量、欠款值可分别说明；回调结果未知不会被写成已执行；初值、覆盖、出口不丢失，局部公式可成立而完整量仍PARTIAL。
- **残余：**静态来源不提供具体输入、数据库现值和回调成功事实；不推断实际数值或运行结果。

### EO-C17：静态缺口与运行值未知分别处置

- **过去的假设／错误：**不知道开关／金额实际值就停止解释已经给出的分支；反过来材料有分支就宣布其运行成功；把parser unsupported当不可读原文。
- **实际依据：**V9提示已有默认和后续覆盖要求，但V10／V11才逐步补出对应记录；[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/README.md)明确分离静态规则与运行未知。已有候选绑定和技术解析状态并非确定执行结果。
- **决定：MODIFY / KEEP。**保留未知，细分未知原因；继续阅读实际已给原文。
- **具体框架改变：**`staticGaps`记录缺实现、绑定未明、语义未明；`runtimeUnknowns`记录具体输入、配置、数据库值及本次执行值。COMPLETE_WITHIN_PROVIDED_SCOPE只表达所给范围的静态判断，不外推全系统、成功执行或数据事实。
- **验收条件：**原文可读的默认／条件规则不因运行值未知而漏写；缺实现不被“运行未知”掩盖；未确认目标、解析失败和正常外部调用保持不同状态。
- **残余：**模型自报静态完整需要语义核对；程序不会从枚举值推导完整业务接受。

### EO-C18：引用存在、连续引文和业务支持性分别验收

- **过去的假设／错误：**Schema／引用通过等于事实正确；真实片段一定支持旁边的业务断言；摘几段拼成连续引文；合法ID就是语义选对。
- **实际依据：**V5单包结构通过仍有错量；V7／V8保留退货片段支持采购入库断言的污染。[V9](../../../../../../../ontology-luna-v9-binding-probe-20261016/findings.md)10条引文逐字匹配且修正两条旧错引；[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)旧断言回退，9段引文仅8段逐字匹配，真实S128片段仍被用错业务范围。
- **决定：MODIFY / ADD。**分别检查JSON形状、引用类别／归属、逐字连续片段、断言支持性和业务覆盖。
- **具体框架改变：**复用canonical JSON及现有networknt JSON Schema依赖，生成和发送任务局部Schema；程序校验同一合同、连续原文归属和引用闭合，语义样例核对结论／旧引文各自是否成立。单一片段可支持多条事实，不能以引用次数充当独立证据数。
- **验收条件：**合法ID但错业务片段、真实但不支持断言、拼接引文、错来源材料、Schema合法却漏实体／指标均有不同判定；机械修复副本标分析用途，原回答失败保持。
- **残余：**逐字引文校验不能证明逻辑蕴含、充分性或任意中文业务正确；必须保留人工原文核对层。

## 执行、保存与验收

### EO-C19：材料MB、实际请求、输出预留和后端请求数分开

- **过去的假设／错误：**0.405752 MB材料就是完整请求；正文已经包含首轮结果又相加；文件MB直接换算模型窗口；实验任务数就是后端调用数；一次输出失败证明方案无效。
- **实际依据：**[V5](../../../../../../../ontology-luna-v5-probe-20261016/findings.md)联合输入0.964949 MB后 `max_output_tokens` 失败，没有完整回答／usage；CLI日志有10次采样重连和传输回退，后端请求总数未知。[V11](../../../../../../../ontology-luna-v11-location-probe-20261016/findings.md)请求＋紧凑Schema为0.509282 MB，实际回答0.083895 MB，合计0.593177 MB，是一次局部实测。
- **决定：MODIFY / ADD。**统一计量口径，保存真实请求组成及可观察的传输事实。
- **具体框架改变：**沿用[StructuredModelRequest](../../../src/main/java/org/sourceanalysis/app/adapter/provider/StructuredModelRequest.java)和[ModelJobCapacityProfile](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/ModelJobCapacityProfile.java)，计材料、指令、Schema、首轮结果／目录、实际响应及输出／协议／推理预留；MB固定为1,000,000个UTF-8字节。现有容量实现是 `UTF8_BYTE_ESTIMATE`，不能声称精确tokenizer或隐藏上下文已计入。
- **验收条件：**逐任务保存实际序列化字节而非估算材料大小；第二轮两份结果只计一次；未发出与服务拒绝可区分；本地启动失败、实验任务、可观察重试和未知后端计数分别展示。
- **残余：**51包恢复及1,011对最终输入尚未全测，未来输出预留不能由过去实际回答替代；单例时间不承诺整批耗时。

### EO-C20：复用执行基础设施，新增本体合同而非借用已审结果格式

- **过去的假设／错误：**因为已有pool／private store，所以本体执行器、Schema和复用已经完成；或者重建队列、存储、Provider与恢复体系。
- **实际依据：**[BoundedModelJobExecutor](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/BoundedModelJobExecutor.java)已有双层并发，但job抛异常会停止新派发；[ModelJobExecutionConfiguration](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/ModelJobExecutionConfiguration.java)当前路由仅activity／processGroup／repositorySummary／report；[PrivateModelJobResultStore](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java)现有completed readers有Activity／process／decision专属schema。当前 `AnalysisStepExecutionRequest` 的intent／upstream约束也不接受本体分支。生产代码没有十类本体响应键及统一本体执行器。
- **决定：KEEP / ADD / DELETE。**保留Provider、pool、canonical store和private保存原语；新增显式本体profile、合同及验证；删除平行运行／恢复系统。
- **具体框架改变：**新本体intent在排队时冻结operation、profile、准确upstream／checkpoint与manifest；由目标 `analysis-run-request-v7`／`analysis-run-output-v11`、`repository-run-config-v5`／`model-job-execution-config-v6`贯通，不改历史身份。execute前核对queued记录，不允许临时改profile或范围。本体job将局部容量／模型／合同失败保存并正常返回 `OntologyJobOutcome`，仅共享fatal向pool抛出，保留旧pool语义。新任务指纹包含实际材料／恢复／用途／位置映射、Prompt、发送Schema、输出profile、任务序列及service／account／model／effort；第二轮另含两份实际首轮结果。源材料仍属于sourceRun，结果属于新modelBatch；不能伪装成既有reviewed pair。
- **验收条件：**排队后改变intent／profile／upstream／manifest在Provider前拒绝；一个局部失败不阻止独立job，共享fatal停止新派发；同内容同绑定的完整合法结果才能显式复用，任何实际依赖变化使相应任务不复用。model batch执行不触发Capture、JDT、Builder、Activity或旧Step07模型链。
- **残余：**本体profile路由、任务保存／重开和双重归属仍需实施；现有完成job复用不等于任何旧JSON均可采用。

### EO-C21：保留失败原件，禁止借旧重试增加隐藏内容调用

- **过去的假设／错误：**从Activity借auto-retry；失败后自动第三次审阅或补答；修复JSON副本后称模型已通过；清journal重跑；订阅失败自动切API／模型／账户。
- **实际依据：**V5联合任务没有完整结果而停止，V7本地初始化权限失败单列；V8—V11未修补raw回答。既有[RunJournalStructuredProvider](../../../src/main/java/org/sourceanalysis/app/adapter/cli/RunJournalStructuredProvider.java)禁止uncertain STARTED replay；Activity有界retry属于其专有合同，不能继承到两轮本体任务。[CodexSubscriptionStructuredProvider](../../../src/main/java/org/sourceanalysis/app/adapter/provider/CodexSubscriptionStructuredProvider.java)当前成功JSON在返回前已canonicalize，外层 `StructuredModelResponse`不能恢复原始空白／顺序；超输出预算错误也未附原答，不能声称现有外层store已保存全部字节原件。
- **决定：KEEP / DELETE / ADD。**保留失败、已完成前置及诊断；删除本profile的自动内容重试／第三轮／独立复核／fallback；新增明确失败可见性。
- **具体框架改变：**请求开始前保存固定输入与身份；在Provider实际回答文本可见后、解析／canonicalize之前补受限私有raw receipt，记录request身份与捕获状态，canonical业务JSON另存。超过保留上限标 `CAPTURE_TRUNCATED`及已知长度／限制，无法取得时明确unavailable，不把截断内容作为有效结果，不补造历史raw。返回后先验证再进入可复用结果；无法解析、必填缺失、引用断裂、容量或执行失败均不进入正式候选／图形。后续具名新batch／修订须有明确授权，旧STARTED、FAILED、响应和请求不可变；Provider传输行为按观测记录。
- **验收条件：**脚本Provider对错误响应只接到本次计划调用；零第三次请求、零改绑；成功JSON、非法JSON、超预算及Provider失败分别证明原答捕获的时机、范围和状态。失败后能查看实际可得原件及诊断，未取得／截断不冒充完整；合法前置不被覆盖。
- **残余：**原Provider对传输重试的可观测性有限，实际可见回答文本也不是不可见服务端wire字节；本设计不把不可观察事件记为0，不能从旧canonical结果恢复未保存的历史raw。

### EO-C22：保守汇总和同结构展示，不再开模型修辞环节

- **过去的假设／错误：**同名节点直接并为一个对象；两条有条件关系传递成无条件长链；图和说明分别生成判断；为了易读再调用模型润色。
- **实际依据：**V8同一采购订单定义连接两条关系是类型级联系，不能证明实例级或实际执行链。现有[CanonicalBusinessProcessPublisher](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/CanonicalBusinessProcessPublisher.java)和[BusinessProcessCheckpointReader](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/BusinessProcessCheckpointReader.java)提供确定性保存／重渲染模式，但产物是process，不是本体。
- **决定：KEEP / MODIFY / DELETE / ADD。**保留canonical发布和重开机制；新增本体产物及确定性视图；删除语义猜合并和展示模型调用。
- **具体框架改变：**程序给稳定编号，只精确去重并连接明确同一定义；保留修正建议、条件、范围、unknown和conflict。对象关系图、动作规则图、维度／基础量／指标图、业务说明及来源展开从同一验证结构派生。通过既有 `artifact(ArtifactQuery)`的新增本体artifact键读取／派生图文，保持path-free、maxBytes和限定kind；内部本体Renderer不借用公共 `render(String)`，后者及 `RenderedDocumentReference`继续保持Step08历史报告合同。新候选不自动成为正式库或覆盖历史publication。
- **验收条件：**本体artifact键重开／派生字节稳定、Provider为0；公共render仍只接受历史Step08报告；图与说明条件一致，不同语义同名保留；修正首轮作为独立建议及血缘保存，原件不改；无效响应不能入图，合法候选若展示须明确未验收。
- **残余：**本体结果、图形renderer和正式保存接线尚不存在；确定性渲染不能补语义缺口，publication也不等于人工认可。

### EO-C23：删除未被消费者使用的复杂多步图，保留最小阅读导航

- **过去的假设／错误：**为读懂数量新建通用变量／控制／数据流／多层输入步骤／双向索引图；要求模型读取全部语法树与控制证据后才可提取业务；恢复已退役Fact／Proof／Flow／Capsule生产链。
- **实际依据：**V10多层取值记录仍漏覆盖并有引用错误；V11简化为源码位置→量、程序反向目录后补出主要遗漏，但仍未证明通用数据流。现有Scoped AGENTS明确旧技术生产链已退役，Step05是当前阅读材料owner。
- **决定：DELETE / KEEP。**删除新profile不消费的复杂图层和重复维护字段；保留完整源码、实际用途、调用解析状态、必要位置和有条件顺序。
- **具体框架改变：**最小新增职责为保存材料的投影、候选导航、typed响应、有限确定性校验与派生索引；复用现成解析／安全XML能力，不开发通用解释器、语义编译器、业务词典或又一证据体系。删除的是新目标中的冗余设计，不删除历史图产物或已需reader。
- **验收条件：**每个新增字段都能指出实际消费者；模型无全量控制／返回树重复；程序不把词法导航称控制／数据流证明；阅读与发布零上游分析调用。
- **残余：**有限支持会留下明确静态Gap；不能用框架复杂度、图完整或字段多替代业务识别效果。

### EO-C24：结构、保真、语义、范围和稳定性分开关闭

- **过去的假设／错误：**一次样例命中即关闭25项；coverage／Schema通过即业务完成；V3、V4不同门禁直接比较；把沿用实体基线的V9—V11称实体回归；把目标HTML答案塞给模型取得通过。
- **实际依据：**V3、V4各7调用均未完整通过；V5联合未完成；V7用途11／11仍泛化；V8实体改善但有公式／错引；V9局部4／5结构完整仍漏完整过程；V10覆盖齐全仍遗漏；V11位置90／90、主要遗漏补出而引用／前驱／阶段量仍失败。
- **决定：MODIFY / KEEP。**按[验收矩阵](acceptance.md)分别关闭直接合同和实际效果，保留历史失败、未测及样本限制。
- **具体框架改变：**实施先用冻结fixture／scripted Provider证明reader、投影、task数量、Schema／ref、失败、复用、存储重开和确定性图文；真实效果另按明确授权和冻结任务验收，不在本轮设计中调用模型。语义判定区分未入模、材料不全、漏识别、误读、派生遗漏和结构错误；验收答案仅在检查侧。
- **验收条件：**每个EO-C决定对应可执行的直接检查／原文样例及当前状态；报告当前与目标、模型实际新增次数、沿用输入、未覆盖范围；旧实验与冻结原件哈希不变，不能因设计文档完成勾选正式接入。
- **残余：**全339入口／1,011包对、跨领域、全十类和稳定性均未完成；历史部分改善不能证明某一句提示的单因素因果效果。下一步是按实施计划落实合同，新的真实运行仍需其独立明确范围。
