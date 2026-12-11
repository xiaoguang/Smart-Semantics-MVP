package org.sourceanalysis.app.artifact;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.*;
import org.junit.jupiter.api.Test;
class CanonicalJsonSinkTest {
  private static volatile com.fasterxml.jackson.databind.JsonNode allocationResult;

  @Test void callerSinkUsesTheExactCanonicalRulesWithoutClosingItsOwner() throws Exception {
    var codec=new CanonicalJsonCodec();var value=JsonNodeFactory.instance.objectNode().put("z","line\r\n\u4ed3\u5e93 \ud83d\ude00").put("a",-12);
    value.putArray("ordered").add("two").add("one").add("one");
    var method=CanonicalJsonCodec.class.getMethod("writeCanonical",com.fasterxml.jackson.databind.JsonNode.class,OutputStream.class);
    class Sink extends ByteArrayOutputStream {boolean closed;public void close(){closed=true;}}
    Sink sink=new Sink();method.invoke(codec,value,sink);
    assertThat(sink.toByteArray()).isEqualTo(codec.encodeCanonical(value).copyToByteArray());assertThat(sink.closed).isFalse();
    assertThatThrownBy(()->method.invoke(codec,JsonNodeFactory.instance.textNode("\ud800"),sink)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void repeatedTinyStrictParsesDoNotAllocateALargeCharacterBufferPerValue() {
    java.lang.management.ThreadMXBean platform = java.lang.management.ManagementFactory.getThreadMXBean();
    org.junit.jupiter.api.Assumptions.assumeTrue(platform instanceof com.sun.management.ThreadMXBean,
        "per-thread allocation accounting is unavailable");
    var allocations = (com.sun.management.ThreadMXBean) platform;
    org.junit.jupiter.api.Assumptions.assumeTrue(allocations.isThreadAllocatedMemorySupported(),
        "per-thread allocation accounting is unsupported");
    if (!allocations.isThreadAllocatedMemoryEnabled()) allocations.setThreadAllocatedMemoryEnabled(true);
    var codec = new CanonicalJsonCodec();
    var input = ImmutableBytes.copyOf("{\"value\":1}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    int sum = 0;
    for (int i = 0; i < 1_000; i++) sum += codec.parseStrictJson(input).path("value").asInt();
    long thread = Thread.currentThread().getId();
    long before = allocations.getThreadAllocatedBytes(thread);
    for (int i = 0; i < 1_000; i++) sum += codec.parseStrictJson(input).path("value").asInt();
    long allocated = allocations.getThreadAllocatedBytes(thread) - before;
    assertThat(sum).isEqualTo(2_000);
    assertThat(allocated)
        .as("allocation for 1000 warmed-up tiny strict JSON parses")
        .isLessThan(24L * 1024 * 1024);
  }

  @Test
  void strictUtf8HandlesSupplementaryScalarsAcrossDecoderBufferBoundaries() {
    var codec = new CanonicalJsonCodec();
    for (int prefix : new int[] {0, 16_382, 16_383, 16_384, 16_385}) {
      String text = "a".repeat(prefix) + "🙂雪";
      var encoded = codec.encodeCanonical(JsonNodeFactory.instance.textNode(text));
      assertThat(codec.parseCanonical(encoded).textValue()).isEqualTo(text);
    }
    assertThat(codec.parseStrictJson(ImmutableBytes.copyOf(new byte[] {'0'})).asInt()).isZero();
    assertThat(codec.parseStrictJson(ImmutableBytes.copyOf(new byte[0])).isMissingNode()).isTrue();
  }

  @Test
  void strictUtf8RejectsMalformedSequencesAfterLongValidPrefix() {
    var codec = new CanonicalJsonCodec();
    byte[] prefix = ("\"" + "a".repeat(16_382)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
    for (byte[] malformed : new byte[][] {
        {(byte) 0xe2, 0x28, (byte) 0xa1},
        {(byte) 0xc0, (byte) 0x80},
        {(byte) 0xf0, (byte) 0x9f, (byte) 0x98}
    }) {
      byte[] input = java.util.Arrays.copyOf(prefix, prefix.length + malformed.length + 1);
      System.arraycopy(malformed, 0, input, prefix.length, malformed.length);
      input[input.length - 1] = '\"';
      assertThatThrownBy(() -> codec.parseStrictJson(ImmutableBytes.copyOf(input)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("canonical JSON must be strict UTF-8");
    }
  }

  @Test
  void canonicalVerificationDoesNotAllocateACompleteExtraEncoding() {
    java.lang.management.ThreadMXBean platform = java.lang.management.ManagementFactory.getThreadMXBean();
    org.junit.jupiter.api.Assumptions.assumeTrue(platform instanceof com.sun.management.ThreadMXBean,
        "per-thread allocation accounting is unavailable");
    var allocations = (com.sun.management.ThreadMXBean) platform;
    org.junit.jupiter.api.Assumptions.assumeTrue(allocations.isThreadAllocatedMemorySupported(),
        "per-thread allocation accounting is unsupported");
    boolean wasEnabled = allocations.isThreadAllocatedMemoryEnabled();
    if (!wasEnabled) allocations.setThreadAllocatedMemoryEnabled(true);
    try {
      var codec = new CanonicalJsonCodec();
      var value = JsonNodeFactory.instance.objectNode()
          .put("text", "canonical verification source ".repeat(36_000));
      var input = codec.encodeCanonical(value);
      for (int i = 0; i < 6; i++) {
        allocationResult = codec.parseStrictJson(input);
        allocationResult = codec.parseCanonical(input);
      }
      long thread = Thread.currentThread().getId();
      long strict = Long.MAX_VALUE;
      long canonical = Long.MAX_VALUE;
      for (int i = 0; i < 5; i++) {
        long before = allocations.getThreadAllocatedBytes(thread);
        allocationResult = codec.parseStrictJson(input);
        strict = Math.min(strict, allocations.getThreadAllocatedBytes(thread) - before);
        before = allocations.getThreadAllocatedBytes(thread);
        allocationResult = codec.parseCanonical(input);
        canonical = Math.min(canonical, allocations.getThreadAllocatedBytes(thread) - before);
      }
      assertThat(allocationResult).isEqualTo(value);
      assertThat(canonical - strict)
          .as("canonical verification allocation above the strict parse for the same %s-byte input", input.size())
          .isLessThan((long) input.size());
    } finally {
      allocationResult = null;
      if (!wasEnabled) allocations.setThreadAllocatedMemoryEnabled(false);
    }
  }

  @Test
  void canonicalVerificationPreservesEncoderErrorPrecedenceAfterAnEarlierMismatch() {
    var codec = new CanonicalJsonCodec();
    var unsupported = ImmutableBytes.copyOf("{\"z\":0,\"a\":1.0}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    var unpairedSurrogate = ImmutableBytes.copyOf("{\"z\":0,\"a\":\"\\uD800\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    assertThatThrownBy(() -> codec.parseCanonical(unsupported))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("value is not a canonical JSON value");
    assertThatThrownBy(() -> codec.parseCanonical(unpairedSurrogate))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("string contains an unpaired surrogate");
  }

  @Test
  void canonicalVerificationKeepsStrictParserAndByteMismatchOutcomes() {
    var codec = new CanonicalJsonCodec();
    var value = JsonNodeFactory.instance.objectNode().put("a", "a/😀").put("z", 1);
    var canonical = codec.encodeCanonical(value);
    assertThat(codec.parseCanonical(canonical)).isEqualTo(codec.parseStrictJson(canonical));
    for (String input : new String[] {"{\"a\": 1}", "{\"a\":\"\\u0061\"}", "{\"z\":0,\"a\":1}"}) {
      assertThatThrownBy(() -> codec.parseCanonical(ImmutableBytes.copyOf(input.getBytes(java.nio.charset.StandardCharsets.UTF_8))))
          .isExactlyInstanceOf(IllegalArgumentException.class).hasMessage("JSON bytes are not canonical");
    }
    assertThatThrownBy(() -> codec.parseCanonical(ImmutableBytes.copyOf("{} 1".getBytes(java.nio.charset.StandardCharsets.UTF_8))))
        .isExactlyInstanceOf(IllegalArgumentException.class).hasMessage("canonical JSON cannot be parsed");
    assertThatThrownBy(() -> codec.parseCanonical(ImmutableBytes.copyOf(new byte[] {'\"', (byte) 0xff, '\"'})))
        .isExactlyInstanceOf(IllegalArgumentException.class).hasMessage("canonical JSON must be strict UTF-8");
  }

  @Test
  void canonicalVerificationKeepsLateEncoderErrorsAfterFlushedMismatch() {
    var codec = new CanonicalJsonCodec();
    String prefix = " {\"a\":\"" + "x".repeat(24 * 1024) + "\",\"z\":";
    var unsupported = ImmutableBytes.copyOf((prefix + "1.0}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    var unpaired = ImmutableBytes.copyOf((prefix + "\"\\uD800\"}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    assertThatThrownBy(() -> codec.parseCanonical(unsupported))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("value is not a canonical JSON value");
    assertThatThrownBy(() -> codec.parseCanonical(unpaired))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("string contains an unpaired surrogate");
  }

  @Test
  void canonicalVerificationComparesCompleteMultichunkUnicodeAndInputTails() {
    var codec = new CanonicalJsonCodec();
    String text = "a雪😀".repeat(4_000);
    var value = JsonNodeFactory.instance.objectNode().put("a", text);
    var canonical = codec.encodeCanonical(value);
    assertThat(canonical.size()).isGreaterThan(16 * 1024);
    assertThat(codec.parseCanonical(canonical)).isEqualTo(value);
    String complete = "{\"a\":\"" + text + "\"}";
    for (String changed : new String[] {
        " " + complete,
        complete + " ",
        "{\"a\":\"\\u0061" + text.substring(1) + "\"}",
        "{\"a\":\"" + text.substring(0, text.length() - 4) + "\\u0061雪😀\"}"
    }) {
      var input = ImmutableBytes.copyOf(changed.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      assertThat(codec.parseStrictJson(input)).isEqualTo(value);
      assertThatThrownBy(() -> codec.parseCanonical(input))
          .isExactlyInstanceOf(IllegalArgumentException.class).hasMessage("JSON bytes are not canonical");
    }
  }

  @Test
  void tinyCanonicalVerificationDoesNotAddAnotherFixedEightKibBuffer() throws Exception {
    java.lang.management.ThreadMXBean platform = java.lang.management.ManagementFactory.getThreadMXBean();
    org.junit.jupiter.api.Assumptions.assumeTrue(platform instanceof com.sun.management.ThreadMXBean,
        "per-thread allocation accounting is unavailable");
    var allocations = (com.sun.management.ThreadMXBean) platform;
    org.junit.jupiter.api.Assumptions.assumeTrue(allocations.isThreadAllocatedMemorySupported(),
        "per-thread allocation accounting is unsupported");
    boolean wasEnabled = allocations.isThreadAllocatedMemoryEnabled();
    if (!wasEnabled) allocations.setThreadAllocatedMemoryEnabled(true);
    try {
      var codec = new CanonicalJsonCodec();
      var value = JsonNodeFactory.instance.objectNode().put("a", 1);
      var input = codec.encodeCanonical(value);
      var sink = OutputStream.nullOutputStream();
      for (int i = 0; i < 200; i++) {
        allocationResult = codec.parseStrictJson(input);
        codec.writeCanonical(value, sink);
        allocationResult = codec.parseCanonical(input);
      }
      long thread = Thread.currentThread().getId();
      long strict = Long.MAX_VALUE, write = Long.MAX_VALUE, canonical = Long.MAX_VALUE;
      for (int i = 0; i < 30; i++) {
        long before = allocations.getThreadAllocatedBytes(thread);
        allocationResult = codec.parseStrictJson(input);
        strict = Math.min(strict, allocations.getThreadAllocatedBytes(thread) - before);
        before = allocations.getThreadAllocatedBytes(thread);
        codec.writeCanonical(value, sink);
        write = Math.min(write, allocations.getThreadAllocatedBytes(thread) - before);
        before = allocations.getThreadAllocatedBytes(thread);
        allocationResult = codec.parseCanonical(input);
        canonical = Math.min(canonical, allocations.getThreadAllocatedBytes(thread) - before);
      }
      assertThat(allocationResult).isEqualTo(value);
      assertThat(canonical - strict - write)
          .as("verification overhead after the same strict parse and canonical writer")
          .isLessThan(8L * 1024);
    } finally {
      allocationResult = null;
      if (!wasEnabled) allocations.setThreadAllocatedMemoryEnabled(false);
    }
  }
}
