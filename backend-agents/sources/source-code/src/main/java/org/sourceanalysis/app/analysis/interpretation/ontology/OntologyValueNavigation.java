package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bounded lexical numeric navigation; it makes no runtime or ordering claims. */
public final class OntologyValueNavigation {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String BASIS = "BOUNDED_LEXICAL_NUMERIC_NAVIGATION";
  private static final String LIMITATION =
      "Lexical candidate navigation only; runtime behavior and execution order are not established.";
  private static final String TEXT_BLOCK_LIMITATION =
      "Java text blocks are unsupported by this bounded lexer and are excluded from discovery.";
  private static final Pattern JAVA_NUMERIC_BINDING =
      Pattern.compile(
          "\\b(?:byte|short|int|long|float|double|Byte|Short|Integer|Long|Float|Double|BigDecimal|BigInteger)"
              + "(?:\\s*\\[\\s*\\])?\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*(?=(?:=|;|,|\\)))");
  private static final Pattern JAVASCRIPT_BINDING =
      Pattern.compile("\\b(?:let|const|var)\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*(?=(?:=|;|,))");
  private static final Pattern QUALIFIED =
      Pattern.compile("\\b([A-Za-z_$][A-Za-z0-9_$]*(?:\\s*\\.\\s*[A-Za-z_$][A-Za-z0-9_$]*)+)");
  private static final Pattern NUMBER = Pattern.compile("\\b\\d+(?:\\.\\d+)?\\b");

  /** Returns a copied input with only additive navigation records. */
  public ObjectNode enrich(ObjectNode input) {
    Objects.requireNonNull(input, "input");
    ObjectNode result = input.deepCopy();
    ArrayNode tasks = array(result, "valueReadingTasks");
    ArrayNode locations = array(result, "sourceLocations");
    ArrayNode limitations = array(result, "limitations");
    ArrayNode gaps = array(result, "technicalGaps");
    Map<String, Body> bodies = bodies(result.path("bodies"));
    Set<String> locationRefs = refs(locations, "locationRef");
    Set<String> seedRefs = refs(tasks, "seedRef");
    int[] next = {nextNumber(locationRefs, "N"), nextNumber(seedRefs, "Q")};

    boolean discovered = false;
    for (JsonNode material : result.path("materials")) {
      String materialRef = text(material, "materialRef");
      Body body = bodies.get(text(material, "bodyRef"));
      if (materialRef.isBlank() || body == null) continue;

      String language =
          nonblank(text(material, "language"), body.language()).toUpperCase(Locale.ROOT);
      String context = nonblank(text(material, "executionContext"), "UNSPECIFIED_CONTEXT");
      String useRef = text(material, "ownerUseRef");
      if (!"JAVA".equals(language) && !"JAVASCRIPT".equals(language)) {
        addOnce(
            limitations,
            "VALUE_NAVIGATION_UNSUPPORTED_LANGUAGE:" + nonblank(language, "UNSPECIFIED"));
        gap(gaps, "VALUE_NAVIGATION_UNSUPPORTED_LANGUAGE", materialRef);
        continue;
      }

      LexedText lexed = lex(body.text(), "JAVA".equals(language));
      if (lexed.textBlock()) {
        addOnce(limitations, TEXT_BLOCK_LIMITATION);
        gap(gaps, "VALUE_NAVIGATION_TEXT_BLOCK_UNSUPPORTED", materialRef);
      }

      List<Binding> bindings =
          "JAVA".equals(language) ? javaBindings(lexed.text()) : javascriptBindings(lexed.text());
      bindings.addAll(qualifiedBindings(lexed.text(), bindings, language));
      bindings.sort(Comparator.comparingInt(Binding::declarationStart).thenComparing(Binding::key));

      Map<String, ObjectNode> statementLocations = new LinkedHashMap<>();
      for (Binding binding : distinct(bindings)) {
        List<Effect> effects = effects(lexed.text(), binding, language);
        if (effects.isEmpty() || queryOnlyIdentity(lexed.text(), binding, effects)) continue;

        ArrayNode refs = JSON.createArrayNode();
        for (Effect effect : effects) {
          String position = effect.start() + ":" + effect.length();
          ObjectNode location = statementLocations.get(position);
          if (location == null) {
            String ref = unique("N", next, 0, locationRefs);
            location = locations.addObject();
            location
                .put("locationRef", ref)
                .put("materialRef", materialRef)
                .put("startOffsetUtf16", effect.start())
                .put("lengthUtf16", effect.length())
                .put("syntaxKind", effect.kind())
                .put("discoveryBasis", BASIS)
                .put("executionContextHint", context)
                .put("executionContext", context)
                .put("supportClassification", "CANDIDATE")
                .put("navigationSupport", "LEXICAL_CANDIDATE");
            if (!useRef.isBlank()) location.put("useRef", useRef);
            statementLocations.put(position, location);
          } else if (effectPriority(effect.kind())
              > effectPriority(location.path("syntaxKind").asText())) {
            location.put("syntaxKind", effect.kind());
          }
          String locationRef = location.path("locationRef").asText();
          refs.add(locationRef);
        }

        ObjectNode task = tasks.addObject();
        task.put("seedRef", unique("Q", next, 1, seedRefs));
        task.put("materialRef", materialRef);
        task.put("bindingHint", binding.hint());
        task.put("executionContext", context);
        task.set("locationRefs", refs);
        task.put("discoveryBasis", BASIS);
        task.putArray("limitations");
        discovered = true;
      }
    }
    if (discovered) addOnce(limitations, LIMITATION);
    return result;
  }

