# 原生全清单容量与内存设计

当前：新339入口材料有2621份同源正文，原6GB堆构造324094096B任务图、空选区正式运输和重开已通过；原740个L/C请求满足原版本容量门。**程序图不是模型输入。** 当前完整五入口有限批次34/34 LOCAL取得完整回答，最大实际输入0.518187MB；持有全部真实结果时曾在checkpoint生产者及后续读取端OOM（EO-F06）；固定合同修正已通过27项直接检查，原6GB保存34结果499.627秒成功，正常新进程CATALOG start-v3在491.428秒成功。原失败保留，CATALOG结果保存仍待核实。新提示资源版本740容量零Provider刷新已完成：740准备成功、0阻断，最大L518187B／C422839B（完整输入含Schema），耗时650.472秒；R/B完整容量仍须真实前置，不用旧最大代替。详见[正式验证](formal-implementation-verification-20261019.md)。

## 1. 数据放在哪里、谁消费

| 数据 | 实际消费者 | 当前范围 |
| --- | --- | --- |
| 原技术索引、完整来源图及组织回执 | Planner选材、Reader同源补齐、引用及归属校验 | 程序侧；不逐任务复制整库，不整体发模型 |
| 全局bodyStore | Projector建立单任务相关源码闭包 | 新2621正文、2406939B去重原文 |
| 全库模型材料池 | Planner按用途、来源选择和计算建立配方 | 新6350667B，不是单次请求 |
| UseTaskManifest | 调度、依赖、精确复用、checkpoint和准入 | 新324094096B，401L／1003R／339C／571B，共2314节点 |
| 单任务模型请求 | 实际Provider | 完整相关源码＋必要导航／真实前置＋共同/当前任务/输出提示＋Schema |
| 单任务私有proof／receipt | Validator、journal、publisher及来源展开 | 只投影可达来源，绑定全库摘要；不递归带prepared packet入模 |

339入口与944技术候选对是规划范围，2314节点不是实际调用数。R/B只有真实合法前置齐备才能装配并计实际完整大小。没有前置时标NOT_PREPARED_MISSING_ACTUAL_PRIORS，不用中性或人工编造结果替代。

## 2. 模型和程序限额分开

模型完整可见输入必须**严格低于1000000B**，同时满足配置限额及Provider入口字符门。完整量为实际presented prompt加单独Schema，不能只计源码。超限在Provider前阻断，不截断、不摘要、不扩大模型窗口、不换模型。

程序产物单文件门384000000B、总publication门1000000000B，保持既有存储校验。这是容纳已实测程序图的有限调整，不能推导其他仓库一定可容纳，也不能用于提高模型窗口。

本批真实采购输入（MB=1000000B）：请购L0.419325、订单L0.515628、入库L0.516690、C0.422085。它们包含补齐SQL后的源码、提示及Schema，但使用紧邻上下文说明修正前的冻结提示；容量新测使用修正后的资源，不混用指纹。全系统上限须以全L/C当前报告为准，不能从四样本或旧0.405269MB推断。

## 3. 程序侧元数据只绑定一次

OntologyUseMaterials保存完整source map与organization receipt并各计算一次canonical SHA及严格旧materialFingerprint。防御复制getter保留给真实导出／审阅；准备每任务时不复制全局originalEntries，也不再逐任务重新序列化整张manifest。

每任务proof仅含可达entry／unit／use／selection／body的alias、origin、locator、投影、字面导航、unsupported、写证明及诊断。R/B另附当前目录和binding反查。九字段ontology-use-task-receipt-v1绑定全库source-map与organization-receipt摘要，不能将短回执的大小称为完整原回执大小。

ontology-use-request-fingerprint-v2绑定完整manifest canonical SHA、实际task/recipe/input、task proof／receipt、完整真实前置、提示、Schema、profile、execution identity及presented prompt。任一真实输入漂移必须改指纹或预调用拒绝；语义上“差不多”不作为精确复用。

## 4. Manifest构造和输出的内存修正

