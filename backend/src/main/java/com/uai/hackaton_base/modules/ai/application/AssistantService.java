package com.uai.hackaton_base.modules.ai.application;

import com.uai.hackaton_base.modules.ai.application.dto.ChatReply;
import com.uai.hackaton_base.modules.ai.application.dto.ChatRequest;
import com.uai.hackaton_base.modules.ai.application.tools.RequirementTools;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.exception.ServiceUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.UUID;

/**
 * El asistente conversacional del sistema.
 *
 * Tiene tres piezas:
 *  1. Personalidad  -> el texto de src/main/resources/prompts/asistente.txt
 *  2. Memoria       -> recuerda los últimos mensajes de cada conversación
 *  3. Herramientas  -> métodos Java que la IA puede ejecutar (ver la carpeta tools/)
 *
 * PARA DARLE NUEVAS CAPACIDADES: crea una clase en tools/ con métodos @Tool
 * y agrégala en el constructor, en .defaultTools(...).
 */
@Service
public class AssistantService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final AiSettings aiSettings;

    public AssistantService(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            AiSettings aiSettings,
            RequirementTools requirementTools,
            @Value("classpath:prompts/asistente.txt") Resource systemPrompt
    ) {
        this.chatMemory = chatMemory;
        this.aiSettings = aiSettings;
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(requirementTools)
                .build();
    }

    /** Responde con el texto completo, de una sola vez. */
    public ChatReply chat(User user, ChatRequest request) {
        aiSettings.requireConfigured();
        String conversationId = resolveConversationId(request.conversationId());
        try {
            String reply = chatClient.prompt()
                    .user(request.message())
                    .toolContext(toolContextOf(user))
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, memoryKey(user, conversationId)))
                    .call()
                    .content();
            return new ChatReply(conversationId, reply);
        } catch (RuntimeException ex) {
            throw unavailable(ex);
        }
    }

    /** Responde por partes, a medida que la IA escribe (para mostrar el texto apareciendo en pantalla). */
    public Flux<String> stream(User user, String conversationId, String message) {
        aiSettings.requireConfigured();
        return chatClient.prompt()
                .user(message)
                .toolContext(toolContextOf(user))
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, memoryKey(user, conversationId)))
                .stream()
                .content()
                .onErrorMap(RuntimeException.class, AssistantService::unavailable);
    }

    /** Olvida una conversación. */
    public void clear(User user, String conversationId) {
        chatMemory.clear(memoryKey(user, conversationId));
    }

    public String resolveConversationId(String conversationId) {
        return StringUtils.hasText(conversationId) ? conversationId.trim() : UUID.randomUUID().toString();
    }

    /** Las consultas del asistente se hacen en nombre de quien conversa: así solo ve sus proyectos. */
    private static Map<String, Object> toolContextOf(User user) {
        return Map.of(RequirementTools.USER_ID, user.getId());
    }

    /** La memoria se guarda por usuario: nadie puede continuar la conversación de otra persona. */
    private static String memoryKey(User user, String conversationId) {
        return user.getId() + ":" + conversationId;
    }

    private static ServiceUnavailableException unavailable(RuntimeException cause) {
        if (cause instanceof ServiceUnavailableException alreadyTranslated) {
            return alreadyTranslated;
        }
        return new ServiceUnavailableException(
                "El asistente no pudo responder. Revisa la clave de la IA y la conexión a internet", cause);
    }
}
