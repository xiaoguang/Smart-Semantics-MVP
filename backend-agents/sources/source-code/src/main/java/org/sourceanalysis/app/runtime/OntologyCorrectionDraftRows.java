package org.sourceanalysis.app.runtime;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Locates one task row without materializing other JSONL answers. */
public final class OntologyCorrectionDraftRows {
  private static final int HEADER_LIMIT = 1024 * 1024;
  private static final JsonFactory FACTORY = JsonFactory.builder()
      .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private OntologyCorrectionDraftRows() {}

  public record Selection(ObjectNode header, long offset, int length) {}

  public static Selection locate(InputStream input, String rowKind, String taskRef, int maxBytes)
      throws IOException {
    if (input == null || !java.util.Set.of("OUTCOME", "SOURCE_MAP").contains(rowKind)
        || taskRef == null || taskRef.isBlank() || maxBytes <= 0) throw invalid();
    ByteArrayOutputStream headerBytes = new ByteArrayOutputStream();
    int b;
    while ((b = input.read()) != -1 && b != '\n') {
      if (headerBytes.size() >= HEADER_LIMIT) throw invalid();
      headerBytes.write(b);
    }
    if (b != '\n') throw invalid();
    byte[] rawHeader = headerBytes.toByteArray();
    JsonNode parsed = JSON.parseCanonical(ImmutableBytes.copyOf(rawHeader));
    if (!(parsed instanceof ObjectNode header) || !"HEADER".equals(header.path("recordKind").asText())) throw invalid();
    long startOffset = rawHeader.length + 1L;
    long selectedOffset = -1;
    int selectedLength = -1;
    try (JsonParser parser = FACTORY.createParser(input)) {
      parser.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
      JsonToken token;
      while ((token = parser.nextToken()) != null) {
        if (token != JsonToken.START_OBJECT) throw invalid();
        long start = startOffset + parser.currentTokenLocation().getByteOffset();
        String kind = null, foundTask = null;
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
          String field = parser.currentName();
          JsonToken value = parser.nextToken();
          if (value == null) throw invalid();
          if ("recordKind".equals(field)) kind = parser.getValueAsString();
          else if ("SOURCE_MAP".equals(rowKind) && "taskRef".equals(field)) foundTask = parser.getValueAsString();
          else if ("OUTCOME".equals(rowKind) && "outcome".equals(field)) foundTask = outcomeTask(parser);
          else parser.skipChildren();
        }
        long end = startOffset + parser.currentLocation().getByteOffset();
        if (!rowKind.equals(kind)) throw invalid();
        if (taskRef.equals(foundTask)) {
          if (selectedOffset >= 0) throw invalid();
          long length = end - start;
          if (length <= 0 || length > maxBytes || length > Integer.MAX_VALUE)
            throw new IllegalArgumentException("ONTOLOGY_CORRECTION_DRAFT_SELECTED_ROW_LIMIT");
          selectedOffset = start;
          selectedLength = (int) length;
        }
      }
    }
    if (selectedOffset < 0) throw invalid();
    return new Selection(header, selectedOffset, selectedLength);
  }

  public static byte[] capture(InputStream input, long offset, int length) throws IOException {
    if (input == null || offset < 0 || length <= 0) throw invalid();
    byte[] buffer = new byte[8192];
    long left = offset;
    while (left > 0) {
      int read = input.read(buffer, 0, (int) Math.min(buffer.length, left));
      if (read < 0) throw invalid();
      left -= read;
    }
    byte[] selected = input.readNBytes(length);
    if (selected.length != length) throw invalid();
    return selected;
  }

  private static String outcomeTask(JsonParser parser) throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
    String task = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
      String field = parser.currentName();
      if (parser.nextToken() == null) throw invalid();
      if ("taskRef".equals(field)) task = parser.getValueAsString();
      else parser.skipChildren();
    }
    return task;
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ONTOLOGY_CORRECTION_DRAFT_ROWS_INVALID");
  }
}
