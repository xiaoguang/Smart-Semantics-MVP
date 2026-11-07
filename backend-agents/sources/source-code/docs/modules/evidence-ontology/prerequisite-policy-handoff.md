# 旧结果与新输出合同的策略交接

## 目的与已证实问题

新运行可以增加新的输出Schema，同时继续读取已有LOCAL、关系和计算结果。
旧结果的receipt绑定的是其发布时的完整policy registry引用；新增合法条目仍会改变
registry身份。因此，“新registry保留了所有旧条目”不等于“可以用新registry核验旧receipt”。

实际零模型准备记录`affected-capacity-audit-run2.log`已在
`resolveScopedPrerequisites → OntologyCheckpointReader.reopenUses`触发
`ARTIFACT_POLICY_MISMATCH`。Atomic校验拒绝不同registry是正确行为；缺陷是调用方没有
把旧结果原本绑定的策略交给Reader。这不是缺源码或模型能力问题。最初的同策略中性样例
不能证明这一迁移情形已经贯通。

## 输入、处理与输出

输入是当前输出registry、当前运行已明确指定的准确前置module references，以及这些
前置的真实保存请求、冻结配置、输出和来源身份。完整reference包括address、root、receipt
ID和receipt摘要。不能只按run ID、名称、Schema或任意文件路径选择策略。

程序沿已认证的前置列表建立有限读取绑定：

- 从内容寻址的旧frozen配置及真实请求／输出核对准确checkpoint、来源、manifest和范围。
- 按旧frozen指定位置读取registry，并比较其完整ID及SHA与旧output controls。
  有既存、已绑定的策略snapshot时复用现有loader；不能假设所有use配置都有refinement专用snapshot。
- 仅递归必要的真实前置引用，拒绝环、歧义及同一reference的冲突绑定。
- 使用既有`CanonicalModuleArtifactStore`接口作有限路由：已绑定的旧reference交给相应
  旧registry的现有store核验；新安装及policy解析仍使用当前store。没有“失败后试其它策略”。

输出是本次运行内部的准确读取绑定。它不含另一份业务材料，不成为模型输入，也不是
可以序列化后自称已核的授权标记。模型不参与此过程，业务调用数为0。

## 实际消费者与独立重开

同一绑定必须沿实际路径传递，不能只修CLI准备入口：

1. start及execute的前置准备使用它读取旧LOCAL／CATALOG。
2. Executor重新核验前置时使用同一准确来源，Publisher的输入Reader递归时也要保留。
3. 当前输出仍用当前registry安装，原有Atomic receipt、来源及payload检查不变。
4. 新进程artifact／HTML读取重新从保存请求和frozen引用建立绑定，不能依赖start进程缓存。
5. 新受保护采用结果还须绑定其准确父结果、提案及必要前置；这一读取能力不能替代
   private started／outcome／raw或物理源码证明。

旧registry缺失、内容漂移、错误来源／范围或未绑定的旧reference必须明确拒绝；不能
改旧配置摘要、扩大全局允许表或用当前registry重新签发旧结果。

## 薄验证与当前成熟度

当前状态：限定准确引用的运行时路由已接入准备、执行和配置化artifact读取。真实保存材料的
66项零模型准备已通过原策略重开：1项关系请求已准备、35项仍被当前Provider字符门拒绝，
30项业务绑定的已存关系前置没有有效关系。准备耗时746932ms，总耗时833504ms；请求、
逐项原因和计量保存在本轮私有`affected-capacity-readiness.json`。这证明实际旧材料读取路径
已可用，不代表全部正式发布／重开路径或66项业务识别已通过。中性CLI迁移、历史策略漂移
反例及NativeGoal路径仍须分别完成定向验证。

正例先在原registry产生旧LOCAL，再复制配置并只添加新policy，验证新运行正式读取旧前置、
执行／精确复用、发布和新进程重开。精确复用应准确报告REUSED和原raw来源，不强制重复阅读。
负例必须是真正旧frozen绑定的policy内容或摘要漂移。仅修改当前registry副本的一个条目，
不能冒充历史来源漂移。测试中对中性临时文件作故意篡改后应恢复，真实历史业务原件始终不动。

同时核验原答、旧policy、来源和预算守恒；新安装使用新registry；普通未知reference不获得
通用回退能力。只运行直接覆盖的检查，不重跑395项。

本次读取绑定只按真实前置闭包按需建立，同进程可复用已验证的小绑定；不新增全局缓存或存储框架。
它解决正确性交接，不预先承诺降低整体内存或耗时。
