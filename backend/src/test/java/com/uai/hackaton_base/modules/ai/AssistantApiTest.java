package com.uai.hackaton_base.modules.ai;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.modules.ai.application.tools.ItemTools;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba el asistente SIN llamar a una IA real: un modelo de mentira responde
 * cuántos mensajes recibió, lo que permite comprobar la memoria de la conversación.
 */
@Import(AssistantApiTest.FakeModelConfig.class)
class AssistantApiTest extends ApiTestSupport {

    @TestConfiguration
    static class FakeModelConfig {
        @Bean
        @Primary
        ChatModel fakeChatModel() {
            return new ChatModel() {
                @Override
                public ChatResponse call(Prompt prompt) {
                    return reply("mensajes=" + prompt.getInstructions().size());
                }

                @Override
                public Flux<ChatResponse> stream(Prompt prompt) {
                    return Flux.just("Hola", ", ", "equipo").map(this::reply);
                }

                private ChatResponse reply(String text) {
                    return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
                }
            };
        }
    }

    @Autowired
    private ItemTools itemTools;

    @Test
    void elChatExigeSesion() throws Exception {
        mockMvc.perform(json(post("/api/ai/chat"), """
                {"message": "hola"}
                """)).andExpect(status().isUnauthorized());
    }

    @Test
    void elEstadoIndicaElProveedorConfigurado() throws Exception {
        mockMvc.perform(withToken(get("/api/ai/status"), adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.provider").value("anthropic"))
                .andExpect(jsonPath("$.data.configured").value(true));
    }

    @Test
    void elAsistenteRecuerdaLaConversacion() throws Exception {
        String token = adminToken();

        MvcResult first = mockMvc.perform(json(withToken(post("/api/ai/chat"), token), """
                        {"message": "primera pregunta"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reply").value("mensajes=2")) // instrucciones + pregunta
                .andReturn();
        String conversationId = JsonPath.read(first.getResponse().getContentAsString(), "$.data.conversationId");

        mockMvc.perform(json(withToken(post("/api/ai/chat"), token), """
                        {"message": "segunda pregunta", "conversationId": "%s"}
                        """.formatted(conversationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reply").value("mensajes=4")); // + pregunta y respuesta anteriores
    }

    @Test
    void elChatEnStreamingEnviaLosEventosEnOrden() throws Exception {
        MvcResult started = mockMvc.perform(json(withToken(post("/api/ai/chat/stream"), adminToken()), """
                        {"message": "hola"}
                        """))
                .andExpect(request().asyncStarted())
                .andReturn();

        String body = mockMvc.perform(asyncDispatch(started))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).containsSubsequence(
                "event:start", "conversationId",
                "event:token", "\"text\":\"Hola\"",
                "event:token", "\"text\":\"equipo\"",
                "event:done");
    }

    @Test
    void lasHerramientasDeItemsFuncionanComoLasLlamariaLaIA() {
        ToolCallback[] tools = ToolCallbacks.from(itemTools);
        assertThat(tools).extracting(tool -> tool.getToolDefinition().name())
                .containsExactlyInAnyOrder("buscarItems", "contarItemsPorEstado", "crearItem", "cambiarEstadoItem");

        String created = tool(tools, "crearItem").call("""
                {"nombre": "Bomba hidráulica", "descripcion": "Creada por el asistente"}
                """);
        assertThat(created).contains("Bomba hidráulica").contains("ACTIVE");
        Integer id = JsonPath.read(created, "$.id");

        String updated = tool(tools, "cambiarEstadoItem").call("""
                {"id": %d, "estado": "inactive"}
                """.formatted(id));
        assertThat(updated).contains("INACTIVE");

        assertThat(tool(tools, "buscarItems").call("{\"nombre\": \"bomba\"}")).contains("Bomba hidráulica");
        assertThat(tool(tools, "contarItemsPorEstado").call("{}")).contains("\"INACTIVE\":1");
    }

    private static ToolCallback tool(ToolCallback[] tools, String name) {
        return Arrays.stream(tools)
                .filter(tool -> tool.getToolDefinition().name().equals(name))
                .findFirst().orElseThrow();
    }
}
