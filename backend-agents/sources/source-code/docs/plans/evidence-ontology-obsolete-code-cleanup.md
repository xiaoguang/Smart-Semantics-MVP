# 本体模块过期代码清理计划

> **执行状态：首批已完成（2026-10-25）。** C01—C04共五个薄方法已删除；C01现有测试helper已迁到真实类型化导入。C05—C09保持。定向编译、14项相关检查及冻结摘要核对通过，未重跑395项、未新增业务模型调用。[准确交付与回执](../modules/evidence-ontology/obsolete-code-cleanup-delivery-20261025.md)。

**目标：** 删除已经没有消费者的内部薄包装，保留承担访问边界的测试桥，保住第一层与第二层本体、历史精确执行、全部来源核验和既有结果。

**架构：** 保留技术索引→同源证据→L/R/C/B→第二层归一／补读纠正→正式发布重开→业务图。先核调用、动态资源和冻结摘要，再清局部声明；不借清理重写协议、存储或调度。

**技术栈：** 现有Java17、Jackson、canonical store及JUnit/scripted Provider；不增加解析器、缓存、分析器或新运行框架。

**设计依据：** [两层§11.4—11.5](../modules/evidence-ontology/layered-architecture.md)、[输入§10.5](../modules/evidence-ontology/source-first-input-contract.md)、[验收§10](../modules/evidence-ontology/acceptance.md)、[纠错§7](../modules/evidence-ontology/corrections.md)。[本轮实测](../modules/evidence-ontology/memory-thin-implementation-delivery-20261024.md)拥有实际成功与失败，不把工程通过改写为性能达标。

## 一、已完成的设计合入与固定边界

- [x] 把内部清单所有权、逐行canonical核验、transferTo数组所有权反例、展示不携raw及完整公开Reader的边界写入生产算法。
- [x] 把policy-v2有限子字段锁、同次已核基线及正式采用保护的当前成熟度订正到实验知识和生产导航。
- [x] 把27项检查、全内容守恒、峰值仅降6.6%但准备＋执行耗时增95.2%的结论写入验收；性能问题继续开放。
- [x] 只读核对实际生产／测试调用、动态资源装配和历史版本分派。核对报告保存在`.workspace/ontology-design-cleanup-plan-20261024/{code-audit,resource-audit}.md`。

后续清理遵守：固定395范围，0新增业务模型调用，不重跑395／2314或源码分析；保留53补充、1006原答、全部请求／失败／日志／正式产物。公共Agent五方法、八步骤、默认Activity／Process及用户配置保持；不commit／push／reset，不清其它工作区。正常速度；只运行直接覆盖测试，重型串行。

**清理不等于性能整改。** 删除几个未使用方法不会使324MB背景清单或351MB来源文件消失，也没有证据能解决本轮吞吐回退。本计划不重跑一小时A/B来证明无用别名不存在；真正改变读取／编码时须另做对应保真与性能验证。

## 二、精确位置与处置

行号为2026-10-24当前源码核对锚；实施前重查，不能按旧行号直接删。下列位置均相对本模块。

