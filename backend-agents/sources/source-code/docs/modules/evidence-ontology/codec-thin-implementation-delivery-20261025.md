# Codec缓冲薄整改：正式交付与性能结论

**本批P0、P1、P3已完成。结果与来源守恒通过，提速成立；完整链路降峰值内存目标未达到。P2按数据门暂不实施。**

严格复用既有395逻辑范围、53补充及1006份原答；两个全新正式run都配置零业务任务和生成拒绝守卫，不重跑395，不重新分析客户源码。旧材料、提示、Schema、失败原件及三次纠正账本保持。只改一个生产类，不新增运行框架、缓存或存储格式。

## 输入、修改、输出与实际消费者

- 输入：同一policy-v2冻结plan、同一zero-business-guard配置、现有首轮／第二层canonical来源链。395是选定来源范围，背景2314manifest仍按原合同核验，不生成2314项阅读。
- 生产处理：唯一`CanonicalJsonCodec`采用已有Jackson2.21.4的逐次独立UTF8 generator／输出缓冲；保留原递归类型门、unsignedUTF8键排序、数组顺序、Unicode scalar和整数限制。固定小写hex、短控制转义、斜杠、非ASCII及surrogate合并设置。局部写入深度不增加旧encoder限制，strict reader的既有深度／数字门不变。
- `parseCanonical`仍严格解析并重新编码逐字节核对，改用已有ImmutableBytes内容相等性，省两份比较副本；UTF8验证仍用REPORT decoder，改为16,384个UTF-16字符槽位的CharBuffer循环（字符数组约32 KiB；此处订正缓冲单位，原计量及代码不变）。公开防御副本和FilterInputStream不改。
- 输出／消费者：通用module及analysis-step身份／存储、manifest专用路径、JSONL、旧工作流、本体正式Publisher／Reader和HTML全部沿原入口。输出字节、来源、范围、引用及拒绝条件保持，不改变本体识别流程。

P2整树副本不改：准备／执行／独立HTML的standalone核验第一应用帧分别约0.92%／0.78%／1.31%累计采样权重，且没有单独分离deepCopy；不足以在本批扩大存储修改。它仍是条件性后续项，不宣称没有开销。

## 直接验证：先观察RED，再最小修改和GREEN

18项Codec边界在新旧实现均通过：全部C0控制、UTF8键序、中文／emoji、长字符串、整数、数组和null；坏UTF8、孤立surrogate、重复键、BOM、尾token；strict与canonical空白／转义／数字写法边界；999／1000／1001深度；1000／1001位大整数；共享实例并发及部分编码失败后的独立成功。写深度和读深度明确分开。

另12项直接消费者覆盖JSONL保序及拒绝、通用module／step存储与篡改拒绝、manifest独立身份和严格负例、v3五文件重开、真实CLI以及旧工作流，合计**30项唯一直接检查通过**。未运行全仓套件或全量重编。

| 同一冻结真实材料 | 原件大小 | 旧Codec累计分配 | 新Codec累计分配 | 降幅 |
|---|---:|---:|---:|---:|
| 最大Step05入口 | 3.781511MB | 97.852144MB | 51.418936MB | 47.5% |
| 最大来源映射行 | 2.447975MB | 67.789712MB | 32.572984MB | 52.0% |

门禁使用JDK线程分配计数，2次预热／3次计量中位数；旧实现观察RED，新实现通过至少25%下降门。两份材料SHA和准确编码字节均相同。这是单次累计分配，不是模型上下文、活对象或RSS。

五protected类、十四提示和四组历史Schema／prompt bundle摘要在before／after首个实际加载位置保持。只有Codec首先加载的class改变，源树差集亦只有该生产类。使用现有冻结classpath定向编译该类，保留未变历史Schema class；不靠修改旧配置接受漂移。

