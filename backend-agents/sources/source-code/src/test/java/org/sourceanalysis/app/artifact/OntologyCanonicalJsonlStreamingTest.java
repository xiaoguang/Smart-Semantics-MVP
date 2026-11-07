package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

class OntologyCanonicalJsonlStreamingTest {

  @Test
  void immutableBytesOpenStreamHasIndependentReadOnlyPositionsAndDefensiveBytes() throws Exception {
    byte[] source = "abcde".getBytes(StandardCharsets.UTF_8);
    ImmutableBytes value = ImmutableBytes.copyOf(source);
    source[0] = 'X';
    byte[] copied = value.copyToByteArray();
    copied[1] = 'Y';
    byte[] expected = "abcde".getBytes(StandardCharsets.UTF_8);

    InputStream first = openStream(value);
    InputStream second = openStream(value);

    assertThat(first.read()).isEqualTo(expected[0] & 0xff);
    byte[] chunk = new byte[4];
    assertThat(first.read(chunk, 1, 2)).isEqualTo(2);
    assertThat(chunk[1]).isEqualTo(expected[1]);
    assertThat(chunk[2]).isEqualTo(expected[2]);
    assertThat(first.read()).isEqualTo(expected[3] & 0xff);
    assertThat(first.readAllBytes()).containsExactly(expected[4]);
    assertThat(first.read()).isEqualTo(-1);

    assertThat(second.readAllBytes()).containsExactly(expected);
    assertThat(second.read()).isEqualTo(-1);
    assertThat(openStream(value).readAllBytes()).containsExactly(expected);
  }

  @Test
  void immutableStreamTransferToCannotExposeOwnedBytes() throws Exception {
    byte[] source = new byte[] {3, 1, 4, 1, 5, 9, 2, 6};
    ImmutableBytes value = ImmutableBytes.copyOf(source);
    byte[] expected = value.copyToByteArray();
    int originalHashCode = value.hashCode();
    InputStream first = openStream(value);
    InputStream second = openStream(value);
    ByteArrayOutputStream captured = new ByteArrayOutputStream();

    OutputStream mutatingOutput =
        new OutputStream() {
          @Override
          public void write(byte[] bytes, int offset, int length) {
            captured.write(bytes, offset, length);
            Arrays.fill(bytes, offset, offset + length, (byte) 0x5a);
          }

          @Override
          public void write(int value) {
            captured.write(value);
          }
        };

    assertThat(first.transferTo(mutatingOutput)).isEqualTo((long) expected.length);
    assertThat(captured.toByteArray()).containsExactly(expected);
    assertThat(value.copyToByteArray()).containsExactly(expected);
    assertThat(value.hashCode()).isEqualTo(originalHashCode);
    assertThat(second.readAllBytes()).containsExactly(expected);
    assertThat(openStream(value).readAllBytes()).containsExactly(expected);
  }

  @Test
  void streamingCanonicalJsonlPreservesRowsOrderValuesAndFreshCallbacks() throws Exception {
    ObjectNode first = JsonNodeFactory.instance.objectNode();
    first.put("row", "first");
    ObjectNode boundary = JsonNodeFactory.instance.objectNode();
    boundary.put(
        "content",
        "escaped\nnewline with actual multibyte 内容🙂 and padding " + "x".repeat(16_384));
    ObjectNode last = JsonNodeFactory.instance.objectNode();
    last.put("row", "last");
    ImmutableBytes bytes = OntologyPublicationSupport.canonicalJsonl(List.of(first, boundary, last));

    List<ObjectNode> expected = OntologyPublicationSupport.parseCanonicalJsonl(bytes);
    List<ObjectNode> observed = streamRows(bytes);

    assertThat(observed).containsExactlyElementsOf(expected);
    Set<ObjectNode> identities =
        Collections.newSetFromMap(new IdentityHashMap<ObjectNode, Boolean>());
    identities.addAll(observed);
    assertThat(identities).hasSize(observed.size());
    assertThat(observed).hasSize(3);
    assertThat(rowCount(bytes)).isEqualTo(expected.size());
  }

