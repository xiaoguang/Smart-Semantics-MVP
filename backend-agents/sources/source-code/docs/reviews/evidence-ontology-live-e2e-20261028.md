# 真实Luna端到端：执行与验收记录

状态：本轮模型运行、正式发布、新进程普通CLI导出及有限页面复验已结束。工程导出通过，业务语义验收未通过；395项不是全部识别成功。所属[计划](../plans/evidence-ontology-live-e2e-20261028.md)及[生产设计](../modules/evidence-ontology/business-view-derivation.md)拥有范围与合同。

实际交付为[真实Luna端到端候选HTML](../../.workspace/business-view-live-e2e-20261028/share/业务本体全景-真实Luna端到端-20261028.html)，11,421,545B，SHA256 `af215cb7251a123ff836bb1c39a9de2f4f1ddcc5b0935ede6789c5e4d76609e9`。它由正式artifact命令生成，没有拷贝旧审定图或手改业务答案；不是上一轮实验图的同质量替代品。

## 与上一轮的区别

上一轮零模型生产回放，已核业务内容与实验一致，独立HTML逐字节相同；其输入为历史原答与已接受决定，只证明迁移、保存和展示。本轮旧答仅作逻辑对照，未作为新回答或手工业务后像。冻结证据、Reader及来源核验复用，不重跑JDT、前端／SQL分析或客户构建。

本轮程序生成范围395项，成员与历史逐项一致：LOCAL93、REFERENCE205、COMPUTATION31、BUSINESS_BINDING66。背景2314未派发。核心原五入口／两包对是其中99项，不另启动99次。

## 实际运行、预算与终态

| 运行 | 实际处置 | 不能据此声称 |
| --- | --- | --- |
| LOCAL `902e04e57e7645e078c250d339a54691e5d45156722d4d5ff9f9bb44390d6988` | 93次新调用，93完整回答，结构有效93，整答合同完整0 | 93份都业务错误，或都语义通过 |
| CATALOG `49dafae4b10788d46437c4335bdf3e2b0b4428238baa2d43e04d7b251da73fb0` | 302终态：224回答、2 Provider失败、76未调用；结构有效224，整答完整89 | 阻断就是无业务关系，或空量绑定就是识别成功 |
| 定向补读 `afdfdfeb7c47a06b3fad061d9d71c63a8da3b1237f13af1fa7613aefacedc08f` | 4次真实新Luna回答全部返回、结构有效；producer-v8已发布 | 四个业务问题已修好、自动采用或已全语义审定 |

合计323次物理启动，321份完整新回答，2次Provider失败；主395项另有76项未调用。4次补读不是新增四个主范围职责。495总上限保持，余172；starts／observed／finished均323，原957份预算事件摘要保持。最初6并发，实际首层子进程核gpt-5.6-luna／low、fast、ChatGPT登录，无API key降级。四次补读的started配置fast=true，返回身份相同；没有采到其短暂子进程argv，不将旧样本冒称为新采样。

核心99项：77份回答、22项未调用，其中34 LOCAL、26 REFERENCE、2 COMPUTATION、15 BUSINESS_BINDING；整答合同完整20。核心语义未全部通过。

## 未调用、失败及空任务

76未调用中：66容量门（36 R、30 B）；其余10为MISSING_REQUIRED_SOURCE 2 B、NO_LITERAL_CANDIDATE 5 R、UNRESOLVED_SOURCE_OWNER 2 R、UNRESOLVED_USE_PAIR 1 R。2026-10-29按保存终态重计，订正原容量子项34 R／32 B；76和66总数不变。两项MISSING_REQUIRED_SOURCE不能直接认定缺源码：B装配也用此代码报告缺snapshot或endpoint proof失败，当前终态没有保留具体分支。没有prepared snapshot的任务不能伪造实际阅读包／物理菜单。4次定向补读只核确有当前来源的目标，不代表已恢复76项。

