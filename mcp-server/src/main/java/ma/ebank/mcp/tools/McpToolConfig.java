package ma.ebank.mcp.tools;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolConfig {

    @Bean
    public ToolCallbackProvider ebankToolCallbackProvider(EbankMcpTools ebankMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(ebankMcpTools)
                .build();
    }
}
