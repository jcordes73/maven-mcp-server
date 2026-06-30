package com.redhat.mcp.maven;

import java.util.regex.Pattern;

import io.quarkiverse.mcp.server.ToolCallException;
import io.quarkiverse.mcp.server.ToolInputGuardrail;

public class MavenDependencyGavValidator implements ToolInputGuardrail {

    private static final Pattern MAVEN_COORDINATE_PATTERN = Pattern.compile("^[A-Za-z0-9:_.-]+");

    @Override
    public void apply(ToolInputContext context) {
        String gav = context.getArguments().getString("gav");

        if (gav == null) {
            throw new ToolCallException("No Maven GAV coordinates specified: " + gav);
        } else if (!MAVEN_COORDINATE_PATTERN.matcher(gav).matches()) {
            throw new ToolCallException("Invalid Maven GAV coordinates format: " + gav);
        }
    }
    
    
}
