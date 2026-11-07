package org.sourceanalysis.app.analysis.discovery.frontend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.code.SourceRange;

/**
 * The finite, source-range-bound projection of selected frontend bodies.
 *
 * <p>This value does not discover source, execute code, or infer business meaning. Every range is
 * relative to the exact verified body supplied in its corresponding {@link Slice}.
 */
public record FrontendSourceProjection(List<Body> bodies) {

  private static final long MAXIMUM_SAFE_INTEGER = 9_007_199_254_740_991L;

  public FrontendSourceProjection {
    bodies = List.copyOf(Objects.requireNonNull(bodies, "projection bodies"));
    Set<String> bodyReferences = new HashSet<>();
    for (Body body : bodies) {
      if (!bodyReferences.add(body.bodyRef())) {
        throw new IllegalArgumentException("projection body references must be unique");
      }
    }
  }

  /** A selected, exact body range from one verified source document. */
  public record Slice(
      String bodyRef, String path, String sourceSha256, SourceRange range, String language) {

    public Slice {
      required(bodyRef, "projection body reference");
      required(path, "projection source path");
      if (sourceSha256 == null || !sourceSha256.matches("[0-9a-f]{64}")) {
        throw new IllegalArgumentException("projection source SHA-256 must be canonical");
      }
      Objects.requireNonNull(range, "projection source range");
      required(language, "projection language");
    }
  }

  /** A non-empty source span within the exact body. */
  public record Span(int startOffsetUtf16, int lengthUtf16, String kind) {

    public Span {
      if (startOffsetUtf16 < 0 || lengthUtf16 <= 0) {
        throw new IllegalArgumentException("projection span must be non-empty and non-negative");
      }
      required(kind, "projection span kind");
    }
  }

  /** One source-level scalar literal candidate, scoped to its lexical owner. */
  public record LiteralAssignment(
      String ownerKey, String target, JsonNode value, Span sourceSpan, boolean conditional) {

    public LiteralAssignment {
      required(ownerKey, "projection lexical owner");
      required(target, "projection literal target");
      value = copiedScalar(value);
      Objects.requireNonNull(sourceSpan, "projection literal source span");
    }

    @Override
    public JsonNode value() {
      return copiedScalar(value);
    }
  }

  /** A program-side projection limitation tied to the original source. */
  public record Unsupported(String code, Span span, String detail) {

    public Unsupported {
      required(code, "projection unsupported code");
      Objects.requireNonNull(span, "projection unsupported source span");
      required(detail, "projection unsupported detail");
    }
  }

  /** The complete projection result for one exact body. */
  public record Body(
      String bodyRef,
      String bodyDigest,
      List<Span> retainedSpans,
      List<Span> movedSpans,
      List<LiteralAssignment> assignments,
      List<Unsupported> unsupported) {

    public Body {
      required(bodyRef, "projection body reference");
      if (bodyDigest == null || !bodyDigest.matches("[0-9a-f]{64}")) {
        throw new IllegalArgumentException("projection body digest must be canonical");
      }
      retainedSpans = List.copyOf(Objects.requireNonNull(retainedSpans, "retained projection spans"));
      movedSpans = List.copyOf(Objects.requireNonNull(movedSpans, "moved projection spans"));
      assignments = List.copyOf(Objects.requireNonNull(assignments, "projection assignments"));
      unsupported = List.copyOf(Objects.requireNonNull(unsupported, "projection unsupported entries"));
    }
  }

  private static JsonNode copiedScalar(JsonNode value) {
    Objects.requireNonNull(value, "projection scalar value");
    if (value.isTextual()) {
      return JsonNodeFactory.instance.textNode(value.textValue());
    }
    if (value.isBoolean()) {
      return JsonNodeFactory.instance.booleanNode(value.booleanValue());
    }
    if (value.isNull()) {
      return JsonNodeFactory.instance.nullNode();
    }
    if (value.isIntegralNumber()
        && value.canConvertToLong()
        && value.longValue() >= -MAXIMUM_SAFE_INTEGER
        && value.longValue() <= MAXIMUM_SAFE_INTEGER) {
      return JsonNodeFactory.instance.numberNode(value.longValue());
    }
    throw new IllegalArgumentException("projection literal value must be a JSON scalar safe integer");
  }

  private static void required(String value, String label) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(label + " must be present");
    }
  }
}
