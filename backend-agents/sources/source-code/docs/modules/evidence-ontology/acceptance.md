# 证据到本体：正式验收与回归合同

状态：当前目标为[逐用途正式设计](README.md)及[响应合同](source-first-response-contract.md)。旧70项语义、13层合同、30项历史失败回归身份和业务目的保留；字段映射按新合同，不能拿旧response-v5作新请求合同。现有实验支持机制被采纳不等于正式实现或业务准入完成。

## 实验到生产新增机制的正式验收（本轮未执行）

[业务视图推导§十](business-view-derivation.md#十怎样证明生产能得到实验同样的结论)拥有完整输入／反例／正式路径。新增检查不替代原70／13／30及25反例；私有E的24直接、13交互只作机制与夹具依据，不能作为生产通过数。必须同时输入原答、外部审阅状态、已批准具名决定和准确来源，不用精简显示JSON冒充完整Golden。

| 验收对象 | 冻结正例与反例 | 正式通过条件 |
| --- | --- | --- |
| 完整交接／作者 | E的233原答地址、96witness／57文件；原review与facet VERIFIED可不同；模型／有限源码审阅／程序分类 | 真实Reader能定位各自原状态和出处，不将人工语义核对算作自动模型答案；缺外部状态局部保留 |
| 属性／维度别名 | 同E输入及profile得到54组68副本、605属性／146维度；p1/p16可并，p522保留；两维度组保持；另含两facet同为未核的反例 | 无业务名／数量常数；只有原答／来源／owner可用、facet=VERIFIED且无未知引用才可进入相容子组；不同状态不并，原review不升级；顶层、嵌套、scope、列表和详情一致 |
| 内容／字段 | H既有内容决定、两facet／14原属性；E四字段及原文、p312/p11；o209无另两独立定义 | 新答真正可表达分类／父引用并正式重开；已有定义引用不改义，只有原输入不造定义，不借跨owner同名字段 |
| 说明隔离 | quantity无条件差额说明、metric0“分母为零”混合文本 | 精确前像和叶字段处置；原句可追、公式与有序操作数和NOT_ADOPTED保持；不正则改成新答案 |
| 引用与scope | 8回环、重复操作数、同端点不同关系、未知typed形状、跨类别同key | 保序保角色；未知形状不应用局部决定；只用显式relationRefs，不能同端点补业务边 |
| 纠正／采用 | D重复面向、F已给helper而收款仍漏答、正确付款7条、原23条／36见证 | 固定槽／原状态交接、严格重复键及真实源码；漏答不能NO_LINK、不得移植付款句；新SAME／非ADD未闭合不启用 |
| 预算与发布 | 真实前像、锁、历史计数、满额和未知STARTED；旧版读取 | 换名／重开／新Schema不获第四次；同一采用保护通到正式Publisher和fresh进程Reader，旧raw与来源守恒 |
| 最终交付 | 指定v6模板，全景／各分类、对象／内容、关系／指标及公开来源 | CLI→采用→发布→独立重开→artifact→Renderer同一DerivedView；安全出处不泄露私有路径；结构／来源／语义／准入分报 |

零模型回放比较准确身份、来源和允许变换；未来新LLM答比较业务逻辑一致、有据改进、确认回退、仍未解决，不要求逐字逐句或记录数量相同。任何有序路径／操作数的语义顺序仍严格保留。默认Activity／Process和公共Agent不变；本轮未执行上述生产验收或新阅读。

## 1. 判定方式与通过边界

每项保存检查ID、准确任务／版本／输入与响应摘要、预期、实际、来源和判定。PASS／PARTIAL／FAIL／NOT_IN_SCOPE／NOT_VERIFIED分开；未执行不是通过，也不一定是模型漏读。

- D程序检查：字节、Schema、集合、typed引用、连续原文、明确操作数及实际依赖。自动测试使用冻结材料和scripted Provider，零业务模型／重扫／客户构建。
- F有界语义fixture：已核源码及明确正反例，验证保存、拒绝、隔离和展示。只证明该fixture。
- S原文审阅：核对业务具体性、关系机制、量口径、条件、阶段与遗漏；记录已审／未审范围，不要求增加模型审阅轮。

D通过不推出S通过，模型自报完整不产生准入。记录可独立保留，完整算法／场景另验；失败原答不修改，未审和错误不入正式业务图。源码保真与依赖完备是不同验收项。

2026-10-18的[历史依赖专读实验](dependency-reading-v4-verification-20261018.md)为5次Schema合法、整份合同0次通过，采购40项跨原答18支持／22部分；该批财务统计30项未入范围。后续395处置、两层发布及有限补读按各自收据验收，不用这个旧批次覆盖后继结果，也不反向追认旧回答通过。下表是持续验收标准，各项当前能力以对应实现和最新有限交付分别判断。

## 2. 十三层合同的当前映射

| 稳定ID | D必须检查 | F/S必须核对／拒绝 |
| --- | --- | --- |
| EO-001 冻结任务和容量 | L/R/C/B配方及实际前置；共享C去重；planned／reused／blocked／started分别计；完整输入及字符门 | 不沿用339+944=1283调用；拒绝隐藏修复／改模型／静默截断，最新样本不作系统上限 |
| EO-002 原文保真和必要依赖 | 原身份→用途→实际正文映射；页面事件、字段登记／取值／序列化依赖；XML闭包；缺必需源码零调用 | 413份旧正文保留不证明必要前端依赖齐全；只读标签或共享保存函数不算完整业务输入 |
| EO-003 统一响应结构 | kind独立Schema、原答捕获、解析／保存／重开同一版本；拒绝重复键、额外项、坏JSON | 不拼旧v5字段，不用人工修正版；十类允许空但不等于已经无遗漏 |
| EO-004 引用与固定键 | 输入键恰一回应；SOURCE比较左端固定；CURRENT owner程序确定；query/call/branch类型及task精确 | 合法ID指错对象／业务量仍失败；不猜修、不用GENERAL兜底 |
| EO-005 连续原文 | 指定sourceRef内唯一连续片段；投影后须落在同一原文保留段，不跨删除区间；必要消歧；原source map闭合 | 真引文不能位于另一材料；不得拼接删节、模型造路径行号 |
| EO-006 断言支持 | 原断言、机器XML证明、模型业务证据各自可追溯 | 正确结论配错证据失败；机器写目录不自动证明页面请求值流 |
| EO-007 具体实体与角色 | L具体定义冻结，R/B不能改实体；SOURCE观察对应已有类型；GENERAL不作主端点 | 共表不合并，伪ENTITY／仅名字具体也不成功；运行实例未知不阻断静态类型 |
| EO-008 十类关联 | typed边、归属、性质、条件和实际依赖闭合；图文共一结构 | 页面类型不只放维度；关系具体端点须贯穿量和指标，软件保存过程不替业务交接 |
| EO-009 量和公式 | 五量族、明确量种、固定角色、有序操作数、已有／建议性质、依赖及边界 | 金额不当数量，本次不当累计，整单oper与明细basic分开；分析量不强制等于UI量 |
| EO-010 分支与阶段 | QUERY/CALL/ARGUMENT/TRANSFORM/BRANCH分别校验；兄弟独立；完整算法含失败／缺失路径 | 坏else不抹正确调用；保留调用不证明完整状态。默认覆盖、可选、循环、异步、局部与表单分别核对 |
| EO-011 跨轮对应修订 | 完整双LOCAL和R/C真实前置；原ref与当前映射分开；修订精确指向并处理真实依赖 | 不默改旧定义，不据同名／最后写入合并；不从两个局部交接自动补长流程 |
| EO-012 失败和准入守恒 | schema失败与记录失败分层；终态及分母、原答、隔离、语义审阅及准入分开 | 局部保留不宣称全体成功；历史fixture通过不接受不同新回答；未知不掩盖工程缺陷 |
| EO-013 同结构展示 | 确定性目录／三图／来源展开和重开；零Provider | 不在图中补业务边或润色新事实；候选、条件、未知和分析性质显示一致 |

程序结果须区分executionComplete、contractComplete、requiredScopeComplete、semanticReviewState、publicationState。无效响应原文可读；可审记录、语义接受、正式发布三套范围不能混报。具体化的可执行保证是限制错误通道和拒绝不闭合结果，不能许诺任意模型永不误读。

## 3. 原25项Backlog与当前任务

原ID保留，关闭只限[backlog](../../supplements/evidence-to-ontology-improvement-backlog.md)声明范围。1—3对应用途任务组织，4—7对应技术筛选，8—13对应源依赖与压缩，14—20对应十类／引用／量／失败合同，21—23对应容量保真及语义，24—25对应汇总展示。最新设计修改不新增关闭项。

原第2项“每入口／包对一次”已退役为旧v1历史机制，不能作为当前验收。新分工的调用数按冻结图计量；不自由选题／不隐式修复原则仍保留。

## 4. 采购40项原始语义验收

权威原清单是[acceptance.json][purchase]；它是事后验收输入，不发给模型。以下忠实保留原ID及含义，预期必须同时保留对象、方向和条件；相反肯定断言即失败。每次只评实际请求范围：原实验未提交状态算法的项记未入模，V3定向补正文后的同项才可评漏读／误读。示例100、60、40等不是实际业务数据。D核对相应字段／引用／操作数，表内业务判定由F/S完成。

| 原ID | 预期结果／明确拒绝项 |
| --- | --- |
| O01 | 请购、采购订单、采购入库为需求、安排、本次入库三个业务类型；拒绝仅通用单据描述列名称 |
| O02 | 三类明细各自归属对应主单；拒绝因共表合成一种无业务归属的明细 |
| O03 | 商品是需求、订购、入库持续引用的跨阶段对象 |
| O04 | 仓库为入库库存去向；不倒推请购已确定最终仓库 |
| O05 | 主单内部ID、业务编号为身份候选；明细有自己的ID；不补唯一范围 |
| R06 | 订单可选用linkApply引用请购单号，方向下游→来源 |
| R07 | 入库可选用linkNumber引用采购订单号，方向下游→来源 |
| R08 | 订单明细→请购明细、入库明细→订单明细，以linkId保存来源明细ID |
| R09 | 通用新增路径拒绝linkApply与linkNumber同时填写；不扩大适用路径 |
| A10 | 订单页面选择请购传状态1或3，页面表示已审核／部分采购 |
| A11 | 入库页面选择订单传状态1或3 |
| A12 | 页面选择限制仅为该操作条件；不直接推广全部后台保存API |
| A13 | 有请购来源的订单及明细保存后，按关联订单量重算回写请购办理状态 |
| A14 | 有订单来源的入库及明细保存后，按关联入库量重算回写订单办理状态 |
| A15 | 请购可分批关联多张订单、订单可多次入库；拒绝固定一对一 |
| A16 | 请购需求被订单承接、订单数量已入库为两种进度；共status也分开 |
| S17 | 实际关联路径无分批记录→已审核；拒绝写成完成 |
| S18 | 至少一非零原商品的办理量缺失或不足→部分完成 |
| S19 | 已有分批且参与比较的全部非零原商品足量→完成 |
| S20 | 原单商品数量0跳过比较，不据此判不足 |
| S21 | 所示常量1已审核、2完成、3部分完成；显示名还随业务类型变化；不按SKIPED字面译成跳过 |
| S22 | 请购承接linkApply、订单入库linkNumber，按实际不同过滤；不可互换 |
| S23 | overLinkBillFlag影响超量限制；拒绝一律不许超量 |
| S24 | 有来源及相关数量字段才适用；新增／更新办理量计算路径不同 |
| S25 | 请购足量被订单承接不表示商品已入库 |
| D26 | 两进度对象类型分别作为分析范围，即使公式相同 |
| D27 | 来源单据维度明确请购／订单及关联范围，不能靠名称暗含跨单范围 |
| D28 | 按商品扩展标识、同商品可比单位比较；不跨商品直接加量 |
| D29 | 仓库可观察入库去向，但整单进度SQL未按仓库分组；仓库指标需有仓库明细 |
| M30 | 原单按商品扩展标识SUM(oper_number)，两场景分别需求／订购量 |
| M31 | 累计办理也按商品扩展标识SUM(oper_number)，按来源单号、linkApply／linkNumber等实际条件过滤；与原量独立 |
| M32 | 另一来源明细完成量SUM(basic_number)，有来源明细ID与可选业务类型条件；不替代整单oper口径 |
| M33 | 派生未办理量＝原量−累计办理量；分别未承接／未入库 |
| M34 | 派生办理比例＝累计办理量÷原量；分别订单承接／入库比例 |
| M35 | 原量0不计算比例，这是候选定义边界，不冒充后台执行规则 |
| M36 | 允许超量时差额可负、比例可超100%；不默认截断 |
| M37 | 差额／比例属派生分析，不冒充已有报表，也不代替源码状态比较 |
| U38 | 业务号组织／租户唯一范围未知；重复号校验不足以证实 |
| U39 | 所有后台保存路径是否同样强制页面来源状态限制未知 |
| U40 | 未展开其他分支是否改变数量、单位、状态口径未知，不自行补齐 |

M32在V3实际补入的是getRealFinishNumber及其排除当前单、可选subType、basic_number与反换算；不能将其表述成另一未给普通getFinishNumber正文。细粒度解释以各版实际request为准，见[V3 E116语义核对][v3-e116]。采购40项是用户指定目标的覆盖清单，不是所有可识别知识全集或模型准确率；两轮累计与联合单独覆盖分别记录，未撤销首轮不能被联合结果默默覆盖。

## 5. 财务／统计30项原始语义验收

权威原清单是[acceptance-finance-statistics.json][finance]；S01—S15属于本清单，不与采购S17—S25混用。E194单包只评E194范围，不能以E225保存规则判其遗漏；所有业务条件由F/S核对，D只承担结构与显式表达式检查。

| 原ID | 预期结果／明确拒绝项 |
| --- | --- |
| F01 | 财务主单插入后按billNo且未删除回查，headId/type传明细保存 |
| F02 | rows解析null或长度0，saveDetials抛ACCOUNT_HEAD_ROW_FAILED；不扩大成所有非空无效行 |
| F03 | 每行保存headerId；有billNumber才查业务单据并将内部ID存AccountItem.billId |
| F04 | eachAmount缺失／空字符串保存BigDecimal.ZERO |
| F05 | 仅type=付款的非空金额保存0−输入，其他类型不取负；不声称结果必负 |
| F06 | 全部明细插入后，仅billId非空、业务单据存在、debt非零才调用最终欠款helper |
| F07 | debt＝discountLastMoney＋otherMoney−deposit−abs(changeAmount)，四项null各按0 |
| F08 | E194批量入口按输入业务ID逐个取单算debt，非零才更新；不误称保存明细入口 |
| F09 | helper按业务ID取关联财务金额，仅debt与该金额都非null才写lastDebt |
| F10 | SQL按ai.bill_id分组SUM(ai.each_amount)，不是先对每行ABS |
| F11 | 排除已删财务头／明细；idList有值才按ai.bill_id过滤 |
| F12 | 匹配业务ID后对已聚合eachAmount取ABS；无匹配行返回初始0 |
| F13 | lastDebt＝debt−abs(sum(each_amount))，按业务ID选择性更新；不加绝对值或零下限 |
| F14 | E225保存触发与E194批量修正为不同入口；不强排必经顺序 |
| F15 | 币种及跨币种换算未证实，保留未知 |
| S01 | 登录名非admin才调用统计service；admin保留初始空map并成功200 |
| S02 | SELECT DISTINCT含dh.id等单头字段，粒度是去重单头，非每明细行 |
| S03 | 存在未删明细、头未删，dh.type限入库／出库 |
| S04 | dh.oper_time起止过滤分别>=、<= |
| S05 | forceFlag为真才加状态1/2/3；creatorArray非null才加创建人范围 |
| S06 | operTime划分today/month/yesterday/year；isWithinRange两端包含 |
| S07 | 同单据可同时进入今日／本月／本年不同期间，不能直接说重复行 |
| S08 | 入库／采购的discountLastMoney累计到对应期间Buy |
| S09 | 出库／采购退货的discountLastMoney累计到BuyBack |
| S10 | 每期净采购＝Buy−BuyBack |
| S11 | 采购口径discountLastMoney；totalPrice.abs()为零售相关分类，不可替换 |
| S12 | 返回净采购还经parseHomePriceByLimit(...,"buy",priceLimit,"***",request) |
| S13 | 权限后处理按本次真实正文验收：旧样本未给helper时保留未知；当前正式输入已给parseHomePriceByLimit，需解释其实际类别／配置分支及输出，不沿用“正文缺失”。静态规则不证明每个运行角色可见实际金额 |
| S14 | 统计币种／跨币种换算未知 |
| S15 | 日期工具／比较不足以证实的时区口径未知 |

## 6. 已知失败回归与拒绝输入

以下是必须能保存、定位或拒绝的最小回归输入；不要求重新调用模型复现随机错误。D/F检查实现放在主设计指定的现有Module接口；S判定保留原文对照。成功历史样例同样保留，不能因添加拒绝检查损失其正确局部定义。

| 稳定ID／依据 | 最小输入与预期／拒绝行为 | 方式 |
| --- | --- | --- |
| EO-101 原实验／V3：入模与遗漏 | 状态方法仅登记位置但正文未提交→记未入模；V3恢复21项方法／声明／常量和同源XML后若仍泛化，不再归因未给算法。拒绝全加381项或偷用验收补证 | D＋F/S |
| EO-102 原实验：无效原答 | 缺name/definition、悬空引用、采购非法JSON→保留原答失败；删除额外括号的分析副本不得替代模型原答入库 | D |
| EO-103 V3／V4：跨轮错类别／裸ID | 裸OT1、关系ID当实体、首轮OP3被误说新增→拒绝；正确task/localId与左右objectTypes允许集通过。准确ID不豁免语义错指 | D＋F/S |
| EO-104 V3／V4财务：LEFT JOIN | 非空billId产生非空idList，WHERE ai.bill_id IN排除未匹配行；拒绝单凭LEFT JOIN断言本路径明细可缺省，也不据此证实业务必填 | F/S |
| EO-105 V3／V4财务：业务名与符号 | 0−eachAmount只变号；负输入可变正。拒绝保存必负；changeAmount／deposit无原文支持不译找零／押金／预付款；字段名称与定义所属对象一致 | F/S |
| EO-106 V3／V4统计：粒度与去重 | 头连接多明细仍DISTINCT单头投影；量定义须保留去重／防放大，不只写事实里含distinct；拒绝按明细倍增头金额 | F/S |
| EO-107 V3／V4统计：边界／后处理 | 缺DAY_FIRST_TIME、DAY_LAST_TIME、firstDayOfMonth正文→具体静态缺口；拒绝惯例补00:00—23:59。缺价格后处理→不假设恒等；内部净额与返回可见值分开 | F/S |
| EO-108 V3统计：空值与布尔 | 桶初值0与每记录金额null分别判定；源码无null保护的静态行为可识别，DB是否出现null未知；拒绝全部统记UNKNOWN。forceFlag需true，不缩成非null | F/S |
| EO-109 V4：跨记录矛盾 | 同两量差额评估NOT_APPLICABLE/null却另造PROPOSED库存余量→显式未通过语义一致性；当前旧门禁未覆盖不能称程序已能通用识别矛盾 | D（可确定链接）＋F/S |
| EO-110 V4：状态回归 | 完整算法已有空batch→AUDIT却联合说完成→失败；保留跳原量0、缺量／不足、全足量各条件，不用简短自然语言压掉分支 | F/S |
| EO-111 V4：建模合同与合法错配 | 采购退货评估指采购入库、销售退货／零售指销售出库，或销售退货误type=出库→S失败；decision与modelingKind、已有／派生性质不一致→D拒绝 | D＋F/S |
| EO-112 V5：联合容量失败 | 联合max_output_tokens无完整回答→失败范围未验证，不否定两轮业务方案；记录实验任务／进程与底层重连区别，不能声称仅两后端请求或已确诊输入挤占输出 | D＋S |
| EO-113 V5：正确长度仍错误量 | MET5写allPrice+taxMoney却链接allPrice与taxLastMoney→S失败；元数／引用存在通过不豁免 | D＋F/S |
| EO-114 V5：分支表合同不足 | 分支表只在解释后可选呈现→不能声称已强制先分支后解释；无分批→1的局部正确不等于完整状态表验收 | D＋F/S |
| EO-115 V6：用途编号合同冲突 | 材料E116:V/U/R与A导航use键混用→按实际合同定位错误并修订合同，禁止全归模型；正式只保留主设计明确的命名空间 | D |
| EO-116 V6／V7：当前量当累计 | info.operNumber=preNumber−finishNumber时operNumber是本次剩余待办，不可绑定累计已办理；12／22模板候选全隔离，算术模板正确不能挽救量义错误 | F/S |
| EO-117 V6／V7：引文／自由绑定 | 删中间代码拼结束括号→非连续原文；sourceBindings自由句或RHS出现变量不等于量自身绑定；自由文本不能可靠绑定时记未验证，不猜对应 | D＋F/S |
| EO-118 V7：覆盖不证明具体性 | 11用途／11回应、两关系条件分开，但全连“当前单据→来源单据”且自报SPECIFIC→具体实体失败；父类型／角色不能替代已支持独立类型 | D＋F/S |
| EO-119 V8：具体实体与类型链正例 | E_PURCHASE_RECEIPT入库/采购、E_PURCHASE_ORDER其它/采购订单、E_PURCHASE_REQUEST其它/请购单独立；linkNumber入库→订单、linkApply订单→请购共享同一订单定义；可带通用父类型。只接受类型级连通，不推出实例链或运行成功 | D＋F/S |
| EO-120 V8：映射覆盖仍有错引／元数 | 22候选全部处理、11用途映射一致不豁免C002错引S128/S129、C005条件错指S135及5公式元数错；拒绝因整个原文另有正确支持而通过单项引文 | D＋F/S |
| EO-121 V9：绑定与计算／比较分开 | 四局部金额式保留正确输入、输出、顺序；订金=(V013+V014)>V015须匿名ADD只用V013/V014，V015为比较右侧，超额抛异常而无虚构金额输出；ADD多V015→拒绝有限结构完整 | D＋F/S |
| EO-122 V9：直接依赖与最终值缺失 | 累计allTaxLastMoney实际来自逐行taxLastMoney，后者受税分支影响；仅链接行金额→完整依赖失败。扣订金局部式正确但漏后续配置置0／转debt→最终值失败 | F/S |
| EO-123 V10：失败trace合同 | 13取值记录／17量回应仍漏税率税额分支、累计回退／过滤范围、配置覆盖；5引用问题＝3反向关联缺失＋2把步骤ID放inputRefs；41 UNKNOWN材料绑定不能替代已给材料。拒绝记录齐全等同完整 | D＋F/S |
| EO-124 V10：方向与静态／运行混淆 | INITIALIZE.afterStepRefs指ACCUMULATE、READ指后续TRANSFORM，而实际合同未解释方向→合同不足，不能全归模型。全LOCAL_ONLY只因无运行值→不能免除静态默认／覆盖阅读；改为明确定义前置与独立staticGaps/runtimeUnknowns | D＋F/S |
| EO-125 V11：90位置正例与边界 | 90/90回应、原句完整且完整正文只一份；税率→税额→逐行价税→累计→优惠及配置默认／扣减／表单写入／置0转欠款主要遗漏补出。仍不得接受全部源码覆盖、25自报COMPLETE或全量依赖正确 | D＋F/S |
| EO-126 V11：五引用错的两根因 | 未定义Q_FORM_CHANGE_AMOUNT_S129造成summary集合／位置quantityRefs／summary.quantityRef三错；Q_LINE_TAX_LAST_MONEY.sourceLocationRefs误填材料E116:S129、E116:S134两错→D失败；禁止猜建量或替换ID修原答 | D |
| EO-127 V11：无环的假前置 | S129_L0025累计误依赖可选L0021；S134_L0045回调安排误依赖可选扣订金L0043；S134_L0039优惠额误依赖可跳过L0037。图虽无环仍S失败；按真实guard与汇合保留多路径，不写必经前置 | D（无环）＋F/S（路径） |
| EO-128 V11：局部／表单阶段混写 | Q_UI_CHANGE_AMOUNT把局部V012与后续表单阶段合写→完整量失败；表单置0不会修改原局部变量，不能称无条件唯一最终金额；S129与S134分开，不拼成同次执行 | F/S |
| EO-129 V11：旧断言证据退化 | C002引S128真实退货选入库片段支持入库选订单→支持性失败；C005引S135但代码不在该材料→精确引文失败。9引文仅8匹配；V9/V10修过也必须重验本次输出 | D＋F/S |
| EO-130 V3—V11：修订、保留与展示 | 联合通过但amendments不改首轮LEFT JOIN／找零／悬空ID→累计结果仍有错；稳定ID和精确去重不得靠同名同表合并；图与说明不能增条件外长链、真实实例、派生“已有报表”或新润色结论 | D＋F/S |

EO-119的V8实际原答生成11具体子类型＋1父类型，22候选为11保留＋11同型合并；两条目标关系的主要业务含义获支持，但不是所有候选／关系均语义通过。该薄版按用途及CURRENT/REFERENCED核对两端，未逐字执行正式sourceCandidateRef／targetCandidateRef全部字段。V9—V11固定复用V8实体，不能声称实体生成已再次回归通过。

EO-125的90位置是S129的34处、S134的43处、S5的13处；是保守词法候选，不是完整作用域／跨过程数据流。V11虽无环仍有EO-127，25份COMPLETE仍有EO-126／128／129；不能把其中任何一个统计数字升级为语义完成证据。

历史反例中的旧字段描述当时实物，不要求新模型重新维护。新目标使用逐用途L、固定R、独立C及业务B，证据内联、程序生成身份和反向索引；反例的业务拒绝目的保留，按当前响应合同映射。不得继承未执行的历史typed检查为通过。

## 7. 本轮机制的必测反例

这些反例归入已有十三层，不新增验收层；EO-U编号只是新fixture身份。每例都要通过同一正式准备／请求／消费／重开端口。

| fixture | 最小输入 | 必须观察 |
| --- | --- | --- |
| EO-U01 用途分组 | 同后端两不同页面用途、同页两来源 | 具体用途不合并；每个来源选择独立，完整成员映射 |
| EO-U02 依赖缺失 | 回调写字段、已有formValue拼装，但无字段登记 | 定向同源补齐；不可定位则MISSING_REQUIRED_SOURCE，零Provider，不称模型遗漏 |
| EO-U03 噪音压缩 | NON_LITERAL_ASSIGNMENT登记与真实动态赋值同时存在 | 诊断移出，真实赋值／请求依赖保留；只一份必要导航；投影保留段逐一还原，跨删除区间拼成的假连续引文拒绝 |
| EO-U04 主体泛化 | 三具体名称但定义只写通用记录／业务含义未区分 | 结构合格不等于具体语义；不允许正式主端点以GENERAL代替 |
| EO-U05 比错双方 | SOURCE选择A，候选A，当前B | 固定比SOURCE与候选；不能答“A与B不同”冒充否定匹配 |
| EO-U06 所有权交换 | 当前B保存引用A；合法A、B两ID | CURRENT动作／属性固定B；SOURCE影响单列，不能互换owner |
| EO-U07 方向 | 当前保存来源编号，同时来源业务推进当前业务 | 引用B→A，交接A→B分别保存；不自由倒转 |
| EO-U08 机器写证明 | XML精确列值、Mapper绑定存在；模型不重抄placeholder | 机器附完整证明；模型仍核字段流与分支，不因没重复抄而误拒 |
| EO-U09 伪写 | SELECT/WHERE、明细linkId或UPDATE被拿来证明INSERT头引用 | 隔离该证明；正确独立字段观察保留 |
| EO-U10 XML支持边界 | 动态列值条件错位、nested choose、算术SET | 不进确定写目录；原文保留且说明有限支持，不造全能解析器 |
| EO-U11 子项隔离 | 同方法两个正确SQL调用，一个else拼接引文错误 | 两调用仍可审；错branch隔离；完整算法不通过；不删除整method |
| EO-U12 间接调用 | 方法调用Service，再由Service调用Mapper | 不标直接Mapper，不造实参；候选目标保持原技术状态 |
| EO-U13 量族 | 页面本次量、NEW/EDIT校验、保存后SUM并存 | 分族定义；不要求分析SUM等于页面字段；修改SQL不证新增路径 |
| EO-U14 量种与角色 | 实物SUM、金额、记录COUNT | 明确分类；金额／本次量不能进入累计数量差额／比例 |
| EO-U15 完整状态 | 空batch、原量0、缺项、不足、充分及默认 | 空batch不误为完成；不借另一method的合法path补分支 |
| EO-U16 阶段覆盖 | 局部a写表单，异步将表单置0 | a未变化、表单后阶段变化分开，不强排异步全序 |
| EO-U17 前置和共享 | 两个B共享同C，一个R有局部坏证据 | C只发一次；B真实前置完整；独立量可审，依赖坏关系的指标隔离 |
| EO-U18 不递归膨胀 | 私有prepared含完整前置packet及正文副本 | 模型input仅正文及原答各一次；实际MB按序列化计，无隐藏第二份 |
| EO-U19 新旧合同 | 同一旧v1/v5原答输入新reader | 精确拒绝跨合同升级；旧reader仍按原身份可读 |
| EO-U20 一般技术包对 | 两入口共享方法但无选择／回填／引用证据 | 只候选或NO_LINK／UNRESOLVED；不造SOURCE，不判业务强关联已成立 |

| EO-U21 后台守恒 | 原后台核心／补充正文或计算候选在重组中消失 | originalInventory单一处置；每任务closureReceipt与实际sourceRef完全对账，无理由遗漏拒绝 |
| EO-U22 缺分支全集 | 模型列3条正确分支但索引无法证明是否全部 | coverageBasis为PARTIAL_INDEX/NO_CHILD_INDEX时coverageVerified强制NOT_VERIFIED，不以自报完整准入 |
| EO-U23 伪确认调用 | 方法名命中查询，但无精确Mapper语句绑定或实参来自另一调用 | 只能CANDIDATE／UNRESOLVED；不能形成确认CallPair或把Service叫直接Mapper |
| EO-U24 同型与修订 | 来源匹配YES、两个不同CURRENT；另有未审replacement | 不自动合并CURRENT；R显式typeCorrespondence和独立RevisionDecision必需，未审不改effective目录，入边未处理隔离 |
| EO-U25 变体闭合 | GENERAL_LINK填写虚假来源链，或R六类currentDetails漏键 | 按kind／variant生成的封闭Schema及实际解析／重开门拒绝交叉字段；六键必填可空，源选择与一般联系各守固定端点 |

## 8. 验证顺序、正式迁移和关闭条件

1. 零模型：源映射、依赖补齐、噪音删留、动态XML、任务键、Schema、记录隔离、量族和实际容量。只运行直接覆盖本变更测试，重型串行。
2. 对保留的实验机制做正式端口等价回放：完整实发请求／Schema／前置及同原答诊断逐字节或规范定义一致；不只比较MB。
3. 对新修正做新版本差异测试：预期只改变已声明义务，保留旧失败原答，不能称旧实验使用新合同已通过。
4. scripted Provider贯通L→R/C→B→保存／重开／CLI/artifact／三图，检查未知和失败未进入正式图。
5. 正式有限真实复测另以准确任务图和实际模型绑定冻结范围：采购、财务、统计仍按70项逐项审阅，不自动失败补问。当前文档工作不发模型。
6. 全清单离线准备后报告用途、内部任务数、单任务最大输入；包对／B的完整大小须有真实双LOCAL及R/C。缺前置报估算，不拿单样本代全系统。
7. 全量真实运行单独范围；无全量语义和容量不能关闭相应义务。旧339／944及1283只作历史计数，不授权自动扩大。

验收记录必须能追到具体原答而非人工拼接正确片段。部分记录接受不追认整任务；一次有限样本成功不外推其他模型、跨系统、稳定性或正式大范围必然通过。框架保证的是同源同合同同消费者和准确拒绝／保留行为，业务语义仍需实际验证。

### 8.1 Schema与调用故障补充验收

本节细化EO-001／EO-003／EO-004／EO-012及backlog18／21，不重写已冻结138项清单，也不把下面规划门记成已经执行通过。设计由[响应合同§10.12](source-first-response-contract.md#1012-schema精简与pro-provider兼容)及[输入合同§6.1](source-first-input-contract.md#61-max_output_tokens故障定位与容量门)拥有。

| 对应检查 | 必须覆盖的场景 | 通过标准 |
| --- | --- | --- |
| EO-001：真实计量 | 旧12—16KB A、旧十类LOCAL、新四kind及真实R/B前置分别测量 | 任务职责和相同字节范围明确；源码、组织、提示、Schema、前置及完整请求分别报告，候选与实发不混 |
| EO-003：表示等价 | 根不可达定义、重复状态／目录、跨定义引用；四kind及R两变体、空／非空候选 | 当前字段、required、类型、枚举、合法空值与原引用范围不变；仅保存一份必要定义，不换成宽松Schema |
| EO-003／004：非空正反例 | 具体实体、非空量、嵌套typed引用、未知原因；非法task/category/path／owner及漏键／额外字段 | 原／候选同实例的接受拒绝、记录隔离及有效前置相同；12×3空主体样本不足以关闭全部合同 |
| EO-003：真实服务子集 | 原not:{}小反例、正式Schema中的不可能分支／空目录及其他实际关键字 | 已知不兼容形状调用前拒绝；修正表达经普通解析及限定Pro诊断接受，不弱化禁止条件，不据静态PASS认服务已通过 |
| EO-001／012：错误定位 | Java OOM零Provider、本地字节／字符阻断、max_output_tokens、invalid_json_schema、服务capacity | 分层保留原观察及精确请求；未知根因保持未知，不把三者或五者都叫模型上下文超限 |
| EO-012：诊断完整性 | 超过限长的CLI事件／stderr、无回答、缺上游用量／上限 | 实际可取原记录单独保留，摘要截断具名；无回执则null／未知；不把tokens0或maxOutputBytes当服务证据 |
| EO-003／011：消费者闭合 | 实际Provider捕获、同答解析／隔离、前置、outcome／checkpoint及新进程重开 | 同次精确出站Schema贯穿；新摘要／资源束／指纹准确更新；旧请求、失败和旧Schema不改写，字节漂移不精确复用 |
| EO-007／009及原70项：业务 | 合同兼容后有限核心真实新答 | 三实体、两关系、量／指标／状态逐项核原文；诊断短答和压缩候选不是业务前置或语义成功 |

当前Schema表示及静态门已实现：22项聚焦检查、135项消费者检查最终通过，12组1562实例新旧判定一致；新Java进程已重开带新Schema的脚本结果并读取目录、Markdown及HTML。原失败收据保留。全740容量重测通过，输入／提示逐项不变；uniqueItems修正批次L／R两变体／C真实运输通过、B当时仍失败；后继B等价分组已获正式生成器运输，有限业务已有后续收据。旧阶段未启动不代表当前从未执行，运输/工程不代替真实语义。只运行直接覆盖改动的检查，重型串行。账户保持用户已登录的Codex／ChatGPT Pro路线，不以API key、换模型或隐式补问作为修复。

### 8.2 P04/P05 Schema兼容性测试（当前定向检查已通过，服务另验）

当前uniqueItems修正验收：3项预期RED已观察，7项兼容＋15项旧合同＋70项直接消费者＝92项GREEN；当前源SHA与收据相符。12组旧／新Schema的1562有限实例判定一致，重复拒绝另由新parse／reopen回归覆盖。该诊断批次生产生成器L／R两变体／C成功而B失败；后继B分组亦经实际运输，仍不关闭全Provider形状或业务语义义务。新中性26次（20成功／6失败），新增业务0次，详见Provider诊断与schema-trigger-diagnosis-20261019/final-diagnosis-report.json。

`OntologyUseSchemaCompatibilityTest`是本轮新增的冻结fixture测试，覆盖四种用途、REFERENCE的`SOURCE_SELECTION`与`GENERAL_LINK`、空／非空上下文，以及P06/P07非空实体、量、证据路径的解析／规范化重开。它固定现有Draft 2020-12及四个`ontology-*-response-v1`身份，检查封闭对象、文字`const`／`enum`显式类型、根可达`$defs`闭包，并拒绝`oneOf`、`not`、错误typed引用、错误task/category、额外字段和缺少固定键。Schema遍历只沿`properties`、`items`、`$defs`、`oneOf`、`anyOf`等Schema值前进，不把业务`const`或`enum`内容当Schema；不设任意根知识库上限或序列化字节常数。原生成器在不可达定义及诊断丢失上实际RED；修正后的5项Schema门、15项旧合同、2项私有诊断共22项通过，实际Pro另验。原／新12组Schema的1562个正反实例判定相同；这是有限结构与消费者证据，不是全响应语言的自动数学证明或业务验收。

Root采用本模块已有隔离Java17定向执行器，实际收据为workspace下`verification/schema-compat-final-focused-v1-receipt.json`及`schema-correction-20261019/instance-equivalence-report.json`。常规Maven生命周期仍受无关旧测试阻塞，不改无关测试、不运行全仓套件。测试作者未执行验证，root按准确收据执行；本轮合成2次（1成功1失败），新业务调用0。

### 8.3 LOCAL `uniqueItems`回归（直接检查已通过，语义另验）

The focused regression keeps the current four-kind and variant case matrix. `allKindsAndContextsUseReachableClosedProviderCompatibleSchemas` now requires all 12 generated outbound schemas to omit `uniqueItems` at every schema-valued location. `providerGateRejectsUniqueItemsEvenWhenNested` uses a nested `scopeAssessment.readUseRefs` array to require `OntologyUseWireContract.requireProviderCompatible` to reject the unsupported keyword.

`providerSafeSchemasAcceptEmptyAndUniqueReadUseRefsButRejectDuplicatesOnParseAndReopen` deep-copies each generated schema and removes only `uniqueItems` before exercising `OntologyUseResponse`: empty `readUseRefs` and unique nonempty legal IDs must parse and canonical-reopen, while a duplicate legal ID must throw in both paths. The copy preserves the response fields, schema-version identity, input-derived enum/type constraints, and closed-object checks. 这些定向回归已纳入§8.2所述92项直接GREEN及对应收据；结果不扩大为全量业务语义通过，旧失败和静态/运输/语义三个分母仍保留。

[backlog]: ../../supplements/evidence-to-ontology-improvement-backlog.md
[purchase]: ../../../../../../../ontology-luna-experiment-20261015/acceptance.json
[finance]: ../../../../../../../ontology-luna-experiment-20261015/acceptance-finance-statistics.json
[original]: ../../../../../../../ontology-luna-experiment-20261015/findings.json
[audit]: ../../../../../../../ontology-luna-experiment-20261015/context-audit-20261015/summary.json
[v3]: ../../../../../../../ontology-luna-v3-validation-20261015/evaluation.json
[v3-e116]: ../../../../../../../ontology-luna-v3-validation-20261015/semantic-review-E116.json
[v4]: ../../../../../../../ontology-luna-v4-validation-20261016/evaluation.json
[v5]: ../../../../../../../ontology-luna-v5-probe-20261016/findings.md
[v6]: ../../../../../../../ontology-luna-v6-output-probe-20261016/findings.md
[v7]: ../../../../../../../ontology-luna-v7-role-probe-20261016/semantic-review.json
[v8]: ../../../../../../../ontology-luna-v8-definition-probe-20261016/semantic-review.json
[v9]: ../../../../../../../ontology-luna-v9-binding-probe-20261016/semantic-review.json
[v10]: ../../../../../../../ontology-luna-v10-value-reading-probe-20261016/semantic-review.json
[v11]: ../../../../../../../ontology-luna-v11-location-probe-20261016/semantic-review.json

当前uniqueItems回归夹具范围：有合法用途ID的上下文同时核空数组、合法不重复及重复拒绝；已有COMPUTATION夹具没有用途ID时核空数组可读、越界非空拒绝。不能假设每个计算任务都具有页面用途ID；其余空上下文分别覆盖四kind的合法非空及重复情形。

## 9. 全实验知识的生产验收矩阵

本节把[实验总设计K01–K40](experiment-design-consolidated.md)并入现行生产验收，补充而不替换原70语义、13层合同、30历史回归及25新增反例。下表是生产义务/继续门，不代表每个反例已经全范围执行；实际通过范围继续由各交付收据拥有。

| 检查组 | 必测正例与反例 | 通过标准／当前边界 |
|---|---|---|
| E-源与材料 K01–K09 | 页面只在请求目录、同页两来源、无前端；已登记XML未选择；Mapper无方法体；动态SQL；裁剪跨间隙；纯布局与含规则工具类 | 原材料逐项有去向；必要实际正文完整；短引文对应真实连续块；来源漂移/必需缺文零调用；不把纯机械清理扩大为整类删业务 |
| F-具体性 K10–K13/K17 | 共享接口下不同业务、同业务不同角色、多主语、未知运行实例；来源/当前比较错侧与方向反转 | 定义具体并贯穿端点/owner，逐关系定两端；旧唯一CURRENT门明确为机制限制而非业务唯一性；未支持多槽不伪称已迁完 |
| F-计算 K14–K16/K23 | 正确两SQL调用+坏else；空分批/零量/缺项/不足/足量；新增借修改SQL；本次代累计、金额代数量、局部/表单覆盖、错账户公式 | 独立正确调用保留，完整算法仍须全必要路径；逐量及操作数口径正确，派生分析不冒充实现，零分母/超量边界不省 |
| S-同异 K18–K21 | 同名异义、异名同业务、条件SAME、SAME/DIFFERENT冲突、不同端点/owner/metric operand入边 | 不按名/共表自动合并；保留全sourceFacets/条件及记录映射，typed入边重写闭合；冲突不可传递绕过 |
| S-业务图 K22–K27 | 关系有读取但无保存、只有权限无审批、同端点多含义；明细折叠带商品/仓库/来源；所有对象/关系列表按钮 | 关系含义、字段链、分层条件、动作和结果可展开；无依据不编岗位/实物/现金结果；同结构投影，折叠不丢边，v6不充当真值 |
| C-记录纠正 K28–K34 | 实际未发文、已提供未用、旧误审、错引、错相邻目标、锁定字段；真实PATCH与手写after区分 | 精确目标/前像/实际源码位置及白名单；真实上一坏答进入后继，未授权兄弟保持；作者/原文/语义采用分开，坏依赖只隔离实际闭包 |
| C-预算与重开 K31–K32 | 三坏答、成功后重开、已预约未知终态、无origin旧占用、改task/plan名、删除历史列表、满额历史审计 | 当前每稳定记录总三次物理启动，无第四次；有据历史入账；成功/不明不重发；旧R2错误不撤有效R3，occupied与业务采用分开 |
| X-精确复用 K35–K37 | 395误展开2314、相同raw新地址、l1碰撞、Long/Int等值、多来源跨JVM换序、任一正文/Schema/前置漂移 | 范围/物理账分开；同请求可复用且typed重绑无歧义，漂移零Provider；导航兼容不排序业务数组，历史输入不假称精确缓存 |
| X-容量与服务 K38–K39 | 无源码小输入+失败Schema、uniqueItems/not、PATCH.required不足、capacity/权限/OOM、R/B缺真实前置 | 准确分层诊断、真实UTF-8/UTF-16计量，已知门超限零调用；静态等价、实际运输、业务语义分别通过；不以报错名断言模型窗口 |
| X-正式与性能 K40 | CLI完整请求/执行、canonical安装、新进程重开、raw/来源展开、同结构图；同输入A/B、下一进程漂移、完整数组顺序对照 | 实验同一机制走正式消费者；当前53补充/1006原答保持。局部摘要收益不代全链，RSS和footprint不混，全局性能及全量R/B仍开放 |

结论至少分为：工程/合同通过、记录机械可审、有限业务语义已审、正式准入、全范围完成。EXECUTED/FINISHED或有候选不能取代后四者；原候选被处置不等于业务已全部识别正确。真实业务错误、真实缺文、历史引文/已处理问题各用自己的分母，不能用旧告警总数当当前错误率。

当前[薄整改A—E](production-thin-remediation-delivery-20261024.md)已完成有限验收：68项唯一直接用例通过，policy-v1历史指针与policy-v2对象子锁、父替换/子字段删除、审计与采用共用保护、无PATCH及多目标别名绕锁均有回归。正式v11零新增业务调用，经CLI准备/执行/发布、新进程HTML重开和全保存内容对账通过；53补充、1006原答、全部业务数组顺序及351,357,941字节source-map保持，WITHHELD不提升。当前材料核对61,496块次匹配只证明有限实际发送保真，不宣称业务闭包或395全语义。计数夹具与整链wall/RSS分列；全局高内存、新SAME采用、完整SQL/算法证明继续未验收。

文档/代码变更只运行直接覆盖的检查，重型串行；不因全实验汇总而启动全仓测试、395重读、源码重分析或新模型调用。新真实阅读只对获授权的缺口/已确认错误，正常速度及原模型绑定，修正次数按相应准确版本计算。

## 10. 不可变材料、流式Reader与退役清理的定向验收

本节为M1—M4实验机制的生产验收，不替代业务语义／正式准入。M1—M3该批27项直接检查、正式A/B及全内容守恒通过，当时整体内存／吞吐目标未达成；后继Codec的独立新对照另见§11，不覆盖原失败。准确结果由[内存薄整改交付](memory-thin-implementation-delivery-20261024.md)拥有，不再次继承原68项或把395处置写成395语义通过。

| 检查 | 具体正反例／消费者 | 必须保持 |
|---|---|---|
| 清单内部所有权 | `OntologyUseManifestThinOwnershipTest`与manifest canonical-store合同 | 外部原输入／getter修改不污染内部；typed读取仍拒坏图／身份／范围；原规范字节不变 |
| 只读流与逐行格式 | `OntologyCanonicalJsonlStreamingTest` | transferTo外部接收器不能改owned数组；跨缓冲完整行通过；八类坏输入及合法前缀后的坏尾仍拒绝 |
| 全文验证与展示投影 | `OntologyRefinedProjectionReaderTest`及fresh Reader检查 | 展示不携raw但所有raw仍核；公开完整重开保raw；坏晚行／hash／重复ref等两路径都拒绝 |
| 原答／来源／业务／图守恒 | 正式start→execute→新进程HTML和独立对账 | 395／53／1006，全部JSON值／业务数组顺序、完整source-map与refinement日志SHA、browser dataset和非数据交互代码一致；WITHHELD不提升 |
| 过期代码清理 | 直接调用、动态资源、冻结class／prompt摘要及相关历史Reader | 无消费者须有证据；有测试先迁移；历史／公共入口未知则保留；不写只断言“方法不存在”的实现镜像测试 |
| 性能判定 | 同输入、同来源／限制、同操作，wall与每进程最大RSS分列 | 单独网页降内存不代替正式执行；更少重开次数不等于峰值下降；回退及未定位原因明确留Backlog |

文档及私有无用包装的清理只跑直接覆盖检查，不自动再执行一小时正式A/B。若实际改动Reader／Publisher／序列化／来源验证，则须用原存量做有界正式保存重开和全内容守恒；仍是0新增业务模型调用，不重跑395、不放宽接受条件。

## 11. Codec缓冲与整链性能的当前验收

Codec的输入、处理、输出及共享消费者由[持久化合同§1.1](../../references/canonical-persistence-identity-contracts.md#11-当前codec的生产详细处理)拥有；不新增本体识别职责。

| 验收层 | 直接覆盖 | 结论边界 |
|---|---|---|
| 字节与拒绝 | 18项Codec新旧对照，UTF-8键序／控制字符／surrogate／整数／strict与canonical、读写深度分离、固定字符缓冲边界、并发和失败隔离 | 只改内部表示；不能改保存字节、原读深度、异常类型或公开防御副本 |
| 共享消费者 | 另12项module／step、JSONL、manifest、旧工作流、v3保存及正式CLI相关检查 | 共享Codec不能只验本体；实际首先加载的5类／14提示／4bundle身份保持 |
| 正式保真 | 同输入的准备→执行发布→新进程HTML，五payload字节／顺序、395／53／1006及完整图守恒 | 来源与结果保存不推出全395业务语义通过，WITHHELD保持 |
| 性能 | 同配置、Java17、Xmx12g及相同GC/JFR，分别记录wall／userCPU／sysCPU／RSS／暂停 | 局部分配、GC heapUsed、committed、RSS及模型上下文不能混算；一组A/B不作未来保证 |

Codec批次30项唯一直接检查和正式守恒已有[实测收据](codec-thin-implementation-delivery-20261025.md)：准备＋执行34.28→18.79分钟，峰值RSS8.577→8.684GB。提速成立，完整降内存目标未达；独立HTML的峰值改善不能替代整链。树副本没有独立优先级证据，仍未改。原文档清理批次未重跑这些检查；后继读取薄改另按§12，不混合两批测试或性能分母。

## 12. 读取与核验薄整改的当前验收

- 旧24项直接检查7个预期RED，新24／24及另12个现有直接消费者／首层配置CLI通过，共36项；业务新增调用0，未运行全仓。
- v2显式step调用由3→1、strict Reader2→1；v1保持，module仍1；独立fresh／漂移、完整coverage和输入来源门仍拒绝。六线程完整材料比对6→1，仅同一对象身份成功可复用，不同对象／失败／null不绕过；public防御复制保持。
- 真实339份入口的完整canonical摘要、provenance及sourceKey相同。真实Adapter读取进程45.570→23.761秒、RSS3.232→2.188GB，不外推整链。
- 首层实际CLI夹具与零任务真实refinement发布分开记录。后者保存、新进程重开、全五payload准确字节、来源、日志1006原答、53采用、395范围及全图／交互守恒，WITHHELD保持。
- **性能路径命中是先决门。** 零任务refinement未调用Adapter／Assembler，其15.62→20.39分钟和9.500→8.951GB不能证明本批优化效果；数据不删、不重跑挑好值，不归咎模型。未解决全局高内存与吞吐，不能把所有验收层合并为“性能通过”。

实物由[本批交付](read-verification-thin-delivery-20261025.md)及其源报告拥有。内部v2 Adapter controls诊断归属变化已明确记录；不放宽接受条件，也不误称所有内部错误code逐字相同。

## 13. 代码先读审计的待补回归

本节是后续待实施的直接验证要求，不是本轮新增通过用例；不改变原70项语义、13层合同、30项失败或25项Backlog的历史分母。审计只读代码及既有测试，未运行测试或Provider。

| 缺口 | 最小正反例与应保留内容 | 现有测试接点 |
|---|---|---|
| 补文参数数目 | 真调用的字符串／字符、全括号、嵌套、多实参；零参数保持零，注释／字符串里的假调用仍忽略，同源准确候选不丢 | OntologyDirectedHydrationTest |
| 恢复来源去重 | 同一方法从相同／不同上游重复到达，来源键保持准确唯一，循环仍终止 | OntologyDirectedHydrationTest |
| 阶段数值顺序及检查范围 | 同guard／同绑定／同上下文的同量2→10允许、10→2拒绝，L/B纯机械检查分别覆盖；互斥guard、异步及缺路径证明不冒称真实覆盖 | OntologyUseRecordValidationP07Test及LOCAL现有夹具 |
| 审定类别衔接 | 新links及独立属性从verify到apply、发布、新进程重开；准确投影支持形状，不支持形状在采用前拒绝，不损失正确兄弟 | OntologyReviewedSupplementTest及现有正式CLI用例 |
| 同型冲突 | 旧P10的A同B、B同C、A异C及条件同型；新二层SAME仍守关闭门，真实relations入边不能只用links夹具代替 | OntologyCatalogConsumerP10Test／OntologyRefinementOverlayTest |
| 来源与范围完整性 | 行摘要／数量合法但角色ref错误；范围成员缺答必须有具名处置，合法历史额外来源不误拒 | OntologyArtifactReader及实际canonical消费者 |
| 正常速度绑定 | 分别捕获第一层和第二层真正启动参数、冻结身份；旧null档位精确读取，不能只测refinement工厂 | 两类ProvidedMaterials／NormalSpeed Provider测试 |
| 性能路径命中 | 正式入口确实命中改动；分别统计读取、物化、校验、发布、重开及RSS，来源漂移反例和业务／原答守恒保持 | ConfiguredRuntime与Reader／Publisher用例 |
| ADD当前形状的引用 | 合法raw／前像／来源包中owners悬空、formula缺量／错类别、跨类别同key歧义；旧／当前形状及矛盾混形；正／反序同批引用有效集合一致，待物化与真错依赖分类不混淆，正确兄弟保留 | OntologyReviewedSupplementTest及Overlay／正式CLI；不能用普通BUILD测试替证 |
| 发布末端局部失败 | 一完整成功＋一已结束NOT_AVAILABLE或CAPTURE_TRUNCATED；正确兄弟发布／新进程重开，失败、捕获状态和启动预算仍可核。成功声明缺raw／摘要漂移仍拒绝，未知终态不算完成 | OntologyBusinessRefinerTest接实际PersistedExecutor及ConfiguredRuntime；仅malformedSibling不够 |
| 可见段与引用段一致 | 原文A＋删除区间＋B，模型看到明确分块；quote及完整contextBefore＋quote＋contextAfter窗口都须同块，含CRLF映射；标记不可引用，不以新补文追认旧答 | MaterialPreparer／投影／Validator／实际请求捕获及Reader |
| 多实体端点迁移 | 同用途两个具体定义、错role、同源多个候选、类型比较错侧；R在有限side内给准确关联，B/P10用同一绑定，不再重新uniqueCurrent；单条未决不删独立关系或C | 待审新合同的Assembler／Wire／Prerequisites／Validator／P10／保存重开；旧v1保持 |
| 现有页面固定对消费 | 两侧PAGE_OPERATION各一具体实体、无backend LOCAL仍能按准确recipe端点消费；旧backend技术对兼容，固定字段不全／错side不能回退替换 | OntologyCatalogConsumerP10Test及GENERAL_LINK装配／正式保存重开；独立于多主体新协议 |

补文重载测试必须断言准确且非空的候选集合；两个零数量相等不能证明重载均保留。缺actualArguments、旧兼容构造的默认空值与真实零参数分开；复用声明已有varArgs，覆盖零尾、展开尾、数组实参与同名固定参数重载，缺argumentAssociations或primitive默认false不误当否定事实。泛型等无可靠索引时不猜。材料、属性与ADD测试必须穿过真正采用／发布消费者，不以封闭根形状代表逐记录typed检查。

合法原文、引用和阶段结构不能替代业务语义审定。调用→SQL精确闭合、完整算法、全部关系卡及395项语义的未证范围继续保持候选／WITHHELD。详见[首轮](../../reviews/evidence-ontology-three-phase-audit-20261025.md)和[第二轮审计](../../reviews/evidence-ontology-three-phase-reaudit-20261025.md)。本轮未运行上述待补测试。
