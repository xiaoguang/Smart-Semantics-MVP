#!/usr/bin/env bash
set -euo pipefail
experiment_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
framework_root="$(cd -- "${experiment_dir}/../../../../.." && pwd -P)"
java_home="${SOURCE_ANALYSIS_JAVA_HOME:-/Library/Java/JavaVirtualMachines/openjdk-17.jdk/Contents/Home}"
output_dir="${1:-${framework_root}/.workspace/scoped-semantic-zero-model-20261103}"
report="${framework_root}/target/surefire-reports/TEST-org.sourceanalysis.app.analysis.knowledge.OntologyScopedRelationFacetTest.xml"
classpath="$(python3 - "${report}" "${framework_root}" <<'PY'
import pathlib,sys,xml.etree.ElementTree as X
p,root=pathlib.Path(sys.argv[1]),pathlib.Path(sys.argv[2]).resolve()
properties=X.parse(str(p)).findall('./properties/property')
cp=next(x.get('value') for x in properties if x.get('name')=='java.class.path')
entries=[]
for value in cp.split(':'):
 q=pathlib.Path(value).resolve()
 if q==root/'target/classes' or (q.is_file() and q.suffix=='.jar' and '.m2/repository' in str(q)):
  if str(q) not in entries:entries.append(str(q))
assert str(root/'target/classes') in entries
print(':'.join(entries))
PY
)"
mkdir -p -- "${output_dir}"
python3 - "${java_home}/bin/java" "${classpath}" "${experiment_dir}" "${framework_root}" "${output_dir}" <<'PY'
import json,pathlib,resource,subprocess,sys,time
java,cp,experiment,root,output=sys.argv[1:]
args=[java,'-Xmx512m','-cp',cp,str(pathlib.Path(experiment)/'ScopedSemanticExperiment.java'),root,output]
start=time.monotonic();result=subprocess.run(args)
usage=resource.getrusage(resource.RUSAGE_CHILDREN)
metrics={'exitCode':result.returncode,'wallSeconds':time.monotonic()-start,
         'peakRssBytes':usage.ru_maxrss if sys.platform=='darwin' else usage.ru_maxrss*1024,
         'measurement':'getrusage(RUSAGE_CHILDREN), one Java child including source-file compilation',
         'javaProcesses':1,'heapLimitBytes':512*1024*1024,'modelStarts':0}
(pathlib.Path(output)/'process-metrics.json').write_text(json.dumps(metrics,indent=2)+'\n')
sys.exit(result.returncode)
PY
