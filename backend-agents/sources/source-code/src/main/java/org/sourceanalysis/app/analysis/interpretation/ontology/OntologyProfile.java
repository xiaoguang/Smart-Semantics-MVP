package org.sourceanalysis.app.analysis.interpretation.ontology;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Frozen technical-pair selection settings. */
public record OntologyProfile(
    Set<String> excludedMethodKeys,
    boolean excludeConstructors,
    Set<String> excludedPathFragments,
    int ratioNumerator,
    int ratioDenominator,
    int minimumCommonFeatures,
    int maxSpecificFrequency,
    long maxModelInputBytes,
    long maxModelOutputBytes,
    Set<String> specificMethodPathFragments) {

  /** Source-compatible profile form: no implicit product path cues. */
  public OntologyProfile(
      Set<String> excludedMethodKeys,
      boolean excludeConstructors,
      Set<String> excludedPathFragments,
      int ratioNumerator,
      int ratioDenominator,
      int minimumCommonFeatures,
      int maxSpecificFrequency,
      long maxModelInputBytes,
      long maxModelOutputBytes) {
    this(
        excludedMethodKeys,
        excludeConstructors,
        excludedPathFragments,
        ratioNumerator,
        ratioDenominator,
        minimumCommonFeatures,
        maxSpecificFrequency,
        maxModelInputBytes,
        maxModelOutputBytes,
        Set.of());
  }

  public OntologyProfile {
    excludedMethodKeys = immutableTextSet(excludedMethodKeys, "excludedMethodKeys");
    excludedPathFragments = immutableTextSet(excludedPathFragments, "excludedPathFragments");
    specificMethodPathFragments =
        immutableTextSet(specificMethodPathFragments, "specificMethodPathFragments");
    if (ratioNumerator <= 0 || ratioDenominator <= 0 || ratioNumerator > ratioDenominator) {
      throw new IllegalArgumentException("ratio must be a positive fraction no greater than one");
    }
    if (minimumCommonFeatures <= 0 || maxSpecificFrequency <= 0) {
      throw new IllegalArgumentException("feature bounds must be positive");
    }
    if (maxModelInputBytes <= 0 || maxModelOutputBytes <= 0) {
      throw new IllegalArgumentException("model byte limits must be positive");
    }
  }

  private static Set<String> immutableTextSet(Set<String> values, String name) {
    Objects.requireNonNull(values, name);
    LinkedHashSet<String> copied = new LinkedHashSet<>();
    for (String value : values) {
      if (value == null || value.isBlank())
        throw new IllegalArgumentException(name + " cannot contain blank values");
      copied.add(value);
    }
    return Collections.unmodifiableSet(copied);
  }
}
