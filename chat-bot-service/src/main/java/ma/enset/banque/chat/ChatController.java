package ma.enset.banque.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {
    private final AssistantService assistant;

    ChatController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/api/chat")
    public AssistantService.Reply chat(@Valid @RequestBody ChatRequest request) {
        return assistant.answer(request.message().strip());
    }

    public record ChatRequest(@NotBlank @Size(max = 500) String message) {}
}
