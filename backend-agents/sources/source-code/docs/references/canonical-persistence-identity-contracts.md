# Canonical 持久化与身份合同（ACTIVE 技术附录）

本附录保留已实现 canonical bytes、typed identity、module/analysis-step publication 和原子存储公式。普通计算结果的传递遵循 [总体设计](../DESIGN.md)：owner 只计算一次，publisher 不重放算法；同进程可复用 immutable typed view，磁盘/新进程/import 边界才核验保存身份/hash/schema/ref/basis。

CanonicalJsonCodec、CanonicalArtifactPolicyRegistry、CanonicalModuleArtifactStore、CanonicalAnalysisStepArtifactStore 已有实现。下文 CanonicalRunManifestStore 签名/完成身份仅保留为既有技术提案的参照，不是本轮新增实现任务或业务交付前置；现有 runtime 使用其实际 run/checkpoint stores，不为此次减法再建存储系统。

源码准备已实现的四文件、producer v3、真实controls、issue→gapRefs、新旧来源身份及严格历史分支见[专属合同](../modules/source-preparation/contracts-and-storage.md)。它复用本文canonical算法和原子安装，不覆盖旧policy文件；旧manifest/schema不静默改义。内部步骤key/目录仍保留，用户功能名称为“源码准备”。

本次技术操作目标（尚未实现）见[跨运行发布/版本合同](../modules/technical-analysis/cli-and-runtime.md)：02/03、04、05分别输出到自己的run，不能继续以“所有run相等”代替来源校验。共享store/字节公式不变；具体producer/ref/schema/policy升级同时落地，不复制上游伪造同run，不修改历史文件。

## 1. Canonical JSON 与 JSONL

模型批次扩展见[执行合同](../modules/model-job-execution.md)和[Activity集成合同](../modules/activity-explanation/integration-contracts.md)。历史materialsCheckpoint是完整ModulePublicationReference；新Step05由显式materialSource携带完整AnalysisStepPublicationReference，不能强转M10。modelBatchId仍为新AnalysisRunId，sourceRunId为材料owner；v6/coverage v3只增加明确接入，不改变本附录canonical公式或旧receipt。

`CanonicalJsonCodec` 是唯一公开的 canonical JSON 语法 seam：

~~~java
public final class CanonicalJsonCodec {
    public CanonicalJsonCodec();
    public ImmutableBytes encodeCanonical(JsonNode value);
    public JsonNode parseCanonical(ImmutableBytes canonicalUtf8);
    public JsonNode parseStrictJson(ImmutableBytes utf8Json);
    public ImmutableBytes canonicalizeStrictJson(ImmutableBytes utf8Json);
}
~~~