**实际缺陷：** 补SQL后新全图在原6GB堆UseTaskManifest构造器第二次canonical编码处OOM。旧实现先建unsigned全图副本，再用整图StringBuilder→String→UTF8→ImmutableBytes重复计算两个摘要。先前私有核心入口还曾同时保留读回图和重建图；已改为单次正式Planner图与冻结文件流式SHA对比。

**有限修正：** 只改UseTaskManifest，不重写共享CanonicalJsonCodec、ImmutableBytes或另一套序列化框架。

1. typed输入仍冻结、排序和验证；任务及配方不可变。Counts只从该冻结集合推导一次。
2. private writer按原codec的UTF8字节序写固定ASCII根字段；每个实际数据值、task和expansion仍由原codec编码，保留数组顺序及全部字段。
3. unsigned／signed各用DigestOutputStream(null sink)求SHA；signed pass同时以long累计准确字节数，检查可分配int界限，不生成两份完整JSON树或String。
4. canonicalJson复用同一writer，按已知长度分配准确ByteArrayOutputStream，核对count及capacity，最终一次ImmutableBytes防御复制；不缓存第二份全图字节。
5. public toJson仍返回完整防御树，供既有消费者使用。没有将清单改成子图，没有改变覆盖分母、v1字段、任务ID或指纹。

直接测试用旧CODEC.encodeCanonical(manifest.toJson())独立比对最终字节、unsigned和signed摘要，覆盖Unicode、控制字符、数值及四kind／expansion。128×65536字符的子进程夹具96MB没有复现，不称RED；64MB准确构造器OOM，修正后通过。相关84项通过；独立只读审阅无确认Important/Critical。真实新图原6GB构造127.970秒成功，不以小夹具代替原生复测。

## 5. 严格重开与持久顺序不放宽

raw路径只严格解析一次，再按typed封闭字段、图、派生计数和integrity校验；完整原transport SHA必须等于缓存canonical SHA，拒绝空白、额外字段及顺序漂移。已canonical解码的ObjectNode走同一逻辑，不先整图再编码为raw。

ObjectNode没有原transport SHA，因此在typed构造前要求持久tasks.taskRef、每task的entryIds／useRefs／dependencyTaskRefs、expansion.oldTaskRef及taskRefs严格升序且唯一。空数组合法；recipe中的语义数组不参与该排序。不能先归一化坏输入，再用归一化摘要假称原数据有效。

已不可变的同进程manifest可共享；不在准备、执行和checkpoint边界反复canonical重开。原raw严格门、完整transport摘要、旧v1读取及v6精确分派保持，旧对象不自动升级。

## 6. 原材料保真和依赖完整分别验

新2621正文均按冻结源及投影保留区间核对，116035原登记行守恒，零失败／未验证。340Gap保持PARTIAL_INDEX。原保真通过并未发现缺SQL，故不能用保真代替依赖闭包检查。

已有精确Mapper接口／方法／statement／resource绑定可补没有方法体的声明及对应XML；声明保持hasBody=false，词法关联保持候选，不因恢复正文升级成运行已确认。已提供的方法声明也参与补齐。XML资源只取选中statement及已登记依赖的传递闭包，不复制全局所有XML。

核心C实际已核三目标SQL、resultMap和完整状态Java。整单oper数量与来源明细basic数量分别存在，不再以“源码缺失”解释本批计算遗漏。未来无法准确补齐必需源仍MISSING_REQUIRED_SOURCE预调用阻断。

## 7. 新容量和正式运输验收

### 7.1 已暴露的存储重复编码与限定修正设计

原生v2发布在首次install校验整图parseCanonical处6GB OOM；移除Publisher无用临时树引用后，v3越过首次校验并写暂存文件，但在verifyStagedPublication重开同一产物时再次OOM。两失败保持。下述有限修正实施后，v4同6GB完整保存及独立进程Reader均成功。

修正只针对artifactType=FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST且schema=ontology-use-task-manifest-v1的STANDALONE_JSON校验分支；其他产物和共享CanonicalJsonCodec不改。复用现有strict parser检查UTF8、BOM、重复key及尾随token，再按现有UTF8_ORDER排序根字段。根键、普通值及tasks各元素均由原codec编码，仅用固定JSON标点拼接，与原始字节逐段比较至末尾。保留原数组顺序、转义、数值与空白拒绝，不凭SHA相等替代逐字节规范性检查。

