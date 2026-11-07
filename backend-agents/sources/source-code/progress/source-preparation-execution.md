# Progress: 源码准备实施统筹

- Status: COMPLETE（步骤0–8的本轮范围已验收；最终同版直接相关测试168/168、质量BUILD SUCCESS；跨版本增量复用仍属backlog）
- Agent role: GPT-6 Sol / xhigh 负责调度、设计文档、方向判断、debug及限定复审；Terra/xhigh实现，Luna/xhigh直接测试
- Model: GPT-6 Sol / xhigh（方向与复审）
- Started: 2026-09-25
- Last updated: 2026-09-26
- Scope: prepare-source、结构化问题、不可变刷新/排除、必要公共来源检查、模块内 Skill；无真实业务生成
- Owning plan: docs/plans/source-preparation-implementation-plan.md，按用户最新批准的实施表执行
- Approved inputs: 既有设计、程序和临时 fixtures；历史运行只读
- Current branch/worktree: 正式 source-code checkout，codex/source-preparation；启动 HEAD 5597c4a52d0f7ba276585ff2206c650ff2d2323a

## Completed

- 已读取适用 AGENTS、计划及详细设计；核对当前工作区存在上一轮 Activity 未提交补丁。
- 受保护 more-findings.md SHA256：59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e。
- git ls-remote 实际确认 origin/main=5ceb11115edd23e64d464b8a41b2e3caad27b651；本地已有14个历史计划提交领先，未尝试reset或替换。
- 已在当前HEAD建立独立分支；保存原工作区binary diff到忽略的本轮工作目录。
- 已批准源码准备设计独立提交为 c939cf7；未提交 Activity 补丁未纳入该提交。

## Current state

- 步骤0–8本轮范围已完成。`UNKNOWN`同路径未知子树只允许具名目录排除的边界已由22项合测覆盖。步骤5准备来源只读视图、请求v3、输出v7、来源范围投影、v4来源配置解析、具名准备运行 fresh reopen、历史Step01只读元数据身份投影及Step05/M10真实消费门禁已接线。旧Step05 v4/M10 v3材料缺准备版publication和有效排除证明，`PREPARED_SOURCE`选择下故意拒绝复用；LEGACY仍按实际Step01身份检查。M10每次重开校验receipt upstream artifacts与state businessFlows publication的实际payload refs。新增消费者fixture证明排除的Java/XML不进入prepared reader、`VerifiedJavaProject`、`PersistenceAnalysisRequest`或`MapperXmlResourceView`，单项1/1及最终直接相关168/168通过，且不启动JDT/SQL解析。步骤6正式 `prepare-source`、inspect、artifact及步骤7 Skill/脚本行为均已实现。资源上限停止枚举后，派生EXCLUDE已知触发文件不能证明未知尾部完整；生产问题只允许NEW，3项新增测试覆盖派生不消除未知尾部及NEW预声明排除后的完整核验。最终同版质量BUILD SUCCESS。未从准备版来源直接生产新Step05材料，也未执行真实客户JDT/业务模型。
- 已有 Activity 源码/测试/设计改动属于前一计划，不撤销、不擅自混入本轮提交。
- 本轮测试由Luna/xhigh、实现由Terra/xhigh承担；调度、debug、设计文档和复审由用户指定的GPT-6 Sol/xhigh承担。
- 步骤1记录、请求、来源版本和SelectedSourceBasis已实现，两组32项直接测试通过，5项合同审查问题全部修正并复核；当时尚无可调用准备CLI，现由步骤6提供。
- 步骤2已关闭并允许Luna将步骤3的typed发布/重开RED草稿转入直接测试；步骤3实现合同已在`docs/modules/source-preparation/contracts-and-storage.md` §6.1–6.2冻结。

## Changed files

