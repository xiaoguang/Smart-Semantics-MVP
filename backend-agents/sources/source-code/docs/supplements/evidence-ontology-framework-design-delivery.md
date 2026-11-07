# 本体识别：正式详细设计归并交付

状态：2026-10-18，**本次设计整理完成，后续生产实施未执行。** 用户认可现有实验证据用于确定设计，当前交付把保留机制、必要修正、证据组织、合同和验收统一到正式文档。不是新的模型成功结果，不追认旧失败，不关闭八项开放backlog。

## 当前正式交付

| 文档 | 拥有的当前设计 |
| --- | --- |
| [主设计](../modules/evidence-ontology/README.md) | 逐用途L、固定R、共享C、业务B，职责／接口／版本／保存／展示和范围 |
| [输入与证据重新组织](../modules/evidence-ontology/source-first-input-contract.md) | 前后端原材料全量守恒、用途归组、页面字段链补齐、机器写证明、压缩删留、每任务闭包及实发对账 |
| [响应合同](../modules/evidence-ontology/source-first-response-contract.md) | 四kind、六类CURRENT细节、具体实体引用、逐子记录隔离、完整性与精确调用等级、五量族、同型与修订生产者 |
| [通用提示](../modules/evidence-ontology/prompts.md) | 六资源、每请求实发三段，十类有明确识别方法，具体任务职责分开，无行业答案 |
| [采购贯穿例](../modules/evidence-ontology/walkthrough.md) | 三页面／类型→两来源联系→共享SQL／状态→两个场景分析定义；真实结果与待验目标分开 |
| [验收](../modules/evidence-ontology/acceptance.md) | 原70语义、13合同、30历史回归完整保留；25个新用途／隔离／量族／迁移反例 |
| [纠错与退役](../modules/evidence-ontology/corrections.md) | 原24项纠错归并＋9项后续实答缺陷，明确修改／删除／保留，不留冲突活跃要求 |
| [实施准备计划](../plans/evidence-ontology-use-first-implementation.md) | I0—I7的实际文件接点、内部接口、直接RED/GREEN测试及继续条件；当前未执行 |
| [Backlog](evidence-to-ontology-improvement-backlog.md) | 25身份，17旧版有限关闭、8开放；当前缺口和关闭证据，不叠加早期“最新”记录 |

总体DESIGN、模块README、Step05/06/07、模型执行owner和经验页第26项的导航同步。旧两份T/R计划和7份补充／response-v4/v5文档退出当前合同，保留指向正式设计的简短入口。25份受影响旧文档的原字节及摘要在[历史索引](../history/evidence-ontology-before-use-first-20261018/README.md)；旧实验设计、实发提示、原答和内容寻址归档未改。

## 审阅中补齐的实施缺口

- 原正文／后台核心与补充材料逐项处置、每任务closureReceipt和真正序列化source集合对账，不能只证明前端项覆盖。
- 已有索引不能提供分支全集时，coverageVerified保持NOT_VERIFIED；模型自己列出的路径不是独立完整性证明。
- CallPair须同一物理调用、实参和精确Mapper→statement绑定，间接／候选不得升级直接。
- SOURCE_SELECTION与GENERAL_LINK的判别联合、固定键、左右归属和B上下文键闭合；一般技术包对扩展未真实验证，不启全量。
- R显式同型决定、typed纠正请求、独立RevisionDecision及实际入边redirect／quarantine，汇总不从自然语言造修订。

两名只读审阅者分别核对最新实答机制和文档／合同接力，上述缺口已补入正式合同。审阅不是生产测试或新语义验证。

## 文档验证口径

本次只做本地文档／原始材料完整性检查，未运行产品测试、构建、JDT、客户代码或模型。

| 检查 | 结果 |
| --- | --- |
| 原70语义表 | 采购40、财务统计30的ID、顺序和原表行完全不变 |
| 原30失败回归 | EO-101—EO-130原行完全不变；旧字段只描述当时实验，不强迫新模型复写 |
| 13层及新增fixture | EO-001—EO-013完整；EO-U01—EO-U25对应证据、归属、量族、隔离和正式迁移 |
| Backlog | 1—25完整，17有限关闭；12、15、16、17、18、21、22、23开放 |
| 历史设计 | manifest所列25份原字节和摘要核对一致 |
| 最近三批实验归档 | 238／566／575个文件映射分别对应161／335／348个对象，全部内容摘要有效；最近两份已记录manifest摘要未变 |
| 文档链接与格式 | 27份当前受影响文档、325条本地文件／锚点核对通过，无尾随空白；详见[机器检查结果](evidence-ontology-framework-design-verification.json)，未运行全仓检查 |

原模型错误仍保留。新的字段补齐、机器证明消费、子记录隔离和五量族是正式采纳的待实施修正，不能因为本文完成就声称已复测成功。全339入口／944技术候选对的新用途图、调用数和容量尚未准备，旧1283不再作为新调用估算。

本次不改生产源码或真实prompt资源、不调用模型、不改变正式模型／证据／publication。后续实施唯一入口为I0—I7；需要的新源文必须从同冻结basis读取，实验移植必须对照完整实际请求和消费者，而非只比较几行提示或MB。
