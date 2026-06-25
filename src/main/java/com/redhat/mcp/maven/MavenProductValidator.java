package com.redhat.mcp.maven;

import java.util.regex.Pattern;

import io.quarkiverse.mcp.server.ToolCallException;
import io.quarkiverse.mcp.server.ToolInputGuardrail;

public class MavenProductValidator implements ToolInputGuardrail {

    private static final Pattern MAVEN_PRODUCT_PATTERN = Pattern.compile("eap|quarkus|ceq|csb");

    @Override
    public void apply(ToolInputContext context) {
        String product = context.getArguments().getString("product");

        if (!MAVEN_PRODUCT_PATTERN.matcher(product).matches()) {
            throw new ToolCallException("Invalid Maven product: " + product);
        }
    }
    
    
}
