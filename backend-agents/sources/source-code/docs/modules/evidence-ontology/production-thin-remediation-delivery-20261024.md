# 本体生产薄整改交付

依据[实施计划](../../plans/evidence-ontology-production-thin-remediation.md)，A—E已全部完成本轮范围。交付[更新后的单文件HTML](../../../.workspace/ontology-production-thin-remediation-20261024/formal/after-policy-v2/business-ontology.html)。本次是有限保护和重复加载修正，不重做识别，也不把工程通过写成395项语义全部通过。

## 范围与已验证结果

固定395项、原5入口／2包对的99项核心及3个补读场景。复用真实原答与冻结来源，不重分析源码、不发新业务阅读、不开放新SAME或全面多主体协议。68项唯一直接用例通过：生命周期16、记录审计12、正式审定13、绑定8、独立重开2、Renderer5、真实CLI8、canonical store4。只运行与9个修改生产文件直接有关的检查；未跑全仓套件。汇总及源码前后摘要见[直接验证收据](../../../.workspace/ontology-production-thin-remediation-20261024/final-verification-summary.json)。

直接检查保留了一个测试自身失误：构造JSON时误把子对象当根。修正夹具并断言原字段真实存在后，旧Loop再次明确RED，当前Loop通过；初次失败收据不删除。其余曾复现的真实问题包括父替换删除受保护字段、v1数组下标兼容、真实PATCH之外手改采用后像、无PATCH标记时绕过采用保护。当前均有相应回归，不把合成反例称为模型真实回答。

## A 材料身份与连续范围

核心99项为34L／30R／2C／33B；97份历史请求可核，2项无旧B答且保留无直接联系。按真实sourceSet登记字节区间及SHA取材，首轮差集只读取41,063,296字节，不把全324MB清单加载为模型输入。97份请求的52,595个发送块按source-map保存原文的物理UTF-16范围逐字相等；另外8,901个没有在source-map重复保存正文的块，按同一冻结body及已登记坐标补核：8,147次body文本匹配，754次是不同XML文件相同片段共享body，实际bodyOrigin和各sourceLocator两侧的原文范围均匹配发送文本。共61,496块次通过，含跨任务重复，不是独立源码块数。9份补读配方的required blocks在menu、登记及实际发送中均存在。准确[材料核对汇总](../../../.workspace/ontology-production-thin-remediation-20261024/material-audit-final-summary.json)、[元数据守恒](../../../.workspace/ontology-production-thin-remediation-20261024/material-conservation-final.json)及[跨文件片段核对](../../../.workspace/ontology-production-thin-remediation-20261024/saved-path-difference-diagnosis.json)保留了各自依据。

历史投影坐标与物理文件坐标是两个位置：例如同一块projected=396而sourceStart=425；方法片段还需减其物理起点。审计器最初混用两者产生的差异不是业务缺证，已定位改正，原诊断留存。另一个旧审计错误是忽略`necessaryLinksTable`，将实际可还原的1533条导航误判未发；现在按实际Schema展开后原导航全部保留。不同文件共享相同正文也不是路径别名，不能跳过各自准确范围核验。这些是审计表示和定位的修正，不需要向模型重复追加正文。当前只证明身份、已声明依赖和字面保真，不证明所有业务必要依赖完备或395语义正确。

## B 子字段保护与采用

v2只允许原对象已有的对象子路径，数组整值锁；v1原有重叠规则及Jackson.at指针语义保留，包括旧数组/字面字段的读取行为。审计先由不可变原前像和真实顶层PATCH合成后像，再核锁定位置；正式采用同时核真实补丁合成值及完整decision.after。没有PATCH但准确命中登记目标的Agent审定也必须守锁；key/path别名匹配多个目标时逐个核锁，不因不是唯一匹配而绕过。无关ADD不增加新限制。换policy或run不重置稳定身份、真实历史或每记录三次总启动；审定补充入口仍拒绝新非ADD决定。

本轮完整大实物的policy-v2仅改版本并保持原3目标/owners锁、9次历史不变。原R3确实需要改变错误的单位名称／符号，不能把它们虚构为已正确并强行锁住。新增对象子锁通过明确标识的直接夹具验证，不冒充native实际使用了该子锁。

## C 同次基线复用

Reader私有构造轻量绑定，实际Runtime→Context→Publisher复用准确v2引用、receipt、来源、范围和store身份。绑定不保存大材料，旧独立入口和下一命令仍重新验证；错store、来源、范围、checkpoint均拒绝，未增加budget相等门。按调用路径普通4→1，历史v3分支5→2；计数夹具直接验证Reader＋新Publisher只开一次。完整运行耗时和RSS另列，不从局部调用点收益推算。

