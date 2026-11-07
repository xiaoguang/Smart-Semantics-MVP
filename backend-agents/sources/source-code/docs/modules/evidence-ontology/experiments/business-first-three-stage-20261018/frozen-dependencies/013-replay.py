"""Reopen the exact prepared/sent request and raw result through the same port."""
import json,sys
import adapter as p

def replay(stage):
 task=p.HERE/'business'/stage;p.verify_frozen_stage(task);meta,source,_=p.assemble()
 prior=None
 if stage=='B':prior=p.legacy(p.read(p.HERE/'business/A/response-parsed.json'))
 if stage=='C':prior={s:p.legacy(p.read(p.HERE/'business'/s/'response-parsed.json')) for s in ['A','B']}
 data,schema,request,instructions,measurement=p.build_request(stage,meta,source,prior)
 assert request.encode()==(task/'request.txt').read_bytes()
 assert p.encoded(schema).encode()==(task/'response-schema.json').read_bytes()
 assert data==p.read(task/'input-canonical.json') and measurement==p.read(task/'measurements.json')
 answer,report,derived=p.evaluate(stage,(task/'response.txt').read_bytes(),data,schema)
 if answer is not None:assert answer==p.read(task/'response-parsed.json')
 assert report==p.read(task/'inspection.json')
 if derived is not None:assert derived==p.read(task/'program-derived.json')
 result={'stage':stage,'completeRequestBytesEqual':True,'activeSchemaBytesEqual':True,'rawRunAndEventSealVerified':True,'diagnosticsEqual':True,'projectionEqual':True,'modelCalls':0,'formalJavaMigrationVerified':False,'structureValid':report['structureValid']}
 p.write(p.HERE/('replay-'+stage+'.json'),result);print(json.dumps(result,ensure_ascii=False,indent=2))
if __name__=='__main__':replay(sys.argv[1])
