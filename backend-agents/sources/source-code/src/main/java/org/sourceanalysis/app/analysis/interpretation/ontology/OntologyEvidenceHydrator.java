package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog.FieldDeclarationView;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog.MethodDeclarationView;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog.ParameterView;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog.TypeDeclaration;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;

/** Directed recovery over snapshot-verified declarations and optional saved physical calls. */
public final class OntologyEvidenceHydrator {
  public record Gap(String code, String subject, String detail) {}

  public record Result(ObjectNode entry, List<Gap> gaps) {}

  private static final Pattern DISPLAY =
      Pattern.compile(
          "^\\s*([A-Za-z_$][A-Za-z0-9_$.]*)\\.([A-Za-z_$][A-Za-z0-9_$]*)\\((.*)\\)\\s*:\\s*(.+?)\\s*$");
  private static final Pattern TYPE_ARGUMENTS = Pattern.compile("<.*>");
  private static final Set<String> KEYWORDS =
      Set.of(
          "if",
          "for",
          "while",
          "switch",
          "catch",
          "return",
          "new",
          "throw",
          "assert",
          "synchronized");

  public Result hydrate(JsonNode original, OntologySourceSupport support) {
    return hydrate(original, support, null);
  }

  /** Reuses only the index created from this exact support within one preparation operation. */
  Result hydrate(JsonNode original, OntologySourceSupport support, DirectoryIndex directory) {
    ObjectNode entry =
        original instanceof ObjectNode object
            ? object.deepCopy()
            : JsonNodeFactory.instance.objectNode();
    if (!entry.path("java").isObject()) return new Result(entry, List.of());
    DirectoryIndex actual = directory == null ? buildIndex(support) : directory;
    if (actual.support != support) throw new IllegalArgumentException("hydration directory support differs");
    State state = new State(entry, support, actual);
    ArrayNode originals = (ArrayNode) entry.path("java").path("methods");
    for (JsonNode call : entry.path("java").path("calls")) direct(state, call);
    for (JsonNode method : originals) {
      MethodDeclarationView declaration = state.methods.get(text(method, "methodKey"));
      if (declaration != null) fields(state, declaration, Set.of(), declaration.methodKey());
    }
    while (!state.pending.isEmpty()) {
      Selected selected = state.pending.removeFirst();
      MethodDeclarationView declaration = state.methods.get(selected.key);
      if (declaration != null)
        methods(state, declaration, selected.callKeys, declaration.methodKey());
    }
    ArrayNode output = entry.with("java").withArray("methods");
    for (Selected selected : state.selected.values()) output.add(selected.node);
    persistence(state);
    return new Result(entry, List.copyOf(state.gaps));
  }

  private static void direct(State state, JsonNode call) {
    String callKey = text(call, "callKey");
    MethodDeclarationView caller = state.methods.get(text(call, "callerMethodKey"));
    if (caller == null || !state.provided.contains(caller.methodKey())) {
      state.gap("CALLER_NOT_SELECTED", callKey, "The saved call has no selected catalog caller.");
      return;
    }
    TypeDeclaration owner = state.owner(caller);
    if (owner == null || !owner.methodKeys().contains(caller.methodKey())) {
      state.gap(
          "CALLER_OWNERSHIP_UNVERIFIED",
          callKey,
          "The saved caller is not owned by one catalog type.");
      return;
    }
    Source source = state.source(caller, callKey);
    if (source == null || source.mask.textBlock) {
      if (source != null)
        state.gap("UNSUPPORTED_TEXT_BLOCK", callKey, "Text blocks are not navigated lexically.");
      return;
    }
    JsonNode range = call.path("navigationSite");
    int absolute = range.path("startOffsetUtf16").asInt(-1);
    int length = range.path("lengthUtf16").asInt(-1);
    Syntax syntax = invocation(source.mask.arguments, absolute - source.start, length);
    if (syntax == null) {
      state.gap(
          "NAVIGATION_SITE_UNSUPPORTED",
          callKey,
          "Saved navigation site was not a physical Java invocation.");
      return;
    }
    OntologySourceSupport.SavedCallFact saved =
        "METHOD".equals(text(call, "kind"))
            ? state.savedCall(caller, callKey, absolute, length, syntax.name)
            : null;
    if (saved == null && syntax.unsupportedGenericComma) {
      state.gap(
          "UNRESOLVED_GENERIC_CONSTRUCTOR_ARITY",
          callKey,
          "A generic constructor type-argument comma prevents lexical arity selection.");
      return;
    }
    int arity = saved == null ? syntax.arity : saved.actualArguments().size();
    List<TypeDeclaration> receivers =
        receiver(state, source.mask.text, syntax.start, owner, callKey);
    if (receivers.isEmpty()) return;
    LinkedHashMap<String, MethodDeclarationView> candidates = new LinkedHashMap<>();
    for (JsonNode observation : call.path("observations")) {
      if (!"UNCONFIRMED".equals(text(observation, "association"))
          || !"REPOSITORY_SOURCE".equals(text(observation, "uriKind"))) continue;
      Display display = display(text(observation, "displayIdentity"));
      if (display == null || !syntax.name.equals(display.name)) continue;
      for (MethodDeclarationView candidate : state.methodsNamed(syntax.name, arity)) {
        if (!state.recoverable(candidate)
            || !syntax.name.equals(candidate.name())) continue;
        TypeDeclaration candidateOwner = state.owner(candidate);
        if (candidateOwner == null || !receivers.contains(candidateOwner)) continue;
        if (matches(display, candidate, candidateOwner))
          candidates.put(candidate.methodKey(), candidate);
      }
    }
    if (candidates.isEmpty()) {
      state.gap(
          "NO_MATCHING_REPOSITORY_CANDIDATE",
          callKey,
          "No repository observation matched the physical call site.");
      return;
    }
    if (candidates.size() > 1)
      state.gap(
          "CANDIDATE_OVERLOAD_AMBIGUITY",
          callKey,
          "All matching overloads were retained as candidates.");
    for (MethodDeclarationView candidate : candidates.values())
      addMethod(state, candidate, Set.of(callKey), caller.methodKey());
  }

