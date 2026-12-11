package org.sourceanalysis.app.adapter.cli;

import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.exc.StreamConstraintsException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.Sha256Digest;

/**
 * Reads routing metadata after full frozen-byte identity and strict JSON syntax checks. This is not
 * complete frozen-contract, registry, source-basis or Provider authorization.
 */
final class OntologyFrozenSourceRouting {
  private static final String PREFIX = "model-job-execution-config:";
  private static final int MAX_METADATA_BYTES = 1_048_576;
  private static final Set<String> BUDGET_FIELDS =
      Set.of(
          "maxStarts",
          "maxConcurrency",
          "quotaScope",
          "cohortId",
          "sourceBasisSha256",
          "completeGeneratedEntryIds",
          "cohortMaxConcurrency");
  // Runtime frozen contracts have no v7. v30 is the scoped model representation rule.
  private static final Set<String> SCHEMAS =
      Set.of(
          "model-job-execution-config-v6",
          "model-job-execution-config-v8",
          "model-job-execution-config-v9",
          "model-job-execution-config-v10",
          "model-job-execution-config-v11",
          "model-job-execution-config-v12",
          "model-job-execution-config-v13",
          "model-job-execution-config-v14",
          "model-job-execution-config-v15",
          "model-job-execution-config-v16",
          "model-job-execution-config-v17",
          "model-job-execution-config-v18",
          "model-job-execution-config-v19",
          "model-job-execution-config-v20",
          "model-job-execution-config-v21",
          "model-job-execution-config-v22",
          "model-job-execution-config-v23",
          "model-job-execution-config-v24",
          "model-job-execution-config-v25",
          "model-job-execution-config-v26",
          "model-job-execution-config-v27",
          "model-job-execution-config-v28",
          "model-job-execution-config-v29",
          "model-job-execution-config-v30",
          "model-job-execution-config-v38",
          "ontology-source-selection-reading-execution",
          OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION,
          OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION,
          OntologyUsePublicationContract.SHARED_EXECUTION_CONFIGURATION,
          OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION,
          OntologyUsePublicationContract.EXECUTION_CONFIGURATION);
  private static final JsonFactory FACTORY =
      JsonFactory.builder()
          .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
          .disable(StreamReadFeature.AUTO_CLOSE_SOURCE)
          .streamReadConstraints(
              StreamReadConstraints.builder().maxStringLength(MAX_METADATA_BYTES).build())
          .build();
  private static final ObjectMapper JSON = new ObjectMapper(FACTORY);

  private OntologyFrozenSourceRouting() {}