  private static List<Binding> javaBindings(String source) {
    List<Binding> result = new ArrayList<>();
    Matcher matcher = JAVA_NUMERIC_BINDING.matcher(source);
    while (matcher.find()) {
      String name = matcher.group(1);
      result.add(
          new Binding(
              "java:" + name + ':' + matcher.start(1),
              name,
              "JAVA_NUMERIC_DECLARATION_OR_PARAMETER",
              matcher.start(1),
              false));
    }
    return result;
  }

  private static List<Binding> javascriptBindings(String source) {
    List<Binding> result = new ArrayList<>();
    Matcher matcher = JAVASCRIPT_BINDING.matcher(source);
    while (matcher.find()) {
      String name = matcher.group(1);
      result.add(
          new Binding(
              "javascript:" + name + ':' + matcher.start(1),
              name,
              "JAVASCRIPT_VARIABLE",
              matcher.start(1),
              false));
    }
    return result;
  }

  private static List<Binding> qualifiedBindings(
      String source, List<Binding> knownBindings, String language) {
    Set<String> knownNames = new LinkedHashSet<>();
    for (Binding binding : knownBindings) knownNames.add(binding.name());
    List<Binding> result = new ArrayList<>();
    Matcher matcher = QUALIFIED.matcher(source);
    while (matcher.find()) {
      String name = compact(matcher.group(1));
      String root = name.substring(0, name.indexOf('.'));
      String leaf = name.substring(name.lastIndexOf('.') + 1);
      boolean javaField =
          "JAVA".equals(language) && "this".equals(root) && knownNames.contains(leaf);
      int after = matcher.end();
      while (after < source.length() && Character.isWhitespace(source.charAt(after))) after++;
      String statement =
          source.substring(
              statementStart(source, matcher.start()), statementEnd(source, matcher.end()));
      boolean javascriptField =
          "JAVASCRIPT".equals(language)
              && (after == source.length() || source.charAt(after) != '(')
              && (NUMBER.matcher(statement).find()
                  || hasArithmetic(compact(statement))
                  || knownNames.stream().anyMatch(known -> word(known).matcher(statement).find()));
      if (javaField || javascriptField) {
        result.add(
            new Binding(
                language + ":qualified:" + name + ':' + matcher.start(),
                name,
                language + "_QUALIFIED_FIELD",
                matcher.start(),
                true));
      }
    }
    return result;
  }

  private static List<Effect> effects(String source, Binding binding, String language) {
    Map<String, Effect> result = new LinkedHashMap<>();
    boolean numericalEffect = false;
    Matcher matcher =
        (binding.qualified() ? exact(binding.name()) : word(binding.name())).matcher(source);
    while (matcher.find()) {
      if (!binding.qualified() && qualifiedPart(source, matcher.start())) continue;
      int start = statementStart(source, matcher.start());
      int end = statementEnd(source, matcher.end());
      while (start < end && Character.isWhitespace(source.charAt(start))) start++;
      while (end > start && Character.isWhitespace(source.charAt(end - 1))) end--;
      String kind = effectKind(source.substring(start, end), binding, language, matcher.start());
      numericalEffect |= !kind.isEmpty();
      if (kind.isEmpty()) kind = "VALUE_USE";
      String key = start + ":" + end;
      Effect existing = result.get(key);
      Effect candidate = new Effect(start, end - start, kind);
      if (existing == null || effectPriority(candidate.kind()) > effectPriority(existing.kind())) {
        result.put(key, candidate);
      }
    }
    return numericalEffect ? new ArrayList<>(result.values()) : List.of();
  }

