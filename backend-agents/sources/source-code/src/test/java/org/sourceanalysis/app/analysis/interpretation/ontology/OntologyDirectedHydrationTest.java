package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

final class OntologyDirectedHydrationTest {
  private static final String PATH = "src/main/java/neutral/ReservationService.java";
  private static final String SNAPSHOT = "snapshot:" + "c".repeat(64);
  private static final String OTHER = "snapshot:" + "d".repeat(64);
  private static final String COUNT = "neutral.InventoryMapper#count()";
  private static final String COUNT_BODY = "default int count() { return 3; }";
  private static final String LONG_BODY = "default int find(long id) { return 11; }";
  private static final String STRING_BODY = "default int find(String key) { return 12; }";
  private static final String INVOICE_TOTAL = "neutral.ReservationService#invoiceTotal()";
  private static final String TOTAL_QUANTITY = "neutral.InvoiceQuantityMapper#totalQuantity()";
  private static final String UNBOUND_QUANTITY = "neutral.InvoiceQuantityMapper#unboundQuantity()";
  private static final String TOTAL_QUANTITY_BODY = "int totalQuantity();";
  private static final String UNBOUND_QUANTITY_BODY = "int unboundQuantity();";
  private static final String CONSTRUCTOR = "neutral.ReservationService#ReservationService()";
  private static final String CONSTRUCTOR_BODY = "ReservationService() {}";
  private static final String INVOICE_TOTAL_BODY =
      "int invoiceTotal() { invoiceQuantityMapper.totalQuantity(); invoiceQuantityMapper.unboundQuantity(); new ReservationService(); return 0; }";
  private static final String FIELD_BODY = "static final int DEFAULT_LIMIT = 7;";
  private static final String UNRELATED = "FULL_FILE_MARKER";
  private static final String HYDRATION_TYPE = "neutral.HydrationCallSite";
  private static final String STRING_ARGUMENT = HYDRATION_TYPE + "#stringArgument()";
  private static final String CHAR_ARGUMENT = HYDRATION_TYPE + "#charArgument()";
  private static final String PARENTHESIZED_ARGUMENT = HYDRATION_TYPE + "#parenthesizedArgument()";
  private static final String NESTED_ARGUMENT = HYDRATION_TYPE + "#nestedArgument()";
  private static final String ZERO_ARGUMENT = HYDRATION_TYPE + "#zeroArgument()";
  private static final String FALSE_CALL_LIKE = HYDRATION_TYPE + "#falseCallLike()";
  private static final String VARARGS_ZERO_TAIL = HYDRATION_TYPE + "#varargZeroTail()";
  private static final String VARARGS_EXPANDED_TAIL = HYDRATION_TYPE + "#varargExpandedTail()";
  private static final String VARARGS_ARRAY_ARGUMENT = HYDRATION_TYPE + "#varargArrayArgument()";
  private static final String VARARGS_INSUFFICIENT = HYDRATION_TYPE + "#varargInsufficient()";
  private static final String VARARGS_RECURSIVE_CALLER = HYDRATION_TYPE + "#varargRecursiveCaller()";
  private static final String VARARGS_WRAPPER = HYDRATION_TYPE + "#varargWrapper()";
  private static final String TWO_STRING_ARGUMENTS = HYDRATION_TYPE + "#twoStringArguments()";
  private static final String GENERIC_WRAPPER = HYDRATION_TYPE + "#genericWrapper()";
  private static final String GENERIC_TYPE_ARGUMENT = HYDRATION_TYPE + "#genericTypeArgument()";
  private static final String COMPARISON_ARGUMENT = HYDRATION_TYPE + "#comparisonArgument()";
  private static final String COMMENT_ONLY_ARGUMENT = HYDRATION_TYPE + "#commentOnlyArgument()";
  private static final String COMMENT_ONLY_CALL_LIKE = HYDRATION_TYPE + "#commentOnlyCallLike()";
  private static final String FIND_ZERO = HYDRATION_TYPE + "#find()";
  private static final String FIND_STRING = HYDRATION_TYPE + "#find(String)";
  private static final String FIND_CHAR = HYDRATION_TYPE + "#find(char)";
  private static final String FIND_INT = HYDRATION_TYPE + "#find(int)";
  private static final String FIND_TWO_STRINGS = HYDRATION_TYPE + "#find(String,String)";
  private static final String PACK_VARARGS = HYDRATION_TYPE + "#pack(String,int[])";
  private static final String RESTORE_SOURCE_A = HYDRATION_TYPE + "#restoreSourceA()";
  private static final String RESTORE_SOURCE_B = HYDRATION_TYPE + "#restoreSourceB()";
  private static final String RESTORE_TARGET = HYDRATION_TYPE + "#restore()";
  private static final String STRING_ARGUMENT_BODY =
      "int stringArgument() { return find(\"x\"); }";
  private static final String CHAR_ARGUMENT_BODY =
      "int charArgument() { return find('x'); }";
  private static final String PARENTHESIZED_ARGUMENT_BODY =
      "int parenthesizedArgument() { return find(((\"x\"))); }";
  private static final String NESTED_ARGUMENT_BODY =
      "int nestedArgument() { return find(wrapper(\"x\")); }";
  private static final String ZERO_ARGUMENT_BODY = "int zeroArgument() { return find(); }";
  private static final String FALSE_CALL_LIKE_BODY =
      "int falseCallLike() {\n"
          + "    // find(\"x\");\n"
          + "    String text = \"find(\\\"x\\\")\";\n"
          + "    return text.length();\n"
          + "  }";
  private static final String VARARGS_ZERO_TAIL_BODY =
      "int varargZeroTail() { return pack(\"x\"); }";
  private static final String VARARGS_EXPANDED_TAIL_BODY =
      "int varargExpandedTail() { return pack(\"x\", 1, 2); }";
  private static final String VARARGS_ARRAY_ARGUMENT_BODY =
      "int varargArrayArgument() { return pack(\"x\", new int[] {1}); }";
  private static final String VARARGS_INSUFFICIENT_BODY =
      "int varargInsufficient() { return pack(); }";
  private static final String VARARGS_RECURSIVE_CALLER_BODY =
      "int varargRecursiveCaller() { return varargWrapper(); }";
  private static final String VARARGS_WRAPPER_BODY =
      "int varargWrapper() { return pack(\"x\", 1, 2); }";
  private static final String TWO_STRING_ARGUMENTS_BODY =
      "int twoStringArguments() { return find(\"x\",\"y\"); }";
  private static final String GENERIC_WRAPPER_BODY =
      "int genericWrapper() { return genericTypeArgument(); }";
  private static final String GENERIC_CALL_EXPRESSION = "find(new Box<String, Integer>())";
  private static final String GENERIC_ARGUMENT_EXPRESSION = "new Box<String, Integer>()";
  private static final String GENERIC_TYPE_ARGUMENT_BODY =
      "int genericTypeArgument() { return " + GENERIC_CALL_EXPRESSION + "; }";
  private static final String COMPARISON_ARGUMENT_BODY =
      "int comparisonArgument() { return find(left < right ? 1 : 2); }";
  private static final String COMMENT_ONLY_ARGUMENT_BODY =
      "int commentOnlyArgument() { return find(/* \"x\" */); }";
  private static final String COMMENT_ONLY_CALL_LIKE_BODY =
      "int commentOnlyCallLike() {\n"
          + "    /* find(\"x\",\"y\"); */\n"
          + "    return 0;\n"
          + "  }";
  private static final String FIND_ZERO_BODY = "int find() { return 0; }";
  private static final String FIND_STRING_BODY = "int find(String value) { return 1; }";
  private static final String FIND_CHAR_BODY = "int find(char value) { return 2; }";
  private static final String FIND_INT_BODY = "int find(int value) { return 3; }";
  private static final String FIND_TWO_STRINGS_BODY =
      "int find(String left, String right) { return 4; }";
  private static final String PACK_VARARGS_BODY =
      "int pack(String prefix, int... values) { return values.length; }";
  private static final String RESTORE_SOURCE_A_BODY =
      "int restoreSourceA() { return restore(); }";
  private static final String RESTORE_SOURCE_B_BODY =
      "int restoreSourceB() { return restore(); }";
  private static final String RESTORE_TARGET_BODY = "int restore() { return 1; }";
  private static final String JAVA =
      "package neutral;\n\n"
          + "final class Limits {\n  static final int DEFAULT_LIMIT = 7;\n}\n\n"
          + "interface InventoryMapper {\n  default int count() { return 3; }\n"
          + "  default int find(long id) { return 11; }\n"
          + "  default int find(String key) { return 12; }\n}\n\n"
          + "interface InvoiceQuantityMapper {\n  int totalQuantity();\n  int unboundQuantity();\n}\n\n"
          + "final class ReservationService {\n"
          + "  private final InventoryMapper inventoryMapper;\n"
          + "  private final InvoiceQuantityMapper invoiceQuantityMapper;\n"
          + "  ReservationService() {}\n"
          + "  "
          + INVOICE_TOTAL_BODY
          + "\n"
          + "  int remaining() { return inventoryMapper.count() + Limits.DEFAULT_LIMIT + alpha() + inventoryMapper.find(1L); }\n"
          + "  int alpha() { return beta(); }\n  int beta() { return alpha(); }\n"
          + "  int mentions() {\n    // neutral.InventoryMapper#count()\n"
          + "    String text = \"neutral.InventoryMapper#count()\";\n    return text.length();\n  }\n"
          + "  int textBlock() {\n    String text = \"\"\"\n        neutral.InventoryMapper#count()\n        \"\"\";\n    return text.length();\n  }\n"
          + "  int alias() { InventoryMapper mapper = inventoryMapper; return mapper.count(); }\n"
          + "  int unrelated() { return 9001; } // FULL_FILE_MARKER\n}\n\n"
          + "final class HydrationCallSite {\n"
          + "  "
          + STRING_ARGUMENT_BODY
          + "\n  "
          + CHAR_ARGUMENT_BODY
          + "\n  "
          + PARENTHESIZED_ARGUMENT_BODY
          + "\n  "
          + NESTED_ARGUMENT_BODY
          + "\n  int wrapper(String value) { return value.length(); }\n  "
          + ZERO_ARGUMENT_BODY
          + "\n  "
          + FALSE_CALL_LIKE_BODY
          + "\n  "
          + VARARGS_ZERO_TAIL_BODY
          + "\n  "
          + VARARGS_EXPANDED_TAIL_BODY
          + "\n  "
          + VARARGS_ARRAY_ARGUMENT_BODY
          + "\n  "
          + VARARGS_INSUFFICIENT_BODY
          + "\n  "
          + VARARGS_RECURSIVE_CALLER_BODY
          + "\n  "
          + VARARGS_WRAPPER_BODY
          + "\n  "
          + TWO_STRING_ARGUMENTS_BODY
          + "\n  "
          + GENERIC_WRAPPER_BODY
          + "\n  "
          + GENERIC_TYPE_ARGUMENT_BODY
          + "\n  "
          + COMPARISON_ARGUMENT_BODY
          + "\n  "
          + COMMENT_ONLY_ARGUMENT_BODY
          + "\n  "
          + COMMENT_ONLY_CALL_LIKE_BODY
          + "\n  "
          + FIND_ZERO_BODY
          + "\n  "
          + FIND_STRING_BODY
          + "\n  "
          + FIND_CHAR_BODY
          + "\n  "
          + FIND_INT_BODY
          + "\n  "
          + FIND_TWO_STRINGS_BODY
          + "\n  "
          + PACK_VARARGS_BODY
          + "\n  "
          + RESTORE_SOURCE_A_BODY
          + "\n  "
          + RESTORE_SOURCE_B_BODY
          + "\n  "
          + RESTORE_TARGET_BODY
          + "\n}\n";
  private static final String SHA = sha(JAVA.getBytes(StandardCharsets.UTF_8));

