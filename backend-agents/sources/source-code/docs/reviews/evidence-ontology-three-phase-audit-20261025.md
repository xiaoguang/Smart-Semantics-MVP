# 本体生产代码与设计：三阶段审计

本文保留首轮13项审计及当时文档修订范围。后继[第二轮三阶段复审](evidence-ontology-three-phase-reaudit-20261025.md)重新通读代码／设计，增加AUD-14—16并修订整改机制；以下首轮静态结论不是生产已经修复的声明。

## 已修正文档

本轮严格按“代码模型→设计校准→按修订设计反查代码”执行。本体相关83个生产Java文件、53,848行已全文读取；模块顶层103份Markdown已全文核对。共享依赖区分全文与相关方法读取，不宣称通读整个仓库。代码与阅读覆盖、文档原摘要和各阶段冻结凭据在[审计目录](../../.workspace/ontology-three-phase-code-design-audit-20261025/)。

本轮只修改文档。没有修改生产代码、测试、实际Prompt、Schema、配置或历史原答，没有运行测试、构建、395项阅读、源码分析或业务模型。静态发现不等于已复现的运行故障；没有重新审定395项业务语义。

| 文档 | 本次订正 |
|---|---|
| [模块入口](../modules/evidence-ontology/README.md) | 当前审计导航；Schema故障的有限恢复不能等同所有max_output_tokens已解决 |
| [输入合同](../modules/evidence-ontology/source-first-input-contract.md) | P02四种实际准备状态；残余GENERAL_LINK的有限准入；补文参数计数与来源重复缺口 |
| [响应合同](../modules/evidence-ontology/source-first-response-contract.md) | 四kind已接正式执行／保存；残余R与固定配对分开；封闭变体不要求出站oneOf；CallPair和完整算法的实际等级；阶段下标顺序缺陷 |
| [补读采用合同](../modules/evidence-ontology/reviewed-supplement-contract.md)、[纠错边界](../modules/evidence-ontology/corrections.md) | 区分已接有限ADD、当前类别衔接错误和尚未开放SAME的潜在重绑问题 |
| [两层设计](../modules/evidence-ontology/layered-architecture.md)、[知识归集](../modules/evidence-ontology/experiment-design-consolidated.md) | 旧P10同型审定与新二层SAME分开；typed入边并未全面闭合 |
| [提示说明](../modules/evidence-ontology/prompts.md) | 正常速度是执行要求；第一层当前没有显式保证，不改提示资源 |
| [验收](../modules/evidence-ontology/acceptance.md) | 变体检查不要求oneOf；新增待补直接回归，未标成通过 |
| [贯穿例](../modules/evidence-ontology/walkthrough.md)、[Schema历史核对](../modules/evidence-ontology/schema-size-and-contract-audit-20261019.md) | 给旧“最新／当前未修复”表述加准确阶段边界，保留当时数据与失败 |
| [前次核对](../plans/evidence-ontology-code-design-reconciliation.md)、[Backlog](../supplements/evidence-to-ontology-improvement-backlog.md)、[总体设计](../DESIGN.md)、[仓库入口](../../README.md) | 纠正已完成的F01仍写待做的问题；后继索引与原范围分开 |

目标没有降格：多主体逐关系归属、具体类型不泛化、原文连续、正确兄弟保留、同异冲突闭合及正式来源核验仍为要求。旧提示、Schema、实验和发布实物不改写。原25项Backlog的17项有限关闭／8项开放保持；下面AUD编号仅为本次审计定位，不是新增13个原始Backlog项目。

## 代码不匹配矩阵

下列代码均以`src/main/java/org/sourceanalysis/app/`为根；位置由当前工作树核对。**“静态缺陷”表示从真实分支可构造错误，不表示已经证明哪份旧业务结果受损。**

