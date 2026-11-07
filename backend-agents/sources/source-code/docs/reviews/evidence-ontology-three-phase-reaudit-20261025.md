# 本体生产代码与设计：第二轮三阶段复审

## 已修正文档

状态：**三阶段完成，包括追加CLI／Skill与语义命名专项；仅审计和设计修订，生产修复待批准。** 顺序为实际代码模型→设计文档校准→反向审计。本轮重新全文阅读83份本体生产Java、53,848行；103份模块Markdown按活跃合同、历史设计、当时交付分别全文核对。准确分工、逐文件阅读范围／摘要、阶段冻结及最终验证见[复审实物](../../.workspace/ontology-second-audit-20261025/)。共享依赖与直接测试的全文／相关方法另计，不宣称通读整个仓库或所有测试。

用户随后增加全仓阶段CLI／Skill交接和语义命名检查，也独立完成代码模型、文档校准，再对修订设计反查。全仓文本检索不是全仓逐字阅读；命名专项检索了框架内1,402份受限代码／配置文件，588份生产Java专项，精读范围另有逐文件记录。原16项本体定位与下述CLI／命名专题分开，不重计原25项Backlog。

本轮只改文档。未改Java、测试、提示资源、Schema、配置、历史原答或发布产物；未运行测试、构建、源码分析、395项阅读或业务模型。不用静态推导替代运行复现，也未重新验收395项语义。原25项Backlog的17项历史有限关闭／8项开放保持。

本轮修改／新增19份持久文档；正文按职责命名，18处当前标题及实际入链已校准，历史快照与其原编号不批量改写。独立反查指出的同批ADD歧义／延期、页面端点、完整引文上下文、材料交接和CLI公开诊断等已吸收为设计要求；这表示设计订正完成，**不表示对应Java缺陷已经修复**。

| 文档 | 本轮校准 |
|---|---|
| [整改设计](../plans/evidence-ontology-audit-remediation-design.md) | 六步顺序保留；不再把关系采用简化为改根key，不再只延期多主体；补当前ADD引用、发布末端失败、模型可见块边界 |
| [输入合同](../modules/evidence-ontology/source-first-input-contract.md) | 区分已有entry实参和恢复方法未接调用索引；记录第一层拼接与可引用段差异；给出待审side端点机制 |
| [响应合同](../modules/evidence-ontology/source-first-response-contract.md) | B与LOCAL阶段规则覆盖不同；数值排序不证guard／支配；完整raw与物理启动不是同一分母 |
| [补读采用](../modules/evidence-ontology/reviewed-supplement-contract.md)、[纠错](../modules/evidence-ontology/corrections.md) | 普通BUILD与审定ADD不是同一引用表；source地址／有效目录地址分开；不支持独立属性早拒并保正确兄弟 |
| [两层职责](../modules/evidence-ontology/layered-architecture.md)、[知识归集](../modules/evidence-ontology/experiment-design-consolidated.md) | 内部局部隔离不等于发布闭环；来源角色闭合不同于行摘要；各性能批次保持独立 |
| [验收](../modules/evidence-ontology/acceptance.md) | 增加当前ADD shape、无完整raw的终态、可见块／引用块、多实体全消费者及非空重载反例；均未记为新通过 |
| [入口](../modules/evidence-ontology/README.md)、[Backlog](../supplements/evidence-to-ontology-improvement-backlog.md)及审计导航 | 指向本轮结果，保留首轮13项及历史审计范围，不重写旧成功／失败或重新计原25项 |
| [阶段CLI、Skill与语义命名](../modules/source-analysis-stage-orchestration.md) | 新增唯一跨阶段交接owner；给出现有／内部／待实现入口、输出、范围和版本迁移。展开当前流程表／标题，Java与真实提示资源未改 |
| [技术CLI](../modules/technical-analysis/cli-and-runtime.md)、[源码准备CLI](../modules/source-preparation/cli-and-skill.md) | 补当前三命令与目标四命令、当前实际输出／退出码，纠正inspect派生基础字段及Skill范围标题；不提前发布未来命令 |

