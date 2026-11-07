"""All actual stage contracts with neutral, non-business-answer fixtures."""
import copy,json
import adapter as p
meta,source,_=p.assemble();tests=p.load('business_contract_fixture',p.HERE/'test_business_first.py');oldtests=p.load('old_contract_fixture',p.P.HERE/'test_local_first.py')
a=tests._legacy_a(oldtests,meta);a['stage']='MAIN_BUSINESS';d=p.derive_a(a,meta);owner=p.work_tasks(a,meta)[0]['taskRef']
b=copy.deepcopy(p.read(p.P.HERE/'neutral-fixtures.json')['B']);b['stage']='BUSINESS_DETAILS_AND_RULES';b.pop('sameTypeCorrespondences')
b['correspondenceResults']={c['taskRef']:{'decision':'UNRESOLVED','reason':'neutral fixture','factIndices':[0]} for c in p.correspondence_tasks(a,meta)}
b['sourceBindings']=[{'localId':'B.binding','bindingKind':'QUERY_RESULT','scope':'QUERY','expression':'neutral.qty','anchorFactIndex':0,'factIndices':[0]}]
b['ontology']['rules']=[];b['ruleQuantitySlots']=[];b['categoryDisposition']['rules']={'status':'INCOMPLETE','reason':'neutral fixture'}
for result in b['handoffResults'].values():
 for assertion in result['assertions']:
  assertion.pop('direction');assertion.pop('optional');assertion.update(referenceOwnerRole='CURRENT',optionality='UNKNOWN',selectionFactIndices=[0],assignmentFactIndices=[0],persistenceFactIndices=[0])
s=p.schema_for('B',meta,a)
def plain(v):
 if '$ref' in v:return plain(s['$defs'][v['$ref'].split('/')[-1]])
 if 'const' in v:return v['const']
 if 'enum' in v:return v['enum'][0]
 if 'anyOf' in v:return plain(next((i for i in v['anyOf'] if i.get('type')=='null'),v['anyOf'][0]))
 if v.get('type')=='object':return {k:plain(x) for k,x in v['properties'].items()}
 if v.get('type')=='array':return [plain(v['items'])] if v.get('minItems',0) else []
 if v.get('pattern','').startswith('^F'):return 'F0'
 return {'string':'neutral fixture','integer':0,'boolean':False,'null':None}.get(v.get('type'))
for category,definition in [('identityCandidates','identityCandidate'),('properties','property'),('actions','action'),('rules','rule')]:
 v=p.legacy(plain(s['$defs'][definition]));v.update(localId='B.'+category,ownerTaskRef=owner,targetObjectRef='B.detail',factIndices=[0])
 if category=='rules':v['predicate']={'operator':'EQ','operands':[{'kind':'BINDING','bindingRef':'B.binding'},{'kind':'CONSTANT','value':'0'}],'conditionRefs':[],'sourceExpression':'neutral.qty == 0','gap':None,'resultBindingRef':None}
 b['ontology'][category]=[v];b['categoryDisposition'][category]={'status':'PROVIDED','reason':'neutral fixture'}
example=copy.deepcopy(d['entities'][0]['definition']);b['additionalEntities']=[{'localId':'B.detail','name':'neutral related record','definition':example,'ownerTaskRef':owner}]
b['ruleQuantitySlots']=[{'localId':'B.slot','ruleRef':'B.rules','bindingRef':'B.binding','ownerTaskRef':owner,'meaning':'neutral fixture','grain':'neutral fixture','unit':'neutral fixture','factIndices':[0]}]
c=copy.deepcopy(p.read(p.P.HERE/'neutral-fixtures.json')['C']);c['stage']='OBSERVATIONS_AND_CALCULATIONS';c['ontology'].pop('rules');c['categoryDisposition'].pop('rules');c['sourceBindings']=[]
for category in ['dimensions','measures']:
 for record in c['ontology'][category]:
  record.pop('objectRefs' if category=='measures' else 'observedObjectRef');record.update(ownerTaskRef=owner,targetObjectRef='B.detail')
for record in c['ontology']['metrics']:record['skeletonRef']='P1'
measure=c['ontology']['measures'][0];measure['sourceBindingRefs']=['B.binding'];measure['expression']['operands'][0]['bindingRef']='B.binding';c['valueStages'][0]['bindingRef']='B.binding'
c['ruleQuantityBindings']=[{'slotRef':'B.slot','measureRef':'C.measure','factIndices':[0]}]
fixtures={'A':a,'B':b,'C':c};report={}
for stage,response,prior in [('A',a,None),('B',b,a),('C',c,{'A':a,'B':b})]:
 schema=p.schema_for(stage,meta,prior);visible=p.visible(response)
 errors=p.BASE.owned().FLOW.V5.V4.BASE._ajv_validate(schema,visible);checks=p.check(stage,response,meta,prior)
 report[stage]={'schemaErrors':errors,'explicitIssues':checks}
 assert not errors and not checks,(stage,errors,checks)
 data,active,request,_,measurement=p.build_request(stage,meta,source,prior)
 parsed,inspection,derived=p.evaluate(stage,p.encoded(visible).encode(),data,active)
 assert inspection['structureValid'] and parsed==visible and derived is not None
 report[stage]['samePortEvaluationValid']=True
p.write(p.HERE/'neutral-fixtures.json',fixtures);p.write(p.HERE/'neutral-report.json',report);print(json.dumps(report,ensure_ascii=False,indent=2))
