# T12逐项判定

本页是有限原文审阅结果，参考答案不进入模型。D为程序合同检查，S为实际原答语义核对；两者不互相代替。原答不修改，所有真实结果均未正式准入。

## 70项语义

| ID | 判定 | 实际依据／原因 |
| --- | --- | --- |
| O01 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| O02 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| O03 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| O04 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| O05 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| R06 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| R07 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| R08 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| R09 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A10 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A11 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A12 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A13 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A14 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A15 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| A16 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S17 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S18 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S19 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S20 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S21 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S22 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S23 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S24 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| S25 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| D26 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| D27 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| D28 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| D29 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M30 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M31 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M32 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M33 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M34 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M35 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M36 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| M37 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| U38 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| U39 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| U40 | UNVERIFIED | E114/E116 returned no model answer; procurement pair blocked. This is not an ontology omission or generalization verdict.  |
| F01 | PASS | Head insertion and billNo/not-deleted reread are stated; headId/type handoff is retained. E225:f7；E225:f8 |
| F02 | PARTIAL | Empty/null rows rejection is described, but structured cond_rows_empty only compares size<=0 and omits the explicit null alternative. E225:cond_rows_empty；E225:r_rows_required |
| F03 | PARTIAL | headerId and billNumber->billId mechanism are present; condition is represented by resulting billId, not input billNumber presence. E225:f10；E225:rel_item_depot；E225:cond_linked_bill |
| F04 | PASS | Missing or empty eachAmount defaults to zero. E225:f11；E225:m_each_amount |
| F05 | FAIL | 0-input expression is right, but rule and measure meaning assert payment is stored negative; a negative input disproves that invariant. E225:r_payment_sign；E225:m_each_amount |
| F06 | PARTIAL | Post-detail related-update stage and billId/nonzero debt triggers are stated; the full existence/null branch is not preserved as a closed prerequisite. E225:proc_add_financial_document；E225:a_update_last_debt |
| F07 | PARTIAL | E194 M1 has correct nested debt formula/defaults; E225 m_debt_by_bill expression is ADD(0,discountLastMoney), contradicting its correct sourceExpression text. No pair correction occurred. E194:M1；E225:m_debt_by_bill |
| F08 | PASS | Batch IDs are parsed and each document is processed; nonzero debt gates update. E194:F3；E194:F4；E194:R1 |
| F09 | PASS | Bill-ID lookup and both-nonnull update guard are explicit. E194:F17；E194:F18；E194:R4 |
| F10 | PASS | M2 aggregation states SUM by bill_id then post-query ABS; it does not claim per-row ABS before SUM. Binding consistency remains separately invalid. E194:M2；E194:R5 |
| F11 | PASS | Deleted head/item filters and optional idList IN filtering are described. E194:F16；E194:R5 |
| F12 | PASS | Matching billId then ABS plus initial-zero/no-match behavior is recorded. E194:F17；E194:M2 |
| F13 | PASS | M3/MET1 preserve ordered debt minus financial amount and selective write; no zero floor is added. E194:M3；E194:MET1；E194:F26 |
| F14 | PARTIAL | Separate singleton entry purposes are correct, but joint correspondence/revision was blocked; no cross-package result was produced. E194:A1；E225:a_save_account_items |
| F15 | PASS | Currency and conversion remain unknown, without a fabricated currency. E194:M1；E194:M2；E194:M3 |
| S01 | PASS | Admin bypass returns initial empty map and success200; non-admin invokes statistics. E316:f_admin_branch；E316:r_admin_bypass |
| S02 | PASS | Measure deduplication explicitly retains select-distinct head projection. E316:m_purchase_in |
| S03 | PASS | Active head/detail, nonnull detail join and in/out type constraints are recorded. E316:c_active_document；E316:c_active_detail；E316:c_detail_exists；E316:c_inout_type |
| S04 | PARTIAL | Inclusive Java period checks are explicit; SQL oper_time lower/upper filter is only in quoted SQL, not separately carried into structured query scope. E316:f_range；E316:r_query_scope |
| S05 | PASS | Rule distinguishes true force flag and nonnull creatorArray; false/null do not activate filters. E316:r_query_scope；E316:f_force_filter；E316:f_creator_filter |
| S06 | PASS | Four operTime periods and inclusive isWithinRange comparison are preserved. E316:d_period；E316:f_periods；E316:f_range |
| S07 | PASS | Independent period ifs and same-record membership in several periods are explicitly stated. E316:r_period_inclusion |
| S08 | PARTIAL | Purchase condition/discountLastMoney source are named correctly, but structured SUM operand is literal constant sum, not the amount binding. E316:m_purchase_in |
| S09 | PARTIAL | Return classification/source are correct; structured SUM again uses a literal constant. E316:m_purchase_back |
| S10 | PASS | Net purchase SUBTRACT refers to purchase then return measures in the correct order; invalid base-measure expressions remain separate failures. E316:metric_net_purchase |
| S11 | PASS | Purchase uses discountLastMoney, while retail uses abs(totalPrice); source fields are distinguished. E316:m_purchase_in；E316:m_retail_out |
| S12 | PASS | Price masking is a separate connected output rule and helper behavior is identified. E316:r_price_mask；E316:f_price_limit |
| S13 | PASS_SCOPE_UPDATED | Old gold assumed helper missing; this input contains complete B37 parseHomePriceByLimit. buy/1, retail/2, sale/3 masking is supported, so original UNKNOWN requirement does not apply. E316:input-body/B37；E316:r_price_mask |
| S14 | PASS | Currency/conversion is explicitly unknown; metric unit conflating representation is noted as an additional flaw. E316:u_amount_semantics；E316:m_purchase_in |
| S15 | PASS | Timezone and oper_time precision remain unknown. E316:u_time_context |

