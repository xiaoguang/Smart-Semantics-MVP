# 本次阅读结果接入指定HTML：生产详细设计

状态：**指定模板接入及正式CLI导出已完成；原值、来源与限定清理通过，浏览器未操作。** [实际交付及验收](../../reviews/source-to-final-approved-template-delivery-20261117.md)。 本页替代此前另写字段清单HTML的展示设计，不改变阅读协议、原答、正式JSON或历史读取。实施见[对接与清理计划](../../plans/approved-template-and-cli-cleanup.md)，依据见[CLI清理台账](../../reviews/source-to-final-cli-reachability-and-cleanup-20261117.md)。

本页545记录等数字和a97ad65a…输入是上一模板交付的固定验收样例，不是生产运行常量。本轮固定构建已从新639记录目录通过同一CLI导出，见[实际新HTML核验](../../../.workspace/source-to-final-pinned-real-e2e-20261117/audit/final-template-verification.json)。每次使用所选run的已认证目录；模板、布局、CSS和点击机制不因记录数变化而换实现。当前部分目录的FAILED/缺答亦原样显示，不混入旧答案。

## 1. 固定目标与输入

用户要求按照给定页面对接新数据，可作必要调整，但不能重新写模板；布局、CSS和交互保持，不混旧答案、不新增模型调用，原链不足时先报准确差额。

唯一参考：[目录与归属核对版](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html)，6,956,205B，SHA-256：

    44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b

唯一业务输入：[上次真实源码端到端最终JSON](../../../.workspace/source-to-final-real-e2e-20261116/exports/final-ontology.json)，3,548,154B，SHA-256：

    a97ad65ad5a9e75bab39c93a69f50dfd86c77c7f194511e8d6f420c09a298ed9

它来自新源码/采集/材料、76次新首轮及100次新二轮调用。本项不重新执行这些阶段，不修改旧成果、原答、失败、来源或额度。

## 2. 实际断点和方案

[33-final-html实发命令](../../../.workspace/source-to-final-real-e2e-20261116/commands/33-final-html/command.json)走Reader→Presentation.readingDrivenHtml，后者自行拼接新页面。普通分派避开旧语义成员门有必要，但不应另造HTML。

当前business-view-v6.html是三页签移植版，指定参考为四页签外壳及内嵌全景，DOM/CSS/脚本不同。不能以旧资源未修改证明指定页面已复用，也不能只调用旧htmlBusinessView：新目录没有其期待的presentationData/overviewGraph。

选定方案：**保留原CLI、Reader分派和Presentation方法签名，撤下方法内自写整页HTML，装载从指定原件机械提取的脱数据资源，仅做新数据适配。** 不新增Renderer类、CLI命令、执行器、模型协议或运行框架；不使用Python替代页或另一份同名模板。

## 3. 两层资源，沿用一份原页面

外层入口是script#experiment-data；其中historicalHtmlBase64解码为完整内层，内层入口是script#share-data。实施时从同一指定原件机械提取：

- src/main/resources/org/sourceanalysis/app/analysis/knowledge/approved-business-view.html：外层脱数据副本。
- src/main/resources/org/sourceanalysis/app/analysis/knowledge/approved-business-panorama.html：内层脱数据副本。

两份资源是原页面原有两层，不是重新设计两个页面。原件和旧生产资源不覆盖。记录提取范围、原件摘要及静态摘要；禁止保留旧experiment-data/share-data/Base64。Java先装入新内层，再UTF-8/Base64交原外层解码器。historicalHtmlBase64仅保留接口名，其内容不得仍是旧答案。

两层style字节、DOM结构/类名、导航/弹窗/搜索/点击/缩放/拖动机制保持。只允许下表数据绑定修改，逐处登记原表达式、理由和测试；禁止整段重写脚本或CSS。

## 4. 必要调整白名单

