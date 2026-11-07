# 技术发现可移植性：薄整改实施与验证计划

## 状态与目标

本计划待审阅，尚未执行生产修改、测试或模型。依据[详细设计](../modules/technical-analysis/portability-remediation.md)，只修固定HTTP封装名、已解析传递依赖的框架能力识别，以及静默漏采。作为现有技术采集设计的有限子计划，不替代或自动启动[四操作目标计划](technical-analysis-cli-and-vue-cleanup-design.md)。

不改生产代码是本轮文档工作的边界。将来实施仍须用户批准。实施也保持零新增模型、零395任务重跑、零客户构建；只运行直接相关的小夹具和有限正式保存/重开验证。既有四修复、三对采用、七事实、原答、来源及历史额度不改。

## 五步执行清单

每个代码单元按直接反例失败→最小修改→定向通过→同步设计推进，重型命令串行。

| 步骤 | 输入、修改接点与输出 | 继续条件 | 预计有效工时 |
|---|---|---|---:|
| P0 核冻结与小夹具接点 | 当前helper、编译环境、profile读写、来源和既有测试；固定来源摘要及支持表 | parser作用域确有可复用入口；正式READY环境能按模块交给发现器；新旧身份有准确分派 | 0.5—1小时 |
| P1 去固定封装名 | 改helper有限静态绑定；按必要程度接Node对端 | 同结构改函数、变量和导出名仍找到同一角色链；假客户端、遮蔽、重赋值不误连 | 3—5小时 |
| P2 从已核classpath识别能力 | 薄改Detector/Executor、MVC前置、能力报告发布/Reader及CLI环境传递 | 间接starter的合法正例进入真实入口发现；错模块/漂移拒绝；证据正式保存并新进程恢复 | 5—8小时 |
| P3 消除静默漏采并传到范围解释 | 在helper断点输出诊断，验证技术保存和入口header；仅补程序侧范围缺口窄链 | 未识别范围可查；零发现不被说成无业务；已知独立请求、任务继续；不补造任务 | 3—5小时 |
| P4 有限贯通、兼容与交付 | 小型真实Node/正式Java发布链，已保存真实结果只读比较 | 实际请求链、证据及缺口跨进程保持；旧业务产物、来源和账本不变；模型0 | 2—4小时 |

合计约14—23有效小时，不包括另一个客户系统完整接入。P1与P2可独立开发，P3复用P1的断点返回，P4验证累计结果，不能反复为每条记录开大JVM。P0后按实际规则/格式接点更新估计，不能以“薄”为由省略保存和重开。

### P0：先证明方案能薄接

- [ ] 保存本次非文档基线、历史关键引用与已保护业务产物摘要，保留全部既有工作树改动。
- [ ] 核锁定parser在现有工具安装下的AST/scopeManager接口；用最小纯JS函数遮蔽夹具确认，不运行客户JS。若接口不能直接使用，先报告，不安装新分析器或自建作用域系统。
- [ ] 核`readyCollectCodeOutput`已有readiness.environment、正式readiness引用、模块来源分区及有序JAR身份；同源/错源各一个例子。
- [ ] 核profile身份、capability report、下游Reader与policy的实际分派。新字段仅放能力报告，不扩profile公开形状；列清新增格式所在拥有者，旧资源字节保持。
- [ ] 四操作拆分、额外SQL/JDT修正和四类延期任务继续排除。

退出条件为可执行的最小接点表，不能在缺出处时继续堆实现。这里不要求重新导航客户源码或读取全部历史任务图。

### P1：固定封装名

**主要文件**：`tools/frontend-syntax-helper/main.cjs`。必要的对端规则分派位于`analysis/discovery/frontend/NodeFrontendSyntaxTool.java`。不先修改HTTP_REQUEST数据形状。

- [ ] 在现有`frontend-http-helper-contract.test.cjs`扩展纯合成夹具，复用可用的parser/helper测试设施。旧两页缺夹具的用例保持单独边界，不把本计划建立在恢复那两页上。
- [ ] 新反例先证明改客户封装名会使当前请求丢失。
- [ ] 以`resolveStaticRequestPipeline`替代内部固定名称判断，复用导入/导出/声明索引和成熟作用域接口。结果仅含原有请求观察及真实失败原因，不新增业务判断。
- [ ] 验证参数顺序、源单元范围、页面/组件身份与baseURL表达式保持。所有已识别旧请求列出允许差异，新增发现单列。

必须覆盖的断言：