两次Provider失败保留：一项C完整输入61,261B／Schema27,902B，传输日志77,659空白行、约101万空白字符后max_output_tokens；一项R完整输入853,168B／Schema82,024B，tokens-used0后同名错误。不能把它们归为输入超窗或业务幻觉；均在核心99之外。

34份SUCCEEDED的B逐项核：实际Schema固定／required绑定项为0，原答bindingResults均为空。Assembler从R.validReferences生成availableBindings，可以空集仍派发。真实R回答有41条raw绑定、分布22份，但有效关系引用为0；上游raw存在不等于下游可用。34次空回答不能计为量与指标完成。后续薄修应区分已证NO_LINK、无可用前置及漏识别，空绑定不启动无意义调用；本轮不回写旧状态、不补关系凑数。

## 新补读输入与Schema修正

四个目标由本轮真实typed记录与同源物理菜单产生：两条采购来源关系、供应商付款、调拨库存。没有预写实体／关系后像。物理来源菜单416／249／181／211项，均无physical gap。

实际长key重复枚举使旧Schema达352029／215711／457703／525977B；单来源scripted fixture未覆盖此规模。新增显式plan-v7／private-v15，根$defs共享完全相同字符串枚举；原文、key、槽位和约束不变，旧v6／v14无marker字节保持。新Schema分别38913／27116／33239／33626B，真实Provider四次全部接受。不是裁剪源码或换模型。

| 目标 | 实际完整输入B（含217B包装） | Schema B | 原答B |
| --- | ---: | ---: | ---: |
| 调拨库存 | 519710 | 33626 | 14240 |
| 供应商付款 | 541947 | 33239 | 19812 |
| 采购关系一 | 1107598 | 38913 | 5282 |
| 采购关系二 | 1083356 | 27116 | 4676 |

字节和Provider字符门不同；后两项超过1MB字节但通过实际字符门并取得回答。不能据此认为首层66项容量问题已解决。LOCAL全体完整输入0.079312—0.518931MB，不是系统联合请求上限。

## 实际业务结果与机制边界

- 三个采购名称仍分别存在。补答明确写了“采购订单引用请购单”“采购入库单引用采购订单”，没有将这两条文字合成通用单据；但端点用了中文名称而非candidate引用，不能称正式具体关系已闭合，更不能保证全体无泛化。
- 新v2提示约1.2KB，没有清楚规定唯一对象引用；菜单同时含key／shortKey，Schema允许自由字符串。实际TaskSpec与Overlay接受candidate.key，不能与shortKey互换，原文所说“使用candidate.shortKey”并非当前实现，现予订正。Overlay还要求端点实际存在有效对象目录。合同表达／消费不一致是工程问题，不能全归模型能力。不能由程序按名称猜补端点。
- 调拨定义了单据和明细，并给商品／来源仓库／目标仓库关系；后三条使用未定义局部key被隔离。付款给了字段链，但部分owner无定义，欠款回写又写成last_debt→id连接，需要区分写值效果与标识引用；不能自动当可靠外键。
- 发布的新增候选为3对象、1关系、5量、2指标、1维度、5规则、0动作；98问题=78主范围缺答＋20新增局部问题。20为端点9、归属5、引文4、明细父项1、操作数1。这不是全体本体数；首层317份原答另行投影。sourceReviewed只代表物理字面依据，不是业务语义通过。
- 当前v2仅BUILD；旧v1 protected PATCH不能当作新v2已闭环。没有为取得表面成功而追加不受保护重试、重置三次额度或自动SAME。
- 新v2 sourceBodies只有正文／语言／身份，sourceUses角色全部SOURCE，没有清晰代码单元／页面标签或necessaryLinks导航。代码正文仍在，导航表达缺口已确认；对业务遗漏的因果占比未做A/B，不能夸大。

引文样本68处中62处引文本身唯一，但contextBefore／After错位、重复或填反；6处不在声明正文，不能把全部诊断当业务幻觉。补答120次support使用107唯一、2多命中、11不在声明body；其中4仅空白等价、1在另一来源、6不在任一发送正文。未据此改原答或放宽物理来源门。

## 正式发布、内存与恢复

