# 证据到本体：框架详细设计交付核对

> 历史设计阶段交付记录。以下“尚未实施”描述该阶段时点，当前实施及真实复测以[2026-10-16报告](../modules/evidence-ontology/verification-20261016.md)为准；不把旧文档范围扩成当前代码状态。

状态：2026-10-16，**本次详细设计文档范围完成；生产实施和完整语义验收未完成**。没有修改生产Java、Prompt资源、测试/构建配置、历史实验输入输出或publication，没有新增业务模型实验、解析器或客户构建调用。

## 交付与拥有者

| 文档 | 拥有什么 |
| --- | --- |
| [模块详细设计](../modules/evidence-ontology/README.md) | 当前代码事实、目标模块、真实接线、输入输出、typed合同、两轮任务、容量、失败、保存及跨轮汇总 |
| [采购贯穿例子](../modules/evidence-ontology/walkthrough.md) | 证据→具体三实体/两关系→数量/规则/指标→最终同结构图文，区分真实实验与目标JSON示意 |
| [完整通用提示词](../modules/evidence-ontology/prompts.md) | 四段指令、真实请求装配、十类识别方法与framework边界；待创建生产资源 |
| [验收与回归](../modules/evidence-ontology/acceptance.md) | 13层合同、原采购40项＋财务统计30项、30项已知失败、25项backlog映射 |
| [旧设计纠错](../modules/evidence-ontology/corrections.md) | EO-C01—C24逐项旧错误、反例、保留/修改/删除/新增、代码接点、验收及残余 |
| [实施计划](../plans/evidence-ontology-framework-implementation.md) | T00—T12共13个代码任务、签名、具体文件、输入输出、直接测试和正式贯通次序 |
| [Backlog](evidence-to-ontology-improvement-backlog.md) | 原7类25项身份及未实施状态保持；最新实验与代码任务落点 |

主设计、Step05/06/07、模型执行owner、Prompt索引与经验页第26项已增加准确目标分支和导航；根Markdown及HTML新增技术合同导航，旧实验展示与新生产目标不混写。第26项之前的经验内容未由本次替换逻辑编辑，其他预存工作树改动保留。

## 已核对的重点

- 具体观察→逐项建模→可独立引用定义→具体关系端点；不以父类或CURRENT/SOURCE代替已支持业务类型。
- 十类之间、两首轮之间、包对及全局之间的typed连接；类型同型与实例同一分开；修订错误事实/评估/量总结，不仅修实体名称；依赖闭包转向或隔离。
- 定向恢复完整实现、实际前端进入请求、XML原文依赖、正文精确去重及用途保留；筛选排除不删除业务正文。
- conditions/sourceBindings/valueStages规范目录，位置→量单向成员关系及程序反向索引；默认/直接依赖/后续覆盖，guarded路径和局部/表单阶段。
- Schema/注册覆盖/引用存在/连续原文/断言支持性/完整语义分开；无环、自报COMPLETE和90/90不是验收通过。
- 原五方法、八步骤、旧Activity/Process路径保持；新intent/profile/request/output/kind明确版本；不虚称已有本体执行器或公共validate/trace。
- 实际render仅历史报告，新本体图文走artifact；pool局部Outcome与共享fatal区分；Provider规范化前的受限原答捕获；没有隐藏第三轮/重试/润色。
- 实测MB、未来输出预留、系统未知上限及底层可见重连分别表述；fixture验收不自动认可生产响应。

## 文档验证

只执行本地文档核对，没有运行产品测试、构建或模型。

| 检查 | 结果与范围 |
| --- | --- |
| 初始root/nested `git status --short` | 已查看并保留预存改动；本次编辑限所列设计文档及临时进度文件 |
| 模块五份MD＋实施计划＋Backlog本地链接/锚点 | 137条，无缺失文件/锚点；本交付记录另7条链接有效 |
| 原验收ID与冻结JSON逐项比较 | 采购40、财务统计30，ID及顺序一致 |
| Backlog/实施/纠错/验收编号 | 1—25未勾选连续；T00—T12连续；EO-C01—C24连续；EO-001—013及EO-101—130完整 |
| 根HTML新增导航 | 5条链接均可定位，HTML ID无重复；未改原JS/CSS逻辑 |
| 新文档内容检查与`git diff --check` | 本次文档无尾随空白；已跟踪差异检查通过。新文件另外扫描，不假称git默认包含未跟踪文件 |
| 独立文档审查 | 两名子代理分别核对真实代码接点和全部实验/验收映射；发现的绑定/阶段目录、时序枚举、首轮可用性、raw捕获、artifact入口和非定义修订缺口已纳入 |

## 尚未完成及接续

正式entry-evidence上游、DTO/Schema、阅读投影、两轮执行器、typed校验、保存/重开/查询和真实语义复测仍待T00—T12实施；25项不能因本次设计完成而勾选。V11完整结果仍PARTIAL_NOT_ACCEPTED；新guarded/阶段合同未新增真实模型验证。全量入口/1,011包对容量和稳定性未验收。

后续实施从T00准入与T01合同开始，以本模块owner为准；新建实施进度记录，不依赖本次临时handoff。新真实运行只按明确任务范围执行，不恢复旧批次或自动全仓。