| 项 | 准确差额 | 允许调整 | 禁止 |
| --- | --- | --- | --- |
| W1 旧文案与统计 | 写死395、3类型、23条已核、230关系和旧纠正事实 | 原文字位置/表格换成本次事实；页签文案为“业务全景／局部识别／范围与覆盖／来源与说明” | 保留旧结论、改布局或新增页面 |
| W2 新记录形状及无角色默认值 | 新增4条身份说明；条件/明细是对象数组；原脚本把无角色对象默认为“支持资料/相关人员或资源” | 原分类/详情生成器补相应数据项；未声明角色使用“未分类对象”，不落入有业务含义的支持/人员类别；完整显示原字段，控件/事件不变 | 仅在隐藏JSON保留，或用模板默认值补业务角色 |
| W3 固定采购三节点 | 旧范围、坐标边界、进度标签不代表本批；首个实际范围已存在同起点标签重叠反例 | 默认查看首个含对象和完整关系的正式范围，标明来源；保原容器/节点定位，动态SVG边界；用户已批准仅作标签坐标避让，见下文 | 固定采购ID、强并3类、另写布局算法，或改变页面布局/CSS/节点位置/点击机制 |
| W4 缺字段时补旧含义 | 以kind真值判进度、补采购字段说明；navigate还会重置为business筛选 | 无类别显示“关系／未分类”，初始化及每次导航均保持原有“全部联系”状态；字段/动作/基数缺失未报告 | 从名字或文字推业务方向/字段/基数，或导航后偷偷过滤未分类关系 |
| W5 旧归属与已核语句 | scope-a/answer-1定位和旧人工决定 | 两答按targetRefs连接，旧归一/归属数据为空，relatedRefs只称相关记录 | 把相关变所有权、两答支持变采用 |
| W6 不完整引用 | 27关系端点不全、16处relatedRefs未解析 | 91关系全留目录，只画64条完整关系；原地址、未知、8投影问题可查 | 补端点、静默丢记录或借旧图 |

W3只是局部初始查看，不缩小成果：全景及原范围导航必须承载全部102本体、545记录和50个非空来源范围。局部卡仅展示该明确范围及准确引用上下文，全批统计独立。

**已经核到的W3反例与确认范围：** 首个可画范围ontology-use-computation-57a9ae9c82d392b5e3035fc9311501f183e2db30321fb38f4e4be5d788507a47有12条记录、3个对象和2条完整关系，两条都从“供应商/客户档案”出发。原外层普通关系标签统一按起点产生同一矩形，二者会重叠；扩大viewBox或改变节点排序不能解决。用户于2026-11-17明确批准“仅调整标签坐标避让”。实施时按原关系顺序错开重叠标签，原标签及其命中元素同步平移，事件仍绑定原关系；页面布局、CSS、节点位置、关系身份/方向和点击机制保持。不另挑一个恰巧不重叠的范围冒充通过，不改写标签内容或扩大命中遮罩。该避让已实施并在实际CLI输出验证为x155/x402、y12，标签与命中元素同步；证据见交付回执。

## 5. 机械映射及缺项

public static String readingDrivenHtml(ObjectNode catalog)保持；只消费Reader已核目录。私有装载/适配集中在现有Presentation；中间payload只在本次导出存活，不进入五文件。

| 真实输入 | 页面表示 | 约束 |
| --- | --- | --- |
| effectiveCatalog.records | 内层records、外层原记录目录 | 545完整原值保留，显示别名另存 |
| id/name/businessName/meaning | key/id/name/title/meaning | key=id只作显示地址，不按名称匹配 |
| origins.nativeRef→recordRef | taskRef/category/path三元表 | 必须完整三元组匹配 |
| objects | 原对象目录、图节点、局部查看项 | 102条分别显示，不宣称已归一为102业务类型 |
| relations.fromRef/toRef | 图端点与关系卡 | 双端存在才画线，多条同端点关系保留 |
| relatedRefs | 原详情相关入口 | 640处保留，16未解析留原三元组，不赋父子/公式角色 |
| conditions/details/limitations | 原详情容器 | 表达、顺序、引用、空/null保持，不推业务规则 |
| evidence四字段 | 原出处折叠内容 | 编号、quote、前后文原样，没有文件行号不造 |
| existingClaimReviews | 原审阅位置 | 545对意见、全部NOT_APPLIED；意见不是准确率 |
| tasks/readingContext | 原范围导航、覆盖表、用途 | 76任务，50有记录、26无登记记录；无记录不等于无关系 |
| sourceBasis/checkpoint/binding | 原来源说明 | 仅本次准确引用，不把请求配置当模型返回确认 |
| projectionIssues | 原问题/限制位置 | 8项与模型意见分开保留 |

未提供的owners/contentParent/contentRefs/displayRole、场景顺序、关系类别、业务/保存双方向、多跳字段和公式角色保持空或未报告。不得填入旧6场景、19内容归属、别名映射、隔离决定、23条原答或人工源码结论。模型在details写的公式/单位按原明细展示，不要求专用形态。

### 展示别名与原值池

每层payload有一份按id索引的nativeRecords原值池及一份按targetRefs索引的nativeOpinions；原值池解析后必须与本次正式records逐值相等。原模板records/objects/relations等数组消费显示包装，而不是原地修改原记录。

显示包装只保存key=id、id、name、meaning、nativeRecordRef和原模板需要的准确引用；原kind另存nativeKind。仅为对接原分类，relations可用原模板的links显示别名，objects仍为objects，其他类别保持对应原类别，并增加identities显示项。相关别名不参与正式JSON、指纹、采用或业务判断。详情通过nativeRecordRef回原值池，不能依赖包装字段猜业务内容。大段quote/details不在每个索引中反复嵌入。

