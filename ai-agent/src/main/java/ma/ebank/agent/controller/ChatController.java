package ma.ebank.agent.controller;

import ma.ebank.agent.service.AgentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/chat")
@CrossOrigin(origins = "*")
public class ChatController {

    private final AgentService agentService;

    public ChatController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping
    public Map<String, String> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "");
        String answer = agentService.chat(message);
        return Map.of("question", message, "answer", answer);
    }

    @GetMapping
    public Map<String, String> chatGet(@RequestParam String message) {
        String answer = agentService.chat(message);
        return Map.of("question", message, "answer", answer);
    }
}
