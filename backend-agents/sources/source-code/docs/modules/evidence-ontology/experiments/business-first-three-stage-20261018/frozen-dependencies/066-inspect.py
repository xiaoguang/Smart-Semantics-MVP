"""Direct experiment checks and diagnostic projection; never repairs model answers."""
import collections,copy,hashlib,importlib.util,json,sys
from pathlib import Path
HERE=Path(__file__).resolve().parent
def load(name,p):
 s=importlib.util.spec_from_file_location(name,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
build=load('thin_semantic_build',HERE/'build.py')
owned=build.load('thin_semantic_owned',HERE.parent/'source-owned-facts-20261017/owned_adapter.py')
read=build.read;write=build.write;validate=owned.FLOW.V5.V4.BASE._ajv_validate
def preflight(stage):
 p=HERE/'prepared'/stage;meta=read(p/'input-canonical.json');schema=read(p/'response-schema.json');coverage=read(p/'source-coverage.json');original=read(build.ORIGINAL)
 assert set(coverage)=={b['bodyRef'] for b in original['bodies']}
 for b in original['bodies']:
  for s in coverage[b['bodyRef']]['segments']:assert build.utf16_slice(b['exactText'],s['start'],s['end'])==s['text']
  if not b['bodyRef'].startswith('B_RECOVERED_'):assert len(coverage[b['bodyRef']]['segments'])==1 and coverage[b['bodyRef']]['segments'][0]['text']==b['exactText']
 oldscopes={s['scopeRef']:s for s in original['sourceDistinctionScopes']}
 for s in meta['sourceScopes']:
  expected=build.strip_quotes(oldscopes[s['scopeRef']]);olduses=expected.pop('useRefs');expected.pop('supportFactIndices',None)
  assert {k:v for k,v in s.items() if k!='factIndices'}==expected
  assert s['factIndices']==[next(f['index'] for f in original['sourceFacts'] if f['useRef']==u) for u in olduses]
 for scope in oldscopes.values():
  for k in scope.get('knownUnsupported',[])+scope.get('literalAssignments',[]):
   if 'start' in k:assert any(s['start']<=k['start'] and s['end']>=k['end'] for s in coverage[k['bodyRef']]['segments']),('Assignment not shown',k)
 links={r[0]:dict(zip(meta['connections']['columns'],r)) for r in meta['connections']['rows']}
 original_uses={u['useRef']:u for u in original['uses']};original_units={u['materialRef']:u for u in original['sourceUnits']}
 for c in original['contextLinks']:
  assert links[c['linkRef']]['arguments']==c['argumentBindings']
  assert links[c['linkRef']]['state']==c['resolution']
  expected=[f['index'] for f in original['sourceFacts'] if original_uses[f['useRef']]['materialRef'] in c['supportMaterialRefs']]
  assert links[c['linkRef']]['supportFactIndices']==expected
 identities={r[0]:r[1] for r in meta['sourceCatalog']['rows']}
 for f,row in zip(original['sourceFacts'],meta['navigation']['rows']):
  use=original_uses[f['useRef']];unit=original_units[use['materialRef']]
  assert row[4]==use['executionContext']
  assert identities[row[0]][row[1]]==[unit['logicalIdentity'],unit['kind'],unit['availability']]
 for task in meta['handoffTasks']:
  item=next(i for i in meta['readingItems'] if i['readingItemRef']==task['readingItemRef'])
  assert item['relatedSources'],('Missing local source navigation',item['readingItemRef'])
 assert 'B302' in next(i for i in meta['readingItems'] if i['readingItemRef']=='I26')['relatedSources']
 assert 'B307' in next(i for i in meta['readingItems'] if i['readingItemRef']=='I28')['relatedSources']
 assert 'NON_LITERAL_ASSIGNMENT' not in build.encoded(meta)
 assert not any(k in meta for k in ('uses','sourceUnits','sourceFacts','technicalGaps','sourceDistinctionScopes'))
 a=copy.deepcopy(read(build.OLD/'business/A/response-parsed.json'))
 for o in a['scopeObservations'].values():o['gaps']=[]
 a['unknowns']=[]
 a_schema=build.schema_for('A',meta);assert not validate(a_schema,a)
 b_schema=build.schema_for('B',meta,a)
 empty_ontology={k:[] for k in build.CATEGORIES}
 unknown={'decision':'UNRESOLVED','reason':'zero-model schema fixture','factIndices':[],'limitations':[]}
 fixture={'taskRef':'T116','stage':'LOCAL_SEMANTIC_MODELING','scopeResults':{s['scopeRef']:{'entityDecision':copy.deepcopy(unknown),'sameAsScopeRefs':[],'ontology':copy.deepcopy(empty_ontology),**{k:[] for k in build.AUX}} for s in meta['sourceScopes']},'additionalEntities':[],'handoffResults':{t['sourceScopeRef']:{'decision':'UNRESOLVED','reason':'zero-model schema fixture','factIndices':[],'limitations':[]} for t in meta['handoffTasks']},'categoryDisposition':{k:{'status':'INCOMPLETE','reason':'zero-model schema fixture'} for k in build.CATEGORIES},'scopeAssessment':read(build.OLD/'business/B/response-parsed.json')['scopeAssessment']}
 assert not validate(b_schema,fixture),validate(b_schema,fixture)
 first=next(iter(fixture['scopeResults']));bad=copy.deepcopy(fixture);del bad['scopeResults'][first];assert validate(b_schema,bad)
 bad=copy.deepcopy(fixture);bad['scopeResults'][first]['entityDecision']={'decision':'SAME_ENTITY','representativeScopeRef':first};assert validate(b_schema,bad)
 bad=copy.deepcopy(fixture);bad['scopeResults']['extra']=bad['scopeResults'][first];assert validate(b_schema,bad)
 if stage=='B':assert meta['observationStageResult']==read(HERE/'business/A/response-parsed.json')
 # Baseline fails these exact new goals; it remains immutable and was not sent.
 old_schema=read(build.OLD/'business/B/response-schema.json')
 red={'singleNavigation':not any(k in original for k in ('uses','sourceUnits','sourceFacts')),'analyzerRegistrationAbsent':not any(s.get('knownUnsupported') for s in original['sourceDistinctionScopes']),'localDefinitionWithoutForwarding':'scopeSame' not in old_schema['$defs'],'localNineCategories':'localOntology' in old_schema['$defs'],'runtimeUnknownObligationAbsent':'runtimeUnknowns' not in build.encoded(old_schema)}
 assert all(v is False for v in red.values())
 report={'approvedForOneTask':True,'stage':stage,'zeroModelChecks':{'all413SourceRecords':True,'all54ReadingItems':len(meta['readingItems'])==54,'all63ScopesAndTypeConditions':len(meta['sourceScopes'])==63,'everyDynamicAndLiteralAssignmentShown':True,'connectionStateAndArgumentsUnchanged':True,'noAnalyzerRegistrations':True,'singleNavigation':True,'positiveSchemaFixture':True,'missingScopeRejected':True,'extraScopeRejected':True,'sameEntityForwardingRejected':True,'fixtureNeverInInput':True},'baselineRedGoals':red,'providerSchemaErrors':owned.FLOW.V5._provider_schema_errors(schema),'limits':'These prove source/contract properties, not business meaning.'}
 write(p/'preflight.json',report);print(json.dumps(report,ensure_ascii=False,indent=2))
def inspect(stage):
 out=HERE/'business'/stage;meta=read(out/'input-canonical.json');schema=read(out/'response-schema.json')
 answer=owned.FLOW.V5.parse_response((out/'response.txt').read_text());write(out/'response-parsed.json',answer)
 errors=validate(schema,answer);issues=[]
 if stage=='A':
  for k,v in answer.get('scopeObservations',{}).items():
   if v['status']=='OBSERVED' and not v['subjects']:issues.append({'kind':'OBSERVED_WITHOUT_SUBJECT','scope':k})
  report={'contractValid':not errors and not issues,'schemaErrors':errors,'explicitIssues':issues,'scopeCount':len(answer.get('scopeObservations',{})),'readingReviewCount':len(answer.get('readingReviews',{})),'subjectCount':sum(len(v['subjects']) for v in answer.get('scopeObservations',{}).values()),'semanticAdmission':'REQUIRES_SOURCE_REVIEW'}
 else:
  if errors:
   report={'contractValid':False,'schemaErrors':errors,'semanticAdmission':'NOT_ADMITTED'};write(out/'inspection.json',report);print(json.dumps(report,ensure_ascii=False,indent=2));return
  definitions={};ontology={k:[] for k in build.CATEGORIES};aux={k:[] for k in build.AUX};a=meta['observationStageResult'];same=[]
  for sid,result in answer['scopeResults'].items():
   d=result['entityDecision']
   if d['decision']=='DEFINE':
    name=a['scopeObservations'][sid]['subjects'][0]['businessLabel'] if d['nameDecision']=='RETAIN' else d['proposedName']
    definitions[sid]={'name':name,**copy.deepcopy(d['definitionBody'])}
   for target in result['sameAsScopeRefs']:same.append({'from':sid,'to':target})
   for k in build.CATEGORIES:ontology[k].extend(result['ontology'][k])
   for k in build.AUX:aux[k].extend(result[k])
  for e in answer['additionalEntities']:
   if e['localId'] in definitions:issues.append({'kind':'DUPLICATE_ENTITY','ref':e['localId']})
   definitions[e['localId']]=copy.deepcopy(e['definition'])
  for e in same:
   if e['from'] not in definitions or e['to'] not in definitions:issues.append({'kind':'SAME_WITHOUT_LOCAL_DEFINITION',**e})
  handoffs=[]
  for t in meta['handoffTasks']:
   h=answer['handoffResults'][t['sourceScopeRef']]
   if h['decision']!='ESTABLISHED':continue
   for i,r in enumerate(h['relations']):
    rev=r['direction']=='SOURCE_TO_CURRENT';f=t['sourceScopeRef'] if rev else t['currentScopeRef'];to=t['currentScopeRef'] if rev else t['sourceScopeRef']
    if f not in definitions or to not in definitions:issues.append({'kind':'HANDOFF_ENDPOINT_MISSING','source':t['sourceScopeRef']})
    handoffs.append({'localId':'handoff.'+str(len(handoffs)),'fromEntityRef':f,'toEntityRef':to,**r})
  tables={k:{r['localId'] for r in v if 'localId' in r} for k,v in {**ontology,**aux}.items()}
  for k,v in {**ontology,**aux}.items():
   ids=[r['localId'] for r in v if 'localId' in r]
   if len(ids)!=len(set(ids)):issues.append({'kind':'DUPLICATE_LOCAL_ID','category':k})
  targets={'measureRef':'measures','measureRefs':'measures','leftQuantityRef':'measures','rightQuantityRef':'measures','quantityRef':'measures','metricRef':'metrics','dimensionRefs':'dimensions','comparisonRefs':'quantityComparisons','conditionRefs':'conditions','filterConditionRefs':'conditions','applicableConditionRefs':'conditions','childConditionRefs':'conditions','typeDiscriminatorConditionRefs':'conditions','propertyRefs':'properties','actionRefs':'actions','ruleRefs':'rules','stageRefs':'valueStages','sourceBindingRefs':'sourceBindings','selfBindingRefs':'sourceBindings','directInputBindings':'sourceBindings','bindingRef':'sourceBindings'}
  entity_fields={'baseObjectRef','objectRef','ownerObjectRef','fromEntityRef','toEntityRef','observedObjectRef','objectRefs','participantObjectRefs'}
  def walk(v,path=''):
   if isinstance(v,dict):
    for k,x in v.items():
     where=path+'/'+k
     if k in targets and x is not None:
      for n in x if isinstance(x,list) else [x]:
       if n not in tables.get(targets[k],set()):issues.append({'kind':'UNDEFINED_TYPED_REF','path':where,'ref':n,'category':targets[k]})
     if k in entity_fields:
      for n in x if isinstance(x,list) else [] if x is None else [x]:
       if n not in definitions:issues.append({'kind':'UNDEFINED_ENTITY_REF','path':where,'ref':n})
     if (k=='factIndices' or k.endswith('FactIndices')) and isinstance(x,list) and any(not isinstance(n,int) or not 0<=n<843 for n in x):issues.append({'kind':'FACT_INDEX_RANGE','path':where})
     walk(x,where)
   elif isinstance(v,list):
    for i,x in enumerate(v):walk(x,path+'/'+str(i))
  walk(answer)
  original=read(build.ORIGINAL);use={u['useRef']:u for u in original['uses']};facts=original['sourceFacts'];derived={}
  for k in ['sourceBindings','valueStages']:
   derived[k]=[]
   for r in aux[k]:
    n=r['anchorFactIndex'];u=use[facts[n]['useRef']]
    derived[k].append({**r,'useRef':u['useRef'],'materialRef':u['materialRef'],'executionContext':u['executionContext']})
  counts={k:len(v)+(len(handoffs) if k=='relations' else 0) for k,v in ontology.items()}
  for k,c in counts.items():
   if answer['categoryDisposition'][k]['status']=='PROVIDED' and not c:issues.append({'kind':'CATEGORY_CLAIM_WITHOUT_CONTENT','category':k})
  projection={'definitions':definitions,'sameTypeSuggestions':same,'ontology':ontology,'handoffRelations':handoffs,'auxiliary':aux,'derivedLocations':derived,'sourceScopes':meta['sourceScopes'],'semanticAdmission':'NOT_ADMITTED_PENDING_SOURCE_REVIEW'}
  write(out/'program-derived.json',projection)
  report={'contractValid':not errors,'schemaErrors':errors,'actualDefinitions':len(definitions),'decisions':dict(collections.Counter(r['entityDecision']['decision'] for r in answer['scopeResults'].values())),'ontologyCounts':counts,'auxiliaryCounts':{k:len(v) for k,v in aux.items()},'handoffTasksEstablished':sum(h['decision']=='ESTABLISHED' for h in answer['handoffResults'].values()),'handoffAssertions':len(handoffs),'explicitIssues':issues,'categoryDisposition':answer['categoryDisposition'],'semanticAdmission':'REQUIRES_SOURCE_REVIEW','inspectionLimits':'Named reference families and explicit structure only, not arbitrary meaning/units/branch proof.'}
 write(out/'inspection.json',report);print(json.dumps(report,ensure_ascii=False,indent=2))
if __name__=='__main__':
 if sys.argv[1]=='preflight':preflight(sys.argv[2])
 else:inspect(sys.argv[1])
