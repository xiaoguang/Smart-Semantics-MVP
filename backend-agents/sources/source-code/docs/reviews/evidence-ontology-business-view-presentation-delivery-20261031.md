# 关系展示薄整改：正式导出与点击验收

## 结论和范围

本轮限定展示整改已完成。只修改两个生产Java类（OntologyCatalogRenderer、OntologyArtifactReader）、既有business-view-v6.html和一个直接测试类。没有修改Import、Publisher、Planner、Atomic、Provider、模型合同、原答或五文件。没有新增运行、发布或业务结论，没有调用开发/审阅模型，也没有重跑395项。

输入始终为producer-v13的正式结果：`analysis-run:2b6943d185b21b180b57914b483d7fcb9337ccc7a258581f97cfc850be4137a0`。通过原CLI的`artifact --key ONTOLOGY_VIEW_HTML`独立读取、保留既有来源和全档案核验，导出单文件；交付文件与最后一次CLI stdout逐字节一致。

## 当前实现

- 六类样式来自已经保存的relationFacet：业务承接、字段引用、人员与往来方、动作与结果、审核与办理条件、观察与统计。引用与观察虚线，承接较粗，颜色由同一展示元数据供SSR及交互消费。无可靠facet的四条关系保持未分类，不根据名称猜测。
- 旧flat与新nested方向都进入展示。只有明确保存的business/flow方向用于业务推进；reference方向单独说明。裸from/to不能被升级成字段引用。保存的有序路径不反转、不消重。
- Reader保留原有fresh核验wrapper；Renderer核采用计划SHA和handoff checkpoint，再从该已核上下文取得私有派生视图的准确原记录身份，关联真实回执。公开目录刻意不含originalRecord，不能用它猜映射。程序只增加12行展示摘要，不采用新决定，不读可变外部计划。
- 主界面将端点对应、所属主单、旧关系同一性及原候选/源码核对/正式准入分开。原NOT_ADOPTED仍可在折叠的原始状态内查看，未被改成ADOPTED。
- 现有曲线以有限控制点避开节点及文字宽度，箭头端点在矩形边界外。此修正解决已实际复现的“点击付款关系却进入仓库”，不改节点布局规则或任何业务端点。

## 验证实物

直接检查：四个新增反例先RED，最终12项直接JUnit全部通过；JS语法检查及四个当前源码几何回归通过。只运行当前Renderer相关用例，没有全仓测试。

正式HTML共做四次只读导出；首份状态摘要未正确交接、第二份实际点击命中仓库、第三份仍存在长标签遮挡，均保留原输出和测量，未覆盖原正式数据。最终导出耗时38.928秒，Xmx2g，峰值RSS2,302,177,280B。该数字不是内存优化完成的证明。

最终浏览器验收绑定交付SHA：

- 七个正向筛选逐一点击，边数为21、36、54、22、10、31、4，类别和实际SVG颜色/虚实对应；空筛选显示0对象/0联系。
- 六个业务场景均能切换，保留八个筛选入口，显示边的双方均在当前画布。
- 四条修复关系均以鼠标点击可见文字进入准确卡片：billId、material_id、depot_id、another_depot_id分别可见；准确显示5 APPLY及7 DEFER。
- 旧调拨的调出/调入仓库两条可见关系标签分别点击，打开各自角色卡，未错位。
- 采购关系分别显示“请购单→采购订单”的业务推进与“采购订单→请购单”的字段引用；连接字段、约束、动作和结果保留。
- 点击采购订单能看属性及采购订单商品行，再点击商品行能看数量、单价、来源标识等既有属性。浏览器未捕获错误或警告。

有限点击不等于任意规模、任意SVG组包围盒中心或全域业务语义均已验收。未做新的SAME或按名称合并。

## 守恒

最终HTML内所有原有数据字段与上一正式HTML逐项相等，只新增relationPresentation、relationStyles、viewAdoptionByRecord三项展示元数据。78定义面向、27主对象、195关系、1578记录、605属性、146维度、40画布节点及178画布边保持。23增量/36见证包含在原字段逐项相等检查中，没有另行改写。四条修复全部保持。

六个正式五文件/receipt及三份选定原件/引用，共九个文件，物理SHA前后相同；其他全部原答和档案仍由既有正式fresh来源链核验。本轮没有写入这些原件。

| 面向 | 数量与状态 | 当前含义 |
| --- | --- | --- |
| 端点对应 | 5 APPLY | 已在视图中连接到准确旧定义；不升级原候选整体采用 |
| 库存父归属 | 3 DEFER | 当前观察保留，不补挂缺证的旧出库父 |
| 旧关系同一性 | 4 DEFER | 不据此合并旧关系；四条修复仍显示 |

四个未分类facet、历史属性重复、缺证父归属、旧关系同一性和性能义务均未被本轮关闭。

## 交付位置与可复核回执

根目录：`.workspace/ontology-business-view-presentation-20261031/`。

- `delivery/业务本体全景-六类关系与分项状态-20261031.html`：5,134,917B，SHA256 `e68b09437b2c05a6cf295494a0cdba096ee6c65e71b19181f3b68be87b5a121c`。
- `formal-results/presentation-html-delivery/`：实际命令、stdout、stderr、JFR和资源测量；其余三次导出保留于同级目录。
- `direct/green-renderer.log`、四份red日志、`geometry-check.json`：直接验证。
- `direct/conservation.json`、`direct/ui-verification.json`、`direct/final-source-manifest.json`：守恒、实际点击及源码绑定。
- `baseline/immutable-inputs.json`及三生产文件前像：保留原件与变更边界。
- `delivery/采购联系双方向.png`、`关系分项采用状态.png`、`六类箭头与业务推进.png`：实际界面截图。

所有HTML均为正式Reader/Renderer的实际输出，未手工拼旧图，未将展示改善当作新增语义采用。
