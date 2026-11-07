# 五个冻结请求的前端、XML 与支撑代码冗余核对

结论：**当前五包的正文已经按精确文本去重；不能再把相同 `material` 所指正文按次数算作可节省字节。** E116 的模型输入为 1,258,310 UTF-8 字节，其中 `bodies` 字段完整序列化占 225,099 字节、正文 `exactText` 占 201,518 字节。前端 Vue 正文、XML 正文与生成类正文均包含可审查的重复结构，但同时承载本体识别所需的绑定、条件、映射、默认值和数值流。这里没有证明任何整类源码可直接删去。当前最大已量化增量仍是位置／用途／取值任务三表（E116 合计 714,067 字节）；其表示层问题和过宽评审义务已由[保真核对](../experiment-fidelity-audit-20261016.md)论证，本报告只补充容易遗漏的来源结构。

本核对只读 `attempt2/sample-task-map.json` 所映射的 E114/E116/E194/E225/E316 五份 `ontology-outcome.json`：以 `preparedSnapshot.request.untrustedInputBase64` 解码 JSON 为**实际模型证据**，用私有 `sourceMap.materialOrigins`、`originalEntries`、`recoveredOrigins` 回指路径与原件。没有重新扫描客户仓库、运行产品分析／工具／测试或调用模型。以下字节均是该保存请求的 UTF-8 计数，非推测 token 数。`sourceMap`、原始回复和 `ontology-outcome.json` 文件大小不是模型输入，未并入节省量。

| 入口 | 模型输入 JSON | `bodies` 字段序列化 | 唯一正文原文 | 其中 Vue 原文 | 其中 XML 原文 | XML `BaseResultMap` 原文 | `pageContexts` 字段 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| E114 `/depotHead/list` | 865,778 | 153,175 | 135,439 | 57,353 | 24,165 | 8,849 | 23,980 |
| E116 `/depotHead/addDepotHeadAndDetail` | 1,258,310 | 225,099 | 201,518 | 68,310 | 23,929 | 9,775 | 29,902 |
| E194 `/depotHead/batchSetLastDebt` | 121,197 | 22,692 | 19,323 | 0 | 7,758 | 2,737 | 2 (`[]`) |
| E225 `/accountHead/addAccountHeadAndDetail` | 263,695 | 45,035 | 38,169 | 0 | 15,030 | 6,290 | 2 (`[]`) |
| E316 `/depotHead/getBuyAndSaleStatistics` | 176,151 | 32,274 | 28,071 | 0 | 7,226 | 3,673 | 2 (`[]`) |

这些列**层层包含而非可相加的收益**：Vue、XML、`BaseResultMap` 都在唯一正文内；原文又在 `bodies` 字段内。五包原文合计 422,520 字节、XML 原文合计 78,108 字节，但每包是独立调用，跨包缓存不能当作一个请求的降幅。E116 有 339 个 `material`，只传 303 个不同 `bodyRef`；28 个 XML material 共 22 个正文，49 个 Vue material 共 42 个正文。五包各自的 `bodies` 中都没有相同的 `exactText` 重复项。E114 与 E116 共有 90 段相同正文，E116 与 E225 共有 58 段；这也只是**跨请求**重用机会，除非改变调用／缓存合同，不减少任一已保存单包。

## 有界候选及必须保留的内容

