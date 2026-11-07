# 本体内存与耗时：实测归因及薄整改计划

> **状态：P0、P1、P3已完成；30项定向检查、完整来源／结果守恒和同条件正式对照通过。准备＋执行提速45.2%，峰值RSS反增1.24%，降内存目标未达到；P2无足够独立热点证明，暂不实施。** 本计划由实际文件、正式CLI收据、既有JFR及当前Codec的小范围测量产生；不重跑395项、不新增业务模型调用。实施时使用executing-plans或subagent-driven-development；下列待办不表示已经通过生产验收。

**目标：** 保持全部本体、原答、条件、来源及历史身份，减少核验路径重复分配与编码；先改已测得的窄热点，不扩大为新存储或分析框架。

**架构：** 八步骤、395选区、L/R/C/B及第二层补读纠正全部保持。复用现有JDK17、Jackson2.21.4、CanonicalJsonCodec和canonical store，只改变实现缓冲与局部所有权；保存字节、hash framing和接受／拒绝条件须等价。

**依据：** [生产两层§11.4—11.5](../modules/evidence-ontology/layered-architecture.md)、[原加载诊断](../modules/evidence-ontology/memory-loading-diagnosis-20261024.md)、[M1—M4实测交付](../modules/evidence-ontology/memory-thin-implementation-delivery-20261024.md)、[Backlog原12／21](../supplements/evidence-to-ontology-improvement-backlog.md)。[本次诊断实物](../../.workspace/ontology-memory-throughput-diagnosis-20261025/)保留样本身份、原失败、代码、计量与全部结果。

## 一、已经定位的消耗与尚未证明的归因

### 1. 正式链路实际结果

同一冻结plan、零generation guard、Java17、Xmx12g；取自[原正式性能收据](../../.workspace/ontology-memory-thin-implementation-20261024/performance-report-final.json)。RSS为每个子进程峰值，顺序阶段不相加。

| 阶段 | 修改前耗时／峰值RSS | 当前耗时／峰值RSS |
|---|---:|---:|
| 准备 | 777.653秒／8.618GB | 1345.536秒／8.260GB |
| 执行核验与发布 | 752.091秒／8.842GB | 1639.938秒／7.812GB |
| 新进程HTML重开 | 173.137秒／8.464GB | 583.398秒／4.769GB |

准备＋执行25.50→49.76分钟，耗时增加95.2%，峰值只降6.6%。M1清单中转所有权、M2来源／日志逐行、M3展示不携raw已实现，本计划不把它们再次列为未做或再次计算收益。

**归因限制：** 原wait4测量工具只保存wall与ru_maxrss，未保存ru_utime／ru_stime，也没有对应当前after的CPU／GC归因。因此已确认回退，尚不能把翻倍准确归给某个函数、GC或宿主争用。原JFR是较早的独立HTML读取，不能冒充当前准备／执行profile。

### 2. 实际加载了什么

按原收据的准确祖先链，重新核文件数与实际大小，见[加载大小核对](../../.workspace/ontology-memory-throughput-diagnosis-20261025/actual-loading-size-check.json)。它核文件metadata／stat，不替代正式Reader来源核验。

| 数据 | 实际大小 | 当前作用及保留边界 |
|---|---:|---|
| 首轮完整任务manifest | 324,094,279B | 历史2314背景节点的冻结身份、图及依赖核验；本次仍只选择395逻辑任务，不重新识别2314 |
| Step05模块与步骤语义副本 | 各341文件／155,189,617B | 两种已发布表示及其关系均需核验；目前读取时持有完整payload，不能直接删除其中一套磁盘原件或跳过比较 |
| v3来源映射 | 351,357,941B | 来源登记及完整追溯；逐行后已不保留全部解析树，但verified原始字节仍在 |
| v3目录 | 62,200,782B | 业务定义、条件、归属及审定元数据；省掉临时副本不能删业务字段 |
| 首轮结果／v3日志 | 24,195,061B／17,271,244B | 首轮与1006份raw、决定地址；完整公开读取和后续纠正仍须可用 |
| 最终HTML | 1,836,944B | 展示结果，不能据其体积推算Java核验峰值 |