  @Test
  void streamingParserKeepsLegacyAcceptanceAndRejectionBoundaries() {
    List<Case> cases =
        List.of(
            new Case("empty payload", new byte[0]),
            new Case("empty row", "\n".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "missing final LF", "{\"a\":1}".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "CRLF", "{\"a\":1}\r\n".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "noncanonical spacing", "{\"a\": 1}\n".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "duplicate key",
                "{\"a\":1,\"a\":2}\n".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "malformed UTF-8",
                new byte[] {'{', '"', 'a', '"', ':', '"', (byte) 0xc3, 0x28, '"', '}', '\n'}),
            new Case(
                "actual unescaped newline in JSON string",
                "{\"a\":\"line\nbreak\"}\n".getBytes(StandardCharsets.UTF_8)),
            new Case(
                "malformed late row after valid prefix",
                "{\"a\":1}\n{\"a\": 2}\n".getBytes(StandardCharsets.UTF_8)));

    for (Case candidate : cases) {
      ImmutableBytes bytes = ImmutableBytes.copyOf(candidate.bytes());
      assertThatThrownBy(() -> OntologyPublicationSupport.parseCanonicalJsonl(bytes))
          .as("legacy parser must reject %s", candidate.name())
          .isInstanceOf(RuntimeException.class);
      assertThatThrownBy(() -> streamRows(bytes))
          .as("streaming parser must reject %s", candidate.name())
          .isInstanceOf(RuntimeException.class);
    }
  }

  private static InputStream openStream(ImmutableBytes value) throws Exception {
    Method method;
    try {
      method = ImmutableBytes.class.getMethod("openStream");
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: missing ImmutableBytes.openStream() -> InputStream", missing);
    }
    if (method.getReturnType() != InputStream.class) {
      throw new AssertionError("ImmutableBytes.openStream() must return java.io.InputStream");
    }
    try {
      Object result = method.invoke(value);
      if (!(result instanceof InputStream stream)) {
        throw new AssertionError("ImmutableBytes.openStream() returned a non-stream value");
      }
      return stream;
    } catch (InvocationTargetException failure) {
      throw runtime(failure.getCause());
    }
  }

  private static List<ObjectNode> streamRows(ImmutableBytes bytes) {
    Method method;
    try {
      method =
          OntologyPublicationSupport.class.getMethod(
              "forEachCanonicalJsonl", ImmutableBytes.class, Consumer.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "RED: missing OntologyPublicationSupport.forEachCanonicalJsonl(ImmutableBytes, Consumer<ObjectNode>)",
          missing);
    }
    if (method.getReturnType() != void.class) {
      throw new AssertionError("forEachCanonicalJsonl must return void");
    }
    List<ObjectNode> observed = new ArrayList<>();
    try {
      method.invoke(null, bytes, (Consumer<ObjectNode>) observed::add);
      return List.copyOf(observed);
    } catch (InvocationTargetException failure) {
      throw runtime(failure.getCause());
    } catch (IllegalAccessException failure) {
      throw new AssertionError("cannot invoke canonical JSONL streaming seam", failure);
    }
  }

  private static int rowCount(ImmutableBytes bytes) {
    AtomicInteger count = new AtomicInteger();
    Method method;
    try {
      method =
          OntologyPublicationSupport.class.getMethod(
              "forEachCanonicalJsonl", ImmutableBytes.class, Consumer.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "RED: missing OntologyPublicationSupport.forEachCanonicalJsonl(ImmutableBytes, Consumer<ObjectNode>)",
          missing);
    }
    try {
      method.invoke(null, bytes, (Consumer<ObjectNode>) ignored -> count.incrementAndGet());
      return count.get();
    } catch (InvocationTargetException failure) {
      throw runtime(failure.getCause());
    } catch (IllegalAccessException failure) {
      throw new AssertionError("cannot invoke canonical JSONL counting seam", failure);
    }
  }

  private static RuntimeException runtime(Throwable failure) {
    if (failure instanceof RuntimeException runtime) return runtime;
    if (failure instanceof Error error) throw error;
    throw new AssertionError("canonical JSONL seam failed", failure);
  }

  private record Case(String name, byte[] bytes) {
    private Case {
      bytes = Arrays.copyOf(bytes, bytes.length);
    }
  }
}
