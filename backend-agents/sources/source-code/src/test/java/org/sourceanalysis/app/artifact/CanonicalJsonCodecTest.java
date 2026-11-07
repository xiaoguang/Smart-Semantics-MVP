package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.BinaryNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.POJONode;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class CanonicalJsonCodecTest {

  @Test
  void encodesCanonicalObjectWithUtf8ByteOrderedKeys() {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode value = mapper.createObjectNode();

    ArrayNode orderedArray = mapper.createArrayNode();
    orderedArray.add("first");
    orderedArray.add(7);
    orderedArray.add(false);

    ObjectNode nestedObject = mapper.createObjectNode();
    nestedObject.put("b", 2);
    nestedObject.put("a", 1);
    nestedObject.put("ñ", "sí");

    value.set("zeta", orderedArray);
    value.put("é", "café");
    value.putNull("nothing");
    value.put("unsigned", 42);
    value.put("signed", -17);
    value.set("nested", nestedObject);

    ImmutableBytes encoded = new CanonicalJsonCodec().encodeCanonical(value);
    byte[] actual = encoded.copyToByteArray();

    // Hand-authored canonical compact JSON: UTF-8, no BOM, and no final LF.
    byte[] expected =
        "{\"nested\":{\"a\":1,\"b\":2,\"ñ\":\"sí\"},\"nothing\":null,\"signed\":-17,\"unsigned\":42,\"zeta\":[\"first\",7,false],\"é\":\"café\"}"
            .getBytes(StandardCharsets.UTF_8);

    assertThat(actual).containsExactly(expected);
    assertThat(actual[actual.length - 1]).isNotEqualTo((byte) '\n');
    assertThat(actual[0]).isNotEqualTo((byte) 0xef);
  }

  @Test
  void parseCanonicalRejectsOtherwiseValidJsonWithInsignificantWhitespace() {
    ImmutableBytes nonCanonical =
        ImmutableBytes.copyOf("{\"key\": \"value\"}".getBytes(StandardCharsets.UTF_8));

    assertThatThrownBy(() -> new CanonicalJsonCodec().parseCanonical(nonCanonical))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void ordersSupplementaryPlaneKeyAfterUe000ByUnsignedUtf8Bytes() {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode value = mapper.createObjectNode();
    value.put("\uD83D\uDE00", 1);
    value.put("\uE000", 2);

    ImmutableBytes actual = new CanonicalJsonCodec().encodeCanonical(value);
    ImmutableBytes expected =
        ImmutableBytes.copyOf(
            "{\"\uE000\":2,\"\uD83D\uDE00\":1}".getBytes(StandardCharsets.UTF_8));

    assertThat(actual).isEqualTo(expected);
  }

  @Test
  void encodesAllControlCharactersWithTheCanonicalEscapeSpellings() {
    ObjectMapper mapper = new ObjectMapper();
    StringBuilder controls = new StringBuilder();
    for (char character = 0; character <= 0x1f; character++) {
      controls.append(character);
    }

    ImmutableBytes actual =
        new CanonicalJsonCodec()
            .encodeCanonical(mapper.getNodeFactory().textNode(controls.toString()));
    String expectedJson =
        "\""
            + "\\u0000\\u0001\\u0002\\u0003\\u0004\\u0005\\u0006\\u0007"
            + "\\b\\t\\n\\u000b\\f\\r\\u000e\\u000f"
            + "\\u0010\\u0011\\u0012\\u0013\\u0014\\u0015\\u0016\\u0017"
            + "\\u0018\\u0019\\u001a\\u001b\\u001c\\u001d\\u001e\\u001f"
            + "\"";

    assertThat(actual)
        .isEqualTo(ImmutableBytes.copyOf(expectedJson.getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void preservesQuotesBackslashesSlashesLatinCjkEmojiIntegersArrayOrderAndNull() {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode value = mapper.createObjectNode();
    value.put("text", "Latin café 中文 😀 / \" and \\ ");
    value.put("large", new BigInteger("1234567890123456789012345678901234567890"));
    ArrayNode ordered = mapper.createArrayNode();
    ordered.add(3);
    ordered.add(1);
    ordered.add(2);
    ordered.addNull();
    ordered.add("😀");
    value.set("array", ordered);

    ImmutableBytes expected =
        ImmutableBytes.copyOf(
            ("{\"array\":[3,1,2,null,\"😀\"],"
                    + "\"large\":1234567890123456789012345678901234567890,"
                    + "\"text\":\"Latin café 中文 😀 / \\\" and \\\\ \"}")
                .getBytes(StandardCharsets.UTF_8));

    assertThat(new CanonicalJsonCodec().encodeCanonical(value)).isEqualTo(expected);
  }

  @Test
  void encodesADeepArrayWithoutSendingTheResultThroughTheConstrainedReader() {
    ObjectMapper mapper = new ObjectMapper();
    int depth = 1001;
    ArrayNode root = mapper.createArrayNode();
    ArrayNode current = root;
    for (int index = 1; index < depth; index++) {
      ArrayNode child = mapper.createArrayNode();
      current.add(child);
      current = child;
    }
    current.addNull();

    String expectedJson = "[".repeat(depth) + "null" + "]".repeat(depth);
    ImmutableBytes encoded = new CanonicalJsonCodec().encodeCanonical(root);

    assertThat(encoded)
        .isEqualTo(ImmutableBytes.copyOf(expectedJson.getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void usesTheJacksonReaderNestingBoundaryForStrictAndCanonicalParsing() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ImmutableBytes depth999 = nestedNullArray(999);
    ImmutableBytes depth1000 = nestedNullArray(1000);
    ImmutableBytes depth1001 = nestedNullArray(1001);

    assertThat(codec.parseStrictJson(depth999)).isNotNull();
    assertThat(codec.parseCanonical(depth999)).isNotNull();
    assertThat(codec.parseStrictJson(depth1000)).isNotNull();
    assertThat(codec.parseCanonical(depth1000)).isNotNull();
    assertThatThrownBy(() -> codec.parseStrictJson(depth1001))
        .isExactlyInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> codec.parseCanonical(depth1001))
        .isExactlyInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void canonicalParsingRejectsNumberSpellingsAcceptedByStrictJson() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();

    for (String wire : List.of("1e0", "1.0", "-0")) {
      ImmutableBytes input = utf8(wire);
      assertThat(codec.parseStrictJson(input).isNumber()).isTrue();
      assertThatThrownBy(() -> codec.parseCanonical(input))
          .isExactlyInstanceOf(IllegalArgumentException.class);
    }

    assertThat(codec.canonicalizeStrictJson(utf8("-0"))).isEqualTo(utf8("0"));
  }

  @Test
  void strictJsonRejectsLeadingPlusAndLeadingZeroNumbersBeforeCanonicalParsing() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();

    for (String wire : List.of("+1", "01")) {
      ImmutableBytes input = utf8(wire);
      assertThatThrownBy(() -> codec.parseStrictJson(input))
          .isExactlyInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> codec.parseCanonical(input))
          .isExactlyInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void keepsReaderBigIntegerLengthBoundSeparateFromUnboundedEncoding() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    String digitsAtReaderLimit = "9".repeat(1000);
    String digitsBeyondReaderLimit = "9".repeat(1001);

    assertThat(codec.parseStrictJson(utf8(digitsAtReaderLimit)).bigIntegerValue().toString())
        .isEqualTo(digitsAtReaderLimit);
    assertThat(codec.parseCanonical(utf8(digitsAtReaderLimit)).bigIntegerValue().toString())
        .isEqualTo(digitsAtReaderLimit);
    assertThatThrownBy(() -> codec.parseStrictJson(utf8(digitsBeyondReaderLimit)))
        .isExactlyInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> codec.parseCanonical(utf8(digitsBeyondReaderLimit)))
        .isExactlyInstanceOf(IllegalArgumentException.class);

    JsonNode unboundedInteger =
        new ObjectMapper()
            .getNodeFactory()
            .numberNode(new BigInteger(digitsBeyondReaderLimit));
    assertThat(codec.encodeCanonical(unboundedInteger)).isEqualTo(utf8(digitsBeyondReaderLimit));
  }

  @Test
  void acceptsLongValuesAndValidFourByteCharactersAtEverySixteenKiBBoundaryShift() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    byte[] emoji = "😀".getBytes(StandardCharsets.UTF_8);

    for (int emojiStart = (16 * 1024) - 3; emojiStart <= 16 * 1024; emojiStart++) {
      ImmutableBytes input = ImmutableBytes.copyOf(jsonWithValueBytes(emojiStart, emoji));

      JsonNode parsed = codec.parseStrictJson(input);
      assertThat(parsed.path("v").textValue()).endsWith("😀");
      assertThat(codec.parseCanonical(input)).isEqualTo(parsed);
      assertThat(codec.encodeCanonical(parsed)).isEqualTo(input);
      assertThat(input.size()).isGreaterThan(16 * 1024);
    }

    ObjectNode longValue = new ObjectMapper().createObjectNode();
    longValue.put("long", "x".repeat(20_000) + "中文😀");
    ImmutableBytes encoded = codec.encodeCanonical(longValue);
    assertThat(encoded.size()).isGreaterThan(16 * 1024);
    assertThat(codec.parseCanonical(encoded)).isEqualTo(longValue);
  }

  @Test
  void rejectsMalformedAndTruncatedUtf8NearEverySixteenKiBBoundaryShift() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    List<byte[]> malformedValues =
        List.of(new byte[] {(byte) 0x80}, new byte[] {(byte) 0xf0, (byte) 0x9f, (byte) 0x98});

    for (int valueStart = (16 * 1024) - 3; valueStart <= 16 * 1024; valueStart++) {
      for (byte[] malformedValue : malformedValues) {
        ImmutableBytes input = ImmutableBytes.copyOf(jsonWithValueBytes(valueStart, malformedValue));

        assertThatThrownBy(() -> codec.parseStrictJson(input))
            .isExactlyInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void keepsStrictIngressSeparateFromTheCanonicalGateForWhitespaceAndEscapes() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ImmutableBytes whitespace = utf8("{\"a\": \"v\"}");
    ImmutableBytes escapedSlash = utf8("{\"a\":\"\\/\"}");
    ImmutableBytes escapedUnicode = utf8("{\"a\":\"\\u0061\"}");

    assertThat(codec.parseStrictJson(whitespace).path("a").textValue()).isEqualTo("v");
    assertThat(codec.parseStrictJson(escapedSlash).path("a").textValue()).isEqualTo("/");
    assertThat(codec.parseStrictJson(escapedUnicode).path("a").textValue()).isEqualTo("a");
    assertThat(codec.canonicalizeStrictJson(whitespace)).isEqualTo(utf8("{\"a\":\"v\"}"));
    assertThat(codec.canonicalizeStrictJson(escapedSlash)).isEqualTo(utf8("{\"a\":\"/\"}"));
    assertThat(codec.canonicalizeStrictJson(escapedUnicode)).isEqualTo(utf8("{\"a\":\"a\"}"));
    assertThatThrownBy(() -> codec.parseCanonical(whitespace))
        .isExactlyInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> codec.parseCanonical(escapedSlash))
        .isExactlyInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> codec.parseCanonical(escapedUnicode))
        .isExactlyInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsDuplicateKeysBomAndTrailingTokensAtTheIllegalArgumentBoundary() {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    List<ImmutableBytes> invalidInputs =
        List.of(
            utf8("{\"a\":1,\"a\":2}"),
            ImmutableBytes.copyOf(new byte[] {(byte) 0xef, (byte) 0xbb, (byte) 0xbf, '{', '}',}),
            utf8("{\"a\":1}0"));

    for (ImmutableBytes invalidInput : invalidInputs) {
      assertThatThrownBy(() -> codec.parseCanonical(invalidInput))
          .isExactlyInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void encodeCanonicalRejectsUnsupportedNodesOnlyOnTheEncodePath() {
    ObjectMapper mapper = new ObjectMapper();
    List<JsonNode> unsupported =
        List.of(
            mapper.getNodeFactory().numberNode(1.25d),
            MissingNode.getInstance(),
            BinaryNode.valueOf(new byte[] {1, 2, 3}),
            new POJONode(new Object()));

    for (JsonNode value : unsupported) {
      assertThatThrownBy(() -> new CanonicalJsonCodec().encodeCanonical(value))
          .isExactlyInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void encodeCanonicalRejectsUnpairedSurrogatesInValuesAndKeys() {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode badValue = mapper.createObjectNode();
    badValue.put("value", "\uD800");
    ObjectNode badKey = mapper.createObjectNode();
    badKey.set("\uD800", mapper.getNodeFactory().nullNode());
    CanonicalJsonCodec codec = new CanonicalJsonCodec();

    assertThatThrownBy(() -> codec.encodeCanonical(badValue))
        .isExactlyInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> codec.encodeCanonical(badKey))
        .isExactlyInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void reusesOneCodecConcurrentlyWithIndependentCanonicalJobs() throws Exception {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ExecutorService executor = Executors.newFixedThreadPool(4);
    try {
      List<Future<?>> jobs = new ArrayList<>();
      for (int index = 0; index < 24; index++) {
        int jobIndex = index;
        jobs.add(
            executor.submit(
                () -> {
                  ObjectMapper mapper = new ObjectMapper();
                  ObjectNode value = mapper.createObjectNode();
                  value.put("index", jobIndex);
                  value.put("text", "job-" + jobIndex + " café 中文 😀\u0001\t\n");

                  ImmutableBytes expected =
                      utf8(
                          "{\"index\":"
                              + jobIndex
                              + ",\"text\":\"job-"
                              + jobIndex
                              + " café 中文 😀\\u0001\\t\\n\"}");

                  assertThat(codec.encodeCanonical(value)).isEqualTo(expected);
                  assertThat(codec.parseCanonical(expected)).isEqualTo(value);
                  return null;
                }));
      }

      for (Future<?> job : jobs) {
        job.get();
      }
    } finally {
      executor.shutdown();
    }
  }

  @Test
  void canEncodeAgainAfterANestedUnsupportedNumberFailsPartWayThrough() {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode invalid = mapper.createObjectNode();
    ArrayNode nested = mapper.createArrayNode();
    nested.add(7);
    nested.add(mapper.getNodeFactory().numberNode(1.25d));
    invalid.set("items", nested);
    CanonicalJsonCodec codec = new CanonicalJsonCodec();

    assertThatThrownBy(() -> codec.encodeCanonical(invalid))
        .isExactlyInstanceOf(IllegalArgumentException.class);

    ObjectNode valid = mapper.createObjectNode();
    valid.put("index", 7);
    valid.put("text", "recovered café\u0001");
    ImmutableBytes expected = utf8("{\"index\":7,\"text\":\"recovered café\\u0001\"}");

    assertThat(codec.encodeCanonical(valid)).isEqualTo(expected);
  }

  private static ImmutableBytes utf8(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }

  private static ImmutableBytes nestedNullArray(int depth) {
    return utf8("[".repeat(depth) + "null" + "]".repeat(depth));
  }

  private static byte[] jsonWithValueBytes(int firstValueByte, byte[] valueBytes) {
    byte[] prefix = "{\"v\":\"".getBytes(StandardCharsets.UTF_8);
    byte[] suffix = "\"}".getBytes(StandardCharsets.UTF_8);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    output.writeBytes(prefix);
    output.writeBytes("a".repeat(firstValueByte - prefix.length).getBytes(StandardCharsets.UTF_8));
    output.writeBytes(valueBytes);
    output.writeBytes(suffix);
    return output.toByteArray();
  }
}