该祖先链五组distinct payload合计1,091,267,016B。它是磁盘文件集合，不是单个模型包，也不是同时可达堆大小。反复解析为树、字符／字节缓冲及未回收临时值，会产生远高于文件体积的分配压力。

原JFR中，324MB manifest单次FileRead约1.411秒、351MB来源映射约0.450秒；同一次诊断全读取335.770秒。旧累计分配权重：manifest24.86%、Step05回溯18.22%、来源映射校验17.67%；这是累计采样分配，既不等于峰值RSS，也不能直接相加为当前耗时占比。它支持先看解析／复制／规范化，不能只优化磁盘读取。

### 3. 整改前冻结Codec的有界测量

只读取两份实际存量材料，使用当前正式classpath、未改动的Codec、JDK线程分配／CPU计数；输入读取和ImmutableBytes初始创建不计入单次调用。每种调用1次预热、3次计量，下表为中位数，见[当前成本](../../.workspace/ontology-memory-throughput-diagnosis-20261025/bounded-summary.json)。没有Provider、发布或全量执行。

| 真实样本 | 原始大小 | 一次严格解析累计分配 | 一次重新编码累计分配 | 一次规范化解析累计分配 |
|---|---:|---:|---:|---:|
| 最大Step05入口原件 | 3.782MB | 28.425MB | 61.991MB | 98.232MB |
| 最大source-map行，去单个LF分隔符 | 2.448MB | 17.850MB | 45.117MB | 68.010MB |

**已证实的窄根因：** `CanonicalJsonCodec.encodeCanonical:39—44`先建完整StringBuilder，再变String、UTF-8数组及不可变副本；`parseCanonical:53—60`额外复制输入和编码结果，内部`parseStrictJson:70—86`再复制输入，`requireStrictUtf8:103—109`另建完整解码字符缓冲。合法字节、JSON树和canonical重新编码比较都必须保留；这些重复表示不是业务结果。

另一个已核代码点：`AtomicCanonicalPublicationEngine.validateStandaloneJsonArtifact:346—368`为去掉`artifactId`复制整棵刚解析的私有树。此处有明确所有权边界，但在当前完整峰值中占多少尚未实测，列为条件性小项。

### 4. 用现成工具做过的输出试算

使用已安装Jackson JsonGenerator写UTF-8，保留现有UTF-8键排序、数组顺序、整数及Unicode限制。只在诊断目录做候选，没有替换生产Codec。两份实际样本和一个控制字符／Unicode／大整数夹具的输出字节与当前Codec相等，见[结果](../../.workspace/ontology-memory-throughput-diagnosis-20261025/output-probe-summary.json)。

| 同一进程内输出对照 | 当前编码分配→候选编码分配 | 当前编码CPU→候选CPU |
|---|---:|---:|
| Step05原件 | 63.035→29.215MB（降53.7%） | 72.266→28.311毫秒 |
| 来源映射行 | 44.897→20.198MB（降55.0%） | 33.716→16.457毫秒 |

这些是有界方向性样本，非成熟微基准、全Codec等价或正式A/B；不能将局部减半说成整链RSS／耗时减半。

**必须保留的负例：** 初始Jackson默认设置把补充平面字符（如emoji）输出为surrogate转义，当前规则输出真实UTF-8，字节不等。明确启用`COMBINE_UNICODE_SURROGATES_IN_UTF8`后该负例与样本通过；同时关闭大写hex、非ASCII及斜杠额外转义。不能直接换成默认ObjectMapper，也不能将UTF-16键排序替代现有UTF-8排序。原失败收据保留，有限样本通过不解除后续全部边界检查。

## 二、推荐首批：两个生产位置，分门实施

先做P0、P1和P3；P2仅在实测显示树副本值得处理时加入，不为凑齐项目扩大范围。暂不改schema、旧产物、背景manifest结构、Step05公共返回类型或全部按需加载；不新建cache、字典库、解析器或运行框架。