  /** Does not open the selected output registry or validate any unselected frozen contract. */
  static Metadata read(Path journalDirectory, ArtifactReference reference) {
    if (journalDirectory == null
        || reference == null
        || !reference.artifactId().value().equals(PREFIX + reference.sha256().value())) {
      throw invalid();
    }
    try {
      Path file = locate(journalDirectory, reference);
      MessageDigest digest = sha256();
      try (InputStream input =
              Files.newInputStream(file, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
          CountedDigestInputStream verified = new CountedDigestInputStream(input, digest);
          InputStreamReader reader =
              new InputStreamReader(
                  verified,
                  StandardCharsets.UTF_8
                      .newDecoder()
                      .onMalformedInput(CodingErrorAction.REPORT)
                      .onUnmappableCharacter(CodingErrorAction.REPORT));
          JsonParser parser = FACTORY.createParser(reader)) {
        Selection selected = new Selection();
        if (parser.nextToken() != JsonToken.START_OBJECT) throw invalid();
        scan(parser, Position.ROOT, selected);
        if (parser.nextToken() != null || verified.read() != -1) throw invalid();
        if (!HexFormat.of().formatHex(digest.digest()).equals(reference.sha256().value())) {
          throw new IllegalArgumentException("ONTOLOGY_FROZEN_SOURCE_ROUTING_SHA_MISMATCH");
        }
        return selected.finish(verified.bytes);
      }
    } catch (IOException | SecurityException failure) {
      throw new IllegalArgumentException("ONTOLOGY_FROZEN_SOURCE_ROUTING_INVALID", failure);
    }
  }

  /** selectedMetadataBytes sums compact UTF-8 JSON bytes of all captured routing/budget values. */
  record Metadata(
      String schemaVersion,
      Path outputRegistryFile,
      ArtifactReference outputRegistryRef,
      ObjectNode sourceBasis,
      Optional<ScopedReadingMetadata> scopedReading,
      Optional<ProjectionMetadata> projection,
      long verifiedBytes,
      long selectedMetadataBytes,
      long skippedTrees) {
    Metadata {
      sourceBasis = sourceBasis.deepCopy();
    }

    @Override
    public ObjectNode sourceBasis() {
      return sourceBasis.deepCopy();
    }
  }

  record ProjectionMetadata(ObjectNode rule, ObjectNode selectedScope, ObjectNode identity,
      String compactReadingCommonSha256, String sharedPriorReadingCommonSha256,
      String modelProtocol, String validationPolicy) {
    ProjectionMetadata {
      rule = rule.deepCopy(); selectedScope = selectedScope.deepCopy();
      identity = identity.deepCopy();
    }
    @Override public ObjectNode rule() { return rule.deepCopy(); }
    @Override public ObjectNode selectedScope() { return selectedScope.deepCopy(); }
    @Override public ObjectNode identity() { return identity.deepCopy(); }
  }

  /** Saved budget declarations only; Runtime must authenticate the existing shared ledger. */
  record ScopedReadingMetadata(
      String originalJournalDirectory, ObjectNode budget, ArrayNode scopeReceiptEntryIds) {
    ScopedReadingMetadata {
      budget = budget.deepCopy();
      scopeReceiptEntryIds = scopeReceiptEntryIds.deepCopy();
    }

    @Override
    public ObjectNode budget() {
      return budget.deepCopy();
    }

    @Override
    public ArrayNode scopeReceiptEntryIds() {
      return scopeReceiptEntryIds.deepCopy();
    }
  }

  private static Path locate(Path journal, ArtifactReference reference) throws IOException {
    if (!journal.isAbsolute() || !journal.equals(journal.normalize())) throw invalid();
    Path current = journal.getRoot();
    for (Path part : journal) {
      current = current.resolve(part);
      if (Files.isSymbolicLink(current)) throw invalid();
    }
    if (!Files.isDirectory(journal, LinkOption.NOFOLLOW_LINKS)
        || !journal.toRealPath().equals(journal)) {
      throw invalid();
    }
    Path directory = journal.resolve("ontology-configurations");
    if (Files.isSymbolicLink(directory)
        || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
      throw invalid();
    }
    Path file = directory.resolve(reference.sha256().value() + ".json");
    if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
      throw invalid();
    }
    return file;
  }

  private enum Position {
    ROOT,
    CONFIG,
    ONTOLOGY,
    PATHS,
    POLICIES,
    CONTROLS,
    ORCHESTRATION,
    SCOPE,
    RECEIPT,
    USE_EXECUTION,
    READING_RESOURCES
  }

