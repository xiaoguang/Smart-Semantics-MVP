# 按后端入口组织的最终技术证据

现有三操作链通过显式 `assemble-materials --product entry-evidence-v2` 和技术配置 v3 生产入口证据，默认产品仍为阅读包。v2 可经正式 Reader 重开，并经来源与控制项核验交给本体 Adapter。当前前端仍来自同一技术采集链的已保存索引及同源物理文件。独立前端操作和双分支组装属于下文四操作目标。历史 `code-reading-material-set-v1/v2` 与 `entry-evidence-v1/v2` 按各自合同读取。

## 语义入口证据的已验证分支

显式 `--product entry-evidence` 与 `technical-analysis-config-with-entry-evidence` 选择带前端请求上下文的语义入口证据。生产者 `entry-evidence-from-saved-code-and-persistence` 分别对应单入口 `entry-evidence-with-frontend-request-context`、索引 `entry-evidence-index-with-frontend-request-context`、覆盖 `frontend-evidence-coverage-with-request-context`。它复用当前三操作组装，并保留全部原前端、Java 和持久化内容。原产品参数、配置、请求和两种旧阅读包查询继续按原合同读取。

这条路径经真实 CLI 和 Publisher 写入隔离夹具，关闭写入后由独立 JVM 查询索引，并由本体 Adapter 读取；新旧正文除各自元数据外一致。当前的有限验证不涉及独立前端采集或新的业务识别。详细命名范围见[语义命名设计](../semantic-naming-design.md)。

## 1. 目标与当前差距

目标不是生成业务文章，而是让程序取得某个后端入口的页面请求、Java 调用、Mapper/XML/SQL，以及实际缺口。证据生成没有 LLM。源码中的注释、原始文字和工具诊断仍保留；程序固定字段/原因文字不等于模型写作。

当前 `DefaultCodeReadingMaterialBuilder` 按入口索引顺序尝试合并多个入口，使用 `maxEntriesPerPacket` 和 Markdown UTF-8 字节上限，再追加前端材料。固定源码旧 R3 实际有47包、339条入口处置、51条前端处置；2条前端请求因容量未选。它不是339份入口文件，也不是每个 Vue 页面都有完整链。新的输出取消该合包规则：**一条后端 entryId 对应一份 JSON；一个入口不能因为相邻入口占用了容量而丢材料。**

`entryId` 对应一个已发现的 HTTP 映射及处理方法，不是一个 Controller 类；一个类通常有多个入口。多个页面可以访问同一入口，一个页面也可以访问多个入口。入口排序只为确定性存储，不表达业务顺序。

## 2. 输出目录与唯一入口

以下是目标目录形状，不是已生成文件：

```text
R4 / steps/05-business-flows/
├─ entry-evidence-index.json       全部后端入口、文件位置、状态和准确上游
├─ entry-<entryId的完整十六进制部分>.json
├─ entry-<另一个entryId的完整十六进制部分>.json
├─ frontend-coverage.jsonl        全部前端请求的匹配和纳入结果
└─ 现有步骤发布回执
```

- `entry-evidence-index.json` 是唯一目录入口；不让消费者扫描文件夹猜哪些文件属于本次结果。
- 文件名由程序从合法完整 entryId 确定性生成，不能直接使用 URL、用户输入路径或截断 ID。JSON 内保存原完整 entryId，不修改历史身份。
- 每个已发现入口均有一份文件。Java 未收集时，该文件保存入口、可用前端请求、实际失败原因和明确空缺；不能伪造 Service/SQL 正文。此文件是失败范围的证据，不是成功的完整调用链。
- 每份成功入口 JSON 包含其实际选定范围的全部正文，不依赖上游文件才能阅读；上游引用供核验来源。导出整套目录后，读取不要求原开发机路径仍存在。
- Markdown 仅可作为按需生成的技术视图，不作为新产物的主数据、容量单位或下游输入；不默认再生成近200 MB的调用树与明细重复文档。
- 前端未匹配请求没有合法 entryId，不造一个后端入口。它们保留在 `frontend-coverage.jsonl`，带完整已保存请求、调用路径和相关源码单元，不能消失在入口目录之外。

## 3. 输入与关联依据

组装输入为同一 R0 的独立前端 R1、持久化 R3，以及 R3 保存的准确后端 R2。R2包含 Step02入口和Step03 Java索引；R3包含Step04。