上轮四项确定性静态发现仍有真实代码依据，但原设计有三处不足：关系类别改名没有覆盖当前采用引用形状；多主体只有未完成声明、没有可迁移协议；局部隔离只关注Refiner／Overlay，未查发布末端。材料可见块与物理引用块的冲突也未被首轮完整列入。

## 代码不匹配矩阵

代码短名均以`src/main/java/org/sourceanalysis/app/`为根。下表是当前工作树的静态可达性与目标差异，不表示已证明具体历史业务结果受损。AUD-01—13沿用首轮定位；新增14—16是本轮补出的当前路径问题，不是新增三个原始Backlog编号。

| ID／性质 | 当前实际链及静态反例 | 应修改的最薄位置／边界 |
|---|---|---|
| **AUD-01 补文选材缺陷** | Hydrator `invocation:541–557`在mask后计实参；`find("x")`、`find((id))`可被当0实参。direct与recursive都消费此计数；`113–117,170–175,623–627`又以arity等号漏可变参数候选，虽catalog与恢复声明已有varArgs。Support尚无递归方法的完整调用表 | 优先准确已存site／实参；复用现成varArgs修候选过滤。缺实际关联不伪造，不否认已有声明事实；同arity及可变参数候选均保留，泛型无可靠事实时未决。不是重载解析器或确认调用证明 |
| **AUD-02 恢复来源重复** | Hydrator `merge:705–714`对字符串方法键数组使用对象字段读取辅助函数，不能识别已有同键 | 按字符串值稳定去重，保不同上游与首次顺序；不把来源台账收益冒充正文减量或业务纠正 |
| **AUD-03 阶段规则不完整** | Validator `625–639,697–780`专门阶段检查只接B；覆盖顺序用pointer字典序，2→10可能误拒、10→2误放；同binding/context不证明互斥guard会发生覆盖。LOCAL也能给valueStages | 同量typed地址内比较数值下标，L/B共用纯机械stage／summary规则。源码顺序、条件路径和完整出口仍需既有索引／原文证明，不造CFG，不以排序修复宣称算法完整 |
| **AUD-04 审定类别到目录断裂** | Supplement `76–77,342–429`准links／顶层properties；`apply`→Overlay `applyAdd:1587–1605`按原类加根；EffectiveCatalog `794–865`不允许这两根，最后typed重开失败。普通BUILD另有links→relations转换，不能替证此链 | 在正式采用桥分别保原答／原决定地址和有效relations地址，联同AUD-15核当前引用。独立属性无准确嵌套落点时逐条拒绝，不先造非法根或猜owner；正确独立兄弟保留 |
| **AUD-05 固定端点消费与多主体限制** | Assembler `1352–1369`及P10 Consumer `1070–1085`要求一个CURRENT；此外Assembler `770–838`已支持页面固定对，P10 `1019–1029`却重选BACKEND_OPERATION，即使每页仅一实体也可失配。relationBindings不是LOCAL实体槽映射 | 先对齐现有recipe端点及旧backend回退；再迁入side具体定义允许集→同次R关联→B／P10同一端点。后者须版本化迁移全消费者，不能只删if或按名称取第一项，不能称现已解除 |
| AUD-06 P10传递冲突保护缺口 | Consumer `774–844`按同一pair判冲突，再于`672–686`union；同A/B、同B/C、异A/C可落同组。旧v1 Consolidator／T04另一内核已有保护不代表P10也有 | 在现有等价分组上先查全部已接受DIFFERENT再产代表；冲突合并不生效，原实体和独立组保留，不自动语义判同异 |
| AUD-07 未开放能力的启用前风险 | Overlay `rewriteRegisteredReferences:1447起`、`referencesFrom:1715起`等仍偏早期links。新正式审定入口只准ADD，SAME／ISOLATE未开放 | 维持关闭；真实relations、嵌套属性、owners和formula入边须补独立反例。不要把此将来风险与当前ADD漏检混在一起 |
| AUD-08 来源角色闭合缺口 | Reader `550–607`核canonical、逐行摘要、唯一ref和数量，未独立按角色闭合ref→准确值／task／scope；只有inputSha不能还原private期望目录 | 先明确fresh Reader可重建的base／导入证明／review及source见证锚，再核有限required集合和值；不能以待核行自证，合法extra保留，锚不足或未知角色未证，不造全业务充分性证明 |
| AUD-09 任务分母闭合缺口 | Reader `requireExactScope:1068–1087`只核task在manifest及已有outcome无重复；ReadCanonical不凭空补答，且同task可同时有canonical／private原候选 | 逐逻辑任务登记真实处置及多来源候选，不能把一行处置变成只许一条原答。缺答／无B不伪造成功或NO_LINK，历史允许范围不静默改写 |
| AUD-10 正常速度未在两层同样保证 | `adapter/cli/OntologyConfiguredRuntime:1869–1895,2038–2125`第一层serviceTier=null，refinement为default；`adapter/provider/ProcessCodexSubscriptionCommand:185–190`仅normalRefinement显式禁fast | 新增第一层同样明确实际参数和冻结身份，旧null按旧身份读。null不等于已使用fast，不因速度变化重跑395或伪造精确复用 |
| AUD-11 全局内存／吞吐开放 | `OntologyConfiguredRuntime.prepareV8:1418–1514`先完整材料／manifest后选区；recipe仍带完整sourceSet，canonical重开仍有大payload。既有局部优化已实现 | 数据先证真实命中、驻留与重复物化，再薄修。不同执行路径、wall、RSS、累计分配、模型MB分别计；不跳fresh来源核验，不承诺未经实测的内存／时间倍数 |
| AUD-12 调用／算法producer能力上限 | Validator `1201–1263`自动CallPair只CANDIDATE、statementRef未决，algorithmCoverage固定NOT_VERIFIED；B虽有CONFIRMED／VERIFIED消费门，当前producer并不能产出相应证明 | 明确候选边界；有限提升须接同源物理调用／有序实参／精确Mapper语句及成熟控制索引，不以放宽门、同名或完整正文替证 |
| AUD-13 自动关系卡未完成 | History、Projection能读显式已核卡和relationBindings；普通新meaning描述不会自动成为完整字段链、条件、动作和结果 | 复用具名补读／采用；关系存在、可存重开和卡片完整分别验收。不从同owner／同名称编联系或审批，不把类别修复当自动业务解释已完成 |
| **AUD-14 发布末端破坏局部隔离** | Refiner `522–542,628–639`可保存已结束局部失败、raw=NOT_AVAILABLE后返回；Executor `351–409`在Overlay之后对所有requestStarted=true要求COMPLETE，否则整批发布前抛异常。Refiner `656–680`也可能从非COMPLETE捕获对应的reply解析出response，故不能仅按捕获状态放行 | 沿真实终态、response／structureValid及捕获状态区分失败，保失败分母及私有原件；完整成功raw仍严核，独立成功结果可发布。shared来源／认证错误仍停止，未知不重发、不报完成。不能仅测Refiner返回列表 |
| **AUD-15 已开放ADD引用形状漏检** | 当前Material `519–578,618–629`的rules／effects用owners，metrics用formula.operands[].key；审定ADD `1763–1802`仍查旧字段，缺字段即跳过。记录按(category,key)区分，裸key还可能跨类别歧义；封闭根不能补此保护 | 在现有采用桥显式分派旧／当前有限形状，核typed引用及依赖；允许类别内不能唯一解析则局部隔离，不取第一项。普通BUILD `609–650`不可替证ADD；不能强套当前Schema删历史合法形状，也不扫描任意字符串 |
| **AUD-16 可见／可引块及上下文不一致** | Preparer `2053–2064`直接拼非连续段；Validator `180`只限quote在一个segment，`183–192`的before／after仍可跨物理间隔消歧。模型既可能照抄拼接处被拒，也可能以假邻接上下文定位 | 可见块、quote及整个消歧窗口同一物理块，复用范围和UTF-16／CRLF映射；间隔标记均不可引。表示变化同验proof、ref、Schema、指纹及Reader，不放宽quote或追认旧答 |

