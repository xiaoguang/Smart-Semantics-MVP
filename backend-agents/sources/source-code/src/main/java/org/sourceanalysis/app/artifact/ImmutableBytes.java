package org.sourceanalysis.app.artifact;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable byte content with defensive-copy boundaries and value-based equality.
 *
 * <p>{@link #copyOf(byte[])} copies its source immediately, and {@link #copyToByteArray()} returns
 * a new copy on every invocation. Equality and hash codes are based on the complete byte content,
 * never backing-array identity.
 */
public final class ImmutableBytes {

  private final byte[] ownedCopy;

  private ImmutableBytes(byte[] ownedCopy) {
    this.ownedCopy = ownedCopy;
  }

  /** Returns an immutable value holding a defensive copy of {@code source}. */
  public static ImmutableBytes copyOf(byte[] source) {
    Objects.requireNonNull(source, "source");
    return new ImmutableBytes(Arrays.copyOf(source, source.length));
  }

  /** Returns the number of bytes in this value. */
  public int size() {
    return ownedCopy.length;
  }

  /** Returns a new defensive copy of this value's bytes. */
  public byte[] copyToByteArray() {
    return Arrays.copyOf(ownedCopy, ownedCopy.length);
  }

  /**
   * Opens an independent read-only stream over this value's owned bytes.
   *
   * <p>The stream's transfer operations never expose the backing array and do not copy the
   * complete value.
   */
  public InputStream openStream() {
    // Preserve InputStream's buffered transferTo implementation instead of ByteArrayInputStream's.
    return new FilterInputStream(new ByteArrayInputStream(ownedCopy)) {};
  }

  @Override
  public boolean equals(Object other) {
    return this == other
        || (other instanceof ImmutableBytes immutableBytes
            && Arrays.equals(ownedCopy, immutableBytes.ownedCopy));
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(ownedCopy);
  }
}
