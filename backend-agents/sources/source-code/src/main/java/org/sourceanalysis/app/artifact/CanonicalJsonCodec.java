package org.sourceanalysis.app.artifact;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.StreamWriteConstraints;
import com.fasterxml.jackson.core.json.JsonWriteFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Encodes complete JSON values as the project's compact canonical UTF-8 representation. */
public final class CanonicalJsonCodec {

  private final ObjectReader strictCanonicalReader;
  private final JsonFactory canonicalWriterFactory;

  /** Creates a codec with the fixed canonical JSON rules. */
  public CanonicalJsonCodec() {
    JsonFactory factory =
        JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    strictCanonicalReader =
        new ObjectMapper(factory).reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    canonicalWriterFactory =
        JsonFactory.builder()
            .disable(JsonWriteFeature.WRITE_HEX_UPPER_CASE)
            .disable(JsonWriteFeature.ESCAPE_NON_ASCII)
            .disable(JsonWriteFeature.ESCAPE_FORWARD_SLASHES)
            .enable(JsonWriteFeature.COMBINE_UNICODE_SURROGATES_IN_UTF8)
            .streamWriteConstraints(
                StreamWriteConstraints.builder().maxNestingDepth(Integer.MAX_VALUE).build())
            .build();
  }

  /**
   * Encodes {@code value} as compact UTF-8 without a byte-order mark, insignificant whitespace, or
   * final line feed.
   *
   * @throws IllegalArgumentException when a value is not representable by the canonical JSON rules
   */
  public ImmutableBytes encodeCanonical(JsonNode value) {
    Objects.requireNonNull(value, "value");

    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try (JsonGenerator generator = canonicalWriterFactory.createGenerator(output)) {
      appendCanonical(value, generator);
    } catch (IOException exception) {
      throw new IllegalArgumentException("canonical JSON cannot be encoded", exception);
    }
    return ImmutableBytes.copyOf(output.toByteArray());
  }

