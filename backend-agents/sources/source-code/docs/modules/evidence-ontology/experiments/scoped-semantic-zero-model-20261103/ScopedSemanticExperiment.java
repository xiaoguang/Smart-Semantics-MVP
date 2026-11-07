import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.analysis.inventory.*;
import org.sourceanalysis.app.analysis.knowledge.*;

/** Throwaway experiment: authentic saved data, no Provider, no writes to production stores. */
public class ScopedSemanticExperiment {
  static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  static final JsonNodeFactory N = JsonNodeFactory.instance;
  static final ObjectNode REPORT = N.objectNode();
  static final ArrayNode CHECKS = REPORT.putArray("checks");
  static long driverReadBytes;
  static Path root, out;

  public static void main(String[] args) throws Exception {
    root=Path.of(args[0]).toRealPath();out=Path.of(args[1]).toRealPath();
    long started=System.nanoTime();
    REPORT.put("schemaVersion","scoped-semantic-zero-model-experiment-v1")
        .put("productionModified",false).put("modelStarts",0).put("formalPublications",0)
        .put("historicalTasksDispatched",0).put("syntheticDecisionsAppliedToBusiness",0);
    Map<Path,String> before=protectedFiles();
    ObjectNode config=read(root.resolve(".workspace/scoped-relations-production-20261103/configuration.json"));
    Path work=root.resolve(".workspace/scoped-relations-production-20261103");
    ObjectNode input1=read(work.resolve("scoped-input.json")),input2=read(work.resolve("scoped-input-v2.json"));
    ObjectNode plan1=read(work.resolve("plan-v20.json"));
    Class<?> runtime=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configType=Class.forName(runtime.getName()+"$Configuration");
    Class<?> storesType=Class.forName(runtime.getName()+"$OpenedStores");
    Object configuration=invoke(configType,"load",new Class<?>[]{Path.class},null,work.resolve("configuration.json"));
    Object stores=invoke(storesType,"open",new Class<?>[]{configType},null,configuration);
    try {
      var handle=(RunStoreHandle)invoke(storesType,"store",new Class<?>[0],stores);
      var modules=(CanonicalModuleArtifactStore)invoke(storesType,"outputModules",new Class<?>[0],stores);
      var sourceReader=(PreparedVerifiedSourceTextReader)invoke(runtime,"refinementSourceReader",new Class<?>[]{storesType},null,stores);
      var currentOutput=RunStoreBootstrap.reopenAnalysisRunOutput(handle,AnalysisRunId.parse(
          "analysis-run:151750b23e1633dc72644d8c609bcc3b4ee0d6ef9ec0f58b5ab728a2965a6545")).orElseThrow();
      var formal=modules.reopen(currentOutput.ontologyOutput().catalogCheckpoint());
      ObjectNode current=catalog(formal);
      REPORT.put("baseRun",currentOutput.ontologyOutput().catalogCheckpoint().address().runId().value());
      REPORT.put("formalPayloadsAuthenticated",formal.payloads().size());
      var baseRef=OntologyPublicationSupport.metadataModuleReference((ObjectNode)plan1.path("baseViewCheckpoint"));
      // Historical v27 must use its own unchanged registry; the store verifies the exact binding.
      var historicRegistry=(CanonicalArtifactPolicyRegistry)invoke(runtime,"loadRegistry",new Class<?>[]{Path.class},null,
          root.resolve("src/main/resources/org/sourceanalysis/app/artifact/policies/output-policy-v26.json"));
      Object historicStores=invoke(storesType,"withOutputRegistry",new Class<?>[]{CanonicalArtifactPolicyRegistry.class},stores,historicRegistry);
      var historicModules=(CanonicalModuleArtifactStore)invoke(storesType,"outputModules",new Class<?>[0],historicStores);
      var base=catalog(historicModules.reopen(baseRef));
      LinkedHashSet<String> paths=new LinkedHashSet<>(OntologyReviewedComposition.scopedSourcePaths(input1));
      paths.addAll(OntologyReviewedComposition.scopedSourcePaths(input2));
      var sourceBasis=currentOutput.selectedSourceBasis();
      VerifiedSourceTextSet sources=sourceReader.reopen(new VerifiedSourceInventoryReference(
          sourceBasis.preparedSource().publication()),List.copyOf(paths));
      REPORT.put("sourceAuthentication","EXISTING_SELECTED_PATH_READER")
          .put("selectedPhysicalFiles",sources.documents().size())
          .put("selectedSourceBodyBytes",sources.documents().stream().mapToLong(VerifiedSourceTextDocument::sizeBytes).sum());
      check("official source snapshot matches original reading",sources.snapshotId().equals(input2.path("sourceSnapshotId").asText()));
      String reviewer=plan1.path("expectedReviewAuthor").asText();
      ObjectNode first=project((ObjectNode)base.path("derivedView"),input1,sources,reviewer);
      ObjectNode replay=project(first,input2,sources,reviewer);
      check("real accepted old association reproduced",first.at("/scopedRelations/adoptedItems").size()==1);
      check("v1 then v2 projection equals actual formal v28",replay.equals(current.path("derivedView")));
      ObjectNode unlayered=replay.deepCopy();unlayered.remove("scopedRelations");
      ObjectNode original=((ObjectNode)base.path("derivedView")).deepCopy();original.remove("scopedRelations");
      check("all non-target business data unchanged",unlayered.equals(original));
      ObjectNode twice=project(replay,input2,sources,reviewer);
      check("same saved reading is idempotent",twice.equals(replay));
      JsonNode layer=replay.path("scopedRelations");
      for(String bucket:List.of("adoptedItems","candidateItems","isolatedItems","facets"))
        REPORT.withObject("/actualCounts").put(bucket,layer.path(bucket).size());
      check("seven adopted compositions preserved",replay.at("/reviewedComposition/facts").size()==7);
      int conditions=0;for(JsonNode f:replay.at("/reviewedComposition/facts"))conditions+=f.path("sourceConditions").size();
      REPORT.put("retainedOriginalConditionCount",conditions);
      ObjectNode row=(ObjectNode)input2.path("savedReadings").get(0);
      ObjectNode response=decode(row,"response"),request=decode(row,"request");
      ObjectNode historicalReview=decode((ObjectNode)row.path("review"),"original");
      check("historical review binds actual response",historicalReview.path("responseSha256").equals(row.path("responseSha256")));
      boolean authoritative=historicalReview.hasNonNull("reviewer")&&historicalReview.has("accepted")&&historicalReview.has("rejected");
      REPORT.put("supplementalReviewHasExactAcceptance",authoritative);
      check("no reviewer or acceptance manufactured",!authoritative);
      auditLeaves(layer,response,historicalReview);
      auditCitations(layer,request,response);
      String html=OntologyReviewedCompositionPresentation.scopedHtml(current);
      byte[] htmlBytes=html.getBytes(StandardCharsets.UTF_8);
      Path oldHtml=work.resolve("public/business-ontology-scoped-relations-final-20261103.html");
      byte[] priorHtml=Files.readAllBytes(oldHtml);
      if(!Arrays.equals(htmlBytes,priorHtml)&&Arrays.equals((html+"\n").getBytes(StandardCharsets.UTF_8),priorHtml)) {
        htmlBytes=(html+"\n").getBytes(StandardCharsets.UTF_8);REPORT.put("cliExportTrailingNewlineRestored",true);
      }
      Files.write(out.resolve("business-ontology-experiment.html"),htmlBytes);
      verifyHtml(new String(priorHtml,StandardCharsets.UTF_8),new String(htmlBytes,StandardCharsets.UTF_8));
      REPORT.put("businessHtmlSha256",hash(htmlBytes)).put("priorHtmlSha256",hash(priorHtml))
          .put("htmlByteIdentical",Arrays.equals(htmlBytes,priorHtml)).put("businessGraphDataChanged",false);
      genericQualificationChecks();
      REPORT.put("kernelClassLocation",OntologyReviewedComposition.class.getProtectionDomain().getCodeSource().getLocation().toString());
      check("production classes loaded from formal target",Path.of(OntologyReviewedComposition.class.getProtectionDomain()
          .getCodeSource().getLocation().toURI()).toRealPath().equals(root.resolve("target/classes").toRealPath()));
    } finally {((AutoCloseable)stores).close();}
    for(var e:before.entrySet())check("protected bytes: "+rootLabel(e.getKey()),e.getValue().equals(hash(Files.readAllBytes(e.getKey()))));
    ObjectNode preservation=N.objectNode();for(var e:before.entrySet())preservation.put(e.getKey().toString(),e.getValue());
    write("protected-files.json",preservation);
    REPORT.put("protectedFilesUnchanged",before.size()).put("driverReadBytes",driverReadBytes)
        .put("driverReadByteScope","DRIVER_ONLY_NOT_TOTAL_READER_OR_OS_IO")
        .put("elapsedMilliseconds",(System.nanoTime()-started)/1000000L).put("status","PASS_WITH_SEMANTIC_GAPS")
        .put("productionV2Implemented",false).put("newCompositionAccepted",false);
    REPORT.put("mechanismAssertions",CHECKS.size()-before.size());
    write("receipt.json",REPORT);
    System.out.println("PASS: "+CHECKS.size()+" assertions; source/projection/qualification checks complete; new semantic acceptance 0.");
    System.out.println(out.resolve("receipt.json"));
  }