  @Test
  void sharedDirectoryMatchesFreshHydrationAndIsolatesTwoEntries() throws Exception {
    F f = new F(SNAPSHOT);
    OntologySourceSupport support = f.support(f.persistence);
    ObjectNode first = f.entry("entry-one", List.of("neutral.ReservationService#remaining()"),
        List.<String[]>of(c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")), false);
    ObjectNode second = f.entry("entry-two", List.of(INVOICE_TOTAL),
        List.<String[]>of(c("invoice", TOTAL_QUANTITY, INVOICE_TOTAL, "METHOD")), false);
    OntologyEvidenceHydrator hydrator = new OntologyEvidenceHydrator();
    var expectedFirst = hydrator.hydrate(first, support);
    var expectedSecond = hydrator.hydrate(second, support);
    assertThat(expectedFirst.entry()).isNotEqualTo(expectedSecond.entry());
    assertThat(candidateMethodKeys(expectedFirst.entry())).contains(COUNT);
    assertThat(candidateMethodKeys(expectedSecond.entry())).contains(TOTAL_QUANTITY).doesNotContain(UNBOUND_QUANTITY);
    Object directory = sharedDirectory(support);

    var actualFirst = hydrateWithDirectory(hydrator, first, support, directory);
    var actualSecond = hydrateWithDirectory(hydrator, second, support, directory);
    assertThat(actualFirst.entry()).isEqualTo(expectedFirst.entry());
    assertThat(actualFirst.gaps()).isEqualTo(expectedFirst.gaps());
    assertThat(actualSecond.entry()).isEqualTo(expectedSecond.entry());
    assertThat(actualSecond.gaps()).isEqualTo(expectedSecond.gaps());
    actualFirst.entry().with("java").withArray("methods").removeAll();
    first.put("callerMutation", true);
    assertThat(hydrateWithDirectory(hydrator, second, support, directory).entry())
        .isEqualTo(expectedSecond.entry());
    assertThat(hydrateWithDirectory(hydrator, second, support, directory).gaps())
        .isEqualTo(expectedSecond.gaps());
  }

  @Test
  void sharedDirectoryRejectsDifferentSupportEvenWithTheSameSnapshot() throws Exception {
    F f = new F(SNAPSHOT);
    OntologySourceSupport withPersistence = f.support(f.persistence);
    OntologySourceSupport withoutPersistence = f.support(null);
    Object directory = sharedDirectory(withPersistence);
    ObjectNode entry = f.entry("entry-one", List.of(INVOICE_TOTAL),
        List.<String[]>of(c("invoice", TOTAL_QUANTITY, INVOICE_TOTAL, "METHOD")), false);

    assertThatThrownBy(() -> hydrateWithDirectory(new OntologyEvidenceHydrator(), entry,
        withoutPersistence, directory)).isInstanceOf(IllegalArgumentException.class);
    assertThat(new OntologyEvidenceHydrator().hydrate(entry, withoutPersistence)).isNotNull();
  }

  @Test
  void preparationWithoutJavaDoesNotBuildAnUnusedMalformedDirectory() {
    F f = new F(SNAPSHOT);
    List<JavaDeclarationCatalog.TypeDeclaration> types = new ArrayList<>(f.catalog.types());
    for (int i = 0; i < types.size(); i++) {
      var type = types.get(i);
      if ("neutral.InvoiceQuantityMapper".equals(type.qualifiedName())) {
        types.set(i, new JavaDeclarationCatalog.TypeDeclaration(type.sourcePath(), type.sourceRange(),
            null, type.kind(), type.annotationKeys(), type.fieldKeys(), type.methodKeys(), type.supertypeTexts()));
      }
    }
    var catalog = new JavaDeclarationCatalog(f.catalog.snapshotId(), f.catalog.files(), types,
        f.catalog.methods(), f.catalog.annotations(), f.catalog.fields(), f.catalog.fileDiagnostics());
    OntologySourceSupport support = new OntologySourceSupport(f.basis, catalog, f.sources, f.persistence);
    ObjectNode entry = f.entry("no-java", List.of(), List.of(), false);
    entry.remove("java");

    assertThat(new OntologyEvidenceHydrator().hydrate(entry, support).entry()).isEqualTo(entry);
    OntologyUseMaterials prepared = new OntologyUseMaterialPreparer(null)
        .prepare(f.corpus(entry).withSourceSupport(support));
    assertThat(prepared.sourceMap().path("originalEntries").get(0).path("originalEvidence"))
        .isEqualTo(entry);
  }

  @Test
  void sharedDirectoryOwnsImmutableCatalogCollections() throws Exception {
    F f = new F(SNAPSHOT);
    Object directory = sharedDirectory(f.support(f.persistence));
    int checked = 0;
    for (var field : directory.getClass().getDeclaredFields()) {
      field.setAccessible(true);
      Object value = field.get(directory);
      if (value instanceof Map<?, ?> map) {
        checked++;
        assertThatThrownBy(map::clear).isInstanceOf(UnsupportedOperationException.class);
        for (Object element : map.values())
          if (element instanceof List<?> list)
            assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
      } else if (value instanceof Set<?> set) {
        checked++;
        assertThatThrownBy(set::clear).isInstanceOf(UnsupportedOperationException.class);
      } else if (value instanceof List<?> list) {
        checked++;
        assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
      }
    }
    assertThat(checked).isGreaterThan(0);
  }

  private static Object sharedDirectory(OntologySourceSupport support) throws Exception {
    var build = java.util.Arrays.stream(OntologyEvidenceHydrator.class.getDeclaredMethods())
        .filter(method -> method.getName().equals("buildIndex")
            && java.util.Arrays.equals(method.getParameterTypes(), new Class<?>[] {OntologySourceSupport.class}))
        .findFirst();
    assertThat(build).as("one support-bound hydration directory can be reused within preparation").isPresent();
    var method = build.orElseThrow();
    method.setAccessible(true);
    return method.invoke(null, support);
  }

  private static OntologyEvidenceHydrator.Result hydrateWithDirectory(
      OntologyEvidenceHydrator hydrator, ObjectNode entry, OntologySourceSupport support, Object directory)
      throws Exception {
    var method = OntologyEvidenceHydrator.class.getDeclaredMethod(
        "hydrate", JsonNode.class, OntologySourceSupport.class, directory.getClass());
    method.setAccessible(true);
    try {
      return (OntologyEvidenceHydrator.Result) method.invoke(hydrator, entry, support, directory);
    } catch (java.lang.reflect.InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw failure;
    }
  }

  @Test
  void restoresExactQualifiedDeclarationAndPreservesConflict() {
    F f = new F(SNAPSHOT);
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "one",
                List.of("neutral.ReservationService#remaining()"),
                List.<String[]>of(
                    c("call-count", COUNT, "neutral.ReservationService#remaining()", "METHOD"),
                    c(
                        "call-limit",
                        "neutral.Limits.DEFAULT_LIMIT",
                        "neutral.ReservationService#remaining()",
                        "FIELD")),
                false));
    OntologyReadingPacket packet =
        new OntologyReadingProjector()
            .project(
                corpus.withSourceSupport(f.support(null)),
                new OntologyTaskManifest.SingletonTask("t03", "one", Set.of("METHOD:x")));
    ObjectNode input = packet.input();
    JsonNode call = find(input.path("calls"), "callRef", "C1");
    assertThat(call.path("resolution").asText()).isEqualTo("NAVIGATION_CONFLICT");
    assertThat(call.path("targets").size()).isZero();
    checkHydration(packet, COUNT_BODY, f.m(COUNT).sourceRange());
    checkHydration(packet, FIELD_BODY, f.field("neutral.Limits.DEFAULT_LIMIT").sourceRange());
    noUnrelated(input);
  }

