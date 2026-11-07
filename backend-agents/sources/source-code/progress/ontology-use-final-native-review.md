# 本体用途原生最终证据审阅（只读）

状态：现有收据的主要数值与最终处置一致；发现一组需修正的旧状态说明。本次未编译、测试、运行客户代码或调用 Provider／模型，也未改动源码、收据及历史材料。

## 已核对的边界

- `current-main-native-order-v5-receipt.json`：577个主类，退出0，输入SHA无变化；`current-native-memory-integration-v4-receipt.json`为153/153，`native-order-consumers-green-v5-receipt.json`为75/75。两个测试集合属于各自源码时点，不能相加为当前业务验收。
- `p13-native-all-lc-capacity-final-v3/capacity-report.json`：原清单277900614B，401L＋1003R＋339C＋571B；740个L/C离线请求完成、0阻断、0 Provider，最大完整请求分别527236B／440275B；1574个R/B缺真实前置，未形成完整实际请求。`native-formal-frozen-identity-v1.json`记录material fingerprint `34f596…`和全局SHA `5bee2d…`与正式冻结v8一致。
- `native-final-vs-actual-p12-provider-byte-equality-v2.json`：4个P12实发请求的input、Schema、prompt及完整可见字节范围均与最终工厂一致。`p12-core-live-current-v1-byte-audit.json`记录3个LOCAL `max_output_tokens`、1个COMPUTATION服务容量错误、0业务回答；另4个R/B依赖阻断。不能据此声称业务识别或语义验收通过。
- 空选区正式Publisher保存与新进程Reader重开分别退出0，用时62.366秒／68.206秒；选中任务、结果、模型回答和Provider调用均为0。正式CLI `start` 用时205.605秒，私有冻结v8文件277949913B且运行仍为`QUEUED`。故意改变补充locator目录后的新进程`execute-step`按预期退出2；异常链位于`frontendLocator`，后续`inspect`仍`QUEUED`，无Provider任务记录。当前75项中的8项正式CLI脚本测试覆盖四kind路径；这不是原生业务回答的端到端成功。
- `final-acceptance-evidence-map-v2.json`共138项（13合同、70语义、30历史回归、25新增反例），全部`NOT_ASSESSED`；其中70项语义无新业务回答。最终处置宜保持“13项工程任务的声明范围完成，P12核心失败，整体业务目标未验收成功”；17项既有有限关闭、8项开放不扩大。

## 窄范围文档发现

最终状态文档顶部和计划任务表已经正确区分工程完成与P12失败，但以下旧状态仍与最终收据冲突，应只修正措辞及证据指向，不需新运行：

1. `docs/modules/evidence-ontology/README.md:194,196`仍称全体L/C请求最大值待测、有限真实复测和全清单容量待后续门槛。P13最终报告已给出L/C最大值，P12已执行并失败。
2. `docs/modules/evidence-ontology/formal-implementation-verification-20261019.md:27`仍称“最终收据待写出”；该验证记录第31—44行及实际P13最终收据已记录成功报告。该文第113行“当前577主类编译”指向旧`current-main-native-memory-v4-receipt.json`，应指向当前`current-main-native-order-v5-receipt.json`。
3. `verification/final-acceptance-evidence-map-v2.json`的`evidenceScope.p13NativeCapacity`与`evidenceScope.p09NativePersistence`仍写`PENDING`。该映射本身的138项`NOT_ASSESSED`判断未因此改变；若继续作为“最终”映射引用，应更新这两条范围说明或明确它们记录的是较早时点。

未发现把空选区保存、离线740请求或8项脚本测试直接冒充实际业务结果的最终顶部结论。剩余限制为P12无业务回答、R/B无真实前置、诊断CLI尚为`QUEUED`、全量模型运行未开始。
