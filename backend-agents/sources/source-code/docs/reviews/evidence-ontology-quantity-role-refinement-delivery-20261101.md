# 量与指标说明、关系角色整理：有限正式交付

## 判定与正式实物

批准范围已完成，G0、直接反例、生产接线、正式发布、独立重开、七图实际点击及原件守恒均通过。不是新一轮业务识别或全局判同；新增真实模型/子代理调用0、395派发0、源码分析0。

- 最终run：`analysis-run:8c3e7af3bef56fbcf772276df8ce5ee1baebbe9cf75c14c8236176fdcd2852ba`。
- [实际生产导出的单文件HTML](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/delivery/业务本体全景-单量说明与角色整理-20261101.html)，5,508,462字节，SHA256 `3d20d4766f9a37885f7e4b4301eebad68d6961becd8f966d04b9670221458589`。与独立CLI stdout逐字节相同，未在导出后写入业务答案或拼旧图。
- [结果与来源守恒](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/delivery/conservation.json)、[v6原件对照](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/delivery/v6-reference-conservation.json)、[实际点击](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/delivery/ui-checks.json)、[G0核源](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/g0/audit.json)。
- 目录/覆盖/来源/日志/准入仍用原五文件集合，producer-v22、recipe-v12、scoped-reference-rule-v3、evidence-v2、对应报告v6；旧规则/旧数据严格读取。plan-v15/config-v27外层未虚升版本。

## 实际改善

四个阅读副本从准确原答、原审阅和唯一SQL输出自动取得单量字段，原始载荷不改：

| 原记录 | 本次正式阅读结果 | 保持边界 |
| --- | --- | --- |
| q146 | `sum(di.oper_number)`；明细录入单位 | 未宣告跨操作单位已统一换算 |
| q147 | `sum(di.all_price)`；源码未声明币种 | 不再把数量与金额共同说明当本量公式/单位 |
| m51 | 原正确数量公式保留；单量单位恢复 | 原操作数、归属及原候选状态不变 |
| m52 | 原正确金额公式和q147输入保留；币种未声明 | 同名基础量/指标不因此合成一条 |

共同多输出说明另存、可展开。单位显示是既有模板详情中的普通一行；公式、单位和原共同说明分别可见。正式JSON保存fieldOverrides及出处，HTML/Markdown使用同一前像核验和阅读投影；原答和原始catalog仍可取原值。

七图共14条图内重复连线折叠：每图l247两个字段角色分别组织到已存在的调出/调入代表。使用准确图、持有者、目标、物理字段、有序路径及相同可用外部状态，不按名称/同端点/共表合并。21个角色说明、14份共同约束面向是阅读组织，不是35条新业务关系。原195条关系全部留存；原成员可展开追溯。l254原模型CONFLICT_REVIEW及图中原边继续保留，源码VERIFIED面向不自动变成整条模型采用。

字段引用、业务推进、查询观察、动作与约束仍区分；保存/查询条件分操作保存，不拼AND。q147→m52及其他owner/input边、不同角色路径均不参与错误折叠。

## 保护与验收

- 107项相关直接检查通过：102项主链及5项旧版边界；只运行覆盖此次修改的测试，没有全仓套件。14个新增用例覆盖精确输出/单位、前像拒绝、独立兄弟、角色/路径/字段、外部冲突、XML不支持、HTML/Markdown及通用中性夹具。
- 247项守恒检查通过；所有67图逐项比较。仅七图14条授权成员边减少，其余字段、边、顺序及节点精确保持。
- 原78对象、195关系、1578记录及所有旧对应/采用/表示决定完整不变，四修复、三对已采用联系及既有23增量不变；原WITHHELD/CONTRACT_INVALID保留。
- 指定v6的69对象、191关系、1565记录逐项原值可追。v6本身已有的共同说明混写被纠正到阅读副本，不将v6当绝对业务真值。
- 17份受保护实物、86份旧compiled文件保持；3654份签名归档共3,050,064,041字节逐文件大小/SHA256重核无漂移。冻结源码见证与真实原答捕获核验继续保留，不省略来源来换性能。
- 七个图（全景、b-d556、b-d559、b-d604、b-d605、b-d608、scenario-transfer）真实鼠标点击共468项通过，JavaScript错误0。核字段、两角色、操作面向、原成员、明细、路径、四修复、量/指标公式与单位、共同上下文、目录按钮及六类箭头筛选。没有用程序直接调用show来冒充点击。
- 不使用新模型、名字启发式或手填业务后像。生产处理是Java；私有Python仅计量/只读核对/文档归集，Node仅浏览器点击，不承担业务判同或生成答案。

