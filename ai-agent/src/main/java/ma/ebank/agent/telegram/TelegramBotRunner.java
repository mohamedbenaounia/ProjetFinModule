package ma.ebank.agent.telegram;

import ma.ebank.agent.service.AgentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "telegram.bot.enabled", havingValue = "true")
public class TelegramBotRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TelegramBotRunner.class);

    private final AgentService agentService;
    private final RestClient telegram;
    private final String botUsername;

    public TelegramBotRunner(AgentService agentService,
                             @Value("${telegram.bot.token}") String token,
                             @Value("${telegram.bot.username:ebank_agent_bot}") String botUsername) {
        this.agentService = agentService;
        this.botUsername = botUsername;
        this.telegram = RestClient.builder()
                .baseUrl("https://api.telegram.org/bot" + token)
                .build();
    }

    @Override
    public void run(String... args) {
        log.info("Telegram bot démarré (@{}).", botUsername);
        Thread thread = new Thread(this::pollLoop, "telegram-bot-poll");
        thread.setDaemon(true);
        thread.start();
    }

    @SuppressWarnings("unchecked")
    private void pollLoop() {
        long offset = 0;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Map<String, Object> resp = telegram.get()
                        .uri("/getUpdates?timeout=30&offset={offset}", offset)
                        .retrieve()
                        .body(Map.class);
                if (resp == null || !Boolean.TRUE.equals(resp.get("ok"))) continue;
                List<Map<String, Object>> updates = (List<Map<String, Object>>) resp.get("result");
                if (updates == null) continue;
                for (Map<String, Object> update : updates) {
                    offset = ((Number) update.get("update_id")).longValue() + 1;
                    handleUpdate(update);
                }
            } catch (Exception e) {
                log.warn("Telegram polling error: {}", e.getMessage());
                try { Thread.sleep(2000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void handleUpdate(Map<String, Object> update) {
        try {
            Map<String, Object> message = (Map<String, Object>) update.get("message");
            if (message == null) return;
            String text = (String) message.get("text");
            if (text == null || text.isBlank()) return;
            Map<String, Object> chat = (Map<String, Object>) message.get("chat");
            Object chatId = chat.get("id");
            log.info("Telegram message de {}: {}", chatId, text);
            String answer = agentService.chat(text);
            telegram.post()
                    .uri("/sendMessage")
                    .body(Map.of("chat_id", chatId, "text", answer))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Erreur traitement message Telegram: {}", e.getMessage());
        }
    }
}
