import fs from 'node:fs';import path from 'node:path';import assert from 'node:assert/strict';import {fileURLToPath} from 'node:url';
import {R,W,read,save,sha,canonical} from './prepare.mjs';import {citation} from './review.mjs';
export function derive(){
 const grant=read(path.join(W,'grant.json')),ref=read(path.join(W,'base-reference.json')),q=read(path.join(W,'request-correction.json')),rq=read(path.join(W,'request-review.json')),binding=read(path.join(W,'review-binding.json')),pre=read(path.join(W,'correction-precheck.json')),proposal=read(path.join(W,'calls/correction/response.json')),review=read(path.join(W,'calls/review/response.json'));
 assert.equal(sha(fs.readFileSync(ref.catalogPath)),ref.sha256);assert.equal(binding.proposalSha256,sha(fs.readFileSync(path.join(W,'calls/correction/response.json'))));assert.equal(rq.input.proposalSha256,binding.proposalSha256);assert.equal(binding.reviewRequestSha256,sha(fs.readFileSync(path.join(W,'calls/review/actual-request.json'))));
 const starts=[];for(const stage of ['correction','review']){
  const dir=path.join(W,'calls',stage),term=read(path.join(dir,'terminal-receipt.json')),request=read(path.join(dir,'actual-request.json')),raw=read(path.join(dir,'raw.json')),response=fs.readFileSync(path.join(dir,'response.json'));
  assert.equal(term.state,'SUCCEEDED');assert(term.requestStarted&&term.requestEnded);assert.equal(term.runtime.model,'gpt-5.6-luna');assert.equal(term.runtime.reasoningEffort,'low');assert.equal(request.model,'gpt-5.6-luna');assert.equal(request.reasoningEffort,'low');
  assert.equal(raw.status,'COMPLETE');const captured=Buffer.from(raw.capturedUtf8Base64,'base64');assert.equal(sha(captured),raw.capturedSha256);assert.deepEqual(JSON.parse(captured.toString()),JSON.parse(response));
  assert(fs.readFileSync(request.launcher,'utf8').includes('service_tier="fast"'));assert.equal(sha(fs.readFileSync(path.join(W,'request-'+stage+'.json'))),sha(fs.readFileSync(path.join(dir,'actual-request.json'))));
  assert(fs.existsSync(path.join(W,'reserved-'+stage+'.json')));assert(fs.existsSync(path.join(W,'budget-'+stage+'-finish.json')));
  starts.push({stage,taskId:term.taskId,requestSha256:sha(fs.readFileSync(path.join(dir,'actual-request.json'))),responseSha256:sha(response),rawSha256:sha(fs.readFileSync(path.join(dir,'raw.json'))),terminalSha256:sha(fs.readFileSync(path.join(dir,'terminal-receipt.json'))),model:term.runtime.model,effort:term.runtime.reasoningEffort,fast:true,elapsedMillis:term.elapsedMillis});
 }
 assert.notEqual(starts[0].taskId,starts[1].taskId);assert.equal(grant.maxAdditionalStarts,2);assert.equal(sha(q.input.issues),grant.issuePlanSha256);for(const[p,h]of Object.entries(grant.priorHistory))assert.equal(sha(fs.readFileSync(p)),h);
 const base=read(ref.catalogPath),catalog=structuredClone(base),layer=catalog.derivedView.scopedRelations,bodies=new Map(q.input.sourceUnits.map(x=>[x.ref,x.text]));
 const targets=new Map(pre.targets.map(t=>[t.targetRef,t]));assert.deepEqual(Object.keys(review.targetReviews).sort(),[...targets.keys()].sort());assert.deepEqual(Object.keys(review.issueReviews).sort(),q.input.issues.map(i=>i.issueRef).sort());
 const authorRef='model-review:'+starts[1].requestSha256,reviewSha=starts[1].responseSha256,accepted=[],rejected=[],records=new Map();
 for(const t of pre.targets){
  const verdict=review.targetReviews[t.targetRef],owners=Object.entries(pre.issueTargets).filter(([,v])=>v.includes(t.targetRef)).map(([k])=>k),reviewEvidence=verdict.evidence.map(e=>({...e,...citation(e,bodies)}));
  const reasons=[];if(verdict.decision!=='ACCEPT')reasons.push('MODEL_REVIEW_'+verdict.decision);if(!owners.length)reasons.push('OUTSIDE_FIXED_ISSUE_REFERENCES');
  if(t.errors.length)reasons.push(...t.errors);if(!reviewEvidence.length||reviewEvidence.some(x=>x.state!=='VERIFIED'))reasons.push('REVIEW_EVIDENCE_NOT_UNIQUE_CONTINUOUS');
  const r={...t,owners,reviewDecision:verdict.decision,reviewReason:verdict.reason,reviewEvidence,adoptionReasons:reasons};
  if(reasons.length)rejected.push(r);else accepted.push(r);
 }
 const rootClaims=new Map(proposal.relationClaims.map(x=>[x.localKey,x])),acceptedRoots=new Map(accepted.filter(x=>x.kind==='RELATION').map(x=>[x.relationLocalKey,x]));
 const addedRelations=[],addedFacets=[],explanations=[];
 for(const t of accepted.filter(x=>x.kind==='RELATION')){
  const c=t.value;let itemRef='reviewed:'+sha([starts[0].responseSha256,t.targetRef]);
  if(c.existingRelationRef){const existing=layer.adoptedItems.find(x=>x.itemRef===c.existingRelationRef);assert(existing,'existing relation not adopted');assert.equal(existing.fromRef,c.fromRef);assert.equal(existing.toRef,c.toRef);assert.equal(existing.kind,c.kind);itemRef=existing.itemRef;explanations.push({itemRef,targetRef:t.targetRef,value:c,reviewAuthor:authorRef,reviewSha256:reviewSha});}
  else {const item=statement(t,c,itemRef);layer.adoptedItems.push(item);addedRelations.push(item);}
  records.set(t.targetRef,itemRef);
 }
 for(const t of accepted.filter(x=>x.kind!=='RELATION')){
  const parent=rootClaims.get(t.relationLocalKey),owner=acceptedRoots.get(t.relationLocalKey);let relationRef=owner?records.get(owner.targetRef):parent.existingRelationRef;
  if(!relationRef||!layer.adoptedItems.some(x=>x.itemRef===relationRef)){rejected.push({...t,adoptionReasons:['PARENT_RELATION_NOT_ADOPTED']});continue;}
  const item=statement(t,t.value,'reviewed:'+sha([starts[0].responseSha256,t.targetRef]));item.ownerRelationRef=relationRef;item.facet=({CONDITION:'conditions',ACTION:'actions',RESULT:'results',CONSTRAINT:'constraints',LIMITATION:'limitations'})[t.kind];layer.facets.push(item);addedFacets.push(item);records.set(t.targetRef,item.itemRef);
 }
 function statement(t,value,itemRef){return {itemRef,kind:t.kind==='RELATION'?value.kind:'RELATION_FACET',fromRef:t.fromRef,toRef:t.toRef,scopeRef:rootClaims.get(t.relationLocalKey).scope,sourceCheck:'VERIFIED',operationCheck:t.operationCheck,semanticReview:'ACCEPTED',disposition:'ADOPTED',origin:'EXPERIMENT_AUTHENTICATED_MODEL_REVIEW',originalClaim:value,reviewAuthor:authorRef,reviewSha256:reviewSha,sourcePositions:[{taskRef:starts[0].taskId,requestSha256:starts[0].requestSha256,responseSha256:starts[0].responseSha256,pointer:t.pointer,originValueSha256:t.originValueSha256,valueSha256:t.valueSha256}],targetRef:t.targetRef};}
 const resolutions=[];for(const issue of q.input.issues){
  const v=review.issueReviews[issue.issueRef],resolution=proposal.issueResolutions[issue.issueRef],allowed=pre.issueTargets[issue.issueRef],problems=[...(pre.issueProblems[issue.issueRef]||[])];
  for(const id of v.targetRefs)if(!allowed.includes(id))problems.push({code:'REVIEW_TARGET_OUTSIDE_ISSUE',targetRef:id});
  for(const id of allowed)if(!v.targetRefs.includes(id))problems.push({code:'REVIEW_DID_NOT_COVER_TARGET',targetRef:id});
  for(const id of allowed)if(!records.has(id))problems.push({code:'TARGET_NOT_ADOPTED',targetRef:id});
  if(['INSUFFICIENT'].includes(resolution.decision))problems.push({code:'CORRECTION_STILL_INSUFFICIENT'});
  const revEv=v.evidence.map(e=>({...e,...citation(e,bodies)}));if(!revEv.length||revEv.some(e=>e.state!=='VERIFIED'))problems.push({code:'ISSUE_REVIEW_SOURCE_INVALID'});
  const complete=v.decision==='ACCEPT'&&!problems.length;
  resolutions.push({issueRef:issue.issueRef,originalPointer:issue.pointer,originalValueSha256:issue.valueSha256,proposalDecision:resolution.decision,boundaryDecision:resolution.boundaryDecision,scope:resolution.scope,reason:resolution.reason,reviewDecision:v.decision,reviewReason:v.reason,recordRefs:allowed.filter(x=>records.has(x)).map(x=>records.get(x)),state:complete?'RESOLVED_AND_ADOPTED':v.decision==='ACCEPT'?'PARTIAL_OR_CONFLICT':'REVIEW_REJECTED',problems,originalValue:issue.originalValue});
 }
 const retired=[];for(const res of resolutions.filter(x=>x.state==='RESOLVED_AND_ADOPTED'))for(const bucket of ['candidateItems','isolatedItems','facets']){
  const keep=[];for(const item of layer[bucket]){const p=item.sourcePositions?.[0];if(p&&'issue:'+sha([p.responseSha256,p.pointer])===res.issueRef){retired.push({...item,experimentalResolutionRef:res.issueRef});}else keep.push(item);}layer[bucket]=keep;
 }
 const boundary=resolutions.filter(x=>q.input.issues.find(i=>i.issueRef===x.issueRef).issueType==='OBJECT_BOUNDARY').map(x=>({...x,objectRef:q.input.objects.find(o=>x.originalPointer.startsWith('/byObject/'+o.objectRef+'/'))?.objectRef}));
 const audit={schemaVersion:'ontology-scoped-semantic-experiment-adoption-v1',baseCatalogSha256:ref.sha256,grantSha256:sha(fs.readFileSync(path.join(W,'grant.json'))),issuePlanSha256:grant.issuePlanSha256,starts,reviewAuthor:authorRef,formalPublication:false,productionModelReviewSupportImplemented:false,newRelations:addedRelations,newFacets:addedFacets,acceptedExplanations:explanations,adoptedTargetCount:records.size,excludedTargets:rejected,issueResolutions:resolutions,objectBoundaryDecisions:boundary,retiredPriorClaims:retired};
 catalog.schemaVersion='ontology-scoped-semantic-experiment-catalog-v1';delete catalog.artifactId;catalog.artifactType='EXPERIMENTAL_ONTOLOGY_BUSINESS_VIEW';
 const oldRest=structuredClone(base.derivedView),newRest=structuredClone(catalog.derivedView);delete oldRest.scopedRelations;delete newRest.scopedRelations;assert.deepEqual(oldRest,newRest);
 for(const old of base.derivedView.scopedRelations.adoptedItems)assert.deepEqual(layer.adoptedItems.find(x=>x.itemRef===old.itemRef),old);
 assert(addedRelations.length+addedFacets.length>0,'no actual accepted repair');
 return {catalog,audit};
}
export function run(){const x=derive();if(process.argv.includes('--verify')){assert.deepEqual(x.catalog,read(path.join(W,'adopted-catalog.json')));assert.deepEqual(x.audit,read(path.join(W,'adoption-receipt.json')));console.log('PASS fresh-process deterministic adoption re-read');return;}
 save('adopted-catalog.json',x.catalog);save('adoption-receipt.json',x.audit);save('public-repair-view.json',{schemaVersion:'scoped-semantic-public-experiment-v1',newRelations:x.audit.newRelations,newFacets:x.audit.newFacets,acceptedExplanations:x.audit.acceptedExplanations,issueResolutions:x.audit.issueResolutions,objectBoundaryDecisions:x.audit.objectBoundaryDecisions});
 console.log(JSON.stringify({newRelations:x.audit.newRelations.length,newFacets:x.audit.newFacets.length,acceptedExplanations:x.audit.acceptedExplanations.length,adoptedTargets:x.audit.adoptedTargetCount,resolvedIssues:x.audit.issueResolutions.filter(x=>x.state==='RESOLVED_AND_ADOPTED').length,remaining:x.audit.issueResolutions.filter(x=>x.state!=='RESOLVED_AND_ADOPTED').length}));
}
if(process.argv[1]===fileURLToPath(import.meta.url))run();