已证canonical的原始字节中记录根artifactId字段准确区间，去掉该字段及一个相邻逗号，以原domain/schema/type长度框架和去ID长度、前后原始字节更新SHA。等价于原deepCopy删除artifactId再整图encode的公式，不复制整树或重造字符串。schema/type/ID匹配、文件/模块地址、policy、摘要和inventory等现有门保持；安装及暂存重开共用这一入口。该优化不做新的业务语义验证，不放开任何bad ID或非canonical输入。

验证包含旧codec小图字节及ID独立对照、合法的首／中位置及非canonical末位置拒绝、Unicode/控制字符、非规范字段序/空白/转义/数值、重复key/尾随token、ID篡改、其他schema原路径，以及原324094096B同6GB完整发布和新进程Reader。真实v3为内存RED；新契约反例即便旧实现也通过，不能伪称新增RED。最新相关21项全部通过；原生v4保存74.754秒、新进程读取70.747秒通过。不扩大堆、不删除信任检查，不实现通用解析或编码框架。

每任务报告原文、正文JSON转义包装、组织信息、提示、Schema、真实前置、完整输入、回答、入口字符及耗时；组织差值不能全部叫诊断噪音。不同冻结版本重测，不沿用旧上限。

当前资源版本401L／339C实际Factory请求全部准备成功，零阻断／零Provider，外层650.472秒。完整输入L最小44144B／最大518187B、C最小16377B／最大422839B；最大入口UTF16为456386／368650，均满足当前门。旧v1容量及511.302秒收据保留原范围。1003R／571B缺合格真实前置，不报完整实际值。新324094096B图的实际Publisher／新进程Reader通过原生v4收据验证，不由小型测试外推。

Publisher将manifest.toJson()内联至原standalonePayload末参数，移除跨modules.install的临时树局部，只是缩短生命周期的有限修正；v3再次OOM已证明它本身不足以解决整图重编码。最终通过依赖本节的定向store校验，不能把成功全部归于JVM局部变量释放。v1仅未创建必需的空private-store目录，属于探针配置准备错误，和v2/v3真实OOM分别保留。

空选区运输必须明确selectedTasks=0、publishedOutcomes=0、Provider=0、requiredScopeComplete=false、CANDIDATE_UNREVIEWED。它只证明存储／读取，不伪造业务成果。正式CLI的start只准备QUEUED；不执行旧诊断队列，不将QUEUED称业务成功。

### 7.2 正式CLI冻结配置的重复编码修正

新材料实际CLI start-v4补齐Node配置后，在原6GB堆232.098秒因OOM退出，尚无Provider调用。准确栈为writeFrozen→referenceFor→CanonicalJsonCodec.encodeCanonical：writeFrozen已经完成一次规范编码，却再将同一frozen树完整编码以求引用SHA。它不同于前述正式产物store的内存缺陷；不能由store通过推断CLI也通过。

首次最小修正复用一份byte[]求SHA及写入，去掉referenceFor第二次编码；相关16项通过，但v5原6GB在223.823秒又于第一次writeFrozen编码OOM。它证明只减少编码次数不足，整图StringBuilder峰值本身也必须移除；两个真实RED均保留，不声称小测试已证明大图通过。

最终限定适配只覆盖私有model-job-execution-config-v8的根、useExecution、useManifest及其tasks数组边界。根字段按原UTF8字节序；键、普通值及每个task完整值均由现有CanonicalJsonCodec编码，固定JSON标点连接，不解释源码、不重新实现转义／数值规则。两次小分片遍历先计准确长度、再写准确buffer，得到与旧codec完全相同的字节。保留已实现的一份byte[]用于原SHA引用、写入和竞争比较。

同一有限writer服务referenceFor流式SHA和v8同值的逐字节比较，防止executeStep再次整图编码。v8重开仍用原strict parser验证UTF8／BOM／重复key／尾随token，再以分片writer逐字节比对全部原transport直至末尾；随后原validateFrozenV8与UseTaskManifest.reopen保持。不是只验SHA，不忽略空白／字段序／转义／数值，不归一化坏数组后接受。非v8和其他产物仍走原codec完整路径；不改共享codec、public API、schema、信任门或堆。

