# 正式实施验证与交付范围

交付结论：**P00—P13的14项已执行并交付本次有限范围；完整业务语义未通过。** 范围为原五入口／两指定包对，不启动全仓模型运行。34L与2C共有36份完整原答，结构合法36、整份合同0通过；30R与33B在Provider前阻断，正式准入WITHHELD。没有修改原答、补造前置、重试失败模型或增加识别轮次。

原6GB正常start-v5在297.718秒成功，execute-v3在733.355秒FINISHED并保存全部65个后续节点的处置。末端Consumer重复比较同一manifest的OOM已作有限修正，77项直接检查全部通过；六项正常新进程查询全部通过，653项源码与资源摘要零漂移。executionComplete=true只表示包括阻断在内的任务处置完毕，contractComplete=false、requiredScopeComplete=false。旧OOM/RUNNING、FAILED和原答保留。

当前全401L／339C完整请求最大分别为0.518187MB、0.422839MB；R/B缺合法真实前置，未装配完整请求，不报告假实测。2621正文保真、116035登记守恒与340技术Gap分别记录。138项预期已逐项登记，不等于138项通过；17项历史有限关闭不扩大、8项原开放义务保持。工程、证据、任务角色、模型语义、隔离及准入分别判定。

## 1. 固定范围及来源

正式路径：既有技术索引与冻结Reader → 原材料守恒及用途投影 → 调用前补齐源码 → L → R/C → B → 校验 → canonical保存、重开、artifact及同结构三图。公共Agent五方法、八步骤、默认Activity／Process、request-v7／output-v11／用户config-v5保持；私有配置v8及四kind use-v1严格分派，不自动升级旧结果。

冻结源码commit为 `8c30ce7861570458920175e200bb2a6442713580`，快照为 `528e8d2811372396dab1954c02855c9cad0d958f4a16de5e12456de374cdd60f`。不运行客户构建、应用或数据库，不重跑JDT、前端发现、SQL分析，不新建解析框架。所有旧请求、原答、失败、配置及历史实验保留。

业务模型为同一已登录ChatGPT Pro Provider、gpt-5.6-luna／low、并发1，无API key或API fallback。启动器请求Fast；服务端未回报实际档位，不声称确认1.5倍墙钟速度。开发调用分别使用已批准的Sol／Terra／Luna角色，与业务调用分开计量。

## 2. 已确认并修复的工程缺陷

