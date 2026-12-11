package org.sourceanalysis.app.artifact;

import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.interpretation.BusinessReadingPublicationContract;

import org.sourceanalysis.app.analysis.inventory.SourcePreparationPublisher;

/** Shared package-private receipt-last filesystem publisher for the three canonical stores. */
final class AtomicCanonicalPublicationEngine {

  private static final String RECEIPT_FILE_NAME = "module-receipt.json";
  private static final String RECEIPT_SCHEMA = "module-receipt-v1";
  private static final String MODULE_ARTIFACT_ID_DOMAIN = "canonical-module-artifact-id-v1";
  private static final String MODULE_ARTIFACT_ROOT_DOMAIN = "canonical-module-artifact-root-v1";
  private static final String MODULE_RECEIPT_ID_DOMAIN = "canonical-module-receipt-id-v1";
  private static final String ENTRY_EVIDENCE_TYPE = "ENTRY_EVIDENCE";
  private static final String ENTRY_EVIDENCE_SCHEMA = "entry-evidence-v1";
  private static final String ENTRY_EVIDENCE_V2_SCHEMA = "entry-evidence-v2";
  private static final String ENTRY_EVIDENCE_INDEX_TYPE = "ENTRY_EVIDENCE_INDEX";
  private static final String ENTRY_EVIDENCE_INDEX_SCHEMA = "entry-evidence-index-v1";
  private static final String ENTRY_EVIDENCE_INDEX_V2_SCHEMA = "entry-evidence-index-v2";
  private static final String FRONTEND_EVIDENCE_COVERAGE_TYPE = "FRONTEND_EVIDENCE_COVERAGE";
  private static final String FRONTEND_EVIDENCE_COVERAGE_SCHEMA = "frontend-evidence-coverage-v1";
  private static final String FRONTEND_EVIDENCE_COVERAGE_V2_SCHEMA =
      "frontend-evidence-coverage-v2";
  private static final String ENTRY_EVIDENCE_INDEX_FILE = "entry-evidence-index.json";
  private static final String FRONTEND_EVIDENCE_COVERAGE_FILE = "frontend-coverage.jsonl";
  private static final String ENTRY_EVIDENCE_FILE_PLACEHOLDER = "<entry-evidence-file>";
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Comparator<String> UTF8_ORDER =
      AtomicCanonicalPublicationEngine::compareUtf8;

  private final FileSystemRunStoreHandle runStore;
  private final CanonicalJsonCodec canonicalJson;
  private final CanonicalArtifactPolicyRegistry artifactPolicies;
  private final ArtifactStoreLimits limits;

  AtomicCanonicalPublicationEngine(
      FileSystemRunStoreHandle runStore,
      CanonicalJsonCodec canonicalJson,
      CanonicalArtifactPolicyRegistry artifactPolicies,
      ArtifactStoreLimits limits) {
    this.runStore = runStore;
    this.canonicalJson = canonicalJson;
    this.artifactPolicies = artifactPolicies;
    this.limits = limits;
  }

