# 局部主体先行：完整证据两段实验

状态：本版本薄实验已执行完，完整识别失败。A局部区分改善；B实际定义0、来源边0、量与指标泛化。准确结果及根因见[薄实验验证](local-subject-thin-verification-20261017.md)。下面A/B字段与提示词是失败版本的复现说明，不是已经验收的工程合同。

用户已澄清：当前先做实验，不推进工程整改。前面私有适配器与测试封存为工程草案，未完成的自动合同缺口记入后续工作，不作为本次阻塞。当前只复用已有材料准备、Schema、Provider、严格解析和来源检查；在实际输出 JSON 上共享 Schema、修正地址前缀、限定批准元数据，再执行 A/B 和原文审阅。工程测试通过不能代替实验结论。

## 目的及已有证据

解决的缺陷是：页面和来源选择已经说明具体业务类型，结果却只保留“单据主记录／来源单据”；当前用途还把主体和参与者混在同一个绑定数组中。

旧 V8 的有限成功机制是：先有局部业务观察，再登记局部候选；逐候选明确保留、修正、合并、排除或未决；定义附业务职责、实例处理、类型条件和依据；关系端点解析到这些定义。它在采购样本生成了三个具体实体。它不证明完整十类、所有关系、计算与状态均正确。V8 使用的已有导航、模型 effort 和范围与本次不同，因此本次是机制复制，不是单变量因果实验。

失败的 scene-bound A 先交全局实体目录，虽覆盖 54 阅读项和 63 范围，却允许 CURRENT 绑定多个参与者，并把不同来源统一指向“来源单据”。ENTITY 标签只说明实体性，不能证明业务粒度正确。其语义失败原答、Schema 共享执行诊断均保留，不覆盖。

已复核的 V8 工件在仓库根 ontology-luna-v8-definition-probe-20261016：candidate-catalog.json（22 个局部候选）、reused-A/result.json、calls/B/result.json、README-postcheck.md、semantic-review.json、execution-summary.json。其 B 输入 472845 字节、Luna/high、102.47 秒；采购三个类型和两条目标关系在有限人工审阅中有源码支持，但两处引用及五条公式 arity 问题妨碍整份准入。本次保留机制，不把那份回答当正确输入。

| V8 保留的机制 | 本次尝试（尚未等价通过） | 不能省掉的检查 |
| --- | --- | --- |
| 局部用途先观察当前／来源 | 本次 A 的 scopeObservations，参与者分列 | 来源按具体 caller，而非组件其他调用 |
| 程序登记候选身份 | 只登记本次 A 的地址及固定槽位 | 全部候选恰有决定；不由程序起业务名 |
| 显式保留／修正／合并／排除／未决 | B candidateDecisions 与真实旧合同观察 | 保留和修正落定义，合并落同一代表 |
| 定义的职责、实例处理、类型边界 | 完整旧 definition 与条件记录 | ENTITY 标签不证明具体类型成立 |
| 候选到定义及反向集合 | 复用旧 projection，程序派生反向集合 | 不能让模型自报集合代替解析 |
| 两端必须对应局部候选 | scopeBindings、SOURCE_LINK 和已解析端点 | 公共父层不能替换具体两端 |
| 继承及定义约束 | 既有对象引用＋薄 subtype/base 检查 | 父类有效、条件真实、无自环或循环 |

事实范围检查验证 use/body 归属和已给源码地址；跨用途同型可引用另一已提供页面。不能强制所有依据均属于当前 supportFactIndices 子集，借此阻止同型核对；依据是否真正支持断言仍需语义审阅。

另保留已经对照验证的执行机制：scene-bound-shared-schema 的 A 将重复活动 Schema 从 85110 减到 18624 字节，展开约束相等，源码、提示词与请求正文未改；完整输入 781892 字节、77.723 秒返回原答，合同合法但语义失败。因此后续 A、B 都必须共享重复形状和枚举，不能在新阶段按候选复制整份 shape；自然等待 CLI 终态，不因可重试 WARN 提前终止。执行成功与业务成功分开验收。