| 编号 | 文件与符号 | 实际情况／生产替代 | 本轮决定及删除门 |
|---|---|---|---|
| C01 | `analysis/knowledge/OntologyRefinementInput.java`，`importPrivateV2Wire(base, receipt)` | 新复核发现`OntologyRefinementInputTest#invokeImport`通过反射使用旧包装，订正原“无测试调用”判断；生产使用`importPrivateV2` | **已迁测试并删除包装**。helper直接调用`importPrivateV2`及`ImportReceipt`，全部断言／fixture保持；十项导入／重开检查通过。反射迁移的异常包装负例与修正收据保留 |
| C02 | `analysis/knowledge/OntologyDiscoveryResult.java`，`firstRound()`、`pairRound()` | 真实Publisher／Executor使用record组件`firstRoundResults()`、`pairResults()`；两别名不属于受支持公共Agent接口 | **已删除两个别名**；record字段、实际访问方法和旧工作流保存重开保持，直接检查通过 |
| C03 | `analysis/knowledge/OntologyCatalogCodec.java`，`encodeUse(ObjectNode)` | 真实v2 Publisher直接组装payload；该编码便捷入口没有受支持消费者 | **已删除**；`decodeUse`、`recordUseJson`及v1编码／读取保持，真实v2写入／重开检查通过 |
| C04 | `runtime/OntologyRefinementExecutionContext.java`，`zeroTaskEffectiveCatalog()` | 真实Executor使用`baselineEffectiveCatalog`及空overlay；该便捷方法不属于公共Agent接口 | **已删除**；`requiresProvider`、基线核验和实际零任务发布／重开保持，两项相关检查通过 |
| C05 | `analysis/interpretation/ontology/OntologyTaskPlanner.java:118`，`planUses(...)` | 生产已直接调用`OntologyUseTaskPlanner.plan`；4个测试／fixture文件仍用桥 | **本轮保留**；内部Planner类／方法是package-private，artifact包的两个fixture无法直接改调。不能为删桥公开内部类或新增另一座生产桥 |
| C06 | `analysis/knowledge/OntologyRefinementInput.java:904`，`readCanonicalWire`及仅服务它的synthetic辅助链 | 生产未调用，6个知识层测试仍使用；内部依赖private构造／字段校验，不能简单整段剪到测试 | **第二批候选，首批不动**；须先以公开`reopen(ObjectNode)`或typed真实读取建立等价测试fixture，核每个私有helper的所有调用后才迁出。不得删测试或为迁移开放新生产后门 |
| C07 | `OntologyValidationReport.java:34/79`的`canonical`／`canonicalResponse()`；`OntologyResultValidator.java:67`的对应编码 | 未见getter消费者，但属于旧v1验证结果及公开方法，移除涉及构造／验证链 | **先证明后考虑**；确认非持久化／外部合同、不会移除唯一格式核验，才去掉字段、参数和无用编码。首批不动 |
| C08 | `analysis/interpretation/ontology/OntologyResponse.java:15` | 当前Java生产直接引用少，但严格v1合同测试及响应设计明确保留 | **保留**；测试专用不等于过期。需要独立的v1约束等价／迁移设计，不能随清理删DTO和旧合同测试 |
| C09 | `analysis/interpretation/ontology/OntologyUseMaterials.java:41/78`的两项全局hash缓存／getter | 未见Java getter调用，但输入设计声明它们，material fingerprint仍被真实消费者使用 | **暂不动**；先核声明消费者与导出、完整来源身份及实际收益，不能删`materialFingerprint`或来源／组织核验 |

以上`analysis/...`、`runtime/...`都位于`src/main/java/org/sourceanalysis/app/`。C01—C04本次共删除五个方法，不删除模块。兼容判断依据sole public Agent边界、实际消费者和反射检索；不承诺未知外部Java直接调用者兼容。五个候选外层类不在v6/v8显式class摘要名单中，最终实际首先加载的五个受保护类及14份prompt均保持字节。

## 三、必须保留的位置

| 位置 | 为什么必须留 |
|---|---|
| `OntologyConfiguredRuntime:437/2170`的v6／v8／v9／v10／v11精确分派；`PersistedOntologyRunExecutor:191/655/705` | 旧保存的v6仍会准备和执行原请求；新start默认走v8不等于旧producer无用 |
| `OntologyCheckpointReader.reopenSingles/reopenUses`；`OntologyArtifactReader.readV1/readUse/reopenRefined`；`OntologyCatalogCodec.decode/decodeUse` | v1/v2/v3保存结果各有严格读取者，不自动升级或混读 |
| `OntologyPublicationSupport.parseCanonicalJsonl`与`standaloneDocument` | 首轮完整结果和历史路径仍用List／防御复制；M2/M3只省当前校验／展示的装配 |
| `ImmutableBytes.openStream`的FilterInputStream包装；公开完整`OntologyArtifactReader.reopenRefined` | 防止外部write反向修改owned数组；后续纠正仍需全raw。不得以“更简单”恢复原缺陷 |
| `src/main/resources/prompts/evidence-ontology/`根目录四资源、`use-first-v1/`六资源、`refinement-v1/`四资源 | 分别用于旧v6、新v8和二层BUILD／PATCH；还有动态装配、冻结资源摘要及精确复用消费者，不能只搜完整字符串 |
| `OntologySchemaFactory`、`OntologyWireContract`、`PriorReferenceCatalog`、`OntologyUseWireContract`、`OntologyUseResponse` | `OntologyConfiguredRuntime:1402/1953/1979`将部分`.class`字节纳入冻结控制；删无调用重载也会改变历史身份，本轮不动 |
| `CanonicalBusinessProcessPublisher`及默认Process分派 | 仍承担默认业务过程输出；不因存在本体替代路径删掉 |
| `docs/history/`、原实验设计／提示／原答／失败及workspace产物 | 原始证据，不是过时代码；本轮不删除。退役文档短入口也先保留跳转，节省很少，不为清理破坏历史链接 |

