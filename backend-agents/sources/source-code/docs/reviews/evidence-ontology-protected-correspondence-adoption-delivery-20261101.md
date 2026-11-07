# 准确来源与受保护显示采用：有限交付回执

## 结论与边界

H0—H5本次有限实施已完成：真实财务原提案经来源桥和前像核验，形成1组限定动作显示归组；三个库存用途共用1份父范围核对，但3项父范围及3项旧关系对应仍未采用。不是七项全部解决，不是全域业务语义通过。新模型调用0、395派发0、重签SEAL 0；没有手写新SAME答案或按名称合并。

正式run：`analysis-run:002a680aeffb0a12fbd7b89993edf0ef3be8c845068e7c989c5db1f7412c7600`。实际使用recipe-v6、producer-v16、私有config-v23、子回执`ontology-semantic-correspondence-resolution-v2`，同一原五文件集合。旧v1采用拒绝门、v15配方和历史严格读取保持。

## 真实H0正例如何闭合

已有Luna原答对finance-round2提出`SAME_REFERENCE_OBSERVATION`，准确指向`run4/l91`。不是本轮新增模型决定。程序核对原归档`build-b-d569-packed-v1`请求及回答：记录`/links/2`的originalKey=l5、existingRef与既有候选一致，保留原规范化l3→显示l91的登记对应；原请求source s1的整段方法SHA为`4012f0e5f71279d7906d6723ef30e5c91bd906dc1c5a21c6a27c4f6085815b9c`。其源映射路径AccountItemService.java、UTF16起点4005/长度3463，与当前proof-001完全一致；`updateLastDebtByBillId(debt, accountItem.getBillId())`见证在该正文只出现一次。

来源资格由Importer私有构造的验证上下文传递；调用方不能以JSON写qualified=true取得资格。归档成员必须唯一匹配签名清单，并经已有root、摘要、大小、无符号链接与来源核验。旧审阅输入仍限1MiB；内部精确原请求/原答各限1MiB，登记私有source-map最多32MiB（实际23,128,830字节），没有任意路径读取或新解析框架。

在来源桥之外，仍核对当前/旧关系的已绑定端点、旧记录前像及已识别的写操作。只接受原提案所指的限定操作；不要求新旧整段条件文字全等，也不把同一源码、名字或字段直接当成同一业务。

## 采用改变了什么

- 新显示组成员为当前`current:1524d67e5ac94138efec5ccf2542338de27e12fee5dfbe720dc0db0ae57460f0`与旧l91，主成员是四修复中的财务关系；限定THIS_TARGET_ONLY/SCOPED_OPERATION。
- 全景显示边178→177，关系目录显示195→194。canonical关系195条一条未删；仍可从显示组进入两个原记录。原l90引用关系与该欠款写回动作分别保留。
- 新主回执为SAME/applied=true；新采用回执为APPLIED_VIEW_ONLY。原采用计划5 APPLY/7 DEFER保持，原NOT_ADOPTED、CONTRACT_INVALID和WITHHELD不升级。页面明确标注“当前显示归组”与“原计划历史状态”。
- 原条件按操作展开：当前动作`dh不为空且debt不等于零`；旧记录分别保存引用成立、原查询筛选、结果执行条件和值变换。未把欠款列表筛选和付款金额负号拼成当前动作的必经前提。
- 三库存原答未审读后来补齐的候选，因此不是来源全部丢失，也没有新的可采用同一决定。当前查询的material_id/depot_id/another_depot_id及旧保存引用分别保留；仓库必填/两仓不同不并入查询筛选。
- 父核对复用键包含准确父引用、已接受的表示对应和同源查询单位的文件SHA/起点/正文SHA；三个用途回指同一核对。仍未证明当前查询父范围与旧“调拨出库”类型相等，不强行合并两种业务范围。

## 修改与验证

