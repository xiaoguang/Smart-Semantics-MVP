"""Offline reopen of the exact ports; no Provider and no repair of artifacts."""
import json, sys
import adapter as a

def replay(stage):
 p=a.HERE/'business'/stage;a.verify_frozen_stage(p);meta,source,_=a.assemble()
 prior=None
 if stage=='B':prior=a.strict_response(a.HERE/'business/A/response.txt')
 if stage=='C':prior={s:a.strict_response(a.HERE/'business'/s/'response.txt') for s in ['A','B']}
 data,schema,request,instructions,measurement=a.build_request(stage,meta,source,prior)
 assert request.encode()==(p/'request.txt').read_bytes(),'Reopened request bytes changed'
 assert a.encoded(schema).encode()==(p/'response-schema.json').read_bytes(),'Reopened Schema bytes changed'
 assert data==a.read(p/'input-canonical.json')
 assert measurement==a.read(p/'measurements.json')
 answer,report,derived=a.evaluate(stage,(p/'response.txt').read_bytes(),data,schema,prior)
 assert answer==a.read(p/'response-parsed.json')
 assert report==a.read(p/'inspection.json')
 if derived is not None:assert derived==a.read(p/'program-derived.json')
 result={'stage':stage,'completeRequestBytesEqual':True,'activeSchemaBytesEqual':True,'actualRawAnswerReparsed':True,
         'diagnosticsEqual':True,'projectionEqual':True,'modelCalls':0,'formalJavaMigrationVerified':False,
         'structureValid':report['structureValid']}
 a.write(a.HERE/('replay-'+stage+'.json'),result);print(json.dumps(result,ensure_ascii=False,indent=2))

if __name__=='__main__':replay(sys.argv[1])