**实际影响的边界：** 14影响可交付性，15影响归属／公式连接的机械正确性，16影响材料易读性及引文／消歧窗口的物理一致性；它们不直接证明模型发生泛化。05既可能阻断多主体关系阅读，也可能在P10错失已固定的页面端点。上述路径都未据此逐项重审390份候选，不能给出新的幻觉率、泛化率或受损数量。

追加的全仓入口／命名矩阵如下。它包含当前入口缺口与明确待实施目标，不把它们全说成现有业务错误。

| 专题 | 当前代码事实及消费者 | 修订设计与边界 |
|---|---|---|
| CLI-01 阶段发现 | 正式main先强制`--config`及操作；裸help／version／能力发现未接；内部Picocli不是该入口 | 唯一main薄只读能力视图，零Store／工具／Provider；只列真实支持能力 |
| CLI-02 四kind外部控制 | single执行LOCAL，catalog内部DAG执行其余三种；没有kind范围调用／逐任务状态。内部subset不是公共合同 | 新冻结选择及结果／前置观察合同，保原范围／预算和默认DAG；不只添参数后仍运行全catalog，不新增自由选题轮 |
| CLI-03 输出与诊断 | 本体仅runId／lifecycle两行、内部原因折叠CONFIGURATION_INVALID；技术输出组名不全等于artifact文件key | 投影真实结构状态、计数、问题及准确查询键，执行／范围／语义分开；安全原因不泄私有信息，不新建失败解释框架 |
| CLI-04 局部及失败读取 | 结果已私存不代表公共可读：single无artifact键；FAILED本体被LocalAgent挡，artifact整件超限且无按task视图 | 受限摘要／实际已存结果读取贯穿Reader→Agent→CLI；新查询合同明确范围／字节与完整性，不开放任意路径／raw |
| CLI-05 补读自动化边界 | `readRequests`只有Schema，无调度consumer；外部冻结plan和预置recipe三轮纠正确已接通 | 先明确外部Skill／程序／模型职责；补源须同源、具名、确入新请求；通用dispatcher未做不能冒称自动闭环 |
| CLI-06 旧默认链边界 | 当前技术材料不能据此认定已接旧Activity state；render只历史report，图走大写`ONTOLOGY_VIEW_HTML`；HTTP／其余Source Agent仍占位 | 默认Activity／Process和旧读保持；准确说明支持分支，不为“全链”补假产物、恢复旧报告生成或扩其它Agent |
| CLI-07 材料生产／消费合同断点 | 当前assemble-materials走CodeReadingMaterialSet／publishTechnical；本体Adapter走EntryEvidenceReader及入口证据v1/v2。没有当前CLI产出该格式的接线证据 | 先核实际类型／producer／来源；用已保存上游及现有材料能力薄接准确入口证据输出并真实发布／重开，再教Skill串。Reader存在不能替证producer，已有395入口证据不重写 |
| NAME-01 说明缺少职责 | 当前P/T/R/L简称跨命名域重用，实际BUSINESS_BINDING提示仍写“真实R和C”，部分limits含实施号 | 先修设计主表／标题；实际文案／提示后续获准同改指纹及真实请求，历史实文保留 |
| NAME-02 Java职责名过窄 | SingleEntryExecutor共用四kind，PairDiscovery调度非LOCAL；requireR1及step05输出工厂依赖旧步骤知识 | 有限改为任务执行器／发现协调器、代码采集／持久化／材料语义helper；准确类／codec／调用／测试一起改，不改变业务逻辑 |
| NAME-03 历史身份不能混改 | 四kind本已是完整语义值；step05Reference／路由／journal phase／8个key和module地址参与冻结及严格重开 | 展示／Java职责名与wire身份分开；不批量改目录、Schema、短记录ID或历史原答，不造兼容别名或新阶段引擎 |

