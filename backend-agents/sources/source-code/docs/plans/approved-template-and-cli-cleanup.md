# 指定模板对接及CLI接线清理实施计划

原T0—T5是已经完成的模板迁入批次，原回执和勾选保留；其中显式classpath的启动说明属于该次历史。当前新运行必须按[正式构建选择](../modules/source-analysis-runtime-selection.md)固定声明/pin，不能照抄旧classpath选择JAR。本轮真实运行后的待实施清理见末节Q1—Q5。

> 实施时使用executing-plans逐门执行。**用户已于2026-11-17明确批准按本计划实施；未批准的扩围仍先讨论。**

**目标：** 原CLI实际导出本次新结果、使用指定页面；清除已证错误的替代显示和当前指导，按真实调用证据处理未串入CLI的旧新执行入口。

**架构：** 原Reader→现有Presentation签名保持；在Presentation内以指定文件两层脱数据资源替换自写整页HTML。新数据仅机械适配。清理不另建执行器、渲染器、预算或恢复框架。

**技术：** 原Java17、Jackson、正式Maven/target构建、现有CLI/Publisher/Reader、仅直接相关JUnit。

**设计：** [指定模板接入](../modules/evidence-ontology/ordinary-reading-export.md)。**台账：** [实际CLI与13组清理项](../reviews/source-to-final-cli-reachability-and-cleanup-20261117.md)。本计划是[原源码端到端计划](source-to-final-real-e2e-implementation.md)后继，不覆盖原运行和历史状态。

## 固定边界

- 不新增项目模型调用，不重新采集，不重跑395/407或本次76首轮/100二轮。
- 不改原JSON、五文件、raw、来源、预算、采用和运行生命周期。
- 不重写模板；仅从用户指定文件提取资源并实施设计W1—W6，不使用另一份同名资源代替。
- 旧Renderer/Import/Completion/class及business-view-v6.html字节保持；不能改SHA或复制旧class放行。
- 保留两条采购采用、四条修复、三对采用、七条事实和全部指定历史原件。
- 本次没运行不等于多余；历史读取和其他已有CLI功能不能误删。
- 代码单元按直接反例失败→最小修改→相关检查通过→同步设计；重型命令串行，不跑全仓测试。
- 不操作用户浏览器，不用离线脚本检查冒充真实鼠标验收。

## 文件修改表

| 范围 | 文件 | 本批职责 |
| --- | --- | --- |
| 页面必改Java | analysis/knowledge/OntologyReviewedCompositionPresentation.java | 同一readingDrivenHtml改为指定资源＋机械映射；删仅供旧内联页使用的格式器，保Markdown共用函数 |
| 页面资源 | resources/.../knowledge/approved-business-view.html与approved-business-panorama.html | 指定原文件外/内层脱数据副本；非新设计 |
| 页面直接测试 | OntologyReadingDrivenPresentationTest、OntologyAllRecordsConfiguredRuntimeTest、OntologyReadingDrivenConfiguredRuntimeTest | 原值、身份、固定模板、缺字段、安全编码和CLI零派发 |
| 当前CLI说明 | adapter/cli/SourceAnalysisCliCapabilities.java、skills/source-analysis/references/ontology-analysis.md | 移除看起来可执行的旧新派发指导，保准确查询/历史能力 |
| 说明测试 | SourceAnalysisCliCapabilitiesTest及已有普通CLI边界测试 | 宣告与实际拒绝边界一致，不启动模型 |
| 旧新执行方法候选 | OntologyConfiguredRuntime、PersistedOntologyRunExecutor、OntologyTaskExecutor、OntologyDiscoveryCoordinator、DefaultBusinessProcessDiscovery、BusinessProcessDiscovery | 仅按C04—C07的逐方法删除资格处理，不预批整类重构/删除 |
| 文档 | 指定模板设计、清理台账、本计划、两层设计下游段、原计划后继索引、当前Skill指导 | 当前事实一致；历史原件不重写 |

路径前缀：Java为src/main/java/org/sourceanalysis/app，资源为src/main/resources/org/sourceanalysis/app；测试为src/test/java/org/sourceanalysis/app对应包。页面只有一个必改Java owner，Reader/Publisher/Store/Factory/Material/Loop不预改；C04—C07是另一批逐方法候选，不能拿清理名义顺带扩大页面任务。

## Review Focus

1. 两层旧JSON/Base64是否彻底离开新输出，CSS/DOM/交互是否偷换。
2. relatedRefs有没有被误当归属/公式角色，缺端点是否被补线。
3. 空类别、身份说明、无记录任务、错误模型意见能否忠实展示。
4. 页码/标题/统计是否仍保留旧395、23条已核等错误断言。
5. 清理是否破坏历史class/resource身份或其他合法CLI功能。

