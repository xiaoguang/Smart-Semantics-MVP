# 本体内存三项薄整改：交付与正式对比

**本轮实施和验证完成；正确性守恒通过，整体性能目标未达到。** M1—M3已接正式消费者，27项直接检查通过。相同正式准备、发布和新进程读取全部exit0，结果FINISHED。固定395项、53条补充、1006份原答、全部业务记录和来源保持；新增业务模型调用0，没有重跑395或2314项。

## 可读取交付

- [正式链路导出的单文件业务本体图](../../../.workspace/ontology-memory-thin-implementation-20261024/formal/after/business-ontology.html)。对象属性／明细、商品与仓库边、关系字段／条件／动作／结果及全部交互保持；HTML为1,836,944字节。
- [准确性能收据](../../../.workspace/ontology-memory-thin-implementation-20261024/performance-report-final.json)、[业务与来源守恒](../../../.workspace/ontology-memory-thin-implementation-20261024/formal-preservation-report.json)、[原答日志守恒](../../../.workspace/ontology-memory-thin-implementation-20261024/refinement-log-preservation.json)、[HTML交互代码守恒](../../../.workspace/ontology-memory-thin-implementation-20261024/html-interaction-preservation.json)。
- [当前设计与加载诊断](memory-loading-diagnosis-20261024.md)、[Backlog](../../supplements/evidence-to-ontology-improvement-backlog.md)。工程检查通过不扩大395项业务语义或正式准入。

## 输入、实现和实际消费者

| 项目 | 输入与处理 | 输出／实际消费者 | 保持的边界 |
|---|---|---|---|
| M1 清单内部只读所有权 | 已严格核验的manifest由内部typed入口读取；省两份中转树深复制；内部即时canonical写出不复制recipe | CheckpointReader的UseTaskManifest | 外部输入、公开文档及recipe getter仍防御复制；完整规范字节、任务身份、图、索引、范围及来源校验不变 |
| M2 来源／日志逐行核验 | 标准只读字节流与16KiB缓冲，复用原canonical行解析；只留当前行、计数和必要ref集合 | v3 OntologyArtifactReader；旧List入口仍可收集完整结果 | 每行严格UTF8、重复键、空行／末尾LF、字段、value SHA、唯一ref、顺序、总数及基线检查；无新行大小限制 |
| M3 展示不携raw全文 | HTML／Markdown走private投影，逐条核完raw与决定地址后省略无展示消费者的raw数组 | readRefined实际分派与原Renderer | 公开完整reopenRefined及非展示读取仍恢复全部raw；独立进程重新核来源，不增加全局缓存 |

仅修改五个生产源文件：ImmutableBytes、OntologyPublicationSupport、OntologyCheckpointReader、UseTaskManifest、OntologyArtifactReader；新增三个直接测试类。未改变Schema、产物版本、模型输入、识别流程或业务定义；未新建解析／存储框架，没有运行客户构建或源码分析。

## 正式性能实测

同一冻结plan、policy-v2配置、零generation guard、Java17和Xmx12g。before为`analysis-run:ef687e8bafe3a5250239adbf088066570cc5310af066dbd0d8e7b5d6200d3677`，最终after为`analysis-run:92b82974a279c4bad4f41e0e1e360519ad160eb1a360e5147359f13f6e31b838`。两侧真实CLI依次执行start→execute-step→inspect→新进程artifact HTML；所有阶段退出0。单位十进制GB，峰值来自macOS对子Java进程的wait4，不把顺序进程峰值相加。

| 阶段 | before耗时 | after耗时 | before峰值RSS | after峰值RSS |
|---|---:|---:|---:|---:|
| 冻结准备 | 777.653秒 | 1345.536秒 | 8.618GB | 8.260GB |
| 执行校验与发布 | 752.091秒 | 1639.938秒 | 8.842GB | 7.812GB |
| 新进程HTML重开 | 173.137秒 | 583.398秒 | 8.464GB | 4.769GB |

准备＋执行：1529.744→2985.474秒，即25.50→49.76分钟，耗时增加95.2%；峰值8.842→8.260GB，约降6.6%（0.581GB）。执行单段峰值降11.6%，但耗时增加118.1%。独立HTML峰值8.464→4.769GB，约降43.7%，耗时却从2.89增至9.72分钟。**不能以网页省内存替代正式执行验收，也不能把本轮称为整体提速。** 原规划减少1—3GB峰值未达到。

本轮已确认观察到耗时回退；尚未通过新的分配／CPU归因把回退定位到具体函数。单次串行对照仍有宿主负载、文件缓存和GC限制，不据此断言所有回退均由某一修改导致，也不重跑挑选有利值。旧轮9.557GB属于另一组测量，不替换本轮before夸大收益。

