# 本体内存：实际加载诊断与薄整改建议

状态：[M1—M4薄实施及正式验证](../../plans/evidence-ontology-memory-thin-implementation.md)完成，最终27项直接检查和审阅通过，完整正式准备／发布／独立重开与结果守恒通过。新增业务调用0，固定395／53补充／1006原答不变。**整体性能未达目标**：准备＋执行峰值降6.6%，耗时增95.2%；独立HTML峰值降43.7%，耗时增237.0%。原1—3GB仅为估计，实际0.581GB；全局材料与吞吐回退保持Backlog开放。准确收据和HTML由[交付记录](memory-thin-implementation-delivery-20261024.md)拥有；既有68项不是本轮新检查。

## 结论

9,557,487,616B是上一轮正式execute的macOS最大RSS，不是本体数据自身需要占用这么大。已经定位到三组实际放大：独立来源核验回溯并重建324MB全局任务清单及两层上游证据；351MB来源映射一次性展开为整份JSON树列表；规范编码、UTF-8校验、防御拷贝和发布/投影反复产生大数组或容器。

上轮只减少同次基线重开次数，没有改变每次重开的上述读法。因此执行变快而峰值只下降2.6%是有代码和实际加载依据的，不应继续笼统归为模型上下文或395份业务答案太大。

## 1. 本轮怎样定位

从上一轮实际CLI收据复制参数，对已经FINISHED的相同publication做一次独立`artifact`读取；只增加JDK17原生JFR、GC日志、Native Memory Tracking及三个jcmd观察点。使用原零generation guard，不启动或重启识别任务，不改变Provider、来源、原答或canonical文件。诊断脚本与JFR位于私有`.workspace/ontology-memory-diagnosis-20261024/`，不进入可转发HTML。

JFR用JDK `RecordingFile`逐事件汇总，没有新建性能监控框架。采样权重、堆对象快照、已用堆、committed和RSS分别报告；不把累计分配量加成同时存活量。首次包装因沙箱禁止ps而失败，子进程已结束；保留该失败后用获准的自有进程观察重做只读诊断，未发生模型调用。

准确[诊断回执](../../../.workspace/ontology-memory-diagnosis-20261024/memory-diagnosis-receipt.json)、[JFR汇总程序](../../../.workspace/ontology-memory-diagnosis-20261024/SummarizeRecording.java)和[逐字段精确重复核对](../../../.workspace/ontology-memory-diagnosis-20261024/source-map-repeat-rows-exact.json)保留全部输入路径、描述符、计数及限制。统计不修改被测产物。

## 2. 整改前确实加载了什么

| 数据 | 实际大小／成员 | 整改前为何读入、实际消费者 |
|---|---|---|
| Step06 `ontology-task-manifest.json` | 324,094,279B；2314任务、6292依赖边、4271缺口 | v3读取核验v2基线，`OntologyCheckpointReader.reopenUses`恢复整份manifest；UseTaskManifest核任务身份、依赖/环及展开，并重算fingerprint和canonical身份。395是本轮逻辑范围，旧背景清单仍含2314，读取不等于重新调用2314次模型 |
| Step06首轮结果 | 24,195,061B；另coverage6820B | 同一来源回溯恢复首轮outcome及覆盖；本次HTML只需要基线核验结果，但现有入口构造完整checkpoint对象 |
| Step05证据发布 | 模块341 payload共155,189,617B；步骤语义发布同样341 payload／155,189,617B | `steps.reopen`先重开模块验证artifact及索引闭合，再读步骤文件并核描述符／SHA。两套数据分别被分配；不能仅凭源码局部变量声称两套始终同时可达。此处数字不含receipt；目录总文件约155.32MB不是纯payload大小 |
| 当前来源映射 | 351,357,941B；484行，其中483张source map，最大单行2,447,976B | 模块store先核文件/行；Reader又整体解析为List，仅为核header、逐value SHA、唯一ref及数量，然后丢掉全部行 |
| 当前目录 | 62,200,782B | 业务定义及完整审定/纠正元数据；Reader、EffectiveCatalog、Projection有多次树拷贝。JSON `deepCopy`会复制容器，并非每次都复制不可变TextNode/String，不按文件MB直接倍乘内存 |
| 当前纠正日志 | 17,271,244B；1006份raw及决定地址 | Reader先还原全部raw，再随有效目录和中间投影传递；最终浏览器dataset不包含完整raw正文 |
| 当前网页 | 1,836,944B | 是上述正式读取与投影后的输出；直接双击该文件不走Java来源核验链，不能把Java导出RSS当浏览器需求 |
| 当前纠正policy | 9,981,064B；3目标×3配方 | 预先准备九份阅读；每个目标三轮相同材料重复约5.56MB。是次要重复，不应优先于324/351MB主问题 |

