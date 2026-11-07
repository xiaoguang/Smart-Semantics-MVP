package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Finite source-only MyBatis write directory extraction.
 *
 * <p>This is intentionally limited to the exact forms admitted by the source-first input
 * contract. It never evaluates dynamic SQL, OGNL, a parameter alias, or a database operation.
 */
final class OntologyXmlWriteBindings {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String IDENTIFIER = "[A-Za-z_][A-Za-z0-9_]*";
  private static final String PROPERTY = "[A-Za-z_$][A-Za-z0-9_$]*(?:\\.[A-Za-z_$][A-Za-z0-9_$]*)*";
  private static final Pattern INSERT_HEAD =
      Pattern.compile("(?is)^\\s*INSERT\\s+INTO\\s+(" + IDENTIFIER + ")\\s*$");
  private static final Pattern STATIC_INSERT =
      Pattern.compile(
          "(?is)^\\s*INSERT\\s+INTO\\s+("
              + IDENTIFIER
              + ")\\s*\\(\\s*([^)]*?)\\s*\\)\\s*VALUES\\s*\\(\\s*([^)]*?)\\s*\\)\\s*$");
  private static final Pattern UPDATE_HEAD =
      Pattern.compile("(?is)^\\s*UPDATE\\s+(" + IDENTIFIER + ")\\s*$");
  private static final Pattern STATIC_UPDATE =
      Pattern.compile("(?is)^\\s*UPDATE\\s+(" + IDENTIFIER + ")\\s+SET\\s+(.+)$");
  private static final Pattern IDENTIFIER_LIST =
      Pattern.compile("^" + IDENTIFIER + "(?:\\s*,\\s*" + IDENTIFIER + ")*$");
  private static final Pattern PLACEHOLDER =
      Pattern.compile(
          "#\\{\\s*("
              + PROPERTY
              + ")(?:\\s*,\\s*jdbcType\\s*=\\s*"
              + IDENTIFIER
              + ")?\\s*}");
  private static final Pattern COLUMN_LEAF =
      Pattern.compile("(?s)^\\s*(" + IDENTIFIER + ")\\s*,\\s*$");
  private static final Pattern VALUE_LEAF =
      Pattern.compile("(?s)^\\s*(#\\{[^}]+})\\s*,\\s*$");
  private static final Pattern ASSIGNMENT =
      Pattern.compile("\\s*(" + IDENTIFIER + ")\\s*=\\s*(#\\{[^}]+})");

  record Result(List<ObjectNode> bindings, List<ObjectNode> diagnostics) {}

  private OntologyXmlWriteBindings() {}

