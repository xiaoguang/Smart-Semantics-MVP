package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.sourceanalysis.app.analysis.interpretation.BusinessReadingPublicationContract;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationCheckpointReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Opens a saved output in a separate JVM, without a Provider or a writing store. */
public final class FreshBusinessPublicationReadTestSupport {
  private FreshBusinessPublicationReadTestSupport() {}

  public static void verify(Path store, ModulePublicationReference reference, String kind)
      throws Exception {
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    Path stdout = Files.createTempFile("business-publication-read-", ".stdout");
    Path stderr = Files.createTempFile("business-publication-read-", ".stderr");
    Process child = new ProcessBuilder(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
        FreshBusinessPublicationReadTestSupport.class.getName(), kind, store.toString(),
        address.runId().value(), address.analysisStepKey().name(),
        Integer.toString(address.moduleNumber()), address.moduleKey(),
        reference.moduleArtifactRoot().value(), reference.moduleReceiptId().value(),
        reference.moduleReceiptSha256().value())
        .redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
    try {
      if (!child.waitFor(30, TimeUnit.SECONDS)) {
        throw new AssertionError("independent business publication read timed out");
      }
      assertThat(child.exitValue()).withFailMessage("%s", Files.readString(stderr)).isZero();
      assertThat(Files.readString(stdout)).isEqualTo("INDEPENDENT_READ_VERIFIED\n");
    } finally {
      if (child.isAlive()) {
        child.destroyForcibly();
        child.waitFor();
      }
      Files.deleteIfExists(stdout);
      Files.deleteIfExists(stderr);
    }
  }

  public static void main(String[] arguments) throws Exception {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    ModulePublicationReference reference = new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse(arguments[2]),
            AnalysisStepKey.valueOf(arguments[3]), Integer.parseInt(arguments[4]), arguments[5]),
        ModuleArtifactRoot.parse(arguments[6]), ModuleReceiptId.parse(arguments[7]),
        Sha256Digest.parse(arguments[8]));
    try (RunStoreHandle handle = RunStoreBootstrap.open(Path.of(arguments[1]))) {
      CanonicalModuleArtifactStore modules = new FileSystemCanonicalModuleArtifactStore(
          handle, json, BusinessReadingPublicationContract.policies(json),
          new ArtifactStoreLimits(16, 2_000_000, 8_000_000, 24));
      switch (arguments[0]) {
        case "ACTIVITY" -> new ActivityExplanationCheckpointReader(modules).reopen(reference);
        case "PROCESS" -> new BusinessProcessCheckpointReader(modules).reopen(reference);
        default -> throw new IllegalArgumentException("unsupported test publication");
      }
    }
    System.out.println("INDEPENDENT_READ_VERIFIED");
  }
}
