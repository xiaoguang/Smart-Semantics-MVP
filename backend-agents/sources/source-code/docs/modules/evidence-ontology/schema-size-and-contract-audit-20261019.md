# 输出Schema大小与实验一致性核对

当前实施结果：正式生成器已接入根可达闭包与完全相同叶子／复合子树共享，移除not／oneOf等表达。uniqueItems再修正后采购三L Schema为39049／41856／41770B，C38829B；全740实际完整请求最大L422182B／C314073B。输入和提示摘要逐项不变，只有Schema变化。旧候选及旧实验数字在下文保留为历史对照，不能当当前实发。真实Pro已定位LOCAL故障为uniqueItems并修正；正式L、R两变体和C均成功，完整B仍有独立组合失败。压缩和LOCAL修复通过不等于整个服务及业务验收。详见[交付结果](formal-implementation-verification-20261019.md)。

结论：147KB不是维持当前本体识别合同所需的最小表示。约一半来自不属于当前任务的未引用定义，另有约25—27KB来自相同子结构重复展开。离线、不删字段或放宽约束的表示候选已将三个LOCAL压至48—51KB。以下为本页离线审计阶段的原结论：当时只完成检查和候选验证，未修改生产生成器、冻结请求或重新调用业务模型，兼容性故障仍未修复；后继已实施的有限修正以页首及正式交付为准。

