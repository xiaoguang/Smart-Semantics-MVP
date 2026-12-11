# Source Code Analysis Agent Instructions

## 固定已批准方案，禁止以替代实现冒充接通

- 用户要求“接线、端到端、沿用已有页面/模板”时，实施范围是连接已有输入输出；不自动授权重设计页面、改变布局/样式/交互、替换合同或另做脚本展示。实现方便、新数据结构不同、旧路径暂时不通，都不是替换方案的授权。
- 修改前登记准确目标文件、允许修改的接点、禁止修改的资源及来源摘要；先用真实上游数据核现有消费者。固定模板的非数据部分必须守恒；验证失败就报告实际差额，不自行改验收标准或换一个容易完成的页面。
- 新数据只做机械适配，不带入旧答案、不推断新业务含义。无法在已批准边界内完成时，暂停对应写入分支，说明“哪个输入不能被哪个现有消费者接受、最少还需改什么”，讨论后再继续；不得先做替代品、再用补写设计追认。
- 正式交付必须由约定的生产入口实际导出，并标明输入与输出引用。Java正式导出不等于使用了约定模板，脚本生成的相似页面也不算该入口贯通。先核实际分派和固定模板守恒，再宣称完成。

## 核心职责：组织证据，不保证模型语义正确

当前逐文件移除与替代方案见[阅读驱动结果设计](docs/modules/evidence-ontology/reading-driven-output-design.md)及[移除台账](docs/reviews/semantic-output-removal-ledger.md)。本轮普通生产路径实施与指定历史守恒已完成，证据见[生产交付](docs/reviews/reading-driven-output-production-delivery.md)。新路径退出程序语义裁定，历史实现按原身份只读保留；原全范围业务父计划和新Luna效果没有因此完成。

- 框架负责准确组织源码及调用、条件、实参和出处，交给模型作第一次业务识别；再组织首轮原答、必要原文和已有决定，交给模型第二轮精读。允许为可读性细化证据粒度、去重复和准确定位，不能夹带预设业务答案。
- 通用结果检查关注：识别了哪些本体；本体之间有哪些关系及各自约束条件；有哪些指标、维度、规则；它们声明作用于哪些本体、属性或关系，引用是否存在并被忠实保存。可以报告未识别、未关联和未知，不要求预定对象、预定关系、特定数量或公式。多条联系、不同角色和各自条件分别保留，不预设全局唯一父对象或只能有一条关系。
- **第二轮精确识别从真实用途出发。** 按用途精读可在必要证据上发现并分别保存新候选，合法空原答也可进入。已有记录复核用于对明确记录提出意见。候选、核对意见和业务采用分别报告。由模型判断真正出现的对象、关系和公式；程序保存结构、引用和依据。适用范围见[第二轮精确识别设计](docs/modules/evidence-ontology/second-reading-precise-identification-design.md)。运行沿用明确授权的模型、用途和调用预算。
- **LLM读错就是一次模型识别失败。** 不要求百分之百正确；不得把每份错答自动变成证据重建、专用校验、新纠正合同或生产改造任务。先以实际输入和原答区分缺证、程序传递错误与模型能力问题；模型错答本身不是框架缺功能的证据。
- 允许有边界地改善阅读：调整证据粒度、提示词，缩小单次阅读范围，或在明确预算内增加阅读次数；保留必要上下文与原始失败，比较真实效果，不承诺必然读对。不能把这些阅读调整变成不断增加输出义务、专用业务约束、递归前置或生产修法，造成无法收敛。
- 不为某种公式、数量分类、计算阶段、实体类别、父归属或关系形状增加“必须这样输出才正确”的程序规则。程序不替模型推导业务公式、实体、关系或其真假，不用专用分支逐例兜底模型能力。基本可解析的数据格式、真实引用及来源/权限检查与业务裁定分开。
- 如实保存模型原答、错误、分歧和未知。已有通用阅读/核对/纠正能力不自动取得新增调用授权；模型核对也可能错误，不为追求全对反复扩权限、递归扩任务或强制ACCEPT。错误结果不得被标成已核正确，未核结果可以准确呈现。
- 已验证实验迁入时，先保持其真实输入、任务和输出含义，完成必要的执行、保存、读取及第二轮交接，再报告真实效果；不能边接线边扩大业务要求。只有实际证据证明通用程序错误时，才另行设计最小修复，不能以补写设计代替用户授权。
- 工程贯通和识别效果分开报告。识别效果不佳可以是端到端运行的真实结论，不能靠强制输出形态、隐藏错误或不断改程序制造“完成”。这些是当前目标的最高职责边界；冲突的旧专用规则属于待审实现/旧设计，不是继续扩建的依据。历史合同和原件保持，生产代码变更另行批准。

## 设计与实现解释规则

以下规则适用于本模块的设计与实现讨论、说明及文档：

- 解释设计与实现时，以当前代码和实际产物为依据。
- 明确区分：已实现、设计目标、推测、人工举例。
- 说某个数据被下游使用前，必须核对实际读写链路。
- 不把自己阅读源码得到的结论说成程序输出。
- 没有查证就说“未核实”，不要补充听起来合理的解释。
- 按“输入、处理、输出、实际消费者、当前问题”回答，先讲结论。

## 根因与业务正确性的默认证据门

- **区分接口控制与业务验证。** 完整格式在Provider返回前失败时，先用同一路由的极小中性请求区分基本可达性、输出合同和输入载荷，按结果停止后续控制。控制照真实预算记账，原件保留，但没有业务采用权限。不要为每项中性控制重新恢复完整业务父链；业务阅读、正式发布和新进程重开仍须独立满足原来源认证。格式整理只有离线等价和实际可达性证据，不能仅凭错误名宣称已查明远端内因。

- **`max_output_tokens`先复用历史格式排错。** 先查本项目已验证的共享枚举/同结构分支分组修法，再逐项核实际捕获的完整输出Schema、成功格式及真实下游；不能只看错误名、顶层字段或文件大小。至少核引用闭合、required、封闭对象、枚举预算、不支持关键字及重复分支。等价整理必须反向展开证明所有字段/选择/联合约束不变，旧格式仍按原字节读取，新格式取得新请求身份。随后最小真实验证，不原样反复重发、不先增加token限额、不重做采集或转去改HTML；离线等价不冒充远端故障已修复，格式通过不冒充业务正确。 若完整实发请求与历史成功件逐字节相同，且完整原Schema的有界可达性探针已通过，不得继续凭错误名宣称客户端Schema违规或猜字段修补；保留远端原因未证边界，按已授权预算有限复验，格式探针不能充业务回答。
- **程序已固定的完整单元坐标不让模型重复生成。** 若每个获准unitRef严格对应唯一完整范围，可用新合同只选择unitRef、程序恢复原范围；先证明整个菜单双射及来源守恒，旧tuple合同仍严格读取，不能放宽到任意子段。统计enum、const和分支风险，但官方未说明的服务内部计数不得宣布为唯一根因；零token格式失败不能说成模型业务错答。
- **核对输入先核重复正文和实际字符门。** 完整后像若再次嵌入已交付源码，优先共享同源、完整且逐字节相等的文本；认证值保持完整，模型投影与回读在同一拥有者处逐值互证。不能删必要源码、改容量上限或让已占用taskKey换字节重试。容量门按实际Provider的计量单位检查，不混淆UTF-8字节与UTF-16单位；派发前拒绝没有模型答案，reservation和历史原样保留。
- **核对键不能把机械匹配负担交回模型。** 原提案有唯一localKey时，新核对合同优先用这一准确局部键，程序双射回私有atomRef；不让模型在输入顺序与hash排序两套位置间猜对应，也不按业务名称重绑。发现理由错挂须保存真实raw，不能开发者调换理由后采用。端点旧问题按准确字段范围保留；行为槽错引不自动证明主身份不存在，但程序位置正确也不强制业务接受。
- **候选可核对不等于正式可采用。** 语义完整性和合法未决标签应交实际后像核对，不用额外解析门阻止第一次审阅；来源、权限、准确键与前像仍严格校验。不得为改两个审阅标签再次启动业务纠正，也不得由程序把未决标签改为已核。必要主张、字段和条件未通过独立核对时，旧有效结果保持。
- **已绑定的实验原件不可作为进度文档改写。** 原答、请求、源审诊断及方法门一旦被goal/授权/回执按SHA引用，后续更正另存带准确原摘要的订正文件；不能原地更新使既有证明失效。当前设计/计划维护事实，历史原件保持。已完成回答采用按真实两答各自拥有者及启动认证，不制造成功报告或要求尚有下一轮额度。

