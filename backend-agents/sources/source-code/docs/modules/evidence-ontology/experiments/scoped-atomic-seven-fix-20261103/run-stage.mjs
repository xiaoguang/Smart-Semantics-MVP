import fs from 'node:fs';import path from 'node:path';import {spawn,spawnSync} from 'node:child_process';import {R,W,read,save,sha} from './prepare.mjs';
const stage=process.argv[2];if(!['correction','review'].includes(stage))throw Error('stage');
const M='/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code';
const cfg=path.join(M,'.workspace/ontology-object-boundary-reading-experiment-20261102/preflight/budget-config.json');
const requestPath=path.join(W,'request-'+stage+'.json'),request=read(requestPath),grant=read(path.join(W,'grant.json'));
if(stage==='review'){const t=read(path.join(W,'calls/correction/terminal-receipt.json'));if(t.state!=='SUCCEEDED')throw Error('correction incomplete');}
for(const[p,h]of Object.entries(read(path.join(W,'protected-before.json'))))if(sha(fs.readFileSync(p))!==h)throw Error('PROTECTED_DRIFT:'+p);
const cp=fs.readFileSync(path.join(W,'classpath.txt'),'utf8').trim(),java='/Library/Java/JavaVirtualMachines/openjdk-17.jdk/Contents/Home/bin/java';
const reserve=spawnSync(java,['-Xmx128m','-cp',cp,'TwoCallBudget',W,cfg,stage,requestPath],{encoding:'utf8',maxBuffer:1000000});if(reserve.status!==0)throw Error(reserve.stderr);
const dir=path.join(W,'calls',stage);fs.mkdirSync(dir,{recursive:true});const fd=fs.openSync(path.join(dir,'process.log'),'wx');
const env={...process.env};for(const k of ['OPENAI_API_KEY','OPENAI_ADMIN_KEY','OPENAI_BASE_URL','OPENAI_ORG_ID','OPENAI_PROJECT_ID'])delete env[k];
const child=spawn(java,['-Xmx256m','-cp',cp,'ThinModelCall',requestPath,dir],{env,stdio:['ignore',fd,fd],cwd:W});
save('launch-'+stage+'.json',{stage,pid:child.pid,startedAt:new Date().toISOString(),model:request.model,effort:request.reasoningEffort,fast:true,requestSha256:sha(fs.readFileSync(requestPath)),nativeHistory:'3+1+2 unchanged',newStageNumber:stage==='correction'?1:2});
console.log('START '+stage+' model='+request.model+' effort=low fast=true; no resend');
const result=await new Promise(resolve=>{child.on('error',e=>resolve({error:e.message}));child.on('exit',(code,signal)=>resolve({code,signal}));});fs.closeSync(fd);save('process-'+stage+'.json',result);
const terminalPath=path.join(dir,'terminal-receipt.json');if(!fs.existsSync(terminalPath))throw Error('UNKNOWN_STARTED_NO_RESEND');const terminal=read(terminalPath);
const event={scopeRef:'inventory',stableIdentity:grant.stableIdentity,taskKey:request.taskId,inputFingerprint:sha(fs.readFileSync(requestPath)),terminalPath};save('event-'+stage+'.json',event);
if(terminal.requestStarted)for(const operation of ['observe',...(terminal.requestEnded?['finish']:[])]){
 const p=spawnSync(java,['-Xmx128m','-cp',cp,'BudgetBridge',operation,cfg,path.join(W,'event-'+stage+'.json'),path.join(W,'budget-'+stage+'-'+operation+'.json')],{encoding:'utf8',maxBuffer:1000000});if(p.status!==0)throw Error(p.stderr);
}
console.log('END '+stage+' '+terminal.state+' '+terminal.elapsedMillis+'ms');if(terminal.state!=='SUCCEEDED')process.exitCode=1;
