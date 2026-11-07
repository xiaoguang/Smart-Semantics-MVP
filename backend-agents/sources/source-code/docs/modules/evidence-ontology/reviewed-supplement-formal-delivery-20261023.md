# 三场景补读、核对与局部纠正正式交付

本次范围仅为三个已批准来源场景，正式接入及有限真实纠正验收已完成，不重跑395项。先以旧审定内容验证真实发布、重开和绘图，再让正常速度Luna从真实错误纠正，最后用同一消费者采用实际补丁并再次发布、重开和实点。下列历史回放与新模型纠正分开计量，不将人工审定回放写成模型已纠正。

可转发的[单文件业务图](../../../.workspace/ontology-supplement-formal-integration-20261023/delivery/业务本体全景-正式补读核对版.html)为实际正式Reader输出的逐字节副本，1836227字节，SHA-256为`5fe1c62c330a7e356ba569b484ee79d25f43b04bbf1d797ef9db203902e58c36`。网页保留候选、采用、原文审定及正式准入各自状态，不将有限核对扩大为全395语义通过。

## 已接入的正式机制

既有CLI refinement入口读取`ontology-refinement-plan-v2`，冻结config-v10；旧plan-v1/config-v9严格读取。`reviewedSupplement`显式绑定审定包路径及SHA，复用既有SourceReader、private journal、Overlay、Publisher、ArtifactReader和Renderer。

1. 按实际任务、原答类别和记录位置登记缺口与错误，保存准确前像；源码取自同一冻结版本，缺文才定向补读。
2. 正式PATCH发送真实错误、允许变化字段、目标使用位置和必要完整源码，不发送Agent正确后像。已经正确的实体、端点、归属不授权重写。
3. 程序从实际journal重开原答，核请求指纹、原始字节和前像；核物理文件SHA、UTF-16范围、连续引文和实际发送块。
4. 业务语义单独审定。模型纠正的definition只能由真实旧记录和实际补丁机械合成，不能将人工业务值标为模型产出；错误记录隔离，正确兄弟结果保留。
5. 采用通过同一个typed审定入口进入正式发布、source-map及coverage；新进程Reader重开，再由正式投影装配关系详情。网页不承担业务修正。

这些步骤不依赖某个系统的业务名称或字段名。准确目标、来源引用、允许变化字段、显式关系地址属于任务数据，不写入生产分支。程序能证明来源和采用一致性，不自动证明所有业务含义正确。

## 首次正式发布及保存守恒

正式run：`analysis-run:c5ecadfbf22d51e4628c02c257ea32ff39f517140fffc83e1b8e3123d03f2e9a`。实际CLI start491.14秒、execute852.41秒；零新增业务模型启动。目录、coverage、source-map、admission及HTML分别由新进程重开，修复后的浏览器载荷另经真实CLI重开并实点三场景。

- 原79对象、234关系及九类旧记录逐值保留，detailLines不变。
- 增加22个基础量、6个分析指标、23条规则、2个影响，共53条。它们是原实验已审定内容，49条有Luna前像，4条规则由Agent核原文新增，不能全部算作新Luna结果。
- 原source-map427个值加审定回执1、物理见证44，共472个值，含头行473行。
- 图保持52个节点、228条边；三条既有关系能展开数量、单位、指标、规则与结果。正式准入仍`WITHHELD`。

实物根目录：`.workspace/ontology-supplement-formal-integration-20261023/`。首阶段实际产物与守恒报告位于`formal/replay-canonical-v1/`，原文和原答保持原地址。

## 真实模型纠正及已暴露的机制问题

三场景均采用gpt-5.6-luna／low／default、fast=false，每场景最多三轮。原实验12次业务启动、此前正式迁移2次启动和本次启动分开保存；已有400次父计划额度不重置，历史分散账本尚非一个原子计数器。

首轮三次均因PATCH Schema中properties未全部进入required而被服务端400拒绝，没有业务回答。已通过直接失败用例定位，复用现有addProperty构造器修正；未改历史Schema。当前生产源码编译及32项直接检查通过。raw COMPLETE仅代表诊断字节捕获完整，不代表产生了业务回答。

