package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransactionControllerTest {

    private MockMvc mockMvc;
    private TranscriptionModel transcriptionModel;
    private ChatModel chatModel;
    private TextToSpeechModel textToSpeechModel;

    @BeforeEach
    void setUp() throws Exception {
        var repository = new InMemoryTransactionRepository();
        var persistUseCase = new PersistTransactionUseCase(repository);
        var listUseCase = new ListTransactionsByCategoryUseCase(repository);
        transcriptionModel = mock(TranscriptionModel.class);
        chatModel = mock(ChatModel.class);
        textToSpeechModel = mock(TextToSpeechModel.class);

        Resource systemPrompt = new ByteArrayResource("Você é um assistente financeiro.".getBytes(StandardCharsets.UTF_8));
        var controller = new TransactionController(
                persistUseCase,
                listUseCase,
                transcriptionModel,
                systemPrompt,
                ChatClient.builder(chatModel),
                textToSpeechModel
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void should_returnCreated_when_validTransactionIsPosted() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Almoço","category":"RESTAURANT","amount":45.90}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Almoço"))
                .andExpect(jsonPath("$.category").value("RESTAURANT"))
                .andExpect(jsonPath("$.amount").value(45.9));
    }

    @Test
    void should_returnBadRequest_when_transactionHasNegativeAmountOrBlankDescription() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Almoço","category":"RESTAURANT","amount":-10.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Amount must be greater than zero"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"   ","category":"RESTAURANT","amount":10.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Description must not be blank"));
    }

    @Test
    void should_returnBadRequest_when_categoryPathOrJsonIsInvalid() throws Exception {
        mockMvc.perform(get("/transactions/UNKNOWN_CAT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for parameter 'category'"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Almoço","category":"INVALID","amount":10.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Malformed request body or invalid field value"));
    }

    @Test
    void should_returnBadRequest_when_audioFileIsEmptyOrProducesBlankTranscription() throws Exception {
        var emptyFile = new MockMultipartFile("file", "empty.m4a", "audio/mp4", new byte[0]);
        mockMvc.perform(multipart("/transactions/ai").file(emptyFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Audio file must not be empty"));

        var silentFile = new MockMultipartFile("file", "silent.m4a", "audio/mp4", new byte[]{1, 2, 3});
        when(transcriptionModel.transcribe(any(Resource.class))).thenReturn("   ");
        mockMvc.perform(multipart("/transactions/ai").file(silentFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Could not transcribe any text from the provided audio"));
    }

    @Test
    void should_returnAudioMp3_when_validAudioIsPosted() throws Exception {
        var audioFile = new MockMultipartFile("file", "sample.m4a", "audio/mp4", new byte[]{1, 2, 3});
        when(transcriptionModel.transcribe(any(Resource.class))).thenReturn("Gastei 80 reais no mercado");
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("Registrei 80 reais em mercado.")))));
        when(textToSpeechModel.call(anyString())).thenReturn(new byte[]{10, 20, 30});

        mockMvc.perform(multipart("/transactions/ai").file(audioFile))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mp3"))
                .andExpect(content().bytes(new byte[]{10, 20, 30}));
    }

    @Test
    void should_replyWithText_when_validMessageIsPostedToAiTextEndpoint() throws Exception {
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("Registrei 50 reais em farmácia.")))));

        mockMvc.perform(post("/transactions/ai/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Gastei 50 reais na farmácia"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Registrei 50 reais em farmácia."));
    }

    @Test
    void should_returnBadRequest_when_blankMessageIsPostedToAiTextEndpoint() throws Exception {
        mockMvc.perform(post("/transactions/ai/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message must not be blank"));
    }

    private static class InMemoryTransactionRepository implements TransactionRepository {
        private final List<Transaction> saved = new ArrayList<>();

        @Override
        public Transaction save(Transaction transaction) {
            saved.add(transaction);
            return transaction;
        }

        @Override
        public List<Transaction> findAllByCategory(Category category) {
            return saved.stream()
                    .filter(t -> t.getCategory() == category)
                    .toList();
        }
    }
}