| 阶段 | 做什么 | 预计有效工时 | 可核收益／继续门 |
|---|---|---:|---|
| P0 补齐正式计量 | 复用原CLI测量wrapper，加user/sys CPU、page faults和标准GC/JFR记录；固定前后源码／classpath／plan／来源摘要及串行边界 | 0.25—0.5h | 不再只有wall和RSS；可区分核验CPU、分配／GC与等待。新建零业务任务run及不可变正式publication，不恢复FINISHED／STARTED；诊断读取本身另列 |
| P1 Codec缓冲薄改 | 一个现有Codec中，使用已试算的Jackson UTF-8输出；以ImmutableBytes值比较省两份数组；严格UTF-8验证改用固定小CharBuffer循环 | 1.5—2.5h | 局部编码分配减半已有样本；规范化解析累计分配以至少下降25%作为实施门；所有保存字节及拒绝语义相等 |
| P2 私有树核ID，条件项 | 仅刚解析且未逃逸的standalone ObjectNode临时去掉artifactId，原编码／framing核hash，在finally恢复原JsonNode | 0.5—0.75h | 省一棵临时容器副本；不改变公开返回或缺省分支。若P0不支持其优先级可不实施，保留后续 |
| P3 同输入正式验收 | 定向检查、真实原件字节等价；CLI准备→执行发布→新进程HTML，原全内容守恒工具逐项对比 | 0.75—1.25h | 来源、业务、原答、图、冻结身份均保持；同时报告完整执行与HTML，不能只测网页 |

首批有效开发与直接验证约**2.5—4.25h**；加P2约**3—5h**。正式机器对照另计：原当前三段合计约59.48分钟，同条件before／after两轮预算**1.5—2.5小时**，受宿主影响可更长；并非395项重新阅读，也没有模型排队。不要把有效工时与机器等待混为一个保证完成时间。

### P0：计量与严格基线

位置：现有`.workspace/ontology-memory-thin-implementation-20261024/run_formal_cli_measured.py`只作参考，新版本放本次诊断／实施workspace；不改旧收据。

- [x] 原始输入：现有policy-v2冻结plan、config-zero-business-guard、既有395／53／1006和已完成正式原件。各准确SHA另冻，不重新展开任务。
- [x] 保留wait4 wall／RSS，新增ru_utime、ru_stime、ru_minflt、ru_majflt；使用JDK标准GC日志／JFR，不造性能平台、不dump巨大完整heap。正式before／after会分别创建新的run及publication，虽零业务调用仍有可核磁盘产物；原件不覆写。
- [x] 每个正式阶段是独立新进程，保存开始／结束、CPU／GC和实际调用栈。采样在前后两侧相同，标明开销；无采样wall与带采样wall不能混作改善。
- [x] 所有业务Provider调用预算0，保留生成拒绝guard；任何意外新增业务调用必须阻断。重型测量／测试串行，环境和Xmx12g不变。

### P1：保持同一Codec合同

生产：`src/main/java/org/sourceanalysis/app/artifact/CanonicalJsonCodec.java`。测试：直接扩展`src/test/java/org/sourceanalysis/app/artifact/CanonicalJsonCodecTest.java`，按子改动分别验证。

- [x] 先冻结期望字节／拒绝结果：UTF-8键次序（含补充平面与BMP反序边界）、全部控制字符、斜杠／引号、中文／emoji、超长字符串、大整数、数组顺序、null及unsupported节点。
- [x] 保持现有类型检查和字段UTF-8排序，复用JsonGenerator输出，消除全值StringBuilder→String中转。显式固定上文实际已验的转义设置，无BOM／空白／尾LF。显式核Jackson写约束，尤其默认嵌套深度；不能新拒绝旧encoder可编码的深层树。以局部StreamWriteConstraints配置保持原接受范围，不改全局默认；保留原IllegalArgumentException边界，不让生成器异常换成新的公共异常类型。
- [x] `parseCanonical`仍调用严格解析并逐字节比较重新编码值，使用已有`ImmutableBytes.equals`而不是为比较复制两份完整数组。公开防御复制及`FilterInputStream.transferTo`保护不改。
- [x] 严格UTF-8仍用JDK CharsetDecoder的REPORT；以16,384个UTF-16字符槽（约32KiB）的CharBuffer逐块验证，正确处理overflow／underflow／flush及跨缓冲的4字节字符。不把校验换成容错字符串解码。
- [x] 恶意输入保持拒绝：重复键、坏UTF-8、BOM、尾随token、非canonical空白／转义、孤立surrogate及不支持数值。合法最大字符串／大整数／无换行长值不能被新造大小阈值截断；嵌套1000上下及长值／数值边界必须新旧对照。公开encodeCanonical与严格parse的既有边界分开核，不能把parse原深度门套给encoder。
- [x] 同样本新旧编码／parse结果等价，累计分配实测；局部等价失败即停止该项，不重写旧hash／配置接受漂移。

