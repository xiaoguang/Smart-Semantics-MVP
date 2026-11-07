# 紧凑业务语义派生：生产交付与验证

状态：本轮薄迁入、最终代码正式发布、独立重开、机器阅读及HTML验证完成；证据/审阅不足的正向能力按继续门保留，不把它们标成已经实现或业务正确。新增业务模型、395派发及源码重分析均为0。

## 输入、程序职责与输出

输入为准确注册的v11封存交接及v23已保存业务视图、已采用决定、来源绑定和历史状态。第二层以首版语义结果为基础，不恢复395任务manifest、历次请求、原始源码或全部原答树。原件仍留存并按原摘要核验。新private plan-v16/config-v28及producer-v24按原五文件发布，新增readiness-v1与核心report-v7分开保存。

新的BUSINESS_READING提供与HTML相同的业务阅读投影；原CATALOG不改。CLI摘要v2仅用于该已核紧凑分支，明确零模型派生、0物理启动及继承范围；普通inspect不读历史大配置，显式计划绑定后才输出该分支的准确摘要。默认Activity/Process及历史严格读取保留。

本轮生产Java共18个文件：10个既有消费者/存储接口薄改、8个具名适配类。五个新类负责紧凑交接、就绪状态、独立读取、业务阅读投影及安全附加说明；三个负责非执行诊断草案、准确已存任务读取及JSONL选行。既有改动集中于Runtime/Publisher/Reader、公开查询键/选择器、CLI摘要/能力和canonical store，不是重写首次识别。源码/测试/资源基线1165份有逐文件差异表；10个直接相关测试源码已编译，原提示和Schema资源未改。三个被旧摘要绑定的Importer、Completion、Renderer源码及实际加载字节保持，不通过改旧摘要接受新代码。

## 实际正式运行与性能

全部使用相同Java17、2GiB堆及测量设置。旧版同一artifact导出83.961秒，峰值RSS2,516,389,888B；新独立导出5.596秒，峰值RSS857,751,552B。该操作时间约下降93.3%，峰值RSS约下降65.9%；不是全系统或全量重新识别性能保证。

首组成功start 5.291秒、execute-step 5.816秒、独立artifact 5.596秒，合计16.703秒。最终18个生产Java源码和10个直接相关测试源码重新定向编译通过；同代码终验start约4.917秒、execute-step 5.835秒、独立HTML5.927秒、独立BUSINESS_READING5.398秒。最终HTML峰值RSS885,780,480B，即约0.886GB；相对旧导出时间约下降92.9%、峰值约下降64.8%。首组与终验分别留存，不挑较好值冒充唯一结果。

初次合法null提示摘要被新校验误拒、一次错误输入execute而非execute-step均留原日志；前者有直接反例修正，后者是调用命令错误。最终start本身已成功QUEUED，但沙盒禁止time读取kern.clockrate，计量包装退出1、该次RSS不可得；保留已排队run并继续执行，没有为计量重复启动。后续在获准环境测得execute/导出RSS。总计旧基线1、首组三步3、早期失败/错误调用2、最终四步4，共10次数据CLI；另有3次小型inspect和定向测试进程，不混作10次模型调用。新增业务启动始终0。

实际输入：旧封存catalog76,459,299B，有效当前catalog5,281,415B；新结果catalog5,334,500B。handoff/当前视图各开1次，拒绝越界0；跳过3个历史大树，原始源码/原答树物化0。metadataBytes171,874仅指提取元数据，不包含当前视图、全部字节缓冲或JVM对象。普通handoff仍暂存76,771,652B核验后载荷；不能声称常量内存或无复制。

## 结果守恒与交互

去除唯一声明的新readiness同级节点后，继承derivedView完整相等；effectiveCatalog、presentationData、report-v7逐项相等。78个原对象记录、195条关系、1578条记录、67图保持；这些是原始目录数量，不宣称是去重后的业务主类型数量。四修复、三采用、四量、七图角色、原条件及顺序均保持，历史WITHHELD/CONTRACT_INVALID不升级。

