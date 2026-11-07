# Palantir本体：业务视角的官方定义核对

状态：官方资料研究完成。仅研究笔记，不修改生产、已冻结实验、识别合同或模型结果；新增业务Provider调用0。核对日期：2026-10-21。以下先列官方定义，再列对本项目的推论，不把建议冒充现有识别结果。

## 1. 本体整体包含业务事实、逻辑、行动与权限

Palantir把Ontology定位为组织的运营层，将数据和模型连接到真实业务事物。对象、属性、关系表达业务含义，动作、函数和动态权限表达业务如何发生变化；决策及行动闭环也是目标，不能只交付数据目录。[官方Ontology概览](https://www.palantir.com/docs/foundry/ontology/overview)、[为什么建立Ontology](https://www.palantir.com/docs/foundry/ontology/why-ontology)。

**本体整体不等于一个Object Type。** 后者是某类真实事物或事件的定义，Object是该类型的具体实例。程序类和数据表只是可能的资料来源，不能仅因存在一张表就判定有一个独立业务对象。[官方对象定义](https://www.palantir.com/docs/foundry/object-link-types/object-types-overview)。

## 2. 属性和关系要有清楚的业务含义

属性表达业务事物的特征；关系表达两类事物之间有含义的联系，同一关系可从两端导航。外键可实现联系，但共享外键本身不足以说明业务含义。[官方属性定义](https://www.palantir.com/docs/foundry/object-link-types/properties-overview)、[官方关系定义](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview)。

官方结构指导要求每条联系能回答明确的领域问题；两端名称应能自然阅读。关系若带日期、角色、状态等自己的信息，可用中间对象承载，且不必在每个工作流里都展示中间对象。[官方结构指导](https://www.palantir.com/docs/foundry/ontology/ontology-structural-guidance#links-and-object-backed-link-types)。

业务说明还须对应可实际解析的连接规则。Palantir提供外键、关联数据集或中间对象等link资源；采用外键方式时，需明确两端类型、属性与主键的对应，并为关系两端分别命名。[官方link配置](https://www.palantir.com/docs/foundry/object-link-types/create-link-type)。对静态识别而言，应说明“按什么标识和范围连接”，不要求预知用户运行时选了哪一张单；查询编号也不能未经证明当全局唯一标识。

## 3. 动作必须表达业务操作及其约束和结果

Action Type定义一次能够共同执行的对象、属性和关系变更，也包含随行动发生的副作用。Submission criteria可结合当前用户、输入对象和状态，决定是否允许提交；修改动作定义的权限与执行动作的业务条件是不同问题。[官方动作定义](https://www.palantir.com/docs/foundry/action-types/overview)、[官方提交条件](https://www.palantir.com/docs/foundry/action-types/submission-criteria)。

因此，描述“退货”需要核对谁可执行、针对哪些业务记录、满足什么条件以及改变什么。只能从已核材料写这些内容；官方定义不能证明某ERP必有“客户申请→经理批准→仓管入库”的顺序。

## 4. 明细可以有业务地位，但不能让存储结构主导业务图

官方没有“所有明细永远不能是对象”的规则。其反模式指导甚至给出`Sales Order Line Item`作为明确对象命名示例；结构指导也允许带自身信息的关系由对象承载。判断依据是业务意义和实际使用，而非表名含不含“明细”。

可据此区分：某次退货涉及什么商品、数量、价格和来源，需要保留；但主业务阅读未必需要把它展开成一堆数据库明细节点。此处是应用官方结构指导得到的建模推论，不是当前系统已经具备的业务结论。

## 5. 官方反模式与本项目应避免的方向

官方明确反对：把无业务意义的技术字段照搬为属性、用CRUD/单字段修改代替完整业务动作、使用“有关联”等含糊名称，以及把不同真实事物过度抽象成一个大对象。应围绕真实业务操作与问题组织模型。[官方设计反模式](https://www.palantir.com/docs/foundry/ontology/ontology-anti-patterns)。

## 对当前任务的推论与验收问题

业务图首先应回答：参与者是谁，处理什么业务，执行什么动作，哪些条件允许或阻止，随后哪些业务状态、库存或结算发生变化。关系详情再说明具体业务两端、业务含义、条件及字段机制；字段和源码是证明材料。审核状态、保存成功、库存发生变化，三者不能自动当成同一个业务事件。

业务读者的主视图不应以技术键、检查器英文诊断或整对象“待核”代替这些答案。已核业务结论、尚缺的业务环节、引文定位问题分别表达。不能因为图连得上就宣称业务闭环，也不能为了让故事连贯，添加证据未给出的发起人、审批人或办理顺序。

以上是框架可通用的验收方向；实际退货、采购、财务是否满足，由现有证据和原答逐项审定。本笔记不启动补读或改图。

## 本项目实际核对（不属于Palantir官方结论）

本节记录本轮root及只读源码核对；V原件保持不变，没有把以下新回读冒充旧模型已读。

- **已有关系说明未组织成业务阅读。** V的l186/l265均对应existingRef=d454，已记录采购入库明细的`depotId/depot_id`对应仓库ID及仓库必填；二者来自不同阅读范围、条件不同，说明没有全部丢失，不能只因端点相同便吞掉条件。退货也有a101/a102、r147—149和l228/l229，分别描述保存、来源选择、数量上限、账户/编辑条件及商品/仓库字段。缺口是没有组成“参与角色→动作→条件→状态→后果”的主线，不是这些记录全无解释。见[V完整派生结果](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-business-refinement-experiment-20261021/run-1/final-output/business-ontology.json)。
- **点击详情仍以引文和诊断主导。** root实际点击V图“引用销售出库来源”，能看到`linkNumber/linkId`机制，条件却只概括为“来源选择阶段”“回填并保存”，没有回答退货动作的完整条件和后果。引文卡默认展开，且显示`no exact…`等英文定位诊断；这些不能代替业务说明。`/issues/107`中的批评来自尚未审定的`MODEL_REVIEW`原话，不能把其中每一句都当作已经确认的业务错误。
- **待核标签存在范围上抬，不能全数删除。** root本轮待核审计为70个对象中47个待核；44个对象携带属性或共享片段的局部待核，并被上抬到对象状态。这可以解释部分“整对象看似都不可信”，不证明47个全是假待核。应分别表达已证实的业务缺口、引文定位待核及已处理历史，保留尚未核定的真实问题。
- **审批生命周期选材不闭合。** root纠正后复核b-d598实际321份source：已给SaleBackModal s1及BillModalMixin s32；s249审核按钮属于OtherOutList，不能拿来证明销售退货列表的权限与审核入口。目标输入未含SaleBackList.vue，也没有后端`batchSetStatus`及库存查询、`inOutManageParam`依赖闭包。销售退货列表权限、后端审核及相关库存依赖属于本次冻结源码定向回读，应补入目标阅读材料；这是目标输入闭包缺失，不能说整个仓库没有这些源码。冻结[退货页面第19行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/modules/SaleBackModal.vue:19)和[共用处理第1181行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-web/src/views/bill/mixins/BillModalMixin.js:1181)可区分保存、保存并审核及外部多级流程；[后端审核第742行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/java/com/jsh/erp/service/DepotHeadService.java:742)还有原生未审核0→已审核1路径。不能把其中一个分支写成所有退货的唯一审批流程。
- **库存影响缺配置与阶段条件。** [库存SQL第794行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/resources/mapper_xml/DepotItemMapperEx.xml:794)在强审核下只计status=1，启用独立出入库管理时该口径排除销售退货。因此l225“退货保存改变库存观察值”缺生效条件；e165所说的重算、写回行为本身可成立，不能把它也统称错误，更不能由一次写回推断库存数必然增加。
- **已有字段链应翻译成业务联系。** 本轮root核定：主表`link_number`匹配来源单据的`number`；明细`link_id`匹配来源明细的`id`；明细`header_id`归属本单；`organ_id`在客户用途关联`jsh_supplier.id`并受客户类型约束。因此应分别说明本次退货引用哪类来源、退了来源的哪些商品项、涉及哪个客户，不能因物理表名为supplier便改写成供应商业务。此处说明静态连接机制，不虚构运行时客户或单据实例。
- **退货数量上限必须保留实际路径。** [Controller第247行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotItemController.java:247)仅在来源状态为3时查询`finishNumber`，并换算为页面单位；[累计SQL第986行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/resources/mapper_xml/DepotItemMapperEx.xml:986)按来源明细等条件累计`basic_number`，自身没有审核状态过滤。[保存校验第523行](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7/jshERP-boot/src/main/java/com/jsh/erp/service/DepotItemService.java:523)在有关联来源且传入`preNumber/finishNumber`时，新增使用传入值，修改排除本单重查累计量，再与本次`oper_number`及来源量比较；配置允许超关联单时也不会按此分支拒绝。不能把概略的“本次＋已办≤原量”写成所有退货无条件得到保证，也不能把累计量描述成只累计已审核退货。
- **不能补造业务组织与必经步骤。** 来源选择可选，不应强画成必经；操作员/审核者先按功能权限描述，材料未证时不填销售经理或客户本人。外部流程页面入口也不能证明内部审批人和完整审批链。
- **原验收范围不足以证明业务闭环。** 既有验收偏向去重、材料守恒及可引用；这些仍有价值，但没有证明每个业务动作都闭合“角色—条件—动作—状态/影响”。这项不足属于任务组织和验收设计，不能靠把引文定位检查通过率提高就视为已解决。

本次暴露的框架缺口是：围绕动作生命周期补齐相关证据，并用“谁能做、什么时候能做、做后改变什么”验收业务结果。只清掉“依据待核”标签或重排节点，无法补上这一层。以上均为研究与根因记录，不是生产修改、合同升级或新一轮识别结果。