- JSON 是 compact 严格 UTF-8，无 BOM、无无意义空白、无 final LF。
- object key 按解码后字符串的 unsigned UTF-8 bytes 字典序排序；array 保持合同定义的语义顺序。
- 不做 Unicode normalization。`"`、`\` 和 U+0000–U+001F 必须按 codec 固定规则转义：已有短转义保持短转义，其余控制字符使用小写 hex；拒绝 unpaired surrogate。
- number 只接受 integral `JsonNode` 并写最短十进制形式；浮点、指数、leading plus/zero 和 negative zero 不是 canonical number。
- parse 开启 duplicate detection 和 trailing-token 拒绝；解码后用同一 encoder 重编，只有逐 byte 相等才接受。
- `parseStrictJson` 接受严格 JSON 的非 canonical 空白或转义；`canonicalizeStrictJson` 将其转为 canonical bytes。`parseCanonical` 则要求输入本身等于重编码结果。
- JSONL 每个非空行是一个 canonical JSON object，无空白行，每行及文件末尾都有唯一 LF。零行文件是 exact zero bytes，仅在 exact policy 允许时有效。

内部编码每次使用独立的 Jackson UTF-8 generator 和输出缓冲，局部写入深度约束不改变严格读取的深度约束；严格UTF-8校验使用REPORT decoder及16,384个UTF-16字符槽位的固定CharBuffer（字符数组约32 KiB，不是16 KiB字节）。canonical比较使用`ImmutableBytes`内容相等性。这些实现细节不改变canonical字节或身份公式。

`ImmutableBytes.copyOf(byte[])` 在输入时防御性复制，`copyToByteArray()` 每次返回新副本；已有 `openStream()` 提供独立只读流，`FilterInputStream` 防止 `transferTo` 暴露内部数组。没有 unsafe wrap 或可变 backing-array accessor。

### 1.1 当前Codec的生产详细处理

| 入口与输入 | 拥有的处理 | 输出／直接消费者 |
|---|---|---|
| `encodeCanonical(JsonNode)` | 每次独立输出缓冲和generator；显式递归检查类型，按unsigned UTF-8键排序，数组保序；直接写UTF-8，不建完整StringBuilder／String中转 | 防御拥有的`ImmutableBytes`，交身份计算、module／step发布和保存比较 |
| `parseStrictJson(ImmutableBytes)` | 保留一次防御输入复制；拒BOM，以固定CharBuffer循环decode／flush并REPORT错误；原Jackson reader继续拒重复键／尾token，沿原读深度及数字门 | 一个严格JSON树，交外部模型输入解析／规范化，不宣称原传输已canonical |
| `parseCanonical(ImmutableBytes)` | 严格解析后，用同一encoder重编并比较两个ImmutableBytes的实际内容，不为比较再复制两份完整数组 | 精确canonical树，交所有持久化Reader；非canonical原文仍拒绝 |
| `canonicalizeStrictJson(ImmutableBytes)` | 严格解析再编码，不容错修复坏JSON | 单一canonical内部表示，不改写原始传输归档 |

现有Jackson2.21.4写配置固定关闭`WRITE_HEX_UPPER_CASE`、`ESCAPE_NON_ASCII`、`ESCAPE_FORWARD_SLASHES`，开启`COMBINE_UNICODE_SURROGATES_IN_UTF8`。局部writer的`maxNestingDepth=Integer.MAX_VALUE`只维持原encoder能力，不修改全局默认或strict reader。每次调用新建输出、generator和decoder，只有不可变配置共享；并发调用和一次失败后的下一次成功彼此独立。

非法节点、孤立surrogate和编码／解析I/O错误保持既有`IllegalArgumentException`边界；不增加新容量门、可变数组接口、全局缓存或依赖。公开防御副本、重新编码比较、receipt／hash／sourceBasis及新进程完整核验都不能以优化名义移除。

验证要求包括准确Unicode与控制字节、UTF-8键次序、999／1000／1001读深度、独立深层编码、1000／1001位整数、跨CharBuffer的四字节字符、坏UTF-8、并发及失败隔离；共享Codec还须覆盖本体以外的module／step存储。最新有限实测与完整守恒由[Codec交付](../modules/evidence-ontology/codec-thin-implementation-delivery-20261025.md)拥有，不将累计分配减少解释为峰值RSS减少。standalone核ID的整树副本仍保留，未因Codec薄改顺带删除。

## 2. Typed identity 与路径

所有可进入 filesystem address/root/reference 的 content ID 先按 typed value 解析。Wire grammar 固定为：

~~~text
<prefix>:<64 lowercase hex>
prefix = [a-z][a-z0-9-]{0,47}
hex    = [0-9a-f]{64}
~~~

大写 hex、额外 colon、slash/backslash、dot segment、Unicode 异形、空/过长 prefix 或不匹配 fixed prefix 必须在任何 filesystem lookup 前拒绝。固定 prefix 至少包括 `analysis-run`、`module-root`、`module-receipt`、`analysis-step-root`、`analysis-step-receipt`、`run-manifest` 和 `artifact-policy-registry`；类型不得互换。`Sha256Digest` 只接受 64 位 lowercase hex，无 prefix。

`AnalysisStepKey` 是 closed registry：

~~~text
verified-source-inventory -> 01-verified-source-inventory
application-discovery     -> 02-application-discovery
program-graphs            -> 03-program-graphs
proven-code-facts         -> 04-proven-code-facts
business-flows            -> 05-business-flows
flow-interpretation       -> 06-flow-interpretation
repository-knowledge      -> 07-repository-knowledge
nine-section-document     -> 08-nine-section-document
~~~

numeric/case alias 和未知值拒绝。目录只由 typed address 推导：

~~~text
runs/<encodedRunId>/steps/<NN-analysisStepKey>/modules/<NN-moduleKey>/
runs/<encodedRunId>/steps/<NN-analysisStepKey>/
runs/<encodedRunId>/run-manifest.json
runs/<encodedRunId>/validations/<encodedValidationId>/modules/<NN-moduleKey>/
~~~

private encoder 把已验证 ID 编码为 `<prefix>--<hex64>` 单 segment。调用者不能传 `Path`、相对路径或 basename。

## 3. 公开 store seam 与 records

~~~java
public interface CanonicalModuleArtifactStore {
    InstalledModulePublication install(ModuleInstallRequest request);
    ReopenedModulePublication reopen(ModulePublicationReference reference);
}

public interface CanonicalAnalysisStepArtifactStore {
    InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request);
    ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference);
}

// 历史提案，非本轮实施目标；当前使用既有run/checkpoint stores
public interface CanonicalRunManifestStore {
    InstalledRunManifest install(RunManifestInstallRequest request);
    ReopenedRunManifest reopen(RunManifestReference reference);
}

public interface CanonicalArtifactPolicyRegistry {
    static CanonicalArtifactPolicyRegistry load(
        ImmutableBytes canonicalDocument, CanonicalJsonCodec canonicalJson);
    ArtifactPolicyRegistryReference reference();
    CanonicalArtifactPolicy resolve(ArtifactPolicyKey key);
}
~~~

filesystem store constructor 参数顺序固定为 `runStore, canonicalJson, artifactPolicies, limits`。`RunStoreBootstrap.open(Path)` 和 `openForTest(Path)` 是 store bootstrap 唯一允许 `Path` 的 seam；返回不暴露 root/path accessor 的 opaque `RunStoreHandle`。

生产 `RunStoreBootstrap.open(Path)` 必须先以 NOFOLLOW 检查调用者所选路径的最后一个 component；它若是 symbolic link 必须拒绝，即使链接目标是目录。既有 parent component 可以是 alias，但 bootstrap 只允许在这里用默认、会跟随链接的 `toRealPath()` 解析一次既有 parent，再在该 real parent 下确定最终 run-store 目录，并且 `RunStoreHandle` 只保留这个 canonical real directory。所有后续 module、analysis-step、run-manifest 与 artifact store 都必须从该 canonical directory 派生，不能保留或再次使用调用者原始 lexical alias。`openForTest(Path)` 仍是独立 test-only seam，不构成生产 `open(Path)` 规则的豁免或替代。

已实现的精确 record component 顺序：

~~~text
ModulePublicationAddress (sealed)
  AnalysisStepModuleAddress(runId, analysisStepKey, moduleNumber, moduleKey)
  ValidationModuleAddress(runId, validationId, moduleNumber, moduleKey)
ModuleProducer(address, moduleVersion)

ArtifactReference(artifactId, sha256)
ArtifactPolicyRegistryReference(artifactId, sha256)
ArtifactPolicyKey(artifactType, schemaVersion)
CanonicalArtifactPolicy(key, artifactIdPrefix, mediaType, envelopeKind,
                        emptyJsonlAllowed, publicContentExposure)
ArtifactControls(toolchainSha256, profileSha256, schemaBundleSha256,
                 promptBundleSha256, artifactPolicyRegistryRef)

ModuleInstallRequest(address, moduleVersion, upstreamArtifacts, controls,
                     status, gapRefs, payloads)
CanonicalModulePayload(fileName, artifactType, schemaVersion, artifactId,
                       mediaType, canonicalUtf8)
ModulePublicationReference(address, moduleArtifactRoot, moduleReceiptId,
                           moduleReceiptSha256)
ArtifactDescriptor(fileName, artifactType, schemaVersion, artifactId,
                   mediaType, sizeBytes, sha256)
ModuleReceipt(schemaVersion, moduleReceiptId, address, moduleVersion,
              upstreamArtifacts, controls, status, payloadArtifacts,
              moduleArtifactRoot, gapRefs)
InstalledModulePublication(reference, disposition, artifactDescriptors)
VerifiedCanonicalPayload(descriptor, canonicalUtf8)
ReopenedModulePublication(reference, receipt, payloads)

AnalysisStepPublicationAddress(runId, analysisStepKey)
AnalysisStepInstallRequest(address, publicationProvenance,
  upstreamAnalysisStepReferences, controls, status, gapRefs,
  semanticPayloads, archiveManifestSpecification)
CanonicalAnalysisStepPayload(fileName, artifactType, schemaVersion,
                             artifactId, mediaType, canonicalUtf8)
AnalysisStepPublicationReference(address, analysisStepArtifactRoot,
  analysisStepReceiptId, analysisStepReceiptSha256)
AnalysisStepReceipt(schemaVersion, analysisStepReceiptId, address,
  publicationProvenance, upstreamAnalysisStepReferences, controls, status,
  semanticArtifacts, archiveManifest, analysisStepArtifactRoot, gapRefs)
InstalledAnalysisStepPublication(reference, disposition,
  semanticArtifactDescriptors, archiveManifestDescriptor)
ReopenedAnalysisStepPublication(reference, receipt, semanticPayloads,
  archiveManifestPayload)
~~~

所有 list component 构造时 `List.copyOf`。`ModuleCompletionStatus`、`ModuleInstallDisposition`、`CanonicalMediaType`、`CanonicalEnvelopeKind` 和 `PublicContentExposure` 都是 closed enum。

`CanonicalArtifactPolicyRegistry` 只从 exact `artifact-policy-registry-v2` canonical document 加载。顶层字段为 `schemaVersion, artifactPolicyRegistryId, policies`；policy 字段为 `artifactType, schemaVersion, artifactIdPrefix, mediaType, envelopeKind, emptyJsonlAllowed, publicContentExposure`，按 `(artifactType, schemaVersion)` UTF-8 bytes 严格递增且唯一。Envelope 只有 `MODULE_ARTIFACT_JSON | STANDALONE_JSON | CANONICAL_JSONL | RAW_UTF8`；exposure 只有 `METADATA_ONLY | PATH_FREE_COMPLETE_UTF8`。

## 4. Binary framing、artifact ID 与 roots

所有字符串先严格 UTF-8 编码；SHA-256 输出 32 raw bytes，对外 hex 始终 64 位小写：

~~~text
U32BE(n)      = exactly 4-byte unsigned big-endian n
U64BE(n)      = exactly 8-byte unsigned big-endian n
frame(bytes)  = U64BE(bytes.length) || bytes
rawSha(hex64) = exact 32 bytes decoded from lowercase hex64

descriptorBytes(d) =
    frame(UTF8(d.fileName)) ||
    frame(UTF8(d.artifactType)) ||
    frame(UTF8(d.schemaVersion)) ||
    frame(UTF8(d.artifactId)) ||
    frame(UTF8(d.mediaType)) ||
    U64BE(d.sizeBytes) ||
    rawSha(d.sha256)

descriptorListRoot(domain, prefix, descriptors) =
  prefix + ":" + lowercaseHex(SHA-256(
    frame(UTF8(domain)) ||
    U32BE(descriptors.size) ||
    concat(frame(descriptorBytes(d)) for d in descriptors)))
~~~

descriptor 先要求 fileName/artifactId 唯一，再按 fileName 的 unsigned UTF-8 bytes 严格递增。Module root 固定为：

~~~text
descriptorListRoot("canonical-module-artifact-root-v1", "module-root", payloadDescriptors)
~~~

Analysis-step root 固定为：

~~~text
descriptorListRoot("canonical-analysis-step-artifact-root-v1", "analysis-step-root", semanticDescriptors)
~~~

Module root 排除 module receipt；analysis-step root 排除 archive manifest、step receipt、root manifest 和 archive module publication。不允许另一套目录 hash、JSON-array hash 或实现自选算法。

四种 envelope identity 精确为：

~~~text
MODULE_ARTIFACT_JSON:
  digest = SHA-256(frame(UTF8("canonical-module-artifact-id-v1")) ||
                  frame(UTF8(schemaVersion)) || frame(UTF8(artifactType)) ||
                  frame(canonicalJson(envelopeWithoutArtifactId)))

STANDALONE_JSON:
  digest = SHA-256(frame(UTF8("canonical-standalone-json-artifact-id-v1")) ||
                  frame(UTF8(schemaVersion)) || frame(UTF8(artifactType)) ||
                  frame(canonicalJson(documentWithoutArtifactId)))

CANONICAL_JSONL:
  digest = SHA-256(frame(UTF8("canonical-jsonl-artifact-id-v1")) ||
                  frame(UTF8(schemaVersion)) || frame(UTF8(artifactType)) ||
                  frame(exactCanonicalJsonlBytes))

RAW_UTF8:
  digest = SHA-256(frame(UTF8("canonical-raw-utf8-artifact-id-v1")) ||
                  frame(UTF8(schemaVersion)) || frame(UTF8(artifactType)) ||
                  frame(exactUtf8Bytes))

artifactId = policy.artifactIdPrefix + ":" + lowercaseHex(digest)
~~~

JSON 公式删除且只删除顶层 `artifactId`；不保留 null 占位。JSONL 和 RAW 直接使用 exact bytes。Policy registry identity 为：

Standalone 与 module JSON 的校验实现只需在规范化计算中省略顶层 `artifactId`。移除该字段时应保留其余已解析 JSON 子树供只读 canonical 编码，不因这一顶层变换递归复制整个文档；校验仍须完整比较计算出的 canonical ID，并在嵌套字段被篡改时拒绝。该实现约束不改变上述 identity 公式或任何字段/来源校验。

~~~text
artifactPolicyRegistryId = "artifact-policy-registry:" + lowercaseHex(SHA-256(
  frame(UTF8("canonical-artifact-policy-registry-id-v2")) ||
  frame(canonicalJson(documentWithoutArtifactPolicyRegistryId))))
~~~

## 5. Completion identity

~~~text
moduleReceiptId = "module-receipt:" + lowercaseHex(SHA-256(
  frame(UTF8("canonical-module-receipt-id-v1")) ||
  frame(canonicalJson(moduleReceiptWithoutModuleReceiptId))))

analysisStepReceiptId = "analysis-step-receipt:" + lowercaseHex(SHA-256(
  frame(UTF8("canonical-analysis-step-receipt-id-v1")) ||
  frame(canonicalJson(analysisStepReceiptWithoutAnalysisStepReceiptId))))

// 已实现的 mixed-ownership 校验摘要
runManifestId = "run-manifest:" + lowercaseHex(SHA-256(
  frame(UTF8("canonical-run-manifest-id-v1")) ||
  frame(canonicalJson(runManifestWithoutRunManifestId))))
~~~

`Without...Id` 删除且只删除命名的顶层 self ID；不删其他字段，不加入该文件自身 SHA。Receipt/manifest file SHA 始终对含已计算 ID 的完整 canonical bytes 求普通 SHA-256。

## 6. 原子 install/reopen

对已选择 canonical store 的既有 artifacts 保留以下存储边界：

1. 验证 exact policy、schema、address/filename registry、upstream refs、controls 和预算，序列化 canonical bytes。
2. 在同文件系统不可见 staging 内先写 payload，再写 receipt，并 force。
3. 核对实际写入 size/hash/descriptor/root/receipt bytes 后 atomic move；不支持原子安装则 fail closed。这是存储完整性检查，不运行任何 graph builder、Fact enumerator、Flow compiler 或 Capsule projector。
4. 目标存在且逐 byte 相等为 ALREADY_INSTALLED；不同为 collision，不覆盖。
5. 外部 reopen 接受完整 typed reference；NOFOLLOW 验证 exact file set，拒绝 symlink、缺失/多余文件、引用及 bytes 漂移。
6. 正常可信进程可传 owner 已验证的 immutable typed objects/bytes；不要求逐内部模块 fresh reopen，也不把它增加为内容准入层。

Module 文件集是 receipt 声明 payloads 加 module-receipt.json。Analysis-step 集是命名 semantic payloads 加 registered receipt；modules/ 不计入 semantic root。已有目录、版本、identity preimage 不在本文重新设计。

## 7. 当前模块与目标减法

当前Step01来源、Step02入口、Step03 JDT index、Step04 persistence material、Step05 code-reading-materials的可观察产物保留。旧图/Fact/Flow/Capsule/M10只保持历史读取，不新增安装。

Step05是新阅读材料唯一owner，Step06直接投影、阅读和解释，不安装新的M10。现有store/checkpoint保存Activity、目录、候选、过程和覆盖；具体新增字段/版本见Activity集成合同，不创建新文件系统或identity框架。旧ProcessExplainer/九章生成器退役，历史reader保持精确，不恢复固定52/57输出目标。

已批准的[模型job保存](../modules/model-job-execution.md)复用上述 canonical/原子能力：私有运行目录保存每个已审 job，coordinator 按稳定材料/候选顺序一次安装 aggregate；不把固定 publisher 放入并发 worker。Provider/job 独立 journal namespace 补足现有 ModelRuntimeIdentityV1 不含账户的边界，稳定 job key 与单次提交登记留在程序侧，不进入模型 packet。ActivityUse、详细 stage/rule/certainty 和 process catalog 是真实 output shape 变化，实施时必须显式升版并一次同步 producer/reader/validator；并发值、排队时间和完成次序不改变业务内容 fingerprint 或数组语义顺序，identity framing 不重定义。这不是自动恢复或 uncertain started 请求重放协议。

## 8. 不变量与实际边界

- identity-significant bytes/refs/controls 改变产生新身份，不能覆写旧 publication。
- ID 相同只说明 canonical preimage 相同，不说明业务完整、语义真实或已人工确认。
- 原文、prompt、raw response、秘密及 repository path 继续受既有 artifact exposure policy 保护；无路径且可完整公开的类型才使用 PATH_FREE_COMPLETE_UTF8。
- 显式跨 run 复用校验保存输入/Prompt/model/output/Module 的 fingerprint 及边界完整性；不恢复不确定的 started Provider 调用。
- 同 run 崩溃接管和 terminal repair 延后；本轮不增加 journals、hash chains、recovery readers 或完整 run manifest 新机制。

改变 domain separator、framing、prefix、ordering、self-exclusion 或目录推导属于独立明确的 versioned 持久化变更。本轮不改这些公式，只删除普通调用链的重复计算和过强上下文准入条件。
