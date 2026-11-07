# Progress: frontend HTTP parser research

- Status: COMPLETE
- Agent role: 只读官方来源调研与补充研究文档
- Model: GPT-6 Sol
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: 仅本 source-code 目录下的研究补充文档与本进度文件；冻结 jshERP 输入只读
- Owning plan: Step02 Vue 页面→HTTP→Spring Controller 与 Step05 页面材料扩展设计调研
- Approved inputs: 官方工具文档/源码、现有设计与冻结 jshERP 快照；无客户代码执行、安装或客户项目构建
- Current branch/worktree: `linguan-prototype-v2` 内层仓库 `codex/source-preparation`；共享现有工作树

## Completed

- 已检查工作树状态并读取本任务所需的仓库与 source-code 规则。
- 已以 Vue、Babel、TypeScript、Axios、JDK 官方文档/源码核对解析 API、版本分界和进程接口。
- 已只读核对冻结 V7 jshERP 的 PurchaseOrderModal、mixins、LinkBillList、请求封装和 DepotHeadController。
- 已完成研究补充文档，列出主选、边界、有限夹具和 unknown。
- 已按固定 snapshot manifest 对比先前 V7 八个相关文件的 SHA-256，八项相同；两个 snapshot 身份严格分开。
- 已从固定 snapshot blob 只读核对 index.html、application.yml、vue.config.js 的前缀配置，并修正静态映射、wrapper 形参追踪及 Step01 已准入表述。

## Current state

- 修订完成；仅研究文档与本进度文件变化，未运行解析器原型或客户代码。

## Changed files

- `progress/frontend-http-parser-research.md`（本文件）
- `docs/supplements/frontend-http-parser-research.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | 已执行 | 共享工作树原有大量改动，均不触碰 |
| `rg`/`sed` 冻结 V7 与文档 | 已执行 | URL、mixin、Axios 和 Controller 映射人工核对；未声称工具产出 |
| `wc -l`/`rg` 研究文档 | 已执行 | 文档存在且包含接口、版本、Gap、夹具与 unknown |
| manifest SHA-256 与 V7 文件 `shasum -a 256` | 已执行 | 八个目标文件逐项一致；仅确认这些文件的字节相同 |
| 固定 snapshot 配置 blobs `sed` | 已执行 | `domianURL`、Spring context-path、开发代理均有 `/jshERP-boot` 静态证据 |
| `git diff --check` | 已执行 | 无空白错误 |
| 原型/测试/构建 | 未执行 | 文档调研任务，未获客户代码执行或依赖安装授权 |

## Decisions

- 本任务只产出一份研究补充文档；工具候选不写成运行时证明。
- research 技能建议后台代理，但用户明确禁止第二层代理，因此由本代理直接完成。
- 主选固定 Node helper + `vue-eslint-parser.parseForESLint`；Vue 2 filter/slot/Options mixin 为首版夹具。先用保存的静态配置判断 baseURL/context-path 分支，证据不足时再请用户明确映射。
- wrapper 以实际 import/export、实参→形参、局部静态值传播识别，不以 `getAction`/`httpAction` 名称设上限。

## Blockers

- 无。

## Exact next action

- 将修订结果交付主 Agent；后续原型另立任务。

## Resume checks

- 重读本进度并检查 Git 状态、官方来源及目标文档是否已有其他代理编辑。

## Plan closeout destinations

- Durable decisions: `docs/supplements/frontend-http-parser-research.md`
- Remaining issues: 该补充文档的 unknown 与有限夹具清单
- Verification and output references: 本进度文件与研究补充文档
