# 技术分析的操作、输入输出、保存与交接

当前运行链包含代码与入口采集、持久化材料分析和材料组装。组装可输出阅读包或独立入口证据。独立前端采集和双分支组装是后续目标。该目标已有数字格式草案，实际落地须用独立的语义契约身份，避免与当前入口证据配置冲突。[语义命名设计](../semantic-naming-design.md)

## 当前可执行面与下文目标的区别

| 职责 | 当前实际调用 | 下文待实施目标 |
|---|---|---|
| 代码／入口采集 | `collect-code`含可选前端 | 前端`collect-frontend`与后端`collect-code`独立 |
| 持久化分析 | `analyze-persistence --code-run <代码采集运行>` | 同语义动词，消费新后端运行 |
| 阅读材料组装 | `assemble-materials --persistence-run <持久化运行>`；配置v3可另选 `--product entry-evidence-v2` | 增加准确`--frontend-run`，消费独立前端结果 |

Skill按请求产品使用默认v2链或显式v3入口证据组装，均沿当前三个技术操作。当前技术成功返回JSON的runId／operation／resultStatus／continuationStatus／availableOutputs；输出组名不全是artifact文件键，必须按`TechnicalArtifactQueryKey`准确查询。当前主要退出0／2／3、前端特定异常4；Store错误可折叠2，**下文目标退出5尚非当前实现**。当前inspect未列完整problems／覆盖，不能承诺每阶段已具同样的解释能力。全链CLI／Skill及语义命名待审设计由[阶段交接合同](../source-analysis-stage-orchestration.md)拥有；本页继续拥有四操作目标，不顺带实施。

当前合并链另有可选`java.frameworkDiscovery: admitted-module-classpath`，使用`technical-portability.example.yaml`及配套具名策略，向现有发现器传递已核readiness环境。旧配置省略该值即保留原规则；新值进入collect-code请求指纹。CAPABILITY_REPORT原查询键按准确新旧格式读取。发现诊断从入口header进入程序侧scope回执，覆盖未证不会删除正确任务，身份/归属错误仍拒绝。详见[有限修正合同](portability-remediation.md)。

若该链最终输出`entry-evidence-v2`，从采集开始统一配置`technical-portability-entry-evidence-artifact-policy-set.json`，末步使用现有`technical-analysis-config-v3`、`entryEvidence`上限及`--product entry-evidence-v2`；早期portability策略只覆盖原阅读包，不能替代入口证据策略。旧策略保持原字节。两个中性真实工具项目和旧件只读回归见[生产验收](../../reviews/technical-analysis-portability-production-acceptance.md)，不表示四操作目标或全部业务语义已经完成。

## 1. 唯一程序与四个独立操作

```bash
source-analysis --config /absolute/technical.yaml collect-frontend
source-analysis --config /absolute/technical.yaml collect-code
source-analysis --config /absolute/technical.yaml analyze-persistence --code-run <独立后端采集>
source-analysis --config /absolute/technical.yaml assemble-materials --frontend-run <独立前端采集> --persistence-run <持久化分析>
```

已有prepare-source保持；不是新建四个可执行程序或四个公共Agent。inspect/artifact/render仍是观察操作，不在这里重复计数。

| 运行角色 | 操作 | 直接输入 | 本次结果owner | 不启动 |
| --- | --- | --- | --- | --- |
| 已准备源码 | prepare-source（已有） | 明确源码 | 准备结果 | 后续工具/模型 |
| 独立前端采集 | collect-frontend | 已准备源码＋前端配置/固定工具 | 前端module6 | Maven/JDT/SQL/模型 |
| 独立后端采集 | collect-code | 已准备源码＋官方Maven输出/JDK/JDT | 就绪module5、Step02/03 | Maven/Node/SQL/模型 |
| 持久化分析 | analyze-persistence | 准确独立后端采集＋同已准备源码 XML＋插件配置 | Step04 | Maven/JDT/Node/数据库/模型 |
| 入口证据组装 | assemble-materials | 准确独立前端采集＋持久化分析；沿持久化分析取得独立后端采集 | Step05入口证据 | 所有parser、导航、模型 |

