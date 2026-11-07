# 本体父计划五步处置与正式产物交付

## 执行结论

本轮完成已批准的五步处置：正式构建、第一层出站表示和当前纠正CLI已落地并有限验证；操作效果及新增显示归组完成G0，因缺准确已接受决定而延期，不创建新业务决定。真实数据沿用最新v25采用基线，**本轮没有新发布业务结果**，没有重跑395，没有新增业务模型调用，没有重新分析源码。

执行依据为[收口设计](../modules/evidence-ontology/production-closeout-design.md)及[原父计划的剩余五步清单](../plans/evidence-ontology-current-thin-production-implementation.md#剩余五步执行checklist)。单条纠正子计划与其原真实调用回执保留。本轮的工程通过、已有业务结果保持和缺少审阅分别报告。

## 五步结果

| 步骤 | 实际交付 | 完成边界 |
| --- | --- | --- |
| 正式运行产物 | Maven从正式源码编译；四份原字节策略资源；三份历史class摘要可再生；runtime classpath只有正式应用根和Maven运行依赖 | 不再用tmp/workspace编译覆盖。默认target/classes存在被其他编译者改写的实证，正式验收采用target/ontology-runtime；未终止用户IDE |
| 效果及显示组 | 核30行效果、4个已有组及3个操作互补决定，保留准确缺口 | 新持久化/反向证明和主单/明细同效果归组均DEFER；不启plan-v18/config-v31/producer-v26，不把旧采用扩大授权 |
| 出站减噪 | 独立config-v30、任务级投影回执与实际指纹；Factory、执行、保存、发布及独立读取同一规则 | 只处理已证机械导航行；旧v12及既有affected v16保持identity。源码、用途、连接、原recipe及真实前置不变，不改响应Schema |
| CLI解释及早检 | 显式v29使用限定v3摘要；当前执行与继承状态分开；安全失败收据、失败退出码和接受声明早检 | 原v1/v2读取保持。早检不替代完整来源/候选/权限核验，不预占额度 |
| 正式验收及交付 | 小夹具真实CLI/执行/Provider捕获/发布/新JVM及第二层读回；真实v25独立HTML及机器读取 | 业务模型调用0；真实原件未被模拟回答覆盖。既有v6模板保持，密集鼠标命中限制明确留存 |

## 修改范围

本轮相对实施前摘要，修改12个既有生产Java文件，新增一个纯投影helper；不以全工作树的历史大diff作为本轮改动量。

- CLI：`OntologyConfiguredRuntime`、`OntologyFrozenSourceRouting`、`SourceAnalysisCliCommandResult`。
- 出站：`OntologyRequestFactory`；新增`OntologyModelEvidenceProjection`。
- 认证与发布：`OntologyCheckpointReader`、`OntologyCheckpointPublisher`、`OntologyCatalogPublisher`。
- 接受预检：`OntologyCurrentPatchAcceptance`、`OntologyCurrentRecordCorrection`。
- 执行与读取：`OntologyUseExecutionContext`、`PersistedOntologyRunExecutor`、`OntologyArtifactReader`。
- 构建及资源：POM、既有启动器、四份正式策略资源；相关直接测试、运行说明、Skill和设计同步。

Importer、Completion、Renderer三份受摘要绑定源码、原v6模板及Readiness/BusinessReadingProjection均保持实施前字节。诊断脚本及测试夹具不在生产classpath。

## 验证实物

全部详细回执位于`.workspace/ontology-parent-closeout-implementation-20261102/`，保留RED、失败夹具及最终GREEN，不将编译错误当机制验证。

| 检查 | 结果与回执 |
| --- | --- |
| 正式主源码 | `formal-main-compile-06.log`：631份主源码，39.181秒，成功；不是全仓测试通过 |
| 三历史class及来源 | `formal-code-origin-and-sha-04.json`及最终核对：六类无初始化解析来自正式产物，三份旧摘要一致；HTML实际类加载另有日志，未使用的Importer/Provider不冒称在真实导出中执行 |
| 定向Java回归 | `final-direct-tests.log`：64/64；`configured-projection-run-07.log`：3/3，覆盖mixed、计算、引用及第二层发布/独立重开。此前四kind出站、v30字段/摘要反例与LOCAL正式正例保留 |
| 启动器 | `launcher-all-final-green.json`：19/19。两个正式根、重复根、外部本模块JAR、tmp/workspace/空项均拒绝；JAR路径单元使用fake Java，未执行旧JAR |
| v6脚本 | `html-interaction-green.log`：有序路径、重复经过对象、逐边字段和23条见证点击结构保持。仅校准陈旧标题断言，模板未改 |
| 真实采用inspect | `current-correction-inspect-formal.json`：CURRENT_RECORD_CORRECTION、ADOPT_SAVED_PATCH、APPLY，当前physicalStarts=0；继承CONTRACT_INVALID不冒充本次失败 |
| 错接受文件早检 | `real-cli-failure-and-precheck.json`：实际CLI在0.758秒内退出2，没有新增run；1035份预算文件保持 |
| 历史失败查询 | 同一回执：查询成功退出0，同时明确run为FAILED、旧原因未记录；不猜失败原因 |
| 业务值与出处 | `final-conservation.json`：6份正式发布文件、四kind抽样实发原件及1035份账本无新增/丢失/变化；原3/3及共享334/495保持 |
| 全部已登记归档 | `retained-archive-conservation-final.json`：3,654份原件、3,050,064,041B逐文件流式摘要一致；18.789秒、Python峰值21,065,728B，不恢复业务树、不发模型。207份保留设计原件亦无漂移 |

真实HTML为`public/业务本体全景-正式构建收口-20261102.html`，5,551,217字节，SHA256为`e81c7f819bf62b709b92605f5cd75fd6af834f73ff87e7eb0370a8dd4867ca11`，与最新采用后的原HTML逐字节一致，因此四条修复、三对采用、四量投影、23/36见证和全部67图均未被本轮改写。

机器读取使用原有`OntologyBusinessReadingProjection`，其四量角色投影会修正原始记录中混写的展示formula/unit。这是原已有机制，不是本轮新增业务修改。应与该既有生产投影比较，不能直接要求公共阅读JSON与保留原值的canonical字段逐字相同。HTML亦有原有key/隐私/展示变换。原catalog保持，公共出口按原投影验证。

## 实际减量

| 保存请求样本 | input原字节 | input投影后 | 净减少 |
| --- | ---: | ---: | ---: |
| LOCAL | 103,536 | 102,865 | 671 |
| REFERENCE | 770,583 | 770,047 | 536 |
| COMPUTATION | 103,696 | 102,546 | 1,150 |
| BUSINESS_BINDING | 581,529 | 581,312 | 217 |
| 当前journal最大已存input | 977,843 | 977,291 | 552 |

四kind及最大样本的非gap值逐值相同。最大样本来自当前journal的323个旧outcome，按文件长度上界剪枝、实际解析127份；只度量旧请求，没有派发阅读。它是该保存集合的input上限，不是395全部历史来源或未准备任务的系统上下文上限。

完整可见上下文包括指令、input、Schema和Provider包装，按原measurements逐项保留，单位为十进制MB：

| 样本 | 原完整上下文MB | 投影后完整上下文MB |
| --- | ---: | ---: |
| LOCAL | 0.146510 | 0.145839 |
| REFERENCE | 0.829128 | 0.828592 |
| COMPUTATION | 0.142282 | 0.141132 |
| BUSINESS_BINDING | 0.601744 | 0.601527 |
| 最大已存input样本 | 0.999409 | 0.998857 |

正文、组织信息、指令、Schema、包装及前置的原始分项见`actual-projection/full-context-measurements.json`。这里不是API服务内部隐藏上下文的测量，也不将未发送/缺前置的任务当成已测实际请求。

这项收益只有几百至一千余字节，不能宣称解决MB上下文容量、GB内存或提升业务语义。新表示仅经scripted Provider验证，未做新的Luna语义复测。

## 耗时、内存与读取量

同Java17、2GB最大堆、串行实际执行：

| 操作 | 秒 | 峰值RSS字节 | 说明 |
| --- | ---: | ---: | --- |
| 最新v25正式HTML | 34.511 | 775,557,120 | 未录制JFR；来源核验与导出完整执行 |
| 最新v25 BUSINESS_READING | 31.416 | 920,395,776 | 独立JVM；原有公开投影 |
| HTML＋FileRead诊断 | 35.474 | 1,098,113,024 | 独立JVM；计量开销单列，不用它代表正常RSS |

历史旧classpath的同操作参考为31.056秒/1,134,956,544B。两次不是同一编译/机器负载条件的受控归因：当前墙钟约高11.1%，观测RSS约低31.7%。**本轮没有证明整体运行加速**，也不把构建清理说成性能问题全部解决。

正常大数据核验实际3次，未逐目标重跑。其他为小夹具、失败早检及诊断工具，不重置业务预算。

JDK FileRead记录499,400条事件，累计观测3,543,662,266B读取：209.55MB的旧catalog累计约4份文件长度，76.46MB的交接catalog约8份；138.32MB和217.60MB的旧source-map分别约4份和2份。两个约325.47MB的冻结配置各流读一次。文件长度倍数不是Java方法调用数，流式哈希不等于把整树恢复到内存；旧Importer在正常HTML路径没有加载。**这也不是“第二层只读5MB磁盘”**：语义输入紧凑，旧来源认证仍有明显读取放大。

准确文件、字节及路径保存在`file-read-hotspots.json`。后续先核哪些同一次请求中的来源认证可以共用现有已核句柄，再复用；独立进程继续fresh验证。不能据字节倍数直接删除来源核验，也不在本轮追加全局缓存或存储重构。JFR明细只作诊断留存；逐事件JSON会膨胀，后续应直接聚合录制文件，不能把它作为模型输入或正常运行产物。

## 实际交互与保留问题

IAB中检查全景和六个业务场景：对象属性、单据所属商品行、五类内容按钮可用；按准确edgeKey的键盘入口能打开关系字段、路径、约束、条件、动作和结果，最新付款meaning可见。控制台未见错误。

密集SVG标签仍有原鼠标命中限制：定位付款欠款关系的文字，鼠标可落到相邻“记录本项商品”；同一目标按Enter打开的是正确最新付款说明。空白组边界也可能不触发。**不把这项鼠标问题写成已解决，亦不把它当业务关系数据被改错。** 既定模板不变，后续仅处理命中区域/标签布局，保留每条edgeKey及其条件。

继续开放：缺决定的效果/显示组、全局SAME、跨单位/币种、完整调用到SQL/状态算法证明、395全语义验收、旧大档案读取放大及密集鼠标命中。工程通过和原结果保持不关闭这些义务。

## 可复用的实施约束

- 新规则必须贯穿真实Factory、冻结、执行、私有outcome、Publisher和Reader；第二层读取v30基线也要传同一真实认证器。只有纯函数通过不能交付。
- 正例使用真实store/journal认证；测试手工Reader也需更新，不可用no-op回调消掉拒绝。故意无权的负例保持。
- LOCAL观察、REFERENCE端点证明和BINDING前置必须来自对应版本的实际prepared夹具，不能把旧K1台账伪装新观察。
- 直接javac须显式编译仅以脚本字符串启动的fake Provider；否则PROVIDER_FAILED属于测试环境，不能归于Luna。
- 冻结v30夹具保存canonical字节；不为不合法乱序夹具扩大生产合同。小字段摘要和额外字段均独立检查。
- 正式应用根唯一；本项目自身JAR不能以Maven/JDK依赖身份抢先加载。诊断类不参与生产classpath。