21个受保护原件和91份历史编译文件摘要保持。七个受影响业务图500次实际点击全部通过，JavaScript错误0；对象能看属性/内容、边能看原连接字段与角色、量输入和有序路径保持。密集全景任意像素命中仍未全域验收。

最终正式run为`analysis-run:c2d97f795a8de7ea3881c483f22d729b5b57769727de9b45296cf7f15da57b13`。catalog5,334,500B，SHA256 `9e5d59d9af4c8e63f4fbb05ae4dd75406264a0462600314b44acbeea537e4bd6`。新readiness含3项类型、4项量及30项效果分项；这些是评估行，不是新证明的30种业务效果。

上述完整目录/机器阅读是只读查询产物，不是每轮Luna输入，也不是系统上下文上限。本轮没有新的模型请求，不能把5.29MB目录当作实际模型上下文。后续阅读仍应只选择具名目标及其必要语义、决定和出处；不能把全部视图和历史重新塞入每个模型任务。

实际HTML为`.workspace/ontology-current-thin-production-implementation-20261101/delivery/业务本体全景-生产整理版-20261101.html`，5,561,599B，SHA256 `3e803fd741c533fbc27d9553462a0d7ecea28a016cf8e4bf71398009f571f1b3`。最终独立导出与已执行500点击的该文件逐字节相等。独立机器阅读5,292,584B，1578条记录ID完整，共享业务字段与HTML全部一致；HTML保留原有展示选择，额外依据/候选/作者引用等仍在正式语义结果和机器阅读，不宣称两种包装字段完全相同。所有结果由程序导出，没有手工补业务答案。

## 验证范围与尚未完成能力

仅运行直接覆盖本轮的Java17/JUnit检查和实际CLI/UI验证，重型串行。Maven测试编译被无关EntryCodeCollectorTest错误阻断，不宣称Maven或全仓通过；未修改该其他模块。

最终源码10个定向选择器、11个JUnit测试实例通过，另有原生v4和v9的注册保存结果Reader集成各1例通过。后两例使用scripted假Provider，无网络/业务模型；未冒充Luna重新识别。覆盖真实validator诊断、保存响应一致性、无回答/未知严重级别、下标1与10、歧义及正确兄弟、选中行重复/大未选行跳过、篡改/符号链接/提前返回EOF核验、只读图/量一致、null摘要合同、闭合输入及能力说明。日志已复制到本轮final-tests及retained-tests，不依赖临时目录长期存在。

只读CORRECTION_DRAFT支持准确选中的原生Step07 v4/v9已存任务；v24没有原生outcome行时明确返回missingSelectedOutcomeRef，不把零诊断伪造成新错误。仅所选两个payload逐文件核字节，收据及完整目录身份另核；不声称复核未选payload或重放历史语义。两次受核流式访问，每次先核字节再流读，对每个所选文件共四次完整扫描，额外收据/目录元数据IO不混入字节数。仅捕获选中行，maxBytes同时约束选中行及输出。

草案不授权启动/采用，不证明原BUILD来源或历史额度；无回答明确保留NO_SAVED_RESPONSE。原生R与LOCAL实体目标的生成关系不能混作同一种来源。实际v4计算header没有v9 R3的阶段任务hash；最终按各自合同检查，不能把新字段强套旧版。这一缺陷有失败及修正后v4/v9正例，原日志都保留。

全类型等价、主单/行同效果分组、跨单位/币种可比、完整库存写入/撤销及算法仍依赖准确证据和已接受审阅；本轮没有造这些结论。第一层模型材料减噪、全局存储共享、395全语义和最大真实双前置容量继续保留。15项准确处置见[差异矩阵](evidence-ontology-experiment-production-reconciliation-20261101.md)。业务模型、395派发和源码重分析均为0；工程、有限语义及全部业务正确分别报告。

本轮证据目录为`.workspace/ontology-current-thin-production-implementation-20261101/`：`final-conservation.json`、`final-source-hashes.json`、`final-protected-artifact-conservation.json`、`formal-results/`、`final-tests/`、`retained-tests/`及实际HTML。207份历史文档载荷摘要保持；原corrections文档按原SHA准确留副本，当前生产拥有文档另行维护。原实验目录/请求/原答不删除，不创建另一份进度档案。
