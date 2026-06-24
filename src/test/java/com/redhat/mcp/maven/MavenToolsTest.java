package com.redhat.mcp.maven;

import static org.junit.jupiter.api.Assertions.assertFalse;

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
    public void testAddDependency() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        String pom = readFile("test-pom.xml");

        client.when()
            .toolsCall("addDependency", Map.of("pom", pom, "gav", "jakarta.ws.rs:jakarta.ws.rs-api:3.1.0.redhat-00002", "scope", "provided"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(2)
    public void testRemoveDependency() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        String pom = readFile("test-pom.xml");

        client.when()
            .toolsCall("removeDependency", Map.of("pom", pom, "gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(3)
    public void testVerifyDependencyNoVersion() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("verifyDependency", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(4)
    public void testVerifyDependencyWithVersion() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("verifyDependency", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api:3.1.0.redhat-00002"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
            })
        .thenAssertResults();

        client.disconnect();

    }

    @Test
    @Order(5)
    public void testGetDependencyVersions() throws IOException, URISyntaxException {

        McpTestClient<?,?> client = McpAssured.newStreamableClient().setBaseUri(new URI("http://localhost:8080")).build();
        client.connect();

        client.when()
            .toolsCall("getDependencyVersions", Map.of("gav", "jakarta.ws.rs:jakarta.ws.rs-api"),
            response -> {
                log.info(response);

                assertFalse(response.isError());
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
