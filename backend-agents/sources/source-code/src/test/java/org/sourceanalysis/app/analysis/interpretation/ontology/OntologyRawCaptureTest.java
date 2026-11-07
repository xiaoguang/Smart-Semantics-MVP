package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyRawCaptureTest {
  @Test
  void defaultProviderOverloadReportsUnavailableWithoutFabricatingRawBytes() {
    StructuredModelProvider provider =
        request ->
            new StructuredModelResponse(
                ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
                OntologyT08T09Fixture.IDENTITY);
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    provider.generate(OntologyT08T09Fixture.rawRequest(100), captures::add);

    assertThat(captures)
        .singleElement()
        .satisfies(
            capture -> {
              assertThat(capture.status()).hasToString("NOT_AVAILABLE");
              assertThat(capture.capturedUtf8()).isNull();
              assertThat(capture.actualBytes()).isEqualTo(-1);
            });
  }

  @Test
  void codexProviderPreservesActualWhitespaceAndKeyOrderBeforeCanonicalization() {
    ImmutableBytes raw =
        ImmutableBytes.copyOf("{ \"z\" : 2, \"a\" : 1 }\n".getBytes(StandardCharsets.UTF_8));
    OntologyT08T09Fixture.ScriptedCommand command =
        new OntologyT08T09Fixture.ScriptedCommand().raw(raw);
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    StructuredModelResponse response =
        OntologyT08T09Fixture.provider(command)
            .generate(OntologyT08T09Fixture.rawRequest(100), captures::add);

    assertThat(new String(response.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"a\":1,\"z\":2}");
    assertThat(captures)
        .singleElement()
        .satisfies(
            capture -> {
              assertThat(capture.status()).hasToString("COMPLETE");
              assertThat(
                      new String(capture.capturedUtf8().copyToByteArray(), StandardCharsets.UTF_8))
                  .isEqualTo("{ \"z\" : 2, \"a\" : 1 }\n");
              assertThat(capture.actualBytes()).isEqualTo(raw.size());
            });
  }

  @Test
  void invalidJsonStillCapturesTheActualProviderBytes() {
    ImmutableBytes raw = ImmutableBytes.copyOf("{not-json".getBytes(StandardCharsets.UTF_8));
    OntologyT08T09Fixture.ScriptedCommand command =
        new OntologyT08T09Fixture.ScriptedCommand().raw(raw);
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    Throwable thrown =
        catchThrowable(
            () ->
                OntologyT08T09Fixture.provider(command)
                    .generate(OntologyT08T09Fixture.rawRequest(100), captures::add));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    assertThat(captures)
        .singleElement()
        .satisfies(
            capture -> {
              assertThat(capture.status()).hasToString("COMPLETE");
              assertThat(
                      new String(capture.capturedUtf8().copyToByteArray(), StandardCharsets.UTF_8))
                  .isEqualTo("{not-json");
            });
    assertThat(((StructuredModelProviderFailure) thrown).rawResponse()).hasValue(raw);
  }

  @Test
  void oversizedResponseIsCapturedBeforeTheOutputBudgetFailure() {
    ImmutableBytes raw = ImmutableBytes.copyOf("{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
    OntologyT08T09Fixture.ScriptedCommand command =
        new OntologyT08T09Fixture.ScriptedCommand().raw(raw);
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    Throwable thrown =
        catchThrowable(
            () ->
                OntologyT08T09Fixture.provider(command)
                    .generate(OntologyT08T09Fixture.rawRequest(1), captures::add));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    assertThat(((StructuredModelProviderFailure) thrown).reasonCode())
        .isEqualTo("RESPONSE_BUDGET_EXCEEDED");
    assertThat(captures)
        .singleElement()
        .satisfies(
            capture -> {
              assertThat(capture.status()).hasToString("COMPLETE");
              assertThat(capture.actualBytes()).isEqualTo(raw.size());
            });
  }

  @Test
  void capturePastEightMiBIsMarkedTruncatedAndNeverClaimedComplete() {
    int retention = 8 * 1_048_576;
    String text = "{\"data\":\"" + "x".repeat(retention) + "\"}";
    ImmutableBytes raw = ImmutableBytes.copyOf(text.getBytes(StandardCharsets.UTF_8));
    OntologyT08T09Fixture.ScriptedCommand command =
        new OntologyT08T09Fixture.ScriptedCommand().raw(raw);
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    OntologyT08T09Fixture.provider(command)
        .generate(OntologyT08T09Fixture.rawRequest(Integer.MAX_VALUE), captures::add);

    assertThat(captures)
        .singleElement()
        .satisfies(
            capture -> {
              assertThat(capture.status()).hasToString("CAPTURE_TRUNCATED");
              assertThat(capture.actualBytes()).isEqualTo(raw.size());
              assertThat(capture.retentionLimitBytes()).isEqualTo(retention);
              assertThat(capture.capturedUtf8().size()).isEqualTo(retention);
            });
  }
}
