import java.nio.file.*;import java.lang.reflect.*;import com.fasterxml.jackson.databind.*;import com.fasterxml.jackson.databind.node.*;
import org.sourceanalysis.app.artifact.*;import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
/** Real new facet after-values through the existing Java leaf-adoption gate; no publication. */
public class CheckExistingAdoption {
 public static void main(String[] a)throws Exception{
  Path w=Path.of(a[0]);var j=new CanonicalJsonCodec();var n=JsonNodeFactory.instance;
  ObjectNode proof=(ObjectNode)j.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(w.resolve("java-gate-input.json"))));
  ObjectNode layer=(ObjectNode)proof.path("layer"),row=(ObjectNode)proof.path("row"),response=(ObjectNode)proof.path("response"),review=(ObjectNode)proof.path("review");
  var m=OntologyReviewedComposition.class.getDeclaredMethod("applyScopedFacetReview",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,String.class);m.setAccessible(true);
  m.invoke(null,layer,row,response,review,proof.path("expectedAuthor").asText());
  int adopted=0;for(JsonNode f:layer.path("facets")){if(!"ADOPTED".equals(f.path("disposition").asText()))throw new IllegalStateException("REAL_FACET_NOT_ADOPTED");if(!"ACCEPTED".equals(f.path("semanticReview").asText()))throw new IllegalStateException("NOT_ACCEPTED");adopted++;}
  if(adopted!=proof.path("expectedFacetCount").asInt())throw new IllegalStateException("COUNT");
  ObjectNode r=n.objectNode().put("status","PASS").put("realNewFacetsAdoptedByExistingJavaGate",adopted).put("newModelStarts",0).put("productionChanged",false).put("formalPublication",false).put("modelReviewAuthenticationStillExperimentAdapter",true);
  Files.write(w.resolve("java-adoption-gate-receipt.json"),j.encodeCanonical(r).copyToByteArray());System.out.println(r);
 }
}