| 输入 | 取用规则 | 明确不做 |
| --- | --- | --- |
| R1 前端请求/源码单元 | 保留 requestId、页面实例、事件、调用实参/形参、URL/方法和未知值 | 不执行 JS，不从页面名称猜入口 |
| R2 入口清单 | 作为完整后端分母；使用 route 与 methodCondition 匹配请求 | 不按 Controller 类合并所有入口 |
| R2 Java索引 | 按 entryId 的成员关系读取方法、调用、绑定与展开结果 | 不把其它入口共享的方法自动变成本入口的调用 |
| R3 持久化索引 | 按入口自身方法或同入口已核物理调用指向的 Mapper 声明身份取绑定、statement、完整资源及依赖、SQL结果 | 方法仅在材料列表中或表名相同，均不能让全局SQL进入该入口 |
| R0 | 由组合根根据已存位置/hash恢复前端完整单元 | 不读取当前 checkout，不调用 parser 补推关系 |

所有 source basis 必须等于本次明确选定的 R0，包括有效排除范围；R3.navigation 必须指向所消费的 R2。只比较 snapshotId 不足以核对排除版本。来源损坏或错版本拒绝组装，不按普通局部未知处理。

<a id="当前三操作入口的有限v2生产接线"></a>
### 当前三操作的入口证据生产链

当前`assemble-materials`默认仍请求并发布真实的旧阅读包。新CLI只在`assemble-materials --persistence-run <已存R2> --product entry-evidence-v2`与新`technical-analysis-config-v3`的独立`entryEvidence.maxEntryUtf8Bytes/maxPublicationUtf8Bytes/maxEntries`正整数预算同时给出时选择新产品；旧配置的`readingMaterials`预算不改义或冒充新预算。新技术request-v5冻结`materialProduct=ENTRY_EVIDENCE_V2`、完整R0 basis、R2 publication与该新预算／schema／policy身份，队列重开后逐项复核；旧request-v4及无`--product`的CLI默认行为不变。该新分支从同一已保存上游重开Step02入口、Step03 `JavaCodeIndex`、Step04 `PersistenceMaterialIndex`、module6 `frontend-http-index-v1`及同R0已核源码，不重新运行JDT、Node、SQL分析或业务Provider。Step02 `entry-points.jsonl`须按实际artifact type/schema/receipt及来源重开成完整`HttpEntryPoint`，不得从`EntrySeed`或路由字符串补造handler、methodCondition、source excerpt。入口集合须与Java索引的entry拥有关系精确对账；前端请求与覆盖分母按已存requestId保留。显式HTTP地址映射若没有已核配置则不猜，保存未确认候选。

R1现仅保存v1前端索引；不能搬用上游v2 Publisher中要求`reopenV3`的门，也不能将旧R1重标成v3。当前每条`FrontendHttpRequestRecord`已保存`pagePath/sourceSha256/instanceKey/callRange/argumentBindings/wrapperPath`：按这三个页面身份字段精确分组请求，只从同一R0的verified text读取相同路径与SHA的**完整物理文件**，用`FILE_FALLBACK`保留页面源码上下文。此context仅表达已存请求与同源文件共处；没有新增事件／状态因果、选择到保存关系、JS运行路径或解析出的页面单元。R1没有请求的文件保留原FILE覆盖，不因`.vue`后缀合成页面用途。页面文件缺失、SHA/UTF-16范围不符时只将涉及该请求的入口及覆盖标缺口，不造空context或把其它入口归零。对于已存且已核页面请求，`frontendPageContextCount=0`不构成成功覆盖。配置R1在保存索引前以同R0核wrapper路径、SHA和物理范围；当前R4只接受同一已核R0链，不能把绕过此上游门伪造的坏wrapper当成可局部补救的业务缺证。

入口持久化投影不能只看`EntryCodeContext.methods()`是否含Mapper方法，也不能只信`CallSite.targets`：当前一份测试用的fake JavaCodeSession即使`OrderService.list()`物理正文仅为`return "ok";`，仍会在Mapper文件存在时登记`orderMapper.selectOrders()`假调用和目标方法。组装从已保存的入口方法键开始，只沿同一已核R0正文中caller方法拥有的site UTF-16范围及该site内连续、准确的`expression`所对应的CallSite逐步扩展可达方法键，再以这些物理可达CallSite的target methodKey选择相关绑定；入口自身方法可直接选。上下文里一个与入口没有这条物理调用链的真实Mapper调用也不能为该入口提供持久化绑定。核对失败只隔离该入口相关持久化候选，保留Java/前端正文与明确技术缺口；全局R2原索引不改。即使site和候选都存在，仍是静态候选，不等于运行时SQL执行或准确call-to-statement证明。不为此新建解析器或重跑JDT。

