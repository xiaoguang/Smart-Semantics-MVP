# Progress: 跨组本体统一实验执行

- Status: COMPLETE_WITH_DOCUMENTED_SEMANTIC_HOLDS
- Started/updated: 2026-10-21
- Scope: 新实验目录、对应实验设计和本进度；旧实验、生产与公共合同只读。
- Design: docs/modules/evidence-ontology/canonical-cross-group-experiment-design.md
- Artifacts: .workspace/ontology-cross-group-consolidation-experiment-20261021/run-1/final-output/
- Authorization: 按新设计执行全部实际候选；Luna/low/Fast请求、6并发、最多3轮局部修正；不重跑原395识别。

## Tasks

| Step | Status | Outcome |
| --- | --- | --- |
| XG0 冻结基线 | DONE | 4固定SHA反复比较，旧数据未重标通过 |
| XG1 固定候选及依赖 | DONE | 5试点+3类型补充+78具体归属组，86逻辑任务 |
| XG2 真实材料及直接验证 | DONE | 78组准备233.161秒，连续源码/原文短键/去重回执 |
| XG3 模型阅读 | DONE | 188完整原答、0Provider失败、实际并发峰值6 |
| XG4 有限修正与逐决定审核 | DONE_WITH_HOLDS | 54接受SAME组；错误SAME/DIFFERENT隔离，最多3后停止 |
| XG5 统一ID | DONE | 777→609定义，53→52对象、371→221关系 |
| XG6 实际引用及守恒 | DONE | 777映射、11824记录、1702事实、2957成员、旧3隔离项守恒 |
| XG7 图、报告与迁移实物 | DONE | 真实浏览器展开采购关系及来源面向；详细报告、backlog、回放摘要保留 |

## Actual capacity and time

完整可见输入最大0.491669MB，材料中位0.222339MB、最大0.481694MB。后续Schema1780字节。模型服务区间05:33:12—05:59:18 UTC，共26.10分钟，包含批次和审阅间隔；工程与最终核对另计。没有触发OOM/容量/token错误，不据此关闭历史问题。

## Acceptance boundary

三个具体采购对象继续分开，两条来源关系分别有15/16原定义合并核心。接受合并不等于原事实全部重审正确。保留旧错范围、错归属、N1/财务宽范围及输出失败；未知不变成确定不同。正式准入0，生产未接。全部决议与sourceFacets、旧ID去向、每次实际输入/原答/失败均保存。

## Verification and handoff

root11、材料27及5实组、选择21、发布6及来源provenance直接RED/GREEN；最终actual文件审核在final-audit.json，语法检查与浏览器采购详情已核。测试仅直接覆盖本实验，不运行全仓。后续正式迁移必须逐实际请求/消费者核一致，不单靠文字提示或自动改写旧原答。
