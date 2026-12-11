# 普通两轮阅读材料合同整改：生产实施与验收计划

> 执行者按逐门证据推进；需要时使用superpowers:executing-plans，独立任务可委派，但重型检查串行。用户已批准实施及最后从源码完整真实验收；P0—P3工程门通过，E0真实全链、E1对比及P4交付已完成；质量不退化未通过，详见交付。实际终态与剩余边界见[正式交付](../reviews/ordinary-reading-material-contracts-delivery-20261117.md)；本plan临时progress已在完整移交后精确清理。

**Goal：** 撤掉普通阅读抄写相邻源码的额外义务；第二轮准确复用紧凑材料并保留原地址到记录的对应，正式保存/重开保持来源和历史。工程不保证模型业务全对。

**Architecture：** 沿现有Factory→Context/Executor→Publisher的普通策略分派及Runtime→Composition→Material的双表示链，分别新增一个语义引文策略和一个私有二层输入表示。旧选择精确原行为；原Loop/Store/Reader/五文件/指定模板复用。不是新执行框架。

**Tech stack：** Java17、现有Maven/JUnit/Surefire、规范JSON、原CLI与Skill。正式构建产物，不使用tmp/workspace class覆盖。

**Spec：** [主设计](../modules/evidence-ontology/ordinary-reading-material-contracts.md)；[逐文件/清理台账](../reviews/ordinary-reading-contract-remediation-ledger.md)。归属[原模板/CLI清理计划Q后继](approved-template-and-cli-cleanup.md#以固定构建真实运行定版的后续清理清单)、[固定构建真实运行N4](source-to-final-pinned-real-e2e-20261117.md)。保留原失败、暂停和已完成项，不另计原T0—T5。

## 固定限制与复核重点

- 本计划生产主线最多九个现有Java owner＋一份新普通引文说明资源；精确清单见台账J01—J09/R01。不预改采集、首轮/第二轮回答Schema、Provider、预算、Canonical存储、旧Renderer或页面。
- P0—P3不重跑395/407项、不重新采集、不恢复旧run；最后E0按用户明确选择从源码独立重新采集，生成本次实际范围。模型业务错不加公式、实体、端点、父归属或数量专用校验。
- 旧报告/提示/Schema/原答/SHA/历史额度及已采用结果不改；新选择新身份、新run。二层mode缺字段严格旧行为；新普通首轮start默认新literal策略，旧冻结重开显式按原策略，二者不能混用。
- P0—P3工程验收的真实Provider调用、生产/历史账本新增预占及新业务采用为0。scripted Provider在隔离Store正常reservation/charge，不绕过预算，不冒充真实调用；后继E0从源码完整真实新运行已获本次授权，独立Store/账本，Luna/low/normal、总上限2000（业务1990＋Sol诊断10）、最多6并发，旧余额不改。
- 只跑修改直接覆盖的测试。编译、真实大数据Reader及其他重型操作串行，4GiB堆，不自动扩堆、恢复全背景或缓存祖先大树。

复核只盯五项：①literal/位置/语义有没有被混为一谈；②saved view与full basis有没有跨owner或不完整；③nativeRef是否机械准确且没有按名称配对；④旧身份/缺省是否完全保持；⑤实际出站、保存、新JVM是否同一表示且无自动采用。

P0—P3下列清单保留原验收条款，不因阶段表通过就批量打勾。当前逐条已证范围由§0及`p0-*.json`、`p1-p2-direct-green.json`、`p3-formal-cli-green.json`、`p3-template-and-data.json`、`p3-real-old-jvm-reopen.json`、`p3-historical-conservation.json`逐项支撑；未单列证明的条款不冒充已覆盖，E0/E1/P4继续另行验收。

## 0．当前状态与工作量

当前P0—P3已通过，共44项直接检查；因E0实际消费者暴露campaign漏传，Runtime最小修复另有6项定向检查，原209与新78cde构建均保留，整轮记两段构建。新source719文件及同源官方Maven导出→339入口新采集→SQL→入口证据→40 LOCAL＋36联合→48 READ＋48盲CHECK→正式五文件→30独立查询及31—34四新JVM导出均已实际完成。实际新目录608条，原答/1216意见保真、两层指定模板非数据字节一致、7706旧原件0漂移。模型仍会漏识别，采购一同用途LOCAL旧10条而新全空，不能据工程通过声明无退化。E1三域/五范围具体对比与P4交付均完成，不新增调用。完整[交付](../reviews/ordinary-reading-material-contracts-delivery-20261117.md)区分工程成功和质量未通过。

| 阶段 | 可交付的具体门 | 预计有效人时 | 当前状态 |
| --- | --- | ---: | --- |
| P0 固定原件与实际消费者反例 | 小型真实fixture、旧请求/报告/资源身份、新表示当前拒绝点 | 3—5 | 已通过实际RED及旧输入对照 |
| P1 普通literal策略 | 七owner＋新资源，首轮准备/保存/发布/重核一致 | 6—10 | 已通过指定工程门；真实效果待E0/E1 |
| P2 紧凑表示＋原编号映射 | 三owner联合新选择、实际READ/CHECK请求、旧默认恢复 | 8—13 | 已通过非空B及正式新旧表示保存/重开 |
| P3 正式工程闭环 | scripted CLI→五文件→新JVM→固定模板，旧件守恒及资源实测 | 5—8 | 已通过实际Launcher、五文件、新JVM及固定模板；旧件守恒通过 |
| P4 台账/交付收敛 | 逐项实物、未决/缺证/模型结果分别报告 | 1—2 | 已完成：准确产物/清理/守恒/质量未过门分别交付 |
| **主线合计** | 不含本轮已经做完的设计工作 | **23—38** | 规划区间，不是完工保证 |
| R1报告条件包 | 先定只读兼容边界，再决定是否增加Loop | **另2—4起，消费者新增差额另核** | 不阻断P1/P2；未冻结完整新报告合同 |
| J1技术缺证包 | 仅核三入口现有日志/原件，有cause才设计修复 | **另2—4** | 只读取证，不包含JDT修复或重采 |
| M1原小型效果观察提案 | 两scope各READ＋盲CHECK的原4次提案保留 | 不另算本次调用 | 未单独派发；用户后继批准E0全范围实跑，实际效果由E1报告 |

主线区间依据9个真实owner、现有strict重核接点、两处Runtime准备/重建及原有集成测试，是有效工作量估计，信心中低。P0实际拒绝点出来后再冻结工时；额外owner、格式或资源闭包有证才改估计。旧50–90h属于已经完成的语义移除原批，不是本次剩余量；也不按九个文件简单平均计时。

## P0．冻结直接反例，先证明消费者边界

**输入：** 本次固定构建原件、三锚真实prepared/raw、11行地址样本、22问容量样本、实际冻结规则和正式旧结果。只选这些记录及其必要依赖，不读整份大manifest/全Store。

**文件：** 先只新增直接相关fixture/测试，复用台账§5类；生产不改。设计audit下保原件路径、实际SHA、读取量和推导步骤。

- [ ] 重新`git status --short`并固定JDK/正式JAR/声明，保既存改动；逐消费文件绑定原始字节。
- [ ] 处理E01：比较JSON与旧诊断登记的SHA不等，保存两者，不改旧摘要。三锚直接认证，不把复合报告假定为认证凭据。
- [ ] 用真实Factory/Validator读取旧prepared/raw，完整重算报告等于保存报告；最小抽取也须保所测来源、projection和引用闭包。
- [ ] 将现45个真实quote/错误context作为新策略正例；当前消费者应复现strict失败。额外压缩SQL、跨source、连续删除间隙、空quote均为反例；两个真实重复位置不要求唯一。
- [ ] 用实际Composition/Material证明旧三字段严格拒额外nativeRef；保存准确拒绝。不是手写一个“可能被拒”的替代对象。
- [ ] 以真实两Map恢复22问输入：认证saved view→full basis摘要；原始引用/问题/41证据项/16前置/正文逐值保存。确认guide应按实际source rule选择。
- [ ] 先测现Provider前完整prompt，保存UTF-16、UTF-8、Schema分开；不能用离线939687写成生产通过。

**通过：** 每项有实际反例和可恢复输入；未证假设独立列清。原件缺失只停相关分支；其他独立Q1/Q23可继续。P0不以某个业务答案正确与否决定工程资格。

## P1．新普通引文策略：完整链条一次接通

**精确文件：** 台账J01—J07；新增R01。没有首轮回答Schema变更。

**输入→输出：** 同一原prepared/raw，在新请求中选择`ontology-reading-driven-literal-evidence-validation`→新的基础validation、真实新指纹；旧策略仍原报告。

- [ ] 先加失败测试：原句存在、context为解释文字，literal新策略应通过；旧策略仍失败。重复literal允许，位置歧义照存。
- [ ] Validator仅在新策略内沿声明source/projection核quote连续出现≥1；不改公共strict helper，不检查业务充分性。
- [ ] Factory注册新普通策略及资源选择，与原普通Schema准确配对；新说明资源保原通用输出要求并澄清literal义务，实际进入请求和prompt bundle，旧资源SHA不变。
- [ ] Runtime新普通prepareScoped默认选新literal；保存重建overload显式消费旧冻结策略。测试新CLI start实际使用新规则，旧请求不套新默认，禁止只注册未派发的新policy。
- [ ] Capability、ExecutionContext、Executor的prepare/execute/reopen、Publisher及Runtime的配置冻结/核对共用同一策略判断。禁止只放行某一次execute而重开回到旧规则。
- [ ] 实际请求捕获验证四类用途的策略/Schema/读法；基础结构非法、假引用/错来源和正确兄弟分别处置；未声明证据不补造。
- [ ] 用真实raw测试上下文原值完全不改、原严格报告精确重现、新请求身份不同；新literal通过不自动改变整记录状态/旧准入/采用。

**相关测试：** `OntologyReadingDrivenValidationTest`、`OntologyReadingDrivenRequestTest`、`OntologyReadingDrivenRoutingTest`及实际受影响的保存/发布方法。每完成一段最小修改便检查这段，不先写完全部再跑。

**通过：** Factory→Context/Executor→Publisher→旧/新认证都消费新选择；新规则没有重新加入任何业务语义判定。

## P2．一套新二层输入，合并紧凑材料和地址映射

**精确文件：** J07 Runtime、J08 Composition、J09 Material。Factory/Projection恢复器及现成guide调用复用，不预改Projection、Loop、Reader或Presentation。

**新私有选择：** `ordinaryInputRepresentation=saved-model-with-native-record-refs`；仅ALL_MODEL_RECORDS＋普通只读合同＋READ_CHECK_ONLY路线。缺字段原行为，null/未知值/错路线拒绝。

**具体接口：** Composition的prepare/open增加末尾表示选择的重载，旧入口传null保旧语义；Material同包重载分开接full basis、outbound modelEvidence、mode和既有authority。精确签名按现有六参接口扩展，见[审计接口建议](../../.workspace/ordinary-reading-contract-design-20261117/second-material-audit.md)，不新建公共“已认证=true”对象或新框架。

- [ ] 反例先覆盖当前Material严格三字段、缺guide/错误projection/换task/篡改nativeRef/valueSHA及两Map不对应。
- [ ] Runtime两层plan白名单、标准化plan及首次准备/重建传相同选择；mode进scope/task/goal.sourceMap及现有goalsSha。缺省旧任务ID、输入/资源/输出完全不变。
- [ ] Composition按原capture、source rule和既有restore入口认证两个表示，按准确owner取用；不可让调用者传的compact JSON自己证明自己。
- [ ] records行沿原序并列原nativeRef；不复制value或重排，不按名称配对；新四字段严格、旧三字段严格。
- [ ] Material在内部首次`prepareScopedLive`**之前**取得mode/authority，用basis做源码定位/菜单权限，modelEvidence做outbound；不能拿compact数据给要求full arrays的定位逻辑。
- [ ] 按准确原rule选择compact及shared-prior guide；在新mode机械声明其输入根为/evidenceMaterial，仅解释材料，外层records/nativeRef不解码，二层回答taskRef仍由原固定Schema决定。新资源集进入现有promptResourceBundleSha256，实际声明/systemInstructions进入请求指纹；旧资源不改。未压缩源保原材料；未知规则准确拒绝，不盲fallback。
- [ ] shared-prior真实出站按/evidenceMaterial内部referencePaths/evidencePaths核准原指向，外层同名字段/完整taskRef与当前READ/CHECK回答Schema保持；不能只验有guide文字。
- [ ] 捕获实际READ和blind CHECK：record/value/conditions/用途/页面/HTTP/调用实参/连接/前置/候选状态逐值核验；CHECK没有READ答复。guide、context及mapping分别计字节。
- [ ] 四类任务及三种现有源投影规则分别检查合法正例和错误隔离，不只测那个容量样本。不同task同名实体、同端点多角色、多入口、多关联、保存/查询不同条件均可原样传递，不判断哪个业务含义更正确。
- [ ] 11行/22问真实样本走实际Request/Refiner构造和硬容量门，记录最终prompt；不要求恰等离线数字，任何身份/元数据增量单列。

**相关测试：** `OntologyReadingDrivenInputRestorationTest`、`OntologyReadingDrivenClaimReviewTest`、`OntologyReadingDrivenInitialClaimTest`、`OntologyAllRecordsConfiguredRuntimeTest`选定方法。模拟两个同错意见仍可保存NOT_APPLIED，不得强制“订单应指订单”。

**通过：** 实际请求信息守恒、原编号可机械回到原value、容量样本真实门通过；旧分派及实际保存恢复同输入。不用Luna回答正确来代替上述门。

## P3．正式保存、独立重开、资源与保护结果

**输入：** P1/P2新正式构建、隔离小型场景、原真实旧结果及保护清单。

- [ ] 使用原构建流程生成正式Java17产物及新声明；Launcher pin检验实际加载该JAR，无临时class覆盖。重型构建/测试不并发。
- [ ] 隔离scripted Provider经正式CLI首轮LOCAL/联合保存、Handoff、普通二层READ/盲CHECK及五文件发布。任何远端派发即失败，不把预置答复说成新Luna。
- [ ] 包含合法非空、坏引用独立兄弟、两答同错、分歧、共同未知、真实缺答/容量等场景；保持原值/缺答/NOT_APPLIED，禁止CORRECT或新采用。
- [ ] 结束写进程，新JVM从准确run及plan重建新材料/映射/资源，认证原capture/raw/源/回答和五文件；第二次保存恢复新增模型调用0。
- [ ] 错mode/原答/task/source/basis/model/nativeRef/guide、缺raw、混新旧选择及文件漂移在相应认证门拒绝；不能信已保存verified标签。
- [ ] 真实旧结果单独新JVM重开，核四修复、三对采用、七事实、两采购有限采用、未证基数及全部来源/原答/历史。7706清单按准确原索引核对，不改golden；若当前实物不匹配报告准确项。
- [ ] 正式`artifact`导出JSON/coverage/Markdown/指定模板HTML；固定资源与业务值检查，原页面布局/CSS/节点/交互不动，不开浏览器，不用Python造页。
- [ ] P1/P2生产与重开门通过后，Skill的新整轮ALL计划模板显式加入新ordinaryInputRepresentation，并用实际CLI加载/冻结消费；旧计划缺字段仍重开旧表示。不写死运行编号，不用只注册未使用模式宣称新整轮已自动使用。
- [ ] 记录新旧同输入读取量、恢复次数、正文/全树副本、实际出站字节、墙钟/CPU/GC/峰值RSS。没有同条件基线时只给实测，不给下降百分比。4GiB不通过先定位副本，不加堆或减少核源。

**正常真实大数据操作上限提案：** 两个只读Java进程：①原旧正式结果独立认证/JSON及保护核对；②新规则下对所选真实11/22样本构造/验证实际出站（禁止远端Provider）。小型隔离正式发布和其新JVM另计，但有界，不按记录启动大进程。若四出口必须额外CLI进程，先列用途及预计读取；不以轻量artifact名义暗复开大父链多遍。

**通过：** 新件正式工程闭环、旧件严格重开及真实保护清单分别有实物。HTML仅忠实导出，不能充当业务正确性验收。

## P4．交付、清理与停在哪一层

- [ ] 台账J01—J09/R01每项写真实修改/直接测试/消费者及身份回执，未做项不勾。
- [ ] 保留旧计划状态，只追加本子计划实际门；N4旧失败不回填成功，后继新run另有身份。
- [ ] 原文相邻抄写义务只从新策略移除；历史helper/资源继续可读。确认没有新增第二套二层、公开入口、页面或业务修法。
- [ ] R1/J1/O1/M1分别交付程序差额、技术缺证、范围和模型结果，不能合并写“还没全对”。
- [ ] 把确定设计/实际合同更新到主文档；剩余问题归backlog，临时progress按所属计划收口规则处理，原件不删。

交付必须含：旧新身份矩阵、完整实际请求及Schema、literal/位置报告、准确地址映射、full/model/guide来源证明、正式五文件/新JVM、保护核对、性能/上下文计量、CLI实际导出的固定模板HTML。分别报告工程、来源守恒、实际资源及模型语义，后者未测就写未测。

## 独立条件包：R1报告、J1缺证、M1效果

### R1：不改旧canonical报告的事实分类优先

1. 零模型使用原started/outcome/raw/finished及指纹验证已知Provider前容量拒绝。现有Refiner已terminal持久化，不修改Store/预算。
2. 先输出只读事实对账：budget charge、local start marker、requestStarted/Ended、真实raw、原报告标签各自保留。只看到false或缺字段不可断言未派发。
3. 若需要生产inspect统一提供此事实，优先在原Loop/Runtime增加独立只读诊断投影，不动report/binding/五文件/旧计数；明确独立语义报告合同及指纹。本项会增加第10个Java owner Loop，不能仍宣称全工程九文件。
4. 首个消费者反例先检查公开输出安全/字段合同；若必须新增公共格式或改Composition正式report算法，先列精确差额并重新冻结范围，不暗塞材料mode。旧重开和未知STARTED保护同时测试。

没有证据就不选择全面执行报告迁移，不退charge、不重试、不重置额度。R1可延期，三项材料整改不等待它。

### J1：只查已有记录，不重跑源码分析

核三入口source版本、准确查询、异常完整cause及采集参数，比较相同源码日志入口的新旧产物。现记录只足以证明JDT_QUERY_FAILED，不能证明内部根因。缺cause时列“缺哪份记录、影响哪个包/任务”，先不改采集。不在本计划估JDT修复时长，也不针对具体Controller加特例。

### M1：新表示有限真实效果观察（后置，不自动启动）

建议两种不同范围：22记录容量样本、含原编号错端点的11行样本；每个一次READ＋一次blind CHECK，共最多4次真实业务启动、Luna/low/正常速度；失败计账，不自动重发。必要时先按实际受影响图调整提案，不重跑全首轮。

派发前重新认证余额、目标历史及明确本次授权；不是设计文档自己发授权。不能复用旧答冒充新读。观察记录事实、出处可查性、未知/分歧及错误，不要求模型全对，不用程序替换答案。若机制级异常，按项目规则交Sol/ultra诊断，先验证诊断合理性，不扩展成语义专用修法。

## 执行命令边界

实施时使用仓库正式Java17构建及既有定向编译/Surefire脚本；先读该批真实脚本/构建声明，不能抄历史classpath覆盖生产。

以下保留原计划的定向测试选择示例；本轮实际执行的是同一正式构建目录内的定向javac/Surefire，共44项，准确选择及结果见`p1-p2-direct-green.json`和`p3-formal-cli-green.json`，不能将示例中的未执行类名算入已通过数量：

```text
mvn -Dtest=OntologyReadingDrivenValidationTest,OntologyReadingDrivenRequestTest,OntologyReadingDrivenRoutingTest surefire:test
mvn -Dtest=OntologyReadingDrivenInputRestorationTest,OntologyReadingDrivenClaimReviewTest,OntologyReadingDrivenInitialClaimTest surefire:test
mvn -Dtest=OntologyReadingDrivenConfiguredRuntimeTest,OntologyAllRecordsConfiguredRuntimeTest surefire:test
```

Surefire前须将实际本批测试编译到同一正式target/test-classes；裸surefire不证明源码已编译。若全测试编译触发已知无关JDT错误，保原错误并沿既有有界javac路径，只编译本批直接测试；不改无关测试、不运行全套。

正式查询沿原命令，使用本次实际返回run、准确配置及固定构建，不写死11/17运行编号：

```text
bin/source-analysis --config ACTUAL_CONFIG inspect --run ACTUAL_RUN --target ontology-refinement --refinement-plan ACTUAL_PLAN --format json
bin/source-analysis --config ACTUAL_CONFIG artifact --run ACTUAL_RUN --key ONTOLOGY_CATALOG --max-bytes ACTUAL_LIMIT
bin/source-analysis --config ACTUAL_CONFIG artifact --run ACTUAL_RUN --key ONTOLOGY_VIEW_HTML --max-bytes ACTUAL_LIMIT
```

本轮已获实施授权，按门执行，不用文档勾选或预计工时替代通过证据。

## 已批准后继：E0从源码真实全链、E1对比，然后P4交付

执行顺序为P0→P1→P2→P3→E0→E1→P4。P4原收口职责最后执行，原N4失败及旧run不回填成功；原M1四次小观察保留为原提案，不先重复派发。

- [x] E0新建唯一`.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/`，指定客户目录真实字节重新冻结；独立Store/journal/账本，不复用旧技术产物、前端索引、证据包或答案。新源码与同输入旧源码的目录项/内容对比单独留证。
- [x] P3通过后固定第一段正式Java17声明/JAR，4GiB堆。原声明SHA `bfbcd5aabf6c2d1eb08663b8809dc21c42a97be9e0a4d3c2c8b811246a99e1a1`与原件保留。实际原JAR在child6准备时丢失campaign，用户已批准最小修复后的第二段固定构建：新声明SHA `67cc1d5696c1e22d59bc0eeba72f40fbda6b8c31766228391cd4e996ed5075bd`、JAR `78cde12b…`。本次是两段构建验收，不再声称整轮单JAR；新旧1870条目仅Runtime.class不同，其他资源与模板相同。
- [x] 新Maven官方依赖/有效POM导出→collect-code→analyze-persistence→assemble-materials→新LOCAL/联合阅读→Reader生成二层范围→READ/盲CHECK→正式保存。任务数由新材料生成，不预填395/407。
- [x] Luna/low/正常速度、最多6并发，新批总上限2000含失败；业务1990＋Sol/ultra诊断10，不因业务错答自动重发。未知STARTED不重发，旧目标历史不重置。
- [x] 写进程结束，新JVM核来源、raw及五文件，artifact导出JSON/coverage/Markdown/指定模板HTML。不改页面、不通过浏览器判断业务、不另造HTML。
- [x] E1全量核原答→首轮→二轮→最终JSON；采购/财务/库存、已知错端点及容量样本按页面/请求/HTTP/有序实参/物理范围配对，分保留、有据改进、新错、未知、不可比。
- [x] 旧正确主张在同范围新答被直接反转才叫回退；旧空答对应新错答不是旧正确答案退化。确认主干回退不得宣称无严重退化，不加专用语义规则修模型能力。
- [x] 本次策略/资源/表示均有实际CLI消费证据；对照C01—C13核caller/历史读取/public接口/测试/冻结闭包，列保留、确认多余、未证。一次未调用不等于可删。

### E0实际预算接续：六个物理槽位及用户批准的两段构建

初批LOCAL40份已FINISHED且全部真实返回；旧联合18只QUEUED、未派发。自动审批拒绝19的依据成立：旧cohort limits登记8，虽然冻结执行池为6，超时进程终态未知时仍可能多准入，不能将池6宣称为无条件物理6。准确代码与冻结证明见新root的`operational/dispatch-concurrency-authorization-proof.md`；没有修改原limits或重试被拒动作。

沿当前固定JAR已有`readingCampaign`与`bindAuthorizedReadingCampaign`完成：认证父段完整snapshot及inFlight=0，父段新增精确seal，子段登记未用1950次、maxConcurrency=6。父40＋子1950仍为原1990业务上限，另10诊断预留不动；旧limits/events/原答保持，未知STARTED不释放或重发。只生成配置，正式Runtime start负责完整来源/范围认证及封段建子，助手不能自行修改账本。

直接下游已核：`CurrentRecordPublicationStore.readingMetadata()`要求first/joint完整预算相等；父8的LOCAL与子6的新joint不能混用。因此当时不先消耗36次joint再撞该门，不修改预算全等算法。原单构建方案后来被20真实prepare证伪，见下方失败及明确批准的构建例外。实际选择是：保留初批40及旧18作历史，在同一个6槽子段重新执行40 LOCAL，然后36联合与全部二层；该40次重复明确计入原1990，不扩大业务成员，不把已成功的初批伪称失败，不因后续答案好坏选择批次。第二层只选新的同cohort两个检查点，所有旧结果仍可追溯。新配置/运行编号另存，原配置/旧运行原样保留。

原静态Ruling（随后20实证发现该JAR的normalizer差额，未按此宣称成功）：为保持现有二层严格预算交接和物理并发6，采用现有API收紧预算并重读本批40 LOCAL，而不扩大生产代码或改旧预算。代价是新增40次已授权调用及对应运行时间；首批实测40 LOCAL执行661.42秒，仅作已测参照，不能保证重复耗时。此选择不是模型语义返工，不得借此追加提示词、纠正机制或新业务范围。

按门记录：①只读认证父snapshot/原件摘要；②正式新start验证完整scope、父seal及子6；③在实际派发前回核父旧字节及总额；④新LOCAL与joint完整预算相同才进入二层；⑤新JVM重开再次核整个父子链。没有合法前置时不启动模型。未使用的旧18保持QUEUED并明确标识被后继替代，不伪造执行或状态转换。

**实际门未通过，不能按上段静态推导宣称可行：** 20正式准备101.76秒后CONFIGURATION_INVALID，后继模型启动0；单次私有栈探针92.84秒复现`validateFrozenSourceBoundFirstLayerValidation:14116`。父8已封段、40次历史保持；子1950/6已建立且0 starts。准确差额见[主设计第13节](../modules/evidence-ontology/ordinary-reading-material-contracts.md#13真实消费者暴露的授权字段交接差额)：normalizer把合法campaign的复制错误地绑在前端依赖声明上，造成冻结内外不一致。先准备这个确定性、单Runtime的最小修复与直接检查，不再重试旧JAR或消费Luna。

当前新增验收门：①normalizer无前端声明/有合法campaign的直接RED及旧分支守恒；②只移复制位置，定向检查GREEN；③在独立正式构建目录产出候选，不覆盖原声明/JAR；④候选以实际同材料零模型准备通过、旧LOCAL一条独立重开、全部原答/预算文件摘要守恒（不把单条读取声称为全部原答Reader重开）；⑤明确处理“原整轮单构建”与必要新JAR的边界，再启用候选。未处理构建约束前不进行真实派发。仍不改采集、首轮Schema、Store、Provider或二层预算合并算法，生产文件总范围仍为原九个owner。

**构建例外已由用户明确批准：** 采用最小新构建续接；原source/技术产物/40答与旧构建保留，后继40 LOCAL及联合/二层使用新固定构建和同一6槽段，调用均扣原2000。整轮报告为两个固定构建阶段，不冒充单JAR。源码修复仍只在已有Runtime移动campaign防御复制位置。旧固定`target/ontology-runtime/`及声明保持，新构建选择已有启动器支持的`target/`，先保存该目录此前声明及其内容寻址JAR，不扩启动器白名单。先前选择`target/ontology-campaign-runtime/`的构建声明被实际白名单拒绝，属于构建目录选择错误，保留失败日志，不当成程序缺功能。曾核的USER完整explicit配置是未实跑的备选，用户已选择本修复路线，不再为此增加并行入口或额外探针。
- [ ] 记录实际prompt/input/Schema计量、读取/恢复次数、wall/CPU/GC/RSS，不把输入少字节当内存实测，无真值集不报总体准确率。

E0组织1—2有效小时、采集及模型运行另计；E1对比2—4小时。连同原主线规划26—44有效小时，P0后按实际拒绝点更新，不是完工承诺。真实范围/预算或九文件以外差额集中说明，独立任务继续，不暗扩范围。


### 本批执行终态与验收结论

- **执行完毕：** P0—P3、E0、E1和P4均已按实际门取证；33份命令结果、原失败/拒绝/未执行运行保持。准确产物、typed前置、两段固定构建、212总启动/172当前链、608原值/1216意见及四新JVM见[最终交付](../reviews/ordinary-reading-material-contracts-delivery-20261117.md)。
- **工程与守恒通过：** 96份二层真实原答、608记录双意见完整保存；无未知在途；新JVM重开/固定模板导出通过；7706旧原件及父122预算文件0漂移。
- **质量门未通过：** 不能确认无严重退化；采购同用途LOCAL10→0、库存局部实体/关系漏识别均有实际输入及原答见证。未强制修成预定答案、未重发模型、未新增语义校验。共同支持数不是正确率；旧N4失败和其他父业务问题不因本次工程完成关闭。
- **限定未测：** GC及全部底层读取/恢复次数未被本测量器完整采集，相应完整计量条款不打勾、不改验收事实；已有每命令wall/CPU/最大RSS、请求原件字节和审计读取量保留。不为补次要计数重新跑Java或模型。
- **后续范围：** R1粗失败报告、旧JDT内部cause、空任务复审边界、公开/历史兼容、未来严格6槽启动及模型精度见Backlog；非本批自动实施义务。主线代码与本次实跑交付结束，不恢复原暂停业务纠正计划。

第二轮职责偏离的后继工作另归[本体精读与新候选设计](../modules/evidence-ontology/second-reading-precise-identification-design.md)。11月18日获准最小实验已完成，采购0/36、库存21/28条，具体补出/遗漏、模型错误及原件守恒见[实验报告](../reviews/second-reading-discovery-experiment-20261118.md)。允许生成新候选的隔离能力有真实实证；后继[最薄生产计划](second-reading-precise-identification-implementation.md)已获批准并完成迁入/有限复验，见[生产交付](../reviews/second-reading-precise-production-delivery-20261118.md)。正式采购0/0、库存0/32，候选有错误且未采用；工程贯通不等于稳定补全。这里不修改本批旧完成/质量未通过状态，不恢复专用语义纠正，也不授权全量重读。