  private static void methods(
      State state, MethodDeclarationView current, Set<String> origins, String fromMethod) {
    Source source = state.source(current, current.methodKey());
    if (source == null) return;
    if (source.mask.textBlock) {
      state.gap(
          "UNSUPPORTED_TEXT_BLOCK",
          current.methodKey(),
          "Text blocks are not navigated lexically.");
      return;
    }
    TypeDeclaration owner = state.owner(current);
    if (owner == null) return;
    fields(state, current, origins, fromMethod);
    int start = source.mask.text.indexOf('{');
    if (start < 0) return;
    for (int at = start + 1; at < source.mask.text.length(); ) {
      Token token = token(source.mask.text, at);
      if (token == null) {
        at++;
        continue;
      }
      at = token.end;
      if (KEYWORDS.contains(token.text)) continue;
      Syntax invocation = invocation(source.mask.arguments, token.start, token.text.length());
      if (invocation == null || !token.text.equals(invocation.name)) continue;
      OntologySourceSupport.SavedCallFact saved =
          state.savedCall(
              current, null, source.start + token.start, token.text.length(), token.text);
      if (saved == null && invocation.unsupportedGenericComma) {
        state.gap(
            "UNRESOLVED_GENERIC_CONSTRUCTOR_ARITY",
            current.methodKey(),
            "A generic constructor type-argument comma prevents lexical arity selection.");
        continue;
      }
      int arity = saved == null ? invocation.arity : saved.actualArguments().size();
      Set<String> callOrigins = saved == null ? origins : Set.of(saved.callKey());
      List<TypeDeclaration> receivers =
          receiver(state, source.mask.text, token.start, owner, current.methodKey());
      if (receivers.isEmpty()) continue;
      LinkedHashMap<String, MethodDeclarationView> candidates = new LinkedHashMap<>();
      for (MethodDeclarationView candidate : state.methodsNamed(token.text, arity)) {
        TypeDeclaration candidateOwner = state.owner(candidate);
        if (state.recoverable(candidate)
            && candidate.name().equals(token.text)
            && candidateOwner != null
            && receivers.contains(candidateOwner)) {
          candidates.put(candidate.methodKey(), candidate);
        }
      }
      if (candidates.size() > 1)
        state.gap(
            "CANDIDATE_OVERLOAD_AMBIGUITY",
            current.methodKey(),
            "Weak lexical matching retained every matching overload.");
      for (MethodDeclarationView candidate : candidates.values()) {
        if (state.selected.containsKey("M:" + candidate.methodKey())) {
          state.merge(candidate.methodKey(), false, callOrigins, fromMethod);
          state.gap(
              "RECOVERY_CYCLE_STOP",
              current.methodKey(),
              "A previously visited candidate stopped recursive recovery.");
        } else addMethod(state, candidate, callOrigins, fromMethod);
      }
    }
  }

