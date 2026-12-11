package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.*;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Local fake child processes only; consumes outputs of the existing actual preparation fixture. */
final class FreshTechnicalBusinessCliFixture {
  private static final ObjectMapper JSON = new ObjectMapper();
  static void verify(Path root, Path runStore, Path preparations, Path technicalConfig,
      Path technicalPolicy, AnalysisRunId materialRun, SelectedSourceBasis basis,
      CodeReadingMaterialSet materials, AnalysisRunId wrongProductRun, String serviceTier) throws Exception {
    boolean fast = "fast".equals(serviceTier);
    Path work = Files.createDirectory(root.resolve("business-handoff"));
    var owner = new SourceAnalysisModelJobsConfigurationTest();
    owner.temporaryDirectory = work;
    var toolsMethod = owner.getClass().getDeclaredMethod("toolFixture"); toolsMethod.setAccessible(true);
    Object tools = toolsMethod.invoke(owner);
    var yamlMethod = owner.getClass().getDeclaredMethod("configYaml",tools.getClass(),String.class); yamlMethod.setAccessible(true);
    ObjectNode config = (ObjectNode) new ObjectMapper(new YAMLFactory()).readTree((String) yamlMethod.invoke(owner,tools,""));
    config.put("schemaVersion","repository-run-config-v4");
    config.putObject("source").put("kind","PREPARED_SOURCE").put("preparationRunId",basis.preparedSource().publication().address().runId().value());
    ((ObjectNode)config.path("paths")).put("runStore",runStore.toString()).put("captureWorkspace",preparations.toString());
    ((ObjectNode)config.path("inputs")).remove(List.of("flowProfile","capsuleProfile"));
    ((ObjectNode)config.path("technical")).remove(List.of("flow","capsule"));
    ((ObjectNode)config.path("technical")).putObject("readingMaterials")
        .put("maxPacketUtf8Bytes",materials.header().profile().maxPacketUtf8Bytes())
        .put("maxEntriesPerPacket",materials.header().profile().maxEntriesPerPacket());
    ((ObjectNode)config.path("business")).remove("material");
    config.put("inputPolicyRegistry",technicalPolicy.toAbsolutePath().toString());
    Path journal = work.resolve("journal");
    var budgetStore = new PrivateModelJobResultStore(journal,materialRun,"configured-reading");
    String sourceSha = SourceAnalysisExecution.sha256(new CanonicalJsonCodec().encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)).copyToByteArray());
    var budget = budgetStore.bindOntologyReadingBudget(sourceSha,materials.coverage().stream().map(CodeReadingMaterialSet.EntryCoverage::entryId).sorted().toList(),2000,6);
    budgetStore.ontologyReadingBudget(budget);
    Path fake = work.resolve("fake-codex");
    Path args = work.resolve("arguments");
    Files.writeString(fake,"""
        #!/usr/bin/python3
        import json,sys,pathlib
        args=sys.argv[1:]
        capture=pathlib.Path(%s)
        with open(capture.with_suffix('.child'),'a') as f: f.write(json.dumps(args)+'\\n')
        if args[:2]==['login','status']:
            print('Logged in using ChatGPT'); sys.exit(0)
        if args==['--version']:
            print('codex-cli fixture'); sys.exit(0)
        with open(capture,'a') as f: f.write(json.dumps(args)+'\\n')
        schema=json.load(open(args[args.index('--output-schema')+1]))
        prompt=sys.stdin.read()
        props=schema['properties']
        def neutral(spec):
            if '$ref' in spec:
                value=schema
                for part in spec['$ref'].split('/')[1:]: value=value[part]
                return neutral(value)
            if 'const' in spec: return spec['const']
            if 'enum' in spec: return spec['enum'][0]
            if spec.get('type')=='object': return {k:neutral(v) for k,v in spec['properties'].items()}
            if spec.get('type')=='array': return [neutral(spec['items']) for _ in range(spec.get('minItems',0))]
            if spec.get('type')=='boolean': return False
            if spec.get('type') in ['number','integer']: return spec.get('minimum',0)
            return 'fixture'
        if 'activities' in props:
            shape=props['activities']['items']['properties']
            activity={}
            for key,spec in shape.items():
                if spec.get('type')=='array': activity[key]=['fixture']*spec.get('minItems',0)
                elif key=='certainty': activity[key]='DIRECT_CODE_BEHAVIOR'
                else: activity[key]='fixture'
            activity['entryKeys']=shape['entryKeys']['items']['enum']
            activity['sourceRefs']=shape['sourceRefs']['items']['enum'][:1]
            result={'activities':[activity]}
            if 'unexplainedEntries' in props: result['unexplainedEntries']=[]
        elif 'activityDispositions' in props:
            ids=props['activityDispositions']['items']['properties']['activityId']['enum']
            result={'businessAreas':[],'aliases':[],'candidateProcesses':[],
                'activityDispositions':[{'activityId':i,'disposition':'STANDALONE','reason':'fixture'} for i in ids],
                'unresolvedQuestions':[]}
        else:
            data=json.loads(prompt.split('结构化输入：\\n',1)[1].split('\\n\\n只返回',1)[0])
            role=data.get('task')
            if role=='PROCESS_GLOBAL_ASSESSMENT':
                activity=schema['$defs']['globalActivityId']['enum'][0]
                result={'systemAssessment':{'description':'fixture','typeHypotheses':[],'businessHypotheses':[]},
                  'candidateChanges':[{'candidateLocalId':'fixture-candidate','name':'fixture selected reading',
                    'purpose':'verify sources','scope':'fixture only',
                    'activityUses':[{'activityId':activity,'role':'CORE','variant':'fixture'}],
                    'contextActivityIds':[],'investigationQuestions':['which code is the entry?']}],
                  'oldCandidateDecisions':[],'changedActivityDispositions':[]}
            elif role=='PROCESS_CANDIDATE_MATERIAL':
                directory=data['allFiles']
                columns=directory['columns']
                entry=next(row for row in directory['rows']
                    if row[columns.index('fileName')]=='Entry.java' and row[columns.index('lineCount')]>0)
                result={'candidateId':data['candidate']['candidateId'],
                  'initialReadingRequests':[{'kind':'FILE_RANGE','requestId':'entry-handler',
                    'fileKey':entry[columns.index('fileKey')],'startLine':1,
                    'endLine':min(11,entry[columns.index('lineCount')]),'reason':'verify frozen source'}]}
                span=props['initialReadingRequests']['items']
                shapes=span.get('anyOf',span.get('oneOf',[]))
                variant=next(item for item in shapes if item['properties']['kind'].get('const')=='FILE_RANGE'
                    or item['properties']['kind'].get('enum')==['FILE_RANGE'])
                reading=result['initialReadingRequests'][0]
                result['initialReadingRequests']=[{key:reading.get(key,reading.get('reason'))
                    for key in variant['properties']}]
            elif role=='PROCESS_BOUNDED_READING_CHECK':
                rprops=props['retainedReadingRecordIds']['items']
                result={'name':None,'purpose':None,'scope':None,
                  'activityUses':data['candidate']['activityUses'],'contextActivityIds':[],
                  'supplementaryRequests':[],'unresolvedQuestions':[],
                  'retainedReadingRecordIds':rprops.get('enum',[]),'selectionNotes':[],
                  'changedActivityDispositions':[]}
            elif 'processResult' in props:
                result={'processResult':data['actualWriting'],'corrections':[]}
            elif 'disposition' in props and 'processes' in props:
                if 'actualDraft' in data:
                    result=data['actualDraft']
                else:
                    candidate=data['candidate']
                    activity=candidate['activityUses'][0]['activityId']
                    packet=data['readingPacket']
                    statement=next(row['statementRef'] for row in packet['statementDirectory']
                        if row['activityId']==activity)
                    source=next(row['ref'] for row in packet['sourceExcerpts'] if 'orderService.list()' in row['snippet'])
                    result={'disposition':'RECONSTRUCTED','reason':'fixture reviewed source','processes':[{
                        'processLocalId':'fixture-process','name':candidate['name'],'purpose':candidate['purpose'],
                        'scope':candidate['scope'],'participants':['operator'],'businessObjects':['order'],
                        'activityUses':[{'useLocalId':'use-entry','activityId':activity,'role':'CORE',
                           'variant':'fixture','statementRefs':[statement],'sourceRefs':[source]}],
                        'stages':[{'order':1,'name':'Read orders','narrative':'The handler calls the listing service.',
                           'activityUseLocalIds':['use-entry'],'entryConditions':[],'actions':['List orders'],
                           'stateChanges':[],'rejectionConditions':[],'outcomes':['Order list'],
                           'transitions':[],'certainty':'CONFIRMED','statementRefs':[statement],'sourceRefs':[source]}],
                        'branches':[],'businessRules':[],'endResults':['Order list'],
                        'supportActivityUseLocalIds':[],'knowledgeItems':[],'pendingConnections':[]}]}
            elif 'processDecisions' in props:
                result={'businessAreas':data['businessAreas'],'processDecisions':[
                    {'processId':process['processId'],'disposition':'KEEP','targetProcessId':None,'reason':'fixture'}
                    for process in data['processes']],
                    'processRelations':[],'pendingConfirmations':[]}
            else:
                result=neutral(schema)
        if 'activities' in props and capture.with_suffix('.partial').exists():
            result={'activities':[]}
            if 'unexplainedEntries' in props:
                result['unexplainedEntries']=props['unexplainedEntries']['items']['enum']
        raw='  '+json.dumps(result,indent=2)+'\\n'
        if capture.with_suffix('.malformed').exists(): raw='  { malformed provider output \\n'
        pathlib.Path(args[args.index('--output-last-message')+1]).write_text(raw)
        with open(capture.with_suffix('.raw'),'a') as f: f.write(json.dumps(raw)+'\\n')
        """.formatted(JSON.writeValueAsString(args.toString())));
    assertThat(fake.toFile().setExecutable(true,true)).isTrue();
    ObjectNode jobs = ((ObjectNode)config.path("sourceAnalysis")).putObject("modelJobs");
    jobs.put("maxConcurrentJobs",6).put("journalDirectory",journal.toString()).put("outputDirectory",work.resolve("output").toString());
    ObjectNode binding=jobs.putObject("readingBudget").put("cohortId",budget.cohortId()).put("sourceBasisSha256",sourceSha).put("maxStarts",2000).put("maxConcurrency",6);
    var entryIds = binding.putArray("entryIds"); budget.entryIds().forEach(entryIds::add);
    var provider=jobs.putObject("providers").putObject("fixture");
    provider.put("kind","codexSubscription").put("quotaScope","fixture").put("executable",fake.toString())
        .put("model","gpt-6.1-terra").put("reasoningEffort","high").put("serviceTier",serviceTier).put("maxConcurrentJobs",6);
    provider.putObject("auth").put("mode","chatgpt").put("codexHomeEnv","B123_FAKE_HOME");
    provider.putObject("capacity").put("contextWindowTokens",256000).put("providerOverheadTokens",8000)
        .put("reasoningReserveTokens",24000).put("tokenAccounting","UTF8_BYTE_ESTIMATE");
    ObjectNode routing=jobs.putObject("routing");
    for(String route:ModelJobsConfiguration.ROUTES)routing.putArray(route).add("fixture");
    Path configFile=work.resolve("business.json"); Files.write(configFile,new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    RepositoryRunConfiguration.load(configFile); // Diagnose fixture configuration before any child/provider.
    Path home=Files.createDirectory(work.resolve("home"));
    var unbudgeted = config.deepCopy();
    ((ObjectNode) unbudgeted.at("/sourceAnalysis/modelJobs")).remove("readingBudget");
    Path unbudgetedFile = work.resolve("unbudgeted.json");
    Files.write(unbudgetedFile, new CanonicalJsonCodec().encodeCanonical(unbudgeted).copyToByteArray());
    Result rejectedBudget = cli(work, unbudgetedFile, home, "execute-step", "--target", "flow-interpretation",
        "--material-run", materialRun.value(), "--technical-config", technicalConfig.toString());
    assertThat(rejectedBudget.exit()).isEqualTo(2);
    assertThat(rejectedBudget.err()).contains(
        fast ? "FAST_READING_SHARED_BUDGET_REQUIRED" : "NORMAL_READING_SHARED_BUDGET_REQUIRED");
    assertThat(args).doesNotExist();
    if (!fast) {
      ((ObjectNode) unbudgeted.at("/sourceAnalysis/modelJobs/providers/fixture")).remove("serviceTier");
      Path unspecifiedFile = work.resolve("unspecified-tier.json");
      Files.write(unspecifiedFile, new CanonicalJsonCodec().encodeCanonical(unbudgeted).copyToByteArray());
      Result rejectedTier = cli(work, unspecifiedFile, home, "execute-step", "--target",
          "flow-interpretation", "--material-run", materialRun.value(),
          "--technical-config", technicalConfig.toString());
      assertThat(rejectedTier.exit()).isEqualTo(2);
      assertThat(rejectedTier.err()).contains("FRESH_READING_FAST_SHARED_BUDGET_REQUIRED");
      assertThat(args).doesNotExist();
    }
    Result wrongPublication=cli(work,configFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",materials.header().persistencePublication().address().runId().value(),"--technical-config",technicalConfig.toString());
    assertThat(wrongPublication.exit()).isEqualTo(2);
    assertThat(wrongPublication.err()).contains("TECHNICAL_MATERIAL_PUBLICATION_CONTRACT_MISMATCH");
    assertThat(args).doesNotExist();
    Result wrongProduct=cli(work,configFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",wrongProductRun.value(),"--technical-config",technicalConfig.toString());
    assertThat(wrongProduct.exit()).isEqualTo(2);
    assertThat(wrongProduct.err()).contains("TECHNICAL_MATERIAL_PUBLICATION_CONTRACT_MISMATCH");
    assertThat(args).doesNotExist();
    ObjectNode wrongSource=config.deepCopy();
    ((ObjectNode)wrongSource.path("source")).put("preparationRunId","analysis-run:"+"e".repeat(64));
    Path wrongSourceFile=work.resolve("wrong-source.json");
    Files.write(wrongSourceFile,new CanonicalJsonCodec().encodeCanonical(wrongSource).copyToByteArray());
    Result invalidLineage=cli(work,wrongSourceFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString());
    assertThat(invalidLineage.exit()).isEqualTo(2);
    assertThat(invalidLineage.err()).contains("SOURCE_BASIS_MISMATCH");
    assertThat(args).doesNotExist();
    Result activity=cli(work,configFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString());
    assertThat(activity.exit()).as(activity.err()+activity.out()).isZero();
    String batch=activity.out().lines().filter(s->s.startsWith("modelBatchId=")).findFirst().orElseThrow().substring("modelBatchId=".length());
    try (RunStoreHandle store=RunStoreBootstrap.open(runStore)) {
      AnalysisRunOutput output=RunStoreBootstrap.reopenAnalysisRunOutput(store,AnalysisRunId.parse(batch)).orElseThrow();
      assertThat(output.sourceRunId()).isEqualTo(basis.preparedSource().publication().address().runId());
      assertThat(output.readingMaterialCheckpoint().address().runId()).isEqualTo(materialRun);
      assertThat(output.activityCheckpoint().address().runId()).isEqualTo(AnalysisRunId.parse(batch));
      var reopened=new org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationCheckpointReader(
          SourceAnalysisExecution.moduleArtifacts(RepositoryRunConfiguration.load(configFile),store)).reopen(output.activityCheckpoint());
      assertThat(reopened.packetCompletion().orElseThrow()).hasSize(materials.packets().size());
      assertThat(reopened.coverage()).extracting(v->v.entryId()).containsExactlyInAnyOrderElementsOf(
          materials.coverage().stream().map(CodeReadingMaterialSet.EntryCoverage::entryId).toList());
    }
    byte[] beforeCapacityConfig = Files.readAllBytes(configFile);
    byte[] beforeCapacityArguments = Files.readAllBytes(args);
    Path childTrace = args.resolveSibling("arguments.child");
    byte[] beforeCapacityChildTrace = Files.readAllBytes(childTrace);
    JsonNode beforeCapacityBudget = budgetStore.ontologyReadingBudget(budget);
    List<Path> beforeCapacityRuns;
    try (var paths = Files.list(runStore.resolve("runs"))) {
      beforeCapacityRuns = paths.sorted().toList();
    }
    Result capacity = cli(work,configFile,home,"execute-step","--target","repository-knowledge",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString(),
        "--activity-model-batch",batch,"--process-preflight");
    assertThat(capacity.exit()).as(capacity.err()+capacity.out()).isZero();
    JsonNode preflight = JSON.readTree(capacity.out()).path("capacityPreflight");
    assertThat(preflight.path("catalogShards").asInt()).isPositive();
    assertThat(preflight.path("maximumPhysicalStarts").asLong()).isGreaterThanOrEqualTo(10);
    assertThat(preflight.path("preDispatchRequests")).isNotEmpty();
    assertThat(Files.readAllBytes(configFile)).containsExactly(beforeCapacityConfig);
    assertThat(Files.readAllBytes(args)).containsExactly(beforeCapacityArguments);
    assertThat(Files.readAllBytes(childTrace)).containsExactly(beforeCapacityChildTrace);
    assertThat(budgetStore.ontologyReadingBudget(budget)).isEqualTo(beforeCapacityBudget);
    try (var paths = Files.list(runStore.resolve("runs"))) {
      assertThat(paths.sorted().toList()).isEqualTo(beforeCapacityRuns);
    }
    Result mutatingPreflight = cli(work,configFile,home,"execute-step","--target","repository-knowledge",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString(),
        "--activity-model-batch",batch,"--process-preflight","--run",batch);
    assertThat(mutatingPreflight.exit()).isEqualTo(2);
    assertThat(mutatingPreflight.err()).contains("ARGUMENTS_INVALID");
    Result process=cli(work,configFile,home,"execute-step","--target","repository-knowledge",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString(),"--activity-model-batch",batch);
    assertThat(process.exit()).as(process.err()+process.out()).isZero();
    assertThat(process.out()).contains("lifecycleState=FINISHED");
    String processBatch=process.out().lines().filter(v->v.startsWith("modelBatchId=")).findFirst().orElseThrow().substring("modelBatchId=".length());
    try (var paths = Files.list(journal)) {
      JsonNode execution = paths.filter(path -> path.getFileName().toString().startsWith("model-job-execution-"))
          .map(path -> { try { return JSON.readTree(path.toFile()); }
            catch(java.io.IOException e) { throw new java.io.UncheckedIOException(e); } })
          .filter(record -> processBatch.equals(record.path("modelBatchId").asText()))
          .findFirst().orElseThrow();
      assertThat(execution.path("processReadingContract").asText()).isEqualTo("global-assessment-with-candidate-material");
      assertThat(execution.at("/processReadingProfile/maxModelInputBytes").asInt()).isPositive();
      assertThat(execution.at("/processReadingProfile/maxModelOutputBytes").asInt()).isPositive();
    }
    Result inspected=cli(work,configFile,home,"inspect","--run",processBatch);
    assertThat(inspected.exit()).as(inspected.err()).isZero();
    Result artifact=cli(work,configFile,home,"artifact","--run",processBatch,"--key","BUSINESS_PROCESSES_MARKDOWN","--max-bytes","1000000");
    assertThat(artifact.exit()).as(artifact.err()).isZero();
    int startsAtPublication = Files.readAllLines(args).size();
    for (String key : List.of("REPOSITORY_BUSINESS_PROCESS_CATALOG", "PROCESS_COVERAGE",
        "PROCESS_SOURCE_REFERENCES", "PROCESS_SOURCES_MARKDOWN")) {
      Result reopened = cli(work, configFile, home, "artifact", "--run", processBatch,
          "--key", key, "--max-bytes", "1000000");
      assertThat(reopened.exit()).as(reopened.err()).isZero();
      assertThat(reopened.out()).as(key).isNotBlank();
      if ("PROCESS_COVERAGE".equals(key)) {
        var coverage = JSON.readTree(reopened.out());
        assertThat(coverage.path("candidateDispositions").size()).isEqualTo(1);
        assertThat(coverage.at("/candidateDispositions/0/disposition").asText()).isEqualTo("RECONSTRUCTED");
      }
      if ("PROCESS_SOURCE_REFERENCES".equals(key)) {
        assertThat(reopened.out()).contains("fixture/Entry.java");
      }
    }
    assertThat(Files.readAllLines(args)).hasSize(startsAtPublication);
    Files.writeString(args.resolveSibling("arguments.partial"),"fixture");
    Result partial=cli(work,configFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString());
    assertThat(partial.exit()).as(partial.err()+partial.out()).isEqualTo(2);
    assertThat(partial.err()).contains("ACTIVITY_BATCH_PARTIAL");
    String partialBatch=partial.out().lines().filter(v->v.startsWith("modelBatchId=")).findFirst().orElseThrow().substring("modelBatchId=".length());
    int beforePartialProcess=Files.readAllLines(args).size();
    byte[] beforePartialChildTrace = Files.readAllBytes(childTrace);
    Result refusedPreflight = cli(work,configFile,home,"execute-step","--target","repository-knowledge",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString(),
        "--activity-model-batch",partialBatch,"--process-preflight");
    assertThat(refusedPreflight.exit()).isEqualTo(2);
    assertThat(refusedPreflight.err()).contains("PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT");
    assertThat(Files.readAllBytes(childTrace)).containsExactly(beforePartialChildTrace);
    Result rejected=cli(work,configFile,home,"execute-step","--target","repository-knowledge",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString(),"--activity-model-batch",partialBatch);
    assertThat(rejected.exit()).isEqualTo(2);
    assertThat(rejected.err()).contains("PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT");
    assertThat(Files.readAllLines(args)).hasSize(beforePartialProcess);
    Files.writeString(args.resolveSibling("arguments.malformed"), "fixture");
    Result malformed=cli(work,configFile,home,"execute-step","--target","flow-interpretation",
        "--material-run",materialRun.value(),"--technical-config",technicalConfig.toString());
    assertThat(malformed.exit()).isEqualTo(2);
    List<String> launches=Files.readAllLines(args);
    assertThat(launches).hasSizeGreaterThanOrEqualTo(4);
    for (String launch : launches) {
      var arguments = JSON.readTree(launch);
      assertThat(arguments.toString()).contains("gpt-6.1-terra");
      var tokens = new java.util.ArrayList<String>();
      arguments.forEach(argument -> tokens.add(argument.asText()));
      assertThat(tokens)
          .contains("service_tier=\"" + serviceTier + "\"")
          .containsSubsequence(fast ? "--enable" : "--disable", "fast_mode")
          .doesNotContainSequence(fast ? "--disable" : "--enable", "fast_mode");
    }
    assertThat(budgetStore.ontologyReadingBudget(budget).path("observedStarts").asInt()).isEqualTo(launches.size());
    assertThat(budgetStore.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(launches.size());
    assertThat(budgetStore.ontologyReadingBudget(budget).path("inFlight").asInt()).isZero();
    List<String> literal = Files.readAllLines(args.resolveSibling("arguments.raw")).stream()
        .map(line -> { try { return JSON.readTree(line).asText(); } catch(Exception e) { throw new RuntimeException(e); } }).toList();
    var saved = new java.util.ArrayList<String>();
    var roles = new java.util.HashSet<String>();
    try (var files=Files.walk(journal.resolve("model-jobs"))) {
      for (Path raw : files.filter(p -> p.getFileName().toString().equals("ontology-raw.json")).toList()) {
        byte[] bytes=java.util.Base64.getDecoder().decode(JSON.readTree(Files.readAllBytes(raw)).path("capturedUtf8Base64").asText());
        saved.add(new String(bytes,java.nio.charset.StandardCharsets.UTF_8));
        Path attempt=raw.getParent().resolve("provider-call/attempt-1");
        JsonNode observed=JSON.readTree(Files.readAllBytes(attempt.resolve("request.json")));
        JsonNode outcome=JSON.readTree(Files.readAllBytes(attempt.resolve("outcome.json")));
        assertThat(outcome.path("invocationId")).isEqualTo(observed.path("invocationId"));
        assertThat(outcome.path("binding")).isEqualTo(observed.path("binding"));
        JsonNode bound=observed.path("binding");
        roles.add(bound.path("kind").asText());
        assertThat(bound.path("physicalAttemptKey").asText()).isEqualTo(raw.getParent().getFileName().toString());
        assertThat(bound.path("cohortId").asText()).isEqualTo(budget.cohortId());
        Path ledger = journal.resolve("ontology-reading-budgets-v2").resolve(budget.cohortId());
        JsonNode reservation = JSON.readTree(Files.readAllBytes(ledger.resolve("starts/" + raw.getParent().getFileName() + ".json")));
        assertThat(reservation.path("logicalRequestKey")).isEqualTo(bound.path("logicalRequestKey"));
        assertThat(ledger.resolve("finished/" + raw.getParent().getFileName() + ".json")).exists();
        assertThat(bound.path("maxStarts").asInt()).isEqualTo(2000);
        assertThat(bound.path("maxConcurrency").asInt()).isEqualTo(6);
        Path journalFile=Path.of(bound.path("journalRequest").asText());
        JsonNode entry=JSON.readTree(Files.readAllBytes(journalFile));
        assertThat(entry.path("requestKey")).isEqualTo(bound.path("requestKey"));
        assertThat(entry.at("/request/taskKind")).isEqualTo(bound.path("kind"));
        assertThat(entry.at("/request/taskId")).isEqualTo(bound.path("taskKey"));
        if (saved.get(saved.size()-1).contains("malformed provider output")) {
          assertThat(entry.path("status").asText()).isEqualTo("STARTED");
        } else {
          byte[] canonical = new CanonicalJsonCodec().canonicalizeStrictJson(ImmutableBytes.copyOf(bytes)).copyToByteArray();
          assertThat(canonical).isNotEqualTo(bytes);
          assertThat(java.util.Base64.getDecoder().decode(entry.path("responseJsonBase64").asText())).isEqualTo(canonical);
        }
        assertThat(observed.at("/details/serviceTier").asText()).isEqualTo(serviceTier);
        assertThat(observed.at("/details/fastMode").asBoolean()).isEqualTo(fast);
        assertThat(outcome.at("/details/response/sha256").asText()).isEqualTo(SourceAnalysisExecution.sha256(bytes));
        assertThat(outcome.at("/details/response/actualBytes").asInt()).isEqualTo(bytes.length);
      }
    }
    assertThat(saved).containsExactlyInAnyOrderElementsOf(literal);
    assertThat(saved).anyMatch(value -> value.contains("malformed provider output"));
    assertThat(roles).contains("PROCESS_GLOBAL_ASSESSMENT", "PROCESS_CANDIDATE_MATERIAL",
        "PROCESS_BOUNDED_READING_CHECK");
  }
  private record Result(int exit,String out,String err) {}
  private static Result cli(Path work,Path config,Path home,String... arguments)throws Exception {
    var command=new java.util.ArrayList<String>(List.of(Path.of(System.getProperty("java.home"),"bin/java").toString(),
        "-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),SourceAnalysisCli.class.getName(),"--config",config.toString()));
    String declaration=System.getProperty("sourceanalysis.test.business-runtime-declaration");
    if(declaration!=null)command=new java.util.ArrayList<>(List.of(Path.of("bin/source-analysis").toAbsolutePath().toString(),"--config",config.toString()));
    command.addAll(List.of(arguments));
    Path out=Files.createTempFile(work,"out-",".txt"),err=Files.createTempFile(work,"err-",".txt");
    var builder=new ProcessBuilder(command).redirectOutput(out.toFile()).redirectError(err.toFile());
    builder.environment().put("B123_FAKE_HOME",home.toString());
    if(declaration!=null) {
      builder.environment().remove("SOURCE_ANALYSIS_CLASSPATH");
      builder.environment().put("SOURCE_ANALYSIS_JAVA_HOME",System.getProperty("java.home"));
      builder.environment().put("SOURCE_ANALYSIS_RUNTIME_DECLARATION",declaration);
      builder.environment().put("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256",SourceAnalysisExecution.sha256(Files.readAllBytes(Path.of(declaration))));
    }
    var process=builder.start();assertThat(process.waitFor(60,TimeUnit.SECONDS)).isTrue();
    return new Result(process.exitValue(),Files.readString(out),Files.readString(err));
  }
}
