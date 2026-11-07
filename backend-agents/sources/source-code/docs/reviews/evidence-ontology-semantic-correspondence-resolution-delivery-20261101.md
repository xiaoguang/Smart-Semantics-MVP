# 记录表示、关系比较与查询控制：有限实施交付

## 结论

本轮G0—G5完成有限实施、正式发布、独立重开与指定交互核验。没有新增业务、开发或审阅模型调用，没有395派发、重新分析源码或手写业务答案。七项跨来源语义决定仍未采用；不把工程交付写成七项业务均已审定。

正式运行：`analysis-run:ddc3ab43281e10e5d73387a06c7f99b045c7fd9b57613c71244bf5b364273e6e`，producer-v15 / recipe-v5 / config-v22，原五文件family-v2。输入为原已签v11、真实原答、原adoption-plan-v1及已有同源材料；采用计划摘要`047f1737277813fb529265ecd72b8cc923a539e5d3ed2d096e610dab4fd8605f`保持。

- [正式目录](../../.workspace/technical-analysis-cli-20260926/stores/runs/analysis-run--ddc3ab43281e10e5d73387a06c7f99b045c7fd9b57613c71244bf5b364273e6e/steps/07-repository-knowledge/modules/06-ontology-catalog-publisher/ontology-catalog.json)。
- [实际导出单文件HTML](../../.workspace/ontology-semantic-correspondence-resolution-implementation-20261101/delivery/业务本体全景-记录对应与操作分面-20261101.html)：4,916,814字节，SHA256 `22eab9d519a02f5e45cc327c66d7522a7c533d15f588922d49716b608bf7fed9`。逐字节等于独立artifact的原始stdout，没有导出后修改或拼接旧图。
- [守恒回执](../../.workspace/ontology-semantic-correspondence-resolution-implementation-20261101/formal-results/conservation.json)、[实际字段差异](../../.workspace/ontology-semantic-correspondence-resolution-implementation-20261101/formal-results/actual-field-diff.json)、[点击回执](../../.workspace/ontology-semantic-correspondence-resolution-implementation-20261101/delivery/ui-verification.json)。

## 实际解决了什么

| 部分 | 程序实际结果 | 保留的边界 |
| --- | --- | --- |
| 当前主单表示 | 原始与整理主单的准确原答/实体路径、显式父链及已审状态闭合，一个根表示对应生效；商品、调出仓和调入仓三边显示到同一当前调拨单 | 不与旧“调拨出库单”按名称合并；两种明细未宣称语义同一 |
| 明细与字段 | 图折叠到父，但关系物理from、lineRef及字段所有者保持；主单可点已有明细，原始观察可回查 | 不把明细字段说成主表字段；原始明细空properties不伪填 |
| 属性观察 | 按准确所有者和字段组织5组观察；dh.sub_type两份、dh.status两份分别展开，原条件和状态保留；subType请求参数单列 | 不删除canonical属性或提高未审状态，不声称所有历史重复都已消除 |
| 关系比较 | 四目标保存40份候选的字段/操作对照、原提案与资格原因；严格已审机械形状可识别SAME/COMPLEMENTARY/DIFFERENT，实际四目标均UNRESOLVED | 不自动采用新SAME或将未证明同一写成不同；财务原边与新边继续分别保留 |
| 查询控制 | 三个查询各20片段，WHERE、JOIN、可选筛选保持；每查询4排序片段和1分页片段单列，含嵌套order方向 | 查询条件不是保存/审批前提；不声称完整动态SQL、Java状态或调用到SQL已获证明 |

四条修复分别保持：付款明细`billId→id`及最终欠款回写；调拨明细`material_id→商品.id`、`depot_id→仓库.id`、`another_depot_id→仓库.id`。五个端点采用和原5 APPLY / 7 DEFER / 0 REJECT未变。

## 七项未决为什么没有强行关闭

- 三项库存旧父类型：页面和Java明确转发subType，查询按参数过滤；旧父类型另有“出库”范围。已有链没有证明两者范围相同。当前父关联已保留，未对应旧父不代表明细没有父。
- 财务旧关系同一性：原Luna曾提出同一，但旧引用的准确命名空间、完整范围/条件及资格尚未闭合，不能只凭`l91`或同一欠款字段采用。
- 三项库存旧关系同一性：补齐了真正旧候选，但旧答未审读这些新候选。当前是查询标识和名称，旧关系含保存商品/仓库引用；可以列出读取/写入线索，不能冒充已有互补或同一审定。