- **先验证阅读方式和交接，再做必要生产接线。** 用准确材料及实际请求检查已验证读法是否被忠实迁入，语义效果如实评价；模型仍错不要求先修到正确才结束，也不因此持续扩接口、预算、恢复或依赖审阅。中性测试、Schema、发布/重开只能证明对应工程行为，不能冒充模型语义正确；有证据的通用程序错误另作最小设计，不以补写设计代替授权。
- **先用真实上游值验证消费者。** 定位选择器、程序回取后的引文、原生值和公开投影是不同表示，不能凭自造测试形状互相替代。迁入前先取一个真实最小输入调用真实消费者；特别是已采用修改日志可能保存原始定位选择，而当前值保存已回取引文。复用已有认证与转换见证，不重复造转换器；中性夹具必须按已核实的上游合同构造。通过后再做重型恢复、发布和重开。
- **派发前验证实际执行入口，不只验证Material。** 多用途请求的执行Scope来自已冻结scopeTaskRefs，不能只传目标的原任务。新检查策略须在Material、Loop和Refiner实际入口一致分派，复用同一个既有策略谓词；原历史Gate仍按其旧合同读取。方法探针先调用真实执行请求构造/权限校验并用禁止调用的Provider证明没有派发，再进入真实模型；不能用不断创建预算段或真实启动来发现本可零模型拒绝的接线错误。
- **方法探针必须继承正式路径的核对策略。** 从上游初始材料直接准备当前纠正时，不能漏掉正式Runtime原本调用的当前值认证、validateCurrentRecords、准确diagnostics和其输出合同。旧分支Material/Scope通过不证明新路径已复现。派发前核实际请求里的策略及其必要输出（如实际后像、结构化语义与来源支持），不能只核model、范围和权限。缺策略是本次组装差额，不能倒称生产没有该能力；旧答在新Schema缺字段被拒也不能证明模型语义已经修好。程序唯一定位能证明位置，不能强制业务接受或以过强旧策略替代当前支持核对。
- **纠正单位与验收单位必须一致。** 修一项关系端点或计算组成，不得默认升级为整记录所有字段、端点对象全部行为和递归依赖都先独立审阅。 端点修订也不得默认强制重填两侧基数；确需判断数量时，先定义固定端、计数端、计数对象及适用路径。核清连带影响不等于重写所有连带字段，角色接受不能顺带认证未证数字。先列出该结论实际依赖的身份、角色、条件和量口径；必要依赖必须核，其他未审内容保留原状态，不自动变成新任务。不能简单删掉全部依赖检查，也不能将局部接受冒充整个对象已审。
- **禁止以新增语义门补救模型错答。** 模型连续读错仍可能是模型能力限制。先核证据是否真实交付、程序是否传错/存错；没有程序错误证据时，不继续加专用修法、强制答案形状或扩依赖。允许有界调整证据、提示和阅读策略；新读取用最简单结构/真实引用检查，不要求先把业务答案修全对。
- **程序事实与模型语义分工固定。** 地址存在、前像、权限、来源字节和连续行位置由程序核验；对象边界、端点角色、公式业务含义和证据支持由模型阅读核对。不得让模型反复重判程序已经证明的字面事实，也不得因为字面事实成立而强制业务ACCEPT。 纠正前必须同时核原答与投影的实际字段：原答只存角色或方向、地址由程序生成时，模型纠正原始语义选择，程序从同一已核映射重投影；不能要求模型改原答不存在的生成字段，也不能仅放开原字段而保留旧派生端点。CHECK与新进程重开必须核实际重投影后像。
- **核对接受必须标明接受的对象。** CHECK接受一份MEMBER_REVIEW的NEEDS_SOURCE意见，不表示接受原业务值；必须同时检查statement处置、实际目录成员状态及来源事实。原答的callRef等字段UNRESOLVED只能证明未绑定，不能证明实发菜单缺项；先独立核原请求的可选菜单、typed前置和实际源码，再区分材料缺失、程序未认证与模型未选。没有typed CallPair不等于没有代码或参数，空stageRefs也不等于必须补采源码。输出诊断不能倒推输入不存在。
- **分组阅读保完整范围，不给每片强加全根阅读。** 比较任务应先保完整认证根，再按本片实际比较的两侧完整定义、typed依赖与有向调用/实参/条件闭包交材料，所有片的覆盖可核。REPORT_ONLY可选菜单不是逐项全面复审义务，不能把许可组合数变成几千新阅读或坚持每片展开全部先验。根技术gap的事件数及原摘要保留，片内按准确用途投影；gap列出的其他用途源码不是每片强制正文。未展开不当已审，模型上下文与程序验证依据分别标明。
- **核对覆盖落在实际主张上。** 实验或新合同也须阻止空“同意”跳过实际回答：程序签发实际记录/关系/作用范围及非空条目的固定核对槽，返回键与已给菜单对齐。关系核对需覆盖实际两端、证据和范围，不能仅核状态词；业务未知/未报告不制造额外全面核对。优先用父记录覆盖，避免逐句递归或扩到整图；程序位置正确不强制语义接受。草案反例不能倒称所有旧正式合同都有同一漏洞。
- **精确出处必须保留字段归属。** 旧主证据与条件/动作证据分别定位；不能把各槽准确位置并成一个可写菜单而让模型互借。共用完整正文和可读出处不等于共用某个字段的精确匹配权限。实际Schema、后像回取与保存重开应共用逐槽规则；完整连续单元仍可作为另选依据，不能固定旧原句或强制业务接受。
- **新旧输入要在同一认证表示下比较。** 新Material经已有认证路径补入用途时，不能直接拿历史directory原形状作严格期望值。应从认证原件生成有界的期望投影，再保持完整相等；不修改旧目录、补改supplied值或改为字段子集放行。测试必须覆盖真实旧形状，不只用已含新增字段的缓存。
- **同一材料的组装顺序不能制造权限漂移。** 菜单顺序参与冻结输入或Policy摘要时，在实际拥有者处固定组装次序，并用真实捕获请求验证不同合法调用顺序得到相同输入、提示与Schema。只对明确新规则规范化，旧身份保持；不能改为子集比较或忽略顺序来放行。正式失败若未捕获预期值，就保留因果未证边界；诊断只保存有限字段名和摘要，不再反复启动大父链查单个差异，也不泄漏私有正文。
- **规范声明使用自己的Codec生成。** 私有plan、接受声明或冻结载荷若要求canonical bytes，必须通过其真实CanonicalJsonCodec生成并回读验证；合法JSON不等于规范字节，尾部换行也不能擅加。旧失败文件与绑定摘要保留，新输入另存，不为格式错误追加业务调用。
- **父来源与当前执行意图区分。** 当前运行的绑定只投影所需共同来源、范围及预算字段，再登记本次意图；旧阅读模式、历史接受或上次操作标签保留在准确父引用/摘要中，不能整份父header复制后冒充当前执行。测试须覆盖真实父模式到当前准备、冻结及重开的消费者，单独Goal通过不能代替该门。
- **诊断也是待核输出。** 不得把先前Luna的问题措辞直接升级为确认事实。曾有供应商被诊断误称商品并传入后续问题单；任何错误分类、越权或缺证结论都必须回到当轮真实输入、Policy和来源核实，不能用后来规则倒推。
- **按业务结果报告进展。** 分列真实目标修正、必要核对、依赖工作、机制控制和工程恢复；失败无答不计业务错答，引用修补不计对象边界修复。调用占比不能直接当工时占比。不能用大量检查通过掩盖原目标仍未修改。
- **故障解释必须交代因果链。** 每个重要问题说明业务本来是什么、当时实际输入了什么、原答哪一处先错、程序怎样检查/保存、后续为什么没有修好；给可读的实际字段和两端对象，不能只报“错端点/未闭合”等名词。模型内部错答原因未证时明确保留，不能拿协议冗余或包大小冒充已证唯一原因。区分正式保存的错误候选与已接受结论；有限样本的问题数不得说成全业务链或全系统的问题总数。核查关联链时不能只看关系名称，必须解析其实际两端及作用范围。
- 采购真实提示对照已经出现反例：只补充引用一致性说明仍失败；选择的别名与完整引用都可能错误。不得未经验证固定信任其中一套并覆盖另一套，不得把“单次选择”尚未测试的方案说成已证明修复。事实、原答与限制见[四次提示对照](docs/reviews/procurement-prompt-schema-minimal-contrast-20261111.md)。
- 后续[单次选择真实对照](docs/reviews/procurement-single-selection-minimal-contrast-20261111.md)只支持有限结论：一份两端选对、现有程序映射一致，另一份未利用已给候选定义；方向仍有冲突。必须分开报告对象选择、引用映射、方向语义及未答，不能以映射的构造一致性宣称识别已稳定改善，也不能因模型说缺证就补采已有材料。
- [类型和方向约定的六次真实对照](docs/reviews/procurement-relation-direction-minimal-contrast-20261111.md)进一步证明：选对对象和查表一致不等于关系表达一致。补清FIRST/SECOND及REFERENCE方向后，三次仍有两次方向相反；另一次方向正确但基数两侧反置。不得把方向一栏通过计为整条关系通过，不得把新约定倒称原合同已有，也不得声称仅补提示已实现稳定识别。未证明模型内部原因时保留未知，不继续叠提示或接生产掩盖失败。
- [角色事实首组实验](docs/reviews/procurement-relation-role-facts-experiment-20261111.md)中，两类方向表达一致，但未完成准确跨用途对象对应，也未区分选择器发出与接收用途实际使用；独立核对仍全部接受。后续[零调用因果核查](docs/reviews/procurement-role-fact-check-causal-audit.md)确认READ/CHECK未共用完整任务范围、整包交付说明不能证明逐项使用、机械核验未提前接通。不得把原答没有明确声称的“业务员已落库”补造为模型错误，也不得把接收方法少一个命名形参直接推广为通用未收到规则。不得用同名对象代替准确对应，不得用事件载荷清单证明接收方实际消费，不得把程序生成一致或一次CHECK同意当成业务通过。首组未过时不展开后续五组或生产接线。实验Schema还须先核公开接口的总枚举等限制，重复来源菜单用等价共享引用；字节更小不代表约束更简单或一定合法。
- [共用范围及逐项使用实验](docs/reviews/procurement-scoped-item-review-experiment-20261111.md)已真实交接相同范围并改善发出／使用区分，但准确对应和出处仍未过；不能继续把未共享范围宣称为全部原因。同一事件可混合业务对象和当前操作环境提供的值，“接收方使用”不能证明“所有值来自同一业务对象”。整包提供方与生成句子也须接受来源检查，不能只归咎模型或只修文字。[零调用责任复核](docs/reviews/procurement-correspondence-origin-root-audit-and-thin-design.md)确认核对以更弱主张替代了本次对应／来源问题；核对意见须对应实际要证明的内容，不能用自由限制文字缩小主张后仍宣布整项通过。首组未过，保留两份原答，不展开后续五组。
- [同源盲核对首组](docs/reviews/procurement-correspondence-origin-blind-experiment-20261111.md)中，两次均识别操作环境来源，但对象对应一错一对、引文仍错，未证明稳定。研究投影还将未核准的范围内对应用于改写另一条关系的接收方，扩散了错误。[零调用复现](docs/reviews/procurement-role-substitution-root-audit.md)确认模型自报SCOPED_MATCH直接触发跨事实换号；限定对应不能当作可替换任意角色的别名，尤其不能在比较两答前先按其各自候选对应改号。来源观察未提供实体地址时不能按名称补造，也不能未检查同一前置中已有的准确关系就断言缺地址。第一轮已有关系引用时，二次核对先绑定该候选复核，不无故要求重填相同角色；绑定不等于语义接受。未采用的对应不能驱动其他独立关系角色替换；单份角色表达也须验角色守恒。合成正例或两次独立调用不能代替真实事实及表达验收；首组失败保持，不能事后改投影或提示重跑再覆盖失败。
- [绑定首轮关系的后继实验](docs/reviews/procurement-bound-relation-review-experiment-20261111.md)仅一组取得正确的关系／对应语义和原始角色保持，出处仍未闭合，未重复五组、未迁生产。原第一轮sourceRef本身可能错，不得当成已核来源；错源、逐字缩进差异和业务误判分别报告。不得将技术定位失败说成又选错对象，也不得据两次同意宣布稳定正确。
- 程序已经能够核清的材料交付、引用位置和存在状态，不再要求模型重复填写坐标/状态来证明读过；必要材料请求只能选择程序按实际出站值登记的有限菜单。字段需求须来自已有Schema或冻结问题，不能由业务名称臆造；业务未知不自动取得补文或采用权限。菜单正确不保证自由文字语义正确。设计和真实反例见[定义交付与业务未知](docs/modules/evidence-ontology/definition-delivery-and-business-unknowns-design.md)。 对本题实际直接引用、已有获准同版本原值且可唯一认证的定义，准备阶段优先由程序局部回取，不先新增模型询问；只补出站副本，不改当前业务前像或原件，不递归恢复历史。
- 薄实验也须复用既有职责分工：已有代码单元／行范围程序回取时，不为复用旧格式退回让模型重抄quote并重填文件sourceRef。程序回取与事后在模型指定文件中查句子不是同一能力；前者仍不证明模型选段或业务理解正确。先核实际实验Schema和消费者，不能用生产已有能力代称实验已经接通。
- [实际行范围后继实验](docs/reviews/procurement-line-evidence-review-experiment-20261111.md)已取得13段准确回取，限定业务结论正确而附带选段仍不完整。不得把“选到真实但不支持理由的代码”说成程序又取错文件或端点再次错配；也不得以字面回取通过宣布有据稳定识别。盲核对未看READ时只能提供独立结论，不能认证READ所选证据。首组完整门失败即保留原答并不展开五组，不改提示／格式继续试到成功。
- 已有记录的证据复核优先复用程序已存位置或同源准确原句，不无故让模型重做文件／行号选择。[程序先定位的六组实验](docs/reviews/procurement-program-located-review-experiment-20261111.md)已取得十二份新答的限定业务、出处与表达通过；这是本例组合方法的有限重复证据，不是生产迁入、自由识别稳定性或全部引文已修复。所给材料不等于已接受业务事实；多处匹配不能任选，旧错标与未定位项不改写，盲核对同意仍须源码验收。
- 当前第二层纠正流程的整记录／递归资格前置已被审查判定未达到通用薄闭环目标；未取得新设计批准和真实业务验证前，不沿旧路线继续堆补丁。具体取舍见[第二层定向纠正薄设计](docs/modules/evidence-ontology/targeted-correction-design.md)。这条规则不删除旧合同、不放宽历史核验，也不自动恢复暂停运行。

