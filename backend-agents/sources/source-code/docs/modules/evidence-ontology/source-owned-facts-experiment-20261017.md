# 程序原文证据与静态／运行未知分离：完整薄实验

状态：本次完整有界实验已执行完；19项直接测试和339入口离线保真／请求实测通过。两个Luna/low完整单包均返回但合同无效（E116 31错、E114 13错），联合阻断。三采购实体具体定义有改善，关系、量和指标未通过；不关闭正式验收义务。结果见[验证报告](source-owned-facts-verification-20261017.md)。用户批准在真实模块输出上完整复刻必要整改，调整提示词并交Luna，同时限制复杂度。上次[来源区别实验](source-distinction-flow-verification-20261017.md)失败原答保留。

## 目标、范围与保证边界

保留完整E116（14主表单／54项）、完整E114（44项），两份合法真实首轮再联合；gpt-5.6-luna/low，每任务独立上下文，各一次，共最多3任务。有限样本不能保证全量语义。实际验证请求与正式迁移请求必须完整逐字节对照；同一原答的校验／派生结果应相同。未完成正式消费者迁移前，不宣称R6通过。

本次改动：既定源码证据由程序持有，模型选择证据并解释；静态缺口和运行未知分开。原始源码、用途、来源条件及未确认状态完整保留，不仅试采购片段。精简待办不在本次删除正文。新证据目录和合成视图使用一个新私有适配，不重建语言解析、通用数据流或调度／恢复框架。

## 输入与程序所做的事

基线为 `.workspace/source-distinction-flow-20261017/prepared/` 全339逻辑包及其v5-scoped Schema。历史原答和HTML只用于验收，不进入本次模型输入。

复用旧organize及已有bodies、sourceUnits、uses、scope.literalAssignments和literalBindings，追加 `sourceFacts`。按输入uses原顺序，为确有非空正文的use登记 `{index,useRef,bodyRef}`；index是连续0起算，原文不再复制。它证明“这个用途提供了这段精确源码”；赋值、参数等静态事实仍保留现有AST及调用目录。它不证明某条业务解释成立，不自动生成请购／采购等业务名字。

整个方法／函数作为原文证据范围时，不声称该范围内每句都支持模型断言。需要更细表达式、条件或先后位置时，模型仍可提交连续原文 `additionalFacts`。程序不猜业务含义，也不将“整个方法存在”当逐断言语义验收通过。

scope仅增加其use对应的 `supportFactIndices`，帮助选择已登记的原文；不替模型填写任何回答的factIndices、实体、关系、量或指标。正文、原用途、阅读项、候选连接和原有未知保持。源目录重算必须一致，越界、换body／use或篡改均拒绝。

## 新输出合同

实验profile：`urn:sourceanalysis:ontology-response-owned-facts-experiment-v1`。保持原v5-scoped实体观察／定义、九类ontology、scopeBindings、条件、量与阶段字段；改变三处：

1. 根 `facts` 改名 `additionalFacts`，只包含模型需额外摘出的连续原文；原有fact记录字段保持。模型不复制程序已登记的全文。
2. 所有factIndices及fromFactIndex／toFactIndex等统一引用“程序sourceFacts前缀＋本次additionalFacts尾部”的合成证据序列；尾部第j项的全局下标为sourceFacts.length+j。Schema和提示词全部使用同一解释，不保留旧“只指模型facts数组”的矛盾说明。
3. 每项readingItemResults.gaps由字符串改成 `{kind,detail}`，kind为STATIC_GAP、SEMANTIC_AMBIGUITY、RUNTIME_VALUE或EXECUTION_OUTCOME。root unknowns记录增加同一kind。数量valueSummary原有staticGaps／runtimeUnknowns继续沿用。

UNRESOLVED必须给实际静态缺口／语义歧义；只有运行值或执行结果未知，不能据此声称源码业务类型或允许来源未知。STATIC_GAP标签本身不证明缺口成立，语义审阅必须核对具体缺哪段实现；静态确缺或有歧义仍允许未决；不因为有任意字面量、页面或同表就强制造实体。非实体用途可以输出动作、规则或排除依据。

三个采购实体是否区分、两条来源关系是否成立仍独立语义审查。源码支持允许选择某类型，不代表已证实具体实例选中或写入成功；关系的字段承载仍须核回调和后端，不靠组件参数单独宣布保存关系。

## 程序校验视图、保存和包对