  private static void fields(
      State state, MethodDeclarationView current, Set<String> origins, String fromMethod) {
    Source source = state.source(current, current.methodKey());
    if (source == null || source.mask.textBlock) return;
    TypeDeclaration owner = state.owner(current);
    if (owner == null) return;
    int start = Math.max(0, source.mask.text.indexOf('{') + 1);
    String masked = source.mask.text;
    for (int at = start; at < masked.length(); ) {
      Token first = token(masked, at);
      if (first == null) {
        at++;
        continue;
      }
      at = first.end;
      List<String> parts = new ArrayList<>();
      parts.add(first.text);
      int cursor = first.end;
      while (true) {
        cursor = space(masked, cursor);
        if (cursor >= masked.length() || masked.charAt(cursor) != '.') break;
        Token next = token(masked, space(masked, cursor + 1));
        if (next == null) break;
        parts.add(next.text);
        cursor = next.end;
      }
      if (parts.size() < 2
          || (space(masked, cursor) < masked.length()
              && masked.charAt(space(masked, cursor)) == '(')) continue;
      String fieldName = parts.remove(parts.size() - 1);
      String typeName = String.join(".", parts);
      List<TypeDeclaration> types =
          "this".equals(typeName) ? List.of(owner) : state.types(typeName);
      LinkedHashMap<String, FieldDeclarationView> candidates = new LinkedHashMap<>();
      for (TypeDeclaration type : types)
        for (String key : type.fieldKeys()) {
          FieldDeclarationView field = state.fields.get(key);
          if (field != null && field.name().equals(fieldName))
            candidates.put(field.fieldKey(), field);
        }
      if (candidates.size() > 1)
        state.gap(
            "CANDIDATE_FIELD_AMBIGUITY",
            current.methodKey(),
            "More than one registered field matched a qualified reference.");
      for (FieldDeclarationView field : candidates.values())
        addField(state, field, origins, fromMethod);
    }
  }

  private static List<TypeDeclaration> receiver(
      State state, String masked, int nameStart, TypeDeclaration caller, String subject) {
    int left = nameStart - 1;
    while (left >= 0 && Character.isWhitespace(masked.charAt(left))) left--;
    if (left < 0 || masked.charAt(left) != '.') return List.of(caller);
    left--;
    while (left >= 0 && Character.isWhitespace(masked.charAt(left))) left--;
    int end = left + 1;
    while (left >= 0 && (idPart(masked.charAt(left)) || masked.charAt(left) == '.')) left--;
    String value = masked.substring(left + 1, end);
    if (value.isBlank() || value.startsWith(".") || value.endsWith(".")) {
      state.gap(
          "UNSUPPORTED_RECEIVER",
          subject,
          "Receiver was not a supported field, this, or registered type.");
      return List.of();
    }
    if ("this".equals(value)) return List.of(caller);
    for (String fieldKey : caller.fieldKeys()) {
      FieldDeclarationView field = state.fields.get(fieldKey);
      if (field != null && field.name().equals(value)) {
        List<TypeDeclaration> types = state.types(field.typeText());
        if (!types.isEmpty()) return types;
      }
    }
    List<TypeDeclaration> types = state.types(value);
    if (!types.isEmpty()) return types;
    state.gap(
        "UNSUPPORTED_RECEIVER",
        subject,
        "Local aliases, chains, and unknown receivers are not followed.");
    return List.of();
  }

  private static void addMethod(
      State state, MethodDeclarationView method, Set<String> calls, String fromMethod) {
    if (state.provided.contains(method.methodKey())) return;
    String key = "M:" + method.methodKey();
    if (state.selected.containsKey(key)) {
      state.merge(method.methodKey(), false, calls, fromMethod);
      return;
    }
    Optional<OntologySourceSupport.SourceSlice> slice =
        state.support.slice(method.sourcePath(), method.sourceRange());
    if (slice.isEmpty()) {
      state.gap(
          "INVALID_DECLARATION_RANGE",
          method.methodKey(),
          "Saved method range could not be reopened exactly.");
      return;
    }
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.put("methodKey", method.methodKey())
        .put("kind", method.kind())
        .put("declaringType", method.declaringType())
        .put("name", method.name())
        .put("returnTypeText", method.returnTypeText())
        .put("bodyPresent", method.hasBody())
        .put("recoveryAssociation", "CANDIDATE");
    ArrayNode parameters = node.putArray("parameters");
    for (ParameterView parameter : method.parameters())
      parameters
          .addObject()
          .put("ordinal", parameter.ordinal())
          .put("name", parameter.name())
          .put("typeText", parameter.typeText())
          .put("varArgs", parameter.varArgs());
    source(node.putObject("source"), slice.get());
    Selected selected = new Selected(method.methodKey(), false, node);
    state.selected.put(key, selected);
    state.merge(method.methodKey(), false, calls, fromMethod);
    state.pending.add(selected);
  }

