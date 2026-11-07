import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
// Private batch invocation of the same formal presenter; no model, publication or source analysis.
public class MeasureFrozenRequests {
  public static void main(String[] args) throws Exception {
    Path source=Path.of(args[0]), destination=Path.of(args[1]);Files.createDirectory(destination);
    var codec=new CanonicalJsonCodec();var json=new ObjectMapper();var report=json.createArrayNode();
    try(var paths=Files.list(source)) {
      for(Path folder:paths.filter(Files::isDirectory).sorted().toList()) {
        if(!Files.isRegularFile(folder.resolve("reading-packet.json"))) continue;
        var input=codec.canonicalizeStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(folder.resolve("reading-packet.json"))));
        var schema=codec.canonicalizeStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(folder.resolve("response-schema.json"))));
        var packet=codec.parseCanonical(input);String instructions=Files.readString(folder.resolve("instructions.txt"));
        var request=new StructuredModelRequest(packet.path("task").path("taskRef").asText(),packet.path("task").path("taskKind").asText(),instructions,input,schema,1000000);
        Path out=destination.resolve(folder.getFileName());Files.createDirectory(out);
        Files.writeString(out.resolve("request.txt"),request.presentedPrompt(),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
        Files.write(out.resolve("schema-canonical.json"),schema.copyToByteArray(),StandardOpenOption.CREATE_NEW);
        Files.write(out.resolve("input-canonical.json"),input.copyToByteArray(),StandardOpenOption.CREATE_NEW);
        ObjectNode row=report.addObject();row.put("entry",folder.getFileName().toString());row.put("taskRef",request.taskId());
        row.put("inputJsonBytes",input.size());row.put("instructionsBytes",instructions.getBytes(StandardCharsets.UTF_8).length);row.put("schemaBytes",schema.size());
        row.put("requestBytes",request.presentedPrompt().getBytes(StandardCharsets.UTF_8).length);row.put("totalInputBytes",request.presentedUtf8Bytes());row.put("requestCharactersUtf16",request.presentedPrompt().length());
        row.put("withinKnownProcessCharacterLimit",request.presentedPrompt().length()<=1048576);row.put("withinFrozenInputByteLimit",request.presentedUtf8Bytes()<=10000000);
      }
    }
    Files.write(destination.resolve("measurements.json"),json.writerWithDefaultPrettyPrinter().writeValueAsBytes(report),StandardOpenOption.CREATE_NEW);
    System.out.println("measured="+report.size());
  }
}