  InstalledModulePublication installModule(ModuleInstallRequest request) {
    ValidatedModuleInstall validated = validateInstallRequest(request);
    try {
      Path parent = createModuleParent(validated.request().address());
      String moduleName = moduleDirectoryName(validated.request().address());
      Path destination = parent.resolve(moduleName);
      if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
        requireDirectoryWithoutLinks(destination);
        return reopenEquivalentOrRejectCollision(validated);
      }
      Path staging = Files.createTempDirectory(parent, moduleName + ".staging-");
      try {
        writePublication(staging, validated);
        verifyPublicationAgainstValidatedInput(staging, validated);
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
          throw collision();
        }
        moveAtomically(staging, destination);
      } finally {
        deleteIfStillPresent(staging);
      }
      return new InstalledModulePublication(
          validated.reference(), ModuleInstallDisposition.INSTALLED, validated.descriptors());
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException failure) {
      throw new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
    }
  }

  CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
    return artifactPolicies.resolve(key);
  }

  ReopenedModulePublication reopenModule(ModulePublicationReference reference) {
    if (reference == null) {
      throw new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
    }
    try {
      return reopenFromDirectory(existingModuleDirectory(reference.address()), reference);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException failure) {
      throw invalidPublication();
    }
  }

  CanonicalModuleArtifactStore.PublicationBytesVerification verifyPublicationBytes(
      ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
    try {
      if (reference == null || selectedPayloadFileNames == null) {
        throw invalidPublication();
      }
      Set<String> selected = Set.copyOf(selectedPayloadFileNames);
      Path directory = existingModuleDirectory(reference.address());
      ReceiptBytes receiptBytes = readReceipt(directory);
      ModuleReceipt receipt = receiptBytes.receipt();
      if (!artifactPolicies.reference().equals(receipt.controls().artifactPolicyRegistryRef())) {
        throw policyMismatch();
      }
      validateReceiptIdentity(receiptBytes, reference);
      List<ArtifactDescriptor> descriptors = receipt.payloadArtifacts();
      requireExpectedPayloadSet(receipt.address(), receipt.moduleVersion(), descriptors, false);
      validateDescriptorPolicies(receipt, descriptors);
      if (!moduleArtifactRoot(descriptors).equals(receipt.moduleArtifactRoot())) {
        throw invalidPublication();
      }
      requireExactDirectoryContents(directory, descriptors);
      Set<String> remaining = new HashSet<>(selected);
      List<ArtifactDescriptor> checked = new ArrayList<>();
      for (ArtifactDescriptor descriptor : descriptors) {
        if (remaining.remove(descriptor.fileName())) {
          verifyPayloadBytes(directory.resolve(descriptor.fileName()), descriptor);
          checked.add(descriptor);
        }
      }
      if (!remaining.isEmpty()) {
        throw invalidPublication();
      }
      return new CanonicalModuleArtifactStore.PublicationBytesVerification(receipt, checked);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException | RuntimeException failure) {
      throw invalidPublication();
    }
  }

  CanonicalModuleArtifactStore.VerifiedPublicationBytes readVerifiedPublicationBytes(
      ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
    try {
      CanonicalModuleArtifactStore.PublicationBytesVerification verified =
          verifyPublicationBytes(reference, selectedPayloadFileNames);
      Path directory = existingModuleDirectory(reference.address());
      List<CanonicalModuleArtifactStore.VerifiedPayloadBytes> selected = new ArrayList<>();
      long verifiedBytes = 0, capturedBytes = 0;
      for (ArtifactDescriptor descriptor : verified.checkedPayloads()) {
        verifiedBytes = Math.addExact(verifiedBytes, descriptor.sizeBytes());
        Path path = directory.resolve(descriptor.fileName());
        BasicFileAttributes before = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!before.isRegularFile() || before.isSymbolicLink()
            || before.size() != descriptor.sizeBytes() || descriptor.sizeBytes() > Integer.MAX_VALUE)
          throw invalidPublication();
        byte[] bytes;
        try (InputStream input = Files.newInputStream(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
          bytes = input.readNBytes((int) descriptor.sizeBytes());
          if (bytes.length != descriptor.sizeBytes() || input.read() != -1) throw invalidPublication();
        }
        BasicFileAttributes after = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!after.isRegularFile() || after.isSymbolicLink() || after.size() != descriptor.sizeBytes()
            || !Objects.equals(before.fileKey(), after.fileKey())
            || !before.lastModifiedTime().equals(after.lastModifiedTime())
            || !sha256Hex(bytes).equals(descriptor.sha256().value())) throw invalidPublication();
        capturedBytes = Math.addExact(capturedBytes, bytes.length);
        selected.add(new CanonicalModuleArtifactStore.VerifiedPayloadBytes(descriptor, ImmutableBytes.copyOf(bytes)));
      }
      return new CanonicalModuleArtifactStore.VerifiedPublicationBytes(verified.receipt(), selected, verifiedBytes, capturedBytes);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException | RuntimeException failure) {
      throw invalidPublication();
    }
  }

  <T> CanonicalModuleArtifactStore.VerifiedPayloadVisits<T> visitVerifiedPayloads(
      ModulePublicationReference reference, Set<String> selectedPayloadFileNames,
      CanonicalModuleArtifactStore.PayloadStreamVisitor<T> visitor) {
    Objects.requireNonNull(visitor, "payload visitor");
    try {
      var verified = verifyPublicationBytes(reference, selectedPayloadFileNames);
      Path directory = existingModuleDirectory(reference.address());
      List<CanonicalModuleArtifactStore.VerifiedPayloadVisit<T>> values = new ArrayList<>();
      long verifiedBytes = 0, streamedBytes = 0;
      for (ArtifactDescriptor descriptor : verified.checkedPayloads()) {
        verifiedBytes = Math.addExact(verifiedBytes, descriptor.sizeBytes());
        Path path = directory.resolve(descriptor.fileName());
        BasicFileAttributes before = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!before.isRegularFile() || before.isSymbolicLink() || before.size() != descriptor.sizeBytes()) throw invalidPublication();
        MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException(unavailable); }
        CountingDigestStream counted;
        T value;
        try (InputStream raw = Files.newInputStream(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
          counted = new CountingDigestStream(new java.security.DigestInputStream(raw, digest));
          InputStream visitorStream = new java.io.FilterInputStream(counted) {
            @Override public void close() {}
            @Override public long skip(long n) throws IOException {
              long skipped = 0; byte[] buffer = new byte[8192];
              while (skipped < n) { int read = read(buffer, 0, (int) Math.min(buffer.length, n - skipped)); if (read < 0) break; skipped += read; }
              return skipped;
            }
            @Override public boolean markSupported() { return false; }
            @Override public void reset() throws IOException { throw new IOException("mark unsupported"); }
          };
          value = visitor.visit(descriptor, visitorStream);
          byte[] buffer = new byte[8192];
          while (counted.read(buffer) != -1) { }
        }
        BasicFileAttributes after = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!after.isRegularFile() || after.isSymbolicLink() || after.size() != descriptor.sizeBytes()
            || !Objects.equals(before.fileKey(), after.fileKey()) || !before.lastModifiedTime().equals(after.lastModifiedTime())
            || counted.count != descriptor.sizeBytes() || !HexFormat.of().formatHex(digest.digest()).equals(descriptor.sha256().value())) throw invalidPublication();
        streamedBytes = Math.addExact(streamedBytes, counted.count);
        values.add(new CanonicalModuleArtifactStore.VerifiedPayloadVisit<>(descriptor, value));
      }
      return new CanonicalModuleArtifactStore.VerifiedPayloadVisits<>(verified.receipt(), values, verifiedBytes, streamedBytes);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException | ArithmeticException failure) {
      throw invalidPublication();
    }
  }

  private static final class CountingDigestStream extends java.io.FilterInputStream {
    private long count;
    private CountingDigestStream(InputStream input) { super(input); }
    @Override public int read() throws IOException { int value = in.read(); if (value >= 0) count++; return value; }
    @Override public int read(byte[] bytes, int offset, int length) throws IOException {
      int size = in.read(bytes, offset, length); if (size > 0) count += size; return size;
    }
  }

  private void validateDescriptorPolicies(
      ModuleReceipt receipt, List<ArtifactDescriptor> descriptors) {
    requireNonNegativeLimits();
    if (receipt.moduleVersion().isBlank()) {
      throw invalidPublication();
    }
    long totalBytes = 0;
    for (ArtifactDescriptor descriptor : descriptors) {
      CanonicalModulePayload metadata =
          new CanonicalModulePayload(
              descriptor.fileName(),
              descriptor.artifactType(),
              descriptor.schemaVersion(),
              descriptor.artifactId(),
              descriptor.mediaType(),
              null);
      ModuleArtifactContract contract = moduleArtifactContract(metadata);
      if (!(isEntryEvidencePayload(metadata)
              ? isEntryEvidenceFileName(descriptor.fileName())
              : contract.fileName().equals(descriptor.fileName()))
          || (!contract.addressFor(receipt.address().runId()).equals(receipt.address())
              && !isJavaCodeIndexGraphEnhancement(receipt.address(), metadata))) {
        throw invalidPublication();
      }
      ModuleInstallRequest request =
          new ModuleInstallRequest(
              receipt.address(),
              receipt.moduleVersion(),
              receipt.upstreamArtifacts(),
              receipt.controls(),
              receipt.status(),
              receipt.gapRefs(),
              List.of(metadata));
      requireVerifiedSourceInventoryModuleVersion(request, metadata);
      CanonicalArtifactPolicy policy =
          artifactPolicies.resolve(
              new ArtifactPolicyKey(descriptor.artifactType(), descriptor.schemaVersion()));
      if (policy.envelopeKind() != contract.envelopeKind()
          || policy.mediaType() != descriptor.mediaType()
          || !descriptor.artifactId().value().startsWith(policy.artifactIdPrefix() + ":")
          || descriptor.sizeBytes() > limits.maxArtifactBytes()) {
        throw invalidPublication();
      }
      totalBytes = Math.addExact(totalBytes, descriptor.sizeBytes());
      if (totalBytes > limits.maxPublicationBytes()) {
        throw invalidPublication();
      }
    }
  }

  private void verifyPayloadBytes(Path path, ArtifactDescriptor descriptor) throws IOException {
    verifyPayloadBytes(path, descriptor, null);
  }

  private void verifyPayloadBytes(
      Path path, ArtifactDescriptor descriptor, ImmutableBytes expectedBytes) throws IOException {
    BasicFileAttributes before =
        Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    if (!before.isRegularFile()
        || before.isSymbolicLink()
        || before.size() != descriptor.sizeBytes()) {
      throw invalidPublication();
    }
    MessageDigest digest;
    try {
      digest = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
    long length = 0;
    try (InputStream input =
            Files.newInputStream(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        InputStream expected =
            expectedBytes == null ? InputStream.nullInputStream() : expectedBytes.openStream()) {
      byte[] buffer = new byte[8192];
      byte[] comparison = expectedBytes == null ? null : new byte[buffer.length];
      int count;
      while ((count = input.read(buffer)) != -1) {
        length = Math.addExact(length, count);
        if (length > descriptor.sizeBytes()) {
          throw invalidPublication();
        }
        if (comparison != null
            && (expected.readNBytes(comparison, 0, count) != count
                || !Arrays.equals(buffer, 0, count, comparison, 0, count))) {
          throw invalidPublication();
        }
        digest.update(buffer, 0, count);
      }
      if (expectedBytes != null && expected.read() != -1) {
        throw invalidPublication();
      }
    }
    BasicFileAttributes after =
        Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    if (!after.isRegularFile()
        || after.isSymbolicLink()
        || after.size() != descriptor.sizeBytes()
        || !Objects.equals(before.fileKey(), after.fileKey())
        || !before.lastModifiedTime().equals(after.lastModifiedTime())
        || length != descriptor.sizeBytes()
        || !HexFormat.of().formatHex(digest.digest()).equals(descriptor.sha256().value())) {
      throw invalidPublication();
    }
  }

  private InstalledModulePublication reopenEquivalentOrRejectCollision(
      ValidatedModuleInstall validated) {
    try {
      verifyPublicationAgainstValidatedInput(
          existingModuleDirectory(validated.reference().address()), validated);
      return new InstalledModulePublication(
          validated.reference(),
          ModuleInstallDisposition.ALREADY_INSTALLED,
          validated.descriptors());
    } catch (ArtifactStoreException | IOException failure) {
      throw collision();
    }
  }

  private ValidatedModuleInstall validateInstallRequest(ModuleInstallRequest request) {
    try {
      if (request == null
          || request.address() == null
          || request.moduleVersion() == null
          || request.moduleVersion().isBlank()
          || request.upstreamArtifacts() == null
          || request.controls() == null
          || request.status() == null
          || request.gapRefs() == null
          || request.payloads() == null
          || request.payloads().isEmpty()
          || request.payloads().size() > limits.maxPayloadFiles()) {
        throw invalidInstall();
      }
      if (isRetiredProducerAddress(request.address())) {
        throw invalidInstall();
      }
      requireNonNegativeLimits();
      if (!artifactPolicies.reference().equals(request.controls().artifactPolicyRegistryRef())) {
        throw policyMismatch();
      }
      requireStrictReferences(request.upstreamArtifacts());
      requireStrictStrings(request.gapRefs());
      requireStrictPayloadFileOrder(request.payloads());
      List<ArtifactDescriptor> descriptors = new ArrayList<>();
      EntryEvidenceValidation entryEvidence = new EntryEvidenceValidation();
      long totalBytes = 0L;
      for (CanonicalModulePayload payload : request.payloads()) {
        ArtifactDescriptor descriptor = validatePayload(request, payload, entryEvidence);
        totalBytes = Math.addExact(totalBytes, descriptor.sizeBytes());
        if (descriptor.sizeBytes() > limits.maxArtifactBytes()
            || totalBytes > limits.maxPublicationBytes()) {
          throw invalidInstall();
        }
        descriptors.add(descriptor);
      }
      descriptors.sort(Comparator.comparing(ArtifactDescriptor::fileName, UTF8_ORDER));
      requireUniqueFileNamesAndArtifactIds(descriptors);
      requireExpectedPayloadSet(request.address(), request.moduleVersion(), descriptors, true);
      requireEntryEvidencePayloadSet(request.address(), entryEvidence);
      if (descriptors.size() + 1 > limits.maxDirectoryEntries()) {
        throw invalidInstall();
      }
      ModuleArtifactRoot root = moduleArtifactRoot(descriptors);
      ModuleReceipt receipt = receiptFor(request, descriptors, root);
      ImmutableBytes receiptBytes = canonicalJson.encodeCanonical(receiptNode(receipt, false));
      ModuleReceiptId receiptId =
          new ModuleReceiptId(
              "module-receipt:"
                  + sha256Hex(
                      concatenate(
                          frame(MODULE_RECEIPT_ID_DOMAIN), frame(receiptBytes.copyToByteArray()))));
      ModuleReceipt completedReceipt =
          new ModuleReceipt(
              receipt.schemaVersion(),
              receiptId,
              receipt.address(),
              receipt.moduleVersion(),
              receipt.upstreamArtifacts(),
              receipt.controls(),
              receipt.status(),
              receipt.payloadArtifacts(),
              receipt.moduleArtifactRoot(),
              receipt.gapRefs());
      ImmutableBytes completedReceiptBytes =
          canonicalJson.encodeCanonical(receiptNode(completedReceipt, true));
      ModulePublicationReference reference =
          new ModulePublicationReference(
              request.address(),
              root,
              receiptId,
              new Sha256Digest(sha256Hex(completedReceiptBytes.copyToByteArray())));
      return new ValidatedModuleInstall(
          request, descriptors, completedReceipt, completedReceiptBytes, reference);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (RuntimeException failure) {
      throw invalidInstall();
    }
  }

  /** Old payload shapes remain reopenable, but their producer addresses cannot install new data. */
  private static boolean isRetiredProducerAddress(ModulePublicationAddress address) {
    if (!(address instanceof AnalysisStepModuleAddress module)) {
      return false;
    }
    return switch (module.analysisStepKey()) {
      case PROGRAM_GRAPHS -> module.moduleNumber() >= 1 && module.moduleNumber() <= 6;
      case PROVEN_CODE_FACTS -> module.moduleNumber() >= 1 && module.moduleNumber() <= 3;
      case BUSINESS_FLOWS -> module.moduleNumber() >= 1 && module.moduleNumber() <= 3;
      case FLOW_INTERPRETATION -> module.moduleNumber() == 10;
      default -> false;
    };
  }

  private ArtifactDescriptor validatePayload(
      ModuleInstallRequest request, CanonicalModulePayload payload,
      EntryEvidenceValidation entryEvidence) {
    if (payload == null
        || payload.fileName() == null
        || payload.artifactType() == null
        || payload.schemaVersion() == null
        || payload.artifactId() == null
        || payload.mediaType() == null
        || payload.canonicalUtf8() == null) {
      throw invalidInstall();
    }
    ModuleArtifactContract contract = moduleArtifactContract(payload);
    if (!(isEntryEvidencePayload(payload)
            ? isEntryEvidenceFileName(payload.fileName())
            : contract.fileName().equals(payload.fileName()))
        || (!contract.addressFor(request.address().runId()).equals(request.address())
            && !isJavaCodeIndexGraphEnhancement(request.address(), payload))) {
      throw invalidInstall();
    }
    requireVerifiedSourceInventoryModuleVersion(request, payload);
    if (!artifactPolicies.reference().equals(request.controls().artifactPolicyRegistryRef())) {
      throw policyMismatch();
    }
    CanonicalArtifactPolicy policy =
        artifactPolicies.resolve(
            new ArtifactPolicyKey(payload.artifactType(), payload.schemaVersion()));
    if (policy.envelopeKind() != contract.envelopeKind()
        || policy.mediaType() != payload.mediaType()
        || payload.canonicalUtf8().size() > limits.maxArtifactBytes()) {
      throw policyMismatch();
    }
    JsonNode standaloneDocument = null;
    switch (policy.envelopeKind()) {
      case MODULE_ARTIFACT_JSON ->
          validateModuleArtifactEnvelope(request, payload, parseCanonicalPayload(payload), policy);
      case STANDALONE_JSON -> standaloneDocument = validateStandaloneJsonPayload(payload, policy);
      case CANONICAL_JSONL -> validateCanonicalJsonlArtifact(payload, policy);
      case RAW_UTF8 -> validateRawUtf8Artifact(payload, policy);
    }
    if (isEntryEvidencePayload(payload)) {
      entryEvidence.entryIds.add(
          requireEntryEvidenceFileIdentity(payload, entryEvidenceDocument(standaloneDocument)));
    } else if (isEntryEvidenceAddress(request.address())
        && ENTRY_EVIDENCE_INDEX_TYPE.equals(payload.artifactType())) {
      captureEntryEvidenceIndex(entryEvidence, entryEvidenceDocument(standaloneDocument));
    }
    return new ArtifactDescriptor(
        payload.fileName(),
        payload.artifactType(),
        payload.schemaVersion(),
        payload.artifactId(),
        payload.mediaType(),
        payload.canonicalUtf8().size(),
        new Sha256Digest(sha256Hex(payload.canonicalUtf8())));
  }

  private void validateModuleArtifactEnvelope(
      ModuleInstallRequest request,
      CanonicalModulePayload payload,
      JsonNode parsed,
      CanonicalArtifactPolicy policy) {
    if (!(parsed instanceof ObjectNode envelope)
        || !fieldNames(envelope)
            .equals(
                Set.of(
                    "schemaVersion",
                    "artifactType",
                    "artifactId",
                    "producer",
                    "upstreamArtifacts",
                    "controls",
                    "completion",
                    "payload"))
        || !payload.schemaVersion().equals(requiredText(envelope, "schemaVersion"))
        || !payload.artifactType().equals(requiredText(envelope, "artifactType"))
        || !payload.artifactId().value().equals(requiredText(envelope, "artifactId"))
        || envelope.get("payload") == null) {
      throw invalidInstall();
    }
    requireSameCanonicalJson(
        producerNode(request.address(), request.moduleVersion()), envelope.get("producer"));
    requireSameCanonicalJson(
        upstreamNode(request.upstreamArtifacts()), envelope.get("upstreamArtifacts"));
    requireSameCanonicalJson(controlsNode(request.controls()), envelope.get("controls"));
    requireSameCanonicalJson(
        completionNode(request.status(), request.gapRefs()), envelope.get("completion"));
    ObjectNode withoutArtifactId = JsonNodeFactory.instance.objectNode().setAll(envelope);
    withoutArtifactId.remove("artifactId");
    String expectedId =
        policy.artifactIdPrefix()
            + ":"
            + sha256Hex(
                concatenate(
                    frame(MODULE_ARTIFACT_ID_DOMAIN),
                    frame(payload.schemaVersion()),
                    frame(payload.artifactType()),
                    frame(canonicalJson.encodeCanonical(withoutArtifactId).copyToByteArray())));
    if (!expectedId.equals(payload.artifactId().value())) {
      throw invalidInstall();
    }
  }

  private JsonNode parseCanonicalPayload(CanonicalModulePayload payload) {
    try {
      return canonicalJson.parseCanonical(payload.canonicalUtf8());
    } catch (RuntimeException failure) {
      throw payloadNotCanonical();
    }
  }

  private void validateStandaloneJsonArtifact(
      CanonicalModulePayload payload, JsonNode parsed, CanonicalArtifactPolicy policy) {
    if (!(parsed instanceof ObjectNode document)
        || !payload.schemaVersion().equals(requiredTextForInstall(document, "schemaVersion"))
        || !payload.artifactType().equals(requiredTextForInstall(document, "artifactType"))
        || !payload.artifactId().value().equals(requiredTextForInstall(document, "artifactId"))) {
      throw invalidInstall();
    }
    ObjectNode withoutArtifactId = JsonNodeFactory.instance.objectNode().setAll(document);
    withoutArtifactId.remove("artifactId");
    String expectedId =
        policy.artifactIdPrefix()
            + ":"
            + sha256Hex(
                concatenate(
                    frame("canonical-standalone-json-artifact-id-v1"),
                    frame(payload.schemaVersion()),
                    frame(payload.artifactType()),
                    frame(canonicalJson.encodeCanonical(withoutArtifactId).copyToByteArray())));
    if (!expectedId.equals(payload.artifactId().value())) {
      throw invalidInstall();
    }
  }

  private JsonNode validateStandaloneJsonPayload(
      CanonicalModulePayload payload, CanonicalArtifactPolicy policy) {
    if (OntologyUsePublicationContract.isSharedManifestSchema(payload.schemaVersion())
        || OntologyUsePublicationContract.isSharedCatalogSchema(payload.schemaVersion())) {
      validateSharedUseEnvelope(payload, policy, false);
      return null;
    }
    if ("FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST".equals(payload.artifactType())
        && OntologyUsePublicationContract.matchesSchema("ontology-use-task-manifest-v2", payload.schemaVersion())) {
      validateSharedUseEnvelope(payload, policy, true);
      return null;
    }
    if (!hasNativeUseReadingEnvelope(payload)) {
      JsonNode document = parseCanonicalPayload(payload);
      validateStandaloneJsonArtifact(payload, document, policy);
      return document;
    }
    JsonNode strict = parseStrictPayload(payload);
    if (!(strict instanceof ObjectNode document)) {
      JsonNode parsed = parseCanonicalPayload(payload);
      validateStandaloneJsonArtifact(payload, parsed, policy);
      return parsed;
    }
    validateOntologyUseTaskManifest(payload, document, policy);
    return document;
  }

  /** Registered carriers are proved token by token; no global manifest tree is built. */
  private void validateSharedUseEnvelope(CanonicalModulePayload payload, CanonicalArtifactPolicy policy,
      boolean preserveLegacyNonObjectFailure) {
    SharedEnvelopeProof proof;
    try (InputStream input = payload.canonicalUtf8().openStream();
        InputStream original = payload.canonicalUtf8().openStream()) {
      var factory = com.fasterxml.jackson.core.JsonFactory.builder()
          .enable(com.fasterxml.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
      try (var parser = factory.createParser(input)) {
        SharedEnvelopeMatcher matcher = new SharedEnvelopeMatcher(original);
        if (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT) {
          if (!preserveLegacyNonObjectFailure) throw payloadNotCanonical();
          consumeSharedCanonicalValue(parser, matcher);
          if (parser.nextToken() != null || original.read() != -1) throw payloadNotCanonical();
          proof = new SharedEnvelopeProof(-1, -1, -1, 0, null, null, null);
        } else {
        matcher.write('{');
        String previous = null, artifactId = null, artifactType = null, schema = null;
        long idStart = -1, idEnd = -1;
        int fieldCount = 0, idIndex = -1;
        while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
          if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.FIELD_NAME) throw payloadNotCanonical();
          String name = parser.currentName();
          if (previous != null && UTF8_ORDER.compare(previous, name) >= 0) throw payloadNotCanonical();
          if (fieldCount > 0) matcher.write(',');
          long start = matcher.count;
          matcher.write(canonicalJson.encodeCanonical(JSON.getNodeFactory().textNode(name)).copyToByteArray());
          matcher.write(':'); parser.nextToken();
          if (Set.of("artifactId", "artifactType", "schemaVersion").contains(name)) {
            if (parser.currentToken() == com.fasterxml.jackson.core.JsonToken.VALUE_STRING) {
              String value = parser.getText();
              if ("artifactId".equals(name)) artifactId = value;
              else if ("artifactType".equals(name)) artifactType = value;
              else schema = value;
            } else if (!preserveLegacyNonObjectFailure) throw payloadNotCanonical();
          }
          consumeSharedCanonicalValue(parser, matcher);
          if ("artifactId".equals(name)) { idStart = start; idEnd = matcher.count; idIndex = fieldCount; }
          previous = name; fieldCount++;
        }
        matcher.write('}');
        if (parser.nextToken() != null || original.read() != -1) throw payloadNotCanonical();
        proof = new SharedEnvelopeProof(idStart, idEnd, idIndex, fieldCount, artifactId, artifactType, schema);
        }
      }
    } catch (IOException | RuntimeException failure) { throw payloadNotCanonical(); }
    if (proof.idIndex() < 0 || !payload.artifactId().value().equals(proof.artifactId())
        || !payload.artifactType().equals(proof.artifactType()) || !payload.schemaVersion().equals(proof.schema()))
      throw invalidInstall();
    long removalStart = proof.idStart(), removalEnd = proof.idEnd();
    if (proof.fieldCount() > 1) {
      if (proof.idIndex() < proof.fieldCount() - 1) removalEnd++;
      else removalStart--;
    }
    MessageDigest digest;
    try { digest = MessageDigest.getInstance("SHA-256"); }
    catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    digest.update(frame("canonical-standalone-json-artifact-id-v1"));
    digest.update(frame(payload.schemaVersion())); digest.update(frame(payload.artifactType()));
    digest.update(ByteBuffer.allocate(Long.BYTES)
        .putLong(payload.canonicalUtf8().size() - (removalEnd - removalStart)).array());
    try (InputStream input = payload.canonicalUtf8().openStream()) {
      byte[] buffer = new byte[16 * 1024]; long position = 0; int read;
      while ((read = input.read(buffer)) != -1) {
        int before = (int) Math.max(0, Math.min(read, removalStart - position));
        if (before > 0) digest.update(buffer, 0, before);
        int after = (int) Math.max(0, Math.min(read, removalEnd - position));
        if (after < read) digest.update(buffer, after, read - after);
        position += read;
      }
    } catch (IOException failure) { throw payloadNotCanonical(); }
    String expected = policy.artifactIdPrefix() + ":" + HexFormat.of().formatHex(digest.digest());
    if (!expected.equals(payload.artifactId().value())) throw invalidInstall();
  }

  private void consumeSharedCanonicalValue(com.fasterxml.jackson.core.JsonParser parser,
      SharedEnvelopeMatcher matcher) throws IOException {
    var token = parser.currentToken();
    if (token == com.fasterxml.jackson.core.JsonToken.START_OBJECT) {
      matcher.write('{'); String previous = null; int fields = 0;
      while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
        if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.FIELD_NAME) throw payloadNotCanonical();
        String name = parser.currentName();
        if (previous != null && UTF8_ORDER.compare(previous, name) >= 0) throw payloadNotCanonical();
        if (fields++ > 0) matcher.write(',');
        matcher.write(canonicalJson.encodeCanonical(JSON.getNodeFactory().textNode(name)).copyToByteArray());
        matcher.write(':'); parser.nextToken(); consumeSharedCanonicalValue(parser, matcher); previous = name;
      }
      matcher.write('}');
    } else if (token == com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
      matcher.write('['); int items = 0;
      while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
        if (items++ > 0) matcher.write(','); consumeSharedCanonicalValue(parser, matcher);
      }
      matcher.write(']');
    } else {
      JsonNode scalar = switch (token) {
        case VALUE_STRING -> JSON.getNodeFactory().textNode(parser.getText());
        case VALUE_NUMBER_INT -> JSON.getNodeFactory().numberNode(parser.getBigIntegerValue());
        case VALUE_TRUE -> JSON.getNodeFactory().booleanNode(true);
        case VALUE_FALSE -> JSON.getNodeFactory().booleanNode(false);
        case VALUE_NULL -> JSON.getNodeFactory().nullNode();
        default -> throw payloadNotCanonical();
      };
      matcher.write(canonicalJson.encodeCanonical(scalar).copyToByteArray());
    }
  }

  private static final class SharedEnvelopeMatcher extends java.io.OutputStream {
    private final InputStream original;
    private long count;
    SharedEnvelopeMatcher(InputStream original) { this.original = original; }
    @Override public void write(int value) throws IOException {
      if (original.read() != (value & 0xff)) throw payloadNotCanonical(); count++;
    }
    @Override public void write(byte[] bytes, int offset, int length) throws IOException {
      byte[] buffer = new byte[Math.min(length, 16 * 1024)];
      for (int position = offset; position < offset + length;) {
        int amount = Math.min(buffer.length, offset + length - position);
        if (original.readNBytes(buffer, 0, amount) != amount) throw payloadNotCanonical();
        for (int index = 0; index < amount; index++)
          if (buffer[index] != bytes[position + index]) throw payloadNotCanonical();
        position += amount; count += amount;
      }
    }
  }

  private record SharedEnvelopeProof(long idStart, long idEnd, int idIndex, int fieldCount,
      String artifactId, String artifactType, String schema) {}

  private static boolean hasNativeUseReadingEnvelope(CanonicalModulePayload payload) {
    return ("FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST".equals(payload.artifactType())
        && ("ontology-use-task-manifest-v1".equals(payload.schemaVersion())
            || OntologyUsePublicationContract.matchesSchema("ontology-use-task-manifest-v2", payload.schemaVersion())))
        || ("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG".equals(payload.artifactType())
            && OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", payload.schemaVersion()));
  }

  private JsonNode parseStrictPayload(CanonicalModulePayload payload) {
    try {
      return canonicalJson.parseStrictJson(payload.canonicalUtf8());
    } catch (RuntimeException failure) {
      throw payloadNotCanonical();
    }
  }

  private void validateOntologyUseTaskManifest(
      CanonicalModulePayload payload, ObjectNode document, CanonicalArtifactPolicy policy) {
    OntologyUseTaskManifestProof proof;
    try {
      proof = proveCanonicalOntologyUseTaskManifest(document, payload);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (RuntimeException failure) {
      throw payloadNotCanonical();
    }
    if (!payload.schemaVersion().equals(requiredTextForInstall(document, "schemaVersion"))
        || !payload.artifactType().equals(requiredTextForInstall(document, "artifactType"))
        || !payload.artifactId().value().equals(requiredTextForInstall(document, "artifactId"))
        || proof.artifactIdField() == null) {
      throw invalidInstall();
    }
    String expectedId =
        policy.artifactIdPrefix()
            + ":"
            + ontologyUseTaskManifestArtifactIdWithoutArtifactId(
                payload.schemaVersion(), payload.artifactType(), proof);
    if (!expectedId.equals(payload.artifactId().value())) {
      throw invalidInstall();
    }
  }

  private OntologyUseTaskManifestProof proveCanonicalOntologyUseTaskManifest(
      ObjectNode document, CanonicalModulePayload payload) {
    byte[] raw = payload.canonicalUtf8().copyToByteArray();
    OntologyUseTaskManifestByteMatcher matcher = new OntologyUseTaskManifestByteMatcher(raw);
    List<OntologyUseTaskManifestRootField> fields = new ArrayList<>();
    document
        .fields()
        .forEachRemaining(
            field ->
                fields.add(new OntologyUseTaskManifestRootField(field.getKey(), field.getValue())));
    fields.sort(Comparator.comparing(OntologyUseTaskManifestRootField::name, UTF8_ORDER));

    matcher.consume((byte) '{');
    OntologyUseTaskManifestArtifactIdField artifactIdField = null;
    for (int index = 0; index < fields.size(); index++) {
      if (index > 0) {
        matcher.consume((byte) ',');
      }
      int fieldStart = matcher.offset();
      OntologyUseTaskManifestRootField field = fields.get(index);
      matcher.consume(
          canonicalJson
              .encodeCanonical(JSON.getNodeFactory().textNode(field.name()))
              .copyToByteArray());
      matcher.consume((byte) ':');
      consumeCanonicalRootValue(matcher, field);
      if ("artifactId".equals(field.name())) {
        artifactIdField =
            new OntologyUseTaskManifestArtifactIdField(
                fieldStart, matcher.offset(), index, fields.size());
      }
    }
    matcher.consume((byte) '}');
    matcher.requireComplete();
    return new OntologyUseTaskManifestProof(raw, artifactIdField);
  }

  private void consumeCanonicalRootValue(
      OntologyUseTaskManifestByteMatcher matcher, OntologyUseTaskManifestRootField field) {
    if ("nativeManifestV1".equals(field.name())
        && field.value() instanceof ObjectNode nativeManifest) {
      List<OntologyUseTaskManifestRootField> nested = new ArrayList<>();
      nativeManifest
          .fields()
          .forEachRemaining(
              entry ->
                  nested.add(
                      new OntologyUseTaskManifestRootField(entry.getKey(), entry.getValue())));
      nested.sort(Comparator.comparing(OntologyUseTaskManifestRootField::name, UTF8_ORDER));
      matcher.consume((byte) '{');
      for (int index = 0; index < nested.size(); index++) {
        if (index > 0) matcher.consume((byte) ',');
        OntologyUseTaskManifestRootField item = nested.get(index);
        matcher.consume(
            canonicalJson
                .encodeCanonical(JSON.getNodeFactory().textNode(item.name()))
                .copyToByteArray());
        matcher.consume((byte) ':');
        consumeCanonicalRootValue(matcher, item);
      }
      matcher.consume((byte) '}');
      return;
    }
    if ("tasks".equals(field.name()) && field.value() instanceof ArrayNode tasks) {
      matcher.consume((byte) '[');
      for (int index = 0; index < tasks.size(); index++) {
        if (index > 0) {
          matcher.consume((byte) ',');
        }
        matcher.consume(canonicalJson.encodeCanonical(tasks.get(index)).copyToByteArray());
      }
      matcher.consume((byte) ']');
      return;
    }
    matcher.consume(canonicalJson.encodeCanonical(field.value()).copyToByteArray());
  }

  private static String ontologyUseTaskManifestArtifactIdWithoutArtifactId(
      String schemaVersion, String artifactType, OntologyUseTaskManifestProof proof) {
    OntologyUseTaskManifestArtifactIdField field = proof.artifactIdField();
    int removalStart;
    int removalEnd;
    if (field.fieldCount() == 1) {
      removalStart = field.fieldStart();
      removalEnd = field.fieldEnd();
    } else if (field.fieldIndex() < field.fieldCount() - 1) {
      removalStart = field.fieldStart();
      removalEnd = field.fieldEnd() + 1;
    } else {
      removalStart = field.fieldStart() - 1;
      removalEnd = field.fieldEnd();
    }
    byte[] raw = proof.raw();
    long unsignedLength = raw.length - (removalEnd - removalStart);
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(frame("canonical-standalone-json-artifact-id-v1"));
      digest.update(frame(schemaVersion));
      digest.update(frame(artifactType));
      digest.update(u64(unsignedLength));
      digest.update(raw, 0, removalStart);
      digest.update(raw, removalEnd, raw.length - removalEnd);
      return HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private record OntologyUseTaskManifestRootField(String name, JsonNode value) {}

  private record OntologyUseTaskManifestArtifactIdField(
      int fieldStart, int fieldEnd, int fieldIndex, int fieldCount) {}

  private record OntologyUseTaskManifestProof(
      byte[] raw, OntologyUseTaskManifestArtifactIdField artifactIdField) {}

  private static final class OntologyUseTaskManifestByteMatcher {

    private final byte[] raw;
    private int offset;

    private OntologyUseTaskManifestByteMatcher(byte[] raw) {
      this.raw = raw;
    }

    private int offset() {
      return offset;
    }

    private void consume(byte expected) {
      if (offset == raw.length || raw[offset] != expected) {
        throw payloadNotCanonical();
      }
      offset++;
    }

    private void consume(byte[] expected) {
      if (expected.length > raw.length - offset) {
        throw payloadNotCanonical();
      }
      for (int index = 0; index < expected.length; index++) {
        if (raw[offset + index] != expected[index]) {
          throw payloadNotCanonical();
        }
      }
      offset += expected.length;
    }

    private void requireComplete() {
      if (offset != raw.length) {
        throw payloadNotCanonical();
      }
    }
  }

  private void validateCanonicalJsonlArtifact(
      CanonicalModulePayload payload, CanonicalArtifactPolicy policy) {
    ImmutableBytes bytes = payload.canonicalUtf8();
    if (bytes.size() == 0) {
      if (!policy.emptyJsonlAllowed()) {
        throw invalidInstall();
      }
    } else {
      requireCanonicalJsonlLines(payload, bytes);
    }
    String expectedId =
        policy.artifactIdPrefix()
            + ":"
            + canonicalJsonlIdentityDigest(payload);
    if (!expectedId.equals(payload.artifactId().value())) {
      throw invalidInstall();
    }
  }

  private static String canonicalJsonlIdentityDigest(CanonicalModulePayload payload) {
    MessageDigest digest = sha256Digest();
    digest.update(frame("canonical-jsonl-artifact-id-v1"));
    digest.update(frame(payload.schemaVersion()));
    digest.update(frame(payload.artifactType()));
    digest.update(u64(payload.canonicalUtf8().size()));
    updateDigest(digest, payload.canonicalUtf8());
    return HexFormat.of().formatHex(digest.digest());
  }

  private void validateRawUtf8Artifact(
      CanonicalModulePayload payload, CanonicalArtifactPolicy policy) {
    byte[] bytes = payload.canonicalUtf8().copyToByteArray();
    if (bytes.length == 0
        || (bytes.length >= 3
            && bytes[0] == (byte) 0xef
            && bytes[1] == (byte) 0xbb
            && bytes[2] == (byte) 0xbf)) {
      throw invalidInstall();
    }
    try {
      StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes));
    } catch (CharacterCodingException invalidUtf8) {
      throw payloadNotCanonical();
    }
    String expectedId =
        policy.artifactIdPrefix()
            + ":"
            + sha256Hex(
                concatenate(
                    frame("canonical-raw-artifact-id-v1"),
                    frame(payload.schemaVersion()),
                    frame(payload.artifactType()),
                    frame(bytes)));
    if (!expectedId.equals(payload.artifactId().value())) {
      throw invalidInstall();
    }
  }

  private ModuleReceipt receiptFor(
      ModuleInstallRequest request, List<ArtifactDescriptor> descriptors, ModuleArtifactRoot root) {
    return new ModuleReceipt(
        RECEIPT_SCHEMA,
        null,
        request.address(),
        request.moduleVersion(),
        List.copyOf(request.upstreamArtifacts()),
        request.controls(),
        request.status(),
        List.copyOf(descriptors),
        root,
        List.copyOf(request.gapRefs()));
  }

  private void writePublication(Path staging, ValidatedModuleInstall validated) throws IOException {
    for (CanonicalModulePayload payload : validated.request().payloads()) {
      writeAndForce(staging.resolve(payload.fileName()), payload.canonicalUtf8());
    }
    writeAndForce(staging.resolve(RECEIPT_FILE_NAME), validated.receiptBytes());
    forceDirectory(staging);
  }

  private void verifyPublicationAgainstValidatedInput(
      Path directory, ValidatedModuleInstall validated) {
    try {
      // The private validated input already owns the canonical/identity/closure proof. Authenticate
      // every physical byte against it; do not build a second payload collection just to discard it.
      ReceiptBytes receiptBytes = readReceipt(directory);
      validateReceiptIdentity(receiptBytes, validated.reference());
      ModuleReceipt receipt = receiptBytes.receipt();
      if (!artifactPolicies.reference().equals(receipt.controls().artifactPolicyRegistryRef())
          || !receipt.payloadArtifacts().equals(validated.descriptors())) {
        throw invalidPublication();
      }
      validateDescriptorPolicies(receipt, receipt.payloadArtifacts());
      requireExpectedPayloadSet(
          receipt.address(), receipt.moduleVersion(), receipt.payloadArtifacts(), false);
      if (!moduleArtifactRoot(receipt.payloadArtifacts()).equals(receipt.moduleArtifactRoot())) {
        throw invalidPublication();
      }
      List<CanonicalModulePayload> originals = validated.request().payloads();
      for (int index = 0; index < validated.descriptors().size(); index++) {
        ArtifactDescriptor descriptor = validated.descriptors().get(index);
        CanonicalModulePayload original = originals.get(index);
        if (!descriptor.fileName().equals(original.fileName())
            || descriptor.sizeBytes() != original.canonicalUtf8().size()) {
          throw invalidPublication();
        }
        verifyPayloadBytes(
            directory.resolve(descriptor.fileName()), descriptor, original.canonicalUtf8());
      }
      requireExactDirectoryContents(directory, receipt.payloadArtifacts());
    } catch (IOException | RuntimeException failure) {
      throw invalidPublication();
    }
  }

  private ReopenedModulePublication reopenFromDirectory(
      Path directory, ModulePublicationReference reference) {
    try {
      ReceiptBytes receiptBytes = readReceipt(directory);
      ModuleReceipt receipt = receiptBytes.receipt();
      if (!artifactPolicies.reference().equals(receipt.controls().artifactPolicyRegistryRef())) {
        throw policyMismatch();
      }
      validateReceiptIdentity(receiptBytes, reference);
      EntryEvidenceValidation entryEvidence = new EntryEvidenceValidation();
      List<VerifiedCanonicalPayload> payloads = readVerifiedPayloads(directory, receipt, entryEvidence);
      List<ArtifactDescriptor> descriptors =
          payloads.stream().map(VerifiedCanonicalPayload::descriptor).toList();
      requireExpectedPayloadSet(receipt.address(), receipt.moduleVersion(), descriptors, false);
      requireEntryEvidencePayloadSet(receipt.address(), entryEvidence);
      if (!moduleArtifactRoot(descriptors).equals(receipt.moduleArtifactRoot())) {
        throw invalidPublication();
      }
      requireExactDirectoryContents(directory, descriptors);
      return new ReopenedModulePublication(reference, receipt, payloads);
    } catch (ArtifactStoreException failure) {
      throw failure;
    } catch (IOException | RuntimeException failure) {
      throw invalidPublication();
    }
  }

  private ReceiptBytes readReceipt(Path directory) throws IOException {
    Path receiptPath = directory.resolve(RECEIPT_FILE_NAME);
    if (!Files.isRegularFile(receiptPath, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(receiptPath)) {
      throw invalidPublication();
    }
    ImmutableBytes bytes = readBoundedFile(receiptPath, limits.maxPublicationBytes());
    ObjectNode node = requireObject(canonicalJson.parseCanonical(bytes));
    ModuleReceipt parsed = receiptFromNode(node);
    ImmutableBytes withoutId = canonicalJson.encodeCanonical(receiptNode(parsed, false));
    String expectedId =
        "module-receipt:"
            + sha256Hex(
                concatenate(frame(MODULE_RECEIPT_ID_DOMAIN), frame(withoutId.copyToByteArray())));
    if (!expectedId.equals(parsed.moduleReceiptId().value())) {
      throw invalidPublication();
    }
    if (parsed.payloadArtifacts().isEmpty()) {
      throw invalidPublication();
    }
    return new ReceiptBytes(parsed, bytes);
  }

  private void validateReceiptIdentity(
      ReceiptBytes receiptBytes, ModulePublicationReference reference) {
    ModuleReceipt receipt = receiptBytes.receipt();
    if (!receipt.address().equals(reference.address())
        || !receipt.moduleArtifactRoot().equals(reference.moduleArtifactRoot())
        || !receipt.moduleReceiptId().equals(reference.moduleReceiptId())) {
      throw invalidPublication();
    }
    if (!new Sha256Digest(sha256Hex(receiptBytes.canonicalUtf8().copyToByteArray()))
        .equals(reference.moduleReceiptSha256())) {
      throw invalidPublication();
    }
  }

  private List<VerifiedCanonicalPayload> readVerifiedPayloads(
      Path directory, ModuleReceipt receipt, EntryEvidenceValidation entryEvidence)
      throws IOException {
    List<VerifiedCanonicalPayload> result = new ArrayList<>();
    for (ArtifactDescriptor descriptor : receipt.payloadArtifacts()) {
      Path payloadPath = directory.resolve(descriptor.fileName());
      if (!Files.isRegularFile(payloadPath, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(payloadPath)) {
        throw invalidPublication();
      }
      ImmutableBytes bytes = readPayloadFile(payloadPath, descriptor);
      ArtifactDescriptor actual = validatePersistedDescriptor(receipt, descriptor, bytes, entryEvidence);
      result.add(new VerifiedCanonicalPayload(actual, bytes));
    }
    return List.copyOf(result);
  }

  private ArtifactDescriptor validatePersistedDescriptor(
      ModuleReceipt receipt, ArtifactDescriptor expected, ImmutableBytes bytes,
      EntryEvidenceValidation entryEvidence) {
    ModuleInstallRequest request =
        new ModuleInstallRequest(
            receipt.address(),
            receipt.moduleVersion(),
            receipt.upstreamArtifacts(),
            receipt.controls(),
            receipt.status(),
            receipt.gapRefs(),
            List.of(
                new CanonicalModulePayload(
                    expected.fileName(),
                    expected.artifactType(),
                    expected.schemaVersion(),
                    expected.artifactId(),
                    expected.mediaType(),
                    bytes)));
    ArtifactDescriptor actual;
    try {
      actual = validatePayload(request, request.payloads().get(0), entryEvidence);
    } catch (ArtifactStoreException failure) {
      throw invalidPublication();
    }
    if (!actual.equals(expected)) {
      throw invalidPublication();
    }
    return actual;
  }

  private void requireCanonicalJsonlLines(CanonicalModulePayload payload, ImmutableBytes bytes) {
    // The complete immutable payload remains authenticated; only one physical row is parsed
    // at a time. Do not retain parsed rows or make another whole-payload byte owner here.
    ByteArrayOutputStream row = new ByteArrayOutputStream();
    byte[] buffer = new byte[Math.min(16 * 1024, bytes.size())];
    boolean finalByteWasLf = false;
    try (InputStream input = bytes.openStream()) {
      int read;
      while ((read = input.read(buffer)) != -1) {
        if (read == 0) {
          continue;
        }
        int segmentStart = 0;
        for (int index = 0; index < read; index++) {
          if (buffer[index] != '\n') {
            continue;
          }
          row.write(buffer, segmentStart, index - segmentStart);
          if (row.size() == 0) {
            throw payloadNotCanonical();
          }
          JsonNode line =
              parseCanonicalPayload(
                  new CanonicalModulePayload(
                      payload.fileName(), payload.artifactType(), payload.schemaVersion(),
                      payload.artifactId(), payload.mediaType(),
                      ImmutableBytes.copyOf(row.toByteArray())));
          if (!(line instanceof ObjectNode)) {
            throw payloadNotCanonical();
          }
          row.reset();
          segmentStart = index + 1;
        }
        row.write(buffer, segmentStart, read - segmentStart);
        finalByteWasLf = buffer[read - 1] == '\n';
      }
    } catch (IOException impossible) {
      throw payloadNotCanonical();
    }
    if (!finalByteWasLf || row.size() != 0) {
      throw payloadNotCanonical();
    }
  }

  private ModuleReceipt receiptFromNode(ObjectNode node) {
    if (!fieldNames(node)
            .equals(
                Set.of(
                    "schemaVersion",
                    "moduleReceiptId",
                    "address",
                    "moduleVersion",
                    "upstreamArtifacts",
                    "controls",
                    "status",
                    "payloadArtifacts",
                    "moduleArtifactRoot",
                    "gapRefs"))
        || !RECEIPT_SCHEMA.equals(requiredText(node, "schemaVersion"))) {
      throw invalidPublication();
    }
    return new ModuleReceipt(
        RECEIPT_SCHEMA,
        ModuleReceiptId.parse(requiredText(node, "moduleReceiptId")),
        addressFromNode(requireObject(node.get("address"))),
        requiredText(node, "moduleVersion"),
        referencesFromNode(requireArray(node.get("upstreamArtifacts"))),
        controlsFromNode(requireObject(node.get("controls"))),
        ModuleCompletionStatus.valueOf(requiredText(node, "status")),
        descriptorsFromNode(requireArray(node.get("payloadArtifacts"))),
        ModuleArtifactRoot.parse(requiredText(node, "moduleArtifactRoot")),
        stringsFromNode(requireArray(node.get("gapRefs"))));
  }

  private ObjectNode receiptNode(ModuleReceipt receipt, boolean includeReceiptId) {
    ObjectNode node = JSON.createObjectNode();
    node.put("schemaVersion", receipt.schemaVersion());
    if (includeReceiptId) {
      node.put("moduleReceiptId", receipt.moduleReceiptId().value());
    }
    node.set("address", addressNode(receipt.address()));
    node.put("moduleVersion", receipt.moduleVersion());
    node.set("upstreamArtifacts", upstreamNode(receipt.upstreamArtifacts()));
    node.set("controls", controlsNode(receipt.controls()));
    node.put("status", receipt.status().name());
    node.set("payloadArtifacts", descriptorArray(receipt.payloadArtifacts()));
    node.put("moduleArtifactRoot", receipt.moduleArtifactRoot().value());
    node.set("gapRefs", stringArray(receipt.gapRefs()));
    return node;
  }

  private ObjectNode producerNode(ModulePublicationAddress address, String moduleVersion) {
    ObjectNode producer = JSON.createObjectNode();
    producer.set("address", addressNode(address));
    producer.put("moduleVersion", moduleVersion);
    return producer;
  }

  private ObjectNode addressNode(ModulePublicationAddress address) {
    ObjectNode node = JSON.createObjectNode();
    if (address instanceof AnalysisStepModuleAddress analysisStepAddress) {
      node.put("kind", "ANALYSIS_STEP");
      node.put("runId", analysisStepAddress.runId().value());
      node.put("analysisStepKey", analysisStepAddress.analysisStepKey().wireValue());
      node.put("moduleNumber", analysisStepAddress.moduleNumber());
      node.put("moduleKey", analysisStepAddress.moduleKey());
      return node;
    }
    throw invalidPublication();
  }

  private ModulePublicationAddress addressFromNode(ObjectNode node) {
    if (!fieldNames(node)
            .equals(Set.of("kind", "runId", "analysisStepKey", "moduleNumber", "moduleKey"))
        || !"ANALYSIS_STEP".equals(requiredText(node, "kind"))) {
      throw invalidPublication();
    }
    JsonNode number = node.get("moduleNumber");
    if (number == null || !number.canConvertToInt()) {
      throw invalidPublication();
    }
    return new AnalysisStepModuleAddress(
        AnalysisRunId.parse(requiredText(node, "runId")),
        AnalysisStepKey.parse(requiredText(node, "analysisStepKey")),
        number.intValue(),
        requiredText(node, "moduleKey"));
  }

  private ArrayNode upstreamNode(List<ArtifactReference> references) {
    ArrayNode node = JSON.createArrayNode();
    for (ArtifactReference reference : references) {
      node.addObject()
          .put("artifactId", reference.artifactId().value())
          .put("sha256", reference.sha256().value());
    }
    return node;
  }

  private List<ArtifactReference> referencesFromNode(ArrayNode node) {
    List<ArtifactReference> references = new ArrayList<>();
    for (JsonNode item : node) {
      ObjectNode object = requireObject(item);
      if (!fieldNames(object).equals(Set.of("artifactId", "sha256"))) {
        throw invalidPublication();
      }
      references.add(
          new ArtifactReference(
              ArtifactId.parse(requiredText(object, "artifactId")),
              Sha256Digest.parse(requiredText(object, "sha256"))));
    }
    requireStrictReferences(references);
    return List.copyOf(references);
  }

  private ObjectNode controlsNode(ArtifactControls controls) {
    ObjectNode node = JSON.createObjectNode();
    node.put("toolchainSha256", controls.toolchainSha256().value());
    node.put("profileSha256", controls.profileSha256().value());
    node.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    if (controls.promptBundleSha256() == null) {
      node.putNull("promptBundleSha256");
    } else {
      node.put("promptBundleSha256", controls.promptBundleSha256().value());
    }
    node.putObject("artifactPolicyRegistryRef")
        .put("artifactId", controls.artifactPolicyRegistryRef().artifactId().value())
        .put("sha256", controls.artifactPolicyRegistryRef().sha256().value());
    return node;
  }

  private ArtifactControls controlsFromNode(ObjectNode node) {
    if (!fieldNames(node)
        .equals(
            Set.of(
                "toolchainSha256",
                "profileSha256",
                "schemaBundleSha256",
                "promptBundleSha256",
                "artifactPolicyRegistryRef"))) {
      throw invalidPublication();
    }
    JsonNode prompt = node.get("promptBundleSha256");
    if (prompt == null || !(prompt.isNull() || prompt.isTextual())) {
      throw invalidPublication();
    }
    ObjectNode registry = requireObject(node.get("artifactPolicyRegistryRef"));
    if (!fieldNames(registry).equals(Set.of("artifactId", "sha256"))) {
      throw invalidPublication();
    }
    return new ArtifactControls(
        Sha256Digest.parse(requiredText(node, "toolchainSha256")),
        Sha256Digest.parse(requiredText(node, "profileSha256")),
        Sha256Digest.parse(requiredText(node, "schemaBundleSha256")),
        prompt.isNull() ? null : Sha256Digest.parse(prompt.textValue()),
        new ArtifactPolicyRegistryReference(
            ArtifactId.parse(requiredText(registry, "artifactId")),
            Sha256Digest.parse(requiredText(registry, "sha256"))));
  }

  private ObjectNode completionNode(ModuleCompletionStatus status, List<String> gapRefs) {
    ObjectNode node = JSON.createObjectNode();
    node.put("status", status.name());
    node.set("gapRefs", stringArray(gapRefs));
    node.putNull("failureRef");
    return node;
  }

  private ArrayNode descriptorArray(List<ArtifactDescriptor> descriptors) {
    ArrayNode array = JSON.createArrayNode();
    for (ArtifactDescriptor descriptor : descriptors) {
      array
          .addObject()
          .put("fileName", descriptor.fileName())
          .put("artifactType", descriptor.artifactType())
          .put("schemaVersion", descriptor.schemaVersion())
          .put("artifactId", descriptor.artifactId().value())
          .put("mediaType", descriptor.mediaType().wireValue())
          .put("sizeBytes", descriptor.sizeBytes())
          .put("sha256", descriptor.sha256().value());
    }
    return array;
  }

  private List<ArtifactDescriptor> descriptorsFromNode(ArrayNode array) {
    if (array.isEmpty()
        || array.size() > limits.maxPayloadFiles()
        || array.size() + 1 > limits.maxDirectoryEntries()) {
      throw invalidPublication();
    }
    List<ArtifactDescriptor> descriptors = new ArrayList<>();
    for (JsonNode item : array) {
      ObjectNode node = requireObject(item);
      if (!fieldNames(node)
          .equals(
              Set.of(
                  "fileName",
                  "artifactType",
                  "schemaVersion",
                  "artifactId",
                  "mediaType",
                  "sizeBytes",
                  "sha256"))) {
        throw invalidPublication();
      }
      JsonNode size = node.get("sizeBytes");
      if (size == null
          || !size.isIntegralNumber()
          || !size.canConvertToLong()
          || size.longValue() < 0) {
        throw invalidPublication();
      }
      descriptors.add(
          new ArtifactDescriptor(
              requiredText(node, "fileName"),
              requiredText(node, "artifactType"),
              requiredText(node, "schemaVersion"),
              ArtifactId.parse(requiredText(node, "artifactId")),
              CanonicalMediaType.parse(requiredText(node, "mediaType")),
              size.longValue(),
              Sha256Digest.parse(requiredText(node, "sha256"))));
    }
    requireStrictDescriptorOrder(descriptors);
    requireUniqueFileNamesAndArtifactIds(descriptors);
    return List.copyOf(descriptors);
  }

  private ArrayNode stringArray(List<String> strings) {
    ArrayNode array = JSON.createArrayNode();
    for (String value : strings) {
      array.add(value);
    }
    return array;
  }

  private List<String> stringsFromNode(ArrayNode array) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) {
      if (!value.isTextual()) {
        throw invalidPublication();
      }
      values.add(value.textValue());
    }
    requireStrictStrings(values);
    return List.copyOf(values);
  }

  private ModuleArtifactRoot moduleArtifactRoot(List<ArtifactDescriptor> descriptors) {
    byte[] bytes = frame(MODULE_ARTIFACT_ROOT_DOMAIN);
    bytes = concatenate(bytes, u32(descriptors.size()));
    for (ArtifactDescriptor descriptor : descriptors) {
      bytes = concatenate(bytes, frame(descriptorBytes(descriptor)));
    }
    return new ModuleArtifactRoot("module-root:" + sha256Hex(bytes));
  }

  private byte[] descriptorBytes(ArtifactDescriptor descriptor) {
    return concatenate(
        frame(descriptor.fileName()),
        frame(descriptor.artifactType()),
        frame(descriptor.schemaVersion()),
        frame(descriptor.artifactId().value()),
        frame(descriptor.mediaType().wireValue()),
        u64(descriptor.sizeBytes()),
        HexFormat.of().parseHex(descriptor.sha256().value()));
  }

  private Path createModuleParent(ModulePublicationAddress address) throws IOException {
    Path current = runStore.rootForStore();
    requireDirectoryWithoutLinks(current);
    for (String segment : moduleParentSegments(address)) {
      current = current.resolve(segment);
      createOrVerifyDirectoryWithoutLinks(current);
    }
    return current;
  }

  private Path existingModuleDirectory(ModulePublicationAddress address) throws IOException {
    Path current = runStore.rootForStore();
    requireDirectoryWithoutLinks(current);
    for (String segment : moduleParentSegments(address)) {
      current = current.resolve(segment);
      requireDirectoryWithoutLinks(current);
    }
    Path moduleDirectory = current.resolve(moduleDirectoryName(address));
    requireDirectoryWithoutLinks(moduleDirectory);
    return moduleDirectory;
  }

  private List<String> moduleParentSegments(ModulePublicationAddress address) {
    if (!(address instanceof AnalysisStepModuleAddress analysisStepAddress)) {
      throw invalidPublication();
    }
    return List.of(
        "runs",
        encodedSegment(analysisStepAddress.runId().value()),
        "steps",
        analysisStepAddress.analysisStepKey().directoryName(),
        "modules");
  }

  private String moduleDirectoryName(ModulePublicationAddress address) {
    if (!(address instanceof AnalysisStepModuleAddress analysisStepAddress)) {
      throw invalidPublication();
    }
    return String.format(
        Locale.ROOT,
        "%02d-%s",
        analysisStepAddress.moduleNumber(),
        analysisStepAddress.moduleKey());
  }

  private void createOrVerifyDirectoryWithoutLinks(Path directory) throws IOException {
    if (!Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) {
      try {
        Files.createDirectory(directory);
      } catch (java.nio.file.FileAlreadyExistsException ignored) {
        // Reinspect the directory below so a raced symlink or regular file is never followed.
      }
    }
    requireDirectoryWithoutLinks(directory);
  }

  private void requireDirectoryWithoutLinks(Path directory) {
    if (Files.isSymbolicLink(directory)
        || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
      throw invalidPublication();
    }
  }

  private void requireExactDirectoryContents(Path directory, List<ArtifactDescriptor> descriptors)
      throws IOException {
    Set<String> expected = new HashSet<>();
    expected.add(RECEIPT_FILE_NAME);
    for (ArtifactDescriptor descriptor : descriptors) {
      expected.add(descriptor.fileName());
    }
    try (Stream<Path> files = Files.list(directory)) {
      Set<String> actual = new HashSet<>();
      List<Path> entries = files.toList();
      if (entries.size() > limits.maxDirectoryEntries()) {
        throw invalidPublication();
      }
      for (Path file : entries) {
        if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
          throw invalidPublication();
        }
        Path fileName = file.getFileName();
        if (fileName == null) {
          throw invalidPublication();
        }
        actual.add(fileName.toString());
      }
      if (!actual.equals(expected)) {
        throw invalidPublication();
      }
    }
  }

  private void moveAtomically(Path source, Path destination) throws IOException {
    try {
      Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException failure) {
      throw new ArtifactStoreException("ATOMIC_MOVE_UNSUPPORTED");
    }
  }

  private void writeAndForce(Path path, ImmutableBytes bytes) throws IOException {
    try (FileChannel channel =
        FileChannel.open(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        InputStream input = bytes.openStream()) {
      byte[] scratch = new byte[Math.max(1, Math.min(16 * 1024, bytes.size()))];
      int read;
      while ((read = input.read(scratch)) != -1) {
        ByteBuffer buffer = ByteBuffer.wrap(scratch, 0, read);
        while (buffer.hasRemaining()) {
          channel.write(buffer);
        }
      }
      channel.force(true);
    }
  }

  private void forceDirectory(Path directory) throws IOException {
    try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
      channel.force(true);
    }
  }

  private void deleteIfStillPresent(Path path) {
    if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }
    try (Stream<Path> files = Files.walk(path)) {
      files.sorted(Comparator.reverseOrder()).forEach(this::deleteIgnoringFailure);
    } catch (IOException ignored) {
      // A staging residue is never addressed as a publication and is safe to leave for diagnostics.
    }
  }

  private void deleteIgnoringFailure(Path path) {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // A staging residue is not a successful publication.
    }
  }

  private void requireNonNegativeLimits() {
    if (limits.maxPayloadFiles() < 1
        || limits.maxArtifactBytes() < 0
        || limits.maxPublicationBytes() < 0
        || limits.maxDirectoryEntries() < 2) {
      throw invalidInstall();
    }
  }

  private static void requireStrictReferences(List<ArtifactReference> references) {
    ArtifactReference previous = null;
    for (ArtifactReference reference : references) {
      if (reference == null || (previous != null && compareReference(previous, reference) >= 0)) {
        throw invalidInstall();
      }
      previous = reference;
    }
  }

  private static void requireStrictStrings(List<String> values) {
    String previous = null;
    for (String value : values) {
      if (value == null
          || value.isBlank()
          || (previous != null && UTF8_ORDER.compare(previous, value) >= 0)) {
        throw invalidInstall();
      }
      previous = value;
    }
  }

  private static void requireStrictPayloadFileOrder(List<CanonicalModulePayload> payloads) {
    String previous = null;
    for (CanonicalModulePayload payload : payloads) {
      if (payload == null
          || payload.fileName() == null
          || (previous != null && UTF8_ORDER.compare(previous, payload.fileName()) >= 0)) {
        throw invalidInstall();
      }
      previous = payload.fileName();
    }
  }

  private static void requireUniqueFileNamesAndArtifactIds(List<ArtifactDescriptor> descriptors) {
    Set<String> fileNames = new HashSet<>();
    Set<ArtifactId> artifactIds = new HashSet<>();
    for (ArtifactDescriptor descriptor : descriptors) {
      if (descriptor == null
          || !fileNames.add(descriptor.fileName())
          || !artifactIds.add(descriptor.artifactId())) {
        throw invalidInstall();
      }
    }
  }

  private static void requireExpectedPayloadSet(
      ModulePublicationAddress address,
      String moduleVersion,
      List<ArtifactDescriptor> descriptors,
      boolean installRequest) {
    if (!(address instanceof AnalysisStepModuleAddress analysisStepAddress)) {
      throw installRequest ? invalidInstall() : invalidPublication();
    }
    if (analysisStepAddress.analysisStepKey() == AnalysisStepKey.APPLICATION_DISCOVERY
        && analysisStepAddress.moduleNumber() == 4 && "publish".equals(analysisStepAddress.moduleKey())) {
      boolean newFormat = descriptors.stream().anyMatch(descriptor -> descriptor.fileName().equals("capability-report.json")
          && descriptor.schemaVersion().equals("application-capabilities-from-admitted-classpath"));
      if (newFormat != "admitted-classpath-framework-discovery".equals(moduleVersion))
        throw installRequest ? invalidInstall() : invalidPublication();
    }
    List<String> expectedFileNames =
        switch (analysisStepAddress.analysisStepKey()) {
          case VERIFIED_SOURCE_INVENTORY ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    "request-admission".equals(analysisStepAddress.moduleKey())
                        ? List.of("admitted-source-request.json")
                        : null;
                case 2 ->
                    "source-index".equals(analysisStepAddress.moduleKey())
                        ? List.of("verified-source-index.json")
                        : null;
                case 3 ->
                    "publish".equals(analysisStepAddress.moduleKey())
                        ? verifiedSourceInventoryPublicationFiles(moduleVersion)
                        : null;
                default -> null;
              };
          case APPLICATION_DISCOVERY ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    "application-profile".equals(analysisStepAddress.moduleKey())
                        ? List.of("application-profile-draft.json")
                        : null;
                case 2 ->
                    "http-entry".equals(analysisStepAddress.moduleKey())
                        ? List.of("http-entry-discovery.json")
                        : null;
                case 3 ->
                    "mapper-catalog".equals(analysisStepAddress.moduleKey())
                        ? List.of("mapper-catalog-draft.json")
                        : null;
                case 4 ->
                    "publish".equals(analysisStepAddress.moduleKey())
                        ? List.of(
                            "application-profile.json",
                            "capability-report.json",
                            "entry-points.jsonl",
                            "mapper-catalog.jsonl")
                        : null;
                case 5 ->
                    "java-analysis-readiness".equals(analysisStepAddress.moduleKey())
                        ? List.of(
                            "java-analysis-readiness.json", "java-compilation-environment.json")
                        : null;
                case 6 ->
                    "frontend-http-discovery".equals(analysisStepAddress.moduleKey())
                        ? frontendHttpIndexPublicationFiles(moduleVersion, descriptors)
                        : null;
                default -> null;
              };
          case PROGRAM_GRAPHS ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    "code-structure".equals(analysisStepAddress.moduleKey())
                        ? List.of("code-structure-draft.json")
                        : null;
                case 2 ->
                    "call-graph".equals(analysisStepAddress.moduleKey())
                        ? List.of("call-graph-draft.json")
                        : null;
                case 3 ->
                    "control-flow".equals(analysisStepAddress.moduleKey())
                        ? List.of("control-flow-draft.json")
                        : null;
                case 4 ->
                    "data-flow".equals(analysisStepAddress.moduleKey())
                        ? List.of("data-flow-draft.json")
                        : null;
                case 5 ->
                    "evidence-graph".equals(analysisStepAddress.moduleKey())
                        ? List.of("evidence-graph-draft.json")
                        : null;
                case 6 ->
                    "publish".equals(analysisStepAddress.moduleKey())
                        ? List.of(
                            "call-graph.json",
                            "code-structure-graph.json",
                            "control-flow-graph.json",
                            "data-flow-graph.json",
                            "evidence-graph.json",
                            "graph-gaps.jsonl",
                            "graph-index.json")
                        : null;
                case 7 ->
                    "java-code-index".equals(analysisStepAddress.moduleKey())
                        ? javaCodeIndexPublicationFiles(descriptors)
                        : null;
                default -> null;
              };
          case PROVEN_CODE_FACTS ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    "candidates".equals(analysisStepAddress.moduleKey())
                        ? List.of("fact-candidate-set.json")
                        : null;
                case 2 ->
                    "proofs".equals(analysisStepAddress.moduleKey())
                        ? List.of("proof-decision-set.json")
                        : null;
                case 3 ->
                    "publish".equals(analysisStepAddress.moduleKey())
                        ? factPublicationFiles(descriptors)
                        : null;
                case 4 ->
                    "persistence-analysis".equals(analysisStepAddress.moduleKey())
                        ? persistenceMaterialPublicationFiles(moduleVersion, descriptors)
                        : null;
                default -> null;
              };
          case BUSINESS_FLOWS ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    "flow-compiler".equals(analysisStepAddress.moduleKey())
                        ? List.of("flow-compilation.json")
                        : null;
                case 2 ->
                    "capsule-projector".equals(analysisStepAddress.moduleKey())
                        ? List.of("capsule-projection.json")
                        : null;
                case 3 ->
                    "publish".equals(analysisStepAddress.moduleKey())
                        ? List.of(
                            "entry-dispositions.jsonl",
                            "evidence-capsules.jsonl",
                            "flow-coverage.json",
                            "flow-gaps.jsonl",
                            "flow-slices.json")
                        : null;
                case 4 ->
                    switch (analysisStepAddress.moduleKey()) {
                      case "code-reading-materials" -> List.of("code-reading-materials.jsonl");
                      case "entry-evidence" ->
                          entryEvidencePublicationFiles(moduleVersion, descriptors);
                      default -> null;
                    };
                default -> null;
              };
          case FLOW_INTERPRETATION ->
              switch (analysisStepAddress.moduleNumber()) {
                case 10 ->
                    "business-material-builder".equals(analysisStepAddress.moduleKey())
                        ? List.of("business-materials.jsonl")
                        : null;
                case 11 ->
                    "activity-explainer".equals(analysisStepAddress.moduleKey())
                        ? activityPublisherFiles(moduleVersion, descriptors)
                        : null;
                case 12 ->
                    "ontology-single-recognizer".equals(analysisStepAddress.moduleKey())
                        ? ontologyCheckpointFiles(moduleVersion, descriptors)
                        : null;
                default -> null;
              };
          case REPOSITORY_KNOWLEDGE ->
              switch (analysisStepAddress.moduleNumber()) {
                case 1 ->
                    switch (analysisStepAddress.moduleKey()) {
                      case "business-process-publisher" ->
                          businessProcessPublisherFiles(moduleVersion, descriptors);
                      case "process-explainer" ->
                          List.of(
                              "business-processes.jsonl",
                              "process-coverage.json",
                              "repository-business-knowledge.json");
                      default -> null;
                    };
                case 6 ->
                    "ontology-catalog-publisher".equals(analysisStepAddress.moduleKey())
                        ? ontologyCatalogFiles(moduleVersion, descriptors)
                        : null;
                default -> null;
              };
          case NINE_SECTION_DOCUMENT ->
              "business-report-publisher".equals(analysisStepAddress.moduleKey())
                      && analysisStepAddress.moduleNumber() == 1
                  ? List.of(
                      "business-report.json",
                      "document.md",
                      "report-validation.json",
                      "source-refs.jsonl")
                  : null;
          default -> null;
        };
    if (expectedFileNames == null
        || !descriptors.stream()
            .map(ArtifactDescriptor::fileName)
            .toList()
            .equals(expectedFileNames)) {
      throw installRequest ? invalidInstall() : invalidPublication();
    }
  }

  private static List<String> verifiedSourceInventoryPublicationFiles(String moduleVersion) {
    return switch (moduleVersion) {
      case "v2" -> List.of("source-input.json", "source-inventory.jsonl", "verified-snapshot.json");
      case "v3", SourcePreparationPublisher.SEMANTIC_PRODUCER ->
          List.of(
              "source-input.json",
              "source-inventory.jsonl",
              "source-issues.jsonl",
              "source-preparation-result.json");
      default -> null;
    };
  }

  private static List<String> ontologyCheckpointFiles(
      String moduleVersion, List<ArtifactDescriptor> descriptors) {
    List<String> files =
        List.of(
            "ontology-single-coverage.json",
            "ontology-single-results.jsonl",
            "ontology-task-manifest.json");
    if (!List.of("v1", "v2", "v4", "v9", OntologyUsePublicationContract.PRODUCER).contains(moduleVersion)
        || !descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files))
      return null;
    String coverageSchema =
        switch (moduleVersion) {
          case "v1" -> "ontology-coverage-v1";
          case "v2" -> "ontology-use-coverage-v1";
          case "v9" -> "ontology-use-coverage-v3";
          default -> "ontology-use-coverage-v2";
        };
    String resultsSchema =
        switch (moduleVersion) {
          case "v1" -> "ontology-round-result-v1";
          case "v2" -> "ontology-use-round-result-v1";
          default -> "ontology-use-round-result-v2";
        };
    String manifestSchema =
        switch (moduleVersion) {
          case "v1" -> "ontology-task-manifest-v1";
          case "v2" -> "ontology-use-task-manifest-v1";
          default -> "ontology-use-task-manifest-v2";
        };
    return descriptors.stream()
            .allMatch(
                descriptor ->
                    switch (descriptor.fileName()) {
                      case "ontology-single-coverage.json" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, coverageSchema).equals(descriptor.schemaVersion());
                      case "ontology-single-results.jsonl" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, resultsSchema).equals(descriptor.schemaVersion());
                      case "ontology-task-manifest.json" ->
                          OntologyUsePublicationContract.matchesProducerSchema(moduleVersion, manifestSchema, descriptor.schemaVersion());
                      default -> false;
                    })
        ? files
        : null;
  }

  private static List<String> ontologyCatalogFiles(
      String moduleVersion, List<ArtifactDescriptor> descriptors) {
    if (Set.of("v28","v29","v30","v31","v32", OntologyCitationLifecycleContract.PRODUCER, OntologyNativeReadingHandoff.PRODUCER, OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER).contains(moduleVersion)) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream().allMatch(d -> {
        String part = switch (d.fileName()) {
          case "ontology-admission.json" -> "admission";
          case "ontology-catalog.json" -> "catalog";
          case "ontology-coverage.json" -> "coverage";
          case "ontology-refinement.jsonl" -> "log";
          case "ontology-source-map.jsonl" -> "source-map";
          default -> "";
        };
        if (OntologyNativeReadingHandoff.PRODUCER.equals(moduleVersion))
          return OntologyNativeReadingHandoff.publicationSchema(part).equals(d.schemaVersion());
        if (OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(moduleVersion))
          return OntologyNativeReadingHandoff.publicationSchema(part, true).equals(d.schemaVersion());
        if (OntologyCitationLifecycleContract.PRODUCER.equals(moduleVersion))
          return OntologyCitationLifecycleContract.schema(part).equals(d.schemaVersion());
        return ("ontology-scoped-relation-" + part + ("v32".equals(moduleVersion)?"-v5":"v31".equals(moduleVersion)?"-v4":"v30".equals(moduleVersion)?"-v3":"v29".equals(moduleVersion)?"-v2":"-v1")).equals(d.schemaVersion());
      }) ? files : null;
    }
    if ("v27".equals(moduleVersion)) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream().allMatch(d -> {
        String part = switch (d.fileName()) {
          case "ontology-admission.json" -> "admission";
          case "ontology-catalog.json" -> "catalog";
          case "ontology-coverage.json" -> "coverage";
          case "ontology-refinement.jsonl" -> "log";
          case "ontology-source-map.jsonl" -> "source-map";
          default -> "";
        };
        return ("ontology-reviewed-composition-" + part + "-v1").equals(d.schemaVersion());
      }) ? files : null;
    }
    if ("v25".equals(moduleVersion)) {
      List<String> files =
          List.of(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream()
              .allMatch(
                  descriptor ->
                      switch (descriptor.fileName()) {
                        case "ontology-admission.json" ->
                            "ontology-current-business-view-admission-v3"
                                .equals(descriptor.schemaVersion());
                        case "ontology-catalog.json" ->
                            "ontology-current-business-view-catalog-v3"
                                .equals(descriptor.schemaVersion());
                        case "ontology-coverage.json" ->
                            "ontology-current-business-view-coverage-v3"
                                .equals(descriptor.schemaVersion());
                        case "ontology-refinement.jsonl" ->
                            "ontology-current-business-view-log-v3"
                                .equals(descriptor.schemaVersion());
                        case "ontology-source-map.jsonl" ->
                            "ontology-current-business-view-source-map-v3"
                                .equals(descriptor.schemaVersion());
                        default -> false;
                      })
          ? files
          : null;
    }
    if ("v13".equals(moduleVersion) || "v14".equals(moduleVersion) || "v15".equals(moduleVersion) || "v16".equals(moduleVersion) || "v17".equals(moduleVersion) || "v18".equals(moduleVersion) || "v19".equals(moduleVersion) || "v20".equals(moduleVersion) || "v21".equals(moduleVersion) || "v22".equals(moduleVersion) || "v23".equals(moduleVersion) || "v24".equals(moduleVersion)) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream().allMatch(d -> switch (d.fileName()) {
        case "ontology-admission.json" -> "ontology-current-business-view-admission-v2".equals(d.schemaVersion());
        case "ontology-catalog.json" -> "ontology-current-business-view-catalog-v2".equals(d.schemaVersion());
        case "ontology-coverage.json" -> "ontology-current-business-view-coverage-v2".equals(d.schemaVersion());
        case "ontology-refinement.jsonl" -> "ontology-current-business-view-log-v2".equals(d.schemaVersion());
        case "ontology-source-map.jsonl" -> "ontology-current-business-view-source-map-v2".equals(d.schemaVersion());
        default -> false;
      }) ? files : null;
    }
    if ("v11".equals(moduleVersion) || "v12".equals(moduleVersion)) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      boolean handoff = "v11".equals(moduleVersion);
      return descriptors.stream().allMatch(d -> switch (d.fileName()) {
        case "ontology-admission.json" -> (handoff ? "ontology-semantic-handoff-admission-v1"
            : "ontology-current-business-view-admission-v1").equals(d.schemaVersion());
        case "ontology-catalog.json" -> (handoff ? "ontology-semantic-handoff-catalog-v1"
            : "ontology-current-business-view-catalog-v1").equals(d.schemaVersion());
        case "ontology-coverage.json" -> (handoff ? "ontology-semantic-handoff-coverage-v1"
            : "ontology-current-business-view-coverage-v1").equals(d.schemaVersion());
        case "ontology-refinement.jsonl" -> (handoff ? "ontology-semantic-handoff-log-v1"
            : "ontology-current-business-view-log-v1").equals(d.schemaVersion());
        case "ontology-source-map.jsonl" -> (handoff ? "ontology-semantic-handoff-source-map-v1"
            : "ontology-current-business-view-source-map-v1").equals(d.schemaVersion());
        default -> false;
      }) ? files : null;
    }
    if ("v10".equals(moduleVersion)) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream().allMatch(d -> switch (d.fileName()) {
        case "ontology-admission.json" -> "ontology-protected-by-target-admission-v1".equals(d.schemaVersion());
        case "ontology-catalog.json" -> "ontology-protected-by-target-catalog-v1".equals(d.schemaVersion());
        case "ontology-coverage.json" -> "ontology-protected-by-target-coverage-v1".equals(d.schemaVersion());
        case "ontology-refinement.jsonl" -> "ontology-protected-by-target-log-v1".equals(d.schemaVersion());
        case "ontology-source-map.jsonl" -> "ontology-protected-by-target-source-map-v1".equals(d.schemaVersion());
        default -> false;
      }) ? files : null;
    }
    if ("v9".equals(moduleVersion)
        && descriptors.stream().anyMatch(d -> "ontology-native-relation-adoption-catalog-v1".equals(d.schemaVersion()))) {
      List<String> files = List.of("ontology-admission.json", "ontology-catalog.json",
          "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)) return null;
      return descriptors.stream().allMatch(d -> switch (d.fileName()) {
        case "ontology-admission.json" -> "ontology-native-relation-adoption-admission-v1".equals(d.schemaVersion());
        case "ontology-catalog.json" -> "ontology-native-relation-adoption-catalog-v1".equals(d.schemaVersion());
        case "ontology-coverage.json" -> "ontology-native-relation-adoption-coverage-v1".equals(d.schemaVersion());
        case "ontology-refinement.jsonl" -> "ontology-native-relation-adoption-log-v1".equals(d.schemaVersion());
        case "ontology-source-map.jsonl" -> "ontology-native-relation-adoption-source-map-v1".equals(d.schemaVersion());
        default -> false;
      }) ? files : null;
    }
    if ("v6".equals(moduleVersion)) {
      List<String> refinedFiles =
          List.of(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(refinedFiles)) {
        return null;
      }
      return descriptors.stream()
              .allMatch(
                  descriptor ->
                      switch (descriptor.fileName()) {
                        case "ontology-admission.json" ->
                            "ontology-refinement-protected-admission-v1"
                                .equals(descriptor.schemaVersion());
                        case "ontology-catalog.json" ->
                            "ontology-refinement-protected-catalog-v1"
                                .equals(descriptor.schemaVersion());
                        case "ontology-coverage.json" ->
                            "ontology-refinement-protected-coverage-v1"
                                .equals(descriptor.schemaVersion());
                        case "ontology-refinement.jsonl" ->
                            "ontology-refinement-protected-log-v1"
                                .equals(descriptor.schemaVersion());
                        case "ontology-source-map.jsonl" ->
                            "ontology-refinement-protected-source-map-v1"
                                .equals(descriptor.schemaVersion());
                        default -> false;
                      })
          ? refinedFiles
          : null;
    }
    if ("v5".equals(moduleVersion) || "v7".equals(moduleVersion) || "v8".equals(moduleVersion)) {
      List<String> refinedFiles =
          List.of(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(refinedFiles)) {
        return null;
      }
      String schemaVersion = "v7".equals(moduleVersion) ? "v3" : "v2";
      return descriptors.stream()
              .allMatch(
                  descriptor ->
                      switch (descriptor.fileName()) {
                        case "ontology-admission.json" ->
                            ("ontology-refinement-admission-" + schemaVersion)
                                .equals(descriptor.schemaVersion());
                        case "ontology-catalog.json" ->
                            ("ontology-refinement-catalog-" + schemaVersion)
                                .equals(descriptor.schemaVersion());
                        case "ontology-coverage.json" ->
                            ("ontology-refinement-coverage-" + schemaVersion)
                                .equals(descriptor.schemaVersion());
                        case "ontology-refinement.jsonl" ->
                            ("ontology-refinement-log-" + schemaVersion)
                                .equals(descriptor.schemaVersion());
                        case "ontology-source-map.jsonl" ->
                            ("ontology-refinement-source-map-" + schemaVersion)
                                .equals(descriptor.schemaVersion());
                        default -> false;
                      })
          ? refinedFiles
          : null;
    }
    if ("v3".equals(moduleVersion)) {
      List<String> refinedFiles =
          List.of(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      if (!descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(refinedFiles)) {
        return null;
      }
      return descriptors.stream()
              .allMatch(
                  descriptor ->
                      switch (descriptor.fileName()) {
                        case "ontology-admission.json" ->
                            "ontology-refinement-admission-v1".equals(descriptor.schemaVersion());
                        case "ontology-catalog.json" ->
                            "ontology-refinement-catalog-v1".equals(descriptor.schemaVersion());
                        case "ontology-coverage.json" ->
                            "ontology-refinement-coverage-v1".equals(descriptor.schemaVersion());
                        case "ontology-refinement.jsonl" ->
                            "ontology-refinement-log-v1".equals(descriptor.schemaVersion());
                        case "ontology-source-map.jsonl" ->
                            "ontology-refinement-source-map-v1".equals(descriptor.schemaVersion());
                        default -> false;
                      })
          ? refinedFiles
          : null;
    }
    List<String> files =
        List.of(
            "ontology-admission.json",
            "ontology-catalog.json",
            "ontology-coverage.json",
            "ontology-pair-results.jsonl",
            "ontology-source-map.jsonl");
    if (!List.of("v1", "v2", "v4", "v9", OntologyUsePublicationContract.PRODUCER).contains(moduleVersion)
        || !descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files))
      return null;
    boolean sourceSelectionCoverage = descriptors.stream().anyMatch(d ->
        "ontology-coverage.json".equals(d.fileName())
            && OntologyUsePublicationContract.SOURCE_SELECTION_COVERAGE_SCHEMA.equals(d.schemaVersion()));
    if (sourceSelectionCoverage) {
      if (!OntologyUsePublicationContract.PRODUCER.equals(moduleVersion)) return null;
      return descriptors.stream().allMatch(d -> switch (d.fileName()) {
        case "ontology-admission.json" -> OntologyUsePublicationContract
            .semanticSchema("ontology-use-admission-v2").equals(d.schemaVersion());
        case "ontology-catalog.json" -> OntologyUsePublicationContract
            .SHARED_MATERIALS_CATALOG_SCHEMA.equals(d.schemaVersion());
        case "ontology-coverage.json" -> OntologyUsePublicationContract
            .SOURCE_SELECTION_COVERAGE_SCHEMA.equals(d.schemaVersion());
        case "ontology-pair-results.jsonl" -> OntologyUsePublicationContract
            .semanticSchema("ontology-use-round-result-v3").equals(d.schemaVersion());
        case "ontology-source-map.jsonl" -> OntologyUsePublicationContract
            .semanticSchema("ontology-use-source-map-v2").equals(d.schemaVersion());
        default -> false;
      }) ? files : null;
    }
    String admissionSchema =
        "v1".equals(moduleVersion)
            ? "ontology-admission-v1"
            : OntologyUsePublicationContract.isScopedProducer(moduleVersion)
                ? "ontology-use-admission-v2"
                : "ontology-use-admission-v1";
    String catalogSchema =
        "v1".equals(moduleVersion)
            ? "ontology-catalog-v1"
            : OntologyUsePublicationContract.isScopedProducer(moduleVersion) ? "ontology-use-catalog-v2" : "ontology-use-catalog-v1";
    String coverageSchema =
        "v1".equals(moduleVersion)
            ? "ontology-coverage-v1"
            : "v9".equals(moduleVersion) ? "ontology-use-coverage-v3"
            : OntologyUsePublicationContract.isScopedProducer(moduleVersion) ? "ontology-use-coverage-v2" : "ontology-use-coverage-v1";
    String resultsSchema =
        "v1".equals(moduleVersion)
            ? "ontology-round-result-v1"
            : OntologyUsePublicationContract.isScopedProducer(moduleVersion)
                ? "ontology-use-round-result-v2"
                : "ontology-use-round-result-v1";
    String sourceMapSchema =
        "v1".equals(moduleVersion)
            ? "ontology-source-map-v1"
            : OntologyUsePublicationContract.isScopedProducer(moduleVersion)
                ? "ontology-use-source-map-v2"
                : "ontology-use-source-map-v1";
    return descriptors.stream()
            .allMatch(
                descriptor ->
                    switch (descriptor.fileName()) {
                      case "ontology-admission.json" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, admissionSchema).equals(descriptor.schemaVersion());
                      case "ontology-catalog.json" ->
                          OntologyUsePublicationContract.matchesProducerSchema(moduleVersion, catalogSchema, descriptor.schemaVersion());
                      case "ontology-coverage.json" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, coverageSchema).equals(descriptor.schemaVersion());
                      case "ontology-pair-results.jsonl" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, resultsSchema).equals(descriptor.schemaVersion())
                              || ("v9".equals(moduleVersion) && "ontology-use-round-result-v3".equals(descriptor.schemaVersion()))
                              || (OntologyUsePublicationContract.PRODUCER.equals(moduleVersion) && OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v3").equals(descriptor.schemaVersion()));
                      case "ontology-source-map.jsonl" ->
                          OntologyUsePublicationContract.schemaForProducer(moduleVersion, sourceMapSchema).equals(descriptor.schemaVersion());
                      default -> false;
                    })
        ? files
        : null;
  }

  private static List<String> factPublicationFiles(List<ArtifactDescriptor> descriptors) {
    List<String> actual = descriptors.stream().map(ArtifactDescriptor::fileName).toList();
    return actual.equals(List.of("fact-accounting.json"))
        ? List.of("fact-accounting.json")
        : List.of(
            "fact-accounting.json", "gap-ledger.json", "proof-pack.json", "proven-facts.json");
  }

  private static List<String> activityPublisherFiles(String producer, List<ArtifactDescriptor> descriptors) {
    List<String> files = List.of("activity-coverage.json", "activity-explanations.jsonl");
    boolean semantic = BusinessReadingPublicationContract.ACTIVITY_PRODUCER.equals(producer);
    boolean hasSemanticSchema = descriptors.stream().anyMatch(value ->
        BusinessReadingPublicationContract.ACTIVITY_COVERAGE.equals(value.schemaVersion())
            || BusinessReadingPublicationContract.ACTIVITIES.equals(value.schemaVersion()));
    if (!semantic) return hasSemanticSchema ? null : files;
    return descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)
        && descriptors.stream().allMatch(value -> switch (value.fileName()) {
          case "activity-coverage.json" -> BusinessReadingPublicationContract.ACTIVITY_COVERAGE.equals(value.schemaVersion());
          case "activity-explanations.jsonl" -> BusinessReadingPublicationContract.ACTIVITIES.equals(value.schemaVersion());
          default -> false;
        }) ? files : null;
  }

  private static List<String> businessProcessPublisherFiles(String producer, List<ArtifactDescriptor> descriptors) {
    if (BusinessReadingPublicationContract.PROCESS_PRODUCER.equals(producer)) {
      List<String> files = List.of("business-processes.md", "process-coverage.json",
          "repository-business-process-catalog.json", "source-refs.jsonl", "sources.md");
      return descriptors.stream().map(ArtifactDescriptor::fileName).toList().equals(files)
          && descriptors.stream().allMatch(value ->
              BusinessReadingPublicationContract.processSchema(value.artifactType()).equals(value.schemaVersion()))
          ? files : null;
    }
    List<String> legacy =
        List.of(
            "business-processes.md",
            "process-coverage.json",
            "repository-business-process-catalog.json",
            "source-refs.jsonl");
    List<String> current =
        List.of(
            "business-processes.md",
            "process-coverage.json",
            "repository-business-process-catalog.json",
            "source-refs.jsonl",
            "sources.md");
    List<String> names = descriptors.stream().map(ArtifactDescriptor::fileName).toList();
    boolean exactLegacy =
        names.equals(legacy)
            && descriptors.stream()
                .allMatch(
                    descriptor ->
                        switch (descriptor.fileName()) {
                          case "business-processes.md" ->
                              "repository-business-process-markdown-v1"
                                  .equals(descriptor.schemaVersion());
                          case "process-coverage.json" ->
                              "repository-business-process-coverage-v1"
                                  .equals(descriptor.schemaVersion());
                          case "repository-business-process-catalog.json" ->
                              "repository-business-process-catalog-v1"
                                  .equals(descriptor.schemaVersion());
                          case "source-refs.jsonl" ->
                              "repository-business-process-source-references-v1"
                                  .equals(descriptor.schemaVersion());
                          default -> false;
                        });
    boolean exactCurrent =
        names.equals(current)
            && descriptors.stream()
                .allMatch(
                    descriptor ->
                        switch (descriptor.fileName()) {
                          case "business-processes.md" ->
                              "repository-business-process-markdown-v2"
                                  .equals(descriptor.schemaVersion());
                          case "process-coverage.json" ->
                              "repository-business-process-coverage-v2"
                                  .equals(descriptor.schemaVersion());
                          case "repository-business-process-catalog.json" ->
                              "repository-business-process-catalog-v2"
                                  .equals(descriptor.schemaVersion());
                          case "source-refs.jsonl" ->
                              "repository-business-process-source-references-v1"
                                  .equals(descriptor.schemaVersion());
                          case "sources.md" ->
                              "repository-business-process-sources-markdown-v1"
                                  .equals(descriptor.schemaVersion());
                          default -> false;
                        });
    if (exactLegacy) {
      return legacy;
    }
    return exactCurrent ? current : null;
  }

  private static List<String> javaCodeIndexPublicationFiles(List<ArtifactDescriptor> descriptors) {
    List<String> actual = descriptors.stream().map(ArtifactDescriptor::fileName).toList();
    return actual.equals(List.of("java-code-index.jsonl"))
        ? List.of("java-code-index.jsonl")
        : List.of(
            "call-graph.json",
            "code-structure-graph.json",
            "control-flow-graph.json",
            "data-flow-graph.json",
            "evidence-graph.json",
            "graph-gaps.jsonl",
            "graph-index.json",
            "java-code-index.jsonl");
  }

  private static List<String> persistenceMaterialPublicationFiles(
      String moduleVersion, List<ArtifactDescriptor> descriptors) {
    String expectedSchema =
        switch (moduleVersion) {
          case "v1", "v2" -> "persistence-material-index-v1";
          case "v3" -> "persistence-material-index-v2";
          default -> null;
        };
    if (expectedSchema == null
        || descriptors.size() != 1
        || !"persistence-material-index.jsonl".equals(descriptors.get(0).fileName())
        || !"PERSISTENCE_MATERIAL_INDEX".equals(descriptors.get(0).artifactType())
        || !expectedSchema.equals(descriptors.get(0).schemaVersion())) {
      return null;
    }
    return List.of("persistence-material-index.jsonl");
  }

  private static List<String> frontendHttpIndexPublicationFiles(
      String moduleVersion, List<ArtifactDescriptor> descriptors) {
    String expectedSchema =
        switch (moduleVersion) {
          case "v1" -> "frontend-http-index-v1";
          case "v2" -> "frontend-http-index-v2";
          case "v3" -> "frontend-http-index-v3";
          default -> null;
        };
    if (expectedSchema == null
        || descriptors.size() != 1
        || !"frontend-http-index.jsonl".equals(descriptors.get(0).fileName())
        || !"APPLICATION_DISCOVERY_FRONTEND_HTTP_INDEX".equals(descriptors.get(0).artifactType())
        || !expectedSchema.equals(descriptors.get(0).schemaVersion())) {
      return null;
    }
    return List.of("frontend-http-index.jsonl");
  }

  private static List<String> entryEvidencePublicationFiles(
      String moduleVersion, List<ArtifactDescriptor> descriptors) {
    EntryEvidenceSchemas schemas =
        switch (moduleVersion) {
          case "v3" ->
              new EntryEvidenceSchemas(
                  ENTRY_EVIDENCE_SCHEMA,
                  ENTRY_EVIDENCE_INDEX_SCHEMA,
                  FRONTEND_EVIDENCE_COVERAGE_SCHEMA);
          case "v4" ->
              new EntryEvidenceSchemas(
                  ENTRY_EVIDENCE_V2_SCHEMA,
                  ENTRY_EVIDENCE_INDEX_V2_SCHEMA,
                  FRONTEND_EVIDENCE_COVERAGE_V2_SCHEMA);
          case EntryEvidenceContract.FRONTEND_CONTEXT_MODULE ->
              new EntryEvidenceSchemas(
                  EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA,
                  EntryEvidenceContract.FRONTEND_CONTEXT_INDEX_SCHEMA,
                  EntryEvidenceContract.FRONTEND_CONTEXT_COVERAGE_SCHEMA);
          default -> null;
        };
    if (schemas == null) {
      return null;
    }
    List<String> names = descriptors.stream().map(ArtifactDescriptor::fileName).toList();
    List<String> entryFiles =
        names.stream().filter(AtomicCanonicalPublicationEngine::isEntryEvidenceFileName).toList();
    List<String> expected = new ArrayList<>(entryFiles);
    expected.add(ENTRY_EVIDENCE_INDEX_FILE);
    expected.add(FRONTEND_EVIDENCE_COVERAGE_FILE);
    expected.sort(UTF8_ORDER);
    if (!names.equals(expected)) {
      return null;
    }
    for (ArtifactDescriptor descriptor : descriptors) {
      boolean valid =
          switch (descriptor.artifactType()) {
            case ENTRY_EVIDENCE_TYPE ->
                isEntryEvidenceFileName(descriptor.fileName())
                    && schemas.entrySchema().equals(descriptor.schemaVersion());
            case ENTRY_EVIDENCE_INDEX_TYPE ->
                ENTRY_EVIDENCE_INDEX_FILE.equals(descriptor.fileName())
                    && schemas.indexSchema().equals(descriptor.schemaVersion());
            case FRONTEND_EVIDENCE_COVERAGE_TYPE ->
                FRONTEND_EVIDENCE_COVERAGE_FILE.equals(descriptor.fileName())
                    && schemas.coverageSchema().equals(descriptor.schemaVersion());
            default -> false;
          };
      if (!valid) {
        return null;
      }
    }
    return expected;
  }

  private void requireEntryEvidencePayloadSet(
      ModulePublicationAddress address, EntryEvidenceValidation entryEvidence) {
    if (!isEntryEvidenceAddress(address)) {
      return;
    }
    if (entryEvidence.indexCount > 1) {
      throw new IllegalArgumentException("entry-evidence index must be unique");
    }
    if (entryEvidence.indexCount == 0) {
      throw new IllegalArgumentException("entry-evidence payload set is incomplete");
    }
    if (entryEvidence.indexFailure != null) {
      throw entryEvidence.indexFailure;
    }
    List<String> orderedEntryIds = entryEvidence.entryIds.stream().sorted(UTF8_ORDER).toList();
    if (!entryEvidence.indexedEntryIds.equals(orderedEntryIds)) {
      throw new IllegalArgumentException("entry-evidence index does not close entry files");
    }
  }

  private void captureEntryEvidenceIndex(EntryEvidenceValidation entryEvidence, ObjectNode index) {
    if (++entryEvidence.indexCount > 1) {
      return;
    }
    // The old set-closing check followed all individual payload authentication. Keep that
    // failure order while retaining only its small projection, never the parsed index/tree.
    try {
      entryEvidence.indexedEntryIds = entryEvidenceIndexIds(index);
    } catch (IllegalArgumentException failure) {
      entryEvidence.indexFailure = failure;
    }
  }

  private static List<String> entryEvidenceIndexIds(ObjectNode index) {
    List<String> indexedEntryIds = new ArrayList<>();
    JsonNode entriesNode = index.get("entries");
    if (!(entriesNode instanceof ArrayNode entries)) {
      throw new IllegalArgumentException("entry-evidence index entries are required");
    }
    String previous = null;
    for (JsonNode value : entries) {
      if (!(value instanceof ObjectNode entry)) {
        throw new IllegalArgumentException("entry-evidence index entry is invalid");
      }
      String entryId = entryEvidenceId(entry);
      JsonNode file = entry.get("file");
      if (file == null
          || !file.isTextual()
          || !entryEvidenceFileName(entryId).equals(file.textValue())
          || (previous != null && UTF8_ORDER.compare(previous, entryId) >= 0)) {
        throw new IllegalArgumentException("entry-evidence index entry identity is invalid");
      }
      indexedEntryIds.add(entryId);
      previous = entryId;
    }
    return List.copyOf(indexedEntryIds);
  }

  private String requireEntryEvidenceFileIdentity(CanonicalModulePayload payload, ObjectNode document) {
    String entryId = entryEvidenceId(document);
    if (!entryEvidenceFileName(entryId).equals(payload.fileName())) {
      throw new IllegalArgumentException("entry-evidence file does not match its entry ID");
    }
    return entryId;
  }

  private static ObjectNode entryEvidenceDocument(JsonNode parsed) {
    if (!(parsed instanceof ObjectNode document)) {
      throw new IllegalArgumentException("entry-evidence payload must be a JSON object");
    }
    return document;
  }

  private static String entryEvidenceId(ObjectNode document) {
    JsonNode entryId = document.get("entryId");
    if (entryId == null
        || !entryId.isTextual()
        || !entryId.textValue().matches("entry:[0-9a-f]{64}")) {
      throw new IllegalArgumentException("entry-evidence entry ID is invalid");
    }
    return entryId.textValue();
  }

  private static boolean isEntryEvidenceAddress(ModulePublicationAddress address) {
    return address instanceof AnalysisStepModuleAddress module
        && module.analysisStepKey() == AnalysisStepKey.BUSINESS_FLOWS
        && module.moduleNumber() == 4
        && "entry-evidence".equals(module.moduleKey());
  }

  private static boolean isEntryEvidencePayload(CanonicalModulePayload payload) {
    return ENTRY_EVIDENCE_TYPE.equals(payload.artifactType())
        && (ENTRY_EVIDENCE_SCHEMA.equals(payload.schemaVersion())
            || ENTRY_EVIDENCE_V2_SCHEMA.equals(payload.schemaVersion())
            || EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA.equals(payload.schemaVersion()));
  }

  private record EntryEvidenceSchemas(
      String entrySchema, String indexSchema, String coverageSchema) {}

  /** One request or disk-verification pass; no parsed payload tree escapes validatePayload. */
  private static final class EntryEvidenceValidation {
    private final List<String> entryIds = new ArrayList<>();
    private int indexCount;
    private List<String> indexedEntryIds;
    private IllegalArgumentException indexFailure;
  }

  private static boolean isEntryEvidenceFileName(String fileName) {
    return fileName != null && fileName.matches("entry-[0-9a-f]{64}\\.json");
  }

  private static String entryEvidenceFileName(String entryId) {
    return "entry-" + entryId.substring("entry:".length()) + ".json";
  }

  private static boolean isJavaCodeIndexGraphEnhancement(
      ModulePublicationAddress address, CanonicalModulePayload payload) {
    return address instanceof AnalysisStepModuleAddress module
        && module.analysisStepKey() == AnalysisStepKey.PROGRAM_GRAPHS
        && module.moduleNumber() == 7
        && "java-code-index".equals(module.moduleKey())
        && Set.of(
                "call-graph.json",
                "code-structure-graph.json",
                "control-flow-graph.json",
                "data-flow-graph.json",
                "evidence-graph.json",
                "graph-gaps.jsonl",
                "graph-index.json")
            .contains(payload.fileName());
  }

  private static void requireStrictDescriptorOrder(List<ArtifactDescriptor> descriptors) {
    ArtifactDescriptor previous = null;
    for (ArtifactDescriptor descriptor : descriptors) {
      if (descriptor == null
          || (previous != null
              && UTF8_ORDER.compare(previous.fileName(), descriptor.fileName()) >= 0)) {
        throw invalidPublication();
      }
      previous = descriptor;
    }
  }

  private ImmutableBytes readBoundedFile(Path path, long maximumBytes) throws IOException {
    if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)) {
      throw invalidPublication();
    }
    long size = Files.size(path);
    if (size < 0 || size > maximumBytes) {
      throw invalidPublication();
    }
    ImmutableBytes bytes = ImmutableBytes.copyOf(Files.readAllBytes(path));
    if (bytes.size() != size) {
      throw invalidPublication();
    }
    return bytes;
  }

  private ImmutableBytes readPayloadFile(Path path, ArtifactDescriptor descriptor)
      throws IOException {
    if (descriptor.sizeBytes() > limits.maxArtifactBytes()) {
      throw invalidPublication();
    }
    ImmutableBytes bytes = readBoundedFile(path, descriptor.sizeBytes());
    if (bytes.size() != descriptor.sizeBytes()) {
      throw invalidPublication();
    }
    return bytes;
  }

  private void requireSameCanonicalJson(JsonNode expected, JsonNode actual) {
    if (actual == null
        || !Arrays.equals(
            canonicalJson.encodeCanonical(expected).copyToByteArray(),
            canonicalJson.encodeCanonical(actual).copyToByteArray())) {
      throw invalidInstall();
    }
  }

  private static ObjectNode requireObject(JsonNode value) {
    if (value instanceof ObjectNode object) {
      return object;
    }
    throw invalidPublication();
  }

  private static ArrayNode requireArray(JsonNode value) {
    if (value instanceof ArrayNode array) {
      return array;
    }
    throw invalidPublication();
  }

  private static String requiredText(ObjectNode object, String name) {
    JsonNode value = object.get(name);
    if (value == null || !value.isTextual()) {
      throw invalidPublication();
    }
    return value.textValue();
  }

  private static String requiredTextForInstall(ObjectNode object, String name) {
    JsonNode value = object.get(name);
    if (value == null || !value.isTextual()) {
      throw invalidInstall();
    }
    return value.textValue();
  }

  private static Set<String> fieldNames(ObjectNode object) {
    Set<String> names = new HashSet<>();
    object.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static int compareReference(ArtifactReference first, ArtifactReference second) {
    int byId = UTF8_ORDER.compare(first.artifactId().value(), second.artifactId().value());
    return byId != 0 ? byId : UTF8_ORDER.compare(first.sha256().value(), second.sha256().value());
  }

  private static int compareUtf8(String first, String second) {
    byte[] firstBytes = first.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    byte[] secondBytes = second.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    int common = Math.min(firstBytes.length, secondBytes.length);
    for (int index = 0; index < common; index++) {
      int comparison =
          Integer.compare(
              Byte.toUnsignedInt(firstBytes[index]), Byte.toUnsignedInt(secondBytes[index]));
      if (comparison != 0) {
        return comparison;
      }
    }
    return Integer.compare(firstBytes.length, secondBytes.length);
  }

  private static String encodedSegment(String contentId) {
    return contentId.replace(":", "--");
  }

  private static byte[] frame(String text) {
    return frame(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] bytes) {
    return concatenate(u64(bytes.length), bytes);
  }

  private static byte[] u32(int value) {
    return ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.BIG_ENDIAN).putInt(value).array();
  }

  private static byte[] u64(long value) {
    return ByteBuffer.allocate(Long.BYTES).order(ByteOrder.BIG_ENDIAN).putLong(value).array();
  }

  private static byte[] concatenate(byte[]... segments) {
    int length = 0;
    for (byte[] segment : segments) {
      length = Math.addExact(length, segment.length);
    }
    byte[] joined = new byte[length];
    int offset = 0;
    for (byte[] segment : segments) {
      System.arraycopy(segment, 0, joined, offset, segment.length);
      offset += segment.length;
    }
    return joined;
  }

  private static String sha256Hex(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private static String sha256Hex(ImmutableBytes bytes) {
    MessageDigest digest = sha256Digest();
    updateDigest(digest, bytes);
    return HexFormat.of().formatHex(digest.digest());
  }

  private static MessageDigest sha256Digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private static void updateDigest(MessageDigest digest, ImmutableBytes bytes) {
    byte[] buffer = new byte[Math.max(1, Math.min(16 * 1024, bytes.size()))];
    try (InputStream input = bytes.openStream()) {
      int read;
      while ((read = input.read(buffer)) != -1) {
        digest.update(buffer, 0, read);
      }
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot read immutable artifact bytes", impossible);
    }
  }

  private static ArtifactStoreException invalidInstall() {
    return new ArtifactStoreException("MODULE_INSTALL_REQUEST_INVALID");
  }

  private static ArtifactStoreException invalidPublication() {
    return new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
  }

  private static ArtifactStoreException policyMismatch() {
    return new ArtifactStoreException("ARTIFACT_POLICY_MISMATCH");
  }

  private static ArtifactStoreException payloadNotCanonical() {
    return new ArtifactStoreException("MODULE_PAYLOAD_NOT_CANONICAL");
  }

  private static ArtifactStoreException collision() {
    return new ArtifactStoreException("MODULE_PUBLICATION_COLLISION");
  }

  private static void requireVerifiedSourceInventoryModuleVersion(
      ModuleInstallRequest request, CanonicalModulePayload payload) {
    if (!(request.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.VERIFIED_SOURCE_INVENTORY) {
      return;
    }
    String expectedVersion =
        switch (payload.schemaVersion()) {
          case "verified-source-inventory-admitted-source-request-v2",
              "verified-source-inventory-verified-source-index-v2",
              "verified-source-inventory-source-input-v2",
              "verified-source-inventory-source-inventory-v2",
              "verified-snapshot-v2" ->
              "v2";
          case "verified-source-inventory-admitted-source-request-v3",
              "verified-source-inventory-verified-source-index-v3",
              "source-preparation-input-v1",
              "source-preparation-inventory-v1",
              "source-preparation-issues-v1",
              "source-preparation-result-v1" ->
              "v3";
          case "admitted-prepared-source-request", "verified-prepared-source-index",
              "prepared-source-input", "prepared-source-inventory", "prepared-source-issues",
              "prepared-source-readiness" -> SourcePreparationPublisher.SEMANTIC_PRODUCER;
          default -> null;
        };
    if (expectedVersion != null && !expectedVersion.equals(request.moduleVersion())) {
      throw invalidInstall();
    }
  }

  private static ModuleArtifactContract verifiedSourceInventoryArtifactContract(
      CanonicalModulePayload payload) {
    String schemaVersion = payload.schemaVersion();
    return switch (payload.artifactType()) {
      case "VERIFIED_SOURCE_INVENTORY_ADMITTED_SOURCE_REQUEST" ->
          schemaVersion.equals("verified-source-inventory-admitted-source-request-v2")
                  || (schemaVersion.equals("verified-source-inventory-admitted-source-request-v3") || schemaVersion.equals("admitted-prepared-source-request"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  1,
                  "request-admission",
                  "admitted-source-request.json",
                  CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON)
              : null;
      case "VERIFIED_SOURCE_INVENTORY_VERIFIED_SOURCE_INDEX" ->
          schemaVersion.equals("verified-source-inventory-verified-source-index-v2")
                  || (schemaVersion.equals("verified-source-inventory-verified-source-index-v3") || schemaVersion.equals("verified-prepared-source-index"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  2,
                  "source-index",
                  "verified-source-index.json",
                  CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON)
              : null;
      case "VERIFIED_SOURCE_INVENTORY_SOURCE_INPUT" ->
          schemaVersion.equals("verified-source-inventory-source-input-v2")
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-input.json",
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      case "VERIFIED_SOURCE_INVENTORY_SOURCE_INVENTORY" ->
          schemaVersion.equals("verified-source-inventory-source-inventory-v2")
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-inventory.jsonl",
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      case "VERIFIED_SNAPSHOT" ->
          schemaVersion.equals("verified-snapshot-v2")
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "verified-snapshot.json",
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      case "SOURCE_PREPARATION_INPUT" ->
          (schemaVersion.equals("source-preparation-input-v1") || schemaVersion.equals("prepared-source-input"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-input.json",
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      case "SOURCE_PREPARATION_INVENTORY" ->
          (schemaVersion.equals("source-preparation-inventory-v1") || schemaVersion.equals("prepared-source-inventory"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-inventory.jsonl",
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      case "SOURCE_PREPARATION_ISSUES" ->
          (schemaVersion.equals("source-preparation-issues-v1") || schemaVersion.equals("prepared-source-issues"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-issues.jsonl",
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      case "SOURCE_PREPARATION_RESULT" ->
          (schemaVersion.equals("source-preparation-result-v1") || schemaVersion.equals("prepared-source-readiness"))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.VERIFIED_SOURCE_INVENTORY,
                  3,
                  "publish",
                  "source-preparation-result.json",
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      default -> null;
    };
  }

  private static ModuleArtifactContract businessFlowMaterialArtifactContract(
      CanonicalModulePayload payload) {
    String schemaVersion = payload.schemaVersion();
    return switch (payload.artifactType()) {
      case "CODE_READING_MATERIAL_SET" ->
          schemaVersion.equals("code-reading-material-set-v1")
                  || schemaVersion.equals("code-reading-material-set-v2")
              ? new ModuleArtifactContract(
                  AnalysisStepKey.BUSINESS_FLOWS,
                  4,
                  "code-reading-materials",
                  "code-reading-materials.jsonl",
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      case ENTRY_EVIDENCE_TYPE ->
          (schemaVersion.equals(ENTRY_EVIDENCE_SCHEMA)
                  || schemaVersion.equals(ENTRY_EVIDENCE_V2_SCHEMA)
                  || schemaVersion.equals(EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.BUSINESS_FLOWS,
                  4,
                  "entry-evidence",
                  ENTRY_EVIDENCE_FILE_PLACEHOLDER,
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      case ENTRY_EVIDENCE_INDEX_TYPE ->
          (schemaVersion.equals(ENTRY_EVIDENCE_INDEX_SCHEMA)
                  || schemaVersion.equals(ENTRY_EVIDENCE_INDEX_V2_SCHEMA)
                  || schemaVersion.equals(EntryEvidenceContract.FRONTEND_CONTEXT_INDEX_SCHEMA))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.BUSINESS_FLOWS,
                  4,
                  "entry-evidence",
                  ENTRY_EVIDENCE_INDEX_FILE,
                  CanonicalEnvelopeKind.STANDALONE_JSON)
              : null;
      case FRONTEND_EVIDENCE_COVERAGE_TYPE ->
          (schemaVersion.equals(FRONTEND_EVIDENCE_COVERAGE_SCHEMA)
                  || schemaVersion.equals(FRONTEND_EVIDENCE_COVERAGE_V2_SCHEMA)
                  || schemaVersion.equals(EntryEvidenceContract.FRONTEND_CONTEXT_COVERAGE_SCHEMA))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.BUSINESS_FLOWS,
                  4,
                  "entry-evidence",
                  FRONTEND_EVIDENCE_COVERAGE_FILE,
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      default -> null;
    };
  }

  private static ModuleArtifactContract ontologyArtifactContract(CanonicalModulePayload payload) {
    String type = payload.artifactType();
    String schema = OntologyUsePublicationContract.legacySchemaForRead(payload.schemaVersion());
    return switch (type) {
      case "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST" ->
          switch (schema) {
            case "ontology-task-manifest-v1",
                "ontology-use-task-manifest-v1",
                "ontology-use-task-manifest-v2" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.FLOW_INTERPRETATION,
                    12,
                    "ontology-single-recognizer",
                    "ontology-task-manifest.json",
                    CanonicalEnvelopeKind.STANDALONE_JSON);
            default -> null;
          };
      case "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS" ->
          switch (schema) {
            case "ontology-round-result-v1",
                "ontology-use-round-result-v1",
                "ontology-use-round-result-v2" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.FLOW_INTERPRETATION,
                    12,
                    "ontology-single-recognizer",
                    "ontology-single-results.jsonl",
                    CanonicalEnvelopeKind.CANONICAL_JSONL);
            default -> null;
          };
      case "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE" ->
          switch (schema) {
            case "ontology-coverage-v1", "ontology-use-coverage-v1", "ontology-use-coverage-v2",
                "ontology-use-coverage-v3" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.FLOW_INTERPRETATION,
                    12,
                    "ontology-single-recognizer",
                    "ontology-single-coverage.json",
                    CanonicalEnvelopeKind.STANDALONE_JSON);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG" ->
          switch (schema) {
            case "ontology-catalog-v1",
                "ontology-use-catalog-v1",
                "ontology-use-catalog-v2",
                "ontology-refinement-catalog-v1",
                "ontology-refinement-catalog-v2",
                "ontology-refinement-catalog-v3",
                "ontology-native-relation-adoption-catalog-v1",
                "ontology-refinement-protected-catalog-v1",
                "ontology-semantic-handoff-catalog-v1",
                "ontology-current-business-view-catalog-v1",
                "ontology-current-business-view-catalog-v2",
                "ontology-current-business-view-catalog-v3",
                "ontology-reviewed-composition-catalog-v1",
                "ontology-scoped-relation-catalog-v1",
                "ontology-scoped-relation-catalog-v2",
                "ontology-scoped-relation-catalog-v3",
                "ontology-scoped-relation-catalog-v4",
                "ontology-scoped-relation-catalog-v5",
                "ontology-catalog-with-citation-lifecycle",
                "ontology-catalog-from-reviewed-native-readings",
                "ontology-catalog-from-issue-guided-native-review",
                "ontology-protected-by-target-catalog-v1" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher",
                    "ontology-catalog.json",
                    CanonicalEnvelopeKind.STANDALONE_JSON);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS" ->
          switch (schema) {
            case "ontology-round-result-v1",
                "ontology-use-round-result-v1",
                "ontology-use-round-result-v2",
                "ontology-use-round-result-v3" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher",
                    "ontology-pair-results.jsonl",
                    CanonicalEnvelopeKind.CANONICAL_JSONL);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE" ->
          switch (schema) {
            case "ontology-coverage-v1",
                "ontology-use-coverage-v1",
                "ontology-use-coverage-v2",
                "ontology-use-coverage-v3",
                "ontology-refinement-coverage-v1",
                "ontology-refinement-coverage-v2",
                "ontology-refinement-coverage-v3",
                "ontology-native-relation-adoption-coverage-v1",
                "ontology-refinement-protected-coverage-v1",
                "ontology-semantic-handoff-coverage-v1",
                "ontology-current-business-view-coverage-v1",
                "ontology-current-business-view-coverage-v2",
                "ontology-current-business-view-coverage-v3",
                "ontology-reviewed-composition-coverage-v1",
                "ontology-scoped-relation-coverage-v1",
                "ontology-scoped-relation-coverage-v2",
                "ontology-scoped-relation-coverage-v3",
                "ontology-scoped-relation-coverage-v4",
                "ontology-scoped-relation-coverage-v5",
                "ontology-coverage-with-citation-lifecycle",
                "ontology-coverage-from-reviewed-native-readings",
                "ontology-coverage-from-issue-guided-native-review",
                "ontology-protected-by-target-coverage-v1" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher",
                    "ontology-coverage.json",
                    CanonicalEnvelopeKind.STANDALONE_JSON);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP" ->
          switch (schema) {
            case "ontology-source-map-v1",
                "ontology-use-source-map-v1",
                "ontology-use-source-map-v2",
                "ontology-refinement-source-map-v1",
                "ontology-refinement-source-map-v2",
                "ontology-refinement-source-map-v3",
                "ontology-native-relation-adoption-source-map-v1",
                "ontology-refinement-protected-source-map-v1",
                "ontology-semantic-handoff-source-map-v1",
                "ontology-current-business-view-source-map-v1",
                "ontology-current-business-view-source-map-v2",
                "ontology-current-business-view-source-map-v3",
                "ontology-reviewed-composition-source-map-v1",
                "ontology-scoped-relation-source-map-v1",
                "ontology-scoped-relation-source-map-v2",
                "ontology-scoped-relation-source-map-v3",
                "ontology-scoped-relation-source-map-v4",
                "ontology-scoped-relation-source-map-v5",
                "ontology-source-map-with-citation-lifecycle",
                "ontology-source-map-from-reviewed-native-readings",
                "ontology-source-map-from-issue-guided-native-review",
                "ontology-protected-by-target-source-map-v1" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher",
                    "ontology-source-map.jsonl",
                    CanonicalEnvelopeKind.CANONICAL_JSONL);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION" ->
          switch (schema) {
            case "ontology-admission-v1",
                "ontology-use-admission-v1",
                "ontology-use-admission-v2",
                "ontology-refinement-admission-v1",
                "ontology-refinement-admission-v2",
                "ontology-refinement-admission-v3",
                "ontology-native-relation-adoption-admission-v1",
                "ontology-refinement-protected-admission-v1",
                "ontology-semantic-handoff-admission-v1",
                "ontology-current-business-view-admission-v1",
                "ontology-current-business-view-admission-v2",
                "ontology-current-business-view-admission-v3",
                "ontology-reviewed-composition-admission-v1",
                "ontology-scoped-relation-admission-v1",
                "ontology-scoped-relation-admission-v2",
                "ontology-scoped-relation-admission-v3",
                "ontology-scoped-relation-admission-v4",
                "ontology-scoped-relation-admission-v5",
                "ontology-admission-with-citation-lifecycle",
                "ontology-admission-from-reviewed-native-readings",
                "ontology-admission-from-issue-guided-native-review",
                "ontology-protected-by-target-admission-v1" ->
                new ModuleArtifactContract(
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher",
                    "ontology-admission.json",
                    CanonicalEnvelopeKind.STANDALONE_JSON);
            default -> null;
          };
      case "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT" ->
          ("ontology-refinement-log-v1".equals(schema)
                  || "ontology-refinement-log-v2".equals(schema)
                  || "ontology-refinement-log-v3".equals(schema)
                  || "ontology-native-relation-adoption-log-v1".equals(schema)
                  || "ontology-refinement-protected-log-v1".equals(schema)
                  || "ontology-semantic-handoff-log-v1".equals(schema)
                  || "ontology-current-business-view-log-v1".equals(schema)
                  || "ontology-current-business-view-log-v2".equals(schema)
                  || "ontology-current-business-view-log-v3".equals(schema)
                  || "ontology-reviewed-composition-log-v1".equals(schema)
                  || "ontology-scoped-relation-log-v1".equals(schema)
                  || "ontology-scoped-relation-log-v2".equals(schema)
                  || "ontology-scoped-relation-log-v3".equals(schema)
                  || "ontology-scoped-relation-log-v4".equals(schema)
                  || "ontology-scoped-relation-log-v5".equals(schema)
                  || "ontology-log-from-reviewed-native-readings".equals(schema)
                  || "ontology-log-from-issue-guided-native-review".equals(schema)
                  || "ontology-refinement-log-with-citation-lifecycle".equals(schema)
                  || "ontology-protected-by-target-log-v1".equals(schema))
              ? new ModuleArtifactContract(
                  AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                  6,
                  "ontology-catalog-publisher",
                  "ontology-refinement.jsonl",
                  CanonicalEnvelopeKind.CANONICAL_JSONL)
              : null;
      default -> null;
    };
  }

  private static ModuleArtifactContract moduleArtifactContract(CanonicalModulePayload payload) {
    ModuleArtifactContract ontologyContract = ontologyArtifactContract(payload);
    if (ontologyContract != null) return ontologyContract;
    ModuleArtifactContract businessProcessContract = businessProcessArtifactContract(payload);
    if (businessProcessContract != null) {
      return businessProcessContract;
    }
    ModuleArtifactContract activityContract = activityArtifactContract(payload);
    if (activityContract != null) {
      return activityContract;
    }
    ModuleArtifactContract verifiedSourceInventoryContract =
        verifiedSourceInventoryArtifactContract(payload);
    if (verifiedSourceInventoryContract != null) {
      return verifiedSourceInventoryContract;
    }
    ModuleArtifactContract businessFlowMaterialContract =
        businessFlowMaterialArtifactContract(payload);
    if (businessFlowMaterialContract != null) {
      return businessFlowMaterialContract;
    }
    if ("APPLICATION_DISCOVERY_JAVA_COMPILATION_ENVIRONMENT".equals(payload.artifactType())
        && "java-compilation-environment-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          5,
          "java-analysis-readiness",
          "java-compilation-environment.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("APPLICATION_DISCOVERY_JAVA_ANALYSIS_READINESS".equals(payload.artifactType())
        && "java-analysis-readiness-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          5,
          "java-analysis-readiness",
          "java-analysis-readiness.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("APPLICATION_DISCOVERY_FRONTEND_HTTP_INDEX".equals(payload.artifactType())
        && ("frontend-http-index-v1".equals(payload.schemaVersion())
            || "frontend-http-index-v2".equals(payload.schemaVersion())
            || "frontend-http-index-v3".equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          6,
          "frontend-http-discovery",
          "frontend-http-index.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("APPLICATION_DISCOVERY_APPLICATION_PROFILE_DRAFT".equals(payload.artifactType())
        && "application-discovery-application-profile-draft-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          1,
          "application-profile",
          "application-profile-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("APPLICATION_DISCOVERY_HTTP_ENTRY_DISCOVERY".equals(payload.artifactType())
        && "application-discovery-http-entry-discovery-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          2,
          "http-entry",
          "http-entry-discovery.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("APPLICATION_DISCOVERY_MAPPER_CATALOG_DRAFT".equals(payload.artifactType())
        && "application-discovery-mapper-catalog-draft-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          3,
          "mapper-catalog",
          "mapper-catalog-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("APPLICATION_DISCOVERY_APPLICATION_PROFILE".equals(payload.artifactType())
        && "application-discovery-application-profile-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          4,
          "publish",
          "application-profile.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("APPLICATION_DISCOVERY_CAPABILITY_REPORT".equals(payload.artifactType())
        && ("application-discovery-capability-report-v2".equals(payload.schemaVersion())
            || "application-capabilities-from-admitted-classpath".equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          4,
          "publish",
          "capability-report.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("APPLICATION_DISCOVERY_ENTRY_POINTS".equals(payload.artifactType())
        && "application-discovery-entry-points-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          4,
          "publish",
          "entry-points.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("APPLICATION_DISCOVERY_MAPPER_CATALOG".equals(payload.artifactType())
        && "application-discovery-mapper-catalog-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.APPLICATION_DISCOVERY,
          4,
          "publish",
          "mapper-catalog.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("PROGRAM_GRAPHS_CODE_STRUCTURE_DRAFT".equals(payload.artifactType())
        && "program-graphs-code-structure-draft-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          1,
          "code-structure",
          "code-structure-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROGRAM_GRAPHS_CALL_GRAPH_DRAFT".equals(payload.artifactType())
        && "program-graphs-call-graph-draft-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          2,
          "call-graph",
          "call-graph-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROGRAM_GRAPHS_CONTROL_FLOW_DRAFT".equals(payload.artifactType())
        && "program-graphs-control-flow-draft-v4".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          3,
          "control-flow",
          "control-flow-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROGRAM_GRAPHS_DATA_FLOW_DRAFT".equals(payload.artifactType())
        && "program-graphs-data-flow-draft-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          4,
          "data-flow",
          "data-flow-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROGRAM_GRAPHS_EVIDENCE_GRAPH_DRAFT".equals(payload.artifactType())
        && "program-graphs-evidence-graph-draft-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          5,
          "evidence-graph",
          "evidence-graph-draft.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROGRAM_GRAPHS_CODE_STRUCTURE_GRAPH".equals(payload.artifactType())
        && "program-graphs-code-structure-graph-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "code-structure-graph.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_CALL_GRAPH".equals(payload.artifactType())
        && "program-graphs-call-graph-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "call-graph.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_CONTROL_FLOW_GRAPH".equals(payload.artifactType())
        && "program-graphs-control-flow-graph-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "control-flow-graph.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_DATA_FLOW_GRAPH".equals(payload.artifactType())
        && "program-graphs-data-flow-graph-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "data-flow-graph.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_EVIDENCE_GRAPH".equals(payload.artifactType())
        && "program-graphs-evidence-graph-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "evidence-graph.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_GRAPH_GAP".equals(payload.artifactType())
        && "program-graphs-graph-gap-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "graph-gaps.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("PROGRAM_GRAPHS_GRAPH_INDEX".equals(payload.artifactType())
        && "program-graphs-graph-index-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          6,
          "publish",
          "graph-index.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROGRAM_GRAPHS_JAVA_CODE_INDEX".equals(payload.artifactType())
        && ("java-code-index-v2".equals(payload.schemaVersion())
            || "java-code-index-v3".equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROGRAM_GRAPHS,
          7,
          "java-code-index",
          "java-code-index.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("BUSINESS_FLOWS_FLOW_COMPILATION".equals(payload.artifactType())
        && "business-flows-flow-compilation-v6".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          1,
          "flow-compiler",
          "flow-compilation.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("BUSINESS_FLOWS_CAPSULE_PROJECTION".equals(payload.artifactType())
        && "business-flows-capsule-projection-v11".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          2,
          "capsule-projector",
          "capsule-projection.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("BUSINESS_FLOWS_FLOW_SLICES".equals(payload.artifactType())
        && "business-flows-flow-slices-v6".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          3,
          "publish",
          "flow-slices.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("BUSINESS_FLOWS_FLOW_COVERAGE".equals(payload.artifactType())
        && "business-flows-flow-coverage-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          3,
          "publish",
          "flow-coverage.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("BUSINESS_FLOWS_ENTRY_DISPOSITION".equals(payload.artifactType())
        && "business-flows-entry-disposition-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          3,
          "publish",
          "entry-dispositions.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("BUSINESS_FLOWS_EVIDENCE_CAPSULE".equals(payload.artifactType())
        && "business-flows-evidence-capsule-v9".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          3,
          "publish",
          "evidence-capsules.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("BUSINESS_FLOWS_FLOW_GAP".equals(payload.artifactType())
        && "business-flows-flow-gap-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.BUSINESS_FLOWS,
          3,
          "publish",
          "flow-gaps.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("FLOW_INTERPRETATION_BUSINESS_MATERIAL".equals(payload.artifactType())
        && "flow-interpretation-business-material-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.FLOW_INTERPRETATION,
          10,
          "business-material-builder",
          "business-materials.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("BUSINESS_DOCUMENT_REPORT".equals(payload.artifactType())
        && "business-document-report-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.NINE_SECTION_DOCUMENT,
          1,
          "business-report-publisher",
          "business-report.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("BUSINESS_DOCUMENT_MARKDOWN".equals(payload.artifactType())
        && "business-document-markdown-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.NINE_SECTION_DOCUMENT,
          1,
          "business-report-publisher",
          "document.md",
          CanonicalEnvelopeKind.RAW_UTF8);
    }
    if ("BUSINESS_DOCUMENT_VALIDATION".equals(payload.artifactType())
        && "business-document-validation-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.NINE_SECTION_DOCUMENT,
          1,
          "business-report-publisher",
          "report-validation.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("BUSINESS_DOCUMENT_SOURCE_REFERENCES".equals(payload.artifactType())
        && "business-document-source-references-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.NINE_SECTION_DOCUMENT,
          1,
          "business-report-publisher",
          "source-refs.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("PROVEN_CODE_FACTS_FACT_CANDIDATE_SET".equals(payload.artifactType())
        && "proven-code-facts-fact-candidate-set-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          1,
          "candidates",
          "fact-candidate-set.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PERSISTENCE_MATERIAL_INDEX".equals(payload.artifactType())
        && ("persistence-material-index-v1".equals(payload.schemaVersion())
            || "persistence-material-index-v2".equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          4,
          "persistence-analysis",
          "persistence-material-index.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("PROVEN_CODE_FACTS_PROOF_DECISION_SET".equals(payload.artifactType())
        && "proven-code-facts-proof-decision-set-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          2,
          "proofs",
          "proof-decision-set.json",
          CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    }
    if ("PROVEN_CODE_FACTS_FACT_ACCOUNTING".equals(payload.artifactType())
        && ("proven-code-facts-fact-accounting-v3".equals(payload.schemaVersion())
            || "proven-code-facts-fact-accounting-v4".equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          3,
          "publish",
          "fact-accounting.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROVEN_CODE_FACTS_GAP_LEDGER".equals(payload.artifactType())
        && "proven-code-facts-gap-ledger-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          3,
          "publish",
          "gap-ledger.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROVEN_CODE_FACTS_PROOF_PACK".equals(payload.artifactType())
        && "proven-code-facts-proof-pack-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          3,
          "publish",
          "proof-pack.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("PROVEN_CODE_FACTS_PROVEN_FACTS".equals(payload.artifactType())
        && "proven-code-facts-proven-facts-v3".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.PROVEN_CODE_FACTS,
          3,
          "publish",
          "proven-facts.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    throw invalidInstall();
  }

  private static ModuleArtifactContract activityArtifactContract(CanonicalModulePayload payload) {
    if ("FLOW_INTERPRETATION_ACTIVITY_COVERAGE".equals(payload.artifactType())
        && ("flow-interpretation-activity-coverage-v2".equals(payload.schemaVersion())
            || "flow-interpretation-activity-coverage-v3".equals(payload.schemaVersion())
            || "flow-interpretation-activity-coverage-v4".equals(payload.schemaVersion())
            || BusinessReadingPublicationContract.ACTIVITY_COVERAGE.equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.FLOW_INTERPRETATION,
          11,
          "activity-explainer",
          "activity-coverage.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("FLOW_INTERPRETATION_ACTIVITY_EXPLANATIONS".equals(payload.artifactType())
        && ("flow-interpretation-activity-explanations-v1".equals(payload.schemaVersion())
            || "flow-interpretation-activity-explanations-v2".equals(payload.schemaVersion())
            || BusinessReadingPublicationContract.ACTIVITIES.equals(payload.schemaVersion()))) {
      return new ModuleArtifactContract(
          AnalysisStepKey.FLOW_INTERPRETATION,
          11,
          "activity-explainer",
          "activity-explanations.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    return null;
  }

  private static ModuleArtifactContract businessProcessArtifactContract(
      CanonicalModulePayload payload) {
    String semanticFile = switch (payload.artifactType()) {
      case "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES_MARKDOWN" -> "business-processes.md";
      case "REPOSITORY_KNOWLEDGE_PROCESS_COVERAGE" -> "process-coverage.json";
      case "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_CATALOG" -> "repository-business-process-catalog.json";
      case "REPOSITORY_KNOWLEDGE_SOURCE_REFERENCES" -> "source-refs.jsonl";
      case "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_SOURCES_MARKDOWN" -> "sources.md";
      default -> null;
    };
    if (semanticFile != null
        && BusinessReadingPublicationContract.processSchema(payload.artifactType()).equals(payload.schemaVersion())) {
      CanonicalEnvelopeKind envelope = semanticFile.endsWith(".md") ? CanonicalEnvelopeKind.RAW_UTF8
          : semanticFile.endsWith(".jsonl") ? CanonicalEnvelopeKind.CANONICAL_JSONL : CanonicalEnvelopeKind.STANDALONE_JSON;
      return new ModuleArtifactContract(AnalysisStepKey.REPOSITORY_KNOWLEDGE, 1,
          "business-process-publisher", semanticFile, envelope);
    }

    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES".equals(payload.artifactType())
        && "repository-knowledge-business-processes-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "process-explainer",
          "business-processes.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    if ("REPOSITORY_KNOWLEDGE_PROCESS_COVERAGE".equals(payload.artifactType())
        && "repository-knowledge-process-coverage-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "process-explainer",
          "process-coverage.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_KNOWLEDGE".equals(payload.artifactType())
        && "repository-knowledge-business-knowledge-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "process-explainer",
          "repository-business-knowledge.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_CATALOG".equals(payload.artifactType())
        && "repository-business-process-catalog-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "repository-business-process-catalog.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_PROCESS_COVERAGE".equals(payload.artifactType())
        && "repository-business-process-coverage-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "process-coverage.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES_MARKDOWN".equals(payload.artifactType())
        && "repository-business-process-markdown-v2".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "business-processes.md",
          CanonicalEnvelopeKind.RAW_UTF8);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_SOURCES_MARKDOWN".equals(payload.artifactType())
        && "repository-business-process-sources-markdown-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "sources.md",
          CanonicalEnvelopeKind.RAW_UTF8);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_CATALOG".equals(payload.artifactType())
        && "repository-business-process-catalog-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "repository-business-process-catalog.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_PROCESS_COVERAGE".equals(payload.artifactType())
        && "repository-business-process-coverage-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "process-coverage.json",
          CanonicalEnvelopeKind.STANDALONE_JSON);
    }
    if ("REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES_MARKDOWN".equals(payload.artifactType())
        && "repository-business-process-markdown-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "business-processes.md",
          CanonicalEnvelopeKind.RAW_UTF8);
    }
    if ("REPOSITORY_KNOWLEDGE_SOURCE_REFERENCES".equals(payload.artifactType())
        && "repository-business-process-source-references-v1".equals(payload.schemaVersion())) {
      return new ModuleArtifactContract(
          AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          1,
          "business-process-publisher",
          "source-refs.jsonl",
          CanonicalEnvelopeKind.CANONICAL_JSONL);
    }
    return null;
  }

  private record ValidatedModuleInstall(
      ModuleInstallRequest request,
      List<ArtifactDescriptor> descriptors,
      ModuleReceipt receipt,
      ImmutableBytes receiptBytes,
      ModulePublicationReference reference) {}

  private record ReceiptBytes(ModuleReceipt receipt, ImmutableBytes canonicalUtf8) {}

  private record ModuleArtifactContract(
      AnalysisStepKey analysisStepKey,
      int moduleNumber,
      String moduleKey,
      String fileName,
      CanonicalEnvelopeKind envelopeKind) {
    private AnalysisStepModuleAddress addressFor(AnalysisRunId runId) {
      return new AnalysisStepModuleAddress(runId, analysisStepKey, moduleNumber, moduleKey);
    }
  }
}