| 缺陷 | 根因及修正 | 已有证据和边界 |
| --- | --- | --- |
| LOCAL无回答并报max_output_tokens | 生成器发出uniqueItems:true，出站白名单错误放行。删除发送关键字；parse/reopen仍用集合拒绝重复readUseRefs | 单关键字小型／scope／完整LOCAL对照成功；不猜服务内部为何使用这个错误名 |
| 完整B Schema无回答 | 65个修订分支反复携带相同约束。按除targetPriorRef外完全相等的分支分13组，目标为原精确typed引用的并集 | 实际B生成器97282→75554B，同Pro实发成功；12组1562有限实例判定一致，分配律依据另存。保留owner、action、完整replacement及实体不可覆盖限制 |
| 状态方法依赖SQL未补齐 | Hydrator的hasBody过滤排除了已有精确Mapper绑定的接口声明；原已提供声明也未补持久化依赖 | 复用已保存接口／statement／resource绑定，仅补选中XML及声明依赖闭包；无方法体和调用候选状态保持，不把索引升级成真实执行 |
| 新全图6GB OOM | 构造器对整图建立unsigned树并重复canonical StringBuilder／字节副本 | manifest-v1按固定根字段顺序分片编码、数据仍用原codec；流式求两个SHA，精确缓冲输出。公共API、字节、指纹和严格重开保持，未增堆 |
| 新图正式保存6GB OOM | Publisher临时树跨安装持有，store在首次验证及暂存重开时整图canonical重编码 | 缩短临时树生命周期；仅manifest-v1的私有store分支复用strict parser及原codec，逐片比较原始字节并按原公式求ID。实际6GB发布、新进程读取通过，其他产物仍走原路径 |
| 正式CLI冻结配置6GB OOM | 第二次及第一次整图编码都暴露大StringBuilder峰值，去重复次数本身不足 | 仅v8固定边界分片，原codec编码每值；字节、SHA、相等比较及strict重开共用。20直接检查通过，原6GB实际start227.802秒成功、新进程strict读取后预调用漂移拒绝147.536秒通过 |
| 完整首轮checkpoint envelope 6GB OOM（EO-F06） | 34份LOCAL完整原答后的正式`publishUses`仍经`standalonePayload`进入通用envelope，整图deep copy与`CanonicalJsonCodec`整值StringBuilder重现峰值；producer修复后，正常CATALOG读取端仍由通用`parseCanonical`复制并整图再编码而在418.257秒OOM | 仅精确`FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST`／`ontology-use-task-manifest-v1`分支按根字段和单task编码，流式复用原四帧artifactId哈希并精确缓冲最终不可变字节；读取端同一精确分支先保留既有严格JSON检查，再在其返回后复制原始字节，并以同一writer逐字节比较及结束检查，不创建完整重编码输出或采用SHA捷径。不改通用envelope、其他读取路径、schema、validator、结果、manifest ID或生命周期。producer的25项直接检查GREEN（受限堆／规范字节及ID／持久化／新旧store／正式入口），源零漂移；原6GB真实保存恢复499.627秒通过。读取端160MB准确RED后，包含原producer检查的27项直接检查GREEN；原6GB正常新进程CATALOG start-v3在491.428秒成功QUEUED，零Provider。34/34原答、原保存失败和740容量刷新事实保持 |
| 引用上下文说明不足 | 校验要求context紧邻quote，但实际提示只写“必要消歧上下文” | 明确原样复制、缩进换行、引文外紧邻、唯一匹配可空；不修改原答、不忽略坏证据，也不声称该说明已使业务回答通过 |

实际中性定位共30次Provider调用：22成功、8失败；仅证明Schema运输。两个Schema缺陷修正后的正式L、R两变体、C、B均通过实际运输。原核心4次和完整继续批次34次LOCAL分别均取得完整回答，没有复现原max_output_tokens发送阻断。

## 3. 新材料与实际输入

同一正式Reader重开339入口，新2621/2621份正文与冻结源字节核对通过，116035条原登记守恒；零失败、零未验证。全库340技术Gap仍为PARTIAL_INDEX，保真不等于全部必要依赖均已确认。

| 实物 | 实际字节 | 范围 |
| --- | ---: | --- |
| 已选去重源码正文 | 2406939 | 全库材料池，不是一个模型请求 |
| 全库模型材料池JSON | 6350667 | 正文及组织信息，按任务再投影 |
| 新完整任务图 | 324094096 | 程序产物，不整体发模型 |

339入口、944技术候选对展开为401L／1003R／339C／571B，共2314计划节点。节点数不是调用数。新图canonical SHA为 `579e04721e0e85425c9588418ca7edecc7b5c6956860c79ca2689baa79ff04ba`；原6GB重建127.970秒成功。manifest-v1仍在任务配方间重复正文，程序侧共享正文迁移继续开放，不能声称已全部去重。

实际核心C有51查询、44方法候选。三条目标SQL确实进入最终请求：query-37原单SUM(oper_number)、query-50累计办理SUM(oper_number)、query-27来源明细SUM(basic_number)；resultMap及完整Java状态方法同时具备。候选数不是业务计算数；当前计算遗漏不能再归为这三条SQL未提供。

## 4. P12原定采购核心的真实终态

先冻结3L／2R／1C／2B共8任务及全部前置。零Provider准备137.960秒，实际执行578.335秒，包括再次准备／校验及4次模型服务耗时；服务耗时不能与总耗时重复相加。

