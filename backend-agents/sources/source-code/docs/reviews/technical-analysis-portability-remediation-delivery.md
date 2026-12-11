# 技术发现可移植性薄整改：有限隔离交付

## 结论与范围

[五步计划](../plans/technical-analysis-portability-thin-remediation.md)原P0—P4的有限实现及隔离验证完成；后继生产关闭清单单列，不能用本报告替代真实JDT/官方依赖验收。实现客户封装名无关的有限静态绑定、消费已核模块classpath的标准API证据、发现缺口的正式保存及范围交接。使用现有三操作技术链、Publisher、Reader和执行器；独立四操作拆分没有实施。

正式Java17 compile成功。59项连续定向检查通过；随后补齐错误group及dependencyManagement组合反例，能力类9项全部通过。按测试地址去重共60项Java检查；Node21项通过。没有运行全仓套件。新调用全部是本地小夹具、Node语法工具或隔离scripted Provider，真实业务/开发/审阅模型启动0、395重跑0、客户构建与扫描0。

## 修改与消费者

本次涉及23个生产Java文件（其中只新增`FrameworkCapabilityEvidence`一个文件）、现有Node helper及锁定依赖登记。文件数来自必须同步的来源、指纹、发布和读取接点，不代表新增23套分析能力。

| 工作 | 规则与实际接线 | 验证 |
|---|---|---|
| HTTP封装绑定 | `main.cjs`复用已锁定parser/eslint-scope/visitor-keys，按真实导入、导出及Parameter绑定识别；外部Axios仍为标准技术锚 | 客户函数/变量/目录改名等价；遮蔽、重赋值、假包、spread、错误URL、循环及动态导入反例；正确独立请求保持 |
| 模块API能力 | `VerifiedJavaProject`暴露已有有序JAR身份；`FrameworkCapabilityEvidence`记录有限API条目、模块根、JAR摘要及readiness | 间接starter能准入；错误group/管理声明不能冒充；跨模块借用、重复API、JAR漂移、多版本未证均覆盖 |
| 正式技术链 | Discovery Executor/Detector/Profile/Finder/Publisher、Technical CLI、ProgramGraph输入Reader及其构造接点、Canonical版本门、原artifact键 | 真正CLI选择新规则，官方输出夹具派生READY；正式发布和Graph消费、新JVM重开、原CAPABILITY_REPORT查询通过；旧发现/画像/发布/Reader保持 |
| 缺口组织 | FrontendHttpDiscoverer、UseMaterialPreparer、UseMaterials、TaskPlanner、UseScopeSelection | 真实Node诊断及R0不支持文件身份，经前端索引、入口header和Adapter进入scope.gaps；模型input六字段与正文保持，不造任务 |
| 实际范围消费者 | OntologyConfiguredRuntime、PersistedOntologyRunExecutor、Checkpoint/Catalog Publisher、Checkpoint Reader | 准备、冻结、执行、发布、独立artifact均使用同一精确提示分类；真实来源/范围相等检查保持；未知原因、错误字段/归属仍阻断 |

运行时现有Adapter已经保留完整header，因此没有重复改Adapter。真正组织回执的拥有者是UseMaterialPreparer，不在Projector额外复制材料。所有生产class来自正式target/classes；没有tmp或workspace class覆盖。

## 正式验证实物

- 新能力格式：`application-capabilities-from-admitted-classpath`；发布者：`admitted-classpath-framework-discovery`。二者精确配对，旧四文件及旧registry原字节保持。
- 新配置：`java.frameworkDiscovery: admitted-module-classpath`；示例：[technical-portability.example.yaml](../../tools/repository-run/technical-portability.example.yaml)，配套[策略](../../tools/repository-run/technical-portability-artifact-policy-set.json)。省略选项保持原POM规则；选项进入collect-code请求指纹。
- `FrameworkCapabilityPublicationTest`使用真实Store/Publisher并在关闭写入后删除本地测试JAR，再由新JVM通过实际ProgramGraph输入Reader消费。新格式套旧producer被拒绝；模块证据漂移被拒绝。
- `TechnicalAnalysisSourceAdmissionTest`四个直接场景包含新旧CLI、真实Node缺口及原技术到首轮交接。Node缺口场景实际经过R0、技术发布、入口材料、来源补齐、正确的source-aligned准备、范围启动、隔离scripted Provider、checkpoint发布及新JVM任务artifact查询；不只是直接拼最终gap。
- `OntologyDiscoveryNoticeHandoffTest`证明诊断在程序侧；历史未记录、显式禁用、来源/归属错误与覆盖提示分别处理。普通本地fetch函数不会被当作网络事实；发现未证不变成NO_LINK。

本地完整回执位于`.workspace/technical-portability-implementation/`：`final-java-compile.log`、`final-direct-tests.log`、`p2-additional-coordinate-check.log`、`p1-p3-final-node.log`、`p4-resource-measurement.log`及`final-verification.json`。失败反例日志保留，不重标为成功；测试输出中的无关指令文本未作为操作依据。

## 守恒与资源计量

所有正式业务store、原答及历史额度没有写入；本轮没有业务重新发布或重新准入。两份已保存真实HTML分别为5,731,879字节，SHA256均保持`4d1c8660da219398df5f894b1d7513c1eedb50cfcf85742a777b40e08d0d8f90`。旧technical registry与Git基线字节相等，旧业务保护清单的四修复、三对采用及七事实所在产物没有改写。不把文件守恒称为395项全语义重验。

| 量测 | 实测与解释 |
|---|---|
| 正式Java17 compile | 最后一轮27.713秒，包含项目既有历史身份编译钩子 |
| 59项连续Java直接检查 | 44.097秒，全部通过；新增组合反例所在类9项另用2.072秒通过，重复8项不重复计数 |
| Node21项 | 6.366秒；本项目工具依赖以离线、禁脚本方式安装，未安装客户依赖 |
| 新JVM能力读取 | 0.567秒；`-Xmx256m`，峰值RSS85,925,888字节，系统peak footprint72,802,304字节 |
| API材料 | 该存储夹具含1份合成API JAR；实现按单次执行的内容摘要复用目录观察，不保存JAR正文。未对所有底层磁盘读取另行插桩 |

内存数据由系统time在隔离测试中测得。沙箱禁止该工具读取sysctl，计量单独在允许的环境执行；功能检查默认不依赖time或特权。这里是小型机械夹具，不是客户全扫描、更不是“9GB已降到86MB”的性能结论。没有全客户容量、物理I/O或第二真实系统吞吐实测。

## 关键设计结论和剩余边界

一项范围提示原来会在多处消费者被`gaps为空`当成致命条件：只改Planner、CLI甚至Publisher都不够。按scope schema追完整读写消费者，统一精确分类，同时保留原receipt及来源一致性，是本次必须迁入的机制；最后一门是新进程artifact读取，不是执行返回成功。

以下继续留在Backlog：任意JS/Composition API/TypeScript追踪；全部动态或多版本API解析；第二真实系统完整验收；HTTP映射应用身份及更强运行时覆盖；四类已延期的方向/旧夹具/缺夹具/外部兼容任务。有限API存在不证明库行为，合法引文不证明业务推理，全局判同、算法及单位/币种可比性仍不因工程通过而关闭。

GitHub与Codeup的用户指定上传检查点见[源码同步记录](source-repository-sync-20261107.md)：Codeup为`23301a5`，指定GitHub父仓库为`667095b`。它们是本轮实现前的源码检查点；本次已验证整改保留在本地工作树，没有自动再次推送或合并main。
