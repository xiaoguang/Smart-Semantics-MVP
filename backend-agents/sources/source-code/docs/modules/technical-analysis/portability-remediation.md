# 同技术栈可移植性：有限静态发现与显式缺口

## 1. 目标、状态和范围

状态为待实施设计。本轮只写设计和验证计划，没有修改生产代码或发起模型、客户构建及395项阅读。事实依据见[适用性审查](../../reviews/framework-applicability-and-failure-boundaries.md)，实施与直接反例见[薄整改计划](../../plans/technical-analysis-portability-thin-remediation.md)。

本设计修正三类程序问题：HTTP封装依赖固定名称；只看原POM直接依赖而忽略实际已解析的框架能力；语法成功下的未识别范围没有被准确报告。目标是让受支持的相同代码结构不因业务命名或依赖引入层级而失效，并让不支持的写法可见。

继续复用vue-eslint-parser、JDT、Maven已导出的classpath、源码Reader、技术Publisher和Store。不引入通用JS解释器、Maven求解器、网络客户端、自动导航或新的运行框架。不扩大到Vue3/TypeScript、任意动态调用、路由继承全面展开或动态SQL执行。

新发现只用于新的技术运行。历史材料、原答、四条修复、三对采用、七条事实和原395清单保持；不把新发现追加进旧运行，也不自动生成新业务答案。

## 2. 哪些是合理边界，哪些必须修

判断标准是能力范围能否明确、受支持的等价输入能否正常工作，以及失败是否准确暴露。不能用“有限支持”解释已有错误边、固定客户命名要求或静默遗漏。

| 限制 | 分类与理由 | 本轮处置 |
|---|---|---|
| 同源冻结、UTF-8准入、明确排除；不跟随链接/自动拉子模块 | 合理的来源与安全边界 | 保留；未进入范围的文件必须有处置 |
| 明确JDK/JAR、Maven官方输出；Java不下载、不求值构建 | 合理的环境交接边界 | 保留，不能用修传递依赖恢复内嵌Maven |
| 单生产源码根、受支持的直接源码模块边 | 当前有限交接能力，属于可选扩展 | 明确不支持；不能声称客户项目有问题或静默漏根 |
| 支持有限Java/Spring MVC/MyBatis及Vue/JS形状 | 合理的适配范围 | 范围外要显式说明，不自动承诺全部同栈写法 |
| 反射、AOP、动态工作流、远端实现和运行时SQL效果未证 | 合理的静态证据边界 | 保留缺证，不推断“无关系”或完整业务效果 |
| 容量、深度、耗时、预算门 | 合理的资源边界 | 失败与未处理范围必须可查，不截断后称完整 |
| 必须叫getAction，私有客户端导出必须叫axios | **确认的程序问题**，业务符号不该决定等价结构能否被识别 | 本轮修复 |
| classpath已有框架API，但内部starter间接引入导致前置不满足 | **确认的程序问题**，依赖声明层级被误用为能力唯一判据 | 本轮修复 |
| PARSED与零请求被用来暗示没有业务调用，模式失败没有相应说明 | **确认的程序问题**，缺少发现范围与失败处置 | 本轮修复并贯通保存和范围报告 |
| 已确认的JDT嵌套错边、旧路由匹配的弱身份说明 | 程序准确性问题，已有独立设计 | 保留原Backlog，不夹带进本轮实施 |
| 映射尚不能认证后端应用、XML以外SQL、全局判同等 | 能力尚未完整接通或证据不足 | 不仅改状态放行；本轮不扩展 |
| 图方向、五项旧夹具、两项缺夹具及外部兼容 | 已登记的四类延期项 | 保持延期，不在本轮重新开展 |

标准框架包名、Axios官方包及API是技术语义锚。客户函数名、目录名、业务对象名、starter名称和业务ID不是锚。两者不能混为“所有字符串都禁止”。

## 3. 工具选择与取舍

采用现有成熟工具的有限适配：