| 反例/正例 | 应有结果 |
|---|---|
| 请求函数、客户端变量、named export与import别名同时改名 | 实际路径和参数映射等价，来源指向改名后的真实位置 |
| 客户普通函数恰好叫getAction或axios，但不来自HTTP库 | 不生成确定HTTP_REQUEST |
| 局部参数覆盖导入、客户端重赋值、配置不可解析覆盖 | 未证原因可查，不沿用旧绑定 |
| 同页两个独立请求，一个不支持 | 正确请求保留，另一分项有说明 |
| 同客户端两页、同页不同分支参数 | 页面用途与条件/参数分别保留，不按正文相同合并 |
| 循环导入、动态导入或多候选 | 有界结束并留未证，不任取一个，不解释任意JS |

变量置换测试比较映射后的角色和技术事实，不比较改名导致变化的源码摘要、请求ID或指纹。

### P2：传递依赖与正式证据

**必要生产接点**：`analysis/discovery/ApplicationProfileDetector.java`、`ApplicationDiscoveryExecutor.java`、`SpringHttpEntryDiscoverer.java`、`ApplicationDiscoveryPublicationSpecifier.java`，`analysis/graph/PersistedProgramGraphInputReader.java`、`artifact/AtomicCanonicalPublicationEngine.java`、`runtime/TechnicalArtifactQueryKey.java`及`adapter/cli/TechnicalAnalysisConfiguredRuntime.java`。仅在无法复用已有身份视图时修改`analysis/code/VerifiedJavaProject.java`。新增一个有限的`FrameworkCapabilityEvidence`类型，旧ApplicationProfile/FrameworkSignal不塞入JAR伪引文，profile原格式不扩字段。

建议内部处理入口为`detectCapabilities(environment, readinessReference)`。它只消费已核同源环境，返回按模块分组的能力证据。新规则profile身份纳入该摘要，能力报告绑定它和准确入口草稿/readiness。下游Reader按新能力报告格式恢复受控伴随值，不接受外部布尔标记。旧profile的公开构造、格式和原草稿Reader保持。

- [ ] 在现有`ApplicationProfileDetectorTest`和`ApplicationDiscoveryExecutionTest`先加直接/间接引入对照，不运行Maven去现算依赖。
- [ ] 按详细设计检查少量标准API锚。保留有序classpath和JAR摘要，按单次执行内准确内容身份复用检查，不读取全部JAR正文入树。
- [ ] 新能力证据进入`capability-report.json`的新具名格式；新profile身份和上下游引用涵盖实际证据。不能仅保存一个AVAILABLE标签，也不把新证据字段塞进旧格式。
- [ ] MVC发现器按来源所属模块消费新能力，旧规则分支保持。Mapper/XML算法不顺带改造。
- [ ] 扩现有发现发布和新JVM重开测试，真实ProgramGraph输入Reader消费新能力报告；新执行核实际JAR漂移，历史读取保留当时证据的含义。

必须覆盖：

| 输入 | 应有结果 |
|---|---|
| POM只有任意名称的内部starter，已核classpath有标准API，源中有合法MVC入口 | 新能力可用，真实入口被发现；POM不补造直接依赖 |
| starter或JAR文件改名，实际准入字节/模块关系按新输入认证 | 识别不依客户名称；新身份仍按真实内容产生 |
| 同artifactId但错误group、只有dependencyManagement声明、只有普通同名类 | 名字不能单独授权框架能力 |
| API只存在另一个模块classpath | 不能授权当前模块 |
| JAR更换、损坏、不可读、锚存在冲突 | 准确失败/未证；不补下载、不取第一个候选伪装成功 |
| 只有框架JAR而没有标准业务入口 | 不制造Controller或业务任务 |
| 新能力报告换掉profile、readiness、source basis或模块证据 | Reader拒绝 |

用小型JAR或既有测试依赖验证机械接线，不能把测试API锚当成真实第三方库业务行为验证。新跨系统语义能力仍需后续真实项目验收。

### P3：静默漏采和范围交接

**主修改**仍在helper；Node对端、FrontendHttpDiscoverer、FrontendHttpIndexModulePublisher先以原DIAGNOSTIC合同验证透传，只有真实丢失点才修改。

**程序侧精确交接**拟为：

- 从入口目录header已认证的frontendDiagnostics及上游引用，得到有限`discoveryNotices`，每项保留`code/sourcePath/sourceSha256/可用requestId/准确上游引用`。
- 在`OntologyReadingProjector`既有organizationReceipt写入`technicalDiscoveryNotices`，纳入该回执摘要；不新增模型input字段。
- `OntologyUseMaterials`增加包内只读`discoveryNotices()`视图，返回不可变值或副本；旧材料缺该字段表示历史未记录，不能解释成已证完整。
- `OntologyTaskPlanner.selectFrontendUses`把准确未证项写入已有selection.gaps，保留已知成员和真实依赖，不制造未知entryId/taskId。

若已有组织回执可以直接完成上述交接，复用它而不重复造字段。目标和验收不可省略，实际改动文件按此删减。

