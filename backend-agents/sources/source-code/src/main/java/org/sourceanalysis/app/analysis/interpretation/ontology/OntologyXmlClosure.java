package org.sourceanalysis.app.analysis.interpretation.ontology;

import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.sourceanalysis.app.analysis.discovery.MapperXmlResourceView;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** Secure DOM lookup plus StAX-verified exact source slices for selected mapper closure nodes. */
final class OntologyXmlClosure {
  record Resource(String path, String namespace, String raw, org.w3c.dom.Document document) {}

  record Reference(String kind, String reference, String resolution) {}

  record Piece(
      Resource resource,
      Element element,
      String elementName,
      String id,
      int start,
      int length,
      String text,
      boolean exact) {}

  record Gap(String code, String detail) {}

  record Result(List<Piece> pieces, List<Gap> gaps) {}

  private OntologyXmlClosure() {}

  static Resource resource(String path, String namespace, String raw) {
    org.w3c.dom.Document document = MapperXmlResourceView.parseSavedRawSource(raw);
    Element root = document.getDocumentElement();
    if (root == null || !"mapper".equals(root.getTagName()))
      throw new IllegalArgumentException("XML_PARSE_REJECTED");
    String actualNamespace = root.getAttribute("namespace");
    if (actualNamespace.isBlank()) actualNamespace = namespace;
    if (actualNamespace == null || actualNamespace.isBlank())
      throw new IllegalArgumentException("XML_PARSE_REJECTED");
    return new Resource(path, actualNamespace, raw, document);
  }

  static List<Element> roots(Resource resource, String kind, String id, String databaseId) {
    List<Element> result = new ArrayList<>();
    for (Element element : children(resource.document().getDocumentElement())) {
      if ((kind.isBlank() || kind.equals(element.getTagName()))
          && id.equals(element.getAttribute("id"))
          && databaseMatches(databaseId, element.getAttribute("databaseId"))) result.add(element);
    }
    return result;
  }

  static Result close(
      Resource rootResource, Element root, List<Resource> resources, List<Reference> supplied) {
    List<Piece> pieces = new ArrayList<>();
    List<Gap> gaps = new ArrayList<>();
    ArrayDeque<Work> work = new ArrayDeque<>();
    work.add(new Work(rootResource, root, List.copyOf(supplied), false));
    Set<String> active = new LinkedHashSet<>();
    Set<String> completed = new LinkedHashSet<>();
    while (!work.isEmpty()) {
      Work current = work.removeFirst();
      String key = key(current.resource, current.element);
      if (current.completion()) {
        active.remove(key);
        completed.add(key);
        continue;
      }
      if (completed.contains(key)) continue;
      if (!active.add(key)) {
        gaps.add(
            new Gap(
                "XML_DEPENDENCY_CYCLE",
                "Recursive mapper dependency was retained as a cycle status."));
        continue;
      }
      pieces.add(piece(current.resource, current.element));
      work.addFirst(new Work(current.resource, current.element, List.of(), true));
      List<Reference> references = mergeReferences(references(current.element), current.additional);
      List<Work> dependencies = new ArrayList<>();
      for (Reference reference : references) {
        if ("EXTERNAL_ENTITY".equals(reference.kind())) {
          gaps.add(new Gap("EXTERNAL_ENTITY_REJECTED", "External XML content was not resolved."));
          continue;
        }
        if (!reference.resolution().isBlank() && !positiveResolution(reference.resolution())) {
          gaps.add(
              new Gap(
                  reference.resolution(),
                  "Supplied dependency resolution was preserved without upgrade."));
          continue;
        }
        List<Work> targets = resolve(current.resource.namespace(), reference, resources);
        if (targets.size() != 1) {
          gaps.add(
              new Gap(
                  targets.isEmpty() ? "MISSING_XML_DEPENDENCY" : "XML_REFERENCE_AMBIGUOUS",
                  "Mapper dependency could not be uniquely selected."));
        } else {
          Work target = targets.get(0);
          String targetKey = key(target.resource, target.element);
          if (active.contains(targetKey)) {
            gaps.add(
                new Gap(
                    "XML_DEPENDENCY_CYCLE",
                    "Recursive mapper dependency was retained as a cycle status."));
          } else if (!completed.contains(targetKey)) dependencies.add(target);
        }
      }
      for (int index = dependencies.size() - 1; index >= 0; index--)
        work.addFirst(dependencies.get(index));
    }
    return new Result(List.copyOf(pieces), List.copyOf(gaps));
  }

