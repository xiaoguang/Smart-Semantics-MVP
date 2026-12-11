# 调用记录与同包对照：薄设计

状态：**本轮四文件实现、41项检查及8次真实对照完成；识别仍不稳定。** 归属[模型任务执行](model-job-execution.md)和[实验协议保真后继计划](../plans/provider-call-recording-and-comparison.md)。保留此前所有运行、失败、原答、额度及已采用结果。

## 1．目的与能回答的问题

采购和库存两份样本，在本项目送给Codex CLI的正文、提示和Schema相同时，产生了不同回答。现有事实能够定位到“CLI返回的原答已经空/错”，不能观察CLI及服务端内部为何如此。本次只补调用边界的记录，再比较直接调用与正式路线；不承担保证模型业务正确的职责。

历史基线：实验采购0/36、库存21/28；正式c363772…采购0/27、库存0/17。前后采购READ的384B原答完全相同，采购新盲读存在实体引用整体加一的错位。它们是观察结果，不是以后必须输出的答案或数量。

两个准确范围：U110为采购页面中的关联来源单据列表，U10为其它入库相关查询；不是重新识别整个采购和库存模块。材料沿[两题真实实验原件](../../.workspace/second-reading-discovery-experiment-20261118/manifest.json)和[本次正式完整协议回执](../../.workspace/source-scope-independent-reading-production-20261119/real-verification-final.json)认证。

### 已有记录与需要补齐的部分

| 项目 | 当前事实 | 本次处理 |
| --- | --- | --- |
| 完整业务input、systemInstructions、Schema、原答、native task及终态 | 已保存 | 准确引用原件及摘要，不再复制正文 |
| 正式运行的启动器SHA | 已在冻结providerIdentity.launcherSha256保存 | 复用并核对，不再造启动器注册表 |
| 实际进程argv、cwd、启动/结束观察、退出码及成功stdout/stderr | 未逐调用完整保留，临时目录随后删除 | 增加私有调用侧车 |
| CLI版本、每次运行前后的实际启动器身份 | 现有实验无完整逐调用见证 | 记录实际取得值，不能补写历史 |
| CLI最终组装的messages、服务端模型快照/采样/finish reason/usage | 现有产物不能证明 | 仅在CLI实际输出时保留其原文；否则UNAVAILABLE |

需要订正此前“CLI摘要没有记录”的过宽说法：正式run c363772…的[冻结配置](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/journal/ontology-configurations/967b2f0c505f1343206f06f488055d6bf78273df2ac79e941a0dc1ac8d50c1fe.json)已有启动器SHA `5113cd67…`。本轮只读探测为`codex-cli 0.169.1`、当前SHA `5a314a80…`，说明此后启动器文件发生过变化；**不能倒推为此前空答的原因，也不能据此认证原实验当时的CLI。** [只读探测回执](../../.workspace/provider-call-recording-design-20261119/local-cli-readonly-capability.json)不是执行授权。

## 2．选择的最薄路线

在已有Process边界增加可选观察：启动前保存请求快照，进程返回或异常后、删除临时文件前保存结果快照。复用现有私有Store的阶段记录；不改模型输入、提示、Schema、业务原答或发布格式。

不采用：另做HTTP Provider/代理/抓包服务；全量记录用户目录/环境/认证；改业务格式逼模型答对；为不同业务写专用检查；外置一个绕过正式Provider的替代启动器。它们改变更多变量或不属于本次目标。

本机CLI已由只读`exec --help`确认支持`--json`，但**本计划不加这个参数**，因为它会改变实际调用。先保留当前已经产生的stdout/stderr，不为取得更多字段再改CLI参数。缺失的服务端信息继续保留缺口，不把普通文本冒充结构化事件或HTTP wire。

## 3．四个生产文件及真实接点

