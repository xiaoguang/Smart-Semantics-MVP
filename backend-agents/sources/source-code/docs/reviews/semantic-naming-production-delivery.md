# 语义命名生产实施与验收

## 范围与状态

本轮执行已批准的语义命名计划。复用既有 CLI、执行器、正式 Store、Publisher 和 Reader。原 778 个候选逐项分类，保留原工作树和公开兼容身份。相对本轮初始工作树，97 份原输入文件发生声明内变化，其中 62 份为生产 Java，含两处内部 codec 文件改名。另增加四个契约／能力拥有者和五份策略资源。完整文件处置可逐项追溯。七个工作包已完成本轮范围的实施与验收。外部兼容、旧夹具和业务语义边界在本页单列，未将它们标为通过。

没有重跑 395 项，没有新增真实业务、开发或审阅模型调用。隔离测试中的 scripted Provider 只验证程序合同，不能称为新的 Luna 识别。既有业务审定和准入状态保持。

## 已实施的职责

| 工作包 | 生产改动与实际消费者 | 验证依据 |
| --- | --- | --- |
| 基线与台账 | 原文件和资源摘要、旧件、原答、来源、账本冻结。778 项逐个登记原路径、当前路径、处置及消费者 | [逐文件清单](semantic-naming-execution-checklist.md)，原审计索引保持为基线 |
| 源码与材料 | 源码准备采用具名就绪／排除格式。入口证据采用具名前端请求格式及独立策略。采集、持久化和材料核验引用按实际拥有者命名 | 准备 CLI、新 JVM、真实技术组装到本体 Adapter。旧产品与新产品的准确组合及拒绝反例 |
| 活动与过程 | 两种保存状态 codec 明确职责。活动和过程的准确输出策略独立于来源选择。原来源规则保持 | 活动实际 CLI 零调用采用。过程持久执行器使用隔离 scripted Provider，实际发现结果正式发布后由新 JVM 读取。历史报告独立读取与重渲染 |
| 首轮本体 | 统一引用能力选择。显式具名配置绑定完整页面范围的用途发布。局部、引用、计算、绑定及混合阶段可按原来源规则读写 | CLI 的真实请求捕获、四类正式前置、混合范围到第二层交接、新 JVM 读取、精确复用及稳定共享额度 |
| 第二层本体 | 实时引文替代与已采用引文历史迁移按独立配方认证，使用同一具名生命周期格式 | 实时配方隔离正式发布与新 JVM 完整重建。历史配方使用真实两次已采用原答，正式发布及独立重开 |
| 持久化与切换 | 准确生产者、格式、策略和文件集合注册。Reader 认证原件后选择既有结构。新配置显式启用新 writer | 实际 Canonical Store 安装、错组合拒绝、旧参数读取及新进程重开。旧 wire、Schema 和提示资源保持 |
| CLI／Skill／展示 | 技术查询键按职责命名。CLI 使用已核运行、意图和配方报告阶段。Skill 传递准确运行与产物引用 | 能力和摘要定向检查、真实 artifact 查询、正式 HTML 鼠标点击。没有新增 Agent 压测调用 |

当前直接测试的主批次为核心 40 项、技术拥有者 13 项、混合与额度 4 项、业务发布与执行器 5 项、实时发布集成 1 项。它们包含重叠检查，不相加作为独立测试总数。先前四类用途 CLI、来源准备及入口产品回执另保存在验收目录。

## 正式构建与真实结果

正式 Java17 Maven 构建编译 637 个生产源文件，输出到 `target/ontology-runtime/classes`。启动器仅加载正式产物。两个删除的旧内部 codec 类未残留在该根中。89 份本轮前生产资源与五份冻结实现源文件保持精确摘要。

| 对象 | 运行引用 | 本次验证 |
| --- | --- | --- |
| 原真实历史迁移结果 | `analysis-run:42c605ae832bdbaf4e7a5c938d0676c0b6657f8724fd89495fd62532ad83db42` | inspect 和完整 HTML 导出均与基线一致 |
| 新语义生命周期结果 | `analysis-run:ea3e429bc2ba6ec8fc243863f1ac341d2a241ccb8fbd927dd4effa43268ddb10` | inspect 和完整 HTML 导出均与其基线一致 |

最终验收目录为 `.workspace/semantic-naming-production/final-release-verification`，真实查询和导出均通过正式启动器加载 Java17 构建。`capabilities`、`--help`、`--version` 在此根实际执行，版本命令准确返回 development，未构造发布版标签。

| 正式操作 | 耗时 | 峰值 RSS | 与基线比较 |
| --- | ---: | ---: | --- |
| 旧件 inspect | 1.31 秒 | 85.59 MB | 相等 |
| 语义新件 inspect | 0.96 秒 | 81.85 MB | 相等 |
| 旧件完整 HTML 导出 | 329.46 秒 | 2733.02 MB | 相等 |
| 语义新件完整 HTML 导出 | 326.53 秒 | 2424.67 MB | 相等 |

