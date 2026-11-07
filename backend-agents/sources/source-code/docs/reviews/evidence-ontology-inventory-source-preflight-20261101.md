# 库存旧关系来源预核

## 结论及边界

**三条旧关系都已定位到真实Luna原答和当时实发源码，达到“至少一条库存正例”的来源预核门槛。** 两条原答的所有支持引文连续吻合；调入仓关系有一条条件引文少一个空格，原答、有效写字段依据仍可定位。来源接通不代表父范围相同、关系同一或已经采用。

本轮仅作只读预核和文档更新：不改生产、测试、配置、模型原答、正式目录或HTML，不调用模型/代理、Java/Maven，不重新分析源码或派发395项，不新建发布，不按名称合并，不生成业务补答。后继分项资格代码和正式验证均未实施。

输入为已签v11交接、正式v16、原31项菜单、已保存旧目录及其原答/请求/来源索引。v11的`sealingProvenance`与已有提取件一致；本次所读16份归档文件逐份核对了其中登记的字节数与SHA。冻结文件另核对原捕获manifest的`VERIFIED_TEXT`、文件SHA、字节数及准确UTF-16范围。**这是预核证据，不是新执行的生产Reader回执或可由外部JSON伪造的VerifiedContext。**

## 三条逐项结果

| 旧关系及现有展示 | 原答及已登记编号转换 | 实发源码与冻结原文 | 尚不能推出的结论 |
| --- | --- | --- | --- |
| `run4/l7`；调拨商品行引用商品 | 任务`build-b-d556-cross-group-3-scope-v2`；原答`/links/4`、`key=l5`、`existingRef=r98`；publication登记`l5→l5→l7` | 原答`s13`：`DepotItemService.saveDetials`的商品标识、扩展标识赋值；`s208`：`AllocationOutModal.vue`的调拨页面参数；两份实发正文均与已登记冻结范围逐字相同，三处引文均唯一连续 | 原候选曾是`HELD_CANDIDATE`，没有因找到源码改成已审；不据此认定旧调拨出库范围等于新查询范围 |
| `run4/l252`；调拨商品行引用调出仓库 | 任务`build-b-d605-packed-v1`；原答`/links/2`、`key=l9`、`existingRef=d440`；publication登记`l9→l3→l252` | 原答`s1`完整方法26,585字节；冻结`DepotItemService.java:593`为`depotItem.setDepotId(rowObj.getLong("depotId"));`；正文及两处支持引文均准确 | 写入`depot_id`有来源；不自动证明与新SQL读取记录为同一业务范围、同一个操作 |
| `run4/l253`；调拨商品行引用调入仓库 | 同任务；原答`/links/3`、`key=l10`、`existingRef=d371`；publication登记`l10→l4→l253` | 同一`s1`；冻结`:608`为`depotItem.setAnotherDepotId(rowObj.getLong("anotherDepotId"));`，拒绝缺目标仓的异常也在实发方法中；三处支持中两处连续吻合、一处格式不符 | 写入目标字段有来源；条件引文例外独立保留，原`EVIDENCE_PENDING`和候选/准入状态不升级 |

编号转换取自已封存旧publication的`provenanceByRef`，并核对原答记录指针、原始key、existingRef和源编号；不是因名称、字段或相同数字而建立对应。独立normalized文件未作为本次归档认证依据，不把登记转换描述成重新执行归一程序。

现有业务卡由旧`explanationLayer.cards`按`relationRef`关联，经`build-share.mjs.projectShare`保持`id=r.key`进入展示；它们还含已保存源码审阅说明。**卡片的VERIFIED与Luna原候选的状态是两层事实，卡片文字不是全部来自Luna。** 本轮不新增或改写任何卡片答案；也不把卡片的完整条件冒充原答已经逐项说出。

## 可复核的实际链

以调出仓为最小正例：

1. 旧publication的`/links/157`为`key=l252`；其`provenanceByRef/l252`登记真实任务、原答`/links/2`、原始`l9`、规范化`l3`。
2. 原`raw.json`中的base64捕获解码后，与保存的`response.json`逐字节相同；原启动回执的请求SHA等于`actual-request.json`，历史terminal为Luna/low、SUCCEEDED。本轮没有启动它们。
3. 原答`l9`引用`s1`；请求中的`s1`正文SHA为`6c26e9a2274f7b746d52e9a2453f9987ac582c6282a7d9596dc7730c14e09626`，与已封存source-map的`sources/s1`一致。
4. 已有source locator指向`DepotItemService.java`，UTF-16偏移15515、长度24809。按该范围回取冻结文件，正文与实发`s1`完全相同；原文件SHA为`57e79c73a71ef57f253fcfa6067ffdf40d498a4f230f784b0cfe96caa7490234`，与捕获manifest及blob一致。
5. 原答`setDepotId`引文在该正文中只出现一次，并准确回到冻结文件593行。

