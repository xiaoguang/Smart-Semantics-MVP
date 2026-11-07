# 读取与核验薄整改：交付及测量边界

**P0—P4已按限定范围完成。两个重复机制已修改，36项直接检查、真实339入口读取和正式发布／新进程重开／全部产物守恒通过。局部真实读取提速成立；全局高内存和整链吞吐改善没有完成。** 新增业务模型调用0，没有重跑395项、客户源码分析或修改本体内容。

## 1. 修改、输入输出与消费者

| 生产位置 | 修改 | 保留的门及消费者 |
|---|---|---|
| `EntryEvidenceReader` | 私有`CheckedRead`只携目录与同次已核controls；严格v2不为检查controls重开step | module仍单独重开并与step比全部payload；来源、owner、controls、schema、完整entry/index/coverage及末项检查保持。公开签名和Directory不变 |
| `OntologyMaterialAdapter` | v2交给严格Reader，删除此前一次重复step打开；v1保留旧前置检查 | 独立准备版来源先重开；首层`prepareFoundation`实际消费；v2 Adapter显式step调用3→1，strict Reader2→1，显式module调用仍1 |
| `OntologyUseMaterials` | 一个私有transient引用记住最近成功核验的corpus；同步完整核验，仅同一对象身份命中 | null仍拒绝；不同对象即使同名／同源／同内容也重核，全部通过才登记，失败不污染。Assembler每任务的basis／选材／引用／真实前置检查保持 |

没有改Provider、任务图、提示、Schema、生产存储格式、原始材料或历史配置。十九份实际首个加载的受保护class／prompt摘要保持。私有三类实现通过定向编译供真实CLI加载；没有进行整仓重新编译，也不承诺完整重编后所有旧冻结配置可免迁移运行。

**诊断差异：** v2 Adapter的expected-controls不符现在由严格Reader拒绝，内部异常可从`ONTOLOGY_MATERIAL_INVALID`变为`ENTRY_EVIDENCE_READER_INVALID`；多重错误时先遇到的Reader诊断也可能不同。接受／拒绝条件没有放宽，公开CLI仍经原失败通道处理，v1路径保持。不以新增分类框架强行保持一个内部错误字符串。

## 2. 测试先行与代码审阅

- 旧代码：同批24检查中7个预期RED，P1四项重复打开、P2三项重复完整比对；其它17项通过。
- 新代码：同批24／24 GREEN；另9个直接消费者和3个现有首层配置CLI用例通过，共**36项唯一直接检查**。没有运行全仓套件。
- 新增15项覆盖真实合成v2目录、独立fresh／漂移、晚entry、owner／controls／basis、module-step和coverage、旧v1两次打开、同对象／不同对象、六线程单飞、初次／后续失败、防御副本和null／坏材料。
- 现有用例覆盖准确实发请求及指纹、原corpus不符、范围／防御复制、旧工作流、manifest新进程重开；首层实际CLI夹具完成start、execute、catalog及JSON／Markdown／HTML读取。该夹具使用scripted运输，不是新的业务模型回答。
- 独立Sol静态审阅无Important／Critical阻断。三个非阻断观察另留Backlog：材料被单独长期持有时可能延长corpus寿命；补一个命中后的防御副本用例；旧`revalidatesOriginalCorpusOnEveryPreparation...`测试名称可再订正。标准正式Context本已持有corpus与materials，不能把潜在其它调用方式写成本批已发生泄漏。

原答、失败开发启动、RED、GREEN、审阅和classpaths全部留在[工作区](../../../.workspace/ontology-read-verification-thin-20261025/)。开发测试／生产／审阅均正常速度；首个沙箱内开发启动在app-server初始化前失败，保留后从授权通道启动成功，与业务识别错误无关。

## 3. 一个重要验证设计修正：路径必须命中改动

最初复用的零业务正式命令是`ontology-refinement`。代码核对及JFR显示，它走`prepareRefinement → reopenRefinementBase`和通用canonical核验，**不走首层`prepareV8 → prepareFoundation → OntologyMaterialAdapter`，也不启动逐用途Assembler的original-entry比对**。

因此，该正式A/B仍能证明当前保存、fresh重开和全内容守恒，也真实观察到了全局加载负担；不能用它的RSS差异证明P1有效，不能把耗时变化归因于没有调用的方法。已补真实store的Adapter旧新对照和首层配置CLI检查，未通过重新读取395项或虚构材料来补验证。

通用后继规则：优化前必须固定“入口→改动方法→实际消费者”的命中证据，分别标明受影响路径、未受影响控制组、scripted测试及真实数据探针。只有新class在classpath上，不能证明执行经过它。此规则已写入生产两层与验收合同。

## 4. 真实339入口读取：受影响路径的局部实测

工作区`ActualAdapterProbe`只组合**现有生产对象**：从真实已保存请求严格重开`OntologyMaterialInput`，使用同一canonical stores／policies及冻结准备版Reader独立核来源，再调用实际Adapter；没有替代其选材／核验，没有构造业务答案，没有Provider或新证据生成。两个新JVM均Java17／Xmx12g，串行读取同一339份入口材料。

| 指标 | 旧 → 新 | 判定范围 |
|---|---:|---|
| Adapter核心耗时 | 41.417 → 20.556秒 | 约减少50.4%，含独立来源及真实Reader |
| 读取进程总耗时 | 45.570 → 23.761秒 | 减少47.9%；包含启动及逐入口摘要对照 |
| 该进程峰值RSS | 3.232 → 2.188GB | 减少32.3%，约1.043GB；不是整个发布流程 |
| Adapter主线程累计分配 | 41.022 → 22.672GB | 减少44.7%；累计分配不是常驻／RSS |
| 显式step重开 | 3 → 1 | 同一真实调用，显式module仍1；底层store内部I/O另计 |