| 任务 | 完整实际输入MB | 原答字节 | Provider耗时 | 终态 |
| --- | ---: | ---: | ---: | --- |
| 请购L | 0.419325 | 47721 | 74.272秒 | 有完整回答、Schema合法，合同未通过 |
| 订单L | 0.515628 | 63577 | 91.300秒 | 同上 |
| 入库L | 0.516690 | 50928 | 77.295秒 | 同上 |
| 共享C | 0.422085 | 135734 | 183.257秒 | 同上 |
| 两个R | 未装配 | 无 | 零调用 | 缺合格L定义，BLOCKED_BY_DEPENDENCY |
| 两个B | 未装配 | 无 | 零调用 | 缺合格L/R/C前置，BLOCKED_BY_DEPENDENCY |

MB=1000000B。完整输入是实际presented prompt加单独Schema，不能漏计Schema或将全局图当输入。四个实发input、Schema、presented prompt均与冻结请求逐字节／SHA一致；原始JSON回答与保存response一致。所有原答完整捕获，无人工改正。

**成立的部分：** 三个CURRENT分别输出请购单、采购订单、采购入库单的具体BUSINESS_ENTITY；没有合并成通用单据。它证明这一批回答区分了业务类型，不证明所有后续关系、量、规则和指标已贯穿具体端点。

**未通过的部分：** 3L的诊断分别22、33、14条；C128条。三条CURRENT实体记录均因证据错误隔离，不能作为正式关系前置。订单33条为31引文不匹配＋2条件缺证据；C128条为110引文不匹配＋18条件缺证据。记录隔离数不等于独立业务错误数。

订单31条引文错误中26条正文唯一连续存在、但context不紧邻；另5条在指定source内找不到。C110条中86条为唯一引文的context错误，7条为多匹配上下文错误，17条引文不存在。发现提示说明不足后补齐出站说明，但没有重跑业务或把原答自动升级为新提示的成功回答。

C确实在文字中读出三个主要SQL口径，却将aggregation置UNKNOWN/null而把公式写入reason；query-27遗漏goToType的可选sub_type过滤。method-34完整状态、method-30单位换算、method-5保存场景的calls／transforms／branches均为空。入口调用未确认不能推导出方法正文不可解释。34个有效引用全部是algorithmCoverage的未验证记录，零有效Query／Call／Branch，不能说34项计算已通过。

因此，原核心批次的两个具体来源关系、两场景差额／比例、完整状态及阶段未完成正式验收；R/B未执行不等于模型否认关系存在。此为历史终态。用户随后授权的完整五入口／两包对继续范围由4.1记录；不自动补问／重试／换模型、不启动全339/944模型运行保持。

### 4.1 用户授权的完整有限继续批次

使用原五入口／两指定包对的新正式CLI批次，采购核心是其子集，不另重跑核心。SINGLE冻结选区73节点为34L／16R／2C／21B，实际只执行34L；CATALOG已按真实checkpoint及两指定包对冻结99节点：34L前置、30R、2C、33B。65个后续节点各按真实前置处置，不能称65次模型调用。全部阅读继续gpt-5.6-luna／low及同一Fast启动器，服务端实际tier未观测。

34/34均取得完整原答，34结构合法，整份合同0通过；raw与保存response、started指纹34/34一致。最大完整L输入518187B，最大原答72784B，没有再现Schema运输无回答／截断。624处引文、13处条件缺证据、4处引用路径、6处操作依赖诊断为逐位置计数，不能当647项独立业务错误。所有原答与失败日志保持。

本次U148入库保存回答把采购订单标为CURRENT，漏建采购入库单；原文中的固定入库类型、订单来源选择、回填／序列化及主表INSERT均实际提供。它是主体／来源角色错位，不能凭名字具体算防泛化成功。与之前正确回答的输入468713B及Schema42674B逐字节相同，提示仅多305B引文说明，不能据单次差异归因于删证据或职责变化。实体记录因引文错误被隔离，不能冒称是程序语义角色门拦出；部分依赖隔离传播缺口EO-F04另列。

采购40项、财务15项及统计15项的当前原答审阅分别保存在本批次独立观察JSON；它们区分原文提供、原答表达、有效／隔离及正式准入。上述LOCAL审阅时尚无后续结果；现2C已执行并提供部分有效技术计算支持，30R／33B调用前阻断，没有新关系／绑定原答。相关点仍记未确立，不改写成缺源码或模型已否认关系。原4次采购核心的旧结论仍仅代表旧批次。