- 追加调用必须属于明确授权的有界阅读安排。调整证据粒度、提示或阅读次数可用于比较效果，但模型仍错不自动引发程序修复、扩大任务或反复派发。来源、权限、实际历史和预算保持；额度是上限，不必花完，不以“根因诊断”名义强求模型全对。
- 未证明的输入呈现方案不推广，但不得因此停止已证实、独立可做的确定性整改。分开“初始错答原因”和“错误为什么修不完”；不能用后者的修复宣布前者已解决。先验业务数据与上下游合同，再验展示，不从HTML倒推识别正确性。

- 用户无需逐次重申证据要求。根因、正确性、完成度、收益及新旧优劣的关键结论，必须关联实际输入／原答／来源、对应运行实现和可复核结果；只读推断、隔离复现、正式运行与业务验收分别标注。结论被新证据推翻时，直接订正原文并说明撤回部分，不保留夸大的摘要。
- 分开“最初回答错在哪里”“程序为什么没有修完”“修正后是否达标”。保存、Schema合法、引用存在、独立CHECK同意和HTML可用，都不能单独替代业务正确性；先核数据，再核展示。
- 宣称因果前，在真实实现及样本中核到断点；可零模型复现的程序问题先做零模型。模型理解退化的因果需要控制源码、任务、前置、模型配置、提示、Schema及实际改变的输入因素；没有同条件对照时，不把相关性写成共同根因，不把旧多轮已审成果冒充旧一次自动阅读。
- 在修改前冻结已知失败、正确对照及未参与本轮调整的保留样本，按源码判断对象边界、关系、归属、条件和量口径；不按文字一致、记录数量或模型自评分判断优劣。已知可修业务问题不能仅靠隔离、删任务或改分母宣布解决；真实缺证必须有准确缺项。
- 类型、关系、量等修改必须核对所有实际受影响的类型化引用及未修改兄弟；局部PATCH通过不能称整条业务修复通过。未采用的诊断可保留为待核问题，不得自动变成事实或扩大修改权限。
- 后续方案与调用预算先按真实准备的任务依赖图核算，包括前置、独立核对、纠正核对、失败和历史额度；不得把一个业务例子当作一次模型调用估算。停止／待批准状态继续有效，文档要求不会自动恢复运行或授权新调用。有限验收通过不得扩称全系统语义正确。

- **别名存在不等于模型按正确对象阅读。** 跨任务typed路径交接必须核实际解析到的定义，不能只核编号存在或听从回答里的名称。已有实证串义时，优先在模型阅读视图直接并列该准确原定义，并让独立核对复用同一查表结果；保留原候选状态、旧引文与源码，不补业务答案。逐值还原原输入、量化上下文增量后再最小真实验证。别名修对不等于原定义全部业务含义或引文已核，旧错源和具体业务子型继续分项处理，不为辅助槽反复重发整组。

## 双向审计与实施授权

- 双向审计依次建立实际代码模型、校准设计文档、从修订后的设计反查代码。审计范围和交付格式见 [双向审计提示词](docs/reviews/ontology-from-source-bidirectional-audit-prompt.md)。
- 有代码、直接相关测试或可追溯实物支撑的文档事实可以直接修正。查证后仍无法确定且需用户选择的设计问题，使用弹窗列出具体分歧、证据和影响，由用户确认后再改相关内容。其余独立审计继续进行。已批准的目标、合同及验收门保留为反查基线。
- 审计中的代码问题先报告。需要修改生产代码、测试、可执行脚本、配置、Schema 或模型提示资源时，依次写详细设计、沿正式入口到发布重开的真实消费者推导端到端可达性、列出修改与验证计划。设计写明前置、版本与兼容、失败处置、验收标准和待验证边界。推导依据不足时保留缺口。
- 最后由用户在 Plan 模式审阅计划并触发执行。审计请求、文档修订、详细设计和计划列出均不构成实施授权，用户确认某个设计取舍也不等于触发执行。
- 已获批准计划的实施期间，用户明确授权对证据和直接反例已确定的必要修复自行推进：先补入详细设计、推导和验收记录，再最小实施，不因增加一个确定需要修改的文件反复请求确认。仍不确定的业务判断或设计取舍集中讨论；不得据此增加模型预算、重发受限失败、手工补业务答案或绕过来源核验。该授权不把新的审计请求自动变为实施。
- 已授权的端到端实跑若遇到确定的启动、交接或验收错误，直接用原件复现并查明根因，做最小修复，验证原正例与拒绝反例后，从原始输入在新目录完整重跑。沿用该次已授权的范围和模型档位，无需为同类修复和重验逐次请示。把人工续接、保存结果的只读重验与一条命令完整通过分开记录。

## 设计先用成熟工具

- 讨论和审查保持客观，不讨好，不用已经投入的代码或时间逆向证明方案合理。
- 增加能力前，先判断它是否属于本项目的核心分析职责；非核心能力优先交给用户、Agent 和现有工具，不先创建内部子系统。
- 遇到复杂能力时，设计的必做前置动作是搜索常用开源项目和现成产品，再查其官方文档/API/源码。先列已有方案能做什么、怎样直接使用或薄适配，再决定本项目要写什么；不得先完成自研方案，最后才补几条引用。
- 没完成上述检索，不得仅凭记忆断言“没有现成工具”。若仍提议自研，必须列出现成方案为何不适用、该能力为何属于核心且值得承担，并先向用户讨论确认。
- 即使需要某项能力，也优先调用成熟实现，只写最小适配。不得自行重建 Maven 下载/仓库/依赖管理、通用语言解释器、编译器或类似庞大基础系统。
- 没找到合适工具不等于应该自己造。先提出有限支持、外部准备或延期方案；只有明确属于核心且用户另行确认的范围才实施。
- 工具的已有输出先返回给当前 Agent 解释；不要为了让 Java 自动解释所有失败而新增分类、修复、审批或恢复框架。
- Maven交接不依赖某个Agent临时补全：Agent仅提供官方输出文件位置及已明确的模块/JDK选择；源码根、编译设置和受支持的模块边由Java从真实输出确定性提取并绑定R0。不得让Agent手填语义JSON替代尚未实现的消费者；既有Skill若仍指示手填v1，以本规则及技术设计为准，按待实施清单撤换。
- 本轮的具体工具选择和撤换范围见 docs/modules/technical-analysis/ 与 docs/plans/technical-analysis-cli-and-vue-cleanup-design.md；设计修改不是运行客户工具的授权。

## Scope and target identity

- This directory owns the Java/Maven frozen-source-to-business-process Agent,
  its tests, fixtures, design, CLI and Java Interface. Step08 preserves only
  historical reading/query/rendering; new report generation is outside scope.
