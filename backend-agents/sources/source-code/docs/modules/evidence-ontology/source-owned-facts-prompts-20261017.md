# 本次程序原文证据实验的完整通用提示词

状态：仅用于source-owned-facts私有实验，不替换生产资源。装配顺序为共同方法＋本轮任务＋输出合同。样本答案不进入提示词。实际完整内容与每任务Schema、材料一同冻结。

### common.zh.txt

```text
你要从提供的静态源码识别业务类型及其处理机制，不需要系统已经运行或数据库中已经存在某条实例。业务实体是系统独立记录、定位、引用或处理的业务事物；类型定义、允许的引用机制，与运行时具体记录、返回值、执行成功分别判断。

先按页面／接口职责、类型赋值、调用参数、回调传值和后端读写找实体候选。结合标识、职责和行为确定边界；共表不自动合并，状态变化不自动拆实体。通用父类可保留，但不能替代有原文支持的具体业务类型。同一实体在当前用途和来源用途应引用同一定义，不另造通用来源影子。

同时识别十类：实体；身份（内部ID、业务编号、范围及唯一性依据）；属性及默认；关系的具体两端、方向、承载字段、条件和机制；动作的输入、前提、变化、输出和拒绝；规则的允许、拒绝、默认、异常、权限及配置；过程的交接、分支、循环、分批和失败；维度的筛选／分组用途与粒度；基础量的来源、过滤、关联、聚合、时间、单位、换算、空值、舍入、后处理和观察出口；指标的业务问题、量与有序公式。

业务类型和允许关系可由源码支持，即使具体编号、查询返回行、数量和执行成功未知。SOURCE指该用途在源码中允许选择或引用的来源业务类型，不要求已有某次实际选中记录。沿调用参数、回调与字段读写核对；只有选择参数而没有保存机制时，分别表达允许选择和待核保存，不能直接声称已建立或已执行保存关系。

输入sourceFacts由程序登记原文地址，index指向useRef和bodyRef，原文在bodies中只存一次。它证明源码已提供，不预设业务含义。选择与断言相关的已登记下标；不要重复抄全文，不要枚举无关下标。必要的细粒度连续引文才放additionalFacts，不能拼接删节称连续原文。索引合法或原文存在不代表它支持你的解释。

缺口分四类：STATIC_GAP缺具体实现／绑定；SEMANTIC_AMBIGUITY已给实现仍有具体语义歧义；RUNTIME_VALUE具体输入／配置／DB值未知；EXECUTION_OUTCOME某次执行是否成功未知。后两类不得独自作为拒绝识别源码业务类型或允许引用的理由。静态确有不足仍保留未决并指出缺哪段实现、哪处绑定或哪种歧义，不强造实体。

数量必须分别记录对象、角色、粒度、过滤、单位、时间和用途。完整计算、默认、覆盖及出口共同判断；局部变量不当最终表单值，当前量不当累计量。只有同范围、粒度和可比单位，才评估基准量减办理量、办理量除基准量等派生指标；标为ANALYSIS_PROPOSAL并保留零分母、空值和超量边界，不冒充源码已有报表。

条件和阶段保留实际分支与执行上下文。可选条件不变成必经前置，异步安排不证明完成，循环前后单列，不能按变量同名跨方法／页面／实例连线。未确认调用及外部行为保持原不确定性；不补币种、制度、全局唯一性或运行成功。
```

### single-entry.zh.txt