当前v2目录自身payload只有约1.67MB，但它引用Step06再引用Step05，不能只看v2目录大小就认定重开很轻。准确关系从v3 coverage的baseCheckpoint→v2 catalog.firstCheckpoint→首轮coverage.evidencePublication读取，不凭路径名称推断。

## 3. 运行时证据怎样对应根因

### 已观察的对象与调用

- 约85秒时无主动GC的`class_histogram -all`：未回收对象总计5,510,278,120B；byte数组3,096,392,344B，char数组1,297,598,944B，合计约80%。还存在7,240,196个LinkedHashMap条目、1,453,413个ObjectNode等容器。快照包括尚未回收垃圾，不是精确的可达业务对象清单；不能把所有byte数组都称作无用副本。
- JFR分配样本19,098条；累计权重约88.87GB，不是同时占用88.87GB。按可见栈归类：manifest24.86%、Step05回溯18.22%、v3来源映射校验17.67%、其它基线回溯16.17%、原答恢复1.75%、投影/渲染0.15%；另21.17%为其它或栈截断。它指向读取/验证/复制的压力，不是本体绘图本身。采样归类不精确分摊原9.56GB峰值。
- 最大采样来源包括`CanonicalJsonCodec.encodeCanonical`、`parseStrictJson`、字符串编码以及`ImmutableBytes.copyOf/copyToByteArray`。Codec先建完整字符串再编码UTF-8；严格UTF-8检查还分配完整解码char缓冲。store校验还会复制去掉artifactId的树、重新编码和拼接哈希帧。
- 一次真实main栈是`reopenRefined→validateRefinementBase→readRefinementBase→reopenUseValues→reopenUses→steps.reopen→validateStandaloneJsonArtifact→encodeCanonical`，对应Step05逐entry JSON核验。**它不是324MB manifest的那条具体编码栈**：manifest已有专用分段比较路径；不能将通用栈行号错指向manifest。manifest的解析/拷贝/Task.toJson和双遍身份计算仍独立发生。
- 整改前`OntologyPublicationSupport.parseCanonicalJsonl`对来源映射先复制整份351MB字节，然后把全部行保存在List；`validateRefinementSourceMaps`校验完才释放。这里无需同时持有全部行。M2代码已用标准只读流和逐行校验替代该v3消费者；最终收益仍由正式after实测。
- manifest在`standaloneDocument`返回、CheckpointReader取body、Task构造及内部只读`toJson`时复制容器。完整图/身份检查需要保留，内部无消费者的中间副本不必保留。

### 为什么新的诊断RSS不等于原测量

原未加诊断的相同HTML正式读取为114.170秒、RSS9.119GB；本次加JFR/NMT/观察点为335.770秒、RSS5.638GB，代码没有优化。GC边界最高已用堆10.985GB、最高GC后已用8.115GB、committed最高12.809GB；GC后的值仍不等于一次Full GC精确可达集。宿主驻留、压缩、GC时机和诊断开销不同，不能把5.638GB当已修复或把这些指标相加。

