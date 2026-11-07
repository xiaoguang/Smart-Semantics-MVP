# 原子纠正结果迁入生产：有限交付

## 结论与范围

[六步计划](../plans/evidence-ontology-atomic-repair-production-migration.md)已完成限定迁入。正式v28与两组各自的纠正、独立核对原答，经Java前向重建后，已一次成功发布producer-v29；新JVM重新认证五文件并导出既定v6模板HTML，实际鼠标检查通过。

没有重新阅读395项，没有新增业务、开发、审阅或子代理模型调用，没有手工补业务答案。历史调用仍是3+1+2+2。原两份实验最终catalog及HTML只用于对照，不是生产推导输入；三个正式阶段的JFR均没有读取这两个实验目录。

工程贯通及既有真实审阅结论复现通过。整体准入继续WITHHELD，原批次CONTRACT_INVALID等继承状态没有被改成全业务正确。

## 正式实物

- 正式run：`analysis-run:0d297d2be0835844988035c03ced10d7d0b367f60ee270ed4acdf6ba1416935c`。
- producer：v29；plan-v21/config-v34；scoped input-v3/binding-v2/recipe-v3/view-v2；五文件schema-v2。
- 正式catalog SHA：`38323f3048b58486f508da25edc9e898085c4a1da9c605a54c10cee69238d0d6`。
- HTML：`.workspace/atomic-repair-production-migration-20261103/formal/public/business-ontology-atomic-repair-production-20261103.html`。
- HTML大小：5,687,868B；SHA：`b9e25777615fd4275e619323fde15686676917cc4d3a232742c5e40d9177068b`。
- 验收实物集中于同工作区`formal/`：三个阶段的命令、stdout、stderr、进程回执、JFR、FileRead汇总、守恒回执、冻结输入隔离回执、鼠标回执和截图。

正式模块仍使用原五文件名称。原件仍位于既有正式store，不另建存储框架。

## 程序实际完成的工作

先核正式v28来源、原问题位置及前像、四份实际request/raw/response/started/terminal，再按明确依赖恢复第一组采用结果。后继请求中的14条acceptedRecords逐值对应此前向结果；没有按名称、共表或相同端点猜对应。

第二组按问题内原子陈述、一次独立表决和覆盖缺口消费。既有准确记录只被引用，新动作、条件及边界各自采用。两个错owner额外项继续隔离，不影响已经足够回答原问题的正确复用。旧提示没有作者的部分没有被伪造作者；新的采用依据来自这两组已经发生的真实核对任务。

| 正式结果 | 核对依据 |
| --- | --- |
| 原1条普通关联完整保留，新增3条普通关联 | 第一组实际关系提案及target核对，原字段值与实验正例一致 |
| 15个采用分项 | 首轮10个及后继5个逐条比原始陈述；不是只比数量 |
| 两个有限边界 | 当前库存从首轮issue接受恢复；序列号库存从后继原子接受恢复 |
| 1条旧关联解释补充 | 单独存储并引用原关联，不覆盖原正确关系 |
| 13个原问题有限闭合 | 实际接受项与独立核对的覆盖缺口共同推导 |
| 两条错owner额外陈述隔离 | 保留原值、拒绝决定、具体端点错误及出处 |
| 12条准确旧候选替代回执 | 旧地址、完整旧载荷摘要及出处对应原正式base，原件不删 |

本轮没有新增两个库存的PART_WHOLE事实，也没有写contentParent。独立身份、有限归属、普通关联、查看入口继续分开；有限边界不能推成全生命周期“不组成”。

## 修改位置

严格限定八个已有生产Java owner：

| owner | 本轮职责 |
| --- | --- |
| OntologyRefinementMaterial | 原子纠正/核对PreparedRead、封闭Schema、解析及四份三段提示资源 |
| OntologyRefinementSourceMenu | 已认证物理范围与安全SAX statement菜单；不解释业务 |
| OntologyReviewedComposition | 两种保存pair、原始身份、准确菜单、独立核对、分项采用、替代及历史 |
| OntologyConfiguredRuntime | 同一ADOPT_SAVED_READINGS空任务分支的新版本冻结、执行和查询 |
| OntologyCatalogPublisher | token选择producer及同一五文件正式发布 |
| OntologyArtifactReader | v29独立认证、五文件重算与统一出口 |
| AtomicCanonicalPublicationEngine | producer-v29/五文件v2的精确安装门 |
| OntologyReviewedCompositionPresentation | 正式边界、分项、解释及状态展示，沿用原模板和图数据 |

另新增output-policy-v28，保留旧policy字节；新增两个直接测试类，扩展四个既有直接测试类。Provider、BusinessRefiner、预算Store、公共Agent、八步骤和旧模板未改。三个历史绑定outer的正式class摘要保持。

## 验证事实