  static Result extract(
      Element root,
      String sourceBody,
      String statementRef,
      String entryId,
      String mapperBindingKey,
      String originalStatementRef,
      String methodKey,
      String mapperLinkRef,
      String candidateNature,
      List<String> entryUseRefs) {
    Collector collector = new Collector(statementRef, originalStatementRef);
    String operation = root.getTagName().toUpperCase(Locale.ROOT);
    if (!"INSERT".equals(operation) && !"UPDATE".equals(operation)) return collector.result();
    if (sourceBody.contains("${")) {
      collector.reject("UNSUPPORTED_XML_DOLLAR_PLACEHOLDER", "The selected write root contains a ${} placeholder.");
      return collector.result();
    }
    if (containsForbiddenDynamicElement(root)) {
      collector.reject(
          "UNSUPPORTED_XML_DYNAMIC_CONSTRUCT",
          "The selected write root contains choose, foreach, bind, or include.");
      return collector.result();
    }

    Extraction extraction =
        "INSERT".equals(operation)
            ? insert(root, collector)
            : update(root, collector);
    if (extraction == null) return collector.result();
    if (!uniqueColumns(extraction.fields())) {
      collector.reject("WRITE_BINDING_DUPLICATE_COLUMN", "A finite write root repeated a writable column.");
      return collector.result();
    }
    List<ObjectNode> bindings = new ArrayList<>();
    for (Field field : extraction.fields()) {
      ObjectNode binding =
          JSON.createObjectNode()
              .put(
                  "bindingKey",
                  stableKey(
                      entryId,
                      mapperBindingKey,
                      originalStatementRef,
                      operation,
                      field.column(),
                      field.propertyPath()))
              .put("entryId", entryId)
              .put("operation", operation)
              .put("statementRef", statementRef)
              .put("table", extraction.table())
              .put("propertyPath", field.propertyPath())
              .put("column", field.column())
              .put("methodKey", methodKey);
      ObjectNode columnEvidence = evidence(sourceBody, statementRef, field.columnEvidence());
      ObjectNode valueEvidence = evidence(sourceBody, statementRef, field.valueEvidence());
      if (columnEvidence == null || valueEvidence == null) {
        collector.reject(
            "WRITE_BINDING_EVIDENCE_NOT_CONTIGUOUS",
            "A finite binding token was not an exact continuous substring of the selected XML body.");
        return collector.result();
      }
      binding.set("columnEvidence", columnEvidence);
      binding.set("valueEvidence", valueEvidence);
      if (field.guard() == null) binding.put("guard", "NONE");
      else binding.putArray("guard").add(field.guard());
      binding
          .putObject("mapperLink")
          .put("linkRef", mapperLinkRef)
          .put("kind", "PERSISTENCE_BINDING")
          .put("candidateNature", candidateNature);
      ObjectNode entryCallContext = binding.putObject("entryCallContext");
      entryCallContext
          .put("state", "NOT_VERIFIED")
          .put("entryId", entryId)
          .put("mapperMethodRef", methodKey)
          .put("methodKey", methodKey);
      ArrayNode uses = entryCallContext.putArray("useRefs");
      for (String useRef : entryUseRefs) uses.add(useRef);
      bindings.add(binding);
    }
    collector.bindings.addAll(bindings);
    return collector.result();
  }

  private static Extraction insert(Element root, Collector collector) {
    List<Element> children = childElements(root);
    if (children.isEmpty()) return staticInsert(root.getTextContent(), collector);
    if (children.size() != 2
        || !"trim".equals(children.get(0).getTagName())
        || !"trim".equals(children.get(1).getTagName())) {
      collector.reject(
          "UNSUPPORTED_DYNAMIC_INSERT_LAYOUT",
          "Dynamic INSERT requires exactly two direct trim lists in the selected root.");
      return null;
    }
    Element columns = children.get(0);
    Element values = children.get(1);
    if (!"(".equals(columns.getAttribute("prefix"))
        || !")".equals(columns.getAttribute("suffix"))
        || !",".equals(columns.getAttribute("suffixOverrides"))
        || !")".equals(values.getAttribute("suffix"))
        || !",".equals(values.getAttribute("suffixOverrides"))) {
      collector.reject(
          "UNSUPPORTED_DYNAMIC_INSERT_TRIM",
          "Dynamic INSERT requires two matching standard column and value trim lists.");
      return null;
    }
    String valuePrefix = values.getAttribute("prefix");
    if (!"(".equals(valuePrefix) && !"values (".equalsIgnoreCase(valuePrefix)) {
      collector.reject(
          "UNSUPPORTED_DYNAMIC_INSERT_TRIM",
          "Dynamic INSERT requires a standard value trim prefix.");
      return null;
    }
    Matcher head = INSERT_HEAD.matcher(textBefore(root, columns));
    String between = textBetween(root, columns, values);
    boolean standaloneValues =
        "(".equals(valuePrefix) && between.matches("(?is)^\\s*VALUES\\s*$");
    boolean valuesTrimPrefix =
        "values (".equalsIgnoreCase(valuePrefix) && between.matches("(?s)^\\s*$");
    if (!head.matches()
        || (!standaloneValues && !valuesTrimPrefix)
        || !textAfter(root, values).matches("(?s)^\\s*$")) {
      collector.reject(
          "UNSUPPORTED_DYNAMIC_INSERT_SYNTAX",
          "Dynamic INSERT did not retain the bounded INSERT INTO table / VALUES layout.");
      return null;
    }
    List<GuardedLeaf> columnLeaves = guardedLeaves(columns, true, collector);
    List<GuardedLeaf> valueLeaves = guardedLeaves(values, false, collector);
    if (columnLeaves == null || valueLeaves == null) return null;
    if (columnLeaves.size() != valueLeaves.size()) {
      collector.reject("DYNAMIC_INSERT_COUNT_MISMATCH", "Dynamic column and value trim lists differ in length.");
      return null;
    }
    List<Field> fields = new ArrayList<>();
    for (int index = 0; index < columnLeaves.size(); index++) {
      GuardedLeaf column = columnLeaves.get(index);
      GuardedLeaf value = valueLeaves.get(index);
      if (!column.guard().equals(value.guard())) {
        collector.reject("DYNAMIC_INSERT_GUARD_MISMATCH", "Dynamic column and value conditions differ.");
        return null;
      }
      fields.add(
          new Field(
              column.value(),
              value.value(),
              value.placeholder(),
              column.guard(),
              new EvidenceSite(column.text(), column.value(), column.tokenOffset()),
              new EvidenceSite(value.text(), value.placeholder(), value.tokenOffset())));
    }
    return new Extraction(head.group(1), fields);
  }

