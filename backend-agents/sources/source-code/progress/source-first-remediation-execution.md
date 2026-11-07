# Progress: 原文优先本体识别整改执行

- Status: IN_PROGRESS
- Owner: root GPT-6 Sol/xhigh（方向、调试、审阅）；Terra/xhigh实现；Luna/xhigh测试；业务绑定gpt-5.6-luna/high
- Plan: docs/plans/evidence-ontology-source-first-remediation.md，R0—R7。R8全339＋944真实识别独立，未授权自动启动。
- Checkout: codex/technical-analysis-cli-vue-deps，已有大量无关改动，禁止reset/clean/commit/push。仅本source-code模块及私有.workspace；不改其他模块／前端／公共Agent／八步骤。
- 私有根：.workspace/source-first-remediation-20261017/；当前response-v5，历史response-v4。所有源代码只读冻结材料；不JDT／采集／客户构建／业务数据。

## 持续授权与下一动作

用户明确授权本模块Terra／Luna开发调用，批准v5详细设计与薄实现，并补充“如果发现不是llm能力问题，就不需要再咨询我的意见。我一律批准”。已定位证据、合同或程序缺陷直接修正并做必要同范围验证，不再重复问。纯模型能力、换模型或改验收目标需讨论；不得把普通漏读编造成设计根因无限重试。

**R2最终51Python＋8Java有限通过；v5首份完整E116失败（293.053s/190451B原答/1111传播诊断），a1因max_output_tokens输出不完整，在CLI1次自动重采样后手动停止（828.780s）。events已恢复未完成消息249561B/244111字符，停在关系cardinality.basisFactIndices枚举至38969；无完整回答，不认定输入超窗。** 原答和旧run不可覆盖；a1分类见business/E116-r1-v5-a1/execution-failure-classification.json。框架2个v5请求/1完整答；加历史共8上层请求/6完整答/0pair/0准入；CLI底层采样另记。

真实R1缺陷：technicalGaps120348B含完整候选调用目录、100条无scope的退役VALUE_NAVIGATION_UNSUPPORTED_LANGUAGE。已写source-first-index-projection-correction.md，当前只写薄私有project_packet，不改旧输入/设计/raw；完整源码、用途、页面、连接、状态均相等。Luna37在模型启动前本机sandbox初始化失败；37a测试编写274.505秒完成，最终7项行为RED；Terra38实现247.389秒完成。根复核发现旧两字段表被漏接，保留旧件，仅恢复夹具真实格式先见1项RED，再对既有decoder补已知ordinal前缀；最终7/7 GREEN0.173秒。真实59组调用已投影、100空范围告警移出、0异常；全339已实际量测，最大696887 B，源码/用途/提示/Schema保持。

官方provider重试配置已读，但真实本机debug prompt-input明确拒绝覆盖reserved builtin openai；debug models --bundled不加载完整配置，不能凭exit0宣称生效。尚无同Provider可验证的关闭有限重采样/输出上限参数，勿猜flag或切自定义Provider。先完成独立工程修正；不扩E114/pair/R4/R6，不假造成功业务前置。用户非模型问题一律批准，所需有限工程修正/验证不再询问。

所有Codex调用仅已登录ChatGPT，剥离API环境变量。开发Luna/xhigh测试、Terra/xhigh实现，业务固定gpt-5.6-luna/high。无API回退，不创建app新任务或collaboration子agent。原答不可修补，测试仅本次直接覆盖，重验证串行。

## 当前进度与剩余时间

R0—R7共8步，**R0/R1/R2/R5共4步有限完成；R3/R4/R6/R7共4步未完成**。R8单独。R1测试/实现/容量约20—40分钟；R3方向门尚不确定，通过后采购另20—40分钟；R4另30—60分钟；R6样本通过后2—4小时；R7新投影容量10—20分钟、正式对照30—60分钟且完整包对需合法双首轮。不得以估算承诺模型必通过。

## 当前冻结代码与检查（实际日志）

- adapter_v5.py SHA 5daa6bb56fd7ccd1ef81647682b213e5764e3a97e681ebf0e1f49c99439ccd23；validationPolicyDigest见final-r2-gate-report.json。
- r2-final-python-tests.json：4项继承边界14.149s；11项继承检查22.716s；24项核心20.664s；12项包对22.272s，均exit0，同一最终代码，串行。共51，不是一份51项日志。
- Java私有复制OntologyResponse：8/8 GREEN785ms（先现有正式类4PASS/4FAIL974ms）；测试、6份中性fixture和正式source hash未改。私有源16fc6a922e18eb88513cbd03880933ab9a344aecfaedc34d43f0b9aa9e93008c；正式类5921c8787448ab729a4852ea7329a0d80ba0535982164e2c8fe86775bd7a48fe。
- frozen v5设计SHA f957487f4a317c73bed9c2e0ea3e696872512b40527f3091bd62172a88eda376；v4设计481329294e7d379cb7eb76da63287c197c633cded381d1fbd44f668e7c863de8；v4adapter eac059c50430408631608cf1a5eea1fd740aedfe0e961a3d0fea6d87f58ad9a8；旧adapter14267d76a097be6fd7070d73033221a7b521f36ab342116dd98a70fe01041a07，均保持。
- 历史开发调用28—36全完成；新增37启动前沙箱失败、37a和38完成，当前实际开发完成38次，启动尝试39次。新增index-v1 E116已终结失败598.559秒，业务总上层9／完整6（其中v5上层3／完整1），0pair。call30核心初版24PASS但漏完整AJV等被根复核发现；call35恢复后夹具问题分开保存。所有原答／失败日志／旧锁不覆盖。
- 70语义／13层／30回归按原目的冻结在response-v5/acceptance-report-pending.json，仅验收、禁止入模。未删失败标准；当前新业务未评。

