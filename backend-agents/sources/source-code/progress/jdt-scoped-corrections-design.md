# Progress: JDT 逐调用归属与外部边界限定设计

- Status: DESIGN WRITTEN AND STATICALLY CHECKED; no implementation or customer rerun.
- Scope: JDT Core/LS adapter, Step03 call status and the Step02 readiness text only. Four independent technical CLI commands and cross-run storage are coordinated by the owning design task.
- Source of approval: 2026-09-29 user-approved four-command design scope includes backlog 21.1 and 21.3. Lombok 21.2 and the 51-second wait have bounded verification only.

## Current evidence

- `JdtSyntaxReader` uses `ASTParser.setResolveBindings(true)` and `setBindingsRecovery(true)`, but projects only annotation type bindings. `CallSiteView` and `Declaration` have no method-binding identity.
- `JdtNavigationResolver.resolve` currently assigns every hierarchy target whose `fromRange` contains the call's navigation start. `EntryCodeCollector` then queues every located repository candidate. Fixed-source acceptance records inner `Convert.toInt(...)` with an outer `setPageSize(...)` candidate and `accountHead.getBillNo()` with two unrelated `GeneratedCriteria` candidates, all wrong additions originating only from hierarchy.
- A normal empty definition response is observed for `Long.parseLong(...)`; it is not evidence of an external target. `EntryCodeCollector` currently turns every targetless call into `UNRESOLVED_CALL`. Query exceptions currently stop the entry rather than producing a precise call-level classification.
- The 30-second wait/late response cache correction has 43 directly related passing tests in an earlier work unit. A subsequent fixed-source seven-entry focused experiment used the repaired code but still saw first-wait timeouts; it was not formally published and did not pass full call-accuracy acceptance. The cause of the approximately 51-second document-lifecycle wait remains unconfirmed; this design neither reimplements that fix nor introduces a scheduler.

## Primary-source checks

- [JDT ASTParser](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/dom/ASTParser.html): `setSource(char[])` needs an explicit environment and unit name for bindings; binding resolution has time/space cost and recovery can yield otherwise missing bindings.
- [JDT MethodInvocation](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/dom/MethodInvocation.html): `resolveMethodBinding()` returns the invoked method binding or null. Other supported AST call kinds must use their corresponding JDT binding method; this is a design requirement, not a claim that the current helper does it.
- [JDT IMethodBinding](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/dom/IMethodBinding.html): `getMethodDeclaration()` normalizes generic/raw reference bindings to their declaration; `overrides` is a JDT relation operation, but one false result cannot prove a runtime implementation is impossible.
- [JDT IBinding](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/dom/IBinding.html): `isRecovered()` marks recovery-created bindings, `isEqualTo` compares available keys across parse clusters, and raw `equals` is object identity. Recovered keys exist but are not sound proof of a source edge.
- [JDT ITypeBinding](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/dom/ITypeBinding.html): `isFromSource()` distinguishes source-origin type bindings from precompiled binary types; its `false` value also covers non-class type kinds, so binary classification requires a resolved class/interface declaration and validated environment.
- [Lombok Eclipse integration](https://projectlombok.org/setup/eclipse), [ECJ agent path](https://projectlombok.org/setup/ecj), [execution path](https://projectlombok.org/contributing/lombok-execution-path), and [delombok](https://projectlombok.org/features/delombok): supported paths exist, but neither simply adding the dependency JAR nor the current unmodified helper launch proves generated members are available. Delombok changes source text/positions and cannot silently replace frozen source positions.

## Target decision and risks

- Use Core's per-call method binding as a narrow evidence field and compare it with Core declaration bindings after `getMethodDeclaration()`, using `isEqualTo`/key equality only inside one frozen environment. Exact source occurrence remains the identity of the call. A hierarchy `fromRange` that also spans another nested AST call must not attach its target to that call merely by containment.
- Keep LS implementation results as possible dynamic targets. JDT `overrides` may affirm a relation; it must not become a custom negative filter that discards legal polymorphism or interface implementations. If identities disagree, store the tool observation as unconfirmed and do not expand it as a definite edge. If Core binding is unavailable but a point-specific LS definition uniquely lands on a catalog declaration, that exact tool result may confirm the static declaration with a binding limitation; ambiguous hierarchy observations cannot.
- Confirmed binary external identity or an LS library URI may close an external boundary without a repository body. Empty results, inaccessible URI, simple names, missing/recovered binding, and failed queries cannot do that. Query failure keeps operation/cause and any partial observations but prevents a complete-call assertion.
- Candidate versioning for the owning matrix: `jdt-syntax-v3 -> v4`, `java-code-index-v2 -> v3`, technical Step03 module producer `v3 -> v4`; historical readers retain exact old-version validation and no rewrite. Step02 environment/readiness remains v1, JDK selection and `diagnosticCoverage=UNCONFIRMED` stay unchanged.
- Acceptance requires the named nested-call wrong edges gone, true inner targets and overloads retained, multi-implementation cases retained, confirmed JDK/third-party boundaries separated from unknown and failed queries, and Step04/05 not receiving a false Mapper/SQL edge. If JDT binding is missing or the raw LS result cannot uniquely establish ownership, the result remains unconfirmed; no source-name resolver is added.

## Verification and handoff

- Design-only checks: code/document inspection, official-source retrieval, targeted `git diff --check` and scoped status inspection. No JDT, Maven, tests, customer source scan, publication, or model call in this work unit.
- Owning detailed contracts: `docs/modules/java-code-engines/jdt-engine.md`, `docs/modules/technical-analysis/java-readiness.md`, `docs/analysis-steps/03-program-graphs.md`.
- Open implementation risk: exact JDT behavior for the fixed-source nested calls, interface implementations and Lombok-generated members remains to be measured in a separately authorized focused run. The 51-second wait cause remains unknown.
