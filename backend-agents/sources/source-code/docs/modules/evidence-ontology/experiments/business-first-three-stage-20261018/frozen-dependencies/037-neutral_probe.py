"""All three actual Schemas, including nonempty calculations; never business input."""
import copy,json
import adapter as p
tests=p.load('local_contract_test_data',p.HERE/'test_local_first.py')
meta,_,_=p.assemble();a=tests._a_answer(meta);local=p.derive_a(a,meta)
b={'taskRef':'T116','stage':'RELATIONS_AND_CORRESPONDENCES','ontology':{k:[] for k in p.A_CLASSES},
   'additionalEntities':[],'sameTypeCorrespondences':[],'conditions':[],'unknowns':[],'correctionRequests':[],
   'handoffResults':{t['sourceScopeRef']:{'decision':'UNRESOLVED','assertions':[],'reason':'neutral fixture','factIndices':[0]} for t in meta['handoffTasks']},
   'categoryDisposition':{k:{'status':'INCOMPLETE','reason':'neutral fixture'} for k in p.A_CLASSES}}
task=meta['handoffTasks'][0]
relation=copy.deepcopy(p.BASE.neutral_fixture('A',meta)['ontology']['relations'][0])
for key in ['localId','fromEntityRef','toEntityRef']:relation.pop(key)
relation['direction']='CURRENT_TO_SOURCE'
b['handoffResults'][task['sourceScopeRef']].update(decision='ESTABLISHED',assertions=[relation])
b['categoryDisposition']['relations']['status']='PROVIDED'
legacy=p.legacy_a(a,b,meta)
s=p.schema_for('C',meta,{'A':a,'B':b})

def plain(v):
 if '$ref' in v:return plain(s['$defs'][v['$ref'].split('/')[-1]])
 if 'const' in v:return v['const']
 if 'enum' in v:return v['enum'][0]
 if 'anyOf' in v:return plain(next((i for i in v['anyOf'] if i.get('type')=='null'),v['anyOf'][0]))
 return {'string':'neutral fixture','array':[],'integer':0,'boolean':False,'null':None}.get(v['type'])
def record(name):return {k:plain(v) for k,v in s['$defs'][name]['properties'].items()}
expr=lambda op,operands:{'operator':op,'operands':operands,'resultBindingRef':None,'conditionRefs':[],'sourceExpression':'neutral expression','gap':None}
entity=local['entities'][0]['localId'];measure=record('measure')
measure.update(localId='C.measure',objectRefs=[entity],sourceBindingRefs=['C.binding'],stageRefs=['C.stage'],factIndices=[0],expression=expr('SUM',[{'kind':'BINDING','bindingRef':'C.binding'}]))
dimension=record('dimension');dimension.update(localId='C.dimension',observedObjectRef=entity,factIndices=[0])
rule=record('rule');rule.update(localId='C.rule',objectRefs=[entity],factIndices=[0],predicate=expr('EQ',[{'kind':'CONSTANT','value':'1'},{'kind':'CONSTANT','value':'1'}]))
metric=record('metric');metric.update(localId='C.metric',measureRefs=['C.measure'],operandRefs=['C.measure'],dimensionRefs=['C.dimension'],factIndices=[0],expression=expr('DIVIDE',[{'kind':'MEASURE','measureRef':'C.measure'},{'kind':'CONSTANT','value':'1'}]))
c={'taskRef':'T116','stage':'RULES_AND_CALCULATIONS','ontology':{'rules':[rule],'dimensions':[dimension],'measures':[measure],'metrics':[metric]},
   **{k:[] for k in p.AUX},'correctionRequests':[],'categoryDisposition':{k:{'status':'PROVIDED','reason':'neutral fixture'} for k in p.C_CLASSES}}
c['sourceBindings']=[{'localId':'C.binding','bindingKind':'QUERY_RESULT','scope':'QUERY','expression':'neutral.qty','anchorFactIndex':0,'factIndices':[0]}]
c['valueStages']=[{'localId':'C.stage','bindingRef':'C.binding','applicableConditionRefs':[],'observationKind':'READ','anchorFactIndex':0,'factIndices':[0]}]
c['valueSummaries']=[{'quantityRef':'C.measure','sourceFactIndices':[0],'stageRefs':['C.stage'],'staticStatus':'COMPLETE_WITHIN_PROVIDED_SCOPE','staticGaps':[],'summary':'neutral fixture'}]
report={}
for stage,response,prior in [('A',a,None),('B',b,a),('C',c,{'A':a,'B':b})]:
 schema=p.schema_for(stage,meta,prior)
 errors=p.BASE.owned().FLOW.V5.V4.BASE._ajv_validate(schema,response);checks=p.check(stage,response,meta,prior)
 report[stage]={'schemaErrors':errors,'explicitErrors':checks}
 assert not errors and not checks,(stage,errors,checks)
p.write(p.HERE/'neutral-fixtures.json',{'A':a,'B':b,'C':c})
p.write(p.HERE/'neutral-report.json',report);print(json.dumps(report,ensure_ascii=False,indent=2))
