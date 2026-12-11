package org.sourceanalysis.app.analysis.code.publish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.code.EngineDescriptor;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.code.JavaCodeSession;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryExecutor;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryRequest;
import org.sourceanalysis.app.analysis.discovery.DiscoveryProfile;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsExecution;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsPublicFixture;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceFileActivationRangeR0Fixture;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactStoreException;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;

class JavaCodeIndexPublicationSpecifierTest {

  @Test
  void publishesReopensNavigationOnlyStepAndSkipsStrictFactEnumeration(@TempDir Path temporary) {
    try (ProgramGraphsPublicFixture fixture =
        ProgramGraphsPublicFixture.createForJavaCodeIndex(temporary.resolve("fixture"))) {
      String snapshotId = fixture.sourceReader().reopen(fixture.sourceInventory()).snapshotId();
      try (JavaCodeSession session = fakeSession(snapshotId)) {
        var graphs =
            new ProgramGraphsExecution(
                    fixture.sourceReader(), fixture.moduleArtifacts(), fixture.stepArtifacts())
                .execute(
                    fixture.sourceInventory(),
                    fixture.applicationDiscovery(),
                    session,
                    fixture.artifactControls());

        var reopenedStep = fixture.stepArtifacts().reopen(graphs.publication());
        assertThat(reopenedStep.semanticPayloads())
            .singleElement()
            .satisfies(
                payload ->
                    assertThat(payload.descriptor().fileName()).isEqualTo("java-code-index.jsonl"));

        JavaCodeIndex index = new JavaCodeIndexReader(fixture.stepArtifacts()).reopen(graphs);
        assertThat(index.engine().engineId()).isEqualTo("jdt");
        assertThat(index.snapshotId()).isEqualTo(snapshotId);
        assertThat(index.entries()).hasSize(2).allMatch(value -> value.context() != null);
        assertThat(index.entries())
            .allSatisfy(
                entry -> {
                  assertThat(entry.context().entryId()).isEqualTo(entry.seed().entryId());
                  assertThat(entry.context().methods())
                      .extracting(EntryCodeContext.MethodCode::methodKey)
                      .containsExactly(entry.seed().methodKey());
                });
      }
    }
  }

  @Test
  void sharesOnlyCompletelyEqualCallValuesAcrossEntryOwners(@TempDir Path temporary) {
    try (ProgramGraphsPublicFixture fixture =
        ProgramGraphsPublicFixture.createForJavaCodeIndex(temporary.resolve("fixture"))) {
      String snapshotId = fixture.sourceReader().reopen(fixture.sourceInventory()).snapshotId();
      try (JavaCodeSession session = fakeSession(snapshotId, true, false, true)) {
        var graphs = new ProgramGraphsExecution(
                fixture.sourceReader(), fixture.moduleArtifacts(), fixture.stepArtifacts())
            .execute(fixture.sourceInventory(), fixture.applicationDiscovery(), session, fixture.artifactControls());
        JavaCodeIndexReader reader = new JavaCodeIndexReader(fixture.stepArtifacts());
        JavaCodeIndex reopened = reader.reopen(graphs);
        assertThat(reopened.entries()).hasSize(2);
        EntryCodeContext first = reopened.entries().get(0).context();
        EntryCodeContext second = reopened.entries().get(1).context();
        assertThat(first.entryId()).isNotEqualTo(second.entryId());
        assertThat(first.calls()).hasSize(1);
        assertThat(second.calls()).hasSize(1);
        assertThat(first.calls().get(0)).isEqualTo(second.calls().get(0));
        assertThat(first.calls().get(0)).isSameAs(second.calls().get(0));
        assertThat(first.calls().get(0).targets().get(0).argumentAssociations()).hasSize(1);
        JavaCodeIndex independent = reader.reopen(graphs);
        assertThat(independent.entries().get(0).context().calls().get(0))
            .isNotSameAs(first.calls().get(0));
      }
    }
  }

