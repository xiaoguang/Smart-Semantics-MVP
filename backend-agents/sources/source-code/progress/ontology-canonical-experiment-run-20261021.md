# Progress: 统一本体整理薄实验执行

- Status: COMPLETE（实验执行与候选导出完成，含未通过项；全量语义与全局统一未通过）
- Agent role: 薄实验接线、模型任务与结果核对；本次文档更新由父Agent明确委派
- Model: 实际保存调用为gpt-5.6-luna/low，Fast requested
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 准确395选区／390候选的私有整理实验；不改生产代码／正式合同，不重跑L/R/C/B或源码分析。本次仅更新文档，无Provider、Java、调用或active adoptions修改。
- Owning plan: docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md
- Approved inputs: 原选中请求／候选／来源映射及相关冻结原文；实际calls、准备包、逐定义选择和只读语义核对。用户已授权薄试点后完成可准备组，原件保持只读。
- Current branch/worktree: 当前共享工作区，新私有目录.workspace/ontology-canonical-consolidation-experiment-20261021/run-1（下称X），保留无关已有改动。

## Completed

- E0/E1冻结准确395任务、11824原记录、9545原件摘要与真实来源薄适配；商品51、仓库45、other-1 185、other-2 180共461条实体原记录。
- 61个首次整理组均已实际返回：TYPE4、LINK36（pilot3＋其余33）、ATTACHED21（pilot2＋其余19）。
- 实际调用总账为61初答＋32局部修正＝93；93份started对应93份SUCCEEDED终态／response，失败0、未知STARTED／在途0。按kind分为TYPE4＋6＝10，LINK36＋6＝42，ATTACHED21＋20＝41。
- 最终run-audit实测最大并发6、每任务最多3修正，全部实际Luna／low，Fast仅requested未独立确认。最大完整可见输入1116118B＝1.116118MB，input JSON最大1111845B，prompt UTF-16最大1045603字符；实际Schema2227／2241／2692B。
- 原件保护审计核9545份、3892519658B，SHA不匹配0。审计只证明原件保持，不证明业务语义。
- TYPE四份显式组合选择形成55项派生定义（商品3、仓库2、other-1 19、other-2 31），337／461不同实体成员有定义。other-2 correction-2原答44项，不是43；实际选择31，不能称44全部通过。
- 6214条原记录精确等于同task父记录的JSON Pointer子树；全局5610非子树载体，其中461实体已另读，后续5149载体＋6214子记录。实际装包保留nestedRecordKeys及每条原身份，不是父子业务概念合并。
- 指定stock依赖／Fact索引补读已直接测试并进入实际修正：严格LOCATED闭包仍缺两SQL调用路径，再由原record实际sourceFactKeys到同task sourceFacts/sourceRef追加3unit／3块、3942B；callBindingClaim=NONE。
- 19份remaining ATTACHED初答全数引用审计、33组LINK有限抽查、6份具名修正版及stock最后第3轮复核均有独立只读报告；详见X内审阅文件。
- 最终output-v2：777可见候选、774结构有效、3个属性端点LINK隔离；53 OBJECT、77 PROPERTY、371可见LINK（countsByKind有效LINK368），其他kind不变。output-v1保留历史，不再沿用其777全结构闭合口径。
- 当前映射DEFINED2490／SCOPED_VARIANTS154／PENDING9180／TECHNICAL0，共11824；52诊断＝49原记录多目标缺scope＋3端点类别，71组possibleDuplicates。历史pending18487不是不同当前问题数；技术辅助项也被补pending的分类缺口仍开放。
- 最终graph-v4对应output-v2，53对象／368边。G6内联relative造成约4400高度且增长的bug已修为固定absolute／100%尺寸、容器min-height0，取消强放大并限制曲率；RED→GREEN且实际浏览器503×398，搜索／两端／条件详情已核。截图X/browser-preview.png，正式准入0。

## Current state

E0—E6本轮执行、61组采用和候选导出完成，93调用无变化。最终output-v2与graph-v4已产生；3条非对象端点LINK由私有Publisher确定性门RED→GREEN隔离，其他定义及历史版本保留，零新增Provider、不改业务原答／生产。最终报告为X/experiment-report.md；NOT_FULLY_VERIFIED／formal0、全局去重、原记录统计、distinctions／prior revision和全量语义开放边界保持，不称目标全部通过。

仓库45在冻结范围可归一为仓库类型与可用范围属性；商品51及全部55定义的相容性仍需限定核对。跨组同端点、同含义、同保存机制关系仍重复：320项LINK派生选择不是320个已统一关系类型，至少采购入库包含明细的3项已核同义，尚未跨组统一。

19份actual Schema排除OBJECT_TYPE，369条初答该kind为0；不能据此称语义零对象重定义。analysis-3 correction-1的2key仍整体重述对象，根流程隔离；analysis-2 correction-2的6项已改为含具体字段／换算的属性组，保留为尚未原子化的属性候选，不沿最初速读误判为仍需全部隔离。

83／369定义受初答引用错误影响（28坏owner值、150坏member值），另有62坏distinction成员值和2437条members/pending未处置输入。rN pattern已在11份第一轮修正被真实Provider接受并返回；其中2份owner错误在第二轮改为合法accepted ID，但pattern不验证业务语义，原审计分母不会因发送修正自动归零。

