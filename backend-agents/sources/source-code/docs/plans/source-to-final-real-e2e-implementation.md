# 从源码开始：Skill驱动全部CLI的真实端到端执行清单

状态：COMPLETED_WITH_RECORDED_LIMITATIONS。用户批准的新批次已实际运行并交付，上限2000次物理启动，最多6并发。业务使用Luna/low/正常速度；程序故障诊断使用Sol/ultra。原父计划及全部历史结果、失败和额度不覆盖。

## 输入、边界与完成标准

源码起点为原固定目录`fixed-source-8c30ce7`的当前实际内容，本次重新prepare-source。目录名不证明提交；输出由本次程序核验。所有新产物保存到`.workspace/source-to-final-real-e2e-20261116/`。

不以旧采集、旧前端索引、旧证据或旧答案作为本批输入。已安装工具与依赖缓存可用。旧成果只在最后对照。程序只组织证据、检查基本结构/真实引用/来源并保存；不对公式、实体类别、关系语义作专用裁定，不自动CORRECT或采用。

Skill选择并调用现有CLI，逐项读取输出、传递准确新run。当前collect-code包含前端和Java采集，之后analyze-persistence和assemble-materials；不实施尚未落地的四命令拆分。所有命令、退出码、输出和实测保留。框架Java17、4GiB堆，重型命令串行，不操作浏览器。

## 执行门

- [x] G0 保存工作树、正式JAR、七个接点源码及原保护清单基线，核对实际工具位置；旧Store不写。
- [x] G1 补通用接线：普通材料准确恢复、旧writeBindings义务退出新R、全部模型记录多任务双阅读、完整意见和机械导出；直接反例先失败再最小实现。
- [x] G2 新源码准备与官方Maven导出；独立新Store取得READY结果。新source run为51fba9…，719文件/686文本，问题0；Maven仅执行两项官方导出，退出0。原始命令及实测保留于本批commands。
- [x] G3 新collect-code→analyze-persistence→assemble-materials(entry-evidence)，逐阶段inspect/artifact；新前端与Java/SQL来源完整对应，实际未支持范围单列。
- [x] G4 新LOCAL→联合R/C/B真实Luna阅读，保存全部请求、Schema、raw、来源和状态。任务数由新材料生成，不预填395/407。
- [x] G5 正式Reader读取本批，50组真实READ/盲CHECK、100份回答均完成；545条记录各有两份意见，NOT_APPLIED。
- [x] G6 正式保存后结束写进程，新JVM重开JSON/coverage/Markdown/HTML；原值、理由、来源与账本一致。
- [x] G7 实际新旧例子、全部命令及资源、失败和未执行范围已交付；没有把意见一致当业务全对。

## 最小通用代码接点

- Factory复用现有共享模型表示恢复；Material只在精确普通合同下取消旧字段义务。
- Runtime在现有只读计划增加`ordinaryReviewScope=ALL_MODEL_RECORDS`，由认证目录和实际来源生成选择，无需人填业务编号。
- Composition按ScopePlanner与实际task拥有者组织多个目标，复用现有Loop一次执行并保存；全部意见和理由NOT_APPLIED，单菜单旧格式保持原字节。
- ArtifactReader及现有Presentation增加准确普通目录机械MD/HTML出口，不修改旧Renderer/Import/Completion和模板。
- CLI能力及Skill按实际入口更新，不宣告不存在的独立前端命令。

## 真实运行和失败边界

新根目录内独立账本，全批最多2000次；所有业务、核对、失败启动及必要诊断计入，不能各阶段再获2000。未知STARTED不自动重发，业务答错不作为重试理由。

源码准备、collect-code、持久化、入口证据均使用新返回引用。Maven只导出官方compile classpath和effective POM，不改POM、不运行客户编译/测试/打包。每次派发前核真实出站大小、Schema、身份和额度；超限如实保存，不截正文。先生成可用范围及不可用范围，独立任务可继续。

确定的程序接线故障保留直接反例，诊断和最小设计后修复、只复验受影响阶段；不借故增加业务语义约束。技术不支持、真实缺证和模型误读分别登记。某阶段没有真实运行时，最终明确端到端未完整通过。

## 当前责任与记录

正式依据见[完整交付](../reviews/source-to-final-real-e2e-delivery-20261116.md)；运行产物：`.workspace/source-to-final-real-e2e-20261116/`。临时progress在设计、backlog和交付承接后按AGENTS收口规则移除。本清单不替换暂停的原plan或已完成清理子计划。

## 当前实际状态

G1共44项直接检查通过；两处来源/准备边界修复后，受影响10项再次通过，Reader另19项通过，共63项不同直接检查。当前正式Java17产物为`source-code-analysis-agent-source-to-final-48a17d40a724.jar`，三个历史受摘要绑定外层类保持原字节。模拟测试与真实运行分开记录。

G3已完成新源码、Maven导出、collect-code、持久化和entry-evidence。339个后端入口中336采集、3不可用；40条新前端请求在路径层存在候选匹配，但运行时baseURL未确认，材料保持候选状态，未接旧91条索引。首次JDT沙箱启动失败及精确政策/Node配置准备失败保留，后续使用已核实的本机权限与准确政策身份，不改旧证明。