## 固定输入与修改边界

使用 source-owned-facts 的真实 E116 logical-reading-packet.json：54 阅读项、63 范围、413 正文、458 源码单元、843 用途／程序事实；正文共 355930 UTF-8 字节。完整原文、用途、候选状态和动态 SQL 保留。来源仍是冻结源码，不运行分析器，不注入 HTML、V8 业务答案或人工采购候选。

现成能力直接复用：既有 OWNED/FLOW/V5 的来源事实、严格 JSON、AJV、十类响应、引用解析和投影；既有 Java Presenter 生成实际请求；已验证的共享 Schema 表示；自然等待 CLI 终态的调用器。新增内容只有局部观察合同、确定性候选登记和候选去向检查。无新解析器、领域词典、自动命名或通用推理框架。

## A：逐范围观察业务主体

输入：同一完整源码包，stage=SUBJECT_OBSERVATIONS。模型逐项阅读全部 scope 和 readingItem，不先生成全局实体目录。

输出根字段：taskRef、stage、scopeObservations、readingReviews、unknowns。

scopeObservations 精确覆盖输入全部 scopeRef。每项包含 status（OBSERVED／NO_SUBJECT／UNRESOLVED）、subjects、participants、reason、gaps。subject 包含 businessLabel、meaning、scopeLevel（BUSINESS_TYPE／COMMON_RECORD／UNDETERMINED）、responsibility、typeConditions、identityHandling、behavior、factIndices、limitations。participants 另记 businessLabel、roleInUse、factIndices。CURRENT、SOURCE、READING 角色来自程序输入，不由模型改名。主体数组可表达有条件的不同用途；参与者不能借此充当主体。

readingReviews 精确覆盖全部 readingItemRef，每项 status（READ／STATIC_GAP）、factIndices、reason。unknowns 使用已知 gap 类型。A 的事实引用只指已有 sourceFacts；不新增 additionalFacts，不把观察当源码事实。

例：页面用途、类型参数和实际处理共同支持某种业务单据时，A 在该范围写具体业务名称、职责和类型条件；供应商、仓库等参与者另列。该名称只来自本次源码。此例用于解释，不加入输入答案。

主记录与从属明细的用途，以本范围定位或选择的主记录作为主体，明细在 participants 保留；B 可在 OTHER 单独定义明细并说明归属。这样区分主体和从属事物，不删除明细实体，也不为满足旧单 CURRENT 表示而把两者合成模糊名称。真正多主体或有条件的不同主体仍保留并按有限支持门处理。

实验核对：精确键集、状态与主体数量一致、事实下标和范围归属、非空依据；复用现有检查并人工核对本次采购核心局部观察是否成立。结构正确不等于语义正确；核心未通过则不调用 B。

## 确定性登记候选

仅从本次合法 A 的 subjects 按输入范围顺序登记 C1…Cn。目录只含 candidateRef、scopeRef、readingItemRef、role、subjectIndex、observationPointer、expectedObservationRef；不复制名称或整段观察。完整 A 在 B 中只存一次。

expectedObservationRef 使用既有 {readingItemRef,role,index}，READING 对应 OTHER；同阅读项、同角色内按候选顺序编号。当前旧合同仅支持每个 CURRENT 范围一个主体。若实际 A 出现同一范围多个 CURRENT 主体，明确阻断为有限支持缺口，不丢弃、不取第一项、不自动合并。

登记须绑定本次原答 SHA 和人工门记录；B 发送前重新严格解析原答，与 parsed 文件及实际嵌入 A 对照，拒绝漂移，不能只比较 parsed 文件自身。不得用旧模型输出替代本次 A。局部同名也不由程序自动合并。

私有纯函数 API 的 manualReview.rawResponseSha256 沿用测试命名，计算对象是排序紧凑 JSON 的解析值，带 sha256: 前缀；它并非原始文件字节 hash。外部收据 rawSHA256 单独绑定真实 response.txt 原字节，B 发送前同时核对两者和重新解析结果。模型目录只带最小批准标记及指纹，不把人工语义审阅答案装入 B。

