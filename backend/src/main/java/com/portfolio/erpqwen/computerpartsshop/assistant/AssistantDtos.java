package com.portfolio.erpqwen.computerpartsshop.assistant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/** Request and response shapes of /api/assistant. */
public final class AssistantDtos {

    private AssistantDtos() {
    }

    /** A question, plus the earlier turns of the conversation for follow-up questions. */
    public record AskRequest(@NotBlank @Size(max = 1000) String question, List<Turn> history) {
    }

    /** One earlier message; role is "user" or "assistant". */
    public record Turn(String role, String content) {
    }

    /**
     * The assistant's reply: the text answer, the records it found (shown as clickable cards)
     * and every tool call it made, so the UI can show how the answer was reached.
     */
    public record AskResponse(String answer, List<ResultItem> results, TableData table, Navigation navigation,
            List<ToolStep> steps, String model, long durationMs) {
    }

    /**
     * A page the assistant opened for the user: the app route, its filters as query parameters
     * (as the list pages keep them in the URL) and a short description such as
     * "Products · Graphics cards · low stock".
     */
    public record Navigation(String path, Map<String, String> queryParams, String label) {
    }

    /** The rows of the last SQL query, for answers whose rows cannot be shown as cards (totals, rankings). */
    public record TableData(List<String> columns, List<List<Object>> rows) {
    }

    /** A link to an ERP record. type is product, customer, supplier, invoice or delivery. */
    public record EntityRef(String type, long id, String label) {
    }

    /** One found record, with links to related records (e.g. a sale's customer and product). */
    public record ResultItem(String type, long id, String title, String subtitle, List<EntityRef> related) {
    }

    /** One tool call: its arguments, the SQL it ran (for the SQL tool), the number of rows and any error. */
    public record ToolStep(String tool, Map<String, Object> arguments, String sql, int rowCount, String error) {
    }

    /** Whether the language model can be reached and is downloaded. */
    public record AssistantStatus(String model, boolean reachable, boolean modelAvailable) {
    }
}
