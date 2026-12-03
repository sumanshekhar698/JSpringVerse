package dev.codecounty.springai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class ChatClientConfig {


    @Value("classpath:prompts/aeroclaim-system.st")
    private Resource systemPromptResource;




    @Bean
    public ChatClient ollamaChatClient(OllamaChatModel ollamaChatModel, ChatMemory chatMemory) {
//        return ChatClient.create(ollamaChatModel);
        /*
        * Spring AI Feature: ChatClient.Builder.defaultSystem(...)
        * directly accepts a Spring Resource (org.springframework.core.io.Resource).
        *  You don't even need to call getContentAsString().
        *
        * */
        return ChatClient.builder(ollamaChatModel)
//                .defaultSystem("systemPromptResource")
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }


    @Bean
    public ChatClient openAiChatClient(OpenAiChatModel openAiChatModel) {
        return ChatClient.builder(openAiChatModel)
                .defaultSystem(systemPromptResource)
                .build();
    }
}