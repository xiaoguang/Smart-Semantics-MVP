import fs from 'node:fs';import path from 'node:path';import assert from 'node:assert/strict';import{fileURLToPath}from'node:url';
export{read,sha,canonical,closed}from'../scoped-semantic-two-call-20261103/prepare.mjs';
import{read,sha,canonical,closed}from'../scoped-semantic-two-call-20261103/prepare.mjs';
export const D=path.dirname(fileURLToPath(import.meta.url)),R=path.resolve(D,'../../../../..'),OLD=path.join(R,'.workspace/scoped-semantic-two-call-20261103'),W=path.join(R,'.workspace/scoped-atomic-seven-fix-20261103');
export const save=(name,v)=>{const p=path.join(W,name);fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,JSON.stringify(v,null,2)+'\n',{flag:'wx'});};
const str={type:'string'},arr=x=>({type:'array',items:x}),enm=values=>({type:'string',enum:values}),nul=x=>({anyOf:[x,{type:'null'}]}),ref=k=>({$ref:'#/$defs/'+k});
export const CORRECT=`你是固定问题的业务本体纠正者。只处理输入的七个未决位置。业务答案由你阅读得出，不预设父对象；独立身份、有限组成、普通关联、展示入口分别判断。有独立ID或某次创建缺仓库不能单独证明/否定全部组成；多个普通关联可以并存。边界结论限定已给材料，不承诺全生命周期绝不组成。
每个issueAnswers直接包含本问题的原子items，不创建localKey或跨问题引用表。已有采用内容不能修改、撤回或重造；已有准确内容能回答问题就用REUSE_EXISTING，只填existingItemRef，不重填业务内容。新增内容用NEW_STATEMENT，业务text只写一个命题，kind、对象、既有关系、操作和依据准确对应。一个查询条件和一个保存动作分别写；边界判断是独立命题，不必重复写所有已经采用的动作。
BOUNDARY必须说明有限范围，boundaryDecision自行判断；不把普通关联推为排他组成。其他陈述使用给定ownerRelationRef，operationUnitRef选实际代码单元。条件是允许/过滤条件，动作是实际写入/处理，未知效果属于LIMITATION。不能将商品或其他状态的清理借给序列号。
证据只选择unitRef及源单元内1-based起止行，程序会从原文取回，不抄引文。XML的列表查询和计数查询是两个不同代码单元；同一句重复出现不表示不存在。操作声明需由该方法/SQL或准确依赖支持，不能拿删除SQL证明Service的删除前检查。
旧原答、旧核对及机械诊断是待核材料，不是标准答案。精确指出确实缺少什么；已提供的方法不能再声称没给。只输出合同JSON，不写作者、接受状态或正式发布标记。`;
export function schema(input){
 const ids=input.objects.map(o=>o.objectRef),units=input.codeUnits.map(u=>u.unitRef),records=input.acceptedRecords.map(x=>x.itemRef),relations=input.acceptedRecords.filter(x=>x.kind==='ASSOCIATION').map(x=>x.itemRef);
 const defs={evidence:closed({unitRef:enm(units),startLine:{type:'integer'},endLine:{type:'integer'}})};
 defs.item={anyOf:[closed({mode:{type:'string',const:'REUSE_EXISTING'},existingItemRef:enm(records)}),closed({mode:{type:'string',const:'NEW_STATEMENT'},kind:enm(['BOUNDARY','CONDITION','ACTION','CONSTRAINT','LIMITATION']),subjectRef:enm(ids),ownerRelationRef:nul(enm(relations)),boundaryDecision:nul(enm(['PART_WHOLE','INDEPENDENT_WITH_ASSOCIATIONS','ASSOCIATION_ONLY','UNRESOLVED'])),relatedObjectRefs:arr(enm(ids)),scope:str,text:str,operationUnitRef:nul(enm(units)),evidence:arr(ref('evidence'))})]};
 defs.answer=closed({outcome:enm(['ADD_OR_REUSE','INSUFFICIENT']),items:arr(ref('item')),missingEvidence:arr(str)});
 return {...closed({schemaVersion:{type:'string',const:'scoped-atomic-correction-response-v1'},issueAnswers:closed(Object.fromEntries(input.issues.map(i=>[i.issueRef,ref('answer')])))}),$defs:defs};
}
function walkFiles(dir){return fs.readdirSync(dir,{withFileTypes:true}).flatMap(e=>e.isDirectory()?walkFiles(path.join(dir,e.name)):[path.join(dir,e.name)]);}
export function prepare(){
 fs.mkdirSync(W,{recursive:true});assert(!fs.existsSync(path.join(W,'request-correction.json')),'already prepared');
 const oldQ=read(path.join(OLD,'request-correction.json')),audit=read(path.join(OLD,'adoption-receipt.json')),oldP=read(path.join(OLD,'calls/correction/response.json')),oldR=read(path.join(OLD,'calls/review/response.json')),base=read(path.join(OLD,'adopted-catalog.json'));
 const issues=audit.issueResolutions.filter(x=>x.state!=='RESOLVED_AND_ADOPTED').map(x=>{const i=oldQ.input.issues.find(i=>i.issueRef===x.issueRef);return {...i,previousProposal:oldP.issueResolutions[x.issueRef],previousReview:oldR.issueReviews[x.issueRef],actualProblems:x.problems};});assert.equal(issues.length,7);
 const all=base.derivedView.scopedRelations,adopted=[...all.adoptedItems,...all.facets.filter(x=>x.disposition==='ADOPTED')];
 const acceptedRecords=adopted.map(x=>({itemRef:x.itemRef,kind:x.kind,facet:x.facet||null,fromRef:x.fromRef,toRef:x.toRef,ownerRelationRef:x.ownerRelationRef||null,scope:x.scopeRef,claim:x.originalClaim,sourcePositions:x.sourcePositions}));
 const sourceUnits=oldQ.input.sourceUnits.map(u=>({sourceRef:u.ref,file:u.file,lineCount:u.text.split('\n').length,numberedText:u.text.split('\n').map((l,i)=>(i+1)+'|'+l).join('\n')}));
 const input={schemaVersion:'scoped-atomic-correction-material-v1',sourceBasis:oldQ.input.sourceBasis,objects:oldQ.input.objects,issues,acceptedRecords,sourceUnits,codeUnits:read(path.join(W,'code-units.json')),protection:{acceptedResults:'READ_ONLY',noNewObjects:true,noNewRelations:true,noPredefinedParent:true,onlyFixedSevenIssues:true}};
 save('issue-plan.json',issues);save('source-bodies.json',oldQ.input.sourceUnits);save('base-reference.json',{catalogPath:path.join(OLD,'adopted-catalog.json'),sha256:sha(fs.readFileSync(path.join(OLD,'adopted-catalog.json'))),previousHtml:path.join(OLD,'public/business-ontology-two-call-repair-20261103.html')});
 const protectedFiles={...read(path.join(OLD,'protected-before.json')),...Object.fromEntries(walkFiles(OLD).map(p=>[p,sha(fs.readFileSync(p))]))};for(const[p,h]of Object.entries(protectedFiles))assert.equal(sha(fs.readFileSync(p)),h);save('protected-before.json',protectedFiles);
 const oldGrant=read(path.join(OLD,'grant.json')),priorHistory={...oldGrant.priorHistory,...Object.fromEntries(walkFiles(OLD).map(p=>[p,sha(fs.readFileSync(p))]))};
 save('grant.json',{schemaVersion:'atomic-seven-explicit-two-call-grant-v1',stableIdentity:oldGrant.stableIdentity,originalNativeStarts:3,priorSupplementalStarts:3,priorBreakdown:'3 native + 1 old supplement + 2 previous real semantic calls',maxAdditionalStarts:2,authorizedStages:['correction','review'],userAuthorization:'允许追加两次Luna/low、fast定向调用：先纠正，再独立核对；保留已经修复的，不改生产、不重跑395项。',priorHistory,issuePlanSha256:sha(issues),officialPublicationAllowed:false});
 const request={...oldQ,taskId:'scoped-atomic-seven-correction-20261103',taskKind:'ONTOLOGY_ATOMIC_ISSUE_CORRECTION',systemInstructions:CORRECT,input,schema:schema(input),maxOutputBytes:100000};save('request-correction.json',request);
 save('material-receipt.json',{issues:issues.length,acceptedRecords:acceptedRecords.length,sourceUnits:sourceUnits.length,codeUnits:input.codeUnits.length,sourceTextBytes:oldQ.input.sourceUnits.reduce((n,u)=>n+Buffer.byteLength(u.text),0),inputBytes:Buffer.byteLength(canonical(input)),schemaBytes:Buffer.byteLength(canonical(request.schema)),productionModified:false,businessAfterValuesPrefilled:false,oldHistoryPreserved:'3+1+2'});console.log(JSON.stringify(read(path.join(W,'material-receipt.json'))));
}
if(process.argv[1]===fileURLToPath(import.meta.url))prepare();