| 候选 | 保存证据与非重叠上界 | 必须保留／验证的边界 |
| --- | --- | --- |
| 前端模态框 `data()` 的重复行改精确行字典、差异表或仅用于检索的二级表示 | E116 的 `R272/R277/R278/R284/R289/R295/R302/R308` 来自八个 `jshERP-web/src/views/bill/modules/*Modal.vue`，八段共 **35,297 原文字节**（E114 六段 `R189/R195/R201/R208/R215/R222` 共 27,047）。仅这八段中，逐行按原样保留首份后，其余相同**行出现量**为 27,092 字节；这是候选重复字符的毛量，包含同行在一段内多次出现，不扣词典键、引用、JSON 转义与次序成本。它包含字段标题、列键、必填校验等可能有业务含义的行，**不是可删量**。 | `data()` 同时定义 `addDefaultRowNum`、表格列、必填约束和金额／库存等状态；不能按“界面布局”整段删除。E116 的 `R263/R264` (`LinkBillList.vue`) 明确传 `type/subType/organType/status/purchaseStatus`，`R281/R287/R305/R311` 的回调映射来源单据、折扣、预付款、仓库、业务员；这些绑定须保留原顺序、条件和候选状态。八段之外的 Vue 原文还包含事件、调用和短模板片段，例如 `R283` 的 `<link-bill-list … @ok="linkBillListOk">`。实际包未包含整页 Vue 布局 HTML 正文；42 个唯一 Vue 正文包含这些局部模板片段及方法片段，虽统一标为 `JAVASCRIPT`，不可因此误称全部为方法。`pageContexts.sourceUnits` 是 `materialRef`，不能声称删整页模板可节约这些字节。 |
| 页面上下文中可逆的参数数组重复 | E116 的 16 个 `pageContexts` 占 **29,902 字节**，其中 51 个 observation 的字段数组占主要部分；E114 的 12 个占 23,980 字节。E116 有 20 个 observation 的 `actualArguments` 与 `argumentBindings[].expression` 完全按序相等，25 个的 `formalParameters` 与 `argumentBindings[].parameterName` 完全按序相等。按当前 JSON 字段编码加分隔逗号，两个可重建字段的毛上界合计 **3,243 字节**（E114 2,515）；实际净节省还要减去解码约定成本。 | 仅对逐项相等的 observation 可做无损表示转换；其余 observation 的参数不完整或不对应，不能类推。`eventName`、`kind`、`fromUnitRef/toUnitRef`、`candidateState`、`disposition`、`requestConditions` 仍要保留；例如 E116 `P1` 的 `EVENT_CALLBACK_BINDING` 把 `defaultDepotId` 绑定到 `depotId`，不能只保留无名位置参数。形式上可重建不证明模型阅读压缩表示后识别效果相同。 |
| MyBatis 生成片段转为带原位置信息的结构化映射／条件行 | E116 的 22 段唯一 XML 原文共 **23,929 字节**，其中五段 `BaseResultMap` 共 9,775；E225 `R88/R95/R98/R102` 四段共 6,290。E116 `R314/R318` 指同一 `DepotHeadMapper.xml` resultMap 正文，当前 `bodyRef` 已复用；`R316/R321/R325/R330` 等 `Example_Where_Clause` 引用也有正文共享，不能再按 material 次数重复计收益。可审查把 resultMap 的 `(column, property, jdbcType)` 和列序列化为可复原行表，**最多只能触及相应原文字节**，净节省未知。 | `resultMap` 的列到属性映射并不等同于 Java getter；不能只保留实体字段名。E116 `R312` 的 5,888 字节 `insertSelective` 保留每列 `if test` 的非空条件、列顺序和值占位；`R326` 的 `batchInsert` 保留集合与批量写入。E194 `R47` 的选择性更新、E316 `R52` 的统计查询、E114 `R239` 的业务筛选及软删除条件都需完整语义。`Base_Column_List` 与 `Example_Where_Clause` 虽像样板，可能决定查询字段、动态谓词和 null 行为。 |
| getter／setter、Example/Criteria、响应包装的紧凑索引 | E116 的唯一 `Entity` getter/setter 原文 3,953 字节、`Example/Criteria` 896 字节、`VO/DTO/Body` 296 字节、响应／异常相关 6,773 字节；这些类别相互排除，但都已包含在 201,518 正文字节内。E225 的相应 Example 仅 735 字节，E316 580 字节。可先按具体 `materialRef` 建短字段／调用索引，不能把整类数值当节省。 | E116 `R3/R4` 的请求体 getter 连到 `info/rows`；`R8` 等实体 getter 连到字段，`R28/R29` 的 Criteria 可能形成筛选；`R145` (`UnitService`) 按单位比例换算，`R144/R159` 含显式 `ROUND_HALF_UP` 舍入。`R145` 注释声称保留两位，但本方法体未显式舍入，不能用注释代替代码结论。E225 `R5/R18` 的主子表金额流、E194 `R2` 的最终欠款修正、E316 `R1/R9/R37/R52` 的时段统计、用户／权限与价格遮蔽，均须保留对应原文与条件。异常／响应路径还可能决定拒绝、回滚或成功语义。 |

## 已证实的冗余与未证实的删除

**已证实可精确重建的是局部编码重复**：上述 E116 的 3,243 字节和 E114 的 2,515 字节参数字段，在逐 observation 检查相等后，可通过 `argumentBindings` 原序恢复。这是字段编码毛上界，不是已经实际缩小的请求。正文级精确去重已经完成，故这五包中“再删除重复完整正文”的额外收益是 **0 字节**。`sourceMap` 只用于离线回指，不进入模型输入；不能计作提示词剪裁收益。

**仅是待验证候选**：Vue 行字典、XML 行式映射、对 getter／Criteria／响应路径降级呈现，以及按阅读任务决定哪些辅助方法可以不在首轮展示。它们尚未证明保留模型对 API 负载绑定、默认值、数值单位和舍入、软删除、条件 SQL、权限／拒绝和来源引用的识别质量。任何正文变化须以同一冻结 E114/E116/E194/E225/E316 做逐字段／逐来源可逆核对；不能把 27,092 字节的重复行量、23,929 字节的 XML 总量或某一类别的毛量相加为可实现降幅，也不能以文件名或“生成代码”标签删除整类。