- `vue-eslint-parser`提供AST，ESLint作用域接口提供变量/引用绑定。优先使用锁定parser已提供的scopeManager，避免自行判断所有遮蔽和赋值。[parser官方说明](https://github.com/vuejs/vue-eslint-parser) · [锁定版本源码](https://github.com/vuejs/vue-eslint-parser/blob/v10.4.1/src/index.ts) · [作用域接口](https://eslint.org/docs/latest/extend/scope-manager-interface) · [parseForESLint合同](https://eslint.org/docs/latest/extend/custom-parsers)。已核该版本源码的相关接口，尚未运行本地小夹具，不以官方源码替代集成验证。
- Maven已解析classpath默认可包含传递依赖。消费同一模块已有输出，框架不再计算谁依赖谁。[官方build-classpath](https://maven.apache.org/plugins/maven-dependency-plugin/build-classpath-mojo.html)
- 用JDK17 `JarFile`检查已准入JAR的少量标准API条目，不加载类，不解压全库，不执行客户静态初始化。[官方JarFile](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/jar/JarFile.html)

未选择客户函数名白名单，因为仍然依赖项目写法；未选择通用程序分析器、依赖求解器或新代理，因为本轮只需绑定受支持静态路径和已存在的依赖。没有锁定parser作用域能力的实际小夹具时，不假称接口已经可用，也不临时自造词法分析器。

## 4. 固定封装名的最小修正

### 输入与程序处理

输入仍是同源文件、静态别名、完整源码和受支持的Vue options/mixin/ref路径。`getActionPipeline`内部改为按**当前调用实际绑定的导入和导出声明**寻找函数，不再比较客户函数名。复用已有`importsFor/declaredExport/localDeclaration`，补必要的作用域核验。

以下是通用合成例子，说明支持的结构，不是预写业务答案：

```javascript
// api.js
import { channel as transport } from './client.js'
export function readRows(endpoint, values) {
  return transport({ url: endpoint, method: 'get', params: values })
}
// mixin.js中的已支持局部方法
import { readRows as request } from './api.js'
// request(this.url.list, query)
```

客户端本身必须可沿静态import/export唯一定位到`axios`包的`create`结果。`axios`包的局部导入名、客户端变量名及具名导出别名均可变化。客户恰好把一个普通函数取名axios，不足以成为HTTP客户端。

首批只覆盖现有页面→mixin→一个请求函数→客户端工厂结构。支持已有形式的函数声明、静态函数变量和导入/导出别名，不增加跨任意函数的递归数据流求值。重导出深链、动态属性、运行时赋值、多个客户端或多个调用候选无法唯一对应时保留未证。

每次调用核对词法绑定、写入与遮蔽。同名局部参数覆盖导入、客户端创建后被重赋值、配置通过不可解析spread覆盖时，不能继续使用旧绑定。URL仍只取原有支持的静态值或直接形参；不把表达式猜成实际运行值。

### 输出与消费者

继续输出原HTTP_REQUEST、wrapperPath、参数、原表达式、源码单元及范围。稳定请求地址仍由实际来源/位置生成。已识别请求的参数顺序、NOT_PASSED和动态baseURL/fallback含义保持。解析出的技术联系进入现有前端索引和入口材料，不生成业务关系或组成结论。

同一旧源码在新规则下已有正确请求的载荷应保持；新发现单列新增。变量改名实验按角色、路径拓扑、参数及对应源位置作映射比较，源码摘要与指纹自然变化，不要求改名前后身份相同。

## 5. 传递依赖能力识别

### 5.1 实际可接入的位置

当前`TechnicalAnalysisConfiguredRuntime.readyCollectCodeOutput`已获得READY的`JavaCompilationEnvironment`和正式readiness引用，再创建`ApplicationDiscoveryExecutor`。因此可以复用这份准确环境，不需要新运行Maven或重新打开一个JDT会话。

目前`FrameworkSignal`必须带源码引文。JAR来源不能塞进这个字段，不能在POM里伪造一行“直接依赖”。保留旧ApplicationProfile/FrameworkSignal公开形状、草稿与正式profile格式，新增一个有限的**框架能力证据**伴随值，只通过现有`capability-report.json`的新具名格式保存，不增加文件。

### 5.2 有限的能力证据

按模块读取已经准入的有序classpath及其内容身份，仅检查预先声明的标准技术API锚，例如Spring MVC的DispatcherServlet和RequestMapping、MyBatis的SqlSession及Mapper API。锚指标准API条目，不指某客户的类或starter。

每条证据保存：`modulePath`、`frameworkKind`、`classpathFingerprint`、`jarSha256`、`apiEntry`、`status/reason`及readiness准确引用。JAR本机路径只留既有私有配置，公共输出不暴露。API条目只能说明选定环境中存在这项技术能力，不能证明应用已部署、存在业务入口或其运行行为正确。

能力判定：

- 所需标准API在该模块的已核classpath唯一可用，记`AVAILABLE`。
- 已完整检查该选定classpath但未发现，记`NOT_DETECTED_IN_SELECTED_CLASSPATH`，不泛化为客户系统没用该框架。
- JAR不可读、身份变化、无法解释的重复/遮蔽、仅版本化条目而当前规则不能认证，记准确失败或`UNCONFIRMED`，不任取一个候选。
- 父模块有某依赖，不代表所有子模块都有；一个模块的证据不得授权另一个模块。

JAR元数据的G:A:V可作佐证，不强制每个标准JAR都有pom.properties，也不依JAR文件名、缓存目录或源码字符串猜身份。不在本轮证明完整依赖引入路径。需要解释“哪个starter引入了它”时，可另取Maven官方依赖树；这不是本轮分析前置。

### 5.3 采用能力而不是放宽旧校验

新技术分支让发现器按类型所属模块及已认证能力继续检查标准MVC注解。旧原POM信号继续保存为历史或佐证；新规则读取源码信号时按完整的标准group/artifact核对，属性未求值保持候选，不能再仅凭artifactId写成已支持。同名artifactId、其他group或dependencyManagement里出现名字都不能单独授权。实际源码中没有标准入口时，保留零入口/未支持形状的准确含义，不凭有JAR制造入口。

新分支的能力伴随值由现有核验路径构造，调用方不能提交一个`verified=true`放行。新规则的profile身份计算纳入实际能力摘要，原profile载荷形状保持；能力报告绑定该profile、入口草稿、readiness及模块证据。新进程读取要核它们的来源与classpath身份闭合；新执行还按既有规则核实际JAR漂移。历史查询读取当时保存证据，不冒充对当前机器环境重新认证。

## 6. 静默漏采的修正与边界

### 6.1 先修处置，不承诺任意网络发现

文件语法处置继续使用PARSED/FAILED/NOT_INSPECTED，含义不改。新增发现层解释，明确区分：已发现的请求、受支持路径中止、候选歧义、范围外写法、以及选定范围内未发现请求。不能把任意普通函数调用标成HTTP请求。

在现有页面方法、子组件和mixin路径上，遇到断点必须返回结果或原因，不能只`return null/continue`。已识别的Axios/fetch等网络端点使用若没有受支持页面链，也保存“已见网络用法但页面归属未证”的诊断；本轮不因此扩展fetch端到端支持。任意自定义客户端无法识别时仍可能没有具体网络端点，所以**整体请求覆盖始终不能仅由这个发现器自证**。

首批复用现有DIAGNOSTIC记录，保留code、sourcePath、SHA及可用requestId。协议没有逐调用范围字段时只提供真实文件定位，不编造请求ID。可以在helper私有结果保留源位置用于测试，但不把尚未贯通的字段宣称为公开能力。每文件同原因可去重，不新建全局候选台账。

选择根内已知但不支持的前端文件种类，由Java使用已有R0文件清单记录语言范围限制，不把它们送入不支持的parser，也不算进PARSED。选定根本身不等于只包含支持文件；不为任意未知文件扩展语言识别。范围外文件仍不分析，输出准确区分未选与不支持。

建议原因按事实命名，如`HTTP_WRAPPER_BINDING_UNRESOLVED`、`HTTP_CLIENT_BINDING_AMBIGUOUS`、`HTTP_REQUEST_SCOPE_UNCONFIRMED`、`NO_REQUEST_FOUND_WITHIN_SUPPORTED_SCOPE`。这些是本设计拟用值，实施时随新规则冻结；代码和值的判别不依中文业务关键词。

### 6.2 贯通到实际范围报告

helper → Node对端 → FrontendHttpDiscoverer → 原前端Publisher/Reader → 入口证据header → 本体范围选择/CLI → Skill，均保留发现范围的未证信息。已有HEADER中frontendDiagnostics和文件处置可复用，优先不新建文件或输出Schema。

`OntologyMaterialAdapter`当前能保留入口目录及来源；`OntologyUseMaterials`的模型输入字段是封闭清单。发现缺口走程序侧来源/组织回执及scope.gaps，不把整份诊断列表塞给模型。Planner只对已发现任务及真实依赖作选择，不能用未知页补造任务，也不能为了凑395增加任务。

必须先打通程序侧来源信息从corpus到选择器的交接，避免只在技术HTML里显示告警。原路径若丢掉该摘要，才在`OntologyUseMaterials`增加包内只读缺口视图，并在Projector的现有组织回执绑定准确上游；不能把所有技术材料复制进任务。

报告只说明“语法处理了多少文件、实际发现多少请求、哪些范围未证、实际选择多少任务”。没有独立业务入口分母时，不给请求或业务全覆盖率。`DISABLED`、明确未选、语法失败、零发现和未知必须区别。缺口不阻断独立已发现用途，也不能被解释成NO_LINK。

## 7. 最小修改面与明确不改之处

路径相对`src/main/java/org/sourceanalysis/app/`；未列为必改的现有透传接点先用测试证明是否已够用，不因相邻而全部改。

| 位置 | 必需修改/验证职责 |
|---|---|
| `tools/frontend-syntax-helper/main.cjs` | 去客户封装名判断，复用静态绑定，增加路径中止原因；主修改点 |
| `analysis/discovery/frontend/NodeFrontendSyntaxTool.java` | 核新规则/诊断协议与来源，若现有DIAGNOSTIC足够则保持DTO形状 |
| `analysis/discovery/frontend/FrontendHttpDiscoverer.java`、`FrontendHttpIndexModulePublisher.java` | 验证诊断保存重开与正确请求保持；只改真实丢失或分派点 |
| `analysis/code/VerifiedJavaProject.java` | 必要时暴露已有classpath身份的内部不可变视图，避免重复全库哈希；不削弱validateForJdt |
| `analysis/discovery/ApplicationProfileDetector.java` | 消费准确模块环境，构造少量API能力证据；不求解依赖 |
| 同包新增一个有限`FrameworkCapabilityEvidence`类型 | 区分源码信号与JAR/API证据；保存来源及有限状态，不发展能力框架 |
| `ApplicationDiscoveryExecutor.java`、`SpringHttpEntryDiscoverer.java` | 新分支传递能力、按模块准入，旧签名及旧规则保持 |
| `ApplicationDiscoveryPublicationSpecifier.java`、`analysis/graph/PersistedProgramGraphInputReader.java` | 能力报告新格式的发布及真正下游读取；原profile草稿/Reader保持载荷形状，只补必要身份绑定 |
| `artifact/AtomicCanonicalPublicationEngine.java`、`runtime/TechnicalArtifactQueryKey.java` | 准确注册新能力报告格式及查询；不能发布完才发现原Reader只认旧格式 |
| `adapter/cli/TechnicalAnalysisConfiguredRuntime.java` | 传已有readiness环境，冻结新规则并如实解释结果；不拆四命令、不新开会话 |
| `analysis/interpretation/ontology/OntologyTaskPlanner.java`、`OntologyUseMaterials.java`、`OntologyReadingProjector.java` | 仅接程序侧范围缺口的必要窄链；现有可透传时不重复实现 |
| 现有技术policy注册拥有者及Skill技术说明 | 注册实际新格式/规则；准确解释范围，不能手填来源或业务答案 |

预期触及约12—16个既有生产文件，新增一个有限证据类型，按G0真实消费者删减；不将这个数量作为必须改满的指标。如果开始需要更换第一层/第二层本体合同、增加通用依赖或JS分析框架，应回到设计收窄，不能按本计划继续扩展。

不改Provider、纠正账本、业务采用、已有图、语义答案及历史原件。不改XML/SQL算法或JDT嵌套错边，不处理原四类延期项。

## 8. 新旧规则、来源和端到端合理性

新规则采用有意义的标识，例如`static-http-import-bindings`、`module-classpath-framework-capabilities`，不用新的连续数字充当能力说明。新能力报告格式为`application-capabilities-from-admitted-classpath`，保留`capability-report.json`原地址。profile、entry-points和mapper-catalog载荷格式保持，只有实际变化的能力报告使用新格式，按准确拥有者/规则组合读取。

旧ApplicationProfile和FrameworkSignal构造及公开签名保持，能力走有限伴随值。新read/write、发布策略和Reader必须同步；相同形状的前端DIAGNOSTIC不为加原因码全面升级所有合同，但解析规则、helper摘要和实际指纹必须区分。旧规则按旧语义读取，不用当前发现器重算旧报告。

所有运行绑定真实规则、helper/程序资源、模块classpath和来源。旧排队运行缺准确旧实现时应报告漂移，不能改旧摘要或换规则偷偷执行。未知格式、错模块、错readiness或错来源拒绝；新旧存储规则不能靠宽松解析兼容。

端到端推导如下：

1. Maven已经解析的同源环境先通过原核验。标准API能力不再依客户starter名称，按模块进入入口发现。
2. 前端原调用沿实际符号连接到客户端。改函数名不改变受支持调用形状，正确参数和出处仍由原文生成。
3. 不支持或歧义路径产生准确缺口，不伪造确定HTTP或业务联系。
4. 发布与新进程重开保留能力及缺口；范围选择能看见其边界，继续已知独立任务。
5. 第一、二层仍按原语义合同阅读与采用。本轮不启动它们；既有结果完全不写，因此不会凭技术整改改变已有本体。

这能消除三个已确认的特定失效机制，不能证明所有Vue/Spring写法、全部入口或所有业务语义已覆盖。新规则未来可能合理发现更多用途，必须解释成员新增来源，不能承诺任务数量永远不变。

## 9. 预计工时与验收边界

首门0.5—1小时；固定封装名3—5小时；框架能力证据及保存5—8小时；静默漏采与范围解释3—5小时；有限正式验证与文档2—4小时。合计约14—23有效小时，按共享测试和文件实际接点复核。没有业务模型时间，不包含客户系统全量重采集、395阅读或原延期整改。

首门若证明锁定parser/冻结身份/实际保存载体无法按本设计薄接，则先报告准确差距、修订工时，不从有限绑定滑向通用解释器。完整直接测试、来源保护、通用反例和正式重开门见[执行验证计划](../../plans/technical-analysis-portability-thin-remediation.md)。