## 13层合同

| ID | 判定 | 本次范围和结果 | 直接证据 |
| --- | --- | --- | --- |
| EO-001 冻结任务与容量 | D_PASS_SCOPE_LIMITED | 五单包请求范围冻结；真实计量已纠正；两包对因首轮无有效合同而未组装实发输入，全339／944最大容量未测。 | OntologyTaskPlannerTest; OntologyRequestPresentationTest; OntologyPairCapacityIsolationTest |
| EO-002 静态保真与阅读闭合 | D_PASS_SCOPE_LIMITED | 完整正文、来源、XML依赖与任意前端参数的直接夹具通过；有界导航不证明全仓实现或全部依赖齐全。 | OntologyReadingProjectionIntegrityTest; OntologyDirectedHydrationTest; OntologyProjectionNavigationCompletenessTest |
| EO-003 响应结构 | LIVE_PARTIAL | E194、E225、E316的Schema通过；E114、E116无回答。三份回答后续合同检查失败，不能视为完整结果。 | OntologyResponseContractTest; OntologyFirstRoundAndSchemaContractTest |
| EO-004 任务限定引用与候选映射 | LIVE_FAIL_REJECTED | 原答存在重复ID、悬空规则、错误类别／阶段归属，已拒绝；合法ID的业务错指仍须语义核对。 | OntologyT06ValidationTest; OntologyPriorReferenceMappingTest |
| EO-005 连续原文与引用完整性 | LIVE_PARTIAL_REJECTED | E225仍有错材料／非连续引用，E316有歧义引文；可选locationRef的程序误拒已修正，E225错误由340减至276。旧原答不变。 | OntologyOptionalEvidenceLocationTest; OntologySelectionProjectionTest |
| EO-006 断言证据支持性 | LIVE_FAIL | 负输入变号反例推翻付款必负；欠款表达式、统计求和操作数错误。真实原文存在不等于每条断言引文支持。 | semantic-acceptance.json:F05,F07,S08,S09 |
| EO-007 抗过度泛化与身份边界 | D_PASS_S_UNVERIFIED | 具体候选定义、合并及关系端点的D反例通过；采购三实体未获真实回答，本次不能判断是否继续泛化。 | OntologyT06ValidationTest; semantic-acceptance.json:procurement |
| EO-008 十类本体互相连接 | LIVE_FAIL_REJECTED | 三份回答都有十类顶层键，但类别内部与相互引用仍有错。不能以十类键齐全推导本体正确。 | OntologyT06ValidationTest; semantic-acceptance.json |
| EO-009 量义、表达式与派生性质 | LIVE_FAIL_REJECTED | 表达式元数、直接输入、基础量含义及单位有错误；两采购场景的差额和比例未验证。 | OntologyT07ValidationTest; semantic-acceptance.json:F05,F07,S08,S09 |
| EO-010 逐位置、条件路径与阶段 | LIVE_FAIL_REJECTED | 三份回答均有阶段／位置／条件合同错误；完整性自报与staticGaps矛盾仍被诊断。有界导航不是通用CFG。 | OntologyT07ValidationTest |
| EO-011 跨轮对应与修订 | D_PASS_S_UNVERIFIED | 两包对BLOCKED_BY_FIRST_ROUND、0次联合模型调用；跨轮对应／修订仅由直接夹具验证。 | OntologyPairDiscoveryContractTest; OntologyConsolidationRevisionTest; OntologyTransitiveConflictTest |
| EO-012 失败保存与判定守恒 | D_PASS_WITH_DIAGNOSTIC_GAP | 三份原答及失败结局保持；无自动修复。两项早期Provider失败只保留4096字节前缀，根因未核实；后续诊断留存已修正，不补造历史尾部。 | OntologyRawCaptureTest; OntologyExecutionIntegrityTest; OntologyConfiguredProviderCaptureTest |
| EO-013 同结构确定性展示 | D_PASS_LIVE_EMPTY_CATALOG | 同结构展示夹具通过；修复flush后四个真实查询返回3373／1455／275／538字节、零Provider。目录0定义／7隔离失败，三图为空，未准入错误原答。 | OntologyT10CanonicalStoreContractTest; artifact-query-verification.json |

