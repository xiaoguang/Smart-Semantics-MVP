# 跨来源范围、计量边界与生效条件：有限生产交付

## 判定与实物

批准的G0、T、U、E、V已完成；工程接线、原有成果守恒、正式发布、独立重开及实际点击通过。未新增业务答案，不等于全局本体判同、单位换算或库存完整算法已经正确。

- 正式run：`analysis-run:3d0da4d0cee54bc6f7a54909759211cda81a3a9fcff2d52a381b2f7525cda3ca`。
- [生产CLI实际导出的单文件HTML](../../.workspace/ontology-identity-unit-effect-implementation-20261101/delivery/业务本体全景-范围与生效条件-20261101.html)，5,550,856字节，SHA256 `2389532ac9f89611285e9c801df7af3810e2261f8e476993aeeb50053f2e05b7`。与独立CLI stdout逐字节一致，未后处理业务数据、拼旧图或按名称合并。
- [G0原件核查](../../.workspace/ontology-identity-unit-effect-implementation-20261101/g0/audit.json)、[正式结果/原件守恒](../../.workspace/ontology-identity-unit-effect-implementation-20261101/delivery/conservation.json)、[v6逐记录对照](../../.workspace/ontology-identity-unit-effect-implementation-20261101/delivery/v6-reference-conservation.json)、[500项实际点击](../../.workspace/ontology-identity-unit-effect-implementation-20261101/delivery/ui-checks.json)。
- 新增业务/开发/审阅模型及子代理调用0，395/2314派发0，源码分析0；原任务与三次额度未重置。

## 实际结果与保留边界

| 主题 | 本次程序实际产生的说明 | 没有升级的结论 |
| --- | --- | --- |
| 已采用表示对应 | 从准确原决定、两端前像、原答锚复用1项表示对应 | 不是新全局SAME；同名、共表或同端点不构成判同依据 |
| 库存父范围 | 1次共用核对分别保存“查询用途在既有类型范围内”和“完整业务类型等价尚未审定” | 三对字段读写仍已采用；不能把只查调拨的用途等同于全部出库/调拨业务类型 |
| 四项量/指标 | q146、m51保留操作数量公式及明细录入单位；q147、m52保留金额公式及币种未声明；来源公式与可比性分栏 | 4项均为MEASUREMENT_BASIS_MISSING；没有统一单位/范围或币种的真实正例，自动判可比未启用，未默认人民币或换算数量 |
| 七项关系面向 | l7、l247、l252、l253、l254、l275、l276的既有非空已审连接/条件面向可读；保存校验、字段引用和查询分开 | 局部面向可用不代表整条原模型已审或正式准入 |
| 查询生效条件 | l275/l276保持调入/调出方向；原XML片段显示basic_number，forceFlag守卫仍为可选原if条件 | 不改成所有库存必须先审核；未把查询贡献当实物交接、持久化完成或撤销成功 |
| 原模型冲突 | l254与l275的CONFLICT_REVIEW单独保留，当前源码面向正常显示 | 不静默修改原答、清除整条冲突、提升WITHHELD或历史CONTRACT_INVALID |

XML只投影已核范围中的显式if及父条件路径；每项保留sourceRef、bodySha256及xmlNodePath。不同查询片段仍各有出处，不拼成同一AND或完整调用→SQL证明。include未展开，choose等未支持结构不冒充闭包完整。两张查询卡actions虽标VERIFIED但内容为空，因此NOT_APPLICABLE；没有生成库存写入或反向处理动作。

## v22与v6保全

193项守恒检查通过：v22全部78对象、195关系、1578记录及有序载荷、完整presentationData、67图全部节点/边/顺序逐项相同。仅原报告版本变为v7并增加三个评估数组。四条修复、三对采用、四量阅读投影、七图14条角色折叠、23项既有增量及36处见证均随原数据保持，非目标边、不同仓库角色、计算输入、重复操作数和原状态不变。

