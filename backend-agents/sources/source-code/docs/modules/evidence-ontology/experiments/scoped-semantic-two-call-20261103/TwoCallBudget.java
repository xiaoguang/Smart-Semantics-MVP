import com.fasterxml.jackson.databind.JsonNode;import com.fasterxml.jackson.databind.node.*;
import java.nio.file.*;import java.security.*;import java.util.*;
import org.sourceanalysis.app.artifact.*;import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
/** Experiment adapter for this explicit two-start supplement; never resets the native record. */
public class TwoCallBudget {
 static final CanonicalJsonCodec J=new CanonicalJsonCodec();
 static ObjectNode read(Path p)throws Exception{return (ObjectNode)J.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(p)));}
 static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
 public static void main(String[] a)throws Exception{
  Path root=Path.of(a[0]),cfgPath=Path.of(a[1]);String stage=a[2];Path request=Path.of(a[3]);
  if(!Set.of("correction","review").contains(stage))throw new IllegalArgumentException("STAGE");
  var cfg=read(cfgPath);var g=read(root.resolve("grant.json"));
  if(g.path("maxAdditionalStarts").asInt()!=2||g.path("originalNativeStarts").asInt()!=3||g.path("priorSupplementalStarts").asInt()!=1||!g.path("stableIdentity").equals(cfg.at("/targets/inventory/stableIdentity")))throw new IllegalStateException("GRANT");
  var fields=g.path("priorHistory").fields();while(fields.hasNext()){var e=fields.next();if(!sha(Files.readAllBytes(Path.of(e.getKey()))).equals(e.getValue().asText()))throw new IllegalStateException("HISTORY_DRIFT");}
  var entries=new ArrayList<String>();cfg.path("entryIds").forEach(x->entries.add(x.asText()));
  var store=new PrivateModelJobResultStore(Path.of(cfg.path("journalRoot").asText()),AnalysisRunId.parse(cfg.path("privateAccountingRunId").asText()),cfg.path("phase").asText());
  var binding=store.bindOntologyReadingBudget(cfg.path("sourceBasisSha256").asText(),entries,cfg.path("maxStarts").asInt(),cfg.path("maxConcurrency").asInt());
  if(!binding.cohortId().equals(cfg.path("cohortId").asText()))throw new IllegalStateException("COHORT");
  int external=0;for(JsonNode e:cfg.path("externalLedgers")){byte[] b=Files.readAllBytes(Path.of(e.path("path").asText()));if(!sha(b).equals(e.path("sha256").asText()))throw new IllegalStateException("EXTERNAL_DRIFT");external+=e.path("physicalStarts").asInt();}
  var before=store.ontologyReadingBudget(binding);if(before.path("reservedStarts").asInt()+external+1>binding.maxStarts())throw new IllegalStateException("SHARED_BUDGET_EXHAUSTED");
  if(stage.equals("review")&&!Files.isRegularFile(root.resolve("calls/correction/terminal-receipt.json")))throw new IllegalStateException("MISSING_CORRECTION");
  var req=read(request);String fingerprint=sha(Files.readAllBytes(request)),key=store.ontologyReadingAttemptKey(cfg.path("phase").asText(),req.path("taskId").asText(),fingerprint);
  ObjectNode r=JsonNodeFactory.instance.objectNode().put("stage",stage).put("stableIdentity",g.path("stableIdentity").asText()).put("originalNativeStarts",3).put("priorSupplementalStarts",1).put("newSupplementLimit",2).put("requestSha256",fingerprint).put("requestKey",key).put("state","RESERVED_NO_RESEND");
  r.set("sharedBefore",before);Files.write(root.resolve("reserved-"+stage+".json"),J.encodeCanonical(r).copyToByteArray(),StandardOpenOption.CREATE_NEW);
  r.set("sharedReservation",store.reserveOntologyReadingStart(binding,key,key));r.set("sharedAfter",store.ontologyReadingBudget(binding));
  Files.write(root.resolve("budget-"+stage+".json"),J.encodeCanonical(r).copyToByteArray(),StandardOpenOption.CREATE_NEW);
 }
}
