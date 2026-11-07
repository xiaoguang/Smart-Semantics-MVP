package org.sourceanalysis.app.artifact;

import java.util.List;
import java.util.Set;

/** The path-free storage boundary for canonical module artifacts and receipt-last publications. */
public interface CanonicalModuleArtifactStore {

  /** Installs one complete module publication or verifies an equivalent installed publication. */
  InstalledModulePublication install(ModuleInstallRequest request);

  /** Resolves the effective identity policy for a producer before it computes a payload ID. */
  CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key);

  /** Fresh-reopens and verifies one complete module publication by content identity. */
  ReopenedModulePublication reopen(ModulePublicationReference reference);

  /**
   * Verifies the receipt and inventory, and only the bytes of explicitly selected payloads.
   * This does not establish payload semantics or verify unselected payload bytes.
   */
  default PublicationBytesVerification verifyPublicationBytes(
      ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
    throw new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
  }

  /** Returns bytes verified against a publication receipt, without asserting semantic replay. */
  default VerifiedPublicationBytes readVerifiedPublicationBytes(
      ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
    throw new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
  }

  /** A side-effect-free visitor; its result is released only after the complete payload is verified. */
  @FunctionalInterface
  interface PayloadStreamVisitor<T> {
    T visit(ArtifactDescriptor descriptor, java.io.InputStream input) throws java.io.IOException;
  }

  /** Verifies selected payloads, streams them a second time, and releases results only after revalidation. */
  default <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(ModulePublicationReference reference,
      Set<String> selectedPayloadFileNames, PayloadStreamVisitor<T> visitor) {
    throw new ArtifactStoreException("MODULE_PUBLICATION_INVALID");
  }

  record VerifiedPayloadVisit<T>(ArtifactDescriptor descriptor, T value) {}

  final class VerifiedPayloadVisits<T> {
    private final ModuleReceipt receipt;
    private final List<VerifiedPayloadVisit<T>> payloads;
    private final long verifiedBytes;
    private final long streamedBytes;

    VerifiedPayloadVisits(ModuleReceipt receipt, List<VerifiedPayloadVisit<T>> payloads,
        long verifiedBytes, long streamedBytes) {
      this.receipt = receipt;
      this.payloads = List.copyOf(payloads);
      this.verifiedBytes = verifiedBytes;
      this.streamedBytes = streamedBytes;
    }
    public ModuleReceipt receipt() { return receipt; }
    public List<VerifiedPayloadVisit<T>> payloads() { return payloads; }
    public long verifiedBytes() { return verifiedBytes; }
    public long streamedBytes() { return streamedBytes; }
  }

  /** Store-created carrier of exactly the selected, byte-verified payloads. */
  final class VerifiedPublicationBytes {
    private final ModuleReceipt receipt;
    private final List<VerifiedPayloadBytes> payloads;
    private final long verifiedBytes;
    private final long capturedBytes;

    VerifiedPublicationBytes(ModuleReceipt receipt, List<VerifiedPayloadBytes> payloads,
        long verifiedBytes, long capturedBytes) {
      this.receipt = receipt;
      this.payloads = List.copyOf(payloads);
      this.verifiedBytes = verifiedBytes;
      this.capturedBytes = capturedBytes;
    }

    public ModuleReceipt receipt() { return receipt; }
    public List<VerifiedPayloadBytes> payloads() { return payloads; }
    public long verifiedBytes() { return verifiedBytes; }
    public long capturedBytes() { return capturedBytes; }
  }

  /** Bytes checked against the matching descriptor; no semantic validation is implied. */
  final class VerifiedPayloadBytes {
    private final ArtifactDescriptor descriptor;
    private final ImmutableBytes bytes;

    VerifiedPayloadBytes(ArtifactDescriptor descriptor, ImmutableBytes bytes) {
      this.descriptor = descriptor;
      this.bytes = bytes;
    }

    public ArtifactDescriptor descriptor() { return descriptor; }
    public ImmutableBytes bytes() { return bytes; }
  }

  /** The actual receipt and descriptors whose bytes were checked by the store. */
  final class PublicationBytesVerification {
    private final ModuleReceipt receipt;
    private final List<ArtifactDescriptor> checkedPayloads;

    PublicationBytesVerification(ModuleReceipt receipt, List<ArtifactDescriptor> checkedPayloads) {
      this.receipt = receipt;
      this.checkedPayloads = List.copyOf(checkedPayloads);
    }

    public ModuleReceipt receipt() {
      return receipt;
    }

    public List<ArtifactDescriptor> checkedPayloads() {
      return checkedPayloads;
    }
  }
}