## B：逐候选建模并完成十类识别

输入：同一完整源码、一次完整真实 A、薄候选目录。输入角色、事实编号与原文不改。B 可核对并修正 A，A 不是必须接受的真相。

输出外层：taskRef、stage=CANDIDATE_MODELING、candidateDecisions、response。response 是完整既有 OWNED 十类响应，未经补写或重命名，直接送旧 Schema 和旧校验器。新外层不塞进旧闭合根合同。

装配 B Schema 时，旧 Schema 的根 $defs 移到新根，嵌套 response 移除旧根 $id、$schema、$defs，仅保留其验证约束；原 #/$defs 引用仍指新根对应定义。运行旧校验时使用未修改的旧 Schema。这样只改变 Schema 包装，不改变 response 的合法语言。

candidateDecisions 是以全部输入 candidateRef 为精确必填键的对象，不是数组；值中不重复 candidateRef。每个 C 必须有 candidateDisposition（RETAINED／CORRECTED／MERGED／EXCLUDED／UNKNOWN）、modelingDecision（ENTITY／SUBTYPE／ROLE／GENERAL／SAME_AS_EXISTING／NOT_ENTITY／UNKNOWN）、definitionRef、mergeIntoCandidateRef、reason、factIndices。definitionRef 是可空既有 ObservationRef，指实际代表定义所在观察；比较时经旧 projection 转成 targetRef，不能直接把这两种地址比较。

RETAINED／CORRECTED 的本地观察在 expectedObservationRef 定义对象；RETAINED 定义名称保留 A 的业务名称，改名须显式 CORRECTED 并说明证据。MERGED 必须指向本次保留或修正的代表候选，引用实际代表定义，附合并依据；不允许自合并、链式合并或悬空目标。跨阅读项同型使用 REFERENCE_OBJECT，不滥用仅支持同阅读项同角色的 MERGE_CANDIDATE。排除／未决保持相应观察决定和空定义去向，不能假装已完成识别。

BUSINESS_TYPE 不可静默降为 GENERAL，包括 MERGED 的最终目标；COMMON_RECORD 可保留有依据的公共层。SUBTYPE 必须有真实父对象和判别条件；ROLE 必须有业务含义与职责依据，父对象可空。全部已给父对象引用禁止自环和循环，包括辅助定义；CURRENT／SOURCE 本身不能作为业务实体边界。父对象不替代具体类型。

候选占各阅读项、各角色观察数组的固定前缀；其他参与者或辅助公共定义只能追加在 OTHER 候选之后，不能插入改变位置。全部阅读项的 CURRENT／SOURCE 数量均与候选数一致，包括零候选范围，不得绕开账本新增主体。observationPointer 指 B 输入根下 /observationStageResult/scopeObservations/...；expectedObservationRef 则指本次 response 中的观察位置。

scopeBindings 仅包含输入 CURRENT／SOURCE，不包含 READING。具体候选绑定到本地观察，SOURCE 保留全部可解析候选；排除／未决仍保留候选槽及决定，相应范围绑定 null 并保持未完成，不能造实体端点或来源边。混合可解析／未决的同一 SOURCE 范围在此有限支持中阻断，不能只保留已知部分。READING 候选映射 OTHER，由账本核对。旧校验的 scopeValidation、semanticAdmissionReady 及相关诊断原样保留，不能仅返回 valid=true 丢掉未完成结论。

B 的决定形状只定义一次，所有候选键使用共享 $ref；全候选枚举也只存一次。使用真实 E116 全范围的合成中性观察离线验证服务 Schema 门槛，不能只用三个候选的单测代表完整输入。合成观察与人工验收结果均不发送给业务模型。

关系经现有解析器解析到实际定义后，核对具体来源两端与这些候选一致。完整响应还要识别身份、属性、动作、规则、过程、维度、基础量和指标。量和公式必须引用同一业务范围、粒度、单位及阶段，保持基础量与派生分析定义的区别。

