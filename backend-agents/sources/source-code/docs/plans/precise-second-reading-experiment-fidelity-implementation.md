# 第二轮精读实验协议保真：薄修正实施与验收计划

> 执行时使用 executing-plans 或等效逐门实施流程；直接反例失败 → 最小实现 → 定向检查通过 → 同步设计。用户已批准执行F0—F3；指定工程链路与4次有限真实观察已完成。模型稳定性未获证明，候选仍NOT_APPLIED。

**目标：** 撤回未经实验验证的模型协议扩展，使生产READ和盲读看到与原实验相同的完整输入、提示词和Schema，同时保留独立记账、正式保存及新进程重开。

**架构：** 复用现有五个生产拥有者，在明确的新私有合同中分开原生执行身份与模型输出身份；模型包沿原保存请求机械构造。原两份候选各自NOT_APPLIED，不合并、不自动采用、不做业务语义校验。

**技术栈：** 现有Java17、CanonicalJsonCodec、原Provider/Loop/Store/Publisher/Reader及定向JUnit；4GiB堆。

**依据：** [生产详细设计第10节](../modules/evidence-ontology/second-reading-precise-identification-design.md#10恢复实验模型协议最薄修正设计) · [只读诊断](../reviews/precise-second-reading-experiment-production-diagnosis-20261119.md)。归属[原精读实施计划](second-reading-precise-identification-implementation.md)，不删除此前执行、失败、检查或质量未通过记录。

## 已经核清，不能再扩大假设

增加旧答引用的实现依据，是设计§4.4的“本答或既有目录”和Composition→Material→Schema的引用目录通道。没有证据证明这是复现实验所必需；原Schema文件未改不代表输出许可未改。纠正设计依据，不以自造含旧引用的测试追认必要性。

设计阶段从保存材料、真实首轮prepared请求静态复原两件完整模型包：当时模型调用0、Java0。随后实施已通过实际消费者、正式CLI及4次新调用，见下方实际门。[静态回执](../../.workspace/precise-experiment-fidelity-design-20261119/static-wire-reconstruction.json)及[独立Sol接缝检查](../../.workspace/precise-experiment-fidelity-design-20261119/seam-check-sol.md)。静态推演自身不是生产消费者或正式发布证据。

实施前消费者存在以下机械耦合，不能只删旧菜单：Material要求根taskRef=原生taskKey；Loop每阶段写根taskRef并依赖根scopeRef；Refiner再次校验上述等式。实验没有这些根字段，两次独立读使用同一scope.outputTaskRef。新分支必须逐处接通。

## 修改清单：五处逻辑接线，另同步一处帮助文案

| 文件 | 最小修改与实际入口 |
| --- | --- |
| `OntologyReviewedComposition` | 在preparePreciseSecondReadingGoals及对应新分派中按已认证原request派生实验包；sourceRun取task真实owner；冻结Schema身份；新配方重建和分侧保存，原答不换号 |
| `OntologyRefinementMaterial` | 新合同prepare/parse；模型input四字段；原Schema机械身份替换，不追加当前首轮目录；引用检查用scope.outputTaskRef，request.taskId仍取原生taskKey |
| `OntologyRecordCorrectionLoop` | executeScopedLive、liveStageInput、liveRequireFrozenContext及恢复仅新合同分派：不向模型包写根taskRef/scopeRef；整包相等，原生taskKey/阶段在sourceMap中保持唯一 |
| `OntologyBusinessRefiner` | execution的scope/task认证仅新合同改为“原生taskKey + 已冻结模型scope.outputTaskRef”双绑定；保request.taskId=原生taskKey、范围、normal配置及预算认证 |
| `OntologyConfiguredRuntime` | 新私有合同的准备、冻结资源、计划分派和查询/重开；冻结presentationIdentities，复用现有source owner定位，不加公共CLI命令 |
| `SourceAnalysisCliCapabilities` | 仅同步新读法示例、旧扩展读法只读说明；无新增CLI命令或执行分支 |

新增一份固定任务前缀资源，保留旧read.zh.txt字节；扩展已有`OntologyPreciseSecondReadingTest`、`OntologyPreciseSecondReadingConfiguredRuntimeTest`、`OntologyBusinessRefinerTest`及Capabilities直接测试，保留两件真实金样及中性数据。项目Skill引用已同步新LOCAL合同、准确声明及旧模式只读，未宣告R/C/B迁入。

**不预改：** 采集、首轮Schema/提示、WireContract、ScopePlanner、Provider、Store、Publisher、ArtifactReader、Core、全局存储、模板和页面。已有读取链只需经Composition新配方重建，未核到这些文件必须改的证据。不得新造执行器、阅读层、Schema注册服务器或业务修法。

## 协议不变的准确含义

- 同一金样的模型input、systemInstructions、outputSchema、presentedPrompt须与实验逐字节相等；不能仅比较两棵材料子树、Schema构造器或删去差异后说相同。
- 同一用途READ/CHECK上述四项也完全相同，CHECK看不到READ。
- 原生request.taskId、taskKind、run、stage、存储键和预算角色保持准确、互相独立；已核Provider不把前两个本地标签拼进presentedPrompt。
- scope.sourceRun/sourceTaskRef/entryIds/useRefs由真实来源取值；model outputTaskRef沿实验SHA算法，同scope两角色相同。candidate.taskRef是该模型身份，侧槽同时明确保存原生taskRef/outputTaskRef及response摘要；同号路径只在该份原答中解释，不按model taskRef把两答合成一份。
- Schema从原首轮实发Schema复制并准确替换原本答身份；原Schema已有的必要前置引用保持，**不新增当前首轮本答的完整记录目录**。这不是禁止一切外部关系，也不是实体/公式语义判断。
- 本次两个金样的$id/title也保持原值。`presentationIdentities`每项只有sourceTaskRef和modelSchemaId两个字段，准确覆盖所选源任务且无重复，值来自金样；outputTaskRef由实验公式计算、title为实验固定值，不另手填。映射是不透明协议身份，不作为业务分支。声明冻结进原plan；正式代码不依赖旧实验目录、不写死两业务名称/运行编号，不接受外部任意Schema正文。[身份设计数据](../../.workspace/precise-experiment-fidelity-design-20261119/planned-presentation-identities.json)不是当前可执行授权。
- 本批新分支明确只接受准确源task.kind=LOCAL；R/C/B或未知种类在Provider前返回合同暂不支持、启动0，不靠缺presentationIdentities碰巧失败，也不顺带伪装为LOCAL。
- 原提示有“程序回取引文上下文”的历史未实现承诺，严格复现保留其字面条件，但不据此宣称功能已实现或追加定位机制；若修正文案，以后作为单变量阅读改变另议。
- 新非模型合同`ontology-source-scope-independent-reading`与新配方`ontology-source-scope-candidate-results`保留旧合同严格读取，不覆盖旧提示、旧冻结或修改历史SHA；旧扩展模式的新start/新派发明确拒绝，不再保留两个活跃写入口。旧完整结果只读认证/重开保持，原运行状态不自动转换，不能静默改旧冻结复用新规则。

## 四步执行与验证

| 步骤 | 工作与交付 | 继续条件 | 有效工时暂估 |
| --- | --- | --- | ---: |
| F0 完整协议及真实消费者门 | 冻结金样/旧生产run；先写两件实际模型包的整包金样与真实Material→Loop→Refiner入口反例 | 先看到旧入口拒绝实验包；只对新合同证明可接入，范围/权限仍拒错；不调用真实Provider | 0.5—1小时 |
| F1 五处薄接线 | 新分支、前缀资源、独立原生角色身份；保旧路径 | 两角色模型包完全相同，原生键/预算各自独立；五处认证/恢复共用同一读法 | 2—4小时 |
| F2 正式模拟纵切与旧读 | scripted Provider→正式CLI发布→新JVM重建；旧183daf…另用新JVM严格查询 | 新候选与raw一致，两答不合并；旧完整Schema/资源/结果保持；无真实模型启动 | 1.5—2.5小时 |
| F3 有限真实复验与交付 | 已批准原两用途各新READ＋盲读，累计发布、新JVM查询，报告差异 | 模型包仍等实验；原答保真、来源/预算守恒；工程与模型表现分开 | 1小时，模型另计 |

当前直接门回执位于`.workspace/source-scope-independent-reading-production-20261119/`：`f0-provider-full-wire-green`为15项，`f1-plan-and-consumers-green`为18项；后者包含前15项，不叠加算33项。`f2-formal-cli-after-selected-restoration`已通过真实CLI模拟Provider→正式Store→独立JVM重建（1项集成测试）。`f1-capabilities-red`与`f2-formal-cli-green`保留原失败：前者预期帮助反例；后者第一轮上游fixture的5秒登录预检失败、未到本次新分支，原件保留且同脚本只读login复检通过，不能推断为业务或新合同问题。固定正式JAR的旧183严格读同字节，4次新Luna、累计发布、新JVM均已执行；准确最终证据见[本轮交付](../reviews/source-scope-independent-reading-production-delivery-20261119.md)。最后82项直接检查加1项正式CLI检查通过，共83项独立用例。

**原估5—8.5有效小时，模型/排队另计。** 这是按已找到的五处接点给出的条件估计，不是完工保证。F0若证明还有真实消费者差额，先列具体字段/文件和新增工时；不把问题扩到采集、首轮或语义校验，也不先展开后续运行。

### F0／F1：必须先观察反例，再最小实现

- [x] 将采购、库存真实模型金样及必要认证材料保存为可重复使用的有界测试输入；不复制全Store或全部历史。
- [x] 新input进入真实Material/Loop/Refiner时先观察当前拒绝点：缺根taskRef/scopeRef。捕获Provider在真正派发前收到的完整请求，不能只检查准备对象。
- [x] 新合同依次接通五处，默认旧合同不变；循环恢复也比较完整input，不删scope.outputTaskRef来凑相等。
- [x] 新分支在准备入口检查真实kind=LOCAL，R/C/B/未知种类零启动准确拒绝；不能给它们填映射就绕过。
- [x] 两题真实重构的input/prompt/Schema/presentedPrompt对金样四项全等；任一说明句/额外字段/旧引用分支不同，门失败，不能派发。
- [x] 中性合法正例：空首答可得到多对象/多关系/未知，原Schema已有的合法前置引用不丢；同端点不同角色可保留。
- [x] 中性结构负例：本答不存在的path、原菜单未允许的旧owner、错sourceRun/task/来源、篡改已冻结Schema身份、错角色绑定均拒绝；URI字符串本身不被程序判成某个业务对象。
- [x] 反例证明程序不做语义裁定：合法地址但业务名称/含义错挂仍原样存候选；不强迫非空、特定实体/公式或两答一致，不自动修号。
- [x] 两角色native key/reservation不同；同模型包不命中“已答则复用”；精确恢复0新启动、未知STARTED不重发。

### F2：先通过正式保存与独立重开

- [x] 用模拟两份不同候选，且model outputTaskRef相同，走现有CLI/Publisher/Store；各自按原生job/response归属保存，不互串字段。
- [x] 一侧终态失败/基本引用无效时，已合法保存的一侧保持，真实失败仍可查，不编造第二答或强制完成。
- [x] 结束写进程，用新JVM认证原请求、raw、来源、精读合同、身份绑定和五文件，公开candidate逐值等于其自身raw。
- [x] 同时篡改声明与保存状态也不能冒充来源；错Store/原owner、源码/原Schema漂移或混用新旧合同被拒。
- [x] 旧扩展模式新start/新派发拒绝且无run/预算副作用；旧正式run `183daf…`按旧合同重开，仍为采购0/0、库存0/32及NOT_APPLIED；旧prompt/Schema/原答摘要不改，不将旧模型答案升级为新回答。
- [x] 复用受保护清单核两采购、四修复、三对、七事实及原答/来源/账本。限定保存值与完整来源Reader认证分别写明，不声称重新审全历史。

### F3：真实调用仅是有限观察，不强求返回36条

- [x] 已按本次批准重核原共享cohort/余额和历史；实际首批**4次**，两题各READ+盲读，含失败启动，Luna/low/default、fastMode=false，串行或最多2并发。
- [x] 不重用旧Luna答案冒充新答，不自动失败重发，不为答空/错号追加调用，不重置任何旧三轮/追加历史，不初始化新cohort。
- [x] 首个Provider入口仍核模型四项完全一致后才派发。两题当前材料/首轮原答若漂移则报告，不能拿别的关系替代。
- [x] 正式保存并新JVM读取；逐份说明生成/遗漏/错挂/未知，不以条数、格式或两答同意宣布语义正确。
- [x] 4次只是恢复同协议后的有限复验，不足以测错误概率或唯一解释采购空答；若仍错，保留候选，不继续叠提示、扩菜单或造业务校验。

## 资源、进程及旧件保护

正式Java17、同一固定构建、4GiB堆。正常真实数据进程预计4个：旧run独立读1个；新start1个、execute/累计发布1个、新Reader查询1个。小型模拟测试JVM另计，重型验证串行，不按记录反复重开。只运行直接覆盖改动的测试，不运行全仓套件。

模型包回到实验已测字节：采购input240,559／Schema11,636／prompt3,702；库存153,939／10,096／3,702。代码只多传小Schema/提示合同，不添正文、全量manifest、祖先缓存或新证据分析。wall、RSS及实际请求字节实测；不预报内存降低百分比，不为补次要计数重跑大进程。

最终交付完整协议对照、直接正反例、正式模拟发布/重开、旧件守恒、4次实际新答及预算（仅实际获准并发生时）、正式JSON与未决清单。**工程保真通过与模型识别正确分别报告。** 不操作浏览器、不改HTML；本轮设计状态不是实施完成或调用授权。

## 实际结束状态

| 门 | 实际结果 | 状态 |
| --- | --- | --- |
| F0 | 真实Material→Loop→Refiner反例、完整真实金样与模拟Provider出站 | 工程通过 |
| F1 | 五处逻辑接线、新前缀、原生/模型身份分离；Caps/Skill准确说明 | 已实现 |
| F2 | 模拟正式发布、新JVM、来源篡改拒绝及恢复；真实旧183新JVM同字节 | 工程通过 |
| F3 | 实际4次Luna、0重试、原共享180→184；一次累计发布、新JVM读取 | 有限观察完成 |

[正式交付](../reviews/source-scope-independent-reading-production-delivery-20261119.md)保存全部命令、测试、原答、完整协议与来源守恒。结果采购0/27、库存0/17；采购27条原答中仍有文字/端点编号错挂，不能称模型稳定识别通过。不自动追加调用或增加语义规则；父计划原业务和历史状态不关闭。

真实旧成果保护17项、历史6374项重新核SHA通过。83项为独立用例数，不把多轮运行相加。正式构建与4次正常真实数据Java进程实测另列，不加堆、不恢复祖先大树。全过程无浏览器/HTML操作、无采集/首轮Schema变化。

## 后继：调用记录与最小同包对照（本轮完成）

此前F0—F3工程与4次真实观察状态保持。只读复核确认原始回答已经空/错，项目完整可见包未变；同时发现调用边界证据不足，不能把未证内部原因写为模型随机性。[调用记录设计](../modules/provider-call-recording-and-comparison.md)和[最薄实施验证计划](provider-call-recording-and-comparison.md)已获批准限定四个生产文件及最多8次新对照；四文件接线和41项零模型检查已完成，8次真实对照及新JVM已完成。当前正式构建、原件及真实状态见后继计划，不覆盖前述业务未决。本机只读help/version及文件摘要不是历史启动见证或新派发授权。
