# 正式构建声明与Skill整轮启动交付

状态：**限定实施和模拟验收完成。** 当前正式启动器从构建声明选择JAR；Skill固定声明摘要直到最终四项导出。不修改页面、证据、阅读合同或业务判断，不重跑真实识别。

## 当前可用入口

- [正式构建声明](../../target/source-analysis-runtime.properties)
- [启动与Skill设计](../modules/source-analysis-runtime-selection.md) · [执行清单](../plans/source-analysis-runtime-selection-implementation.md)
- [完整机器回执](../../.workspace/runtime-selection-validation-20261117/delivery-receipt.json)
- [已安装启动器的真实检查](../../.workspace/runtime-selection-validation-20261117/installed-launcher-check.json)

构建声明SHA256为`99941a0354812286f2c8e558178ca8ce100fa078861ca7016574c6c59c275ca8`，选择应用JAR SHA256为`c839816f14bb9a3c8d475c9ad0efc71d8e6694558f6ccd1607f8c79ea7219da1`。这些是本次交付实测值，不写入Skill或通用启动器。后续正式package自动生成自己的声明。

当前正式`capabilities`经bin/source-analysis加载该声明后退出0。给同一启动器传入上一份正式JAR的classpath，实际退出2并报告`SOURCE_ANALYSIS_RUNTIME_CLASSPATH_CONFLICT`，没有进入模型。没有按mtime选择最新文件，没有沿用旧运行脚本或测试classpath。

## 实际生产变化

| 接点 | 已实现行为 |
| --- | --- |
| pom.xml | prepare-package输出runtime范围依赖清单；package完成JAR后生成正式声明；原历史javac身份编译保留 |
| SourceAnalysisRuntimeDeclaration | JDK-only构建辅助，核实际JAR、依赖清单及固定模板原字节；留存按摘要命名的JAR，原子更新七字段声明；失败不覆盖旧声明 |
| bin/source-analysis | 读取声明而非猜JAR；核字段/路径/JAR摘要；从同一份依赖字节快照核摘要及组classpath；保原路径白名单；拒旧classpath冲突及整轮pin变化 |
| Skill及本体参考 | 第一条capabilities前保存声明凭据并固定摘要；各阶段、独立Reader和四项导出沿用同一pin；配置和run来自实际返回，不写本次编号 |
| 正式构建说明 | 使用完整package安装；无需Skill编译框架或额外生成页面 |

页面Java、两份指定资源、旧模板、Reader、Provider、预算和业务协议均未修改。旧显式classpath不再能在无声明或冲突时冒充当前正式启动；旧结果通过当前Reader按原合同读取，旧JAR原件不删除。

## 模拟Provider正式纵切

[模拟验收目录](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication)不是新的真实业务识别结果。

- [最终JSON](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication/final-ontology.json)
- [覆盖结果](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication/final-coverage.json)
- [Markdown](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication/final-ontology.md)
- [模拟验收HTML：指定模板](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication/final-ontology.html)
- [十条CLI命令及验证](../../.workspace/runtime-selection-validation-20261117/simulated/simulated-15329326342654534161/ordinary-all-records-publication/verification.json)

实际顺序为首轮LOCAL start/execute → 使用其实际返回编号的混合CATALOG start/execute → 使用两个已核检查点的普通第二层start/execute → 新CLI进程查询JSON、Markdown、HTML、coverage。共十次正式shell入口，全部退出0且声明pin一致；READ/CHECK由15次脚本模拟响应完成，真实模型启动0。模拟Provider原请求、原答、来源及五文件由已有全记录集成检查认证。

本次实际生成的三阶段run分别为`analysis-run:d370354b8ac3cf1bca40fe9dd8d07c668f1ac57e0896fd9083baa4781c160461`、`analysis-run:8138f0cffb9a2d9371e0b65ad58f90433ac713df13f8ad5ac2c72e137a1c3cb8`、`analysis-run:471eb610879ec7e91f61c4525034f5308811635b0e90d5510bf2f67025c3554e`。它们只是验收记录；命令从本次start输出取值，不是代码/Skill常量。

写进程退出后，四个artifact各由新JVM重新认证和读取。七条模拟记录的HTML原值池逐值等于正式JSON；sourceBasis、scope、sourceCheckpoints、origins和tasks保持。两层CSS摘要分别仍为`25ca8a…`和`633f8c…`；未改布局、节点、标签或点击机制，未操作浏览器。HTML为CLI stdout保存副本，没有页面后加工。

## 直接验证与问题处理

[构建与30项定向检查](../../.workspace/runtime-selection-validation-20261117/formal-runtime-verification.json)全部通过：10项声明生产、9项启动保护、1项真实启动器模拟纵切、8项模板原值检查、2项历史五文件重开。正式Java17 package通过，用时71.484秒；没有运行全仓套件、客户项目构建或源码采集。

- 旧启动器允许错误JAR、缺少构建声明时的反例先失败，最小实现后通过。
- 独立复核发现依赖清单“先hash再另读”的真实竞态；定向替换反例证明旧代码会启动混合依赖，修为同一原字节快照后通过。没有缓存业务大树。
- 初次模拟纵切命令全部成功，但验收错误地要求HTML内部展示对象带公开目录artifactId。按真实合同改为核来源、全部原值及动态run；没有为此修改页面或业务输出。首次失败原件/日志保留。
- 原始完整声明和运行依赖文件保持原字节摘要；没有source/eval声明字段，未知字段及shell字串被当作数据拒绝。

## 原件与范围守恒

[守恒回执](../../.workspace/runtime-selection-validation-20261117/conservation.json)通过：指定6391份历史原件、本次真实E2E的785份Store文件及530份预算JSON无漂移、无新增成员；四修复、三对采用、七事实及其来源所在保护文件保持。页面Java、两层新模板及旧模板摘要保持；正式JAR内三份历史绑定class摘要保持。

模拟失败和成功均在本次独立测试目录，未触及真实Store或额度。本次没有真实Luna、诊断模型调用、识别重跑或新业务发布。

## 完成边界

正式启动选择、Skill整轮pin、动态run交接及模拟发布/独立重开/模板输出已通过。以后仍需预先安装成功构建的框架；Skill不会自动编译未构建源码。若声明、JAR或依赖变化，命令明确失败，不悄悄换构建。

本轮没有重做完整客户源码识别，也没有验证新Luna业务语义效果。原真实端到端结果和父计划业务状态保留；真实模型能力与本启动整改分开。