- [ ] 在`FrontendHttpDiscovererTest`/`NodeFrontendSyntaxToolTest`补“文件PARSED、请求未发现但范围未证”的反例。
- [ ] 在现有前端发布/重开测试核诊断不丢；按同一输入读取，code/path/SHA保持，错源拒绝。
- [ ] 在`OntologyLogicalScopeSelectionTest`补从真实入口header到selection.gaps的贯通，不只直接手填最终gap。
- [ ] 正常UI工具函数不能被一律列HTTP；不支持脚本或动态调用也不能被报成确定“无业务”。
- [ ] 核CLI/Skill解释实际范围，禁止将PARSED计数冒充请求覆盖率。已有`skills/source-analysis/references/technical-analysis.md`按真实结果更新，不产生额外模型调用或来源证明。
- [ ] 使用已有R0清单区分选择根内已知不支持的前端文件种类与范围外文件；前者记录限制，不混入helper已处理分母，不升级成新语言支持。

验收至少包含：零请求但模式未证；一个正确请求加一个断点；语法失败；显式DISABLED；选中范围外文件；有网络用法但页面归属未知；合法原请求仍完整；独立任务不被整批阻断。

### P4：正式有限贯通

- [ ] 用两个业务中立的小型合成工程，分别采用不同的函数名、目录和直接/间接依赖声明。验证机制，业务语义不靠开发者预写。
- [ ] 实际Node helper→Java对端→前端发布→入口材料→范围报告贯通；依赖一侧实际使用新能力证据与正式发现器。需要JDT时只用已有小型测试工程；不得改为客户全仓扫描。
- [ ] 复用`ApplicationDiscoveryPublicationSpecifierTest`、图输入Reader的直接测试、`TechnicalAnalysisConfiguredEntryPointTest`及入口证据的直接存储测试。Provider在任何意外派发时立即失败。
- [ ] 用正式Java17产物和隔离store发布新技术夹具，写进程结束后由独立JVM读取。正常集成安排一次执行发布、一次独立读取，纯小测试不算大型数据恢复。不得为每一请求重开整库。
- [ ] 从已有真实材料/结果中选少量准确引用作只读守恒对照，不重建其技术上游。四修复、三采用、七事实及账本只读；正式新业务发布不是本计划门槛。
- [ ] 记录helper处理时间、额外JAR检查次数、读取字节、峰值RSS和正式重开耗时。没有实测前不承诺下降GB或运行时间。

新增能力识别的目标成本是每次执行对每个不同准入JAR检查一次有限API条目，模块结果复用相同内容身份；正常内存只保留证据摘要，不驻留第二份JAR。前端复用一次parser结果和索引，不按请求重新解析文件。实际收益是减少错误阻断和补救性工作，并不预先承诺扫描整体提速比例。

## 测试范围和兼容门

Node只运行本次修改直接覆盖的测试文件/用例，例如扩展后的`frontend-http-helper-contract.test.cjs`。Java使用明确Java17定向编译和指定JUnit/Surefire selectors。不得用无选择器的整仓test替代。具体命令在P0根据现有工具安装确认并写入回执；已有全testCompile错误单列，不扩大修复。

旧profile、前端索引、入口材料、保存原答和来源依原格式读取。新证据字段只由`application-capabilities-from-admitted-classpath`拥有者写入；若现有技术policy不能容纳，新注册具名能力策略，不改旧资源字节。需在P0登记的策略接点为当前技术canonical registry及对应唯一加载处，之后只新增实际消费的格式声明。ProgramGraph实际Reader及artifact查询均按新旧组合准确分派，不接受通配未知格式。

反例包括错格式/owner/readiness、跨模块、源码漂移、未知diagnostic来源、误命名普通函数、遮蔽及不同角色被合并。合法传递引入和改名正例必须通过，不能只证明“错误都被拒绝”。

历史前端索引没有discoveryNotices，准确状态为当时未记录发现范围，不能回填当前规则的结论。新规则增加请求或任务时，单列实际来源差异，不改历史395、不截取前395、不自动派发更多阅读。

## 交付与完成判断

交付新旧支持表、实际Java/helper修改位置、定向反例结果、正式发布/独立重开、来源与范围对照、实际资源计量及剩余边界。

必须证明：同结构改客户命名仍可识别；实际传递引入能正确准入；未识别范围不再静默；正确兄弟与既有来源保持；新增模型和预算增量均0。没有第二个真实客户系统结果时，不宣称全栈通用性已经完整验收。

本轮仅完成设计交付。1328份既有非文档输入摘要比对为变化0、缺失0；7份相关文档的212个本地文件链接均可达，`git diff --check`通过。核查回执在本地`.workspace/technical-portability-remediation-design/verification.json`。未运行测试、客户构建、Java业务进程或模型，实施五步均保持未开始。该检查不冒充重新认证全部业务结果。
