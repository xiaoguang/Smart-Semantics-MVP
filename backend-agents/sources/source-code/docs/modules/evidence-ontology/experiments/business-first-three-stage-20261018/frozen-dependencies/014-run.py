"""One real A or B, unchanged authenticated Provider; no business repair loop."""
import datetime, hashlib, json, os, shutil, signal, subprocess, sys, time
from pathlib import Path
from adapter import BASE
verify_preflight=BASE.verify_preflight
B=Path(__file__).resolve().parent;stage=sys.argv[1];assert stage in ('A','B','C')
def read(p):return json.loads(p.read_text())
def sha(p):return hashlib.sha256(Path(p).read_bytes()).hexdigest()
def write(p,v):p.write_text(json.dumps(v,ensure_ascii=False,indent=2))
prepared=B/'prepared'/stage;freeze=read(prepared/'freeze.json');assert freeze['ready'] and freeze['stage']==stage
for p,h in freeze['files'].items():assert sha(p)==h,('Frozen artifact drift',p)
assert verify_preflight(prepared), 'Preflight is stale or missing current request/schema/freeze binding'
old=read(B.parent/'local-subject-flat-delivery-20261017/business/run.json');args=list(old['args'])
assert args[args.index('--model')+1]=='gpt-5.6-luna' and 'model_reasoning_effort="low"' in args
assert not (B/'business'/stage).exists(), 'Never overwrite a started task'
env=dict(os.environ)
for k in ['OPENAI_API_KEY','OPENAI_ADMIN_KEY','OPENAI_BASE_URL','OPENAI_ORG_ID','OPENAI_PROJECT_ID']:env.pop(k,None)
state_probe=Path.home()/'.codex'
import tempfile
with tempfile.TemporaryFile(dir=str(state_probe)) as f:
 f.write(b'entity-use-state-preflight');f.flush()
login=subprocess.run([args[0],'login','status'],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,env=env,text=True)
preflight_dir=B/'provider-preflight';preflight_dir.mkdir(exist_ok=True)
write(preflight_dir/(stage+'.json'),{'stateDirectory':str(state_probe),'createWriteRemoveSucceeded':True,'loginExitCode':login.returncode,'chatgptBound':'chatgpt' in login.stdout.lower()})
assert login.returncode==0 and 'chatgpt' in login.stdout.lower()
out=B/'business'/stage;out.mkdir(parents=True,exist_ok=False)
for n in ['request.txt','input-canonical.json','response-schema.json']:shutil.copyfile(prepared/n,out/n)
for n in ['instructions.txt','freeze.json','measurements.json','preflight.json','source-coverage.json','source-text.txt']:shutil.copyfile(prepared/n,out/n)
shutil.copyfile(out/'response-schema.json',out/'schema-canonical.json')
isolated=Path('/private/tmp')/('business-first-'+stage+'-'+datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%S'));isolated.mkdir()
args[args.index('--cd')+1]=str(isolated);args[args.index('--output-schema')+1]=str(out/'response-schema.json');args[args.index('--output-last-message')+1]=str(out/'response.txt')
(out/'login-status.txt').write_text(login.stdout);assert login.returncode==0 and 'chatgpt' in login.stdout.lower()
measurement=read(prepared/'measurements.json')
run={'state':'STARTED','stage':stage,'model':'gpt-5.6-luna','effort':'low','design':'business-first-three-stage-experiment-20261018','args':args,'startedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'frameworkAutomaticRetries':0,'cliInternalRetriesDisabled':False,'inputBytesIncludingSchema':measurement['totalInputBytes'],'requestSHA256':sha(out/'request.txt'),'schemaSHA256':sha(out/'response-schema.json'),'freezeSHA256':sha(out/'freeze.json')}
write(out/'run.json',run);start=time.monotonic();stop=None
with (out/'request.txt').open('rb') as stdin,(out/'events.jsonl').open('wb') as stdout,(out/'stderr.txt').open('wb') as stderr:
 p=subprocess.Popen(args,stdin=stdin,stdout=stdout,stderr=stderr,env=env);run['pid']=p.pid;write(out/'run.json',run)
 while p.poll() is None:
  if time.monotonic()-start>900:
   stop='EXPERIMENT_DEADLINE';p.send_signal(signal.SIGINT)
   try:p.wait(timeout=5)
   except subprocess.TimeoutExpired:p.kill();p.wait()
   break
  time.sleep(.1)
run.update(state='COMPLETED' if p.returncode==0 and stop is None else 'FAILED',exitCode=p.returncode,stopReason=stop,elapsedSeconds=time.monotonic()-start,finishedAt=datetime.datetime.now(datetime.timezone.utc).isoformat())
if (out/'response.txt').exists():run.update(responseBytes=(out/'response.txt').stat().st_size,responseSHA256=sha(out/'response.txt'))
run['eventsSHA256']=sha(out/'events.jsonl')
run['cliRetryAnnouncements']=(out/'stderr.txt').read_text(errors='replace').count('retrying sampling request')
write(out/'run.json',run);print(json.dumps({k:v for k,v in run.items() if k!='args'},ensure_ascii=False,indent=2))
raise SystemExit(0 if run['state']=='COMPLETED' else 1)
