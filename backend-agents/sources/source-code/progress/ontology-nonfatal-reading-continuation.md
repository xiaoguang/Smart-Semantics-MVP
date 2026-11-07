# Progress: 非致命错误不得阻断联合阅读

- Status: FINITE_EXECUTION_AND_GRAPH_DELIVERED_WITH_GAPS
- Agent role: 根设计、调试和调度；测试Luna、实现Terra，均使用Fast；业务Luna/low/Fast。
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: 用户明确要求继续原5入口／2指定包对；具体本体已识别时，引用／计算／局部错配不能停止后续阅读。不得伪造正确、修改旧答、扩全仓或重跑全部首轮。
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md，P12用户追加的非致命继续。
- Approved inputs: 已保存34L、2C完整原答及冻结同源证据；用户反复确认非致命问题继续，不需再次许可。
- Current branch/worktree: codex/technical-analysis-cli-vue-deps，保留既有修改。

## Completed

- 真实30R阻断逐类核对：16因uniqueCurrent仅扫描validReferences；9因sourceObservation要求validReferences。其余2owner、2用途对、1无候选为不同局部缺口。
- 完整Schema合法原答、诊断、隔离集均已保存；不需要重跑34L才能读取具体实体候选。
- WireContract还会拒绝未入validReferences的操作引用；仅改Assembler不足，须精确区分待核阅读候选与正式可审引用。
- 已生成825条业务原答及实际引用的完整候选图，未按名称合并。首版全图缩小不可读，正在改为逐用途可读大图。

## Current state

用户明确将引文、数量／公式、局部对象错配列为非致命。继续读取与正式接受必须分离：完整真实具体候选可以进入R/B核对；validReferences、原诊断、原答、P06引用隔离和P10准入保持。不能把待核候选升级为已验证实体或用GENERAL替代具体对象。

## Changed files

- 根负责阅读补充、输入／响应合同、实施计划及backlog的当前状态；两组直接回归由Luna补充，root仅纠正helper语法和顶层引用取值。
- 正式Assembler／Wire／R/B提示的最小实现由Terra在其进度文件登记；不得把待核阅读升级为正式准入。
- 可视化产物在本聊天明确可写目录，已接入准确五入口／两包对范围选择，准备接收新R/B原答；不改工程或模型原答。

## Verification

- 原交付77项GREEN、6项新进程读取、653摘要一致性仍只代表原实现，不冒称新门已验证。
- 新pending-reading-red-v2：原接口已编译；4个新增直接检查中3个准确失败、1个反例通过。准确失败分别为SOURCE_OBSERVATION_NOT_AVAILABLE、CONCRETE_CURRENT_ENTITY_REQUIRED及Wire拒绝未可审前置。前一次v1仅测试helper编译错误，已纠正，不计行为RED。
- 新group-reference-red-v1：固定原编译类运行当前两项直接测试，均准确暴露UNRESOLVED_USE_PAIR blanket gate。真实财务残余R已有1×6用途和完整前置、没有B依赖；最小多候选R装配无需改manifest。对应设计已写入阅读补充，Terra已授权在同一Assembler工作单元实现。测试top-level前置检查已纠正递归取taskRef的helper歧义，不改变目标断言。
- 最小实现后首轮119项直接检查117通过；两项执行测试仍将引文隔离和两侧用途未一一配对作为必须阻断的旧义务。已更新为“具体候选带诊断继续读取”，路由测试则以独立GENERAL当前端点作为真实不可读前置，保留零调用和ordinal不漂移要求。当前同范围复验中；尚不声称119项已通过。
- 同一生产实现当前直接检查已通过：pending-reading-green-v2六类105/105；执行层修正fixture中GENERAL_SUPPORT枚举后，pending-reading-execution-green-v3为14/14，生产代码未变。前两次失败原收据保留，不将测试helper枚举错误算生产故障。三并发有限配置已冻结，正式Java start进行中；只读Luna/Fast审阅并行，不并行重型命令。
- 新回归必须在真实旧门准确RED，再最小实现及相关GREEN；不以缺新API编译失败当RED。

## Decisions

