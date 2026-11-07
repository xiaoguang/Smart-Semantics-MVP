import java.nio.file.*;import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.node.*;import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation;
/** Experiment-only v6 detail adapter; all business values come from authenticated model output. */
public class ExportRepairHtml {
 public static void main(String[] a)throws Exception{
  var json=new CanonicalJsonCodec();Path w=Path.of(a[0]),template=Path.of(a[1]);
  ObjectNode catalog=(ObjectNode)json.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(w.resolve("adopted-catalog.json"))));
  ObjectNode repair=(ObjectNode)json.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(w.resolve("public-repair-view.json"))));
  String html=OntologyReviewedCompositionPresentation.scopedHtml(catalog);
  String old="fact.originalClaim.reason||fact.originalClaim.meaning||fact.originalClaim.businessMeaning||''";
  if(!html.contains(old))throw new IllegalStateException("EXACT_V6_DETAIL_ADAPTER_NOT_FOUND");
  html=html.replace(old,"fact.originalClaim.reason||fact.originalClaim.meaning||fact.originalClaim.businessMeaning||fact.originalClaim.text||''");
  old="paragraph(box,'新增连接、约束、条件、动作和结果尚无本次采用；原答和原操作条件完整保留。');";
  if(!html.contains(old))throw new IllegalStateException("EXACT_SCOPED_STATUS_ADAPTER_NOT_FOUND");
  html=html.replace(old,"paragraph(box,fact.origin==='EXPERIMENT_AUTHENTICATED_MODEL_REVIEW'?'该分项由本次真实纠正和独立核对产生，经程序校验后进入实验有效结果；原答完整保留。':'原已采用内容及历史边界保持；本次补充请查看下面的核对结果。');");
  String addon="<script id=\"semantic-repair-data\" type=\"application/json\">"+repair.toString().replace("<","\\u003c")+"</script>"+Files.readString(template);
  int end=html.lastIndexOf("</body>");if(end<0)throw new IllegalStateException("BODY");
  html=html.substring(0,end)+addon+html.substring(end);
  Files.createDirectories(w.resolve("public"));Files.writeString(w.resolve("public/business-ontology-atomic-seven-repair-20261103.html"),html,StandardCharsets.UTF_8);
  System.out.println("Generated from saved experimental adoption, using unchanged v6 layout: "+html.getBytes(StandardCharsets.UTF_8).length+" bytes");
 }
}