- 本进度文件；后续本轮增量以独立任务报告登记。

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short / rev-parse | 已核对 | 正式 checkout，存在既有未提交改动 |
| shasum -a 256 docs/supplements/more-findings.md | 已记录 | 59b8381e…0d1d7f8e |
| /usr/libexec/java_home -V | 已核对 | JDK17应用工具链、JDK26可作21+质量宿主 |
| 三类旧直接测试（未clean） | 测试编译失败，未执行测试 | javap显示旧RepositoryRunConfiguration.class直接抛Unresolved compilation problem且缺record访问器；源码record仍完整 |
| clean + LocalGitCommitCaptureAdapterTest,VerifiedSourceInventoryPublicationSpecifierTest,PersistedVerifiedSourceTextReaderTest | PASS，12 tests / 0 failures / 0 errors | canonical pom，40.807秒；日志在.workspace/source-preparation-implementation-20260925/baseline-direct.log |
| 固定Step05状态校验值 | 已记录 | 968fc339c5dbd876ce16e7ca9a26ce78e406ad37ae2c4135ca55a069c4a09bb5 |
| SourcePreparationContractsTest（新增，实施前） | RED，exit 1 | 新合同类型尚不存在，测试编译拒绝；task-1-red.log；未混入旧代码测试失败 |
| SourcePreparationContractsTest（首批实现） | 9 executed / 8 errors | SourceIssue构造期Set.copyOf后的contains(null)触发NPE，已定位并让实现方修复 |
| SourcePreparationContractsTest（边界扩展） | 18 executed / 4 failures / 1 error | 原13项通过；新增未知排除、未枚举范围、未处理条目、继承目录身份、.git普通文件计数暴露边界问题，task-1-boundary-red.log |
| SourcePreparationContractsTest（边界修复后） | PASS，18 / 0 failures / 0 errors | task-1-green-2.log；canonical Maven；34.396秒 |
| 请求/版本/来源绑定第二批（实施前） | RED，exit 1 | 生产编译成功；新SourcePreparationRequest、SelectedSourceBasis及身份计算类型尚缺，task-1-second-red.log；已交Terra实现 |
| 第二批实施后，两组合计 | PASS，27 / 0 failures / 0 errors | task-1-second-green-2.log；20.983秒。此前两处测试fixture误用非hex字符已修正，未放宽生产校验 |
| 首批新文件定向Spotless格式化 | PASS，14 files / 7 changed / 7 already clean | JDK26宿主，绝对路径正则限定新增合同和首批测试；未格式化旧Activity补丁 |
| DirectorySourcePreparationTest | PASS，6 / 0 failures / 0 errors | task-2-directory-green-2.log；20.953秒。首轮因macOS `/var`临时根别名被no-follow检查拒绝，fixture改用真实物理根；未放宽生产安全条件 |
| Git与目录资源边界直接测试（实施前） | RED，exit 1 | task-2-git-red.log；生产编译通过，testCompile缺少GitSourceOriginReader/FixedGitObjectAccess/ConstrainedGitObjectAccess；尚未执行新断言 |
| Git/目录/资源边界第一次合测 | FAIL，21项中3 failures/1 error | 暴露读取预算只算成功文件、C0控制字符误分类以及超时测试边界；均已定向修正 |
| Git/目录/资源边界修正后合测 | PASS，21/0/0 | task-2-git-and-budget-fix.log；包含旧Git捕获4项 |
| 旧Git捕获改用共享对象会话后 | PASS，11/0/0 | 当时仅运行旧Git捕获、固定Git准备及受约束Git对象访问的直接测试；后续定向格式化和25项直接测试另见下行 |
| 步骤2三项缺口修复后限定复审 | PASS | Git writer关闭失败、字节额度恰好耗尽时的零字节blob、未知子项属性失败的结果/动作均与合同一致 |
| 步骤2定向Spotless后六类直接测试 | PASS，25/0/0，BUILD SUCCESS | root执行；Git、目录、预算、暂存sink、旧Git适配等直接覆盖；无整仓测试 |
| `git diff --check` 与受保护hash复核 | PASS，exit 0；两个hash与基线一致 | `more-findings.md`=59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e；固定Step05状态=968fc339c5dbd876ce16e7ca9a26ce78e406ad37ae2c4135ca55a069c4a09bb5 |
| 步骤3新发布/重开与私有links定向测试 | PASS，11/0/0 | 两类PreparedSourcePublication测试；M1/M2回执丢失拒绝、同源跨run隔离及不可变links冲突均覆盖 |
| 步骤3与历史v2直接回归 | PASS，32/0/0 | 新发布10项＋旧库存发布6项＋canonical module store 13项＋step store 3项；后又单跑新增links测试，总计新发布11项通过 |
| 步骤3真实工具身份、Git版本探测及四文件发布 | PASS，22/0/0，BUILD SUCCESS | 2026-09-25 23:26本地；版本探测4项、工具身份7项、发布/重开11项。先前RED发现`Files.walk`遍历失败漏出`UncheckedIOException`，现转为可报告的`IOException`；测试脚本中shell自行设置PATH的过强断言已纠正，生产探测仍清空继承环境并直接调用受信绝对路径。 |
| 步骤4刷新/排除服务首次直接测试 | 预期RED，testCompile exit 1 | 2026-09-25 23:44本地；修正测试自身遗漏的两个已有类型import后，剩余9个编译错误只涉及尚未实现的`SourcePreparationService`、`SourcePreparationStagingFactory`、`SourcePreparationStaging`。五个测试覆盖基础版本预检、输出重叠、文件/目录刷新、离线排除与继承。 |
| 步骤4首次GREEN与步骤5最小guard | 8/9通过；1个已定位失败 | 2026-09-25 23:51本地；步骤4文件/目录刷新与前置检查4/5，步骤5 exact basis guard 4/4。唯一失败是保存清单排序后，派生请求把同一排除范围按另一顺序表达；validator误用有序List比较。Terra已改为精确target集合比较，待下一轮直接测试验证。 |
| 步骤4排除范围修正及类型未知刷新RED | 核心5/5通过、guard4/4通过；新增1个预期RED | 2026-09-25 23:56本地；原顺序错误已消除。新增测试把存储中的UNKNOWN文件具名刷新为实际普通文件，按设计只放行REFRESH，UNKNOWN直接排除仍待范围选择。 |
| 步骤4类型未知具名刷新修复后 | PASS，步骤4 6/6＋guard 4/4，BUILD SUCCESS | 2026-09-26 00:00本地；普通目录已保存UNKNOWN项可按具名FILE刷新为VERIFIED_TEXT，并消除对应未知范围；仍不擅定UNKNOWN直接排除。 |
| 步骤4第二批Git固定提交和旧blob损坏测试 | 2项中Git PASS、旧blob完整性预期RED | 2026-09-26 00:08本地；Git刷新只从原固定提交打开指定blob，混入另一提交在访问Git前拒绝。刷新时继承旧blob损坏仍在archive保存阶段抛IOException，未生成具名`SAVED_CONTENT_INTEGRITY`文件问题；已交实现方修复。 |
| 步骤4旧blob局部降级修复后 | PASS，步骤4 8/8＋guard 4/4，BUILD SUCCESS | 2026-09-26 00:12本地；固定Git提交和继承旧blob损坏两项新测试均通过。复审发现离线EXCLUDE也会继承范围外blob，已追加同类生产修复，待新增直接测试。 |
| 步骤0–4限定直接回归 | PASS，91/91，BUILD SUCCESS | 2026-09-26 00:16本地；仅本轮合同、普通目录/Git、私有blob、四文件发布、派生服务及guard相关测试；不是整仓套件。离线EXCLUDE新修复发生在本次编译后，将另跑相关测试。 |
| 步骤4离线排除与另一继承blob损坏 | PASS，步骤4 9/9，BUILD SUCCESS | 2026-09-26 00:27本地；测试用受控base-opener在严格重开后才破坏另一旧blob，生产仅把损坏文件降级，其余文件及用户排除保持原处置。 |
| 步骤5准备版只读源码视图首项 | 先RED（缺reader类），后PASS，1/1，BUILD SUCCESS | 2026-09-26 00:36本地；真实四文件准备发布并重开，`EXCLUDED_BY_USER`虽保留blobRef也不出现在可读documents；目录gitMode为null，通用UTF-8文本mediaType固定。来源请求v3、运行输出v7及真实执行入口尚未接通。 |
| 步骤5非READY准备结果公共读取门禁 | PASS，1/1，BUILD SUCCESS | 2026-09-26 00:41本地；真实四文件NEEDS_DECISION报告中即使存在已核验文本，prepared reader也拒绝打开typed view。先误用不存在的测试方法selector导致0 tests，已纠正并实际执行1项。 |
| 步骤5来源范围投影TDD | PASS，3/3 | 固定排除集合次序、范围差异、非READY拒绝以及legacy BOUNDED/COMPLETE区分；包含于下方9项合测。 |
| 步骤5公共请求v3真实store测试 | 预期RED，testCompile仅缺两个factory和basis accessor | 2026-09-26 00:49本地；Luna已修复测试自身错误import。断言SOURCE_PREPARATION精确8字段、ANALYSIS精确持久basis；Terra据此实现。 |
| 步骤5请求v3完成、输出v7待实现的联合构建 | 预期RED，生产457源文件编译通过；testCompile仅缺v7/PREPARE_SOURCE API | 2026-09-26 00:58本地；Luna三项真实store/Agent输出测试已冻结，缺失14处均为预期output接口。Terra获准补output/Agent/registry后再运行三类直接测试；不能把请求仅编译通过称为已验收GREEN。 |
| 步骤5请求v3/输出v7/来源范围投影合测 | 首轮8项中5项通过、3项错误；修正后PASS，9/9，BUILD SUCCESS | `requestJson`首轮错误调用analysis-only accessor；修为SOURCE_PREPARATION专属6个引用序列化。补充v7 analysis请求basis A/输出basis B拒绝测试后，三类9项全绿。 |
| 步骤6正式CLI直接测试 | 预期RED，3项中2 failures | 轻量准备配置仍进入旧config解析，返回2而非保存问题报告/具名离线EXCLUDE；非法组合返回2的断言已通过。还未声称命令可用。 |
| 步骤6首次真实CLI贯通 | 5项中4项通过、1项待修正测试断言 | macOS临时目录`/var`链接祖先导致的fixture误判已用物理路径修正，未放宽NOFOLLOW。普通目录、固定Git、具名刷新、离线排除及正式查询实际执行；最后一项测试错误地在汇总result而非inventory寻找文件路径和处置，已交测试方按四文件合同改正。artifact查询此前拒绝合法`--key/--max-bytes`，生产入口已改为操作专属解析；inspect已返回有效排除。 |
| 步骤6扩展后真实CLI定向回归 | 7项中5 PASS、2预期RED | 修正结果/清单的测试分工后旧5项全绿。新RED证明两处生产缺口：`runStore`在源码根内时未在写入前拒绝；局部问题报告虽SAVED且退出3，但JSON `issues`只给ID，缺code/relativePath/resolution/allowedActions。测试先前`String.formatted`参数错位曾使7项在fixture构造时异常，已修并重跑，不计为生产失败。 |
| 步骤6两处缺口修复后 | PASS，7/7，BUILD SUCCESS | 2026-09-26定向`SourcePreparationCliTest`。嵌套`runStore`在建运行前拒绝；局部文件问题退出3但SAVED、保留runId/receipt、返回结构化问题摘要，inspect/artifact可读完整记录。测试夹具的Files.walk根自身断言已修正并重跑；无客户JDT/模型调用。 |
| 步骤6合同静态复审 | 主路径通过，边界待RED | 指出>20问题的总数/完整定位、默认text与inspect范围汇总、artifact超限安全定位、排队/发布工具身份一致性、源与输出物理路径别名重叠五处还需直接测试及必要修复；未把7/7误报为整个步骤闭合。 |
| 步骤5模型批次来源字段保留 | PASS，旧v2和新v3定向2项 | 实际`SourceAnalysisExecution.modelBatchRequest`原先丢失v3 `selectedSourceBasis`，已修正；旧v2仍按原合同。`SourceBasisGuard`尚无实际下游调用者，不能据此宣称版本门禁完成。 |
| 步骤7模块内Skill与薄脚本草稿 | 已创建，未联验正式命令 | `skills/source-analysis/SKILL.md`严格限于源码准备；`bin/source-analysis`仅读显式Java/classpath，不自动构建。`bash -n`通过、缺启动配置返回具名错误码2，Ruby内置YAML解析确认Skill frontmatter。官方`quick_validate.py`在两套可用Python中均因缺PyYAML退出；本交付记录保留此限制。 |
| 步骤7薄脚本真实Java启动 | PASS，预期配置错误码2 | 离线生成现有构建的runtime classpath至忽略的`target/`，使用Java17经`bin/source-analysis`进入正式`prepare-source`；占位配置因`/absolute/...`不存在返回`SOURCE_PREPARATION_FAILED:CONFIGURATION`，证明脚本抵达应用且未自动构建/扫描。`bash -n`及frontmatter Ruby YAML检查另已通过；Skill行为验收仍待最终闭环。 |
| 步骤6新增三项边界RED | 10项中7 PASS、3预期FAIL，BUILD FAILURE | 真实CLI测试确认符号链接别名可绕过源码/输出重叠、21条问题汇总缺`issueCount`和安全定位、artifact大小超限缺已保存产物定位；原7项保持通过。Terra修复生产，Luna另写工具身份排队/发布一致性测试；未宣称步骤6完成。 |
| 排队/发布工具身份漂移及步骤8局部验收RED | testCompile预期失败，缺三参服务API | `SourcePreparationRevisionTest`新增真实持久队列六引用、受控Git版本探针变化、发布前拒绝及NEW局部失败→离线排除→只读有效文件→旧基础不变。2026-09-26定向构建仅在`SourcePreparationService.prepare(runId, request, expectedRefs)`缺失处失败，未执行该类其余断言；Terra据此实现后必须重跑。 |
| 步骤4/6新增边界修复合测 | PASS，22/22，BUILD SUCCESS | 2026-09-26 02:35本地；`SourcePreparationRevisionTest` 12项覆盖排队/发布输入漂移、离线排除闭环及UNKNOWN子树仅允许目录排除；`SourcePreparationCliTest` 10项覆盖物理别名重叠、21条问题完整计数/安全定位和artifact大小超限定位。首次运行仅UNKNOWN目录排除被旧 blanket rejection拒绝；最小修正后重跑全绿。 |
| 步骤5 v4配置与零初始化准入接缝 | PASS，8/8，BUILD SUCCESS | `RepositoryRunConfigurationSourceBasisTest` 6项及 `SourceAnalysisExecutionSourceBasisAdmissionTest` 2项；prepared/legacy互斥解析、旧字段拒绝、basis不匹配时Provider/Activity/JDT均为0次初始化。完整配置fixture最初缺真实JDT目录及Java21探针，修正fixture后通过；未放宽生产校验。 |
| 步骤5具名prepared运行与fresh reopen绑定 | PASS，新增2项；三类合测10/10，BUILD SUCCESS | 真实canonical四文件经`SourcePreparationReader`重新打开；v4选择、准备运行owner、output checkpoint/basis与fresh投影必须一致，`NEEDS_DECISION`拒绝。首次RED先修正测试自身缺失的fresh-reopen helper，再实际观察生产seam缺失导致2/2失败；最小实现后合测通过。 |
| 步骤5历史Step01实际来源与材料门禁 | 先前定向25/25通过（root报告） | `PersistedVerifiedSourceTextReader.reopenIdentity`仅重开Step01 publication/注册/capture/snapshot/scope元数据；历史Step05/M10从其实际inventory引用求LEGACY basis。保存的配置/request/output、实际材料不符即拒绝；旧Step05/M10在`PREPARED_SOURCE`下因缺材料级准备来源及有效排除证明而fail closed。该25项不是步骤8最终全量复跑。 |
| 本轮已覆盖源码准备定向集合 | 早前152/152通过（root报告） | 该轮发生在最后一批历史来源合同加入之前；不能与最新25项相加或作为最终状态的完整回归结果。 |
| 步骤5复审新增M10保存引用一致性 | PASS，最新定向31/31（含新增2项，root报告） | 每次重开M10时核对receipt `upstreamArtifacts`与state `businessFlows` publication的实际payload refs；篡改后即使材料本身可重开，也拒绝错链。该定向结果不是步骤8的最终164项复跑。 |
| 新增消费者fixture前的直接相关套件 | PASS，164/164，BUILD SUCCESS | 2026-09-26 05:26:31 -02:30；后续新增消费者fixture，最终同版165项结果见下。 |
| 步骤5准备版范围直达Java/Persistence消费者 | PASS，单项1/1，BUILD SUCCESS（root报告） | 新`SourceExclusionConsumerContractTest`：真实READY_WITH_EXCLUSIONS发布/重开；纳入/排除Java和XML；prepared reader、VerifiedJavaProject、PersistenceAnalysisRequest及MapperXmlResourceView仅见纳入文件。无JDT或SQL解析。 |
| 资源上限审阅前直接相关套件 | PASS，165/165，BUILD SUCCESS（root报告） | 2026-09-26 05:34:43 -02:30；随后发现资源上限未知尾部恢复缺口，不能以本轮为最终验收。 |
| 步骤8最终直接相关套件 | PASS，168/168，0 failure/error/skipped，BUILD SUCCESS（root报告） | 2026-09-26 05:52:13 -02:30，52.568s；Java17工具链，准确测试命令见下；含资源上限3项新增测试、消费者fixture、Step05/M10来源门禁及M10 receipt/state错链测试。未运行real-jdt-it、客户JDT或产品模型。 |
| 步骤8最终同版静态质量 | PASS，BUILD SUCCESS（root报告） | 2026-09-26 05:51:09 -02:30；`mvn -o -t .mvn/toolchains.local.xml -Pquality -DskipUTs -DskipITs spotless:check verify`；Spotless 630 files clean、SpotBugs 0、PMD 0；跳过UT/IT，不与测试并行。 |

