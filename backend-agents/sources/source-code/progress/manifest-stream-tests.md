# Manifest stream tests

Status: authored; production implementation is intentionally out of scope.

The bounded test change owns OntologyUseManifestReadContractTest.java only:

- The parent functional contract uses CanonicalJsonCodec as an independent oracle for exact v1 persisted bytes, unsigned fingerprint input, canonical SHA, strict object/raw reopen, all four task kinds, dependency expansions, and Unicode/escaping/newline/backslash/control/number/null recipe values.
- The fresh-JVM regression uses the Surefire test classpath, java.home/bin/java, -Xmx96m, and a 45-second timeout. The child constructs 128 LOCAL tasks sharing one 65,536-Chinese-character recipe payload (about 25 MB of persisted UTF-8), then reports only taskCount, the two SHA string lengths, and the recipe size. It does not call canonicalJson().
- The expected result before the root production fix is a bounded-child RED from the existing whole-manifest codec materialization. The test must pass only when the constructor fits the bound; raising the heap or accepting OOM is not a valid result.

No model, network, customer execution, build, production edit, framework, or committed runtime artifact was added.