### P2：只省私有中间树（条件门未满足，本批不实施）

生产：`src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`中的`validateStandaloneJsonArtifact`。不动manifest专用分段路径。

- [ ] 用现有`OntologyRefinementCanonicalStoreTest`／`EntryEvidenceCanonicalStoreContractTest`及对应canonical store直接用例，先冻结合法发布重开、旧版本、错ID、改内容保留旧ID和非规范字节的行为。
- [ ] 证明`document`来自本次私有parse、没有逃逸到外部／共享对象后，才允许remove／finally restore。保存原JsonNode，异常路径也恢复；不复用其它线程的树，不扩大可变所有权。
- [ ] 域字符串、schema/type帧、字段值、hash算法和store/policy/sourceBasis检查保持。若该调用的所有权无法证明或收益不显著，跳过该项而不是新建共享缓存。

### P3：准确消费者及正式交付

- [x] 共享Codec同时服务本体以外的保存身份；除了Codec、JSONL流、manifest、v3保存重开和配置入口，还须直接覆盖通用module／step receipt链，不能只验证本体。明确选择`CanonicalModuleArtifactStoreTest#installsAndFreshReopensTheVerifiedSourceRequestModuleArtifactIdempotently`、`#reportsAPersistedSourcePublisherPayloadMutationAsAnInvalidPublication`和`CanonicalAnalysisStepArtifactStoreTest#installsAndFreshReopensTheExactVerifiedSourceInventoryPublicSet`、`#rejectsAReferenceWhoseReceiptDigestDoesNotMatchThePersistedReceipt`；保持旧版本读取，再用真实历史非本体Step05入口原件核相同Codec字节。不跑全仓套件。测试Luna、生产Terra、协调审阅Sol，沿既定档位和正常速度；不发送业务原答作开发任务。
- [x] 用已有`forEachCanonicalJsonl`逐行核当前raw／source-map；同一原件在旧新Codec输出字节相等，顺序保持；大manifest继续原专用分段规范化路径，不能换成整树大编码再制造峰值。
- [x] 四组历史冻结bundle及实际首先加载的五个protected class／14份prompt保持。只定向编译改动类及真实消费者，防止无关Schema重编改变身份。
- [x] 同一正式CLI链两侧新run对照，独立fresh读取仍重核文件漂移；不重用前一进程的信任结果，不跳过Step05／module／step核验。重开次数与每个阶段按实际记录。
- [x] 使用原守恒工具精确核catalog／coverage／admission、全部数组条件／顺序／引用、53补充、1006 raw及完整日志、351,357,941B来源映射、图dataset及交互。公开来源标签先核值再按原规则对称比较，不扩大忽略清单。相同Codec输入必须输出同字节；前后新run的runId及receipt合法不同，按各自引用准确核验，不要求两个新run收据全字节相等，也不把身份差异当业务变化。
- [x] 分开报告局部分配、完整执行CPU／wall／RSS、HTML、结构通过、来源核验、业务审定及WITHHELD。任何业务／来源／历史身份不等价均不得采用；性能没有改善也不冒充完成优化。

## 三、预计收益与停手线