本轮已经定位主要分配/加载路径，但没有dump完整对象图并逐条归属，因此不能声称“原9.56GB中某文件准确占xGB”。这样的不足不妨碍先修有直接证据的冗余拷贝和整表解析。

## 4. 哪些要保留，哪些只需按需读

| 类别 | 应保留什么 | 不必常驻什么 |
|---|---|---|
| 来源正确性 | 完整冻结源码、实际sourceBasis、文件/块身份及范围、每用途连接和条件、来源/准入回执 | 为每次核验复制整套源码、所有source-map树及多套大字节缓冲 |
| 本体结果 | 全部具体定义、属性/明细、关系、规则、量、指标、维度、条件/阶段和有序操作数 | Renderer并不消费的raw正文、完整任务配方和大来源正文 |
| 原答与纠正 | 1006份raw、53条补充、前像/PATCH/审定/三次账本和精确历史 | 非当前纠正轮的完整PreparedRead；仅展示时恢复全部原答树 |
| 背景索引 | 旧2314清单和完整身份/依赖检查能力，磁盘原件不变 | 多份相同清单树及只读写出时再复制每项recipe |
| 来源地图的用途 | 每张map的ref、所属用途、条件和原文定位分别保留 | 不同map中逐字段完全相同内容被重复解析为多份内存对象；不能因相同正文合并不同业务 |

### 来源映射内部确有大规模重复

按SHA核整个351MB文件，逐行解析，按字段行的规范紧凑JSON字节**直接相等**去重，仅用于诊断，不改任何ref：

| 字段内容 | 总行数→不同内容数 | 行字节合计→唯一内容字节 |
|---|---:|---:|
| 正文来源登记bodyOrigins | 98,581→916 | 73.71→0.76MB |
| 物理定位sourceLocators | 136,238→3,731 | 97.00→2.56MB |
| 阅读块readingBlocks | 214,866→8,409 | 52.21→2.31MB |
| 原文originalBodies | 3,338→65 | 52.27→0.98MB |
| 不支持登记projectionUnsupported | 65,801→1,152 | 21.20→0.38MB |

八个受测字段总345,521,743B，唯一行内容29,729,582B，重复315,792,161B；不含外层字段/数组/JSONL标点，也不含将来字典ref开销。不同map的归属仍不同。这个数字不能直接说成“文件可删90%”或“堆节省315MB”：私有共享表示还需新身份/版本/引用迁移，**不纳入第一批薄修改**。

## 5. 建议先做的薄整改

保持模型、提示、任务395、输入源码、存量合同、所有已发布字节和已有本体含义不变。新增业务模型调用预算0；复用现有JDK/Jackson及当前canonical分段写出能力，不造新解析器/存储框架。

| 顺序 | 修改边界与做法 | 为什么有效／确定性收益 | 有效工时估计 |
|---|---|---|---:|
| M1 清单只读所有权 | 在CheckpointReader/PublicationSupport内部把已解析且已核的manifest交给同次只读消费者，去掉两处整树中转拷贝；内部fingerprint写出不通过Task.toJson复制recipe。对外getter和外部输入仍防御复制，保所有图/身份检查 | 不重建新版本清单，不删2314旧节点，只省无消费者的容器副本与双遍写出中的临时recipe副本 | 0.75—1.5h |
| M2 来源/日志逐行核验 | v3专用校验遍历器复用原canonical规则，每次只持一行；核header、每行SHA、集合/数量/唯一ref、canonical及断尾空行后释放。复用或增加只读字节流入口，不能暴露可修改backing array，旧List读法保持给需要全量者 | 来源映射解析层从351.36MB全部行变成最大2.45MB一行＋483个ref；可取消该层一份351.36MB临时字节分配，已有verified payload本体仍在，不谎称内存只剩2.45MB | 1—1.5h |
| M3 展示不携raw正文 | HTML/Markdown专用投影路径逐条核日志后只传业务结果和历史索引，不恢复/复制完整raw数组；完整reopenRefined仍服务后续纠正。coverage中的1006数量和实际raw可查性保持 | 切断raw→EffectiveCatalog→Projection无实际浏览器消费者的复制；这是次要收益，不能单独解决9GB | 0.5—0.75h |
| M4 零模型验证 | 直接正反例、相同正式原件导出及一次原正式链A/B；核全内容和RSS后再决定是否继续 | 证明优化没牺牲来源/结果，不以运行更快或不OOM代替正确性 | 1—1.5h |

