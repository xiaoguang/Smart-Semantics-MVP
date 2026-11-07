import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** One explicitly granted experimental supplement; never changes a native three-attempt record. */
public final class SupplementalBudgetBridge {
 public static void main(String[] args)throws Exception{
  CanonicalJsonCodec j=new CanonicalJsonCodec();Path root=Path.of(args[0]);
  ObjectNode cfg=(ObjectNode)j.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(args[1]))));
  ObjectNode grant=(ObjectNode)j.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(root.resolve("supplemental-grant.json"))));
  if(grant.path("maxAdditionalStarts").asInt()!=1||grant.path("originalUsed").asInt()!=3||!grant.path("stableIdentity").equals(cfg.at("/targets/inventory/stableIdentity")))throw new IllegalStateException("GRANT_BINDING");
  byte[] history=Files.readAllBytes(root.resolve("old-history.json"));
  if(!sha(history).equals(grant.path("oldHistorySha256").asText()))throw new IllegalStateException("HISTORY_SHA");
  var entries=new ArrayList<String>();cfg.path("entryIds").forEach(e->entries.add(e.asText()));
  var store=new PrivateModelJobResultStore(Path.of(cfg.path("journalRoot").asText()),new AnalysisRunId(cfg.path("privateAccountingRunId").asText()),cfg.path("phase").asText());
  var binding=store.bindOntologyReadingBudget(cfg.path("sourceBasisSha256").asText(),entries,cfg.path("maxStarts").asInt(),cfg.path("maxConcurrency").asInt());
  if(!binding.cohortId().equals(grant.path("cohortId").asText()))throw new IllegalStateException("COHORT");
  int external=0;for(JsonNode ledger:cfg.path("externalLedgers")){
   byte[] b=Files.readAllBytes(Path.of(ledger.path("path").asText()));if(!sha(b).equals(ledger.path("sha256").asText()))throw new IllegalStateException("EXTERNAL_DRIFT");
   int n=j.parseStrictJson(ImmutableBytes.copyOf(b)).path("calls").size();if(n!=ledger.path("physicalStarts").asInt())throw new IllegalStateException("EXTERNAL_COUNT");external+=n;
  }
  var before=store.ontologyReadingBudget(binding);if(before.path("reservedStarts").asInt()+external+1>binding.maxStarts())throw new IllegalStateException("SHARED_BUDGET");
  byte[] request=Files.readAllBytes(root.resolve("request.json"));JsonNode req=j.parseStrictJson(ImmutableBytes.copyOf(request));String key=store.ontologyReadingAttemptKey(cfg.path("phase").asText(),req.path("taskId").asText(),sha(request));
  ObjectNode event=grant.deepCopy();event.put("requestSha256",sha(request));event.put("requestKey",key);event.put("state","RESERVED_NO_RESEND");event.set("sharedBefore",before);
  // CREATE_NEW is the explicit one-start hard gate, including unknown outcomes.
  Files.write(root.resolve("supplemental-reserved.json"),j.encodeCanonical(event).copyToByteArray(),StandardOpenOption.CREATE_NEW);
  var reservation=store.reserveOntologyReadingStart(binding,key,key);event.set("sharedReservation",reservation);event.set("sharedAfter",store.ontologyReadingBudget(binding));
  Files.write(root.resolve("supplemental-budget-receipt.json"),j.encodeCanonical(event).copyToByteArray(),StandardOpenOption.CREATE_NEW);
 }
 private static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
}