- The target directory is backend-agents/sources/source-code/, the Maven
  coordinate is org.sourceanalysis:source-code-analysis-agent, the display
  name is Source Code Analysis Agent, and the Java root is
  org.sourceanalysis.app.
- The approved directory, Maven, and Java-package reset is complete. The old
  sources/github-code/ path may occur only in Git history, preserved
  progress/history documents, completed migration plans, or unsupported-wire
  test data; it is not an active alias, symlink, compatibility reader, or
  second implementation.
- Do not modify V6, Pinned assets, formal models, formal evidence, existing
  source candidates, frontend code, shared contracts, or another Source
  Agent's implementation unless the user explicitly adds that scope.
- Target v0 supports frozen Java/Spring MVC/MyBatis source only. JPA, message
  brokers, schedulers, batch, reflection, AOP, SpEL, WebFlux, and unsupported
  constructs become explicit Gaps.

## Target package registry

- The public application seam lives at org.sourceanalysis.app.
- The historical step-aligned analysis packages retained during migration are:
  - org.sourceanalysis.app.analysis.inventory
  - org.sourceanalysis.app.analysis.discovery
  - org.sourceanalysis.app.analysis.graph
  - org.sourceanalysis.app.analysis.fact
  - org.sourceanalysis.app.analysis.flow
  - org.sourceanalysis.app.analysis.interpretation
  - org.sourceanalysis.app.analysis.knowledge
  - org.sourceanalysis.app.analysis.document
- The approved Step03–05 redesign adds internal owners
  org.sourceanalysis.app.analysis.persistence and
  org.sourceanalysis.app.analysis.material. They replace production Fact/Flow
  packaging responsibilities without adding numbered steps or public Agent APIs.
- The cross-cutting roots are exactly:
  - org.sourceanalysis.app.analysis.code (approved Java engine seam; not a ninth step)
  - org.sourceanalysis.app.capture.localgit
  - org.sourceanalysis.app.artifact
  - org.sourceanalysis.app.evidence
  - org.sourceanalysis.app.runtime
  - org.sourceanalysis.app.validation
  - org.sourceanalysis.app.adapter.cli
  - org.sourceanalysis.app.adapter.http
  - org.sourceanalysis.app.adapter.provider
- Future database analysis uses org.sourceanalysis.db.analysis; it is
  documentation-only here and must not be created in this source Agent.
- Do not create target, mvp, numbered analysis packages, common, shared, misc,
  utils, codemd, github, or linguan in target Java, Maven, artifact, schema,
  type, command, or fixture names. Put each rule at the semantic seam that owns
  it.

## Fixed jshERP offline acceptance source

- The user approved one read-only offline acceptance capture of
  https://github.com/jishenghua/jshERP.git at commit
  8c30ce7861570458920175e200bb2a6442713580.
- Capture may populate only this Agent's ignored local workspace. Analysis
  consumes the generated immutable manifest, never master or a live working
  tree.
- Do not run the captured repository's Maven, plugins, tests, scripts, or
  application. Do not silently refresh the commit.
- The DepotHead eight-file BOUNDED_PATH_SET is a walkthrough/local fixture,
  never repository-completion eligible. Do not present an old Gap/zero-Flow
  audit as a new measured result.

## Authoritative target design

- Source preparation's approved target is documented in
  docs/analysis-steps/01-verified-source-inventory.md and its source-preparation
  module contracts. Contracts, source readers, publication, revisions, the
  independent CLI/Skill and the Step05/M10 old-material new-execution gates are
  implemented; the final directly related suite (168/168) and quality checks
  have passed on the same source state. The scoped plan is complete. No
  later-step CLI split or real analysis is authorized. Necessary shared
  source/exclusion and saved-material basis checks are included.
- A saved exclusion list alone is not proof that downstream exclusion works.
  Prepared-source public reading omits excluded files. Historical Step05/M10
  material lacks prepared provenance and effective exclusions, so new execution
  under PREPARED_SOURCE fails closed. Its actual LEGACY basis is reopened from
  Step01 metadata before new consumption. Keep
  SOURCE-PREPARATION-DOWNSTREAM-EXCLUSION is closed for this fail-closed scope:
  a published/reopened fixture verifies Java/XML exclusions through the reader,
  Java project and persistence request/view. Preserve historical artifacts; a source-version mismatch must
  not trigger automatic JDT, Activity, or business-process regeneration.

- Main design and owning analysis-step/Module documents define active contracts.
  Step01–05 JDT-only navigation, optional persistence enrichment and Step05
  reading materials are implemented. JavaParser, strict graph/Fact/Proof and
  Flow/Capsule/M10 producers are retired; exact historical readers remain.
- Step05-to-Activity consumption, its formal CLI, M11 v3 persistence and the
  Step07 dual-source reader are implemented under the approved full-Activity
  plan. Step06 and docs/modules/activity-explanation/ own projection, complete
  reading, model-selected semantic slices, staged DRAFT/REVIEW retry and
  source/coverage. The fixed 325-packet real run and local quality checks are
  recorded in docs/modules/activity-explanation/full-step05-acceptance-20260923.md;
  its one upstream JDT gap and partial semantic status remain explicit.
- Preserve historical 326 Activities, new 418 Activities, raw model results and
  more-findings.md. The approved end-to-end implementation plan permits offline
  completion/reuse fixes and Step07 improvements, followed by unguided process
  samples. Product focusQuestion stays null. Full process expansion requires
  user approval after sample display; JDT/Step01–05 reruns, Activity regeneration
  and new reports are not authorized. See docs/plans/end-to-end-business-delivery-implementation-plan.md.
- docs/DESIGN.md is the target architecture. Current code, schemas, tests and
  historical artifacts may validate or falsify it but never silently weaken
  it.
- Maintain exactly one detailed design for each production analysis step:
  - docs/analysis-steps/01-verified-source-inventory.md
  - docs/analysis-steps/02-application-discovery.md
  - docs/analysis-steps/03-program-graphs.md
  - docs/analysis-steps/04-proven-code-facts.md
  - docs/analysis-steps/05-business-flows.md
  - docs/analysis-steps/06-flow-interpretation.md
  - docs/analysis-steps/07-repository-knowledge.md
  - docs/analysis-steps/08-nine-section-document.md
- docs/history/ is history only. It is not target navigation or a production
  contract.
- docs/plans/semantic-framework-ten-batch-implementation-plan.md is superseded
  history and must not be executed as the current plan. The next implementation
  plan must be derived from the active business-process discovery Modules and
  the explicit delta recorded in
  docs/plans/business-process-discovery-and-reconstruction-change-design.md.
- Update and review the applicable target design before implementation. This
  instruction does not authorize a Git commit, push, model call, source scan,
  capture, freeze, package or deployment; follow the user's explicit scope.
- README is navigation/capability indexing. Analysis-step documents own their
  step's detailed design, tests, Gaps, stops and current maturity.
- docs/modules/java-code-engines/ owns the approved engine Interface,
  JDT/Core internals, common material contract and two-phase migration.
  These are internal Modules, not extra production analysis steps.
- docs/modules/model-job-execution.md owns the implemented Java 17 model job
  pool, single YAML configuration, Provider/auth binding,
  private per-job saving, failure handling and direct verification. Synchronize
  its affected active consumers; preserve historical runs and completed plans.
  Section 7 owns the implemented material-checkpoint/model-batch separation,
  explicit v2-to-v3 state export and reviewed-job reuse. Do not reopen old plans.
- docs/modules/business-process-discovery/ owns the target Step07 deep-module
  split, ActivityUse/process contracts and deterministic process publication.
  Its target/current labels are mandatory: none of its unimplemented target
  outputs may be described as already delivered.
- Step07 and docs/modules/business-process-discovery/ own implemented system
  assessment, focused reading, DRAFT -> WRITE -> final RULE_REVIEW, private
  three-stage saving and producer v4 publication. Active supplements are
  navigation/history, not a second contract owner. Historical three-case
  quality did not fully pass; readability is distinct from factual correctness
  and whole-repository acceptance. Do not regenerate saved Activities.

## Current technical route and retirement boundary

- Current production is JDT LS navigation plus the JDT Core syntax helper,
  optional MyBatis/JSqlParser material, and Step05 reading packets by default.
  Explicit `assemble-materials --product entry-evidence-v2` with technical
  config v3 publishes per-entry evidence from the same saved three-operation
  chain. The independent frontend operation remains a design target. JavaParser,
  five-graph/Fact/Proof/Flow/Capsule/M10 producers are retired, not enhancements
  to re-enable. Preserve only demonstrably needed historical readers, DTOs,
  schemas and generic artifact observation; audit unused typed readers before
  deleting their dedicated tests.
- The current four-operation target is owned by
  docs/modules/technical-analysis/ and
  docs/plans/technical-analysis-cli-and-vue-cleanup-design.md.
  Existing three-command production and fixed-source results are real; their
  nested-call accuracy and intermittent query waits are not fully resolved.
  Do not describe completed Maven handoff/READY/SQL/materials as unimplemented.
- The target separates collect-frontend (R1) from backend collect-code (R2).
  analyze-persistence (R3) consumes exact R2; assemble-materials (R4) consumes
  exact R1 and R3, obtains R2 from R3, and matches HTTP requests there.
  R0 source preparation is unchanged. R1 must not require JDT/Maven/backend.
  Each backend entry gets one self-contained JSON, plus an index and frontend
  coverage. This design is not yet production; preserve old Packet readers.
- Official Maven classpath/effective-POM handoff is already implemented.
  User or authorized Agent runs Maven; Java consumes evaluated outputs,
  binds R0 and target JDK, and uses existing JDT. No Maven launcher,
  downloader, parent/BOM/profile evaluator or all-file diagnostic proof system.
  Known input/project errors block; unconfirmed diagnostic coverage is disclosed.