| 文件 | 最小职责 |
| --- | --- |
| `adapter/provider/ProcessCodexSubscriptionCommand.java` | 带可选observer的Process实例；请求/结果观察；临时日志删除前有界保留；原argv、stdin、Schema、返回值和失败分类不变 |
| `adapter/provider/CodexSubscriptionStructuredProvider.java` | 新增可选逐请求observer factory重载；每次调用创建携带该次观察者的Process；原工厂、构造及测试command注入保持 |
| 新`adapter/provider/CodexSubscriptionCallRecord.java` | 一个不可变小载体，只有REQUEST/OUTCOME及有界诊断；不是新执行器或日志框架 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 仅当前source-scope/shared-budget阅读执行入口安装观察者，绑定已有run/journal/shared/task；读取现有阶段侧车并保存私有完整性摘要 |

路径前缀均为`src/main/java/org/sourceanalysis/app/`。不改`CodexSubscriptionCommand`、`StructuredModelProvider`公共接缝、Refiner、Loop、Store、Publisher、Reader、采集或首轮合同。无新CLI命令/查询键，不把诊断放进公开目录。若实现发现必须改变这些边界，先保存准确消费者差额，不顺带扩建。

Provider专属拟定入口：

```java
forRefinementMaterials(CodexSubscriptionProfile profile,
    Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory)
```

旧单参数入口及注入command构造不变。旧模式无观察者时行为不变。只在已支持的当前普通native阅读路径启用，不声称默认活动、首轮所有调用都已有新记录。

## 4．准确绑定、持久化与身份

Runtime的native执行入口当前已同时持有runId、journal及shared binding（约5008行），不需要回头向采集或首轮取新字段。Refiner先保存`ontology-started`再调用Provider（约760/768行）。因此observer factory能够按实际request.taskId读取真实started，核taskKey/kind，取得原inputFingerprint。

正式路线的绑定包括：真实run、phase=`ontology-refinement`、native task、started规范摘要、inputFingerprint、共享cohort、物理attempt key。物理键调用已有：

```java
journal.ontologyReadingAttemptKey("ontology-refinement", taskId, inputFingerprint)
```

不能误用Runtime的providerBindingKey=`ontology-codex`作为预算phase。native task、源码材料task及模型outputTaskRef分开；后两者通过已有完整请求查回，不在调用侧车里重新猜对象或按业务名匹配。

复用Store已有方法，无新增存储实现：

```java
writeStageAttemptRecord(taskKey, "provider-call", 1, "request", requestRecord)
writeStageAttemptRecord(taskKey, "provider-call", 1, "outcome", outcomeRecord)
readStageAttemptRecord(taskKey, "provider-call", 1, recordName)
```

实际目录为`journal/model-jobs/<run>/<phase>/<task>/provider-call/attempt-1/{request,outcome}.json`。当前Refiner准确`maxAttempts=1`；不新造重试次数。不要用`Store.write()`混写`reviewed-result.json`：该文件会被当作reviewed结果枚举。

历史回答无侧车时报告`LEGACY_NOT_CAPTURED`，不能造一份新收据补进历史。精确恢复已完成回答不调用Provider，也不生成“新启动观察”。侧车是诊断证据，不是预算、业务接受或运行收口授权。

## 5．每次保存什么

| 请求快照REQUEST | 结果快照OUTCOME |
| --- | --- |
| 调用ID、上述run/task/started/attempt绑定 | 同一调用ID和绑定 |
| 实际有序argv、declaredCwd原路径及cwd物理路径；解析失败标UNAVAILABLE | 实际PID（若已启动）、时间、墙钟、退出码（若取得） |
| 真正写stdin的UTF-8长度/SHA、Schema长度/SHA；对应原请求引用 | started/ended、timeout/interrupted/start failure及已知结束情况 |
| 实际启动器realpath、启动前SHA/文件属性；已冻结期望SHA | 启动后SHA/属性，明确是否发生变化；不反造启动时版本 |
| 本地实际取得的`--version`文本、状态；requested model/low/default/timeout | CLI最终JSON文件的长度/摘要及原raw引用；有界stdout/stderr及完整/截断标记 |
| 明确的API环境删除策略、CODEX_HOME路径摘要及少量非认证环境摘要 | 仅有真实输出才能引用其远端模型/usage/结束原因；其余UNAVAILABLE |

