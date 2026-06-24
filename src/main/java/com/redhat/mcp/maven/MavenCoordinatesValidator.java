package com.redhat.mcp.maven;

import java.util.regex.Pattern;

import io.quarkiverse.mcp.server.ToolCallException;
import io.quarkiverse.mcp.server.ToolInputGuardrail;

public class MavenCoordinatesValidator implements ToolInputGuardrail {

    private static final Pattern MAVEN_COORDINATE_PATTERN = Pattern.compile("^[A-Za-z0-9:_.-]+");

    @Override
    public void apply(ToolInputContext context) {
        String gav = context.getArguments().getString("gav");

        if (!MAVEN_COORDINATE_PATTERN.matcher(gav).matches()) {
            throw new ToolCallException("Invalid Maven GAV format: " + gav);
        }
    }
    
    
}