  private static void scan(JsonParser parser, Position position, Selection selected)
      throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
      String field = parser.currentName();
      if (parser.nextToken() == null) throw invalid();
      switch (position) {
        case ROOT -> {
          selected.rootFields.add(field);
          switch (field) {
            case "schemaVersion" -> selected.schema = capture(parser, selected);
            case "modelEvidenceProjection" -> selected.projection = capture(parser, selected);
            case "firstLayerRules" -> selected.firstLayerRules = capture(parser, selected);
            case "selectedScope" -> {
              if (selected.projection != null) selected.selectedScope = capture(parser, selected);
              else skip(parser, selected);
            }
            case "manifest" -> {
              // Canonical v30 orders manifest before its projection field, so it is not captured here.
              skip(parser, selected);
            }
            case "refinementExecution" -> {
              if (selected.projection != null)
                selected.refinementIsNull = parser.currentToken() == JsonToken.VALUE_NULL;
              skip(parser, selected);
            }
            case "useExecution" -> {
              if (selected.projection != null) scan(parser, Position.USE_EXECUTION, selected);
              else skip(parser, selected);
            }
            case "normalizedConfig" -> scan(parser, Position.CONFIG, selected);
            case "outputControls" -> scan(parser, Position.CONTROLS, selected);
            case "sourceBasis" -> selected.basis = capture(parser, selected);
            case "orchestration" -> {
              if (parser.currentToken() != JsonToken.VALUE_NULL)
                scan(parser, Position.ORCHESTRATION, selected);
            }
            default -> skip(parser, selected);
          }
        }
        case CONFIG -> {
          if ("policies".equals(field)) scan(parser, Position.POLICIES, selected);
          else if ("paths".equals(field)) scan(parser, Position.PATHS, selected);
          else if ("ontology".equals(field) && parser.currentToken() == JsonToken.START_OBJECT)
            scan(parser, Position.ONTOLOGY, selected);
          else skip(parser, selected);
        }
        case ONTOLOGY -> {
          if ("modelEvidenceProjection".equals(field)) selected.normalizedProjection = capture(parser, selected);
          else skip(parser, selected);
        }
        case PATHS -> {
          if ("journalDirectory".equals(field))
            selected.originalJournal = capture(parser, selected);
          else skip(parser, selected);
        }
        case POLICIES -> {
          if ("output".equals(field)) selected.output = capture(parser, selected);
          else skip(parser, selected);
        }
        case CONTROLS -> {
          if ("artifactPolicyRegistryRef".equals(field))
            selected.registry = capture(parser, selected);
          else skip(parser, selected);
        }
        case ORCHESTRATION -> {
          if ("budget".equals(field)) selected.budget = capture(parser, selected);
          else if ("modelProtocol".equals(field)) selected.modelProtocol = capture(parser, selected);
          else if ("identity".equals(field) && selected.projection != null)
            selected.identity = capture(parser, selected);
          else if ("scope".equals(field)) scan(parser, Position.SCOPE, selected);
          else skip(parser, selected);
        }
        case SCOPE -> {
          if ("receipt".equals(field)) scan(parser, Position.RECEIPT, selected);
          else skip(parser, selected);
        }
        case RECEIPT -> {
          if ("entryIds".equals(field)) selected.receiptEntryIds = capture(parser, selected);
          else skip(parser, selected);
        }
        case USE_EXECUTION -> {
          if ("executionBinding".equals(field)) selected.executionBinding = capture(parser, selected);
          else if ("resourceDigests".equals(field)
              && (OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(text(selected.schema))
                  || "ontology-source-selection-reading-execution".equals(text(selected.schema))))
            scan(parser, Position.READING_RESOURCES, selected);
          else skip(parser, selected);
        }
        case READING_RESOURCES -> {
          if ("compactReadingCommonSha256".equals(field)) selected.compactReadingResource = capture(parser, selected);
          else if ("sharedPriorReadingCommonSha256".equals(field)) selected.sharedPriorReadingResource = capture(parser, selected);
          else skip(parser, selected);
        }
      }
    }
  }

  private static void skip(JsonParser parser, Selection selected) throws IOException {
    if (parser.currentToken() == JsonToken.START_OBJECT
        || parser.currentToken() == JsonToken.START_ARRAY) {
      selected.skippedTrees++;
      parser.skipChildren();
    }
  }

  private static JsonNode capture(JsonParser parser, Selection selected) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    OutputStream bounded =
        new OutputStream() {
          @Override
          public void write(int value) {
            reserve(1);
            bytes.write(value);
          }

          @Override
          public void write(byte[] value, int offset, int length) {
            reserve(length);
            bytes.write(value, offset, length);
          }

          private void reserve(int count) {
            if (count > MAX_METADATA_BYTES - selected.metadataBytes) throw metadataLimit();
            selected.metadataBytes += count;
          }
        };
    try (JsonGenerator generator = FACTORY.createGenerator(bounded)) {
      generator.copyCurrentStructure(parser);
    } catch (StreamConstraintsException tooLarge) {
      throw metadataLimit();
    }
    return JSON.readTree(bytes.toByteArray());
  }

  private static final class Selection {
    private JsonNode schema;
    private JsonNode output;
    private JsonNode registry;
    private JsonNode basis;
    private JsonNode originalJournal;
    private JsonNode budget;
    private JsonNode receiptEntryIds;
    private JsonNode projection;
    private JsonNode firstLayerRules;
    private JsonNode modelProtocol;
    private JsonNode selectedScope;
    private JsonNode identity;
    private JsonNode executionBinding;
    private JsonNode compactReadingResource;
    private JsonNode sharedPriorReadingResource;
    private JsonNode normalizedProjection;
    private boolean refinementIsNull;
    private final Set<String> rootFields = new java.util.LinkedHashSet<>();
    private long metadataBytes;
    private long skippedTrees;

    private Metadata finish(long verifiedBytes) {
      String version = text(schema);
      if (!SCHEMAS.contains(version)
          || !(registry instanceof ObjectNode ref)
          || ref.size() != 2
          || !ref.has("artifactId")
          || !ref.has("sha256")
          || !(basis instanceof ObjectNode sourceBasis)) throw invalid();
      String id = text(ref.get("artifactId"));
      if (!id.startsWith("artifact-policy-registry:")) throw invalid();
      ArtifactReference outputRef =
          new ArtifactReference(ArtifactId.parse(id), Sha256Digest.parse(text(ref.get("sha256"))));
      Path path;
      String declared = text(output);
      try {
        path = Path.of(declared);
      } catch (InvalidPathException malformed) {
        throw invalid();
      }
      if (!path.isAbsolute()
          || !path.equals(path.normalize())
          || !declared.equals(path.toString())) {
        throw invalid();
      }
      return new Metadata(
          version,
          path,
          outputRef,
          sourceBasis,
          scopedReading(),
          projectionMetadata(version),
          verifiedBytes,
          metadataBytes,
          skippedTrees);
    }

    private Optional<ProjectionMetadata> projectionMetadata(String version) {
      boolean sourceSelection = "ontology-source-selection-reading-execution".equals(version);
      boolean shared = OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(version);
      boolean savedFrontend = OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION.equals(version)
          || (shared || sourceSelection) && rootFields.contains("savedFrontendProjection");
      boolean authorized = OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION.equals(version)
          || ((savedFrontend || shared) && rootFields.contains("readingCampaign"));
      boolean sourceValidatedRules = sourceSelection || "model-job-execution-config-v38".equals(version)
          || shared || authorized || savedFrontend || OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(version);
      if (!"model-job-execution-config-v30".equals(version) && !sourceValidatedRules) {
        if (projection != null || firstLayerRules != null) throw invalid();
        return Optional.empty();
      }
      if (sourceValidatedRules ? !(firstLayerRules instanceof ObjectNode rules)
              || rules.size() != 2
              || !"ontology-use-material-projection-v2".equals(rules.path("materialProjection").asText())
              || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.supportsFirstLayerValidationPolicy(rules.path("validationPolicy").asText())
          : firstLayerRules != null) throw invalid();
      Set<String> expectedRoots = new java.util.HashSet<>(Set.of("schemaVersion", "normalizedConfig", "profile", "sourceBasis",
          "upstreamRefs", "selectedScope", "manifest", "outputControls", "modelSettings", "useExecution", "refinementExecution",
          "orchestration", "modelEvidenceProjection"));
      if (sourceValidatedRules) expectedRoots.add("firstLayerRules");
      if (authorized || sourceSelection) expectedRoots.add("readingCampaign");
      if (savedFrontend) expectedRoots.add("savedFrontendProjection");
      boolean separated = OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(version);
      String selectedRule = projection instanceof ObjectNode ruleNode ? text(ruleNode.get("ruleVersion")) : null;
      boolean sharedPrior = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION.equals(selectedRule);
      if (separated || sourceSelection ? !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.isScopedReadingProjection(selectedRule)
          : !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(selectedRule)) throw invalid();
      String compactDigest = null;
      String sharedPriorDigest = null;
      if (separated || sourceSelection) {
        compactDigest = text(compactReadingResource);
        if (!compactDigest.matches("[0-9a-f]{64}")) throw invalid();
      }
      if (sharedPrior) {
        if (!selectedRule.equals(text(normalizedProjection))) throw invalid();
        sharedPriorDigest = text(sharedPriorReadingResource);
        if (!sharedPriorDigest.matches("[0-9a-f]{64}")) throw invalid();
      } else if (sharedPriorReadingResource != null) throw invalid();
      if (!(projection instanceof ObjectNode rule) || rule.size() != 1
          || !refinementIsNull
          || !rootFields.equals(expectedRoots)
          || !(selectedScope instanceof ObjectNode selected) || !(identity instanceof ObjectNode scopedIdentity)
          || !(executionBinding instanceof ObjectNode binding))
        throw invalid();
      if (selected.size() != 2 || !selected.has("operation") || !selected.has("taskRefs")
          || !Set.of("SINGLE", "CATALOG").contains(text(selected.get("operation")))
          || !(selected.get("taskRefs") instanceof ArrayNode refs)
          || scopedIdentity.size() != 5
          || !Set.of("sourceKey", "materialFingerprint", "useManifestSha256", "scopeReceiptSha256", "executionBindingSha256")
              .stream().allMatch(scopedIdentity::has)) throw invalid();
      OntologyConfiguredRuntime.strictSortedStrings(refs);
      text(scopedIdentity.get("sourceKey"));
      for (String field : Set.of("materialFingerprint", "useManifestSha256", "scopeReceiptSha256", "executionBindingSha256"))
        if (!text(scopedIdentity.get(field)).matches("[0-9a-f]{64}")) throw invalid();
      OntologyConfiguredRuntime.validateExecutionBinding(binding);
      String bindingSha = org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(
          new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(binding).copyToByteArray());
      if (!bindingSha.equals(text(scopedIdentity.get("executionBindingSha256")))) throw invalid();
      return Optional.of(new ProjectionMetadata(rule, selected, scopedIdentity, compactDigest, sharedPriorDigest,
          modelProtocol != null && modelProtocol.isTextual() ? modelProtocol.textValue() : null,
          firstLayerRules == null ? null : firstLayerRules.path("validationPolicy").asText(null)));
    }

    private Optional<ScopedReadingMetadata> scopedReading() {
      if (budget == null && receiptEntryIds == null) return Optional.empty();
      if (!(budget instanceof ObjectNode declaredBudget)
          || !(receiptEntryIds instanceof ArrayNode entries)
          || declaredBudget.size() != BUDGET_FIELDS.size()
          || !BUDGET_FIELDS.stream().allMatch(declaredBudget::has)) throw invalid();
      for (String field : Set.of("maxStarts", "maxConcurrency", "cohortMaxConcurrency")) {
        JsonNode value = declaredBudget.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1)
          throw invalid();
      }
      for (String field : Set.of("cohortId", "sourceBasisSha256")) {
        if (!text(declaredBudget.get(field)).matches("[a-f0-9]{64}")) throw invalid();
      }
      text(declaredBudget.get("quotaScope"));
      if (!(declaredBudget.get("completeGeneratedEntryIds") instanceof ArrayNode complete))
        throw invalid();
      stringEntries(complete);
      stringEntries(entries);
      return Optional.of(new ScopedReadingMetadata(text(originalJournal), declaredBudget, entries));
    }
  }

  private static void stringEntries(ArrayNode entries) {
    if (entries.isEmpty()) throw invalid();
    for (JsonNode entry : entries) text(entry);
  }

  private static String text(JsonNode node) {
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }

  private static MessageDigest sha256() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ONTOLOGY_FROZEN_SOURCE_ROUTING_INVALID");
  }

  private static IllegalArgumentException metadataLimit() {
    return new IllegalArgumentException("ONTOLOGY_FROZEN_SOURCE_ROUTING_METADATA_LIMIT");
  }

  private static final class CountedDigestInputStream extends DigestInputStream {
    private long bytes;

    private CountedDigestInputStream(InputStream input, MessageDigest digest) {
      super(input, digest);
    }

    @Override
    public int read() throws IOException {
      int value = super.read();
      if (value != -1) bytes++;
      return value;
    }

    @Override
    public int read(byte[] value, int offset, int length) throws IOException {
      int count = super.read(value, offset, length);
      if (count > 0) bytes += count;
      return count;
    }
  }
}