最终168项测试的准确命令（本机Java17路径仅作为执行记录，不是共享配置；3项新测试加入既有测试类，`-Dtest`选择器不变）：

```sh
JAVA_HOME=/usr/local/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home mvn -o -t .mvn/toolchains.local.xml '-Dtest=SourcePreparationContractsTest,SourcePreparationRequestVersionBasisTest,DirectorySourcePreparationTest,DirectorySourcePreparationBudgetTest,GitSourcePreparationTest,SourcePreparationRevisionTest,SourcePreparationToolIdentityFactoryTest,StagedSourcePreparationBlobSinkTest,ConstrainedGitObjectAccessTest,PreparedSourcePublicationTest,PreparedSourcePublicationBoundaryTest,SourcePreparationCliTest,RepositoryRunConfigurationSourceBasisTest,SourceAnalysisExecutionSourceBasisAdmissionTest,SourceAnalysisExecutionAnalysisSourceBasisGateTest,SourceAnalysisExecutionPreparedSourceSelectionTest,ConfiguredSourceAnalysisRuntimeTest,SelectedSourceBasisProjectorTest,SourceBasisGuardTest,SourcePreparationRunOutputTest,SourcePreparationRunRequestTest,LocalGitCommitCaptureAdapterTest,VerifiedSourceInventoryPublicationSpecifierTest,PersistedVerifiedSourceTextReaderTest,MaterialCheckpointStateV3Test,SourceExclusionConsumerContractTest' test
```

