package org.sourceanalysis.app.analysis.code.publish;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.code.EngineDescriptor;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;

/** Fresh-reopens and reconstructs the neutral Java index without rerunning an engine. */
public final class JavaCodeIndexReader {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Set<String> RECORD_TYPES =
      Set.of("ENGINE", "TYPE", "METHOD", "CALL", "ENTRY_MEMBERSHIP", "DIAGNOSTIC");
  private final CanonicalAnalysisStepArtifactStore steps;
  private final CanonicalJsonCodec json = new CanonicalJsonCodec();

  public JavaCodeIndexReader(CanonicalAnalysisStepArtifactStore steps) {
    this.steps = Objects.requireNonNull(steps, "analysis step artifact store");
  }

  /** Returns the exact index stored by the supplied Step 03 reference. */
  public JavaCodeIndex reopen(ProgramGraphsReference reference) {
    Objects.requireNonNull(reference, "program graphs reference");
    return reopen(reference, steps.reopen(reference.publication()));
  }

  /** Reconstructs the index from an already verified Step 03 publication. */
  public JavaCodeIndex reopen(
      ProgramGraphsReference reference, ReopenedAnalysisStepPublication step) {
    try {
      Objects.requireNonNull(reference, "program graphs reference");
      Objects.requireNonNull(step, "reopened program graphs publication");
      if (!step.reference().equals(reference.publication())
          || step.reference().address().analysisStepKey() != AnalysisStepKey.PROGRAM_GRAPHS
          || (step.semanticPayloads().size() != 1 && step.semanticPayloads().size() != 8)) {
        throw invalid();
      }
      List<VerifiedCanonicalPayload> matches =
          step.semanticPayloads().stream()
              .filter(
                  value ->
                      JavaCodeIndexPublicationSpecifier.FILE_NAME.equals(
                          value.descriptor().fileName()))
              .toList();
      if (matches.size() != 1) {
        throw invalid();
      }
      VerifiedCanonicalPayload payload = matches.get(0);
      if (!JavaCodeIndexPublicationSpecifier.FILE_NAME.equals(payload.descriptor().fileName())
          || !JavaCodeIndexPublicationSpecifier.ARTIFACT_TYPE.equals(
              payload.descriptor().artifactType())
          || !supportedSchemaVersion(payload.descriptor().schemaVersion())
          || payload.descriptor().mediaType() != CanonicalMediaType.APPLICATION_X_NDJSON) {
        throw invalid();
      }
      return parse(payload.canonicalUtf8(), payload.descriptor().schemaVersion());
    } catch (RuntimeException failure) {
      if (failure instanceof IllegalArgumentException
          && "JAVA_CODE_INDEX_INVALID".equals(failure.getMessage())) {
        throw failure;
      }
      throw invalid();
    }
  }