测试使用旧codec独立对照字节及ID，覆盖真实冻结配置、Unicode／控制字符／数值、内容比较和非canonical反例；原CLI16项继续覆盖正式入口、四kind及新进程漂移。新反例只用于不变量，不以缺少新私有helper的NoSuchMethodException冒充业务RED；实际v4/v5为性能RED。最终用同新339材料、原6GB证明正式start及新进程v8读取／预调用漂移阻断；未达到者单列，不由store通过推断CLI通过。

当前有限适配已实施并通过原生验证：新4项不变量和原CLI16项共20/20通过，独立只读审阅无确认Important/Critical。原6GB实际start-v6在227.802秒成功进入QUEUED；私有v8配置324143463B、SHA为fc5da0ba2d52e9cecef94f777ebc382d5e17aed65446fbf9b4cbc6a0b99dc2b4。内嵌324094096B清单与既定图逐字节一致，原材料指纹一致。独立新Java进程完成strict重开后，在147.536秒准确拒绝locator目录声明漂移，没有进入modelConfiguration；原7登记及2878B内容保持。0.669秒inspect确认运行仍QUEUED。全部零Provider，不是业务识别成功或授权执行该队列。

### 7.3 完整真实结果的checkpoint封装与重开

空选区运输没有覆盖持有34份完整请求和原答时的内存峰值。真实SINGLE已完成34个Provider调用后，`standalonePayload`仍调用通用`standaloneEnvelope`，先复制完整任务图，再由通用codec建立完整StringBuilder、String、UTF8和不可变字节副本，在原6GB堆OOM。不是模型收到6GB证据；全库去重原文为2406939B，材料池JSON为6350667B，跨配方重复嵌入后的程序图为324094096B。

生产者修正仅适用于精确artifact type与`ontology-use-task-manifest-v1`：按原UTF8根字段顺序分片，tasks逐项调用原codec；原domain／schema／type／完整payload四帧及8字节长度哈希保持。先计准确长度再写最终buffer，保留ImmutableBytes防御复制。其他schema、公共方法和通用codec不变。独立规范字节／ID及96MB子进程准确RED后，25项直接检查GREEN。同批34答只读重核再保存，在原6GB下499.627秒成功；102份started/raw/outcome摘要完全不变，零Provider。一次性恢复入口是本次验证辅助，不新增产品恢复API或复用规则。

随后正常CATALOG start在读取同一checkpoint时又暴露`standaloneDocument`通用`parseCanonical`整图再编码峰值，原6GB在418.257秒OOM。读取端对同一精确type/schema复用现有strict parser，返回后才取得原始字节副本；用已有根字段／单task writer与完整原transport逐字节比较并检查末尾，不生成第二份完整重编码输出。UTF8、BOM、重复key、尾随token、metadata、artifactId及domain校验保持，其他产物继续原路径；不能只验SHA或先归一化再接受。

160MB读取子进程准确RED后，包含前述producer测试的27项直接检查GREEN（不是25＋27项唯一测试）；正常新进程、原6GB的CATALOG start-v3在491.428秒成功QUEUED。只读独立审阅未发现Important/Critical。此证明本批实际checkpoint保存及正常读取，不证明本体语义通过，也不等于后续CATALOG结果保存已核实。原OOM、无效的192MB校准和首次恢复guard失败均保留，不冒充准确RED或模型调用失败。

### 7.4 同进程一次核验与不可变结果传递（EO-F06c）

实际execute-v2在643.900秒、Provider0时于运行器第二次读取首轮checkpoint的strict UTF8 decoder处OOM。正常start-v4此前已在396.804秒通过，不能由启动成功推断实际执行不会重复加载。当前代码在prepareFoundation核验后丢弃结果，prepareV8再次读取并另外生成同图，执行器又读取；firstExecutionBinding另外核验原首轮冻结配置。Prepared与FrozenConfiguration的私有JSON副本及捕获整个Prepared的回调延长了大树存活时间。

本次输入仍为准确firstCheckpoint reference、冻结sourceBasis、当前材料和私有v8配置。限定处理如下：