## T0：固定真实证据和删除资格

**输入：** 指定HTML、最终JSON、runs.json、36份命令记录、真实配置、原保护清单/账本、当前源码。

**产出：** 只记录证据的对接基线及逐方法清理清单，不生成另一份展示页面。

- [x] 核指定HTML SHA为44490c…、输入JSON SHA为a97ad65a…；保留源路径与完整摘要。
- [x] 解码原内层，登记两层style、DOM关键结构、事件处理接口及数据槽；逐处登记W1—W6原表达式。
- [x] W3设计选择已于2026-11-17确认：允许仅调整重叠标签坐标；页面布局、CSS、节点位置和点击机制保持。此勾选只记录用户选择，不表示实现或验收通过。
- [x] 实施后验证原关系顺序、标签与命中元素同步平移、点击仍打开同一关系；不得通过换范围、改标签内容或扩大命中遮罩凑通过。
- [x] 核545记录/102对象/91关系、64可画线、27缺端点、16未解析引用、8投影问题和全部NOT_APPLIED。
- [x] 对C04—C07每个方法列生产caller、CLI组合根、历史caller、公开接口、测试、冻结身份；结果为可删/仅关闭新派发/保留历史/待确认，不留“应该没用”的判断。
- [x] 固定新旧正式产物和受保护资源摘要；原最终run、来源与允许差异唯一。

**继续条件：** 原件/数据/资源结构可复验；历史身份不能复现或某个必要修改超出W表时先说明准确断点。页面工作不被独立待确认删除项阻断。

## T1：指定页面的数据对接和直接反例

**消费：** T0准确模板和本次JSON；**生产：** 同一readingDrivenHtml返回的指定页面，不改变其公共签名或Reader分派。

- [x] 在现有PresentationTest先加入反例：当前内联页不具备指定两层结构/静态面；确认它失败，不能拿某个标题存在当命中模板。
- [x] 加入原值测试：同名不同ID不合并、同端点多关系分别显示；relatedRefs不变owners；未分类关系不变业务推进；两答同错也不改端点或采用。
- [x] 分开验证nativeRecords/nativeOpinions原值池与模板显示包装：relations→links仅显示别名；回读545条原值的kind、空/null、顺序、原句不变，不把包装当正式后像。
- [x] 增加无displayRole的中性对象反例：不得落入支持资料/人员资源；在全景、来源范围、返回导航之间切换，“全部联系”仍包含未分类关系。
- [x] 保留历史普通单菜单回执反例：没有完整answer/reason时只显示原结论/摘要和明确缺失，不补造本次两份意见。
- [x] 从唯一原件机械提取两资源，只替换数据槽及W1—W6；保存逐处差异和两层CSS/静态摘要。
- [x] 在Presentation内实现私有资源装载、准确引用索引和机械payload；不添加Renderer类或通用投影框架。
- [x] 先以一组合法非空中性记录、坏/缺引用及恶意文本调用真实Presentation；验证两层JSON解析值与原值一致，iframe UTF-8/Base64不丢中文或引号。
- [x] 再用本次实际JSON消费：全景/目录可访问全部545条，局部范围有准确来源，64边，缺项和意见真实保留；不为测业务正确手写替代答案。
- [x] 只删除确认仅供旧内联HTML使用的辅助函数；Markdown和其他模板消费者仍在的函数保留。

**直接测试名义：** exactApprovedTemplateSurfaceIsPreserved、allNativeRecordsAndOpinionsReachTemplate、missingEndpointsRemainDirectoryOnly、relatedReferencesDoNotBecomeOwners、wrongAgreementNeverChangesBusinessValues、nestedDataEscapesWithoutChangingValues。它们扩展现有测试类，不要求新建测试框架。

**通过条件：** 实际方法返回指定原页面的脱数据复用结果；固定非数据面及原值守恒。原图容器无法承载真实范围时报告具体范围/坐标，不临时写新布局。

## T2：正式CLI导出、新进程重开和守恒

**输入：** T1正式构建、原second-reading.json及原run；**输出：** 原artifact入口的完整stdout及独立导出回执。

