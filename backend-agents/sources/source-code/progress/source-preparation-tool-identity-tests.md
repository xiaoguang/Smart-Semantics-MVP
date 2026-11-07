# Source preparation tool identity tests

The direct factory contract tests are in `SourcePreparationToolIdentityFactoryTest`.
They pin complete-file SHA-256 for JAR CodeSources; the frozen classes-output recipe
(domain frame, unsigned UTF-8 path order, and independently framed path/bytes);
package scope and creation-order independence; rejection of links and unreadable
class bytes; zero Git-version probes for directory origins; exactly one trusted
probe with its measured value for Git origins; and use of the production anchor's
real CodeSource and running JVM properties.

The root agent owns the Maven slot. These tests have not been run here; they should
remain a direct RED until the factory and its package-private probe seam are added.