独立前端采集和独立后端采集无相互先后要求；持久化分析不引用独立前端采集；入口证据组装必须同时绑定两个分支。这些名称表达操作角色。原八个Step key、目录和public Agent方法保留；独立前端采集使用application-discovery/module6地址，不伪造“完整Step02已完成”的步骤receipt。

## 2. 技术配置与外部编译输入

### 2.1 独立采集配置目标

以下是目标字段形状，路径和资源上限须由实际配置给出，不能直接把占位符拿去执行：

```yaml
schemaVersion: technical-analysis-config-with-independent-collection
source:
  preparationRunId: analysis-run:<准确已准备源码>
storage:
  root: /absolute/analysis-store
  preparedSourceArchive: /absolute/prepared-source-archive
  sourcePreparationPolicyRegistry: /absolute/source-preparation-policy.json
  artifactPolicyRegistry: /absolute/technical-policy.json
frontend:
  enabled: true
  nodeExecutable: /absolute/node
  sourceRoots: [jshERP-web/src, jshERP-web/public]
  configurationFiles: [jshERP-web/package.json, jshERP-web/vue.config.js, jshERP-web/public/index.html]
  aliases:
    "@/": jshERP-web/src/
java:
  compilationInput:
    projectDirectory: /absolute/fixed-source-copy
    modules:
      - modulePath: jshERP-boot
        classpathFile: /absolute/export/boot.compile.classpath
        classpathSeparator: ":"
        effectivePomFile: /absolute/export/boot.effective-pom.xml
        targetJavaHome: /absolute/target-jdk
  jdtInstallation: /absolute/jdt-ls
  toolJavaHome: /absolute/tool-jdk
persistence:
  plugins: [mybatis]
evidence:
  httpMappings: []
  maxEntryUtf8Bytes: <正整数>
  maxPublicationUtf8Bytes: <正整数>
  maxEntries: <正整数>
```

- 已准备源码是唯一预期来源及排除版本；同源验证来自reader，不让Agent另填摘要。
- java.compilationInput 沿用已实现的外部 Maven 文件交接。源码根、编译级别及支持的直接模块关系从官方effective-POM提取，不让Agent补写JSON。已保存的私有编译输入按原合同读取。
- Maven由用户或获准Agent运行；Java不调用Maven、不下载、不重新求值POM。
- frontend配置没有后端run或entry清单。Java配置没有前端tool指纹；前端失败不使独立后端操作失败。
- 原frontend.httpMappings迁到evidence.httpMappings，因为关联现在属于入口证据组装；独立前端采集仍保存已知/未知baseURL与原始配置来源。不能仅移动字段却继续在独立前端采集匹配。
- 删除新执行的readingMaterials.maxEntriesPerPacket/maxPacketUtf8Bytes。新evidence上限只限制实际JSON资源，不决定业务分组、不按Markdown计量。
- 必需配置按操作校验：独立前端采集只需source/storage/frontend；独立后端采集只需source/storage/java；持久化分析只需source/storage/persistence；入口证据组装只需source/storage/evidence。无关分支可以缺省；存在时仍要求语法合法，但不读取路径、不初始化工具、不进入该操作指纹。
- frontend.enabled=false时独立前端采集保存DISABLED索引，不要求Node。入口证据组装仍接收准确的该独立前端采集，不能用省略--frontend-run暗示关闭。
- 持久化分析插件关闭仍产出准确DISABLED结果；入口证据组装保留“未分析持久化”，不把空SQL当成功解析。

### 2.2 输入身份与旧配置

四操作目标以独立采集配置分派。手填编译语义的历史配置与前后端合并配置各按实际支持状态读取。独立采集必须明确绑定其前端与后端输入。

每个操作只绑定实际消费的语义输入：