7个既有生产Java：OntologyBusinessViewImport、OntologyRelationSemanticCompletion、OntologyCatalogPublisher、OntologyCatalogRenderer、OntologyArtifactReader、OntologyConfiguredRuntime、AtomicCanonicalPublicationEngine；另改原business-view-v6.html与2个既有测试。新增一个内部不可外部签发的验证载体，未新增顶层生产类、CLI、Provider、提示词或模型响应合同。

直接检查：53/53通过，涉及4个既有测试接点；不跑全仓套件。先观察旧实现缺少资格方法的RED，再实现GREEN；新负例包括错任务/记录/指针、existingRef、物理位置/路径、摘要、重复源及重复引文、端点冲突。定向编译与正式导出脚本语法检查通过。有限归档转换之外不承诺支持任意历史链，歧义或不支持形状局部保留。

19项守恒全部通过：effectiveCatalog.objects/relations/records逐值且顺序相同，分别78/195/1578；memberEvidence、aliases、dispositions、issues、旧semanticRelationCompletion、来源basis/scope/handoff及原5/7相等。605属性/146维度、23条增量/36见证随同一目录及出处保持，未重新判为全部正确。

正式五文件安装后，独立新进程重新验证签名handoff、原审阅输入、原归档材料和recipe，重新生成HTML。交付HTML逐字节等于该artifact stdout，4,923,436字节，SHA256 `84ee757fbd9cdd6a4aeb6a0944ea722da991f9726cb11ab4cf2637eebf72f5f7`；没有导出后改图或拼接旧HTML。

| 操作 | 耗时 | 峰值RSS |
| --- | ---: | ---: |
| 有效准备 | 2.054秒 | 154,836,992 B |
| 执行/发布 | 15.974秒 | 2,012,246,016 B |
| 独立重开/HTML | 42.684秒 | 2,257,993,728 B |

均使用/usr/bin/time测量。没有据此关闭整体性能义务，亦未测出逐方法旧链恢复次数。CLI共4次物理启动：1次相对计划路径被Arguments.parse拒绝（1.553秒，未生成run），随后3次有效准备/执行/独立读取。该命令参数错误已用只读反射预检定位、保留原失败，不把它藏在“三次通过”内；比原三次调用目标多一次轻量失败，这是明确偏差。

## 实际点击与仍存问题

18项界面核验中17项通过、1项既有密集SVG鼠标命中问题复现：财务全范围点击欠款标签曾打开供应商卡，缩小为动作后一次鼠标点击未开卡；准确图元素Enter、关系目录鼠标点击均打开正确字段与受保护归组。没有冒充所有图鼠标操作都通过。既有backlog保留，不扩大为布局重写。

已实际确认：财务billId→id与新旧条件分开、三个当前库存关系目录鼠标可点并显示各自字段及查询范围、旧调出/调入仓库各有正确字段与不同保存约束、采购订单鼠标展开属性与商品行、六业务导航/六类箭头筛选保持。原有属性观察重复、库存两种父范围可能的重复、全图密集命中和全面语义审阅仍开放。

## 实物

工作区：`.workspace/ontology-protected-correspondence-adoption-implementation-20261101/`。

- h0/qualification.json：原件签名与正例核查；direct/actual-qualification.json为功能诊断，不能替代正式认证。初次公有投影缺私有memberEvidence造成的诊断空对应已区分，不拿公开卡片代替认证输入。
- direct/final-targeted-tests.log、source-scope-verification.json、current-scope.diff：最新直接检查、1164文件基线与10个实际源码/资源/测试差异。
- formal-results：完整命令/失败/测量/JFR/stdout；conservation.json为19项正式前后对照。旧原答与签名归档保持原位置。
- delivery/业务本体全景-受保护对应与条件分面-20261101.html、财务条件分面核验.png、ui-checks.json：实际交付和点击证据。

工程闭环完成不等于六个剩余位置已语义解决。下一步若要处理库存旧类型与查询/保存同一性，需要真正支持其范围对应的现有决定或另行批准审阅；当前零调用范围不造新答案。
