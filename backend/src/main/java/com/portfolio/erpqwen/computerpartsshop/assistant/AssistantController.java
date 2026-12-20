package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AskRequest;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AskResponse;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AssistantStatus;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The AI assistant: plain-English questions about the shop's data, answered by the local model. */
@RestController
@RequestMapping("/api/assistant")
class AssistantController {

    private final AssistantService assistant;

    AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/ask")
    AskResponse ask(@Valid @RequestBody AskRequest request) {
        return assistant.ask(request);
    }

    @GetMapping("/status")
    AssistantStatus status() {
        return assistant.status();
    }
}