- [x] Java17在正式target构建，不使用tmp/workspace class覆盖；核原三class及旧模板SHA。
- [x] 相关测试编译到正式target/test-classes并由同目录Surefire运行。只选上表直接测试；如既有无关测试编译问题复现，保留原错误并沿已批准定向javac/Surefire路径，不修无关模块、不运行全仓套件。
- [x] 结束测试写进程，用新JVM沿下面原命令导出，唯一应用根为本批正式JAR，保持4GiB：

    bin/source-analysis --config /Users/yexiaoguang/Documents/ErpMock/ontology-from-source/.workspace/source-to-final-real-e2e-20261116/second-reading.json artifact --run analysis-run:8251477b4a97a648c1c48e6a229fa1c6cbeabbdbde017ca855ab0cba8356f0e8 --key ONTOLOGY_VIEW_HTML --max-bytes 64000000

- [x] 启动器使用SOURCE_ANALYSIS_JAVA_HOME和SOURCE_ANALYSIS_CLASSPATH；明确正式JAR摘要、原Maven依赖classpath、SOURCE_ANALYSIS_FRONTEND_NODE。只替换应用JAR，不重写冻结配置或原运行。
- [x] 完整stdout保存到.workspace/approved-template-cli-export-20261117/delivery/business-ontology.html；原33-final-html不覆盖。不通过Python/Node制作页面。
- [x] 新回执绑定目录引用/原SHA、新JAR、指定原件/两层静态摘要、W表实际差异、输出SHA/字节、墙钟/RSS和调用增量。
- [x] 核五文件、原答、来源、状态、账本及指定旧保护清单；只允许新增构建、导出、验证回执和新HTML文件。
- [x] 离线核DOM/脚本/引用/几何；注明未实际操作浏览器，不用该检查替代真实鼠标通过。

**通过条件：** 原CLI实际导出指定页面、本次原值守恒、项目Provider/预算事件增量0。原目录引用不等于HTML摘要，不能只报artifact ID。原60.681秒/RSS2,795,757,568B作比较，4GiB堆不自动上调。

正常真实大数据只安排一次独立HTML查询；小型测试JVM另计。失败诊断保留用途，不能用重复恢复大父链探索单个字段。必要时另一进程确认JSON身份须单列用途，不重跑业务阅读。

## T3：撤销替代交付和清理当前指导

**消费：** T2正式结果及C01—C03台账；**产出：** 当前只有一个认可的新结果HTML出口。

- [x] 替代Python目录六文件及其旧回执原位保留，当前设计/Skill/交付索引不再推荐它；不迁其生成器或模板进生产。
- [x] Capabilities删除旧模式“新CHECK／纠正续跑”可执行表述；历史inspect/artifact/reopen单独清楚描述，已拒绝的start不得再宣告能用。
- [x] Skill当前操作段与真实普通两轮CLI一致；旧新派发命令不留在当前可直接照做的示例区。历史准确查阅说明保留。
- [x] 保留普通新入口拒旧模式、无Provider/无新状态的已有反例；补“宣告路径与真实命令门一致”的直接断言。
- [x] 设计、原计划后继和交付索引指向T2实际stdout；旧测量/原件不改，不把原错误显示抹成从未发生。

## T4：有证据的未串入口及设计清理

**消费：** T0方法级资格；**产出：** C04—C11逐项真实处置，不扩技术功能。

- [x] C04只删已被入口关闭、没有保留消费者的纯旧新运行装配；共享历史认证函数不删。
- [x] C05/C06分别处理旧singleton/pair和非scoped use的新派发口；保持当前scoped executeUses及saved读取。无准确删除资格时不整类删，也不新增统一执行器兜底。
- [x] C07只审本体overload/factory，不能连带删除过程CLI仍调用的ProcessDiscoveryRequest路线；公开API兼容未证时列为保留原因，不猜外部无人用。
- [x] C08把自动readRequests调度保持为未接通，不增加调度消费者；旧字段/原答照读。
- [x] C09独立前端操作保持未实现目标，与当前三操作指导分开；本项不实现新的collect-frontend。
- [x] C10 HTTP仅处理占位/能力标注，不新增HTTP服务；C11不恢复新九章生成，保历史render。
- [x] 每个实际代码删除先有“新入口不可用／历史读取仍可用／普通真实消费者保持”的直接反例和正例，再最小实现。未决定的删除项保留准确状态，不借计划勾选冒称清完。

**禁止扩围：** 不删除C12历史认证闭包，不删除C13独立CLI功能，不改Provider、预算Store、采集/证据组织、首轮Schema或二轮问题合同。新的业务错答不在此处扩专用规则。

## T5：最终核验与交付

- [x] 重跑仅受本批改动影响的直接测试；页面改动与方法删除分别给通过/未通过/待确认。
- [x] 设计/台账状态与实际方法和CLI一致：运行未覆盖、没有入口、入口被关闭、历史保留分别标明。
- [x] 保留上次真实端到端的7个run、176份业务新启动及全部结果事实；不把本次导出当新阅读，也不把正确显示当业务全对。
- [x] 交付正式CLI HTML链接、输入/输出摘要、静态模板差异、数据/来源/账本守恒、资源实测及逐项清理清单。