最后一轮9个直接测试类共50项检查通过，失败、错误、跳过均为0；完整清单见工作区`direct-checks-receipt.json`。旧合同、source菜单、raw捕获、真实两组重建、受控job、准确前像、错owner隔离、版本入口、五文件安装及三个展示函数均有检查。

新准备器另有封闭根字段及核对proposal摘要检查，额外私有prepared包拒绝；这项未来请求保护只通过scripted Provider验证，不影响本轮已保存原答的消费，不因此重复正式大数据发布。

正式入口为原`bin/source-analysis`：start、execute-step、artifact HTML。最后的artifact在新JVM重新认证并导出，不读取实验最终HTML。JSON/Markdown出口由同一个正式结构及直接测试验证；本轮没有为它们额外启动两个大数据CLI进程。

启动后将交接胶囊移开，execute与fresh仍成功。JFR中start读取该文件1,901,001B，后两阶段读取为0；验收后恢复完全相同的文件供重现检查，不能因此改写当时隔离验收事实。原四修复、三对采用、七组成事实及所有非scoped derivedView逐值不变。业务图数据、60个范围、6个主题及全景共67个图视图的JSON完整保持。

鼠标检查覆盖两个边界、全部15个采用分项、旧关联与补充解释，以及列表SQL的准确代码单元和引文，共21次检查；其中重复打开和展开出处不算新的业务事实。浏览器错误日志为空。原有对象属性可见，原模板及图几何未重做。

1,312项历史保护清单中，仅允许的8个生产源码和4个已有测试源码发生变化，其他1,300项字节保持；另核148项原始输入摘要保持。新测试和资源是本轮明确新增文件。不能把“旧代码允许变化”扩大成“业务原件允许改摘要”。

## 真实性能与失败保留

| 最终正常阶段 | 耗时 | 峰值RSS | JFR累计Java FileRead |
| --- | ---: | ---: | ---: |
| 准备 | 37.09秒 | 1.091GB | 3.705GB |
| 执行及成功发布 | 40.49秒 | 1.353GB | 3.712GB |
| 新JVM重开与HTML | 43.31秒 | 1.486GB | 3.711GB |

单位为十进制，Java17、2G堆、带JFR；不是模型上下文。新私有胶囊只有1.901MB。JFR逐事件流式聚合，DataLoss为0。观察到旧209.55MB catalog等价完整读取4次、76.46MB catalog8次；不能把分块FileRead事件数量当成Reader方法调用数，精确旧链恢复方法计数未埋点。

本轮实际有5个正式数据CLI进程：最终正常3次，加首次未成功发布的准备/执行2次；另有1次256M堆的JDK流式JFR汇总工具。开发编译、JUnit与预览Node服务分别计，不是业务模型启动。

首次执行在发布前被公开安全门拒绝：替代回执携带`originalRecord`私有容器。失败run `475e5f92fb92bcd0b915030494a1b20917ce31da905e4af48edc3a2159e1c2b3`及回执保留。补真实Publisher安全门直接反例后，仅将公开回执改成旧地址/摘要/出处，完整旧值仍从不可变父结果及原答可认证；没有放宽安全门。随后只成功安装一次v29。

首次`time -l`计量被沙箱sysctl限制，未取得RSS；不把它写成程序OOM或零内存。正常阶段改用getrusage。JFR启动前言与实际CLI正文分开保存，公开HTML字节是CLI导出的原文，没有重新拼图或修改业务内容。

## 重要避坑与剩余项

- 首轮实验的14条有效目标也没在原v28发布过；只迁最后一组一定会丢前置。必须前向恢复，不用最终实验catalog补映射。
- 历史文本叶摘要是原始UTF-8，不能用新canonical字符串摘要替换旧约定。该兼容仅限两份历史wire。
- 原始值摘要与程序回取引文后的payload摘要分开。核对菜单和实际proposal也要一致，不能只核一个作者字符串。
- 一个坏额外项不应撤销准确旧复用；事实真实性和问题覆盖不能重复表决。
- 正式发布安全门必须进入真实数据直接测试；元数据小夹具及内部采用函数通过，不能代替Publisher可发布性。
- 旧Reader的上游链认证仍重复读取大载荷。该性能缺口未解决，不以新胶囊变小宣称整体轻量。另需有限已验证绑定与旧链读取方案，不能少验来源换速度。
- scoped失败已有FAILED/exit2，但仍没有当前纠正专属的具名失败原因查询；本轮通过直接反例定位，观测完善留backlog。
- 全仓testCompile仍被无关EntryCodeCollectorTest的既存符号错误阻断。正式生产Maven/Java17编译通过；相关测试定向编译到target/test-classes，再由Surefire运行。没有修改那个技术模块或运行全仓套件。
- 新真实原子阅读自动派发、按问题进一步缩小owner菜单、全局判同、单位/币种比较、完整生命周期与算法证明仍在后续；不因本轮迁入自动关闭。

本轮未启用新的独立审查模型；按用户零新增调用要求，由实施者做单独自审并用直接反例验证。该事实不能写成新的独立模型审阅。
