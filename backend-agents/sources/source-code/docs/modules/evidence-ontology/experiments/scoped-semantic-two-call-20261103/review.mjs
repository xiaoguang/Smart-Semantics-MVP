import fs from 'node:fs';import path from 'node:path';import assert from 'node:assert/strict';import {fileURLToPath} from 'node:url';
import {R,W,read,save,sha,canonical,closed} from './prepare.mjs';
export function citation(e,bodies){
 const body=bodies.get(e.sourceRef);if(typeof body!=='string'||typeof e.quote!=='string'||!e.quote.length)return {state:'INVALID',reason:'SOURCE_OR_QUOTE_MISSING'};
 const locate=(s,q)=>{let n=0,p=0;while((p=s.indexOf(q,p))!==-1){n++;p+=Math.max(q.length,1);}return n;};
 let n=locate(body,e.quote),recovered=false;if(!n){n=locate(body.replaceAll('\r\n','\n'),e.quote.replaceAll('\r\n','\n'));recovered=n>0;}
 return {state:n===1?'VERIFIED':n>1?'AMBIGUOUS':'INVALID',occurrences:n,lineEndingRecovered:recovered};
}
export function inspectCorrection(){
 const q=read(path.join(W,'request-correction.json')),p=read(path.join(W,'calls/correction/response.json')),plan=read(path.join(W,'issue-plan.json'));
 assert.equal(p.schemaVersion,'ontology-scoped-relation-response-v2');assert.deepEqual(Object.keys(p.issueResolutions).sort(),plan.map(x=>x.issueRef).sort());
 const bodies=new Map(q.input.sourceUnits.map(x=>[x.ref,x.text])),objects=new Set(q.input.objects.map(x=>x.objectRef)),targets=new Map(),keys=new Set();
 const typeFields={CONDITION:'conditions',ACTION:'actions',RESULT:'results',CONSTRAINT:'constraints',LIMITATION:'limitations'};
 for(let i=0;i<p.relationClaims.length;i++){
  const relation=p.relationClaims[i];assert(!keys.has(relation.localKey),'duplicate relation');keys.add(relation.localKey);assert(objects.has(relation.fromRef)&&objects.has(relation.toRef));
  const base={};for(const f of ['localKey','kind','fromRef','toRef','meaning','scope','existingRelationRef','evidence'])base[f]=relation[f];
  function add(kind,key,pointer,value){
   const ref='target:'+sha([sha(fs.readFileSync(path.join(W,'calls/correction/response.json'))),pointer,kind]);
   const ev=(value.evidence||[]).map(e=>({...e,...citation(e,bodies)}));
   let op='NOT_APPLICABLE';if(kind!=='RELATION'&&kind!=='LIMITATION')op=value.operationRef&&bodies.has(value.operationRef)?'VERIFIED':'MISSING';
   if(op==='VERIFIED'&&ev.some(e=>e.sourceRef!==value.operationRef))op='CROSS_OPERATION_REQUIRES_REVIEW';
   const errors=[];if(!ev.length||ev.some(e=>e.state!=='VERIFIED'))errors.push('CITATION_NOT_UNIQUE_CONTINUOUS');
   if(op==='MISSING')errors.push('OPERATION_NOT_BOUND');
   const handle=canonical({relationLocalKey:relation.localKey,facetKind:kind,facetLocalKey:key});assert(!targets.has(handle),'duplicate typed target');
   targets.set(handle,{targetRef:ref,relationLocalKey:relation.localKey,kind,facetLocalKey:key,pointer,originValueSha256:sha(atPointer(p,pointer)),valueSha256:sha(value),fromRef:relation.fromRef,toRef:relation.toRef,value,sourceCheck:errors.includes('CITATION_NOT_UNIQUE_CONTINUOUS')?'INVALID':'VERIFIED',operationCheck:op,citationChecks:ev,errors});
  }
  add('RELATION',null,`/relationClaims/${i}`,base);
  for(const[k,f]of Object.entries(typeFields)){const seen=new Set();relation[f].forEach((a,j)=>{assert(!seen.has(a.localKey),'duplicate facet');seen.add(a.localKey);add(k,a.localKey,`/relationClaims/${i}/${f}/${j}`,a);});}
 }
 const issueTargets={},issueProblems={};for(const issue of plan){const r=p.issueResolutions[issue.issueRef];assert(Array.isArray(r.targets));issueProblems[issue.issueRef]=[];issueTargets[issue.issueRef]=r.targets.flatMap(t=>{const v=targets.get(canonical(t));if(!v){issueProblems[issue.issueRef].push({code:'UNRESOLVED_TYPED_TARGET',originalTarget:t});return [];}return [v.targetRef];});if(!['INSUFFICIENT','RETRACT'].includes(r.decision)&&!r.targets.length)issueProblems[issue.issueRef].push({code:'NO_CONCRETE_RESOLUTION'});}
 return {request:q,proposal:p,targets:[...targets.values()],issueTargets,issueProblems,plan};
}
function atPointer(o,p){return p.split('/').slice(1).reduce((x,k)=>x[k],o);}
export function prepareReview(){
 assert(!fs.existsSync(path.join(W,'request-review.json')),'review already frozen');
 const x=inspectCorrection(),term=read(path.join(W,'calls/correction/terminal-receipt.json'));assert.equal(term.state,'SUCCEEDED');assert(x.targets.some(t=>t.sourceCheck==='VERIFIED'),'no verifiable correction');
 save('correction-precheck.json',{schemaVersion:'scoped-correction-precheck-v1',targets:x.targets,issueTargets:x.issueTargets,issueProblems:x.issueProblems,sourceInvalid:x.targets.filter(t=>t.sourceCheck!=='VERIFIED').length,operationMissing:x.targets.filter(t=>t.operationCheck==='MISSING').length,semanticAccepted:false});
 const proposalSha=sha(fs.readFileSync(path.join(W,'calls/correction/response.json'))),sourceIds=x.request.input.sourceUnits.map(s=>s.ref),targetIds=x.targets.map(t=>t.targetRef);
 const defs={sourceRef:{type:'string',enum:sourceIds},targetRef:{type:'string',enum:targetIds}};defs.evidence=closed({sourceRef:{$ref:'#/$defs/sourceRef'},quote:{type:'string'}});
 defs.verdict=closed({decision:{type:'string',enum:['ACCEPT','REJECT','NEEDS_SOURCE']},reason:{type:'string'},targetRefs:{type:'array',items:{$ref:'#/$defs/targetRef'}},evidence:{type:'array',items:{$ref:'#/$defs/evidence'}}});
 defs.targetVerdict=closed({decision:{type:'string',enum:['ACCEPT','REJECT','NEEDS_SOURCE']},reason:{type:'string'},evidence:{type:'array',items:{$ref:'#/$defs/evidence'}}});
 const schema={...closed({schemaVersion:{type:'string',const:'ontology-scoped-relation-check-response-v1'},issueReviews:closed(Object.fromEntries(x.plan.map(i=>[i.issueRef,{$ref:'#/$defs/verdict'}]))),targetReviews:closed(Object.fromEntries(x.targets.map(t=>[t.targetRef,{$ref:'#/$defs/targetVerdict'}])))}),$schema:'https://json-schema.org/draft/2020-12/schema',$defs:defs};
 const input={...x.request.input,schemaVersion:'ontology-scoped-relation-check-material-v1',taskRef:'scoped-semantic-independent-review-20261103',proposalSha256:proposalSha,actualProposal:x.proposal,targetMenu:x.targets.map(({citationChecks,errors,...t})=>({...t,mechanicalDiagnostics:errors})),issueTargetRefs:x.issueTargets,issueProblems:x.issueProblems};
 const instructions=`你是独立的业务本体定向核对者。对实际纠正回答逐issue核原源码、对象定义及反例；旧批注与纠正者结论均不是标准答案，不查外部、不执行程序、不续写答案。
分别填写每条targetReviews与整体issueReviews：一条坏分项不能使正确兄弟失效。target ACCEPT表示该条陈述的范围、对象、方向、分类、操作和引文均成立。issue ACCEPT表示整个问题已由正确且完整的target解决；发现引用不存在、结论漏项或同一问题的必需target有误，应拒绝该issue，但其他正确target仍可接受。逐项返回该issue允许的targetRefs，不修复错误引用；不要计算SHA，它们由程序给定。REJECT指出具体错误；NEEDS_SOURCE列真正缺什么，不能用已给材料的缺失作理由。
组成须分清独立身份、有限部分整体、普通关联和显示；不强选商品/仓库、不因独立ID或某创建路径缺字段自动否定所有有限组成，也不把所有引用提升为组成。动态查询if不能写成必经前置；入库写字段是动作，缺结果是限制；不同对象的清理条件不能串用。核对批量创建与入库/出库/撤销等已给路径，任何强生命周期/排他/当前位置主张需其范围依据。
引文必须是给定物理单元中的唯一连续原文。看清机械诊断，但自行判断语义；来源错误的target不得接受。没有操作但声称特定操作条件/动作的target不得接受。一次问题有坏target则拒绝该问题，不删除独立正确兄弟。不得因为旧审阅没有作者就拒绝本次有据新修正；本次执行身份由程序记录，不由你签发。
你只给ACCEPT/REJECT/NEEDS_SOURCE及理由、依据；不改写纠正文本，不创造第三版事实，不输出作者或正式发布标志。没有组成也可接受有据独立状态和具体关联；若归属仍UNRESOLVED，不假装该问题修好。只返回Schema JSON。`;
 save('request-review.json',{...x.request,taskId:input.taskRef,taskKind:'ONTOLOGY_SCOPED_INDEPENDENT_CHECK',systemInstructions:instructions,input,schema});
 save('review-binding.json',{proposalSha256:proposalSha,correctionRequestSha256:sha(fs.readFileSync(path.join(W,'calls/correction/actual-request.json'))),correctionTerminalSha256:sha(fs.readFileSync(path.join(W,'calls/correction/terminal-receipt.json'))),issuePlanSha256:sha(x.plan),reviewRequestSha256:sha(fs.readFileSync(path.join(W,'request-review.json'))),authorFromExecutionNotModel:true});
 console.log(JSON.stringify({targets:x.targets.length,invalidSources:x.targets.filter(t=>t.sourceCheck!=='VERIFIED').length,inputBytes:Buffer.byteLength(canonical(input)),schemaBytes:Buffer.byteLength(canonical(schema)),proposalBytes:fs.statSync(path.join(W,'calls/correction/response.json')).size}));
}
if(process.argv[1]===fileURLToPath(import.meta.url))prepareReview();