当前未证明任何生产prompt／Schema类或整条旧执行分支可以删除。资源退役须有独立的保存版本执行策略；本计划不擅自补一个兼容运行框架。

## 四、实施顺序、输入输出与预计时间

首批已按P0、P1、P4完成；原规划约**1—1.75有效小时**，正常速度开发调用／排队另计；若仅处理C01，核对／定向编译合计约半小时。P2明确保留，P3仅登记，不为凑删除量扩大整改。

### P0：锁定兼容边界与实际消费者（约15—30分钟）

输入：当前设计、上述位置、已有保存／重开测试及冻结控制名单。

- [x] 重查Git状态、C01—C04调用与动态资源装配，记录明确消费者，不读客户源码。
- [x] 列出这些类是否进入class字节控制，冻结实际首先加载的class／prompt摘要，保留所有prompt、wire常量和Schema类。使用既有Java17编译参数；即使源码未改，也要防无关类被重编导致字节漂移。不能保持原控制摘要时保留该项，不改旧配置接受新值。
- [x] C02—C04核内部接口／外部Java约定；未知则记保留，不以仓库内搜不到代替外部证明。C05有已证实访问职责，本批不删。

输出：本计划位置表的最终“删／先迁／留”决定和受影响测试集合。通过标准：每处删除均有范围、替代入口和不影响冻结摘要的证据；未决项留，不阻断其它项。

### P1：删除已证实无消费者的薄声明（约30—45分钟）

输入：P0允许的C01，以及通过公开接口门的C02—C04。

- [x] 仅按下方“实际改动→最小验证”表确认对应基线；C01因发现反射测试消费者，另保留十项现有import/reopen检查；C02—C04按各自受影响路径验证，不扩跑其它测试。
- [x] 仅删具名方法；保留类型、record组件、真实导入、旧codec、完整baseline与原拒绝条件。
- [x] 同组检查再次通过，核源码diff没有Schema／资源／序列化变化，同步设计中的实际方法列表。

输出：五个具名薄声明已删除；C05—C09保留。没有新行为，不新增“方法必须不存在”或计时阈值的镜像测试。

验证按实际改动逐项选，不默认运行一组固定五类测试。显式Java17及已有本地toolchain，重型串行：

| 实际改动 | 最小验证 |
|---|---|
| C01 | 定向编译真实导入消费者；helper改调类型化接口，十个现有import/reopen检查通过，异常拒绝断言不变；不新增方法消失测试 |
| C02 | 编译record与真实Publisher／Executor；`OntologyWorkflowIntegrationTest#executesSingleThenCatalogAndReopensThePersistedOntologyCheckpoints`通过 |
| C03 | `OntologyUsePersistenceP09Test#publishesActualPartialPairResultsAsV2FiveFileCatalogWithoutAcceptance`通过，实际v2写／读保持，v1不改 |
| C04 | `OntologyRefinementConfiguredRuntimeTest#acceptsV2WithNullReviewedSupplementFreezesV10AndReopensHtmlWithoutProvider`和`OntologyRefinementCanonicalStoreTest#publishesV3FiveFileRefinementAndReopensSameGraphFacetsAndBothRawArtifacts`通过 |

例如**仅当C04改变**时，在模块目录运行：

```bash
mvn -o '-Dtest=OntologyRefinementConfiguredRuntimeTest#acceptsV2WithNullReviewedSupplementFreezesV10AndReopensHtmlWithoutProvider,OntologyRefinementCanonicalStoreTest#publishesV3FiveFileRefinementAndReopensSameGraphFacetsAndBothRawArtifacts' test
```

其它项套用表内准确选择器；不得把此示例当每次固定套件。缺离线依赖或无关编译失败如实报告，复用本模块既有定向编译／DirectJupiter入口，不另造构建框架、不跑客户构建、不自动安装依赖。若完整Maven编译使无关冻结Schema类字节变化，不能继续宣称精确兼容；改用已有定向编译只覆盖受影响类，控制仍漂移则停止该删除项。

### P2：保留测试访问桥（本轮不改）