- Approved narrow corrections use JDT's own reliable call/declaration binding
  and exact physical site to prevent nested-call misassociation, distinguish
  confirmed external calls from unknown targets/query failures, retain necessary
  frontend source units, and project ORDER BY already returned by JSqlParser.
  Preserve legitimate implementation candidates. Do not build another resolver,
  JS interpreter, annotation processor, SQL parser or logging-name filter.
  Lombok and lifecycle wait investigations remain bounded verification;
  unproved causes and limits must remain visible.
- New schemas, producer receipts, source/version checks, storage/query and
  fixtures must move together according to the single runtime version matrix.
  Entry evidence uses R0-relative source paths and bundle-relative files.
  Capacity failures cannot truncate content then claim complete evidence.
  Scope the variable-file canonical-store change to this artifact and verify
  more than 64 entry files through real install/reopen.
- One Skill will orchestrate the four real commands; it is not an approval
  server or alternate analysis implementation. Current documentation work
  does not authorize editing the executable Skill or running customer tools.
  plan-materials is already retired; do not restore it as a fallback.
- Preserve full Java bodies, physical call positions, actual/formal arguments,
  hierarchy/definition/necessary implementation candidates and entry-owned
  expansion state. Sharing a method or cached query is not sharing an entry's
  final conclusion. Keep one physical RPC per session query key. The approved
  timeout fix preserves the pending request after a caller's wait expires;
  later callers reuse its eventual result rather than a stale timeout.
  Final failures remain cached; no automatic RPC or entry retry is added.
- ProgramGraphsExecution and PersistedProgramGraphInputReader currently serve
  JDT; their historical names are not deletion evidence. Historical JavaParser
  configuration decoding cannot instantiate a producer or fallback.
- The new technical design ends at saved Step05 materials. Do not rerun JDT,
  customer builds, Activity or business-process models during design work.
  New Step05 frontend material needs explicit consumer version handling; never
  discard its fields silently to claim old model consumers support it.
- source-preparation's completed fail-closed scope is separate from the new
  prepared-source-to-technical-production connection. Preserve old artifacts
  and more-findings.md. Cross-source-version incremental reuse remains deferred.

## Eight analysis steps and the business deep Modules

- The closed semantic keys and runtime directories remain:
  - verified-source-inventory -> steps/01-verified-source-inventory/
  - application-discovery -> steps/02-application-discovery/
  - program-graphs -> steps/03-program-graphs/
  - proven-code-facts -> steps/04-proven-code-facts/
  - business-flows -> steps/05-business-flows/
  - flow-interpretation -> steps/06-flow-interpretation/
  - repository-knowledge -> steps/07-repository-knowledge/
  - nine-section-document -> steps/08-nine-section-document/
- Numerical prefixes order docs/directories only. Java types, fields, packages,
  schemas, artifact IDs, tests and commands use semantic names.
- Keep all eight steps and useful persisted technical outputs. Step01 verifies
  source once; Step03 publishes JDT navigation and complete Java code; Step04
  adds optional persistence material; Step05 assembles reading materials with
  actual/formal arguments, controls, returns, boundaries and code fragments.
  Historic Proof truthfulness is preserved on reopen but does not gate reading.
  Do not introduce another evidence hierarchy.
- The pre-migration Step06 material path used BusinessMaterialBuilder and
  ActivityExplainer. The saved 326 reviewed Activities remain reusable. New
  material ownership is Step05; M10 is not newly installed and the existing
  Activity consumer is not executed in this scope.
- Step 07 exposes exactly two deep internal Interfaces:
  BusinessProcessDiscovery and BusinessProcessPublisher. Discovery owns the
  FrozenAnalysisCorpus, RepositoryBusinessCataloger,
  ProcessMaterialAssembler, CandidateProcessReconstructor and
  RepositoryProcessConsolidator internals. Publication owns the deterministic
  repository process catalog, coverage and business-processes.md. Do not expose
  those internals as new public Agent methods.
- Step08 has no production generator or new generation objective. Preserve
  historical reader, artifact query and deterministic renderer.
- These are internal Modules behind the sole RepositoryAnalysisAgent public
  Interface. Do not create a second POC namespace, parallel runtime, public
  Interface, compatibility alias or dual writer.

## Program and model responsibilities

- Current user-selected roles: direction, scheduling, design documents
  and review GPT-6 Sol / xhigh; root-cause diagnosis GPT-6.1 Sol / ultra;
  test writing Luna / xhigh;
  production code Terra / xhigh.
  Product business generation defaults to Luna / high in the logged-in
  ChatGPT Codex context. This does not change historical runtime identity or
  authorize a YAML edit in a documentation-only task. One job keeps its binding.
- Automated tests use frozen fixtures and a deterministic scripted Provider.
  They never invoke a live model, network source, API key or customer build.
- Live product tasks need current explicit authorization, one frozen input
  package, declared limits and preflight of the bound authentication context.
  A subscription Provider enforces ChatGPT auth, blocks API environment
  overrides and never buys credits or falls back to a metered route. No CLI
  switch preventing use of already-paid credits has been verified; require
  account-side checks instead of promising zero paid-credit use. Explicit API
  Providers are approved as a design option only and need authorization for
  each actual run; they never receive a failed subscription job as fallback.
- An Activity, initial catalog or repository-consolidation job remains DRAFT
  then complete REVIEW and saving. Candidate-process jobs alone target fixed
  factual DRAFT -> WRITE -> final RULE_REVIEW, with the final reviewer seeing
  the original complete packet, actual DRAFT and actual WRITE. WRITE receives
  the complete factual draft. Preserve complete structured process fields;
  after final review, no model may rewrite the published prose. Existing
  Activity jobs remain complete and reusable. Target Step07 first runs bounded
  repository-catalog discovery over compact Activity cards, then reconstructs
  overlapping candidate processes in parallel from complete selected
  Activities and requested saved source excerpts, then runs one bounded
  repository consolidation. Process rendering and historical report rendering
  remain zero-Provider; no new nine-chapter job is in scope. Shared Activities are immutable and membership is many-to-many.
- System type/business hypotheses belong in the existing global selection
  model call, after reading saved repository descriptions and all navigation.
  No fixed ERP/CRM/WMS classifier or industry routing is allowed. Business
  knowledge proposes falsifiable reading questions, never guaranteed features.
  Selection and one candidate reading check may retain, remove or supplement
  material according to those questions; Java only performs actual reads.
- For the cross-object target, saved catalog input skips its original model
  jobs. Global selection and each candidate reading check are separately saved
  single-decision jobs, not reviewed pairs. Every eligible candidate gets one
  reading check; the model returns a possibly empty supplemental request list.
  Java retrieves, never decides semantic sufficiency. Remaining gaps stay
  explicit; no third selection, automatic repair or Activity regeneration.
- Configure only global and each Provider/account service maxConcurrentJobs
  in the single YAML owner; the current model default is Luna/high; exact limits belong to YAML. These
  are in-flight job limits, not maxMaterialsToStart, Builder K or actual N.
  Eligible queued jobs are not skipped when a concurrency slot is unavailable.
  Multiple keys or fresh sessions sharing an account/project do not create
  independent quotas; declared/observable shared scopes use one Provider cap.
- Step05 is the sole current owner of entry reading-material relationships and
  related source excerpts. It consumes saved JDT methods/calls/candidates and
  optional persistence material, never reparses or re-navigates, and records a
  collected entry or a specific not-collected reason. Historical context and
  Capsule contracts remain readers only.
- Historical M10 material is strict read-only. New Activity projection directly
  consumes saved Step05; identical full bodies may be deduplicated, with all
  calls, candidates, arguments, control/returns and packet-local sources kept.
  Safe XML structure projection of saved Resource.rawSource is allowed; do not
  rerun JDT, PersistenceAnalyzer or JSqlParser. Java never uses an industry
  dictionary to assign business purpose, actor, outcome or process.
- ActivityExplainer reads a complete local activity package and REVIEW sees
  the complete actual DRAFT. Preserve full reviewed conditions, rules, formulas
  and narrative through process knowledge and final report, not only labels.
- An Activity package has an arbitrary positive number `N` of entries and
  scope-local keys `E1...EN`; package-local keys always map through the owning
  material to global entry IDs. Never hard-code four entries, compare by
  prefixes/substrings, or join bare `E1` across packages. Configuration `K`
  limits Builder packaging but is not the repository entry count.
- Historical M10 capacity contracts stay exact on reopen. New Step05 small
  packages use complete DRAFT/REVIEW; large packages use complete paged navigation
  and bounded model reading to select full semantic slices, each with its own
  DRAFT/complete REVIEW. No fixed-line chunks, lossy summaries or oversized
  whole-package merge/review. Keep partial slice scope explicit: one successful
  slice must not mark its whole entry fully explained.
- A structurally and scope-valid Activity DRAFT may omit entry keys. It still
  enters the one allowed REVIEW with the complete actual DRAFT and
  program-computed `missingEntryKeys`. Invalid JSON, unknown keys/refs, output
  budget violations follow the task's exact failure contract. Historical Activity
  and Step07 behavior stays unchanged; new Activity bounded stage attempts
  belong only to the model-job-execution and Activity Module contracts.
- The Activity REVIEW output has a required, possibly empty,
  `unexplainedEntries` key array. Reviewed activity keys union unexplained keys
  must equal the material keys and be disjoint; any remaining omission is
  fatal, with no third call. Java maps unexplained keys to program-owned
  `MODEL_NOT_EXPLAINED`, not a source/Proof Gap. Process/report model input
  groups them by material as `{materialContext, unexplainedEntryKeys,
  reasonCode}`, sends the context once, and keeps global IDs program-side.
  Current consumers retain the HTTP entries and reason; historical report content stays immutable.
- `PARTIAL` and `INCOMPLETE` in this semantic design are document-quality and
  acceptance conclusions, not new runtime/report enums. Closing a coverage
  set with unexplained entries cannot pass complete business acceptance.
- RepositoryBusinessCataloger uses compact, deterministic cards only to find
  business areas, aliases and overlapping candidate membership. Java must not
  seed sales, purchasing or another domain vocabulary and must not infer
  business order from names, shared tables or file proximity.
