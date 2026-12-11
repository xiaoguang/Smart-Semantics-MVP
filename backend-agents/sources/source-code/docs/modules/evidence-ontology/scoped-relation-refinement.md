# 按关系分别约束的第二层整理：薄详细设计

## 当前纠正流程审查结论

现有整记录核对及递归资格前置未达到通用薄纠正目标，原实施保持暂停。其实际代码、历史原答和旧合同继续保留，不能把下文已实施规则当成应继续扩大接线的依据。后继目标、必要检查、可撤前置及真实财务推演统一见[第二层定向纠正薄设计](targeted-correction-design.md)。该设计尚未生产实现；新方法先取得真实业务证明，再冻结最小接线，不自动放行旧未审内容或修改旧合同。

## 两轮职责整改：用途交接与整记录核对的实施约束

本节对应`reading-responsibilities-evidence-validation-implementation.md`的E4，不改变已保存旧计划和旧输入。状态是设计／实施中，不是业务验收完成。

**用途交接的最小规则。** 新计划显式选择`nativeReadingRepresentation=use-and-source-context`。旧`referenced-source-context`及未选择的合同保持原字节。Runtime在同一次已认证首轮选择中，核私有原答与公开结果一致后，从实际prepared request读取原`uses`数组；只交接页面用途、请求、实参、来源选择及其状态，不恢复全批manifest或递归附加完整请求。原数组有序保留，不从名称或Java路由猜页面。既有source Reader仍认证实际正文；用途上下文不授权新增源码或修改字段。

已认证旧当前视图续接时，不能改旧handoff或原READ的摘要。由同一次Reader创建的handoff内部持有原journal定位，按已有prepared回执的私有原件及prepared摘要只读恢复所选用途，认证后装入新的目标goals；采用和fresh重建共用这条投影。该定位是瞬态程序状态，不进入模型或新历史格式，不再次恢复父链。

交接载体只保所选任务的`businessUses`。它进入任务上下文、新请求指纹和handoff摘要，程序侧保原prepared摘要。新表示缺失实际请求／uses时，记准确不可读原因，不用空数组伪装“没有用途”；旧表示仍按旧规则。Material在新表示下接受准确上下文字段，旧表示拒绝新增字段。READ与CHECK共用同一上下文；当前纠正派生也必须保留目标任务的用途，不能仅在第一次READ显示。

**完整记录核对的最小规则。** 本次PATCH是否在权限内，与修后整条记录是否仍有问题分开。后像由程序从真实前像和真实PATCH产生，模型不编写后像。新CHECK必须核这份完整后像、已有问题和实际依赖；旧CHECK按旧合同读，不因新增字段冒充原回答。独立核对未解决的问题不能因单个PATCH获ACCEPT而清除；来源存在、结构合法和业务已审分别保存。采用和新进程重开必须执行相同条件，不能只在运行Loop检查。

**已核定的局部实现边界。** 新用途表示下，关系／量字段纠正CHECK增加程序派生的`currentRecord`及独立`recordReview`（精确后像摘要、整条结论、已知问题的固定逐项状态、剩余问题、依据）。运行Loop和采用器共用问题检查；正式采用收据保存整记录核对，重新打开按原请求重算。核对发现本次字段菜单无法改的问题时，保留UNRESOLVED或NEEDS_SOURCE，不继续花次数；原子PATCH接受不能代替整条通过。已有引用问题仍需实际连续原文认证，不能只凭新核对ACCEPT清除。类型拆分继续用原独立类型／成员合同，本小单元不宣称已新增类型整体后像核对。

**缺失计算输入的有限权限。** 已实证的库存例把存在于原SQL的单价写成一个本答不存在的MEASURE；只换另一个MEASURE不能修复这种类别错误。新用途合同可为已确诊的单个缺失操作数签发`ontology-native-record-repair-with-source-operands`：只编辑指定`/formula/operands/n`槽，操作符、顺序、其他输入和单位不动。模型可以选择真实既有基础量，或输出准确源码表达式及单位／连续行位置；程序沿现有引用核验恢复原文，确认表达式确在原文，将它保存成首轮既有LITERAL原始表达式形状（不把它断言成数值常量）。原始PATCH及来源定位保留，独立整记录CHECK判断角色、粒度和单位。词串存在仅是来源门，不是计算业务正确性。旧只改MEASURE ref的合同保持严格读取；新sourceOperand policy必须绑定新整记录核对表示，不能放入旧菜单绕过整记录CHECK。提示中的通用禁改公式规则必须准确排除本次已授权操作数，不能与实际权限冲突。不开放任意公式、创建基础量或修改算法。该有限能力必须先过中性反例，再有真实Luna修复才算业务通过。

**机械问题的关闭不是改状态。** 既有错引仍须连续替代引文实际匹配。缺失记录引用只能在对应字段或其许可父槽真正改变、当前后像摘要与真实采用／整记录CHECK一致、该问题分项被明确RESOLVED时关闭；随后仍执行整图类型化依赖闭合。错误后像摘要、未解决状态、无整记录核对或其他字段修改均不能清除该问题。只对已支持的引用错误实施该规则，不把其他数量、状态或语义诊断一起抹掉。采用收据由实际raw及CHECK重建，不接受外部自报已验证标签。

**真实定位失败后的最小呈现试验。** 第一条真实SOURCE_EXPRESSION提案选第16行，但捕获正文第16行是仓库名称；它填写的表达式实际出现在第15、58行。同一提案的负数依据还选到了组装入库的正数分支。不能手工换行、任挑一个匹配或放松连续范围。输出要求精确行号而模型输入没有显式行号，是程序让模型承担机械定位。新增仅显式计划使用的`use-and-numbered-source-context`：程序在模型侧给每条实际物理行加`L序号\t`，不重复正文、不新增单位菜单；核心输入和来源哈希保持原文。恢复时逐行认证并去掉程序标签，权限仍由原文、范围、真实提案及独立CHECK决定。原不编号表示严格保留。该表示尚须实际Luna有限验证，不先推广全部任务，不改第一层材料或HTML。

跨run继续时，先前整记录CHECK提出的未解决范围不能丢失；如果新许可仍不能处理相同当前值中的这些位置，维持缺审／待扩范围，不重发相同纠正。该阻断不把模型诊断自动当真业务错误，后续可经真正的独立复核订正。

**先单目标的范围保护。** 当前视图续接保留完整父结果，新显式用途表示允许将已有selectedRecordRefs收窄为非空子集，不允许增加父范围外对象。新目标种子由计划冻结后传入同一个纠正控制器，不能继续继承四业务全部种子而提前派发其他业务。真实依赖仍由原类型化图求闭包；非目标和不相关边保持。旧表示沿原严格相等限制，新范围不修改父计划、旧原答或额度。prepared、执行、采用与fresh共用这条收窄规则，不能只在CLI隐藏任务。

**当前值重核先于纠正（已定位的连续链断点）。** `currentCorrections`把继承组全部标成`CURRENT_NATIVE_REVIEW_ALREADY_RECORDED`；`prepareUnreviewedCurrentGoals`也跳过已有范围。因此新用途和整记录CHECK虽已接通，纠正权限仍可来自旧前像的局部问题。实际库存只授权口径、单价操作数和一个引文；客户依赖的后置CHECK又发现权限之外的位置。这解释“为什么修不完”，不能外推为所有初始错答的原因。

有限补接使用显式`reviewCurrentRecords:true`，必须有准确`currentNativeReviewRun`、非空且属于父选择的目标、新用途表示，不与补未读范围或历史回答回放混用。沿用现有READ/CHECK调度：从已认证父值正向恢复完整当前记录，只对选定记录生成MEMBER_REVIEW问题；其他定义和源码仍为只读上下文。程序不填写业务后像。可先以`READ_CHECK_ONLY`核清当前问题，不消耗CORRECT轮次；新READ/CHECK仍扣原共享预算，不能借此修改记录或重置三次历史。后继纠正使用新核对得到的准确问题范围，不把旧问题清单机械当作当前权限。

重核不是覆盖历史标签。每个目标的内部冻结见证绑定“准确旧审阅收据SHA＋完整当前定义SHA”；正式采用从真实父值重新计算，不接受外部自报已验证。只有准确匹配、真实READ/CHECK已保存并核来源时，才能把旧member及其旧diagnostic移入历史，并以本轮member作为当前审阅；坏前像、错收据和非目标重核拒绝。非目标成员、既有PATCH、原答和出处不变。无答或坏答时旧当前审阅保持。原投影重复member拒绝规则继续用于没有这项内部授权的路径。

**当前引用机械核对使用完整认证目录。** 当前记录重核时，程序只扫描所选当前定义中的准确typed引用，与已认证首轮目录及已采用的新类型地址比较。引用目标所属任务完整可读而确实没有该记录时，登记当前缺失引用；任务未能认证时保留未证，不把“模型菜单里没有”当作不存在。相同引用在不同有序位置分别定位，原值不改。新诊断附当前值SHA和完整目录来源，随新目标冻结，仅传必要问题，不恢复旧manifest或扩充源码。旧原答报告不改，旧分支不重算。这是机械闭合，不作名称匹配或业务语义判同。

本轮接线引入的问题须单列：既有枚举压缩器原用于没有预置定义的Schema；本轮用途呈现把它用于含verdict定义的CHECK，暴露了覆盖问题。早期测试只查字段送达，没有用完整回答走该CHECK的Schema校验。不得把这项新缺陷说成最初业务错答的共同原因。以后每个新调用形状都必须验证完整Schema和消费者，不能仅看字段或字节下降。

**模型Schema闭合是出站前置门。** 实际r4的READ已得到有效新答；CHECK请求只有e1/e2定义，却引用不存在的`#/$defs/verdict`。根因为共享枚举压缩器覆盖了既有`$defs`，不是业务缺证。服务另报max_output_tokens／tokens used 0，尚不据此证明报错唯一由缺定义造成。新语义表示`use-and-source-lines-with-closed-schema`保留既有定义、避免枚举名冲突，并在出站前检查全部本地引用闭合；旧表示和旧请求字节严格保留。此修复不改变业务证据、回答字段或授权。

已经取得的本批合法READ不因CHECK的程序合同错误重发。可显式使用既有savedReadingsFromRun，仅在父值、问题、来源和实际READ上下文逐值一致、原启动及原答认证通过时复用；只新增真正的独立CHECK。新重核仍默认清继承回放标记，只有这项明确选择才重新绑定准确READ，不把旧历史答案冒充本批新答。旧额度、失败和raw全部保留。

**配对认证消费规范输入。** r5新CHECK已合法返回ACCEPT，随后requireSavedNativePair错误地用带展示行号的原始出站正文核先前保存的规范上下文SHA。两者不是同一种表示。分项投影必须先调用现有PreparedRead恢复／认证，再统一用prepared.input核上下文、来源及构造引用；原request、raw和response摘要仍核原始字节。不能删除sourceUnits比较或绕过摘要，也不为该程序错误重发已经取得的READ/CHECK。使用现有失败运行的有界initial continuation零调用恢复，保持原预算、原答和本次失败。

### 当前纠正的下一道最小根因门：可选引用闭合与有边界的整记录核对

实际r6没有业务采用。Luna将缺失的第二个操作数选为已存在的金额基础量，产生数量×金额；该金额量自己的expression仍引用不存在的measures/2。独立CHECK的atomicReviews却按“已有且类型正确”接受，再以缺汇总、币种和舍入拒绝整记录；当前grain已明确流水明细，unit已明确UNKNOWN，limitations/gaps也保留未知。因此不能说四个knownIssue被标RESOLVED就是正确修复，不能按CHECK标签放行。

证据：实际输入／原答及原文根因表位于formal-current-complete-correction-r6/actual-operand-and-review-root-evidence.json。真实消费者探针actual-reference-comparison-probe.json证明：只解析已有typed引用，约3003B即可并列目标公式和数量／金额定义；现Material严格拒绝外加该字段。既有引用检查器也准确查到所选金额量内部仍缺measures/2。不是证据缺失；尚未证明新的核对表示必定改善Luna。

**实施在既有职责中，不加阅读层。** 新私有策略`reference-closed-claim-checks`复用同一当前准备、Material、Loop和采用器。旧evidence-and-references及旧回答按原规则读取，不将新字段塞进旧冻结。最少接点为Runtime的显式策略、ReviewedComposition的菜单构造、Material的程序后像／出站／Schema／校验；没有新的执行器、SQL解释器或发布文件集合。

**可选引用先核结构。** 对实际操作数菜单成员，复用已认证完整命名空间及当前值检查内部引用。已证明引用不存在的成员不作为可选计算输入，仍作为带准确问题的只读材料保留。不能按金额／数量名称排除，不将不在小菜单等同于全局不存在，不把自环、未证明完整算法自动当成不存在。只处理当前菜单，不遍历未选背景任务。

**程序把真实引用接好，模型判断含义。** 对当前后像中的公式和准确端点，从实际records.nativeRef／原锚索引解析被引用定义；只并列已有含义、数量类别、原表达式、粒度和单位，不预填“应该选单价”等答案。未找到或歧义如实显示，来源正文不复制。程序生成referenceComparisons并绑定实际后像；保存恢复必须重新生成逐值核对，不能接受调用者自己提供的比较结果。

**核对要判断组成后的含义。** 新CHECK在现有atomicReviews和recordReview之外，对当前公式／端点生成有限semanticChecks固定键，逐项给出ACCEPT／REJECT／NEEDS_SOURCE及源码依据。检查完整计算及角色，不能以同为MEASURE／类型存在代替业务语义等价。程序不自动宣称SQL公式已证明，也不重排路径或操作数。

**明确未知与错误分开。** 当前记录中明确state=UNKNOWN且值为空的槽由程序登记，new CHECK用retainedLimits分项说明保留边界还是阻断实际主张。unit未知、缺完整生命周期不自动构成假业务事实；记录若声称超出证据的汇总、换算或动作，仍须拒绝。剩余真实矛盾继续在remainingIssues中阻断。不得按问题词汇把旧REJECT自动改ACCEPT；必须取得新的真实核对回答，旧失败保持。

### 当前根因复核后的低耦合设计：先改变被核对对象的读法

**状态：G1有限呈现与程序检查已实现、定向测试通过；真实当前Context认证进行中，Luna语义门尚未通过。** 两份独立GPT-6.1 Sol/ultra诊断及一次针对正例可用性的复查，结论由主执行者反查真实源码/原件后再采用。程序已经交付完整真实后像，直接定义比较也存在；问题不能再写成“没交后像/没交SQL/没交比较”。本次真实CHECK复述正确源码，但没有识别实际选中操作数的错误角色。

#### 范围与责任

本设计首先只针对第二层现有Material的模型呈现和共同接受检查。第一层技术采集、页面索引、调用链、MyBatis/SQL分析、材料Store及原首轮回答全部保持。现有formula已经允许BINDING、LITERAL.expression和UNKNOWN，合法源码输入可以表达，故目前没有上游合同无法表达或必要原文缺失的证据。不因本次失败重新组织证据或重做已验证环节。

模型负责把实际业务主张与原文比较；程序负责给出准确、有限、可回取的“实际使用内容”。它不负责补一个正确业务答案，也不自行证明SQL代数、实体同一或业务角色。第一层既有确定性整改继续归原计划，不因这份第二层设计扩大。

#### 选择的方案与排除的方案

选择：在现有currentRecord派生呈现处，将散落的直接引用比较替换成按实际位置展开的有限用法视图；复用现有semanticChecks/recordReview/remainingIssues，不再加一组“已检查”布尔值。程序真实操作数为主，被提案作者写的explanation/sourceExpression单独标明“待比较说明”，不能当成组成后的事实。模型仍读取原文，检查两者是否一致。

暂不选择：给首轮增加新表达式节点/源绑定合同。只有实际证明现有表达不能表达合法修正、必要别名来源未交付或保存交接丢绑定，才回到上游设计。当前真实SQL存在、源码表达式分支可用，是不改上游的直接依据。

也不选择新增导航调用、第二套纠正器、一般数学校验器、更多全记录核对字段、A2答案转当前PATCH的适配器或全批历史恢复。

#### 输入、派生和输出

输入沿用当前准确前像、真实PATCH、既有定义/typed ref、当前命名空间回执和必要原文。程序先沿原policy合成后像，再从后像的formula/expression或关系端点生成实际用法：

- 每次出现保留准确fieldPath、operator和有序operands；同一输入出现两次就保留两次，不按定义去重掉用途。
- 引用以完整task/category/path解析唯一已有定义，绑定recordRef与值SHA。节点身份可以共享，出现位置不能共享为一个角色。
- 对已有明确结构表达式，只展开本次实际使用的依赖；OTHER/UNKNOWN、回指、自环、未选上下文和不可认证引用分别保留明确标记。不能把OTHER中的自引用当可展开代数，也不能推断为没有业务含义。
- 程序只走既有JSON结构，不解析SQL或新发现依赖。上限属于新呈现规则：超出有限深度/出现数时显示未展开边界并保持候选，不截断后宣称完整。具体上限由隔离探针的实际规模冻结，不写业务ID。
- 引用回执只证明位置/定义与命名空间状态，不命名为“语义已证”。已证失效阻断接受；缺回执为不可认证，不把小上下文缺项说成源码没有。保留原后像的全部直接引用检查，再追加有界依赖检查；不能因模型侧替换为用法树而跳过OTHER/UNKNOWN或非MEASURE引用。未使用的错误兄弟不阻断目标。

模型出站在同一来源和Schema下替换原比较表示，不追加全套历史、重复原文或一份新的答案。完整认证输入仍保程序侧。新表示需要显式语义选择和新指纹；当前消费者会拒绝未登记的currentRecord扩展，旧冻结和旧请求保持。发布/Reader通过既有重建检查复算，不相信外部传入的用法树。

#### 最少接点与保持不改

| 现有位置 | 本设计必要职责 | 修改条件 |
| --- | --- | --- |
| OntologyRefinementMaterial | 生成/回取实际用法视图；复用共同review issues；保留旧分派 | 核心，先探针后实现 |
| OntologyConfiguredRuntime | 冻结新语义呈现选择，传已有Context | 仅已有选择菜单不接收新值时薄改 |
| OntologyReviewedComposition | 按新选择准备当前范围及已有回执，复用采用/重开 | 仅探针证明旧选择分派或必要回执交接不足时薄改 |
| 原Loop/Policy/Provider/Publisher/Reader/HTML | 原调用、权限、原答保存、采用和显示 | 本设计不预改；消费者真实反例另列 |
| 采集器、证据清单、首轮Schema/提示、源码Reader | 原材料及原回答 | 本设计保持 |

不承诺只改方法名或某一字段就达标，也不因一个选择分派修改扩成整个版本体系。旧原件及新后像身份仍分开。新协议不得原地修改已经冻结的reference-closed-claim-checks结果来接受漂移。

#### 完整推演顺序与继续门

先零模型隔离推演：真实坏PATCH→原policy/Material合成→派生用法；只改说明，用法树必须不变；只将允许的第二输入换成已有quantity，必须变成quantity×quantity且原定义/回执不变。此负例故意构造，只用于检验核对，不采用。旧消费者应拒绝未登记的新表示，从而定位需修改的具体接点，不能把拒绝当已有生产贯通。

同时用中性小夹具走现有合法SOURCE_EXPRESSION→policy恢复LITERAL.expression→真实首轮operand Schema→Material核对与共同接受入口。它只证明程序正向路径可达，不是客户修复，也不预写/采用客户答案。检查原三轮历史原件，不消耗或重命名目标。

原三份真实库存CORRECT均不是可直接复用的完整正例：第一/三轮选了金额；第二轮虽选择单价，但行号不匹配、含现在无权修改字段，且没有补齐本次全部错引。不能手修这些缺点后称“原答复用”。旧A2首轮的正确公式只可在自己的原答命名空间作补充研究，不能转换为当前目标的正确PATCH。

零模型通过后，最小真实门分别做：已有引用全部合法但业务角色错误的负例CHECK；同一修正消费者的中性合法正例CHECK。两者都用Luna/low/fast，保留真实请求/原答，不提示预期结论。预核先以模拟全ACCEPT调用实际共同Validator排除机械断点；真实返回须终态完成、task准确匹配，再由绑定请求/原答/原文摘要的独立源码核验确认语义理由。模拟仅作程序预核，不能证明语义通过。负例不能靠错引/权限/回执漂移被挡来冒称语义成功；正例不能靠全拒绝通过。该门只证明有限CHECK机制可行，不证明真实CORRECT已改善。

只有最小机制门通过，才使用已获准、保留原3轮的真实追加1轮CORRECT及独立CHECK，继而采用/正式发布/新JVM重开；最终真实正例不可由中性夹具或旧答替代。原首对失败保留；后继grounded四次真实CHECK已通过，只有完成受保护接线后才使用追加额度。

#### 负担与验收边界

不新增业务模型阶段；沿原READ/CORRECT/CHECK调度。根因最小门增加的实际CHECK单列预算，失败照计，最终业务仍扣原共享段。当前根因研究757/800占用的快照是基线，不当作后续不变余额。

视图只保存本次有限引用出现位置及已有值摘要；不得恢复祖先大树、全任务或持久化另一份全部定义。先替换原比较而非叠加；实际出站字节、构建耗时、读取字节及RSS由探针记录，暂不承诺上下文下降或性能百分比。既有SQL正文不变，不增加Java堆或用少验源换速度。

归纳结论的边界：地址修复已证；“说明压过结构”是与真实错答一致的机制假设，内部注意力原因未证；新视图是否改善Luna必须被真实负/正例否证。采购/财务/退货的泛化仍需后续各自实际原答验证，不以库存一例通过代替。

#### 机械事实与语义判断分责（真实首对门后的Sol复核）

第一对新CHECK已实跑：数量×数量被准确拒绝，中性合法定义被接受；但模型把原`ONTOLOGY_RECORD_REFERENCE_INVALID`继续标OPEN。原问题的真实谓词只是typed地址存在，不能沿用它来表达“这个量不是单价”。原pair总门仍失败，原答和状态不改，停止第二对及G3。

最低修正仍在Material，不改采集、首轮Schema、业务后像或发布合同。新增显式策略`mechanically-grounded-actual-use`，保留`source-compared-actual-use`原请求字节。保留相同knownIssueDispositions键和原值集合，避免下游`reviewedNativeReferenceRevision`因删键无法恢复。新策略对准确程序见证的缺引用问题计算CHECK槽的const；业务角色、formula、whole和remainingIssues继续由Luna独立判断。

资格须逐值认证：问题与当前目标`currentReferenceDiagnostics.issues[]`准确一致，receipt.valueSha对应完整前像，namespace可读，问题actual与前像准确位置的typed地址一致。不按问题词汇、业务名称或layer泛化接管；其它语义问题仍用原枚举。位置/原receipt或SHA不足不得算闭合。

程序只重核原谓词：原缺失地址未变且原见证仍适用则OPEN；许可替换到准确、唯一、值SHA和namespace通过的既有记录则RESOLVED；许可SOURCE_EXPRESSION经原Policy恢复为合法LITERAL.expression则原引用问题RESOLVED；证明不足NEEDS_SOURCE。外层地址存在不等于其依赖有效，原CURRENT_OPERAND_REFERENCE_INVALID等检查仍独立阻断。闭合到数量q不等于业务正确，semanticChecks必须继续拒绝错误角色。

同一小型函数供新Schema和共同Validator重算；const只是程序已核事实的运输约束，不静默覆盖模型原答。违反const的回答拒绝，旧真实OPEN在旧策略继续按原规则失败，新策略也不把旧答补成正确值。已采用记录继续保存同一键，因此不扩大Reader/Publisher。

先写真实模块反例：包含旧issue及准确receipt的合法源码表达式；闭合错误角色；仍缺地址；内部失效依赖；缺/错receipt和前像；未归程序负责的问题；违反const；旧请求字节守恒。零模型通过再用新合同真实负/正CHECK，不把旧pair改通过。新增必要CHECK源自职责重复裁决这一根因，沿原800授权记录，机制池条件上限由4增至6（已失败总门2＋新合同最多4），没有原目标CORRECT或额度重置。

#### 第四槽的具体交接（G2已通过后实施）

G2的原失败首对保持；新grounded策略四次真实CHECK及两份绑定源码核验已通过。它只打开“可以实施并使用已授权一次追加”的工程前提，不是客户修复。四个原目标的三份origin和终态已只读复核，historySha按原snapshot＋round1—3有序origins规范编码生成。

追加数据放`journal/ontology-refinement-supplemental-corrections/<原stable>/`，不放进旧attempt/origin或旧plan目录。原因是旧目录严格枚举文件集合；改旧allowlist或写第4个旧事件会破坏旧Reader。新目录只有准确allowance及一个round4槽，共用原stable记录锁和原共享预算锁。旧3轮事件、origin、来源锚及800事件保持；没有独立额度池。

Store发行不可外部构造的SupplementalCorrectionBinding，内容绑定原cohort/source、原stable、现有native anchor、完整三轮historySha、授权SHA、真实机制门SHA；它是账本的有限绑定，不负责自行批准外部授权。Runtime读取冻结声明、Context先核原goals摘要未漂移，再核真实当前记录和原接受，认证实际CHECK收据与源码审阅后才请求Store发行。重开只按原登记重新认证，不相信布尔gatePassed。

Runtime的新增可选声明为`nativeSupplementalCorrectionAllowance:{file,sha256}`，仅当前grounded纠正模式允许。文件使用`ontology-native-supplemental-correction-request`：`authorization`、`mechanismGate`两个准确文件引用及`targets`（recordRef、stableIdentity、baseHistorySha256）。Runtime只做有界文件/SHA读取，Context认证对象、原锚、操作选择和历史；旧文件原字节保持，授权JSON可严格读取原有缩进形式。

机制接收使用与试验文件名无关的`ontology-native-correction-mechanism-acceptance`：cohortId、sourceBasisSha256、strategy及checks。每项含准确runId/taskKey、expectedDecision及带作者的sourceAudit（inputFingerprint、outcomeSha256、valueSha256、sourceUnitsSha256、expectedDecision、evidenceAccepted）。程序从原journal独立重开四个真实CHECK/raw/started，复用authenticateLiveReading重算指纹并核raw==response、started、完整捕获、实际请求及Schema，预算完成证明独立保留；核语义/whole及未知边界，再核审阅绑定；不只读“通过”标记。至少两条真实负例和两条合法对照，不重复计同一task。 负例中的机械阻断必须独立为空：认证时仅在隔离副本清空模型remainingIssues，重新调用原Validator；除语义/whole拒绝外的任何问题均拒绝该门。模型将机械问题逐字复述在remainingIssues不能使其变成语义成功。原回答、原Validator和正式结果不改。Context还核负例原锚及正文属于当前已认证来源，工程对照不得成为客户事实。授权只用原稳定身份、一个追加及原共享总额，描述性的业务名称/自然语言不参与规则。

新追加目标将descriptor的规范SHA绑定在既有correction scopeRef中，原stable仍是唯一额度身份。真实模块已证明往scopedReadingTask增加新字段会被其精确合同拒绝，因此不增加该字段、不改Material输入合同；Refiner根据typed binding重算scope并核对，现有任务/请求指纹自然绑定该授权。旧scope和任务ID保持。

