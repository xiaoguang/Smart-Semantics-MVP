package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Compiles a source menu from one verified scoped outcome and frozen physical source. */
public final class OntologyRefinementSourceMenu {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private OntologyRefinementSourceMenu() {}
  public static ObjectNode compile(ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis,
      OntologyVerifiedScopedSelection selection, OntologyUsePublishedOutcome outcome,
      String taskRef, String expectedSourceKey, VerifiedSourceTextSet texts) {
    ObjectNode sourceMap = outcome.sourceMap();
    if (sourceMap == null || !sourceMap.path("sourceLocators").isArray()) throw invalid();
    String sourceKey = text(sourceMap, "sourceKey");
    if (!sourceKey.equals(expectedSourceKey)) throw invalid();
    Map<String, VerifiedSourceTextDocument> documents = new LinkedHashMap<>();
    for (var document : texts.documents()) {
      if (documents.putIfAbsent(document.path(), document) != null) throw invalid();
    }
    ObjectNode menu = JsonNodeFactory.instance.objectNode();
    menu.put("schemaVersion", "ontology-refinement-source-menu-v1");
    menu.set("baseCatalogCheckpoint", moduleNode(checkpoint));
    menu.put("taskRef", taskRef);
    ArrayNode items = menu.putArray("items");
    ArrayNode gaps = menu.putArray("gaps");
    Set<String> units = new LinkedHashSet<>();
    for (JsonNode node : sourceMap.path("sourceLocators")) {
      if (!(node instanceof ObjectNode locator)) throw invalid();
      String unit = text(locator, "unitRef");
      if (!units.add(unit)) throw invalid();
      JsonNode pathNode = locator.get("path");
      VerifiedSourceTextDocument document =
          pathNode != null && pathNode.isTextual() && !pathNode.textValue().isBlank()
              ? documents.get(pathNode.textValue())
              : null;
      RefinementSourceSlice slice = readRegisteredSourceSlice(locator, document);
      if (slice.reason() != null) {
        gaps.addObject().put("sourceRef", unit).put("reason", slice.reason());
        continue;
      }
      String path = text(locator, "path");
      byte[] body = slice.utf8();
      ObjectNode identity = JsonNodeFactory.instance.objectNode();
      identity.put("taskRef", taskRef).put("sourceKey", sourceKey).put("sourceRef", unit);
      identity.set("locator", locator.deepCopy());
      String id = sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
      ObjectNode item = items.addObject();
      item.put("shortKey", "locator-" + id)
          .put("sourceTaskRef", taskRef)
          .put("sourceKey", sourceKey)
          .put("sourceRef", unit)
          .put("blockRef", "locator-slice-v1-" + id)
          .put("mode", "LOCATOR_SLICE");
      ObjectNode physical = item.putObject("physical");
      physical.put("path", path).put("sha256", slice.fileSha256());
      physical
          .putObject("range")
          .put("startOffsetUtf16", slice.startOffsetUtf16())
          .put("lengthUtf16", slice.lengthUtf16());
      item.put("bodySha256", sha256(body)).put("bodyByteCount", body.length);
    }
    if (items.isEmpty()) throw invalid();
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.set("issued", menu.deepCopy());
    receipt.set(
        "sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis));
    receipt.set("selection", OntologyPublicationSupport.metadataNode(selection));
    receipt.set("outcome", outcome.toJson());
    receipt.set("sourceMap", sourceMap);
    menu.put(
        "sourceMenuReceiptSha256", sha256(CANONICAL.encodeCanonical(receipt).copyToByteArray()));
    return menu;
  }

  /** Compiles only registered, authenticated physical slices; no business ownership inference. */
  public static ObjectNode compileAtomicUnits(VerifiedSourceTextSet texts, ArrayNode registeredUnits) {
    Map<String,VerifiedSourceTextDocument> documents=new LinkedHashMap<>();
    for(var doc:texts.documents())if(documents.putIfAbsent(doc.path(),doc)!=null)throw invalid();
    ObjectNode result=JsonNodeFactory.instance.objectNode().put("schemaVersion","ontology-scoped-atomic-source-menu-v1");
    ArrayNode bodies=result.putArray("sourceUnits"),units=result.putArray("codeUnits");Set<String> ids=new LinkedHashSet<>();
    for(JsonNode row:registeredUnits){
      if(!(row instanceof ObjectNode r))throw invalid();String id=text(r,"id");if(!ids.add(id))throw invalid();
      var doc=documents.get(text(r,"relativePath"));if(doc==null||!doc.sha256().value().equals(text(r,"sourceSha256")))throw invalid();
      String full;
      try{full=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
          .decode(java.nio.ByteBuffer.wrap(doc.rawUtf8().copyToByteArray())).toString();}
      catch(java.nio.charset.CharacterCodingException e){throw invalid();}
      String[] lines=full.split("\n",-1);
      if(!r.path("lineStart").isIntegralNumber()||!r.path("lineEnd").isIntegralNumber()||!r.path("lineStart").canConvertToInt()||!r.path("lineEnd").canConvertToInt())throw invalid();
      int start=r.path("lineStart").intValue(),end=r.path("lineEnd").intValue();
      if(start<1||end<start||end>lines.length)throw invalid();
      String body=String.join("\n",java.util.Arrays.copyOfRange(lines,start-1,end));
      String digest=text(r,"bodySha256");
      if(!sha256(body.getBytes(StandardCharsets.UTF_8)).equals(digest)){
        if(end>=lines.length||!sha256((body+"\n").getBytes(StandardCharsets.UTF_8)).equals(digest))throw invalid();body+="\n";
      }
      bodies.addObject().put("ref",id).put("text",body).set("physical",r.deepCopy());
      if(body.stripLeading().startsWith("<?xml")||body.stripLeading().startsWith("<mapper"))atomicXmlUnits(id,body,units);
      else units.addObject().put("unitRef",id+"::source").put("sourceRef",id).put("physicalKind","supplied-source-unit")
          .putNull("statementId").put("startLine",1).put("endLine",body.split("\n",-1).length);
    }
    return result;
  }
  private static void atomicXmlUnits(String id,String body,ArrayNode units){
    try{
      var factory=javax.xml.parsers.SAXParserFactory.newInstance();
      factory.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING,true);
      factory.setFeature("http://xml.org/sax/features/external-general-entities",false);
      factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);
      var reader=factory.newSAXParser().getXMLReader();String[] lines=body.split("\n",-1);
      class Handler extends org.xml.sax.helpers.DefaultHandler implements org.xml.sax.ext.DeclHandler {
        org.xml.sax.Locator locator;int depth,start;String tag,statement;Set<String> seen=new LinkedHashSet<>();
        public void setDocumentLocator(org.xml.sax.Locator l){locator=l;}
        public void startElement(String uri,String local,String name,org.xml.sax.Attributes a)throws org.xml.sax.SAXException{
          depth++;if(depth==2&&Set.of("select","insert","update","delete").contains(name)){
            tag=name;statement=a.getValue("id");if(statement==null||statement.isBlank()||!seen.add(statement))throw new org.xml.sax.SAXException("ambiguous statement");
            start=locator.getLineNumber();while(start>1&&!lines[start-1].contains("<"+name))start--;
          }
        }
        public void endElement(String uri,String local,String name){
          if(depth==2&&tag!=null&&name.equals(tag)){
            units.addObject().put("unitRef",id+"::"+tag+"::"+statement).put("sourceRef",id).put("physicalKind",tag)
                .put("statementId",statement).put("startLine",start).put("endLine",locator.getLineNumber());tag=null;
          }depth--;
        }
        public void elementDecl(String n,String m){} public void attributeDecl(String e,String a,String t,String m,String v){}
        public void internalEntityDecl(String n,String v)throws org.xml.sax.SAXException{throw new org.xml.sax.SAXException("entity declaration unsupported");}
        public void externalEntityDecl(String n,String p,String s)throws org.xml.sax.SAXException{throw new org.xml.sax.SAXException("entity declaration unsupported");}
      }
      var handler=new Handler();reader.setContentHandler(handler);reader.setProperty("http://xml.org/sax/properties/declaration-handler",handler);
      reader.setEntityResolver((publicId,systemId)->new org.xml.sax.InputSource(new java.io.StringReader("")));
      reader.parse(new org.xml.sax.InputSource(new java.io.StringReader(body)));
    }catch(Exception e){throw new IllegalArgumentException("REFINEMENT_ATOMIC_XML_INVALID",e);}
  }

  /**
   * Decodes one already-registered locator against exactly one freshly reopened source document.
   * The caller owns the path-to-document join; this private seam never accepts an arbitrary source
   * set or reads a workspace file.
   */
  private static RefinementSourceSlice readRegisteredSourceSlice(
      ObjectNode locator, VerifiedSourceTextDocument document) {
    if (locator == null) return new RefinementSourceSlice("PATH_UNAVAILABLE", null, 0, 0, null);
    JsonNode pathNode = locator.get("path");
    if (pathNode == null || !pathNode.isTextual() || pathNode.textValue().isBlank()) {
      return new RefinementSourceSlice("PATH_UNAVAILABLE", null, 0, 0, null);
    }
    if (document == null) {
      return new RefinementSourceSlice("DOCUMENT_UNAVAILABLE", null, 0, 0, null);
    }
    if (!pathNode.textValue().equals(document.path())) {
      return new RefinementSourceSlice("PATH_UNAVAILABLE", null, 0, 0, null);
    }
    JsonNode rangeNode = locator.get("range");
    if (!(rangeNode instanceof ObjectNode range)) {
      return new RefinementSourceSlice("RANGE_UNAVAILABLE", null, 0, 0, null);
    }
    if (range.has("path")) {
      JsonNode rangePath = range.get("path");
      if (rangePath == null
          || !rangePath.isTextual()
          || rangePath.textValue().isBlank()
          || !rangePath.textValue().equals(document.path())) {
        return new RefinementSourceSlice("PATH_UNAVAILABLE", null, 0, 0, null);
      }
    }
    String fileSha256 = document.sha256().value();
    for (ObjectNode value : List.of(locator, range)) {
      for (String field : List.of("sha256", "sourceSha256")) {
        if (!value.has(field)) continue;
        JsonNode declared = value.get(field);
        if (declared == null
            || !declared.isTextual()
            || declared.textValue().isBlank()
            || !declared.textValue().matches("[0-9a-f]{64}")) {
          return new RefinementSourceSlice("HASH_UNAVAILABLE", null, 0, 0, null);
        }
        if (!fileSha256.equals(declared.textValue())) {
          return new RefinementSourceSlice("HASH_MISMATCH", null, 0, 0, null);
        }
      }
    }
    JsonNode startNode = range.get("startOffsetUtf16");
    JsonNode lengthNode = range.get("lengthUtf16");
    if (startNode == null
        || !startNode.isIntegralNumber()
        || !startNode.canConvertToInt()
        || lengthNode == null
        || !lengthNode.isIntegralNumber()
        || !lengthNode.canConvertToInt()) {
      return new RefinementSourceSlice("RANGE_UNAVAILABLE", null, 0, 0, null);
    }
    int start = startNode.intValue();
    int length = lengthNode.intValue();
    if (start < 0 || length <= 0) {
      return new RefinementSourceSlice("RANGE_UNAVAILABLE", null, 0, 0, null);
    }
    String full;
    try {
      full =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
              .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
              .decode(java.nio.ByteBuffer.wrap(document.rawUtf8().copyToByteArray()))
              .toString();
    } catch (java.nio.charset.CharacterCodingException malformed) {
      return new RefinementSourceSlice("INVALID_UTF8", null, 0, 0, null);
    }
    long endLong = (long) start + length;
    if (endLong > full.length()) {
      return new RefinementSourceSlice("RANGE_OUT_OF_BOUNDS", null, 0, 0, null);
    }
    int end = (int) endLong;
    if ((start > 0
            && start < full.length()
            && Character.isLowSurrogate(full.charAt(start))
            && Character.isHighSurrogate(full.charAt(start - 1)))
        || (end > 0
            && end < full.length()
            && Character.isLowSurrogate(full.charAt(end))
            && Character.isHighSurrogate(full.charAt(end - 1)))) {
      return new RefinementSourceSlice("RANGE_SPLITS_SURROGATE", null, 0, 0, null);
    }
    String slice = full.substring(start, end);
    if (range.has("text")) {
      JsonNode declared = range.get("text");
      if (declared == null || !declared.isTextual() || !slice.equals(declared.textValue())) {
        return new RefinementSourceSlice("RANGE_UNAVAILABLE", null, 0, 0, null);
      }
    }
    return new RefinementSourceSlice(
        null, fileSha256, start, length, slice.getBytes(StandardCharsets.UTF_8));
  }

  private record RefinementSourceSlice(String reason, String fileSha256, int startOffsetUtf16, int lengthUtf16, byte[] utf8) {}
  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }
  private static String sha256(byte[] value) { return OntologyPublicationSupport.sha256Hex(value); }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("REFINEMENT_SOURCE_MENU_INVALID"); }
  private static ObjectNode moduleNode(ModulePublicationReference reference) {
    if (!(reference.address()
        instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)) {
      throw invalid();
    }
    ObjectNode node = JsonNodeFactory.instance.objectNode();
    ObjectNode addressNode = node.putObject("address");
    addressNode.put("runId", address.runId().value());
    addressNode.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressNode.put("moduleNumber", address.moduleNumber());
    addressNode.put("moduleKey", address.moduleKey());
    node.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    node.put("moduleReceiptId", reference.moduleReceiptId().value());
    node.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    return node;
  }

}