`OntologyUseTaskPlanner`类和`plan`方法均是package-private。`OntologyUseTaskPlannerTest`、`OntologyUseRequestFactoryTest`与它同包，但`OntologyConfiguredEntryTest`、`OntologyP09StorageFixture`在artifact包，不能统一改为直接调用；公共`OntologyUseExecutionPreparation.prepare`还会重新生成materials，并非保留原fixture输入的同签名替代。

因此C05不属于当前可删项。保留`OntologyTaskPlanner.planUses`，生产仍直接走内部Planner；README和输入合同已分别写明生产入口与桥的职责，不把测试访问义务称成死代码。以后只有出现不扩大生产接口、保持原fixture输入与负例的具体测试包调整，才重新评估；本计划不新建测试框架、反射入口或另一座生产桥。

### P3：有证据才扩的后续项（首批不做）

C06须先核private辅助链，再决定是否值得迁出；预估约1—2小时，不允许为此新建通用测试输入框架。C07—C09当前证据不足，仍按原合同保留；若以后确实有消费者差集和收益，再单独列输入／后像／保存验证。SAME、多主体多槽、自动关系卡、完整SQL／算法证明、全局按需库及本轮吞吐回退均不是“删过时代码”能顺手完成的内容。

### P4：首批收口（约15—30分钟，计入上述总估计）

- [x] 对照P0清单核准确删除方法、保持项、资源／class控制和直接检查，保留所有失败。
- [x] 明确本轮没有新业务调用、没有重派395、没有改旧产物／准入；报告工程结果，不宣称重新语义验收。
- [x] 若仅删内部无用声明，不自动重跑正式大链路；若实际触及Reader／Publisher／canonical行为，先缩小任务，再用原件做有界正式保存／新进程重开及全内容守恒。

输出：准确删除／保留位置、直接验证记录和更新设计。性能回退继续原12／21 Backlog，不以代码行数减少关闭它。

## 五、Review Focus与停止条件

- 历史v6准备／执行及v1/v2/v3读取：删旧producer不能悄悄破坏仍被支持的保存版本。
- 冻结类／提示字节：看似无调用的重载也可能改变摘要；P0发现即保留，不重写旧配置接受新值。
- test-only构造链：先迁真实消费者，不删旧负例、不在生产开放替代后门。
- 只读与局部隔离：不能恢复数组暴露、整答丢弃、坏晚行漏核或显示时跳过全文校验。
- 默认Activity／Process和已有业务图：不换路由、不按名称合并，不因折叠／清理丢实体属性、商品／仓库边或关系详情。

停止该删除项而不是整批的情况：调用未核清、公开义务未知、冻结摘要将变、测试必须削弱才能通过、范围需要新协议。不存在证据的项保持原状；不添加兼容猜测或扩大清理来掩盖缺口。

## 六、执行结果及保留边界

首批已完成：四个生产文件只删除五个具名方法及两处专属Javadoc，一个既有测试只改导入helper。完整`src/main`文件摘要对账证明其它生产代码及资源未变；C05—C09、提示／Schema、八步骤和默认Activity／Process不改。

- **直接验证：** 删除前14/14；删除后以隔离Java17定向编译四类及真实importer／Publisher／Executor／配置消费者，14/14通过。未运行全仓套件或客户构建。
- **冻结身份：** 实际最终classpath首先加载的五个受保护class、14份prompt和四组有序v6/v8摘要均与删除前一致；未修改旧配置接受漂移。
- **失败保留：** 初次反射fixture迁移9/10，receipt构造异常被`InvocationTargetException`包装；改为直接类型化调用后原负例通过，没有放松断言。一次开发CLI沙箱初始化失败未进入模型任务；授权正常速度开发调用及全部失败收据保留。
- **复核：** 独立只读复核无代码问题；指出的未执行文档状态已订正。未知、未登记的外部Java调用仍超出文档支持的公共Agent边界。
- **本轮边界：** 0新增业务调用、0重派395／2314、不修改旧原答／提示／Schema／产物，不重新宣称全部业务语义通过，也不测量或宣称内存与耗时提升。原12／21性能问题继续开放。

完整路径、实际选择器、准确命令、源码差异、class/resource核验及交付边界见[交付记录](../modules/evidence-ontology/obsolete-code-cleanup-delivery-20261025.md)。C06测试构造迁移、C07旧验证编码、C09身份缓存等后续项不随本次清理获得删除许可。