身份证据：[main-source delta](../../../.workspace/ontology-codec-thin-implementation-20261025/main-tree-delta-final.json), [before protected identities](../../../.workspace/ontology-codec-thin-implementation-20261025/protected-before-final-check.json), [after protected identities](../../../.workspace/ontology-codec-thin-implementation-20261025/protected-after-final-check.json). P2决策证据见[profile decision](../../../.workspace/ontology-codec-thin-implementation-20261025/p2-profile-decision.json).

## 正式链路同条件对照

Java17、Xmx12g、相同config／plan／wait4／GC日志／JFR，四阶段各独立新JVM，重型串行。实际CLI为`start → execute-step → inspect → artifact ONTOLOGY_VIEW_HTML`，全部exit0。fresh HTML由现有Reader核验五文件；随后按descriptor大小及SHA导出四份原件，避免再做四次全局重开。诊断导出／离线比较耗时不计入Java阶段。

| 阶段 | wall秒：前 → 后 | 峰值RSS GB：前 → 后 | user / sys CPU秒：前 → 后 |
|---|---:|---:|---:|
| 准备 | 826.705 → 414.505 | 7.736 → 8.079 | 672.588 / 466.118 → 419.765 / 220.674 |
| 执行核验与发布 | 1230.342 → 713.077 | 8.577 → 8.684 | 962.172 / 722.218 → 700.358 / 421.783 |
| inspect | 2.613 → 2.090 | 0.213 → 0.201 | 4.802 / 0.663 → 4.341 / 0.629 |
| 新进程HTML重开 | 126.406 → 91.387 | 8.528 → 6.497 | 162.387 / 32.744 → 121.192 / 22.154 |

- **准备＋执行：2057.048 → 1127.582秒，即34.28 → 18.79分钟，缩短45.2%。**
- **同范围峰值RSS：8.577 → 8.684GB，反而增加1.24%（约0.106GB）。降内存目标未达。**
- 含inspect及独立HTML四段合计：36.43 → 20.35分钟，缩短44.1%。不能把HTML单段8.528→6.497GB（降23.8%）代替完整执行峰值。
- 准备＋执行userCPU1634.760→1120.123秒、sysCPU1188.336→642.457秒；GC暂停总和251.869→182.314秒。CPU会并行，不能当wall百分比；GC暂停不含全部并发GC CPU。

一次匹配A/B不能排除宿主、缓存及pagefault波动，不能把本次比值当未来保证。旧M1—M3的49.76分钟和本次新before34.28分钟来自不同实测，不混成当前Codec的提速基线。之前1—3GB及本批0.5—1.5GB只是规划收益，均不能写成实际获得。

### 归因与为什么内存仍大

同一标准JFR采样下，应用栈累计分配权重如下；这些是累计采样权重，不是同时可达内存、精确存活对象或耗时占比。

| 阶段 | 累计分配采样权重GB：前 → 后 | 变化 |
|---|---:|---:|
| 准备 | 235.452 → 138.636 | -41.1% |
| 执行核验与发布 | 299.991 → 178.912 | -40.4% |
| 新进程HTML重开 | 87.165 → 47.825 | -45.1% |

旧`encodeCanonical`／逐字符转义和完整UTF8解码缓冲是可核窄成本；新实现减少了这些临时表示，线程计量、CPU及GC数据支持本批提速。但全局324MB背景manifest、Step05模块／步骤各341payload、351MB来源映射原始字节和完整业务树仍按原合同加载，缓冲优化没有改变其所有权／常驻范围。JFR的GC前后heapUsed／committed也不是精确活对象；不能用累计分配减40%推算RSS减40%，更不能凭这些采样给各类活对象分摊8.68GB。

本批**没有解决全局高内存**。后续优先有界核对Step05“完整验证但不同时保留全部payload”的内部路径；原预估2—4有效工时仅为下一批规划，正式测量另列，未在本批启动。全局共享、按选区读取、存储字典和背景manifest重写也未捆绑。

## 完整守恒与正式状态

沿用原比较工具，**未增加业务差异allowlist**。已核：