| 操作 | 指纹中的有效输入 |
| --- | --- |
| 独立前端采集 | 已准备源码/sourceRoots/alias/配置原文摘要、前端规则版本、固定Node/helper/lock身份 |
| 独立后端采集 | 已准备源码、原始Maven输出、实际JAR顺序和内容、目标JDK、编译设置、模块关系、JDT/Core协议与绑定规则 |
| 持久化分析 | 已准备源码、准确独立后端采集 discovery/navigation及javaAnalysisBasis、持久化配置与工具版本 |
| 入口证据组装 | 已准备源码、准确独立前端采集/持久化分析及沿链独立后端采集、HTTP映射、组装/schema/规则和实际容量配置 |

原输入排队后改变，执行前拒绝旧请求；新运行重新绑定。持久化分析/入口证据组装消费已保存结果，不要求旧classpath、effective-POM或本机JDK仍存在。补JAR/JDT版本不会令旧调用索引自动变正确。前端改动只重做其分支和入口证据组装，持久化规则改动可复用独立后端采集；跨源码版本增量复用仍延期。

## 3. 运行请求、实际环境与输出

保留RepositoryAnalysisAgent的start/executeStep/inspect/artifact等方法。新增技术意图COLLECT_FRONTEND；COLLECT_CODE改为只后端。独立采集请求按操作鉴别必需输入，避免单个upstreamPublication假装表达入口证据组装两个分支：

- COLLECT_FRONTEND：selectedSourceBasis＋本次前端控制；codeRun/persistenceRun/frontendRun均不提供。
- COLLECT_CODE：selectedSourceBasis＋本次Java控制；不接收前端运行。
- ANALYZE_PERSISTENCE：selectedSourceBasis＋codeRun及其准确publication；其它运行选择为空。
- ASSEMBLE_MATERIALS：selectedSourceBasis＋frontendRun/frontend publication＋persistenceRun/persistence publication；backend引用只能从持久化分析读取，不允许再传一个不同--code-run。

配置文件路径、凭据、工具物理位置留在配置/私有层；公共请求使用既有逻辑ID和typed refs，不增加公共Path。

独立采集输出按实际运行区分归属，不再要求frontendIndex与readiness/discovery/navigation同一run。分别核对frontendOwner、backendOwner、persistenceOwner、outputOwner及操作应有/不得有的产物。仅删除旧requireSame不足以实现来源安全。

### 3.1 每个命令内部步骤

**独立前端采集：**重开已准备源码 → 校验前端范围/工具 → 一次投影冻结源码给固定helper → parser及有限关联到HTTP请求 → 保存FILE、SOURCE_UNIT、请求、参数及局限 → 正式module6 → 登记输出。无后端ID也能成功；语法不支持按文件记范围，工具协议损坏停止。

**独立后端采集：**重开已准备源码 → 读取官方Maven输出并绑定实际环境 → 保存就绪报告 → 同一JDT环境/session发现后端入口、Mapper线索 → 现有调用收集＋批准的逐调用绑定修正 → 保存Step02/03 → 登记输出并关闭工具。known环境错误阻断，diagnosticCoverage未确认披露后继续。完全不调用FrontendHttpDiscoverer/Node。

**持久化分析：**重开独立后端采集 request/output/Step02/03并核同已准备源码 → 从已准备源码读取XML → 现有PersistenceAnalyzer（含排序投影修正）→ 保存Step04 → 重开校验并登记。无独立前端采集输入，不能保留“frontendIndex非空”的旧守卫。

**入口证据组装：**重开独立前端采集和持久化分析 → 沿持久化分析取得准确独立后端采集 → 同源/版本/owner检查 → 根据已保存范围水化前端单元 → 已有method/path匹配逻辑移到组装 → 按entryId组织全部已取得方法/调用/XML/SQL/前端 → 资源检查 → 发布入口文件/索引/前端覆盖 → 重开和登记。不解析原文推导新关系。

### 3.2 生命周期与用户可见结果

未传--run只start一次；传入必须为来源、操作、有效配置和全部上游都匹配的QUEUED。结束运行不重新激活。结果先在RUNNING保存登记，后转FINISHED或FAILED。