CATALOG原8GiB命令在canonical安装重编码时OOM（不是模型上下文）：2373.20s，RSS8.351GB。226次调用已终态，恢复不再发模型。窄saved-outcomes-only模式严格重开同run终态；缺终态在预算／started／Provider前拒绝，Provider另设deny。12GiB受限恢复983.98s、RSS9.004GB，原678任务文件／959预算文件摘要保持，按官方状态转换完成原run。不是整体内存已解决，也不是原CLI未中断成功。

| 操作 | 耗时s | 峰值RSS B |
| --- | ---: | ---: |
| LOCAL start | 279.49 | 7256694784 |
| LOCAL execute | 1652.94 | 7390175232 |
| CATALOG start | 446.98 | 8286769152 |
| CATALOG execute（OOM） | 2373.20 | 8350916608 |
| CATALOG同run恢复 | 983.98 | 9003749376 |
| 新v7 start | 1867.70 | 计量包装sysctl失败，不填准确RSS |
| 新v7 execute／发布 | 2193.81 | 9481728000 |
| 首次正式HTML查询（失败） | 528.53 | 9508397056 |
| 保留异常的同artifact诊断（成功） | 2243.24 | 9989832704 |
| 修复后普通CLI独立HTML查询（成功） | 2220.55 | 9233686528 |

v7 start已真实QUEUED，shell exit1只是time包装最后sysctl被拒，不能写准备失败。v7 execute真实exit0；发布五文件中catalog209.55MB、source-map217.60MB，属于程序载荷，绝不是模型上下文。正式查询线程可见多次openScopedRefinementBase→readScopedCatalog→Input.deepCopy；重复重开仍严重，不能将模型十几秒当整体工期。

locator原文也重复：416／249／181／211 locator各对应86／81／57／63物理文件，保守重复8.45／3.54／2.37／2.80MB；存在但未证明主导9GB。该优化已明确延期，不在运行中改source wire／重冻配置，不取消来源核验。

## HTML消费者与当前继续动作

前两次普通CLI只返回CONFIGURATION_INVALID（528.53s、877.22s）。同artifact组合的W诊断曾成功生成11,060,884B HTML，不能代替普通CLI验收。第三次保留同一公共入口，仅在私有catch记录异常，在688.27s、RSS8,907,870,208B复现；真实栈落在validateV2ReadingEvidence:2251的重放catalog比较。

随后流式读取已发布候选，按response-local地址归属4份实际outcome，55处sourceReview.receipts全部重放定位；8处、2任务仅blockRef/sourceRefs/blockRefs/registeredHints排列不同，三集合及完整配对相同，文件、SHA、物理与投影位置、长度、引文和sourceKey不变。readingBlocks经Map.copyOf丢失稳定迭代顺序，首block和来源数组随进程变化，导致误拒。观察未改任何原答或发布件。

修复仅在v8核同未采用候选：receipt数量与顺序、业务数组、状态及物理字段仍严格；只允许完整唯一source/block配对的排列变化，拒绝增漏、重复及拼接歧义，不复制整棵catalog。v2专用定位按已签发readingBlocks数组稳定遍历，旧v1入口不变。strict-delegate seam真实RED为4项/1fail；最终23项GREEN，包括13项MaterialV2、3项共享Schema、6项出处反例、1项实际CLI scripted E2E（35.23s）。最终普通CLI使用单独37-class正式修复覆盖层，未包含私有catch记录器，真实大结果导出exit0，2220.55秒，峰值RSS9,233,686,528B、footprint13,868,068,864B。不能用先前失败命令的688秒与完整成功命令比较并宣称性能改善；内存整改仍未完成。

已排除误改方向：BusinessRefiner.persist先写后读canonical outcome并返回persisted，首次Overlay与Reader均使用该规范响应。本次不能恢复raw对象字段次序，也不能放宽receipt数组顺序；完整raw仍逐字保留。