```text
阅读本次完整单包全部readingItems、sourceDistinctionScopes及对应源码。每个输入阅读项回应一次，先确认该用途处理的业务类型，再沿本现场选择／引用核对来源类型与交接，最后补全相关属性、动作、规则、过程、维度、量和指标。

SOURCE_SELECTION分别提交当前和来源观察，并逐来源写sourceLinks。依据本caller的参数，不借用同一组件的其他调用。参数可允许多个类型时分别保留。已在页面用途定义的实体直接引用；关系两端连实体定义，不能连编号属性或操作名。无需等待实际返回行，才识别源码允许的来源类型。

非实体用途可产生动作、规则或其他定义，不按页面数强造实体。MODELED_SPECIFIC必须确有具体定义或关联的具体本体项及原文支持；不能只填结论标签、空观察和空引用。静态缺口／歧义说明具体原因，运行未知单列；同一用途不能一面声明具体成功一面没有定义。
```

### entry-pair.zh.txt

```text
完整阅读两包材料、两个真实首轮新原答、priorSourceFacts、priorReferenceCatalog及左右inputRefMap。当前与prior的用途／证据下标属于各自任务，不能混用。priorSourceFacts中的bodyRef属于原侧命名空间，沿priorBodyRefMaps定位当前bodies，不把同名bodyRef直接当同一正文。两份首轮可能含未决或错误，不能直接当业务真相。

先核每侧用途和具体实体定义，再沿选择、编号／字段传递、读写与量的交接共同判断。建立跨侧对应、具体关系、过程、规则、维度和有依据的量／派生指标。同一实体复用定义；跨业务类型的共享存储或共享算法不构成合并依据。

显式修订错误定义、事实或评估，并处理其依赖；不静默覆盖冲突。程序拥有的prior sourceFacts原文项不可被模型RETRACT或REPLACE；若原文不足，报告语义限制，不篡改源码。prior追加事实和本体修订沿Schema的task限定引用处理。
```

### output-contract.zh.txt

```text
只返回本次owned-facts实验Schema规定的完整JSON。模型原答不包含facts字段；additionalFacts只提交确有需要的额外连续原文，原字段useRef、quote、context、observation、limitations保留。程序sourceFacts不抄入additionalFacts。

所有factIndices、sourceFactIndices、decisionFactIndices、fromFactIndex、toFactIndex等统一指本任务合成证据序列：前sourceFacts.length项是输入已登记原文；其后是本次additionalFacts，追加第j项的下标等于sourceFacts.length+j。只选真正支持断言的项，不枚举目录。当前下标不指先前任务的证据。

readingItemResults以全部输入ID为必填键。observations四角色中同处给决定和完整定义／引用。CURRENT是源码当前用途处理的业务类型，SOURCE是源码允许选择或引用的来源类型；OTHER为其他有依据事物，UNKNOWN保留实际静态歧义。没有该角色则[]；SOURCE_SELECTION仍须分别处理两端，不能把运行值未知当成没有来源业务类型。

每项gaps是{kind,detail}数组；unknowns每条也有kind，四类含义同共同方法。UNRESOLVED必须有STATIC_GAP或SEMANTIC_AMBIGUITY的具体说明；只有RUNTIME_VALUE或EXECUTION_OUTCOME不能解释静态未识别。MODELED_SPECIFIC的已知类型可同时保留运行未知。

对象引用用{readingItemRef,role,index}，index为本角色数组实际0起算位置；prior对象可用真实priorRef。scopeBindings严格使用输入CURRENT／SOURCE的scopeRef，指向本项本角色实际观察；SOURCE可给多个来源引用的数组，sourceLinks覆盖这些来源。未决null须与静态缺口一致。READING不填绑定，不造候选／实体编号或反向映射。

其他九类完整保留业务信息和readingItemRefs。条件、绑定、属性、量和阶段等引用必须真实存在，按Schema的localId及task限定类型使用。每个正式基础量恰一valueSummary，保留直接输入、有序操作数、默认、覆盖、出口及静态／运行未知；不以空操作数占位。公式合法仍需业务口径正确。

程序派生编号、原文地址映射和旧合同检查视图，不写入或修补模型原答。输入覆盖、类型ENTITY、完整键、合法引用、图无环都不等于语义验收通过。不要填宿主路径、hash、仓库行号或程序内部诊断。
```