  private static void addField(
      State state, FieldDeclarationView field, Set<String> calls, String fromMethod) {
    String key = "F:" + field.fieldKey();
    if (state.selected.containsKey(key)) {
      state.merge(field.fieldKey(), true, calls, fromMethod);
      return;
    }
    Optional<OntologySourceSupport.SourceSlice> slice =
        state.support.slice(field.sourcePath(), field.sourceRange());
    if (slice.isEmpty()) {
      state.gap(
          "INVALID_DECLARATION_RANGE",
          field.fieldKey(),
          "Saved field range could not be reopened exactly.");
      return;
    }
    TypeDeclaration owner = state.fieldOwners.get(field.fieldKey());
    if (owner == null) {
      state.gap(
          "FIELD_OWNER_UNKNOWN", field.fieldKey(), "Catalog field ownership was unavailable.");
      return;
    }
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    node.put("methodKey", field.fieldKey())
        .put("fieldKey", field.fieldKey())
        .put("kind", "FIELD")
        .put("declaringType", owner.qualifiedName())
        .put("name", field.name())
        .put("typeText", field.typeText())
        .put("bodyPresent", true)
        .put("recoveryAssociation", "CANDIDATE");
    source(node.putObject("source"), slice.get());
    state.selected.put(key, new Selected(field.fieldKey(), true, node));
    state.merge(field.fieldKey(), true, calls, fromMethod);
  }

  private static void persistence(State state) {
    PersistenceMaterialIndex index = state.support.persistence().orElse(null);
    if (index == null) return;
    LinkedHashSet<String> recovered = new LinkedHashSet<>();
    for (Selected selected : state.selected.values())
      if (!selected.field) recovered.add(selected.key);
    recovered.addAll(state.provided);
    if (recovered.isEmpty()) return;
    ObjectNode persistence = state.entry.with("persistence");
    ArrayNode resources = array(persistence, "resources"),
        statements = array(persistence, "statements"),
        bindings = array(persistence, "bindings");
    Set<String> presentResources = values(resources, "resourcePath"),
        presentStatements = values(statements, "statementRef"),
        presentBindings = values(bindings, "methodKey");
    boolean used = false;
    for (PersistenceMaterialIndex.JavaBinding binding : index.bindings()) {
      if (!recovered.contains(binding.methodKey()) || !state.exactMapperBinding(binding)) continue;
      used = true;
      if (presentBindings.add(binding.methodKey())) {
        ObjectNode target =
            bindings
                .addObject()
                .put("javaInterfaceFqn", binding.javaInterfaceFqn())
                .put("methodKey", binding.methodKey())
                .put("methodSignature", binding.methodSignature())
                .put("candidateNature", "CANDIDATE");
        ArrayNode refs = target.putArray("statementRefs");
        for (PersistenceMaterialIndex.StatementRef ref : binding.statementRefs())
          refs.addObject()
              .put("statementRef", ref.statementRef())
              .put("databaseId", ref.databaseId());
      }
      for (PersistenceMaterialIndex.StatementRef ref : binding.statementRefs())
        for (PersistenceMaterialIndex.Statement statement : index.statements()) {
          if (!statement.statementRef().equals(ref.statementRef())
              || !presentStatements.add(statement.statementRef())) continue;
          ObjectNode target =
              statements
                  .addObject()
                  .put("statementRef", statement.statementRef())
                  .put("resourceRef", statement.resourceRef())
                  .put("namespace", statement.namespace())
                  .put("statementId", statement.statementId())
                  .put("statementKind", statement.statementKind())
                  .put("databaseId", statement.databaseId());
          ArrayNode dependencies = target.putArray("dependencyRefs");
          for (PersistenceMaterialIndex.DependencyRef dependency : statement.dependencyRefs())
            dependencies
                .addObject()
                .put("kind", dependency.kind())
                .put("reference", dependency.reference())
                .put("resolution", dependency.resolution());
        }
    }
    if (!used) return;
    Map<String, PersistenceMaterialIndex.Resource> resourcesByPath = new LinkedHashMap<>();
    for (PersistenceMaterialIndex.Resource resource : index.resources())
      resourcesByPath.put(resource.resourcePath(), resource);
    Set<String> selectedResourcePaths = new LinkedHashSet<>();
    ArrayDeque<String> pendingResourcePaths = new ArrayDeque<>();
    for (JsonNode statement : statements) {
      String resourceRef = text(statement, "resourceRef");
      if (selectedResourcePaths.add(resourceRef)) pendingResourcePaths.add(resourceRef);
    }
    while (!pendingResourcePaths.isEmpty()) {
      PersistenceMaterialIndex.Resource resource =
          resourcesByPath.get(pendingResourcePaths.removeFirst());
      if (resource == null) continue;
      for (String dependency : resource.dependencyResourcePaths())
        if (selectedResourcePaths.add(dependency)) pendingResourcePaths.add(dependency);
    }
    for (PersistenceMaterialIndex.Resource resource : index.resources())
      if (selectedResourcePaths.contains(resource.resourcePath())
          && presentResources.add(resource.resourcePath())) {
        ObjectNode target =
            resources
                .addObject()
                .put("resourcePath", resource.resourcePath())
                .put("namespace", resource.namespace())
                .put("rawSource", resource.rawSource());
        ArrayNode dependencies = target.putArray("dependencyResourcePaths");
        resource.dependencyResourcePaths().forEach(dependencies::add);
      }
  }