后续实施的正式要求由[响应合同§10.12](source-first-response-contract.md#1012-schema精简与pro-provider兼容)拥有；故障定位和容量门由[输入合同§6.1](source-first-input-contract.md#61-max_output_tokens故障定位与容量门)拥有；[验收§8.1](acceptance.md#81-schema与调用故障补充验收)列出补充门。本页是检查证据，不是另一套冲突详细设计或已经执行的实施计划。

## 1. 先纠正比较口径

此前“成功实验12—16KB、正式147KB”必须同时说明任务范围和成功层次。

| 原实验／任务 | 实际Schema B | 范围与实际结论 |
| --- | ---: | --- |
| local-first A | 11802 | 局部主体观察与阅读回应；不是十类完整本体合同；取得原答、局部实体改善 |
| business-first A | 15671 | 局部主体加自由主流程骨架；取得原答，但主流程及完整合同失败 |
| frontend-use LOCAL U6，请购用途 | 12676 | 已要求十类、来源角色、类别处置；Schema合法与具体实体改善，完整合同／业务仍未通过 |
| frontend-use LOCAL U8，入库用途 | 13563 | 同上 |
| frontend-use LOCAL U9，订单用途 | 14458 | 同上 |
| dependency-v4 R-J48／R-J4 | 8901／9007 | 固定实体、来源核对、当前细节；有原答，不代表完整语义通过 |
| dependency-v4 C-SHARED | 44115 | 查询、方法及计算；不能将所有旧任务一概说成12—16KB |
| dependency-v4 B-J48／B-J4 | 11886／11897 | 业务量与分析计算；有原答，完整合同未通过 |

最贴近的比较是旧逐用途LOCAL与新LOCAL，而非只识别主体的A与十类LOCAL。旧LOCAL已识别十类，因此“新合同有十类”不能解释十倍增长。另一方面，旧实验没有完整业务验收成功，也不能证明其所有字段和约束可以原样替代正式合同。

旧实物来自原归档manifest指向的SHA256对象，检查实际文件长度和摘要相等；不是从文字报告反推大小。frontend-use、role-bound-v3、dependency-v4保留了相同三份LOCAL，报告不把复用副本计为新调用。

## 2. 147KB怎样产生

`OntologyUseWireContract.schemaFor`为一种任务选择根字段后，仍无条件运行`installDefinitions`，把四种任务的93个定义都装入。三个LOCAL分别只有60／61个根可达定义；其余32／33个不影响当前任何有效响应，却实际发给Provider。

具体包括不属于LOCAL结果的queryResult、methodResult、call、branch、algorithmCoverage、reference、handoff、business-binding量、correctionRequest等。COMPUTATION也带入entity、ontology、R/B等未引用定义。程序源码共用定义生成方法，不意味着模型每次都必须收到全部定义。

剩余结构中，`value`、`refSlot`、封闭对象、已知／未知／不适用状态和来源编号目录被多次内联。以同一内容改为`$defs`定义并引用，可保留完整required字段、类型、引用范围及未知原因要求，而不重复描述。

此外，通用unknowns/scopeRef引入所有记录类别的引用定义，扩大可达闭包；不能仅看它们可达就认定全部属于当前任务的必要选择。是否进一步按真实任务与前置缩小，须保持当前合法引用集合及消费者行为，作为后续设计核对项，本次没有删减。

## 3. 无职责变化的离线候选

| 实际任务 | 原Schema B | 仅去未引用定义B | 再共享完全相同子结构B | 总减少 |
| --- | ---: | ---: | ---: | ---: |
| 请购LOCAL | 146496 | 72924 | 48348 | 98148B，约67.0% |
| 订单LOCAL | 146961 | 78271 | 51112 | 95849B，约65.2% |
| 入库LOCAL | 146843 | 78153 | 51026 | 95817B，约65.3% |
| 共享COMPUTATION | 164548 | 68132 | 43101 | 121447B，约73.8% |

MB按1000000B。这是生成并保存的候选文件实测大小，不是正式Provider实收。新候选未进入实际请求，不能把它们称为正式减量完成；不能推断其他R/B或全系统Schema最大值。

四份候选没有删除回答字段、改变任务范围或业务义务。对本批无循环、根内本地引用且无ref兄弟约束的Schema，解引用后的Merkle结构摘要与原Schema逐项相等。完整字段、类型、required、枚举、条件、边界和原文证据约束仍在；它们包括原本不兼容的not，因此这不是兼容修复。

同一当前生产`OntologyUseResponse.parse`对请购样本的原版、去未引用版、共享版分别运行12项结构检查（1个中性合法回答＋11个非法变体），三版判定均相同，共36个符合预期的判定。覆盖错任务／kind、额外字段、漏类别、额外来源键、缺原因、非法状态、残缺实体／指标等。它不是新业务语义通过，也不替代正式发送、保存、重开及Pro服务验证。

仅将Schema替换为候选且保持其他可见输入不变的算术推算：请购完整输入0.431053→0.332905MB，订单0.525014→0.429165MB，入库0.526044→0.430227MB，C为0.435141→0.313694MB。**这是离线替换推算，不是正式Factory新版本或模型调用实测。**

## 4. 剩下48—51KB与旧12—14KB有什么区别

有真实纠错依据的新增内容，和重复编码分开判断：

| 内容 | 旧LOCAL | 当前LOCAL | 判断 |
| --- | --- | --- | --- |
| 本体类别 | 十类 | 十类 | 不是增长理由 |
| 基础量 | 10个字段：来源、过滤、聚合、粒度、单位、默认覆盖等 | 29个字段，另分明确量种、角色、SQL／Call引用、阶段、绑定、出口、空值／换算等 | 来自已记录的量／阶段错误；应核每项用途，不直接全删 |
| 属性 | 5个字段，主体与来源表达式等 | 14个字段，含默认、类型、取值范围、读／写条件及明确未知 | 更细职责，不等同于纯字节重复 |
| 引用和证据 | entityRef；sourceRef＋quote | task/category/path类型引用；连续引文及消歧上下文 | 用于历史错引、归属与隔离；不能为缩小任意放开 |
| 未知表示 | 较浅字段和unknowns | 多处Value／RefSlot的已知、未知、不适用分支 | 语义需保留；相同分支结构应共享 |
| 来源／主实体选择 | primaryEntityRefs、sourceRoles | 由实际实体记录派生；sourceObservations及固定来源任务 | 已有实验纠错依据，不能简单还原旧错误通道 |

这些是现设计要求，并未由新Luna原答验证其全部必要性。暂不以“设计写了”证明负担合理；也不以“旧模型能返回”证明旧业务合同已正确。第一优先级是压缩表示并修正Provider不兼容；仍需减少字段时，再逐项提出职责变化、保留的检查以及语义验收依据。

## 5. 谁应当修改，以及验收门

1. **正式生成器需要修改。** 无关定义和重复子结构已由字节核对证明，保留它们没有必要。优先在现有封闭合同工厂中按kind选择、共享已有定义；不创建通用Schema框架。
2. **旧实验保留已验证机制。** 逐用途、固定具体实体、固定比较双方、完整源码及前置、失败隔离继续保留；未通过部分不追认。
3. **压缩不等于兼容。** 原not:{}已被同一Pro服务明确拒绝；仅去未使用定义的72924B版本也实际失败。压缩、兼容和语义三道门分开。
4. **迁移后必须核实际出站Schema。** 保留旧请求／原答；新指纹与保存Schema准确绑定。普通解析、合法／非法引用、后续前置、保存重开都要针对实际新Schema验证；同一小实物通过不能外推全仓。
5. **本次仅检查。** 零新增业务模型／合成模型调用，零生产代码修改，未修改正式合同字段或关闭backlog。P04/P05继续开放，Pro账户登录Provider不变，不引入API key。

## 6. 可复查实物

私有工作目录`.workspace/ontology-use-implementation-20261018/`：

- `schema-representation-audit-v1/report.json`：54个归档Schema记录（含明确标识的复用项）及4份当前Schema的实际字节、摘要、定义统计和候选。
- `schema-representation-audit-v1/<taskRef>/{original-schema,pruned-schema,shared-schema}.json`：原版与两个候选，不覆盖冻结请求。
- `verification/schema-representation-parser-check-v1.json`：当前正式解析器12×3项检查。
- `audit_schema_representation.py`、`ValidateSchemaRepresentationAudit.java`：薄离线核对，复用JSON及现有生产解析器，不是生产新模块。

早期11802／15671B的原报告见[局部定义先行](experiments/local-first-three-stage-20261018/verification.md)与[主业务先行](experiments/business-first-three-stage-20261018/verification.md)。新旧职责的正式边界见[响应合同§10](source-first-response-contract.md#10-封闭响应类型引用与前置快照)；兼容故障见[Pro Provider定位](provider-schema-diagnosis-20261019.md)。