G4实际完成40个LOCAL和36个联合任务（R16/C17/B3），76次新的Luna/low/default物理启动全部终态成功并发布。LOCAL40份均结构合法；26份有引文匹配问题，不代表26份业务结论已判错。联合完整诊断另见本批metrics。新范围为程序生成的76项，不沿用历史395/407数量。

G5已完成`ALL_MODEL_RECORDS`第二轮；准确checkpoint来自本次run-output，未填业务对象或预期答案。原cohort上限1994保持；业务实际176次、另列9次Sol诊断，共185/2000。50组100份新回答全部完成，545条原记录及1090份意见与原件一致；476条意见一致、69条分歧，回执全为NOT_APPLIED，准入WITHHELD。

G6、G7完成。五个独立JVM查询出口成功，查询前后账本同字节；545个可读入口、全部意见理由及内部链接核对通过。指定旧6391份文件和客户719份文件、86个目录保持。没有自动CORRECT、业务采用或浏览器操作，全部失败原件保留。

### G5必要接点差额：显式LOCAL标头

- [x] 真实完整准备反例：Publisher合法写readingKind=LOCAL，SelectedCanonicalOutcomeReader仅认null，导致第二轮在读答案前拒绝。
- [x] 在现有SelectedCanonicalOutcomeReader接受精确null/LOCAL，其他kind、非文本和有先决项仍拒绝；不改变源文件/回答/发布格式。追加这一职责是确定性接线修复，不扩业务要求。
- [x] 显式LOCAL正例、坏kind/先决项反例及contract-invalid回答保留19项通过；正式48a17d40a724构建、真实全准备、100份新二层回答及重开均通过。

G5标头薄修没有改变首轮原答、刊物或出处；同Store完整准备和后继真实运行已验。3个JDT入口失败、前端运行时host未确认、26份零记录回答未二次出题及模型未决/分歧，均在交付中准确保留。

审查保留边界：若CHECK失败，原READ/raw已保存，但现有Loop未将单侧意见交最终public receipt；pairState仍INCOMPLETE/NOT_APPLIED。本批100份均完成，未触发，已入backlog；R可读但其LOCAL私有前置缺失的恢复边界仍未动态验证。模型错答不自动变成新增语义校验需求。

## 指定模板及CLI清理后继（以下为当时设计阶段，实际交付见后文）

原G0—G7运行、请求、raw、命令、测量和历史状态保留，不覆盖或重新派发。2026-11-17核查确认：G6的HTML来自Presentation内联字段页，未使用用户准确指定的目录与归属核对版；“未改旧模板字节”不等于“已经复用指定页面”。因此该运行不具备指定页面一致性验收，后续Python关系图也不作为补足。

后继为[完整设计](../modules/evidence-ontology/ordinary-reading-export.md)、[实际CLI接线清理台账](../reviews/source-to-final-cli-reachability-and-cleanup-20261117.md)及[实施/验收计划](approved-template-and-cli-cleanup.md)。只适配本批新JSON，沿原artifact正式导出；不重采、不重读、不新发布业务目录、不新增模型调用。

- [ ] 指定原文件两层脱数据资源及W1—W6必要绑定调整通过。
- [ ] 原CLI独立导出、本次545条值/来源/意见及旧成果守恒通过。
- [ ] C01—C03替代展示与当前指导清理。
- [ ] C04—C11逐项按CLI/历史/公开接口证据处置；C12/C13保留。

本节只登记后继设计，没有恢复其他暂停业务修复，也不把一次端到端未选择的功能直接删除。

## 指定模板后继项的实际交付

[指定模板对接及限定清理](approved-template-and-cli-cleanup.md)已完成，见[正式CLI新导出与逐项结果](../reviews/source-to-final-approved-template-delivery-20261117.md)。本次只读原最终目录，模型调用/新业务发布为0；原176次调用、全部模型意见及业务边界不变。本后继完成不覆盖原G0—G7历史状态。

## 正式构建与Skill整轮启动后继

[启动选择实施清单](source-analysis-runtime-selection-implementation.md)已完成，见[实际交付](../reviews/source-analysis-runtime-selection-delivery-20261117.md)：固定正式构建声明与整轮pin，模拟Provider经十条正式CLI命令验证保存/独立重开/既定模板导出。原识别、176次调用及模板交付状态保留，本项不新增真实模型调用或重跑识别。

## 固定构建的新真实端到端验收

[本轮重新采集与两层阅读](source-to-final-pinned-real-e2e-20261117.md)已结束并[正式交付](../reviews/source-to-final-pinned-real-e2e-delivery-20261117.md)：75份新首答、47组完整双阅读，四项新JVM导出及指定模板核验完成；run为FAILED，22条未核。旧运行/交付保留；据本轮实物更新的后继清理归[普通阅读材料合同实施计划](ordinary-reading-material-contracts-implementation.md)，代码尚未实施，不宣称全范围或业务全对。

后继[Java 17 默认构建与全链验收](java17-default-and-full-e2e.md)独立保存从源码重采、本体两轮、Activity 与 Process 的验收。最新本体正式结果和定向候选已重开，Activity 仍有覆盖缺口，Process 的真实发布与重开未通过。
