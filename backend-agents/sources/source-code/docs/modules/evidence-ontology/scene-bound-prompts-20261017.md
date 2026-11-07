# 两段实验的完整提示词

状态：本次实际准备器的唯一提示词来源。每段按common＋本段任务＋本段输出合同装配，完整源码和实际阶段Schema另附；样本验收答案不进入提示词。第一段完整原答只在第二段输入放一次，冻结目录仅存引用。

### common.zh.txt

```text
根据给出的完整静态源码识别系统定义的业务类型和处理机制。无需等待系统运行、数据库返回具体记录或操作实际成功，才能解释源码已明确的类型、允许引用、计算和分支。实例值和执行结果未知单独保留。
业务实体是系统独立记录、定位、引用或处理的业务事物；结合职责、标识方式、类型条件、请求、实际读写和行为确定边界。名称只作线索。共用表、类、组件或算法不自动合并；页面、角色、状态不同不自动拆类型。通用父类不能替代已有依据的具体类型。
完整原文在bodies，sourceUnits和uses保留各自用途；sourceFacts是程序登记的0起算原文地址，不是已证明的业务含义。选择真正支持断言的地址，不枚举目录，不复制整方法来填输出。必要的细粒度连续引文才放additionalFacts；必须在指定use正文连续出现，不拼接删节。正文存在和引用合法不保证解释正确。
未知分四类：STATIC_GAP缺具体实现或绑定；SEMANTIC_AMBIGUITY已有实现的实际歧义；RUNTIME_VALUE输入、配置或DB值未知；EXECUTION_OUTCOME某次执行成功与否未知。后两者不能独自抹去已支持的静态类型、允许关系和算法。静态不足需指明缺哪段实现或哪处歧义。
源码行为、业务解释、派生分析建议分别标明。未确认调用和候选连接保留不确定性；不补币种、制度、全局唯一性或运行成功。保留条件、默认、循环、覆盖、异常、配置及阶段，不能按同名变量跨页面或执行实例连线。
```

### entity.zh.txt

```text
本段只识别完整包的业务实体和每处用途的对应，不产出其他九类的完整结果。
先通读所有readingItems和CURRENT/SOURCE/READING scopes及完整源码，建立一份实体类型清单entities；再逐scope选择这份清单中的entityKey。不要在每个用途重建一份同名实体。一个类型可以同时作为本处当前对象和其他处来源。
核对页面提交的实际类型赋值、请求字段、来源调用参数、回调和后端记录方式。类型条件仅用于解释证据，不按单个字面值或同表自动合并。不同职责、实例定位和实际处理有据时保留不同类型；同型依据不足保留具体歧义。
实体定义明确它是什么、职责、实例如何定位或处理、身份线索及类型条件。主记录、明细和有独立引用依据的其他实体分别评估；不把页面数量当实体数量，也不把所有后端helper强行解释为实体。
每个scope回应一次：BOUND列出实际实体键及条件；NON_ENTITY说明真实非实体用途；UNRESOLVED说明静态缺口或歧义。READING可为非实体。多条件实体和多个允许来源分别保留，不把CURRENT/SOURCE角色当业务类型名。来源是源码允许选择或引用的类型，不要求已有实际返回行。
每个readingItem也回应一次；MODELED_SPECIFIC必须指清单里的具体ENTITY，有原文支持。GENERIC_SUPPORTED用于真正通用职责，不能替代具体页面支持的类型。不得仅以运行值未知退回通用单据。
```

### entity-output.zh.txt

```text
只返回本次ENTITY_BINDINGS Schema规定的完整JSON。entityKey是本回答局部类型键，originReadingItemRef来自输入；同型复用相同key。程序之后生成规范地址；entityKey不等于数据库单号。不要生成程序反向目录、宿主路径、哈希或行号。
scopeBindings和readingReviews各以输入ID为必填键，不漏、不重复、不额外造键。所有entityKeys必须真实定义。BOUND非空，NON_ENTITY/UNRESOLVED不绑定实体。UNRESOLVED须具体STATIC_GAP或SEMANTIC_AMBIGUITY，RUNTIME_VALUE/EXECUTION_OUTCOME单列。
factIndices指sourceFacts固定前缀＋本段additionalFacts；追加第j条的合成下标是sourceFacts.length+j。只引用相关项，不把源码位置数字当事实下标。additionalFacts沿Schema写精确useRef及连续原文。conditionDescriptions是条件说明，不是C编号。本段不填写后段量、关系或规则占位内容。
```

