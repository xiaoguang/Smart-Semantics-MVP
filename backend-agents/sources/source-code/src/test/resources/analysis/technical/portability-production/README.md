# Native production portability acceptance

These are framework-owned neutral source fixtures, not saved business answers or a customer application. `project/` contains one real MVC endpoint, a service, a MyBatis mapper/XML and a finite Vue request chain with one unresolved sibling method. No fixture source is executed as an application.

`TechnicalPortabilityProductionIT` copies the project to the explicitly selected acceptance directory. The direct variant uses Spring WebMVC 6.1.6 and MyBatis 3.5.16. The transitive variant builds an ordinary empty `shared-runtime` JAR with those official dependencies and makes the application depend only on that JAR. Official Maven goals generate the classpath and evaluated POM; no Spring/MyBatis API classes or compilation-result JSON are manufactured. The Maven build runs only the framework fixture, offline, with tests skipped. Compiler-plugin `release=17` is explicit, as required by the existing evaluated-settings contract.

Required explicit test properties:

- `sourceanalysis.portability.workDirectory`: absolute, fresh receipt/fixture directory outside the fixture source.
- `sourceanalysis.portability.jdtInstallation`: real JDT LS distribution with `bin/jdtls` and normal platform configuration/plugins.
- `sourceanalysis.portability.toolJavaHome`: JDK supported by that real JDT release and the separately built syntax helper.
- `sourceanalysis.portability.targetJavaHome`: actual Java 17 target platform.
- `sourceanalysis.portability.nodeExecutable`: Node satisfying the locked helper's engines.
- `sourceanalysis.portability.runtimeClasspath`: formal `target/classes` plus official runtime dependencies only; never `target/test-classes`.
- Optional `sourceanalysis.portability.measure=true`: `/usr/bin/time -l` for actual RSS, with required OS permission. A failed measurement is a failure, not a silently successful command.

Build the framework's same-release syntax helper first. Install the framework Node dependencies with `npm ci --ignore-scripts --engine-strict` (`--offline` when cached). Use the explicit Java17 Maven toolchain, compile only these ITs and invoke their exact selectors with Surefire/Failsafe; the repository-wide test lifecycle is not part of this acceptance.

The native IT starts `bin/source-analysis` in independent JVMs for source preparation, collection, persistence, assembly and artifact/inspect queries. Both variants must produce formally installed entry evidence with real Java calls, mapper SQL, page/wrapper parameters and source-bound diagnostics. Every command, stdout, stderr, exit code and duration is retained. Old application API JARs with one-byte class entries and injected `JavaCodeSession` implementations remain useful unit fixtures but cannot replace this gate.

After native completion, `TechnicalPortabilityMaterialHandoffIT` reads those exact installed outputs, independently authenticates R0, opens saved Java/persistence through their production Readers and uses the actual Node source projector. It verifies the normal planner/RequestFactory/executor sends real material to an isolated scripted Provider. The deliberately empty `{}` reply must be rejected; this proves request transport and local failure, not successful business recognition. It never launches Luna or publishes a new business answer. Existing business data is checked separately with one read-only production export.

Known limits remain explicit: the finite Vue shape, explicit evaluated compiler settings, API-entry presence rather than library behavior, no runtime deployment proof, no arbitrary dynamic JS/TypeScript, and no customer-wide semantic acceptance. Process time includes any observed JDT/LSP shutdown wait; do not subtract it or infer customer-scale memory from this project.