- ProcessMaterialAssembler validates candidate Activity IDs, reloads complete
  reviewed records once per distinct Activity, preserves each variant use,
  exposes statement handles and executes requests within the same frozen corpus.
  Reading may include any saved Activity, its exact M10 or new Step05 source, and verified text; new Step05 source selection is target-only;
  new excerpts need no old Activity owner or new Proof. Inject the existing
  VerifiedSourceTextReader, not a live checkout reader. Do not add
  JavaCodeIndex/MethodKey navigation or reparse for reading. It never
  reruns JDT, JavaParser, BusinessMaterialBuilder or ActivityExplainer.
- CandidateProcessReconstructor explains the selected Activity variants and
  exact rules in factual DRAFT, writes readable business content in WRITE,
  then checks the actual written content in final RULE_REVIEW. Original source,
  complete facts and actual writing must reach that final check; it returns
  the complete corrected process plus concise correction notes. The implemented
  three-stage path is undergoing the approved three-case real acceptance; it is
  not a completed whole-repository quality validation. Java validates
  structure and refs, not Chinese business entailment. Keep the original
  Activities immutable when a new source reading corrects their interpretation.
- RepositoryProcessConsolidator reads the existing complete reviewed Process
  JSON, not a new lossy summary. It decides KEEP/MERGE_INTO/REJECT and relations,
  but cannot rewrite prose. Only structurally identical full stage sequences
  after use-ID normalization may MERGE_INTO; differing sequences stay separate
  with relationships rather than being concatenated into a false lifecycle.
  BusinessProcessPublisher deterministically renders the closed result.
- Step08 remains historical read/query/render only. Future generation needs
  its own scope/design; do not preserve a second active generation protocol.
- Historical Activity, initial catalog and repository summary keep their exact
  DRAFT/REVIEW protocol; current candidate processes use three named stages.
  New Activity stage retries are the sole designed exception and do not
  extend Step07 into an automatic repair loop. A new candidate private
  record must save all three; an old pair is not a completed three-stage job.
  Check actual context at each stage. Initial capacity failure means zero requests plus a
  concrete uncovered reason. Once a request starts, transport/schema/runtime
  failure is fatal for that execution: stop new job dispatch; already-started
  jobs whose own preceding stages are valid finish their remaining authorized stages under existing
  timeouts and preserve outputs. This remains Step07's failure policy.
  New Activity jobs isolate package-local failures and continue other jobs;
  unsafe shared source/config/auth stops its affected scope. All stage attempts
  are saved; partial Activity cannot auto-enter Step07. Never switch Provider or fall back to
  an API key, replay an old request or synthesize success. An explicitly started
  new model batch may execute incomplete jobs under section 7; old STARTED and
  FAILED records remain immutable. Provider request journals are scoped by
  modelBatchId so a new explicit batch cannot be blocked by an older batch's
  uncertain STARTED request; completed job reuse still uses the validated job
  result and fingerprint. A new batch is not an automatic retry loop.
- Historical M10 `maxMaterialsToStart` is the explicit per-execution ActivityExplainer launch
  cap. Use the dedicated `FLOW_INTERPRETATION` materials-only target for
  zero-Provider planning; a final-document run requires a positive cap. A cap
  of one supports one-package quality checks before a wider run; packages
  beyond the cap receive `NOT_ANALYZED_EXECUTION_CAPACITY`, never implicit
  queueing or model calls.
- Internal DRAFT/REVIEW tasks contribute to one Reader Candidate. A frozen
  source still permits at most ReaderCandidateRound 1 and one separately
  authorized Round 2 replacement for named findings. Do not manufacture more
  candidates through internal tasks.
- Validate product quality in order: one small real core package, a second
  domain package, then the full repository. Do not promise elapsed time before
  these samples are measured.
- Observe/inspect, edit, and render are distinct. Observation and pure
  rerendering are zero-Provider operations; editing business content is an
  explicitly authorized generative action.

## Business source, technical Proof and truthful language

- Historical Step04 Proof retains its exact technical meaning; the new
  Step04 produces persistence materials, not new Proofs.
  Business semantics do not require one Proof/owner/accounting record per
  natural-language atom.
- SourceRef maps frozen file, exact saved range and snippet. Historical M10
  refs use their stored scope; Step05 source refs are packet-local and model S
  refs request-local. Resolve material/packet/request ownership before
  normalization; bare S1 or source:1 is never a cross-package join key.
- Model packets contain only allowlisted short refs, necessary snippets,
  technical observations and limitations. They do not contain source paths,
  line numbers, hashes, full Proof/Evidence chains, run/artifact/publication
  identity, Provider controls, credentials, budgets or host paths.
- The material-selection/reading-check tasks are a narrow navigation exception:
  they may see frozen repository-relative file keys, paths and line ranges and
  request literal searches or reads. They never see host absolute paths or
  execute source commands. Only program-resolved saved text becomes a ref;
  seeing a filename is not reading its content.
- Every Provider request supplies a closed JSON Schema generated from the
  current task profile and its scope-local allowlists (for example activity
  IDs and short refs). It must name the complete output shape, enums and
  capacity limits before a request starts; Java revalidates the returned JSON
  and remains the authority for reference scope and persistence.
- A model may reuse allowlisted refs and create scope-local business labels.
  It cannot create source refs, paths, lines, hashes, Facts, Proofs, Flows,
  human confirmations or external identities.
- Compact Activity cards are discovery/navigation material only. A card may
  suggest a candidate membership, but it cannot authorize a detailed stage,
  rule or transition. Those require the complete selected Activity and, where
  needed, an excerpt fetched from the already saved source corpus.
- Preserve concrete predicates. If reviewed material says `status=0` permits
  update, `status=1` is required for unaudit, or purchase status 2/3 rejects an
  operation, no later model or renderer may replace that with only “状态允许”
  or “满足条件”. When the source does not establish the predicate, say exactly
  what is unresolved rather than inventing a generic rule.
- Process claims use exactly `CONFIRMED`, `INFERRED` or `UNRESOLVED`.
  `CONFIRMED` needs direct saved Activity/source support; `INFERRED` is a model
  business connection consistent with that support; `UNRESOLVED` records
  conflicting or missing information. Java validates the enum and references,
  but does not score or hard-code domain meaning.
- Clear source context that constructs an object and calls a persistence
  operation may be described as “the system generates and saves the object.”
  This is code-defined behavior, not proof that a particular run succeeded.
  When source only shows an ambiguous boundary call, narrow the statement.
- If source clearly defines inventory registration or accounting-record
  creation, the report may describe that process action. It must not claim a
  particular run succeeded, a physical/external result occurred, or payment
  completed without runtime/external evidence.
- Never invent job roles, policy, unique orders, success counts, business
  sequence, accounting, stock effects, formulas or metrics. Reasonable
  cross-entry inference is allowed when supported by the package, with
  uncertainty concentrated at the activity/process paragraph rather than
  repeated after every sentence.
- Standard MyBatis mapper DOCTYPE is accepted only with all external DTD,
  general/parameter entity, schema and network resolution disabled. Inability
  to enforce those settings fails closed.

## Spring entry legality

- @RequestMapping with omitted method or method={} is valid, never a Gap just
  for being unrestricted. No restriction on either level means UNRESTRICTED;
  one explicit level retains that set; two explicit levels combine by union
  as Spring RequestMethodsRequestCondition does, not intersection.
- Do not invent GET or separate business activities for framework HEAD/OPTIONS.
  The explicit versioned methodCondition and discovery v3 reader are
  implemented. UserController#getOrganizationUserTree and
  MaterialCategoryController#getMaterialCategoryTree are now accepted as
  unrestricted routes. A future full-repository rerun may reconfirm the total
  denominator, but this rule is not pending implementation.

## Coverage, grouping and historical nine chapters

- FlowSlice is an entry-rooted technical slice, not a smallest business
  process. Flow, activity and BusinessProcess are many-to-many. A missing Flow
  does not erase an entry when the same frozen snapshot has safe located
  material; preserve the technical Flow Gap.
- Every discovered entry must be ANALYZED, ANALYZED_WITH_GAPS or NOT_ANALYZED
  with a concrete reason. One packet/group PASS never completes a repository.
- A deterministic Activity index card uses literal existing reviewed fields,
  including businessRules, conditions, steps, objects, inputs and results. It never
  truncates or replaces the full reviewed Activity. Catalog discovery uses all
  cards, possibly through bounded shards plus one consolidation, and must close
  every card as candidate member, support/standalone activity, unclassified or
  failed with a concrete reason.
- Candidate groups are semantic, bounded, overlapping and model-proposed; they
  are not consecutive chunks of 24 records and not Java joins on a domain word.
  Calls, identifiers, data relations, reviewed objects and source statements
  are context after a candidate exists. Cues do not prove order, causality,
  identity or merge. Same-name and different-name activities are not
  automatically merged; one Activity may have several process-specific
  ActivityUse records, including multiple distinct variants within one candidate.
  Deduplicate complete Activity bodies, not distinct (ActivityId, variant) uses.
  Do not silently downgrade PROCESS_MEMBER when its candidate membership is
  absent. For a sharded full-repository catalog, the complete DRAFT owns the
  Activity denominator. If REVIEW corrupts only its redundant 326-entry echo
  through duplicate or missing IDs, Java retains the complete DRAFT ledger and
  recomputes PROCESS_MEMBER from the reviewed candidate membership; a complete,
  unique REVIEW ledger that still declares an orphan PROCESS_MEMBER remains an
  error. Existing denominators remain Activity/candidate/reviewed process;
  variant omission is checked by REVIEW and sample semantic acceptance, not
  falsely advertised as caught by an ActivityId set comparison.