  static void auditLeaves(JsonNode layer,ObjectNode response,ObjectNode review) throws Exception {
    ArrayNode actual=N.arrayNode();int missing=0,unbound=0,conditionCount=0;
    for(String bucket:List.of("candidateItems","isolatedItems","facets"))for(JsonNode item:layer.path(bucket)) {
      String p=item.at("/sourcePositions/0/pointer").asText();
      if(p.isEmpty())continue;
      if(bucket.equals("facets")) {if(item.path("sourceCheck").asText().equals("MISSING"))missing++;
        if(!item.path("operationCheck").asText().equals("VERIFIED"))unbound++;
        if(item.path("facet").asText().equals("conditions"))conditionCount++;}
      JsonNode original=response.at(p);
      check("original leaf not rewritten: "+p,original.equals(item.path("originalClaim")));
      ObjectNode a=N.objectNode().put("bucket",bucket).put("pointer",p).put("valueSha256",valueHash(original));
      for(String f:List.of("itemRef","fromRef","toRef","facet","kind","sourceCheck","operationCheck","semanticReview","disposition"))
        if(item.has(f))a.set(f,item.get(f));
      a.set("originalValue",original.deepCopy());a.put("eligibleForNewZeroModelAdoption",false);
      a.put("semanticGap","NO_EXACT_ATTRIBUTABLE_ACCEPTANCE_FOR_THIS_RESPONSE");actual.add(a);
    }
    REPORT.put("facetsWithoutLeafEvidence",missing).put("facetsWithoutVerifiedOperation",unbound)
        .put("newConditionSentences",conditionCount).put("historicalQualifications",review.path("qualifiedLeaves").size());
    check("25 unbound sources are distinguished from missing files",missing==25&&unbound==27);
    ArrayNode q=N.arrayNode();
    for(JsonNode item:review.path("qualifiedLeaves")) {
      String p=item.path("pointer").asText();JsonNode value=response.at(p);
      check("historical qualification points at real original leaf: "+p,!value.isMissingNode());
      ObjectNode a=((ObjectNode)item).deepCopy();a.put("valueSha256",valueHash(value));a.set("originalValue",value.deepCopy());
      a.put("authority","ADVISORY_ONLY_NO_AUTHOR_OR_ACCEPTANCE");q.add(a);
    }
    write("actual-leaf-audit.json",actual);write("historical-review-audit.json",q);
    ArrayNode gaps=N.arrayNode();
    for(JsonNode item:actual)if(item.path("kind").asText().equals("PART_WHOLE")) {
      ObjectNode g=N.objectNode().put("targetRef",item.path("itemRef").asText()).put("pointer",item.path("pointer").asText())
          .put("sourceStatus",item.path("sourceCheck").asText()).put("acceptanceAvailable",false)
          .put("needsNewReadingIfNoOtherAcceptedAnswer",true).put("dispatchEnabled",false);
      g.set("originalClaim",item.path("originalValue"));gaps.add(g);
    }
    write("closed-reading-menu.json",gaps);
  }