  private static String effectKind(
      String statement, Binding binding, String language, int occurrenceStart) {
    String compact = compact(statement);
    boolean assignment = hasAssignment(compact);
    boolean bigDecimalOperation = hasAny(compact, ".add(", ".subtract(", ".multiply(", ".divide(");
    boolean comparison =
        compact.contains(".compareTo(") || hasAny(compact, "==", "!=", ">=", "<=", ">", "<");
    boolean arithmetic = hasArithmetic(compact);
    boolean configuration = hasAny(compact, "config.", "configuration.", "settings.", "defaults.");
    boolean initialized = occurrenceStart == binding.declarationStart();
    boolean defaultValue =
        NUMBER.matcher(statement).find()
            || compact.contains("BigDecimal.ZERO")
            || compact.contains("BigInteger.ZERO");
    boolean formField = "JAVASCRIPT".equals(language) && binding.qualified();
    if (bigDecimalOperation) return "CALCULATION";
    if (comparison) return "COMPARISON";
    if (arithmetic) return "ARITHMETIC";
    if (configuration && assignment) return "CONFIG_OVERRIDE";
    if (formField && assignment) return "FORM_FIELD_WRITE_OR_UPDATE";
    if ((initialized && assignment) || (assignment && defaultValue))
      return "DEFAULT_OR_INITIALIZATION";
    if (formField) return "FORM_FIELD_READ_OR_WRITE";
    return "";
  }

  private static boolean hasAssignment(String value) {
    for (int index = 0; index < value.length(); index++) {
      if (value.charAt(index) != '=') continue;
      char before = index == 0 ? 0 : value.charAt(index - 1);
      char after = index + 1 == value.length() ? 0 : value.charAt(index + 1);
      if (before != '=' && before != '!' && before != '<' && before != '>' && after != '=')
        return true;
    }
    return false;
  }

  private static boolean hasArithmetic(String value) {
    return value.indexOf('+') >= 0
        || value.indexOf('*') >= 0
        || value.indexOf('/') >= 0
        || value.indexOf('%') >= 0
        || value.indexOf('-') >= 0;
  }

  private static boolean hasAny(String value, String... candidates) {
    for (String candidate : candidates) if (value.contains(candidate)) return true;
    return false;
  }

  private static int effectPriority(String kind) {
    return switch (kind) {
      case "CALCULATION" -> 6;
      case "ARITHMETIC", "COMPARISON" -> 5;
      case "CONFIG_OVERRIDE" -> 4;
      case "FORM_FIELD_WRITE_OR_UPDATE" -> 3;
      default -> 1;
    };
  }

  private static boolean queryOnlyIdentity(String source, Binding binding, List<Effect> effects) {
    String name = binding.name().toLowerCase(Locale.ROOT);
    if (!(name.startsWith("id") || name.endsWith("id"))) return false;
    for (Effect effect : effects) {
      if (!"DEFAULT_OR_INITIALIZATION".equals(effect.kind()) && !"VALUE_USE".equals(effect.kind()))
        return false;
    }
    String lower = source.toLowerCase(Locale.ROOT);
    return hasAny(lower, ".get", ".set", ".find", ".lookup", ".query");
  }

  private static LexedText lex(String source, boolean java) {
    StringBuilder result = new StringBuilder(source.length());
    boolean textBlock = false;
    for (int index = 0; index < source.length(); ) {
      if (source.startsWith("//", index)) {
        index = maskLine(source, result, index);
      } else if (source.startsWith("/*", index)) {
        index = maskDelimited(source, result, index, "*/");
      } else if (java && source.startsWith("\"\"\"", index)) {
        textBlock = true;
        index = maskDelimited(source, result, index, "\"\"\"");
      } else {
        char current = source.charAt(index);
        if (current == '\'' || current == '\"' || current == '`') {
          index = maskString(source, result, index, current);
        } else {
          result.append(current);
          index++;
        }
      }
    }
    return new LexedText(result.toString(), textBlock);
  }

  private static int maskLine(String source, StringBuilder result, int index) {
    int end = index;
    while (end < source.length() && source.charAt(end) != '\n' && source.charAt(end) != '\r') end++;
    mask(source, result, index, end);
    return end;
  }

  private static int maskDelimited(
      String source, StringBuilder result, int index, String terminator) {
    int marker = source.indexOf(terminator, index + terminator.length());
    int end = marker < 0 ? source.length() : marker + terminator.length();
    mask(source, result, index, end);
    return end;
  }

