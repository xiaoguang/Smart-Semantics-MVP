# 正式构建选择与整轮启动绑定

状态：限定实施与模拟验收完成，固定构建从零真实运行已完成保存/导出取证（含22条未核，见下节），见[交付报告](../reviews/source-analysis-runtime-selection-delivery-20261117.md)。归属[固定模板接线](evidence-ontology/ordinary-reading-export.md)的启动收尾；[实施清单](../plans/source-analysis-runtime-selection-implementation.md)。本项不改变证据、阅读、原答、业务采用或模板。

## 已核缺口和选择

原bin/source-analysis只核class路径位置/数量；target下的旧JAR仍能被SOURCE_ANALYSIS_CLASSPATH选中。Skill要求外部提供classpath，未把同一构建绑定整轮。固定模板的Java分派已通用，不再修改它。

复用正式Maven package和已有启动器，增加一份小构建声明。由构建产出，不由Skill编译框架；禁止按mtime猜最新、复制某次运行脚本或把历史run编号带入启动选择。启动时只读取部署文件和流式摘要，不加载业务历史、不启动Provider。

## 构建产出合同

默认target/source-analysis-runtime.properties；已有隔离构建可用target/ontology-runtime/source-analysis-runtime.properties。它是严格UTF-8 LF的七行key=value数据，不能source/eval，重复/未知/缺字段拒绝。

| 字段 | 内容 |
| --- | --- |
| format | source-analysis-formal-runtime |
| applicationJar | 模块内正式target路径，按完整JAR摘要命名的留存副本 |
| applicationSha256 | 精确JAR字节SHA256 |
| runtimeClasspathFile | 同构建目录的source-analysis-runtime-classpath.txt |
| runtimeClasspathSha256 | 该文件完整原字节SHA256，包括末尾换行 |
| outerTemplateSha256 | JAR内approved-business-view.html的原字节摘要 |
| innerTemplateSha256 | JAR内approved-business-panorama.html的原字节摘要 |

Maven prepare-package按runtime范围导出依赖；package生成JAR后运行JDK-only构建辅助类。核同目录文件、资源与源码资源逐字节相等、单一数据槽，再留存准确JAR并原子更新声明。失败不改原声明。历史javac身份编译保留。声明没有配置、run、业务答案、绝对客户路径或预算。

Ruling：保留内容寻址JAR副本，避免下一次package覆盖正在使用的标准Maven JAR；代价为每个不同构建多留一份约数MB文件，不增加运行JVM或运行框架。旧副本不自动删除。

## 启动与Skill交接

1. SOURCE_ANALYSIS_JAVA_HOME继续明确选择Java17。启动器默认读取模块target声明；SOURCE_ANALYSIS_RUNTIME_DECLARATION可明确选择已支持的另一正式构建目录声明。
2. 核声明路径、字段、JAR/依赖清单摘要；依赖清单完整原字节只读一次，核该快照摘要并从同一快照组装classpath，避免并发package在两次读取间替换；保原classpath目录/单应用根/Maven与JDK依赖白名单。没有声明不回退旧环境classpath；外部SOURCE_ANALYSIS_CLASSPATH若与声明计算值不同，返回2及准确原因。
3. Skill第一条capabilities前读取声明，复制到本次输出作为部署凭据，并设SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256为声明完整原字节摘要。所有阶段、独立Reader和最终导出沿用同一pin。声明变化在下一命令Provider前拒绝，不自动切新构建或悄悄恢复旧进程。
4. 未设置整轮pin的直接单命令仍核当前声明；整轮固定由Skill必须设置的pin提供。复制文件只作凭据，实际启动仍核正式声明。
5. Skill使用每个start/阶段实际返回的运行编号；第二层结束写进程后按原artifact查询导出JSON、coverage、Markdown、HTML。HTML是CLI stdout，固定模板已在JAR，不运行额外页面生成脚本。

历史产物继续由当前Reader按原合同读取；本项不删除旧JAR、旧读法、原答或来源。旧的显式classpath不能再无声明地冒充当前正式启动；开发直接Java接口没有改变。

## 固定构建真实运行的依据

本轮已按同一声明从源码重新采集、首轮及二层真实调用到四项新JVM导出，见[运行清单](../plans/source-to-final-pinned-real-e2e-20261117.md)及[模板/数据核验](../../.workspace/source-to-final-pinned-real-e2e-20261117/audit/final-template-verification.json)。所有CLI使用同一pin，HTML由原artifact入口直接返回；本轮无框架重编译、模板修改或替代页面。二层运行保留FAILED及22条未核范围，固定构建贯通不等于全范围识别通过。

本次配置编码的纠偏不要求改启动器：输出目录须先存在；policy-set到registry仍用原loadPolicies；计划须从typed Store结果经metadataNode和原Codec生成，不能把存储wire或inspect摘要当完整metadata。现有CLI没有独立registry/完整metadata导出命令，这些配置助手作为真实运维步骤单列，不冒称另一个分析器。新模式或配置若仍不能通过现有消费者，留准确差额，不用换JAR或改旧摘要绕开。

## 最小修改和验证

生产接点仅bin/source-analysis、pom.xml及一个JDK-only构建声明辅助类；Skill两处和正式构建说明同步。Presentation/资源/Reader/Provider/预算/业务合同不改。

直接测试先失败再最小实现：准确声明启动、旧JAR覆盖、JAR漂移、依赖清单漂移、声明pin变化、缺声明、未知字段和shell字串不执行；构建正例/资源缺失/错资源/错路径/失败不覆盖/留存JAR保持。

随后用小型隔离模拟Provider，经真实bin/source-analysis完成首轮、普通第二层、正式五文件保存、结束写进程、新JVM查询及指定模板HTML。运行编号来自真实返回；原答及来源与HTML原值池一致。既有普通/历史读取直接测试保留；仅运行直接相关测试，不全仓、不客户构建、不重跑识别。全部实际模型调用为0，模拟派发单列。

验收记录构建身份、每条实际argv/声明pin、模拟原答、五文件、重开和HTML摘要、原受保护结果/来源/预算守恒。模板布局/CSS/节点/点击机制不变，不操作浏览器。