两个 HTML 均为 5,731,879 字节，SHA256 同为 `4d1c8660da219398df5f894b1d7513c1eedb50cfcf85742a777b40e08d0d8f90`。命名迁移不承担内存优化，这些是观测值，不能推导整体性能改善比例。


## 身份和业务守恒的判断

源码、原答、提示、Schema、出处、历史接受和累计账本按原身份核验。新目录只允许已登记的格式名、配方、产物身份及其依赖摘要变化。业务记录、条件、路径、操作数顺序、历史引文和准入状态逐值比较。

四条修复、三对采用和七条组成事实逐值保持。完整派生视图、HTML 三份数据面板、76 个来源位置、1,692 条成员依据及 67 图保持。1,116 份原件、17 份旧交付收据、3,654 份归档成员及 718 个唯一源码块已核对，共 3,050,064,041 个归档字节。共享账本无增量，新增真实启动为零。源件与新件各自认证，没有伪装为同一个旧收据。

## 已修正的迁移误触与环境区分

机械改名曾误触与方法同名的 Schema 定义键，以及旧入口计数字段。它们已恢复，原 Schema 拥有者源码、旧资源及原公开字段的对照通过。新计数字段仅用于准确的新入口格式。以后按 Java 标识、协议字符串及类字节身份分别核对，不能用一套文本替换处理。

此前四个纠正检查错误来自六份缺失的旧忽略夹具。原件已从保留目录恢复并逐个核摘要，十二项相关检查随后通过。此次两份 Node 页面在两个保留目录中都不存在，不能套用同一恢复结论。已修复、旧策略冲突和真实缺夹具分别记录。

## 明确保留的边界

- 五个旧 P10 夹具在 `REPORT_ONLY` 合同中提交替代记录。原 Schema 正确拒绝，夹具与当前权限冲突仍留待订正。原请求装配器与 Schema 已和本轮前源码归一比较，不开放权限以求测试通过。
- 两项旧 Node 页面上下文测试缺少 `AlphaPage.vue`、`BetaPage.vue` 原始夹具，两个保留目录和 Git 清单均未提供原件。其余十二项 Node 请求、重命名、投影和协议检查通过。没有编造页面补成绿色。
- 外部 Java 客户端与脚本未完整验证。原公开类型和方法保留签名。两个冻结 Schema 拥有者保留七个私有旧名称，外围以职责枚举选择能力。
- 技术中间格式、工具对端、未切换的历史配方、受影响任务和原生纠正继续原精确合同。登记的程序解析回答形状不代表所有历史变体已经切换新写入。
- Skill 使用实际能力和准确引用串联。零模型约束下未追加 Agent 行为压测。过程执行器的 scripted 验证与真实账户模型阅读分开。
- 实际点击还保留了一处基线展示边界。观察关系 `l1` 的查看方向是商品到库存记录，连接字段则是库存记录外键到商品身份。标题仍统一使用“字段引用方向”，尚未按查询视角分开。原数据和旧 HTML 同样如此，本轮不改业务后像，已记入 Backlog。
- 业务结果仍保留原 `WITHHELD` 与 `CONTRACT_INVALID`。本轮的工程与守恒检查不增加业务审阅范围，不证明全仓本体语义已经正确。

## 交付引用

- [生产详细设计](../modules/semantic-naming-design.md)
- [实施计划](../plans/semantic-naming-production-implementation.md)
- [双向审计及当前处置](semantic-naming-bidirectional-audit.md)
- [逐文件执行清单](semantic-naming-execution-checklist.md)
- [内部职责映射](semantic-naming-runtime-identifier-map.md)
- [保留问题](../supplements/evidence-to-ontology-improvement-backlog.md#语义命名验证的保留边界)

- [正式流程导出的语义业务 HTML](../../.workspace/semantic-naming-production/final-release-verification/business-ontology-semantic.html)
- [原格式独立重开导出](../../.workspace/semantic-naming-production/final-release-verification/business-ontology-legacy.html)
- [完整验收与计量回执](../../.workspace/semantic-naming-production/final-acceptance.json)
- [语义 HTML 实际鼠标点击回执](../../.workspace/semantic-naming-production/final-release-browser/semantic/browser-receipt.json)
- [全部来源及原件守恒回执](../../.workspace/semantic-naming-production/conservation-receipt.json)

这些 HTML 来自正式结果读取与导出，未拼接旧图。原始基线、所有请求、原答及失败诊断留在原位置。文档和忽略目录中的核验编排没有进入生产类路径。
