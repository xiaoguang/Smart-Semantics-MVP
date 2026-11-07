# 本体双向审计整改交付回执

依据[实施清单](../plans/evidence-ontology-bidirectional-audit-remediation-20261105.md)与[详细设计](../plans/evidence-ontology-bidirectional-audit-remediation-design-20261105.md)。P0—P6 的有限工程验收已完成。脚本 Provider 与客户历史使用独立存储，业务语义及客户规模性能按下列边界报告。

## 审计项与实际验证

| 项 | 已核实的行为 | 验收边界与回执 |
|---|---|---|
| A01 首轮技术交接 | 正式技术组装的 Step05 v2 使用同链 R1／R2 经配置 CLI 启动，脚本运输、Step06 发布、新 JVM inspect 和单项读取通过。同源异链 R2、不完整引用对、描述符未知、版本混搭及正文来源错位均被拒绝。 | 合成输入经正式代码和文件存储。三种版本及正文反例在同一已核 Step04 载荷上经过 Reader 层，见 `p1-final-persistence-shape-controls-02.log`。实际请求和原答见 `p1-formal-retained/`。 |
| A02 定向补文授权 | 新补文只为固定问题、目标和操作提供引文权限。跨问题、跨操作及非实际取得的补文被拒绝，原协议分派保持。 | 实际脚本 READ 请求正文、CORRECT 获得授权、CHECK 后重开私有日志的正控及越权反例共14项通过，见 `p2-scoped-live-loop-final-02.log`。 |
| A03 旧引文替代 | 确切旧引文槽、业务前像及新独立核对进入替代回执。替换未完成时保留旧引文，独立合格结果仍可采用。改业务值或照抄旧引文的候选分项被隔离。 | 两代正式发布、新 JVM 重开和实际浏览器点击通过。业务目录逐值一致，真实 v31 的 r25 历史原件保持。配置 CLI 从 v34 前代派发和保存的正例另用只读问题。 |
| A04 逐题处置 | 未配对、阻断和未知终态保存具名状态。缺最终 CHECK 时，更早的有效配对无法把该题标成完成。 | `p2-p3-final-local-green.log`、`p2-p3-terminal-observation-green.log`；v32 新 JVM 读出逐题状态。不同失败类型由定向反例覆盖。 |
| A05 公开隔离 | 含私有值的坏分项只公开安全位置和原因。合格兄弟可采用，私有原答和来源仍可核验。v37 CLI 逐范围处置和补文回执也走有限公开投影。 | 定向投影及存储测试通过。两个 CLI 摘要投影反例核本机路径、私有字段和安全兄弟。修正后正式编译、71项定向检查通过，见 `p5-v37-public-summary-green.log`。 |
| A06 公式隔离 | 新策略拒绝一元除法及依赖已隔离操作数的记录，保留合格兄弟、原答、数值阶段次序与有序操作数。 | 直接反例与旧策略正控通过，见 `direct-remediation-checkpoint.log`、`p1-formal-retained.log`。 |
| A07 容量失败 | 单入口字节、整包字节和入口数量超限均经配置 CLI 返回退出码3，独立查询保留 FAILED 及实际值。三项均等于上限可发布。两入口夹具实际数2、上限1、单位 `ENTRIES`，无成功 Step05。 | `p4-final-capacity-controls.log`、`p4-count-and-compat.log`、`p4-two-entry-count-cli-02.log`。 |
| A08 阶段与公开键 | LOCAL、REFERENCE、COMPUTATION、BUSINESS_BINDING 和混合运行按实际阶段报告。普通 inspect 用已核发布版本识别派生整理或第二层阅读，未认证的调用数保持未知。正式 v32 的六个公开键逐个实读，私有 SOURCE_MAP 拒绝。 | `runtime-p1-p5-green.log`、`p5-dedicated-stage-controls.log`、`p5-v32-ordinary-stage-red.log`、`p6-final-configured-chain-05.log`。 |
| A09 历史计划查询 | 保存的 v19、v20、v21 均以准确原计划经正式 CLI 查询为 FINISHED，同版本变更计划被拒绝。隔离配置夹具分别验证 QUEUED、FINISHED、FAILED 及错版本归属。 | `exact-plan-inspect-results.json`、`p6-final-configured-chain-05.log`。失败态由隔离存储按真实状态转换生成，未发 Provider。 |
| A10 显式配置与 Skill | 能力发现列出已可调用来源菜单；所属任务可查，错任务拒绝。manifest 摘要不匹配在排队和 Provider 前给出安全具名原因。 | `p5-manifest-real-v2-green.log`。配置仍需明确提供。 |
| A11 确认请求上下文 | 捕获的请求带原请求 ID、准确页面、HTTP 和源正文。同页两个确认请求各有用途。缺身份和错页产生可定位缺口。 | `p1-formal-retained/`、`p1-p4-p5-acceptance-green.log`。 |

## 历史守恒与环境