## 已定位整改与有限调试裁定

Ruling: 现有Luna中性夹具的两个类型、五个退役关系字段、嵌套关系选择范围及AJV访问路径作最小调试修正；原件／锁／精确diff保留，断言目的不放宽。不新增测试行为或改业务原答。若判断错，只影响夹具，实际Schema／原文／业务响应不变。
Ruling: 合法修订被误拒绝的字典／tuple参数错传，根据Luna行为测试10/11PASS＋1RED作一参数调试；另恢复4处已有v4约束（有依据声称的factIndices、EXCLUDED/UNRESOLVED角色、prior valueSummary quantityRef、validation layer行形状），均先见RED再修正。无新分析框架／模型职责／Schema／提示；策略身份随校验修正变更。若判断错，直接正反例在业务前阻断。

旧v4完整AJV、原句／context、引用、量输入／摘要／出口、条件／阶段／顺序、process阶段、typed unknown/conflict、修订／对应继续保留。GENERAL先前对象不能算本轮具体对象；所有嵌套来源关系由整条readingItemResults拥有，普通全局记录沿旧操作约束。完整effective依赖图／REDIRECT/QUARANTINE及正式source-map span／store／admission仍R6，不以空动作或合法引用宣称语义正确。

## 真实容量与待执行E116

- final-r2-gate-report.json绑定最终代码／Schema／提示／请求／51＋8测试；prepared-final-01和presentation-final-01冻结5样本。
- E116完整输入737307 B（0.737307 MB），UTF16入口675466字符；材料687845 B，三提示4282 B，Schema44963 B，呈现开销217 B；完整源码355930 B、54阅读项。与v4-a1源／wire／logical输入逐字节相同，不把Schema变化称源码压缩收益。
- 全339实际Java presenter测量：最大737307、中位75966、p95 nearest-rank191406、最小49507 B，0已知字符／配置字节超限。r7-final-byte-verification.json用最终代码重新生成339Schema／提示，逐项与上述实测相等；source-map只是旧私有辅助原件，不冒充正式v5产物。
- 944包对按实际Planner逐项复核：common>=10或任一边>=1/20，specific为共有STATEMENT或两边specific METHOD且频率<=20，排除项／成员／源并集均闭合。初次根审计误把STATEMENT也要求进specificMethodIds，已按真实Planner纠正，未改筛选器或清单。新legal双首轮数0，完整pair实际max未知；源码并集max449661 B不是完整上下文。
- 已知Process入口1,048,576 UTF16字符，冻结input10,000,000 B/output1,000,000 B；不虚构模型MB窗口。实际Java StructuredModelRequest+CanonicalJsonCodec权威，私有build_request只近似。

## v5核心合同与保留历史

input-v2不变；response/profile/outcome/catalog/source-map/admission目标v5、prompt source-first-v4、projection-v2。15根字段、真实reading键拥有四角色观察／6决定／11字段具体定义，SOURCE_SELECTION拥有显式方向sourceLinks，事实5字段只一次、真实数字位置；程序生成JSONPointer身份及9字段投影，raw不改。ObjectRef显式本轮观察或真实prior，不按名字合并。完整真实双首轮及各4字段validation，目录5字段，valueSummaries按quantityRef；内部视图／evidenceSelections非模型独立记录。私有配置v7形状及公共v7/v11/v5不改；实际正式v7writer未迁移，临时实验receipt不是该DTO。

v5第一份原答和a1原件均保留；a1说明仅description/指令不变结构，实际744871B/54项/355930B正文，全部339a1也已实测完成（最大744871B）。下一变体不得沿用原run或冻结hash。当前容量/失败状态见verification及R7-v5-a1-all339-capacity-report.json。旧v3/v4原答和设计hash保持。

原v4私有50Python＋6Java、旧Provider4新＋8原测试、原Hydrator两个精确修复均留作历史／R6迁移依据，不代替v5或正式通过。只迁移已验证的Mapper无正文但精确SQL绑定恢复、无owner候选留gap两修正；不新造解析器。XML visited警告不证明真实环。51参数连接／18XML依赖等保真已验，未确认调用保留。

## 当前文档与待办

详细合同source-first-response-v5-design.md冻结；当前事实source-first-verification-20261017.md；计划source-first-remediation、supplement/input/main/backlog同步当前版本。Backlog仍17有限关闭／8开放12/15/16/17/18/21/22/23，模型成功／正式迁移前不追加关闭。9文档139链接/4JSON＋5旧hash审阅曾通过；最后更新后需再做相关doclinks/JSON/空白审阅（包括真正的模块README）。

下一步：index-v1-E116-gate.json已冻结，run-authorized-v5-index-E116.py已执行失败598.559秒；原答文件不存在，events恢复未完成消息255654B，28facts但basisFactIndices枚举到38996。CLI宣布重采样1次，实际发送数未知；护栏停止准确PID。禁止重复调用。源码/54项/Schema/提示/校验不变，仅诊断投影；输入696887 B。原答先保存，严格解析/程序/语义分开验收。输出截断或900秒时failfast停止准确进程，不假装已关闭CLI内部有限重采样。不重复运行旧launcher，不能因模型普通误读无止境改工程。已定位工程修正有限完成；非完整输出仍卡同一basisFactIndices，未认定纯能力或输入超窗。已用async问题请求一次GPT-6.1 Sol/high同输入对照及通过后剩余样本的模型选择；未回复不依赖执行，不换模型，不扩样或新Luna调用。用户要求持续执行，勿以状态回复收尾。