不重复嵌入全部stdin、源码或原答。完整请求继续由现有私有request保存；侧车摘要必须能与它逐字节核对。若意外终止导致原请求或结果缺失，只能记录缺口，不能声称完整复现。

`--version`是有界本地能力探测，不是业务调用；可在本Provider实例预检一次并绑定实际启动器SHA，建议3秒/4KiB上限。失败记UNAVAILABLE，不把它伪造成模型失败。启动器每次流式核SHA；如果它是包装器，不把包装器SHA冒充内部native binary SHA。运行前后相同不等于绝对排除了中间替换，不承诺OS原子锁定。

环境仅记录白名单的存在性和摘要，例如PATH、LANG、LC_ALL、TZ、代理配置；不保存代理凭据或任意环境值，不读取auth文件。相同CODEX_HOME不证明账号内部状态永远不变。

### 保存边界与开销

- 每个stdout/stderr最多保留1MiB数据，超限保留首尾及原始字节数/位置，明确截断；摘要标明是完整文件还是仅保留片段，不能混用。
- 完整输出摘要复用既有8MiB raw上限；超过时记未取得完整摘要，不额外复制无限响应。请求hash利用本次实际发送字节；不再展开证据树。
- 新增持久化侧车每次上限3MiB（含Base64和元数据），8次最多24MiB，不含原本就保存的请求/raw。额外活跃诊断载荷约2MiB/调用，JSON编码暂态另计；4GiB堆验证，不预报RSS降低。
- **本计划不修现有临时stdout/stderr文件运行期无磁盘上限、成功响应先完整readAllBytes的问题。** 新增记录有界不等于旧进程全程磁盘/内存有界。改管道排空属于另一个传输行为，不借日志需求扩大范围。
- 不新增tokenizer/远端状态解析器。不以字符串猜测token限制、模型实际版本或可靠重试类别。

## 6．记录失败不能制造新的未知调用

观察者及factory异常必须与业务生成隔离，尤其**已完成调用的侧车写失败，不能从generate重新抛异常，把已结束请求改成UNKNOWN_STARTED**。原raw保存和预算终态规则保持，不吞掉它们本来需要处理的错误。

比较前用模拟进程和现有Store验证可写及绑定；真实批次中如仍出现观察缺口，现有成对/批次调度不新增逐条熔断：保存当前批次已得原答及真实终态，最多完成该批已冻结的4次安排；不启动下一路线、不重发补日志。记录完整性单独失败，不假装本体未识别或调用仍在运行。运行前只有REQUEST而无OUTCOME，只能证明“准备调用”；沿原预算保护未知STARTED。

新JVM用现有Store重读两份侧车，核started、原请求、raw及账本。完整性摘要不是可信快捷标记，不能跳过这些逐项对应。

## 7．最小真实对照：最多8次，只变调用路线

用户已批准本次最多8次真实对照，实施派发前另核原共享余额。A为新的隔离直接Provider驱动，B为现有正式CLI/native路线。A不改已绑定的旧实验文件，伴随驱动复用其准确请求与原预算接口；它仅为本次诊断，不注册为生产入口、备用识别路线或新的框架层；两路线使用同一新固定正式JAR、同一固定CLI启动器及normal Provider工厂。

两路线都串行1、Luna/low/default、fastMode=false；账号配置位置及明确环境对齐。prompt、input、Schema、presentedPrompt与原金样逐字相等，不加入日志字段，不修改CLI argv（尤其不加`--json`、seed、温度或新提示）。原生job/Store键不同，模型输出身份保持。