  @Test
  void followsRegisteredDependenciesDeduplicatesCyclesAndDoesNotProveDispatch() {
    F f = new F(SNAPSHOT);
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "directed",
                List.of("neutral.ReservationService#remaining()"),
                List.<String[]>of(
                    c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD"),
                    c(
                        "limit",
                        "neutral.Limits.DEFAULT_LIMIT",
                        "neutral.ReservationService#remaining()",
                        "FIELD"),
                    c(
                        "alpha-1",
                        "neutral.ReservationService#alpha()",
                        "neutral.ReservationService#remaining()",
                        "METHOD"),
                    c(
                        "alpha-2",
                        "neutral.ReservationService#alpha()",
                        "neutral.ReservationService#remaining()",
                        "METHOD"),
                    c(
                        "beta",
                        "neutral.ReservationService#beta()",
                        "neutral.ReservationService#alpha()",
                        "METHOD"),
                    c(
                        "overload",
                        "neutral.InventoryMapper#find",
                        "neutral.ReservationService#remaining()",
                        "METHOD")),
                false));
    ObjectNode input =
        new OntologyReadingProjector()
            .project(
                corpus.withSourceSupport(f.support(null)),
                new OntologyTaskManifest.SingletonTask("directed", "directed", Set.of("METHOD:x")))
            .input();
    assertThat(bodies(input))
        .contains(
            COUNT_BODY,
            FIELD_BODY,
            "int alpha() { return beta(); }",
            "int beta() { return alpha(); }");
    assertThat(bodies(input).stream().filter(LONG_BODY::equals).count())
        .isEqualTo(bodies(input).stream().filter(STRING_BODY::equals).count());
    assertThat(input.toString()).doesNotContain("DISPATCH_PROVED");
    assertThat(input.path("technicalGaps").toString().toUpperCase())
        .containsAnyOf("CYCLE", "RECUR", "STOP", "LIMIT", "AMBIG", "OVERLOAD", "CANDIDATE");
    noUnrelated(input);
  }

  @Test
  void commentsStringsTextBlocksAndAliasesRemainExplicitGaps() {
    F f = new F(SNAPSHOT);
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "unsupported",
                List.of(
                    "neutral.ReservationService#mentions()",
                    "neutral.ReservationService#textBlock()",
                    "neutral.ReservationService#alias()"),
                List.<String[]>of(
                    c(
                        "comment",
                        "neutral.ReservationService#mentions()",
                        "neutral.ReservationService#mentions()",
                        "METHOD"),
                    c(
                        "textblock",
                        "neutral.ReservationService#textBlock()",
                        "neutral.ReservationService#textBlock()",
                        "METHOD"),
                    c(
                        "alias",
                        "neutral.ReservationService#alias()",
                        "neutral.ReservationService#alias()",
                        "METHOD")),
                false));
    ObjectNode input =
        new OntologyReadingProjector()
            .project(
                corpus.withSourceSupport(f.support(null)),
                new OntologyTaskManifest.SingletonTask(
                    "unsupported", "unsupported", Set.of("METHOD:x")))
            .input();
    assertThat(bodies(input)).doesNotContain(COUNT_BODY, JAVA);
    assertThat(input.path("technicalGaps").size()).isGreaterThan(0);
    noUnrelated(input);
  }

  @Test
  void rejectsWrongSnapshotBasisOrRangeWithoutWholeFileFallback() {
    F f = new F(SNAPSHOT);
    F other = new F(OTHER);
    assertThatThrownBy(() -> new OntologySourceSupport(other.basis, f.catalog, f.sources, null))
        .isInstanceOf(IllegalArgumentException.class);
    List<JavaDeclarationCatalog.MethodDeclarationView> methods =
        new ArrayList<>(f.catalog.methods());
    JavaDeclarationCatalog.MethodDeclarationView m = f.m(COUNT);
    methods.set(
        methods.indexOf(m),
        new JavaDeclarationCatalog.MethodDeclarationView(
            m.methodKey(),
            m.declaringType(),
            m.name(),
            m.kind(),
            m.modifiers(),
            m.parameters(),
            m.returnTypeText(),
            m.annotationKeys(),
            m.sourcePath(),
            new SourceRange(0, JAVA.length() + 1, 1, 100),
            m.hasBody()));
    JavaDeclarationCatalog invalid =
        new JavaDeclarationCatalog(
            f.catalog.snapshotId(),
            f.catalog.files(),
            f.catalog.types(),
            methods,
            f.catalog.annotations(),
            f.catalog.fields(),
            f.catalog.fileDiagnostics());
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "bad",
                List.of("neutral.ReservationService#remaining()"),
                List.<String[]>of(
                    c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")),
                false));
    try {
      ObjectNode input =
          new OntologyReadingProjector()
              .project(
                  corpus.withSourceSupport(
                      new OntologySourceSupport(f.basis, invalid, f.sources, null)),
                  new OntologyTaskManifest.SingletonTask("bad", "bad", Set.of("METHOD:x")))
              .input();
      assertThat(input.path("technicalGaps").size()).isGreaterThan(0);
      noUnrelated(input);
    } catch (RuntimeException rejected) {
      assertThat(rejected)
          .isInstanceOfAny(IllegalArgumentException.class, IndexOutOfBoundsException.class);
    }
  }

  @Test
  void sourceSupportIsImmutableAndPlannerFeaturesAreUnchanged() {
    F f = new F(SNAPSHOT);
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "same",
                List.of("neutral.ReservationService#remaining()"),
                List.<String[]>of(
                    c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")),
                false));
    Map<String, JsonNode> beforeEntries = corpus.entries();
    JsonNode beforeProvenance = corpus.provenance();
    OntologyProfile profile =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 1, 1, 10, 1_000_000, 1_000_000);
    OntologyTaskManifest beforePlan = OntologyTaskPlanner.plan(corpus, profile);
    OntologyEvidenceCorpus enriched = corpus.withSourceSupport(f.support(null));
    assertThat(corpus.sourceKey()).isEqualTo(OntologyEvidenceCorpus.sourceKeyFor(f.basis));
    assertThat(enriched.sourceKey()).isEqualTo(corpus.sourceKey());
    assertThat(corpus.entries()).isEqualTo(beforeEntries);
    assertThat(enriched.entries()).isEqualTo(beforeEntries);
    assertThat(corpus.provenance()).isEqualTo(beforeProvenance);
    assertThat(enriched.provenance()).isEqualTo(beforeProvenance);
    assertThat(OntologyTaskPlanner.plan(enriched, profile).canonicalJson())
        .isEqualTo(beforePlan.canonicalJson());
    ObjectNode original =
        new OntologyReadingProjector()
            .project(
                corpus, new OntologyTaskManifest.SingletonTask("same", "same", Set.of("METHOD:x")))
            .input();
    ObjectNode hydrated =
        new OntologyReadingProjector()
            .project(
                enriched,
                new OntologyTaskManifest.SingletonTask("same", "same", Set.of("METHOD:x")))
            .input();
    assertThat(bodies(original)).doesNotContain(COUNT_BODY);
    assertThat(bodies(hydrated)).contains(COUNT_BODY);
  }

  @Test
  void mapperReadKeepsExistingBindingStatementRootAndIncludeClosure() {
    F f = new F(SNAPSHOT);
    OntologyEvidenceCorpus corpus =
        f.corpus(
            f.entry(
                "mapper",
                List.of("neutral.ReservationService#remaining()"),
                List.<String[]>of(
                    c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")),
                true));
    OntologyReadingPacket packet =
        new OntologyReadingProjector()
            .project(
                corpus.withSourceSupport(f.support(f.persistence)),
                new OntologyTaskManifest.SingletonTask("mapper", "mapper", Set.of("METHOD:x")));
    ObjectNode input = packet.input();
    assertThat(bodies(input)).contains(COUNT_BODY).noneMatch(s -> s.contains(UNRELATED));
    assertThat(input.path("statements").toString()).contains("stmt-count");
    assertThat(input.path("uses").toString()).contains("PERSISTENCE_BINDING");
    assertThat(input.toString())
        .contains("neutral.InventoryMapper", "neutral.InventoryMapper.common", "COUNT(*)");
  }

  @Test
  void prepareUsesHydratesMapperAndSqlWhenOriginalEntryHasNoPersistence() {
    F f = new F(SNAPSHOT);
    ObjectNode original =
        f.entry(
            "hydrated-without-persistence",
            List.of("neutral.ReservationService#remaining()"),
            List.<String[]>of(
                c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")),
            false);
    OntologyEvidenceCorpus corpus = f.corpus(original);
    JsonNode before = corpus.entry("hydrated-without-persistence");

    OntologyUseMaterials materials =
        new OntologyReadingProjector()
            .prepareUses(corpus.withSourceSupport(f.support(f.persistence)));
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();

    assertThat(preparedBodies(input)).contains(COUNT_BODY);
    assertThat(preparedBodies(input))
        .contains(
            "<select id=\"count\"><include refid=\"neutral.InventoryMapper.common\"/></select>",
            "<sql id=\"common\">COUNT(*)</sql>");

    JsonNode recoveredAlias = aliasWithOriginal(sourceMap, COUNT);
    assertThat(recoveredAlias).isNotNull();
    assertThat(recoveredAlias.path("entryId").asText())
        .isEqualTo("hydrated-without-persistence");
    String recoveredUnitRef = recoveredAlias.path("alias").asText();
    JsonNode recoveredUnit = rowWithField(input.path("sourceUnits"), "unitRef", recoveredUnitRef);
    assertThat(recoveredUnit).isNotNull();
    assertThat(recoveredUnit.path("role").asText()).isEqualTo("BACKEND_IMPLEMENTATION");
    assertThat(recoveredUnit.path("technicalState").asText()).isEqualTo("CANDIDATE");

    boolean originalMethodInventory = false;
    for (JsonNode row : materials.organizationReceipt().path("originalInventory")) {
      if ("JAVA_METHOD".equals(row.path("category").asText())
          && COUNT.equals(row.path("originalIdentity").asText())) {
        originalMethodInventory = true;
      }
    }
    assertThat(originalMethodInventory).isFalse();
    assertThat(corpus.entry("hydrated-without-persistence")).isEqualTo(before);
    assertThat(corpus.entry("hydrated-without-persistence").has("persistence")).isFalse();
  }

  @Test
  void hydratesOnlyExactBodylessInterfaceBindingAndPreservesCandidateMaterial() {
    F f = new F(SNAPSHOT);
    ObjectNode entry =
        f.entry(
            "bodyless-mapper",
            List.of(INVOICE_TOTAL),
            List.<String[]>of(
                c("total", TOTAL_QUANTITY, INVOICE_TOTAL, "METHOD"),
                c("unbound", UNBOUND_QUANTITY, INVOICE_TOTAL, "METHOD"),
                c("constructor", CONSTRUCTOR, INVOICE_TOTAL, "CONSTRUCTOR")),
            false);

    OntologyEvidenceHydrator.Result hydrated =
        new OntologyEvidenceHydrator().hydrate(entry, f.support(f.persistence));
    ObjectNode hydratedEntry = hydrated.entry();
    JsonNode total = find(hydratedEntry.path("java").path("methods"), "methodKey", TOTAL_QUANTITY);
    assertThat(total.path("bodyPresent").asBoolean()).isFalse();
    assertThat(total.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
    assertThat(total.path("source").path("text").asText()).isEqualTo(TOTAL_QUANTITY_BODY);
    assertThat(hydratedEntry.path("java").path("methods").toString())
        .doesNotContain(UNBOUND_QUANTITY, UNBOUND_QUANTITY_BODY, CONSTRUCTOR, CONSTRUCTOR_BODY)
        .doesNotContain("CALL_PROVED", "DISPATCH_PROVED");

    JsonNode binding =
        find(hydratedEntry.path("persistence").path("bindings"), "methodKey", TOTAL_QUANTITY);
    assertThat(binding.path("javaInterfaceFqn").asText()).isEqualTo("neutral.InvoiceQuantityMapper");
    assertThat(binding.path("candidateNature").asText()).isEqualTo("CANDIDATE");
    assertThat(binding.path("statementRefs").get(0).path("statementRef").asText())
        .isEqualTo("stmt-total-quantity");
    JsonNode statement =
        find(
            hydratedEntry.path("persistence").path("statements"),
            "statementRef",
            "stmt-total-quantity");
    assertThat(statement.path("resourceRef").asText()).isEqualTo("mapper/invoice-quantity.xml");
    assertThat(statement.path("dependencyRefs").get(0).path("reference").asText())
        .isEqualTo("neutral.InvoiceQuantityMapper.quantity");
    JsonNode resource =
        find(
            hydratedEntry.path("persistence").path("resources"),
            "resourcePath",
            "mapper/invoice-quantity.xml");
    assertThat(resource.path("rawSource").asText()).isEqualTo(quantityXml());

    OntologyUseMaterials materials =
        new OntologyReadingProjector()
            .prepareUses(f.corpus(entry).withSourceSupport(f.support(f.persistence)));
    ObjectNode input = materials.input();
    assertThat(preparedBodies(input))
        .contains(
            TOTAL_QUANTITY_BODY,
            "<select id=\"totalQuantity\"><include refid=\"neutral.InvoiceQuantityMapper.quantity\"/></select>",
            "<sql id=\"quantity\">SUM(quantity)</sql>")
        .doesNotContain(UNBOUND_QUANTITY_BODY, CONSTRUCTOR_BODY);
    assertThat(materials.sourceMap().toString()).contains(TOTAL_QUANTITY, "stmt-total-quantity");
    assertThat(input.toString())
        .contains("neutral.InvoiceQuantityMapper.quantity", "SUM(quantity)")
        .doesNotContain(UNBOUND_QUANTITY, CONSTRUCTOR);
    JsonNode recoveredAlias = aliasWithOriginal(materials.sourceMap(), TOTAL_QUANTITY);
    assertThat(recoveredAlias).isNotNull();
    JsonNode recoveredUnit =
        rowWithField(input.path("sourceUnits"), "unitRef", recoveredAlias.path("alias").asText());
    assertThat(recoveredUnit).isNotNull();
    assertThat(recoveredUnit.path("role").asText()).isEqualTo("BACKEND_IMPLEMENTATION");
    assertThat(recoveredUnit.path("technicalState").asText()).isEqualTo("CANDIDATE");
  }

  @Test
  void bodylessMapperHydratesOnlySelectedXmlAndDeclaredDependencyClosure() {
    F f = new F(SNAPSHOT);
    ObjectNode entry = f.entry("xml-scope", List.of(TOTAL_QUANTITY), List.of(), false);
    ObjectNode selected = new OntologyEvidenceHydrator().hydrate(entry, f.support(f.persistence)).entry();
    assertThat(selected.path("persistence").path("resources").toString())
        .contains("mapper/invoice-quantity.xml").doesNotContain("mapper/inventory.xml");
    List<PersistenceMaterialIndex.Resource> resources = new ArrayList<>();
    for (PersistenceMaterialIndex.Resource resource : f.persistence.resources()) {
      resources.add(new PersistenceMaterialIndex.Resource(
          resource.resourcePath(), resource.namespace(), resource.rawSource(),
          List.of(resource.resourcePath().equals("mapper/invoice-quantity.xml")
              ? "mapper/inventory.xml" : "mapper/shared.xml")));
    }
    resources.add(new PersistenceMaterialIndex.Resource(
        "mapper/shared.xml", "neutral.Shared", "<mapper namespace=\"neutral.Shared\"/>", List.of()));
    PersistenceMaterialIndex index = new PersistenceMaterialIndex(
        f.persistence.header(), resources, f.persistence.statements(), f.persistence.bindings(),
        f.persistence.sqlAnalyses(), f.persistence.diagnostics());
    ObjectNode closure = new OntologyEvidenceHydrator().hydrate(entry, f.support(index)).entry();
    assertThat(closure.path("persistence").path("resources").size()).isEqualTo(3);
    assertThat(closure.path("persistence").path("resources").toString())
        .contains("mapper/invoice-quantity.xml", "mapper/inventory.xml", "mapper/shared.xml");
  }

  @Test
  void restoresSavedPersistenceBindingWhenBodylessDeclarationWasAlreadyProvided() {
    F f = new F(SNAPSHOT);
    ObjectNode entry = f.entry(
        "provided-mapper-declaration", List.of(TOTAL_QUANTITY), List.of(), false);
    ObjectNode hydrated = new OntologyEvidenceHydrator()
        .hydrate(entry, f.support(f.persistence)).entry();
    JsonNode binding = find(hydrated.path("persistence").path("bindings"),
        "methodKey", TOTAL_QUANTITY);
    assertThat(binding.path("statementRefs").get(0).path("statementRef").asText())
        .isEqualTo("stmt-total-quantity");
    assertThat(find(hydrated.path("java").path("methods"), "methodKey", TOTAL_QUANTITY)
        .path("bodyPresent").asBoolean()).isFalse();
  }

  @Test
  void skipsSupplementaryMethodWithoutCatalogOwnerAndKeepsOriginalHydration() {
    F f = new F(SNAPSHOT);
    ObjectNode entry =
        f.entry(
            "orphan-candidate",
            List.of("neutral.ReservationService#remaining()"),
            List.<String[]>of(
                c(
                    "alpha",
                    "neutral.ReservationService#alpha()",
                    "neutral.ReservationService#remaining()",
                    "METHOD")),
            false);
    JavaDeclarationCatalog.MethodDeclarationView original =
        f.m("neutral.ReservationService#alpha()");
    List<JavaDeclarationCatalog.MethodDeclarationView> methods = new ArrayList<>(f.catalog.methods());
    methods.add(
        new JavaDeclarationCatalog.MethodDeclarationView(
            "neutral.Orphan#alpha()",
            "neutral.Orphan",
            original.name(),
            original.kind(),
            original.modifiers(),
            original.parameters(),
            original.returnTypeText(),
            original.annotationKeys(),
            original.sourcePath(),
            original.sourceRange(),
            original.hasBody()));
    JavaDeclarationCatalog catalogWithOrphanCandidate =
        new JavaDeclarationCatalog(
            f.catalog.snapshotId(),
            f.catalog.files(),
            f.catalog.types(),
            methods,
            f.catalog.annotations(),
            f.catalog.fields(),
            f.catalog.fileDiagnostics());
    OntologySourceSupport support =
        new OntologySourceSupport(f.basis, catalogWithOrphanCandidate, f.sources, null);

    OntologyUseMaterials materials =
        new OntologyReadingProjector()
            .prepareUses(f.corpus(entry).withSourceSupport(support));

    assertThat(preparedBodies(materials.input())).contains("int alpha() { return beta(); }");
    assertThat(materials.input().toString())
        .doesNotContain("neutral.Orphan#alpha()", "neutral.Orphan");
    assertThat(materials.sourceMap().toString()).doesNotContain("neutral.Orphan#alpha()", "neutral.Orphan");
    assertThat(aliasWithOriginal(materials.sourceMap(), "neutral.ReservationService#alpha()")).isNotNull();
    assertThat(materials.input().path("links").toString()).doesNotContain("neutral.Orphan");
  }

  @Test
  void prepareUsesKeepsRepeatedNavigationDiagnosticsProgramSide() {
    F f = new F(SNAPSHOT);
    ObjectNode entry =
        f.entry(
            "unsupported-prepare",
            List.of(
                "neutral.ReservationService#mentions()",
                "neutral.ReservationService#textBlock()",
                "neutral.ReservationService#alias()"),
            List.<String[]>of(
                c(
                    "comment",
                    "neutral.ReservationService#mentions()",
                    "neutral.ReservationService#mentions()",
                    "METHOD"),
                c(
                    "textblock",
                    "neutral.ReservationService#textBlock()",
                    "neutral.ReservationService#textBlock()",
                    "METHOD"),
                c(
                    "alias",
                    "neutral.ReservationService#alias()",
                    "neutral.ReservationService#alias()",
                    "METHOD")),
            false);

    OntologyUseMaterials materials =
        new OntologyReadingProjector()
            .prepareUses(f.corpus(entry).withSourceSupport(f.support(null)));
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();
    ObjectNode sourceMap = materials.sourceMap();

    var mentions = f.m("neutral.ReservationService#mentions()");
    var textBlock = f.m("neutral.ReservationService#textBlock()");
    var alias = f.m("neutral.ReservationService#alias()");
    String mentionsBody =
        JAVA.substring(
            mentions.sourceRange().startOffsetUtf16(),
            mentions.sourceRange().startOffsetUtf16() + mentions.sourceRange().lengthUtf16());
    String textBlockBody =
        JAVA.substring(
            textBlock.sourceRange().startOffsetUtf16(),
            textBlock.sourceRange().startOffsetUtf16() + textBlock.sourceRange().lengthUtf16());
    String aliasBody =
        JAVA.substring(
            alias.sourceRange().startOffsetUtf16(),
            alias.sourceRange().startOffsetUtf16() + alias.sourceRange().lengthUtf16());
    assertThat(preparedBodies(input)).contains(mentionsBody, textBlockBody, aliasBody);
    noUnrelated(input);

    List<JsonNode> privateDiagnostics = new ArrayList<>();
    for (ObjectNode programSide : List.of(receipt, sourceMap)) {
      for (String field :
          List.of("hydratorDiagnostics", "hydrationDiagnostics", "navigationDiagnostics")) {
        JsonNode diagnostics = programSide.path(field);
        if (diagnostics.isArray()) diagnostics.forEach(privateDiagnostics::add);
      }
    }
    assertThat(privateDiagnostics).isNotEmpty();
    boolean foundTextBlockDiagnostic = false;
    for (JsonNode diagnostic : privateDiagnostics) {
      if (!"UNSUPPORTED_TEXT_BLOCK".equals(diagnostic.path("code").asText())) continue;
      foundTextBlockDiagnostic = true;
      String subject = diagnostic.path("subject").asText();
      if (subject.isBlank()) subject = diagnostic.path("subjectRef").asText();
      assertThat(subject).isNotBlank();
      assertThat(diagnostic.path("detail").asText())
          .isEqualTo("Text blocks are not navigated lexically.");
    }
    assertThat(foundTextBlockDiagnostic).isTrue();

    String modelTechnicalGaps = input.path("technicalGaps").toString();
    assertThat(modelTechnicalGaps)
        .doesNotContain(
            SHA,
            "call:" + SHA,
            "Saved navigation site was not a physical Java invocation.",
            "Text blocks are not navigated lexically.",
            "Local aliases, chains, and unknown receivers are not followed.",
            "No repository observation matched the physical call site.");

    boolean scopedPartialState = false;
    for (JsonNode gap : input.path("technicalGaps")) {
      String code = gap.path("code").asText().toUpperCase();
      if (!(code.contains("NAVIGATION") || code.contains("PARTIAL"))) continue;
      String subject = gap.path("subjectRef").asText();
      scopedPartialState |=
          gap.has("sourceUnitRef")
              || gap.has("sourceUnitRefs")
              || gap.has("useRef")
              || gap.has("useRefs")
              || subject.startsWith("S")
              || subject.startsWith("U");
    }
    for (JsonNode unit : input.path("sourceUnits")) {
      String technicalState = unit.path("technicalState").asText().toUpperCase();
      if (technicalState.contains("NAVIGATION") || technicalState.contains("PARTIAL")) {
        scopedPartialState = true;
        assertThat(unit.path("useRefs")).isNotEmpty();
      }
    }
    assertThat(scopedPartialState).isTrue();
  }

  @Test
  void doesNotMarkVerifiedPreparationReadyWhenRequiredXmlIncludeIsMissing() {
    F f = new F(SNAPSHOT);
    ObjectNode entry =
        f.entry(
            "missing-xml-include",
            List.of("neutral.ReservationService#remaining()"),
            List.<String[]>of(
                c("count", COUNT, "neutral.ReservationService#remaining()", "METHOD")),
            true);
    ObjectNode resource =
        (ObjectNode) entry.path("persistence").path("resources").get(0);
    resource.put(
        "rawSource",
        "<mapper namespace=\"neutral.InventoryMapper\"><select id=\"count\"><include refid=\"neutral.InventoryMapper.common\"/></select></mapper>");

    OntologyUseMaterials materials =
        new OntologyReadingProjector()
            .prepareUses(f.corpus(entry).withSourceSupport(f.support(null)));

    assertThat(materials.organizationReceipt().path("preparationState").asText())
        .isNotEqualTo("READY");
    assertThat(materials.input().path("technicalGaps").toString())
        .contains("MISSING_XML_DEPENDENCY");
  }

  @Test
  void hydratesPhysicalArgumentShapesAndKeepsCallLikeTextUnrecovered() {
    F f = new F(SNAPSHOT);
    Set<String> oneArgumentOverloads = Set.of(FIND_STRING, FIND_CHAR, FIND_INT);

    ObjectNode stringArgument =
        hydrateCall(f, "string-argument", STRING_ARGUMENT, "find", "call-string");
    assertThat(candidateMethodKeys(stringArgument))
        .isNotEmpty()
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);

    ObjectNode charArgument =
        hydrateCall(f, "char-argument", CHAR_ARGUMENT, "find", "call-char");
    assertThat(candidateMethodKeys(charArgument))
        .isNotEmpty()
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);

    ObjectNode parenthesizedArgument =
        hydrateCall(f, "parenthesized-argument", PARENTHESIZED_ARGUMENT, "find", "call-parens");
    assertThat(candidateMethodKeys(parenthesizedArgument))
        .isNotEmpty()
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);

    ObjectNode nestedArgument =
        hydrateCall(f, "nested-argument", NESTED_ARGUMENT, "find", "call-nested");
    assertThat(candidateMethodKeys(nestedArgument))
        .isNotEmpty()
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);

    ObjectNode zeroArgument = hydrateCall(f, "zero-argument", ZERO_ARGUMENT, "find", "call-zero");
    assertThat(candidateMethodKeys(zeroArgument)).containsExactly(FIND_ZERO);

    ObjectNode falseCallLike =
        hydrateCall(f, "false-call-like", FALSE_CALL_LIKE, "find", "call-false");
    assertThat(candidateMethodKeys(falseCallLike)).isEmpty();

    for (ObjectNode hydrated :
        List.of(stringArgument, charArgument, parenthesizedArgument, nestedArgument, zeroArgument)) {
      assertThat(hydrated.path("sourceKey").asText()).isEqualTo(f.key);
      assertThat(hydrated.path("java").path("methods").get(0).path("source").path("sourceSha256").asText())
          .isEqualTo(SHA);
      for (String key : candidateMethodKeys(hydrated)) {
        JsonNode candidate = find(hydrated.path("java").path("methods"), "methodKey", key);
        assertThat(candidate.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
        assertThat(candidate.path("source").path("path").asText()).isEqualTo(PATH);
        assertThat(candidate.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
      }
    }
  }

  @Test
  void hydratesMaskedTwoStringArgumentsAndIgnoresCommentOnlyCalls() {
    F f = new F(SNAPSHOT);

    ObjectNode twoStringArguments =
        hydrateCall(f, "two-string-arguments", TWO_STRING_ARGUMENTS, "find", "call-two-string");
    assertThat(candidateMethodKeys(twoStringArguments))
        .isNotEmpty()
        .containsExactly(FIND_TWO_STRINGS);

    ObjectNode commentOnlyArgument =
        hydrateCall(
            f,
            "comment-only-argument",
            COMMENT_ONLY_ARGUMENT,
            "find",
            "call-comment-argument");
    assertThat(candidateMethodKeys(commentOnlyArgument)).containsExactly(FIND_ZERO);

    ObjectNode commentOnlyCallLike =
        hydrateCall(
            f,
            "comment-only-call-like",
            COMMENT_ONLY_CALL_LIKE,
            "find",
            "call-comment-like");
    assertThat(candidateMethodKeys(commentOnlyCallLike)).isEmpty();

    for (ObjectNode hydrated : List.of(twoStringArguments, commentOnlyArgument)) {
      assertThat(hydrated.path("sourceKey").asText()).isEqualTo(f.key);
      for (String key : candidateMethodKeys(hydrated)) {
        JsonNode candidate = find(hydrated.path("java").path("methods"), "methodKey", key);
        assertThat(candidate.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
        assertThat(candidate.path("source").path("path").asText()).isEqualTo(PATH);
        assertThat(candidate.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
      }
    }
  }

  @Test
  void genericTypeCommaDoesNotCreateTwoArgumentFindCandidate() {
    F f = new F(SNAPSHOT);
    Set<String> oneArgumentOverloads = Set.of(FIND_STRING, FIND_CHAR, FIND_INT);
    String genericCallKey = "call-generic-type-comma";

    ObjectNode genericEntry =
        f.entry(
            "generic-type-argument",
            List.of(GENERIC_TYPE_ARGUMENT),
            List.<String[]>of(
                c(
                    genericCallKey,
                    HYDRATION_TYPE + "#find()",
                    GENERIC_TYPE_ARGUMENT,
                    "METHOD")),
            false);
    OntologyEvidenceHydrator.Result generic =
        new OntologyEvidenceHydrator().hydrate(genericEntry, f.support(null));
    assertThat(candidateMethodKeys(generic.entry())).isEmpty();
    assertThat(generic.gaps())
        .anySatisfy(
            gap -> {
              assertThat(gap.subject()).isEqualTo(genericCallKey);
              assertThat(gap.detail()).isNotBlank();
            });

    ObjectNode comparison =
        hydrateCall(
            f,
            "comparison-argument",
            COMPARISON_ARGUMENT,
            "find",
            "call-comparison-argument");
    assertThat(candidateMethodKeys(comparison))
        .isNotEmpty()
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);
  }

  @Test
  void savedPhysicalGenericCallFactRecoversDirectCandidateOverloads() {
    F f = new F(SNAPSHOT);
    String entryId = "generic-saved-direct";
    String callKey = "call-generic-type-comma";
    Set<String> oneArgumentOverloads = Set.of(FIND_STRING, FIND_CHAR, FIND_INT);
    ObjectNode entry = genericEntry(f, entryId, callKey);

    OntologySourceSupport base = f.support(null);
    List<EntryCodeContext.CallSite> facts = new ArrayList<>(List.of(genericCall(callKey)));
    Map<String, List<EntryCodeContext.CallSite>> savedCallFacts = new LinkedHashMap<>();
    savedCallFacts.put(entryId, facts);
    OntologySourceSupport support =
        withSavedCallFacts(base, savedCallFacts);
    facts.clear();
    savedCallFacts.clear();
    assertThat(support).isNotSameAs(base);

    OntologyEvidenceHydrator.Result result =
        new OntologyEvidenceHydrator().hydrate(entry, support);
    assertThat(candidateMethodKeys(result.entry(), "find"))
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);
    for (String methodKey : oneArgumentOverloads) {
      JsonNode candidate =
          find(result.entry().path("java").path("methods"), "methodKey", methodKey);
      assertThat(candidate.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
      assertThat(candidate.path("source").path("path").asText()).isEqualTo(PATH);
      assertThat(candidate.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
      assertThat(arrayTexts(candidate, "recoveredFromCallKeys")).containsExactly(callKey);
    }
    assertThat(result.gaps())
        .noneMatch(gap -> "UNRESOLVED_GENERIC_CONSTRUCTOR_ARITY".equals(gap.code()));
  }

  @Test
  void doesNotBorrowSavedPhysicalGenericCallFactAcrossEntryIds() {
    F f = new F(SNAPSHOT);
    String entryId = "generic-saved-wrong-owner";
    String callKey = "call-generic-wrong-owner";
    OntologyEvidenceHydrator.Result result =
        hydrateWithSavedFact(
            f,
            genericEntry(f, entryId, callKey),
            "another-entry",
            genericCall(callKey));

    assertThat(candidateMethodKeys(result.entry(), "find")).containsExactly();
    assertGenericUnsupportedGap(result, callKey);
  }

  @Test
  void rejectsSavedPhysicalGenericCallFactWithWrongSiteNavigationOrExpression() {
    F f = new F(SNAPSHOT);
    SourceRange site = span(GENERIC_CALL_EXPRESSION);
    SourceRange navigationSite = nestedSpan(GENERIC_CALL_EXPRESSION, "find");

    EntryCodeContext.CallSite wrongSite =
        genericCall(
            "call-generic-wrong-site",
            rangeAt(site.startOffsetUtf16() + 1, site.lengthUtf16()),
            navigationSite,
            GENERIC_CALL_EXPRESSION,
            List.of(new EntryCodeContext.ActualArgument(0, GENERIC_ARGUMENT_EXPRESSION)));
    EntryCodeContext.CallSite wrongNavigation =
        genericCall(
            "call-generic-wrong-navigation",
            site,
            rangeAt(site.startOffsetUtf16() + 1, "find".length()),
            GENERIC_CALL_EXPRESSION,
            List.of(new EntryCodeContext.ActualArgument(0, GENERIC_ARGUMENT_EXPRESSION)));
    EntryCodeContext.CallSite wrongExpression =
        genericCall(
            "call-generic-wrong-expression",
            site,
            navigationSite,
            "find()",
            List.of(new EntryCodeContext.ActualArgument(0, GENERIC_ARGUMENT_EXPRESSION)));

    for (EntryCodeContext.CallSite fact : List.of(wrongSite, wrongNavigation, wrongExpression)) {
      OntologyEvidenceHydrator.Result result =
          hydrateWithSavedFact(
              f, genericEntry(f, "generic-saved-wrong-physical", fact.callKey()),
              "generic-saved-wrong-physical", fact);
      assertThat(candidateMethodKeys(result.entry(), "find")).containsExactly();
      assertGenericUnsupportedGap(result, fact.callKey());
    }
  }

  @Test
  void emptySavedActualArgumentsDoNotProveGenericZeroArity() {
    F f = new F(SNAPSHOT);
    String entryId = "generic-saved-empty-arguments";
    String callKey = "call-generic-empty-arguments";
    EntryCodeContext.CallSite emptyArguments =
        genericCall(
            callKey,
            span(GENERIC_CALL_EXPRESSION),
            nestedSpan(GENERIC_CALL_EXPRESSION, "find"),
            GENERIC_CALL_EXPRESSION,
            List.of());

    OntologyEvidenceHydrator.Result result =
        hydrateWithSavedFact(f, genericEntry(f, entryId, callKey), entryId, emptyArguments);

    assertThat(candidateMethodKeys(result.entry(), "find")).containsExactly();
    assertGenericUnsupportedGap(result, callKey);
  }

  @Test
  void savedPhysicalGenericCallFactRecoversRecursiveCandidateOverloads() {
    F f = new F(SNAPSHOT);
    String entryId = "generic-saved-recursive";
    String wrapperCallKey = "call-generic-wrapper";
    String savedCallKey = "saved-call-generic-recursive";
    Set<String> oneArgumentOverloads = Set.of(FIND_STRING, FIND_CHAR, FIND_INT);
    ObjectNode entry =
        f.entry(
            entryId,
            List.of(GENERIC_WRAPPER),
            List.<String[]>of(
                c(
                    wrapperCallKey,
                    HYDRATION_TYPE + "#genericTypeArgument()",
                    GENERIC_WRAPPER,
                    "METHOD")),
            false);

    OntologyEvidenceHydrator.Result result =
        hydrateWithSavedFact(f, entry, entryId, genericCall(savedCallKey));

    assertThat(candidateMethodKeys(result.entry(), "find"))
        .containsExactlyInAnyOrderElementsOf(oneArgumentOverloads);
    assertThat(candidateMethodKeys(result.entry())).contains(GENERIC_TYPE_ARGUMENT);
    for (String methodKey : oneArgumentOverloads) {
      JsonNode candidate =
          find(result.entry().path("java").path("methods"), "methodKey", methodKey);
      assertThat(candidate.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
      assertThat(candidate.path("source").path("path").asText()).isEqualTo(PATH);
      assertThat(candidate.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
      assertThat(arrayTexts(candidate, "recoveredFromCallKeys"))
          .containsExactly(savedCallKey);
    }
  }

  @Test
  void recursiveHydrationDoesNotBorrowSavedGenericCallFactAcrossEntryIds() {
    F f = new F(SNAPSHOT);
    String entryId = "generic-saved-recursive-wrong-owner";
    String wrapperCallKey = "call-generic-wrapper-wrong-owner";
    String savedCallKey = "saved-call-generic-recursive-wrong-owner";
    ObjectNode entry =
        f.entry(
            entryId,
            List.of(GENERIC_WRAPPER),
            List.<String[]>of(
                c(
                    wrapperCallKey,
                    HYDRATION_TYPE + "#genericTypeArgument()",
                    GENERIC_WRAPPER,
                    "METHOD")),
            false);

    OntologyEvidenceHydrator.Result result =
        hydrateWithSavedFact(f, entry, "another-recursive-entry", genericCall(savedCallKey));

    assertThat(candidateMethodKeys(result.entry(), "find")).containsExactly();
    assertGenericUnsupportedGap(result, GENERIC_TYPE_ARGUMENT);
  }

  @Test
  void matchesVarargsFromCatalogFlagForDirectAndRecursiveCandidates() {
    F f = new F(SNAPSHOT);

    ObjectNode zeroTail =
        hydrateCall(f, "varargs-zero-tail", VARARGS_ZERO_TAIL, "pack", "call-varargs-zero");
    assertThat(candidateMethodKeys(zeroTail)).containsExactly(PACK_VARARGS);

    ObjectNode expandedTail =
        hydrateCall(
            f, "varargs-expanded-tail", VARARGS_EXPANDED_TAIL, "pack", "call-varargs-expanded");
    assertThat(candidateMethodKeys(expandedTail)).containsExactly(PACK_VARARGS);

    ObjectNode arrayArgument =
        hydrateCall(
            f, "varargs-array-argument", VARARGS_ARRAY_ARGUMENT, "pack", "call-varargs-array");
    assertThat(candidateMethodKeys(arrayArgument)).containsExactly(PACK_VARARGS);

    ObjectNode insufficient =
        hydrateCall(
            f, "varargs-insufficient", VARARGS_INSUFFICIENT, "pack", "call-varargs-insufficient");
    assertThat(candidateMethodKeys(insufficient)).isEmpty();

    ObjectNode recursive =
        hydrateCall(
            f,
            "varargs-recursive",
            VARARGS_RECURSIVE_CALLER,
            "varargWrapper",
            "call-varargs-recursive");
    assertThat(candidateMethodKeys(recursive))
        .containsExactlyInAnyOrder(VARARGS_WRAPPER, PACK_VARARGS);
    JsonNode pack = find(recursive.path("java").path("methods"), "methodKey", PACK_VARARGS);
    assertThat(pack.path("parameters").get(1).path("varArgs").asBoolean()).isTrue();
    assertThat(pack.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
    assertThat(pack.path("source").path("path").asText()).isEqualTo(PATH);
    assertThat(pack.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
    assertThat(recursive.path("sourceKey").asText()).isEqualTo(f.key);
  }

  @Test
  void mergesRecoveryOriginsByValueInStableFirstSeenOrder() {
    F f = new F(SNAPSHOT);
    ObjectNode entry =
        f.entry(
            "merge-origins",
            List.of(RESTORE_SOURCE_A, RESTORE_SOURCE_B),
            List.<String[]>of(
                c("source-a-first", RESTORE_TARGET, RESTORE_SOURCE_A, "METHOD"),
                c("source-a-repeat", RESTORE_TARGET, RESTORE_SOURCE_A, "METHOD"),
                c("source-b", RESTORE_TARGET, RESTORE_SOURCE_B, "METHOD")),
            false);

    ObjectNode hydrated = new OntologyEvidenceHydrator().hydrate(entry, f.support(null)).entry();
    JsonNode restored = find(hydrated.path("java").path("methods"), "methodKey", RESTORE_TARGET);

    assertThat(candidateMethodKeys(hydrated)).containsExactly(RESTORE_TARGET);
    assertThat(arrayTexts(restored, "recoveredFromMethodKeys"))
        .containsExactly(RESTORE_SOURCE_A, RESTORE_SOURCE_B);
    assertThat(arrayTexts(restored, "recoveredFromCallKeys"))
        .containsExactly("source-a-first", "source-a-repeat", "source-b");
    assertThat(restored.path("recoveryAssociation").asText()).isEqualTo("CANDIDATE");
    assertThat(restored.path("source").path("path").asText()).isEqualTo(PATH);
    assertThat(restored.path("source").path("sourceSha256").asText()).isEqualTo(SHA);
    assertThat(hydrated.path("sourceKey").asText()).isEqualTo(f.key);
  }

  private static ObjectNode hydrateCall(
      F f, String entryId, String caller, String selector, String callKey) {
    ObjectNode entry =
        f.entry(
            entryId,
            List.of(caller),
            List.<String[]>of(c(callKey, HYDRATION_TYPE + "#" + selector + "()", caller, "METHOD")),
            false);
    return new OntologyEvidenceHydrator().hydrate(entry, f.support(null)).entry();
  }

  private static ObjectNode genericEntry(F f, String entryId, String callKey) {
    return f.entry(
        entryId,
        List.of(GENERIC_TYPE_ARGUMENT),
        List.<String[]>of(
            c(callKey, HYDRATION_TYPE + "#find()", GENERIC_TYPE_ARGUMENT, "METHOD")),
        false);
  }

  private static OntologyEvidenceHydrator.Result hydrateWithSavedFact(
      F f, ObjectNode entry, String ownerEntryId, EntryCodeContext.CallSite fact) {
    return new OntologyEvidenceHydrator()
        .hydrate(
            entry,
            withSavedCallFacts(
                f.support(null), Map.of(ownerEntryId, List.of(fact))));
  }

  private static EntryCodeContext.CallSite genericCall(String callKey) {
    return genericCall(
        callKey,
        span(GENERIC_CALL_EXPRESSION),
        nestedSpan(GENERIC_CALL_EXPRESSION, "find"),
        GENERIC_CALL_EXPRESSION,
        List.of(new EntryCodeContext.ActualArgument(0, GENERIC_ARGUMENT_EXPRESSION)));
  }

  private static EntryCodeContext.CallSite genericCall(
      String callKey,
      SourceRange site,
      SourceRange navigationSite,
      String expression,
      List<EntryCodeContext.ActualArgument> actualArguments) {
    return new EntryCodeContext.CallSite(
        callKey,
        GENERIC_TYPE_ARGUMENT,
        "METHOD",
        site,
        navigationSite,
        expression,
        null,
        actualArguments,
        List.of(),
        false,
        List.of(),
        "NAVIGATION_CONFLICT",
        "Saved navigation association remains unconfirmed");
  }

  private static OntologySourceSupport withSavedCallFacts(
      OntologySourceSupport support,
      Map<String, List<EntryCodeContext.CallSite>> savedCallFacts) {
    try {
      java.lang.reflect.Method method =
          OntologySourceSupport.class.getMethod("withSavedCallFacts", Map.class);
      Object result = method.invoke(support, savedCallFacts);
      if (!(result instanceof OntologySourceSupport enriched)) {
        throw new AssertionError(
            "API absence RED: withSavedCallFacts(Map) did not return OntologySourceSupport");
      }
      return enriched;
    } catch (NoSuchMethodException absent) {
      throw new AssertionError(
          "API absence RED: OntologySourceSupport.withSavedCallFacts(Map) is absent", absent);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(
          "OntologySourceSupport.withSavedCallFacts(Map) invocation failed", failure);
    }
  }

  private static Set<String> candidateMethodKeys(ObjectNode entry) {
    Set<String> keys = new java.util.LinkedHashSet<>();
    for (JsonNode method : entry.path("java").path("methods")) {
      if ("METHOD".equals(method.path("kind").asText())
          && "CANDIDATE".equals(method.path("recoveryAssociation").asText())) {
        keys.add(method.path("methodKey").asText());
      }
    }
    return keys;
  }

  private static Set<String> candidateMethodKeys(ObjectNode entry, String methodName) {
    Set<String> keys = new java.util.LinkedHashSet<>();
    for (JsonNode method : entry.path("java").path("methods")) {
      if ("METHOD".equals(method.path("kind").asText())
          && "CANDIDATE".equals(method.path("recoveryAssociation").asText())
          && methodName.equals(method.path("name").asText())) {
        keys.add(method.path("methodKey").asText());
      }
    }
    return keys;
  }

  private static void assertGenericUnsupportedGap(
      OntologyEvidenceHydrator.Result result, String subject) {
    assertThat(result.gaps())
        .anySatisfy(
            gap -> {
              assertThat(gap.code()).isEqualTo("UNRESOLVED_GENERIC_CONSTRUCTOR_ARITY");
              assertThat(gap.subject()).isEqualTo(subject);
            });
  }

  private static List<String> arrayTexts(JsonNode node, String field) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : node.path(field)) values.add(value.asText());
    return values;
  }

  private static String[] c(String key, String display, String caller, String kind) {
    return new String[] {key, display, caller, kind};
  }

  private static ObjectNode o() {
    return JsonNodeFactory.instance.objectNode();
  }

  private static JsonNode find(JsonNode a, String field, String value) {
    for (JsonNode n : a) if (value.equals(n.path(field).asText())) return n;
    throw new AssertionError(value);
  }

  private static List<String> bodies(ObjectNode in) {
    List<String> r = new ArrayList<>();
    for (JsonNode n : in.path("bodies")) r.add(n.path("exactText").asText());
    return r;
  }

  private static List<String> preparedBodies(ObjectNode in) {
    List<String> result = new ArrayList<>();
    for (JsonNode n : in.path("bodyStore")) result.add(n.path("text").asText());
    return result;
  }

  private static String body(ObjectNode in, String ref) {
    for (JsonNode n : in.path("bodies"))
      if (ref.equals(n.path("bodyRef").asText())) return n.path("exactText").asText();
    throw new AssertionError(ref);
  }

  private static JsonNode rowWithField(JsonNode rows, String field, String value) {
    for (JsonNode row : rows) if (value.equals(row.path(field).asText())) return row;
    return null;
  }

  private static JsonNode aliasWithOriginal(ObjectNode sourceMap, String original) {
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (original.equals(alias.path("original").asText())) return alias;
    }
    return null;
  }

  private static void noUnrelated(ObjectNode in) {
    assertThat(bodies(in)).noneMatch(s -> s.contains(UNRELATED)).doesNotContain(JAVA);
  }

  private static SourceRange span(String text) {
    int s = JAVA.indexOf(text);
    if (s < 0) throw new AssertionError(text);
    int sl = 1;
    for (int i = 0; i < s; i++) if (JAVA.charAt(i) == '\n') sl++;
    int el = sl;
    for (int i = s; i < s + text.length(); i++) if (JAVA.charAt(i) == '\n') el++;
    return new SourceRange(s, text.length(), sl, el);
  }

  private static SourceRange nestedSpan(String outer, String inner) {
    int outerStart = JAVA.indexOf(outer);
    int relative = outer.indexOf(inner);
    if (outerStart < 0 || relative < 0) throw new AssertionError(outer + " / " + inner);
    return rangeAt(outerStart + relative, inner.length());
  }

  private static SourceRange rangeAt(int start, int length) {
    if (start < 0 || length < 0 || start > JAVA.length() - length) {
      throw new AssertionError("invalid fixture range: " + start + ", " + length);
    }
    int startLine = 1;
    for (int i = 0; i < start; i++) if (JAVA.charAt(i) == '\n') startLine++;
    int endLine = startLine;
    for (int i = start; i < start + length; i++) if (JAVA.charAt(i) == '\n') endLine++;
    return new SourceRange(start, length, startLine, endLine);
  }

  private static SourceRange between(String start, String end) {
    int s = JAVA.indexOf(start), e = JAVA.indexOf(end, s);
    return span(JAVA.substring(s, e + end.length()));
  }

  private static String sha(byte[] b) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
    } catch (Exception e) {
      throw new AssertionError(e);
    }
  }

  private static void checkHydration(
      OntologyReadingPacket packet, String expected, SourceRange range) {
    ObjectNode in = packet.input();
    assertThat(bodies(in)).contains(expected);
    boolean found = false;
    for (JsonNode r : in.path("hydrationReceipt")) {
      String mr = r.path("materialRef").asText();
      if (!mr.isBlank() && expected.equals(material(in, mr))) {
        found = true;
        assertThat(r.path("bodyRef").asText()).isEqualTo(materialBodyRef(in, mr));
      }
    }
    assertThat(found).isTrue();
    assertThat(packet.sourceMap().toString())
        .contains(
            PATH,
            Integer.toString(range.startOffsetUtf16()),
            Integer.toString(range.lengthUtf16()));
  }

  private static String material(ObjectNode in, String ref) {
    for (JsonNode m : in.path("materials"))
      if (ref.equals(m.path("materialRef").asText())) return body(in, m.path("bodyRef").asText());
    throw new AssertionError(ref);
  }

  private static String materialBodyRef(ObjectNode in, String ref) {
    for (JsonNode m : in.path("materials"))
      if (ref.equals(m.path("materialRef").asText())) return m.path("bodyRef").asText();
    throw new AssertionError(ref);
  }

  private static JavaDeclarationCatalog.MethodDeclarationView method(
      String key,
      String type,
      String name,
      SourceRange range,
      List<JavaDeclarationCatalog.ParameterView> p) {
    return new JavaDeclarationCatalog.MethodDeclarationView(
        key, type, name, "METHOD", List.of(), p, "int", List.of(), PATH, range, true);
  }

  private static JavaDeclarationCatalog.MethodDeclarationView bodylessMethod(
      String key,
      String type,
      String name,
      SourceRange range,
      List<JavaDeclarationCatalog.ParameterView> p) {
    return new JavaDeclarationCatalog.MethodDeclarationView(
        key, type, name, "METHOD", List.of(), p, "int", List.of(), PATH, range, false);
  }

  private static JavaDeclarationCatalog.ParameterView param(int n, String name, String type) {
    return new JavaDeclarationCatalog.ParameterView(n, name, type, false, List.of());
  }

  private static JavaDeclarationCatalog.ParameterView varargParam(
      int n, String name, String type) {
    return new JavaDeclarationCatalog.ParameterView(n, name, type, true, List.of());
  }

  private static JavaDeclarationCatalog catalog(String snapshot) {
    String r = "neutral.ReservationService",
        m = "neutral.InventoryMapper",
        q = "neutral.InvoiceQuantityMapper";
    List<JavaDeclarationCatalog.MethodDeclarationView> methods =
        List.of(
            new JavaDeclarationCatalog.MethodDeclarationView(
                CONSTRUCTOR,
                r,
                "ReservationService",
                "CONSTRUCTOR",
                List.of(),
                List.of(),
                r,
                List.of(),
                PATH,
                span(CONSTRUCTOR_BODY),
                true),
            method(r + "#invoiceTotal()", r, "invoiceTotal", span(INVOICE_TOTAL_BODY), List.of()),
            method(
                r + "#remaining()",
                r,
                "remaining",
                span(
                    "int remaining() { return inventoryMapper.count() + Limits.DEFAULT_LIMIT + alpha() + inventoryMapper.find(1L); }"),
                List.of()),
            method(COUNT, m, "count", span(COUNT_BODY), List.of()),
            method(m + "#find(long)", m, "find", span(LONG_BODY), List.of(param(0, "id", "long"))),
            method(
                m + "#find(String)",
                m,
                "find",
                span(STRING_BODY),
                List.of(param(0, "key", "String"))),
            bodylessMethod(TOTAL_QUANTITY, q, "totalQuantity", span(TOTAL_QUANTITY_BODY), List.of()),
            bodylessMethod(UNBOUND_QUANTITY, q, "unboundQuantity", span(UNBOUND_QUANTITY_BODY), List.of()),
            method(r + "#alpha()", r, "alpha", span("int alpha() { return beta(); }"), List.of()),
            method(r + "#beta()", r, "beta", span("int beta() { return alpha(); }"), List.of()),
            method(
                r + "#mentions()", r, "mentions", between("int mentions() {", "\n  }"), List.of()),
            method(
                r + "#textBlock()",
                r,
                "textBlock",
                between("int textBlock() {", "\n  }"),
                List.of()),
            method(
                r + "#alias()",
                r,
                "alias",
                span(
                    "int alias() { InventoryMapper mapper = inventoryMapper; return mapper.count(); }"),
                List.of()),
            method(STRING_ARGUMENT, HYDRATION_TYPE, "stringArgument", span(STRING_ARGUMENT_BODY), List.of()),
            method(CHAR_ARGUMENT, HYDRATION_TYPE, "charArgument", span(CHAR_ARGUMENT_BODY), List.of()),
            method(
                PARENTHESIZED_ARGUMENT,
                HYDRATION_TYPE,
                "parenthesizedArgument",
                span(PARENTHESIZED_ARGUMENT_BODY),
                List.of()),
            method(NESTED_ARGUMENT, HYDRATION_TYPE, "nestedArgument", span(NESTED_ARGUMENT_BODY), List.of()),
            method(
                HYDRATION_TYPE + "#wrapper(String)",
                HYDRATION_TYPE,
                "wrapper",
                span("int wrapper(String value) { return value.length(); }"),
                List.of(param(0, "value", "String"))),
            method(ZERO_ARGUMENT, HYDRATION_TYPE, "zeroArgument", span(ZERO_ARGUMENT_BODY), List.of()),
            method(
                FALSE_CALL_LIKE,
                HYDRATION_TYPE,
                "falseCallLike",
                span(FALSE_CALL_LIKE_BODY),
                List.of()),
            method(
                VARARGS_ZERO_TAIL,
                HYDRATION_TYPE,
                "varargZeroTail",
                span(VARARGS_ZERO_TAIL_BODY),
                List.of()),
            method(
                VARARGS_EXPANDED_TAIL,
                HYDRATION_TYPE,
                "varargExpandedTail",
                span(VARARGS_EXPANDED_TAIL_BODY),
                List.of()),
            method(
                VARARGS_ARRAY_ARGUMENT,
                HYDRATION_TYPE,
                "varargArrayArgument",
                span(VARARGS_ARRAY_ARGUMENT_BODY),
                List.of()),
            method(
                VARARGS_INSUFFICIENT,
                HYDRATION_TYPE,
                "varargInsufficient",
                span(VARARGS_INSUFFICIENT_BODY),
                List.of()),
            method(
                VARARGS_RECURSIVE_CALLER,
                HYDRATION_TYPE,
                "varargRecursiveCaller",
                span(VARARGS_RECURSIVE_CALLER_BODY),
                List.of()),
            method(
                VARARGS_WRAPPER,
                HYDRATION_TYPE,
                "varargWrapper",
                span(VARARGS_WRAPPER_BODY),
                List.of()),
            method(
                TWO_STRING_ARGUMENTS,
                HYDRATION_TYPE,
                "twoStringArguments",
                span(TWO_STRING_ARGUMENTS_BODY),
                List.of()),
            method(
                GENERIC_WRAPPER,
                HYDRATION_TYPE,
                "genericWrapper",
                span(GENERIC_WRAPPER_BODY),
                List.of()),
            method(
                GENERIC_TYPE_ARGUMENT,
                HYDRATION_TYPE,
                "genericTypeArgument",
                span(GENERIC_TYPE_ARGUMENT_BODY),
                List.of()),
            method(
                COMPARISON_ARGUMENT,
                HYDRATION_TYPE,
                "comparisonArgument",
                span(COMPARISON_ARGUMENT_BODY),
                List.of()),
            method(
                COMMENT_ONLY_ARGUMENT,
                HYDRATION_TYPE,
                "commentOnlyArgument",
                span(COMMENT_ONLY_ARGUMENT_BODY),
                List.of()),
            method(
                COMMENT_ONLY_CALL_LIKE,
                HYDRATION_TYPE,
                "commentOnlyCallLike",
                span(COMMENT_ONLY_CALL_LIKE_BODY),
                List.of()),
            method(FIND_ZERO, HYDRATION_TYPE, "find", span(FIND_ZERO_BODY), List.of()),
            method(
                FIND_STRING,
                HYDRATION_TYPE,
                "find",
                span(FIND_STRING_BODY),
                List.of(param(0, "value", "String"))),
            method(
                FIND_CHAR,
                HYDRATION_TYPE,
                "find",
                span(FIND_CHAR_BODY),
                List.of(param(0, "value", "char"))),
            method(
                FIND_INT,
                HYDRATION_TYPE,
                "find",
                span(FIND_INT_BODY),
                List.of(param(0, "value", "int"))),
            method(
                FIND_TWO_STRINGS,
                HYDRATION_TYPE,
                "find",
                span(FIND_TWO_STRINGS_BODY),
                List.of(param(0, "left", "String"), param(1, "right", "String"))),
            method(
                PACK_VARARGS,
                HYDRATION_TYPE,
                "pack",
                span(PACK_VARARGS_BODY),
                List.of(param(0, "prefix", "String"), varargParam(1, "values", "int[]"))),
            method(
                RESTORE_SOURCE_A,
                HYDRATION_TYPE,
                "restoreSourceA",
                span(RESTORE_SOURCE_A_BODY),
                List.of()),
            method(
                RESTORE_SOURCE_B,
                HYDRATION_TYPE,
                "restoreSourceB",
                span(RESTORE_SOURCE_B_BODY),
                List.of()),
            method(
                RESTORE_TARGET,
                HYDRATION_TYPE,
                "restore",
                span(RESTORE_TARGET_BODY),
                List.of()));
    List<JavaDeclarationCatalog.FieldDeclarationView> fields =
        new ArrayList<>(
            List.of(
            new JavaDeclarationCatalog.FieldDeclarationView(
                "neutral.ReservationService.inventoryMapper",
                "inventoryMapper",
                "InventoryMapper",
                List.of(),
                null,
                PATH,
                span("private final InventoryMapper inventoryMapper;")),
            new JavaDeclarationCatalog.FieldDeclarationView(
                "neutral.Limits.DEFAULT_LIMIT",
                "DEFAULT_LIMIT",
                "int",
                List.of(),
                "7",
                PATH,
                span(FIELD_BODY))));
    fields.add(
        new JavaDeclarationCatalog.FieldDeclarationView(
            "neutral.ReservationService.invoiceQuantityMapper",
            "invoiceQuantityMapper",
            "InvoiceQuantityMapper",
            List.of(),
            null,
            PATH,
            span("private final InvoiceQuantityMapper invoiceQuantityMapper;")));
    JavaDeclarationCatalog.TypeDeclaration limits =
        new JavaDeclarationCatalog.TypeDeclaration(
            PATH,
            between("final class Limits {", "\n}"),
            "neutral.Limits",
            "CLASS",
            List.of(),
            List.of("neutral.Limits.DEFAULT_LIMIT"),
            List.of(),
            List.of());
    JavaDeclarationCatalog.TypeDeclaration mapper =
        new JavaDeclarationCatalog.TypeDeclaration(
            PATH,
            between("interface InventoryMapper {", "\n}"),
            m,
            "INTERFACE",
            List.of(),
            List.of(),
            List.of(COUNT, m + "#find(long)", m + "#find(String)"),
            List.of());
    JavaDeclarationCatalog.TypeDeclaration quantityMapper =
        new JavaDeclarationCatalog.TypeDeclaration(
            PATH,
            between("interface InvoiceQuantityMapper {", "\n}"),
            q,
            "INTERFACE",
            List.of(),
            List.of(),
            List.of(TOTAL_QUANTITY, UNBOUND_QUANTITY),
            List.of());
    JavaDeclarationCatalog.TypeDeclaration service =
        new JavaDeclarationCatalog.TypeDeclaration(
            PATH,
            between("final class ReservationService {", "\n}"),
            r,
            "CLASS",
            List.of(),
            List.of(
                "neutral.ReservationService.inventoryMapper",
                "neutral.ReservationService.invoiceQuantityMapper"),
            List.of(
                CONSTRUCTOR,
                INVOICE_TOTAL,
                r + "#remaining()",
                r + "#alpha()",
                r + "#beta()",
                r + "#mentions()",
                r + "#textBlock()",
                r + "#alias()"),
            List.of());
    JavaDeclarationCatalog.TypeDeclaration hydrationCallSite =
        new JavaDeclarationCatalog.TypeDeclaration(
            PATH,
            between("final class HydrationCallSite {", "\n}"),
            HYDRATION_TYPE,
            "CLASS",
            List.of(),
            List.of(),
            List.of(
                STRING_ARGUMENT,
                CHAR_ARGUMENT,
                PARENTHESIZED_ARGUMENT,
                NESTED_ARGUMENT,
                HYDRATION_TYPE + "#wrapper(String)",
                ZERO_ARGUMENT,
                FALSE_CALL_LIKE,
                VARARGS_ZERO_TAIL,
                VARARGS_EXPANDED_TAIL,
                VARARGS_ARRAY_ARGUMENT,
                VARARGS_INSUFFICIENT,
                VARARGS_RECURSIVE_CALLER,
                VARARGS_WRAPPER,
                TWO_STRING_ARGUMENTS,
                GENERIC_WRAPPER,
                GENERIC_TYPE_ARGUMENT,
                COMPARISON_ARGUMENT,
                COMMENT_ONLY_ARGUMENT,
                COMMENT_ONLY_CALL_LIKE,
                FIND_ZERO,
                FIND_STRING,
                FIND_CHAR,
                FIND_INT,
                FIND_TWO_STRINGS,
                PACK_VARARGS,
                RESTORE_SOURCE_A,
                RESTORE_SOURCE_B,
                RESTORE_TARGET),
            List.of());
    return new JavaDeclarationCatalog(
        snapshot,
        List.of(PATH),
        List.of(limits, mapper, quantityMapper, service, hydrationCallSite),
        methods,
        List.of(),
        fields,
        Map.of());
  }

  private static org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference policies() {
    return new org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference(
        ArtifactId.parse("artifact-policy-registry:" + "a".repeat(64)),
        Sha256Digest.parse("b".repeat(64)));
  }

  private static ArtifactControls controls() {
    return new ArtifactControls(
        Sha256Digest.parse("1".repeat(64)),
        Sha256Digest.parse("2".repeat(64)),
        Sha256Digest.parse("3".repeat(64)),
        null,
        policies());
  }

  private static SelectedSourceBasis basis(String snapshot) {
    ArtifactId id = ArtifactId.parse(snapshot);
    PreparedSourceReference prepared =
        new PreparedSourceReference(
            id,
            publication(org.sourceanalysis.app.artifact.AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
            ref("schema-bundle:" + "3".repeat(64), "3".repeat(64)),
            policies());
    return new SelectedSourceBasis(
        SelectedSourceBasis.Kind.PREPARED_V1,
        prepared,
        null,
        id,
        Sha256Digest.parse("4".repeat(64)));
  }

  private static VerifiedSourceTextSet sources(String snapshot) {
    byte[] bytes = JAVA.getBytes(StandardCharsets.UTF_8);
    var doc =
        new VerifiedSourceTextDocument(
            ArtifactId.parse("source-file:" + SHA),
            PATH,
            "100644",
            "text/x-java-source",
            bytes.length,
            Sha256Digest.parse(SHA),
            ImmutableBytes.copyOf(bytes));
    return new VerifiedSourceTextSet(
        snapshot,
        "COMPLETE_CAPTURE",
        true,
        ref("capability-profile:" + "5".repeat(64), "2".repeat(64)),
        ref("source-inventory:" + "6".repeat(64), "6".repeat(64)),
        ref(snapshot, "7".repeat(64)),
        controls(),
        List.of(doc));
  }

  private static ArtifactReference ref(String id, String sha) {
    return new ArtifactReference(ArtifactId.parse(id), Sha256Digest.parse(sha));
  }

  private static AnalysisStepPublicationReference publication(
      org.sourceanalysis.app.artifact.AnalysisStepKey step) {
    var address =
        new org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress(
            org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "8".repeat(64)),
            step);
    return new AnalysisStepPublicationReference(
        address,
        org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot.parse(
            "analysis-step-root:" + "9".repeat(64)),
        org.sourceanalysis.app.artifact.AnalysisStepReceiptId.parse(
            "analysis-step-receipt:" + "a".repeat(64)),
        Sha256Digest.parse("b".repeat(64)));
  }

  private static PersistenceMaterialIndex persistence(String snapshot) {
    PersistenceMaterialIndex.XmlNode include =
        new PersistenceMaterialIndex.XmlNode(
            PersistenceMaterialIndex.XmlNodeKind.ELEMENT,
            "include",
            Map.of("refid", "neutral.InventoryMapper.common"),
            null,
            List.of());
    PersistenceMaterialIndex.XmlNode root =
        new PersistenceMaterialIndex.XmlNode(
            PersistenceMaterialIndex.XmlNodeKind.ELEMENT,
            "select",
            Map.of("id", "count"),
            null,
            List.of(include));
    PersistenceMaterialIndex.Statement s =
        new PersistenceMaterialIndex.Statement(
            "stmt-count",
            "mapper/inventory.xml",
            "neutral.InventoryMapper",
            "count",
            "select",
            "default",
            root,
            List.of(
                new PersistenceMaterialIndex.DependencyRef(
                    "INCLUDE", "neutral.InventoryMapper.common", "RESOLVED")));
    PersistenceMaterialIndex.JavaBinding b =
        new PersistenceMaterialIndex.JavaBinding(
            "neutral.InventoryMapper",
            COUNT,
            "count()",
            "DECLARATION",
            List.of(),
            List.of(new PersistenceMaterialIndex.StatementRef("stmt-count", "default")),
            List.of());
    PersistenceMaterialIndex.XmlNode quantityInclude =
        new PersistenceMaterialIndex.XmlNode(
            PersistenceMaterialIndex.XmlNodeKind.ELEMENT,
            "include",
            Map.of("refid", "neutral.InvoiceQuantityMapper.quantity"),
            null,
            List.of());
    PersistenceMaterialIndex.Statement quantityStatement =
        new PersistenceMaterialIndex.Statement(
            "stmt-total-quantity",
            "mapper/invoice-quantity.xml",
            "neutral.InvoiceQuantityMapper",
            "totalQuantity",
            "select",
            "default",
            new PersistenceMaterialIndex.XmlNode(
                PersistenceMaterialIndex.XmlNodeKind.ELEMENT,
                "select",
                Map.of("id", "totalQuantity"),
                null,
                List.of(quantityInclude)),
            List.of(
                new PersistenceMaterialIndex.DependencyRef(
                    "INCLUDE", "neutral.InvoiceQuantityMapper.quantity", "RESOLVED")));
    PersistenceMaterialIndex.JavaBinding quantityBinding =
        new PersistenceMaterialIndex.JavaBinding(
            "neutral.InvoiceQuantityMapper",
            TOTAL_QUANTITY,
            "totalQuantity()",
            "DECLARATION",
            List.of(),
            List.of(new PersistenceMaterialIndex.StatementRef("stmt-total-quantity", "default")),
            List.of());
    return new PersistenceMaterialIndex(
        new PersistenceMaterialIndex.Header(
            PersistenceMaterialIndex.Status.ENABLED,
            snapshot,
            new ProgramGraphsReference(
                publication(org.sourceanalysis.app.artifact.AnalysisStepKey.PROGRAM_GRAPHS)),
            List.of(new PersistenceMaterialIndex.Tool("fixture-reader", "1"))),
        List.of(
            new PersistenceMaterialIndex.Resource(
                "mapper/inventory.xml", "neutral.InventoryMapper", xml(), List.of()),
            new PersistenceMaterialIndex.Resource(
                "mapper/invoice-quantity.xml",
                "neutral.InvoiceQuantityMapper",
                quantityXml(),
                List.of())),
        List.of(s, quantityStatement),
        List.of(b, quantityBinding),
        List.of(),
        List.of());
  }

  private static String xml() {
    return "<mapper namespace=\"neutral.InventoryMapper\"><sql id=\"common\">COUNT(*)</sql><select id=\"count\"><include refid=\"neutral.InventoryMapper.common\"/></select></mapper>";
  }

  private static String quantityXml() {
    return "<mapper namespace=\"neutral.InvoiceQuantityMapper\"><sql id=\"quantity\">SUM(quantity)</sql><select id=\"totalQuantity\"><include refid=\"neutral.InvoiceQuantityMapper.quantity\"/></select></mapper>";
  }

  private static ObjectNode pjson(String snapshot) {
    ObjectNode p = o(), h = p.putObject("header");
    h.put("status", "ENABLED");
    h.put("sourceSnapshotId", snapshot);
    h.putObject("navigationPublication").put("publicationRef", "navigation-neutral");
    h.putArray("tools").addObject().put("name", "fixture-reader").put("version", "1");
    ObjectNode r = p.putArray("resources").addObject();
    r.put("resourcePath", "mapper/inventory.xml");
    r.put("namespace", "neutral.InventoryMapper");
    r.put("rawSource", xml());
    r.putArray("dependencyResourcePaths");
    ObjectNode s = p.putArray("statements").addObject();
    s.put("statementRef", "stmt-count");
    s.put("resourceRef", "mapper/inventory.xml");
    s.put("namespace", "neutral.InventoryMapper");
    s.put("statementId", "count");
    s.put("statementKind", "select");
    s.put("databaseId", "default");
    ObjectNode x = s.putObject("xmlSubtree");
    x.put("kind", "ELEMENT");
    x.put("elementName", "select");
    x.putObject("attributes").put("id", "count");
    x.putNull("content");
    x.putArray("children");
    s.putArray("dependencyRefs")
        .addObject()
        .put("kind", "INCLUDE")
        .put("reference", "neutral.InventoryMapper.common")
        .put("resolution", "RESOLVED");
    ObjectNode b = p.putArray("bindings").addObject();
    b.put("javaInterfaceFqn", "neutral.InventoryMapper");
    b.put("methodKey", COUNT);
    b.put("methodSignature", "count()");
    b.put("candidateNature", "DECLARATION");
    b.putArray("parameters");
    b.putArray("statementRefs")
        .addObject()
        .put("statementRef", "stmt-count")
        .put("databaseId", "default");
    b.putArray("limitations");
    p.putArray("sqlAnalyses");
    p.putArray("diagnostics");
    return p;
  }

  private record FCall(String key, String display, String caller, String kind) {}

  private static final class F {
    final String snapshot, key;
    final SelectedSourceBasis basis;
    final VerifiedSourceTextSet sources;
    final JavaDeclarationCatalog catalog;
    final PersistenceMaterialIndex persistence;

    F(String snapshot) {
      this.snapshot = snapshot;
      basis = basis(snapshot);
      sources = sources(snapshot);
      catalog = catalog(snapshot);
      persistence = persistence(snapshot);
      key = OntologyEvidenceCorpus.sourceKeyFor(basis);
    }

    OntologySourceSupport support(PersistenceMaterialIndex p) {
      return new OntologySourceSupport(basis, catalog, sources, p);
    }

    OntologyEvidenceCorpus corpus(ObjectNode e) {
      return new OntologyEvidenceCorpus(key, Map.of(e.path("entryId").asText(), e));
    }

    JavaDeclarationCatalog.MethodDeclarationView m(String k) {
      return catalog.methods().stream()
          .filter(x -> k.equals(x.methodKey()))
          .findFirst()
          .orElseThrow();
    }

    JavaDeclarationCatalog.FieldDeclarationView field(String k) {
      return catalog.fields().stream()
          .filter(x -> k.equals(x.fieldKey()))
          .findFirst()
          .orElseThrow();
    }

    ObjectNode entry(
        String id, List<String> listed, List<String[]> calls, boolean withPersistence) {
      ObjectNode e = o();
      e.put("entryId", id);
      e.put("sourceKey", key);
      ObjectNode j = e.putObject("java");
      ArrayNode ms = j.putArray("methods");
      for (String k : listed) {
        var d = m(k);
        ObjectNode n = ms.addObject();
        n.put("methodKey", d.methodKey())
            .put("kind", d.kind())
            .put("declaringType", d.declaringType())
            .put("name", d.name())
            .put("returnTypeText", d.returnTypeText())
            .put("bodyPresent", d.hasBody());
        source(n.putObject("source"), d.sourceRange());
      }
      ArrayNode cs = j.putArray("calls");
      for (String[] c : calls) {
        if ("FIELD".equals(c[3]))
          continue; // Fields are recovered from qualified source references, not fictitious call
        // records.
        ObjectNode n = cs.addObject();
        n.put("callKey", c[0]).put("callerMethodKey", c[2]).put("kind", c[3]);
        String selector = c[1];
        int split = selector.indexOf('#');
        String owner = selector.substring(0, split);
        String member = selector.substring(split + 1).split("\\(", 2)[0];
        var caller = m(c[2]);
        String callerBody =
            JAVA.substring(
                caller.sourceRange().startOffsetUtf16(),
                caller.sourceRange().startOffsetUtf16() + caller.sourceRange().lengthUtf16());
        int pos = callerBody.indexOf(member + "(", callerBody.indexOf('{') + 1);
        if (pos >= 0) {
          int absolute = caller.sourceRange().startOffsetUtf16() + pos;
          ObjectNode range = n.putObject("navigationSite");
          range
              .put("startOffsetUtf16", absolute)
              .put("lengthUtf16", member.length())
              .put("startLine", 1)
              .put("endLine", 1);
          n.put(
              "expression",
              callerBody.substring(pos, Math.min(callerBody.length(), pos + member.length() + 2)));
          n.putNull("receiverExpression");
          if (owner.equals("neutral.InventoryMapper"))
            n.put("receiverExpression", "inventoryMapper");
        } else n.put("expression", member + "()");
        n.put("resolution", "NAVIGATION_CONFLICT")
            .put("resolutionDetail", "Saved navigation association remains unconfirmed");
        n.putArray("targets");
        ArrayNode obs = n.putArray("observations");
        for (var candidate : catalog.methods()) {
          if (!owner.equals(candidate.declaringType()) || !member.equals(candidate.name()))
            continue;
          String parameters =
              candidate.parameters().stream()
                  .map(JavaDeclarationCatalog.ParameterView::typeText)
                  .collect(java.util.stream.Collectors.joining(", "));
          obs.addObject()
              .put(
                  "displayIdentity",
                  candidate.declaringType()
                      + "."
                      + member
                      + "("
                      + parameters
                      + ") : "
                      + candidate.returnTypeText())
              .put("association", "UNCONFIRMED")
              .put("uriKind", "REPOSITORY_SOURCE")
              .put("kind", c[3]);
        }
        // The original analyzer can report unrelated repository candidates; their name does not
        // match this call.
        obs.addObject()
            .put("displayIdentity", "neutral.ReservationService.unrelated() : int")
            .put("association", "UNCONFIRMED")
            .put("uriKind", "REPOSITORY_SOURCE");
      }
      if (withPersistence) e.set("persistence", pjson(snapshot));
      return e;
    }

    void source(ObjectNode s, SourceRange r) {
      s.put("path", PATH);
      s.put("startLine", r.startLine());
      s.put("endLine", r.endLine());
      s.put("startOffsetUtf16", r.startOffsetUtf16());
      s.put("lengthUtf16", r.lengthUtf16());
      s.put("text", JAVA.substring(r.startOffsetUtf16(), r.startOffsetUtf16() + r.lengthUtf16()));
      s.put("sourceSha256", SHA);
    }
  }
}