任务范围使用保存的taskRef和origins生成显示scopes，目录中的模型对象未被判成“主单/背景/内容”；布局需要对象列表时只表示可显示节点。scenarios、旧owner/归属索引和旧人工决定均不填。局部图可以包含通过本范围关系准确引用的外部端点，但标为引用上下文，不冒称它们属于本范围。

出处编号只在其原task/记录上下文解释。最终JSON未提供物理文件坐标或定位见证时，仅展示已给编号和原句，不能用同一S编号跨任务找替代来源或声称已定位到源码行。

本次完整回执使用reading.answer和independentCheck.answer。历史普通单菜单回执如果只有原结论/摘要，没有完整answer/reason，就只显示实际保存的部分和“理由未保存”，不得补造两份解释。原回执同样进入原值池。修展示可以改变后续查询生成的HTML，不改旧导出文件、旧规范目录或回执字节。

## 6. 上下游推导

1. 原artifact入口进入Agent/Reader；生命周期、来源、五文件重建、权限保持。
2. 普通合同仍调用同一readingDrivenHtml，不退回旧membership/EFFECTIVE投影。
3. Presentation从本次已核JSON构造原值索引、准确地址、图、分类、范围、意见、来源。
4. 新数据装入指定内层，再装入指定外层，两层旧答案全部移除；只允许W1—W6差异。
5. CLI直接返回UTF-8，完整stdout即交付，不经脚本生成器或拼旧图。

实际例：库存流水明细针对商品的原两端是流水明细和商品，图按实际值画线；两答均认为矛盾的意见也照实显示，不反改端点或意见。金额记录写在details/conditions中的算法保持，不重算或升级未证基数。

上述路径已由33项直接检查、实际正式CLI导出与离线DOM执行验证，见交付回执；这只证明模板接线和数据守恒，不证明模型业务语义全部正确。

## 7. 发布身份与历史保护

Publisher保存五个JSON/JSONL文件，HTML由Reader核验后按需生成。HTML的ArtifactView引用目录，不等于绑定HTML字节。本次独立导出SHA为123bf5a2c73ea1d32b3fa90ec600e7e8503784cbfbff0ce91a190f7e1ba84a50，准确绑定另存交付回执。

本项不start/execute、不重新发布业务目录，不改原run/五文件/原答/账本/模型合同。另存导出回执：目录引用/SHA、正式JAR、指定模板SHA、两层静态摘要、白名单差异、HTML SHA、耗时/RSS。

历史Renderer、Import、SemanticCompletion及business-view-v6.html有摘要消费者，保持字节；历史HTML继续原合同，不做历史重写。

新导出保存到.workspace/approved-template-cli-export-20261117/delivery/business-ontology.html；原33-final-html及错误替代页作审计保留。新文件必须是正式CLI stdout副本。

## 8. 修改面与验收

必改生产Java仅Presentation，增加原件提取的两资源。Reader当前不必修改；直接反例若要求其他owner，先说明差额。Markdown及其共享辅助函数保留，只删除已无消费者的自写HTML格式器。

验收：

- 两层CSS原字节相同，DOM布局/事件接口一致；脚本差异仅W1—W6，不整段改写。
- 两层登记记录来自本次目录，545原值/引用/条件/意见逐值保持。
- 102本体/91关系有入口，64边，27缺端点、16未解析引用、8投影问题可见。
- 545对仍NOT_APPLIED，CANDIDATE_UNREVIEWED及原准入保持。
- 正式Java17/JAR、4GiB堆、新进程CLI导出，无临时class覆盖、加堆或减少来源核验。
- 原目录/raw/五文件/旧保护清单/账本保持；新增项目Provider和预算事件0。
- 原值/恶意文本/准确合同/零派发测试保持，替换错误的字段清单页断言。
- 记录真实资源：旧HTML导出60.681秒、RSS2,795,757,568B仅作基线；不承诺加速，不恢复全量历史或缓存祖先大树。

不操作用户浏览器。离线DOM/脚本/几何检查与真实鼠标验收分别报告，不冒称浏览器点击通过。

## 9. 清理边界

先修确定的替代页面，再清当前指导和可证多余新执行入口。历史读取、其他合法CLI功能、未实现设计分别登记；本次未命中不足以作为删除依据。不重建证据层，不加语义校验，不重跑395/407。

## 启动选择的后继保护

固定模板通用分派已完成；防止以后Skill选中旧JAR由[正式构建选择设计](../source-analysis-runtime-selection.md)负责。该后继只核构建身份和动态run交接，不再修改本页模板、数据映射或业务原答。