商品关系的Vue材料不是整页：旧source-map已登记`readingBlocks/part-12`，原文件偏移3938、长度7592；按这个**原有**范围回取，正好得到原请求`s208`的7,892字节。未把整页范围冒充这份局部正文，也未自行发明新投影。

## 真实引文问题

调入仓原答写：`if(StringUtil.isExist(rowObj.get("anotherDepotId")))`。

实发方法和冻结603行写：`if (StringUtil.isExist(rowObj.get("anotherDepotId"))) {`。

少一个空格，导致原引文不能连续匹配；不是另一个方法，也不是源码没有该判断。本次保留原引文、不替换成新引文、不代模型补答。统计为**8处原支持引文，7处连续吻合，1处格式例外**；不能把这1处错误扩大成整条来源消失，或把它悄悄计为合同通过。

## 为什么现有正式程序仍不能据此采用

| 分类 | 实际证据 | 本轮结论 |
| --- | --- | --- |
| 缺审阅边界 | 原31项菜单没有这三条旧候选；原对应答为`NO_PROVEN_OLD_RELATION`；后来补候选不等于旧答审过它们 | 不能伪称模型已判新旧SAME，也不能据旧答说不存在关系 |
| 程序先验门 | `OntologyBusinessViewImport.qualifyLegacyCorrespondences`先要求已有`SAME_REFERENCE_OBSERVATION`，才开始追源 | 来源预核应独立；本轮不修改或绕过该门 |
| 程序读取限制 | 两份原请求1,177,802/1,295,765字节，均超过该函数1MiB读取上限；b-d605私有source-map为62,050,543字节，超过32MiB；l7的413字节包装还需沿明确指针读b-d556父map（82,679,593字节） | 归档原件存在且摘要吻合。这些是潜在的读取/形状限制，不是“缺源码”。未实际启动Java，不能伪称本轮已跑到每个拒绝门 |
| 程序身份范围绑死 | 代码还要求旧正文SHA、文字和物理范围等于当前单位；库存旧侧为Java保存，新侧为XML查询 | 两侧合法来源可不同，需独立核源；不以旧Java不等于新XML证明旧来源无效 |
| 范围尚未证同 | 旧实发Vue明确`type='出库'`且`subType='调拨'`；当前`proof-002`的`findAllocationDetail`片段按`dh.sub_type=#{subType}`筛选，另有可选仓库过滤 | 仅凭这些片段不能认定父范围全局同一，不能把保存校验借作查询条件。本轮未补做全范围审定 |

当前XML片段3,897字节也已核到原冻结范围：`DepotHeadMapperEx.xml`偏移32739、长度3883，文件SHA/正文均吻合。**因此问题不是“只有一边有源码”。** 父范围限定、引用事实与读写操作是否同一/互补仍须分别判断；三项父与三项库存旧关系比较不在本轮自动采用。

source-map是程序侧来源索引，不是要交给模型重读的正文。三条旧关系所涉正文去重后只有Java 26,585字节＋Vue 7,892字节，共0.034477 MB；不能把62/83 MB映射文件报成这几条关系的业务上下文。本轮未修改选材或容量配置。

## 保真、实物和下一门

- 四条修复、v16目录、当前HTML、原对应请求/原答和已签v11摘要均保持；source/test/resource/build文件集合和1166份摘要保持。未修改历史状态、5项采用/7项延期及WITHHELD。
- 私有审计回执：[qualification.json](../../.workspace/ontology-inventory-source-preflight-20261101/qualification.json)。逐记录保存原答位置、封存文件摘要、sourceKey、物理范围及原引文例外；不是正式发布产物。
- 结束核对：[verification.json](../../.workspace/ontology-inventory-source-preflight-20261101/verification.json)。精确代码/原件守恒与零调用边界分别报告，不将来源检查说成新测试或全语义验收。
- 后继仍按[拥有的验证计划](../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施分项资格与真实测试缺口)实施。优先复用现有Importer/Reader及已封存原件，薄支持明确的map包装/选定项读取；不先扩全库或新建解析器，不直接调大模型窗口，不重签SEAL。
- 新测试需覆盖真实的413字节包装→已封存父map、原请求/映射大但选定正文小、独立合法旧Java/新XML、局部引文失败不吞有效字段证据。仅将这些列入计划，本轮未新增测试或生产代码。

**本轮完成的是来源预核，不是互补采用或统一图已经通过。** 后继代码实施仍需按授权范围推进，现有正确关系与缺口分别保留。