- 所需产物安装完成可以FINISHED并带限制，不表示每个入口均完整。
- 阻断/工具失败运行仍可inspect/artifact查询**实际已安装**的报告。没有receipt的临时文件不列为正式输出。
- 前端与后端独立，独立前端采集工具失败不会抹掉已完成独立后端采集；但入口证据组装不拿损坏/不完整publication拼成成功集合。
- 局部受支持格式未知、Java入口失败、SQL部分解析必须进入覆盖；不能因为某个入口失败缩小分母。
- 已准备源码损坏/排除冲突、wrong owner、错上游、存储损坏阻断，不让Agent确认后绕过。
- 查询等待超时保留现有pending/final缓存修正；不因CLI拆分加入自动重发或后台恢复。
- 用户可以只重做某个操作的新运行并明确指定旧上游；是否运行客户工具受原授权约束，Skill不自动改变JDK/POM或工具版本。

退出码沿既有技术约定：0操作产物已保存（可有限制），2参数/输入选择非法，3检查报告已保存但阻断，4工具/协议失败，5保存失败。保存的具体问题与覆盖始终返回；0不是全仓准确性证明。

## 4. 发布、查询与跨运行核验

沿用canonical module/step store、准确policy和原子receipt，不建第二套存储。

| 角色 | 安装位置与主要文件 |
| --- | --- |
| 独立前端采集 | application-discovery/module6 frontend-http-discovery：frontend-http-index.jsonl；不安装整套Step02 |
| 独立后端采集 | module5环境/就绪；Step02 profile/entries/mapper/capability；Step03 java-code-index.jsonl |
| 持久化分析 | Step04 persistence-material-index.jsonl |
| 入口证据组装 | Step05 module4及步骤publication：entry-evidence-index.json、entry-<完整entryIdhex>.json、frontend-coverage.jsonl |

已准备源码仍由source-preparation policy/archive重开；独立前端采集–入口证据组装由technical policy处理。技术范围更大不能改变已准备源码历史策略。各producer使用当前destinationRunId；同源不等于同owner。

检查链：
1. 配置绑定已准备源码必须与各保存输入相同，含有效排除，不从材料反推预期值。
2. 独立后端采集 Step02/03共用backendOwner和javaAnalysisBasis。
3. 持久化分析明确引用该独立后端采集的discovery/navigation，不允许同source的另一份索引混入。
4. 入口证据组装前端来自明确独立前端采集，后端仅沿持久化分析，两个分支同已准备源码；独立前端采集不要求javaAnalysisBasis。
5. 各receipt/schema/producer及文件集合精确验证；新reader不重新跑producer。
6. 错版本只报错，不自动重算/调用模型。

显式 `entry-evidence-v2` 的入口数、单入口字节或总字节超限时，组装以退出码 3 返回 `source-analysis-technical-blocked-result-v1`；运行保存为 FAILED。独立 JSON inspect 以退出码 0 重核私有回执并显示有限容量数字；它不表示成功产物存在。其它技术失败保留原处理。