## Decisions

- 遵循用户固定正式目录的要求，在该 checkout 建独立分支，不创建另一编辑目录。
- 测试仅本轮新增/直接覆盖范围；静态质量阶段跳过UT/IT；一个重型构建。
- 提前实现 SelectedSourceBasis 合同和真实准备 controls；CLI最后接线，不留反向依赖。
- 产品内容生成 none；JDT、Activity、Process真实执行均为0。
- 历史Step01实际来源身份只从严格核对的publication/注册/capture元数据投影，不为门禁读取源码blob。旧Step05/M10缺准备版材料级provenance/有效排除，选择`PREPARED_SOURCE`即拒绝，不推断跨版本仍可复用。
- 步骤4边界裁决：与已保存 `unknownSubtrees` 同路径的 `UNKNOWN`，只用用户显式 `EXCLUDE DIRECTORY` 覆盖未知子树；`EXCLUDE FILE` 不得把未知后代误判为已排除。没有同路径未知子树的UNKNOWN继续先具名REFRESH。本裁决来自已批准的具名未知子目录排除能力和不得静默缩小范围原则，已由步骤4/6合测直接验证。
- 内部检查记录与readiness评估分开，正式wire只写生产者计算的一份结果；资源中止、已排除未知子目录、已刷新历史问题分别测试。
- 审查修复第1轮：补目录/链接/submodule计数与raw/summary未命中排除列表；修正.git未知政策范围、ABORTED、括号glob和排除条目编码。根节点首批签名遗漏的汇总维度按正式合同补齐，不转嫁为未来CLI临时计算。

## Blockers

- 本轮范围无阻断。资源上限仅允许NEW全范围恢复，派生排除不消除未知尾部，已直接复验。未来若要从准备版直接生产新Step05材料或跨版本增量复用，仍需另行设计。

## Exact next action

- 保留本轮交付记录；如需Git提交/推送，先核对提交清单并获授权，排除受保护旧产物、无关Activity改动及本机输出。模块内Skill的官方quick_validate因本机Python缺PyYAML无法执行；其frontmatter及资源上限处理另以本机YAML解析和前后具名行为场景核对。

## Resume checks

- 先读本文件、任务进度和git状态，不重复派发已完成任务。
- 核对受保护文件校验值和既有Activity差异，不reset/clean工作区。

## Plan closeout destinations

- Durable decisions: docs/modules/source-preparation/ 和主设计。
- Remaining issues: docs/supplements/implementation-lessons-and-followups.md。
- Verification and output references: 本轮源码准备交付记录。