复用`3f7d44d`的`EntryEvidenceRequest/Set/Profile/HttpMapping`、Assembler的已存事实选取及Publisher的v2编码／闭合例程时须逐项适配当前前端类型；上游Assembler/Publisher引用的`FrontendPageContext`族和`FrontendHttpIndex.supportingSourceUnits/pageContexts`、module6 `reopenV3`当前均不存在，不得整包搬入或绕过。正式生产保持`entry-evidence-v2`文件、`entry-evidence-index-v2`、`frontend-evidence-coverage-v2`与Step05 module4 `v4`；Reader严格核`frontendPageContextCount`、入口和覆盖中的context、request↔context双向成员关系、context完整sourceUnits与覆盖正文的path/SHA/UTF-16范围/kind一致。Producer还须以R0已核原字节核这些来源；只满足Reader字段形状不等于独立源验证。

新技术result-v9单独命名`entryEvidence` Step05 publication及对应查询键，旧output-v8的`readingMaterials`仍指原阅读包；二者不互换名称或schema。旧request-v4、旧output-v8及默认CLI路径保持原读写。新CLI产品选择必须显式、随request-v5冻结并在运行前重新核同R0和真实上游；查询入口文件须完整entryId以目录决定文件名，不能接收任意路径。缺少必要来源或产品字段的请求在工具／Provider前拒绝，不能靠把旧材料换个键推进本体准入。完成判据是新增直接测试从真实已存输入组装、正式发布、fresh `EntryEvidenceReader.reopenV2`和`OntologyMaterialAdapter`，并检查旧材料默认分支仍读旧schema；此接线不证明完整前端业务语义。

新产物的正式`artifact --run <完成的R4> --key ENTRY_EVIDENCE_INDEX|FRONTEND_EVIDENCE_COVERAGE|ENTRY_EVIDENCE --max-bytes <正整数>`查询从同一R4已存`entryEvidence` publication重开；仅`ENTRY_EVIDENCE`要求`--entry-id <完整entry:64位小写十六进制>`，其余键不得带入口ID。查询需以原R4 request的controls、选定R0 basis和owner调用`EntryEvidenceReader.reopenV2`，先完成目录、索引、覆盖和文件闭合校验，再按索引中的完整ID选正文；不接受路径或由用户指定文件名。大小预算以所选canonical UTF-8字节计，失败不输出部分正文、不启动JDT/Node/Provider、不改已存run。旧阅读包查询仍沿旧键和旧Reader，不把新键转向旧文件。新三键当前只由配置CLI查询路径支持，通用`TechnicalCheckpointArtifactReader`不负责变长入口文件；同v3配置的`inspect --run`可读取已完成运行及其实际可用输出，不放行v3配置的其它技术执行操作。

## 4. HTTP 匹配放在组装中

现有 `FrontendHttpDiscoverer.link` 比较已解析路径和 HTTP method；显式地址映射尚未接通，不能说已经实现。目标把现有匹配移到 `analysis.material` 内部，在此补入配置明确的地址映射；语法读取仍留在前端发现器。匹配器只消费已保存对象，不重新启动 Node。匹配结果只在 R4保存，不回写 R1。

顺序：请求方法/原URL → 已解析路径与已知地址条件 → 后端 route/methodCondition → 全候选集合。不得按尾部字符串、方法同名、页面词义或第一条结果强连。地址条件仍未知时保留条件；唯一路径候选也不能称为真实部署可达。

复用现有匹配枚举 `MATCHED_UNIQUE / MATCHED_MULTIPLE / NO_MATCH / UNRESOLVED_REQUEST`。`BACKEND_DISCOVERY_NOT_RUN`仅保留在历史v1读取，不成为新R1记录；正式R4缺少可重开的R2发现结果时阻断，不能生成一个假空后端目录。