指定v6的69对象、191关系、1565记录全部仍在，逐条载荷未变；后继已有四修复等保留，不以v6旧记录数限制正确补充。21份保护产物、91份旧编译资源摘要保持；签名归档3,654项共3,050,064,041字节流式核验无漂移。原实验设计、原答、失败、旧HTML和旧classes未删除或改写。

## 代码、合同与验证

仅7个既有生产Java、原v6模板、2个直接测试文件有本轮差异：

- `OntologyBusinessViewImport`：v4完整继承v3选材/核源/角色能力；独立从签名原件准备有限事实，私有G0不作为生产输入。
- `OntologyRelationSemanticCompletion`：原图和旧采用先保真，再追加类型范围、计量边界、操作效果评估；复用既有DOM，不引入解析框架。
- `OntologyCatalogPublisher`、`OntologyArtifactReader`、`AtomicCanonicalPublicationEngine`、`OntologyConfiguredRuntime`：同步producer-v23、recipe-v13、rule-v4、evidence-v3和五文件门；旧版本准确读取。
- `OntologyCatalogRenderer`及`business-view-v6.html`：HTML/Markdown/正式结构化结果共用报告v7；保留原布局、六类箭头、筛选、对象属性/明细与关系详情。

plan-v15/config-v27外壳不变；新资源以新摘要冻结，未修改历史配置接受漂移。实际正式配置准备4量、5角色、1已采用表示及7关系面向；模型tasks为空。

120项相关直接检查通过：119项主链/旧版选择检查，加1项计量缺证与XML未支持分离回归。首批继承、评估、XML和消费者反例先观察失败后修正；后补回归单独计数，不冒充先失败证明。未运行全仓套件、Maven整库构建或客户构建。

七图500项真实鼠标检查通过，含准确边键/方向/角色/字段/路径、四修复原成员、明细、量公式/单位、可比边界、限定类型范围、查询守卫、保存拒绝条件、查询动作不适用与历史冲突分栏。无JavaScript错误。首次浏览器启动被沙箱MachPort权限拒绝，环境失败原件保留；其后本机Chromium实际点击通过，不以DOM常量检查代替点击。

## 实际执行成本与环境边界

| 正式CLI | 耗时 | 峰值RSS（十进制GB） | 结果 |
| --- | ---: | ---: | --- |
| start-v23 | 30.701秒 | 1.820 | QUEUED；新配置冻结 |
| execute-v23 | 32.331秒 | 2.067 | FINISHED；五文件发布 |
| independent-html-v23 | 80.754秒 | 2.428 | 新进程核验并导出完整HTML |

合计143.786秒，三次正式大Java均2GiB堆、串行；此外有具名定向编译和单元反例启动，失败/空选择/编译错误日志均保留，未算成功检查。没有再启动大Java补图。该路径与v22最后一组三步144.356秒相近，本轮不是性能优化，不据此声称整体内存已经解决。

使用定向编译的真实生产CLI及既有暖依赖，旧classes未覆盖；JFR、命令、stdout、计量、实际请求配置与所有失败保存在[本轮目录](../../.workspace/ontology-identity-unit-effect-implementation-20261101/)。未增加旧链方法级计数，不把封存语义交接路径核对冒充精确恢复调用次数。作者自审，没有新增独立模型审阅。

## 继续开放

- 库存完整父类型等价：已有资料但缺适用范围的已接受审阅；不以查询子范围代替。
- 跨来源全局类型/关系判同：本轮只复用既有表示对应，未开放自动SAME/全引用重绑。
- 统一单位、粒度、转换与币种声明：依据不足，自动可比分支关闭；原答单位字面量回取不等于单位语义审定。
- 完整查询include闭包、精确调用→SQL、库存写入/撤销与完整算法：不能由本批局部片段证明。
- 原l254/l275整条模型冲突及历史CONTRACT_INVALID/WITHHELD：原样保留。
- 整体内存/耗时及旧CLI摘要COMPUTATION标签：本轮未扩大整改。

这些边界已写回拥有设计、验证计划及Backlog。工程通过、有限面向通过、全部业务语义正确分别报告。
