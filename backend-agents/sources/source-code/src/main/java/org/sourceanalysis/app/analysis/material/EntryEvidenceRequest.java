package org.sourceanalysis.app.analysis.material;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndex;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.HttpEntryPoint;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndex;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpRequestRecord;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceUnits;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/**
 * Already-reopened Step05 inputs for the entry-evidence assembler.
 *
 * <p>The request deliberately contains source-derived values rather than paths, parsers, or a tool
 * session. It is therefore valid to assemble after the original checkout and JDT process are gone.
 * Entry identity checks do not replace {@link EntryEvidenceSavedInputs#reopenHttpEntries}; the
 * caller must use that strict reader and verify the frontend publication and R0 basis before assembly.
 */
public record EntryEvidenceRequest(
    VerifiedSourceInventoryReference sourceInventory,
    ApplicationDiscoveryReference applicationDiscovery,
    ProgramGraphsReference navigationPublication,
    AnalysisStepPublicationReference persistencePublication,
    ModulePublicationReference frontendPublication,
    List<HttpEntryPoint> entries,
    JavaCodeIndex javaCodeIndex,
    PersistenceMaterialIndex persistenceIndex,
    FrontendHttpIndex frontendIndex,
    FrontendSourceUnits frontendSourceUnits,
    EntryEvidenceSavedInputs.PageProjection pageProjection,
    List<EntryEvidenceHttpMapping> httpMappings,
    EntryEvidenceProfile profile) {

  /** Retains callers that have no configured explicit frontend address mapping. */
  public EntryEvidenceRequest(
      VerifiedSourceInventoryReference sourceInventory,
      ApplicationDiscoveryReference applicationDiscovery,
      ProgramGraphsReference navigationPublication,
      AnalysisStepPublicationReference persistencePublication,
      ModulePublicationReference frontendPublication,
      List<HttpEntryPoint> entries,
      JavaCodeIndex javaCodeIndex,
      PersistenceMaterialIndex persistenceIndex,
      FrontendHttpIndex frontendIndex,
      FrontendSourceUnits frontendSourceUnits,
      EntryEvidenceSavedInputs.PageProjection pageProjection,
      EntryEvidenceProfile profile) {
    this(
        sourceInventory,
        applicationDiscovery,
        navigationPublication,
        persistencePublication,
        frontendPublication,
        entries,
        javaCodeIndex,
        persistenceIndex,
        frontendIndex,
        frontendSourceUnits,
        pageProjection,
        List.of(),
        profile);
  }

  public EntryEvidenceRequest {
    sourceInventory = Objects.requireNonNull(sourceInventory, "entry-evidence source inventory");
    applicationDiscovery =
        Objects.requireNonNull(applicationDiscovery, "entry-evidence application discovery");
    navigationPublication =
        Objects.requireNonNull(navigationPublication, "entry-evidence navigation publication");
    persistencePublication =
        Objects.requireNonNull(persistencePublication, "entry-evidence persistence publication");
    frontendPublication =
        Objects.requireNonNull(frontendPublication, "entry-evidence frontend publication");
    entries = List.copyOf(Objects.requireNonNull(entries, "entry-evidence HTTP entries"));
    javaCodeIndex = Objects.requireNonNull(javaCodeIndex, "entry-evidence Java index");
    persistenceIndex = Objects.requireNonNull(persistenceIndex, "entry-evidence persistence index");
    frontendIndex = Objects.requireNonNull(frontendIndex, "entry-evidence frontend index");
    frontendSourceUnits =
        Objects.requireNonNull(frontendSourceUnits, "entry-evidence frontend source units");
    pageProjection = Objects.requireNonNull(pageProjection, "entry-evidence page projection");
    httpMappings =
        List.copyOf(Objects.requireNonNull(httpMappings, "entry-evidence HTTP mappings"));
    profile = Objects.requireNonNull(profile, "entry-evidence profile");
    if (sourceInventory.publication().address().analysisStepKey()
            != AnalysisStepKey.VERIFIED_SOURCE_INVENTORY
        || applicationDiscovery.publication().address().analysisStepKey()
            != AnalysisStepKey.APPLICATION_DISCOVERY
        || persistencePublication.address().analysisStepKey() != AnalysisStepKey.PROVEN_CODE_FACTS
        || !(frontendPublication.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.APPLICATION_DISCOVERY
        || !address.runId().equals(applicationDiscovery.publication().address().runId())
        || address.moduleNumber() != 6
        || !"frontend-http-discovery".equals(address.moduleKey())
        || !persistenceIndex.header().navigationPublication().equals(navigationPublication)
        || !persistenceIndex.header().sourceSnapshotId().equals(javaCodeIndex.snapshotId())) {
      throw new IllegalArgumentException("entry-evidence upstream identity is inconsistent");
    }
    if (!sourceInventory.equals(frontendSourceUnits.sourceInventory())
        || !frontendPublication.equals(frontendSourceUnits.frontendPublication())) {
      throw new IllegalArgumentException("entry-evidence frontend units have the wrong upstream");
    }
    Map<String, HttpEntryPoint> entriesById = new HashMap<>();
    for (HttpEntryPoint entry : entries) {
      if (entriesById.put(entry.entryId().value(), entry) != null) {
        throw new IllegalArgumentException("entry-evidence HTTP entry IDs must be unique");
      }
    }
    if (entriesById.size() != javaCodeIndex.entries().size()) {
      throw new IllegalArgumentException("entry-evidence Java entries do not match HTTP entries");
    }
    for (JavaCodeIndex.EntryCollection collection : javaCodeIndex.entries()) {
      HttpEntryPoint entry = entriesById.get(collection.seed().entryId());
      if (entry == null
          || !entry.methodKey().equals(collection.seed().methodKey())
          || !entry.methodRange().equals(collection.seed().methodRange())) {
        throw new IllegalArgumentException("entry-evidence Java entry identity is inconsistent");
      }
    }
    requirePageProjection(frontendIndex, frontendSourceUnits, pageProjection);
  }

  private static void requirePageProjection(
      FrontendHttpIndex index,
      FrontendSourceUnits sourceUnits,
      EntryEvidenceSavedInputs.PageProjection projection) {
    Map<String, FrontendHttpRequestRecord> requests = new HashMap<>();
    for (FrontendHttpRequestRecord request : index.requests()) {
      if (request.requestId().isBlank() || requests.put(request.requestId(), request) != null) {
        throw new IllegalArgumentException("entry-evidence frontend request IDs must be unique");
      }
    }
    Map<String, FrontendSourceUnits.Unit> units = new HashMap<>();
    for (FrontendSourceUnits.Unit unit : sourceUnits.units()) {
      units.put(unit.sourceUnitId(), unit);
    }
    Set<String> represented = new HashSet<>();
    Set<String> contexts = new HashSet<>();
    for (EntryEvidenceSavedInputs.PageMaterial page : projection.pages()) {
      Objects.requireNonNull(page, "entry-evidence page material");
      EntryEvidenceSavedInputs.PageContext context =
          Objects.requireNonNull(page.context(), "entry-evidence page context");
      FrontendSourceUnits.Unit unit =
          Objects.requireNonNull(page.unit(), "entry-evidence page unit");
      if (context.contextId() == null
          || context.contextId().isBlank()
          || !contexts.add(context.contextId())
          || context.requestIds().isEmpty()
          || context.sourceUnits().size() != 1
          || !context.observations().isEmpty()
          || !context.requestConditions().isEmpty()
          || !context.limitations().isEmpty()
          || !unit.equals(units.get(unit.sourceUnitId()))
          || !unit.path().equals(context.pagePath())
          || !unit.sourceSha256().equals(context.sourceSha256())
          || unit.sourceUnitRange().startOffsetUtf16() != 0
          || unit.sourceUnitRange().lengthUtf16() != unit.text().length()) {
        throw new IllegalArgumentException("entry-evidence page projection is inconsistent");
      }
      EntryEvidenceSavedInputs.PageSourceUnit metadata = context.sourceUnits().get(0);
      if (metadata == null
          || !unit.sourceUnitId().equals(metadata.unitRef())
          || !unit.path().equals(metadata.sourcePath())
          || !unit.sourceSha256().equals(metadata.sourceSha256())
          || !unit.sourceUnitRange().equals(metadata.sourceUnitRange())
          || unit.sourceUnitKind() != metadata.sourceUnitKind()) {
        throw new IllegalArgumentException("entry-evidence page unit metadata is inconsistent");
      }
      for (String id : context.requestIds()) {
        FrontendHttpRequestRecord request = requests.get(id);
        if (request == null
            || !represented.add(id)
            || !request.pagePath().equals(context.pagePath())
            || !request.sourceSha256().equals(context.sourceSha256())
            || !request.instanceKey().equals(context.instanceKey())
            || (long) request.callRange().startOffsetUtf16()
                    + request.callRange().lengthUtf16()
                > unit.text().length()) {
          throw new IllegalArgumentException(
              "entry-evidence page request membership is inconsistent");
        }
      }
    }
    for (EntryEvidenceSavedInputs.PageFailure failure : projection.failures()) {
      Objects.requireNonNull(failure, "entry-evidence page failure");
      if (failure.requestIds().isEmpty()
          || failure.reason() == null
          || failure.reason().isBlank()) {
        throw new IllegalArgumentException("entry-evidence page failure is incomplete");
      }
      for (String id : failure.requestIds()) {
        if (!requests.containsKey(id) || !represented.add(id)) {
          throw new IllegalArgumentException(
              "entry-evidence page failure membership is inconsistent");
        }
      }
    }
    if (!represented.equals(requests.keySet())) {
      throw new IllegalArgumentException("entry-evidence page projection does not cover requests");
    }
  }
}
