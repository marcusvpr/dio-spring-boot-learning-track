# DIO Spring Boot - Final Project 05: Spring AI (budgeting)

## Introduction

This final module applies Spring AI in a budgeting API while preserving the same layered architecture used across the track.

The goal is to integrate AI capabilities without bypassing domain and use case boundaries.

## Code Context

The project processes voice commands to create and query financial transactions.

Primary flow:

1. Client uploads an audio file.
2. Audio is transcribed into text.
3. The model selects an application tool/use case.
4. The use case persists or queries transaction data.
5. The final response is converted to audio.

## Project Structure

- `src/main/java/dio/budgeting/domain`
  - Domain model and repository contract.
- `src/main/java/dio/budgeting/application`
  - Use cases used by both REST and AI tool calling.
- `src/main/java/dio/budgeting/infrastructure`
  - HTTP adapters, JPA adapters, and integration glue.

## Module-Specific Topics

### Speech-to-text

- Uses `TranscriptionModel` for audio transcription.
- Model settings are configured in `application.properties`.

### Tool calling

- `ChatClient` registers use-case tools.
- `@Tool` methods expose business capabilities to the model.

### Text-to-speech

- `TextToSpeechModel` produces MP3 output from final text.
- AI endpoint returns generated audio.

## Spring AI Documentation

- Spring AI Reference: https://docs.spring.io/spring-ai/reference/index.html
- ChatModel API: https://docs.spring.io/spring-ai/reference/api/chatmodel.html
- ChatClient API: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Tools API: https://docs.spring.io/spring-ai/reference/api/tools.html
- Audio Transcriptions API: https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html
- Audio Speech API: https://docs.spring.io/spring-ai/reference/api/audio/speech.html

## Shared Architecture References

Common architecture concepts are documented in the root README:

- [DDD layers](../README.md#ddd-layered-architecture)
- [Class vs record](../README.md#java-class-vs-java-record-in-domain-modeling)
- [Strong typed identifiers](../README.md#strong-typed-identifiers)
- [Repository pattern](../README.md#repository-pattern)
- [Use cases and Clean Architecture](../README.md#use-cases-and-clean-architecture)
- [Docker Compose support](../README.md#docker-compose-support-in-development)

## How to Run

Set your OpenAI API key:

```bash
export OPENAI_API_KEY="your_api_key_here"
```

Run the application and tests:

```bash
./gradlew bootRun
./gradlew test
```

## Notes

- Educational final project focused on AI plus architectural discipline.
- External provider integration tests may require active credentials.

## Implemented Improvement: Monetary Unit Consistency

### Problem Observed

`PersistTransactionInput` instructed the LLM (via `@ToolParam`) to provide transaction amounts in **centavos** (`long`), while `TransactionOutput.from(...)` returned the raw `long` formatted with scale 2 without dividing by `100` (e.g., `8000` centavos became `8000.0` instead of `80.00`), causing inconsistent values across REST responses and AI tool outputs.

### Architectural Decision

- **Domain & Persistence (`Transaction`, `TransactionEntity`):** Kept `long amount` in **centavos** as the canonical internal representation to avoid floating-point rounding errors and preserve database compatibility, adding domain invariants (non-blank description, positive amount, non-null category/id).
- **Application Boundary (`PersistTransactionInput`, `TransactionOutput`):** Kept `@ToolParam` in integer centavos with explicit conversion examples, and updated `TransactionOutput` to expose `BigDecimal amount` converted to **reais (BRL)** via `BigDecimal.valueOf(amount, 2)`.
- **HTTP Boundary (`TransactionRequest`, `TransactionResponse`, `TransactionController`):** Standardized REST payloads to accept and return `BigDecimal amount` in **reais (BRL)**, validating scale (`<= 2` decimal places) and positive values on input, and mapping `IllegalArgumentException` to HTTP `400 Bad Request`.
- **Prompt (`prompts/system-message.st`):** Clarified that tool inputs expect integer centavos and tool outputs return reais, instructing the assistant to speak values naturally without Markdown for TTS.

### Unit Tests

Run the unit test suite (no MySQL or `OPENAI_API_KEY` required):

```bash
./gradlew test --tests "dio.budgeting.domain.*" --tests "dio.budgeting.application.*" --tests "dio.budgeting.infrastructure.*"
```

## Implemented Improvement: Expanded Categories and Voice-Friendly Prompt

### Problem Observed

`Category` only defined `GROCERIES`, `PHARMA`, and `AUTO`, while the Whisper transcription hint in `application.properties` already anticipated places such as restaurants and retail stores, leaving no clear fallback for everyday or ambiguous expenses.

### Architectural Decision

- **Domain (`Category`):** Added `RESTAURANT`, `UTILITIES`, `SHOPPING`, and `OTHER` (kept compatible with `@Enumerated(EnumType.STRING)` persistence).
- **Application (`PersistTransactionInput`, `ListTransactionsByCategoryUseCase`):** Updated `@ToolParam` descriptions to guide tool selection and fallback to `OTHER`.
- **Prompt (`prompts/system-message.st`):** Added explicit classification criteria for each category, instructed the model to prefer `OTHER` when context is ambiguous, and defined concise plain-text Portuguese output guidelines suited for text-to-speech (no Markdown, emojis, or raw English enum names).

## Implemented Improvement: Input Validation, Error Handling, and Text AI Endpoint

### Problem Observed

`POST /transactions/ai` did not check for empty audio files or blank transcriptions before calling the LLM, invalid HTTP payloads (such as unknown categories or malformed JSON) did not return consistent friendly responses, and testing the AI assistant required uploading audio files every time.

### Architectural Decision

- **HTTP Validation & Error Handling (`ApiExceptionHandler`, `TransactionController`, `AiTextRequest`):** Centralized `@RestControllerAdvice` handling (`IllegalArgumentException`, unreadable JSON, invalid path/enum binding, and missing/invalid multipart parts) returning RFC 7807 `ProblemDetail` with `400 Bad Request`. Added guards in `POST /transactions/ai` for empty audio files and blank transcriptions.
- **Text AI Endpoint (`POST /transactions/ai/text`):** Added `AiTextRequest` / `AiTextResponse` reusing the exact same `ChatClient` and registered tools (`askAssistant`) without requiring STT/TTS, making manual testing and prompt iteration faster.
