# 当前业务视图：有限采用与关系同步正式回执

## 结论与范围

已完成[五文件薄整改](../plans/evidence-ontology-current-view-binding-thin-remediation.md)的有限实施、正式发布、新进程重开及真实浏览器检查。复用已签v11、原审读和四条真实PATCH；业务模型启动为0，没有重跑395、重新分析源码、重新SEAL或按名称合并。未修改Renderer或v6模板。

本轮通过的是分项采用、字段/图/用途消费和来源守恒，不是395项全部业务正确。原回答CANDIDATE/NOT_ADOPTED、原contractComplete=false、semanticReviewState=CONTRACT_INVALID和WITHHELD保留。视图采用五个端点对应，不把原业务记录升级为正式准入。

## 正式实物

- 新运行：`analysis-run:2b6943d185b21b180b57914b483d7fcb9337ccc7a258581f97cfc850be4137a0`，终态FINISHED。
- [准确publication引用](../../.workspace/ontology-current-view-binding-implementation-20261031/formal/current-view-reference.json)。CLI摘要缺moduleArtifactRoot，不能冒充完整引用；交付引用从实际receipt与其物理SHA核成。
- [程序实际导出的HTML](../../.workspace/ontology-current-view-binding-implementation-20261031/delivery/业务本体全景-端点对应与关系同步-20261031.html)，5,087,020字节，SHA256 `39e65fabf0bace722bd7919cb16c84a74d8313b8b8a44c8bd8e9496596f125d2`；与独立artifact命令stdout逐字节一致，没有网页补答案。
- [采用计划](../../.workspace/ontology-current-view-binding-implementation-20261031/formal/adoption-plan-v1.json)，只选已有提案和准确前像，不新增业务结论。
- [守恒回执](../../.workspace/ontology-current-view-binding-implementation-20261031/delivery/conservation-receipt.json)、[读路径回执](../../.workspace/ontology-current-view-binding-implementation-20261031/delivery/bounded-read-path-receipt.json)、[改动清单](../../.workspace/ontology-current-view-binding-implementation-20261031/delivery/production-change-receipt.json)。

版本组合为plan-v11/config-v20/recipe-v3/producer-v13/current-business-view五文件family-v2；源v11、旧v12及原档案不变。新策略39项与旧owner策略34项分开，经准确checkpoint路由，保Atomic registryRef硬门，不递归恢复旧链。

## 本轮决定与实际业务结果

12项决定中APPLY=5、DEFER=7、REJECT=0。

- 财务的FROM/TO和库存三条TO独立采用已有具体定义；只影响各自关系槽位，不产生全局实体alias/SAME。
- 三项库存CONTENT_PARENT仍DEFER：当前查询固定subType=调拨，而旧“调拨出库单”还要求type=出库；不补写该条件、不强挂旧父。
- 四项RELATION_IDENTITY仍DEFER；不凭同端点或字段判旧新关系相同。
- 商品关系保留`material_id → id`，调出仓库为`depot_id → id`，调入仓库为`another_depot_id → id`；商品/仓库目标对应到既有类型，来源内容仍属于各自查询用途。两种仓库角色及两条关系保持分开。
- 财务关系实际显示“付款分配明细 → 采购入库单”，`billId → id`，保留“业务单据存在且计算欠款非零”的回写条件、回写最终欠款动作和last_debt结果。内容来自原Luna/PATCH，不由这轮作者改写。

四条关系从目录进入全景：显示边174→178；新增四个准确target用途范围，scope56→60。旧scopes/scenarios不扩大；不能因两个端点同时存在就向旧场景补边。库存三条原答conditions为空仍为空，不伪造额外约束。

## 守恒与验证

最新直接JUnit11项通过：两个typed字段/图反例、一个Reader单依赖反例、旧v11及v7兼容、六项计划/JSON权限检查。实际v11探针另核四关系、五对应、三父DEFER、191条旧关系、准确scope，以及错误前像局部拒绝、错误来源摘要整体拒绝、null/标量/数组坏行隔离。

正式结果与旧v12逐项比较：78个对象、1578条记录、195条关系、6个场景、原56scope和全部成员来源保持；四条当前记录仅允许本轮端点及公开typed列变化。旧174显示边保留，属性605/维度146、23条已核增量及36见证的既有载荷不改。

正式coverage明确`execution.modelStarts=0`、`tasks=[]`。独立HTML在返回前通过完整档案门：3654个登记原件共3,050,064,041字节；原答、四PATCH、出处及既有账本原件保留。fresh读取不依赖外部adoption-plan文件（JFR该文件读取事件0），使用正式private log中的捕获计划。

真实浏览器已逐条点击四条新关系，字段与方向可见；财务条件、动作、结果可见。当前调入用途显示2对象/1边；原采购业务仍有独立请购、订单、入库对象，点击订单可展开属性及商品行。页面仍显示原候选/准入状态，端点显示对应不等于原记录准入。截图见[实际关系详情](../../.workspace/ontology-current-view-binding-implementation-20261031/delivery/current-relation-detail.png)。

## 实际性能与环境边界

均为JDK17、Xmx2g，重型验证串行。以下是成功正式三命令：

| 操作 | 耗时 | 峰值RSS（十进制GB） |
| --- | ---: | ---: |
| start | 2.452秒 | 0.134 |
| execute/发布 | 19.464秒 | 1.833 |
| 独立artifact、全档案核验、HTML | 38.495秒 | 2.385 |

本轮不是性能优化：旧v12正常派生10.709秒/1.551GB；新v13多了采用与投影核验。fresh仍超过2GiB目标，性能Backlog继续开放。正常执行JFR只读所声明v11目录和当前v13目录，无其他历史目录路径；没有调用旧closure恢复。FileRead未捕获stack，不能把空stack冒称方法调用计数。artifact对v11累计读229,377,897字节，对新v13目录8,993,864字节，重复读取仍在；IO字节不等于完整JSON解析次数。

初次正式start在排队前失败：普通JSON误被要求可执行，已用真实私有诊断定位并修复；同时补上旧34/新39策略桥。失败记录、第一份冻结runtime和所有直接诊断保留，未修改旧配置或接受来源漂移。沙箱内首个time命令不能读取RSS；成功三命令在授权本地资源统计下重新测量，不能将首个null RSS记成0。

## 重要实现约束与剩余项

证据目录必须按完整tagged variants核验，不能根据前三行推断55项只有一种形状；错误字段与重复编号分开诊断。`priorView/<id>`是定位符，旧对象实际可能只有id；DEFER可以保留提案目标及hash，存在这些值不代表已采用。测试必须用真实协议，不能以空key误匹配旧记录。

继续开放：三项库存父归属、四项旧新关系同一性、全量语义审定、档案/目录重复读与RSS目标、既有属性/候选重复和旧模板平行边命中边界。DEFER/REJECT中未消费的目标说明不作为已核采用依据，若后续要把它用于显示或推断，需先增加与原提案目标的一致性检查。本轮不开放该能力。

本轮只改五个具名生产Java文件及两个直接测试文件。未改旧响应/提示、源码分析器、公共Agent、八步骤、默认Activity/Process及HTML模板。不把本轮有限验收扩大到整个395语义正确。