  private static Extraction staticInsert(String sql, Collector collector) {
    Matcher matcher = STATIC_INSERT.matcher(sql);
    if (!matcher.matches()) {
      collector.reject(
          "UNSUPPORTED_STATIC_INSERT_SYNTAX",
          "Static INSERT must contain a simple table, column list, and direct parameter list.");
      return null;
    }
    List<Identifier> columns = identifiers(matcher.group(2), matcher.start(2));
    List<Placeholder> values = placeholders(matcher.group(3), matcher.start(3));
    if (columns == null || values == null) {
      collector.reject("UNSUPPORTED_STATIC_INSERT_LEAF", "Static INSERT contains a non-simple column or parameter leaf.");
      return null;
    }
    if (columns.size() != values.size()) {
      collector.reject("STATIC_INSERT_COUNT_MISMATCH", "Static INSERT columns and parameters differ in length.");
      return null;
    }
    List<Field> fields = new ArrayList<>();
    for (int index = 0; index < columns.size(); index++) {
      Placeholder value = values.get(index);
      Identifier column = columns.get(index);
      fields.add(
          new Field(
              column.value(),
              value.propertyPath(),
              value.raw(),
              null,
              new EvidenceSite(sql, column.value(), column.offset()),
              new EvidenceSite(sql, value.raw(), value.offset())));
    }
    return new Extraction(matcher.group(1), fields);
  }

  private static Extraction update(Element root, Collector collector) {
    List<Element> sets = new ArrayList<>();
    for (Element child : childElements(root)) if ("set".equals(child.getTagName())) sets.add(child);
    if (sets.size() == 1) {
      Element set = sets.get(0);
      Matcher head = UPDATE_HEAD.matcher(textBefore(root, set));
      if (!head.matches()) {
        collector.reject("UNSUPPORTED_UPDATE_SYNTAX", "UPDATE SET did not retain a simple target table.");
        return null;
      }
      List<Field> fields = updateSetLeaves(set, collector);
      return fields == null ? null : new Extraction(head.group(1), fields);
    }
    if (sets.size() > 1 || !childElements(root).isEmpty()) {
      collector.reject("UNSUPPORTED_UPDATE_LAYOUT", "UPDATE write proof accepts one direct set element or static text only.");
      return null;
    }
    Matcher matcher = STATIC_UPDATE.matcher(root.getTextContent());
    if (!matcher.matches()) {
      collector.reject("UNSUPPORTED_UPDATE_SYNTAX", "UPDATE write proof requires a simple UPDATE table SET form.");
      return null;
    }
    String assignments = beforeWhere(matcher.group(2));
    List<Field> fields =
        assignments(assignments, null, root.getTextContent(), matcher.start(2), false);
    if (fields == null || fields.isEmpty()) {
      collector.reject("UNSUPPORTED_UPDATE_SET_LEAF", "UPDATE SET contains a non-direct parameter assignment.");
      return null;
    }
    return new Extraction(matcher.group(1), fields);
  }