合计约3.25—5.25有效小时；不含模型排队，也没有模型重读。收益规划：以上首批以**减少约1—3GB峰值、从原9.56GB降至约6.5—8.5GB**为优先验证区间。这是基于已见数组/容器压力的估计，不是实测承诺；堆回收和峰值所处阶段会使RSS收益非线性，不能把各项节省简单相加。来源映射该层少一份整字节分配和大List、清单少中间容器副本是更可核的工程收益。读文件总量第一批仍可能较大，LLM调用数/语义能力不变，不承诺模型速度改善。

### 第一批后才考虑的窄扩展

若仍超过可接受内存，再做Step05“核验但不携带全部payload”内部路径：仍逐文件检查模块canonical/artifactId/索引闭合、步骤各描述符/SHA、module/step链接和全部原接受条件，但每文件结束释放正文，只返回Reader私有的已验证引用/收据；最大文件约3.8MB，不同时保留341份步骤语义payload。约2—4h实现及直接检查，正式测量另列。不能改成只核receipt/header来跳过图或索引检查。

广泛改canonical编码、全局字典/按需任务库、改变存量manifest/source-map schema或把背景2314裁成395，均不捆绑第一批。若将来要做，先以现有profile证明必要，并独立评审字节等价和新旧消费者。

## 6. 正确性与验收

1. 不重读模型，不改原答，现有395/53/1006和稳定三次额度保留。操作只读原正式产物或新版本程序验证，不重新激活FINISHED运行。
2. 保留canonical逐字节、严格UTF-8、重复JSON键、坏JSON/空行/断尾、逐value SHA、唯一ref、scope/sourceBasis/checkpoint/数量、所有manifest图和entry索引闭合检查；被优化入口缺任一验证不得采用。
3. 原件与候选新实现同一输入做接受/拒绝等价；直接覆盖丢行、重复ref、改source-map值、错误SHA/归属/基线、错误Unicode、原文漂移及父/子对象修改。对外getter仍防御，私有只读共享不能允许外部修改反向污染。
4. 全部业务数组/条件/顺序/引用、53补充/1006 raw、完整source-map字节与SHA保持；图中属性/明细/商品仓库边和关系详情保持。HTML跨JVM字段顺序可不同，但browser dataset和图必须相同，不排序业务数组掩盖变化。
5. 用同一Xmx12g和同一零generation guard，分别报告正式准备、执行发布和独立HTML读取的wall、最大RSS及分配；受诊断影响的JFR运行不当优化A/B。改动后只测受影响用例，重型串行，不跑全仓套件。
6. 如果只能使HTML省内存而正式execute不降，分开报告，不能代替执行峰值验收。剩余全局按需/存储义务保持原Backlog开放。

### 实现前已核清的两处验收边界

