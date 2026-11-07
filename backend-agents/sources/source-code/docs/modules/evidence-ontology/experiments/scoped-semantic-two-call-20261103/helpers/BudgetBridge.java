import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Experiment-only adapter to the existing locked production budget API; not a Provider. */
public final class BudgetBridge {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  public static void main(String[] args) throws Exception {
    if (args.length != 4) throw new IllegalArgumentException(
        "usage: BudgetBridge snapshot|reserve|observe|finish config.json event.json|- receipt.json");
    String operation = args[0];
    if (!java.util.Set.of("snapshot", "reserve", "observe", "finish").contains(operation))
      throw new IllegalArgumentException("unknown operation");
    ObjectNode config = read(Path.of(args[1]));
    Path receipt = Path.of(args[3]).toAbsolutePath();
    if (Files.exists(receipt)) throw new IllegalStateException("RECEIPT_EXISTS");
    var store = new PrivateModelJobResultStore(
        Path.of(text(config, "journalRoot")),
        new AnalysisRunId(text(config, "privateAccountingRunId")),
        text(config, "phase"));
    var entries = new ArrayList<String>();
    for (JsonNode entry : config.path("entryIds")) entries.add(entry.asText());
    var binding = store.bindOntologyReadingBudget(text(config, "sourceBasisSha256"), entries,
        config.path("maxStarts").asInt(), config.path("maxConcurrency").asInt());
    if (!binding.cohortId().equals(text(config, "cohortId")))
      throw new IllegalStateException("COHORT_MISMATCH");
    int externalStarts = 0;
    for (JsonNode external : config.path("externalLedgers")) {
      byte[] bytes = Files.readAllBytes(Path.of(text(external, "path")));
      if (!sha(bytes).equals(text(external, "sha256")))
        throw new IllegalStateException("EXTERNAL_LEDGER_DRIFT");
      ObjectNode ledger = (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(bytes));
      int count = ledger.path("calls").size();
      if (count != external.path("physicalStarts").asInt())
        throw new IllegalStateException("EXTERNAL_COUNT_DRIFT");
      externalStarts += count;
    }
    if (externalStarts != config.path("externalPhysicalStarts").asInt())
      throw new IllegalStateException("EXTERNAL_TOTAL_DRIFT");
    ObjectNode before = store.ontologyReadingBudget(binding);
    ObjectNode result = before.objectNode();
    result.put("schemaVersion", "object-boundary-budget-bridge-receipt-v1");
    result.put("operation", operation);
    result.put("cohortId", binding.cohortId());
    result.set("before", before);
    result.put("externalPhysicalStarts", externalStarts);
    result.put("conservativeOccupiedBefore", before.path("reservedStarts").asInt() + externalStarts);
    if (!"snapshot".equals(operation)) {
      ObjectNode event = read(Path.of(args[2]));
      String scope = text(event, "scopeRef");
      JsonNode selected = config.path("targets").path(scope);
      String stable = text(selected, "stableIdentity");
      if (!stable.equals(text(event, "stableIdentity"))
          || !stable.equals(sha(JSON.encodeCanonical(selected.path("identityDescriptor")).copyToByteArray())))
        throw new IllegalStateException("STABLE_TARGET_MISMATCH");
      String task = text(event, "taskKey"), fingerprint = text(event, "inputFingerprint");
      String key = store.ontologyReadingAttemptKey(text(config, "phase"), task, fingerprint);
      result.put("stableIdentity", stable);
      result.put("requestKey", key);
      if ("reserve".equals(operation)) {
        if (before.path("reservedStarts").asInt() + externalStarts + 1 > binding.maxStarts())
          throw new IllegalStateException("COMBINED_SHARED_BUDGET_EXHAUSTED");
        result.set("reservation", store.reserveNextOntologyReadingRecordStart(
            binding, stable, key, task, fingerprint));
      } else {
        Path terminalPath = Path.of(text(event, "terminalPath"));
        ObjectNode terminal = read(terminalPath);
        if (!sha(Files.readAllBytes(terminalPath.resolveSibling("actual-request.json")))
            .equals(fingerprint))
          throw new IllegalStateException("TERMINAL_REQUEST_FINGERPRINT_MISMATCH");
        if (!task.equals(terminal.path("taskId").asText())
            || !terminal.path("requestStarted").asBoolean())
          throw new IllegalStateException("NO_CONFIRMED_PHYSICAL_START");
        if ("observe".equals(operation)) store.observeOntologyReadingStart(binding, key);
        else {
          if (!terminal.path("requestEnded").asBoolean())
            throw new IllegalStateException("UNKNOWN_STARTED_MUST_NOT_FINISH");
          store.finishOntologyReadingStart(binding, key, true);
        }
      }
    }
    ObjectNode after = store.ontologyReadingBudget(binding);
    result.set("after", after);
    result.put("conservativeOccupiedAfter", after.path("reservedStarts").asInt() + externalStarts);
    result.put("conservativeRemaining", binding.maxStarts() - after.path("reservedStarts").asInt() - externalStarts);
    Files.createDirectories(receipt.getParent());
    Files.write(receipt, JSON.encodeCanonical(result).copyToByteArray(), StandardOpenOption.CREATE_NEW);
    System.out.println(receipt);
  }

  private static ObjectNode read(Path path) throws Exception {
    JsonNode value = JSON.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(path)));
    if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException("object required");
    return object;
  }

  private static String text(JsonNode node, String key) {
    JsonNode value = node.path(key);
    if (!value.isTextual() || value.asText().isBlank()) throw new IllegalArgumentException("missing " + key);
    return value.asText();
  }

  private static String sha(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }
}