1. prepareFoundation保留第一次磁盘重开并核验后的OntologyUseCheckpoint，不再丢弃；同一视图保留已核验的小型ModuleReceipt及AnalysisStepReceipt，供Publisher建立upstream引用。不得保留包含巨大payload字节的ReopenedModulePublication。旧v6路径及已有七参数checkpoint构造保持兼容；无收据的旧内部调用仍按原路径重开。
2. prepareV8仍准备当前完整材料，核对source、basis、evidence reference、old manifest及material fingerprint。原冻结profile相同则共享已核验manifest；profile不同时仅用现有Planner作一次精确比对，完全一致才共享旧manifest，否则预调用拒绝。不得同时持有两份相同typed图作为执行输入。
3. 原firstExecutionBinding仍完整核验首轮冻结配置，profile／output controls与checkpoint一致；Prompt、Schema、launcher、当前冻结配置的既有核对保留，不以当前模型设置代替首轮设置。
4. 在私有OntologyUseExecutionContext中传同一已核验checkpoint，实际执行器再核对它与持久请求的准确ref、basis、evidence、manifest及选择后消费。没有该视图的既有直接调用路径仍从磁盘读取；不能接收未经绑定的任意对象作为绕过门。
5. 配置执行回调仅捕获所需的corpus、context和controls；在正式执行前结束巨大冻结JSON的准备／比较作用域，避免只为访问小字段而持有整个Prepared。公共防御访问及外部重开门不因减内存而放宽。
6. 同一不可变manifest实例的相等判断直接成立，不在Publisher为它创建两份toJson树再编码；不同实例保持原精确比较路径。ArtifactReader对已严格重开且校验过的typed manifest使用其既有canonicalSha256，避免仅为求SHA重复输出整图。此复用不替代原始transport的逐字节规范性检查，也不另建哈希或缓存框架。

收据绑定分别核对各自的地址、receipt ID及root；首轮收据继续匹配既有Step06 controls。Step05与Step06采用不同producer、profile、Schema、prompt及policy，实际两份收据的controls不同；不能新增“两个阶段controls必须相同”的门。Step05的准确引用和原有存储边界核验保持，不把不同阶段的配置强行视为同一份。

展示消费边界同样遵守一次核验原则。真实六项CLI读取的前五项通过，来源读取第六项却在`OntologyUseCatalogConsumer.consolidate`用`sameCanonical(first.manifest().toJson(), manifest.toJson())`比较同一对象时6GB OOM（85.835秒，零Provider）。这是准确原生RED，说明前五次成功不能证明该重复编码安全。该消费点先判断immutable manifest实例相同；同一实例不序列化，不同实例保留原逐字节canonical比较与拒绝。仅此类型比较增加同实例路径，不改通用sameCanonical、外部严格重开、引用、准入、源码或请求。不同实例相等与不等的行为已由直接检查保持；最终77项相关检查全部通过，source一致性v7核对653摘要零漂移。原6GB六项正常新进程读取全部通过，SOURCE_MAP用时72.789秒；原85.835秒OOM与旧五项先通过的收据均保留，不由一次通过推断全仓内存上限。

输出仍是同一请求、同一首轮原答、同一四kind合同和后续正式产物；无公共Agent、wire、配置版本、prompt、Schema或源码变更。没有全局缓存、另一套Reader、解析器、自动恢复或新增识别调用。旧OOM RUNNING及旧FAILED运行保留，新正常run继续原有限范围。

验收使用已有真实配置夹具、scripted Provider和转发CanonicalModuleStore证明准确读取次数RED：旧准备阶段实测2次，目标全程1次；不以缺新API的编译失败冒充RED。首次实现后75项中74通过，末端读取次数仍为2：Publisher另为收据调用模块reopen，因此沿用首次真实核验的小收据。最终`same-process-checkpoint-reuse-green-v3`的75项直接检查全部通过，准备、执行到发布全程1次，源码零漂移；独立已授权Luna/Fast审阅未发现Important/Critical。漂移零Provider拒绝、实发字节和原存储／CLI检查保持。原6GB正常start-v5已在297.718秒成功，execute-v3在733.355秒完成2C调用及63项前置阻断并保存；最终六项新进程查询全部通过（0.749／70.492／70.914／69.190／68.565／72.789秒），三套图定义可读、准入WITHHELD；当前最新77项直接检查含前述75项，不相加。原OOM与失败保持，不由此扩大为全仓真实业务或全量内存上限证明。

