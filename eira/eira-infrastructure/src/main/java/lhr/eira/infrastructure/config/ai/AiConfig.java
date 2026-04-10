package lhr.eira.infrastructure.config.ai;

import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiConfig {

    private final String baseUrl;
    private final HttpClientBuilder httpClientBuilder = new JdkHttpClientBuilder();

    public AiConfig(
            @Value("${langchain4j.ollama.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Bean
    public OllamaEmbeddingModel embeddingModel() {
        return OllamaEmbeddingModel.builder()
                .httpClientBuilder(httpClientBuilder)
                .baseUrl(baseUrl)
                .modelName("hf.co/Qwen/Qwen3-Embedding-0.6B-GGUF:latest")
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * DeepSeek ChatModel - 用于对话和需要更强理解能力的场景
     */
    @Bean
    public ChatModel deepSeekChatModel(
            @Value("${deepseek.api-key}") String apiKey,
            @Value("${deepseek.base-url}") String baseUrl,
            @Value("${deepseek.model}") String model,
            @Value("${deepseek.timeout}") Duration timeout) {
        return OpenAiChatModel.builder()
                .httpClientBuilder(httpClientBuilder)
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .timeout(timeout)
                .build();
    }
}