## 测试缺口

本轮只读测试，未运行。待补用例已写入[验收§13](../modules/evidence-ontology/acceptance.md#13-代码先读审计的待补回归)，只运行后续修改直接覆盖的检查，不启动全仓套件。

| 现有证据／测试 | 缺少的关键反例与继续门 |
|---|---|
| DirectedHydration | 真字符串／全括号／多实参；缺参数字段与真实零参数；同arity重载必须断言准确非空集合，原数量相等断言可能两边都为0；可变参数零尾、展开尾、数组实参及关联未保存边界；来源键稳定去重 |
| P07阶段检查 | 至少11阶段、2↔10；LOCAL与B分别覆盖纯机械规则；互斥guard、默认仅部分路径覆盖、异步／局部字段不误证全序 |
| Supplement／Overlay | links源地址到relations采用地址，独立property早拒＋正确measure保留＋依赖者拒绝；旧／当前形状、矛盾混形、owners及formula悬空／错类别／跨类别同key；新依赖码进入有限延期，正反序有效集合一致；正式apply／保存／fresh Reader／关系抽屉 |
| Refiner的malformedSibling | 畸形JSON但raw完整不覆盖NOT_AVAILABLE／CAPTURE_TRUNCATED。新增一成功＋一已结束无完整raw，必须经过Executor最终发布；成功声明缺raw、shared来源错误、未知STARTED也分别覆盖 |
| Preparer／Validator | 实际发送A/B有物理间隔且边界可见；块内quote和上下文可用，跨块quote或完整before＋quote＋after窗口均拒绝，含CRLF映射；Schema／source map与指纹准确变化，不能仅测试原文件SHA |
| Planner／Assembler／P10 | 现有页面固定对各一实体、无backend LOCAL仍正确消费，旧backend技术对兼容且不替换固定side；新版多主体side允许集与R关联贯穿B、P10、来源和重开；旧v1拒新形状；无效／未决关联不删独立关系及C。脚本证明接口不证明模型业务选择正确 |
| P10／Reader／Provider | 三节点SAME/DIFFERENT冲突；合法行数和hash下错角色／错来源；任务缺答具名处置；两层真实正常参数及旧null兼容。现有其它消费者通过不可替证 |
| 历史36项及性能收据 | 保留原批次实物；不算本轮新通过。新性能修改先核执行命中，再串行测正式链路wall／RSS与业务、来源、原答、数组顺序守恒 |
| 正式main／CLI摘要 | 无客户配置的帮助／能力发现、真实parser支持的JSON、未保存错误与已保存失败、输出组到准确文件key；不能只测内部formatter／注入式CLI |
| 技术材料到本体交接 | 当前阅读包不能只换key当入口证据；真实组装入口→准确artifactType／schema／producer／owner→新进程Adapter，错格式／来源零Provider。已有395保存材料复用不等于新源码全链已通 |
| 分kind执行与观察 | 冻结原范围、真实依赖、缺前置不暗启其它kind、逻辑任务与启动分母、未知不重发、局部结果安全查询、partial不伪造完整目录；跨新进程核同一合同 |
| Skill与命名迁移 | 用实际命令返回引用接下一步、阶段结束／阻断解释可追溯；内部Java改名不动wire，Prompt变更指纹准确改变，历史读取／默认分支／图artifact保持 |

“机械可审”“原文支持”“业务口径正确”“正式准入”分别判。SCRIPTED控制、静态反例和历史实测也分别判；本轮没有运行Java反例，不称RED／GREEN。

## 环境边界

- 生产范围是本Source Code Analysis Agent的本体显式分支及实际共享消费者，不是整个RAGFlow仓库。83文件重新全文阅读，103份模块文档重新全文核对；精确覆盖与阶段摘要保存在workspace。所有大历史业务JSON、395份结果和真实源码库存没有再全量加载。
- 本轮保护源／测试／资源／构建共1,061份，最终逐摘要验证；没有新代码、测试、Prompt／Schema或配置。本轮未写旧模型档位、失败、候选、WITHHELD及395／53／1006历史实物；未重新加载它们，不把此操作边界称为一轮新的全量逐字节守恒验收。不得把历史Java生产改动与本轮仅文档混淆。
- 本轮零测试、零构建、零业务模型、零395重跑、零JDT／前端／SQL分析或客户工具；不能证明所有历史泛化、数量、关系、引文或状态问题都已解决。独立审查使用当前开发对话，非新增业务识别任务。
- 追加CLI／命名审计也没有执行CLI或客户配置；launcher／Skill及运行工具目录另19份受保护。跨仓调用检索不能扩大成RAGFlow、前端、备份或其它Source Agent已逐字审完。真实Agent只有五方法，指导文中的validate／trace目标不当成现存API。
- 第一层按configuration中的准确prepared source重开；refinement实际basis来自指定v2基线，不以另一个本机路径或configuration.source替换。来源检查、身份合法与业务材料充分分开。
- 本地1,048,576是Java UTF-16字符门，profile另有UTF-8／输出余量；这些不是服务token计数。没有新服务调用，不能承诺所有max_output_tokens已修或同因。
- 读取薄改的45.570→23.761秒／3.232→2.188GB与未命中该Adapter的零任务refinement15.62→20.39分钟／9.500→8.951GB保留各自历史范围。全局性能没有新实测结论；累计分配不是活堆或RSS，程序后台产物大小也不是模型上下文。
- 本轮设计仍待审。没有获得生产修改授权；多主体端点属于明确合同迁移，不把它当作四个小修中的一行if；完整调用／算法证明、新SAME／ISOLATE及自动关系卡仍未开放／完成。

## 建议修复顺序

| 顺序 | 范围与原因 | 必须证明 |
|---|---|---|
| 先固定基线及具名影响 | 复用395处置、真实原答和原5入口／2包对；区分材料、校验、采用和性能变化 | 不重展开2314；不改旧原答／发布或把历史输入当精确缓存 |
| 先修材料一致性和可达小错 | AUD-16与01／02／03：可见／可引块、参数候选、来源去重、有限阶段机械检查 | 真实Provider前请求与坐标一致；正反例非空；L/B各有实际消费者，阶段排序不冒认完整路径 |
| 打通采用和发布的保护 | AUD-04／15／14：完整关系采用桥、当前typed字段、局部失败贯穿发布；这些比继续加提示更直接 | 正确兄弟到fresh Reader仍存在；错误归属／操作数拒绝，失败不伪造raw，未知不报完成 |
| 补来源／范围／冲突门 | AUD-06—09；新SAME仍关闭 | 角色和值准确闭合、合法extra保留、缺答具名；传递冲突不合并原实体 |
| 单独审批多主体合同与正常模式 | AUD-05／10；R在原固定用途内选准确端点，B/P10消费同一绑定，不额外扩任务 | 完整消费者迁移与旧版读取；脚本控制、真实语义增益分别验，不能许诺模型100%正确 |
| 接阶段CLI与有限语义命名 | 依新阶段交接设计补控制／观察，再扩同一Skill；先有限Java职责名，身份迁移另审 | 正式main、实际parser、outcome／Reader及新进程一致；默认DAG保留；不以文档或类名变化冒称独立阶段已可用 |
| 最后按命中数据处理性能 | AUD-11；已完成的局部机制不重复做，12／13能力边界不假关闭 | 正式相同路径、完整结果／来源守恒及wall／RSS实测；无收益如实报告，不因重构方便削来源核验 |

这是一轮审计与设计修订，不是可执行实施计划或已完成的Java修复。后续按用户要求先审定设计、再列逐文件／测试／版本及工时计划，获准后实施。