  @Test
  void preservesEntryLocalCallProjectionsWhenPhysicalCallIsShared(@TempDir Path temporary) {
    try (ProgramGraphsPublicFixture fixture =
        ProgramGraphsPublicFixture.createForJavaCodeIndex(temporary.resolve("fixture"))) {
      String snapshotId = fixture.sourceReader().reopen(fixture.sourceInventory()).snapshotId();
      try (JavaCodeSession session = fakeSession(snapshotId, false)) {
        var graphs =
            new ProgramGraphsExecution(
                    fixture.sourceReader(), fixture.moduleArtifacts(), fixture.stepArtifacts())
                .execute(
                    fixture.sourceInventory(),
                    fixture.applicationDiscovery(),
                    session,
                    fixture.artifactControls());

        JavaCodeIndex reopened = new JavaCodeIndexReader(fixture.stepArtifacts()).reopen(graphs);
        assertThat(reopened.entries()).hasSize(2);
        List<EntryCodeContext> contexts =
            reopened.entries().stream().map(JavaCodeIndex.EntryCollection::context).toList();
        List<EntryCodeContext> includedContexts =
            contexts.stream()
                .filter(
                    context ->
                        context.calls().stream()
                            .anyMatch(
                                call ->
                                    call.targets().stream()
                                        .anyMatch(
                                            target -> "BODY_INCLUDED".equals(target.expansion()))))
                .toList();
        List<EntryCodeContext> boundedContexts =
            contexts.stream()
                .filter(
                    context ->
                        context.calls().stream()
                            .anyMatch(
                                call ->
                                    call.targets().stream()
                                        .anyMatch(
                                            target -> "NOT_EXPANDED".equals(target.expansion()))))
                .toList();
        assertThat(includedContexts).singleElement();
        assertThat(boundedContexts).singleElement();
        assertThat(includedContexts.get(0).methods())
            .extracting(EntryCodeContext.MethodCode::methodKey)
            .contains("method:shared-target");
        assertThat(boundedContexts.get(0).methods())
            .extracting(EntryCodeContext.MethodCode::methodKey)
            .doesNotContain("method:shared-target");
        List<EntryCodeContext.CallSite> includedCalls =
            reopened.entries().stream()
                .map(JavaCodeIndex.EntryCollection::context)
                .flatMap(context -> context.calls().stream())
                .filter(
                    call ->
                        call.targets().stream()
                            .anyMatch(target -> "BODY_INCLUDED".equals(target.expansion())))
                .toList();
        List<EntryCodeContext.CallSite> boundedCalls =
            reopened.entries().stream()
                .map(JavaCodeIndex.EntryCollection::context)
                .flatMap(context -> context.calls().stream())
                .filter(
                    call ->
                        call.targets().stream()
                            .anyMatch(target -> "NOT_EXPANDED".equals(target.expansion())))
                .toList();
        assertThat(includedCalls).singleElement();
        assertThat(boundedCalls).singleElement();
        EntryCodeContext.CallSite includedCall = includedCalls.get(0);
        EntryCodeContext.CallSite boundedCall = boundedCalls.get(0);
        assertThat(boundedCall).isNotEqualTo(includedCall).isNotSameAs(includedCall);

        assertThat(includedCall.callKey()).isEqualTo("call:shared-physical");
        assertThat(boundedCall.callKey()).isEqualTo("call:shared-physical");
        assertThat(boundedCall.callerMethodKey()).isEqualTo(includedCall.callerMethodKey());
        assertThat(boundedCall.kind()).isEqualTo(includedCall.kind());
        assertThat(boundedCall.site()).isEqualTo(includedCall.site());
        assertThat(boundedCall.navigationSite()).isEqualTo(includedCall.navigationSite());
        assertThat(boundedCall.expression()).isEqualTo(includedCall.expression());
        assertThat(boundedCall.receiverExpression()).isEqualTo(includedCall.receiverExpression());
        assertThat(boundedCall.actualArguments()).isEqualTo(includedCall.actualArguments());
        assertThat(boundedCall.enclosingControlIndexes())
            .isEqualTo(includedCall.enclosingControlIndexes());
        assertThat(boundedCall.deferred()).isEqualTo(includedCall.deferred());
        assertThat(includedCall.resolution()).isEqualTo("LOCATED");
        assertThat(includedCall.resolutionDetail()).isNull();
        assertThat(boundedCall.resolution()).isEqualTo("CANDIDATES");
        assertThat(boundedCall.resolutionDetail()).isEqualTo("target collection was bounded");

        assertThat(includedCall.targets())
            .singleElement()
            .satisfies(
                target -> {
                  assertThat(target.methodKey()).isEqualTo("method:shared-target");
                  assertThat(target.roles()).containsExactly("DECLARATION");
                  assertThat(target.displayName()).isEqualTo("shared target");
                  assertThat(target.navigationKinds()).containsExactly("DEFINITION");
                  assertThat(target.expansion()).isEqualTo("BODY_INCLUDED");
                  assertThat(target.reason()).isNull();
                  assertThat(target.argumentAssociations())
                      .singleElement()
                      .satisfies(
                          association -> {
                            assertThat(association.actualOrdinals()).containsExactly(0);
                            assertThat(association.formalOrdinal()).isZero();
                            assertThat(association.kind()).isEqualTo("POSITIONAL");
                          });
                });
        assertThat(boundedCall.targets())
            .singleElement()
            .satisfies(
                target -> {
                  assertThat(target.methodKey()).isNull();
                  assertThat(target.roles()).containsExactly("DECLARATION");
                  assertThat(target.displayName()).isEqualTo("bounded shared target");
                  assertThat(target.navigationKinds()).containsExactly("ENGINE_BINDING");
                  assertThat(target.expansion()).isEqualTo("NOT_EXPANDED");
                  assertThat(target.reason()).isEqualTo("COLLECTION_LIMIT");
                  assertThat(target.argumentAssociations()).isEmpty();
                });
      }
    }
  }