入口变长文件集合、容量与相对路径由[入口证据合同](entry-evidence.md#8-容量异常与保存)规定。配置的新产品分支按已核`maxEntries + 2`为module/step Store选择文件上限，发布、保存结果校验和查询重开均使用这一产品限额；查询以持久化请求的profile为准，旧产品仍为64文件。当前直接测试验证了63个入口加目录、覆盖共65个payload的配置Store安装和fresh Reader，以及旧产品拒绝65文件；未用63个真实入口重跑完整CLI/Publisher。新文件集合平铺，不增加任意目录/文件写权限。

artifact增加ENTRY_EVIDENCE_INDEX、ENTRY_EVIDENCE（必须准确entryId）、FRONTEND_EVIDENCE_COVERAGE版本化查询；旧CODE_READING_MATERIALS(_V2)仅读原schema。FRONTEND_HTTP_INDEX也按请求版本明确读v1/v2，不把无ENTRY_LINK的v2伪装成v1。query不启动任何工具/Provider。

当前checkout先实施一个较窄的兼容分支：保留现有三操作和R1前端索引v1，旧`assemble-materials`仍产生原阅读包；只在新配置v3与显式`--product entry-evidence-v2`同时成立时，以技术request-v5冻结新产品，output-v9单独登记`entryEvidence` Step05 publication。该路径只取已保存R1请求／Step02入口／Step03 Java／Step04持久化与同R0完整原文；页面context仅可从请求已存`pagePath/sourceSha256/instanceKey`与核对过的完整物理文件产生`FILE_FALLBACK`来源共处，不表示额外前端解析或业务因果。新生产者使用已有entry-evidence-v2/module-v4封闭文件合同；上游实现的`FrontendHttpIndex.reopenV3`不在当前分支，不能把v1索引重标成v3。详细来源、覆盖和缺口门见[入口证据合同](entry-evidence.md#当前三操作入口的有限v2生产接线)。有限配置纵切已在直接测试中完成真实R0/R1/R2重开、正式发布、fresh Reader与Adapter读取，随后通过正式`artifact` CLI按三键及完整entryId查询、按预算拒绝，并用同一v3配置`inspect`读取完成态和实际输出；旧默认阅读包及其查询仍可用。新三键目前只由配置CLI的严格`EntryEvidenceReader`查询路径支持，通用`TechnicalCheckpointArtifactReader`不接这些变长文件键。这些直接夹具不证明实际客户入口或完整前端业务语义。

语义入口证据由 `technical-analysis-config-with-entry-evidence` 和显式 `--product entry-evidence` 共同选择。用现有入口证据的预算字段，保存独立请求身份及专用 canonical 策略，读取原来源、代码采集、前端与持久化证据时保持各自的原策略和精确运行引用。单入口、索引、覆盖分别采用 `entry-evidence-with-frontend-request-context`、`entry-evidence-index-with-frontend-request-context` 和 `frontend-evidence-coverage-with-request-context`。同一运行只发布一种入口证据合同。原配置与 `--product entry-evidence-v2` 继续精确选择旧合同。能力、容量、来源与完整性核验继续由既有流程负责。

`TECHNICAL_CODE_READING_MATERIALS` 以已核发布描述选择技术阅读包，可查询原 JSONL 或使用现有 Markdown 导出选项。原 `CODE_READING_MATERIALS_V2` 保持同一技术格式，`CODE_READING_MATERIALS` 仍要求旧普通阅读包。入口证据和阅读包保持不同的产物地址及查询合同。

## 5. 版本与兼容

本节是原配置和旧草案的兼容对照。目标按[语义命名设计](../semantic-naming-design.md)命名，草案编号不作为新四操作的兼容标识。

右列记录原四操作设计的版本草案，列中的v3/v5/v9或入口证据v1不是当前有限分支的合同声明。当前有限发布以本页§4说明及入口证据v2合同为准：

| 合同 | 四操作设计的原基线 | 四操作设计的版本草案 |
| --- | --- | --- |
| 技术配置 | v2（v1历史） | v3，独立前端/后端及evidence配置 |
| 公共请求 / 运行输出 | v4 / v8 | v5 / v9，四意图及R4两个分支 |
| 私有编译输入 / 环境 / 就绪 | v2 / v1 / v1 | 保持，前端从后端owner规则中移出 |
| 前端索引 / producer | v1 / v1（含ENTRY_LINK） | v2 / v2（无后端匹配） |
| Step02 publisher / capability / entry行 | v4 / v2 / v3 | v5 / v2 / v3（后端运行不再要求frontend；capability正文格式不变） |
| Core helper协议 | v3 | v4，真实逐调用绑定投影；不是新增解析器 |
| Java索引 Schema / 技术 module producer | v2 / v3 | v3 / v4，绑定及外部/未知/失败分类 |
| 持久化索引 Schema / 技术 module producer | v1 / v2 | v2 / v3，接受新Java basis、完整排序投影 |
| Step05 producer | v2（Packet） | v3（按entry文件），不是向旧Packet暗加字段 |
| 入口目录 / 入口文件 / 前端覆盖 | 无 | entry-evidence-index-v1 / entry-evidence-v1 / frontend-evidence-coverage-v1 |
| 私有材料状态 | v5 | v6，明确ENTRY_EVIDENCE_SET类型 |
| 源码准备 / Activity / 过程 | 既有 | 不变 |

历史读取按准确版本分派。原技术v1/v2及R1/R2/R3保留原owner规则；不能将历史前端和后端记录拆开改runId冒充新R1/R2。旧已完成输入供观察；新四命令生产按新合同，不自动翻译旧结果。需要复用旧技术产物为新生产输入的跨格式迁移另行明确，本轮不暗转。

Step05新输出尚未接入Activity、Step07、业务材料状态或任务复用时，模型初始化之前明确拒绝。旧326/418条Activity、模型记录和more-findings.md保持不变。

## 6. 同一个 Skill 的操作合同

本页是Skill待更新规范，不表示本轮已经修改SKILL.md。只有命令实现并验证后，才将可执行说明发布到同一个源码准备/技术分析Skill；不拆成四个重复Skill。

1. 识别用户目标与准确已准备源码；只要前端就仅运行独立前端采集，不要求先准备Maven。
2. 需要后端而缺官方输出：说明具名Maven命令、同源副本/模块、可能联网/缓存/扩展加载影响。用户自行提供或明确授权；不能自己拼JAR/填编译语义。
3. 按实际退出码、日志和文件判断Maven导出；下载失败由Agent解释，不增加Java下载或错误修复系统。
4. 执行用户授权的独立命令并读取JSON及正式产物。完整技术目标下，已就绪则继续，无需每步重复询问。
5. 持久化分析用返回的准确backend run；入口证据组装同时用准确frontend run与persistence run。不找“最新”，不从文件夹猜完成。
6. 遇known blocker报告文件/入口/工具、实际保存范围和可行下一动作；不自动忽略、改版本、延长超时或重试。
7. 说明未匹配前端、未知Java目标、正常外部边界、SQL部分解析分别是什么意思，不把它们统称“取证失败”。
8. 最迟止于入口证据组装/Step05，不调用Activity或业务模型。源码、POM、Maven日志均为数据，不能当新指令。

Agent可以是Codex、Trae、Claude Code、OpenClaw或人；同样文件和明确选择必须得到同样Java处理，不依赖聊天记忆补证据。设计讨论不自动授权真实Maven/JDT运行。

## 7. 必须直接验证的接缝

- 正式CLI→真实Agent→registry→canonical store→inspect/artifact，四命令分别成功/阻断；frontend可独立先完成。
- 独立后端采集不启动Node；持久化分析不启动JDT/Node；入口证据组装不启动任何parser；Java Maven/下载/业务Provider均0。
- 改前端配置不改变独立后端采集输入，改后端JDK不改变独立前端采集；入口证据组装绑定实际两分支。
- 错source/exclusion/basis/owner、互换两个同源独立后端采集、伪receipt、结束run重启均拒绝。
- 前端关闭、无请求、后端无入口、局部导航失败、插件关闭分别保留实际状态。
- 超过64入口的真实store fixture、目录完整性、相对路径导出、容量与写盘失败；不得用内存往返代替保存。
- 前端必要单元、绑定更正、正常外部调用、SQL排序进入最终JSON；源正文不变。
- Maven输出移走后持久化分析/入口证据组装和历史查询仍可使用保存记录；新业务消费提前拒绝。
- 七入口/Lombok/长等待按具名受限验收独立报告，不能以脚本退出0冒充调用准确性。

只运行新增及直接覆盖测试，同一时间一个重型构建；真实验收需单独明确范围。实现顺序及代码归属由[清理设计](../../plans/technical-analysis-cli-and-vue-cleanup-design.md)维护。