  private static List<Field> updateSetLeaves(Element set, Collector collector) {
    List<Element> children = childElements(set);
    if (children.isEmpty()) {
      String text = set.getTextContent();
      List<Field> fields = assignments(text, null, text, 0, true);
      if (fields == null || fields.isEmpty()) {
        collector.reject("UNSUPPORTED_UPDATE_SET_LEAF", "UPDATE set contains no direct parameter assignment.");
        return null;
      }
      return fields;
    }
    if (!onlyTextAnd(set, children)) {
      collector.reject("UNSUPPORTED_UPDATE_SET_LAYOUT", "UPDATE set contains unsupported direct structure.");
      return null;
    }
    List<Field> result = new ArrayList<>();
    for (Element child : children) {
      if (!"if".equals(child.getTagName()) || !childElements(child).isEmpty()) {
        collector.reject("UNSUPPORTED_UPDATE_SET_LAYOUT", "UPDATE set permits direct if leaves only.");
        return null;
      }
      String guard = child.getAttribute("test");
      String text = child.getTextContent();
      List<Field> fields = assignments(text, guard.isBlank() ? null : guard, text, 0, true);
      if (guard.isBlank() || fields == null || fields.size() != 1) {
        collector.reject("UNSUPPORTED_UPDATE_SET_LEAF", "UPDATE set leaf must be one guarded direct assignment.");
        return null;
      }
      result.addAll(fields);
    }
    return result;
  }

  private static List<GuardedLeaf> guardedLeaves(
      Element trim, boolean columns, Collector collector) {
    List<Element> children = childElements(trim);
    if (children.isEmpty() || !onlyTextAnd(trim, children)) {
      collector.reject("UNSUPPORTED_DYNAMIC_INSERT_LEAF", "Dynamic trim contains unsupported layout.");
      return null;
    }
    List<GuardedLeaf> result = new ArrayList<>();
    for (Element child : children) {
      if (!"if".equals(child.getTagName()) || !childElements(child).isEmpty()) {
        collector.reject("UNSUPPORTED_DYNAMIC_INSERT_LEAF", "Dynamic trim permits direct if leaves only.");
        return null;
      }
      String guard = child.getAttribute("test");
      Matcher matcher = (columns ? COLUMN_LEAF : VALUE_LEAF).matcher(child.getTextContent());
      if (guard.isBlank() || !matcher.matches()) {
        collector.reject("UNSUPPORTED_DYNAMIC_INSERT_LEAF", "Dynamic trim leaf is not a simple guarded column or parameter.");
        return null;
      }
      if (columns)
        result.add(
            new GuardedLeaf(
                guard, matcher.group(1), "", child.getTextContent(), matcher.start(1)));
      else {
        Placeholder value = placeholder(matcher.group(1));
        if (value == null) {
          collector.reject("UNSUPPORTED_DYNAMIC_INSERT_LEAF", "Dynamic value leaf is not a simple parameter.");
          return null;
        }
        result.add(
            new GuardedLeaf(
                guard,
                value.propertyPath(),
                value.raw(),
                child.getTextContent(),
                matcher.start(1)));
      }
    }
    return result;
  }

  private static List<Identifier> identifiers(String value, int contextOffset) {
    if (!IDENTIFIER_LIST.matcher(value.trim()).matches()) return null;
    List<Identifier> result = new ArrayList<>();
    int cursor = 0;
    for (String item : value.split(",", -1)) {
      int start = cursor;
      while (start < value.length() && Character.isWhitespace(value.charAt(start))) start++;
      String identifier = item.trim();
      result.add(new Identifier(identifier, contextOffset + start));
      cursor += item.length() + 1;
    }
    return result;
  }

  private static List<Placeholder> placeholders(String value, int contextOffset) {
    List<Placeholder> result = new ArrayList<>();
    int cursor = 0;
    while (cursor < value.length()) {
      while (cursor < value.length() && Character.isWhitespace(value.charAt(cursor))) cursor++;
      Matcher matcher = PLACEHOLDER.matcher(value);
      if (!matcher.find(cursor) || matcher.start() != cursor) return null;
      result.add(new Placeholder(matcher.group(1), matcher.group(), contextOffset + matcher.start()));
      cursor = matcher.end();
      while (cursor < value.length() && Character.isWhitespace(value.charAt(cursor))) cursor++;
      if (cursor == value.length()) break;
      if (value.charAt(cursor) != ',') return null;
      cursor++;
    }
    return result.isEmpty() ? null : result;
  }