| ID／性质 | 修订设计要求 | 当前实现与实际影响 | 需要修改的位置／最薄方向 |
|---|---|---|---|
| AUD-01 静态缺陷 | 输入§3：准确补齐候选调用正文 | `OntologyEvidenceHydrator:541–557,724–768`先遮掉字符串，再仅以顶层非空白判实参。`find("x")`或`find((id))`可能计为0参数；直接恢复会漏候选，递归恢复还可能选择错误参数数目的候选。仍是候选，不是已确认调用 | 保留原索引和同源限制，修正实参数目观察；不新建解析器，不因词法匹配升级技术确认 |
| AUD-02 静态缺陷 | 输入§3／原12：来源唯一且真实 | Hydrator `merge:705–714`用读取对象字段的`values(methods, "")`判断字符串数组成员，重复上游方法键不能被识别。产生来源台账重复，非业务同异判定 | 对准确字符串成员去重，保顺序及所有不同来源，不删除必要正文 |
| AUD-03 静态缺陷 | 响应§5.3／阶段合同：后续覆盖只能指真正更后阶段 | `OntologyResultValidator:698–731`以完整pointer字符串比较阶段先后。2→10可能误拒、10→2可能误放；现代Schema允许十个以上阶段。影响量记录可审状态，而非模型理解能力 | 在同量、同绑定、同上下文内比较准确数组序号；保留条件和阶段，不推导跨分支必经顺序 |
| AUD-04 静态缺陷 | 补读合同：受支持新增类别能贯通采用、保存和重开 | `OntologyReviewedSupplement:76–77,354–358`允许`links`和顶层`properties`；Overlay `applyAdd:1587–1604`原类追加；`EffectiveCatalog:794–831`不接受这两个根字段，随后typed apply失败。已采用53条量／指标／规则／影响不因此被证明受损 | 统一真实新增类别到有效目录的有限映射和归属；无法支持的形状须在采用前拒绝。不能只放开根字段跳过端点／owner核验 |
| AUD-05 现有机制限制 | README§3.1：允许多个业务主体，每条定义归属明确 | `OntologyUseRequestAssembler.SnapshotIndex.uniqueCurrent`仍要求恰好一个具体CURRENT，两个具体实体也会阻断所依赖R/B。不会因此消失的独立C不能被一起阻断 | 用准确用途／关系槽绑定实体地址，保留多实体原答；不按名称、顺序或中文解释替程序挑选端点 |
| AUD-06 可选接受链保护缺口 | 两层§10.1：已接受DIFFERENT不能被传递SAME绕过 | 旧`OntologyUseCatalogConsumer:774–842`只按同一对检查矛盾，`:672–686`再union。同A/B、同B/C、异A/C可能落入同组。此消费者与新二层SAME入口不同；当前WITHHELD不是已出现该错误的证明 | 在现有有限等价分组上检查所有已接受不同约束及条件；隔离冲突决定，保留原具体定义 |
| AUD-07 未开放能力的启用前缺口 | 纠错§4：真实typed入边全部正确重绑／隔离 | Overlay `rewriteRegisteredReferences:1447起`、`referencesFrom:1715起`和`referenceFailure:1763起`仍针对早期`links`，有效目录实际为`relations`。正式审定仍只准ADD，所以不能说新SAME已损坏当前发布 | 维持SAME／ISOLATE关闭；先以真实relations、嵌套属性、owner及公式入边补齐有限适配和闭包，再讨论开放 |
| AUD-08 来源完整性边界 | 输入／保存合同：来源必须与实际消费记录对应 | `OntologyArtifactReader:550–607`核行形状、值摘要、唯一ref和数量，但没有独立按base／overlay／supplement角色求所需ref闭合。字节完整不等于业务所需映射齐全 | 复用已有角色和引用目录做所需集合差集；合法历史额外来源不能一概拒绝，不重跑分析 |
| AUD-09 范围完整性边界 | README§3.2：每项任务有可核终态及处置分母 | Reader `requireExactScope:1068–1087`核任务属于manifest及已有结果不重复，没有独立要求范围中的每项均有结果或具名缺答。历史无B候选允许缺回答，不能直接把缺答升级成非法 | 在范围处置中明确复用、阻断、NO_LINK、缺答，不伪造回答；补独立分母核对，不能仅凭方法名中的Exact宣称完整 |
| AUD-10 执行要求未统一保证 | 提示说明§1／验收：新增阅读使用正常速度 | `OntologyConfiguredRuntime:1873–1894,2071–2086`第一层serviceTier为null并使用普通providedMaterials；`ProcessCodexSubscriptionCommand:185–190`只有refinement显式default／禁fast。不能据此断言第一层实际使用fast | 明确绑定新增调用的服务模式与执行身份，保留旧null绑定及历史精确复用；不只改UI或提示词 |
| AUD-11 性能未完成 | 两层§11：减少重复物化、保持来源核验 | CLI `prepareV8:1428–1476`先准备全材料／manifest再展开选区；Planner的recipe仍带完整sourceSet；canonical fresh reopen仍读全payload。局部证明复用已存在，但全局树／字节多份驻留仍存在 | 先量化命中路径，再复用已验证的不可变对象／准确引用和既有索引；不要删除fresh来源核验或直接造新存储框架 |
| AUD-12 明确能力边界 | 响应§9及CallPair合同：确认调用／完整算法有真实程序证明 | Validator `1197–1264`自动覆盖固定NOT_VERIFIED，CallPair只派生DIRECT_MAPPER CANDIDATE且statementRef未决；B的确认门拒绝无此证明的完整声明。这是有意不夸大的有限实现，不能靠放宽Validator“修好” | 保持候选边界；若要提高确认等级，必须消费实际同一调用、实参和准确Mapper→statement绑定，再单独证明完整分支 |
| AUD-13 自动业务解释边界 | 两层§10.2／10.4：关系说明含连接、约束、动作和结果 | 历史明确relation card、relationBindings、DOCUMENT_DETAIL可被正式投影；普通新回答的一段字段说明不会自动变成完整结构化关系卡。也不会从权限名推造审批或现金／库存完成 | 复用现有补读／具名采用，仅对真实缺口给固定关系及必要原文；显示空缺边界，不按名称或同owner造边 |

