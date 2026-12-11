# 定义交付与盲核对：生产迁入及验收计划

**Goal：**生产准确交付当前问题的原定义和必要材料，让READ及盲CHECK核实际关系并保存只读意见；不改业务值。

**依据：**[生产详细设计](../modules/evidence-ontology/definition-delivery-and-business-unknowns-design.md#13正式生产接线合同与验收责任)。本计划为[原定位复核计划](program-located-existing-claim-review-implementation.md)的后继，不覆盖旧完成项、父计划暂停和业务纠正未完成状态。

**执行：**使用executing-plans及test-driven-development逐项RED→最小GREEN→直接验证→同步设计。实际证据保存于`.workspace/definition-delivery-production-migration-20261112/`。

## 固定范围

- 仅四个既有生产类：OntologyRefinementMaterial、OntologyRecordCorrectionLoop、OntologyReviewedComposition、OntologyConfiguredRuntime；新增独立提示及直接测试。
- 不改采集、首轮Schema、Store、顶层发布合同、Renderer；不重跑395/407项，不恢复全量历史。
- 正式Java17和已有堆设置；不加堆、不用临时class覆盖、不缓存祖先大树；重型检查串行。
- 四条修复、三对采用、七条事实、原答、来源和旧账本保持。新回执NOT_APPLIED，当前错业务值不由本计划改写。

## 接口决定

- 新私有选择`existing-claims-with-program-material-menu`在构造前分派；旧`existing-claims-with-program-located-evidence`严格保持。
- 输入`ontology-existing-claim-with-program-material-menu`，回答同名`-response`；回答为conclusion/reason/materialRequests/businessUnknowns，不让模型回填坐标和存在状态。
- 使用已验证提示，新资源目录`prompts/evidence-ontology/program-owned-material-review/`；旧提示字节保持。空菜单maxItems=0；程序核重复，不使用Provider拒绝的uniqueItems。
- 程序只按真实直接引用及获准同版本来源补出站副本；同名不是身份，不填业务未知。最终发送值重算索引/菜单。
- 新协议预算重开父history及显式prior，核history→prior，绑定/重开现有grant child，再核history→child。旧协议直接父规则保持；绑定前核整链64节点限制。查询不创建额度。

## 执行checklist

| 步骤 | 输入、修改与输出 | 验收 | 有效工时 | 状态 |
| --- | --- | --- | --- | --- |
| P0 固定目标及基线 | 正式父、错端点和正确关系、实验请求/raw/出处→逐字段材料与守恒清单 | 当前、原定义、历史版本分开；旧件可核 | 1—2小时 | 通过：正式旧JAR只读认证、6,458原件守恒；见p0-qualification及p0-originals-conservation |
| P1 程序准备 | 实际直接引用→准确原定义复用/有限回取、实际交付索引/菜单 | 同名不同源不替换；缺失/空/歧义区分；当前值不变 | 3—4小时 | 工程通过：Material19项、正式新协议发布重开 |
| P2 新合同及盲核对 | 独立提示/Schema→READ与CHECK真实请求/保存恢复 | CHECK看不到READ；旧PATCH保持；无自动补读/纠正 | 2—3小时 | 工程通过：新旧blind/PATCH及实际Provider捕获；提示与实验逐字一致 |
| P3 冻结/预算/回执 | 当前前像、获准来源、准确后继预算→有限意见五文件 | 可核同源多代；错来源/菜单/收据拒绝；NOT_APPLIED | 3—5小时 | 工程通过：预算3项含64→65拒绝、私有原文/公共摘要、正式重开 |
| P4 正式零模型纵切 | scripted Provider及正式CLI→发布、新JVM重开 | 合法正例发布，实际材料/原答重核，旧件保持 | 2—3小时 | 通过：新旧formal 2/2，30个唯一直接检查；正式Java17 Maven构建 |
| P5 四次真实验收 | 实际坏关系READ/CHECK，通过后正确关系READ/CHECK | 实际供应商错端点被指出；准确字段关系被支持；正式发布重开 | 1—2小时另计模型 | 通过：四次真实Luna，坏例两答指出供应商错端点、正确例两答支持原字段引用；两组正式发布/新JVM重开，NOT_APPLIED |

合计12—19有效小时；每门以实物更新，不重算旧17项为新通过。

## 测试和继续条件

- 定义已给、可回取、缺失、null/空、歧义、同名不同版本；Provider实际收到完整正文/页面/HTTP/实参/写入/前置。
- 新旧协议严格分派；READ与盲CHECK材料一致；执行及恢复都不含本组READ；恢复新增调用0。
- 错题/重复菜单、漂移、错前像/Store/来源/旧raw拒绝；两答即便同错仍不能改目录。
- 预算合法多代正例；兄弟/反向/错根/快照漂移/未知STARTED/超深拒绝；只读查询不建文件。
- 正式Publisher/Store五文件及独立JVM重算；仅直接相关测试，Java17重型串行。

## 真实验收与资源

- 既有正式父`analysis-run:d02f6d6fe716858cb65806903a9a16e611fc39ebebcb7a39412c3fc13597070c`。
- 错例`native-record:835cc378dec00e71139b58017bef74dd52645b7ddf1275fd91a106c5a59ebce8`：采购订单作为采购入库来源单据，实填起点供应商。
- 正确例`native-record:d52992c81014b9313a38821ab510f0c95825636ece322e7322e083189ed1a30a`：采购入库单关联采购订单，核准确同任务订单定义，不能借同名另一版。
- 材料任务`ontology-use-reference-a34f3c48481d86a39e93dc4653c542f0f6c48a371f2b8eb4e58dad853a3e6fa3`；两例各独立run/一题，共用一次4启动授权，Luna/low/fast，串行。
- 失败计入，不自动重试；坏例未过不派发正确例，不因不足4次而凑数。没有纠正/采用。
- 正常大数据Java最多7进程：基线1、两例各准备/执行/独立重开。小型测试JVM另计，旧父首次认证成本单列。
- 索引菜单新增量相对相同材料≤8KiB；必要定义补回字节单列，不删正文凑门。记录输入字节/读取/回取/耗时/RSS。

## 交付与完成判定

- [x] 四类生产差异、提示/合同和RED/GREEN记录。
- [x] 正式零模型发布、新JVM重开及旧协议兼容。
- [x] 四次实际调用（或准确失败边界）、原请求/raw/诊断/有限意见及查询地址。
- [x] 保护结果/原件/来源/旧账本守恒及资源报告。
- [x] 同步详细设计、原计划后继引用及backlog；不关闭业务纠正未完成项。

分别报告材料正确、工程贯通、真实坏例识别、真实正确例支持。复核通过不等于业务已修复；不开展HTML整改。

## 当前完成状态与保留项

P0—P5六步均完成，本子计划无剩余实施步骤。[最终交付及实际原答](../reviews/definition-delivery-production-migration-delivery-20261112.md)拥有30项直接检查、正式构建、4次真实调用、两组正式发布/独立重开、原件守恒和资源回执。4个生产类及3个新提示资源是本轮生产差异；旧工程17项不重复计入。

原供应商错端点仅得到准确复核，尚未纠正/采用；坏READ与CHECK对未来替换方向仍有分歧，不作为新业务后像。四修复、三对采用、七事实、原件及旧账本保持。旧父读取/认证仍约6—8分钟、峰值RSS约3.80—4.35GiB，本轮不宣称性能通过，不扩大Reader改造。父计划业务纠正、全部语义及全局能力边界继续保留，不自动恢复全量识别或HTML工作。

方向分歧及下一步真正纠正的[后继薄设计](../modules/evidence-ontology/targeted-correction-design.md#九实填错端点到真实纠正分开引用角色与业务承接)和[验证计划](relation-role-correction-and-adoption-validation.md)已经写明；后继尚未获实施/调用授权，不向本已完成六步追加未完成项，也不把旧只读意见改为业务接受。