原二参RecordCorrectionAttempt继续拒绝round4；受限重载必须携带同Store/同共享段的typed绑定，Provider前再次核。原生Loop的执行、已有次数、session/observations重开、quota耗尽与limit-needed共同使用同一绑定。配对sequence仍是本run从0开始的序号，不因round4改成5。一次追加被CHECK拒绝后应准确终止为额度耗尽/未解决；不能先尝试产生第五候选，再被总starts限制遮蔽，造成报告无法重开。

Composition的goal生成、decision重建及采用使用同一有限上限；round1—3继续旧origin API，round4读取新槽origin。复用现有native anchor pin和共享完成收据，认证旧三份均已知终态及同一逻辑目标，不以PID/缺文件猜终态。第五轮、换run/task/授权文件、未知STARTED、来源/前像/账本漂移均拒绝。新授权登记不占模型启动，实际槽仅在Provider边界原锁内占用。公共Agent、模型输出、旧三轮合同和五文件格式不变。

#### 已采用修订的有效闭包：五节点真实门后的有限补齐

真实库存修订已经Luna CORRECT/CHECK、ADOPTED、正式发布及独立重开，但有效图门未过。准确原件与原因见本轮隔离目录`dependency-closure-source-findings.md`。不能把采用、有效成员和图可见三个状态混写。

完整当前闭包先于派发核清：typed引用与规范投影fromRef/toRef/ownerRef都纳入，记录出现位置、准确当前SHA、未解析边和原问题；循环有界，不重新读取源码或历史。当前夹具5节点、7出现边只作夹具断言，不写入框架。未知或未提供的依赖不能静默略去，缺资格不发模型。操作者已批准仅这个闭包及原四目标。

**依赖授权。** 沿已有supplemental文件入口，显式增加`revisionClosure=reviewed-structural-issue-closure`。仅该分支允许`用户具名稳定目标 ∩ 原操作目标准确当前依赖闭包 ∩ 已认证完整Context`。保持selectedRecordRefs及scope不变，只将准确批准的依赖加入operationTargets。不能把priorities列表本身当权限；同时核typed和规范边，目标及必需上下文不足则拒绝。历史三轮均须已知终态；当前四个依赖均已满，使用同一Store唯一第四槽，不造新池。旧声明无该选项保持原行为和字节。

**当前诊断重绑。** 新依赖分支只在当前值SHA和准确机械见证一致时，生成带当前前像的新repair diagnosis；保留原member/raw/拒绝，不用旧member前像冒充当前已修引文的定义。这解决已有正确引用修订后再次诊断的旧SHA限制。

**有限摘要纠正。** 增加`ontology-native-record-repair-with-summary-completeness`，仅measures、准确依赖授权允许`/valueSummary/state`和必要`/valueSummary/gaps`；state沿原COMPLETE/PARTIAL/UNRESOLVED，gaps为文字数组。锁expression、owner、单位、grain、valueStages、stageRefs及其他字段。Luna选择后像，程序不选状态，不强迫补造阶段。第一轮Schema及Validator规则不变。对准确原COMPLETE且无stageRefs的问题，新Schema与Validator共用机械谓词：原精确receipt、完整前像和原问题必须匹配；实际受保护后像不再声称COMPLETE才关闭这个原谓词，业务数量仍由真实CHECK独立判断。其他COMPLETE缺DEFAULT/OVERRIDE或错误stageRefs不能借此关闭。

**新投影选择。** 父槽覆盖、摘要闭合、完整whole接受只在显式新选择生效；由已认证goals的私有标记沿operationSource进入当前view的`nativeCorrections.revisionClosure`，独立Reader从原冻结与真实原答重建。旧已发布r7和旧配置继续原算法，不能修改原摘要或全局改变共享函数。

- 旧精确路径匹配保留。父槽覆盖须同record、ADOPTED、独立ACCEPT、whole ACCEPT/remainingIssues空、whole.valueSha=amendment.afterSha=准确当前完整值SHA；按JSON Pointer段边界比较，不反向或匹配相邻编号。
- 摘要原问题只重判准确原谓词；必须先验证stageRefs与既有valueStages的同任务准确地址和必要阶段，其他诊断照旧保留。不以有amendment清空全部原问题。
- 旧KEEP被REJECT后，新准确whole ACCEPT可以提供新的语义接受；单纯原子引文ACCEPT不行。新whole必须绑定当前完整值及实际来源，旧拒绝和旧修订保留。
- 严格依赖fixed-point保持。只修两个依赖而两个owner仍pending时，指标仍不得进入effective；不引入用途片段自动接受或跳过owner的新机制。

确定性验证已覆盖：Context准确依赖授权正例；摘要策略拒绝摘要外业务字段；同一准确空阶段谓词在实际Material生成的Schema与Validator间一致；五节点public membership组合中，缺任一owner的whole审阅或whole拒绝，指标均不生效，独立兄弟保持。193项直接检查在Java17通过，四份已冻结真实CHECK请求字节保持。这只是工程门，真实四依赖的后像、采用、旧r7独立认证和新effective成员仍需D4实跑。

最少追加Policy一个已有类，继续沿Runtime、Material、Composition接线；Store、Refiner、Loop不再放宽。先直接反例与旧r7字节守恒，再沿现有Provider仅定向纠正四个已批准依赖并独立核对，一次累计发布/重开。无需改Writer、Reader、Renderer、采集或首轮Schema。模型输入只新增两个有限摘要位置与准确问题/权限，原源码不增长；实际字节/内存/耗时照量，不预报收益。

#### 按记录结构声明回读适用性，并重新核对保存的纠正候选

真实五节点批次的两个owner CHECK暴露同一职责断点：程序只为formula/expression.operator及fromEntityRef/toEntityRef生成actualUseReadback，两个实体没有这些结构，合法得到空对象，semanticChecks也准确为空；统一提示仍要求展开组成。仓库仅据此要求补文；明细又要求名称、职责、instanceLocator.fields覆盖全部UNION/筛选/分页及SELECT列。Sol/ultra对实发117份源码与完整定义核证：尚无这些额外要求对应的实际矛盾，定位字段也不是正确原生路径。保留原拒绝，不把诊断写成业务接受。

新增显式私有策略`record-specific-actual-use`：程序由准确后像声明哪些结构路径可进行计算／端点回读，空路径列表明确表示该专门回读不适用。实体、属性和维度等仍须按完整当前定义及真实源码进行whole核对；不适用不等于自动接受。对象名称/职责不默认承诺完整查询算法；实例定位字段不等于SELECT列。公式/端点存在时沿原回读、机械引用、语义与限制检查，缺失或越界仍拒绝。旧策略的请求/提示/Schema保持原字节。新信息只含有限路径和职责，不加正文、不改采集或首轮Schema。

两条失败owner的CORRECT提案已真实保存，不能为改变CHECK职责再发第五轮CORRECT。新增有限保存纠正核对绑定，复用当前Context、真实Refiner、原采用内核和Publisher/Reader：准确旧run/task/request/response/raw/原round4 origin及当前target完整前像均须匹配；旧CORRECT与新CHECK之间的11字段、policy、SOURCE保持相同。当前父结果只认证目标完整前像及它的实际typed与规范依赖，不要求无关的数量/维度恢复旧值。真实依赖漂移或缺失拒绝，不建通用重基能力。

新CHECK按共享800记一次普通CHECK启动，纠正attempt映射为空，不预占第五槽。Store只增加指定来源run的物理attempt-key计算重载，委托既有计算方法，不暴露journal路径、不复制身份算法、不变更事件或额度。执行前复用Refiner.requireJournal核当前run与Store，防止先在错误run消费模型。创建下一普通操作Context时清除继承的保存纠正核对标记；本次冻结goals保留，不能让一次重新核对绑住后继业务。捕获所有者分别认证：旧CORRECT属于原run，新CHECK属于当前run；原始第四槽、失败CHECK及其预算事件保持。重新核对不自动采用；采用内核重算受保护后像，只有新的whole及分项接受才替换目标，当前父中其他正确修订保持。绑定、报告和当前view均由冻结新计划及真实收据重建；不手拼session或信外部已验证标记。

先零模型证明旧件字节、适用性和合法正例/拒绝负例，再以一次合法无公式实体CHECK和一次闭合错误公式CHECK验证职责门。通过后仅对两个保存owner提案各发一次新CHECK，不重做已通过的数量、维度和库存公式。原计划尚未完成状态保留。必要新角色从原800余额核算；四个新增CHECK是已证实共同机制修复的最小验证与重核，不重置任何三轮历史。若实际合同需要增加发布格式或通用恢复框架，停止该设计分支并报告，不先扩建。

#### 将原断言合同交给二轮核对，不能把空条件读成无过滤

真实保存提案重新核对中，仓库whole ACCEPT，明细仍因conditions=[]而被REJECT。Sol/ultra复核原LOCAL的preparedSnapshot.request及首轮回答Schema，并核源合同[source-first-response-contract.md](source-first-response-contract.md)：Assertion.conditions空数组只表示没有追加条件主张，只有显式Guard.UNCONDITIONAL才声称无局部guard；QueryResult.filters/dynamicBranches另有职责。instanceLocator.scope限定定位语境，不自动承诺已精确重建整个查询。存在未枚举的SQL过滤不能单独证明对象的既有主张矛盾，原REJECT继续保留。

新显式策略`schema-scoped-actual-use`继承按结构声明的回读适用性，再由程序发送小型assertionContract，明确本记录条件数组承载追加断言；空数组不承担查询条件全集。该合同来自原Schema与设计，不来自操作者对当前业务的判断，不改原条件，不增源码、不发送整份首轮Schema。文本、Guard或已有完整性状态若明确声称无条件、全覆盖、完整阶段，仍须据原文独立核对，不能用空数组为矛盾免责。所有原有引用、权限及语义检查保持。 中性机制正控也必须先通过所针对类别的真实首轮叶Schema，并有足以支持名称、职责和定位的连续原文；不能仅因Material可准备就称为合法业务正例。实际策略以认证后的sourceMap及请求为准，辅助描述元数据不一致须另存勘误，不能改原捕获件。

旧record-specific及更早策略请求字节不变。保存CORRECT核对分支改为使用已冻结策略，不硬编码最新策略；新任务身份绑定确切策略和准确当前父引用。先用空追加条件的合法中性实体与显式虚称无过滤的错误实体各做一次真实CHECK；通过后仅对保存的明细CORRECT再做一次新CHECK。已采用仓库、数量、维度及库存公式不重读、不重发CORRECT，原3+1及全部失败保留。新增三次CHECK扣原800；这是修复两轮合同交接共同根因的最小门，不把Sol判断签成正式接受。

#### 后继实施边界：追加一轮与呈现分别计量

[详细实施与验收子计划](../../plans/low-coupling-claim-review-implementation.md)将新呈现的私有选择定为`source-compared-actual-use`，第一阶段只涉及Material与Runtime/Composition有限分派。试验冻结深度6、出现数32，超限明确未展开，不追加背景定义；这是有界呈现工程限制，不是业务规则。完整请求若比同源配对增长超过5%，先作重复/必要性复核，不把该门变成全系统业务容量上限。新表示的合法性、源码/用途守恒和旧冻结回取均须直接验证。

先执行闭合错误与中性合法正例的真实Luna CHECK，首次各一次，通过才各重复一次，最多4次。预期结果和案例分类只留程序侧，不放入模型请求；不将中性正例、故意错误负例或模型自评写入正式业务。该机制门通过后才启用原获准追加CORRECT，不以研究名义先消耗第四次。

现已由Sol/ultra对实际生产上限作后继核查：一次追加需要Store、Refiner、Loop、Composition、Runtime五个已有职责一致支持；与呈现三文件合计六个不同生产类。旧事件maxAttempts=3且旧Reader严格匹配，直接改调用参数4会使旧历史失效。故保留旧三轮字节，在原stable identity下增一个受限原生追加槽，仍核同一cohort、原三轮、准确授权和真实机制门收据；第五次、换run/任务/计划重取额度均拒绝。普通两参数RecordCorrectionAttempt的三轮约束保持，新追加只走有限认证载体。不新增一般预算/授权框架或本体五文件格式。

此追加能力属于父计划已有的真实续接前置。呈现、真实机制门及受保护追加能力现已实现；库存一次真实CORRECT/CHECK、正式采用和独立重开已通过，有效成员仍须闭合上述五节点。未启动的采购、退货与G6交付保持未完成，不能将机制测试或一条采用写成父计划完成。原估时及失败门留在实施记录；当前执行清单以低耦合子计划和D0—D4为准。

当前子计划Luna角色总上限20，按真实五节点门重新分配：原合同失败首对及新机制两对共6次、已发生库存CORRECT/CHECK2次、四获准依赖最多8次、采购/退货最多4次，财务复用正确当前结果0次。原条件重核池不再预占。原800、历史3/3及已有3+1不变；未用角色不派发，额外角色仍须实际根因、合法历史及共享余量，不向上游扩展。

**本次最小真实门的否证与采用前置订正。** 2026-11-11的真实研究CHECK（`claim-check-minimal-trial/check-1.json`）对r6同一坏提案给出公式、分项、整记录全部ACCEPT，`scopedLiveV2ReviewIssues`也为空；故新的语义核对方案尚未通过，不推广、不执行第二次同样CHECK、不使用有条件追加纠正额度。未知单位被正确保留，不能抵消公式误判。这里不是缺SQL：当前请求已有原查询；同入口已保存COMPUTATION也描述逐行数量乘单价，但它的整份合同不完整，不能把它补进来当已证事实。

还须区分此次实验测试了什么：研究适配器从r6旧map只切换新策略，准确新定义比较已经生成；但它没有重跑`validateCurrentRecords(newStrategy)`取得全部候选的命名空间回执。因此该研究可证明模型在实际比较材料上误判，不能声称完整新准备路径已受测。

已复现的程序缺口是选择与采用的条件不一致：选择菜单使用准确命名空间回执排除内部悬空的量；CHECK的最终消费者只检查被引用记录存在，没有复用该回执。薄修限于现有Material采用检查：对当前公式/表达式中的MEASURE引用，按准确nativeRef找到唯一当前定义，核`currentReferenceDiagnostics[recordRef]`与该定义SHA一致、namespaceReadable及原检查结果。回执缺失/漂移/命名空间未认证分别报告不可认证，已证悬空报告非法；不从小菜单缺项推导源码不存在。相同规则由Loop、正式采用和独立重开既有调用点复用，不增加新Schema、源码、计算规则或模型输入字节。合法闭合输入必须仍能通过；坏输入被拒不代表业务已经修好。

该前置只防止已知失效依赖被独立CHECK的ACCEPT覆盖，不证明金额/单价语义或完整SQL等价；数学角色误判的根因仍须另行核清。先写中性反例，实际全ACCEPT仍被拒绝，再用真实原件零模型复验；不因此启动新的Luna调用。

**推导及继续门。** 已有同一原答可证明错误菜单和散落引用；程序修复可零模型证明菜单不再提供已证失效项、比较视图准确和旧合同不漂移，但不能证明Luna理解改善。先用真实r6坏提案做最多两次新的独立CHECK，必须识别计算角色问题而非仅以未知拒绝；不因新CHECK消耗或重置CORRECT历史。再在明确追加权限可用时执行一次真实纠正及独立CHECK。没有真实正例采用之前，不扩大其他业务、不做HTML。

新机制必须经过中性正例：有效公式且明确未知单位可以有边界地接受；存在假定币种一致／错误合并范围则拒绝；错误前像、同名异ref、重复操作数、无来源及已证悬空候选不能放行。仅有名词相似、共享表或菜单存在均不能证明可替代。受保护原件、2386条业务值及历史额度保持。

**修正后像必须符合真实首轮合同。** 源码表达式分支在本轮尚无正式采用时发现编码缺陷：旧repair-with-source-operands将LITERAL写成value，但真实首轮formula Schema要求expression。必须通过真实首轮Schema消费者反例核验，不能只用PATCH Schema或自写字段断言。旧policy保持旧解码，新policy `ontology-native-record-repair-with-source-expressions`按原首轮LITERAL.expression保存，保留源码范围和原始模型选择；不将其称为数值常量。本轮currentRecordValidation的新分支生成该policy，旧冻结分支不切换。已准备但尚未派发的run须重核冻结身份；不修改其摘要放行，不消耗最后一轮去发现这个程序错误。

**当前完整机械诊断门。** 新计划可显式选择`currentRecordValidation=evidence-and-references`。这不是新的业务审阅，也不改旧冻结规则。程序只对本次目标及既有类型化依赖闭包，正向恢复当前定义，复用首轮现有连续引文检查器和完整已认证引用命名空间，一次保存所有不同问题。旧库存指标实际有三处不匹配引文，原首轮报告只暴露第一处；不能等最后一轮纠正后再逐项发现。

认证输入来自已有handoff源码包、任务到代码单元的准确映射及当前值，不新增源码、不恢复全历史。旧source alias只在原任务内解析；跨任务可见不等于有权引用。适配现有检查器时只构造来源索引与保留范围，正文借用已有字符串，不另存一份。已采用行号替代由原接受及准确范围认证，不因缺少旧上下文而重复判错。原范围归属与本次提问分开：READ_CHECK_ONLY可以只保一个主审问题，但不能把其余记录的正式scope归属丢掉。后继纠正从已认证scopePlan的primaryRecordRefs恢复目标所在组，程序侧currentValidationTargets只登记真实依赖中有机械见证的成员，不生成新的业务问题。多个scope声明同一归属、错前像或无机械见证时拒绝，不按名称或出现顺序挑组。

只有本次类型化依赖闭包内、具备原READ／CHECK身份且当前值诊断见证一致的依赖记录，才可修机械问题；不因它不是主审问题而漏掉，也不为它补写新的业务判断。诊断绑定当前值摘要和准确字段；原问题标识尽量沿用，相同位置去重。它只授权处理已证明失配的引文或引用，不提供业务后像。

该新策略中，旧人工待核提问只保留来源，不再单独授予字段修改权；修改范围来自新的已接受诊断或本程序准确机械见证。旧协议原规则保持。该策略随新计划及goals摘要冻结；旧运行没有该字段时维持原算法。新纠正准备清除继承READ回放运输标记和旧“菜单缺量”启发式，完整目录缺失才算悬空引用。运行、采用和独立重开都重新从认证输入派生同一诊断。新计划之前已获得的业务判断不因机械诊断补齐被冒称重新阅读；最终实际后像仍需新的独立整记录CHECK。先用中性夹具验证多错、合法引文、任务越界、兄弟保持与已采用范围，再核真实三处问题。新增上下文仅是该目标的问题定位，不复制源码或整份历史。

**阶段只做自身工作。** READ_CHECK_ONLY不生成或绑定纠正目标，直接认证并发布本轮READ/CHECK。需要纠正时，执行器和重开都使用本次目标种子，不能执行器沿累计种子、重开沿局部种子。r5配对通过后的实际拒绝正是四个累计种子与一个本次种子不一致；其纠正报告全部零启动，不是新的业务失败。旧只核对报告中的零调用纠正元数据继续按原累计范围认证，必须逐项证明无启动、无会话、无补文及仅NOT_SELECTED处置；不能靠标签放行。完整execution已经保存、尚无正式输出的FAILED运行，可先完整重开认证，再仅发布，保留旧失败及账本，不再进模型执行器。

**累计范围与本次目标分开。** `selectedRecordRefs`继续绑定原获准累计范围；可选`currentRecordTargets`只选择本次要核／纠正的非空子集，必须属于前者。`reviewCurrentRecords`选择本次是否重核，`READ_CHECK_ONLY`可只核不改。不能把“先做一条”写成继承后的永久范围收缩，否则一条通过后其余原获准目标反而无法在同一累计链续接。Context保留完整已认证父值和原选择，纠正控制器只接本次目标种子；重开按同一操作种子核报告，返回的累计目录保留完整范围。该列表不送模型、不重置稳定身份，不扩大任何历史授权。旧计划无该字段时按原选择执行。

独立CHECK拒绝或提案引文／填写不合法时，新收据只进入recheckCandidates，不替换当前member、不把新诊断自动提升为当前事实。准确前像／来源认证仍执行；旧已采用结果和其他兄弟保持。只有新审阅被独立接受，才把对应旧member与旧诊断移入历史。被拒原答照常由原Store保存，不修改旧内容来通过。

新重核必须清除继承的`savedNativeProposal`运输标记，否则现有Loop会转去重开旧READ而非发出新READ；旧回答、原接受和来源继续由历史拥有者保存。只有显式新重核去掉该标记，旧保存回答分支严格保留。实际CLI在Provider前以NATIVE_SAVED_PROPOSAL_CONTEXT_DRIFT拒绝了旧标记与新问题不一致的目标，没有产生业务启动。

真实准备反例还发现一个非目标动作有两份旧member：新重核准备不能全局索引member后整体拒绝。只对所选目标核准确旧member唯一性；非目标重复仍保留原隔离和原值，不能删掉它们放行。目标自身重复继续拒绝，正式重开使用相同规则。

最小接点是现有Runtime的计划冻结／当前准备，以及ReviewedComposition的当前组准备／分项投影／重开；Material、Loop和Provider继续复用，不建第三轮或新调度器。先用中性夹具证明当前值进入实际READ、只有选定问题、准确替代和历史保存、坏见证拒绝及兄弟不变，再做一条真实当前重核。行号呈现只作机械辅助：真实库存请求178844B→192015B（+7.36%）、Schema13169B不变，核心输入及回取往返相同；这不能代替当前重核，也不是业务修复通过。

**测试和资源门。** 先用中性反例验证用途逐值到达实际Provider、旧合同不漂移、错任务及缺捕获拒绝；再用一条真实错误验证新的整记录CORRECT／CHECK／采用／发布／独立重开。新增用途字节单列，不复制正文、首轮原答或历史台账，不加堆。当前四业务例仅作夹具，不进入生产规则。未证明的B邻接索引不迁入。

当前正式新阅读结果为 `analysis-run:72c247ec5f3c646ce04799149a911823e5c648010893ff0d6f8b2e15d8c2e213`（producer-v31）。第15节有限闭环已有新Luna阅读、独立核对、具名引文纠正、分项采用、正式发布、新JVM及实际鼠标验收，累计10/10新启动。原v29迁入的50项检查、21项鼠标回执及新增模型0的事实作为历史保持；旧目录、67图和受保护结果保持。方法调用次数未直接埋点，不把FileRead字节当恢复次数。

**原生新首轮的接入边界：**本页已通过的实时闭环从已有封存语义/当前视图出发。直接消费本次新首轮的原生记录、自动形成用途主审范围及新增授权批次，尚未接通；不得把有限BUILD或零任务派生当成该能力。后继[详细设计](native-first-reading-live-handoff.md)与[执行清单](../../plans/frozen-source-real-e2e-unblocking.md)补起点、真实阅读/核对和分项采用，当前仅设计、不启动调用。

后续改变已发布纯投影载荷须新增recipe/输入版本，严格保留旧计算，不得改旧摘要接受漂移；HTML辅助展示也须正式导出，不能手工拼回旧图。一般约束、生命周期、全局判同、单位/币种及旧SVG命中不因本次工程关闭。

