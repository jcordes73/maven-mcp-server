package com.redhat.mcp.maven;

import java.util.regex.Pattern;

import io.quarkiverse.mcp.server.ToolCallException;
import io.quarkiverse.mcp.server.ToolInputGuardrail;

public class MavenProjectGavValidator implements ToolInputGuardrail {

    private static final Pattern MAVEN_COORDINATE_PATTERN = Pattern.compile("^[A-Za-z0-9:_.-]+");

    @Override
    public void apply(ToolInputContext context) {
        String gav = context.getArguments().getString("projectGav");

        if (gav == null) {
            throw new ToolCallException("No Maven project GAV coordinates specified: " + gav + ". The expected input is <groupId>:<artifactId>:<version>");
        } else if (!MAVEN_COORDINATE_PATTERN.matcher(gav).matches()) {
            throw new ToolCallException("Invalid Maven project GAV coordinates format: " + gav + ". The expected input is <groupId>:<artifactId>:<version>");
        } else {
            String[] gavCoordinates = gav.split(":");

            if (gavCoordinates.length != 3) {
                throw new ToolCallException("Invalid Maven project GAV coordinates format: " + gav + ". The expected input is <groupId>:<artifactId>:<version>");
            }
        }
    }
    
    
}