  private JavaCodeIndex parse(ImmutableBytes bytes, String schemaVersion) {
    List<JavaDeclarationCatalog.TypeDeclaration> types = new ArrayList<>();
    Map<String, MethodRecord> methods = new LinkedHashMap<>();
    Map<EntryCallKey, EntryCodeContext.CallSite> calls = new HashMap<>();
    Map<EntryCodeContext.CallSite, EntryCodeContext.CallSite> sharedCalls = new HashMap<>();
    Map<String, CallSourceSyntax> syntaxByPhysicalCallKey = new HashMap<>();
    Map<String, String> diagnostics = new LinkedHashMap<>();
    List<Membership> memberships = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    EngineRecord engine = null;

    try (var stream = new BufferedInputStream(bytes.openStream())) {
      ByteArrayOutputStream row = new ByteArrayOutputStream();
      boolean sawRow = false;
      byte[] chunk = new byte[8192];
      int count;
      while ((count = stream.read(chunk)) != -1) {
        int start = 0;
        for (int position = 0; position < count; position++) {
          if (chunk[position] != '\n') continue;
          row.write(chunk, start, position - start);
          start = position + 1;
          sawRow = true;
          // Match the previous UTF-8 String decoding and canonical line check, including its
          // treatment of malformed UTF-8, without retaining the complete file or its line trees.
          String text = new String(row.toByteArray(), StandardCharsets.UTF_8);
          row.reset();
          if (text.isBlank()) throw invalid();
          JsonNode parsed = json.parseCanonical(ImmutableBytes.copyOf(text.getBytes(StandardCharsets.UTF_8)));
          if (!(parsed instanceof ObjectNode line)) throw invalid();
          requireFields(line, Set.of("schemaVersion", "recordType", "key", "payload"));
          String type = text(line, "recordType");
          String key = text(line, "key");
          if (!schemaVersion.equals(text(line, "schemaVersion"))
              || !RECORD_TYPES.contains(type)
              || !(line.get("payload") instanceof ObjectNode payload)
              || !identities.add(type + "\u0000" + key)) {
            throw invalid();
          }
          switch (type) {
            case "ENGINE" -> {
              if (engine != null) throw invalid();
              requireFields(payload, Set.of("descriptor", "snapshotId", "snapshotRef", "files",
                  "annotations", "fields", "technicalEnhancements"));
              engine = new EngineRecord(
                  convert(payload.get("descriptor"), EngineDescriptor.class),
                  text(payload, "snapshotId"),
                  convert(payload.get("snapshotRef"), ArtifactReference.class),
                  strings(payload.get("files")),
                  convertList(payload.get("annotations"), JavaDeclarationCatalog.AnnotationView.class),
                  convertList(payload.get("fields"), JavaDeclarationCatalog.FieldDeclarationView.class),
                  convert(payload.get("technicalEnhancements"), EntryCodeContext.TechnicalEnhancements.class));
            }
            case "TYPE" -> types.add(convert(payload, JavaDeclarationCatalog.TypeDeclaration.class));
            case "METHOD" -> {
              requireFields(payload, Set.of("declaration", "code"));
              JavaDeclarationCatalog.MethodDeclarationView declaration =
                  payload.get("declaration").isNull() ? null
                      : convert(payload.get("declaration"), JavaDeclarationCatalog.MethodDeclarationView.class);
              EntryCodeContext.MethodCode code = payload.get("code").isNull() ? null
                  : convert(payload.get("code"), EntryCodeContext.MethodCode.class);
              if ((declaration == null && code == null)
                  || (declaration != null && !key.equals(declaration.methodKey()))
                  || (code != null && !key.equals(code.methodKey()))
                  || methods.put(key, new MethodRecord(declaration, code)) != null) throw invalid();
            }
            case "CALL" -> {
              requireFields(payload, Set.of("entryId", "call"));
              String entryId = text(payload, "entryId");
              if (!(payload.get("call") instanceof ObjectNode callWire)
                  || !validCallWireForSchema(callWire, schemaVersion)) throw invalid();
              EntryCodeContext.CallSite call = convert(callWire, EntryCodeContext.CallSite.class);
              EntryCallKey owner = new EntryCallKey(entryId, call.callKey());
              if (!key.equals(entryCallKey(entryId, call.callKey()))
                  || !validCallForSchema(call, schemaVersion)
                  || calls.containsKey(owner)
                  || !samePhysicalCall(syntaxByPhysicalCallKey, call.callKey(), CallSourceSyntax.from(call))) {
                throw invalid();
              }
              EntryCodeContext.CallSite prior = sharedCalls.putIfAbsent(call, call);
              calls.put(owner, prior == null ? call : prior);
            }
            case "DIAGNOSTIC" -> {
              requireFields(payload, Set.of("path", "detail"));
              String path = text(payload, "path");
              if (!key.equals(path) || diagnostics.put(path, text(payload, "detail")) != null) throw invalid();
            }
            case "ENTRY_MEMBERSHIP" -> {
              requireFields(payload, Set.of("seed", "collectionStatus", "reason", "methodKeys",
                  "callKeys", "supportingSources", "limitations"));
              EntrySeed seed = convert(payload.get("seed"), EntrySeed.class);
              if (!key.equals(seed.entryId())) throw invalid();
              String status = text(payload, "collectionStatus");
              List<String> methodKeys = strings(payload.get("methodKeys"));
              List<String> callKeys = strings(payload.get("callKeys"));
              if ("NOT_COLLECTED".equals(status)) {
                if (!methodKeys.isEmpty() || !callKeys.isEmpty()
                    || !array(payload.get("supportingSources")).isEmpty()
                    || !array(payload.get("limitations")).isEmpty()) throw invalid();
                memberships.add(new Membership(seed, text(payload, "reason"), methodKeys, callKeys,
                    List.of(), List.of()));
              } else if ("COLLECTED".equals(status) && payload.get("reason").isNull()) {
                if (new HashSet<>(callKeys).size() != callKeys.size()) throw invalid();
                memberships.add(new Membership(seed, null, methodKeys, callKeys,
                    convertList(payload.get("supportingSources"), EntryCodeContext.SupportingSource.class),
                    convertList(payload.get("limitations"), EntryCodeContext.Limitation.class)));
              } else throw invalid();
            }
            default -> throw invalid();
          }
        }
        row.write(chunk, start, count - start);
      }
      if (!sawRow || row.size() != 0) throw invalid();
    } catch (IOException failure) {
      throw invalid();
    }

    if (engine == null) throw invalid();
    List<JavaDeclarationCatalog.MethodDeclarationView> declarations =
        methods.values().stream().map(MethodRecord::declaration).filter(Objects::nonNull).toList();
    JavaDeclarationCatalog catalog = new JavaDeclarationCatalog(
        engine.snapshotId(), engine.files(), types, declarations, engine.annotations(), engine.fields(), diagnostics);
    List<JavaCodeIndex.EntryCollection> entries = new ArrayList<>();
    Set<EntryCallKey> referencedCalls = new HashSet<>();
    for (Membership membership : memberships) {
      EntrySeed seed = membership.seed();
      if (membership.reason() != null) {
        entries.add(JavaCodeIndex.EntryCollection.notCollected(seed, membership.reason()));
      } else {
        List<EntryCodeContext.MethodCode> entryMethods = membership.methodKeys().stream()
            .map(key -> requiredCode(methods, key)).toList();
        List<EntryCodeContext.CallSite> entryCalls = membership.callKeys().stream()
            .map(key -> requiredCall(calls, seed.entryId(), key)).toList();
        membership.callKeys().forEach(key -> {
          if (!referencedCalls.add(new EntryCallKey(seed.entryId(), key))) throw invalid();
        });
        EntryCodeContext context = new EntryCodeContext(
            EntryCodeContext.SCHEMA_VERSION, seed.entryId(), seed.methodKey(), entryMethods, entryCalls,
            membership.supportingSources(), membership.limitations(), engine.enhancements());
        entries.add(JavaCodeIndex.EntryCollection.collected(seed, context));
      }
    }
    if (!calls.keySet().equals(referencedCalls)) throw invalid();
    return new JavaCodeIndex(engine.descriptor(), engine.snapshotId(), engine.snapshotRef(),
        catalog, entries, engine.enhancements());
  }

