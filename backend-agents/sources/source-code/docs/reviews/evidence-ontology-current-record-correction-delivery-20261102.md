# 单条当前记录纠正：生产接线与有限验收

## 范围和结论

本交付属于[当前记录子计划](../plans/evidence-ontology-current-record-correction-subplan.md)，归属原计划第五步和第八步，不替代原计划。

真实“付款明细—最终欠款回写”记录已经通过原始来源、两轮历史修正、完整当前前像和公开投影认证。隔离的 scripted Provider 已通过新协议发送、原答先存、同任务零调用复用、候选隔离、三次额度已满时采用已有候选、五文件正式发布和独立新 JVM 重开。独立进程重新认证来源、原答、接受决定和全部五文件，不依赖保存的“已验证”标记。

**新增真实业务模型调用为0，未重跑395项。** scripted 回答只在说明字段附加明确的工程标记，不是新的 Luna 业务纠正，不进入真实业务目录。

真实业务 HTML 已由生产 Reader 重新导出，SHA256 为 `3e803fd741c533fbc27d9553462a0d7ecea28a016cf8e4bf71398009f571f1b3`，与先前真实交付字节完全一致。四条修复、三对采用及全部既有内容因而保持。本轮没有用工程答案替换真实业务图。

**浏览器有限实点已补做：** 初次file协议和监听限制是此前未验收的原因；按用户要求启动只绑定127.0.0.1、仅提供本HTML的受限临时服务后，已在Codex浏览器实际核对采购订单属性及商品行、请购承接关系的字段/条件/动作/结果、指标公式、维度、付款欠款回写、调出调入角色、类型筛选、搜索及主视图页签。记录见工作目录 `delivery/browser-smoke-20261102.json`。小视口连线文字拥挤及既有重复面向仍保留，不将交互抽查扩大为全图语义通过。

**CLI边界：** 尚未用原共享账本发起新的真实Luna纠正。本轮预算为零业务调用，此项没有执行，不是要求重跑系统，也不是已确认故障。现有分支只读取已保存的第一版本体、当前决定和必要来源；`newRequest`只启动一条定向纠正，`adoptSavedPatch`只核验并采用已有回答。两者均不重跑第一层或395项。

## 生产实现

本轮统一编译24份具名生产 Java，完整清单及最终摘要见工作目录 `delivery/production-source-manifest.json`。这不是24个全新文件，也不是整个脏工作树的改动统计。

| 接点 | 实际职责 |
| --- | --- |
| `OntologyGeneratedOriginReader`、`OntologySelectedCanonicalOutcomeReader` | 全文件摘要、全局身份与成员检查，定向保留当前所需记录；接受原合同合法的失败/空来源占位 |
| `OntologyBoundedSemanticHandoff`、`OntologyRefinementInput`、`OntologyRefinementOverlay`、`OntologyRecordCorrectionLoop` | 复用既有来源抽取、命名空间、原始记录和历史纠正语义，不构造假partial输入 |
| `PreparedVerifiedSourceTextReader`、`SourcePreparationReader`、`PreparedSourceArchive` | 保留清单/来源核验，只读取57份已选同源正文 |
| `OntologyCurrentRecordProjection`、`OntologyCurrentRecordTarget` | 从已认证原生记录、两次历史PATCH、已接受端点与业务面向正向恢复完整当前记录；分别绑定原生/完整/公开摘要 |
| `OntologyRecordCorrectionPolicy`、`OntologyRefinementMaterial`、`OntologyCurrentRecordPatch` | policy-v5、material/response-v4及有限字段和子字段保护；原回答/原依据不被新字段偷换 |
| `OntologySavedCurrentPatch`、`OntologyCurrentPatchAcceptance`、`OntologyCurrentRecordCorrection` | 准确重开已经发生的请求和原答、核独立operator接受决定、采用已有候选；不准备下一轮 |
| `OntologyBusinessRefiner` | 复用原调度/原答/账本，增加当前调用接口及本次实际启动计数；复用与未知STARTED不重新调用 |
| `OntologyCurrentRecordAuthentication`、`OntologyFrozenSourceRouting` | 从实际政策和固定出处恢复认证输入；只扫描冻结配置必要元数据，不解325MB任务图 |
| `OntologyConfiguredRuntime` | plan-v17/config-v29具名准备、执行和查询分支；沿用现有CLI/Provider/运行体系 |
| `OntologyCatalogPublisher`、`OntologyArtifactReader`、`AtomicCanonicalPublicationEngine` | producer-v25/recipe-v15及五文件v3；读写共用确定性投影，Reader仍须独立认证再比较 |

旧版读取及三个摘要敏感的业务视图实现不通过此次子计划改写。没有新增解析器、通用JSON Patch、第二套调度或全局缓存。

## 真实材料和前像

认证的稳定身份：`bf391b06d0ea9cb3446ea1c8cf42e2e3044b723a0688b6046eb93faab4f28090`。

| 层次 | 实际SHA256 |
| --- | --- |
| 保留原生记录 | `f9bebdc72cbb77a6aa3d3072658f8d9eb57c392498cfc521cacd97ef15bccaf7` |
| 完整当前编辑记录 | `f5dd17a3c4c40df085ef74fcf9edf6415dacf1a454bc56bd200a59596252afdb` |
| 当前公开记录 | `48b4aaee255f6102f6a24a2da7ed263370a210a4c04f1c54bc44252ed34d9ad5` |