  /**
   * Saved dependency state is provenance, not a substitute for resolving the exact secure DOM
   * reference. A supplied status augments the matching XML reference rather than enqueueing it a
   * second time and manufacturing a closure cycle. Supplied-only metadata stays outside the
   * closure.
   */
  private static List<Reference> mergeReferences(
      List<Reference> discovered, List<Reference> supplied) {
    List<Reference> merged = new ArrayList<>();
    for (Reference reference : discovered) addReference(merged, reference);
    for (Reference reference : supplied) {
      if (containsReference(discovered, reference)) addReference(merged, reference);
    }
    return List.copyOf(merged);
  }

  private static boolean containsReference(List<Reference> references, Reference candidate) {
    return references.stream()
        .anyMatch(
            reference ->
                reference.kind().equals(candidate.kind())
                    && reference.reference().equals(candidate.reference()));
  }

  private static void addReference(List<Reference> references, Reference candidate) {
    for (int index = 0; index < references.size(); index++) {
      Reference existing = references.get(index);
      if (!existing.kind().equals(candidate.kind())
          || !existing.reference().equals(candidate.reference())) continue;
      if (existing.resolution().isBlank() && !candidate.resolution().isBlank()) {
        references.set(index, candidate);
      }
      return;
    }
    references.add(candidate);
  }

  private static boolean positiveResolution(String resolution) {
    return "RESOLVED".equals(resolution)
        || "DECLARED".equals(resolution)
        || "RESOLVED_STATIC".equals(resolution);
  }

  private static List<Work> resolve(
      String currentNamespace, Reference reference, List<Resource> resources) {
    String qualified =
        reference.reference().contains(".")
            ? reference.reference()
            : currentNamespace + "." + reference.reference();
    int longest = -1;
    for (Resource resource : resources)
      if (qualified.startsWith(resource.namespace() + ".")) {
        longest = Math.max(longest, resource.namespace().length());
      }
    if (longest < 0) return List.of();
    String namespace = null;
    for (Resource resource : resources)
      if (resource.namespace().length() == longest
          && qualified.startsWith(resource.namespace() + ".")) namespace = resource.namespace();
    String id = qualified.substring(namespace.length() + 1);
    String expected =
        switch (reference.kind()) {
          case "INCLUDE" -> "sql";
          case "RESULT_MAP_EXTENDS", "RESULT_MAP" -> "resultMap";
          case "PARAMETER_MAP" -> "parameterMap";
          default -> "";
        };
    List<Work> result = new ArrayList<>();
    for (Resource resource : resources)
      if (namespace.equals(resource.namespace())) {
        for (Element element : children(resource.document().getDocumentElement())) {
          if ((expected.isEmpty() || expected.equals(element.getTagName()))
              && id.equals(element.getAttribute("id"))) {
            result.add(new Work(resource, element, List.of(), false));
          }
        }
      }
    return result;
  }

  private static List<Reference> references(Element root) {
    List<Reference> result = new ArrayList<>();
    collectReferences(root, result);
    return result;
  }

  private static void collectReferences(Element element, List<Reference> result) {
    if ("include".equals(element.getTagName()) && element.hasAttribute("refid")) {
      result.add(new Reference("INCLUDE", element.getAttribute("refid"), ""));
    }
    if (element.hasAttribute("resultMap"))
      result.add(new Reference("RESULT_MAP", element.getAttribute("resultMap"), ""));
    if (element.hasAttribute("parameterMap"))
      result.add(new Reference("PARAMETER_MAP", element.getAttribute("parameterMap"), ""));
    if ("resultMap".equals(element.getTagName()) && element.hasAttribute("extends")) {
      result.add(new Reference("RESULT_MAP_EXTENDS", element.getAttribute("extends"), ""));
    }
    for (Element child : children(element)) collectReferences(child, result);
  }

