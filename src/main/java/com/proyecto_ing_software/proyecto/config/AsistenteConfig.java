package com.proyecto_ing_software.proyecto.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import com.proyecto_ing_software.proyecto.tools.HotelSearchTool;

@Configuration
public class AsistenteConfig {

    @Value("classpath:prompts/system-prompt.st")
    private Resource systemPromptResource;

    private final HotelSearchTool hotelSearchTool;

    public AsistenteConfig(HotelSearchTool hotelSearchTool){
        this.hotelSearchTool = hotelSearchTool;
    }

    @Bean("geminiClient")
    public ChatClient geminiClient(GoogleGenAiChatModel chatModel) throws IOException {
        // Lee el prompt del sistema y reemplaza la fecha actual
        String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8)
                .replace("{currentDate}", LocalDate.now().toString());

        return ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .defaultTools(hotelSearchTool)
                .build();
    }

    @Bean("ollamaClient")
    public ChatClient ollamaClient(OllamaChatModel chatModel) throws IOException {
        // Lee el prompt del sistema y reemplaza la fecha actual para Ollama
        String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8)
                .replace("{currentDate}", LocalDate.now().toString());

        return ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .defaultTools(hotelSearchTool)
                .build();
    }
}