  private static boolean matches(
      Display display, MethodDeclarationView method, TypeDeclaration owner) {
    if (display.parameters.size() != method.parameters().size()
        || !same(display.owner, owner.qualifiedName())
        || !same(display.returnType, method.returnTypeText())) return false;
    for (int index = 0; index < display.parameters.size(); index++)
      if (!same(display.parameters.get(index), method.parameters().get(index).typeText()))
        return false;
    return true;
  }

  private static boolean same(String first, String second) {
    String a = normalize(first), b = normalize(second);
    return a.equals(b) || leaf(a).equals(leaf(b));
  }

  private static String normalize(String value) {
    String result =
        value == null
            ? ""
            : TYPE_ARGUMENTS.matcher(value.replace('$', '.').replace("...", "[]"))
                .replaceAll("").replace(" ", "");
    while (result.endsWith("[]")) result = result.substring(0, result.length() - 2);
    return result;
  }

  private static String leaf(String value) {
    int dot = value.lastIndexOf('.');
    return dot < 0 ? value : value.substring(dot + 1);
  }

  /** Preserves the old Java type-name candidate scan, including ambiguous leaves and order. */
  static final class TypeLookup {
    private final Map<String, List<TypeDeclaration>> byLeaf;

    TypeLookup(List<TypeDeclaration> declarations) {
      Map<String, List<TypeDeclaration>> index = new LinkedHashMap<>();
      for (TypeDeclaration declaration : List.copyOf(declarations)) {
        index.computeIfAbsent(leaf(normalize(declaration.qualifiedName())), ignored -> new ArrayList<>())
            .add(declaration);
      }
      index.replaceAll((key, values) -> List.copyOf(values));
      byLeaf = Map.copyOf(index);
    }

    List<TypeDeclaration> resolve(String name) {
      // The old path normalized wanted once, then normalized it again inside same().
      return byLeaf.getOrDefault(leaf(normalize(normalize(name))), List.of());
    }
  }

  private static Display display(String value) {
    Matcher match = DISPLAY.matcher(value);
    if (!match.matches()) return null;
    return new Display(match.group(1), match.group(2), split(match.group(3)), match.group(4));
  }

  private static List<String> split(String value) {
    if (value.trim().isEmpty()) return List.of();
    ArrayList<String> result = new ArrayList<>();
    int depth = 0, begin = 0;
    for (int index = 0; index < value.length(); index++) {
      char c = value.charAt(index);
      if (c == '<') depth++;
      else if (c == '>') depth--;
      else if (c == ',' && depth == 0) {
        result.add(value.substring(begin, index).trim());
        begin = index + 1;
      }
    }
    result.add(value.substring(begin).trim());
    return result;
  }

  private static void source(ObjectNode target, OntologySourceSupport.SourceSlice slice) {
    target
        .put("path", slice.path())
        .put("sourceSha256", slice.sha256())
        .put("startOffsetUtf16", slice.startOffsetUtf16())
        .put("lengthUtf16", slice.lengthUtf16())
        .put("text", slice.text());
  }

  private static ArrayNode array(ObjectNode node, String name) {
    if (node.path(name) instanceof ArrayNode array) return array;
    node.remove(name);
    return node.putArray(name);
  }