  private static Placeholder placeholder(String value) {
    Matcher matcher = PLACEHOLDER.matcher(value.trim());
    return matcher.matches() ? new Placeholder(matcher.group(1), matcher.group(), matcher.start()) : null;
  }

  private static List<Field> assignments(
      String value, String guard, String context, int contextOffset, boolean allowSingleTrailingComma) {
    List<Field> result = new ArrayList<>();
    int cursor = 0;
    while (cursor < value.length()) {
      while (cursor < value.length() && Character.isWhitespace(value.charAt(cursor))) cursor++;
      Matcher matcher = ASSIGNMENT.matcher(value);
      if (!matcher.find(cursor) || matcher.start() != cursor) return null;
      Placeholder placeholder = placeholder(matcher.group(2));
      if (placeholder == null) return null;
      result.add(
          new Field(
              matcher.group(1),
              placeholder.propertyPath(),
              placeholder.raw(),
              guard,
              new EvidenceSite(context, matcher.group(1), contextOffset + matcher.start(1)),
              new EvidenceSite(context, placeholder.raw(), contextOffset + matcher.start(2))));
      cursor = matcher.end();
      while (cursor < value.length() && Character.isWhitespace(value.charAt(cursor))) cursor++;
      if (cursor == value.length()) break;
      if (value.charAt(cursor) != ',') return null;
      cursor++;
      while (cursor < value.length() && Character.isWhitespace(value.charAt(cursor))) cursor++;
      if (cursor == value.length()) {
        if (!allowSingleTrailingComma || result.size() != 1) return null;
        break;
      }
    }
    return result;
  }

  private static String beforeWhere(String value) {
    Matcher matcher = Pattern.compile("(?is)\\bWHERE\\b").matcher(value);
    return matcher.find() ? value.substring(0, matcher.start()) : value;
  }

  private static boolean uniqueColumns(List<Field> fields) {
    Set<String> columns = new LinkedHashSet<>();
    for (Field field : fields) if (!columns.add(field.column().toLowerCase(Locale.ROOT))) return false;
    return true;
  }

  private static boolean containsForbiddenDynamicElement(Element root) {
    for (Element element : descendants(root)) {
      String name = element.getTagName();
      if ("choose".equals(name) || "foreach".equals(name) || "bind".equals(name) || "include".equals(name))
        return true;
    }
    return false;
  }

  private static ObjectNode evidence(
      String sourceBody, String statementRef, EvidenceSite site) {
    NormalizedXmlSource normalizedSource = NormalizedXmlSource.from(sourceBody);
    int context = uniqueIndex(normalizedSource.text(), site.context());
    if (context < 0
        || site.tokenOffset() < 0
        || site.tokenOffset() + site.token().length() > site.context().length()) return null;
    int normalizedIndex = context + site.tokenOffset();
    int normalizedEnd = normalizedIndex + site.token().length();
    int index = normalizedSource.rawOffsetAt(normalizedIndex);
    int end = normalizedSource.rawOffsetAt(normalizedEnd);
    if (end - index != site.token().length()
        || !sourceBody.regionMatches(index, site.token(), 0, site.token().length())) return null;
    return JSON.createObjectNode()
        .put("sourceRef", statementRef)
        .put("quote", sourceBody.substring(index, end))
        .put("contextBefore", sourceBody.substring(Math.max(0, index - 32), index))
        .put("contextAfter", sourceBody.substring(end, Math.min(sourceBody.length(), end + 32)));
  }

  private static int uniqueIndex(String source, String context) {
    if (context == null || context.isEmpty()) return -1;
    int first = source.indexOf(context);
    return first < 0 || source.indexOf(context, first + 1) >= 0 ? -1 : first;
  }

  private static String stableKey(
      String entryId,
      String mapperBindingKey,
      String statementRef,
      String operation,
      String column,
      String propertyPath) {
    return entryId
        + "|"
        + mapperBindingKey
        + "|"
        + statementRef
        + "|"
        + operation
        + "|"
        + column
        + "|"
        + propertyPath;
  }