  @Test
  void readerKeepsCanonicalLineAndCrossRecordValidationWithUnorderedRecords(@TempDir Path temporary)
      throws Exception {
    try (ProgramGraphsPublicFixture fixture =
        ProgramGraphsPublicFixture.createForJavaCodeIndex(temporary.resolve("fixture"))) {
      String snapshotId = fixture.sourceReader().reopen(fixture.sourceInventory()).snapshotId();
      try (JavaCodeSession session = fakeSession(snapshotId, false)) {
        var graphs = new ProgramGraphsExecution(
                fixture.sourceReader(), fixture.moduleArtifacts(), fixture.stepArtifacts())
            .execute(fixture.sourceInventory(), fixture.applicationDiscovery(), session, fixture.artifactControls());
        var step = fixture.stepArtifacts().reopen(graphs.publication());
        var payload = step.semanticPayloads().get(0);
        String schema = payload.descriptor().schemaVersion();
        String content = new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
        List<String> rows = new ArrayList<>(Arrays.asList(content.substring(0, content.length() - 1).split("\n")));
        JavaCodeIndexReader reader = new JavaCodeIndexReader(fixture.stepArtifacts());
        JavaCodeIndex baseline = parse(reader, content, schema);
        String engine = rows.remove(0);
        rows.add(engine);
        assertThat(parse(reader, String.join("\n", rows) + "\n", schema)).isEqualTo(baseline);
        assertThatThrownBy(() -> parse(reader, "", schema)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parse(reader, content.substring(0, content.length() - 1), schema))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parse(reader, content + "\n", schema)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parse(reader, content.replaceFirst("\n", "\r\n"), schema))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parse(reader, content + engine + "\n", schema))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parse(reader, content.replace("\"recordType\":\"ENGINE\"",
            "\"recordType\":\"ENGINE\",\"recordType\":\"ENGINE\""), schema))
            .isInstanceOf(IllegalArgumentException.class);
        List<String> missingCall = new ArrayList<>(rows);
        missingCall.removeIf(row -> row.contains("\"recordType\":\"CALL\""));
        assertThatThrownBy(() -> parse(reader, String.join("\n", missingCall) + "\n", schema))
            .isInstanceOf(IllegalArgumentException.class);
        ObjectMapper mapper = new ObjectMapper();
        CanonicalJsonCodec codec = new CanonicalJsonCodec();
        List<String> conflictingSyntax = new ArrayList<>(rows);
        boolean changedCall = false;
        for (int i = 0; i < conflictingSyntax.size(); i++) {
          var node = mapper.readTree(conflictingSyntax.get(i));
          if (!"CALL".equals(node.path("recordType").asText())) continue;
          ((com.fasterxml.jackson.databind.node.ObjectNode) node.path("payload").path("call"))
              .put("expression", "service.changed(status)");
          conflictingSyntax.set(i, new String(codec.encodeCanonical(node).copyToByteArray(), StandardCharsets.UTF_8));
          changedCall = true;
          break;
        }
        assertThat(changedCall).isTrue();
        assertThatThrownBy(() -> parse(reader, String.join("\n", conflictingSyntax) + "\n", schema))
            .isInstanceOf(IllegalArgumentException.class);
        List<String> missingTarget = new ArrayList<>(rows);
        boolean removedTarget = false;
        for (int i = 0; i < missingTarget.size(); i++) {
          var node = mapper.readTree(missingTarget.get(i));
          if (!"ENTRY_MEMBERSHIP".equals(node.path("recordType").asText())) continue;
          ArrayNode keys = (ArrayNode) node.path("payload").path("methodKeys");
          for (int j = 0; j < keys.size(); j++) {
            if ("method:shared-target".equals(keys.get(j).asText())) {
              keys.remove(j);
              removedTarget = true;
              missingTarget.set(i, new String(codec.encodeCanonical(node).copyToByteArray(), StandardCharsets.UTF_8));
            }
          }
        }
        assertThat(removedTarget).isTrue();
        assertThatThrownBy(() -> parse(reader, String.join("\n", missingTarget) + "\n", schema))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsSharedPhysicalCallWhenSourceSyntaxConflicts(@TempDir Path temporary) {
    try (ProgramGraphsPublicFixture fixture =
        ProgramGraphsPublicFixture.createForJavaCodeIndex(temporary.resolve("fixture"))) {
      String snapshotId = fixture.sourceReader().reopen(fixture.sourceInventory()).snapshotId();
      try (JavaCodeSession session = fakeSession(snapshotId, true)) {
        assertThatThrownBy(
                () ->
                    new ProgramGraphsExecution(
                            fixture.sourceReader(),
                            fixture.moduleArtifacts(),
                            fixture.stepArtifacts())
                        .execute(
                            fixture.sourceInventory(),
                            fixture.applicationDiscovery(),
                            session,
                            fixture.artifactControls()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("JAVA_CODE_INDEX_INVALID");
      }
    }
  }

  @Test
  void preservesModuleArtifactSizeLimitFailureInsteadOfCollapsingItIntoJavaCodeIndexInvalid(
      @TempDir Path temporary) throws Exception {
    String pom =
        """
        <project>
          <modelVersion>4.0.0</modelVersion>
          <properties><maven.compiler.release>17</maven.compiler.release></properties>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """;
    var sourceFixture =
        VerifiedSourceFileActivationRangeR0Fixture.publish(
            temporary.resolve("prepared-source"),
            "technical-r0",
            pom,
            "technical-step03-source",
            Map.of(
                "src/main/java/com/example/OrderController.java",
                "package com.example; public final class OrderController {}\n"));
    VerifiedSourceInventoryReference sourceReference =
        new VerifiedSourceInventoryReference(sourceFixture.reportReference());
    VerifiedSourceTextSet source = sourceFixture.reopenTexts();
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry technicalPolicies =
        ProgramGraphsPublicFixture.policiesForRuntimeTest(json);
    ArtifactControls controls =
        ProgramGraphsPublicFixture.controlsForRuntimeTest(technicalPolicies);
    ArtifactStoreLimits limits = new ArtifactStoreLimits(16, 2_000_000, 8_000_000, 24);
    AnalysisRunId r1RunId = AnalysisRunId.parse("analysis-run:" + "9".repeat(64));

    try (RunStoreHandle handle = RunStoreBootstrap.open(sourceFixture.storeRoot())) {
      CanonicalModuleArtifactStore sourceModules =
          new FileSystemCanonicalModuleArtifactStore(
              handle, json, sourceFixture.policies(), limits);
      CanonicalAnalysisStepArtifactStore sourceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              handle, json, sourceFixture.policies(), limits);
      CanonicalModuleArtifactStore technicalModules =
          new FileSystemCanonicalModuleArtifactStore(handle, json, technicalPolicies, limits);
      CanonicalAnalysisStepArtifactStore technicalSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(handle, json, technicalPolicies, limits);
      PreparedSourceArchive archive = new PreparedSourceArchive(sourceFixture.archiveRoot());
      VerifiedSourceTextReader sourceReader =
          new PreparedVerifiedSourceTextReader(
              new SourcePreparationReader(sourceModules, sourceSteps, archive), archive);

      try (JavaCodeSession session = fakeSession(source.snapshotId())) {
        var discovery =
            new ApplicationDiscoveryExecutor(
                    sourceReader, technicalModules, technicalSteps, sourceSteps, session)
                .executeTechnical(
                    new ApplicationDiscoveryRequest(
                        new AnalysisStepPublicationAddress(
                            r1RunId, AnalysisStepKey.APPLICATION_DISCOVERY),
                        sourceReference,
                        DiscoveryProfile.standard()),
                    controls);
        EntryCodeContext.TechnicalEnhancements enhancements =
            new EntryCodeContext.TechnicalEnhancements(
                EntryCodeContext.Availability.NOT_PRODUCED,
                "STRICT_GRAPH_ENRICHMENT_NOT_REQUESTED_BY_TEST_JDT",
                List.of(),
                List.of(),
                null);
        JavaCodeIndex index =
            new JavaCodeIndex(
                session.descriptor(),
                source.snapshotId(),
                source.verifiedSnapshotRef(),
                session.catalog(),
                List.of(),
                enhancements);
        CanonicalModuleArtifactStore sizeLimitedModules =
            new FileSystemCanonicalModuleArtifactStore(
                handle, json, technicalPolicies, new ArtifactStoreLimits(16, 1L, 8_000_000, 24));

        assertThatThrownBy(
                () ->
                    new JavaCodeIndexPublicationSpecifier(
                            sizeLimitedModules, technicalSteps, sourceSteps)
                        .publishTechnical(
                            sourceReference,
                            discovery.publication(),
                            controls,
                            index,
                            source.verifiedSnapshotRef()))
            .isInstanceOf(ArtifactStoreException.class)
            .hasMessage("ARTIFACT_POLICY_MISMATCH");
      }
    }
  }

  @Test
  void rejectsTechnicalPublicationWhenSourceInventoryRefIsUsedAsSnapshotRef(@TempDir Path temporary)
      throws Exception {
    String pom =
        """
        <project>
          <modelVersion>4.0.0</modelVersion>
          <properties><maven.compiler.release>17</maven.compiler.release></properties>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """;
    var sourceFixture =
        VerifiedSourceFileActivationRangeR0Fixture.publish(
            temporary.resolve("prepared-source"),
            "technical-r0",
            pom,
            "technical-step03-source",
            Map.of(
                "src/main/java/com/example/OrderController.java",
                "package com.example; public final class OrderController {}\n"));
    VerifiedSourceInventoryReference sourceReference =
        new VerifiedSourceInventoryReference(sourceFixture.reportReference());
    VerifiedSourceTextSet source = sourceFixture.reopenTexts();
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry technicalPolicies =
        ProgramGraphsPublicFixture.policiesForRuntimeTest(json);
    ArtifactControls controls =
        ProgramGraphsPublicFixture.controlsForRuntimeTest(technicalPolicies);
    ArtifactStoreLimits limits = new ArtifactStoreLimits(16, 2_000_000, 8_000_000, 24);
    AnalysisRunId r1RunId = AnalysisRunId.parse("analysis-run:" + "9".repeat(64));
    assertThat(r1RunId).isNotEqualTo(sourceReference.publication().address().runId());

    try (RunStoreHandle handle = RunStoreBootstrap.open(sourceFixture.storeRoot())) {
      CanonicalModuleArtifactStore sourceModules =
          new FileSystemCanonicalModuleArtifactStore(
              handle, json, sourceFixture.policies(), limits);
      CanonicalAnalysisStepArtifactStore sourceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              handle, json, sourceFixture.policies(), limits);
      CanonicalModuleArtifactStore technicalModules =
          new FileSystemCanonicalModuleArtifactStore(handle, json, technicalPolicies, limits);
      CanonicalAnalysisStepArtifactStore technicalSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(handle, json, technicalPolicies, limits);
      PreparedSourceArchive archive = new PreparedSourceArchive(sourceFixture.archiveRoot());
      VerifiedSourceTextReader sourceReader =
          new PreparedVerifiedSourceTextReader(
              new SourcePreparationReader(sourceModules, sourceSteps, archive), archive);

      assertThat(source.sourceInventoryRef()).isEqualTo(sourceFixture.sourceInventoryRef());
      assertThat(source.verifiedSnapshotRef()).isNotEqualTo(source.sourceInventoryRef());

      try (JavaCodeSession session = fakeSession(source.snapshotId())) {
        var discovery =
            new ApplicationDiscoveryExecutor(
                    sourceReader, technicalModules, technicalSteps, sourceSteps, session)
                .executeTechnical(
                    new ApplicationDiscoveryRequest(
                        new AnalysisStepPublicationAddress(
                            r1RunId, AnalysisStepKey.APPLICATION_DISCOVERY),
                        sourceReference,
                        DiscoveryProfile.standard()),
                    controls);
        var reopenedDiscovery = technicalSteps.reopen(discovery.publication().publication());
        assertThat(reopenedDiscovery.reference().address().runId()).isEqualTo(r1RunId);
        assertThat(reopenedDiscovery.receipt().upstreamAnalysisStepReferences())
            .containsExactly(sourceReference.publication());
        assertThat(reopenedDiscovery.receipt().controls()).isEqualTo(controls);

        EntryCodeContext.TechnicalEnhancements enhancements =
            new EntryCodeContext.TechnicalEnhancements(
                EntryCodeContext.Availability.NOT_PRODUCED,
                "STRICT_GRAPH_ENRICHMENT_NOT_REQUESTED_BY_TEST_JDT",
                List.of(),
                List.of(),
                null);
        JavaCodeIndex invalidIndex =
            new JavaCodeIndex(
                session.descriptor(),
                source.snapshotId(),
                source.sourceInventoryRef(),
                session.catalog(),
                List.of(),
                enhancements);

        assertThat(source.sourceInventoryRef()).isNotEqualTo(source.verifiedSnapshotRef());
        assertThatThrownBy(
                () ->
                    new JavaCodeIndexPublicationSpecifier(
                            technicalModules, technicalSteps, sourceSteps)
                        .publishTechnical(
                            sourceReference,
                            discovery.publication(),
                            controls,
                            invalidIndex,
                            source.sourceInventoryRef()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("JAVA_CODE_INDEX_INVALID");
      }
    }
  }

  private static JavaCodeSession fakeSession(String snapshotId) {
    return fakeSession(snapshotId, false, false);
  }

  private static JavaCodeSession fakeSession(String snapshotId, boolean syntaxConflict) {
    return fakeSession(snapshotId, true, syntaxConflict);
  }

  private static JavaCodeSession fakeSession(
      String snapshotId, boolean sharedCallScenario, boolean syntaxConflict) {
    return fakeSession(snapshotId, sharedCallScenario, syntaxConflict, false);
  }

  private static JavaCodeSession fakeSession(
      String snapshotId, boolean sharedCallScenario, boolean syntaxConflict, boolean identicalCalls) {
    EntryCodeContext.TechnicalEnhancements enhancements =
        new EntryCodeContext.TechnicalEnhancements(
            EntryCodeContext.Availability.NOT_PRODUCED,
            "STRICT_GRAPH_ENRICHMENT_NOT_REQUESTED_BY_TEST_JDT",
            List.of(),
            List.of(),
            null);
    int[] collectionCount = {0};
    return new JavaCodeSession() {
      @Override
      public JavaDeclarationCatalog catalog() {
        return new JavaDeclarationCatalog(
            snapshotId,
            List.of("src/main/java/com/example/OrderController.java"),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            Map.of());
      }

      @Override
      public EntryCodeContext collect(EntrySeed entry) {
        if (!sharedCallScenario) {
          EntryCodeContext.SourceSource source =
              new EntryCodeContext.SourceSource(
                  "src/main/java/com/example/OrderController.java",
                  entry.methodRange(),
                  "public Object entry() { return service.call(); }");
          EntryCodeContext.MethodCode method =
              new EntryCodeContext.MethodCode(
                  entry.methodKey(),
                  "METHOD",
                  "com.example.OrderController",
                  "entry",
                  List.of(),
                  "Object",
                  source,
                  true);
          return new EntryCodeContext(
              EntryCodeContext.SCHEMA_VERSION,
              entry.entryId(),
              entry.methodKey(),
              List.of(method),
              List.of(),
              List.of(),
              List.of(),
              enhancements);
        }
        EntryCodeContext.MethodCode entryMethod =
            method(
                entry.methodKey(),
                "entry",
                entry.methodRange(),
                "public Object entry() { return service.call(status); }");
        EntryCodeContext.MethodCode sharedCaller =
            method(
                "method:shared-caller",
                "sharedCaller",
                new SourceRange(5, 50, 1, 1),
                "public Object sharedCaller(String status) { return service.call(status); }");
        boolean included = identicalCalls || collectionCount[0] == 0;
        String expression =
            syntaxConflict && !included ? "service.otherCall(status)" : "service.call(status)";
        EntryCodeContext.CallTarget target =
            included
                ? new EntryCodeContext.CallTarget(
                    "method:shared-target",
                    List.of("DECLARATION"),
                    "shared target",
                    List.of("DEFINITION"),
                    "BODY_INCLUDED",
                    null,
                    List.of(new EntryCodeContext.ArgumentAssociation(List.of(0), 0, "POSITIONAL")))
                : new EntryCodeContext.CallTarget(
                    null,
                    List.of("DECLARATION"),
                    "bounded shared target",
                    List.of("ENGINE_BINDING"),
                    "NOT_EXPANDED",
                    "COLLECTION_LIMIT",
                    List.of());
        List<EntryCodeContext.MethodCode> methods =
            included
                ? List.of(
                    entryMethod,
                    sharedCaller,
                    method(
                        "method:shared-target",
                        "sharedTarget",
                        new SourceRange(60, 40, 1, 1),
                        "public Object sharedTarget(String status) { return status; }",
                        true))
                : List.of(entryMethod, sharedCaller);
        collectionCount[0]++;
        return new EntryCodeContext(
            EntryCodeContext.SCHEMA_VERSION,
            entry.entryId(),
            entry.methodKey(),
            methods,
            List.of(sharedCall(expression, target)),
            List.of(),
            List.of(),
            enhancements);
      }

      @Override
      public EngineDescriptor descriptor() {
        return new EngineDescriptor(
            "jdt", "test-adapter-v1", Map.of("jdtls", "1.61.0"), "17", List.of("METHODS"));
      }

      @Override
      public void close() {}
    };
  }

  private static JavaCodeIndex parse(JavaCodeIndexReader reader, String content, String schema)
      throws Exception {
    var method = JavaCodeIndexReader.class.getDeclaredMethod("parse", ImmutableBytes.class, String.class);
    method.setAccessible(true);
    try {
      return (JavaCodeIndex) method.invoke(reader, ImmutableBytes.copyOf(content.getBytes(StandardCharsets.UTF_8)), schema);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException cause) throw cause;
      throw failure;
    }
  }

  private static EntryCodeContext.MethodCode method(
      String key, String name, SourceRange range, String text) {
    return method(key, name, range, text, false);
  }

  private static EntryCodeContext.MethodCode method(
      String key, String name, SourceRange range, String text, boolean statusParameter) {
    return new EntryCodeContext.MethodCode(
        key,
        "METHOD",
        "com.example.OrderController",
        name,
        statusParameter
            ? List.of(
                new JavaDeclarationCatalog.ParameterView(0, "status", "String", false, List.of()))
            : List.of(),
        "Object",
        new EntryCodeContext.SourceSource(
            "src/main/java/com/example/OrderController.java", range, text),
        true);
  }

  private static EntryCodeContext.CallSite sharedCall(
      String expression, EntryCodeContext.CallTarget target) {
    SourceRange site = new SourceRange(25, expression.length(), 1, 1);
    return new EntryCodeContext.CallSite(
        "call:shared-physical",
        "method:shared-caller",
        "METHOD",
        site,
        new SourceRange(33, 4, 1, 1),
        expression,
        "service",
        List.of(new EntryCodeContext.ActualArgument(0, "status")),
        List.of(),
        false,
        List.of(target),
        target.methodKey() == null ? "CANDIDATES" : "LOCATED",
        target.methodKey() == null ? "target collection was bounded" : null);
  }
}