- 本轮新增业务模型调用为0。未重跑395项、客户构建或客户 JDT／源码分析。
- 受保护的11份产物复核大小和 SHA-256 一致。它们包含真实首轮、v31 目录、原答记录、覆盖、准入、HTML 和额度回执。另以原执行收据复核 v31 发布的全部五个文件，包含来源图，并确认 `WITHHELD`。原交付的四条修复、三对采用和七条组成事实由对应不可变目录及已有守恒回执保持。见 `.workspace/audit-remediation-20261105/protected-artifacts-recheck.json` 和 `historical-v31-five-file-integrity.json`。
- Java17 正式生产编译使用本地工具链及 Maven 离线。现有 `EntryCodeCollectorTest` 的不相关符号缺失阻断普通测试编译。已用实际测试 classpath 和 Java17 重新编译定向测试到正式 `target/test-classes`，再运行相同 Surefire 选择器。各组会复测共同方法，组数不可简单相加为不同用例数。
- v37 启用后的正式 Java17 编译通过，35.411 秒。随后第二层、存储、展示和 CLI 95 项定向检查通过，见 `p6-activated-production-compile.log` 与 `p6-activated-direct-02.log`。首轮复测的四种正式阶段各自通过。三个实际 Vue 语法投影用例初次因本工作树缺 `vue-eslint-parser` 而失败，使用同一锁文件的本地 10.4.1 安装经测试进程 `NODE_PATH` 重新执行后 3/3 通过。见 `p6-first-layer-final.log` 和 `p6-first-layer-vue-lock-matched.log`。
- 正式 `bin/source-analysis capabilities --format json` 使用 `target/classes` 和 Maven 运行时依赖执行通过。4,694 字节的完整 JSON 见 `p5-final-capabilities.json`。旧冻结来源路由、配置入口及默认路径的18项定向检查见 `p6-history-routing-and-default.log`。正式技术材料至首轮的已保存夹具再验通过，见 `p6-technical-to-first-layer-verified.log`。
- `p3-formal-v31-v32-08-retained.log` 验证同一隔离夹具中真实的 v12→v27→v28→v29→v31→v32 发布和 Reader。两代各两次脚本执行，共用同一隔离额度，原始历史额度保持。正式 Reader 导出的测试 HTML 已在 Codex 内置浏览器验证问题按钮、新旧依据入口、单元和起止行、独立核对及原答摘要。文件与点击回执见 `.workspace/audit-remediation-20261105/p3-formal-preview/`。
- `p3-fresh-jvm-03.log` 另从新 Java17 进程以同一冻结源码和两代实际私有日志重建四份脚本原答，逐个读取六项公开产物，拒绝私有来源图，导出 HTML 与同次直接 Reader 结果逐字节相同。该 HTML 的当前／历史依据实际点击回执见 `.workspace/audit-remediation-20261105/p3-fresh-browser/`。此验证使用正式 Publisher、Store 和 Reader。
- 启用后相同新 JVM 验证再通过，Surefire 11.85 秒，Maven 13.681 秒。`p3-fresh-jvm-04.log` 的 Maven 测试结果为成功，外层 macOS `/usr/bin/time -l` 在读取 `kern.clockrate` 时受沙箱阻止并退出 1，因此本次没有峰值 RSS 数据。`p3-formal-retained/post-activation/` 分别保存目录来源摘要、实际 HTML 字节摘要和同次私有脚本日志。
- 旧原子修复原答的6项只读投影回归通过，见 `p6-historical-atomic-projection.log`。该夹具按历史材料验证投影与错误拒绝，现有 v34 配置祖先及其历史额度仍按各自正式 Reader 核验。
- 隔离前代夹具以实际脚本请求、原答、终态及预算快照构造旧协议，先正式发布并读取 v28，再用其准确原答位置生成 v29 修复和独立核对。新 JVM 重开 v28 至 v32，核实隔离账本共 7 次脚本启动，包括前代阅读、纠正和核对 3 次，v31 和 v32 各 2 次。`p3-scripted-predecessor-04.log` 1/1 通过。配置启动所需的前代 run 与冻结文件另行登记和验证。
- 配置式验收使用同一个隔离存储。正式 v38 首轮冻结、已登记 v11 的 v12 派生、v19→v27 通过，v27 有效目录逐值保持，见 `p3-registered-v27-01.log`。这条配置链和上述两代依据替代夹具分别计量。
- 配置式 v20→v28 和 v21→v29 使用同一登记范围和实际脚本前代。配置式 v37 从已认证 v34 起动，READ／CHECK 两次脚本启动，发布 v32。独立 CLI 读取目录、准入及 HTML，私有来源图拒绝。已核前代目录与后继有效目录逐值一致，问题 UNRESOLVED，准入 WITHHELD。第一次配置拒绝来自测试前代少填严格预算结束回执，第二次查询拒绝来自测试命令漏传准确 target。修正测试输入后同一正式链通过，生产认证没有放宽。见 `p3-configured-v37-05-exact-inspect.log`，测试用时 30.01 秒。
- 最终 Java17 正式编译 27.027 秒，23 项定向验证通过。配置贯通用例 37.95 秒，含前代准备、脚本执行及多个独立查询。六公开键和阶段均经实际 CLI 验证，普通 inspect 不恢复调用数，带计划 inspect 返回两次脚本启动和逐题处置。实际保存 v31 的独立只读查询也返回第二层阅读、FINISHED、六公开键和未知调用数。见 `p5-v32-ordinary-stage-compile.log`、`p6-final-configured-chain-05.log`、`p3-configured-v37-final/`、`p6-v31-final-stage-inspect.json`。
- 配置式 READ 的实发提示、Schema、原答分别为 3,717／8,952／252 字节，CHECK 为 3,962／9,526／222 字节。独立 CLI 导出的只读测试 HTML 为 96,144 字节。另一个两代引文替代夹具独立导出且点击验收的 HTML 为 98,272 字节。两份 HTML 分别对应各自的验收范围，不能互用原答或摘要。
- 实际业务语义、自动生成配置、全面历史迁移及完整395项不属于本轮验证结论。客户规模的峰值 RSS 和重复读取次数没有本轮实测。旧 v12／v30 逐件重放和物理存储损坏覆盖保留在[待办](../supplements/evidence-to-ontology-improvement-backlog.md#live-second-layer-production-gap)。
