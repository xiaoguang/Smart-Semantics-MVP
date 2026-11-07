# Progress: fresh LOCAL detail projection

- Status: COMPLETE
- Agent role: production implementation
- Model: assigned implementation agent
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: T3 Step01 frozen-source byte verification for issued R-v3 units; no runtime or publication wiring
- Owning plan: docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md
- Approved inputs: existing frozen fixtures and T1/design section C
- Current branch/worktree: shared workspace; pre-existing untracked module preserved

## Completed

Read scoped instructions, T1, section C, projection and targeted tests. Parent reports expected red (2 tests, 1 failure).

## Current state

Standalone frozen-source verifier is implemented and code frozen for parent verification; execution and persistence remain unwired.

## Changed files

- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySourceSupport.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseResponse.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResultValidator.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePrerequisites.java
- src/main/resources/prompts/evidence-ontology/use-first-v3/reference.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v3/output-contract.zh.txt
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlay.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java
- src/main/resources/prompts/evidence-ontology/refinement-v3/build.zh.txt
- src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReader.java
- src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyUseExecutionContext.java
- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateView.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseJobOutcome.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java
- docs/modules/evidence-ontology/business-view-derivation.md
- progress/fresh-detail-implementation-20261029.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/detail-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/detail-capacity-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/affected-context-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/refinement-v3-material-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/affected-freeze-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/refinement-v3-regression-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/affected-execution-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/v3-overlay-consumer-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/reference-v3-core-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/reference-v3-missing-sha-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/reference-v3-menu-privacy-implementation.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/reference-v3-frozen-source-implementation.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | inspected | Existing unrelated changes and untracked module preserved. |
| Parent targeted RED | reported | Earlier T1–T2 failures and two missing-v3 material failures; no tests run by this agent. |

## Decisions

No model or business source calls; parent owns serial test execution and producer integration. The v8 entry point remains unchanged; the new projection is not wired into producer-v9.

## Blockers

None.

## Exact next action

Parent compiles and runs the two physical verifier selectors, then integrates the helper into execution, Publisher and Reader.

## Resume checks

Inspect this progress, git status and targeted test results before continuing.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md
- Remaining issues: owning plan
- Verification and output references: parent delivery receipt


T4 预算接线只读核对：见 `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-budget-minimal-binding.md`。已按具名纠正目标更正前版：不合并依赖图读取；保留已有 record identity，缺答/LOCAL 定位需显式新窄目标并认证历史；仅方案，未修改生产/测试或运行构建、模型。


R-v3 独立补证 core：已按现有协议与 RED 测试开始，仅准备解释层闭合分支。原 LOCAL 全局 validity 不升级；Publisher/Reader 接线及实体语义判断未完成。

R-v3 独立补证 core 已冻结，解释层方案及私有 map 字段见 reports/r3-prior-corroboration-core-implementation.md；编译/定向测试、正式保存/Reader 和物理核源仍待父任务。

T4 关系有限替换只读接缝已记录：`.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-canonical-relation-replacement-api.md`；明确旧 BUILD byTarget 与 canonical 两种真实锚、固定 facet 映射、Fresh 关系生成前入口与独立重放。未修改生产/测试或执行构建/模型。

T4 core RED 前只读准备见 `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-core-preimplementation-review.md`：两 production owner 的精确工厂、canonical 与 transport SHA 区别、alias authority 与物理源核验，以及旧 BUILD 碰撞重放边界。未更改生产/测试或运行构建/模型。

T4 core 实施：父任务确认真实缺类 RED；按冻结工厂与仅 ENDPOINTS 接口实施。canonical SHA 不是 transport bytes，正式 publication/source/预算验证另门；源码待串行验证。
T4 core 两个生产 owner 已冻结供串行编译/定向测试：新增 OntologyReviewedRelationReplacement 和 Fresh 新入口；旧方向或连接与新端点冲突时拒绝。详细边界见 reports/t4-reviewed-relation-core-implementation.md，正式重放及其他 facet 尚未完成。

T4 canonical 原关系扩展：父任务确认两个真实 missing-factory RED；实施真实目录/旧 Fresh 前像绑定和有限 R facet，正式发布与重放仍待。
T4 canonical 扩展已冻结：仅 kernel/Fresh 两 owner，覆盖 canonical 原关系的 ENDPOINTS、NAME、MEANING、同 binding 的有效 NATIVE_LINK_ASSESSMENT；串行编译/直接测试与正式 Reader/Publisher 仍待父任务。报告 `reports/t4-canonical-relation-implementation.md`。
