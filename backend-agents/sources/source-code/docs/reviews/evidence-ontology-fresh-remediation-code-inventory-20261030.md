# Production change inventory at pause

Baseline: `receipts/source-baseline.json`; context: `receipts/frozen-baseline.json`; compile input list: `main-sources.args`. This is a source-only inventory, not a verification result.

- source-baseline.json is an explicit inventory, not proof that every non-inventoried file did not exist at baseline
- No verified initial source bytes were supplied; changed line counts and authorship cannot be attributed from SHA or current line count
- main-sources.args is a compile input list, not a change list or proof of completed compilation
- Unchanged inventoried files are omitted from per-file rows; new or changed files outside scanned paths are not claimed

Counts: changed_since_baseline java: 28, not_in_baseline_creation_unproven java: 5, not_in_baseline_creation_unproven resource: 7; compile input list: 27 files.

Current line counts are whole-file counts, not added/removed lines. Files absent from baseline cannot be classified as newly created from that omission alone.

| Status | Path | Baseline SHA-256 | Current SHA-256 | Current lines | Compile input |
| --- | --- | --- | --- | ---: | --- |
| not_in_baseline_creation_unproven | `src/main/java/org/sourceanalysis/app/adapter/cli/ConfiguredByTargetCorrectionVerifier.java` | not recorded | 391b55c5ec158a8f64dcfe44bfcba24002597955573f39d4dcbddaa17398f3fd | 59 | no |
| not_in_baseline_creation_unproven | `src/main/java/org/sourceanalysis/app/adapter/cli/ConfiguredNativeAdoptionVerifier.java` | not recorded | ed986e1c354712cd98a4f095cf58491656ac06a1dc752b2cc0cd717864ad14ba | 38 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java` | d87fd928ebcb3d08b19b8217a944919612599e2c1373d3ad542b1df82262f906 | 737029e5b92ba419aa1b716ee81f563e75460baf08812261a7672ba345bbacbe | 8933 | yes |
| not_in_baseline_creation_unproven | `src/main/java/org/sourceanalysis/app/adapter/cli/VerifiedNativeRecordCorrectionTarget.java` | not recorded | bfc0ea0a8045f6c4e25aefc38b6a46f0071b46d353a9499e1877da8d5f32f5c8 | 54 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java` | 73e471bdc5078730b27d85f91f0e97dfffd18f25a67d2d154914868e4cbef07e | 4ff176986b1939efab1ac09bec6d32006325e3e37fe49ecf8dade7962c725980 | 963 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResultValidator.java` | a652cc4333a888f0410bbad4f1c5bb9d3ceb578f10c58a968672e41bfce9e464 | be71602fe9fe721156993c1ece6253383c459715a4877f579894f7262e45b817 | 3049 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySourceSupport.java` | de4eee0f5e9791f6bf28d31b55b0a75205c2e21cc559d8ddcb82d5073d91814c | eb21cafc5a0515cb4b4e834f5a184192a742fbe439a5a6afef2444a5c4546e52 | 407 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyTaskExecutor.java` | d4e398e2bba153aedd7caf56acd81c8b77d3f7e1a9a32cfdfc2b4cb7b832e2c8 | 3c0f8bc703da5ab7edeefdf0b3744f7ed1d3eb32a861747ffbd02ec68286ae1b | 1096 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseJobOutcome.java` | d6b7b423cc1af478853a7c657549de0b6ae9eefdd126b77bf618362a91a9b23d | 6579d8628e90646103f4e090f34d9217a09f73dbc2bc1a3711d0d594ed48d56e | 848 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePrerequisites.java` | 57950b6837f659bbd9397031b1933c4a90b326e62a269cbcfca7892141a9d31e | 8d676b3f8f11bd88b76a32184e9dce8bfd4bea882d86552e89a1bbbeb12c0c56 | 660 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java` | 423c9c51d8a26b93e0e0696c79dc54d92705d3f3416ad931ef9c9218773570c6 | 280d5efa921e2f76f97d77f2357a46f3688a03584587ea6e3e8cd32945c1f3a0 | 2345 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseResponse.java` | 6406cb7def1afb29c0f81913aba2f81bb23339fdd62111a50e3084730050c67c | e75d4a2143a9ba569ca57f8e094f2452b114a53c9916dc06e628ac7cdce9d6fc | 405 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java` | 8c9c239bba75e4d47a87a7f17c942805d876554d547b317658212e6568bc3d64 | 49566f263054ca822f2e1cb9512f76fcf43e1cc8323d38f2ae4d3aa946a9b241 | 3406 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessRefiner.java` | 617deabb47b311bc42483d2fed6618313b12143708f10cc179b04a5b8e5d168e | 21f24d69ada012bba8a43329643c71899939d30fdc488abdf193e0a3d55ee737 | 1077 | no |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java` | 0f833ce1d4e65ce219b3841c79590c760ea399347739d983388d3f6fbf924abe | 1239f192e972dffd353f615e5dd7650e4740e4159ec060491df9b857f476eee0 | 4326 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java` | 5534b65c3047d5bb04217d4b5de397f4b8b076268ef40a48a591354f6d3f4e38 | 6d38f62ef523150acc7bdbcb1427a88a84b689cbe0822ce4d8f417dfd259eb3f | 1678 | no |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointPublisher.java` | a7a80444410b08cdb8510fd397b6ea0ac9cae3daff9207c63208ceec9055d754 | 5b87e8c511338fad9d1b8f6e294abf44d111aa8659062204107bc71e9da5a4fa | 524 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReader.java` | a88fee65a5fd02fb315573852d9a1f82802cf835f30b178a646e705fb82ce184 | 0a634c5ee5b1a4e84dcf5aa56db5fe145ed252ea6e5a4b73ce95408d53390ff0 | 1938 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateView.java` | d659788144b11423c917d8d5787b12b7f6132575a7b1e59602693284e876f8f1 | 21a9814c5492af19206315d9cabf7b4ec0d8ac33245f506ef750fbde423db6f0 | 620 | yes |
| not_in_baseline_creation_unproven | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReferenceRecordCorrectionGoal.java` | not recorded | ce4a34e0a2cd9dbb03e01b3096b916801a8e3d3dbb57806ba31f050ed01fac45 | 166 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java` | db5caf213aeffc29e96bbed1631fd43ab036e82f77a0c40ebb9618e749c8dbbf | 7fff8212ad3b4f9be28766573da883637bc993f9caf123e99201d110151f5e66 | 2309 | no |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionPolicy.java` | ad10bb9a3ac33045ead2f5638506bc001bf27265b6ae2f56828e4863478d9742 | 8be7b1bc149d59ee10bc4a23187ccefffb669da55ab8afadb59eb64de4de6991 | 811 | no |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java` | d7993a45a0989f3bc7bfcce7cfccaee594cfc70632184ee0a167ed25d5315197 | e14dde03eccd87d213c4aedbb640b5be752dc552c5b1f55c509f06d6691f4a66 | 2995 | no |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java` | ae39835a155e8ab3a16be55540ce170fe6614722db07c15c1e4fa6c472cadadd | ba3bf8fb4c9cb140336b22b95ee3e9352797397c94c5e6adb0476163cd357b7f | 2298 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlay.java` | 2a531dd0614e1855d51697c8dfa420d8a89ec8dd88822bf6738d78ef65f6e863 | da0b7d9e1129931f01a610887ca8d99510ec8044cf87171ccbd229c0aa1d442a | 3352 | yes |
| not_in_baseline_creation_unproven | `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedRelationReplacement.java` | not recorded | c19c817594bc1ef80c117eac16624b2314db7e8cca2b44fc49bdb20959eb1926 | 598 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java` | d945b0cbb3c55f855a86b54107462f66fb4c226628b79dca26b641cf93157d2e | f9d6d92778cc8f2298c7cb1e9e406843bee74679a586bfb46f21c52434361b43 | 3050 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/LocalRepositoryAnalysisAgent.java` | acf48b9f991343e9d0e91a412fc48fab3ed403ab8f8af1524362d45307110b3e | c847aa4b8965b68f49638b33486ed70459ae766b9a530e918972042450daa736 | 294 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java` | 4d10602c63fdc173fdefb7ac9c4f8bd171c411abcf92dde8fa8123bce70b1681 | a54a64a1565d7e2e696ee039dcacf1f579c35644cf06e4267081946a7760a3dd | 3799 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/OntologyRefinementExecutionContext.java` | a708bd321b41fe4dd194bc4bfe3b2270562f14178f66a6fdee7dc9ebf1eabb59 | 9fea04fe5ae4e047c67281f3c446ea612508ddcc5e2b2ba154929fe633be54e7 | 699 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/OntologyUseExecutionContext.java` | 071cc0d4aeec13ecfa72003d2b21c38361ca9e915aff0c5de5bd0e7ec4cae743 | 38c9c1eb9f7351d4cf2e6dffedb34720c879e50458fdf31ec86cd8d05961aa67 | 349 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java` | acb5f449e9f5b46f40300edc7c6ab5dd25363772a40c81ab64168210a43bac41 | 3c9ca36c6261a99f915cc78c8c1c29b9aa93452f8af3ff5f4ae417225f6fd85f | 3782 | yes |
| changed_since_baseline | `src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java` | b68ee36aae16b14c7df69d4df5d43f68ff7d609a2ffda47ee567d8d68033b265 | 90cfa78bb5dcee8ef0b715737c6b8c7beec5aaf8d9b5ea8f8a49ae6adc6ac5a6 | 2677 | yes |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/refinement-v3/build.zh.txt` | not recorded | 583f6a5b3f84cf05c4d4b5635f35face4c6477b203ed86cb5c30c71bc947e7f3 | 7 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/refinement-v3/patch.zh.txt` | not recorded | 12b66bfd205eecb80a15b150d1be2e98b08c0da7233fbd13b85a97eee3169e7d | 3 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/use-first-v3/output-contract.zh.txt` | not recorded | 316b5c94259cece3deb8428f4a6407648bb267681a3392d2f2889cecac04fb6a | 1 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/use-first-v3/reference-corroboration-v2-feedback.zh.txt` | not recorded | a3e282622c12b7bbb27d107a676dac1917d33d849391d6bbf434d9984aadeea9 | 1 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/use-first-v3/reference-corroboration-v2.zh.txt` | not recorded | d502b1f566f50534f0c988329462f5dc53d81ebe792eb2357707595b39d481dd | 2 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/use-first-v3/reference-corroboration.zh.txt` | not recorded | 79dc81efce75926fc3ed5c795768b0a99c76e8d81999ee8b478235e8b77740c8 | 1 | no |
| not_in_baseline_creation_unproven | `src/main/resources/prompts/evidence-ontology/use-first-v3/reference.zh.txt` | not recorded | 65d1d6007f6ea6412ca7ea9404cf3645e2705ddbdb029080ec98ae797af4a3a0 | 1 | no |

## Source status and remaining work

- R3 snapshot reopening, prior corroboration and evidence menu/source binding exist in source; individual integration controls have been run by root.
- Native relation adoption, v18 protected effective/isolated and multi-target cumulative routes exist in source; prior engineering positives passed, do not imply business acceptance.
- v18 second-round retry passed its actual scripted CLI/history test, including a separate INVALID_JSON terminal path (history-invalid-json-formal3.log). Unavailable raw bytes remain fail-closed; accepted-beforeimage changes still require another explicit contract.
- Financial start failed before Provider at optional isolated-object source review: 5 quote failures in 2 old candidates. A source-eligible narrower menu was privately prepared without a business afterimage; its next formal preparation was interrupted at user request before Provider, so this menu has no formal success claim.
- v8 same-call reuse/output claims and v10 admission/coverage routing have targeted verification as recorded in root reports; do not infer full performance or business completion.