浏览器实际检查发现：局部scope只筛边不筛全景节点；多数LOCAL指标的标签在businessQuestion，fresh公开白名单未保留标签，模板未读取已有公式说明。这两处经中性RED后，精确投影已有字段并建立显式局部图，11项相关检查通过；没有手写业务答案或修改v6模板。另实际一条“采购入库单关联采购订单”解释指订单，typed端点却指采购明细，另一条指向结算账户，这是数据错配，不能用展示掩盖。

正式HTML含395条对象定义、298条关系记录（其中272条形成闭合图边）、87指标、484属性及100个来源分组；395对象定义不是395个唯一业务本体。未做新SAME、不能复制旧27类型图或按名称消重冒充成功。原始定义、重复用途和NOT_ADOPTED／WITHHELD保留。

`final-html-conservation.json`逐值核对先前公开字段均保留、全景图完全一致，100个分组的图只含显式关系及其真实端点，指标非空业务问题均有标签；未发现本机路径、完整请求或raw等私有标记泄漏。这是投影守恒，不是业务判同或395项语义验收。

实际浏览器覆盖采购、供应商付款、调拨库存三个分组：采购分组从全局395节点正确收窄至5节点／4边；对象能打开属性；指标单列、可打开已保存公式和说明；财务及调拨的关系目录能打开准确字段。仍确认以下边界：采购关系文字指向订单，typed端点却为采购明细；LOCAL明细尚未统一收进主单；部分关系没有可显示的条件／动作／结果，不能用页面补句弥补原数据缺项。调拨图上鼠标点击“调入仓库”实际命中商品，精确键盘Enter和关系目录打开正确关系，是已有SVG几何命中问题，并非该条端点数据被改。控制台未发现error。未声称100个分组均已逐页人工点击或所有按钮均已验收。

## 直接验证及实物

只运行直接选择器，不运行全仓套件。saved-only3/3；fresh投影／reference3/3；fast argv选择1/1等较早直接结果分别保存。最终源码状态的出处／Schema／实际CLI scripted组合23/23及展示组合11/11通过，共34项不同的直接检查；没有把重复执行相加为额外测试。日志为`v2-source-proof-replay-green.log`与`fresh-display-final-source-state-green.log`。真实大结果普通CLI的exit0另由`v7-final-formal-html-export.stderr.log`及`final-html-conservation.json`确认，不以scripted通过代替真实运行。

完整请求／Schema／原答／source／构建与预算摘要、失败日志、395逐项处置在本模块.workspace/business-view-live-e2e-20261028。公开share与私有journal隔离。关键收据：catalog-recovery-conservation、core-terminal-observation、after-v7-budget-conservation、v7-live-reading-observation、v7-published-record-observation、v7-quote-failure-classification、v7-navigation-contract-observation、v7-html-diagnostic-result。

最终交付校验在`closeout-preservation-final.json`：678份CATALOG started／outcome／raw、957份此前预算事件及37个最终运行类摘要均保持；账本starts／observed／finished均323，正式发布后新增启动0。最终HTML与普通CLI stdout摘要相同，未手改内容。`final-browser-check.json`记录实际交互范围及未通过项；`final-browser-stock.jpg`为关系目录打开调入仓库详情的实屏。share仅保留正式单文件，早期空导出文件及诊断页移到私有receipts，未覆盖失败历史。

执行通过、来源合同通过、候选可展示、独立语义审定和正式准入分别判定。本轮已完成有真实模型调用的运行与候选交付；仍未满足全范围识别和旧审定图质量的验收目标。76项未调用、2项失败、34份空B、typed端点协议、LOCAL明细投影、判同与量／状态语义继续开放。完整来源与原答保留，不能以本次交付关闭这些义务，也不能把4份补答算成4个额外主任务成功。

针对“成功实验为什么没有在新识别复现”，后续只读对照和待审提案见[新识别薄整改设计](../plans/evidence-ontology-fresh-recognition-thin-remediation-design-20261029.md)。它区分旧已审派生与新候选投影、实际模型错地址、引用协议断层、空任务、明细消费者及1MB程序硬门；本次没有为分析重跑395、修改生产或新增模型调用。