- Detailed process output must structurally retain purpose/scope, ActivityUse,
  ordered and optional stages with required business narrative, entry and
  rejection conditions, actions,
  state changes, outcomes, transitions, exact business rules, certainty,
  statement refs and source refs. Rules have explicit activityUseIds; those IDs
  describe business applicability, not evidence ownership. Any existing ref in
  the actual reading packet may support a rule, including context Activities
  and text not owned by a member. Only unknown or unprovided refs are rejected.
  A valid whole-method ref does not establish that every
  subtype obeys every branch.
  Models own that semantic review; Java must not implement Chinese entailment
  checks or an industry keyword blacklist. Query/statistics/configuration Activities may
  support a process without being forced into its main chronological stages.
- Incremental selection inherits untouched candidate/Activity dispositions,
  updates membership from final candidates and requires a remaining disposition
  when the last membership is removed. Reading only as context does not make an
  Activity a process step. Reuse existing coverage; no fourth business ledger.
- Guided and unguided acceptance independently start from the same original
  saved catalog, Activities and source. Unguided runs must not inherit guided
  candidates, read requests, packets or results. Report semantic findings and
  actual calls separately; guided success does not prove autonomous discovery.
- The final catalog must carry the actual selected OBJECT,
  FIELD_OR_DIMENSION, OBJECT_RELATION, FORMULA_OR_METRIC and QUESTION text with
  owner, certainty and refs. For SUPPORT/STANDALONE/UNCLASSIFIED Activities,
  BusinessProcessDiscovery deterministically projects this content from the
  complete reviewed Activity into ProcessDiscoveryResult. The publisher only
  validates and publishes that closed result; neither component may drop it or
  manufacture a fake Process.
- Repository consolidation compares overlapping reviewed candidates, preserves
  alternatives and conflicts, and closes every candidate/Activity disposition.
  Its model input is a deterministic business-complete projection: process
  identity, purpose, scope, participants, objects, Activity uses, stage
  narratives and predicates, rules, results and unresolved connections. Repeated
  statement/source evidence fields stay in the stored full processes; only the
  small process-level source-ref allowlist is sent for relation citations.
  If the single consolidation REVIEW omits a process from its long decision
  ledger, the program preserves that original reviewed process with KEEP. An
  unknown or duplicate process decision remains fatal; omission never deletes
  or synthesizes business content.
  It may not silently compress away conditions, rules, formulas or unresolved
  scope and then claim completion.
- Historical zero-entry or unprocessed-entry reports remain INCOMPLETE; this
  does not authorize new report generation.
- Historical Markdown has exactly the shared NineSectionProfile H2 sections:
  文档说明、业务目标、业务对象、业务活动、字段与维度、对象关系、指标口径、
  示例问题、待确认事项.
- `business-processes.md` is the primary readable artifact answering which
  business processes exist and how each proceeds. Historical nine-section
  documents remain readable; this task defines no new downstream generator.
- Historical Chapter 7 uses only formulas/definitions present in reviewed input. With none,
  it explicitly says no definable metric was identified. Natural-language
  truthfulness is checked by configured model review and authorized human
  sample review, not a Java business-language parser.
- The implemented Step08 renderer uses business prose and plain short refs only.
  Store raw file/lines/snippet in the existing separate source-refs.jsonl;
  do not append source blocks to Chapter 1, another chapter, or a tenth H2.
  Remove links to deleted same-document source anchors. Keep model inputs and
  reviewed chapter text unchanged; pure rerender calls no Provider and never
  overwrites historical comparison artifacts. This Step08 behavior is implemented.
- The current Step07 correction instead requires business stage narrative and
  clickable relative source navigation. With direct sourceRefs, a stage links
  to its process source index, then to sources.md file/line/snippet anchors.
  sources.md is a deterministic view of existing SourceReference, not new
  evidence or a frontend. Source blocks stay out of business-processes.md.
  Source links are optional and may be empty. Do not require a missing-link
  explanation, enrichment, special acceptance work or extra model call. Reuse
  existing source fields and do not block delivery over this non-core detail;
  focus on readable business steps, branches, concrete rules and outcomes.
- A technical receive/validate/execute/return template does not pass lifecycle
  acceptance merely by containing multiple stages. Actual business uses,
  branch-scoped rules and readable object transitions must pass model REVIEW
  and real sample review before scaling. No hardcoded business names in prompts.

## Persistence, reuse and recovery

- Keep observable ModuleArtifact/receipt and step publications. On the normal
  trusted path, build/compile/project each owned result once and pass immutable
  typed views. Publishers serialize, check type/ID/ref/budget and atomically
  install; they must not replay the producer's algorithm.
- Disk/new-process/import reuse verifies stored identity/hash/schema/ref/basis
  and read source bytes at the boundary. Explicit independent audits and
  mutation tests may replay algorithms; ordinary internal consumers must not.
- Implemented business checkpoints are:
  - Historical Step06: business-materials.jsonl, activity-explanations.jsonl,
    activity-coverage.json. Target new Step06 reads Step05 instead of installing
    M10; Activity v2/coverage v3 and private attempts follow integration-contracts.
  - Step 08: business-report.json, source-refs.jsonl, document.md,
    report-validation.json
- Legacy business-processes.jsonl/repository-business-knowledge.json are not
  consumed by the current process-specific route. Step07 v1 catalog/candidate/
  reconstruction/consolidation and four-file publication are implemented.
  The historical 46-process result does not prove lifecycle quality. Five-file
  v2 publication is already implemented:
  catalog v2, coverage v2, business-process Markdown v2, unchanged source refs
  JSONL v1, and new sources Markdown v1. Synchronize exact-set checks, producer,
  reader, registry and artifact query; keep upstream versions and old results.
  No changes to public Agent methods, PROCESS_CATALOG or the three owners.
  Current Step07 keeps those public schemas, writes private reading-decision v2,
  reading-packet v1 and three-stage reviewed-result v3 with producer v4.
  Exact Prompt/response versions belong to the owning process Module.
  Map new refs before closing the result, not by fetching in Publisher.
  Step08 remains historical reading/query/rendering only.
- Save business-materials after compilation and before the first model call.
  The approved job design has the coordinator save each complete reviewed job
  to a private run result immediately, then aggregate in stable material/group
  order and publish once at the existing fixed address. Target process
  publication waits for catalog discovery, every candidate disposition and
  repository consolidation. Activity jobs and target candidate-reconstruction
  jobs execute with bounded two-level concurrency and private per-job saving
  before stable aggregate publication. Workers do
  not mutate shared collections or repeatedly install differing bytes at one
  address. Keep Provider/job journal namespaces isolated, execution metadata
  outside model input, and each job submitted once. The approved Step07
  publication may replace its legacy payload set, but it adds no public Agent
  method, recovery subsystem or runtime state enum. In-process callers pass
  immutable objects without per-internal-operation fresh reopen.
- A simple inputFingerprint covers actual content inputs excluding a new
  runId, actual Prompt content/version, effective model/output configuration
  and Module version. Reuse requires equality; Prompt text or effective input
  changes invalidate the checkpoint.
- Do not introduce per-internal-Module fresh reopen, layered hash chains, a
  fixed total output count, whole-record replacement state machines,
  bridge/reconciliation ledgers or complex same-run recovery.
- Active v0 never resumes or replays an uncertain started Provider call.
  Same-run crash/worker takeover and terminal repair remain deferred.
- Preserve validated business materials independently of model outcomes.
  materialsCheckpointId names the existing receipt; reads require the full
  typed reference, saved material profile/producer and basis. sourceRunId stays
  the producer; a newly allocated AnalysisRunId is the modelBatchId/output owner.
  Direct model-batch execution must not call Capture, JDT, graph/Fact/Flow or
  BusinessMaterialBuilder again. Failed source-run state alone does not
  invalidate a completed material artifact. Do not delete journals, reset
  failure states or rescan merely to obtain new model request identities.
- Historical Activity and current Step07 cross-batch reuse is explicit and limited to complete, validated, privately
  saved reviewed jobs with matching content, source mapping, task sequence,
  Prompt/schema/profile and service/account/model/effort. Candidate three-stage
  reuse requires DRAFT, WRITE and final RULE_REVIEW; other tasks keep pair reuse.
  Reuse neither isolated intermediate responses nor unvalidated final responses.
  A failed job starts its full authorized sequence only in an explicitly requested new
  batch; prior completed results and provenance are immutable. A changed group
  or knowledge input invalidates only dependent process/summary/report results.
- New Step05 Activity is the explicit stage-reuse exception: its complete saved
  reading plan/slice/stage can be reused only with exact input/prompt/schema/
  scope/binding checks under model-job-execution. Manual retry creates a new
  batch, never edits old FAILED/STARTED records or extends Step07 retries.
- Single reading decisions have their own complete-record validation/reuse;
  they cannot masquerade as DRAFT/REVIEW. Catalog-as-input reuse differs from
  exact job reuse. Implemented Step07 model-job-execution-config-v3 binds Activity,
  material, verified inventory, optional catalog and focus question before
  Provider startup; changed inputs cannot silently reuse the queued run.
  Keep historical v2 exact reads. New Activity targets execution-config-v4 with
  an explicit material discriminator; v3 cannot silently accept new Step05.
- Batch/output integration must preserve dual ownership: material belongs to
  sourceRunId; Activity/Knowledge/Report outputs belong to the new batch run.
  Current reading-only output is analysis-run-output-v5; new Activity targets v6.
  Preserve strict historical v3/v4 reads and cross-run checks. Root request candidate lineage stays fixed; operational batches do not
  mint extra Reader Candidates or bypass ROUND_2 findings. Use the implemented
  source-analysis/Agent composition; new catalog/reading options are connected
  and directly verified. Real full-corpus quality is recorded separately in the
  supplement delivery record. No new public Agent methods,
  recovery system or parallel evidence framework is authorized by this design.
- Explicit material-state export reads existing artifacts and writes a new
  private versioned state; it never silently converts/overwrites old state or
  invokes a scanner. Keep runtime config, batch IDs, hashes and retry diagnostics
  out of model packets. Honor an existing scoped authorization without repeatedly
  asking, but never start another batch while the user has paused for discussion.

## Public seam and output rules