Spring路由若有params、headers、consumes等条件，只有已有入口记录和请求记录足以核对时才判成立；未采集、未支持或请求值未知则保留候选和未确认条件，不标`MATCHED_UNIQUE`。多候选用`MATCHED_MULTIPLE`；仅一个候选但必需条件未知用`UNRESOLVED_REQUEST`并保留candidateEntryIds。此处不增加通用路由解释器。地址映射只按显式配置操作并记录依据，不能由文件存在、代理惯例或尾部路径相似补出baseURL/context-path。

- 唯一匹配：在该入口记录中保存完整请求用法、成立条件和源码。
- 多候选或仅一个候选但条件未知：在每个候选入口的 `candidateRequestUses` 保存该请求及全部候选ID、未确认条件，明确不属于确认调用者；前端覆盖只有一条，不能按候选个数重复计数。
- 无匹配/请求未确定：前端覆盖保留完整材料和原因，不分配给任意入口。
- 前端明确关闭：R1仍保存 DISABLED 索引；每个入口标记前端未分析，而非“没有页面使用”。不要求 Node 或 Maven。
- 后端入口没有已发现的前端调用者：记录“在本次前端范围内未匹配到”，不是入口无用，也不是证明全仓不存在调用。

## 5. 每份入口 JSON 的字段合同

字段名是本轮目标，嵌套原记录沿用其准确版本；不能复制下表作为缺失数据的默认值。除明确 nullable 字段，键均必需；数组可以为空但必须与状态及原因一致。

| 字段 | 内容及不变量 |
| --- | --- |
| `schemaVersion` | `entry-evidence-v1` |
| `entryId`、`entry` | 完整身份及原 HTTP entry 记录；handler、路由条件、methodKey、参数、位置保持 |
| `sourceBasis`、`upstream` | R0与前端、后端、持久化准确逻辑引用；不内嵌宿主绝对路径 |
| `assemblyStatus` | `ASSEMBLED / ASSEMBLED_WITH_LIMITATIONS / NOT_ASSEMBLED`；不代表业务解释完成 |
| `coverage` | 分开保存后端收集状态、前端匹配状态、持久化启用/分析状态；不压成一个“有缺口”标签 |
| `frontend.requestUses` | 唯一匹配请求及页面实例；原实参、形参、NOT_PASSED、URL和地址条件不改 |
| `frontend.candidateRequestUses` | 多匹配的候选关系，附全部候选；不能当确定调用路径 |
| `frontend.units` | 上述用法所需完整Vue/JS单元及已保存位置，按unitId去重；不是只留事件附近几行 |
| `java.methods` | 本入口已收集方法的完整正文、参数、返回、控制结构、位置；按methodKey去重 |
| `java.calls` | 本入口每个调用位置、有序实参、目标声明、合法实现候选、展开状态；外部/未知/失败明确区分 |
| `java.observations` | 与确定调用分开保存的冲突候选/工具原因；不能沿被否定候选带入无关正文或SQL |
| `persistence.bindings` | Mapper声明到statement的静态绑定性质及有序参数信息；非运行时执行证明 |
| `persistence.statements` | 完整 XML 子树、动态条件、循环、include/resultMap等依赖引用 |
| `persistence.resources` | 完整 XML 原文及依赖资源；每资源一份，不截列/值或分支 |
| `persistence.sqlAnalyses` | 原 analysisCopy、变换、解析AST、状态、排序及限制；不命名为实际执行SQL |
| `sourceRefs` | 单元到同源相对路径、真实范围和已有摘要的映射；不重复存一遍全部正文 |
| `limitations` | 局部未确定/未收集范围、原错误码及相应对象ID；不添加模型解释 |

Java目标身份、候选选择、Lombok来源区分的唯一规则在[JDT详细设计](../java-code-engines/jdt-engine.md)。同一入口的全部分支并列保存，不把调用数组或文件排序解释为某次请求执行时序。

### 5.1 完整与去重

“完整入口 JSON”表示该入口**已经收集并在覆盖中声明的范围**没有在组装时再次丢失，不表示静态分析找到了所有运行时行为。

1. 每个方法、XML资源和前端单元在单份文件中只存一次，关系用原ID引用。
2. 不另外保存展开调用树；环和递归通过调用边表示，不无限复制正文。
3. 同一方法被多个入口用到，会出现在各入口独立文件中，这是自包含输出的明确取舍；底层R2仍只有共享METHOD记录，不重采集。
4. 现有上游已登记的导航深度/数量/未解析限制全部继承，不称为组装补齐。
5. 不按12入口、5 MiB、Markdown长度或模型token数重分组。模型如何读大入口属于后续Activity设计，本轮不启动。

