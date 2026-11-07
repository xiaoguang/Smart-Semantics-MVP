# 库存身份、条件和显示：零模型实验源码

这是[对象边界设计9.6.4](../../business-view-derivation.md#inventory-membership-condition-display)的有限实验，不是已接入生产的整理合同。结果见[交付报告](../../../../reviews/evidence-ontology-inventory-zero-model-delivery-20261103.md)。本目录保存与实际执行逐字节相同的适配及测试代码，不包含真实原答、客户源码、运行配置或最终HTML数据。

## 实际输入与输出

输入是正式只读CLI认证取得的v27目录、目录内两个未决对象槽、准确旧raw、V已有解释隔离及各自摘要。第二层只处理这份第一版本体和相关记录，不恢复395任务或旧全历史。

`InventoryZeroModelExperiment.derive`为纯函数：按准确引用选择SUPPORT对象、拆分原条件的操作上下文、沿已存在正式关系建立查看入口，保留已有解释隔离。它不按名称/外键判父，不作新业务判断。输出为独立`inventory-membership-zero-model-result-v1`容器：`sourceCatalog`原样嵌入，实验资格在`zeroModelInventoryReview`，不把新字段塞进旧v27正式合同。

显示直接调用当前生产`OntologyReviewedCompositionPresentation.html/reading`。原v6数据、模板、对象和边不变；`display-extension.html`仅标识辅助角色、追加沿原联系的查看按钮和条件上下文。原67图逐图对照、真实点击、四条修复及三对采用保持。当前没有仓库—序列号直接关系，程序保留该建议，不创建新边或入口。已有关系的审阅/采用资格原样保留，出现入口不等于获得新的VERIFIED状态。

## 文件职责

- `InventoryZeroModelExperiment.java`：校验已固定文件摘要、选择当前数据、纯投影并复用生产阅读/渲染；没有Provider。
- `InventoryProjectionNegativeChecks.java`：只在内存修改真实夹具，覆盖摘要表示、错指针、错范围、已有父保护、重复ID及名称不驱动端点。
- `projection.test.cjs`：原业务数据、条件、原图、七事实及HTML同源检查。数字仅为本夹具期望，不进入通用算法。
- `display-extension.html`：既定v6上的有限辅助标识和详情扩展；不更改箭头几何/点击规则。
- `browser-check.cjs`：本机隔离Chromium对照原生产HTML并实际点击。

## 复用方式和边界

运行材料不在Git仓库，必须显式提供已认证来源及准确引用。`inputs.json`声明sourceRun/baseCatalogSha256、原raw目录和V视图摘要；不能从邻近目录猜来源，也不能自填“已验证”标记代替正式Reader。真实文件摘要核对与纯函数结构测试是不同的门。

使用已有Java17依赖，无新增解析器或运行框架。以下变量由本机配置提供，不把JDK、凭据或本机路径写入代码：

```bash
"$ONTOLOGY_JAVA17_HOME/bin/javac" --release 17 -proc:none -cp "$ONTOLOGY_RUNTIME_CP" -d "$EXPERIMENT_DIR/classes" InventoryZeroModelExperiment.java InventoryProjectionNegativeChecks.java
"$ONTOLOGY_JAVA17_HOME/bin/java" -Xmx384m -cp "$EXPERIMENT_DIR/classes:$ONTOLOGY_RUNTIME_CP" org.sourceanalysis.app.analysis.knowledge.InventoryZeroModelExperiment "$EXPERIMENT_DIR"
EXPERIMENT_DIR="$EXPERIMENT_DIR" node --test projection.test.cjs
PLAYWRIGHT_MODULE="$PLAYWRIGHT_MODULE" EXPERIMENT_DIR="$EXPERIMENT_DIR" node browser-check.cjs
```

启动前需完成正式只读认证、保留原件及模型账本快照；仅编译本目录的两个实验类。`ONTOLOGY_RUNTIME_CP`必须使用正式生产classes和已有依赖，不以实验目录覆盖生产类。浏览器只允许本机HTTP地址，原始HTML与新副本均由同一当前生产函数生成。

旧`valueSha256`对的是规范JSON值，包括字符串引号，不是裸字符串UTF-8；原错误启动日志保留，修正适配后负例检查通过。不得修改旧摘要“兼容”错误实现。

## 未证明的部分

本实验没有新增库存父归属、组成条件结论、仓库—序列号关系，未发布新的正式五文件，也未验证新Luna合同。库存3/3历史保持；当前新增授权为0。正式迁入仍须同步合同、采用、发布和独立重开，不能仅复制HTML或把此容器当v27导入。