  private static Piece piece(Resource resource, Element element) {
    int[] span = span(resource.raw(), element);
    if (span != null)
      return new Piece(
          resource,
          element,
          element.getTagName(),
          element.getAttribute("id"),
          span[0],
          span[1],
          resource.raw().substring(span[0], span[0] + span[1]),
          true);
    return new Piece(
        resource,
        element,
        element.getTagName(),
        element.getAttribute("id"),
        0,
        resource.raw().length(),
        resource.raw(),
        false);
  }

  private static int[] span(String raw, Element target) {
    int ordinal = 0;
    Node parent = target.getParentNode();
    for (Element sibling : children((Element) parent)) {
      if (sameIdentity(sibling, target) && ++ordinal > 0 && sibling == target) break;
    }
    int wanted = ordinal;
    if (wanted == 0) return null;
    try {
      XMLInputFactory factory = XMLInputFactory.newFactory();
      factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
      factory.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
      XMLStreamReader reader = factory.createXMLStreamReader(new StringReader(raw));
      int depth = 0, matching = 0, targetDepth = -1, start = -1;
      while (reader.hasNext()) {
        int event = reader.next();
        if (event == XMLStreamConstants.START_ELEMENT) {
          depth++;
          if (depth == 2 && matches(reader, target) && ++matching == wanted) {
            start =
                raw.lastIndexOf('<', Math.max(0, reader.getLocation().getCharacterOffset() - 1));
            targetDepth = depth;
          }
        } else if (event == XMLStreamConstants.END_ELEMENT) {
          if (depth == targetDepth && start >= 0) {
            int end = reader.getLocation().getCharacterOffset();
            if (end > start && end <= raw.length()) {
              String candidate = raw.substring(start, end);
              Element reparsed =
                  MapperXmlResourceView.parseSavedRawSource(candidate).getDocumentElement();
              if (reparsed != null && reparsed.isEqualNode(target))
                return new int[] {start, end - start};
            }
            return null;
          }
          depth--;
        }
      }
    } catch (XMLStreamException | RuntimeException ignored) {
      return null;
    }
    return null;
  }

  private static boolean matches(XMLStreamReader reader, Element target) {
    return reader.getLocalName().equals(target.getTagName())
        && attribute(reader, "id").equals(target.getAttribute("id"))
        && attribute(reader, "databaseId").equals(target.getAttribute("databaseId"));
  }

  private static String attribute(XMLStreamReader reader, String name) {
    String value = reader.getAttributeValue(null, name);
    return value == null ? "" : value;
  }

  private static boolean sameIdentity(Element first, Element second) {
    return first.getTagName().equals(second.getTagName())
        && first.getAttribute("id").equals(second.getAttribute("id"))
        && first.getAttribute("databaseId").equals(second.getAttribute("databaseId"));
  }

  private static String key(Resource resource, Element element) {
    return resource.path()
        + '\u0000'
        + element.getTagName()
        + '\u0000'
        + element.getAttribute("id")
        + '\u0000'
        + element.getAttribute("databaseId");
  }

  private static boolean databaseMatches(String requested, String actual) {
    return requested.isBlank()
        || requested.equals(actual)
        || ("default".equals(requested) && actual.isBlank());
  }

  private static List<Element> children(Element parent) {
    List<Element> result = new ArrayList<>();
    NodeList nodes = parent.getChildNodes();
    for (int index = 0; index < nodes.getLength(); index++)
      if (nodes.item(index) instanceof Element element) result.add(element);
    return result;
  }

  private record Work(
      Resource resource, Element element, List<Reference> additional, boolean completion) {}
}