| 批次 | 顺序 | 路线 | 实际请求 |
| --- | ---: | --- | --- |
| 第一批 | 1、2 | A直接Provider | 采购READ、库存READ |
| 第一批 | 3、4 | A直接Provider | 采购盲读、库存盲读 |
| 第二批 | 5、6 | B正式CLI | 采购READ、库存READ |
| 第二批 | 7、8 | B正式CLI | 采购CHECK、库存CHECK |

第二批沿现有READ批后CHECK批，不改调度器；A也按同样顺序，避免另混入历史并发2与本次并发1。第一批4次只完成A，不声称已经比较两路线；记录门通过才做第二批。即使答空/业务错，也继续既定比较，不为修答案加调用。两条路线各自每用途两次独立识别，不是对前一新答案作接受，也不合并/投票。

A的本地执行角色/物理键显式绑定其自身run/phase，不能把原实验两角色共享的模型输出号当日志jobKey。B沿原Refiner身份。双方沿原cohort记账，不新建cohort、不重置历史目标轮次。8次含失败启动；不额外重试，未知STARTED不重发。原C363成果等只作对照/材料，不能冒充新回答。

为最薄接线，本次不再安排反向路线重复。A先B后的时间差仍是限制；若出现差异，不把先后相关性或4份样本当因果/准确率证明。

## 8．验收与结论边界

1. **记录门：** fake executable捕获真实argv/stdin/Schema；观察开关前后除临时文件坐标外调用一致，响应/失败/预算相同。请求、成功/失败/超时/中断及观察写失败不串号；私有信息不进入公开结果。
2. **历史门：** 新构建严格重开旧183和c363，输出同原件；新侧车不要求旧回答补字段，不修改账本或业务目录。
3. **真实门：** A/B全记录可按native task准确连到本次raw；B正式发布及新JVM查询保真，原答、来源、旧业务结果保持。必要临时路径原样报告，不删除差异后说所有条件完全相同。
4. **人工效果比较：** 每份先列本答实体顺序，再逐条解析关系端点对照其文字/源码；分别记空答、错号、未知和可对应项。记录数不是正确率，不写业务预期答案，不加Java语义校验，不自动采用。

| 实际发现 | 允许结论 |
| --- | --- |
| 项目实发prompt/schema/配置或launcher见证不同 | 发现具体可核差额，先定位该处；不能只因本体错答修采集 |
| CLI原始JSON正确而outcome/正式候选不同 | 程序保存/投影差额，应最小复现 |
| 同路线相同可观测条件两次回答不同 | 已观察当前输出不稳定；不计算错误概率 |
| A/B可观测条件相同但原始回答仍不同/错号 | 差异位于回答端；没有证据指向本项目搬运/保存，不宣称唯一模型内部原因 |
| CLI/远端必要信息仍未输出，或记录不全 | 证据不足，保留UNAVAILABLE；不能归咎CLI或模型能力的某个唯一原因 |

补记录不能恢复旧CLI二进制、旧远端请求或旧服务端状态，也不能凭同一个CLI的两条应用路线穿透其隐藏行为。**本次目标是缩小原因范围并形成可核证据，不承诺证明模型为何每次选空。**

## 9．本次实现的准确范围

四个已批准生产文件已接通可选观察，旧入口维持原行为。`declaredCwd`保存ProcessBuilder原路径，`cwd`在临时目录仍存在时解析为物理路径，解析失败单列UNAVAILABLE；macOS别名不通过改实际调用解决。正式Runtime仅在当前source-scope/shared阅读分支安装观察，不宣称首轮及所有历史模式都有新侧车。完整性摘要只提供索引，不能替代独立重核。

41项直接检查及两份旧目录新JVM严格读取已通过；准确回执见[执行计划](../plans/provider-call-recording-and-comparison.md)。新真实对照状态跟随该计划，不把候选数量、两答一致或日志完整当成业务采用。

本次8份原答与正式保存一致；直接31/0、16/0，正式29/0、0/11。原共享段184→192。详见[交付](../reviews/provider-call-recording-comparison-delivery-20261119.md)。
