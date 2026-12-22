package ma.ebank.agent.discord;

import ma.ebank.agent.service.AgentService;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "discord.bot.enabled", havingValue = "true")
public class DiscordBotRunner extends ListenerAdapter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DiscordBotRunner.class);

    private final AgentService agentService;
    private final String token;

    public DiscordBotRunner(AgentService agentService,
                            @Value("${discord.bot.token}") String token) {
        this.agentService = agentService;
        this.token = token;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("Démarrage du bot Discord...");
        JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES)
                .addEventListeners(this)
                .build();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String content = event.getMessage().getContentRaw();
        if (content == null || content.isBlank()) return;

        boolean isDm = event.isFromType(ChannelType.PRIVATE);
        boolean mentioned = event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser());
        if (!isDm && !mentioned) return;

        String question = content.replaceAll("<@!?\\d+>", "").trim();
        if (question.isEmpty()) question = "Bonjour";
        log.info("Discord message: {}", question);
        try {
            String answer = agentService.chat(question);
            // Discord limite les messages à 2000 caractères
            if (answer.length() > 1900) answer = answer.substring(0, 1900) + "...";
            event.getChannel().sendMessage(answer).queue();
        } catch (Exception e) {
            log.warn("Erreur réponse Discord: {}", e.getMessage());
            event.getChannel().sendMessage("Désolé, une erreur est survenue.").queue();
        }
    }
}
