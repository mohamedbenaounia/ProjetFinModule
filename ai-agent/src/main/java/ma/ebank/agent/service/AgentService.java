package ma.ebank.agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class AgentService {

    private final ChatClient chatClient;

    public AgentService(ChatClient.Builder builder, ToolCallbackProvider tools) {
        this.chatClient = builder
                .defaultSystem("""
                        Tu es l'assistant virtuel E-Bank.
                        Tu aides les utilisateurs à consulter les clients et les comptes bancaires.
                        Utilise les outils MCP disponibles pour répondre avec des données réelles.
                        Si un outil échoue, explique clairement le problème.
                        Réponds de façon concise, en français.
                        """)
                .defaultToolCallbacks(tools)
                .build();
    }

    public String chat(String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }
}