不安全流的早期候选`analysis-run:05757ff190077f00398dac1dfed9729e52755efea1d30d4845465234c5f7eee1`单独保留在formal/after-unsafe-stream-candidate：start1293.427秒／8,958,050,304B；execute在已核所属PID上为修复而中断exit143。未恢复／重标该run，也未把其部分结果混入最终after。

## 正确性与来源守恒

完整对账通过，忽略清单为空；不以数量相同代替内容相同：

- catalog、coverage、admission全值及所有业务数组、条件、顺序、归属、引用保持；固定395范围、53补充及lineage保持。
- source-map完整351,357,941字节及SHA保持：`81898257e74753991e8bd4eaa7eea7f2045de0cc2b75b4f944d38f18c165458f`。
- refinement日志完整17,271,244字节及SHA保持：`45dbb8e5d2a4b0b7188f8485baa7b65eb7d74569386400fe2cf9b16fcda0daf4`；包含1006 raw、952有序决定地址和1 header，全部原答内容与顺序不变。
- 浏览器完整dataset与图保持，移除数据脚本后的全部HTML／交互代码字节摘要一致，点击内容不变；公开来源标签先与目录核值再对称比较，无私有路径泄漏。
- 原WITHHELD状态不变。结构检查、来源校验、业务审定和正式准入仍分开；本轮没有重新审定395项语义。

正式新进程Reader完整核验五个canonical文件及其来源；四份附件随后从准确收据核大小／SHA导出，避免为导出重复启动四次全局JVM。原答对账只读取实际正式日志，不替代Reader检查。

## 直接验证、审阅和证据绑定

真实RED先于实现，保留全部失败与作者回执。最终27／27：清单所有权6、canonical流式4、投影3、原manifest存储／传输6、原refinement存储4、独立重开2、canonical编码2。五个生产文件以明确Java17目标串行编译；只运行七个相关选择器，没有全仓套件。原26项GREEN与最终27项GREEN分别保留，不混称同一版本。

最终发现并修复了一处新接口缺陷：JDK17 ByteArrayInputStream.transferTo会把owned数组交给外部OutputStream。实际RED中外部write把原八字节全部改成0x5a；仅InputStream返回类型不足以保证不可变。最小修复使用标准FilterInputStream屏蔽该快捷路径，采用InputStream的独立缓冲，不克隆整值。最终对抗性回归核原值、哈希、已打开和未来新流均不变。当前Reader未用transferTo，未发现旧证据经此路径被改。原候选中断、负面测量和RED→GREEN均保留。

两次任务源审阅、整轮源审阅及最终修复波次已记录于本轮workspace的m1-task-review、m2-m3-task-review和final-review；最终M4验收以实际收据为依据。七个相关当前源文件和实际首个classpath类定义的SHA在final-runtime-code-manifest.json冻结并于正式运行后复核一致，四份测量输入SHA锁保持。所有开发调用使用已授权登录ChatGPT/Codex、正常速度；14份CLI开发回执中11完成、3失败／中断，保留原状态；它们不计为业务识别调用。业务generation guard未触发，冻结plan的新增任务列表为0。

## 重要发现与保留方案

- 紧凑目录必须先按真实合同展开再查缺，不能因表示不是数组误报漏发；本轮没有另造证据。
- 两侧已有公开来源标签时，旧比较工具只剥后一侧会误报。只修本轮私有工具，真实标签漂移仍拒绝；原误报报告保留，业务忽略清单不扩大。
- List兼容入口委托流式实现后，两入口互比并非独立证明。测试冻结八类非法输入预期，覆盖合法前缀后的坏尾行、source-map坏hash／重复ref及两种读取路径的坏日志拒绝。
- source-map Reader当前没有独立catalog-ref集合相等证明。本轮保留真实既有拒绝条件，不把完整文件／合法引文说成已证明必要选材完整。
- 当前共享工作区包含必要未跟踪基线，以精确源／类哈希与快照审阅；没有创建遗漏它们的工作树，没有commit／push／reset。
- 保存所有源码快照、请求、原答、失败、测量、比较和正式产物；仅在整轮交付后清理明确归本计划的临时progress，不删除其他计划交接或运行数据。

## 未解决及Backlog

原12／21继续开放：全局背景manifest324,094,279B、Step05模块／步骤各341 payload／155,189,617B和完整verified来源文件仍要读取。三项整改减少局部副本与整批解析，没有解决全部全局读取、canonical缓冲和持有范围；本轮另确认正式耗时回退，须后续有界归因，不默认是模型或上下文问题。

后续候选为Step05完整验证但不同时持全部payload、共享正文／按所选范围加载、存储字典及canonical编码缓冲；本轮均未捆绑实施，不跳来源、图、索引、范围或SHA检查。原25项仍17项有限关闭、8项开放；不因27项工程检查或同内容图关闭全395语义、自动判同异、完整调用→SQL和完整算法覆盖等义务。
