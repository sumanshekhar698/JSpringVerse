package dev.codecounty.springai.service;


import dev.codecounty.springai.config.AiModelProperties;
import dev.codecounty.springai.dto.ChatRequest;
import dev.codecounty.springai.dto.ChatResponse;
import dev.codecounty.springai.tools.DateTimeTools;
import dev.codecounty.springai.tools.FlightStatusTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LlmRouter {

    private static final Logger log = LoggerFactory.getLogger(LlmRouter.class);
    private final Map<String, ChatClient> clients;
    //    private static final String DEFAULT_PROVIDER = "ollama";
    /*    private static final Map<String, Set<String>> SUPPORTED_MODELS = Map.of(
                "ollama", Set.of("qwen2.5-coder:7b", "qwen2.5-coder:14b", "llama3", "llama3.2", "mistral"),
                "openai", Set.of("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-3.5-turbo")
        );*/
    private final AiModelProperties modelProperties;
    private final DateTimeTools dateTimeTools;
    private final FlightStatusTools flightStatusTools;

//    @Value("classpath:prompts/aeroclaim-system.st")
//    private Resource systemPromptResource;

    public LlmRouter(
            @Qualifier("ollamaChatClient") ChatClient ollamaChatClient,
            @Qualifier("openAiChatClient") ChatClient openAiChatClient,
            AiModelProperties modelProperties,
            DateTimeTools dateTimeTools,
            FlightStatusTools flightStatusTools
    ) {
        this.dateTimeTools = dateTimeTools;
        this.flightStatusTools = flightStatusTools;
        this.clients = Map.of(
                "ollama", ollamaChatClient,
                "openai", openAiChatClient
        );
        this.modelProperties = modelProperties;
    }

    public Map<String, Set<String>> getAvailableModels() {
        return modelProperties.providers();
    }

/*    private void validateModelCompatibility(String provider, String model) {
        if (model == null || model.isBlank() || "default".equalsIgnoreCase(model)) {
            return; // Skip if user relies on the configured default model
        }

        Set<String> validModels = SUPPORTED_MODELS.get(provider);

        if (validModels == null || !validModels.contains(model.trim().toLowerCase())) {
            throw new IllegalArgumentException(String.format(
                    "Model '%s' is not supported by provider '%s'. Supported models: %s",
                    model, provider, validModels != null ? validModels : Set.of()
            ));
        }
    }*/

    private void validateModelCompatibility(String provider, String model) {
        if (!modelProperties.isModelSupported(provider, model)) {
            Set<String> supported = modelProperties.providers().getOrDefault(provider, Set.of());
            throw new IllegalArgumentException(String.format(
                    "Model '%s' is not supported by provider '%s'. Supported models: %s",
                    model, provider, supported
            ));
        }
    }

//    Option A: Always fallback to default safely
/*    public ChatClient resolveClient(String provider) {
        String key = (provider != null) ? provider.trim().toLowerCase() : DEFAULT_PROVIDER;
        ChatClient client = clients.get(key);
        if (client == null) {
            return clients.get(DEFAULT_PROVIDER);
        }
        return client;
    }*/



/*    public ChatClient resolveClient(String provider) {
        return clients.getOrDefault(
                provider != null ? provider.trim().toLowerCase() : DEFAULT_PROVIDER,
                clients.get(DEFAULT_PROVIDER)
        );
    }*/

    //    Option B: Fail fast with a clear error (Best practice for APIs)
    public ChatClient resolveClient(String provider) {
//        String key = (provider != null && !provider.isBlank())
//                ? provider.trim().toLowerCase()
//                : DEFAULT_PROVIDER;
//        ChatClient client = clients.get(key);

        // Skipping the null-check-in provider because it's being handled in the generate method before calling this method.
        ChatClient client = clients.get(provider);
        if (client == null) {
            throw new IllegalArgumentException("Unsupported AI provider: " + provider +
                    ". Supported providers are: " + clients.keySet());
        }
        return client;
    }

    public ChatResponse  generate(ChatRequest request) {
//        String resolvedProvider = (request.provider() != null && !request.provider().isBlank())
//                ? request.provider().trim().toLowerCase()
//                : DEFAULT_PROVIDER;


        // 1. Resolve defaults directly from configuration
        String resolvedProvider = (request.provider() != null && !request.provider().isBlank())
                ? request.provider().trim().toLowerCase()
                : modelProperties.defaultProvider();

        String resolvedModel = (request.model() != null && !request.model().isBlank())
                ? request.model().trim()
                : "default";

// Unique to this specific HTTP transaction:
        String requestId = UUID.randomUUID().toString().substring(0, 8);

// Thread identifier (reused by client across turns, or initialized if null):
        String conversationId = (request.conversationId() != null
                && !request.conversationId().isBlank())
                ? request.conversationId()
                : UUID.randomUUID().toString();

        // 2. Setup tracing | Set MDC first so validation errors are traceable
        MDC.put("requestId", requestId);
        MDC.put("provider", resolvedProvider);
        MDC.put("model", resolvedModel);
        MDC.put("conversationId", conversationId);

        try {
            // 3. Step 1: Validate provider exists in registered clients
            log.info("Dispatching prompt execution");
            ChatClient client = resolveClient(resolvedProvider);

            // 4. Step 2: Validate model is allowed for that provider | Fail-fast if a mismatch occurs
            validateModelCompatibility(resolvedProvider, resolvedModel);
//            String systemPromptText = systemPromptResource.getContentAsString(StandardCharsets.UTF_8);

//            var promptSpec = client.prompt().user(request.message());
            var promptSpec = client.prompt()
//                    .system(systemPromptText)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .user(request.message())
                    .tools(dateTimeTools, flightStatusTools);// Register tool bean names here:

        /*
            If the model is null or blank, your code skips setting promptSpec.options(...).
            When that happens, Spring AI automatically falls back to the default model
            configured in your application.yml (or the underlying provider's default).
          */

            if (!"default".equals(resolvedModel)) {
                // promptSpec.options(ChatOptions.builder().model(model).build()); //Changed in Spring 2.x.x
                promptSpec.options(ChatOptions.builder().model(resolvedModel));
            }

            String response = promptSpec.call().content();
            log.info("Prompt generation completed successfully");
            return new ChatResponse(
                    conversationId,
                    response
            );
        } catch (IllegalArgumentException e) {
            // Let validation errors pass through as-is for a 400 Bad Request
            log.warn("Validation error: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("AI invocation failure: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate response from the AI provider", e);
        } finally {
            // Clear MDC context to avoid leaking information across requests | MDC.clear() wipes out all contextual key-value pairs stored on the current execution thread.
            MDC.clear();
        }
    }
}