正式checkpoint曾在持有完整34结果时6GB OOM；定向封装及读取修正后，同批零Provider保存499.627秒成功，102原日志不变。后续execute-v1因裸码UNRESOLVED_SOURCE_OWNER全局失败；execute-v2又因重复重开checkpoint而OOM，两次均Provider0。有限分类和同进程一次核验修正后，正常新run `6d2d486d…` 已在原6GB完成start-v5、execute-v3和保存，复用原34L。

| 后续类型 | 计划节点 | 实际调用／完整回答 | 调用前阻断 |
| --- | ---: | ---: | ---: |
| R | 30 | 0 | 30 |
| C | 2 | 2 | 0 |
| B | 33 | 0 | 33 |

R阻断为16处CONCRETE_CURRENT_ENTITY_REQUIRED、9处SOURCE_OBSERVATION_NOT_AVAILABLE、2处UNRESOLVED_SOURCE_OWNER、2处UNRESOLVED_USE_PAIR、1处NO_LITERAL_CANDIDATE。33个B均因实际依赖缺失阻断。它们没有模型回答，不能解释成模型否认业务关系；owner与候选未决也不能统称模型能力问题。正式coverage的selected=65、started=2、completed=2、blocked=63，plannedInManifest=1913为全图非L节点；首轮34份是跨阶段前置复用，不计为本阶段reused调度次数。

两份C输入分别422839B、228149B；原答分别144943B、83736B。started标记到原答落盘的本地文件时间差约185.133秒、109.739秒，包含启动，不是独立服务延迟。raw与保存response、started指纹均一致；第二份实际Provider临时Schema37344B与冻结Schema逐字节一致。采购C有156条有效目录记录、22条隔离；财务C为98／1，均未整份通过合同。

采购query-37、50、27的SUM(oper_number)、SUM(oper_number)、SUM(basic_number)已进入KNOWN字段并通过引用检查。无分批→已审核也正确写入有效分支；但缺项／足量／默认及零量条件未完整结构化，模型虽自称COMPLETE，程序仍记NOT_VERIFIED。method-30的1725字符完整正文已在实发输入，仍被模型以调用未确认为由漏读，不能再归因缺源码。可选goToType虽列参数，条件分支仍未完整表达。没有B结果，因此技术计算不能自动成为两个具体场景的基础量或派生指标。

最终用同一FINISHED运行、新Java进程及原6GB完成六项正常CLI读取，均退出0，Provider新增0：

| 读取 | 实际秒数 |
| --- | ---: |
| inspect | 0.749 |
| HTML | 70.492 |
| CATALOG | 70.914 |
| ADMISSION | 69.190 |
| COVERAGE | 68.565 |
| SOURCE_MAP | 72.789 |

原SOURCE_MAP读取在85.835秒OOM的日志保留。准确栈位于Consumer对同一immutable manifest先toJson再canonical比较；只增加同实例短路，不同实例的原精确比较不变。新增不变量检查保持严格重开等价与不同materialFingerprint拒绝，真实原生OOM作为性能RED，不把不变量测试冒充RED。修正未改源码材料、请求、Schema或原答。

HTML实际324074B，包含三套Mermaid定义；目录120520B、准入624B、覆盖10669B、来源映射1051428B（2个C结果记录）。这些是程序产物，不当模型上下文。仅移除CLI前导SLF4J日志，产物正文原字节及原日志均保存。状态CANDIDATE_UNREVIEWED／WITHHELD、正式准入记录0；三图源定义可读不等于交互SVG或正式业务图通过。

### 4.2 未决来源归属的局部隔离故障（EO-F07）