缺审阅、范围未证和程序受限分别保留，不把它们统一归因于模型能力。没有重新调用模型以消除待核标签。

## 修改与直接验证

仅7个既有生产Java、既有v6模板和2个相关测试文件；无新生产类。接点为SemanticCompletion、Import、Publisher、Renderer、ArtifactReader、ConfiguredRuntime及AtomicCanonicalPublicationEngine。新分支版本化，旧v14 complete算法文本保持，旧合同/原件不改；Python只做私有测量及守恒核对。

48项直接JUnit通过：SemanticCompletion 22、Renderer 16、SeparatedBusinessViewPlan 6及4个准确Import测试。保留RED/GREEN日志，覆盖修正目标不能当子实体身份、不同原答不能合并、已有端点不能被另一个根表示消费、未审根不能代表原始记录、条件/参数保留、无关查询不得重分类属性，以及graph的relationKey/recordRef/nodes/nodeRefs实际形状。仅定向Java17编译和相关测试，未跑全仓。

22项守恒断言通过：旧v6前缀69定义/191关系/1565记录逐项相等；当前78定义/195关系/1578记录和27主对象保持；605属性/146维度、23语句/36见证保持。原件memberEvidence、dispositions、aliases、来源basis、handoff及采用摘要相等。新派生的三个查询filters仅有已声明的控制分类补充，四修复端点、连接、条件和业务状态均保持。

20项指定UI核验通过：四字段实际详情、主单/明细/原始观察导航、属性观察展开、六个原业务场景及六类箭头筛选；脚本错误0。全景38节点/178显示边，目录195关系；显示折叠没有删除关系定义。无外部脚本/样式/iframe依赖。

**仍有展示限制：** 全景密集平行线处一次指针点击命中相邻边。进入准确业务范围后逐条点击、或对准确图元素按Enter，均得到正确各自字段。已记backlog，未重做v6布局；不能将指定UI用例通过写成全图命中已解决。

## 正式链路与计量

| CLI JVM | 实际状态 | 秒 | 峰值RSS十进制GB |
| --- | --- | ---: | ---: |
| start，512MiB堆 | 已生成QUEUED；计量包装因沙箱sysctl拒绝返回1，未重启 | 1.650 | 缺测 |
| execute/publish，2GiB堆 | FINISHED，五文件安装 | 14.043 | 2.336 |
| 独立artifact，2GiB堆 | 新进程核验后导出HTML | 38.861 | 2.411 |

本轮恰好3次正式CLI JVM；直接JUnit和小型预览另计。`coverage.execution={modelStarts:0,tasks:[]}`。独立读取仍按现有完整来源门核验，不删档案检查换速度。正常v22使用独立handoff分派，未新增逐方法运行计数器；本轮不声称取得旧链恢复次数的精确动态实测，也不把采样未见当0。

历史业务摘要仍为contract=false / CONTRACT_INVALID，与v14相同；WITHHELD及未整体采用保持。正式安装、来源核验、指定交互通过不等于第一层全部合同、业务语义或正式准入通过。

性能不是本轮关闭项。不同缓存/GC条件下的14秒或39秒不能证明整体性能改进；RSS也不等同活动监视器footprint。

## 重要避坑及后续

- targetRef可能只是修正目标，不是每个新定义的身份。财务曾出现同锚指向已采用另一端点的风险，已由直接反例和角色/端点保护拦住。
- 公开快照只能作Renderer预检，不能缺私有见证仍走Publisher；正式链路必须消费认证handoff。
- 两种真实graph引用形状都要支持，边和节点引用共同更新；只改边会让明细残留为主节点。
- 父表示对应不等于旧父类型同一，更不等于两份明细相同；保留原始记录和来源观察。
- 继续开放：七项语义采用、原始/整理明细同一性、全图密集命中、全域属性去重、复杂动态SQL/完整算法、全范围语义和性能。未来扩展查询控制时还须覆盖“相同test出现在独立WHERE和排序块”的作用域反例，不能把本批支持形状扩大成通用动态SQL分类器。

完整原答、请求、原采用计划、G0证据、构建及原失败诊断均保留在本轮.workspace，不清理历史数据。
