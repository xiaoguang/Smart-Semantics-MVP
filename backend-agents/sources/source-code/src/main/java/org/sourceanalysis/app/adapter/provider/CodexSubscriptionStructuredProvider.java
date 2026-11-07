package org.sourceanalysis.app.adapter.provider;

import java.util.Objects;
import java.util.function.Consumer;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Uses the logged-in local Codex Subscription only for one bounded structured response. */
public final class CodexSubscriptionStructuredProvider implements StructuredModelProvider {

  private final CodexSubscriptionProfile profile;
  private final CodexSubscriptionCommand command;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();

  public CodexSubscriptionStructuredProvider(CodexSubscriptionProfile profile) {
    this(profile, new ProcessCodexSubscriptionCommand());
  }

  /** Creates the locked-down process route for analysis of ontology-provided materials. */
  public static CodexSubscriptionStructuredProvider forProvidedMaterials(
      CodexSubscriptionProfile profile) {
    return new CodexSubscriptionStructuredProvider(
        profile, new ProcessCodexSubscriptionCommand(true));
  }

  /** Creates the locked-down provided-materials route with explicit fast mode. */
  public static CodexSubscriptionStructuredProvider forFastProvidedMaterials(
      CodexSubscriptionProfile profile) {
    return new CodexSubscriptionStructuredProvider(
        profile,
        new ProcessCodexSubscriptionCommand(
            ProcessCodexSubscriptionCommand.Mode.FAST_PROVIDED_MATERIALS));
  }

  /** Creates the provided-materials process route with the refinement plan's normal-speed mode. */
  public static CodexSubscriptionStructuredProvider forRefinementMaterials(
      CodexSubscriptionProfile profile) {
    return new CodexSubscriptionStructuredProvider(
        profile, new ProcessCodexSubscriptionCommand(true, true));
  }

  /** Injectable command seam for tests; production callers normally use the one-argument form. */
  public CodexSubscriptionStructuredProvider(
      CodexSubscriptionProfile profile, CodexSubscriptionCommand command) {
    this.profile = Objects.requireNonNull(profile, "Codex Subscription profile");
    this.command = Objects.requireNonNull(command, "Codex Subscription command");
    this.command.preflight(this.profile);
  }

  @Override
  public StructuredModelResponse generate(StructuredModelRequest request) {
    return generate(request, ignored -> {});
  }

  @Override
  public StructuredModelResponse generate(
      StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
    Objects.requireNonNull(request, "structured model request");
    Objects.requireNonNull(rawObserver, "raw observer");
    String prompt = request.presentedPrompt();
    ImmutableBytes actualResponse = command.execute(profile, prompt, request.outputJsonSchema());
    StructuredModelRawCapture capture = StructuredModelRawCapture.fromActual(actualResponse);
    rawObserver.accept(capture);
    if (actualResponse.size() > request.maxOutputBytes()) {
      throw new StructuredModelProviderFailure(
          "RESPONSE_BUDGET_EXCEEDED",
          true,
          true,
          "CODEX_SUBSCRIPTION_RESPONSE_TOO_LARGE",
          null,
          capture.status() == StructuredModelRawCapture.Status.COMPLETE
              ? capture.capturedUtf8()
              : null);
    }
    ImmutableBytes canonicalResponse;
    try {
      canonicalResponse = canonicalJson.canonicalizeStrictJson(actualResponse);
    } catch (IllegalArgumentException invalidJson) {
      throw new StructuredModelProviderFailure(
          "INVALID_JSON",
          true,
          true,
          "CODEX_SUBSCRIPTION_RESPONSE_INVALID_JSON",
          invalidJson,
          capture.status() == StructuredModelRawCapture.Status.COMPLETE
              ? capture.capturedUtf8()
              : null);
    }
    return new StructuredModelResponse(
        canonicalResponse,
        new ModelRuntimeIdentityV1(
            "codex_subscription", profile.model(), profile.reasoningEffort(), "read-only"));
  }
}
