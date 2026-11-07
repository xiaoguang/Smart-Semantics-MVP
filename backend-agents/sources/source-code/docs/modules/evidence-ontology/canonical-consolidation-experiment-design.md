# 统一本体整理实验：详细设计

状态：**实验执行及候选导出完成（含未通过项）；跨组全局统一、9180条原记录待整理及全量语义验收仍开放，正式准入0**。日期：2026-10-21。

本文规定并记录一个基于真实已保存材料的薄实验，不修改正式框架、正式输入输出合同、原395任务结果或当前网页。它细化[整理提案](canonical-consolidation-proposal.md)；实验执行发现与未验证改法见第14节，不把实验目标写成已实现能力。

## 1. 实验问题与判定目标

要验证的问题是：**在保留已有本体识别成果的基础上，能否通过一个薄整理层，将重复的局部定义整理为统一、可追溯、有业务含义和条件约束的本体？**

这里的本体是对象类型、属性、关系、动作、业务规则和分析定义构成的整体模型。不是给每份模型回答画一个节点，也不是把“业务实体”换成“本体”标签。参考[Palantir Ontology](https://www.palantir.com/docs/foundry/ontology/overview)、[对象类型](https://www.palantir.com/docs/foundry/object-link-types/object-types-overview)、[关系类型](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview)及[建模实践](https://www.palantir.com/docs/foundry/ontology/ontology-best-practices)。这些公开文档提供方法，不提供本系统的业务事实。

实验同时验证六项，不能只证明去重成功：

1. 同一概念在不同用途被重复识别，可以统一定义并保留全部来源。
2. 不同业务概念即使共表、共接口、共实现，也不会被误合并。适用于全部业务，采购仅是例子。
3. 关系具有具体两端、业务介绍、关联机制、成立条件、动作限制和业务影响。
4. 标识、属性、规则、维度、基础量、指标、动作及过程有准确归属，差异不因去重丢失。
5. 薄试点和后续准确选区使用同一个取材、装包、请求、校验和导出路径。
6. 记录真实调用数、完整请求MB和耗时；不能以大幅减少节点证明语义正确。

本实验可以证明冻结样本及已核范围有效，不能保证所有未知业务、所有模型回答100%正确。不能从静态代码推断运行时实际选了哪张单，也不要求这些实例信息才能确认类型关系。

## 2. 边界：保留什么、实验增加什么

| 项目 | 本实验处理 |
| --- | --- |
| 已有L→R/C→B识别过程 | 不改，不重跑原395任务 |
| 原答、normalized candidate、组合R、失败、修正版 | 全部只读，不重标为通过 |
| 技术索引、冻结源码、来源映射 | 复用现有实物，不重跑JDT、前端或SQL分析 |
| Provider、登录、任务执行与保存 | 复用已有能力，不新建运行框架；不用API key |
| 程序实验增量 | 薄装配器、统一目录投影及直接检查，全部留在新实验目录 |
| 模型增量 | 只做按候选组的语义整理、关系补全和有明确错误的有限修正 |
| 图 | 试点通过后可复用现有G6生成独立实验页；原图不覆盖 |
| 正式迁移 | 不属于本实验；不安装到正式Publisher或canonical store |

实验代码采用现有Java 17实验调用链做薄适配；静态页面可继续使用现有JS。不上新解析器、图数据库、OWL/RDF推理器、通用别名框架或另一套调度器。

## 3. 真实输入与准确分母

令模块根为`backend-agents/sources/source-code/`，旧实验根记为：

```text
N = .workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/
```

### 3.1 权威输入

| 输入 | 实际读取用途 |
| --- | --- |
| `N/execution-scope-selected395.json` | 唯一的任务成员清单；不能glob背景目录扩样 |
| `N/report/tasks/<taskRef>.json` | 当前记录清单、原地址、实际选中产物及阅读范围 |
| 报告的`summary.selectedArtifacts.responsePath.path` | 当前采用的normalized candidate，保留其候选性质 |
| `requestPath.path`、`rawResponsePath.path` | 实际请求和原答；不能把规范化结果称为原生回答 |
| `summary.sourceMapPath`及其原文映射 | 解析来源、真实连续块、原始范围与冻结sourceBasis |
| 实际组合／物理part的来源回执 | 组合R的各真实组成，不能假设它有一份完整单次原答 |
| `N/followup-semantic-explanation-v1/evidence.json` | 已核错误的验收对照；不得作为模型应当照抄的答案 |
| `N/final-selected395-verification-20261021-v1/summary.json` | 既有执行和来源核验边界 |
| `N/delivery/preservation-index.json` | 原件保护基线；新实验另外绑定新增读取文件 |

`graph/graph-data.js`可用于交叉对账、浏览及定位，不是比原任务和源码更高的事实权威。整个约40MB图文件不得直接作为模型输入。

### 3.2 已核计数

| 分母 | 当前实物 |
| --- | ---: |
| 选中任务 | 395：93L、205R、31C、66B |
| 有候选／无候选 | 390／5 |
| 十类原记录／辅助原记录 | 6294／5530 |
| 全部原记录 | 11824 |
| 实体定义记录／原名称 | 461／174 |
| 名称恰为“商品”／“仓库”的实体定义 | 51／45 |
| LOCAL关系／其中条件非空 | 271／16 |
| 规则／其中条件非空 | 830／624 |

记录身份按`taskRef + category + path`精确去重。候选组内名称相同不代表已经证明同型；174不是最终类型数量。历史前置可作为证据读取，但不能把它或范围外历史报告计为本次新增记录。

选区成员摘要：`25ffdc239f55175572b27c91ca505861e9aa2d9ba8ef3647eed5fc949b40eddc`。运行前重核实际文件及该投影算法，不将不同序列化方式的文件SHA与成员摘要混用。

31份候选有直接或继承的阅读范围限制，5项无B候选；这些缺口必须继续列出。整理完成不能说成这些任务重新识别成功。已知错端点、错量、遗漏过滤等也不能因候选归并而消失。

## 4. 核心机制：什么合并，什么保持独立

### 4.1 通用原则

判断对象类型是否相同，要共同阅读业务含义、实例身份及范围、数据／类型范围、实际职责和生命周期。比较概念是否相容，不要求所有页面执行相同操作。

- 名称相同、共表、共接口、共代码，只能产生比较候选。
- 同一类型作为当前对象、来源对象或参与对象，不因此拆成新类型。
- 状态、用户权限子集、查询过滤，不自动变成新类型。
- 不同业务职责与身份范围不能被“通用单据／来源角色”代替。
- 有独立身份、引用或业务作用的明细／关联记录，可以保留为对象类型。
- 允许一个用途有多个主要对象；限制放在每条关系、属性、规则和量的归属，不恢复“恰好一个CURRENT”的门。
- 条件同型只在明确范围内成立，不能进入全局等同合并。

目标约束是：已确认DIFFERENT的两个定义不能进入同一合并组件。例如A=B、B=C、A≠C时，应保留冲突并阻止该组件的无条件合并，不能靠处理顺序得到一个代表。**当前私有adopter只选择definition，尚未消费distinctions；因此该全局约束尚未实现／验收**，原答保留差异决定并不代表它已约束下游目录。后续若实现仍复用现有目录与集合操作，不新增推理框架。

### 4.2 候选分组方式

程序使用现有对象来源绑定、标识定位、明确类型值、实际R同型信息及名称建立候选组。来源绑定指对象自身的来源，不能用“整个包都调用DepotHeadService”把商品、仓库和单据全部视为同一类型。

没有可靠来源绑定时，可按准确原名称登记待比较组；同义名称只有得到共享身份／来源等实际线索才加入比较。未被线索联通的可能同义项记为检索覆盖缺口，不声称已找全全部同义词。

每个输入定义都有主处置结果。名称归一只用于搜索，不直接合并。重叠候选组在派发前固定处理顺序和边界；一条定义不能被两个并发任务各自偷偷确认为不同的最终代表。

跨组目录检查只报告疑似重复、冲突及引用不闭合；不按文字相近自动合并，不在收尾临时创建无限新任务。

## 5. 证据重组：必须从现有实物生成

### 5.1 实际可复用字段

已核选中请求中存在以下材料，具体任务有无字段以其实物为准：

```text
input.bodyStore / sourceUnits / sourceCatalog
input.necessaryLinks / selectionInventory
input.writeBindings / sourceFacts
```

来源文件已保存`sourceLocators / readingBlocks / bodyOrigins / originalBodies / projectionSegments`等定位信息。薄适配器从这些映射提取正文与用途，不能手写想象的证据JSON替代缺失实现。

所有`sourceRef / blockRef / bodyRef / sourceKey`都与实际任务、选中请求及sourceBasis定域。不同任务的裸`S5401`、`B1`不相等。新模型输入使用程序分配的短材料键，私有文件保存其与原地址的双向映射。

### 5.2 每个阅读包包含什么

| 包内容 | 处理要求 |
| --- | --- |
| 本组全部候选定义及相关子记录 | 不只选最像正确答案的一份；保留差异与实际用途 |
| 完整相关原文 | 页面业务名称、事件、请求参数；必要完整方法、SQL及动态依赖；必要保存链 |
| 实际连接 | 对理解本组有用的参数、字段传递、Mapper绑定；候选连接不变成已证连接 |
| 已确定的统一定义映射 | 后续关系／附属任务只引用真实前置，不由人预写答案 |
| 具体待核差异 | 如身份范围不同、条件缺失、字段流未闭合；不是全局诊断清单 |

不递归复制原请求中的`actualPriorAnswer`、诊断、配置和全部历史上下文。按上述允许字段重建所需闭包，而不是把整个actual-request再次作为材料塞入。

相同正文可以只存一份，所有用途、实参、条件和来源别名仍分别保存。仅凭正文相同不能合并业务类型。正文按真实连续块保存，不能删去中段后拼成可连续引用的原文；相关完整方法和SQL闭包不能为了减量被随意切开。

### 5.3 关系不能只取271条LOCAL relations

关系组要收集实际两端定义，以及其关联的：

```text
LOCAL relations／actions／rules／properties／identities
R association中的reference／handoff／sourceEffects／currentDetails
必要的source观察、计算和B量／指标
对应前端选择→回填→参数→后端对象→保存／SQL的原文
```

例如R请购来源的`reference.conditions=[]`，但其他记录已有来源选择和来源互斥校验；R入库来源的`sourceEffects`有保存且来源编号非空的条件。不能把空数组当成“关系无条件”，也不能把其他来源分支的规则全部套到当前关系。

对新增保存的判断，查询WHERE、修改SQL或明细字段都不能独自证明主表新增已保存引用。相关依赖缺失时，只保留已证范围。

### 5.4 应移出模型输入的内容

- 重复签名、控制树、返回树、等价索引及多份出处目录。
- `NON_LITERAL_ASSIGNMENT`等解析登记状态、工具过程诊断、机械识别成功／失败状态。
- 运行目录、哈希、长路径、Provider配置和原修正历史。
- 纯布局、图标、样式、与本组无关的图节点及边。
- “没有运行时具体订单实例”等不影响静态类型判断的套话。

不能删除对当前判断有实际影响的信息，例如动态分支、可选条件、配置开关、未知调用造成的具体证据缺口。将这些缺口集中列在任务级，避免给每个字段附重复状态废话。模型原先声称的SUPPORTED也不当作证据。

## 6. 实验步骤、输入输出与消费者

| 步骤 | 输入 | 程序做什么 | 模型做什么 | 输出与下一步 |
| --- | --- | --- | --- | --- |
| E0 冻结与清点 | 准确选区、原产物、来源映射 | 固定成员、原件摘要、直接／继承范围、候选组与缺口 | 无Provider调用 | 基线、原记录清单、候选组→E1 |
| E1 装配真实阅读包 | 候选组及相关源码闭包 | 定域引用、正文去重、保留用途、来源对账；冻结静态材料、任务配方和依赖 | 当前Agent核对样本材料；不另建逐包Provider审查流水线 | 静态材料、缺口、调用清单；无前置任务可冻结完整包→E2 |
| E2 统一类型定义 | 完整候选类型组及实际原文 | 保存请求，校验组内成员和差异决定 | 识别同义／异义／范围对应，输出统一名称、定义、身份和边界 | 先经E5形成采用结果，具体类型与映射→E3/E4 |
| E3 整理关系 | 真实E2采用结果、关系相关记录及原文 | 固定具体端点，附字段／来源映射；装配最终请求并实测字节 | 补全关系含义、条件、约束与影响，纠正具体错配 | 先经E5形成采用结果，完整关系定义→E4 |
| E4 整理附属内容 | 真实类型／关系采用映射、原属性／动作／规则／量等及原文 | 精确归属、重写引用，保留变体；装配最终请求并实测字节 | 合并同义定义；核范围、口径、公式和业务用途 | 先经E5形成采用结果，归属完整的附属定义→E6 |
| E5 每任务核对与有限修正 | 每个E2/E3/E4新回答、真实源码、具名问题 | 结构检查、原文定位、错误隔离；保留每轮，冻结实际采用版本 | 仅修具体错误，不重答全部任务、不新建业务范围 | 当前任务已核定义／待核与冲突→仅放行其可用记录的实际依赖 |
| E6 导出与展示 | 有效定义、原记录映射和待核项 | 生成统一目录及实验页，前后计数对账 | 无Provider调用 | 可读本体、证据入口、实验结论 |

E2/E3/E4是整理任务kind，不是修改原L/R/C/B或增加公共Agent步骤。只有存在整理或核实义务的组才创建对应任务；没有附属内容的组不机械增加E4调用。试点和扩展共用同一任务实现。

E5嵌在每项E2/E3/E4完成与其下游放行之间，不是等所有阅读结束再修上游。后续只读当前任务实际采用的记录及其版本。坏记录仅使真实依赖待核，不使独立定义或整个批次停止。

E1不能冻结尚不存在的模型前答：它先冻结依赖配方和静态材料。依赖结果真正出现后，E3/E4才装配并冻结最终请求、所用前答摘要和实际字节；此前大小仅能标静态量或估算。不得预写前答来做“完整请求”演示。

## 7. 实验输入输出合同

本节是实验约定，正式旧版Schema不改。后续实现从这些字段生成小型封闭Schema，并保存实际发送版本；不能只把文档常量写进未使用的代码。

### 7.1 阅读包

实验输入版本：`ontology-canonical-experiment-input-v1`。

| 字段 | 内容 |
| --- | --- |
| `taskKey / kind / groupKey` | 程序冻结的任务及范围，kind为TYPE_DEFINITION、LINK_DEFINITION、ATTACHED_DEFINITION |
| `inputRecords` | 组内短记录键、业务内容、用途、原owner／端点的定域映射；不发送运行诊断 |
| `sourceBlocks` | 短材料键、语言、原文；相同正文一次，出处映射留私有侧 |
| `connections` | 本组必要且真实的参数、字段、调用／写入连接 |
| `acceptedDefinitions` | 本批先前实际取得且可供引用的定义及映射；候选与已核区别保留 |
| `differenceQuestions` | 本任务必须核对的具体差异与缺口，不含预写结论 |

没有E2可用结果的端点，不能凭名称虚构统一ID。允许保留该具体原定义为尚未合并的独立候选；其合法存在不等于语义已通过。受影响端点或归属不能确认时，保留待核，不拖停独立任务。

### 7.2 模型响应

响应版本：`ontology-canonical-experiment-response-v1`。实际私有实现共用封闭响应结构，当前生成器再按taskKind限制definition.kind枚举；共有部分为`taskKey / kind / definitions / distinctions / pending`。definition实际字段为`key / kind / name / definition / members / owners / aliases / facts`，fact实际字段为`aspect / statement / scope / sourceKeys / recordKeys`。这些是本实验投影，不是官方Palantir SDK Schema。

- `definitions`：统一定义正文及其输入成员键、证据键。模型给组内临时键，程序生成稳定全局ID及反向映射。
- `distinctions`：原答用leftMembers／rightMembers、DIFFERENT或SCOPED_SAME、reason及sourceKeys表达差异。当前CanonicalAdopt未选择／消费它们，派生响应置空并在origin回执披露；不得把合同存在当作全局同型、冲突阻断已完成。
- `pending`：具体输入项、缺少的依据或矛盾，不能用笼统“无法确定”代替原因。
- 一份统一定义必须有本组实际输入或源码依据；不注入HTML答案或历史模型实体名单。
- 程序从成员键生成机械反向索引，模型不再重复填写全局事实数字数组和逐位置台账。
- 用于成员合并的记录与支持定义的证据引用分开。一个宽泛记录可以支持多个概念，不因此把这些概念合并。
- 原记录需要拆成多个范围定义时，输出对应子范围与证据；程序保存一对多处置。无法证明拆分的则待核。

### 7.3 各类定义的重要部分

| 定义 | 必需业务内容 |
| --- | --- |
| 对象类型 | 统一名称、业务定义、边界、身份及范围、来源类型限定、别名／用途角色 |
| 标识／属性 | 所属类型、含义、值或定位字段及范围；唯一性有据才写 |
| 关系 | 具体两端、两端阅读名称、业务介绍、关联机制、分层条件、可选性／基数、动作及影响、证据 |
| 动作／规则 | 对象、触发、前置、AND／OR条件、处理或拒绝、效果、阶段、适用变体 |
| 维度 | 观察对象、对应属性／关系、筛选或分组方式、范围与时间；不当成重复对象类型 |
| 基础量／指标 | 所属对象／关系、口径、粒度、单位、时间、过滤、符号、空值／默认／舍入、公式和明确操作数 |
| 过程 | 由实际对象、关系、动作组成的交接、可选分支与影响；不把代码调用链当业务必经顺序 |

同名、同公式不足以合并量。主单与明细、本次与累计、实物数量与金额、不同时间或过滤必须分别核对。派生分析定义与源码已有计算保持不同性质。

### 7.4 关系条件分层

所有条件保留实际方向、AND／OR、分支与阶段，不把五类混成一条含糊“满足条件”：

1. `selectionConditions`：页面或查询允许选择的来源范围。
2. `establishmentConditions`：引用在何路径被回填、建立或持久化。
3. `operationConstraints`：动作允许／拒绝及配置开关。
4. `lifecycleImpacts`：保存后在哪些条件下影响来源状态、量或其他事实。
5. `storageConstraints`：实际已提供的唯一、外键、非空等数据库约束。

没有证据不能填写已证基数或强制性。空关系条件不自动表示无条件；页面筛选不意味着历史关系在状态变化后失效。单字段字符串或查询语句也不能单独证明一对一、全局唯一或数据库外键。

同一关系正反遍历只定义一次；相同两端的不同业务关系不合并。有独立属性与身份的关联对象仍可保留。

### 7.5 两份核心产物

`canonical-ontology.json`：统一对象类型、关系、动作及附属定义，包含成员原地址、适用范围、证据、冲突与语义核对结果。

`record-to-concept.json`：每条原记录的一项主要处置：统一定义、条件变体、独立保留、技术依据、待核／冲突。拆分时允许多个明确目标，保存子范围及原因。

必须实际重定向关系端点、owner、规则对象、公式操作数等引用，且保留旧地址映射；不能只折叠节点名字。原字段存在语义错误时，新增有证据的修订及原因，原错误保留，不静默修成“模型原来就正确”。

映射完整不等于业务正确。目录区分已核、待核、冲突和派生分析，不复用原机械SUPPORTED字段冒充语义结论，实验产物不自动成为正式准入。

## 8. 可直接冻结的通用提示词

下列是实验待发送文本，具体记录和源码只由E1装配。业务系统名称、采购／销售等验收答案不得写进通用提示。

### 8.1 共同段

```text
将给定局部识别及真实源码整理成统一本体。原回答是待核候选，源码用于验证。
只处理本组材料。相同概念统一定义，不同概念保持独立；不以减少数量为目标。
同名、共表、共接口不足以合并；同一类型的用途角色、状态或权限范围变化不足以另建类型。
每条关系、属性、规则和量都要有具体归属，允许一个用途涉及多个对象。
保留条件、分支、阶段和计算口径。未给依据的唯一性、基数、强制性和业务政策不要补写。
使用已给记录键和材料键说明依据；不创造出处，不推断运行时实际实例。
冲突或缺口写清具体原因，保留其余可成立定义。按给定Schema输出。
```

### 8.2 TYPE_DEFINITION任务段

```text
核对候选的业务含义、实例身份及范围、来源类型范围和实际职责。
给出统一对象类型及成员；明确哪些候选不同，哪些只在限定范围内对应。
同一对象被不同操作处理，不等于不同类型；不同业务共用实现，也不等于同一类型。
属性、状态、角色或筛选集合若被误当类型，说明应归属的位置和依据；不得因归类方便删除真实独立对象。
统一定义需解释它代表什么、如何定位实例、边界在哪里。角色名称不得替代具体类型。
```

### 8.3 LINK_DEFINITION任务段

```text
使用给定的具体两端定义，核对这是什么业务关系，不重新合并或改名两端。
共同阅读来源选择、字段交接、保存／查询实现及相关规则，写明含义和成立机制。
分别说明选择范围、引用建立路径、操作允许或拒绝、后续影响、已有数据库约束。
保留条件的AND／OR、分支、阶段与方向；不得把来源选择条件写成所有历史关系的永久约束。
已给基数和强制性也要核依据。反向阅读不重复生成相同关系。
```

### 8.4 ATTACHED_DEFINITION任务段

```text
把本组标识、属性、动作、规则、过程、维度、基础量和指标归入给定类型或关系。
合并语义和适用范围相同的重复定义，保留不同条件和阶段。
量与指标逐项核对象、单位、粒度、时间、过滤、符号、默认覆盖、公式及真实操作数。
不得把本次量当累计量、金额当数量、整单当来源明细；公式文字正确不能代替操作数正确。
派生分析定义单列，不能冒充源码已有报表。技术调用和查询保留为依据，不机械变成业务概念。
```

### 8.5 输出及局部修正段

```text
definitions列出统一内容、输入成员键和材料依据；distinctions保留不同或限定范围对应；pending列出具体缺口。
不要重复输出全局编号台账、运行诊断或无关解释。所有输入项的去向应能由成员和待核清单还原。
```

局部修正另附：

```text
这是本任务第{round}次局部修正，仅修复targetDefinitionKeys及以下具名错误：{findings}。
使用原输入、本次实际前答及必要原文位置；原答和每轮请求分别保存。
不得增加组外概念、改变任务范围或用通用角色替代具体类型；没有依据则pending。
只返回触及定义的修订及必要拆分；其余独立定义由程序从真实原答按显式key保留。
本轮不要求重述未触及成员，最终组合采纳再为全部原输入登记处置与逐条origin。
```

## 9. 试点范围：使用完整组和真实反例

试点不以人工筛出的两条容易记录代替真实组。它使用下表样本；完整成员和依赖在E0/E1冻结，缺失则报告，不能造替代输入。

| 样本组 | 真实输入 | 验证重点 |
| --- | --- | --- |
| P1 商品 | 当前选区名称为商品的全部51条实体定义，连同实际关联身份及来源 | 同一类型重复与商品／扩展／条码范围差异；不预设51条必全合一 |
| P2 仓库 | 全部45条仓库定义及其权限／选择范围 | 类型与筛选集合分开，保持权限条件 |
| P3 共实现不同业务及角色复用 | 下列采购与销售真实类型锚点，并纳入选区中与这些锚点有准确来源／身份线索的定义 | 不只验证采购；共表不误合并，当前／来源不误拆 |
| P4/P5 采购来源关系 | R请购来源、R入库来源的完整固定association闭包 | 两端、引用机制、来源筛选、互斥规则和后续影响分别成立 |
| P6 非采购来源关系 | R销售来源的完整association及相关原文 | 同一通用关系整理机制适用于销售 |
| P7 附属定义及不同口径 | L库存的维度、量、指标；B商品库存与B销售库存的当前库存量；相关完整计算依据 | 归属、时间、仓库范围、换算和舍入不被合并丢失 |
| P8 真实错误反例 | B45d512的操作数错绑、C0b010的过滤遗漏及其源码 | 整理不能把错误包装成正确完整定义 |
| P9 程序合并反例 | 仅用于直接测试的A=B、B=C、A≠C与条件SAME | 合并不绕过冲突；明确为合成测试，不是系统业务事实 |

P3锚点为请购单、采购订单、采购入库单、销售订单、销售出库单的实际定义。该列表是实验样本范围，不能进入通用分组算法或提示词成为行业答案。试点成员选择和语义判断必须分开记录。

P7/P8可能按实际依赖拆成多个ATTACHED任务，P3也可能涉及多个真实候选组。**P1—P9是验收样本组，不等于9次模型调用。** 唯一调用数以E1冻结的任务清单为准，不能藏在“整理附属内容”里。

### 9.1 已核真实任务锚点

下列别名只用于本文定位，正式实验读取完整taskRef。

```text
L请购 = ontology-use-local-88e450522f6c70322f3787be7f53df0f0aa985e365fad0f1d67b49844ce85cec
L采购新增 = ontology-use-local-3827488c46100d27c3e26238f3bd11e4c6c13b402f486f053a6559bd00e698fe
L采购编辑 = ontology-use-local-0eb06f59c516fae655e1751b648c5dea24fc2be8b945f9222bf2a0715f967c4c
L采购入库 = ontology-use-local-d6760b8178623587831ae1ba19121d85c2b6e5ed60c5c78e96617b85e8eeb975
L销售订单 = ontology-use-local-58154294bf8a6bc8c26ef9049c5758e56848dc454e2fa8f1886e73ae6fd2a044
L销售出库 = ontology-use-local-bbd8f30abcddaf7ff77ded1f9164392cf12848b343bebf1d5e742b1c7cafa6d0
L库存 = ontology-use-local-28a66a1f39d762e7316a8159e766bfa26a80343ab9c06cd0e480fc676f82cffc
R请购来源 = ontology-use-reference-79145a2cb45bb946bb62879b18fa243c6f6dfd1e45e57a6ab6320ec159dcbfb5
R入库来源 = ontology-use-reference-9f84581284d0205409d3240a689114488817244c191116e6337515197e083b4e
R销售来源 = ontology-use-reference-42dcaedb85d9d4ae69dc768bab72351f8dd3682c10da71bf99a0ea05a3ee85ce
B商品库存 = ontology-use-business_binding-28f1cffcd01d1ccda4afc69c877294475ce18cc1198ca49f59cbc297522977fb
B销售库存 = ontology-use-business_binding-78de4da0c0d9670185fff01f88ecf2ecca0b4ee379d9bf4c95e4b3f177e5b910
C财务反例 = ontology-use-computation-0b010414988657cbcde386e2273e5875135dac07360a2bd75e143e20fc68d67a
```

类型锚点均为`category=entities, path=/ontology/entities/0`，其他明确位置：

- L销售出库的`/ontology/entities/1`为其识别的销售订单来源定义。
- 三份R的`category=associations, path=/comparisons/comparison-1/associations/0`；要读完整嵌套记录，不能仅取关系标题。
- L库存的`/ontology/dimensions/0`、`/ontology/measures/0`、`/ontology/measures/1`、`/ontology/metrics/0`。
- 两份B库存的`category=measures, path=/quantityFamilies/UI_CURRENT/measures/0`。
- C财务反例的`category=queryResults, path=/queryResults/query-7`。
- B45d512的完整taskRef及原记录位置从`N/followup-semantic-explanation-v1/evidence.json`的已核错绑项读取，不按前缀模糊匹配历史目录。

来源映射中已有采购页面、销售页面、库存页面、相关Java保存／修改方法和XML语句。读取时使用所属任务的source map；本文不给模型注入本地源码路径或伪造的引文。

## 10. 逐项验收标准

### 10.1 材料与合同检查：零模型直接测试

| 编号 | 必须证明 |
| --- | --- |
| M01 | 只取选区395；390候选、5无答保留，背景和历史前置不扩分母 |
| M02 | 原记录、请求、原答、normalized、组合来源均可定位且摘要一致 |
| M03 | 跨任务相同短ref不会串源；同正文去重不合并用途、实参和条件 |
| M04 | 原文连续块与实际读取一致，不产生跨删段拼接引文 |
| M05 | 关系装包含实际嵌套条件、替代来源和后续影响，不只抽relations数组 |
| M06 | 正文、必要动态SQL／方法依赖完整；缺口具体且不伪造来源 |
| M07 | 实际Provider请求与冻结包、提示、Schema一致；内部prepared packet不递归进入输入 |
| M08 | 输出成员无组外漂移；原记录都有处置，拆分有子范围和依据 |
| M09 | 真正重定向端点、owner和操作数，旧地址仍能查回 |
| M10 | 条件SAME不全局union；三点冲突不被传递合并绕过 |
| M11 | 多对象用途不因CURRENT数量被整批阻断；局部坏记录不抹去独立定义 |
| M12 | 未核错误及无答不被目录、计数或图静默包装为已证；原件不改 |

这些测试仅覆盖实验适配器与产物，不运行全仓套件、客户构建或源分析。后续实验编码采用直接测试失败→最小实现→通过，不在写本文时假称已通过。

### 10.2 源码语义核对

| 编号 | 验收问题 | 通过标准 |
| --- | --- | --- |
| S01 | 商品／仓库重复是否真同型 | 每个合并有相容业务身份依据；不把扩展／条码或权限范围误吞 |
| S02 | 不同业务是否保持独立 | 采购、销售等对照中，职责／类型限定不同仍有具体定义 |
| S03 | 同一类型在当前／来源角色是否复用 | 角色变化不拆类型；具体端点不被通用角色替代 |
| S04 | 三条来源关系是否准确 | 两端、字段流、实际新增／修改路径、业务介绍与原文一致 |
| S05 | 条件有没有串层或丢分支 | 选择、建立、校验、效果、数据库约束分开，AND／OR及适用方向保留 |
| S06 | 基数、可选性和唯一性是否有据 | 不照抄无依据0..*，不把查询键当全局唯一，不把可选来源写成必经 |
| S07 | 属性、动作、规则及维度是否归属正确 | 指向正确具体类型或关系，范围和变体可查 |
| S08 | 同名量与指标是否误合并 | 库存范围、主单／明细、本次／累计、单位、时间、过滤、符号和后处理保留 |
| S09 | 错量操作数是否仍被接受 | B45d512不能以同一个本次量充当基准和累计；修正需真实依据，否则待核 |
| S10 | 财务SQL过滤是否保全 | query-7的organId、收预付款类型和未删除过滤在对应定义中明确，不能只藏在一句grain描述里 |
| S11 | 实现事实与分析定义是否混淆 | 派生差额／比例不冒充源码报表，不能为美化图补业务政策 |
| S12 | 有缺口还能否诚实交付 | 说明准确受限记录和未核点，其余独立定义继续；不称全语义通过 |

验收对照在模型调用前冻结，留在审阅侧，不注入期望类型名单或标准答案到生成提示。源码本来包含的业务名称应正常提供。

当前Agent／验收人员按原文填写逐项结论，引用实际新回答位置及来源；不额外启动“每份先审查、每轮再复审”的Provider流水线。若以后决定增加独立模型审阅，先将其输入、数量和预算列入新清单，不能暗中计作零成本。

### 10.3 继续与失败判定

- **试点方向成立**：P1/P2/P3/P4/P5/P6均完成核心同义、异义及关系条件核对；P7/P8正确修正或隔离错误，不把它们纳入已证定义。
- **试点部分成立**：某些组通过，另有明确缺口；报告对应机制，不宣称全部成立。独立组可继续，受影响依赖待核。
- **机制失败**：跨任务串源、材料遗漏、误合并不同概念、错误引用重定向、实验与扩展走不同路径等可重复工程问题。修适配器和直接测试，再重核受影响范围；不能通过换强模型掩盖。
- **模型局部错误**：材料充分、合同可用，但某条语义误读。按具名问题最多3次局部纠正；用完保留待核，继续独立部分。
- **输入本来不足**：给出缺的源码或约束、实际尝试读取位置及影响范围，不能把没有候选等同于没有业务关系。

试点验证不等于全395范围整理已通过。只有扩展阶段实际处理并对账后，才报告全范围结果；主图缩小也不等于语义正确。

## 11. 调用、纠正、容量与时间

### 11.1 冻结任务和上限

E1结束必须保存实际任务清单，包含TYPE／LINK／ATTACHED任务、输入成员、依赖、实际字节及模型配置。试点是清单的子集，不额外重复计算。

这里E1的实际字节指已取得的静态材料及无前置请求；尚未取得真实前答的请求明确为未装配。所有任务最终发送前，都必须另存完整请求的实际计量和指纹。指纹包括完整材料、实际采用前置、提示、Schema及模型配置，只有这些完全一致才精确复用。

试点的规划上限为**12个首次整理任务**，不是已经准备出的实测数量；不含零Provider的原文核查。三类任务和各样本的展开都必须计入，不允许用“辅助阅读”绕过。若真实完整组／依赖需要超过此数，在发送前报告原因并调整、重新冻结清单；不能悄悄扩到数百次，也不能为凑上限删去复杂成员。该上限下，含每项最多3次局部纠正的理论生成上限为48次。扩展到全部准确选区的J另列，不能拿试点上限当全范围承诺。

令首次语义任务数为J，精确复用完整请求为U，未取得发送条件为B。首次实际派发数单列；每个新整理任务最多初答1次＋具名纠正3次，因此**无独立审阅时理论生成上界为4J**。零调用准备、当前Agent人工式原文核查、合成直接测试均不算Provider阅读。真正增加Provider审阅或运输诊断调用必须单列，不能包含在4J却不报数。

使用既定登录ChatGPT Provider、`gpt-5.6-luna/low`及已有Fast选项，实际可用值写入清单；不得凭文档声称已经切换或达成1.5倍速度。独立就绪任务最多6并发，依赖先后保持。

实际CanonicalRepair在请求localCorrection中保存完整actualPreviousAnswer、具名问题与targetDefinitionKeys，要求只返回目标修订，未触及兄弟由显式组合选择保留；这不等于要求模型重答整份前答。TYPE other-1第三轮另采用剩余子集并移除整份错误前答种子，其特定调整见14.4。修正不是泛泛“再想一遍”；不重跑原395，不重置历史已耗尽纠正轮数。本实验的新整理任务独立计数，各轮原件及安全采用结果保持可查；未知STARTED不重发。

若收尾发现上游采用定义需要改变，先按真实依赖定位受影响下游并标待核，旧结果和输入仍保留；不得静默替换前置后沿用旧下游。任何重新发送仍须计入原任务的纠正上限或显式新增清单，不为清除待核暗增调用。独立结果继续交付。

### 11.2 上下文计量与超限处理

每次分别报告：

```text
原文UTF-8字节、候选定义字节、用途／连接字节
实际前置字节、提示字节、输出Schema字节
实际完整可见输入字节与UTF-16字符数
回答字节、准备耗时、服务耗时、纠正及最终处置
```

MB统一为字节/1,000,000。完整输入直接测量实际发送文本及Schema，不把分项相加后重复计量。不能将旧样本0.405MB、图40MB或程序任务图数百MB冒充新模型上下文。

不恢复实验本地1MB或1,048,576字符阻断；已有真实CLI／服务协议限制仍须尊重并如实记录。候选组过大先清重复表示，仍需划分时按实际概念或关系范围分为可对账子任务，完整方法／SQL依赖保留，子任务数和调用上限重新显式冻结；不能随机裁剪或把部分阅读称为完整组阅读。

新Schema使用共享定义和小型封闭分支，复用既有运输修正，不复制庞大旧Schema或逐原文位置作答义务。`max_output_tokens`保留准确请求、Schema和服务原答，先分类结构／格式／入口／真实输出问题，不能自动归因于证据太大或模型能力。已冻结证据可重用，不因运输错误重建全部证据或再启动12GB全局准备。生产一次性修复仍属backlog，不在本实验扩写框架。

### 11.3 时间与进度口径

薄试点预计2—4小时有效准备、适配和验证工作；扩展整理及实验页合计预计5—10小时有效工作，包含试点。模型排队与实际服务时间另计，J尚未实测前不承诺固定调用数或墙钟结束时间。

执行时用实际已完成数、运行数、阻断数、近段吞吐更新剩余估计；首次准备后给出J及初答／纠正两种预计，不把样本等待速度机械乘成全仓100小时。重型本地验证串行，不能为加速与六并发阅读争抢资源。

## 12. 原件保护、实验目录与最小交付

实验执行时新建：

```text
.workspace/ontology-canonical-consolidation-experiment-20261021/<batchId>/
  baseline.json
  record-inventory.jsonl
  groups.json
  task-manifest.json
  packets/<taskKey>/input.json + private-source-map.json
  calls/<taskKey>/<attempt>/实际请求、提示、Schema、原答及计量
  canonical-ontology.json
  record-to-concept.json
  checks.json
  report.md
  preview/（需要图时）
```

这些是薄实验文件，不定义新生产模块。baseline保存原件与所选版本；checks记录程序检查、逐项源码核对、剩余问题、原件末次摘要和范围对账。不复制全局任务图到每个包。

整个实验至少交付：

1. 完整成员及真实证据闭包，含压缩／补充的实际字节与出处。
2. 两份核心目录和映射，原记录的处理可解释。
3. 原始回答、局部修正及采用决定，纠正预算准确。
4. 试点与全范围分开的验收报告，逐项列成功、失败、待核及原因。
5. 如生成图，统一类型只一份、属性放卡片，关系可打开完整条件和证据；技术记录不挤入主图。

图上隐藏不等于删除。真实业务包含关系保留，JSON嵌套包含进入技术详情。计数分别显示原记录、统一类型、统一关系、待核／冲突，不能把“已映射”计为“语义已核”。

## 13. 为什么薄实验能为后续实施提供依据

本实验不靠手工写目标本体或缩小成两个干净样本来证明成功，必须同时满足：

- 输入来自当前选中原件，包含完整重复组、复杂成员、真实错误和非采购对照。
- 试点和扩展使用相同取材／装包／Schema／引用解析；区别只有冻结成员。
- 模型实际读到的包可保存、重放并与装配结果对照，必要正文不会只出现在文档里。
- 语义决定、条件范围和引用重定向都在文件合同中，不依赖Agent口头补一句解释。
- 每个新增业务结论有实际源码依据，已核错误与未核定义不能因合并被洗成正确。
- 后续正式迁移要对比真实请求与消费者行为，不能只搬提示词、改版本号或把旧回答转换后声称正式成功。

满足这些条件能证明机制可复制及冻结范围内的结果，不保证未读业务或未来任意回答必然正确。正式迁移仍需单独验收，实验不替代之。

## 14. 实验执行发现与决策

本节以[run-1实验目录](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/)的保存文件为准，`X`在本节指该目录。逐项证据、根因、改法、状态与生产实施影响维护在[实验backlog](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/experiment-backlog.md)。本节是当前实验事实及后续决策，不是正式框架已完成这些能力的声明。

### 14.1 当前实物与调用口径

范围仍是第3节的准确395任务、11824原记录；不得从背景任务目录扩样。类型阶段按完整原名称组冻结为商品51、仓库45、other-1 185、other-2 180，共461条实体定义记录。分成四个包只解决装包容量，不证明跨组业务等同。

已保存调用逐项如下；每项均有`started.json`、`terminal-receipt.json`及`response.json`，终态为`SUCCEEDED`：

| 任务 | initial | correction-1 | correction-2 | correction-3 | 当前可证明的范围 |
| --- | --- | --- | --- | --- | --- |
| `type-goods` | 已返回 | 已返回 | 未发送 | 未发送 | 商品51条完整组；成员／证据用途及拆分范围仍需核对 |
| `type-warehouse` | 已返回 | 未发送 | 未发送 | 未发送 | 仓库45条完整组；见14.2的限定结论 |
| `type-other-1` | 已返回 | 已返回 | 已返回 | 已返回 | 185条原主体；第三轮只读剩余135条输入，恢复部分具体主体，宽泛项仍不采用 |
| `type-other-2` | 已返回 | 已返回 | 已返回 | 未发送 | 180条原主体；第二轮恢复具体主／明细，仍有待核记录 |

**全部首次整理有61个逻辑组且initial均已返回：TYPE4、LINK36（pilot3＋其余33）、ATTACHED21（pilot2＋其余19）**。其中类型阶段固定为10次调用、10份SUCCEEDED返回，即4次初始＋6次修正；全阶段已对账为61初答＋32局部修正＝93次实际调用，93份SUCCEEDED／response，失败0、未知STARTED／在途0，分项见第15节。返回只证明执行完成，不等于业务语义通过。准备、在途、成功回包及定义采用分开计量，不将未来修正计作完成。

[最终运行审计](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/run-audit.json)及[摘要](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/run-audit-summary.txt)实测：最大观察并发6，每任务最多3次局部修正，全部实际调用为gpt-5.6-luna／low；Fast仅requested，未独立确认加速。最大完整可见输入为1116118B＝1.116118MB，最大input JSON为1111845B，最大prompt UTF-16字符数1045603；实际Schema为2227／2241／2692B。字节与字符分开计量，不能因1.116MB超过十进制1MB就说超字符入口，也不据成功返回认定入口限制已移除。原件保护复核9545份、3892519658B，SHA不匹配0；这是原件未改的证据，不是语义正确率。

### 14.2 已验证的有限结论

| 发现 | 实际依据与边界 | 决策 |
| --- | --- | --- |
| 仓库45条可归一为同一仓库类型，权限／查询集合另作用途属性 | [仓库初答](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/calls/type-warehouse/initial/response.json)的`warehouse.object.members`包含r1—r45；`warehouse.availableScope`为所属该类型的PROPERTY，members为空；pending为空，[结构检查](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/calls/type-warehouse/initial/structure-check.json)issues为空。该组保留仓库身份、引用、筛选及调拨职责，不以权限子集另建仓库类型 | 保留“主体身份与用途范围分开”的方向；结论只覆盖该冻结组，不证明商品组、关系或全395语义已通过，也不把每条fact提升为全系统通用政策 |
| 已返回请求可按任务和轮次追踪 | 61组initial均有真实返回；TYPE阶段为4初始＋6修正。各阶段请求、原答、终态及度量分别保存，最新纠正总量见第15节 | 分开报告准备、在途、执行完成、结构有效和具体语义采用；不以SUCCEEDED代替语义验收 |
| 源码别名必须通过同一实际请求的catalog解析 | [实物回归回执](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/evidence-adapter-real-regression.txt)和`CanonicalEvidence.Task.resolvedCatalog/Assembly.clean`：旧`s6638`只有经实际sourceCatalog／unit／block及唯一字面引文匹配才可重定位；缺少字面原文的`s6724`保持unresolved | 禁止把小写s机械转为大写S、按数字猜地址或跨任务复用别名；保留citationRepairs与缺口 |
| 引用必须守住实际保存正文块的连续边界 | `CanonicalEvidence.Assembly.addBlock`原样保留bodyStore单块正文，只对相同正文去重并保留各use；`clean`要求引文完整落在实际映射块内。[原包对账](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/evidence-packet-source-checks.json)核过v1三包380／530／2580个source use，无正文或别名错配；上下文／引文问题已另列，不能把这份v1回执冒称v2语义验收 | 不删中段再拼成一条“连续引文”，不以相邻短键暗示原文件连续；保留readingBlocks／bodyOrigins／projectionSegments。已验证保存块与引用的工程边界，不代表所有上游投影都已独立证明为一段原文件连续范围 |

### 14.3 已失败的做法及其影响

**以物理主表／明细表或往来通用类型替代具体业务类型已经失败。** other-1初答的`object.depot_head`、`object.depot_item`、`object.supplier_party`将不同业务主体按共表或角色归并，甚至把付款账户放入往来主体；other-2初答同时输出通用库存主／明细与具体类型，并以`source_business_document`覆盖具体来源业务。[other-1具名问题](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/findings/type-other-1-1.txt)和[other-2具名问题](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/findings/type-other-2-1.txt)保留了具体成员及错配。共同技术载体只能支持公共接口或技术描述；不能成为具体关系的默认业务端点。这些失败不是“同一概念成功去重”。

**修整份回答会丢失正确兄弟定义，整份新答自动覆盖旧答的采用方式不可继续假定安全。** other-1从初答12项定义变为correction-1的8项，并把100个不同原记录放入pending；当前库存、序列号、商品分类、用户、日志、字典、插件等初答已识别的独立内容没有在新答中保全，同时出现把供应商／客户按所在页面改成订单的主体错配。other-2从29项变为18项，110个不同原记录进入pending，原有具体库存业务类型被整体退回；删除通用类型不能连具体定义一起删除。证据见各任务initial与correction-1的`response.json`，以及[other-1第二轮问题](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/findings/type-other-1-2.txt)、[other-2第二轮问题](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/findings/type-other-2-2.txt)。这里的失败依据是实际内容丢失和错配，不能仅凭定义数量下降判断质量，也未证明是模型容量不足。

商品组还暴露了`members`与支持性`fact.recordKeys`混用、同一宽泛输入拆分缺少明确member_scope、distinctions左右成员重叠及漏项。correction-1虽把51个成员列入商品主数据，仍另有扩展／查询用途的重叠成员及14个记录的pending；故**商品51不能与仓库45一起宣称已全部归一成功**。证据见[商品具名问题](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/findings/type-goods-1.txt)及该任务两轮实际响应。

### 14.4 调整决策与待验证项

1. **主体与用途语境无损分离：出现局部改善，机制尚未验证成功。** correction-2输入将`businessName／meaning／responsibility／instanceLocator／modelingKind`划入`subjectUnderComparison`，其余原字段留在`usageContext`；`CanonicalCorrect`有字段还原相等断言。它针对“供应商位于订单页面便被改成订单”等已观察错配，不预写业务答案。other-2第二轮恢复具体主／明细，原始response有44项OBJECT_TYPE及31个不同pending记录，后续实际只选择其中31项，不能冒称44项全通过。other-1第二轮仍给出通用交易／往来主体；第三轮仅对剩余135条输入修正，移除错误整份前答种子，保留真实源码与具名问题，返回24项定义，含供应商／客户／会员及付款／收入／收款、其它出入库的具体主／明细，也含受限业务引用、查询观察等仍宽泛的OBJECT_TYPE。后者未采用，不能说泛化已全部解决。独立采纳已实际运行，语义相容仍须核对；字段可还原与技术元数据可逆裁剪都是结构条件，不证明语义无损、跨包适用或范围限定已正确。
2. **逐记录隔离与组合采纳：程序层已实现，语义正确仍待实测。** [CanonicalAdopt合同](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/adoption-tool.md)从显式selection选定原响应definition，只复制原JSON，保留逐项origin，拒绝跨轮重名key，隔离未知引用及依赖owner，并为未采用成员补pending。参与组合各轮的合法pending全部保留，只按完整正文去重，不因后来的定义覆盖而清除旧pending；其项数不能称为当前未解决原记录数。当前adopter显式把distinctions置空，其原件及未消费策略留回执，因此全局DIFFERENT／限定SAME尚未约束采用，不能称统一已完成。直接合成测试已验证兄弟保全、子键、引用、来源漂移及不覆盖；当前四份真实选择已形成55项派生定义（商品3／仓库2／other-1 19／other-2 31），337／461个不同实体原成员有定义。程序没有人工改写业务正文，这些数字也不证明每项语义通过；跨轮内容相容、拆分范围、未采用distinctions及剩余124个实体仍需核对。`CanonicalPublish`同时保留derived nature和origin链接，不将派生采纳说成一份模型原答。
3. 继续关系／附属定义只能读取真实采用且版本明确的具体主体；坏定义只使真实依赖待核。物理表、来源角色和未经验证的通用类型不得补作端点。原请求、原答、失败版及准备文件保持不变，不为清除待核暗增调用；other-1第三次修正已用完本任务允许次数，不因失败另加轮次。文档与私有工具工作不调用模型，根Agent不人工改写模型业务定义。
4. 正式实施前须把上述待验证项做成直接相关的合成反例及真实冻结样本核对，再单独评审生产合同和消费者影响。实验JSON／facts是私有投影，不是官方Palantir SDK Schema；不得把实验字段直接搬入正式公开合同或宣布正式迁移完成。

### 14.5 下一阶段装配的工程前置与待验证压缩

- 同任务精确JSON Pointer对账发现6214条原记录是父记录的原值子树，全局剩5610个独立载体；去除已单独处理的461条实体，下一阶段登记为5149个载体＋6214个子记录。正文可只存父一次，子记录仍保留独立recordKey、category、原地址和处置；这只是精确结构包含，不是父子语义等同。后续包已经实际使用该投影并取得初答，但阅读／归属语义能否无损仍待逐项核对，不能以减少输入或回包成功证明概念已合并正确。证据见`X/next-stage-carrier-child-registry-draft.json`及[下一阶段输入合同](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/next-stage-input.md)。
- 第一次真实adoption描述符复制路径错误，使装配读取不到type采纳而得到空acceptedDefinitions；该准备未调用模型，产物保留在`X/rejected-preparation-no-adoptions/`。已加入`MISSING_REAL_ADOPTIONS`准备前阻断并重新装配。真实前置缺失必须早停，不得将空包声称为“已有类型输入”；相对输出路径按selection父目录解析，必须消费工具实际返回目录。
- 初次跨包自查发现，先前定义facts中的裸sourceKeys／recordKeys属于原type请求，带入新关系包会与新s1／r1相撞；已在模型发送前拦出，未调用。新acceptedDefinitions只投影真实既有id／kind／name／definition／aliases及业务fact的aspect／statement／scope，旧证据键留原adoption／provenance，owner程序精确定域；新源码继续通过当前sourceBlocks的新键提供。`packets-v3`只保留为禁止派发的准备版本，修订包写新版本。
- B的ownerSlot不能按名字猜归属。有限补齐读取实际原请求contextBindings的leftEntityRef／rightEntityRef，用确切task/category/path原记录映射到已采用ID；无映射则待核。该程序连接不是新业务推理，也不证明模型对主／明细、公式或条件已正确归属。对应工程问题与余项见backlog EXP-10—EXP-13。
- 后续3份LINK与2份ATTACHED初答已有保存响应，[限定语义核对](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/pilot-semantic-review.md)发现状态1／2错写、总计／行粒度、金额abs顺序、付款／收预付款owner及旧“找零”误释，也列出可独立保留key。部分实际包仅含方法调用而缺必要SQL／辅助体，不能因块来源正确便称本任务证据充分。上述5次初答及其候选不代表整包通过；后续六份具名修正版已按14.7限定复核，其余纠正与采用仍按实物另计。

### 14.6 关系与附属全数初答揭示的消费者缺口

- 其余33个LINK初答有333项定义，当前只读审阅基于320项实际派生选择；数量不是已统一关系种数。采购入库主单包含明细有9项相同具体端点候选，至少links-3／11／16三项已核同一业务含义、保存阶段及header_id机制，真实batchInsert正文SHA也相同。**按组整理并未解决跨组同义重复**。保留所有task/key、范围、条件及来源后再审查，禁止仅按名称、共表或owners自动合并，见[LINK有限核对](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/remaining-links-semantic-review.md)。
- 其余19个ATTACHED／ANALYSIS实际Schema均排除OBJECT_TYPE，369条原答该kind为0，证明kind枚举约束生效；**不证明语义上零对象重定义**。analysis-2初答的object.material_current_stock改称PROPERTY仍复述对象形状；analysis-3 correction-1的type-material／type-material-extend也仍是整个对象的PROPERTY重述，根流程实际隔离这2key。analysis-2 correction-2则已改为六个含明确字段／换算的属性组，应作为尚未原子化的属性候选保留，不能沿最初速读误判它仍只是对象改标签。
- [19包引用审计](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/attached-review-reference-audit.json)全数对账发现28个非法owner值、150个非法member值，影响83／369个不同definition；另有62个非法distinction成员值。facts／pending的记录键及sourceKeys合法并不能抵消成员与owner错位。members／pending口径另有2437个实际输入未处置（含nested记录），这是覆盖缺口，不等于2437个已证明语义错误。检查器允许同答local definition key作owner而本轮指令只允许accepted ID的差异另列，不混算为fatal。
- 当前Schema为members、fact.recordKeys、pending和distinction成员增加`^r[1-9][0-9]*$`，11份第一轮局部修正已被真实Provider接受并返回，不能再记成“仅准备未发送”；其中2份仍有owner ID错误，attached-2／attached-8第二轮已返回实际accepted ID。但pattern只限制键形状，既不验证该rN确在本次输入，也不证明owner、公式操作数或业务归属正确；83／369的初答问题须按实际新答再核，不能自动归零。
- distinctions仍没有实际采纳消费者，见14.4及backlog EXP-19。仅保存原件或由Publisher翻译已采用响应已有字段，不能证明全局不同型约束、限定SAME或三点冲突已生效。以上新结果不构成全395语义通过。

### 14.7 依赖补读、局部修正及内存边界

[已保存依赖与事实索引补读](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/dependency-supplement.md)有直接测试及真实stock测量：严格同task LOCATED前向闭包从39块／77771B到86块／87152B，仍不能由缺失调用边到达两目标SQL；再消费原record实际sourceFactKeys→同task sourceFacts→sourceRef，追加3个unit／3个去重块、3942B，变为89块／91094B。旧sourceKeys和正文不漂，callBindingClaim=NONE；这是有据选材，**不确认Java到SQL调用绑定，也不证明全部依赖闭包完整**。stock correction-2实际读入s87／s88后已改为oper_number；不能把它扩成每个“完成量”都应从basic_number改为oper_number。

[六份具名局部修正版复核](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/local-correction-semantic-review.md)及[机器决定](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/local-correction-semantic-review.json)仅覆盖实际触及问题：12个返回key可限定保留，另links-14撤回误绑调拨明细的整体统计关系并转member-level pending有据。已改善引用方向、销售／零售条件归属、账户abs调用顺序、仓库保存范围、两来源数量、跨仓库存及价格权限阶段；这不是六包全部通过。

六份复核发现的3个金额operand自引及流水过滤缺口，已由stock实际correction-3的5key改正，最新证据是[最终复核](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/final-stock-review.md)及[机器结论](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/final-stock-review.json)，不能再把上一轮错项写成当前仍错。流水金额已引真实r14／r15，两总计金额不再自引，三个流水定义已分别保存主支路／调拨入库／参数覆盖。仍有单位／币种、价格含税及舍入pending，两总计金额没有独立operand原记录；方向数量unit fact漏引本包已有s11，是出处列表警告，不是无源码的新换算错误。已到第3轮，不追加第4轮。采购入库来源correction-1的引用核心可保留，但其135个实际sourceBlocks无状态算法方法体／batchList，空分批算法仅按该实际包列输入缺口，不能称模型拒读已有算法。准确公式、已成立范围及每轮历史问题都按来源保存。

最终采用还按[第二版限定排除回执](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/final-selection-receipt-v2.json)隔离两个具体key：attached-4的function-purchase-receipt-tax-calculation漏掉s131的finishNumber>0外层重算条件；analysis-4的link-other-inbound-to-source-bill涵盖采购入库或销售退货，但固定目标仅purchase_receipt。公式正确或引用合法并不足以消除这些范围错位；原答仍留，独立兄弟继续采用。

最后两个grain问题又核出了装配边界：analysis-7第一轮finding点名measure.material.current_stock_quantity，但targetDefinitionKeys漏掉该key，实际未返回，属于实验准备bug；analysis-4第一轮目标包含measure-current-stock-quantity，但finding未写grain，虽返回仍保留旧粒度。这不能合称模型拒绝修复。两任务correction-2均实际返回了目标，并改为查询筛选范围总计；保留原轮次，不将整包声称已通过。以后“修正已发送／SUCCEEDED”与“具名key确实返回并修对”必须分开，见backlog EXP-24。

来源侧车还暴露了独立生产问题：`X/packets-v4/consolidate-links-1/private-source-map.json`为132262653B，即**132.263MB／约126.1MiB**；同一实际调用的inputJson为886721B＝0.887MB，含提示／Schema为891444B。旧“126MB”是MiB近似，不是十进制MB。丰富uses反复携带原任务审计结构，不能把模型输入小理解为消费者内存小，也不能把该侧车说成模型读了132MB。私有CanonicalProvenance.readIndex已用流式读取跳过丰富audit，Adopt／Publish实际接入；指定直接测试核records身份、source顺序／sourceKey／textSha256、原/sources/N pointer与原件不变。**这只缓解实验消费者读入，不关闭生产准备、落盘膨胀及多任务峰值内存backlog**，原rich map仍在原路径。

## 15. 当前交付状态

已完成的工程与执行事实：严格395任务／11824记录的清点及原件基线；私有装包、来源定域、子树去重、结构检查、定义选择、目录／图导出工具；61组initial全部返回。TYPE阶段10份真实返回对应55项派生选择（商品3、仓库2、other-1 19、other-2 31），337／461不同实体原成员有定义，剩余124不能默认已解决。仓库45有限定归一依据，other组修正恢复了部分具体主体；商品51及全部55定义的业务相容仍非全通过。

全阶段实际调用快照已按calls逐项对账：**61初答＋32局部修正＝93次，93份SUCCEEDED／response，失败0、未知STARTED／在途0**。

| 整理任务kind | 初答 | 局部修正 | 实际返回合计 |
| --- | ---: | ---: | ---: |
| TYPE_DEFINITION | 4 | 6 | 10 |
| LINK_DEFINITION | 36 | 6 | 42 |
| ATTACHED_DEFINITION | 21 | 20 | 41 |
| 合计 | 61 | 32 | 93 |

此前11份修正准备均已实际发送并返回，不继续写成“未发送”，也不把这93次成功解释为93次语义通过。原件、失败内容、当前采用与每轮实际输入分别保存；本次文档维护零Provider、不改Java或active adoptions。

已确认未解决：跨组同义关系仍重复；distinctions未进入采用消费者；19份附属初答的83／369定义引用错误及2437输入处置缺口仍需按修正结果核对；kind禁用不能阻止PROPERTY伪装重述对象；stock最新五项具名操作数／过滤问题已修，但计量／价格税口径及出处警告、指定采购包状态算法缺口仍保存；生产来源侧车／内存问题只获得私有绕行。源Fact索引补读、pattern被Provider接受及局部修正版改善均有各自限定证据，不能据此称统一目录或全395语义验收成功。

历史pending按当前adopter保留，不能把事项数说成仅当前未解决原记录数。跨组精确同型及prior revision的下游消费／失效重核尚未闭合：保存当时前置快照不证明旧下游已经消费后来修订内容，仍须按真实依赖限定核对，不静默更新相同ID后声称全目录一致。

61组最终采用及当前候选导出完成，最终实物为[output-v2候选目录](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/output-v2/canonical-ontology.json)、[原记录处置](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/output-v2/record-to-concept.json)、[graph-v4实验图](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/graph-v4/index.html)及[最终报告](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/experiment-report.md)。output-v1和graph／graph-v2／graph-v3保留历史，不覆盖。777项为可见候选，其中774项满足当前结构门，3条LINK的owner虽然存在却不是对象类型，已隔离；774也不等于已完整语义验收。OBJECT仍为53，TYPE阶段55项定义不等于55个对象类型：

| kind | 可见／结构有效 | kind | 可见／结构有效 |
| --- | ---: | --- | ---: |
| OBJECT_TYPE | 53 | PROPERTY | 77 |
| LINK_TYPE | 371／368 | ACTION_TYPE | 31 |
| FUNCTION | 19 | INTERFACE | 5 |
| VALUE_TYPE | 0 | RULE | 67 |
| DIMENSION | 24 | MEASURE | 62 |
| METRIC | 39 | PROCESS | 18 |
| SECURITY_POLICY | 11 | 合计 | 777／774 |

output-v2的countsByKind统计结构有效定义，LINK_TYPE=368，而完整列表保留371条关系候选。当前52条exportDiagnostics为49条记录层MULTIPLE_TARGETS_WITHOUT_EXPLICIT_SCOPE加3条LINK_ENDPOINT_KIND，referenceStatus仍为EXPORT_DIAGNOSTICS_PRESENT，不能改称ALL_PASSED；71组possibleDuplicates尚未跨组统一。11824条原记录主要处置为DEFINED2490、SCOPED_VARIANTS154、PENDING_NOT_CONSOLIDATED9180、TECHNICAL_EVIDENCE0。未覆盖辅助项也被adopter补pending，0不能解释为没有技术依据；18487项保留pending混有历史与当前理由，不是18487个不同当前问题。v1的777项仅按ID存在性判闭合、71条记录诊断及2488／155／9181旧映射均为历史结果，已由v2端点类别门纠正，不继续当当前结果。

端点ID存在不等于可作对象关系端点。私有Publisher原只验引用存在，漏验LINK端点kind；[直接RED](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/endpoint-kind-red.txt)→[GREEN](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/endpoint-kind-green.txt)后，3条将PROPERTY作端点的LINK隔离，其他定义保留；零新增Provider、不改业务原答或生产实现。

浏览器又发现G6将容器内联改为position:relative，画布高度约4400且持续增长；私有CSS固定absolute及width／height100%、容器min-height0，取消初始强放大并限制平行边曲率，[RED](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/graph-viewport-red.txt)→[GREEN](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/graph-viewport-final-green.txt)不调用模型。最终graph-v4对应output-v2，53对象／368画边，3个不合格关系仍在完整列表；[投影检查](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/graph-v4/projection-checks.json)保留缺口。根流程真实浏览器画布503×398，搜索、实际两端和条件详情已核，截图为[最终预览](../../../.workspace/ontology-canonical-consolidation-experiment-20261021/run-1/browser-preview.png)。有限界面检查不扩大为全功能或全部业务验收。

当前地址为`http://127.0.0.1:18872/index.html`，只服务graph-v4目录。整个模块HTTP根被自动审批拒绝后未扩大服务范围；跨目录来源URL当前仍不可HTTP读取，原绝对路径、JSON位置及摘要保留，不能称所有来源链接可点。历史18871地址不是最终交付入口。

浏览器还发现`consolidate-links-6::link.purchase_order-to-purchase_receipt`名称“采购订单来源于采购入库”与definition／owners相反：正文和owners是采购入库引用采购订单。此为具名名称／方向一致性待核警告，原答不改、不新增调用。图与目录均为实验候选、正式准入0，核心类型与分析扩展分开，不声称可直接SDK导入。执行及候选交付完成不等于目标全部通过；跨组统一、9180原记录待整理、统计分类、全范围语义及生产内存问题继续开放，生产框架、旧395原结果及原图保持不变。