- 现有v3来源映射Reader逐行核规范JSON、value SHA、唯一ref和总数；**尚无独立的catalog-ref集合相等证明**。逐行整改保住这些实际检查，不把它说成已证明全部材料选齐。后续若要增加集合闭合，须先明确不同ref的合法角色，不能在此次性能修改中偷偷改变存量接受条件。
- Renderer当前不消费raw全文，所以仅比较HTML/Markdown相同，不能证明已接入“不装配raw”的展示路径。必须同时检查`readRefined`真实分派，并分别验证展示专用目录不携raw、公开完整重开仍保留全部raw、坏日志尾行在两条路径都被拒绝。
- 正式A/B复用比较工具时，要按两侧真实版本处理公开来源标签。上一轮工具原用于“无标签→新增标签”，只剥离后一侧标签；两侧均已有标签时会误报业务变化。本轮工具先验证两侧已有标签都与目录一致，再对称比较业务dataset；标签不符仍拒绝，数组顺序和所有业务字段继续精确比较。原误报报告保留，不能以扩大业务忽略清单消除失败。
- 新只读流必须覆盖批量转交的所有权边界。JDK17 ByteArrayInputStream.transferTo会把内部数组交给外部OutputStream；实际对抗性测试能改坏ImmutableBytes。现用标准FilterInputStream屏蔽该快捷实现，不复制整份内容；连续read、已打开流和未来新流均保持原值。这是新接口缺陷及其RED→GREEN，不能只凭InputStream返回类型或早期26项通过宣称不可变。
- `coverage.rawArtifactCount=1006`只证明数量，不能单独证明原答全文守恒。正式fresh Reader核验五文件后，额外对before/after实际`ontology-refinement.jsonl`做描述符大小／SHA及整文件字节摘要相等核对，保全部raw字节、顺序和决定地址；不为导出该日志再启动一次全局JVM重开。该离线对账不计入Java阶段wall/RSS，也不取代正式Reader核验。

## 当前结果与边界

只读诊断阶段业务读取新增0，JDK诊断和精确重复核对完成。诊断导出的浏览器完整dataset（含数组顺序）及SVG与现有HTML相同；该诊断阶段九个生产文件摘要未变，来源映射SHA保持。诊断stdout包含JFR启动信息，HTML对象字段顺序也可能不同，不声称整个诊断stdout逐字节等于原HTML。没有将诊断图写回正式HTML。

后续M1—M3已接正式消费者，实际RED→GREEN和最终27项直接检查通过；JDK transferTo的内部数组暴露另以对抗性RED复现并用标准FilterInputStream修复。M4相同冻结输入的正式准备、执行发布、inspect和新进程HTML均exit0。全部业务记录／条件／顺序／引用、395／53／1006、351,357,941B来源映射、17,271,244B日志及完整浏览器数据与交互代码守恒，正式WITHHELD保持。原始before、被中断不安全候选和最终after分别保留。

**性能目标未达成。** 准备＋执行峰值8.842→8.260GB（降6.6%，0.581GB），耗时1529.744→2985.474秒（增95.2%）；独立HTML峰值8.464→4.769GB（降43.7%），耗时173.137→583.398秒。来源／日志不再整体保留解析行，展示也不再携raw，但全局manifest、Step05和canonical缓冲仍保留；本轮没有证明耗时回退来自哪个具体函数，不凭单次A/B猜归因。1—3GB只是原估计，不能转为已实测事实，也不追加大重构来改写这次结论。

准确阶段数据、源码／实际类绑定、审阅、零业务调用守卫与可离线HTML见[正式交付](memory-thin-implementation-delivery-20261024.md)。工程通过与性能未达标分别验收；原25项仍17项有限关闭／8项开放，原12／21内存与吞吐问题保持开放，395全语义未重审。

## 7. 后继薄整改：当前Codec的有界成本证据

本节为当前后继定位，不改写前述M1—M4结果或旧JFR所属阶段。已复核正式before/after收据只有wall与RSS，未保存user/sys CPU；原回退仍不能归到具体函数。原JFR中大文件实际FileRead约0.45／1.41秒，支持继续看解析／复制／编码，不能直接当最新全流程CPU占比。

[本次有界测量](../../../.workspace/ontology-memory-throughput-diagnosis-20261025/bounded-summary.json)复用当前正式classpath：3.781511MB实际Step05入口，一次canonical parse累计分配98.232MB；2.447975MB实际来源映射行累计分配68.010MB。累计分配不是同时可达内存或RSS。调用保严格解析及重新编码，但实现另有完整StringBuilder／String、重复byte数组和完整UTF8校验CharBuffer。