## 实际文件范围

本轮相对批准基线仅7个既有生产Java、1个原模板、2个既有Java测试有源改动，未增加生产类/解析器/运行框架：

- [OntologyRelationSemanticCompletionTest.java](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletionTest.java)
- [OntologyBusinessViewRendererTest.java](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewRendererTest.java)
- [business-view-v6.html](../../src/main/resources/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html)
- [OntologyBusinessViewImport.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewImport.java)
- [OntologyCatalogPublisher.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java)
- [OntologyCatalogRenderer.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java)
- [OntologyRelationSemanticCompletion.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletion.java)
- [OntologyArtifactReader.java](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java)
- [OntologyConfiguredRuntime.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)
- [AtomicCanonicalPublicationEngine.java](../../src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java)

所有临时构建、正式命令、请求配置、原输出、JFR、诊断、失败及截图在[本轮工作目录](../../.workspace/ontology-quantity-role-refinement-implementation-20261101/)保留。老v21类/资源、当前初版v22的classes与修正前HTML均保留，不更改旧配置摘要。

## 真实计量及失败记录

| 正式CLI | 退出码 | 秒 | 峰值RSS GB（十进制） |
| --- | ---: | ---: | ---: |
| execute-v22 | 0 | 33.453 | 2.145 |
| execute-v22-visible | 0 | 33.512 | 2.134 |
| independent-html-v22 | 0 | 91.25 | 2.359 |
| independent-html-v22-visible | 0 | 77.836 | 2.361 |
| start-v22 | 2 | 1.479 | 0.117 |
| start-v22-final | 0 | 36.105 | 2.214 |
| start-v22-visible | 0 | 33.008 | 1.731 |

最后组三步合计144.356秒，所有正式命令2GiB堆，峰值RSS2.361GB。RSS含堆外/本机部分，不等于模型上下文或证据输入大小。此轮不是性能优化，不从一次路径宣布GB级收益。

正常目标三CLI；本次实际六次完整CLI及一次配置预检拒绝。原因完整记录：第一次私有配置误指不存在的新journal，在材料准备前拒绝，随后恢复既有库；第一次正式导出后，浏览器揭示单位虽在JSON正确却没有可见单位行，补既有模板后按新摘要重新三步。不是重新调用模型或派发395。

浏览器首次在沙箱内因Mach端口权限无法启动，改用受控本机浏览器完成。受限环境也不允许ps进程列表；本轮峰值来自各自独立子进程的resource.getrusage，不以系统总占用作证据，未检查或终止其他Java进程。两个点击脚本假设也保留为失败收据：页签索引误取HTML的effectiveCatalog而不是根级；把基础量共同说明的固定词当所有指标的说明。均按实际接口修正核验脚本，未改业务数据配合通过。守恒辅助脚本按实际发布包装、可选公式覆盖、图中现有约束边、归档rootId/relativePath读取；这些不是新业务缺证。

## 通用机制与未解决项

关键机制已写入[拥有设计](../modules/evidence-ontology/business-view-derivation.md#量与指标说明关系角色整理待实施薄设计)及[验证计划](../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施量说明归属与关系角色整理)：前像在显示规范化之前核验；正确公式不重复覆盖；共同上下文与单量字段分离；同图/同物理角色的有限组织；原外部冲突不被来源facet冲掉；真实界面而非仅嵌入JSON验收。当前样本和替换名称/中性字段的直接反例都通过，不含采购/库存名称分支。

继续保留：全局本体/关系SAME、l254整条模型冲突、未审同名副本、未知币种/跨单位可比性、原答单位字面量的独立语义审定、完整调用→SQL/算法证明、整体内存与耗时。不同角色、基础量与同名指标的分别显示不是可直接删除的重复。CLI摘要沿用旧COMPUTATION名称，而coverage实际tasks=[]，本轮未改摘要协议。

正式工程、当前有限业务阅读整理通过，不等于整个历史395项语义或正式准入通过。全原答与未迁实验设计、结论/效果/失败继续保全，见[迁移保全索引](../modules/evidence-ontology/experiment-document-migration-map.md#未迁实验的结论效果与原件保全)；原索引快照与更新索引均保存，不把文档迁入当生产已完成。