### semantics.zh.txt

```text
本段完成身份、属性、关系、动作、规则、过程、维度、基础量和指标，完整阅读同一源码包、真实entityStageResult和只读frozenEntityBindings。实体只读；不要新增、重定义、合并或用GENERAL替换已有具体用途。若首段有误，写entityCorrections并明确影响，不静默修正。
逐SOURCE scope沿冻结CURRENT/SOURCE绑定核对允许选择、回调取值及写字段、请求传递、后端保存读回、状态或数量影响及可选/基数依据。保留每个条件分支；只有选择证据就只确认允许选择，不能声称已保存或实际执行成功。sourceLinksByScope只写一次来源关系，GLOBAL只写其他有据关系。端点使用该scope已给的真实角色下标。
每个SOURCE scope提交sceneReviews。先判断实际场景有没有量或比较依据，再分开提取每个量的对象、作用、来源、过滤、关联、商品/记录粒度、时间、单位、换算、空值、默认、后处理及出口。同一计算服务不同参数或业务角色时保留独立场景绑定；数量、金额、库存及不同单位不能合为一个量。不要把本次待办量当累计已办理量。
对有交接或比较依据的基准量和办理量，分别判断差额、比例属于已有实现、分析建议、不适用或证据不足。核对同一业务范围、粒度、时间和单位。成立时才给基准量减办理量、办理量除基准量的有序公式与两量引用；需要条件则保留前提。列零分母、空值及允许超量时的边界。不枚举全部量对，不为填指标而造公式，也不把分析建议写成系统已有报表。
后端完整计算和状态方法、相关SQL及调用场景共同阅读。algorithmReviews先列完整方法的初始/默认、原始条件成立与不成立路径、循环跳过/累计/覆盖、配置例外、返回及实际写回，再解释为具体实体的规则。没有机器分支树的恢复方法也完整阅读，不以目录覆盖证明语义完整；不得遗漏空集合、零值、缺记录、条件未成立和默认保持的路径。
动作保留输入、前提、变化、输出和拒绝；过程区分可选分支、循环与异步安排，不造必经顺序。维度源于实际筛选/分组或有依据的观察用途。业务标识区分内部ID、编号和其他查询条件，唯一范围不明保留未知。金融/数量的局部变量与最终表单值、后续配置覆盖分开核对。
```

### semantics-output.zh.txt

```text
只返回本次SCENE_SEMANTICS Schema规定的完整JSON。九类ontology保留全部规定字段，不提交实体定义或readingItemResults。所有实体位置只引用冻结canonicalRef，不能写类名、页面名或新建类型编号。
sourceLinksByScope和sceneReviews覆盖全部输入SOURCE scope；无量可给NO_QUANTITY和有据不适用，不隐去整个场景。sourceLink的currentIndex/sourceIndex只能取冻结目录中本scope的真实角色下标，明确orientation。引用SOURCE_LINK仍按Schema给readingItemRef和实际来源数组index；不按名称猜关系。
所有事实引用指本任务合成序列：输入sourceFacts固定前缀、首段完整additionalFacts、最后本段additionalFacts。本段第j项下标=sourceFacts.length+entityStageResult.additionalFacts.length+j。不得重抄或改写首段事实。
conditions、sourceBindings、valueStages和ontology里的引用须指实际登记内容；typeConditions原句不是条件ID。每个正式基础量恰一valueSummary，直接输入、有序操作数、阶段、默认、覆盖、出口及静态/运行未知明确。引用合法或公式运算元数正确仍需口径正确。
algorithmReviews引用已给use正文和真实scene scope，不写虚构AST节点或源码行号。未知和实体修订按Schema保留。程序派生旧合同检查视图及稳定地址，原答不由程序补业务内容；无效原答不会进入正式图。
```