  static void auditCitations(JsonNode layer,ObjectNode request,ObjectNode response) throws Exception {
    Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode u:request.at("/input/sourceUnits"))bodies.put(u.path("ref").asText(),u.path("text").asText());
    ArrayNode citations=N.arrayNode();collect(response,"",bodies,citations);
    Map<String,Integer> counts=new TreeMap<>();int recovered=0;
    for(JsonNode c:citations){counts.merge(c.path("sourceCheck").asText(),1,Integer::sum);
      if(c.path("lineEndingRecovered").asBoolean(false))recovered++;}
    REPORT.set("citationCounts",JSON.parseStrictJson(ImmutableBytes.copyOf(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsBytes(counts))));
    REPORT.put("continuousCitationCount",citations.size());
    check("actual original quotations reproduce formal citation states",citations.size()==15&&counts.getOrDefault("VERIFIED",0)==11&&counts.getOrDefault("INVALID",0)==3&&counts.getOrDefault("AMBIGUOUS",0)==1);
    write("citation-audit.json",citations);
  }
  static void verifyHtml(String before,String after) throws Exception {
    var pattern=java.util.regex.Pattern.compile("(<script[^>]*type=\"application/json\"[^>]*>)(.*?)(</script>)",java.util.regex.Pattern.DOTALL);
    var a=pattern.matcher(before);var b=pattern.matcher(after);
    StringBuffer strippedA=new StringBuffer(),strippedB=new StringBuffer();int count=0;
    while(a.find()) {
      check("matching embedded JSON script exists",b.find());
      check("embedded JSON script attributes unchanged",a.group(1).equals(b.group(1)));
      JsonNode left=JSON.parseStrictJson(ImmutableBytes.copyOf(a.group(2).getBytes(StandardCharsets.UTF_8)));
      JsonNode right=JSON.parseStrictJson(ImmutableBytes.copyOf(b.group(2).getBytes(StandardCharsets.UTF_8)));
      check("embedded graph/review JSON unchanged: "+count,left.equals(right));
      a.appendReplacement(strippedA,java.util.regex.Matcher.quoteReplacement(a.group(1)+"JSON_VALUE"+a.group(3)));
      b.appendReplacement(strippedB,java.util.regex.Matcher.quoteReplacement(b.group(1)+"JSON_VALUE"+b.group(3)));count++;
    }
    check("no added JSON script",!b.find());a.appendTail(strippedA);b.appendTail(strippedB);
    check("HTML template, scripts and interaction markup unchanged",strippedA.toString().equals(strippedB.toString()));
    check("all three formal data layers present",count==3);
    REPORT.put("embeddedJsonLayersCompared",count).put("htmlDifferenceScope","JSON_OBJECT_KEY_ORDER_ONLY");
  }
  static void collect(JsonNode node,String p,Map<String,String> bodies,ArrayNode out) throws Exception {
    if(node.isObject()&&node.path("sourceRef").isTextual()&&node.path("quote").isTextual()) {
      ObjectNode c=(ObjectNode)invoke(OntologyReviewedComposition.class,"checkContinuousCitation",new Class<?>[]{String.class,String.class},null,
          bodies.get(node.path("sourceRef").asText()),node.path("quote").asText());
      c.put("pointer",p).put("sourceRef",node.path("sourceRef").asText());c.put("originalQuote",node.path("quote").asText());out.add(c);
    }
    if(node.isObject()){var it=node.fields();while(it.hasNext()){var e=it.next();collect(e.getValue(),p+"/"+e.getKey().replace("~","~0").replace("/","~1"),bodies,out);}}
    else if(node.isArray())for(int i=0;i<node.size();i++)collect(node.get(i),p+"/"+i,bodies,out);
  }

  // Synthetic, portable qualification checks. No customer statement or accepted file is authored here.
  static void genericQualificationChecks() throws Exception {
    String text="node.setContainerId(containerId);";String pointer="/conditions/0";
    ObjectNode response=N.objectNode();response.putArray("conditions").add("synthetic operation statement");
    ObjectNode row=N.objectNode().put("taskRef","synthetic-only").put("requestSha256",hash("request".getBytes(StandardCharsets.UTF_8)))
        .put("responseSha256",valueHash(response));row.putObject("review").put("originalSha256",hash("review".getBytes(StandardCharsets.UTF_8)));
    ObjectNode layer=N.objectNode();for(String s:List.of("candidateItems","facets","identityAssessments","displaySuggestions","adoptedItems","isolatedItems"))layer.putArray(s);
    ObjectNode item=layer.withArray("facets").addObject().put("itemRef","synthetic-item").put("facet","conditions")
        .put("sourceCheck","MISSING").put("operationCheck","NOT_VERIFIED").put("semanticReview","NOT_REVIEWED").put("disposition","CANDIDATE");
    item.set("originalClaim",response.at(pointer).deepCopy());ObjectNode pos=item.putArray("sourcePositions").addObject().put("pointer",pointer);
    for(String s:List.of("taskRef","requestSha256","responseSha256"))pos.set(s,row.get(s));
    ObjectNode q=N.objectNode().put("pointer",pointer).put("valueSha256",valueHash(response.at(pointer))).put("facet","actions")
        .put("operationRef","method-unit-save").put("sourceRef","method-unit-save").put("quote",text).put("reviewer","SYNTHETIC_REVIEW_ONLY");
    q.set("originalValue",response.at(pointer).deepCopy());
    ObjectNode bound=qualify(item,response,q,Map.of("method-unit-save",text));
    check("synthetic qualification does not rewrite original",bound.path("originalClaim").equals(response.at(pointer)));
    check("qualification without acceptance remains candidate",bound.path("disposition").asText().equals("CANDIDATE"));
    ObjectNode review=N.objectNode().put("schemaVersion","ontology-scoped-relation-source-review-v1")
        .put("reviewer","SYNTHETIC_REVIEW_ONLY").put("responseSha256",row.path("responseSha256").asText());
    ObjectNode accepted=review.putArray("accepted").addObject().put("pointer",pointer).put("valueSha256",valueHash(response.at(pointer)));
    accepted.set("originalValue",response.at(pointer).deepCopy());review.putArray("rejected");layer.withArray("facets").set(0,bound);
    invoke(OntologyReviewedComposition.class,"applyScopedFacetReview",new Class<?>[]{ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,String.class},null,
        layer,row,response,review,"SYNTHETIC_REVIEW_ONLY");
    check("production adoption accepts a qualified synthetic positive",layer.at("/facets/0/disposition").asText().equals("ADOPTED"));
    ObjectNode bad=q.deepCopy();bad.remove("reviewer");expectRejected("missing reviewer cannot qualify",item,response,bad,Map.of("method-unit-save",text));
    bad=q.deepCopy();bad.put("valueSha256",hash("wrong".getBytes(StandardCharsets.UTF_8)));expectRejected("wrong preimage cannot qualify",item,response,bad,Map.of("method-unit-save",text));
    bad=q.deepCopy();bad.put("sourceRef","method-unit-query");expectRejected("same file other operation cannot qualify",item,response,bad,Map.of("method-unit-save",text,"method-unit-query",text));
    bad=q.deepCopy();bad.put("quote","invented");expectRejected("invalid citation cannot qualify",item,response,bad,Map.of("method-unit-save",text));
    check("synthetic checks cannot change real targets",!row.path("taskRef").asText().startsWith("boundary-"));
    write("synthetic-engineering-positive.json",layer);
  }
  static ObjectNode qualify(ObjectNode item,ObjectNode response,ObjectNode q,Map<String,String> units) throws Exception {
    if(!"SYNTHETIC_REVIEW_ONLY".equals(q.path("reviewer").asText()))throw new IllegalArgumentException("NO_AUTHOR");
    JsonNode value=response.at(q.path("pointer").asText());
    if(value.isMissingNode()||!value.equals(q.path("originalValue"))||!valueHash(value).equals(q.path("valueSha256").asText()))throw new IllegalArgumentException("PREIMAGE");
    String op=q.path("operationRef").asText(),source=q.path("sourceRef").asText();
    if(!op.equals(source)||!units.containsKey(source))throw new IllegalArgumentException("OPERATION_SCOPE");
    ObjectNode citation=(ObjectNode)invoke(OntologyReviewedComposition.class,"checkContinuousCitation",new Class<?>[]{String.class,String.class},null,units.get(source),q.path("quote").asText());
    if(!citation.path("sourceCheck").asText().equals("VERIFIED"))throw new IllegalArgumentException("SOURCE");
    return item.deepCopy().put("facet",q.path("facet").asText()).put("operationCheck","VERIFIED").put("sourceCheck","VERIFIED");
  }
  static void expectRejected(String name,ObjectNode item,ObjectNode response,ObjectNode q,Map<String,String> units) throws Exception {
    boolean rejected=false;try{qualify(item,response,q,units);}catch(IllegalArgumentException e){rejected=true;}check("synthetic: "+name,rejected);
  }

  static Map<Path,String> protectedFiles() throws Exception {
    LinkedHashMap<Path,String> m=new LinkedHashMap<>();
    for(String path:List.of("src/main","src/test","bin","pom.xml")) {
      Path p=root.resolve(path);if(Files.isRegularFile(p))m.put(p,hash(Files.readAllBytes(p)));
      else try(var files=Files.walk(p)){for(Path f:files.filter(Files::isRegularFile).sorted().toList())m.put(f,hash(Files.readAllBytes(f)));}
    }
    Path w=root.resolve(".workspace/scoped-relations-production-20261103");
    ObjectNode declared=read(w.resolve("t08-protected-input-hashes.json"));var fields=declared.fields();
    while(fields.hasNext()){var e=fields.next();Path p=Path.of(e.getKey());String actual=hash(Files.readAllBytes(p));
      if(!actual.equals(e.getValue().asText()))throw new IllegalStateException("Protected historical file drift: "+p);m.put(p,actual);}
    for(String f:List.of("configuration.json","scoped-input.json","scoped-input-v2.json","plan-v20.json","plan-v20-full-canonical.json","public/business-ontology-scoped-relations-final-20261103.html")) {
      Path p=w.resolve(f);m.put(p,hash(Files.readAllBytes(p)));
    }
    return m;
  }
  static ObjectNode project(ObjectNode base,ObjectNode input,VerifiedSourceTextSet sources,String reviewer) throws Exception {
    return (ObjectNode)invoke(OntologyReviewedComposition.class,"projectScopedRelations",new Class<?>[]{ObjectNode.class,ObjectNode.class,VerifiedSourceTextSet.class,String.class},null,base,input,sources,reviewer);
  }
  static ObjectNode catalog(ReopenedModulePublication p) {
    return (ObjectNode)JSON.parseCanonical(p.payloads().stream().filter(x->x.descriptor().fileName().equals("ontology-catalog.json")).findFirst().orElseThrow().canonicalUtf8());
  }
  static Object invoke(Class<?> c,String name,Class<?>[] types,Object target,Object...args)throws Exception {
    Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);try{return m.invoke(target,args);}catch(InvocationTargetException e){if(e.getCause() instanceof Exception x)throw x;throw e;}
  }
  static ObjectNode read(Path p)throws Exception {byte[] b=Files.readAllBytes(p);driverReadBytes+=b.length;return (ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(b));}
  static ObjectNode decode(ObjectNode row,String key)throws Exception {
    byte[] b=Base64.getDecoder().decode(row.path(key+"Utf8Base64").asText());
    if(!hash(b).equals(row.path(key+"Sha256").asText()))throw new IllegalStateException("Transport drift: "+key);
    return (ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(b));
  }
  static String valueHash(JsonNode x)throws Exception {return hash(JSON.encodeCanonical(x).copyToByteArray());}
  static String hash(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
  static void check(String label,boolean pass){CHECKS.addObject().put("name",label).put("pass",pass);if(!pass)throw new IllegalStateException(label);}
  static void write(String file,JsonNode x)throws Exception{Files.write(out.resolve(file),JSON.encodeCanonical(x).copyToByteArray());}
  static String rootLabel(Path p){return p.startsWith(root)?root.relativize(p).toString():p.getFileName().toString();}
}