## D 展示来源

公开HTML只增加有效目录Schema、来源kind／snapshot、基础目录receiptId及不新增业务事实的说明。来源经白名单和HTML转义；业务对象、属性／明细、商品／仓库边、关系详情继续读取同一目录。保留WITHHELD，程序检查通过不等于正式语义准入。

## E 正式实物、守恒和性能

新正式run为`analysis-run:737b53be36cdf223248a39f4b7eb9a8bd6d09f2bbb5be193000c7e394ea0dffd`。真实CLI用既有plan-v3/config-v11完成准备、执行、canonical发布、独立新进程Reader重开和HTML导出；新模型业务启动0，验证launcher拒绝任何意外generation，拒绝记录为空。父预算400/6不改成虚假的0；实际tasks为空、满额3目标只复核既有9次历史。开发模型调用另计，不能把业务0说成全部模型0。

[完整守恒收据](../../../.workspace/ontology-production-thin-remediation-20261024/formal-preservation-report.json)PASS、0差异：catalog、coverage、admission完整值一致，79对象、234关系、132动作、225规则、204基础量、52指标、149维度、10影响、7过程及全部数组顺序/条件/引用保持，53条审定谱系和1006 raw保留。source-map为351,357,941字节，SHA及484行完全相同。HTML保留的全部业务JSON一致，新增键仅公开schemaVersion/sourceBasis/baseResult；SVG、交互脚本和原业务状态保持。原记录计数不是去重后图节点数：图继续按原投影显示35业务对象，其他背景/附属记录分别保留。正式准入仍WITHHELD，不自动升级。

实际页面检查了：全景/采购范围切换；图中采购入库单可展开属性与所属明细；关系能展开`jsh_depot_item.depot_id → jsh_depot.id`、缺仓拒绝条件、选择保存动作及后续库存输入；关系列表与图中关系键盘入口均可展开同一详情；补充指标可展开B-C、B/C角色、业务单位及派生分析性质。未逐个重审所有历史语义，也未删除原技术标签、重复属性或待核状态。

一次受控对照结果如下，均用macOS子进程wait4最大RSS（十进制GB），不是Java堆分配或footprint：

| 操作 | 旧代码 | 本轮代码 | 判定 |
|---|---:|---:|---|
| 准备 | 553.878秒 / 9.034GB | 525.043秒 / 9.249GB | 准备峰值未下降 |
| 执行并发布 | 1001.588秒 / 9.812GB | 621.421秒 / 9.557GB | 耗时约减38% |
| 准备＋执行 | 1555.466秒（25分55秒） | 1146.464秒（19分06秒） | 耗时约减26% |
| 全过程最大RSS | 9.812GB | 9.557GB | 仅减约2.6%，高内存未解决 |
| 新进程HTML重开 | 本轮不重复测旧导出 | 114.170秒 / 9.119GB | 独立校验五文件后导出；另列，不含在上行合计 |

[性能收据](../../../.workspace/ontology-production-thin-remediation-20261024/performance-report-final.json)保存准确秒数、RSS、run、入口和限制。两次使用同一源/范围/目标/原答/历史，旧v1和新v2策略仅版本字节改变且编码/长度一致；各9个生产类的实际classpath首个定义已存。单次对照未隔离缓存/宿主波动，不承诺所有运行都快26%。普通4→1、历史分支5→2为代码路径计数，Reader＋Publisher夹具直接观测1次，不冒充整次运行计数探针。

测量包装的两次兼容失败（macOS time权限、Python3.7退出状态API）及原实际运行均保留；后续有效对照完整重测，未重发业务阅读。原8份冻结基线文件的字节/摘要全部未变，见[不可变核对](../../../.workspace/ontology-production-thin-remediation-20261024/baseline-artifact-immutability-final.json)。

## 原件和边界

实物保存在`.workspace/ontology-production-thin-remediation-20261024/`：基线摘要、差集、模型开发角色回执、RED/GREEN、原始CLI、实际五文件和测量全部保留。原实验／原答／旧已发布五文件未改。全面多主体、新SAME采用、自动完整关系卡/量口径、完整SQL／算法证明、全局按需／流式存储、全部证据噪音、服务/格式`max_output_tokens`问题族及全395语义仍在[原Backlog](../../supplements/evidence-to-ontology-improvement-backlog.md)；不扩大原17项有限关闭和8项开放范围。新来源标签不使原候选变真，也不改变图里既有业务判断。
