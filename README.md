# maven-mcp-server

The Maven MCP server allows for various operations that become handy during using Agent Skills:

- Adding/Removing dependencies from a Maven POM
- Verifying dependencies agains the [Red Hat GA Maven repository](https://maven.repository.redhat.com/ga/)
- Getting available versions of Maven dependencies

The MCP server is a [Quarkus](https://quarkus.io) based application and provides a streamable HTTP endpoint according to the [MCP protocol specification](https://modelcontextprotocol.io/specification/2025-11-25).

## Prerequisites

The **Quarkus CLI** has been installed (see https://quarkus.io/get-started/)

## Development

To work on the project and use **Quarkus development mode** run
```bash
quarkus dev
```

For the **Quarkus continuous test mode** execute
```bash
quarkus test
```

## Build

To create an "executable" JAR run

```bash
quarkus build
```
To push the artifact to the local repository run
```bash
mvn install:install-file -Dfile=target/maven-mcp-server-0.1.jar -DgroupId=com.redhat.mcp -DartifactId=maven-mcp-server -Dversion=0.1
```
## Deployment

### Locally

To use the application **locally** execute

```bash
quarkus run
```
or
```bash
java -jar target/quarkus-app/quarkus-run.jar
```
or
```bash
jbang --quiet com.redhat.mcp:maven-mcp-server:0.1
```