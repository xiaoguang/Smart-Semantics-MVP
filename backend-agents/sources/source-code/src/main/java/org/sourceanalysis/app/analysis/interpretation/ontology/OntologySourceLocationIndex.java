package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;
import java.util.Optional;

/** Bounded lexical navigation only; it never establishes runtime execution. */
public final class OntologySourceLocationIndex {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String LIMIT =
      "Lexical source navigation only; it does not prove control flow, data flow, ordering, or runtime execution.";

  public ObjectNode wholeBody(String ref, String material, String text, String executionContext) {
    return wholeBody(ref, material, text, executionContext, executionContext, null);
  }

  public ObjectNode wholeBody(
      String ref, String material, String text, String purpose, String context, String useRef) {
    require(text, "exactText");
    ObjectNode result =
        location(ref, material, 0, text.length(), context, "WHOLE_BODY", "FULL_MATERIAL");
    result
        .put("locationKind", "WHOLE_BODY")
        .put("purpose", nonblank(purpose, "UNSPECIFIED_PURPOSE"))
        .put("executionStatus", "NOT_PROVEN");
    if (useRef != null && !useRef.isBlank()) result.put("useRef", useRef);
    return result;
  }

  public Optional<ObjectNode> savedLexicalRange(
      String ref, String material, String text, int start, int length, String executionContext) {
    return savedLexicalRange(
        ref, material, text, start, length, executionContext, "SAVED", null, null);
  }

  public Optional<ObjectNode> savedLexicalRange(
      String ref,
      String material,
      String text,
      int start,
      int length,
      String context,
      String savedKind,
      String parentNavigationRef,
      String useRef) {
    if (text == null || start < 0 || length <= 0 || start > text.length() - length)
      return Optional.empty();
    ObjectNode result =
        location(ref, material, start, length, context, "SAVED_LEXICAL_RANGE", "LEXICAL_BOUNDARY");
    result.put("locationKind", "SAVED_RANGE").put("savedKind", nonblank(savedKind, "SAVED"));
    if (parentNavigationRef != null && !parentNavigationRef.isBlank())
      result.put("parentNavigationRef", parentNavigationRef);
    if (useRef != null && !useRef.isBlank()) result.put("useRef", useRef);
    return Optional.of(result);
  }

  private ObjectNode location(
      String ref,
      String material,
      int start,
      int length,
      String context,
      String support,
      String classification) {
    ObjectNode result = JSON.createObjectNode();
    result
        .put("locationRef", require(ref, "locationRef"))
        .put("materialRef", require(material, "materialRef"))
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("executionContext", nonblank(context, "UNSPECIFIED_CONTEXT"))
        .put("navigationSupport", support)
        .put("supportClassification", classification);
    result.putArray("lexicalLimitations").add(LIMIT);
    return result;
  }

  private static String require(String value, String name) {
    Objects.requireNonNull(value, name);
    if (value.isBlank()) throw new IllegalArgumentException(name + " must be nonblank");
    return value;
  }

  private static String nonblank(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }
}
