package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog.TypeDeclaration;
import org.sourceanalysis.app.analysis.code.SourceRange;

final class OntologyHydratorTypeLookupTest {
  private static final SourceRange RANGE = new SourceRange(0, 0, 1, 1);

  @Test
  void resolvesTheSameGenericArrayVarargsWhitespaceAndNullNamesAsTheOldScan() {
    List<TypeDeclaration> declarations =
        List.of(
            type("src/a/Widget.java", "sample.domain.Widget"),
            type("src/b/Widget.java", "other.Widget"),
            type("src/c/Widget.java", "sample.domain.Widget <String, java.util.List<Long>>"),
            type("src/d/Widget.java", "sample.domain.Widget[][]"),
            type("src/e/Widget.java", "sample.domain.Outer$Widget"));
    OntologyEvidenceHydrator.TypeLookup lookup =
        new OntologyEvidenceHydrator.TypeLookup(declarations);

    for (String query :
        new String[] {
          "sample.domain.Widget<String, java.util.List<Long>>[]",
          "other.Widget...",
          "  unrelated.Widget  ",
          "sample.domain.Widget\n[]",
          "sample.domain.Widget . . .",
          "sample.domain.Widget . . . []",
          null,
          ""
        }) {
      assertMatchesOldScan(lookup, declarations, query);
    }
  }

  @Test
  void normalizesNestedClassSeparatorsAndKeepsLeafNameAmbiguity() {
    List<TypeDeclaration> declarations =
        List.of(
            type("src/a/Inner.java", "alpha.Outer$Inner"),
            type("src/b/Inner.java", "beta.Outer.Inner"),
            type("src/c/Inner.java", "gamma.Inner"));
    OntologyEvidenceHydrator.TypeLookup lookup =
        new OntologyEvidenceHydrator.TypeLookup(declarations);

    List<TypeDeclaration> actual = lookup.resolve("alpha.Outer.Inner");

    assertThat(actual).containsExactly(declarations.get(0), declarations.get(1), declarations.get(2));
    assertMatchesOldScan(lookup, declarations, "alpha.Outer.Inner");
  }

  @Test
  void followsRenamedCatalogEntriesAndTheirCurrentOrder() {
    List<TypeDeclaration> original =
        List.of(
            type("original/one.java", "alpha.Row"),
            type("original/unrelated.java", "beta.Column"),
            type("original/two.java", "gamma.Row"));
    List<TypeDeclaration> renamedAndPermuted =
        List.of(
            type("replacement/two.java", "vendor.Entry"),
            type("replacement/unrelated.java", "vendor.Other"),
            type("replacement/one.java", "other.Entry"));
    OntologyEvidenceHydrator.TypeLookup originalLookup =
        new OntologyEvidenceHydrator.TypeLookup(original);
    OntologyEvidenceHydrator.TypeLookup replacementLookup =
        new OntologyEvidenceHydrator.TypeLookup(renamedAndPermuted);

    assertThat(originalLookup.resolve("query.Row"))
        .containsExactly(original.get(0), original.get(2));
    assertThat(replacementLookup.resolve("query.Entry"))
        .containsExactly(renamedAndPermuted.get(0), renamedAndPermuted.get(2));
    assertMatchesOldScan(originalLookup, original, "query.Row");
    assertMatchesOldScan(replacementLookup, renamedAndPermuted, "query.Entry");
  }

  @Test
  void preservesDuplicateDeclarationsAndReturnsAnImmutableSnapshot() {
    TypeDeclaration first = type("src/first/Record.java", "sample.Record");
    TypeDeclaration second = type("src/second/Record.java", "sample.Record");
    ArrayList<TypeDeclaration> declarations = new ArrayList<>(List.of(first, first, second));
    OntologyEvidenceHydrator.TypeLookup lookup =
        new OntologyEvidenceHydrator.TypeLookup(declarations);
    declarations.clear();

    List<TypeDeclaration> actual = lookup.resolve("other.package.Record");

    assertThat(actual).hasSize(3);
    assertThat(actual.get(0)).isSameAs(first);
    assertThat(actual.get(1)).isSameAs(first);
    assertThat(actual.get(2)).isSameAs(second);
    assertThatThrownBy(actual::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  private static void assertMatchesOldScan(
      OntologyEvidenceHydrator.TypeLookup lookup,
      List<TypeDeclaration> declarations,
      String name) {
    assertThat(lookup.resolve(name)).containsExactlyElementsOf(oldScan(declarations, name));
  }

  private static List<TypeDeclaration> oldScan(List<TypeDeclaration> declarations, String name) {
    ArrayList<TypeDeclaration> result = new ArrayList<>();
    String wanted = oldNormalize(name);
    for (TypeDeclaration declaration : declarations) {
      if (oldSame(wanted, declaration.qualifiedName())) result.add(declaration);
    }
    return result;
  }

  private static boolean oldSame(String first, String second) {
    String a = oldNormalize(first);
    String b = oldNormalize(second);
    return a.equals(b) || oldLeaf(a).equals(oldLeaf(b));
  }

  private static String oldNormalize(String value) {
    String result =
        value == null
            ? ""
            : value.replace('$', '.').replace("...", "[]").replaceAll("<.*>", "").replace(" ", "");
    while (result.endsWith("[]")) result = result.substring(0, result.length() - 2);
    return result;
  }

  private static String oldLeaf(String value) {
    int dot = value.lastIndexOf('.');
    return dot < 0 ? value : value.substring(dot + 1);
  }

  private static TypeDeclaration type(String path, String qualifiedName) {
    return new TypeDeclaration(
        path, RANGE, qualifiedName, "CLASS", List.of(), List.of(), List.of(), List.of());
  }
}