- 79对象、234关系、132动作、225规则、204基础量、52指标、149维度、10影响及7过程的全部记录、条件、字段、数组顺序和引用保持；明细仍在既有对象投影内。历史issues／isolated／quarantined及899agentDecisions保持，未按性能优化清空诊断。
- 固定scope395、53采用决定及53lineage、1006raw及准确来源／base绑定保持。
- catalog／coverage／admission语义完整相同，四导出payload描述符大小／SHA相同；source-map351,357,941B、484行、SHA `81898257e74753991e8bd4eaa7eea7f2045de0cc2b75b4f944d38f18c165458f`准确相同。
- 实际完整refinement日志17,271,244B、1959行、SHA `45dbb8e5d2a4b0b7188f8485baa7b65eb7d74569386400fe2cf9b16fcda0daf4`准确相同，含1006原答、952决定和头行；不只比数量。以上共同核全五payload字节／顺序。
- 浏览器完整业务／图／管理／scope dataset相同；去除已另核dataset后，全部静态HTML／CSS／交互代码SHA相同，未泄漏本机路径或原答。HTML为1,836,944B；对象属性、明细、商品／仓库边及关系详情没有被性能改动删除。
- 原准入状态`WITHHELD`、`sourceReviewed=NOT_ASSERTED`保持。程序／来源检查通过不等于395项语义全部通过，未重新审定或自动准入。

## 重要发现及避坑

- 初始诊断中Jackson默认emoji转义与旧字节不相同，原负例保留；必须明确设置surrogate和转义，不能默认ObjectMapper替代canonical写法。
- 输出默认写深度不能新拒绝原encoder深层值；严格读的深度／数字限制则必须保持。完整类型与异常边界不能因优化而变宽。
- 新增边界测试曾误用不存在的`bigIntegerNode`，两份编译失败已保留并修为实际`numberNode`；最终旧新18项均通过。原两个测试及所有旧断言未弱化。
- 标准JFR在stdout加188B启动前缀；原完整transport另存，只在Java结束／计量之外按严格白名单移除stock日志前缀，双方同法。业务HTML内容不编辑，不把前缀误报为业务变化。
- 相同输入必须输出相同canonical字节；两个新run的runId／receipt地址不同合法。不能为了比较方便重写旧身份或放宽来源。
- 精确计量分开：文件大小／模型输入／累计分配／GC heapUsed／committed／RSS不是同一种量；I/O阈值事件不是全部I/O，采样数不是wall比例。

## 交付与后续Backlog

本批P0／P1／P3完成，P2条件项延期；原25项仍17项有限关闭／8项开放。原12／21的全局内存、按选区加载、Step05完整核验但不保全payload、全量共享与性能义务保持，不以提速扩大关闭范围；原全395语义、自动关系卡／完整SQL和算法证明、max_output_tokens问题族均未由本批解决。

- [实施计划](../../plans/evidence-ontology-memory-throughput-thin-remediation.md)
- [共享canonical身份合同](../../references/canonical-persistence-identity-contracts.md)
- [实际性能收据](../../../.workspace/ontology-codec-thin-implementation-20261025/formal-performance-report.json)
- [完整结果守恒](../../../.workspace/ontology-codec-thin-implementation-20261025/formal-preservation-report.json)
- [日志与交互守恒](../../../.workspace/ontology-codec-thin-implementation-20261025/exact-log-and-view-preservation.json)
- [更新后单文件HTML](../../../.workspace/ontology-codec-thin-implementation-20261025/formal/after/business-ontology.html)

[工作区](../../../.workspace/ontology-codec-thin-implementation-20261025/)完整保留请求、原答、失败、样本、类路径、源码快照、正式before／after及JFR／GC原件。无业务新增调用、无395重读、无客户构建／分析重跑，无commit或push。仅在结论汇入正式设计与Backlog后移除本计划自有progress，不另存第二份进度记录；历史证据／运行／原答不清理。
