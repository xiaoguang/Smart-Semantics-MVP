# 本体模块薄代码清理交付

**范围：** [批准计划](../../plans/evidence-ontology-obsolete-code-cleanup.md)C01—C04已完成，共删除五个便捷方法；C05—C09保持。现有本体识别、来源核验、保存／重开和默认Activity／Process路径不变。本轮不承担内存或耗时整改，不重跑395项，不新增业务模型调用。

## 代码与实际消费者

所有生产位置位于`src/main/java/org/sourceanalysis/app/`。

| 项 | 本次删除 | 实际保留路径与证明 |
|---|---|---|
| C01 | `analysis/knowledge/OntologyRefinementInput.importPrivateV2Wire` | `OntologyRefinementImport`仍调用`importPrivateV2(base, ImportReceipt)`。新复核发现原测试用字符串反射调用包装，原“无测试消费者”结论订正；只把该测试helper改为直接调用真实typed接口，原fixture、十项断言及`readCanonicalWire`不改 |
| C02 | `analysis/knowledge/OntologyDiscoveryResult.firstRound/pairRound` | record的`firstRoundResults/pairResults`保留，Publisher／Executor仍使用它们；旧工作流保存重开检查通过 |
| C03 | `analysis/knowledge/OntologyCatalogCodec.encodeUse`及专属Javadoc | 真实v2 Publisher自身组装payload；`decodeUse`、`recordUseJson`及v1编码／解码保留，v2写入／重开检查通过 |
| C04 | `runtime/OntologyRefinementExecutionContext.zeroTaskEffectiveCatalog`及专属Javadoc | `baselineEffectiveCatalog`、`requiresProvider`、来源核验及真实零任务overlay／发布保持；配置入口与canonical保存重开检查通过 |

C02—C04虽为Java public成员，其所在类型为公共Agent后的内部组合模块。这些具名便捷方法没有受支持的外部接口义务或仓库内生产／反射消费者；真实公共Agent五方法不变。未知、未登记的外部Java直接调用不在该证据范围内。

C05跨包测试桥、C06测试构造链、C07旧验证编码、C08旧响应类型、C09全局身份缓存全部保持。未删除旧v6执行、v1/v2/v3读取、提示资源或Schema类；未新增替代包装、协议版本或运行框架。

## 验证实物

执行资料统一保存于[本轮工作目录](../../../.workspace/ontology-obsolete-code-cleanup-20261025/)。直接验证复用已有Java17隔离编译／DirectJupiter运行器，重型检查串行；没有运行全仓Maven测试、客户构建或源码分析。

| 证据 | 实际结果 |
|---|---|
| [内部接口门](../../../.workspace/ontology-obsolete-code-cleanup-20261025/compatibility-gate.md) | C02—C04符合内部便捷方法删除边界；真实调用方与保留访问方法已核 |
| [冻结身份门](../../../.workspace/ontology-obsolete-code-cleanup-20261025/fingerprint-gate.md) | 四个候选外层类不在v6/v8显式class字节摘要名单中；编译不重建受保护Schema类 |
| [删除前](../../../.workspace/ontology-obsolete-code-cleanup-20261025/verification/before-cleanup/results.json) | 同一组14项全部通过：十项导入／重开、一项旧工作流、一项v2读写、两项零任务发布／重开 |
| [迁移负例](../../../.workspace/ontology-obsolete-code-cleanup-20261025/verification/typed-import-fixture/results.json) | 9/10；反射构造`ImportReceipt`把原`IllegalArgumentException`包装成`InvocationTargetException`。保留失败；改为直接typed调用，没有放松异常断言或修改生产校验 |
| [删除后](../../../.workspace/ontology-obsolete-code-cleanup-20261025/verification/after-cleanup/results.json) | 定向编译四个修改类和真实Import／Publisher／Executor／配置消费者，14/14通过；旧负例恢复通过 |
| [最终资源核对](../../../.workspace/ontology-obsolete-code-cleanup-20261025/frozen-after-verified.json) | 实际最终classpath首先加载的五个受保护class、14份prompt和四组有序v6/v8摘要与删除前逐字节一致 |
| [源码守恒](../../../.workspace/ontology-obsolete-code-cleanup-20261025/source-conservation.json)与[准确差异](../../../.workspace/ontology-obsolete-code-cleanup-20261025/implementation.patch) | 完整`src/main`仅四个候选文件变化；准确等于删除五个声明及两处专属Javadoc。测试仅一个helper变化，全部断言与fixture保持 |

准确测试选择器保存于[selectors.txt](../../../.workspace/ontology-obsolete-code-cleanup-20261025/selectors.txt)，Java17编译参数和调用方式见[原有定向运行器副本](../../../.workspace/ontology-obsolete-code-cleanup-20261025/verify_targeted.py)。该运行器只编译明确传入的四个修改类及`OntologyRefinementImport`、`OntologyCatalogPublisher`、`PersistedOntologyRunExecutor`、`OntologyConfiguredRuntime`；最终实际classpath保存在[这里](../../../.workspace/ontology-obsolete-code-cleanup-20261025/verification/after-cleanup/classpath.txt)。没有让全量Maven编译改写冻结类。

开发作者调用通过已登录ChatGPT/Codex，Luna负责编写测试helper，Terra负责五个具名删除，均为normal/default、`fast_mode=false`；原始收据保存在[development](../../../.workspace/ontology-obsolete-code-cleanup-20261025/development/)。一次本地沙箱初始化失败发生在模型会话启动前，授权运行另存新收据；不覆写失败。独立只读复核未发现代码问题，其指出的计划旧状态已订正。

## 交付判断与未关闭项

本轮完成**具名内部代码清理及有限直接兼容验证**。源码、真实调用方与冻结身份均有对应证据；未改变原395任务处置、既有业务结果或准入状态，也没有重新声明395项语义全部正确。

内存／耗时仍归Backlog原12／21。删除便捷方法没有改变材料物化、全局读取或序列化算法，本轮不报告性能收益、不重跑原一小时A/B。M1—M4实际性能结果及未达标结论继续由[原交付](memory-thin-implementation-delivery-20261024.md)拥有。C06／C07／C09后续评估、全面多主体、完整SQL／算法证明及全量语义义务没有因本次清理关闭。
