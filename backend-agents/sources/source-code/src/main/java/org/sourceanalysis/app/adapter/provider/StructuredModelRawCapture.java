package org.sourceanalysis.app.adapter.provider;

import java.util.Arrays;
import java.util.Objects;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded receipt of actual visible model-response bytes. */
public record StructuredModelRawCapture(
    Status status, ImmutableBytes capturedUtf8, long actualBytes, long retentionLimitBytes) {
  public static final long RETENTION_LIMIT_BYTES = 8L * 1_048_576L;

  public enum Status { COMPLETE, CAPTURE_TRUNCATED, NOT_AVAILABLE }

  public StructuredModelRawCapture {
    status = Objects.requireNonNull(status, "capture status");
    if (retentionLimitBytes != RETENTION_LIMIT_BYTES) {
      throw new IllegalArgumentException("raw retention limit is fixed at eight MiB");
    }
    if (capturedUtf8 != null) capturedUtf8 = ImmutableBytes.copyOf(capturedUtf8.copyToByteArray());
    switch (status) {
      case NOT_AVAILABLE -> {
        if (capturedUtf8 != null || actualBytes != -1) throw new IllegalArgumentException("unavailable capture state is invalid");
      }
      case COMPLETE -> {
        if (capturedUtf8 == null || actualBytes < 0 || actualBytes != capturedUtf8.size() || actualBytes > retentionLimitBytes) {
          throw new IllegalArgumentException("complete capture state is invalid");
        }
      }
      case CAPTURE_TRUNCATED -> {
        if (capturedUtf8 == null || actualBytes <= retentionLimitBytes || capturedUtf8.size() != retentionLimitBytes) {
          throw new IllegalArgumentException("truncated capture state is invalid");
        }
      }
    }
  }

  public static StructuredModelRawCapture unavailable() {
    return new StructuredModelRawCapture(Status.NOT_AVAILABLE, null, -1, RETENTION_LIMIT_BYTES);
  }

  public static StructuredModelRawCapture fromActual(ImmutableBytes actual) {
    Objects.requireNonNull(actual, "actual model response");
    byte[] bytes = actual.copyToByteArray();
    if (bytes.length <= RETENTION_LIMIT_BYTES) {
      return new StructuredModelRawCapture(Status.COMPLETE, ImmutableBytes.copyOf(bytes), bytes.length, RETENTION_LIMIT_BYTES);
    }
    return new StructuredModelRawCapture(
        Status.CAPTURE_TRUNCATED,
        ImmutableBytes.copyOf(Arrays.copyOf(bytes, (int) RETENTION_LIMIT_BYTES)),
        bytes.length,
        RETENTION_LIMIT_BYTES);
  }
}