  /** Writes the same canonical bytes to a caller-owned sink without retaining the full encoding. */
  public void writeCanonical(JsonNode value, java.io.OutputStream output) throws IOException {
    Objects.requireNonNull(value, "value");
    Objects.requireNonNull(output, "canonical output");
    try (JsonGenerator generator = canonicalWriterFactory.createGenerator(output)
        .disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET)) {
      appendCanonical(value, generator);
    }
  }

  /**
   * Parses canonical JSON bytes after proving that this codec reproduces those exact bytes.
   *
   * @throws IllegalArgumentException when the bytes are malformed, noncanonical, or not one JSON
   *     value
   */
  public JsonNode parseCanonical(ImmutableBytes canonicalUtf8) {
    Objects.requireNonNull(canonicalUtf8, "canonicalUtf8");

    JsonNode parsed = parseStrictJson(canonicalUtf8);
    try (var expected = canonicalUtf8.openStream()) {
      CanonicalComparison output = new CanonicalComparison(expected, canonicalUtf8.size());
      // Complete the writer even after a mismatch: a later unsupported value or malformed
      // Unicode scalar must retain its original encoding error rather than a byte mismatch.
      writeCanonical(parsed, output);
      if (!output.completeAndMatches()) {
        throw new IllegalArgumentException("JSON bytes are not canonical");
      }
    } catch (IOException exception) {
      throw new IllegalArgumentException("canonical JSON cannot be encoded", exception);
    }
    return parsed;
  }

  /** Compares canonical output with the privately owned input without retaining another encoding. */
  private static final class CanonicalComparison extends java.io.OutputStream {
    private final java.io.InputStream expected;
    private final byte[] scratch;
    private boolean matches = true;

    private CanonicalComparison(java.io.InputStream expected, int inputSize) {
      this.expected = expected;
      this.scratch = new byte[Math.max(1, Math.min(8192, inputSize))];
    }

    @Override
    public void write(int value) throws IOException {
      if (expected.read() != (value & 0xff)) matches = false;
    }

    @Override
    public void write(byte[] value, int offset, int length) throws IOException {
      Objects.checkFromIndexSize(offset, length, value.length);
      int position = offset;
      int remaining = length;
      while (remaining > 0) {
        int count = Math.min(remaining, scratch.length);
        int read = expected.readNBytes(scratch, 0, count);
        if (read != count) matches = false;
        for (int index = 0; index < read; index++) {
          if (value[position + index] != scratch[index]) matches = false;
        }
        position += count;
        remaining -= count;
      }
    }

    private boolean completeAndMatches() throws IOException {
      return expected.read() == -1 && matches;
    }
  }

  /**
   * Parses one strict UTF-8 JSON value without requiring its transport bytes to be canonical.
   *
   * <p>This is the ingress boundary for external JSON responses. Callers must canonicalize the
   * returned value before persistence or content identity calculation.
   */
  public JsonNode parseStrictJson(ImmutableBytes utf8Json) {
    Objects.requireNonNull(utf8Json, "utf8Json");

    byte[] input = utf8Json.copyToByteArray();
    rejectByteOrderMark(input);
    requireStrictUtf8(input);

    JsonNode parsed;
    try {
      parsed = strictCanonicalReader.readTree(input);
    } catch (IOException exception) {
      throw new IllegalArgumentException("canonical JSON cannot be parsed", exception);
    }
    if (parsed == null) {
      throw new IllegalArgumentException("canonical JSON must contain one value");
    }
    return parsed;
  }

  /** Strictly parses external JSON and returns its single canonical internal representation. */
  public ImmutableBytes canonicalizeStrictJson(ImmutableBytes utf8Json) {
    return encodeCanonical(parseStrictJson(utf8Json));
  }

  private void rejectByteOrderMark(byte[] input) {
    if (input.length >= 3
        && Byte.toUnsignedInt(input[0]) == 0xef
        && Byte.toUnsignedInt(input[1]) == 0xbb
        && Byte.toUnsignedInt(input[2]) == 0xbf) {
      throw new IllegalArgumentException("canonical JSON must not contain a byte-order mark");
    }
  }

  private void requireStrictUtf8(byte[] input) {
    try {
      CharsetDecoder decoder =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT);
      ByteBuffer bytes = ByteBuffer.wrap(input);
      // UTF-8 bytes bound the number of UTF-16 units. Tiny JSON values do not need a
      // fresh 32 KiB scratch array; large values retain the same bounded decode loop.
      CharBuffer characters = CharBuffer.allocate(Math.max(1, Math.min(16 * 1024, input.length)));
      while (true) {
        CoderResult result = decoder.decode(bytes, characters, true);
        if (result.isError()) {
          result.throwException();
        }
        if (result.isUnderflow()) {
          break;
        }
        characters.clear();
      }
      while (true) {
        CoderResult result = decoder.flush(characters);
        if (result.isError()) {
          result.throwException();
        }
        if (result.isUnderflow()) {
          break;
        }
        characters.clear();
      }
    } catch (CharacterCodingException exception) {
      throw new IllegalArgumentException("canonical JSON must be strict UTF-8", exception);
    }
  }

  private void appendCanonical(JsonNode value, JsonGenerator encoded) throws IOException {
    if (value.isObject()) {
      appendObject(value, encoded);
    } else if (value.isArray()) {
      appendArray(value, encoded);
    } else if (value.isTextual()) {
      requireUnicodeScalars(value.textValue());
      encoded.writeString(value.textValue());
    } else if (value.isIntegralNumber()) {
      encoded.writeNumber(value.bigIntegerValue());
    } else if (value.isBoolean()) {
      encoded.writeBoolean(value.booleanValue());
    } else if (value.isNull()) {
      encoded.writeNull();
    } else {
      throw new IllegalArgumentException("value is not a canonical JSON value");
    }
  }

  private void appendObject(JsonNode value, JsonGenerator encoded) throws IOException {
    List<ObjectField> fields = new ArrayList<>();
    value
        .fields()
        .forEachRemaining(
            field ->
                fields.add(
                    new ObjectField(field.getKey(), field.getValue(), utf8Bytes(field.getKey()))));
    fields.sort(
        Comparator.comparing(ObjectField::utf8Name, CanonicalJsonCodec::compareUnsignedBytes));

    encoded.writeStartObject();
    for (int index = 0; index < fields.size(); index++) {
      ObjectField field = fields.get(index);
      encoded.writeFieldName(field.name());
      appendCanonical(field.value(), encoded);
    }
    encoded.writeEndObject();
  }

  private void appendArray(JsonNode value, JsonGenerator encoded) throws IOException {
    encoded.writeStartArray();
    for (int index = 0; index < value.size(); index++) {
      appendCanonical(value.get(index), encoded);
    }
    encoded.writeEndArray();
  }

  private byte[] utf8Bytes(String value) {
    requireUnicodeScalars(value);
    return value.getBytes(StandardCharsets.UTF_8);
  }

  private void requireUnicodeScalars(String value) {
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (Character.isHighSurrogate(character)) {
        if (index + 1 == value.length() || !Character.isLowSurrogate(value.charAt(index + 1))) {
          throw new IllegalArgumentException("string contains an unpaired surrogate");
        }
        index++;
      } else if (Character.isLowSurrogate(character)) {
        throw new IllegalArgumentException("string contains an unpaired surrogate");
      }
    }
  }

  private static int compareUnsignedBytes(byte[] first, byte[] second) {
    int commonLength = Math.min(first.length, second.length);
    for (int index = 0; index < commonLength; index++) {
      int comparison =
          Integer.compare(Byte.toUnsignedInt(first[index]), Byte.toUnsignedInt(second[index]));
      if (comparison != 0) {
        return comparison;
      }
    }
    return Integer.compare(first.length, second.length);
  }

  private record ObjectField(String name, JsonNode value, byte[] utf8Name) {}
}