  private static Set<String> values(ArrayNode nodes, String field) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (JsonNode node : nodes)
      if (node.path(field).isTextual()) result.add(node.path(field).textValue());
    return result;
  }

  private static String text(JsonNode node, String field) {
    return node != null && node.path(field).isTextual() ? node.path(field).textValue() : "";
  }

  private static int space(String text, int at) {
    while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++;
    return at;
  }

  private static boolean idStart(char value) {
    return Character.isJavaIdentifierStart(value) || value == '$';
  }

  private static boolean idPart(char value) {
    return Character.isJavaIdentifierPart(value) || value == '$';
  }

  private static Token token(String text, int at) {
    if (at < 0 || at >= text.length() || !idStart(text.charAt(at))) return null;
    int end = at + 1;
    while (end < text.length() && idPart(text.charAt(end))) end++;
    return new Token(at, end, text.substring(at, end));
  }

  private static Syntax invocation(String text, int start, int savedLength) {
    Token name = token(text, start);
    if (name == null || savedLength != name.text.length()) return null;
    int open = space(text, name.end);
    if (open >= text.length() || text.charAt(open) != '(') return null;
    int depth = 1, commas = 0;
    boolean content = false, unsupportedGenericComma = false;
    for (int index = open + 1; index < text.length(); index++) {
      char c = text.charAt(index);
      if (depth == 1
          && c == 'n'
          && (index == 0 || !idPart(text.charAt(index - 1)))
          && genericConstructorWithComma(text, index)) unsupportedGenericComma = true;
      if (c == '(' || c == '[' || c == '{') {
        if (depth == 1) content = true;
        depth++;
      } else if (c == ')' || c == ']' || c == '}') {
        if (--depth == 0)
          return new Syntax(start, name.text, content ? commas + 1 : 0, unsupportedGenericComma);
      } else if (depth == 1 && c == ',') commas++;
      else if (depth == 1 && !Character.isWhitespace(c)) content = true;
    }
    return null;
  }

  private static boolean genericConstructorWithComma(String text, int start) {
    Token keyword = token(text, start);
    if (keyword == null || !"new".equals(keyword.text)) return false;
    int cursor = space(text, keyword.end);
    if (cursor == keyword.end) return false;
    boolean comma = false;
    while (true) {
      Token part = token(text, cursor);
      if (part == null) return false;
      cursor = space(text, part.end);
      if (cursor < text.length() && text.charAt(cursor) == '<') {
        int depth = 1;
        cursor++;
        while (cursor < text.length() && depth > 0) {
          char c = text.charAt(cursor++);
          if (c == '<') depth++;
          else if (c == '>') depth--;
          else if (c == ',') comma = true;
          else if (!(idPart(c) || Character.isWhitespace(c) || c == '.' || c == '?'
              || c == '[' || c == ']' || c == '&')) return false;
        }
        if (depth != 0) return false;
        cursor = space(text, cursor);
      }
      if (cursor < text.length() && text.charAt(cursor) == '.') {
        cursor = space(text, cursor + 1);
        continue;
      }
      return comma && cursor < text.length() && text.charAt(cursor) == '(';
    }
  }

  private record Display(String owner, String name, List<String> parameters, String returnType) {}

  private record Token(int start, int end, String text) {}

  private record Syntax(int start, String name, int arity, boolean unsupportedGenericComma) {}

  private record Source(int start, Mask mask) {}

  private static final class Selected {
    final String key;
    final boolean field;
    final ObjectNode node;
    final Set<String> callKeys = new LinkedHashSet<>();

    Selected(String key, boolean field, ObjectNode node) {
      this.key = key;
      this.field = field;
      this.node = node;
    }
  }

  /** Builds an immutable directory from the actual support used in this operation. */
  static DirectoryIndex buildIndex(OntologySourceSupport support) {
    return new DirectoryIndex(support);
  }

  static final class DirectoryIndex {
    private final OntologySourceSupport support;
    final Map<String, MethodDeclarationView> methods;
    final Set<String> ambiguousMethods;
    final Map<String, FieldDeclarationView> fields;
    final Map<String, TypeDeclaration> fieldOwners;
    final Map<String, TypeDeclaration> methodOwners;
    final Set<String> ambiguousMethodOwners;
    final Map<String, List<MethodDeclarationView>> methodsByName;
    final Set<PersistenceMaterialIndex.JavaBinding> exactMapperBindings;
    final Set<String> exactMapperMethodKeys;
    final List<TypeDeclaration> types;
    final TypeLookup typeLookup;

    private DirectoryIndex(OntologySourceSupport support) {
      this.support = Objects.requireNonNull(support, "source support");
      types = support.catalog().types();
      typeLookup = new TypeLookup(types);
      Map<String, MethodDeclarationView> methods = new LinkedHashMap<>();
      Set<String> ambiguousMethods = new LinkedHashSet<>();
      for (MethodDeclarationView method : support.catalog().methods()) {
        if (methods.put(method.methodKey(), method) != null)
          ambiguousMethods.add(method.methodKey());
      }
      Map<String, FieldDeclarationView> fields = new LinkedHashMap<>();
      for (FieldDeclarationView field : support.catalog().fields())
        fields.put(field.fieldKey(), field);
      Map<String, TypeDeclaration> fieldOwners = new LinkedHashMap<>();
      for (TypeDeclaration type : types)
        for (String field : type.fieldKeys()) fieldOwners.put(field, type);
      Map<String, TypeDeclaration> methodOwners = new LinkedHashMap<>();
      Set<String> ambiguousMethodOwners = new LinkedHashSet<>();
      for (TypeDeclaration type : types)
        for (String key : type.methodKeys()) {
          if (methodOwners.putIfAbsent(key, type) != null) ambiguousMethodOwners.add(key);
        }
      this.methods = java.util.Collections.unmodifiableMap(methods);
      this.ambiguousMethods = java.util.Collections.unmodifiableSet(ambiguousMethods);
      this.fields = java.util.Collections.unmodifiableMap(fields);
      this.fieldOwners = java.util.Collections.unmodifiableMap(fieldOwners);
      this.methodOwners = java.util.Collections.unmodifiableMap(methodOwners);
      this.ambiguousMethodOwners = java.util.Collections.unmodifiableSet(ambiguousMethodOwners);
      Set<PersistenceMaterialIndex.JavaBinding> exactMapperBindings = new LinkedHashSet<>();
      Set<String> exactMapperMethodKeys = new LinkedHashSet<>();
      PersistenceMaterialIndex index = support.persistence().orElse(null);
      if (index != null) {
        for (PersistenceMaterialIndex.JavaBinding binding : index.bindings()) {
          if (exactMapperBinding(binding, index)) {
            exactMapperBindings.add(binding);
            exactMapperMethodKeys.add(binding.methodKey());
          }
        }
      }
      this.exactMapperBindings = java.util.Collections.unmodifiableSet(exactMapperBindings);
      this.exactMapperMethodKeys = java.util.Collections.unmodifiableSet(exactMapperMethodKeys);
      Map<String, List<MethodDeclarationView>> methodsByName = new LinkedHashMap<>();
      for (MethodDeclarationView method : methods.values()) {
        if (recoverable(method) && method.name() != null)
          methodsByName.computeIfAbsent(method.name(), ignored -> new ArrayList<>()).add(method);
      }
      methodsByName.replaceAll((key, values) -> List.copyOf(values));
      this.methodsByName = java.util.Collections.unmodifiableMap(methodsByName);
    }

    boolean recoverable(MethodDeclarationView method) {
      return method != null
          && "METHOD".equals(method.kind())
          && (method.hasBody() || exactMapperMethodKeys.contains(method.methodKey()));
    }

    private boolean exactMapperBinding(
        PersistenceMaterialIndex.JavaBinding binding, PersistenceMaterialIndex index) {
      MethodDeclarationView method = methods.get(binding.methodKey());
      TypeDeclaration owner = owner(method);
      if (method == null
          || !"METHOD".equals(method.kind())
          || owner == null
          || !"INTERFACE".equals(owner.kind())
          || !owner.qualifiedName().equals(binding.javaInterfaceFqn())
          || binding.statementRefs().isEmpty()) return false;
      for (PersistenceMaterialIndex.StatementRef reference : binding.statementRefs()) {
        boolean mapped = false;
        for (PersistenceMaterialIndex.Statement statement : index.statements()) {
          if (!reference.statementRef().equals(statement.statementRef())
              || !Objects.equals(reference.databaseId(), statement.databaseId())
              || !owner.qualifiedName().equals(statement.namespace())) continue;
          for (PersistenceMaterialIndex.Resource resource : index.resources()) {
            if (statement.resourceRef().equals(resource.resourcePath())
                && statement.namespace().equals(resource.namespace())) {
              mapped = true;
              break;
            }
          }
          if (mapped) break;
        }
        if (!mapped) return false;
      }
      return true;
    }

    TypeDeclaration owner(MethodDeclarationView method) {
      return method == null || ambiguousMethodOwners.contains(method.methodKey())
          ? null
          : methodOwners.get(method.methodKey());
    }
  }

  private static final class State {
    final ObjectNode entry;
    final OntologySourceSupport support;
    final DirectoryIndex directory;
    final Map<String, MethodDeclarationView> methods;
    final Set<String> ambiguousMethods;
    final Map<String, FieldDeclarationView> fields;
    final Map<String, TypeDeclaration> fieldOwners;
    final Map<String, List<MethodDeclarationView>> methodsByName;
    final TypeLookup typeLookup;
    final Set<String> provided = new LinkedHashSet<>();
    final Map<String, Selected> selected = new LinkedHashMap<>();
    final ArrayDeque<Selected> pending = new ArrayDeque<>();
    final List<Gap> gaps = new ArrayList<>();

    State(ObjectNode entry, OntologySourceSupport support, DirectoryIndex directory) {
      this.entry = entry;
      this.support = support;
      this.directory = directory;
      methods = directory.methods;
      ambiguousMethods = directory.ambiguousMethods;
      fields = directory.fields;
      fieldOwners = directory.fieldOwners;
      methodsByName = directory.methodsByName;
      typeLookup = directory.typeLookup;
      for (JsonNode method : entry.path("java").path("methods"))
        if (method.path("methodKey").isTextual())
          provided.add(method.path("methodKey").textValue());
    }

    boolean recoverable(MethodDeclarationView method) {
      return directory.recoverable(method);
    }

    boolean exactMapperBinding(PersistenceMaterialIndex.JavaBinding binding) {
      return directory.exactMapperBindings.contains(binding);
    }

    TypeDeclaration owner(MethodDeclarationView method) {
      return directory.owner(method);
    }

    OntologySourceSupport.SavedCallFact savedCall(
        MethodDeclarationView caller, String callKey, int offset, int length, String name) {
      if (caller == null
          || ambiguousMethods.contains(caller.methodKey())
          || owner(caller) == null
          || support.slice(caller.sourcePath(), caller.sourceRange()).isEmpty()) return null;
      OntologySourceSupport.SavedCallFact match = null;
      for (OntologySourceSupport.SavedCallFact fact :
          support.savedCallFacts(text(entry, "entryId"))) {
        if (!"METHOD".equals(fact.kind())
            || !caller.methodKey().equals(fact.callerMethodKey())
            || (callKey != null && !callKey.equals(fact.callKey()))
            || fact.navigationSite().startOffsetUtf16() != offset
            || fact.navigationSite().lengthUtf16() != length
            || !contains(caller.sourceRange(), fact.site())
            || !contains(fact.site(), fact.navigationSite())
            || fact.actualArguments().isEmpty()) continue;
        boolean dense = true;
        for (int index = 0; index < fact.actualArguments().size(); index++) {
          if (fact.actualArguments().get(index).ordinal() != index) dense = false;
        }
        if (!dense
            || !support
                .slice(caller.sourcePath(), fact.site())
                .map(slice -> slice.text().equals(fact.expression()))
                .orElse(false)
            || !support
                .slice(caller.sourcePath(), fact.navigationSite())
                .map(slice -> slice.text().equals(name))
                .orElse(false)) continue;
        if (match != null) return null;
        match = fact;
      }
      return match;
    }

    private static boolean contains(SourceRange outer, SourceRange inner) {
      return inner.startOffsetUtf16() >= outer.startOffsetUtf16()
          && (long) inner.startOffsetUtf16() + inner.lengthUtf16()
              <= (long) outer.startOffsetUtf16() + outer.lengthUtf16();
    }

    List<MethodDeclarationView> methodsNamed(String name, int arity) {
      return methodsByName.getOrDefault(name, List.of()).stream()
          .filter(
              method -> {
                List<ParameterView> parameters = method.parameters();
                int count = parameters.size();
                return count > 0 && parameters.get(count - 1).varArgs()
                    ? arity >= count - 1
                    : arity == count;
              })
          .toList();
    }

    List<TypeDeclaration> types(String name) {
      return typeLookup.resolve(name);
    }

    Source source(MethodDeclarationView method, String subject) {
      Optional<OntologySourceSupport.SourceSlice> slice =
          support.slice(method.sourcePath(), method.sourceRange());
      if (slice.isEmpty()) {
        gap("INVALID_DECLARATION_RANGE", subject, "Saved Java declaration range was unavailable.");
        return null;
      }
      return new Source(slice.get().startOffsetUtf16(), mask(slice.get().text()));
    }

    void gap(String code, String subject, String detail) {
      gaps.add(new Gap(code, subject, detail));
    }

    void merge(String key, boolean field, Set<String> calls, String method) {
      Selected selected = this.selected.get((field ? "F:" : "M:") + key);
      if (selected == null) return;
      selected.callKeys.addAll(calls);
      ArrayNode refs = selected.node.withArray("recoveredFromCallKeys");
      refs.removeAll();
      selected.callKeys.forEach(refs::add);
      ArrayNode methods = selected.node.withArray("recoveredFromMethodKeys");
      if (!method.isBlank()) {
        boolean present = false;
        for (JsonNode origin : methods)
          if (origin.isTextual() && method.equals(origin.textValue())) {
            present = true;
            break;
          }
        if (!present) methods.add(method);
      }
    }
  }

  private record Mask(String text, String arguments, boolean textBlock) {}

  static String maskCommentsAndStrings(String source) {
    Mask masked = mask(source);
    return masked.textBlock ? "" : masked.text;
  }

  private static Mask mask(String source) {
    char[] output = source.toCharArray();
    boolean[] literals = new boolean[output.length];
    boolean textBlock = false;
    for (int index = 0; index < output.length; ) {
      if (index + 2 < output.length
          && output[index] == '"'
          && output[index + 1] == '"'
          && output[index + 2] == '"') {
        textBlock = true;
        output[index++] = ' ';
        output[index++] = ' ';
        output[index++] = ' ';
        continue;
      }
      if (index + 1 < output.length && output[index] == '/' && output[index + 1] == '/') {
        while (index < output.length && output[index] != '\n') output[index++] = ' ';
        continue;
      }
      if (index + 1 < output.length && output[index] == '/' && output[index + 1] == '*') {
        output[index++] = ' ';
        output[index++] = ' ';
        while (index + 1 < output.length && !(output[index] == '*' && output[index + 1] == '/'))
          output[index++] = ' ';
        if (index + 1 < output.length) {
          output[index++] = ' ';
          output[index++] = ' ';
        }
        continue;
      }
      if (output[index] == '\'' || output[index] == '"') {
        char quote = output[index];
        literals[index] = true;
        output[index++] = ' ';
        while (index < output.length) {
          char c = output[index];
          output[index++] = ' ';
          if (c == '\\' && index < output.length) output[index++] = ' ';
          else if (c == quote) break;
        }
        continue;
      }
      index++;
    }
    String masked = new String(output);
    // Preserve literal presence only for arity; token and receiver scans use the original mask.
    for (int index = 0; index < output.length; index++)
      if (literals[index]) output[index] = '#';
    return new Mask(masked, new String(output), textBlock);
  }
}