- The sole public target seam remains one run-centric RepositoryAnalysisAgent
  with start, executeStep, inspect, artifact, render, validate and trace.
  start allocates the execution identity; executeStep runs its matching QUEUED
  run and never reactivates an ended run. It is not same-run resume.
- Java and CLI may arrive before authenticated loopback HTTP. Completing all
  three adapters is not a business-quality gate; HTTP remains deferred.
  Explicit API service configuration and adapter are implemented as part of
  the model-job execution design. Independent model batches, sourceRun/output
  ownership and explicit reviewed-job reuse are implemented; do not describe
  them as pending or use a model failure to trigger JDT again.
  The design alone authorizes neither live API calls nor billing.
- No public request/response accepts or exposes filesystem Path. Raw source,
  prompts and model responses remain protected according to existing artifact
  policy.
- Read-only observations never call a Provider, execute customer code, inject
  evidence or replace a publication.
- Fixed 52 reader-visible outputs and the prior 57-output implementation are
  not target completion criteria. Existing Step 01–05 technical publications
  remain; new business completion is defined by the reviewed Activity
  checkpoint, consolidated process catalog/coverage, business-processes.md and
  a complete process catalog/coverage and business-processes.md; historical reports are not a new completion requirement.
- Machine artifacts are UTF-8 JSON/JSONL. Exceptions remain document.md,
  durable design Markdown, in-plan progress Markdown and immutable source
  inputs. Immutable source inputs remain verbatim; progress lifecycle follows
  the plan-closeout rule below.

## Full Wire Reset and migration

- The structural Wire Reset moved this Agent and replaced Maven/Java identity.
  Do not reintroduce pre-reset packages, paths or numbered types.
- Do not add compatibility readers, legacy aliases, migration bridges,
  symlinks, dual writers or fallback discovery.
- Mandatory R0 registry proposal, finite business keys, R1/R2/P1/P2 target
  routes, six-module Step 06, three-module Step 07, four-module Step 08 and
  their fixed output inventories are retired targets. Existing Java/schema/
  fixture/artifact instances are migration input only; do not extend them.
- The approved cleanup removed the old
  `analysis.interpretation.{model,proposal,registry,process}` production and
  test packages only after shared current-test fixtures move to neutral
  testsupport. Retire old Step06 addresses 1-9 and their artifact branches,
  then remove only the two registry-proposal Capsule fields with the owning
  schema versions. Preserve current addresses 10/11,
  `ModelRuntimeIdentityV1`, EntryContext, facts, gaps, signals and SourceRefs.
  The legacy analysis.knowledge.ProcessExplainer singleton-process route and
  its producer have been removed after the process-specific Step07 route became
  authoritative. Do not restore it or confuse it with the older deleted R0/P1 route.
  Refine the existing BusinessProcessDiscovery/Publisher only.
- Adjust existing semantic packages and four business Modules. The approved
  analysis.code engine seam replaces hardwired Java parsing only; it does not
  authorize another business runtime, broad Wire Reset or storage/recovery
  subsystem. Preserve Git history; JavaParser algorithms now retire under the
  2026-09-17 supplement rather than being maintained. Retain active-plan
  progress for handoff; remove completed-plan temporary progress only through
  the plan-closeout rule below.

## Testing and stop rules

- Targeted `javac` and Surefire must use the same test output directory. A
  syntax-only compile into a temporary directory is not evidence that Surefire
  executed the current source. Compile and run in one bounded work unit, and
  retain source/class digests when diagnosing stale bytecode.
- Cross-stage fixtures must obtain tasks and required entry/dependency closure
  from the actual planner before creating parent publications. Assert that the
  intended target exists in the selected scope first; do not extend production
  policies or weaken provenance checks to accommodate an invalid fixture.
- New reading routes must carry the existing shared-material representation
  through freezing, publication and independent reading. Removing a duplicate
  parse alone does not close a memory issue if another owner expands the full
  manifest again. Verify actual model bytes and the complete save/read path;
  keep failed performance hypotheses as evidence rather than extra mechanisms.

- One full local CI delivery executes each test once: Surefire for ordinary
  fixture tests, explicit Failsafe real-jdt-it profile for installed-JDT tests,
  then SpotBugs/PMD without rerunning tests. Retain all useful assertions.
  Keep skipUTs and skipITs independent and make commands match POM properties;
  passing skipTests when POM reads skipUTs does not prove tests were skipped.
  Daily RED/GREEN remains targeted; this is not permission for a full suite on
  every edit. No customer build or live product model in these tests.

- Use TDD for implementation: one behavior RED at the applicable deep Module
  Interface, then the smallest GREEN. Run only tests added by or directly
  covering the current change; never start a full suite without explicit user
  request.
- Tests assert observable outcomes through the Step01–05 public seams,
  historical Activity/reader contracts, BusinessProcessDiscovery,
  BusinessProcessPublisher, or the historical report reader/renderer. Test target
  internals only where needed to prove card completeness, source hydration or
  coverage conservation; do not test past an Interface merely to preserve the
  legacy singleton ProcessExplainer or other retired shallow Modules.
- Stop when the expected RED cannot be established, required upstream data is
  absent, input/ref/coverage cannot close, a started model request fails, or
  implementation needs a contract change. Update durable design and obtain
  the required review/authorization; do not silently broaden behavior.
- All root-cause diagnoses use GPT-6.1 Sol/ultra from the outset, per the user's
  2026-11-11 instruction; do not spend two lower-tier rounds before escalation.
  Multiple focused diagnosis passes may be used for the currently authorized work,
  but each needs a specific unresolved question and the existing evidence. Do not
  create repeated broad audits or treat a diagnosis as business identification.
  Independently check diagnosis claims against the actual source, artifacts and
  consumers before adopting a proposed fix. Preserve failed hypotheses and uncertainty.
  Design for the lowest sufficient seam: prefer reading output, review and adoption
  handoffs; change upstream evidence collection only with direct evidence that the
  existing materials cannot support the required conclusion. Before implementation,
  document affected and unchanged modules, context/memory/call impact, and exercise
  critical upstream/downstream inputs and outputs in isolated real-module probes.
  A diagnostic recommendation or a simulated response is not a proved business fix.
  All new model calls use normal speed, with service tier `default` and fast mode
  disabled. First-layer ontology reading ordinarily uses the configured Luna/low.
  An explicitly authorized selected `LOCAL` use may use Sol/ultra for precise second
  reading. Bind the chosen model in that operation's configuration and use the existing
  shared budget. An empty response or disagreement does not authorize a model switch.
  Use the original frozen model and speed when reopening historical calls.
  See the [Skill procedure](skills/source-analysis/references/ontology-analysis.md#precise-second-reading-and-independent-candidates).
  Debugging escalation does not change
  the configured business-reading model or reset any business/target budget.
  User approval remains required for
  changes to the eight steps/order/keys, fixed nine chapters, source/Proof
  trust, model-visible material/responsibility, public RepositoryAnalysisAgent
  or shared candidate contract.

## Documentation readability

- Designs are function-first: why, concrete input example, program action,
  model action, output example, direct downstream use, Gap/stop/reuse, then
  development tests and current maturity.
- Explain actual input, owned computation, concrete output, next consumer and
  failures in every step. Remove contradictory retired gates in place; do not
  prepend a disclaimer while leaving must-replay or closed-Proof-only reading
  requirements active. Preserve current implementation facts separately.
- Use the fixed-source sales lifecycle walkthrough for the primary closed-loop
  design acceptance, with actual saved conditions clearly separated from
  target process reconstruction. A synthetic replenishment-to-receipt-to-
  payable-bill story may test portability, but never present it as jshERP
  behavior.
- Reader chapters use Chinese business language first; technical fields may
  appear as supporting detail. Keep target design and current maturity
  separate.

## Per-agent progress files

- Before modifying code, tests, configuration or durable documentation, every
  Agent creates one tracked progress/<task-slug>.md from progress/TEMPLATE.md.
  Record the owning plan. Each Agent updates only its file during execution.
- Update current state in place before a long command, after every verifiable
  step/test, on a blocker and at task end. Do not append a chronological log.
- Record scope, approvals, changed paths, checks, decisions, blockers and the
  exact next action. Do not include secrets, full prompts, large source
  excerpts or logs.
- Continuing work reads its progress, checks Git status and verifies referenced
  artifacts/tests. Keep a completed subtask's progress while its owning plan
  still needs that handoff; one Agent finishing does not finish the whole plan.
- At whole-plan closeout, put durable decisions into the owning design,
  remaining issues into the backlog, and final verification/output references
  into the delivery record. Then remove that plan's explicitly identified
  temporary per-Agent progress files. Do not create a second progress archive;
  committed historical versions remain available in Git. Keep progress/TEMPLATE.md.
- Do not classify all historical files by a COMPLETE label alone. Resolve the
  owning plan and preserve any unresolved handoff before removing its files;
  never use a broad progress-directory deletion or rewrite Git history.
- Progress cleanup does not delete source snapshots, JDT materials, reviewed
  Activities, model DRAFT/REVIEW results, journals, publications or retained
  comparison artifacts. Those are product/run data, not development handoffs.

## Shared rules and local configuration

- Commit concise, stable AGENTS.md rules shared by the team; link to detailed
  designs instead of copying their changing implementation state or run logs.
- Commit portable Maven/build configuration and required toolchain versions.
  Do not commit credentials or machine-specific installation paths as shared
  configuration. Keep local path values in ignored local configuration or
  generate them from explicit environment inputs, with a committed template
  or setup instruction when needed.
- The shared Maven toolchain is `.mvn/toolchains.example.xml`; each developer
  generates ignored `.mvn/toolchains.local.xml` from an explicit Java 17 home.
  Keep application compilation and tests on the explicit Java 17 toolchain;
  ordinary Maven development commands may use Java 17. The configured
  google-java-format 1.36.1 needs a JDK 21+ Maven host for Spotless/full quality
  verification; select that tool JVM explicitly without upgrading the application.
  JDT uses its separate tool JVM. Never commit the generated local file or
  silently fall back to the shell JDK.
