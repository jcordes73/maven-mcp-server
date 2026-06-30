package com.redhat.mcp.maven;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;

import org.jboss.logging.Logger;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import io.quarkiverse.mcp.server.test.McpAssured;
import io.quarkiverse.mcp.server.test.McpAssured.McpTestClient;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MavenToolsTest {

    private static Logger log = Logger.getLogger(MavenToolsTest.class);

    @Test
    @Order(1)
    public void testAddArtifact() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        String pom = readFile("test-pom.xml");

        client.when()
            .toolsCall("maven-add-artifact", Map.of("pom", pom, "gav", "jakarta.ws.rs:jakarta.ws.rs-api:3.1.0.redhat-00002", "scope", "provided"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(2)
    public void testRemoveArtifact() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        String pom = readFile("test-pom.xml");

        client.when()
            .toolsCall("maven-remove-artifact", Map.of("pom", pom, "gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(3)
    public void testVerifyArtifactNoVersion() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-verify-artifact", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(4)
    public void testVerifyArtifactWithVersion() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-verify-artifact", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api:3.1.0.redhat-00002"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(5)
    public void testGetArtifactVersions() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-get-artifact-versions", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(6)
    public void testGetArtifactDependencies() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-get-artifact-dependencies", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api:3.1.0.redhat-00002"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(7)
    public void testProducts() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-products", Map.of(),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(8)
    public void testProductVersions() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-product-versions", Map.of("product","eap"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();
    }

    @Test
    @Order(9)
    public void testProductBomVersions() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-product-bom-versions", Map.of("product","eap","productVersion","8"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();
    }

    @Test
    @Order(10)
    public void testProjectPom() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-project-pom", Map.of("product","eap","productVersion","8", "bomVersion","8.1.6.GA-redhat-00007", "projectGav", "com.example:myproject:1.0.0-SNAPSHOT","projectName", "Test"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();
    }

    @Test
    @Order(11)
    public void testProductVersionsInvalidProduct() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("maven-product-versions", Map.of("product","quantum"),
            response -> {
                log.info(response);

                assertTrue(response.isError());
            })
        .thenAssertResults();

        client.disconnect();
    }

    private String readFile(String fileName) throws IOException, URISyntaxException {
        FileReader fr = new FileReader(new File(this.getClass().getClassLoader().getResource(fileName).toURI()));
        
        char[] buffer = new char[1000];
        StringBuilder sb = new StringBuilder();
        int len = -1;

        while ((len = fr.read(buffer)) != -1) {
	        sb.append(buffer,0,len);
        }
        fr.close();

        return sb.toString();
    }
}