当前两库存新组成、操作分项及旧审阅交接由第12—14节拥有。两轮真实薄实验的限定成果已迁入正式v29；实际代码、迁入合同和未决边界见[第14节](#atomic-repair-production-migration)，执行见[原子机制薄迁入计划](../../plans/evidence-ontology-atomic-repair-production-migration.md)。不改写T00—T08有限工程通过的历史，也不将未迁入的实验结论记为正式采用。

正常生产的新阅读闭环由[第15节](#live-second-layer-production)拥有，状态为**有限工程及真实验收通过**，实物见[交付报告](../../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md)。当前支持范围和未触发门分别报告；v29保存原答迁入不冒充新调用，真实补文、其他类别语义及全范围正确不自动关闭。

双向审计后的后继合同见[授权、依据替换和逐题处置设计](../../plans/evidence-ontology-bidirectional-audit-remediation-design-20261105.md)。该合同把旧引文位置、当前字段前像及新阅读核对分开。已完成的独立项可继续采用；替换缺少合格新依据时，旧引文保持当前，问题仍为未解决或部分成立。正式版本启用和验收范围以[实施清单](../../plans/evidence-ontology-bidirectional-audit-remediation-20261105.md)的 P3 为准。

针对真实 v31 的两个相邻已采用版本，另有[零启动依据迁移设计](../../plans/evidence-ontology-zero-start-history-migration-design-20261106.md)。它以原答和独立核对认证同字段的连续改值，只退役指定旧引文槽，保留实时依据替换的原规则。plan-v25/config-v39 接入相同五文件及原 Reader，recipe-v7 独立标识零启动派生；真实 v32 已正式发布并通过新 JVM 重开和 Chromium 点击；只将指定旧引文移入历史，业务目录和来源保持。见[正式交付](../../reviews/evidence-ontology-zero-start-history-migration-delivery-20261106.md)。

第12节资格绑定只承担机械交接，不能替代业务判断；第13节保留真实实验的成功与失败。新迁入以第14节的原子陈述、按范围取文和一次审阅为准，不继续建设已被后继实验替换的跨localKey台账及整问题重复投票。原两轮4次调用均已发生并保留，新迁入新增模型启动为0。

原v28有限消费的版本：私有输入使用 `ontology-scoped-relation-input-v2`，增加 `savedReadings` 与 `history`，配对 recipe-v2；v1 和 recipe-v1 严格保留。plan-v20/config-v33、producer-v28及五文件地址保留；当前v29使用第14节的input-v3/binding-v2/recipe-v3/view-v2及plan-v21/config-v34。每份保存阅读单独认证原 request/response/raw、自己的物理源码单元及原审阅，不允许跨任务借用相同短编号。累计投影保留既有采用项；同来源位置重复读取幂等，同一地址不同值拒绝。

通用材料由 `OntologyRefinementMaterial.prepareScopedRelations/parseScopedRelations` 生成三段提示和共享 Schema，固定对象、来源和操作菜单；模拟 Provider 捕获原答后再解析、保存。新阅读的身份、组成、字段、条件、动作、结果和展示建议分别保留，未接受不升级。历史审阅缺少可独立认证的作者或接受收据时，保留问题位置及原件，不冒充语义接受。

追加历史认证只核保存的稳定目标、原历史摘要、真实请求、同 cohort/requestKey、共享预算前后及终态；不建立授权服务。历史授权文字标为 `RECORDED_TEXT_NOT_INDEPENDENT_AUTHORITY`，新增允许启动恒为0。未知 STARTED 保留为 `UNKNOWN_STARTED_NO_RESEND`。源码存在、引用合法、历史完整、语义接受和新调用授权分别报告。

状态：**T00—T08有限工程迁入及正式验收已完成。** 本文细化[生产推导设计9.6.5](business-view-derivation.md#scoped-relation-production-design)，不替代第一层识别或原父计划。准确成熟度及未验边界见[交付和E01—E20处置](../../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)。

原正式v28结果已采用一条有原答和署名审阅的普通关联；CLI发布、新JVM认证和两端鼠标打开同一itemRef通过。原业务目录、组成及67图数据逐值保持，WITHHELD保持。回执在`.workspace/scoped-relations-production-20261103/t04-conservation-receipt.json`。新增模型启动0。T05通用请求使用三段资源、共享Schema与实际scripted Provider捕获，不能称为新Luna业务阅读。测试仅定向Java17编译与Surefire选择；未运行全仓测试。


## 语义命名的引文生命周期发布

`OntologyCitationLifecycleContract` 拥有带引文生命周期的五文件语义格式及其专用策略。实时核对选择 `ontology-plan-reviewed-live-citation-replacement`，历史迁移选择 `ontology-plan-adopted-citation-history-migration`。两者分别绑定自己的语义冻结配置和推导配方，共用 `ontology-citation-lifecycle` 生产者与五文件格式。旧计划、配置、配方和资源继续按原组合核验。实际读写、独立重开及当前启用范围见[命名实施计划](../../plans/semantic-naming-production-implementation.md)。

程序先从真实来源认证原答、当前记录和已接受决定，再允许已认证的 `VerifiedScopedRelations` 选择语义发布。选择发布格式不改模型输入、原答、来源、业务值、采用、隔离或额度。目录、覆盖、准入、日志和来源映射各用职责格式，公开阅读使用 `ontology-business-reading-with-citation-lifecycle`。Reader 根据实际拥有者重建，再逐文件比较，不能只因生产者相同就猜测配方。

共享账本的原目录是冻结预算身份的一部分。隔离验收可以另用 canonical store，但不能通过复制账本并更改路径获取来源资格或新额度。旧账本仍按原地址认证，历史文件和启动计数分别对账。零启动迁移保持空任务列表，不能派发阅读。


## 1．目标、已有事实和不做的事

第二层消费**已保存第一版本体、准确原答、已有审阅/采用及必要同源原文**。阅读说明对象之间是什么关系，程序核验可机械检查的事项并分项采用，正式结果再供JSON、Markdown和既定v6 HTML使用。正常路径不恢复395任务图、全部历史原答或全源码。

v28阶段已经实现冻结Reader、四kind首轮、refinement Provider/预算/原答保存、旧组成认证、五文件发布、独立读取及既定模板；当时通用新请求只用模拟Provider验证。当前第15节另有真实新Luna调用及正式闭环证据；两阶段都不能解释成自动发现全部业务错误或所有语义通过。

原v28保存原答迁入的边界是不重跑395、零新增调用、不重新分析源码；当前新调用另由第15节及其首批10次授权约束。各阶段均保住四条修复、三对采用、七事实、全部raw/来源、原有序路径/操作数/条件、旧WITHHELD及原3+1历史。不按名称、表名、关键词、页面缩进或固定业务ID判父/判同。不改三份历史绑定outer类、旧模板、公共Agent、八步骤和默认Activity/Process路径。不建设时间推理器、约束执行引擎、通用JSON Patch、自动SAME或另一套执行/存储框架。

## 2．语义取舍

依据[官方研究](../../reviews/evidence-ontology-parent-cardinality-research-20261103.md)，选“类型化关系图＋有证据才声明排他组成”；不选全局单父树，也不选所有PART_OF随意多父。

| 概念 | 合同含义 | 禁止的推导 |
| --- | --- | --- |
| 对象身份 | 同一正式objectRef的实例定位规则及已知范围 | 多入口不复制身份；独立id不自动否定组成 |
| 普通关联 | 两端、具体用途、字段及适用操作分别记录 | 外键/字段引用不自动成为组成 |
| 部分—整体 | 有范围的部分→整体事实；可保持普通局部组成资格 | 不批量升级为UML排他组合或全生命周期依附 |
| 基数/排他性 | 针对具体关系及实例范围的独立约束主张 | 不能从“当前只见一条”推出至多一条；不能由实例唯一推出全局唯一父类型 |
| 展示入口/收纳 | 同一身份可从多个入口查看；NEST须有同范围已采用组成 | RELATED_PANEL不写contentParent，少画节点不证明业务正确 |

旧`contentParent`保持单值内容归属和既有明细收纳，不数组化、不清空。新关系层不是另一个本体目录；它引用现有objectRef和recordRef，给当前目录增加受控事实/资格或引用已有事实。既有七事实仍保留原ACCEPTED_SCOPED_MEMBERSHIP和条件边界。普通关系允许环；自入口拒绝，展示收纳环拒绝，不能将它们等同业务图所有环。

本框架识别类型、关系及规则，不执行客户系统或验证全部运行实例。读取到“一条明细至多属于一张主单”可以记录该关系约束；未知运行实例或时间重叠不阻断其余类型识别。当前不实施一般时间区间推理或全库数据约束验证。

## 3．准确输入和交接

私有执行输入含：当前base checkpoint/目录摘要、sourceBasis、范围、完整真实request/schema/raw/response引用、已有接受与后继隔离、作者/权限、选中对象前像、原关系/条件、必要源码单元、保护清单。引用必须由既有Reader认证，不能接受外部自造的verified标记。没有审阅或原文的项记录缺口，不能用最终HTML反推业务输入。

模型可见材料只含：所选完整定义、准确旧主张和有效资格、已知关系/条件、相关操作及必要完整原文。短ref在本任务内唯一，原raw/hash/路径/预算/运行身份留程序侧；模型不维护全局数字台账。正文一次，用途分别保留。没有操作身份时保留该缺口，不让Java从中文名称推断查询/保存。

目标和引用菜单由实际任务/已有关系与受限材料生成；不得写死对象ID、源单元编号、业务名称或JSON数组序号。当前两个库存仅作为真实回归夹具。选材仍沿现有Frozen Reader；缺方法/SQL只定向补同源材料，不重跑JDT/前端/SQL分析。来源认证与“选材是否充分”分别报告，不能以所有已选文件自洽证明没有漏材料。

历史输入适配为两个明确版本：旧boundary-v1读取objectLinks/display及原review；本次supplemental-v1读取membershipScopes/warehouseSerialRelation及原raw。必须核原版本、实际Schema、完整请求/原答和已有接受位置；只重新表示为新候选，不给旧答添字段后冒充新响应。

## 4．通用阅读输出

v28分支材料/响应分别为`ontology-scoped-relation-material-v1`和`ontology-scoped-relation-response-v1`。同一Java合同生成封闭Schema，供发送、解析、验证和保存使用；当时仅scripted验证。当前真实闭环的v2/v3材料、native日志和独立核对由第15节拥有，旧答不能改版本冒充新答。

| 输出段 | 重要字段 | 责任 |
| --- | --- | --- |
| objectAssessments | 按输入objectRef固定键；identityExplanation、evidence、remainingQuestions | 说明现有身份，不新建/合并本体；精确覆盖所选目标 |
| relationClaims | localKey、kind=ASSOCIATION/PART_WHOLE、fromRef/toRef、meaning、scopeRefs、evidence | 一条事实一次表达；端点必须是给定具体对象，不能替换成通用角色 |
| 关系分项 | connections、conditions、actions、results各自localKey、operationRef、text/evidence | 每项独立定位及采用；查询/保存/删除/撤销不能共用未限定条件 |
| constraintClaims | relationLocalKey、scopeRef、cardinality或exclusiveComposition主张、evidence、limitations | 缺证可UNKNOWN，不强制唯一；约束声明不等于已执行或全实例满足 |
| displaySuggestions | targetObjectRef、entryObjectRef、mode=RELATED_PANEL/SEPARATE/NEST、compositionRef可空、reason | NEST只能引用准确组成；RELATED_PANEL不要求组成 |
| issues | existingClaimRef或本答localKey、facet、operationRef、problem、evidence、suggestedDisposition | 阅读提出具名问题，不能自称已采用或签发reviewer身份 |

operationRef引用输入菜单，允许null并附准确缺口；旧已接受的最小关联可以保留粗范围，不能因此补造操作。新增操作条件若无法绑定具体操作，保留该条件候选，不抹掉最小关联。新响应所有数组中的localKey按所属段/所属关系命名空间唯一；issues恰好引用existingClaimRef或本答localKey之一，不能跨任务猜同名key。

已有事实尽量引用、不重写：relationClaims可带输入允许的existingRelationRef，表示补充分项候选，不直接覆盖旧记录；没有该ref不能按名称或端点猜已有关系。compositionRef显式区分输入已采用事实ref和本答局部组成key，程序在采用后解析为准确factRef；不要求为了NEST把旧七事实重新输出一次。

connections优先引用输入已登记propertyRef和既有绑定；发现未登记字段可说明缺口并附原文，不能虚构准确引用。复杂连接可以保留有序说明和依据，不新增解析器或宣称完整调用→SQL证明。cardinality用两端明确的ZERO_OR_ONE/EXACTLY_ONE/ZERO_OR_MANY/ONE_OR_MANY/UNKNOWN；exclusiveComposition用NOT_ASSERTED/EXCLUSIVE_AT_SAME_TIME/UNKNOWN。每个非UNKNOWN约束单独给范围、理由和依据；没有声明不当作已证非排他。

模型本地key只在当前原答内唯一。程序以response身份＋准确位置签发稳定itemRef及短ref映射；不要求模型重复填写反向事实、原文全局编号或每个变量/位置的回应表。反向查看说明从同一已接受关系产生，业务推进方向和字段引用方向分别保存，不能翻转后重复建关系。

通用共同提示的核心如下；具体对象和源码只来自材料，不在资源中预填业务答案：

```text
你在已有本体基础上判断固定范围内的关系；旧答是需核对的主张，不是标准答案。
分开说明身份、普通关联、组成、关系约束和展示入口，不要求全局唯一父对象。
字段引用、独立id、共表或一次清理均不足以单独证明/否定全部范围的组成。
逐条指出具体两端、适用操作、连接、条件、动作和结果；事实只表达一次。
约束针对具体关系与范围，未见证据就保留未知；不要要求运行时具体记录编号。
查询条件、保存校验、删除及撤销条件分别输出；明确哪些只适用于原操作。
每条引用选择给定源码单元中的连续原文。解释写在解释字段，不拼接原文。
发现错误只报准确位置、范围和理由；不能覆盖锁定兄弟、伪造接受决定或归属。
NEST需对应同范围组成，RELATED_PANEL只说明查看；不为图更简洁改变业务判断。
```

任务段`read.zh.txt`只追加：覆盖给定objectRefs；核给定候选及具名未决分项；已有已采用事实引用即可；先检查支持与反例再说明范围；缺定义/方法/SQL返回受限菜单中的准确材料缺口，不扩大任务。输出段`output.zh.txt`只追加：仅返回当前封闭Schema；objectAssessments精确覆盖，其他段允许空数组；localKey只在本答对应段唯一；证据为给定sourceRef及连续quote；不输出accepted/verified作者标记、运行身份或全局编号。这三段与实际Schema一并冻结，测试检查实际出站，不只测提示常量。

以共享Schema定义和引用枚举去重复，不扩成旧147KB重复Schema。真实请求逐项计量正文、定义/前置、组织信息、提示和Schema；不将纯源码大小当上下文。没有新硬编码1MB门；实际Provider/配置边界仍须调用前准确检查，超限明确报告，不能截断材料后称完整。本轮不改Provider容量或已批准窗口。

## 5．程序校验和不能替代的判断

程序校验分两级，不重新建立一个语义解释器。

**任务级拒绝：** 来源/版本/当前前像漂移、raw不完整或不对应实际response、未知kind、重复JSON键、未知范围或违反锁定权限、固定目标缺失/额外目标。该任务保留原答和诊断；独立任务继续，不把失败伪装成NO_LINK。

**分项级隔离：** 引用不存在/歧义、虚构或拼接引文、错类别、非法端点、自入口、NEST无接受依据、某分项混用未授权操作、无效约束引用。只隔离受影响分项及真实依赖，保留正确兄弟。

具体检查：

- short ref必须在本请求及其所属操作内可解析；名称相同、相同S编号不能跨材料拼接。
- 唯一物理连续单元内可把CRLF/LF映射回准确原文，保留模型原quote和恢复见证；不改缩进、不补词、不删除XML动态结构、不从多匹配任取一个。多匹配为AMBIGUOUS，不说源码不存在。
- 操作引用和作用范围可机械核对；有明确opA条件不能写入opB分项。仅自然语言含义不同、但都引用合法时，程序不冒充已自动识别串用，需阅读的issue/审阅决定。
- 相同端点不合并不同关系、不同仓库角色或条件。有序连接/路径/操作数保持。普通关联双向访问不复制为两条事实。
- 基数、排他性或时间范围的证据合法不等于语义成立；程序检查声明一致性及输入已明确的冲突，不从未知实例、缺字段或不同整体类型推断全局冲突。未覆盖的约束验证保NOT_VERIFIED。
- 显式排他组成保其约束；不能只因允许多种关联就取消它，也不能把旧PART_OF批量升级为该含义。

程序不决定“商品、员工、病历、设备应该归谁”，不从关键词判断业务动作，不自动保证完整生命周期、全部分支或业务关系正确。

## 6．分项采用

四个维度分别保存：`origin`（旧/新LLM或署名源码审阅）、`sourceCheck`（VERIFIED/INVALID/AMBIGUOUS/MISSING）、`semanticReview`（NOT_REVIEWED/ACCEPTED/REJECTED/UNRESOLVED）、`disposition`（RETAINED/ADOPTED/CANDIDATE/ISOLATED）。合法引文不触发ACCEPTED；模型输出也不自签“已接受”。

接受决定必须由已有审阅机制认证作者、原答摘要、准确itemRef/JSON位置、前像、适用范围和允许修改项。先应用准确后继隔离，再消费旧大位置accepted；新response不继承旧接受。旧整对象接受只可覆盖同一原答、内容与范围未变、没有后继否定的叶，不能拿它接受新组成。

最小采用规则：

1. 已正式接受的四修复、三采用、七事实及来源直接保留，不重建或升级语义。
2. 旧普通关联有准确已接受叶和有效来源，可恢复最小关联语义及双向查看；relationRefs为空时生成来源派生的新记录地址，不伪造旧编号。它只引用既有具体实体，不据此合并身份。
3. 新字段/条件/动作独立检查接受决定。可以采用最小关联而将新完整关系卡的部分说明保候选；不要求凑齐所有细节才保留已成立联系。
4. 没有新语义接受依据的组成、排他性、组成条件、当前物理位置或全局唯一声明保持候选。已证虚构/拼接引文隔离，不当作有效候选依据。
5. 一个候选缺口不阻断已成立的对象、普通关联和其他分项。旧批次WITHHELD/CONTRACT_INVALID不被程序检查通过自动解除。

人工因素必须诚实交接：实验中四个固定隔离位置是源码审阅输入，不是自动发现规则。已有审阅可作为带作者/权限/原答位置的历史决定导入；生产不得内置这些路径。新问题由通用阅读输出issues或已认证审阅提供。没有该决定就保候选，不能为零模型贯通手写一份业务后像。

## 7．正式保存、版本与独立重开

在当前目录旁新增`derivedView.scopedRelations`，引用既有对象/记录和七事实；不覆盖旧`reviewedComposition`、`effectiveCatalog`身份或contentParent。新增最小关联记录和各资格有准确origin与允许差异清单；旧值保留。普通联系不是自动SAME，不按同端点/名称消重。

新关联正式记录保存在scopedRelations的adoptedItems；候选在candidateItems，隔离在isolatedItems，引用原记录则用retainedRefs，不复制旧载荷。`scopedReading`提供按itemRef的统一索引（旧记录指向基线、新记录指向本层），供查询和Presentation共同消费；不能只在HTML保存新关系，也不能让新已采用记录因不在旧effectiveCatalog数组中而从新版本查询消失。旧目录计数与新层采用/候选计数分列；不按关系同端点自动去重。当前不为新记录生成没有批准的图边投影。

| 载体 | 固定设计版本 | 说明 |
| --- | --- | --- |
| 新阅读 | `ontology-scoped-relation-material-v1` / `ontology-scoped-relation-response-v1` | 原答按原版保留；新schema只用于未来正式请求测试 |
| 新私有导入 | `ontology-scoped-relation-input-v1/v2` | v1保留先行旧关联；v2独立认证savedReadings/history，不修改原字节 |
| 新审阅/视图 | `ontology-scoped-relation-review-v1` / `ontology-scoped-relation-view-v1` | 作者、准确分项、语义状态和来源分别保存 |
| 新结构化阅读 | `ontology-scoped-relation-reading-v1` | 旧BUSINESS_READING按旧producer读取；新版本给完整基线引用、新层和统一item索引 |
| 执行 | plan-v20 / config-v33 | 已有限正式执行；与既有plan-v19/config-v32严格分派，旧配置不改写 |
| 发布 | producer-v28 / `ontology-scoped-relation-recipe-v1` | 原五文件不增文件数，catalog/coverage/admission/log/source-map使用`ontology-scoped-relation-<part>-v1` |

上述版本已用于当前v28正式交付，不能再当作未占用预留。实际policy为`output-policy-v27.json`，旧policy及资源字节保持；后继第12节仅拟新增纯投影输入/配方，不挪用旧身份。完整资源、版本分派和来源须一并核，不能仅改一个常量放行。

保存内容：正式目录含有效分项、候选和资格；coverage分别计目标/已有复用/有效关联/候选/隔离；admission继承原准入；log记录接受决定、前像/后像和来源绑定；source-map保留原request/raw/response的可追溯引用及逐项原文位置。私有原答不泄漏到公开HTML。

继续复用Publisher、Reader、canonical store和现有五文件地址。新分支接收已含reviewedComposition的v27，旧v1的ALREADY_HAS_COMPOSITION_REVIEW规则不变；不能删旧层或退回旧v25绕过。新JVM通过Reader核真实publication、父目录、源版本、输入/原答/审阅摘要和来源，再重算有限投影比对。不能只信保存的verified标记，也不能为了新层恢复全部旧分析。

## 8．展示、读取和性能边界

Presentation统一消费正式`scopedRelations`，JSON阅读、Markdown、HTML的采用/候选与条件来自同一结构。沿用v6模板、原六类箭头及已正确明细收纳；对象能看属性/明细，关系或原答关联入口能看具体两端、字段、条件、约束、动作、结果和边界。

本次已验证的显示范围是辅助标识与关联详情/入口，不新增SVG几何或强行收起两个库存方框。新关联可在正式结构和详情中查询，不冒称已经给全部图增加新边；后续有准确NEST或指定图边决定时才另验投影。本轮67图原节点/边保持，不能把多入口写成多父或把边统一改接到某类对象。

每次执行只认证当前目录一次，并在同次准备/发布复用已有可验证上下文；新进程必须fresh核验。原件留store，按所选记录/材料读取；共享正文一次，任务只保存引用，不增加新全局缓存或拷贝整个历史。记录读取量、重开次数、耗时、峰值RSS和完整请求分账，不预承诺GB或百分比收益。

## 9．薄迁入接口与文件

首批集中修改七个现有Java owner及所属资源，不引入另一套框架：

- `OntologyRefinementMaterial`：新增`prepareScopedRelations(ObjectNode actualInput, ObjectNode sourceMap)`，返回现有`OntologyRefinementInput.PreparedRead`；同一合同生成Schema并限制输入范围，不负责来源认证或Provider启动。
- `OntologyReviewedComposition`：保留v1接口，新增`openScopedRelations(OntologyArtifactReader, AnalysisRunId, AnalysisRunOutput, ObjectNode input, VerifiedSourceTextSet, String expectedReviewer, String expectedBaseSha)`，返回内部构造的`VerifiedScopedRelations`；新增`documentsScopedRelations(AnalysisRunId, VerifiedScopedRelations, ArtifactReference)`。认证结果不得由外部自行构造；纯投影供直接测试，输出完整资格而非人工修图。
- `OntologyConfiguredRuntime`：新私有plan解析、冻结、历史输入适配、零任务执行及只读查询分派；新增分支不派发任何真实阅读，不改既有任务池/配额或把3+1清零。
- `OntologyCatalogPublisher`：新增`publishScopedRelations(AnalysisRunId run, ArtifactControls controls, OntologyReviewedComposition.VerifiedScopedRelations verified, ArtifactReference privateInput)`，返回现有`OntologyPublication`；保留旧publishReviewedCompositions及旧合同。
- `OntologyArtifactReader`：新producer的来源认证、投影比对及各出口，不静默用v1 decoder读新载荷。
- `AtomicCanonicalPublicationEngine`：新producer/schema/五文件inventory及policy注册；旧门严格保持。
- `OntologyReviewedCompositionPresentation`：新增`scopedReading/scopedMarkdown/scopedHtml(ObjectNode catalog)`消费同一层，沿原模板显示；旧方法字节行为保持。

其中`VerifiedScopedRelations`及合同实现优先作为既有owner内的有限嵌套类型；不得为每个状态新建通用服务。若编译/真实消费者证明还需改第八个生产文件，先列准确调用和必要性，更新同一计划，不顺带重构。

本次plan-v20只开放`mode=ADOPT_SAVED_READINGS`，tasks为空；沿现有SeparatedBusinessPlan字段保存profile、semanticHandoffCheckpoint、baseViewCheckpoint、expectedReviewAuthor、expectedBaseCatalogSha256，新增`scopedRelations`文件声明（file＋sha256），不接受desiredParent等预填答案。私有config-v33继承现有冻结字段，并绑定上述输入、三个提示资源、Schema、保护清单及新recipe摘要；旧v32字段不偷换语义。实际用户配置/public outer合同不变。

程序实际消费旧版本真实原答并保留其版本。新通用阅读请求通过scripted Provider验证实际装配/解析/原答保存，不开放新的真实模型派发。后续真实阅读仍须明确授权、旧预算及稳定目标检查；本轮不能宣称已验证新合同的Luna业务质量，也不借编写合同恢复调用。

### 9.1 首轮收窄：只正式采用一条真实旧普通关联

先执行[单条旧关联子计划](../../plans/evidence-ontology-single-legacy-association-implementation.md)，不一次实施上面全部通用阅读能力。[原完整子计划](../../plans/evidence-ontology-scoped-relations-implementation.md)及父计划保留原范围和未执行状态；首轮只覆盖其中“已有主张认证→有限采用→正式发布→独立重开→多出口”的一条纵向链。

首轮读取一个明确选中的旧boundary-v1关联叶和必要同源材料，使用原准确审阅，不读取supplemental-v1新增主张作采用输入。不改`OntologyRefinementMaterial`，不新增提示/响应Schema，不准备Provider请求，不实施新组成判读、语义消重或自动发现错误。仍使用本设计新版本的正式五文件与统一reading索引，不把普通关联装进旧v27组成合同。

所选旧叶的kind、具体两端和原任务范围构成最小采用断言；原reason、evidenceRefs及位置逐值留作历史解释和出处。程序不将自然语言中的“不是组成关系”解析成全生命周期否定，也不将“仓库位置关联”提升为当前物理位置承诺。没有旧relationRef时只从原答身份与准确叶位置生成稳定地址，不伪造旧关系编号。关联卡未获准确接受的新增字段、条件、动作和结果不在首轮采用范围；其原件保持，不以空值伪装成已确认无条件或无业务效果。

输入依然由现有Reader认证原request/raw/response、审阅作者/位置/摘要、当前两端前像及真实来源；所有后继隔离必须核对。完整旧原答和接受文件保留，不重写为新合同。旧整对象接受只覆盖同一原答内未变且未被后继否定的叶。旧证据若含历史上下文，它仍留原引用，但不能冒充冻结源码证明；独立直接源码依据是否足够必须在来源门逐项报告，不能简单删掉不便通过的旧引用。

首轮新私有配置只绑定实际消费的旧材料、原决定、保护清单及采用投影资源，不绑定尚未发送的未来阅读提示或Schema，且只允许`ADOPT_SAVED_READINGS`/空tasks。完整方案的阅读资源绑定在实现真实请求分支时再接入，不为凑配置制造未使用资源。

最低生产落点为上述六个既有owner（除`OntologyRefinementMaterial`）及新policy/实际必要注册。首轮不能宣称全面迁入：通用新阅读、四处语义问题自动发现、新组成接受、一般排他/时间约束执行、SVG新边布局均延期。已有明确排他声明须保持，普通关联和多入口不得覆盖它；首轮测试证明保护和类别隔离，不宣称已实现排他实例冲突推理。

## 10．验收与完成口径

零模型正式验收按[子计划](../../plans/evidence-ontology-scoped-relations-implementation.md)执行：旧有据关联能采用正例，未审组成保持候选，精确坏叶隔离，通用多关联/排他组成/多入口反例，正式CLI→发布→结束写进程→新JVM重开→JSON/Markdown/HTML同结构及实际点击。

旧原答、已有补读raw及原接受/隔离是历史输入；scripted Provider仅证明新通用合同真被发送/解析/保存，不能说成新增Luna识别或用改形状的旧答冒充新答。新增模型启动预算严格0，任何意外Provider派发在启动前拒绝。

工程贯通、已有审阅结果复现、新业务语义正确分开判定。当前库存→商品仍是SOURCE_CHECKED解释；序列号组成仍有错误引文/路径解释缺口；不为交付自动采用。原有正确结果及全部来源保持才通过；不关闭395全语义、全局判同、单位可比及完整生命周期/算法等剩余义务。

## 11．实验结论完整合入及实施归属

本节依用户要求，将适用的实验机制和失败教训纳入同一设计及完整实施计划，不再只留“实验旁层”。历史全家族继续由[实验总设计](experiment-design-consolidated.md)及[逐文档迁移索引](experiment-document-migration-map.md)拥有，已迁生产的能力以实际生产回执为准，不重新建设。下表细化最近对象边界W、单次组成V、库存零模型Z及一次补读E四轮交付的增量；它不是宣称逐份重新审阅全部历史原答。

“纳入”必须同时说明输入、消费者、通过条件和能力边界。已成功机制进入实现/回归；尚缺业务判断的项进入真实候选/缺口和受限补读交接，不伪造答案；被证伪的做法保留历史原件但禁用于新执行。首轮单关联不是最终目标，仅先证明正式链路；其余适用机制仍由完整计划拥有，不因收窄而删除。

| 编号/实验机制 | 生产设计与实际消费者 | 实施和验收归属 |
| --- | --- | --- |
| E01 两层分离、已有语义先行 | 本文3/8；Runtime/Reader只取当前首版本体、准确决定和必要出处，原raw留存但不全量常驻 | 首轮一/二/四，完整一/三/五；记录旧链恢复次数、实读字节和RSS；不因小投影288MB宣称正式Reader已达该值 |
| E02 具体业务、身份/状态性质/组成/入口分轴 | 本文2/4；已有对象及SUPPORT/INFORMATION角色保持，新阅读说明关系而不按角色名合并 | 完整二/四；采购/财务/库存原定义保持，非客户多关联/入口反例；首轮不制造新组成 |
| E03 一条组成事实、双向共用 | 旧七事实及14种说明原位保持，不重复生成反向业务事实；新普通关联也以同一itemRef双向查看 | 首轮二/三、完整二/四；反向错误提案不能自动翻正，旧已审财务隔离保持 |
| E04 按关系约束而非全局单父 | 本文2/5；基数/排他性来自明确关系范围，旧contentParent不数组化，普通关联不消除组成约束 | 完整二及非客户夹具；首轮证明声明保持/类别隔离，不宣称全实例时间约束执行 |
| E05 条件回原关系/操作 | 本文4—6；保留13项原条件、原文、ref和顺序，新增conditionApplicability主张须单独依据及接受 | 完整二/四/五；查询/保存/删除/撤销分开，已登记条件不会自动变组成前提。无适用性决定保UNRESOLVED |
| E06 生命周期补文不跨对象借用 | 本文3/4；按当前问题成员和实际操作选择同源完整方法/SQL；源码存在、实际发送及语义充分性分别报告 | 完整一/二；requiredSourceBlocks→sourceMenu→actualInput逐项核，对同域另一对象材料补错的真实失败加反例 |
| E07 原接受、后继隔离和正确兄弟 | 本文6；原大位置接受受同raw的准确后继叶隔离限制；新答不继承旧接受，锁定对象前像保持 | 首轮一/二、完整二/三；原两次兄弟越权改写与财务反向提案作夹具，不把固定路径写生产规则 |
| E08 摘要编码与数值表示 | 相同旧valueSha256按原版本的规范JSON值编码核验；raw文件字节摘要与JSON值摘要分别处理，不试多种算法凑命中 | 首轮二、完整二；空白/引号/换行字符串及真实旧隔离反例；不得改旧SHA、按裸文本或片段摘要冒充文件摘要 |
| E09 引文错误分型 | 本文5；CRLF/LF可唯一回取；虚构、非连续、歧义分开。歧义不是源码不存在 | 完整二；真实1虚构/2拼接/1多匹配及3换行恢复夹具；只隔离坏叶，原raw不变 |
| E10 声明来源与实际消费一致 | input描述符绑定原manifest/sourceMap/request和实际读取文件/摘要；历史声明误填只可由准确、已有消费见证解释，不能扫描目录找替代文件 | 首轮一/二、完整一/二/三；来源菜单错任务/错命名空间/错SHA拒绝。有准确旧见证则保留原错声明和见证，不改历史元数据；没有就报告缺口 |
| E11 最小普通关联不被完整卡错误拖掉 | 本文6/9.1；没有旧relationRef可按原答身份+准确位置签发新地址，原关联与新连接/条件/动作/结果分别采用 | 首轮二—四、完整二—五；合法旧关联正式可查，新完整卡未审部分不夹带，不把源码合法等同业务接受 |
| E12 关系字段、方向、动作和效果分开 | 本文4/6；引用方向与业务推进方向分开，实际连接字段不证明数据库FK/全局唯一/当前物理位置；未知效果不是已发生结果 | 完整二/四/五；沿用四修复和三对采用，按操作组织有据分项；首轮不补新字段值 |
| E13 人工审阅如实交接 | 本文6；四个人工选中的语义问题作为具作者/原答/位置/前像的已有审阅输入，或由未来阅读issues提出，不由Java按业务词发现 | 完整二/三；新增原答无接受则仍候选，手工写问题不冒称模型修复，不能省略原审阅后要求程序重现其结论 |
| E14 紧凑请求与固定补答位置 | 本文3/4；仅给未决面向、完整相关原文和必要连接，固定允许键/角色，使用共享Schema；不重复回答已冻结正确结果 | 完整二实际scripted Provider捕获；源码/前置/组织/提示/Schema分别计字节，原147KB重复Schema及全局数字台账不复活 |
| E15 三次历史与具名追加 | 原三次、失败及未知STARTED保持；对已发生一次追加的原授权/原历史/实发输入/共享预算/终态分别绑定，显示3+1，不改native三次池 | 完整一/三新增历史认证检查；当前ADOPT_SAVED_READINGS不预占/启动。未来新追加必须由授权/预算接点产生，不从实验userAuthorization文本自签；本轮不开放派发 |
| E16 身份、归属与辅助展示 | 本文2/8；RELATED_PANEL仅查看，NEST需准确已采用组成，自入口只拒绝入口不改父答案；SUPPORT不升成主业务对象 | 首轮三/四、完整二/四；全部67图与正确明细保留，商品/仓库可关联查看；不按图上同级方框推新类型 |
| E17 CLI失败不能冒充成功 | 新分支execute保存FAILED时退出2，无成功checkpoint；inspect成功读取失败记录可退出0，但执行状态/原因/无发布须明确 | 首轮二/四、完整三/五；继承准入、本次采用、执行成败分列。只修改该新分支，不扩改所有旧CLI |
| E18 鼠标命中与业务正确分账 | 新详情入口必须鼠标准确打开原itemRef；旧SVG误命中保持准确问题记录，键盘成功不能代替鼠标。结构/来源/语义/展示分别判定 | 首轮三/四、完整四/五；既有误命中作基线对照，若未变不据此否定本次来源/采用，但不得称整个图已全鼠标通过 |
| E19 正式多出口和独立重开 | 本文7/8；五文件/recipe/版本同迁，正式reading、Markdown、HTML消费同一正式层，新JVM重算有限投影核来源 | 首轮二—四、完整三—五；不导入最终HTML数据、不同JVM不信旧缓存，保护原WITHHELD |
| E20 已迁的早期成果守恒 | 现有54组/68属性副本的限定折叠、605属性/146维度夹具、主单内容、四量、23增量/36见证等继续由原拥有设计及回执解释 | 完整一/五沿当前正式基线核允许差异；不是本轮重做消重，不按名称/同端点自动折叠，不把历史夹具数量写成框架常数 |

E01—E20分别由[W交付](../../reviews/evidence-ontology-object-boundary-thin-experiment-delivery-20261102.md)、[V交付](../../reviews/evidence-ontology-single-fact-zero-model-validation-20261102.md)、[Z交付](../../reviews/evidence-ontology-inventory-zero-model-delivery-20261103.md)、[E交付](../../reviews/evidence-ontology-inventory-supplemental-reading-20261103.md)及既有总设计/迁移索引回溯。实验报告的历史计数和原件不修改，当前原件保护分母由执行冻结清单明确。

### 11.1 明确禁用的实验做法

| 不再使用的做法 | 与最终目标的冲突 | 保留的有效部分 |
| --- | --- | --- |
| 由名称、共表、外键、独立ID或一次删除直接选唯一父/否定组成 | 把技术结构或单一路径冒充业务边界，不能通用 | 保留原字段、身份和生命周期材料，交阅读分范围判断 |
| 把所有明细/状态都独立升为主业务对象，或为少画节点直接收归仓库 | 展示替代识别，混淆对象性质与归属 | 有依据内容收纳、状态/关联对象及多个查看入口 |
| 固定业务ID、数组位置、手写后像让示例通过 | 生产不能自主消费其他业务，也无法证明来源 | 固定ID仅作冻结回归夹具；运行选择由实际输入及原答位置提供 |
| 有效引用、Schema通过或旧整包接受就采用全部新答 | 结构检查替代业务审阅，复活已隔离错误 | 分项资格/采用及正确兄弟保护 |
| 合并源码裁剪两端、遇歧义任取第一项 | 制造假连续证据，重复归咎模型 | 同物理块、准确范围和有限换行恢复 |
| 换run/task/version重获三次，或UNKNOWN_START自动重发 | 隐藏真实成本和重复模型执行 | 同一稳定身份、原历史及准确授权追加；本轮零启动 |
| 为二层整理全量恢复395历史、用最终HTML反推业务、把回放称新识别 | 破坏两层边界、性能和验收含义 | 紧凑语义＋必要出处、正式发布及独立重开 |

### 11.2 尚未证明的结论如何进入流程

两个库存的新组成、13条件对组成的适用性、共享财务结构、全类型同一性、跨单位/币种可比、完整算法/业务效果，不能因“实验合入”被设为正确答案。已有输入足够且已有准确接受时可零模型采用；只有模型解释而缺审阅时保候选；确缺材料则按同sourceBasis定向补文；需新业务判断则生成准确未决项/允许材料/允许变化字段，交既有受限补读纠正链。预算满或新阅读未授权时停派发，不删掉已有合法关联。

本轮实施仍新增模型启动0；新合同以scripted Provider验证真实装配、原答捕获和保存，旧真实原答验证历史消费。未来模型语义验证是单独可核门，不以程序无法零模型得出新结论为由制造更多答案或自动采用。一般约束执行器、全生命周期证明和全系统自动审定并没有被这些实验验证为可直接迁入的成熟能力，不以“合入”名义自研。

<a id="scoped-semantic-followup"></a>

## 12．新组成、操作分项及历史审阅交接：后继薄整改设计

**成熟度：生产整改仍仅设计；前置零模型薄实验已完成，生产S1—S3及新增阅读均未执行。** 拥有[薄实施与验证子计划](../../plans/evidence-ontology-scoped-semantic-followup-validation.md)；[实验回执及实际边界](../../reviews/evidence-ontology-scoped-semantic-zero-model-experiment-20261103.md)。它补E05、E07、E09、E12、E13的剩余交接，不替代原计划、不重做T00—T08，也不包含全局判同、绘图布局和完整生命周期证明。

### 12.1 已核根因及本轮真实基线

正式基线为本文开头的v28 run；第一层结果、原答和现有决定均从该结果及准确来源读取，不能从最终HTML逆造输入。

| 当前事实 | 根因与实际影响 | 本设计的处理边界 |
| --- | --- | --- |
| 当前库存→商品的新组成有连续原文，但没有准确语义接受 | 已选源码足以说明商品与仓库库存状态；合法引文不能自行证明“部分—整体”的业务解释 | 复用证据；有原有合格接受才采用，否则候选，不预设归仓库或商品 |
| 序列号库存→商品的新组成含不存在的句子和不连续SQL引文 | 模型错引；批量创建可不设置仓库、入库路径会设置仓库等范围尚未充分解释 | 原引文不改、错误继续隔离；检查现有材料，不凭相近源码换一条“正确引文”放行 |
| 新层27个分项中25个sourceCheck=MISSING，27个operationCheck=NOT_VERIFIED | 旧答很多分项是字符串，无独立依据和operationRef，旧适配器传入空操作菜单 | 将“没有逐项绑定”与“缺源码正文”分开；不能计成25处业务缺证，也不能忽略当前未通过 |
| 旧补读审阅保留了4处资格，但未成为正式分项接受/拒绝 | 原文件没有可独立认证的作者及精确接受收据；旧答接受不能覆盖新response | 准确继承已有合格决定；无权限链只保存提醒，不由开发者补作者、补接受或补业务后像 |
| 序列号库存—仓库旧普通关联已采用 | 它是准确旧叶的有限接受，与新组成、新关系卡不同 | 原关联及双向同地址保持；新卡坏叶不撤销该独立事实 |

实际证据与原答：保存的一次补读`inventory-membership-supplemental-one-read-20261103/call/{actual-request,response}.json`，以及同目录的`reviewed-reading.json`。原request的25个源码单元来自同一冻结版本；这些是回归夹具，不是生产词典、固定sourceRef或业务ID规则。

当前库存原答引用`setDepotId / setMaterialId / setCurrentNumber`及`getCurrentStockByParam`查询。这说明实际记录、保存和查询联系；查询中的两个参数是可选动态条件，不证明所有操作都必须同时传入。序列号原答的`SerialNumber serial record所属商品。`不在源码中，不能通过替换引文原地修成有效答案。

### 12.2 最薄方案与取舍

采用**原答不变＋受保护的分项资格绑定＋现有采用链**。不用程序重新解释自然语言，不增加父对象分类器、规则推理器、通用Patch或审阅服务。

- 不选“只改图收进仓库”：这会把展示安排冒充阅读结论。
- 不选“重发整包重做关系”：已有正确事实和出处可复用，未决范围很小，且现有额度已用完。
- 只对已有准确决定补机械交接；没有语义决定的部分列入关闭的补读菜单。有限组成可以成立于某个业务范围，不强制证明数据库外键、复合唯一或全部生命周期后才允许候选进入审阅。

这是本体核心职责中的旧合同薄适配，直接使用现有Jackson、CanonicalJsonCodec、冻结Reader、typed review和Publisher，不引入或自建通用工具能力。

### 12.3 输入、处理、输出与消费者

| 环节 | 输入 | 程序负责 | 输出与实际消费者 |
| --- | --- | --- | --- |
| 来源与权限预核 | 当前目标、原request/raw/response、原review及后继隔离、sourceBasis、稳定历史 | 核文件/规范值摘要、原答位置和前像，按同源Reader取必要正文；核历史，不预占 | 每项准确来源及缺口表；供现有ReviewedComposition消费 |
| 分项资格整理 | 原分项值、已有可认证决定、原操作/源码菜单 | 仅按决定绑定类别、具体操作和证据；核菜单、范围、前像 | 原值不变的分项资格；供现有采用函数消费 |
| 采用或保留 | 上述资格、准确接受/拒绝及依赖 | 来源、操作、语义决定分别核；局部失败只影响该项及真实依赖 | 已采用、候选、隔离分别保存；供五文件、Reader和统一查询使用 |
| 展示 | 正式对象/关系、分项资格 | 用已有v6详情显示已采用分项和明确边界；不改原SVG几何 | JSON、Markdown和HTML一致；双向入口指向同一事实 |

模型对未来阅读负责组成含义、操作分类、条件适用性及语义判断；程序负责准确引用、权限和一致性。不能用文件名、中文关键词或字段名自动决定查询/保存语义。仅有方法或语法位置可生成材料菜单，不能标为“已确认完整业务效果”。

### 12.4 有限资格绑定合同（设计目标）

现有`source-review-v1`已能精确接受一个有证据的字段叶，继续严格读取。它不能给旧字符串分项补操作与独立来源。拟增加`ontology-scoped-relation-source-review-v2`，沿原review传输位置消费，保留原件，不建设新台账。

v2复用现有`reviewer / responseSha256 / accepted / rejected`及每项`pointer / valueSha256 / originalValue`；只增加`qualifications`数组。每个资格的有限字段为：

- `pointer、valueSha256、originalValue`：绑定同一原答中准确叶及规范JSON值前像。
- `facet`：只允许`conditions / actions / results / constraints / limitations`；不支持换对象、换关系、改业务文本或公式。
- `operationRef`：该阅读的真实操作菜单引用，未知可以null，但操作性条件、动作和结果不能据此采用。
- `evidence`：给定源码单元引用及原连续引文；原答未含的引文明确属于此份审阅的补充见证，不能回写原response冒充模型原引文。

旧补读原request没有操作菜单，不能凭空引用一个`save`编号。新input-v3仅为所选savedReading附加`operations`，沿用现有菜单的`ref/objectRefs/sourceRefs`，与该row的task/request/response身份一起冻结；来源必须指向已认证的操作级物理单元。原单元是含多操作的整文件时，只能按已有索引/准确审阅位置提供完整相关方法或SQL及其原位置见证；不能以“同文件”代替同操作。没有可靠操作范围时保持未绑定，不新写解析器或按方法名推业务。该附加菜单是本次资格输入，不伪称原模型已收到它；资格的语义对应仍由上述准确审阅负责。

资格本身不是接受：该叶仍需同一权限链上的准确接受决定。原始字段位置仍在sourcePositions，originalClaim逐值保持；facet只是已审用途归类。相同前像重复提交幂等，矛盾分类拒绝；父项接受不自动覆盖子项，后继拒绝不能被早期整包接受覆盖。

**资格的业务分类和补充依据必须来自可认证的已有审阅，或未来获授权的阅读/审阅结果。** 本轮开发者不能制作一份accepted文件替两个库存决定归属。旧4条审阅提醒缺独立作者时仅可形成待审清单；不得通过开发者填写reviewer将它们升级。准确拒绝可以作用于已隔离项并保持隔离，不要求先恢复成候选才可认证。

组成主张仍按原PART_WHOLE整体审阅：准确两端、有限范围、含义、反例和依据共同判断；不自动将其中的操作条件升为排他组成约束。没有准确新组成接受，contentParent及图节点不变。展示NEST仍需单独同范围决定；普通关联、多入口和组成分开。

采用判定保持分项：①准确前像/权限；②来源可定位；③需操作的叶有准确operationRef且来源在该操作范围；④有该主张的语义接受；⑤与受保护依赖不冲突。操作性约束也执行③，不能改填constraints绕过操作门；普通来源限制不因允许空operationRef就变成业务前提。结构有效不自动代表业务正确。缺证、缺绑定、缺审阅和源码歧义分别诊断，不以统一MISSING冒充同一种缺口。

### 12.5 条件、动作、结果如何不再串用

**不按文字自动搬项。** 原句保持，资格引用原句，由已认证决定说明用途；一个句子混有不同对象或不同操作时，不自动拆成多条业务事实，转为具名补答缺口。

真实回归项与预期保护：

| 原答或旧条件 | 允许确认的范围 | 不允许推导 |
| --- | --- | --- |
| “查询可按仓库筛选” | 有据、已审后作为该查询的可选条件 | 创建/保存必须有仓库；组成必须归仓库 |
| “入库将depotId写入序列号记录” | 有据、已审后归入入库动作或相应结果 | 全生命周期位置不变、数据库外键或全局唯一 |
| “仓库删除前检查depot_item” | 仓库删除的校验上下文 | 序列号引用成立条件 |
| 同一句既写当前库存清理，又说序列号删除未确认 | 保留原句及旧提醒；没有可认证拆分决定则待补答 | 把当前库存删除动作借给序列号，或把未知结果当实际效果 |
| 旧商品扩展默认条码查询条件 | 保留原查询范围及旧13条件 | 只有默认条码才是商品组成 |

原有7事实、13条件及其顺序逐值保护。本轮只检查边界，不借处理库存一次性重审采购、财务或全部条件。

### 12.6 零模型能做什么，何时才需要Luna

| 项目 | 零模型可完成 | 仍缺什么/是否需新阅读 |
| --- | --- | --- |
| 当前库存新组成 | 认证连续原文、准确候选及既有决定检索 | 当前未找到准确接受。要得到新业务判断，需受限审读；并非源码不够，也不能由程序直接采用 |
| 序列号新组成 | 认证错引、核已有批量创建/入库/出售/撤销材料，保住旧普通关联 | 改正引文并重新解释有限归属需要新判断；若无已保存正确原答，确需Luna定向补答 |
| 旧分项操作与分类 | 精确映射已有合格决定；没有决定时列清原句和断点 | 原句语义有歧义、混两个对象或缺操作时，不能机械修；需阅读判断 |
| 旧审阅提醒 | 核位置/摘要，已有合格作者与接受链则精确导入 | 当前历史review缺作者/准确接受，不能零模型制造；Luna新解释也不能自签权限 |
| 来源及引文格式 | 在同一源码单元唯一连续定位；仅CRLF/LF差异可以机械恢复并留见证 | 多匹配需原定位消歧；不存在/拼接不能搜相似句替换后放行 |
| 全部仓库删除效果、当前物理位置、排他父归属 | 列出当前源码已证范围和未证范围 | 现有材料不足以支持强主张时先定向补同源方法；正文仍缺则保缺证，不能要求Luna猜 |

不把所有“缺审阅”都标成“必须新增Luna”；能复用准确合格旧决定时不新增调用。此处已经核出的旧review并不满足该条件。追加阅读菜单默认关闭；当前本轮启动预算为0。

未来如另获授权，优先**一个有界库存问题组**，只处理两个新组成、原7条新条件及4处资格问题，复用已接受关联和全部正确兄弟；不把旧13条件或其余395项再次发出。输入只含选中完整定义、原主张/真实资格、保存的25单元中相关完整方法/SQL及必要调用者，缺什么再经同源Reader补什么。一次提出新答案不等于修复完成；本次真实错误的完整闭环改按第13节设计为“定向纠正＋独立定向核对”两次有限物理调用，当前均未授权启动。

现有scoped material/response-v1及三段提示继续作为基础；其固定缺项回应不足由第13节有限新合同补齐，不另做重复大Schema。任务提示只要求：分别解释身份、有限组成/普通关联；核支持与反例；逐操作输出条件、动作、结果；引用连续原文；强主张缺证可不作结论；不修改锁定事实。不得预填商品/仓库归属答案，也不把“必须归某父对象”设为完成条件。新回答进入候选后仍须独立核对及程序准入，模型不能给自己填写作者或签发执行权限。

原库存3次及一次追加已用完。不得换task/run/version取得新三次；本设计不授权第五次。未来授权若产生新调用，只追加准确历史并消费原共享预算，不重置稳定目标；无新授权或未知STARTED时零派发。

### 12.7 最少代码落点与版本边界（尚未修改）

| 文件/职责 | 拟改内容 | 明确保留 |
| --- | --- | --- |
| OntologyReviewedComposition | 在applyScopedFacetReview/appendFacets旁增加v2资格读取、精确绑定和局部分项门；同一纯投影供发布/重开使用 | v1/v2旧输入与旧recipe输出；原对象、原答、已有采用 |
| OntologyConfiguredRuntime | 冻结新输入/recipe的准确配对及所选审阅摘要，不新建命令 | 原零任务路径、旧配置读取、预算与Provider不启动 |
| OntologyArtifactReader | 复用上述投影独立认证新配对，不把review状态当来源证明 | 老版本准确读取、既有来源核验 |
| OntologyReviewedCompositionPresentation | 仅在现有详情按有效facet/operation显示，区分候选和正式内容 | v6模板、原67图几何、四修复与三采用 |

Publisher与AtomicCanonicalPublicationEngine先以原入口验证，**不预设要改**；新结构若要求新增公开字段或schema门，必须回到本设计列差异，不顺带扩文件。本方案资格留在已保存输入，输出仍使用现有facet、operationCheck、sourceCheck、semanticReview、reviewSha256及sourcePositions等字段，不增加一套对象目录。

仅做已有决定资格投影时，拟用input-v3/recipe-v3；旧input-v1/v2与recipe-v1/v2逐字节保持。此分支不改公开五文件形状，目标保持producer-v28、view-v1、plan-v20/config-v33及原文件集合。**这个兼容假设不涵盖第13节新增的纠正/核对、模型审阅来源及替代回执**；业务修复分支必须为实际新增合同统一登记版本，不能把新载荷或信任语义塞入旧v28。现有已保存原答不因新合同而全部重读。

### 12.8 验收及交付口径

按[子计划](../../plans/evidence-ontology-scoped-semantic-followup-validation.md)执行。合法、已有合格决定的叶必须有可采用正例；没有真实合格语义接受时，用scripted夹具验证机制并明确区分，不以模拟正例冒称库存已修复。没有原作者/收据、错误前像、跨对象或跨操作的绑定必须拒绝；正确兄弟、原采用和预算保持。

正常真实数据验证目标为准备、执行发布、独立重开/导出三个串行Java进程，执行中复用已核当前基线；不恢复全395历史。只为核本轮材料摘要读取必要原件，不通过跳过来源认证降内存。逐进程报告wall time、峰值RSS、实读字节；恢复方法未计数就报告未测，不能从FileRead推测。

最终输出分四项：工程保护是否通过、哪些旧决定真正可复用、两个新组成的实际语义状态、仍关闭的补读/缺证菜单。新组成未接受时图不收纳，不算工程故障；采用新条件后JSON/Markdown/HTML必须同源同值。允许差异只限准确审阅绑定的目标资格/分项及其正式回执；原始业务值、四修复、三采用、七事实、13条件、全部原答/出处/三加一历史和非目标图数据均不变。

### 12.9 前置零模型实验的实际结论

独立Java驱动调用现有正式class、选读Reader和投影内核，以真实旧接受关联为正例，复现当前v28整个derivedView及幂等。65机制断言和1,247文件守恒通过；源码只选18份物理文件，正文443,973字节；没有新增模型、正式发布或395派发。生产review-v2适配仍未实现，合成夹具的接受不得用于真实库存。

这证明已有合法关联和来源可继续薄复用，不证明两个新组成已经正确。旧4处提醒准确定位但没有可继承的作者/接受；不能靠资格字段补齐就创造语义决定。真实混合句仍需准确审阅或未来受限补答。表述相同的query/save不能共用未限定证据，处理一条坏叶不能撤销旧普通关联。

验收补充：原答/源码/配置/预算仍按字节与原版规范值校验；HTML从规范JSON读取与重算对象导出时，对象键顺序可能不同。业务图比较采用完整三层JSON值（数组不排序）以及JSON以外模板/脚本逐值比较，不能因键次序变化手工改图，也不能用“只是展示”掩盖真实数据差异。完整过程、失败适配和计量见实验交付，不将7秒实验冒称正式新合同CLI已通过。

<a id="scoped-business-repair-closure"></a>

## 13．真正修正业务结论：定向纠正、独立核对与正式采用

**状态：两轮真实薄实验已完成；本节实验的后继限定生产迁入已由第14节完成。** 首轮2次调用采用3条关联、10分项及1解释，关闭6/13问题；后继另获授权的2次原子纠正/核对关闭剩余7个位置，新增5分项、1有限边界并复用4条既有记录，两条额外错误被隔离。均为Luna/low、fast；现有Java叶门分别10/10、5/5通过，新进程重算与实际HTML点击通过，正式publication新增0。原3+1+2及本次2调用全部保留。详见[首轮交付](../../reviews/evidence-ontology-scoped-semantic-two-call-experiment-20261103.md)、[原子后继交付](../../reviews/evidence-ontology-atomic-seven-fix-experiment-20261103.md)及本节13.10。固定问题闭合不等于全部业务正确，以下正式存储、CLI及Reader新审阅来源仍是目标。

### 13.1 为什么资格绑定还不够

实际代码的`prepareScopedRelations`输出允许relationClaims/issues为空，没有强制每个未决问题得到终态回答；`applyScopedFacetReview`只消费已有准确接受，不负责产生新判断。该历史实现的运行入口当时只开放 `ADOPT_SAVED_READINGS`。因此旧方案可以正确“挡住错误”，但不能独自产生新归属、拆清混合句，或补齐失去的审阅权限。

本次只采用以下薄路线：**程序整理准确问题和原材料 → Luna提出定向修正 → 另一次Luna核原文与实际修正 → 程序认证该核对并局部采用 → 正式保存、重开和展示。** 同一个问题组、固定两次调用，不增加导航/全量识别任务。只要已有合格正确答复和准确接受，就直接复用并跳过对应新阅读。

不选“程序从字段推父对象”，也不选“开发者补一份accepted”。旧无作者批注保留为待核线索；修复走一份新的、真实发生且可认证的审阅，不必等待历史批注被补造为正式决定。

### 13.2 三类问题怎样真正关闭

| 问题 | 输入与零模型处理 | Luna必须完成的判断 | 真正关闭标准 |
| --- | --- | --- | --- |
| 两个库存的归属 | 当前完整身份/用途、原组成主张、已有普通关联、原25单元中的相关生命周期原文；核错引、支持和反例位置 | 分别判断有限组成、普通关联或保留独立状态及其联系；说明范围和依据，不预选父对象 | 两个对象各有明确且经独立核对的关系结论；可以确认组成，也可以有据保留独立并确认具体关联。不能只返回“待审”或让模型漏答 |
| 条件、动作、结果混写 | 逐句固定原位置/前像及操作级源码菜单；机械定位，不凭中文分类 | 明确每句话属于哪个对象、哪个操作；混合句拆成有依据的原子陈述，未知效果归为限制，不写成已发生结果 | 更正后的分项经过核对、正式采用；原错用途不再进入有效卡片，原句仍在历史中 |
| 旧审阅交接 | 核原答、前像、批注、已有接受和后继隔离；合格旧决定直接导入，无作者批注仅保线索 | 在新的核对任务中判断实际修正是否成立；不替旧批注编造作者 | 新审阅的身份、所审版本、决定和依据可追溯，并驱动正式采用；不再因为旧批注无作者而永久阻断新合格结论 |

“未发现组成依据”与“证明全生命周期绝不组成”不同。阅读可以确认当前范围内保留独立库存状态，并输出已证的商品、仓库联系；这是一种可采用建模结论，不要求为了收纳图形强判组成。若关键正文确实缺失或证据仍有矛盾，明确记录未修复，不能把INSUFFICIENT当作已解决。

### 13.3 固定问题组，不再允许漏答或答错位置

程序从当前正式分项和原问题生成`issuePlan`：每项绑定`issueRef、issueType、targetRef、原request/response身份、准确pointer、前像摘要、允许修改范围、依赖、所选操作/材料`。身份由这些准确引用产生，不使用名称匹配。原始4处批注只作为问题说明，不作为标准答案。

真实回归范围为2条新组成、7条新条件和4处旧资格的位置，共13个问题位置；数字来自该夹具，不是框架规则，也不是13次模型调用。父主张和其条件可以引用同一份新事实，不能各自重造相互矛盾的关系。原两个有据字段分项可作为支持材料，但未被准确接受前不自动升级。

修正回答复用已有对象、relationClaims、分项和evidence定义，在新scoped material/response-v2中增加有限的`issueResolutions`，按输入issueRef固定键精确覆盖：

- `KEEP`：保留准确原值，给出适用范围和依据；不能保留不存在的原引文并声称已修复。
- `RECLASSIFY`：保留原句，指向新的分项用途及操作；不改变对象、字段或数量公式。
- `REPLACE`：引用本次新关系/分项的类型化位置；允许将混合句拆成有限多项，逐项有依据；不得扩展其他对象。
- `RETRACT`：撤回当前未采用主张，说明该范围为何不成立或证据不能支持；不删除正确旧关联，不伪装为全局NO_LINK。
- `INSUFFICIENT`：列出已读材料和确切缺项/冲突；不能只写“不确定”，也不能请求已提供的同一方法来回补读。

这些是修正建议，不是程序状态或发布授权。字段涉及的目标、操作、已有引用和本答localKey均使用给定的有限菜单；新增typed定位必须到关系或分项，不能像当前v1的issues一样只能指到关系key。程序校验缺项、额外项、前像和类型；语义是否正确交下一次核对。JSON Schema复用$defs，不按13个位置展开13套完整大定义。

### 13.4 两次有限调用各做什么

**第一次：定向纠正。** 输入是所选第一版本体、未决原答、准确问题、有效保护边界及完整相关源码。旧原答和旧批注都是待核主张；程序不给预期父对象或修正后业务文本。Luna返回两个对象的明确范围结论和所有固定问题的修正建议，包括连续引文及精确操作。正确旧关联、四修复和三采用只读引用，不重写。

**第二次：独立定向核对。** 使用同一Luna/low、fast和同一Provider，但为独立请求；看完整相关原文、实际第一次回答、固定问题及反例材料，不只看摘要。逐issue返回`ACCEPT / REJECT / NEEDS_SOURCE`、所审新值摘要对应位置、理由和依据。不能在核对回答里再悄悄写一份第三版答案；修改应回具名纠正流程，本设计不自动启动第三次。

核对重点是：组成是否超出原文范围；批量创建与入库等路径是否同时解释；动态可选筛选是否被写成必需条件；其他对象清理是否被借用；引文是否属于正确方法/SQL；新分类和关系两端是否一致。程序核引用和边界，不用“全被填满”替代这些判断。

该两步不是每个本体的新强制成本。已有准确正确结论＋合格接受的项目零调用复用；已有完整待审新答时可以只核对。本次旧答同时存在错引和混写，所以建议将两个库存及相关问题合为一个问题组，先纠正再核对，合计2次物理启动，不分别对13项启动。

两份实际请求、Schema、提示、原答、终态和计量均保留。当前原3次及一次追加已满；未来2次需要针对同稳定目标的准确追加授权和共享余额，不另建池、不改历史、不自动发第三次，也不借版本或任务名得到新的三次。本轮设计不授予任何启动权。

两次是有限启动上限，不是无条件花完额度：第一次格式/来源不合格、或没有任何可核新结论时，不为凑齐两轮继续调用；先报告准确断点。已有部分合法修正可以只对其独立核对，缺证部分如实保留未修复。此次2/2已用完，不再启动第三次；旧3+1未改写。

模型上下文仍保持两层：只给所选第一版本体、具名原主张和必要完整原文，原25单元中相关正文每请求只出现一次。核对输入增加实际修正回答，不递归附加第一次完整request/Schema/私有prepared packet或全部历史。运行摘要、账本和作者证明留程序侧。后续逐份计量正文、组织、提示、Schema、前置和完整实际输入；历史143,415字节只作参考，不冒充新请求大小。

### 13.5 新审阅身份从执行记录来，不能从模型声明来

新核对任务只能在冻结计划明确允许它对给定issueRefs进行语义核对时启动。程序从已有模型任务存储认证真实`reviewJobRef、request/raw/response摘要、model/effort/fast绑定、sourceBasis、基线/issuePlan摘要、proposal摘要、完整终态及授权范围`，然后构造有限采用收据。作者身份由真实执行记录生成，Luna输出中不接受reviewer、author或“已正式采用”字段。

只有核对任务真实成功、与纠正任务身份不同、所审proposal与实际保存的原答完全匹配、逐项决定闭合，且源码/操作/权限检查都通过时，ACCEPT才可生成该目标的采用决定。仅有同名模型、一个reviewer字符串、旧授权文本或一份手写accepted文件均不能代替此认证。完整旧人工接受按旧规则读取；旧无作者文件不补字段、不修改原摘要。

**这是拟新增的受限审阅来源，不是现有v28已经支持的能力。** 它解决“新判断已产生，却永远等旧批注补作者”的流程缺口；并不宣称两次模型回答必然业务正确。独立核对也可能发现错误，未通过的目标不得冒充修好。

程序在正式采用前同时检查：目标前像仍当前、核对原答/源码/操作确切对应、没有越权更改保护结果、相关关系与分项引用闭合。只采用逐项通过的变化；被拒绝的一项不拖掉正确兄弟。身份、组成、普通关联和展示归组各自独立。

### 13.6 修正如何真正替代旧错误，而不是多堆一批候选

新结论保持自己的真实回答身份，并用准确`issueRef/targetRef`连接旧主张。核对接受后，程序生成具名替代回执：旧原值保留历史，新值进入当前有效分项；旧错分类或被替代候选不再作为第二条有效事实重复显示。按原答身份/位置和接受决定替代，不按同名、同端点或共表合并。

一条原句分成多个新分项时，程序保留原句→新分项有序映射；反向查看引用同一事实，不新增一份相反组成。任何新组成都不能覆盖已经采用的普通仓库关联；商品与仓库多个关联可同时存在。新建议触及受保护已采用记录时直接越权拒绝，不把它当作本次问题顺带修掉。

正式五文件必须保存新答案、核对来源、逐项决定、旧新引用和当前有效视图的对应；原raw留原私有存储。新JVM通过相同核验重建采用结果，JSON/Markdown/HTML从同一结构显示。没有新接受时旧图保持；有新接受时详情必须实际展示修正结论和范围，不能只改计数或状态。阅读未确认NEST就不强制收起节点；确认组成与确认展示收纳分别验收。

### 13.7 最少落点与版本控制

复用现有运行体系，不新增分析器、审阅服务或第二套执行器。核心改动为现有5个owner：

1. `OntologyRefinementMaterial`：固定问题的scoped-v2修正及定向核对合同、三段提示和统一解析；捕获实际请求，不只验证常量。
2. `OntologyConfiguredRuntime`：接现有refinement Provider/预算/私有保存，冻结纠正→核对依赖及允许采用范围；无授权时零调用。
3. `OntologyReviewedComposition`：认证真实核对任务并将准确决定接现有采用门，处理目标替代和依赖；不写业务词典。
4. `OntologyArtifactReader`：新旧合同分派、准确核对来源、独立重建当前结果。
5. `OntologyReviewedCompositionPresentation`：沿v6消费有效分项及准确替代回执，不自行补归属或猜字段。

新增正式审阅来源/替代回执改变公开合同，不能沿用第12.7节“纯资格投影不改公开形状”的假设。未来迁生产时，Publisher/Atomic及policy只承担实际必要的新schema/producer登记；先列统一版本组合再实施，不改旧v28摘要、不逐功能连续升版本。最多增加上述两个已有版本消费者，若还需扩展其他owner应先解释真实调用缺口，不开展全方位重构。当前仅补设计，未预占新运行或修改生产资源。

下一次薄实验可以仍放独立目录，但必须发送同一设计合同、准确材料和真实Luna请求；保存输入、核对、采用之间的映射，作为未来生产回归夹具。实验中的固定业务ID只用作输入数据，不能成为生产分支。模拟/回放不计作真实业务修复。

### 13.8 零模型、新阅读和完成标准

零模型可以做完：固定问题与前像、恢复完整相关正文、核物理来源/旧引文、生成操作菜单、复用已有准确接受、生成真实任务的来源收据、确定性采用/替代、保存重开与展示。**零模型不能生成缺失的归属和语义分类，也不能补造历史作者。**

本次确需未来Luna处理：两个对象当前缺失/不合格的范围判断、原混合句的分类或拆分，以及旧4处提醒指向的新修正是否成立。旧批注无需回填作者，由新核对产生新的可追溯决定。若确少源码，先定向补文；补不出时标明哪项未修，不允许模型猜生命周期。

必须分别报告：①原有正确事实守恒；②新修正是否经真实阅读生成；③独立核对是否通过；④正式采用/独立重开/图是否生效。**真实修复正例必须至少包含一项新业务结论或真实用途修正的采用，不能再仅用旧关联复现或合成正例代替。** 两个归属问题各自须有经核对的明确结论；条件必须实际落到正确操作、动作和结果栏；新审阅须准确接到这些新值。只剩候选/隔离的项目仍算未修复。

本方案通用于“设备—机构—状态”“员工—项目—参与记录”等多关联情形。反例必须覆盖：有独立ID但仍可有限组成、多普通关联不能强选唯一父、同字段不同操作不得借条件、旧无作者提醒不能授权、新核对能合法采用、不同角色同端点不消重、名称/ID/输入顺序变化后结果按映射一致。它验证程序机制通用，不宣称Luna已在其他系统完成语义识别。

### 13.9 真实两次实验的可复用结论与修订边界

实验代码仅在`experiments/scoped-semantic-two-call-20261103/`，原答及收据在对应私有workspace。纠正实发151,619B、Schema5,360B，核对实发190,863B、Schema8,848B，分别耗时54.468秒、73.813秒；不是395次或全链重开。两次都读取同一25个源码单元，经15个冻结物理源文件逐段核对；第二次只增加实际提案与有限核对合同，不递归带入前一请求。

已通过的机制：程序不预填归属；Luna提出“当前库存作为独立快照并分别关联商品、仓库”，独立核对接受后进入实验有效记录。序列号的商品关联及入库、出库、赎回、单据修改等正确分操作陈述分别采用，完整边界被拒不抹掉这些兄弟。原普通仓库关系只追加一个经核对的解释，不重复造边；5处被完整解决的旧候选/分项按准确来源位置退入历史，旧raw保持。

本次同时证伪“固定问题全部填写就能闭合”的假设：

- **仍让模型维护跨分项引用会漏接。** 3个问题位置出现5个无法解析的关系/localKey引用；不能按相似名称补映射。后继合同应把提案嵌在固定问题内，或让程序生成地址；这只简化寻址，不替模型判断业务。
- **整问题与逐叶重复投票会矛盾。** 实际出现问题ACCEPT、叶REJECT，叶拒绝优先；另有序列号整体边界因兄弟条件错引被拒。后继应只核一次原子命题及真实依赖，程序推导完成度，避免同一业务判断多处重复填写。本轮不篡改已有核对来强行闭合。
- **有完整源码仍会选错证据。** 仓库删除完整Service已在两次输入中，但一个约束引用了仅含`depot_id in`的SQL；另有一条SQL引文抄错、一条真实短句在列表与计数中出现两次而未消歧，不能统称“不连续”或“无源码”。只能拒绝对应叶，不能机械替换引文后声称已审。后继复用完整物理代码单元选取和程序取原文，仍需核语义。
- **原文的过时状态标签会误导。** 历史purpose中的“未交模型”不能代表本次实发情况；应在未来出站投影移走此类历史执行诊断，保留后台原件与真正出处，不能据标签认定正文缺失。
- **实验与生产枚举拼写必须对齐。** 现有Java门消费`actions/conditions/results`，最初实验曾用单数。实验已修正为正式复数并重新核验10个实际分项，原模型答不改写；迁入时须以真实消费者验证，不能只看网页状态。

正式迁入仍须接通真实模型核对来源认证、边界命题/分项采用、准确替代回执和五文件独立Reader。首轮10个叶正例证明旧采用内核可复用，不证明这些新实验合同已能从生产CLI读取。v6原67图几何与原业务数据未改，新分项通过对象和关联详情展示；新SVG边布局不是该轮交付。首轮当时剩余7项见原交付报告，后继实际修正见13.10，不用隔离通过冒称业务修复完成。

### 13.10 七项后继原子实验：已证实机制与实际合同

首轮剩余7项后来按准确范围另获2次授权，使用`experiments/scoped-atomic-seven-fix-20261103/`薄适配实际执行。实发纠正178,992B/Schema6,370B，核对210,416B/Schema6,485B，耗时32.621秒/28.616秒，完整源码仍为相同57,002B，没有新模型导航或395派发。

输入以首轮已采用catalog为基线，14个已采用目标只读；七个问题保原身份/前像/原答/诊断，历史purpose执行状态不再进入新请求。源码只显示一次且逐行编号；JDK安全SAX仅提供已有XML statement物理边界，其他保留冻结Reader原供单元，39个菜单项不是39次调用。

纠正合同采用`issueAnswers[issueRef].items`：`REUSE_EXISTING`只填准确itemRef；`NEW_STATEMENT`含kind、subject、已有ownerRelationRef、有限scope/text、operationUnitRef及unitRef/startLine/endLine。BOUNDARY单列boundaryDecision及相关对象，不夹在某个查询条件中。程序按真实raw位置生成atomRef并从原文回取引文，不让模型重抄或维护跨关系localKey。

核对合同仅有`atomicReviews[atomRef]`一次语义决定，以及原问题的`unansweredRequirements`覆盖缺口。后者必须引用原问题片段，只判断接受项是否仍遗漏原要求，不重复对整个问题投票。程序从接受的真实陈述、覆盖缺口及明确边界命题推导完成度；额外错误被拒且正确旧记录已覆盖原题时，不凭错误额外项把整问题重新阻断。它仍需要真实覆盖判断，不能把“所有输出都结构合法”自动认成语义完整。

实际结果为7/7原位置闭合：新增2条件/3动作、1序列号有限边界；5次引用复用4个准确既有记录。边界结论明确限定给定材料，保留独立记录与商品普通关联，不能升级为全生命周期否定组成。根边界记录保存在实验catalog的`scopedRelations.boundaryDecisions`，逐问题处置保存在`atomicRepairDispositions`；不是仅写进HTML。旧七项候选/错分项按准确来源退入历史，旧raw及既有采用不变。

模型仍在两个问题中生成同一错误额外动作，主体为当前库存却指向序列号—仓库关系；程序`SUBJECT_OUTSIDE_OWNER`与真实独立REJECT共同隔离。没有手改owner或强塞正确答案。未来可将各问题的候选owner菜单按已知主体与真实端点收窄，保留多关联可能和同样程序检查，不按名称或唯一父选关系。

1,312个保护文件守恒，原四修复、三采用、七事实、13原条件及前次14目标保持。Java叶门5/5、新进程重算、5分项鼠标点击与有限边界可见通过；原67图几何保持。新增模型来源认证及新catalog合同仍是实验，未发布到生产。迁入必须复现该合同和实际消费者，不能仅复制最终HTML或继续使用首轮跨localKey/整问题双重投票。

<a id="atomic-repair-production-migration"></a>

## 14．原子纠正机制迁入生产：详细设计与代码差异

**状态：G0—P5有限迁入已完成。** 50项直接检查、正式v29发布、新JVM独立重开及实际鼠标检查通过。输入是正式v28与四份已有真实原答，新增模型启动为0。只关闭本节限定的保存原答迁入，不开放新业务派发，不关闭原父计划及广域语义、性能待办。实物与边界见[生产交付报告](../../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)。

### 14.1 要解决什么，已经有什么

生产已接通**真实新核对来源→原子陈述→当前采用→五文件发布→新进程重建→统一出口**。原叶门正例只作为内核依据；本轮另有正式CLI发布和fresh Reader实物，不能用前者代替后者。

实际数据差异：正式v28 scoped层有1条已采用普通关联、27个分项且采用数0，没有boundaryDecisions；首轮实验累计4条关联、10个已采用分项，但当前库存的边界和旧关系解释只在实验审阅/展示数据中；最新实验累计4条关联、15个已采用分项，catalog有1个序列号边界，public投影有两个边界。32个总分项含候选，不能当作32项正确结果。

因此不得把最新`adopted-catalog.json`或HTML直接导入为正式基线。最薄路径是从**已有正式v28**出发，准确认证首轮纠正/核对原答，再认证后继原子纠正/核对原答，前向折叠两组已经发生的阅读，最后仅发布一次。只读4份已发生原答，不发4次新调用，也不恢复395历史树。首轮10分项及后继5分项都必须保住，不能只搬最后一轮。

### 14.2 实际生产接点与已落实范围

以下为本轮实际消费者；自动派发及全业务正确性不在表中扩大认定。

| 项 | 当前实现 | 验证与保留边界 |
| --- | --- | --- |
| A01 模型合同 | Material增加`prepareScopedAtomicCorrection/Review`及`parseScopedAtomic` | scripted Provider实收请求、原答捕获及封闭Schema通过；真实新派发仍未开放 |
| A02 物理菜单 | SourceMenu增加`compileAtomicUnits`，安全SAX区分完整XML statement | 重复短句可分址、越界拒绝、CRLF/Unicode及来源漂移检查通过 |
| A03 保存原答 | Composition的`projectSavedRepairs`读取两种实际pair wire | 用当时实际Schema核原答；没有导入实验最终catalog或HTML |
| A04 审阅身份 | `authenticateRepairJob`核request/raw/started/terminal/proposal及逐pair job | 核对菜单必须对应实际proposal位置和值；不同job的作者分别保存 |
| A05 寻址复用 | 第一组前向生成准确旧地址，第二组逐条比对acceptedRecords | 14条菜单接通；同名、同端点不参与配对 |
| A06 分项隔离 | 独立atom决定与覆盖缺口分别消费 | 两个错owner额外项隔离；正确复用保持，13个原问题有限闭合 |
| A07 边界解释 | 正式存`boundaryDecisions`、`explanationSupplements` | 两边界与1解释发布、重开、索引及鼠标可见；不改contentParent或强认组成 |
| A08 替代保护 | `retireExactIssue`仅替代准确未采用旧项 | 公开回执保存旧地址/摘要/出处；完整旧值仍由正式父结果与原答保全 |
| A09 历史 | `authenticateRepairHistory`核原生历史、追加前缀、同cohort及终态 | 3+1+2+2保持；没有预算写入、重置或新派发许可 |
| A10 CLI冻结 | 同一空tasks分支新增plan-v21/config-v34 | 移开启动前交接文件后仍执行及fresh成功；失败执行返回2 |
| A11 五文件 | token选择producer-v29/recipe-v3，Publisher/Reader/Canonical门统一v2 | 一次成功安装；新JVM重算并核五文件，旧v28回归保持 |
| A12 出口 | Presentation的v2索引、Markdown及v6详情读取同一结构 | 真实正文/采用状态/来源可见，21次鼠标检查通过；原67图数据不变 |

### 14.3 输入、权限与真实来源认证

新私有`ontology-scoped-relation-input-v3`消费：正式base checkpoint及SHA、sourceBasis、所选对象前像、必要源单元目录、`savedRepairPairs`、真实问题计划及保护范围。两种有限pair格式为`SAVED_SCOPED_REPAIR_PAIR_V1`和`SAVED_ATOMIC_REPAIR_PAIR_V1`；它们分别读取两轮实际wire，不能互换，也不建设首轮旧失败形状的新生成器。

实际v3根字段封闭为`schemaVersion/sourceSnapshotId/objectPreimages/sourceUnits/issueOrigins/savedRepairPairs`；正式base检查点和摘要由plan及binding绑定。`issueOrigins`只允许准确匹配正式父结果readingReceipts的旧响应，原问题地址与前像必须在其中存在。每个pair封闭为`pairId/dependsOnPairIds/format/correction/review/history`。correction和review各保存request、response、rawCapture、started、terminal的SHA与原始UTF-8 Base64；实际Schema取自当时request，不再生成一份替换历史Schema。

`history`保存原grant及必要历史文档、两个阶段各自reservation/observed/finish的原字节。历史grant的其他摘要原样保留，但不为此把旧实验HTML和最终catalog装入执行输入。输入胶囊由准确原文件机械封装，正式start将其整体冻结；执行和fresh从冻结内容恢复，不读取旧实验启动器，也不依赖原交接文件仍在。

每个pair声明pairId、dependsOnPairIds、原始问题/前像、correction与review的准确request/schema/raw/response/started/terminal引用及摘要、历史预算/授权材料和源单元映射。输入中的“已采用”“已验证”标记不具权限。新计划以`expectedReviewJobs[pairId]`显式绑定correctionRequestSha256、reviewRequestSha256、allowedIssueRefs及sourceBasis；作者逐review由匹配成功执行记录导出，不能沿用旧单个expectedReviewAuthor统一两个不同review job，也不能由模型自报签发。

认证必须核：①实际raw为COMPLETE且字节/摘要/严格JSON与response一致；②terminal确为该请求的已结束成功任务、与纠正不同job；③实际模型/档位/fast历史绑定保持；④review实际input中的proposal摘要和内容等于本pair纠正原答；⑤review的issue/atom精确属于冻结范围；⑥源单元的文件摘要/物理范围/当时发送正文分别对得上；⑦原问题前像和读取的当前值准确对应。哈希只证明内容一致，不自动证明业务正确或新授权。

start仅从准确声明的实验文件读取原字节，按旧transport方式封入新的私有input/frozen并绑定摘要；execute和fresh Reader从不可变私有引用取得这些字节，不依赖实验目录仍在原位置，也不运行实验脚本或加载workspace class。历史launcher/codexHome只是私有出处字段，绝不执行。正式源码仍由同源冻结Reader重开；新的私有胶囊大小与模型可见上下文分别计量，不能混为一个MB值。

本轮是受控计划选择**已发生核对**作为采用来源，不把旧userAuthorization文本当新的派发许可；`newModelStarts=0`、tasks=[]。若缺准确来源或角色范围，G0报告具体断点，不能由Agent手写accepted补过门。模型审阅原结论必须保持，不将REJECT改为ACCEPT。

预算只认证留存证据，不预占/observe/finish，不重新seed。现有`verifyCompletedOntologyReadingRecordStart`专用于native logicalKey，实验追加保留使用requestKey作为logicalKey，不能误用前者验证补读后失败再放宽规则。沿既有保存历史认证扩有限格式，留存同cohort、真实请求键、前后计数和终态；缺外部独立授权证明应保留原限定状态，不冒称密码学签名或新的调用授权。PrivateModelJobResultStore本轮不改。

### 14.4 前向重建及准确引用

新有限工厂`openScopedRepairs(reader,baseRun,baseOutput,input,sources,expectedReviewJobs,expectedBaseSha)`调用私有`projectSavedRepairs`，从已认证正式base构造内部VerifiedScopedRelations；旧openScopedRelations及单作者合同保留。pair按显式依赖排序，不按文件名/时间或业务名排序，不为解决后继复用先安装一个中间publication。反序数组在依赖相同时应得到同一结果；缺依赖/环拒绝。

第一种adapter严格复现首轮：实际关系/分项及issueTargets映射、逐target与逐issue核对分别读取；被拒叶优先、不补错localKey、不接受孤立未绑定目标。由真实同意的有限命题恢复当前库存边界和旧关系解释，保持原阶段的失败与隔离。随后第二种adapter按问题内陈述、一次原子核对及覆盖缺口处理后继；不能拿后继成功反填首轮原决定。

地址由版本化来源位置生成。采用的最低身份为`(requestSha,responseSha,pointer,rawValueSha)`，不得用名称；首轮旧生成地址需按其实际算法和源位置可重算。后继原request里的acceptedRecords作为待核菜单，必须逐条和前向已采用内容及原来源相符。允许程序登记**有准确来源见证的历史地址别名**，不强行重命名所有旧记录，不用实验final catalog回填别名；未知/一对多/同址异值拒绝。

新atomRef由实际纠正原答身份＋准确items位置生成。`REUSE_EXISTING`只增加本问题引用和本次使用核对收据，不复制业务事实、不改旧作者/状态。`NEW_STATEMENT`核subject属于准确owner关系端点、具体操作及源范围；BOUNDARY独立核其subject/scope，不要求唯一父，不因旁边查询错引拒绝。起止行经有限codeUnit→冻结源物理范围映射取回；跨单元、拼接、空范围或漂移拒绝。保留rawValueSha与取文后规范payloadSha两种摘要，不能拿原raw值摘要核新增quote字段后的对象。

两份历史wire对文本issue前像使用原始UTF-8摘要，对对象/数组使用规范JSON摘要；有限adapter按其实际约定核验。普通canonical-value合同不因此放宽。独立核对输入的targetMenu/atoms还须逐位置、原始值及摘要对应实际proposal；有同一proposal文件，不代表附带的分项目录也一定正确。

对每个问题，正确接受项＋核对者明确的覆盖缺口共同决定完成度。核对缺口须来自该原问题片段；结构合法、没有输出或空数组不能冒称NO_LINK/完成。被拒额外项不进入有效结果；若它是原题必要内容的唯一承载，仍未完成。程序不凭中文关键词判断业务覆盖。

### 14.5 正式保存内容和结果保持

v2 scoped view保留旧adoptedItems/facets等桶，增加有限`boundaryDecisions`、`explanationSupplements`、`repairDispositions`、`replacementReceipts`及`modelReviewReceipts`。前两者保存实际语义结论，后三者保存采用来由/原题覆盖/旧新映射；不建设全局事实台账。既有原body、作者、来源、状态不改，原raw私有保存。

两个边界都应落正式catalog：首轮当前库存边界原仅在实验audit/public，后继序列号边界已在实验catalog。生产不能只搬后一个，也不能从public文字造前一个；须从首轮真实问题和核对恢复其明确接受。旧关系解释单列补充，不覆盖原正确普通关联。有限独立状态结论不成为“全生命周期绝不组成”。

具名替代只指向准确旧候选/错分类和实际新值/复用；旧原件进历史。不同角色、操作、条件、调出/调入及计算输入不合并。原四修复、三采用、七事实、13原条件、23增量/36见证、原有序路径/公式和67图非目标值保持；WITHHELD及全局语义状态不自动升级。首轮原14有效目标保持，后继新增不得反过来覆盖。

替代回执的公开部分只存`oldItemRef/oldPayloadSha256/sourcePositions`及准确问题引用。完整旧值仍由不可变正式父结果与原答保全，不能在公开catalog中另放`originalRecord`私有容器。首次正式执行已由原安全门拒绝这一错误，随后以真实Publisher安全门补直接反例；未删除禁用字段规则，也未换字段名绕过检查。

五文件同一生成器承担：catalog保存语义及处置；coverage分开本次新增调用0、历史4次已保存调用、各问题/原子状态和继承范围；log保存采用和替代事件；source-map含所有新/旧来源及取文见证、真实审阅关联；admission继续WITHHELD。源map/日志不公开本机路径、codexHome、完整request/raw或历史授权文本。公开目录只能保已允许的必要引文和出处，不递归放入私有prepared包。

### 14.6 最少生产位置与版本组合

限定8个现有Java owner：`OntologyRefinementMaterial`、`OntologyRefinementSourceMenu`、`OntologyReviewedComposition`、`OntologyConfiguredRuntime`、`OntologyCatalogPublisher`、`OntologyArtifactReader`、`AtomicCanonicalPublicationEngine`、`OntologyReviewedCompositionPresentation`。仅在这些owner增有限方法/版本分派，不另建运行框架。SourceMenu新增只为物理位置菜单，不承担业务判断。Provider、BusinessRefiner、预算Store、四kind、公共Agent/CLI地址及三份历史绑定outer/旧v6模板不改。

实际采用一次组合：plan-v21/config-v34，input-v3/binding-v2/recipe-v3/view-v2，producer-v29及`ontology-scoped-relation-{catalog,coverage,log,source-map,admission}-v2`，新增policy资源output-policy-v28。v20/v33、input-v1/v2、recipe-v1/v2、producer-v28及旧policy字节保留，不能修改旧常量让旧请求默默跑新算法。G0已查重并冻结整组，不能只改某个消费者或追改旧合同。

plan-v21用expectedReviewJobs替代该分支的单作者字段；binding-v2绑定input/base/derivedView、issuePlan、准确review bundle及来源投影摘要，同时保存对应的真实job引用和newModelStarts=0。不同pair保各自作者，旧accepted记录保旧作者。Publisher由Verified token取得实际producer/recipe版本；不能直接把SCOPED_PRODUCER_VERSION常量从28改29使旧调用错误升版。

新原子材料/回答沿实验实际`scoped-atomic-correction-material/response-v1`及`scoped-atomic-review-response-v1`读取，不重写旧response版本；正式新准备器使用共同＋纠正/核对＋输出三段新资源，$defs共享。三段拆分会产生新的请求指纹，不把旧回答当新请求精确缓存。真实旧请求按实际原Schema认证，不能用重生成Schema覆盖历史版本。

新准备器的模型可见根字段封闭为schemaVersion、sourceBasis、objects、issues、acceptedRecords、sourceUnits、codeUnits、protection；核对另含actualProposal、proposalSha256、atoms，并核实际提案摘要。任意privatePreparedPacket等额外根字段拒绝，不能把私有执行包递归传给模型。此处仅经scripted Provider验证，未生成新的真实服务调用。逐问题owner菜单进一步缩小只影响未来新派发，已保存四原答不能追改；当前准确关系枚举、subject端点检查及坏owner隔离均保留。

本轮正式执行仅ADOPT_SAVED_READINGS，model任务列表为空。材料准备/解析可经scripted Provider验证发送形状，但这不表示生产已开放新的真实原子纠正派发；未来新业务启动必须沿既有受限授权/预算另行接线和授权，不在本最薄迁入中修改调度器。

### 14.7 展示、性能和正式验收

JSON、Markdown和HTML从同一正式scoped view读取新边界、分项、解释和处置，index可按准确地址查到它们。v2详情显示originalClaim.text及真实采用状态；旧“新增尚未采用”的固定文案不能盖住ADOPTED。仅对确切被替代的旧候选显示历史，正确旧记录和出处仍可打开。旧v1输出及v6布局/六类箭头/原67图几何保持；不以少画节点证明归属正确。

第二层只读正式紧凑base、两组相关原答及所需源码；不恢复395/2314 manifest、不运行JDT或源码分析、不运行客户工程。同一准备/执行内复用已认证绑定和相同源文本，不逐atom重开base；新进程仍重新认证。若旧base Reader本身必须检查其前置链，保持其原检查并单独计量，不能宣称正常旧链恢复恒为0，也不能通过少验源换速度。本轮不扩展全局缓存/存储/性能重构。

验证先G0来源/历史/地址可重建，再直接反例→最小实现→GREEN，只跑直接相关测试；正式数据正常最多3个Java进程：prepare、execute+发布、fresh artifact+HTML。若现CLI导出确需第4进程，先列用途并单列，不逐记录反复重开。没有新增模型，意外Provider访问立即失败；账本原件和计数逐字节不变。

正式验收按**业务逻辑＋准确来源**比较，不强求新元数据或程序地址文本逐字相等：3新增关联、15新采用分项、1旧解释补充、2有限边界、13原问题终态均须从实际4原答推导；这些是回归夹具数，不是框架常数。原实验最终HTML仅为验收参考，不是输入。后继两条错owner必须继续隔离，正确旧复用及所有非目标结果不丢。

本轮50项直接检查通过；ArtifactContract小夹具仍只证明文件合同，Runtime单测仍只证明入口规则。正式证据另来自CLI start→执行发布→新JVM artifact导出：producer-v29、五文件v2、两个边界、15分项和解释均可恢复。启动后暂时移开交接文件，execute与fresh仍成功；JFR中该文件只在start读取，后两步为0，两轮实验目录在三个阶段均未读取。实际鼠标核对两个边界、全部15采用分项、旧解释及唯一SQL出处；不是键盘代替点击，也不是全图语义重审。

正常三阶段分别约37.09/40.49/43.31秒，峰值RSS为1.09/1.35/1.49GB（十进制、2G堆、带JFR）。新胶囊1,901,001B不等于模型上下文；本轮没有模型请求。JFR累计Java FileRead每阶段约3.71GB，源于旧Reader认证上游链，仍读209.55MB旧catalog四遍、76.46MB旧catalog八遍等。没有删除来源核验来压数字；精确恢复方法调用数未埋点，不能用分块readEvents冒充。该性能遗留单列backlog，不称正常旧链恢复为0。

全仓testCompile仍受无关`EntryCodeCollectorTest`现存编译错误阻断；本轮正式生产由Maven/Java17编译，相关测试定向编译到target/test-classes后通过Surefire运行。未运行全仓测试，未修改该技术模块。三个历史绑定outer的正式class摘要保持。完整证据见[交付报告](../../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)与[计划](../../plans/evidence-ontology-atomic-repair-production-migration.md)。

<a id="live-second-layer-production"></a>

## 15．正常生产的第二层新阅读闭环（有限工程与真实验收通过）

### 15.1 目的、现状与方案取舍

目的：生产从**已发布第一版本体、当前有效派生决定、所选记录及必要出处**出发，完成新的业务阅读；缺依据时选取同源正文，针对真实问题最多纠正三轮，另一次独立请求核对结论，最后分项采用、发布和展示。输入范围是已有语义记录，不是重新派发395个第一层任务，也不是恢复2314任务图。

实施前已有两条不同通路（下表记录缺口来源，不是最新闭环状态）：

| 通路 | 实际代码和验证 | 尚缺的接点 |
| --- | --- | --- |
| 旧BUILD/PATCH及当前关系纠正 | `PersistedOntologyRunExecutor`→`OntologyBusinessRefiner`真实Provider；当前关系`newRequest`和`adoptSavedPatch`已有真实CLI正例 | 需要预先给定任务/策略；不自动形成任意业务问题的完整修复流程，当前编辑合同也没有覆盖所有类别 |
| v29原子机制 | Material可准备纠正/核对；Composition可认证两种保存pair并采用；正式发布、fresh及HTML已通过 | plan-v21只允许空tasks的ADOPT_SAVED_READINGS；新准备器没有正式派发消费者；采用器读取实验收据，不能直接认证普通Refiner新日志 |

“已迁入”只指第14节有据的保存原答消费。新设计不能只把模式名改成LIVE，也不能将核对伪装成旧BUILD或把实验收据补字段冒充正式日志。

选择：**在现有执行体系内增加有限的新阅读协议分支**，继续复用任务池、Provider、原答Store、共享预算、稳定目标三次账本和五文件发布。相比继续由实验脚本调用后导入，这样真实请求及采用具有同一正式来源；相比全面重写四kind、全部十类原生合同和历史Store，这样修改集中在第二层交接处。新增方法和内部record可以落在现有owner，不新建调度器、分析器、授权服务或第二套存储。

本节有限实施与真实门已通过：v35/v30字段纵向取得CORRECT/CHECK及READ/CHECK四份新答；完整v36/v31分支取得两组READ/CHECK四份新答，随后同一规则的真实错引用最后两次READ/CHECK纠正。三次均正式发布、新JVM认证、导出及鼠标检查。五类有限陈述、准确语义闭包、逐问题处置及当前视图后继均有直接测试；其余类型没有新增真实语义样本，不能据此宣称全部本体正确。累计10/10启动已用完；本次没有真实缺文触发，补文0，真实补文门未实跑。非目标业务、67图、四修复、三采用、七事实及旧原件保持，工程与全范围正确分别判定。

### 15.2 输入、范围与保留内容

正式计划引用：①第一层语义publication/检查点；②当前有效业务视图检查点（本样本从v29承接）；③所选用途或准确recordRef；④现有采用/隔离及历史来源；⑤允许修订的有限面向、保护引用和物理启动预算。不得让操作者填写预期父对象、正确关系、公式答案或虚构source receipt。

程序从第一层目录和已有引用取得具体对象定义、身份、属性、关系、规则、量/指标和维度；只沿选中记录真实的端点、归属、公式输入及已有决定补齐语义依赖。使用准确已审映射；没有映射不能按名称、共表、外键或图位置猜对应。循环引用用已访问集合截断重复读取，不沿全局技术邻居扩范围。范围及新增依赖原因在调用前冻结，数据源始终为同一冻结版本。

第一层事实、旧模型主张、当前已采用结论分别提供。已有正确结果不是要求模型照抄的答案；新提案也没有覆盖旧已采用内容的权限。保护集合至少包括四条修复、三对采用、七条原组成事实及准确来源；这些是当前夹具的引用清单，不是框架常量。

第二层的修订是**派生决定**：原始回答及第一版本体不变，程序将被接受的新决定投影到当前业务视图。公开精简投影不能补造丢失的原生字段；需要完整原生PATCH时仍走既有当前记录认证合同。新分支不全面扩写该旧合同，不把派生说明修订冒充完整原生记录替换。

来源不齐、跨版本、同址异值、保护范围或稳定历史无法对应时，G0返回准确断点并停止受影响目标；不是继续恢复更多历史或让Agent手工补前像。第一层已有所有原答仍留原Store，模型不读全量raw。

### 15.3 有限流程及各步输入输出

| 阶段 | 输入 | 程序职责 | 模型职责 | 输出及下一消费者 |
| --- | --- | --- | --- | --- |
| 范围准备 | 第一版本体、当前视图、选择范围、来源/历史 | 签发准确记录菜单、允许面向、来源菜单、预算绑定；同次基线核验一次 | 无 | 内部VerifiedLiveScope；Material/Loop消费 |
| 业务阅读READ | 选中完整语义定义、当前接受项、业务问题和必要原文 | 构造真实请求、校验固定问题回应与引用、保存raw | 核对职责、身份、归属、关系和口径，引用正确已有事实或提出有限修订；指出具体缺文 | 候选陈述/问题/补文请求；取文或独立核对消费 |
| 定向补文 | NEEDS_SOURCE及可选的同源材料菜单 | 用已有Frozen Reader取指定方法/SQL/前端单元及已声明依赖，核摘要/范围；重复正文一次 | 若已有菜单不足，准确说明缺哪项依据，不猜路径或业务答案 | SupplementReceipt及新材料；纠正/核对消费，无单独导航调用 |
| 独立核对CHECK | 本次真实提案、准确问题、同源材料及允许旧事实 | 从真实raw位置生成atomRef；核来源及提案摘要，不让模型维护全局编号表 | 一次逐陈述接受/拒绝/缺证，核业务含义与范围；另列原问题剩余缺口 | 核对原答和分项决定；采用或下一轮纠正消费 |
| 局部纠正CORRECT | 未通过陈述、明确错误、当前前像、锁定正确项及补文 | 核稳定目标剩余额度；只派发允许面向，保留正确兄弟；再做独立CHECK | 最小修订或准确复用，不能重写未授权内容 | 新候选及核对，最多三轮；有效项进入采用 |
| 采用及输出 | 新真实回答、CHECK、完整来源/权限 | 有据分项采用，局部拒绝；一次累计发布；新进程重算并导出 | 无展示调用 | 同一结构的正式目录、JSON/Markdown及v6模板HTML |

READ首答可以直接通过CHECK采用，不强制再纠正。局部问题不阻断独立正确结果。确有共享来源漂移、权限或预算身份冲突时停止相应范围；未知STARTED不重发，不另起run消除它。

### 15.4 阅读合同：固定问题、有限修订，避免重建本体台账

首版READ沿现有scoped材料/响应新增v2，不重定义整套十类原生记录。输入增加准确`records`、`questions`、`acceptedRecords`、`allowedChanges`及物理代码单元；问题按真实业务用途和未决面向生成，不为每个变量、字段位置或文件创建阅读义务。

每个问题恰有一项回应：`RETAIN / PROPOSE / NEEDS_SOURCE / UNRESOLVED`。引用已有记录或在问题内给有限陈述；空关系数组或全部Schema合法不能证明问题已解决。各类别至少能得到保留、具名问题或明确缺口，不能因为本轮不支持某类自动修改就悄悄遗漏。

允许的有限陈述复用既有类型结构：

| 陈述 | 必须表达的语义 | 程序边界 |
| --- | --- | --- |
| 对象边界/组成 | 具体对象、独立身份、部分—整体主张及适用范围、依据强度 | 不强制唯一父；缺组成证据只标未建立，不自动断言永不组成 |
| 关系及分项 | 双方、字段引用方向/业务推进方向、连接字段、操作、条件、动作、结果 | 普通关联不升级外键/唯一性；同端点不同角色保留；缺项分别说明 |
| 属性/维度归属及说明 | 现有记录准确引用、具体归属、适用用途及有据解释 | 不新增独立业务对象冒充明细；只允许冻结白名单中的有限字段，不能任意JSON Patch |
| 基础量/指标解释 | 原量/指标引用、来源、过滤、粒度、单位/币种及比较边界 | 原公式/操作数/顺序保持；缺转换或币种依据不能声称可比，公式结构改动先保候选，不借说明修改放行 |
| 展示建议 | 已有对象/事实引用、RELATED_PANEL/SEPARATE/NEST及理由 | 普通查看入口不成为父；NEST须有同范围准确采用组成，不能以少画框代替判断 |

新增READ的有限字段修订逐类复用现有记录定义和Overlay操作；只有能明确核前像、权限、来源和依赖的字段才允许采用。新业务对象、任意新公式结构、全局SAME/ISOLATE、完整生命周期/算法证明超出首版自动采用范围，保存准确候选及原因，不丢原结果，也不假称功能完成。

CORRECT沿已有问题内嵌陈述/REUSE设计增v2，补明确allowedChanges和NEEDS_SOURCE引用；CHECK沿已有一次原子表决增v2，绑定实际proposal、来源目录和问题覆盖。属性/维度/量等目标通过准确recordRef及有类型的有限修订表达，不能把它们塞进五种旧陈述kind后靠中文猜类型。

所有新Schema由同一Java合同产生，发送、解析、保存、Reader共用。仅对本次所选字段生成必要分支，`$defs`共享菜单/字段结构；不逐问题复制完整Schema，不回到147KB重复嵌套合同或数字数组台账。旧v1和真实旧回答保持原版本。

新v2的最小字段交接固定如下，实施不能只凭提示词补字段：

| 载荷 | 固定的重要字段 |
| --- | --- |
| READ模型输入 | `schemaVersion/taskRef/scopeRef/sourceBasis/records/questions/acceptedRecords/allowedChanges/sourceUnits/codeUnits/sourceMenu`；records每条含准确recordRef、category及完整所选定义，正文在sourceUnits只出现一次。questions绑定targetRefs、requestedFacets及已知operationRefs；sourceMenu只列可追加且未读的同源单元 |
| CORRECT模型输入 | 上述所需上下文＋`priorProposal/errors/lockedRecordRefs`；只保目标有关的真实原答片段和错误，正确兄弟不重复生成；没有必要不附前一请求全文 |
| CHECK模型输入 | 上述所需上下文＋`actualProposal/atoms`；atoms是程序从该原答准确位置签发的地址及原值，不由操作者填写。proposal摘要和真实job身份留私有sourceMap，不要求模型维护 |
| READ/CORRECT输出 | `schemaVersion/taskRef/questionAnswers`；questionAnswers按固定问题精确覆盖，每项含outcome、items及missingSources。item为准确复用或问题内的新有限陈述，不再让跨问题localKey承担归属 |
| CHECK输出 | `schemaVersion/atomicReviews/unansweredRequirements`；atomicReviews精确覆盖待核atom，每项decision、reason及代码范围；unansweredRequirements按原问题列仍缺的准确片段，不再重复投整问题接受票 |

新有限陈述由判别字段约束为对象边界、关系事实、关系分项、现有记录字段修订或展示建议。`RECORD_FIELD`只允许冻结菜单中现有recordRef＋field枚举＋与该字段匹配的值类型；属性/维度归属为准确对象引用，说明为文本，不允许任意路径、任意JSON或修改id/source。它经程序编译为已有有限Overlay操作，不让模型直接签发程序采用指令。

必须区分“受支持业务事实”和“证据边界”：`NOT_ESTABLISHED`只能增加有限缺口/限制，不生成全局“不组成”“无关系”“无唯一约束”的相反事实。具体否定命题若要采用，须独立给适用范围及能支持否定的依据并通过CHECK；不是只给字段声明或一句“没看到”。关系、身份和属性的原证据一起保存，不能因为一个对象有独立id自动作出归属决定。

### 15.5 提示词与真实上下文

资源采用“共同段＋当前阶段段＋输出段”，在新`scoped-live-v1`目录保留五份资源；下文是职责框架，不是业务预设答案。

```text
共同：你基于第一版本体和固定业务范围核对业务；旧模型文字是主张，已接受事实和待审候选分开。
用实际用途、身份及行为区分具体对象。明细、状态、独立身份、业务归属和查看入口分别说明。
关系要给具体双方、字段机制、方向、操作、条件、动作和结果；多关联不要求全局唯一父。
无法知道运行时具体实例，不阻断类型与关系识别；源码只证明有字段时，不升级为组成、全局唯一或物理当前位置。
缺依据不等于相反事实成立。只引用给定记录及代码单元/范围，不自造源码、对象或审阅决定。

READ：逐固定业务问题回答保留、有限提案、缺文或未决。具体对象贯穿属性、关系、规则、量和指标。
数量/金额、基准/累计/本次、整单/明细及查询/保存/撤销分别核对；仅解释依据支持的口径。

CORRECT：输入给出准确错误、目标、允许面向和正确兄弟。只修目标；正确内容用准确引用复用。
需要补文时选择允许菜单项并说明要核对哪一命题；不得将别的对象或操作的依据借到本题。

CHECK：这是独立请求，不能因提案自称正确或引文存在就接受。
逐陈述核对象、归属、操作、条件、数量角色和证据强度；相同问题只表决一次。
再指出接受项仍未覆盖的原问题片段；错误额外项不能无故否定已经正确的独立复用。

输出：按封闭Schema和固定问题/陈述菜单填写。程序生成地址、回取连续原文，不要求重抄引文或维护全局事实编号。
缺文和未支持修改明确保留；没有真实答案不得填写成NO_LINK或成功。
```

模型只收到选中语义、必要同源完整源码、当前候选和准确错误，不收到私有plan/raw/hash/运行目录/过时状态台账。CHECK包含本次实际提案一次，不递归塞入READ请求全文；正确原事实按选中范围完整提供，不能只有摘要。需要的Java实现、XML动态条件及前端业务事件不因减量截断。

分别计量语义、源码、组织信息、提示、Schema、提案/反馈、完整实际请求和回答的MB/字符数。遵守现有已核Provider入口和配置限额，不以历史max_output_tokens错误自动认定源码过大，也不静默截断、换模型或扩大窗口。超限先报告具体分项；在首次冻结前可按独立业务问题拆范围并重算预算，不能执行中拆出无限任务。

#### 已有结论复核的程序定位规则

[程序定位已有依据详细设计](program-located-existing-claim-review.md)细化已有定义／关系复核：优先复用已认证位置或在本任务来源内恢复旧原句，完整出处见证留程序侧，模型不重新填写同一批文件／行号。新显式`existing-claims-with-program-located-evidence`契约限定问题、当前值和作用范围，READ与盲CHECK看同一材料；它只保存有限意见回执，不自动升级整记录或业务采用。

该方法已有[六组真实实验](../../reviews/procurement-program-located-review-experiment-20261111.md)，其四类有限接线、17项直接检查及隔离正式发布/独立重开已经通过，见[交付](../../reviews/program-located-existing-claim-production-delivery-20261111.md)。这不覆盖后继新协议：原错端点盲核对失败、程序直接端点表示及定义交付分离方法验证各有原件，不相互覆盖。旧新提案及CORRECT仍核真实提案/后像，不因盲复核改变，业务值/原答/准入保持。

**第二层材料准备的后继生产约束。** [定义交付、程序回取与业务未知](definition-delivery-and-business-unknowns-design.md)是新输入/回答及准备顺序的唯一规范：从首版结果和有效决定取本题准确引用，已有获准同版本定义先由程序局部回取，再构造实际交付索引/真实缺口菜单；模型不回填位置/状态，只选菜单并判断业务。业务未知不自动变补文或采用前置，材料在场不强制语义支持。新协议/快路已完成四类生产接线、四次真实Luna限定正反例及正式发布/新JVM重开，复核意见NOT_APPLIED，未纠正原错误；读取、恢复按显式选择重算，不改旧Schema/提示或以研究桥接冒称发布。生产接点和验收见该文第13节；此文不另建一套规则。

### 15.6 正式调用交接：一套执行器、两种历史格式严格分派

新增语义阶段使用明确taskKind：`ONTOLOGY_SCOPED_READ / ONTOLOGY_SCOPED_CORRECTION / ONTOLOGY_SCOPED_CHECK`。由`OntologyBusinessRefiner`增加有限新协议入口，复用原`BoundedModelJobExecutor`、Provider binding、call/raw捕获、journal和预算原语；不伪造BUILD/PATCH以穿过旧校验，也不调用实验ThinModelCall。

当前Refiner的`execution()`硬限BUILD/PATCH且要求旧`refinementTask`；这是必须改的实际接点。新入口按新冻结协议核`scopedReadingTask`、scope、stage、模型、输入/Schema/源目录摘要和真实前置，旧入口仍严格原行为。started、request、raw、outcome继续由正式Store保存，保留原答在规范化之前。阶段用途与具体模型配置分别记录。

Composition新增native读取认证，不把正式`ontology-refinement-started-v1`改成实验`ontology-thin-model-call-started-v1`。新proof从实际journal及运行配置认证request/input/schema/raw/outcome、Provider运行身份、共享预算和终态；CHECK还核其实际输入的proposal/atoms等于前一真实回答，且是另一个结束成功的调用。相同Luna可做独立核对，但不能声称是模型多样性或第二家服务证明。

旧实验pair适配只读保留。新调用不能要求开发者补一份expectedReviewAuthor或手工转换收据才能采用；核对来源由程序从准确前置关系和实际job收据导出，不能接受模型自签“已审”。后继问题菜单和acceptedRecords由当前准确采用记录机械产生，不导入最终实验HTML或人工预写业务后像。

### 15.7 定向补文与最多三轮纠正

补文请求至少绑定question/statement/record、operation及已签sourceMenu项。程序从同一冻结Reader取得实际正文，复用`compileAtomicUnits`及连续范围校验，登记物理出处、补前/补后材料摘要和缺口结果。菜单可沿已保存导航事实定向补方法、SQL或前端依赖；没有可核导航不能让模型随意读本机路径，也不启动新的JDT/全仓搜索链。

取文是程序读源码，不单独增加导航模型调用。补到的材料随下一次必要CORRECT或CHECK发送；如果原先只是缺源码，不要求重做所有已通过业务判断。必需正文仍取不到时为NEEDS_SOURCE，不将空值、格式合法或“已尝试”写成完成。不能为了验证补读而故意删除已知必需材料。

三轮按**同一稳定纠正目标的物理启动**累计，沿既有原始记录锚及受支持面向身份定位；不能用当前修改后SHA、新问题措辞、run、stage、Schema或临时atomRef重新签三次。已有三次和追加历史全部保留；无法准确对应旧额度的目标不得启动，旧3+1+2+2不会变成新native三次池。

READ、CHECK和CORRECT全部计入同一现有共享总预算；另只有纠正型启动占用该目标的三次槽。已经识别的同一错误再以READ名义补读，仍应按纠正型启动计槽，不能换stage绕过。失败且已物理启动占额度；只有调用前明确未启动的拒绝按现有规则处理。未知STARTED保留，不自动续发。

start、材料准备、额度查询、普通inspect和adopt已有合法候选不占新物理启动或纠正槽；真实调用前才沿原Store的启动边界预占并观测实际状态。预占后失败或终态未知仍按原记录处理，不能用新分支“清理占位”换取重试。

每个候选最多一次独立CHECK；审核格式失败不代表提案业务错误，不自动采用、不无界重试审核。其真实诊断保留；有明确下一轮纠正任务、剩余额度及预算才继续。三轮耗尽后保留准确已接受项和具体未决，不把“执行结束”写成“全正确”。

新读取/核对需冻结物理启动上限。并发沿已配Provider/账户限额及共享budget，建议初验最多6，合法且稳定时不超过既有8上限；同一目标的依赖阶段串行，独立范围才并行。没有另一个重试池。

### 15.8 分项采用、保存与重开

采用需同时满足：准确前像/来源、计划允许面向、结构/引用/物理范围检查、独立CHECK接受、真实依赖闭合、覆盖结论及正确兄弟保护。源码合法不是语义接受，模型接受也不免除机械错误。一个额外错owner只隔离自身；若它恰是必要业务结论的唯一承载，该问题仍未完成。

新决定通过Composition的verified token进入有限Overlay操作：普通关系/分项、限定对象边界、说明及准确归属等。字段引用和业务推进方向独立；查询、保存、删除、撤销按操作保存；有序路径、公式及重复操作数不排序。新全局SAME、任意对象替换、跨币种换算或完整算法证明不通过该入口自动生效。

已有原答及接受决定不追改。具名新修订以原始记录锚、当前前像及受允许面向保存；只对确切被替代的视图片段生成替代回执，不删除旧raw。NEST或图边改接另须准确已采用组成/显示决定；身份判断通过不等于允许把所有连线改到父对象。

同次流程完成后一次发布累计结果，局部失败也有真实处置；新JVM由native原答/核对/采用及同源出处重新认证并重建，不信保存的ADOPTED标记，也不再调用模型。JSON、Markdown和v6模板HTML消费同一结构；候选/隔离/历史、局部接受及整体WITHHELD分别显示。

### 15.9 拟增Interface与最小代码范围

以下是**拟新增**接点，名字表达职责；实施先由G0确认参数能由真实数据取得，不是已有函数声明。

| 现有owner | 拟增/扩展Interface | 输入→输出及约束 |
| --- | --- | --- |
| OntologyArtifactReader | `openLiveSecondLayerScope(...) → VerifiedLiveScope` | 正式第一层/当前检查点和准确选择→同源语义、当前前像/采用、历史及受限出处；内部token不可外部自造 |
| OntologyRefinementExecutionContext | `scopedLiveReading(...)` | 已验证scope/计划/预算→有限执行上下文；不复制整库 |
| OntologyRefinementMaterial | `prepareScopedReadV2 / prepareScopedCorrectionV2 / prepareScopedCheckV2 / parseScopedLive` | 阶段材料→真实PreparedRead/新响应；同合同分派，不混读旧版本 |
| OntologyRefinementSourceMenu | `resolveScopedSupplement(...)`，复用`compileAtomicUnits` | 已签菜单/选择→同源正文与补文回执；不做业务判定 |
| OntologyBusinessRefiner | `executeScopedReadings(...)` | 有界PreparedRead/原预算/attempt身份→正式ReadingResult及实际启动数，复用同一call/store |
| OntologyRecordCorrectionLoop | `executeScopedReading(...) → ScopedReadingOutcome` | scope、READ/未决任务、Refiner及原预算→有界READ/CHECK/CORRECT过程、有效项及未决；不另建运行框架 |
| OntologyReviewedComposition | `openNativeScopedReadings(...)` | 准确原答/journal/核对/源/权限→verified候选和采用；旧pair工厂不变 |
| OntologyRefinementOverlay | 有限native reviewed操作接点 | verified分项→派生修订/准确替代；不直接采用模型自报指令 |
| Runtime / PersistedOntologyRunExecutor | live分支准备/冻结/执行/查询 | 同一CLI→同一执行器；Runtime只接线，不复制模型loop |
| Publisher / Reader / Atomic / Presentation | live结果版本分派 | 五文件发布→fresh重建→统一详情；不改旧模板/历史类 |

预计涉及上述13个已有Java owner；不新增顶层运行类。`PrivateModelJobResultStore`、`BoundedModelJobExecutor`、Provider适配器、当前记录专用认证链、三份历史绑定outer及旧模板先不修改。若真实数据要求越过此边界，列明具体缺口并收窄支持，不顺手全面重构。

### 15.10 版本、CLI、Skill与正常运行

拟使用一组未占用的新版本：plan-v22/config-v35、producer-v30、live input-v1、scoped binding-v3/recipe-v4/view-v3及原五文件scoped schema-v3，新增output-policy-v29。READ材料/响应v2、CORRECT材料/响应v2、CHECK材料/响应v2和`scoped-live-v1`资源。实施G0再核占用；新格式不塞进v29旧载荷，旧配置/摘要/资源保持。

plan-v22使用`mode=READ_REVIEW_ADOPT`，绑定semanticHandoffCheckpoint、baseViewCheckpoint、准确范围、允许变更、问题范围、保护清单、模型及预算；它不是空tasks旧分支。任务和准确job键由程序从冻结内容产生，操作者不填写未来回答SHA。新增核对前置在取得真实提案后确定，和实际发送内容一同保存；不能假称start已知道未来response摘要。

复用唯一CLI的start/execute-step/inspect/artifact及refinement目标。一个execute进程顺序完成同一目标的阅读/核对/纠正，独立范围走现有并发；不按每条记录另起大Java。运行中先读已存状态和job引用，查询不重新准备全套证据。失败可区分来源、预算、结构、语义未决与发布错误；新执行失败沿现有非零退出约定。

更广范围使用独立的plan-v23/config-v36、scope-v2及scoped-live-v2，发布producer-v31、五个v4文件与output-policy-v30；既有v22/v35及v30制品保持原协议。每个范围从认证的当前目录按显式类型引用有限扩展所有者、关系端点和公式输入，记录扩展原因并去重，不沿对象的全部属性或反向关系扇出；依赖缺失记为本范围未决，不阻断独立范围。已有接受关系只有在认证记录中明确给出partRef/wholeRef时才保留这两个角色，不能从旧关系推断。每范围最多一个可编辑目标，非字段权限也计入；其余闭包记录只提供上下文。非字段目标只有原件、稳定身份和已登记历史能够单独认证时才可编辑，存在重叠或无法判定的目标单独阻断。续接v34、v35或v36父产物仍沿冻结来源与既有共享预算验证，不能重置历史额度；线性续接的首次验证十次上限还要扣除已认证前代实际启动标记，不确定启动也保守计入。

流程控制失败时，私有日志保存绑定运行和计划摘要的有限原因码；公开摘要只显示`SCOPED_LIVE_CONTROL_FAILURE`，不暴露异常、路径或环境信息。没有执行报告时，实际启动数和任务数保持未知；已有执行报告仍提供其已认证计数。

Skill读取真实JSON：所选范围/本次阶段、实际调用及预算、已接受/候选/缺证/未支持、失败原因和准确下一步引用；不能把“有文件”当作采用，也不能自行手填source proof。正常运行只需选择已有范围及合法预算，不要求每次再运行实验脚本或开发者转换四份原答。

### 15.11 读量、内存和容量边界

范围准备只提取选中语义及必要出处，正确结果按引用复用。单进程内传已核绑定；模型阶段只保当前候选和必要材料，其余原答留原Store。CHECK不内嵌前一请求；新派发不为核一个atom恢复整库。新进程仍核来源，不删除祖先认证来制造性能收益。

v29实测的旧Reader约3.71GB累计FileRead/1.49GB峰值RSS是遗留，不由本设计自动消失；不得说“第二层改为读第一版，所以已保证几百MB”。只测同JDK/堆下的正式start、execute、fresh及当前scope的驻留/读取量，区分有限新材料和旧祖先认证。大数据正常目标为3个进程；若协议确需额外阶段发布，G0先说明，不逐记录扩开。

本计划只防止新loop再次乘上全量重开/复制；全局Store/Reader性能整改仍独立保留。若旧读取导致范围准备无法完成，明确定位后停止受影响真实门，不恢复395或扩大堆掩盖组织问题。

采用决定不能让fresh阶段偷偷恢复完整模型请求树：五文件保存所需的准确native job引用、输入/Schema/源及允许修订绑定；完整request/raw仍在私有Store。Reader按所选来源认证重建，只有既有上游完整性门必须访问祖先时才读取并单列，不为每个atom重复恢复。执行和fresh阶段的模型启动上限分别为计划实际余额和0。

### 15.12 验证门：先程序，再真实Luna，再fresh与图

**G0真实来源门：**从正式v29及第一版本体找一条有准确原始锚、同源材料和合法剩余额度的目标；另登记不同业务范围。还要选一条可合法启动的真实错误候选用于纠正正例。找不到来源或额度不能用库存已耗尽目标换名，也不能编造错误/接受决定继续堆代码。

**G1零模型门：**扩展现有直接测试，捕获真正送到Provider的READ/CORRECT/CHECK；核fixed问题覆盖、native raw在解析前保存、来源/前像漂移拒绝、错owner局部隔离、缺文补同源、拒绝/缺证不采用、三次/未知STARTED/跨run预算保持。`OntologyScopedScriptedPublicationFixture`仅用于发布／重开集成测试：它对给定已认证目录和已验证来源运行真实`executeScopedLive`，用脚本Provider生成同值READ及独立CHECK，将真实原答写入私有日志，再提供v2／v3原生读取所需的冻结目标、前像、替代见证、预算和任务引用；它不触达真实Provider，也不把脚本结果作为真实Luna验证。`OntologyScopedLiveLoopTest`的审计用例还覆盖READ请求一个已登记来源后，由loop仅授予该问题／目标／操作，供CORRECT续读并在日志重开时重放；错误问题／操作仍由材料直接测试拒绝。用旧真实错误验证机械保护，用非本系统反例验证多关联、排他组成和多入口；不把旧答转换成新答称为新合同通过。

**G2真实新调用门：**正式CLI/已登录ChatGPT Provider、既定Luna/low/fast，原答精确复用在该门关闭。至少证明新READ与独立CHECK各真实启动，另由真实错误触发新的CORRECT与其独立CHECK；若READ已正确，不为凑轮次损坏答案。真实纠正样本须来自原答/当前问题，不由开发者预写正确后像。无合法错误样本则该真实正例门未通过，不能用scripted替代。

首批建议最多10次物理启动：一个核心范围READ/CHECK两次、最多三轮CORRECT/CHECK六次、另一业务范围READ/CHECK两次；正常路径预计4—6次，但不是成功或耗时保证。总额同时不得超过原共享剩余额度。核心纠正样本可引用G0另选的同范围真实错误；不能让已经通过的新答案再被故意改错。实际触发不了纠正或补文时分别报告，不谎称该子门已经实跑。

**G3正式结果门：**当前生产分支完成采用与发布，新JVM认证native原答、CHECK和受保护决定后导出，实际鼠标核对象属性/明细和关系的字段、约束、条件、动作、结果；按原v6模板，不手工拼旧图。模型结论按源码逻辑评为一致/有据改进/确认回退/未解决，不能要求回答字面或数量等于旧答，也不能仅靠生成者自评。

全程保留四修复、三采用、七事实、原raw/来源/历史额度及非目标有序值；新接受只通过明确修订进入结果。条件与动作、保存与查询、缺证与反证、局部完成与整体准入必须分别验收。G0—G3全部有实物才关闭“最新生产阅读闭环”；全局判同、完整单位换算、生命周期/算法及395全语义义务仍不关闭。

### 15.13 设计边界与实施归属

第15节是原父计划第五步补读/纠正交接及第八步真实贯通的后继，不撤销v29已完成的保存原答迁入，也不将原DEFER悄悄改成已实现。按[薄实施与验证计划](../../plans/evidence-ontology-live-second-layer-implementation.md)分门推进，先一条正常新阅读及一条真实错误纠正，再跨业务验证。本轮S0—S5有限工程及真实验证已完成；累计10次新启动、三次正式累计发布、新JVM及实际点击详见交付报告。未重新分析源码或重读395项，原父计划其他义务不关闭。

### 15.14 实施接口校准与当前验证边界

- 新私有执行载荷统一为`ontology-scoped-reading-input-v1`，与实施计划版本表一致；开发中未发布的其他拼写不形成兼容别名。每阶段使用不同job/taskRef，CHECK里的actualProposal保留真实前一job的taskRef。
- v30正式发布使用output-policy-v29与准确的catalog、coverage、admission、log、source-map五文件v3 schema；v29生产者不得安装v3文件，缺少任一文件也不得安装。`OntologyScopedRelationArtifactContractTest`在canonical Store的安装和关闭writer后的重开边界覆盖该合同；小载荷只验证文件与版本门，不证明native采用、新JVM业务重算或真实模型调用。
- 第一条纵向实现支持现有记录的有限`RECORD_FIELD`修订：meaning/name/identity/businessUnit/valueType文本及owners引用数组。复杂身份结构、任意公式或新关系种类没有因此自动获得采用能力；本轮尚未覆盖的目标继续候选，不能说完整十类采用均已实现。
- 当前业务目录的对象、属性、规则、量和维度可能位于effectiveCatalog.records，并以kind区分类别。同一记录也可在对应类型数组出现；只有两份kind与规范值完全一致、且各数组内唯一时才按一个记录读取。同数组重复、不同类型或不同内容仍拒绝；不能按名称回配。
- 被采用的关系分项若只保存ownerRelationRef，阅读菜单从已认证且已采用的准确owner关系取得fromRef/toRef，供固定问题核对是否相关；缺少已采用owner或自行声称的端点不能赋予复用资格。
- 直接核对的atom包含atomRef/questionRef/pointer/value，程序从真实proposal的逐题items签发；引用hash绑定完整proposal和准确JSON Pointer。模型不填写机械来源编号。
- 预算核验补一个有限只读接点：现有Store的verifyCompletedOntologyReadingStart，与已有纠正启动核验对称，读取真实reservation/observed/finished，不预占、不增额度、不改账本。原13职责之外这一个接点是因为ReadingBudgetBinding不暴露内部journal，不能让采用器读取外部自造路径充当预算证明。正式采用同时核Store重读及该完成见证，不能只信输入中的状态。
- S0样本中的旧模型字段主张有真实错误，但当前目录已保留此前源码审阅后的正确说明。新调用须报告为历史错误的独立纠正／当前结果的有据复核，不冒充本轮首次修复当前目录。

当前直接测试仅证明已执行的合同和机械保护；模拟Provider不能替代S5真实Luna阅读、核对、采用和新进程重开。正式门及真实补文是否触发分别报告。


#### 真实前像与已整理记录必须分开

实际S0核查发现：旧语义seed中名为rawRecord的字段，可能已经改过key、说明、名称、类型和support，不能据字段名把它当作模型原答。生产必须保留这份已整理值，同时从已认证handoff的签名archiveInventory按准确成员取response、raw捕获和actual-request；核字节、摘要、任务、原始key与JSON Pointer，再生成originalRawRecord及原始纠正身份。禁止将normalizedKey改回originalKey后补造原答。来源只打开选中纠正目标，普通上下文无需恢复旧raw；缺原件只阻断受影响目标。

本轮历史额度分两层核验：原Store的495总额与每稳定目标三次仍是硬约束；早期实验的外部启动数从正式v29已认证history.reviewFinish取值，再逐一核既有账本与已登记旧范围，不接受操作者填写一个更小的“已用数”。历史配置中的`ontology-object-boundary`阶段只用于只读核账，并保留在核账凭据中；当前原生执行阶段仍为`ontology-refinement`，不会重置额度或更换配额命名空间。新单条属性目标与旧类型/关系范围按原任务与字段职责区分，不按业务名称判断。这里验证的是已经登记且可核的历史，不声称证明不存在未记录的外部调用。

已采用字段在一次发布内锁定，哪怕接受的是“不变”值；后续纠正其他字段不能借整个对象前像重新改它。重开按冻结目标枚举实际原生日志，重新取回答和核对，不相信控制报告中的ADOPTED标记或嵌入的回答副本。启动尝试、确认的模型启动和未能确认的启动分开计数，十次门约束累计尝试，不随再次进入执行器重置。


### 15.15 完整有限合同与已发布纵向结果的隔离

**目的与取舍。** 已发布v35配置／v30字段闭环是真实验证物，不能通过修改其提示、Schema、来源或程序解释来伪装完整能力。剩余合同沿同一执行链接通，不新增框架；新分支使用plan-v23/config-v36、`scoped-live-v2`、producer-v31、native input-v2、binding-v4/recipe-v5/view-v4及五文件v4，注册output-policy-v30。旧v22/v35、native input-v1及v30/v3严格保持；旧READ/CORRECT/CHECK实际请求必须逐字节可重建。

**阅读输入与陈述。** 新分支仍用records、questions、acceptedRecords、allowedChanges、sourceUnits、codeUnits、sourceMenu；问题和权限是范围，不能填预期业务答案。材料及回答迁至v3，新增五份scoped-live-v2提示。NEW_STATEMENT只允许以下封闭形状，程序仍签发atom地址：

| kind | 明确输出 | 采用与保留边界 |
| --- | --- | --- |
| RECORD_FIELD | targetRef、field、匹配值、scope、evidence | 只改既有有限字段；正确字段锁定及前像校验保持 |
| OBJECT_BOUNDARY | targetRef、decision、relatedObjectRefs、可空partRef/wholeRef、scope、text、evidence | PART_WHOLE必须显式给出部分和整体，不能按target或数组顺序猜方向；其他决定的part/whole为空。NOT_ESTABLISHED仅是有限边界，不能生成全局否定事实；不自动改展示归组 |
| RELATION_FACT | targetRef、relationKind、fromRef/toRef、scope、text、evidence | ASSOCIATION不表示父归属；PART_WHOLE明确from为部分、to为整体。核自环、已有明确组成环和同范围约束；不强制全局唯一父 |
| RELATION_FACET | targetRef、ownerRelationRef、facet、operationRefs、scope、text、connections及evidence | CONNECTION/CONSTRAINT/CONDITION/ACTION/RESULT分别保存；条件、动作、结果必须有准确操作范围，不混查询/保存/撤销。连接字段由阅读与独立核对支持；没有机械绑定证明时明确为模型审阅主张，不升级成数据库外键或全局唯一 |
| DISPLAY_SUGGESTION | targetRef、mode、relatedObjectRefs、可空compositionRef、scope、text、evidence | RELATED_PANEL/SEPARATE不改变身份；NEST须引用同范围已采用组成，不靠位置或名称制造父归属 |

一个问题可以提交多类有限陈述，但每个atom必须落在冻结target、kind、field及操作权限内。未知引用和非合同字段仍拒绝；**已知但误用的引用、操作或引文范围按atom诊断**，不能让它吞掉正确兄弟。Material提供确定性issues，Loop与真实CHECK合并为具名纠正输入，采用器重核同一问题；CHECK自己的引文也须逐条有效。普通字段名不强行等同本体记录ID，缺准确机器绑定时不能伪装已机械证明。

**依赖与后继。** v36从已认证当前目录沿准确owners、关系两端、owners / operands / formula.operands / inputRefs补有限语义依赖，并保存每条补入原因与visited边界；不沿propertyRefs、relationRefs、技术邻居扩全图。不按名称寻找对应，未知的必要typed引用留下明确缺口。v36允许已认证v29/V34、本轮v30/V35及v31/V36作为当前父；读取原锚与账本，不因新版本获得新额度。非属性记录按其具体来源和职责核旧历史；与登记旧对象边界范围重叠或映射不明时只阻断该目标，不能把所有非属性统一判为不可读。

**逐问题处置与消费者。** native input-v2除保存实际提案、CHECK和候选，还派生逐question的接受项、隔离项、缺文、未支持面向、剩余片段和原因；空items的UNRESOLVED也必须有公开可读处置。候选保留准确拒绝原因，不以scope的CHECKED替代题目完成。JSON、Markdown、HTML共用正式结构；新事实按准确两端提供同一入口，新边界与展示建议分开，未支持的图形变换不得写成语义采用。原4修复、3采用、7事实和旧源件保持。

**验证顺序。** 新合同直接反例→原生采用正例及坏叶隔离→v36正式CLI→五文件→新JVM→鼠标点击。保留v35实际4调用作为已发生证据；后继若需新调用，仍共用首批10次及稳定目标三次总额，不重新开池。真实补文或新拒绝未发生时如实标未触发，不故意制造业务错误。

**正式验证与限制。** 当前9个直接测试类85项通过；最终审计指出的owners/顶层operands漏带、后继额度重复和缺依赖整批失败已有直接RED→GREEN。缺依赖只阻断对应scope；同址异值、跨源和摘要漂移仍硬拒绝。线性前代启动数由正式native日志重新认证，不确定启动保守计入首批10。当前live loop逐scope串行推进，独立scope并发是目标执行能力。本轮不新增并发兄弟run的预约锁；多个兄弟从同一前代同时申请的全局互斥能力仍未建设，不可据此绕开原共享预算或本次授权。

当前v31原生正例中，规则r25的概括从普遍“交易单据必须具备账户”收窄到源码支持的特定子类型保存校验；原AND条件、例外、动作、结果保持。会员p78的两份不同字段说明虽均获CHECK接受，程序只采用首份、隔离同字段另一份并发布PARTIAL，正确兄弟保持。该隔离不等于第二份业务内容已被证明错误；目前原因码仍偏粗，自动回送采用后冲突及更清楚的说明保留后续。

独立核源码发现规则新答的更新方法引文45—54行不支持该判断，原CHECK也接受了它。完整源码已含正确判断，故未补新源码；以准确问题沿原目标第2轮再READ/CHECK，Luna自行选择新增1—102、更新1—103的完整必要单元，两者均覆盖真实校验，最后正式采用、新JVM及实际点击通过。原错引和旧CHECK保留。当时的累计视图同时显示了旧 45–54 行和后继 1–103 行。后继零启动迁移已认证两次采用并将指定旧引文移入历史，其他引文及业务字段保持，首批十次启动仍按旧运行记录。[正式交付](../../reviews/evidence-ontology-zero-start-history-migration-delivery-20261106.md)

旧封存handoff没有对象/关系逐记录原始身份；对象o65只能作为只读完整上下文，不能从同次原答的o5猜对应、补造稳定额度。属性、规则、量、指标、维度按具体原始位置与已登记历史认证后可进入有限修订。对象编辑缺口、其他真实类型语义样本、全局判同、完整生命周期/算法、单位换算及旧来源链性能分别保留，不能把工程接通当成已审业务结论。NEST仍是有据展示建议，未经支持的图形变换不自动应用。

### 已保存纠正重核的运行身份与零派发恢复

正式反例证明：实时新CHECK分支把联合阅读source的配置当成当前运行配置发布。r9真实run-request为275f5e8f…，保存binding/privateInputRef/evidenceConfigurationRef及receipt却是联合阅读615845be…。新JVM按真实当前配置认证时，在Reader精确upstream比较拒绝。producer一致，不是Schema或模型错答。必须保留该拒绝，不改旧receipt／旧摘要。

新发布统一复用openPreparedNativeReviews及当前run真实modelExecutionConfigurationRef；Reader的精确来源集合、五文件及输出核验保持。现有真实失败与私有原cause构成直接RED；补小型“base配置与current配置不同”的正式发布／独立重开反例，不能只测Context。

已发生的两个CHECK不重发。按最后合法r8为父，有限声明仍指原CORRECT，并可另外绑定准确的已保存CHECK：实际owner、task、指纹、outcome/raw/response摘要及真实owner配置。Runtime先从原run-request认证该配置并冻结；Context必须重建完全相同的CHECK input/map/request/fingerprint，再核真实raw、终态、模型身份、同源材料及共享预算start。旧声明仍按旧严格规则，增加的运输证明不得进入原任务key seed或模型输入。不借坏r9发布记录作有效父。

恢复的新report.tasks、modelStarts、newModelStarts、startAttempts仅统计本run实际启动；纯复用时为空／0，原R9 CHECK的owner和原启动证明保存在有限rows及taskEvidenceOwners，不能把其key登记成新run产生。重新认证共享start仍必须执行，不因本次0启动跳过。实际核过的旧CHECK配置进入新的upstream集合；原CORRECT和CHECK不改身份、不重置原3＋1或共享800。

一次零调用累计发布恢复原r9已审业务值（仓库接受、明细旧拒绝），再由新JVM完整核验。新正常父通过后，才对原明细提案使用schema-scoped策略新CHECK一次。新策略不能回写旧CHECK，旧拒绝继续保留。候选、原答、错误发布和失败诊断均留存。

最少仍在Runtime／Composition及直接测试内实现；不放宽Reader、不新增本体发布格式、不修改采集、首轮Schema、模板或旧配置。若无可认证原CHECK或同请求不成立则拒绝复用，不调用Provider替代零派发恢复。

### 经授权的有限新增审阅责任与端点上下文

本节对应call_d09a17e47d8d48e58912a76204aaedbb：仅采购两端点和退货来源选择的一个既有出库头候选；业务名称／ID只在本次数据清单，不进入Java规则。真实来源、当前定义和必要调用链已经存在，不重新采集、不改首轮Schema、不自动SAME。

**当前断点。** selectedRecordRefs选scope而不是逐记录可写集；context-only记录没有MEMBER_REVIEW owner；旧currentRecords又要求prior member。仅扩大currentRecordTargets既不合法也不完整，continueUnreviewedScopes则会放大全量。真实补救须在已有阅读／采用框架内，明确建立这三个记录的初始审阅责任。

**输入和授权。** 新私有计划可绑定`additionalMemberReviews`的file＋SHA，内容为语义schema名、当前父运行、sourceBasis、操作者授权引用及准确additionalRecordRefs。它仅授权这几个已存在的原生记录，不含业务定义、后像、名称对应或接受标记。新子计划selectedRecordRefs为原集合与获准准确记录的并集；原配置／原selected不修改。currentRecordTargets仍是本次有限角色集合。更后继的运行继承已认证范围，不重复建立权限。

**逐代范围。** 祖先收集改为核父计划与其直接子计划的选择，而不是把所有祖先直接与最终集合比对。相等／原允许的收窄仍走原规则；扩大必须恰等于该子计划绑定声明中的差集，且声明父运行准确。前向重建时再次在同一Handoff里核记录、来源可读性与准确typed地址，不接受仅匹配Hash的外部verified标记。这样只扩一次的范围不会迫使修改历史，也不会给所有祖先普遍放宽。

完整集合规则为child.selected = parent.selected ∪ additionalRecordRefs，新增集合不得与旧集合重叠；不能只比较正差集而允许删旧添新。新代VerifiedNativeReviews.correctionSeeds必须同步为该selected并集，operationTargets再按本次实际角色收窄，不能仍沿旧四目标。最终primary／auxiliary／unassigned确定后重新计算unselected集合，不简单合并旧excluded数组。

**有限owner生成。** 全部父scope及其每个primary／auxiliary owner责任完整继承；真实父夹具原94项不能缩成selected中的4项。全局Planner只为新增准确记录取原生owner并窄化；再与父scope按准确scopeRef合并职责，同地址只保留一个goal。最终scope累计职责为父责任与新增责任并集，本次READ问题／权限另行收窄为获准三项与原退货，不把未读任务从完成分母移走。其他定义保留为只读context，完整定义、knownIssues、taskContexts和必要SOURCE保持。与已有scope同地址时，在新代合并职责，不复制scope或对象；旧goal仍继承，只有本次目标产生新READ问题。未选primary、readable/context、reading order和owner唯一性同步核验。Member权限仅MEMBER_REVIEW、fields为空，不放入OBJECT_BOUNDARY等额外产物。已有member的重新核对绑定准确前像／旧审阅见证；新member不伪造prior。

继续复用原Loop的READ/CHECK和原采用器：新记录可追加，准确旧member可替换。新member的问题才进入普通CORRECT；三新目标原历史为0，不借第四槽。每目标本批最多一对CORRECT/CHECK；全文／条件／唯一性等新业务疑点不由程序选择后像。不能因旧引文有错就预先接受整条对象。

**跨scope材料对应。** Handoff在现有authenticateCapturedUses旁复用同一capture／receipt核验，提供有限的SOURCE_SELECTION物理身份：原始选择点、pageContext、页面源码SHA、instanceKey、有序实参及完整用途。局部K编号不互换。程序只能证明两份材料来自同一物理选择点，不能证明两个实体相同。`nativeEndpointContext`绑定file＋SHA，声明`ontology-native-source-selection-context-bindings`、准确sourceBasisKey和有限targetRef／candidateRef对；两者均须在已认证selected中，类别分别为relations／entities。只有具名桥接声明中的准确关系／候选会获得额外只读context；原SOURCE、alias、taskContexts、originalAnchor和当前完整定义按各自命名空间交接。READ时未审候选只作CANDIDATE_CONTEXT_ONLY上下文，不授予写位；实际PATCH时，新菜单选项还须匹配effectiveMembership的准确revisionSha256，方可进入端点选择。跨任务完整source沿既有aliases→unitRefs→sourceRefs消费者传递，不能只在group中保留而在CORRECT／CHECK过滤掉。旧closed-schema配方的原过滤保持；新精确bridge的sourceMap或新私有计划`nativeContextSourceProjection=included-task-aliases`才启用CLOSED的完整included-task来源。该显式选择进入goals摘要，新请求不能冒充旧指纹；不追溯修改旧回答。显示同页或名称相同不构成许可。已采用退货类型及五个owner绑定原样保留。

**最少位置。** Runtime负责新声明、逐代选择和现有执行接线；Composition负责有限owner／上下文、旧当前值及分项采用；Handoff负责原capture中的物理选择点认证。Material的MEMBER_REVIEW Schema和Loop普通三轮无需新协议。若模块实测证明还缺消费者，先记录准确断点再设计，不能临时展开全量。

**影响与验证。** 不增源码采集，不扩大第一轮包，不恢复历史大树。新增上下文仅三个已存在的准确记录及必要出处，私有授权台账不发模型；真实字节需测，不能先承诺0增量。旧请求／旧选择、原3＋1／当前共享800、正确兄弟、源身份和公开安全检查保持。先用中性跨业务夹具改primary/context输入调用真实Material和采用消费者，证明没有prior的新member能读／核／采用，错地址／重复owner／非连续来源被拒；再真实有限执行。物理选择点不同、参数顺序或页面SHA不同、同名异义均不能得到桥接证明。

当前剩余真实角色上界：三新记录READ/CHECK6，必要CORRECT/CHECK6，原退货重核取得准确字段2，两原关系CORRECT/CHECK4，共18；detail新CHECK1另计，总19。范围准备资格不等于执行成功；失败／缺源／超支持字段继续如实保留。预算不足不自动新开段，不承诺一次就能effective。


### 有限新成员实际运行后的合同缺口：先核当前记录，再授权纠正

**实物与根因。** 正式ee8eeb7c…已完成8次真实Luna READ/CHECK并发布，执行／合同有效，不等于新成员通过。采购订单回答在同一问位交付ISSUE、NEEDS_SOURCE、KEEP三项；退货关系同一问位有两项ISSUE和一项NEEDS_SOURCE。实际READ提示要求恰一份MEMBER_REVIEW，输出Schema却未限制items，采用器按唯一成员规则整条隔离，连部分CHECK已接受的准确诊断也未保留。`nativeRepairMembers`真实模块探针重现：订单未成为纠正成员，退货只剩程序引文问题。此因果限于这批已定位的生产／消费合同断点，不扩称全部初始业务错答的原因。

普通MEMBER CHECK仅评审实际提案，不提供完整当前definition的整记录`recordReview`。不能从订单field=null的说明中解析出uniqueness权限，也不能从退货仅定位/to的段落补造/from权限。371c的/definition/evidence/1属于真实包装路径，不是原definition内部地址；只允许在原请求、当前SHA及叶值一致时有限规范化，不使用自然语言推断字段。入库CHECK关于“接口声明连续即可关闭引文”的说法不足：实际quote在前、contextBefore却在后；页面类型引用还指向Java单元。程序七个精确连续引用诊断继续保持，不能用CHECK错答覆盖。

**最薄机制。** 在现有Material／Context／Runtime中增加显式保存MEMBER READ→新当前整记录CHECK的有限分支，复用原Store、Provider和预算，不造no-op PATCH、不新增阅读器。先独立认证旧READ的真实owner／配置、完整request、raw、response、原来源及实际共享起点；原proposal、atoms、原CHECK保持。再由当前合法父认证目标完整definition及typed／normalized依赖未漂移。当前before SHA与原LOCAL锚分别保留，不能混用；return当前3b9a…不等于LOCAL45b4…。旧READ没有后来新增的替换witness，不能补写回原map。

**只读当前投影。** 新CHECK由程序从准确input.records[].value.definition投影currentRecord/valueSha256、真实引用／角色回读、精确机械诊断、assertionContract与declaredUnknowns。源码只一份；当前定义小副本与完整性字段单独计量。新CHECK仍评原proposal，另核当前整记录；不填写业务后像。复用既有whole／actual-use纯能力，区分“诊断载荷及定位合法”和“当前整记录可采用”。before含真实错误时recordReview应REJECT并给准确remainingIssues；该REJECT阻止采用，不能反过来抹掉其合法诊断。合法未知进入retainedLimits，NEEDS_SOURCE不变错误权限或NO_LINK。

**认证、存储与纠正。** 新诊断必须绑定准确before、CHECK raw及实际owner；剩余问题只用实际原定义内部存在的最小路径。有限accepted-subclaim回执可保存已经独立接受的准确诊断，但不能将多原子合称whole接受、从旧文字补字段、接纳被拒绝原子或把范围未知改成事实。错误独立分项继续隔离，正确兄弟及原历史保持。合法whole诊断沿原纠正Loop授权；真实CORRECT及新独立whole CHECK通过后才采用。正式Reader须重新认证原READ、新CHECK及before／after链，不能只信保存状态。

**后继重复门。** 只有新显式规则、同一旧READ/CHECK/raw/before批次造成的成员多项问题，才可在准确当前后像取得完整独立whole ACCEPT后解除资格阻断。旧三项候选与raw不删；跨批次重复、身份歧义及无whole接受继续拒绝。现行membership在completeNativeRevision后仍无条件覆盖duplicate，是已核需接通的消费者，不能只修诊断输出。

**条件性身份recipe。** 仅当新准确whole诊断指出/instanceLocator/uniqueness，才扩现有有限Policy，值域严格沿首Schema KNOWN_UNIQUE／NOT_UNIQUE／NOT_ESTABLISHED，锁kind／fields／scope及正确兄弟。程序不选择状态，也不把缺数据库约束自动写为NOT_UNIQUE。首轮Schema、采集、全局判同与生命周期证明不变。

**先推演再派发。** 用实际旧READ的隔离副本调用Material，确认现行拒绝非PATCH currentRecord；对中性合法／闭合错误测试新投影、Schema、诊断与资格分离、before漂移、包装路径歧义、重复解除边界，再核保存／发布／新进程消费者。当前原800已占用789，尚有11；两个必要资格whole CHECK加三owner与两关系各一对纠正最低12，尚未计新适用性门或失败。先核能否复用真实合法提案和实际影响，不能为压预算乱合组；额外授权及合法预算交接须在真实派发前明确，不改旧limits或重置3／3＋1。本节为待模块推演的详细方案，不是业务修复通过。


#### 当前成员整记录合同的具体接口与开销

新显式私有选择为`nativeMemberReviewContract=current-record-with-separate-diagnostics`。正常新READ在每个固定question的位置只允许一个MEMBER_REVIEW summary；新CHECK分别返回原子核对和`recordReviews`准确目标映射。旧READ fork始终按旧真实Schema认证原proposal，即使其中有多项；不把新唯一约束反加给旧答。该合同支持同一scope多个固定question，不以当前一个问位夹具写死。

模型输入的`currentRecords`按准确recordRef固定映射，只为本次主审目标生成，包含recordRef、valueSha256、指向既有`records[i].value.definition`的definitionPointer，以及必要实际引用回读／适用性、assertionContract和declaredUnknowns；不再重复发送相同definition正文。程序内部持有准确完整值用于校验，模型不得提交前像。来源正文、用途、实参及源编号仍只有原有表示，不带授权台账。每个`recordReviews[recordRef]`绑定const身份与SHA、decision、knownIssueDispositions、remainingIssues、evidence、semanticChecks及retainedLimits；问题字段路径从实际definition生成有限菜单，不加/value或/definition包装。每条诊断先核载荷／来源／定位合法，再独立判断是否可作为纠正权限；MISSING_SOURCE和明确未知另存，不充当错误后像。

Material复用现有afterimage描述纯函数，但MEMBER分支直接描述当前before，不构造NATIVE_REPAIR或空PATCH。CORRECT旧currentRecord／recordReview合同和字节不变。保存MEMBER READ的新CHECK分支由Composition签发有限准备载体；Runtime只解析准确私有声明并交接。声明绑定旧READ owner／任务／配置及request／raw／response摘要、当前目标和期望before；源认证用原实际budget，派发授权用当前准确budget。Publisher和Reader继续消费已有正式五文件及程序前向重建；不新建执行框架。

验收先用中性完整对象的真实新READ／独立CHECK作为合法正例，以及已验证物理闭合、引用合法但业务组成错误的隔离控制例新READ／CHECK作负例；不得用实际订单的错引阻断冒充业务语义负例。控制例不发布、不成为客户后像。真实订单／退货的当前whole CHECK另用于取得必要实际诊断。机制失败先Sol，不派连带CORRECT。新CHECK输出不反向改旧READ、旧CHECK或当前业务definition。normal新READ也须有实际出站证据，不能只证明saved分支。

已通过原问位选择测试不代表此新合同通过。新合同必须先零模型验证：多问位唯一summary、旧多项proposal原件认证、definitionPointer和beforeSHA、精确typed依赖、错误包装路径、OPEN引用const、合法未知、whole REJECT仍保留合法诊断、错误来源及旧字节。随后真实角色、采用、正式发布、新JVM重开再次核对。不依赖HTML判定。

开销门：不增任何采集／首轮Schema／全局任务；材料仅重用已存四份新READ及必要source。新增描述不复制definition或source，逐字段计量；预计只增目标描述、有限字段菜单和whole响应Schema，不能预先把比例写成实测。完整可见请求相对同份旧CHECK增长超过5%先定位必要性／重复，不截断业务。Java仅当前目标和必要typed上下文有界投影，不缓存祖先／全局树、不加堆；同输入记录墙钟／峰值RSS，仍4GiB。公开业务值在真实合法CORRECT采用前必须零变化。

#### 已批准的剩余额度与历史／派发预算分离

用户call_b4c68d8d9a024b86ad1ca93aca4c2c1d已批准本次必要根因门和原限定闭包最多20可用启动；旧800的剩余11不能再叠加。沿现有`bindAuthorizedReadingCampaign`创建单一后继授权段，保留旧limits／事件／失败，并由现有seal阻止原段新预占。授权在现在发生，不伪造历史。尚未创建后继段或调用模型。

历史来源budget与当前dispatch budget分开：旧READ／CORRECT及原三轮按其当时真实cohort认证，不能把source.binding.cohortId改成child。正常新派发只扣child20。现有global stable anchor不含cohort，普通3轮仍全局不变。原第四槽descriptor／allowance保持oldcohort和原授权；若由child派发，必须通过已有授权链、全局stable锁和准确原历史，不能只放宽cohort等号。唯一slot仍原stable目录，不产生第五轮。Store继任专用接点必须区分历史ledger与实际新reservation，Reader据真实run冻结与起点核当前charge，不改旧收据。锁顺序和双JVM原／新段竞争用直接反例证明，再创建真实授权。

当前结果已经来自child而原追加授权仍属于old时，Runtime仍传当前真实parent budget，不回溯重建祖先。Composition先核当前goals、精确原锚和批准目标，以原授权cohort、原始授权／gate字节SHA及原来源回执构造同一descriptor；仅通过Store既有`reopenOntologySupplementalCorrectionAllowance(descriptor)`恢复**已经登记**的token。逐目标核token与当前dispatch的直接授权继任关系，并要求当前Context binding确为该dispatch。Store token仅增加只读不可变`originalBudget()`供继续完整验证原approval、mechanism gate、原三轮及原800上限。所有目标必须同一原预算；缺注册、错误SHA、错Store、非直接child或Context不对应均拒绝。本分支只reopen，跳过原anchor／allowance登记；旧同cohort路径保持。原descriptor、source.binding和第四槽身份不改，新启动仍只计实际child。无需新声明、祖先树、预算框架或额外模型调用。直接反例与实际关系准备分别验收，不能以预算接通声称业务纠正通过。

预计必要生产职责：Material（当前成员投影／Schema／诊断校验）、Composition（旧READ认证、新CHECK和诊断／采用）、Runtime（有限计划及预算交接）；条件性Policy（身份确定性有限值域）；继任预算确需在现有Store／Refiner接点分开旧授权与新计账。后两者不是新增预算框架，必须先核现有授权链和slot锁的真实行为，不能临时改limits放行。

#### 当前整记录核对的机械事实与补文权限

**分项失败边界。** 正式四问位核对的原答已捕获，但订单核对把1—14行的单元引用成16—18行，暴露新whole消费器未复用原atomic的局部隔离边界。引文范围、必要非空及操作授权仍严格核验；失败不能中断其他目标，也不能把该whole的模型诊断升级为纠正权限。保存该准确目标的wholeAccepted=false、有限结构原因和未采用诊断，其他目标继续按自身证据判断；独立认证的程序引用问题不因模型错引丢失。semanticChecks同样只影响该目标资格。协议、身份、前像或Schema漂移仍是硬拒绝，不将此边界扩大成任意异常吞并。恢复只认证已经保存的真实CHECK，不改raw、不重发、不制造初始报告；具体保存恢复接口须先以真实模块验证，现有消费者缺口分别记录。

新MEMBER整记录核对复用repair的准确typed引用谓词：即使对象没有formula或关系端点，parentEntity等内部引用仍须唯一解析。与当前定义SHA及准确原问题匹配的未改变错引用不能由模型标为RESOLVED；source quote亦同。whole拒绝与准确diagnostic有效性分别保存。每项semanticChecks的evidence按question、target和operation重新核补文授权，不能因whole另引合法来源而放过局部越权材料。新操作生成CORRECT时清除MEMBER操作marker，旧核对凭据独立保留。

当前whole资格按同一准确目标的最新已认证回执判断；相同SHA后来的REJECT／未决阻断先前ACCEPT，不能以任意历史ACCEPT放行。准确新diagnostic须实际走到原Policy／CORRECT准备，不能仅证明数组里出现了问题；有限新reason只在前向认证产生的成员中使用，原source anchor／SHA／字段权限仍核。旧READ使用冻结历史budget认证，新CHECK用真实child派发，模块验证必须覆盖跨段而非仅同段。

#### 已捕获整批、未保存报告的有限恢复

沿现有`savedReviewRun`另建零启动发布运行，不转换原FAILED，不补写旧报告。仅源计划为准确当前成员`READ_CHECK_ONLY`、原始计划逐值相同、无纠正决定且全部预期READ/CHECK完整时，Loop以无Provider的completed-only入口重新派生其正常报告。入口不能实例化Provider或预占预算；每项核start、raw、原答、完整实际request/sourceMap、结束状态及原child账本，缺任一就拒绝，不能回退派发。旧READ继续按原owner／800段核验，四份新CHECK按原458…owner／20段核验。Runtime仅窄开放此current+saved组合；Reader重复同一确定性认证。后继current父链遇该保存包装时使用原saved认证入口，保持真实evidenceRunId和配置，不把新发布run冒充模型owner。只调整Material、Loop、Runtime与Composition已有消费职责的有限分支，无新存储格式、模型合同或执行框架。与分项失败保护一起先做直接反例，再实际零调用发布／独立重开。

发布owner与证据owner在Composition现有current交接处分别认证。`VerifiedCatalogRead`由完整Reader核上游／五文件后私有签发，consume仍绑定实际Reader、run、output及目录SHA且只能用一次；随后完整derivedView、原nativeReviewBinding加准确当前privateInputRef、sourceBasis逐值比较。由此可接受原证据的准确重新发布，不再要求发布run/config等于原回答run/config。原binding和所有taskEvidenceOwners保持证据owner，current proof继续绑定准确发布run、目录与privateInputRef；原evidenceRun/config仍保存在被完整核验的原binding及上游中，不重复增加proof字段。旧正常路径proof字节不变，不接受外部自造“已核”标记。此处是已证实的旧身份混同接点，必须有合法保存包装的后继正例和错误binding/config反例，再用正式Reader核实。

#### 本次共同合同的真实验证与有限问位选择

**G1尚缺的正式普通新阅读接线。** 实际源码只有保存MEMBER READ的fork会设置新marker；普通正式新READ仍走旧Schema，不能把直接PreparedRead控制例当成该入口已通过。只增加私有`nativeMemberReviewContract=current-record-with-separate-diagnostics`选择：Runtime在新初始准备、当前新READ及独立Reader重建传同一选择；缺省和旧重载为null，旧冻结保持。Composition共用一次准备器，从正式第一层或当前已认证值取得before，补齐原reference／citation谓词及真实provenance的namespaceReadable。Material新READ仅允许一条MEMBER_REVIEW，原savedNativeProposal仍按旧多提案合同认证；CORRECT不继承marker。

正式采用分两条准确路径。before无旧member时，先核nativeRef和before SHA（初始为handoff/origins，当前新增为已认证parent），沿原投影保存本次真实单MEMBER行，完整raw／proposal／CHECK来源保持；以本次刚形成的准确批次保存`memberBatch`，不制造prior。before已有member时，必须具备真实current父认证及`nativeMemberWholePriorBatch`，不能退回首次路径洗掉旧重复。两种批次共用有限匹配谓词，但批次真实性与接受资格分开：before直接生效仍须KEEP、atomic ACCEPT、whole通过；合法ISSUE／whole REJECT可提供精确诊断，后续completeNativeRevision且before SHA匹配的独立CORRECT/CHECK能够关闭原问题。坏evidence继续unresolved，不授新权。`currentWholeReviewClosesMemberBatch`与`nativeRepairMembers`共同消费，不增加第三层。

该接线限定Material、Composition、Runtime已有职责；不动证据采集、首轮Schema、Loop调度或发布格式。新私有选择进入goals／冻结及请求指纹，旧读写行为不变。先用初始正例、before漂移、旧重复无prior、ISSUE诊断进入原Policy的实际模块反例；再用非本系统COUNT(*)已有完整调用链，走正式首轮capture、新READ/CHECK、SOURCE_EXPRESSION纠正、独立CHECK、Publisher与fresh Reader。中性测试Provider只验证工程，不冒充新Luna；已完成的真实正反控制不因此重发。实际模型输入增量、来源与旧请求守恒另核；无重复definition／source正文，无新大树缓存。

最小机制门使用两次新READ及两次独立CHECK。错误控制例仅由既有G2准确policy、前像和有据引文替换程序生成数量×数量，不进入客户采用；正例复用中性完整对象源码。冻结前必须走连续引文和完整引用谓词，并在隔离Store验证完整调用合同；模拟结果不能冒充真实门。真实门的标签只供筛选，须另核模型是否准确指出数量替代单价，不能凭任意拒绝放行；附带说明判断不自动成为客户改权。

后继统一使用同一whole合同核原G5四个问位：原三个依赖及原关系，不为旧wrapper字段单写业务修复。它们均已有真实READ，增加四次独立当前CHECK、不新增READ、不扩大业务范围。原两问位准备82d0a…保留为QUEUED／未执行的历史准备，不能冒称已消费；另冻四问位计划，仍扣同一个20槽后继。角色上界为机制4、whole4、条件owner纠正核对6、条件原关系纠正核对4，共18，余2仅作失败余量，不重置稳定目标历史。准确预读决定足够时少调用；缺文或额外根因另据实际差集处理。

#### 引文字面事实与业务支持的职责边界（待直接验证）

真实d02…输入反查已经排除程序行号漂移：订单CORRECT的d222 L208确为名称，CHECK读同SHA正文仍误称另一字段；出库CORRECT的60ad L304确为闭括号，旧quote实际在L467。两者不能合写成坐标漂移，也没有对照证明包大小是原因。新算法限定现有Material/Policy的引用修复，采集、首轮Schema和原Policy wire不变；以新的私有`citation-grounded-actual-use`选择冻结，不改变旧strategy请求。

Policy增加一个内部纯计算接点：核当前前像及允许citation叶，用原citation认证逐单元SHA/范围，只在已许可且实发正文枚举旧quote的全部连续位置，仅允许原CRLF归一。Material为每个位置生成包含它的有限范围Schema（start介于unitStart与匹配起点，end介于匹配终点与unitEnd），保留合法宽引文和重复位置。零匹配沿用原合同，不造候选，不把缩进差异当源码不存在。CHECK准备和共同消费重算同一谓词，不只检查模型Schema。

CHECK继续由程序合成唯一currentRecord，不增加第二份源码或后像。原问题与currentCitationDiagnostics/前像准确绑定的旧引文连续性由程序重算knownIssueDispositions常量。仅全changes为获准citation叶的atom，把atomic层改为程序机械校验结果；该常量不作业务采用。whole `recordReview`、结构semanticChecks及未知限制仍由独立Luna核对。已认证citation字面子树不再作为模型错误位置；支持不足须落到实际meaning/职责/动作/条件等主张。REJECT必须有至少一项合法语义问题；不得改写旧误拒为ACCEPT。缺见证、混合业务PATCH不自动关闭问题或扩大修改权限。

验证先固定真实c20a/C4/0ab/9665摘要；证明正确坐标/后像守恒、旧误拒在新合同拒绝、304在Provider前拒绝、1—6宽引文及零匹配仍可用、来源漂移拒绝、合法业务REJECT仍不采用。再用最小真实Luna正反控制验证新职责，才继续出库及原采购/退货目标。新策略不修改旧ledger、三轮及额外许可；所需追加启动单独绑定准确授权，不因模型误拒自动重发。

G1正式首层capture纵切发现同一配置接线的更早前置：handoff已有businessUses时，旧goal builder在Runtime随后设置readingRepresentation之前就eager验证，错误按旧三字段context拒绝。有限重载把准确readingRepresentation在builder首次验证前传入；原三参重载默认null。Runtime初始/continue/additional与Composition重建同样透传，最终goalJSON与原后置设置结果相同，不放宽context字段、不过滤用途、不改采集。实际neutral日志`initial-source-preparation-probe.log`为直接失败证据，修复后复验同一正式首层产物；不得靠去掉businessUses通过。

独立源码复查边界：当前引文策略不保证消灭所有模型误拒。citation字面子树已从新问题菜单移除，但含语义字段的父容器仍可定位，模型可能把错误字面理由误挂其上；甚至收窄到叶，仍可能在meaning给出错误业务理由。该只读反例尚非本次新Luna实际行为，且不会导致错误采用。先观察已冻结真实正例，不在每个可能的误拒上继续扩Schema、版本或模型调用；若真实门失败，回Sol按实际raw诊断。不能把该边界写成“任何字面误拒均已被程序彻底禁止”。重复quote扫描属于本地额外工作，不是新增历史恢复；尚未单独量化CPU收益。

#### 引文事实合同的传输验收边界

结构见证、真实业务正反例和传输成功分别验收。新CHECK在Provider无回答时，不视为语义拒绝，不触发业务PATCH。两次同指纹失败后，先零模型比较实际合同，再用一次完整旧合同控制定位新旧差集，不逐字段改Schema试发。已确认本地`maxOutputBytes`不是远端`max_output_tokens`；缺远端实际限制或请求ID时，不作输入超长的因果断言。控制回答不进入正式采用，原答与失败原件保持。

完整旧C4传输控制实际取得新Luna回答，机械引文问题均标RESOLVED，但以业务支持不足拒绝`/behavior/0/evidence/0`。实发材料已有前端保存按钮／mixin／info与rows组装、Controller保存、Service头写入及明细写入；当前所选type/subType两行只证明分类，不单独证明保存结果。故此例不是源码材料缺失，不应新增采集或重做READ；连续引用按各代码单元分别成立，不能要求同一片段同时包含前后端。修改分支的完整实现未核到，不顺带宣称完整覆盖更新。

此实际输入和原答也证实职责保护不能扩大：字面连续性已核，不等于引用足以支持业务主张；禁止整个evidence叶作为问题位置、强制atomic层业务ACCEPT会阻断真实的支持不足诊断。下一设计必须允许同一引文槽报告业务支持不足，同时保留程序负责坐标／连续性，不让模型自由否定已认证字面事实。该职责缺陷有证据；它是否造成远端incomplete仍未证明，不能混为一个因果结论。

#### 引文位置与业务支持分离的有限修正

新私有策略`citation-location-and-business-support`保留旧策略的准确读法。只接现有Material、Loop、Composition及Runtime策略选择，不改采集、首轮Schema、Store/Provider、公共发布格式和模板。

- 输入：准确前像、现有许可citationUnits及本次真实PATCH。程序生成连续位置事实；不生成业务后像。CORRECT仍只能选择原许可连续范围，但旧quote存在不代表必须沿用其业务出处，不再强迫新依据包含旧文字。
- 模型输出：atomic和whole分别核PATCH支持与整条记录；不强制atomic ACCEPT，不要求复述程序已经计算的引文问题状态；既有reference／summary的冻结const规则保持，本次不宣称移出了所有机械检查。原evidence槽可定位业务支持不足、主张矛盾或范围未证；不开放模型重新判坐标／连续性的错误类别。业务REJECT不自动产生“缺源码”结论。
- 程序消费：`parseScopedLive`和原答认证继续返回原始模型值，与raw逐值相等。新增有限派生消费视图，仅在raw认证后将准确机械问题状态合入recordReview；不改变模型的atomic／whole decision、reason、业务问题及证据。采用回执区分程序引文状态与模型判断，独立重开重新计算，不信保存标志。
- 权限：业务支持不足只能沿既有许可位置重新选择依据，不扩大source／字段／轮次。正确位置不代表充分支持，缺少完整业务证据仍保候选。旧引用自身如有错误仍留历史。

先用中性直接反例验证旧quote与更充分新依据可位于同一原授权菜单不同位置；同一引文槽真实支持不足可拒绝且保留；伪造程序引文状态、越界、错source、错前像均拒绝。再调用实际保存消费者，确认raw不变、派生机械状态可闭合，但业务REJECT仍不能采用；旧请求指纹及字节不变。通过后才做最小真实Luna正反例和原范围业务闭环。上下文新增只有少量职责说明，正文／范围不增长；不新增历史读取或大树常驻，实际字节和正式内存仍实测。
