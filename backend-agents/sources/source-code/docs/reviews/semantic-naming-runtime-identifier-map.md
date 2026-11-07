# 冻结运行内部命名对照

本表只记录内部 Java 标识的职责改名。持久化格式值、字段、提示和策略原件保持。静态与反射消费者一起更新，结果身份须通过原冻结及直接检查。

| 旧内部名 | 新内部名 | 身份处理 |
| --- | --- | --- |
| `FrozenVersion` | `FrozenConfigurationKind` | 保留原 wire 值和摘要输入 |
| `FROZEN_V6_SCHEMA` | `LEGACY_ENTITY_CATALOG_READING_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V6_FIELDS` | `LEGACY_ENTITY_CATALOG_READING_FIELDS` | 保留原 wire 值和摘要输入 |
| `FROZEN_V8_SCHEMA` | `USE_TASK_READING_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V8_FIELDS` | `USE_TASK_READING_FIELDS` | 保留原 wire 值和摘要输入 |
| `validateFrozenV8` | `validateFrozenUseTaskReading` | 保留原 wire 值和摘要输入 |
| `FROZEN_V9_SCHEMA` | `LEGACY_CATALOG_REFINEMENT_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V9_FIELDS` | `LEGACY_CATALOG_REFINEMENT_FIELDS` | 保留原 wire 值和摘要输入 |
| `validateFrozenV9` | `validateFrozenLegacyCatalogRefinement` | 保留原 wire 值和摘要输入 |
| `FROZEN_V10_SCHEMA` | `REVIEWED_SUPPLEMENT_REFINEMENT_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V10_FIELDS` | `REVIEWED_SUPPLEMENT_REFINEMENT_FIELDS` | 保留原 wire 值和摘要输入 |
| `validateFrozenV10` | `validateFrozenReviewedSupplementRefinement` | 保留原 wire 值和摘要输入 |
| `FROZEN_V11_SCHEMA` | `PROTECTED_RECORD_CORRECTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V11_FIELDS` | `PROTECTED_RECORD_CORRECTION_FIELDS` | 保留原 wire 值和摘要输入 |
| `validateFrozenV11` | `validateFrozenProtectedRecordCorrection` | 保留原 wire 值和摘要输入 |
| `FROZEN_V12_SCHEMA` | `SCOPED_USE_OR_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V12_FIELDS` | `SCOPED_USE_OR_BUSINESS_VIEW_FIELDS` | 保留原 wire 值和摘要输入 |
| `validateFrozenV12` | `validateFrozenScopedUseOrBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V13_SCHEMA` | `REVIEWED_SCOPED_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV13` | `validateFrozenReviewedScopedBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V14_SCHEMA` | `NATIVE_RELATION_REPLACEMENT_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV14` | `validateFrozenNativeRelationReplacement` | 保留原 wire 值和摘要输入 |
| `FROZEN_V15_SCHEMA` | `PROTECTED_SCOPED_CORRECTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV15` | `validateFrozenProtectedScopedCorrection` | 保留原 wire 值和摘要输入 |
| `FROZEN_V16_SCHEMA` | `AFFECTED_SCOPED_TASK_READING_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV16` | `validateFrozenAffectedScopedTaskReading` | 保留原 wire 值和摘要输入 |
| `FROZEN_V17_SCHEMA` | `NATIVE_REFERENCE_ADOPTION_OR_CORRECTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V18_SCHEMA` | `PROTECTED_TARGET_CORRECTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FROZEN_V19_SCHEMA` | `SEPARATED_HANDOFF_OR_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV19` | `validateFrozenSeparatedHandoffOrView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V20_SCHEMA` | `LEGACY_REVIEWED_VIEW_ADOPTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV20` | `validateFrozenLegacyReviewedViewAdoption` | 保留原 wire 值和摘要输入 |
| `FROZEN_V21_SCHEMA` | `SEMANTIC_CURRENT_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV21` | `validateFrozenSemanticCurrentBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V22_SCHEMA` | `RESOLVED_SEMANTIC_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV22` | `validateFrozenResolvedSemanticBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V23_SCHEMA` | `PROTECTED_CORRESPONDENCE_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV23` | `validateFrozenProtectedCorrespondenceBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V24_SCHEMA` | `INDEPENDENT_SOURCE_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV24` | `validateFrozenIndependentSourceBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V25_SCHEMA` | `SCOPED_SOURCE_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV25` | `validateFrozenScopedSourceBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V26_SCHEMA` | `COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV26` | `validateFrozenCompatibleReviewedSourceBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V27_SCHEMA` | `SCOPED_REFERENCE_BUSINESS_VIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV27` | `validateFrozenScopedReferenceBusinessView` | 保留原 wire 值和摘要输入 |
| `FROZEN_V28_SCHEMA` | `COMPACT_BUSINESS_READINESS_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV28` | `validateFrozenCompactBusinessReadiness` | 保留原 wire 值和摘要输入 |
| `FROZEN_V29_SCHEMA` | `CURRENT_RECORD_CORRECTION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV29` | `validateFrozenCurrentRecordCorrection` | 保留原 wire 值和摘要输入 |
| `FROZEN_V30_SCHEMA` | `PROJECTED_SCOPED_USE_READING_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV30` | `validateFrozenProjectedScopedUseReading` | 保留原 wire 值和摘要输入 |
| `FROZEN_V32_SCHEMA` | `REVIEWED_COMPOSITIONS_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV32` | `validateFrozenReviewedCompositions` | 保留原 wire 值和摘要输入 |
| `FROZEN_V33_SCHEMA` | `SAVED_SCOPED_RELATIONS_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV33` | `validateFrozenSavedScopedRelations` | 保留原 wire 值和摘要输入 |
| `FROZEN_V34_SCHEMA` | `SAVED_SCOPED_CORRECTIONS_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV34` | `validateFrozenSavedScopedCorrections` | 保留原 wire 值和摘要输入 |
| `FROZEN_V35_SCHEMA` | `SCOPED_LIVE_REVIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV35` | `validateFrozenScopedLiveReview` | 保留原 wire 值和摘要输入 |
| `FROZEN_V36_SCHEMA` | `SCOPED_LIVE_DEPENDENCY_AND_REVIEW_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV36` | `validateFrozenScopedLiveDependencyAndReview` | 保留原 wire 值和摘要输入 |
| `FROZEN_V37_SCHEMA` | `SCOPED_LIVE_CITATION_REPLACEMENT_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV37` | `validateFrozenScopedLiveCitationReplacement` | 保留原 wire 值和摘要输入 |
| `FROZEN_V38_SCHEMA` | `SOURCE_BOUND_FIRST_LAYER_VALIDATION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV38` | `validateFrozenSourceBoundFirstLayerValidation` | 保留原 wire 值和摘要输入 |
| `FROZEN_V39_SCHEMA` | `ADOPTED_CITATION_HISTORY_MIGRATION_SCHEMA` | 保留原 wire 值和摘要输入 |
| `validateFrozenV39` | `validateFrozenAdoptedCitationHistoryMigration` | 保留原 wire 值和摘要输入 |
| `v8OutputControls` | `useTaskOutputControls` | 保留原 wire 值和摘要输入 |
| `prepareV8` | `prepareUseTaskReadings` | 保留原 wire 值和摘要输入 |
| `frozenV8Document` | `freezeUseTaskConfiguration` | 保留原 wire 值和摘要输入 |
| `validateFrozenV8Contents` | `validateUseTaskConfigurationContents` | 保留原 wire 值和摘要输入 |
| `isFrozenV8` | `isUseTaskConfiguration` | 保留原 wire 值和摘要输入 |
| `validateFrozenNativeV17` | `validateFrozenNativeReferenceRecord` | 保留原 wire 值和摘要输入 |
| `validateFrozenProtectedV18` | `validateFrozenProtectedTargetCorrection` | 保留原 wire 值和摘要输入 |
| `V8_MODEL_SETTINGS_FIELDS` | `USE_TASK_MODEL_SETTINGS_FIELDS` | 保留原 wire 值和摘要输入 |
| `V8_USE_EXECUTION_FIELDS` | `USE_TASK_EXECUTION_FIELDS` | 保留原 wire 值和摘要输入 |
| `V9_REFINEMENT_EXECUTION_FIELDS` | `LEGACY_REFINEMENT_EXECUTION_FIELDS` | 保留原 wire 值和摘要输入 |
| `V10_REFINEMENT_EXECUTION_FIELDS` | `REVIEWED_SUPPLEMENT_EXECUTION_FIELDS` | 保留原 wire 值和摘要输入 |
| `V9_RESOURCE_DIGEST_FIELDS` | `LEGACY_REFINEMENT_RESOURCE_DIGEST_FIELDS` | 保留原 wire 值和摘要输入 |
| `V10_RESOURCE_DIGEST_FIELDS` | `REVIEWED_SUPPLEMENT_RESOURCE_DIGEST_FIELDS` | 保留原 wire 值和摘要输入 |
| `fromScopedV2` | `fromScopedRelationTask` | 保留原 wire 值和摘要输入 |
| `usesV2` | `usesReferenceBindingContract` | 保留原 wire 值和摘要输入 |
| `isV1` | `isLegacyRefinement` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV1` | `isLegacyRefinementPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V1_SCHEMA` | `LEGACY_REFINEMENT_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV2` | `isReviewedSupplementRefinement` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV2` | `isReviewedSupplementRefinementPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V2_SCHEMA` | `REVIEWED_SUPPLEMENT_REFINEMENT_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV3` | `isProtectedRecordCorrection` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV3` | `isProtectedRecordCorrectionPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V3_SCHEMA` | `PROTECTED_RECORD_CORRECTION_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV4` | `isScopedBusinessView` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV4` | `isScopedBusinessViewPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V4_SCHEMA` | `SCOPED_BUSINESS_VIEW_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV5` | `isReviewedScopedBusinessView` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV5` | `isReviewedScopedBusinessViewPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V5_SCHEMA` | `REVIEWED_SCOPED_BUSINESS_VIEW_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV6` | `isNativeRelationReplacement` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV6` | `isNativeRelationReplacementPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V6_SCHEMA` | `NATIVE_RELATION_REPLACEMENT_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV7` | `isProtectedScopedCorrection` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV7` | `isProtectedScopedCorrectionPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V7_SCHEMA` | `PROTECTED_SCOPED_CORRECTION_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV8` | `isCanonicalRelationAdoption` | 保留原 wire 值和摘要输入 |
| `isRefinementPlanV8` | `isCanonicalRelationAdoptionPlan` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V8_SCHEMA` | `CANONICAL_RELATION_ADOPTION_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `isV9` | `isProtectedTargetCorrection` | 保留原 wire 值和摘要输入 |
| `REFINEMENT_PLAN_V9_SCHEMA` | `PROTECTED_TARGET_CORRECTION_PLAN_SCHEMA` | 保留原 wire 值和摘要输入 |
| `FrozenVersion.V6` | `FrozenConfigurationKind.LEGACY_ENTITY_CATALOG_READING` | 仅内存分派名称 |
| `FrozenVersion.V8` | `FrozenConfigurationKind.USE_TASK_READING` | 仅内存分派名称 |
| `FrozenVersion.V9` | `FrozenConfigurationKind.LEGACY_CATALOG_REFINEMENT` | 仅内存分派名称 |
| `FrozenVersion.V10` | `FrozenConfigurationKind.REVIEWED_SUPPLEMENT_REFINEMENT` | 仅内存分派名称 |
| `FrozenVersion.V11` | `FrozenConfigurationKind.PROTECTED_RECORD_CORRECTION` | 仅内存分派名称 |
| `FrozenVersion.V12` | `FrozenConfigurationKind.SCOPED_USE_OR_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V13` | `FrozenConfigurationKind.REVIEWED_SCOPED_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V14` | `FrozenConfigurationKind.NATIVE_RELATION_REPLACEMENT` | 仅内存分派名称 |
| `FrozenVersion.V15` | `FrozenConfigurationKind.PROTECTED_SCOPED_CORRECTION` | 仅内存分派名称 |
| `FrozenVersion.V16` | `FrozenConfigurationKind.AFFECTED_SCOPED_TASK_READING` | 仅内存分派名称 |
| `FrozenVersion.V17` | `FrozenConfigurationKind.NATIVE_REFERENCE_ADOPTION_OR_CORRECTION` | 仅内存分派名称 |
| `FrozenVersion.V18` | `FrozenConfigurationKind.PROTECTED_TARGET_CORRECTION` | 仅内存分派名称 |
| `FrozenVersion.V19` | `FrozenConfigurationKind.SEPARATED_HANDOFF_OR_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V20` | `FrozenConfigurationKind.LEGACY_REVIEWED_VIEW_ADOPTION` | 仅内存分派名称 |
| `FrozenVersion.V21` | `FrozenConfigurationKind.SEMANTIC_CURRENT_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V22` | `FrozenConfigurationKind.RESOLVED_SEMANTIC_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V23` | `FrozenConfigurationKind.PROTECTED_CORRESPONDENCE_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V24` | `FrozenConfigurationKind.INDEPENDENT_SOURCE_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V25` | `FrozenConfigurationKind.SCOPED_SOURCE_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V26` | `FrozenConfigurationKind.COMPATIBLE_REVIEWED_SOURCE_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V27` | `FrozenConfigurationKind.SCOPED_REFERENCE_BUSINESS_VIEW` | 仅内存分派名称 |
| `FrozenVersion.V28` | `FrozenConfigurationKind.COMPACT_BUSINESS_READINESS` | 仅内存分派名称 |
| `FrozenVersion.V29` | `FrozenConfigurationKind.CURRENT_RECORD_CORRECTION` | 仅内存分派名称 |
| `FrozenVersion.V30` | `FrozenConfigurationKind.PROJECTED_SCOPED_USE_READING` | 仅内存分派名称 |
| `FrozenVersion.V32` | `FrozenConfigurationKind.REVIEWED_COMPOSITIONS` | 仅内存分派名称 |
| `FrozenVersion.V33` | `FrozenConfigurationKind.SAVED_SCOPED_RELATIONS` | 仅内存分派名称 |
| `FrozenVersion.V34` | `FrozenConfigurationKind.SAVED_SCOPED_CORRECTIONS` | 仅内存分派名称 |
| `FrozenVersion.V35` | `FrozenConfigurationKind.SCOPED_LIVE_REVIEW` | 仅内存分派名称 |
| `FrozenVersion.V36` | `FrozenConfigurationKind.SCOPED_LIVE_DEPENDENCY_AND_REVIEW` | 仅内存分派名称 |
| `FrozenVersion.V37` | `FrozenConfigurationKind.SCOPED_LIVE_CITATION_REPLACEMENT` | 仅内存分派名称 |
| `FrozenVersion.V38` | `FrozenConfigurationKind.SOURCE_BOUND_FIRST_LAYER_VALIDATION` | 仅内存分派名称 |
| `FrozenVersion.V39` | `FrozenConfigurationKind.ADOPTED_CITATION_HISTORY_MIGRATION` | 仅内存分派名称 |

## 阅读职责及实际消费者

本批仅替换 Java 内部符号及准确反射名称，保留字面合同、哈希域、提示资源和公开旧方法。新活动／过程格式的分派是独立的显式配置变更。

| 原内部符号 | 职责名称 |
| --- | --- |
| `requireHistoricalPagedV1` | `requireHistoricalPagedSelection` |
| `requireHistoricalPagedV2` | `requireHistoricalPagedScopeHistory` |
| `requireV2SavedScopeState` | `requireSavedScopeDecisionHistory` |
| `requireDirectV2ScopeState` | `requireDirectScopeDecisionHistory` |
| `finalV1ScopeObligations` | `finalHistoricalSelectionObligations` |
| `HistoricalV1ScopeObligations` | `HistoricalSelectionObligations` |
| `isV2Decision` | `hasScopeLifecycleDecisionFields` |
| `auditCarriedStep05Activities` | `auditCarriedCodeReadingActivities` |
| `readStep05ActivityBatchAdoption` | `readCodeReadingActivityBatchAdoption` |
| `expectsMixedStep05Record` | `expectsMixedCodeReadingActivityRecord` |
| `requireStep05ActivityBatchIdentity` | `requireCodeReadingActivityBatchIdentity` |
| `requireStep05ActivityBatchSummary` | `requireCodeReadingActivityBatchSummary` |
| `sameStep05PacketCompletion` | `sameCodeReadingPacketCompletion` |
| `Step05ActivityBatchAdoption` | `SavedActivityBatchAdoption` |
| `Step05ActivityBatchCarryForward` | `SavedActivityBatchCarryForward` |
| `executeStep05Activities` | `executeCodeReadingActivities` |
| `writeStep05ActivityBatchResult` | `writeCodeReadingActivityBatchResult` |
| `selectedStep05Packets` | `selectedCodeReadingPackets` |
| `reopenStep05ActivitiesForReuse` | `reopenCodeReadingActivitiesForReuse` |
| `verifyConfiguredStep05Source` | `verifyConfiguredCodeReadingSource` |
| `executeStep05BusinessProcesses` | `executeCodeReadingBusinessProcesses` |
| `assembleStep05ProcessDiscoveryRequest` | `assembleCodeReadingProcessDiscoveryRequest` |
| `validateStep05ProcessReuseReadingInputs` | `validateCodeReadingProcessReuseInputs` |
| `validateStep05ReuseBatch` | `validateCodeReadingReuseBatch` |
| `writeStep05ModelJobExecutionConfiguration` | `writeCodeReadingModelJobExecutionConfiguration` |
| `writeStep05ReuseOnlyModelJobExecutionConfiguration` | `writeCodeReadingReuseOnlyModelJobExecutionConfiguration` |
| `writeStep05ProcessModelJobExecutionConfiguration` | `writeCodeReadingProcessModelJobExecutionConfiguration` |
| `requireStep05ModelJobExecutionConfiguration` | `requireCodeReadingModelJobExecutionConfiguration` |
| `referenceV2Prompts` | `scopedEndpointReferencePrompts` |
| `referenceV3Prompts` | `sourceUnitReferencePrompts` |
| `bindingV2Prompts` | `scopedRelationBindingPrompts` |
| `assembleReferenceV2` | `assembleScopedEndpointReference` |
| `addReferenceV2Pair` | `addScopedEndpointComparison` |
| `attachReferenceV2Catalog` | `attachScopedEndpointCatalog` |
| `assembleBindingV2` | `assembleScopedRelationBinding` |
| `collectReferenceV2` | `collectScopedEndpointReferences` |
| `collectBusinessBindingV2` | `collectScopedRelationBindings` |
| `installReferenceV2Root` | 保留原名，所属类字节参与冻结身份 |
| `v2Keys` | 保留原名，所属类字节参与冻结身份 |
| `sourceMatchDecisionV2` | 保留原名，所属类字节参与冻结身份 |
| `installBusinessBindingV2Root` | 保留原名，所属类字节参与冻结身份 |
| `isReferenceV2` | `usesScopedEndpointReferences` |
| `isReferenceV3` | `usesSourceUnitReferences` |
| `isBusinessBindingV2` | `usesScopedRelationBindings` |
| `validateReferenceV2` | `validateScopedEndpointReferences` |
| `identityOwnerV2` | `scopedIdentityOwner` |
| `validateBusinessBindingsV2` | `validateScopedRelationBindings` |
| `collectV3Evidence` | 保留原名，所属类字节参与冻结身份 |
| `registeredV3Unit` | 保留原名，所属类字节参与冻结身份 |
| `sameV3Physical` | 保留原名，所属类字节参与冻结身份 |
| `requireV2CoverageContext` | `requireFrontendCoverageContext` |
| `collectV2EntryPageContexts` | `collectEntryFrontendPageContexts` |
| `requireV2PageContextCoverage` | `requireEntryPageContextCoverage` |
| `hasExactV2RequestContextMembership` | `hasExactFrontendRequestContextMembership` |
| `requireV2ContextUnits` | `requireFrontendContextUnits` |
| `v2PageContextCount` | Java 内部职责及显式新格式采用 `frontendPageContextCount`，旧持久字段保留 |
| `entryDocumentV2` | `frontendContextEntryDocument` |
| `headerDocumentV2` | `frontendContextIndexDocument` |

## 准确来源读取职责

| 原内部方法 | 职责名称 |
| --- | --- |
| `verifyV8OutputClaims` | `verifyScopedUseOutputClaims` |
| `validateV2ReadingEvidence` | `validateSourceBoundReadingEvidence` |
| `readV1` | `readLegacyEntityCatalog` |
| `verifyV1Metadata` | `verifyLegacyMaterialMetadata` |
| `readV2` | `readFrontendContextEvidence` |
| `projectLiveV2Items` | `projectTypedLiveReviewItems` |

`JavaCompilationInputReaderTest` 自有的 `readV2` 夹具方法独立命名为 `readMavenBoundCompilationInput`。它不属于入口证据读取器，不能因方法同名套用前端上下文名称。

## 私有协议辅助方法的职责

这些方法在本类中调用。各数字格式的字面值、消息码、哈希域和资源路径保留。只有准确拥有者的反射测试跟随私有名称变化。公开旧方法仍按原签名提供。

| 拥有者 | 原私有符号 | 职责名称 |
| --- | --- | --- |
| `JavaCompilationInputReader` | `parseV2Module` | `parseMavenBoundModule` |
| `JavaCompilationInputReader` | `readV2ProjectPom` | `readProjectPomEvidence` |
| `JavaCompilationInputReader` | `readV2EffectivePom` | `readEffectivePomEvidence` |
| `JavaCompilationInputReader` | `readV2MavenProjectSettingsFile` | `readMavenProjectSettingsEvidence` |
| `JavaCompilationInputReader` | `evaluatedV2CompilerTarget` | `evaluatedMavenCompilerTarget` |
| `JavaCompilationInputReader` | `V2ParsedModule` | `MavenBoundModule` |
| `OntologyRefinementInput` | `validateV2Projection` | `validateCanonicalCatalogProjection` |
| `OntologyRefinementInput` | `validateV1Receipt` | `validateCompositeReadingReceipt` |
| `OntologyRefinementInput` | `validateV2Receipt` | `validateScopedReadingBatchReceipt` |
| `OntologyRecordCorrectionLoop` | `prepareV8ProtectedOriginal` | `prepareTargetBoundOriginalCorrection` |
| `OntologyRefinementMaterial` | `constrainV3Support` | `constrainSourceUnitSupport` |
| `OntologyRefinementMaterial` | `constrainV3ObjectReferences` | `constrainIssuedObjectReferences` |
| `OntologyRefinementMaterial` | `v3ObjectReference` | `issuedObjectReference` |
| `OntologyRefinementMaterial` | `promptV3` | `sourceUnitBuildPrompt` |
| `OntologyRefinementMaterial` | `promptPatchV3` | `protectedOriginalPatchPrompt` |
| `OntologyRefinementMaterial` | `promptPatchV4` | `currentRecordPatchPrompt` |
| `OntologyRefinementMaterial` | `prepareV2` | `prepareCanonicalCatalogReading` |
| `OntologyRefinementMaterial` | `responseSchemaV2` | `canonicalCatalogResponseSchema` |
| `OntologyRefinementMaterial` | `upgradeV2RecordSchema` | `addBusinessOwnershipAndRelationFields` |
| `OntologyRefinementMaterial` | `instructionsV2` | `canonicalCatalogInstructions` |
| `OntologyRefinementMaterial` | `promptV2` | `canonicalCatalogPrompt` |
| `OntologyRecordCorrectionPolicy` | `validateV2Locks` | `validateObjectFieldLocks` |
| `OntologyRefinementOverlay` | `applyBuildV3` | `applySourceUnitBoundBuild` |
| `OntologyRefinementOverlay` | `verifiedV3Candidates` | `verifiedSourceBoundCandidates` |
| `OntologyRefinementOverlay` | `applyBuildV2` | `applyCanonicalCatalogBuild` |
| `OntologyRefinementOverlay` | `verifiedV3SlotTarget` | `verifiedBuildSlotTarget` |
| `OntologyRefinementOverlay` | `addV2Records` | `addCanonicalCatalogRecords` |
| `OntologyRefinementOverlay` | `v2TypedReferenceFailure` | `canonicalCatalogReferenceFailure` |
| `OntologyRefinementOverlay` | `reviewV3SourceUnits` | `reviewBuildSourceUnits` |
| `OntologyUseCatalogConsumer` | `V2Scene` | `ScopedRelationScene` |
| `OntologyUseCatalogConsumer` | `V2Projection` | `ScopedRelationProjection` |
| `OntologyUseCatalogConsumer` | `v2Projection` | `scopedRelationProjection` |
| `OntologyUseCatalogConsumer` | `v2Definitions` | `scopedRelationDefinitions` |
| `OntologyUseCatalogConsumer` | `v2SceneValid` | `scopedRelationSceneValid` |
| `OntologyUseCatalogConsumer` | `v2Alias` | `scopedRelationAlias` |
| `OntologyUseCatalogConsumer` | `v2ReferenceRecord` | `scopedReferenceRecord` |
| `OntologyUseCatalogConsumer` | `v2BindingRecord` | `scopedBindingRecord` |
| `OntologyConfiguredRuntime` | `liveHistoricalAccountingV2` | `liveHistoricalAccountingForTypedRecords` |
| `OntologyConfiguredRuntime` | `ProtectedV8Parent` | `ProtectedOriginalParent` |
| `OntologyConfiguredRuntime` | `openProtectedV8Parent` | `openProtectedOriginalParent` |
| `OntologyConfiguredRuntime` | `prepareV6` | `prepareLegacyEntityCatalogReadings` |
| `TechnicalAnalysisConfiguredRuntime` | `requireV2CompilationInputForCollect` | `requireOfficialCompilationInputForCollection` |
| `TechnicalAnalysisConfiguredRuntime` | `TechnicalV2CompilationInputRequiredException` | `OfficialCompilationInputRequiredException` |
| `FileSystemAnalysisRunRegistry` | `analysisV7OutputFromJson` | `sourceBoundAnalysisOutputFromJson` |


## 技术交接的实际拥有者

| 旧内部角色 | 当前职责名 | 保持项 |
| --- | --- | --- |
| `ReadyMaterialUpstream.r1`、`r1Request`、`r2Request` | `collectionUpstream`、`collectionRequest`、`persistenceRequest` | 私有输入对象和调用顺序；公开方法类型签名不变 |
| 技术材料 `r1Controls`、`r2Controls`、`r3Controls`／`r4Controls` | `collectionControls`、`persistenceControls`、`materialControls` | 控制值、来源及输出政策完整保持 |
| `r0Basis`、`r0VerifiedSnapshot`、`r0SourceInventory` | `sourceBasis`、`preparedSourceSnapshot`、`preparedSourceInventory` | 同一已核来源引用 |
| `expectedR1`、`expectedR2`、`expectedR3` | 相应的 `expectedCollectionRun`、`expectedPersistenceRun`、`expectedMaterialRun` | 不把所属运行和模块引用混作同一角色 |
| `module6R1` | `frontendIndexAddress` | 模块号、存储地址、文件集合保持 |
| `r3Layout` | `programResolutionLayout` | 原准确回答结构分派保持 |
| 当前记录认证的私有 `V4` | `ORIGIN_ANCHORED_POLICY_SCHEMA` | 原政策字符串与摘要保持 |

此批词法替换只处理 Java 标识。原字符串、注释、字符及文本块逐个相等，完整映射与前后摘要保存在 `technical-owner-rename-receipt.json`。没有通过字符串替换迁移 wire、资源路径或收据。