完整CATALOG execute-v1在850.802秒以UNRESOLVED_SOURCE_OWNER失败，新增Provider0；normal inspect为FAILED。该消息由Assembler的soleText在currentOwnerUseRefs非唯一时产生。当前99节点中两处SOURCE_SELECTION的owner数组为空；程序应只阻断相应R及真实依赖B。Discovery漏登记该有限局部码且只识别带冒号形式，导致整批失败并误报CONFIGURATION_INVALID；不是用户配置字段错、内存超限或模型识别失败。

真实Planner生成多owner用途的直接回归已准确RED：同一bare错误从Assembler逃出，未进入独立C。最小修正后41相关检查GREEN（14P08＋27存储／CLI，源漂移0），限定为有限清单和精确裸码／冒号匹配；共享来源、身份和配置错误仍停止执行。新正式run中两处UNRESOLVED_SOURCE_OWNER已局部阻断，两个独立C均完成，原全局中断缺陷在此有限范围通过。owner本身仍未解决，不虚构归属；原FAILED保留，不改原答、证据或模型合同，不新增补问。

## 5. 直接测试与合同保持

以下是不同工作单元各自的准确范围，包含重复测试，不能直接相加为唯一测试总数：

| 收据 | 通过范围 |
| --- | --- |
| verification/schema-and-mapper-final-v3-receipt.json | 108项Schema、Hydrator、旧合同、请求、P06/P07、P09、元数据和真实CLI Provider捕获 |
| verification/manifest-stream-green-v1-receipt.json | 84项manifest读取、Planner、元数据、P08/P09/P10及配置runtime；64MB子进程和旧codec独立字节／SHA对照 |
| verification/evidence-context-red-v1-receipt.json | 新实际出站说明测试1项准确RED |
| verification/evidence-context-green-v1-receipt.json | 27请求工厂＋16P06引用检查＋2实际CLI Provider捕获，共45项GREEN，零源漂移 |
| verification/publisher-lifetime-green-v1-receipt.json | 27请求＋5P09＋9元数据＋8严格读取＋2实际CLI捕获，共51项GREEN；只移除Publisher临时树引用，不能代替后续原生运输证明 |
| verification/manifest-store-contract-green-v2-receipt.json | 新canonical store合同3项（含多反例）、5P09、9元数据、2旧读取、2实际CLI捕获，共21项GREEN；零源码漂移 |
| verification/cli-frozen-bytes-green-v1-receipt.json | 6正式配置／身份、8用途runtime（含新进程与四kind贯通）、2实际Provider捕获，共16项GREEN；零源码漂移 |
| verification/cli-frozen-stream-green-v1-receipt.json | 新canonical oracle及严格拒绝4项＋原CLI16，共20项GREEN；源码零漂移，同6GB原生写入／新进程读取另有真实收据 |
| verification/same-process-checkpoint-reuse-green-v3-receipt.json | 当前CLI／runtime10＋配置6＋P08 14＋manifest store6＋P09 5＋旧store8＋目录22＋冻结配置4，共75项GREEN，源零漂移；准备到发布checkpoint读取次数1。此前准确RED及74／75失败收据保留 |
| verification/consumer-manifest-identity-green-v1-receipt.json | 同上8类直接检查更新为77项全部通过，其中目录24项含新增同实例／严格重开等价与不同materialFingerprint拒绝；真实SOURCE_MAP原6GB OOM为性能RED，新增不变量测试不冒称RED |

构造器低堆测试原96MB未复现，校准64MB后准确RED，旧收据保留；不把首个通过冒充RED。现有常规Maven入口受无关测试编译错误阻挡，使用Java17与独立编译输出运行准确选择；未跑全仓套件。实际577主类基线与当前19个明确主类叠加、33份相关测试及43份资源，不称本轮重新全编译577。current-source-consistency-v7.json按consumer-manifest-identity-green-v1编译收据和实际复制资源核对653条摘要，源码与资源均零漂移，v5／v6保持各自历史范围。提示明确变更使元数据夹具两项旧提示SHA失配，仅更新两项真实新SHA，其他断言不变。存储反例初次运行还暴露测试run(16)生成128位而非64位ID的夹具错误；只修夹具为固定64位后21项全过。两份失败收据保留，均不当生产故障。

