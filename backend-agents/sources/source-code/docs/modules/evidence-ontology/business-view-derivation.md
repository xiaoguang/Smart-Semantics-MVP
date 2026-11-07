# 从已读候选到业务本体视图：生产详细推导设计
**当前状态：** v24紧凑业务读取已完成有限交付；后继v25当前记录纠正也已完成真实CLI调用、接受、正式发布与独立重开，准确基线及额度见[真实CLI交付](../../reviews/evidence-ontology-current-record-cli-live-20261102.md)。不能再将这条接线标为未贯通。四修复、三采用、四量、23增量/36见证、七图角色、全部来源及WITHHELD保持；第二层仍消费已存语义，不恢复395历史。**父计划尚未完成**：正式构建仍依赖临时class覆盖，有限效果/显示组需先核准确决定，第一层出站减噪和v29摘要尚有缺口。剩余接点、差异白名单及继续门由[父计划剩余整改详细设计](production-closeout-design.md)拥有；[父计划checklist](../../plans/evidence-ontology-current-thin-production-implementation.md#剩余五步执行checklist)是唯一执行清单。以下历史分支门均保留其原版本含义。

## 实施差异与后续生产整改

本节拥有[15项差异处置](../../reviews/evidence-ontology-experiment-production-reconciliation-20261101.md#15项差异的本轮准确处置)的落地边界。实施前11项明确接点、2项条件实施、2项验证先行，不是15个确认业务错误。当前薄链已发布，正式验证以本批回执为准；缺少真实审阅或必要来源的能力保留，不凭版本升级关闭。旧阶段计划仅解释相应版本，不能把已接能力重新列为未实现。

### 紧凑输入的正式接线

新增私有`ontology-refinement-plan-v16`只声明准确的封存交接和既有当前视图两个checkpoint，任务为空，调用者不能附加采用决定。`model-job-execution-config-v28`冻结该计划摘要、请求引用、两输入引用、来源、范围、现有视图及采用计划摘要和`ontology-current-business-view-recipe-v14`，不复制完整历史请求或原答；沿用已有controls合同，prompt bundle摘要可为null，非null值仍需符合SHA-256格式。执行时再次核对准确注册输入与冻结绑定；`PERSISTED_VERIFIED`表示保存的字节及绑定已核，不表示旧算法重新执行。

新producer-v24沿用五文件及current-business-view-v2外层族，catalog保留已核语义投影、原有采用决定和不变的`ontology-semantic-correspondence-resolution-v7`，并以独立兄弟字段承载`ontology-business-readiness-assessment-v1`。状态报告不冒称修改原语义对应规则，原v7展示器继续读原图。准入保持`WITHHELD`，模型执行为零。source-map登记两个输入checkpoint、视图/决定/计划摘要及实际读取计数；原出处按准确引用保存。旧v23严格重放、旧配置及摘要规则不改。本批已完成真实发布、新进程读取及完整继承视图守恒；它仍不是新业务审阅决定。

正式配置CLI先用`start`准备，再对返回的run使用`execute-step`执行；`execute`不是受支持的操作名，会在状态转换之前被拒绝。

当前v24提供已核只读业务视图和状态；机械诊断可经准确原生保存任务投影为非执行草案。它不等于把全部v24未决自动转换为可启动的补读任务、同源菜单或签名policy。旧CorrectionLoop/Policy的子字段保护、正确兄弟和稳定三次额度保持；不能据此声称自动语义修复或自动采用已完成。生成BUILD/PATCH关系和原生REFERENCE必须准确分派，不把LOCAL实体目标改标为关系来绕过原始来源缺口。

正常的非空当前视图路径使用既有canonical store新增的`readVerifiedPublicationBytes`，只接受登记在指定publication中的准确文件名，核收据、目录、策略、字节长度、SHA与符号链接，再在第二次读取中独立核SHA后返回不可变字节；默认实现拒绝且不回落完整reopen。两次读取/校验的字节数分别记录，不冒称一次IO。v11目录在本批实测为76,459,299字节，v23目录为5,281,415字节：所选字节及`ImmutableBytes`的防御副本仍会短暂占用内存，并非常量内存流式读取。v11大catalog用现有Jackson流式读取器跳过首层原记录、旧种子和封存档案树，仅保留受限请求、输出、basis、scope及来源绑定，并按原规范字节核catalog、状态、出处和引用摘要；不构造这些大树，不把此过程称为旧语义重放。旧null当前视图的完整交接路径仅供既有兼容/夹具使用；新的非空v23路径必须经过上述有界读取。测试直接守卫旧reopen不可调用，以大型合成树核摘要和未物化计数，并验证选中文件篡改、符号链接及未选择内容损坏。

附加报告仅按已保存语义记录、原有采用决定和准确ID组织，不按客户名称、类型名或方法名补业务答案。`PERSISTED_RESULT_AVAILABLE`表示已有保存结果，`sourceReadState=NOT_SELECTED`明确本次未取源码；已存的原review、当前面向和出处不被覆盖。写入、反向效果及完整算法缺乏当前有界证明时保持`NOT_EVALUATED`，查询不适用的面向为`NOT_APPLICABLE`；保存的文本或调用者自称的proof均不能产生源码已核或正向效果。当前已投影的action-result可列待评估，不生成新决定；只存在于未选首层原答中的效果仍待准确引用和有界读取，不能说已覆盖。

<a id="current-record-correction"></a>
<a id="当前记录到受保护纠正材料确认后的详细设计未实施"></a>
<a id="当前记录到受保护纠正材料确认后的详细设计实施中未正式贯通"></a>
### 当前记录纠正：已验证接口与保留边界

**本节经反例复审后替换上一版，已完成具名单条子计划的有限工程贯通，并追加通过一条真实CLI纠正验证。** 来源追踪有真实正例，但“找到原收据即可原样复用policy-v4纠正当前值”的推论不成立。真实来源和当前值的有界认证、隔离scripted发送／采用／正式发布及新进程重开已实际通过；后续经用户单独授权，原共享账本的第3轮真实Luna／low／fast回答、具名采用、新JVM正式HTML导出及核心点击也通过。初次工程验收为零业务调用，追加验证为1次，未重新识别395项，详见[真实CLI交付](../../reviews/evidence-ontology-current-record-cli-live-20261102.md)。上一版原字节保存在`.workspace/ontology-current-record-origin-design-20261101/ultra-review/before-manifest.json`登记的位置，保留其为何不可用的依据。

#### 先说明可以做到什么，不能承诺什么

设计目标仍是完整连续流程：**选中当前关系→认证原始来源及历史→形成准确当前编辑前像→准备受保护纠正→核验并局部采用→正式发布、独立重开、更新业务图。** 零模型首门已用真实两轮旧PATCH和57份同源文件认证原生值、完整当前值及公开值；32.13秒、峰值796,745,728字节，使用2GB堆且未恢复395项历史树。这不是新的业务纠正。新派发与采用先经隔离scripted Provider验证，后经单条真实CLI验证；后续新阅读仍须另外具有授权、配方及剩余额度，本例现已3/3，不可再启动。

当前v25写入和读取共用五文件确定性投影：目录、覆盖、准入保留公开内容，日志单独保存完整前像／候选后像／有效后像及纠正绑定，来源映射保存准确引用；不把整份派生视图再复制进日志。Reader必须由正式配置认证器重新核来源、原答和决定，再逐件比较重算内容；保存的“已验证”标记不能代替认证。元数据级直接验证覆盖写入、读取、来源漂移、私有字段与WITHHELD；隔离真实cap的scripted新请求、已有候选采用、正式API发布及独立新JVM随后实际通过。v17选择私有v29，执行从准确持久化父请求取source，不访问已经省略的sourceRequest副本；新请求在补正文前核配方模型／推理档和实际Provider一致，saved采用不依赖当前机器Provider。工程交付最后19项接点检查通过；后续真实CLI验收另有独立原答和收据，不以这些组件测试冒充真实调用。

正式准备现在还覆盖了完整材料装配与私有v29验证：同一真实记录实测29.43秒、峰值1,429,143,552字节（2GB堆），仍为零Provider、零预占。程序从已核旧任务的`frozenTask.scopeTaskRefs`取本次原始阅读范围，分别保留395项发布范围和8项生成任务范围；不能混用二者再用数量拒绝有效来源。原预算的cohort、来源、入口、额度和实际journal继续按现有规则核验，冻结配置只读取必要元数据，不恢复325MB任务图。新的工程策略和44项输出注册表另存，不改两份旧策略或39项旧注册表。上述隔离scripted验证只证明当时当前合同及采用工程；它未占真实第三轮。后续用户授权的真实第三轮另有原答及账本，现为3/3，不混写这两类验收。

有限工程交付见[当前记录纠正验收](../../reviews/evidence-ontology-current-record-correction-delivery-20261102.md)：采用已保存候选并发布34.97秒／1.26GB，新JVM认证及读取41.52秒／1.45GB，均2GB堆、零真实业务模型。工程模拟只改说明并保留明确标记，不进入真实图；实际正式业务HTML重新导出8.10秒／0.85GB，字节与旧交付一致。207原始文档、3654签名归档及原稳定记录／495预算的1007物理文件保持。浏览器初次file协议/监听限制后，已按用户要求用受限127.0.0.1服务完成核心交互实点抽查；不能由此认定全部按钮和全图语义已验。原CLI新请求只需读取已有第一版本体及当前决定、验证一条定向纠正到发布/重开，不从第一层或395项重新开始。

后续真实CLI正例的通用机制是：另存真实具名复核策略，不发送模拟工程问题；输入为准确当前前像及同源代码单元，锁定未授权字段；模型只返回允许叶字段和真实单元键，程序回取出处；独立接受绑定准确原答、前像、后像和来源摘要，采用后再由新进程核验。该正例可见请求0.431090MB、真实原答562B，仅说明字段改变，不增加第二次模型调用。接受声明的检查点应复用已认证收据的metadata表示，不能直接复制策略中的wire表示；语义同一引用不代表两个合同可以混读。原失败及修正输入分别保存。CLI验收同时读取实际run终态和当前纠正收据，不能仅依赖退出0，也不能把继承的全批合同状态当作本次叶字段诊断。

原始生成身份、历史PATCH身份、当前源丰富记录和当前公开投影是不同层次。旧v4以原BUILD为前像；本节直接补后继current-baseline合同，保持原稳定身份/累计账本，不重新解释v4。只读核验是第一道门，不是用“查历史”替换当前纠正目标；不为这道门另造运行或发布框架。

| 上版设计的问题 | 本次实际代码/数据反例 | 本次修订 |
| --- | --- | --- |
| 模型看当前目标，却继续使用原v4前像 | Policy把配方前像固定为原BUILD；Loop的`projectV8EffectivePatch`从`verifiedOriginal.original()`合成；已物化隔离关系会被旧apply拒绝 | v4用于历史；后继策略显式绑定当前前像，不能重复物化旧目标 |
| 历史核验与准备下一轮使用一个READY门 | 真实账本已占两轮，旧策略只有两份配方；prepare会寻找第三份而拒绝，即使第二轮旧答可验证 | 历史验证不要求下一轮；新派发另核nextRound及实际新配方，不能默认签第三轮 |
| 只需证明选中目标一致 | 原门还核任务范围、候选/命名空间唯一性、外部对象与生成对象冲突和实际依赖闭包 | 完整扫描必要认证域的元数据/字节，只驻留所选闭包；未选区的冲突仍拒绝 |
| 按现有源码Reader读必要材料 | 现有`PreparedVerifiedSourceTextReader.reopen`会为全部VERIFIED_TEXT读正文 | 只复用已保存inventory及`PreparedSourceArchive.open`逐准确entry打开；选中投影需薄实现，不能冒称已有 |
| 已应用结果可以再次调用旧apply复用 | 旧apply拒绝重复raw及已物化的隔离项 | 已存在且来源/内容一致时返回保全结果，不追加raw、不再次物化、不消耗额度 |
| SOURCE_REVIEWED意味着修正后整条关系正确 | 本例原sourceReview来自原BUILD审阅，新连接的修改证据单列PROTECTED_CHANGE_EVIDENCE | 分别核原审阅、修改依据、端点采用、候选状态和正式准入，不相互升级 |

#### 实际正例：身份与内容均可定向对应

选中v24关系`current:1524d67e5ac94138efec5ccf2542338de27e12fee5dfbe720dc0db0ae57460f0`，名称“付款明细—最终欠款回写”。例子只是验收数据，名称、ID、方法和付款业务不得进入框架规则。

材料复审找到以下独立链路：

1. 原BUILD任务`fresh-business-record-interpretation-8b252de4`、slot-1、`/byTarget/slot-1/records/links/2`，原始关系因端点未解析隔离。原记录规范摘要`8fb1ca49698c605c68399baeae93ad2846fea314bd0ed8d20e84e18a35054328`；原started/outcome/解码raw与收据匹配。
2. 真实第二轮PATCH按其**原始配方与原BUILD前像**合成。它不是在第一轮后像上继续叠加；第一轮是占用历史，不因编号相邻自动成为第二轮的内容依赖。
3. 新连接的quote只能由该配方登记的sourceUses/block和正文回取。按隔离记录的准确命名空间物化后，与v11选中保护记录逐字段相等；该原生记录摘要`f9bebdc72cbb77a6aa3d3072658f8d9eb57c392498cfc521cacd97ef15bccaf7`。
4. 沿已登记v23→v19→v11引用，找到实际`finance-round2-from`/`finance-round2-to`的APPLY及前像摘要，分别映射到o77/o188；identity决定为DEFER，不得顺便判同。
5. 使用已有ID、原端点保留规则、操作/面向见证与公开字段投影，可复现当前选中记录；v19/v23/v24该条记录一致，规范摘要`48b4aaee255f6102f6a24a2da7ed263370a210a4c04f1c54bc44252ed34d9ad5`，未解释的字段差异为0。

以上五项是v24材料门当时的只读审计复现，不能单独证明新生产入口；后续v25/真实CLI已通过该具名路径。本例原整条候选仍为CANDIDATE、NOT_ADOPTED、SOURCE_REVIEWED、NOT_FORMALLY_ADMITTED；本次说明PATCH被准确接受与整条业务正式准入分别记录，不能用其中一个覆盖其他状态。

v24材料门当时确认两条record-attempt/origin，尚未签发第三轮配方；这不是当前剩余额度。后续真实CLI已经独立核完整历史、使用原共享池第三轮并保存配方/原答/终态，现累计3/3；历史回执不回写。本例当初调查的是LOCAL实体，但纠正目标是槽内生成的links关系；两种身份分别保存。

公开投影已丢弃部分quote、operationScope及私有来源，不能反向构造原生前像。此次已证明可从真实原件正向复现它，后续程序必须走正向见证；任何无法解释的差异都停止该条，不按名字补映射。

#### 三条路径分开，避免为了回归而再调用模型

| 路径 | 必需条件 | 是否占用新次数 | 验证边界 |
| --- | --- | --- | --- |
| 认证已发生PATCH | 原始请求/Schema/配方、原前像、当时来源、终态、该轮origin及必要历史前缀一致 | 否；不创建账本、预占、started或outcome | 真实旧答首个验收，不代表当前纠正已跑通 |
| 新增当前记录纠正 | 上述来源之外，还要当前源丰富前像/修改权限、后继合同、最新完整历史、准确下一轮配方和联合预占 | 是；仍归原稳定身份和原共享池 | 本节给连续设计；先scripted验证，本次设计工作不启动 |
| 采用业务变化 | 经核候选、准确接受决定、当前前像未漂移、实际依赖/状态/出处闭合 | 本身不调用模型 | 新候选保存与业务采用分开，不自动提升准入 |

历史验证不得调用`beginForV8ProtectedOriginal`或旧Runtime的新启动分支来“复用”：它们寻找下一轮配方并检查当前仍等于旧前像。应复用`authenticateV8HistoricalExecution`、`verifyV8EffectivePatch`和`projectV8EffectivePatch`中适用的纯核验规则，单独提供不预占、不派发、不apply的受限接点；不能复制整个Loop或伪造可派发Batch。

#### 接口一：选中一条当前记录，建立来源候选

包内`selectCurrentRecord`输入：准确当前publication、类别/ID、预期当前公开摘要。允许沿publication中登记的引用发现前驱；私有旧策略只能由已绑定冻结配置或原发布关系取得，不能靠文件名前缀搜索作为来源证明。

以下`selectCurrentRecord`/`SelectedRecordOriginFacts`是职责描述名，不是对现有Java API名称的承诺。该职责现由`OntologyCurrentRecordAuthentication`、`OntologyCurrentRecordTarget`及受核上下文承担；实际接点以生产类为准，不再实施同名平行接口。选中事实只含以下事实/缺项，不含可执行授权：

- 当前公开记录的准确引用/摘要；对应原生保护记录的独立引用/摘要；两者不能共用一个preimage字段。
- 原始生成checkpoint、task、slot、raw pointer、originKind、原前像及稳定身份；原LOCAL调查targetRef另存。
- 被选历史PATCH的run/task/round、started/outcome/raw/input摘要和实际策略引用。
- 原物化命名空间、对象依赖、端点/面向/公开投影的准确已有见证；禁止从当前公开记录补回已丢字段。
- 当前候选/采用/原审阅/修改依据/准入的分别观测值。多来源或歧义不选第一条，返回准确成员和本轮不支持的原因。

该接口不改变原CATALOG、原答、材料或准入；通过元数据追到目标不等于目标已认证。正常第二层仍从已保存本体出发，完整原件保留与全部常驻内存分开。

#### 接口二：认证旧修正、来源与内容闭合

本节`verifyRecordedPatch(facts)`/`VerifiedRecordedPatch`是纯历史认证的职责描述；实际通过现有CurrentRecord认证、CorrectionLoop纯核验及程序签发上下文实现，不新增平行验证器，不接受外部`verified=true`。输出只说明该历史修正和当前来源是否匹配，明确`dispatchAllowed=false`，不是未来当前编辑的能力。

核验顺序及失败条件如下：

| 核验面 | 必需事实/扫描域 | 不允许的捷径 |
| --- | --- | --- |
| 发布与原始身份 | 收据、策略、目录、完整所选文件SHA/长度、sourceBasis；request/output/frozen/plan的交叉身份 | 只核文件名或调用者提供的hash便信任内容 |
| 范围与配额身份 | 原scopeTaskRefs及scope receipt、scopeSelection、evidenceInput、manifest/选择指纹、原journal/cohort/完整entryIds/quotaScope | 当前公开scope或同sourceBasis替代原运行范围；建立新空journal当历史不存在 |
| 原答与物化 | 原started/outcome/完整raw、Schema/指纹、原槽、原raw记录；隔离原因/行摘要/namespace，或有效key唯一来源 | 使用当前o77/o188投影代替原生成端点；把LOCAL实体充作原生R关系 |
| 候选与依赖 | 候选key唯一；范围内任务；canonical外部对象与生成对象不双重命中；唯一origin；实际PATCH端点/连接所需闭包 | 只看选中目标。未选区重复key、address冲突、错误origin同样必须拒绝 |
| 配方和来源 | 真实历史请求/提示/Schema/旧配方指纹；actualInput/sourceMap完整旧值相等；所选源文件及范围/正文一致 | 按当前新提示重造旧请求；用减量后的输入hash代替原输入；只凭sourceReview标签证明新连接 |
| 修改保护 | 按原旧前像和该轮实际PATCH合成；允许字段、子字段锁、整锁数组/连接槽、原support及正确兄弟保持 | 把历史round2叠到round1/当前值；把PATCH.support写进被锁原support |
| 历史和终态 | 已发生轮次与origin/raw/request/终态一致；失败/无效JSON的已启动次数保留，初始BUILD不冒充一轮纠正 | 只按命名轮次列文件便声称完整；新建reservation/后补历史来让回归通过 |
| 当前内容 | 历史后像→原生物化→已登记端点/面向变化→公开投影的逐步摘要/见证 | 仅重算current ID便声称内容一致；逆造quote/operationScope；未知差异被忽略 |

旧v4收据的`isolatedRecordSha256`按原producer严格指`SHA(isolatedRow.record)`，不是外层隔离包装摘要；新有界入口不得凭字段名称改释义。外层包装仍由已存publication完整SHA、task/kind/category/reason及唯一选择核验。真实目标inner=8fb1…、wrapper=229b…；旧政策原字节与inner摘要保持。实物正例与错误inner/reason/wrapper解释反例已直接覆盖。

完整扫描域包括原有效各类别/命名空间、该槽候选、canonical候选及被选PATCH实际对象依赖。允许流式扫描完整认证字节/身份元数据，只驻留选中记录/闭包；不能省掉原门里的全域唯一性负证明。用既有CanonicalJsonCodec规则计算摘要；只有已证为规范JSON的原文件，才能把其子值原字节范围作为规范值，不能对任意JSON裸切片哈希冒称原`sameCanonical`。

#### 必须排除的隐式大内存调用

子计划的首批材料接点已完成直接验证：`OntologyBoundedSemanticHandoff.openSelected`可在原五文件核验路径内定向选出唯一protected member，保留完整文件/状态摘要，不物化未选sourceRecords、reviewedKnowledge或sealingProvenance树；缺项及重复身份拒绝。它只证明选中已存原生成员，不签发BUILD/PATCH/当前纠正授权。选中结果同时返回准确的`selectedProtectedRecordPath`，不能假定成员总在索引0；现有无选择读取保留。其RED/GREEN见`.workspace/ontology-current-record-correction-subplan-implementation-20261101/extractor-{red,green}/`及`extractor-position-{red,green}/`；当前完整编辑上下文及后续合同仍未因此完成。

不能调用旧整份parent重开来构造`OpenedScopedRefinementParent`；`VerifiedByTargetOriginal`还持有完整buildResponse，不能换名后把全部数据藏入新上下文。有界适配器必须列出前表所有核验事实，逐项证明与原规则等价；不能仅写“等价核验”跳过实现依据。

源码侧使用新增`PreparedVerifiedSourceTextReader.reopen(ref, selectedRelativePaths)`，先经`SourcePreparationReader.reopenMetadata`及`PreparedSourceArchive.reopenMetadata`核完整inventory、登记和控制链，再对选中VERIFIED_TEXT逐文件核SHA、长度、UTF-8及本目标原文范围。空集、重复、未知或非文本项拒绝；旧全量reopen保持原严格行为。选中模式不声称核过未选正文，不得沿用遍历全部VERIFIED_TEXT并`readAllBytes`作为本路径默认。该接点已有4项定向检查，当前认证工厂还须把实际选中集合与策略配方绑定。

原BUILD及其有限canonical前置使用`OntologyGeneratedOriginReader`与`OntologySelectedCanonicalOutcomeReader`：完整文件摘要、全行身份/唯一性及所需成员继续核验，只保留选中正文；不装入全manifest或另造部分`OntologyRefinementInput`。后者准确区分结果header与来源map header；真实map没有`executionComplete`，不能在测试夹具中补字段来迁就读取器。`OntologyRefinementInput.canonicalSourceRecord`/`canonicalCandidateRows`复用原正规化，`OntologyRefinementOverlay.recordedBuildNamespace`复用原命名算法；前序键必须来自已证顺序，不能拿最终全键集替代。新增bounded原件入口已完成6项直接验证，但不能因此声称已重算完整395输入摘要或当前权限。

路由历史publication也必须避免整树恢复：已有`OntologyConfiguredRuntime.reopenFrozen`会先`readAllBytes`再解整份frozen；native配置可内嵌大manifest。当前source路由改用`OntologyFrozenSourceRouting.read(journalDirectory, reference)`核准确私有文件身份、完整SHA/UTF-8/重复键/语法/EOF，只保留schemaVersion、normalizedConfig.policies.output、outputControls.artifactPolicyRegistryRef及sourceBasis。它仅提供元数据事实，不证明整份frozen语义；调用方还须核真实run request的来源、登记registry的完整身份，以及每份publication控制。selected metadata总限1MiB、超限明确拒；未选树仍扫描字节但不物化；旧完整reopen保持。每个source registry按其publication准确分派，所有selected-bytes/visitor方法必须透传，不能误落默认拒绝或完整reopen；同一artifact key出现不一致策略必须拒绝。

旧policy约10MB且嵌入源材料，先量大小，按Jackson流选择元数据和本目标必要配方；完整文件仍核SHA。存量目录、源库存和历史日志可扫描身份/摘要，不构造未选原答/源码树，不运行新JDT。必要闭包查不到、来源不支持或需要新解析框架时，停在具名缺项，不扩任务范围。

实际只读外层门已独立通过：57物理源码、两次真实历史及完整正向映射经生产工厂认证，native f9beb…→完整current f5dd17…→公开48b4…；2GB堆下32.127秒、峰796,745,728B。没有因此签发新配方/启动/采用权限，也不声称新的Luna语义纠正。该只读门之后的正式执行、采用、五文件与独立Reader已另有有限交付；本段32.127秒仍只表示该次认证，不与后续真实调用混计。

#### 接口三：建立当前源丰富编辑基线

`bindCurrentEditTarget(VerifiedRecordedPatch, currentSelection)`输出不可外造的`VerifiedCurrentEditTarget`，不自动生成新请求。四份值分开命名：

- `originBefore`：原BUILD前像及收据/槽/指针，只证明起源。本例`8fb1ca…`；稳定身份始终由原锚决定，不由新current摘要计算。
- `retainedNativeBefore`：目前已有原件中最新、可准确追到的源丰富记录。本例v11为`f9beb…`，已含round2，不是原BUILD；后续有真实原生后像则用后者。
- `currentEditBefore`：从retainedNativeBefore沿真实端点/操作/面向变换正向形成的**一条完整当前私有关系**。保留原有quote、sourceReview和出处，在typed位置应用已有决定；当前ID及端点o77/o188与图一致。它是新受核上下文中的派生值，**不是v24已保存的原生对象**，其规范摘要须独立计算并冻结。
- `viewBefore`：v24准确publication、relations ID、公开`48b4…`。用已有公开字段规则投影currentEditBefore必须逐字段等于它；不能从viewBefore补回已删字段。

还须携带原命名空间/对象闭包、已有端点和面向见证、实际目标定义，以及原稳定目标/共享pool/cohort的最新账本。先按旧决定绑定的旧前像重放有限变换，不能把它们直接套到新摘要；本例identity DEFER保留。遇到未支持的变换或多原生来源合成一个当前记录，返回准确缺项/成员，不选第一条。

当前全目录不恢复。现有Importer能说明上述有限变换规则，但整类摘要已绑定历史，因此新选中适配必须引用准确规则版本/见证，只核该条及其实际依赖，不复制整个Importer。若无法在有界材料内复现，停止该条，不改旧摘要绕过。

#### 接口四：后继策略、单轮准备与请求

已实现的`ontology-record-correction-policy-v5`为单目标，封闭字段为schemaVersion、sourceBasis、originAnchor、currentBaseline、permissions、nextRecipe、historicalAttempts。originAnchor完整绑定旧身份/收据；currentBaseline绑定上述各准确引用、三种前像摘要、正向见证及当前目标定义；permissions包含具名问题、allowedPatchFields、lockedFields、editableConnectionIndices及受限当前对象候选。只支持既有有限字段，不开放通用JSON Patch、任意对象生成或数组元素编辑。

`nextRecipe`只表示**一个明确nextRound**，不把v4从第一轮连续编号的recipes重新解释为“所有轮都基于当前像”。新task.preimageSha256与candidate.record严格绑定currentEditBefore，不是原BUILD或公开精简值；targetKind/模型槽可经显式版本映射保留links，实际替换地址固定为当前relations的唯一ID。缺本次新问题/权限/准确配方只能返回缺项，不能据两次历史暗签第三次。

新material/response使用显式`ontology-refinement-material-v4`、`ontology-refinement-response-v4`。沿真实旧答组织，response顶层封闭为schemaVersion、taskKey、patch、readRequests、issues，patch内保留changes、connectionEdits、support；目标/前像含义由新版本绑定。新连接槽originalIndex绑定**本次完整connections顺序**及准确前像，要求签发槽覆盖；from/to/holder/target只引用本次准确当前对象菜单。旧v3按旧请求严格读取，不能补字段后冒充新回答。

`prepareCurrentCorrection`接受受核目标与策略，复用Provider及请求装配；新增有限CurrentTarget变体，不冒充`VerifiedByTargetOriginal`传给旧`prepareActualPatchV3`。原锁/支持/正确兄弟及历史合法变化分别保存，当前锁值以currentEditBefore为准：已合法采用的端点不因与BUILD不同而报错，也不因此放开全部字段。

只让模型看当前问题、当前完整目标及必要同源源码/候选；历史日志和全库证明由程序处理。所有引用必须属于本次真正发送的sourceUses，不能只存在于policy正文。读后补文不能追认先前回答；需新配方和新实际启动，仍受同一总额度约束。

新提示只补当前目标语义，不叠加整套旧台账义务：明确“originAnchor仅作来源；currentEditBefore是本次唯一可改前像；只处理具名问题和允许字段，其余保持；端点使用所给准确当前对象，来源和业务推进方向分别核对；缺依据提出受限readRequests，不猜、不生成新对象”。程序发送实际currentEditBefore/菜单/源码及锁定Schema，各一次；保存Provider真正收到的完整请求及指纹，不以提示常量测试替代实发核验。

`prepareCurrentPatchV4`及`OntologyCurrentRecordPatch.project`已有限实现：实际v4 Schema、提示、完整currentEditBefore和精确current对象出处共同装配；原support及正确兄弟保留，新增修改出处单列。请求装配和纯PATCH检查的直接测试通过不签发启动、采用或业务语义正确证明；这些仍由后续封闭上下文和正式链负责。

冻结及启动前核准确不可变基线、源、配方和权限；沿用现有联合预占只负责再次核共享/目标额度，不声称预算锁能校验任意业务publication。先保存started再启动Provider。未知STARTED不重发，版本/运行号/前像改变不重置原稳定三次。发布与采用另由准确前像、已有revision/CAS拒绝漂移。

#### 接口五：核验、保留映射与局部采用

`verifyCurrentPatch`以currentEditBefore和**真实本次新PATCH**合成候选，检查Schema、出处、权限、子字段锁、整锁数组/槽、实际依赖及正确兄弟。原support不改，新修改依据另存`PROTECTED_CHANGE_EVIDENCE`；生成候选不等于通过业务审阅。

`applyCurrentPatch`复用现有Overlay保护，但新增“替换当前唯一私有关系成员”的有限接点；CAS同时绑定currentEditBefore与viewBefore。不能调用旧isolated apply重复物化，也不能从BUILD覆盖当前关系。新候选及其raw先保存；只有绑定候选/前后像/允许字段/实际来源的接受决定才能改变当前有效图。旧Importer有限端点接受并不已经等价于任意字段PATCH采用，此处接线已由`OntologyCurrentRecordCorrection`及v25正式采用分支有限实现，真实CLI正例见本节开头；不因此开放任意字段采用。

`OntologyBusinessRefiner.executeBoundedCurrent`只接已认证范围和预算，复用原执行器、raw捕获、联合额度与未知STARTED规则，不构造部分`OntologyRefinementInput`或恢复395原答树。`OntologySavedCurrentPatch.reopen`重建**已经执行**的精确请求并核started/outcome/raw、冻结任务/来源、物理账本origin及当前纯PATCH投影；即使三次已满也可认证，零Provider/预占。该返回值只证明保存捕获与局部投影，原锚/当前值/完整历史和接受授权仍须独立认证，不能把它当成可直接发布的新业务正确证明。

候选保存与后续采用使用下述同一plan的两个互斥分支。具名接受引用须有准确file/artifact+SHA，内容封闭绑定stableIdentity、current checkpoint/两种当前前像、candidate run/task/input/raw、afterSha256、允许采用字段及APPLY/DEFER/REJECT决定；权限只能收窄原policy。接受者/来源按现有审阅链核验，不由模型在自己的回答中签发。无接受决定时，候选可发布，但旧有效关系不变。

旧两项端点APPLY的expectedRecordSha准确为`f9beb…`；新字段一改便得到新摘要。**不得改旧决定的摘要来放行，也不得无条件沿用它们。** 对每份实际决定分别处理：

- 决定实际依赖的路径/值明确且均未变，程序可签具名`carry-forward`见证，绑定旧决定/旧前像、新前后像、未变依赖和规则版本；历史决定原件不动。
- 端点、职责、范围、条件等依赖变化，或依赖清单尚不完整，不能生成保留见证。原决定留历史；新候选等待相应接受，已有正确当前图不被覆盖。
- 不能从“只改说明”推断映射安全。第一版只支持有准确依赖清单的有限决定；缺事实就保留候选，不新建通用静态分析器。

仅已接受且依赖闭合的目标及真实入边更新，其他记录/条件/有序操作数保持。原publication、原答及v11原件不可变；新完整currentEditAfter与本次PATCH/前像/源/投影见证必须可正式重开或定向再生，下一轮不能回到v11旧前像。新修改的来源和审阅分项单列，不把原SOURCE_REVIEWED扩成新后像整条业务已审；正式准入独立保持。

同一旧PATCH已应用且内容/来源一致时，返回既有结果/核验回执，不进入替换分支或追加旧raw。同一前像上的不同PATCH不按目标ID幂等合并，后一个前像已漂移就保留原答并拒绝采用，不暗中改基线重算。

#### 历史、额度和并发漂移如何报告

采用三个独立维度：`selectedHistoricalPatch`、`historyCoverage`、`futureDispatch`。旧PATCH可合法认证，但未来派发仍禁用；即使额度已满或没有第三轮配方，也不应误报原历史答无效。发现完整历史缺口时，仅能保留已核部分，不得报告完整保护链已通过。

历史只读验收不得调用新增预占、历史回填或启动方法，账本/started/outcome前后摘要应不变。读取期间若账本变化，重取只读快照并报告所核时间边界；不得释放或回滚未知STARTED。本例暂见两轮不是剩余额度授权。只有后继新派发才走原联合预占，不能混用历史验证状态。

冻结、执行、正式发布及独立重开都重新核准确引用、前像、策略/原答/配方及源见证；不能只在start核一次。严格限定输入checkpoint，不跟随“latest”目录。预算锁不兼任业务内容锁；新派发按本节后继合同和原联合额度门，采用按明确基线/CAS，不在历史核验中顺带放行。

#### 当前投影对应：显式证明，不能人工补业务

只有已有程序规则/已接受决定可以产生对应：稳定ID和命名空间、typed端点重绑、既有操作面向、已登记公开字段投影。每步记录输入摘要、规则版本/旧实现摘要、决定/源见证和输出摘要；多来源需精确成员，不能从名称、同表、同端点推断。

本例两个端点APPLY与identity DEFER分别保留。原BUILD审阅、PATCH修改来源、显示端点采用与正式准入是四种权威。只有原审阅标签而找不到修改字段的PROTECTED_CHANGE_EVIDENCE时，该字段来源核验失败，不能用整条SOURCE_REVIEWED掩盖。

旧apply发现重复raw或隔离项已物化会拒绝。本轮不用它向当前目录再写一次；若全部内容/来源已相符，返回`CURRENT_RESULT_MATCHES_RECORDED_PATCH`并保留当前候选，不新增业务记录或原答。相同验证请求可复用同一内容绑定回执；同一目标但不同PATCH/当前值不得当成同一次复用。

#### 正式交付：随当前纠正统一迁移，不为审计单建分支

上版“需要时再定版本”不足以指导实现；但为只读审计另建profile/producer也过重。历史首门复用现有artifact/诊断接点，只产受核上下文和材料回执，不单独发布新业务图。接当前纠正的准备/保存/重开时，已统一使用以下一次迁移组合（具名单条已实现，工程及真实CLI验证范围见本节开头）：

- private plan-v17沿现有`DERIVE_REVIEWED_BUSINESS_VIEW`增加`currentRecordCorrections`，每项封闭二选一，不能同时出现：`newRequest`绑定current selection、policy-v5/单一nextRecipe；`adoptSavedPatch`绑定准确candidate run/task/input/raw/后像摘要、接受决定引用及预期当前基线。两者均不接手写业务后像或任意外部材料，与旧tasks/kind分支准确区分，不展开395。
- private config-v29冻结选择、原始请求/来源/范围/manifest/cohort、原/保留原生/当前编辑/公开前像、闭包/投影规则、新PATCH合同/提示和模型配置；大材料仅存引用。沿原正整数共享预算合同，零调用由未派发任务、拒调Provider及测试断言保证，不能把maxStarts改成非法0。
- producer-v25、recipe-v15及原五文件current-business-view-v3族一起接Parser/Writer/Reader/Atomic，不能在v24闭合形状里直接塞字段。公共Agent方法/请求外层不变；历史plan/config/policy/PATCH、v24/report-v7/readiness-v1严格读。仅更新当前纠正所需Schema/提示，不改历史资源。

本单条薄切片的plan-v17语法封闭为`schemaVersion`、`profile`、`semanticHandoffCheckpoint`、`baseViewCheckpoint`、空`tasks`及`currentRecordCorrections`；profile固定为`DERIVE_REVIEWED_BUSINESS_VIEW`，两个checkpoint不同，沿既有metadata decoder读取。`currentRecordCorrections`恰好一项，公共字段`historicalPolicies`为文件声明数组（可空，同一规范文件不可重复），另严格二选一：`newRequest={policy}`或`adoptSavedPatch={policy,candidate,acceptance,expectedAuthor,expectedCurrentEditBeforeSha256,expectedViewBeforeSha256}`。candidate只含`runId,taskKey,inputFingerprint,outcomeSha256,rawSha256,afterSha256`；runId采用准确`AnalysisRunId`，taskKey非空，摘要沿既有SHA-256规则。expectedAuthor为独立必填的非空白文本，供后继接受合同逐字匹配；它是operator声明，不得从接受文件自取author后自证，也不声称账户身份已认证。所有文件声明继续使用既有`{file,sha256}`，file为规范绝对路径，不能另造`path`别名。语法解析不打开这些文件，也不授予来源、Provider或采用权限；后继认证须将historicalPolicies与policy中实际历史policyReference和SHA精准匹配，不能凭basename放行。该分支的inputCheckpoint为baseViewCheckpoint，currentRecordCorrection为true，compactReadiness和scopedReference均为false；不误入v15旧补文或v16状态评估。实际冻结与执行门另按本节合同接通。

`newRequest`才检查下一轮并走联合预占。`adoptSavedPatch`核的是**已执行配方**与准确原答，不再要求policy中的nextRecipe等于账本“下一轮”，不进入prepare/reserve/Provider；否则最后一轮的合法答案又会因无下一轮而不能采用。重复相同采用按准确来源/决定/后像复用；不同候选、前像或决定不混用。两分支共用上述一次版本迁移，不增加另一个profile/producer。

| 文件 | 必须保存并独立核验的内容 |
| --- | --- |
| catalog | 继承当前derivedView；仅已接受且闭合的目标变化进入新视图，保留旧成员引用及当前完整后像的受控地址；历史认证不改变业务 |
| refinement log | 历史验证、新请求/真实终态、保护/接受/投影分项；新raw引用保存，失败不冒充成功 |
| source-map | 当前→原生成→历史/新PATCH→投影/接受引用，原/当前摘要、carry-forward实际依赖、范围/来源/历史及规则绑定；不复制大raw/policy |
| coverage | 继承395来源分母与本次目标数/实际启动数/接受/未解决分别计数；历史验证不增加启动，缺答不冒充NO_LINK |
| admission | 原WITHHELD/CONTRACT_INVALID等逐项继承；核验成功不提升原记录或整个目录准入 |

upstream exact set由当前基线、被选同源交接、原生成/被选PATCH所需准确canonical描述符及收据生成；Writer与Reader从同一事实规则分别推导，不能放宽成任意超集。冻结配置与私有策略/raw的文件SHA单独登记，不为凑upstream伪造canonical artifact ID。完整当前后像可由准确前像引用＋真实新PATCH＋有限投影规则定向再生，source-map必须保存这组引用和后像摘要，不能只存公开后像。

新进程Reader不得退回旧递归v10 verifier。它按准确前像、raw、来源、权限、接受/保留映射见证独立重算候选、当前匹配及实际采用结果；saved `verified=true`不可直接信任。同进程prepare/执行/发布可复用不可外造上下文，独立读取仍fresh。HTML沿v6模板；历史认证业务图完全保持，新纠正只允许具名差异；原候选/未采用/准入状态不删除。

#### 最少代码接点，先证接口够用，不预先全改

1. 当前`OntologyArtifactReader`/紧凑上下文：选中记录事实与正向源丰富投影见证，分开四个基线值。
2. `OntologyRecordCorrectionPolicy`/`Loop`与Material/Parser：v5单轮当前合同、历史只读接点、CurrentTarget准备/核验/准确替换；旧v4不改含义，历史路径不调用begin/apply。
3. 原prepared-source Reader/Archive：metadata验证后的选中entry投影，不加载全源码正文。
4. `OntologyConfiguredRuntime`及现有执行器/Overlay：单目标当前policy冻结、真实前置/历史/联合预算、受限接受与未变决定保留，复用已有调度。
5. Publisher、紧凑Reader及原Atomic版本门：新五文件一次迁移；不得漏安装/重开消费者。

原Importer/Completion/Renderer整类摘要参与旧证据，不能随便改它们再改旧摘要放行。若必须新增投影核验辅助，仅实现上述封闭规则的局部见证核对；不复制整类、不给旧记录新增业务解释。遇到未覆盖变换，返回具体差异，不扩成通用解释器。

#### 验收门与真实反例

| 门 | 必须证明的正例 | 必须拒绝/区分的反例 |
| --- | --- | --- |
| 材料与当前内容 | 本次真实BUILD→round2→v11→实际端点/投影→v24内容可重现；来源和稳定锚一致 | 仅ID匹配；公开投影冒充原生前像；误叠加round1；identity DEFER被改成SAME |
| 完整身份/闭包 | 原scope/evidence/manifest/cohort及必要对象匹配；未选区域也核唯一性 | 未选区重复key/address、canonical与生成对象双重命中、缺/错scope receipt或换journal |
| 同源与保护 | 新连接有本次修改依据；原support/条件/兄弟/数组顺序保持 | 原SOURCE_REVIEWED遮盖修改字段缺证；源码漂移；删锁子字段；用查询WHERE证明保存 |
| 历史与幂等 | 两个已有origin/旧请求/终态可核；满额度仍可验证已发生修正；无新增账本事件 | 调用begin试图找第三轮；无效JSON启动不计次数；重复apply/重复raw；未知STARTED当可重试 |
| 当前新合同 | scripted回答以新currentEditBefore修改一个允许字段，原端点、support、正确兄弟及额度保持；候选可保存、准确接受后生效 | 原BUILD/公开投影/旧PATCH冒充当前前像；无新配方READY；不同PATCH按同ID幂等；无依赖证明便carry-forward |
| 已存候选采用 | 第三轮候选保存后，以adoptSavedPatch正式采用、重开并绘图，新增Provider/预占0 | 采用误入下一轮准备；伪造接受者；权限放大；缺raw或错误后像；同一候选重复追加记录 |
| 冻结与正式重开 | start/执行/发布/fresh Reader相同输入得到相同核验结论 | 计划/当前前像/策略/源/权限漂移；错版本；只信保存回执不独立核 |
| 结果与性能 | 四修复、三采用、四量、23增量/36见证及67图非目标内容守恒；v6交互保持 | 为通过删待核或升准入；当前记录以旧PATCH覆盖；旧整树/full-source reopen被调用 |

复用现有Lifecycle/Loop的三次、锁和正确兄弟用例，以及NonzeroV2RuntimeE2E的有效/隔离/历史终态反例；仅补当前选择、有界负证明、投影前后、历史只读和后继消费者缺口。历史首门注入拒调Provider；新合同另用scripted Provider，不能把两个测试混作一次实际Luna调用。两者实际业务调用均0；旧真实回答不能转换成新v4回答冒充当前纠正。

只运行直接相关检查，重型串行。计量准备、核验、发布、独立读取的耗时/RSS、读取/扫描字节、驻留记录/源entry数及旧整树恢复次数。正常旧树/full-source正文恢复次数必须0。将不相关历史正文放大时，可以增加字节扫描时间，不能导致未选对象树/源码正文常驻；不预报未经实测的GB或时间收益。

#### 与原计划的边界

这是第五步交接及第八步正式验证的详细化，不是原计划全部完成。先历史真实正例，再当前合同scripted正反例，再正式发布/独立重开/HTML。保存/撤销效果、主单/行级显示组及第一层输入噪音保留原待办，不混入来源桥。全类型SAME、跨单位/币种、全395语义验收不启动。

若当前内容/来源不能闭合、唯一性/依赖证明缺事实，或有界认证必须依赖新的语言/数据流框架，停在该具名门，交付差异与缺项，不继续堆执行代码。当前完整编辑值、受保护执行接线及具名单条正式门已通过；真实第三轮也已采用并独立重开。该有限结论不覆盖任意诊断到policy自动化、全来源形状或父计划其他能力。本节把具体目标/权限/前后像/消费与验收写明，不以“以后另设计”替代当前缺口。


### 必须携带的完整输入和不变量

第一层继续使用冻结索引、页面用途、准确入口及相关源码。第二层正常输入是已封存首版本体/后继有效结果、原答/作者/出处的准确引用、现有具名决定和有限审阅计划；不因补几条说明恢复全395历史。仅需要新主张的文段时，定向取同sourceBasis已存材料。原答可独立核摘要和准确指针，归档不等于把全部原答放进模型/常驻内存。

下列不是可舍弃的测试数据：四条真实Luna修复、三对已采用读写联系、23增量/36见证、全部原始面向及有序路径/操作数、v22四量投影/七图角色成果、历史失败/未采用/CONTRACT_INVALID/WITHHELD与稳定三次账本。v6是可订正的输出基线；新结果只有给出原答、源码和准确处理决定，才可说明比v6更合理，不手工拼旧图。

已有资料和业务审阅也属于必要输入。不能只把业务图/精简JSON交给Java，再要求它自动重现人审；不得用客户名字、方法名、表名或样例ID驱动通用规则。

### 既定迁入职责与历史接点（当前剩余实现另见收口设计）

下表保留原迁入职责，不是要求再次修改全部列出的类。特别是Importer/Completion/Renderer被旧证据按整类摘要绑定，当前剩余能力优先使用既有同级适配器；不得直接更改三类后改旧摘要放行。[剩余详细设计](production-closeout-design.md)给出当前最少接点和G0。

| 实施单元 | 输入 → 输出 | 最少修改接点 | 通过门/新增反例 |
| --- | --- | --- | --- |
| G0现状与正例预核（零模型） | v23、准确旧/新原答与source pointer、原决定 → 主张/操作/来源/审阅状态表及允许差异 | 先复用Importer/Reader和现有核验工具；没有真实缺陷先不改实现 | `type=出库 AND subType=调拨`读成同一类型条件；找到e1/e2、l17/l255及真实写入/删除/反审核代码，不再把有证未评估记缺文。资料完整而缺审阅不伪造决定 |
| 分项状态与限定类型归属（01、02） | 实际资料和已有合法决定 → sourceAvailability/review/proof/operationScope及用途→类型绑定 | BusinessViewImport、RelationSemanticCompletion、受保护采用和原报告消费者 | 同源身份/职责证据正例能采用；查询额外状态/时间条件不造成假DIFFERENT；全类型未审仍不强SAME。旧boolean/版本准确解释 |
| 业务效果及显示组（03、05、06） | 已有action-result、效果原答、明确操作和源见证 → 保存/重算/反向操作效果、保路径的显示组 | 原Importer/Completion，Renderer只消费结果 | 主单概括与行级效果可同组但原边/两仓角色/条件保留；只给查询不得判有写入；反审核强审核开关/状态守卫不漏，不冒充事务rollback，不混另一操作条件 |
| 单位/币种限定比较（04） | 两个固定量、商品/粒度/期间及已有换算声明 → COMPARABLE_IN_SCOPE或具体未证边界 | 原quantityCandidates/comparability、量校验 | 基本单位转换绑定具体字段/商品/比例；无币种不默认；SUM(oper_number)不能自动改SUM(basic_number)，金额不能代数量。没有有据正例就不启正向采用，不新增单位平台 |
| 固定面向与具名补读（07、09） | 准确current、原未决位置、诊断及允许的同源source menu → 固定targetSlots、只读上下文、策略提案与实际PATCH | RefinementMaterial、SourceMenu、CorrectionLoop/Policy、Runtime/CLI，复用已有Schema/执行器 | 未采用旧提案不能占current；只投目标未决内容；补的是本主张依赖而非所有helper；父对象/子字段/兄弟锁，实际模型改动有原答，第四次和未知STARTED重发均拒绝。模型菜单默认关闭，不能机械追加调用 |
| 明确阅读数据出口与Skill（10、13） | 已核derived view、读取类型/准确记录引用 → 与HTML/Markdown同口径的结构化阅读值及真实操作摘要 | 复用既有ReadingProjection、Renderer dataset逻辑、ArtifactReader/CLI；修Skill说明 | 原CATALOG字节不变；阅读查询可同时看到原值、投影和依据，不能解析HTML取业务数据。零阅读整理不能被Skill解释为重新COMPUTATION调用；公开来源不泄露路径/原答。新artifact键/字段仅在合同审定后增加 |
| 按主张补闭包、减噪及按需加载（08、11、12） | 实际请求分项/热点及当前缺的依赖 → 最少正文与可核差集、减少命中路径副本 | 原Hydrator/Preparer/Assembler/Reader/Context/Codec；不新建分析器 | 移的是无消费者重复表示和机器诊断，不删真实权限/校验/异常业务；保每一相关完整实现、source/任务/实际发送对账。先实测热点再改生命周期；独立进程仍重新核来源 |
| 范围/容量和密集交互验收（14、15） | 已保存395来源范围、实际请求/原答、v23与v6 → 每项明确处置/未测边界，密集并行边真实反例 | 现有语义清单、coverage、请求计量和模板交互测试 | 不要求模型文字/编号一致；依源码判等价、改进、回退、未解决。缺真实前置不报完整包对最大值；同端点不同角色和自环准确可点。没有实际回退不做额外UI创新 |

先实施最小可验证的分项状态/限定类型与正向效果闭环，通过后再接07/09/10/13。11/12及验证发现的问题另按实测进入，不把所有预想能力放进一个薄补丁。08只补当前业务主张，不能扩为全调用图、全数据流、全SQL/算法证明；02只支持批准范围，不开放全局SAME。

### 关键设计细节

**事实、证据、审阅和采用分别记录。** “有源码”不等于“已审语义”，“未评估”不等于“未发生/无证据”。新增正向评估至少具备目标/具体记录、操作及适用条件、准确原答/源位置、证明范围、审阅/作者和采用决定；每个面向独立，不能拿query卡的VERIFIED覆盖空actions。NOT_APPLICABLE用于该操作本来不主张的效果；UNPROVEN必须给具体缺项，不用一个false解释所有情况。是否新增枚举/结构由实现前合同冻结决定，不能在旧schema内随意添字段。

**跨来源对应不是查询结果相等。** 类型以业务职责、实例身份与适用范围核；页面/查询是使用视角。一个有额外日期/状态过滤的查询可以观察同一类型，不能因此强制DIFFERENT；反过来相同名称/表/返回字段也不证明SAME。有限用途绑定与完整类型合并分开；父范围缺审阅不抹已有三对准确字段读写联系。

**关系按操作比较。** 字段来源/查询、保存引用、数量重算、状态变化和业务推进分别有scope、方向、连接路径/字段、条件、动作和结果。保存主张只能用保存证据证明，不能拿WHERE/修改语句证明新增主表引用。主单/内容造成的同效果重叠只有真实语义比较才能显示分组，成员仍保行级来源、所有条件、角色及结果，不按名称、边两端或字符串相似度折叠。

**计量正例必须有边界。** 本批原答已分`sum(di.oper_number)`、`sum(di.all_price)`，源码也有依据物料单位和比例计算basic_number。能换算单行不代表任意商品、统计期间、币种的汇总可比较；现有统计公式不能因另有换算方法而被程序改写。若缺币种声明，结果仍可展示原金额及原公式，只拒绝未经支持的跨币种推导。

**补读依当前主张，不依整页/整个包。** 给出只读已采用事实、原答精确位置、允许变化槽、支持该角色的source menu和必需helper；旧候选仅提供当前未解决片段。补源码通过同源Reader，不把“已给但漏读”报为“源文缺失”。保留真实模型原答与所有失败，按既有稳定目标三次总额度执行，不能为了新版本/新run又给三次。

**同一投影，不复制大目录。** 原raw/catalog保持，阅读出口应用相同quantity overrides、显示成员和状态规则。优先按准确记录/类别返回小数据，不为新JSON接口再常驻一份全部catalog，不从HTML反推。展现模板沿用v6六类箭头、条件/动作详情及内容展开，模型数据不能被布局脚本修造。

**结构化阅读出口与版本边界。** `ONTOLOGY_BUSINESS_READING`接producer-v12、v23、v24及v25具名单条已核视图；`ontology-business-reading-v1`携带原catalog的artifact ID、SHA-256、recipeVersion及`dataset`。dataset复用既有量字段覆盖规则，保留有效记录、来源、决定、图及独立的`businessReadinessAssessment`；原值通过不变的`ONTOLOGY_CATALOG`按记录引用另查。未覆盖记录只读共享、具量规则的记录单独投影，不常驻复制全目录，也不从HTML反推。v13—v22不可因键名推定支持。

**按任务读取的不可执行纠错草稿。** `ONTOLOGY_CORRECTION_DRAFT`使用已有`--task-ref`，只支持已完成且有原生结果的Step07 v4/v9；验证发布receipt、结果与私有source-map的文件哈希、两边header和指定任务、结果及source-map互相引用的哈希后，才导出保存的校验诊断。`ontology-correction-draft-v1`固定禁止派发；原始source-map正文不公开，不能据此声称重新校验语义、证实BUILD来源或已经修复。未保存response时为`NO_SAVED_RESPONSE`；v24无原生结果时为`missingSelectedOutcomeRef`且草稿为空。其他版本拒绝读取。v4计算型source-map header本来没有stage-task哈希，以结果header中的唯一任务成员、两条记录的任务引用及交叉哈希验证；v9 R3 header有该字段，必须核对所选任务列表哈希。严格按任务补读，不读取旧manifest、evidence及先决依赖；每个选中文件做两次认证流扫描，每次先验文件后流式再哈希，合计四遍文件I/O。`verifiedBytes`、`streamedBytes`和`retainedRowBytes`分别披露两类payload读取和选中行驻留量，另有不计入上述数值的receipt读取及目录清单检查。`--max-bytes`同时限制每个选中行和最终公开响应；超限、重复、缺失、内容变化或不安全公开字段均拒绝，不改写证据。

v24 Reader核本版五文件及登记的v11交接、v23视图、采用计划、来源和固定v16计划摘要；v11只通过选定字节及流式元数据核验，禁止恢复旧链。原v7语义报告保持原样，新增`ontology-business-readiness-assessment-v1`作为独立分项审计；HTML沿用原图和交互，在独立可折叠区域展示来源、审阅、采纳及未评估边界，不把新审计冒充原v7规则结论。HTML与JSON携带实际读取计数和物化计数，不显示本地路径或原答。`max-bytes`超限拒绝而非截断；capabilities列出的键不保证任意run支持，既有scoped摘要未区分receipt版本。

小夹具验证v12/v23/v24读取、原catalog字节、量及图业务值、非目标记录共享、v24旧图数据和HTML转义、错误计划摘要及不一致继承/审计拒绝。旧三个受规则绑定源码摘要与实施前一致；实际大输入、资源计数和业务对照以独立正式运行回执为准。

### 版本、阶段和旧数据

当前v23路径为producer23、recipe13、scoped-rule4/evidence3、semantic-report7、plan15/config27；这是该分支组合，不是把所有旧L/R/C/B和受保护纠正统一强升到同一号。LOCAL/COMPUTATION及旧REFERENCE/BINDING、BUILD/PATCH、历史plan/private config保留严格读取；公共Agent五方法、八步骤和默认Activity/Process不变。

后续一次确定哪些形状真正变更，再统一冻结相应发送、解析、采用、保存、Reader、artifact/Skill和摘要版本；本设计不提前占用新版本，也不只换常量漏消费者。旧配置/源码摘要/作者/原答不能为通过新门被回写。一次新增面向必须继承v22/v23所有选材、旧边保真、四量投影、已采用事实和引用，不回到旧首边替换分支。

### 验证与正式执行成本

复用直接相关测试，不启动全仓：

- `OntologyBusinessViewDerivationTest`：相容载荷/状态/来源折叠，有序路径/重复操作数和正确兄弟不变。
- `OntologyRelationSemanticCompletionTest`：固定旧rule-v4/report-v7输出、既有受限表示映射不升级为全局SAME及缺币种继续未证。独立`OntologyBusinessReadiness`添加兄弟评估报告，不改旧Importer/Completion/Renderer的生产身份及v7报告。
- `OntologyBusinessViewImportTest#publishesSealedSemanticHandoffAsFreshlyReopenedV11FiveFileModule`：在已保存v11 canonical publication上重开Readiness，要求`PERSISTED_VERIFIED`、保留`WITHHELD`及原effectiveCatalog，缺少合格候选时三类评估数组为空，并拒绝摘要被伪造的publication reference。该fixture是零Provider的机械交接测试，不证明真实业务正向语义。
- `OntologyRecordCorrectionLoopTest`、`OntologyRecordCorrectionLifecycleTest`：稳定目标、三次、真实PATCH及保护；新增固定面向/current只读的真实故障回归。
- `OntologyBusinessViewRendererTest`、`OntologySeparatedBusinessViewPlanTest`：只读投影、版本/配置、实际零调用；新增结构化阅读值与HTML/Markdown一致的消费者断言。
- 原Hydrator/XmlWriteBindings/读取重开/Provider捕获测试只在对应代码实际变更时运行。测试方法若需新增明确列为新增，不能把历史测试名存在当本轮通过。

完成同一小批直接测试后冻结代码，再运行一次正式`start/prepare → execute/publish → 新进程artifact/HTML`三命令验证，读取计数/RSS/耗时用相同JDK/堆和输入记录；不为每条关系重新恢复历史、重跑大Java。编译/小夹具测试单列，不冒充大数据贯通。若来源/合同漂移拒绝，记录拒绝原因和真实尝试次数，不承诺正常路径三次等于所有失败也仅三次。

正式验收先核四修复/三采用/四量/七图，再核完整原始载荷、引用、数组顺序、作者、全部原答/来源和WITHHELD守恒。变更仅限已登记的状态/显示组/阅读投影，新业务语义仍需来源/审阅；没有符合条件的正例允许保留缺口，不能用拒绝反例全通过冒称正向采用已实现。

本节设计默认新增模型调用0、不重跑395、不重跑JDT/前端/SQL分析。今后若改变模型职责/输入，仅scripted或回放不能证明新真实阅读正确；另提精确受影响目标和预算，不把本轮文档批准当成未来全部业务调用授权。


历史v7有限迁移状态：**该批零模型生产迁移、正式发布、新进程重开及实验实物对照已完成。** [实验—生产差异矩阵](../../reviews/evidence-ontology-experiment-production-diff-20261028.md)保留实施前快照；[迁移计划](../../plans/evidence-ontology-business-view-production-migration.md)及[实际验收回执](../../reviews/evidence-ontology-business-view-production-migration-20261028.md)拥有当前实现和测量。本文件定义已有Refinement、采用、Publisher、Reader和Renderer怎样从完整历史输入确定性推导视图；不开放自动SAME／宽ISOLATE或新业务模型调用。

真实CLI运行`analysis-run:1bdbaa9e1f2322638c8332f00388cd774473447024efd4e20341aeaf0f75fe3d`已发布producer-v7五文件。独立进程经生产Reader重建私有视图并核实际公开字节，对照E的六组业务数据及呈现数据通过；仅按已接受决定隔离两处meaning叶。得到69个对象面向、191关系、1565显示记录，其中605属性、146维度；27主对象、19内容入口、54相容属性组的68副本折叠、23原句及36见证均有回执。1674条历史原记录保私有血缘；这些数量是夹具结果，不能写入通用规则。

本批50个不同直接Java用例及实际V6脚本交互检查通过；零真实业务模型启动、不重派395项。零任务细化合同的完成不改变父结果的`CONTRACT_INVALID`，也不提高`WITHHELD`准入。material／response-v2现已经新v6 CLI、scripted Provider、v8发布和fresh Reader直接验证；旧v4 CLI非零阅读仍为v1。正式HTML与具体运行指标以验收回执为准。

## 一、目标、成功含义和真正输入

第一大层用真实用途证据识别具体对象、联系、动作、规则、过程及量；第二大层在这些已读结果上判同异、纠正归属和说明、补读缺项并生成可推导的业务图。LOCAL／REFERENCE／COMPUTATION／BUSINESS_BINDING都在第一大层，不能把第二大层改称“再联合一次就结束”。

第二层最终交付一份业务Ontology的阅读投影：对象类型有职责、身份、属性和动作，链接类型有两端、连接机制和适用条件，量／指标有具体业务范围和口径。数据库表、明细表、原答记录和图节点不能直接等同于业务主对象数。人员、仓库、商品、账户按已识别职责参与联系；不从行业常识补审批人、实物完成或实际到账。

**相同结论的前提是相同完整输入，而非只给精简展示JSON：**

    已保存首版／后继候选＋真实原答及出站材料
      ＋原审阅／采用／历史处置状态＋准确出处
      ＋已获批准的具名审阅决定＋固定显示策略
      → 同一规则推导有效业务视图、保留原件、未解决项和来源

以前实验里由开发Agent读源码作出的语义判断，也是输入的一部分。省略它，再要求Java凭字段或名字重现所有正确解释，是不成立的。生产有两种合法路径：导入**已保存、来源及作者可核**的历史审阅决定；或者未来通过受限真实阅读产生新的待审决定。不得由迁移代码写采购／财务专用答案，不能把历史源码审阅改称模型原答。

<a id="历史v7迁移表当前状态见实施部分"></a>
### 历史业务视图迁移对照

| 状态 | 当前范围 |
| --- | --- |
| 可直接复用 | 冻结Reader、页面范围规划、四kind、多主体新端点、原答保存、有限逐记录隔离、具名PATCH／对象子字段锁、稳定额度、ADD审定、版本化发布／重开、基础图及CLI |
| 本批已正式迁入 | 完整历史H／原答／审阅配方、来源守卫、显示别名、字段说明隔离、内容／行字段绑定及同一视图经真实CLI发布、新进程Reader和E对照；v2新答合同经新v6 CLI／scripted通路有限验证 |
| 启用前另验 | 新SAME／非ADD正式采用、全部新旧typed引用闭合、完整调用→SQL及算法覆盖、自动语义发现、全范围业务正确性 |

## 二、职责和最小接点

不另建分析器、规则语言、通用JSON Patch、事实编号系统、工作流或存储服务。使用现有Jackson节点／指针、有限typed引用表、冻结材料Reader和模型任务池。

| 所属现有Module | 输入与职责 | 输出／实际下一消费者 |
| --- | --- | --- |
| RefinementInput／ArtifactReader | 读取准确基线、原答、来源、原状态和已有审阅；核sourceBasis／scope／摘要与命名空间 | 已验证的派生上下文，交RefinementMaterial及Overlay；精简卡片不能替代它 |
| RefinementMaterial／BusinessRefiner | 只为具名未解决面向准备原文和输出槽；结构检查、原答捕获、预算与精确复用仍走已有执行器 | 原模型回答及待审提案，不直接生效 |
| ReviewedSupplement／Overlay | 验作者、前像、真实原答地址、来源和变化权限；执行受支持的具名决定与typed依赖检查 | 当前有效记录、显示别名、说明处置、保留面向及局部拒绝回执 |
| ReadingProjection | 一次产生业务目录、内容、关系卡、分类和范围的同一有效视图 | Renderer、Markdown／HTML及artifact查询消费相同视图 |
| CatalogPublisher／ArtifactReader | 保存已有正式文件集合中的目录、refinement、coverage、source-map、admission及完整原答身份 | fresh进程得到同一有效结构和可核处置；不能只有私有HTML正确 |
| CLI／Skill | 展示实际范围、各状态分母、处置和缺项菜单，传准确artifact引用 | 用户可判断已做什么、缺什么、是否需要下一次有限阅读；查询与绘图0模型 |

可在现有内部类型上增加`VerifiedViewContext`、`ReviewedViewPlan`和`DerivedView`概念，不增加公共Agent方法。具体Java类型／下一版本号在实施时统一对照现有载体确定；本文件不把概念类型谎报为已有代码。

有限关系替换保留原R-v3内核、端点解析、前像、目标槽、response-local键、作者、证据指针及完整记录检查。后继已有四目标真实Luna纠正、受保护连接字段采用、正式发布/独立重开；不能再用早期“T4内核尚未接Publisher”的状态描述全部当前代码。未授权变动的已知方向或连接与新端点冲突仍拒绝，不能静默删除或借旧字段证明新关系。四目标成功也不表示任意NAME/MEANING、全局SAME或自由连接替换都已开放。

## 三、交接数据：每个结论能找到原答、状态与来源

### 3.1 已验证上下文

每条记录的稳定身份使用已有task／category／path／response fingerprint和局部键映射。裸p1、字段名、对象中文名不是跨包主键。交接至少包含：

| 内容 | 必须保留的部分 | 不能替代它的东西 |
| --- | --- | --- |
| 原答 | 实际请求／响应／原字节地址、输出类别、recordPointer、original/local key及实际Schema | Markdown说明、模型自行给出的“已采用”标签 |
| 当前定义 | 完整业务值、owner／两端、条件、量口径及旧→当前地址映射 | 只有name/meaning的卡片 |
| 原状态 | 原review、acceptedReview、候选／来源核对／采用／正式准入、隔离与历史处置 | 单个VERIFIED、Schema通过或多数票 |
| 审阅面向 | 有效owner、原owner、原assessment、confirmedError、历史引文问题、缺证分类及各自适用范围 | 删除历史问题后只留当前卡片 |
| 来源 | 实际发送材料／连续块、准确原文位置、冻结文件／范围摘要、basis和可读角色 | 本地文件名、同一S编号、另一请求恰好相同引文 |
| 决定 | 作者类别、准确前像、允许变化、引用原答／源码的依据、实际采用范围、受影响依赖 | 原始提案中的ADD／YES、未采用的旧正确文字 |

原文及大原答保存在现有私有存储，目录只存已登记引用，避免为每个任务复制全树。公开HTML可保安全出处摘要；不把私有绝对路径／raw或所有源码嵌入浏览器。程序侧需要完整状态，不代表模型每次要读全1006份原答或所有审计台账。

### 3.2 作者不能混写

- `PROGRAM`：寻址、读取、完全相等检查、引用变换、受限决定执行和展示。
- `REAL_MODEL_ANSWER`：真实Provider原答及准确路径；局部采用不将其整答变成真值。
- `FINITE_SOURCE_REVIEW`：已保存的有限源码审阅，说明谁核哪些原文、接受／拒绝何断言。
- `HISTORICAL_VIEW`：旧报告／展示参考，不能单独证明业务事实。

这是血缘分类，不是新评级系统。F的23条原句仍归实际Luna；run-4的有限量定义／关系核对不能改称Luna产物。迁入历史决定不授权迁移者写新的业务后像。

### 3.3 多状态分别判定

执行完成、JSON／Schema有效、来源可定位、语义审阅、局部采用、正式准入分开。`SOURCE_REVIEWED`不是公式口径已正确；`ACCEPTED_FOR_REVIEW`不是businessCorrect；`WITHHELD`不是没有候选。一个字段的源码核对不能覆盖同条记录的原NOT_CONFIRMED或删除历史引文问题。

## 四、生产推导顺序和有限操作

以下顺序固定，复用现有refinement运行，不派发新识别任务：

1. **重开并核完整上下文。** 缺状态回取准确原容器；缺来源沿已有Reader补同源原文；身份／basis漂移拒绝受影响范围。
2. **恢复真实当前面向。** 先应用已接受且前像吻合的决定，未采用／部分采用原答另存。禁止将旧提案直接放入当前已核事实。
3. **形成有限候选及决定。** 语义判同、内容分组和错误说明需要已审决定；完整属性／维度重复由程序以全载荷＋外部状态计算显示候选。
4. **验证并局部应用。** 前像、权限、typed依赖、原答作者和来源分别核；一项无效不删除正确独立兄弟。
5. **一次推导DerivedView。** 目录、内容、关系、属性／维度、公式、范围及问题清单统一解析别名和说明处置。
6. **正式保存、fresh重开，再绘图。** 比较同一业务结构及来源，不从Renderer补业务含义；0模型生成HTML。

### 有限操作合同

| 操作 | 是否需要语义决定 | 作用和保护 |
| --- | --- | --- |
| 完全重复显示别名 | 程序比较；必须有完整原状态／来源上下文 | 只折叠显示定义，保代表＋成员＋各自出处，不升级准入，不等同语义SAME |
| 已审对象同型／不同 | 需要真实模型提议及语义审定，或已有可核历史决定 | 先检查传递冲突和全部typed依赖；未通过不启用正式SAME |
| 已审内容入口分组 | 需要确切parent、身份、字段、条件、来源及已审决定 | 一个入口保所有facet及原属性；不是合并业务实例或通用明细类型 |
| 引用已有字段定义 | 需要准确既有定义及同一用途／内容身份 | 只存definitionRef，不写新meaning；角色、粒度及来源不能靠字段key猜 |
| 隔离具名主张字段 | 需要已审错误及准确前像 | 从有效说明排除指定叶字段，原句保留，正确兄弟／公式保持；没有新文字后像 |
| 模型字段纠正 | 真实PATCH／审定，沿既有保护策略 | 白名单和子字段锁、原答作者及同源材料核对；原结果不改，未审提案不生效 |

这不是放开`applyWire`全部内部操作。早期通用审定门只开放ADD；后继受保护字段/端点有限采用和当前PATCH已有具名正式分支，不能再概括为“当前只有ADD”。未覆盖操作仍须逐个接到验证→采用→Publisher→Reader→Projection的相同受限链。显示别名和说明屏蔽不能借SAME／整记录ISOLATE绕过保护，也不新增任意数组元素编辑。

## 五、完全相同属性／维度怎样得到唯一显示定义

### 5.1 可复算算法

输入同一有效基础的属性／维度及其VerifiedViewContext：

1. 以`(kind,id)`索引，类别不混；从记录**仅去id**，对象键规范排序后计算全载荷签名，所有数组保序。名字、字段、owner、条件、粒度、阶段、单位、意义等仍参与相等检查。
2. 回取原`review/acceptedReview/experiment/quarantined/evidenceStatus/sourceReviewState`；facet的status、originalAssessment、confirmedError、缺证分类及历史引文状态；同时核冻结sourceVersion与manifest。新的生产记录还须保留实际`candidateState/adoptionState/formalState/sourceReview`及其布尔状态，不能因为没有旧实验的review／experiment字段就把全部原状态当空。完整性由真实Reader对原容器的核验结果拥有；确知原来没有的字段保缺省，不向原答补字段，也不将“两个上下文都没读到”误认为状态相等。
3. ownerRef与ownerRefs按各自真实形状读取，不能只允许一个owner。已审内容别名只在该批准范围内规范身份；未审身份不猜同一。
4. 先核可折叠资格：原答、冻结来源及当前owner核对均可用，**facet.status明确为VERIFIED**，且没有命中未知引用形状；三个条件同时满足才进入外部守卫相容子组。两个facet均未核即使guard一致也不折叠。随后同内容组按完整外部状态／来源守卫切分；原状态不同则分开，不选“最高可信”覆盖其他成员。VERIFIED只说明该有限facet资格，不覆盖原review、采用或准入状态。
5. 相容子组按原稳定顺序选择有效既有代表。保存所有成员、原payload摘要、原答地址、原状态、见证及反向映射；规范ID不改变原始记录。
6. 只更新实际登记的显示消费者，重算目录／列表／详情计数。旧审计facet不改；输出数来自真实可应用组，不能为了达到预设数量截取候选。

归一仅改变DerivedView的有效定义集合；原目录／raw及所有出处不删除。新对象SAME不使用这个算法冒充语义判断。新关系别名另按关系完整机制／角色／条件及已审状态验证，不能只比较from/to。

### 5.2 实验推导，数字只在夹具中

E输入673属性有93个完全相同组／134副本；外部守卫切出54个相容子组／68副本，因此**673−68＝605**。p194/p489相容；p1/p16相容，但p522原NOT_CONFIRMED，保留独立。p422/p417、p538/p500的历史错误／审阅范围不同，也保持。

146维度中的两候选组：dim50/dim68证据／引文历史状态不同，dim137/dim207另有review不同，均不折叠，得到**146**。这是保住状态的结论，不是“维度消重已解决”。剩56组66属性副本及两维度组仍可追溯；后续若形成新的明确采用决定可以改变结果，但那已是新输入／新结果。

m13/m14同名同公式但范围、说明、过滤不同，不能折叠；p69/p257字段相同但完整载荷不等也不属于本算法。换成商品、财务或其它系统同样比较这些合同字段，无采购名称分支。

### 5.3 typed引用和保序

登记records、对象properties、内容记录引用、范围recordRefs/catalogRefs、归属、关系端点、公式操作数等**实际形状及消费者**。规则包括旧／新类别映射和局部键命名空间，不能只遍历自由JSON同名key。

- 身份集合的显示引用可以折叠；`path/operands/intermediateRefs`和阶段／计算数组逐位置替换，保重复、顺序和角色。
- 不修改`answer-1/links/p2`等完整来源地址里的子串；不在自然语言里替换ID。
- 未登记引用、别名环、错类别、隔离目标或无法闭合依赖，局部不应用并给准确路径。
- E新别名只命中记录／嵌套属性／页面目录，未命中图和操作数，因此这些图／数组必须逐值保持；不得为“通用重绑”反而破坏8处原回环。

## 六、主对象、内容和行级字段的生产形状

### 6.1 分类不由Renderer猜

对象类型的业务身份与`CURRENT/SOURCE`任务角色、`BUSINESS/CONTENT/OBSERVATION`显示角色分开。共表、状态变化或“明细”二字均不足以决定同异。默认主图把已有从属内容收进所属单据，这是阅读策略，不是禁止底层拥有明细对象类型。

当前Projection可消费`kind=DOCUMENT/DETAIL_LINE`、documentRef及detailLineRefs；`OntologyRefinementMaterial.responseSchemaV2`已容纳内容所属单据/父引用，后继正式视图也保留内容和源路径。不能继续把“新BUILD完全不能表达documentRef”列为待修。`projectWithLocalDetailContent`只接受同任务已解析父对象、无自指/父链循环的LOCAL DETAIL记录，原对象、身份和范围不删除；旧`project`保持producer-v8解释。不同合同/发布分支按版本选择，不据此声称每个历史producer均已使用新入口。后续仍需准确来源与有据归属，不能在网页按名称补kind或把有独立业务身份的内容强行删除。

主从绑定可以有多个业务用途和条件。只有在某一显示范围内有唯一明确父归属的内容面向才折叠；同一用途有多个主要对象不受阻。父归属冲突只隔离该绑定及依赖，不阻断所有主体或强迫整个系统只有一种明细结构。

### 6.2 字段归属的处理

先取已有准确objectRef，再沿contentRefs/contentParent或新合同对应显式绑定找到内容；结合该用途物理行字段、请求／来源位置和已有字段定义核对。字段key相同不自动对应，page列存在不独自证明数据库写入。

- 有正确既有定义：存definitionRef及该定义摘要，当前属性在实际内容区显示原值。
- 只有页面行级输入／观察：保留准确title/key和原文地址，放内容输入区；不造独立属性，不挂作主单单值。
- 定义缺失／多义：列具名缺项，不借另一业务同名字段；已有内容和资源边保持。

E的四目标来自已批准具名计划，程序通用执行而非写死operNumber：订单行量引用o161/p312，入库行仓库沿o209/p11；preNumber/finishNumber只有行级原输入，未生成独立定义。原源码title为“已入库”，模型名“已入库数量”保存在原答，两者不混称。

H将o90/o118分组只因已保存的有限决定、同parent、相容身份／条件、相同保存方法与Vue来源；一个内容入口保两facet和14原属性。没有这样的决定时，即使共代码也不得照搬分组。原商品、仓库、来源行、数量和资源关系按显式端点保留，不做同商品行笛卡尔连接。

## 七、关系说明、数量口径和错误字段

### 7.1 完整关系卡需要合同容纳

每个已有关系键绑定独立说明：具体两端和业务含义、字段连接及必要多跳、引用方向、业务推进方向、条件／约束、动作、结果及可推边界。当前普通fields/name/meaning不等同完整连接。

| 信息 | 同步迁移要求 |
| --- | --- |
| 连接 | holder及其字段、target及其身份字段、各跳角色／出处；无真实DDL不编物理外键约束 |
| 方向 | referenceDirection与businessDirection独立可缺；不能用from→to或中文名称猜另一方向 |
| 条件 | 关系成立、页面选择／查询筛选、保存允许／拒绝、动作触发、后果回写的条件分别归位 |
| 人员／动作 | 已证操作者角色及条件、执行对象、结果；状态已审核不推出真实审批人或完整审批流 |
| 结果 | 保存引用、进度、库存登记、金额统计等按实际阶段说明；代码定义的变化不是一次运行已成功 |

新BUILD／定向补充的Schema必须允许上述准确字段及短证据引用；Parser／采用／保存／Reader不丢掉它们。仅缺一面向时用现有BUILD/PATCH的窄任务，而非重写所有对象／关系。已有有限源码审阅卡可作为历史输入，但作者保持，未审原答不自动变卡。

### 7.2 一量一口径及阶段

量记录owner、量种、基准／本次／累计／来源行角色、取值表达式、来源调用／SQL、过滤、粒度、时间、单位、默认／覆盖、舍入和阶段。相同字段在不同阶段可有不同值；局部变量与表单字段不能混写。

run-4拆分两类首页金额、保ABS为消费变换、9账户分量及5／4操作数，是已有有限源码审阅结果；生产只能采用其可核决定或让实际阅读产生新的提议，不能写“凡账户就补9量”。调用→SQL和完整状态算法仍需独立验收。

E的operNumber错误不是字段缺失，而是把`if(info.preNumber)`中的默认回填说成永久等式；正确p312已在输入中。生产执行具名说明隔离并引用该定义即可，不必让模型再写一句相似话；但新增条件回填业务规则若无现成原答，仍是缺项。

### 7.3 叶字段隔离，不重写业务后像

新受限决定保存`targetRecordRef/fieldPath/beforeDigest/reason/evidenceRefs/definitionRef?`。仅支持已存在的对象叶字段或合同明确的说明字段；数组仍整值保护，不新增通用子元素编辑。原claim保留，DerivedView的有效访问器按处置返回已有定义或缺说明状态；目录、摘要、详情、Markdown／HTML不能一处屏蔽、一处又直接读raw.meaning。

对混合字符串，不正则删错词；如metric0的meaning混入“分母为零”，隔离完整meaning，原formula及两操作数保持有序，单位候选和NOT_ADOPTED不变。无现成正确说明就不生成新句子。隔离错误解释不是证明减法或其操作数正确，也不是模型纠正成功。

## 八、补读、固定槽与采用状态

现有受限纠正已接真实原答、稳定目标、字段/对象子字段锁、三次累计、实际PATCH合成及有限正式采用；四目标真实纠正证明相应通路可用。旧plan-v6/v7本身仍只接BUILD且policy=null，不能混读成PATCH，也不能由此说所有后继均未接。新v2 BUILD有固定targetSlots/sourceRoles，但“从任意问题自动生成策略、current只读/未决候选的通用投影、按当前主张补依赖”尚不完整。以下交接区分已实现的执行保护与尚需通用装配的部分：

    稳定问题／当前实际采用内容
      → 找已发送材料，再查同源已存范围
      → 缺直接依赖时补文；已给而漏读则不伪报缺文
      → 按目标和待修面向生成固定必填槽、来源角色菜单
      → 原模型提出有限增量／PATCH
      → 工程校验＋独立语义审定
      → 局部采用或保留原正确结果及未解决项

当前事实、未采用历史提案、保留原候选和待修面向在输入中分别标识。只给真正缺的范围，正确内容只读；有据挑战走明确correction request，普通补问不得覆盖。

槽位键由输入拥有，不让模型再枚举targetId/facet自由数组；严格拒重复JSON键、漏槽、额外槽。付款／收款这样的例子不写进模板，所有槽从准确记录／面向生成。固定键只是结构保护，槽中仍可能语义漏答或写错。

来源菜单区分“可阅读”与“可支持该角色”；已有页面绑定有来源约束，共享后端不锁成单业务。仅补本主张直接依赖的helper／配置／SQL；不能整类删除异常／工具代码，也不递归取全部框架。

F补helper后，付款7条有限通过而收款仍漏读；必须保留`MODEL_OMITTED_PROVIDED_BOUNDARY`，不当缺源码／NO_LINK／已解决，也不把付款句搬给收款。E八菜单含按需项，默认dispatch=false，不等于要新增八调用。

最多三次是既有稳定记录的**累计物理启动上限**，不是每次新计划又三次。历史、失败和真实预占保持；终态未知不重发、满额只核历史；全批预算、并发、normal/fast等沿明确冻结配置，不借设计换模型或重置额度。没有新业务结论时，不为新Schema或版本机械重读395。

## 九、同一视图、正式版本和HTML

### 9.1 一次派生，所有消费者一致

DerivedView由有效记录、完整审阅上下文和已核计划计算，包含：主对象／资源、内容绑定、有效属性、关系卡、动作／规则／过程、量／指标／维度、显示别名及成员来源、说明处置、准确范围和分层问题。大raw仍在私有存储。

原catalog与原答不可变，DerivedView是可追溯派生结果。当前H有外层采购及内层全景两组消费者，E必须两边修；生产已改为两处都读取同一个派生集合，不各自维护语义副本。历史对照页只读历史，不悄换成当前有效结论。

Scope只使用显式relationRefs及真实依赖闭包。缺显式关系清单时不按同端点补业务关系；来源／资源参照的必要边要有准确引用。所有无映射对象有去向，不因过滤消失。并行边、自环和多角色关系逐条可点，详情先按实际edge key选择角色、字段和有序路径，再关联底层relationKey；不能选中一条却打开共享定义的另一条图边。

### 9.2 保存及版本

新派生信息进入现有目录／refinement及source-map／coverage／admission文件集合。语义载荷、别名、成员面向、作者／原状态和各字段处置都能经Reader重开；只把修正写在HTML不算迁移。

新增字段、BUILD可表达形状、采用操作、私有冻结计划及producer在**一组明确版本组合**内同步；当前v12与v4／v5／v6、所有旧资源／原答严格读取，不静默补成新合同。公共Agent／八步骤、默认Activity／Process和当前存储身份边界不改。

独立的`prepareActualV3`材料入口复用已验证的v2来源选择，在模型可见候选中仅保留准确`key`作为对象身份；各槽的对象端点、归属和方向／连接引用限于已签发的对象key，只有该槽允许新对象时才允许`local:`对象引用，新对象定义key也使用该命名空间。动作targets可引用已签发的对象或动作key；槽允许定义对象或动作时可使用`local:`目标，实际声明及类别仍须由消费者验证。来源菜单的短引用不改变。冻结的fast配置和shared-enum标记复用已有明确fast材料路径，v3保留该source-map标记及共享定义。

首层REFERENCE另有独立的v3解释层候选通路：请求从真实source unit及已登记连续范围签发unitKey，模型菜单只呈现unitKey、源单元及body引用、角色／用途与body内投影范围；物理路径、文件SHA、物理偏移和source身份只保留在私有登记表，Validator按同一投影核对菜单。若同一物理路径的已存bodyOrigin含文件SHA，非空locator文件SHA必须与之相符；不同路径不继承该SHA，缺少独立摘要时登记本身不能证明文件字节。模型以场景别名及方向表达关系，原始回答不写程序生成的typed端点或复制引文。独立解析值绑定原答和来源映射摘要，B使用真实R结果的解析端点及原有valid-reference和来源匹配门。该单元当时尚待定向测试；后继直接与正式来源核验有限通过不等于全部业务正确或准入。部分Java／XML的既有locator有准确path及连续范围但未记录文件SHA：有准确unit、body、物理和投影范围时仍可登记，缺失的文件SHA保持缺省，不以片段摘要冒充文件摘要；若已有文件SHA则严格保留并核对。独立核源接口按真实manifest任务重建单元登记，核对同源snapshot，并从已核Step01文本集中按同path逐段比较实际UTF-16内容；已有文件SHA时还要对实际文件摘要核对。当时该接口正式执行/Publisher/fresh Reader仍待完成；后继`verifyIssuedEvidenceUnits`及有限正式交付已接独立比较，不再列作当前全部未接。新旧版本仍分别核其真实来源。缺失范围、错body或越界仍须阻断。本段只记录当时resolution尚未正式贯通的边界；后继有限正式回执独立拥有通过范围。旧R-v2与B-v2仍保持各自合同，不据新路径通过重解释旧答。

v3材料侧已实现代码单元证据：模型只选择该槽允许的`supportSourceKeys`，support为封闭的`{sourceKey}`，不再填写quote。`resolveIssuedUnit`按真实任务source-menu短key定位已登记的连续块，复用现有选材、物理范围及locator检查，返回实际正文、UTF-16位置、源版本及任务归属。正文不得通过搜索业务主张或模糊名称生成。回执`REGISTERED_CONTINUOUS_UNIT`只表示登记与连续范围自洽；调用前及采用时仍须由同源冻结Reader核原始字节，不等于断言语义正确或正式准入。可阅读但不允许支持当前槽的单元仍不能作为该槽依据；旧v1/v2引文合同保持。

**R3 scoped 输入的端点交接：**已经核验的 scoped catalog 中，一条 REFERENCE-v3 原答可用别名描述固定场景两端；直接 publication 视图按该答及其实际 source-map 的签发地址计算 typed 端点。scoped refinement 输入保留相同原答和 source-map，并在 canonical record 的 `privateMetadata.referenceResolution` 内仅携带该计算的关系端点、版本、任务、原答 fingerprint 和 source-map SHA；不改写模型原答、不复制源码正文。Fresh 投影先核原答摘要，再核任务、原答及实际 outcome source-map 的绑定，才用端点连接同一 canonical 目录；CURRENT／SOURCE 的方向继续来自原答和签发映射，不按名称猜测。该交接仅供候选显示，不能作为来源核验、业务正确或采用证明；正式 Publisher／Reader 仍须从已核验 publication 重建并比对输入。旧 R1／R2 的记录保持空 metadata。本次直接测试与正式重开状态见下方验证边界。

**当时v7/旧发布路径的静态审查边界（历史）：**本轮改动前的正式 scoped refinement `publishScopedRefined`／`publishScopedRefinedV2` 与 v7 `publishBusinessView` 均经 `reopenScopedRefinementBase`，要求父 receipt 为 v4 且独立重建输入；受保护 v6 也通过 `openScopedRefinementBase` 要求 v4。旧非 scoped v3 的 `publishRefined` 两个入口绑定 v2 父，并使用 `readCanonical`，不走本次只修改的 scoped R3 metadata 路径。CheckpointReader 的 R3 round-result-v3 仅可属于 v9，且必须有 sourceReader；v4 自身的 REFERENCE 答按旧 v2 合同核验。需要注意，v4 BUSINESS_BINDING catalog 的前置目录本身允许 v9 REFERENCE prerequisite，不能单凭父 v4 就排除 R3。但上述旧正式 Publisher 的独立重开使用不带 sourceReader 的 CheckpointReader；v6 的相应重开亦不带 sourceReader，因此该组合在这些发布入口遇到 R3 前置时被拒绝。v7 未绕开此门。Reader 的 scoped 验证亦重建父并比较输入摘要，不应静默重算已有结果。

这个结论只针对上述源码所限定的旧正式发布路径：按这些静态门，尚未支持产生含 R3 的 scoped refined artifact，故当前新 mapping 首次覆盖该新增路径；不是对其他程序、手工产物或整个文件系统的不存在证明，也不是实际历史重放测试。若未来发现存在另一路合法旧 R3 refinement，或新代码先放开旧 producer 的该父路径，必须按保存的 producer／输入版本显式选择旧无 mapping 重建与新 mapping 重建，并继续核原输入摘要；不能依据字段缺失猜版本或重算覆盖。父任务已报告 Java 编译、16 项 Fresh 与 2 项 history 控制 GREEN；same-key Runtime及正式链在该次静态快照时尚待验证；后继已经有有限正式交付，不将此历史快照列为当前同一待办。

上述材料侧当前20项直接检查通过。v3 Overlay已增加独立候选校验：模型可见候选与私有任务逐项比对，并按冻结输入canonical目录核任务、类别、路径、响应指纹和来源面向；槽目标及其候选也须吻合。准确既有引用不要求复制对象；本地引用只能指向同槽已声明且类别正确的对象。代码单元支持解析为只含来源与连续位置的元数据回执，不在关系中重复保存正文，也不提升为独立源码复核或语义采用。该Overlay当时尚待定向验证；后继已有限接入并验证声明/来源/正式链。此处保留当时边界，不能代替后继回执，也不扩大为其他类别和所有来源均已正确。

新material／response-v2使用独立`refinement-v2`提示词及输入拥有的固定`targetSlots`；每槽只开放请求的记录类别和该槽`supportSourceKeys`，模型只看到面向、请求类别与来源角色；完整目标引用留在私有source-map。未提供槽位时，BUILD使用根部请求类别数组。`readRequests`仍使用可阅读的来源菜单；明确的scoped-fast入口沿用原有严格配置边界。对象承载单据／明细分类和可空父引用，关系保留两种方向、有序字段连接及操作范围条件。响应经现有Provider严格校验和私有保存；Overlay将每槽新记录及其类型引用放入独立命名空间，并保留原目标引用，仍为未采用提案。明细须绑定已知单据；方向和有序连接中的对象引用须指向已知有效对象。结构合法但引用无效的记录单独隔离，状态为无受支持增量却包含记录的槽整体隔离，保留原答及其他独立槽。旧v1 Schema与提示词不变。该单元的直接验证及正式贯通状态以迁移计划进度为准。

<a id="新运行的非零v2接线合同已实现有限直接验证"></a>
### 需要新阅读的正式执行合同（有限直接验证）

首层scoped SINGLE／CATALOG的`start`可显式选择`--service-tier fast`；省略保持现有default，非scoped或其他值拒绝。选择冻结在v12已有`useExecution.executionBinding.serviceTier`中，execute从冻结身份重建相同绑定并选择现有fast Provider；命令行不能在执行时替换它。实际Provider参数、冻结身份和无参数的旧default均须直接验证。独立新识别batch使用独立journal；它不修改或清空旧账本，也不将旧目标追加纠正机会。此入口已接线；修正fixture后直接测试覆盖baseline RED、当前实现GREEN、两种实际Provider参数和非scoped拒绝。

新识别的同源、已完成typed或mixed scoped CATALOG producer-v4是唯一父结果；仅COMPUTATION的scoped-base-v1暂不走本v6入口；新的LOCAL结果通过该父结果的真实prerequisite链绑定，旧v7人工视图和旧答不参与新输入。新`ontology-refinement-plan-v6`及`model-job-execution-config-v14`独立选择非空BUILD与material／response-v2，不改变v4／v5计划及v12／v13冻结文件的解读或拒绝条件。继续核父运行、sourceBasis、manifest、scope、source menu及原始额度账本；不能重置既有启动或纠正账本。模型配置必须绑定已冻结的模型、reasoning、`serviceTier=fast`及`fastMode=true`，经现有scoped-fast Provider入口；prompt、Schema及实际材料摘要必须同冻结配置重开核对。

v6计划字段沿v4，四个历史导入／审定引用均为null；每个任务沿用scoped `task`及签发的`sourceMenuReceiptSha256`，另有非空`targetSlots`对象；本新回答入口不接受`exactReuse`，旧答仅作比较，旧v4精确复用合同不变。每个槽沿现有v2封闭合同含`targetRef`、`facet`、`requestedKinds`、`sourceRoles`；槽键非空且唯一。`targetRef`须逐字段等于父结果重新生成的canonical candidate的唯一`sourceFacets[0]`（`sourceKind/taskRef/category/path/responseFingerprint`），`facet`须等于同一候选的实际`record`；不能由调用者声称审核状态或通过名字补身份。typed／mixed CATALOG已验证的LOCAL prerequisite记录和当前stage记录均可作scope内目标；目标task与实际来源task可不同，二者都必须列入该task的`scopeTaskRefs`并分别核身份，不因此断言业务同一。来源键必须来自当前stage任务重新签发并核验物理原文的菜单，`supportSourceKeys`是`readableSourceKeys`的子集，角色只能引用可读键，槽请求类别须属于任务的类别。模型只见既有v2公开槽面向及来源角色；完整目标引用留私有。无目标或来源无法准确绑定时拒绝该任务，不猜测或自动SAME。

执行继续使用既有Budget、BusinessRefiner、Overlay和scoped Publisher；成功原答、未采用候选／隔离项及每任务的实际输入、Schema、source-map和槽绑定必须能在新进程独立重开核验。沿现有五文件和v2 payload schema增加独立producer-v8；私有source-map行引用`refinement-reading:<taskKey>`，值为`ontology-refinement-reading-evidence-v2`、`taskKey`、实际保存evidence顺序`sequence`、已验证`actualInput`、完整`readingResult`及实际`rawSha256`（`sequence`从0起非负、唯一、连续（按实际保存evidence计数，不为未保存项留空号）；Publisher与fresh Reader按该顺序重放，不能依赖source-map的key排序。旧v1单任务沿旧规则读取，旧v1多任务保旧读取与原Overlay比较，不声称排序证明原执行次序；混合v1／v2拒绝；完整raw才有摘要；失败／未启动的缺失或不完整raw保留真实状态，不能造完整原答）。现有reading-result保存实际request（含模型可见材料和Schema）、response、任务和私有source-map／slot；`actualInput`保原bodyStore／sourceUnits以便fresh Reader复用现有物理源码验证及v2工厂重建出站请求。v8的catalog、refinement和source-map含完整候选／原答／路径材料，输出策略固定为`METADATA_ONLY`；公开HTML／Markdown只从核验后的安全业务投影生成，coverage和admission保持path-free。Publisher必须核raw与结果并保留所有父记录；fresh Reader须逐行核任务、实际raw、请求／响应、目标／来源与父结果的绑定及提案，不能把既有v5的`UNVERIFIED`新来源标记冒称已验证。原v5的producer和Reader规则不变；若Reader缺少物理源码验证所需依赖，须补明确可核交接或停在缺证，不降低守卫。一次scripted Provider的真实CLI测试已覆盖新父→v6请求→v8发布→fresh源码Reader、raw／目标槽／未采用提案重开；见本轮直接测试记录。这不证明真实业务结果或所有边界已通过。

候选`NOT_ADOPTED`及`WITHHELD`不因Schema有效或投影而升级。正式采用仍需已有受限审定链；旧`htmlRefined`从明确对象和端点画基础图；新v8走候选投影及既有v6模板。新图须在v8 Reader验证input及effective后，以纯候选投影适配既有v6模板，不调用旧BusinessViewImport。投影从完整records及completeRecordDirectory取得typed owner／endpoint（不能只依canonicalCandidateMenu，其不覆盖全部属性和身份），由精确`task/category/path/responseFingerprint`生成地址；LOCAL `parentEntity`／`ownerEntityRef`、REFERENCE的typed endpoints按显式引用机械连接，新BUILD的字符串引用只在各自namespace内解析。无法闭合的引用保留具名issue，名称相同不合并、不自动SAME。必须验证完整对象／属性、关系方向及有序字段连接均来自同一新运行已保存记录；不能套用旧人工视图或只以基础SVG冒充完成。scripted CLI已核双任务v6和后继单任务v7发布／独立重开，纯投影检查已覆盖同名不同身份、准确owner／固定binding、明细父归属、平行关系与重复字段顺序。实现完成与业务语义正确分开报告。

**独立审查修复及当前验证：**v8 Publisher在父reopen前拒绝scoped-base-v1，Reader亦要求scoped-base-v2；canonical候选可选非空role由CLI与Reader共用严格身份／record／sourceFacets匹配。Publisher安装前核实际raw摘要、response、槽、请求及按sequence重放Overlay，fresh Reader继续独立重签菜单和物理源。双任务scripted CLI的role／raw／response／slot／sequence／proposal与父类型反例已通过；测试曾错误要求公开私有evidence字段，订正后在`review-deltas-v8-direct.log`取得1/1 GREEN。技术记录不冒充业务缺口及固定owner的最终纯投影检查在`fresh-view-final-direct.log`取得3/3 GREEN。共享枚举的新旧CLI兼容检查在`shared-enum-cli-direct-validation.log`再取得1/1 GREEN；不据此声称真实业务语义验收通过。

REFERENCE v2的`entityDetails`属性和identity按该任务已保存的`useFirstEntityCatalog`与准确entityKey绑定，不以名字补挂。relation、reference与handoff按同一实际binding路径关联；v8专用安全数据及详情显示identity／字段、instanceLocator、carrier／cardinality、方向与字段，不公开原答／引文。scope是标明来源任务的阅读分组：成员以准确taskRef的已登记记录／objects／relationRefs为基础，仅补该任务关系已明确引用的端点对象；key为taskRef摘要。标题优先唯一非空process.businessName，无process标题时才使用唯一action.businessName，多标签不猜；无来源的scenarios保持空。对象最终快照、records与normalized在挂载后生成。除下述已知COMPUTATION技术类别外，未映射登记类别仍生成`UNPROJECTED_REGISTERED_*`待核问题，不能视为已确认业务错误；更多边界仍待复核。全部候选仍为未采用，历史v5／v7解读和原答保持。

本轮v8展示有两项有界修正：LOCAL指标缺`businessName`时，展示名称取同一已保存记录的非空`businessQuestion`；公式详情字面保留已保存的`operator`、`explanation`和安全的`binding`结构，不推测或重写计算。已有v6模板的公式文本只能读取`formulaLabel`或`formula.expression`；只有真实保存的可读`formula.expression`／`sourceExpression`可作为公式，若只有`explanation`则单独标为“计算说明”，operator另行显示，缺数学表达式保留缺项，不能把说明冒称公式或拼造operator与操作数。新增公开字段沿v8的递归净化处理，保留安全绑定的kind／expression和允许的上下文，不公开引用中的私有sourceRef、物理路径、全文、证据或raw。

来源scope的局部图由该scope已登记的`objects`及显式`relationRefs`从同一全景图挑选；仅为已选关系补其原图中真实端点，未解决关系不臆造。每个scope写出独立`view.graph.nodes/edges`，包含明确的空图，以免v6模板回退全局节点；平行边、方向与已有明细折叠不变。v8公开scope同样使用fresh字段净化。此变更只影响展示投影，不改模板文件、原始回答、目标、来源证明或准入；最终源码状态定向测试11/11通过（`fresh-display-final-source-state-green.log`），真实run普通CLI导出exit0，100个scope的显式节点／边逐项守恒，采购分组在浏览器显示5节点／4边。没有将此有限交互扩大为全部业务语义通过。

本轮有界修正已接线：仅当登记记录确属`COMPUTATION`任务且类别为`queryResults/queryFilters/queryJoins/queryGroups/calls/arguments/transforms/branches/algorithmCoverage`时，不将其作为未投影业务问题；父结果及完整技术记录仍由既有私有产物保存，其他业务类别的未投影或未解析关系继续列issue。v8候选详情同时按字面显示已保存的单数`field`和`mechanism`，不从名称推断字段流或业务含义。真实浏览器已核财务billId、调拨another_depot_id等保存字段可显示；缺条件、动作或结果时保留数据缺项。SVG重叠造成实际鼠标命中其他节点的边界仍开放，关系目录与精确键盘激活可准确打开，不声称全部图边鼠标可达。

**版本边界：**旧plan-v4／config-v12非零任务仍选择v1；plan-v5／config-v13只接零阅读的已审历史视图，继续拒绝非空tasks。新plan-v6／config-v14独立选择v2，并经受限目标／来源装配、真实原答及提案发布和fresh Reader交接；首个scripted Provider CLI直接测试已通过。它不启用历史八项菜单或自动审定，真实新运行的质量以实际结果和复核为准。

<a id="v2-响应-schema-的共享枚举表示"></a>
### 审阅响应格式的共享枚举表示

`ontology-refinement-plan-v7`与v6计划字段和任务内容完全相同，只用新的`schemaVersion`明确选择共享枚举表示；相应`model-job-execution-config-v15`仅绑定v7，仍使用相同v2材料、v2原答、fast Provider和producer-v8。v7的私有source-map写入封闭标记`schemaEncoding: "shared-enum-defs-v1"`；无标记的旧v2继续逐字生成原inline Schema，未知或非字符串标记拒绝。旧v6／v14计划、排队运行及旧v8结果必须能按原输入、Schema和source-map精确重开，不能通过新默认值重解释。

新表示先按既有规则构造完整v2响应Schema，再仅对重复且逐字段相同的字符串枚举建立确定性命名的根级`$defs`，原位置以本地`$ref`引用；每个枚举仍包含原来的完整有序键和完全相同的允许值，空集、槽支持范围、必填字段和closed object语义不放宽。源菜单签发及物理正文核验、模型可见输入、引用键、回答字节及候选投影均不改变。生产发布器与fresh Reader依据持久化标记重新构造并逐字对照请求Schema和source-map，再照常核原答、来源、槽与Overlay；去除或篡改标记不能将新答伪装成旧答。相同计划和材料必须得到相同定义名、Schema字节与请求指纹。

范围测试须覆盖大来源菜单与不同槽的不同支持子集：压缩后的完整根Schema接受旧Schema接受的合法回答、拒绝相同的未知来源键，且完整`$ref`解析在实际Provider验证器及Overlay中成立；旧无标记样本字节不变、重复准备与新进程重开一致、marker／schema篡改拒绝，v1不变。实际总请求大小应同时计量指令、材料与Schema；缩短Schema本身不证明模型上下文容量充足。

**待后续评估，未实施：**当前v7仍按每个locator保存独立`originalBodies`及`bodyOrigins`，与本轮已启动的预检表示一致。已测四个来源菜单分别有416／249／181／211个locator，对应86／81／57／63个物理文件；保守估计重复字节分别为8.45／3.54／2.37／2.80 MB，这说明存在重复，但未证明其主导内存占用。后续若需要优化，可在明确的新版本中按精确`(path, sha256)`复用原文，令`originalBodyRef`由该二元组的canonical摘要确定，每个任务对同一文件只保存一份原文和origin，各locator保留独立的source／block／body引用及物理范围。不同路径即使字节相同也不合并；菜单签发及独立物理来源验证不得放宽。由于`originalBodyRef`也出现在模型输入，既有v6/v7冻结请求必须按原字节重放，不能静默改用共享表示。实施前须从真实CLI装配两个同文件locator，验证各自范围、不同路径、物理来源篡改和fresh重开。

当前有限验证：416来源／两个不同支持槽的3项直接检查及v6双任务→v7单任务→v8发布／fresh Reader的1项检查通过；后者已加入v7真实CLI artifact断言，在最终23项出处／Schema／CLI组合中1/1通过，不沿用仅手构Reader的旧证明。四个真实计划Schema由352029／215711／457703／525977B降为38913／27116／33239／33626B，模型输入及完整键未删减。真实v7运行`afdfdfeb7c47a06b3fad061d9d71c63a8da3b1237f13af1fa7613aefacedc08f`已正式发布4份完整新Luna回答，实际完整输入519710／541947／1107598／1083356B；4份结构通过不等于业务修复通过。此前正式CLI的HTML查询失败、私有wrapper成功的历史保留；修复下述重放比较后，普通CLI在独立新进程exit0，生成11,421,545B HTML，耗时2220.55秒、峰值RSS9,233,686,528B。此为工程导出通过，不是内存目标或全语义通过。

真实公共CLI的私有诊断栈定位到v8 Reader的重放catalog精确比较；针对55份已发布源码审阅收据，按对应任务的source-map独立重放发现其中8份仅`location.blockRef/sourceRefs/blockRefs/registeredHints`顺序不同，其他位置字段包括文件、摘要和偏移均相等。这不改变任何原件或准入状态。新v2引文定位按已签发`readingBlocks`数组顺序迭代，旧v1定位入口保持原行为；历史v8只在已完成物理源码、出站请求及目标绑定核验后，允许未采用候选的`sourceReview.receipts[*].location`中上述字段表示同一组完整注册对的不同次序。每个hint须唯一映射到sourceRef／blockRef对，保存的hint无重复且集合与重放完全相等；sourceRefs和blockRefs须是保存hint序列中对应分量的顺序去重，blockRef须是首项。其余location字段、收据顺序以及所有业务数组、操作数和整个catalog的其他字段仍按canonical精确比较；不得全树排序或复制整树，也不能接受缺失／新增注册、配对碰撞、错误文件、摘要或范围。直接反例RED为4项／1失败；最终23/23 GREEN及真实普通CLI新进程导出通过，证据分别在`v2-source-proof-replay-green.log`与`final-html-conservation.json`。

真实回答暴露新的引用合同边界：candidate菜单同时含`key`与`shortKey`，通用提示未明确已有对象的唯一引用，Schema仍允许自由字符串。当前TaskSpec与Overlay接受的是`candidate.key`；不能将`shortKey`作为现行对象引用约定。采购模型用了中文对象名、调拨用了未定义局部名，不能由程序按名称自动补成已接受引用；Overlay还要求端点实际存在于有效对象目录，菜单存在不等于已经物化。该类记录隔离、原答保留，typed引用的发送与消费尚未闭环。另34份首层B的实际Schema固定绑定项均为0，原答`bindingResults`为空，不能计为34次业务量绑定成功。无可用前置、已证无关系和模型漏识别必须分开；后续先补空任务不派发及引用协议反例，不为凑结果虚构关系。

[后续薄整改设计](../../plans/evidence-ontology-fresh-recognition-thin-remediation-design-20261029.md)正在实施。旧实验及零模型回放接收完整审阅决定，而新v8仍是未采用候选投影，不能把两者的成功范围等同；新回答的引用、内容分组及局部纠正须绑定本次原答和来源。请求准备已移除额外的1,000,000B门，保留profile配置字节上限和本地Provider的1,048,576 UTF-16代码单元上限；容量异常携带具体门及实际测量的防御性副本。空BUSINESS_BINDING选择的独立结果构造器保留输入指纹、上下文、来源证明与测量，状态为未派发的依赖阻断，不等于已证明NO_LINK。上述构造器和容量回执尚未接通新版本执行、发布与fresh重开，现有历史结果不改写；集成验证以实施计划为准。受影响任务选择的内部上下文校验有序唯一子集，CLI scoped start可将显式非空选择冻结到独立config-v16，并按真实manifest和阶段校验；完整已签发范围、receipt及其hash保持原义，历史构造器以空列表表示不筛选。v16的配置校验使用独立版本及封闭字段，不改变v12解释。限定的mixed CATALOG计算任务子集已接入执行、v9五文件发布及coverage-v3和fresh结果读取；发布保留完整范围，实际stage与结果严格等于受影响子集，视图从已核原答与真实前置派生候选而不制造细化计划或预算。该通路尚待定向集成验证和coverage-v3策略登记；其余v16阶段在准备和Provider之前以`AFFECTED_TASK_EXECUTION_UNAVAILABLE`阻断，不会静默执行全范围。

既有零模型生产迁移批次的实施组合为：私有执行配置v13、具名refinement计划v5、`ontology-reviewed-view-plan-v1`、`ontology-derived-view-v1`、五文件schema v3及producer v7；新整理material／response为v2，使用独立`refinement-v2`资源。原input-v2、reading-result-v1、公开请求／输出及原protected纠正合同保持。该批直接测试及正式重开已有限通过，由[八单元迁移计划](../../plans/evidence-ontology-business-view-production-migration.md)拥有；它不等于以上v6／v7真实新阅读或新业务审定。

v4 scoped分支当前拒绝privateImport／historicalReplay的约束保持；v5／v13以独立分支核验历史父结果、真实原答、完整状态、已接受决定和冻结来源后构造内部VerifiedViewContext。不接受调用者提交的`available=true`或`VERIFIED`字样作为来源证明。空阅读任务走既有零Provider路径，不清零历史预算、未终态预占或三次纠正账本。

未知新操作不能退回宽applyWire，旧版本不因缺新字段自动启用新SAME／说明隔离。sourceBasis、scope、baseline、原答、决定、提示和Schema摘要均绑定真实准备；同次不可变验证可复用，新进程独立来源核验仍执行。

### 9.3 指定模板和公开来源

沿用户确认的v6模板：全景在首位；对象点击显示属性和已有内容；关系显示含义、字段、条件／约束、动作和结果；指标／维度等独立列表可点。原定义facet不当主类型重复列出，商品／仓库联系不因收明细丢失。模板只是Renderer，不能从固定展示句子补业务。

V7 Renderer的HTML和Markdown使用同一公开字段投影；HTML使用独立V6结构资源，两者直接读取同一已发布DerivedView的`effectiveCatalog`和`presentationData`，保留显式范围引用、关系标识、每条图边的角色／字段详情，以及已有的有序中间对象和路径（包括重复项）；不推断缺失的路径，也不嵌历史HTML或在模板中补业务事实。公开页面仅投影允许展示的字段；已验证的`presentationData.latestReviewed`逐条按范围列出原句、面向、作者与安全来源标识，可点开查阅。来源中的不透明typed引用不按名字或裸键猜测关联；私有raw、路径及审阅收据留在原有私有存储。实际全目录和交互验收以迁移计划的验证记录为准。

已有23条原答增量单独核其四个真实请求、完整raw、started／terminal、Schema和已采用收据，再按原unitRef／sourceRef与PreparedReader核36处原文。文件全文SHA和片段bodySHA分别按原字段含义检查；已声明的历史行标签／CRLF表示只作可复算机械还原，不调整业务句子。公开列表保原句、范围、操作、作者和安全来源标识，完整raw／quote留私有。若旧来源范围key不能与当前图范围建立准确对应，就在原声明范围的语句清单中展示，不按中文关系名或裸局部key猜挂到另一关系。

计数分别注明逻辑任务／物理启动／原答／原定义／当前主对象／内容入口／关系定义／图边出现次数。审计页给安全作者、来源版本及各成员出处；全路径／完整raw不公开。真实业务问题、模型漏读、历史引文问题及已处理历史分开并去重，不让警告淹没业务视图。

### 9.4 关系线、标签及真实鼠标命中的薄整改（设计，尚未实施）

**目的与范围。** 使用当前正式目录和原v6交互结构修正错点、标签重叠及画布截字；不改本体身份、端点、条件、采用状态或来源。不恢复旧整树，不重跑395项，不调用业务模型。现有六类箭头、全景/主题/类型切换、属性、内容及关系详情继续保留。本节是显示层设计，不恢复已收口父计划的条件语义迁移。

**已查明的输入和故障。** 当前正式v25（run `8b0abaf356243d844550e49ccdf3ba60e370343777b43125d099b298da1fee26`）及其2026-11-02正式HTML，经只读对照67图1462次边出现、195条关系的身份/端点/方向/标签，正式值与HTML内嵌值一致。58条binding边有各自记录，不当作缺关系。这个核查只证明交接一致，不代替业务语义验收。

- 付款场景的当前关系 `current:1524d67e5ac94138efec5ccf2542338de27e12fee5dfbe720dc0db0ae57460f0` 原端点为付款分配明细o77→采购入库单o188；依已有`o77.contentParent=o70`，图边 `current-edge:68935b8da0d8ad17ea1c3a08db74e55e2c3ce2f3242092b576a96162fac50827` 显示付款单o70→o188。这是已保存的内容折叠，不是网页猜父对象。
- 后绘制的l3为采购入库商品行o209→商品o379，图中折叠为采购入库单o188→商品o379。实际浏览器在付款标签中心的命中栈中，首项是l3透明path，下一项才是付款标签；真实鼠标打开l3，聚焦付款关系按Enter打开正确详情。
- `business-view-v6.html`的`draw`逐边绘制可见线、16px透明点击线、文字，后边的透明线可盖住前边文字。标签位置来自节点中心估算，不来自实际裁边后的曲线；本例曲线参数中点约y=24，而标签基线y=37，进一步造成错认。
- `labelBend`仅避节点、不避其他标签；测量使用关系原名而显示可能使用边的role/name。避让失败返回原位置，未保证仍在画布内。画布只按节点网格计算，不含弯曲路径及文字边界。这些是显示程序问题，不用新业务答案修复。

**方案取舍。** 单调`pointer-events`或只加点击框无法解决标签偏离及互相遮挡；换图引擎/重做全景布局扩大范围。本轮建议沿用原生SVG，以已有`getTotalLength/getPointAtLength/getBBox`完成有限定位、测量和分层。先做只改JS/CSS的独立展示副本验证；正式接入在显示出口追加版本化展示处理，不原位修改旧v6及其摘要。

**输入、处理、输出及消费者。** 输入为已经核验的完整公开HTML/同一公开dataset、当前图范围和原准确边标识。展示处理仅产生DOM几何、样式和鼠标命中区；详情继续按`graphRef+edgeKey+relationKey`的准确组合读取当前图的原边/原记录。输出为同一业务数据的新版展示，消费者为浏览器；目录、Markdown、模型阅读、原始记录与正式准入均不被重写。

实施约束：

1. 先绘制全部路径和路径命中区，再绘制节点及标签层；标签不再夹在每条边的路径组内。每个标签保留准确边和关系标识，只有一个键盘焦点入口；不能因分层制造双份关系或重复Tab项。节点文字不被路径遮挡，标签避开节点。
2. 一次确定实际显示文字（边name/role、再回退关系名），定位及测量使用同一字符串。用实际path的位置作为标签锚点，再按文字真实边界进行少量确定性偏移。标签必须仍能明确归属于对应曲线；较大偏移需要短的展示引导线，不把标签挪到另一条线上。
3. 用原生SVG文字边界生成有留白的标签背景/命中框。文字、背景和路径点击均携带同一准确边标识，不按中文名查关系，不从同端点边中取第一条。背景优先于下面路径接收点击；线交叉处仍通过标签/键盘/高亮确定目标，不承诺一个像素同时打开多条线。
4. 有限位置候选只调整展示几何；平行边、反向边、自环和不同角色分别保留。密集范围无法同时放下全部文字时，保留所有边及完整目录，使用已有范围筛选及选中高亮；不得删边、合并本体或改变业务标签来制造无重叠结果。
5. 对长对象名按实际框宽换行，保留完整名称。适应画布范围包含最终路径、节点及文字边界和留白，不再只按节点格子估算；缩放、筛选和切换范围后使用一致规则。

**最小文件边界与历史身份。** 第一份展示副本只依赖已保存正式HTML及独立展示处理资源，不需要Java重开或模型；业务JSON脚本字节必须完全保持。正式接入候选位置为`runtime/OntologyArtifactReader`的HTML出口及一个独立、带版本的展示资源，直接测试扩展现有`ontology-business-view-v6-interaction.test.cjs`。该Reader中所有`htmlBusinessView`出口需统一核对，不只命中某一个producer。`OntologyBusinessViewImport`会核三个历史class及v6模板摘要并精确回放，故不得覆盖旧模板、改旧摘要或直接改受保护Renderer来放行；新显示版本只影响明确选择的导出，历史精确导出仍可复现。具体生产接线需获实施批准后按该小边界核定，不借显示修正引入新的业务producer或重新发布业务目录。

**验收。** 优先复用当前付款/采购/调拨真实图和既有JS测试；现有测试直接派发事件，只能证明详情映射，须补真实浏览器命中：

- 在付款场景点击目标标签，打开的必须是准确的当前付款关系；邻近l3仍打开商品关系。Enter/Space、缩放、六类筛选后身份一致。不能只检查弹窗是否出现。
- 采购截图中的长对象名、顶部关系标签不被画布切掉；显示文字与其所属线有明确对应。调出/调入、同端点不同操作、计算输入边、自环均单独可点。
- 67图的原节点/边标识、端点、方向、role、路径和有序操作数逐值保持；内嵌JSON字节及全部原答/来源摘要不变。四条修复、三对采用及所有非目标记录不变。
- 分层后的测量失败只回退展示位置并保留准确目录选择，不触发补读/识别或修改业务数据。不声称有限避让能解决任意规模图的全部交叉。
- 展示副本验证为零Java、零Provider。获批正式接入后再做一次定向正式导出和实际点击，记录实际耗时/峰值内存，不重跑395项，也不为每张图启动JVM。

### 9.5 库存支持对象与仓库的边界（实际核查及显示原则）

Palantir将object type定义为真实业务实体或事件的类型，property为其特征，link type为两类对象的联系；并未规定“关联仓库的记录必须全部变成仓库属性”。有源码表也不足以直接成立业务对象。判断依据是业务含义、实例身份、粒度、被引用与独立处理方式，不是名称中是否有“明细/记录”。官方依据：[Core concepts](https://www.palantir.com/docs/foundry/ontology/core-concepts)、[Object types](https://www.palantir.com/docs/foundry/object-link-types/object-types-overview)。以下是本次核查，不是程序新增的采用决定。

当前正式o23“商品仓库当前库存记录”定义为按商品和仓库读取/更新的当前数量与成本单价快照；o34“商品序列号库存记录”定义为带商品、仓库、序列号、入/出库单号及售出状态的单件追踪记录。二者均已在`displayRole=SUPPORT`及`presentation.supportObjectRefs`，不在27个`mainObjectRefs`中，且无`contentParent`。因此网页没有凭空生成这两个类型；“看起来与主业务同级”至少包含当前模板同样式平铺的问题。

追溯已定位到继承的`semanticState.reviewedKnowledge.semanticSeed.inputs.original.objects[1,2]`，两个定义、身份及SUPPORT分类与当前一致。但其现有`memberEvidence`为`HISTORICAL_VIEW / SOURCE_CONTEXT_UNAVAILABLE`，尚未定位可核的首次模型raw；保存种子中的`original`不是“已认证模型原答”的别名。故本轮可确认“独立类型来自历史输入，不由绘图拆出”，不能宣称“首次Luna原答已核正确/错误”。这项是历史定义溯源边界，不由SVG修复消除。

- 当前库存的粒度是商品×仓库的状态，不是一个仓库单值的“库存数量”。o23.identity保留按material_id+depot_id查询和记录id用于更新的事实，不能将查询组合提升为已证复合唯一约束。已有l61关联仓库与当前库存，l1关联商品与当前库存。
- 序列号记录包含单件追踪状态和入/出库业务联系，不能仅因有仓库字段就删掉其身份、单据联系和状态。是否等同“可跨仓移动的实物单件”需另有生命周期依据，不能从序列号名称推断。它与仓库的完整关系是否已输出须单独核对，不能由Renderer根据某属性名自动补边。
- 本轮已核的序列号直接关系连接商品及入/出库商品行，未见o34与仓库o324的直接关系；已有仓库属性不等于这条关系已交付。冻结`SerialNumberService`入库逻辑保存depotId，但查重使用商品、序列号、未售及未删除条件，不含仓库条件。若后续需要完整仓库联系，应在整理层形成带来源和操作范围的关系/展示决定，再由图消费；不能把它补成“仓库独占所有”或借此修改现有查重口径。这是关系表达待补的可能范围，既非已证实体错分，也非单靠划线能解决。
- “有关联”“作为仓库详情可查看”“只属于仓库的内容”是三个不同决定。用户要求framework从阅读输出中明确识别层级，而不是人工指定两个库存对象归仓库。归属判断及可折叠范围必须由通用阅读合同产出并有据采用，见9.6；Renderer不猜父对象，人工展示选择不能代替业务判断。

本节后续核查应分别报告：原答已输出的业务含义、二层已有分类/归属、正式关系是否缺项、图是否展示已有边。仅凭本截图不能断言初轮识别错误，也不能以展示交接一致证明本体语义已全部正确。

<a id="96-阅读输出驱动的通用对象层级与展示修订设计尚未实施"></a>

### 9.6 阅读输出驱动的通用对象层级与展示（既有事实及有限新合同已迁入，真实新阅读未验）

**目标及被替代方案。** 对象是否独立、是否为其他对象的组成内容、只是有关联或共同描述一种状态，必须由阅读结果明确回答；第二层输出足够结构化，程序据此整理和展示。先人工填“两个库存对象归仓库”，再改图的方案不能证明framework能力，撤出当前方案。仓库仅为真实验证用例，不是提示词答案、程序特例或预先固定的parent。

**当前缺口。** 首轮`OntologyUseWireContract.entity()`已有`responsibility/instanceLocator/behavior`、`CURRENT/DETAIL/PARTICIPANT/GENERAL`任务角色及`BUSINESS_ENTITY/SUBTYPE/BUSINESS_ROLE/GENERAL_SUPPORT`、`parentEntity`。任务角色、类型继承、内容组成及普通联系尚未被这些字段明确分开。后续`OntologyRefinementMaterial.upgradeV2RecordSchema()`的对象kind只允许`DOCUMENT/DETAIL_LINE`和单个`documentRef`，不能将通用库存、人员、商品、资产等都塞成单据/明细。`OntologyRelationSemanticCompletion`能消费有限父声明，但不是通用业务归属判定器。不能声称现有输出已经完整提供所需决定。

[全目录分层核对](../../reviews/evidence-ontology-semantic-vs-display-audit-20261102.md)已查78对象、22父声明、67图：19父声明来自历史定义（首次模型raw未核）、3来自同源声明（仍UNREVIEWED）；20个子对象涉及67条关系的图折叠。另有类型/内容/关系显示组及属性副本整理，各自分母分开。不能把这些显示采用合计成语义SAME，也不能将56个无parent报为56个漏归并；真正应归并多少尚需阅读输出明确判断。

**阅读职责，沿用两层。** 第一层继续提供具体对象定义、身份、属性、动作、联系及已有从属线索，不重读395项来补展示字段。第二层在既有归一/业务整理任务内，阅读相关完整首轮定义、原答和已核决定；需要时定向补同源材料，输出对象边界和层级判断。旧答已有准确从属及依据则直接复用，不为换Schema重新识别；缺少这一业务判断才安排局部阅读。按现有业务范围组织任务，不为每个对象机械增加一次调用。

**最小输出信息（语义约定；当前封闭wire见scoped-relation-refinement）。** 复用对象及关系的准确引用和现有support，增加以下含义，不再让模型只写一个无解释parent：

| 输出 | 必须说明 | 消费方式 |
| --- | --- | --- |
| 对象定位 | 分别说明实例如何定位、表示什么性质，以及组成归属是否已有判断；可单独定位与属于某对象可同时成立，沿用已有身份、职责与粒度 | 不将独立身份、组成、CURRENT/SOURCE或画面主次混为互斥分类 |
| 从属/关联判断 | 所涉对象引用、组成/普通关联/类型继承的区别、适用业务范围、条件及已有关系引用 | 只有明确组成判断才作为业务子对象；外键只可作联系证据 |
| 依据与边界 | 对应材料/原答引用、支持该判断的理由和未能确认的部分 | 程序核引用/范围/冲突；业务语义另验，不把合法引用当正确分类 |
| 展示组织 | 本范围可收纳到哪个对象及依据；或应独立保留，或仅作为关联内容可查看 | 生成明确显示层级；不把一次视图归组升级成全局父类型 |

对象可涉及多个上级/关联方，按关系和范围分别记录，不强行填一个全局parent。商品与仓库共同定位的库存状态不能仅因有depotId就强归仓库；但阅读若有依据认定某个组成内容，必须明确输出对应对象和范围，而非只在中文说明中暗示。证据不足要输出具体未决，不强造parent；其他正确独立结果继续。

**通用提示词核心（设计文本，尚未发送）。** “分别回答三件事：对象怎样定位及处理；它在什么明确业务范围属于谁、仅与谁关联或仍未定；本图怎样查看它。三件事不互斥：独立身份不否定组成，共同限定不否定组成，展示入口也不证明组成。结合创建、维护、删除/撤销和引用材料判断，每个组成只输出一次准确两端、范围、条件用途和依据；普通外键、地点和类型继承不能单独证明组成，否定也需依据。先复用已核判断，缺什么再定向补读，不要求运行实例，不预写父对象。保留真实端点、属性、条件及未决。”不出现特定系统的对象名、表名或预设答案。


**程序与绘图的边界。** 程序只核对象/关系引用存在、来源范围、重复/冲突、父链循环及受保护决定；不按名称、共表、字段后缀或有外键就判从属。采用后的业务层级和显示归组分开保存。绘图仅消费这些明确结果，不能自己发现父对象，不能由Renderer补业务关系。未审或缺依据的建议保留候选，不改已有正确图；不因单项未决阻断全批。

沿用现有阅读、校验与采用流程承载这些字段，不另加逐对象人工指定parent或逐对象确认门。目标是模型输出可解释的判断、程序确定性消费；结构合法和来源可定位仍不能自动证明每个语义判断正确，需用不同业务正反例验证机制并保留局部纠正能力。

有据收纳后的显示规则沿用9.4：对边的from/to双端投影，同时保留原准确端点、关系编号、经由内容、字段、条件、动作、结果、原有序path及计算输入。同端点不同操作分别保留，内部化的边放入父对象详情，不制造伪自环或丢弃原边。模板`graphEdge`的业务方向选择后再统一应用显示映射，防止显示端点被旧逻辑覆盖。现有仅处理部分`current:`关系from的折叠不能冒充已支持该完整链路。

**验证与继续门。** 复用现有单据/商品行、财务主单/分配内容和库存/商品/仓库材料。通用新合同已用scripted Provider验证装配、严格解析、原答保存；已有七事实与旧普通关联已有限正式采用、独立重开及HTML验收。新模型实际产出分类/归属的语义质量仍未验证，不能手写预期parent或把回放称为新识别。普通外键、多方共享状态和角色/继承混淆仍是反例；库存可保持独立/共享，不以“必须归仓库”为通过条件。工程、历史审阅复现及新业务判断分别记录，准确处置见9.6.5交付。

本项先由[对象边界薄实验设计](experiments/object-boundary-reading-thin-design-20261102.md)和[有限验证计划](../../plans/evidence-ontology-object-boundary-thin-experiment-validation.md)验证。实验合同独立版本、三范围19候选，不改生产，不预填归并答案；实验与正式迁入分别验收，不把后续实验原答直接当已采用正式结果。

**2026-11-02原薄实验结论（后续仅七事实有限迁入）。** [实验交付](../../reviews/evidence-ontology-object-boundary-thin-experiment-delivery-20261102.md)已在三业务19候选上取得真实Luna回答：7条有据从属、两类库存状态的关联和多入口、查询信息的独立边界。PART_OF主语必须固定，RELATED_PANEL必须指定入口；精确位置采用及程序保护仍必需，因为3条财务方向末次仍错、2个锁定兄弟被改写。既有6目标图收纳与新判断一致，原67图节点/边未变；实验没有发布新正式语义。后续仅准确已审七事实已迁来源映射、确定性采用及发布/重开；新v2自主阅读、全目录归属和新显示折叠仍未验收。不能用有限消费关闭全目录义务。

<a id="object-boundary-production-handoff"></a>

#### 9.6.1 生命周期证据与归属范围

准确blob、方法/SQL/DDL范围、原已发送与新补查的区分由[实验详细设计第13节](experiments/object-boundary-reading-thin-design-20261102.md#stock-lifecycle-handoff)拥有。只读补查确认：当前库存有按商品/仓库维护、单据重算及有条件仓库删除清理；序列号既有登记仓库的入库创建，也有Controller→Service→SQL不填写仓库的批量生成，冻结DDL允许仓库字段NULL。批量insert原在S30内，新增的是完整操作链及DDL核对，不能重复计为新增SQL。

这些是Agent核冻结源码的事实，不是新的Luna回答。当前库存完整父范围尚缺明确审阅；序列号不能以“所有创建都依赖仓库”为前提，但这也不自动否定特定业务范围的组成。原目录对象不因此拆分、合并或改变parent。普通关联可以继续有效，未决组成不阻断其他正确结果。

通用选材原则为：先固定拟判断的业务范围，再取该范围的创建、维护、删除/撤销及必要调用依赖；同域不能互借证据，不要求恢复全库历史。独立身份、内容组成、类型继承和展示入口分别判断；查不到方法不是不存在的证明，清理一次也不是完整生命周期所有权的证明。运行时选中哪条实例不属于静态归属的必要要求。

#### 9.6.2 零模型迁入与后续阅读分别接线

**输入。** 第二层读取所选第一版本体完整定义、旧原答准确引用、审阅/采用状态、已有决定及必要同源源码。保护清单含四条修复、三对采用、原raw/出处、原条件和有序路径。只取有关记录与出处，不全量恢复395任务或旧大历史，不把最终HTML数据作为模型答案。

**输出。** 组成事实只存一份部分端、整体端、适用范围/条件来源、依据和准确原答位置，身份与展示另存。读取主张、语义审阅、正式采用分别记录；模型`ESTABLISHED`不代表程序已认证。旧答只通过原准确接受位置派生，保持`DERIVED_FROM_REVIEWED_V1_POSITIONS`来源；程序可生成两个方向的说明，但不能另造第二条组成或另一套条件。旧关联条件未证明适用于组成时完整保留其原归属和待核边界，不改成无条件事实。

原请求的证据种类必须分开消费：连续源码单元按冻结Reader核原文；当前定义按准确对象和前像核核心身份/含义；H1/H2一类无objectRef的历史阅读原样保留为上下文，不能按对象定义拒绝整包，也不能自动当作已认证组成依据。事实若依赖尚未闭合的历史依据，只隔离该事实；正确同级继续。相同适用范围内两端互反也只形成冲突回执，不自动翻向或覆盖原图。完整原请求/原答仍由私有输入保留，公开出处仅提供摘要和准确位置，不泄漏私有路径或整段原答。

| 生产接点（现有文件） | 最小接线职责 | 本次成熟度/修改边界 |
| --- | --- | --- |
| `analysis/knowledge/OntologyBusinessViewImport.java` | 将原答位置、来源、原审阅及当前对象准确对应；只提供有限材料及原决定 | 复用现有来源交接；缺字段再薄扩，不重新导入最终图 |
| `analysis/knowledge/OntologyRefinementMaterial.java`及对应提示资源 | 后续确需新阅读时，表达独立身份、单次组成、普通联系及展示；实际发送与解析同合同 | 通用v2仍为实验合同；零模型消费正确旧答不要求先打开新业务调用 |
| `analysis/knowledge/OntologyRefinementOverlay.java`、`OntologyRelationSemanticCompletion.java` | 校验准确端点/适用范围/来源及接受决定，隔离反向或范围不明提案；保护正确兄弟；派生单次事实 | 现有父声明消费不能冒充通用归属识别，不能只设置contentParent就称迁入完成 |
| `analysis/knowledge/OntologyBusinessViewDerivation.java`、`OntologyCatalogRenderer.java` | 让查询/Markdown/HTML消费同一采用事实与展示决定；原端点与双端显示投影分别保留 | 已有消费者能复用则不改；不重写v6模板、不修业务答案、不按名称合并 |
| `analysis/knowledge/OntologyCatalogPublisher.java`、`runtime/OntologyArtifactReader.java` | 正式保存事实、依据、原答位置、接受和显示状态，fresh进程重新核验并恢复 | 新载荷须同步所属版本门及实际消费者；旧版本严格读取，不能只改HTML或一个版本常量 |

上表是实际接点，不是授权全面修改所有文件。实施前按一个已核真实组成正例核发送/消费/发布/重开路径；只有缺失处改动，不新增通用审批系统、解析器、全局事实台账或另一套运行框架。需改变持久合同的版本号、冻结配置与摘要必须统一核清；本次有限消费的实际统一组合见下文，旧配置及摘要保持。完整验证清单见[迁入前置计划](../../plans/evidence-ontology-object-boundary-thin-experiment-validation.md#stock-lifecycle-production-preflight)。

#### 9.6.3 验证、额度与保留边界

1. **零模型来源/材料门。** 原答、已有接受位置和必要源码可准确追到同一冻结版本；新单元与原S30复用单独计量，未经装配的新证据不冒充旧模型已读。两个库存的未决方向不预填。署名源码审阅可以提出有限决定，不能冒充Luna结论；本轮未新增接受决定。
2. **零模型正式贯通门。** 先用已有真实正向原答与接受决定证明7条局部组成、14种同源措辞可消费；三条财务反向提案不自动翻向，范围不明不强判冲突；没有新采用时旧图不变。经真实CLI、正式发布、关闭写入、新进程Reader、结构化查询及v6 HTML核全部来源和保护结果，而非只核一个内部函数或HTML截图。程序能采用合法正例，不能用全拒绝过门。
3. **有条件真实阅读门。** 若要证明新版合同能由Luna自主产出缺失的归属和条件判断，必须捕获真实请求/回答并走相同正式消费者；旧答回放和scripted Provider均不能替代。只读必要范围、不重跑395，不手工给父对象后像。需要新请求时重新测完整输入，旧准备包MB不是新上限。

本次已按授权执行G0—G2；实际正式回执由下文及交付报告说明。原实验22直接检查、135守恒及既有点击记录只证明原实验范围，不能替代本次生产验证。财务/库存3/3、采购2/3及共享历史不变，当前新增调用授权为0。换Schema、task/run或将旧问题重述为新问题不能获得第四次；确需追加先明确具名缺结论、额外授权及同一稳定历史的合法额度处理，不能绕过现有硬门或另起池。原SVG鼠标命中、全局判同、o92共用结构和完整算法等继续保留，不借迁入扩大范围。

**G0—G2实际生产接线与验收。** 已按用户授权迁入已有7事实，新模型调用0。有限算法由`OntologyReviewedComposition`拥有，`OntologyReviewedCompositionPresentation`让结构化阅读、Markdown和原v6模板消费同一正式事实；原Import/SemanticCompletion/Renderer外层字节身份保持。实际修改4个已有接线类（ConfiguredRuntime、CatalogPublisher、ArtifactReader、AtomicCanonicalPublicationEngine），新增2个有限知识类，不修改原提示或模型输出Schema。

- **版本与输入：** 私有plan-v19/config-v32、producer-v27、recipe `ontology-reviewed-composition-recipe-v1`、`ontology-reviewed-composition-{catalog,coverage,admission,log,source-map}-v1`，仍为原五文件。新output-policy-v26只增加本合同，旧策略字节不改。没有占用父计划预留的v18/v31/v26或覆盖第一层config-v30。私有输入1285989B封存原请求、response和raw的原始字节、准确接受文件、19当前对象前像及52单位范围（47原单元＋5补查登记；原S30正文复用）。它是零模型执行输入，不是新LLM上下文。
- **认证和采用：** 正式来源感知Reader认证v25父目录和同源冻结Reader；检查原raw完整捕获/response、作者、准确接受位置、对象前像、范围及证据。只派生旧原答被接受的PART_OF，不从最终HTML、名称、表名或外键造parent。原历史H上下文单独保存，不冒充定义或自动作为组成依据。后续若事实引用未闭合历史，只隔离该事实；同范围互反冲突不自动翻转。程序签发内部Verified能力后才可发布；外部“已验证”标记不能代替Reader。
- **正式消费者：** CLI start冻结输入和绑定，execute以零任务运行，Provider意外启动直接拒绝；Publisher安装五文件。fresh CLI重新认证父引用、原件、来源、配置与全部五文件，重算有限事实后逐值核对，不仅信保存状态。结构化阅读在`dataset.reviewedComposition`，HTML由同一事实层附组成详情；原67图及effectiveCatalog不改写。每条事实两种说明引用同一factRef，既有主单明细入口保持。
- **实际结果：** run `analysis-run:24dcad8571d824dd960b4f8ace0afb60d557fc7bd2795caec3857f1d4a86afa7`已FINISHED并正式发布，独立JVM导出结构化阅读/Markdown/HTML通过。7事实/14说明与实验准确位置一致；3财务反向及1重复组成提案原样保留但不采用；2库存问题父端均为null。四条修复、三对采用、原派生视图去除新增层后逐值不变，948保护文件中944原件SHA不变、4项获准接线源码发生变化；3历史outer身份保持。39项相关直接检查通过。
- **失败边界：** 保留第一次H上下文形状准备失败及第一次发布失败。发布失败为新增upstream引用未按存储合同排序，已先RED再修复；只排序来源元数据，不排序业务path、公式操作数或条件。失败run保留FAILED且无发布，不重启它。CLI该旧分支失败时仍可能exit0，验收必须读lifecycleState及checkpoint，此退出码缺陷单列Backlog；不能将继承的CONTRACT_INVALID/WITHHELD报成新事实未采用或整批正确。

完整实物、点击与计量见[七条组成生产交付](../../reviews/evidence-ontology-reviewed-composition-production-delivery-20261102.md)。这证明既有准确判断的正式消费，不证明新版Luna自主产出、库存父归属或全局本体判同；G3继续关闭，财务/库存3/3及采购2/3不变。


<a id="inventory-membership-condition-display"></a>

#### 9.6.4 两库存归属、组成条件和显示层次：通用薄整改（零模型实验有限通过，生产未迁入）

**范围与取舍。** 本节细化9.6，不替换已完成G0—G2，不重开父计划。选择“先零模型分清判断与显示，再登记确需补读的语义”；不选择按外键强归父、只把方框移到仓库，或重读395项。只复用第一版本体、已有原答/审阅/采用及必要出处。没有新增解析器、数据流框架、逐对象审批系统或全局判同。文档阶段只改文档；后继已获准执行零模型A实验，实际结果见本节末，新的业务判断与正式迁入未执行。

**实际基线。** v27目录中的o23、o34均为`displayRole=SUPPORT, contentParent=null`；27个BUSINESS对象不含它们，但旧图仍画出独立方框。末次库存raw将两者记STATE/INDEPENDENT，给商品和仓库各一个RELATED_PANEL；未给库存PART_OF。`/byObject/o23/reason`以共同限定否定所有组成，推断过强；V已保存准确叶隔离，不能由“独立身份/多方限定”推出“必不组成”。原review接受了整对象，不能再把这个大位置当作每个叶结论已通过。七条组成、四修复、三对采用、原条件/有序路径和WITHHELD为保护基线；不把图计数或原id写进通用规则。

**三类判断分开，沿用实验11.3的v2目标，不另造合同。**

| 判断 | 输入与输出 | 谁能消费，不能据此做什么 |
| --- | --- | --- |
| 实例身份 | 当前定义、定位/更新方式 → identityAssessment及nature，保留唯一性未知 | 定位记录、连接属性；不能仅凭id判成主业务本体，也不能据此拒绝组成 |
| 业务归属 | 固定对象对/操作范围、生命周期及已审决定 → 单次compositionDecisions，成立/有据否定/未定及来源 | 只有准确接受的限定组成可供NEST；普通关联、独立身份、为空的仓库字段不能直接写成全局肯定/否定 |
| 展示组织 | 当前图范围、已有角色/准确关联和已采用事实 → display模式与targetObjectRef、compositionSlotRef | RELATED_PANEL仅提供关联查看；SEPARATE只保留方框；NEST必须引用本范围已采用组成。任一模式都不合并身份或改业务字段 |

v1→v2机械转写只可标成旧答派生，不是新Luna回答：旧`display.parentRef`在RELATED_PANEL中是入口对象，明确映射到`targetObjectRef`，不得写入`contentParent/wholeRef`。旧INDEPENDENT只保留原主张和其中已审身份面向，不自动翻译成“已证没有组成”。旧整对象accepted下的叶须核后续隔离/细分决定；不足则仅保候选，不新设已审标记。

**零模型能做与不能做。**

| 项目 | 本次后续零模型实验可以完成 | 只有缺少新语义结论时才进入Luna菜单 |
| --- | --- | --- |
| 当前库存 | 复用商品×仓库粒度、当前量/成本、已有联系和V准确叶隔离；补查仓库删除/单据重算的原始单位 | 在哪个具体业务/操作范围可认定组成；成立/否定理由及条件。不能由一次清理推出全生命周期归属 |
| 序列号 | 分列批量生成、入库、出售、撤销原文：批量不写仓库，入库会写；仓库列可空；保留单件身份和单据联系 | 分操作的归属判断及边界；不用空仓库直接证明所有场景均不组成，不由程序拆成两个新本体 |
| 七条组成的条件 | 沿条件原ref回到原关系/数组位置，保留文本、顺序及既有操作元数据；没有明确用途就保未定 | 某条件是否限制组成本身，还是只限制一次查询/保存；缺判断不能自动补成无条件或全生命周期条件 |
| 展示 | 按已有SUPPORT角色与正式普通关联提供辅助对象标识和查看入口，保留原图全部节点/边及支持资料目录 | 只有要改变业务归属、生成新关系或新主类型时才需新判断；看图更整洁不构成该授权 |

“必须补读”指缺失业务判断不能由本次程序整理补造，并不表示现在允许调用。已有准确、适用的接受决定足够时直接复用；缺决定与缺源码分开列。两个库存的父范围当前缺明确审阅，不是源码全无。

**组成条件按来源操作保存。** 每条保留准确`conditionRef`、原关系ref/条件位置、原文、原用途及已有资格；操作元数据没有就保UNKNOWN，不写Java关键词推断器。例：l11默认条码/启用商品是查询范围，l291按条码查不到拒绝是保存校验；两者不能直接成为“扩展属于商品”的成立条件。程序沿已有原关系返回这些内容，不新写业务解释。

在v2目标的`compositionDecisions`中增加共享定义的`conditionApplicability[]`：每项为输入给定conditionRef、`appliesTo=COMPOSITION / SOURCE_OPERATION_ONLY / UNRESOLVED`、reason、evidenceRefs。程序只可复用准确已审用途，不能因原关系operation存在就推断COMPOSITION；没有条件主张用空数组，不等于已证明无条件。原v1的conditionUse和完整sourceConditions保持，不能往旧载荷补新字段冒充旧答。已有七事实仍只在已采用范围内有效，不以条件未全审删除正确事实，也不把条件提示去掉后冒充完整成立证明。

**展示薄改与明确取舍。** 本轮后继实验选择最薄的“辅助标识＋关联详情”，保留原图节点和边。复用v6布局、现有支持资料分类、六类关系颜色及详情；对本次已登记SUPPORT目标加同风格的“支持资料”标识/较淡节点样式，避免视觉上与主业务对象等同。图例同时说明主业务本体数与当前显示对象数；不把辅助标记说成已证没有组成，也不改人员、账户、商品、仓库的原角色。不是重新识别对象，更不是通过少画方框证明归属正确。

商品/仓库详情沿当前范围已有准确关系索引提供库存关联入口，点击仍打开原对象的属性、数量/成本、单件状态、单据及原关系。没有准确关联就只保支持资料目录，不按名称或路径补入口。旧RELATED_PANEL建议仅供准确叶资格核对；未细审的整对象accepted不足以新造业务联系。

当前模板的绘图状态封闭在原IIFE中，现有新Presentation只附加详情；因此本阶段不为了“收起两个方框”增加第二套绘图或修改受历史绑定的Renderer/旧模板。通过同级Presentation适配器给现有`data-node-key`节点加角色标识，并在原图重绘后恢复该标识即可；不碰箭头几何/命中。支持资料按钮和关联面板可查全量内容。只有将来某一范围形成已接受组成，才按9.4另验NEST及双端显示投影。

零模型验收时全部原节点/边逐值不变，每条边可按原准确键打开；不把库存边改接仓库，不由“商品→库存、库存→仓库”造一条“商品属于仓库”。以后若有据NEST，须逐边登记可见原边、父对象内部详情或支持资料入口，双端隐藏也不能丢边；这些后继投影检查不作为当前未审库存的采用依据。调出/调入、同端点不同操作、原有序path和计算输入均保持。同一库存可从多个入口打开，不新增本体身份。

**最小输入、上下文与选材。** 第二层使用两个目标完整定义、相关商品/仓库定义、准确旧答叶及审阅、既有关系/条件和必要源码单位；不喂原始base64胶囊、所有日志/目录或395任务图。原件只按准确引用留程序侧。现有候选菜单S18—S32、S45—S47及四个非复用补查范围共22单元，正文合计53447B（0.053447MB）；这是本次只读清点的候选正文总量，不是已准备请求或完备性证明。原S30复用，不重复放批量insert正文；完整请求须在未来获准装配后另测提示、Schema、定义、条件、源码及回答前置的实际B/MB，不以1.285989MB私有运输胶囊冒充模型上下文。缺依赖只用现有同源Reader补足，不运行源码分析。

原v27的两个未决槽保持原身份。未来阅读前按两个目标的已有准确关联登记候选整体（如当前材料内的商品与仓库），逐候选冻结slot，不只给仓库一个可选答案；不生成全本体两两组合，也不把每个slot变成一次调用。候选若超出现有目标/材料范围，只列缺口，不静默新增slot。多个有据归属可按各自范围并存，不要求唯一全局父。

当前库存材料与序列号材料分别绑定问题；不能把仓库删除当前库存的S45当序列号生命周期依据。定向补文保完整方法/SQL和实际调用上下文，不从导入调用片段拼一个虚构完整方法，不要求运行时知道具体哪一条库存实例。

**确需Luna的最小任务菜单（本次全部关闭）。** 首选在同一库存范围一次读取两个固定归属问题，共用正文但分别输出操作范围；条件只补真正未解决的conditionRef，不机械每条调用或将所有七条都重新阅读。调用前先核身份/历史和需要回答的位置；若范围或长度需拆分，要先给真实配方及启动账，不隐增调用。沿用既定Luna/low/fast及原Provider；不依靠换强模型。

通用提示仅增加以下约束，具体对象名来自输入：

```text
分别判断实例身份、每个固定范围的组成、展示入口；三者不互斥。
每个组成位置只答一次，给出部分/整体、适用操作及原文依据；否定也须有据。
独立id、多方限定、一个空字段或一次清理，均不足以单独决定全部范围的组成。
条件逐项说明适用于组成、仅原操作或未定，不把查询筛选和保存拒绝串用。
保留已接受事实及关联；只改指定位置，缺文列准确单元，不预填采用或父对象答案。
```

库存稳定目标已3/3，采购2/3、财务3/3。当前额外启动授权为0，不能执行上面这“一次”以绕过第四次硬门，不能借采购余量给库存。若以后确需新模型结论，必须先明确具名追加授权和保持原历史的合法额度处理；既有硬门不支持时继续阻断该任务，不能新建池/换task、run、版本或提问方式清零。零模型展示与条件来源整理不依赖该门，可单独验收。

**实际接点与修改上限（未来实施提案，本轮未改）。**

| 文件/接点 | 最小必要职责 | 明确不顺带做 |
| --- | --- | --- |
| `OntologyReviewedComposition` | 在原事实旁保存准确叶资格、原条件用途和展示依据；保留7事实、不碰原对象身份 | 不从id/表名判断父、不补语义、不得改旧input-v1形状 |
| `OntologyReviewedCompositionPresentation` | 同一结构进入阅读/Markdown/v6关联详情；现有节点角色标识与原键点击保持 | 不改历史Renderer外层身份、不改原关系字段/方向、无新布局引擎 |
| 原Publisher、ArtifactReader、ConfiguredRuntime及AtomicCanonicalPublicationEngine | 只有新增持久字段时同步所属合同、配方、来源及独立重开；复用原五文件地址 | 不对旧签名/摘要打补丁，不无条件扩全库，不恢复旧大历史 |
| `OntologyRefinementMaterial`及对应资源 | 仅将来获准真实补读时接v2三类独立判断与conditionApplicability共享Schema | 零模型阶段不先实施/发送新模型合同 |

先用隔离薄投影验证，新增字段保持设计态；正式迁入只接实际使用的消费者。现有`OntologyReviewedComposition.project`会拒绝已经含reviewedComposition的输入，不能把v27原样塞回旧v1采用函数，也不能删掉旧层绕过。后继有限分支必须以v27为已认证基线保留7事实，仅增加分项资格/显示投影；v1调用与序列化输出逐字节兼容。这个前置在写代码前核清，缺接点先报，不恢复旧v25业务或整棵历史重算。版本在该门通过后统一选择，不能为本次文档先升一串常量，也不能将新数据塞进旧v27合同。若零模型实验发现需要改动既定六接点以外的生产能力或重新恢复历史链，停止该分支、列准确缺口，不扩大薄整改。独立源码仓库不含旧运行档案；实施必须从显式配置的既有store/checkpoint读取，不扫描相邻工作区、不硬编码本机路径或手造source资格。

**验收分开。** A零模型整理/标识与关联入口通过，允许父归属仍未定；B新归属/条件业务判断只有新合法原答或已有准确接受依据才能通过；C正式发布/新进程重开及全出口一致另验。保住四修复、三采用、7事实/原拒绝、全部原答/出处/条件/顺序及三次账本；不以图上少了两个框作为B通过。验证步骤与预计工时见[同一验证计划补充](../../plans/evidence-ontology-object-boundary-thin-experiment-validation.md#inventory-membership-condition-display-validation)。

**2026-11-03实际零模型结果。** 当前独立源码正式CLI已只读认证v27，实验有限Java函数直接消费当前目录并复用生产Presentation阅读/渲染；未重喂v1组成采用函数、未删旧层。10个Node检查与7个内存正反例通过；67图原节点/关系逐图相同，3组关联入口、13项原条件及4条修复关系实际点击通过，页面错误0。商品可查两库存，仓库可查当前库存；原答建议的仓库—序列号入口因无直接正式关系保留，未造边。这个缺口是准确关系/细分采用尚未接通，不等于缺源码；先核旧答叶与来源，未必需要新Luna。

13处条件只拆清原操作，未新增COMPOSITION适用性判断；两个父范围仍未定。原始目录、四修复、三采用、7事实及原条件/顺序保持，1264生产实现文件与944受保护原件SHA不变，模型启动及395重跑0。一次正式只读48.743秒/峰值约1.24GB，小投影/渲染2.813秒/编译与小进程组合高水位约288MB；这不是正式Reader的内存整改或全系统A/B。旧valueSha256按规范JSON值核验，不能拿裸字符串摘要替代。

原源码与出处在旧store，实验适配/测试与[迁入说明](experiments/inventory-membership-zero-model-20261103/README.md)同字节留存。新容器有独立实验schema，未将新字段伪装成v27正式产物；正式采用/发布/Reader及新v2/Luna仍未迁入。追加阅读提案必须绑定同一稳定目标和原历史，在显式额外授权、共享总预算和现有硬门支持后才可启动；原3次不可清零，失败也占追加次数。完整[实验交付](../../reviews/evidence-ontology-inventory-zero-model-delivery-20261103.md)与原G0—G2正式交付分别登记。

**后继一次真实补读（实验，生产未迁入）。** 用户另行许可后，原stock三次历史不改，旁账绑定同一稳定目标和原历史，追加1次Luna/low fast并计入原495共享总额。实际输入含Schema为0.143415 MB，回答6601B、约18.156秒；没有重跑395。旧仓库—序列号关联可从已接受对象的准确叶恢复查看接线，未伪造正式关系编号。新答提出两个库存在限定范围作为商品的组成：当前库存解释的引文有效，序列号组成仍含错误引文，不能直接采用。字段引用不证明当前物理位置；删除仓库检查/清理当前库存不作为序列号保存约束或动作。原正式目录/图保持，12项检查及67图实际点击通过。详见[真实补读交付](../../reviews/evidence-ontology-inventory-supplemental-reading-20261103.md)和[同字节实验源码](experiments/inventory-membership-supplemental-one-read-20261103/README.md)。不把这次候选或实验旁账当成已实现的生产补充授权/采用接口。

<a id="scoped-relation-production-design"></a>

#### 9.6.5 按关系分别约束的通用生产细化（有限工程迁入及正式验收通过）

9.6.4中的“生产未迁入”是各原实验交付时点的记录；当前有限生产状态以本节和实际交付为准。历史原件与未获语义接受的父归属不改写。

用户已确认采用“关系分别约束，不强制全局唯一父”。[薄详细设计](scoped-relation-refinement.md)统一拥有阅读、校验、分项采用、保存和显示；原v28保存原答迁入及E01—E20有限验收作为历史保留。当前正常新阅读由第15节拥有：实际10次Luna/low/fast、native采用、producer-v31发布、新JVM及鼠标回执见[正式交付](../../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md)。不覆盖9.6.4原件、不重跑395、不把原零调用迁入冒充新阅读。

**原子实验的限定迁入已完成：**第14节及其六步计划已认证两组既有纠正/核对原答，前向重建、producer-v29发布和fresh通过，两个边界、1解释及15分项落结构；当次新增模型0，与实验4次及后继第15节10次分别计数。问题内陈述、程序寻址、准确单元取文、一次独立原子核对和正确兄弟保护由生产消费，旧跨localKey/整问题双票只读。新对象归属和完整生命周期没有因此自动通过。

本取舍不等于把所有parent字段改为数组：旧contentParent和七个限定组成保持；普通关联、部分—整体、关系基数/排他性、显示入口分别表达。严格排他组成必须有证据和范围，不因多入口失效；未审组成、完整生命周期/唯一性和组成条件继续候选，不用合法引文自动采用。

阅读负责具体关系、操作范围、依据及具名问题；程序核来源、精确引用/前像、范围与权限，消费真实接受决定。实验固定ID只作夹具，不能写生产识别规则；署名和旧原件保持，缺决定不造后像。原v28/v29迁入预算0，第15节新阅读另有10次实发和原累计预算约束，不能混算。

实现集中于七个现有Java owner和所属提示/policy资源，使用plan-v20/config-v33/producer-v28及scoped-relation合同族；先行私有输入v1/recipe-v1与完整有限输入v2/recipe-v2严格分派，旧v27读取保持。新分支保留当前第一版本体及原reviewedComposition，不能删层绕过或恢复全部历史。正式CLI→五文件发布→新JVM认证→同结构JSON/Markdown/v6 HTML已有限通过；工程通过不替代新语义审定，旧WITHHELD不自动解除。

用户要求实验机制一并合入后，[详细设计第11节E01—E20](scoped-relation-refinement.md#11实验结论完整合入及实施归属)统一登记W/V/Z/E的成功机制、失败教训、人工因素及未证实边界，与历史实验总设计/迁移索引衔接。规范值摘要、实际来源守卫、失败退出映射及分项/鼠标检查已有限接入；已有七事实、属性维度折叠及四量等逐值保持，不重新实施。单关联及累计里程碑已分别正式发布/独立重开，新组成和未审关系分项继续候选。源码/外键直接判父、手写答案、展示冒充识别和重置额度等与最终目标冲突，保留历史但禁用于新执行。

## 十、怎样证明生产能得到实验同样的结论

先零模型验证机制，再单独验必要新语义阅读；不拿旧模型原答转换成新回答宣称模型成功。

### 10.1 冻结输入集合和可复算结果

| 回放输入 | 必须得出的有限结果 | 不该声称什么 |
| --- | --- | --- |
| H有效目录＋原审阅／来源＋E规则／具名决定 | 54组68属性折叠、605属性／146维度、原27主对象／191关系／19内容保持 | 仅精简H就足够；原134副本全可并；生产常数就是这些数 |
| E四字段前像＋o146→o161／o188→o209＋p312/p11＋原页面块 | 四字段不作主单单值；两项引用原定义，两项是未生成定义的行级输入 | 已补全来源观察量定义或全部字段持久化证明 |
| E两错误说明及各自准确前像 | quantity说明隔离＋p312原值；metric.meaning隔离而formula／两个操作数／NOT_ADOPTED保持 | 模型已纠正、公式全正确或新产生替代说明 |
| F已核23条及实际原答／见证 | 23原句、36见证、作用范围和采用边界逐值保持 | 付款补答可以复用成收款新结论 |
| H已经批准的关系／内容视图决定及其前像 | 原230关系／20内容面向不丢，沿该既定profile为191关系／19入口；两收款facet／14原属性保留 | 对所有新关系无条件按旧profile放宽状态检查；按名称／共表分组 |
| run-4准确旧前像、已保存源码审阅与操作 | 已审金额拆分／量依赖／错归属隔离可追溯；作者仍为有限源码审阅 | Java自动从任意系统发现12量，或新模型必然重现该人工判断 |

E以H为准确基线，所以191关系不是E重新识别出的。完整历史链回放必须先验证每个父结果和已接受决定，不能越过它们直接硬编码191。新输入可产生不同数量；有据改进也可以改变旧答案，但必须形成新决定、血缘和独立验收。

### 10.2 正反例及正式路径

必须经过真实CLI准备→0 Provider执行→采用→正式发布→关闭写入句柄→fresh进程Reader→artifact→实际Renderer。记录／来源／条件／有序数组及准入分开对照，不能只测一个私有函数或HTML快照。

回归至少包括：

- p194/p489可折叠，p1/p16可折叠而p522独立；缺外部review、ownerRefs数组或状态冲突均不误并。
- 两维度组保持；m13/m14异口径保持；p69/p257不因同字段而合并；错误前像、未知引用和别名环拒绝。
- 顶层、对象嵌套属性、内容facet、范围列表、分类计数和详情一致；原来源成员逐一可找回，原facet不删。
- p258隔离不删p307/p313/p668；叶meaning隔离不动公式；非空来源不当业务全对。
- 8回环和重复操作数保序；同端点不同关系保留；只显式scope关系，不从共有端点补边。
- 新BUILD确实能发送／解析／保存内容分类和父引用、独立引用／推进方向；旧答不能被补字段后冒充新答通过。
- D六重复面向拒绝，不默认取前三或按中文搬给另一目标；F已给helper漏答仍报未通过。
- 稳定预算不能因换任务名、重开、policy／Schema变更重获第四次；未知STARTED不续跑；审计与正式采用共用字段保护。
- 默认路径不受影响；版本／来源／raw／manifest漂移在相应派发前拒绝；所有保留项能fresh重开。
- 模板所有按钮、对象／内容／关系／量／指标／维度可点击；63页结构检查与交互抽样分别报告，不冒称逐记录语义已审。

### 10.3 新模型答案的验收

机械回放核确定的身份、前像、来源及不变字段；新模型答按对象职责、端点／字段、约束、动作／结果、量口径和阶段判逻辑一致、有据改进、确认回退、仍未解决。文字／局部编号／数组展示顺序可不同，但**有序计算和路径的业务顺序不能改变**。旧答案不是绝对真值，结构／引用合法也不是业务正确。

实施前状态保留在差异矩阵，当前代码与验证状态由迁移计划及交付回执拥有；未完成项留在backlog。零模型迁移批次不重跑395、不新增业务模型调用；后续用户另行授权的真实Luna批次由其独立执行计划和账本约束，不修改前批声明，也不提前关闭全范围语义、性能或自动化义务。

### 10.4 历史配方兼容与验收边界

实际输入存在完整映射、显式选择wrapper和具名材料发现图，不能假设所有source-map都用同一对象表。旧`business-view-person-discovery-v1`的sources数组只可核文件摘要并提取sourceKey／textSha256摘要，继续保持原记录的来源资格HOLD；不得转换成完整origin map或提高准入。未知schema的数组仍拒绝。完整映射按现有Jackson流式校验，所声明父map及选择收据逐项绑定，不追随未登记路径。

`deriveHistoricalRetained`的真实Source probe只能证明它实际调用的阶段。Importer上游的全配方预检、父链、冻结写入、发布及fresh Reader仍要走正式入口。实际119项数组曾在上游预检被拒绝，即使内核已与E一致；应保留该直接反例和正式入口回执，不能以调整输入删除该文件、只修最终HTML或把它改称Luna错误来收口。


### 10.5 正式回放的验收层次与性能边界

正式回放证明的是：相同原答、完整审阅状态、作者、来源和已接受决定，在生产入口得到与实验逻辑一致的业务视图。其输入包含已有有限源码审阅，不能说Java重新独立发现了这些业务结论。E最终输出只是比较标准，不作派生基线。

分别读取真实状态：`coverage.refinementExecutionComplete/refinementContractComplete`为true，表示本次零阅读细化执行及合同完成；`run-output.ontologyOutput`保留父范围`executionComplete=true`、`contractComplete=false`、`requiredScopeComplete=false`、`semanticReviewState=CONTRACT_INVALID`；admission保留`formallyAdmitted=WITHHELD`、`sourceReviewed=NOT_ASSERTED`。这三组不能折成一个“全部通过”。公开业务投影与完整私有原件／原状态分别核验，公开HTML不暴露本地路径、raw或私有审阅收据。

来源图已改为逐文件核SHA、按有限profile流式摘取注册字段；不缓存所有原字节和完整树。但当时旧v7回放准备仍由Reader和Importer重复重开同一父checkpoint，V7 artifact输出也还可出现已验证模块的再次重开。后续只考虑同进程传递真实已验证绑定，独立命令仍fresh核验；该历史快照没有A/B性能改进结论；后继v24紧凑分支及v25单条路径已有独立计量，不能将此旧热点推广为当前正常二层必经。该历史v7回放各阶段RSS约8—9GB，不能拿43MB来源图变181KB摘要声称整体内存问题已解决。HTML导出的只读线程样本还命中`validateScopedRefinementBase`内旧基线canonical parse／重新编码；该实际热路径需要后续计量，不把一次线程样本当作完整性能占比。实际测量和可复核日志见验收回执。


### 10.6 实际交互与确定性脚本测试的区别

63视图的切换、结构对照和准确目录选择已实测；用脚本直接向某个edge key派发事件，可以验证详情映射，却不能证明SVG的鼠标几何命中正确。密集图中的路径／文字／节点覆盖仍会使指针点中相邻元素。调拨的调出与调入记录通过目录和聚焦Enter分别正确打开，因此不能把这类展示命中错判为新的业务端点错误，也不能据此宣称鼠标体验全部通过。保留该实际反例作为后续布局／命中整改的验收点，不为绕过它改本体或手工合并关系。


### 10.7 新E2E的结构化摘要边界

历史run d307的复用原答E2E已再经正式bin CLI、发布、新进程Reader和HTML导出；公开产物与上次一致，详见[独立E2E回执](../../reviews/evidence-ontology-business-view-e2e-20261028.md)。但实际CLI JSON将scoped refinement粗标为COMPUTATION／后台计算覆盖。新旧保存请求、冻结配置和真实目标一致，因此该例属于摘要标签缺陷；不能据此改派业务任务或宣称所有阶段JSON语义已正确。修正前应结合明确命令目标、受绑定计划和实际输出判断；该历史问题在v16/v28已用v2零任务摘要有限修正；v29当前纠正仍需专属本次/继承结果说明，见[收口设计](production-closeout-design.md#六当前纠正cli本次结果与继承状态分开)。不改变任何历史业务状态。
# Scoped CATALOG saved-outcomes-only recovery

An explicit internal recovery mode may republish a still-RUNNING scoped use-first CATALOG after a publication failure. It keeps the original run, frozen configuration, source checks, exact prepared request fingerprints and same-run journal. Each prepared use must reopen a validated terminal same-run outcome; a missing outcome fails before capacity handling, cross-run reuse, budget reservation, started markers or provider invocation. An uncertain started outcome remains an error. The ordinary execution constructor retains its existing behavior. This mode is restricted to scoped CATALOG and cannot execute refinement. A recovery caller additionally supplies a throwing provider, records the real returned output through the existing run-store API, and transitions RUNNING according to its real executionComplete value; an interrupted or rejected recovery leaves RUNNING for investigation. Increasing the recovery JVM heap does not fix the underlying publication memory cost.



## 十一、两层分离：独立语义交接与按需证据（实施合同与验收边界）

**G0与正式交付状态：** 第一层保存的完整response紧凑计量8,040,831字节，状态/引用另约1,441,922字节；最终完整v11交接实测76,459,299B，二者不能混报。395任务有317成功回答、2失败及76无outcome，均忠实交接，不将缺回答改成NO_LINK。四PATCH、原模型档案、719个冻结源码blob及原903文件配方保持；最终完整原件清单3654项核验通过。旧11项操作要求的87个地址不能按名称强套当前2563个key。九处生产接线、v11签发、v12派生、独立重开及实际HTML已完成，v6正式投影38项对照通过；新旧全部统一的语义门仍未通过，库存三项父绑定提案不采用。见[G0回执](../../reviews/evidence-ontology-separated-handoff-g0-20261031.md)及[正式交付](../../reviews/evidence-ontology-separated-handoff-delivery-20261031.md)。工程接线或历史知识推导不替代全范围业务语义验收。

### 11.1 目标与被取代的方案

第一层继续负责证据选材和LOCAL／REFERENCE／COMPUTATION／BUSINESS_BINDING识别；本轮不改它们、不重新阅读395项。第二层正常输入改为：**第一版本体的完整语义记录＋已经存在的补充/纠正及整理决定＋必要出处索引**。原请求、原答、源码全文、全局任务图和历史目录仍保存在原档案，按准确引用查取，不复制到每次第二层执行中。

业务目标保持：具体类型不被泛化；同型用途有证据才对应；明细收进所属单据并保商品/仓库/来源行联系；规则、量、指标与条件有明确归属；最终业务图对齐指定v6。第二层仍需语义判断，不能把新判断偷换为Java按名称合并。本轮只复用已保存、可认证且适用于当前记录的决定；缺新的业务结论时列菜单，不发模型、不由迁移代码补答案。

**取代的旧路线：** 正常第二层每次恢复v10→v8→scoped基线，再从巨型Input/历史目录构造视图。仅减少其中一次reopen或几个数组副本不足以形成两层分离。旧草案已移到[历史方案](../../history/evidence-ontology-heavy-chain-business-view-proposal-20261031.md)，其八文件、三进程和20%—40%优化目标不能继续作为当前实施承诺。第十二节只保诊断依据。

```text
首次迁移（一次，零模型）
  已有真实结果/原答/决定/来源 → 旧Reader完整核验 → 正式发布语义交接

正常第二层（不恢复旧计算链）
  语义交接＋可用整理决定 → 有限整理/纠正 → 正式业务视图 → 独立重开/HTML
                  └─ 具名缺口 → 受限同源菜单 → 定向回取必要完整单元

显式深审计
  原Reader/旧run完整回溯仍保留；不成为每次正常整理的前置
```

### 11.2 第一层交给第二层的内容

新增的是既有模块内的一种独立可读产物，不是另一个知识库或运行框架。交接不得使用HTML DATA、图节点摘要、对象名称清单或手写后像充当第一版本体。

| 部分 | 必须保留的重要内容 | 不随正常执行内嵌 |
| --- | --- | --- |
| 语义记录 | 十类本体及已有effects等语义扩展的完整定义、职责/身份、属性归属、准确关系端点/字段/条件/动作/结果、量及公式/操作数/粒度/单位/阶段；用途语义上下文、来源观察、类别处置和未知边界；已输出的Query/Call/Argument/Transform/Branch事实及完整性边界 | preparedSnapshot、整份请求/Schema、源码文件全文、JDT/控制树等重复技术表示 |
| 原记录身份 | 原run/task/sourceKind/category/原记录路径、response/input fingerprint、原key、当前投影ID及语义前像hash；不同来源/用途不因正文相同而消失 | 把每个来源面向复制成一份完整任务包 |
| 状态与范围 | 当前scope成员/真实依赖、每项有答/失败/无关系/缺结论处置、候选/隔离/采用/审阅状态；范围及首层manifest的准确引用/摘要 | 全局2314背景任务图、所有历史scope展开树及日志全文 |
| 既有增量与纠正 | 当前v10中真实模型补答及四PATCH的完整有效内容、原收据/作者/前后像/允许字段/稳定纠正身份；与第一层原记录分开标明 | 重新让Luna回答四目标，或从HTML手写修复内容 |
| 整理决定 | 已保存的归属、分组、显示别名、叶说明隔离、场景/关系卡决定及其目标/前像/适用条件/作者/出处/采用状态；不可适用的决定单列 | 把未采用提案当当前结果；把旧决定仅凭同源或同名强套新回答 |
| 必要出处 | 来源基线、准确物理文件/单元/范围与hash、必要原文见证；原答/请求/源文件/SQL依赖的路径无关引用及受控登记位置 | 全source-map、整份旧catalog、原答全文或把大JSON转成字符串/base64塞进交接 |

每份语义载荷只保存一次；candidate、unadopted、scope、问题和决定集合引用其准确记录地址，保留各自状态。首轮回答中的业务条件、限制及计算事实不能作为“噪音”删掉。必要引文可随语义保留；不为减量新增泛化摘要或强行裁剪。未知响应形状/无法独立定位的出处明确标记，不能悄悄省略或自动退回全库恢复。

迁移逐记录核旧→新语义字段、引用、状态和有序数组；只移除有明确消费归属的运输/技术包装。相同记录键不代表相同对象，payload相同也不能越过来源、owner、条件、review和用途守卫。折叠只影响已接受的显示映射；原件身份不变。

#### 11.2a 实际字段与可信边界

生产已有`OntologyRefinementInput.records()`按逻辑来源任务返回`payload`及记录地址、输入/回答fingerprint、validation/admission/outcomeMetadata、依赖和source-map引用；`payload`是完整结构化回答，不是图节点摘要。迁移优先复用这份已认证单份语义，不重新发明十类字段摘抄器，也不调用`input.toJson()`复制整份旧输入后再删大字段。完整LOCAL上下文、REFERENCE判断、COMPUTATION的Query/Call/Argument/Transform/Branch、BUSINESS_BINDING口径及所有unknown均在其原载荷中保持。

本批v10实际有效目录的相同源行位于`effectiveCatalog.projectionData.candidateRecords[*].record`，不是`effectiveCatalog.records`。`unadoptedRecords`再保存一份相同record；G0已逐身份/记录SHA核对395项完全相等，单份完整record共11,932,576字节，包含完整payload8,041,143字节（317个结构化回答及78个null）。同一文件的`taskDispositions`却有182,540,997字节，因每行内嵌原`rawArtifacts/sourceMaps`。因此交接不能原样搬处置台账，须只保状态/准确引用，将这些确定运输位置变为已认证容器内的指针；也不能只导出当前17MB图记录而漏掉原回答上下文/计算事实。上述数值为本夹具实测，不是框架常量。

交接按以下责任组织，不把内部字段名当旧wire版本：

- `currentKnowledge`保存当前首层及真实后继结构化回答、准确记录目录/状态、实际四PATCH与生效后像、当前端点定义及来源索引。相同回答只存一次，目录、处置及补充记录引用其原地址；原请求、Schema、raw和准备快照留受控原件引用。
- 当前纯字段投影仅返回普通JSON，不授予认证。先选字段再复制，禁止深拷贝整份effective/taskDispositions后才删运输。单份来源记录由`recordRef`关联候选/未采用的各自上下文；不同状态不合并为一个审定决定。大运输值不重新整体canonical编码求字段hash；归档定位由实际publication/payload描述符字节SHA与准确JSON Pointer绑定，不能冒称它是该字段独立hash。`payload`内同名业务字段不得递归删除。
- `legacyKnowledge`保存同次原Reader认证的旧`internalDerived`、`reviewedViewPlan`及其发布身份。它是已有知识输入，不是从HTML搬数据；旧操作仅适用自己的原记录，不假装所有当前新答已经审过。
- `correspondenceReview`保存唯一真实Luna审阅的原回答引用、完整提案和逐项采用/未采用状态。未证库存父归属及不相同的旧观察不进入旧父图；当前原关系不删除，不能用一个失败提案阻断整个交接。
- `sourceIndex/archiveInventory`保存已认证材料菜单、原记录到物理位置/原答的映射及受控原件清单；索引中引用来源，不内嵌大目录、全文或base64。最终原件守恒另按11.4执行。

这里的“引用闭合”首先指索引、来源身份、真正采用的定义/内容/关系引用必须准确；不要求模型所有候选回答先变成正确业务事实。候选内已知错误引用、量或条件继续随原状态和诊断保留，只隔离受影响采用/图记录，独立正确内容继续。不能再次因一条候选不合格而丢掉整份首层回答。

验证载体只能由实际Reader认证或正式v11重开产生，禁止外部`verified=true`或任意JSON工厂签发。纯字段投影可以单测，但它没有来源认证权限；同一投影必须由实际迁移入口消费，不能让私有实验另写一份抽取规则后声称生产一致。未知元数据形状明确保留定位/版本或阻断受影响部分，不悄悄删除。

### 11.3 一次性迁移与正式签发

本批输入权威是最终`analysis-run:9d6d1d9aa214e238f5d396b6ecbdd86258a86d5ee1cf859c087b153b22658a68`及其原v8/scoped来源。迁移读取这些真实发布物、真实Luna原答和实际已有决定，不能把当前v10伪装成旧scoped-v4。其他系统由准确引用驱动，框架不写业务名称、路由或395常数。

1. G0先用现有小原答、回执和目录做范围/形状/决定可复用清点；这不是正式认证。关键语义决定缺失或来源无法建立时先给精确缺口，不先花时间全面接线后才告知不能对齐。
2. 迁移执行内只完整恢复旧链一次，复用既有source-aware Reader与同命令origin绑定。核原请求、状态、作者、来源、四条PATCH及账本，形成签发输入清单。Reader重复恢复不是新二层的常规依赖。
3. 从已核结构抽取全部必要语义和准确来源，不手写业务值。由既有Publisher/Atomic/RunStore正式安装交接五文件，保存原父引用、输入清单hash、抽取规则版本、记录hash对应及实际run output。
4. 结束旧结构作用域；后续准备、执行和读取均从交接重开。迁移的完整旧树不得通过context、静态缓存或冻结配置继续常驻。

交接真实性来自现有正式发布/run输出/冻结配置中绑定的准确publication和来源根，而非文件自报verified=true或自带SHA。SHA证明字节未变，不能凭空证明内容由正确生产过程生成；签发时的实际Reader认证、原记录对应和生产者绑定不可省。深审计旧链仍可用，但不每次重复计算。

交接不是正式语义批准。原输入CONTRACT_INVALID、候选、未采用、未完整核算法和WITHHELD均保原义；工程完整与业务正确分别报告。

交接只封存已生成scope及其真实依赖闭包，本批成员来自既有395清单，不把未选背景任务带入。它的体积应随必要语义记录增长，不随同一源码被历史请求重复多少次增长；这不是承诺任意大系统恒定2GiB。更大范围可复用现有scope选择另行封存，不在本轮建设分片/跨库联合系统。

“一次迁移”是一个签发阶段，不承诺旧Reader内部每个底层文件只读一次；内部次数必须如实计量。每个已签发首版/修订版本精确复用交接，不在每个二层操作重复迁移。今后新首版可在其生产交接处复用同一签发入口，直接交付当次已核语义和出处；本轮先接存量，不为此改L/R/C/B推理或另建自动嵌套运行器。新增局部修正应基于现有交接和真实具名增量签发后继，不重新回到最早历史根；自动串联首层生产若另需调用者改动须单列，不宣称本轮已完成。

#### 11.3a 旧已审知识与当前新答的有限对应

旧v7已经发布、经原Reader认证的`derivedView`及其`reviewedViewPlan`可作为已有业务语义输入；不得从HTML提取DATA代替它。当前v10及其原首层回答保留另一来源命名空间。旧11项操作只作用于自己的原记录/前像，不能按数组位置或相似名称搬到新答。交接必须同时保留当前全部真实回答、失败和未决状态，不能只保存旧图加四条修复。

**逻辑范围与物理批次必须分开：**本批两端来源、证据发布、manifest、所选395项及完整语义scope均相同，但实际首轮阅读的run/checkpoint不同；这是重新识别的正常结果。`ScopedSelection`包含物理前置，不能用整对象`equals`代替逻辑范围检查。迁移先核两端真实FINISHED请求和各自输出，精确比较source basis、evidence、manifest及selectedTaskRefs；范围另比mode、receipt摘要、readingKind和保留重复次数的`(sourceKey,useManifestSha256,outcomeTaskRefsSha256)`多重集。忽略的仅是跨批比较中的物理身份/排序；每个真实前置仍由各自原Reader认证，不配对、不合并记录。内部`Scope.fingerprint/taskRefs`严格门保持。所有这些小型前置检查须在旧重链恢复之前执行。回归必须采用不同物理run且前置顺序变化、逻辑范围相同的反例，不能只用同一个fixture前置掩盖迁移边界。

**各来源使用自己的执行目录：**旧已审结果的冻结配置、base-policy快照及私有原答可以与当前结果分处不同journal。迁移从真实请求的frozen artifactId/SHA出发，只在已声明摘要的受控归档中定位唯一固定`ontology-configurations/<sha>.json`，校验注册根、相对路径、NOFOLLOW、长度和物理hash；不得扫描任意目录、复制旧配置到当前目录或假定两个journal相同。原严格decoder复用`Path journal`重载，随后核配置自报journal与实际位置相符。旧base-policy、旧Import的PrivateModelJobResultStore均使用该已核own journal，两个输出registry各按自己冻结引用验证。同一中央runStore、PreparedSourceArchive及证据/技术/source-preparation registry适配须实际核对；不符时先拒绝，不假定现有sourceReader可以通吃。

**真实前置是同一生产函数：**`prepareSealingControls`封闭返回本次小型控制值，先执行两端owner/request/output、一次全档案守恒、注册配置定位、原decoder、路径/registry/base快照、recipe hash、review、既有账本及纠正policy检查，之后才允许进入protectedOrigin、两个旧Reader和Import。最终签发复用该次archive/review，不再次全量hash。G0的原件清单必须包含各owner控制件；业务原答清单完整不代表冻结配置目录交接完整。回归分别验证路径定位的边界、原decoder兼容和真实生产组合；定位函数返回路径不代表冻结配置或业务语义已经认证。

两套来源不要求全局合并。新增观察仅在确有展示需要时，依具名对应绑定已有类型或内容父对象；对应范围为`THIS_TARGET_ONLY`，不产生全局SAME、不合并运行时实例、不继承旧记录全部审定状态。`CONTENT_OF_PARENT`保留原行身份和字段，只把图的主端点投影到已证父对象；行不等于主单。旧定义整体尚未审完，也不能被当作其每个字段都错误；有限对应仍须有明确职责、身份、实际归属及出处。

本批经用户另行批准仅增加1次四目标Luna对应审阅，原始输入、提示、Schema、原答及共享预算记录均保留。它是补足迁移适用性的有限提案，不是395重读，也不修改旧L/R/C/B合同。端点对应与旧关系是否相同分开验收：一项旧关系对应不合格，不撤销正确端点或已存PATCH；未证明旧新关系具有相同操作范围时，两条独立保留，不作消重。常规签发、二层执行及验收仍使用拒绝Provider。

正常二层重新计算联合引用闭合、业务目录/图和归属投影、公开裁剪及发布状态；不调用旧`Import.open`重新恢复来源链、巨型输入或旧v7的来源认证。11.3b规定的有限语义种子及既有纯确定性整理函数可重算，它们不读取旧源树、历史文件或模型。复用的是被认证的已有语义知识，不能将旧已审结果与当前候选混写成当前全部已审。

#### 11.3b 可重放的有限派生种子

正式交接除了已保存的派生结果，还保留能独立重算它的有限语义种子。它只能在旧`Import.open`实际完成来源、前像和决定核验之后产生，不能从v7的derived/plan倒推，也不能把最终HTML或其DATA当种子。

对已审retained分支，捕获现有投影器实际使用的原始业务目录、展现数据、关系/内容/叶说明决定、字面值表、归属/含义决定、操作和类型决定；历史分支还保存已核记录的原始顺序和来源资格。来源资格会影响折叠，现有`VerifiedRecord.toJson()`未完整表达该私有状态，因此签发必须显式保留，不能在正常读取时猜测。普通baseline和有限说明隔离使用各自的有限输入，不能用一个宽JSON补丁代替。

旧认证过程与正常新Reader共用同一确定性replay：现有RetainedViewProjection、属性/维度折叠、内容/图边重写和展现刷新继续使用既有规则；不复制另一套算法。签发时重放结果须与认证过程的derived逐值相同。正常Reader只在v11正式认证之后恢复该种子，保持来源和准入状态，不接受外部`verified:true`。快照可供对照，返回快照副本不能冒充重放通过。

种子不包含旧上游Input、全源码集、raw/base64、巨型manifest或无消费者运输目录。必要的原始业务载荷、条件、有序路径和重复操作数保全；如有限上下文实际仍夹带大运输字段，须明确定位并按已声明消费路径抽取，不能为满足容量任意删除。

### 11.4 正常二层的核验范围与来源保全

**正常读取必须核：** 交接五文件的规范身份/receipt/run终态/真实冻结配置、producer/schema组合、store身份、source basis、scope、全部语义记录/引用/状态闭合；实际采用决定的前像/作者/适用面向；四PATCH来源绑定及锁。所有真实读取的raw、源码、XML和决定文件都核实际字节hash。

**不自动做：** 解码旧325MB/209MB/239MB目录、恢复全局manifest、重放所有父PATCH、读取所有历史source-map或将未用档案重新构造成树。新冻结配置只带交接/决定/范围/资源/账本引用，不把旧useManifest或原FrozenConfiguration.document嵌入新配置。

来源核验按用途分三档，不混写为同一承诺：

| 操作 | 核验范围 | 结论边界 |
| --- | --- | --- |
| 常规二层 | 正式交接和当前依赖闭包；采用决定及实际回取的原答/原文；原先已签发的来源引用和状态 | 不重新证明每条旧语义，也不保证本次立即发现未读取历史文件的篡改 |
| 本批最终守恒 | 对迁移所登记的**全部原答/请求/出处/配置/旧产物**清单做一次流式hash与存在性对照，含969份原始文件和其后实际新增raw；按真实清单而非固定数量 | 证明本轮未丢、未改原件，不把流式hash冒称已重新审完业务 |
| 显式深审计 | 使用保留的旧run/Reader完整核验原链；需要时对照交接签发记录 | 允许较大成本，计为独立审计，不偷偷附加到正常start/execute/artifact |

因此保留全部来源与每次展开全部历史分开实现。原答查阅、失败记录、版本和纠正预算继续可用；普通运行不改它们，也不将缺原件改成NO_LINK。依赖原件丢失/漂移时隔离受影响内容并报告，不能改成已核。本批原v8正式coverage和配置已核为`PREPARED_V1`，sourceVersion为`snapshot:528e8d2811372396dab1954c02855c9cad0d958f4a16de5e12456de374cdd60f`，不是LEGACY。其他基线必须在G0找到等价受控入口，否则明确拒绝，不能假设PreparedSourceArchive通用覆盖。

本批最终全档案守恒设置为新run冻结的验收选项，在第五次artifact的HTML生成/提交/返回之前执行；缺原件、成员漂移或hash不符则本轮交付失败，不先把图发出再改称待核。该选项检查未消费历史，是本批验收的额外门，不改普通依赖校验定义；普通artifact不自动扫描全部历史。利用同一进程的固定缓冲，不加第六个Java或恢复树，也不回写已发布产物来掩盖失败。

旧模块store的reopen仍加载并解析全部payload。有限字节专用接口已完成三处最小实现，连同新五文件family的22项store直接检查及真实正常分支已通过；接口检查、正式性能和业务语义分别报告。新增有限、路径无关`verifyPublicationBytes(reference, selectedPayloadRefs)`：核准确receipt/registry/目录/descriptor和module root，仅对明确选中的旧载荷流式核长度/hash，返回实际核验集合的小回执，不返回大payload或语义认证对象。空选择只代表receipt检查，不代表整模块内容通过。默认实现明确拒绝；新正常分支不在不支持时退回reopen。FS适配转发Atomic，Runtime已绑定store同步委托。私有raw/决定与源文件经各自注册Reader/受限IO核验，模型不能指定任意文件路径。

旧模块如需检查，policy/store路由从迁移签发的准确引用取得，读取其小型registry/policy并核hash，不为找旧policy重新解析旧巨型FrozenConfiguration。状态与技术诊断可留程序侧；模型阅读只取当前业务所需的语义范围、适用边界和证据，不把所有状态台账再次塞进上下文。将来获授权的新二层判断仍按既有候选/具名问题收窄，不把整个交接或全实体排列作为一次模型输入。

### 11.5 正常整理、缺口补读与输出

**本批最小可见桥：**当前新答和旧已审知识没有完整同型决定时，先完整重放旧已审视图；当前受保护关系按准确原key和正式交接引用建立独立命名空间，进入现有`effectiveCatalog.relations/records`及`presentationData.normalizedRecords.relations`，其准确依赖进入现有对象/记录列表。当前依赖的显示角色为`OBSERVATION`，保留原类型、定义、作者、审核和准入状态，不把新观察自动提升为旧主业务对象。仅重写登记的当前typed引用：顶层端点、连接端点以及`referenceDirection/businessDirection.fromRef/toRef`必须共用同一准确依赖映射；保留两种方向各自的次序和含义，不能只改顶层端点后让方向说明引用失效。原记录、原key及出处完整保留。未闭合的关系局部保留，不激活错误边，也不丢受保护事实。

旧overviewGraph、typeViews、scopes、scenarios及业务量/规则逐值保全；不按名称合并，不用三项未证库存父归属接旧业务边，不将财务旧观察自动消重。唯一审阅的有限对应和拒绝边界可留来源记录，不自动扩大为全局SAME。现有v6模板能显示关系两端、字段连接、条件、动作和结果，但不显示任意附加JSON及originalFrom等私有字段，因此不能把四事实只放进附加元数据后声称用户已能看见。必须实际检查它们进入模板已消费的记录卡。当前独立观察是否进入旧主业务图与旧v6内容复现分别报告；未激活的旧父绑定不能因有卡片而算通过。

正常二层依次：读取交接索引和记录 → 核已有决定是否适用 → 执行有限归属/别名/说明隔离与内容收纳 → 闭合准确引用 → 生成一个DerivedView并正式发布。对某部分有缺口，仅该部分进入补文/补答清单，独立正确结果继续保留。

- 同异判断仍依据职责、身份、实际处理和出处，Java只执行已接受的有限决定。不新增自动SAME/宽ISOLATE，不按名称/共表合并。
- 明细折叠须有明确父归属，保原行身份、属性、商品、仓库、来源行、量和原端点；页面/角色不同不自动拆成新本体。
- 每条关系卡由已保存结论形成，说明业务含义、字段/多跳、两种方向、约束与条件作用范围、动作和结果。图按明确关系key选边，保并行关系，不从两对象同时在场景就造边。
- 保原操作数、路径、条件和阶段的顺序/重复；不同量种、单位、过滤、粒度不合并。无完整算法证明仍未证明，不能因合法引用提高结论。

**定向补文：** 问题必须绑定记录/字段/业务范围/所需证据类型。只从交接签发的同源材料菜单选择，沿已存在索引回取完整相关方法、页面事件/请求或SQL＋必要XML依赖，核物理范围和hash。本批复用`capture/preparation/PreparedSourceArchive.open(sourceVersionId, exactSourceEntry)`：它核归档元数据/SourceEntry相等、选中文件长度及hash；SourceEntry由迁移时已核菜单提供，并保有效scope/exclusions摘要及允许成员，用户/模型不能手填路径或借此打开排除文件。一次读取选中的完整物理文件再取所需单元，不声称该API内部完全流式；最大选中文件及依赖闭包计入内存预算。定位不了就保具体缺证，不能静默展开全库、递归追框架或重新运行分析工具。

正常路径禁止调用`PreparedVerifiedSourceTextReader.reopen`形成全套VerifiedSourceTextSet，也不调用`SourcePreparationReader.reopen`/archive全blob核验作为补读前置；这些旧完整接口留迁移/深审计。只写“使用现有Reader”不足以证明定向，直接测试必须捕获实际只打开的文件ID集合。

**定向模型重读：** 与补文分开。若已有资料没有可复用结论、必须重新作语义判断，本轮只保存准确待补答位置和证据，不调用Luna，不由Agent手填答案。今后获授权时复用已有Provider/具名纠正，按稳定目标累计最多三次及原共享账本执行，不重跑395项。本批八个待补答菜单继续关闭。

输出是有来源和状态的结构化业务目录、对象属性/明细、完整关系卡、规则/量/指标/维度、范围/场景/已核事实和原件处置。HTML/Markdown/artifact从同一DerivedView读取；沿用指定v6模板，不在网页端补业务。公开显示不泄露本机路径或完整原答。

### 11.6 正式产物、版本与CLI分派

在现有ontology模块#6和refinement入口内定义两个新profile，沿用原五文件集合，不新增步骤、Agent方法、数据库或调度器：

| 产物 | 当前合同 | 五文件内容 |
| --- | --- | --- |
| 独立语义交接 | producer-v11；ontology-semantic-handoff五文件合同族v1 | catalog存一次完整语义及当前增量/决定；log存签发/原记录映射；source-map存受控原件/证据/作者索引；coverage存全范围处置和守恒摘要；admission保原准入 |
| 正式业务视图 | producer-v12；ontology-current-business-view五文件合同族v1 | catalog存DerivedView和交接引用；log/source-map只存决定应用/成员/来源映射；coverage/admission真实反映完成/未解决状态；不再次嵌入旧目录或原答 |

新private config-v19、refinement-plan-v10/current recipe-v2统一绑定交接、来源、决定、范围、抽取/派生规则、资源与原预算；Java合同、policy、直接检查及真实v11/v12发布和独立重开均完成。旧草案中producer-v11只作最终视图的安排废止。实际policy同时登记两套准确五文件schema/inventory，不能只改Java常量或混搭载荷。旧版本严格读取，旧配置/hash不改。

两个计划profile分别为`SEAL_SEMANTIC_HANDOFF`和`DERIVE_REVIEWED_BUSINESS_VIEW`，都沿现有start/execute-step/artifact，不增加新CLI命令。迁移start仅冻结引用/配置和未执行状态，不恢复旧链；迁移execute才完整认证并发布。正常业务start/execute/artifact在加载旧FrozenSourceTextSet、旧Input或prepareProtectedByTarget之前分派，Context用封闭新载体，不造一个假scoped-v4 Input应付旧接口。Publisher新增准确重载，不复用硬绑v4的旧publishBusinessView。

**私有计划的封闭字段（v10）：**签发计划只含`schemaVersion/profile/currentCheckpoint/reviewedCheckpoint/retainedRecipe/archiveInventory/correspondenceReview/tasks`；正常计划只含`schemaVersion/profile/semanticHandoffCheckpoint/verifyFullArchive/tasks`。`tasks=[]`；两profile字段不混搭。recipe和archive声明为`{file,sha256}`；对应审阅声明为`{runId,taskKey,outcomeSha256}`，只定位已有真实审阅，不授权重发。解析器只读最多1MiB的小计划本身，不打开声明文件；声明路径/摘要合法不代表原件已核。准确checkpoint必须是原Step07/module6地址。此限额仅针对小计划，不是模型上下文或语义交接容量门。

**正式签发来源载体：**三参数的内存SEAL只证明两个已认证组件可组合，不能直接作为完整正式签发。正式入口增加第四参数`OntologyConfiguredRuntime.VerifiedSealProvenance`；该final类型只有私有构造及detached元数据读取，不提供接收JSON或`verified:true`的公开工厂。为跨包引用，仅将现有Runtime辅助类设为public final，构造、命令入口权限、CLI及公共Agent合同不扩大。真实Runtime核验完成后才能构造载体；Importer核其与两个opaque源的身份/范围闭合，Publisher拒绝缺少正式来源载体的交接。测试中显式的合成组件不得被说成真实签发来源已经核验。

载体及v11封闭状态同时保存四组内容：`actualRun`保源run的真实requestRef/请求、当前output/checkpoint、basis/scope，与祖先`originalOutput`分开；`correspondenceReview`保实际私有jobstore中的started/outcome/raw受控引用、各自恰当SHA、指纹/请求身份/作者及完整结构化提案，当前未接受的提案保持`PROPOSAL_NOT_APPLIED`；`archiveInventory`保受控根身份、已独立核对的成员集合及其物理字节长度/SHA；`budgetLedger`保既有cohort、冻结上限、真实启动/占用及稳定目标原尝试来源。完整提案只存一次，raw不内嵌。普通规范JSON摘要、捕获UTF-8摘要和磁盘包装文件物理SHA分别命名，不能混用。

Runtime须核源run真实FINISHED及请求/输出归属、两套旧registry和Reader来源、旧seed与独立v7 lineage同值；经既有私有store核审阅原答完整及raw解析等于parsedResponse，核清单与独立认证的应保集合一致后流式核字节，并读取已有账本而不初始化缺失账本。清单自身有SHA或所有已列文件存在，都不能证明没有漏列。正常Reader只核已签发闭合与实际使用的依赖，不声称重读所有raw/账本；最终HTML前另按11.4做全档案守恒。

档案职责进一步限定：`archiveInventory.claim=ARCHIVE_BYTE_CONSERVATION_ONLY`，它对照本批已冻结的原件基线及真实新增档案，证明这些字节未丢未改；不赋予记录来源资格、不触发业务采用，也不宣称全文件系统或395项语义完整。只读hash位置由私有计划明确登记根和固定相对条目，拒绝越根、重复冲突及符号链接；模型不能提供路径。对未参与本次推导的历史包装文件，不新增逐文件业务认证系统。真正参与结论的run、模型原答、recipe、source和决定仍走既有认证入口，不能用档案清单取代。清单成员与已冻结基线的差集单列，新增成员须能说明产生过程，缺成员不能以已列文件全部存在掩盖。

**启动与执行分开认证：**迁移start从准确原run的已保存小公共请求取得真实`OntologyRunInputs`和`SelectedSourceBasis`，保留原证据、导航、持久化、manifest、选区等字段，只换新冻结配置引用；这是带来源的声明，尚不证明旧业务输入正确。迁移execute才将请求声明与原输出、当前checkpoint和旧Reader认证结果逐字段绑定。正常start同样只从准确交接owner的已保存小请求排队并冻结待核声明，execute才认证v11本体及其真实owner输出；不能回旧大Input或伪造scope receipt。

**当次完成与原始识别状态分开：**新任务的`executionComplete`仅表示本次签发/派生实际完成；原识别的execution/contract/requiredScope/semantic状态完整保存于交接和来源coverage。新的合同检查完成不能变成旧模型答案正确，原`WITHHELD`与未决scope不升。不得机械继承历史execution=false后再放宽Agent的FAILED读取门，也不得把原历史false改写为true。沿用既有外层合同，Reader必须核当次输出与其内部历史状态各自所属。

具体早门：`OntologyConfiguredRuntime.executeStep/preflightExecutor`须在旧prepareScopedRefinement/prepareProtectedByTarget之前识别新profile；`PersistedOntologyRunExecutor.execute`保轻量request形状、run状态和新交接认证，但在旧`verifyScopedEvidence`打开Step05之前进入新分支。只在后段executeScopedCatalogRefinement或Publisher分派会漏掉前段大读取，验收必须对这些真实调用置失败守卫。

新进程Reader重开紧凑交接、核本次依赖并重新计算**第二层有限派生**与保存结果比较，不能调用旧reopenBusinessView而又回到全链。不重演模型，不重新生成第一层。显式查旧run仍保持旧Reader行为。

跨保存边界的JSON比较使用既有规范字节相等规则，不能直接把Jackson节点实现类相等当协议相等。实际源请求的两个profile限额经typed Codec生成LongNode，规范读取可为同值IntNode；直接`JsonNode.equals`会错拒，JFR已定位到新Runtime源请求绑定处。规范比较仍保全部字段、类型语义和数组顺序，run状态、请求ID/SHA、真实output及source/scope校验不删。HTML测试也比较真实内嵌dataset及固定模板，而不因JSON对象键插入顺序变化宣称业务不同。

新业务任务列表为空、Provider使用拒绝调用守卫；正常签发/派生不启动模型，不是把Budget.maxStarts写成0。唯一授权对应审阅后共享账本为333/495，历史332次及各稳定目标原次数保持；换run/版本/显示别名不获得第四次纠正机会。

### 11.7 最少生产修改位置

下面九处是当前最小接线集，均相对`src/main/java/org/sourceanalysis/app/`，本轮已有源码和直接验证；真实发布、性能和业务验收分别记录。语义载体由Import/Reader封闭生成，正式来源认证载体仅由Runtime私有构造，不新增通用快照服务。

| 文件 | 必需修改 |
| --- | --- |
| analysis/knowledge/OntologyBusinessViewImport.java | 语义交接封闭合同、一次性忠实抽取/签发输入、正常交接读取、有限决定认证、按需来源菜单；不复制HTML数据 |
| adapter/cli/OntologyConfiguredRuntime.java | 两profile、紧凑冻结配置、迁移start/execute职责、正常提前分派、store摘要路由；禁止普通路径旧链恢复 |
| runtime/OntologyRefinementExecutionContext.java | 迁移/正常的准确封闭载体；只正常保语义交接/决定/必要出处，不留旧大Input/祖先树 |
| runtime/PersistedOntologyRunExecutor.java | 零模型签发/派生分派在旧首层恢复前执行，保实际状态与账本 |
| analysis/knowledge/OntologyCatalogPublisher.java | 同模块新两种五文件发布，正常消费交接绑定，不再打开旧基线 |
| runtime/OntologyArtifactReader.java | v11交接/v12视图的独立读取和第二层重算；不回落旧full replay |
| artifact/CanonicalModuleArtifactStore.java | 有限verifyPublicationBytes能力，默认拒绝，不产生伪语义验证 |
| artifact/FileSystemCanonicalModuleArtifactStore.java | 上述能力的FS转发，不另造路径或缓存 |
| artifact/AtomicCanonicalPublicationEngine.java | 两新版本/schema/inventory准入及摘要专用读取；不改旧canonical身份算法或全局Codec |

**两处条件适配：** `OntologyRetainedViewProjection.java`仅在确有新typed引用形状时扩有限映射；`OntologyBusinessViewDerivation.java`仅在当前投影ID/原key的精确证明路径确需适配时增加独立路径。不得改原raw.key/facet伪装旧eligible成立。证明不足不折叠，不通过数量凑目标。九处之外若需生产改动，先列实际阻断并修订设计，不边调试边扩。

本轮不改L/R/C/B、原提示/模型Schema、SourceAnalysisCli主入口、公共Agent、Renderer/v6模板、ImmutableBytes和CanonicalJsonCodec。不再把全局manifest流式优化、所有语义自动审查或通用数据流分析塞入本轮。

### 11.8 四条修复、原答和来源的保护

从实际累计v10和原Luna收据取得四条完整关系，不写死业务字段到通用程序。此处仅列本批验收见证：

| 真实修复 | 必须保持 |
| --- | --- |
| 付款明细billId→采购入库id | 引用字段不得退回last_debt；后者保留为原数值回写结果 |
| 调拨商品行material_id→商品id | 正确商品端点及原行身份、来源 |
| 调拨商品行depot_id→仓库id | 调出角色与字段不被调入角色覆盖 |
| 调拨商品行another_depot_id→仓库id | 调入角色独立保留；不能因同指仓库类型而和调出关系合并 |

交接payload与迁移前完整有效记录逐值一致；快照及最终视图保原作者、rawSHA、前像/后像、scope及状态。原记录不因显示别名而修改，图上地址变换须合法可逆，保originalEndpoint/lineRef。不同审阅状态的旧/新候选原件继续分别保存；适用视图决定可选择显示，但不偷偷自动SAME。库存空conditions不能被补猜为审批规则。

保全清单包含全部原请求/原答、failed/未采用记录、来源/见证和旧配置/发布物，按准确原地址存留，不仅保四条成功答案。查原答走原job/artifact引用；查原文走受控源Reader。新的业务视图不得覆盖旧publication或修改旧文件来通过版本/摘要检查。

<a id="119-v6验收和失败边界"></a>
### 11.9 业务图参考基线和失败边界

唯一指定参考为`/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html`，6,956,205B，SHA-256 `44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b`。

比较该文件实际可展开的全景、页面、外层目录/归属修正及内层业务结构。不能只取外层采购3类型、模板名或节点数。旧完整夹具的27主业务、19内容、6场景、23已核原句/36见证及54组68副本折叠、605属性/146维度仍是回归依据，不是框架常数。

新结果逐项判逻辑一致、有据改进、确认回退或未解决。对象职责/身份、属性/明细、关系方向/字段/条件/动作/结果、规则、量/指标的来源/粒度/单位/公式及维度都要对照；各页面与并行边可点。只有给出旧/新结论、准确原答/源码范围、条件/口径及审定理由，才可认定优于参考版；旧正确内容无证据地丢失/弱化即不通过。v6不是推导输入或绝对真值，已知未证内容不自动升级。

G0发现缺必要语义决定而零模型无法补齐时，交精确待补答清单和可保留部分，整体v6验收不通过；不得手工拼旧图、猜新关系或暗加模型。工程分层通过、参考逻辑对齐、全范围业务语义/正式准入分别报告。

### 11.10 性能预期与一次性成本

已完成一次真实迁移、正常执行及新进程HTML读取。下表是Java子进程实际墙钟与峰值RSS；首次迁移和正常派生职责不同，不能据此宣称同一操作的倍数加速。

| 范围 | 实测 | 验证口径 |
| --- | --- | --- |
| 语义交接 | v11 catalog 76,459,299B | 超过原10—40MB粗估；完整保留，未裁剪语义凑数 |
| 成功签发v11；Xmx12g | 1938.759秒；RSS10,096,377,856B | 一次性旧链成本仍高；此前两次失败分别保留 |
| 正常start；Xmx2g | 1.653秒；RSS147,390,464B | 冻结小声明，不读取旧目录 |
| 正常execute；Xmx2g | 10.709秒；RSS1,550,946,304B | FINISHED；正常派生RSS目标通过，v12 catalog 4,481,205B |
| fresh artifact＋全档案；Xmx2g | 34.395秒；RSS2,470,260,736B | 正式HTML 5,063,898B；RSS超过2GiB目标，保留性能Backlog |
| 方法硬门 | 正常execute未读旧v10/v7目录、旧frozen、Step05或全局manifest | JFR IO、早分派及拒绝旧链反例相互核对；文件读取不冒充全部方法的精确调用计数 |

正常execute的JFR文件读取共85,700,705B，包括一次v11目录及新载荷校验。fresh artifact读取约3.299GB，包含3654个原件共3,050,064,041B的固定缓冲守恒检查；这不等于重新解析全部历史。artifact对v11目录记录229,377,897B读取，即3份等量字节，仍有重复核验／读取成本；不能只凭IO断言3次完整语义解析。下批可定向复用同命令已核交接，不新增全局缓存，本轮不扩大实现。

正式实物、原始计量、38项v6对照及剩余边界见[交付回执](../../reviews/evidence-ontology-separated-handoff-delivery-20261031.md)。23原句的raw字段按公开合同扁平化；36见证公开保留sourceRef/unitRef/symbol/bodySha256，quote和完整raw仍逐值保留在私有交接。初次将私有快照直接与公开视图比较的3处形状差异保留作诊断，不误报为业务丢失。

源码/原答hash采用固定缓冲、每命令对同一实际依赖只核一次；全档案守恒另计读字节和耗时。若普通路径仍依赖旧大树，属于分层未完成，不能只登记为性能待优化后宣称通过。若确无旧链但语义本身超预期，照实报告并讨论，不现场增堆或扩大框架。

用小型范围不变/语义不变但未消费历史载荷扩大10倍的反例证明：正常语义解码量、记录数、旧链调用均不随之扩大；允许来源索引元数据小幅变化。开启全档案验收时，hash读字节增长单独报告。再用语义成员增加而历史正文不变的夹具证明完整新成员被保留，不能通过漏记录取得恒定内存。这比只测当前小样本更能检查框架分层。

现有CLI按一次命令启动一次进程，本计划不为省进程新建嵌套运行器：无失败计划为迁移start＋迁移execute＋正常start＋execute＋独立artifact，共五次。实际两次失败增加四个命令，本批共九条正式CLI；三次迁移的失败／成功状态及成本都保留。已有精确合法交接时只需后三次，不再迁移；测试编译、私有只读诊断及小夹具Java另计。

### 11.11 有限采用、字段与图同步（五文件有限正式验收通过）

算法与验证细节由[当前视图薄整改设计](../../plans/evidence-ontology-current-view-binding-thin-remediation.md)单一拥有，本节只确定职责和成熟度：

- 端点定义对应、内容父归属、旧关系同一性分项处理。仅目标端点有据，不代表父归属已证；一处父归属缺证不阻断其他正确端点。有限视图绑定不产生全局SAME或删除原件。
- 已签v11与其中PROPOSAL_NOT_APPLIED提案保持；另以受摘要绑定的小采用计划选择已有提案。计划不是新模型回答，结构合法不自动等于语义已审。缺范围证明者DEFER，本轮不新增模型。
- 新版公开投影须保四关系的六个typed键，并机械适配v6连接列；旧v12投影必须原样读取。不能再以两个相同有损投影相等证明必要字段没有丢失。
- 同一DerivedView同步更新关系／内容目录、normalizedRecords、overviewGraph及准确scope／scenario的成员和view；只追加目录不算采用完成，父未证不借显示映射挂到旧主单。
- 本轮已接通plan-v11／config-v20／recipe-v3／producer-v13／current-business-view family-v2，复用v11，不重SEAL。最少五个生产文件：Import、ConfiguredRuntime、Publisher、ArtifactReader、AtomicPublicationEngine；Context／Executor／store／FS／Renderer／模板无需必改。
- 正式验证用原start／execute／新进程artifact三命令，零Provider，逐项核实际新关系的字段、图边和场景成员，保原答／来源／四修复。旧38项继续作为旧内容回归，不能替代新增消费断言。这里是该旧阶段原退出门，后继限定采用及v23已有限贯通；不得继续把整段列为当前未实施。

## 十二、旧重链的只读诊断依据（非当前执行路线）

### 12.0 本轮真实字段定位

239.25MB的当前v10目录中，完整来源record单份约11.93MB、其中模型语义payload约8.04MB；候选/未采用重复保存这同一批record。约182.54MB位于任务处置的raw/source-map运输副本中。Source-map含必要位置，但正文/解析包装不应在处置行重复常驻。此定位来自已有文件的流式字段诊断，不是重新分析客户源码。

私有诊断以512MiB堆完成，约3.246秒、峰值RSS254,803,968字节；它只统计结构，不执行来源认证、业务派生或正式发布，**不能作为正常路径已达性能目标的证明**。首次Mac time包装因sandbox禁止sysctl返回测量错误，后用独立Python父进程采集Java子进程RSS；原回执保留，不把测量器错误归给Java。

### 12.1 这段Java的职责与实际步骤

这里是现有`SourceAnalysisCli`及本体refinement运行链，不是再次运行JDT、客户ERP或另一个识别模型。实际操作的输入是已保存的配置、任务清单、原答、源码引用、父结果及具名纠正；输出是可独立核验的正式结果和HTML。

| 步骤 | 处理与输出 | 为什么需要；当前问题 |
| --- | --- | --- |
| 确认本次操作 | 解析run、版本、来源、范围、当前父及计划 | 避免把其他版本/来源的结果混入 |
| 重开并核验保存材料 | 检查五文件、原答/出处、摘要、任务与父链，恢复可用结构 | 来源真实性必需；当前会重复走同一大基线 |
| 恢复累计结果 | 回放真实原答和已接受PATCH，保留失败/未采用状态 | 四条正确修复的权威在这里；不能只拿旧根或只导四条新边 |
| 派生阅读视图 | 当前v10只做fresh候选；第十一节拟补受审分类、归属、消重及关系卡 | 第二层漏接属于正确性问题，不能用性能优化掩盖 |
| 正式发布 | 规范编码、身份计算、暂存核验、安装五文件及血缘 | 必须保留；当前大字节数组复制和重复物化增加开销 |
| 独立重开与导出 | 写入结束后，新进程从正式地址重核并生成业务图 | 证明结果不依赖进程内对象；必须保留这次独立核验 |

Java在系统中的意义是可信交接、可重开和可追溯，不是自行猜业务，也不是每次都让Luna重读。后台大对象与模型上下文必须分开计量。

### 12.2 已定位的成本，及不能从样本推出的结论

证据来自已保存的本次实际回执和线程/GC采样，没有为本设计再启动大内存Java：

- 最后一个目标准备1,327.853秒、执行/发布4,422.282秒、最终独立HTML重开1,285.395秒，合计117.259分钟；该目标模型started/outcome捕获约9.877秒。两者口径不同，但足以排除“这117分钟主要是模型在读0.55MB”这一解释。
- 成功四目标链最大RSS为10,051,600,384字节（10.052十进制GB），最大footprint为13,918,375,936字节；某次堆样本约9.282GiB已用。RSS、footprint、堆使用及`-Xmx12g`不是同一指标，不能混加。保存的累计GC时间为640.758秒，不能等同全部墙钟时间或全部停顿。
- 同次准备的两份线程样本分别命中任务清单重新规范编码、以及`prepareProtectedByTarget`再次`reopenScopedCatalog`。代码中Reader的v8父核验已经经`validateScopedRefinementBase`打开基线；Runtime仍再次打开同一基线取得selection。这一重复可以直接修，不能仅把两份采样间隔算成该函数独占耗时。
- 历史大catalog约209.5MB、source-map约217.6MB、全局任务图约277.9MB说明证明输入的量级；这些来自保存样本，不是本次同时存活堆的完整分摊表。Java解析树、规范字节、调用方快照及临时数组可以共存，多个副本再触发GC，才可能远大于磁盘大小。不能宣称这些全部必需，也不能未经对象存活统计断言全是泄漏。
- `UseTaskManifest`已通过DigestOutputStream流式计算整体摘要，但每个task仍经过`encodeCanonical(...).copyToByteArray()`临时物化；构造/恢复还需要两种不同的完整性写入。`AtomicCanonicalPublicationEngine`普通大JSON身份仍有encode→copy→frame→concatenate；它的任务清单专用摘要路径已经采用分段digest，不能把这项已有优化再报作新增成果。
- 主机16GiB内存、系统swap约14.8GB的保存观察只能说明存在系统内存压力；没有该Java进程的完整分页统计，不能把所有迟缓都归因于swap。

详细证据位置：本批工作目录`.workspace/fresh-recognition-thin-remediation-20261029/receipts/remaining-three-3-{start,execute}-launch.json`、`remaining-three-final-fresh-html-launch.json`、`round2-live-host-memory-readonly.json`及`reports/finance-round2-attempt2-start-thread{1,2}.txt`、`finance-round2-execute-gc-kilobytes1.txt`。模型输入/原答大小与捕获时间由各目标`*-actual-answer.json`给出。

**当前父链的只读实物分解（2026-10-31，不是新Java性能运行）：** 实际入口为`org.sourceanalysis.app.adapter.cli.SourceAnalysisCli`，命令分别为`start --target ontology-refinement`、`execute-step --target ontology-refinement`和`artifact --key ONTOLOGY_VIEW_HTML`，保存启动参数为`-Xmx12g`。按真实v10→原v8→scoped-v4引用核五份文件的metadata及流式SHA：

| 实际文件角色 | 字节 |
| --- | ---: |
| 最终v10累计目录 | 239,248,641 |
| 原v8整理/补读目录 | 209,548,768 |
| 原v8来源映射 | 217,603,454 |
| 原scoped-v4首版候选目录 | 325,474,532 |
| 原scoped-v4来源映射 | 138,315,105 |

这五份不同文件合计1,130,190,500字节，尚未计背景manifest、其他中间父和冻结配置；不是同时存活堆的总量，也不是ERP源码大小。流式读取最终v10记录到3,230,057个JSON叶值（含空集合，绝非业务对象数）。其中`effectiveCatalog.projectionData`的叶值编码约171,065,259B；`derivedView.presentationData`约4,226,560B，`derivedView.effectiveCatalog`约6,756,594B。这是排除key/容器开销的内容体积统计，不是准确子树文件大小或heap attribution；不能用171MB推断全部是无用内容，或把4.23MB说成第二层全部必要输入。

`OntologyRefinementOverlay.baselineFromInput`把原记录分别放入candidateRecords及unadoptedRecords；taskDispositions还保候选原答和sourceMaps。两种状态与来源必须保留，但并不意味着必须在每次第二层操作中恢复多份完整载荷。Reader的catalog/effective及EffectiveCatalog构造/getter另有深拷贝，Atomic身份核验还有正文级字节副本，已有线程样本确实命中这些路径。尚未做当前堆支配树统计，不能报某一副本占几GB或假称全部只是可回收垃圾。

这些事实强化的是**该诊断当时两层交接边界尚未成立**：常规第二层应消费可独立读取的首版本体、准确来源/状态与决定，只为具名缺口回取必要材料；不能把完整上游恢复当成每次业务整理的必然前置。12.3—12.5局部优化只是止血，不足以证明框架规模能力，实施前须先校准这条交接边界。当前不据此新增架构、改代码、重跑395项或发模型。原始只读回执保存在本批`receipts/java-current-catalog-size-analysis-20261031.json`；五份输入读取期间大小/mtime稳定，hash仅用于本次观察，不冒充正式Reader认证。

### 12.3 诊断如何用于当前设计

这些实物说明二层与上游恢复耦合；原同基线恢复2→1、分段hash和逐任务写流只属旧链局部优化，不能替代第十一节的独立交接。旧性能草案存历史文件，当前不实施全局Codec/manifest改造。一次性迁移与正常二层分别计量；全档案字节保全、当前依赖验证、完整深审计不混称同一操作。该历史诊断本身没有生产修改、测试/Java执行、395重读或新业务调用；后继两层紧凑交付另有实现与回执。

### 11.12 关系类型、两种方向与分项采用的展示合同（展示有限验收；语义补充待实施）

当前正式目录保持27主对象及195关系。现有174边带六类facet，新增四修复边无可靠facet，必须中性显示未分类，不能按名称或字段词猜业务类型。六类箭头/图例/筛选由同一展示元数据驱动SSR和交互，切范围只收窄显式已有边，不补造关系。

当前Renderer兼容旧flat与新nested方向，按已存business/flow字段显示业务推进标题，字段引用单列reference。已核实三条查询关联也被显示为业务推进，这个称谓仍过强；字段分别显示或点击正确不等于该业务解释正确。11.13已按实际操作约束称谓；查询关联与动作影响分别说明。裸from/to只能称关系连接方向，不能推断引用或流程。引用路径、重复操作数及平行边原序保留。箭头端点移至节点矩形外，有限曲线控制点按文字宽度避开节点，防止可见标签点击进入相邻对象；不改变业务端点或布局身份。

Reader将已有fresh验证wrapper交Renderer。Renderer复核捕获计划SHA及handoff checkpoint；公开目录已移除originalRecord，因此须从同一已验证私有派生视图按原记录key定位当前id并核真实回执，只输出有限状态摘要。复用现有derivedView分离副本接口，不改Import、另读外部计划或恢复历史链。错误/缺失/重复回执不显示成功，不从decisionId格式猜面向。

端点对应5 APPLY、父归属3 DEFER、关系同一性4 DEFER与原候选/来源/正式准入状态分别展示。原NOT_ADOPTED保留于原始状态详情，不能因端点生效改成ADOPTED。三个库存父不强行对应旧父、四个旧关系不自动合并；已有同源父引用按11.13保留。

[计划](../../plans/evidence-ontology-business-view-presentation-thin-remediation.md)及[正式回执](../../reviews/evidence-ontology-business-view-presentation-delivery-20261031.md)拥有实测和边界。只改Renderer、Reader、既有模板与直接测试，不改五文件或模型合同。最终12项直接JUnit通过；正式artifact导出后实际鼠标核七筛选、六场景、四修复、两仓库角色、订单属性/商品明细及两种方向。原HTML全部数据字段相等，仅增加三项展示元数据；九个源文件SHA保持。四次只读导出保留失败展示反例；零新增模型/业务调用、无395派发。最后一次38.928秒/RSS2,302,177,280B，不关闭性能或全部语义义务。


### 11.13 当前父子、真正旧候选及操作条件的薄补充（有限实施已验证）

[详细设计](semantic-relation-completion-design.md)、[验证计划](../../plans/evidence-ontology-semantic-relation-completion-validation.md)及[交付回执](../../reviews/evidence-ontology-semantic-relation-completion-delivery-20261031.md)共同拥有本项。producer-v14/recipe-v4和私有v21已走正式发布、独立重开与实际点击；原v13、四PATCH、5 APPLY/7 DEFER及原答保持，零新增模型、无395派发。

已核实：同答typed明细有documentRef，但公开投影未完整消费；旧关系菜单31项漏了v6中的三条库存完整参照；父/关系APPLY在当前代码中被直接禁用；修正合同没有分类/条件修改权限；查询卡把字段关联叫推进且条件未按SQL用途补齐。不能将这些全部归因Luna能力，也不能将七DEFER理解为七次语义算法判失败。

目标链：准确当前父事实及来源→现有内容表示；正式旧关系及字段/操作索引→完整有限比较材料；已核操作及技术事实→分类/方向标题；已有控制/SQL条件→按操作分组的条件。当前父是否对应旧父另判，不丢已知父、不按名合并；查询/保存/回写条件不互相复制，LEFT JOIN还需结合WHERE及动态过滤理解。不能仅凭direction字段存在就说业务推进。

核心接点为Import、包内有限SemanticCompletion、Publisher、Renderer、模板和Reader，Runtime/Atomic同步登记；不扩无关调度。family-v2五文件保持，新语义补充由独立重开按recipe-v4重算比较。旧v19/v20执行和v12/v13重开仍选择原算法，不重新解释旧结果。

验收先G0真实材料/缺口，再分别验证当前父、完整旧候选、操作分类/条件，最后正式发布→新进程重开→JSON/Markdown/HTML与鼠标。四修复、全部原答/来源、605属性/146维度、23增量/36见证及原准入保持；有证而未消费是失败，真缺证是明确保留，不能都归入未知而称全部通过。精确新SAME和七未决全解除不在本轮。

实际有限结果：3组documentRef/parentRef父引用；40项带完整旧记录的比较材料，含原菜单漏掉的三个库存参照；1条动作结果/3条查询关联；每查询16个WHERE/JOIN/XML控制片段。保存/回写条件不复制为查询或引用的前提；完整Java控制及调用→SQL仍NOT_VERIFIED。1个排序内层if仍需后继recipe细分，当前明确作为查询控制而非业务条件。

30项直接检查、六业务场景、四修复和目录实际点击通过；空引用不再显示成null→null。旧69对象/191关系/1565记录逐项保持，当前78对象/195关系/1578记录和27主对象不变；完整来源核验不删。输入漂移、业务语义、当前源声明、跨来源对应和正式准入继续分别判断。

### 11.14 父范围、表示对应与关系同一/互补（有限实施，语义采用仍开放）

[详细设计](semantic-correspondence-resolution-design.md)、[验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md)及[正式回执](../../reviews/evidence-ontology-semantic-correspondence-resolution-delivery-20261101.md)拥有本项。recipe-v5/producer-v15/config-v22已正式发布、新进程重开及指定点击。旧v14算法、四修复、原5/7、全部原答与来源保持，模型0、395派发0。

准确原答身份、实体路径、显式父链及SOURCE_REVIEWED资格支持1个当前根表示对应，三条调拨查询边可汇到同一个当前主单；不并入旧调拨出库类型，也不宣称两种明细同一。修正锚targetRef不能自动作为新定义身份；已有端点若已绑定其他对象，不能再作另一原始主单代表。canonical.from/to/contentParent及属性数组保持，图与详情另外给显示归属和原件导航。

四关系保存40候选的比较回执，严格已审范围/绑定可比较SAME、COMPLEMENTARY、DIFFERENT；本批均UNRESOLVED且不采用。财务原提案的旧引用/完整条件尚未闭合，库存旧答没有审过新候选；三项旧父的出库范围未证相同。不能将缺审阅当NO_LINK，不能只按字段或名称合并。

属性按准确字段分组保留多份条件/状态，subType参数与dh.sub_type字段分开，原空明细不伪填。新查询每条20片段，保留WHERE/JOIN/非排序筛选，4排序与1分页控制单列；旧v14不重解释。两种真实graph引用形状relationKey/recordRef与nodes/nodeRefs一起消费映射，不能只改边漏改节点。

48项直接检查、22项守恒与20项指定UI核验通过。全景显示38对象/178边，canonical78定义/195关系/1578记录、27主对象、605属性/146维度及23/36保持。实际HTML为新进程artifact原始stdout，不拼旧图。当前3父/4关系仍未采用，全景密集平行线存在邻线命中、复杂同test跨SQL范围及性能义务另留backlog；不是全域语义通过。

### 11.15 准确旧来源、共用父核对与受保护采用（有限贯通）

[详细设计第十节](semantic-correspondence-resolution-design.md)、[H0—H5计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md)及[正式回执](../../reviews/evidence-ontology-protected-correspondence-adoption-delivery-20261101.md)拥有本项。v16从原已签v11和原答推导，模型调用0、395派发0。来源准确不等于业务自动通过：已有提案仍须准确旧记录、同一物理源码见证、已绑定端点、旧前像和限定操作一致。

财务旧原答的同一提案已获来源资格并产生1个SCOPED_OPERATION显示组；显示边178→177、关系目录195→194，78/195/1578原件及全部出处保持。原5 APPLY/7 DEFER、候选状态和WITHHELD不改，新采用单列。条件按引用成立、查询、回写和符号变换保留，不拼成整条业务前提。

当前原始根与已审表示的准确对应支持3父用途共享一次范围核对；尚不能证明与旧出库父类型同一。库存后补候选没有新的已审对应，3旧关系继续未采用；缺审阅不是缺全部源码。六个剩余位置、属性观察重复、密集图鼠标命中和完整语义/性能保留。53直接检查及正式新进程通过不等于这些义务关闭。

### 11.16 来源与范围分项、保存查询对照（独立核源及保守对照已实施）

[详细设计第十一节](semantic-correspondence-resolution-design.md#十一来源范围与操作的分项资格薄整改设计尚未实施)和[待实施验证](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施分项资格与真实测试缺口)拥有字段与用例。两个来源分别核实，不要求旧Java保存与新SQL查询同SHA，也不把已有SAME提案当查源前提；来源VERIFIED不等于业务对应通过。

来源完整但范围未证时，保留来源资格，范围UNRESOLVED并区分缺依据/缺审阅/不支持/保护拒绝，合并NOT_APPLIED；原关系继续可读，原准入不升级。引用事实和各操作分开，保存校验、查询筛选、回写条件、符号变换各自保序保源；只有有据端点/限定范围和引用机制才允许互补组织。父范围未决下只提供准确对照，不由主题共现创造同一本体或新业务边。

独立核源/包装/大映射读取及保守对照已接v17；58项直接检查和26项实际点击通过，正式发布与独立重开回执见[交付](../../reviews/evidence-ontology-independent-source-qualification-delivery-20261101.md)。全部effectiveCatalog、四修复、原答/来源与v16保持。限定范围采用、不同条件互补的完整正式正例与SQL同test位置仍未关闭；不得将这些目标写成已经实现。新分项v3不改变旧v2语义，原错误回执保持，准确run引用另记。模型和395派发0。

后继[第十二节](semantic-correspondence-resolution-design.md#十二保存查询范围引文与背景候选的薄整改仅设计)及[验证计划后续](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施范围引文与十候选后续)已有有限v19交付，见[实物](../../reviews/evidence-ontology-scope-citation-source-recovery-delivery-20261101.md)。来源路径区分原模型候选与已有源码审阅卡；原件存在但未入旧桥不等于缺源码。准确位置/范围摘要可以定位重复短摘要，原错误引文不反写。保存类型、查询类型覆盖和各操作过滤分开；没有受信结构化范围决定不自动SAME，也不证明所有保存实例满足日期/权限查询。十候选已有字段来源接通、三查询共用一个范围观察；68直接检查、正式发布/独立重开、42指定点击通过，已有effectiveCatalog和四修复不改，模型/395派发0。中间消费者把旧见证可选textBytes当必填的误拒已修，不误记成历史源码摘要错误。

### 11.17 业务类型、查询用途与限定读写采用（有限实现）

[详细设计第十三节](semantic-correspondence-resolution-design.md#十三业务类型查询用途与读写对应采用有限实现)及[同一拥有计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#业务类型查询用途与读写对应采用有限验收完成)为规范。v19仅有来源与范围观察；范围常量未决、旧全文相等比较和旧菜单漏候选尚不能完成新对应采用。

新目标不要求查询视角与业务类型先全局SAME：对有据类型上下文共核一次适用范围，按准确持有字段、目标和角色组织保存/查询，条件分开。程序从受信事实产生并保护采用有限决定，业务图及读取端消费同一结果；原始对象、关系、明细、作者及来源保持，额外查询范围不消失。不将软件读写当业务推进，也不扩展成所有关系的自动消重。

真实库存正例必须经过新采用、正式发布、独立重开和v6点击；旧财务成功或全拒绝不是替代。缺事实在G0前置列清，不手填模型答案，不新增模型/395运行，不改旧配方。已接plan-v15/config-v27、recipe-v10/producer-v20和分项v5。真实三库存读写对通过采用/正式发布/新进程重开，84直接检查、51指针点击通过，见[交付](../../reviews/evidence-ontology-scoped-read-write-adoption-delivery-20261101.md)。原始业务数组和3,654归档SHA保持，原准入WITHHELD；复杂/全局判同不计通过。

### 11.18 采用后的图边保真（有限实施）

后续只读对照确认：三对采用正确，但限定采用的投影跨图按记录号取首条边，误将两仓角色及指标输入边替换，影响七图。原始定义和四修复仍在；不能用原件守恒、同样点/边数或51次有限点击说整图正确。

[拥有设计第十四节](semantic-correspondence-resolution-design.md#十四已采用目标边的局部替换与其他图边保真有限实施)及[同一计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#已采用目标边的局部替换与七图保真有限验收完成)规定：从正确v19和原采用依据重新派生，只改变当前范围内明确采用的目标边；其他边完整等值且保序，同记录的不同角色/owner/计算输入分别保留。既有v6模板只消费已存的边名/角色，不按名称或同端点判同。

七图逐项验收，所有图共同核非目标差异；三对采用、四修复、23增量、原答及来源保持。新配方/规则重新冻结，旧v20和原验证资源保留，不从坏图反猜业务或复制旧HTML。新v21/rule2已有限实施并正式导出；93直接检查、338交互断言通过，除全景获准移除三条副本外，其余66图与v19完全一致。来源/原答/四修复/三采用保持；不新增模型或395阅读。


<a id="量与指标说明关系角色整理待实施薄设计"></a>

## 量与指标说明、关系角色整理（有限生产接入）

### 目的、当前事实与边界

本节只处理两个已定位的问题：单个量混入共同计算说明；同一字段角色由多条记录重复解释。只改变有依据的业务阅读投影，保留原始记录、原答、来源、候选及准入状态。不是重新识别本体，也不是全局SAME。验证顺序及工时由[同一验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施量说明归属与关系角色整理)拥有。

实际v6及正式v21共同存在：q146/q147的说明同时列数量和金额；m51/m52的单位同时说明两指标。q147原Luna回答仅指`sum(di.all_price)`及“源码未声明币种”，后继facet审阅卡包含整段共同说明，投影未按单量收窄。不能把这项第二层整理问题归给原答算错，也不能声称金额执行结果已错误。

关系l247解释两仓字段，l252/l253分别解释两仓引用，l254解释两仓不得相同。它们有表达重叠，但不同角色、字段、条件及出处不能直接删除。v21修复了全局首边覆盖问题；本节不得退回按recordRef、名称或两个端点取首边。

**冻结对照**：实施前正式v21 `analysis-run:c5e46358688ebbe4f081b3b75e4d4e435503a7e526426b6a8a70462326113571`；准确v19来源 `analysis-run:e36b201960c26586a0fe2c88f93b06fa43ed49eb1d871a4e324859c103ad5f0e`；指定v6目录与归属核对版。v6仅作可订正对照，不是推导输入或业务真值。四修复、三对限定采用、23增量、全原答/归档保持。395仍只作历史来源分母，新增模型、395派发、源码分析均为0。

### 为什么选择这个薄方案

采用已有来源核验、Jackson、DOM/XML、JSqlParser及受限派生机制；不新建解析器、语义判同系统或修正运行框架。重新请求模型不符合本轮零调用约束；只改HTML文字不能修正正式业务查询；按名称/同端点删边会丢不同角色。故在现有派生结果中保存有依据的逐字段视图决定，各消费者共用，原件不改。

现有`prepareScopedReferenceEvidence`明确拒绝已带scoped evidence的结果。**不能直接把v21再次套同一规则，也不删除此门。** 新候选从既有准确v19及原选择准备，沿既有两层交接重新产生三对采用及本节有限投影，以v21逐项守恒核验；不恢复395执行历史。当前v21及其绑定类/资源和全部旧目录留存。

### 交接一：按准确量取得已有定义

**输入**：原量/指标地址、原记录与facet前像、`provenanceByRef`的responsePath/recordPointer、已签归档及准确见证、quantityKind、owners、operands、阶段/过滤/粒度。范围从选中业务类型及已登记依赖得到，不把示例ID写入框架。

Importer只定向读取这些已封存材料，用原记录身份及指针核原答，用已审`fieldPaths`的目标记录/字段核说明归属；来源VERIFIED不自动升级业务准入。原答的短key、规范化key和当前id只能沿已有准确映射连接。

**输出**：每个候选的原公式/单位、对应输出字段/SQL表达式、共同上下文、来源引用和可投影/缺证/不支持回执。不能从中文名称包含“金额”推导MONEY，也不能用字符串切割或正则从任意中文共同说明编出新公式。

### 交接二：单量说明的有限投影

对每条记录逐字段处理，不能整张卡覆盖：

- 正确的现有formula及有序operands原样保留；缺少单量公式时，仅回取与本记录准确目标一致的既有表达式。已审fieldPath与真实SQL投影必须唯一对应；若需要核聚合/别名/IFNULL，只复用既有SQL AST读取受支持表达式，不运行SQL，不扩展调用→SQL或通用表达式分析。
- 整段解释同时包含多个输出时，作为共同计算上下文保留，不继续充当每条记录的公式或单位。单量单位优先复用本记录原答及已核的单量单位定义；不把别的量的单位搬来。
- 原答与已审单量定义冲突、目标不唯一或无法定向定位时，该字段保持缺口并回指原件；正确公式、操作数、归属和兄弟量继续。不得把不支持情况写成已纠正。
- 币种未声明继续未声明。操作单位没有统一换算仍保留该边界；不把操作数量改成基本数量，不将不同单位的和自动解释成统一件数。
- 基础量与同名指标仍分别保存，保留准确输入边。本轮不决定是否同一本体/是否合卡，也不执行指标公式或新造业务定义。

**当前夹具验收**：q147恢复仅金额的说明/单位，q146仅数量；m51/m52分别显示自己的单位，原公式及各自q146/q147操作数不变。精确SQL外壳、空值及零默认只有在已有同一输出依据中才呈现，不凭示例预填新业务答案。共同原说明可在出处展开。

**输出/消费者**：正式派生报告中保存逐字段投影及出处；HTML、Markdown和现有业务记录查询消费同一核验结果，不能只修HTML。原答查看仍返回原答，不将显示后像冒充模型原答。

### 交接三：按字段角色组织重复关系

**输入**：原完整关系、已接受端点/父内容归属、已核连接与见证、各操作条件/动作/结果、v21图内edgeKey，以及已有三对读写显示组。G0先核出至少一组有可靠来源的真实分角色正例。

分组候选由**准确业务范围＋持有者/内容行身份＋目标身份＋物理连接字段＋有序路径＋角色位置**产生。必须使用已有准确表示/字段对应；列名相同、共表、中文角色相同均不足。取值与计算输入边不是引用关系候选。

- 字段引用、业务推进、查询观察和条件不是同一种关系。不能为了减少箭头把查询变成业务动作，或把“已保存引用”说成“已审核/已出入库”。
- 同一角色的重复字段说明只在已有来源和范围闭合时组成一个阅读组，原成员、完整定义、前像和出处均保留。不同操作/阶段/路径的内容作为分别可展开的面向，不宣告全文等价，不拼成跨操作AND。
- 多角色原记录可参与多个**图内边级**组；定位为`graphRef + edgeKey + recordRef`，不能把整个l247全局别名到调出关系。
- 调出、调入依准确字段角色分别成组。两仓不得相同属于涉及两角色的共同约束，须有已有明确依据；只在共同约束区展示一次，并回指两个角色。不能擅自从自然语言拆出新的逻辑谓词。归属不明的原条件继续附在原面向，不分摊给所有关系。
- 保存必填、查询筛选、审核配置、回写条件及计算转换分别保留。只有相同完整载荷、相同操作范围及相同外部审阅状态的重复片段可折叠；条件语义近似但未审定时保持独立。
- 找不到本图唯一合法代表、目标或字段冲突、父范围不足时，保留原边并给分项原因；不借外图首边补齐。正确独立组仍可使用。

**当前夹具验收**：有据时把l247的两个字段面向分别组织到两仓角色；l252/l253及已采用查询面向不丢；l254的共同约束可追溯。只有实际资格闭合的重叠连线才减少，G0不能证明的卡继续显示，不预先承诺固定减少几条边。示例名称/ID不进入规则。财务回写和采购条件作为正确兄弟保护，不顺便归组。

### 正式承载、版本及最少改动

原始`effectiveCatalog`、原答、原对应/采用决定不改。新增逐量及逐角色阅读决定放现有派生报告的新子版本，由程序核验前像和来源后生成；不是外部可自填的verified位或任意JSON Patch。本轮正式使用`ontology-semantic-correspondence-resolution-v6`有限增加`quantityPresentations`、`relationRoleGroups`；字段投影只允许formula/formulaLabel/unit，角色组保留成员edge地址、连接机制、操作面向、共同约束及各自出处。所有附加字段须经现有公开安全投影，不能暴露原答全文或本机路径。

新规则为`scoped-reference-rule-v3`、私有evidence-v2、recipe-v12、producer-v22；准备、执行、安装和独立读取已同步接通。selection继续原准确范围；原plan-v15/config-v27外壳未变时只绑定新内容摘要，不虚增外层版本。旧规则/v1证据、v21及更早结果严格分派；不改旧摘要接受新类/模板。新规则的准备、发送前（本轮零Provider）、执行、发布、重开及展示摘要一致。

| 必需位置 | 最小职责 |
| --- | --- |
| `OntologyBusinessViewImport.java` | 从已签原件定向准备量/角色依据，精确前像/范围/来源核验及新分支重算；不删除重复scoped基线拒绝门 |
| `OntologyRelationSemanticCompletion.java` | 受限逐字段视图、按图/字段/角色分组；正确兄弟/非目标边保真；不新增全局SAME |
| `OntologyCatalogRenderer.java` | HTML/Markdown共用正式已核视图；不自行决定业务答案；安全白名单及报告新子版本 |
| `business-view-v6.html` | 消费角色组/单量投影；点击分别核字段、条件、动作、结果；沿用原布局、六类箭头，不新创展示 |
| `OntologyCatalogPublisher.java`、`OntologyConfiguredRuntime.java`、`OntologyArtifactReader.java`、`AtomicCanonicalPublicationEngine.java` | 既有准备选择、producer/recipe/规则、公开报告及五文件安装/读取门同步；原始数据与历史边界不放宽 |

共**3个核心Java、4个既有接线/版本门Java、1个模板**，不是另建八个模块；测试扩展原SemanticCompletion/Renderer/有限CLI选择器用例。除非G0证明必需，不改Derivation、模型合同、Provider、原提示/Schema、共享Agent或第一层。不能只改三个核心类却漏掉正式Reader/发布门后称完成。

### 验证、工时与保全

按[验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施量说明归属与关系角色整理)先直接反例、最小实现、直接检查，再正式三CLI发布/独立重开/HTML点击。新增业务及开发/审阅模型均0；不重跑395。预计**2.5—5有效工时**，以G0真实资格和已有版本门可复用为前提；不是已发生耗时，也不承诺全域整理完成。正式正常路径目标3次大Java，重型串行，沿用2GiB堆。此前三CLI约139秒、峰值RSS约2.53GB仅作参考，不宣称本轮降低性能。

本节已完成**有限生产接入及正式验收**，实物由[本轮交付](../../reviews/evidence-ontology-quantity-role-refinement-delivery-20261101.md)拥有；最终run为`analysis-run:8c3e7af3bef56fbcf772276df8ce5ee1baebbe9cf75c14c8236176fdcd2852ba`。原始78对象、195关系、1578记录及所有旧决定保持。四条量/指标阅读投影生效；七图共14条重复角色连线折叠，21个角色阅读组及14份共同约束面向保留原成员。不是新增35条业务关系。107项相关直接检查、247项守恒及468项真实点击通过；签名归档3654项共3,050,064,041字节无漂移。模型及395派发均0。历史WITHHELD/CONTRACT_INVALID不因本轮新派生无问题而升级。

G0对四张量卡、四条关系及17份冻结见证核源，数量/金额有单独原定义，l247与l252/l253有同角色正例；l254原模型CONFLICT_REVIEW保持，不能仅凭已有源码facet核验自动消除冲突或删除其边。内核的量/角色及选材反例已先RED后GREEN；正式HTML已由生产CLI独立重开导出，未做导出后的业务数据补写。单量前像必须在展示normalizeBusinessKey等改写之前核验，否则展示增加key会造成误拒绝；HTML/Markdown与结构化阅读投影共用这一核验次序。所有未落生产实验的设计、结论、效果、限制、原答、失败及后续所需代码位置按[迁移保全索引](experiment-document-migration-map.md#未迁实验的结论效果与原件保全)留存。文档已合入、实验通过、有限生产接入与正式业务验收分开登记；不能借本轮关闭全局判同、未知币种、跨单位可比性、完整算法或性能Backlog。


### 实施后必须保留的机制与踩坑

- 单量前像先于展示增加key等规范化核验；规范化后的副本不能再冒充原记录前像。公式已正确时不在覆盖表中重复写公式，消费者从原正确值与受限覆盖共同取值。
- 新报告保留`fieldOverrides`、共同上下文及原答指针。单位权威明确为原答字面量回取，不能把回取单位当成所有单位语义已自动审定。复杂XML/输出不唯一继续不支持，不以中文解释补公式。
- 角色折叠同时要求本图准确代表、同字段/归属/有序路径及相同可用外部状态。l247两个角色只在各自图边组织；l254原CONFLICT_REVIEW及原边保留，已核源码约束仅作为SOURCE_FACET_ONLY阅读，不采用整条模型结论。
- 实际浏览器发现“JSON正确但单位行没有显示”；已用既有详情样式补单位行，并按新资源摘要重新准备、发布和独立重开。不能只检查嵌入JSON或静态关键字就宣称用户能看到正确值。原导出及旧classes保留，不更新旧摘要接受新模板。
- 正常路径目标三CLI；本次实际六次完整CLI（单位显示修正前后各一组）及一次配置预检拒绝，全部记录。最后组三步33.008/33.512/77.836秒，2GiB堆、最大RSS2,360,840,192字节；不是性能降幅承诺。配置必须指向现存且能核历史引用的日志库，不能因想隔离新文件而切到空库。
- 测试/计量脚本按实际协议取字段：发布目录的report在derivedView旁，HTML页签索引在根级；同一上下文的原说明也须逐记录比较。核验脚本错误不改业务数据来“配合通过”。浏览器沙箱的Mach权限失败属于环境，已在本机受控浏览器完成核验。
- 原件保全、四修复、三采用、非目标边和操作数保序是独立退出条件；解释变短或边减少不等于全局判同/量口径/完整算法/正式准入正确。所有未迁实验设计与效果仍按原件保全索引保留。

<a id="剩余三项跨来源判同计量可比性与业务生效条件待实施薄设计"></a>

## 剩余三项：跨来源判同、计量可比性与业务生效条件（有限实现）

### 目标与当前事实

本节拥有当前业务视图的三项有限整改；[验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#剩余三项薄整改验证计划待实施)拥有执行顺序和退出条件。设计已写不等于实现/业务审定通过。继续复用前述两层交接、现有核源/采用/显示组；不建设全局本体判同器、单位换算平台、通用谓词求解器或库存执行器。

冻结基线是正式v22 `analysis-run:8c3e7af3bef56fbcf772276df8ce5ee1baebbe9cf75c14c8236176fdcd2852ba`、其四条真实修复/三对采用、当前四量阅读投影/七图角色整理，以及指定v6。基线原始78对象/195关系/1578记录、全部原答、原采用与来源均保留。v6的69对象/191关系/1565记录是可订正对照，不是业务真值。

必须订正“剩余问题”的含义：

| 事项 | 已有真实材料 | 还不能声明什么 |
| --- | --- | --- |
| 跨来源类型 | 三项父范围共用一个核对；旧类型有出库＋调拨，当前查询观察只有已登记的调拨条件；三对字段读写已采用 | 不能断言所有查询结果与旧业务类型完全等价，也不能因为未判同就撤销三对已采用联系 |
| 计量 | 原答和SQL明确操作数量与金额分别求和；库存贡献另用基本数量；原单位与未知币种已正确分开 | 不能从SUM/同名/同表断言跨商品、跨操作单位或跨币种可比较 |
| 关系效果 | l254原答将同仓条件写为办理前提，旧评审又接受/拒绝并存；当前已审卡已纠正为拒绝条件。l275/l276已有调入/调出贡献、基本数量、删除过滤及强审核条件 | 不能把旧CONFLICT标签当新条件仍错；不能把已存引用或库存查询贡献当全部库存写入/回滚/实物交接已证明 |

**本轮可以零模型整理已有决定和已审事实；不能承诺缺少币种、换算或类型等价依据的目标最终全部通过。** 不要求具体单号、实际用户实例或运行日志来确认类型级关系。运行时配置值未知时展示条件分支，不把它当关系不存在。

### 范围与输入交接

选区从当前正式结果的共用父范围、已采用表示/端点、quantityPresentations以及相关业务类型已有的条件/库存贡献引用产生。只展开这些具名记录和必要依赖，不遍历技术邻居增加任务，不派395项阅读，也不将背景2314节点引入。本例ID和数量仅用于回归，不写入规则。

每个目标交接：准确记录地址/类别、定义与前像摘要、sourceBasis、原答task与Pointer、原审阅及决定身份/适用范围、对应字段/量/操作、有序路径、材料与来源引用。原答、已审源码面向和程序派生事实分别标作者；输入不得自填“已验证/应当判同/应当采用”。 G0中Agent新读源码的业务解释只能作为调查笔记，不能新写成已接受决定后喂回程序；采用仅依据既存受信语义或已有工具可核的机械事实。

先用现有Reader取得已封存内容；缺原文只沿已有同源引用/受限菜单补完整方法、调用点、XML及依赖，记录新增字节和核验。不能把“来源已在归档而尚未取到”记成业务缺证。不能恢复全部模型历史、新签档案、重跑JDT/SQL/前端分析或客户程序。

### 模块一：跨来源类型，只采用已经成立的对应

**输入**：两份具体定义、实例标识及范围、类型判别条件、完整已接受决定、来源和全部受影响的类型化引用。技术同源不是类型等价，来源资格不替代语义判断。

复用已有表示对应、端点定义对应和限定读写机制，分别回答三个问题：

- **同一观察的重复表示**：同一原答/Pointer及已核来源锚，可复用SAME_REPRESENTATION。既有两个“调拨单”观察的对应是正例，但不升级为它与旧“调拨出库单”全局同型。
- **已审的同一业务类型/端点**：只复用原有、已被接受、范围覆盖本次申请且前像未变的决定。现有商品/仓库端点对应作为可采用正例，原定义、面向、出处、角色和条件保留。不能拿它证明其父单据也相同。
- **查询用途与业务类型**：共用一次范围核对，保留限定类型内的已采用读写事实。日期、权限、查询筛选是读取范围，不自动写进业务类型；缺少某个筛选既不证明另一业务存在，也不证明类型完全相同。

没有已接受语义决定时，不从中文名称、同表、相似字段或自然语言条件产生新SAME。 状态/日期/权限不同不能直接拆成不同本体；共表但职责/身份/业务判别范围不同也不能合并。只有明确、已核且足以裁决的类型/范围事实才能登记不同或限定适用；无法核定则分别记录“已有材料未审”“确缺哪个来源”“当前表达式不支持”。不得将UNKNOWN当DIFFERENT，也不得新增全局别名来隐藏未决类型。

**输出**：分项类型/用途评估、准确依据、可复用决定或所缺项；同一父核对由多关系引用，不复制成三项独立错误。 独立业务本体计数继续按已核业务类型和已采用对应，不按原始定义条数；未审观察保留来源，不自动计成新主业务。已实现的计数/表示消重只做保护，不能报成本轮新成果。已有合法表示/端点继续生效；库存父类型全局等价目前未证，不承诺本轮合并。新的全局SAME及全引用重绑仍不开放；若G0发现必须靠它才可继续，局部延期，不扩建。

### 模块二：单位与币种，区分“能计算”与“可比较”

**输入**：量种类、公式/操作数、来源字段、过滤/粒度/阶段、单位定义或单位绑定、币种来源、已有换算及舍入依据、范围与来源审阅。沿用上一节单量投影，不再改正确公式。

程序只复用明确事实：来自同一已审单位定义的引用、已接受且适用范围相同的单位对应，或已经核过的转换路径。单位文本相同、同一商品、同一字段名、相同公式，都不单独证明可比。同一商品也可能以箱/件录入；操作数量不能擅改成基本数量。基本数量只在该商品已证的单位基准内使用，不据列名证明跨商品全部可比。

币种只取有准确来源的显式声明或已证的币种绑定/分组范围；中文界面、金额字段、格式符号、BigDecimal类型不能补出币种。源码只说明变量而未给固定值时，可表达“同一已证币种绑定范围内”，不要求运行时实际单据来确认类型级定义；若绑定一致性也无依据，继续未知。不从外部查汇率、不自行换算，不另建单位/币种本体库。

按比较目标分别输出：①已有计量依据支持的限定范围可比；②有明确依据的不可比；③公式/来源已核但计量依据不足；④有资料而尚未审阅/工具不支持。每项注明是单位、币种、粒度、期间还是转换路径的问题，不把所有问题混成“指标错误”。同一量引用的单位继承不等于跨明细汇总已可比。

**真实边界**：q146/m51的SUM操作数量是源码事实，不自动等于统一件数；q147/m52币种未声明。库存基本数量与操作数量口径各自保留。G0若找不到真实、已证的可比正例，不实现“自动判可比”分支，只接边界展示及来源继承，明确将正例能力延期；不能用人造的预期答案给真实记录补单位。

### 模块三：关系条件与效果，按操作、角色和阶段闭合

**输入**：已采用关系端点/字段、原条件与拒绝条件、已审动作和结果、相关方法/调用/SQL片段、参数绑定/配置来源/分支、输入量/方向/持久化证据。每份事实保留操作地址、来源节点及其条件顺序。

把现有事实分别组织为：引用登记、保存校验、查询读取、余额/库存计算贡献、实际写入/反向处理。此为通用动作阶段，业务名称不进入规则。只填证据已覆盖的阶段，不要求每条关系都有完整生命周期。 不适用的动作阶段明确记NOT_APPLICABLE，不算识别失败、不触发补读；只有当前确实要声称的效果缺必要链路时才记该效果缺证。

- 保存两仓字段证明引用存在；“相同则抛异常”证明拒绝条件。复用已审ACTION_REJECTION，不因原答仍标CONFLICT就反转当前规则，也不擅自清除原答状态。
- 已审库存材料的调入/调出方向、基本数量、商品/仓库过滤、删除过滤及配置守卫可零模型整理。现有XML中的“forceFlag为真才加status=1”必须保留守卫，不能改成“所有库存一定先审核”。配置来自现有getForceApprovalFlag调用；实际值未知不妨碍表达两个分支。
- 求和的加减方向只能取已审事实，或已有精确绑定到调用结果的加/减表达式，不能按SQL别名/关系名称猜。查询、保存、审核、回写及回滚各自条件不合并成一个AND；SQL同名参数的不同位置保持原地址。
- **VERIFIED但内容为空不构成动作证据**。本例l275/l276的已审卡actions为空，足以复用库存贡献说明，却不能由“actions状态VERIFIED”补出持久化或实物完成动作。
- 要声称写库存快照、执行增减或撤销/回滚，必须有对应完整调用及参数/结果绑定、写入语句和适用条件；重新计算余额写快照不能说成“直接加本次数量”。既有索引/审阅缺少这段时先定向补文；不能薄核清就保留该效果未证，不建设新数据流/全算法证明框架。

**输出**：逐关系/角色的已核条件与效果范围、缺失阶段清单、原冲突状态及当前已核面向的区别。允许“引用与拒绝条件已核、库存贡献已核、写入/回滚未核”同时成立；局部缺口不撤销四修复/三采用，不升级整条历史候选或正式准入。

### 能零模型解决、确实缺证及未来补审菜单

| 类别 | 零模型可做 | 必须如实保留 |
| --- | --- | --- |
| 类型/观察对应 | 复用已有准确表示/已接受端点决定；共用一次范围核对；保持限定适用 | 无范围等价决定的库存父类型：已有资料待审，不直接说缺源码；没有完整身份/职责/条件依据时才列真缺证 |
| 单位/币种 | 准确原单位/量种类与原公式继承；复用已有已审单位/转换；分开记录计量不足 | 本批未声明币种、跨单位换算/统一粒度不足；新模型也不能凭空补出币种或汇率 |
| 条件/库存效果 | 复用两仓拒绝条件、两方向贡献、基本数量及审核守卫；原冲突与当前面向分栏 | 写入/撤销链或参数绑定没有闭合时只保留未证效果；不要拿“源码存在”冒充链路已经核完 |
| 补文/补审 | 同源Reader可回取的缺正文先补齐，不需要LLM | 正文齐但业务含义仍歧义，单列具名补审目标及准确剩余问题；本设计不授权任何模型调用或人工补写答案 |

未来确需模型审阅时只列菜单，写明固定双方/原结论、剩余问题、允许变化字段和完整必要来源；默认关闭。本轮不自动发出、不以新run绕过历史三次额度，不机械逐份复审。不向模型询问“请猜币种/请按名字合并”。

### 最少代码接点、合同与消费者

此v23历史配方的核心为Importer准备/核源、SemanticCompletion有限派生、Renderer与原v6模板消费，不加生产模块或执行框架。结构化报告v7新增typeScopeAssessments、quantityComparability、effectConditions三个数组；原report字段/记录/决定保持。每项携准确目标/前像、问题主题、适用范围、已有决定身份、事实来源和未证项；原答不能以这些程序字段补齐后冒充新回答。

下表列设计状态空间。当前有限实现只复用准确已采用表示、已有查询适用范围，输出计量依据不足/局部面向可用或待审；没有真实正例的可比、不可比、新全局DIFFERENT不启用。每项另带recordRef/主题/范围/前像及来源；不得只用一个总passed覆盖：

| 数组 | 分项决定 | 不能混淆的边界 |
| --- | --- | --- |
| typeScopeAssessments | REUSE_ACCEPTED_MAPPING、SCOPED_APPLICABILITY_ONLY、UNRESOLVED、DIFFERENT；另记比较主题REPRESENTATION_IDENTITY/ENTITY_TYPE/QUERY_WITHIN_TYPE | 不同主题不能互相升级；DIFFERENT须有已接受且适用的明确依据 |
| quantityComparability | COMPARABLE_IN_SCOPE、NOT_COMPARABLE、MEASUREMENT_BASIS_MISSING、REVIEW_REQUIRED、UNSUPPORTED_EXPRESSION | 未知不等于不可比；来源/公式已核与可比性分别保存 |
| effectConditions | 按效果保存REVIEWED_FACET_AVAILABLE、REQUIRED_SOURCE_MISSING、REVIEW_REQUIRED、UNSUPPORTED_EXPRESSION或NOT_APPLICABLE | 原模型冲突、当前已核面向、完整效果覆盖分栏；局部有证不升级整条/完整算法 |

准备端产生程序核验上下文，不能接受外部自造“已审/可比/SAME”位。使用rule-v4/evidence-v3、recipe-v13/producer-v23，沿用plan-v15/config-v27外壳只冻结新摘要，不改旧配置接受漂移。Runtime、Publisher、Reader及AtomicCanonical门同步，原五文件及公共接口不变。新报告严格读取且三数组缺一拒绝，不把旧字段改名后冒充新审阅。

此v23历史preparer拒绝再次套用已scoped的v22；这不是当前正常第二层恢复旧父链的要求。先复用准确v19源及原已采用选择重现v22内容，再附本节评估，以v22核所有既有字段/图边守恒；不删除该拒绝门、不恢复395执行历史。无法精确重现时先定位差异，不继续加评估掩盖。

**版本继承不能只加枚举。** 实施前源码把边保真限定在rule-v2/v3，把量/角色选材和投影限定在rule-v3；若v4只增加报告字段，会绕回已修的全局首边路径且漏四量/角色整理。本次已通过反例修正：v4完整继承v3选材、核源、边保真和量/角色投影，再追加评估；两项能力getter、producer优先选择与重开严格分派一起验证。正式业务视图逐字段重现v22，不能用图看起来相似代替。新类型未审、计量未知或动作不适用，不接回旧pair/quantity资格门撤销原采用。

新增可选面向缺正文/无已审结论时输出局部缺项，保住可重现的既有结果；共享sourceBasis/摘要漂移仍按原安全门阻断本次派生，不能以“继续其他项”为由忽略来源错误。调查方案只复用已有受限接口：重新模型全判同/另造换算与条件证明平台超出范围，仅改页面标签又无法保存依据，故不采用。

HTML/Markdown/结构化业务查询共用正式保存的评估。沿v6布局，在对象详情展示对应适用范围，量详情展示计量/币种边界，关系详情分操作列条件与效果；旧冲突放历史折叠区，当前已核规则正常可读，不在每条主边上堆通用“待核”。新评估不删原节点/成员，不新增没有依据的动作边。

**G0及实际程序职责。** 真实四量、六条相关关系、17冻结见证与67图已预核；没有统一单位/币种的真实可比正例，故不实现自动判可比。正式准备独立从签名原件取回4量、5角色、1已采用表示和7关系面向，不读取私有G0输出当答案。该v23历史配方每次在原v19与原选择上重现v22，再附评估；v24/v25正常路径只读已存紧凑语义及决定，不重做此历史配方；表示映射必须匹配原已采用决定、两端前像及原答锚。来源公式和单位字面量不升级为汇总可比性。

**显式XML条件的有限投影。** 复用既有DOM，读取已核select范围内if节点及其完整父if路径；include未展开不宣称查询全集闭合，choose/非select保持未支持。可选条件保存operation、when、optional、xmlNodePath与原文摘要；只在查询面向展示，保存拒绝条件不混入查询条件。复用的查询片段可折叠查看，不重新解析全库SQL。该能力不同于完整算法或调用→SQL证明。

**分面与历史边界。** 实际l275也有历史CONFLICT_REVIEW，和l254一样保留原状态；已核方向/查询口径可以单独可读。空actions即使块VERIFIED也不进入动作证据，查询为NOT_APPLICABLE。当前不产生库存持久化/撤销完成声明，完整算法仍未证。新面向前像/来源失败只产生其局部处置，不撤销旧三对采用或四量投影。

### 验收、工时与非目标

采用[同一验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#剩余三项薄整改验证计划待实施)的G0正例门、直接RED→最小实现→GREEN、一次正式三CLI/独立重开/七图点击。旧四修复、三采用、四量投影、14条角色重复折叠及67图其他内容守恒。正常正式三CLI、2GiB堆，重型串行；不为每个目标各重开一次。最近完整组三步144.356秒/峰值RSS2.361GB只是样本，不承诺本轮性能下降。

本节有限实现与正式验证已完成，详见[实际交付](../../reviews/evidence-ontology-identity-unit-effect-delivery-20261101.md)：120项直接检查、193项守恒、七图500项点击通过；新报告保存3项类型/范围说明、4项计量边界和7项已核局部关系面向。v22完整目录、展示数据、67图和旧决定逐项一致，原件全保留；四修复/三采用不降级。

三次正式CLI共143.786秒，2GiB堆，最高RSS2.428GB；未新增模型或395派发。这是当前路径实测，非全局性能承诺。工程、有限面向与全部语义分开验收；完整父类型等价、计量可比性、强库存效果/算法及历史冲突继续保留，不以有限实现关闭后续语义义务。
> 当前解释订正：旧调拨类型的条件是`type=出库 AND subType=调拨`，不是“出库、调拨两个业务集合”。查询额外过滤、期间及返回行数不必等于完整业务类型才可观察该类型；完整类型同一仍需有据决定。已有冻结源码和原答包含基本单位换算、库存更新/插入、删除后重算及有条件反审核后重算。因此下述“写入/撤销未证”表示该有限评估分支未闭合主张，不是缺少全部源码、业务没有效果或Luna完全没识别。旧v23核心评估未选择已有action-result；v24同级readiness已纳入，但其持久化/反向/算法仍为NOT_EVALUATED，不能靠默认false推成无源码。剩余准确实现见[当前收口设计](production-closeout-design.md#四效果和显示组先分开判断再决定是否写代码)。