**原诊断试算：** 两份样本中输出累计分配下降53.7%／55.0%；当时完整新Codec尚未迁入。**本批正式结果：** P1已接生产，单次parse累计分配约降47.5%／52.0%，准备＋执行34.28→18.79分钟（缩短45.2%），峰值RSS8.577→8.684GB（增加1.24%）；不能将原估计或局部分配当降内存事实。原先预估parse累计分配下降约25—50%；该局部门现已用正式实现的真实样本实测完成，但不能外推RSS。

**原整链规划目标，保留预测与验收边界：** 当时以M1—M3历史49.76分钟／8.26GB规划wall下降10—25%至约37—45分钟、峰值少0.5—1.5GB至约6.8—7.8GB。本批匹配新before／after实测为34.28→18.79分钟／8.577→8.684GB；提速成立，降内存目标未达，不用历史旧基线混算本批收益。这些区间不从局部减半直接推算，RSS受峰值位置和GC影响；当前证据不支持承诺降到1GB或几分钟。

先验收P1；字节等价或拒绝语义不成立立即停止该项。局部分配改善而正式wall回退时，按P0的CPU／GC／等待实际分类，不自动追加更多重构或反复测量挑有利结果。P2不显著则跳过。

若Codec缓冲修正后仍不足，下一批再评估Step05“完整核验但不同时保留341份payload”内部路径（原估2—4h实现，正式测量另计）。它涉及module／step／index闭合消费者，范围比本批大；全局正文共享、按所选范围加载、存储字典、将2314背景改写成395、删来源或改识别流程均不在首批。

## 四、本轮诊断交付与已知限制

原只读诊断保存了样本身份、输出候选失败／修正、JDK配置和计量，当时未改生产或运行正式新批次。后继本批P0／P1／P3已按本计划完成：只改唯一Codec，两个新正式run均零业务任务；完整来源／结果及历史身份守恒，未做395重读或全395语义重审。原12／21仍开放；既有结果、来源和历史错误记录保持。

## 五、最终实施与验收状态

- P0完成：两个全新正式run、相同冻结plan／config／Java17／Xmx12g及同侧GC/JFR；四阶段全部exit0，wall／RSS／user/sysCPU／pagefaults／GC及原始事件完整保存。业务启动0，旧run／证据不改写。
- P1完成：18项Codec边界新旧均通过，加12直接消费者共30项通过。实际两样本先RED后GREEN：97.852→51.419MB、67.790→32.573MB累计分配；准确编码字节、五protected类、十四提示和四组bundle摘要保持。测试工厂方法名的两份编译失败及修后通过保留。
- P2延期：standalone核验第一应用帧约占0.78—1.31%累计采样权重，且不等于独立deepCopy占用，没有足够优先级数据；原实现保持。
- P3完成：catalog／coverage／admission完整语义、所有数组／条件／引用／顺序、395／53／1006、五payload字节、351,357,941B来源映射、17,271,244B原答日志、图dataset及全部交互代码守恒。`WITHHELD`保持，不伪称全部语义通过。
- 正式性能：准备826.705→414.505秒，执行1230.342→713.077秒；合计34.28→18.79分钟（缩短45.2%）。峰值RSS8.577→8.684GB（增1.24%），**降内存目标未达**。独立HTML126.406→91.387秒、RSS8.528→6.497GB另列，不能替代全链。
- 归因：准备／执行累计分配采样权重约降41.1%／40.4%，userCPU合计降31.5%，sysCPU降45.9%，GC暂停降27.6%；它们支持窄缓冲收益，不给出精确活对象分摊，也不排除单次A/B的宿主与缓存差异。全局manifest／Step05完整payload及来源字节仍在，原12／21开放。

标准JFR在stdout加入188B固定启动前缀；完整transport另存，仅在Java结束／计量外按白名单移除stock前缀，双方一致，业务HTML不编辑。准确请求、类路径、失败、实测和全部原件保留于[实施工作区](../../.workspace/ontology-codec-thin-implementation-20261025/)。[正式交付](../modules/evidence-ontology/codec-thin-implementation-delivery-20261025.md)拥有详细数据与可离线HTML。按同一计划关闭进度文件前，结论已汇入正式设计与原12／21；不另维护第二份临时日志。
