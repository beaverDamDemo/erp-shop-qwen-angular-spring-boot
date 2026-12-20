package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AskRequest;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AskResponse;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.AssistantStatus;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.Turn;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/**
 * Answers a question with the local model: sends it with the tools, lets the model call
 * them (Spring AI runs the calls and feeds the results back), and returns the answer
 * together with the trace of what ran.
 */
@Service
class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    /** Earlier messages sent along for follow-up questions; more only fills the small context. */
    private static final int HISTORY_MESSAGES = 6;
    private static final int HISTORY_MESSAGE_CHARS = 800;

    private final ChatClient chat;
    private final AssistantQueries queries;
    private final ReadOnlySql readOnlySql;
    private final String model;
    private final RestClient modelServer;

    AssistantService(ChatClient.Builder chat, AssistantQueries queries, ReadOnlySql readOnlySql,
            @Value("${spring.ai.openai.chat.options.model}") String model,
            @Value("${spring.ai.openai.base-url}") String baseUrl,
            @Value("${spring.ai.openai.api-key}") String apiKey) {
        this.chat = chat.build();
        this.queries = queries;
        this.readOnlySql = readOnlySql;
        this.model = model;
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(3));
        this.modelServer = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .requestFactory(requests)
                .build();
    }

    AskResponse ask(AskRequest request) {
        LocalDate today = LocalDate.now();
        AssistantTrace trace = new AssistantTrace();
        AssistantTools tools = new AssistantTools(queries, readOnlySql, trace, today);
        long start = System.nanoTime();
        ChatResponse response;
        try {
            response = chat.prompt()
                    .system(systemPrompt(today))
                    .messages(history(request.history()))
                    .user(request.question().strip())
                    .tools(tools)
                    .call()
                    .chatResponse();
        } catch (RuntimeException e) {
            log.warn("Assistant model call failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The assistant could not get an answer from the language model (" + model
                            + "). Check that Ollama is running and the model is downloaded.", e);
        }
        long millis = (System.nanoTime() - start) / 1_000_000;
        String answer = response == null || response.getResult() == null ? null
                : response.getResult().getOutput().getText();
        logUsage(response, millis, trace);
        return new AskResponse(clean(answer), trace.results(), trace.results().isEmpty() ? trace.table() : null,
                trace.navigation(), trace.steps(), model, millis);
    }

    /** Can the model server be reached, and is the configured model downloaded? */
    AssistantStatus status() {
        try {
            Map<?, ?> body = modelServer.get().uri("/models").retrieve().body(Map.class);
            boolean available = body != null && body.get("data") instanceof List<?> models && models.stream()
                    .anyMatch(m -> m instanceof Map<?, ?> entry && model.equals(entry.get("id")));
            return new AssistantStatus(model, true, available);
        } catch (RuntimeException e) {
            return new AssistantStatus(model, false, false);
        }
    }

    private static String systemPrompt(LocalDate today) {
        String date = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH));
        return """
                You are the assistant in the ERP of Mythic Chipworks, a computer parts shop that also sells its own \
                pre-built PCs. Today is %s (%s). Money is in EUR.

                Answer questions about the shop's products, customers, sales, suppliers, deliveries and stock by \
                calling the tools. Never invent data: every name, number and date you mention must come from a tool \
                result. If the tools find nothing, say so plainly and suggest how to rephrase.

                Which tool to use:
                - The user asks to show, open, list or go to something ("show me the unpaid invoices", "open the \
                low-stock graphics cards", "list the deliveries from Gryphon", "take me to receive a delivery"): \
                openPage. It opens that page on the user's screen with the filters set. Then say in one sentence \
                what you opened; you do not see its rows, so do not name any or say how many there are.
                - Who bought what, or what was sold when: findSales.
                - Which products use, contain or include a part (a fan size, a CPU, a case): findProductsUsingComponent.
                - Products, specs, prices, stock: findProducts.
                - Anything else that needs a computed answer (totals, rankings, counts, supplier or customer \
                details): runSql.
                For a vague time like "about a month ago" use aroundDaysAgo; for "in the past week" use withinLastDays.

                Reply in plain English in one to three short sentences and name the customers, products or invoices \
                you found. The records you found are shown as clickable cards under your reply, so do not list more \
                than five of them and do not use tables or markdown. You can only read data, never change it.
                """.formatted(date, today);
    }

    private static List<Message> history(List<Turn> turns) {
        if (turns == null || turns.isEmpty()) {
            return List.of();
        }
        List<Message> messages = new ArrayList<>();
        for (Turn turn : turns.subList(Math.max(0, turns.size() - HISTORY_MESSAGES), turns.size())) {
            if (turn == null || turn.content() == null || turn.content().isBlank()) {
                continue;
            }
            String text = turn.content().length() > HISTORY_MESSAGE_CHARS
                    ? turn.content().substring(0, HISTORY_MESSAGE_CHARS) + "…"
                    : turn.content();
            messages.add("assistant".equals(turn.role()) ? new AssistantMessage(text) : new UserMessage(text));
        }
        return messages;
    }

    /**
     * Qwen 3 "thinks" before answering. Ollama normally returns that separately, but if any
     * of it ends up in the text (a <think> block, or text before a lone </think>), drop it.
     */
    static String clean(String answer) {
        if (answer == null || answer.isBlank()) {
            return "I could not come up with an answer. Please try rephrasing the question.";
        }
        String text = answer.replaceAll("(?s)<think>.*?</think>", "");
        int end = text.lastIndexOf("</think>");
        if (end >= 0) {
            text = text.substring(end + "</think>".length());
        }
        // Small models sometimes append the data again as <record>…</record> or similar; the cards show it.
        text = text.replaceAll("(?s)<([a-z_]+)>.*?</\\1>", "");
        return text.strip().isEmpty() ? clean(null) : text.strip();
    }

    private static void logUsage(ChatResponse response, long millis, AssistantTrace trace) {
        Usage usage = response == null || response.getMetadata() == null ? null : response.getMetadata().getUsage();
        log.info("Assistant answered in {} ms with {} tool call(s); last call used {} prompt + {} completion tokens",
                millis, trace.steps().size(), usage == null ? "?" : usage.getPromptTokens(),
                usage == null ? "?" : usage.getCompletionTokens());
    }
}