## 30项历史失败回归

| ID | 判定 | 本次范围和结果 | 直接证据 |
| --- | --- | --- | --- |
| EO-101 原实验／V3：入模与遗漏 | D_PASS_S_UNVERIFIED | 仅定向恢复同源正文，不整加381项；当前采购无回答，不判断本体遗漏。 | OntologyDirectedHydrationTest |
| EO-102 原实验：无效原答 | D_PASS | 原答在parse前捕获；非法JSON、缺字段与额外键被拒绝，无修复副本替代。 | OntologyRawCaptureTest; OntologyResponseContractTest |
| EO-103 V3／V4：跨轮错类别／裸ID | D_PASS_S_UNVERIFIED | 任务／类别／ID联合身份、左右端点与别名闭合通过；真实联合未运行。 | OntologyPriorReferenceMappingTest |
| EO-104 V3／V4财务：LEFT JOIN | LIVE_PASS_SCOPE_LIMITED | E194保存bill_id过滤与有效头／明细条件；未肯定本路径允许无明细。F/S只评该有限查询。 | semantic-acceptance.json:F11 |
| EO-105 V3／V4财务：业务名与符号 | LIVE_FAIL | 0−eachAmount被错误解释为保存必负；人工反例输入−100输出+100。其他业务字段翻译未全验。 | semantic-acceptance.json:F05 |
| EO-106 V3／V4统计：粒度与去重 | LIVE_PASS | E316基础量明确保留DISTINCT头投影与去重，避免按明细放大。 | semantic-acceptance.json:S02 |
| EO-107 V3／V4统计：边界／后处理 | SCOPE_UPDATED_PARTIAL | 本次已补完整日期与priceLimit helper；S13在新范围通过，不能沿用旧缺正文的UNKNOWN预期；SQL时间范围仍不完整。 | semantic-acceptance.json:S04,S06,S13 |
| EO-108 V3统计：空值与布尔 | LIVE_PARTIAL | forceFlag必须true已识别；金额空值静态行为与查询／求和绑定尚未完整识别，不能全归运行未知。 | semantic-acceptance.json:S05; S08,S09 |
| EO-109 V4：跨记录矛盾 | D_PASS_S_UNVERIFIED | 比较指标存在与顺序可确定检查通过；并未实现任意自由文本跨记录矛盾证明器。当前采购旧矛盾未复测。 | OntologyT07ValidationTest |
| EO-110 V4：状态回归 | S_UNVERIFIED | E114/E116无回答，空batch→审核及其余状态分支本次未验证。 | semantic-acceptance.json:procurement |
| EO-111 V4：建模合同与合法错配 | D_PASS_S_UNVERIFIED | decision／kind／候选映射反例通过；采购合法ID错指的业务语义未复测。 | OntologyT06ValidationTest |
| EO-112 V5：联合容量失败 | D_PASS_S_UNVERIFIED | 容量失败局部保存且不自动修复已测；真实两联合为前置阻断，不能声称本次输入挤占输出或窗口不足。 | OntologyPairCapacityIsolationTest; OntologyPairDiscoveryContractTest |
| EO-113 V5：正确长度仍错误量 | D_PASS_LIVE_FAIL | 有序操作数D检查通过；E225合法量引用仍组成错误欠款ADD，业务含义须另验。历史MET5本次未入模。 | OntologyT07ValidationTest; semantic-acceptance.json:F07 |
| EO-114 V5：分支表合同不足 | D_PASS_S_UNVERIFIED | 条件、分支、阶段的强制结构已测；不声称完整采购状态表已真实通过。 | OntologyT07ValidationTest |
| EO-115 V6：用途编号合同冲突 | D_PASS | 程序统一短ref和用途命名，跨轮使用typed aliases；旧E116实验编号不是生产双合同。 | OntologyReadingProjectionIntegrityTest; OntologyPriorReferenceMappingTest |
| EO-116 V6／V7：当前量当累计 | S_UNVERIFIED | 当前量与累计办理量的采购案例未获回答；通用表达式绑定夹具不能代替量义验收。 | semantic-acceptance.json:procurement |
| EO-117 V6／V7：引文／自由绑定 | D_PASS_LIVE_FAIL | 连续引文与显式绑定D检查通过；E225原答仍出现不连续／错材料引用并被拒绝。 | OntologyOptionalEvidenceLocationTest; OntologyT07ValidationTest |
| EO-118 V7：覆盖不证明具体性 | D_PASS_S_UNVERIFIED | 程序不再以用途全覆盖自动认可具体实体；采购11用途泛化的历史S案例本次未验证。 | OntologyT06ValidationTest |
| EO-119 V8：具体实体与类型链正例 | S_UNVERIFIED | 三个采购实体及两引用关系本次无回答，未验证。不能引用V8历史正例冒充本次成功。 | semantic-acceptance.json:O01,R06,R07 |
| EO-120 V8：映射覆盖仍有错引／元数 | D_PASS_LIVE_FAIL | 元数与引文反例通过；实际E225/E316仍有引文和公式错误，已隔离。历史C002/C005本次未复测。 | OntologyT06ValidationTest; OntologyT07ValidationTest |
| EO-121 V9：绑定与计算／比较分开 | D_PASS_S_UNVERIFIED | 计算／比较、输入／输出及操作数顺序夹具通过；采购订金表达式本次未验证。 | OntologyT07ValidationTest |
| EO-122 V9：直接依赖与最终值缺失 | S_UNVERIFIED | 税分支上游依赖与后续置零／转欠款没有真实采购结果，不能声称已完整识别。 | semantic-acceptance.json:procurement |
| EO-123 V10：失败trace合同 | D_PASS_LIVE_FAIL | 显式输入／步骤／目录分类被检查；真实三回答均有阶段归属或引用错误，未接受“记录齐全即正确”。 | OntologyT07ValidationTest |
| EO-124 V10：方向与静态／运行混淆 | D_PASS_S_UNVERIFIED | 条件偏序、LOOP／ASYNC边界和staticGaps/runtimeUnknowns分别检查；采购最终取值语义仍未验证。 | OntologyT07ValidationTest |
| EO-125 V11：90位置正例与边界 | D_PASS_S_UNVERIFIED | 导航保留完整实现与数值候选，未声称覆盖所有源码；历史90位置采购全链语义本次未验证。 | OntologyValueNavigationContractTest; OntologyProjectionNavigationCompletenessTest |
| EO-126 V11：五引用错的两根因 | D_PASS | 未登记量、错类别位置及总结集合不一致的同类反例被拒绝；没有猜造ID修改原答。 | OntologyT06ValidationTest; OntologySelectionProjectionTest |
| EO-127 V11：无环的假前置 | D_PASS_S_UNVERIFIED | 仅同guard/context的SEQUENCE进DAG，替代分支与异步完成不做先后证明；无环的假业务前置仍需S核对。 | OntologyT07ValidationTest |
| EO-128 V11：局部／表单阶段混写 | D_PASS_S_UNVERIFIED | 局部与表单绑定允许同表达式但保持独立身份；历史后续表单置零是否污染局部值的S案例未复测。 | OntologyT07ValidationTest |
| EO-129 V11：旧断言证据退化 | D_PASS_LIVE_FAIL | 错材料／歧义／非连续引文D检查通过，当前E225仍失败；历史入库引用订单的C002/C005支持性无新结果。 | OntologyOptionalEvidenceLocationTest; semantic-acceptance.json |
| EO-130 V3—V11：修订、保留与展示 | D_PASS_S_UNVERIFIED | 撤销、依赖闭包、显式合并、冲突隔离和展示通过夹具；真实联合修订未执行，正式未准入错误原答。 | OntologyConsolidationRevisionTest; OntologyTransitiveConflictTest; OntologyT10CanonicalStoreContractTest |

测试类位置：`src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/`，Provider／CLI／artifact相关类在其对应包。最终直接测试数、真实查询及运行时间见[主报告](../verification-20261016.md)。

判定说明：`D_PASS_S_UNVERIFIED`不表示历史业务案例已修复；`LIVE_FAIL_REJECTED`表示模型回答有错且程序已阻止入库；`SCOPE_UPDATED`表示本次证据包含旧实验缺少的正文。
