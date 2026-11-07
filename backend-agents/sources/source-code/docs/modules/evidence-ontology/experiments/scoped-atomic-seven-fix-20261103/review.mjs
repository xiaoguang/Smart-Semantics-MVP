import fs from'node:fs';import path from'node:path';import assert from'node:assert/strict';import{fileURLToPath}from'node:url';import{R,W,read,save,sha,closed}from'./prepare.mjs';
const str={type:'string'},arr=x=>({type:'array',items:x}),enm=x=>({type:'string',enum:x});
export function resolveEvidence(e,input,bodies){
 const u=input.codeUnits.find(x=>x.unitRef===e.unitRef);if(!u)return {...e,state:'UNKNOWN_UNIT'};
 if(!Number.isInteger(e.startLine)||!Number.isInteger(e.endLine)||e.startLine<u.startLine||e.endLine>u.endLine||e.endLine<e.startLine)return {...e,state:'RANGE_OUTSIDE_CODE_UNIT'};
 const text=bodies.find(x=>x.ref===u.sourceRef)?.text;if(text===undefined)return {...e,state:'MISSING_BODY'};const quote=text.split('\n').slice(e.startLine-1,e.endLine).join('\n');
 if(!quote.trim())return {...e,state:'EMPTY_RANGE'};
 return {...e,state:'VERIFIED',sourceRef:u.sourceRef,statementId:u.statementId,quote,quoteSha256:sha(quote)};
}
export function inspect(){
 const q=read(path.join(W,'request-correction.json')),p=read(path.join(W,'calls/correction/response.json')),bodies=read(path.join(W,'source-bodies.json')),targets=[];
 assert.deepEqual(Object.keys(p.issueAnswers).sort(),q.input.issues.map(i=>i.issueRef).sort());
 for(const issue of q.input.issues){const answer=p.issueAnswers[issue.issueRef];assert(['ADD_OR_REUSE','INSUFFICIENT'].includes(answer.outcome));assert(Array.isArray(answer.items));for(let k=0;k<answer.items.length;k++){
  const item=answer.items[k],pointer='/issueAnswers/'+issue.issueRef+'/items/'+k,errors=[];let evidence=[],existing=null;
  if(item.mode==='REUSE_EXISTING'){existing=q.input.acceptedRecords.find(x=>x.itemRef===item.existingItemRef);if(!existing)errors.push('UNKNOWN_ACCEPTED_RECORD');}
  else{assert.equal(item.mode,'NEW_STATEMENT');evidence=item.evidence.map(e=>resolveEvidence(e,q.input,bodies));if(!evidence.length||evidence.some(e=>e.state!=='VERIFIED'))errors.push('INVALID_SOURCE_RANGE');
   if(item.kind==='BOUNDARY'){if(issue.issueType!=='OBJECT_BOUNDARY')errors.push('BOUNDARY_OUTSIDE_BOUNDARY_ISSUE');if(item.boundaryDecision==='UNRESOLVED')errors.push('BOUNDARY_STILL_UNRESOLVED');if(item.ownerRelationRef!==null)errors.push('BOUNDARY_NOT_A_RELATION_FACET');}
   else{if(item.boundaryDecision!==null)errors.push('FACET_HAS_BOUNDARY_DECISION');const owner=q.input.acceptedRecords.find(x=>x.itemRef===item.ownerRelationRef&&x.kind==='ASSOCIATION');if(!owner)errors.push('OWNER_RELATION_NOT_ACCEPTED');else if(![owner.fromRef,owner.toRef].includes(item.subjectRef))errors.push('SUBJECT_OUTSIDE_OWNER');const op=q.input.codeUnits.find(x=>x.unitRef===item.operationUnitRef);if(!op)errors.push('MISSING_OPERATION_UNIT');}
   if(!q.input.objects.some(o=>o.objectRef===item.subjectRef))errors.push('UNKNOWN_OBJECT');for(const o of item.relatedObjectRefs)if(!q.input.objects.some(x=>x.objectRef===o))errors.push('UNKNOWN_RELATED_OBJECT');
  }
  targets.push({atomRef:'atom:'+sha([sha(fs.readFileSync(path.join(W,'calls/correction/response.json'))),pointer]),issueRef:issue.issueRef,pointer,value:item,valueSha256:sha(item),existingRecord:existing,resolvedEvidence:evidence,errors});
 }}
 return {schemaVersion:'atomic-seven-precheck-v1',proposalSha256:sha(fs.readFileSync(path.join(W,'calls/correction/response.json'))),targets};
}
export const REVIEW=`你是独立的业务本体审阅者。只核对给定实际纠正回答与原源码，不写第三版业务答案。已有采用记录只读；每条atom只表决一次ACCEPT/REJECT/NEEDS_SOURCE，程序计算问题完成情况，不再填写整问题的ACCEPT/REJECT。
每条atom已固定issueRef及原问题。只核对它本身的业务命题、对象/关系归属、操作、范围、证据及是否回答该原问题；不得拿另一个问题或另一个非必要atom的错误拒绝它。尤其BOUNDARY只核其独立命题和直接依据，旁边查询条件不是隐含依赖。独立身份、有限组成、普通关联、展示入口分开，不预设商品或仓库为父，不能把证据不足认成全生命周期绝不组成。
REUSE_EXISTING要核该已有内容能否正确用于本问题，不能因为原记录已采用就默认它回答任何问题。NEW_STATEMENT须核分类、字段、具体操作和原文支持；查询筛选不成为保存前置，写字段是动作，未知效果是限制，别的状态的清理不成为本对象的删除。
sourceEvidence由程序从模型选择的物理范围取回；真实连续不等于语义支持。核对完整相关方法/SQL，不被旧结论/旧诊断引导。需要补充的核对依据仍只选择unitRef/startLine/endLine，程序取原文；可复用给定范围。没有已给方法不能声称缺方法。
unansweredRequirements只根据本问题中接受的items判断是否仍有原问题片段未覆盖，originalFragment必须原样来自原问题/原值。它是覆盖缺口，不重复表决，也不能把其他问题中的错误列进来。如果错误额外项被拒，但正确既有记录已经覆盖原问题，不要虚构缺口；如果拒绝项是某个必要内容的唯一承载，应列该原始片段。全部已覆盖则为空。一个坏atom只影响自身和真实依赖，正确兄弟照常接受。不要计算SHA、不填写作者或采用状态。`;
export function prepareReview(){
 const q=read(path.join(W,'request-correction.json')),pre=inspect(),p=read(path.join(W,'calls/correction/response.json')),units=q.input.codeUnits.map(x=>x.unitRef);
 const evidence=closed({unitRef:enm(units),startLine:{type:'integer'},endLine:{type:'integer'}}),verdict=closed({decision:enm(['ACCEPT','REJECT','NEEDS_SOURCE']),reason:str,evidence:arr({$ref:'#/$defs/evidence'})});
 const schema={...closed({schemaVersion:{type:'string',const:'scoped-atomic-review-response-v1'},atomicReviews:closed(Object.fromEntries(pre.targets.map(t=>[t.atomRef,{$ref:'#/$defs/verdict'}]))),unansweredRequirements:closed(Object.fromEntries(q.input.issues.map(i=>[i.issueRef,arr(closed({originalFragment:str,explanation:str}))])))}),$defs:{evidence,verdict}};
 save('correction-precheck.json',pre);save('request-review.json',{...q,taskId:'scoped-atomic-seven-review-20261103',taskKind:'ONTOLOGY_ATOMIC_INDEPENDENT_REVIEW',systemInstructions:REVIEW,input:{...q.input,actualProposal:p,proposalSha256:pre.proposalSha256,atoms:pre.targets},schema});
 save('review-binding.json',{proposalSha256:pre.proposalSha256,requestSha256:sha(fs.readFileSync(path.join(W,'request-review.json'))),targetCount:pre.targets.length});console.log(JSON.stringify({targets:pre.targets.length,invalidTargets:pre.targets.filter(t=>t.errors.length).length,reviewSchemaBytes:Buffer.byteLength(JSON.stringify(schema)),reviewInputBytes:Buffer.byteLength(JSON.stringify({...q.input,actualProposal:p,atoms:pre.targets}))}));
}
if(process.argv[1]===fileURLToPath(import.meta.url))prepareReview();
