# Pro登录Provider的Schema故障定位

结论：**本地生成与发送的两个Schema形状问题已修复，真实采购4次调用均取得完整回答。** 原来的无回答／max_output_tokens阻断没有复现；服务内部为什么用此错误名仍不可见，不臆测其token预算、编译状态或模型能力。当前采购回答引用和计算解释未通过合同，是另一层问题，见[正式验证](formal-implementation-verification-20261019.md)。

## 1. 固定账户、范围与证据

全部实际探测使用已登录ChatGPT Pro、gpt-5.6-luna／low、同一providedMaterials Provider及codex-fast；无API key、API fallback或更强模型替代。请求Fast，但没有有效服务档位回执，不声称确认1.5倍速度。中性探测不含业务源码和正向业务答案，不进入本体结果或后续真实业务前置。

本次追加定位30次Provider调用为22成功／8失败；之前8次原始诊断及2次第一门探测另存，共10次，不与当前30重复计算。最初2次沙箱本地初始化被权限阻断，未到Provider，不算模型调用。开发CLI调用另外计数。旧业务4失败与新业务4完整回答分别保留，不改写终态。

当前批次实物根为 `.workspace/ontology-use-implementation-20261018/schema-trigger-diagnosis-20261019/`。30次准确收据由 `provider-gates-after-grouping.json` 汇总；早期26阶段的final-diagnosis-report.json保持当时范围，不再当作当前终态。

## 2. LOCAL的因果对照和修正

| 同一Pro／Luna-low下单关键字对照 | 带uniqueItems:true | 仅删除该关键字 |
| --- | --- | --- |
| 极小数组Schema | 167B，无回答max_output_tokens | 148B，成功 |
| scope Schema | 720B，同样失败 | 701B，成功 |
| 完整实际LOCAL | 39068B，同样失败 | 39049B，成功 |

根因在本模块合同生成和出站预检：scopeAssessment添加了该关键字，SCHEMA_KEYWORDS又允许发送。普通JSON Schema支持它不代表这个实际Pro通道接受；不能把失败解释成采购源码过大，因为极小无源码请求也复现。

OntologyUseWireContract不再生成／放行uniqueItems；OntologyUseResponse共享fromParsed在Schema校验后，用集合拒绝readUseRefs重复，parse和reopen均适用。不静默去重，不改字段、版本或不重复的要求，不增加识别轮数。

同正式生成器的LOCAL、SOURCE_SELECTION R、GENERAL_LINK R及C均已实际发送成功。它们不是手工替换生产Schema的测试。

## 3. B的重复修订分支与等价表示

完整B97282B原先仍失败，组成部分或删去一大部分可成功。仅缩短定义名、仅合并REPORT_ONLY／WITHDRAW_RECORD均不能修复，未迁入生产。字符串15000／15001、声明属性1000／1001边界猜测也被成功对照排除，不据此编造服务内部上限。

最终只改变Schema表示：以除targetPriorRef外**完整相同**的公共分支分组，65分支成为13组；组内targetPriorRef是原精确 `{taskRef,category,path}` 对象的并集。不拆开字段做笛卡尔积，保留action、replacement完整类型、owner及实体只可REPORT_ONLY的限制。拥有者不同的分支不能合组。

依据为有限构造的分配律：`(common AND targetA) OR (common AND targetB)` 等于 `common AND (targetA OR targetB)`。候选75798B实发成功，正式生成器实际产物75554B也成功，完整中性可见输入76854B、回答903B、6.691秒。准确实物为 `29-generated-grouped-binding/live/report.json`。

12组1562有限实例旧新判定一致；对应独立分配依据和原分支分解另存。它不是全业务语义证明，未删除约束、改任意字符串、放宽引用或注入答案。当前C/B修订分支测试解引用共享Schema而非假设永远是内联树；错误测试夹具及其原失败保留。

## 4. 原not形状及已证伪方案

原Schema中never()用not:{}表达无候选路径。极小anyOf对照133B成功；含not反例126B明确400：`not is not permitted when strict is true`。有限生成器已移除不能选择的分支，保留空数组／UNKNOWN／UNRESOLVED；不开放任意引用。官方结构化输出列出不支持not，参见[官方说明](https://developers.openai.com/api/docs/guides/structured-outputs)。

原8诊断还包括原LOCAL146496B配1340B无源码文字、仅oneOf改anyOf、共享枚举、移不可达定义等；这些单独修改都未解决。随后仅压表示并移not的39068B LOCAL在40693B完整中性请求下仍失败。因此“去not或压Schema已经足够”是被证伪的阶段结论，不再作为当前操作步骤。

maxOutputBytes是收到回答后的本地文件字节门，没有设置服务端max_output_tokens。3—4秒的失败不是300秒超时；CLI tokens used0不是服务端真实用量证明。[官方推理说明](https://developers.openai.com/api/docs/guides/reasoning)不能反推这个Pro通道的实际预算。

## 5. 实际采购闭环与边界

修复并补齐SQL后，新核心4个请求完整可见输入为419325／515628／516690／422085B，Schema为39953／42760／42674／43915B。四次均取得完整原答，实际input／Schema／presented prompt与冻结字节一致。见 `core-provider-byte-audit-v1.json` 及 `purchase-core-v1/`。

三个CURRENT分别具体识别，但4份合同均未完整通过；引用上下文错误、错source、条件缺证据、聚合结构UNKNOWN及空状态解释不能用发送修复掩盖。两R两B按依赖阻断，没有自动追加业务修复或扩样。

提示只写“必要消歧上下文”，没有解释现有紧邻检查，是实际出站说明缺口。现已明确：quote原样复制且保留缩进换行，context位于引文外并紧邻，唯一引文可双空；45项请求／P06／实际CLI捕获检查通过。说明修正不能证明旧原答已通过，也不能修复错source或虚构引文。未以新提示重跑业务。

无客户构建、JDT／前端／SQL重扫、运行时日志需求或API路线切换。Schema运输恢复、完整本体识别和全量运行分别验收；当前只完成第一个，后两者没有因此自动通过。