## 6. 路径和编号

- 结构化 `sourcePath` 一律为相对 R0 根的仓库路径，使用 `/`；不能含宿主盘符、绝对路径、`..`越界或符号链接外目标。
- 目录索引中的 `file` 相对本次证据目录根，不相对调用进程CWD。比如 `entry-50b707...json`（正式文件用完整十六进制ID，示例省略不可照抄）。
- artifact/run ID保留既有逻辑身份，不把本机 `.workspace/...` 路径当关系键。
- 原始 Java/XML/JS 正文逐字保留，**不对源码字符串中的绝对路径做替换**；结构化路径可移植与改写客户源码是两回事。
- JDK/JAR工具路径只留在既有私有执行记录；最终证据记录外部类型/方法身份及环境逻辑引用，不将依赖缓存路径当客户源码。
- 原长ID继续作为持久唯一身份。短编号只在以后明确的模型投影中建立局部可逆映射；本轮不重命名历史ID，也不因为JSON里有长ID便调用LLM。

## 7. 目录与覆盖

`entry-evidence-index-v1` 保存：schemaVersion、完整sourceBasis、R1/R2/R3逻辑引用、assembler版本、实际配置、entries和计数。每个 `entries[]` 含 entryId、methodCondition、route、handler、file、assemblyStatus、局部限制数量。文件字节数/hash复用canonical receipt descriptor，不再设计第二层校验账本。

`frontend-evidence-coverage-v1` JSONL：一条HEADER，随后按 requestId 排序的 REQUEST_COVERAGE；每条保存requestId、resolution、全部entryIds、实际纳入/未纳入情况及原因。无唯一入口的请求内嵌完整请求和所需sourceUnits；已唯一纳入者用本目录entryId/file定位，避免在总表复制全文。

必须成立：

```text
R2 已发现 entryId 集合 = index.entries 的 entryId 集合 = 实际入口 JSON 的 entryId 集合
R1 请求 ID 集合 = frontend coverage 请求 ID 集合
入口内每个调用 owner = 当前 entryId
已输出所有结构化引用均在本文件或目录明确可定位
```

当 R1 DISABLED 时请求集合为0，但HEADER写关闭；未分析的前端文件范围和R1限制照常保留。HTTP请求数量不是Vue页面总数，更不是整个仓库实际请求的证明。

## 8. 容量、异常与保存

沿用现有 canonical module/step store、不可变receipt和原子安装，不增加证据数据库或新的恢复框架。Step05 module4新producer安装本索引、coverage及entry文件集合。

现有其它产品单publication默认最多64个payload；入口证据新产品按profile的`maxEntries + 2`选择受限Store容量，module/step安装、结果校验和重开使用同一规则。固定2个目录/覆盖文件＋由索引完整entryId集合推导的 `entry-[0-9a-f]{64}.json`；拒绝额外文件、重复entryId、文件名与正文身份不一致、路径越界和错artifact type。直接测试验证63入口共65文件的配置Store/fresh Reader，仍**不能声称已以339个真实入口通过完整CLI/Publisher链**。其它producer白名单和旧64文件上限保持。

`evidence.maxEntryUtf8Bytes`、`evidence.maxPublicationUtf8Bytes`、`evidence.maxEntries`是显式正整数资源上限；按**实际canonical JSON**计量，不使用Markdown计数。组装前核对入口数量及store的文件数/字节预算能否满足；文件数预算由maxEntries＋2语义文件＋既有receipt开销推导并按现有store限制核验，不悄悄放宽其它步骤。共享后端方法跨入口复制所需容量应在实现验收实测，设计不虚报固定大小。

