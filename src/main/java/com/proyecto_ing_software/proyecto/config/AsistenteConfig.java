package com.proyecto_ing_software.proyecto.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import com.proyecto_ing_software.proyecto.tools.HotelAnalyticsTool;
import com.proyecto_ing_software.proyecto.tools.HotelReservationTool;
import com.proyecto_ing_software.proyecto.tools.HotelSearchTool;

@Configuration
public class AsistenteConfig {

        @Value("classpath:prompts/system-prompt.st")
        private Resource systemPromptResource;

        private final HotelSearchTool hotelSearchTool;
        private final HotelReservationTool hotelReservationTool; // <--- Añadimos la nueva herramienta aquí
        private final ChatMemory chatmemory;

        private final HotelAnalyticsTool hotelAnalyticsTool;

        // Inyectamos ambas herramientas en el constructor
        public AsistenteConfig(HotelSearchTool hotelSearchTool,
                        HotelReservationTool hotelReservationTool,
                        ChatMemory chatmemory, HotelAnalyticsTool hotelAnalyticsTool) {
                this.hotelSearchTool = hotelSearchTool;
                this.hotelReservationTool = hotelReservationTool;
                this.chatmemory = chatmemory;
                this.hotelAnalyticsTool = hotelAnalyticsTool;
        }

        @Bean("geminiClient")
        public ChatClient geminiClient(GoogleGenAiChatModel chatModel) throws IOException {
                String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8)
                                .replace("{currentDate}", LocalDate.now().toString());

                return ChatClient.builder(chatModel)
                                .defaultSystem(systemPrompt)
                                .defaultTools(hotelSearchTool, hotelReservationTool, hotelAnalyticsTool) // <--- Ambas
                                                                                                         // herramientas
                                // registradas
                                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatmemory).build())
                                .build();
        }

        @Bean("ollamaClient")
        public ChatClient ollamaClient(OllamaChatModel chatModel) throws IOException {
                String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8)
                                .replace("{currentDate}", LocalDate.now().toString());

                return ChatClient.builder(chatModel)
                                .defaultSystem(systemPrompt)
                                .defaultTools(hotelSearchTool, hotelReservationTool, hotelAnalyticsTool) // <--- Ambas
                                                                                                         // herramientas
                                // registradas
                                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatmemory).build())
                                .build();
        }
}