## 8. 仍开放的负担

全局bodyStore去重了实际正文，但manifest-v1各任务sourceSet仍重复内嵌正文、sourceUnits及necessaryLinks。当前仅消除复制和序列化峰值，**未实现任务配方改共享引用的版本迁移**。这属于程序存储与性能待办，不能称模型收到324MB，也不能声称已彻底轻量化。

后继scoped实测冻结文件325,415,340字节，其中`task.recipe.sourceSet`规范字节316,020,893（97.11%）；这是文件字节分解，不是可直接节省的堆。原五入口CATALOG排队的485.86秒线程快照显示`frozenV8Document`调用公开`UseTaskManifest.toJson`时，`Task.toJson`对每份可变recipe作防御性`deepCopy`。公开返回值不能别名指向内部配方，故不能直接删该拷贝；快照也没有证明同次start第二次读取来源。随后冻结树写入做容量计数与规范字节写入两次遍历，改用增长缓冲可能抬高峰值，改流式持久化会触及冻结原件校验。EO-F06c已消除预检重复摘要，但整体提速尚无同条件实测证明。后续候选限私有frozen writer直接流式编码已持有配方，公开`toJson`语义保持；须直接证明规范字节及artifact身份一致、fresh Reader与篡改拒绝不变、受控RSS确有收益。当前真实运行不改此路径。

另一处实测重复在同一CATALOG execute内：预检已持有经冻结对账的不可变`UseTaskManifest`，`authenticateScopedLocals`却通过正式LOCAL发布物的`reopenScopedLocal`再次构造同SHA全图。739.06秒采样位于后者`UseTaskManifest.reopenDecoded→validateGraph`；同类路径私有只读重开72.705秒成功，先件34/34及身份条件均通过。此证据只定位物化调用及只读耗时，不将失败总时长归因于它，也不推称省掉Store读取或固定堆量。`VerifiedCanonicalPayload`的外层完整性并不替代内嵌`nativeManifestV1`与已核manifest的准确字节绑定；现无可直接复用的流式内嵌摘要接口。未来若为同进程增私有复用重载，仍需证明规范字节／内嵌图摘要、错误声明与自洽重签换图拒绝、旧fresh Reader及受控RSS／时间；目前保留完整Reader，不把性能候选并入本轮来源修复。

C的51查询／44方法是技术阅读候选，不等于95项业务计算。全量导航必要性、阅读义务精度及语义无关材料减量继续逐项核对；不按工具／异常／缓存／框架整类删除可能的业务规则。新的必要正文与压缩收益分别计量，不为减量新建解析器或业务分类框架。

## 9. 历史收据及准确边界

旧2425正文、2254420B原文、5706778B材料池、277900614B图及740请求全量实测均保留原文件。旧图正文数组197624910B（71.1%）、sourceUnits42351449B、necessaryLinks29340172B，其余8584083B；此分解不是新324MB图的实测分解。

旧图的401L／339C最大输入曾从0.527236／0.440275MB经Schema表示修正成为0.422182／0.314073MB；补SQL及提示修正后必须重新测，不能把旧最大当当前系统上限。旧图正式空选区保存62.366秒、新进程重开68.206秒；旧实际CLI准备205.605秒／新进程漂移拒绝127.152秒的证据仍有效于其原冻结版本。

旧技术manifest当前Reader相比历史只增加entryDirectory／frontendCoverage及其完整性摘要，源码没有更换，原五入口两对仍存在。旧SHA149bad2d…，当前技术SHA649725c9…；新用途图SHA579e0472…绑定补齐后材料。完整摘要、字段对照及旧失败均保留workspace，不强填旧摘要。

所有真实数值与当前门状态由[正式交付报告](formal-implementation-verification-20261019.md)及workspace准确收据拥有。不同工作单元108／84／45检查有重复，不能相加冒充唯一测试总数；未运行全仓套件、客户构建或数据库。