程序检查明确合同和引用，不声称自动理解所有业务。局部候选合格、合法引用、无环或十类容器齐全均不能代替源码语义验收。

## 实验与正式迁移一致性

本次实际调用与未来迁移须使用同一 prepare、候选登记、schema、prompt 和 validate；不能在实验后换回全局目录先行，不能省掉本次完整 A 或候选决定。保存原始回答、解析结果、校验诊断、投影、来源及文件哈希；同一原答私有保存重开再验。正式迁移必须逐字节比较 Provider 实发请求及 Schema，并复放同一原答；尚未执行不得声称已迁移。

实际调用前冻结完整请求、源码、目录、提示词、Schema、适配器及传递依赖的哈希。不得手修回答、补实体、自动修复或暗加第三轮。此次最多 A 一次、通过后 B 一次，均 gpt-5.6-luna/low、同一已登录 ChatGPT Provider。底层 CLI 重连另计。工程失败与语义失败分别报告。

首次 prepare 只有输入包，没有先前正文指纹；它负责完整保留收到的正文并核对目录，不能凭空识别历史正文漂移。固定实验源由外部源文件 SHA 约束；登记后的 catalogue.packetSha256、保存重开及发送门再拒绝正文变化。禁止用首次调用缓存或硬编码中性原文满足不可能的初次漂移检查。

## 上下文及验收

MB=实际 UTF-8 字节/1000000。分别报告原文、输入 JSON、组织信息、三段提示词、Schema、完整请求、回答及耗时。B 必须实际计入完整 A 和候选目录；仅有 A 时不得报告 B 的完整实测最大值。字符入口限制与模型窗口分开，不能以 MB 推导 token 限制。

当前零模型前置仅为源码／目录保真、共享 Schema 的服务兼容、完整实际请求与 MB 记录。候选、引用、合并、降格等按本次原答和原文验收，不为本轮继续开发完整自动检查层。工程草案的中性夹具、直接反例及保存重开测试保留供未来工程实现使用。

真实 A 门：本例三个采购用途分别被明确观察；当前采购订单和来源采购订单为同一业务类型候选而非位置创造的新实体；两来源选择有具体对象和条件。A 未通过即保留失败并阻断 B。

真实 B 门：三个具体类型贯穿定义和引用；两条来源关系字段及方向正确；整单 SUM(oper_number) 与来源明细 SUM(basic_number) 不混写；两场景差额及比例有依据且标为派生分析定义；无分批记录不误判完成；条件、阶段、公式操作数与引文另行验收。全部结果分结构、具体建模和语义三栏报告。

即使未来本样本成功，也只证明该完整样本及相应两段机制可行，不关闭 339 入口／944 包对容量、全量语义、包对联合阅读或正式迁移义务。70／13／30 既有矩阵逐项标支持、失败或未覆盖，不能以采购成功概括全体。

## 本次证伪点及下一次设计边界

实际B填齐55个candidateDecisions，但所有实体观察数组为空；47个RETAINED中23个定义地址错配，两目标sourceLinks为空。旧十类响应的深层位置与外层候选账本形成双重交付，未等价复制V8的平列实体定义及候选关联。当前“先候选决定地址、另处定义”的B设计不能作为已通过机制迁入工程。

下一次实验应撤回这项双重交付：在候选处理的同一处交实际定义或代表引用；已知阅读位置、角色和下标由程序机械登记，不让模型重抄。实体、关系、基础量及指标仍须引用实际存在的定义，并核静态口径和条件，运行值未知不能拒绝静态定义。仅改实验材料／JSON／Schema做对照，暂不开发自动校验框架、不迁正式模块。

这只是由实际失败位置提出的待验证方向；本次无第三次调用，不承诺下一次或全量必过。输出位置、模型职责、规模和条件也必须作为成功机制的一部分保存，不能只复刻A→候选→B的名称和顺序。