  private static EntryCodeContext.MethodCode requiredCode(
      Map<String, MethodRecord> methods, String key) {
    MethodRecord method = methods.get(key);
    if (method == null || method.code() == null) throw invalid();
    return method.code();
  }

  private static boolean supportedSchemaVersion(String schemaVersion) {
    return JavaCodeIndexPublicationSpecifier.SCHEMA_VERSION.equals(schemaVersion)
        || JavaCodeIndexPublicationSpecifier.TECHNICAL_SCHEMA_VERSION.equals(schemaVersion);
  }

  private static boolean validCallForSchema(EntryCodeContext.CallSite call, String schemaVersion) {
    if (JavaCodeIndexPublicationSpecifier.SCHEMA_VERSION.equals(schemaVersion)) {
      return Set.of("LOCATED", "CANDIDATES", "UNRESOLVED").contains(call.resolution())
          && call.observations().isEmpty();
    }
    if ("EXTERNAL".equals(call.resolution())) {
      return call.targets().isEmpty()
          && call.observations().stream()
              .anyMatch(EntryCodeContext.CallObservation::trustedExternalIdentity);
    }
    if (Set.of("QUERY_FAILED", "NAVIGATION_CONFLICT").contains(call.resolution())) {
      return !call.observations().isEmpty()
          && call.targets().stream().noneMatch(JavaCodeIndexReader::unconfirmedTarget);
    }
    return call.targets().stream().noneMatch(JavaCodeIndexReader::unconfirmedTarget);
  }

  private static boolean validCallWireForSchema(ObjectNode call, String schemaVersion) {
    if (JavaCodeIndexPublicationSpecifier.SCHEMA_VERSION.equals(schemaVersion)) {
      return !call.has("observations");
    }
    return call.get("observations") instanceof ArrayNode;
  }

