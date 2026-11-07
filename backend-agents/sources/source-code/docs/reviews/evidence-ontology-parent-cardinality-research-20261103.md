# Ontology 是否要求唯一父对象：官方资料研究

核对日期：2026-11-03。范围：通用源码到业务 Ontology framework 的语义边界；仅研究公开一手资料，未检查客户源码或原答，未调用业务模型。**本文是讨论依据，不是已批准设计。**

## 结论及其证据等级

**不宜把“每个业务对象必须有全局唯一父对象”当作通用 Ontology 公理。** Palantir 官方明确支持有类型的多种关系和多对多关系；但本次未找到其直接写出“没有全局唯一父要求”的句子。因此，前一句是基于官方正面定义的**框架推论**，不能冒充官方原话。反过来，资料也不支持“任何关系都应允许多个父对象”：具体关系可以有自己的基数约束，显式 UML composition 另有排他约束。[Palantir：Link types](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview)、[Create a link type](https://www.palantir.com/docs/foundry/object-link-types/create-link-type)、[OMG UML 2.5.1](https://www.omg.org/spec/UML/2.5.1/PDF)

## 四件不同的事

| 概念 | 已核准证据 | 对框架讨论的含义（推论） |
| --- | --- | --- |
| Object identity：是不是同一个对象 | Palantir 把 object type 定义为实体或事件的 schema，object 为实例；primary key 唯一标识某 object type 的每个实例，title key 用于显示名称。[对象定义](https://www.palantir.com/docs/foundry/object-link-types/object-types-overview)、[主键与标题键](https://www.palantir.com/docs/foundry/object-link-types/create-object-type#configure-the-primary-key-and-title-key) | “身份唯一”不推出“父对象唯一”。框架应说明其对象身份与作用域；独立身份、依赖某上下文的身份需要证据，不能由页面缩进决定。 |
| Typed business association：是什么关系 | Palantir link type 定义两个 object types 间的关系 schema；同一对类型可定义多个各自代表不同现实关系的 link types。每个 link type 有两个可独立遍历的侧面。[关系与方向](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview#directionality) | 先确定关系含义、端点和方向，再讨论该关系的基数；不能将归属、参与、引用等关系压成一个通用 `parentId`。对象类型的关系图与实例的基数约束也须分开。 |
| Part–whole / composition：部分与整体有什么约束 | UML 2.5.1 §9.5.3、印刷页 112 将 aggregation 分为 none/shared/composite；其中 composite 明确限制一个 part object 同时至多处于一个 composite，并规定删除整体时删除其中的 part objects。shared 的精确语义由应用领域与建模者决定。[正式规范](https://www.omg.org/spec/UML/2.5.1/PDF) | 普通 `PART_OF` 标签并不自动获得 UML composite 的排他与生命周期语义。若要采用这些语义，需明确声明，而不是从名称、外键或主从页面反推。 |
| Display nesting：当前视图放在哪里 | Palantir 文档分别定义对象身份、关系 schema 和显示名称；本次资料没有把 UI 嵌套定义成对象的全局身份或 ownership 约束。[对象键](https://www.palantir.com/docs/foundry/object-link-types/create-object-type#configure-the-primary-key-and-title-key)、[关系定义](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview) | 可令一个视图选择一个显示父节点，同时保留同一对象的其他关系；这是展示策略建议，不是 Palantir 已规定的模型。 |

## 基数究竟限制什么

**类型层与实例层不能互换。**“类型 T 可以与多个类型建立不同关系”是 schema 的表达能力；“某个 part 实例在同一时刻至多一个 composite 实例”是关系实例的约束。即使采用 UML exclusive composition，也不能据此推出“类型 T 在整个 schema 中只能有唯一父类型”。类型/规则识别阶段应保留这一区分；这是一条建模推论，不代表任何现有字段已获准修改。[关系 schema 定义](https://www.palantir.com/docs/foundry/object-link-types/link-types-overview)、[UML §9.5.3](https://www.omg.org/spec/UML/2.5.1/PDF)

- **Palantir 明确事实：**创建 link type 时支持一对一、一对多、多对一、多对多；这些描述的是所选 link type 两端的关系。官方还特意说明，一对一是意图指示，平台并不强制执行该一对一约束。因此“能声明”与“已强制校验”必须区分。[Cardinality](https://www.palantir.com/docs/foundry/object-link-types/create-link-type#choose-the-relationship-type)
- **W3C 明确事实：**RDF 图由 subject–predicate–object triples 组成。OWL 2 的 min/max/exact cardinality 针对指定 object property expression，可以限定目标 class；functional property 表示沿该属性至多连接一个不同个体，inverse-functional 则约束反向。`max 1` 不等于 `exactly 1`；开放世界语义下，仅列出一条关系也不足以推出至多一条。**使用推论：**不能直接将这些语义当成数据库缺字段/多行校验。[RDF 图](https://www.w3.org/TR/rdf11-concepts/#section-rdf-graph)、[OWL §8.3](https://www.w3.org/TR/owl2-syntax/#Object_Property_Cardinality_Restrictions)、[OWL §9.2.7–8](https://www.w3.org/TR/owl2-syntax/#Functional_Object_Properties)
- **OMG 明确事实：**UML composite 的限制是“at most one composite object at a time”。规范允许在整体删除前先移出 part；并未规定所有创建顺序和精确生命周期细节。**使用推论：**这不能推出“所有对象必须恰好一个父对象”，也不能据此禁止 part 通过普通 association 关联其他对象。[UML §9.5.3](https://www.omg.org/spec/UML/2.5.1/PDF)
- **约束实现推论：**若多个关系都声明为 UML exclusive composition，只让每一种关系分别 `max 1` 仍可能给同一 part 留下两个 composite；需要按所采用的 composition 语义检查整体排他性与时间范围。普通关系的基数则不应被这一排他约束覆盖。

Action type 也不是父对象规则。Palantir 将其定义为一次可对 objects、properties、links 进行的一组更改及副作用；action rules 可创建、修改、删除对象与链接。由此只能推论“行为与关系修改可以被显式建模”，不能推出 action 所涉及对象组成同一 ownership tree。[Action types](https://www.palantir.com/docs/foundry/action-types/overview)、[Rules](https://www.palantir.com/docs/foundry/action-types/rules)

## 可讨论的三个方向（均未批准）

| 方向 | 表达能力与取舍 |
| --- | --- |
| 通用 typed relation graph | 身份独立记录；关系类型携带基数及证据；普通 part–whole 作为有明确语义的关系。通用性较强，但必须另行决定是否需要生命周期 ownership。 |
| Graph 加显式 exclusive composition | 保留普通关系；仅对证据充分的 composition 声明单一 composite、生命周期及适用范围。语义更严格，也增加证据与校验成本；不能把所有 `PART_OF` 批量升级。 |
| 限定用途的单父树 profile / 视图投影 | 为特定输出或浏览选择唯一显示父节点，交叉关系仍可保存为引用。如果连语义模型也只保留树，应明示该 profile 的适用边界及丢失的关系，不能声称代表所有领域。 |

讨论时需要先回答：“唯一”约束身份、某一种业务关系、exclusive composition，还是某个视图？约束的是类型还是实例？是至多一个还是恰好一个？适用于当前时刻、版本还是全部历史？这些是不同契约。

## 通用性检验例（假设例，不是客户事实）

- 一篇论文有多位作者，一位作者有多篇论文：若框架把所有关联都视为单父归属，会丢失作者关系；它不构成 composition 的反例。
- 同一个人参与多个项目，并隶属一个组织：项目参与基数与组织归属基数可不同，身份不随浏览入口复制。
- 一个明确按 UML composition 建模的文档段落实例同时属于两个文档：这会违反所声明的 composition；多个文档引用同一个独立素材对象则可用普通 association 表达。前者不能靠把关系泛称 `PART_OF` 来放宽，后者也不能被全局单父规则误禁。

## 核验边界

只引用 Palantir、OMG、W3C 原始文档；官网资料可能更新。OMG 官方目录确认上述 PDF 为 UML 2.5.1 normative specification；浏览器受体积限制后，已直接下载 OMG 原始 PDF 至临时目录，用只读文本提取核对 §9.5.3 的完整 composition 段落：**印刷页 112，对应 PDF 第 154 页（从 1 开始）**。未依赖二手解读，也未通读整本规范。[OMG 规范目录](https://www.omg.org/spec/UML/2.5.1/About-UML/)、[原始 PDF 定位](https://www.omg.org/spec/UML/2.5.1/PDF#page=154)

未进行生产实现、客户事实判断、源码读取、业务识别调用或测试。本文没有批准某个 schema 字段、验证器或迁移方案。
