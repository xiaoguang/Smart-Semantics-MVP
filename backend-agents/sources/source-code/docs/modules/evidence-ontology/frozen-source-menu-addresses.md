# 冻结源码补读菜单的地址适配

## 实际缺口

真实采购R的首轮输入含完整前端、Java和XML。实施前的正式`ONTOLOGY_REFINEMENT_SOURCE_MENU`只签发25项前端地址，397项被标`HASH_UNAVAILABLE`。只读核对发现三种现有地址：168项范围内已有`sourceSha256`，129项有JDT方法的完整范围及原文，100项有XML语句的UTF-16范围。它们不应被误解成397份源码丢失。

实施前菜单只读取locator顶层`sha256`，未适配内层哈希，也未使用已经独立认证的同源Reader补齐地址。这是补读菜单的问题，不能据此推翻首轮实际发送正文齐全的核对。

## 有限修正及来源边界

只接通常见已保存地址，不新增源码解析、数据流分析、任意路径读取或客户构建。菜单仍只能从指定已发布任务的source-map登记项选择，source key、任务所属和冻结版本由现有fresh Reader认证，操作者不能手写来源证明。

- 顶层`sha256`及范围内`sourceSha256`只要存在，都必须是合法摘要并与同一冻结Reader的对应文档摘要一致；两个同时存在也必须一致。不得忽略显式错误摘要、用当前工作树覆盖错误或变更旧source-map。
- 哈希确实缺失时，只能由已经核验的同一source basis文档提供实际文件摘要；路径必须来自该任务已认证的source-map，文档必须确在同源Reader集合中。没有文档保持缺口，不改读本地任意文件。
- 范围必须仍是已登记的UTF-16起点与长度，保持边界、UTF-8、代理对及切片hash检查。已有范围的`path`及`text`如果提供，必须与所读文档和精确切片一致，不做换行归一、模糊搜索或重新定位来迎合旧值。XML闭包的拼接正文不是连续原文；本步骤读取已登记语句的物理切片，依赖片段另选，不把拼接正文伪称连续。
- 无独立旧哈希的地址须保留其原始locator，receipt仍绑定完整旧source-map、真实outcome、source basis和选择范围；新菜单的`physical.sha256`是Reader核过的文件摘要，不伪称旧索引本来有该字段。它只证明物理原文，不证明业务关系成立或算法完整。

公开菜单每次查询仍fresh认证；同次BUILD准备继续复用已认证菜单，逐块核receipt、签发元组及物理正文。不开放跨任务拼菜单，也不提升候选采用。旧显式摘要／范围错误仍必须阻断，不能为了增加可读材料而接受不一致。

正常速度Sol已审阅：上述规则可以证明已登记范围对应哪段冻结物理字节；不自动证明它是一条具名Mapper语句或完整依赖闭包。若后续声称具名语句，须另核既有Step05 persistence Statement及Resource事实；不能仅凭范围作强结论。顶层或内层摘要字段为null、空白或格式错误均属于显式错误，不按缺失处理。

实现可把现有逐locator物理解码提取为私有`readRegisteredSourceSlice(ObjectNode, VerifiedSourceTextDocument)`，返回私有`RefinementSourceSlice(reason,fileSha256,startOffsetUtf16,lengthUtf16,utf8)`。生产调用的document仍只能由当前同源Reader集合按准确登记路径取得；这不是可由外部传入任意Document的公开信任接口。单元测试可验证该有限纯校验，正式CLI另核真正命中及同源来源。原真实菜单的25项/397缺口为实施前实际回执，不将不存在新helper的编译失败当作行为RED。

## 验收与实施顺序

先让正常速度Sol审阅上述来源边界，再用真实字段形状的有限夹具证明现有实现误挡：嵌套摘要、仅范围的Java/XML、显式错摘要、错路径、错范围、错text、跨source basis。沿现有source-menu/runtime测试接点，只运行相关用例。

随后最小修改Runtime的地址解码与菜单签发；不改变模型输出Schema、历史原答、旧配置或来源快照。正式CLI重发菜单并报告真正可签发项与剩余缺口；新计划用新菜单摘要冻结，旧计划不重签、不自动接受漂移。保存旧菜单和失败现场。来源文字、索引地址和源码语义分别验收，不把菜单项增加计为业务识别成功。

## 测试契约

直接切片测试选择器为
`org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntimeSourceSliceTest`。
测试通过反射锁定私有
`readRegisteredSourceSlice(ObjectNode, VerifiedSourceTextDocument)`，不新增公开信任DTO；夹具只构造自哈希一致的
`VerifiedSourceTextDocument`。

- 正例覆盖顶层`sha256`、范围`sourceSha256 + path + text`、JDT的`path + text`无哈希，以及XML的原始`startOffsetUtf16 + lengthUtf16`无哈希；结果必须是实际文档摘要、原始UTF-8切片和精确UTF-16边界，且locator不被修改。
- 反例覆盖所有显式`sha256/sourceSha256`的null、空白、格式错误、错误和冲突值；内外路径及文档不一致、缺文档、CRLF变更、非整数／溢出／负数／零长度／越界、代理对断裂和自哈希正确但UTF-8非法的文档。只断言失败原因非空，不绑定新错误文案。
- 该选择器不覆盖source-menu缓存复用、来源basis、receipt或真实CLI链路；这些仍由既有运行时测试负责。私有helper现已落地；测试保留其缺失时的明确异常，避免把反射接点缺失误记为业务行为结论。

## Unit14 implementation fact

`OntologyConfiguredRuntime` now implements the private
`readRegisteredSourceSlice(ObjectNode, VerifiedSourceTextDocument)` seam and
its private `RefinementSourceSlice` result. The source-menu issuer still joins
the locator's exact outer `path` to a newly reopened same-basis Reader document;
the helper does not receive a source set and does not read a working tree. It
checks every present `sha256` or `sourceSha256` at the locator and range levels,
requires any such declaration to equal the Reader document digest, and uses that
digest only when no declaration is present. It also retains exact path, strict
UTF-8, UTF-16-boundary, surrogate, and present-range-text checks before issuing
the raw physical slice. The emitted locator and receipt source map remain the
published originals, while `physical.sha256` is the verified document digest.

The helper implementation alone does not establish a named Mapper statement
or XML dependency closure. The separately measured fresh CLI result is reported
in the finite-verification section below; it must not be inferred from this helper.

## 已完成的有限检查

`unit14-source-slice-and-handoff-green-01`已显式编译Runtime及Input，直接10/10通过：两项新切片检查与八项既有记录交接/菜单复用检查，所选源码摘要无漂移。正常速度Sol有限代码审查无Critical/Important/Minor。真实CLI已在同一冻结basis独立重开成功：原25签发/397个HASH_UNAVAILABLE变为422签发/0缺口，来源及预算锚保持。该次实际耗时363.497秒，峰值RSS9,078,902,784字节，新增业务调用0。它证明现有422项物理地址可核，不证明业务成立；不能声称本修正降低内存。回执为`observations/source-menu-before-after-01.json`。