严格新Schema先检查原答。程序仅把原文地址还原为旧fact形状（quote为精确全文，observation明确为源码存在事实），与additionalFacts组成旧检查视图；typed gaps机械投影为detail，unknown.kind移入独立新层检查；根additionalFacts变回合成facts。该视图只用于复用旧连续引文、引用、公式、阶段和scope检查，单独保存且标PROGRAM_DERIVED_VALIDATION_VIEW。原始响应按新profile原样保存，不当旧v5原答发布。输出factAddressMap逐项区分旧检查视图的虚拟/facts/N与真实地址：前缀指INPUT/sourceFacts/N，尾部指RESPONSE/additionalFacts/(N-prefixLength)；prior按原任务和自身前缀分别映射。任何旧projection路径均明确为检查视图地址，不能当原答路径展示。原答fingerprint只来自新原答，不借用旧projection指纹。

原Schema可从新Schema机械恢复；全部339恢复后应与旧版相等。Schema发送、原答解析、保存重开均使用同一新版本；代码／prompt／最终请求冻结后不漂移。

联合必须校验两份新首轮。程序旧视图供现有pair assembler，实际模型输入恢复两份完整新原答，另保留各自只读priorSourceFacts及左右inputRefMap。prior程序证据通过原use→当前use及只读priorBodyRefMaps的原body→当前body映射定位精确正文；银行的顺序、use和body均需匹配，不能忽略bodyRef取当前正文替代。程序另给priorFactAddressMap，按原taskRef分别将虚拟/facts/N映射到INPUT/priorSourceFacts/SIDE/N或原firstRoundResults/side/response/additionalFacts/J；模型不得RETRACT／REPLACE程序证据前缀。先前追加事实和其他本体修订继续按原typed规则处理。当前与prior证据目录不得混用下标。新原答、先前原答和检查视图都保留，不以汇总删掉冲突。

保存重开应在新输入、新Schema、原答一致时复现同一诊断／投影；任何原答、目录或Schema漂移拒绝。无效原答不准入，不进入合法pair。完整原答未知但合同合法可入pair，运行未知误作静态理由则不合法。

## 通用提示词的关键改变

完整提示由旧业务识别方法／单包或联合任务／新合同装配，同一函数用于实验实际请求和迁移对照；移除以下旧歧义而非只追加末尾说明：

- 对象和关系识别目标是源码定义的业务类型及允许机制。CURRENT／SOURCE表示代码用途中的角色，不要求运行时具体数据库行。
- 以页面职责、类型赋值、实际调用参数、回调传值、字段读写共同判断；不凭名称或行业常识补业务。
- sourceFacts是只读原文地址，选取相关已登记下标即可；有必要的更细连续引文才写additionalFacts。所有事实引用遵循合成序列，不能枚举没有使用的下标。
- “类型／关系是否由源码支持”和“实例值／执行成功是否已知”分别输出。运行未知不能抹去已支持类型；静态不足须说明具体缺哪段实现或哪处歧义。
- 保留十类、明确实体两端、来源方向／字段／条件、量口径／派生性质和阶段。未知、覆盖、合法引用均不能冒充业务验收通过。

不写请购、采购、入库等样本答案，不增加导航、补问或修复模型任务。

## 开发与真实验证

1. Luna/xhigh直接测试先RED：源目录保真和幂等；合成前缀／追加尾索引；新Schema与原Schema恢复；typed gaps的正反例；假泛化仍拒绝；原答保存重开；完整双首轮和程序事实不可修订。
2. Terra/xhigh最小实现，根做授权范围有限调试和最终独立审阅。只运行直接测试，重型命令串行。新目录 `.workspace/source-owned-facts-20261017/`，不改历史代码／原答或生产模块。
3. 同一prepare处理339入口，旧字段和正文保真。按正式Java presenter实测完整请求，旧保护hash、来源caller、逐地址可还原、Schema兼容均在调用前核对。
4. E116一次完整十类，E114一次完整十类；真实合法双首轮一次联合，否则保存阻断。完整请求、Schema、prompt、原答、stderr、事件、耗时及准确MB保存；无自动修复或追加尝试。
5. 70语义、13层合同、30回归保留ID和目的：采购40项逐项审；其余30项财务统计在本次范围外；结构、具体候选、语义正确和业务准入分别统计。不能因程序预置原文而将实体的业务解释自动判为有依据。

当单包仍缺关系／量时，报告真实缺失和调用限制；不得注入HTML答案、篡改原答、降级合同或将薄样本外推为全量成功。真实完整请求和同答检查复现只能防迁移漂移，不保证所有模型任意规模都识别正确。
