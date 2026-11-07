import fs from 'node:fs';import path from 'node:path';import crypto from 'node:crypto';import assert from 'node:assert/strict';import {fileURLToPath} from 'node:url';
export const D=path.dirname(fileURLToPath(import.meta.url)),R=path.resolve(D,'../../../../..'),W=path.join(R,'.workspace/scoped-semantic-two-call-20261103');
export const read=p=>JSON.parse(fs.readFileSync(p)),sha=v=>crypto.createHash('sha256').update(typeof v==='string'||Buffer.isBuffer(v)?v:canonical(v)).digest('hex');
export function canonical(v){if(Array.isArray(v))return '['+v.map(canonical).join(',')+']';if(v&&typeof v==='object')return '{'+Object.keys(v).sort().map(k=>JSON.stringify(k)+':'+canonical(v[k])).join(',')+'}';return JSON.stringify(v);}
export function save(name,v){fs.mkdirSync(path.dirname(path.join(W,name)),{recursive:true});fs.writeFileSync(path.join(W,name),JSON.stringify(v,null,2)+'\n',{flag:'wx'});}
export function at(o,p){return p.split('/').slice(1).reduce((x,k)=>x?.[k.replace(/~1/g,'/').replace(/~0/g,'~')],o);}
const str={type:'string'},list=x=>({type:'array',items:x}),enm=x=>({type:'string',enum:x}),nullable=x=>({anyOf:[x,{type:'null'}]}),ref=k=>({$ref:'#/$defs/'+k});
export const closed=p=>({type:'object',properties:p,required:Object.keys(p),additionalProperties:false});
export function correctionSchema(input){
 const objectIds=input.objects.map(x=>x.objectRef),sourceIds=input.sourceUnits.map(x=>x.ref);
 const defs={objectRef:enm(objectIds),sourceRef:enm(sourceIds),evidence:closed({sourceRef:ref('sourceRef'),quote:str})};
 defs.facet=closed({localKey:str,operationRef:nullable(ref('sourceRef')),text:str,evidence:list(ref('evidence'))});
 defs.target=closed({relationLocalKey:str,facetKind:enm(['RELATION','CONDITION','ACTION','RESULT','CONSTRAINT','LIMITATION']),facetLocalKey:nullable(str)});
 defs.resolution=closed({decision:enm(['KEEP','RECLASSIFY','REPLACE','RETRACT','INSUFFICIENT']),boundaryDecision:enm(['PART_WHOLE','ASSOCIATION_ONLY','INDEPENDENT_WITH_ASSOCIATIONS','NOT_APPLICABLE','UNRESOLVED']),scope:str,reason:str,targets:list(ref('target')),missingSources:list(str)});
 defs.relation=closed({localKey:str,kind:enm(['ASSOCIATION','PART_WHOLE']),fromRef:ref('objectRef'),toRef:ref('objectRef'),meaning:str,scope:str,existingRelationRef:nullable(enm(input.existingRelations.map(x=>x.itemRef))),evidence:list(ref('evidence')),conditions:list(ref('facet')),actions:list(ref('facet')),results:list(ref('facet')),constraints:list(ref('facet')),limitations:list(ref('facet'))});
 const s=closed({schemaVersion:{type:'string',const:'ontology-scoped-relation-response-v2'},relationClaims:list(ref('relation')),issueResolutions:closed(Object.fromEntries(input.issues.map(x=>[x.issueRef,ref('resolution')])))});
 return {...s,$schema:'https://json-schema.org/draft/2020-12/schema',$defs:defs};
}
export const CORRECT=`你是业务本体的定向纠正者。只读给定第一版本体、旧答、问题与源码，不执行代码、不查外部知识、不预设父对象。
对每个固定issueRef给明确的范围结论。独立身份、有限组成、普通关联与展示收纳分别判断；独立ID、外键、某一次删除或共表不能单独证明/否定全部范围的组成。可有多个不同用途的关联，不强选唯一父。确认独立状态及其有据关联也是明确建模结论；不要为了图更简洁强判组成。
旧答和旧批注是待核主张，不是标准答案。原引文错误必须自行选择给定单元中的连续原文，不能拼接、虚构或把中文解释当源码。按完整方法/SQL及已提供支持与反例限定结论，不要求静态源码不知道的运行时实例编号。
每个条件、动作、结果、约束或限制必须属于具体两端和操作；operationRef选择提供的物理源码单元。代码单元不等于语义已证明，应结合原文说明操作。查询筛选不得变保存前置，其他对象的清理不得借用，缺效果不是已经发生的结果。混合句可以拆成多个有据原子分项。以外部声明或上下文才能知道的事实保留准确边界。
relationClaims表达完整的当前建议，issueResolutions逐项说明KEEP/RECLASSIFY/REPLACE/RETRACT/INSUFFICIENT并引用你产生的具体关系/分项。所有localKey唯一，RELATION的facetLocalKey为null；其他target必须精确指到对应数组localKey。对归属问题必须给boundaryDecision和范围；不得只改一条备注后留下归属漏答。
已采用关系只读引用：相同原事实用existingRelationRef附加独立分项，不重复生成事实或覆盖原含义。只许引用给定对象，不改身份、旧已采用事实、公式或范围外记录。RETRACT不是全局NO_LINK；INSUFFICIENT必须列确切缺材料/矛盾及已读依据，不能笼统说待审。不要输出作者、接受或正式发布标记。只输出符合Schema的JSON。`;
export function prepare(){
 fs.mkdirSync(W,{recursive:true});assert(!fs.existsSync(path.join(W,'request-correction.json')),'already prepared');
 const oldDir=path.join(R,'.workspace/inventory-membership-supplemental-one-read-20261103'),oldReq=read(path.join(oldDir,'request.json')),old=read(path.join(oldDir,'call/response.json')),review=read(path.join(oldDir,'reviewed-reading.json'));
 const formalWork=path.join(R,'.workspace/scoped-relations-production-20261103'),cfg=read(path.join(formalWork,'configuration.json'));
 const run='analysis-run--151750b23e1633dc72644d8c609bcc3b4ee0d6ef9ec0f58b5ab728a2965a6545',catalogPath=path.join(cfg.paths.runStore,'runs',run,'steps/07-repository-knowledge/modules/06-ontology-catalog-publisher/ontology-catalog.json');
 const catalog=read(catalogPath),layer=catalog.derivedView.scopedRelations,issues=[];
 const add=(pointer,type,question)=>{const value=at(old,pointer);assert.notEqual(value,undefined);issues.push({issueRef:'issue:'+sha([sha(fs.readFileSync(path.join(oldDir,'call/response.json'))),pointer]),issueType:type,pointer,originalValue:value,valueSha256:sha(value),question});};
 for(const [id,obj]of Object.entries(old.byObject))for(let j=0;j<obj.membershipScopes.length;j++){
  const p=`/byObject/${id}/membershipScopes/${j}`;add(p,'OBJECT_BOUNDARY','核清这条归属主张的有限范围和与既有对象的关系，重核支持与反例。');
  obj.membershipScopes[j].conditions.forEach((_,k)=>add(p+`/conditions/${k}`,'OPERATION_FACET','核清这句话属于哪个对象、操作以及条件/动作/结果/约束/限制；必要时拆清。'));
 }
 old.warehouseSerialRelation.conditions.forEach((_,k)=>add(`/warehouseSerialRelation/conditions/${k}`,'OPERATION_FACET','核清这句话的具体两端、操作和分类，不扩展为其他操作的前置。'));
 for(const q of review.qualifiedLeaves)add(q.pointer,'PRIOR_REVIEW_HINT','旧提醒提出需重核的问题（不是标准答案）：'+q.qualification);
 assert.equal(issues.length,13);
 const input={schemaVersion:'ontology-scoped-relation-material-v2',taskRef:'scoped-semantic-correction-20261103',sourceBasis:catalog.sourceBasis.snapshotId.value,objects:oldReq.input.objects.map(x=>({...x,definition:catalog.derivedView.effectiveCatalog.objects.find(y=>(y.id||y.key)===x.objectRef)})),existingRelations:layer.adoptedItems.map(x=>({itemRef:x.itemRef,kind:x.kind,fromRef:x.fromRef,toRef:x.toRef,originalClaim:x.originalClaim})),issues,sourceUnits:oldReq.input.sourceUnits,operationMenu:oldReq.input.sourceUnits.map(x=>({operationRef:x.ref,file:x.file,originalPurpose:x.purpose||'source unit; semantic role must be read'})),protection:{existingObjectIdentities:'READ_ONLY',existingAdoptedRelations:'READ_ONLY',outsideIssuePlan:'READ_ONLY',noPredefinedParent:true}};
 const request={...oldReq,taskId:input.taskRef,taskKind:'ONTOLOGY_SCOPED_CORRECTION_V2',systemInstructions:CORRECT,input,schema:correctionSchema(input),maxOutputBytes:150000};
 save('issue-plan.json',issues);save('request-correction.json',request);
 const baseline=read(path.join(R,'.workspace/scoped-semantic-zero-model-20261103/protected-files.json'));
 for(const[p,h]of Object.entries(baseline))assert.equal(sha(fs.readFileSync(p)),h,'protected drift:'+p);
 save('protected-before.json',baseline);
 const userAuthorization='允许追加两次Luna/low、fast定向调用：先纠正，再独立核对；不改生产、不重跑395项，保留原3＋1历史。';
 const priorFiles=['old-history.json','supplemental-grant.json','supplemental-terminal.json','supplemental-budget-receipt.json','budget-finished.json','call/actual-request.json','call/raw.json','call/response.json','call/terminal-receipt.json'];
 const priorHistory=Object.fromEntries(priorFiles.map(f=>[path.join(oldDir,f),sha(fs.readFileSync(path.join(oldDir,f)))]));
 const grant={schemaVersion:'scoped-semantic-explicit-two-call-grant-v1',stableIdentity:read(path.join(oldDir,'supplemental-grant.json')).stableIdentity,originalNativeStarts:3,priorSupplementalStarts:1,maxAdditionalStarts:2,authorizedStages:['correction','review'],userAuthorization,priorHistory,priorHistorySha256:sha(priorHistory),officialPublicationAllowed:false,scope:'fixed issuePlan only',issuePlanSha256:sha(issues),baseCatalogSha256:sha(fs.readFileSync(catalogPath)),catalogPath};
 save('grant.json',grant);save('base-reference.json',{catalogPath,sha256:grant.baseCatalogSha256,htmlPath:path.join(formalWork,'public/business-ontology-scoped-relations-final-20261103.html')});
 save('material-receipt.json',{issues:issues.length,objects:input.objects.length,sourceUnits:input.sourceUnits.length,sourceTextBytes:input.sourceUnits.reduce((a,x)=>a+Buffer.byteLength(x.text),0),inputBytes:Buffer.byteLength(canonical(input)),schemaBytes:Buffer.byteLength(canonical(request.schema)),requestSha256:sha(fs.readFileSync(path.join(W,'request-correction.json'))),predefinedBusinessAnswer:false,productionModified:false});
 console.log(JSON.stringify(read(path.join(W,'material-receipt.json'))));
}
if(process.argv[1]===fileURLToPath(import.meta.url))prepare();