  private static int maskString(String source, StringBuilder result, int index, char quote) {
    int end = index + 1;
    boolean escaped = false;
    while (end < source.length()) {
      char current = source.charAt(end++);
      if (current == quote && !escaped) break;
      escaped = current == '\\' && !escaped;
      if (current != '\\') escaped = false;
    }
    mask(source, result, index, end);
    return end;
  }

  private static void mask(String source, StringBuilder result, int start, int end) {
    for (int index = start; index < end; index++) {
      char current = source.charAt(index);
      result.append(current == '\n' || current == '\r' ? current : ' ');
    }
  }

  private static Map<String, Body> bodies(JsonNode nodes) {
    Map<String, Body> result = new LinkedHashMap<>();
    for (JsonNode body : nodes) {
      String ref = text(body, "bodyRef");
      if (!ref.isBlank() && body.path("exactText").isTextual()) {
        result.put(ref, new Body(text(body, "language"), text(body, "exactText")));
      }
    }
    return result;
  }

  private static ArrayNode array(ObjectNode input, String field) {
    JsonNode value = input.get(field);
    return value instanceof ArrayNode array ? array : input.putArray(field);
  }

  private static Set<String> refs(ArrayNode nodes, String field) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode node : nodes) {
      String ref = text(node, field);
      if (!ref.isBlank()) result.add(ref);
    }
    return result;
  }

  private static int nextNumber(Set<String> refs, String prefix) {
    int next = 1;
    for (String ref : refs) {
      if (!ref.startsWith(prefix)) continue;
      try {
        next = Math.max(next, Integer.parseInt(ref.substring(prefix.length())) + 1);
      } catch (NumberFormatException ignored) {
        // Reserved non-numeric references do not affect generated numbering.
      }
    }
    return next;
  }

  private static String unique(String prefix, int[] next, int slot, Set<String> existing) {
    String value;
    do {
      value = prefix + next[slot]++;
    } while (!existing.add(value));
    return value;
  }

  private static void addOnce(ArrayNode target, String value) {
    for (JsonNode existing : target) if (value.equals(existing.asText())) return;
    target.add(value);
  }

  private static void gap(ArrayNode gaps, String code, String subjectRef) {
    for (JsonNode existing : gaps) {
      if (code.equals(text(existing, "code")) && subjectRef.equals(text(existing, "subjectRef")))
        return;
    }
    gaps.addObject().put("code", code).put("subjectRef", subjectRef);
  }

  private static List<Binding> distinct(List<Binding> bindings) {
    Map<String, Binding> hints = new LinkedHashMap<>();
    for (Binding binding : bindings) {
      // Qualified names are body-local reading hints, not proved instance/scope identities.
      String key = binding.qualified() ? binding.kind() + ":" + binding.name() : binding.key();
      hints.putIfAbsent(key, binding);
    }
    return new ArrayList<>(hints.values());
  }

  private static Pattern word(String value) {
    return Pattern.compile("(?<![A-Za-z0-9_$])" + Pattern.quote(value) + "(?![A-Za-z0-9_$])");
  }

  private static Pattern exact(String value) {
    return Pattern.compile("(?<![A-Za-z0-9_$])" + Pattern.quote(value) + "(?![A-Za-z0-9_$])");
  }

  private static boolean qualifiedPart(String source, int start) {
    for (int index = start - 1; index >= 0; index--) {
      if (Character.isWhitespace(source.charAt(index))) continue;
      return source.charAt(index) == '.';
    }
    return false;
  }

  private static int statementStart(String source, int index) {
    while (index > 0 && ";{}\n\r".indexOf(source.charAt(index - 1)) < 0) index--;
    return index;
  }

  private static int statementEnd(String source, int index) {
    while (index < source.length() && ";{}\n\r".indexOf(source.charAt(index)) < 0) index++;
    return index;
  }

  private static String compact(String value) {
    return value.replaceAll("\\s+", "");
  }

  private static String text(JsonNode node, String field) {
    return node != null && node.path(field).isTextual() ? node.path(field).textValue() : "";
  }

  private static String nonblank(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }

  private record Body(String language, String text) {}

  private record Binding(
      String key, String name, String kind, int declarationStart, boolean qualified) {
    String hint() {
      return kind + ":" + name;
    }
  }

  private record Effect(int start, int length, String kind) {}

  private record LexedText(String text, boolean textBlock) {}
}
