package com.redhat.mcp.maven;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.util.ArrayList;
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

import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.redhat.mcp.maven.repo.MavenRepoHelper;

import io.quarkiverse.mcp.server.FeatureManager.FeatureInfo;
import io.quarkiverse.mcp.server.Icon;
import io.quarkiverse.mcp.server.Icons;
import io.quarkiverse.mcp.server.IconsProvider;
import io.quarkiverse.mcp.server.TextContent;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import io.quarkiverse.mcp.server.ToolGuardrails;
import io.quarkiverse.mcp.server.ToolResponse;
import io.vertx.core.json.JsonObject;
import jakarta.inject.Inject;
import jakarta.json.Json;

public class MavenTools {

    @Inject
    private MavenRepoHelper repoHelper;

    private static Logger log = Logger.getLogger(MavenTools.class);

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenDependencyGavValidator.class)
    @Tool(  name = "maven-add-artifact",
            description =
                """
                Add a Maven artifact to the Maven pom.
                You need to pass the POM as well as the Maven GAV coordinates of the artifact.
                Optionally you can pass the scope.
                The result is an updated POM with the artifacted added as a dependency.
                """
    )
    public ToolResponse addArtifact(
        @ToolArg(description = "The Maven pom") String pom,
        @ToolArg(description = "The Maven artifact coordinates") String gav,
        @ToolArg(description = "The Maven artifact scope")String scope) {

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

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenDependencyGavValidator.class)
    @Tool(
        name = "maven-remove-artifact",
        description =
            """
                Remove a Maven artifact from the Maven pom.
                You need to pass the POM as well as the Maven GAV coordinates (version is optional).
                The result is an updated POM with the artifact removed.
            """
    )
    public ToolResponse removeArtifact(@ToolArg(description = "The Maven pom") String pom,
        @ToolArg(description = "The Maven GAV coordinates") String gav) {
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

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenDependencyGavValidator.class)
    @Tool(
        name = "maven-verify-artifact",
        description = 
            """
                Validate a dependency of a Maven artifact against the Red Hat GA Maven repository.
            """
    )
    public ToolResponse verifyArtifact(@ToolArg(description = "The Maven GAV coordinates of the artifact") String gav) {
        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        String version    = null;

        if (gavAttributes.length == 3) {
            version = gavAttributes[2];
        }
        
        if (repoHelper.verifyArtifact(groupId, artifactId, version)) {
            return ToolResponse.success(new TextContent("Dependency valid."));    
        }

        return ToolResponse.error("Dependency not valid.");
    }
    
    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenDependencyGavValidator.class)
    @Tool(
        name = "maven-get-artifact-versions",
        description =
            """
                Get the versions of a Maven artifact available in the Red Hat GA repo.
                You need to pass the Maven GAV coordinates of the artifact (without version).
                The result are the versions sorted in decending order.
            """
                    
    )
    public ToolResponse getArtifactVersions(@ToolArg(description = "The Maven GAV artifact coordinates") String gav) {
        String[] gavAttributes = gav.split(":");

        String groupId    = gavAttributes[0];
        String artifactId = gavAttributes[1];
        
        List<String> versions = repoHelper.getArtifactVersions(groupId, artifactId);

        JsonObject response = new JsonObject();
        response.put("versions", versions);
                
        return ToolResponse.structuredSuccess(response);
    }

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenDependencyGavValidator.class)
    @Tool(
        name = "maven-get-artifact-dependencies",
        description = 
            """
                Get the dependencies of a Maven artifact available in the Red Hat GA repo.
                You need to pass the Maven GAV coordinates of the artifact (including the version).
                The result is a list of Maven GAV coordinates of the dependent artifacts of the artifact specified.
            """
    )
    public ToolResponse getArtifactDependencies(@ToolArg(description = "The Maven GAV artifact coordinates") String gav) {
        String[] gavAttributes = gav.split(":");

        ArrayList<String> dependencyResult = new ArrayList<String>();

        try {
            String pom = repoHelper.getArtifactPom(gavAttributes[0],gavAttributes[1],gavAttributes[2]);
            Document doc = readPom(pom);

            NodeList dependencies = null;
            
            if (selectNode(doc, "/project/dependencies") != null) {
                dependencies=selectNode(doc, "/project/dependencies").getChildNodes();
            } else {
                dependencies=selectNode(doc, "/project/dependencyManagement/dependencies").getChildNodes();
            }

            for (int i=0; i < dependencies.getLength(); i++) {
                Node dependency = dependencies.item(i);
                String groupId = null;
                String artifactId = null;
                String version = null;

                NodeList dependencyAttributes = dependency.getChildNodes();

                for (int j=0; j < dependencyAttributes.getLength(); j++) {
                    if ("groupId".equals(dependencyAttributes.item(j).getNodeName())) {
                        groupId = dependencyAttributes.item(j).getTextContent();
                    } else if ("artifactId".equals(dependencyAttributes.item(j).getNodeName())) {
                        artifactId = dependencyAttributes.item(j).getTextContent();
                    } else if ("version".equals(dependencyAttributes.item(j).getNodeName())) {
                        version = dependencyAttributes.item(j).getTextContent();
                    }
                }

                if (groupId != null && artifactId != null) {
                    StringBuffer dependencyGav = new StringBuffer();
                    dependencyGav.append(groupId).append(":").append(artifactId);
                    if (version != null) {

                        if (version.startsWith("${")) {
                            version = selectNode(doc, "/project/properties/" + version.substring(2,version.length()-1)).getTextContent();
                        }

                        dependencyGav.append(":").append(version);
                    }

                    dependencyResult.add(dependencyGav.toString());
                }
            }
        } catch (Exception e ) {
            log.error(e.getMessage(), e);
            return ToolResponse.error(e.getMessage());
        
        }

        JsonObject response = new JsonObject();
        response.put("dependencies", dependencyResult);

        return ToolResponse.structuredSuccess(response);
    }

    @Icons(MavenIcons.class)
    @Tool(
        name = "maven-products",
        description =
            """
                Get the Red Hat products name for which a Maven BOM is available.
                The result is a list of product identifiers.
            """
    )
    public ToolResponse getProducts() {
        ArrayList<JsonObject> productsResult = new ArrayList<JsonObject>();
        String[] products = ConfigProvider
            .getConfig()
            .getValue("products", String.class)
            .split(",");
        
        
        for (int i=0; i < products.length; i++) {
            String product = products[i];
            
            String description = ConfigProvider
            .getConfig()
            .getValue("product." + product + ".description", String.class);
            ArrayList<String> versionsResult = new ArrayList<String>();
            String[] versions = ConfigProvider
            .getConfig()
            .getValue("product." + product + ".versions", String.class).split(",");

            for (int j=0; j < versions.length; j++) {
                versionsResult.add(versions[j]);
            }

            JsonObject productJson = new JsonObject();
            productJson.put("name", product);
            productJson.put("description", description);
            productJson.put("versions", versionsResult);

            productsResult.add(productJson);
        }

        JsonObject response = new JsonObject();
        response.put("products", productsResult);


        return ToolResponse.structuredSuccess(response);
    }

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenProductValidator.class)
    @Tool(
        name = "maven-product-versions",
        description =
            """
                Get the Red Hat product versions for which a Maven BOM is available.
                You need to pass the Red Hat product identifier.
                The result is a list of information for each version.
                The information included for each version is:
                - The product identifier
                - The product version number
                - The supported JDK versions
                - The supported JVM vendors for each JDK version supported
                - The support lifecycle (GA: General availability, Full: Full support, Maintenance support, Extended Lifecycle support)
            """
    )
    public ToolResponse getProductVersions(@ToolArg(description = "The Red Hat product identifier") String product) {
        String[] productVersions = ConfigProvider
            .getConfig()
            .getValue("product." + product + ".versions", String.class)
            .split(",");
        
        ArrayList<JsonObject> productVersionList = new ArrayList<JsonObject>();
        
        try {
            for (int i=0; i < productVersions.length; i++) {
                String productVersionInfo = readFile("products/" + product +"/" + productVersions[i] + "/version-info.json");
                productVersionList.add(new JsonObject(productVersionInfo));
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return ToolResponse.error(e.getMessage());
        }    

        JsonObject response = new JsonObject();
        response.put("versions", productVersionList);
        
        return ToolResponse.structuredSuccess(response);
    }

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = MavenProductValidator.class)
    @Tool(
        name = "maven-product-bom-versions",
        description =
            """
                Get the Maven BOM versions available for a Red Hat product identifier.
                You need to pass the Red Hat product identifier and the product version.
                The result is a list of Maven BOM versions available for that product and version.
            """
    )
    public ToolResponse getProductVersions(
        @ToolArg(description = "The Red Hat product identifier") String product,
        @ToolArg(description = "The Red Hat product version") String productVersion) {
        String[] gav = ConfigProvider
            .getConfig()
            .getValue("product." + product + ".version." + productVersion + ".bom.gav", String.class)
            .split(":");

        List<String> bomVersions = repoHelper.getArtifactVersions(gav[0], gav[1]);
        
        JsonObject response = new JsonObject();
        response.put("versions", bomVersions);
        

        return ToolResponse.structuredSuccess(response);
    }

    @Icons(MavenIcons.class)
    @ToolGuardrails( input = {MavenProductValidator.class, MavenProjectGavValidator.class})
    @Tool(
        name = "maven-project-pom",
        description =
            """
                Gets a project POM based on a Red Hat product Maven BOM version.
                You need to specify:
                - The product identifier and the product version
                - Te Maven BOM version for the product/version
                - The project GAV and name.
                The result is a POM for the specified Red Hat product, product version, Maven BOM version, project Maven GAV and project name.
            """
    )
    public ToolResponse getProjectPom(
        @ToolArg(description = "The Red Hat product") String product,
        @ToolArg(description = "The Red Hat product version") String productVersion,
        @ToolArg(description = "The Red Hat product Maven BOM version") String bomVersion,
        @ToolArg(description = "The Red Hat Maven project GAV") String projectGav,
        @ToolArg(description = "The Red Hat Maven project name") String projectName) {

        String[] projectGavAttributes = projectGav.split(":");

        try {
            String pom = readFile("products/" + product +"/" + productVersion + "/pom.xml");
            
            pom = pom
                .replace("BOM_VERSION", bomVersion)
                .replace("GROUP_ID", projectGavAttributes[0])
                .replace("ARTIFACT_ID",projectGavAttributes[1])
                .replace("VERSION", projectGavAttributes[2])
                .replace("NAME", projectName);
            
            JsonObject response = new JsonObject();
            response.put("pom", pom);
            

            return ToolResponse.structuredSuccess(response);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return ToolResponse.error(e.getMessage());
        }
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

    private String readFile(String fileName) throws IOException, URISyntaxException {
        InputStreamReader isr = new InputStreamReader(this.getClass().getClassLoader().getResourceAsStream(fileName));
        
        char[] buffer = new char[1000];
        StringBuilder sb = new StringBuilder();
        int len = -1;

        while ((len = isr.read(buffer)) != -1) {
	        sb.append(buffer,0,len);
        }
        isr.close();

        return sb.toString();
    }

    public static class MavenIcons implements IconsProvider {  

        @Override
        public List<Icon> get(FeatureInfo feature) {
            return List.of(
                new Icon("classpath://icons/maven.png", "image/png")  
            );
        }
    }
}