  private static boolean unconfirmedTarget(EntryCodeContext.CallTarget target) {
    return target.reason() != null
        && Set.of(
                "NAVIGATION_CONFLICT_NOT_EXPANDED",
                "QUERY_FAILED_NOT_EXPANDED",
                "TARGET_LOCATION_IS_NOT_A_CALLABLE_DECLARATION",
                "BINDING_DECLARATION_MISMATCH",
                "BINDING_UNAVAILABLE_NOT_EXPANDED",
                "BINDING_UNSUPPORTED_CALL_KIND_NOT_EXPANDED")
            .contains(target.reason());
  }

  private static EntryCodeContext.CallSite requiredCall(
      Map<EntryCallKey, EntryCodeContext.CallSite> calls, String entryId, String callKey) {
    EntryCodeContext.CallSite call = calls.get(new EntryCallKey(entryId, callKey));
    if (call == null) throw invalid();
    return call;
  }

  private static boolean samePhysicalCall(
      Map<String, CallSourceSyntax> syntaxByPhysicalCallKey,
      String physicalCallKey,
      CallSourceSyntax syntax) {
    CallSourceSyntax existing = syntaxByPhysicalCallKey.putIfAbsent(physicalCallKey, syntax);
    return existing == null || existing.equals(syntax);
  }

  private static String entryCallKey(String entryId, String physicalCallKey) {
    return "entry-call:"
        + sha256(
            concatenate(frame("entry-call-record-v1"), frame(entryId), frame(physicalCallKey)));
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static byte[] frame(String value) {
    byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
    return ByteBuffer.allocate(Long.BYTES + bytes.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(bytes.length)
        .put(bytes)
        .array();
  }

  private static byte[] concatenate(byte[]... values) {
    int size = 0;
    for (byte[] value : values) size = Math.addExact(size, value.length);
    ByteBuffer result = ByteBuffer.allocate(size);
    for (byte[] value : values) result.put(value);
    return result.array();
  }

  private static void requireFields(ObjectNode node, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    node.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static String text(ObjectNode node, String name) {
    JsonNode value = node.get(name);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) throw invalid();
    return value.textValue();
  }

  private static ArrayNode array(JsonNode value) {
    if (!(value instanceof ArrayNode array)) throw invalid();
    return array;
  }

  private static List<String> strings(JsonNode value) {
    List<String> result = new ArrayList<>();
    for (JsonNode item : array(value)) {
      if (!item.isTextual() || item.textValue().isBlank()) throw invalid();
      result.add(item.textValue());
    }
    return List.copyOf(result);
  }

  private static <T> T convert(JsonNode value, Class<T> type) {
    try {
      return MAPPER.treeToValue(value, type);
    } catch (JsonProcessingException failure) {
      throw invalid();
    }
  }

  private static <T> List<T> convertList(JsonNode value, Class<T> type) {
    List<T> result = new ArrayList<>();
    for (JsonNode item : array(value)) result.add(convert(item, type));
    return List.copyOf(result);
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("JAVA_CODE_INDEX_INVALID");
  }

  private record EngineRecord(
      EngineDescriptor descriptor, String snapshotId, ArtifactReference snapshotRef, List<String> files,
      List<JavaDeclarationCatalog.AnnotationView> annotations,
      List<JavaDeclarationCatalog.FieldDeclarationView> fields,
      EntryCodeContext.TechnicalEnhancements enhancements) {}

  private record Membership(
      EntrySeed seed, String reason, List<String> methodKeys, List<String> callKeys,
      List<EntryCodeContext.SupportingSource> supportingSources,
      List<EntryCodeContext.Limitation> limitations) {}

  private record EntryCallKey(String entryId, String physicalCallKey) {}

  private record CallSourceSyntax(
      String callerMethodKey,
      String kind,
      org.sourceanalysis.app.analysis.code.SourceRange site,
      org.sourceanalysis.app.analysis.code.SourceRange navigationSite,
      String expression,
      String receiverExpression,
      List<EntryCodeContext.ActualArgument> actualArguments,
      List<Integer> enclosingControlIndexes,
      boolean deferred) {

    private static CallSourceSyntax from(EntryCodeContext.CallSite call) {
      return new CallSourceSyntax(
          call.callerMethodKey(),
          call.kind(),
          call.site(),
          call.navigationSite(),
          call.expression(),
          call.receiverExpression(),
          call.actualArguments(),
          call.enclosingControlIndexes(),
          call.deferred());
    }
  }

  private record MethodRecord(
      JavaDeclarationCatalog.MethodDeclarationView declaration, EntryCodeContext.MethodCode code) {}
}