原第一轮run失败，但捕获的PATCH存在并占用额度；第二轮修正及旧端点决定均按各自原件认证。原记录累计使用2/3；真实原件仍没有获得授权的新业务配方，不能因为还剩一轮便声称可以派发。

工程配方从实际材料与真实当前值生成，只验证契约。其57个文件路径来自旧配方的既有定位/正文范围，来源丰富当前值由生产工厂重新证明，不读“已通过”诊断文件来签发能力。

## 实际执行和保存

工作根：`.workspace/ontology-current-record-correction-subplan-implementation-20261101/`。

| 实物 | 判定 |
| --- | --- |
| `real-authentication/attempt-04/result.json` | 真实原件、历史、前像外层认证通过 |
| `formal-integration/real-preparation/attempt-06/result.json` | 实际生产准备与生成私有v29验证通过，未start/预占/Provider |
| `formal-integration/engineering-lifecycle/attempt-02/capture-result.json` | 保留FAILED：当时候选/采用已通过，脚本将输出库传成只读来源库，发布被拒绝 |
| 同目录 `publishSaved-result.json` | 从该已存候选恢复发布成功；0新Provider/0重置/0新预占 |
| 同目录 `reopen-result.json` | 新JVM重验真实来源、已存原答、接受决定、五文件和upstream，正式Renderer导出成功 |
| `delivery/direct/run.log` | 最后19项Publisher/Reader/Runtime直接检查通过 |
| `review/current-reader-runtime-review.md` | 独立只读审查；两项Important源码修复已确认；未将审查当测试执行 |

五文件保持 `ontology-catalog.json`、`ontology-coverage.json`、`ontology-admission.json`、`ontology-refinement.jsonl`、`ontology-source-map.jsonl`。私有日志保存完整前像、候选后像、有效后像、原答与接受绑定；派生视图只在目录存一份，不复制进日志。准入保持WITHHELD。

新候选未被接受时真实旧视图不变；采用时核准确前像、operator声明、目标与允许路径。隔离额度3/3且scripted池1/1已满时，已有合法候选仍可采用，不能再启动第四次。隔离池只是工程夹具，不冒充真实495共享预算的新消费。

## 实测容量与性能

以下均为各自新JVM的真实数据路径，Java17、2GB堆。不是全仓上限，也不是与旧全量路径严格同操作的百分比基准。

| 操作 | 耗时 | 峰值RSS |
| --- | ---: | ---: |
| 真实前像认证 | 32.127秒 | 796,745,728B |
| 完整生产准备与v29闭合 | 29.427秒 | 1,429,143,552B |
| 采用已有候选并正式发布 | 34.970秒 | 1,260,896,256B |
| 新JVM认证并读取/导出工程结果 | 41.522秒 | 1,452,904,448B |
| 真实业务目录Reader导出 | 8.101秒 | 852,811,776B |

实际可见请求430,540B（0.430540MB），其中input386,154B、Schema42,421B、系统段1,748B；有效模拟原答412B。签发策略文件约4.77MB，包含私有执行材料，**不能当作模型实际上下文大小**。本次没有凭空扩大上下文或恢复全部历史树。

调试中的每次数据JVM及失败指标均保存在 `delivery/data-run-metrics-index.json`，不只展示最后一次成功。编译、JUnit与浏览器工具另计。

## 守恒和边界

- 207份保留原始文档，全部摘要一致。
- 3,654份签名归档，流式核验3,050,064,041字节，无缺失/摘要/长度漂移。
- 原稳定记录及真实495预算的1,007个物理文件，失败后、发布后及新JVM读取后均一致。
- 真实业务HTML与旧交付完全相同；工程标记只在隔离工程产物中。
- 累计scripted启动2次：首次脚本多填了当前Schema禁止的字段，第二次取得有效回答；后续采用/恢复发布/新JVM为0新启动。新增真实业务模型0，不隐去第一次失败。

仍开放或未验：CLI原池新请求实跑、其他来源形状、id-only对象菜单的通用合同、完整调用/SQL与算法证明、全局判同及原有业务语义未决。fresh Reader对`modelStarts`只复核有限模式/格式，不能独立重建某次invocation的计量；额度认证仍由真实账本负责。

## 可复用的避坑规则

原件身份、物化原生值、完整当前值、公开值必须分别绑定。全发布scope与单个生成任务scope不能混用。历史失败但原答存在仍要计数。历史策略按自身原件能力核验。当前端点变化须同时保护未编辑的直接连接和不同角色的独立连接。新请求与采用已有候选是互斥动作，不能为采用先准备下一轮。

所有模拟回答先对真实发出Schema本地检查；不能照抄另一夹具的字段。Publisher构造器第三参数是输出库，只读来源库不能承接发布。JSON跨保存后的IntNode/LongNode差异不能当成内容或账本漂移；用canonical字节比较，实际文件仍核SHA与长度。一次失败后优先重开已有候选与原答，不重新调用或重置额度。

本交付证明真实历史认证与有限新合同工程，不证明新Luna业务修复，也不证明原计划全部完成。