339个完整入口canonical摘要、sourceKey和完整provenance摘要逐项一致。P2六线程完整证明由6次降至1次来自直接测试；未新增395次装配去估算全批节省。

实物：[实际读取对照](../../../.workspace/ontology-read-verification-thin-20261025/actual-adapter-comparison.json)、[汇总](../../../.workspace/ontology-read-verification-thin-20261025/execution-summary.json)。单次新旧对照仍有JIT／宿主／缓存限制，不承诺未来各次同倍数改善。

## 5. 正式发布与重开控制组：守恒通过，不能宣称提速

相同Java17、Xmx12g、config／plan和GC／JFR，旧新均从真实CLI执行`start → execute-step → inspect → artifact ONTOLOGY_VIEW_HTML`，全部exit0。两个新run分别是`16d62c5a…`与`b2b444c7…`，完整ID保存于原收据。重型命令串行，不追加运行挑好值。

| 阶段 | wall秒：旧 → 新 | 峰值RSS GB：旧 → 新 |
|---|---:|---:|
| 准备 | 390.141 → 499.899 | 9.130 → 8.951 |
| 执行发布 | 546.804 → 723.236 | 9.500 → 8.460 |
| inspect | 1.630 → 2.247 | 0.240 → 0.217 |
| 新进程HTML | 89.171 → 100.956 | 7.487 → 7.313 |

准备＋执行**15.62→20.39分钟，增加30.5%**；跨阶段峰值取max，**9.500→8.951GB，降低5.8%**，不是把每阶段RSS相加。该组没有命中P1/P2，数值只作全局负载观察和发布守恒控制，不归因本批优化。旧Codec34.28→18.79分钟是另一组，不能拼接。

同口径JFR准备累计采样分配138.703→138.756GB、执行178.918→178.922GB、HTML47.834→47.800GB，整体基本未变；userCPU1318.701→1336.468秒，sysCPU549.931→690.183秒，GC暂停147.686→202.992秒。记录支持“全局重负载仍在”，不能将单组回退精确归因某函数、GC或宿主，更不能用局部读取减半替代整链结论。采样分配不等于活对象，GC heapUsed／committed也不是RSS。

## 6. 当前真实大材料：必需与可减少的区别

| 实际产物 | 必须保留／核验 | 当前重复或可另审的驻留 |
|---|---|---|
| Step05 module和semantic-step各341文件、各155,189,617B，descriptor集合完全相同 | 全部入口正文、来源、目录、coverage及两发布一致性 | 不需要同次反复重开；本批去掉多余打开。是否核完即释放原始payload需另审，不跳过第二发布核验 |
| 背景任务manifest324,094,279B | 原任务身份、配方、依赖、历史引用和准确摘要 | 任务recipe仍重复保存正文，重开后有JSON树／防御副本／编码缓冲；全局共享及按选区读取未实现 |
| 来源映射351,357,941B | 各任务用途、来源与见证，全部行SHA／唯一ref／计数 | 原始字节仍整包加载，虽逐行校验仍有其它基线材料常驻；不等于整链只占一行 |
| catalog62,200,782B，refinement日志17,271,244B | 完整业务记录、53采用与1006原答及审计 | 展示不携raw已实现；不把日志本体或已有正确内容删掉来降低数字 |

以上为真实receipt字节，不是精确活堆分摊。现有源码显示背景manifest、来源与业务树解析／复制／编码同时参与生命周期；JFR仍将大量分配定位到canonical、任务manifest及base-chain重开。**不能把9GB精确分摊给这些文件，也不能说证据必须全部长期在内存。** F02只完成有界诊断，未改payload所有权、通用store返回合同或按选区加载。

## 7. 正式结果守恒和交付

使用原比较工具，没有新增业务差异allowlist。全五payload准确字节均相同：catalog／coverage／admission、351,357,941B来源映射，以及17,271,244B、1959行的完整日志；其中1006原答、53补充及lineage、395职责、全部业务记录／引用／条件／数组顺序保持。图dataset及全部静态HTML／CSS／交互代码保持，属性、明细、商品／仓库边和关系详情没有删除。正式准入仍`WITHHELD`，未将程序通过当全395语义通过。

HTML原transport中stock JFR启动输出188B仅从导出副本按准确三行白名单移除，双方同规则；完整transport保留，业务HTML未手改。

- [正式业务图单文件HTML](../../../.workspace/ontology-read-verification-thin-20261025/formal/after/business-ontology.html)
- [全五payload准确字节](../../../.workspace/ontology-read-verification-thin-20261025/five-payload-byte-identity.json)
- [完整内容守恒](../../../.workspace/ontology-read-verification-thin-20261025/formal-preservation-report.json)
- [完整日志及交互守恒](../../../.workspace/ontology-read-verification-thin-20261025/exact-log-and-view-preservation.json)
- [正式阶段性能](../../../.workspace/ontology-read-verification-thin-20261025/formal-performance-report.json)
- [最终源码／接口／直接检查及文档验证](../../../.workspace/ontology-read-verification-thin-20261025/final-verification.json)
- [独立代码审阅](../../../.workspace/ontology-read-verification-thin-20261025/review.md)
- [实施计划](../../plans/evidence-ontology-read-verification-thin-implementation.md)

原12／21继续开放。P1减少重复重开和P2对象身份局部证明完成，不扩大为全局共享、所有材料只核一次、整链低内存或吞吐问题解决；多主体、SAME、完整量／算法和max_output_tokens问题族均未修改。只在设计、Backlog、交付及最终校验齐备后删除本计划四份具名progress，不归档第二份progress，旧原件及失败保留。