  private static List<Element> childElements(Element parent) {
    List<Element> result = new ArrayList<>();
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength(); index++)
      if (nodes.item(index) instanceof Element element) result.add(element);
    return result;
  }

  private static List<Element> descendants(Element root) {
    List<Element> result = new ArrayList<>();
    for (Element child : childElements(root)) {
      result.add(child);
      result.addAll(descendants(child));
    }
    return result;
  }

  private static boolean onlyTextAnd(Element parent, List<Element> expected) {
    int expectedIndex = 0;
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength(); index++) {
      Node node = nodes.item(index);
      if (node instanceof Element element) {
        if (expectedIndex >= expected.size() || expected.get(expectedIndex++) != element) return false;
      } else if (!node.getTextContent().trim().isEmpty()) {
        return false;
      }
    }
    return expectedIndex == expected.size();
  }

  private static String textBefore(Element parent, Element child) {
    StringBuilder result = new StringBuilder();
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength() && nodes.item(index) != child; index++)
      if (!(nodes.item(index) instanceof Element)) result.append(nodes.item(index).getTextContent());
    return result.toString();
  }

  private static String textBetween(Element parent, Element first, Element second) {
    StringBuilder result = new StringBuilder();
    boolean collect = false;
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength(); index++) {
      Node node = nodes.item(index);
      if (node == first) {
        collect = true;
        continue;
      }
      if (node == second) break;
      if (collect && !(node instanceof Element)) result.append(node.getTextContent());
    }
    return result.toString();
  }

  private static String textAfter(Element parent, Element child) {
    StringBuilder result = new StringBuilder();
    boolean collect = false;
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength(); index++) {
      Node node = nodes.item(index);
      if (collect && !(node instanceof Element)) result.append(node.getTextContent());
      if (node == child) collect = true;
    }
    return result.toString();
  }

  private record Extraction(String table, List<Field> fields) {}

  private record Field(
      String column,
      String propertyPath,
      String placeholder,
      String guard,
      EvidenceSite columnEvidence,
      EvidenceSite valueEvidence) {}

  private record EvidenceSite(String context, String token, int tokenOffset) {}

  private record Identifier(String value, int offset) {}

  private record Placeholder(String propertyPath, String raw, int offset) {}

  private record GuardedLeaf(
      String guard, String value, String placeholder, String text, int tokenOffset) {}

  /**
   * XML line-ending normalization with the original UTF-16 offset retained for every normalized
   * boundary. This is intentionally not entity decoding or general XML source reconstruction.
   */
  private record NormalizedXmlSource(String text, int[] rawOffsets) {
    static NormalizedXmlSource from(String raw) {
      StringBuilder normalized = new StringBuilder(raw.length());
      List<Integer> offsets = new ArrayList<>();
      offsets.add(0);
      for (int rawIndex = 0; rawIndex < raw.length(); rawIndex++) {
        char character = raw.charAt(rawIndex);
        if (character == '\r') {
          normalized.append('\n');
          if (rawIndex + 1 < raw.length() && raw.charAt(rawIndex + 1) == '\n') rawIndex++;
        } else {
          normalized.append(character);
        }
        offsets.add(rawIndex + 1);
      }
      int[] rawOffsets = new int[offsets.size()];
      for (int index = 0; index < offsets.size(); index++) rawOffsets[index] = offsets.get(index);
      return new NormalizedXmlSource(normalized.toString(), rawOffsets);
    }

    int rawOffsetAt(int normalizedOffset) {
      return normalizedOffset < 0 || normalizedOffset >= rawOffsets.length
          ? -1
          : rawOffsets[normalizedOffset];
    }
  }

  private static final class Collector {
    final String statementRef;
    final String originalStatementRef;
    final List<ObjectNode> bindings = new ArrayList<>();
    final List<ObjectNode> diagnostics = new ArrayList<>();

    Collector(String statementRef, String originalStatementRef) {
      this.statementRef = statementRef;
      this.originalStatementRef = originalStatementRef;
    }

    void reject(String code, String detail) {
      if (!diagnostics.isEmpty()) return;
      diagnostics
          .add(JSON.createObjectNode().put("statementRef", statementRef).put("code", code).put("detail", detail));
    }

    Result result() {
      return new Result(List.copyOf(bindings), List.copyOf(diagnostics));
    }
  }
}