独立只读审阅的唯一Important为复制全局无关XML，已用直接RED→依赖闭包过滤→GREEN修复；manifest分片最后审阅无确认Important/Critical。严格raw重开与ObjectNode数组顺序约束不变，旧v1／v6数据不自动迁移。

## 6. 全清单容量、正式保存与重开

当前资源版本全401L／339C实际Factory准备全部成功，零阻断、零Provider；外层650.472秒（Java640.740秒，不重复相加）。此前v1的510.424／511.302秒保留为历史。1003R／571B缺合格真实前置，不报完整实测值。旧材料740请求上限0.422182／0.314073MB及277.9MB图仅为历史。

| 类型 | 实测个数 | 最小完整MB | 最大完整MB | 平均完整MB（约） |
| --- | ---: | ---: | ---: | ---: |
| L | 401 | 0.044144 | 0.518187 | 0.113664 |
| C | 339 | 0.016377 | 0.422839 | 0.070360 |

最大L含332474B原文、103272B组织、5391B提示、42677B Schema及正文JSON／Provider包装；最大C的原文194617B、组织152682B和Schema43915B保持；当前C提示新增449B，完整上限从422390B变为422839B。最大入口UTF16分别456386／368650，均低于1048576门。私有source map最大933374B、短回执6558B是程序材料，不递归进入模型。提示说明新增305B，不将这个增量称为源码压缩收益。

最新提示说明是在4份业务原答之后修正；后续容量报告使用修正后的实际资源，不能将它与旧原答指纹混为一份冻结请求。正文／组织／提示／Schema／前置／完整输入分别计量，模型门仍严格小于1000000B并满足配置及Provider字符门；不截断、不摘要、不扩大窗口。

新324094096B图在原6GB堆正式Publisher保存成功，用时74.754秒，包含暂存重开验证；独立Java进程经正式Reader重开成功，用时70.747秒，全部2314任务及原SHA一致。最终含artifact封套payload为324094279B。此前首次及暂存验证的真实OOM原答保留，不以增加内存规避。

该实物明确为TRANSPORT_ONLY_NOT_BUSINESS：selectedTasks=0、publishedOutcomes=0、Provider=0、模型回答=0、requiredScopeComplete=false、CANDIDATE_UNREVIEWED。它证明完整图的正式保存／读取，不能当采购业务发布。旧277900614B运输及旧QUEUED诊断保持，不自动执行。

正式CLI另以同339入口、新材料、原6GB堆核验：start-v6用时227.802秒成功进入QUEUED。生成324143463B的私有v8配置，内嵌324094096B清单与既定图逐字节相同，材料指纹相同；整份配置SHA与引用／文件名一致。私有启动命令先前缺journal目录及Node环境是核验准备遗漏，和随后实际v4／v5 OOM分别保存；不把准备错误当生产缺陷。

独立Java进程读取此真实v8配置，并只改变前端来源目录声明，原2878B／7条登记内容保持。147.536秒后在frontendLocator准确拒绝漂移；此前已完成reopenFrozen的文件SHA、strict解析、逐字节规范性及完整UseTaskManifest验证，没有进入modelConfiguration、没有OOM或Provider调用。随后inspect为0.669秒，运行仍QUEUED。该预期拒绝是安全门通过，不能把退出2记为本体识别失败。它不证明有真实回答的原生两轮业务已成功执行。

## 7. 验收与交付边界

全仓模型识别尚未启动。当前并发1、Luna/low、申请Fast，按全部2314节点都有合法前置且各调用一次估算：401L按34个有限样本平均77.650秒约8.65小时，339C按2个样本平均147.436秒约13.88小时；1003R暂按60—120秒约17—33小时，571B暂按120—240秒约19—38小时。含程序与排队余量规划60—100小时。R/B为假设、L/C样本有选择偏差；时间是本地开始标记到原答落盘间隔，非纯服务延迟。阻断会更快结束但不等于完成识别；Fast已用于样本，不能再除以1.5。完整估计及条件在`semantic-continuation-v1/full-corpus-duration-estimate-v1.json`，该估计不授权全量或保证语义正确。

