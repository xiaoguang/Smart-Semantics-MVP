package org.sourceanalysis.app.adapter.provider;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Uses the logged-in local Codex Subscription only for one bounded structured response. */
public final class CodexSubscriptionStructuredProvider implements StructuredModelProvider {

  /** Physical UTF-16 prompt limit used by all supplied-materials subscription routes. */
  public static int providedMaterialsPromptUtf16Limit() {
    return ProcessCodexSubscriptionCommand.PROVIDED_MATERIALS_MAX_PROMPT_CHARS;
  }

  private final CodexSubscriptionProfile profile;
  private final CodexSubscriptionCommand command;
  private final Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory;
  private final ProcessCodexSubscriptionCommand.Mode observationMode;
  private final ObjectNode cliVersion;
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

  /** Creates the fast provided-materials route with a separate private observer per request. */
  public static CodexSubscriptionStructuredProvider forFastProvidedMaterials(
      CodexSubscriptionProfile profile,
      Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory) {
    return forObservedMaterials(profile, ProcessCodexSubscriptionCommand.Mode.FAST_PROVIDED_MATERIALS,
        observerFactory);
  }

  /** Creates the provided-materials process route with the refinement plan's normal-speed mode. */
  public static CodexSubscriptionStructuredProvider forRefinementMaterials(
      CodexSubscriptionProfile profile) {
    return new CodexSubscriptionStructuredProvider(
        profile, new ProcessCodexSubscriptionCommand(true, true));
  }

  /** Optional private observations; the supplied factory is invoked separately for every request. */
  public static CodexSubscriptionStructuredProvider forRefinementMaterials(
      CodexSubscriptionProfile profile,
      Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory) {
    return forObservedMaterials(profile, ProcessCodexSubscriptionCommand.Mode.NORMAL_REFINEMENT,
        observerFactory);
  }

  private static CodexSubscriptionStructuredProvider forObservedMaterials(
      CodexSubscriptionProfile profile,
      ProcessCodexSubscriptionCommand.Mode mode,
      Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory) {
    return new CodexSubscriptionStructuredProvider(profile, new ProcessCodexSubscriptionCommand(mode),
        Objects.requireNonNull(observerFactory, "call observation factory"), mode);
  }

  /** Injectable command seam for tests; production callers normally use the one-argument form. */
  public CodexSubscriptionStructuredProvider(
      CodexSubscriptionProfile profile, CodexSubscriptionCommand command) {
    this(profile, command, null, null);
  }

  private CodexSubscriptionStructuredProvider(CodexSubscriptionProfile profile,
      CodexSubscriptionCommand command,
      Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory,
      ProcessCodexSubscriptionCommand.Mode observationMode) {
    this.profile = Objects.requireNonNull(profile, "Codex Subscription profile");
    this.command = Objects.requireNonNull(command, "Codex Subscription command");
    this.command.preflight(this.profile);
    this.observerFactory = observerFactory;
    this.observationMode = observationMode;
    this.cliVersion = observerFactory == null ? null : ProcessCodexSubscriptionCommand.inspectCliVersion(profile);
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
    CodexSubscriptionCommand actualCommand = command;
    if (observerFactory != null) {
      Consumer<CodexSubscriptionCallRecord> observer = null;
      try { observer = observerFactory.apply(request); }
      catch (RuntimeException unavailable) { /* Missing diagnostics do not change provider semantics. */ }
      if (observer != null) {
        actualCommand = new ProcessCodexSubscriptionCommand(observationMode, observer, cliVersion);
      }
    }
    ImmutableBytes actualResponse = actualCommand.execute(profile, prompt, request.outputJsonSchema());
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