- 上游局部未知/导航失败：保留实际入口结果文件，运行可完成但报告限制；不能声称全仓完整。
- 单入口实际JSON超限：不删正文、不改成看似完整的小包；本次组装返回具名容量问题，保留已安装上游，不发布成功证据集合。用户调整配置后新建R4，零解析器重跑。失败报告可查，但没有receipt就不能返回正式入口文件引用。
- 入口数、单入口字节或整体字节超限：显式入口证据组装在已核上游后保存有界私有 `technical-entry-evidence-failure-v1`，以请求摘要、来源、R2 receipt 和问题摘要绑定运行；输出为 `CHECKS_INCOMPLETE/BLOCKED`，不安装成功集合。独立 inspect 重核绑定后报告有限原因、上限、实际值和单位，单入口字节超限另含合法 entryId。
- 来源损坏、引用非法、写盘失败仍按原异常出口处理，不伪造容量回执；已安装上游保持。
- 原子安装中断：沿用现有receipt为准的读取，临时文件不能冒充成功结果；不自动续写结束运行。

当前直接CLI验收由 `TechnicalAnalysisSourceAdmissionTest.configuredEntryCountLimitBlocksTwoEntriesAndReopensIndependently` 覆盖：真实R0→R1→R2链包含两个Controller入口，以`maxEntries=1`执行显式v2 `assemble-materials`，保存`ENTRY_EVIDENCE_ENTRY_COUNT_LIMIT_EXCEEDED`（limit=1、actual=2、unit=ENTRIES）；配置CLI `inspect` 与独立`LocalRepositoryAnalysisAgent.inspect`均重开为FAILED/BLOCKED，且没有安装入口证据集合（`p4-two-entry-count-cli-02.log`，1/1）。

组装状态描述内容，运行状态描述操作，存储状态描述是否实际安装，三者不能互相代替。入口本身NOT_COLLECTED可形成有报告的证据集合；因存储超限无法安装集合则是本次R4失败。

## 9. 重开、导出与后续消费

新reader先核对R4 receipt/schema/文件集合，再按entryId打开指定文件及目录关系。对已安装的自包含文件重开，不要求Maven输出、JAR、JDK或客户checkout存在，也不重跑组装器。正式执行R4时的上游准入仍必须核验R0/R1/R2/R3；自包含阅读不是允许混用来源。

`artifact`增加版本明确的 ENTRY_EVIDENCE_INDEX、ENTRY_EVIDENCE（要求完整entryId）、FRONTEND_EVIDENCE_COVERAGE查询键，保留既有public Agent方法。按入口ID查文件，不增加任意磁盘路径读取。目录导出是已保存payload逐字复制及既有回执，不新跑分析；未来消费者从index定位JSON，不必解析技术Markdown或手工关联五份上游索引。

旧Packet reader、旧技术Markdown、M10、326/418 Activity及业务结果严格按历史schema读取。当前Activity/Step07未适配新入口证据时，在Provider初始化前拒绝；不能把一个入口JSON偷偷包装成旧Packet。业务适配另行设计。

## 10. 直接验收

- 两个不相关Controller入口不能合成一包；相同方法可以被两份入口JSON引用/内嵌但不串用entry-owned calls。
- 一页多请求、多页共用入口、多候选、无匹配、关闭前端、空后端、失败后端均保持分母。
- getQueryParams等已保存必要单元、完整Java、XML条件/循环/列值、ORDER BY通过发布重开保留。
- 全字段和正文由已有上游投影，零LLM；找不到的数据不由Agent补进正式文件。
- 搬移导出目录后仍可按相对路径打开；非法路径/错owner/断引用/容量及写盘失败明确拒绝。
- 至少超过64个入口的fixture验证真实store变长集合，不只测试内存DTO；只跑本次直接测试。
- 已确认错边不再进入确定调用及其SQL；正常已确认外部调用不被误报项目缺失；真实未知、Lombok限制、超时仍可见。
- 对采购“关联请购单”检查自动数据链、实际四参数、第五个purchaseStatus保持NOT_PASSED，以及当前漏选的JeecgListMixin.js第115–143行getQueryParams完整单元进入保存；不能把它验收为采购订单创建或入库付款流程。

本页规定机器材料，不增加LLM写作、SQL执行、跨版本增量复用、通用解析器或人工作证系统。

语义入口证据头以 `frontendPageContextCount` 表达前端页面上下文数量。旧格式仍使用其冻结字段 `v2PageContextCount`。Reader 按准确发布拥有者选择其中一个字段，两个字段混用或错误拥有者均拒绝。新旧内容比较只允许这处具名字段映射及原已声明的格式、生产者和产物身份差异，其他业务内容逐值核对。Schema 内部的旧 `$defs`／`$ref` 键属于旧请求身份，Java 方法改名不改变这些键。