原70语义、13层合同、30历史回归、25新增反例共138项，已由`semantic-continuation-v1/acceptance-observation-final-v1.json`按原ID逐项登记。原`acceptance-evidence-map-v6.json`及`acceptance-observation-draft-v1.json`保持历史范围，不作为当前未运行状态。新报告分别保留源码支持、原答观察、当前2C后续、30R／33B阻断、程序隔离和准入；没有当前C逐项复核依据的标准明确标为未建立，不能把旧快照的待执行当当前事实。LOCAL快照点观测为8处原答支持、27部分、5失败、30未确立；它们不是正式通过数。最新C对15个采购标准另有后续说明，正式语义通过仍为0。77项相关程序测试及653摘要一致性只作工程证据，不折算成138项业务通过。

17项既有有限关闭不扩大；backlog12／15／16／17／18／21／22／23继续开放。当前具体类型生成改善、Schema发送修复、源码依赖补齐及内存修正均有实物；完整来源关系、量和指标的正式验收不因此自动关闭。

## 8. 可重开实物

工作目录 `.workspace/ontology-use-implementation-20261018/` 中，当前批次位于 `schema-trigger-diagnosis-20261019/`：

| 当前实物 | 相对该批次目录 |
| --- | --- |
| Schema中性诊断30收据 | provider-gates-after-grouping.json |
| 新339材料及2621保真 | native-material-v1/independent-fidelity-audit.json |
| 新图与原6GB重建 | native-graph-v1/manifest.json、native-task-replan-v3-receipt.json |
| 核心实际源码闭包 | core-source-closure-check-v1.json |
| 冻结请求／Schema／原答及终态 | purchase-core-v1/ |
| 实发与原答字节核对 | core-provider-byte-audit-v1.json |
| 当前全L/C容量 | native-capacity-v2/capacity-report.json、semantic-continuation-v1/capacity-observation-v2.json；v1保留为历史 |
| 新图正式保存／新进程读取 | native-transport-publish-v4-command-receipt.json、native-transport-read-v4-command-receipt.json、native-transport-probe-v4/ |
| 正式CLI原生准备与准确冻结图 | native-formal-start-v6-command-receipt.json、native-formal-frozen-identity-v2.json |
| 新进程v8读取／预调用漂移门 | native-formal-v8-drift-audit-v2.json、native-formal-v8-drift-v2-command-receipt.json |
| 历史运输队列（不执行） | native-formal-queued-inspect-v2-command-receipt.json |
| 当前源码及逐项验收 | current-source-consistency-v7.json、semantic-continuation-v1/acceptance-observation-final-v1.json |
| 当前最终收据／源码／状态一致性 | final-delivery-integrity-v3.json；v1保留原核心范围，v2保留最终文档用词校正前的核验 |
| 有限实际L与C原答核对 | semantic-continuation-v1/single-response-inventory-v1.json、semantic-continuation-v1/catalog-journal-observation-v3.json；前者原保存待修状态为历史，实际保存见本报告 |
| 当前真实CATALOG终态 | semantic-continuation-v1/catalog-terminal-observation-v1.json、semantic-continuation-v1/catalog-execute-v3-command-receipt.json |
| 六项正式新进程读取 | semantic-continuation-v1/publication-query-report-v3.json |
| 实际可读产物及摘要 | semantic-continuation-v1/publication-artifact-observations-v1.json、semantic-continuation-v1/publication-observations-v1/ |
| 计算语义后续 | semantic-continuation-v1/computation-semantic-observation-v1.json |

历史2425正文、277.9MB图、旧4次业务无回答、旧8＋2探针及26阶段诊断均保留原收据，不覆盖、不与当前批次相加。完整原稿及旧实验为历史输入，不向新模型注入HTML答案或历史实体。

临时交接按模块AGENTS的整计划收口规则处理：只有明确归属且事实已入本文／设计／backlog的文件才清理；未核实的历史handoff保留。清理不删除冻结源码、模型原答、失败、运行日志或发布产物，具体名单由本次私有清理回执记录。
