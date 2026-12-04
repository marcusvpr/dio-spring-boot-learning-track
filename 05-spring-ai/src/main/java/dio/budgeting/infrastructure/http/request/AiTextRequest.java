package dio.budgeting.infrastructure.http.request;

/**
 * HTTP request payload for text-based interaction with the budgeting AI assistant.
 */
public record AiTextRequest(String message) {
    public String validatedMessage() {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message must not be blank");
        }
        return message.trim();
    }
}
