# 可移植性生产关闭：验收回执

## 当前状态

本轮[生产关闭清单](../plans/technical-analysis-portability-thin-remediation.md#生产关闭执行清单)P0—P5完成。复用执行前已有23个Java文件的接线，本轮这些生产Java文件逐字节未变；生产修复落在原Node Helper及配置。真实工具、首轮交接及旧件守恒分别通过，不以此前有限隔离报告替代生产验收。

## 生产修改与真实缺陷

| 缺陷 | 修改 | 直接证据 |
|---|---|---|
| URL参数已写入仍确认原地址 | 复用ESLint Variable写入事实，拒绝不稳定Parameter | 新反例原来错误输出4条请求，修正后0条，保留诊断 |
| baseURL重新赋值仍取声明初值 | 取准确局部Variable并检查稳定性 | 新反例原来错误输出4条请求，修正后0条 |
| 同页成功请求掩盖未解析方法 | 直接页面及子组件分别登记绑定未证；已声明局部方法不当HTTP | 两个新反例先失败后通过，原4条独立请求保持 |
| 能力策略缺入口证据格式 | 新增组合policy-set，从采集开始统一选择；旧策略字节保持 | 真实采集、持久化、入口组装及新JVM查询使用同一策略 |

新增生产逻辑集中在原Node Helper；没有本轮新增Java分析器或业务分支。Node引擎要求与锁定依赖对齐，官方离线`npm ci --ignore-scripts --engine-strict`通过。25项直接Node检查通过，无跳过。

## 真实工具正例

`TechnicalPortabilityProductionIT`通过，直接依赖和内部starter传递依赖均使用真实Spring WebMVC 6.1.6、MyBatis 3.5.16、已安装JDT LS及真实Node。框架自有项目通过官方Maven离线生成输出；客户源码及构建没有运行。测试从`bin/source-analysis`启动独立JVM，生产类来自正式`target/classes`；没有注入Java会话、测试类覆盖或假API字节。

两种变体均完成准备、实际JDT调用发现、持久化SQL、入口证据发布和独立artifact/inspect读取。产物包含Controller、Service、Mapper/XML、页面/请求函数/参数，以及同源的组件方法未确认诊断。未通过这个测试声称执行了业务应用、证明部署地址可达，或完成了第二真实客户系统语义验收。

原生完整测试耗时199.5秒。完整命令、退出码、stdout/stderr和各阶段资源记录保留在`.workspace/technical-portability-production-acceptance/native-08/`；两种运行引用固定于`completed-variants.json`。初期失败和独立JDT日志保留，未改为成功。

| 范围 | 实际结果 | 实物 |
|---|---|---|
| 直接依赖 | 1入口，Spring MVC/MyBatis均AVAILABLE；3方法/2调用；入口证据26,873字节 | [正式运行](../../.workspace/technical-portability-production-acceptance/native-08/completed-variants.json)、[实际入口](../../.workspace/technical-portability-production-acceptance/native-08/direct/entry.stdout) |
| 内部starter传递依赖 | 应用POM不直接声明Spring/MyBatis；两项能力均AVAILABLE，完整调用与SQL保持 | [实际能力报告](../../.workspace/technical-portability-production-acceptance/native-08/transitive/capability.stdout)、[实际入口](../../.workspace/technical-portability-production-acceptance/native-08/transitive/entry.stdout) |
| 首轮交接 | 两份真实技术产物经独立来源Reader、Adapter、真实Node投影、Planner及RequestFactory进入现有执行器；诊断只留scope | [范围回执](../../.workspace/technical-portability-production-acceptance/native-08/direct/first-layer-scope.json)、[实际输入](../../.workspace/technical-portability-production-acceptance/native-08/direct/first-layer-request.json)、[Schema](../../.workspace/technical-portability-production-acceptance/native-08/direct/first-layer-schema.json) |

首轮每份输入4,124字节、Schema36,774字节、指令5,391字节；完整可见请求46,506字节，非源码字节单独计量。隔离Provider实际接收RequestFactory的同一个请求，故意返回的空JSON在现有执行器中成为INVALID_CONTRACT，没有伪造业务识别成功或发布业务结果。相关私有请求、响应及诊断留在中性项目的独立测试journal，不接触原共享额度。

### 正式历史回归与实际HTML

已有真实运行`analysis-run:42c605ae832bdbaf4e7a5c938d0676c0b6657f8724fd89495fd62532ad83db42`由正式构建、新JVM只读认证并导出：[业务本体HTML](../../.workspace/technical-portability-production-acceptance/business-ontology-verified-20261107.html)。未新建业务运行、重新发布或准入。实际导出325.121秒、峰值RSS2,698,579,968字节，只有一次真实大数据Java进程。

复用原守恒检查，仅改输出目录及新导出HTML路径；原断言和来源输入不变。四条修复、三对采用、七条事实及13个来源条件保持；76个正式来源位置、1,692条成员来源、67图、1,116个保护文件、42份旧历史保持。重新哈希3,654份归档原件（3,050,064,041字节），核719路径和718唯一blob；两次已采用原答的前后值链及当前/历史引文分别保持，账本集合与摘要不变。原CONTRACT_INVALID及WITHHELD未改成成功。新HTML为5,731,879字节，SHA256仍为`4d1c8660da219398df5f894b1d7513c1eedb50cfcf85742a777b40e08d0d8f90`。

[旧件守恒回执](../../.workspace/technical-portability-production-acceptance/conservation-receipt.json)与[独立导出回执](../../.workspace/technical-portability-production-acceptance/legacy-export-receipt.json)分别证明内容及实际运行。本轮没有修改展示逻辑，HTML数据与既有点击基线相同；不声称本轮又完成了一次新的浏览器鼠标验收。

### 定向检查和资源边界

Java17正式compile成功；新两个验收类定向编译。当前共16项Java检查通过：真实工具IT 1项、真实材料交接IT 1项、能力反例9项、正式存储/新JVM 1项、范围交接4项；25项Node检查通过，无跳过。只运行直接相关检查，没有重跑全仓测试或把历史60项计为本轮新通过。

直接与传递两个自有项目各13个原生命令，其中各2个是Maven准备、各11个是独立生产CLI进程（含具名artifact查询）。两项真实JDT采集分别77.375/77.170秒，最大RSS约0.858/0.889GB；组装分别2.168/2.206秒。全部命令及来源见[原生计量](../../.workspace/technical-portability-production-acceptance/native-summary.json)。time的单条命令峰值口径不等于所有并发进程内存求和；小项目数据不证明旧业务链2.70GB内存问题已解决，也不计算本轮性能改善百分比。

初期输入/缓存/启动参数/测试断言诊断另有10个小数据CLI进程（含一次独立JDT日志捕获），没有混入上述成功命令数。它们没有读取整批客户材料或调用模型；真实大业务结果仍只打开一次。最终测试、来源、资源、文件和边界汇总见[机器可核回执](../../.workspace/technical-portability-production-acceptance/final-verification.json)。

作者依用户零新增开发/审阅模型的限制自行复核本轮差异，无新审阅模型或子Agent；这不是独立外部审计。保留原工作树和旧合同的决定继续有效；未提交、推送或合并。技术边界与线程等待进入Backlog，不为关闭计划改生产接受条件。

## 验收中订正的假设

- 本机曾用的临时JDT目录已不存在；实际选择安装在Java扩展中的真实发行包，并显式指定工具JDK和目标JDK。
- 中性项目最初仅设置`maven.compiler.release`属性；现有交接要求有效POM中的显式compiler-plugin配置，拒绝并保存了真实BLOCKED报告。正例改用既有已声明支持形状，不修改客户POM或放宽准入。
- 测试全局`-Xlog:disable`被JDT的Java8探测继承而失败；删除该测试启动参数，不修改生产发现规则。
- 新组合策略第一次用了locale排序，被正式Reader的UTF-8严格顺序拒绝；按既有规范重新排序，仅改新资源。
- CLI实际输出当前统一JSON合同；测试不再沿用旧`resultStatus=COMPLETED`断言，而核`lifecycleState=FINISHED`及真实技术继续状态。
- 观察到采集完成后约60秒的非daemon LSP缓存线程等待。正常耗时包含该等待；本轮不顺带修改JDT线程所有权，也不将等待解释成业务困难。

## 完成边界

新增真实模型、客户扫描、客户构建和395项重跑均为0。隔离Provider仅用于实发请求交接，不是新的Luna识别。工程关闭、两个中性项目可移植性和历史业务结果守恒通过；任意动态JS、完整请求覆盖、跨应用部署匹配、完整业务语义及已延期方向/旧夹具问题保持原边界。