已存在的薄改不重复列为缺失：v2 Step05单次CheckedRead、同材料实例成功原始证明复用、policy-v2对象子锁、稳定记录总三次账本、同次已验证基线传递、JSONL逐行核验、v3展示不携raw、来源版展示及旧版本严格读取均有真实消费者。历史有限测试不能扩写成全395项正确。

## 测试缺口

本轮阅读了现有测试及历史凭据，**没有执行新测试**。完整待补用例在[验收§13](../modules/evidence-ontology/acceptance.md#13-代码先读审计的待补回归)。重点如下：

| 现有测试 | 为什么不足／需要增加的最小证明 |
|---|---|
| `OntologyDirectedHydrationTest` | 覆盖注释里的假调用、字符串里的方法名、数字参数及Mapper恢复；没有证明真调用的字符串字面量／全括号实参计数正确，或同上游来源键去重 |
| `OntologyUseRecordValidationP07Test` | 覆盖同量、绑定、上下文及非法覆盖引用，但缺合法两位数阶段2→10与非法10→2的成对反例 |
| `OntologyReviewedSupplementTest` | 已有量／指标等与旧结果保持用例；缺`links`、独立属性从verify→apply→正式发布→新进程重开的真实形状贯通 |
| `OntologyCatalogConsumerP10Test` | 同型用例中没有重复实际比较对时会提前return，不能用测试名证明矛盾路径已运行；还缺A同B、B同C、A异C的传递反例 |
| `OntologyRefinementOverlayTest` | SAME／ISOLATE主要使用早期links夹具，不能证明实际relations根与全部真实入边已支持；正式门拒绝未开放决定必须继续覆盖 |
| Reader／ConfiguredRuntime相关用例 | 行摘要／数量、来源漂移已有覆盖；仍需合法数量下错误角色ref、范围缺答具名处置、真实准备入口命中及完整业务数组／原答守恒 |
| 两个provided-materials Provider测试 | 正常速度断言覆盖refinement工厂；第一层工厂及其冻结身份还没有同等显式保证 |

以后只运行新增或直接覆盖本次修复的测试，重型验证串行。保留原53条补充、1006份原答和正确兄弟结果；不因Schema或版本变动重跑395项。历史36项读取薄改检查由原交付拥有，本次不重复记为新通过。

## 环境边界

- **核对范围**：当前共享工作树的本体模块及实际依赖，不是整个RAGFlow仓库。上游冻结证据存在，不等于当前checkout所有前端采集命令均已实现。
- **不可改动**：本轮已逐摘要核对1,061份源码／测试／资源／构建保护文件，全部保持原字节且无新增保护文件；历史数据、失败、WITHHELD、模型／服务档位及冻结资源身份保持。用户未批准生产修改。
- **验证层次**：代码接线、测试存在、历史已执行、机械可审、业务语义、正式准入分别报告。没有重新读取全部大产物或审定全部395项；不能证明无泛化、无错配或所有业务关系都正确。
- **Provider容量**：1,048,576是本地Java UTF-16字符门；profile还有UTF-8字节估算和输出余量，真实请求包含Schema／前置。它们都不等于服务端token计数。有限uniqueItems／not等故障修复不证明所有max_output_tokens同因或已修复；本轮无服务调用来验证。
- **性能证据**：上一批真实339入口Reader进程45.570→23.761秒、RSS3.232→2.188GB是局部收益。零任务refinement控制15.62→20.39分钟、RSS9.500→8.951GB未经过该Adapter，不能归因。全局内存／吞吐未解决；累计分配、活堆、RSS与模型输入MB不能混用。新整改收益必须实际测量，不能承诺未经实测的倍数。
- **公共接口**：实际Agent五方法；源码旧“两操作”注释与指导中“七操作”目标词汇不一致。它们不授权新增方法；本轮列为文档／注释边界，不修改AGENTS或Java。
- **运行约束**：本轮零模型、零客户分析、零构建／测试。后续若修代码，只沿原正式执行、Provider、Reader与Publisher，不另建运行框架。

## 建议修复顺序

后续[六步整改设计](../plans/evidence-ontology-audit-remediation-design.md)进一步限定本批范围，仍待审；其中多主体准确端点载体尚不存在，解除唯一CURRENT门须另审合同，不能把本表的目标当作已有实现。

| 顺序 | 范围与最薄改法 | 继续条件 |
|---|---|---|
| 先修有限确定性缺陷 | AUD-01—04：实参数目、来源去重、数值阶段顺序、ADD类别到有效目录衔接；各自先用最小直接反例定位，不混做整套合同重构 | 相关正反例通过；原文、归属、正确兄弟和旧版本保持；ADD必须走正式apply／保存／重开 |
| 再补采用前保护 | AUD-06—09：先拦传递冲突并核真实角色／范围差集；AUD-07维持关闭，只补启用前实际relations入边验证 | 不因计数或名称猜业务；合法历史额外来源、无B／NO_LINK与缺答可区分 |
| 然后处理多主体与速度保证 | AUD-05、10：关系槽准确端点、多实体保留，新增调用明确正常模式；不改写旧绑定 | 不再因两个具体实体而误阻断独立结果，仍拒绝真正歧义；真实Provider参数可捕获但不要求在线业务调用 |
| 单独推进性能 | AUD-11：以现有来源和原答做受影响正式路径分段计量，再减少已证实重复副本／重开 | CLI→改动方法实际命中、完整结果与来源守恒；wall、峰值RSS分别实测。不得拿只改网页或未命中控制组当性能证明 |
| 保留明确后续能力 | AUD-12、13：完整调用／算法证明和自动关系卡不在前四个小修内顺带宣称完成；只对具名真实缺口补读／采用 | 需要业务阅读时另按准确冻结范围和授权预算执行；不换强模型掩盖机制问题，不重跑395项 |

以上是待批准的修改顺序，不是本轮代码实施或新的全量运行承诺。每一步的实施时长和性能收益须根据其最小反例及实际命中基线再估，不沿用过去3—6小时或100小时的全量估算。
