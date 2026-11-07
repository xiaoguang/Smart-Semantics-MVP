# 独立来源资格与读写对照：有限正式交付

## 结果

本轮用户授权的来源读取/封存包装、独立核源和保守读写对照已实施，正式发布、新进程重开和实际HTML点击通过。未重跑395项，业务/开发模型及代理调用均0，没有手工补业务答案或按名称合并。

三条指定库存旧关系`l7/l252/l253`，旧Luna原答→实发源码→冻结范围与当前XML来源分别核验通过，不再因无SAME提案、正文不同或旧小读取门而丢失来源。原目标仓条件引文少空格的问题独立保留。三项父范围及三项库存旧关系的同一/互补仍未决，未强行判同、未新增采用。

## 正式实物

- sourceHandoffRun：`analysis-run:e531a9a7f23a90e2a19f8876503d655c4a14f9e1b0453da96fa2ca66502fc255`。
- derivedRun：`analysis-run:77a72993ef7d6d335937c0e093ce0a7227ac79ed53f42ba88a6b31d0eec138c6`。两者分开记录，没有沿用旧conservation误填的父run。
- 版本：private plan-v12/config-v24、recipe-v7/producer-v17、分项correspondence-v3。沿原五文件及public artifact/Agent接口；旧v16/v2严格分派保留。
- 正式导出的[单文件HTML](../../.workspace/ontology-independent-source-qualification-implementation-20261101/delivery/业务本体全景-独立来源与读写对照-20261101.html)，5,217,349字节，SHA256 `991522f5e5133cdd52a1cf7a4c5e92c04a845aaa6e99adc95cbc4e1a5de8b1cf`。
- HTML逐字节等于最后一次独立artifact stdout，没有导出后拼接旧图或手工添加关系。
- [守恒回执](../../.workspace/ontology-independent-source-qualification-implementation-20261101/formal-results/conservation.json)、[实际点击](../../.workspace/ontology-independent-source-qualification-implementation-20261101/delivery/ui-checks.json)和[最后核对](../../.workspace/ontology-independent-source-qualification-implementation-20261101/delivery/verification.json)保留。

## 改动位置与作用

只改7个既有生产Java、原v6模板及2个直接测试，没有新顶层运行/解析框架：

| 位置 | 实际变化 |
| --- | --- |
| OntologyBusinessViewImport | v17独立核源；封存成员准确寻址、请求/raw核验、包装跟随；Jackson流式选择完整哈希核验；少量冻结文件/范围验证与同次缓存 |
| OntologyRelationSemanticCompletion | 来源/父范围/引用操作/采用分项；仅补回执与原操作对照；不覆盖既有SAME/DIFFERENT或canonical记录 |
| OntologyCatalogPublisher / OntologyArtifactReader / AtomicCanonicalPublicationEngine | 新版本发送、五文件安装和独立重开分派；原答、来源及WITHHELD保持 |
| OntologyConfiguredRuntime | private plan-v12/config-v24走原refinement执行；零阅读任务，历史v23不接受v12降级 |
| OntologyCatalogRenderer / business-view-v6.html | 保持v6结构、六类箭头及对象明细；来源和操作对照按准确当前/旧关系二元组定位 |
| 两个既有测试 | 来源/包装/流式选择/篡改、局部坏引文、范围未证、既有不同决定、双合法task同原始key、private plan分派 |

## 核验

**58项直接检查通过**，只选择本次相关的SemanticCompletion、SeparatedBusinessViewPlan和BusinessViewRenderer类，没有全仓测试。source/stream/scope/plan/既有DIFFERENT保护的RED和GREEN日志保留；双合法任务同key是实现后追加的直接回归检查，未伪称另有旧实现RED。

**26项实际鼠标检查通过**：全景首屏、六类箭头；四修复关系的目录和图边点击、字段、双侧来源、展开后条件、操作卡准确归属；商品属性、单据属性/明细；原引文例外及无页面JS异常。图边按实际绘制曲线的屏幕坐标点击，没有用DOM事件派发或键盘通过冒充鼠标命中。此次准确范围内点击通过，不能据此关闭旧全景密集平行边命中问题。

与v16逐字段/数组顺序比较：`effectiveCatalog`完整相等（78对象记录、195关系、1578其他记录、原scope/scenario等均保持）；derivedView仅semanticCorrespondenceResolution改变。四修复的具体端点和`billId/material_id/depot_id/another_depot_id`字段均保持。其余派生字段、既有23增量/36见证、原5 APPLY/7 DEFER、公式与条件、源目录/原答及v16 HTML摘要保持。上述78是对象记录数，不冒称78个业务主本体；显示仍有27个主对象。

对已有40比较候选的源资格：30通过，5个预期归档成员在当前桥未接通，4个原始身份/唯一引文不合，1个物理范围歧义；没有新增模型任务或关系。指定库存三条均通过。这10个背景候选的源断点不是三条目标缺源码，更不是业务不存在；原记录不删除，NO_LINK不伪造。

### 正式调用及性能

| 动作 | 耗时 | 峰值RSS | 结果 |
| --- | ---: | ---: | --- |
| start-v17 | 3.288秒 | 未取得 | Java已QUEUED；time -l包装受沙箱sysctl权限拒绝而返回1，未重复准备 |
| execute-v17 | 39.627秒 | 2,197,413,888字节 | FINISHED、正式五文件发布；modelStarts=0/tasks=[] |
| independent-html-v17 | 81.431秒 | 2,458,214,400字节 | 首次独立重开/HTML通过 |
| independent-html-final | 72.542秒 | 2,534,932,480字节 | 补既有DIFFERENT保护后最终代码重开；输出与首次相同 |
| independent-html-delivery | 76.536秒 | 2,394,484,736字节 | 修操作卡二元组定位后的交付导出，完整Reader与新模板实际输出 |

全部采用2GiB Java堆。除首次受限time外，RSS由新鲜单Java子进程的标准`resource.getrusage(RUSAGE_CHILDREN)`记录，没有用网页内存或局部摘要收益代替整链结果。

实际为**5次正式Java启动**，没有达到原“三次有效调用”目标：两次额外独立导出分别验证最后保护修正与真实UI发现的串卡修正；没有重发模型或重新执行整批识别。全部中间日志保留。编译和直接测试另记，不当作395模型任务。本轮不宣称整体速度或GB级内存已改善。

## 重要避坑及剩余边界

1. 来源完整不等于关系同一；旧保存校验、新查询过滤分别保序保源，范围没有证明则不采用。
2. 原件大、来源映射大、模型正文大是三个问题。新归档流门不改变Provider窗口；大map只留选择项，但完整文件摘要仍核。
3. 卡片含正确字段不代表没有串卡。真实l247/l254被两条当前关系比较，首版只按旧key找操作卡，浏览器反例发现混入另一当前记录；已改按二元组定位并实际复测。
4. 折叠details的innerText不含隐藏条件；先真正展开再核可见内容。SVG组包围盒中心不一定在曲线上；此类测试选择器问题不能冒充业务证据缺项，也不能用force/合成点击掩盖真实命中失败。
5. 生产分项资格已接通；自动限定范围采用、真实不同条件互补的正式正例、SQL同test不同位置完整分类、全域语义和总体性能仍留backlog。不因本次58/26通过扩大关闭范围。

拥有设计、验证计划、模块导航和backlog已同步；旧输入/原答/失败及原受保护交付不改。