六份局部审阅保留12个触及key，并确认links-14撤回错误整体统计关系有据。其时发现的stock操作数／过滤错误已由第3轮5key改正，详见final-stock-review.md/json；单位／币种、价格含税及舍入、独立聚合操作数记录仍pending，方向数量unit fact漏引已有s11作为出处警告保留，不发第4轮。采购来源correction-1缺状态算法方法体的结论只限该实际包。

## Changed files

- 本进度。
- docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md的当前合同／实际结论。
- X/experiment-backlog.md的证据、根因、改法、状态及生产影响。
- 文档Agent自身progress/canonical-experiment-findings-doc-20261021.md。

## Verification

| Check | Result | Boundary |
| --- | --- | --- |
| git status --short | 已核 | 既有无关修改保留 |
| calls逐项只读对账 | PASS | 93 started／93 SUCCEEDED／93 response；61初答＋32纠正，0在途／失败 |
| 初答Schema／引用独立复算 | PASS（审计一致） | 19包369定义，83受影响，与审计JSON一致；不是语义通过 |
| TYPE真实descriptor／选择回读 | 已核 | 55派生定义、337／461成员；原答44与采用31分开 |
| X/run-audit.json及summary只读核对 | PASS | 9545原件／3892519658B／0摘要差异；并发6、修正≤3；容量／Luna-low／Fast仅请求口径与文档一致 |
| output-v2及graph-v4只读对账 | PASS（候选工程结果） | 777可见／774结构有效／3隔离；53对象／368有效关系；52诊断、71重复候选组，非语义通过 |
| 文档本地链接／围栏及关键事实检查 | PASS | 4份文档、102个本地链接、29项backlog字段齐全；output-v2的777／774／3、52诊断、2490／154／9180映射及graph-v4出处一致，未运行Java／测试套件／Provider |

已有私有直接测试回执只证明其指定工程行为，本次没有重跑。模型SUCCEEDED、引用合法、映射有目标、被选择和具名语义可留是不同状态。

## Decisions

- 沿用当前私有目录隔离，不创建worktree、不搬运大量冻结原件；不覆盖原图、原结果和生产实现。
- 按组读全部范围，每任务纠正最多3轮；stock已用满第3轮，不重跑11824逐记录调用，不增第4轮。
- Schema限定kind／rN、owner定域、来源块和JSON子树对账都是工程约束，不代替具体端点、条件、单位、公式操作数及业务身份审阅。
- distinctions当前未进入adopter消费者，派生响应置空并保留原件／回执；不得声称DIFFERENT／限定SAME、三点冲突或全局统一已经生效。
- adopter保留组合各轮合法历史pending并按完整正文去重；事项数不是当前未解决的不同原记录数，后续有定义也不自动清除旧理由。
- 跨组精确同型与prior revision下游消费／失效重核仍未闭合；保存旧输入快照不代表旧下游已读到新前置，不能静默更新相同ID后声称全目录一致。

## Blockers / open issues

- 尚未完成跨组同义整理、distinction消费、9180原记录待整理及所有定义语义验收；正式准入0。历史pending18487与technical0分类缺口另见backlog，不能混作当前问题数。
- rich provenance内存／落盘膨胀仍开放。links-1侧车132262653B＝132.263MB（约126.1MiB），对应input886721B＝0.887MB，含提示／Schema891444B；不是模型读了132MB。私有CanonicalProvenance流式索引直接测试通过且Adopt／Publish已接入，保留原rich map与原/sources/N位置，不能据此关闭生产准备和多任务内存问题。
- 既有App Server字符入口约束与已移除的本地门不同；实际请求逐份保存计量。当前93次均已返回不证明服务端限制已取消，也不授权后续无限追加。
- 根流程已真实浏览器核graph-v4，最终仅该目录服务于http://127.0.0.1:18872/index.html；旧graph／v2／v3与output-v1保留历史。整个模块HTTP根被自动审批拒绝，跨目录原件URL仍不可HTTP读取，原绝对路径及JSON位置保留，不称来源HTTP全部通过。
- 新警告：consolidate-links-6::link.purchase_order-to-purchase_receipt名称“采购订单来源于采购入库”与正文／owners的采购入库→采购订单方向相反。原答不改、不新增调用，名称一致性仍待核。

## Exact next action

根流程冻结final-replay-profile后交付experiment-report.md、真实output-v2／graph-v4及browser-preview.png，带明确未通过项；不再新增模型。生产内存与语义backlog保持开放。

## Resume checks

先读本进度、实际calls与active adoption descriptors，不重复未知STARTED；核实新导出是否真实存在再改交付状态，不从预期路径推断成功。原395及旧实验不重新运行。

## Plan closeout destinations

- Durable decisions: 实验详细设计的实际结论章节。
- Remaining issues: X/experiment-backlog.md；生产问题保留，不因私有绕行关闭。
- Verification and output references: X/baseline、实际calls、逐定义origin、各审阅报告及根流程真实输出。

Keep this handoff while the owning plan remains active.