第二轮三次取得完整回答，但仍存在以下问题：合法的累计量源码被用来解释来源基准量；单位含义已纠正而一条嵌套引文不存在；状态规则已识别当前路径不适用，却保留其他用途的算法结果并改了归属。最终轮据此固定具体使用位置、保留已正确归属，只授权错误字段，不增加新源码或新模型阶段。

最终R3 run为`analysis-run:aac46c152811aed943d224bb9aff4717d89ec481b812fb98a533b56c126f1cf7`，实际CLI start598.99秒、execute851.23秒。三份真实输入均与生产材料API的预检逐字节相同，正常速度配置及实际返回模型均为Luna／low。三条补丁经原文核对和独立只读复核可以作有限采用：

| 场景及真实错误 | 最终实际补丁 | 完整输入MB | Schema字节 | 回答字节 |
|---|---|---:|---:|---:|
| 其它入库引用采购入库：把来源原数量B写成排当前单的累计量 | 定位`preNumber`赋值及来源行`operNumber`；排当前单属于相邻累计量C，不归入B | 0.254158 | 2684 | 2616 |
| 其它入库引用销售退货：状态SUM(oper_number)被叫基本单位，纠正引文又不存在 | 单位沿用被汇总操作量，未证明已归一；使用实际result映射和SUM原文 | 0.204135 | 2086 | 854 |
| 销售退货引用销售出库：把共用算法结果写成本路径动作 | 仅界定当前销售退货保存不适用这处状态分支，actions为空，不推定来源状态被更新 | 0.274062 | 3436 | 1882 |

完整输入为实际Provider的`presentedUtf8Bytes`，包含输入JSON、提示、输出Schema及217字节真实发送包装。九份新请求均按该公式逐项对账。原文正文UTF-8字节分别为103405／102653／63064，不可用正文大小代替完整上下文。

本次实际9次启动中首轮3次无业务回答，后两轮6份完整回答；三轮后停止新增调用。与原实验12次、此前正式2次合计披露23次，但这些历史账本仍非一个原子计数器。当前新采用包保留53个原生补充地址，只有三个目标决定改变：50条`AGENT_SOURCE_REVIEW`逐值保持，3条`MODEL_LOCAL_CORRECTION`的业务值全部来自真实旧前像＋实际PATCH，不手填后像。55个物理见证由正式Reader再核，既有关系绑定不变。

三条量／规则记录不等于完整运行证明。例如B的外层校验还要求页面preNumber、finishNumber存在；本次未重写对应独立规则，也不据量定义保证跨单位可比或其他保存路径行为。

采用计划初次调用在0.76秒内因数据助手写了带缩进JSON而被严格规范编码门拒绝，零Provider。按既有CanonicalJsonCodec确认计划及包的规范字节后，以相同业务内容重新执行；不修改生产校验或原失败文件。后续准备私有计划必须验证实际规范字节，不能只检查JSON能解析。

## 真实模型补丁的正式发布及最终核对

最终正式run：`analysis-run:fede566df7f0d12740f1fede0a83e3e32e22284e8fc552f4bf9d18c32aba6b13`。实际CLI start573.35秒、execute776.91秒，随后新进程HTML重开131.91秒。该次任务列表为空，实际journal无新增Provider启动；复用前三轮实际原答，不再调用模型。

现有ArtifactReader通过HTML入口严格验证完整五文件；另外四个交付数据文件按已验证module-receipt逐项核SHA及长度，导出准确canonical字节，没有另建Reader或Publisher。最终守恒报告证明：

- 原79对象、234关系及九类旧业务记录逐值保持；另50条补充决定逐值保持，三条具名记录采用实际模型定义。
- 补充仍为22量、6分析指标、23规则、2影响。旧999份rawArtifacts在正式`ontology-refinement.jsonl`中逐值保留，新增7份真实历史／补充原答，共1006；原答由既有Reader重建，不要求它们重复放入catalog.json。
- 正式source-map483个值，含头行484行：原427＋审定回执1＋物理见证55。来源文件、准确范围及模型原答来源均保留；准入仍`WITHHELD`。
- 图仍52节点／228边。三条关系都实际点击，字段、条件、动作、结果、指标和规则可见；新量名、单位说明及当前路径规则与实际模型补丁相符。销售退货对象仍能展开属性及商品明细。
- 实际HTML、可转发副本和浏览器预览逐字节相等，没有私有网页业务修正。源码引文、作者及原答保存在正式目录／source-map，网页仅投影业务字段；不能要求网页重复整个审计对象才算值一致。

