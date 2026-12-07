package com.talentflow.job_service.config;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.google.genai.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
@Conditional(GeminiConfiguration.HasKey.class)
public class GeminiConfiguration {

    public static final int EMBEDDING_DIMENSIONS = 768;

    @Bean
    @ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
    ChatModel geminiChatModel(
            @Value("${spring.ai.google.genai.api-key}") String key,
            @Value("${spring.ai.google.genai.chat.options.model}") String model,
            @Value("${talentflow.ai.timeout-ms}") int timeoutMs,
            ObjectProvider<ObservationRegistry> registries) {
        return GoogleGenAiChatModel.builder()
                .genAiClient(client(key, timeoutMs, HttpRetryOptions.builder().attempts(1).build()))
                .defaultOptions(GoogleGenAiChatOptions.builder().model(model)
                        .maxOutputTokens(1536).responseMimeType("application/json")
                        .internalToolExecutionEnabled(false).build())
                .observationRegistry(registries.getIfAvailable(() -> ObservationRegistry.NOOP))
                .retryTemplate(RetryTemplate.builder().maxAttempts(1).build())
                .build();
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "talentflow.ai.vector.enabled", havingValue = "true")
    Client geminiEmbeddingClient(@Value("${spring.ai.google.genai.api-key}") String key,
                                 @Value("${talentflow.ai.timeout-ms}") int timeoutMs) {
        var retry = HttpRetryOptions.builder().attempts(2).httpStatusCodes(503)
                .initialDelay(0.3).maxDelay(0.5).build();
        return client(key, Math.min(timeoutMs, 8000), retry);
    }

    @Bean
    @ConditionalOnProperty(name = "talentflow.ai.vector.enabled", havingValue = "true")
    EmbeddingModel geminiEmbeddingModel(@Qualifier("geminiEmbeddingClient") Client client,
                                       @Value("${spring.ai.google.genai.api-key}") String key,
                                       @Value("${spring.ai.google.genai.embedding.text.options.model}") String model,
                                       ObjectProvider<ObservationRegistry> registries) {
        var connection = GoogleGenAiEmbeddingConnectionDetails.builder().apiKey(key).genAiClient(client).build();
        var options = GoogleGenAiTextEmbeddingOptions.builder().model(model).dimensions(EMBEDDING_DIMENSIONS).build();
        return new GoogleGenAiTextEmbeddingModel(connection, options, RetryTemplate.builder().maxAttempts(1).build(),
                registries.getIfAvailable(() -> ObservationRegistry.NOOP));
    }

    private static Client client(String key, int timeoutMs, HttpRetryOptions retry) {
        return Client.builder().apiKey(key).vertexAI(false)
                .httpOptions(HttpOptions.builder().timeout(timeoutMs).retryOptions(retry).build())
                .build();
    }

    static final class HasKey implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return StringUtils.hasText(context.getEnvironment().getProperty("spring.ai.google.genai.api-key"));
        }
    }
}
