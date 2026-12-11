# 模型阅读证据与程序审计分离：重新设计

状态：**最终候选的准备性能、共享存储及正式零模型贯通已验证，按下述有限边界交付**。同Java17／12GiB堆，第25次准备112.41秒、峰值RSS3,188,371,456B，比正式基线分别下降71.78%／53.91%；来源、3154职责、407成员及配方身份保持。第26次新JVM独立读取共享manifest并导出真实旧业务HTML，组合300.32秒／RSS5,576,019,968B，其中旧历史目录及导出281.525秒；该历史链没有通过50%内存门。182项直接检查通过，包含实际scripted CLI的非空R关系、B量及独立artifact读取；它不是新的Luna业务识别。4,270份原件及四修复／三对采用／七事实保持。原真实E2E继续暂停，新模型语义、全部背景工作消除及旧SVG鼠标误命中分别保留，不能扩大关闭。详见[最终回执](../../reviews/model-evidence-memory-production-delivery-20261108.md)及[原计划](../../plans/frozen-source-real-e2e-unblocking.md#内存与出站证据前置整改执行checklist)。

## 一、要解决的实际问题

修改前同一份展开材料承担四项职责：模型理解业务、程序校验、任务冻结、历史追溯。由此产生两种不同的膨胀：

- 模型收到技术候选的哈希/频次、重复字段和登记。已证纯技术计数及运输重复占用上下文，却不直接提供业务证据；诊断中有关证据资格、真实缺文、条件或单位未知的内容则必须保留必要边界。
- 旧Java路径先把背景任务全部展开为带正文的配方，再选择执行范围；随后认证、重建和编码这些大树。少量任务也要承担全局材料的开销。

不能只调小容量门、增加堆或删状态。前两者不消除重复，后者可能把候选升成事实。

目标是：**模型只读当前问题所需的完整业务材料；程序保留完整认证与审计，但不反复复制它们。** 保留现有L/R/C/B职责、第二层READ/CHECK/纠正/采用、同源Reader、任务池、Store、发布及五文件地址。不新建解析器、调度框架或语义判定器。

## 二、重新核实后的因果关系

| 事项 | 已核事实 | 设计责任与处理 |
| --- | --- | --- |
| 最大真实请求 | 已发送284项中最大可见请求1,118,224B，其中input1,065,019B、提示4,739B、Schema48,249B、包装217B | 是实际发送，不是650MB配置；字节不是token数量 |
| 最大请求的构成 | bodyStore372,271B、真实前置167,328B、其他组织525,420B；纯源码文本331,743B | 组织约占完整可见输入47%，不能把整份都叫源码太大 |
| 正文重复 | 最大请求522份正文，按语言和原文字节均不同 | 请求内没有这522份的精确重复可直接删；是否都必要仍须依赖证据，不由开发者猜裁剪 |
| 纯技术筛选 | 最大请求technicalReason62,801B，包含共同特征哈希、频次和计数 | 技术筛选仍在程序执行；模型只保留实际候选及“技术重合产生的待核候选”含义 |
| 验证和模型输入耦合 | PreparedUse.input既是模型输入，又被Validator与WireContract用于前置及引用合法性 | 必须先分开两个消费者，不能单删字段 |
| 大任务图 | 650,656,574B冻结配置中manifest649,926,653B，3154个背景配方；本轮选中407 | 保留全局技术统计；不为未选配方物化完整正文 |
| 此前的轻量化 | 历史第二层正常派生约1.55GB；当前8.80GB准备峰值属于第一层联合路径 | 不能说新第二层导致当前峰值，也不能把第二层的局部优化当全系统已轻量 |
| 哪些是新变化 | 从旧首版结果派生变为新技术采集、新首轮及新二层；认证复用旧前端91条使真实上下文进入旧重路径 | 全局先展开、整配方带正文、完整前置带诊断的机制在本轮前已存在；新范围重新触发它们，并非均由本轮新添 |

源码位置、前代比较及不能归因的部分见核查报告。没有逐类堆剖析，不把650MB磁盘文件乘一个系数当作8GB堆的解释；不可变String可能共享，复制容器、编码字节及重新解析的成本须分别计量。

## 三、方案选择与限制

### 端到端必要性核对：公共事实与任务表示分开

本次固定真实输入有339个后端入口，生成3,154个背景任务，页面范围最终选择407个，排除2,747个。它们不是3,154个本体，也不是3,154次已发生的模型调用。分项为：局部业务401→93、计算339→31、关系调查1,478→203、业务量绑定936→80。选中入口为29个页面关联入口加2个显式追加入口，共31个；依赖闭包本次未另外补入任务。真实分母与分类回执为 `.workspace/model-evidence-memory-production-20261108/scope-task-count-explanation.json`。

数量增长的程序原因是：全局技术筛选先寻找共享方法/SQL，再按页面用途、来源选择或跨入口调查展开关系与量绑定。此筛选只证明值得调查，不能证明业务联系。`OntologyUseTaskPlanner.plan` 为所有候选建立 `sourceSet`，`OntologyConfiguredRuntime.prepareScoped` 随后才按页面筛选。因此“只有407次后期recipe恢复”不等于“只为407项组织过材料”。现行实现通过下述完整值公共池保存全局事实、任务有序引用和小型元数据，只为所选任务恢复完整ObjectNode配方；全局旧身份仍流式处理。先筛选再完全不访问未选sourceSet的更强顺序没有实现，也不能在保持旧身份的理由下声称它已实现。

不能把读取规模解释成源系统业务本身复杂：原冻结配方567,844次正文出现只有2,915个不同bodyRef，唯一原文字节合计2,410,498；407个所选任务引用的不同正文原文合计1,473,501字节。这是被选原文的去重并集，不是整个客户仓库大小，也不是单次模型窗口。共享存储已消除正文副本，尚未消除重复导航、同操作目录索引和认证/展示重建。

| 信息或处理 | 必需消费者 | 应保留的最小职责 | 已确认的多余工作与约束 |
| --- | --- | --- | --- |
| 全局方法/SQL特征、频次 | 技术关系筛选、原任务身份 | 同一来源和profile的一份公共索引；完整既定筛选结果 | 不能先缩样本再算频次；同次重复计算相同技术计划不增加业务信息 |
| 源码正文和物理出处 | 模型理解、连续引文与来源认证 | 正文一次、物理来源和用途分别有序引用 | 不能只凭文字相同合并出处；同操作补saved-call事实时重新解码全部源码不改变正文 |
| 类型、方法、字段、Mapper索引 | 入口所需依赖补齐 | 同一已认证support的一份不可变公共目录；选择、缺口为入口私有 | 原每入口重建已改为一次准备共用只读目录，入口状态仍独立；不是全局跨运行缓存 |
| 任务职责和依赖 | 范围选择、冻结身份 | 全局轻量描述符；详细材料只为所选职责保留 | 旧taskRef和逻辑manifest摘要依赖完整配方值，不能直接跳过未选项；可流式计算相同身份，不必保存全部展开行 |
| sourceUnits、necessaryLinks | 所选阅读和引用验证 | 公共完整事实加任务有序引用及用途差异 | 共享不能仅按unitRef/linkRef：同一身份在不同用途中的完整载荷可能不同，条件、角色、顺序和次数须保持 |
| 第一版本体和当前决定 | 第二层精确识别、核对与采用 | 已认证语义、准确目标与必要出处 | 新共享格式的 `readSharedTaskGraph` 当前仍恢复完整首轮manifest再取任务头；这是目标与实现差距，不是模型需求 |
| 第二层目录 | 目标定位、纠正权限 | 一次认证的目录和目标索引；每次读取有界记录 | 现行纠正目标循环调用防御性 `directory()` 会反复复制整个目录；公共API的隔离不要求内部循环复制全树 |
| 发布记录、原答、账本 | 独立重开和审计 | 原件按地址保存；同次复用程序取得的准确核验结果 | 独立进程仍重核；查询一个产物时重新构造整批producer输出须单列依据，不能视为每个阅读任务必需 |

表中原问题与实际改进分别标明；第二层/查询的未改项继续保留。这不是每项RSS贡献的测量。必要认证与数据常驻必须分别设计：新进程重新认证，可以顺序扫描字节；不能据此推导需要同时保存全部解析树。公共索引由原材料拥有者管理、绑定准确来源和profile，不建立可被调用者自填的verified标记或全局可变缓存。

补充的零Java流式核算已对当前共享manifest原件首尾核SHA、大小、inode和mtime，准确覆盖3,154项及所选407项：全局sourceUnits出现855,605次，完整行不同值98,056份；necessaryLinks出现1,210,531次，完整行不同值28,061份。两类完整行编码共255,136,167字节，其中238,783,643字节为完整载荷相同的重复行，占两类行编码约93.59%，占286,325,014字节manifest约83.40%。这是实施前、尚未扣字典/引用开销的重复表示量，不是文件、RSS或时间降幅。最终带字典共享文件为67,071,518B，旧逻辑展开值保持。所选407项同类完整重复为62,646,565字节。

该实施前核算同时发现23,555个unitRef有不止一种完整行载荷，来自任务相关的useRefs/selectionRefs等字段。因此公共索引必须以完整规范值或“不可变基事实＋明确用途投影”保存差异，不能仅按ID去重。相同linkRef在本样本中载荷唯一，也不能据样本删除框架的冲突检查。回执及可复验的有界观察脚本位于 `.workspace/model-evidence-memory-production-20261108/navigation-repetition-receipt.json` 和同目录 `navigation-repetition-scan.mjs`；脚本使用现成jq流式解析，每次只恢复一个任务，没有启动Java或模型，没有改原件。

上述修改归原七步：第3步按完整值公共池、有序引用及原逻辑流式身份实现，不以局部循环代替；第4步以最终JAR真实内存和身份守恒验收；第5—6步在准备门通过后接材料声明和模型表示。第二层与普通查询的其他重建路径作为端到端差距登记，未经直接前置和验证不顺带扩成新框架。只读代码证据见 `progress/end-to-end-memory-corpus-audit.md` 与 `progress/end-to-end-memory-publication-audit.md`。

#### 第3步公共索引的有限实施单元

先处理无新wire的同次重复，不把公共索引解释成跨运行全局cache：

- `OntologySourceSupport`首次构造仍核全部准确来源、正文摘要和严格UTF-8。其已有 `withSavedCallFacts` / `withFrontendDependencies` 仅从该私有不可变实例派生，复用已经拥有的texts/documents；新事实和依赖继续原验证。公共构造器不能接受外部“已核”状态。验收包括正文String共享、选读值相同、派生不污染旧实例、错SHA/UTF-8/依赖仍拒绝，新构造仍完整认证。
- `OntologyEvidenceHydrator`将现行全目录methods/types/fields/owners/mapper资格表收进一次准备拥有的内部只读索引。`OntologyUseMaterialPreparer.prepare`在入口循环外建立一次，并将其传给各入口State。entry、provided、pending、selected和gaps仍各自独立；公开单次hydrate入口保持原隔离。索引不得改变重复/歧义候选、声明顺序、Mapper精确资格或按物理源码提取的内容。验收为两入口结果对照旧单次算法、一次准备索引构造一次、下一次准备重新构造、不同support不串用及已有有据/缺证反例保持。
- 这两个单元的程序反例和旧值对照通过后，统一正式编译；不为每个入口或单元分别启动真实大数据Java。最新已构建候选的性能测量与后续源码修改分开绑定JAR，不把尚未打入JAR的变化算入成绩。

全局任务sourceSet的公共所有权按下述已批准公共导航合同闭合：精确重复记录的观察本身不能作为格式或身份变更依据。优先在现有Manifest/Planner内部保公共事实、任务定位及有序引用，流式复现旧编码；确需改变物理载荷时同步原发布/Reader合同，不让任意调用者填一份索引冒充来源。

当前实现状态：上述Support派生和准备内目录索引已经落地，8个直接反例先观察到5个预期失败，随后正式编译及75项相关检查通过，并经有界独立审查。该索引单元本身不新增wire，不据此单独关闭全局sourceSet或内存门；后续共享格式和最终配对另有回执。第7次测量使用的是更早的基础读取/热循环候选，185.67秒、RSS7226626048字节；14项身份/来源/范围比较相同，内存门仍失败。新公共索引候选与第7次JAR严格分开，不能回填性能成绩。

#### 已核上游索引：先消除双份解析表示，不另造精简合同

保存的Java索引实际为173,693,720字节，55,913行；CALL占148,524,810字节。190,750个目标为NOT_EXPANDED，源于技术导航候选，并不能全部当库代码或无用业务证据。12,167个物理callKey在不同入口下重复出现，入口归属有意义；样本中重复key的完整载荷相同不构成框架的通用假设。精确核算见 `.workspace/model-evidence-memory-production-20261108/navigation-payload-audit-receipt.json`。

`JavaCodeIndexReader.lines` 旧实现把整份不可变载荷复制到String、split成全部行、保留全部JsonNode，再构造完整typed index；两种全局表示同时存在。此处无需新增缩减输出合同或改变技术采集：第3步的有限补充是只改该现有Reader的解析所有权，继续返回完整原JavaCodeIndex。

1. 从 `ImmutableBytes.openStream()` 逐行取得原字节，每行仍交同一个CanonicalJsonCodec和原字段/格式规则；不保留完整文件String、split数组或全体Line树。保空文件、空行、末尾换行、CRLF、重复键和未知格式的原接受/拒绝语义；不新加一个任意行容量门。
2. 每行立即转为原typed值；仅保重建必须的engine、声明、方法、calls、membership及诊断。允许任意原合法记录顺序，最终沿原校验核完整引用、孤立调用、调用者、方法体、控制索引、参数序号、source/limitation、snapshot和增强状态。不能因本体只消费少量字段就跳过完整CallTarget构造与跨记录检查。
3. 同一parse内可用完整不可变CallSite值相等作内部共享，保 `EntryCallKey(entryId, callKey)` 的独立归属；同一物理callKey的不同目标/角色/条件仍分别保留。不能用仅callKey或CallSourceSyntax相等去合并完整调用。冲突语法继续原拒绝规则，不能借样本强化为“所有完整调用必须相同”。无全局缓存、调用者verified标记或新wire。
4. 优先扩展已有JavaCodeIndexPublicationSpecifierTest。先证明完整相同调用在两个入口重复构造的反例，再核不同完整载荷的合法同物理调用不被合并，及原全部已存字段/顺序/错误行为相同。正式Reader/Store身份校验保持；构建后以同源保存材料比较所有任务、请求及出处，最后才报告真实内存/时间。

该单元只在既有Reader内改解析/共享，不实现新的窄投影API，不删除保存的targets、controls或exits，不改已保存索引或其他消费者的完整结果。预计该单元有效工作2—4小时，计入第3步实证接点；性能收益不能从149MB调用字节或“未展开”数量直接换算。

#### Manifest/Planner公共导航所有权：保持现有物理格式

全局详细导航改为内部公共值与任务有序引用，**不另加一种磁盘字典wire**。最少修改现有UseTaskManifest、OntologyUseTaskPlanner及其直接测试：

- Manifest内部拥有规范完整行的不可变池。共享键是完整规范值，碰撞以完整字节相等确认；不能按unitRef、linkRef、名称或端点判同。任务持有顺序/重复均保留的行引用、bodyRefs及小型配方元数据。缺字段、null、未知合法扩展字段和不同用途变体保持。
- Planner在原scope闭合及校验后，只登记单位/连接的有序引用及必要正文引用，不为每个候选构造或长期保留完整sourceUnits/necessaryLinks数组。任务身份仍流式经过全部原值；未选任务的准确职责和排除回执不能跳过。行级投影可以临时创建一个值，不在全局memo中保存每个任务的完整sourceSet。
- 同一Planner Index内，连接按私有Link实例复用其已核完整行；单位按私有Unit实例及其与当前scope的useRefs、selectionRefs两个完整排序交集复用。仅首次实际命中时构造并交给原完整值池，保持所有任务行的原顺序与重复；不同用途交集不得合并，也不跨Index或改变存储格式。该查找只减少已证实的重复构造，不能凭局部计数声称整体RSS目标达标。
- FrozenRecipe在同一拥有者处统一处理小型元数据、引用式导航与原opaque兼容形状。logical writer准确写旧bodies，shared writer准确写现有bodyRefs和同一完整导航行；原taskRef的expanded字节长度先准确计量。stream和计数不重新恢复整份JSON树。显式recipe()/toJson()/storageJson()继续返回准确防御性完整值，不暗中缩字段。
- 独立读取逐任务从实际已核字节登记同一私有行池，不将各任务的完整导航规范字节再长期留一份。未知旧形状不能无损表示时保留原opaque分支；源、来源、格式/字段、所有counts/摘要/任务身份及body冲突/悬空校验保持。
- 此单元的门是准备和独立读取均能准确复现当前物理字节与旧逻辑字节，并证明全局任务不再各自持有完整导航树/缓冲；不是仅报告后期407次recipe()。现有metadata消费者需要完整sourceSet时继续拿完整值；只读kind/variant等的调用单独改用明确元数据视图，不能改recipe()语义。

直接反例覆盖：大量任务共享同完整行、同unitRef不同用途载荷、同端点不同角色、顺序和重复、null/缺字段/未知字段、原opaque、特殊字段排序、字典碰撞/篡改、外部修改快照与输出流截留数组。先由保存的小夹具固定原完整规范字节、身份及存储字节，观察反例失败后实现；最后由同输入真实准备和新进程读取证明RSS，而非从238MB重复量推算。该单元属于既定第3步，当前已实现并通过正式写读及身份/性能对照，不增加模型或语义能力。

当前结构单元已通过49项直接检查及正式编译。审查发现为了保留旧观察计数而丢弃结果的元数据解析，该冗余已删除；旧计数不是业务或wire合同。特殊排序仍以准确字节和身份验证，不能为了测试计数一致虚做处理。

元数据读取的明确接口为 `Task.recipeMetadata()`：只排除顶层sourceSet，其余既有字段/未知合法扩展/嵌套顺序及null全部保持，返回防御性副本，不展开正文/导航。原recipe()、完整相等比较、源资格和指纹仍读完整值。先对计划/共享/独立重开/opaque形状写反例，再接入经逐调用方核清的根角色、候选、缺口和阻断说明访问。实际读取菜单见 `progress/task-recipe-consumer-audit.md`；不能机械全局替换`.recipe()`，尤其保留RequestFactory的完整任务指纹、Assembler的源认证及完整任务相等、SourceSupport/ResultValidator的sourceSet检查。该接口不进入模型wire或修改已有请求身份。

第8次同输入候选为230.49秒、RSS6944243712字节、系统footprint8180224000字节，身份/范围仍准确；准备内存门继续失败。其写出阶段32.650秒，对照旧路径约1.8—2.5秒，须单列碎片写入/缓冲退化，不以总时间比A更快掩盖局部回退。该轮有一次约10秒的有界只读搜索并发，属于墙钟观测限制，不把它忽略或当作RSS归因。

保留的第9次诊断使用标准JDK profile记录真实分配，并在准备结束时明确保持prepared、corpus及同操作stores可达，观察一次显式老代回收后的堆及JDK类直方图。诊断代码只在既有测试probe的显式属性下启用；正常测量保持关闭。**诊断后的低堆值不得作为峰值RSS、内存下降百分比或性能门通过依据**，诊断整轮墙钟也不参与原配对。它用于区分必要存活数据与临时分配，原第8次失败保留；不创建堆分析框架、dump整个业务堆或恢复模型运行。

| 路线 | 能解决什么 | 判断 |
| --- | --- | --- |
| 仅删几项登记、改容量或堆 | 可省少量字节，仍全局物化和反复解析 | 不作为完成方案 |
| 分离模型/审计视图，共享正文，选择后按依赖物化 | 去掉已证无业务作用的信息，消除后台重复；完整业务材料及原件保持 | 本设计采用 |
| 对业务源码、完整前置做语义摘要，重新拆很多阅读 | 可能再降容量，但改变信息与模型任务；目前不能证明没有漏条件/量口径 | 本轮不采用，不承诺其收益 |

复用已有Jackson/CanonicalJsonCodec、不可变材料、冻结Reader、精确引用和现有Store。先沿既有流式读写接点修改所有权，不为分离再建资料库或解释器。已有工具取舍见[现成裁剪工具研究](research/existing-pruning-tools-20261016.md)；本设计不安装或重跑分析工具。

## 已批准实施修订：同用途比较与选材边界

2026-11-08七步整改已批准实施；原计划前置checklist和`progress/model-evidence-memory-revised-implementation.md`记录实际状态。不能以0.767MB为目标，也不能将存储压缩百分比解释为模型上下文或RSS降幅。

同sourceKey、同页面新增/修改GENERAL_LINK：767480→1118224B；组织信息175832→525420B，正文存储374541→372271B，完整前置对象169256→167325B。增长主要来自更丰富技术图进入沿用展开逻辑，不撤回同源前端认证、页面归属与新技术覆盖。旧包也有登记冗余；当前离线分组候选665674/732386B未计新增读法说明，尚不是正式Provider结果。

材料完整性单列：旧声明中的两项required FORM_COLLECTION在新冻结配置成为NOT_REQUIRED，必须接回已认证同源声明。不得改历史配置或原答，新增材料使用新的准备身份；历史回答不宣称阅读过补文。只凭环境变量缺失不能证明材料不需要。

前端保存范围仅证明范围真实与语法完整，不证明依赖闭合。已有完整FUNCTION/TEMPLATE/STATIC_DECLARATION与声明依赖能够覆盖时使用连续块；未闭合的mixin、初始化、表单或计算依赖保持该文件全文。沿用物理分段和NON_SOURCE_GAP，不另建JS解释器/闭包分析器，不为追体积删条件。

#### 显式前端依赖的受限交接

第5步已在准备配对性能及身份门通过后实施。输入采用私有配置中封闭的`ontology.frontendDependencyManifest`对象，只含`directory`、`sha256`、`sourceKey`：目录定位现有`frontend-dependencies.json`，摘要认证实际原字节，sourceKey必须与独立Reader重开的corpus相同。复用现有依赖文件合同、完整行校验和Frozen Reader；不让配置声明代替源码认证。

路由分开处理：已有语义共享配置仅在准确共享输出策略下允许该字段；原生技术材料输入也只在同时声明该字段、使用同一共享策略时，规范化到现有语义共享配置。未声明的原生输入保持原规范化形状，旧公开/冻结配置的字段集合不扩大；旧分支不能借新字段改旧身份。规范化必须保留真实savedFrontendEvidence及已声明readingCampaign，不能让预算绑定在中途消失。该分支使用既有共享执行/manifest格式，不新增执行框架。

准备时显式声明优先于环境变量；无声明保留旧环境路径及旧字节。冻结的PRESENT依赖按已冻结目录重读，重新核原文件摘要、全部现有frontendLocators字段及重建配置身份，不要求环境变量再次存在。声明与NOT_REQUIRED、错sourceKey、错摘要或额外自造verified字段必须拒绝。新声明形成新材料及请求身份，不能修改历史NOT_REQUIRED结果或宣称旧回答已读新增正文。

依赖仍按现有ownerEntryId、triggerUnitId、path、sha及role逐项核到原入口和实际触发单元，再恢复同源全文并分别附入原use/selection。FORM_COLLECTION不以函数名或业务名称识别。声明齐全本身不证明所有传递调用闭合；当前没有闭合证明的文件继续沿原全文恢复/物理分段，FULL_VERIFIED_FILE处置及原范围可核。只有现有证据能证明闭合时才允许采用较小完整块；不为获得字节收益新建分析器。当前没有依赖闭合证书或据此取消整文件恢复的正向分支；本批真实文件按FULL_VERIFIED_FILE保留，既有语法投影只移纯布局并记录物理分段。不能把语法完整当作传递依赖完整，或宣称已实现闭包驱动裁剪。

验收包括实际语义共享CLI准备→冻结→正式冻结Reader，以及原生配置load→条件规范化的正反例。后者不能冒充原生技术owner/nav/persistence全链：单独的通用配置夹具虽有Step05，却缺这三个可认证前置，不作为原生全链证明；真实第17次复用已有完整Store实际准备3个LOCAL请求，并单列来源及新增字节。已保存真实两份required依赖需单独核新增字节与实际出站，不能只跑一个空声明夹具便关闭材料缺口。

共享格式的内部发布返回值只保业务/头部投影；完整manifest载荷仍在正式文件并由Reader单独持有认证，旧返回形状不改。私有冻结文件通过既有journal的内容寻址材料引用绑定共享manifest，不将287MB登记重新展开为常驻ObjectNode；认证分别核新物理字节及旧逻辑身份。

正式存储消费者必须同时覆盖manifest、catalog以及NativeReadingHandoff；不能压私有配置后由目录重新嵌入旧整树。新物理摘要与旧逻辑展开摘要分开，旧产物严格读取；未选任务不展开完整配方不代表认证无需流式扫描其逻辑身份。

### 性能反例对应的有限修正

首次配对中，共享文件已由649,926,290降至286,325,014字节，但RSS反而上升。直接计数证明5个任务在身份及规范编码期间解析了25次紧凑元数据。修正仅缓存同一不可变规范字节的替换位置及长度；正常顺序直接流式拼入正文，异常键顺序仍走原规范编码回退。公开输出使用有限复制缓冲，不能让外部OutputStream取得内部字节数组。直接检查确认正常夹具解析次数为0；大数据性能须由修复后配对复测证明。

另一个已由代码确认的重复所有权位于Planner.Index：它只消费sourceKey、aliases、sourceLocators、literalNavigation，却复制并保留整个sourceMap，包括完整originalEntries。最薄修正是在材料拥有者内提供仅含这四类字段的防御性规划快照，并移除Index不再使用的整树字段；公共sourceMap、完整来源认证、旧材料摘要和Validator依据保持。缺字段与null分别保留，索引本身仍执行既有严格解析。该修正须先有直接边界反例，再进入同输入复测，不能将减少复制解释成减少来源核验。

修复后准备复测为223.06秒，比基线快44.01%，但RSS仍为7,188,176,896字节，比基线高3.92%，因此性能门仍未通过。阶段末heapUsed包含未回收对象，不能当作存活集或据此推出精确来源归因。两轮后按既定要求由6.1 Sol/ultra只读核查，进一步确认下列现有接点：

- Preparer按排序后的entryIds只读借用Corpus私有拥有的入口树，直接记作originalEvidence；Hydrator修改前仍另建副本，公共入口及sourceMap getter仍防御复制，借用节点不得修改或外泄。Runtime判断是否含frontend单位时由Corpus在其私有树上返回原规则的布尔值，不能为此复制整份入口；依赖所有者仅查entryIds，原有单入口trigger验证继续执行。
- State完成后，其input、receipt、sourceMap所有权通过仅供Preparer使用的内部工厂一次移交给Materials。原有构造器对任意调用者仍完整防御复制，所有公共getter仍返回防御副本。移交后不再修改State；不引入可由外部填写的认证标记。
- 两处字节计量沿现有CanonicalJsonCodec.writeCanonical写入计数sink，不生成完整字节数组。组织计量只构造五个非bodyStore字段的临时浅根，引用相同不可变值，不复制子树。原modelInputBytes保持原int范围与JSON数字表示，metadataBytes保持原long；规范字节、规则和错误值校验不改。

直接验证先证明原入口根容器复制3次而目标为1次、有限堆下可计量远大于堆的共享字符串表示，再核原准备input/receipt/sourceMap及其摘要逐值一致。只有新增、明确授权的同输入准备复测可以证明RSS是否达标，独立Reader测量不能替代。当时剩余第5次用途为独立Reader；之后用户明确追加第6次并授权继续测量，全部次数、JAR和失败留在最终回执。

计量边界也必须保留：407次recipeExpansion只证明选中任务的后期正文恢复次数。Planner仍为3154项构造并保存各自的导航元数据，不是“全局仅有轻量描述符”已经全部完成。全局unit/link公共字典须依本节“公共导航的正式存储”精确合同实施；仅内部共享不关闭正式存储重复问题。

### 真实分配采样确认的同一整改接点

用户批准的第6次准备复测，读取源码/技术材料后已提交堆11,106,516,992字节；进入下一阶段时观察到RSS超过50%下降目标，因而该轮已不能通过。在同一进程附加32MB标准JDK profile，未新增大数据进程、未强制GC或缩堆。附加后墙钟不能再作为与A严格等观测条件的改善证明。原材料/任务/来源身份仍逐项相同。

现有采样只覆盖后段168秒，12,809条分配样本；它不是前段读取或存活对象的完整画像。采样权重最大的应用栈是Hydrator.normalize→same→State.types，源码确认每个候选比较都执行String.replaceAll并重新编译相同泛型擦除正则。其他重复分配栈包括Planner.backendFingerprint排序时反复编码/算摘要、sourceSet循环中反复新建交集集合。回收后堆使用样本2.83—3.41GB只覆盖年轻代回收，不能当全可达对象证明或代替RSS。

在第3步内只处理这些已证实的机械接点，不扩展业务分析能力：

1. Hydrator复用相同正则规则，在一次State内按既有`same`语义建立Java类型候选索引。`a=b或leaf(a)=leaf(b)`与leaf相等等价；因此按规范化leaf索引可以保留全部同名歧义、原顺序、重复候选与原资格，不能据名称合并业务对象。用独立旧算法作候选逐值对照，覆盖泛型、数组、嵌套类、可变参数及不同命名空间。
2. 材料接入保持任意调用构造器防御复制；新解析的私有JSON只转移一次。已有不可变Corpus添加同源support时共享其私有条目，不再次复制全库。旧前端投影逐入口取得分离快照；先完成旧值收据，再改该快照，替换字段前单独保留旧sourceRefs/limitations引用，避免别名导致丢记录。全部原值与投影收据应严格一致。
3. Runtime在同次support组装中复用从正式Store取得的准确导航及持久化publication，Reader仍核准确引用、控制、上游及来源。当前实现由PersistenceMaterialReader直接从Store各重开一次导航及持久化publication，从导航收据取得discovery引用和collection controls、从持久化收据取得persistence controls，并执行原有前置链、快照及header检查；Runtime将同一导航publication交给JavaCodeIndexReader。Reader不接受外部提供的已重开publication作为此操作的认证输入。旧独立入口继续fresh reopen并校验调用者所给controls；不新增全局cache或外部verified标记。直接验证及真实内存门状态以本轮验证记录为准。
4. 排序键和正文摘要只能按本次不可变Index的准确值复用；交集避免对已有Set/极小集合重复建表，保留相同真假与所有原有排序。此项只有直接反例和旧算法等价检查具备后才修改。

上述均复用现有Hydrator、Corpus、Adapter、Runtime、Reader及Planner，不新建解析器、推理框架或字典合同。直接检查可继续；新的真实数据性能复测须另有明确额度，原六次额度用完后仅按用户后续明确授权继续测量。原准备内存门已经由最终第25次通过；真实业务派发仍暂停。

### 公共导航的正式存储：完整值字典与有序引用

已证实239MB左右的完整相同行仍重复写入、解析。仅有RAM内共享不关闭这项义务。沿已批准第2—3步扩展现有Manifest物理表示，不改变逻辑图或增加业务推断：

- 新内部物理格式 `ontology-use-task-manifest-with-shared-materials` 使用原正文字典及一份 `sharedNavigation` 字典。字典键按任务引用排序、sourceUnits先于necessaryLinks、各自原出现顺序的首次遇到值分配N1、N2……；相等依据是**完整规范JSON值**。任务外层独立的navigation字段只保存有序引用，重复位置不删除。未知recipe字段、缺失/null/非数组值保留原样；不能覆盖任意recipe同名字段。
- 旧展开逻辑字节、taskRef、fingerprint和逻辑SHA保持；新物理字节及SHA单独核。旧正文共享格式的写入、字段集合和读取严格保持，不用新字典扩大旧格式。
- 正式manifest/catalog分别使用 `ontology-use-task-manifest-with-shared-materials` / `ontology-use-catalog-with-shared-materials`，新不可变策略 `ontology-use-shared-materials.json` 明确授权；其他结果、覆盖、准入及source-map合同保持。旧策略不得接受新格式，新策略不自动兼容旧格式。
- 本轮分离模型配置 `ontology-execution-scoped-use-readings-with-separated-model-evidence` 只接受明确的新策略及新阅读rule组合；旧共享配置继续旧策略及旧rule。模型表示和存储格式分别有显式选择和独立摘要，不能从其中一个猜测另一个。既有历史配置一字不改。
- 私有manifest引用使用新语义标记 `ontology-use-shared-materials-manifest-reference`，仍只含storageSha256、sourceKey、logicalSha256、materialFingerprint四项绑定；旧引用仅接受旧正文共享字节。Runtime、执行器、Publisher、Checkpoint Reader、Catalog Reader、NativeReadingHandoff和Canonical流式校验全部精确分派，不能只改私有journal再在正式目录展开回旧格式。
- 新Reader一份字典完整值仅构造一个不可变行拥有者，每任务存有序引用；全局身份仍按旧算法流式核完整逻辑字节。未选任务不恢复详细ObjectNode配方，但不能宣称不扫描其身份或完全不处理背景任务。

反例须证明同ID不同角色/条件不合并、A/B/A及有序路径保持、未知字段与opaque回退不丢；拒绝未知/重复/未使用/悬空/首次顺序不合法字典、正文与引用混写和跨格式包装。正式小夹具需同时验证新旧真实Store安装、独立JVM读取、Native交接及旧策略拒绝新格式。真实性能按新JAR重新计量，先前3.12GB不充当新格式成绩。

最少修改仍为既有所有者：UseTaskManifest；OntologyUsePublicationContract及新增策略；PublicationSupport、Checkpoint/ Catalog发布读取、NativeReadingHandoff、AtomicCanonicalPublicationEngine；Runtime、FrozenSourceRouting、PersistedOntologyRunExecutor。它们是已批准存储变更的真实消费者，不新增运行框架。先做直接RED，再实现，重型验证串行。

### 同次已计算任务身份：省一次重复全配方哈希

直接反例已证明5个程序规划任务进行了10次完整taskRefFor计算：TaskDraft.create算一次，Graph.validateGraph对同一不可变值立即再算一次。这是原有全局重复工作，不是第18次RSS差值的已证原因，也不承诺它能单独达内存门。

限定在现有UseTaskManifest/UseTaskPlanner内处理：Task.computed先按原规则冻结并规范化kind、entries、uses、recipe，实际执行原framed算法，再私有记录computedSourceKey。它不接受外部taskRef或verified开关。TaskDraft保留该不可变任务，freeze只补排序后的依赖并释放草稿；依赖本来不参与身份，拓扑检查全部照旧。withBodies仅在已证明逻辑等价的正文重绑/完整值intern时保留计算事实，opaque冲突回退保守清空。

Graph仅在私有计算来源与自身sourceKey完全一致时省重复计算。原公开/包内构造器和全部Reader均不获得此事实，必须独立重算；不同sourceKey、错ref/recipe/kind/entry/use仍拒绝。没有新wire、全局缓存、外部认证标记或来源权限。两遍完整manifest摘要因域和内容不同继续保留。

反例包括真实规划hash计数从2次/任务到1次、Reader仍逐任务重算、原ID及逻辑/物理字节不变、依赖伪造/循环/悬空/重复及opaque冲突不放行。计数仅测试中临时安装一个委托原SHA实现的JCA provider，限定当前线程和taskRefFor调用栈，并在finally恢复；生产不加counter。此测试全局状态要求串行。性能只认后续新JAR同输入实测，不借旧15次成绩。

## 四、材料分成三种表示，而不是复制三份大树

### 4.1 完整认证依据：程序使用

包含实际任务/用途、物理出处、完整原始前置、原始诊断、有效引用、操作/目标权限、原始状态、连续块映射、原答与预算的准确地址和摘要。沿现有Store保存，正文和原答通过准确引用共用；不能在每个prepared中嵌入全批档案。

本地Schema目录授权、响应绑定、Validator、Publisher和Reader使用这份认证依据。它不是外部提供的“已验证”标记；由现有Reader核源码、原答与冻结身份后建立，单次操作结束释放。

资格目录从这一认证依据及现有Validator索引派生，不成为第二个可独立修改的权威状态库；同一记录只有一个原始状态与采用来源。

### 4.2 模型阅读表示：Provider使用

只含当前任务：

- 实际页面/操作/HTTP路径及参数、条件和用途边界。
- 完整相关原文块，Controller→Service→Mapper/SQL及必要前端取值、序列化、选择回填，不按目录或名称删。
- 必要连接及候选歧义、真实调用/参数/操作角色；SQL过滤、数量/金额类别、单位、粒度、默认/覆盖、正负号不变。
- 完整相关首版语义及实际前置业务内容；不以开发者摘要替换。第二层不再附首轮全局图/所有旧请求。
- 模型可以使用的短地址及准确阅读边界。例如一条原记录“可继续核对，但尚不能作为已接受事实”，与“已证无关系”明确区分。
- 纠正任务额外读取**本目标实际错误、原前像、允许改字段、相关出处**，不默认附全批诊断或全轮历史请求。

不让模型阅读预算账本、运行目录、全局哈希台账或整批错误报告。它们依然程序可查。

### 4.3 投影回执：程序使用

只存规则身份、准确输入引用/摘要、原/新字节、字段变换及来源映射的准确地址；不复制整个原值形成另一份大材料。Reader可从原件和规则重建；不得相信手写“等价”标签。

三种表示共享不可变源与索引。不能通过把同一大ObjectNode命名三次制造三份副本，也不暴露内部可变树来省防御复制。

## 五、哪些信息移走，哪些必须保留

| 实际内容 | 模型处理 | 程序处理/不可丢的含义 |
| --- | --- | --- |
| 技术配对的commonFeatureIds、specificFeatureIds、频次与计数 | 移走；保留准确两端、用途和候选性质 | 原筛选算法、全局频次、入选原因及完整原值留审计 |
| executionIdentity、fingerprint、sourceMap、measurements | 本来就在私有prepared外层，不重复计算“移走收益” | 全部继续核验，尤其物理分块及冻结来源 |
| 大量SAVED/恢复方法等采集登记 | 只有能证明不改变业务/证据能力的登记才移走或集中表示；不按词删除 | 恢复来源、完整性、物理位置原值保持 |
| 普通任务中的重复长错误消息 | 不发送全批日志；按完整记录目录生成短的可读资格/边界；未知或业务特定原因先保留 | 完整诊断留存；所有受影响记录都有准确对应，不仅实体端点 |
| 真实缺文、候选调用、来源未证、条件未知 | 用具体短句保留，不出现无信息的“正在识别” | 缺证不得变成NO_LINK或CONFIRMED |
| CURRENT/SOURCE、调出/调入、保存/查询/删除/撤销 | 保留各自角色与适用条件 | 不能因共正文/共字段/共端点消重 |
| 引用编号、行号、连续块、调用次序、重复操作数 | 模型保留必要短地址及业务顺序；后台持有全映射 | 不合并不同物理来源，不丢重复调用，不跨删段拼引文 |
| taskPrerequisites的完整业务response | 保留相关完整值；机器运输和重复解释另置 | 当前合同的完整前置原件保留；新投影不能伪装旧请求 |

**具体反例：**当前库存候选与已采用关联不能只剩一份同名文字；调用标为CANDIDATES不能改成已确认调用；程序QUOTE_MISMATCH表示引用检查没过，不能自动推断业务关系不存在。原答中的单位/币种未知也不是纯技术噪声。

## 六、先做可证明的表示缩减，不先删业务

### 6.1 重复字段用列式表示

sourceUnits和necessaryLinks按实际字段形状写列名一次，每行按原顺序写完整值。存在不同字段集合时登记有限列形状，每行标明形状；缺字段与null严格区分。所有unitRef/linkRef、状态、角色、useRefs和出现次数保留。

这是表示，不是语义合并。同一正文的两个来源仍有两个身份；同端点两次调用仍有两行。程序反解必须恢复原数组的完整规范值。当前离线已对284份请求的568个数组、327400行做反向比较，无差异；这不是新Provider合同已通过。

不能默认模型无需解释就理解新表。新共同提示需给一次清晰读法；实际新增提示、Schema与映射开销计入总量。新模型表示必须显式绑定新规则，旧输入不改。

#### 新读法的精确逆向与历史请求恢复

程序校验依据明确为现有资格投影之后的有效完整输入A1；原始装配与原出处A0仍按已有来源规则认证。新读法只从A1生成模型表示M，不把M当作Validator、Schema或采用权限的依据。旧null/原资格规则保持原输入、请求、摘要与重开行为。

新读法`ontology-model-reading-with-shared-navigation`使用独立共同说明。字段形状表只登记一次，源码单元和连接按完整同值共享公共部分，每次出现保留全部unitRef/linkRef、成员角色和全局原位置。必须能还原A、B、A的原次序；组内数量不能当作物理调用次数或业务数量。物理源码跨别名共享还须准确path、sha及完整range相同，缺认证定位就不跨别名共享。真实字段名与计数不被运输字段覆盖；新增顶层保留字碰撞即拒绝，缺字段/null/空数组及输入schema存在性分别保留。最初未执行的测试曾允许未引用linkRef消失并忽略行序，与本节强合同不一致，已将测试订正为完整有序反解，不能实现较弱断言再声称通过。

仅六个已证明纯筛选统计可从模型移出。实际Assembler的正常及残余GENERAL_LINK都把**当前任务**recipe.technicalCandidate完整复制到fixedLinkPairs中；因此该有限位置可由已认证manifest恢复，不需要为了这些统计重新准备全体corpus。发送前必须证明完整technicalReason与当前candidate完全相等；重开时必须证明剩余字段与candidate去六项后的完整字段集合和值相等，再按candidate的实际字段存在性恢复。不得从旧pairTaskRef寻找另一任务，不补默认0/null，不向单边残余的空比较表造行，不递归处理前置回答或模型文字里的同名字段。无法证明的形状拒绝新读法，不能按名称猜或偷偷回退旧请求。

Factory发送前先反解并比较完整A1；保存仍沿既有prepared snapshot的实际请求和sourceMap，sourceMap登记新读法的有界回执及摘要。捕获恢复使用同一列式反解、当前manifest及已存出处，重算M、回执、规范请求和指纹；旧R捕获入口继续只接受其原协议，新分支明确核basis schema与协议。该恢复仍不授予来源或采用权限：原Store、冻结规则、前置和采用认证继续独立执行。不保存第二份完整依据，也不为恢复六项统计重跑第一层或全量旧历史。

实际消费者需同时接通PreparedUse、Factory、snapshot恢复、REFERENCE采用中的实发比较，以及现有冻结路由、执行绑定和checkpoint投影核验。Schema/Validator继续读取A1；真正出站及采用的实发比较读取M。所有分派依据精确旧/新规则，不只替换一个常量。独立新提示、完整输入、Schema、回答限额及实际字符数进入新指纹和容量计量；旧提示、旧Schema及冻结配置不修改。

配置采用显式选择，避免旧队列重开时被改成新请求：语义输入或已闭合的“原生＋显式依赖”路由必须同时选择新共享材料策略，并令`ontology.modelEvidenceProjection`准确取上述新读法名称。新策略缺选项、null、未知名称或V1均拒绝；旧正文共享策略保持无选项的V1行为，并拒绝新选项。原生规范化保留显式选项。新写私有格式`ontology-execution-scoped-use-readings-with-separated-model-evidence`绑定新阅读rule、新共享材料策略和新manifest引用，其他结果、覆盖、准入及source-map格式保持。原共享冻结格式严格只接受旧规则、旧正文共享策略及旧manifest引用，不互换名称或摘要。

新说明资源`prompts/evidence-ontology/compact-reading/common.zh.txt`的摘要只进入新格式的resourceDigests，并在准备、队列重开和独立读取共同核验；旧资源键集合不扩大。独立读取只在新format下从useExecution/resourceDigests捕获compactReadingCommonSha256，核合法摘要并在checkpoint callback与当前资源比较；不为此恢复完整冻结图。Executor自身的流式边界还须核冻结format与投影rule的双向精确配对，不能仅因二者各在已知集合便放行。共享正文格式判断由契约拥有者精确覆盖原共享及新分离格式；规则/配方判断仍分别进行，不能用“共享正文”推断请求已经压缩。配置解析、冻结Reader、路由、执行Binding、Executor及checkpoint callback全部通过后才启用新写；Factory单元通过不等于正式链已接通。

### 6.2 诊断的最低风险中间表示

真实最大请求的两个前置有36＋31条诊断，共67次出现。只移除targetRef后的完整值恰有3种模板，但共有52种完整记录，不能以去重记录删除出现次数或把某任务错误借给另一任务。isolatedRecords与诊断定位只有1处匹配，不能当重复目录删除。见 `progress/compact-reading-actual-field-audit.md`。

新读法仅在`taskPrerequisites[*].diagnostics.diagnostics`的非空数组、每行均为对象且targetRef为文本时，将该数组变为有序`[模板编号,targetRef]`；模板包含其余**全部原字段和未知嵌套值**，按完整值共享，不按错误code分类。容器、成员缺失/null/非数组/无效target则该报告整体原样保留；其他合格报告仍可独立压缩。不改isolatedRecords、pending候选或实际资格，不递归解释任意业务文字。

模板放在现有readingColumnShapes中，沿原列编码增加diagnosticFacts、diagnosticTemplates及明确的diagnosticReports前置数组位置。没有合格诊断时三个键均不增加。反解核精确列、合法索引、元组元数、原任务位置、全部重复及顺序；完整重投影/收据核篡改。未知消息保留，不以模糊白名单丢“待核”。新说明解释元组，摘要只变更本轮新规则，旧V1/Schema/Validator/原答不变。真实有界67条夹具、未知字段和无效形状先RED再实现；收益按真实M包含全部说明和Schema另计，不能将诊断消失冒充准确性提升。


### 6.3 Schema本轮保持能力

不为减量删除required、typed引用、枚举或放宽额外字段。当前最大Schema与最大完整请求不是同一任务，不能把两者相加。已有max_output_tokens服务问题未定位；表示变小不等于修好了该问题。Schema进一步等价压缩需独立证据和新旧消费者验收，不并入本次收益。

### 6.4 新格式LOCAL候选的既有HTML出口

正式scripted CLI已实际通过新格式准备、紧凑请求、非空应答、发布、新JVM来源核验及单任务结构化查询；但HTML在OntologyArtifactReader的`moduleVersion == v9`旧限定处拒绝。不能称HTML已通过，也不能手工拼旧图。

最小必要接线仅让该既有LOCAL候选出口额外接受**已认证的语义producer＋新shared-materials manifest**组合，继续完整verifyScopedLocal、原source-map/投影认证及候选view。旧v9路径保持，其他旧producer/旧sharedbody/任意未知格式仍按原行为；不开放审定、自动消重或正式准入。沿原Renderer模板读取同一已核LOCAL记录，public状态不变。该条件接点由实际E2E反例证明，故加入原计划Reader验收范围；不重写Renderer或扩大业务能力。

### 6.5 出站计量必须来自同一表示层

完整认证依据A1与实际模型表示M的字节不能混减。诊断模板共享会改变M中的taskPrerequisites；若仍从A1取前置大小，再从M总大小扣除，会把合法输入算出负的组织字节并在调用前误阻断。最终独立审查已给出此可达反例，Factory真实准备反例也复现该异常。

`inputJsonUtf8Bytes`、`bodyStoreJsonUtf8Bytes`、`taskPrerequisitesJsonUtf8Bytes`、两类前置字节和`modelOrganizationJsonUtf8Bytes`全部使用实际M组件。诊断模板的公共表位于M顶层，按组织信息计入；三项正文／前置／组织的总和必须等于实际M字节。私有组织收据另计，A1继续用于认证与Schema，不因计量修改而替换。旧读法M与A1相同，原字节结果保持。不以截断负数、跳过检查或修改完整依据来消除异常。

## 七、Java：先定范围，再取完整材料

### 7.1 全局仅保留轻量事实

先从已保存索引计算全局共同特征/频次、页面归属、来源选择、候选及依赖，保持现有筛选口径。任务描述符保存职责、作用范围、依赖和材料引用，不附每份源码正文。

此后沿页面/明确追加入口选择任务及真实依赖闭包。背景描述符仍可审计，不变成新增阅读。当前407/3154只是本批选中比例，不写死395/407或丢弃2747项的筛选理由。

#### 规划器借用已拥有的输入，不先复制整库

`OntologyUseMaterials`已经独占准备结束后的P02输入；公开构造仍先防御性复制，公开`input()`仍返回独立树。`Index.from`目前先调用公开getter复制整库，之后又按原规则复制body/use/link和实参绑定。这个首份整库容器副本没有后续独立消费者。

本单元只增加包内`plannerInput()`只读借用，唯一调用方为`Index.from`；保留逐行复制、技术缺口的短路检查、独立sourceMap投影和全部认证。技术缺口原行只能读取，输出配方继续用`copyGap`复制。不得在借用路径改写owner或返回公共可变引用。用真实规划夹具的根节点计数证明整库deepCopy从1到0，再比较完整旧/新物理与逻辑清单、材料摘要和公开getter防修改。这个修改消除已证明的容器复制；尚未测出容器字节或RSS收益，不能预写性能通过。

### 7.2 正文共享，物理身份独立

先仅复用已有bodyRef及不可变正文，把配方sourceSet.bodies改为有序正文引用；单元和连接原值及其作用域投影先保持。每次执行只为已选任务装配实际模型输入，完成后释放短期树和缓冲。更进一步的单元/连接全局字典若无独立收益与守恒证据，不并入首个内存工作单元。

相同文本可共用正文存储；不同文件、用途、条件、调用位置和路径分别保存。bodyRef/hash相等不证明实体相同，也不证明两个来源可互换。

还必须保留**作用域投影差异**：当前`Unit.modelJson(selectedUseRefs, selectedSelectionRefs)`按任务求useRefs/selectionRefs交集，同一unitRef在不同配方中的这两个字段不一定相同。正文可以共享，单元的物理身份可以共享，但任务成员列表及投影不能按unitRef直接覆盖成某一份全局行。展开时用原范围确定性重建原交集与顺序，并逐值核对。

### 7.3 认证复用的边界

同一操作由Reader产生一个不可外造的已核绑定，绑定store、准确产物、来源、规则及范围；后续消费者复用它和只读索引，不重复读650MB、解析、重建全3154配方。

新CLI、新JVM、来源变化或不同store重新核验。一次全档案守恒扫描与正常任务查询分开；查询一条记录不重建全批。必要的完整哈希扫描采用已有流式能力，不能用mtime替代摘要。

存储表示改变时，新配置/产物有新身份。若要延用旧逻辑taskRef，必须用原规范编码流式计算旧展开配方的准确摘要，逐任务与基线比对；做不到就给出新旧职责映射，不重写旧ID。不能把新的压缩文件SHA当旧文件SHA。

### 7.3.1 已实测的源码目录重复认证

修改前正式JAR、同一冻结材料的A进程实测398.36秒、峰值RSS6917087232B。读取保存源码/Step05/技术支撑阶段111.667秒；该阶段结束后的heap-used不是存活对象证明，不能直接当保留量。

JFR显示约0.74MB的prepared-source-archive.json及source-snapshot-manifest.json合计读出1110425004B，占源码archive读取的95.85%；字节各相当于753次整文件，并不据此宣称753个方法调用。代码确认PreparedVerifiedSourceTextReader每个正文均调用archive.open，而open每次重新认证完整目录/事实。实际受保护archive共11085271B，现状大量开销来自重复元数据认证。

在本计划“同次读取复用”内增加两个已存在接点：PreparedSourceArchive提供openVerifiedBlobs(sourceVersionId)，仅由archive实际认证创建既有SourcePreparationBlobReader闭包；PreparedVerifiedSourceTextReader一次reopen取得一个闭包再逐文读取。闭包保存准确条目索引，不保存第二份正文。每次打开仍比较完整SourceEntry并核blob大小/摘要及非符号链接；不同操作和旧open继续重新认证。不接收外部自造StoredCapture充当凭证，不增加全局缓存。

Java导航及Step05还有独立读取边界，已登记候选热点；未测收益不并入本单元，不跳过原独立认证。A/B必须逐值证明来源集、所选配方和材料摘要相同。

### 7.3.2 首次配对未达性能门后的编码修正

首对A/B实际为398.36→367.10秒，RSS6917087232→7806394368B；来源、3154职责、407所选配方逐值保持，manifest649926290→286325014B。性能门未通过，不启用模型投影。源码目录认证字节次数已由753降至8，不能用该局部成功代替整体收益。

已核代码原因：FrozenRecipe虽存紧凑字节，却在每次展开编码/长度计算、任务身份和manifest摘要时重新compactJson解析整份元数据，再编码。改为构造时用既有Jackson定位sourceSet.bodyRefs字段的准确规范字节区间；只有bodyRefs→bodies不改变字段排序时，直接串联原字节前缀、共享正文数组与后缀。仅保存偏移和一份紧凑字节，不另存展开副本。未知字段导致排序不同等情况沿原规范路径，计量如实记录。新增解码次数探针先复现真实重复，再验证正常规划、逻辑摘要和共享写入均不重新解析元数据；旧规范字节及兼容反例继续保持。

#### 同一不可变材料拥有者复用已计算的技术计划

真实准备链先由`prepareEvidence`计算并核对旧技术计划摘要，随后`OntologyUseTaskPlanner.plan`又使用同一完整profile和原件重算。该重复发生在assembly阶段；它不增加材料或业务结论，却重复逐入口解码、特征统计及候选规划。

薄接点限定为`OntologyEvidenceCorpus`和`OntologyTaskPlanner`：每个正式私有字节原件拥有者持有一个私有、最多一份的成功技术计划结果，按完整不可变`OntologyProfile.equals`复用。仅添加同源support而未变更entry/provenance的派生共享此拥有者；新字节原件、前端投影及独立Reader一律新拥有者。旧公开Map输入可能包含Jackson浅复制的可变POJO或二进制ValueNode，因此始终沿旧方式重新计算，不新增节点拒绝规则。`plan`只向此拥有者请求计算，真正的`computeFresh`是内部唯一生产者；不接受外部manifest、Supplier或自填verified标签。同步计算避免同profile并发重复，异常不写成功缓存，换profile重新计算并替换唯一记录。原冻结摘要比较、Store认证和独立新JVM认证不省略。

需验证正式canonical/projected字节owner及相等profile共用同一不可变结果、不同原件/来源说明/profile重新计算、并发共用结果、返回树不可污染结果，以及原任务和规范字节保持。旧Map的真实可变POJO须在下次计算反映新值，异常仍能重试。native字节拥有者计算期间的故障注入尚无直接夹具；代码仅在成功返回后赋值，不能用公开树异常测试冒充其运行证明。此结果会随corpus多保留一段生命周期；性能门必须实测，不能由少一次计算直接推导RSS收益。Runtime及现有observer无需更换接口，保证同一观察口径。

### 7.4 第二层不重新走第一层

第二层只读已认证首版完整语义、当前有效决定及必要出处。request/raw/诊断/账本原件按地址保留；缺哪一处才定向读取。正常路径不得重新打开首轮全局manifest，独立审计另计。

这项是对既有两层设计的约束，不新建又一层，也不把所有原答作为每次核对请求的递归附件。

<a id="75-旧正式历史导出单次父结果交接与有界元数据待实施"></a>

### 7.5 旧正式历史导出：单次父结果交接与有界元数据（程序、守恒及性能通过；SVG门开放）

本节将[旧历史成本核查](../../reviews/legacy-history-export-cost-analysis-20261108.md)并入生产详细设计，执行任务属于[原计划的历史重开整改](../../plans/frozen-source-real-e2e-unblocking.md#历史重开与导出薄整改待实施)。三个现有生产文件已接通父值交接、投影后元数据留存及预算快照，100项直接检查通过。唯一候选正式独立读取/导出99.79秒，其中历史边界77.476秒，峰值RSS3,671,535,616B，两项性能门通过。4270份原件、四修复、三对采用、七事实及HTML同字节守恒通过。**既有SVG鼠标错命中仍复现，不记为网页全部通过。** 三项父树保留断言在旧实现失败后修正；预算helper缺失及测试设置错误分别记录。详见[正式交付](../../reviews/legacy-history-reader-production-delivery-20261109.md)。原P0—P6和新模型语义门未恢复或关闭。

#### 目标与适用范围

在一次正式artifact查询中，让范围选择、旧回答核验和采用投影交接同一个准确父结果；不再沿同一继承链将父结果恢复两遍。保留来源、原答、账本、权限和五文件的独立认证，将认证与重复构造分开。

这是旧发布结果的兼容读取整改，不改变新第二层“首版语义＋有效决定＋必要出处”的输入目标，不把历史恢复变成每次新阅读的必要材料。不重跑395／407项、不重新分析源码、不新增业务或审阅模型调用，也不恢复已暂停运行。

#### 实物分母和已确认的接点

第26次正式Java17／12GiB独立验证共300.32秒、峰值RSS5,576,019,968B。其中共享清单读取13.468秒、407配方核对2.681秒，旧目录认证及HTML导出281.525秒。后一个边界不是纯渲染时间，RSS也不能分摊到某个方法。最终catalog约5.50MB，HTML约5.73MB。

实际登记的三层live父读取分别发生在范围准备和采用核验，造成较早父结果被逻辑恢复8次；相关九个结果合计生成48套五文件。JFR保留窗口中，76,459,299B旧交接目录读出611,674,392B，51,914,092B首轮结果读出207,656,368B。窗口不完整，读取字节倍数不能当作Reader调用次数。

325,472,241B旧配置内嵌2,314项旧任务图。预算调用只需要预算、入口范围和journal等少量字段，当前却调用整份`reopenFrozen`及多次`FrozenConfiguration.document()`。**该旧配置分支已用`parseCanonicalFrozen(raw, strictNode)`复用解析树做规范验证；不能把它误写为每次都解析两遍。**确定要处理的是跨阶段重复重开、整树getter副本及String／UTF8／JSON树往返。

#### 三个生产文件的职责、输入和输出

以下为当前代码的内部接点。只在现有类中增加有限载体／重载，没有新增运行框架、通用缓存、存储格式、Producer或模型协议。生产存在性与工程、性能及HTML验收分别判断。

| 文件及接点 | 输入 | 当前处理与输出 | 实际下游／继续条件 |
| --- | --- | --- | --- |
| `adapter/cli/OntologyConfiguredRuntime.java`：`prepareLiveScope`、`prepareLiveRead`、`liveFrozenPreparation`、`verifyLiveNative`、`configuredArtifactReader`及预算读取 | 准确run／checkpoint／冻结引用，已核来源及策略，旧scope声明、原答会话和账本引用 | 私有`LiveScopePreparation`及`LiveReadPreparation`保留同一签发Reader与`VerifiedCatalogRead`，原冻结JSON值单列。configured artifact回调由`prepareLiveRead`取得父载体，核冻结准备值后交给`verifyLiveNative`；预算由`frozenBudgetMetadata`从完整认证后的Frozen拥有者派生有界快照 | `ArtifactReader`签发的载体才能进入新交接。原`liveFrozenPreparation`仍返回原JSON；live执行路径继续独立准备及核验，未据此宣称执行路径也消除了第二次父读取 |
| `runtime/OntologyArtifactReader.java`：`readVerifiedCatalog`、`openLiveSecondLayerScope`及scoped／reviewed分派 | 准确发布引用、旧output、来源、策略、容量和任务范围 | v25／v27／v28—v32及语义citation分支完成原五文件与上游认证后，直接捕获已解析的catalog。更早已支持的分支先走原完整`read`，再从已认证ArtifactView String恢复；不因没有capture拒绝合法旧父件。载体的`require`供范围选择，`consume`一次移交投影 | 两条路径均保原认证、容量和暴露门。较早分支保兼容，仍有String／UTF8／树往返，不把它描述成已消除 |
| `analysis/knowledge/OntologyReviewedComposition.java`：native／history／scoped／reviewed的`open`方法及Verified拥有者 | Reader签发的父载体，已认证的真实历史会话、来源和预算，以及固定前像／适用范围 | 消费同一父值并沿原规则核来源、历史会话及后像。投影完成后`VerifiedScopedRelations`仅保复制的父scope，旧`Verified`另保类型化handoffCheckpoint；语义clone转交小元数据，不重新保留父catalog | 同一既有五文件构造与模板；公开文档及getter继续防御复制。完整父树不再因后续scope／handoff访问而被拥有者强引用，后像和实际input仍按原消费需求保存 |

本次优化的复用范围是**configured artifact读取中范围准备到采用核验的交接**。`executeLiveScope`仍调用原`liveFrozenPreparation`及不带载体的`verifyLiveNative`；旧执行路径、模型权限及其读取次数不在本次完成声明内。历史迁移和其他组成读取改用相同typed入口，但较早producer继续其已认证String回退。

#### 父载体的身份与生命周期

`VerifiedCatalogRead`只由真实Reader沿原分派完整认证后签发，构造器不向调用方开放。它直接保存签发Reader实例、准确run、完整output及catalog的不可变ArtifactReference；checkpoint、sourceBasis、冻结／策略及producer／recipe沿该Reader的原认证和output／目录绑定继续核验，不增加外部授信。`require`和`consume`核同一Reader、run、output及SHA；不接收调用者填写的`verified`、名称、业务ID或本机任意文件路径。公开getter及公共文档工厂仍防御复制，不能把`verified.view`直接挂到返回的可变文档上。

采用的是**前向交接，不是祖先大树缓存**：

```text
完整认证父结果一次
  → 有限父载体 → 范围选择
  → 原冻结准备值与历史会话核验
  → 同一父载体 → 具名投影／采用核验
  → 当前后像＋准确父scope／引用；释放完整父树
  → 原五文件核对 → 公开ArtifactView／HTML
```

父载体不写入冻结配置、checkpoint、journal或旧结果；不生成新身份来冒充旧原答。Runtime的原`liveFrozenPreparation`JSON输出保持，新增私有交接分支将载体与该JSON分开。只有当前消费链持有必要父值；不得建立保存每代catalog、Frozen根树、Reader闭包的Map。历史迁移显式需要当前、旧采用及祖先的准确记录时，按配方读取并保有界相关值，不把这三个正当前置推广成保存全部祖先。

模块边界确需隔离时，允许一次必要的受控所有权副本，并计入直接计数；不能以“只读借用”为名暴露可变拥有者。当前载体经`consume`转交父树后立即清空自身引用；不能将已取出的可变树回填载体，重复消费及错误Reader／run／output／SHA拒绝。来源和策略拒绝仍由原认证承担。Runtime只在本次artifact调用栈持有载体，未建立跨查询保存或祖先Map。该操作内顺序交接**不是跨线程共享合同**，不能声称并发消费已有保证。失败不产生已核状态，下一次公开查询和新JVM重新认证，不使用mtime替代摘要。

投影后的拥有者保留准确父引用、sourceBasis、父scope及既有来源／原答地址，不因保留一个scope字段继续强引用整个父catalog。当前后像仍包含原有业务信息及出处；原件继续在既有Store，不复制进每个准备对象，也不删除。

#### 预算有界快照的权限边界

第一层预算消费者实际需要：`orchestration.budget`的七项值（`maxStarts`、`maxConcurrency`、`cohortMaxConcurrency`、`quotaScope`、`cohortId`、`sourceBasisSha256`、`completeGeneratedEntryIds`），`orchestration.scope.receipt.entryIds`及原journal目录。沿祖先继续查找时另外保准确来源、原格式身份、前序预算引用及当前分支确实读取的小收据。

当前`liveBudgetProof`仍先调用原`reopenFrozen`完成完整冻结认证，再由`frozenBudgetMetadata`读取Runtime私有拥有的原树。快照白名单为：根`schemaVersion`和`sourceBasis`、`orchestration.budget`、`orchestration.scope.receipt.entryIds`、`normalizedConfig.paths.journalDirectory`、`refinementExecution.verifiedScope`中的同七项预算值，以及`refinementExecution.budgetSourceConfigurationRef`。复制这些有限子值后，预算分支不再为每次字段访问调用整树`document()`。没有把325MB根树或manifest加入缓存；原`document()`对需要整份值的旧调用者继续防御复制。

当前实现未增加跨阶段头部缓存，也未宣称消除了所有预算祖先重开。祖先深度／循环检查及实际不同引用的认证保持；其他确需完整原件的消费者仍走原路径。小快照不能冒充通用Frozen值，不能因预算头部已核就放行Provider、来源菜单或任意旧合同。后续若复用同次已访问祖先的小头部，须仍绑定准确冻结引用、来源、Store／策略与预算认证角色，不能保存大根树或可变账本。

现有`OntologyFrozenSourceRouting.ScopedReadingMetadata`可以提取同样字段，但其权限仅为路由／预算声明，并非完整冻结合同、来源或Provider授权。不得直接用该结果替换原认证。原journal真实路径、入口集合、quota、并发／上限、sourceBasis、cohort和现存账本／文件检查继续执行；可变账本计数不缓存、不预占、不重置。当前导出没有模型派发权限。

本节已完成的历史导出整改没有取消第一次旧大配置解析。后继续接取证已使用完整旧字节流式认证、有界头部和原逻辑SHA再生，真实控制指纹及43项准备通过；该结果只证明取证入口。正常saved-only仍会进入旧冻结的`readAllBytes→parseStrictJson`，本例文件约650.7 MB；最新实现尚未实跑该恢复路径，不宣称再次OOM或已经解决。

这处后继接线归[续接详细设计的有界恢复](continuation-preparation-and-recovery.md#bounded-saved-outcome-recovery)和原父计划的T2：在同一Runtime复用完整认证与类型化结果，不能重回大manifest树、缓存祖先或只看header放行。工时已计入续接剩余7—12.5小时，不在本节另建性能任务或叠加估计。当前只更新设计，未改代码；第27次历史导出收益不套用到尚未验收的saved-only恢复。

#### 文档与字符串处理的有限范围

支持capture的内部父值不再走“树→完整ArtifactView String→UTF8→树”，公开出口仍按原规则编码。较早producer的兼容回退保留原认证后的String／UTF8／树转换。每个唯一父结果仍生成并核全部五文件，保原规范字节、未知合法字段、缺字段／null、数值、数组顺序和晚期错误；当前双侧规范编码比较及必要文档副本没有因此删除。通过单次父交接减少configured artifact链的递归重复，不借此跳过日志或source-map。

公共文档工厂、公开getter和模板保持原防修改行为。只清理已证明没有独立消费者的内部副本；必要后像副本保留。双侧完整规范编码比较若在首批后仍为主导，再将`CanonicalJsonCodec`列为独立条件后继；第一批不改Codec，不先建设通用比较器或改成仅信状态标签。

#### 端到端推导与验收

程序仍从相同正式run、同源原件及同一历史配方出发。父认证的出处与权限未变，只把它的成功结果前向交给同一操作的两个消费者；范围、前像和实际回答仍各自核验。投影计算继续使用原完整业务值与条件，五文件构造及规范比较保持。该接线的守恒目标仍须用直接正反例及真实独立读取证实；目前只有已记录的基线RED和代码接线事实，尚未取得最终GREEN、候选性能及HTML守恒回执。

| 门 | 必须验证 | 不得冒称 |
| --- | --- | --- |
| 正例与拒绝 | 三层中性继承链的同父选择／采用只认证一次；错Store／来源／策略／范围、过期前像、重复消费及循环拒绝；下一独立读发现漂移 | FileRead事件数等于Reader重开次数；所有祖先认证都能省略 |
| 所有权 | 小字段访问不deepCopy旧manifest；公共getter／文档修改不影响已核值；后像完成后拥有者不保完整父树 | 缓存了全部大树就叫复用；把必要防御复制也删除 |
| 结果与来源 | 原五文件与正式HTML一致，四修复／三对采用／七事实、4270保护原件、全部原答／出处／额度守恒 | 读取优化修好了新模型语义或旧SVG误命中 |
| 性能 | 同第26次输入／Java17／12GiB／测量器，串行候选独立读；计恢复／副本／解析量、CPU／GC、阶段时间及全程RSS | 用局部渲染或末端heap代替整体指标；从重复次数推算RSS |

按单次交接的控制流推导，较早父结果8次恢复可降为1次，九个结果的五文件48套可降至最多9套（240→45）；三层中性夹具验证每层一次，下一独立读重新认证。真实JVM未另插桩计这两个工厂值，不伪报为独立实测，也不解释成全程IO只需一遍。配对历史边界为281.525→77.476秒，减少72.48%；相同复合操作RSS为5,576,019,968→3,671,535,616B，减少34.15%，均过原批准门。输入、堆上限、测量器及完整来源核验保持。第一次旧大配置认证及其他必要旧读取仍存在，不扩第四文件。

复用直接相关测试，不运行全仓套件。默认仅计划一次候选真实数据独立读取／导出，直接使用第26次既有基线；该复合操作保留共享清单和407配方核对，以保证RSS比较口径相同，绝不是执行407次阅读。独立artifact读取已有正式发布即可，本轮不制造新业务发布、不改旧摘要、不导入旧HTML来凑结果。

### 7.6 真实联合发布的JSONL字节复制（限定追加Support，先直接反例）

共享正文和有界历史读取没有覆盖所有发布缓冲。真实H3在`OntologyCatalogPublisher.publishScopedCatalog`调用`OntologyPublicationSupport.jsonlPayload`时，`canonicalJsonl`的ByteArrayOutputStream扩容触发4GiB堆OOM。182份已保存联合结果的source-map紧凑字段合计165.38MB；这只能证明输入规模和复制接点，不能据此反推完整存活堆。调用275次全部终态，原答仍保存；不能重新识别来解决发布内存。

仅拟追加`OntologyPublicationSupport`，复用本类已有CountingOutputStream与ExactOutputStream：完整规范遍历计长，准确容量写入相同JSON行与LF；Codec.writeCanonical直接写sink，移除逐行中间编码。保留ImmutableBytes防修改边界，因此仍有必要的最终字节拥有者，不宣称零拷贝。JSONL artifact身份保持原domain/schema/type/payload的64位大端长度帧；使用DigestOutputStream和ImmutableBytes.openStream按相同顺序摘要，不再构造完整frame及合并数组。格式、字节、记录顺序、来源、ID、旧摘要、权限和发布文件集合不变。

直接验证已观察两处分配反例RED：8,388,976B输出，原编码105,628,488B、含身份139,209,272B累计分配；最小修正后分别16,807,040B和16,817,112B。16项唯一直接检查通过（两批13／9，重叠6），包含规范字节／ID一致与正式共享材料及R/B新进程消费者。该夹具分配收益不等于整条4GiB恢复已通过。继续与原实现独立编码比较规范字节、ID和SHA；覆盖空表、Unicode、长行、重复行、LF、非法null和公开副本。合法正式安装与独立重开仍走既有Store。整体4GiB发布是否通过必须实测，不自动加堆、扩大缓存或修改其他生产文件。

恢复沿已实现的准确producer启动／进入记录、同源准备审计、锁内收口和saved-outcomes-only，不伪造OS退出／COMMAND_RETURNED，不因OOM直接改状态。恢复不得预占或调用Provider；已有178份联合结构合法回答与4失败保持，未调用52R／80B按原准备规则重建准确处置。未发布目录不能作为第二层正式前置。

该范围原先超出Runtime/Capabilities两类；用户在具体追加问题后要求继续端到端，现限定追加Support及直接测试，先过反例及来源身份门，再用现有收口／恢复流程。失败修正次数F=0保持，不能借恢复重新启动四个失败任务。

### 7.7 发布来源映射的单一方法拥有者（Publisher已批准，实施与实测门开放）

第二次真实4GiB失败证明降低编码累计分配还不够。Publisher同阶段持有验证sourceMaps、published统计对象自带映射、SOURCE_MAP行deepCopy三组可变结构。不可把规范值体积等同驻留体积，TextNode允许共享。公开OntologyPublication.sourceMaps是必须保留的返回合同，不能清掉。

已按批准实现的有限修改仅释放覆盖统计后不再消费的临时published列表，让SOURCE_MAP行借用该方法新建并已核的sourceMaps，而非再deepCopy。借用限当前只读编码／安装链，不扩成对外可变引用；返回构造及getter的原防御副本不动。原outcome／prepared、完整验证、canonical字节／ID及Reader认证都保持。不增加缓存、存储格式或新的框架。用有序／角色／null反例与旧算法逐值逐字对比，再通过正式R/B发布和独立读取，四项新增直接检查及十四项相关检查已通过：行投影夹具累计分配19,049,080B→8,833,648B；原规范字节、任务行顺序、角色、条件、null及公开防修改保持，正式R/B及独立Reader通过。当前同run、同4GiB、零模型saved-only实测仍在进行。不得以此局部分配收益宣称整体内存或端到端已通过。

<a id="canonical-jsonl-publication-authentication"></a>

### 7.8 JSONL发布门的同字节流式认证（Core已实现，39项直接检查通过，真实恢复待验）

Publisher拥有者修正通过18项直接检查后，真实同run、4GiB、零调用恢复仍退出1：684.652秒，RSS4,626,366,464B。此次已经通过SOURCE_MAP编码，错误准确落在`AtomicCanonicalPublicationEngine.validateCanonicalJsonlArtifact`的`concatenate(frame(bytes))`。运行被原恢复器保护回FAILED，无正式输出；275份启动、观察和终态事件与恢复前逐字一致。实物为`.workspace/historical-execution-and-real-e2e-production-20261109/real-joint-core-framing-oom-evidence.json`。这不是Luna阅读失败，也不能把前三处局部改进当成完整内存门通过。

共性根因是交接双方各自重新拥有大值，而非业务阅读需要这些副本：Support曾重复编码、Publisher曾重复保树，Store安装／落盘／独立重开仍沿同一全量字节复制路径。必须核完这条真实消费者链，不能继续只验证生成端。完整payload本身、原始来源、规范行认证及真实磁盘复核必须保留。

最少后继范围仅拟增加一个已有类`AtomicCanonicalPublicationEngine`，不改Executor、Reader、Codec、ImmutableBytes、格式、策略或业务校验：

| 接点 | 原输入与浪费 | 拟输出及保护 |
| --- | --- | --- |
| JSONL身份认证 | ImmutableBytes→整段副本→完整长度帧→合并数组 | 使用已有只读openStream及MessageDigest，按相同domain/schema/type、64位大端长度和完整字节计算同一ID；不只核header或保存状态 |
| JSONL规范行认证 | 整段副本与逐行copyOfRange | 在当前类内有界扫描LF、逐行调用原CanonicalJsonCodec；只保当前物理行，仍拒绝空行、CRLF、缺末尾LF、非对象、重复key、非法UTF8及非规范JSON。空文件仍由原policy决定；不借用本体业务层改变错误合同 |
| 描述符SHA | 对完整payload再copyToByteArray | 从ImmutableBytes只读流核完整SHA，结果与原SHA逐字相同；所有payload仍逐个核验 |
| staging写入 | 整段复制后FileChannel写入 | 用有界buffer写相同字节，仍CREATE_NEW、完整写入、force(true)、receipt-last及原原子移动；不暴露内部数组 |

安装前、staging重开及新JVM都继续各自认证。`readBoundedFile`所需的完整不可变返回值保留，不以缓存祖先、软引用、删sourceMap、加堆或跳过staging核验换通过。该设计只消除额外完整中间副本，不能承诺整个目录不再有其他驻留热点。

直接验证先以原拼接算法和有界多行夹具观察额外分配RED；新旧ID、SHA、规范行与错误类别逐项对照。补合法安装→独立Store重开、磁盘漂移拒绝、晚行非法且ID也错误时的原错误优先级、空文件两种policy、长行及Unicode边界。仅运行新增及直接相关测试。通过后正式Java17构建，同一FAILED run只做一次saved-only恢复，不收口第二次、不启动Provider或重试四个失败调用。实际FINISHED及新JVM读取通过后才开放第二层的真实READ/CHECK。预计增加2—4有效小时，整体内存和时间仍由真实恢复判定；需要其他生产文件时再次明确报告，不能由本节预批。

本轮最小Core已实施：JSONL原身份长度帧和完整字节由流式摘要核验，当前行独立规范解析，描述符SHA与CREATE_NEW／force写出使用只读有界流。5项新增检查先观察2项预期RED，再全部GREEN；另34项直接相关检查通过，共39项。包含实际CLI／共享两族、正式安装、独立Store重开、磁盘漂移及原公开防修改。8,388,800B夹具的核验累计分配84,580,488B→61,527,496B，逐行解析必要基线59,410,944B；不是RSS或整体收益。首次测试选择器中的CoreStore类未预编译，未计入首批34项；随后显式编译并执行5项具名Store检查，均通过。正式Jar及回执位于`core-streaming-readiness.json`。真实4GiB同run恢复仍待验，不以小夹具代替。

<a id="verified-publication-disk-equality"></a>

### 7.9 staging只做完整落盘认证，不构造无消费者的返回大值（仍限已批准Core）

真实Core恢复530.135秒、4GiB堆、RSS4,720,877,568B后仍退出1，已通过安装前身份／规范认证和staging写入，错误落在`verifyStagedPublication→reopenFromDirectory→readBoundedFile→ImmutableBytes.copyOf`。原恢复器返回FAILED，无正式输出，275事件逐字保持。7.8的39项检查不关闭此门。此处误把“认证落盘完整”与“为公开读取返回完整不可变大值”绑定在一起；staging调用者只比较reference，随后丢弃所有重新读出的payload，新增大值没有消费者。

最少修正仍只在Core：`verifyStagedPublication`接收本方法已生成的私有`ValidatedModuleInstall`；从磁盘重新读取并完整核canonical receipt、准确reference／SHA、registry、producer／文件集合及描述符。每个payload按原顺序完整流式读取，和原已认证ImmutableBytes逐字比较，同时核描述符SHA、长度、NOFOLLOW、文件前后fileKey与mtime；最后核目录准确集合。receipt-last、force和原子移动保持。不创建第二套VerifiedCanonicalPayload列表，不保留磁盘大树。

端到端证明：输入在原validateInstallRequest已完成该族全部规范／身份／来源闭合；ModuleInstallRequest的列表是不可变副本，CanonicalModulePayload中的ImmutableBytes不可变。staging每个物理文件逐字等于这个准确原件，且完整receipt及SHA与私有Validated对象绑定，因此文件的规范、artifact身份和跨文件来源闭合全部保持，不能以外造verified标记替代。晚行非法输入仍在写前被拒；磁盘改动、换receipt、少文件、多文件或符号链接仍拒绝。公开reopenFromDirectory、readBoundedFile、Reader及新JVM路径完全保留完整独立认证；只有当前安装内部这个无返回消费者的重复恢复被移走。

现有等价重复安装也只返回InstalledModulePublication元数据，却完整重开后丢弃payload集合；同一私有认证函数应服务staging和等价安装，保留原ALREADY_INSTALLED及碰撞拒绝。两条直接分配反例已观察RED：staging对8MiB行累计109,267,256B；等价安装必要输入认证92,445,848B，实际201,726,776B。磁盘／收据／文件集合与错误前像反例原实现通过，不把它们声称为新修复。

先用已有正式SourcePublisher夹具放大一个中性JSONL行，观察staging认证分配RED；再验证合法正例、来源前像绑定及所有磁盘反例，运行直接相关检查。只读跨界和真实失败仍分别留证。执行解释：7.8的正常一次复验已经失败并留证；原计划把额外失败恢复单列计数，最新“仅追加Core，按设计继续端到端”覆盖同一类内已证实复制点的最小修正及必要验收。仅在新反例／候选通过后安排一次后继同run零调用验证，不盲目重复旧二进制，不扩大生产文件或模型额度；随后继续H4／H5。此项不授权新模型、加堆、改第六个生产类或改变旧格式。

7.9的3项新增中性反例与既有检查合计43项通过。staging累计分配109,267,256B→156,888B；等价安装201,726,776B→92,619,744B，后者仍含必须的输入完整认证92,446,472B。它们不是整体RSS。候选形成时的正式Jar及范围解释保留在`core-staging-readiness.json`，其中尚未实跑的标记不倒改。后继实际同run零模型恢复已正式FINISHED：358.491秒、4GiB堆、峰值RSS4,727,365,632B，275份start／observed／finished事件逐字保持，原182份联合回答没有重发。准确发布引用见`real-joint-publication-qualified.json`。这是完整发布门通过；没有证明50%RSS降幅，也不能用失败旧候选墙钟与本次成功操作计算可靠整体加速比。新JVM第二层准备已实际重开该正式产物，165组、227.348秒、RSS3,173,933,056B；真实二层READ／CHECK和最终图仍须各自验收。

## 八、收益：哪些已测，哪些还不能报概率

现行生产投影的后继离线核对已覆盖相同284份保存输入：旧完整可见149,213,375B，当前126,503,249B，净减15.21990%，已经计入新增读法提示开销。真正的新最大任务为986,033B（input923,590B、Schema56,224B）；原最大1,118,224B那项变为825,453B，不再是新最大。全部284份恢复出的完整认证依据一致，源码正文和真实前置回答保持；160份前置诊断被可逆模板表示，其原答不变。该测量不经真实Provider，也不代表新增依赖尚缺前置的R/B请求已全部准备成功。以下表格是此前候选表示的设计比较，不能覆盖现行实现测量。

离线分母为284项**实际已发送**请求，input合计135,416,418B，可见完整请求合计149,213,375B。不是全407项，也不是全仓容量结论。

| 变化 | 同批离线可见完整请求净减少 | 原最大任务变化 | 证据边界 |
| --- | --- | --- | --- |
| 列名只写一次，完整数组可逆 | 19,775,284B，约13.25% | 1,118,224→892,615B，约20.17% | 未计新增读法提示/新合同开销 |
| 再移技术筛选台账，保留两端及候选性质 | 累计22,307,532B，14.95% | 原最大任务→830,028B，25.77% | 只删筛选登记，不删技术筛选与实际共同源码 |
| 再将完全相同诊断模板共享、全部目标保留 | 累计24,786,699B，16.61% | 原最大任务→812,520B，27.34% | 可逆诊断表示的候选测量；不是消息已全部判业务无关 |

全部百分比以UTF-8可见字节计，不是token、计费、模型时延或内存百分比。1MB是本轮对照阈值，当前冻结profile实际为10MB，不能混作已执行的1MB门。主候选下真正最大999,894B，追加可逆诊断模板候选下真正最大979,076B，不是表中原最大任务。主候选只剩106B的十进制1MB余量，新增2048B说明即会超过；必须扣除新提示/Schema/映射开销，才可作为生产容量实测，不能宣布容量问题已解决。

“在本批是否会减少”不需猜概率：离线程序可复验每个输入；覆盖率不等于新系统成功概率。没有新旧真实模型对照，不能诚实给出“95%概率语义不退化”。没有新Java对照，不能给出“90%概率内存减半”。

**程序侧存储也有独立实测依据。** 对实际冻结配置逐任务小缓冲读取并核原文件SHA；567844次正文引用只有2915个bodyRef，各次语言/正文长度/正文SHA完全一致，冲突0。保留全部3154配方和其余字段，将各recipe的bodies改为有序bodyRefs并加入一份sharedBodies，计算如下：

| 项目 | 字节 |
| --- | ---: |
| 原各配方bodies属性总量 | 370384643 |
| 新有序bodyRefs属性总量 | 4114938 |
| 新sharedBodies属性（含新增逗号） | 2668406 |
| 净减少 | 363601299 |
| 投影配置大小 | 287055275 |

该存储投影减少**55.88%**，没有删除背景任务，也不改变单任务模型材料。扫描时把原任务重新规范编码，3154项与原字节一致；这不是新共享配置已生成、重开并展开验收。这是实施前离线投影，未计当时尚未写入的新格式/绑定增量；正式新格式、策略和独立重开已由后续回执验证，不能用这份投影替代。剩余约287MB仍包含大量单元/连接/配方登记，不能把此局部投影说成内存结构全部修完。仅选中范围也有141231次正文出现、1120份唯一正文；所以只从3154裁到407而仍每配方嵌正文，也没有解决根因。

Java可确定删除的是重复物化、重复编码和同次重复认证；3154→407的**完整配方物化数量目标减少87.10%**，不是内存减少87.10%。每次650.7MB全字节读取/复制链的分配流量也不是驻留量。本轮已批准的准备阶段峰值RSS目标为同JDK、同12GiB堆至少下降50%，耗时至少下降30%；正式性能分母为实际旧准备A：398.36秒/RSS6,917,087,232B，不再用此前8.80GB异常路径混算。执行的配对基线须另外取得，不能用那次含Provider且异常退出的8.40GB命令直接证明改进。这些是目标而非预计已达或成功概率。正式结果必须同JDK/堆/来源、串行配对实测；未达就不能关闭性能问题。

耗时按准备、认证、装配、Provider等待、保存、重开分别报。本次执行5072.91秒含模型等待和异常退出，不能作一次纯Java算法对照。字节下降26%不代表总时长下降26%；不因减量宣称max_output_tokens已修复或全部调用成功。

## 九、从输入到HTML的端到端推演

| 环节 | 必须成立的推导 | 失败时怎么办 |
| --- | --- | --- |
| 全局统计→所选职责 | 原同源索引、频次与筛选规则不变，所选职责/依赖逐项相同 | 先解释差集；不截取固定数量、不派发模型 |
| 材料引用→装配 | 按引用恢复原正文、用途、连接及顺序；物理出处独立 | 缺文仅阻断其真实依赖，不借其他对象补 |
| 认证依据→投影 | 业务原值逐值保持；变换可逆或属于具名纯程序字段 | 未分类保留；不能声称业务等价 |
| Factory→Provider | 真正送达新投影；Schema菜单仍由完整认证依据建立 | 捕获实际请求；不只测试未用的提示常量 |
| 回答→绑定 | 原答原字节保存；短地址仅经准确映射，模型无权扩范围 | 未知/跨任务/错类型引用局部拒绝 |
| 验证→采用 | 同一认证依据与回答的接受/拒绝/隔离结果与旧规则一致，包括引文连续性、有效前置、权限/前像、条件/量/顺序 | 坏叶及真实依赖隔离，正确兄弟保持；不借减量放宽，也不另加更严门误丢合法事实 |
| 保存→新JVM | 从原件/规则重建投影、认证与采用，五文件准确匹配 | 来源/规则/映射漂移拒绝，不信保存的已核标签 |
| 目录→HTML | 只消费正式当前结构，端点、属性、明细与关系详情一致 | 不用旧HTML数据补新答案，不按名称归并 |

以上是必须逐项验证的验收条件；只有对应守恒、合法正例和反例实测通过，才能证明程序未因减量丢业务值或放弱门，本批已取得对应有限工程回执；未证明的全部材料闭包、模型语义及遗留鼠标缺陷仍单列。四kind的相同回答已分别走V1/A1及compactM的真实Validator，完整报告与下游Snapshot相同；scripted CLI另证明非空R/B有效记录可以发布和新JVM读取。**即使这些门通过，也不能证明随机模型产生相同答案或更好的业务答案。** 存储优化若实际请求逐字节不变，可以直接证明模型输入未变；模型投影变化后，语义效果仍必须经另行授权的有限真实阅读及源码对照。两项不能用同一“通过”替代。

## 十、最薄实施顺序与验收

原真实识别计划仍暂停；七步前置整改已获实施授权，按以下三个独立门记录已验证事实，不能以局部实现替代未验证部分：

具体步骤、最少接点、工时和零模型进程安排已并入[原计划的前置整改执行checklist](../../plans/frozen-source-real-e2e-unblocking.md#内存与出站证据前置整改执行checklist)，不另立冲突计划。内存门先行，再切模型表示；原P6的真实业务验证仍暂停。最终第25次原准备性能门通过；第26次共享清单读取及正式旧HTML守恒通过。旧历史导出RSS仍高、原SVG误命中仍在，真实新读仍不在本轮授权内。

### 门一：只改程序内存，不改变模型材料

接点为现有Runtime、Planner/Manifest、Materials及已有流式存储消费者。首个工作单元只共享已核正文，保持任务内单元/连接及作用域；随后验证按原规则选择后的物化。先用同一保存材料、小夹具加所选真实范围证明：完整展开值及职责相同、全局统计相同、请求/Schema/source-map/校验等价；再串行测准备、scripted执行发布及新JVM导出。旧650MB配置不改，使用隔离新run，不恢复已悬置RUNNING。

### 门二：分开认证依据和模型投影

接点集中在PreparedUse/Factory/现有Projection、Wire/Schema目录拥有者、Validator及prepared/outcome发布读取链。不是改一处字符串即可完成。先实现纯技术字段移出及可逆列表示，响应能力不放宽，旧资源/旧规则保持。新格式用有职责含义的名字，实施前核实际占用，不预先在文档创造另一串数字版本。

必须覆盖有效正例及反例：完整字段反解；缺字段/null；同正文不同物理来源；同名不同用途；CURRENT/SOURCE与调出/调入；候选不得作有效操作数；嵌套条件未核不能漏资格；跨删段引文；路径/默认/覆盖/重复操作数保序；空绑定不是成功业务结果；来源/映射/收据漂移；新旧合同不可混读。

### 门三：正式结果守恒和实际语义门分开

零模型：正式CLI→scripted Provider捕获→保存→发布→新JVM→artifact→v6模板实际鼠标。选真实采购、财务、库存的保存材料作形状与来源夹具，不给程序写业务答案。分别列四条修复、三对采用、七事实、全部非目标业务字段、原答/来源/额度的守恒见证。

真实新模型：本轮不授权。未来若要宣称新表示未损害识别，需要另批有限实际新请求，使用同一业务范围与完整前置比较逻辑一致、有据改进、确认回退、未解决；不能用旧答回放冒充。只对受影响表示，不重跑395项，不重置稳定目标历史额度。

每个门只运行直接相关测试，重型命令串行。性能失败、Provider失败、机械校验失败、业务错误分别报告。请求减量达标不能关闭内存，内存达标不能关闭语义。

### 已实证的临时分配与最小修正

第9次诊断保存了20:16:16至20:21:42的分配采样，录制约7.9MiB，低于32MiB限制；估计累计分配74.38GB，不等于峰值RSS。末段完整旧代回收计数增加1，关键拥有者仍可达时，heap由5810452512降至1506222776B。诊断RSS7163518976B与327.26秒不参加性能配对。它说明临时分配是重要因素，但未逐项证明所有保留对象都必要。

- Planner对每个任务重复解码同一technicalGaps作用域数组。改为同一不可变Index拥有的、按字段首次使用才解码的元数据；严格保留use→selection→unit短路及异常出现顺序，匹配结果每次防御复制。不得按任务另建缺口表或把诊断交给模型。
- 完整原入口在Corpus及Preparer的originalEntries各保存一份独立JSON树。只对现有可信Preparer提供包内只读借用；Hydrator仍先复制再修改，所有公开getter仍防御复制，任意外部构造器仍复制。sourceMap保持完整原值和旧摘要，不用哈希替代原件。两项真实对象身份反例与原规范摘要、调用方变更隔离一起验证。此所有权共享不扩大到其他调用者。
- UTF-8核验每个JSON值固定分配16K字符，即使只有十余字节。局部scratch改为输入字节上界与16K的较小者，至少1字符；解码循环、严格错误和大文本边界不变，不加全局或线程缓存。新测试原分配约34MB/1000微小值，必须直接验证。
- 流式manifest把每个标点及字段直接写给文件，写出阶段由约2秒退到约33秒。增加单次8KiB缓冲，位于既有隔离副本包装之上，确保大块直通也不能暴露内部数组；完成时只排空自身，不flush/close调用方。不改任何规范字节。
- 发布门同一入口文件在单次验证中被规范/身份、文件名、集合闭合分别完整解析。Atomic现改为由单次请求或磁盘核验私有拥有的EntryEvidenceValidation收集入口ID与索引闭合ID列表；规范解析所得树在同一文件的standalone身份及文件名检查后释放，不跨文件持有。索引结构错误只存为本次待报错误，仍在所有单文件认证和描述符检查之后报告，保持原错误优先级。安装请求与落盘后独立核验仍是两个真实认证，新进程也重新读文件，不能跨命令按文件名缓存或凭外部verified标记放行。定向分配反例已观察到旧单次9,550,464B、单次规范解析2,402,392B，超过6,737,650B预算；该有限实现已有定向GREEN；最终整体RSS和时间以第25/26次回执为准，不能将单项分配预算当作整体成绩。

这些修正只移走重复构造，不删除业务、来源或核验步骤。最终RSS和耗时仍须由新的正常同输入进程给出，不能把分配权重的减少率直接当性能承诺。

### 原入口按字节共享、按入口恢复语法树（已实现，有限验证通过）

现状不能再写成两份原入口JSON树：已实施的Corpus/Preparer只读借用使它们共用同一棵树，但仍为所有入口常驻完整对象图。当前原件不是业务模型输入。为达到原同堆50%门，第3步已实施以下专用所有权变化；不引入通用惰性JsonNode、解析器、全局缓存或新存储系统。

生产接点仍限定`OntologyEvidenceCorpus`、`OntologyMaterialAdapter`、`OntologyUseMaterialPreparer`、`OntologyUseMaterials`及`OntologyConfiguredRuntime`。输入为真实Reader已经认证的规范入口字节；输出的公开JSON、完整sourceMap规范字节及SHA、材料/任务身份不变。保留公开Map构造器及纯树投影原行为，新原件字节分支仅由Adapter的真实发布读取路径创建，不能接收外部“已验证”标记。

1. Corpus新增私有不可变规范入口拥有者，持有ID到原有ImmutableBytes的映射而非全体JsonNode。构建时仍逐项执行现有对象、entryId、可选sourceKey及来源准入。`entry`每次只恢复一份独立入口；`entries`仅在显式调用时恢复全部；`hasExactEntry`仍采用JsonNode.equals，不能用规范编码相同来放行IntNode/LongNode等旧时不等的值。withSourceSupport共享同一原件拥有者。
2. 同源前端投影对该新分支逐入口完成、编码并释放工作树，不再在projected Map内保留全体树。必须保留旧字段迭代顺序：旧Projector的私有身份实际散列`entry.toString()`，把派生入口直接规范排序会改变旧身份。因此原生入口保留已认证规范字节，派生入口只保存一份严格JSON有序字节；读取保留原顺序，sourceMap散列另由单入口规范写出。不能并存两份完整原件字节或改旧散列算法。只有经过`VerifiedFrontendSlice`认证的实际路径能选择派生字节分支；原公开Map及包内纯投影继续保持树和调用方数值节点类型，不能因JSON往返把旧LongNode/BigIntegerNode变成IntNode。
3. Preparer只恢复当前入口，原件登记保留有序ID及同一个字节拥有者，不能把刚解码的树重新存回originalEntries。完成该入口的前端及持久化处理后释放contexts、requestRecords、javaMethodsByKey等已无后继消费者的原始子树引用；保留后续定向依赖需要的frontendById及SourceUnit。后置消费者已从实际代码逐项核对。
4. Materials保留小sourceMap骨架及同一原件拥有者。散列时按原UTF8字段序、原originalEntries数组序流式写出原包装与规范原件字节，得到完全相同的globalSourceMapSha256。公开sourceMap()按需恢复完整副本；taskSourceProof/taskReceipt/plannerSourceMap仍读取原有小字段，不恢复全库。任意外部树构造器、缺失/null/错误原件的旧拒绝规则不改。只有同一个私有拥有者且ID集合完整时复用已核身份；其他corpus逐入口恢复并按旧JsonNode.equals核对。
5. Runtime的“是否有前端”和“是否有入口ID”查询不能调用entries()。字节分支的前端存在性由构建时的实际字段生成元数据；不是新的业务结论。已有触发单元和同源正文核验继续执行。

端到端推导为：正式Store完整认证→Adapter逐入口准入并保留原字节→同源投影仍为字节拥有者→Preparer单入口工作树与原件引用→Materials流式原sourceMap身份→原Planner/范围/Assembler/Schema/Validator→原正式写读。当前实际消费者不要求准备阶段调用全局Materials.sourceMap()，所以没有用别处一次全库恢复抵消节省。最小实现仍需同时迁移Corpus和Materials；只把sourceMap包装换成字节而保留Corpus树，会增加副本。

验证先用真实Store→Adapter正例与公开树控制组比较全部入口/出处、准备input/receipt、sourceMap字节/SHA、任务ID及逻辑/物理manifest，再覆盖真实同源前端、support及选中请求。反例含错误来源/header/controls、数值节点不等、调用方变更、未知/重复ID、错corpus和不完整原件集合。旧公开Map拥有权测试继续原样。两项原生Store结构反例、派生字段顺序身份反例、纯投影数值类型反例均已观察到实际RED；最后一项的首份测试曾缺java/persistence对象而提前失败，已修正夹具并重新观察到准确数值断言失败，不能将首份异常算作目标RED。实现已通过正式Java17编译及对应定向GREEN；最终配对25/26见验证回执。整体RSS收益只归最终完整候选，不按单元臆分百分比。

这个变更移走常驻的完整原件对象图，仍保留原件规范字节，内存不等于零，也不解决大系统所有磁盘按需读取义务。重复解码会增加CPU，需要实测。它不关闭“只为所选职责构造sourceSet”的更强目标，也不能凭结构估算给出RSS降幅保证。第12次3GiB可行性诊断不作为本变更的效果证明。

### 规范校验只比较输出，不再保存第二份完整编码（已实现，整体性能见最终回执）

第14次同12GiB堆正常测量降至121.49秒/RSS4279361536B，14项来源与任务身份相同，RSS下降38.13%，原50%门仍未过。继续只处理已有分配证据支持的重复工作：`CanonicalJsonCodec.parseCanonical`当前先严格解析，再用`encodeCanonical`生成完整字节副本，仅用于与输入相等比较。第9次采样中规范JSONL核验是大额分配来源；这不是业务分析或必要的第二份原件。

最小接点限定现有Codec及其直接测试：严格解析沿原规则不变；将同一规范写入器的输出送入私有、有界字节比较sink，与原ImmutableBytes的只读stream逐块比较。比较遇到不同字节仍须完成写入，不能提前退出而遮住原本稍后出现的非法值、浮点或Unicode错误。写出完毕再检查长度与内容，全相等才返回原解析树。保持错误优先级、整数编码、UTF8字段序、尾随值与重复键的拒绝、返回树行为和所有摘要，不新增解析器、缓存或可配置规范规则。

相同输入的严格解析分配对照已实际RED：1080011B输入的规范验证额外分配5995144B，超过1080011B预算；另两项规范及错误对照通过。预算只限制验证增量，不把解析所需内存算成冗余。比较scratch按输入长度与8KiB的较小者分配，至少1字节，避免微小值新增固定8KiB。错误反例必须含大于20KiB的前部有效值，迫使writer确实冲出已知不同的前缀后再遇到后部非法值；仅在缓冲内遇错不能证明该保护。另覆盖规范/非规范、输入尾部、空值/数组、跨块Unicode、调用方变更及历史读取。独立审阅已确认边界，修改后直接GREEN；即使单元GREEN，也不能据额外分配减少推算RSS降幅。真实测量均绑定准确候选JAR，额外次数和失败保留，不按记录启动大Java。

新实现已正式编译28.588秒；首次57项检查中56通过。唯一失败是原发布分配用例把整段预算按单次规范解析P的比例计算，P因本优化降低，预算收缩到小于未改变的身份编码及其他必要工作。订正测试口径而不修改生产门：独立测量原身份编码E，使用E＋2.75P＋128KiB作为预算，同时实跑“真实验证＋额外两次完整解析”的三次解析反例，必须超过同一个预算；真实一次验证必须低于它。该对照已通过，保留首次失败及最初三次重复解析的历史RED，不把模拟额外工作声称为历史二进制回归。最后同组57项均通过，独立窄审阅未发现未解决阻断；第15次该旧候选通过过准备门；因后续候选变化，最终成绩采用第25次，不能转用旧JAR结果。

### 分配采样与GC不能代替正常性能门

标准JFR的分配采样只覆盖实际保存的时间窗口；有界录制可能丢弃较早事件。按事件的首末时间和采样权重分析，不把此前“后段附加录制”的说明套到新的启动录制。末段测试专用GC必须有已完成集合的证据，关键准备/材料/目录拥有者仍保持可达。`-all`直方图包括不可达对象，只能称为请求GC后的全对象快照；它不能独立证明每个类的真实保留归属。任何回收后heap值、诊断墙钟和诊断RSS都不满足正式配对性能门。

### 旧LOCAL大清单与正常恢复的不同边界

[续接实施](../../reviews/frozen-source-continuation-remediation-implementation-20261109.md)先后在Runtime旧前置冻结恢复、Canonical旧LOCAL清单整树核验遇到4GiB堆OOM。旧LOCAL清单为649,926,632B，结果JSONL为69,872,311B；它们是需认证的历史前置，不是43份模型上下文。

用户已分别批准Core／PublicationSupport的旧载体流式核验，实际完整控制指纹及43项准备通过：224.205秒、RSS5,195,259,904B、4GiB堆。普通空B的Reader／Publisher也另经授权补齐并通过隔离正式发布和新JVM。这些当前结果替代“两个旧读取点尚未获准／尚未通过”的旧描述，失败日志继续保留。

当前仍开放的是正常saved-only恢复的大冻结读取接线、真实悬置收口及完整预算，不是上述两个旧LOCAL读取点再次未修好。后继复用已有类型化流式载体、完整规范字节比较及来源／资源／请求校验；不修改旧摘要、不换名旧件、不降低认证，不以当前补写文档关闭未实跑门。完整接点、输入输出和反例由[续接详细设计](continuation-preparation-and-recovery.md)统一拥有。

## 十一、必须保持与明确不做

- 四条修复、三对采用、七条组成事实、全部原答与来源原件、失败和额度历史不改。
- 不按名称、共表、外键或画图位置认定同一性与父归属，不预设库存归仓库。
- 不做源码语义摘要，不砍异常/工具/事务/租户等整类实现，不改变L/R/C/B的业务职责，不新增模型导航或无限纠正。
- 不删除旧发布或冻结配置，不把新投影当旧原答的精确身份；旧Reader按旧规则严格读取。
- 最大上下文和RSS结论只覆盖已实测对象。123项未启动没有完整实际请求，尚不能断言新表示让407项全部低于容量。
- 七步前置及7.5历史读取已有有限正式回执，见父计划对应验证记录；不扩大为本节新增旧LOCAL读取门已经通过。原真实识别未恢复，未验证目标不构成生产效果承诺。