最终实物位于`.workspace/ontology-supplement-formal-integration-20261023/`：

| 实物 | 说明 |
|---|---|
| `formal/final-model-adoption-plan-canonical-v2.json` | 同一父计划、零新任务、准确包SHA及正式基线 |
| `frozen/reviewed-supplement-model-r3-canonical-v1.json` | 53条有限采用决定、真实原答和55见证；包SHA `09ba7e530209ab397558479f776278d86607a59a6ab8fd9318ffce886c3c3e3d` |
| `live/responses-r1-failures/`、`live/responses-r2/`、`live/responses-r3/` | 实发输入、Schema、原答、服务失败及真实配置 |
| `verification/r3-semantic-adoption-audit.json`、`r3-independent-source-review.json` | 分别记录来源语义审定与独立复核；三份实际回应20处嵌套引文连续匹配 |
| `formal/final-model-r3-canonical/preservation-and-projection-report.json` | 正式保存守恒、明确关系绑定、作者及来源检查 |
| `verification/final-rendered-model-values.json`、`final-browser-qa.json` | 实际渲染业务字段相等及三个关系、对象属性和明细的点击检查 |
| `verification/final-delivery-receipt.json`、`new-business-start-accounting.json` | 正式链路终态、准确容量、启动分账及日志观测耗时 |
| `verification/schema-fix-green/results.json` | 当前源码32项直接检查；编译及测试均通过，没有运行全仓套件 |

## 可复用的生产接点

| 接点 | 承担职责 |
|---|---|
| `OntologyConfiguredRuntime` | v1/v9与v2/v10严格分派；冻结包、来源、准确基线及真实保存日志身份 |
| `OntologyReviewedSupplement`／既有Overlay | 具名前像、实际PATCH合成、业务值作者一致、连续原文及有限采用；无效局部记录隔离 |
| `OntologyRefinementMaterial`／现有Provider | 按允许字段装配真实PATCH；严格Schema覆盖全部必需字段，保存实发请求与原答 |
| `PersistedOntologyRunExecutor`／执行Context | 先对准确基线采用补充，再处理新阅读；复用原调度及来源Reader |
| 既有Publisher／ArtifactReader | 正式安装、五文件完整性、审定血缘、失败原答及新进程重开 |
| 既有Projection／Renderer | 按显式关系地址呈现量、规则、指标、单位及影响；不按名称或owner猜测连接 |

任务数据提供目标、错误描述、准确来源位置和允许变化字段。生产代码不包含三个场景名称的业务判断；不需要客户构建、JDT、SQL分析重跑或新运行框架。自动发现全部缺口、自动生成审定结论及自动按目标分配后继修正仍未实施；本次三轮由冻结配方和实际启动账约束，不宣称所有未来任意任务都已有自动三轮语义修复器。

## 当前边界

全量自动发现缺口、自动语义审定、全局正文共享、按需加载、大产物重复重开和历史预算原子统一仍未完成。来源一致、Schema合法、32项程序检查或三个场景有限成功，都不能关闭全395语义义务。

当前慢在既有全局产物重复读取及序列化：最终source-map351357941字节属于程序侧批量追溯资料，不是一次模型输入。最后三项从原始started日志到outcome落盘的观测间隔约11.61／8.44／10.19秒；这是含落盘的日志跨度，不是Provider报告的纯推理耗时，也不含全局准备和发布。不能将较长CLI耗时归因于三份约0.20—0.28MB的局部模型输入。本次不绕过来源检查，也不扩大到延迟加载重构。

当前设计见[审定合同](reviewed-supplement-contract.md)，实施验收见[正式计划](../../plans/evidence-ontology-supplement-formal-integration.md)，原实验12次历史见[补读实验](business-binding-gap-completion-thin-experiment-20261023.md)。