仅诊断目录的Jackson输出候选，在两个真实样本上保持准确字节，输出分配分别63.035→29.215MB、44.897→20.198MB。原默认配置的emoji／补充平面输出字节不等负例保留，显式合并surrogate为UTF8后边界夹具通过；生成器默认写深度及异常类型仍须在正式实现中验证。有限候选不是生产已经通过，不能据此声称8GB减半。

[后继薄计划](../../plans/evidence-ontology-memory-throughput-thin-remediation.md)优先处理一个现有Codec的输出／比较／UTF8验证缓冲；私有artifactId中间树副本为条件项。首先补齐相同正式操作CPU／GC计量，再按原守恒工具核全部结果和来源。全面Step05按需读取、存储字典和背景清单改写不捆绑首批；原12／21保持开放。该只读诊断阶段未修改生产代码、现有证据／原答及业务图；后继实施状态另见下文。

### 后继P0／P1／P3最终有限验收

唯一生产Codec的输出、比较和严格UTF8缓冲已薄改；18项边界新旧对照及共30项直接消费者检查通过，真实材料单次累计分配约降47.5%／52.0%。两个全新正式run复用同一395／53／1006来源范围，业务新增调用0；完整五payload字节、业务／条件／顺序、来源及图保持，历史准入仍WITHHELD。

同条件正式准备＋执行2057.048→1127.582秒（34.28→18.79分钟，缩短45.2%），峰值RSS8.577→8.684GB（增1.24%，降内存未达）。独立HTML126.406→91.387秒、RSS8.528→6.497GB，不能代替完整运行。userCPU1634.760→1120.123秒、sysCPU1188.336→642.457秒，GC暂停251.869→182.314秒；JFR累计采样权重准备／执行约降41.1%／40.4%，不是活对象或RSS，单次A/B仍有宿主／缓存边界。

P2整树副本缺少独立优先级证据，未实施。全局324MBmanifest、Step05模块／步骤各341payload及351MB来源字节仍按合同加载，不将累计分配收益冒充高内存已解决。下一批Step05完整验证但不全携payload、全局共享及按选区读取仍归原12／21；不在本批追加框架或放宽来源。准确原件、失败、计量、守恒及HTML由[正式交付](codec-thin-implementation-delivery-20261025.md)拥有；原M1—M4回退和目标未达的历史保持。

## 8. 新分阶段执行链的后续计量边界

生产整改中的分阶段链路与上文旧正式操作不是同一调用路径。当前只读代码复核确认：`OntologyConfiguredRuntime.preflightExecutor`先调用`referenceFor(preflight.frozen)`编码重建配置以求引用，随后`sameCanonical(savedFrozen.document, preflight.frozen)`又编码同一重建配置做准确比较。这是一处代码可证的同进程重复工作，尚未测得在新链路中的分配、耗时或RSS占比；不能由文件大小承诺收益。

后续先对新LOCAL、独立COMPUTATION及已接通的REFERENCE分别选择等价冻结、零业务模型的实际`execute-step`操作，保持JDK、堆和调用守卫相同，串行使用现有JDK17 JFR、GC与wall/RSS计量。若这处编码确有成本，才薄改为保留已重开核验的引用、强制比较重建配置准确字节后直接使用该引用，避免另一次求引用编码。来源、冻结SHA、canonical、新旧合同、任务图、范围和全部拒绝条件均须保持；不能先删比较再称性能优化。

实际REFERENCE在preflight核前置、Executor边界再次认证前置及独立artifact新进程重开属于不同信任边界，当前不按“重复文件名”直接删除。`UseTaskManifest`的unsigned与signed编码分别承担不同摘要，也不算可直接删掉的等价重复。新REFERENCE的artifact分派尚需完成准确Reader消费后，才可作为该kind的正式计量操作；不得用COMPUTATION Reader冒充关系读取。全局缓存、来源检查缩减和另一套性能框架不在本薄修范围。
