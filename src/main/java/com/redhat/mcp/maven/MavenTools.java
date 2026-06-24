package com.redhat.mcp.maven;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.jboss.logging.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.redhat.mcp.maven.repo.MavenRepoHelper;

import io.quarkiverse.mcp.server.TextContent;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import io.quarkiverse.mcp.server.ToolGuardrails;
import io.quarkiverse.mcp.server.ToolResponse;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import jakarta.inject.Inject;

public class MavenTools {

    @Inject
    private MavenRepoHelper repoHelper;

    private static Logger log = Logger.getLogger(MavenTools.class);

    @ToolGuardrails( input = MavenCoordinatesValidator.class)
    @Tool(description = "Add a Maven artifact dependency to the Maven pom")
    public ToolResponse addDependency(
        @ToolArg(description = "The Maven pom") String pom,
        @ToolArg(description = "The Maven coordinates") String gav,
        @ToolArg(description = "The Maven Scope")String scope) {

        String updatedPom = pom;

        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        String version    = null;

        if (gavAttributes.length > 2) {
            version = gavAttributes[2];
        }

        try {
            Document document = readPom(pom);
            Node dependency = selectNode(document, "/project/dependencies/dependency[groupId='" + groupId + "' and artifactId='" + artifactId + "']");

            // Dependency not found
            if (dependency == null) {
                Node dependencies = selectNode(document, "/project/dependencies");

                Element newdependeny = document.createElement("dependency");
                newdependeny.appendChild(createTextElement(document, "groupId", groupId));
                newdependeny.appendChild(createTextElement(document, "artifactId", artifactId));

                if (version != null) {
                    newdependeny.appendChild(createTextElement(document, "version", version));
                }

                if (scope != null) {
                    newdependeny.appendChild(createTextElement(document, "scope", scope));
                }

                dependencies.appendChild(newdependeny);
            } else {
                Node versionNode = null;
                Node scopeNode = null;

                NodeList dependencyAttributes = dependency.getChildNodes();
                for (int i = 0; i < dependencyAttributes.getLength(); i++) {
                    Node dependencyAttribute = dependencyAttributes.item(i);
                    
                    if ("version".equals(dependencyAttribute.getNodeName())) {
                        versionNode = dependencyAttribute;
                    }

                    if ("scope".equals(dependencyAttribute.getNodeName())) {
                        scopeNode = dependencyAttribute;
                    }
                }

                // Remove version
                if (versionNode != null && version == null) {
                    versionNode.getParentNode().removeChild(versionNode);
                }

                // Replace version
                if (versionNode != null && version != null) {
                    versionNode.setTextContent(version);
                }

                // Add version
                if (versionNode == null && version != null) {
                    dependencyAttributes
                        .item(dependencyAttributes.getLength()-1)
                        .getParentNode()
                        .appendChild(createTextElement(document, "version", version));
                }

                // Remove scope
                if (scopeNode != null && scope == null) {
                    scopeNode.getParentNode().removeChild(scopeNode);
                }

                // Replace scope
                if (scopeNode != null && scope != null) {
                    scopeNode.setTextContent(scope);
                }

                // Add scope
                if (scopeNode == null && scope != null) {
                    dependencyAttributes
                        .item(dependencyAttributes.getLength()-1)
                        .getParentNode()
                        .appendChild(createTextElement(document, "scope", scope));
                }
            }
        
            updatedPom = createPom(document);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return ToolResponse.error(e.getMessage());
        }
       
        return ToolResponse.success(new TextContent(updatedPom));
    }

    @ToolGuardrails( input = MavenCoordinatesValidator.class)
    @Tool(description = "Remove a Maven artifact dependency from the Maven pom")
    public ToolResponse removeDependency(@ToolArg(description = "The Maven pom") String pom,
        @ToolArg(description = "The Maven coordinates") String gav) {
        String updatedPom = pom;
        
        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        
        try {
            Document document = readPom(pom);
            Node dependency = selectNode(document, "/project/dependencies/dependency[groupId='" + groupId + "' and artifactId='" + artifactId + "']");

            if (dependency != null) {
                dependency.getParentNode().removeChild(dependency);
            }

            updatedPom = createPom(document);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return ToolResponse.error(e.getMessage());
        }
        
        return ToolResponse.success(new TextContent(updatedPom));
    }

    @ToolGuardrails( input = MavenCoordinatesValidator.class)
    @Tool(description = "Validate a dependency of a Maven artifact against the Red Hat GA repo")
    public ToolResponse verifyDependency(@ToolArg(description = "The Maven coordinates") String gav) {

        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        String version    = null;

        if (gavAttributes.length == 3) {
            version = gavAttributes[2];
        }
        
        if (repoHelper.verifyDependency(groupId, artifactId, version)) {
            return ToolResponse.success(new TextContent("Dependency valid."));    
        }

        return ToolResponse.error("Dependency not valid.");
    }
    
    @ToolGuardrails( input = MavenCoordinatesValidator.class)
    @Tool(description = "Get the versions of a Maven artifact dependency available in the Red Hat GA repo. The versions are sorted in decending order.")
    public ToolResponse getDependencyVersions(@ToolArg(description = "The Maven coordinates") String gav) {

        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        
        List<String> versions = repoHelper.getDependencyVersions(groupId, artifactId);

        JsonArray array = new JsonArray(versions);

        JsonObject response = new JsonObject();
        response.put("versions", versions);
                
        return ToolResponse.structuredSuccess(response);
    }

    private Document readPom(String pom) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        InputSource inputSource = new InputSource(new StringReader(pom));
        return  builder.parse(inputSource);
    }

    private String createPom(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        
        StringWriter sw = new StringWriter();
        StreamResult result = new StreamResult(sw);
        DOMSource source = new DOMSource(doc);
        transformer.transform(source, result);

        return sw.getBuffer().toString();
    }

    private NodeList selectNodes(Document doc, String expression) throws Exception {
        XPath xPath = XPathFactory.newInstance().newXPath();

        return (NodeList)xPath.evaluate(expression, doc, XPathConstants.NODESET);       
    }

    private Node selectNode(Document doc, String expression) throws Exception {
        XPath xPath = XPathFactory.newInstance().newXPath();

        return (Node)xPath.evaluate(expression, doc, XPathConstants.NODE);       
    }

    private Element createTextElement(Document doc, String elementName, String text) {
        Element element = doc.createElement(elementName);
        element.setTextContent(text);

        return element;
    }

}