完成定义：指定模板接入、实际CLI导出和可证清理分别通过。候选API若仍有外部/历史依赖未证，明确保留，不宣称全项目死代码已清零。

## 工程量与未承诺事项

能确定的必改面为1个页面Java职责、2份原件提取资源、现有直接测试及当前能力/Skill说明。低层旧方法清理有最多6个已有Java owner候选，实际删除量由T0消费者闭包决定，不预先把它们全算作必改或已可删。

本计划不沿用此前无实测依据的“还要几小时”。页面接入与旧API清理分段验收；实施T0后按真实方法清单、编译和夹具耗时更新工时，不能用文件数或一次运行缺命中编造精确完成时间。

## 本次实施验收结果

**本子计划已完成。** [正式CLI HTML与逐项交付](../reviews/source-to-final-approved-template-delivery-20261117.md)。T0—T5逐项完成对应核查、接线、清理或明确保留处置；C05—C07按兼容证据保留，不表示删掉全部候选。

- 三个直接反例按预期失败，最小实现后33项直接检查通过；Java17正式package通过，历史三class和旧资源摘要保持。
- 原CLI新JVM只读导出exit0，78.687秒，RSS2,389,635,072 B；stdout8,325,229 B，SHA123bf5a2…。
- 两层CSS/布局/节点/点击机制保持，标签仅x155/x402避让；实际脚本离线遍历545条目录和弹窗、64条完整边，27条缺端点仅留目录。
- 6391份指定旧原件、本次785份Store文件和530份预算JSON无漂移；项目模型调用、预占、识别重跑和新业务发布均为0。
- 未操作浏览器；离线DOM不冒充真实鼠标验收。没有关闭父业务计划或改写模型结论。

## 正式启动选择后继

[构建声明与Skill整轮pin](source-analysis-runtime-selection-implementation.md)已完成[模拟验收](../reviews/source-analysis-runtime-selection-delivery-20261117.md)，不再依赖本次单独导出脚本选择JAR。指定模板和原真实HTML保持，不改本计划历史状态。


## 以固定构建真实运行定版的后续清理清单

原T0—T5的已完成/保留决定不变。[固定构建真实运行](source-to-final-pinned-real-e2e-20261117.md)已结束，75份首答、47组双阅读与四项独立导出属实；run仍FAILED，22条未核。以下主线Q1—Q3已有44项直接检查、正式模拟五文件及新JVM通过；新从源码真实验收进行中。不恢复旧运行或旧语义修法。

| 原项 | 当前归属 | 状态 |
| --- | --- | --- |
| Q1 普通引文抄写义务 | 新主设计§4；新计划P1，七owner | VERIFIED_SCOPED（正式零模型门） |
| Q2/Q3 二层紧凑表示及nativeRef表 | 同一个新表示；新主设计§5—§7、新计划P2 | VERIFIED_SCOPED（正式零模型门） |
| Q4 Skill引用/参数/FAILED部分查询 | 原typed Store/metadata/Codec及Reader已实际可用；只做当前说明去重 | EXISTING_PROVED；不新建CLI/转换器 |
| Q5 历史/独立路线保全 | C01—C13原资格保留，新物理删除资格0 | HISTORICAL_READ_ONLY/独立消费者保留 |
| R1 已知未派发的报告粗分类 | 旧charge/marker/request/raw分别记实，新报告需独立兼容门 | 新计划独立条件项；不阻断材料整改 |
| J1 技术入口失败及模型意见 | 有界零模型取证；未知/错答另记，不加业务校验 | 缺证、模型结果和当前范围分别保留 |

**唯一详细设计：** [普通两轮阅读材料合同](../modules/evidence-ontology/ordinary-reading-material-contracts.md)。**唯一后继执行清单：** [生产实施与验收计划](ordinary-reading-material-contracts-implementation.md)。**逐文件状态：** [整改台账](../reviews/ordinary-reading-contract-remediation-ledger.md)。本页不再复制后继算法、测试清单或第二套工时表。

主线静态联合面为九个已有Java＋一份新说明资源；若R1新增生产只读报告，Loop是第十个条件owner。采集、首轮/二层回答Schema、Provider、预算Store、Writer/Reader外层格式及指定模板不预改。新字段/策略已在实际Factory/CLI及新JVM消费；真实识别效果待新运行。实际消费者新增拒绝点先记录最小差额。
