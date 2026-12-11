package org.sourceanalysis.app.analysis.interpretation.ontology;

import java.util.Objects;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;

/**
 * Bounded bridge that prepares the P02/P03 use-first graph from one already-reopened corpus.
 *
 * <p>It deliberately does not load source material, inspect a checkout, or dispatch a model. The
 * configured runtime owns those boundaries and supplies the optional fixed Node projection tool.
 */
public final class OntologyUseExecutionPreparation {
  private OntologyUseExecutionPreparation() {}

  public static Prepared prepare(
      OntologyEvidenceCorpus corpus,
      OntologyProfile profile,
      NodeFrontendSyntaxTool frontendSyntaxTool) {
    Objects.requireNonNull(corpus, "ontology evidence corpus");
    Objects.requireNonNull(profile, "ontology profile");
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(frontendSyntaxTool).prepare(corpus);
    UseTaskManifest manifest = OntologyUseTaskPlanner.plan(corpus, materials, profile);
    return new Prepared(materials, manifest);
  }

  /** Prepares source-aligned material only for the scoped execution route. */
  public static Prepared prepareSourceAligned(
      OntologyEvidenceCorpus corpus,
      OntologyProfile profile,
      NodeFrontendSyntaxTool frontendSyntaxTool) {
    Objects.requireNonNull(corpus, "ontology evidence corpus");
    Objects.requireNonNull(profile, "ontology profile");
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(frontendSyntaxTool).prepareSourceAligned(corpus);
    return new Prepared(materials, OntologyUseTaskPlanner.plan(corpus, materials, profile));
  }

  /** Applies the v38 projection to authenticated EntryEvidence v2 requests. */
  public static Prepared prepareSourceAlignedV2(
      OntologyEvidenceCorpus corpus,
      OntologyProfile profile,
      NodeFrontendSyntaxTool frontendSyntaxTool) {
    Objects.requireNonNull(corpus, "ontology evidence corpus");
    Objects.requireNonNull(profile, "ontology profile");
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(frontendSyntaxTool).prepareSourceAlignedV2(corpus);
    return new Prepared(materials, OntologyUseTaskPlanner.plan(corpus, materials, profile));
  }

  /**
   * Rebuilds current source material without replanning the graph authenticated by the configured
   * runtime in this operation. The runtime also checks the exact frozen profile before reuse.
   */
  public static Prepared prepareSourceAlignedV2(
      OntologyEvidenceCorpus corpus,
      OntologyProfile profile,
      NodeFrontendSyntaxTool frontendSyntaxTool,
      UseTaskManifest verifiedManifest) {
    Objects.requireNonNull(corpus, "ontology evidence corpus");
    Objects.requireNonNull(profile, "ontology profile");
    Objects.requireNonNull(verifiedManifest, "verified ontology use manifest");
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(frontendSyntaxTool).prepareSourceAlignedV2(corpus);
    if (!corpus.sourceKey().equals(verifiedManifest.sourceKey())
        || !verifiedManifest.materialFingerprint()
            .equals(OntologyUseTaskPlanner.materialFingerprint(materials))) {
      throw new IllegalArgumentException("verified ontology use manifest does not match fresh material");
    }
    return new Prepared(materials, verifiedManifest);
  }

  /**
   * Prepares fresh P02 material while retaining one already verified immutable P03 graph for the
   * current process only.
   *
   * <p>A matching first-round profile reuses that exact graph after checking fresh material. A
   * differing profile invokes the existing planner once and accepts reuse only when it produces
   * the identical canonical graph; the temporary planner result is not retained.
   */
  public static Prepared prepare(
      OntologyEvidenceCorpus corpus,
      OntologyProfile profile,
      NodeFrontendSyntaxTool frontendSyntaxTool,
      UseTaskManifest verifiedManifest,
      boolean matchingFirstRoundProfile) {
    Objects.requireNonNull(corpus, "ontology evidence corpus");
    Objects.requireNonNull(profile, "ontology profile");
    Objects.requireNonNull(verifiedManifest, "verified ontology use manifest");
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(frontendSyntaxTool).prepare(corpus);
    if (!corpus.sourceKey().equals(verifiedManifest.sourceKey())
        || !verifiedManifest
            .materialFingerprint()
            .equals(OntologyUseTaskPlanner.materialFingerprint(materials))) {
      throw new IllegalArgumentException("verified ontology use manifest does not match fresh material");
    }
    if (!matchingFirstRoundProfile) {
      UseTaskManifest planned = OntologyUseTaskPlanner.plan(corpus, materials, profile);
      if (!verifiedManifest.canonicalSha256().equals(planned.canonicalSha256())) {
        throw new IllegalArgumentException("verified ontology use manifest does not match current profile");
      }
    }
    return new Prepared(materials, verifiedManifest);
  }

  /** Exact P02 material and P03 graph, retained only by the private configured execution path. */
  public record Prepared(OntologyUseMaterials materials, UseTaskManifest manifest) {
    public Prepared {
      Objects.requireNonNull(materials, "ontology use materials");
      Objects.requireNonNull(manifest, "ontology use manifest");
      if (!materials.sourceKey().equals(manifest.sourceKey())) {
        throw new IllegalArgumentException("ontology use preparation source keys do not match");
      }
      // UseTaskManifest owns immutable graph copies; retain the validated construction result.
    }
  }
}
