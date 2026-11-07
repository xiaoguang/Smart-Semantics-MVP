import java.nio.file.*;
import java.io.*;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;
import com.fasterxml.jackson.databind.node.*;
import org.sourceanalysis.app.artifact.*;
/** Experiment: JDK parser supplies physical MyBatis statement ranges, never business meaning. */
public class SourceMenu {
 public static void main(String[] a)throws Exception{
  var j=new CanonicalJsonCodec();var q=j.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(a[0]))));var out=JsonNodeFactory.instance.arrayNode();
  for(var s:q.at("/input/sourceUnits")){
   String ref=s.path("ref").asText(),text=s.path("text").asText();String[] lines=text.split("\n",-1);
   if(text.stripLeading().startsWith("<?xml")){
    var f=SAXParserFactory.newInstance();f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);
    var parser=f.newSAXParser();parser.parse(new InputSource(new StringReader(text)),new DefaultHandler(){
     Locator loc;int depth=0,start;String tag,id;
     public void setDocumentLocator(Locator l){loc=l;}
     public void startElement(String uri,String local,String name,Attributes attrs){depth++;if(depth==2&&Set.of("select","insert","update","delete").contains(name)){tag=name;id=attrs.getValue("id");start=loc.getLineNumber();while(start>1&&!lines[start-1].contains("<"+name))start--;}}
     public void endElement(String uri,String local,String name){if(depth==2&&tag!=null&&name.equals(tag)){out.addObject().put("unitRef",ref+"::"+tag+"::"+id).put("sourceRef",ref).put("physicalKind",tag).put("statementId",id).put("startLine",start).put("endLine",loc.getLineNumber());tag=null;id=null;}depth--;}
    });
   }else out.addObject().put("unitRef",ref+"::source").put("sourceRef",ref).put("physicalKind","supplied-source-unit").putNull("statementId").put("startLine",1).put("endLine",lines.length);
  }
  Files.write(Path.of(a[1]),j.encodeCanonical(out).copyToByteArray(),StandardOpenOption.CREATE_NEW);System.out.println("Physical units: "+out.size());
 }
}