- 薄改现有装配和有限合同上下文，不新建框架；新增明确待核阅读候选目录，原validReferenceCatalog保持。
- 只允许真实首轮结构中、冻结任务明确指向的具体实体和来源观察；无记录、多个候选或用途未定不猜补，不全局停止。
- 模型可以继续核对并提出纠正，正式图依旧只消费合格准入；不以展示0准入否认已有825条局部候选。
- 新请求必须用新准确指纹；旧失败原态保持，不恢复旧FINISHED运行。
- 新有限CATALOG使用现有池并发3（全局及Provider均为3），start／execute使用同一冻结配置；已查并发不属于旧34L请求身份。实际内存／服务并发另实测，不承诺3倍速度。

## Current execution

- 5a8a...失败：新增局部错误码未被Discovery隔离，零Provider。actual Discovery回归residual-local-red-v1准确复现，最小白名单修复后residual-local-green-v1执行15/15、装配31/31。
- ad88...失败：实际准备23R及2C，本地Provider均因沙箱无法初始化登录Codex数据库和app-server而失败；零业务回答。原始stderr保留。不能归为Luna能力、上下文或Schema失败。后续正式命令以require_escalated使用用户已授权登录态，login status已核实Logged in using ChatGPT；不复制或打印凭证，不用API key。
- 末尾publishUses bci789另暴露跨阶段controls错误。旧首轮receipt应按firstRound.controls核验，本次目录仍按自身outputControls核验。catalog-prior-controls-red-v1准确RED，单处修正后P09 6/6及P10 24/24 GREEN。
- 新正常CATALOG start-v3已成功QUEUED，307.824秒；run=analysis-run:b0edad43bf6e31915938a3edf848f46508c5a9e510a8926a1b5b0dfebac97302。execute-v3已启动，session31547，使用catalog-prior-controls-green-v1隔离类，start/execute均明确require_escalated、同CP/config。旧FAILED runs不恢复，34L不重跑，2C明确新调用，Fast三并发，无自动重试。
- 已实测准备请求最大R936738B（含Schema146475B）、C422839B；尚无新模型业务回答，不能当作识别成功。实际请求/Schema/旧原答全部保存。

## Exact next action

跟进catalog-execute-v3 session31547和b0edad...真实journal。关注23R/2C的本地初始化和真实模型答，再依据真实前置执行B。若有本地工程错误，精确修正；非致命引用/量/角色问题只隔离记录，不停独立任务。取得新原答后并行审采购核心R及财务R；最后刷新准确5入口2包对图，补全状态、容量和耗时。全仓模型不运行。

## User-directed heap change

- b0edad...在preflight材料摘要序列化发生Java heap space，361.222秒退出，零Provider；未继续或恢复该运行。
- 用户明确要求先加大到12g通过。本轮仅将新正常start/execute的JVM参数改为-Xmx12g，不实施CanonicalJsonCodec/材料摘要流式重构。保持全部代码、证据、提示、Schema和34L不变，Fast三并发，require_escalated。
- 当前准确下一动作：跟进start-v4（12g）session20800，取得新QUEUED runID后同CP/config与12g执行execute-v4。保留旧失败/退出状态。

当前12GB正式批次：start-v4实测435.257秒已QUEUED，run=analysis-run:1606927326fddc3fd19082360c8896c429c8813e080c24080900a99d14968ac2；同CP/config与12g的execute-v4已启动session25934，require_escalated。准确下一动作是跟进此运行及160692...journal，不重启或扩范围。实际5入口范围审计five-entry-only-provider-scope-audit-v1已验证34L与25R/C任务归属。

当前精确下一步：R712已完成22/23，34L与2C复用。B准备14/33，但其Schema132735B中性运输仍失败。只对REPORT_ONLY有限typed-reference union做等价path枚举压缩；已有财务94044→65837B候选运输成功，正在补直接RED后迁入生产。旧22成功R必须按存储Schema严格核验，不能因generator变化重跑。

当前准确交付：R23已答（22复用+财务1续跑）；B14/14完整回答，0 Provider失败/0 max_output_tokens，含准备164.574秒。原范围99任务中73有原答、26准备阻断保留（7R，11B容量，8B缺R），全仓不启动。62直接检查通过，R/B实际语义审计已保存。结果图已生成893业务记录／1598节点／1532边，两指定包对选择和节点引文警告经浏览器核对。详见docs/modules/evidence-ontology/five-entry-two-pair-closeout.md及私有finite-closeout-report-v1.json。原P12全义务/全仓语义仍未关闭；本进度留作未完成所属计划的交接，不能当全计划完成。
