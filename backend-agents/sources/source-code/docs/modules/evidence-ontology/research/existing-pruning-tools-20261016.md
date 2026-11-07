# 已有工具能否缩减本体识别的非业务源码材料

状态：2026-10-16，**官方文档／项目源码与本仓库保存合同的只读调研**。未安装、运行或测量下列工具；未重新扫描客户源、运行客户构建／JDT／测试或调用模型。结论只覆盖表中候选及其已核实能力，不断言软件世界不存在别的方案。

## 结论与问题分层

已有成熟工具提供几类**可以直接借用的功能**：Repomix 和 Aider 做仓库范围的结构导航，ast-grep／Semgrep 找有位置的语法候选，CodeQL／Joern 等按已指定问题寻找数据流，现有 JDT／Vue／XML／SQL 工具读源码结构。它们的输出可辅助选材和补读；能否从**当前本体证据请求**删去某段正文，仍须逐任务核对完整算法、来源、用途和条件。检索的这些工具未显示能独立替本项目裁决任意代码的业务无关性；这仅是已核查功能边界，不以是否原生支持自定义 `OntologyReadingPacket` 为工具价值判据。当前先**直接复用已保存材料与既有解析结果**，把精确正文去重、引用反向映射、行式元数据表示和“定位锚点／必须解释的取值位置”义务分开；不能凭“构造器／工具函数／异常处理”名称删除代码。[本地投影合同](../README.md#6-阅读投影完整实现最小重复)、[同入口保真核对](../experiment-fidelity-audit-20261016.md)。

这里有三种不同工作，验收标准也不同：

| 工作 | 工具可以证明什么 | 不能据此证明什么 |
| --- | --- | --- |
| **标记可能的样板或支撑代码** | 方法、注解、日志、DTO、重复包装、调用或 SQL 结构符合给定模式；产出带位置的候选 | “这个单元对当前业务问题无关”，更不能安全删其原文 |
| **判定当前业务任务的必要证据** | 给定入口和观察点，可找已建模的可达调用、控制／数据依赖或缺口 | 静态可达等于运行时执行，或不可达于某个任意 sink 等于业务无意义 |
| **无损缩小实际模型请求** | 同一 `language+exactText` 正文合并、保留每个用途与来源；重复字段改行式／字典并逐项往返核对 | 摘要、删除原文、合并同名业务实体或跳过评审义务仍“无损” |

本地直接测量已说明顺序：同一 E116 单包，旧实验总请求 0.452460 MB、正式请求 1.319727 MB；正式正文约 0.202 MB，1,340 个位置中只有 706 个是词法取值候选，526 个取值任务却伴随对全部 1,340 位置逐项评审的合同。[前次同入口核对](../experiment-fidelity-audit-20261016.md)。主任务本轮新增只读测量把**全部元数据表**做可逆行式表示，并提取精确共享常量，实际呈现从 **1,319,727 降至 570,503 字节**；每条原始输入 JSON 记录往返相等，完整正文与 Schema 原样，模型调用为零。这是离线表示候选，**未验证模型能正确理解新表示**，也没有减少需要评审的位置义务。所量到的构造器候选为 16 个声明、8 个不同正文、共 801 字节；工具／基础／异常路径候选 10 个不同正文、共 2,691 字节，候选集合可能重叠、不能相加，且均不自动可删。相对表示层节省的 749,224 字节，按方法形状删正文是有语义风险的次要方向。本子任务只读核对了主任务私有测量原件：`source-code/.workspace/ontology-framework-acceptance-20261016/context-pruning-audit-20261016/root/{lossless-stages,measurements}.json`；主任务负责将去除大 hash 表的核验简版纳入公开文档目录。

## 更直接的仓库上下文工具

这些工具比传统静态分析器更贴近“减少送给模型的仓库上下文”，所以优先评价**生成的材料形态**，而不是只问它们能否解析源文件：

| 工具与官方依据 | 可直接借用的功能 | 对完整业务证据的边界及取舍 |
| --- | --- | --- |
| **Repomix `--compress`／按文件粒度配置**：[压缩行为](https://repomix.com/guide/code-compress)、[包含级别](https://repomix.com/guide/configuration)、[打包／token 分布](https://repomix.com/guide/usage) | CLI 可打包选择文件、列 token 树；Tree-sitter 压缩保留签名、类型、类结构，按 glob 可选择全文／压缩／仅目录。适合先看大仓结构、给**未入证据包**的外围文件建目录，或在已知确实只要接口时输出签名。 | 官方明说压缩**移除方法实现、循环／条件逻辑和内部变量**；对本任务完整业务算法、默认值赋值、分支、SQL 组装、异常补偿会丢关键证据，不能把 `--compress` 后的文本当作本体判断的完整材料。按文件保留全文有用，却不能自动判断同文件中哪些方法相关；包内精确 ref、正文别名及 XML／页面用途仍需本地保存映射。当前不运行该 CLI，也不以它代替已完成的可逆表示压缩。 |
| **Aider repo-map**：[官方机制](https://aider.chat/docs/repomap.html)、[语言支持](https://aider.chat/docs/languages.html) | Tree-sitter 及 `tags.scm` 生成文件、关键类／函数与类型／调用签名；依赖图排名把最相关部分放进 token 预算，可直接借鉴为**导航目录与补读顺序**，让阅读者找到该打开的完整源码。 | 官方示例只给关键行，明确不含每个类／方法；排名和 token 预算会有意省略，不能当“已经读完”的闭合证据。用于导航之后，仍须从保存材料取完整 Java 方法、Vue 页面用途和 XML 分支；不应把 Aider 的编辑会话引入当前离线分析链。 |
| **ast-grep 结构匹配与 `outline`**：[模式语法](https://ast-grep.github.io/guide/pattern-syntax.html)、[outline 输出／限制](https://ast-grep.github.io/guide/outline-code)、[Vue 多语言文件](https://ast-grep.github.io/advanced/language-injection) | Tree-sitter AST 模式和 metavariable 可定位具体赋值、注解、状态比较、方法调用；`outline` 给类／方法／字段、行区间及 JSON，Vue 注入语言在有对应规则时可列 `<script>` 声明。适合作为**只读位置发现器／候选目录**，尤其在已有索引漏一个具名语法形态时。 | `outline` 官方界定为局部语法，不解析类型或引用、不建调用图；输出签名／成员表，不给完整正文。模式匹配只证明代码形状，不能自动删构造默认值、catch、业务过滤器、前端条件；与已保存 JDT／Vue 索引比有实际漏项后再薄适配。任何 rewrite 能力均不用于客户源。 |
| **Microsoft LLMLingua／LLMLingua-2（仅可选）**：[官方项目与方法](https://github.com/microsoft/LLMLingua/blob/main/README.md)、[压缩源码](https://github.com/microsoft/LLMLingua/blob/main/llmlingua/prompt_compressor.py) | 用小模型对提示词做片段／token 级筛选，官方称高压缩、尽量少损失任务表现；可在允许有损的**非证据性辅助说明**上另立实验。 | 它实际删 token，不承诺原字节、连续引文、公式常数、条件、字段默认值或 ref 不变；保留若干指定 token 也不足以保证源码语义闭合。运行它本身还需模型推理／依赖准备。本轮没有运行此类推理，且已有可逆表示层大幅降量；**不用于当前正式证据、Schema、引用和完整算法**。 |

## 解析与分析工具：按已知缺口选用

| 候选与官方依据 | 已核实的现成能力 | 对本包的取舍与负担 |
| --- | --- | --- |
| **已有 JDT／保存的 Java 索引及 `vue-eslint-parser`／MyBatis XML／JSqlParser**：[本地本体合同](../README.md)、[Vue parser 官方仓库](https://github.com/vuejs/vue-eslint-parser)、[MyBatis 动态 SQL](https://mybatis.org/mybatis-3/dynamic-sql.html)、[JSqlParser 用法](https://jsqlparser.github.io/JSqlParser/usage.html) | 当前模块已有 JDT 方法／调用／候选与保存位置；固定 Node helper 依赖 `vue-eslint-parser` 10.4.1；MyBatis XML 和 JSqlParser 5.3 已入 POM。Vue parser 给模板和脚本 AST；JSqlParser 给 SQL AST/visitor；MyBatis XML 保留 `if/choose/foreach/bind` 等动态结构。[本地 helper 依赖](../../../../tools/frontend-syntax-helper/package.json)、[本地 POM](../../../../pom.xml)、[既有 SQL 研究](../../../supplements/mybatis-dynamic-sql-parser-tools-research.md) | **直接复用保存产物**，优先从已有引用、完整原文和依赖生成只读紧凑投影。不得因调研重新运行 JDT、Node、SQL parser 或动态 OGNL，也不新建前端或 SQL 解释器。parser 的 AST 本身没有跨 Java/Vue/XML 的“业务无关”判断。 |
| **Semgrep Community Edition**：[规则语法](https://semgrep.dev/docs/writing-rules/rule-syntax)、[CE 本地使用与许可](https://semgrep.dev/products/community-edition/)、[规则许可](https://semgrep.dev/legal/rules-license/)、[CE/Pro 分界](https://semgrep.dev/docs/writing-rules/glossary) | 支持 Java、JavaScript、Vue、XML 等规则语言；`pattern`、逻辑组合、否定、metavariable 可找 Spring 注解、构造默认值、catch 中补偿、校验器、权限／状态条件、前端事件等**候选位置**。CE 可本地扫描，无需登录；引擎 LGPL-2.1。官方说明跨文件分析属商业能力；Semgrep 维护的社区规则另有只限内部使用、不得作为服务提供的规则许可。 | **有具名审查问题时才薄只读适配**：输入冻结副本／明确小范围，输出位置候选映射回保存的 source ref；匹配结果只标“需读／可审查”，不自动排除。对当前已保存 packet 再引入全仓扫描和规则维护，净收益未证实；不能把它宣传成端到端 pruner。使用第三方规则前核对具体规则许可。 |
| **OpenRewrite 搜索 recipe／JavaVisitor／JavaTemplate**：[recipe/visitor](https://docs.openrewrite.org/concepts-and-explanations/recipes)、[visitors](https://docs.openrewrite.org/concepts-and-explanations/visitors)、[查方法调用](https://docs.openrewrite.org/recipes/java/search/findmethods)、[Maven 插件 dryRun](https://docs.openrewrite.org/reference/rewrite-maven-plugin) | 搜索 recipe 能定位 Java 声明／调用等模式，visitor 在 LST 上遍历，`JavaTemplate`主要构造／替换源码；`dryRun`可预览而不改源文件，但 Maven 插件可能 fork 生命周期并生成 patch／报告。 | **当前延期**。若后来缺少一个具体 Java 模式位置，可在独立只读输入上评估搜索 visitor 输出；不要运行 `rewrite:run` 修改客户源，也不要为本调研启动客户 Maven。接到保存 packet 仍需重建 LST、类型环境和准确 ref 映射，已有 JDT 索引时不划算。`dryRun`只解决“是否改源”，不解决运行客户工具和包协议成本。 |
| **CodeQL Java／JS 查询与数据流**：[Java local/global](https://codeql.github.com/docs/codeql-language-guides/analyzing-data-flow-in-java/)、[路径查询](https://codeql.github.com/docs/writing-codeql-queries/creating-path-queries/)、[CLI／许可](https://docs.github.com/en/code-security/concepts/code-scanning/codeql/codeql-cli)、[Java no-build 边界](https://docs.github.com/en/code-security/reference/code-scanning/codeql/build-options-for-compiled-languages) | 自定义查询能指定 source、sink、barrier 与路径；局部流较快，跨方法流更贵且有精度限制。CLI 先建独立数据库；Java no-build 仍尝试读取 Maven/Gradle 依赖信息，质量可能低于构建方式。私有仓库使用条件由 GitHub Code Security 许可约束。 | **具名跨方法证据缺口才延期评估**。例如已保存图无法核对某个参数到持久化列的传播，可先验证授权和提取边界，再用结果作“补读提示”。当前既不运行客户构建，也不为缩短一个 packet 构建新 DB／写 QL 模型；CodeQL 的通路存在不等于业务相关，路径不存在也可能源于建模缺口。 |
| **SootUp／WALA／Joern**：[SootUp 调用图与输入](https://soot-oss.github.io/SootUp/latest/concepts/)、[SootUp 分析编写](https://soot-oss.github.io/SootUp/latest/write_analyses/)、[WALA Slicer API](https://wala.github.io/javadoc/com/ibm/wala/ipa/slicer/Slicer.html)、[Joern slicing](https://docs.joern.io/cpg-slicing/)、[Joern 数据流](https://docs.joern.io/cpgql/data-flow-steps/) | SootUp 提供 Jimple/CFG/调用图及 IFDS/IDE 分析基础；WALA 有基于 SDG、调用图和指针分析的前后切片；Joern 的 `joern-slice` 输出 JSON 数据流／usage slice，支持筛选和深度上限，`reachableByFlows`可查看指定源汇路径。 | **延期**。这些是分析基础或指定切片准则的工具；需重新摄入源码／字节码、建图、选 seed、映射原精确行和跨语言／XML 依赖，并处理反射、框架注入、动态 SQL 与候选多解。Joern 官方也说明未定义外部方法语义会带来不精确路径。[外部方法语义](https://docs.joern.io/dataflow-semantics/)。若只消费既有保存结果，它们不能直接接收本包；为当前压缩重建通用调用图／切片层没有证据支持。 |

前端单独说明：本项目使用的是 Vue 2 有限 helper 的已保存语法／请求链，`vue-eslint-parser` 能给 `.vue` 模板与脚本 AST，并有 Vue 2 模板选项；Babel parser 可解析 JS/TS/JSX 并给位置，Vue 3 的 `vue/compiler-sfc` 可拆 SFC descriptor，但它们都只提供语法底座。跨 mixin、请求封装、URL 条件、Spring route 到 Mapper 的业务依赖仍需本地已保存连接或具名缺口，不能换 parser 就当作关联完成。[Vue parser](https://github.com/vuejs/vue-eslint-parser)、[Babel parser](https://babeljs.io/docs/babel-parser)、[Vue compiler-sfc](https://github.com/vuejs/core/blob/main/packages/compiler-sfc/README.md)、[本地已有前端研究](../../../supplements/frontend-http-parser-research.md)。

SQL 单独说明：JSqlParser 解析**已经形成的 SQL**，能用 visitor 读表、列、谓词；它不执行 MyBatis XML。MyBatis 官方动态标签包含 `if/choose/foreach/bind`，`bind` 可以通过 OGNL 取参数对象值；对没有可信参数的冻结证据，不应为了得到“唯一运行 SQL”去执行表达式或丢掉其他分支。当前保存的完整 XML 与部分 AST 各有意义，业务筛选、列值、排序、分支条件必须保留。[JSqlParser 用法](https://jsqlparser.github.io/JSqlParser/usage.html)、[MyBatis 动态 SQL](https://mybatis.org/mybatis-3/dynamic-sql.html)、[本地限制](../../../supplements/mybatis-dynamic-sql-parser-tools-research.md)。

## 为什么不能按代码形状直接剪掉

一段代码是否“业务相关”取决于本次问题和下游效果，而非类名或语法类别。以下是**保护性反例类别，不是对当前客户程序的已证实业务结论**：

| 看似支撑代码 | 可能承载的业务证据；薄规则只能先标候选 |
| --- | --- |
| 构造器、字段初始化、DTO 映射、枚举／常量 | 默认状态、单据类型、数量和币种初值、标识生成、缺省权限、来源单号映射。 |
| 通用 helper、校验器、转换器、过滤器、拦截器 | 价格／税额舍入、状态资格、仓库或租户范围、去重与幂等条件、请求参数改写。 |
| `catch/finally`、事务注解、补偿／回滚、返回包装 | 失败是否撤销库存／账务效果、是否继续发起异步动作、何时向用户报告成功。 |
| Spring／MyBatis 注解与 XML 动态节点 | 路由、权限、事务、缓存、Mapper 绑定、`if/choose/foreach` 决定的筛选和写入分支。 |
| Vue 事件、mixin、共享组件、请求封装 | 页面操作与真实请求候选、保存／审核两种条件、同接口在不同页面的用途。 |

相反，精确重复的同一正文可以只传一次**正文**，但多个 material/use/ref 必须各自保留；日志或框架包装即使被标为低优先级，也要在源图中保留未知边界和可回读原文。程序只能在有明确策略和闭合的引用核对后缩减**呈现重复**；业务重要性仍由具体阅读任务与模型／人工确认。当前项目的 `OntologyReadingProjector` 以 `language + exactText` 建 `bodyRef`，已经体现这一分离；真正未迁移的是部分行式表示与过宽的位置解释义务。[本地投影实现](../../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyReadingProjector.java)、[保真核对](../experiment-fidelity-audit-20261016.md)。

## 建议的有限下一步（研究建议，非实施授权）

先把本轮可逆表示候选作为**待验证的呈现方案**：以同一冻结 E116 请求逐项核对正文、用途、条件、调用候选和来源位置，分别记录字节、字符、Schema 兼容与模型对新表示的真实读取质量；同时单独评审哪些位置只是引文锚点，哪些确需逐项业务解释。Repomix／Aider／ast-grep 的结构导航可用于发现缺失的完整单元或决定补读顺序，但不能以签名地图替代选中单元的全文。若之后仍有具名漏读例子，比较“现有 JDT/前端／XML 索引直接查询”与 ast-grep／Semgrep 只读匹配的候选覆盖、误报和 ref 还原成本；跨方法精细数据流再考虑 CodeQL 或切片工具的独立专项。任何工具结果都不得自动删除构造默认值、catch/回滚、注解、过滤器、动态 SQL 或前端用途。此处没有新工具采购、安装、运行或架构实施决定。
